package com.example.falcontv.data.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LiveTvOrderingAndFavoritesTest {

    @Test
    fun applyLiveTvCategoryOrder_pinsAllFirstAndAppliesCustomOrder() {
        val original = listOf("Tümü", "Ulusal", "Haber", "Film", "Spor", "Belgesel")
        val saved = listOf("Spor", "Ulusal", "Haber", "Belgesel", "Film")

        val ordered = DiscoveryCatalogs.applyLiveTvCategoryOrder(original, saved)

        assertEquals(listOf("Tümü", "Spor", "Ulusal", "Haber", "Belgesel", "Film"), ordered)
    }

    @Test
    fun moveLiveTvCategory_movesFoldersAndNeverMovesTumu() {
        val cats = listOf("Tümü", "Ulusal", "Film", "Haber", "Spor")

        val sporFirst = DiscoveryCatalogs.moveLiveTvCategory(cats, "Spor", "Ulusal")
        assertEquals(listOf("Tümü", "Spor", "Ulusal", "Film", "Haber"), sporFirst)

        val filmLast = DiscoveryCatalogs.moveLiveTvCategory(sporFirst, "Film", "Haber")
        assertEquals(listOf("Tümü", "Spor", "Ulusal", "Haber", "Film"), filmLast)

        // "Tümü" must remain pinned at index 0
        val unchanged = DiscoveryCatalogs.moveLiveTvCategory(filmLast, "Spor", "Tümü")
        assertEquals(filmLast, unchanged)
    }

    @Test
    fun applyAndMoveLiveTvChannels_reordersWithinCategoryAndGlobally() {
        val c1 = LiveTvChannel("ch1", "TRT 1", "Ulusal", "", "http://a/1.m3u8")
        val c2 = LiveTvChannel("ch2", "beIN 1", "Spor", "", "http://a/2.ts")
        val c3 = LiveTvChannel("ch3", "beIN 2", "Spor", "", "http://a/3.ts")
        val c4 = LiveTvChannel("ch4", "ATV", "Ulusal", "", "http://a/4.m3u8")
        val channels = listOf(c1, c2, c3, c4)

        val moved = DiscoveryCatalogs.moveLiveTvChannel(channels, "ch3", "ch2")
        assertEquals(listOf("ch1", "ch3", "ch2", "ch4"), moved.map { it.id })

        val appliedPerCategory = DiscoveryCatalogs.applyLiveTvChannelOrder(
            channels = channels,
            categoryOrderMap = mapOf("spor" to listOf("ch3", "ch2"))
        )
        assertEquals(listOf("ch1", "ch3", "ch2", "ch4"), appliedPerCategory.map { it.id })

        val appliedGlobal = DiscoveryCatalogs.applyLiveTvChannelOrder(
            channels = channels,
            categoryOrderMap = mapOf(DiscoveryCatalogs.LIVE_TV_ALL_ORDER_KEY to listOf("ch4", "ch2"))
        )
        assertEquals(listOf("ch4", "ch2", "ch1", "ch3"), appliedGlobal.map { it.id })
    }

    @Test
    fun isDirectLiveOrStreamContentItem_detectsLiveTvAndXtreamFavoritesOnly() {
        val xtreamFav = ContentItem(
            id = "m3u_list1_ch_12",
            title = "TR: BEIN SPORTS 1",
            posterUrl = "",
            detailUrl = "http://iptv.example.com:8080/user123/pass456/998877",
            category = "TURKEY - تركيا",
            providerName = "Benim Listem"
        )
        val xtreamWithoutPrefix = ContentItem(
            id = "custom_fav_1",
            title = "TR: BEIN SPORTS 2",
            posterUrl = "",
            detailUrl = "http://iptv.example.com:8080/live/user123/pass456/998878.ts",
            category = "TURKEY - تركيا",
            providerName = "IPTV"
        )
        val hlsLiveFav = ContentItem(
            id = "live_trt1",
            title = "TRT 1",
            posterUrl = "",
            detailUrl = "https://tv-trt1.medya.trt.com.tr/master.m3u8",
            category = "Ulusal",
            providerName = "Canlı TV"
        )
        val tmdbMovie = ContentItem(
            id = "tmdb_m_27205",
            title = "Inception",
            posterUrl = "",
            detailUrl = "tmdb://movie/27205?title=Inception",
            category = "Film",
            providerName = "TMDb"
        )
        val scrapedMovie = ContentItem(
            id = "hdf_123",
            title = "Recep İvedik",
            posterUrl = "",
            detailUrl = "https://hdfilmcehennemi.nl/recep-ivedik-izle/",
            category = "Film",
            providerName = "HDFilmCehennemi"
        )

        assertTrue(DiscoveryCatalogs.isDirectLiveOrStreamContentItem(xtreamFav))
        assertTrue(DiscoveryCatalogs.isDirectLiveOrStreamContentItem(xtreamWithoutPrefix))
        assertTrue(DiscoveryCatalogs.isDirectLiveOrStreamContentItem(hlsLiveFav))
        assertFalse(DiscoveryCatalogs.isDirectLiveOrStreamContentItem(tmdbMovie))
        assertFalse(DiscoveryCatalogs.isDirectLiveOrStreamContentItem(scrapedMovie))
    }

    @Test
    fun applyLiveTvChannelOrder_pinsFavoritesToTopGloballyAndInOwnFolder() {
        val c1 = LiveTvChannel("ch1", "TRT 1", "Ulusal", "", "http://a/1.m3u8")
        val c2 = LiveTvChannel("ch2", "beIN 1", "Spor", "", "http://a/2.ts")
        val c3 = LiveTvChannel("ch3", "beIN 2", "Spor", "", "http://a/3.ts")
        val c4 = LiveTvChannel("ch4", "ATV", "Ulusal", "", "http://a/4.m3u8")
        val c5 = LiveTvChannel("ch5", "S Sport", "Spor", "", "http://a/5.ts")
        val channels = listOf(c1, c2, c3, c4, c5)

        // User favorited c5 most recently, then c4 earlier
        val favKeys = listOf(
            DiscoveryCatalogs.liveTvFavoriteKey(c5.streamUrl),
            DiscoveryCatalogs.liveTvFavoriteKey(c4.streamUrl)
        )
        val ordered = DiscoveryCatalogs.applyLiveTvChannelOrder(
            channels = channels,
            categoryOrderMap = emptyMap(),
            favoriteOrderedKeys = favKeys
        )

        // In "Tümü", favorites are pinned right at the top (most recently favorited first)
        assertEquals(listOf("ch5", "ch4", "ch1", "ch2", "ch3"), ordered.map { it.id })

        // Inside "Spor" folder, c5 is at index 0
        val sporChannels = ordered.filter { it.category == "Spor" }
        assertEquals(listOf("ch5", "ch2", "ch3"), sporChannels.map { it.id })

        // Inside "Ulusal" folder, c4 is at index 0
        val ulusalChannels = ordered.filter { it.category == "Ulusal" }
        assertEquals(listOf("ch4", "ch1"), ulusalChannels.map { it.id })

        // If user dragged favorites [ch4, ch5] into custom order, and then newly favorited ch3:
        // ch3 goes straight to #1 while [ch4, ch5] keep their dragged order right below it
        val favKeysAfterNewFav = listOf(
            DiscoveryCatalogs.liveTvFavoriteKey(c3.streamUrl),
            DiscoveryCatalogs.liveTvFavoriteKey(c5.streamUrl),
            DiscoveryCatalogs.liveTvFavoriteKey(c4.streamUrl)
        )
        val orderedWithCustomFavDrag = DiscoveryCatalogs.applyLiveTvChannelOrder(
            channels = channels,
            categoryOrderMap = mapOf(DiscoveryCatalogs.LIVE_TV_FAVORITES_ORDER_KEY to listOf("ch4", "ch5")),
            favoriteOrderedKeys = favKeysAfterNewFav
        )
        assertEquals(listOf("ch3", "ch4", "ch5", "ch1", "ch2"), orderedWithCustomFavDrag.map { it.id })
    }
}
