package com.example.falcontv.data.update

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.util.concurrent.TimeUnit

/**
 * Schedules or cancels background periodic update checks via [WorkManager].
 */
object UpdateWorkScheduler {

    const val UNIQUE_PERIODIC_WORK_NAME = "falcontv_periodic_update_check"
    const val UNIQUE_IMMEDIATE_WORK_NAME = "falcontv_immediate_update_check"
    const val CHECK_INTERVAL_HOURS = 6L
    const val FLEX_INTERVAL_HOURS = 1L

    fun syncSchedule(context: Context, enabled: Boolean) {
        val appContext = context.applicationContext
        UpdateNotificationHelper.ensureNotificationChannel(appContext)
        val workManager = WorkManager.getInstance(appContext)

        if (!enabled) {
            workManager.cancelUniqueWork(UNIQUE_PERIODIC_WORK_NAME)
            UpdateNotificationHelper.cancelUpdateNotification(appContext)
            return
        }

        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        val periodicRequest = PeriodicWorkRequestBuilder<UpdateCheckWorker>(
            repeatInterval = CHECK_INTERVAL_HOURS,
            repeatIntervalTimeUnit = TimeUnit.HOURS,
            flexTimeInterval = FLEX_INTERVAL_HOURS,
            flexTimeIntervalUnit = TimeUnit.HOURS
        )
            .setConstraints(constraints)
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30L, TimeUnit.MINUTES)
            .build()

        workManager.enqueueUniquePeriodicWork(
            UNIQUE_PERIODIC_WORK_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            periodicRequest
        )
    }

    fun enqueueImmediateCheck(context: Context) {
        val appContext = context.applicationContext
        UpdateNotificationHelper.ensureNotificationChannel(appContext)
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        val request = OneTimeWorkRequestBuilder<UpdateCheckWorker>()
            .setConstraints(constraints)
            .build()

        WorkManager.getInstance(appContext).enqueueUniqueWork(
            UNIQUE_IMMEDIATE_WORK_NAME,
            ExistingWorkPolicy.REPLACE,
            request
        )
    }
}
