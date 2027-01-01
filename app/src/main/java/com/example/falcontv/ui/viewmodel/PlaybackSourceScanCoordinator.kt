package com.example.falcontv.ui.viewmodel

import com.example.falcontv.data.model.AudioLanguagePreference
import com.example.falcontv.data.model.Episode
import com.example.falcontv.data.model.MediaItem
import com.example.falcontv.data.model.SiteProvider
import com.example.falcontv.data.model.StreamSourceOption
import com.example.falcontv.data.model.VideoQualityPreference
import com.example.falcontv.data.model.WatchProgress
import com.example.falcontv.data.model.WatchProgressHelper
import com.example.falcontv.ui.player.PendingQualityUpgrade
import com.example.falcontv.ui.player.PlaybackRecoveryResult
import com.example.falcontv.ui.player.QualityUpgradeDecision
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.supervisorScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger

data class VerifiedDetailSource(
    val id: String,
    val providerName: String,
    val streamUrl: String,
    val pageUrl: String,
    val serverName: String = "",
    val languageLabel: String = "",
    val verifiedHeight: Int = 0,
    val verifiedQualityLabel: String = "",
    val mediaItem: MediaItem,
    val sourceOption: StreamSourceOption
)

data class DetailSourceScanState(
    val cacheKey: String = "",
    val contentTitle: String = "",
    val isScanning: Boolean = false,
    val scannedCount: Int = 0,
    val totalSites: Int = 0,
    val targetEpisodeLabel: String = "",
    val targetEpisode: Episode? = null,
    val sources: List<VerifiedDetailSource> = emptyList(),
    val bestVerifiedQualityLabel: String = ""
)

data class TargetEpisodeResolution(
    val episode: Episode,
    val resumeProgress: WatchProgress?,
    val isNextAfterCompleted: Boolean
)

data class ManualSourceSelectionResult(
    val mediaItem: MediaItem,
    val manualSourceSelected: Boolean,
    val providerName: String
)

private val SEASON_EPISODE_CODE_REGEX = Regex("""(?i)S(\d+)\s*[BE](\d+)""")
private val SEASON_EPISODE_TR_REGEX = Regex("""(?i)(\d+)\.?\s*sezon\D*(\d+)\.?\s*b[öo]l[üu]m""")
private val URL_SEASON_REGEX = Regex("""(?i)season=(\d+)""")
private val URL_EPISODE_REGEX = Regex("""(?i)episode=(\d+)""")

internal fun parseEpisodeSeasonAndNumber(episode: Episode): Pair<Int, Int>? {
    SEASON_EPISODE_CODE_REGEX.find(episode.episodeCode)?.let { m ->
        val s = m.groupValues[1].toIntOrNull()
        val e = m.groupValues[2].toIntOrNull()
        if (s != null && e != null) return s to e
    }
    val urlSeason = URL_SEASON_REGEX.find(episode.url)?.groupValues?.getOrNull(1)?.toIntOrNull()
    val urlEpisode = URL_EPISODE_REGEX.find(episode.url)?.groupValues?.getOrNull(1)?.toIntOrNull()
    if (urlSeason != null && urlEpisode != null) return urlSeason to urlEpisode

    SEASON_EPISODE_TR_REGEX.find("${episode.episodeCode} ${episode.title}")?.let { m ->
        val s = m.groupValues[1].toIntOrNull()
        val e = m.groupValues[2].toIntOrNull()
        if (s != null && e != null) return s to e
    }
    SEASON_EPISODE_CODE_REGEX.find(episode.title)?.let { m ->
        val s = m.groupValues[1].toIntOrNull()
        val e = m.groupValues[2].toIntOrNull()
        if (s != null && e != null) return s to e
    }
    return null
}

private fun isWatchProgressCompletedForTargeting(progress: WatchProgress): Boolean {
    return progress.isCompleted || (progress.durationMs > 0L && progress.progressFraction >= 0.90f)
}

/**
 * Resolves the next target episode for both Detail screen background pre-scan and the
 * "İzlemeye Devam Et" button:
 * 1) If the most recently watched episode is incomplete (< 90% and not marked completed), return it.
 * 2) If it is completed, return the next episode in the same season (e.g. S2 B5 -> S2 B6).
 * 3) If it is the season finale and a next season exists, return the first episode of the next season (e.g. S3 B1).
 * 4) If never watched, return S1 B1 (or first episode); if all aired episodes are completed, safely fall back
 *    to the last existing episode (never fabricates a non-existent episode).
 */
fun resolveNextTargetEpisodeDetails(
    seriesId: String,
    episodes: List<Episode>,
    watchHistory: Map<String, WatchProgress>
): TargetEpisodeResolution? {
    if (episodes.isEmpty()) return null

    val orderedEpisodes = episodes.withIndex().sortedWith(
        compareBy<IndexedValue<Episode>>(
            { parseEpisodeSeasonAndNumber(it.value)?.first ?: Int.MAX_VALUE },
            { parseEpisodeSeasonAndNumber(it.value)?.second ?: Int.MAX_VALUE },
            { it.index }
        )
    ).map { it.value }

    val normalizedSeriesKey = seriesId.trim().takeIf { it.isNotBlank() }
        ?.let { WatchProgressHelper.extractContentKey(it) }
        .orEmpty()

    fun matchesSeries(progress: WatchProgress): Boolean {
        if (normalizedSeriesKey.isBlank()) return true
        val rawSeries = seriesId.trim()
        val pContent = progress.contentKey.trim()
        val pExtracted = WatchProgressHelper.extractContentKey(progress.episodeUrl, progress.contentDetailUrl)
        return pContent.equals(normalizedSeriesKey, ignoreCase = true) ||
            pContent.equals(rawSeries, ignoreCase = true) ||
            pExtracted.equals(normalizedSeriesKey, ignoreCase = true) ||
            pExtracted.equals(rawSeries, ignoreCase = true) ||
            progress.contentDetailUrl.trim().equals(rawSeries, ignoreCase = true)
    }

    val seriesHistoryEntries = watchHistory.values.filter { matchesSeries(it) }

    data class MatchedWatchedEpisode(
        val index: Int,
        val episode: Episode,
        val progress: WatchProgress
    )

    val watchedMatches = orderedEpisodes.mapIndexedNotNull { idx, ep ->
        val epKey = WatchProgressHelper.normalizeEpisodeKey(ep.url)
        val normalizedEpCode = ep.episodeCode.replace(" ", "").lowercase(Locale.ROOT)
        val directProgress = watchHistory[epKey]?.takeIf { it.positionMs > 0L || it.isCompleted }
        val fallbackProgress = if (directProgress != null) {
            directProgress
        } else {
            seriesHistoryEntries.firstOrNull { entry ->
                (entry.positionMs > 0L || entry.isCompleted) && (
                    entry.episodeKey.equals(epKey, ignoreCase = true) ||
                        WatchProgressHelper.normalizeEpisodeKey(entry.episodeUrl).equals(epKey, ignoreCase = true) ||
                        (normalizedEpCode.isNotBlank() &&
                            entry.episodeCode.replace(" ", "").lowercase(Locale.ROOT) == normalizedEpCode)
                    )
            }
        }
        fallbackProgress?.let { MatchedWatchedEpisode(idx, ep, it) }
    }

    val latestWatched = watchedMatches.maxWithOrNull(
        compareBy<MatchedWatchedEpisode>({ it.progress.lastWatchedAt }, { it.index })
    )

    if (latestWatched == null) {
        val s1b1 = orderedEpisodes.firstOrNull {
            parseEpisodeSeasonAndNumber(it) == (1 to 1)
        } ?: orderedEpisodes.first()
        return TargetEpisodeResolution(
            episode = s1b1,
            resumeProgress = null,
            isNextAfterCompleted = false
        )
    }

    val completed = isWatchProgressCompletedForTargeting(latestWatched.progress)
    if (!completed) {
        return TargetEpisodeResolution(
            episode = latestWatched.episode,
            resumeProgress = latestWatched.progress,
            isNextAfterCompleted = false
        )
    }

    val nextEpisode = orderedEpisodes.getOrNull(latestWatched.index + 1)
    return if (nextEpisode != null) {
        TargetEpisodeResolution(
            episode = nextEpisode,
            resumeProgress = null,
            isNextAfterCompleted = true
        )
    } else {
        // All available episodes are completed: safely fall back to the last existing episode.
        TargetEpisodeResolution(
            episode = orderedEpisodes.last(),
            resumeProgress = null,
            isNextAfterCompleted = false
        )
    }
}

fun resolveNextTargetEpisode(
    seriesId: String,
    episodes: List<Episode>,
    watchHistory: Map<String, WatchProgress>
): Episode? = resolveNextTargetEpisodeDetails(seriesId, episodes, watchHistory)?.episode

fun resolveNextTargetEpisode(
    seriesId: String,
    episodes: List<Episode>,
    watchHistory: Collection<WatchProgress>
): Episode? {
    val map = watchHistory.associateBy { entry ->
        entry.episodeKey.ifBlank { WatchProgressHelper.normalizeEpisodeKey(entry.episodeUrl) }
    }
    return resolveNextTargetEpisode(seriesId, episodes, map)
}

fun formatTargetEpisodeLabel(episode: Episode?, isSeries: Boolean): String {
    if (!isSeries || episode == null) return ""
    val parsed = parseEpisodeSeasonAndNumber(episode)
    val code = episode.episodeCode.trim().ifBlank {
        parsed?.let { (s, e) -> "S$s B$e" }.orEmpty()
    }
    val cleanTitle = episode.title.trim().takeUnless { t ->
        t.isBlank() ||
            t.equals(code, ignoreCase = true) ||
            t.equals("OYNAT", ignoreCase = true)
    }.orEmpty()
    return when {
        code.isNotBlank() && cleanTitle.isNotBlank() -> "$code • $cleanTitle"
        code.isNotBlank() -> code
        else -> cleanTitle
    }
}

internal class PlaybackSourceScanCoordinator(
    private val maxConcurrency: Int = 4,
    private val detailScanConcurrency: Int = 2,
    private val detailCacheTtlMs: Long = DETAIL_SCAN_CACHE_TTL_MS
) {
    private data class DetailScanCacheEntry(
        val updatedAtMs: Long,
        val state: DetailSourceScanState
    )

    private fun putDetailScanCache(key: String, nowMs: Long, state: DetailSourceScanState) {
        if (detailScanCache.size >= MAX_DETAIL_SCAN_CACHE_ENTRIES && !detailScanCache.containsKey(key)) {
            val expiredKeys = detailScanCache.entries
                .filter { (nowMs - it.value.updatedAtMs) >= detailCacheTtlMs }
                .map { it.key }
            expiredKeys.forEach { detailScanCache.remove(it) }
            if (detailScanCache.size >= MAX_DETAIL_SCAN_CACHE_ENTRIES) {
                val oldestKey = detailScanCache.entries.minByOrNull { it.value.updatedAtMs }?.key
                if (oldestKey != null) detailScanCache.remove(oldestKey)
            }
        }
        detailScanCache[key] = DetailScanCacheEntry(nowMs, state)
    }

    private val sessionIdCounter = AtomicInteger(0)
    private var producerJob: Job? = null
    private var upgradeConsumerJob: Job? = null

    private val detailScanSessionCounter = AtomicInteger(0)
    private var detailScanJob: Job? = null
    private var activeDetailScanCacheKey: String? = null
    private val detailScanCache = ConcurrentHashMap<String, DetailScanCacheEntry>()

    val sessionId: Int
        get() = sessionIdCounter.get()

    val isDetailScanRunning: Boolean
        get() = detailScanJob?.isActive == true

    val activeDetailCacheKey: String?
        get() = activeDetailScanCacheKey

    fun resetSession(): Int {
        producerJob?.cancel()
        producerJob = null
        upgradeConsumerJob?.cancel()
        upgradeConsumerJob = null
        return sessionIdCounter.incrementAndGet()
    }

    fun getCachedDetailScan(
        cacheKey: String,
        nowMs: Long = System.currentTimeMillis()
    ): DetailSourceScanState? {
        if (cacheKey.isBlank()) return null
        val entry = detailScanCache[cacheKey] ?: return null
        if ((nowMs - entry.updatedAtMs) >= detailCacheTtlMs) {
            detailScanCache.remove(cacheKey, entry)
            return null
        }
        return entry.state
    }

    fun getCachedSourceByOption(
        optionId: String,
        embedUrl: String,
        nowMs: Long = System.currentTimeMillis()
    ): VerifiedDetailSource? {
        val normalizedEmbed = embedUrl.trim().trimEnd('/').lowercase(Locale.ROOT)
        for ((key, entry) in detailScanCache.entries) {
            if ((nowMs - entry.updatedAtMs) >= detailCacheTtlMs) {
                detailScanCache.remove(key, entry)
                continue
            }
            val found = entry.state.sources.firstOrNull { src ->
                src.id == optionId ||
                    src.sourceOption.id == optionId ||
                    (normalizedEmbed.isNotBlank() && (
                        src.streamUrl.trim().trimEnd('/').lowercase(Locale.ROOT) == normalizedEmbed ||
                            src.pageUrl.trim().trimEnd('/').lowercase(Locale.ROOT) == normalizedEmbed
                        ))
            }
            if (found != null) return found
        }
        return null
    }

    fun cancelDetailPreScan(onReset: ((DetailSourceScanState) -> Unit)? = null) {
        detailScanSessionCounter.incrementAndGet()
        detailScanJob?.cancel()
        detailScanJob = null
        activeDetailScanCacheKey = null
        onReset?.invoke(DetailSourceScanState())
    }

    fun startDetailPreScan(
        scope: CoroutineScope,
        dispatcher: CoroutineDispatcher,
        cacheKey: String,
        contentTitle: String,
        targetEpisodeLabel: String,
        targetEpisode: Episode?,
        providers: List<SiteProvider>,
        preferredAudioLanguage: AudioLanguagePreference = AudioLanguagePreference.TURKISH,
        initialDelayMs: Long = DEFAULT_DETAIL_PRE_SCAN_INITIAL_DELAY_MS,
        perSiteTimeoutMs: Long = DEFAULT_DETAIL_PRE_SCAN_SITE_TIMEOUT_MS,
        m3u8ProbeTimeoutMs: Long = DEFAULT_DETAIL_PRE_SCAN_M3U8_TIMEOUT_MS,
        totalTimeoutMs: Long = DEFAULT_DETAIL_PRE_SCAN_TOTAL_TIMEOUT_MS,
        stateEmitMinIntervalMs: Long = DEFAULT_DETAIL_STATE_EMIT_INTERVAL_MS,
        nowProvider: () -> Long = { System.currentTimeMillis() },
        findMatch: suspend (SiteProvider) -> ProviderPlaybackOption?,
        extractStream: suspend (SiteProvider, ProviderPlaybackOption) -> Result<MediaItem>,
        probeM3u8ResolutionHeight: suspend (MediaItem) -> Int,
        onStateUpdated: (DetailSourceScanState) -> Unit,
        onSourceFound: (VerifiedDetailSource) -> Unit = {}
    ): Job {
        val enabledProviders = providers.filter { it.isEnabled }
        detailScanJob?.cancel()
        val scanSessionId = detailScanSessionCounter.incrementAndGet()
        activeDetailScanCacheKey = cacheKey

        if (enabledProviders.isEmpty()) {
            val emptyFinal = DetailSourceScanState(
                cacheKey = cacheKey,
                contentTitle = contentTitle,
                isScanning = false,
                scannedCount = 0,
                totalSites = 0,
                targetEpisodeLabel = targetEpisodeLabel,
                targetEpisode = targetEpisode,
                sources = emptyList(),
                bestVerifiedQualityLabel = NO_SOURCE_LABEL
            )
            putDetailScanCache(cacheKey, nowProvider(), emptyFinal)
            onStateUpdated(emptyFinal)
            return scope.launch(dispatcher) {}
        }

        val initialState = DetailSourceScanState(
            cacheKey = cacheKey,
            contentTitle = contentTitle,
            isScanning = true,
            scannedCount = 0,
            totalSites = enabledProviders.size,
            targetEpisodeLabel = targetEpisodeLabel,
            targetEpisode = targetEpisode,
            sources = emptyList(),
            bestVerifiedQualityLabel = ""
        )
        val initialNowMs = nowProvider()
        putDetailScanCache(cacheKey, initialNowMs, initialState)
        onStateUpdated(initialState)

        val stateLock = Any()
        val sourcesByNormalizedUrl = LinkedHashMap<String, VerifiedDetailSource>()
        var scannedCount = 0
        var lastEmitAtMs = initialNowMs
        val semaphore = Semaphore(detailScanConcurrency.coerceAtLeast(1))

        fun buildSnapshotLocked(isScanning: Boolean): DetailSourceScanState {
            val sortedSources = sortDetailSources(
                sources = sourcesByNormalizedUrl.values.toList(),
                preferredAudioLanguage = preferredAudioLanguage
            )
            val maxHeight = sortedSources.maxOfOrNull { it.verifiedHeight } ?: 0
            val bestLabel = when {
                sortedSources.isEmpty() -> if (isScanning) "" else NO_SOURCE_LABEL
                maxHeight > 0 -> formatQualityLabel(maxHeight)
                else -> sortedSources.firstNotNullOfOrNull { it.verifiedQualityLabel.takeIf(String::isNotBlank) }
                    ?: "HD"
            }
            return DetailSourceScanState(
                cacheKey = cacheKey,
                contentTitle = contentTitle,
                isScanning = isScanning,
                scannedCount = scannedCount.coerceAtMost(enabledProviders.size),
                totalSites = enabledProviders.size,
                targetEpisodeLabel = targetEpisodeLabel,
                targetEpisode = targetEpisode,
                sources = sortedSources,
                bestVerifiedQualityLabel = bestLabel
            )
        }

        val job = scope.launch(dispatcher) {
            try {
                if (initialDelayMs > 0L) {
                    delay(initialDelayMs)
                }
                if (detailScanSessionCounter.get() != scanSessionId) return@launch

                val completedWithinTotalLimit = withTimeoutOrNull(totalTimeoutMs.coerceAtLeast(1_000L)) {
                    supervisorScope {
                        for (provider in enabledProviders) {
                            launch {
                                semaphore.withPermit {
                                    if (detailScanSessionCounter.get() != scanSessionId) return@withPermit
                                    var discoveredSource: VerifiedDetailSource? = null
                                    try {
                                        discoveredSource = withTimeoutOrNull(perSiteTimeoutMs.coerceAtLeast(1_000L)) {
                                            val matchedOption = try {
                                                findMatch(provider)
                                            } catch (e: CancellationException) {
                                                throw e
                                            } catch (_: Exception) {
                                                null
                                            }
                                            if (matchedOption == null || detailScanSessionCounter.get() != scanSessionId) {
                                                return@withTimeoutOrNull null
                                            }
                                            val extractResult = try {
                                                extractStream(provider, matchedOption)
                                            } catch (e: CancellationException) {
                                                throw e
                                            } catch (_: Exception) {
                                                Result.failure(Exception("Extract failed"))
                                            }
                                            val media = extractResult.getOrNull()
                                            if (media == null ||
                                                media.streamUrl.isBlank() ||
                                                detailScanSessionCounter.get() != scanSessionId
                                            ) {
                                                return@withTimeoutOrNull null
                                            }
                                            val activeOpt = media.sourceOptions.firstOrNull { it.id == media.activeSourceId }
                                                ?: media.sourceOptions.firstOrNull()
                                            val hintText = buildString {
                                                append(activeOpt?.label.orEmpty()).append(' ')
                                                append(media.category).append(' ')
                                                append(media.title)
                                            }
                                            var verifiedHeight = heightFromLabelOrUrl(hintText, media.streamUrl)
                                            if (verifiedHeight <= 0 && isHlsStreamUrl(media.streamUrl)) {
                                                verifiedHeight = try {
                                                    withTimeoutOrNull(m3u8ProbeTimeoutMs.coerceIn(500L, 2_000L)) {
                                                        probeM3u8ResolutionHeight(media)
                                                    } ?: 0
                                                } catch (e: CancellationException) {
                                                    throw e
                                                } catch (_: Exception) {
                                                    0
                                                }
                                            }
                                            val verifiedQualityLabel = formatQualityLabel(verifiedHeight)
                                            val normalizedLang = resolveSourceLanguageLabel(
                                                option = activeOpt,
                                                media = media,
                                                fallbackProviderName = provider.name
                                            )
                                            val serverName = resolveServerDisplayName(
                                                option = activeOpt,
                                                providerName = provider.name,
                                                streamUrl = media.streamUrl,
                                                pageUrl = matchedOption.pageUrl
                                            )
                                            val sourceId = "prescan_${provider.name.lowercase(Locale.ROOT).hashCode()}_${media.streamUrl.trim().lowercase(Locale.ROOT).hashCode()}"
                                            val displayLabel = buildPlayerSourceLabel(
                                                providerName = provider.name,
                                                languageLabel = normalizedLang,
                                                qualityLabel = verifiedQualityLabel,
                                                serverName = serverName
                                            )
                                            val sourceOption = StreamSourceOption(
                                                id = sourceId,
                                                label = displayLabel,
                                                languageLabel = normalizedLang,
                                                embedUrl = matchedOption.pageUrl,
                                                referer = media.referer ?: matchedOption.pageUrl,
                                                providerName = provider.name,
                                                isEpisodePage = true
                                            )
                                            val taggedInnerOptions = media.sourceOptions.map { opt ->
                                                if (opt.providerName.isBlank()) opt.copy(providerName = provider.name) else opt
                                            }
                                            val taggedMedia = media.copy(
                                                category = if (normalizedLang.isNotBlank()) "${provider.name} • $normalizedLang" else provider.name,
                                                sourceOptions = (listOf(sourceOption) + taggedInnerOptions).distinctBy { it.id },
                                                activeSourceId = sourceId,
                                                sourcePageUrl = matchedOption.pageUrl,
                                                isFromCache = true
                                            )
                                            VerifiedDetailSource(
                                                id = sourceId,
                                                providerName = provider.name,
                                                streamUrl = media.streamUrl,
                                                pageUrl = matchedOption.pageUrl,
                                                serverName = serverName,
                                                languageLabel = normalizedLang,
                                                verifiedHeight = verifiedHeight,
                                                verifiedQualityLabel = verifiedQualityLabel,
                                                mediaItem = taggedMedia,
                                                sourceOption = sourceOption
                                            )
                                        }
                                    } finally {
                                        if (detailScanSessionCounter.get() == scanSessionId) {
                                            val nowMs = nowProvider()
                                            var addedOrUpgraded: VerifiedDetailSource? = null
                                            var shouldEmit = false
                                            val snapshot = synchronized(stateLock) {
                                                scannedCount += 1
                                                discoveredSource?.let { src ->
                                                    val normUrl = src.streamUrl.trim().lowercase(Locale.ROOT)
                                                    val existing = sourcesByNormalizedUrl[normUrl]
                                                    if (existing == null || src.verifiedHeight > existing.verifiedHeight) {
                                                        sourcesByNormalizedUrl[normUrl] = src
                                                        addedOrUpgraded = src
                                                    }
                                                }
                                                val elapsed = nowMs - lastEmitAtMs
                                                if (addedOrUpgraded != null || stateEmitMinIntervalMs <= 0L || elapsed >= stateEmitMinIntervalMs) {
                                                    lastEmitAtMs = nowMs
                                                    shouldEmit = true
                                                    buildSnapshotLocked(isScanning = true)
                                                } else {
                                                    null
                                                }
                                            }
                                            if (shouldEmit && snapshot != null) {
                                                putDetailScanCache(cacheKey, nowMs, snapshot)
                                                onStateUpdated(snapshot)
                                            }
                                            addedOrUpgraded?.let { onSourceFound(it) }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    true
                }
                if (detailScanSessionCounter.get() == scanSessionId) {
                    val nowMs = nowProvider()
                    val finalSnapshot = synchronized(stateLock) {
                        if (completedWithinTotalLimit == true) {
                            scannedCount = enabledProviders.size
                        }
                        buildSnapshotLocked(isScanning = false)
                    }
                    putDetailScanCache(cacheKey, nowMs, finalSnapshot)
                    onStateUpdated(finalSnapshot)
                }
            } catch (e: CancellationException) {
                if (detailScanSessionCounter.get() == scanSessionId) {
                    val cancelledSnapshot = synchronized(stateLock) {
                        buildSnapshotLocked(isScanning = false)
                    }
                    onStateUpdated(cancelledSnapshot)
                }
                throw e
            }
        }
        detailScanJob = job
        return job
    }

    suspend fun scanProvidersInParallel(
        scope: CoroutineScope,
        dispatcher: CoroutineDispatcher,
        failedMediaId: String,
        currentMedia: MediaItem,
        safeResumeMs: Long,
        candidateProviders: List<SiteProvider>,
        sessionFailedProviders: MutableSet<String>,
        sessionFailedEmbedUrls: MutableSet<String>,
        getCurrentPlayingMedia: () -> MediaItem?,
        onStatusBanner: (String) -> Unit,
        onProviderSearchError: (SiteProvider, Exception) -> Unit = { _, _ -> },
        onProviderExtractError: (SiteProvider, String, Throwable?) -> Unit = { _, _, _ -> },
        findMatch: suspend (SiteProvider) -> ProviderPlaybackOption?,
        extractStream: suspend (String) -> Result<MediaItem>,
        onFirstValidMedia: (provider: SiteProvider, pageUrl: String, updatedMedia: MediaItem) -> Unit,
        onAdditionalSourceOptions: (updatedMedia: MediaItem) -> Unit,
        getActiveVideoHeight: () -> Int,
        canTriggerSeamlessUpgrade: (candidateStreamUrl: String) -> Boolean,
        onUpgradeCandidate: (PendingQualityUpgrade) -> Unit
    ): PlaybackRecoveryResult {
        if (candidateProviders.isEmpty()) return PlaybackRecoveryResult.Exhausted

        producerJob?.cancel()
        upgradeConsumerJob?.cancel()
        val currentSessionId = sessionIdCounter.incrementAndGet()
        val semaphore = Semaphore(maxConcurrency)
        val resultChannel = Channel<Pair<SiteProvider, ProviderPlaybackOption>>(Channel.UNLIMITED)

        producerJob = scope.launch(dispatcher) {
            try {
                supervisorScope {
                    for (provider in candidateProviders) {
                        launch {
                            semaphore.withPermit {
                                if (getCurrentPlayingMedia()?.id != failedMediaId || sessionIdCounter.get() != currentSessionId) {
                                    return@withPermit
                                }
                                val provKey = provider.name.lowercase(Locale.ROOT)
                                if (!sessionFailedProviders.add(provKey)) return@withPermit

                                onStatusBanner("Yedek kaynak aranıyor: ${provider.name}...")
                                val matchedOpt = try {
                                    findMatch(provider)
                                } catch (e: CancellationException) {
                                    throw e
                                } catch (e: Exception) {
                                    onProviderSearchError(provider, e)
                                    null
                                }

                                if (matchedOpt != null && sessionIdCounter.get() == currentSessionId) {
                                    resultChannel.trySend(provider to matchedOpt)
                                }
                            }
                        }
                    }
                }
            } finally {
                resultChannel.close()
            }
        }

        var firstValidUrl: String? = null

        // 1) İlk oynatılabilir sonucu bul
        while (true) {
            val result = resultChannel.receiveCatching().getOrNull() ?: break
            if (sessionIdCounter.get() != currentSessionId) {
                return PlaybackRecoveryResult.Exhausted
            }
            val (provider, matchedOpt) = result
            val pageUrl = matchedOpt.pageUrl
            if (!sessionFailedEmbedUrls.add(pageUrl)) continue

            onStatusBanner("Alternatif kaynağa geçiliyor: ${provider.name}...")
            val extractRes = extractStream(pageUrl)
            if (getCurrentPlayingMedia()?.id != failedMediaId || sessionIdCounter.get() != currentSessionId) {
                return PlaybackRecoveryResult.Exhausted
            }

            val newMedia = extractRes.getOrNull()
            if (newMedia != null && newMedia.streamUrl.isNotBlank()) {
                val taggedOptions = newMedia.sourceOptions.map { opt ->
                    if (opt.providerName.isBlank()) opt.copy(providerName = provider.name) else opt
                }
                val latestPlaying = getCurrentPlayingMedia() ?: currentMedia
                val mergedOptions = (latestPlaying.sourceOptions + taggedOptions).distinctBy { it.id }
                val updatedMedia = newMedia.copy(
                    id = currentMedia.id,
                    title = currentMedia.title,
                    category = provider.name,
                    sourceOptions = mergedOptions,
                    startPositionMs = safeResumeMs,
                    sourcePageUrl = pageUrl,
                    isFromCache = false
                )
                onFirstValidMedia(provider, pageUrl, updatedMedia)
                firstValidUrl = newMedia.streamUrl
                break
            } else {
                onProviderExtractError(provider, pageUrl, extractRes.exceptionOrNull())
            }
        }

        if (firstValidUrl == null) {
            return PlaybackRecoveryResult.Exhausted
        }

        // 2) Kalan sonuçlar için arka plan taraması ve kesintisiz kalite yükseltme
        upgradeConsumerJob = scope.launch(dispatcher) {
            while (true) {
                val result = resultChannel.receiveCatching().getOrNull() ?: break
                if (sessionIdCounter.get() != currentSessionId) break
                val (provider, matchedOpt) = result
                val pageUrl = matchedOpt.pageUrl
                if (!sessionFailedEmbedUrls.add(pageUrl)) continue

                val extractRes = extractStream(pageUrl)
                val newMedia = extractRes.getOrNull() ?: continue
                if (newMedia.streamUrl.isBlank()) continue

                val currentPlaying = getCurrentPlayingMedia() ?: continue
                if (currentPlaying.id != failedMediaId || sessionIdCounter.get() != currentSessionId) break

                val existingUrls = currentPlaying.sourceOptions.map { it.embedUrl }
                if (pageUrl !in existingUrls) {
                    val taggedOptions = newMedia.sourceOptions.map {
                        if (it.providerName.isBlank()) it.copy(providerName = provider.name) else it
                    }
                    val mergedOptions = (currentPlaying.sourceOptions + taggedOptions).distinctBy { it.id }
                    onAdditionalSourceOptions(currentPlaying.copy(sourceOptions = mergedOptions))
                }

                val currentTier = resolveQualityRank("", currentPlaying.streamUrl, getActiveVideoHeight())
                val newTier = resolveQualityRank("", newMedia.streamUrl, 0)

                if (sessionIdCounter.get() == currentSessionId &&
                    newTier > currentTier &&
                    canTriggerSeamlessUpgrade(newMedia.streamUrl)
                ) {
                    onUpgradeCandidate(
                        PendingQualityUpgrade(
                            mediaItem = newMedia.copy(
                                id = currentPlaying.id,
                                title = currentPlaying.title,
                                category = provider.name
                            ),
                            providerName = provider.name,
                            candidateTier = newTier,
                            decision = QualityUpgradeDecision.SILENT_AUTO_SWITCH
                        )
                    )
                }
            }
        }

        return PlaybackRecoveryResult.Switched(firstValidUrl)
    }

    companion object {
        const val DETAIL_SCAN_CACHE_TTL_MS = 10 * 60 * 1000L
        const val MAX_DETAIL_SCAN_CACHE_ENTRIES = 24
        const val DEFAULT_DETAIL_PRE_SCAN_INITIAL_DELAY_MS = 800L
        const val DEFAULT_DETAIL_PRE_SCAN_SITE_TIMEOUT_MS = 6_000L
        const val DEFAULT_DETAIL_PRE_SCAN_M3U8_TIMEOUT_MS = 2_000L
        const val DEFAULT_DETAIL_PRE_SCAN_TOTAL_TIMEOUT_MS = 15_000L
        const val DEFAULT_DETAIL_STATE_EMIT_INTERVAL_MS = 280L
        const val NO_SOURCE_LABEL = "Kaynak Yok"

        fun buildDetailScanCacheKey(contentKey: String, episodeKey: String): String {
            return "${contentKey.trim().lowercase(Locale.ROOT)}|${episodeKey.trim().lowercase(Locale.ROOT)}"
        }

        fun normalizeResolutionHeight(width: Int, height: Int): Int {
            return when {
                width >= 3840 || height >= 2160 -> 2160
                width >= 2560 || height >= 1440 -> 1440
                width >= 1920 || height >= 1080 -> 1080
                width >= 1280 || height >= 720 -> 720
                width >= 854 || height >= 480 -> 480
                width >= 640 || height >= 360 -> 360
                height > 0 -> height
                else -> 0
            }
        }

        fun formatQualityLabel(height: Int): String = when {
            height >= 2160 -> "4K"
            height >= 1440 -> "1440p"
            height >= 1080 -> "1080p"
            height >= 720 -> "720p"
            height >= 480 -> "480p"
            height >= 360 -> "360p"
            height > 0 -> "${height}p"
            else -> ""
        }

        fun heightFromLabelOrUrl(label: String, url: String): Int {
            val combined = "$label $url".lowercase(Locale.ROOT)
            return when {
                combined.contains("2160p") || combined.contains("2160") || combined.contains("4k") || combined.contains("uhd") -> 2160
                combined.contains("1440p") || combined.contains("1440") -> 1440
                combined.contains("1080p") || combined.contains("1080") || combined.contains("fhd") || combined.contains("full hd") -> 1080
                combined.contains("720p") || combined.contains("720") -> 720
                combined.contains("480p") || combined.contains("480") -> 480
                combined.contains("360p") || combined.contains("360") -> 360
                else -> 0
            }
        }

        fun isHlsStreamUrl(url: String): Boolean {
            val lower = url.lowercase(Locale.ROOT)
            return lower.contains(".m3u8") ||
                lower.contains("master.txt") ||
                lower.contains("junior.txt") ||
                lower.contains("/hls/") ||
                lower.contains("/hls2/") ||
                lower.contains("/m8/") ||
                lower.contains("/m3u8")
        }

        fun parseMaxResolutionHeightFromM3u8(manifest: String): Int {
            val resRegex = Regex("""RESOLUTION\s*=\s*(\d+)\s*x\s*(\d+)""", RegexOption.IGNORE_CASE)
            var bestHeight = 0
            for (match in resRegex.findAll(manifest)) {
                val w = match.groupValues[1].toIntOrNull() ?: continue
                val h = match.groupValues[2].toIntOrNull() ?: continue
                val normalized = normalizeResolutionHeight(w, h)
                if (normalized > bestHeight) bestHeight = normalized
            }
            return bestHeight
        }

        fun languagePreferenceScore(
            source: VerifiedDetailSource,
            preferredAudioLanguage: AudioLanguagePreference
        ): Int {
            val text = "${source.languageLabel} ${source.sourceOption.label} ${source.mediaItem.audioTrackHints.joinToString(" ")}".lowercase(Locale.ROOT)
            val isDual = text.contains("dual") || text.contains("çift") || text.contains("cift")
            val isDublaj = text.contains("dublaj") || (text.contains("türkçe ses") || text.contains("turkce ses"))
            val isSubtitled = text.contains("altyaz") || text.contains("subtitle") || text.contains("orijinal") || text.contains("eng")
            return when (preferredAudioLanguage) {
                AudioLanguagePreference.TURKISH -> when {
                    isDublaj -> 3
                    isDual -> 3
                    isSubtitled -> 1
                    else -> 0
                }
                AudioLanguagePreference.ORIGINAL -> when {
                    isDual -> 3
                    isSubtitled -> 3
                    isDublaj -> 1
                    else -> 2
                }
            }
        }

        /**
         * Sorts sources for the Detail Source Picker:
         * first by verified resolution descending, then by user's language preference descending.
         */
        fun sortDetailSources(
            sources: List<VerifiedDetailSource>,
            preferredAudioLanguage: AudioLanguagePreference = AudioLanguagePreference.TURKISH
        ): List<VerifiedDetailSource> {
            return sources.sortedWith(
                compareByDescending<VerifiedDetailSource> { it.verifiedHeight }
                    .thenByDescending { languagePreferenceScore(it, preferredAudioLanguage) }
                    .thenBy { it.providerName.lowercase(Locale.ROOT) }
            )
        }

        /**
         * Selects the best source when the user taps the regular Play / İzlemeye Devam Et button:
         * matches the user's audio language preference (e.g. Turkish -> Dublaj/Dual priority)
         * and quality preference (highest verified resolution for AUTO/HIGHEST, lowest for LOW).
         */
        fun selectBestSourceForPlayback(
            sources: List<VerifiedDetailSource>,
            preferredAudioLanguage: AudioLanguagePreference = AudioLanguagePreference.TURKISH,
            videoQualityPreference: VideoQualityPreference = VideoQualityPreference.AUTO
        ): VerifiedDetailSource? {
            if (sources.isEmpty()) return null
            return if (videoQualityPreference == VideoQualityPreference.LOW) {
                sources.minWithOrNull(
                    compareByDescending<VerifiedDetailSource> { languagePreferenceScore(it, preferredAudioLanguage) }
                        .thenBy { if (it.verifiedHeight > 0) it.verifiedHeight else Int.MAX_VALUE }
                        .thenBy { it.providerName.lowercase(Locale.ROOT) }
                )
            } else {
                sources.maxWithOrNull(
                    compareBy<VerifiedDetailSource> { languagePreferenceScore(it, preferredAudioLanguage) }
                        .thenBy { it.verifiedHeight }
                        .thenByDescending { it.providerName.lowercase(Locale.ROOT) }
                )
            }
        }

        fun buildMergedSourceOptions(
            selected: VerifiedDetailSource,
            allSources: List<VerifiedDetailSource>
        ): List<StreamSourceOption> {
            val ordered = buildList {
                add(selected.sourceOption)
                allSources.forEach { src ->
                    if (src.id != selected.id) {
                        add(src.sourceOption)
                    }
                }
                selected.mediaItem.sourceOptions.forEach { opt ->
                    val tagged = if (opt.providerName.isBlank()) opt.copy(providerName = selected.providerName) else opt
                    add(tagged)
                }
            }
            val seenIds = HashSet<String>()
            val seenProviderEmbeds = HashSet<String>()
            return ordered.filter { opt ->
                val idAdded = seenIds.add(opt.id)
                val key = "${opt.providerName.trim().lowercase(Locale.ROOT)}|${opt.embedUrl.trim().trimEnd('/').lowercase(Locale.ROOT)}"
                val urlAdded = opt.embedUrl.isBlank() || seenProviderEmbeds.add(key)
                idAdded && urlAdded
            }
        }

        fun buildManualSelectionPlaybackMedia(
            selected: VerifiedDetailSource,
            allSources: List<VerifiedDetailSource>,
            displayTitle: String,
            resumePositionMs: Long = 0L,
            preservedMediaId: String? = null
        ): ManualSourceSelectionResult {
            val mergedOptions = buildMergedSourceOptions(selected, allSources)
            val categoryLabel = listOf(selected.providerName, selected.languageLabel)
                .filter { it.isNotBlank() }
                .joinToString(" • ")
                .ifBlank { selected.providerName }
            val media = selected.mediaItem.copy(
                id = preservedMediaId ?: selected.mediaItem.id,
                title = displayTitle,
                category = categoryLabel,
                sourceOptions = mergedOptions,
                activeSourceId = selected.sourceOption.id,
                startPositionMs = resumePositionMs.coerceAtLeast(0L),
                sourcePageUrl = selected.pageUrl,
                isFromCache = true
            )
            return ManualSourceSelectionResult(
                mediaItem = media,
                manualSourceSelected = true,
                providerName = selected.providerName
            )
        }

        fun buildAutoBestPlaybackMedia(
            allSources: List<VerifiedDetailSource>,
            preferredAudioLanguage: AudioLanguagePreference,
            videoQualityPreference: VideoQualityPreference,
            displayTitle: String,
            resumePositionMs: Long = 0L,
            preservedMediaId: String? = null
        ): ManualSourceSelectionResult? {
            val best = selectBestSourceForPlayback(
                sources = allSources,
                preferredAudioLanguage = preferredAudioLanguage,
                videoQualityPreference = videoQualityPreference
            ) ?: return null
            val mergedOptions = buildMergedSourceOptions(best, allSources)
            val categoryLabel = listOf(best.providerName, best.languageLabel)
                .filter { it.isNotBlank() }
                .joinToString(" • ")
                .ifBlank { best.providerName }
            val media = best.mediaItem.copy(
                id = preservedMediaId ?: best.mediaItem.id,
                title = displayTitle,
                category = categoryLabel,
                sourceOptions = mergedOptions,
                activeSourceId = best.sourceOption.id,
                startPositionMs = resumePositionMs.coerceAtLeast(0L),
                sourcePageUrl = best.pageUrl,
                isFromCache = true
            )
            return ManualSourceSelectionResult(
                mediaItem = media,
                manualSourceSelected = false,
                providerName = best.providerName
            )
        }

        internal fun resolveSourceLanguageLabel(
            option: StreamSourceOption?,
            media: MediaItem,
            fallbackProviderName: String
        ): String {
            val raw = listOfNotNull(
                option?.languageLabel?.takeIf { it.isNotBlank() },
                option?.label?.takeIf { it.isNotBlank() },
                media.audioTrackHints.joinToString(" ").takeIf { it.isNotBlank() }
            ).joinToString(" ").lowercase(Locale.ROOT)
            return when {
                raw.contains("dual") || raw.contains("çift") || raw.contains("cift") -> "Dual"
                raw.contains("dublaj") || raw.contains("türkçe ses") || raw.contains("turkce ses") -> "Türkçe Dublaj"
                raw.contains("altyaz") || raw.contains("subtitle") -> "Türkçe Altyazılı"
                raw.contains("orijinal") -> "Orijinal"
                option?.languageLabel?.isNotBlank() == true &&
                    !option.languageLabel.equals(fallbackProviderName, ignoreCase = true) -> option.languageLabel.trim()
                else -> "Türkçe Altyazılı"
            }
        }

        internal fun resolveServerDisplayName(
            option: StreamSourceOption?,
            providerName: String,
            streamUrl: String,
            pageUrl: String
        ): String {
            val labelPart = option?.label.orEmpty()
                .substringAfter("•", "")
                .trim()
                .takeIf { it.isNotBlank() && !it.equals(providerName, ignoreCase = true) }
            if (!labelPart.isNullOrBlank()) return labelPart
            val host = extractCleanHost(streamUrl).ifBlank { extractCleanHost(pageUrl) }
            return if (host.isNotBlank() && !host.equals(providerName, ignoreCase = true)) host else ""
        }

        private fun extractCleanHost(url: String): String {
            val withoutScheme = url.substringAfter("://", "")
            val host = withoutScheme.substringBefore("/").substringBefore(":").removePrefix("www.")
            return host.takeIf { it.isNotBlank() }.orEmpty()
        }

        internal fun buildPlayerSourceLabel(
            providerName: String,
            languageLabel: String,
            qualityLabel: String,
            serverName: String
        ): String {
            val parts = buildList {
                if (languageLabel.isNotBlank()) add(languageLabel)
                if (qualityLabel.isNotBlank()) add(qualityLabel)
                if (serverName.isNotBlank() && !serverName.equals(providerName, ignoreCase = true)) {
                    add(serverName)
                }
            }
            return parts.joinToString(" • ").ifBlank { providerName }
        }

        fun resolveQualityRank(label: String, url: String, currentHeight: Int = 0): Int {
            val combined = (label + url).lowercase(Locale.ROOT)
            return when {
                combined.contains("2160") || combined.contains("4k") -> 5
                combined.contains("1440") -> 4
                combined.contains("1080") || combined.contains("fhd") -> 3
                combined.contains("720") || combined.contains("hd") -> 2
                combined.contains("480") || combined.contains("sd") -> 1
                combined.contains("360") -> 0
                else -> {
                    when {
                        currentHeight >= 2160 -> 5
                        currentHeight >= 1440 -> 4
                        currentHeight >= 1080 -> 3
                        currentHeight >= 720 -> 2
                        currentHeight >= 480 -> 1
                        currentHeight >= 360 -> 0
                        else -> -1
                    }
                }
            }
        }

        fun shouldAllowSeamlessUpgrade(
            videoQualityPreference: VideoQualityPreference,
            isManualQuality: Boolean,
            isManualSource: Boolean,
            candidateStreamUrl: String,
            rolledBackUpgradeUrls: Set<String>
        ): Boolean {
            return videoQualityPreference != VideoQualityPreference.LOW &&
                !isManualQuality &&
                !isManualSource &&
                candidateStreamUrl !in rolledBackUpgradeUrls
        }
    }
}
