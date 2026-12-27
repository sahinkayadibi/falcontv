package com.example.falcontv

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.content.Intent
import android.content.pm.ActivityInfo
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.zIndex
import androidx.core.app.ActivityCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.falcontv.data.cast.FalconCastTvAdvertiser
import com.example.falcontv.data.model.AppOrientationMode
import com.example.falcontv.data.model.ContentItem
import com.example.falcontv.data.model.DiscoveryCatalogs
import com.example.falcontv.data.model.HiddenContentHelper
import com.example.falcontv.data.model.WatchProgressHelper
import com.example.falcontv.data.notification.NewEpisodeNotificationHelper
import com.example.falcontv.data.update.UpdateNotificationHelper
import com.example.falcontv.ui.player.VideoPlayerScreen
import com.example.falcontv.ui.player.WebPlayerScreen
import com.example.falcontv.ui.screens.AccountSheet
import com.example.falcontv.ui.screens.AppSettingsSheet
import com.example.falcontv.ui.screens.AppUpdateDialog
import com.example.falcontv.ui.screens.AttachedSnifferWebView
import com.example.falcontv.ui.screens.CloudflareDialog
import com.example.falcontv.ui.screens.ContentDetailScreen
import com.example.falcontv.ui.screens.ForceHideImeOnPauseEffect
import com.example.falcontv.ui.screens.HomeScreen
import com.example.falcontv.ui.screens.M3uPlaylistManagerSheet
import com.example.falcontv.ui.screens.PlaybackSettingsSheet
import com.example.falcontv.ui.screens.ProviderManagerSheet
import com.example.falcontv.ui.screens.SourceDialog
import com.example.falcontv.ui.screens.extractYouTubeId
import com.example.falcontv.ui.screens.hideSoftKeyboardForcefully
import com.example.falcontv.ui.screens.isTelevisionDevice
import com.example.falcontv.ui.screens.openYouTubeVideoDirectly
import com.example.falcontv.ui.screens.safeRequestFocus
import com.example.falcontv.ui.screens.tvFocusHighlight
import com.example.falcontv.ui.screens.tvSafeOverscanPadding
import com.example.falcontv.ui.theme.FalcontvTheme
import com.example.falcontv.ui.theme.ProvideFalconStrings
import com.example.falcontv.ui.viewmodel.MainViewModel
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    private var notificationUpdateTapCount by mutableIntStateOf(0)
    private var pendingNotificationSeries by mutableStateOf<Pair<Long, Pair<String, ContentItem>>?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        UpdateNotificationHelper.ensureNotificationChannel(this)
        NewEpisodeNotificationHelper.ensureNotificationChannel(this)
        FalconBackgroundWorker.schedule(this)
        handleLaunchIntent(intent)
        setContent {
            FalconTvApp(
                notificationUpdateTapCount = notificationUpdateTapCount,
                pendingNotificationSeries = pendingNotificationSeries,
                onNotificationSeriesHandled = { handledToken ->
                    if (pendingNotificationSeries?.first == handledToken) {
                        pendingNotificationSeries = null
                    }
                }
            )
        }
    }

    override fun onUserLeaveHint() {
        hideSoftKeyboardForcefully(this, currentFocus ?: window?.decorView)
        super.onUserLeaveHint()
    }

    override fun onPause() {
        window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        hideSoftKeyboardForcefully(this, currentFocus ?: window?.decorView)
        super.onPause()
    }

    override fun onStop() {
        window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        hideSoftKeyboardForcefully(this, currentFocus ?: window?.decorView)
        super.onStop()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleLaunchIntent(intent)
    }

    private fun handleLaunchIntent(intent: Intent?) {
        if (intent?.getBooleanExtra(UpdateNotificationHelper.EXTRA_OPEN_UPDATE_CHECK, false) == true) {
            intent.removeExtra(UpdateNotificationHelper.EXTRA_OPEN_UPDATE_CHECK)
            notificationUpdateTapCount++
        }
        NewEpisodeNotificationHelper.consumeSeriesLaunchFromIntent(intent)?.let { launched ->
            pendingNotificationSeries = System.nanoTime() to launched
        }
    }
}

@Composable
fun FalconTvApp(
    notificationUpdateTapCount: Int = 0,
    pendingNotificationSeries: Pair<Long, Pair<String, ContentItem>>? = null,
    onNotificationSeriesHandled: (Long) -> Unit = {},
    viewModel: MainViewModel = viewModel()
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val providers by viewModel.providers.collectAsState()
    val activeProvider by viewModel.activeProvider.collectAsState()
    val catalogState by viewModel.catalogState.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val selectedContentDetail by viewModel.selectedContentDetail.collectAsState()
    val selectedContentDetailUrl by viewModel.selectedContentDetailUrl.collectAsState()
    val isLoadingDetail by viewModel.isLoadingDetail.collectAsState()
    val isExtractingStream by viewModel.isExtractingStream.collectAsState()
    val sniffingPageUrl by viewModel.sniffingPageUrl.collectAsState()
    val streamExtractError by viewModel.streamExtractError.collectAsState()
    val playingMedia by viewModel.playingMedia.collectAsState()
    val isSwitchingSource by viewModel.isSwitchingSource.collectAsState()
    val playerLoadingStage by viewModel.playerLoadingStage.collectAsState()
    val playingWebPage by viewModel.playingWebPage.collectAsState()
    val savedRepositories by viewModel.savedRepositories.collectAsState()
    val favoriteItems by viewModel.favoriteItems.collectAsState()
    val savedItems by viewModel.savedItems.collectAsState()
    val downloadedItems by viewModel.downloadedItems.collectAsState()
    val hiddenItems by viewModel.hiddenItems.collectAsState()
    val userAccount by viewModel.userAccount.collectAsState()
    val pairedDevices by viewModel.pairedDevices.collectAsState()
    val syncStatus by viewModel.syncStatus.collectAsState()
    val localPairingCode by viewModel.localPairingCode.collectAsState()
    val localSyncAddress by viewModel.localSyncAddress.collectAsState()
    val playbackSettings by viewModel.playbackSettings.collectAsState()
    val appSettings by viewModel.appSettings.collectAsState()
    val accountDialogMode by viewModel.accountDialogMode.collectAsState()
    val playbackSettingsSection by viewModel.playbackSettingsSection.collectAsState()
    val appSettingsSection by viewModel.appSettingsSection.collectAsState()
    val continueWatchingItems by viewModel.continueWatchingItems.collectAsState()
    val watchProgressByEpisodeKey by viewModel.watchProgressByEpisodeKey.collectAsState()
    val isProviderManagerVisible by viewModel.isProviderManagerVisible.collectAsState()
    val isSourceDialogVisible by viewModel.isSourceDialogVisible.collectAsState()
    val cloudflareUrlToResolve by viewModel.cloudflareUrlToResolve.collectAsState()
    val providerPlaybackOptions by viewModel.providerPlaybackOptions.collectAsState()
    val pendingQualityUpgrade by viewModel.pendingQualityUpgrade.collectAsState()
    val appUpdateState by viewModel.appUpdateState.collectAsState()
    val isUpdateDialogVisible by viewModel.isUpdateDialogVisible.collectAsState()
    val userM3uPlaylists by viewModel.userM3uPlaylists.collectAsState()
    val isLoadingM3uPlaylist by viewModel.isLoadingM3uPlaylist.collectAsState()
    val showM3uManagerSheet by viewModel.showM3uManagerSheet.collectAsState()
    val liveTvChannels by viewModel.liveTvChannels.collectAsState()
    val activeLiveTvChannelId by viewModel.activeLiveTvChannelId.collectAsState()
    val remoteCastSeekRequest by viewModel.remoteCastSeekRequest.collectAsState()
    val lastCastReceivedNotice by viewModel.lastCastReceivedNotice.collectAsState()

    var showExitDialog by remember { mutableStateOf(false) }
    var activeTrailerYoutubeId by rememberSaveable { mutableStateOf<String?>(null) }
    var showSplashOverlay by rememberSaveable {
        mutableStateOf(viewModel.appSettings.value.showSplashAnimation)
    }
    var hasNotificationPermission by remember {
        mutableStateOf(UpdateNotificationHelper.hasNotificationPermission(context))
    }
    var hasPromptedNotificationPermission by rememberSaveable { mutableStateOf(false) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotificationPermission = granted && UpdateNotificationHelper.hasNotificationPermission(context)
    }

    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    hasNotificationPermission = UpdateNotificationHelper.hasNotificationPermission(context)
                    viewModel.onAppResumed()
                }
                Lifecycle.Event.ON_STOP -> {
                    viewModel.onAppStopped()
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(notificationUpdateTapCount) {
        if (notificationUpdateTapCount > 0) {
            showSplashOverlay = false
            viewModel.handleNotificationUpdateTap()
        }
    }

    LaunchedEffect(pendingNotificationSeries) {
        val pending = pendingNotificationSeries ?: return@LaunchedEffect
        val (token, seriesPayload) = pending
        showSplashOverlay = false
        viewModel.handleNotificationSeriesTap(
            seriesId = seriesPayload.first,
            contentItem = seriesPayload.second
        )
        onNotificationSeriesHandled(token)
    }

    val isTvDevice = remember(context) { isTelevisionDevice(context) }

    // TV modunda yerel ağda NSD ("_falcontv._tcp.") + port 8989 HTTP Cast alıcısı yayınla
    val tvCastAdvertiser = remember(context, isTvDevice) {
        if (isTvDevice) {
            FalconCastTvAdvertiser(
                context = context,
                onCastPlaybackReceived = { payload ->
                    viewModel.playIncomingCastPayload(payload)
                }
            )
        } else {
            null
        }
    }

    DisposableEffect(tvCastAdvertiser, lifecycleOwner) {
        val advertiser = tvCastAdvertiser
        if (advertiser == null) {
            onDispose {}
        } else {
            if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) {
                advertiser.start()
            }
            val observer = LifecycleEventObserver { _, event ->
                when (event) {
                    Lifecycle.Event.ON_START -> advertiser.start()
                    Lifecycle.Event.ON_STOP -> advertiser.stop()
                    else -> Unit
                }
            }
            lifecycleOwner.lifecycle.addObserver(observer)
            onDispose {
                lifecycleOwner.lifecycle.removeObserver(observer)
                advertiser.stop()
            }
        }
    }

    LaunchedEffect(lastCastReceivedNotice) {
        val notice = lastCastReceivedNotice ?: return@LaunchedEffect
        showSplashOverlay = false
        runCatching {
            Toast.makeText(context, notice.second, Toast.LENGTH_SHORT).show()
        }
    }

    ForceHideImeOnPauseEffect()

    LaunchedEffect(showSplashOverlay, hasNotificationPermission, isTvDevice) {
        if (!isTvDevice &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !showSplashOverlay &&
            !hasNotificationPermission &&
            !hasPromptedNotificationPermission &&
            !viewModel.hasPromptedNotificationPermission()
        ) {
            hasPromptedNotificationPermission = true
            viewModel.markNotificationPermissionPrompted()
            runCatching {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    val currentPlaying = playingMedia
    val isExtracting = isExtractingStream || sniffingPageUrl != null || cloudflareUrlToResolve != null

    LaunchedEffect(currentPlaying, playingWebPage) {
        if ((currentPlaying != null || playingWebPage != null) && activeTrailerYoutubeId != null) {
            activeTrailerYoutubeId = null
        }
    }

    // Kullanıcının Ayarlar -> Ekran Yönü tercihini (Dikey / Yatay / Otomatik) gerçek zamanlı uygula
    // Oynatıcı açıkken ekran yönü kontrolünü VideoPlayerScreen / WebPlayerScreen yönetir.
    // TV ve Fire TV Stick cihazlarda ekran yönü hiçbir zaman dikeye (PORTRAIT) zorlanmaz.
    val isPlayerOpen = currentPlaying != null || playingWebPage != null || activeTrailerYoutubeId != null
    LaunchedEffect(appSettings.orientationMode, isPlayerOpen, isTvDevice) {
        if (isPlayerOpen) return@LaunchedEffect
        val hostActivity = context as? Activity ?: return@LaunchedEffect
        val targetOrientation = if (isTvDevice) {
            ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        } else {
            when (appSettings.orientationMode) {
                AppOrientationMode.PORTRAIT -> ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                AppOrientationMode.LANDSCAPE -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                AppOrientationMode.AUTO -> ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            }
        }
        if (hostActivity.requestedOrientation != targetOrientation) {
            hostActivity.requestedOrientation = targetOrientation
        }
    }

    // BackHandler for Exit Confirmation on Main Screen
    val isOverlayActive = currentPlaying != null ||
            playingWebPage != null ||
            activeTrailerYoutubeId != null ||
            selectedContentDetail != null ||
            isLoadingDetail ||
            isProviderManagerVisible ||
            isSourceDialogVisible ||
            accountDialogMode != null ||
            showM3uManagerSheet ||
            playbackSettingsSection != null ||
            appSettingsSection != null ||
            isUpdateDialogVisible ||
            isExtracting

    FalcontvTheme(themeMode = appSettings.themeMode) {
        ProvideFalconStrings(language = appSettings.language) {
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = MaterialTheme.colorScheme.background
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                BackHandler(enabled = !isOverlayActive) {
                    if (!viewModel.isAtHomeRoot()) {
                        viewModel.resetToHomeRoot()
                    } else {
                        showExitDialog = true
                    }
                }

                if (isExtracting) {
                    BackHandler(enabled = true) {
                        viewModel.cancelExtraction()
                        if (cloudflareUrlToResolve != null) viewModel.dismissCloudflareDialog()
                    }
                } else if (isLoadingDetail && selectedContentDetail == null) {
                    BackHandler(enabled = true) {
                        viewModel.dismissContentDetail()
                    }
                }

                if (currentPlaying != null) {
                    val adjacentEpisodes = remember(currentPlaying, selectedContentDetail) {
                        viewModel.findAdjacentEpisodesForCurrentPlayback()
                    }
                    val isSeriesPlayback = remember(currentPlaying, selectedContentDetail, adjacentEpisodes) {
                        viewModel.isCurrentPlaybackSeries() ||
                            adjacentEpisodes.previous != null ||
                            adjacentEpisodes.next != null
                    }

                    val subtitleSearchContext = remember(
                        currentPlaying.id,
                        currentPlaying.title,
                        selectedContentDetail?.title,
                        selectedContentDetail?.originalTitle
                    ) {
                        viewModel.buildSubtitleSearchContextForCurrentPlayback()
                    }

                    val liveTvFavoriteKeySet = remember(favoriteItems) {
                        buildSet(favoriteItems.size * 2) {
                            for (fav in favoriteItems) {
                                add(WatchProgressHelper.extractContentKey(fav.detailUrl))
                                add(DiscoveryCatalogs.liveTvFavoriteKey(fav.detailUrl))
                            }
                        }
                    }
                    val isLiveTvPlayback = activeLiveTvChannelId != null
                    val orderedPlayerLiveChannels = remember(liveTvChannels, liveTvFavoriteKeySet, isLiveTvPlayback) {
                        if (!isLiveTvPlayback) {
                            emptyList()
                        } else {
                            DiscoveryCatalogs.orderLiveTvChannelsFavoritesFirst(
                                channels = liveTvChannels,
                                favoriteKeySet = liveTvFavoriteKeySet
                            )
                        }
                    }

                    val pausedContentInfo = remember(currentPlaying, selectedContentDetail, isLiveTvPlayback) {
                        if (isLiveTvPlayback) null else viewModel.buildPausedContentInfoForCurrentPlayback()
                    }

                    // Native Direct ExoPlayer Mode ONLY
                    VideoPlayerScreen(
                        mediaItem = currentPlaying,
                        resolvedStreamUrl = currentPlaying.streamUrl,
                        isSwitchingSource = isSwitchingSource || isExtractingStream,
                        loadingStage = playerLoadingStage,
                        playbackSettings = playbackSettings,
                        onAspectRatioChanged = { ratio -> viewModel.setVideoAspectRatio(ratio) },
                        onSubtitlePositionChanged = { pos -> viewModel.setSubtitlePosition(pos) },
                        appOrientationMode = appSettings.orientationMode,
                        isSeries = isSeriesPlayback,
                        hasPreviousEpisode = adjacentEpisodes.previous != null,
                        hasNextEpisode = adjacentEpisodes.next != null,
                        pausedContentInfo = pausedContentInfo,
                        contentLogoUrl = if (isLiveTvPlayback) null else selectedContentDetail?.logoUrl,
                        isLiveTv = isLiveTvPlayback,
                        liveTvChannels = orderedPlayerLiveChannels,
                        activeLiveTvChannelId = activeLiveTvChannelId,
                        liveTvFavoriteKeySet = liveTvFavoriteKeySet,
                        onSelectLiveTvChannel = { channel ->
                            viewModel.playLiveTvChannel(channel)
                        },
                        onPlayPreviousLiveChannel = {
                            viewModel.playAdjacentLiveTvChannel(-1)
                        },
                        onPlayNextLiveChannel = {
                            viewModel.playAdjacentLiveTvChannel(1)
                        },
                        pendingQualityUpgrade = pendingQualityUpgrade,
                        onPlayPreviousEpisode = { viewModel.playPreviousEpisodeIfAvailable() },
                        onPlayNextEpisode = { viewModel.playNextEpisodeIfAvailable() },
                        onSwitchSource = { option, currentPosMs ->
                            viewModel.switchStreamSource(option, currentPosMs)
                        },
                        onPlaybackErrorRecovery = { failedMedia, currentPosMs, httpStatusCode, isTimeout, onStatusBanner ->
                            viewModel.recoverFromPlaybackError(
                                failedMedia = failedMedia,
                                resumePositionMs = currentPosMs,
                                httpStatusCode = httpStatusCode,
                                isTimeout = isTimeout,
                                onStatusBanner = onStatusBanner
                            )
                        },
                        onVideoQualityDetected = { width, height, maxAvailableTrackTier, activeAudioLabel ->
                            viewModel.onPlayerVideoQualityDetected(
                                width = width,
                                height = height,
                                maxAvailableTrackTier = maxAvailableTrackTier,
                                activeAudioLabel = activeAudioLabel
                            )
                        },
                        onPlaybackTelemetry = { positionMs, durationMs, activeAudioLabel ->
                            viewModel.onPlayerPlaybackTelemetry(
                                positionMs = positionMs,
                                durationMs = durationMs,
                                activeAudioLabel = activeAudioLabel
                            )
                        },
                        onManualQualitySelected = { isManual ->
                            viewModel.onPlayerManualQualitySelected(isManual)
                        },
                        onSeamlessQualityUpgradeApplied = { upgraded ->
                            viewModel.onSeamlessQualityUpgradeApplied(upgraded)
                        },
                        onSeamlessQualityUpgradeFailed = { failedUpgrade ->
                            viewModel.onSeamlessQualityUpgradeFailed(failedUpgrade)
                        },
                        onQualityUpgradeRollback = { previousMedia, failedUpgrade, resumePositionMs ->
                            viewModel.onQualityUpgradeRollback(
                                previousMedia = previousMedia,
                                failedUpgrade = failedUpgrade,
                                resumePositionMs = resumePositionMs
                            )
                        },
                        onQualityUpgradePromptDismissed = {
                            viewModel.onQualityUpgradePromptDismissed()
                        },
                        subtitleSearchContext = subtitleSearchContext,
                        onSearchExternalSubtitles = { query, language, season, episode ->
                            viewModel.searchExternalSubtitles(query, language, season, episode)
                        },
                        onAttachExternalSubtitleResult = { result, currentPosMs ->
                            viewModel.attachExternalSubtitleFromResult(result, currentPosMs)
                        },
                        onAttachExternalSubtitleUrl = { url, language, currentPosMs ->
                            viewModel.attachExternalSubtitleFromUrl(url, language, currentPosMs)
                        },
                        onAttachExternalSubtitleUri = { uri, fileName, language, currentPosMs ->
                            viewModel.attachExternalSubtitleFromUri(uri, fileName, language, currentPosMs)
                        },
                        onProgressUpdate = { posMs, durMs ->
                            viewModel.onPlaybackProgress(posMs, durMs)
                        },
                        remoteCastSeekRequest = remoteCastSeekRequest,
                        onBuildCastPayload = { streamUrl, posMs, durMs ->
                            viewModel.buildCastPayloadForCurrentPlayback(streamUrl, posMs, durMs)
                        },
                        onBack = { viewModel.dismissPlayer() }
                    )
    } else if (playingWebPage != null) {
        WebPlayerScreen(
            title = playingWebPage!!.first,
            webUrl = playingWebPage!!.second,
            appOrientationMode = appSettings.orientationMode,
            onBack = { viewModel.dismissWebPlayer() }
        )
    } else {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .focusProperties {
                    if (selectedContentDetail != null) {
                        canFocus = false
                    }
                }
        ) {
            HomeScreen(
                catalogState = catalogState,
                activeProvider = activeProvider,
                searchQuery = searchQuery,
                favoriteItems = favoriteItems,
                continueWatchingItems = continueWatchingItems,
                isLoadingDetail = isLoadingDetail,
                isExtractingStream = (selectedContentDetail == null) && (isExtractingStream || sniffingPageUrl != null),
                streamExtractError = if (selectedContentDetail == null) streamExtractError else null,
                onOpenProviderManager = { viewModel.showProviderManager(true) },
                onOpenSourceDialog = { viewModel.showSourceDialog(true) },
                onRefresh = { viewModel.fetchCatalogForActiveProvider() },
                onSearchQueryChanged = { query -> viewModel.searchActiveProvider(query) },
                onContentItemSelected = { item ->
                    if (searchQuery.trim().length >= 2) {
                        viewModel.commitSearchToHistory(searchQuery)
                    }
                    viewModel.openContentDetail(item)
                },
                onToggleFavorite = { item -> viewModel.toggleFavorite(item) },
                onResumeWatchProgress = { progress -> viewModel.resumeWatchProgress(progress) },
                onRemoveContinueWatching = { progress -> viewModel.removeContinueWatchingItem(progress) },
                onClearError = { viewModel.clearStreamError() },
                isSplashVisible = showSplashOverlay,
                viewModel = viewModel
            )
        }
    }

    if (currentPlaying == null && playingWebPage == null) {
        cloudflareUrlToResolve?.let { cfUrl ->
            CloudflareDialog(
                url = cfUrl,
                onResolved = { cookie, ua, html -> viewModel.onCloudflareResolved(cookie, ua, html) },
                onDismiss = { viewModel.dismissCloudflareDialog() }
            )
        }

        // Active Window-Attached Network Sniffer for Cloudflare/JS Protected Videos
        sniffingPageUrl?.let { pageUrl ->
            AttachedSnifferWebView(
                pageUrl = pageUrl,
                onStreamDetected = { streamUrl, cookie ->
                    viewModel.onStreamDetectedBySniffer(streamUrl, cookie)
                }
            )
        }

        // Provider / Extension Manager Sheet
        if (isProviderManagerVisible) {
            ProviderManagerSheet(
                providers = providers,
                activeProvider = activeProvider,
                deletedCount = viewModel.getDeletedProvidersCount(),
                resolveDisplayHost = { provider -> viewModel.resolveProviderDisplayHost(provider) },
                resolveFullUrl = { provider -> viewModel.resolveProviderFullUrl(provider) },
                hasDomainOverride = { provider -> viewModel.hasProviderDomainOverride(provider) },
                onSelectAllProviders = { viewModel.clearActiveProvider() },
                onSelectProvider = { provider -> viewModel.selectProvider(provider) },
                onToggleEnabled = { provider, enabled -> viewModel.setProviderEnabled(provider, enabled) },
                onUpdateDomain = { provider, input, newName ->
                    viewModel.updateProviderDomain(provider, input, newName)
                },
                onResetDomain = { provider -> viewModel.resetProviderDomain(provider) },
                onAddCustomSite = { name, url -> viewModel.addCustomSiteProvider(name, url) },
                onDeleteCustomSite = { provider -> viewModel.removeCustomSiteProvider(provider) },
                onRestoreDeletedSites = { viewModel.restoreDeletedSiteProviders() },
                onDismiss = { viewModel.showProviderManager(false) },
                onOpenSourceSettings = { viewModel.showSourceDialog(true) }
            )
        }

        // Detail & Episode Full Screen
        if (selectedContentDetail != null) {
            BackHandler(enabled = activeTrailerYoutubeId == null) {
                viewModel.dismissContentDetail()
            }
            val selectedDetailKey = WatchProgressHelper.extractContentKey(selectedContentDetailUrl)
            val isDetailSaved = remember(savedItems, selectedContentDetailUrl, selectedDetailKey) {
                savedItems.any { item ->
                    item.detailUrl == selectedContentDetailUrl ||
                        (selectedDetailKey.isNotBlank() &&
                            WatchProgressHelper.extractContentKey(item.detailUrl) == selectedDetailKey)
                }
            }
            val isDetailFavorite = remember(favoriteItems, selectedContentDetailUrl, selectedDetailKey) {
                favoriteItems.any { fav ->
                    fav.detailUrl == selectedContentDetailUrl ||
                        (selectedDetailKey.isNotBlank() &&
                            WatchProgressHelper.extractContentKey(fav.detailUrl) == selectedDetailKey)
                }
            }
            val isDetailDownloaded = remember(downloadedItems, selectedContentDetailUrl, selectedDetailKey) {
                downloadedItems.any { dl ->
                    dl.detailUrl == selectedContentDetailUrl ||
                        (selectedDetailKey.isNotBlank() &&
                            WatchProgressHelper.extractContentKey(dl.episodeUrl, dl.detailUrl) == selectedDetailKey)
                }
            }
            val currentDetail = selectedContentDetail!!
            val isDetailHidden = remember(hiddenItems, selectedContentDetailUrl, currentDetail.title, currentDetail.year) {
                HiddenContentHelper.isHidden(
                    detailUrl = selectedContentDetailUrl,
                    title = currentDetail.title,
                    year = currentDetail.year,
                    hiddenItems = hiddenItems
                )
            }
            val filteredDetail = remember(currentDetail, hiddenItems) {
                if (hiddenItems.isEmpty() || currentDetail.similarItems.isEmpty()) {
                    currentDetail
                } else {
                    currentDetail.copy(
                        similarItems = HiddenContentHelper.filterVisibleItems(
                            currentDetail.similarItems,
                            hiddenItems
                        )
                    )
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .focusProperties {
                        if (activeTrailerYoutubeId != null) {
                            canFocus = false
                        }
                    }
            ) {
                ContentDetailScreen(
                    detail = filteredDetail,
                    onPlayEpisode = { episode -> viewModel.playEpisode(episode, startFromBeginning = false) },
                    onPlayFromBeginning = { episode -> viewModel.playEpisode(episode, startFromBeginning = true) },
                    watchProgressByEpisodeKey = watchProgressByEpisodeKey,
                    onDismiss = { viewModel.dismissContentDetail() },
                    onSelectSimilarContent = { contentItem -> viewModel.openContentDetail(contentItem) },
                    onLoadActorCredits = { actor -> viewModel.loadActorFilmography(actor) },
                    isSaved = isDetailSaved,
                    onToggleSaved = { viewModel.toggleSelectedContentSaved() },
                    isFavorite = isDetailFavorite,
                    onToggleFavorite = { viewModel.toggleSelectedContentFavorite() },
                    isDownloaded = isDetailDownloaded,
                    onDownload = { viewModel.downloadSelectedContent() },
                    isHidden = isDetailHidden,
                    onToggleHidden = { viewModel.toggleSelectedContentHidden() },
                    onPlayTrailerInApp = { youtubeId ->
                        activeTrailerYoutubeId = youtubeId
                    },
                    isExtractingStream = isExtractingStream || sniffingPageUrl != null,
                    streamExtractError = streamExtractError,
                    onClearStreamError = { viewModel.clearStreamError() }
                )
            }
        }

        // Source Repository Configuration Dialog (4.a İçerik Girme İşlemi)
        if (isSourceDialogVisible) {
            SourceDialog(
                currentUrl = viewModel.getSavedSourceUrl(),
                savedRepos = savedRepositories,
                onDismiss = { viewModel.showSourceDialog(false) },
                onSelectRepo = { repo -> viewModel.loadRepo(repo.url) },
                onAddRepo = { title, url -> viewModel.addRepository(title, url) },
                onDeleteRepo = { repoId -> viewModel.deleteRepository(repoId) }
            )
        }

        // Account Sheet (1. Hesap: Mail ile giriş / Eşleştirme kodu / Eşleştirilmiş Cihazlar)
        accountDialogMode?.let { mode ->
            AccountSheet(
                account = userAccount,
                pairedDevices = pairedDevices,
                syncStatus = syncStatus,
                localPairingCode = localPairingCode,
                localSyncAddress = localSyncAddress,
                initialMode = mode,
                onRegeneratePairingCode = { viewModel.regenerateLocalPairingCode() },
                onSignInWithEmail = { email, password, displayName, cloudUrl, manualPeer, onDone ->
                    viewModel.signInWithEmailAsync(
                        email = email,
                        password = password,
                        displayName = displayName,
                        cloudSyncUrl = cloudUrl,
                        manualPeerAddress = manualPeer,
                        onResult = onDone
                    )
                },
                onSignInWithPairingCode = { code, deviceName, cloudUrl, manualPeer, onDone ->
                    viewModel.signInWithPairingCodeAsync(
                        rawCode = code,
                        deviceName = deviceName,
                        cloudSyncUrl = cloudUrl,
                        manualPeerAddress = manualPeer,
                        onResult = onDone
                    )
                },
                onSyncNow = { manualPeer, onDone ->
                    viewModel.syncAccountNow(manualPeerAddress = manualPeer, onResult = onDone)
                },
                onSaveCloudSyncUrl = { url, onDone ->
                    viewModel.saveCloudSyncUrl(url, onDone)
                },
                onRemovePairedDevice = { deviceId ->
                    viewModel.removePairedDevice(deviceId)
                },
                onSignOut = { viewModel.signOutAccount() },
                onDismiss = { viewModel.showAccountDialog(null) }
            )
        }

        // Kişisel M3U / M3U8 Canlı TV Liste Yöneticisi
        if (showM3uManagerSheet) {
            M3uPlaylistManagerSheet(
                playlists = userM3uPlaylists,
                isLoading = isLoadingM3uPlaylist,
                onAddFromUrl = { name, url, onDone ->
                    viewModel.addM3uPlaylistFromUrl(name, url, onDone)
                },
                onAddFromUri = { name, uri, fallbackFileName, onDone ->
                    viewModel.addM3uPlaylistFromUri(name, uri, fallbackFileName, onDone)
                },
                onAddFromContent = { name, content, onDone ->
                    viewModel.addM3uPlaylistFromContent(name, content, onDone)
                },
                onRefreshPlaylist = { id, onDone ->
                    viewModel.refreshM3uPlaylist(id, onDone)
                },
                onToggleEnabled = { id, enabled ->
                    viewModel.toggleM3uPlaylistEnabled(id, enabled)
                },
                onDeletePlaylist = { id ->
                    viewModel.removeM3uPlaylist(id)
                },
                onDismiss = { viewModel.setShowM3uManagerSheet(false) }
            )
        }

        // Playback Settings Sheet (3. Oynatma)
        playbackSettingsSection?.let { focus ->
            PlaybackSettingsSheet(
                settings = playbackSettings,
                focusSection = focus,
                onSourceSelectionModeChange = { viewModel.setSourceSelectionMode(it) },
                onAutoPlayNextChange = { viewModel.setAutoPlayNextEpisode(it) },
                onSkipIntrosCreditsChange = { viewModel.setSkipIntrosAndCredits(it) },
                onVideoQualityChange = { viewModel.setVideoQualityPreference(it) },
                onAudioLanguageChange = { viewModel.setPreferredAudioLanguage(it) },
                onSubtitleLanguageChange = { viewModel.setPreferredSubtitleLanguage(it) },
                onSubtitleTextSizeScaleChange = { viewModel.setSubtitleTextSizeScale(it) },
                onSubtitleFontFamilyChange = { viewModel.setSubtitleFontFamily(it) },
                onSubtitleBoldChange = { viewModel.setSubtitleBold(it) },
                onSubtitleTextColorHexChange = { viewModel.setSubtitleTextColorHex(it) },
                onSubtitleBackgroundStyleChange = { viewModel.setSubtitleBackgroundStyle(it) },
                onSubtitleEdgeStyleChange = { viewModel.setSubtitleEdgeStyle(it) },
                onResetSubtitleStyle = { viewModel.resetSubtitleStyle() },
                onDismiss = { viewModel.showPlaybackSettingsDialog(null) }
            )
        }

        // App Settings Sheet (5. Ayarlar: Tema / Uygulama Dili / Ekran Yönü / Açılış Animasyonu / Güncelleme)
        appSettingsSection?.let { focus ->
            AppSettingsSheet(
                settings = appSettings,
                focusSection = focus,
                updateState = appUpdateState,
                notificationsEnabled = hasNotificationPermission,
                onThemeModeChange = { viewModel.setAppThemeMode(it) },
                onLanguageChange = { viewModel.setAppLanguage(it) },
                onOrientationModeChange = { viewModel.setAppOrientationMode(it) },
                onShowSplashAnimationChange = { viewModel.setShowSplashAnimation(it) },
                onPlayIntroSoundChange = { viewModel.setPlayIntroSound(it) },
                onAutoCheckUpdatesChange = { enabled ->
                    viewModel.setAutoCheckUpdates(enabled)
                    if (!isTvDevice &&
                        enabled &&
                        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                        !hasNotificationPermission
                    ) {
                        runCatching {
                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    }
                },
                onRequestNotificationPermission = {
                    val hostActivity = context as? Activity
                    val canShowRuntimePrompt = !isTvDevice &&
                        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                        hostActivity != null &&
                        (
                            !hasPromptedNotificationPermission ||
                                ActivityCompat.shouldShowRequestPermissionRationale(
                                    hostActivity,
                                    Manifest.permission.POST_NOTIFICATIONS
                                )
                            )
                    if (canShowRuntimePrompt) {
                        hasPromptedNotificationPermission = true
                        runCatching {
                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    } else {
                        val launchedNotificationSettings = runCatching {
                            context.startActivity(
                                UpdateNotificationHelper.buildAppNotificationSettingsIntent(context)
                            )
                        }.isSuccess
                        if (!launchedNotificationSettings) {
                            val openedAppDetails = runCatching {
                                context.startActivity(
                                    Intent(
                                        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                        Uri.parse("package:${context.packageName}")
                                    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                )
                            }.isSuccess
                            if (!openedAppDetails) {
                                runCatching {
                                    context.startActivity(
                                        Intent(Settings.ACTION_SETTINGS)
                                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    )
                                }
                            }
                        }
                    }
                },
                onUpdateFeedUrlSave = { viewModel.setUpdateFeedUrl(it) },
                onResetUpdateFeedUrl = { viewModel.resetUpdateFeedUrl() },
                onCheckForUpdates = { viewModel.checkForAppUpdates(manual = true) },
                onOpenUpdateDialog = { viewModel.openUpdateDialog() },
                onDismiss = { viewModel.showAppSettingsDialog(null) }
            )
        }

        // In-App OTA Update Dialog (GitHub Releases / Custom JSON)
        if (isUpdateDialogVisible) {
            AppUpdateDialog(
                updateState = appUpdateState,
                onStartDownload = { viewModel.startAppUpdateDownload() },
                onCancelDownload = { viewModel.cancelAppUpdateDownload() },
                onInstallNow = { viewModel.installDownloadedUpdate() },
                onOpenPermissionSettings = { viewModel.openInstallPermissionSettings() },
                onRetryCheck = { viewModel.checkForAppUpdates(manual = true) },
                onDismiss = { remindLater -> viewModel.dismissAppUpdateDialog(remindLater) }
            )
        }

        providerPlaybackOptions?.let { options ->
            val firstOptionFocusRequester = remember { FocusRequester() }
            LaunchedEffect(options.size) {
                delay(80L)
                firstOptionFocusRequester.safeRequestFocus()
            }
            AlertDialog(
                onDismissRequest = { viewModel.dismissProviderPlaybackOptions() },
                title = { Text("Oynatma Kaynağı Seç") },
                text = {
                    androidx.compose.foundation.lazy.LazyColumn {
                        items(options.size) { index ->
                            val option = options[index]
                            TextButton(
                                onClick = { viewModel.playFromProvider(option) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .then(
                                        if (index == 0) Modifier.focusRequester(firstOptionFocusRequester)
                                        else Modifier
                                    )
                                    .tvFocusHighlight(shape = RoundedCornerShape(10.dp))
                            ) {
                                Text(option.providerName, modifier = Modifier.weight(1f))
                                Text("Oynat")
                            }
                        }
                    }
                },
                confirmButton = {},
                dismissButton = {
                    TextButton(
                        onClick = { viewModel.dismissProviderPlaybackOptions() },
                        modifier = Modifier.tvFocusHighlight(shape = RoundedCornerShape(10.dp))
                    ) {
                        Text("Kapat")
                    }
                }
            )
        }

        // App Exit Confirmation Dialog
        if (showExitDialog) {
            val activity = (context as? Activity)
            val cancelFocusRequester = remember { FocusRequester() }
            LaunchedEffect(Unit) {
                delay(80L)
                cancelFocusRequester.safeRequestFocus()
            }
            AlertDialog(
                onDismissRequest = { showExitDialog = false },
                title = { Text("Uygulamadan Çıkış") },
                text = { Text("Falcon TV uygulamasından çıkmak istediğinize emin misiniz?") },
                confirmButton = {
                    Button(
                        onClick = {
                            showExitDialog = false
                            activity?.finish()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                        modifier = Modifier.tvFocusHighlight(shape = RoundedCornerShape(12.dp))
                    ) {
                        Text("Çık")
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = { showExitDialog = false },
                        modifier = Modifier
                            .focusRequester(cancelFocusRequester)
                            .tvFocusHighlight(shape = RoundedCornerShape(12.dp))
                    ) {
                        Text("İptal")
                    }
                },
                shape = RoundedCornerShape(16.dp)
            )
        }
    }

                    activeTrailerYoutubeId?.let { trailerYoutubeId ->
                        FullScreenTrailerOverlay(
                            youtubeId = trailerYoutubeId,
                            isTv = isTvDevice,
                            onOpenInYouTube = {
                                openYouTubeVideoDirectly(context, trailerYoutubeId)
                            },
                            onClose = {
                                activeTrailerYoutubeId = null
                            }
                        )
                    }

                    androidx.compose.animation.AnimatedVisibility(
                        visible = showSplashOverlay,
                        exit = androidx.compose.animation.fadeOut(animationSpec = androidx.compose.animation.core.tween(500)) +
                               androidx.compose.animation.scaleOut(targetScale = 1.1f, animationSpec = androidx.compose.animation.core.tween(500))
                    ) {
                        com.example.falcontv.ui.screens.IntroScreen(
                            playIntroSound = appSettings.playIntroSound ?: isTvDevice,
                            onIntroFinished = { showSplashOverlay = false }
                        )
                    }
                }
            }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun FullScreenTrailerOverlay(
    youtubeId: String,
    isTv: Boolean,
    onOpenInYouTube: () -> Unit,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val cleanId = remember(youtubeId) {
        extractYouTubeId(youtubeId) ?: youtubeId.trim()
    }
    val embedUrl = remember(cleanId) {
        "https://www.youtube.com/embed/$cleanId?autoplay=1&rel=0&playsinline=1&fs=1"
    }
    val openYouTubeFocusRequester = remember { FocusRequester() }
    var webViewRef by remember(cleanId) { mutableStateOf<WebView?>(null) }

    BackHandler(enabled = true) {
        onClose()
    }

    DisposableEffect(Unit) {
        val window = (context as? Activity)?.window
        window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    DisposableEffect(cleanId) {
        onDispose {
            webViewRef?.let { webView ->
                runCatching {
                    webView.onPause()
                    webView.stopLoading()
                    webView.loadUrl("about:blank")
                    webView.clearHistory()
                    webView.removeAllViews()
                    webView.destroy()
                }
            }
            webViewRef = null
        }
    }

    LaunchedEffect(cleanId, isTv) {
        if (isTv) {
            delay(150L)
            openYouTubeFocusRequester.safeRequestFocus()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .zIndex(50f)
            .background(Color.Black)
    ) {
        key(cleanId) {
            AndroidView(
                factory = { viewContext ->
                    WebView(viewContext).apply {
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                        setBackgroundColor(android.graphics.Color.BLACK)
                        setLayerType(View.LAYER_TYPE_HARDWARE, null)
                        isVerticalScrollBarEnabled = false
                        isHorizontalScrollBarEnabled = false
                        if (isTv) {
                            isFocusable = false
                            isFocusableInTouchMode = false
                        }
                        settings.apply {
                            javaScriptEnabled = true
                            domStorageEnabled = true
                            mediaPlaybackRequiresUserGesture = false
                            loadWithOverviewMode = true
                            useWideViewPort = true
                            setSupportZoom(false)
                            mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
                        }
                        webChromeClient = WebChromeClient()
                        webViewClient = object : WebViewClient() {
                            override fun shouldOverrideUrlLoading(
                                view: WebView?,
                                request: WebResourceRequest?
                            ): Boolean {
                                val targetUrl = request?.url?.toString().orEmpty()
                                val isAllowedEmbed = targetUrl.startsWith("https://www.youtube.com/embed/") ||
                                    targetUrl.startsWith("https://www.youtube-nocookie.com/embed/") ||
                                    targetUrl.startsWith("https://m.youtube.com/embed/") ||
                                    targetUrl.startsWith("about:")
                                return !isAllowedEmbed
                            }
                        }
                        setOnKeyListener { _, keyCode, event ->
                            if (keyCode == KeyEvent.KEYCODE_BACK && event.action == KeyEvent.ACTION_UP) {
                                onClose()
                                true
                            } else {
                                false
                            }
                        }
                        loadUrl(
                            embedUrl,
                            mapOf(
                                "Referer" to "https://www.youtube.com/",
                                "Origin" to "https://www.youtube.com"
                            )
                        )
                        webViewRef = this
                    }
                },
                update = { webView ->
                    if (isTv) {
                        webView.isFocusable = false
                        webView.isFocusableInTouchMode = false
                    }
                    webViewRef = webView
                },
                modifier = Modifier
                    .fillMaxSize()
                    .focusProperties {
                        if (isTv) {
                            canFocus = false
                        }
                    }
            )
        }

        Surface(
            onClick = onOpenInYouTube,
            shape = RoundedCornerShape(20.dp),
            color = Color.Black.copy(alpha = 0.72f),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .zIndex(60f)
                .tvSafeOverscanPadding(isTv = isTv, horizontal = 14.dp, vertical = 10.dp)
                .statusBarsPadding()
                .padding(16.dp)
                .focusRequester(openYouTubeFocusRequester)
                .tvFocusHighlight(
                    shape = RoundedCornerShape(20.dp),
                    borderColor = Color(0xFFFF4E4E),
                    borderWidth = 2.dp,
                    scaleOnFocus = 1.06f
                )
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                    contentDescription = "YouTube'da Aç",
                    tint = Color(0xFFFF4E4E),
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "YouTube'da Aç",
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}
