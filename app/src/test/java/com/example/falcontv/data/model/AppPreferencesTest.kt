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
}
