package com.example.falcontv.data.model

import com.google.gson.Gson
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NewEpisodeTrackingTest {

    private val gson = Gson()

    @Test
    fun buildTrackedSeriesListCombinesFavoritesAndContinueWatchingAndFiltersNonSeries() {
        val favorites = listOf(
            ContentItem(
                id = "fav-tv-1",
                title = "Severance",
                posterUrl = "https://img/sev.jpg",
                detailUrl = "tmdb://tv/95396?title=Severance",
                category = "Dizi",
                providerName = "TMDb"
            ),
            ContentItem(
                id = "fav-movie-1",
                title = "Interstellar",
                detailUrl = "tmdb://movie/157336",
                category = "Film"
            ),
            ContentItem(
                id = "fav-live-1",
                title = "TRT 1",
                detailUrl = "https://example.com/trt1.m3u8",
                category = "Canlı TV"
            ),
            ContentItem(
                id = "fav-hidden-tv",
                title = "Hidden Show",
                detailUrl = "tmdb://tv/7777",
                category = "Dizi"
            )
        )

        val continueWatching = listOf(
            WatchProgress(
                episodeKey = "tmdb://tv/95396?season=2&episode=7",
                contentKey = "tmdb://tv/95396",
                title = "Severance",
                episodeCode = "S2 B7",
                episodeUrl = "tmdb://tv/95396?season=2&episode=7",
                contentDetailUrl = "tmdb://tv/95396",
                isSeries = true,
                positionMs = 600_000L,
                durationMs = 3_000_000L
            ),
            WatchProgress(
                episodeKey = "https://dizibox.example/dizi/dark-s1-b3",
                contentKey = "https://dizibox.example/dizi/dark",
                title = "Dark",
                episodeCode = "S1 B3",
                episodeUrl = "https://dizibox.example/dizi/dark-s1-b3",
                contentDetailUrl = "https://dizibox.example/dizi/dark",
                isSeries = true,
                positionMs = 500_000L,
                durationMs = 2_800_000L
            ),
            WatchProgress(
                episodeKey = "tmdb://movie/550",
                contentKey = "tmdb://movie/550",
                title = "Fight Club",
                episodeUrl = "tmdb://movie/550",
                contentDetailUrl = "tmdb://movie/550",
                isSeries = false,
                positionMs = 400_000L,
                durationMs = 7_000_000L
            )
        )

        val hidden = listOf(
            ContentItem(
                id = "hid-1",
                title = "Hidden Show",
                detailUrl = "tmdb://tv/7777",
                category = "Dizi"
            )
        )

        val tracked = EpisodeTrackingHelper.buildTrackedSeriesList(
            favorites = favorites,
            continueWatching = continueWatching,
            hiddenItems = hidden
        )

        assertEquals(2, tracked.size)
        assertEquals("tmdb://tv/95396", tracked[0].seriesId)
        assertEquals("Severance", tracked[0].title)
        assertEquals("https://dizibox.example/dizi/dark", tracked[1].seriesId)
        assertEquals("Dark", tracked[1].title)
    }

    @Test
    fun parseAndCompareEpisodeKeysHandlesNumericOrderingProperly() {
        val s2e9 = EpisodeTrackingHelper.parseEpisodeKey("S2 B9")
        val s2e10 = EpisodeTrackingHelper.parseEpisodeKey("S02E10")
        val s3e1 = EpisodeTrackingHelper.parseEpisodeKey("3. Sezon 1. Bölüm")
        val tmdbQuery = EpisodeTrackingHelper.parseEpisodeKey("tmdb://tv/95396?season=2&episode=8")
        val singleEp = EpisodeTrackingHelper.parseEpisodeKey("14. Bölüm")

        assertEquals(EpisodeNumberKey(2, 9), s2e9)
        assertEquals(EpisodeNumberKey(2, 10), s2e10)
        assertEquals(EpisodeNumberKey(3, 1), s3e1)
        assertEquals(EpisodeNumberKey(2, 8), tmdbQuery)
        assertEquals(EpisodeNumberKey(1, 14), singleEp)

        assertTrue(EpisodeTrackingHelper.isNewerEpisode("S2E10", "S2E9"))
        assertTrue(EpisodeTrackingHelper.isNewerEpisode("S3E1", "S2E10"))
        assertFalse(EpisodeTrackingHelper.isNewerEpisode("S2E8", "S2E8"))
        assertFalse(EpisodeTrackingHelper.isNewerEpisode("S2E7", "S2E8"))
        assertFalse(EpisodeTrackingHelper.isNewerEpisode("S2E8", null))
    }

    @Test
    fun firstTimeTrackingRecordsBaselineWithoutTriggeringNotification() {
        val tracked = TrackedSeriesRef(
            seriesId = "tmdb://tv/95396",
            title = "Severance",
            detailUrl = "tmdb://tv/95396"
        )

        val firstEval = EpisodeTrackingHelper.evaluateSeriesEpisodeUpdate(
            tracked = tracked,
            latestKey = EpisodeNumberKey(2, 7),
            latestEpisodeTitle = "Chikhai Bardo",
            lastKnownMap = emptyMap(),
            nowMillis = 1_000L
        )

        assertTrue(firstEval.isInitialBaseline)
        assertEquals("S2E7", firstEval.updatedLastKnownKey)
        assertNull(firstEval.unseenNewEpisode)

        val secondEvalSame = EpisodeTrackingHelper.evaluateSeriesEpisodeUpdate(
            tracked = tracked,
            latestKey = EpisodeNumberKey(2, 7),
            latestEpisodeTitle = "Chikhai Bardo",
            lastKnownMap = mapOf(tracked.seriesId to firstEval.updatedLastKnownKey),
            nowMillis = 2_000L
        )
        assertFalse(secondEvalSame.isInitialBaseline)
        assertNull(secondEvalSame.unseenNewEpisode)

        val thirdEvalNewer = EpisodeTrackingHelper.evaluateSeriesEpisodeUpdate(
            tracked = tracked,
            latestKey = EpisodeNumberKey(2, 8),
            latestEpisodeTitle = "Sweet Vitriol",
            lastKnownMap = mapOf(tracked.seriesId to firstEval.updatedLastKnownKey),
            nowMillis = 3_000L
        )
        assertFalse(thirdEvalNewer.isInitialBaseline)
        assertEquals("S2E8", thirdEvalNewer.updatedLastKnownKey)
        val unseen = thirdEvalNewer.unseenNewEpisode
        assertNotNull(unseen)
        assertEquals("S2 B8", unseen!!.episodeLabel)
        assertEquals("Severance - S2 B8 yayında!", EpisodeTrackingHelper.formatPhoneNotificationBody(unseen))
        assertEquals("Yeni Bölüm: Severance • S2 B8", EpisodeTrackingHelper.formatBannerPrimaryText(unseen))
        assertNull(EpisodeTrackingHelper.formatBannerMoreBadge(1))
        assertEquals("+2 dizi daha", EpisodeTrackingHelper.formatBannerMoreBadge(3))

        val restored = gson.fromJson(gson.toJson(unseen), UnseenNewEpisode::class.java)
        assertEquals(unseen, restored)
    }

    @Test
    fun airedDateFilterRejectsFutureAndBlankDates() {
        assertTrue(EpisodeTrackingHelper.isAiredOnOrBefore("2026-12-25", "2026-12-25"))
        assertTrue(EpisodeTrackingHelper.isAiredOnOrBefore("2026-12-01", "2026-12-25"))
        assertFalse(EpisodeTrackingHelper.isAiredOnOrBefore("2026-12-26", "2026-12-25"))
        assertFalse(EpisodeTrackingHelper.isAiredOnOrBefore("", "2026-12-25"))
        assertFalse(EpisodeTrackingHelper.isAiredOnOrBefore(null, "2026-12-25"))
    }
}
