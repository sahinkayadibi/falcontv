package com.example.falcontv.ui.player

import com.example.falcontv.data.model.Episode
import com.example.falcontv.data.model.WatchProgressHelper

data class AdjacentEpisodes(
    val previous: Episode? = null,
    val next: Episode? = null
)

data class IntroSkipSpec(
    val label: String,
    val targetPositionMs: Long
)

/**
 * Oynatıcıda giriş/özet/jenerik atlama hesaplamaları ve dizilerde önceki/sonraki bölüm bulma yardımcısı.
 */
object PlayerPlaybackHelper {

    private const val MIN_SERIES_DURATION_MS = 300_000L     // 5 dk
    private const val MIN_MOVIE_DURATION_MS = 600_000L      // 10 dk

    private const val SERIES_INTRO_WINDOW_START_MS = 4_000L
    private const val SERIES_INTRO_WINDOW_END_MS = 55_000L
    private const val SERIES_INTRO_JUMP_MS = 35_000L
    private const val SERIES_INTRO_MAX_TARGET_MS = 70_000L

    private const val MOVIE_INTRO_WINDOW_START_MS = 3_000L
    private const val MOVIE_INTRO_WINDOW_END_MS = 25_000L
    private const val MOVIE_INTRO_JUMP_MS = 20_000L
    private const val MOVIE_INTRO_MAX_TARGET_MS = 35_000L

    private const val CREDITS_WINDOW_BEFORE_END_MS = 50_000L

    private val SEASON_EPISODE_REGEX = Regex(
        """(?:s|sezon\s*)(\d+)\D*(?:b|e|bölüm\s*|bolum\s*)(\d+)""",
        RegexOption.IGNORE_CASE
    )
    private val EPISODE_ONLY_REGEX = Regex(
        """(?:bölüm|bolum|episode|ep\.?)\s*(\d+)|(\d+)\s*\.?\s*(?:bölüm|bolum)""",
        RegexOption.IGNORE_CASE
    )

    /**
     * Giriş/özet atlama butonunun gösterilip gösterilmeyeceğini ve hedef süresini hesaplar.
     * Kullanıcı bir kez atladıysa ([hasAlreadySkippedIntro] == true) bir daha asla görünmez.
     * Aşırı süre atlamasını önlemek için filmde +20 sn (tavan 35 sn), dizide +35 sn (tavan 70 sn) uygular.
     */
    fun resolveIntroSkipSpec(
        skipEnabled: Boolean,
        hasReachedReady: Boolean,
        hasAlreadySkippedIntro: Boolean,
        isSeries: Boolean,
        currentPositionMs: Long,
        totalDurationMs: Long
    ): IntroSkipSpec? {
        if (!skipEnabled || !hasReachedReady || hasAlreadySkippedIntro) return null

        val minDuration = if (isSeries) MIN_SERIES_DURATION_MS else MIN_MOVIE_DURATION_MS
        if (totalDurationMs < minDuration) return null

        val windowStart = if (isSeries) SERIES_INTRO_WINDOW_START_MS else MOVIE_INTRO_WINDOW_START_MS
        val windowEnd = if (isSeries) SERIES_INTRO_WINDOW_END_MS else MOVIE_INTRO_WINDOW_END_MS
        if (currentPositionMs !in windowStart..windowEnd) return null

        val jumpMs = if (isSeries) SERIES_INTRO_JUMP_MS else MOVIE_INTRO_JUMP_MS
        val maxTargetMs = if (isSeries) SERIES_INTRO_MAX_TARGET_MS else MOVIE_INTRO_MAX_TARGET_MS

        val rawTarget = (currentPositionMs + jumpMs).coerceAtMost(maxTargetMs)
        val safeTarget = rawTarget.coerceAtMost((totalDurationMs - 5_000L).coerceAtLeast(currentPositionMs))
        val effectiveJumpSec = ((safeTarget - currentPositionMs) / 1_000L).toInt()
        if (effectiveJumpSec < 10) return null

        val label = if (isSeries) {
            "Girişi Atla (+$effectiveJumpSec sn)"
        } else {
            "Girişi Atla (+$effectiveJumpSec sn)"
        }
        return IntroSkipSpec(
            label = label,
            targetPositionMs = safeTarget
        )
    }

    /**
     * Bölüm sonundaki jenerik atla / sonraki bölüm butonunun gösterilip gösterilmeyeceğini belirler.
     */
    fun shouldShowCreditsSkip(
        skipEnabled: Boolean,
        hasReachedReady: Boolean,
        hasAlreadySkippedCredits: Boolean,
        hasNextEpisode: Boolean,
        currentPositionMs: Long,
        totalDurationMs: Long
    ): Boolean {
        if (!skipEnabled || !hasReachedReady || hasAlreadySkippedCredits || !hasNextEpisode) return false
        if (totalDurationMs < MIN_SERIES_DURATION_MS) return false
        val remainingMs = totalDurationMs - currentPositionMs
        return remainingMs in 1_000L..CREDITS_WINDOW_BEFORE_END_MS
    }

    /**
     * Bir dizideki mevcut bölümün önceki ve sonraki bölümlerini bulur.
     * Bölüm listesi ters sıralı (yeniden eskiye) gelse bile sezon/bölüm numarasına göre doğru yönü bulur.
     */
    fun findAdjacentEpisodes(
        episodes: List<Episode>,
        currentEpisodeUrl: String
    ): AdjacentEpisodes {
        if (episodes.size <= 1 || currentEpisodeUrl.isBlank()) return AdjacentEpisodes()

        val ordered = normalizeEpisodeOrderAscending(episodes)
        val currentKey = WatchProgressHelper.normalizeEpisodeKey(currentEpisodeUrl)
        val currentIndex = ordered.indexOfFirst {
            WatchProgressHelper.normalizeEpisodeKey(it.url) == currentKey
        }
        if (currentIndex == -1) return AdjacentEpisodes()

        val prev = if (currentIndex > 0) ordered[currentIndex - 1] else null
        val next = if (currentIndex < ordered.lastIndex) ordered[currentIndex + 1] else null
        return AdjacentEpisodes(previous = prev, next = next)
    }

    private fun normalizeEpisodeOrderAscending(episodes: List<Episode>): List<Episode> {
        val parsed = episodes.map { ep -> ep to parseSeasonEpisodePair(ep) }
        val firstKey = parsed.firstOrNull { it.second != null }?.second
        val lastKey = parsed.lastOrNull { it.second != null }?.second
        if (firstKey != null && lastKey != null && comparePairs(firstKey, lastKey) > 0) {
            return episodes.asReversed()
        }
        return episodes
    }

    private fun parseSeasonEpisodePair(episode: Episode): Pair<Int, Int>? {
        val text = "${episode.episodeCode} ${episode.title}"
        SEASON_EPISODE_REGEX.find(text)?.let { match ->
            val s = match.groupValues[1].toIntOrNull()
            val e = match.groupValues[2].toIntOrNull()
            if (s != null && e != null) return s to e
        }
        EPISODE_ONLY_REGEX.find(text)?.let { match ->
            val e = match.groupValues[1].toIntOrNull() ?: match.groupValues[2].toIntOrNull()
            if (e != null) return 1 to e
        }
        return null
    }

    private fun comparePairs(a: Pair<Int, Int>, b: Pair<Int, Int>): Int {
        return if (a.first != b.first) a.first.compareTo(b.first) else a.second.compareTo(b.second)
    }

    /**
     * Genişlik ve yüksekliği (sinemaskop 1920x800 1080p ve 3840x1600 4K dahil) standart kalite basamağına normalize eder.
     */
    fun effectiveQualityTier(width: Int, height: Int): Int {
        return when {
            height >= 2000 || width >= 3500 -> 2160
            height >= 1400 || width >= 2400 -> 1440
            height >= 1000 || width >= 1700 -> 1080
            height >= 680 || width >= 1150 -> 720
            height >= 460 || width >= 800 -> 480
            height > 0 -> height
            else -> 0
        }
    }

    /**
     * Kalite seçici ve özet rozetleri için genişlik+yükseklik tabanlı kısa kalite etiketi üretir.
     */
    fun formatQualityTierLabel(width: Int, height: Int): String? {
        val tier = effectiveQualityTier(width, height)
        return when {
            tier >= 2160 -> "2160p (4K)"
            tier >= 1440 -> "1440p"
            tier >= 1080 -> "1080p"
            tier >= 720 -> "720p"
            tier >= 480 -> "480p"
            tier > 0 -> "${tier}p"
            else -> null
        }
    }

    /**
     * Kalite seçici listesindeki satır etiketini (çözünürlük sınıfı + opsiyonel bitrate) üretir.
     */
    fun formatQualityOptionLabel(width: Int, height: Int, bitrate: Int): String {
        val base = formatQualityTierLabel(width, height) ?: if (height > 0) "${height}p" else "Video"
        return if (bitrate > 0) {
            "$base (${String.format(java.util.Locale.US, "%.1f", bitrate / 1_000_000f)} Mbps)"
        } else {
            base
        }
    }

    /**
     * Oynatıcı sağ üst köşesinde gösterilecek kompakt çözünürlük etiketini üretir.
     */
    fun formatQualityBadge(width: Int, height: Int): String? {
        val tier = effectiveQualityTier(width, height)
        return when {
            tier >= 2160 -> "4K UHD"
            tier >= 1440 -> "1440p QHD"
            tier >= 1080 -> "1080p FHD"
            tier >= 720 -> "720p HD"
            tier >= 480 -> "480p SD"
            tier > 0 -> "${tier}p"
            else -> null
        }
    }

    /**
     * URL veya kaynak etiketinden tahmini çözünürlük ipucu çıkarır (tekli MP4/HLS yedek tespiti).
     */
    fun inferResolutionHintFromText(text: String): Pair<Int, Int> {
        val lower = text.lowercase()
        return when {
            Regex("""(?<![a-z0-9])(2160p|4k|uhd)(?![a-z0-9])""").containsMatchIn(lower) -> 3840 to 2160
            Regex("""(?<![a-z0-9])(1440p|2k|qhd)(?![a-z0-9])""").containsMatchIn(lower) -> 2560 to 1440
            Regex("""(?<![a-z0-9])(1080p|fhd|full\s*hd)(?![a-z0-9])""").containsMatchIn(lower) -> 1920 to 1080
            Regex("""(?<![a-z0-9])720p(?![a-z0-9])""").containsMatchIn(lower) -> 1280 to 720
            Regex("""(?<![a-z0-9])480p(?![a-z0-9])""").containsMatchIn(lower) -> 854 to 480
            else -> 0 to 0
        }
    }

    /**
     * Kullanıcının kalite tercihine göre arka planda bulunan yeni bir kaynağa
     * kesintisiz otomatik yükseltme yapılıp yapılmayacağını belirler.
     */
    fun shouldAutoUpgradeQuality(
        preference: com.example.falcontv.data.model.VideoQualityPreference,
        currentWidth: Int,
        currentHeight: Int,
        candidateWidth: Int,
        candidateHeight: Int,
        isManualQualityOverride: Boolean
    ): Boolean {
        if (isManualQualityOverride) return false
        if (preference == com.example.falcontv.data.model.VideoQualityPreference.LOW) return false

        val currentTier = effectiveQualityTier(currentWidth, currentHeight)
        val candidateTier = effectiveQualityTier(candidateWidth, candidateHeight)
        if (currentTier <= 0 || candidateTier <= 0) return false

        return candidateTier > currentTier
    }
}
