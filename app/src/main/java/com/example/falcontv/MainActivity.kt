package com.example.falcontv

import android.app.Activity
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.falcontv.ui.player.VideoPlayerScreen
import com.example.falcontv.ui.player.WebPlayerScreen
import com.example.falcontv.ui.screens.AttachedSnifferWebView
import com.example.falcontv.ui.screens.CloudflareDialog
import com.example.falcontv.ui.screens.ContentDetailScreen
import com.example.falcontv.data.model.Episode
import com.example.falcontv.ui.screens.HomeScreen
import com.example.falcontv.ui.screens.ProviderManagerSheet
import com.example.falcontv.ui.screens.SourceDialog
import com.example.falcontv.ui.theme.FalcontvTheme
import com.example.falcontv.ui.viewmodel.MainViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        enableEdgeToEdge()
        setContent {
            FalcontvTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    FalconTvApp()
                }
            }
        }
    }
}

@Composable
fun FalconTvApp(viewModel: MainViewModel = viewModel()) {
    val context = LocalContext.current
    val providers by viewModel.providers.collectAsState()
    val activeProvider by viewModel.activeProvider.collectAsState()
    val catalogState by viewModel.catalogState.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val selectedContentDetail by viewModel.selectedContentDetail.collectAsState()
    val isLoadingDetail by viewModel.isLoadingDetail.collectAsState()
    val isExtractingStream by viewModel.isExtractingStream.collectAsState()
    val sniffingPageUrl by viewModel.sniffingPageUrl.collectAsState()
    val streamExtractError by viewModel.streamExtractError.collectAsState()
    val playingMedia by viewModel.playingMedia.collectAsState()
    val isSwitchingSource by viewModel.isSwitchingSource.collectAsState()
    val playingWebPage by viewModel.playingWebPage.collectAsState()
    val savedRepositories by viewModel.savedRepositories.collectAsState()
    val favoriteItems by viewModel.favoriteItems.collectAsState()
    val continueWatchingItems by viewModel.continueWatchingItems.collectAsState()
    val watchProgressByEpisodeKey by viewModel.watchProgressByEpisodeKey.collectAsState()
    val isProviderManagerVisible by viewModel.isProviderManagerVisible.collectAsState()
    val isSourceDialogVisible by viewModel.isSourceDialogVisible.collectAsState()
    val cloudflareUrlToResolve by viewModel.cloudflareUrlToResolve.collectAsState()
    val providerPlaybackOptions by viewModel.providerPlaybackOptions.collectAsState()

    var showExitDialog by remember { mutableStateOf(false) }

    val currentPlaying = playingMedia
    val isExtracting = isExtractingStream || sniffingPageUrl != null || cloudflareUrlToResolve != null

    val isAtHomeRoot = viewModel.isAtHomeRoot()

    // BackHandler for Exit Confirmation on Main Screen
    val isOverlayActive = currentPlaying != null ||
            playingWebPage != null ||
            selectedContentDetail != null ||
            isProviderManagerVisible ||
            isSourceDialogVisible ||
            isExtracting

    BackHandler(enabled = !isOverlayActive) {
        if (!isAtHomeRoot) {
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
    }

    if (currentPlaying != null) {
        // Intercept back button when player is active
        BackHandler(enabled = true) {
            viewModel.dismissPlayer()
        }

        // Native Direct ExoPlayer Mode ONLY
        VideoPlayerScreen(
            mediaItem = currentPlaying,
            resolvedStreamUrl = currentPlaying.streamUrl,
            isSwitchingSource = isSwitchingSource,
            onSwitchSource = { option, currentPosMs ->
                viewModel.switchStreamSource(option, currentPosMs)
            },
            onProgressUpdate = { posMs, durMs ->
                viewModel.onPlaybackProgress(posMs, durMs)
            },
            onBack = { viewModel.dismissPlayer() }
        )
    } else if (playingWebPage != null) {
        BackHandler(enabled = true) {
            viewModel.dismissWebPlayer()
        }
        WebPlayerScreen(
            title = playingWebPage!!.first,
            webUrl = playingWebPage!!.second,
            onBack = { viewModel.dismissWebPlayer() }
        )
    } else {
        HomeScreen(
            catalogState = catalogState,
            activeProvider = activeProvider,
            searchQuery = searchQuery,
            favoriteItems = favoriteItems,
            continueWatchingItems = continueWatchingItems,
            isLoadingDetail = isLoadingDetail,
            isExtractingStream = isExtractingStream || sniffingPageUrl != null,
            streamExtractError = streamExtractError,
            onOpenProviderManager = { viewModel.showProviderManager(true) },
            onOpenSourceDialog = { viewModel.showSourceDialog(true) },
            onRefresh = { viewModel.fetchCatalogForActiveProvider() },
            onSearchQueryChanged = { query -> viewModel.searchActiveProvider(query) },
            onContentItemSelected = { item -> viewModel.openContentDetail(item) },
            onToggleFavorite = { item -> viewModel.toggleFavorite(item) },
            onResumeWatchProgress = { progress -> viewModel.resumeWatchProgress(progress) },
            onRemoveContinueWatching = { progress -> viewModel.removeContinueWatchingItem(progress) },
            onClearError = { viewModel.dismissPlayer() },
            viewModel = viewModel
        )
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

        // Provider / Extension Manager Sheet (Matching Cloudstream UI!)
        if (isProviderManagerVisible) {
            ProviderManagerSheet(
                providers = providers,
                activeProvider = activeProvider,
                resolveDisplayHost = { provider -> viewModel.resolveProviderDisplayHost(provider) },
                hasDomainOverride = { provider -> viewModel.hasProviderDomainOverride(provider) },
                onSelectProvider = { provider -> viewModel.selectProvider(provider) },
                onToggleEnabled = { provider, enabled -> viewModel.setProviderEnabled(provider, enabled) },
                onUpdateDomain = { provider, input -> viewModel.updateProviderDomain(provider, input) },
                onResetDomain = { provider -> viewModel.resetProviderDomain(provider) },
                onAddCustomSite = { name, url -> viewModel.addCustomSiteProvider(name, url) },
                onDeleteCustomSite = { provider -> viewModel.removeCustomSiteProvider(provider) },
                onDismiss = { viewModel.showProviderManager(false) },
                onOpenSourceSettings = { viewModel.showSourceDialog(true) }
            )
        }

        // Detail & Episode Full Screen
        if (selectedContentDetail != null) {
            BackHandler(enabled = true) {
                viewModel.dismissContentDetail()
            }
            ContentDetailScreen(
                detail = selectedContentDetail!!,
                onPlayEpisode = { episode -> viewModel.playEpisode(episode, startFromBeginning = false) },
                onPlayFromBeginning = { episode -> viewModel.playEpisode(episode, startFromBeginning = true) },
                watchProgressByEpisodeKey = watchProgressByEpisodeKey,
                onDismiss = { viewModel.dismissContentDetail() },
                onSelectSimilarContent = { contentItem -> viewModel.openContentDetail(contentItem) },
                isExtractingStream = isExtractingStream || sniffingPageUrl != null,
                streamExtractError = streamExtractError,
                onClearStreamError = { viewModel.clearStreamError() }
            )
        }

        // Source Repository Configuration Dialog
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

        providerPlaybackOptions?.let { options ->
            AlertDialog(
                onDismissRequest = { viewModel.dismissProviderPlaybackOptions() },
                title = { Text("Oynatma Kaynağı Seç") },
                text = {
                    androidx.compose.foundation.lazy.LazyColumn {
                        items(options.size) { index ->
                            val option = options[index]
                            TextButton(
                                onClick = { viewModel.playFromProvider(option) },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(option.providerName, modifier = Modifier.weight(1f))
                                Text("Oynat")
                            }
                        }
                    }
                },
                confirmButton = {},
                dismissButton = {
                    TextButton(onClick = { viewModel.dismissProviderPlaybackOptions() }) {
                        Text("Kapat")
                    }
                }
            )
        }

        // App Exit Confirmation Dialog
        if (showExitDialog) {
            val activity = (context as? Activity)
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
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                    ) {
                        Text("Çık")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showExitDialog = false }) {
                        Text("İptal")
                    }
                },
                shape = RoundedCornerShape(16.dp)
            )
        }
    }
}
