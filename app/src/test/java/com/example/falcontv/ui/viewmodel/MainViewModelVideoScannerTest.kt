package com.example.falcontv.ui.viewmodel

import com.example.falcontv.data.model.MediaItem
import com.example.falcontv.data.model.SiteProvider
import com.example.falcontv.data.model.VideoQualityPreference
import com.example.falcontv.ui.player.PendingQualityUpgrade
import com.example.falcontv.ui.player.PlaybackRecoveryResult
import com.example.falcontv.ui.player.QualityUpgradeDecision
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModelVideoScannerTest {

    private lateinit var coordinator: PlaybackSourceScanCoordinator

    @Before
    fun setup() {
        coordinator = PlaybackSourceScanCoordinator()
    }

    private fun baseMedia(
        id: String = "media-1",
        title: String = "Test Movie",
        streamUrl: String = "http://failed.example.com/stream.m3u8"
    ) = MediaItem(
        id = id,
        title = title,
        streamUrl = streamUrl
    )

    // Yavaş/hatalı ilk siteyi beklemeden hızlı sitenin ilk sonucu döndürdüğünü doğrulayan test
    @Test
    fun `recoverFromPlaybackError returns fast result immediately without waiting for slow providers`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        var playingMedia = baseMedia()
        val slowProvider = SiteProvider(name = "SlowProvider", mainUrl = "https://slow.example.com")
        val failingProvider = SiteProvider(name = "FailingProvider", mainUrl = "https://fail.example.com")
        val fastProvider = SiteProvider(name = "FastProvider", mainUrl = "https://fast.example.com")
        var slowProviderCompleted = false

        val result = coordinator.scanProvidersInParallel(
            scope = backgroundScope,
            dispatcher = dispatcher,
            failedMediaId = "media-1",
            currentMedia = playingMedia,
            safeResumeMs = 12_000L,
            candidateProviders = listOf(slowProvider, failingProvider, fastProvider),
            sessionFailedProviders = mutableSetOf(),
            sessionFailedEmbedUrls = mutableSetOf(),
            getCurrentPlayingMedia = { playingMedia },
            onStatusBanner = {},
            findMatch = { provider ->
                when (provider.name) {
                    "SlowProvider" -> {
                        delay(5_000L)
                        slowProviderCompleted = true
                        ProviderPlaybackOption(provider.name, "https://slow.example.com/watch")
                    }
                    "FailingProvider" -> {
                        delay(20L)
                        throw RuntimeException("Provider timeout")
                    }
                    else -> {
                        delay(50L)
                        ProviderPlaybackOption(provider.name, "https://fast.example.com/watch")
                    }
                }
            },
            extractStream = { pageUrl ->
                when (pageUrl) {
                    "https://fast.example.com/watch" -> Result.success(
                        baseMedia(streamUrl = "http://fast.example.com/720p.m3u8")
                    )
                    else -> Result.success(
                        baseMedia(streamUrl = "http://slow.example.com/1080p.m3u8")
                    )
                }
            },
            onFirstValidMedia = { _, _, updated -> playingMedia = updated },
            onAdditionalSourceOptions = { updated -> playingMedia = updated },
            getActiveVideoHeight = { 0 },
            canTriggerSeamlessUpgrade = { true },
            onUpgradeCandidate = {}
        )

        assertEquals(PlaybackRecoveryResult.Switched("http://fast.example.com/720p.m3u8"), result)
        assertEquals("FastProvider", playingMedia.category)
        assertEquals(12_000L, playingMedia.startPositionMs)
        assertFalse("Slow provider must not have completed before fast result returned", slowProviderCompleted)
        assertTrue("Fast result should return before slow provider delay (5000ms)", currentTime < 5_000L)
    }

    // İlk sonuçtan sonra arka plan taramasının devam edip daha yüksek kaliteli kaynağı tespit ederek geçişi tetiklediğini doğrulayan test
    @Test
    fun `background scan continues and triggers seamless upgrade when higher quality found`() = runTest {
        val rank1080p = PlaybackSourceScanCoordinator.resolveQualityRank("1080p", "http://example.com/1080p.mp4", 0)
        val rank480p = PlaybackSourceScanCoordinator.resolveQualityRank("480p", "http://example.com/480p.mp4", 0)
        assertTrue("1080p should rank higher than 480p", rank1080p > rank480p)

        val dispatcher = StandardTestDispatcher(testScheduler)
        var playingMedia = baseMedia()
        var pendingUpgrade: PendingQualityUpgrade? = null
        val fastProvider = SiteProvider(name = "Fast480Provider", mainUrl = "https://fast480.example.com")
        val slowProvider = SiteProvider(name = "Slow1080Provider", mainUrl = "https://slow1080.example.com")

        val result = coordinator.scanProvidersInParallel(
            scope = this,
            dispatcher = dispatcher,
            failedMediaId = "media-1",
            currentMedia = playingMedia,
            safeResumeMs = 0L,
            candidateProviders = listOf(fastProvider, slowProvider),
            sessionFailedProviders = mutableSetOf(),
            sessionFailedEmbedUrls = mutableSetOf(),
            getCurrentPlayingMedia = { playingMedia },
            onStatusBanner = {},
            findMatch = { provider ->
                if (provider.name == "Fast480Provider") {
                    delay(50L)
                    ProviderPlaybackOption(provider.name, "https://fast480.example.com/watch")
                } else {
                    delay(1_000L)
                    ProviderPlaybackOption(provider.name, "https://slow1080.example.com/watch")
                }
            },
            extractStream = { pageUrl ->
                if (pageUrl.contains("fast480")) {
                    Result.success(baseMedia(streamUrl = "http://example.com/480p.mp4"))
                } else {
                    Result.success(baseMedia(streamUrl = "http://example.com/1080p.mp4"))
                }
            },
            onFirstValidMedia = { _, _, updated -> playingMedia = updated },
            onAdditionalSourceOptions = { updated -> playingMedia = updated },
            getActiveVideoHeight = { 480 },
            canTriggerSeamlessUpgrade = { candidateUrl ->
                PlaybackSourceScanCoordinator.shouldAllowSeamlessUpgrade(
                    videoQualityPreference = VideoQualityPreference.AUTO,
                    isManualQuality = false,
                    isManualSource = false,
                    candidateStreamUrl = candidateUrl,
                    rolledBackUpgradeUrls = emptySet()
                )
            },
            onUpgradeCandidate = { upgrade -> pendingUpgrade = upgrade }
        )

        assertEquals(PlaybackRecoveryResult.Switched("http://example.com/480p.mp4"), result)
        assertNull("Upgrade should not trigger before slower high-quality provider completes", pendingUpgrade)

        advanceUntilIdle()

        assertNotNull("Higher quality background scan result should trigger seamless upgrade", pendingUpgrade)
        assertEquals("http://example.com/1080p.mp4", pendingUpgrade?.mediaItem?.streamUrl)
        assertEquals("Slow1080Provider", pendingUpgrade?.providerName)
        assertEquals(rank1080p, pendingUpgrade?.candidateTier)
        assertEquals(QualityUpgradeDecision.SILENT_AUTO_SWITCH, pendingUpgrade?.decision)
    }

    // Video kalitesi "Düşük" seçiliyken veya kullanıcı elle kaynak seçtiğinde otomatik geçiş yapılmadığını doğrulayan test
    @Test
    fun `does not trigger seamless upgrade when manual quality is selected or quality is low`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val fastProvider = SiteProvider(name = "Fast480Provider", mainUrl = "https://fast480.example.com")
        val slowProvider = SiteProvider(name = "Slow1080Provider", mainUrl = "https://slow1080.example.com")

        suspend fun runScenario(
            qualityPreference: VideoQualityPreference,
            isManualQuality: Boolean,
            isManualSource: Boolean
        ): PendingQualityUpgrade? {
            var playingMedia = baseMedia()
            var pendingUpgrade: PendingQualityUpgrade? = null

            val result = coordinator.scanProvidersInParallel(
                scope = this,
                dispatcher = dispatcher,
                failedMediaId = "media-1",
                currentMedia = playingMedia,
                safeResumeMs = 0L,
                candidateProviders = listOf(fastProvider, slowProvider),
                sessionFailedProviders = mutableSetOf(),
                sessionFailedEmbedUrls = mutableSetOf(),
                getCurrentPlayingMedia = { playingMedia },
                onStatusBanner = {},
                findMatch = { provider ->
                    if (provider.name == "Fast480Provider") {
                        delay(50L)
                        ProviderPlaybackOption(provider.name, "https://fast480.example.com/watch")
                    } else {
                        delay(500L)
                        ProviderPlaybackOption(provider.name, "https://slow1080.example.com/watch")
                    }
                },
                extractStream = { pageUrl ->
                    if (pageUrl.contains("fast480")) {
                        Result.success(baseMedia(streamUrl = "http://example.com/480p.mp4"))
                    } else {
                        Result.success(baseMedia(streamUrl = "http://example.com/1080p.mp4"))
                    }
                },
                onFirstValidMedia = { _, _, updated -> playingMedia = updated },
                onAdditionalSourceOptions = { updated -> playingMedia = updated },
                getActiveVideoHeight = { 480 },
                canTriggerSeamlessUpgrade = { candidateUrl ->
                    PlaybackSourceScanCoordinator.shouldAllowSeamlessUpgrade(
                        videoQualityPreference = qualityPreference,
                        isManualQuality = isManualQuality,
                        isManualSource = isManualSource,
                        candidateStreamUrl = candidateUrl,
                        rolledBackUpgradeUrls = emptySet()
                    )
                },
                onUpgradeCandidate = { upgrade -> pendingUpgrade = upgrade }
            )

            assertEquals(PlaybackRecoveryResult.Switched("http://example.com/480p.mp4"), result)
            advanceUntilIdle()
            return pendingUpgrade
        }

        assertFalse(
            PlaybackSourceScanCoordinator.shouldAllowSeamlessUpgrade(
                videoQualityPreference = VideoQualityPreference.LOW,
                isManualQuality = false,
                isManualSource = false,
                candidateStreamUrl = "http://example.com/1080p.mp4",
                rolledBackUpgradeUrls = emptySet()
            )
        )
        assertFalse(
            PlaybackSourceScanCoordinator.shouldAllowSeamlessUpgrade(
                videoQualityPreference = VideoQualityPreference.AUTO,
                isManualQuality = true,
                isManualSource = false,
                candidateStreamUrl = "http://example.com/1080p.mp4",
                rolledBackUpgradeUrls = emptySet()
            )
        )
        assertFalse(
            PlaybackSourceScanCoordinator.shouldAllowSeamlessUpgrade(
                videoQualityPreference = VideoQualityPreference.AUTO,
                isManualQuality = false,
                isManualSource = true,
                candidateStreamUrl = "http://example.com/1080p.mp4",
                rolledBackUpgradeUrls = emptySet()
            )
        )

        assertNull(
            "Seamless upgrade must be blocked when video quality preference is LOW",
            runScenario(VideoQualityPreference.LOW, isManualQuality = false, isManualSource = false)
        )
        assertNull(
            "Seamless upgrade must be blocked when manual quality is selected",
            runScenario(VideoQualityPreference.AUTO, isManualQuality = true, isManualSource = false)
        )
        assertNull(
            "Seamless upgrade must be blocked when manual source is selected",
            runScenario(VideoQualityPreference.AUTO, isManualQuality = false, isManualSource = true)
        )
    }

    // Oturum değiştiğinde eski tarama sonuçlarının yok sayıldığını doğrulayan test
    @Test
    fun `ignores late background scan results if playbackSessionId has changed`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        var playingMedia = baseMedia()
        var pendingUpgrade: PendingQualityUpgrade? = null
        var additionalOptionsCount = 0
        val lateExtractStarted = CompletableDeferred<Unit>()
        val lateExtractResult = CompletableDeferred<Result<MediaItem>>()

        val fastProvider = SiteProvider(name = "Fast480Provider", mainUrl = "https://fast480.example.com")
        val slowProvider = SiteProvider(name = "Slow1080Provider", mainUrl = "https://slow1080.example.com")

        val result = coordinator.scanProvidersInParallel(
            scope = this,
            dispatcher = dispatcher,
            failedMediaId = "media-1",
            currentMedia = playingMedia,
            safeResumeMs = 0L,
            candidateProviders = listOf(fastProvider, slowProvider),
            sessionFailedProviders = mutableSetOf(),
            sessionFailedEmbedUrls = mutableSetOf(),
            getCurrentPlayingMedia = { playingMedia },
            onStatusBanner = {},
            findMatch = { provider ->
                if (provider.name == "Fast480Provider") {
                    delay(50L)
                    ProviderPlaybackOption(provider.name, "https://fast480.example.com/watch")
                } else {
                    delay(200L)
                    ProviderPlaybackOption(provider.name, "https://slow1080.example.com/watch")
                }
            },
            extractStream = { pageUrl ->
                if (pageUrl.contains("fast480")) {
                    Result.success(baseMedia(streamUrl = "http://example.com/480p.mp4"))
                } else {
                    withContext(NonCancellable) {
                        lateExtractStarted.complete(Unit)
                        lateExtractResult.await()
                    }
                }
            },
            onFirstValidMedia = { _, _, updated -> playingMedia = updated },
            onAdditionalSourceOptions = {
                additionalOptionsCount++
                playingMedia = it
            },
            getActiveVideoHeight = { 480 },
            canTriggerSeamlessUpgrade = { true },
            onUpgradeCandidate = { upgrade -> pendingUpgrade = upgrade }
        )

        assertEquals(PlaybackRecoveryResult.Switched("http://example.com/480p.mp4"), result)

        advanceTimeBy(250L)
        runCurrent()
        assertTrue("Late background extraction should have started before session reset", lateExtractStarted.isCompleted)

        val initialSessionId = coordinator.sessionId
        val newSessionId = coordinator.resetSession()
        assertTrue("Session ID should increment", newSessionId > initialSessionId)
        assertEquals(newSessionId, coordinator.sessionId)

        lateExtractResult.complete(Result.success(baseMedia(streamUrl = "http://example.com/1080p.mp4")))
        advanceUntilIdle()

        assertNull("Late background scan result must be ignored after session change", pendingUpgrade)
        assertEquals("Late background scan result must not mutate source options", 0, additionalOptionsCount)
    }
}
