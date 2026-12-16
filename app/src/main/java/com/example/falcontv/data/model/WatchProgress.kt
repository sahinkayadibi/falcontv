package com.example.falcontv.data.model

import java.util.Locale

/**
 * Persists playback progress for a movie or TV series episode so the user can resume
 * from the exact timestamp across app restarts.
 */
data class WatchProgress(
    val episodeKey: String,
    val contentKey: String,
    val title: String,
    val episodeTitle: String = "",
    val episodeCode: String = "",
    val episodeUrl: String,
    val contentDetailUrl: String,
    val posterUrl: String = "",
    val backdropUrl: String = "",
    val category: String = "",
    val year: String = "",
    val isSeries: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val lastWatchedAt: Long = System.currentTimeMillis()
) {
    val progressFraction: Float
        get() = if (durationMs > 0L) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f

    val isCompleted: Boolean
        get() = durationMs > 0L && (
            progressFraction >= 0.94f ||
                (progressFraction >= 0.85f && (durationMs - positionMs) <= 45_000L)
            )

    val isResumable: Boolean
        get() = positionMs >= WatchProgressHelper.MIN_SAVE_POSITION_MS && !isCompleted

    val remainingMinutes: Int
        get() = if (durationMs > positionMs) {
            (((durationMs - positionMs) / 60_000L).toInt()).coerceAtLeast(1)
        } else {
            0
        }
}

object WatchProgressHelper {
    const val MIN_SAVE_POSITION_MS = 5_000L

    /**
     * Produces a stable key for a movie or specific TV episode so minor query params
     * (like `?title=...` on TMDb movie URIs) never break resume matching.
     */
    fun normalizeEpisodeKey(url: String): String {
        val trimmed = url.trim()
        if (trimmed.isBlank()) return ""
        if (trimmed.startsWith("tmdb://movie/", ignoreCase = true)) {
            return trimmed.substringBefore('?').lowercase(Locale.ROOT)
        }
        if (trimmed.startsWith("tmdb://tv/", ignoreCase = true)) {
            val base = trimmed.substringBefore('?').lowercase(Locale.ROOT)
            val season = Regex("""season=(\d+)""").find(trimmed)?.groupValues?.getOrNull(1)
            val episode = Regex("""episode=(\d+)""").find(trimmed)?.groupValues?.getOrNull(1)
            return if (season != null && episode != null) {
                "$base?season=$season&episode=$episode"
            } else {
                base
            }
        }
        return trimmed.trimEnd('/').lowercase(Locale.ROOT)
    }

    /**
     * Produces a stable content-level key (grouping all episodes of a series under one key
     * so Home's "İzlemeye Devam Et" shows one card per series with its latest episode).
     */
    fun extractContentKey(episodeUrl: String, contentDetailUrl: String = ""): String {
        val primary = contentDetailUrl.trim().ifBlank { episodeUrl.trim() }
        if (primary.startsWith("tmdb://", ignoreCase = true)) {
            return primary.substringBefore('?').lowercase(Locale.ROOT)
        }
        if (episodeUrl.startsWith("tmdb://", ignoreCase = true)) {
            return episodeUrl.substringBefore('?').lowercase(Locale.ROOT)
        }
        return primary.trimEnd('/').lowercase(Locale.ROOT)
    }

    fun formatTimestamp(ms: Long): String {
        val totalSeconds = (ms / 1000L).coerceAtLeast(0L)
        val hours = totalSeconds / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L
        return if (hours > 0L) {
            String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(Locale.US, "%02d:%02d", minutes, seconds)
        }
    }

    fun formatRemainingLabel(progress: WatchProgress): String {
        val mins = progress.remainingMinutes
        return when {
            mins >= 60 -> {
                val h = mins / 60
                val m = mins % 60
                if (m > 0) "${h}s ${m}dk kaldı" else "${h}s kaldı"
            }
            mins > 0 -> "${mins}dk kaldı"
            else -> formatTimestamp(progress.positionMs)
        }
    }
}
