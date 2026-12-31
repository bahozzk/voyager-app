package com.bahoz.voyager.core.alerts

import android.app.job.JobInfo
import android.app.job.JobScheduler
import android.content.ComponentName
import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class RouteAlertScheduler @Inject constructor(
    @param:ApplicationContext private val context: Context
) {
    private val scheduler get() = context.getSystemService(JobScheduler::class.java)

    fun schedulePeriodicCheck() {
        if (scheduler.getPendingJob(JOB_ID) != null) return
        val job = JobInfo.Builder(JOB_ID, ComponentName(context, RouteAvailabilityJobService::class.java))
            .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
            .setPeriodic(TimeUnit.HOURS.toMillis(12))
            .setPersisted(true)
            .build()
        scheduler.schedule(job)
    }

    fun cancelPeriodicCheck() = scheduler.cancel(JOB_ID)

    companion object { const val JOB_ID = 74021 }
}
