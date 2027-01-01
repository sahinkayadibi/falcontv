package com.example.falcontv.ui.screens

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.graphics.drawable.BitmapDrawable
import android.net.Uri
import android.util.Log
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.zIndex
import androidx.core.graphics.ColorUtils
import androidx.palette.graphics.Palette
import coil.Coil
import coil.compose.AsyncImage
import coil.memory.MemoryCache
import coil.request.ImageRequest
import coil.request.SuccessResult
import com.example.falcontv.data.model.CastMember
import com.example.falcontv.data.model.ContentCollection
import com.example.falcontv.data.model.ContentDetail
import com.example.falcontv.data.model.ContentItem
import com.example.falcontv.data.model.DownloadStatus
import com.example.falcontv.data.model.Episode
import com.example.falcontv.data.model.KidsContentFilter
import com.example.falcontv.data.model.WatchProgress
import com.example.falcontv.data.model.WatchProgressHelper
import com.example.falcontv.data.model.resolvePlatformLogo
import com.example.falcontv.ui.viewmodel.DetailSourceScanState
import com.example.falcontv.ui.viewmodel.TargetEpisodeResolution
import com.example.falcontv.ui.viewmodel.VerifiedDetailSource
import com.example.falcontv.ui.viewmodel.formatTargetEpisodeLabel
import com.example.falcontv.ui.viewmodel.resolveNextTargetEpisodeDetails
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.math.roundToInt
import androidx.compose.foundation.lazy.grid.itemsIndexed as gridItemsIndexed

private val EmptyDetailSourceScanStateFlow: StateFlow<DetailSourceScanState> =
    MutableStateFlow(DetailSourceScanState())
private val LiveQualityBadgeShape = RoundedCornerShape(6.dp)


fun formatSeconds(seconds: Float): String {
    val totalSecs = seconds.toInt()
    val m = totalSecs / 60
    val s = totalSecs % 60
    return String.format(java.util.Locale.US, "%d:%02d", m, s)
}

private fun resolveExistingMemoryCacheKey(
    context: Context,
    vararg candidateUrls: String?
): MemoryCache.Key? {
    val cache = Coil.imageLoader(context).memoryCache ?: return null
    for (rawUrl in candidateUrls) {
        val url = rawUrl?.trim().orEmpty()
        if (url.isBlank()) continue
        val sharedKey = MemoryCache.Key(url)
        if (cache[sharedKey] != null) return sharedKey
        val matched = runCatching {
            cache.keys.firstOrNull { it.key == url }
        }.getOrNull()
        if (matched != null) return matched
    }
    return null
}

internal fun buildDetailBackdropImageRequest(
    context: Context,
    imageUrl: String,
    fallbackPosterUrl: String? = null,
    crossfadeDurationMs: Int = 250
): ImageRequest {
    val normalizedUrl = imageUrl.trim()
    val placeholderKey = resolveExistingMemoryCacheKey(
        context = context,
        normalizedUrl,
        fallbackPosterUrl
    )
    return ImageRequest.Builder(context)
        .data(normalizedUrl)
        .memoryCacheKey(normalizedUrl)
        .diskCacheKey(normalizedUrl)
        .apply {
            if (placeholderKey != null) {
                placeholderMemoryCacheKey(placeholderKey)
            }
            if (crossfadeDurationMs > 0) {
                crossfade(crossfadeDurationMs)
            } else {
                crossfade(false)
            }
        }
        .build()
}

@Composable
fun ContentDetailLoadingScreen(
    title: String,
    backdropUrl: String?,
    posterUrl: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(enabled = true, onBack = onDismiss)

    val context = LocalContext.current
    val isTv = remember(context) { isTelevisionDevice(context) }
    val normalizedBackdropUrl = remember(backdropUrl) { backdropUrl.orEmpty().trim() }
    val normalizedPosterUrl = remember(posterUrl) { posterUrl.trim() }
    val normalizedTitle = remember(title) { title.trim() }
    var backdropLoadFailed by remember(normalizedBackdropUrl) { mutableStateOf(false) }

    val effectiveImageUrl = remember(normalizedBackdropUrl, normalizedPosterUrl, backdropLoadFailed) {
        if (normalizedBackdropUrl.isNotBlank() && !backdropLoadFailed) {
            normalizedBackdropUrl
        } else {
            normalizedPosterUrl
        }
    }

    val backdropRequest = remember(context, effectiveImageUrl, normalizedPosterUrl) {
        if (effectiveImageUrl.isBlank()) {
            null
        } else {
            buildDetailBackdropImageRequest(
                context = context,
                imageUrl = effectiveImageUrl,
                fallbackPosterUrl = normalizedPosterUrl,
                crossfadeDurationMs = 250
            )
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .zIndex(25f)
            .background(DetailCinematicDarkBase)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {}
            )
    ) {
        if (backdropRequest != null) {
            AsyncImage(
                model = backdropRequest,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                alignment = Alignment.TopCenter,
                onError = {
                    if (normalizedBackdropUrl.isNotBlank() && !backdropLoadFailed) {
                        backdropLoadFailed = true
                    }
                },
                modifier = Modifier.fillMaxSize()
            )
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.00f to DetailCinematicDarkBase.copy(alpha = 0.36f),
                        0.38f to DetailCinematicDarkBase.copy(alpha = 0.48f),
                        0.72f to DetailCinematicDarkBase.copy(alpha = 0.84f),
                        1.00f to DetailCinematicDarkBase.copy(alpha = 0.96f)
                    )
                )
        )

        if (!isTv) {
            IconButton(
                onClick = onDismiss,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(16.dp)
                    .statusBarsPadding()
                    .background(Color.White.copy(alpha = 0.09f), CircleShape)
                    .border(1.dp, Color.White.copy(alpha = 0.16f), CircleShape)
            ) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Geri",
                    tint = Color.White
                )
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 32.dp, vertical = if (isTv) 52.dp else 44.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (normalizedTitle.isNotBlank()) {
                Text(
                    text = normalizedTitle,
                    style = MaterialTheme.typography.titleMedium.copy(
                        shadow = Shadow(
                            color = Color.Black.copy(alpha = 0.7f),
                            offset = Offset(0f, 2f),
                            blurRadius = 6f
                        )
                    ),
                    color = Color.White.copy(alpha = 0.94f),
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
            }
            CircularProgressIndicator(
                modifier = Modifier.size(28.dp),
                strokeWidth = 2.5.dp,
                color = MaterialTheme.colorScheme.primary,
                trackColor = Color.White.copy(alpha = 0.16f)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ContentDetailScreen(
    detail: ContentDetail,
    onPlayEpisode: (Episode) -> Unit,
    onDismiss: () -> Unit,
    onPlayFromBeginning: (Episode) -> Unit = onPlayEpisode,
    watchProgressByEpisodeKey: Map<String, WatchProgress> = emptyMap(),
    detailUrl: String = "",
    sourceScanStateFlow: StateFlow<DetailSourceScanState> = EmptyDetailSourceScanStateFlow,
    onSelectPreScannedSource: ((VerifiedDetailSource) -> Unit)? = null,
    onSelectSimilarContent: ((ContentItem) -> Unit)? = null,
    onLoadActorCredits: (suspend (CastMember) -> Result<List<ContentItem>>)? = null,
    isSaved: Boolean = false,
    onToggleSaved: () -> Boolean = { false },
    isFavorite: Boolean = false,
    onToggleFavorite: () -> Boolean = { false },
    downloadStatus: DownloadStatus? = null,
    onDownload: () -> Boolean = { false },
    isHidden: Boolean = false,
    onToggleHidden: () -> Boolean = { false },
    isKidsMode: Boolean = false,
    isExtractingStream: Boolean = false,
    streamExtractError: String? = null,
    onClearStreamError: () -> Unit = {}
) {
    if (isKidsMode && !KidsContentFilter.isAllowedContentDetail(detail)) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background.copy(alpha = 0.96f))
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)),
                modifier = Modifier.widthIn(max = 440.dp)
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    KidsProfileIndicatorBadge()
                    Text(
                        text = "Çocuk Profili Kısıtlaması",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "\"${detail.title}\" 13+ yaş sınırı veya uygunsuz tür nedeniyle Çocuk Profili'nde görüntülenemez.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    Button(
                        onClick = onDismiss,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.tvFocusHighlight(shape = RoundedCornerShape(12.dp))
                    ) {
                        Text("Geri Dön", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
        return
    }
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE
    val density = LocalDensity.current
    val focusManager = LocalFocusManager.current
    val isTv = remember(context) { isTelevisionDevice(context) }
    val isHorizontalLayout = isTv || isLandscape
    val coroutineScope = rememberCoroutineScope()
    val primaryPlayFocusRequester = remember { FocusRequester() }
    val qualityBadgeFocusRequester = remember { FocusRequester() }
    val activeTabFocusRequester = remember { FocusRequester() }
    val franchiseFocusRequester = remember { FocusRequester() }
    val productionDetailsFocusRequester = remember { FocusRequester() }
    val selectedSeasonChipFocusRequester = remember { FocusRequester() }
    val episodesRowFocusRequester = remember { FocusRequester() }
    val ratingMapSeasonFocusRequester = remember { FocusRequester() }
    val ratingMapFirstRowFocusRequester = remember { FocusRequester() }
    val ratingMapLastRowFocusRequester = remember { FocusRequester() }
    val ratingMapPreviewPlayFocusRequester = remember { FocusRequester() }
    val castFirstItemFocusRequester = remember { FocusRequester() }
    val listState = rememberLazyListState()
    val castRowState = rememberLazyListState()
    var episodeSearchQuery by remember { mutableStateOf("") }
    var selectedActor by remember(detail.title) { mutableStateOf<CastMember?>(null) }
    var showSourcePicker by remember(detail.title, detailUrl) { mutableStateOf(false) }

    val youtubeId = remember(detail.trailerUrl) {
        extractYouTubeId(detail.trailerUrl)
    }

    val isSeries = detail.isSeries || detail.episodes.size > 1

    val heroBackdropUrl = remember(detail.backdropUrl, detail.posterUrl) {
        detail.backdropUrl.orEmpty().ifBlank { detail.posterUrl }
    }
    val heroBackdropRequest = remember(context, heroBackdropUrl, detail.posterUrl) {
        if (heroBackdropUrl.isBlank()) {
            null
        } else {
            buildDetailBackdropImageRequest(
                context = context,
                imageUrl = heroBackdropUrl,
                fallbackPosterUrl = detail.posterUrl,
                crossfadeDurationMs = 250
            )
        }
    }
    val paletteSourceUrl = remember(detail.posterUrl, detail.backdropUrl) {
        detail.posterUrl.ifBlank { detail.backdropUrl.orEmpty() }
    }
    val paletteFallbackUrl = remember(detail.posterUrl, detail.backdropUrl) {
        if (detail.posterUrl.isNotBlank() && detail.backdropUrl.orEmpty().isNotBlank()) detail.backdropUrl.orEmpty() else ""
    }
    val cinematicDarkBase = DetailCinematicDarkBase
    val dominantDarkColor = rememberPaletteDominantDarkColor(
        primaryImageUrl = paletteSourceUrl,
        fallbackImageUrl = paletteFallbackUrl,
        defaultColor = cinematicDarkBase
    )
    val screenBackgroundBrush = remember(dominantDarkColor) {
        Brush.verticalGradient(
            0.00f to dominantDarkColor,
            0.26f to lerp(dominantDarkColor, cinematicDarkBase, 0.45f),
            0.46f to cinematicDarkBase,
            1.00f to cinematicDarkBase
        )
    }
    val ambientButtonColor = Color.White.copy(alpha = 0.09f)
    val ambientCardColor = Color.White.copy(alpha = 0.06f)
    val ambientBorderColor = Color.White.copy(alpha = 0.16f)
    val themeAccentColor = MaterialTheme.colorScheme.primary
    val themeOnAccentColor = MaterialTheme.colorScheme.onPrimary
    val themeSoftAccentText = MaterialTheme.colorScheme.onPrimaryContainer

    val sectionTabs = if (isSeries) {
        listOf("Bölümler", "Detaylar", "Oyuncular", "Fragmanlar", "Benzerler")
    } else {
        listOf("Detaylar", "Oyuncular", "Fragmanlar", "Benzerler")
    }

    var activeTab by remember(detail.title) {
        mutableStateOf(if (isSeries) "Bölümler" else "Detaylar")
    }
    val openTrailer: () -> Unit = {
        val id = youtubeId?.trim().orEmpty()
        if (id.isNotBlank()) {
            openYouTubeVideoDirectly(context, id)
        } else {
            // TMDB'den fragman ID'si gelmediyse doğrudan YouTube uygulamasında resmi fragmanı ara
            openYouTubeSearchDirectly(
                context = context,
                query = "${detail.title} resmi fragman"
            )
        }
    }
    LaunchedEffect(detail.title) {
        runCatching { listState.scrollToItem(0) }
    }

    val displayCast = detail.cast
    val displaySimilarItems = remember(detail.similarItems, isKidsMode) {
        KidsContentFilter.filterItems(detail.similarItems, isKidsMode = isKidsMode, prioritizeKids = false)
    }
    val displayCollection = remember(detail.collection, isSeries, isKidsMode) {
        detail.collection?.let { col ->
            val safeItems = KidsContentFilter.filterItems(col.items, isKidsMode = isKidsMode, prioritizeKids = false)
            if (!isSeries && safeItems.size > 1) col.copy(items = safeItems) else null
        }
    }
    val tabBarItemIndex = if (isHorizontalLayout) 1 else 3
    val franchiseItemKey = displayCollection?.let { "franchise_collection_${it.id}" }
    val franchiseItemIndex = tabBarItemIndex + 1
    val productionDetailsItemIndex = if (displayCollection != null && activeTab == "Detaylar") {
        tabBarItemIndex + 2
    } else {
        tabBarItemIndex + 1
    }

    val moveUpToActiveTab: () -> Boolean = {
        val topPaddingPx = with(density) { 16.dp.toPx() }.toInt()
        if (activeTabFocusRequester.safeRequestFocus()) {
            val visibleTabBar = listState.layoutInfo.visibleItemsInfo
                .firstOrNull { it.key == "section_tab_bar" }
            if (visibleTabBar != null && visibleTabBar.offset < 0) {
                coroutineScope.launch {
                    listState.animateScrollToItem(
                        index = visibleTabBar.index,
                        scrollOffset = -topPaddingPx
                    )
                }
            }
            true
        } else {
            coroutineScope.launch {
                listState.animateScrollToItem(
                    index = tabBarItemIndex,
                    scrollOffset = -topPaddingPx
                )
                repeat(6) { attempt ->
                    delay(if (attempt == 0) 32L else 40L)
                    if (activeTabFocusRequester.safeRequestFocus()) {
                        return@launch
                    }
                }
            }
            true
        }
    }

    val moveUpToFranchiseCollection: () -> Boolean = {
        val topPaddingPx = with(density) { 16.dp.toPx() }.toInt()
        if (franchiseFocusRequester.safeRequestFocus()) {
            val visibleFranchise = franchiseItemKey?.let { key ->
                listState.layoutInfo.visibleItemsInfo.firstOrNull { it.key == key }
            }
            if (visibleFranchise != null && visibleFranchise.offset < 0) {
                coroutineScope.launch {
                    listState.animateScrollToItem(
                        index = visibleFranchise.index,
                        scrollOffset = -topPaddingPx
                    )
                }
            }
            true
        } else {
            coroutineScope.launch {
                listState.animateScrollToItem(
                    index = franchiseItemIndex,
                    scrollOffset = -topPaddingPx
                )
                repeat(6) { attempt ->
                    delay(if (attempt == 0) 32L else 40L)
                    if (franchiseFocusRequester.safeRequestFocus()) {
                        return@launch
                    }
                }
            }
            true
        }
    }

    val moveDownToProductionDetails: () -> Boolean = {
        val topPaddingPx = with(density) { 24.dp.toPx() }.toInt()
        if (productionDetailsFocusRequester.safeRequestFocus()) {
            val visibleDetails = listState.layoutInfo.visibleItemsInfo
                .firstOrNull { it.key == "production_details_section" }
            if (visibleDetails != null) {
                val viewportEnd = listState.layoutInfo.viewportEndOffset
                if (visibleDetails.offset + visibleDetails.size > viewportEnd) {
                    coroutineScope.launch {
                        listState.animateScrollToItem(
                            index = visibleDetails.index,
                            scrollOffset = -topPaddingPx
                        )
                    }
                }
            }
            true
        } else {
            coroutineScope.launch {
                val totalItems = listState.layoutInfo.totalItemsCount
                val targetIndex = if (totalItems > 0) {
                    productionDetailsItemIndex.coerceIn(0, totalItems - 1)
                } else {
                    productionDetailsItemIndex
                }
                listState.animateScrollToItem(
                    index = targetIndex,
                    scrollOffset = -topPaddingPx
                )
                repeat(6) { attempt ->
                    delay(if (attempt == 0) 32L else 40L)
                    if (productionDetailsFocusRequester.safeRequestFocus()) {
                        return@launch
                    }
                }
            }
            true
        }
    }

    val moveDownFromDetaylarTab: () -> Boolean = {
        if (displayCollection != null) {
            if (franchiseFocusRequester.safeRequestFocus()) {
                true
            } else {
                coroutineScope.launch {
                    val topPaddingPx = with(density) { 16.dp.toPx() }.toInt()
                    listState.animateScrollToItem(
                        index = franchiseItemIndex,
                        scrollOffset = -topPaddingPx
                    )
                    repeat(6) { attempt ->
                        delay(if (attempt == 0) 32L else 40L)
                        if (franchiseFocusRequester.safeRequestFocus()) {
                            return@launch
                        }
                    }
                }
                true
            }
        } else {
            moveDownToProductionDetails()
        }
    }
    val episodesBySeason = remember(detail.episodes) {
        val seasonPattern = Regex("""(?:s|sezon\s*)(\d+)""", RegexOption.IGNORE_CASE)
        detail.episodes.groupBy { episode ->
            seasonPattern.find(episode.episodeCode)?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 1
        }.toSortedMap()
    }
    val seriesContentKey = remember(detailUrl, detail.episodes) {
        WatchProgressHelper.extractContentKey(
            episodeUrl = detail.episodes.firstOrNull()?.url.orEmpty(),
            contentDetailUrl = detailUrl
        )
    }
    val targetEpisodeResolution = remember(seriesContentKey, detail.episodes, watchProgressByEpisodeKey, isSeries) {
        if (isSeries) {
            resolveNextTargetEpisodeDetails(
                seriesId = seriesContentKey,
                episodes = detail.episodes,
                watchHistory = watchProgressByEpisodeKey
            )
        } else {
            val movieEp = detail.episodes.firstOrNull()
            if (movieEp != null) {
                val progress = watchProgressByEpisodeKey[WatchProgressHelper.normalizeEpisodeKey(movieEp.url)]
                    ?.takeIf { it.isResumable }
                TargetEpisodeResolution(
                    episode = movieEp,
                    resumeProgress = progress,
                    isNextAfterCompleted = false
                )
            } else {
                null
            }
        }
    }
    val primaryTargetEpisode = targetEpisodeResolution?.episode ?: detail.episodes.firstOrNull()
    val resumeCandidate = remember(targetEpisodeResolution) {
        val res = targetEpisodeResolution ?: return@remember null
        if (res.resumeProgress != null) res.episode to res.resumeProgress else null
    }
    val isContinueWatchingNextEpisode = targetEpisodeResolution?.isNextAfterCompleted == true
    val fallbackTargetEpisodeLabel = remember(primaryTargetEpisode, isSeries) {
        formatTargetEpisodeLabel(primaryTargetEpisode, isSeries)
    }
    var selectedSeason by remember(detail) {
        val initialSeason = primaryTargetEpisode?.let { ep ->
            Regex("""(?:s|sezon\s*)(\d+)""", RegexOption.IGNORE_CASE)
                .find(ep.episodeCode)?.groupValues?.getOrNull(1)?.toIntOrNull()
        } ?: episodesBySeason.keys.firstOrNull() ?: 1
        mutableIntStateOf(initialSeason)
    }
    val filteredEpisodes = remember(episodesBySeason, detail.episodes, selectedSeason, episodeSearchQuery) {
        val baseEpisodes = episodesBySeason[selectedSeason] ?: detail.episodes
        if (episodeSearchQuery.isBlank()) {
            baseEpisodes
        } else {
            baseEpisodes.filter { ep ->
                ep.title.contains(episodeSearchQuery, ignoreCase = true) ||
                    ep.episodeCode.contains(episodeSearchQuery, ignoreCase = true)
            }
        }
    }
    val hasAnyRatedEpisode = remember(episodesBySeason) {
        episodesBySeason.values.any { seasonEps -> seasonEps.any { it.voteAverage > 0.0 } }
    }
    val showEpisodeRatingMap = !isTv && hasAnyRatedEpisode
    var selectedRatingPreviewEpisode by remember(detail.title, selectedSeason) {
        mutableStateOf<Episode?>(null)
    }

    val currentSeasonEpisodes = remember(episodesBySeason, selectedSeason) {
        episodesBySeason[selectedSeason] ?: emptyList()
    }
    val currentSeasonRatedEpisodes = remember(currentSeasonEpisodes) {
        currentSeasonEpisodes.filter { it.voteAverage > 0.0 }
    }
    val ratingMapChunkedEpisodes = remember(currentSeasonEpisodes, currentSeasonRatedEpisodes) {
        if (currentSeasonRatedEpisodes.isNotEmpty()) currentSeasonEpisodes.chunked(10) else emptyList()
    }
    val ratingMapFirstRatedRowIndex = remember(ratingMapChunkedEpisodes) {
        ratingMapChunkedEpisodes.indexOfFirst { row -> row.any { it.voteAverage > 0.0 } }
    }
    val ratingMapLastRatedRowIndex = remember(ratingMapChunkedEpisodes) {
        ratingMapChunkedEpisodes.indexOfLast { row -> row.any { it.voteAverage > 0.0 } }
    }
    val showExtraSeriesSectionsUnderEpisodes = !isTv && isSeries && activeTab == "Bölümler"
    val lazyColumnItemKeys = remember(
        isHorizontalLayout,
        isSeries,
        activeTab,
        isTv,
        showExtraSeriesSectionsUnderEpisodes,
        selectedSeason,
        filteredEpisodes.size,
        showEpisodeRatingMap,
        ratingMapChunkedEpisodes.size,
        currentSeasonRatedEpisodes.isNotEmpty(),
        selectedRatingPreviewEpisode != null,
        displayCollection?.id
    ) {
        buildList {
            if (isHorizontalLayout) {
                add("__hero_horizontal")
                add("section_tab_bar")
            } else {
                add("__hero_vertical")
                add("__actions_vertical")
                add("__overview_vertical")
                add("section_tab_bar")
            }
            if (isSeries && activeTab == "Bölümler") {
                add("episodes_header_section")
                if (filteredEpisodes.isNotEmpty()) {
                    if (isTv) {
                        add("episodes_horizontal_row_$selectedSeason")
                    } else {
                        repeat(filteredEpisodes.size) { idx -> add("__mobile_ep_$idx") }
                    }
                }
                if (showEpisodeRatingMap) {
                    add("episode_rating_map_header")
                    repeat(ratingMapChunkedEpisodes.size) { rowIdx ->
                        add("episode_rating_map_row_$rowIdx")
                    }
                    if (currentSeasonRatedEpisodes.isNotEmpty() && selectedRatingPreviewEpisode != null) {
                        add("episode_rating_map_preview")
                    }
                    add("episode_rating_map_footer")
                }
            }
            if (activeTab == "Oyuncular" || showExtraSeriesSectionsUnderEpisodes) {
                add("cast_section")
            }
            if (activeTab == "Fragmanlar" || showExtraSeriesSectionsUnderEpisodes) {
                add("trailer_section")
            }
            if (displayCollection != null && (activeTab == "Detaylar" || activeTab == "Benzerler")) {
                add("franchise_collection_${displayCollection.id}")
            }
            if (activeTab == "Benzerler" || showExtraSeriesSectionsUnderEpisodes) {
                add("similar_content_section")
            }
            if (activeTab == "Detaylar" || showExtraSeriesSectionsUnderEpisodes) {
                add("production_details_section")
            }
        }
    }
    val resolveLazyItemIndex: (String) -> Int? = { targetKey ->
        listState.layoutInfo.visibleItemsInfo
            .firstOrNull { it.key == targetKey }
            ?.index
            ?: lazyColumnItemKeys.indexOf(targetKey).takeIf { it >= 0 }
    }
    val scrollAndRequestFocus: (String, FocusRequester, Int) -> Boolean = { targetKey, requester, topOffsetDp ->
        val topPaddingPx = with(density) { topOffsetDp.dp.toPx() }.toInt()
        val visibleItem = listState.layoutInfo.visibleItemsInfo.firstOrNull { it.key == targetKey }
        if (visibleItem != null && runCatching { requester.safeRequestFocus() }.getOrDefault(false)) {
            val viewportEnd = listState.layoutInfo.viewportEndOffset
            if (visibleItem.offset < 0 || visibleItem.offset + visibleItem.size > viewportEnd) {
                coroutineScope.launch {
                    runCatching {
                        listState.animateScrollToItem(
                            index = visibleItem.index,
                            scrollOffset = -topPaddingPx
                        )
                    }
                }
            }
            true
        } else {
            val resolvedIndex = resolveLazyItemIndex(targetKey)
            if (resolvedIndex != null) {
                coroutineScope.launch {
                    val totalItems = listState.layoutInfo.totalItemsCount
                    val safeIndex = if (totalItems > 0) {
                        resolvedIndex.coerceIn(0, totalItems - 1)
                    } else {
                        resolvedIndex
                    }
                    runCatching {
                        listState.animateScrollToItem(
                            index = safeIndex,
                            scrollOffset = -topPaddingPx
                        )
                    }
                    repeat(6) {
                        withFrameNanos { }
                        if (runCatching { requester.safeRequestFocus() }.getOrDefault(false)) {
                            return@launch
                        }
                        delay(24L)
                    }
                }
                true
            } else {
                false
            }
        }
    }
    val moveUpToEpisodesRow: () -> Boolean = {
        if (filteredEpisodes.isNotEmpty()) {
            scrollAndRequestFocus(
                "episodes_horizontal_row_$selectedSeason",
                episodesRowFocusRequester,
                24
            )
        } else {
            false
        }
    }
    val moveDownToCastSection: () -> Boolean = {
        if (displayCast.isEmpty()) {
            false
        } else {
            val topPaddingPx = with(density) { 24.dp.toPx() }.toInt()
            val visibleCast = listState.layoutInfo.visibleItemsInfo.firstOrNull { it.key == "cast_section" }
            if (visibleCast != null &&
                castRowState.firstVisibleItemIndex == 0 &&
                runCatching { castFirstItemFocusRequester.safeRequestFocus() }.getOrDefault(false)
            ) {
                val viewportEnd = listState.layoutInfo.viewportEndOffset
                if (visibleCast.offset < 0 || visibleCast.offset + visibleCast.size > viewportEnd) {
                    coroutineScope.launch {
                        runCatching {
                            listState.animateScrollToItem(
                                index = visibleCast.index,
                                scrollOffset = -topPaddingPx
                            )
                        }
                    }
                }
                true
            } else {
                val resolvedIndex = resolveLazyItemIndex("cast_section")
                if (resolvedIndex != null) {
                    coroutineScope.launch {
                        val totalItems = listState.layoutInfo.totalItemsCount
                        val safeIndex = if (totalItems > 0) {
                            resolvedIndex.coerceIn(0, totalItems - 1)
                        } else {
                            resolvedIndex
                        }
                        runCatching {
                            listState.animateScrollToItem(
                                index = safeIndex,
                                scrollOffset = -topPaddingPx
                            )
                        }
                        if (castRowState.firstVisibleItemIndex != 0) {
                            runCatching { castRowState.scrollToItem(0) }
                        }
                        repeat(6) {
                            withFrameNanos { }
                            if (runCatching { castFirstItemFocusRequester.safeRequestFocus() }.getOrDefault(false)) {
                                return@launch
                            }
                            delay(24L)
                        }
                    }
                    true
                } else {
                    false
                }
            }
        }
    }
    val moveDownFromEpisodesRow: () -> Boolean = {
        when {
            isTv -> true // TV'de "Bölümler" altında başka blok yok; aşağı basıldığında kilitlenmeden yerinde kal
            showEpisodeRatingMap -> {
                val targetKey = if (episodesBySeason.size > 1) {
                    "episode_rating_map_header"
                } else if (ratingMapFirstRatedRowIndex >= 0) {
                    "episode_rating_map_row_$ratingMapFirstRatedRowIndex"
                } else {
                    "episode_rating_map_header"
                }
                scrollAndRequestFocus(targetKey, ratingMapSeasonFocusRequester, 24)
            }
            showExtraSeriesSectionsUnderEpisodes -> moveDownToCastSection()
            else -> true
        }
    }
    val moveUpFromEpisodesRow: () -> Boolean = {
        if (isTv) {
            if (episodesBySeason.isNotEmpty()) {
                scrollAndRequestFocus(
                    "episodes_header_section",
                    selectedSeasonChipFocusRequester,
                    16
                )
            } else {
                moveUpToActiveTab()
            }
        } else {
            false
        }
    }
    val moveUpToRatingMapSeasonChips: () -> Boolean = {
        if (episodesBySeason.size > 1) {
            scrollAndRequestFocus("episode_rating_map_header", ratingMapSeasonFocusRequester, 24)
        } else {
            moveUpToEpisodesRow()
        }
    }
    val moveDownFromRatingMapSeasonChips: () -> Boolean = {
        if (ratingMapFirstRatedRowIndex >= 0) {
            scrollAndRequestFocus(
                "episode_rating_map_row_$ratingMapFirstRatedRowIndex",
                ratingMapFirstRowFocusRequester,
                24
            )
        } else {
            moveDownToCastSection()
        }
    }
    val moveDownToRatingMapPreviewPlay: () -> Boolean = {
        if (currentSeasonRatedEpisodes.isNotEmpty() && selectedRatingPreviewEpisode != null) {
            scrollAndRequestFocus("episode_rating_map_preview", ratingMapPreviewPlayFocusRequester, 24)
        } else {
            moveDownToCastSection()
        }
    }
    val moveUpFromRatingMapPreviewPlay: () -> Boolean = {
        if (ratingMapLastRatedRowIndex >= 0) {
            scrollAndRequestFocus(
                "episode_rating_map_row_$ratingMapLastRatedRowIndex",
                ratingMapLastRowFocusRequester,
                24
            )
        } else {
            moveUpToRatingMapSeasonChips()
        }
    }
    val moveUpFromCastSection: () -> Boolean = {
        if (showEpisodeRatingMap) {
            when {
                currentSeasonRatedEpisodes.isNotEmpty() && selectedRatingPreviewEpisode != null -> {
                    scrollAndRequestFocus("episode_rating_map_preview", ratingMapPreviewPlayFocusRequester, 24)
                }
                ratingMapLastRatedRowIndex >= 0 -> {
                    scrollAndRequestFocus(
                        "episode_rating_map_row_$ratingMapLastRatedRowIndex",
                        ratingMapLastRowFocusRequester,
                        24
                    )
                }
                else -> {
                    scrollAndRequestFocus("episode_rating_map_header", ratingMapSeasonFocusRequester, 24)
                }
            }
        } else {
            moveUpToEpisodesRow()
        }
    }

    // TV modunda detay ekranı açıldığında D-Pad odağını otomatik olarak birincil Oynat / İzlemeye Devam Et butonuna al

    LaunchedEffect(detailUrl, detail.title, isTv) {
        if (isTv) {
            repeat(12) { attempt ->
                if (attempt == 0) {
                    withFrameNanos { }
                } else {
                    delay(40L)
                }
                if (primaryPlayFocusRequester.safeRequestFocus()) {
                    return@LaunchedEffect
                }
            }
        }
    }

    val technicalBadges = remember(detail) {
        buildDetailTechnicalBadges(
            detail = detail,
            accentColor = themeAccentColor,
            accentTextColor = themeSoftAccentText
        )
    }
    val yearDurationMetaText = remember(detail.year, detail.duration, isSeries, episodesBySeason.size) {
        val cleanYear = detail.year.trim()
        val cleanDuration = detail.duration.trim().ifBlank {
            if (isSeries && episodesBySeason.isNotEmpty()) "${episodesBySeason.size} Sezon" else ""
        }
        listOf(cleanYear, cleanDuration).filter { it.isNotBlank() }.joinToString(" • ")
    }
    val smartSigns = remember(detail.safeAgeRating, detail.contentWarnings) {
        detail.getSmartSigns()
    }
    val smartSignSummaryText = remember(smartSigns) {
        smartSigns.filter {
            it != com.example.falcontv.data.model.SmartSign.AGE_6 &&
                it != com.example.falcontv.data.model.SmartSign.AGE_7 &&
                it != com.example.falcontv.data.model.SmartSign.AGE_10 &&
                it != com.example.falcontv.data.model.SmartSign.AGE_13 &&
                it != com.example.falcontv.data.model.SmartSign.AGE_16 &&
                it != com.example.falcontv.data.model.SmartSign.AGE_18
        }.joinToString(" • ") { getRtukTurkishLabel(it) }
    }
    val resolvedHeroPlatformLogo = remember(detail.providerName, detail.platformLogoUrl, detail.isPlatformLogoSquare) {
        resolvePlatformLogo(
            providerName = detail.providerName,
            platformLogoUrl = detail.platformLogoUrl,
            isSquareIcon = detail.isPlatformLogoSquare
        )
    }
    val resolvedTmdbVoteAverage = remember(detail.tmdbVoteAverage, detail.tmdbRating) {
        resolveTmdbVoteAverage(detail)
    }
    val resolvedImdbRating = remember(detail.imdbRating) {
        resolveValidImdbRating(detail)
    }
    val uriHandler = LocalUriHandler.current
    val openExternalUrl: (String) -> Unit = remember(uriHandler, context) {
        { url ->
            try {
                uriHandler.openUri(url)
            } catch (_: ActivityNotFoundException) {
                Toast.makeText(context, "Bağlantıyı açacak uygulama bulunamadı.", Toast.LENGTH_SHORT).show()
            } catch (_: Exception) {
                Toast.makeText(context, "Bağlantı açılamadı.", Toast.LENGTH_SHORT).show()
            }
        }
    }
    val tmdbWebUrl = remember(detail.tmdbId, isSeries) {
        val validTmdbId = detail.tmdbId?.takeIf { it > 0 } ?: return@remember null
        if (isSeries) {
            "https://www.themoviedb.org/tv/$validTmdbId"
        } else {
            "https://www.themoviedb.org/movie/$validTmdbId"
        }
    }
    val imdbWebUrl = remember(detail.imdbId) {
        val validImdbId = detail.imdbId?.trim()?.takeIf { it.isNotBlank() } ?: return@remember null
        "https://www.imdb.com/title/$validImdbId/"
    }
    val onTmdbBadgeClick: (() -> Unit)? = if (!isTv && tmdbWebUrl != null) {
        { openExternalUrl(tmdbWebUrl) }
    } else {
        null
    }
    val onImdbBadgeClick: (() -> Unit)? = if (!isTv && imdbWebUrl != null) {
        { openExternalUrl(imdbWebUrl) }
    } else {
        null
    }

    // 1. Taban Katmanı: Üstte hafif renkli koyu ton, orta/altta saf sinematik koyu arka plan
    Box(
        modifier = Modifier
            .fillMaxSize()
            .focusGroup()
            .onPreviewKeyEvent {
                Log.d("FocusTrace", "root key=${it.key} type=${it.type} isTv=$isTv tab=$activeTab")
                false
            }
            .background(screenBackgroundBrush)
    ) {
        // 2. İçerik (Infuse / Plex tarzı üst-sağ net arka plan + sola ve alta koyu sinematik erime)
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Transparent)
                .navigationBarsPadding(),
            contentPadding = PaddingValues(bottom = 24.dp)
        ) {
            if (isHorizontalLayout) {
                item {
                    val heroHeight = 420.dp
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(heroHeight)
                            .background(cinematicDarkBase)
                    ) {
                        if (heroBackdropRequest != null) {
                            AsyncImage(
                                model = heroBackdropRequest,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                alignment = Alignment.TopCenter,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.horizontalGradient(
                                        0.0f to cinematicDarkBase,
                                        0.4f to cinematicDarkBase.copy(alpha = 0.8f),
                                        0.8f to Color.Transparent
                                    )
                                )
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        0.0f to Color.Transparent,
                                        0.5f to Color.Transparent,
                                        0.8f to cinematicDarkBase.copy(alpha = 0.8f),
                                        1.0f to cinematicDarkBase
                                    )
                                )
                        )

                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(16.dp)
                                .background(Color.Black.copy(alpha = 0.4f), CircleShape)
                                .then(
                                    if (isTv) {
                                        Modifier.focusProperties { canFocus = false }
                                    } else {
                                        Modifier
                                    }
                                )
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "Kapat", tint = Color.White)
                        }

                        Row(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .fillMaxWidth()
                                .padding(start = 32.dp, end = 32.dp, bottom = 24.dp),
                            verticalAlignment = Alignment.Bottom
                        ) {
                            Box(modifier = Modifier.width(160.dp).aspectRatio(2f/3f)) {
                                AsyncImage(
                                    model = detail.posterUrl,
                                    contentDescription = detail.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(12.dp))
                                )
                                val platformLogo = resolvePlatformLogo(
                                    providerName = detail.providerName,
                                    platformLogoUrl = detail.platformLogoUrl,
                                    isSquareIcon = detail.isPlatformLogoSquare
                                )
                                if (platformLogo != null) {
                                    val logoColorFilter = if (platformLogo.requiresLightTintOnDark) {
                                        androidx.compose.ui.graphics.ColorFilter.tint(Color.White)
                                    } else {
                                        null
                                    }
                                    when {
                                        platformLogo.isCompactLogo -> {
                                            AsyncImage(
                                                model = platformLogo.model,
                                                contentDescription = detail.providerName.ifBlank { "Platform" },
                                                contentScale = ContentScale.Fit,
                                                alignment = Alignment.TopStart,
                                                colorFilter = logoColorFilter,
                                                modifier = Modifier
                                                    .align(Alignment.TopStart)
                                                    .padding(6.dp)
                                                    .sizeIn(maxWidth = 24.dp, maxHeight = 20.dp)
                                            )
                                        }
                                        platformLogo.isSquareIcon -> {
                                            AsyncImage(
                                                model = platformLogo.model,
                                                contentDescription = detail.providerName.ifBlank { "Platform" },
                                                contentScale = ContentScale.Crop,
                                                colorFilter = logoColorFilter,
                                                modifier = Modifier
                                                    .align(Alignment.TopStart)
                                                    .padding(6.dp)
                                                    .size(20.dp)
                                                    .clip(RoundedCornerShape(5.dp))
                                            )
                                        }
                                        else -> {
                                            AsyncImage(
                                                model = platformLogo.model,
                                                contentDescription = detail.providerName.ifBlank { "Platform" },
                                                contentScale = ContentScale.Fit,
                                                alignment = Alignment.TopStart,
                                                colorFilter = logoColorFilter,
                                                modifier = Modifier
                                                    .align(Alignment.TopStart)
                                                    .padding(6.dp)
                                                    .sizeIn(maxWidth = 42.dp, maxHeight = 18.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            Column(
                                modifier = Modifier
                                    .padding(start = 24.dp)
                                    .weight(1f),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                var horizontalLogoLoadFailed by remember(detail.logoUrl) { mutableStateOf(false) }
                                val showHorizontalLogo = !detail.logoUrl.isNullOrBlank() && !horizontalLogoLoadFailed
                                if (showHorizontalLogo) {
                                    AsyncImage(
                                        model = detail.logoUrl,
                                        contentDescription = detail.title,
                                        contentScale = ContentScale.Fit,
                                        alignment = Alignment.CenterStart,
                                        onError = { horizontalLogoLoadFailed = true },
                                        modifier = Modifier
                                            .heightIn(min = 36.dp, max = 64.dp)
                                            .widthIn(max = 360.dp)
                                    )
                                } else {
                                    Text(
                                        text = detail.title,
                                        fontSize = 32.sp,
                                        color = Color.White,
                                        fontWeight = FontWeight.ExtraBold,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.widthIn(max = 600.dp)
                                    )
                                }

                                // 1. Satır: Tür + Yıl/Süre + Akıllı İşaretler (geniş ekranda kompakt metin dahil)
                                DetailPrimaryMetaRow(
                                    isSeries = isSeries,
                                    genres = detail.genres.take(2),
                                    yearDurationText = yearDurationMetaText,
                                    smartSigns = smartSigns,
                                    fallbackAgeRating = detail.safeAgeRating,
                                    smartSignSummaryText = smartSignSummaryText,
                                    showSmartSignSummaryInline = true,
                                    genreContainerColor = Color.White.copy(alpha = 0.15f),
                                    genreBorderColor = null,
                                    genreTextColor = Color.White.copy(alpha = 0.9f)
                                )

                                // 2. Satır: Kalite + Durum + Puanlar (Platform, Çözünürlük/Dil/Durum, TMDB, IMDb)
                                DetailQualityAndRatingsRow(
                                    platformLogo = resolvedHeroPlatformLogo,
                                    providerName = detail.providerName,
                                    technicalBadges = technicalBadges,
                                    sourceScanStateFlow = sourceScanStateFlow,
                                    onQualityBadgeClick = { showSourcePicker = true },
                                    accentColor = themeAccentColor,
                                    accentTextColor = themeSoftAccentText,
                                    statusText = detail.status,
                                    resolvedTmdbVoteAverage = resolvedTmdbVoteAverage,
                                    tmdbVoteCount = detail.tmdbVoteCount,
                                    onTmdbBadgeClick = onTmdbBadgeClick,
                                    resolvedImdbRating = resolvedImdbRating,
                                    onImdbBadgeClick = onImdbBadgeClick,
                                    qualityBadgeFocusRequester = qualityBadgeFocusRequester,
                                    qualityBadgeDownFocusRequester = primaryPlayFocusRequester,
                                    isTv = isTv
                                )

                                Text(
                                    text = if (detail.description.isNotBlank()) detail.description else "Falcon TV özel koleksiyonundan sürükleyici bir yapım. Sinematik atmosferi ve güçlü hikayesiyle keyifli seyirler dileriz!",
                                    fontSize = 13.sp,
                                    color = Color.LightGray,
                                    maxLines = 3,
                                    overflow = TextOverflow.Ellipsis,
                                    lineHeight = 18.sp,
                                    modifier = Modifier.widthIn(max = 540.dp)
                                )

                                Spacer(modifier = Modifier.height(8.dp))

                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.focusGroup()
                                ) {
                                    val primaryEpisode = primaryTargetEpisode
                                    val resumeProgress = resumeCandidate?.second

                                    Button(
                                        onClick = {
                                            if (primaryEpisode != null && primaryEpisode.url.isNotBlank()) {
                                                onPlayEpisode(primaryEpisode)
                                            } else {
                                                Toast.makeText(context, "Bu içerik için oynatılabilir kaynak bulunamadı.", Toast.LENGTH_SHORT).show()
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = themeAccentColor,
                                            contentColor = themeOnAccentColor
                                        ),
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier
                                            .height(44.dp)
                                            .focusRequester(primaryPlayFocusRequester)
                                            .focusProperties {
                                                left = FocusRequester.Cancel
                                                up = qualityBadgeFocusRequester
                                            }
                                            .tvFocusHighlight(
                                                shape = RoundedCornerShape(8.dp),
                                                scaleOnFocus = 1.04f
                                            )
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Default.PlayArrow, contentDescription = "Oynat", tint = themeOnAccentColor)
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = when {
                                                    resumeProgress != null && isSeries -> {
                                                        val code = primaryEpisode?.episodeCode?.trim().orEmpty()
                                                        if (code.isNotBlank()) "İzlemeye Devam Et • $code" else "İzlemeye Devam Et"
                                                    }
                                                    resumeProgress != null -> "İzlemeye Devam Et"
                                                    isContinueWatchingNextEpisode && isSeries -> {
                                                        val code = primaryEpisode?.episodeCode?.trim().orEmpty()
                                                        if (code.isNotBlank()) "İzlemeye Devam Et • $code" else "İzlemeye Devam Et"
                                                    }
                                                    isSeries -> {
                                                        val code = primaryEpisode?.episodeCode?.trim().orEmpty()
                                                        if (code.isNotBlank()) "Oynat • $code" else "Oynat"
                                                    }
                                                    else -> "Oynat"
                                                },
                                                fontWeight = FontWeight.Bold,
                                                color = themeOnAccentColor,
                                                maxLines = 1,
                                                softWrap = false,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }

                                    val actionModifier = Modifier
                                        .height(44.dp)
                                        .focusProperties { up = qualityBadgeFocusRequester }
                                        .tvFocusHighlight(shape = CircleShape, scaleOnFocus = 1.04f)

                                    Surface(
                                        shape = CircleShape,
                                        color = Color.White.copy(alpha = 0.15f),
                                        modifier = actionModifier.clickable { openTrailer() }
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.padding(horizontal = 14.dp)
                                        ) {
                                            Icon(Icons.Default.Movie, contentDescription = "Fragman", tint = Color(0xFFFF4757), modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = "Fragman",
                                                fontSize = 13.sp,
                                                color = Color.White,
                                                fontWeight = FontWeight.Medium,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                    }

                                    Surface(
                                        shape = CircleShape,
                                        color = Color.White.copy(alpha = 0.15f),
                                        modifier = actionModifier.clickable {
                                            val added = onToggleFavorite()
                                            val msg = if (added) "${detail.title} Favorilerim'e eklendi" else "${detail.title} Favorilerim'den çıkarıldı"
                                            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                        }
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.padding(horizontal = 14.dp)
                                        ) {
                                            Icon(if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder, contentDescription = "Favori", tint = if (isFavorite) Color(0xFFE11D48) else Color.White, modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = if (isFavorite) "Favori" else "Favorile",
                                                fontSize = 13.sp,
                                                color = Color.White,
                                                fontWeight = FontWeight.Medium,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                    }

                                    Surface(
                                        shape = CircleShape,
                                        color = Color.White.copy(alpha = 0.15f),
                                        modifier = actionModifier.clickable {
                                            val added = onToggleSaved()
                                            val msg = if (added) "${detail.title} Kaydettiklerim'e eklendi" else "${detail.title} Kaydettiklerim'den çıkarıldı"
                                            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                        }
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.padding(horizontal = 14.dp)
                                        ) {
                                            Icon(if (isSaved) Icons.Default.Bookmark else Icons.Default.BookmarkBorder, contentDescription = "Kaydet", tint = if (isSaved) themeAccentColor else Color.White, modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = if (isSaved) "Kaydedildi" else "Kaydet",
                                                fontSize = 13.sp,
                                                color = Color.White,
                                                fontWeight = FontWeight.Medium,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                    }

                                    Surface(
                                        shape = CircleShape,
                                        color = Color.White.copy(alpha = 0.15f),
                                        modifier = Modifier
                                            .size(44.dp)
                                            .focusProperties {
                                                up = qualityBadgeFocusRequester
                                                right = FocusRequester.Cancel
                                            }
                                            .tvFocusHighlight(shape = CircleShape, scaleOnFocus = 1.04f)
                                            .clickable {
                                                val isNowHidden = onToggleHidden()
                                                if (isNowHidden) {
                                                    Toast.makeText(context, "${detail.title} gizlendi", Toast.LENGTH_SHORT).show()
                                                    onDismiss()
                                                } else {
                                                    Toast.makeText(context, "${detail.title} tekrar görünür yapıldı", Toast.LENGTH_SHORT).show()
                                                }
                                            }
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier.fillMaxSize()
                                        ) {
                                            Icon(
                                                imageVector = if (isHidden) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                                contentDescription = if (isHidden) "Göster" else "Gizle",
                                                tint = if (isHidden) themeAccentColor else Color.White,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                
                item(key = "section_tab_bar") {
                    Column(modifier = Modifier.fillMaxWidth().focusGroup()) {
                        LazyRow(
                            modifier = Modifier.fillMaxWidth(),
                            contentPadding = PaddingValues(horizontal = 32.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(20.dp)
                        ) {
                            itemsIndexed(sectionTabs) { index, tab ->
                                val isSelected = activeTab == tab
                                val tabShape = RoundedCornerShape(6.dp)
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .then(
                                            if (isSelected) Modifier.focusRequester(activeTabFocusRequester)
                                            else Modifier
                                        )
                                        .then(
                                            if (isTv && activeTab == "Detaylar") {
                                                Modifier.onPreviewKeyEvent { keyEvent ->
                                                    if (keyEvent.type == KeyEventType.KeyDown &&
                                                        keyEvent.key == Key.DirectionDown
                                                    ) {
                                                        moveDownFromDetaylarTab()
                                                    } else {
                                                        false
                                                    }
                                                }
                                            } else if (isTv && isSeries && activeTab == "Bölümler") {
                                                Modifier.onPreviewKeyEvent { keyEvent ->
                                                    if (keyEvent.type == KeyEventType.KeyDown &&
                                                        keyEvent.key == Key.DirectionDown
                                                    ) {
                                                        when {
                                                            episodesBySeason.isNotEmpty() -> scrollAndRequestFocus(
                                                                "episodes_header_section",
                                                                selectedSeasonChipFocusRequester,
                                                                16
                                                            )
                                                            filteredEpisodes.isNotEmpty() -> moveUpToEpisodesRow()
                                                            else -> false
                                                        }
                                                    } else {
                                                        false
                                                    }
                                                }
                                            } else {
                                                Modifier
                                            }
                                        )
                                        .tvFocusHighlight(
                                            shape = tabShape,
                                            scaleFactor = 1.02f,
                                            isTv = isTv
                                        )
                                        .clickable { activeTab = tab }
                                        .padding(vertical = 8.dp, horizontal = 8.dp)
                                ) {
                                    Text(
                                        text = tab.uppercase(),
                                        color = if (isSelected) Color.White else Color.White.copy(alpha = 0.5f),
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        fontSize = 14.sp
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    if (isSelected) {
                                        Box(modifier = Modifier.height(3.dp).width(24.dp).background(themeAccentColor, RoundedCornerShape(1.5.dp)))
                                    } else {
                                        Spacer(modifier = Modifier.height(3.dp))
                                    }
                                }
                            }
                        }
                        HorizontalDivider(
                            color = Color.White.copy(alpha = 0.1f),
                            thickness = 1.dp,
                            modifier = Modifier.padding(horizontal = 32.dp)
                        )
                    }
                }
            } else {
                // 1. INFUSE / PLEX HERO BACKDROP & HEADER AREA
                item {
                val heroHeight = if (isTv) 340.dp else 380.dp
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(heroHeight)
                        .background(
                            Brush.verticalGradient(
                                0.00f to dominantDarkColor,
                                0.65f to lerp(dominantDarkColor, cinematicDarkBase, 0.55f),
                                1.00f to cinematicDarkBase
                            )
                        )
                ) {
                    // Üst-sağ kısımda net duran arka plan görseli
                    if (heroBackdropRequest != null) {
                        AsyncImage(
                            model = heroBackdropRequest,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            alignment = Alignment.TopCenter,
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .fillMaxWidth(if (isTv) 0.74f else 1f)
                                .fillMaxHeight()
                        )
                    }

                    // Sola doğru koyu tonla yumuşak erime (üst-sağ net kalır)
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    0.00f to dominantDarkColor,
                                    (if (isTv) 0.28f else 0.14f) to dominantDarkColor.copy(alpha = if (isTv) 0.96f else 0.78f),
                                    (if (isTv) 0.52f else 0.44f) to dominantDarkColor.copy(alpha = if (isTv) 0.56f else 0.34f),
                                    0.78f to dominantDarkColor.copy(alpha = 0.08f),
                                    1.00f to Color.Transparent
                                )
                            )
                    )

                    // Alta doğru saf sinematik koyu tabana (#0B0B0F) pürüzsüz erime
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    0.00f to dominantDarkColor.copy(alpha = 0.16f),
                                    0.34f to Color.Transparent,
                                    0.62f to lerp(dominantDarkColor, cinematicDarkBase, 0.65f).copy(alpha = 0.78f),
                                    0.86f to cinematicDarkBase.copy(alpha = 0.96f),
                                    1.00f to cinematicDarkBase
                                )
                            )
                    )

                    // Başlık / TMDB Logosu + Minimal Kutucuklu Teknik Rozetler + Tür Hapları
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .fillMaxWidth(if (isTv) 0.64f else 1f)
                            .padding(horizontal = 20.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.Start
                    ) {
                        var logoLoadFailed by remember(detail.logoUrl) { mutableStateOf(false) }
                        val showLogo = !detail.logoUrl.isNullOrBlank() && !logoLoadFailed

                        if (showLogo) {
                            val maxLogoHeight = if (isTv) 104.dp else 86.dp
                            AsyncImage(
                                model = detail.logoUrl,
                                contentDescription = detail.title,
                                contentScale = ContentScale.Fit,
                                alignment = Alignment.CenterStart,
                                onError = { logoLoadFailed = true },
                                modifier = Modifier
                                    .fillMaxWidth(if (isTv) 0.72f else 0.76f)
                                    .heightIn(max = maxLogoHeight)
                                    .padding(bottom = 10.dp)
                            )
                        } else {
                            Text(
                                text = detail.title,
                                style = TextStyle(
                                    fontSize = if (isTv) 34.sp else 28.sp,
                                    fontWeight = FontWeight.Black,
                                    color = Color.White,
                                    lineHeight = if (isTv) 38.sp else 32.sp,
                                    letterSpacing = (-0.4).sp,
                                    shadow = Shadow(
                                        color = Color.Black.copy(alpha = 0.75f),
                                        offset = Offset(0f, 3f),
                                        blurRadius = 10f
                                    )
                                ),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(bottom = 10.dp)
                            )
                        }

                        // 1. Satır: FİLM/DİZİ + Türler + Yıl/Süre + Akıllı İşaret İkonları
                        DetailPrimaryMetaRow(
                            isSeries = isSeries,
                            genres = detail.genres,
                            yearDurationText = yearDurationMetaText,
                            smartSigns = smartSigns,
                            fallbackAgeRating = detail.safeAgeRating,
                            smartSignSummaryText = smartSignSummaryText,
                            showSmartSignSummaryInline = false,
                            genreContainerColor = ambientButtonColor,
                            genreBorderColor = ambientBorderColor,
                            genreTextColor = themeSoftAccentText,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )

                        // 2. Satır: Kalite + Durum + Puanlar (Platform, Çözünürlük/Dil/Durum, TMDB, IMDb)
                        DetailQualityAndRatingsRow(
                            platformLogo = resolvedHeroPlatformLogo,
                            providerName = detail.providerName,
                            technicalBadges = technicalBadges,
                            sourceScanStateFlow = sourceScanStateFlow,
                            onQualityBadgeClick = { showSourcePicker = true },
                            accentColor = themeAccentColor,
                            accentTextColor = themeSoftAccentText,
                            statusText = detail.status,
                            resolvedTmdbVoteAverage = resolvedTmdbVoteAverage,
                            tmdbVoteCount = detail.tmdbVoteCount,
                            onTmdbBadgeClick = onTmdbBadgeClick,
                            resolvedImdbRating = resolvedImdbRating,
                            onImdbBadgeClick = onImdbBadgeClick,
                            qualityBadgeFocusRequester = qualityBadgeFocusRequester,
                            qualityBadgeDownFocusRequester = primaryPlayFocusRequester,
                            isTv = isTv,
                            modifier = Modifier.padding(bottom = 2.dp)
                        )
                    }
                }
            }

            // 2. MAIN PLAY & ACTION BUTTONS ROW
            item {
                Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)) {
                    val primaryEpisode = primaryTargetEpisode
                    val resumeProgress = resumeCandidate?.second

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusGroup(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val hasReplay = resumeProgress != null && primaryEpisode != null
                        Button(
                            onClick = {
                                if (primaryEpisode != null && primaryEpisode.url.isNotBlank()) {
                                    onPlayEpisode(primaryEpisode)
                                } else {
                                    Toast.makeText(
                                        context,
                                        "Bu içerik için oynatılabilir kaynak bulunamadı.",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = themeAccentColor,
                                contentColor = themeOnAccentColor
                            ),
                            shape = RoundedCornerShape(30.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(52.dp)
                                .focusRequester(primaryPlayFocusRequester)
                                .focusProperties {
                                    left = FocusRequester.Cancel
                                    up = qualityBadgeFocusRequester
                                    if (!hasReplay) right = FocusRequester.Cancel
                                }
                                .tvFocusHighlight(
                                    shape = RoundedCornerShape(30.dp),
                                    scaleOnFocus = 1.04f
                                )
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Default.PlayArrow,
                                    contentDescription = "Oynat",
                                    tint = themeOnAccentColor,
                                    modifier = Modifier.size(26.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = when {
                                        resumeProgress != null && isSeries -> {
                                            val code = primaryEpisode?.episodeCode?.ifBlank { "1. Bölüm" } ?: "1. Bölüm"
                                            "İzlemeye Devam Et • $code (${WatchProgressHelper.formatTimestamp(resumeProgress.positionMs)})"
                                        }
                                        resumeProgress != null -> {
                                            "İzlemeye Devam Et • ${WatchProgressHelper.formatTimestamp(resumeProgress.positionMs)}"
                                        }
                                        isContinueWatchingNextEpisode && isSeries -> {
                                            val code = primaryEpisode?.episodeCode?.ifBlank { "1. Bölüm" } ?: "1. Bölüm"
                                            "İzlemeye Devam Et • $code"
                                        }
                                        isSeries -> {
                                            val code = primaryEpisode?.episodeCode?.ifBlank { "1. Bölüm" } ?: "1. Bölüm"
                                            "Oynat • $code"
                                        }
                                        else -> "Oynat"
                                    },
                                    fontWeight = FontWeight.Bold,
                                    fontSize = if (resumeProgress != null || isContinueWatchingNextEpisode) 14.sp else 16.sp,
                                    color = themeOnAccentColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        if (hasReplay) {
                            Surface(
                                shape = CircleShape,
                                color = ambientButtonColor,
                                border = BorderStroke(1.dp, ambientBorderColor),
                                modifier = Modifier
                                    .size(52.dp)
                                    .focusProperties {
                                        up = qualityBadgeFocusRequester
                                        right = FocusRequester.Cancel
                                    }
                                    .tvFocusHighlight(shape = CircleShape, scaleOnFocus = 1.04f)
                                    .clickable { openTrailer() }
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                    Icon(
                                        imageVector = Icons.Default.Replay,
                                        contentDescription = "Baştan İzle",
                                        tint = Color.White,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                        }
                    }

                    if (resumeProgress != null) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(4.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(Color.White.copy(alpha = 0.16f))
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxHeight()
                                        .fillMaxWidth(resumeProgress.progressFraction.coerceIn(0.03f, 1f))
                                        .background(themeAccentColor)
                                )
                            }
                            Text(
                                text = WatchProgressHelper.formatRemainingLabel(resumeProgress),
                                fontSize = 11.sp,
                                color = Color(0xFFCEC8D8),
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // ACTION ICON BUTTONS (Kaydet, Favori, Fragman, İndir, Paylaş, Gizle)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusGroup(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Kaydettiklerim (En soldaki)
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Surface(
                                shape = CircleShape,
                                color = if (isSaved) themeAccentColor else ambientButtonColor,
                                border = if (isSaved) null else BorderStroke(1.dp, ambientBorderColor),
                                modifier = Modifier
                                    .size(46.dp)
                                    .focusProperties { left = FocusRequester.Cancel }
                                    .tvFocusHighlight(shape = CircleShape, scaleOnFocus = 1.1f)
                                    .clickable {
                                        val added = onToggleSaved()
                                        val msg = if (added) "${detail.title} Kaydettiklerim'e eklendi" else "${detail.title} Kaydettiklerim'den çıkarıldı"
                                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                    }
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                    Icon(
                                        imageVector = if (isSaved) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                                        contentDescription = if (isSaved) "Kaydedilenlerden Çıkar" else "Kaydet",
                                        tint = Color.White,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = if (isSaved) "Kaydedildi" else "Kaydet",
                                fontSize = 11.sp,
                                color = if (isSaved) themeAccentColor else Color.Gray,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        // Favorilerim
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Surface(
                                shape = CircleShape,
                                color = if (isFavorite) Color(0xFFE11D48) else ambientButtonColor,
                                border = if (isFavorite) null else BorderStroke(1.dp, ambientBorderColor),
                                modifier = Modifier
                                    .size(46.dp)
                                    .tvFocusHighlight(shape = CircleShape, scaleOnFocus = 1.1f)
                                    .clickable {
                                        val added = onToggleFavorite()
                                        val msg = if (added) "${detail.title} Favorilerim'e eklendi" else "${detail.title} Favorilerim'den çıkarıldı"
                                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                    }
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                    Icon(
                                        imageVector = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                        contentDescription = if (isFavorite) "Favorilerden Çıkar" else "Favorilere Ekle",
                                        tint = Color.White,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = if (isFavorite) "Favori" else "Favorile",
                                fontSize = 11.sp,
                                color = if (isFavorite) Color(0xFFFDA4AF) else Color.Gray,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        // Fragman İzle
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Surface(
                                shape = CircleShape,
                                color = ambientButtonColor,
                                border = BorderStroke(1.dp, ambientBorderColor),
                                modifier = Modifier
                                    .size(46.dp)
                                    .tvFocusHighlight(shape = CircleShape, scaleOnFocus = 1.1f)
                                    .clickable { openTrailer() }
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                    Icon(
                                        Icons.Default.Movie,
                                        contentDescription = "Fragman",
                                        tint = Color(0xFFFF4757),
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Fragman", 
                                fontSize = 11.sp, 
                                color = Color.Gray,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        // İndir -> İndirdiklerim
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            val iconColor = when (downloadStatus) {
                                DownloadStatus.DOWNLOADED -> Color(0xFF10B981)
                                DownloadStatus.DOWNLOADING, DownloadStatus.QUEUED -> Color(0xFFF59E0B)
                                DownloadStatus.FAILED -> Color(0xFFEF4444)
                                else -> ambientButtonColor
                            }
                            val textColor = when (downloadStatus) {
                                DownloadStatus.DOWNLOADED -> Color(0xFF6EE7B7)
                                DownloadStatus.DOWNLOADING, DownloadStatus.QUEUED -> Color(0xFFFCD34D)
                                DownloadStatus.FAILED -> Color(0xFFFCA5A5)
                                else -> Color.Gray
                            }
                            val iconVector = when (downloadStatus) {
                                DownloadStatus.DOWNLOADED -> Icons.Default.Check
                                else -> Icons.Default.FileDownload
                            }
                            val labelText = when (downloadStatus) {
                                DownloadStatus.DOWNLOADED -> "İndirildi"
                                DownloadStatus.DOWNLOADING -> "İndiriliyor"
                                DownloadStatus.QUEUED -> "Kuyrukta"
                                DownloadStatus.FAILED -> "Hata"
                                else -> "İndir"
                            }

                            Surface(
                                shape = CircleShape,
                                color = iconColor,
                                border = if (downloadStatus == DownloadStatus.DOWNLOADED) null else BorderStroke(1.dp, ambientBorderColor),
                                modifier = Modifier
                                    .size(46.dp)
                                    .tvFocusHighlight(shape = CircleShape, scaleOnFocus = 1.1f)
                                    .clickable(enabled = downloadStatus != DownloadStatus.DOWNLOADED && downloadStatus != DownloadStatus.DOWNLOADING && downloadStatus != DownloadStatus.QUEUED) {
                                        val isNew = onDownload()
                                        val msg = if (isNew) {
                                            "${detail.title} indirme listesine eklendi"
                                        } else {
                                            "${detail.title} zaten indiriliyor veya indirildi"
                                        }
                                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                    }
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                    if (downloadStatus == DownloadStatus.DOWNLOADING || downloadStatus == DownloadStatus.QUEUED) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(24.dp),
                                            color = Color.White,
                                            strokeWidth = 2.dp
                                        )
                                    } else {
                                        Icon(
                                            imageVector = iconVector,
                                            contentDescription = labelText,
                                            tint = Color.White,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = labelText,
                                fontSize = 11.sp,
                                color = textColor,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        // Paylaş
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Surface(
                                shape = CircleShape,
                                color = ambientButtonColor,
                                border = BorderStroke(1.dp, ambientBorderColor),
                                modifier = Modifier
                                    .size(46.dp)
                                    .tvFocusHighlight(shape = CircleShape, scaleOnFocus = 1.1f)
                                    .clickable {
                                        runCatching {
                                            val sendIntent = Intent().apply {
                                                action = Intent.ACTION_SEND
                                                putExtra(Intent.EXTRA_TEXT, "FalconTV'de harika bir içerik: ${detail.title}")
                                                type = "text/plain"
                                            }
                                            context.startActivity(Intent.createChooser(sendIntent, "FalconTV Paylaş"))
                                        }.onFailure {
                                            Toast.makeText(
                                                context,
                                                "Bu cihazda paylaşım uygulaması bulunamadı.",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                    }
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                    Icon(
                                        Icons.AutoMirrored.Filled.OpenInNew,
                                        contentDescription = "Paylaş",
                                        tint = Color.White,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Paylaş", 
                                fontSize = 11.sp, 
                                color = Color.Gray,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        // Bir daha gösterme / Gizle (En sağdaki)
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Surface(
                                shape = CircleShape,
                                color = if (isHidden) themeAccentColor else ambientButtonColor,
                                border = if (isHidden) null else BorderStroke(1.dp, ambientBorderColor),
                                modifier = Modifier
                                    .size(46.dp)
                                    .focusProperties { right = FocusRequester.Cancel }
                                    .tvFocusHighlight(shape = CircleShape, scaleOnFocus = 1.1f)
                                    .clickable {
                                        val isNowHidden = onToggleHidden()
                                        if (isNowHidden) {
                                            Toast.makeText(context, "${detail.title} gizlendi", Toast.LENGTH_SHORT).show()
                                            onDismiss()
                                        } else {
                                            Toast.makeText(context, "${detail.title} tekrar görünür yapıldı", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                    Icon(
                                        if (isHidden) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                        contentDescription = if (isHidden) "Göster" else "Gizle",
                                        tint = Color.White,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = if (isHidden) "Gizlendi" else "Gizle",
                                fontSize = 11.sp,
                                color = if (isHidden) themeAccentColor else Color.Gray,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // 3. SYNOPSIS (SUMMARY DESCRIPTION)
            item {
                Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp)) {
                    Text(
                        text = if (detail.description.isNotBlank()) detail.description else "Falcon TV özel koleksiyonundan sürükleyici bir yapım. Sinematik atmosferi ve güçlü hikayesiyle keyifli seyirler dileriz!",
                        fontSize = 13.sp,
                        color = Color(0xFFD0D0D0),
                        lineHeight = 20.sp
                    )
                    if (smartSignSummaryText.isNotBlank()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = smartSignSummaryText,
                            fontSize = 11.sp,
                            color = Color.White.copy(alpha = 0.52f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // 4. NUVIO-ONE STYLE INTERACTIVE SECTION TAB BAR
            item(key = "section_tab_bar") {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .focusGroup()
                ) {
                    itemsIndexed(sectionTabs) { index, tab ->
                        val isSelected = activeTab == tab
                        val isFirst = index == 0
                        val isLast = index == sectionTabs.lastIndex
                        val pillShape = RoundedCornerShape(20.dp)
                        Surface(
                            shape = pillShape,
                            color = if (isSelected) themeAccentColor else ambientButtonColor,
                            border = if (isSelected) null else BorderStroke(1.dp, ambientBorderColor),
                            modifier = Modifier
                                .then(
                                    if (isSelected) Modifier.focusRequester(activeTabFocusRequester)
                                    else Modifier
                                )
                                .focusProperties {
                                    if (isFirst) left = FocusRequester.Cancel
                                    if (isLast) right = FocusRequester.Cancel
                                }
                                .tvFocusHighlight(shape = pillShape, scaleFactor = 1.02f, isTv = isTv)
                                .clickable { activeTab = tab }
                        ) {
                            Text(
                                text = tab,
                                color = if (isSelected) Color.White else Color.LightGray,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                fontSize = 13.sp,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }
            }

            // 5. BÖLÜMLER SEKSİYONU (SADECE DİZİLER İÇİN)
            if (isSeries && activeTab == "Bölümler") {
                item(key = "episodes_header_section") {
                    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Bölümler",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Text(
                                text = "${episodesBySeason[selectedSeason]?.size ?: detail.episodes.size} Bölüm",
                                fontSize = 12.sp,
                                color = Color.Gray
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))

                        if (episodesBySeason.isNotEmpty()) {
                            val seasonList = episodesBySeason.keys.toList()
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .focusGroup()
                            ) {
                                itemsIndexed(seasonList) { index, season ->
                                    val isSelected = season == selectedSeason
                                    val isFirst = index == 0
                                    val isLast = index == seasonList.lastIndex
                                    val attachSeasonRequester = isSelected || (selectedSeason !in seasonList && isFirst)
                                    val seasonShape = RoundedCornerShape(14.dp)
                                    var isSeasonFocused by remember { mutableStateOf(false) }
                                    Surface(
                                        modifier = Modifier
                                            .then(
                                                if (attachSeasonRequester) {
                                                    Modifier.focusRequester(selectedSeasonChipFocusRequester)
                                                } else {
                                                    Modifier
                                                }
                                            )
                                            .then(
                                                if (isTv) {
                                                    Modifier.onPreviewKeyEvent { keyEvent ->
                                                        if (keyEvent.type == KeyEventType.KeyDown) {
                                                            when (keyEvent.key) {
                                                                Key.DirectionUp -> moveUpToActiveTab()
                                                                Key.DirectionDown -> {
                                                                    if (detail.episodes.size <= 5) {
                                                                        if (filteredEpisodes.isNotEmpty()) {
                                                                            moveUpToEpisodesRow()
                                                                        } else {
                                                                            true
                                                                        }
                                                                    } else {
                                                                        false
                                                                    }
                                                                }
                                                                else -> false
                                                            }
                                                        } else {
                                                            false
                                                        }
                                                    }
                                                } else {
                                                    Modifier
                                                }
                                            )
                                            .focusProperties {
                                                if (isFirst) left = FocusRequester.Cancel
                                                if (isLast) right = FocusRequester.Cancel
                                            }
                                            .then(
                                                if (isTv) {
                                                    Modifier.onFocusChanged { state ->
                                                        val focusedNow = state.isFocused
                                                        if (isSeasonFocused != focusedNow) {
                                                            isSeasonFocused = focusedNow
                                                        }
                                                    }
                                                } else {
                                                    Modifier
                                                }
                                            )
                                            .tvFocusHighlight(
                                                shape = seasonShape,
                                                scaleFactor = 1.02f,
                                                isTv = isTv
                                            )
                                            .clickable { selectedSeason = season },
                                        shape = seasonShape,
                                        color = if (isSelected) Color(0xFF39352B) else ambientCardColor,
                                        border = if (isTv && isSeasonFocused) {
                                            null
                                        } else {
                                            BorderStroke(
                                                1.dp,
                                                if (isSelected) Color(0xFF8B8068) else ambientBorderColor
                                            )
                                        }
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            Text(
                                                text = season.toString() + ". Sezon",
                                                color = if (isSelected) Color.White else Color.LightGray,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 14.sp
                                            )
                                            Text(
                                                text = (episodesBySeason[season]?.size ?: 0).toString() + " bölüm",
                                                color = if (isSelected) Color(0xFFCEC8B8) else Color.Gray,
                                                fontSize = 11.sp
                                            )
                                        }
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                        }

                        if (detail.episodes.size > 5) {
                            TvFriendlySearchTextField(
                                value = episodeSearchQuery,
                                onValueChange = { episodeSearchQuery = it },
                                placeholderText = "Bölümlerde ara...",
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp)
                                    .height(48.dp)
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                        }
                    }
                }

                if (filteredEpisodes.isNotEmpty()) {
                    if (isTv) {
                        item(key = "episodes_horizontal_row_$selectedSeason") {
                            val tvEpisodesRowState = rememberLazyListState()
                            val firstVisibleEpisodeIndex by remember(filteredEpisodes.size) {
                                derivedStateOf {
                                    tvEpisodesRowState.firstVisibleItemIndex
                                        .coerceIn(0, (filteredEpisodes.size - 1).coerceAtLeast(0))
                                }
                            }
                            LaunchedEffect(selectedSeason, episodeSearchQuery) {
                                runCatching { tvEpisodesRowState.scrollToItem(0) }
                            }

                            LazyRow(
                                state = tvEpisodesRowState,
                                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .focusGroup()
                            ) {
                                itemsIndexed(
                                    items = filteredEpisodes,
                                    key = { index, ep ->
                                        "ep_h_${selectedSeason}_${index}_${ep.episodeCode}_${ep.url}"
                                    }
                                ) { index, ep ->
                                    val epProgress = watchProgressByEpisodeKey[
                                        WatchProgressHelper.normalizeEpisodeKey(ep.url)
                                    ]
                                    val episodeThumb = ep.thumbnailUrl
                                        .ifBlank { detail.backdropUrl.orEmpty() }
                                        .ifBlank { detail.posterUrl }

                                    TvHorizontalEpisodeCard(
                                        episode = ep,
                                        thumbnailUrl = episodeThumb,
                                        watchProgress = epProgress,
                                        isFirst = index == 0,
                                        isLast = index == filteredEpisodes.lastIndex,
                                        ambientCardColor = ambientCardColor,
                                        ambientBorderColor = ambientBorderColor,
                                        focusRequester = if (index == firstVisibleEpisodeIndex) {
                                            episodesRowFocusRequester
                                        } else {
                                            null
                                        },
                                        onMoveUp = moveUpFromEpisodesRow,
                                        onMoveDown = moveDownFromEpisodesRow,
                                        onClick = {
                                            if (ep.url.isNotBlank()) {
                                                onPlayEpisode(ep)
                                            } else {
                                                Toast.makeText(
                                                    context,
                                                    "Bu bölüm için oynatılabilir kaynak bulunamadı.",
                                                    Toast.LENGTH_SHORT
                                                ).show()
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    } else {
                        itemsIndexed(
                            items = filteredEpisodes,
                            key = { index, ep -> "ep_${selectedSeason}_${index}_${ep.episodeCode}_${ep.url}" }
                        ) { _, ep ->
                            val epProgress = watchProgressByEpisodeKey[
                                WatchProgressHelper.normalizeEpisodeKey(ep.url)
                            ]
                            val isCompleted = epProgress?.isCompleted == true
                            val isInProgress = epProgress != null && !isCompleted && epProgress.progressFraction > 0.01f
                            val episodeThumb = ep.thumbnailUrl
                                .ifBlank { detail.backdropUrl.orEmpty() }
                                .ifBlank { detail.posterUrl }

                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp, vertical = 5.dp)
                                    .tvFocusHighlight(
                                        shape = RoundedCornerShape(14.dp),
                                        borderColor = themeAccentColor,
                                        scaleOnFocus = 1.02f
                                    )
                                    .clickable {
                                        if (ep.url.isNotBlank()) {
                                            onPlayEpisode(ep)
                                        } else {
                                            Toast.makeText(
                                                context,
                                                "Bu bölüm için oynatılabilir kaynak bulunamadı.",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                    },
                            color = ambientCardColor,
                            border = BorderStroke(
                                width = 1.dp,
                                color = when {
                                    isInProgress -> themeAccentColor.copy(alpha = 0.55f)
                                    isCompleted -> Color(0xFF10B981).copy(alpha = 0.35f)
                                    else -> ambientBorderColor
                                }
                            ),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                // Sol tarafta küçük 16:9 yatay önizleme görseli
                                Box(
                                    modifier = Modifier
                                        .width(if (isTv) 168.dp else 136.dp)
                                        .aspectRatio(16f / 9f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Color.Black.copy(alpha = 0.45f))
                                ) {
                                    if (episodeThumb.isNotBlank()) {
                                        AsyncImage(
                                            model = episodeThumb,
                                            contentDescription = ep.title,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }

                                    // Hafif alt karartma (ilerleme çubuğu ve rozet okunurluğu için)
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(
                                                Brush.verticalGradient(
                                                    colors = listOf(
                                                        Color.Black.copy(alpha = 0.14f),
                                                        Color.Transparent,
                                                        Color.Black.copy(alpha = 0.55f)
                                                    )
                                                )
                                            )
                                    )

                                    // Ortada zarif küçük oynat ikonu
                                    Surface(
                                        color = Color.Black.copy(alpha = 0.55f),
                                        shape = CircleShape,
                                        modifier = Modifier.align(Alignment.Center)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.PlayArrow,
                                            contentDescription = "Oynat",
                                            tint = Color.White,
                                            modifier = Modifier
                                                .padding(6.dp)
                                                .size(18.dp)
                                        )
                                    }

                                    // Sol üstte bölüm kodu
                                    if (ep.episodeCode.isNotBlank()) {
                                        Surface(
                                            color = Color.Black.copy(alpha = 0.72f),
                                            shape = RoundedCornerShape(5.dp),
                                            modifier = Modifier
                                                .align(Alignment.TopStart)
                                                .padding(6.dp)
                                        ) {
                                            Text(
                                                text = ep.episodeCode,
                                                color = Color.White,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 10.sp,
                                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                            )
                                        }
                                    }

                                    // İzlenmiş bölümlerde zarif onay işareti (✓)
                                    if (isCompleted) {
                                        Surface(
                                            color = Color(0xFF10B981).copy(alpha = 0.92f),
                                            shape = CircleShape,
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .padding(6.dp)
                                                .size(22.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.Default.Check,
                                                    contentDescription = "İzlendi",
                                                    tint = Color.White,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                            }
                                        }
                                    }

                                    // Yarım kalan bölümlerde ince mor ilerleme çubuğu (#8B5CF6)
                                    if (isInProgress && epProgress != null) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.BottomStart)
                                                .fillMaxWidth()
                                                .height(3.dp)
                                                .background(Color.White.copy(alpha = 0.24f))
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxHeight()
                                                    .fillMaxWidth(epProgress.progressFraction.coerceIn(0.04f, 1f))
                                                    .background(themeAccentColor)
                                            )
                                        }
                                    }
                                }

                                // Sağ tarafta bölüm başlığı, süre/tarih ve izlenme durumu
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = ep.title,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = if (isTv) 15.sp else 14.sp,
                                            color = if (isCompleted) Color.White.copy(alpha = 0.80f) else Color.White,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )

                                        if (isCompleted) {
                                            Surface(
                                                color = Color(0xFF10B981).copy(alpha = 0.16f),
                                                border = BorderStroke(1.dp, Color(0xFF10B981).copy(alpha = 0.55f)),
                                                shape = RoundedCornerShape(8.dp)
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.Check,
                                                        contentDescription = "İzlendi",
                                                        tint = Color(0xFF34D399),
                                                        modifier = Modifier.size(12.dp)
                                                    )
                                                    Spacer(modifier = Modifier.width(3.dp))
                                                    Text(
                                                        text = "İzlendi",
                                                        color = Color(0xFF34D399),
                                                        fontWeight = FontWeight.SemiBold,
                                                        fontSize = 10.sp
                                                    )
                                                }
                                            }
                                        } else if (isInProgress && epProgress != null) {
                                            Surface(
                                                color = themeAccentColor.copy(alpha = 0.20f),
                                                border = BorderStroke(1.dp, themeAccentColor.copy(alpha = 0.60f)),
                                                shape = RoundedCornerShape(8.dp)
                                            ) {
                                                Text(
                                                    text = WatchProgressHelper.formatRemainingLabel(epProgress),
                                                    color = themeSoftAccentText,
                                                    fontWeight = FontWeight.SemiBold,
                                                    fontSize = 10.sp,
                                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                                )
                                            }
                                        }
                                    }

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        if (ep.duration.isNotBlank()) {
                                            Text(
                                                text = ep.duration,
                                                fontSize = 11.sp,
                                                color = Color.White.copy(alpha = 0.65f)
                                            )
                                        }
                                        if (ep.airDate.isNotBlank()) {
                                            Text(
                                                text = "• ${ep.airDate}",
                                                fontSize = 11.sp,
                                                color = Color.White.copy(alpha = 0.55f)
                                            )
                                        }
                                        if (ep.voteAverage > 0.0) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(
                                                    imageVector = Icons.Default.Star,
                                                    contentDescription = null,
                                                    tint = Color(0xFFF5C518),
                                                    modifier = Modifier.size(11.dp)
                                                )
                                                Spacer(modifier = Modifier.width(2.dp))
                                                Text(
                                                    text = String.format(Locale.US, "%.1f", ep.voteAverage),
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = Color(0xFFFDE68A)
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

                if (showEpisodeRatingMap) {
                    episodeRatingMapItems(
                        episodes = currentSeasonEpisodes,
                        selectedSeason = selectedSeason,
                        onSeasonSelected = { selectedSeason = it },
                        allSeasons = episodesBySeason.keys.toList(),
                        selectedPreviewEpisode = selectedRatingPreviewEpisode,
                        onTogglePreviewEpisode = { ep ->
                            selectedRatingPreviewEpisode = if (selectedRatingPreviewEpisode == ep) null else ep
                        },
                        onPlayEpisode = onPlayEpisode,
                        isTv = isTv,
                        accentColor = themeAccentColor,
                        cardColor = ambientCardColor,
                        cardBorderColor = ambientBorderColor,
                        seasonFocusRequester = ratingMapSeasonFocusRequester,
                        firstRowFocusRequester = ratingMapFirstRowFocusRequester,
                        lastRowFocusRequester = ratingMapLastRowFocusRequester,
                        previewPlayFocusRequester = ratingMapPreviewPlayFocusRequester,
                        onMoveUpToEpisodes = moveUpToEpisodesRow,
                        onMoveUpToSeasonChips = moveUpToRatingMapSeasonChips,
                        onMoveDownFromSeasonChips = moveDownFromRatingMapSeasonChips,
                        onMoveDownToPreviewPlay = moveDownToRatingMapPreviewPlay,
                        onMoveUpFromPreviewPlay = moveUpFromRatingMapPreviewPlay,
                        onMoveDownToCast = moveDownToCastSection
                    )
                }
            }

            // 6. OYUNCULAR SEKSİYONU (CAST SECTION)
            if (activeTab == "Oyuncular" || showExtraSeriesSectionsUnderEpisodes) {
                item(key = "cast_section") {
                    Column(modifier = Modifier.padding(top = 22.dp)) {
                        Text(
                            text = "Oyuncular ve Kadro",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
                        )

                        LazyRow(
                            state = castRowState,
                            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusGroup()
                        ) {
                            itemsIndexed(
                                items = displayCast,
                                key = { _, actor -> "${actor.personId}_${actor.name}_${actor.character}" }
                            ) { index, actor ->
                                val isFirst = index == 0
                                val isLast = index == displayCast.lastIndex
                                val cardShape = RoundedCornerShape(14.dp)
                                var isCastCardFocused by remember { mutableStateOf(false) }
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .width(96.dp)
                                        .clip(cardShape)
                                        .then(
                                            if (isFirst) Modifier.focusRequester(castFirstItemFocusRequester)
                                            else Modifier
                                        )
                                        .then(
                                            if (isTv && activeTab == "Oyuncular") {
                                                Modifier.onPreviewKeyEvent { keyEvent ->
                                                    if (keyEvent.type == KeyEventType.KeyDown &&
                                                        keyEvent.key == Key.DirectionUp
                                                    ) {
                                                        moveUpToActiveTab()
                                                    } else {
                                                        false
                                                    }
                                                }
                                            } else {
                                                Modifier
                                            }
                                        )
                                        .then(
                                            if (isTv && isFirst) {
                                                Modifier.onFocusChanged { state ->
                                                    val focusedNow = state.isFocused
                                                    if (focusedNow != isCastCardFocused) {
                                                        isCastCardFocused = focusedNow
                                                        Log.d(
                                                            "FocusTrace",
                                                            "focus cast_first actor=${actor.name} hasFocus=${state.hasFocus} isFocused=${state.isFocused}"
                                                        )
                                                    }
                                                }
                                            } else {
                                                Modifier
                                            }
                                        )
                                        .focusProperties {
                                            if (isFirst) left = FocusRequester.Cancel
                                            if (isLast) right = FocusRequester.Cancel
                                        }
                                        .tvFocusHighlight(
                                            shape = cardShape,
                                            scaleOnFocus = 1.07f,
                                            focusedBackgroundColor = Color.White.copy(alpha = 0.10f)
                                        )
                                        .clickable {
                                            selectedActor = actor
                                        }
                                        .padding(horizontal = 5.dp, vertical = 6.dp)
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = ambientButtonColor,
                                        border = BorderStroke(1.dp, ambientBorderColor),
                                        modifier = Modifier.size(72.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Default.Person,
                                                contentDescription = null,
                                                tint = Color.White.copy(alpha = 0.45f),
                                                modifier = Modifier.size(32.dp)
                                            )
                                            if (actor.imageUrl.isNotBlank()) {
                                                AsyncImage(
                                                    model = actor.imageUrl,
                                                    contentDescription = actor.name,
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier.fillMaxSize()
                                                )
                                            }
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = actor.name,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        textAlign = TextAlign.Center
                                    )
                                    Text(
                                        text = actor.character,
                                        fontSize = 11.sp,
                                        color = Color(0xFF9CA3AF),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 7. FRAGMANLAR SEKSİYONU (TRAILERS SECTION)
            if (activeTab == "Fragmanlar" || showExtraSeriesSectionsUnderEpisodes) {
                item(key = "trailer_section") {
                    Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 22.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Resmi Fragmanlar",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            if (!youtubeId.isNullOrBlank()) {
                                Surface(
                                    onClick = { openYouTubeVideoDirectly(context, youtubeId) },
                                    shape = RoundedCornerShape(20.dp),
                                    color = Color.Red.copy(alpha = 0.15f),
                                    border = BorderStroke(1.dp, Color.Red.copy(alpha = 0.4f)),
                                    modifier = Modifier.tvFocusHighlight(shape = RoundedCornerShape(20.dp), scaleOnFocus = 1.05f)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                            contentDescription = "YouTube'da Aç",
                                            tint = Color(0xFFFF4E4E),
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(modifier = Modifier.width(5.dp))
                                        Text(
                                            text = "YouTube'da Aç",
                                            color = Color.White,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(12.dp))

                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .tvFocusHighlight(shape = RoundedCornerShape(16.dp), scaleOnFocus = 1.02f)
                                .clickable { openTrailer() },
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = ambientCardColor),
                            border = BorderStroke(1.dp, ambientBorderColor)
                        ) {
                            Column {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(170.dp)
                                ) {
                                    AsyncImage(
                                        model = if (!youtubeId.isNullOrBlank()) "https://img.youtube.com/vi/$youtubeId/hqdefault.jpg" else if (detail.backdropUrl.orEmpty().isNotBlank()) detail.backdropUrl else detail.posterUrl,
                                        contentDescription = "Fragman",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    Surface(
                                        color = Color.Red,
                                        shape = RoundedCornerShape(4.dp),
                                        modifier = Modifier
                                            .align(Alignment.TopStart)
                                            .padding(10.dp)
                                    ) {
                                        Text(
                                            text = "HD 4K",
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 10.sp,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }

                                    if (!youtubeId.isNullOrBlank()) {
                                        IconButton(
                                            onClick = { openYouTubeVideoDirectly(context, youtubeId) },
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .padding(10.dp)
                                                .size(32.dp)
                                                .background(Color.Black.copy(alpha = 0.6f), CircleShape)
                                                .tvFocusHighlight(shape = CircleShape, scaleOnFocus = 1.08f)
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                                contentDescription = "YouTube'da Aç",
                                                tint = Color.White,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }

                                    Surface(
                                        color = Color.Black.copy(alpha = 0.7f),
                                        shape = CircleShape,
                                        modifier = Modifier.align(Alignment.Center)
                                    ) {
                                        Icon(
                                            Icons.Default.PlayArrow,
                                            contentDescription = "Oynat",
                                            tint = Color.White,
                                            modifier = Modifier.padding(12.dp).size(28.dp)
                                        )
                                    }
                                }
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Text(
                                        text = "${detail.title} - Orijinal Tanıtım Fragmanı",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        color = Color.White
                                    )
                                    Text(
                                        text = "Falcon TV Özel Çözünürlük • ${detail.year}",
                                        fontSize = 12.sp,
                                        color = Color.Gray
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 7.5 SERİ / EVREN KOLEKSİYONU (FRANCHISE COLLECTION STRIP)
            if (displayCollection != null && (activeTab == "Detaylar" || activeTab == "Benzerler")) {
                item(key = "franchise_collection_${displayCollection.id}") {
                    FranchiseCollectionSection(
                        collection = displayCollection,
                        currentMovieTitle = detail.title,
                        isTv = isTv,
                        accentColor = themeAccentColor,
                        cardColor = ambientCardColor,
                        borderColor = ambientBorderColor,
                        sectionFocusRequester = franchiseFocusRequester,
                        onMoveUp = if (isTv) moveUpToActiveTab else null,
                        onMoveDown = if (isTv && activeTab == "Detaylar") moveDownToProductionDetails else null,
                        onSelectMovie = { movie -> onSelectSimilarContent?.invoke(movie) }
                    )
                }
            }

            // 8. DAHA FAZLA BENZER İÇERİK (MORE LIKE THIS SECTION)
            if (activeTab == "Benzerler" || showExtraSeriesSectionsUnderEpisodes) {
                item(key = "similar_content_section") {
                    Column(modifier = Modifier.padding(top = 10.dp)) {
                        Text(
                            text = "Daha Fazla Benzer İçerik",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
                        )

                        if (displaySimilarItems.isEmpty()) {
                            Text(
                                text = "Benzer içerikler hazırlanıyor...",
                                fontSize = 13.sp,
                                color = Color.Gray,
                                modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)
                            )
                        } else {
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .focusGroup()
                            ) {
                                itemsIndexed(
                                    displaySimilarItems,
                                    key = { _, item -> item.id.ifBlank { item.detailUrl.ifBlank { item.title } } }
                                ) { index, similar ->
                                    val isFirst = index == 0
                                    val isLast = index == displaySimilarItems.lastIndex
                                    Card(
                                        modifier = Modifier
                                            .width(140.dp)
                                            .focusProperties {
                                                if (isFirst) left = FocusRequester.Cancel
                                                if (isLast) right = FocusRequester.Cancel
                                            }
                                            .tvFocusHighlight(
                                                shape = RoundedCornerShape(14.dp),
                                                borderColor = themeAccentColor,
                                                borderWidth = 2.5.dp,
                                                scaleOnFocus = 1.05f,
                                                glowColor = themeAccentColor
                                            )
                                            .clickable {
                                                onSelectSimilarContent?.invoke(similar)
                                            },
                                        colors = CardDefaults.cardColors(containerColor = ambientCardColor),
                                        border = BorderStroke(1.dp, ambientBorderColor),
                                        shape = RoundedCornerShape(14.dp)
                                    ) {
                                        Column {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .aspectRatio(2f / 3f)
                                                    .background(ambientCardColor)
                                            ) {
                                                if (similar.posterUrl.isNotBlank()) {
                                                    AsyncImage(
                                                        model = similar.posterUrl,
                                                        contentDescription = similar.title,
                                                        contentScale = ContentScale.Crop,
                                                        modifier = Modifier.fillMaxSize()
                                                    )
                                                }
                                                if (similar.rating.isNotBlank()) {
                                                    PosterRatingBadge(
                                                        rating = similar.rating,
                                                        modifier = Modifier
                                                            .align(Alignment.TopStart)
                                                            .padding(6.dp)
                                                    )
                                                }
                                            }
                                            Column(modifier = Modifier.padding(10.dp)) {
                                                Text(
                                                    text = similar.title,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 13.sp,
                                                    color = Color.White,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Spacer(modifier = Modifier.height(2.dp))
                                                Text(
                                                    text = if (similar.year.isNotBlank()) similar.year else similar.category,
                                                    fontSize = 11.sp,
                                                    color = Color.Gray,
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
                }
            }

            // 9. DİZİ / FİLM DETAYLARI TABLOSU (META DETAILS TABLE)
            if (activeTab == "Detaylar" || showExtraSeriesSectionsUnderEpisodes) {
                item(key = "production_details_section") {
                    val detailRows = remember(detail) {
                        val tableStatus = if (detail.status.equals("Devam Ediyor", ignoreCase = true) || 
                            detail.status.equals("Returning Series", ignoreCase = true)) "Sürüyor" else detail.status
                        listOf(
                            "Yayın Durumu" to tableStatus,
                            "Yayın Yılı" to detail.year,
                            "Süre" to detail.duration,
                            "Yönetmen" to detail.director,
                            "Menşe Ülke" to detail.country,
                            "Platform" to "Falcon TV VIP"
                        )
                    }
                    val moveUpFromProductionDetails: (() -> Boolean)? = if (isTv && activeTab == "Detaylar") {
                        {
                            if (displayCollection != null) {
                                moveUpToFranchiseCollection()
                            } else {
                                moveUpToActiveTab()
                            }
                        }
                    } else {
                        null
                    }
                    val scrollStepPx = with(density) { 96.dp.toPx() }
                    val topOffsetPx = with(density) { 24.dp.toPx() }.toInt()

                    Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 22.dp)) {
                        Text(
                            text = "Yapım Detayları",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.height(14.dp))

                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = ambientCardColor,
                            border = BorderStroke(1.dp, ambientBorderColor),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)) {
                                detailRows.forEachIndexed { rowIndex, (label, value) ->
                                    val isFirstRow = rowIndex == 0
                                    val isLastRow = rowIndex == detailRows.lastIndex
                                    DetailTableRow(
                                        label = label,
                                        value = value,
                                        isTv = isTv,
                                        accentColor = themeAccentColor,
                                        rowFocusRequester = if (isFirstRow) productionDetailsFocusRequester else null,
                                        isLastRow = isLastRow,
                                        onFocused = if (isTv) {
                                            {
                                                val visibleDetails = listState.layoutInfo.visibleItemsInfo
                                                    .firstOrNull { it.key == "production_details_section" }
                                                if (isFirstRow && visibleDetails != null) {
                                                    val viewportEnd = listState.layoutInfo.viewportEndOffset
                                                    if (visibleDetails.offset < 0 ||
                                                        visibleDetails.offset + visibleDetails.size > viewportEnd
                                                    ) {
                                                        coroutineScope.launch {
                                                            listState.animateScrollToItem(
                                                                index = visibleDetails.index,
                                                                scrollOffset = -topOffsetPx
                                                            )
                                                        }
                                                    }
                                                } else if (isLastRow && listState.canScrollForward) {
                                                    coroutineScope.launch {
                                                        listState.animateScrollBy(scrollStepPx)
                                                    }
                                                }
                                            }
                                        } else {
                                            null
                                        },
                                        onMoveUp = if (isFirstRow) moveUpFromProductionDetails else null,
                                        onMoveDownAtEnd = if (isTv && isLastRow) {
                                            {
                                                if (listState.canScrollForward) {
                                                    coroutineScope.launch {
                                                        listState.animateScrollBy(scrollStepPx)
                                                    }
                                                }
                                                true
                                            }
                                        } else {
                                            null
                                        }
                                    )
                                    if (!isLastRow) {
                                        HorizontalDivider(
                                            color = ambientBorderColor.copy(alpha = 0.45f),
                                            modifier = Modifier.padding(horizontal = 8.dp)
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(40.dp))
                    }
                }
            }
        }

        // FLOATING BACK BUTTON AT TOP-LEFT OVER BACKDROP (Only on touch/mobile; TV uses physical Back)
        if (!isTv) {
            IconButton(
                onClick = onDismiss,
                modifier = Modifier
                    .zIndex(5f)
                    .padding(16.dp)
                    .statusBarsPadding()
                    .background(ambientButtonColor, CircleShape)
                    .border(1.dp, ambientBorderColor, CircleShape)
            ) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Geri",
                    tint = Color.White
                )
            }
        }

        if (isExtractingStream) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .zIndex(20f)
            ) {
                FalconLoadingOverlay(
                    message = "Video kaynağı aranıyor..."
                )
            }
        }

        streamExtractError?.let { error ->
            val okFocusRequester = remember { FocusRequester() }
            LaunchedEffect(error, isTv) {
                if (!isTv) return@LaunchedEffect
                delay(80L)
                okFocusRequester.safeRequestFocus()
            }
            AlertDialog(
                onDismissRequest = onClearStreamError,
                title = { Text("Oynatıcı Hatası") },
                text = { Text(error) },
                confirmButton = {
                    TextButton(
                        onClick = onClearStreamError,
                        modifier = Modifier
                            .focusRequester(okFocusRequester)
                            .tvFocusHighlight(shape = RoundedCornerShape(10.dp))
                    ) {
                        Text("Tamam")
                    }
                }
            )
        }

        val activeActor = selectedActor
        if (activeActor != null) {
            ActorFilmographyDialog(
                actor = activeActor,
                isTv = isTv,
                onLoadCredits = onLoadActorCredits,
                onSelectContent = { item ->
                    selectedActor = null
                    onSelectSimilarContent?.invoke(item)
                },
                onDismiss = { selectedActor = null }
            )
        }

        if (showSourcePicker) {
            DetailSourcePickerSheet(
                fallbackTitle = detail.title,
                fallbackEpisodeLabel = fallbackTargetEpisodeLabel,
                isSeries = isSeries,
                scanStateFlow = sourceScanStateFlow,
                accentColor = themeAccentColor,
                isTv = isTv,
                onSelectSource = { selectedSource ->
                    showSourcePicker = false
                    onSelectPreScannedSource?.invoke(selectedSource)
                },
                onDismiss = { showSourcePicker = false }
            )
        }
    }
}

@Composable
private fun ActorFilmographyDialog(
    actor: CastMember,
    isTv: Boolean,
    onLoadCredits: (suspend (CastMember) -> Result<List<ContentItem>>)?,
    onSelectContent: (ContentItem) -> Unit,
    onDismiss: () -> Unit
) {
    var isLoading by remember(actor) { mutableStateOf(true) }
    var errorText by remember(actor) { mutableStateOf<String?>(null) }
    var credits by remember(actor) { mutableStateOf<List<ContentItem>>(emptyList()) }
    var selectedTypeFilter by remember(actor) { mutableStateOf("Tümü") }
    var retryNonce by remember(actor) { mutableIntStateOf(0) }
    val firstPosterFocusRequester = remember { FocusRequester() }
    val closeFocusRequester = remember { FocusRequester() }

    LaunchedEffect(actor, retryNonce) {
        if (onLoadCredits == null) {
            isLoading = false
            errorText = "Oyuncu içerikleri şu anda yüklenemiyor."
            return@LaunchedEffect
        }
        isLoading = true
        errorText = null
        onLoadCredits(actor)
            .onSuccess { items ->
                credits = items
                if (items.isEmpty()) {
                    errorText = "${actor.name} için listelenebilir film veya dizi bulunamadı."
                }
            }
            .onFailure { err ->
                errorText = err.localizedMessage ?: "Oyuncu filmografisi alınamadı."
            }
        isLoading = false
    }

    val filteredCredits = remember(credits, selectedTypeFilter) {
        when (selectedTypeFilter) {
            "Filmler" -> credits.filter { it.category == "Film" }
            "Diziler" -> credits.filter { it.category == "Dizi" }
            else -> credits
        }
    }

    LaunchedEffect(isLoading, filteredCredits.size, isTv) {
        if (!isTv || isLoading) return@LaunchedEffect
        delay(80L)
        if (filteredCredits.isNotEmpty()) {
            firstPosterFocusRequester.safeRequestFocus()
        } else {
            closeFocusRequester.safeRequestFocus()
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = Color(0xFF10131E),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
            modifier = Modifier
                .padding(horizontal = if (isTv) 36.dp else 16.dp, vertical = if (isTv) 24.dp else 20.dp)
                .widthIn(max = if (isTv) 860.dp else 620.dp)
                .fillMaxWidth()
                .fillMaxHeight(if (isTv) 0.88f else 0.84f)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = if (isTv) 22.dp else 16.dp, vertical = 16.dp)
            ) {
                // Header: Actor Photo + Name + Role + Close Button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = CircleShape,
                        color = Color(0xFF1E2235),
                        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)),
                        modifier = Modifier.size(if (isTv) 62.dp else 54.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Person,
                                contentDescription = null,
                                tint = Color.White.copy(alpha = 0.45f),
                                modifier = Modifier.size(28.dp)
                            )
                            if (actor.imageUrl.isNotBlank()) {
                                AsyncImage(
                                    model = actor.imageUrl,
                                    contentDescription = actor.name,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.width(14.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = actor.name,
                            color = Color.White,
                            fontSize = if (isTv) 20.sp else 18.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val roleSubtitle = buildString {
                            if (actor.character.isNotBlank()) {
                                append("Rol: ${actor.character}")
                            }
                            if (credits.isNotEmpty()) {
                                if (isNotEmpty()) append(" • ")
                                append("${credits.size} yapım")
                            }
                        }
                        if (roleSubtitle.isNotBlank()) {
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = roleSubtitle,
                                color = Color(0xFF9CA3AF),
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .focusRequester(closeFocusRequester)
                            .tvFocusHighlight(shape = CircleShape, scaleOnFocus = 1.10f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Kapat",
                            tint = Color.White
                        )
                    }
                }

                // Filter Chips (Tümü / Filmler / Diziler)
                if (credits.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(12.dp))
                    val movieCount = remember(credits) { credits.count { it.category == "Film" } }
                    val seriesCount = remember(credits) { credits.count { it.category == "Dizi" } }
                    val filterOptions = remember(credits.size, movieCount, seriesCount) {
                        buildList {
                            add("Tümü" to "Tümü (${credits.size})")
                            if (movieCount > 0) add("Filmler" to "Filmler ($movieCount)")
                            if (seriesCount > 0) add("Diziler" to "Diziler ($seriesCount)")
                        }
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        filterOptions.forEach { (filterKey, label) ->
                            val isSelected = selectedTypeFilter == filterKey
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    Color.White.copy(alpha = 0.08f)
                                },
                                border = BorderStroke(
                                    1.dp,
                                    if (isSelected) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.14f)
                                ),
                                modifier = Modifier
                                    .tvFocusHighlight(shape = RoundedCornerShape(50), scaleOnFocus = 1.05f)
                                    .clickable { selectedTypeFilter = filterKey }
                            ) {
                                Text(
                                    text = label,
                                    color = Color.White,
                                    fontSize = 12.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                Spacer(modifier = Modifier.height(12.dp))

                // Body: Loading / Error / Credits Grid
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) {
                    when {
                        isLoading -> {
                            Column(
                                modifier = Modifier.align(Alignment.Center),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                CircularProgressIndicator(
                                    color = MaterialTheme.colorScheme.primary,
                                    strokeWidth = 3.dp,
                                    modifier = Modifier.size(34.dp)
                                )
                                Text(
                                    text = "${actor.name} yapımları yükleniyor...",
                                    color = Color.White.copy(alpha = 0.78f),
                                    fontSize = 13.sp
                                )
                            }
                        }
                        filteredCredits.isEmpty() -> {
                            Column(
                                modifier = Modifier
                                    .align(Alignment.Center)
                                    .padding(horizontal = 24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    text = errorText ?: "Bu filtrede yapım bulunamadı.",
                                    color = Color.White.copy(alpha = 0.75f),
                                    fontSize = 14.sp,
                                    textAlign = TextAlign.Center
                                )
                                if (credits.isEmpty()) {
                                    Button(
                                        onClick = { retryNonce++ },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.tvFocusHighlight(shape = RoundedCornerShape(12.dp))
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Replay,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Tekrar Dene")
                                    }
                                }
                            }
                        }
                        else -> {
                            LazyVerticalGrid(
                                columns = GridCells.Adaptive(minSize = if (isTv) 128.dp else 104.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp),
                                contentPadding = PaddingValues(bottom = 8.dp),
                                modifier = Modifier.fillMaxSize()
                            ) {
                                gridItemsIndexed(
                                    items = filteredCredits,
                                    key = { _, item -> item.id }
                                ) { index, item ->
                                    val cardShape = RoundedCornerShape(12.dp)
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .then(
                                                if (index == 0) Modifier.focusRequester(firstPosterFocusRequester)
                                                else Modifier
                                            )
                                            .tvFocusHighlight(
                                                shape = cardShape,
                                                scaleOnFocus = 1.05f,
                                                focusedBackgroundColor = Color.White.copy(alpha = 0.12f)
                                            )
                                            .clip(cardShape)
                                            .clickable { onSelectContent(item) }
                                            .padding(4.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .aspectRatio(0.68f)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(Color(0xFF1A1E2E))
                                        ) {
                                            AsyncImage(
                                                model = item.posterUrl,
                                                contentDescription = item.title,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = Color.Black.copy(alpha = 0.72f),
                                                modifier = Modifier
                                                    .align(Alignment.TopStart)
                                                    .padding(6.dp)
                                            ) {
                                                Text(
                                                    text = item.category,
                                                    color = Color.White,
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                            if (item.year.isNotBlank()) {
                                                Surface(
                                                    shape = RoundedCornerShape(6.dp),
                                                    color = Color.Black.copy(alpha = 0.72f),
                                                    modifier = Modifier
                                                        .align(Alignment.TopEnd)
                                                        .padding(6.dp)
                                                ) {
                                                    Text(
                                                        text = item.year,
                                                        color = Color(0xFFE5E7EB),
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }
                                            if (item.rating.isNotBlank()) {
                                                PosterRatingBadge(
                                                    rating = item.rating,
                                                    modifier = Modifier
                                                        .align(Alignment.BottomStart)
                                                        .padding(6.dp)
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = item.title,
                                            color = Color.White,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (item.providerName.isNotBlank()) {
                                            Text(
                                                text = item.providerName,
                                                color = Color(0xFF9CA3AF),
                                                fontSize = 11.sp,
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
            }
        }
    }
}

internal fun extractYouTubeId(url: String?): String? {
    if (url.isNullOrBlank()) return null
    val trimmed = url.trim()
    val youtubeIdRegex = Regex("^[a-zA-Z0-9_-]{11}$")
    if (youtubeIdRegex.matches(trimmed)) {
        return trimmed
    }
    val candidate = when {
        trimmed.contains("embed/") -> {
            trimmed.substringAfter("embed/").substringBefore("?").substringBefore("&").substringBefore("/")
        }
        trimmed.contains("v=") -> {
            trimmed.substringAfter("v=").substringBefore("&").substringBefore("?").substringBefore("/")
        }
        trimmed.contains("youtu.be/") -> {
            trimmed.substringAfter("youtu.be/").substringBefore("?").substringBefore("&").substringBefore("/")
        }
        trimmed.contains("shorts/") -> {
            trimmed.substringAfter("shorts/").substringBefore("?").substringBefore("&").substringBefore("/")
        }
        trimmed.contains("v/") -> {
            trimmed.substringAfter("v/").substringBefore("?").substringBefore("&").substringBefore("/")
        }
        else -> {
            trimmed.substringAfterLast("/").substringBefore("?").substringBefore("&")
        }
    }
    return if (youtubeIdRegex.matches(candidate)) candidate else null
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@Composable
fun DetailTableRow(
    label: String,
    value: String,
    isTv: Boolean = false,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    rowFocusRequester: FocusRequester? = null,
    isLastRow: Boolean = false,
    onFocused: (() -> Unit)? = null,
    onMoveUp: (() -> Boolean)? = null,
    onMoveDownAtEnd: (() -> Boolean)? = null
) {
    var isFocused by remember { mutableStateOf(false) }
    val rowShape = RoundedCornerShape(10.dp)
    val focusedBg by animateColorAsState(
        targetValue = if (isTv && isFocused) accentColor.copy(alpha = 0.16f) else Color.Transparent,
        animationSpec = tween(durationMillis = 150),
        label = "detail_table_row_bg"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (isTv && rowFocusRequester != null) Modifier.focusRequester(rowFocusRequester) else Modifier)
            .then(
                if (isTv) {
                    Modifier
                        .onPreviewKeyEvent { keyEvent ->
                            if (keyEvent.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                            when (keyEvent.key) {
                                Key.DirectionUp -> onMoveUp?.invoke() ?: false
                                Key.DirectionDown -> onMoveDownAtEnd?.invoke() ?: false
                                else -> false
                            }
                        }
                        .focusProperties {
                            left = FocusRequester.Cancel
                            right = FocusRequester.Cancel
                            if (isLastRow) {
                                down = FocusRequester.Cancel
                            }
                        }
                        .tvFocusHighlight(
                            shape = rowShape,
                            strokeWidth = 2.dp,
                            scaleFactor = 1.01f,
                            isTv = true
                        )
                        .onFocusChanged { state ->
                            val focusedNow = state.isFocused
                            if (focusedNow != isFocused) {
                                isFocused = focusedNow
                                if (focusedNow) {
                                    onFocused?.invoke()
                                }
                            }
                        }
                        .clip(rowShape)
                        .background(focusedBg, rowShape)
                        .focusable()
                } else {
                    Modifier
                }
            )
            .padding(horizontal = 8.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            color = if (isTv && isFocused) accentColor else Color(0xFFB0B0B0),
            fontSize = 14.sp,
            modifier = Modifier.padding(end = 16.dp)
        )
        Text(
            text = value.ifBlank { "-" },
            color = Color.White,
            fontWeight = FontWeight.Medium,
            fontSize = 14.sp,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1f, fill = false)
        )
    }
}

private fun Modifier.ratingMapCardTopBorder(borderColor: Color): Modifier = drawWithContent {
    drawContent()
    val strokePx = 1.dp.toPx()
    val half = strokePx / 2f
    val r = 16.dp.toPx().coerceAtMost(size.height)
    val path = Path().apply {
        moveTo(half, size.height)
        lineTo(half, r)
        quadraticTo(half, half, r, half)
        lineTo(size.width - r, half)
        quadraticTo(size.width - half, half, size.width - half, r)
        lineTo(size.width - half, size.height)
    }
    drawPath(path = path, color = borderColor, style = Stroke(width = strokePx))
}

private fun Modifier.ratingMapCardSideBorders(borderColor: Color): Modifier = drawWithContent {
    drawContent()
    val strokePx = 1.dp.toPx()
    val half = strokePx / 2f
    drawLine(
        color = borderColor,
        start = Offset(half, 0f),
        end = Offset(half, size.height),
        strokeWidth = strokePx
    )
    drawLine(
        color = borderColor,
        start = Offset(size.width - half, 0f),
        end = Offset(size.width - half, size.height),
        strokeWidth = strokePx
    )
}

private fun Modifier.ratingMapCardBottomBorder(borderColor: Color): Modifier = drawWithContent {
    drawContent()
    val strokePx = 1.dp.toPx()
    val half = strokePx / 2f
    val r = 16.dp.toPx().coerceAtMost(size.height)
    val path = Path().apply {
        moveTo(half, 0f)
        lineTo(half, size.height - r)
        quadraticTo(half, size.height - half, r, size.height - half)
        lineTo(size.width - r, size.height - half)
        quadraticTo(size.width - half, size.height - half, size.width - half, size.height - r)
        lineTo(size.width - half, 0f)
    }
    drawPath(path = path, color = borderColor, style = Stroke(width = strokePx))
}

private fun LazyListScope.episodeRatingMapItems(
    episodes: List<Episode>,
    selectedSeason: Int,
    onSeasonSelected: (Int) -> Unit,
    allSeasons: List<Int>,
    selectedPreviewEpisode: Episode?,
    onTogglePreviewEpisode: (Episode) -> Unit,
    onPlayEpisode: (Episode) -> Unit,
    isTv: Boolean,
    accentColor: Color,
    cardColor: Color = Color(0xFF14141E).copy(alpha = 0.85f),
    cardBorderColor: Color = Color.White.copy(alpha = 0.08f),
    seasonFocusRequester: FocusRequester? = null,
    firstRowFocusRequester: FocusRequester? = null,
    lastRowFocusRequester: FocusRequester? = null,
    previewPlayFocusRequester: FocusRequester? = null,
    onMoveUpToEpisodes: (() -> Boolean)? = null,
    onMoveUpToSeasonChips: (() -> Boolean)? = null,
    onMoveDownFromSeasonChips: (() -> Boolean)? = null,
    onMoveDownToPreviewPlay: (() -> Boolean)? = null,
    onMoveUpFromPreviewPlay: (() -> Boolean)? = null,
    onMoveDownToCast: (() -> Boolean)? = null
) {
    val ratedEpisodes = episodes.filter { it.voteAverage > 0.0 }
    val seasonAvg = if (ratedEpisodes.isNotEmpty()) {
        ratedEpisodes.map { it.voteAverage }.average()
    } else {
        0.0
    }
    val bestEpisode = ratedEpisodes.maxByOrNull { it.voteAverage }
    val worstEpisode = ratedEpisodes.minByOrNull { it.voteAverage }
    val chunkedEpisodes = if (ratedEpisodes.isNotEmpty()) episodes.chunked(10) else emptyList()
    val firstRatedRowIndex = chunkedEpisodes.indexOfFirst { row -> row.any { it.voteAverage > 0.0 } }
    val lastRatedRowIndex = chunkedEpisodes.indexOfLast { row -> row.any { it.voteAverage > 0.0 } }

    // 1. Başlık ve Sezon Sekmeleri (Sabit key ile sezon değişiminde odak korunur)
    item(key = "episode_rating_map_header") {
        val topShape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 20.dp, top = 12.dp)
                .clip(topShape)
                .background(cardColor, topShape)
                .ratingMapCardTopBorder(cardBorderColor)
                .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Derecelendirme Haritası",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = Color(0xFFFBBF24).copy(alpha = 0.15f),
                    border = BorderStroke(1.dp, Color(0xFFFBBF24).copy(alpha = 0.3f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Star,
                            contentDescription = null,
                            tint = Color(0xFFFBBF24),
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = if (ratedEpisodes.isNotEmpty()) {
                                "Ortalama ${String.format(Locale.US, "%.1f", seasonAvg)} • ${ratedEpisodes.size} bölüm derecelendirildi"
                            } else {
                                "Bu sezonda puan yok"
                            },
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFFBBF24)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            if (allSeasons.size > 1) {
                val selectedSeasonIdx = allSeasons.indexOf(selectedSeason).takeIf { it >= 0 } ?: 0
                val seasonRowState = rememberLazyListState(initialFirstVisibleItemIndex = selectedSeasonIdx)
                LaunchedEffect(selectedSeason, allSeasons) {
                    if (selectedSeasonIdx in allSeasons.indices) {
                        val isVisible = seasonRowState.layoutInfo.visibleItemsInfo.any { it.index == selectedSeasonIdx }
                        if (!isVisible) {
                            runCatching { seasonRowState.scrollToItem(selectedSeasonIdx) }
                        }
                    }
                }
                LazyRow(
                    state = seasonRowState,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 6.dp)
                ) {
                    itemsIndexed(
                        items = allSeasons,
                        key = { _, season -> "rating_map_season_$season" }
                    ) { index, season ->
                        val isSelected = season == selectedSeason
                        val isFirst = index == 0
                        val isLast = index == allSeasons.lastIndex
                        val chipShape = RoundedCornerShape(12.dp)
                        var isFocused by remember { mutableStateOf(false) }
                        Surface(
                            shape = chipShape,
                            color = when {
                                isSelected -> accentColor
                                isTv && isFocused -> Color.White.copy(alpha = 0.18f)
                                else -> cardColor
                            },
                            border = when {
                                isTv && isFocused -> null
                                isSelected -> BorderStroke(1.dp, Color.White.copy(alpha = 0.35f))
                                else -> BorderStroke(1.dp, cardBorderColor)
                            },
                            shadowElevation = if (isTv && isFocused) 8.dp else 0.dp,
                            modifier = Modifier
                                .tvFocusHighlight(shape = chipShape, scaleFactor = 1.02f, isTv = isTv)
                                .then(
                                    if (index == selectedSeasonIdx && seasonFocusRequester != null) {
                                        Modifier.focusRequester(seasonFocusRequester)
                                    } else {
                                        Modifier
                                    }
                                )
                                .then(
                                    if (isTv) {
                                        Modifier
                                            .onPreviewKeyEvent { keyEvent ->
                                                if (keyEvent.type == KeyEventType.KeyDown) {
                                                    when (keyEvent.key) {
                                                        Key.DirectionLeft -> isFirst
                                                        Key.DirectionRight -> isLast
                                                        Key.DirectionUp -> onMoveUpToEpisodes?.invoke() ?: false
                                                        Key.DirectionDown -> onMoveDownFromSeasonChips?.invoke() ?: false
                                                        else -> false
                                                    }
                                                } else {
                                                    false
                                                }
                                            }
                                            .onFocusChanged { state ->
                                                val focusedNow = state.isFocused
                                                if (focusedNow != isFocused) {
                                                    isFocused = focusedNow
                                                    Log.d(
                                                        "FocusTrace",
                                                        "focus rating_map_season season=$season hasFocus=${state.hasFocus} isFocused=${state.isFocused}"
                                                    )
                                                }
                                            }
                                    } else {
                                        Modifier
                                    }
                                )
                                .clip(chipShape)
                                .clickable { onSeasonSelected(season) }
                        ) {
                            Text(
                                text = "$season. Sezon",
                                fontSize = 12.sp,
                                fontWeight = if (isSelected || isFocused) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected || isFocused) Color.White else Color.LightGray,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }

            if (ratedEpisodes.isEmpty()) {
                Text(
                    text = "Bu sezon için derecelendirme verisi henüz bulunmuyor.",
                    fontSize = 12.sp,
                    color = Color.LightGray.copy(alpha = 0.75f),
                    modifier = Modifier.padding(vertical = 6.dp)
                )
            }
        }
    }

    // 2. Derecelendirme Izgarası (Her satır ayrı sabit key'li LazyColumn öğesi -> D-Pad akıcı dikey geçiş)
    itemsIndexed(
        items = chunkedEpisodes,
        key = { rowIndex, _ -> "episode_rating_map_row_$rowIndex" }
    ) { rowIndex, rowEpisodes ->
        val firstFocusableIdx = remember(rowEpisodes, isTv) {
            if (isTv) rowEpisodes.indexOfFirst { it.voteAverage > 0.0 } else 0
        }
        val lastFocusableIdx = remember(rowEpisodes, isTv) {
            if (isTv) rowEpisodes.indexOfLast { it.voteAverage > 0.0 } else rowEpisodes.lastIndex
        }
        val lastRowTargetIdx = remember(rowEpisodes, selectedPreviewEpisode, firstFocusableIdx) {
            val selectedIdx = selectedPreviewEpisode?.let { previewEp ->
                rowEpisodes.indexOfFirst { it == previewEp && it.voteAverage > 0.0 }
            } ?: -1
            if (selectedIdx >= 0) selectedIdx else firstFocusableIdx
        }
        val isTopRatedRow = rowIndex == 0 || rowIndex == firstRatedRowIndex
        val isBottomRatedRow = rowIndex == chunkedEpisodes.lastIndex || rowIndex == lastRatedRowIndex
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .background(cardColor)
                .ratingMapCardSideBorders(cardBorderColor)
                .padding(horizontal = 16.dp, vertical = 3.dp)
        ) {
            rowEpisodes.forEachIndexed { colIndex, ep ->
                val rating = ep.voteAverage
                val hasRating = rating > 0.0
                val isInteractive = !isTv || hasRating
                val boxColor = when {
                    rating >= 9.0 -> Color(0xFF1E7E34) // Dark Green
                    rating >= 8.0 -> Color(0xFF4CAF50) // Light Green
                    rating >= 7.0 -> Color(0xFFFBC02D) // Yellow
                    rating >= 6.0 -> Color(0xFFE65100) // Orange
                    rating > 0.0 -> Color(0xFFD32F2F)  // Red
                    else -> Color(0xFF333344)           // Unrated fallback
                }
                val isSelected = selectedPreviewEpisode == ep
                val boxShape = RoundedCornerShape(8.dp)

                if (isInteractive) {
                    var isFocused by remember(ep.episodeCode, ep.url) { mutableStateOf(false) }
                    val attachSingleSeasonRequester =
                        allSeasons.size <= 1 && rowIndex == firstRatedRowIndex && colIndex == firstFocusableIdx && seasonFocusRequester != null
                    val attachFirstRowRequester =
                        rowIndex == firstRatedRowIndex && colIndex == firstFocusableIdx && firstRowFocusRequester != null
                    val attachLastRowRequester =
                        rowIndex == lastRatedRowIndex && colIndex == lastRowTargetIdx && lastRowFocusRequester != null
                    Surface(
                        shape = boxShape,
                        color = boxColor,
                        border = if (isSelected) BorderStroke(2.dp, Color.White) else null,
                        shadowElevation = if (isTv && isFocused) 10.dp else 0.dp,
                        modifier = Modifier
                            .size(if (isTv) 38.dp else 34.dp)
                            .tvFocusHighlight(shape = boxShape, scaleFactor = 1.10f, isTv = isTv)
                            .then(
                                if (attachSingleSeasonRequester) Modifier.focusRequester(seasonFocusRequester!!) else Modifier
                            )
                            .then(
                                if (attachFirstRowRequester) Modifier.focusRequester(firstRowFocusRequester!!) else Modifier
                            )
                            .then(
                                if (attachLastRowRequester) Modifier.focusRequester(lastRowFocusRequester!!) else Modifier
                            )
                            .then(
                                if (isTv) {
                                    Modifier.onPreviewKeyEvent { keyEvent ->
                                        if (keyEvent.type == KeyEventType.KeyDown) {
                                            when (keyEvent.key) {
                                                Key.DirectionLeft -> colIndex == firstFocusableIdx
                                                Key.DirectionRight -> colIndex == lastFocusableIdx
                                                Key.DirectionUp -> {
                                                    if (isTopRatedRow) {
                                                        if (allSeasons.size > 1) {
                                                            onMoveUpToSeasonChips?.invoke() ?: false
                                                        } else {
                                                            onMoveUpToEpisodes?.invoke() ?: false
                                                        }
                                                    } else {
                                                        false
                                                    }
                                                }
                                                Key.DirectionDown -> {
                                                    if (isBottomRatedRow) {
                                                        if (selectedPreviewEpisode != null) {
                                                            onMoveDownToPreviewPlay?.invoke() ?: false
                                                        } else {
                                                            onMoveDownToCast?.invoke() ?: false
                                                        }
                                                    } else {
                                                        false
                                                    }
                                                }
                                                else -> false
                                            }
                                        } else {
                                            false
                                        }
                                    }
                                } else {
                                    Modifier
                                }
                            )
                            .then(
                                if (isTv) {
                                    Modifier.onFocusChanged { state ->
                                        val focusedNow = state.isFocused
                                        if (focusedNow != isFocused) {
                                            isFocused = focusedNow
                                            Log.d(
                                                "FocusTrace",
                                                "focus rating_box row=$rowIndex col=$colIndex code=${ep.episodeCode} hasFocus=${state.hasFocus} isFocused=${state.isFocused}"
                                            )
                                        }
                                    }
                                } else {
                                    Modifier
                                }
                            )
                            .clip(boxShape)
                            .clickable { onTogglePreviewEpisode(ep) }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = if (hasRating) String.format(Locale.US, "%.1f", rating) else "-",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (rating >= 7.0 && rating < 8.0) Color.Black else Color.White
                            )
                        }
                    }
                } else {
                    // TV'de "-" (puansız) kutucuklar odak dışı bırakılır
                    Surface(
                        shape = boxShape,
                        color = boxColor.copy(alpha = 0.55f),
                        modifier = Modifier
                            .size(38.dp)
                            .focusProperties { canFocus = false }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "-",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White.copy(alpha = 0.55f)
                            )
                        }
                    }
                }
            }
        }
    }

    // 3. Seçili Bölüm Önizleme Kartı (Tıklandığında açılır)
    if (ratedEpisodes.isNotEmpty() && selectedPreviewEpisode != null) {
        val ep = selectedPreviewEpisode
        item(key = "episode_rating_map_preview") {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .background(cardColor)
                    .ratingMapCardSideBorders(cardBorderColor)
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = cardColor,
                    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${ep.episodeCode} • ${ep.title}",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            if (ep.duration.isNotBlank()) {
                                Text(
                                    text = "Süre: ${ep.duration}",
                                    fontSize = 11.sp,
                                    color = Color.Gray
                                )
                            }
                        }
                        val playShape = RoundedCornerShape(8.dp)
                        var isPlayFocused by remember { mutableStateOf(false) }
                        Surface(
                            shape = playShape,
                            color = accentColor,
                            shadowElevation = if (isTv && isPlayFocused) 8.dp else 0.dp,
                            modifier = Modifier
                                .tvFocusHighlight(shape = playShape, scaleFactor = 1.06f, isTv = isTv)
                                .then(
                                    if (previewPlayFocusRequester != null) {
                                        Modifier.focusRequester(previewPlayFocusRequester)
                                    } else {
                                        Modifier
                                    }
                                )
                                .then(
                                    if (isTv) {
                                        Modifier.onPreviewKeyEvent { keyEvent ->
                                            if (keyEvent.type == KeyEventType.KeyDown) {
                                                when (keyEvent.key) {
                                                    Key.DirectionLeft, Key.DirectionRight -> true
                                                    Key.DirectionUp -> onMoveUpFromPreviewPlay?.invoke() ?: false
                                                    Key.DirectionDown -> onMoveDownToCast?.invoke() ?: false
                                                    else -> false
                                                }
                                            } else {
                                                false
                                            }
                                        }
                                    } else {
                                        Modifier
                                    }
                                )
                                .then(
                                    if (isTv) {
                                        Modifier.onFocusChanged { state ->
                                            val focusedNow = state.isFocused
                                            if (focusedNow != isPlayFocused) {
                                                isPlayFocused = focusedNow
                                                Log.d(
                                                    "FocusTrace",
                                                    "focus rating_preview_play code=${ep.episodeCode} hasFocus=${state.hasFocus} isFocused=${state.isFocused}"
                                                )
                                            }
                                        }
                                    } else {
                                        Modifier
                                    }
                                )
                                .clip(playShape)
                                .clickable { onPlayEpisode(ep) }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Default.PlayArrow, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                                Text("İzle", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.White)
                            }
                        }
                    }
                }
            }
        }
    }

    // 4. Renk Skalası Göstergesi ve En İyi/En Düşük Özeti
    item(key = "episode_rating_map_footer") {
        val bottomShape = RoundedCornerShape(bottomStart = 16.dp, bottomEnd = 16.dp)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 20.dp, bottom = 12.dp)
                .clip(bottomShape)
                .background(cardColor, bottomShape)
                .ratingMapCardBottomBorder(cardBorderColor)
                .padding(start = 16.dp, end = 16.dp, top = if (ratedEpisodes.isNotEmpty()) 10.dp else 4.dp, bottom = 16.dp)
        ) {
            if (ratedEpisodes.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RatingLegendItem("9.0+", Color(0xFF1E7E34))
                    RatingLegendItem("8.0-8.9", Color(0xFF4CAF50))
                    RatingLegendItem("7.0-7.9", Color(0xFFFBC02D))
                    RatingLegendItem("6.0-6.9", Color(0xFFE65100))
                    RatingLegendItem("< 6.0", Color(0xFFD32F2F))
                }

                if (bestEpisode != null || worstEpisode != null) {
                    Spacer(modifier = Modifier.height(10.dp))
                    HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        bestEpisode?.let { ep ->
                            Text(
                                text = "🏆 En iyi: ${ep.episodeCode} (${String.format(Locale.US, "%.1f", ep.voteAverage)})",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFF4CAF50)
                            )
                        }
                        worstEpisode?.let { ep ->
                            Text(
                                text = "🔻 En düşük: ${ep.episodeCode} (${String.format(Locale.US, "%.1f", ep.voteAverage)})",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFFEF4444)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RatingLegendItem(label: String, color: Color) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            fontSize = 10.sp,
            color = Color.Gray,
            fontWeight = FontWeight.Medium
        )
    }
}

private data class DetailTechBadge(
    val label: String,
    val containerColor: Color = Color.White.copy(alpha = 0.09f),
    val borderColor: Color = Color.White.copy(alpha = 0.24f),
    val textColor: Color = Color(0xFFF3F4F6),
    val showStar: Boolean = false
)

private fun buildDetailTechnicalBadges(
    detail: ContentDetail,
    accentColor: Color,
    accentTextColor: Color
): List<DetailTechBadge> {
    // Canlı taranan çözünürlük rozeti LiveQualityScanBadge tarafından gösterilir.
    return emptyList()
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DetailPrimaryMetaRow(
    isSeries: Boolean,
    genres: List<String>,
    yearDurationText: String,
    smartSigns: List<com.example.falcontv.data.model.SmartSign>,
    fallbackAgeRating: String?,
    smartSignSummaryText: String,
    showSmartSignSummaryInline: Boolean,
    genreContainerColor: Color,
    genreBorderColor: Color?,
    genreTextColor: Color,
    modifier: Modifier = Modifier
) {
    FlowRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
        itemVerticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            color = MaterialTheme.colorScheme.primary,
            shape = RoundedCornerShape(4.dp)
        ) {
            Text(
                text = if (isSeries) "DİZİ" else "FİLM",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
            )
        }

        genres.forEach { genre ->
            Surface(
                color = genreContainerColor,
                border = genreBorderColor?.let { BorderStroke(1.dp, it) },
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(
                    text = genre,
                    fontSize = 11.sp,
                    color = genreTextColor,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                )
            }
        }

        if (yearDurationText.isNotBlank()) {
            Text(
                text = yearDurationText,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = Color.White.copy(alpha = 0.84f),
                maxLines = 1
            )
        }

        if (smartSigns.isNotEmpty()) {
            SmartSignsRow(
                signs = smartSigns,
                showLabels = false,
                circleSize = 22.dp
            )
        } else if (!fallbackAgeRating.isNullOrBlank()) {
            Surface(
                color = Color.White.copy(alpha = 0.08f),
                shape = RoundedCornerShape(6.dp),
                border = BorderStroke(1.dp, Color(0xFFFF4757).copy(alpha = 0.7f))
            ) {
                Text(
                    text = fallbackAgeRating,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    color = Color(0xFFFF6B7A),
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                )
            }
        }

        if (showSmartSignSummaryInline && smartSignSummaryText.isNotBlank()) {
            Text(
                text = smartSignSummaryText,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                color = Color.White.copy(alpha = 0.72f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DetailQualityAndRatingsRow(
    platformLogo: com.example.falcontv.data.model.ResolvedPlatformLogo?,
    providerName: String,
    technicalBadges: List<DetailTechBadge>,
    sourceScanStateFlow: StateFlow<DetailSourceScanState>,
    onQualityBadgeClick: () -> Unit,
    accentColor: Color,
    accentTextColor: Color,
    statusText: String,
    resolvedTmdbVoteAverage: Double?,
    tmdbVoteCount: Int?,
    onTmdbBadgeClick: (() -> Unit)?,
    resolvedImdbRating: String?,
    onImdbBadgeClick: (() -> Unit)?,
    qualityBadgeFocusRequester: FocusRequester? = null,
    qualityBadgeDownFocusRequester: FocusRequester? = null,
    isTv: Boolean = false,
    modifier: Modifier = Modifier
) {
    FlowRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
        itemVerticalAlignment = Alignment.CenterVertically
    ) {
        if (platformLogo != null) {
            val logoColorFilter = if (platformLogo.requiresLightTintOnDark) {
                androidx.compose.ui.graphics.ColorFilter.tint(Color.White)
            } else {
                null
            }
            when {
                platformLogo.isCompactLogo -> {
                    AsyncImage(
                        model = platformLogo.model,
                        contentDescription = providerName.ifBlank { "Platform" },
                        contentScale = ContentScale.Fit,
                        colorFilter = logoColorFilter,
                        modifier = Modifier.sizeIn(maxWidth = 32.dp, maxHeight = 22.dp)
                    )
                }
                platformLogo.isSquareIcon -> {
                    AsyncImage(
                        model = platformLogo.model,
                        contentDescription = providerName.ifBlank { "Platform" },
                        contentScale = ContentScale.Crop,
                        colorFilter = logoColorFilter,
                        modifier = Modifier
                            .size(20.dp)
                            .clip(RoundedCornerShape(5.dp))
                    )
                }
                else -> {
                    AsyncImage(
                        model = platformLogo.model,
                        contentDescription = providerName.ifBlank { "Platform" },
                        contentScale = ContentScale.Fit,
                        colorFilter = logoColorFilter,
                        modifier = Modifier.sizeIn(maxWidth = 56.dp, maxHeight = 20.dp)
                    )
                }
            }
        }

        LiveQualityScanBadge(
            scanStateFlow = sourceScanStateFlow,
            accentColor = accentColor,
            accentTextColor = accentTextColor,
            onClick = onQualityBadgeClick,
            focusRequester = qualityBadgeFocusRequester,
            downFocusRequester = qualityBadgeDownFocusRequester,
            isTv = isTv
        )

        technicalBadges.forEach { badge ->
            Surface(
                color = badge.containerColor,
                border = BorderStroke(1.dp, badge.borderColor),
                shape = RoundedCornerShape(6.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                ) {
                    if (badge.showStar) {
                        Icon(
                            imageVector = Icons.Default.Star,
                            contentDescription = "IMDb",
                            tint = Color(0xFFF5C518),
                            modifier = Modifier.size(12.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                    }
                    Text(
                        text = badge.label,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 10.sp,
                        color = badge.textColor,
                        letterSpacing = 0.3.sp,
                        maxLines = 1
                    )
                }
            }
        }

        if (statusText.isNotBlank()) {
            val displayStatus = statusText.trim().uppercase().let { s ->
                if (s == "DEVAM EDİYOR" || s == "RETURNING SERIES") "SÜRÜYOR" else s
            }
            Surface(
                color = Color(0xFF10B981).copy(alpha = 0.15f),
                shape = RoundedCornerShape(6.dp),
                border = BorderStroke(1.dp, Color(0xFF10B981).copy(alpha = 0.55f))
            ) {
                Text(
                    text = displayStatus,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 10.sp,
                    color = Color(0xFF34D399),
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                )
            }
        }

        if (resolvedTmdbVoteAverage != null) {
            TmdbScoreRing(
                voteAverage = resolvedTmdbVoteAverage,
                voteCount = tmdbVoteCount,
                onClick = onTmdbBadgeClick
            )
        }

        if (resolvedImdbRating != null) {
            ImdbRatingBadge(
                rating = resolvedImdbRating,
                onClick = onImdbBadgeClick
            )
        }
    }
}

@Composable
private fun LiveQualityScanBadge(
    scanStateFlow: StateFlow<DetailSourceScanState>,
    accentColor: Color,
    accentTextColor: Color,
    onClick: () -> Unit,
    focusRequester: FocusRequester? = null,
    downFocusRequester: FocusRequester? = null,
    isTv: Boolean = false
) {
    val scanState by scanStateFlow.collectAsState()
    val isScanning = scanState.isScanning
    val hasSources = scanState.sources.isNotEmpty()
    val isNoSource = !isScanning && !hasSources &&
        scanState.bestVerifiedQualityLabel.equals(
            com.example.falcontv.ui.viewmodel.PlaybackSourceScanCoordinator.NO_SOURCE_LABEL,
            ignoreCase = true
        )

    // Keep pulse animation strictly in the draw/graphicsLayer phase so it never triggers 60fps recomposition.
    val pulseAlphaState: State<Float>? = if (isScanning) {
        val infiniteTransition = rememberInfiniteTransition(label = "detail_quality_pulse")
        infiniteTransition.animateFloat(
            initialValue = 0.55f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 850, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "detail_quality_pulse_alpha"
        )
    } else {
        null
    }

    val badgeLabel = when {
        isScanning && !hasSources -> "Taranıyor..."
        isScanning && hasSources -> "${scanState.bestVerifiedQualityLabel.ifBlank { "HD" }}..."
        hasSources -> scanState.bestVerifiedQualityLabel.ifBlank { "HD" }
        isNoSource -> com.example.falcontv.ui.viewmodel.PlaybackSourceScanCoordinator.NO_SOURCE_LABEL
        else -> "Taranıyor..."
    }

    val baseBorderColor = when {
        isNoSource -> Color(0xFF9CA3AF)
        badgeLabel.startsWith("4K", ignoreCase = true) -> Color(0xFFF59E0B)
        else -> accentColor
    }
    val containerColor = when {
        isNoSource -> Color.White.copy(alpha = 0.08f)
        badgeLabel.startsWith("4K", ignoreCase = true) -> Color(0xFFF59E0B).copy(alpha = 0.18f)
        else -> accentColor.copy(alpha = 0.22f)
    }
    val textColor = when {
        isNoSource -> Color(0xFFD1D5DB)
        badgeLabel.startsWith("4K", ignoreCase = true) -> Color(0xFFFDE68A)
        else -> accentTextColor
    }

    Surface(
        color = containerColor,
        border = BorderStroke(
            width = if (isScanning) 1.25.dp else 1.dp,
            color = baseBorderColor.copy(alpha = if (isScanning) 0.9f else 0.72f)
        ),
        shape = LiveQualityBadgeShape,
        modifier = Modifier
            .then(
                if (focusRequester != null) Modifier.focusRequester(focusRequester)
                else Modifier
            )
            .focusProperties {
                up = FocusRequester.Cancel
                if (isTv) {
                    left = FocusRequester.Cancel
                    right = FocusRequester.Cancel
                }
                if (downFocusRequester != null) {
                    down = downFocusRequester
                }
            }
            .tvFocusHighlight(
                shape = LiveQualityBadgeShape,
                scaleOnFocus = 1.04f,
                isTv = isTv
            )
            .graphicsLayer {
                alpha = pulseAlphaState?.value ?: 1f
            }
            .clickable(role = Role.Button, onClick = onClick)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.padding(
                start = 7.dp,
                end = if (!isScanning) 4.dp else 7.dp,
                top = 3.dp,
                bottom = 3.dp
            )
        ) {
            if (isScanning) {
                CircularProgressIndicator(
                    modifier = Modifier.size(10.dp),
                    strokeWidth = 1.5.dp,
                    color = baseBorderColor
                )
            }
            Text(
                text = badgeLabel,
                fontWeight = FontWeight.SemiBold,
                fontSize = 10.sp,
                color = textColor,
                letterSpacing = 0.3.sp,
                maxLines = 1
            )
            if (!isScanning) {
                Icon(
                    imageVector = Icons.Default.ArrowDropDown,
                    contentDescription = "Kaynakları Seç",
                    tint = textColor,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}

@Composable
private fun DetailSourcePickerSheet(
    fallbackTitle: String,
    fallbackEpisodeLabel: String,
    isSeries: Boolean,
    scanStateFlow: StateFlow<DetailSourceScanState>,
    accentColor: Color,
    isTv: Boolean,
    onSelectSource: (VerifiedDetailSource) -> Unit,
    onDismiss: () -> Unit
) {
    val scanState by scanStateFlow.collectAsState()
    val resolvedEpisodeLabel = scanState.targetEpisodeLabel.ifBlank { fallbackEpisodeLabel }
    val title = if (isSeries && resolvedEpisodeLabel.isNotBlank()) {
        "$resolvedEpisodeLabel — Kaynaklar"
    } else {
        "$fallbackTitle — Kaynaklar"
    }
    val firstItemFocusRequester = remember { FocusRequester() }
    val closeFocusRequester = remember { FocusRequester() }

    LaunchedEffect(isTv, scanState.sources.isNotEmpty()) {
        if (isTv) {
            delay(80L)
            if (scanState.sources.isNotEmpty()) {
                firstItemFocusRequester.safeRequestFocus()
            } else {
                closeFocusRequester.safeRequestFocus()
            }
        }
    }

    AdaptiveSheetContainer(onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
                .navigationBarsPadding()
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (scanState.isScanning) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(13.dp),
                                strokeWidth = 1.8.dp,
                                color = accentColor
                            )
                            Text(
                                text = "Siteler taranıyor (${scanState.scannedCount}/${scanState.totalSites})...",
                                style = MaterialTheme.typography.bodySmall,
                                color = accentColor,
                                fontWeight = FontWeight.Medium
                            )
                        } else if (scanState.sources.isNotEmpty()) {
                            Text(
                                text = "${scanState.sources.size} kaynak bulundu • En yüksek: ${scanState.bestVerifiedQualityLabel}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            Text(
                                text = "Aktif sitelerde oynatılabilir kaynak bulunamadı.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .focusRequester(closeFocusRequester)
                        .tvFocusHighlight(shape = CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Kapat",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
            Spacer(modifier = Modifier.height(12.dp))

            if (scanState.sources.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 120.dp)
                        .padding(vertical = 20.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (scanState.isScanning) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(28.dp),
                                strokeWidth = 2.6.dp,
                                color = accentColor
                            )
                            Text(
                                text = "Aktif sitelerden kaynaklar aranıyor...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        Text(
                            text = "Şu an için bu içerikte kaynak bulunamadı.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = if (isTv) 420.dp else 380.dp),
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    itemsIndexed(
                        items = scanState.sources,
                        key = { _, src -> src.id }
                    ) { index, source ->
                        DetailSourcePickerRow(
                            source = source,
                            accentColor = accentColor,
                            modifier = if (index == 0) {
                                Modifier.focusRequester(firstItemFocusRequester)
                            } else {
                                Modifier
                            },
                            onClick = { onSelectSource(source) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DetailSourcePickerRow(
    source: VerifiedDetailSource,
    accentColor: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val qualityText = source.verifiedQualityLabel.ifBlank { "HD" }
    val qualityColor = when {
        source.verifiedHeight >= 2160 -> Color(0xFFF59E0B)
        source.verifiedHeight >= 1080 -> Color(0xFF10B981)
        source.verifiedHeight >= 720 -> Color(0xFF38BDF8)
        else -> Color(0xFF9CA3AF)
    }
    val langLower = source.languageLabel.lowercase(Locale.ROOT)
    val langColor = when {
        langLower.contains("dual") || langLower.contains("çift") -> Color(0xFFA855F7)
        langLower.contains("dublaj") -> Color(0xFF22C55E)
        else -> accentColor
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
        modifier = modifier
            .fillMaxWidth()
            .tvFocusHighlight(
                shape = RoundedCornerShape(14.dp),
                strokeWidth = 2.dp,
                scaleFactor = 1.01f
            )
            .clickable(role = Role.Button, onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text(
                    text = source.providerName.ifBlank { "Kaynak" },
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (source.languageLabel.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = langColor.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, langColor.copy(alpha = 0.45f))
                        ) {
                            Text(
                                text = source.languageLabel,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = langColor,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }
                    if (source.serverName.isNotBlank()) {
                        Text(
                            text = source.serverName,
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(8.dp),
                color = qualityColor.copy(alpha = 0.18f),
                border = BorderStroke(1.dp, qualityColor.copy(alpha = 0.6f))
            ) {
                Text(
                    text = qualityText,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = qualityColor,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }

            Icon(
                imageVector = Icons.Default.PlayArrow,
                contentDescription = "Oynat",
                tint = accentColor,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

private val TV_EPISODE_CARD_HEIGHT = 222.dp

@Composable
private fun TvHorizontalEpisodeCard(
    episode: Episode,
    thumbnailUrl: String,
    watchProgress: WatchProgress?,
    isFirst: Boolean,
    isLast: Boolean,
    ambientCardColor: Color,
    ambientBorderColor: Color,
    focusRequester: FocusRequester? = null,
    onMoveUp: (() -> Boolean)? = null,
    onMoveDown: (() -> Boolean)? = null,
    onClick: () -> Unit
) {
    val isCompleted = watchProgress?.isCompleted == true
    val isInProgress = watchProgress != null && !isCompleted && watchProgress.progressFraction > 0.01f
    val cardShape = RoundedCornerShape(14.dp)
    var isFocused by remember { mutableStateOf(false) }

    Surface(
        modifier = Modifier
            .width(252.dp)
            .height(TV_EPISODE_CARD_HEIGHT)
            .tvFocusHighlight(shape = cardShape, scaleFactor = 1.02f, isTv = true)
            .then(
                if (focusRequester != null) Modifier.focusRequester(focusRequester)
                else Modifier
            )
            .onPreviewKeyEvent { keyEvent ->
                if (keyEvent.type == KeyEventType.KeyDown) {
                    when {
                        (isFirst && keyEvent.key == Key.DirectionLeft) ||
                            (isLast && keyEvent.key == Key.DirectionRight) -> true
                        keyEvent.key == Key.DirectionUp && onMoveUp != null -> onMoveUp()
                        keyEvent.key == Key.DirectionDown && onMoveDown != null -> onMoveDown()
                        else -> false
                    }
                } else {
                    false
                }
            }
            .focusProperties {
                if (isFirst) left = FocusRequester.Cancel
                if (isLast) right = FocusRequester.Cancel
            }
            .onFocusChanged { state ->
                val focusedNow = state.isFocused
                if (focusedNow != isFocused) {
                    isFocused = focusedNow
                    Log.d(
                        "FocusTrace",
                        "focus TvHorizontalEpisodeCard code=${episode.episodeCode} hasFocus=${state.hasFocus} isFocused=${state.isFocused}"
                    )
                }
            }
            .clip(cardShape)
            .clickable(onClick = onClick),
        color = if (isFocused) Color.White.copy(alpha = 0.14f) else ambientCardColor,
        border = if (isFocused) {
            null
        } else {
            BorderStroke(
                width = 1.dp,
                color = when {
                    isInProgress -> MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
                    isCompleted -> Color(0xFF10B981).copy(alpha = 0.35f)
                    else -> ambientBorderColor
                }
            )
        },
        shape = cardShape
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // 16:9 sabit oranlı bölüm önizleme görseli
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .background(Color.Black.copy(alpha = 0.45f))
            ) {
                if (thumbnailUrl.isNotBlank()) {
                    AsyncImage(
                        model = thumbnailUrl,
                        contentDescription = episode.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Black.copy(alpha = 0.14f),
                                    Color.Transparent,
                                    Color.Black.copy(alpha = 0.62f)
                                )
                            )
                        )
                )

                Surface(
                    color = if (isFocused) MaterialTheme.colorScheme.primary.copy(alpha = 0.92f) else Color.Black.copy(alpha = 0.58f),
                    shape = CircleShape,
                    modifier = Modifier.align(Alignment.Center)
                ) {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = "Oynat",
                        tint = Color.White,
                        modifier = Modifier
                            .padding(6.dp)
                            .size(18.dp)
                    )
                }

                if (episode.episodeCode.isNotBlank()) {
                    Surface(
                        color = Color.Black.copy(alpha = 0.76f),
                        shape = RoundedCornerShape(5.dp),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(6.dp)
                    ) {
                        Text(
                            text = episode.episodeCode,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }

                if (isCompleted) {
                    Surface(
                        color = Color(0xFF10B981).copy(alpha = 0.92f),
                        shape = CircleShape,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp)
                            .size(22.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = "İzlendi",
                                tint = Color.White,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }

                if (isInProgress && watchProgress != null) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .fillMaxWidth()
                            .height(3.dp)
                            .background(Color.White.copy(alpha = 0.24f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(watchProgress.progressFraction.coerceIn(0.04f, 1f))
                                .background(MaterialTheme.colorScheme.primary)
                        )
                    }
                }
            }

            // Sabit alt bilgi alanı: bölüm adı + süre/puan veya izlenme durumu
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = episode.title,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    lineHeight = 16.sp,
                    color = if (isCompleted && !isFocused) Color.White.copy(alpha = 0.80f) else Color.White,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(22.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f, fill = false),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (episode.duration.isNotBlank()) {
                            Text(
                                text = episode.duration,
                                fontSize = 11.sp,
                                color = Color.White.copy(alpha = 0.68f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        } else if (episode.airDate.isNotBlank()) {
                            Text(
                                text = episode.airDate,
                                fontSize = 11.sp,
                                color = Color.White.copy(alpha = 0.58f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        if (episode.voteAverage > 0.0) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Star,
                                    contentDescription = null,
                                    tint = Color(0xFFF5C518),
                                    modifier = Modifier.size(11.dp)
                                )
                                Spacer(modifier = Modifier.width(2.dp))
                                Text(
                                    text = String.format(Locale.US, "%.1f", episode.voteAverage),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color(0xFFFDE68A),
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    if (isCompleted) {
                        Surface(
                            color = Color(0xFF10B981).copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, Color(0xFF10B981).copy(alpha = 0.55f)),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = "İzlendi",
                                    tint = Color(0xFF34D399),
                                    modifier = Modifier.size(11.dp)
                                )
                                Spacer(modifier = Modifier.width(2.dp))
                                Text(
                                    text = "İzlendi",
                                    color = Color(0xFF34D399),
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 10.sp,
                                    maxLines = 1
                                )
                            }
                        }
                    } else if (isInProgress && watchProgress != null) {
                        Surface(
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.22f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.62f)),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = WatchProgressHelper.formatRemainingLabel(watchProgress),
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 10.sp,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun resolveTmdbVoteAverage(detail: ContentDetail): Double? {
    val direct = detail.tmdbVoteAverage
    if (direct != null && direct > 0.0) {
        return direct.coerceIn(0.0, 10.0)
    }
    val rawFallback = detail.tmdbRating.trim()
    if (rawFallback.isBlank() || rawFallback.equals("N/A", ignoreCase = true)) {
        return null
    }
    val numeric = rawFallback
        .replace(",", ".")
        .replace(Regex("[^0-9.]"), "")
        .toDoubleOrNull()
        ?: return null
    if (numeric <= 0.0) return null
    val normalized = if (rawFallback.contains('%') || numeric > 10.0) {
        numeric / 10.0
    } else {
        numeric
    }
    return normalized.coerceIn(0.0, 10.0).takeIf { it > 0.0 }
}

private fun resolveValidImdbRating(detail: ContentDetail): String? {
    val cleaned = detail.imdbRating?.trim().orEmpty()
    if (cleaned.isBlank() || cleaned.equals("N/A", ignoreCase = true)) {
        return null
    }
    val numeric = cleaned
        .replace(",", ".")
        .replace(Regex("[^0-9.]"), "")
        .toDoubleOrNull()
    if (numeric != null && numeric <= 0.0) {
        return null
    }
    return cleaned
}

private fun formatTmdbVoteCount(count: Int): String = when {
    count >= 1_000_000 -> String.format(Locale.US, "%.1fM", count / 1_000_000.0)
    count >= 1_000 -> String.format(Locale.US, "%.1fK", count / 1_000.0)
    else -> count.toString()
}

@Composable
fun TmdbScoreRing(
    voteAverage: Double,
    voteCount: Int?,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    val percent = (voteAverage.coerceIn(0.0, 10.0) * 10.0).roundToInt().coerceIn(0, 100)
    val arcColor = when {
        percent >= 70 -> Color(0xFF21D07A)
        percent >= 50 -> Color(0xFFD2D531)
        else -> Color(0xFFDB2360)
    }
    val trackColor = arcColor.copy(alpha = 0.25f)
    val clickModifier = if (onClick != null) {
        Modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(
                role = Role.Button,
                onClickLabel = "TMDB sayfasını aç",
                onClick = onClick
            )
            .padding(horizontal = 6.dp, vertical = 4.dp)
    } else {
        Modifier
    }

    Row(
        modifier = modifier.then(clickModifier),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(38.dp)
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val strokeWidthPx = 3.dp.toPx()
                val inset = strokeWidthPx / 2f + 1.5.dp.toPx()
                val arcSize = Size(
                    width = size.width - inset * 2f,
                    height = size.height - inset * 2f
                )
                drawCircle(color = Color(0xFF081C22))
                drawArc(
                    color = trackColor,
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = strokeWidthPx, cap = StrokeCap.Round)
                )
                drawArc(
                    color = arcColor,
                    startAngle = -90f,
                    sweepAngle = (percent / 100f) * 360f,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = strokeWidthPx, cap = StrokeCap.Round)
                )
            }
            Text(
                text = "%$percent",
                color = Color.White,
                fontSize = if (percent >= 100) 9.sp else 10.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false
            )
        }

        Column(verticalArrangement = Arrangement.Center) {
            Text(
                text = "TMDB",
                color = Color.White.copy(alpha = 0.9f),
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.4.sp,
                maxLines = 1
            )
            if (voteCount != null && voteCount > 0) {
                Text(
                    text = "${formatTmdbVoteCount(voteCount)} oy",
                    color = Color.White.copy(alpha = 0.65f),
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
fun ImdbRatingBadge(
    rating: String,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    val cleanRating = rating.trim()
    if (cleanRating.isBlank() || cleanRating.equals("N/A", ignoreCase = true)) return

    val badgeContent: @Composable () -> Unit = {
        Surface(
            color = Color.White.copy(alpha = 0.08f),
            border = BorderStroke(1.dp, Color(0xFFF5C518).copy(alpha = 0.55f)),
            shape = RoundedCornerShape(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier.padding(
                    horizontal = if (onClick != null) 8.dp else 6.dp,
                    vertical = if (onClick != null) 5.dp else 3.dp
                )
            ) {
                Surface(
                    color = Color(0xFFF5C518),
                    shape = RoundedCornerShape(4.dp)
                ) {
                    Text(
                        text = "IMDb",
                        color = Color.Black,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 0.2.sp,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.5.dp)
                    )
                }
                Text(
                    text = cleanRating,
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }
        }
    }

    if (onClick != null) {
        Box(
            modifier = modifier
                .clip(RoundedCornerShape(10.dp))
                .clickable(
                    role = Role.Button,
                    onClickLabel = "IMDb sayfasını aç",
                    onClick = onClick
                )
                .padding(horizontal = 3.dp, vertical = 5.dp),
            contentAlignment = Alignment.Center
        ) {
            badgeContent()
        }
    } else {
        Box(
            modifier = modifier,
            contentAlignment = Alignment.Center
        ) {
            badgeContent()
        }
    }
}

private val DetailCinematicDarkBase = Color(0xFF0B0B0F)

private val YOUTUBE_DIRECT_PACKAGES = listOf(
    "com.liskovsoft.smarttubetv.beta",
    "com.liskovsoft.smarttubetv",
    "com.google.android.youtube.tv",
    "com.amazon.firetv.youtube",
    "com.google.android.youtube"
)

internal fun openYouTubeVideoDirectly(context: Context, youtubeId: String): Boolean {
    val cleanId = extractYouTubeId(youtubeId) ?: youtubeId.trim()
    if (cleanId.isBlank()) return false
    val watchUri = Uri.parse("https://www.youtube.com/watch?v=$cleanId")
    val vndUri = Uri.parse("vnd.youtube:$cleanId")

    for (pkg in YOUTUBE_DIRECT_PACKAGES) {
        val watchIntent = Intent(Intent.ACTION_VIEW, watchUri).apply {
            setPackage(pkg)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (runCatching { context.startActivity(watchIntent) }.isSuccess) {
            return true
        }
        val vndIntent = Intent(Intent.ACTION_VIEW, vndUri).apply {
            setPackage(pkg)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (runCatching { context.startActivity(vndIntent) }.isSuccess) {
            return true
        }
    }

    val fallbackOpened = runCatching {
        context.startActivity(
            Intent(Intent.ACTION_VIEW, watchUri).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        )
    }.isSuccess
    if (!fallbackOpened) {
        Toast.makeText(context, "YouTube uygulaması bulunamadı", Toast.LENGTH_SHORT).show()
    }
    return fallbackOpened
}

internal fun openYouTubeSearchDirectly(context: Context, query: String): Boolean {
    val trimmed = query.trim()
    if (trimmed.isBlank()) return false
    val searchUri = Uri.parse("https://www.youtube.com/results?search_query=${Uri.encode(trimmed)}")

    for (pkg in YOUTUBE_DIRECT_PACKAGES) {
        val searchIntent = Intent(Intent.ACTION_VIEW, searchUri).apply {
            setPackage(pkg)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (runCatching { context.startActivity(searchIntent) }.isSuccess) {
            return true
        }
    }

    val fallbackOpened = runCatching {
        context.startActivity(
            Intent(Intent.ACTION_VIEW, searchUri).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        )
    }.isSuccess
    if (!fallbackOpened) {
        Toast.makeText(context, "YouTube uygulaması bulunamadı", Toast.LENGTH_SHORT).show()
    }
    return fallbackOpened
}

@Composable
private fun rememberPaletteDominantDarkColor(
    primaryImageUrl: String,
    fallbackImageUrl: String,
    defaultColor: Color = DetailCinematicDarkBase
): Color {
    val context = LocalContext.current
    var targetColor by remember(primaryImageUrl, fallbackImageUrl) { mutableStateOf(defaultColor) }

    LaunchedEffect(primaryImageUrl, fallbackImageUrl) {
        val urls = listOf(primaryImageUrl, fallbackImageUrl).filter { it.isNotBlank() }.distinct()
        if (urls.isEmpty()) {
            targetColor = defaultColor
            return@LaunchedEffect
        }
        val extracted = withContext(Dispatchers.IO) {
            val loader = Coil.imageLoader(context)
            var resolved: Color? = null
            for (url in urls) {
                val request = ImageRequest.Builder(context)
                    .data(url)
                    .allowHardware(false)
                    .size(220)
                    .build()
                val result = runCatching { loader.execute(request) }.getOrNull()
                val bitmap = ((result as? SuccessResult)?.drawable as? BitmapDrawable)?.bitmap
                if (bitmap != null && !bitmap.isRecycled) {
                    val palette = runCatching {
                        Palette.from(bitmap).maximumColorCount(16).generate()
                    }.getOrNull()
                    val swatchRgb = palette?.darkMutedSwatch?.rgb
                        ?: palette?.darkVibrantSwatch?.rgb
                        ?: palette?.dominantSwatch?.rgb
                        ?: palette?.mutedSwatch?.rgb
                    if (swatchRgb != null) {
                        val extractedColor = Color(swatchRgb)
                        val mixedColor = lerp(extractedColor, DetailCinematicDarkBase, 0.82f)
                        val hsl = FloatArray(3)
                        ColorUtils.colorToHSL(mixedColor.toArgb(), hsl)
                        hsl[1] = hsl[1].coerceAtMost(0.40f)
                        hsl[2] = hsl[2].coerceAtMost(0.12f)
                        resolved = Color(ColorUtils.HSLToColor(hsl))
                        break
                    }
                }
            }
            resolved
        }
        if (extracted != null) {
            targetColor = extracted
        }
    }

    val animatedColor by animateColorAsState(
        targetValue = targetColor,
        animationSpec = tween(durationMillis = 420),
        label = "detail_dominant_dark_color"
    )
    return animatedColor
}

private fun formatCollectionSectionTitle(rawName: String): String {
    val cleaned = rawName.trim()
    if (cleaned.isBlank()) return "Seri Filmleri"
    if (cleaned.endsWith("Serisi", ignoreCase = true)) {
        return cleaned
    }
    val stripped = cleaned
        .replace(Regex("""\s+(?:Koleksiyonu|Collection|Film\s+Serisi)$""", RegexOption.IGNORE_CASE), "")
        .trim()
        .ifBlank { cleaned }
    return "$stripped Serisi"
}

private fun extractTmdbMovieIdFromItem(detailUrl: String, id: String): Int {
    val fromUrl = Regex("""tmdb://movie/(\d+)""", RegexOption.IGNORE_CASE)
        .find(detailUrl)
        ?.groupValues
        ?.getOrNull(1)
        ?.toIntOrNull()
    if (fromUrl != null && fromUrl > 0) return fromUrl
    val fromId = Regex("""tmdb_movie_(\d+)""", RegexOption.IGNORE_CASE)
        .find(id)
        ?.groupValues
        ?.getOrNull(1)
        ?.toIntOrNull()
    return fromId ?: 0
}

private fun isCollectionItemCurrent(
    item: ContentItem,
    currentMovieTmdbId: Int,
    currentMovieTitle: String
): Boolean {
    if (currentMovieTmdbId > 0) {
        val itemTmdbId = extractTmdbMovieIdFromItem(item.detailUrl, item.id)
        if (itemTmdbId > 0) {
            return itemTmdbId == currentMovieTmdbId
        }
    }
    val normalizedCurrent = currentMovieTitle
        .replace(Regex("""\s*\(\s*(?:19|20)\d{2}\s*\)\s*$"""), "")
        .trim()
    val normalizedItem = item.title
        .replace(Regex("""\s*\(\s*(?:19|20)\d{2}\s*\)\s*$"""), "")
        .trim()
    return normalizedCurrent.isNotBlank() && normalizedCurrent.equals(normalizedItem, ignoreCase = true)
}

@Composable
private fun FranchiseCollectionSection(
    collection: ContentCollection,
    currentMovieTitle: String,
    isTv: Boolean,
    accentColor: Color,
    cardColor: Color,
    borderColor: Color,
    sectionFocusRequester: FocusRequester? = null,
    onMoveUp: (() -> Boolean)? = null,
    onMoveDown: (() -> Boolean)? = null,
    onSelectMovie: (ContentItem) -> Unit
) {
    val sectionTitle = remember(collection.name) {
        formatCollectionSectionTitle(collection.name)
    }
    val currentIndex = remember(collection.items, collection.currentMovieTmdbId, currentMovieTitle) {
        collection.items.indexOfFirst { item ->
            isCollectionItemCurrent(
                item = item,
                currentMovieTmdbId = collection.currentMovieTmdbId,
                currentMovieTitle = currentMovieTitle
            )
        }
    }
    val rowState = rememberLazyListState()
    var lastFocusedIndex by remember(collection.id) {
        mutableIntStateOf(currentIndex.takeIf { it >= 0 } ?: 0)
    }
    val focusTargetIndex by remember(collection.id, collection.items.size) {
        derivedStateOf {
            val maxIdx = collection.items.lastIndex.coerceAtLeast(0)
            val clamped = lastFocusedIndex.coerceIn(0, maxIdx)
            val visibleItems = rowState.layoutInfo.visibleItemsInfo
            when {
                visibleItems.isEmpty() -> clamped
                visibleItems.any { it.index == clamped } -> clamped
                else -> visibleItems.first().index.coerceIn(0, maxIdx)
            }
        }
    }

    LaunchedEffect(collection.id, currentIndex) {
        lastFocusedIndex = currentIndex.takeIf { it >= 0 } ?: 0
        if (currentIndex > 1) {
            runCatching { rowState.scrollToItem((currentIndex - 1).coerceAtLeast(0)) }
        } else {
            runCatching { rowState.scrollToItem(0) }
        }
    }

    val cardWidth = if (isTv) 152.dp else 140.dp

    Column(modifier = Modifier.padding(top = 10.dp, bottom = 6.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = sectionTitle,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = accentColor.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, accentColor.copy(alpha = 0.45f))
            ) {
                Text(
                    text = "${collection.items.size} Film",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }

        LazyRow(
            state = rowState,
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            itemsIndexed(
                collection.items,
                key = { _, item -> item.id.ifBlank { item.detailUrl.ifBlank { item.title } } }
            ) { index, movie ->
                val isCurrentMovie = index == currentIndex
                val isFirst = index == 0
                val isLast = index == collection.items.lastIndex

                Card(
                    modifier = Modifier
                        .width(cardWidth)
                        .then(
                            if (sectionFocusRequester != null && index == focusTargetIndex) {
                                Modifier.focusRequester(sectionFocusRequester)
                            } else {
                                Modifier
                            }
                        )
                        .then(
                            if (isTv && (onMoveUp != null || onMoveDown != null)) {
                                Modifier.onPreviewKeyEvent { keyEvent ->
                                    if (keyEvent.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                                    when (keyEvent.key) {
                                        Key.DirectionUp -> onMoveUp?.invoke() ?: false
                                        Key.DirectionDown -> onMoveDown?.invoke() ?: false
                                        else -> false
                                    }
                                }
                            } else {
                                Modifier
                            }
                        )
                        .then(
                            if (isTv) {
                                Modifier.onFocusChanged { state ->
                                    if (state.isFocused && lastFocusedIndex != index) {
                                        lastFocusedIndex = index
                                    }
                                }
                            } else {
                                Modifier
                            }
                        )
                        .focusProperties {
                            if (isFirst) left = FocusRequester.Cancel
                            if (isLast) right = FocusRequester.Cancel
                        }
                        .tvFocusHighlight(
                            shape = RoundedCornerShape(14.dp),
                            borderColor = accentColor,
                            borderWidth = 2.5.dp,
                            scaleOnFocus = 1.05f,
                            glowColor = accentColor
                        )
                        .clickable {
                            if (!isCurrentMovie) {
                                onSelectMovie(movie)
                            }
                        },
                    colors = CardDefaults.cardColors(
                        containerColor = if (isCurrentMovie) accentColor.copy(alpha = 0.16f) else cardColor
                    ),
                    border = if (isCurrentMovie) {
                        BorderStroke(1.75.dp, accentColor.copy(alpha = 0.85f))
                    } else {
                        BorderStroke(1.dp, borderColor)
                    },
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Column {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(2f / 3f)
                                .background(cardColor)
                        ) {
                            if (movie.posterUrl.isNotBlank()) {
                                AsyncImage(
                                    model = movie.posterUrl,
                                    contentDescription = movie.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Movie,
                                        contentDescription = null,
                                        tint = Color.White.copy(alpha = 0.35f),
                                        modifier = Modifier.size(34.dp)
                                    )
                                }
                            }

                            if (movie.rating.isNotBlank()) {
                                PosterRatingBadge(
                                    rating = movie.rating,
                                    modifier = Modifier
                                        .align(Alignment.TopStart)
                                        .padding(6.dp)
                                )
                            }

                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = if (isCurrentMovie) {
                                    accentColor.copy(alpha = 0.92f)
                                } else {
                                    Color.Black.copy(alpha = 0.68f)
                                },
                                border = BorderStroke(
                                    1.dp,
                                    Color.White.copy(alpha = if (isCurrentMovie) 0.4f else 0.18f)
                                ),
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(6.dp)
                            ) {
                                Text(
                                    text = "#${index + 1}",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }

                            if (isCurrentMovie) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .fillMaxWidth()
                                        .background(
                                            Brush.verticalGradient(
                                                0.0f to Color.Transparent,
                                                1.0f to Color.Black.copy(alpha = 0.85f)
                                            )
                                        )
                                        .padding(horizontal = 6.dp, vertical = 6.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = accentColor,
                                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f))
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Visibility,
                                                contentDescription = null,
                                                tint = Color.White,
                                                modifier = Modifier.size(11.dp)
                                            )
                                            Text(
                                                text = "Şu an bakılan",
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color.White,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(
                                text = movie.title,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = if (isCurrentMovie) MaterialTheme.colorScheme.onPrimaryContainer else Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = movie.year.ifBlank { "Yakında" },
                                fontSize = 11.sp,
                                color = if (isCurrentMovie) accentColor else Color.Gray,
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


