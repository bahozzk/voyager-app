package com.bahoz.voyager

import android.content.Context
import android.content.ContextWrapper
import android.content.res.AssetManager
import android.content.res.Configuration
import android.content.res.Resources
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import com.bahoz.voyager.core.theme.VoyagerTheme
import com.bahoz.voyager.domain.models.AppTheme
import com.bahoz.voyager.domain.models.UserSettings
import com.bahoz.voyager.domain.repository.SettingsRepository
import com.bahoz.voyager.core.alerts.RouteAlertNotificationHelper
import com.bahoz.voyager.core.alerts.RouteAlertRepository
import com.bahoz.voyager.core.update.AppUpdateManager
import com.bahoz.voyager.core.update.UpdateOneShotEvent
import com.bahoz.voyager.presentation.MainScreen
import com.bahoz.voyager.presentation.components.InAppUpdateBanner
import dagger.hilt.android.AndroidEntryPoint
import java.util.Locale
import javax.inject.Inject

class LocalizedContext(
    private val activity: ComponentActivity,
    private val configContext: Context
) : ContextWrapper(activity) {
    override fun getResources(): Resources = configContext.resources
    override fun getAssets(): AssetManager = configContext.assets
    override fun getApplicationContext(): Context = activity.applicationContext
}

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var settingsRepository: SettingsRepository

    @Inject
    lateinit var updateManager: AppUpdateManager
    @Inject
    lateinit var routeAlertRepository: RouteAlertRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) handleRouteAlertIntent(intent)
        enableEdgeToEdge()
        setContent {
            val userSettings by settingsRepository.userSettings.collectAsState(initial = UserSettings())
            val isSystemInDark = isSystemInDarkTheme()
            val darkTheme = when (userSettings.theme) {
                AppTheme.SYSTEM -> isSystemInDark
                AppTheme.LIGHT -> false
                AppTheme.DARK -> true
            }

            val (localizedContext, localizedConfiguration) = remember(userSettings.language) {
                if (userSettings.language == "system") {
                    Pair(this@MainActivity, resources.configuration)
                } else {
                    val locale = Locale.forLanguageTag(userSettings.language)
                    val config = Configuration(resources.configuration)
                    config.setLocale(locale)
                    val configCtx = createConfigurationContext(config)
                    val wrapped = LocalizedContext(this@MainActivity, configCtx)
                    Pair(wrapped, config)
                }
            }

            CompositionLocalProvider(
                LocalContext provides localizedContext,
                LocalConfiguration provides localizedConfiguration
            ) {
                VoyagerTheme(
                    surfaceMode = userSettings.surfaceMode,
                    accentTheme = userSettings.accentTheme,
                    darkTheme = darkTheme,
                    pureBlack = userSettings.pureBlackOled
                ) {
                    val updateState by updateManager.uiState.collectAsState()
                    DisposableEffect(this@MainActivity) {
                        val obs = LifecycleEventObserver { _, ev ->
                            if (ev == Lifecycle.Event.ON_START) updateManager.onAppOpened()
                            else if (ev == Lifecycle.Event.ON_RESUME) updateManager.onAppResumed()
                        }
                        this@MainActivity.lifecycle.addObserver(obs)
                        onDispose { this@MainActivity.lifecycle.removeObserver(obs) }
                    }
                    LaunchedEffect(Unit) {
                        updateManager.events.collect { ev ->
                            when (ev) {
                                UpdateOneShotEvent.OpenUnknownSourcesSettings ->
                                    runCatching { startActivity(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:$packageName"))) }
                                is UpdateOneShotEvent.LaunchInstallerConfirm ->
                                    runCatching { startActivity(ev.intent) }.onFailure {
                                        runCatching { ev.intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK); startActivity(ev.intent) }
                                    }
                            }
                        }
                    }
                    Box(Modifier.fillMaxSize()) {
                        MainScreen()
                        InAppUpdateBanner(
                            state = updateState,
                            onStartUpdate = updateManager::startUpdateFlow,
                            onOpenPermissionSettings = updateManager::openPermissionSettings,
                            onDismiss = updateManager::dismiss,
                            modifier = Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) { super.onNewIntent(intent); setIntent(intent); handleRouteAlertIntent(intent) }
    private fun handleRouteAlertIntent(intent: Intent?) { RouteAlertNotificationHelper.extractAlertFromIntent(intent)?.let { routeAlertRepository.emitOpenAlert(it); intent?.removeExtra(RouteAlertNotificationHelper.EXTRA_ALERT_ID) } }
}

// CI trigger build (1485227)
