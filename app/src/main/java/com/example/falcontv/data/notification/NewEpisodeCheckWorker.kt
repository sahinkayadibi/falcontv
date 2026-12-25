package com.example.falcontv.data.notification

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.falcontv.data.repository.MediaRepository
import com.example.falcontv.ui.screens.isTelevisionDevice
import kotlinx.coroutines.CancellationException
import java.util.concurrent.TimeUnit

/**
 * Periodic WorkManager worker that checks tracked series (Favorites + Continue Watching)
 * for newly added/aired episodes, persists unseen alerts for the in-app top strip, and
 * posts Android system notifications on phones/tablets.
 */
class NewEpisodeCheckWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val repository = MediaRepository(applicationContext)
        val checker = NewEpisodeChecker(
            context = applicationContext,
            repository = repository
        )

        return try {
            val checkResult = checker.checkTrackedSeries()
            if (checkResult.newlyDetected.isNotEmpty() && !isTelevisionDevice(applicationContext)) {
                val notifiedMap = repository.getNotifiedEpisodeKeys()
                checkResult.newlyDetected.forEach { episode ->
                    val alreadyNotifiedKey = notifiedMap[episode.seriesId]
                    if (!episode.episodeKey.equals(alreadyNotifiedKey, ignoreCase = true)) {
                        val posted = NewEpisodeNotificationHelper.showNewEpisodeNotification(
                            context = applicationContext,
                            episode = episode
                        )
                        if (posted) {
                            repository.markEpisodeNotified(episode.seriesId, episode.episodeKey)
                        }
                    }
                }
            }
            Result.success()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            if (runAttemptCount < MAX_RETRY_ATTEMPTS) Result.retry() else Result.success()
        }
    }

    companion object {
        private const val MAX_RETRY_ATTEMPTS = 3
    }
}

/**
 * Schedules the background periodic new-episode check via [WorkManager]
 * (every 6 hours when network is connected).
 */
object NewEpisodeWorkScheduler {

    const val UNIQUE_PERIODIC_WORK_NAME = "falcontv_periodic_new_episode_check"
    const val CHECK_INTERVAL_HOURS = 6L
    const val FLEX_INTERVAL_HOURS = 1L

    fun syncSchedule(context: Context) {
        val appContext = context.applicationContext
        NewEpisodeNotificationHelper.ensureNotificationChannel(appContext)

        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        val periodicRequest = PeriodicWorkRequestBuilder<NewEpisodeCheckWorker>(
            repeatInterval = CHECK_INTERVAL_HOURS,
            repeatIntervalTimeUnit = TimeUnit.HOURS,
            flexTimeInterval = FLEX_INTERVAL_HOURS,
            flexTimeIntervalUnit = TimeUnit.HOURS
        )
            .setConstraints(constraints)
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30L, TimeUnit.MINUTES)
            .build()

        WorkManager.getInstance(appContext).enqueueUniquePeriodicWork(
            UNIQUE_PERIODIC_WORK_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            periodicRequest
        )
    }
}
