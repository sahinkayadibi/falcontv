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

    // Ön-taramanın tüm aktif siteleri paralel tarayıp bestVerifiedQualityLabel'ı .m3u8 RESOLUTION bilgisine göre (720p -> 1080p) güncellediğini doğrulayan test
    @Test
    fun `detail pre-scan scans all enabled sites in parallel and upgrades bestVerifiedQualityLabel from m3u8 resolution 720p to 1080p`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val site720 = SiteProvider(name = "SiteA", mainUrl = "https://sitea.example.com", isEnabled = true)
        val site1080 = SiteProvider(name = "SiteB", mainUrl = "https://siteb.example.com", isEnabled = true)
        val disabledSite = SiteProvider(name = "DisabledSite", mainUrl = "https://disabled.example.com", isEnabled = false)
        var disabledWasScanned = false

        val states = mutableListOf<DetailSourceScanState>()
        val m3u8720 = """
            #EXTM3U
            #EXT-X-STREAM-INF:BANDWIDTH=1500000,RESOLUTION=1280x720
            720.m3u8
        """.trimIndent()
        val m3u81080 = """
            #EXTM3U
            #EXT-X-STREAM-INF:BANDWIDTH=3500000,RESOLUTION=1920x1080
            1080.m3u8
        """.trimIndent()

        coordinator.startDetailPreScan(
            scope = this,
            dispatcher = dispatcher,
            cacheKey = "tmdb://movie/100|tmdb://movie/100",
            contentTitle = "Inception",
            targetEpisodeLabel = "",
            targetEpisode = Episode(title = "Inception", url = "tmdb://movie/100"),
            providers = listOf(site720, site1080, disabledSite),
            preferredAudioLanguage = AudioLanguagePreference.TURKISH,
            initialDelayMs = 0L,
            findMatch = { provider ->
                when (provider.name) {
                    "SiteA" -> {
                        delay(50L)
                        ProviderPlaybackOption("SiteA", "https://sitea.example.com/inception")
                    }
                    "SiteB" -> {
                        delay(300L)
                        ProviderPlaybackOption("SiteB", "https://siteb.example.com/inception")
                    }
                    else -> {
                        disabledWasScanned = true
                        ProviderPlaybackOption(provider.name, "https://disabled.example.com/inception")
                    }
                }
            },
            extractStream = { provider, opt ->
                val url = if (provider.name == "SiteA") {
                    "https://cdn-a.example.com/stream/master.m3u8"
                } else {
                    "https://cdn-b.example.com/stream/master.m3u8"
                }
                Result.success(
                    MediaItem(
                        title = "Inception",
                        streamUrl = url,
                        sourcePageUrl = opt.pageUrl,
                        sourceOptions = listOf(
                            StreamSourceOption(
                                id = "${provider.name}_opt",
                                label = "Türkçe Dublaj • VidMoly",
                                languageLabel = "Türkçe Dublaj",
                                embedUrl = opt.pageUrl,
                                providerName = provider.name
                            )
                        ),
                        activeSourceId = "${provider.name}_opt"
                    )
                )
            },
            probeM3u8ResolutionHeight = { media ->
                val manifest = if (media.streamUrl.contains("cdn-a")) m3u8720 else m3u81080
                PlaybackSourceScanCoordinator.parseMaxResolutionHeightFromM3u8(manifest)
            },
            onStateUpdated = { states.add(it) }
        )

        advanceTimeBy(100L)
        runCurrent()
        val midState = states.last()
        assertTrue("Pre-scan should still be running while SiteB is scanning", midState.isScanning)
        assertEquals(2, midState.totalSites)
        assertEquals(1, midState.scannedCount)
        assertEquals("720p", midState.bestVerifiedQualityLabel)

        advanceUntilIdle()
        val finalState = states.last()
        assertFalse("Disabled site must never be scanned", disabledWasScanned)
        assertFalse("Pre-scan must set isScanning to false upon completion", finalState.isScanning)
        assertEquals(2, finalState.scannedCount)
        assertEquals(2, finalState.sources.size)
        assertEquals("1080p", finalState.bestVerifiedQualityLabel)
        assertEquals("SiteB", finalState.sources.first().providerName)
        assertEquals(1080, finalState.sources.first().verifiedHeight)
    }

    // Tarama tamamlandığında hiç kaynak bulunamadıysa isScanning=false ve "Kaynak Yok" döndüğünü doğrulayan test
    @Test
    fun `detail pre-scan finishes with isScanning false and Kaynak Yok when no sources found`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val site1 = SiteProvider(name = "EmptySite1", mainUrl = "https://empty1.example.com", isEnabled = true)
        val site2 = SiteProvider(name = "EmptySite2", mainUrl = "https://empty2.example.com", isEnabled = true)
        var latestState = DetailSourceScanState()

        coordinator.startDetailPreScan(
            scope = this,
            dispatcher = dispatcher,
            cacheKey = "tmdb://movie/404|tmdb://movie/404",
            contentTitle = "Missing Movie",
            targetEpisodeLabel = "",
            targetEpisode = null,
            providers = listOf(site1, site2),
            findMatch = {
                delay(50L)
                null
            },
            extractStream = { _, _ -> Result.failure(Exception("Not found")) },
            probeM3u8ResolutionHeight = { 0 },
            onStateUpdated = { latestState = it }
        )

        advanceUntilIdle()

        assertFalse("isScanning must be false after all sites finish", latestState.isScanning)
        assertEquals(2, latestState.scannedCount)
        assertEquals(2, latestState.totalSites)
        assertTrue(latestState.sources.isEmpty())
        assertEquals("Kaynak Yok", latestState.bestVerifiedQualityLabel)
    }

    // Detay ekranı kapanınca ön-taramanın iptal edildiğini ve kullanıcının seçtiği kaynağın doğrudan başlatıldığını doğrulayan test
    @Test
    fun `detail pre-scan cancels on dismiss and manual source selection launches chosen source directly`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val slowSite = SiteProvider(name = "SlowSite", mainUrl = "https://slow.example.com", isEnabled = true)
        var slowFinished = false
        var latestState = DetailSourceScanState()

        coordinator.startDetailPreScan(
            scope = this,
            dispatcher = dispatcher,
            cacheKey = "tmdb://movie/777|tmdb://movie/777",
            contentTitle = "Slow Movie",
            targetEpisodeLabel = "",
            targetEpisode = null,
            providers = listOf(slowSite),
            initialDelayMs = 0L,
            findMatch = {
                delay(5_000L)
                slowFinished = true
                ProviderPlaybackOption("SlowSite", "https://slow.example.com/watch")
            },
            extractStream = { _, opt ->
                Result.success(baseMedia(streamUrl = "https://slow.example.com/1080p.m3u8").copy(sourcePageUrl = opt.pageUrl))
            },
            probeM3u8ResolutionHeight = { 1080 },
            onStateUpdated = { latestState = it }
        )

        advanceTimeBy(100L)
        runCurrent()
        assertTrue(coordinator.isDetailScanRunning)

        // Detay ekranı kapandığında tarama iptal edilir
        coordinator.cancelDetailPreScan { latestState = it }
        advanceUntilIdle()

        assertFalse("Slow provider must be cancelled when detail screen closes", slowFinished)
        assertFalse(coordinator.isDetailScanRunning)
        assertFalse(latestState.isScanning)

        // Kullanıcının listeden seçtiği belirli kaynak doğrudan başlatılır ve otomatik değiştirme kilitlenir
        val source1080Opt = StreamSourceOption(
            id = "src_a",
            label = "Türkçe Altyazılı • 1080p",
            languageLabel = "Türkçe Altyazılı",
            embedUrl = "https://sitea.example.com/watch",
            providerName = "SiteA"
        )
        val source720Opt = StreamSourceOption(
            id = "src_b",
            label = "Türkçe Dublaj • 720p",
            languageLabel = "Türkçe Dublaj",
            embedUrl = "https://siteb.example.com/watch",
            providerName = "SiteB"
        )
        val sourceA = VerifiedDetailSource(
            id = "src_a",
            providerName = "SiteA",
            streamUrl = "https://cdn-a.example.com/1080p.m3u8",
            pageUrl = "https://sitea.example.com/watch",
            serverName = "Rapidrame",
            languageLabel = "Türkçe Altyazılı",
            verifiedHeight = 1080,
            verifiedQualityLabel = "1080p",
            mediaItem = baseMedia(streamUrl = "https://cdn-a.example.com/1080p.m3u8"),
            sourceOption = source1080Opt
        )
        val sourceB = VerifiedDetailSource(
            id = "src_b",
            providerName = "SiteB",
            streamUrl = "https://cdn-b.example.com/720p.m3u8",
            pageUrl = "https://siteb.example.com/watch",
            serverName = "VidMoly",
            languageLabel = "Türkçe Dublaj",
            verifiedHeight = 720,
            verifiedQualityLabel = "720p",
            mediaItem = baseMedia(streamUrl = "https://cdn-b.example.com/720p.m3u8"),
            sourceOption = source720Opt
        )

        val manualLaunch = PlaybackSourceScanCoordinator.buildManualSelectionPlaybackMedia(
            selected = sourceB,
            allSources = listOf(sourceA, sourceB),
            displayTitle = "Test Movie",
            resumePositionMs = 45_000L
        )

        assertTrue("manualSourceSelected must be true to prevent auto override", manualLaunch.manualSourceSelected)
        assertEquals("https://cdn-b.example.com/720p.m3u8", manualLaunch.mediaItem.streamUrl)
        assertEquals("src_b", manualLaunch.mediaItem.activeSourceId)
        assertEquals("SiteB", manualLaunch.providerName)
        assertEquals(45_000L, manualLaunch.mediaItem.startPositionMs)
        assertTrue(
            "Other discovered sources must be carried into player sourceOptions",
            manualLaunch.mediaItem.sourceOptions.any { it.providerName == "SiteA" } &&
                manualLaunch.mediaItem.sourceOptions.any { it.providerName == "SiteB" }
        )
        assertFalse(
            "Seamless auto-upgrade must be blocked when manualSourceSelected is true",
            PlaybackSourceScanCoordinator.shouldAllowSeamlessUpgrade(
                videoQualityPreference = VideoQualityPreference.AUTO,
                isManualQuality = false,
                isManualSource = manualLaunch.manualSourceSelected,
                candidateStreamUrl = sourceA.streamUrl,
                rolledBackUpgradeUrls = emptySet()
            )
        )
    }

    // Dizi hedef bölüm çözümleme kuralı: S2 B5 yarım -> S2 B5, S2 B5 bitti -> S2 B6, sezon finali bitti -> S3 B1
    @Test
    fun `resolveNextTargetEpisode targets incomplete S2B5, next S2B6 after completion, and S3B1 after season finale`() {
        val seriesId = "tmdb://tv/999"
        val episodes = listOf(
            Episode(title = "Bölüm 1", url = "$seriesId?season=1&episode=1", episodeCode = "S1 B1"),
            Episode(title = "Bölüm 2", url = "$seriesId?season=1&episode=2", episodeCode = "S1 B2"),
            Episode(title = "Bölüm 4", url = "$seriesId?season=2&episode=4", episodeCode = "S2 B4"),
            Episode(title = "Bölüm 5", url = "$seriesId?season=2&episode=5", episodeCode = "S2 B5"),
            Episode(title = "Bölüm 6", url = "$seriesId?season=2&episode=6", episodeCode = "S2 B6"),
            Episode(title = "Yeni Sezon", url = "$seriesId?season=3&episode=1", episodeCode = "S3 B1"),
            Episode(title = "Final", url = "$seriesId?season=3&episode=2", episodeCode = "S3 B2")
        )

        // 0) Hiç izlenmediyse -> S1 B1
        val neverWatchedTarget = resolveNextTargetEpisode(seriesId, episodes, emptyMap())
        assertEquals("S1 B1", neverWatchedTarget?.episodeCode)

        // 1) S2 B5 yarım kaldıysa (< %90) -> S2 B5
        val s2b5Url = "$seriesId?season=2&episode=5"
        val s2b5HalfHistory = mapOf(
            WatchProgressHelper.normalizeEpisodeKey(s2b5Url) to WatchProgress(
                episodeKey = WatchProgressHelper.normalizeEpisodeKey(s2b5Url),
                contentKey = seriesId,
                title = "Test Series",
                episodeCode = "S2 B5",
                episodeUrl = s2b5Url,
                contentDetailUrl = seriesId,
                isSeries = true,
                positionMs = 1_200_000L, // 20 dk / 50 dk = %40
                durationMs = 3_000_000L,
                lastWatchedAt = 1000L
            )
        )
        val halfTarget = resolveNextTargetEpisode(seriesId, episodes, s2b5HalfHistory)
        assertEquals("S2 B5", halfTarget?.episodeCode)

        // 2) S2 B5 tamamlandıysa (>= %90 / isCompleted) -> S2 B6
        val s2b5DoneHistory = mapOf(
            WatchProgressHelper.normalizeEpisodeKey(s2b5Url) to WatchProgress(
                episodeKey = WatchProgressHelper.normalizeEpisodeKey(s2b5Url),
                contentKey = seriesId,
                title = "Test Series",
                episodeCode = "S2 B5",
                episodeUrl = s2b5Url,
                contentDetailUrl = seriesId,
                isSeries = true,
                positionMs = 2_850_000L, // %95
                durationMs = 3_000_000L,
                lastWatchedAt = 2000L
            )
        )
        val nextInSeasonTarget = resolveNextTargetEpisode(seriesId, episodes, s2b5DoneHistory)
        assertEquals("S2 B6", nextInSeasonTarget?.episodeCode)

        // 3) Sezon 2 finali (S2 B6) tamamlandıysa -> S3 B1
        val s2b6Url = "$seriesId?season=2&episode=6"
        val seasonFinaleDoneHistory = s2b5DoneHistory + (
            WatchProgressHelper.normalizeEpisodeKey(s2b6Url) to WatchProgress(
                episodeKey = WatchProgressHelper.normalizeEpisodeKey(s2b6Url),
                contentKey = seriesId,
                title = "Test Series",
                episodeCode = "S2 B6",
                episodeUrl = s2b6Url,
                contentDetailUrl = seriesId,
                isSeries = true,
                positionMs = 2_900_000L,
                durationMs = 3_000_000L,
                lastWatchedAt = 3000L
            )
        )
        val nextSeasonTarget = resolveNextTargetEpisode(seriesId, episodes, seasonFinaleDoneHistory)
        assertEquals("S3 B1", nextSeasonTarget?.episodeCode)

        // 4) Tüm yayınlanmış bölümler bitmişse (S3 B2 tamamlandı) -> son mevcut bölüm S3 B2
        val s3b2Url = "$seriesId?season=3&episode=2"
        val allCompletedHistory = seasonFinaleDoneHistory + (
            WatchProgressHelper.normalizeEpisodeKey(s3b2Url) to WatchProgress(
                episodeKey = WatchProgressHelper.normalizeEpisodeKey(s3b2Url),
                contentKey = seriesId,
                title = "Test Series",
                episodeCode = "S3 B2",
                episodeUrl = s3b2Url,
                contentDetailUrl = seriesId,
                isSeries = true,
                positionMs = 2_950_000L,
                durationMs = 3_000_000L,
                lastWatchedAt = 4000L
            )
        )
        val lastAvailableTarget = resolveNextTargetEpisode(seriesId, episodes, allCompletedHistory)
        assertEquals("S3 B2", lastAvailableTarget?.episodeCode)
    }
}
