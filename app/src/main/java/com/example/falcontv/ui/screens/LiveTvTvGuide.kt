package com.example.falcontv.ui.screens

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import android.view.KeyEvent
import android.view.LayoutInflater
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed as gridItemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FitScreen
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import coil.Coil
import coil.compose.AsyncImage
import coil.compose.SubcomposeAsyncImage
import coil.compose.SubcomposeAsyncImageContent
import coil.request.CachePolicy
import coil.request.ImageRequest
import com.example.falcontv.R
import com.example.falcontv.data.model.ContentItem
import com.example.falcontv.data.model.DiscoveryCatalogs
import com.example.falcontv.data.model.LiveTvChannel
import com.example.falcontv.data.model.LiveTvViewMode
import com.example.falcontv.data.model.WatchProgressHelper
import com.example.falcontv.data.parser.ChannelEpgInfo
import com.example.falcontv.data.parser.EpgProgram
import com.example.falcontv.data.parser.LiveTvEpgManager
import com.example.falcontv.data.parser.M3uPlaylistParser
import com.example.falcontv.data.scraper.ProviderContentMatcher
import com.example.falcontv.data.voice.VoicePlayerAction
import com.example.falcontv.data.voice.VoicePlayerControlEvent
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val FAVORITES_CATEGORY = "Favoriler"
private const val LONG_PRESS_THRESHOLD_MS = 500L
private const val CHANNEL_REPEAT_THROTTLE_MS = 220L
private const val LIVE_TV_LOGO_LOG_TAG = "LiveTvLogo"
private const val LIVE_TV_LOGO_USER_AGENT =
    "Mozilla/5.0 (Linux; Android 14; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/130.0.0.0 Safari/537.36"

private val ELECTRIC_BLUE = Color(0xFF38BDF8)
private val ELECTRIC_BLUE_FILL = Color(0xFF007AFF)
private val MONOGRAM_PREFIX_REGEX = Regex("""^(tr|uk|us|de|fr|nl|be|az|eu)\s*[:|\-_/]\s*""", RegexOption.IGNORE_CASE)
private val MONOGRAM_QUALITY_REGEX = Regex("""\b(uhd|fhd|hd|sd|4k|hevc|h265|raw|vip|backup|yedek)\b""", RegexOption.IGNORE_CASE)
private val MONOGRAM_FALLBACK_COLORS = longArrayOf(
    0xFF2563EB,
    0xFF0EA5E9,
    0xFF7C3AED,
    0xFF059669,
    0xFFD97706,
    0xFFDC2626,
    0xFF0891B2,
    0xFF4F46E5
)

private data class ResolvedChannelEpg(
    val info: ChannelEpgInfo?,
    val activeProgram: EpgProgram?,
    val nextProgram: EpgProgram?,
    val upcomingPrograms: List<EpgProgram>
)

private fun Context.findActivity(): Activity? {
    var current: Context? = this
    while (current is ContextWrapper) {
        if (current is Activity) return current
        current = current.baseContext
    }
    return current as? Activity
}

private fun isChannelFavorite(channel: LiveTvChannel, favoriteKeySet: Set<String>): Boolean {
    val liveKey = DiscoveryCatalogs.liveTvFavoriteKey(channel.streamUrl)
    val contentKey = WatchProgressHelper.extractContentKey(channel.streamUrl)
    return liveKey in favoriteKeySet || contentKey in favoriteKeySet
}

private fun lookupChannelEpg(
    channel: LiveTvChannel,
    liveTvEpgMap: Map<String, ChannelEpgInfo>
): ChannelEpgInfo? {
    if (liveTvEpgMap.isEmpty()) return null
    val stableKey = DiscoveryCatalogs.liveTvChannelStableKey(channel)
    liveTvEpgMap[stableKey]?.let { return it }
    liveTvEpgMap[channel.id]?.let { return it }
    val lowerId = channel.id.trim().lowercase(Locale.ROOT)
    if (lowerId.isNotEmpty()) {
        liveTvEpgMap[lowerId]?.let { return it }
    }
    val streamKey = DiscoveryCatalogs.liveTvFavoriteKey(channel.streamUrl)
    if (streamKey.isNotEmpty()) {
        liveTvEpgMap[streamKey]?.let { return it }
    }
    if (channel.tvgId.isNotBlank()) {
        val normTvgId = LiveTvEpgManager.normalizeRawId(channel.tvgId)
        liveTvEpgMap[normTvgId]?.let { return it }
    }
    return null
}

private fun resolveChannelEpg(
    channel: LiveTvChannel,
    liveTvEpgMap: Map<String, ChannelEpgInfo>,
    nowMs: Long
): ResolvedChannelEpg {
    val info = lookupChannelEpg(channel, liveTvEpgMap)
    if (info == null) {
        return ResolvedChannelEpg(null, null, null, emptyList())
    }
    val active = info.activeAt(nowMs)
        ?: info.currentProgram?.takeIf { it.endTime > nowMs }
    val upcoming = info.upcomingListAfter(nowMs)
    val next = upcoming.firstOrNull()
        ?: info.upcomingAfter(nowMs)
        ?: info.nextProgram?.takeIf { it != active && it.endTime > nowMs }
    return ResolvedChannelEpg(
        info = info,
        activeProgram = active,
        nextProgram = next,
        upcomingPrograms = upcoming
    )
}

internal fun resolveChannelLogoUrl(
    channel: LiveTvChannel,
    epgInfo: ChannelEpgInfo?
): String? {
    val rawPrimary: String? = channel.logoUrl
    val primary = M3uPlaylistParser.normalizeLogoUrl(rawPrimary)
    if (primary.isNotEmpty()) return primary
    val epgIcon = M3uPlaylistParser.normalizeLogoUrl(epgInfo?.channelIconUrl)
    return epgIcon.ifEmpty { null }
}

private fun buildLogoImageRequest(
    context: Context,
    url: String,
    referer: String? = null
): ImageRequest {
    return ImageRequest.Builder(context)
        .data(url)
        // Coil'in kendi boyut-duyarlı bellek anahtarını ezme; yalnızca disk önbelleğinde sabit normalize URL anahtarı kullan
        .diskCacheKey(url)
        .memoryCachePolicy(CachePolicy.ENABLED)
        .diskCachePolicy(CachePolicy.ENABLED)
        .addHeader("User-Agent", LIVE_TV_LOGO_USER_AGENT)
        .addHeader("Accept", "image/webp,image/png,image/jpeg,image/*,*/*;q=0.8")
        .apply {
            if (!referer.isNullOrBlank()) {
                addHeader("Referer", referer.trim())
            }
        }
        .crossfade(false)
        .build()
}

internal fun buildLiveTvMonogram(channelName: String): String {
    val cleaned = channelName
        .trim()
        .replace(MONOGRAM_PREFIX_REGEX, "")
        .replace(MONOGRAM_QUALITY_REGEX, " ")
        .replace(Regex("""[^A-Za-z0-9ÇĞİÖŞÜçğıöşü\s]"""), " ")
        .replace(Regex("""\s+"""), " ")
        .trim()
    if (cleaned.isEmpty()) return "TV"
    val tokens = cleaned.split(' ').filter { it.isNotBlank() }
    if (tokens.isEmpty()) return "TV"
    val first = tokens[0]
    val firstUpper = first.uppercase(Locale.forLanguageTag("tr"))
    if (firstUpper.length in 2..3 && (firstUpper.all { it.isLetterOrDigit() } && (tokens.size == 1 || firstUpper.length == 3 || firstUpper.any { it.isDigit() }))) {
        return firstUpper.take(3)
    }
    if (tokens.size >= 2) {
        val secondUpper = tokens[1].uppercase(Locale.forLanguageTag("tr"))
        if (secondUpper == "TV") {
            return firstUpper.take(2)
        }
        if (firstUpper.length == 3 && secondUpper.length <= 2) {
            return firstUpper
        }
        return (firstUpper.take(1) + secondUpper.take(1)).take(3)
    }
    return firstUpper.take(3)
}

private fun resolveMonogramBaseColor(channel: LiveTvChannel): Color {
    val hex = channel.accentHex
    val alpha = (hex ushr 24) and 0xFF
    if (alpha > 0L && (hex and 0x00FFFFFFL) != 0L) {
        return Color(hex)
    }
    val idx = (channel.name.lowercase(Locale.ROOT).hashCode() and 0x7FFFFFFF) % MONOGRAM_FALLBACK_COLORS.size
    return Color(MONOGRAM_FALLBACK_COLORS[idx])
}

@Composable
private fun LiveTvChannelMonogramBox(
    monogram: String,
    baseColor: Color,
    shape: Shape,
    monogramFontSize: TextUnit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(shape)
            .background(
                Brush.linearGradient(
                    listOf(
                        baseColor.copy(alpha = 0.85f),
                        baseColor.copy(alpha = 0.48f),
                        Color(0xFF0F172A)
                    )
                )
            )
            .border(
                width = 1.dp,
                color = baseColor.copy(alpha = 0.42f),
                shape = shape
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = monogram,
            color = Color.White,
            fontSize = monogramFontSize,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 0.5.sp,
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
fun LiveTvChannelLogo(
    channel: LiveTvChannel,
    epgInfo: ChannelEpgInfo? = null,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(8.dp),
    monogramFontSize: TextUnit = 13.sp,
    logoPadding: Dp = 4.dp,
    onLoadedChanged: ((Boolean) -> Unit)? = null
) {
    val context = LocalContext.current
    val imageLoader = remember(context) { Coil.imageLoader(context) }
    val resolvedUrl = remember(channel.logoUrl, epgInfo?.channelIconUrl) {
        resolveChannelLogoUrl(channel, epgInfo)
    }
    val baseColor = remember(channel.accentHex, channel.name) { resolveMonogramBaseColor(channel) }
    val monogram = remember(channel.name) { buildLiveTvMonogram(channel.name) }
    val request = remember(context, resolvedUrl, channel.referer) {
        resolvedUrl?.let { buildLogoImageRequest(context, it, channel.referer) }
    }

    if (request == null) {
        LiveTvChannelMonogramBox(
            monogram = monogram,
            baseColor = baseColor,
            shape = shape,
            monogramFontSize = monogramFontSize,
            modifier = modifier
        )
        return
    }

    SubcomposeAsyncImage(
        model = request,
        imageLoader = imageLoader,
        contentDescription = channel.name,
        contentScale = ContentScale.Fit,
        onSuccess = {
            onLoadedChanged?.invoke(true)
        },
        onError = { err ->
            val cause = err.result.throwable
            if (cause !is CancellationException) {
                onLoadedChanged?.invoke(false)
                Log.w(
                    LIVE_TV_LOGO_LOG_TAG,
                    "Logo yüklenemedi [${channel.name}] url=$resolvedUrl neden=${cause.localizedMessage ?: cause.javaClass.simpleName}"
                )
            }
        },
        loading = {
            // Yüklenme anında kısa nötr placeholder (yeşil monogram flaşı olmadan)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(shape)
                    .background(
                        Brush.linearGradient(
                            listOf(
                                Color(0xFF1E293B),
                                Color(0xFF0F172A)
                            )
                        )
                    )
                    .border(
                        width = 1.dp,
                        color = Color.White.copy(alpha = 0.12f),
                        shape = shape
                    )
            )
        },
        error = {
            LiveTvChannelMonogramBox(
                monogram = monogram,
                baseColor = baseColor,
                shape = shape,
                monogramFontSize = monogramFontSize,
                modifier = Modifier.fillMaxSize()
            )
        },
        success = {
            val imageScope = this
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(shape)
                    .background(
                        Brush.linearGradient(
                            listOf(
                                Color(0xFF283548),
                                Color(0xFF1E293B)
                            )
                        )
                    )
                    .border(
                        width = 1.dp,
                        color = Color.White.copy(alpha = 0.20f),
                        shape = shape
                    )
                    .padding(logoPadding),
                contentAlignment = Alignment.Center
            ) {
                imageScope.SubcomposeAsyncImageContent(
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Fit
                )
            }
        },
        modifier = modifier.clip(shape)
    )
}

private fun createLiveTvPlayerView(context: Context, preferTextureView: Boolean): PlayerView {
    val layoutRes = if (preferTextureView) R.layout.view_exo_player else R.layout.view_exo_player_tv
    return runCatching {
        (LayoutInflater.from(context).inflate(layoutRes, null, false) as PlayerView).apply {
            useController = false
        }
    }.getOrElse {
        PlayerView(context).apply {
            useController = false
        }
    }
}

@androidx.annotation.OptIn(UnstableApi::class)
private fun applyLiveTvResizeMode(view: PlayerView?, fillMode: Boolean) {
    view?.resizeMode = if (fillMode) {
        AspectRatioFrameLayout.RESIZE_MODE_ZOOM
    } else {
        AspectRatioFrameLayout.RESIZE_MODE_FIT
    }
}

internal fun categoryDisplayLabel(category: String): String {
    val display = category
        .replace(Regex("(?i)\\s+KANALLAR[Iİıi]?$"), "")
        .replace(Regex("(?i)\\s+KANAL[Iİıi]$"), "")
        .trim()
    return when {
        display.equals("Sinema", ignoreCase = true) -> "Sinema/Dizi"
        else -> display.ifBlank { category }
    }
}

internal fun isSystemLiveTvFolder(category: String): Boolean =
    DiscoveryCatalogs.isSystemLiveTvCategory(category)

internal fun resolveFolderDisplayName(
    rawGroupTitle: String,
    renameMap: Map<String, String> = emptyMap()
): String {
    if (isSystemLiveTvFolder(rawGroupTitle)) {
        return categoryDisplayLabel(rawGroupTitle)
    }
    val direct = renameMap[rawGroupTitle]?.trim()
    if (!direct.isNullOrBlank()) return direct
    val normKey = DiscoveryCatalogs.normalizeLiveTvOrderCategoryKey(rawGroupTitle)
    val matched = renameMap.entries.firstOrNull { (k, v) ->
        v.isNotBlank() && DiscoveryCatalogs.normalizeLiveTvOrderCategoryKey(k) == normKey
    }?.value?.trim()
    if (!matched.isNullOrBlank()) return matched
    return categoryDisplayLabel(rawGroupTitle)
}

private fun formatClockTime(timeMs: Long): String {
    return SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(timeMs))
}

private fun isConfirmKeyCode(keyCode: Int): Boolean {
    return keyCode == KeyEvent.KEYCODE_DPAD_CENTER ||
        keyCode == KeyEvent.KEYCODE_ENTER ||
        keyCode == KeyEvent.KEYCODE_NUMPAD_ENTER
}

private fun isChannelUpKeyCode(keyCode: Int): Boolean {
    return keyCode == KeyEvent.KEYCODE_CHANNEL_UP || keyCode == KeyEvent.KEYCODE_PAGE_UP
}

private fun isChannelDownKeyCode(keyCode: Int): Boolean {
    return keyCode == KeyEvent.KEYCODE_CHANNEL_DOWN || keyCode == KeyEvent.KEYCODE_PAGE_DOWN
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun LiveTvTvGuide(
    isTv: Boolean = true,
    isLiveTvFullscreen: Boolean,
    onFullscreenToggle: (Boolean) -> Unit,
    liveTvViewMode: LiveTvViewMode = LiveTvViewMode.GUIDE_3COL,
    onLiveTvViewModeChange: (LiveTvViewMode) -> Unit = {},
    categories: List<String>,
    selectedCategory: String,
    channels: List<LiveTvChannel>,
    folderRenameMap: Map<String, String> = emptyMap(),
    searchQuery: String = "",
    favoriteKeySet: Set<String>,
    liveTvEpgMap: Map<String, ChannelEpgInfo>,
    onSelectCategory: (String) -> Unit,
    onPlayChannel: (LiveTvChannel) -> Unit,
    onToggleFavorite: (ContentItem) -> Unit,
    onMoveChannel: (fromChannelId: String, toChannelId: String) -> Unit,
    onMoveChannelsBatch: (channelIds: List<String>, direction: String) -> Unit,
    onDeleteChannels: (List<LiveTvChannel>) -> Unit,
    onCommitChannelOrder: (selectedCategory: String) -> Unit,
    onRenameFolder: (rawGroupTitle: String, newName: String) -> Unit = { _, _ -> },
    onMoveFolder: (rawGroupTitle: String, direction: String) -> Unit = { _, _ -> },
    onDeleteFolder: (rawGroupTitle: String) -> Unit = {},
    lastLiveTvChannelKey: String?,
    liveTvReturnScrollNonce: Int = 0,
    onLiveTvReturnScrollConsumed: () -> Unit = {},
    contentEntryFocusRequester: FocusRequester,
    onItemFocused: (FocusRequester) -> Unit = {},
    onRegisterRestoreFocus: (((() -> Boolean) -> Unit))? = null,
    onRegisterRestoreFocusTop: (((() -> Boolean) -> Unit))? = null,
    showVoiceButton: Boolean = false,
    onOpenVoiceAssistant: () -> Unit = {},
    voicePlayerControlEvent: VoicePlayerControlEvent? = null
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

    // Unified dynamic category source shared identically by 3-Column Guide, Showcase Grid, and Fullscreen Side Panel
    val dynamicCategories = remember(categories, channels) {
        val result = ArrayList<String>(categories.size + 4)
        val seen = HashSet<String>()
        if (seen.add(FAVORITES_CATEGORY.lowercase(Locale.ROOT))) {
            result.add(FAVORITES_CATEGORY)
        }
        for (cat in categories) {
            val trimmed = cat.trim()
            if (trimmed.isNotEmpty() && seen.add(trimmed.lowercase(Locale.ROOT))) {
                result.add(trimmed)
            }
        }
        for (ch in channels) {
            val trimmed = ch.category.trim()
            if (trimmed.isNotEmpty() && seen.add(trimmed.lowercase(Locale.ROOT))) {
                result.add(trimmed)
            }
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

    var clockText by remember {
        mutableStateOf(SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date()))
    }
    LaunchedEffect(Unit) {
        while (true) {
            clockText = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
            delay(15_000L)
        }
    }

    var previewChannel by remember { mutableStateOf<LiveTvChannel?>(null) }
    val activePreviewChannel = remember(previewChannel, channels) {
        val current = previewChannel ?: return@remember null
        channels.firstOrNull { it.id == current.id }
            ?: channels.firstOrNull { it.streamUrl == current.streamUrl }
            ?: current
    }

    var optionsTargetChannel by remember { mutableStateOf<LiveTvChannel?>(null) }
    var focusedChannelKey by remember { mutableStateOf<String?>(null) }
    var activeShowcasePreviewKey by remember { mutableStateOf<String?>(null) }
    var lastWatchedChannelKey by rememberSaveable { mutableStateOf<String?>(lastLiveTvChannelKey) }
    var localReturnFocusNonce by remember { mutableIntStateOf(0) }

    var isOptionsPanelOpen by remember { mutableStateOf(false) }
    var folderOptionsTarget by remember { mutableStateOf<String?>(null) }
    var folderRenameTarget by remember { mutableStateOf<String?>(null) }
    var folderDeleteTarget by remember { mutableStateOf<String?>(null) }
    var isMultiSelectMode by rememberSaveable { mutableStateOf(false) }
    var selectedChannelIds by rememberSaveable { mutableStateOf(emptySet<String>()) }
    var showDeleteConfirmDialog by remember { mutableStateOf(false) }

    val movableFolders = remember(dynamicCategories) {
        dynamicCategories.filterNot { isSystemLiveTvFolder(it) }
    }

    fun countChannelsInFolder(rawFolder: String): Int {
        val normTarget = DiscoveryCatalogs.normalizeLiveTvOrderCategoryKey(rawFolder)
        return channels.count { ch ->
            if (rawFolder.equals("Sinema", ignoreCase = true) ||
                rawFolder.equals("Sinema/Dizi", ignoreCase = true)
            ) {
                ch.category.equals("Sinema", ignoreCase = true) ||
                    ch.category.equals("Sinema/Dizi", ignoreCase = true)
            } else {
                DiscoveryCatalogs.normalizeLiveTvOrderCategoryKey(ch.category) == normTarget
            }
        }
    }

    fun openFolderOptions(rawFolder: String) {
        if (isSystemLiveTvFolder(rawFolder)) return
        isOptionsPanelOpen = false
        folderOptionsTarget = rawFolder
    }
    var isSidePanelOpen by remember { mutableStateOf(false) }
    var isInfoBarVisible by remember { mutableStateOf(false) }
    var infoBarTriggerNonce by remember { mutableIntStateOf(0) }
    var isFullscreenMuted by remember { mutableStateOf(false) }
    var isFullscreenFillMode by remember { mutableStateOf(false) }
    var isFullscreenTouchLocked by remember { mutableStateOf(false) }

    var exoPlayer by remember { mutableStateOf<ExoPlayer?>(null) }
    var preparedStreamUrl by remember { mutableStateOf<String?>(null) }
    var stoppedByLifecycle by remember { mutableStateOf(false) }
    var playerPlaybackState by remember { mutableIntStateOf(Player.STATE_IDLE) }
    var playerPlayWhenReady by remember { mutableStateOf(false) }
    var playerHasError by remember { mutableStateOf(false) }
    val liveTvOwnsKeepScreenOnFlag = remember { mutableStateOf(false) }
    var lastChannelStepEventMs by remember { mutableLongStateOf(0L) }

    var currentAttachedPlayerView by remember { mutableStateOf<PlayerView?>(null) }
    var guidePreviewPlayerView by remember { mutableStateOf<PlayerView?>(null) }
    var showcaseCardPlayerView by remember { mutableStateOf<PlayerView?>(null) }
    var fullscreenPlayerView by remember { mutableStateOf<PlayerView?>(null) }

    val channelListState = rememberLazyListState()
    val showcaseGridState = rememberLazyGridState()
    val showcaseCategoryRowState = rememberLazyListState()
    val overlayCategoryRowState = rememberLazyListState()
    val overlayChannelListState = rememberLazyListState()

    LaunchedEffect(activeCategory, dynamicCategories) {
        val catIdx = dynamicCategories.indexOf(activeCategory)
        if (catIdx >= 0) {
            runCatching { showcaseCategoryRowState.animateScrollToItem(catIdx) }
            runCatching { overlayCategoryRowState.animateScrollToItem(catIdx) }
        }
    }

    val fullscreenFocusRequester = remember { FocusRequester() }
    val optionsFirstFocusRequester = remember { FocusRequester() }
    val folderOptionsFirstFocusRequester = remember { FocusRequester() }
    val channelFocusRequesters = remember { mutableStateMapOf<String, FocusRequester>() }
    val overlayCategoryFocusRequesters = remember { mutableStateMapOf<String, FocusRequester>() }
    val overlayChannelFocusRequesters = remember { mutableStateMapOf<String, FocusRequester>() }

    fun applyLiveTvKeepScreenOn(enable: Boolean) {
        fullscreenPlayerView?.keepScreenOn = enable
        val window = context.findActivity()?.window ?: return
        if (enable) {
            if (!liveTvOwnsKeepScreenOnFlag.value) {
                window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                liveTvOwnsKeepScreenOnFlag.value = true
            }
        } else {
            if (liveTvOwnsKeepScreenOnFlag.value) {
                window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                liveTvOwnsKeepScreenOnFlag.value = false
            }
        }
    }

    // Keep lastWatchedChannelKey synced with ViewModel key if updated externally
    LaunchedEffect(lastLiveTvChannelKey) {
        if (!lastLiveTvChannelKey.isNullOrBlank() && lastWatchedChannelKey.isNullOrBlank()) {
            lastWatchedChannelKey = lastLiveTvChannelKey
        }
    }

    // Create shared ExoPlayer once (muted in preview by default) with playback state listener
    DisposableEffect(Unit) {
        val player = ExoPlayer.Builder(context).build().apply {
            volume = 0f
        }
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                playerPlaybackState = playbackState
                if (playbackState == Player.STATE_READY || playbackState == Player.STATE_BUFFERING) {
                    playerHasError = false
                }
            }

            override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
                playerPlayWhenReady = playWhenReady
            }

            override fun onPlayerError(error: PlaybackException) {
                playerHasError = true
            }
        }
        player.addListener(listener)
        exoPlayer = player
        onDispose {
            applyLiveTvKeepScreenOn(false)
            runCatching { player.removeListener(listener) }
            currentAttachedPlayerView?.player = null
            currentAttachedPlayerView = null
            guidePreviewPlayerView?.player = null
            showcaseCardPlayerView?.player = null
            fullscreenPlayerView?.keepScreenOn = false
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
        player.volume = if (fullscreen) (if (isFullscreenMuted) 0f else 1f) else 0f
        val needsPrepare = forcePrepare ||
            preparedStreamUrl != channel.streamUrl ||
            player.playbackState == Player.STATE_IDLE ||
            player.playbackState == Player.STATE_ENDED
        if (needsPrepare) {
            playerHasError = false
            player.stop()
            player.setMediaItem(MediaItem.fromUri(channel.streamUrl))
            player.prepare()
            preparedStreamUrl = channel.streamUrl
        }
        player.playWhenReady = true
        playerPlayWhenReady = true
    }

    fun switchFullscreenChannel(channel: LiveTvChannel) {
        previewChannel = channel
        lastWatchedChannelKey = DiscoveryCatalogs.liveTvChannelStableKey(channel)
        infoBarTriggerNonce += 1
    }

    fun stepFullscreenChannel(delta: Int) {
        val list = filteredChannels.ifEmpty { channels }
        if (list.isEmpty()) return
        if (list.size == 1) {
            infoBarTriggerNonce += 1
            return
        }
        val currentId = activePreviewChannel?.id
        val currentIdx = list.indexOfFirst { it.id == currentId }
        val nextIdx = if (currentIdx < 0) {
            0
        } else {
            ((currentIdx + delta) % list.size + list.size) % list.size
        }
        switchFullscreenChannel(list[nextIdx])
    }

    fun enterFullscreen(channel: LiveTvChannel) {
        val key = DiscoveryCatalogs.liveTvChannelStableKey(channel)
        lastWatchedChannelKey = key
        previewChannel = channel
        activeShowcasePreviewKey = null
        isSidePanelOpen = false
        isOptionsPanelOpen = false
        isFullscreenTouchLocked = false
        infoBarTriggerNonce += 1
        detachPlayerFrom(guidePreviewPlayerView)
        detachPlayerFrom(showcaseCardPlayerView)
        showcaseCardPlayerView = null
        exoPlayer?.volume = if (isFullscreenMuted) 0f else 1f
        prepareAndPlayChannel(channel, fullscreen = true)
        onFullscreenToggle(true)
    }

    fun exitFullscreenToActiveMode() {
        isSidePanelOpen = false
        isInfoBarVisible = false
        isOptionsPanelOpen = false
        isFullscreenTouchLocked = false
        isFullscreenMuted = false
        applyLiveTvKeepScreenOn(false)
        detachPlayerFrom(fullscreenPlayerView)
        exoPlayer?.volume = 0f
        activeShowcasePreviewKey = null
        localReturnFocusNonce += 1
        onFullscreenToggle(false)
    }

    // Fire TV / Android TV screensaver & standby prevention while Live TV fullscreen is actively playing/buffering
    val shouldKeepScreenOn = isLiveTvFullscreen &&
        !stoppedByLifecycle &&
        !playerHasError &&
        playerPlayWhenReady &&
        playerPlaybackState != Player.STATE_ENDED &&
        playerPlaybackState != Player.STATE_IDLE

    LaunchedEffect(shouldKeepScreenOn, fullscreenPlayerView) {
        applyLiveTvKeepScreenOn(shouldKeepScreenOn)
    }

    // Lifecycle observer: ON_STOP stops playback & clears keepScreenOn; ON_START safely re-prepares active stream
    val latestIsFullscreen by rememberUpdatedState(isLiveTvFullscreen)
    val latestViewMode by rememberUpdatedState(liveTvViewMode)
    val latestPreviewChannel by rememberUpdatedState(activePreviewChannel)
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
                    stoppedByLifecycle = true
                    applyLiveTvKeepScreenOn(false)
                    exoPlayer?.stop()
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
        if (liveTvViewMode == LiveTvViewMode.GUIDE_3COL && activePreviewChannel == null && filteredChannels.isNotEmpty()) {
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

    // Volume & surface handoff on fullscreen transitions (0f in preview, 1f/muted in fullscreen, 0f on return)
    LaunchedEffect(isLiveTvFullscreen, exoPlayer, fullscreenPlayerView, guidePreviewPlayerView, liveTvViewMode) {
        val player = exoPlayer ?: return@LaunchedEffect
        if (isLiveTvFullscreen) {
            detachPlayerFrom(guidePreviewPlayerView)
            detachPlayerFrom(showcaseCardPlayerView)
            showcaseCardPlayerView = null
            activeShowcasePreviewKey = null
            if (fullscreenPlayerView != null) {
                attachPlayerTo(fullscreenPlayerView)
                applyLiveTvResizeMode(fullscreenPlayerView, isFullscreenFillMode)
            }
            player.volume = if (isFullscreenMuted) 0f else 1f
            activePreviewChannel?.let { ch ->
                prepareAndPlayChannel(ch, fullscreen = true)
            }
        } else {
            applyLiveTvKeepScreenOn(false)
            detachPlayerFrom(fullscreenPlayerView)
            player.volume = 0f
            isSidePanelOpen = false
            isInfoBarVisible = false
            isFullscreenTouchLocked = false
            isFullscreenMuted = false
            if (liveTvViewMode == LiveTvViewMode.GUIDE_3COL) {
                if (guidePreviewPlayerView != null) {
                    attachPlayerTo(guidePreviewPlayerView)
                }
                activePreviewChannel?.let { ch ->
                    prepareAndPlayChannel(ch, fullscreen = false)
                }
            }
        }
    }

    LaunchedEffect(isLiveTvFullscreen, isFullscreenMuted, exoPlayer) {
        if (isLiveTvFullscreen) {
            exoPlayer?.volume = if (isFullscreenMuted) 0f else 1f
        }
    }

    var lastAppliedVoiceControlNonce by remember { mutableLongStateOf(0L) }
    LaunchedEffect(voicePlayerControlEvent, exoPlayer, isLiveTvFullscreen) {
        val evt = voicePlayerControlEvent ?: return@LaunchedEffect
        if (!isLiveTvFullscreen) return@LaunchedEffect
        val player = exoPlayer ?: return@LaunchedEffect
        if (evt.nonce <= lastAppliedVoiceControlNonce) return@LaunchedEffect
        lastAppliedVoiceControlNonce = evt.nonce
        when (evt.action) {
            VoicePlayerAction.MUTE -> {
                isFullscreenMuted = true
                player.volume = 0f
            }
            VoicePlayerAction.UNMUTE -> {
                isFullscreenMuted = false
                player.volume = 1f
            }
            VoicePlayerAction.PAUSE -> {
                player.playWhenReady = false
            }
            VoicePlayerAction.RESUME -> {
                player.playWhenReady = true
            }
            else -> Unit
        }
    }

    LaunchedEffect(isFullscreenFillMode, fullscreenPlayerView) {
        applyLiveTvResizeMode(fullscreenPlayerView, isFullscreenFillMode)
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

    // Prepare & play when activePreviewChannel changes in Fullscreen or Guide mode
    LaunchedEffect(activePreviewChannel?.streamUrl, isLiveTvFullscreen, liveTvViewMode) {
        val ch = activePreviewChannel ?: return@LaunchedEffect
        if (isLiveTvFullscreen || liveTvViewMode == LiveTvViewMode.GUIDE_3COL) {
            prepareAndPlayChannel(ch, fullscreen = isLiveTvFullscreen)
        }
    }

    // Debounced preview: 500ms in Mode A (GUIDE_3COL), 600ms single-card in Mode B (SHOWCASE_GRID)
    LaunchedEffect(focusedChannelKey, liveTvViewMode, isLiveTvFullscreen, activeCategory, filteredChannels) {
        if (isLiveTvFullscreen) return@LaunchedEffect
        val key = focusedChannelKey
        if (liveTvViewMode == LiveTvViewMode.SHOWCASE_GRID) {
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
            if (ch != null && ch.id != activePreviewChannel?.id) {
                previewChannel = ch
            }
        }
    }

    // Show fullscreen Info Bar & Top-Right Clock/Logo Badge for 3 seconds on TV (3.5s on touch) on channel change or trigger
    LaunchedEffect(activePreviewChannel?.id, infoBarTriggerNonce, isLiveTvFullscreen, isSidePanelOpen, isFullscreenTouchLocked) {
        if (isLiveTvFullscreen && !isSidePanelOpen) {
            isInfoBarVisible = true
            delay(if (isTv) 3000L else 3500L)
            isInfoBarVisible = false
        }
    }

    // Side panel focus & scroll transfer when opened in fullscreen
    LaunchedEffect(isSidePanelOpen) {
        if (!isSidePanelOpen || !isLiveTvFullscreen) return@LaunchedEffect
        val activeCatIdx = dynamicCategories.indexOfFirst { it == activeCategory }.coerceAtLeast(0)
        runCatching { overlayCategoryRowState.scrollToItem(activeCatIdx) }

        val activeChIdx = activePreviewChannel?.let { cur ->
            filteredChannels.indexOfFirst { it.id == cur.id }
        }?.takeIf { it >= 0 } ?: 0

        if (filteredChannels.isNotEmpty()) {
            runCatching { overlayChannelListState.scrollToItem(activeChIdx) }
            val targetKey = DiscoveryCatalogs.liveTvChannelStableKey(filteredChannels[activeChIdx])
            repeat(10) { attempt ->
                delay(if (attempt == 0) 60L else 40L)
                val chReq = overlayChannelFocusRequesters[targetKey]
                if (chReq != null && chReq.safeRequestFocus()) return@LaunchedEffect
                val firstKey = filteredChannels.firstOrNull()?.let { DiscoveryCatalogs.liveTvChannelStableKey(it) }
                val firstReq = firstKey?.let { overlayChannelFocusRequesters[it] }
                if (firstReq != null && firstReq.safeRequestFocus()) return@LaunchedEffect
            }
        }
        repeat(6) { attempt ->
            delay(if (attempt == 0) 50L else 40L)
            val catReq = overlayCategoryFocusRequesters[activeCategory]
                ?: dynamicCategories.firstOrNull()?.let { overlayCategoryFocusRequesters[it] }
            if (catReq != null && catReq.safeRequestFocus()) return@LaunchedEffect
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
        if (isTv) {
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
        }
        if (hasLocalReturn) localReturnFocusNonce = 0
        if (hasExternalReturn) onLiveTvReturnScrollConsumed()
    }

    // Back handler priority: Folder Options -> Channel Options -> Side Panel (stays fullscreen) -> Exit Fullscreen
    BackHandler(enabled = folderOptionsTarget != null || isOptionsPanelOpen || isSidePanelOpen || isLiveTvFullscreen) {
        when {
            folderOptionsTarget != null -> {
                folderOptionsTarget = null
                if (isLiveTvFullscreen && !isSidePanelOpen && isTv) {
                    scope.launch {
                        delay(50L)
                        fullscreenFocusRequester.safeRequestFocus()
                    }
                }
            }
            isOptionsPanelOpen -> {
                isOptionsPanelOpen = false
                if (isLiveTvFullscreen && !isSidePanelOpen && isTv) {
                    scope.launch {
                        delay(50L)
                        fullscreenFocusRequester.safeRequestFocus()
                    }
                }
            }
            isSidePanelOpen -> {
                isSidePanelOpen = false
                if (isTv) {
                    scope.launch {
                        delay(50L)
                        fullscreenFocusRequester.safeRequestFocus()
                    }
                }
            }
            isLiveTvFullscreen -> {
                if (!isTv && isFullscreenTouchLocked) {
                    isFullscreenTouchLocked = false
                    infoBarTriggerNonce += 1
                } else {
                    exitFullscreenToActiveMode()
                }
            }
        }
    }

    val entryTargetKey = remember(filteredChannels, lastWatchedChannelKey, lastLiveTvChannelKey, activePreviewChannel) {
        val candidate = lastWatchedChannelKey ?: lastLiveTvChannelKey ?: activePreviewChannel?.let {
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

    val browseContainerPaddingModifier = if (isTv) {
        Modifier.tvSafeOverscanPadding(isTv = true, horizontal = 14.dp, vertical = 6.dp)
    } else {
        Modifier
            .windowInsetsPadding(
                WindowInsets.safeDrawing.only(
                    WindowInsetsSides.Top + WindowInsetsSides.End + WindowInsetsSides.Bottom
                )
            )
            .padding(horizontal = 10.dp, vertical = 4.dp)
    }

    Box(modifier = Modifier.fillMaxSize()) {
        if (!isLiveTvFullscreen) {
            if (liveTvViewMode == LiveTvViewMode.SHOWCASE_GRID) {
                // --- MODE B: SHOWCASE GRID (GÖRSEL VİTRİN - 2 TOP ROWS + EXACT 3x2 GRID) ---
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xFF070B19))
                        .then(browseContainerPaddingModifier)
                ) {
                    if (isMultiSelectMode) {
                        LiveTvMultiSelectActionBar(
                            isTv = isTv,
                            selectedCount = selectedChannelIds.size,
                            onSelectAll = {
                                if (selectedChannelIds.size == filteredChannels.size) {
                                    selectedChannelIds = emptySet()
                                } else {
                                    selectedChannelIds = filteredChannels.map { it.id }.toSet()
                                }
                            },
                            onMove = { dir ->
                                onMoveChannelsBatch(selectedChannelIds.toList(), dir)
                                selectedChannelIds = emptySet()
                                isMultiSelectMode = false
                            },
                            onDelete = { showDeleteConfirmDialog = true },
                            onCancel = {
                                selectedChannelIds = emptySet()
                                isMultiSelectMode = false
                            }
                        )
                    } else {
                        // Row 1: Left "Canlı TV" | Right Clock + Wi-Fi + FALCON TV + View Switch Icon ONLY
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp, vertical = if (isTv) 2.dp else 0.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Canlı TV",
                                color = Color.White,
                                fontSize = if (isTv) 22.sp else 18.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            LiveTvTopRightActions(
                                isTv = isTv,
                                clockText = clockText,
                                liveTvViewMode = liveTvViewMode,
                                onToggleViewMode = {
                                    onLiveTvViewModeChange(LiveTvViewMode.GUIDE_3COL)
                                },
                                showVoiceButton = showVoiceButton,
                                onOpenVoiceAssistant = onOpenVoiceAssistant
                            )
                        }
                    }

                    // Row 2: Full-width horizontally scrollable dynamic category chips
                    LazyRow(
                        state = showcaseCategoryRowState,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = if (isTv) 4.dp else 2.dp, bottom = if (isTv) 4.dp else 2.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(if (isTv) 8.dp else 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        itemsIndexed(
                            items = dynamicCategories,
                            key = { _, cat -> "showcase_cat_$cat" }
                        ) { _, cat ->
                            val isSelected = cat == activeCategory
                            val isSystemFolder = isSystemLiveTvFolder(cat)
                            val chipShape = RoundedCornerShape(18.dp)
                            var isChipFocused by remember { mutableStateOf(false) }
                            var catLongPressHandled by remember(cat) { mutableStateOf(false) }
                            Box(
                                modifier = Modifier
                                    .tvFocusHighlight(
                                        shape = chipShape,
                                        borderColor = ELECTRIC_BLUE,
                                        borderWidth = 2.dp,
                                        scaleOnFocus = 1.04f,
                                        isTv = isTv
                                    )
                                    .onFocusChanged { isChipFocused = it.isFocused }
                                    .onPreviewKeyEvent { ev ->
                                        if (isSystemFolder || !isConfirmKeyCode(ev.nativeKeyEvent.keyCode)) {
                                            return@onPreviewKeyEvent false
                                        }
                                        when (ev.type) {
                                            KeyEventType.KeyDown -> {
                                                val heldMs = ev.nativeKeyEvent.eventTime - ev.nativeKeyEvent.downTime
                                                if (ev.nativeKeyEvent.isLongPress || heldMs >= LONG_PRESS_THRESHOLD_MS) {
                                                    if (!catLongPressHandled) {
                                                        catLongPressHandled = true
                                                        openFolderOptions(cat)
                                                    }
                                                    true
                                                } else {
                                                    if (ev.nativeKeyEvent.repeatCount == 0) {
                                                        catLongPressHandled = false
                                                    }
                                                    false
                                                }
                                            }
                                            KeyEventType.KeyUp -> {
                                                if (catLongPressHandled) {
                                                    catLongPressHandled = false
                                                    true
                                                } else {
                                                    selectCategoryInternal(cat)
                                                    true
                                                }
                                            }
                                            else -> false
                                        }
                                    }
                                    .clip(chipShape)
                                    .background(
                                        when {
                                            isChipFocused -> ELECTRIC_BLUE_FILL
                                            isSelected -> Color(0xCC007AFF)
                                            else -> Color(0x1EFFFFFF)
                                        }
                                    )
                                    .border(
                                        width = if (isSelected || isChipFocused) 1.5.dp else 1.dp,
                                        color = if (isSelected || isChipFocused) ELECTRIC_BLUE else Color.White.copy(alpha = 0.14f),
                                        shape = chipShape
                                    )
                                    .combinedClickable(
                                        onClick = { selectCategoryInternal(cat) },
                                        onLongClick = if (!isSystemFolder) {
                                            { openFolderOptions(cat) }
                                        } else {
                                            null
                                        }
                                    )
                                    .padding(
                                        horizontal = if (isTv) 14.dp else 11.dp,
                                        vertical = if (isTv) 6.dp else 5.dp
                                    )
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (cat == FAVORITES_CATEGORY) {
                                        Icon(
                                            imageVector = Icons.Default.Star,
                                            contentDescription = null,
                                            tint = if (isSelected || isChipFocused) Color(0xFFFDE047) else Color(0xFFFBBF24),
                                            modifier = Modifier
                                                .size(if (isTv) 14.dp else 12.dp)
                                                .padding(end = 4.dp)
                                        )
                                    }
                                    Text(
                                        text = resolveFolderDisplayName(cat, folderRenameMap),
                                        color = if (isSelected || isChipFocused) Color.White else Color(0xFFCBD5E1),
                                        fontSize = if (isTv) 13.sp else 11.sp,
                                        fontWeight = if (isSelected || isChipFocused) FontWeight.Bold else FontWeight.Medium,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }

                    // Exact 3x2 Showcase Grid + bottom-right hint bar
                    BoxWithConstraints(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    ) {
                        val rowSpacing = if (isTv) 12.dp else 8.dp
                        val colSpacing = if (isTv) 14.dp else 10.dp
                        val gridVerticalPad = if (isTv) 8.dp else 6.dp
                        val gridHorizontalPad = if (isTv) 10.dp else 6.dp
                        val hintRowHeight = if (isTv) 22.dp else 18.dp
                        val availableGridHeight = (maxHeight - hintRowHeight).coerceAtLeast(140.dp)
                        val rawRowHeight = (availableGridHeight - rowSpacing - (gridVerticalPad * 2)) / 2f
                        val cardHeight = if (maxHeight < 480.dp) {
                            rawRowHeight.coerceAtLeast(136.dp)
                        } else {
                            rawRowHeight.coerceAtLeast(120.dp)
                        }

                        Column(modifier = Modifier.fillMaxSize()) {
                            if (filteredChannels.isEmpty()) {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxWidth()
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
                                        fontSize = if (isTv) 16.sp else 13.sp
                                    )
                                }
                            } else {
                                LazyVerticalGrid(
                                    columns = GridCells.Fixed(3),
                                    state = showcaseGridState,
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxWidth(),
                                    contentPadding = PaddingValues(
                                        horizontal = gridHorizontalPad,
                                        vertical = gridVerticalPad
                                    ),
                                    horizontalArrangement = Arrangement.spacedBy(colSpacing),
                                    verticalArrangement = Arrangement.spacedBy(rowSpacing)
                                ) {
                                    gridItemsIndexed(
                                        items = filteredChannels,
                                        key = { _, ch -> "showcase_${ch.id}" }
                                    ) { _, channel ->
                                        val stableKey = DiscoveryCatalogs.liveTvChannelStableKey(channel)
                                        val cardRequester = remember(stableKey) { FocusRequester() }
                                        val isEntryTarget = stableKey == entryTargetKey
                                        val isFav = isChannelFavorite(channel, favoriteKeySet)
                                        val resolvedEpg = resolveChannelEpg(channel, liveTvEpgMap, epgNowMs)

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
                                            isTv = isTv,
                                            channel = channel,
                                            cardHeight = cardHeight,
                                            isFavorite = isFav,
                                            epgInfo = resolvedEpg.info,
                                            activeProgram = resolvedEpg.activeProgram,
                                            nextProgram = resolvedEpg.nextProgram,
                                            epgNowMs = epgNowMs,
                                            showLivePreview = showLivePreview,
                                            isMultiSelectMode = isMultiSelectMode,
                                            isSelected = selectedChannelIds.contains(channel.id),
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
                                                if (isMultiSelectMode) {
                                                    val nextSet = selectedChannelIds.toMutableSet()
                                                    if (!nextSet.add(channel.id)) nextSet.remove(channel.id)
                                                    selectedChannelIds = nextSet
                                                } else {
                                                    enterFullscreen(channel)
                                                }
                                            },
                                            onLongPress = {
                                                optionsTargetChannel = channel
                                                isOptionsPanelOpen = true
                                            }
                                        )
                                    }
                                }
                            }

                            // Bottom-right hint bar
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(hintRowHeight)
                                    .padding(horizontal = gridHorizontalPad),
                                horizontalArrangement = Arrangement.End,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (isTv) {
                                        "OK: İzle • OK (Basılı Tut): Seçenekler"
                                    } else {
                                        "Dokun: İzle • Basılı Tut: Seçenekler"
                                    },
                                    color = Color(0xFF94A3B8),
                                    fontSize = if (isTv) 11.sp else 10.sp,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            } else {
                // --- MODE A: 3-COLUMN MASTER-DETAIL GUIDE (3 SÜTUNLU REHBER) ---
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xFF070B19))
                        .then(browseContainerPaddingModifier)
                ) {
                    if (isMultiSelectMode) {
                        LiveTvMultiSelectActionBar(
                            isTv = isTv,
                            selectedCount = selectedChannelIds.size,
                            onSelectAll = {
                                if (selectedChannelIds.size == filteredChannels.size) {
                                    selectedChannelIds = emptySet()
                                } else {
                                    selectedChannelIds = filteredChannels.map { it.id }.toSet()
                                }
                            },
                            onMove = { dir ->
                                onMoveChannelsBatch(selectedChannelIds.toList(), dir)
                                selectedChannelIds = emptySet()
                                isMultiSelectMode = false
                            },
                            onDelete = { showDeleteConfirmDialog = true },
                            onCancel = {
                                selectedChannelIds = emptySet()
                                isMultiSelectMode = false
                            }
                        )
                    }
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    ) {
                    // Left Column: Categories
                    Column(
                        modifier = Modifier
                            .weight(if (isTv) 0.21f else 0.23f)
                            .fillMaxHeight()
                            .padding(
                                horizontal = if (isTv) 10.dp else 6.dp,
                                vertical = if (isTv) 10.dp else 6.dp
                            )
                    ) {
                        Text(
                            text = "Canlı TV",
                            color = Color.White,
                            fontSize = if (isTv) 22.sp else 17.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(if (isTv) 12.dp else 6.dp))
                        LazyColumn(
                            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 4.dp),
                            verticalArrangement = Arrangement.spacedBy(if (isTv) 6.dp else 4.dp)
                        ) {
                            itemsIndexed(
                                items = dynamicCategories,
                                key = { _, cat -> "guide_cat_$cat" }
                            ) { _, cat ->
                                val isSelected = cat == activeCategory
                                val isSystemFolder = isSystemLiveTvFolder(cat)
                                var isFocused by remember { mutableStateOf(false) }
                                var catLongPressHandled by remember(cat) { mutableStateOf(false) }
                                val catShape = RoundedCornerShape(10.dp)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .tvFocusHighlight(
                                            shape = catShape,
                                            borderColor = ELECTRIC_BLUE,
                                            borderWidth = 2.dp,
                                            scaleOnFocus = 1.03f,
                                            isTv = isTv
                                        )
                                        .onFocusChanged {
                                            isFocused = it.isFocused
                                            if (it.isFocused && isTv) selectCategoryInternal(cat)
                                        }
                                        .onPreviewKeyEvent { ev ->
                                            if (isSystemFolder || !isConfirmKeyCode(ev.nativeKeyEvent.keyCode)) {
                                                return@onPreviewKeyEvent false
                                            }
                                            when (ev.type) {
                                                KeyEventType.KeyDown -> {
                                                    val heldMs = ev.nativeKeyEvent.eventTime - ev.nativeKeyEvent.downTime
                                                    if (ev.nativeKeyEvent.isLongPress || heldMs >= LONG_PRESS_THRESHOLD_MS) {
                                                        if (!catLongPressHandled) {
                                                            catLongPressHandled = true
                                                            openFolderOptions(cat)
                                                        }
                                                        true
                                                    } else {
                                                        if (ev.nativeKeyEvent.repeatCount == 0) {
                                                            catLongPressHandled = false
                                                        }
                                                        false
                                                    }
                                                }
                                                KeyEventType.KeyUp -> {
                                                    if (catLongPressHandled) {
                                                        catLongPressHandled = false
                                                        true
                                                    } else {
                                                        selectCategoryInternal(cat)
                                                        true
                                                    }
                                                }
                                                else -> false
                                            }
                                        }
                                        .clip(catShape)
                                        .background(
                                            when {
                                                isFocused -> ELECTRIC_BLUE_FILL
                                                isSelected -> Color(0x40007AFF)
                                                else -> Color.Transparent
                                            }
                                        )
                                        .combinedClickable(
                                            onClick = { selectCategoryInternal(cat) },
                                            onLongClick = if (!isSystemFolder) {
                                                { openFolderOptions(cat) }
                                            } else {
                                                null
                                            }
                                        )
                                        .padding(
                                            horizontal = if (isTv) 12.dp else 8.dp,
                                            vertical = if (isTv) 10.dp else 7.dp
                                        ),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (cat == FAVORITES_CATEGORY) {
                                        Icon(
                                            imageVector = Icons.Default.Star,
                                            contentDescription = null,
                                            tint = Color(0xFFFACC15),
                                            modifier = Modifier
                                                .size(if (isTv) 15.dp else 13.dp)
                                                .padding(end = 5.dp)
                                        )
                                    }
                                    Text(
                                        text = resolveFolderDisplayName(cat, folderRenameMap),
                                        color = if (isFocused || isSelected) Color.White else Color(0xFF94A3B8),
                                        fontSize = if (isTv) 14.sp else 12.sp,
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
                            .weight(if (isTv) 0.43f else 0.42f)
                            .fillMaxHeight()
                            .padding(vertical = if (isTv) 10.dp else 6.dp)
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
                                    fontSize = if (isTv) 15.sp else 13.sp
                                )
                            }
                        } else {
                            LazyColumn(
                                state = channelListState,
                                contentPadding = PaddingValues(
                                    start = if (isTv) 10.dp else 6.dp,
                                    end = if (isTv) 10.dp else 6.dp,
                                    top = 4.dp,
                                    bottom = if (isTv) 100.dp else 40.dp
                                ),
                                verticalArrangement = Arrangement.spacedBy(if (isTv) 8.dp else 6.dp)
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
                                    val resolvedEpg = resolveChannelEpg(channel, liveTvEpgMap, epgNowMs)
                                    val isSelectedPreview = activePreviewChannel?.id == channel.id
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
                                                borderColor = ELECTRIC_BLUE,
                                                borderWidth = 2.dp,
                                                scaleOnFocus = 1.02f,
                                                isTv = isTv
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
                                                        } else if (isMultiSelectMode) {
                                                            val nextSet = selectedChannelIds.toMutableSet()
                                                            if (!nextSet.add(channel.id)) nextSet.remove(channel.id)
                                                            selectedChannelIds = nextSet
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
                                            .background(
                                                when {
                                                    isFocused -> Color(0x44007AFF)
                                                    isSelectedPreview -> Color(0x28007AFF)
                                                    else -> Color(0x1AFFFFFF)
                                                }
                                            )
                                            .combinedClickable(
                                                onClick = {
                                                    if (isMultiSelectMode) {
                                                        val nextSet = selectedChannelIds.toMutableSet()
                                                        if (!nextSet.add(channel.id)) nextSet.remove(channel.id)
                                                        selectedChannelIds = nextSet
                                                    } else {
                                                        enterFullscreen(channel)
                                                    }
                                                },
                                                onLongClick = {
                                                    optionsTargetChannel = channel
                                                    isOptionsPanelOpen = true
                                                }
                                            )
                                            .padding(if (isTv) 10.dp else 7.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        if (isMultiSelectMode) {
                                            val isChecked = selectedChannelIds.contains(channel.id)
                                            if (isChecked) {
                                                Icon(
                                                    imageVector = Icons.Default.CheckCircle,
                                                    contentDescription = "Seçili",
                                                    tint = ELECTRIC_BLUE,
                                                    modifier = Modifier.size(20.dp).padding(end = 6.dp)
                                                )
                                            } else {
                                                Box(modifier = Modifier.padding(end = 6.dp).size(14.dp).border(1.5.dp, Color.White.copy(alpha=0.5f), CircleShape))
                                            }
                                        }
                                        LiveTvChannelLogo(
                                            channel = channel,
                                            epgInfo = resolvedEpg.info,
                                            modifier = Modifier.size(if (isTv) 44.dp else 34.dp),
                                            shape = RoundedCornerShape(7.dp),
                                            monogramFontSize = if (isTv) 12.sp else 10.sp,
                                            logoPadding = if (isTv) 4.dp else 3.dp
                                        )
                                        Spacer(modifier = Modifier.width(if (isTv) 12.dp else 8.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text(
                                                    text = channel.name,
                                                    color = Color.White,
                                                    fontSize = if (isTv) 15.sp else 13.sp,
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
                                                        modifier = Modifier.size(if (isTv) 14.dp else 12.dp)
                                                    )
                                                }
                                            }
                                            Text(
                                                text = resolvedEpg.activeProgram?.title ?: "Program bilgisi yok",
                                                color = Color(0xFFCBD5E1),
                                                fontSize = if (isTv) 12.sp else 10.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Right Column: Header + Live Preview + Active & Upcoming EPG (3-4 programs)
                    Column(
                        modifier = Modifier
                            .weight(if (isTv) 0.36f else 0.35f)
                            .fillMaxHeight()
                            .padding(
                                horizontal = if (isTv) 12.dp else 6.dp,
                                vertical = if (isTv) 10.dp else 6.dp
                            )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Spacer(modifier = Modifier.weight(1f))
                            LiveTvTopRightActions(
                                isTv = isTv,
                                clockText = clockText,
                                liveTvViewMode = liveTvViewMode,
                                onToggleViewMode = {
                                    onLiveTvViewModeChange(LiveTvViewMode.SHOWCASE_GRID)
                                },
                                compact = true,
                                showVoiceButton = showVoiceButton,
                                onOpenVoiceAssistant = onOpenVoiceAssistant
                            )
                        }
                        Spacer(modifier = Modifier.height(if (isTv) 10.dp else 6.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(16f / 9f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color.Black)
                                .clickable(enabled = activePreviewChannel != null) {
                                    activePreviewChannel?.let { enterFullscreen(it) }
                                }
                        ) {
                            AndroidView(
                                factory = { ctx ->
                                    createLiveTvPlayerView(ctx, preferTextureView = true).apply {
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
                        Spacer(modifier = Modifier.height(if (isTv) 10.dp else 6.dp))
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState())
                        ) {
                            activePreviewChannel?.let { ch ->
                                val resolvedEpg = resolveChannelEpg(ch, liveTvEpgMap, epgNowMs)
                                val activeProg = resolvedEpg.activeProgram
                                val upcomingList = resolvedEpg.upcomingPrograms.take(4)

                                Text(
                                    text = ch.name,
                                    color = Color.White,
                                    fontSize = if (isTv) 18.sp else 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    text = activeProg?.title ?: "Program bilgisi yok",
                                    color = Color(0xFFE2E8F0),
                                    fontSize = if (isTv) 13.sp else 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (activeProg != null) {
                                    Spacer(modifier = Modifier.height(5.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = activeProg.timeRangeLabel(),
                                            color = ELECTRIC_BLUE,
                                            fontSize = if (isTv) 11.sp else 10.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(3.dp)
                                                .clip(RoundedCornerShape(2.dp))
                                                .background(Color.White.copy(alpha = 0.2f))
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth(activeProg.progressAt(epgNowMs))
                                                    .fillMaxHeight()
                                                    .background(ELECTRIC_BLUE)
                                            )
                                        }
                                    }
                                }
                                if (upcomingList.isNotEmpty()) {
                                    Spacer(modifier = Modifier.height(if (isTv) 10.dp else 6.dp))
                                    Text(
                                        text = "Sıradaki Programlar",
                                        color = Color(0xFF94A3B8),
                                        fontSize = if (isTv) 11.sp else 10.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    upcomingList.forEach { prog ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 2.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = formatClockTime(prog.startTime),
                                                color = ELECTRIC_BLUE,
                                                fontSize = if (isTv) 11.sp else 10.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                modifier = Modifier.width(if (isTv) 42.dp else 36.dp)
                                            )
                                            Text(
                                                text = prog.title,
                                                color = Color(0xFFCBD5E1),
                                                fontSize = if (isTv) 12.sp else 10.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                }
            }
        } else {
            // --- FULLSCREEN MODE ---
            val fullscreenOverlayInsetsModifier = if (isTv) {
                Modifier.padding(28.dp)
            } else {
                Modifier
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(14.dp)
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black)
                    .onPreviewKeyEvent { ev ->
                        val keyCode = ev.nativeKeyEvent.keyCode
                        // Remote CH+/CH- (and PAGE_UP/PAGE_DOWN) direct channel zapping in fullscreen
                        if (isChannelUpKeyCode(keyCode) || isChannelDownKeyCode(keyCode)) {
                            if (ev.type == KeyEventType.KeyDown) {
                                val now = ev.nativeKeyEvent.eventTime
                                val isInitial = ev.nativeKeyEvent.repeatCount == 0
                                if (isInitial || (now - lastChannelStepEventMs) >= CHANNEL_REPEAT_THROTTLE_MS) {
                                    lastChannelStepEventMs = now
                                    if (isOptionsPanelOpen) isOptionsPanelOpen = false
                                    stepFullscreenChannel(if (isChannelUpKeyCode(keyCode)) +1 else -1)
                                }
                            }
                            return@onPreviewKeyEvent true
                        }
                        false
                    }
            ) {
                // Background Fullscreen Video & Key Listener (disabled from stealing focus while Side Panel or Options is open)
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .focusProperties {
                            canFocus = !isSidePanelOpen && !isOptionsPanelOpen
                        }
                        .focusRequester(fullscreenFocusRequester)
                        .focusable(enabled = !isSidePanelOpen && !isOptionsPanelOpen)
                        .onPreviewKeyEvent { ev ->
                            if (isSidePanelOpen || isOptionsPanelOpen) return@onPreviewKeyEvent false
                            val keyCode = ev.nativeKeyEvent.keyCode
                            if (ev.type == KeyEventType.KeyUp) {
                                when (keyCode) {
                                    KeyEvent.KEYCODE_DPAD_LEFT,
                                    KeyEvent.KEYCODE_DPAD_CENTER,
                                    KeyEvent.KEYCODE_ENTER,
                                    KeyEvent.KEYCODE_NUMPAD_ENTER -> {
                                        isSidePanelOpen = true
                                        true
                                    }
                                    KeyEvent.KEYCODE_DPAD_UP -> {
                                        stepFullscreenChannel(-1)
                                        true
                                    }
                                    KeyEvent.KEYCODE_DPAD_DOWN -> {
                                        stepFullscreenChannel(+1)
                                        true
                                    }
                                    else -> false
                                }
                            } else {
                                false
                            }
                        }
                        .then(
                            if (!isTv) {
                                Modifier.clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null
                                ) {
                                    if (isSidePanelOpen) {
                                        isSidePanelOpen = false
                                    } else if (isInfoBarVisible) {
                                        isInfoBarVisible = false
                                    } else {
                                        infoBarTriggerNonce += 1
                                        isInfoBarVisible = true
                                    }
                                }
                            } else {
                                Modifier
                            }
                        )
                ) {
                    AndroidView(
                        factory = { ctx ->
                            createLiveTvPlayerView(ctx, preferTextureView = !isTv).apply {
                                fullscreenPlayerView = this
                                keepScreenOn = shouldKeepScreenOn
                                applyLiveTvResizeMode(this, isFullscreenFillMode)
                                if (isLiveTvFullscreen) {
                                    attachPlayerTo(this)
                                    exoPlayer?.volume = if (isFullscreenMuted) 0f else 1f
                                }
                            }
                        },
                        update = { view ->
                            fullscreenPlayerView = view
                            view.keepScreenOn = shouldKeepScreenOn
                            applyLiveTvResizeMode(view, isFullscreenFillMode)
                            if (isLiveTvFullscreen) {
                                attachPlayerTo(view)
                                exoPlayer?.volume = if (isFullscreenMuted) 0f else 1f
                            } else {
                                detachPlayerFrom(view)
                            }
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                    DisposableEffect(Unit) {
                        onDispose {
                            fullscreenPlayerView?.keepScreenOn = false
                            detachPlayerFrom(fullscreenPlayerView)
                            fullscreenPlayerView = null
                        }
                    }
                }

                // Mobile Touch Fullscreen Locked Unlock Pill (!isTv)
                if (!isTv) {
                    AnimatedVisibility(
                        visible = isFullscreenTouchLocked && isInfoBarVisible && !isSidePanelOpen,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .then(fullscreenOverlayInsetsModifier)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Color(0xDE070B19),
                            border = BorderStroke(1.dp, ELECTRIC_BLUE.copy(alpha = 0.55f)),
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    isFullscreenTouchLocked = false
                                    infoBarTriggerNonce += 1
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Lock,
                                    contentDescription = "Kilidi Aç",
                                    tint = ELECTRIC_BLUE,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Kilidi Aç",
                                    color = Color.White,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }

                // Mobile Landscape Touch Fullscreen 3-Region Non-Overlapping Overlay (!isTv)
                if (!isTv) {
                    AnimatedVisibility(
                        visible = isInfoBarVisible && !isSidePanelOpen && !isFullscreenTouchLocked,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        val currentIdx = remember(activePreviewChannel, filteredChannels) {
                            val curr = activePreviewChannel ?: return@remember -1
                            val byId = filteredChannels.indexOfFirst { it.id == curr.id }
                            if (byId >= 0) byId else filteredChannels.indexOfFirst {
                                it.name == curr.name && it.playlistId == curr.playlistId
                            }
                        }
                        val previousChannel = if (currentIdx > 0) filteredChannels[currentIdx - 1] else null
                        val nextChannel = if (currentIdx in 0 until filteredChannels.lastIndex) filteredChannels[currentIdx + 1] else null
                        val currentChannel = activePreviewChannel
                        val resolvedEpg = currentChannel?.let { resolveChannelEpg(it, liveTvEpgMap, epgNowMs) }
                        val activeProg = resolvedEpg?.activeProgram
                        val nextProg = resolvedEpg?.nextProgram
                        val isPlayingNow = playerPlayWhenReady && playerPlaybackState != Player.STATE_ENDED
                        val isFav = currentChannel?.let { isChannelFavorite(it, favoriteKeySet) } == true
                        val indexLabel = if (currentIdx >= 0 && filteredChannels.isNotEmpty()) {
                            "${currentIdx + 1} / ${filteredChannels.size}"
                        } else if (filteredChannels.isNotEmpty()) {
                            "${filteredChannels.size} kanal"
                        } else {
                            ""
                        }

                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .windowInsetsPadding(WindowInsets.safeDrawing)
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            // 1) ÜST BAR: Solda Geri + Logo + Kanal Adı + ● CANLI + x / y; Sağda gerçek işlevli kompakt kontroller
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = Color(0xCC070B19),
                                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable { exitFullscreenToActiveMode() }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                                contentDescription = "Geri",
                                                tint = Color.White,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Geri", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                        }
                                    }

                                    if (currentChannel != null) {
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = Color(0xBF070B19),
                                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f))
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(7.dp)
                                            ) {
                                                LiveTvChannelLogo(
                                                    channel = currentChannel,
                                                    epgInfo = resolvedEpg?.info,
                                                    modifier = Modifier.size(26.dp),
                                                    shape = RoundedCornerShape(6.dp),
                                                    monogramFontSize = 9.sp,
                                                    logoPadding = 2.dp
                                                )
                                                Text(
                                                    text = currentChannel.name,
                                                    color = Color.White,
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.widthIn(max = 180.dp)
                                                )
                                                Box(
                                                    modifier = Modifier
                                                        .background(Color(0xFFE11D48), RoundedCornerShape(4.dp))
                                                        .padding(horizontal = 5.dp, vertical = 2.dp)
                                                ) {
                                                    Text(
                                                        text = "● CANLI",
                                                        color = Color.White,
                                                        fontSize = 9.sp,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                }
                                                if (indexLabel.isNotEmpty()) {
                                                    Text(
                                                        text = indexLabel,
                                                        color = Color(0xFFCBD5E1),
                                                        fontSize = 11.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        maxLines = 1
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.width(8.dp))

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = Color(0xBF070B19),
                                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable {
                                                isFullscreenTouchLocked = true
                                                infoBarTriggerNonce += 1
                                            }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.LockOpen,
                                                contentDescription = "Kilitle",
                                                tint = Color.White,
                                                modifier = Modifier.size(15.dp)
                                            )
                                            Text(
                                                text = "Kilitle",
                                                color = Color.White,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }

                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = Color(0xBF070B19),
                                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable {
                                                isFullscreenFillMode = !isFullscreenFillMode
                                                infoBarTriggerNonce += 1
                                            }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (isFullscreenFillMode) Icons.Default.FitScreen else Icons.Default.AspectRatio,
                                                contentDescription = if (isFullscreenFillMode) "Doldur" else "16:9",
                                                tint = if (isFullscreenFillMode) ELECTRIC_BLUE else Color.White,
                                                modifier = Modifier.size(15.dp)
                                            )
                                            Text(
                                                text = if (isFullscreenFillMode) "Doldur" else "16:9",
                                                color = if (isFullscreenFillMode) ELECTRIC_BLUE else Color.White,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }

                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = Color(0xBF070B19),
                                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f))
                                    ) {
                                        Text(
                                            text = clockText,
                                            color = Color.White,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                            }

                            // 2) ORTA ALAN: Alt bardan bağımsız ortalanmış Önceki / Oynat-Duraklat / Sonraki
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth(),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    if (!isPlayingNow) {
                                        Surface(
                                            shape = RoundedCornerShape(999.dp),
                                            color = Color(0xCC070B19),
                                            border = BorderStroke(1.dp, ELECTRIC_BLUE.copy(alpha = 0.45f))
                                        ) {
                                            Text(
                                                text = "Yayın Durduruldu",
                                                color = Color(0xFFE2E8F0),
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(6.dp))
                                    }

                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(28.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        if (previousChannel != null) {
                                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                IconButton(
                                                    onClick = { switchFullscreenChannel(previousChannel) },
                                                    modifier = Modifier
                                                        .size(52.dp)
                                                        .clip(CircleShape)
                                                        .background(Color(0x99070B19))
                                                        .border(1.dp, Color.White.copy(alpha = 0.16f), CircleShape)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.SkipPrevious,
                                                        contentDescription = "Önceki",
                                                        tint = Color.White,
                                                        modifier = Modifier.size(30.dp)
                                                    )
                                                }
                                                Spacer(modifier = Modifier.height(4.dp))
                                                Text(
                                                    text = previousChannel.name,
                                                    color = Color.White.copy(alpha = 0.90f),
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Medium,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    textAlign = TextAlign.Center,
                                                    modifier = Modifier.widthIn(max = 110.dp)
                                                )
                                            }
                                        } else {
                                            Spacer(modifier = Modifier.width(110.dp))
                                        }

                                        IconButton(
                                            onClick = {
                                                infoBarTriggerNonce += 1
                                                val player = exoPlayer ?: return@IconButton
                                                if (isPlayingNow) player.pause() else player.play()
                                            },
                                            modifier = Modifier
                                                .size(66.dp)
                                                .clip(CircleShape)
                                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.90f))
                                                .border(1.5.dp, Color.White.copy(alpha = 0.28f), CircleShape)
                                        ) {
                                            Icon(
                                                imageVector = if (isPlayingNow) Icons.Default.Pause else Icons.Default.PlayArrow,
                                                contentDescription = "Oynat/Duraklat",
                                                tint = Color.White,
                                                modifier = Modifier.size(36.dp)
                                            )
                                        }

                                        if (nextChannel != null) {
                                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                IconButton(
                                                    onClick = { switchFullscreenChannel(nextChannel) },
                                                    modifier = Modifier
                                                        .size(52.dp)
                                                        .clip(CircleShape)
                                                        .background(Color(0x99070B19))
                                                        .border(1.dp, Color.White.copy(alpha = 0.16f), CircleShape)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.SkipNext,
                                                        contentDescription = "Sonraki",
                                                        tint = Color.White,
                                                        modifier = Modifier.size(30.dp)
                                                    )
                                                }
                                                Spacer(modifier = Modifier.height(4.dp))
                                                Text(
                                                    text = nextChannel.name,
                                                    color = Color.White.copy(alpha = 0.90f),
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Medium,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    textAlign = TextAlign.Center,
                                                    modifier = Modifier.widthIn(max = 110.dp)
                                                )
                                            }
                                        } else {
                                            Spacer(modifier = Modifier.width(110.dp))
                                        }
                                    }
                                }
                            }

                            // 3) EN ALT TAM GENİŞLİK YATAY BİLGİ BARI (3 satırlı tek yuvarlatılmış koyu panel)
                            currentChannel?.let { ch ->
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(Color(0xDE070B19))
                                        .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(14.dp))
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    // 1. Satır: Solda Kanal Adı • Aktif Program (altında Canlı Yayın • x / y), Sağda Sonraki: HH:mm Program Adı
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            val headline = if (activeProg != null) {
                                                "${ch.name} • ${activeProg.title}"
                                            } else {
                                                ch.name
                                            }
                                            Text(
                                                text = headline,
                                                color = Color.White,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = if (indexLabel.isNotEmpty()) {
                                                    "Canlı Yayın • $indexLabel"
                                                } else {
                                                    "Canlı Yayın"
                                                },
                                                color = Color(0xFF94A3B8),
                                                fontSize = 10.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        if (nextProg != null) {
                                            Spacer(modifier = Modifier.width(12.dp))
                                            Text(
                                                text = "Sonraki: ${formatClockTime(nextProg.startTime)} ${nextProg.title}",
                                                color = Color(0xFFCBD5E1),
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Medium,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.widthIn(max = 220.dp)
                                            )
                                        }
                                    }

                                    // 2. Satır: Başlangıç saati, tam genişlik ince elektrik mavi EPG ilerleme çubuğu + anlık saat, bitiş saati
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        if (activeProg != null) {
                                            Text(
                                                text = formatClockTime(activeProg.startTime),
                                                color = ELECTRIC_BLUE,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(4.dp)
                                                    .clip(RoundedCornerShape(2.dp))
                                                    .background(Color.White.copy(alpha = 0.22f))
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxWidth(activeProg.progressAt(epgNowMs))
                                                        .fillMaxHeight()
                                                        .background(ELECTRIC_BLUE)
                                                )
                                            }
                                            Surface(
                                                shape = RoundedCornerShape(4.dp),
                                                color = ELECTRIC_BLUE.copy(alpha = 0.20f)
                                            ) {
                                                Text(
                                                    text = clockText,
                                                    color = Color.White,
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1,
                                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                                )
                                            }
                                            Text(
                                                text = formatClockTime(activeProg.endTime),
                                                color = Color(0xFF94A3B8),
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Medium,
                                                maxLines = 1
                                            )
                                        } else {
                                            Text(
                                                text = "CANLI",
                                                color = ELECTRIC_BLUE,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(4.dp)
                                                    .clip(RoundedCornerShape(2.dp))
                                                    .background(ELECTRIC_BLUE.copy(alpha = 0.55f))
                                            )
                                            Text(
                                                text = clockText,
                                                color = Color.White,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1
                                            )
                                        }
                                    }

                                    // 3. Satır: Solda Kanal Listesi (x/y), Sağda gerçek çalışan Favori, Ses/Sessiz, 16:9/Doldur butonları
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        val listButtonLabel = if (currentIdx >= 0 && filteredChannels.isNotEmpty()) {
                                            "Kanal Listesi (${currentIdx + 1}/${filteredChannels.size})"
                                        } else {
                                            "Kanal Listesi (${filteredChannels.size})"
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(9.dp),
                                            color = Color(0xCC007AFF),
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(9.dp))
                                                .clickable { isSidePanelOpen = true }
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.AutoMirrored.Filled.ViewList,
                                                    contentDescription = "Kanal Listesi",
                                                    tint = Color.White,
                                                    modifier = Modifier.size(15.dp)
                                                )
                                                Text(
                                                    text = listButtonLabel,
                                                    color = Color.White,
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    maxLines = 1
                                                )
                                            }
                                        }

                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Surface(
                                                shape = RoundedCornerShape(9.dp),
                                                color = if (isFav) Color(0x33FACC15) else Color(0x22FFFFFF),
                                                border = BorderStroke(
                                                    1.dp,
                                                    if (isFav) Color(0x88FACC15) else Color.White.copy(alpha = 0.14f)
                                                ),
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(9.dp))
                                                    .clickable {
                                                        onToggleFavorite(ch.toContentItem())
                                                        infoBarTriggerNonce += 1
                                                    }
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = if (isFav) Icons.Default.Star else Icons.Default.StarBorder,
                                                        contentDescription = "Favori",
                                                        tint = if (isFav) Color(0xFFFACC15) else Color.White,
                                                        modifier = Modifier.size(15.dp)
                                                    )
                                                    Text(
                                                        text = "Favori",
                                                        color = if (isFav) Color(0xFFFACC15) else Color.White,
                                                        fontSize = 11.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        maxLines = 1
                                                    )
                                                }
                                            }

                                            Surface(
                                                shape = RoundedCornerShape(9.dp),
                                                color = if (isFullscreenMuted) Color(0x33EF4444) else Color(0x22FFFFFF),
                                                border = BorderStroke(
                                                    1.dp,
                                                    if (isFullscreenMuted) Color(0x88EF4444) else Color.White.copy(alpha = 0.14f)
                                                ),
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(9.dp))
                                                    .clickable {
                                                        isFullscreenMuted = !isFullscreenMuted
                                                        infoBarTriggerNonce += 1
                                                    }
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = if (isFullscreenMuted) {
                                                            Icons.AutoMirrored.Filled.VolumeOff
                                                        } else {
                                                            Icons.AutoMirrored.Filled.VolumeUp
                                                        },
                                                        contentDescription = if (isFullscreenMuted) "Sessiz" else "Ses",
                                                        tint = if (isFullscreenMuted) Color(0xFFFCA5A5) else Color.White,
                                                        modifier = Modifier.size(15.dp)
                                                    )
                                                    Text(
                                                        text = if (isFullscreenMuted) "Sessiz" else "Ses",
                                                        color = if (isFullscreenMuted) Color(0xFFFCA5A5) else Color.White,
                                                        fontSize = 11.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        maxLines = 1
                                                    )
                                                }
                                            }

                                            Surface(
                                                shape = RoundedCornerShape(9.dp),
                                                color = if (isFullscreenFillMode) Color(0x3338BDF8) else Color(0x22FFFFFF),
                                                border = BorderStroke(
                                                    1.dp,
                                                    if (isFullscreenFillMode) ELECTRIC_BLUE.copy(alpha = 0.65f) else Color.White.copy(alpha = 0.14f)
                                                ),
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(9.dp))
                                                    .clickable {
                                                        isFullscreenFillMode = !isFullscreenFillMode
                                                        infoBarTriggerNonce += 1
                                                    }
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = if (isFullscreenFillMode) Icons.Default.FitScreen else Icons.Default.AspectRatio,
                                                        contentDescription = if (isFullscreenFillMode) "Doldur" else "16:9",
                                                        tint = if (isFullscreenFillMode) ELECTRIC_BLUE else Color.White,
                                                        modifier = Modifier.size(15.dp)
                                                    )
                                                    Text(
                                                        text = if (isFullscreenFillMode) "Doldur" else "16:9",
                                                        color = if (isFullscreenFillMode) ELECTRIC_BLUE else Color.White,
                                                        fontSize = 11.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        maxLines = 1
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // TV-only Top-Right Clock + Logo Badge (uses shared LiveTvChannelLogo)
                if (isTv) {
                    AnimatedVisibility(
                        visible = isInfoBarVisible || isSidePanelOpen,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .then(fullscreenOverlayInsetsModifier)
                    ) {
                        val topRightChannel = activePreviewChannel
                        val topRightEpg = topRightChannel?.let { lookupChannelEpg(it, liveTvEpgMap) }
                        val topRightLogoUrl = remember(topRightChannel?.logoUrl, topRightEpg?.channelIconUrl) {
                            topRightChannel?.let { resolveChannelLogoUrl(it, topRightEpg) }
                        }

                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xBF070B19))
                                .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(12.dp))
                                .padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (topRightChannel != null && topRightLogoUrl != null) {
                                LiveTvChannelLogo(
                                    channel = topRightChannel,
                                    epgInfo = topRightEpg,
                                    modifier = Modifier.size(34.dp),
                                    shape = RoundedCornerShape(6.dp),
                                    monogramFontSize = 10.sp,
                                    logoPadding = 3.dp
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                            } else if (topRightChannel != null) {
                                Text(
                                    text = topRightChannel.name,
                                    color = Color(0xFFE2E8F0),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.widthIn(max = 140.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                            }
                            Text(
                                text = clockText,
                                color = Color.White,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                // Simulated Frosted-Glass Transparent Side Panel (no Modifier.blur / RenderEffect)
                AnimatedVisibility(
                    visible = isSidePanelOpen,
                    modifier = Modifier.align(Alignment.CenterStart)
                ) {
                    val sidePanelWidthFraction = if (isTv) 0.36f else 0.48f
                    Column(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(sidePanelWidthFraction)
                            .background(
                                Brush.horizontalGradient(
                                    listOf(Color(0xEB070B19), Color(0xCC070B19), Color(0x99070B19))
                                )
                            )
                            .border(1.dp, Color.White.copy(alpha = 0.14f))
                            .then(
                                if (!isTv) {
                                    Modifier.windowInsetsPadding(
                                        WindowInsets.safeDrawing.only(
                                            WindowInsetsSides.Top + WindowInsetsSides.Start + WindowInsetsSides.Bottom
                                        )
                                    )
                                } else {
                                    Modifier
                                }
                            )
                            .padding(horizontal = if (isTv) 20.dp else 12.dp, vertical = if (isTv) 20.dp else 10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "FALCON TV",
                                    color = Color.White,
                                    fontSize = if (isTv) 22.sp else 16.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Canlı Yayın • ${resolveFolderDisplayName(activeCategory, folderRenameMap)}",
                                    color = ELECTRIC_BLUE,
                                    fontSize = if (isTv) 12.sp else 10.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (!isTv) {
                                IconButton(
                                    onClick = { isSidePanelOpen = false },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Paneli Kapat",
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(if (isTv) 12.dp else 8.dp))

                        // Dynamic Category Chips Row (Left/Right switches categories without closing panel)
                        LazyRow(
                            state = overlayCategoryRowState,
                            modifier = Modifier
                                .fillMaxWidth()
                                .onPreviewKeyEvent { ev ->
                                    if (ev.type == KeyEventType.KeyDown &&
                                        ev.nativeKeyEvent.keyCode == KeyEvent.KEYCODE_DPAD_DOWN &&
                                        filteredChannels.isNotEmpty()
                                    ) {
                                        val firstVisibleIdx = overlayChannelListState.firstVisibleItemIndex
                                            .coerceIn(0, filteredChannels.lastIndex)
                                        val key = DiscoveryCatalogs.liveTvChannelStableKey(filteredChannels[firstVisibleIdx])
                                        if (overlayChannelFocusRequesters[key]?.safeRequestFocus() == true) {
                                            return@onPreviewKeyEvent true
                                        }
                                    }
                                    false
                                },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            itemsIndexed(
                                items = dynamicCategories,
                                key = { _, cat -> "overlay_cat_$cat" }
                            ) { _, cat ->
                                val isSelected = cat == activeCategory
                                val isSystemFolder = isSystemLiveTvFolder(cat)
                                var isFocused by remember { mutableStateOf(false) }
                                var catLongPressHandled by remember(cat) { mutableStateOf(false) }
                                val chipReq = remember(cat) { FocusRequester() }
                                val chipShape = RoundedCornerShape(14.dp)

                                DisposableEffect(cat) {
                                    overlayCategoryFocusRequesters[cat] = chipReq
                                    onDispose {
                                        if (overlayCategoryFocusRequesters[cat] === chipReq) {
                                            overlayCategoryFocusRequesters.remove(cat)
                                        }
                                    }
                                }

                                Box(
                                    modifier = Modifier
                                        .focusRequester(chipReq)
                                        .tvFocusHighlight(
                                            shape = chipShape,
                                            borderColor = ELECTRIC_BLUE,
                                            borderWidth = 2.dp,
                                            scaleOnFocus = 1.04f,
                                            isTv = isTv
                                        )
                                        .onFocusChanged {
                                            isFocused = it.isFocused
                                            if (it.isFocused && isTv) {
                                                selectCategoryInternal(cat)
                                            }
                                        }
                                        .onPreviewKeyEvent { ev ->
                                            if (isSystemFolder || !isConfirmKeyCode(ev.nativeKeyEvent.keyCode)) {
                                                return@onPreviewKeyEvent false
                                            }
                                            when (ev.type) {
                                                KeyEventType.KeyDown -> {
                                                    val heldMs = ev.nativeKeyEvent.eventTime - ev.nativeKeyEvent.downTime
                                                    if (ev.nativeKeyEvent.isLongPress || heldMs >= LONG_PRESS_THRESHOLD_MS) {
                                                        if (!catLongPressHandled) {
                                                            catLongPressHandled = true
                                                            openFolderOptions(cat)
                                                        }
                                                        true
                                                    } else {
                                                        if (ev.nativeKeyEvent.repeatCount == 0) {
                                                            catLongPressHandled = false
                                                        }
                                                        false
                                                    }
                                                }
                                                KeyEventType.KeyUp -> {
                                                    if (catLongPressHandled) {
                                                        catLongPressHandled = false
                                                        true
                                                    } else {
                                                        selectCategoryInternal(cat)
                                                        true
                                                    }
                                                }
                                                else -> false
                                            }
                                        }
                                        .clip(chipShape)
                                        .background(
                                            when {
                                                isFocused -> ELECTRIC_BLUE_FILL
                                                isSelected -> Color(0x88007AFF)
                                                else -> Color(0x22FFFFFF)
                                            }
                                        )
                                        .border(
                                            width = 1.dp,
                                            color = if (isFocused || isSelected) ELECTRIC_BLUE else Color.White.copy(alpha = 0.14f),
                                            shape = chipShape
                                        )
                                        .combinedClickable(
                                            onClick = { selectCategoryInternal(cat) },
                                            onLongClick = if (!isSystemFolder) {
                                                { openFolderOptions(cat) }
                                            } else {
                                                null
                                            }
                                        )
                                        .padding(horizontal = 10.dp, vertical = 5.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        if (cat == FAVORITES_CATEGORY) {
                                            Icon(
                                                imageVector = Icons.Default.Star,
                                                contentDescription = null,
                                                tint = Color(0xFFFACC15),
                                                modifier = Modifier
                                                    .size(12.dp)
                                                    .padding(end = 3.dp)
                                            )
                                        }
                                        Text(
                                            text = resolveFolderDisplayName(cat, folderRenameMap),
                                            color = if (isFocused || isSelected) Color.White else Color(0xFFCBD5E1),
                                            fontSize = if (isTv) 12.sp else 11.sp,
                                            fontWeight = if (isFocused || isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(if (isTv) 10.dp else 6.dp))

                        // Channel List (Up/Down moves channels, Right closes ONLY panel, OK selects or closes if same)
                        if (filteredChannels.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth(),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (isFavoritesFilterActive) {
                                        "Favori kanal bulunamadı"
                                    } else {
                                        "Bu kategoride kanal yok"
                                    },
                                    color = Color.LightGray,
                                    fontSize = 13.sp
                                )
                            }
                        } else {
                            LazyColumn(
                                state = overlayChannelListState,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                                    .onPreviewKeyEvent { ev ->
                                        // Pressing Right while in channel list closes ONLY the Side Panel
                                        if (ev.nativeKeyEvent.keyCode == KeyEvent.KEYCODE_DPAD_RIGHT) {
                                            if (ev.type == KeyEventType.KeyDown || ev.type == KeyEventType.KeyUp) {
                                                isSidePanelOpen = false
                                                scope.launch {
                                                    delay(40L)
                                                    fullscreenFocusRequester.safeRequestFocus()
                                                }
                                                return@onPreviewKeyEvent true
                                            }
                                        }
                                        false
                                    },
                                contentPadding = PaddingValues(top = 4.dp, bottom = 36.dp),
                                verticalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                itemsIndexed(
                                    items = filteredChannels,
                                    key = { _, ch -> "overlay_ch_${ch.id}" }
                                ) { index, channel ->
                                    val stableKey = DiscoveryCatalogs.liveTvChannelStableKey(channel)
                                    val rowReq = remember(stableKey) { FocusRequester() }
                                    var isFocused by remember { mutableStateOf(false) }
                                    var longPressHandled by remember { mutableStateOf(false) }
                                    val resolvedEpg = resolveChannelEpg(channel, liveTvEpgMap, epgNowMs)
                                    val isPlaying = channel.id == activePreviewChannel?.id
                                    val isFav = isChannelFavorite(channel, favoriteKeySet)
                                    val rowShape = RoundedCornerShape(8.dp)

                                    DisposableEffect(stableKey) {
                                        overlayChannelFocusRequesters[stableKey] = rowReq
                                        onDispose {
                                            if (overlayChannelFocusRequesters[stableKey] === rowReq) {
                                                overlayChannelFocusRequesters.remove(stableKey)
                                            }
                                        }
                                    }

                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .focusRequester(rowReq)
                                            .onFocusChanged { isFocused = it.isFocused }
                                            .onPreviewKeyEvent { ev ->
                                                val keyCode = ev.nativeKeyEvent.keyCode
                                                if (index == 0 &&
                                                    ev.type == KeyEventType.KeyDown &&
                                                    keyCode == KeyEvent.KEYCODE_DPAD_UP
                                                ) {
                                                    val catReq = overlayCategoryFocusRequesters[activeCategory]
                                                        ?: dynamicCategories.firstOrNull()?.let { overlayCategoryFocusRequesters[it] }
                                                    if (catReq?.safeRequestFocus() == true) {
                                                        return@onPreviewKeyEvent true
                                                    }
                                                }
                                                if (!isConfirmKeyCode(keyCode)) return@onPreviewKeyEvent false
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
                                                        } else if (isMultiSelectMode) {
                                                            val nextSet = selectedChannelIds.toMutableSet()
                                                            if (!nextSet.add(channel.id)) nextSet.remove(channel.id)
                                                            selectedChannelIds = nextSet
                                                            true
                                                        } else {
                                                            if (channel.id != activePreviewChannel?.id) {
                                                                switchFullscreenChannel(channel)
                                                            } else {
                                                                isSidePanelOpen = false
                                                                if (isTv) {
                                                                    scope.launch {
                                                                        delay(40L)
                                                                        fullscreenFocusRequester.safeRequestFocus()
                                                                    }
                                                                }
                                                            }
                                                            true
                                                        }
                                                    }
                                                    else -> false
                                                }
                                            }
                                            .clip(rowShape)
                                            .background(
                                                when {
                                                    isFocused -> Color(0x55007AFF)
                                                    isPlaying -> Color(0x2A38BDF8)
                                                    else -> Color(0x14FFFFFF)
                                                }
                                            )
                                            .border(
                                                width = if (isFocused) 2.dp else if (isPlaying) 1.dp else 0.dp,
                                                color = when {
                                                    isFocused -> ELECTRIC_BLUE
                                                    isPlaying -> ELECTRIC_BLUE.copy(alpha = 0.55f)
                                                    else -> Color.Transparent
                                                },
                                                shape = rowShape
                                            )
                                            .combinedClickable(
                                                onClick = {
                                                    if (isMultiSelectMode) {
                                                        val nextSet = selectedChannelIds.toMutableSet()
                                                        if (!nextSet.add(channel.id)) nextSet.remove(channel.id)
                                                        selectedChannelIds = nextSet
                                                    } else if (channel.id != activePreviewChannel?.id) {
                                                        switchFullscreenChannel(channel)
                                                    } else {
                                                        isSidePanelOpen = false
                                                        if (isTv) {
                                                            scope.launch {
                                                                delay(40L)
                                                                fullscreenFocusRequester.safeRequestFocus()
                                                            }
                                                        }
                                                    }
                                                },
                                                onLongClick = {
                                                    optionsTargetChannel = channel
                                                    isOptionsPanelOpen = true
                                                }
                                            )
                                            .padding(horizontal = 8.dp, vertical = if (isTv) 7.dp else 5.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        if (isMultiSelectMode) {
                                            val isChecked = selectedChannelIds.contains(channel.id)
                                            if (isChecked) {
                                                Icon(
                                                    imageVector = Icons.Default.CheckCircle,
                                                    contentDescription = "Seçili",
                                                    tint = ELECTRIC_BLUE,
                                                    modifier = Modifier.size(18.dp).padding(end = 4.dp)
                                                )
                                            } else {
                                                Box(modifier = Modifier.padding(end = 4.dp).size(14.dp).border(1.5.dp, Color.White.copy(alpha=0.5f), CircleShape))
                                            }
                                        }
                                        LiveTvChannelLogo(
                                            channel = channel,
                                            epgInfo = resolvedEpg.info,
                                            modifier = Modifier.size(if (isTv) 34.dp else 28.dp),
                                            shape = RoundedCornerShape(6.dp),
                                            monogramFontSize = if (isTv) 10.sp else 9.sp,
                                            logoPadding = 3.dp
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text(
                                                    text = channel.name,
                                                    color = Color.White,
                                                    fontSize = if (isTv) 13.sp else 12.sp,
                                                    fontWeight = if (isPlaying || isFocused) FontWeight.Bold else FontWeight.SemiBold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f, fill = false)
                                                )
                                                if (isFav) {
                                                    Spacer(modifier = Modifier.width(5.dp))
                                                    Icon(
                                                        imageVector = Icons.Default.Star,
                                                        contentDescription = "Favori",
                                                        tint = Color(0xFFFACC15),
                                                        modifier = Modifier.size(11.dp)
                                                    )
                                                }
                                            }
                                            Text(
                                                text = resolvedEpg.activeProgram?.title ?: "Program bilgisi yok",
                                                color = Color(0xFFCBD5E1),
                                                fontSize = if (isTv) 11.sp else 10.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // TV-only Bottom-Right 3-second Info Bar (uses shared LiveTvChannelLogo + identical EPG lookup + dynamic hint)
                if (isTv) {
                    AnimatedVisibility(
                        visible = isInfoBarVisible || isSidePanelOpen,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .then(fullscreenOverlayInsetsModifier)
                    ) {
                        activePreviewChannel?.let { ch ->
                            val resolvedEpg = resolveChannelEpg(ch, liveTvEpgMap, epgNowMs)
                            val activeProg = resolvedEpg.activeProgram
                            val nextProg = resolvedEpg.nextProgram
                            Column(
                                modifier = Modifier
                                    .widthIn(min = 260.dp, max = 420.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color(0xDE070B19))
                                    .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(12.dp))
                                    .padding(15.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    LiveTvChannelLogo(
                                        channel = ch,
                                        epgInfo = resolvedEpg.info,
                                        modifier = Modifier.size(38.dp),
                                        shape = RoundedCornerShape(7.dp),
                                        monogramFontSize = 11.sp,
                                        logoPadding = 3.dp
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Box(
                                                modifier = Modifier
                                                    .background(Color(0xFFE11D48), RoundedCornerShape(4.dp))
                                                    .padding(horizontal = 5.dp, vertical = 2.dp)
                                            ) {
                                                Text("● CANLI", color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                            }
                                            Spacer(modifier = Modifier.width(7.dp))
                                            Text(
                                                text = ch.name,
                                                color = Color.White,
                                                fontSize = 17.sp,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = activeProg?.title ?: "Program bilgisi yok",
                                            color = Color(0xFFE2E8F0),
                                            fontSize = 13.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                if (activeProg != null) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = activeProg.timeRangeLabel(),
                                            color = ELECTRIC_BLUE,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(3.dp)
                                                .clip(RoundedCornerShape(2.dp))
                                                .background(Color.White.copy(alpha = 0.22f))
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth(activeProg.progressAt(epgNowMs))
                                                    .fillMaxHeight()
                                                    .background(ELECTRIC_BLUE)
                                            )
                                        }
                                    }
                                }

                                if (nextProg != null) {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = "Sonraki: ${formatClockTime(nextProg.startTime)} ${nextProg.title}",
                                        color = Color(0xFF94A3B8),
                                        fontSize = 11.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = if (isSidePanelOpen) {
                                        "Yukarı/Aşağı: Kanal • Sol/Sağ: Klasör • OK: İzle • Sağ/Geri: Kapat"
                                    } else {
                                        "Sol/OK: Kanal Listesi • CH+/- veya Yukarı/Aşağı: Kanal • Geri: Çıkış"
                                    },
                                    color = Color(0xFF94A3B8),
                                    fontSize = 10.sp,
                                    lineHeight = 13.sp,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            LaunchedEffect(isLiveTvFullscreen, isSidePanelOpen, isOptionsPanelOpen, folderOptionsTarget, isTv) {
                if (isTv && isLiveTvFullscreen && !isSidePanelOpen && !isOptionsPanelOpen && folderOptionsTarget == null) {
                    delay(60L)
                    fullscreenFocusRequester.safeRequestFocus()
                }
            }
        }

        // Right-side Channel Options Panel (Long-press OK on TV / Long-press touch on mobile landscape)
        AnimatedVisibility(
            visible = isOptionsPanelOpen,
            modifier = Modifier.align(Alignment.CenterEnd)
        ) {
            val targetChannel = optionsTargetChannel ?: activePreviewChannel
            Column(
                modifier = Modifier
                    .fillMaxHeight()
                    .width(if (isTv) 300.dp else 264.dp)
                    .background(Color(0xFF111827).copy(alpha = 0.94f))
                    .border(1.dp, Color.White.copy(alpha = 0.14f))
                    .then(
                        if (!isTv) {
                            Modifier
                                .windowInsetsPadding(
                                    WindowInsets.safeDrawing.only(
                                        WindowInsetsSides.Top + WindowInsetsSides.End + WindowInsetsSides.Bottom
                                    )
                                )
                                .verticalScroll(rememberScrollState())
                        } else {
                            Modifier.verticalScroll(rememberScrollState())
                        }
                    )
                    .padding(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Kanal Seçenekleri",
                        color = Color.White,
                        fontSize = if (isTv) 20.sp else 17.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    if (!isTv) {
                        IconButton(
                            onClick = { isOptionsPanelOpen = false },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Kapat",
                                tint = Color.White
                            )
                        }
                    }
                }
                targetChannel?.let { ch ->
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = ch.name,
                        color = ELECTRIC_BLUE,
                        fontSize = 14.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    val isFav = isChannelFavorite(ch, favoriteKeySet)
                    val btnModifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 5.dp)
                        .tvFocusHighlight(shape = RoundedCornerShape(10.dp), isTv = isTv)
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
                    Button(
                        onClick = {
                            isOptionsPanelOpen = false
                            isMultiSelectMode = true
                            selectedChannelIds = setOf(ch.id)
                        },
                        modifier = btnModifier
                    ) {
                        Text("Çoklu Seçim")
                    }
                    Button(
                        onClick = {
                            isOptionsPanelOpen = false
                            selectedChannelIds = setOf(ch.id)
                            showDeleteConfirmDialog = true
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFFDC2626)
                        ),
                        modifier = btnModifier
                    ) {
                        Text("Kanalı Sil", color = Color.White)
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedButton(
                        onClick = { isOptionsPanelOpen = false },
                        modifier = btnModifier
                    ) { Text("Kapat") }
                }
            }
            LaunchedEffect(isOptionsPanelOpen, isTv) {
                if (isOptionsPanelOpen && isTv) {
                    delay(60L)
                    optionsFirstFocusRequester.safeRequestFocus()
                }
            }
        }

        // Right-side Folder Options Panel (Long-press OK on TV / Long-press touch on mobile landscape)
        AnimatedVisibility(
            visible = folderOptionsTarget != null,
            modifier = Modifier.align(Alignment.CenterEnd)
        ) {
            val targetFolder = folderOptionsTarget
            if (targetFolder != null) {
                val targetDisplayName = resolveFolderDisplayName(targetFolder, folderRenameMap)
                val targetIdx = movableFolders.indexOf(targetFolder)
                val canMoveUp = targetIdx > 0
                val canMoveDown = targetIdx in 0 until movableFolders.lastIndex
                val targetChannelCount = countChannelsInFolder(targetFolder)

                LiveTvFolderOptionsPanelContent(
                    rawGroupTitle = targetFolder,
                    displayName = targetDisplayName,
                    channelCount = targetChannelCount,
                    canMoveUp = canMoveUp,
                    canMoveDown = canMoveDown,
                    isTv = isTv,
                    firstFocusRequester = folderOptionsFirstFocusRequester,
                    onMoveFolder = { dir -> onMoveFolder(targetFolder, dir) },
                    onRequestRename = {
                        folderOptionsTarget = null
                        folderRenameTarget = targetFolder
                    },
                    onRequestDelete = {
                        folderOptionsTarget = null
                        folderDeleteTarget = targetFolder
                    },
                    onDismiss = { folderOptionsTarget = null },
                    modifier = Modifier
                        .fillMaxHeight()
                        .width(if (isTv) 300.dp else 264.dp)
                        .background(Color(0xFF111827).copy(alpha = 0.94f))
                        .border(1.dp, Color.White.copy(alpha = 0.14f))
                        .then(
                            if (!isTv) {
                                Modifier.windowInsetsPadding(
                                    WindowInsets.safeDrawing.only(
                                        WindowInsetsSides.Top + WindowInsetsSides.End + WindowInsetsSides.Bottom
                                    )
                                )
                            } else {
                                Modifier
                            }
                        )
                )

                LaunchedEffect(targetFolder, isTv) {
                    if (isTv) {
                        delay(60L)
                        folderOptionsFirstFocusRequester.safeRequestFocus()
                    }
                }
            }
        }
    }

    folderRenameTarget?.let { targetFolder ->
        LiveTvFolderRenameDialog(
            rawGroupTitle = targetFolder,
            currentDisplayName = resolveFolderDisplayName(targetFolder, folderRenameMap),
            isTv = isTv,
            onConfirmRename = { newName ->
                onRenameFolder(targetFolder, newName)
            },
            onDismiss = { folderRenameTarget = null }
        )
    }

    folderDeleteTarget?.let { targetFolder ->
        LiveTvFolderDeleteConfirmDialog(
            displayName = resolveFolderDisplayName(targetFolder, folderRenameMap),
            channelCount = countChannelsInFolder(targetFolder),
            isTv = isTv,
            onConfirmDelete = {
                onDeleteFolder(targetFolder)
                if (activeCategory.equals(targetFolder, ignoreCase = true)) {
                    selectCategoryInternal("Tümü")
                }
            },
            onDismiss = { folderDeleteTarget = null }
        )
    }

    if (showDeleteConfirmDialog) {
        val count = selectedChannelIds.size
        AlertDialog(
            onDismissRequest = { showDeleteConfirmDialog = false },
            title = { Text(if (count > 1) "$count kanal silinsin mi?" else "Kanal silinsin mi?", color = Color.White) },
            text = { Text("Seçili kanallar gizlenecek. Ayarlar'dan geri yükleyebilirsiniz.", color = Color.White.copy(alpha=0.7f)) },
            confirmButton = {
                Button(
                    onClick = {
                        val channelsToDelete = filteredChannels.filter { it.id in selectedChannelIds }
                        onDeleteChannels(channelsToDelete)
                        showDeleteConfirmDialog = false
                        isMultiSelectMode = false
                        selectedChannelIds = emptySet()
                    },
                    colors = androidx.compose.material3.ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626))
                ) { Text("Sil", color = Color.White) }
            },
            dismissButton = {
                OutlinedButton(onClick = { showDeleteConfirmDialog = false }) { Text("İptal") }
            },
            containerColor = Color(0xFF0F172A)
        )
    }
}

@Composable
internal fun LiveTvMultiSelectActionBar(
    isTv: Boolean,
    selectedCount: Int,
    onSelectAll: () -> Unit,
    onMove: (String) -> Unit,
    onDelete: () -> Unit,
    onCancel: () -> Unit
) {
    val hasSelection = selectedCount > 0
    val btnShape = RoundedCornerShape(10.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF1E293B))
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = "$selectedCount seçili",
            color = Color.White,
            fontSize = if (isTv) 14.sp else 13.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
        TextButton(
            onClick = onSelectAll,
            modifier = Modifier.tvFocusHighlight(shape = btnShape, isTv = isTv)
        ) {
            Text("Tümünü Seç", color = ELECTRIC_BLUE, maxLines = 1)
        }
        TextButton(
            onClick = { onMove("UP") },
            enabled = hasSelection,
            modifier = Modifier.tvFocusHighlight(shape = btnShape, isTv = isTv)
        ) {
            Text("Yukarı", color = if (hasSelection) ELECTRIC_BLUE else Color.Gray, maxLines = 1)
        }
        TextButton(
            onClick = { onMove("DOWN") },
            enabled = hasSelection,
            modifier = Modifier.tvFocusHighlight(shape = btnShape, isTv = isTv)
        ) {
            Text("Aşağı", color = if (hasSelection) ELECTRIC_BLUE else Color.Gray, maxLines = 1)
        }
        TextButton(
            onClick = { onMove("TOP") },
            enabled = hasSelection,
            modifier = Modifier.tvFocusHighlight(shape = btnShape, isTv = isTv)
        ) {
            Text("En Üste", color = if (hasSelection) ELECTRIC_BLUE else Color.Gray, maxLines = 1)
        }
        TextButton(
            onClick = { onMove("BOTTOM") },
            enabled = hasSelection,
            modifier = Modifier.tvFocusHighlight(shape = btnShape, isTv = isTv)
        ) {
            Text("En Alta", color = if (hasSelection) ELECTRIC_BLUE else Color.Gray, maxLines = 1)
        }
        Button(
            onClick = onDelete,
            enabled = hasSelection,
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626)),
            modifier = Modifier.tvFocusHighlight(shape = btnShape, isTv = isTv)
        ) {
            Text("Sil", color = Color.White, maxLines = 1)
        }
        OutlinedButton(
            onClick = onCancel,
            modifier = Modifier.tvFocusHighlight(shape = btnShape, isTv = isTv)
        ) {
            Text("Bitti", color = Color.White, maxLines = 1)
        }
    }
}

@Composable
private fun LiveTvTopRightActions(
    isTv: Boolean,
    clockText: String,
    liveTvViewMode: LiveTvViewMode,
    onToggleViewMode: () -> Unit,
    compact: Boolean = false,
    showVoiceButton: Boolean = false,
    onOpenVoiceAssistant: () -> Unit = {}
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 8.dp)
    ) {
        Text(
            text = clockText,
            color = Color(0xFFE2E8F0),
            fontSize = if (compact || !isTv) 12.sp else 14.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            softWrap = false
        )
        Icon(
            imageVector = Icons.Default.Wifi,
            contentDescription = "Wi-Fi",
            tint = Color.White.copy(alpha = 0.85f),
            modifier = Modifier.size(if (compact || !isTv) 15.dp else 17.dp)
        )
        Text(
            text = "FALCON TV",
            color = Color.White,
            fontSize = if (compact || !isTv) 12.sp else 13.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            softWrap = false
        )
        if (showVoiceButton) {
            IconButton(
                onClick = onOpenVoiceAssistant,
                modifier = Modifier
                    .size(if (compact || !isTv) 32.dp else 36.dp)
                    .tvFocusHighlight(
                        shape = CircleShape,
                        borderColor = ELECTRIC_BLUE,
                        borderWidth = 2.dp,
                        scaleOnFocus = 1.08f,
                        isTv = isTv
                    )
            ) {
                Icon(
                    imageVector = Icons.Default.Mic,
                    contentDescription = "Sesli Asistan",
                    tint = Color(0xFF38BDF8),
                    modifier = Modifier.size(if (compact || !isTv) 18.dp else 20.dp)
                )
            }
        }
        IconButton(
            onClick = onToggleViewMode,
            modifier = Modifier
                .size(if (compact || !isTv) 32.dp else 36.dp)
                .tvFocusHighlight(
                    shape = CircleShape,
                    borderColor = ELECTRIC_BLUE,
                    borderWidth = 2.dp,
                    scaleOnFocus = 1.08f,
                    isTv = isTv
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
                tint = Color.White,
                modifier = Modifier.size(if (compact || !isTv) 18.dp else 20.dp)
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun LiveTvShowcaseCard(
    isTv: Boolean,
    channel: LiveTvChannel,
    cardHeight: Dp,
    isFavorite: Boolean,
    epgInfo: ChannelEpgInfo?,
    activeProgram: EpgProgram?,
    nextProgram: EpgProgram?,
    epgNowMs: Long,
    showLivePreview: Boolean,
    isMultiSelectMode: Boolean = false,
    isSelected: Boolean = false,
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
    val context = LocalContext.current
    val cardShape = RoundedCornerShape(12.dp)
    var isFocused by remember { mutableStateOf(false) }
    var longPressHandled by remember { mutableStateOf(false) }
    val programIconUrl = remember(activeProgram?.iconUrl) {
        M3uPlaylistParser.normalizeLogoUrl(activeProgram?.iconUrl).ifBlank { null }
    }
    var programIconFailed by remember(programIconUrl) { mutableStateOf(false) }
    val accentColor = remember(channel.accentHex, channel.name) { resolveMonogramBaseColor(channel) }

    val pillLogoUrl = remember(channel.logoUrl, epgInfo?.channelIconUrl) {
        resolveChannelLogoUrl(channel, epgInfo)
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(cardHeight)
            .focusRequester(cardFocusRequester)
            .then(
                if (entryFocusRequester != null) Modifier.focusRequester(entryFocusRequester) else Modifier
            )
            .tvFocusHighlight(
                shape = cardShape,
                borderColor = ELECTRIC_BLUE,
                borderWidth = 3.dp,
                scaleOnFocus = 1.025f,
                isTv = isTv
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
                        accentColor.copy(alpha = 0.44f),
                        Color(0xFF0E1629),
                        Color(0xFF070B19)
                    )
                )
            )
            .border(
                width = if (isFocused) 2.5.dp else 1.dp,
                color = if (isFocused) ELECTRIC_BLUE else Color.White.copy(alpha = 0.14f),
                shape = cardShape
            )
            .combinedClickable(
                onClick = onShortClick,
                onLongClick = onLongPress
            )
    ) {
        // 1. Passive visual layer: currentProgram.iconUrl OR dark channel gradient + centered LiveTvChannelLogo
        if (programIconUrl != null && !programIconFailed) {
            val coverRequest = remember(context, programIconUrl, channel.referer) {
                buildLogoImageRequest(context, programIconUrl, channel.referer)
            }
            AsyncImage(
                model = coverRequest,
                contentDescription = activeProgram?.title ?: channel.name,
                contentScale = ContentScale.Crop,
                onError = { err ->
                    programIconFailed = true
                    Log.w(
                        LIVE_TV_LOGO_LOG_TAG,
                        "Program kapağı yüklenemedi [${channel.name}] url=$programIconUrl neden=${err.result.throwable.localizedMessage ?: err.result.throwable.javaClass.simpleName}"
                    )
                },
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = 26.dp),
                contentAlignment = Alignment.Center
            ) {
                LiveTvChannelLogo(
                    channel = channel,
                    epgInfo = epgInfo,
                    modifier = Modifier.size(if (isTv) 62.dp else 46.dp),
                    shape = RoundedCornerShape(12.dp),
                    monogramFontSize = if (isTv) 20.sp else 15.sp,
                    logoPadding = 6.dp
                )
            }
        }

        // 2. Single-card debounced silent ExoPlayer preview (TextureView for clean rounded corners)
        if (showLivePreview && exoPlayer != null) {
            var localPlayerView by remember { mutableStateOf<PlayerView?>(null) }
            AndroidView(
                factory = { ctx ->
                    createLiveTvPlayerView(ctx, preferTextureView = true).apply {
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

        // 3. Dark readability scrim (no blur/RenderEffect)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.0f to Color(0x55070B19),
                            0.32f to Color.Transparent,
                            0.56f to Color(0xA6070B19),
                            1.0f to Color(0xF0070B19)
                        )
                    )
                )
        )

        // 4. Top-Left: compact red ● CANLI badge (+ favorite star if favorited)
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
                        .background(Color(0xB3070B19), CircleShape)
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

        // 5. Top-Right: translucent dark pill with channel logo (only when loaded) + name (no empty square)
        Row(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(8.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(Color(0xBF070B19))
                .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(6.dp))
                .padding(horizontal = 7.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (pillLogoUrl != null) {
                LiveTvChannelLogo(
                    channel = channel,
                    epgInfo = epgInfo,
                    modifier = Modifier.size(16.dp),
                    shape = RoundedCornerShape(3.dp),
                    monogramFontSize = 6.sp,
                    logoPadding = 1.dp
                )
                Spacer(modifier = Modifier.width(5.dp))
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

        // 6. Bottom overlay info bar:
        //    (1) small channel name
        //    (2) bold program title (maxLines=1, ellipsis)
        //    (3) time range + thin electric blue EPG progress bar SIDE-BY-SIDE on the SAME row
        //    (4) ONLY on focused card: bottom "Sonraki: HH:mm ..." line
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = if (isTv) 8.dp else 6.dp)
        ) {
            Text(
                text = channel.name,
                color = Color(0xFFCBD5E1),
                fontSize = if (isTv) 11.sp else 10.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = activeProgram?.title ?: "Canlı Yayın",
                color = Color.White,
                fontSize = if (isTv) 13.sp else 12.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (activeProgram != null) {
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = activeProgram.timeRangeLabel(),
                        color = ELECTRIC_BLUE,
                        fontSize = if (isTv) 10.sp else 9.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        softWrap = false
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(3.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(Color.White.copy(alpha = 0.24f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(activeProgram.progressAt(epgNowMs))
                                .fillMaxHeight()
                                .background(ELECTRIC_BLUE)
                        )
                    }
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

        if (isMultiSelectMode) {
            Box(modifier = Modifier.fillMaxSize().background(if (isSelected) Color(0x33007AFF) else Color.Transparent)) {
                if (isSelected) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = "Seçili",
                        tint = ELECTRIC_BLUE,
                        modifier = Modifier.align(Alignment.TopStart).padding(8.dp).size(24.dp)
                    )
                } else {
                    Box(modifier = Modifier.align(Alignment.TopStart).padding(8.dp).size(20.dp).border(1.5.dp, Color.White.copy(alpha=0.5f), CircleShape))
                }
            }
        }
    }
}
