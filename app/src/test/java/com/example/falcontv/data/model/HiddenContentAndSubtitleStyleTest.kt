package com.example.falcontv.data.model

import com.google.gson.Gson
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HiddenContentAndSubtitleStyleTest {

    @Test
    fun hiddenContentHelperMatchesByUrlAndByTitleAcrossProviders() {
        val hidden = listOf(
            ContentItem(
                id = "tmdb_1",
                title = "Çember",
                posterUrl = "",
                detailUrl = "tmdb://movie/101?title=%C3%87ember",
                category = "Film",
                year = "2021"
            )
        )

        val sameFromTmdb = ContentItem(
            id = "tmdb_1",
            title = "Çember",
            posterUrl = "",
            detailUrl = "tmdb://movie/101?title=%C3%87ember",
            category = "Film",
            year = "2021"
        )
        val sameFromSite = ContentItem(
            id = "site_99",
            title = "CEMBER",
            posterUrl = "",
            detailUrl = "https://example.com/film/cember-izle",
            category = "Film",
            year = "2021"
        )
        val sameTitleDifferentYear = ContentItem(
            id = "site_100",
            title = "Çember",
            posterUrl = "",
            detailUrl = "https://example.com/film/cember-2002",
            category = "Film",
            year = "2002"
        )
        val unrelated = ContentItem(
            id = "site_101",
            title = "Inception",
            posterUrl = "",
            detailUrl = "https://example.com/film/inception",
            category = "Film",
            year = "2010"
        )

        assertTrue(HiddenContentHelper.isHidden(sameFromTmdb, hidden))
        assertTrue(HiddenContentHelper.isHidden(sameFromSite, hidden))
        assertFalse(HiddenContentHelper.isHidden(sameTitleDifferentYear, hidden))
        assertFalse(HiddenContentHelper.isHidden(unrelated, hidden))

        val filtered = HiddenContentHelper.filterVisibleItems(
            listOf(sameFromTmdb, sameFromSite, sameTitleDifferentYear, unrelated),
            hidden
        )
        assertEquals(listOf(sameTitleDifferentYear, unrelated), filtered)
    }

    @Test
    fun hiddenContentHelperFiltersHeroesAndContinueWatching() {
        val hidden = listOf(
            ContentItem(
                id = "m1",
                title = "Dune: Part Two",
                posterUrl = "",
                detailUrl = "tmdb://movie/693134?title=Dune",
                category = "Film",
                year = "2024"
            )
        )

        val heroes = listOf(
            HeroBannerItem(
                id = "h1",
                tmdbId = 693134,
                title = "Dune: Part Two",
                originalTitle = "Dune: Part Two",
                overview = "",
                backdropUrl = "",
                posterUrl = "",
                rating = 8.4,
                year = "2024",
                durationLabel = "166 dk",
                primaryGenre = "Bilim Kurgu",
                badgeLabel = "TREND #1",
                detailUrl = "tmdb://movie/693134?title=Dune",
                isMovie = true
            ),
            HeroBannerItem(
                id = "h2",
                tmdbId = 550,
                title = "Fight Club",
                originalTitle = "Fight Club",
                overview = "",
                backdropUrl = "",
                posterUrl = "",
                rating = 8.4,
                year = "1999",
                durationLabel = "139 dk",
                primaryGenre = "Dram",
                badgeLabel = "TREND #2",
                detailUrl = "tmdb://movie/550?title=Fight+Club",
                isMovie = true
            )
        )

        val progress = listOf(
            WatchProgress(
                episodeKey = "ep_1",
                contentKey = HiddenContentHelper.canonicalKey("tmdb://movie/693134?title=Dune"),
                title = "Dune: Part Two",
                episodeUrl = "https://stream/dune",
                contentDetailUrl = "tmdb://movie/693134?title=Dune",
                year = "2024"
            ),
            WatchProgress(
                episodeKey = "ep_2",
                contentKey = HiddenContentHelper.canonicalKey("tmdb://movie/550?title=Fight+Club"),
                title = "Fight Club",
                episodeUrl = "https://stream/fc",
                contentDetailUrl = "tmdb://movie/550?title=Fight+Club",
                year = "1999"
            )
        )

        assertEquals(listOf("Fight Club"), HiddenContentHelper.filterVisibleHeroes(heroes, hidden).map { it.title })
        assertEquals(listOf("Fight Club"), HiddenContentHelper.filterVisibleContinueWatching(progress, hidden).map { it.title })
    }

    @Test
    fun legacyPlaybackSettingsJsonNormalizesSubtitleDefaultsSafely() {
        val legacyJson = """
            {
              "sourceSelectionMode": "AUTOMATIC",
              "autoPlayNextEpisode": true,
              "skipIntrosAndCredits": false,
              "videoQuality": "HIGHEST",
              "preferredAudioLanguage": "TURKISH",
              "preferredSubtitleLanguage": "TURKISH"
            }
        """.trimIndent()

        val parsed = Gson().fromJson(legacyJson, PlaybackSettings::class.java).normalized()
        assertEquals(SubtitleStyleDefaults.DEFAULT_TEXT_SIZE_SCALE, parsed.subtitleTextSizeScale, 0.001f)
        assertEquals(SubtitleFontFamily.SANS_SERIF, parsed.subtitleFontFamily)
        assertFalse(parsed.subtitleBold)
        assertEquals(SubtitleStyleDefaults.DEFAULT_TEXT_COLOR_HEX, parsed.subtitleTextColorHex)
        assertEquals(SubtitleBackgroundStyle.SEMI_TRANSPARENT, parsed.subtitleBackgroundStyle)
        assertEquals(SubtitleEdgeStyle.DROP_SHADOW, parsed.subtitleEdgeStyle)
    }

    @Test
    fun playbackSettingsClampsScaleAndResetsSubtitleStyleOnly() {
        val custom = PlaybackSettings(
            videoQuality = VideoQualityPreference.HIGHEST,
            subtitleTextSizeScale = 5.0f,
            subtitleFontFamily = SubtitleFontFamily.MONOSPACE,
            subtitleBold = true,
            subtitleTextColorHex = 0xFFFFEB3BL,
            subtitleBackgroundStyle = SubtitleBackgroundStyle.SOLID_BLACK,
            subtitleEdgeStyle = SubtitleEdgeStyle.OUTLINE
        ).normalized()

        assertEquals(SubtitleStyleDefaults.MAX_TEXT_SIZE_SCALE, custom.subtitleTextSizeScale, 0.001f)
        assertEquals(SubtitleFontFamily.MONOSPACE, custom.subtitleFontFamily)
        assertTrue(custom.subtitleBold)

        val reset = custom.resetSubtitleStyle()
        assertEquals(VideoQualityPreference.HIGHEST, reset.videoQuality)
        assertEquals(SubtitleStyleDefaults.DEFAULT_TEXT_SIZE_SCALE, reset.subtitleTextSizeScale, 0.001f)
        assertEquals(SubtitleFontFamily.SANS_SERIF, reset.subtitleFontFamily)
        assertFalse(reset.subtitleBold)
        assertEquals(SubtitleStyleDefaults.DEFAULT_TEXT_COLOR_HEX, reset.subtitleTextColorHex)
        assertEquals(SubtitleBackgroundStyle.SEMI_TRANSPARENT, reset.subtitleBackgroundStyle)
        assertEquals(SubtitleEdgeStyle.DROP_SHADOW, reset.subtitleEdgeStyle)
    }
}
