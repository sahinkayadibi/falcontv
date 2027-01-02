package com.example.falcontv.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Cast
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.ChildCare
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ClosedCaption
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.HighQuality
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Mail
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.SentimentVerySatisfied
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.VpnKey
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.falcontv.BuildConfig
import com.example.falcontv.R
import com.example.falcontv.data.model.AccountAuthMethod
import com.example.falcontv.data.model.AccountSheetTab
import com.example.falcontv.data.model.AccountTier
import com.example.falcontv.data.model.AppLanguage
import com.example.falcontv.data.model.AppOrientationMode
import com.example.falcontv.data.model.AppSettings
import com.example.falcontv.data.model.AppThemeMode
import com.example.falcontv.data.model.AudioLanguagePreference
import com.example.falcontv.data.model.HomeCategoryType
import com.example.falcontv.data.model.MyListSection
import com.example.falcontv.data.model.PairedDevice
import com.example.falcontv.data.model.PlaybackSettings
import com.example.falcontv.data.model.PresetAvatarOption
import com.example.falcontv.data.model.ProfileAvatarCatalog
import com.example.falcontv.data.model.SiteProvider
import com.example.falcontv.data.model.SourceSelectionMode
import com.example.falcontv.data.model.SubtitleLanguagePreference
import com.example.falcontv.data.model.SubtitleStyleDefaults
import com.example.falcontv.data.model.UserAccount
import com.example.falcontv.data.model.UserProfile
import com.example.falcontv.data.model.UserProfilesState
import com.example.falcontv.data.model.VideoQualityPreference
import com.example.falcontv.data.model.VoiceAssistantSettings
import com.example.falcontv.data.repository.AiSettingsRepository
import com.example.falcontv.data.scraper.ProviderContentMatcher
import com.example.falcontv.data.update.AppUpdateState
import com.example.falcontv.data.voice.VoiceTarget
import com.example.falcontv.data.voice.isSpeechRecognizerAvailable
import com.example.falcontv.ui.theme.LocalFalconStrings
import com.example.falcontv.ui.theme.GlassCard
import com.example.falcontv.ui.theme.GlassSwitch
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File
import kotlin.math.roundToInt

private data class SettingsRowModel(
    val id: String,
    val icon: ImageVector,
    val title: String,
    val subtitle: String? = null,
    val badgeText: String? = null,
    val isDestructive: Boolean = false,
    val isBooleanToggle: Boolean = false,
    val booleanValue: Boolean = false,
    val onBooleanToggle: ((Boolean) -> Unit)? = null,
    val isInlineChoice: Boolean = false,
    val inlineChoices: List<String> = emptyList(),
    val inlineSelectedIndex: Int = 0,
    val onInlineChoiceSelected: ((Int) -> Unit)? = null,
    val onClick: () -> Unit
)

private data class SettingsCategoryModel(
    val id: String,
    val icon: ImageVector,
    val title: String,
    val badgeText: String? = null,
    val rows: List<SettingsRowModel>,
    val pairedDevicesPreview: List<PairedDevice> = emptyList(),
    val onPairedDeviceClick: (() -> Unit)? = null
)

@Composable
fun SettingsTabContent(
    userAccount: UserAccount,
    profilesState: UserProfilesState = UserProfilesState(),
    pairedDevices: List<PairedDevice>,
    playbackSettings: PlaybackSettings,
    appSettings: AppSettings,
    savedOmdbApiKey: String = "",
    appUpdateState: AppUpdateState,
    activeProvider: SiteProvider?,
    userM3uPlaylistsCount: Int,
    epgSourcesCount: Int = 0,
    liveTvFoldersCount: Int = 0,
    hiddenLiveTvItemsCount: Int = 0,
    isRefreshingLiveTv: Boolean = false,
    savedCount: Int,
    favoritesCount: Int,
    downloadsCount: Int,
    hiddenCount: Int,
    searchQuery: String,
    lastConfigUpdateMillis: Long = 0L,
    onOpenProfileDialog: () -> Unit = {},
    onQuickSwitchKidsMode: () -> Unit = {},
    onOpenAccountDialog: (AccountSheetTab) -> Unit,
    onSignOutAccount: () -> Unit,
    onOpenPlaybackSettings: (String) -> Unit,
    onOpenProviderManager: () -> Unit,
    onOpenSourceDialog: () -> Unit,
    onOpenM3uManager: () -> Unit,
    onOpenEpgManager: () -> Unit = {},
    onOpenLiveTvFolders: () -> Unit = {},
    onRestoreHiddenLiveTv: () -> Unit = {},
    onRefreshLiveTv: () -> Unit = {},
    onSyncRemoteConfig: () -> Unit,
    onCopySourcesJson: () -> Unit = {},
    onOpenMyListSection: (MyListSection) -> Unit,
    onOpenAppSettings: (String) -> Unit,
    onToggleSplashAnimation: (Boolean) -> Unit,
    onToggleIntroSound: (Boolean) -> Unit,
    onToggleAutoPlayNext: (Boolean) -> Unit,
    onToggleSkipIntrosCredits: (Boolean) -> Unit,
    onSetVideoQuality: (VideoQualityPreference) -> Unit,
    onSetAudioLanguage: (AudioLanguagePreference) -> Unit,
    onSetSourceSelectionMode: (SourceSelectionMode) -> Unit,
    onSetAppLanguage: (AppLanguage) -> Unit,
    onSetAppThemeMode: (AppThemeMode) -> Unit,
    onSetAppOrientationMode: (AppOrientationMode) -> Unit,
    onSetLiveTvViewMode: (com.example.falcontv.data.model.LiveTvViewMode) -> Unit,
    onToggleHomeCategoryVisibility: (String, Boolean) -> Unit,
    voiceAssistantSettings: VoiceAssistantSettings = VoiceAssistantSettings(),
    onToggleVoiceAssistantEnabled: (Boolean) -> Unit = {},
    onToggleVoiceGeminiFallback: (Boolean) -> Unit = {},
    onToggleVoiceLanBridge: (Boolean) -> Unit = {},
    onSetVoiceDefaultTarget: (VoiceTarget) -> Unit = {},
    isAnyModalOpen: Boolean = false,
    contentEntryFocusRequester: FocusRequester = remember { FocusRequester() },
    onItemFocused: (FocusRequester) -> Unit = {},
    onRegisterRestoreFocus: (((() -> Boolean) -> Unit))? = null,
    onRegisterRestoreFocusTop: (((() -> Boolean) -> Unit))? = null,
    onMoveUpToTopBar: (() -> Boolean)? = null,
    onMoveLeftToSideRail: (() -> Boolean)? = null
) {
    val strings = LocalFalconStrings.current
    val context = LocalContext.current
    val isTv = remember(context) { isTelevisionDevice(context) }
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    var lastFocusedRowRequester by remember { mutableStateOf<FocusRequester?>(null) }
    var expandedCategoryId by remember { mutableStateOf<String?>(null) }
    val categoryHeaderRequesters = remember { mutableMapOf<String, FocusRequester>() }

    val savedGeminiApiKey = remember(context, isAnyModalOpen) {
        runCatching { AiSettingsRepository(context).getApiKey().orEmpty() }.getOrDefault("")
    }
    val speechRecognizerAvailable = remember(context) {
        isSpeechRecognizerAvailable(context)
    }

    val categories = remember(
        strings,
        userAccount,
        pairedDevices,
        playbackSettings,
        appSettings,
        voiceAssistantSettings,
        speechRecognizerAvailable,
        isTv,
        appUpdateState,
        activeProvider,
        userM3uPlaylistsCount,
        epgSourcesCount,
        liveTvFoldersCount,
        hiddenLiveTvItemsCount,
        isRefreshingLiveTv,
        savedCount,
        favoritesCount,
        downloadsCount,
        hiddenCount,
        savedGeminiApiKey,
        savedOmdbApiKey
    ) {
        val isEmailSignedIn = userAccount.isSignedIn &&
            userAccount.authMethod == AccountAuthMethod.EMAIL &&
            userAccount.email.isNotBlank()
        val accountRows = buildList {
            add(
                SettingsRowModel(
                    id = "account_email",
                    icon = Icons.Default.Mail,
                    title = if (isEmailSignedIn) "E-posta Oturumu" else strings.signInWithEmail,
                    subtitle = if (isEmailSignedIn) {
                        userAccount.email
                    } else {
                        "Hesabınızı cihazlar arasında eşitleyin"
                    },
                    badgeText = if (isEmailSignedIn) "Düzenle / Değiştir" else null,
                    onClick = { onOpenAccountDialog(AccountSheetTab.EMAIL) }
                )
            )
            add(
                SettingsRowModel(
                    id = "account_pairing",
                    icon = Icons.Default.QrCode2,
                    title = strings.signInWithPairingCode,
                    subtitle = "TV veya mobil cihazınızı hızlıca bağlayın",
                    badgeText = if (userAccount.authMethod == AccountAuthMethod.PAIRING_CODE && userAccount.isSignedIn) {
                        userAccount.pairingCode.ifBlank { "Bağlı" }
                    } else {
                        null
                    },
                    onClick = { onOpenAccountDialog(AccountSheetTab.PAIRING_CODE) }
                )
            )
            add(
                SettingsRowModel(
                    id = "account_devices",
                    icon = Icons.Default.Devices,
                    title = strings.pairedDevices,
                    subtitle = "Senkronize edilmiş telefon ve TV cihazları",
                    badgeText = "${pairedDevices.size}",
                    onClick = { onOpenAccountDialog(AccountSheetTab.PAIRED_DEVICES) }
                )
            )
            if (userAccount.isSignedIn) {
                add(
                    SettingsRowModel(
                        id = "account_signout",
                        icon = Icons.AutoMirrored.Filled.Logout,
                        title = strings.signOut,
                        subtitle = userAccount.displayName.ifBlank { null },
                        isDestructive = true,
                        onClick = onSignOutAccount
                    )
                )
            }
        }

        val playbackRows = listOf(
            SettingsRowModel(
                id = "playback_source",
                icon = Icons.Default.Link,
                title = strings.sourceSelection,
                subtitle = "Video akışı açılış kaynağını seçin",
                badgeText = if (playbackSettings.sourceSelectionMode == SourceSelectionMode.AUTOMATIC) {
                    strings.automatic
                } else {
                    "Son bağlantı"
                },
                isInlineChoice = true,
                inlineChoices = listOf(strings.automatic, "Son bağlantı"),
                inlineSelectedIndex = if (playbackSettings.sourceSelectionMode == SourceSelectionMode.AUTOMATIC) 0 else 1,
                onInlineChoiceSelected = { index ->
                    val mode = if (index == 0) SourceSelectionMode.AUTOMATIC else SourceSelectionMode.LAST_CONNECTION
                    onSetSourceSelectionMode(mode)
                },
                onClick = {}
            ),
            SettingsRowModel(
                id = "playback_next",
                icon = Icons.Default.SkipNext,
                title = strings.upNext,
                subtitle = "Bölüm bitince sıradaki bölüme geç",
                isBooleanToggle = true,
                booleanValue = playbackSettings.autoPlayNextEpisode,
                onBooleanToggle = onToggleAutoPlayNext,
                onClick = { onToggleAutoPlayNext(!playbackSettings.autoPlayNextEpisode) }
            ),
            SettingsRowModel(
                id = "playback_skip",
                icon = Icons.Default.FastForward,
                title = strings.skipIntrosCredits,
                subtitle = "Giriş, özet ve jenerikleri atla",
                isBooleanToggle = true,
                booleanValue = playbackSettings.skipIntrosAndCredits,
                onBooleanToggle = onToggleSkipIntrosCredits,
                onClick = { onToggleSkipIntrosCredits(!playbackSettings.skipIntrosAndCredits) }
            ),
            SettingsRowModel(
                id = "playback_video",
                icon = Icons.Default.HighQuality,
                title = "Video Kalitesi",
                subtitle = "Varsayılan video çözünürlüğü tercihi",
                badgeText = when (playbackSettings.videoQuality) {
                    VideoQualityPreference.AUTO -> strings.automatic
                    VideoQualityPreference.HIGHEST -> "En Yüksek"
                    VideoQualityPreference.LOW -> "Düşük"
                },
                isInlineChoice = true,
                inlineChoices = listOf(strings.automatic, "En Yüksek", "Düşük"),
                inlineSelectedIndex = when (playbackSettings.videoQuality) {
                    VideoQualityPreference.AUTO -> 0
                    VideoQualityPreference.HIGHEST -> 1
                    VideoQualityPreference.LOW -> 2
                },
                onInlineChoiceSelected = { index ->
                    val quality = when (index) {
                        1 -> VideoQualityPreference.HIGHEST
                        2 -> VideoQualityPreference.LOW
                        else -> VideoQualityPreference.AUTO
                    }
                    onSetVideoQuality(quality)
                },
                onClick = {}
            ),
            SettingsRowModel(
                id = "playback_audio",
                icon = Icons.Default.Audiotrack,
                title = strings.audio,
                subtitle = "Tercih edilen ses parçası dili",
                badgeText = if (playbackSettings.preferredAudioLanguage == AudioLanguagePreference.TURKISH) {
                    strings.turkish
                } else {
                    strings.original
                },
                isInlineChoice = true,
                inlineChoices = listOf(strings.turkish, strings.original),
                inlineSelectedIndex = if (playbackSettings.preferredAudioLanguage == AudioLanguagePreference.TURKISH) 0 else 1,
                onInlineChoiceSelected = { index ->
                    val lang = if (index == 0) AudioLanguagePreference.TURKISH else AudioLanguagePreference.ORIGINAL
                    onSetAudioLanguage(lang)
                },
                onClick = {}
            ),
            SettingsRowModel(
                id = "playback_subtitle",
                icon = Icons.Default.Subtitles,
                title = strings.subtitle,
                subtitle = "Altyazı tercihleri, boyutu, rengi ve arka planı",
                badgeText = if (playbackSettings.preferredSubtitleLanguage == SubtitleLanguagePreference.TURKISH) {
                    strings.turkish
                } else {
                    strings.original
                },
                onClick = { onOpenPlaybackSettings("subtitle") }
            )
        )

        val sourceRows = listOf(
            SettingsRowModel(
                id = "source_providers",
                icon = Icons.Default.Extension,
                title = strings.siteSources,
                subtitle = "Site sağlayıcılarını yönetin, aktif edin veya domain güncelleyin",
                badgeText = activeProvider?.name ?: "Tümü",
                onClick = onOpenProviderManager
            ),
            SettingsRowModel(
                id = "source_entry",
                icon = Icons.AutoMirrored.Filled.PlaylistAdd,
                title = strings.contentEntry,
                subtitle = "Harici depo, kaynak veya doğrudan içerik adresi ekleyin",
                onClick = onOpenSourceDialog
            ),
            SettingsRowModel(
                id = "source_update",
                icon = Icons.Default.Refresh,
                title = "Kaynakları Şimdi Güncelle",
                subtitle = if (lastConfigUpdateMillis > 0) {
                    val sdf = java.text.SimpleDateFormat("dd.MM.yyyy HH:mm", java.util.Locale.getDefault())
                    "Son güncelleme: ${sdf.format(java.util.Date(lastConfigUpdateMillis))}"
                } else {
                    "Uzak yapılandırmadan güncel kaynakları kontrol et"
                },
                onClick = onSyncRemoteConfig
            ),
            SettingsRowModel(
                id = "source_copy_json",
                icon = Icons.Default.ContentCopy,
                title = "Mevcut Kaynakları JSON Kopyala",
                subtitle = "Tüm M3U ve site kaynaklarını GitHub JSON şemasında panoya kopyalayın",
                onClick = onCopySourcesJson
            )
        )

        val myListRows = buildList {
            add(
                SettingsRowModel(
                    id = "mylist_saved",
                    icon = Icons.Default.BookmarkBorder,
                    title = strings.savedItems,
                    subtitle = "Daha sonra izlemek için kaydettiğiniz içerikler",
                    badgeText = "$savedCount",
                    onClick = { onOpenMyListSection(MyListSection.SAVED) }
                )
            )
            add(
                SettingsRowModel(
                    id = "mylist_favorites",
                    icon = Icons.Default.FavoriteBorder,
                    title = strings.favorites,
                    subtitle = "Beğendiğiniz film, dizi ve canlı TV kanalları",
                    badgeText = "$favoritesCount",
                    onClick = { onOpenMyListSection(MyListSection.FAVORITES) }
                )
            )
            add(
                SettingsRowModel(
                    id = "mylist_downloads",
                    icon = Icons.Default.FileDownload,
                    title = strings.downloads,
                    subtitle = "Cihaza kaydedilmiş çevrimdışı içerikler",
                    badgeText = "$downloadsCount",
                    onClick = { onOpenMyListSection(MyListSection.DOWNLOADS) }
                )
            )
            add(
                SettingsRowModel(
                    id = "mylist_hidden",
                    icon = Icons.Default.VisibilityOff,
                    title = strings.hiddenItems,
                    subtitle = "Gizlediğiniz içerikleri görüntüleyin veya tekrar görünür yapın",
                    badgeText = "$hiddenCount",
                    onClick = { onOpenMyListSection(MyListSection.HIDDEN) }
                )
            )
            
            HomeCategoryType.ORDERED_LIST.forEach { cat ->
                val isVisible = !appSettings.hiddenHomeCategoryIds.contains(cat.id)
                add(
                    SettingsRowModel(
                        id = "home_cat_${cat.id}",
                        icon = Icons.Default.Visibility,
                        title = cat.title,
                        subtitle = "Ana Sayfada Göster",
                        isBooleanToggle = true,
                        booleanValue = isVisible,
                        onBooleanToggle = { onToggleHomeCategoryVisibility(cat.id, it) },
                        onClick = { onToggleHomeCategoryVisibility(cat.id, !isVisible) }
                    )
                )
            }
        }

        val systemRows = listOf(
            SettingsRowModel(
                id = "app_theme",
                icon = Icons.Default.Palette,
                title = strings.theme,
                subtitle = "Uygulama görünüm temasını seçin",
                badgeText = when (appSettings.themeMode) {
                    AppThemeMode.DARK -> "Koyu"
                    AppThemeMode.AMOLED -> "AMOLED"
                    AppThemeMode.LIGHT -> "Açık"
                    AppThemeMode.OCEAN -> "Okyanus"
                    AppThemeMode.CINEMA -> "Sinema"
                    AppThemeMode.AURORA -> "Aurora"
                    AppThemeMode.SYSTEM -> "Sistem"
                },
                isInlineChoice = true,
                inlineChoices = listOf("Koyu", "AMOLED", "Açık", "Okyanus", "Sinema", "Aurora", "Sistem"),
                inlineSelectedIndex = when (appSettings.themeMode) {
                    AppThemeMode.DARK -> 0
                    AppThemeMode.AMOLED -> 1
                    AppThemeMode.LIGHT -> 2
                    AppThemeMode.OCEAN -> 3
                    AppThemeMode.CINEMA -> 4
                    AppThemeMode.AURORA -> 5
                    AppThemeMode.SYSTEM -> 6
                },
                onInlineChoiceSelected = { index ->
                    val mode = when (index) {
                        0 -> AppThemeMode.DARK
                        1 -> AppThemeMode.AMOLED
                        2 -> AppThemeMode.LIGHT
                        3 -> AppThemeMode.OCEAN
                        4 -> AppThemeMode.CINEMA
                        5 -> AppThemeMode.AURORA
                        else -> AppThemeMode.SYSTEM
                    }
                    onSetAppThemeMode(mode)
                },
                onClick = {}
            ),
            SettingsRowModel(
                id = "app_language",
                icon = Icons.Default.Language,
                title = strings.appLanguage,
                subtitle = "Arayüz dilini belirleyin",
                badgeText = when (appSettings.language) {
                    AppLanguage.TURKISH -> "TR"
                    AppLanguage.ENGLISH -> "EN"
                    AppLanguage.SYSTEM -> "Sistem"
                },
                isInlineChoice = true,
                inlineChoices = listOf("TR", "EN", "Sistem"),
                inlineSelectedIndex = when (appSettings.language) {
                    AppLanguage.TURKISH -> 0
                    AppLanguage.ENGLISH -> 1
                    AppLanguage.SYSTEM -> 2
                },
                onInlineChoiceSelected = { index ->
                    val lang = when (index) {
                        0 -> AppLanguage.TURKISH
                        1 -> AppLanguage.ENGLISH
                        else -> AppLanguage.SYSTEM
                    }
                    onSetAppLanguage(lang)
                },
                onClick = {}
            ),
            SettingsRowModel(
                id = "app_orientation",
                icon = Icons.Default.ScreenRotation,
                title = strings.screenOrientation,
                subtitle = strings.screenOrientationDesc,
                badgeText = when (appSettings.orientationMode) {
                    AppOrientationMode.PORTRAIT -> strings.orientationPortrait
                    AppOrientationMode.LANDSCAPE -> strings.orientationLandscape
                    AppOrientationMode.AUTO -> strings.orientationAuto
                },
                isInlineChoice = true,
                inlineChoices = listOf(strings.orientationAuto, strings.orientationPortrait, strings.orientationLandscape),
                inlineSelectedIndex = when (appSettings.orientationMode) {
                    AppOrientationMode.AUTO -> 0
                    AppOrientationMode.PORTRAIT -> 1
                    AppOrientationMode.LANDSCAPE -> 2
                },
                onInlineChoiceSelected = { index ->
                    val mode = when (index) {
                        1 -> AppOrientationMode.PORTRAIT
                        2 -> AppOrientationMode.LANDSCAPE
                        else -> AppOrientationMode.AUTO
                    }
                    onSetAppOrientationMode(mode)
                },
                onClick = {}
            ),
            SettingsRowModel(
                id = "app_splash",
                icon = Icons.Default.AutoAwesome,
                title = strings.splashAnimation,
                subtitle = strings.splashAnimationDesc,
                isBooleanToggle = true,
                booleanValue = appSettings.showSplashAnimation,
                onBooleanToggle = onToggleSplashAnimation,
                onClick = { onToggleSplashAnimation(!appSettings.showSplashAnimation) }
            ),
            SettingsRowModel(
                id = "app_intro_sound",
                icon = Icons.Default.Audiotrack,
                title = "Açılış Sesi (Intro)",
                subtitle = "Uygulama açılışında intro sesini çal",
                isBooleanToggle = true,
                booleanValue = appSettings.playIntroSound ?: isTv,
                onBooleanToggle = onToggleIntroSound,
                onClick = { onToggleIntroSound(!(appSettings.playIntroSound ?: isTv)) }
            )
        )

        val liveTvRows = listOf(
            SettingsRowModel(
                id = "livetv_view_mode",
                icon = Icons.Default.Tv,
                title = "Canlı TV Görünümü",
                subtitle = "3 Sütunlu Rehber / Görsel Vitrin",
                badgeText = when (appSettings.liveTvViewMode) {
                    com.example.falcontv.data.model.LiveTvViewMode.GUIDE_3COL -> "3 Sütunlu Rehber"
                    com.example.falcontv.data.model.LiveTvViewMode.SHOWCASE_GRID -> "Görsel Vitrin"
                },
                isInlineChoice = true,
                inlineChoices = listOf("3 Sütunlu Rehber", "Görsel Vitrin"),
                inlineSelectedIndex = when (appSettings.liveTvViewMode) {
                    com.example.falcontv.data.model.LiveTvViewMode.GUIDE_3COL -> 0
                    com.example.falcontv.data.model.LiveTvViewMode.SHOWCASE_GRID -> 1
                },
                onInlineChoiceSelected = { index ->
                    val mode = when (index) {
                        1 -> com.example.falcontv.data.model.LiveTvViewMode.SHOWCASE_GRID
                        else -> com.example.falcontv.data.model.LiveTvViewMode.GUIDE_3COL
                    }
                    onSetLiveTvViewMode(mode)
                },
                onClick = {}
            ),
            SettingsRowModel(
                id = "livetv_m3u_lists",
                icon = Icons.Default.LiveTv,
                title = "M3U Listeleri",
                subtitle = "IPTV M3U/M3U8 yayın listelerini ekleyin, düzenleyin veya yenileyin",
                badgeText = if (userM3uPlaylistsCount > 0) "$userM3uPlaylistsCount liste" else null,
                onClick = onOpenM3uManager
            ),
            SettingsRowModel(
                id = "livetv_epg_lists",
                icon = Icons.Default.Schedule,
                title = "EPG Listeleri",
                subtitle = "XMLTV yayın akışı kaynaklarını yönetin ve güncelleyin",
                badgeText = if (epgSourcesCount > 0) "$epgSourcesCount kaynak" else null,
                onClick = onOpenEpgManager
            ),
            SettingsRowModel(
                id = "livetv_folders",
                icon = Icons.Default.Folder,
                title = "Klasörler",
                subtitle = "Canlı TV ve M3U klasörlerini sıralayın veya gizleyin",
                badgeText = if (liveTvFoldersCount > 0) "$liveTvFoldersCount klasör" else null,
                onClick = onOpenLiveTvFolders
            ),
            SettingsRowModel(
                id = "livetv_restore_hidden",
                icon = Icons.Default.Restore,
                title = "Gizlenenleri Geri Yükle",
                subtitle = "Gizlenen kanalları klasör veya tekil olarak seçip geri yükleyin",
                badgeText = if (hiddenLiveTvItemsCount > 0) "$hiddenLiveTvItemsCount gizli" else null,
                onClick = onRestoreHiddenLiveTv
            ),
            SettingsRowModel(
                id = "livetv_refresh",
                icon = Icons.Default.Refresh,
                title = "Yenile",
                subtitle = if (isRefreshingLiveTv) {
                    "M3U listeleri ve EPG verileri güncelleniyor..."
                } else {
                    "Uzak M3U listelerini ve EPG yayın rehberini şimdi yenile"
                },
                badgeText = if (isRefreshingLiveTv) "Yükleniyor" else null,
                onClick = onRefreshLiveTv
            )
        )

        val advancedSystemRows = listOf(
            SettingsRowModel(
                id = "app_ai_healing",
                icon = Icons.Default.SmartToy,
                title = "AI Kaynak Onarma (Gemini)",
                subtitle = if (savedGeminiApiKey.isNotBlank()) {
                    "Kayıtlı: ${AiSettingsRepository.maskApiKey(savedGeminiApiKey)}"
                } else {
                    "Bozulan site kurallarını Gemini API anahtarınızla onarın"
                },
                badgeText = if (savedGeminiApiKey.isNotBlank()) "Düzenle" else null,
                onClick = { onOpenAppSettings("ai_healing") }
            ),
            SettingsRowModel(
                id = "app_omdb_api_key",
                icon = Icons.Default.VpnKey,
                title = "OMDb API Anahtarı (IMDb puanı için)",
                subtitle = when {
                    savedOmdbApiKey.isNotBlank() ->
                        "Kayıtlı: ${AiSettingsRepository.maskApiKey(savedOmdbApiKey)}"
                    BuildConfig.OMDB_API_KEY.isNotBlank() ->
                        "Varsayılan anahtar kullanılıyor • Kendi anahtarınızı girebilirsiniz"
                    else ->
                        "IMDb puanlarını görmek için isteğe bağlı OMDb API anahtarı girin"
                },
                badgeText = when {
                    savedOmdbApiKey.isNotBlank() -> "Düzenle"
                    BuildConfig.OMDB_API_KEY.isNotBlank() -> "Varsayılan"
                    else -> null
                },
                onClick = { onOpenAppSettings("omdb_api_key") }
            ),
            SettingsRowModel(
                id = "app_update",
                icon = Icons.Default.SystemUpdate,
                title = strings.appUpdate,
                subtitle = "Uygulama içi güncelleme denetimi ve kaynak ayarları",
                badgeText = when (appUpdateState) {
                    is AppUpdateState.Available,
                    is AppUpdateState.ReadyToInstall -> "Yeni!"
                    is AppUpdateState.Downloading -> "İniyor..."
                    else -> "v${BuildConfig.VERSION_NAME}"
                },
                onClick = { onOpenAppSettings("update") }
            )
        )

        val voiceAssistantRows = buildList {
            add(
                SettingsRowModel(
                    id = "voice_assistant_enabled",
                    icon = Icons.Default.Mic,
                    title = "Sesli Asistan (Mikrofon Butonu)",
                    subtitle = if (speechRecognizerAvailable) {
                        "Bu cihazda ses tanıma servisi kullanılabilir • Yerel komut motoru aktif"
                    } else {
                        "Bu cihazda ACTION_RECOGNIZE_SPEECH servisi bulunamadı (mikrofon butonu gizlenir)"
                    },
                    badgeText = if (speechRecognizerAvailable) "Hazır" else "Desteklenmiyor",
                    isBooleanToggle = true,
                    booleanValue = voiceAssistantSettings.voiceAssistantEnabled,
                    onBooleanToggle = onToggleVoiceAssistantEnabled,
                    onClick = { onToggleVoiceAssistantEnabled(!voiceAssistantSettings.voiceAssistantEnabled) }
                )
            )
            add(
                SettingsRowModel(
                    id = "voice_gemini_fallback",
                    icon = Icons.Default.SmartToy,
                    title = "Gemini Akıllı Yedek (Opsiyonel)",
                    subtitle = if (savedGeminiApiKey.isNotBlank()) {
                        "API Anahtarı Kayıtlı (${AiSettingsRepository.maskApiKey(savedGeminiApiKey)}) • Yerel motor eşleşmezse devreye girer"
                    } else {
                        "Gemini API anahtarı eksik • Kullanmak için aşağıdaki anahtar kısayolundan ekleyin"
                    },
                    badgeText = if (savedGeminiApiKey.isNotBlank()) "Anahtar Hazır" else "Anahtar Eksik",
                    isBooleanToggle = true,
                    booleanValue = voiceAssistantSettings.voiceGeminiFallbackEnabled,
                    onBooleanToggle = onToggleVoiceGeminiFallback,
                    onClick = { onToggleVoiceGeminiFallback(!voiceAssistantSettings.voiceGeminiFallbackEnabled) }
                )
            )
            if (savedGeminiApiKey.isBlank() || voiceAssistantSettings.voiceGeminiFallbackEnabled) {
                add(
                    SettingsRowModel(
                        id = "voice_gemini_api_key_shortcut",
                        icon = Icons.Default.VpnKey,
                        title = "Gemini API Anahtarı",
                        subtitle = if (savedGeminiApiKey.isNotBlank()) {
                            "Kayıtlı: ${AiSettingsRepository.maskApiKey(savedGeminiApiKey)} • Düzenlemek için tıklayın"
                        } else {
                            "Gemini Akıllı Yedek için API anahtarı gerekli • AI Kaynak Onarma ayarını aç"
                        },
                        badgeText = if (savedGeminiApiKey.isNotBlank()) "Düzenle" else "Anahtar Ekle",
                        onClick = { onOpenAppSettings("ai_healing") }
                    )
                )
            }
            add(
                SettingsRowModel(
                    id = "voice_lan_bridge",
                    icon = Icons.Default.Tv,
                    title = "LAN TV Köprüsü (\"TV'de Aç\")",
                    subtitle = if (isTv) {
                        "Telefondan Gelen Komutları Kabul Et • Aynı Wi-Fi'deki eşleştirilmiş telefondan kanal/içerik açılır"
                    } else {
                        "Mobilde sesli komutları aynı Wi-Fi'deki FalconTV TV cihazına gönder"
                    },
                    isBooleanToggle = true,
                    booleanValue = voiceAssistantSettings.voiceLanBridgeEnabled,
                    onBooleanToggle = onToggleVoiceLanBridge,
                    onClick = { onToggleVoiceLanBridge(!voiceAssistantSettings.voiceLanBridgeEnabled) }
                )
            )
            if (!isTv && voiceAssistantSettings.voiceLanBridgeEnabled) {
                add(
                    SettingsRowModel(
                        id = "voice_default_target",
                        icon = Icons.Default.Cast,
                        title = "Varsayılan Komut Hedefi",
                        subtitle = "Mikrofona dokunduğunuzda varsayılan olarak seçili hedef",
                        badgeText = if (voiceAssistantSettings.voiceDefaultTarget == VoiceTarget.LAN_TV) "TV'de Aç" else "Bu Cihaz",
                        isInlineChoice = true,
                        inlineChoices = listOf("Bu Cihaz", "TV'de Aç"),
                        inlineSelectedIndex = if (voiceAssistantSettings.voiceDefaultTarget == VoiceTarget.LAN_TV) 1 else 0,
                        onInlineChoiceSelected = { idx ->
                            onSetVoiceDefaultTarget(if (idx == 1) VoiceTarget.LAN_TV else VoiceTarget.LOCAL)
                        },
                        onClick = { onOpenAppSettings("voice_assistant") }
                    )
                )
            }
        }

        val appearanceRows = systemRows
        val advancedRows = advancedSystemRows + sourceRows

        listOf(
            SettingsCategoryModel(
                id = "cat_account",
                icon = Icons.Default.AccountCircle,
                title = "Hesap & Senkronizasyon",
                badgeText = if (userAccount.isSignedIn) userAccount.displayName.take(18) else strings.signedOut,
                rows = accountRows,
                pairedDevicesPreview = pairedDevices,
                onPairedDeviceClick = { onOpenAccountDialog(AccountSheetTab.PAIRED_DEVICES) }
            ),
            SettingsCategoryModel(
                id = "cat_live_tv",
                icon = Icons.Default.LiveTv,
                title = "Canlı TV Ayarları",
                badgeText = when (appSettings.liveTvViewMode) {
                    com.example.falcontv.data.model.LiveTvViewMode.GUIDE_3COL -> "Rehber"
                    com.example.falcontv.data.model.LiveTvViewMode.SHOWCASE_GRID -> "Vitrin"
                },
                rows = liveTvRows
            ),
            SettingsCategoryModel(
                id = "cat_playback",
                icon = Icons.Default.PlayCircle,
                title = "Oynatma & Video Ayarları",
                rows = playbackRows
            ),
            SettingsCategoryModel(
                id = "cat_appearance",
                icon = Icons.Default.Palette,
                title = "Görünüm & Arayüz",
                rows = appearanceRows
            ),
            SettingsCategoryModel(
                id = "cat_voice_assistant",
                icon = Icons.Default.Mic,
                title = "Sesli Asistan",
                badgeText = when {
                    !voiceAssistantSettings.voiceAssistantEnabled -> "Kapalı"
                    voiceAssistantSettings.voiceLanBridgeEnabled && voiceAssistantSettings.voiceGeminiFallbackEnabled -> "3 Katman"
                    voiceAssistantSettings.voiceGeminiFallbackEnabled -> "Yerel + AI"
                    voiceAssistantSettings.voiceLanBridgeEnabled -> if (isTv) "TV Alıcı" else "LAN TV"
                    else -> "Yerel"
                },
                rows = voiceAssistantRows
            ),
            SettingsCategoryModel(
                id = "cat_mylist",
                icon = Icons.Default.Bookmark,
                title = "İçeriklerim & Listem",
                badgeText = "${savedCount + favoritesCount + downloadsCount}",
                rows = myListRows
            ),
            SettingsCategoryModel(
                id = "cat_advanced",
                icon = Icons.Default.Settings,
                title = "Gelişmiş Ayarlar",
                badgeText = "v${BuildConfig.VERSION_NAME}",
                rows = advancedRows
            )
        )
    }

    val normSearch = remember(searchQuery) { ProviderContentMatcher.normalizeForFilter(searchQuery) }
    val filteredCategories = remember(categories, normSearch) {
        if (normSearch.isBlank()) {
            categories
        } else {
            categories.mapNotNull { category ->
                val catMatches = ProviderContentMatcher.normalizeForFilter(category.title).contains(normSearch)
                val matchingRows = if (catMatches) {
                    category.rows
                } else {
                    category.rows.filter { row ->
                        ProviderContentMatcher.normalizeForFilter(row.title).contains(normSearch) ||
                            ProviderContentMatcher.normalizeForFilter(row.subtitle.orEmpty()).contains(normSearch)
                    }
                }
                if (matchingRows.isEmpty()) null else category.copy(rows = matchingRows)
            }
        }
    }

    val firstCategoryId = filteredCategories.firstOrNull()?.id

    // Alt diyalog/sheet kapalıyken ve açık bir kategori varken BACK tuşu uygulamadan çıkmadan kategoriyi kapatıp odağı başlığa döndürür
    BackHandler(enabled = !isAnyModalOpen && normSearch.isBlank() && expandedCategoryId != null) {
        val closingCategoryId = expandedCategoryId
        expandedCategoryId = null
        scope.launch {
            delay(60L)
            val headerReq = closingCategoryId?.let { categoryHeaderRequesters[it] } ?: contentEntryFocusRequester
            if (!headerReq.safeRequestFocus()) {
                contentEntryFocusRequester.safeRequestFocus()
            }
        }
    }

    val focusTopAction by rememberUpdatedState(newValue = {
        contentEntryFocusRequester.safeRequestFocus()
    })
    val restoreFocusAction by rememberUpdatedState(newValue = {
        val restored = lastFocusedRowRequester?.safeRequestFocus() == true
        if (restored) true else contentEntryFocusRequester.safeRequestFocus()
    })

    LaunchedEffect(Unit) {
        onRegisterRestoreFocusTop?.invoke { focusTopAction() }
        onRegisterRestoreFocus?.invoke { restoreFocusAction() }
    }

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = if (isTv) 20.dp else 16.dp,
            end = if (isTv) 20.dp else 16.dp,
            top = 12.dp,
            bottom = 28.dp
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Marka & Profil Üst Başlık Kartı
        item(key = "settings_header_banner") {
            val activeProfile = profilesState.activeProfile
            var isBannerFocused by remember { mutableStateOf(false) }
            GlassCard(
                isFocused = false,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .tvFocusHighlight(shape = RoundedCornerShape(12.dp), scaleFactor = 1.01f)
                            .clip(RoundedCornerShape(12.dp))
                            .onFocusChanged { isBannerFocused = it.isFocused }
                            .clickable { onOpenProfileDialog() }
                            .padding(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ProfileAvatarView(
                            profile = activeProfile,
                            size = 60.dp,
                            showBorder = true
                        )
                        Spacer(modifier = Modifier.width(16.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = activeProfile.name,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                AccountTierBadge(tier = activeProfile.tier)
                                if (activeProfile.isKids) {
                                    KidsProfileIndicatorBadge()
                                }
                            }
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = when {
                                    activeProfile.isKids -> "Çocuk Profili aktif • 13 yaş üstü içerikler engelli"
                                    userAccount.isSignedIn && userAccount.email.isNotBlank() -> userAccount.email
                                    else -> "Profili kişiselleştirmek veya değiştirmek için dokunun"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "Profili Düzenle",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.18f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)),
                            modifier = Modifier
                                .weight(1f)
                                .tvFocusHighlight(shape = RoundedCornerShape(10.dp), scaleOnFocus = 1.03f)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onOpenProfileDialog() }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AccountCircle,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Profiller (${profilesState.profiles.size})",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (activeProfile.isKids) {
                                Color(0xFF10B981).copy(alpha = 0.22f)
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
                            },
                            border = BorderStroke(
                                1.dp,
                                if (activeProfile.isKids) Color(0xFF10B981) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .tvFocusHighlight(shape = RoundedCornerShape(10.dp), scaleOnFocus = 1.03f)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onQuickSwitchKidsMode() }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ChildCare,
                                    contentDescription = null,
                                    tint = if (activeProfile.isKids) Color(0xFF34D399) else MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (activeProfile.isKids) "Normal Profile Dön" else "Çocuk Profili",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = "$savedCount Kayıtlı  •  $favoritesCount Favori  •  $downloadsCount İndirilen",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            letterSpacing = 1.sp
                        )
                    }
                }
            }
        }

        if (filteredCategories.isEmpty()) {
            item(key = "settings_empty_search") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 40.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "\"${searchQuery.trim()}\" için ayar bulunamadı.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            filteredCategories.forEach { category ->
                item(key = category.id) {
                    val isFirstCategory = category.id == firstCategoryId
                    val headerRequester = if (isFirstCategory) {
                        contentEntryFocusRequester
                    } else {
                        remember(category.id) { FocusRequester() }
                    }
                    categoryHeaderRequesters[category.id] = headerRequester

                    SettingsCategoryCard(
                        category = category,
                        isExpanded = expandedCategoryId == category.id,
                        onToggleExpand = {
                            expandedCategoryId = if (expandedCategoryId == category.id) null else category.id
                        },
                        onRowFocused = { requester ->
                            lastFocusedRowRequester = requester
                            onItemFocused(requester)
                        },
                        onMoveLeftToSideRail = onMoveLeftToSideRail
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsCategoryCard(
    category: SettingsCategoryModel,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
    onRowFocused: (FocusRequester) -> Unit,
    onMoveLeftToSideRail: (() -> Boolean)?
) {
    var isCardFocused by remember { mutableStateOf(false) }

    GlassCard(
        isFocused = false,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            val headerRequester = remember { FocusRequester() }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(headerRequester)
                    .tvFocusHighlight(shape = RoundedCornerShape(8.dp), scaleFactor = 1.01f)
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { onToggleExpand() }
                    .padding(vertical = 6.dp, horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = category.icon,
                        contentDescription = category.title,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = category.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                if (!category.badgeText.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                    ) {
                        Text(
                            text = category.badgeText,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                Icon(
                    imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (isExpanded) {
                HorizontalDivider(color = Color.White.copy(alpha = 0.1f), modifier = Modifier.padding(bottom = 4.dp))

                // Category Rows
            category.rows.forEach { row ->
                val rowRequester = remember(row.id) { FocusRequester() }

                SettingsActionRow(
                    row = row,
                    focusRequester = rowRequester,
                    onFocused = {
                        isCardFocused = true
                        onRowFocused(rowRequester)
                    },
                    onUnfocused = {
                        isCardFocused = false
                    },
                    onMoveLeftToSideRail = onMoveLeftToSideRail
                )

                // Paired devices preview
                if (row.id == "account_devices" && category.pairedDevicesPreview.isNotEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 18.dp, end = 4.dp, top = 2.dp, bottom = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        category.pairedDevicesPreview.forEach { device ->
                            val deviceRequester = remember(device.id) { FocusRequester() }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.65f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .focusRequester(deviceRequester)
                                    .tvFocusHighlight(shape = RoundedCornerShape(12.dp), scaleOnFocus = 1.01f)
                                    .onFocusChanged { 
                                        if (it.isFocused) {
                                            isCardFocused = true
                                            onRowFocused(deviceRequester)
                                        } else {
                                            isCardFocused = false
                                        }
                                    }
                                    .onPreviewKeyEvent { ev ->
                                        if (ev.type == KeyEventType.KeyDown && ev.key == Key.DirectionLeft) {
                                            onMoveLeftToSideRail?.invoke() ?: false
                                        } else {
                                            false
                                        }
                                    }
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { category.onPairedDeviceClick?.invoke() }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = if (device.deviceType.contains("TV", ignoreCase = true) ||
                                            device.deviceType.contains("Fire", ignoreCase = true)
                                        ) {
                                            Icons.Default.Tv
                                        } else {
                                            Icons.Default.PhoneAndroid
                                        },
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = device.name,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (device.isCurrentDevice) {
                                        Text(
                                            text = "Bu Cihaz",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            } // forEach
            } // if (isExpanded)
        }
    }
}

@Composable
private fun SettingsActionRow(
    row: SettingsRowModel,
    focusRequester: FocusRequester,
    onFocused: () -> Unit,
    onUnfocused: () -> Unit,
    onMoveLeftToSideRail: (() -> Boolean)?
) {
    var isRowFocused by remember { mutableStateOf(false) }
    var isInlineExpanded by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxWidth()) {
        Surface(
        shape = RoundedCornerShape(13.dp),
        color = if (isRowFocused) MaterialTheme.colorScheme.primary.copy(alpha = 0.15f) else MaterialTheme.colorScheme.surface.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.06f)),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .focusRequester(focusRequester)
            .tvFocusHighlight(
                shape = RoundedCornerShape(13.dp),
                strokeWidth = 2.dp,
                scaleFactor = 1.01f
            )
            .onFocusChanged { 
                isRowFocused = it.isFocused
                if (it.isFocused) {
                    onFocused()
                } else {
                    onUnfocused()
                }
            }
            .onPreviewKeyEvent { ev ->
                if (ev.type == KeyEventType.KeyDown && ev.key == Key.DirectionLeft) {
                    onMoveLeftToSideRail?.invoke() ?: false
                } else {
                    false
                }
            }
            .clip(RoundedCornerShape(13.dp))
            .clickable {
                if (row.isInlineChoice) {
                    isInlineExpanded = !isInlineExpanded
                } else {
                    row.onClick()
                }
            }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = row.icon,
                contentDescription = row.title,
                tint = if (row.isDestructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = row.title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = if (row.isDestructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!row.subtitle.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = row.subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            
            if (row.isBooleanToggle) {
                Spacer(modifier = Modifier.width(12.dp))
                GlassSwitch(
                    checked = row.booleanValue,
                    isFocused = false
                )
            } else if (row.isInlineChoice) {
                if (!row.badgeText.isNullOrBlank()) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                    ) {
                        Text(
                            text = row.badgeText,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(6.dp))
                Icon(
                    imageVector = if (isInlineExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                    modifier = Modifier.size(18.dp)
                )
            } else {
                if (!row.badgeText.isNullOrBlank()) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                    ) {
                        Text(
                            text = row.badgeText,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(6.dp))
                Icon(
                    imageVector = Icons.Default.ChevronRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }

    if (row.isInlineChoice && isInlineExpanded) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(start = 44.dp, top = 8.dp, bottom = 8.dp, end = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            row.inlineChoices.forEachIndexed { index, choice ->
                val isSelected = index == row.inlineSelectedIndex
                val choiceRequester = remember(index) { FocusRequester() }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .focusRequester(choiceRequester)
                        .tvFocusHighlight(shape = RoundedCornerShape(8.dp), scaleFactor = 1.04f)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable {
                            row.onInlineChoiceSelected?.invoke(index)
                            isInlineExpanded = false
                        }
                ) {
                    Text(
                        text = choice,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                    )
                }
            }
        }
    }
    } // closes Column
}

private fun resolvePresetAvatarIcon(iconKey: String): ImageVector = when (iconKey) {
    "bolt" -> Icons.Default.Bolt
    "movie" -> Icons.Default.Movie
    "water" -> Icons.Default.WaterDrop
    "star" -> Icons.Default.Star
    "sparkles" -> Icons.Default.AutoAwesome
    "crown" -> Icons.Default.WorkspacePremium
    "gamepad" -> Icons.Default.SportsEsports
    "music" -> Icons.Default.MusicNote
    "child" -> Icons.Default.ChildCare
    "face" -> Icons.Default.SentimentVerySatisfied
    "rocket" -> Icons.Default.RocketLaunch
    "pets" -> Icons.Default.Pets
    else -> Icons.Default.AccountCircle
}

@Composable
fun ProfileAvatarView(
    profile: UserProfile,
    size: Dp = 44.dp,
    modifier: Modifier = Modifier,
    showBorder: Boolean = true,
    overridePresetId: String? = null,
    overridePreviewUri: Uri? = null,
    ignoreCustomPath: Boolean = false
) {
    val preset = remember(profile.avatarPresetId, overridePresetId) {
        ProfileAvatarCatalog.findPreset(overridePresetId ?: profile.avatarPresetId)
    }
    val customFile = remember(profile.customAvatarPath, ignoreCustomPath) {
        if (ignoreCustomPath) null
        else profile.customAvatarPath?.takeIf { it.isNotBlank() }?.let { File(it) }?.takeIf { it.exists() }
    }
    val borderColor = if (profile.isKids) Color(0xFF10B981) else MaterialTheme.colorScheme.primary

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(
                Brush.linearGradient(
                    colors = listOf(Color(preset.startColorHex), Color(preset.endColorHex))
                )
            )
            .then(
                if (showBorder) {
                    Modifier.border(1.8.dp, borderColor, CircleShape)
                } else {
                    Modifier
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        when {
            overridePreviewUri != null -> {
                AsyncImage(
                    model = overridePreviewUri,
                    contentDescription = profile.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            customFile != null -> {
                AsyncImage(
                    model = customFile,
                    contentDescription = profile.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            else -> {
                Icon(
                    imageVector = resolvePresetAvatarIcon(preset.iconKey),
                    contentDescription = profile.name,
                    tint = Color.White,
                    modifier = Modifier.size(size * 0.54f)
                )
            }
        }
    }
}

@Composable
fun AccountTierBadge(
    tier: AccountTier,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = Color(tier.badgeColorHex),
        modifier = modifier
    ) {
        Text(
            text = tier.label,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            fontWeight = FontWeight.Black,
            color = Color(tier.badgeContentColorHex),
            fontSize = 10.5.sp,
            maxLines = 1
        )
    }
}

@Composable
fun KidsProfileIndicatorBadge(
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = Color(0xFF10B981).copy(alpha = 0.22f),
        border = BorderStroke(1.dp, Color(0xFF10B981)),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = if (compact) 6.dp else 8.dp,
                vertical = if (compact) 2.dp else 3.dp
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Icon(
                imageVector = Icons.Default.ChildCare,
                contentDescription = "Çocuk Profili",
                tint = Color(0xFF34D399),
                modifier = Modifier.size(if (compact) 11.dp else 13.dp)
            )
            Text(
                text = if (compact) "Çocuk" else "Çocuk • 13-",
                fontWeight = FontWeight.Bold,
                color = Color(0xFF6EE7B7),
                fontSize = if (compact) 9.5.sp else 10.5.sp,
                maxLines = 1
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfilePersonalizationDialog(
    profilesState: UserProfilesState,
    onSwitchProfile: (String) -> Unit,
    onQuickSwitchKids: () -> Unit,
    onCreateProfile: (
        name: String,
        isKids: Boolean,
        tier: AccountTier,
        avatarPresetId: String,
        customAvatarUri: Uri?
    ) -> Unit,
    onUpdateProfile: (
        profileId: String,
        name: String,
        isKids: Boolean,
        tier: AccountTier,
        avatarPresetId: String,
        customAvatarUri: Uri?,
        clearCustomAvatar: Boolean
    ) -> Unit,
    onDeleteProfile: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val activeProfile = profilesState.activeProfile
    var isCreatingNew by remember { mutableStateOf(false) }
    var editingProfileId by remember(activeProfile.id) { mutableStateOf(activeProfile.id) }

    val targetProfile = remember(profilesState, editingProfileId, isCreatingNew) {
        if (isCreatingNew) null
        else profilesState.profiles.firstOrNull { it.id == editingProfileId } ?: activeProfile
    }

    var nameInput by remember(editingProfileId, isCreatingNew) {
        mutableStateOf(targetProfile?.name ?: "")
    }
    var selectedTier by remember(editingProfileId, isCreatingNew) {
        mutableStateOf(targetProfile?.tier ?: AccountTier.FREE)
    }
    var selectedKids by remember(editingProfileId, isCreatingNew) {
        mutableStateOf(targetProfile?.isKids ?: false)
    }
    var selectedPresetId by remember(editingProfileId, isCreatingNew) {
        mutableStateOf(targetProfile?.avatarPresetId ?: "falcon")
    }
    var pendingGalleryUri by remember(editingProfileId, isCreatingNew) {
        mutableStateOf<Uri?>(null)
    }
    var clearCustomAvatar by remember(editingProfileId, isCreatingNew) {
        mutableStateOf(false)
    }

    val fallbackContentPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            pendingGalleryUri = uri
            clearCustomAvatar = false
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            pendingGalleryUri = uri
            clearCustomAvatar = false
        }
    }

    val launchGalleryPicker: () -> Unit = {
        val launched = runCatching {
            photoPickerLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
        }.isSuccess
        if (!launched) {
            runCatching { fallbackContentPicker.launch("image/*") }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .widthIn(max = 620.dp)
                .heightIn(max = 720.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isCreatingNew) "Yeni Profil Oluştur" else "Profil Kişiselleştirme",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Profil değiştir, avatar/fotoğraf seç veya 13+ Çocuk Profilini aç",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.tvFocusHighlight(shape = CircleShape)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Kapat",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Profile switcher row
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Profiller",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Color(0xFF10B981).copy(alpha = 0.18f),
                            border = BorderStroke(1.dp, Color(0xFF10B981).copy(alpha = 0.65f)),
                            modifier = Modifier
                                .tvFocusHighlight(shape = RoundedCornerShape(8.dp), scaleOnFocus = 1.04f)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    onQuickSwitchKids()
                                    onDismiss()
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ChildCare,
                                    contentDescription = null,
                                    tint = Color(0xFF34D399),
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = if (profilesState.isKidsMode) "Normal Profile Geç" else "Tek Tık Çocuk Profili",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF6EE7B7)
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 4.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        profilesState.profiles.forEach { profile ->
                            val isActive = profile.id == profilesState.activeProfileId && !isCreatingNew
                            val isBeingEdited = profile.id == editingProfileId && !isCreatingNew
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (isBeingEdited) {
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                                },
                                border = BorderStroke(
                                    width = if (isBeingEdited) 1.8.dp else 1.dp,
                                    color = if (isBeingEdited) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                                    }
                                ),
                                modifier = Modifier
                                    .widthIn(min = 104.dp)
                                    .tvFocusHighlight(shape = RoundedCornerShape(14.dp), scaleOnFocus = 1.04f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable {
                                        isCreatingNew = false
                                        editingProfileId = profile.id
                                        onSwitchProfile(profile.id)
                                    }
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Box {
                                        ProfileAvatarView(profile = profile, size = 44.dp, showBorder = isActive)
                                        if (isActive) {
                                            Box(
                                                modifier = Modifier
                                                    .align(Alignment.BottomEnd)
                                                    .size(16.dp)
                                                    .clip(CircleShape)
                                                    .background(MaterialTheme.colorScheme.primary),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Check,
                                                    contentDescription = "Aktif",
                                                    tint = MaterialTheme.colorScheme.onPrimary,
                                                    modifier = Modifier.size(11.dp)
                                                )
                                            }
                                        }
                                    }
                                    Text(
                                        text = profile.name,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        AccountTierBadge(tier = profile.tier)
                                        if (profile.isKids) {
                                            KidsProfileIndicatorBadge(compact = true)
                                        }
                                    }
                                }
                            }
                        }

                        // + Yeni Profil
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (isCreatingNew) {
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                            },
                            border = BorderStroke(
                                1.2.dp,
                                if (isCreatingNew) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                            ),
                            modifier = Modifier
                                .widthIn(min = 96.dp)
                                .tvFocusHighlight(shape = RoundedCornerShape(14.dp), scaleOnFocus = 1.04f)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable {
                                    isCreatingNew = true
                                    nameInput = ""
                                    selectedTier = AccountTier.FREE
                                    selectedKids = false
                                    selectedPresetId = "falcon"
                                    pendingGalleryUri = null
                                    clearCustomAvatar = false
                                }
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Add,
                                        contentDescription = "Yeni Profil",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                                Text(
                                    text = "Yeni Profil",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f))

                // Preview + Name Input
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    val previewProfile = UserProfile(
                        id = targetProfile?.id ?: "new_preview",
                        name = nameInput.ifBlank { if (selectedKids) "Çocuk" else "Yeni Profil" },
                        isKids = selectedKids,
                        tier = selectedTier,
                        avatarPresetId = selectedPresetId,
                        customAvatarPath = if (isCreatingNew || clearCustomAvatar) null else targetProfile?.customAvatarPath
                    )
                    ProfileAvatarView(
                        profile = previewProfile,
                        size = 64.dp,
                        showBorder = true,
                        overridePresetId = selectedPresetId,
                        overridePreviewUri = pendingGalleryUri,
                        ignoreCustomPath = clearCustomAvatar
                    )
                    OutlinedTextField(
                        value = nameInput,
                        onValueChange = { if (it.length <= 28) nameInput = it },
                        label = { Text("Hesap Adı") },
                        placeholder = { Text(if (selectedKids) "Örn: Çocuk" else "Örn: Şahin") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            focusedLabelColor = MaterialTheme.colorScheme.primary,
                            cursorColor = MaterialTheme.colorScheme.primary
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .tvFocusHighlight(
                                shape = RoundedCornerShape(6.dp),
                                scaleFactor = 1.01f,
                                includeChildFocus = true
                            )
                    )
                }

                // Avatar selection (Gallery + Presets)
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Profil Resmi",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (pendingGalleryUri != null || (!clearCustomAvatar && !targetProfile?.customAvatarPath.isNullOrBlank())) {
                                TextButton(
                                    onClick = {
                                        pendingGalleryUri = null
                                        clearCustomAvatar = true
                                    },
                                    modifier = Modifier.tvFocusHighlight(shape = RoundedCornerShape(10.dp), scaleFactor = 1.03f)
                                ) {
                                    Text("Fotoğrafı Kaldır", fontSize = 12.sp)
                                }
                            }
                            OutlinedButton(
                                onClick = launchGalleryPicker,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier.tvFocusHighlight(shape = RoundedCornerShape(10.dp), scaleOnFocus = 1.03f)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.PhotoLibrary,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Galeriden Seç",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }

                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ProfileAvatarCatalog.PRESETS.forEach { preset: PresetAvatarOption ->
                            val isChosen = selectedPresetId == preset.id &&
                                pendingGalleryUri == null &&
                                (clearCustomAvatar || targetProfile?.customAvatarPath.isNullOrBlank())
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .tvFocusHighlight(shape = CircleShape, scaleOnFocus = 1.1f)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.linearGradient(
                                            listOf(Color(preset.startColorHex), Color(preset.endColorHex))
                                        )
                                    )
                                    .border(
                                        width = if (isChosen) 2.5.dp else 1.dp,
                                        color = if (isChosen) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.25f),
                                        shape = CircleShape
                                    )
                                    .clickable {
                                        selectedPresetId = preset.id
                                        pendingGalleryUri = null
                                        clearCustomAvatar = true
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = resolvePresetAvatarIcon(preset.iconKey),
                                    contentDescription = preset.label,
                                    tint = Color.White,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }
                }

                // Account Tier (Premium / Lite / Free)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Hesap Türü",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        AccountTier.entries.forEach { tier ->
                            val isSelected = selectedTier == tier
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                                },
                                border = BorderStroke(
                                    width = if (isSelected) 1.8.dp else 1.dp,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .tvFocusHighlight(shape = RoundedCornerShape(12.dp), scaleOnFocus = 1.04f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { selectedTier = tier }
                            ) {
                                Column(
                                    modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    AccountTierBadge(tier = tier)
                                    Text(
                                        text = when (tier) {
                                            AccountTier.PREMIUM -> "Tam Paket"
                                            AccountTier.LITE -> "Hafif Paket"
                                            AccountTier.FREE -> "Ücretsiz"
                                        },
                                        fontSize = 10.5.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                // Kids Profile Toggle (13+ filter)
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (selectedKids) {
                        Color(0xFF10B981).copy(alpha = 0.14f)
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                    },
                    border = BorderStroke(
                        1.dp,
                        if (selectedKids) Color(0xFF10B981) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .tvFocusHighlight(shape = RoundedCornerShape(14.dp), scaleOnFocus = 1.01f)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable {
                            selectedKids = !selectedKids
                            if (selectedKids && !ProfileAvatarCatalog.findPreset(selectedPresetId).isKidsFriendly) {
                                selectedPresetId = "kids_star"
                            }
                        }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Shield,
                            contentDescription = null,
                            tint = if (selectedKids) Color(0xFF34D399) else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Çocuk Profili (13+ İçerik Koruması)",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "13 yaş üstü, yetişkin ve Korku/Gerilim/Suç içerikleri engellenir; Aile ve Animasyon öncelikli gösterilir.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        GlassSwitch(checked = selectedKids)
                    }
                }

                // Bottom Action Buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (!isCreatingNew && profilesState.profiles.size > 1 && targetProfile != null) {
                        OutlinedButton(
                            onClick = {
                                onDeleteProfile(targetProfile.id)
                                isCreatingNew = false
                            },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.7f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                            modifier = Modifier.tvFocusHighlight(shape = RoundedCornerShape(12.dp), scaleOnFocus = 1.03f)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Sil", fontWeight = FontWeight.Bold)
                        }
                    }

                    Spacer(modifier = Modifier.weight(1f))

                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.tvFocusHighlight(shape = RoundedCornerShape(10.dp))
                    ) {
                        Text("Kapat", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }

                    Button(
                        onClick = {
                            val cleanName = nameInput.trim().ifBlank {
                                if (selectedKids) "Çocuk" else "Falcon İzleyici"
                            }
                            if (isCreatingNew) {
                                onCreateProfile(
                                    cleanName,
                                    selectedKids,
                                    selectedTier,
                                    selectedPresetId,
                                    pendingGalleryUri
                                )
                            } else if (targetProfile != null) {
                                onUpdateProfile(
                                    targetProfile.id,
                                    cleanName,
                                    selectedKids,
                                    selectedTier,
                                    selectedPresetId,
                                    pendingGalleryUri,
                                    clearCustomAvatar
                                )
                            }
                            onDismiss()
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier.tvFocusHighlight(shape = RoundedCornerShape(12.dp), scaleOnFocus = 1.04f)
                    ) {
                        Text(
                            text = if (isCreatingNew) "Profili Oluştur" else "Kaydet",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}
