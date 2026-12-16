package com.example.falcontv.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import com.example.falcontv.data.model.AppLanguage
import java.util.Locale

data class FalconStrings(
    val home: String,
    val all: String,
    val account: String,
    val signInWithEmail: String,
    val signInWithPairingCode: String,
    val pairedDevices: String,
    val myList: String,
    val savedItems: String,
    val favorites: String,
    val downloads: String,
    val playback: String,
    val sourceSelection: String,
    val upNext: String,
    val skipIntrosCredits: String,
    val video: String,
    val audio: String,
    val subtitle: String,
    val source: String,
    val contentEntry: String,
    val siteSources: String,
    val settings: String,
    val theme: String,
    val appLanguage: String,
    val splashAnimation: String,
    val splashAnimationDesc: String,
    val screenOrientation: String,
    val screenOrientationDesc: String,
    val orientationPortrait: String,
    val orientationLandscape: String,
    val orientationAuto: String,
    val appUpdate: String,
    val appUpdateDesc: String,
    val checkForUpdates: String,
    val autoCheckUpdates: String,
    val updateSourceUrl: String,
    val enabledLabel: String,
    val disabledLabel: String,
    val signedOut: String,
    val signOut: String,
    val save: String,
    val cancel: String,
    val close: String,
    val automatic: String,
    val useLastConnection: String,
    val autoPlayNextEpisode: String,
    val highestQuality: String,
    val lowQuality: String,
    val turkish: String,
    val original: String,
    val darkTheme: String,
    val amoledTheme: String,
    val lightTheme: String,
    val systemDefault: String,
    val searchPlaceholder: String,
    val searchInListPlaceholder: String,
    val navMovies: String,
    val navSeries: String,
    val navLiveTv: String,
    val navPlatforms: String
)

private val TurkishStrings = FalconStrings(
    home = "Ana Sayfa",
    all = "Tümü",
    account = "Hesap",
    signInWithEmail = "Mail ile giriş",
    signInWithPairingCode = "Eşleştirme kodu ile giriş",
    pairedDevices = "Eşleştirilmiş Cihazlar",
    myList = "Listem",
    savedItems = "Kaydettiklerim",
    favorites = "Favorilerim",
    downloads = "İndirdiklerim",
    playback = "Oynatma",
    sourceSelection = "Kaynak Seçimi",
    upNext = "Sıradaki",
    skipIntrosCredits = "Girişleri, Özetleri, Jenerikleri atlama",
    video = "Video",
    audio = "Ses",
    subtitle = "Altyazı",
    source = "Kaynak",
    contentEntry = "İçerik Girme İşlemi",
    siteSources = "Site Kaynakları",
    settings = "Ayarlar",
    theme = "Tema",
    appLanguage = "Uygulama Dili",
    splashAnimation = "Açılış Animasyonu",
    splashAnimationDesc = "Uygulama açılışında kısa Falcon TV animasyonunu göster",
    screenOrientation = "Ekran Yönü",
    screenOrientationDesc = "Uygulamayı dikey, yatay veya otomatik yönde kullanın",
    orientationPortrait = "Dikey",
    orientationLandscape = "Yatay",
    orientationAuto = "Otomatik",
    appUpdate = "Uygulama Güncellemesi",
    appUpdateDesc = "Yeni sürüm yayınlandığında cihazlara uygulama içi güncelleme indirir",
    checkForUpdates = "Güncellemeleri Denetle",
    autoCheckUpdates = "Açılışta otomatik kontrol et",
    updateSourceUrl = "Güncelleme Kaynağı (GitHub / JSON)",
    enabledLabel = "Açık",
    disabledLabel = "Kapalı",
    signedOut = "Giriş yapılmadı",
    signOut = "Çıkış Yap",
    save = "Kaydet",
    cancel = "İptal",
    close = "Kapat",
    automatic = "Otomatik",
    useLastConnection = "Son bağlantıyı kullan",
    autoPlayNextEpisode = "Sonraki bölümü otomatik oynatma",
    highestQuality = "En yüksek kalite",
    lowQuality = "Düşük",
    turkish = "Türkçe",
    original = "Orijinal",
    darkTheme = "Koyu (Reeltu)",
    amoledTheme = "AMOLED Siyah",
    lightTheme = "Açık",
    systemDefault = "Sistem Varsayılanı",
    searchPlaceholder = "Film, dizi veya kanal ara...",
    searchInListPlaceholder = "Listem içinde ara...",
    navMovies = "Film",
    navSeries = "Dizi",
    navLiveTv = "Canlı TV",
    navPlatforms = "Platformlar"
)

private val EnglishStrings = FalconStrings(
    home = "Home",
    all = "All",
    account = "Account",
    signInWithEmail = "Sign in with Email",
    signInWithPairingCode = "Sign in with Pairing Code",
    pairedDevices = "Paired Devices",
    myList = "My List",
    savedItems = "Saved",
    favorites = "Favorites",
    downloads = "Downloads",
    playback = "Playback",
    sourceSelection = "Source Selection",
    upNext = "Up Next",
    skipIntrosCredits = "Skip Intros, Recaps & Credits",
    video = "Video",
    audio = "Audio",
    subtitle = "Subtitles",
    source = "Source",
    contentEntry = "Add Content Source",
    siteSources = "Site Providers",
    settings = "Settings",
    theme = "Theme",
    appLanguage = "App Language",
    splashAnimation = "Startup Animation",
    splashAnimationDesc = "Show a brief Falcon TV animation on launch",
    screenOrientation = "Screen Orientation",
    screenOrientationDesc = "Use the app in portrait, landscape, or automatic mode",
    orientationPortrait = "Portrait",
    orientationLandscape = "Landscape",
    orientationAuto = "Automatic",
    appUpdate = "App Updates",
    appUpdateDesc = "Automatically receive and install new versions inside the app",
    checkForUpdates = "Check for Updates",
    autoCheckUpdates = "Check automatically on launch",
    updateSourceUrl = "Update Source (GitHub / JSON)",
    enabledLabel = "On",
    disabledLabel = "Off",
    signedOut = "Not signed in",
    signOut = "Sign Out",
    save = "Save",
    cancel = "Cancel",
    close = "Close",
    automatic = "Automatic",
    useLastConnection = "Use last connection",
    autoPlayNextEpisode = "Auto-play next episode",
    highestQuality = "Highest quality",
    lowQuality = "Low",
    turkish = "Turkish",
    original = "Original",
    darkTheme = "Dark (Reeltu)",
    amoledTheme = "AMOLED Black",
    lightTheme = "Light",
    systemDefault = "System Default",
    searchPlaceholder = "Search movies, series or channels...",
    searchInListPlaceholder = "Search in My List...",
    navMovies = "Movies",
    navSeries = "Series",
    navLiveTv = "Live TV",
    navPlatforms = "Platforms"
)

val LocalFalconStrings = staticCompositionLocalOf { TurkishStrings }

fun resolveFalconStrings(language: AppLanguage): FalconStrings {
    return when (language) {
        AppLanguage.TURKISH -> TurkishStrings
        AppLanguage.ENGLISH -> EnglishStrings
        AppLanguage.SYSTEM -> {
            if (Locale.getDefault().language.equals("tr", ignoreCase = true)) {
                TurkishStrings
            } else {
                EnglishStrings
            }
        }
    }
}

@Composable
fun ProvideFalconStrings(
    language: AppLanguage,
    content: @Composable () -> Unit
) {
    CompositionLocalProvider(LocalFalconStrings provides resolveFalconStrings(language)) {
        content()
    }
}
