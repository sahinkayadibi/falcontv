package com.example.falcontv.data.update

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.falcontv.BuildConfig
import com.example.falcontv.data.repository.MediaRepository
import kotlinx.coroutines.CancellationException

/**
 * Periodic WorkManager worker that checks for a newer Falcon TV release even when
 * the app is closed and posts a system status bar notification when a new version is found.
 */
class UpdateCheckWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val repository = MediaRepository(applicationContext)
        val settings = repository.getAppSettings()
        if (!settings.autoCheckUpdates) {
            return Result.success()
        }

        val feedUrl = settings.updateFeedUrl.ifBlank { AppUpdateHelper.DEFAULT_UPDATE_FEED_URL }
        val updateManager = AppUpdateManager(applicationContext)

        return try {
            val checkResult = updateManager.checkForUpdate(
                feedUrl = feedUrl,
                currentVersionCode = BuildConfig.VERSION_CODE,
                currentVersionName = BuildConfig.VERSION_NAME
            )

            checkResult.fold(
                onSuccess = { info ->
                    if (info != null && UpdateNotificationHelper.shouldNotifyForVersion(
                            candidateVersionName = info.versionName,
                            lastNotifiedVersion = settings.lastNotifiedUpdateVersion,
                            dismissedVersion = settings.dismissedUpdateVersion,
                            isMandatory = info.mandatory
                        )
                    ) {
                        val posted = UpdateNotificationHelper.showUpdateAvailableNotification(
                            context = applicationContext,
                            info = info
                        )
                        if (posted) {
                            repository.saveAppSettings(
                                settings.copy(lastNotifiedUpdateVersion = info.versionName),
                                updateTimestamp = false
                            )
                        }
                    }
                    Result.success()
                },
                onFailure = {
                    if (runAttemptCount < MAX_RETRY_ATTEMPTS) Result.retry() else Result.success()
                }
            )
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
