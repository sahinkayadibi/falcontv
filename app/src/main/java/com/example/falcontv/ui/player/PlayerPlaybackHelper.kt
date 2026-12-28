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

    /**
     * Dizi bölümlerini sezon numarasına göre gruplar ve her sezon içindeki bölümleri artan sırada döndürür.
     */
    fun groupEpisodesBySeason(episodes: List<Episode>): Map<Int, List<Episode>> {
        if (episodes.isEmpty()) return emptyMap()
        val ordered = normalizeEpisodeOrderAscending(episodes)
        return ordered.groupBy { episode ->
            parseSeasonEpisodePair(episode)?.first ?: extractSeasonNumberFallback(episode) ?: 1
        }.toSortedMap()
    }

    /**
     * Mevcut oynatılan bölüm URL'sinin bulunduğu sezon numarasını döndürür.
     */
    fun findSeasonForEpisode(
        episodesBySeason: Map<Int, List<Episode>>,
        currentEpisodeUrl: String
    ): Int {
        if (episodesBySeason.isEmpty()) return 1
        if (currentEpisodeUrl.isNotBlank()) {
            val currentKey = WatchProgressHelper.normalizeEpisodeKey(currentEpisodeUrl)
            for ((season, list) in episodesBySeason) {
                if (list.any { WatchProgressHelper.normalizeEpisodeKey(it.url) == currentKey }) {
                    return season
                }
            }
        }
        return episodesBySeason.keys.firstOrNull() ?: 1
    }

    /**
     * Bölüm numarası (örn. "1. Bölüm") ve temiz bölüm başlığını (örn. "Pilot") döndürür.
     */
    fun formatEpisodeDisplayInfo(
        episode: Episode,
        fallbackIndexInSeason: Int
    ): Pair<String, String> {
        val parsed = parseSeasonEpisodePair(episode)
        val epNum = parsed?.second ?: (fallbackIndexInSeason + 1)
        val numberBadge = "$epNum. Bölüm"

        val rawTitle = episode.title.trim()
        val cleanedTitle = rawTitle
            .replace(Regex("""^(?:s\d+\s*[-•.:]?\s*)?(?:b|e)\d+\s*[-•.:|]*\s*""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""^\d+\s*\.?\s*sezon\s*\d+\s*\.?\s*b[öo]l[üu]m\s*[-•.:|]*\s*""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""^\d+\s*\.?\s*b[öo]l[üu]m\s*[-•.:|]*\s*""", RegexOption.IGNORE_CASE), "")
            .trim()
        val displayTitle = cleanedTitle.ifBlank {
            rawTitle.ifBlank { episode.episodeCode.ifBlank { numberBadge } }
        }
        return numberBadge to displayTitle
    }

    /**
     * Sonraki Bölüm geri sayım kartında gösterilecek kısa başlığı üretir.
     */
    fun formatNextEpisodeCardTitle(episode: Episode?): String {
        if (episode == null) return "Sonraki Bölüm"
        val parsed = parseSeasonEpisodePair(episode)
        val prefix = when {
            parsed != null -> "S${parsed.first} B${parsed.second}"
            episode.episodeCode.isNotBlank() -> episode.episodeCode.trim()
            else -> ""
        }
        val (_, cleanTitle) = formatEpisodeDisplayInfo(episode, fallbackIndexInSeason = 0)
        return when {
            prefix.isNotBlank() && cleanTitle.isNotBlank() &&
                !cleanTitle.equals(prefix, ignoreCase = true) -> "$prefix • $cleanTitle"
            cleanTitle.isNotBlank() -> cleanTitle
            prefix.isNotBlank() -> prefix
            else -> "Sonraki Bölüm"
        }
    }

    /**
     * İzlenen bölümün bitmesine son 40 saniye (veya sürenin son %3'ü) kaldığında
     * sonraki bölüm geri sayım kartının gösterilip gösterilmeyeceğini belirler.
     */
    fun shouldShowAutoNextCountdown(
        isSeries: Boolean,
        hasNextEpisode: Boolean,
        hasReachedReady: Boolean,
        isDismissedForEpisode: Boolean,
        currentPositionMs: Long,
        totalDurationMs: Long
    ): Boolean {
        if (!isSeries || !hasNextEpisode || !hasReachedReady || isDismissedForEpisode) return false
        if (totalDurationMs < 20_000L || currentPositionMs <= 0L) return false
        val remainingMs = (totalDurationMs - currentPositionMs).coerceAtLeast(0L)
        if (remainingMs <= 0L) return false
        val threePercentMs = (totalDurationMs * 0.03).toLong()
        val triggerWindowMs = if (totalDurationMs >= 60_000L) {
            maxOf(40_000L, threePercentMs)
        } else {
            minOf(40_000L, maxOf(threePercentMs, (totalDurationMs * 0.20).toLong()))
        }
        return remainingMs <= triggerWindowMs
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
        // Fallback: TMDB episode URL query params (?season=2&episode=5)
        val urlSeason = Regex("""[?&]season=(\d+)""", RegexOption.IGNORE_CASE).find(episode.url)?.groupValues?.get(1)?.toIntOrNull()
        val urlEp = Regex("""[?&]episode=(\d+)""", RegexOption.IGNORE_CASE).find(episode.url)?.groupValues?.get(1)?.toIntOrNull()
        if (urlSeason != null && urlEp != null) return urlSeason to urlEp

        EPISODE_ONLY_REGEX.find(text)?.let { match ->
            val e = match.groupValues[1].toIntOrNull() ?: match.groupValues[2].toIntOrNull()
            if (e != null) return 1 to e
        }
        return null
    }

    private fun extractSeasonNumberFallback(episode: Episode): Int? {
        val text = "${episode.episodeCode} ${episode.title}"
        return Regex("""(?:s|sezon\s*)(\d+)""", RegexOption.IGNORE_CASE)
            .find(text)?.groupValues?.getOrNull(1)?.toIntOrNull()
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

    const val MAX_UPGRADE_DURATION_DIFF_MS = 5_000L
    const val SILENT_UPGRADE_MAX_POSITION_MS = 20_000L

    private val DUAL_AUDIO_REGEX = Regex(
        """(?i)(çift\s*dil|cift\s*dil|\bdual\b|dublaj\s*[/+&]\s*altyaz|altyaz[ıi]\s*[/+&]\s*dublaj|\btr\s*[/+&]\s*en\b|\ben\s*[/+&]\s*tr\b)"""
    )
    private val DUBBED_AUDIO_REGEX = Regex(
        """(?i)(dublaj|\bdubbed\b|(?<![a-z0-9])tr\s*dub(?![a-z0-9])|\(\s*dub\s*\))"""
    )
    private val SUBTITLED_AUDIO_REGEX = Regex(
        """(?i)(altyaz[ıi]l[ıi]?|\bsubtitled\b|\borijinal\b|\boriginal\b|(?<![a-z0-9])en\s*sub(?![a-z0-9])|\bingilizce\b|\benglish\b)"""
    )

    /**
     * Kaynak etiketi, kategori, ses track ipuçları veya URL üzerinden ses/dublaj türünü sınıflandırır.
     */
    fun classifyStreamAudioKind(vararg hints: String?): StreamAudioKind {
        val combined = hints
            .asSequence()
            .filterNotNull()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .joinToString(" ")
        if (combined.isBlank()) return StreamAudioKind.UNKNOWN

        if (DUAL_AUDIO_REGEX.containsMatchIn(combined)) return StreamAudioKind.DUAL
        val hasDub = DUBBED_AUDIO_REGEX.containsMatchIn(combined)
        val hasSub = SUBTITLED_AUDIO_REGEX.containsMatchIn(combined)
        return when {
            hasDub && hasSub -> StreamAudioKind.DUAL
            hasDub -> StreamAudioKind.DUBBED
            hasSub -> StreamAudioKind.SUBTITLED
            else -> StreamAudioKind.UNKNOWN
        }
    }

    /**
     * Mevcut oynatılan kaynak ile aday 1080p kaynağın ses/dublaj uyumunu değerlendirir.
     * Dublaj ↔ Altyazılı çelişkisini kesin olarak reddeder ([AudioCompatibility.MISMATCH]).
     */
    fun evaluateAudioCompatibility(
        currentKind: StreamAudioKind,
        candidateKind: StreamAudioKind
    ): AudioCompatibility {
        if (currentKind == StreamAudioKind.UNKNOWN || candidateKind == StreamAudioKind.UNKNOWN) {
            return AudioCompatibility.UNCERTAIN
        }
        if (currentKind == candidateKind) return AudioCompatibility.MATCH
        if (currentKind == StreamAudioKind.DUAL || candidateKind == StreamAudioKind.DUAL) {
            return AudioCompatibility.MATCH
        }
        return AudioCompatibility.MISMATCH
    }

    /**
     * Mevcut video süresi ile aday kaynağın süresini karşılaştırır.
     * Her iki süre de doğrulanabiliyorsa fark en fazla [maxDiffMs] (varsayılan 5 sn) olmalıdır.
     */
    fun evaluateDurationCompatibility(
        currentDurationMs: Long,
        candidateDurationMs: Long,
        maxDiffMs: Long = MAX_UPGRADE_DURATION_DIFF_MS
    ): DurationCompatibility {
        if (currentDurationMs <= 0L || candidateDurationMs <= 0L) {
            return DurationCompatibility.UNCERTAIN
        }
        return if (kotlin.math.abs(candidateDurationMs - currentDurationMs) <= maxDiffMs) {
            DurationCompatibility.MATCH
        } else {
            DurationCompatibility.MISMATCH
        }
    }

    /**
     * Fire TV dostu arka plan 1080p taramasının yalnızca 4 ön koşulun tamamı sağlandığında başlamasını garanti eder:
     * 1) Aktif kalite katmanı < 1080p,
     * 2) Kullanıcı ayarı AUTO veya HIGHEST,
     * 3) Manuel kalite override veya manuel kaynak seçimi yapılmamış,
     * 4) Mevcut akışta zaten 1080p track bulunmuyor (varsa ABR halleder).
     */
    fun shouldStartBackground1080pScan(
        preference: com.example.falcontv.data.model.VideoQualityPreference,
        activeWidth: Int,
        activeHeight: Int,
        maxAvailableTrackTier: Int,
        isManualQualityOverride: Boolean,
        isManualSourceSelection: Boolean
    ): Boolean {
        if (preference == com.example.falcontv.data.model.VideoQualityPreference.LOW) return false
        if (isManualQualityOverride || isManualSourceSelection) return false
        if (maxAvailableTrackTier >= 1080) return false
        val activeTier = effectiveQualityTier(activeWidth, activeHeight)
        if (activeTier <= 0 || activeTier >= 1080) return false
        return true
    }

    /**
     * Arka planda bulunan 1080p+ aday kaynak için güvenli geçiş kararını verir:
     * - [QualityUpgradeDecision.SILENT_AUTO_SWITCH]: İlk 20 sn içindeyse VE dil + süre (<= 5 sn) uyumu doğrulandıysa.
     * - [QualityUpgradeDecision.PROMPT_USER]: 20 sn geçtiyse veya dil/süre kesin doğrulanamadıysa (çelişki yoksa).
     * - [QualityUpgradeDecision.REJECT]: < 1080p, manuel override/kaynak, LOW ayarı, mevcut akışta zaten 1080p varsa veya dil/süre uyumsuzsa.
     */
    fun decideBackground1080pUpgrade(
        preference: com.example.falcontv.data.model.VideoQualityPreference,
        currentWidth: Int,
        currentHeight: Int,
        maxAvailableTrackTier: Int,
        candidateWidth: Int,
        candidateHeight: Int,
        isManualQualityOverride: Boolean,
        isManualSourceSelection: Boolean,
        currentPositionMs: Long,
        currentDurationMs: Long,
        candidateDurationMs: Long,
        currentAudioKind: StreamAudioKind,
        candidateAudioKind: StreamAudioKind
    ): QualityUpgradeDecision {
        if (!shouldStartBackground1080pScan(
                preference = preference,
                activeWidth = currentWidth,
                activeHeight = currentHeight,
                maxAvailableTrackTier = maxAvailableTrackTier,
                isManualQualityOverride = isManualQualityOverride,
                isManualSourceSelection = isManualSourceSelection
            )
        ) {
            return QualityUpgradeDecision.REJECT
        }

        val currentTier = effectiveQualityTier(currentWidth, currentHeight)
        val candidateTier = effectiveQualityTier(candidateWidth, candidateHeight)
        if (candidateTier < 1080 || candidateTier <= currentTier) {
            return QualityUpgradeDecision.REJECT
        }

        val audioCompat = evaluateAudioCompatibility(currentAudioKind, candidateAudioKind)
        if (audioCompat == AudioCompatibility.MISMATCH) {
            return QualityUpgradeDecision.REJECT
        }

        val durationCompat = evaluateDurationCompatibility(currentDurationMs, candidateDurationMs)
        if (durationCompat == DurationCompatibility.MISMATCH) {
            return QualityUpgradeDecision.REJECT
        }

        val withinSilentWindow = currentPositionMs in 0L..SILENT_UPGRADE_MAX_POSITION_MS
        return if (withinSilentWindow &&
            audioCompat == AudioCompatibility.MATCH &&
            durationCompat == DurationCompatibility.MATCH
        ) {
            QualityUpgradeDecision.SILENT_AUTO_SWITCH
        } else {
            QualityUpgradeDecision.PROMPT_USER
        }
    }
}

enum class StreamAudioKind {
    DUBBED,
    SUBTITLED,
    DUAL,
    UNKNOWN
}

enum class AudioCompatibility {
    MATCH,
    UNCERTAIN,
    MISMATCH
}

enum class DurationCompatibility {
    MATCH,
    UNCERTAIN,
    MISMATCH
}

enum class QualityUpgradeDecision {
    SILENT_AUTO_SWITCH,
    PROMPT_USER,
    REJECT
}

/**
 * Arka planda bulunan 1080p+ aday kaynağın oynatıcıya taşınan paketi.
 */
data class PendingQualityUpgrade(
    val mediaItem: com.example.falcontv.data.model.MediaItem,
    val providerName: String,
    val candidateTier: Int,
    val decision: QualityUpgradeDecision,
    val candidateDurationMs: Long = 0L
)

/**
 * Dizi/içerik anahtarı bazlı 1080p sağlayan site hafızası kaydı (LRU).
 */
data class Content1080pSourceEntry(
    val contentKey: String,
    val providerName: String,
    val updatedAtMs: Long = 0L
)

/**
 * Son 100 içerik için 1080p sağlayan kaynak siteyi LRU sırasıyla yöneten saf yardımcı.
 */
object Content1080pSourceMemoryHelper {
    const val MAX_ENTRIES = 100

    fun record(
        existing: List<Content1080pSourceEntry>,
        contentKey: String,
        providerName: String,
        nowMs: Long = System.currentTimeMillis(),
        maxEntries: Int = MAX_ENTRIES
    ): List<Content1080pSourceEntry> {
        val cleanKey = contentKey.trim()
        val cleanProvider = providerName.trim()
        if (cleanKey.isBlank() || cleanProvider.isBlank() || maxEntries <= 0) return existing

        val filtered = existing.filterNot { it.contentKey.equals(cleanKey, ignoreCase = true) }
        val updated = buildList(minOf(filtered.size + 1, maxEntries)) {
            add(Content1080pSourceEntry(contentKey = cleanKey, providerName = cleanProvider, updatedAtMs = nowMs))
            for (entry in filtered) {
                if (size >= maxEntries) break
                add(entry)
            }
        }
        return updated
    }

    fun touchAndGetProvider(
        existing: List<Content1080pSourceEntry>,
        contentKey: String,
        nowMs: Long = System.currentTimeMillis(),
        maxEntries: Int = MAX_ENTRIES
    ): Pair<String?, List<Content1080pSourceEntry>> {
        val cleanKey = contentKey.trim()
        if (cleanKey.isBlank()) return null to existing
        val found = existing.firstOrNull { it.contentKey.equals(cleanKey, ignoreCase = true) }
            ?: return null to existing
        val touched = record(
            existing = existing,
            contentKey = found.contentKey,
            providerName = found.providerName,
            nowMs = nowMs,
            maxEntries = maxEntries
        )
        return found.providerName to touched
    }

    fun remove(
        existing: List<Content1080pSourceEntry>,
        contentKey: String,
        providerName: String? = null
    ): List<Content1080pSourceEntry> {
        val cleanKey = contentKey.trim()
        if (cleanKey.isBlank()) return existing
        return existing.filterNot { entry ->
            entry.contentKey.equals(cleanKey, ignoreCase = true) &&
                (providerName.isNullOrBlank() || entry.providerName.equals(providerName.trim(), ignoreCase = true))
        }
    }
}
