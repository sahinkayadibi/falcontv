package com.example.falcontv.ui.screens

import android.view.KeyEvent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed as gridItemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import com.example.falcontv.data.model.ContentItem
import com.example.falcontv.data.model.DiscoveryCatalogs
import com.example.falcontv.data.model.LiveTvChannel
import com.example.falcontv.data.model.LiveTvViewMode
import com.example.falcontv.data.model.WatchProgressHelper
import com.example.falcontv.data.parser.ChannelEpgInfo
import com.example.falcontv.data.parser.EpgProgram
import com.example.falcontv.data.scraper.ProviderContentMatcher
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val FAVORITES_CATEGORY = "Favoriler"
private const val LONG_PRESS_THRESHOLD_MS = 500L

private fun isChannelFavorite(channel: LiveTvChannel, favoriteKeySet: Set<String>): Boolean {
    val liveKey = DiscoveryCatalogs.liveTvFavoriteKey(channel.streamUrl)
    val contentKey = WatchProgressHelper.extractContentKey(channel.streamUrl)
    return liveKey in favoriteKeySet || contentKey in favoriteKeySet
}

private fun lookupChannelEpg(
    channel: LiveTvChannel,
    liveTvEpgMap: Map<String, ChannelEpgInfo>
): ChannelEpgInfo? {
    val stableKey = DiscoveryCatalogs.liveTvChannelStableKey(channel)
    return liveTvEpgMap[stableKey] ?: liveTvEpgMap[channel.id]
}

private fun categoryDisplayLabel(category: String): String = when {
    category.equals("Sinema", ignoreCase = true) -> "Sinema/Dizi"
    else -> category
}

private fun formatClockTime(timeMs: Long): String {
    return SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(timeMs))
}

private fun isConfirmKeyCode(keyCode: Int): Boolean {
    return keyCode == KeyEvent.KEYCODE_DPAD_CENTER ||
        keyCode == KeyEvent.KEYCODE_ENTER ||
        keyCode == KeyEvent.KEYCODE_NUMPAD_ENTER
}

@Composable
fun LiveTvTvGuide(
    isLiveTvFullscreen: Boolean,
    onFullscreenToggle: (Boolean) -> Unit,
    liveTvViewMode: LiveTvViewMode = LiveTvViewMode.GUIDE_3COL,
    onLiveTvViewModeChange: (LiveTvViewMode) -> Unit = {},
    categories: List<String>,
    selectedCategory: String,
    channels: List<LiveTvChannel>,
    searchQuery: String = "",
    favoriteKeySet: Set<String>,
    liveTvEpgMap: Map<String, ChannelEpgInfo>,
    onSelectCategory: (String) -> Unit,
    onPlayChannel: (LiveTvChannel) -> Unit,
    onToggleFavorite: (ContentItem) -> Unit,
    onOpenM3uManager: () -> Unit,
    onOpenEpgManager: () -> Unit,
    onRefreshRemoteM3u: () -> Unit,
    onRestoreHiddenDefaultChannels: () -> Unit,
    onMoveChannel: (fromChannelId: String, toChannelId: String) -> Unit,
    onCommitChannelOrder: (selectedCategory: String) -> Unit,
    lastLiveTvChannelKey: String?,
    liveTvReturnScrollNonce: Int = 0,
    onLiveTvReturnScrollConsumed: () -> Unit = {},
    contentEntryFocusRequester: FocusRequester,
    onItemFocused: (FocusRequester) -> Unit = {},
    onRegisterRestoreFocus: (((() -> Boolean) -> Unit))? = null,
    onRegisterRestoreFocusTop: (((() -> Boolean) -> Unit))? = null
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var isFavoritesFilterActive by rememberSaveable { mutableStateOf(false) }
    val activeCategory = if (isFavoritesFilterActive) FAVORITES_CATEGORY else selectedCategory

    val selectCategoryInternal: (String) -> Unit = { cat ->
        if (cat == FAVORITES_CATEGORY) {
            isFavoritesFilterActive = true
        } else {
            isFavoritesFilterActive = false
            if (cat != selectedCategory) {
                onSelectCategory(cat)
            }
        }
    }

    val showcaseCategories = remember(categories) {
        val preferred = listOf(
            FAVORITES_CATEGORY,
            "Tümü",
            "Ulusal",
            "Spor",
            "Sinema",
            "Haber",
            DiscoveryCatalogs.LIVE_TV_M3U_CATEGORY
        )
        val result = ArrayList<String>(preferred.size + categories.size)
        val seen = HashSet<String>()
        for (cat in preferred) {
            val norm = cat.lowercase(Locale.ROOT)
            if (seen.add(norm)) result.add(cat)
        }
        for (cat in categories) {
            val norm = cat.lowercase(Locale.ROOT)
            if (seen.add(norm)) result.add(cat)
        }
        result
    }

    val guideCategories = remember(categories) {
        val result = ArrayList<String>(categories.size + 1)
        val seen = HashSet<String>()
        if (seen.add(FAVORITES_CATEGORY.lowercase(Locale.ROOT))) {
            result.add(FAVORITES_CATEGORY)
        }
        for (cat in categories) {
            val norm = cat.lowercase(Locale.ROOT)
            if (seen.add(norm)) result.add(cat)
        }
        result
    }

    val normSearch = remember(searchQuery) { ProviderContentMatcher.normalizeForFilter(searchQuery) }
    val filteredChannels = remember(channels, isFavoritesFilterActive, selectedCategory, favoriteKeySet, normSearch) {
        channels.filter { ch ->
            val matchesCategory = when {
                isFavoritesFilterActive -> isChannelFavorite(ch, favoriteKeySet)
                selectedCategory == "Tümü" -> true
                selectedCategory == DiscoveryCatalogs.LIVE_TV_M3U_CATEGORY -> ch.playlistId.isNotBlank()
                selectedCategory.equals("Sinema", ignoreCase = true) ||
                    selectedCategory.equals("Sinema/Dizi", ignoreCase = true) ->
                    ch.category.equals("Sinema", ignoreCase = true) ||
                        ch.category.equals("Sinema/Dizi", ignoreCase = true)
                else -> ch.category.equals(selectedCategory, ignoreCase = true)
            }
            if (!matchesCategory) return@filter false
            if (normSearch.isBlank()) return@filter true
            val blob = ProviderContentMatcher.normalizeForFilter("${ch.name} ${ch.category} ${ch.playlistName}")
            blob.contains(normSearch)
        }.distinctBy { it.id }
    }

    var epgNowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            epgNowMs = System.currentTimeMillis()
            delay(30_000L)
        }
    }

    var previewChannel by remember { mutableStateOf<LiveTvChannel?>(null) }
    var optionsTargetChannel by remember { mutableStateOf<LiveTvChannel?>(null) }
    var focusedChannelKey by remember { mutableStateOf<String?>(null) }
    var activeShowcasePreviewKey by remember { mutableStateOf<String?>(null) }
    var lastWatchedChannelKey by rememberSaveable { mutableStateOf<String?>(lastLiveTvChannelKey) }
    var localReturnFocusNonce by remember { mutableIntStateOf(0) }

    var isOptionsPanelOpen by remember { mutableStateOf(false) }
    var isSettingsPanelOpen by remember { mutableStateOf(false) }
    var isOverlayPanelOpen by remember { mutableStateOf(false) }
    var infoBarVisible by remember { mutableStateOf(false) }

    var exoPlayer by remember { mutableStateOf<ExoPlayer?>(null) }
    var preparedStreamUrl by remember { mutableStateOf<String?>(null) }
    var stoppedByLifecycle by remember { mutableStateOf(false) }

    var currentAttachedPlayerView by remember { mutableStateOf<PlayerView?>(null) }
    var guidePreviewPlayerView by remember { mutableStateOf<PlayerView?>(null) }
    var showcaseCardPlayerView by remember { mutableStateOf<PlayerView?>(null) }
    var fullscreenPlayerView by remember { mutableStateOf<PlayerView?>(null) }

    val channelListState = rememberLazyListState()
    val showcaseGridState = rememberLazyGridState()
    val overlayFocusRequester = remember { FocusRequester() }
    val fullscreenFocusRequester = remember { FocusRequester() }
    val optionsFirstFocusRequester = remember { FocusRequester() }
    val settingsFirstFocusRequester = remember { FocusRequester() }
    val channelFocusRequesters = remember { mutableStateMapOf<String, FocusRequester>() }

    // Keep lastWatchedChannelKey synced with ViewModel key if updated externally
    LaunchedEffect(lastLiveTvChannelKey) {
        if (!lastLiveTvChannelKey.isNullOrBlank() && lastWatchedChannelKey.isNullOrBlank()) {
            lastWatchedChannelKey = lastLiveTvChannelKey
        }
    }

    // Create shared ExoPlayer once (muted in preview by default)
    DisposableEffect(Unit) {
        val player = ExoPlayer.Builder(context).build().apply {
            volume = 0f
        }
        exoPlayer = player
        onDispose {
            currentAttachedPlayerView?.player = null
            currentAttachedPlayerView = null
            guidePreviewPlayerView?.player = null
            showcaseCardPlayerView?.player = null
            fullscreenPlayerView?.player = null
            player.release()
            exoPlayer = null
            preparedStreamUrl = null
        }
    }

    fun attachPlayerTo(targetView: PlayerView?) {
        val player = exoPlayer ?: return
        val existing = currentAttachedPlayerView
        if (existing != null && existing !== targetView) {
            existing.player = null
        }
        if (targetView != null && targetView.player !== player) {
            targetView.player = player
        }
        currentAttachedPlayerView = targetView
    }

    fun detachPlayerFrom(view: PlayerView?) {
        if (view == null) return
        if (view.player != null) {
            view.player = null
        }
        if (currentAttachedPlayerView === view) {
            currentAttachedPlayerView = null
        }
    }

    fun prepareAndPlayChannel(channel: LiveTvChannel, fullscreen: Boolean, forcePrepare: Boolean = false) {
        val player = exoPlayer ?: return
        player.volume = if (fullscreen) 1f else 0f
        val needsPrepare = forcePrepare ||
            preparedStreamUrl != channel.streamUrl ||
            player.playbackState == Player.STATE_IDLE ||
            player.playbackState == Player.STATE_ENDED
        if (needsPrepare) {
            player.stop()
            player.setMediaItem(MediaItem.fromUri(channel.streamUrl))
            player.prepare()
            preparedStreamUrl = channel.streamUrl
        }
        player.playWhenReady = true
    }

    fun enterFullscreen(channel: LiveTvChannel) {
        val key = DiscoveryCatalogs.liveTvChannelStableKey(channel)
        lastWatchedChannelKey = key
        previewChannel = channel
        activeShowcasePreviewKey = null
        detachPlayerFrom(guidePreviewPlayerView)
        detachPlayerFrom(showcaseCardPlayerView)
        showcaseCardPlayerView = null
        exoPlayer?.volume = 1f
        prepareAndPlayChannel(channel, fullscreen = true)
        onFullscreenToggle(true)
    }

    fun exitFullscreenToActiveMode() {
        isOverlayPanelOpen = false
        infoBarVisible = false
        detachPlayerFrom(fullscreenPlayerView)
        exoPlayer?.volume = 0f
        activeShowcasePreviewKey = null
        localReturnFocusNonce += 1
        onFullscreenToggle(false)
    }

    // Lifecycle observer: ON_STOP stops playback; ON_START safely re-prepares active stream if needed
    val latestIsFullscreen by rememberUpdatedState(isLiveTvFullscreen)
    val latestViewMode by rememberUpdatedState(liveTvViewMode)
    val latestPreviewChannel by rememberUpdatedState(previewChannel)
    val latestActiveShowcaseKey by rememberUpdatedState(activeShowcasePreviewKey)
    val latestFilteredChannels by rememberUpdatedState(filteredChannels)
    val latestFullscreenView by rememberUpdatedState(fullscreenPlayerView)
    val latestGuideView by rememberUpdatedState(guidePreviewPlayerView)
    val latestShowcaseView by rememberUpdatedState(showcaseCardPlayerView)

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, exoPlayer) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_STOP -> {
                    exoPlayer?.stop()
                    stoppedByLifecycle = true
                }
                Lifecycle.Event.ON_START -> {
                    val player = exoPlayer ?: return@LifecycleEventObserver
                    if (stoppedByLifecycle || player.playbackState == Player.STATE_IDLE || player.playbackState == Player.STATE_ENDED) {
                        stoppedByLifecycle = false
                        val fullscreen = latestIsFullscreen
                        val channelToResume = when {
                            fullscreen -> latestPreviewChannel
                            latestViewMode == LiveTvViewMode.GUIDE_3COL -> latestPreviewChannel
                            else -> latestActiveShowcaseKey?.let { key ->
                                latestFilteredChannels.firstOrNull {
                                    DiscoveryCatalogs.liveTvChannelStableKey(it) == key || it.id == key
                                }
                            }
                        }
                        if (channelToResume != null) {
                            val targetView = when {
                                fullscreen -> latestFullscreenView
                                latestViewMode == LiveTvViewMode.GUIDE_3COL -> latestGuideView
                                else -> latestShowcaseView
                            }
                            if (targetView != null) {
                                attachPlayerTo(targetView)
                            }
                            prepareAndPlayChannel(channelToResume, fullscreen = fullscreen, forcePrepare = true)
                        }
                    }
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    // Seed initial preview channel in Guide mode
    LaunchedEffect(filteredChannels, liveTvViewMode, isLiveTvFullscreen) {
        if (isLiveTvFullscreen) return@LaunchedEffect
        if (liveTvViewMode == LiveTvViewMode.GUIDE_3COL && previewChannel == null && filteredChannels.isNotEmpty()) {
            val targetKey = lastWatchedChannelKey ?: lastLiveTvChannelKey
            val initial = targetKey?.let { key ->
                filteredChannels.firstOrNull {
                    DiscoveryCatalogs.liveTvChannelStableKey(it) == key || it.id == key
                }
            } ?: filteredChannels.first()
            previewChannel = initial
            focusedChannelKey = DiscoveryCatalogs.liveTvChannelStableKey(initial)
        }
    }

    // Volume & surface handoff on fullscreen transitions (0f in preview, 1f in fullscreen, 0f on return)
    LaunchedEffect(isLiveTvFullscreen, exoPlayer, fullscreenPlayerView, guidePreviewPlayerView, liveTvViewMode) {
        val player = exoPlayer ?: return@LaunchedEffect
        if (isLiveTvFullscreen) {
            detachPlayerFrom(guidePreviewPlayerView)
            detachPlayerFrom(showcaseCardPlayerView)
            showcaseCardPlayerView = null
            activeShowcasePreviewKey = null
            if (fullscreenPlayerView != null) {
                attachPlayerTo(fullscreenPlayerView)
            }
            player.volume = 1f
            previewChannel?.let { ch ->
                prepareAndPlayChannel(ch, fullscreen = true)
            }
        } else {
            detachPlayerFrom(fullscreenPlayerView)
            player.volume = 0f
            isOverlayPanelOpen = false
            infoBarVisible = false
            if (liveTvViewMode == LiveTvViewMode.GUIDE_3COL) {
                if (guidePreviewPlayerView != null) {
                    attachPlayerTo(guidePreviewPlayerView)
                }
                previewChannel?.let { ch ->
                    prepareAndPlayChannel(ch, fullscreen = false)
                }
            }
        }
    }

    // Safe detach when switching view mode or category while not in fullscreen
    LaunchedEffect(liveTvViewMode, activeCategory) {
        if (!isLiveTvFullscreen) {
            activeShowcasePreviewKey = null
            detachPlayerFrom(showcaseCardPlayerView)
            showcaseCardPlayerView = null
            exoPlayer?.volume = 0f
            if (liveTvViewMode == LiveTvViewMode.SHOWCASE_GRID) {
                detachPlayerFrom(guidePreviewPlayerView)
                guidePreviewPlayerView = null
                exoPlayer?.pause()
            } else {
                if (guidePreviewPlayerView != null) {
                    attachPlayerTo(guidePreviewPlayerView)
                }
            }
        }
    }

    // Prepare & play when previewChannel changes in Fullscreen or Guide mode
    LaunchedEffect(previewChannel, isLiveTvFullscreen, liveTvViewMode) {
        val ch = previewChannel ?: return@LaunchedEffect
        if (isLiveTvFullscreen || liveTvViewMode == LiveTvViewMode.GUIDE_3COL) {
            prepareAndPlayChannel(ch, fullscreen = isLiveTvFullscreen)
        }
    }

    // Debounced preview: 500ms in Mode A (GUIDE_3COL), 600ms single-card in Mode B (SHOWCASE_GRID)
    LaunchedEffect(focusedChannelKey, liveTvViewMode, isLiveTvFullscreen, activeCategory, filteredChannels) {
        if (isLiveTvFullscreen) return@LaunchedEffect
        val key = focusedChannelKey
        if (liveTvViewMode == LiveTvViewMode.SHOWCASE_GRID) {
            // Immediately detach any previous showcase card when focus moves
            if (activeShowcasePreviewKey != null && activeShowcasePreviewKey != key) {
                activeShowcasePreviewKey = null
                detachPlayerFrom(showcaseCardPlayerView)
                showcaseCardPlayerView = null
                exoPlayer?.pause()
            }
            if (key.isNullOrBlank()) {
                exoPlayer?.pause()
                return@LaunchedEffect
            }
            delay(600L)
            val ch = filteredChannels.firstOrNull {
                DiscoveryCatalogs.liveTvChannelStableKey(it) == key || it.id == key
            } ?: return@LaunchedEffect
            previewChannel = ch
            activeShowcasePreviewKey = DiscoveryCatalogs.liveTvChannelStableKey(ch)
            prepareAndPlayChannel(ch, fullscreen = false)
        } else {
            if (key.isNullOrBlank()) return@LaunchedEffect
            delay(500L)
            val ch = filteredChannels.firstOrNull {
                DiscoveryCatalogs.liveTvChannelStableKey(it) == key || it.id == key
            }
            if (ch != null && ch.id != previewChannel?.id) {
                previewChannel = ch
            }
        }
    }

    // Show fullscreen Info Bar for 3 seconds on channel change
    LaunchedEffect(previewChannel, isLiveTvFullscreen, isOverlayPanelOpen) {
        if (isLiveTvFullscreen && !isOverlayPanelOpen) {
            infoBarVisible = true
            delay(3000L)
            infoBarVisible = false
        }
    }

    // Focus restoration helper for returning from fullscreen or HomeScreen tab focus recovery
    fun requestChannelFocus(targetKey: String?): Boolean {
        if (filteredChannels.isEmpty()) return false
        val targetIdx = if (!targetKey.isNullOrBlank()) {
            filteredChannels.indexOfFirst {
                DiscoveryCatalogs.liveTvChannelStableKey(it) == targetKey || it.id == targetKey
            }.takeIf { it >= 0 } ?: 0
        } else {
            0
        }
        val channel = filteredChannels[targetIdx]
        val stableKey = DiscoveryCatalogs.liveTvChannelStableKey(channel)
        scope.launch {
            runCatching {
                if (liveTvViewMode == LiveTvViewMode.SHOWCASE_GRID) {
                    showcaseGridState.scrollToItem(targetIdx)
                } else {
                    channelListState.scrollToItem(targetIdx)
                }
            }
            repeat(10) { attempt ->
                delay(if (attempt == 0) 45L else 40L)
                val req = channelFocusRequesters[stableKey]
                if (req != null && req.safeRequestFocus()) {
                    onItemFocused(req)
                    return@launch
                }
                if (contentEntryFocusRequester.safeRequestFocus()) {
                    onItemFocused(contentEntryFocusRequester)
                    return@launch
                }
            }
        }
        return true
    }

    LaunchedEffect(liveTvViewMode, filteredChannels) {
        onRegisterRestoreFocus?.invoke {
            val targetKey = lastWatchedChannelKey ?: focusedChannelKey ?: lastLiveTvChannelKey
            requestChannelFocus(targetKey)
        }
        onRegisterRestoreFocusTop?.invoke {
            val targetKey = lastWatchedChannelKey ?: lastLiveTvChannelKey
            requestChannelFocus(targetKey)
        }
    }

    // Restore focus & scroll on return from fullscreen or external return scroll nonce
    LaunchedEffect(
        liveTvReturnScrollNonce,
        localReturnFocusNonce,
        isLiveTvFullscreen,
        liveTvViewMode,
        filteredChannels.size
    ) {
        if (isLiveTvFullscreen) return@LaunchedEffect
        val hasExternalReturn = liveTvReturnScrollNonce > 0
        val hasLocalReturn = localReturnFocusNonce > 0
        if (!hasExternalReturn && !hasLocalReturn) return@LaunchedEffect

        val targetKey = lastWatchedChannelKey ?: lastLiveTvChannelKey
        if (targetKey.isNullOrBlank()) {
            if (hasLocalReturn) localReturnFocusNonce = 0
            if (hasExternalReturn) onLiveTvReturnScrollConsumed()
            return@LaunchedEffect
        }

        val targetIdx = filteredChannels.indexOfFirst {
            DiscoveryCatalogs.liveTvChannelStableKey(it) == targetKey || it.id == targetKey
        }
        if (targetIdx < 0) {
            val existsInAll = channels.any {
                DiscoveryCatalogs.liveTvChannelStableKey(it) == targetKey || it.id == targetKey
            }
            if (existsInAll && (isFavoritesFilterActive || selectedCategory != "Tümü")) {
                selectCategoryInternal("Tümü")
                return@LaunchedEffect
            }
            if (hasLocalReturn) localReturnFocusNonce = 0
            if (hasExternalReturn) onLiveTvReturnScrollConsumed()
            return@LaunchedEffect
        }

        val resolvedKey = DiscoveryCatalogs.liveTvChannelStableKey(filteredChannels[targetIdx])
        runCatching {
            if (liveTvViewMode == LiveTvViewMode.SHOWCASE_GRID) {
                showcaseGridState.scrollToItem(targetIdx)
            } else {
                channelListState.scrollToItem(targetIdx)
            }
        }
        repeat(12) { attempt ->
            delay(if (attempt == 0) 50L else 40L)
            val req = channelFocusRequesters[resolvedKey]
            if (req != null && req.safeRequestFocus()) {
                onItemFocused(req)
                if (hasLocalReturn) localReturnFocusNonce = 0
                if (hasExternalReturn) onLiveTvReturnScrollConsumed()
                return@LaunchedEffect
            }
            if (contentEntryFocusRequester.safeRequestFocus()) {
                onItemFocused(contentEntryFocusRequester)
                if (hasLocalReturn) localReturnFocusNonce = 0
                if (hasExternalReturn) onLiveTvReturnScrollConsumed()
                return@LaunchedEffect
            }
        }
        if (hasLocalReturn) localReturnFocusNonce = 0
        if (hasExternalReturn) onLiveTvReturnScrollConsumed()
    }

    // Back handler priority: Options -> Settings -> Side Panel (stays fullscreen) -> Exit Fullscreen
    BackHandler(enabled = isOptionsPanelOpen || isSettingsPanelOpen || isOverlayPanelOpen || isLiveTvFullscreen) {
        when {
            isOptionsPanelOpen -> {
                isOptionsPanelOpen = false
                if (isLiveTvFullscreen && !isOverlayPanelOpen) {
                    scope.launch {
                        delay(50L)
                        fullscreenFocusRequester.safeRequestFocus()
                    }
                }
            }
            isSettingsPanelOpen -> {
                isSettingsPanelOpen = false
            }
            isOverlayPanelOpen -> {
                isOverlayPanelOpen = false
                scope.launch {
                    delay(50L)
                    fullscreenFocusRequester.safeRequestFocus()
                }
            }
            isLiveTvFullscreen -> {
                exitFullscreenToActiveMode()
            }
        }
    }

    val entryTargetKey = remember(filteredChannels, lastWatchedChannelKey, lastLiveTvChannelKey, previewChannel) {
        val candidate = lastWatchedChannelKey ?: lastLiveTvChannelKey ?: previewChannel?.let {
            DiscoveryCatalogs.liveTvChannelStableKey(it)
        }
        if (!candidate.isNullOrBlank() && filteredChannels.any {
                DiscoveryCatalogs.liveTvChannelStableKey(it) == candidate || it.id == candidate
            }
        ) {
            candidate
        } else {
            filteredChannels.firstOrNull()?.let { DiscoveryCatalogs.liveTvChannelStableKey(it) }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        if (!isLiveTvFullscreen) {
            if (liveTvViewMode == LiveTvViewMode.SHOWCASE_GRID) {
                // --- MODE B: SHOWCASE GRID (GÖRSEL VİTRİN) ---
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xFF070B19))
                        .tvSafeOverscanPadding(isTv = true, horizontal = 18.dp, vertical = 8.dp)
                ) {
                    // Top bar: Title + horizontal category chips + View Switch & Settings icons
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Canlı TV",
                            color = Color.White,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(end = 12.dp)
                        )
                        LazyRow(
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            itemsIndexed(
                                items = showcaseCategories,
                                key = { _, cat -> "showcase_cat_$cat" }
                            ) { _, cat ->
                                val isSelected = cat == activeCategory
                                val chipShape = RoundedCornerShape(18.dp)
                                var isChipFocused by remember { mutableStateOf(false) }
                                Box(
                                    modifier = Modifier
                                        .tvFocusHighlight(
                                            shape = chipShape,
                                            borderColor = Color(0xFF38BDF8),
                                            borderWidth = 2.dp,
                                            scaleOnFocus = 1.05f
                                        )
                                        .onFocusChanged { isChipFocused = it.isFocused }
                                        .clip(chipShape)
                                        .background(
                                            when {
                                                isChipFocused -> Color(0xFF007AFF)
                                                isSelected -> Color(0x55007AFF)
                                                else -> Color(0x1EFFFFFF)
                                            }
                                        )
                                        .border(
                                            width = 1.dp,
                                            color = if (isSelected || isChipFocused) Color(0xFF38BDF8) else Color.White.copy(alpha = 0.14f),
                                            shape = chipShape
                                        )
                                        .clickable { selectCategoryInternal(cat) }
                                        .padding(horizontal = 14.dp, vertical = 7.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        if (cat == FAVORITES_CATEGORY) {
                                            Icon(
                                                imageVector = Icons.Default.Star,
                                                contentDescription = null,
                                                tint = if (isSelected || isChipFocused) Color(0xFFFACC15) else Color(0xFFFBBF24),
                                                modifier = Modifier
                                                    .size(14.dp)
                                                    .padding(end = 4.dp)
                                            )
                                        }
                                        Text(
                                            text = categoryDisplayLabel(cat),
                                            color = if (isSelected || isChipFocused) Color.White else Color.LightGray,
                                            fontSize = 13.sp,
                                            fontWeight = if (isSelected || isChipFocused) FontWeight.SemiBold else FontWeight.Medium,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        LiveTvTopRightActions(
                            liveTvViewMode = liveTvViewMode,
                            onToggleViewMode = {
                                onLiveTvViewModeChange(LiveTvViewMode.GUIDE_3COL)
                            },
                            onOpenSettings = { isSettingsPanelOpen = true }
                        )
                    }

                    // 3x2 Showcase Grid of 16:9 Live TV Cards
                    if (filteredChannels.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (isFavoritesFilterActive) {
                                    "Henüz favori canlı TV kanalı eklenmedi."
                                } else {
                                    "Bu kategoride kanal bulunamadı."
                                },
                                color = Color.LightGray,
                                fontSize = 16.sp
                            )
                        }
                    } else {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(3),
                            state = showcaseGridState,
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            gridItemsIndexed(
                                items = filteredChannels,
                                key = { _, ch -> "showcase_${ch.id}" }
                            ) { _, channel ->
                                val stableKey = DiscoveryCatalogs.liveTvChannelStableKey(channel)
                                val cardRequester = remember(stableKey) { FocusRequester() }
                                val isEntryTarget = stableKey == entryTargetKey
                                val isFav = isChannelFavorite(channel, favoriteKeySet)
                                val epgInfo = lookupChannelEpg(channel, liveTvEpgMap)
                                val activeProgram = epgInfo?.activeAt(epgNowMs) ?: epgInfo?.currentProgram
                                val nextProgram = epgInfo?.upcomingAfter(epgNowMs)
                                    ?: epgInfo?.upcomingPrograms?.firstOrNull { it != activeProgram }
                                    ?: epgInfo?.nextProgram?.takeIf { it != activeProgram }

                                DisposableEffect(stableKey) {
                                    channelFocusRequesters[stableKey] = cardRequester
                                    onDispose {
                                        if (channelFocusRequesters[stableKey] === cardRequester) {
                                            channelFocusRequesters.remove(stableKey)
                                        }
                                    }
                                }

                                val showLivePreview = !isLiveTvFullscreen &&
                                    liveTvViewMode == LiveTvViewMode.SHOWCASE_GRID &&
                                    activeShowcasePreviewKey == stableKey &&
                                    focusedChannelKey == stableKey

                                LiveTvShowcaseCard(
                                    channel = channel,
                                    isFavorite = isFav,
                                    activeProgram = activeProgram,
                                    nextProgram = nextProgram,
                                    epgNowMs = epgNowMs,
                                    showLivePreview = showLivePreview,
                                    exoPlayer = exoPlayer,
                                    cardFocusRequester = cardRequester,
                                    entryFocusRequester = if (isEntryTarget) contentEntryFocusRequester else null,
                                    onCardFocused = {
                                        focusedChannelKey = stableKey
                                        onItemFocused(cardRequester)
                                    },
                                    onCardUnfocused = {
                                        if (focusedChannelKey == stableKey) {
                                            focusedChannelKey = null
                                        }
                                        if (activeShowcasePreviewKey == stableKey) {
                                            activeShowcasePreviewKey = null
                                        }
                                    },
                                    onAttachPlayerView = { view ->
                                        showcaseCardPlayerView = view
                                        attachPlayerTo(view)
                                        exoPlayer?.volume = 0f
                                    },
                                    onDetachPlayerView = { view ->
                                        detachPlayerFrom(view)
                                        if (showcaseCardPlayerView === view) {
                                            showcaseCardPlayerView = null
                                        }
                                    },
                                    onShortClick = {
                                        enterFullscreen(channel)
                                    },
                                    onLongPress = {
                                        optionsTargetChannel = channel
                                        isOptionsPanelOpen = true
                                    }
                                )
                            }
                        }
                    }
                }
            } else {
                // --- MODE A: 3-COLUMN MASTER-DETAIL GUIDE (3 SÜTUNLU REHBER) ---
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xFF070B19))
                        .tvSafeOverscanPadding(isTv = true, horizontal = 14.dp, vertical = 6.dp)
                ) {
                    // Left Column: Categories
                    Column(
                        modifier = Modifier
                            .weight(0.2f)
                            .fillMaxHeight()
                            .padding(horizontal = 10.dp, vertical = 12.dp)
                    ) {
                        Text("Canlı TV", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(14.dp))
                        LazyColumn(
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            itemsIndexed(
                                items = guideCategories,
                                key = { _, cat -> "guide_cat_$cat" }
                            ) { _, cat ->
                                val isSelected = cat == activeCategory
                                var isFocused by remember { mutableStateOf(false) }
                                val catShape = RoundedCornerShape(10.dp)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .tvFocusHighlight(
                                            shape = catShape,
                                            borderColor = Color(0xFF38BDF8),
                                            borderWidth = 2.dp,
                                            scaleOnFocus = 1.03f
                                        )
                                        .onFocusChanged {
                                            isFocused = it.isFocused
                                            if (it.isFocused) selectCategoryInternal(cat)
                                        }
                                        .clip(catShape)
                                        .background(
                                            when {
                                                isFocused -> Color(0xFF007AFF)
                                                isSelected -> Color(0x33007AFF)
                                                else -> Color.Transparent
                                            }
                                        )
                                        .clickable { selectCategoryInternal(cat) }
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (cat == FAVORITES_CATEGORY) {
                                        Icon(
                                            imageVector = Icons.Default.Star,
                                            contentDescription = null,
                                            tint = Color(0xFFFACC15),
                                            modifier = Modifier
                                                .size(15.dp)
                                                .padding(end = 6.dp)
                                        )
                                    }
                                    Text(
                                        text = categoryDisplayLabel(cat),
                                        color = if (isFocused || isSelected) Color.White else Color.Gray,
                                        fontSize = 14.sp,
                                        fontWeight = if (isFocused || isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    // Middle Column: Channels
                    Column(
                        modifier = Modifier
                            .weight(0.45f)
                            .fillMaxHeight()
                            .padding(vertical = 12.dp)
                    ) {
                        if (filteredChannels.isEmpty()) {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (isFavoritesFilterActive) {
                                        "Favori kanal bulunamadı"
                                    } else {
                                        "Bu kategoride kanal yok"
                                    },
                                    color = Color.LightGray,
                                    fontSize = 15.sp
                                )
                            }
                        } else {
                            LazyColumn(
                                state = channelListState,
                                contentPadding = PaddingValues(start = 10.dp, end = 10.dp, top = 6.dp, bottom = 120.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                itemsIndexed(
                                    items = filteredChannels,
                                    key = { _, ch -> "guide_ch_${ch.id}" }
                                ) { _, channel ->
                                    val stableKey = DiscoveryCatalogs.liveTvChannelStableKey(channel)
                                    val rowRequester = remember(stableKey) { FocusRequester() }
                                    val isEntryTarget = stableKey == entryTargetKey
                                    val isFav = isChannelFavorite(channel, favoriteKeySet)
                                    var isFocused by remember { mutableStateOf(false) }
                                    var longPressHandled by remember { mutableStateOf(false) }
                                    val epgInfo = lookupChannelEpg(channel, liveTvEpgMap)
                                    val activeProg = epgInfo?.activeAt(epgNowMs) ?: epgInfo?.currentProgram
                                    val rowShape = RoundedCornerShape(10.dp)

                                    DisposableEffect(stableKey) {
                                        channelFocusRequesters[stableKey] = rowRequester
                                        onDispose {
                                            if (channelFocusRequesters[stableKey] === rowRequester) {
                                                channelFocusRequesters.remove(stableKey)
                                            }
                                        }
                                    }

                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .focusRequester(rowRequester)
                                            .then(
                                                if (isEntryTarget) Modifier.focusRequester(contentEntryFocusRequester) else Modifier
                                            )
                                            .tvFocusHighlight(
                                                shape = rowShape,
                                                borderColor = Color(0xFF38BDF8),
                                                borderWidth = 2.dp,
                                                scaleOnFocus = 1.02f
                                            )
                                            .onFocusChanged {
                                                isFocused = it.isFocused
                                                if (it.isFocused) {
                                                    focusedChannelKey = stableKey
                                                    onItemFocused(rowRequester)
                                                }
                                            }
                                            .onPreviewKeyEvent { ev ->
                                                if (!isConfirmKeyCode(ev.nativeKeyEvent.keyCode)) return@onPreviewKeyEvent false
                                                when (ev.type) {
                                                    KeyEventType.KeyDown -> {
                                                        val heldMs = ev.nativeKeyEvent.eventTime - ev.nativeKeyEvent.downTime
                                                        if (ev.nativeKeyEvent.isLongPress || heldMs >= LONG_PRESS_THRESHOLD_MS) {
                                                            if (!longPressHandled) {
                                                                longPressHandled = true
                                                                optionsTargetChannel = channel
                                                                isOptionsPanelOpen = true
                                                            }
                                                            true
                                                        } else {
                                                            if (ev.nativeKeyEvent.repeatCount == 0) {
                                                                longPressHandled = false
                                                            }
                                                            false
                                                        }
                                                    }
                                                    KeyEventType.KeyUp -> {
                                                        if (longPressHandled) {
                                                            longPressHandled = false
                                                            true
                                                        } else {
                                                            enterFullscreen(channel)
                                                            true
                                                        }
                                                    }
                                                    else -> false
                                                }
                                            }
                                            .clip(rowShape)
                                            .background(if (isFocused) Color(0x44007AFF) else Color(0x1AFFFFFF))
                                            .clickable { enterFullscreen(channel) }
                                            .padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        AsyncImage(
                                            model = channel.logoUrl,
                                            contentDescription = null,
                                            modifier = Modifier
                                                .size(46.dp)
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(Color.White.copy(alpha = 0.1f)),
                                            contentScale = ContentScale.Fit
                                        )
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text(
                                                    text = channel.name,
                                                    color = Color.White,
                                                    fontWeight = FontWeight.SemiBold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f, fill = false)
                                                )
                                                if (isFav) {
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Icon(
                                                        imageVector = Icons.Default.Star,
                                                        contentDescription = "Favori",
                                                        tint = Color(0xFFFACC15),
                                                        modifier = Modifier.size(14.dp)
                                                    )
                                                }
                                            }
                                            Text(
                                                text = activeProg?.title ?: "Program bilgisi yok",
                                                color = Color.LightGray,
                                                fontSize = 12.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Right Column: Live Preview & Top-Right Bar
                    Column(
                        modifier = Modifier
                            .weight(0.35f)
                            .fillMaxHeight()
                            .padding(horizontal = 14.dp, vertical = 12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            LiveTvTopRightActions(
                                liveTvViewMode = liveTvViewMode,
                                onToggleViewMode = {
                                    onLiveTvViewModeChange(LiveTvViewMode.SHOWCASE_GRID)
                                },
                                onOpenSettings = { isSettingsPanelOpen = true }
                            )
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(16f / 9f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color.Black)
                        ) {
                            AndroidView(
                                factory = { ctx ->
                                    PlayerView(ctx).apply {
                                        useController = false
                                        guidePreviewPlayerView = this
                                        if (!isLiveTvFullscreen && liveTvViewMode == LiveTvViewMode.GUIDE_3COL) {
                                            attachPlayerTo(this)
                                            exoPlayer?.volume = 0f
                                        }
                                    }
                                },
                                update = { view ->
                                    guidePreviewPlayerView = view
                                    if (!isLiveTvFullscreen && liveTvViewMode == LiveTvViewMode.GUIDE_3COL) {
                                        attachPlayerTo(view)
                                        exoPlayer?.volume = 0f
                                    } else {
                                        detachPlayerFrom(view)
                                    }
                                },
                                modifier = Modifier.fillMaxSize()
                            )
                            DisposableEffect(Unit) {
                                onDispose {
                                    detachPlayerFrom(guidePreviewPlayerView)
                                    guidePreviewPlayerView = null
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .padding(8.dp)
                                    .background(Color(0xFFE11D48), RoundedCornerShape(4.dp))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text("● CANLI", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        previewChannel?.let { ch ->
                            val epg = lookupChannelEpg(ch, liveTvEpgMap)
                            val activeProg = epg?.activeAt(epgNowMs) ?: epg?.currentProgram
                            val nextProg = epg?.upcomingAfter(epgNowMs)
                                ?: epg?.upcomingPrograms?.firstOrNull { it != activeProg }
                                ?: epg?.nextProgram?.takeIf { it != activeProg }
                            Text(ch.name, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = activeProg?.title ?: "Program bilgisi yok",
                                color = Color.LightGray,
                                fontSize = 14.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (activeProg != null) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = activeProg.timeRangeLabel(),
                                    color = Color(0xFF38BDF8),
                                    fontSize = 12.sp
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(3.dp)
                                        .clip(RoundedCornerShape(2.dp))
                                        .background(Color.White.copy(alpha = 0.2f))
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(activeProg.progressAt(epgNowMs))
                                            .fillMaxHeight()
                                            .background(Color(0xFF38BDF8))
                                    )
                                }
                            }
                            if (nextProg != null) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "Sonraki: ${formatClockTime(nextProg.startTime)} ${nextProg.title}",
                                    color = Color.Gray,
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        } else {
            // --- FULLSCREEN MODE ---
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black)
                    .focusRequester(fullscreenFocusRequester)
                    .focusable()
                    .onPreviewKeyEvent { ev ->
                        if (!isOverlayPanelOpen && !isOptionsPanelOpen && !isSettingsPanelOpen && ev.type == KeyEventType.KeyUp) {
                            when (ev.nativeKeyEvent.keyCode) {
                                KeyEvent.KEYCODE_DPAD_LEFT,
                                KeyEvent.KEYCODE_DPAD_CENTER,
                                KeyEvent.KEYCODE_ENTER,
                                KeyEvent.KEYCODE_NUMPAD_ENTER -> {
                                    isOverlayPanelOpen = true
                                    true
                                }
                                KeyEvent.KEYCODE_DPAD_UP -> {
                                    val idx = filteredChannels.indexOfFirst { it.id == previewChannel?.id }
                                    if (idx > 0) {
                                        val nextCh = filteredChannels[idx - 1]
                                        previewChannel = nextCh
                                        lastWatchedChannelKey = DiscoveryCatalogs.liveTvChannelStableKey(nextCh)
                                    }
                                    true
                                }
                                KeyEvent.KEYCODE_DPAD_DOWN -> {
                                    val idx = filteredChannels.indexOfFirst { it.id == previewChannel?.id }
                                    if (idx in 0 until filteredChannels.lastIndex) {
                                        val nextCh = filteredChannels[idx + 1]
                                        previewChannel = nextCh
                                        lastWatchedChannelKey = DiscoveryCatalogs.liveTvChannelStableKey(nextCh)
                                    }
                                    true
                                }
                                else -> false
                            }
                        } else {
                            false
                        }
                    }
            ) {
                // Fullscreen PlayerView (animation-free attach/detach of shared ExoPlayer)
                AndroidView(
                    factory = { ctx ->
                        PlayerView(ctx).apply {
                            useController = false
                            fullscreenPlayerView = this
                            if (isLiveTvFullscreen) {
                                attachPlayerTo(this)
                                exoPlayer?.volume = 1f
                            }
                        }
                    },
                    update = { view ->
                        fullscreenPlayerView = view
                        if (isLiveTvFullscreen) {
                            attachPlayerTo(view)
                            exoPlayer?.volume = 1f
                        } else {
                            detachPlayerFrom(view)
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                )
                DisposableEffect(Unit) {
                    onDispose {
                        detachPlayerFrom(fullscreenPlayerView)
                        fullscreenPlayerView = null
                    }
                }

                // Top Right: Channel Logo & Clock
                Row(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(32.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    var timeString by remember {
                        mutableStateOf(SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date()))
                    }
                    LaunchedEffect(Unit) {
                        while (true) {
                            delay(1000L)
                            timeString = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
                        }
                    }
                    previewChannel?.let { ch ->
                        AsyncImage(
                            model = ch.logoUrl,
                            contentDescription = null,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color.Black.copy(alpha = 0.5f)),
                            contentScale = ContentScale.Fit
                        )
                        Spacer(modifier = Modifier.width(16.dp))
                    }
                    Text(timeString, color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                }

                // Simulated Frosted-Glass Side Panel (no Modifier.blur / RenderEffect for Fire OS 8 / API 30)
                AnimatedVisibility(
                    visible = isOverlayPanelOpen,
                    modifier = Modifier.align(Alignment.CenterStart)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(0.35f)
                            .background(
                                Brush.horizontalGradient(
                                    listOf(Color(0xE6070B19), Color(0xB3070B19), Color(0x73070B19))
                                )
                            )
                            .border(1.dp, Color.White.copy(alpha = 0.12f))
                            .onPreviewKeyEvent { ev ->
                                // Pressing Right anywhere inside Side Panel closes ONLY the Side Panel
                                if (ev.nativeKeyEvent.keyCode == KeyEvent.KEYCODE_DPAD_RIGHT) {
                                    if (ev.type == KeyEventType.KeyDown || ev.type == KeyEventType.KeyUp) {
                                        isOverlayPanelOpen = false
                                        scope.launch {
                                            delay(40L)
                                            fullscreenFocusRequester.safeRequestFocus()
                                        }
                                        return@onPreviewKeyEvent true
                                    }
                                }
                                false
                            }
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(24.dp)
                        ) {
                            Text("FALCON TV", color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Bold)
                            Text("Canlı Yayın", color = Color(0xFF38BDF8), fontSize = 13.sp)
                            Spacer(modifier = Modifier.height(18.dp))

                            // Compact categories
                            Text("Kategoriler", color = Color.Gray, fontSize = 12.sp)
                            LazyColumn(
                                modifier = Modifier.weight(0.3f),
                                contentPadding = PaddingValues(vertical = 4.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                itemsIndexed(
                                    items = guideCategories,
                                    key = { _, cat -> "overlay_cat_$cat" }
                                ) { _, cat ->
                                    val isSelected = cat == activeCategory
                                    var isFocused by remember { mutableStateOf(false) }
                                    Text(
                                        text = categoryDisplayLabel(cat),
                                        color = if (isFocused || isSelected) Color.White else Color.Gray,
                                        fontSize = 14.sp,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .onFocusChanged {
                                                isFocused = it.isFocused
                                                if (it.isFocused) selectCategoryInternal(cat)
                                            }
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(
                                                when {
                                                    isFocused -> Color(0xFF007AFF)
                                                    isSelected -> Color(0x33007AFF)
                                                    else -> Color.Transparent
                                                }
                                            )
                                            .clickable { selectCategoryInternal(cat) }
                                            .padding(8.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(14.dp))

                            // Compact channels
                            Text("Kanallar", color = Color.Gray, fontSize = 12.sp)
                            LazyColumn(
                                modifier = Modifier.weight(0.7f),
                                contentPadding = PaddingValues(top = 4.dp, bottom = 60.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                itemsIndexed(
                                    items = filteredChannels,
                                    key = { _, ch -> "overlay_ch_${ch.id}" }
                                ) { index, channel ->
                                    var isFocused by remember { mutableStateOf(false) }
                                    var longPressHandled by remember { mutableStateOf(false) }
                                    val epgInfo = lookupChannelEpg(channel, liveTvEpgMap)
                                    val activeProg = epgInfo?.activeAt(epgNowMs) ?: epgInfo?.currentProgram
                                    val isPlaying = channel.id == previewChannel?.id
                                    val shouldBindOverlayFocus = isPlaying || (previewChannel == null && index == 0)

                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .then(
                                                if (shouldBindOverlayFocus) Modifier.focusRequester(overlayFocusRequester) else Modifier
                                            )
                                            .onFocusChanged { isFocused = it.isFocused }
                                            .onPreviewKeyEvent { ev ->
                                                if (!isConfirmKeyCode(ev.nativeKeyEvent.keyCode)) return@onPreviewKeyEvent false
                                                when (ev.type) {
                                                    KeyEventType.KeyDown -> {
                                                        val heldMs = ev.nativeKeyEvent.eventTime - ev.nativeKeyEvent.downTime
                                                        if (ev.nativeKeyEvent.isLongPress || heldMs >= LONG_PRESS_THRESHOLD_MS) {
                                                            if (!longPressHandled) {
                                                                longPressHandled = true
                                                                optionsTargetChannel = channel
                                                                isOptionsPanelOpen = true
                                                            }
                                                            true
                                                        } else {
                                                            if (ev.nativeKeyEvent.repeatCount == 0) {
                                                                longPressHandled = false
                                                            }
                                                            false
                                                        }
                                                    }
                                                    KeyEventType.KeyUp -> {
                                                        if (longPressHandled) {
                                                            longPressHandled = false
                                                            true
                                                        } else {
                                                            if (channel.id != previewChannel?.id) {
                                                                previewChannel = channel
                                                                lastWatchedChannelKey = DiscoveryCatalogs.liveTvChannelStableKey(channel)
                                                            } else {
                                                                isOverlayPanelOpen = false
                                                            }
                                                            true
                                                        }
                                                    }
                                                    else -> false
                                                }
                                            }
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(
                                                when {
                                                    isFocused -> Color(0x44007AFF)
                                                    isPlaying -> Color(0x1EFFFFFF)
                                                    else -> Color.Transparent
                                                }
                                            )
                                            .border(
                                                width = if (isFocused) 2.dp else 0.dp,
                                                color = if (isFocused) Color(0xFF38BDF8) else Color.Transparent,
                                                shape = RoundedCornerShape(6.dp)
                                            )
                                            .clickable {
                                                if (channel.id != previewChannel?.id) {
                                                    previewChannel = channel
                                                    lastWatchedChannelKey = DiscoveryCatalogs.liveTvChannelStableKey(channel)
                                                } else {
                                                    isOverlayPanelOpen = false
                                                }
                                            }
                                            .padding(6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        AsyncImage(
                                            model = channel.logoUrl,
                                            contentDescription = null,
                                            modifier = Modifier
                                                .size(32.dp)
                                                .clip(RoundedCornerShape(4.dp))
                                                .background(Color.White.copy(alpha = 0.1f)),
                                            contentScale = ContentScale.Fit
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Column {
                                            Text(
                                                text = channel.name,
                                                color = Color.White,
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = activeProg?.title ?: "Program bilgisi yok",
                                                color = Color.LightGray,
                                                fontSize = 10.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                    LaunchedEffect(isOverlayPanelOpen) {
                        if (isOverlayPanelOpen) {
                            delay(80L)
                            overlayFocusRequester.safeRequestFocus()
                        }
                    }
                }

                // Bottom Right: 3-second Info Bar
                AnimatedVisibility(
                    visible = infoBarVisible || isOverlayPanelOpen,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(32.dp)
                ) {
                    previewChannel?.let { ch ->
                        val epg = lookupChannelEpg(ch, liveTvEpgMap)
                        val activeProg = epg?.activeAt(epgNowMs) ?: epg?.currentProgram
                        val nextProg = epg?.upcomingAfter(epgNowMs)
                            ?: epg?.upcomingPrograms?.firstOrNull { it != activeProg }
                            ?: epg?.nextProgram?.takeIf { it != activeProg }
                        Column(
                            modifier = Modifier
                                .width(400.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xD9070B19))
                                .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(12.dp))
                                .padding(16.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .background(Color(0xFFE11D48), RoundedCornerShape(4.dp))
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text("● CANLI", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(ch.name, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = activeProg?.title ?: "Program bilgisi yok",
                                color = Color.LightGray,
                                fontSize = 14.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = activeProg?.timeRangeLabel() ?: "",
                                color = Color(0xFF38BDF8),
                                fontSize = 12.sp
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(3.dp)
                                    .background(Color.DarkGray)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(activeProg?.progressAt(epgNowMs) ?: 0f)
                                        .fillMaxHeight()
                                        .background(Color(0xFF38BDF8))
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            nextProg?.let { next ->
                                Text(
                                    text = "Sonraki: ${formatClockTime(next.startTime)} ${next.title}",
                                    color = Color.Gray,
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Sol/OK: Kanal Listesi • Yukarı/Aşağı: Kanal Değiştir • Geri: Çıkış",
                                color = Color.Gray,
                                fontSize = 10.sp
                            )
                        }
                    }
                }
            }
            LaunchedEffect(isLiveTvFullscreen, isOverlayPanelOpen, isOptionsPanelOpen, isSettingsPanelOpen) {
                if (isLiveTvFullscreen && !isOverlayPanelOpen && !isOptionsPanelOpen && !isSettingsPanelOpen) {
                    delay(60L)
                    fullscreenFocusRequester.safeRequestFocus()
                }
            }
        }

        // Right-side Live TV Settings Panel
        AnimatedVisibility(
            visible = isSettingsPanelOpen,
            modifier = Modifier.align(Alignment.CenterEnd)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxHeight()
                    .width(300.dp)
                    .background(Color(0xF2111827))
                    .border(1.dp, Color.White.copy(alpha = 0.12f))
                    .padding(18.dp)
            ) {
                Text("Canlı TV Ayarları", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(16.dp))
                val btnModifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 5.dp)
                    .tvFocusHighlight(shape = RoundedCornerShape(10.dp))
                Button(
                    onClick = { onOpenM3uManager(); isSettingsPanelOpen = false },
                    modifier = btnModifier.focusRequester(settingsFirstFocusRequester)
                ) { Text("M3U Listeleri") }
                Button(
                    onClick = { onOpenEpgManager(); isSettingsPanelOpen = false },
                    modifier = btnModifier
                ) { Text("EPG Listeleri") }
                Button(
                    onClick = {
                        val nextMode = if (liveTvViewMode == LiveTvViewMode.GUIDE_3COL) {
                            LiveTvViewMode.SHOWCASE_GRID
                        } else {
                            LiveTvViewMode.GUIDE_3COL
                        }
                        onLiveTvViewModeChange(nextMode)
                        isSettingsPanelOpen = false
                    },
                    modifier = btnModifier
                ) {
                    Text(
                        if (liveTvViewMode == LiveTvViewMode.GUIDE_3COL) {
                            "Görsel Vitrine Geç"
                        } else {
                            "3 Sütunlu Rehbere Geç"
                        }
                    )
                }
                Button(
                    onClick = { onRestoreHiddenDefaultChannels(); isSettingsPanelOpen = false },
                    modifier = btnModifier
                ) { Text("Gizlenenleri Geri Yükle") }
                Button(
                    onClick = { onRefreshRemoteM3u(); isSettingsPanelOpen = false },
                    modifier = btnModifier
                ) { Text("Yenile") }
                Spacer(modifier = Modifier.weight(1f))
                OutlinedButton(
                    onClick = { isSettingsPanelOpen = false },
                    modifier = btnModifier
                ) { Text("Kapat") }
            }
            LaunchedEffect(isSettingsPanelOpen) {
                if (isSettingsPanelOpen) {
                    delay(60L)
                    settingsFirstFocusRequester.safeRequestFocus()
                }
            }
        }

        // Right-side Channel Options Panel (Long-press OK)
        AnimatedVisibility(
            visible = isOptionsPanelOpen,
            modifier = Modifier.align(Alignment.CenterEnd)
        ) {
            val targetChannel = optionsTargetChannel ?: previewChannel
            Column(
                modifier = Modifier
                    .fillMaxHeight()
                    .width(300.dp)
                    .background(Color(0xF2111827))
                    .border(1.dp, Color.White.copy(alpha = 0.12f))
                    .padding(18.dp)
            ) {
                Text("Kanal Seçenekleri", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                targetChannel?.let { ch ->
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(ch.name, color = Color(0xFF38BDF8), fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Spacer(modifier = Modifier.height(16.dp))
                    val isFav = isChannelFavorite(ch, favoriteKeySet)
                    val btnModifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 5.dp)
                        .tvFocusHighlight(shape = RoundedCornerShape(10.dp))
                    Button(
                        onClick = {
                            onToggleFavorite(ch.toContentItem())
                            isOptionsPanelOpen = false
                        },
                        modifier = btnModifier.focusRequester(optionsFirstFocusRequester)
                    ) {
                        Text(if (isFav) "Favorilerden Çıkar" else "Favoriye Ekle")
                    }
                    if (!isLiveTvFullscreen) {
                        Button(
                            onClick = {
                                isOptionsPanelOpen = false
                                enterFullscreen(ch)
                            },
                            modifier = btnModifier
                        ) {
                            Text("Tam Ekran İzle")
                        }
                    }
                    Spacer(modifier = Modifier.weight(1f))
                    OutlinedButton(
                        onClick = { isOptionsPanelOpen = false },
                        modifier = btnModifier
                    ) { Text("Kapat") }
                }
            }
            LaunchedEffect(isOptionsPanelOpen) {
                if (isOptionsPanelOpen) {
                    delay(60L)
                    optionsFirstFocusRequester.safeRequestFocus()
                }
            }
        }
    }
}

@Composable
private fun LiveTvTopRightActions(
    liveTvViewMode: LiveTvViewMode,
    onToggleViewMode: () -> Unit,
    onOpenSettings: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            imageVector = Icons.Default.Wifi,
            contentDescription = "WiFi",
            tint = Color.White.copy(alpha = 0.85f),
            modifier = Modifier.size(18.dp)
        )
        Text(
            text = "FALCON TV",
            color = Color.White,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.width(6.dp))
        IconButton(
            onClick = onToggleViewMode,
            modifier = Modifier
                .size(38.dp)
                .tvFocusHighlight(
                    shape = CircleShape,
                    borderColor = Color(0xFF38BDF8),
                    borderWidth = 2.dp,
                    scaleOnFocus = 1.08f
                )
        ) {
            Icon(
                imageVector = if (liveTvViewMode == LiveTvViewMode.GUIDE_3COL) {
                    Icons.Default.GridView
                } else {
                    Icons.AutoMirrored.Filled.ViewList
                },
                contentDescription = if (liveTvViewMode == LiveTvViewMode.GUIDE_3COL) {
                    "Görsel Vitrin Görünümüne Geç"
                } else {
                    "3 Sütunlu Rehber Görünümüne Geç"
                },
                tint = Color.White
            )
        }
        IconButton(
            onClick = onOpenSettings,
            modifier = Modifier
                .size(38.dp)
                .tvFocusHighlight(
                    shape = CircleShape,
                    borderColor = Color(0xFF38BDF8),
                    borderWidth = 2.dp,
                    scaleOnFocus = 1.08f
                )
        ) {
            Icon(
                imageVector = Icons.Default.Settings,
                contentDescription = "Canlı TV Ayarları",
                tint = Color.White
            )
        }
    }
}

@Composable
private fun LiveTvShowcaseCard(
    channel: LiveTvChannel,
    isFavorite: Boolean,
    activeProgram: EpgProgram?,
    nextProgram: EpgProgram?,
    epgNowMs: Long,
    showLivePreview: Boolean,
    exoPlayer: ExoPlayer?,
    cardFocusRequester: FocusRequester,
    entryFocusRequester: FocusRequester?,
    onCardFocused: () -> Unit,
    onCardUnfocused: () -> Unit,
    onAttachPlayerView: (PlayerView) -> Unit,
    onDetachPlayerView: (PlayerView) -> Unit,
    onShortClick: () -> Unit,
    onLongPress: () -> Unit
) {
    val cardShape = RoundedCornerShape(14.dp)
    var isFocused by remember { mutableStateOf(false) }
    var longPressHandled by remember { mutableStateOf(false) }
    val programIconUrl = activeProgram?.iconUrl?.takeIf { it.isNotBlank() }
    var iconLoadFailed by remember(programIconUrl) { mutableStateOf(false) }
    val accentColor = remember(channel.accentHex) { Color(channel.accentHex) }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(16f / 9f)
            .focusRequester(cardFocusRequester)
            .then(
                if (entryFocusRequester != null) Modifier.focusRequester(entryFocusRequester) else Modifier
            )
            .tvFocusHighlight(
                shape = cardShape,
                borderColor = Color(0xFF38BDF8),
                borderWidth = 2.5.dp,
                scaleOnFocus = 1.04f
            )
            .onFocusChanged { focusState ->
                val focusedNow = focusState.isFocused
                if (isFocused != focusedNow) {
                    isFocused = focusedNow
                    if (focusedNow) onCardFocused() else onCardUnfocused()
                }
            }
            .onPreviewKeyEvent { ev ->
                if (!isConfirmKeyCode(ev.nativeKeyEvent.keyCode)) return@onPreviewKeyEvent false
                when (ev.type) {
                    KeyEventType.KeyDown -> {
                        val heldMs = ev.nativeKeyEvent.eventTime - ev.nativeKeyEvent.downTime
                        if (ev.nativeKeyEvent.isLongPress || heldMs >= LONG_PRESS_THRESHOLD_MS) {
                            if (!longPressHandled) {
                                longPressHandled = true
                                onLongPress()
                            }
                            true
                        } else {
                            if (ev.nativeKeyEvent.repeatCount == 0) {
                                longPressHandled = false
                            }
                            false
                        }
                    }
                    KeyEventType.KeyUp -> {
                        if (longPressHandled) {
                            longPressHandled = false
                            true
                        } else {
                            onShortClick()
                            true
                        }
                    }
                    else -> false
                }
            }
            .clip(cardShape)
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        accentColor.copy(alpha = 0.42f),
                        Color(0xFF0E1629),
                        Color(0xFF070B19)
                    )
                )
            )
            .border(
                width = 1.dp,
                color = if (isFocused) Color(0xFF38BDF8) else Color.White.copy(alpha = 0.12f),
                shape = cardShape
            )
            .clickable { onShortClick() }
    ) {
        // 1. Passive visual layer: centered channel logo fallback or currentProgram.iconUrl
        if (programIconUrl != null && !iconLoadFailed) {
            AsyncImage(
                model = programIconUrl,
                contentDescription = activeProgram?.title ?: channel.name,
                contentScale = ContentScale.Crop,
                onError = { iconLoadFailed = true },
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                if (channel.logoUrl.isNotBlank()) {
                    AsyncImage(
                        model = channel.logoUrl,
                        contentDescription = channel.name,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .size(64.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color.Black.copy(alpha = 0.25f))
                            .padding(6.dp)
                    )
                } else {
                    Text(
                        text = channel.name.take(3).uppercase(Locale.getDefault()),
                        color = Color.White.copy(alpha = 0.85f),
                        fontSize = 24.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }

        // 2. Single-card debounced silent ExoPlayer preview (only on the focused card after 600ms)
        if (showLivePreview && exoPlayer != null) {
            var localPlayerView by remember { mutableStateOf<PlayerView?>(null) }
            AndroidView(
                factory = { ctx ->
                    PlayerView(ctx).apply {
                        useController = false
                        localPlayerView = this
                        onAttachPlayerView(this)
                    }
                },
                update = { view ->
                    localPlayerView = view
                    onAttachPlayerView(view)
                },
                modifier = Modifier.fillMaxSize()
            )
            DisposableEffect(channel.id) {
                onDispose {
                    localPlayerView?.let { onDetachPlayerView(it) }
                    localPlayerView = null
                }
            }
        }

        // 3. Bottom dark readability scrim (no blur/RenderEffect)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.0f to Color(0x66070B19),
                            0.35f to Color.Transparent,
                            0.62f to Color(0xAA070B19),
                            1.0f to Color(0xEB070B19)
                        )
                    )
                )
        )

        // 4. Top-Left: ● CANLI badge (+ favorite star if favorited)
        Row(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                modifier = Modifier
                    .background(Color(0xFFE11D48), RoundedCornerShape(4.dp))
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                Text(
                    text = "● CANLI",
                    color = Color.White,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            if (isFavorite) {
                Box(
                    modifier = Modifier
                        .background(Color(0xAA070B19), CircleShape)
                        .padding(3.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Star,
                        contentDescription = "Favori",
                        tint = Color(0xFFFACC15),
                        modifier = Modifier.size(11.dp)
                    )
                }
            }
        }

        // 5. Top-Right: Channel logo + name pill
        Row(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(8.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(Color(0xB3070B19))
                .padding(horizontal = 6.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            if (channel.logoUrl.isNotBlank()) {
                AsyncImage(
                    model = channel.logoUrl,
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .size(18.dp)
                        .clip(RoundedCornerShape(3.dp))
                )
            }
            Text(
                text = channel.name,
                color = Color.White,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.widthIn(max = 96.dp)
            )
        }

        // 6. Bottom: Channel, Program, Time, EPG bar (+ extra "Sonraki:" row on focused card)
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = channel.name,
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (activeProgram != null) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = activeProgram.timeRangeLabel(),
                        color = Color(0xFF38BDF8),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1
                    )
                }
            }
            Text(
                text = activeProgram?.title ?: "Canlı Yayın",
                color = Color.White.copy(alpha = 0.88f),
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (activeProgram != null) {
                Spacer(modifier = Modifier.height(4.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(Color.White.copy(alpha = 0.22f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(activeProgram.progressAt(epgNowMs))
                            .fillMaxHeight()
                            .background(Color(0xFF38BDF8))
                    )
                }
            }
            if (isFocused && nextProgram != null) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Sonraki: ${formatClockTime(nextProgram.startTime)} ${nextProgram.title}",
                    color = Color(0xFFCBD5E1),
                    fontSize = 10.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
