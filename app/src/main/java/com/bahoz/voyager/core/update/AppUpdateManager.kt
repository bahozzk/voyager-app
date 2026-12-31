package com.bahoz.voyager.core.update

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.content.pm.PackageManager
import android.util.Log
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.File
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AppUpdateManager @Inject constructor(
    @param:ApplicationContext private val context: Context
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val isChecking = AtomicBoolean(false)
    private var activeJob: Job? = null
    private val httpClient = OkHttpClient.Builder()
        .followRedirects(true)
        .followSslRedirects(true)
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .build()
    private val prefs by lazy { context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE) }
    private val updateDir: File get() = File(context.cacheDir, "updates")

    private val _uiState = MutableStateFlow<UpdateUiState>(UpdateUiState.Hidden)
    val uiState: StateFlow<UpdateUiState> = _uiState.asStateFlow()
    private val _events = MutableSharedFlow<UpdateOneShotEvent>(extraBufferCapacity = 4)
    val events: SharedFlow<UpdateOneShotEvent> = _events.asSharedFlow()

    @Volatile private var lastCheckMillis: Long = 0L
    @Volatile private var waitingForPermission: Boolean = false
    @Volatile private var activeRelease: UpdateRelease? = null

    init {
        scope.launch {
            UpdateEventBus.results.collect { result ->
                when (result) {
                    is UpdateInstallResult.PendingUserAction ->
                        _events.tryEmit(UpdateOneShotEvent.LaunchInstallerConfirm(result.intent))
                    is UpdateInstallResult.Success -> {
                        clearCachedApks()
                        waitingForPermission = false
                        activeRelease = null
                        _uiState.value = UpdateUiState.Hidden
                    }
                    is UpdateInstallResult.Failed -> {
                        val rel = activeRelease ?: currentReleaseFromState() ?: return@collect
                        _uiState.value = UpdateUiState.Failed(rel, result.message, isApkValid(rel))
                    }
                }
            }
        }
    }

    fun onAppOpened() {
        if (_uiState.value !is UpdateUiState.Hidden) return
        val now = System.currentTimeMillis()
        if (lastCheckMillis > 0L && (now - lastCheckMillis) < CHECK_COOLDOWN_MS) return
        checkForUpdate()
    }

    fun onAppResumed() {
        if (!waitingForPermission) return
        val rel = activeRelease ?: return
        if (context.packageManager.canRequestPackageInstalls()) {
            waitingForPermission = false
            scope.launch { proceedToInstall(rel) }
        }
    }

    fun checkForUpdate() {
        if (!isChecking.compareAndSet(false, true)) return
        lastCheckMillis = System.currentTimeMillis()
        scope.launch {
            try {
                val latest = fetchLatestRelease() ?: return@launch
                if (latest.buildNumber > getCurrentVersionCode()) {
                    if (_uiState.value is UpdateUiState.Hidden) {
                        activeRelease = latest
                        _uiState.value = UpdateUiState.Available(latest)
                    }
                } else {
                    clearCachedApks()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Update check failed: ${e.message}")
            } finally {
                isChecking.set(false)
            }
        }
    }

    fun startUpdateFlow(release: UpdateRelease) {
        if (activeJob?.isActive == true) return
        activeRelease = release
        activeJob = scope.launch {
            if (isApkValid(release)) proceedToInstall(release) else downloadAndInstall(release)
        }
    }

    fun openPermissionSettings() {
        waitingForPermission = true
        _events.tryEmit(UpdateOneShotEvent.OpenUnknownSourcesSettings)
    }

    fun dismiss() {
        if (_uiState.value is UpdateUiState.Downloading || _uiState.value is UpdateUiState.Installing) return
        waitingForPermission = false
        _uiState.value = UpdateUiState.Hidden
    }

    private suspend fun downloadAndInstall(release: UpdateRelease) {
        _uiState.value = UpdateUiState.Downloading(release, 0)
        try {
            updateDir.mkdirs()
            val tmpFile = File(updateDir, "voyager_update.apk.part")
            if (tmpFile.exists()) tmpFile.delete()
            val req = Request.Builder()
                .url(release.downloadUrl)
                .header("User-Agent", "VoyagerRailApp/${getCurrentVersionCode()}")
                .build()
            httpClient.newCall(req).execute().use { res ->
                if (!res.isSuccessful) throw IllegalStateException("HTTP ${res.code}")
                val body = res.body ?: throw IllegalStateException("Boş yanıt")
                val total = if (body.contentLength() > 0L) body.contentLength() else release.fileSizeBytes
                body.byteStream().use { input ->
                    tmpFile.outputStream().use { output ->
                        val buf = ByteArray(32 * 1024)
                        var done = 0L
                        var lastPct = 0
                        while (true) {
                            val r = input.read(buf)
                            if (r == -1) break
                            output.write(buf, 0, r)
                            done += r
                            if (total > 0L) {
                                val pct = ((done * 100L) / total).toInt().coerceIn(0, 100)
                                if (pct != lastPct) { lastPct = pct; _uiState.value = UpdateUiState.Downloading(release, pct) }
                            }
                        }
                        output.flush()
                    }
                }
            }
            if (tmpFile.length() <= 0L || (release.fileSizeBytes > 0L && tmpFile.length() != release.fileSizeBytes)) {
                tmpFile.delete()
                throw IllegalStateException("Dosya eksik indi")
            }
            val target = apkFileFor(release)
            clearCachedApks(except = tmpFile)
            if (!tmpFile.renameTo(target)) { tmpFile.copyTo(target, overwrite = true); tmpFile.delete() }
            proceedToInstall(release)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "APK download failed: ${e.message}")
            _uiState.value = UpdateUiState.Failed(release, "İndirme başarısız: ${e.message?.take(70) ?: "Bağlantı hatası"}", false)
        }
    }

    private fun proceedToInstall(release: UpdateRelease) {
        if (!context.packageManager.canRequestPackageInstalls()) {
            waitingForPermission = true
            activeRelease = release
            _uiState.value = UpdateUiState.AwaitingPermission(release)
            _events.tryEmit(UpdateOneShotEvent.OpenUnknownSourcesSettings)
            return
        }
        waitingForPermission = false
        installCachedApk(release)
    }

    private fun installCachedApk(release: UpdateRelease) {
        val apkFile = apkFileFor(release)
        if (!isApkValid(release)) {
            _uiState.value = UpdateUiState.Failed(release, "APK dosyası bulunamadı", false)
            return
        }
        _uiState.value = UpdateUiState.Installing(release)
        val pi = context.packageManager.packageInstaller
        var sid = -1
        try {
            val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL).apply {
                setAppPackageName(context.packageName)
                setSize(apkFile.length())
                setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED)
                setInstallReason(PackageManager.INSTALL_REASON_USER)
            }
            sid = pi.createSession(params)
            pi.openSession(sid).use { session ->
                apkFile.inputStream().use { input ->
                    session.openWrite("voyager_update.apk", 0L, apkFile.length()).use { out ->
                        input.copyTo(out, bufferSize = 64 * 1024)
                        session.fsync(out)
                    }
                }
                val ri = Intent(context, UpdateInstallReceiver::class.java).putExtra(EXTRA_SESSION_ID, sid)
                val pIntent = PendingIntent.getBroadcast(context, sid, ri, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE)
                session.commit(pIntent.intentSender)
            }
        } catch (e: Exception) {
            if (sid != -1) runCatching { pi.abandonSession(sid) }
            Log.w(TAG, "PackageInstaller commit failed: ${e.message}")
            _uiState.value = UpdateUiState.Failed(release, "Kurulum başlatılamadı: ${e.message?.take(70) ?: "Bilinmeyen hata"}", true)
        }
    }

    private fun fetchLatestRelease(): UpdateRelease? {
        val savedEtag = prefs.getString(KEY_ETAG, null)
        val savedJson = prefs.getString(KEY_JSON, null)
        val rb = Request.Builder().url(LATEST_RELEASE_URL)
            .header("Accept", "application/vnd.github+json")
            .header("User-Agent", "VoyagerRailApp/${getCurrentVersionCode()}")
        if (!savedEtag.isNullOrBlank() && !savedJson.isNullOrBlank()) rb.header("If-None-Match", savedEtag)
        val raw = httpClient.newCall(rb.build()).execute().use { res ->
            when {
                res.code == 304 -> savedJson
                res.isSuccessful -> {
                    val b = res.body?.string() ?: return null
                    prefs.edit().apply {
                        res.header("ETag")?.takeIf { it.isNotBlank() }?.let { putString(KEY_ETAG, it) }
                        putString(KEY_JSON, b)
                    }.apply()
                    b
                }
                else -> { Log.w(TAG, "GitHub release API HTTP ${res.code}"); return null }
            }
        } ?: return null
        return try { parseReleaseJson(raw) } catch (e: Exception) {
            prefs.edit().remove(KEY_ETAG).remove(KEY_JSON).apply(); throw e
        }
    }

    private fun parseReleaseJson(rawJson: String): UpdateRelease? {
        val obj = JSONObject(rawJson)
        val tag = obj.optString("tag_name", "v1.0-dev")
        val body = obj.optString("body", "")
        val assets = obj.optJSONArray("assets") ?: return null
        val summary = Regex("\\*\\*Commit:\\*\\*\\s*(.+)").find(body)?.groupValues?.getOrNull(1)?.trim()
            ?.takeIf { it.isNotEmpty() && !it.equals("Manuel derleme", ignoreCase = true) }?.take(90)
        val fb = Regex("#(\\d+)").find(obj.optString("name", ""))?.groupValues?.getOrNull(1)?.toIntOrNull()
            ?: Regex("#(\\d+)").find(body)?.groupValues?.getOrNull(1)?.toIntOrNull()
        data class Cand(val b: Int, val r8: Boolean, val ts: String, val rel: UpdateRelease)
        var best: Cand? = null
        for (i in 0 until assets.length()) {
            val a = assets.optJSONObject(i) ?: continue
            val name = a.optString("name", "")
            val url = a.optString("browser_download_url", "")
            if (!name.endsWith(".apk", ignoreCase = true) || url.isBlank()) continue
            val bn = Regex("-b(\\d+)", RegexOption.IGNORE_CASE).find(name)?.groupValues?.getOrNull(1)?.toIntOrNull() ?: fb ?: continue
            val c = Cand(bn, name.contains("-r8", true) && !name.contains("-nor8", true), a.optString("updated_at", ""),
                UpdateRelease(bn, tag, name, url, a.optLong("size", 0L), summary))
            if (best == null || c.b > best.b || (c.b == best.b && c.r8 && !best.r8) || (c.b == best.b && c.r8 == best.r8 && c.ts > best.ts)) best = c
        }
        return best?.rel
    }

    private fun getCurrentVersionCode(): Int =
        context.packageManager.getPackageInfo(context.packageName, 0).longVersionCode.toInt()
    private fun apkFileFor(r: UpdateRelease): File = File(updateDir, "voyager_b${r.buildNumber}.apk")
    private fun isApkValid(r: UpdateRelease): Boolean =
        apkFileFor(r).let { it.exists() && it.length() > 0L && (r.fileSizeBytes <= 0L || it.length() == r.fileSizeBytes) }
    private fun clearCachedApks(except: File? = null) {
        updateDir.listFiles()?.forEach { if (except == null || it.absolutePath != except.absolutePath) runCatching { it.delete() } }
    }
    private fun currentReleaseFromState(): UpdateRelease? = when (val s = _uiState.value) {
        is UpdateUiState.Available -> s.release
        is UpdateUiState.Downloading -> s.release
        is UpdateUiState.AwaitingPermission -> s.release
        is UpdateUiState.Installing -> s.release
        is UpdateUiState.Failed -> s.release
        UpdateUiState.Hidden -> null
    }

    companion object {
        private const val TAG = "VoyagerUpdate"
        private const val LATEST_RELEASE_URL = "https://api.github.com/repos/bahozzk/voyager-app/releases/latest"
        private const val PREFS_NAME = "voyager_update_prefs"
        private const val KEY_ETAG = "last_etag"
        private const val KEY_JSON = "last_json"
        private const val CHECK_COOLDOWN_MS = 30_000L
        private const val EXTRA_SESSION_ID = "session_id"
    }
}
