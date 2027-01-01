package com.example.falcontv.ui.viewmodel

import com.example.falcontv.data.model.MediaItem
import com.example.falcontv.data.model.SiteProvider
import com.example.falcontv.data.model.VideoQualityPreference
import com.example.falcontv.ui.player.PendingQualityUpgrade
import com.example.falcontv.ui.player.PlaybackRecoveryResult
import com.example.falcontv.ui.player.QualityUpgradeDecision
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch
import kotlinx.coroutines.supervisorScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import java.util.Locale
import java.util.concurrent.atomic.AtomicInteger

internal class PlaybackSourceScanCoordinator(
    private val maxConcurrency: Int = 4
) {
    private val sessionIdCounter = AtomicInteger(0)
    private var producerJob: Job? = null
    private var upgradeConsumerJob: Job? = null

    val sessionId: Int
        get() = sessionIdCounter.get()

    fun resetSession(): Int {
        producerJob?.cancel()
        producerJob = null
        upgradeConsumerJob?.cancel()
        upgradeConsumerJob = null
        return sessionIdCounter.incrementAndGet()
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
