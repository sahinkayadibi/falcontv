package com.example.falcontv

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.ActivityInfo
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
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
import com.example.falcontv.ui.screens.ContentDetailLoadingScreen
import com.example.falcontv.ui.screens.ContentDetailScreen
import com.example.falcontv.ui.screens.ForceHideImeOnPauseEffect
import com.example.falcontv.ui.screens.HomeScreen
import com.example.falcontv.ui.screens.IntroScreen
import com.example.falcontv.ui.screens.LiveTvEpgManagerSheet
import com.example.falcontv.ui.screens.M3uPlaylistManagerSheet
import com.example.falcontv.ui.screens.PlaybackSettingsSheet
import com.example.falcontv.ui.screens.SelectiveRestoreLiveTvSheet
import com.example.falcontv.ui.screens.ProfilePersonalizationDialog
import com.example.falcontv.ui.screens.ProviderManagerSheet
import com.example.falcontv.ui.screens.SourceDialog
import com.example.falcontv.ui.screens.VoiceAssistantSheet
import com.example.falcontv.ui.screens.hideSoftKeyboardForcefully
import com.example.falcontv.ui.screens.isTelevisionDevice
import com.example.falcontv.ui.screens.safeRequestFocus
import com.example.falcontv.ui.screens.tvFocusHighlight
import com.example.falcontv.ui.theme.FalcontvTheme
import androidx.activity.viewModels
import com.example.falcontv.ui.theme.ProvideFalconStrings
import com.example.falcontv.ui.viewmodel.MainViewModel
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        UpdateNotificationHelper.ensureNotificationChannel(this)
        NewEpisodeNotificationHelper.ensureNotificationChannel(this)
        FalconBackgroundWorker.schedule(this)
        
        handleLaunchIntent(intent)
        
        setContent {
            FalconTvApp(
                viewModel = viewModel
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
        viewModel.cancelDetailSourcePreScan(clearState = false)
        super.onStop()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleLaunchIntent(intent)
    }

    private fun handleLaunchIntent(intent: Intent?) {
        if (intent == null) return
        
        val isUpdateCheck = intent.getBooleanExtra(UpdateNotificationHelper.EXTRA_OPEN_UPDATE_CHECK, false)
        val isBgWorkerUpdate = intent.getBooleanExtra(FalconBackgroundWorker.EXTRA_OPEN_UPDATE, false)
        if (isUpdateCheck || isBgWorkerUpdate) {
            intent.removeExtra(UpdateNotificationHelper.EXTRA_OPEN_UPDATE_CHECK)
            intent.removeExtra(FalconBackgroundWorker.EXTRA_OPEN_UPDATE)
            viewModel.handleNotificationUpdateTap()
        }

        val isBgWorkerContent = intent.getBooleanExtra(FalconBackgroundWorker.EXTRA_OPEN_CONTENT, false)
        if (isBgWorkerContent) {
            intent.removeExtra(FalconBackgroundWorker.EXTRA_OPEN_CONTENT)
        }

        NewEpisodeNotificationHelper.consumeSeriesLaunchFromIntent(intent)?.let { launched ->
            viewModel.handleNotificationSeriesTap(
                seriesId = launched.first,
                contentItem = launched.second
            )
        }
    }
}

@Composable
fun FalconTvApp(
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
    val detailLoadingPreview by viewModel.detailLoadingPreview.collectAsState()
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
    val profilesState by viewModel.profilesState.collectAsState()
    val isProfileDialogVisible by viewModel.isProfileDialogVisible.collectAsState()
    val kidsContentBlockedNotice by viewModel.kidsContentBlockedNotice.collectAsState()
    val pairedDevices by viewModel.pairedDevices.collectAsState()
    val syncStatus by viewModel.syncStatus.collectAsState()
    val localPairingCode by viewModel.localPairingCode.collectAsState()
    val localSyncAddress by viewModel.localSyncAddress.collectAsState()
    val playbackSettings by viewModel.playbackSettings.collectAsState()
    val appSettings by viewModel.appSettings.collectAsState()
    val voiceAssistantSettings by viewModel.voiceAssistantSettings.collectAsState()
    val voiceUiState by viewModel.voiceUiState.collectAsState()
    val voiceListenNonce by viewModel.voiceListenNonce.collectAsState()
    val voicePlayerControlEvent by viewModel.voicePlayerControlEvent.collectAsState()
    val omdbApiKey by viewModel.omdbApiKey.collectAsState()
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
    val epgSources by viewModel.epgSources.collectAsState()
    val liveTvEpgMap by viewModel.liveTvEpgMap.collectAsState()
    val isLoadingEpg by viewModel.isLoadingEpg.collectAsState()
    val showEpgManagerSheet by viewModel.showEpgManagerSheet.collectAsState()
    val showSelectiveRestoreLiveTvSheet by viewModel.showSelectiveRestoreLiveTvSheet.collectAsState()
    val hiddenLiveTvChannels by viewModel.hiddenLiveTvChannels.collectAsState()
    val liveTvFolderRenameMap by viewModel.liveTvFolderRenameMap.collectAsState()
    val liveTvChannels by viewModel.liveTvChannels.collectAsState()
    val activeLiveTvChannelId by viewModel.activeLiveTvChannelId.collectAsState()
    val currentPlayingEpisodeUrl by viewModel.currentPlayingEpisodeUrl.collectAsState()
    val remoteCastSeekRequest by viewModel.remoteCastSeekRequest.collectAsState()
    val lastCastReceivedNotice by viewModel.lastCastReceivedNotice.collectAsState()

    var showExitDialog by remember { mutableStateOf(false) }

    var showSplashOverlay by rememberSaveable {
        mutableStateOf(viewModel.appSettings.value.showSplashAnimation)
    }
    var hasIntroRenderedFirstFrame by remember {
        mutableStateOf(!showSplashOverlay)
    }
    val introTransitionProgress = remember {
        Animatable(if (showSplashOverlay) 0f else 1f)
    }
    LaunchedEffect(showSplashOverlay) {
        if (!showSplashOverlay) {
            hasIntroRenderedFirstFrame = true
            if (introTransitionProgress.value != 1f) {
                introTransitionProgress.snapTo(1f)
            }
        }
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

    LaunchedEffect(kidsContentBlockedNotice) {
        val notice = kidsContentBlockedNotice ?: return@LaunchedEffect
        runCatching {
            Toast.makeText(context, notice, Toast.LENGTH_LONG).show()
        }
        viewModel.dismissKidsContentBlockedNotice()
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
    }

    // Kullanıcının Ayarlar -> Ekran Yönü tercihini (Dikey / Yatay / Otomatik) gerçek zamanlı uygula
    // Oynatıcı açıkken ekran yönü kontrolünü VideoPlayerScreen / WebPlayerScreen yönetir.
    // TV ve Fire TV Stick cihazlarda ekran yönü hiçbir zaman dikeye (PORTRAIT) zorlanmaz.
    val isPlayerOpen = currentPlaying != null || playingWebPage != null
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
    val isOverlayActive = showSplashOverlay ||
            currentPlaying != null ||
            playingWebPage != null ||
            selectedContentDetail != null ||
            isLoadingDetail ||
            isProviderManagerVisible ||
            isSourceDialogVisible ||
            accountDialogMode != null ||
            isProfileDialogVisible ||
            showM3uManagerSheet ||
            showEpgManagerSheet ||
            showSelectiveRestoreLiveTvSheet ||
            playbackSettingsSection != null ||
            appSettingsSection != null ||
            voiceUiState.isVisible ||
            isUpdateDialogVisible ||
            isExtracting

    FalcontvTheme(themeMode = appSettings.themeMode) {
        ProvideFalconStrings(language = appSettings.language) {
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = if (showSplashOverlay) Color.Black else Color.Transparent // Let background handle it
            ) {
                com.example.falcontv.ui.theme.DeepNavyAmbientBackground(
                    modifier = Modifier.fillMaxSize()
                ) {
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
                } else if (isLoadingDetail) {
                    BackHandler(enabled = true) {
                        viewModel.dismissContentDetail()
                    }
                }

                if (currentPlaying != null) {
                    val isLiveTvPlayback = activeLiveTvChannelId != null
                    val adjacentEpisodes = remember(currentPlaying, selectedContentDetail, currentPlayingEpisodeUrl, isLiveTvPlayback) {
                        if (isLiveTvPlayback) com.example.falcontv.ui.player.AdjacentEpisodes()
                        else viewModel.findAdjacentEpisodesForCurrentPlayback()
                    }
                    val isSeriesPlayback = remember(currentPlaying, selectedContentDetail, adjacentEpisodes, isLiveTvPlayback) {
                        !isLiveTvPlayback && (
                            viewModel.isCurrentPlaybackSeries() ||
                                adjacentEpisodes.previous != null ||
                                adjacentEpisodes.next != null ||
                                (selectedContentDetail?.episodes?.size ?: 0) > 1
                            )
                    }
                    val seriesEpisodesForPlayer = remember(selectedContentDetail, isSeriesPlayback) {
                        if (isSeriesPlayback) selectedContentDetail?.episodes.orEmpty() else emptyList()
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
                        onDialogueBoostChanged = { enabled -> viewModel.setDialogueBoostEnabled(enabled) },
                        onSubtitleStyleChanged = { scale, colorHex, bgStyle ->
                            viewModel.updateLiveSubtitleStyle(
                                textSizeScale = scale,
                                textColorHex = colorHex,
                                backgroundStyle = bgStyle
                            )
                        },
                        appOrientationMode = appSettings.orientationMode,
                        isSeries = isSeriesPlayback,
                        hasPreviousEpisode = adjacentEpisodes.previous != null,
                        hasNextEpisode = adjacentEpisodes.next != null,
                        seriesEpisodes = seriesEpisodesForPlayer,
                        currentEpisodeUrl = if (isSeriesPlayback) currentPlayingEpisodeUrl else "",
                        nextEpisode = if (isSeriesPlayback) adjacentEpisodes.next else null,
                        onSelectEpisode = { episode ->
                            viewModel.playEpisode(episode, startFromBeginning = false)
                        },
                        pausedContentInfo = pausedContentInfo,
                        contentLogoUrl = if (isLiveTvPlayback) null else selectedContentDetail?.logoUrl,
                        isLiveTv = isLiveTvPlayback,
                        liveTvChannels = orderedPlayerLiveChannels,
                        liveTvEpgMap = liveTvEpgMap,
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
                        voicePlayerControlEvent = voicePlayerControlEvent,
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
                .graphicsLayer {
                    if (showSplashOverlay) {
                        val progress = introTransitionProgress.value
                        val homeScale = 0.80f + (0.20f * progress)
                        scaleX = homeScale
                        scaleY = homeScale
                        alpha = progress
                    } else {
                        scaleX = 1f
                        scaleY = 1f
                        alpha = 1f
                    }
                }
                .focusProperties {
                    if (selectedContentDetail != null || isLoadingDetail || showSplashOverlay) {
                        canFocus = false
                        onEnter = { cancelFocusChange() }
                    }
                }
                .focusGroup()
                .then(
                    if (showSplashOverlay) {
                        Modifier.pointerInput(Unit) {
                            awaitPointerEventScope {
                                while (true) {
                                    awaitPointerEvent(PointerEventPass.Initial)
                                        .changes
                                        .forEach { it.consume() }
                                }
                            }
                        }
                    } else {
                        Modifier
                    }
                )
        ) {
            if (!showSplashOverlay || hasIntroRenderedFirstFrame) {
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
            BackHandler(enabled = true) {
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

            ) {
                ContentDetailScreen(
                    detail = filteredDetail,
                    onPlayEpisode = { episode -> viewModel.playEpisode(episode, startFromBeginning = false) },
                    onPlayFromBeginning = { episode -> viewModel.playEpisode(episode, startFromBeginning = true) },
                    watchProgressByEpisodeKey = watchProgressByEpisodeKey,
                    onDismiss = { viewModel.dismissContentDetail() },
                    detailUrl = selectedContentDetailUrl,
                    sourceScanStateFlow = viewModel.detailSourceScanState,
                    onSelectPreScannedSource = { source -> viewModel.playSelectedDetailSource(source) },
                    onSelectSimilarContent = { contentItem -> viewModel.openContentDetail(contentItem) },
                    onLoadActorCredits = { actor -> viewModel.loadActorFilmography(actor) },
                    isSaved = isDetailSaved,
                    onToggleSaved = { viewModel.toggleSelectedContentSaved() },
                    isFavorite = isDetailFavorite,
                    onToggleFavorite = { viewModel.toggleSelectedContentFavorite() },
                    downloadStatus = downloadedItems.find { dl -> dl.detailUrl == selectedContentDetailUrl || dl.episodeUrl == selectedContentDetailUrl }?.status,
                    onDownload = { viewModel.downloadSelectedContent() },
                    isHidden = isDetailHidden,
                    onToggleHidden = { viewModel.toggleSelectedContentHidden() },
                    isKidsMode = profilesState.isKidsMode,

                    isExtractingStream = isExtractingStream || sniffingPageUrl != null,
                    streamExtractError = streamExtractError,
                    onClearStreamError = { viewModel.clearStreamError() }
                )
            }
        }

        if (isLoadingDetail) {
            ContentDetailLoadingScreen(
                title = detailLoadingPreview?.title.orEmpty(),
                backdropUrl = detailLoadingPreview?.backdropUrl,
                posterUrl = detailLoadingPreview?.posterUrl.orEmpty(),
                onDismiss = { viewModel.dismissContentDetail() }
            )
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
        if (isProfileDialogVisible) {
            ProfilePersonalizationDialog(
                profilesState = profilesState,
                onSwitchProfile = { profileId -> viewModel.switchProfile(profileId) },
                onQuickSwitchKids = {
                    if (profilesState.isKidsMode) {
                        viewModel.switchToAdultProfile()
                    } else {
                        viewModel.switchToKidsProfile()
                    }
                },
                onCreateProfile = { name, isKids, tier, presetId, uri ->
                    viewModel.createUserProfile(
                        name = name,
                        isKids = isKids,
                        tier = tier,
                        avatarPresetId = presetId,
                        customAvatarUri = uri,
                        activateImmediately = true
                    )
                },
                onUpdateProfile = { id, name, isKids, tier, presetId, uri, clearCustom ->
                    viewModel.updateUserProfile(
                        profileId = id,
                        name = name,
                        isKids = isKids,
                        tier = tier,
                        avatarPresetId = presetId,
                        customAvatarUri = uri,
                        clearCustomAvatar = clearCustom
                    )
                },
                onDeleteProfile = { id -> viewModel.deleteUserProfile(id) },
                onDismiss = { viewModel.dismissProfileDialog() }
            )
        }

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

        // Canlı TV EPG (XMLTV) Link Yöneticisi
        if (showEpgManagerSheet) {
            LiveTvEpgManagerSheet(
                sources = epgSources,
                isLoading = isLoadingEpg,
                onAddSource = { name, url, onDone ->
                    viewModel.addEpgSource(name, url, onDone)
                },
                onToggleEnabled = { id, enabled ->
                    viewModel.toggleEpgSourceEnabled(id, enabled)
                },
                onDeleteSource = { id ->
                    viewModel.removeEpgSource(id)
                },
                onRefreshAll = { onDone ->
                    viewModel.refreshAllEpgSources(onDone)
                },
                onDismiss = { viewModel.setShowEpgManagerSheet(false) }
            )
        }

        // Canlı TV Kanal ve Klasör Bazlı Seçici Geri Yükleme
        if (showSelectiveRestoreLiveTvSheet) {
            SelectiveRestoreLiveTvSheet(
                hiddenChannels = hiddenLiveTvChannels,
                folderRenameMap = liveTvFolderRenameMap,
                onRestoreSelected = { selected ->
                    viewModel.restoreHiddenLiveTvChannelsBatch(selected)
                    Toast.makeText(
                        context,
                        "${selected.size} gizli kanal geri yüklendi",
                        Toast.LENGTH_SHORT
                    ).show()
                },
                onRestoreAll = {
                    viewModel.restoreAllHiddenLiveTvChannels()
                    Toast.makeText(
                        context,
                        "Tüm gizli Canlı TV kanalları geri yüklendi",
                        Toast.LENGTH_SHORT
                    ).show()
                },
                onDismiss = { viewModel.setShowSelectiveRestoreLiveTvSheet(false) }
            )
        }

        // Playback Settings Sheet (3. Oynatma)
        playbackSettingsSection?.let { focus ->
            PlaybackSettingsSheet(
                settings = playbackSettings,
                focusSection = focus,
                onSubtitleLanguageChange = { viewModel.setPreferredSubtitleLanguage(it) },
                onSubtitleAlwaysOnChange = { viewModel.updatePlaybackSettings { s -> s.copy(subtitlesAlwaysOn = it) } },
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
                onLiveTvViewModeChange = { viewModel.updateAppSettings { s -> s.copy(liveTvViewMode = it) } },
                onOpenM3uManager = { viewModel.setShowM3uManagerSheet(true) },
                onOpenEpgManager = { viewModel.setShowEpgManagerSheet(true) },
                onRestoreHiddenLiveTv = {
                    viewModel.setShowSelectiveRestoreLiveTvSheet(true)
                },
                onRefreshLiveTv = {
                    viewModel.refreshAllRemoteM3uPlaylists()
                    viewModel.refreshAllEpgSources()
                    Toast.makeText(context, "Canlı TV listeleri ve EPG yenileniyor...", Toast.LENGTH_SHORT).show()
                },
                onShowSplashAnimationChange = { viewModel.setShowSplashAnimation(it) },
                onPlayIntroSoundChange = { viewModel.setPlayIntroSound(it) },
                savedOmdbApiKey = omdbApiKey,
                onSaveOmdbApiKey = { viewModel.saveOmdbApiKey(it) },
                onClearOmdbApiKey = { viewModel.clearOmdbApiKey() },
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
                voiceAssistantSettings = voiceAssistantSettings,
                onToggleVoiceAssistantEnabled = { enabled ->
                    viewModel.updateVoiceAssistantSettings { it.copy(voiceAssistantEnabled = enabled) }
                },
                onToggleVoiceGeminiFallback = { enabled ->
                    viewModel.updateVoiceAssistantSettings { it.copy(voiceGeminiFallbackEnabled = enabled) }
                },
                onToggleVoiceLanBridge = { enabled ->
                    viewModel.updateVoiceAssistantSettings { it.copy(voiceLanBridgeEnabled = enabled) }
                },
                onSetVoiceDefaultTarget = { target ->
                    viewModel.updateVoiceAssistantSettings { it.copy(voiceDefaultTarget = target) }
                },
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

        if (voiceUiState.isVisible) {
            VoiceAssistantSheet(
                uiState = voiceUiState,
                voiceSettings = voiceAssistantSettings,
                isTv = isTvDevice,
                launchRequestNonce = voiceListenNonce,
                onSelectTarget = { target -> viewModel.setVoiceTarget(target) },
                onSpeechListeningStarted = { viewModel.onVoiceSpeechListeningStarted() },
                onTranscriptReceived = { transcript ->
                    viewModel.handleVoiceTranscript(transcript = transcript, target = voiceUiState.selectedTarget)
                },
                onSpeechCancelledOrError = { msg -> viewModel.onVoiceSpeechCancelledOrError(msg) },
                onCardSelected = { card -> viewModel.handleVoiceCardSelected(card) },
                onRetrySpeak = { viewModel.retryVoiceListening() },
                onDismiss = { viewModel.closeVoiceAssistant() }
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



                    if (showSplashOverlay) {
                        IntroScreen(
                            playIntroSound = appSettings.playIntroSound ?: isTvDevice,
                            transitionProgress = introTransitionProgress,
                            onFirstFrameRendered = { hasIntroRenderedFirstFrame = true },
                            onIntroFinished = { showSplashOverlay = false }
                        )
                    }
                }
            }
        }
    }
}

