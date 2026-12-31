package com.example.falcontv.data.model

import com.example.falcontv.ui.theme.resolveFalconStrings
import com.google.gson.Gson
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppPreferencesTest {

    private val gson = Gson()

    @Test
    fun accountHelperValidatesEmailAndPairingCodes() {
        assertTrue(AccountHelper.isValidEmail("user@falcontv.app"))
        assertFalse(AccountHelper.isValidEmail("invalid-email"))
        assertFalse(AccountHelper.isValidEmail("user@"))

        assertEquals("Sahin Test", AccountHelper.deriveDisplayNameFromEmail("sahin.test@example.com"))

        val generated = AccountHelper.generatePairingCode()
        assertEquals(7, generated.length) // XXX-XXX
        assertTrue(AccountHelper.isValidPairingCode(generated))
        assertEquals("ABC-123", AccountHelper.formatPairingCode("abc123"))
        assertFalse(AccountHelper.isValidPairingCode("AB12"))
    }

    @Test
    fun playbackAndAppSettingsSerializeCleanlyWithGson() {
        val playback = PlaybackSettings(
            sourceSelectionMode = SourceSelectionMode.LAST_CONNECTION,
            lastUsedProviderName = "Dizibox",
            autoPlayNextEpisode = true,
            skipIntrosAndCredits = true,
            videoQuality = VideoQualityPreference.HIGHEST,
            preferredAudioLanguage = AudioLanguagePreference.ORIGINAL,
            preferredSubtitleLanguage = SubtitleLanguagePreference.TURKISH
        )
        val restoredPlayback = gson.fromJson(gson.toJson(playback), PlaybackSettings::class.java)
        assertEquals(playback, restoredPlayback)

        val appSettings = AppSettings(
            themeMode = AppThemeMode.AMOLED,
            language = AppLanguage.ENGLISH,
            showSplashAnimation = false,
            orientationMode = AppOrientationMode.LANDSCAPE
        )
        assertTrue(AppSettings().showSplashAnimation)
        assertEquals(AppOrientationMode.AUTO, AppSettings().orientationMode)
        val restoredApp = gson.fromJson(gson.toJson(appSettings), AppSettings::class.java)
        assertEquals(appSettings, restoredApp)
        assertFalse(restoredApp.showSplashAnimation)
        assertEquals(AppOrientationMode.LANDSCAPE, restoredApp.orientationMode)

        val downloaded = DownloadedItem(
            id = "tmdb://tv/62650",
            title = "Chicago Med",
            episodeTitle = "Derailed",
            episodeCode = "S1 B1",
            detailUrl = "tmdb://tv/62650?title=Chicago+Med",
            episodeUrl = "tmdb://tv/62650?season=1&episode=1",
            category = "Dizi",
            qualityLabel = "1080p",
            status = DownloadStatus.DOWNLOADED
        )
        val restoredDownload = gson.fromJson(gson.toJson(downloaded), DownloadedItem::class.java)
        assertEquals(downloaded, restoredDownload)
    }

    @Test
    fun falconStringsResolveTurkishAndEnglishMenusCorrectly() {
        val tr = resolveFalconStrings(AppLanguage.TURKISH)
        assertEquals("Hesap", tr.account)
        assertEquals("Kaydettiklerim", tr.savedItems)
        assertEquals("Favorilerim", tr.favorites)
        assertEquals("İndirdiklerim", tr.downloads)
        assertEquals("Oynatma", tr.playback)
        assertEquals("İçerik Girme İşlemi", tr.contentEntry)
        assertEquals("Açılış Animasyonu", tr.splashAnimation)
        assertEquals("Ekran Yönü", tr.screenOrientation)
        assertEquals("Dikey", tr.orientationPortrait)
        assertEquals("Yatay", tr.orientationLandscape)
        assertEquals("Otomatik", tr.orientationAuto)

        val en = resolveFalconStrings(AppLanguage.ENGLISH)
        assertEquals("Account", en.account)
        assertEquals("Saved", en.savedItems)
        assertEquals("Favorites", en.favorites)
        assertEquals("Downloads", en.downloads)
        assertEquals("Playback", en.playback)
        assertEquals("Startup Animation", en.splashAnimation)
        assertEquals("Screen Orientation", en.screenOrientation)
        assertEquals("Portrait", en.orientationPortrait)
        assertEquals("Landscape", en.orientationLandscape)
        assertEquals("Automatic", en.orientationAuto)
    }

    @Test
    fun appSettings_allThemesNormalizeAndParseLenientlyWithoutRevertingToDark() {
        for (mode in AppThemeMode.entries) {
            val settings = AppSettings(themeMode = mode)
            assertEquals(mode, settings.normalized().themeMode)
            val json = gson.toJson(settings)
            val parsed = AppSettings.fromJsonLenient(json)
            assertEquals(mode, parsed?.themeMode)
        }
        assertTrue(AppSettings(themeMode = AppThemeMode.CINEMA).isDifferentFromDefaults())
        assertFalse(AppSettings().isDifferentFromDefaults())
    }

    @Test
    fun platformCatalog_trtAndStudiosHaveLocalLogosAndSafeTmdbQueries() {
        val byId = DiscoveryCatalogs.DEFAULT_PLATFORMS.associateBy { it.id }

        val trt = byId.getValue("trt")
        val pixar = byId.getValue("pixar")
        val warner = byId.getValue("warner_bros")
        val universal = byId.getValue("universal")

        // Local drawable logos wired for all 4 platforms
        assertEquals(com.example.falcontv.R.drawable.ic_platform_trt, trt.localLogoRes)
        assertEquals(com.example.falcontv.R.drawable.ic_platform_trt, getPlatformTransparentLogoRes("trt"))
        assertEquals(com.example.falcontv.R.drawable.ic_platform_pixar, pixar.localLogoRes)
        assertEquals(com.example.falcontv.R.drawable.ic_platform_pixar, getPlatformTransparentLogoRes("pixar"))
        assertEquals(com.example.falcontv.R.drawable.ic_platform_warner_bros, warner.localLogoRes)
        assertEquals(com.example.falcontv.R.drawable.ic_platform_warner_bros, getPlatformTransparentLogoRes("warner_bros"))
        assertEquals(com.example.falcontv.R.drawable.ic_platform_universal, universal.localLogoRes)
        assertEquals(com.example.falcontv.R.drawable.ic_platform_universal, getPlatformTransparentLogoRes("universal"))

        // TRT TMDB query plan: verified TR company & network IDs, never bogus foreign IDs, never with_networks on /discover/movie
        val trtPlan = DiscoveryCatalogs.buildPlatformTmdbQueryPlan(trt)
        assertTrue(trtPlan.shouldQueryMovies)
        assertTrue(trtPlan.shouldQueryTv)
        assertEquals("TR", trtPlan.originCountry)
        assertTrue(85580 in trtPlan.movieCompanyIds)
        assertFalse(1757 in trtPlan.movieCompanyIds)
        assertTrue(869 in trtPlan.tvNetworkIds)
        assertTrue(6854 in trtPlan.tvNetworkIds)
        assertFalse(148 in trtPlan.tvNetworkIds)

        val trtMovieUrl = com.example.falcontv.data.tmdb.TmdbClient.buildDiscoverMovieQueryUrl(
            validCompanies = trtPlan.movieCompanyIds,
            withOriginCountry = trtPlan.originCountry
        )
        assertTrue(trtMovieUrl.contains("/discover/movie"))
        assertTrue(trtMovieUrl.contains("with_companies=85580"))
        assertTrue(trtMovieUrl.contains("with_origin_country=TR"))
        assertFalse(trtMovieUrl.contains("with_networks"))

        val trtTvUrl = com.example.falcontv.data.tmdb.TmdbClient.buildDiscoverTvQueryUrl(
            validNetworks = trtPlan.tvNetworkIds,
            withOriginCountry = trtPlan.originCountry
        )
        assertTrue(trtTvUrl.contains("/discover/tv"))
        assertTrue(trtTvUrl.contains("with_networks=869|6854|937|4232"))
        assertTrue(trtTvUrl.contains("with_origin_country=TR"))

        // A network-only platform must NEVER fall back to an unfiltered /discover/movie query
        val networkOnlyPlatform = StreamingPlatform(
            id = "network_only_test",
            name = "Network Only",
            category = "Yerli",
            logoUrl = "",
            brandColorHex = 0xFF000000,
            shortMark = "NET",
            tmdbNetworkId = 869,
            tmdbOriginCountry = "TR"
        )
        val networkOnlyPlan = DiscoveryCatalogs.buildPlatformTmdbQueryPlan(networkOnlyPlatform)
        assertFalse(networkOnlyPlan.shouldQueryMovies)
        assertTrue(networkOnlyPlan.shouldQueryTv)
        assertFalse(
            DiscoveryCatalogs.buildDiscoverFilterPlatformParams(
                platforms = listOf(networkOnlyPlatform),
                isSeries = false
            ).hasAnyPlatformFilter
        )

        // PIXAR, Warner Bros., Universal company filters valid for both movie and TV endpoints
        assertEquals(listOf(3), DiscoveryCatalogs.buildPlatformTmdbQueryPlan(pixar).movieCompanyIds)
        assertEquals(listOf(174, 1957), DiscoveryCatalogs.buildPlatformTmdbQueryPlan(warner).movieCompanyIds)
        assertEquals(listOf(33), DiscoveryCatalogs.buildPlatformTmdbQueryPlan(universal).movieCompanyIds)
    }
}
