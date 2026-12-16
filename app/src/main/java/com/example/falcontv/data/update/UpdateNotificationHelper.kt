package com.example.falcontv.data.update

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import com.example.falcontv.MainActivity
import com.example.falcontv.R

/**
 * Manages the Android system notification channel and tray notifications
 * for background app update checks executed by [UpdateCheckWorker].
 */
object UpdateNotificationHelper {

    const val CHANNEL_ID = "falcon_app_updates"
    const val NOTIFICATION_ID = 7001
    const val EXTRA_OPEN_UPDATE_CHECK = "com.example.falcontv.EXTRA_OPEN_UPDATE_CHECK"
    const val EXTRA_UPDATE_VERSION_NAME = "com.example.falcontv.EXTRA_UPDATE_VERSION_NAME"

    const val NOTIFICATION_TITLE = "Falcon TV yeni sürüm hazır"

    fun ensureNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return
        val existing = manager.getNotificationChannel(CHANNEL_ID)
        if (existing != null) return

        val channel = NotificationChannel(
            CHANNEL_ID,
            "Uygulama Güncellemeleri",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Yeni Falcon TV sürümü yayınlandığında bildirim gönderir."
            enableVibration(true)
            setShowBadge(true)
        }
        manager.createNotificationChannel(channel)
    }

    fun hasNotificationPermission(context: Context): Boolean {
        val runtimeGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
        return runtimeGranted && NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    fun buildAppNotificationSettingsIntent(context: Context): Intent {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        } else {
            Intent(
                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                "package:${context.packageName}".toUri()
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    /**
     * Prevents notifying the user repeatedly for the same release version or for a
     * non-mandatory version they explicitly dismissed with "Sonra Hatırlat".
     */
    fun shouldNotifyForVersion(
        candidateVersionName: String,
        lastNotifiedVersion: String,
        dismissedVersion: String,
        isMandatory: Boolean
    ): Boolean {
        val candidate = AppUpdateHelper.normalizeVersionLabel(candidateVersionName)
        if (candidate.isBlank()) return false

        val normalizedLastNotified = AppUpdateHelper.normalizeVersionLabel(lastNotifiedVersion)
        if (normalizedLastNotified.isNotBlank() && candidate.equals(normalizedLastNotified, ignoreCase = true)) {
            return false
        }

        val normalizedDismissed = AppUpdateHelper.normalizeVersionLabel(dismissedVersion)
        if (!isMandatory && normalizedDismissed.isNotBlank() && candidate.equals(normalizedDismissed, ignoreCase = true)) {
            return false
        }

        return true
    }

    fun buildNotificationContentText(info: AppUpdateInfo): String {
        val versionLabel = AppUpdateHelper.normalizeVersionLabel(info.versionName)
        val sizePart = AppUpdateHelper.formatByteSize(info.apkSizeBytes)
            .takeIf { it.isNotBlank() }
            ?.let { " ($it)" }
            .orEmpty()
        return "v$versionLabel sürümü yayınlandı$sizePart. İndirmek için dokunun."
    }

    fun buildNotificationBigText(info: AppUpdateInfo): String {
        val summary = buildNotificationContentText(info)
        val notes = info.releaseNotes
            .lineSequence()
            .map { it.trim() }
            .filter { it.isNotBlank() && !it.startsWith("versionCode", ignoreCase = true) }
            .joinToString("\n")
            .take(240)
        return if (notes.isNotBlank()) "$summary\n\n$notes" else summary
    }

    @SuppressLint("MissingPermission")
    fun showUpdateAvailableNotification(context: Context, info: AppUpdateInfo): Boolean {
        ensureNotificationChannel(context)
        if (!hasNotificationPermission(context)) return false

        val tapIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_SINGLE_TOP or
                Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_UPDATE_CHECK, true)
            putExtra(EXTRA_UPDATE_VERSION_NAME, info.versionName)
        }

        val pendingIntentFlags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        val contentPendingIntent = PendingIntent.getActivity(
            context,
            NOTIFICATION_ID,
            tapIntent,
            pendingIntentFlags
        )

        val shortText = buildNotificationContentText(info)
        val expandedText = buildNotificationBigText(info)

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_falcon)
            .setContentTitle(NOTIFICATION_TITLE)
            .setContentText(shortText)
            .setStyle(NotificationCompat.BigTextStyle().bigText(expandedText))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_RECOMMENDATION)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setAutoCancel(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(contentPendingIntent)
            .addAction(
                R.drawable.ic_notification_falcon,
                "Güncelle",
                contentPendingIntent
            )
            .build()

        return try {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
            true
        } catch (_: SecurityException) {
            false
        }
    }

    fun cancelUpdateNotification(context: Context) {
        runCatching {
            NotificationManagerCompat.from(context).cancel(NOTIFICATION_ID)
        }
    }
}
