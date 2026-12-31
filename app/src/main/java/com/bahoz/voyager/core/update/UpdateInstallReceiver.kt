package com.bahoz.voyager.core.update

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller

class UpdateInstallReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val status = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)
        val message = intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE)
        when (status) {
            PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                val ci = intent.getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java)
                if (ci != null) UpdateEventBus.emit(UpdateInstallResult.PendingUserAction(ci))
                else UpdateEventBus.emit(UpdateInstallResult.Failed("Kurulum onay penceresi açılamadı"))
            }
            PackageInstaller.STATUS_SUCCESS -> UpdateEventBus.emit(UpdateInstallResult.Success)
            PackageInstaller.STATUS_FAILURE_ABORTED -> UpdateEventBus.emit(UpdateInstallResult.Failed("Kurulum iptal edildi"))
            PackageInstaller.STATUS_FAILURE_CONFLICT -> UpdateEventBus.emit(UpdateInstallResult.Failed("İmza uyuşmazlığı: farklı anahtar ile derlenmiş"))
            PackageInstaller.STATUS_FAILURE_INCOMPATIBLE -> UpdateEventBus.emit(UpdateInstallResult.Failed("Uyumsuz sürüm (versionCode artmamış olabilir)"))
            PackageInstaller.STATUS_FAILURE_STORAGE -> UpdateEventBus.emit(UpdateInstallResult.Failed("Yetersiz depolama alanı"))
            else -> UpdateEventBus.emit(UpdateInstallResult.Failed(message?.takeIf { it.isNotBlank() } ?: "Kurulum başarısız (kod: $status)"))
        }
    }
}
