package com.example.falcontv

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.falcontv.data.repository.MediaRepository
import com.example.falcontv.data.update.AppUpdateHelper
import com.example.falcontv.data.update.AppUpdateManager
import com.example.falcontv.ui.screens.isTelevisionDevice
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

/**
 * WorkManager worker executing periodic background checks for new app updates and content releases.
 * Posts system notification when updates or new content are found while app is closed.
 */
class FalconBackgroundWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    private val prefs: SharedPreferences by lazy {
        applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        try {
            ensureNotificationChannel()

            // 1. GitHub Releases API üzerinden son sürümü kontrol et
            checkAppUpdate()

            // 2. Uzak JSON kaynağındaki yeni içerikleri kontrol et
            checkNewContent()

            Result.success()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            if (runAttemptCount < MAX_RETRY_ATTEMPTS) Result.retry() else Result.success()
        }
    }

    private suspend fun checkAppUpdate() {
        val repository = MediaRepository(applicationContext)
        val settings = repository.getAppSettings()
        if (!settings.autoCheckUpdates) return

        val feedUrl = settings.updateFeedUrl.ifBlank { AppUpdateHelper.DEFAULT_UPDATE_FEED_URL }
        val updateManager = AppUpdateManager(applicationContext)

        val checkResult = updateManager.checkForUpdate(
            feedUrl = feedUrl,
            currentVersionCode = BuildConfig.VERSION_CODE,
            currentVersionName = BuildConfig.VERSION_NAME
        )

        checkResult.getOrNull()?.let { info ->
            val lastNotifiedVersion = prefs.getString(KEY_LAST_NOTIFIED_VERSION, "") ?: ""
            if (!info.versionName.equals(lastNotifiedVersion, ignoreCase = true)) {
                val title = "Yeni Falcon TV Güncellemesi Hazır"
                val contentText = "v${info.versionName} sürümü yayınlandı. İndirmek için dokunun."
                val posted = sendNotification(
                    notificationId = NOTIFICATION_ID_UPDATE,
                    title = title,
                    message = contentText,
                    extraKey = EXTRA_OPEN_UPDATE
                )
                if (posted) {
                    prefs.edit().putString(KEY_LAST_NOTIFIED_VERSION, info.versionName).apply()
                }
            }
        }
    }

    private fun checkNewContent() {
        val repository = MediaRepository(applicationContext)
        val jsonUrl = repository.getSavedJsonUrl()
        if (jsonUrl.isBlank() || !jsonUrl.startsWith("http", ignoreCase = true)) return

        try {
            val client = OkHttpClient.Builder()
                .connectTimeout(15, TimeUnit.SECONDS)
                .readTimeout(15, TimeUnit.SECONDS)
                .build()

            val request = Request.Builder()
                .url(jsonUrl)
                .header("User-Agent", "FalconTV-Android/${BuildConfig.VERSION_NAME}")
                .build()

            client.newCall(request).execute().use { response ->
                if (response.isSuccessful) {
                    val bodyStr = response.body?.string().orEmpty()
                    if (bodyStr.isNotBlank()) {
                        val contentHash = bodyStr.hashCode().toString()
                        val lastNotifiedHash = prefs.getString(KEY_LAST_CONTENT_HASH, "") ?: ""

                        if (lastNotifiedHash.isNotBlank() && contentHash != lastNotifiedHash) {
                            val title = "Falcon TV - Yeni İçerik Eklendi"
                            val contentText = "Kitaplığa yeni film ve diziler eklendi. Hemen keşfet!"
                            val posted = sendNotification(
                                notificationId = NOTIFICATION_ID_CONTENT,
                                title = title,
                                message = contentText,
                                extraKey = EXTRA_OPEN_CONTENT
                            )
                            if (posted) {
                                prefs.edit().putString(KEY_LAST_CONTENT_HASH, contentHash).apply()
                            }
                        } else if (lastNotifiedHash.isBlank()) {
                            // İlk kontrolde mevcut hash'i kaydediyoruz
                            prefs.edit().putString(KEY_LAST_CONTENT_HASH, contentHash).apply()
                        }
                    }
                }
            }
        } catch (_: Exception) {
            // Ağ hatalarında sessizce geç
        }
    }

    private fun ensureNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: return
            if (manager.getNotificationChannel(CHANNEL_ID) == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "Falcon TV Arka Plan Bildirimleri",
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = "Yeni sürüm ve içerik güncellemeleri hakkında bildirim gönderir."
                    enableVibration(true)
                    setShowBadge(true)
                }
                manager.createNotificationChannel(channel)
            }
        }
    }

    @SuppressLint("MissingPermission")
    private fun sendNotification(
        notificationId: Int,
        title: String,
        message: String,
        extraKey: String? = null
    ): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(
                    applicationContext,
                    Manifest.permission.POST_NOTIFICATIONS
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                return false
            }
        }

        val intent = Intent(applicationContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            if (!extraKey.isNullOrBlank()) {
                putExtra(extraKey, true)
            }
        }

        val pendingIntent = PendingIntent.getActivity(
            applicationContext,
            notificationId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(applicationContext, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_falcon)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setCategory(NotificationCompat.CATEGORY_RECOMMENDATION)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        return try {
            NotificationManagerCompat.from(applicationContext).notify(notificationId, notification)
            true
        } catch (_: Exception) {
            false
        }
    }

    companion object {
        const val PREFS_NAME = "falcon_background_worker_prefs"
        const val KEY_LAST_NOTIFIED_VERSION = "last_notified_version"
        const val KEY_LAST_CONTENT_HASH = "last_content_hash"

        const val CHANNEL_ID = "falcon_bg_worker_channel"
        const val NOTIFICATION_ID_UPDATE = 8001
        const val NOTIFICATION_ID_CONTENT = 8002

        const val EXTRA_OPEN_UPDATE = "com.example.falcontv.EXTRA_OPEN_UPDATE"
        const val EXTRA_OPEN_CONTENT = "com.example.falcontv.EXTRA_OPEN_CONTENT"

        const val WORK_NAME = "falcon_background_worker"
        private const val MAX_RETRY_ATTEMPTS = 3

        /**
         * Schedules periodic background work using WorkManager.
         * Runs every 6 hours, only on mobile devices (not TV).
         */
        fun schedule(context: Context) {
            val appContext = context.applicationContext
            if (isTelevisionDevice(appContext)) {
                return
            }

            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()

            val request = PeriodicWorkRequestBuilder<FalconBackgroundWorker>(
                repeatInterval = 6L,
                repeatIntervalTimeUnit = TimeUnit.HOURS
            )
                .setConstraints(constraints)
                .build()

            WorkManager.getInstance(appContext).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }
    }
}
