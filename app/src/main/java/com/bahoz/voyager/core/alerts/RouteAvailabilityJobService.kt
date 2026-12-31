package com.bahoz.voyager.core.alerts

import android.app.job.JobParameters
import android.app.job.JobService
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.*
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import javax.inject.Inject

@AndroidEntryPoint
class RouteAvailabilityJobService : JobService() {
    @Inject lateinit var repository: RouteAlertRepository
    @Inject lateinit var checker: RouteAlertChecker
    @Inject lateinit var scheduler: RouteAlertScheduler

    private var scope: CoroutineScope? = null
    @Volatile private var stopped = false

    override fun onStartJob(params: JobParameters): Boolean {
        stopped = false
        val s = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        scope = s
        s.launch {
            try {
                val today = LocalDate.now()
                val alerts = repository.getAllAlerts()
                if (alerts.isEmpty()) { scheduler.cancelPeriodicCheck(); return@launch }
                val remaining = mutableListOf<RouteAlert>()
                val fmt = DateTimeFormatter.ofPattern("HH:mm")
                for (alert in alerts) {
                    if (alert.targetDate.isBefore(today)) continue
                    val openTime = checker.findAvailableOpenTimeForAlert(alert)
                    if (openTime != null) RouteAlertNotificationHelper.showAvailableNotification(applicationContext, alert, openTime.format(fmt))
                    else remaining.add(alert)
                }
                if (remaining.size != alerts.size) repository.replaceAll(remaining)
                if (remaining.isEmpty()) scheduler.cancelPeriodicCheck()
            } finally {
                if (!stopped) jobFinished(params, false)
            }
        }
        return true
    }

    override fun onStopJob(params: JobParameters): Boolean {
        stopped = true
        scope?.cancel()
        return true
    }
}
