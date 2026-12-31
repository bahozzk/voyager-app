package com.bahoz.voyager.core.alerts

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import com.bahoz.voyager.MainActivity
import com.bahoz.voyager.R
import com.bahoz.voyager.core.utils.StationNameFormatter
import java.time.format.DateTimeFormatter
import java.util.Locale

object RouteAlertNotificationHelper {
    const val CHANNEL_ID = "route_availability_alerts"
    const val EXTRA_ALERT_ID = "voyager_alert_id"
    private const val E_FROM_ID = "voyager_alert_from_id"
    private const val E_FROM_NAME = "voyager_alert_from_name"
    private const val E_FROM_LAT = "voyager_alert_from_lat"
    private const val E_FROM_LON = "voyager_alert_from_lon"
    private const val E_TO_ID = "voyager_alert_to_id"
    private const val E_TO_NAME = "voyager_alert_to_name"
    private const val E_TO_LAT = "voyager_alert_to_lat"
    private const val E_TO_LON = "voyager_alert_to_lon"
    private const val E_DATE = "voyager_alert_target_date"
    private const val E_TIME = "voyager_alert_target_time"
    private const val E_OPEN = "voyager_alert_open_time"

    fun showAvailableNotification(context: Context, alert: RouteAlert, openTimeIso: String) {
        if (context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return
        val nm = context.getSystemService(NotificationManager::class.java)
        if (!nm.areNotificationsEnabled()) return
        if (nm.getNotificationChannel(CHANNEL_ID) == null) {
            nm.createNotificationChannel(
                NotificationChannel(CHANNEL_ID, context.getString(R.string.alert_notif_channel_name), NotificationManager.IMPORTANCE_DEFAULT)
                    .apply { description = context.getString(R.string.alert_notif_channel_desc) }
            )
        }
        val tap = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_ALERT_ID, alert.id)
            putExtra(E_FROM_ID, alert.fromStationId); putExtra(E_FROM_NAME, alert.fromStationName)
            putExtra(E_FROM_LAT, alert.fromLat); putExtra(E_FROM_LON, alert.fromLon)
            putExtra(E_TO_ID, alert.toStationId); putExtra(E_TO_NAME, alert.toStationName)
            putExtra(E_TO_LAT, alert.toLat); putExtra(E_TO_LON, alert.toLon)
            putExtra(E_DATE, alert.targetDateIso); putExtra(E_TIME, alert.targetTimeIso)
            putExtra(E_OPEN, openTimeIso)
        }
        val pi = PendingIntent.getActivity(context, alert.notificationId, tap, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val dateLabel = alert.targetDate.format(DateTimeFormatter.ofPattern("d MMM yyyy", Locale.getDefault()))
        val title = context.getString(R.string.alert_notif_title, StationNameFormatter.format(alert.fromStationName), StationNameFormatter.format(alert.toStationName))
        val body = context.getString(R.string.alert_notif_body, dateLabel)
        val notif = Notification.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_train_notification)
            .setContentTitle(title).setContentText(body)
            .setStyle(Notification.BigTextStyle().bigText(body))
            .setContentIntent(pi).setAutoCancel(true).build()
        nm.notify(alert.notificationId, notif)
    }

    fun extractAlertFromIntent(intent: Intent?): RouteAlert? {
        val id = intent?.getStringExtra(EXTRA_ALERT_ID) ?: return null
        return RouteAlert(
            id = id,
            fromStationId = intent.getStringExtra(E_FROM_ID) ?: return null,
            fromStationName = intent.getStringExtra(E_FROM_NAME) ?: return null,
            fromLat = intent.getDoubleExtra(E_FROM_LAT, 0.0),
            fromLon = intent.getDoubleExtra(E_FROM_LON, 0.0),
            toStationId = intent.getStringExtra(E_TO_ID) ?: return null,
            toStationName = intent.getStringExtra(E_TO_NAME) ?: return null,
            toLat = intent.getDoubleExtra(E_TO_LAT, 0.0),
            toLon = intent.getDoubleExtra(E_TO_LON, 0.0),
            targetDateIso = intent.getStringExtra(E_DATE) ?: return null,
            targetTimeIso = intent.getStringExtra(E_TIME) ?: return null,
            openTimeOverrideIso = intent.getStringExtra(E_OPEN)
        )
    }
}
