package com.example.falcontv.ui.player

import com.example.falcontv.data.model.Episode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PlayerPlaybackHelperTest {

    @Test
    fun `series intro skip advances moderately and never reappears after first skip`() {
        val spec = PlayerPlaybackHelper.resolveIntroSkipSpec(
            skipEnabled = true,
            hasReachedReady = true,
            hasAlreadySkippedIntro = false,
            isSeries = true,
            currentPositionMs = 8_000L,
            totalDurationMs = 2_600_000L // ~43 min episode
        )
        assertNotNull(spec)
        assertEquals(43_000L, spec!!.targetPositionMs)
        assertEquals("Girişi Atla (+35 sn)", spec.label)

        // Once skipped, button must NEVER appear a second time even if still inside intro window
        val afterSkip = PlayerPlaybackHelper.resolveIntroSkipSpec(
            skipEnabled = true,
            hasReachedReady = true,
            hasAlreadySkippedIntro = true,
            isSeries = true,
            currentPositionMs = 43_000L,
            totalDurationMs = 2_600_000L
        )
        assertNull(afterSkip)
    }

    @Test
    fun `series intro skip caps target at 70s and never overshoots deep into episode`() {
        val lateClick = PlayerPlaybackHelper.resolveIntroSkipSpec(
            skipEnabled = true,
            hasReachedReady = true,
            hasAlreadySkippedIntro = false,
            isSeries = true,
            currentPositionMs = 50_000L,
            totalDurationMs = 2_600_000L
        )
        assertNotNull(lateClick)
        assertEquals(70_000L, lateClick!!.targetPositionMs)
        assertEquals("Girişi Atla (+20 sn)", lateClick.label)

        // Past 55s window: do not show intro skip
        val pastWindow = PlayerPlaybackHelper.resolveIntroSkipSpec(
            skipEnabled = true,
            hasReachedReady = true,
            hasAlreadySkippedIntro = false,
            isSeries = true,
            currentPositionMs = 60_000L,
            totalDurationMs = 2_600_000L
        )
        assertNull(pastWindow)
    }

    @Test
    fun `movie intro skip uses short 20s jump capped at 35s`() {
        val movieSpec = PlayerPlaybackHelper.resolveIntroSkipSpec(
            skipEnabled = true,
            hasReachedReady = true,
            hasAlreadySkippedIntro = false,
            isSeries = false,
            currentPositionMs = 5_000L,
            totalDurationMs = 7_200_000L // 120 min movie
        )
        assertNotNull(movieSpec)
        assertEquals(25_000L, movieSpec!!.targetPositionMs)
        assertEquals("Girişi Atla (+20 sn)", movieSpec.label)

        // After 25s in movie: hidden
        val after25s = PlayerPlaybackHelper.resolveIntroSkipSpec(
            skipEnabled = true,
            hasReachedReady = true,
            hasAlreadySkippedIntro = false,
            isSeries = false,
            currentPositionMs = 26_000L,
            totalDurationMs = 7_200_000L
        )
        assertNull(after25s)
    }

    @Test
    fun `credits skip shows only in last 50s when next episode exists and not skipped`() {
        val total = 2_600_000L
        assertFalse(
            PlayerPlaybackHelper.shouldShowCreditsSkip(
                skipEnabled = true,
                hasReachedReady = true,
                hasAlreadySkippedCredits = false,
                hasNextEpisode = true,
                currentPositionMs = total - 75_000L,
                totalDurationMs = total
            )
        )
        assertTrue(
            PlayerPlaybackHelper.shouldShowCreditsSkip(
                skipEnabled = true,
                hasReachedReady = true,
                hasAlreadySkippedCredits = false,
                hasNextEpisode = true,
                currentPositionMs = total - 35_000L,
                totalDurationMs = total
            )
        )
        assertFalse(
            PlayerPlaybackHelper.shouldShowCreditsSkip(
                skipEnabled = true,
                hasReachedReady = true,
                hasAlreadySkippedCredits = true,
                hasNextEpisode = true,
                currentPositionMs = total - 35_000L,
                totalDurationMs = total
            )
        )
    }

    @Test
    fun `auto next countdown triggers only in the last 12 seconds`() {
        val total = 2_600_000L
        // More than 12 seconds left (e.g. 15s) -> should be false
        assertFalse(
            PlayerPlaybackHelper.shouldShowAutoNextCountdown(
                isSeries = true,
                hasNextEpisode = true,
                hasReachedReady = true,
                isDismissedForEpisode = false,
                currentPositionMs = total - 15_000L,
                totalDurationMs = total
            )
        )
        // Exactly 12 seconds left -> should be true
        assertTrue(
            PlayerPlaybackHelper.shouldShowAutoNextCountdown(
                isSeries = true,
                hasNextEpisode = true,
                hasReachedReady = true,
                isDismissedForEpisode = false,
                currentPositionMs = total - 12_000L,
                totalDurationMs = total
            )
        )
        // 5 seconds left -> should be true
        assertTrue(
            PlayerPlaybackHelper.shouldShowAutoNextCountdown(
                isSeries = true,
                hasNextEpisode = true,
                hasReachedReady = true,
                isDismissedForEpisode = false,
                currentPositionMs = total - 5_000L,
                totalDurationMs = total
            )
        )
    }

    @Test
    fun `findAdjacentEpisodes resolves previous and next in ascending and descending lists`() {
        val ep1 = Episode(title = "Bölüm 1", url = "tmdb://tv/62650?season=1&episode=1", episodeCode = "S1 B1")
        val ep2 = Episode(title = "Bölüm 2", url = "tmdb://tv/62650?season=1&episode=2", episodeCode = "S1 B2")
        val ep3 = Episode(title = "Bölüm 3", url = "tmdb://tv/62650?season=1&episode=3", episodeCode = "S1 B3")

        val ascMid = PlayerPlaybackHelper.findAdjacentEpisodes(listOf(ep1, ep2, ep3), ep2.url)
        assertEquals(ep1, ascMid.previous)
        assertEquals(ep3, ascMid.next)

        val ascFirst = PlayerPlaybackHelper.findAdjacentEpisodes(listOf(ep1, ep2, ep3), ep1.url)
        assertNull(ascFirst.previous)
        assertEquals(ep2, ascFirst.next)

        val ascLast = PlayerPlaybackHelper.findAdjacentEpisodes(listOf(ep1, ep2, ep3), ep3.url)
        assertEquals(ep2, ascLast.previous)
        assertNull(ascLast.next)

        // Descending scraped order (newest first: B3, B2, B1) must still map prev=B1, next=B3
        val descMid = PlayerPlaybackHelper.findAdjacentEpisodes(listOf(ep3, ep2, ep1), ep2.url)
        assertEquals(ep1, descMid.previous)
        assertEquals(ep3, descMid.next)
    }

    @Test
    fun `formatQualityBadge handles standard and cinemascope resolutions`() {
        assertEquals("4K UHD", PlayerPlaybackHelper.formatQualityBadge(3840, 2160))
        assertEquals("4K UHD", PlayerPlaybackHelper.formatQualityBadge(3840, 1600))
        assertEquals("1440p QHD", PlayerPlaybackHelper.formatQualityBadge(2560, 1440))
        assertEquals("1080p FHD", PlayerPlaybackHelper.formatQualityBadge(1920, 1080))
        assertEquals("1080p FHD", PlayerPlaybackHelper.formatQualityBadge(1920, 800))
        assertEquals("720p HD", PlayerPlaybackHelper.formatQualityBadge(1280, 720))
        assertEquals("720p HD", PlayerPlaybackHelper.formatQualityBadge(1280, 534))
        assertEquals("480p SD", PlayerPlaybackHelper.formatQualityBadge(854, 480))
        assertNull(PlayerPlaybackHelper.formatQualityBadge(0, 0))

        assertEquals("2160p (4K)", PlayerPlaybackHelper.formatQualityTierLabel(3840, 1600))
        assertEquals("1080p", PlayerPlaybackHelper.formatQualityTierLabel(1920, 800))
        assertEquals("720p", PlayerPlaybackHelper.formatQualityTierLabel(1280, 534))
        assertEquals("1080p (4.5 Mbps)", PlayerPlaybackHelper.formatQualityOptionLabel(1920, 800, 4_500_000))
    }

    @Test
    fun `shouldAutoUpgradeQuality respects user quality preference and manual override`() {
        assertTrue(
            PlayerPlaybackHelper.shouldAutoUpgradeQuality(
                preference = com.example.falcontv.data.model.VideoQualityPreference.AUTO,
                currentWidth = 1280,
                currentHeight = 720,
                candidateWidth = 1920,
                candidateHeight = 1080,
                isManualQualityOverride = false
            )
        )
        assertTrue(
            PlayerPlaybackHelper.shouldAutoUpgradeQuality(
                preference = com.example.falcontv.data.model.VideoQualityPreference.HIGHEST,
                currentWidth = 1920,
                currentHeight = 1080,
                candidateWidth = 3840,
                candidateHeight = 1600,
                isManualQualityOverride = false
            )
        )
        assertFalse(
            PlayerPlaybackHelper.shouldAutoUpgradeQuality(
                preference = com.example.falcontv.data.model.VideoQualityPreference.AUTO,
                currentWidth = 1920,
                currentHeight = 1080,
                candidateWidth = 1280,
                candidateHeight = 720,
                isManualQualityOverride = false
            )
        )
        assertFalse(
            PlayerPlaybackHelper.shouldAutoUpgradeQuality(
                preference = com.example.falcontv.data.model.VideoQualityPreference.LOW,
                currentWidth = 854,
                currentHeight = 480,
                candidateWidth = 1920,
                candidateHeight = 1080,
                isManualQualityOverride = false
            )
        )
        assertFalse(
            PlayerPlaybackHelper.shouldAutoUpgradeQuality(
                preference = com.example.falcontv.data.model.VideoQualityPreference.HIGHEST,
                currentWidth = 1280,
                currentHeight = 720,
                candidateWidth = 3840,
                candidateHeight = 2160,
                isManualQualityOverride = true
            )
        )
    }

    @Test
    fun `inferResolutionHintFromText extracts resolution keywords cleanly`() {
        assertEquals(3840 to 2160, PlayerPlaybackHelper.inferResolutionHintFromText("https://cdn.example/movie_4k.m3u8"))
        assertEquals(1920 to 1080, PlayerPlaybackHelper.inferResolutionHintFromText("FullHD • 1080p"))
        assertEquals(1280 to 720, PlayerPlaybackHelper.inferResolutionHintFromText("stream-720p.mp4"))
        assertEquals(0 to 0, PlayerPlaybackHelper.inferResolutionHintFromText("https://cdn.example/master.m3u8"))
    }

    @Test
    fun `shouldStartBackground1080pScan enforces all 4 prerequisites strictly`() {
        // Tüm 4 koşul sağlanıyor: 720p aktif, AUTO, manuel seçim yok, akışta 1080p track yok
        assertTrue(
            PlayerPlaybackHelper.shouldStartBackground1080pScan(
                preference = com.example.falcontv.data.model.VideoQualityPreference.AUTO,
                activeWidth = 1280,
                activeHeight = 720,
                maxAvailableTrackTier = 720,
                isManualQualityOverride = false,
                isManualSourceSelection = false
            )
        )
        assertTrue(
            PlayerPlaybackHelper.shouldStartBackground1080pScan(
                preference = com.example.falcontv.data.model.VideoQualityPreference.HIGHEST,
                activeWidth = 854,
                activeHeight = 480,
                maxAvailableTrackTier = 720,
                isManualQualityOverride = false,
                isManualSourceSelection = false
            )
        )

        // Koşul 4 ihlali: mevcut akışta zaten 1080p track var (ABR halleder, gereksiz tarama yapma)
        assertFalse(
            PlayerPlaybackHelper.shouldStartBackground1080pScan(
                preference = com.example.falcontv.data.model.VideoQualityPreference.AUTO,
                activeWidth = 1280,
                activeHeight = 720,
                maxAvailableTrackTier = 1080,
                isManualQualityOverride = false,
                isManualSourceSelection = false
            )
        )

        // Koşul 1 ihlali: sinemaskop 1080p (1920x800) zaten 1080p katmanında
        assertFalse(
            PlayerPlaybackHelper.shouldStartBackground1080pScan(
                preference = com.example.falcontv.data.model.VideoQualityPreference.AUTO,
                activeWidth = 1920,
                activeHeight = 800,
                maxAvailableTrackTier = 0,
                isManualQualityOverride = false,
                isManualSourceSelection = false
            )
        )

        // Koşul 2 ihlali: LOW ayarı
        assertFalse(
            PlayerPlaybackHelper.shouldStartBackground1080pScan(
                preference = com.example.falcontv.data.model.VideoQualityPreference.LOW,
                activeWidth = 1280,
                activeHeight = 720,
                maxAvailableTrackTier = 720,
                isManualQualityOverride = false,
                isManualSourceSelection = false
            )
        )

        // Koşul 3 ihlali: manuel kalite override veya manuel kaynak seçimi
        assertFalse(
            PlayerPlaybackHelper.shouldStartBackground1080pScan(
                preference = com.example.falcontv.data.model.VideoQualityPreference.AUTO,
                activeWidth = 1280,
                activeHeight = 720,
                maxAvailableTrackTier = 720,
                isManualQualityOverride = true,
                isManualSourceSelection = false
            )
        )
        assertFalse(
            PlayerPlaybackHelper.shouldStartBackground1080pScan(
                preference = com.example.falcontv.data.model.VideoQualityPreference.AUTO,
                activeWidth = 1280,
                activeHeight = 720,
                maxAvailableTrackTier = 720,
                isManualQualityOverride = false,
                isManualSourceSelection = true
            )
        )
    }

    @Test
    fun `audio classification and compatibility prevents dublaj-altyazi cross switching`() {
        assertEquals(StreamAudioKind.DUBBED, PlayerPlaybackHelper.classifyStreamAudioKind("Türkçe Dublaj • VidMoly"))
        assertEquals(StreamAudioKind.SUBTITLED, PlayerPlaybackHelper.classifyStreamAudioKind("Türkçe Altyazılı • DBX Pro"))
        assertEquals(StreamAudioKind.DUAL, PlayerPlaybackHelper.classifyStreamAudioKind("Çift Dil", "Dublaj / Altyazı"))
        assertEquals(StreamAudioKind.UNKNOWN, PlayerPlaybackHelper.classifyStreamAudioKind("Varsayılan Kaynak"))

        assertEquals(
            AudioCompatibility.MISMATCH,
            PlayerPlaybackHelper.evaluateAudioCompatibility(StreamAudioKind.DUBBED, StreamAudioKind.SUBTITLED)
        )
        assertEquals(
            AudioCompatibility.MISMATCH,
            PlayerPlaybackHelper.evaluateAudioCompatibility(StreamAudioKind.SUBTITLED, StreamAudioKind.DUBBED)
        )
        assertEquals(
            AudioCompatibility.MATCH,
            PlayerPlaybackHelper.evaluateAudioCompatibility(StreamAudioKind.DUBBED, StreamAudioKind.DUBBED)
        )
        assertEquals(
            AudioCompatibility.MATCH,
            PlayerPlaybackHelper.evaluateAudioCompatibility(StreamAudioKind.SUBTITLED, StreamAudioKind.DUAL)
        )
        assertEquals(
            AudioCompatibility.UNCERTAIN,
            PlayerPlaybackHelper.evaluateAudioCompatibility(StreamAudioKind.DUBBED, StreamAudioKind.UNKNOWN)
        )
    }

    @Test
    fun `decideBackground1080pUpgrade enforces 20s window, 5s duration diff, audio match and manual override`() {
        val prefAuto = com.example.falcontv.data.model.VideoQualityPreference.AUTO

        // 1) İlk 20 sn + aynı dil + <= 5 sn süre farkı + sinemaskop 1080p -> sessiz otomatik geçiş
        assertEquals(
            QualityUpgradeDecision.SILENT_AUTO_SWITCH,
            PlayerPlaybackHelper.decideBackground1080pUpgrade(
                preference = prefAuto,
                currentWidth = 1280,
                currentHeight = 720,
                maxAvailableTrackTier = 720,
                candidateWidth = 1920,
                candidateHeight = 800,
                isManualQualityOverride = false,
                isManualSourceSelection = false,
                currentPositionMs = 14_500L,
                currentDurationMs = 2_600_000L,
                candidateDurationMs = 2_604_800L, // 4.8 sn fark <= 5 sn
                currentAudioKind = StreamAudioKind.SUBTITLED,
                candidateAudioKind = StreamAudioKind.SUBTITLED
            )
        )

        // 2) 20 sn sınırı geçildiyse (21 sn) izlemeyi bölme -> köşe onay bildirimi (PROMPT_USER)
        assertEquals(
            QualityUpgradeDecision.PROMPT_USER,
            PlayerPlaybackHelper.decideBackground1080pUpgrade(
                preference = prefAuto,
                currentWidth = 1280,
                currentHeight = 720,
                maxAvailableTrackTier = 720,
                candidateWidth = 1920,
                candidateHeight = 1080,
                isManualQualityOverride = false,
                isManualSourceSelection = false,
                currentPositionMs = 21_000L,
                currentDurationMs = 2_600_000L,
                candidateDurationMs = 2_600_000L,
                currentAudioKind = StreamAudioKind.DUBBED,
                candidateAudioKind = StreamAudioKind.DUBBED
            )
        )

        // 3) İlk 20 sn içinde ama süre doğrulanamadıysa -> sessiz geçme, PROMPT_USER
        assertEquals(
            QualityUpgradeDecision.PROMPT_USER,
            PlayerPlaybackHelper.decideBackground1080pUpgrade(
                preference = prefAuto,
                currentWidth = 1280,
                currentHeight = 720,
                maxAvailableTrackTier = 720,
                candidateWidth = 1920,
                candidateHeight = 1080,
                isManualQualityOverride = false,
                isManualSourceSelection = false,
                currentPositionMs = 8_000L,
                currentDurationMs = 2_600_000L,
                candidateDurationMs = 0L,
                currentAudioKind = StreamAudioKind.DUBBED,
                candidateAudioKind = StreamAudioKind.DUBBED
            )
        )

        // 4) İlk 20 sn içinde ama dil belirsizse -> sessiz geçme, PROMPT_USER
        assertEquals(
            QualityUpgradeDecision.PROMPT_USER,
            PlayerPlaybackHelper.decideBackground1080pUpgrade(
                preference = prefAuto,
                currentWidth = 1280,
                currentHeight = 720,
                maxAvailableTrackTier = 720,
                candidateWidth = 1920,
                candidateHeight = 1080,
                isManualQualityOverride = false,
                isManualSourceSelection = false,
                currentPositionMs = 8_000L,
                currentDurationMs = 2_600_000L,
                candidateDurationMs = 2_600_000L,
                currentAudioKind = StreamAudioKind.DUBBED,
                candidateAudioKind = StreamAudioKind.UNKNOWN
            )
        )

        // 5) Dil uyumsuzluğu (Dublaj -> Altyazılı) -> kesin REJECT
        assertEquals(
            QualityUpgradeDecision.REJECT,
            PlayerPlaybackHelper.decideBackground1080pUpgrade(
                preference = prefAuto,
                currentWidth = 1280,
                currentHeight = 720,
                maxAvailableTrackTier = 720,
                candidateWidth = 1920,
                candidateHeight = 1080,
                isManualQualityOverride = false,
                isManualSourceSelection = false,
                currentPositionMs = 5_000L,
                currentDurationMs = 2_600_000L,
                candidateDurationMs = 2_600_000L,
                currentAudioKind = StreamAudioKind.DUBBED,
                candidateAudioKind = StreamAudioKind.SUBTITLED
            )
        )

        // 6) Süre farkı > 5 sn (6.5 sn) -> kesin REJECT
        assertEquals(
            QualityUpgradeDecision.REJECT,
            PlayerPlaybackHelper.decideBackground1080pUpgrade(
                preference = prefAuto,
                currentWidth = 1280,
                currentHeight = 720,
                maxAvailableTrackTier = 720,
                candidateWidth = 1920,
                candidateHeight = 1080,
                isManualQualityOverride = false,
                isManualSourceSelection = false,
                currentPositionMs = 5_000L,
                currentDurationMs = 2_600_000L,
                candidateDurationMs = 2_606_500L,
                currentAudioKind = StreamAudioKind.SUBTITLED,
                candidateAudioKind = StreamAudioKind.SUBTITLED
            )
        )

        // 7) Manuel override aktifse -> kesin REJECT
        assertEquals(
            QualityUpgradeDecision.REJECT,
            PlayerPlaybackHelper.decideBackground1080pUpgrade(
                preference = prefAuto,
                currentWidth = 1280,
                currentHeight = 720,
                maxAvailableTrackTier = 720,
                candidateWidth = 1920,
                candidateHeight = 1080,
                isManualQualityOverride = true,
                isManualSourceSelection = false,
                currentPositionMs = 5_000L,
                currentDurationMs = 2_600_000L,
                candidateDurationMs = 2_600_000L,
                currentAudioKind = StreamAudioKind.SUBTITLED,
                candidateAudioKind = StreamAudioKind.SUBTITLED
            )
        )

        // 8) Aday 1080p altında (720p) -> REJECT
        assertEquals(
            QualityUpgradeDecision.REJECT,
            PlayerPlaybackHelper.decideBackground1080pUpgrade(
                preference = prefAuto,
                currentWidth = 854,
                currentHeight = 480,
                maxAvailableTrackTier = 480,
                candidateWidth = 1280,
                candidateHeight = 720,
                isManualQualityOverride = false,
                isManualSourceSelection = false,
                currentPositionMs = 5_000L,
                currentDurationMs = 2_600_000L,
                candidateDurationMs = 2_600_000L,
                currentAudioKind = StreamAudioKind.DUBBED,
                candidateAudioKind = StreamAudioKind.DUBBED
            )
        )
    }

    @Test
    fun `content 1080p source memory maintains 100-entry LRU ordering and rollback removal`() {
        var entries = emptyList<Content1080pSourceEntry>()
        for (i in 1..105) {
            entries = Content1080pSourceMemoryHelper.record(
                existing = entries,
                contentKey = "tmdb://tv/$i",
                providerName = "Provider$i",
                nowMs = i.toLong() * 1_000L
            )
        }

        // En fazla 100 içerik tutulur; en eski 1..5 atılır
        assertEquals(100, entries.size)
        assertEquals("tmdb://tv/105", entries.first().contentKey)
        assertEquals("tmdb://tv/6", entries.last().contentKey)

        // Eski bir içeriğe erişmek (touch) onu LRU başına taşır ve yeni eklemede korunur
        val (touchedProvider, afterTouch) = Content1080pSourceMemoryHelper.touchAndGetProvider(
            existing = entries,
            contentKey = "tmdb://tv/6",
            nowMs = 200_000L
        )
        assertEquals("Provider6", touchedProvider)
        assertEquals("tmdb://tv/6", afterTouch.first().contentKey)

        val afterOneMore = Content1080pSourceMemoryHelper.record(
            existing = afterTouch,
            contentKey = "tmdb://tv/106",
            providerName = "InatBox",
            nowMs = 201_000L
        )
        assertEquals(100, afterOneMore.size)
        assertTrue(afterOneMore.any { it.contentKey == "tmdb://tv/6" })
        assertFalse(afterOneMore.any { it.contentKey == "tmdb://tv/7" })

        // Aynı içerik yeni bir 1080p sağlayıcıyla güncellenince kopya oluşmaz
        val updatedSame = Content1080pSourceMemoryHelper.record(
            existing = afterOneMore,
            contentKey = "tmdb://tv/106",
            providerName = "Dizibox",
            nowMs = 202_000L
        )
        assertEquals(100, updatedSame.size)
        assertEquals("Dizibox", updatedSame.first().providerName)
        assertEquals(1, updatedSame.count { it.contentKey == "tmdb://tv/106" })

        // Arızalı 1080p sağlayıcı rollback edildiğinde hafızadan çıkarılır
        val afterRemove = Content1080pSourceMemoryHelper.remove(
            existing = updatedSame,
            contentKey = "tmdb://tv/106",
            providerName = "Dizibox"
        )
        assertFalse(afterRemove.any { it.contentKey == "tmdb://tv/106" })
    }
}
