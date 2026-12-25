package com.example.falcontv.data.notification

import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.falcontv.MainActivity
import com.example.falcontv.R
import com.example.falcontv.data.model.ContentItem
import com.example.falcontv.data.model.EpisodeTrackingHelper
import com.example.falcontv.data.model.UnseenNewEpisode
import com.example.falcontv.data.update.UpdateNotificationHelper
import com.example.falcontv.ui.screens.isTelevisionDevice

/**
 * Manages the Android system notification channel and tray notifications for newly
 * released episodes of tracked series on phones and tablets (never posted on TV devices).
 */
object NewEpisodeNotificationHelper {

    const val CHANNEL_ID = "falcon_new_episodes"
    const val NOTIFICATION_TITLE = "Yeni Bölüm Eklendi"
    private const val NOTIFICATION_ID_BASE = 8000
    private const val FALCON_PURPLE_ARGB = 0xFF8B5CF6.toInt()

    const val EXTRA_OPEN_SERIES_DETAIL = "com.example.falcontv.EXTRA_OPEN_SERIES_DETAIL"
    const val EXTRA_SERIES_ID = "com.example.falcontv.EXTRA_SERIES_ID"
    const val EXTRA_SERIES_DETAIL_URL = "com.example.falcontv.EXTRA_SERIES_DETAIL_URL"
    const val EXTRA_SERIES_TITLE = "com.example.falcontv.EXTRA_SERIES_TITLE"
    const val EXTRA_SERIES_POSTER_URL = "com.example.falcontv.EXTRA_SERIES_POSTER_URL"
    const val EXTRA_SERIES_CATEGORY = "com.example.falcontv.EXTRA_SERIES_CATEGORY"
    const val EXTRA_SERIES_PROVIDER_NAME = "com.example.falcontv.EXTRA_SERIES_PROVIDER_NAME"
    const val EXTRA_SERIES_YEAR = "com.example.falcontv.EXTRA_SERIES_YEAR"

    fun notificationIdForSeries(seriesId: String): Int {
        return NOTIFICATION_ID_BASE + (seriesId.hashCode() and 0x0FFF)
    }

    fun ensureNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return
        if (manager.getNotificationChannel(CHANNEL_ID) != null) return

        val channel = NotificationChannel(
            CHANNEL_ID,
            "Yeni Bölüm Bildirimleri",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Takip ettiğiniz dizilere yeni bölüm eklendiğinde bildirim gönderir."
            enableVibration(true)
            setShowBadge(true)
        }
        manager.createNotificationChannel(channel)
    }

    @SuppressLint("MissingPermission")
    fun showNewEpisodeNotification(context: Context, episode: UnseenNewEpisode): Boolean {
        if (isTelevisionDevice(context)) return false
        ensureNotificationChannel(context)
        if (!UpdateNotificationHelper.hasNotificationPermission(context)) return false

        val notificationId = notificationIdForSeries(episode.seriesId)
        val tapIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_SINGLE_TOP or
                Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_SERIES_DETAIL, true)
            putExtra(EXTRA_SERIES_ID, episode.seriesId)
            putExtra(EXTRA_SERIES_DETAIL_URL, episode.detailUrl)
            putExtra(EXTRA_SERIES_TITLE, episode.seriesTitle)
            putExtra(EXTRA_SERIES_POSTER_URL, episode.posterUrl)
            putExtra(EXTRA_SERIES_CATEGORY, episode.category.ifBlank { "Dizi" })
            putExtra(EXTRA_SERIES_PROVIDER_NAME, episode.providerName)
            putExtra(EXTRA_SERIES_YEAR, episode.year)
        }

        val pendingIntentFlags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        val contentPendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            tapIntent,
            pendingIntentFlags
        )

        val bodyText = EpisodeTrackingHelper.formatPhoneNotificationBody(episode)
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_falcon)
            .setColor(FALCON_PURPLE_ARGB)
            .setContentTitle(NOTIFICATION_TITLE)
            .setContentText(bodyText)
            .setStyle(NotificationCompat.BigTextStyle().bigText(bodyText))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_RECOMMENDATION)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setAutoCancel(true)
            .setContentIntent(contentPendingIntent)
            .build()

        return try {
            NotificationManagerCompat.from(context).notify(notificationId, notification)
            true
        } catch (_: SecurityException) {
            false
        }
    }

    fun cancelSeriesNotification(context: Context, seriesId: String) {
        if (seriesId.isBlank()) return
        runCatching {
            NotificationManagerCompat.from(context).cancel(notificationIdForSeries(seriesId))
        }
    }

    /**
     * Extracts and consumes a series detail deep-link payload from a notification tap [Intent].
     */
    fun consumeSeriesLaunchFromIntent(intent: Intent?): Pair<String, ContentItem>? {
        if (intent == null) return null
        if (!intent.getBooleanExtra(EXTRA_OPEN_SERIES_DETAIL, false)) return null

        val detailUrl = intent.getStringExtra(EXTRA_SERIES_DETAIL_URL)?.trim().orEmpty()
        val seriesId = intent.getStringExtra(EXTRA_SERIES_ID)?.trim()
            .orEmpty()
            .ifBlank { EpisodeTrackingHelper.canonicalSeriesId(detailUrl) }
        val title = intent.getStringExtra(EXTRA_SERIES_TITLE)?.trim().orEmpty()
        val posterUrl = intent.getStringExtra(EXTRA_SERIES_POSTER_URL)?.trim().orEmpty()
        val category = intent.getStringExtra(EXTRA_SERIES_CATEGORY)?.trim().orEmpty().ifBlank { "Dizi" }
        val providerName = intent.getStringExtra(EXTRA_SERIES_PROVIDER_NAME)?.trim().orEmpty()
        val year = intent.getStringExtra(EXTRA_SERIES_YEAR)?.trim().orEmpty()

        intent.removeExtra(EXTRA_OPEN_SERIES_DETAIL)
        intent.removeExtra(EXTRA_SERIES_ID)
        intent.removeExtra(EXTRA_SERIES_DETAIL_URL)
        intent.removeExtra(EXTRA_SERIES_TITLE)
        intent.removeExtra(EXTRA_SERIES_POSTER_URL)
        intent.removeExtra(EXTRA_SERIES_CATEGORY)
        intent.removeExtra(EXTRA_SERIES_PROVIDER_NAME)
        intent.removeExtra(EXTRA_SERIES_YEAR)

        if (detailUrl.isBlank()) return null

        val item = ContentItem(
            id = seriesId.ifBlank { detailUrl },
            title = title.ifBlank { "Dizi" },
            posterUrl = posterUrl,
            detailUrl = detailUrl,
            category = category,
            providerName = providerName,
            year = year
        )
        return seriesId to item
    }
}
