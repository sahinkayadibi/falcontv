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
}
