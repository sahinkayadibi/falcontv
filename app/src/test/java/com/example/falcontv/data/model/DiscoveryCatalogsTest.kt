package com.example.falcontv.data.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DiscoveryCatalogsTest {

    @Test
    fun `applyPlatformOrder respects saved order ignores unknown and appends new`() {
        val defaults = DiscoveryCatalogs.DEFAULT_PLATFORMS
        val saved = listOf("tabii", "netflix", "unknown_platform", "tabii", "mubi")

        val ordered = DiscoveryCatalogs.applyPlatformOrder(defaults, saved)

        assertEquals(defaults.size, ordered.size)
        assertEquals("tabii", ordered[0].id)
        assertEquals("netflix", ordered[1].id)
        assertEquals("mubi", ordered[2].id)
        assertEquals(defaults.map { it.id }.toSet(), ordered.map { it.id }.toSet())
    }

    @Test
    fun `applyPlatformOrder returns original list when saved order is empty`() {
        val defaults = DiscoveryCatalogs.DEFAULT_PLATFORMS
        val ordered = DiscoveryCatalogs.applyPlatformOrder(defaults, emptyList())
        assertEquals(defaults.map { it.id }, ordered.map { it.id })
    }

    @Test
    fun `movePlatform moves forward and backward safely`() {
        val defaults = DiscoveryCatalogs.DEFAULT_PLATFORMS
        val firstId = defaults[0].id
        val fourthId = defaults[3].id

        val movedForward = DiscoveryCatalogs.movePlatform(defaults, 0, 3)
        assertEquals(firstId, movedForward[3].id)
        assertEquals(fourthId, movedForward[2].id)

        val movedBackward = DiscoveryCatalogs.movePlatform(movedForward, 3, 0)
        assertEquals(defaults.map { it.id }, movedBackward.map { it.id })
    }

    @Test
    fun `movePlatform ignores out of bounds indices`() {
        val defaults = DiscoveryCatalogs.DEFAULT_PLATFORMS
        assertEquals(defaults, DiscoveryCatalogs.movePlatform(defaults, -1, 2))
        assertEquals(defaults, DiscoveryCatalogs.movePlatform(defaults, 0, 999))
        assertEquals(defaults, DiscoveryCatalogs.movePlatform(defaults, 2, 2))
    }

    @Test
    fun `default live tv channels have valid categories logos and streams`() {
        val channels = DiscoveryCatalogs.DEFAULT_LIVE_TV_CHANNELS
        assertTrue(channels.size >= 20)
        assertEquals(channels.size, channels.map { it.id }.distinct().size)

        val validCategories = DiscoveryCatalogs.LIVE_TV_CATEGORIES.toSet()
        channels.forEach { ch ->
            assertTrue("Channel ${ch.name} category ${ch.category} not in LIVE_TV_CATEGORIES", ch.category in validCategories)
            assertTrue("Channel ${ch.name} logo blank", ch.logoUrl.isNotBlank())
            assertTrue("Channel ${ch.name} stream invalid", ch.streamUrl.startsWith("https://"))
            val contentItem = ch.toContentItem()
            assertEquals(ch.name, contentItem.title)
            assertEquals(ch.streamUrl, contentItem.detailUrl)
            assertEquals(ch.logoUrl, contentItem.posterUrl)
        }
    }

    @Test
    fun `default genres and platforms have unique ids and valid categories`() {
        assertEquals(0, DiscoveryCatalogs.DEFAULT_MOVIE_GENRES.first().id)
        assertEquals("Tümü", DiscoveryCatalogs.DEFAULT_MOVIE_GENRES.first().name)
        assertEquals(
            DiscoveryCatalogs.DEFAULT_MOVIE_GENRES.size,
            DiscoveryCatalogs.DEFAULT_MOVIE_GENRES.map { it.id }.distinct().size
        )

        assertEquals(0, DiscoveryCatalogs.DEFAULT_SERIES_GENRES.first().id)
        assertEquals("Tümü", DiscoveryCatalogs.DEFAULT_SERIES_GENRES.first().name)
        assertEquals(
            DiscoveryCatalogs.DEFAULT_SERIES_GENRES.size,
            DiscoveryCatalogs.DEFAULT_SERIES_GENRES.map { it.id }.distinct().size
        )

        val validPlatformCats = DiscoveryCatalogs.PLATFORM_CATEGORIES.toSet()
        val platforms = DiscoveryCatalogs.DEFAULT_PLATFORMS
        assertEquals(platforms.size, platforms.map { it.id }.distinct().size)
        platforms.forEach { p ->
            assertTrue("Platform ${p.name} category ${p.category} invalid", p.category in validPlatformCats)
            assertTrue("Platform ${p.name} shortMark blank", p.shortMark.isNotBlank())
        }

        val tabii = platforms.first { it.id == "tabii" }
        assertTrue("tabii must have fallback search queries", tabii.fallbackSearchQueries.size >= 10)
        val tod = platforms.first { it.id == "tod" }
        assertEquals(null, tod.tmdbWatchProviderId)
        assertTrue("TOD/beIN uses local TOD vector logo", tod.logoUrl.isBlank())
        assertTrue("TOD/beIN must have fallback search queries", tod.fallbackSearchQueries.isNotEmpty())
        val hboBlu = platforms.first { it.id == "blutv" }
        assertTrue("BluTV transitioned to HBO Max", hboBlu.name.contains("HBO Max"))
        assertEquals("HBO MAX", hboBlu.shortMark)
        assertTrue("HBO Max (BluTV) uses local HBO Max vector logo", hboBlu.logoUrl.isBlank())
    }

    @Test
    fun `resolveGenreName and HeroBannerItem toContentItem map cleanly`() {
        assertEquals("Bilim Kurgu", DiscoveryCatalogs.resolveGenreName(listOf(878, 28), isMovie = true))
        assertEquals("Aksiyon & Macera", DiscoveryCatalogs.resolveGenreName(listOf(10759), isMovie = false))
        assertEquals("Film", DiscoveryCatalogs.resolveGenreName(emptyList(), isMovie = true))
        assertEquals("Dizi", DiscoveryCatalogs.resolveGenreName(null, isMovie = false))

        val hero = HeroBannerItem(
            id = "hero_m_1",
            tmdbId = 1,
            title = "Avengers: Doomsday",
            overview = "Çoklu evren macerası",
            backdropUrl = "https://image.tmdb.org/t/p/w1280/bg.jpg",
            posterUrl = "https://image.tmdb.org/t/p/w500/p.jpg",
            rating = 7.7,
            year = "2026",
            durationLabel = "150 dk",
            primaryGenre = "Bilim Kurgu",
            badgeLabel = "TREND #1 • FİLM",
            detailUrl = "tmdb://movie/1?title=Avengers"
        )
        val item = hero.toContentItem()
        assertEquals("Avengers: Doomsday", item.title)
        assertEquals("Bilim Kurgu", item.category)
        assertEquals("2026", item.year)
        assertEquals("tmdb://movie/1?title=Avengers", item.detailUrl)
    }
}
