package com.example.falcontv.ui.screens

import android.view.ViewGroup
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.BringIntoViewSpec
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListItemInfo
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.BookmarkAdded
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import androidx.compose.ui.viewinterop.AndroidView
import coil.compose.AsyncImage
import com.example.falcontv.data.model.ContentItem
import com.example.falcontv.data.model.DiscoveryCatalogs
import com.example.falcontv.data.model.HeroBannerItem
import com.example.falcontv.data.model.HomeCategoryRowState
import com.example.falcontv.data.model.HomeCategoryType
import com.example.falcontv.data.model.LiveTvChannel
import com.example.falcontv.data.model.SiteProvider
import com.example.falcontv.data.model.StreamingPlatform
import com.example.falcontv.data.model.UserProfile
import com.example.falcontv.data.model.WatchProgress
import com.example.falcontv.data.model.WatchProgressHelper
import com.example.falcontv.data.parser.ChannelEpgInfo
import com.example.falcontv.data.tmdb.TmdbClient
import com.example.falcontv.ui.theme.LocalFalconStrings
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.absoluteValue
import androidx.compose.foundation.lazy.grid.itemsIndexed as gridItemsIndexed

/**
 * Üst çubuk:
 * - Solda/Ortada: Arama kutusu
 * - Sağda: Kaydettiklerim kısayolu
 */
@Composable
fun FalconTopHeaderBar(
    searchQuery: String,
    searchPlaceholder: String,
    isMyListActive: Boolean,
    savedCount: Int,
    activeProfile: UserProfile? = null,
    onOpenProfileDialog: () -> Unit = {},
    onSearchQueryChanged: (String) -> Unit,
    onToggleMyList: () -> Unit,
    topBarFocusRequester: FocusRequester = remember { FocusRequester() },
    onSearchFocusChanged: (Boolean) -> Unit = {},
    onSearchBarFocusChanged: (Boolean) -> Unit = {},
    onSearchSubmitted: (String) -> Unit = {},
    onMoveDownToContent: (() -> Boolean)? = null,
    onMoveLeftToSideRail: (() -> Boolean)? = null,
    onMoveUpToNotificationBanner: (() -> Boolean)? = null,
    applyStatusBarPadding: Boolean = true
) {
    val context = LocalContext.current
    val view = LocalView.current
    val isTv = remember(context) { isTelevisionDevice(context) }
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val scope = rememberCoroutineScope()
    val searchContainerFocusRequester = topBarFocusRequester
    val searchInputFocusRequester = remember { FocusRequester() }
    var isSearchFocused by remember { mutableStateOf(false) }
    var isSearchEditingOnTv by remember { mutableStateOf(false) }
    var isMyListFocused by remember { mutableStateOf(false) }

    LaunchedEffect(isSearchFocused, isSearchEditingOnTv) {
        onSearchBarFocusChanged(isSearchFocused || isSearchEditingOnTv)
    }

    fun exitTvSearchEditing(moveDown: Boolean = false) {
        isSearchEditingOnTv = false
        onSearchFocusChanged(false)
        runCatching { keyboardController?.hide() }
        hideSoftKeyboardForcefully(context, view)
        scope.launch {
            delay(50L)
            if (moveDown) {
                if (onMoveDownToContent?.invoke() != true) {
                    focusManager.moveFocus(FocusDirection.Down)
                }
            } else {
                searchContainerFocusRequester.safeRequestFocus()
            }
        }
    }

    LaunchedEffect(isSearchEditingOnTv) {
        if (isTv && isSearchEditingOnTv) {
            delay(70L)
            if (searchInputFocusRequester.safeRequestFocus()) {
                runCatching { keyboardController?.show() }
            }
        }
    }

    if (isTv) {
        ForceHideImeOnPauseEffect(
            onPauseOrStop = {
                if (isSearchEditingOnTv) {
                    isSearchEditingOnTv = false
                    onSearchFocusChanged(false)
                }
            }
        )
        BackHandler(enabled = isSearchEditingOnTv) {
            exitTvSearchEditing(moveDown = false)
        }
    }

    Surface(
        color = MaterialTheme.colorScheme.background,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (applyStatusBarPadding) Modifier.statusBarsPadding() else Modifier)
                .tvSafeOverscanPadding(isTv = isTv, horizontal = 12.dp, vertical = 6.dp)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Arama Kutusu (TV'de tıklayarak-yazma; odaklanınca klavyeyi otomatik açmaz ve Aşağı tuşunda orta içeriğe geçer)
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp)
                    .tvFocusHighlight(
                        shape = RoundedCornerShape(22.dp),
                        scaleFactor = 1.01f,
                        enabled = isTv && isSearchFocused && !isSearchEditingOnTv,
                        isTv = isTv,
                        includeChildFocus = true
                    ),
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(
                    width = if (isSearchEditingOnTv) 2.dp else 1.dp,
                    color = when {
                        isSearchEditingOnTv -> MaterialTheme.colorScheme.primary
                        searchQuery.isNotEmpty() -> MaterialTheme.colorScheme.primary
                        else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                    }
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        if (isTv && !isSearchEditingOnTv) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .focusRequester(searchContainerFocusRequester)
                                    .onFocusChanged { state ->
                                        isSearchFocused = state.hasFocus
                                        onSearchFocusChanged(false)
                                    }
                                    .onPreviewKeyEvent { keyEvent ->
                                        if (keyEvent.type == KeyEventType.KeyDown) {
                                            when (keyEvent.key) {
                                                Key.DirectionUp -> {
                                                    onMoveUpToNotificationBanner?.invoke() ?: false
                                                }
                                                Key.DirectionDown -> {
                                                    onMoveDownToContent?.invoke() ?: focusManager.moveFocus(FocusDirection.Down)
                                                }
                                                Key.DirectionLeft -> {
                                                    onMoveLeftToSideRail?.invoke() ?: false
                                                }
                                                else -> false
                                            }
                                        } else {
                                            false
                                        }
                                    }
                                    .clickable {
                                        isSearchEditingOnTv = true
                                        onSearchFocusChanged(true)
                                    },
                                contentAlignment = Alignment.CenterStart
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = searchQuery.ifEmpty { searchPlaceholder },
                                        color = if (searchQuery.isEmpty()) {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        },
                                        fontSize = 14.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (isSearchFocused && searchQuery.isEmpty()) {
                                        Text(
                                            text = "OK • Ara",
                                            color = MaterialTheme.colorScheme.primary,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        } else {
                            if (searchQuery.isEmpty()) {
                                Text(
                                    text = searchPlaceholder,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontSize = 14.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            BasicTextField(
                                value = searchQuery,
                                onValueChange = onSearchQueryChanged,
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                keyboardActions = KeyboardActions(
                                    onSearch = {
                                        onSearchSubmitted(searchQuery)
                                        if (isTv) exitTvSearchEditing(moveDown = true)
                                        else keyboardController?.hide()
                                    },
                                    onDone = {
                                        onSearchSubmitted(searchQuery)
                                        if (isTv) exitTvSearchEditing(moveDown = true)
                                        else keyboardController?.hide()
                                    }
                                ),
                                textStyle = TextStyle(
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontSize = 14.sp
                                ),
                                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .focusRequester(searchInputFocusRequester)
                                    .onFocusChanged { state ->
                                        isSearchFocused = state.isFocused
                                        onSearchFocusChanged(state.isFocused)
                                    }
                                    .onPreviewKeyEvent { keyEvent ->
                                        if (keyEvent.type == KeyEventType.KeyDown) {
                                            when (keyEvent.key) {
                                                Key.Enter, Key.NumPadEnter -> {
                                                    onSearchSubmitted(searchQuery)
                                                    if (isTv) exitTvSearchEditing(moveDown = true)
                                                    else keyboardController?.hide()
                                                    true
                                                }
                                                Key.Back, Key.Escape -> {
                                                    if (isTv) {
                                                        exitTvSearchEditing(moveDown = false)
                                                        true
                                                    } else {
                                                        false
                                                    }
                                                }
                                                Key.DirectionLeft -> {
                                                    if (searchQuery.isEmpty() && onMoveLeftToSideRail != null) {
                                                        if (isTv) {
                                                            isSearchEditingOnTv = false
                                                            hideSoftKeyboardForcefully(context, view)
                                                        }
                                                        onMoveLeftToSideRail.invoke()
                                                    } else {
                                                        false
                                                    }
                                                }
                                                Key.DirectionRight -> {
                                                    if (searchQuery.isEmpty()) {
                                                        if (isTv) {
                                                            isSearchEditingOnTv = false
                                                            hideSoftKeyboardForcefully(context, view)
                                                        }
                                                        focusManager.moveFocus(FocusDirection.Right)
                                                    } else {
                                                        false
                                                    }
                                                }
                                                Key.DirectionDown -> {
                                                    if (isTv) {
                                                        exitTvSearchEditing(moveDown = true)
                                                    } else {
                                                        if (onMoveDownToContent?.invoke() != true) {
                                                            focusManager.moveFocus(FocusDirection.Down)
                                                        }
                                                    }
                                                    true
                                                }
                                                else -> false
                                            }
                                        } else {
                                            false
                                        }
                                    }
                            )
                        }
                    }
                    if (searchQuery.isNotEmpty()) {
                        IconButton(
                            onClick = { onSearchQueryChanged("") },
                            modifier = Modifier
                                .size(28.dp)
                                .tvFocusHighlight(shape = CircleShape)
                                .onPreviewKeyEvent { keyEvent ->
                                    if (isTv && keyEvent.type == KeyEventType.KeyDown && keyEvent.key == Key.DirectionDown) {
                                        onMoveDownToContent?.invoke() ?: false
                                    } else {
                                        false
                                    }
                                }
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Temizle",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            // Kaydettiklerim Butonu
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .tvFocusHighlight(shape = RoundedCornerShape(13.dp), scaleFactor = 1.06f, isTv = isTv)
                    .clip(RoundedCornerShape(13.dp))
                    .background(
                        if (isMyListActive) {
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)
                        } else {
                            MaterialTheme.colorScheme.surface
                        }
                    )
                    .border(
                        width = if (isMyListActive) 1.5.dp else 1.dp,
                        color = if (isMyListActive) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                        },
                        shape = RoundedCornerShape(13.dp)
                    )
                    .onFocusChanged { isMyListFocused = it.isFocused }
                    .onPreviewKeyEvent { keyEvent ->
                        if (isTv && keyEvent.type == KeyEventType.KeyDown) {
                            when (keyEvent.key) {
                                Key.DirectionUp -> onMoveUpToNotificationBanner?.invoke() ?: false
                                Key.DirectionDown -> onMoveDownToContent?.invoke() ?: false
                                else -> false
                            }
                        } else {
                            false
                        }
                    }
                    .clickable { onToggleMyList() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isMyListActive) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                    contentDescription = "Kaydettiklerim",
                    tint = if (isMyListActive || isMyListFocused) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(22.dp)
                )
                if (savedCount > 0 && !isMyListActive) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(top = 6.dp, end = 6.dp)
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary)
                    )
                }
            }

            // Profil Avatarı ve Çocuk Profili Göstergesi
            if (activeProfile != null) {
                var isProfileFocused by remember { mutableStateOf(false) }
                Row(
                    modifier = Modifier
                        .height(44.dp)
                        .tvFocusHighlight(shape = RoundedCornerShape(13.dp), scaleFactor = 1.05f, isTv = isTv)
                        .clip(RoundedCornerShape(13.dp))
                        .background(
                            if (activeProfile.isKids) Color(0xFF10B981).copy(alpha = 0.16f)
                            else MaterialTheme.colorScheme.surface
                        )
                        .border(
                            width = if (activeProfile.isKids) 1.5.dp else 1.dp,
                            color = if (activeProfile.isKids) {
                                Color(0xFF10B981)
                            } else {
                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                            },
                            shape = RoundedCornerShape(13.dp)
                        )
                        .onFocusChanged { isProfileFocused = it.isFocused }
                        .onPreviewKeyEvent { keyEvent ->
                            if (isTv && keyEvent.type == KeyEventType.KeyDown) {
                                when (keyEvent.key) {
                                    Key.DirectionUp -> onMoveUpToNotificationBanner?.invoke() ?: false
                                    Key.DirectionDown -> onMoveDownToContent?.invoke() ?: false
                                    else -> false
                                }
                            } else {
                                false
                            }
                        }
                        .clickable { onOpenProfileDialog() }
                        .padding(horizontal = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    ProfileAvatarView(
                        profile = activeProfile,
                        size = 30.dp,
                        showBorder = true
                    )
                    if (activeProfile.isKids) {
                        KidsProfileIndicatorBadge(compact = true)
                    }
                }
            }
        }
    }
}

@Composable
fun FalconSearchHistoryStrip(
    history: List<String>,
    firstItemFocusRequester: FocusRequester,
    isTv: Boolean,
    onSelectQuery: (String) -> Unit,
    onRemoveQuery: (String) -> Unit,
    onClearAll: () -> Unit,
    onFocusStateChanged: (Boolean) -> Unit = {},
    onMoveUpToSearchBar: () -> Boolean,
    onMoveDownToContent: () -> Boolean,
    onMoveLeftToSideRail: (() -> Boolean)? = null
) {
    if (history.isEmpty()) return

    val listState = rememberLazyListState()
    var focusedItemCount by remember { mutableStateOf(0) }

    LaunchedEffect(focusedItemCount) {
        onFocusStateChanged(focusedItemCount > 0)
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = if (isTv) 16.dp else 14.dp, vertical = 4.dp),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.History,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Son Aramalar",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                var clearFocused by remember { mutableStateOf(false) }
                Text(
                    text = "Geçmişi Temizle",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier
                        .tvFocusHighlight(shape = RoundedCornerShape(8.dp), scaleOnFocus = 1.05f)
                        .onFocusChanged { state ->
                            if (state.isFocused != clearFocused) {
                                clearFocused = state.isFocused
                                focusedItemCount = (focusedItemCount + if (state.isFocused) 1 else -1).coerceAtLeast(0)
                            }
                        }
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onClearAll() }
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }

            LazyColumn(
                state = listState,
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.fillMaxWidth().heightIn(max = 240.dp)
            ) {
                itemsIndexed(
                    items = history,
                    key = { _, term -> "hist_${term.lowercase()}" }
                ) { index, term ->
                    val isFirst = index == 0
                    val isLast = index == history.size - 1
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        var queryFocused by remember { mutableStateOf(false) }
                        Surface(
                            shape = RoundedCornerShape(topStart = 8.dp, bottomStart = 8.dp, topEnd = 4.dp, bottomEnd = 4.dp),
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
                            modifier = Modifier
                                .weight(1f)
                                .then(if (isFirst) Modifier.focusRequester(firstItemFocusRequester) else Modifier)
                                .tvFocusHighlight(
                                    shape = RoundedCornerShape(topStart = 8.dp, bottomStart = 8.dp, topEnd = 4.dp, bottomEnd = 4.dp),
                                    scaleOnFocus = 1.02f
                                )
                                .onFocusChanged { state ->
                                    if (state.isFocused != queryFocused) {
                                        queryFocused = state.isFocused
                                        focusedItemCount = (focusedItemCount + if (state.isFocused) 1 else -1).coerceAtLeast(0)
                                    }
                                }
                                .onPreviewKeyEvent { ev ->
                                    if (ev.type == KeyEventType.KeyDown) {
                                        when (ev.key) {
                                            Key.DirectionUp -> if (isFirst) onMoveUpToSearchBar() else false
                                            Key.DirectionDown -> if (isLast) onMoveDownToContent() else false
                                            Key.DirectionLeft -> onMoveLeftToSideRail?.invoke() ?: false
                                            else -> false
                                        }
                                    } else {
                                        false
                                    }
                                }
                                .clip(RoundedCornerShape(topStart = 8.dp, bottomStart = 8.dp, topEnd = 4.dp, bottomEnd = 4.dp))
                                .clickable { onSelectQuery(term) }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Search,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.85f),
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = term,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(4.dp))

                        var removeFocused by remember { mutableStateOf(false) }
                        Surface(
                            shape = RoundedCornerShape(topStart = 4.dp, bottomStart = 4.dp, topEnd = 8.dp, bottomEnd = 8.dp),
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.78f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
                            modifier = Modifier
                                .tvFocusHighlight(
                                    shape = RoundedCornerShape(topStart = 4.dp, bottomStart = 4.dp, topEnd = 8.dp, bottomEnd = 8.dp),
                                    scaleOnFocus = 1.1f
                                )
                                .onFocusChanged { state ->
                                    if (state.isFocused != removeFocused) {
                                        removeFocused = state.isFocused
                                        focusedItemCount = (focusedItemCount + if (state.isFocused) 1 else -1).coerceAtLeast(0)
                                    }
                                }
                                .onPreviewKeyEvent { ev ->
                                    if (ev.type == KeyEventType.KeyDown) {
                                        when (ev.key) {
                                            Key.DirectionUp -> if (isFirst) onMoveUpToSearchBar() else false
                                            Key.DirectionDown -> if (isLast) onMoveDownToContent() else false
                                            else -> false
                                        }
                                    } else {
                                        false
                                    }
                                }
                                .clip(RoundedCornerShape(topStart = 4.dp, bottomStart = 4.dp, topEnd = 8.dp, bottomEnd = 8.dp))
                                .clickable { onRemoveQuery(term) }
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Geçmişten sil",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Dev Boyutlu İçi Boş Konturlu Sıra Numarası (Amazon Prime Video / Netflix Hero Stili).
 */
@Composable
private fun DevHeroRankNumber(
    rank: Int,
    isDoubleDigit: Boolean,
    isTv: Boolean,
    modifier: Modifier = Modifier
) {
    val rankFontSize = if (isDoubleDigit) {
        if (isTv) 80.sp else 94.sp
    } else {
        if (isTv) 96.sp else 122.sp
    }
    val rankLetterSpacing = if (isDoubleDigit) (-6).sp else (-3).sp
    val strokeWidth = if (isTv) 4.5f else 5.5f

    Box(
        modifier = modifier,
        contentAlignment = Alignment.BottomStart
    ) {
        // Arka siyah gölge konturu (100% okunurluk sağlar)
        Text(
            text = "$rank",
            fontSize = rankFontSize,
            fontWeight = FontWeight.Black,
            fontFamily = FontFamily.SansSerif,
            style = TextStyle(
                platformStyle = PlatformTextStyle(includeFontPadding = false),
                drawStyle = Stroke(
                    width = strokeWidth + 3f,
                    join = StrokeJoin.Round
                )
            ),
            color = Color.Black.copy(alpha = 0.65f),
            letterSpacing = rankLetterSpacing,
            maxLines = 1,
            softWrap = false
        )
        // Ön kontur (içi hafif transparan/konturlu stil, dış çizgisi net gümüş-beyaz konturlu + yumuşak gölge)
        Text(
            text = "$rank",
            fontSize = rankFontSize,
            fontWeight = FontWeight.Black,
            fontFamily = FontFamily.SansSerif,
            style = TextStyle(
                platformStyle = PlatformTextStyle(includeFontPadding = false),
                drawStyle = Stroke(
                    width = strokeWidth,
                    join = StrokeJoin.Round
                ),
                shadow = Shadow(
                    color = Color.Black.copy(alpha = 0.65f),
                    offset = Offset(0f, 4f),
                    blurRadius = 12f
                )
            ),
            color = Color(0xFFE2E8F0).copy(alpha = 0.92f),
            letterSpacing = rankLetterSpacing,
            maxLines = 1,
            softWrap = false
        )
    }
}

/**
 * Hero Banner İçerik Kolonu (Rozetler, Başlık/Logo, Özet ve Aksiyon Butonları).
 */
@Composable
private fun HeroBannerContentColumn(
    hero: HeroBannerItem,
    isTv: Boolean,
    isCurrentPage: Boolean,
    isSaved: Boolean,
    onPlayNow: (HeroBannerItem) -> Unit,
    onOpenDetails: (HeroBannerItem) -> Unit,
    onToggleSave: (HeroBannerItem) -> Unit,
    playButtonFocusRequester: FocusRequester?,
    onMoveUpFromActions: (() -> Boolean)?,
    onMoveDownFromActions: (() -> Boolean)?,
    onMoveLeftToSideRail: (() -> Boolean)?,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        // Metadata Etiket Şeridi
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            HeroMetaPill(
                text = hero.badgeLabel,
                highlighted = true
            )
            if (hero.rating > 0.0) {
                HeroMetaPill(
                    text = "★ ${String.format(Locale.US, "%.1f", hero.rating)}"
                )
            }
            if (hero.year.isNotBlank()) {
                HeroMetaPill(text = hero.year)
            }
            if (hero.durationLabel.isNotBlank()) {
                HeroMetaPill(text = hero.durationLabel)
            }
            if (hero.primaryGenre.isNotBlank()) {
                HeroMetaPill(text = hero.primaryGenre)
            }
        }

        Spacer(modifier = Modifier.height(if (isTv) 5.dp else 10.dp))

        var logoLoadFailed by remember(hero.logoUrl) { mutableStateOf(false) }
        val showLogo = !hero.logoUrl.isNullOrBlank() && !logoLoadFailed

        if (showLogo) {
            val maxLogoHeight = if (isTv) 46.dp else 44.dp
            AsyncImage(
                model = hero.logoUrl,
                contentDescription = hero.title,
                contentScale = ContentScale.Fit,
                alignment = Alignment.CenterStart,
                onError = { logoLoadFailed = true },
                modifier = Modifier
                    .fillMaxWidth(if (isTv) 0.65f else 0.65f)
                    .heightIn(max = maxLogoHeight)
                    .padding(bottom = 3.dp)
            )
        } else {
            Text(
                text = hero.title,
                color = Color.White,
                fontSize = if (isTv) 19.sp else 24.sp,
                lineHeight = if (isTv) 23.sp else 28.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = if (isTv) 1 else 2,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(modifier = Modifier.height(if (isTv) 3.dp else 6.dp))

        Text(
            text = hero.overview,
            color = Color.White.copy(alpha = 0.80f),
            fontSize = if (isTv) 11.5.sp else 12.5.sp,
            lineHeight = if (isTv) 15.sp else 17.sp,
            maxLines = if (isTv) 1 else 2,
            overflow = TextOverflow.Ellipsis
        )

        Spacer(modifier = Modifier.height(if (isTv) 8.dp else 14.dp))

        val actionButtonHeight = if (isTv) 38.dp else 46.dp
        val actionButtonShape = RoundedCornerShape(if (isTv) 13.dp else 16.dp)

        // Aksiyon Butonları: Hemen İzle | Detaylar | Kaydet
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .onPreviewKeyEvent { ev ->
                    if (isTv && ev.type == KeyEventType.KeyDown) {
                        when (ev.key) {
                            Key.DirectionUp -> onMoveUpFromActions?.invoke() ?: false
                            Key.DirectionDown -> onMoveDownFromActions?.invoke() ?: false
                            else -> false
                        }
                    } else {
                        false
                    }
                },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = { onPlayNow(hero) },
                shape = actionButtonShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                modifier = Modifier
                    .then(
                        if (isTv) Modifier.widthIn(min = 148.dp) else Modifier.weight(1.1f)
                    )
                    .height(actionButtonHeight)
                    .then(
                        if (isCurrentPage && playButtonFocusRequester != null) {
                            Modifier.focusRequester(playButtonFocusRequester)
                        } else {
                            Modifier
                        }
                    )
                    .then(
                        if (onMoveLeftToSideRail != null) {
                            Modifier.onPreviewKeyEvent { ev ->
                                if (ev.type == KeyEventType.KeyDown && ev.key == Key.DirectionLeft) {
                                    onMoveLeftToSideRail()
                                } else {
                                    false
                                }
                            }
                        } else {
                            Modifier
                        }
                    )
                    .tvFocusHighlight(
                        shape = actionButtonShape,
                        borderColor = Color.White,
                        borderWidth = 2.5.dp,
                        scaleOnFocus = 1.04f
                    )
            ) {
                Icon(
                    imageVector = Icons.Default.PlayArrow,
                    contentDescription = null,
                    modifier = Modifier.size(if (isTv) 18.dp else 20.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Hemen İzle",
                    fontWeight = FontWeight.Bold,
                    fontSize = if (isTv) 13.sp else 14.sp,
                    maxLines = 1
                )
            }

            OutlinedButton(
                onClick = { onOpenDetails(hero) },
                shape = actionButtonShape,
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = Color.White.copy(alpha = 0.12f),
                    contentColor = Color.White
                ),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                modifier = Modifier
                    .then(
                        if (isTv) Modifier.widthIn(min = 132.dp) else Modifier.weight(0.95f)
                    )
                    .height(actionButtonHeight)
                    .tvFocusHighlight(
                        shape = actionButtonShape,
                        scaleOnFocus = 1.04f
                    )
            ) {
                Icon(
                    imageVector = Icons.Outlined.Info,
                    contentDescription = null,
                    modifier = Modifier.size(if (isTv) 17.dp else 18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Detaylar",
                    fontWeight = FontWeight.SemiBold,
                    fontSize = if (isTv) 13.sp else 14.sp,
                    maxLines = 1
                )
            }

            Surface(
                shape = CircleShape,
                color = if (isSaved) {
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.24f)
                } else {
                    Color.White.copy(alpha = 0.12f)
                },
                border = BorderStroke(
                    width = 1.dp,
                    color = if (isSaved) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.24f)
                ),
                modifier = Modifier
                    .size(actionButtonHeight)
                    .tvFocusHighlight(shape = CircleShape, scaleOnFocus = 1.08f)
                    .clickable { onToggleSave(hero) }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (isSaved) Icons.Default.BookmarkAdded else Icons.Default.BookmarkAdd,
                        contentDescription = if (isSaved) "Kaydedildi" else "Kaydet",
                        tint = if (isSaved) MaterialTheme.colorScheme.primary else Color.White,
                        modifier = Modifier.size(if (isTv) 19.dp else 21.dp)
                    )
                }
            }
        }
    }
}

/**
 * Ekli tasarıma uygun büyük trend film kart şeridi (kaydırılabilir + ok butonlu + alt nokta göstergeli).
 */
@Composable
fun HeroMovieCarousel(
    items: List<HeroBannerItem>,
    savedKeySet: Set<String>,
    onPlayNow: (HeroBannerItem) -> Unit,
    onOpenDetails: (HeroBannerItem) -> Unit,
    onToggleSave: (HeroBannerItem) -> Unit,
    modifier: Modifier = Modifier,
    playButtonFocusRequester: FocusRequester? = null,
    onMoveUpFromActions: (() -> Boolean)? = null,
    onMoveDownFromActions: (() -> Boolean)? = null,
    onMoveLeftToSideRail: (() -> Boolean)? = null
) {
    val context = LocalContext.current
    val isTv = remember(context) { isTelevisionDevice(context) }
    val heroCardHeight = if (isTv) 212.dp else 352.dp

    if (items.isEmpty()) {
        // Yüklenirken sade yer tutucu kart (TV'de odak alınabilir ki aşağı/yukarı navigasyon kesilmesin)
        Box(
            modifier = modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp)
                .height(if (isTv) 196.dp else 340.dp)
                .clip(RoundedCornerShape(if (isTv) 20.dp else 24.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                .then(
                    if (playButtonFocusRequester != null) {
                        Modifier.focusRequester(playButtonFocusRequester)
                    } else {
                        Modifier
                    }
                )
                .onPreviewKeyEvent { ev ->
                    if (isTv && ev.type == KeyEventType.KeyDown) {
                        when (ev.key) {
                            Key.DirectionUp -> onMoveUpFromActions?.invoke() ?: false
                            Key.DirectionDown -> onMoveDownFromActions?.invoke() ?: false
                            Key.DirectionLeft -> onMoveLeftToSideRail?.invoke() ?: false
                            else -> false
                        }
                    } else {
                        false
                    }
                }
                .then(if (isTv) Modifier.focusable() else Modifier),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(32.dp)
            )
        }
        return
    }

    val pagerState = rememberPagerState(pageCount = { items.size })
    val scope = rememberCoroutineScope()

    // Kullanıcı dokunmadığında 7 saniyede bir otomatik geçiş
    LaunchedEffect(pagerState.settledPage, items.size) {
        if (items.size > 1) {
            delay(7000)
            val next = (pagerState.currentPage + 1) % items.size
            pagerState.animateScrollToPage(next)
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        HorizontalPager(
            state = pagerState,
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            pageSpacing = 12.dp,
            modifier = Modifier.fillMaxWidth()
        ) { page ->
            val hero = items[page]
            val isCurrentPage = page == pagerState.currentPage
            val isSaved = WatchProgressHelper.extractContentKey(hero.detailUrl) in savedKeySet
            val cardShape = RoundedCornerShape(if (isTv) 20.dp else 24.dp)

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(heroCardHeight)
                    .graphicsLayer {
                        val pageOffset = (
                            (pagerState.currentPage - page) + pagerState.currentPageOffsetFraction
                        ).absoluteValue
                        val fraction = 1f - pageOffset.coerceIn(0f, 1f)
                        val cardScale = lerp(0.90f, 1f, fraction)
                        scaleX = cardScale
                        scaleY = cardScale
                        alpha = lerp(0.65f, 1f, fraction)
                    }
                    .clip(cardShape)
                    .background(Color(0xFF141620))
                    .border(
                        width = 1.dp,
                        color = Color.White.copy(alpha = 0.14f),
                        shape = cardShape
                    )
                    .then(
                        if (!isTv) Modifier.clickable { onOpenDetails(hero) } else Modifier
                    )
            ) {
                // Arka Plan Görseli
                AsyncImage(
                    model = hero.backdropUrl.ifBlank { hero.posterUrl },
                    contentDescription = hero.title,
                    contentScale = ContentScale.Crop,
                    alignment = Alignment.TopCenter,
                    modifier = Modifier.fillMaxSize()
                )

                // Yalnızca alt kısımda metin, logo ve butonların okunaklılığı için yumuşak dikey koyu degrade
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colorStops = arrayOf(
                                    0.0f to Color.Transparent,
                                    0.45f to Color.Transparent,
                                    0.72f to Color(0xB3000000),
                                    1.0f to Color(0xF20A0A0F)
                                )
                            )
                        )
                )

                // Dev Boyutlu İçi Boş Konturlu Sıra Numarası (Amazon Prime Video Stili: 1'den 10'a kadar)
                val rank = page + 1
                val isDoubleDigit = rank >= 10

                // Sağ Üst Önceki / Sonraki Ok Butonları
                if (items.size > 1) {
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(if (isTv) 12.dp else 14.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = Color.Black.copy(alpha = 0.45f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f)),
                            modifier = Modifier
                                .size(if (isTv) 30.dp else 34.dp)
                                .tvFocusHighlight(shape = CircleShape, scaleOnFocus = 1.1f)
                                .clickable {
                                    val prev = if (pagerState.currentPage == 0) items.lastIndex else pagerState.currentPage - 1
                                    scope.launch { pagerState.animateScrollToPage(prev) }
                                }
                        ) {
                            Icon(
                                imageVector = Icons.Default.ChevronLeft,
                                contentDescription = "Önceki",
                                tint = Color.White,
                                modifier = Modifier.padding(5.dp)
                            )
                        }
                        Surface(
                            shape = CircleShape,
                            color = Color.Black.copy(alpha = 0.45f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f)),
                            modifier = Modifier
                                .size(if (isTv) 30.dp else 34.dp)
                                .tvFocusHighlight(shape = CircleShape, scaleOnFocus = 1.1f)
                                .clickable {
                                    val next = (pagerState.currentPage + 1) % items.size
                                    scope.launch { pagerState.animateScrollToPage(next) }
                                }
                        ) {
                            Icon(
                                imageVector = Icons.Default.ChevronRight,
                                contentDescription = "Sonraki",
                                tint = Color.White,
                                modifier = Modifier.padding(5.dp)
                            )
                        }
                    }
                }

                if (isTv) {
                    // TV (Büyük Ekran) MODU: Dev Sıra Numarası ve İçerik Bloğu Alt Yan Yana (Row)
                    // Sıra numarası solda, rozet/logo/başlık/butonlar sağda -> Asla çakışmaz!
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .fillMaxWidth()
                            .padding(
                                start = 16.dp,
                                end = if (items.size > 1) 54.dp else 16.dp,
                                bottom = 12.dp,
                                top = 8.dp
                            ),
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(20.dp)
                    ) {
                        // Sol Taraf: Dev Sıra Numarası
                        DevHeroRankNumber(
                            rank = rank,
                            isDoubleDigit = isDoubleDigit,
                            isTv = true
                        )

                        // Sağ Taraf: Rozetler, Başlık/Logo, Özet, Aksiyon Butonları
                        HeroBannerContentColumn(
                            hero = hero,
                            isTv = true,
                            isCurrentPage = isCurrentPage,
                            isSaved = isSaved,
                            onPlayNow = onPlayNow,
                            onOpenDetails = onOpenDetails,
                            onToggleSave = onToggleSave,
                            playButtonFocusRequester = playButtonFocusRequester,
                            onMoveUpFromActions = onMoveUpFromActions,
                            onMoveDownFromActions = onMoveDownFromActions,
                            onMoveLeftToSideRail = onMoveLeftToSideRail,
                            modifier = Modifier.weight(1f)
                        )
                    }
                } else {
                    // TELEFON MODU: Telefon düzenini bozmadan
                    // Dev Sıra Numarası (TopStart)
                    DevHeroRankNumber(
                        rank = rank,
                        isDoubleDigit = isDoubleDigit,
                        isTv = false,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(
                                start = if (isDoubleDigit) 14.dp else 18.dp,
                                top = 10.dp
                            )
                    )

                    // Alt İçerik Alanı (BottomStart)
                    HeroBannerContentColumn(
                        hero = hero,
                        isTv = false,
                        isCurrentPage = isCurrentPage,
                        isSaved = isSaved,
                        onPlayNow = onPlayNow,
                        onOpenDetails = onOpenDetails,
                        onToggleSave = onToggleSave,
                        playButtonFocusRequester = playButtonFocusRequester,
                        onMoveUpFromActions = onMoveUpFromActions,
                        onMoveDownFromActions = onMoveDownFromActions,
                        onMoveLeftToSideRail = onMoveLeftToSideRail,
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 16.dp)
                    )
                }
            }
        }

        // Alt Sayfa Gösterge Noktaları
        if (items.size > 1) {
            Spacer(modifier = Modifier.height(if (isTv) 6.dp else 10.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(items.size) { index ->
                    val isSelected = pagerState.currentPage == index
                    Box(
                        modifier = Modifier
                            .height(if (isTv) 4.dp else 5.dp)
                            .width(if (isSelected) 24.dp else 6.dp)
                            .clip(RoundedCornerShape(50))
                            .background(
                                if (isSelected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                            )
                            .clickable {
                                scope.launch { pagerState.animateScrollToPage(index) }
                            }
                    )
                }
            }
        }
    }
}

/**
 * Odaklandıkça canlanan dinamik TV vitrin alanı (Hero banner).
 */
@Composable
fun DynamicTvHeroBanner(
    contentItem: ContentItem,
    onPlayNow: () -> Unit,
    onOpenDetails: () -> Unit,
    playButtonFocusRequester: FocusRequester? = null,
    onMoveUpFromActions: (() -> Boolean)? = null,
    onMoveDownFromActions: (() -> Boolean)? = null,
    onMoveLeftToSideRail: (() -> Boolean)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isTv = remember(context) { isTelevisionDevice(context) }
    val cardShape = RoundedCornerShape(20.dp)
    val heroCardHeight = 206.dp

    // Oturum boyunca korunan Mute/Unmute tercihi (Varsayılan: sessiz)
    var isTrailerMuted by rememberSaveable { mutableStateOf(true) }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .height(heroCardHeight)
    ) {
        Crossfade(
            targetState = contentItem,
            animationSpec = tween(durationMillis = 350),
            label = "tv_hero_crossfade"
        ) { item ->
            var currentTrailerKey by remember(item.id) { mutableStateOf<String?>(null) }
            var isTrailerPlaying by remember(item.id) { mutableStateOf(false) }
            var trailerWebView by remember { mutableStateOf<WebView?>(null) }

            val tmdbClient = remember { TmdbClient("b449f32abc0c4d9b7178470eb59fd20e") }

            LaunchedEffect(item) {
                isTrailerPlaying = false
                currentTrailerKey = null
                val url = item.detailUrl
                var key: String? = null
                if (url.startsWith("tmdb://movie/", ignoreCase = true)) {
                    val tmdbId = url.substringAfter("tmdb://movie/").substringBefore("?").substringBefore("/").toIntOrNull()
                    if (tmdbId != null && tmdbId > 0) {
                        key = tmdbClient.getMovieDetails(tmdbId).getOrNull()?.youtubeTrailerKey
                    }
                } else if (url.startsWith("tmdb://tv/", ignoreCase = true)) {
                    val tmdbId = url.substringAfter("tmdb://tv/").substringBefore("?").substringBefore("/").toIntOrNull()
                    if (tmdbId != null && tmdbId > 0) {
                        key = tmdbClient.getTvDetails(tmdbId).getOrNull()?.youtubeTrailerKey
                    }
                } else if (url.startsWith("tmdb://", ignoreCase = true)) {
                    val path = url.substringAfter("tmdb://")
                    val isTvShow = path.startsWith("tv/")
                    val tmdbId = path.substringAfter("/").substringBefore("?").substringBefore("/").toIntOrNull()
                    if (tmdbId != null && tmdbId > 0) {
                        key = if (isTvShow) tmdbClient.getTvDetails(tmdbId).getOrNull()?.youtubeTrailerKey
                        else tmdbClient.getMovieDetails(tmdbId).getOrNull()?.youtubeTrailerKey
                    }
                }

                if (key.isNullOrBlank()) {
                    val searchResults = tmdbClient.searchMulti(item.title).getOrNull()
                    val firstResult = searchResults?.firstOrNull()
                    if (firstResult != null) {
                        if (firstResult.mediaType == "movie") {
                            key = tmdbClient.getMovieDetails(firstResult.id).getOrNull()?.youtubeTrailerKey
                        } else if (firstResult.mediaType == "tv") {
                            key = tmdbClient.getTvDetails(firstResult.id).getOrNull()?.youtubeTrailerKey
                        }
                    }
                }

                currentTrailerKey = key
            }

            val embedHtml = remember(currentTrailerKey) {
                currentTrailerKey?.let { key ->
                    """
                    <!DOCTYPE html>
                    <html>
                    <head>
                    <style>
                      * { margin:0; padding:0; width:100%; height:100%; overflow:hidden; background-color:#000; }
                      iframe { width:100%; height:100%; border:0; pointer-events:none; }
                    </style>
                    </head>
                    <body>
                      <iframe id="ytPlayer"
                        src="https://www.youtube-nocookie.com/embed/$key?enablejsapi=1&autoplay=1&mute=${if (isTrailerMuted) 1 else 0}&controls=0&loop=1&playlist=$key&rel=0&playsinline=1"
                        allow="autoplay; encrypted-media">
                      </iframe>
                      <script>
                        function mute() {
                          var iframe = document.getElementById('ytPlayer');
                          if (iframe && iframe.contentWindow) {
                            iframe.contentWindow.postMessage(JSON.stringify({event: 'command', func: 'mute', args: []}), '*');
                          }
                        }
                        function unMute() {
                          var iframe = document.getElementById('ytPlayer');
                          if (iframe && iframe.contentWindow) {
                            iframe.contentWindow.postMessage(JSON.stringify({event: 'command', func: 'unMute', args: []}), '*');
                          }
                        }
                      </script>
                    </body>
                    </html>
                    """.trimIndent()
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(cardShape)
                    .background(Color(0xFF141620))
                    .border(1.dp, Color.White.copy(alpha = 0.14f), cardShape)
            ) {
                // Arka Plan Görseli
                AsyncImage(
                    model = item.backdropUrl.orEmpty().ifBlank { item.posterUrl },
                    contentDescription = item.title,
                    contentScale = ContentScale.Crop,
                    alignment = Alignment.TopCenter,
                    modifier = Modifier.fillMaxSize()
                )

                // Otomatik Fragman Oynatıcı (WebView)
                if (currentTrailerKey != null && embedHtml != null) {
                    AndroidView(
                        factory = { ctx ->
                            FrameLayout(ctx).apply {
                                val playerView = try { WebView(ctx) } catch (_: Throwable) { null }
                                if (playerView != null) {
                                    playerView.apply {
                                        trailerWebView = this
                                        isFocusable = false
                                        isFocusableInTouchMode = false
                                        layoutParams = FrameLayout.LayoutParams(
                                            ViewGroup.LayoutParams.MATCH_PARENT,
                                            ViewGroup.LayoutParams.MATCH_PARENT
                                        )
                                        settings.apply {
                                            javaScriptEnabled = true
                                            domStorageEnabled = true
                                            mediaPlaybackRequiresUserGesture = false
                                            mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
                                        }
                                        webViewClient = object : WebViewClient() {
                                            override fun onPageFinished(view: WebView?, url: String?) {
                                                super.onPageFinished(view, url)
                                                if (url != null && !url.contains("about:blank")) {
                                                    isTrailerPlaying = true
                                                }
                                            }
                                        }
                                    }
                                    addView(
                                        playerView,
                                        FrameLayout.LayoutParams(
                                            ViewGroup.LayoutParams.MATCH_PARENT,
                                            ViewGroup.LayoutParams.MATCH_PARENT
                                        )
                                    )
                                    playerView.loadDataWithBaseURL("https://www.youtube-nocookie.com", embedHtml, "text/html", "UTF-8", null)
                                }
                            }
                        },
                        update = { _ ->
                            embedHtml?.let { html ->
                                trailerWebView?.loadDataWithBaseURL("https://www.youtube-nocookie.com", html, "text/html", "UTF-8", null)
                            }
                        },
                        onRelease = { _ ->
                            trailerWebView?.let { playerView ->
                                runCatching {
                                    playerView.stopLoading()
                                    playerView.loadUrl("about:blank")
                                    (playerView.parent as? ViewGroup)?.removeView(playerView)
                                    playerView.removeAllViews()
                                    playerView.destroy()
                                }
                            }
                            trailerWebView = null
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                }

                // Sol ve Alt Kenarları Erten Gradyan Scrim
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                colorStops = arrayOf(
                                    0.0f to Color.Black.copy(alpha = 0.92f),
                                    0.45f to Color.Black.copy(alpha = 0.55f),
                                    1.0f to Color.Transparent
                                )
                            )
                        )
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colorStops = arrayOf(
                                    0.0f to Color.Transparent,
                                    0.40f to Color.Black.copy(alpha = 0.40f),
                                    0.75f to Color(0xFF0E1016).copy(alpha = 0.85f),
                                    1.0f to Color(0xFF0E0E10)
                                )
                            )
                        )
                )

                // Alt İçerik Alanı
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 11.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        HeroMetaPill(text = item.providerName.ifBlank { "ODAK" }, highlighted = true)
                        if (item.rating.isNotBlank()) {
                            HeroMetaPill(text = "★ ${item.rating}")
                        }
                        if (item.year.isNotBlank()) {
                            HeroMetaPill(text = item.year)
                        }
                        if (item.category.isNotBlank()) {
                            HeroMetaPill(text = item.category)
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    var logoLoadFailed by remember(item.logoUrl) { mutableStateOf(false) }
                    val showLogo = !item.logoUrl.isNullOrBlank() && !logoLoadFailed

                    if (showLogo) {
                        AsyncImage(
                            model = item.logoUrl,
                            contentDescription = item.title,
                            contentScale = ContentScale.Fit,
                            alignment = Alignment.CenterStart,
                            onError = { logoLoadFailed = true },
                            modifier = Modifier
                                .fillMaxWidth(0.55f)
                                .heightIn(max = 48.dp)
                                .padding(bottom = 4.dp)
                        )
                    } else {
                        Text(
                            text = item.title,
                            color = Color.White,
                            fontSize = 19.sp,
                            lineHeight = 23.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Spacer(modifier = Modifier.height(3.dp))

                    Text(
                        text = if (item.category.isNotBlank()) "Kategori: ${item.category} • ${item.providerName}" else "Falcon TV Seçkisi",
                        color = Color.White.copy(alpha = 0.80f),
                        fontSize = 11.5.sp,
                        lineHeight = 15.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    Spacer(modifier = Modifier.height(9.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .onPreviewKeyEvent { ev ->
                                if (isTv && ev.type == KeyEventType.KeyDown) {
                                    when (ev.key) {
                                        Key.DirectionUp -> onMoveUpFromActions?.invoke() ?: false
                                        Key.DirectionDown -> onMoveDownFromActions?.invoke() ?: false
                                        Key.DirectionLeft -> onMoveLeftToSideRail?.invoke() ?: false
                                        else -> false
                                    }
                                } else {
                                    false
                                }
                            },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = onPlayNow,
                            shape = RoundedCornerShape(13.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                            modifier = Modifier
                                .widthIn(min = 148.dp)
                                .height(38.dp)
                                .then(
                                    if (playButtonFocusRequester != null) {
                                        Modifier.focusRequester(playButtonFocusRequester)
                                    } else Modifier
                                )
                                .tvFocusHighlight(shape = RoundedCornerShape(13.dp), scaleOnFocus = 1.05f)
                        ) {
                            Icon(
                                imageVector = Icons.Default.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("İzle", fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
                        }

                        OutlinedButton(
                            onClick = onOpenDetails,
                            shape = RoundedCornerShape(13.dp),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                            modifier = Modifier
                                .widthIn(min = 130.dp)
                                .height(38.dp)
                                .tvFocusHighlight(shape = RoundedCornerShape(13.dp), scaleOnFocus = 1.05f)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Info,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Detaylar", fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                // Sağ Alt Köşe: Mute / Unmute Butonu (Yalnızca fragman aktif oynarken gösterilir)
                AnimatedVisibility(
                    visible = isTrailerPlaying && currentTrailerKey != null,
                    enter = fadeIn(animationSpec = tween(400)),
                    exit = fadeOut(animationSpec = tween(300)),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(16.dp)
                ) {
                    var isMuteBtnFocused by remember { mutableStateOf(false) }
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(Color(0x88000000))
                            .border(
                                width = if (isMuteBtnFocused) 2.dp else 1.dp,
                                color = if (isMuteBtnFocused) Color.White else Color.White.copy(alpha = 0.25f),
                                shape = CircleShape
                            )
                            .onFocusChanged { isMuteBtnFocused = it.isFocused }
                            .tvFocusHighlight(shape = CircleShape, scaleOnFocus = 1.1f)
                            .clickable {
                                isTrailerMuted = !isTrailerMuted
                                trailerWebView?.let { wv ->
                                    if (isTrailerMuted) wv.evaluateJavascript("mute();", null)
                                    else wv.evaluateJavascript("unMute();", null)
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isTrailerMuted) Icons.Rounded.VolumeOff else Icons.Rounded.VolumeUp,
                            contentDescription = if (isTrailerMuted) "Sesi Aç" else "Sesi Kapat",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroMetaPill(
    text: String,
    highlighted: Boolean = false
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (highlighted) Color.White.copy(alpha = 0.22f) else Color.Black.copy(alpha = 0.45f),
        border = BorderStroke(
            width = 1.dp,
            color = if (highlighted) Color.White.copy(alpha = 0.25f) else Color.White.copy(alpha = 0.16f)
        )
    ) {
        Text(
            text = text,
            color = Color.White,
            fontSize = 11.sp,
            fontWeight = if (highlighted) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
        )
    }
}

/**
 * Ana Sayfa keşif akışı:
 * 1. Trend Film Kart Şeridi
 * 2. İzlemeye Devam Et
 * 3. Başlıca Film İçerikleri
 * 4. Başlıca Dizi İçerikleri
 * 5. Başlıca TV Kanalları
 * 6. Platform İçerikleri
 * 7. (Varsa) Aktif Site Kaynağı içerikleri
 */
@OptIn(ExperimentalFoundationApi::class)
private object NoOpBringIntoViewSpec : BringIntoViewSpec {
    override fun calculateScrollDistance(
        offset: Float,
        size: Float,
        containerSize: Float
    ): Float = 0f
}

@Composable
fun HomeShowcaseFeed(
    heroItems: List<HeroBannerItem>,
    continueWatchingItems: List<WatchProgress>,
    homeCategoryRows: Map<HomeCategoryType, HomeCategoryRowState>,
    liveTvChannels: List<LiveTvChannel>,
    liveTvEpgMap: Map<String, ChannelEpgInfo> = emptyMap(),
    orderedPlatforms: List<StreamingPlatform>,
    selectedHomePlatform: StreamingPlatform?,
    homePlatformItems: List<ContentItem>,
    isHomePlatformLoading: Boolean,
    activeProvider: SiteProvider?,
    providerCatalogItems: List<ContentItem>,
    favoriteKeySet: Set<String>,
    savedKeySet: Set<String>,
    onPlayHeroNow: (HeroBannerItem) -> Unit,
    onOpenHeroDetails: (HeroBannerItem) -> Unit,
    onToggleSaveHero: (HeroBannerItem) -> Unit,
    onResumeWatchProgress: (WatchProgress) -> Unit,
    onRemoveContinueWatching: (WatchProgress) -> Unit,
    onEnsureCategoryLoaded: (HomeCategoryType) -> Unit,
    onLoadMoreCategory: (HomeCategoryType) -> Unit,
    onOpenCategorySeeAll: (HomeCategoryType) -> Unit,
    onDismissHomeItem: (ContentItem) -> Unit,
    onOpenLiveTvTab: () -> Unit,
    onOpenPlatformsTab: () -> Unit,
    onSelectHomePlatform: (StreamingPlatform) -> Unit,
    onPlayLiveTvChannel: (LiveTvChannel) -> Unit,
    onContentItemSelected: (ContentItem) -> Unit,
    onToggleFavorite: (ContentItem) -> Unit,
    onOpenProviderManager: () -> Unit,
    onEnrichVisibleItems: (List<ContentItem>) -> Unit = {},
    feedListState: LazyListState = rememberLazyListState(),
    returnToCategory: HomeCategoryType? = null,
    onReturnToCategoryHandled: () -> Unit = {},
    contentEntryFocusRequester: FocusRequester = remember { FocusRequester() },
    onItemFocused: (FocusRequester) -> Unit = {},
    onRegisterRestoreFocus: (((() -> Boolean) -> Unit))? = null,
    onRegisterRestoreFocusTop: (((() -> Boolean) -> Unit))? = null,
    onMoveUpToTopBar: (() -> Boolean)? = null,
    onMoveDownToBottomBar: (() -> Boolean)? = null,
    onMoveLeftToSideRail: (() -> Boolean)? = null,
    activeHomeFilter: String = "Tümü",
    onSelectHomeFilter: (String) -> Unit = {},
    onOpenPlatformFromTopBar: (StreamingPlatform) -> Unit = onSelectHomePlatform,
    onMovePlatform: (fromId: String, toId: String) -> Unit = { _, _ -> },
    onCommitPlatformOrder: () -> Unit = {}
) {
    val context = LocalContext.current
    val isTv = remember(context) { isTelevisionDevice(context) }
    val strings = LocalFalconStrings.current
    val focusManager = LocalFocusManager.current
    val scope = rememberCoroutineScope()

    val filteredHeroItems = remember(heroItems, activeHomeFilter) {
        when (activeHomeFilter) {
            "Filmler", "Film" -> heroItems.filter { it.isMovie }.ifEmpty { heroItems }
            "Diziler", "Dizi" -> heroItems.filter { !it.isMovie }.ifEmpty { heroItems }
            else -> heroItems
        }
    }

    val filteredContinueWatching = remember(continueWatchingItems, activeHomeFilter) {
        when (activeHomeFilter) {
            "Filmler", "Film" -> continueWatchingItems.filter { !it.isSeries }
            "Diziler", "Dizi" -> continueWatchingItems.filter { it.isSeries }
            else -> continueWatchingItems
        }
    }

    val orderedCategories = remember(homeCategoryRows, activeHomeFilter) {
        HomeCategoryType.ORDERED_LIST.filter { cat ->
            cat != HomeCategoryType.TOP_10_TR &&
                homeCategoryRows.containsKey(cat) &&
                when (activeHomeFilter) {
                    "Filmler", "Film" -> cat.isMixed || !cat.isSeries
                    "Diziler", "Dizi" -> cat.isMixed || cat.isSeries
                    else -> true
                }
        }
    }
    val hasTopPlatformsBar = orderedPlatforms.isNotEmpty()
    val showContinueWatchingSection = !isTv || filteredContinueWatching.isNotEmpty()
    val hasActiveProviderSection = activeProvider != null && providerCatalogItems.isNotEmpty()

    // LazyColumn item indices for deterministic TV D-Pad vertical scrolling without skipping uncomposed sections
    val isTop10Drawn = filteredHeroItems.isNotEmpty()
    val placePlatformBarAfterContinue = showContinueWatchingSection

    val idxTopChips = 0
    val idxHero = if (!isTv && isTop10Drawn) 1 else -1

    var currentIndex = if (idxHero != -1) 2 else 1

    val idxTopPlatforms1 = if (hasTopPlatformsBar && !placePlatformBarAfterContinue) currentIndex++ else -1
    val idxContinue = if (showContinueWatchingSection) currentIndex++ else -1
    val idxTopPlatforms2 = if (hasTopPlatformsBar && placePlatformBarAfterContinue) currentIndex++ else -1
    val idxTopPlatforms = maxOf(idxTopPlatforms1, idxTopPlatforms2)

    val liveTvInsertAfterIndex = orderedCategories.indexOf(HomeCategoryType.NEW_RELEASES).let { if (it >= 0) it + 1 else 0 }
    val preLiveTvCategories = orderedCategories.take(liveTvInsertAfterIndex)
    val postLiveTvCategories = orderedCategories.drop(liveTvInsertAfterIndex)
    val categoriesStartIndex = currentIndex
    val idxLiveTv = categoriesStartIndex + preLiveTvCategories.size
    val postCategoriesStartIndex = idxLiveTv + 1
    val idxProvider = if (hasActiveProviderSection) postCategoriesStartIndex + postLiveTvCategories.size else -1
    fun lazyIndexForCategory(catIndex: Int) = if (catIndex < liveTvInsertAfterIndex) categoriesStartIndex + catIndex else postCategoriesStartIndex + (catIndex - liveTvInsertAfterIndex)

    val heroPlayFocusRequester = contentEntryFocusRequester
    val topFilterChipsFocusRequester = remember { FocusRequester() }
    val topPlatformsFocusRequester = remember { FocusRequester() }
    val continueFocusRequester = remember { FocusRequester() }
    val categoryFirstCardRequesters = remember {
        HomeCategoryType.ORDERED_LIST.associateWith { FocusRequester() }
    }
    val categorySeeAllRequesters = remember {
        HomeCategoryType.ORDERED_LIST.associateWith { FocusRequester() }
    }
    val liveTvFirstFocusRequester = remember { FocusRequester() }
    val liveTvSeeAllFocusRequester = remember { FocusRequester() }
    val platformsChipFocusRequester = remember { FocusRequester() }
    val platformsSeeAllFocusRequester = remember { FocusRequester() }
    val platformsPosterFocusRequester = remember { FocusRequester() }
    val providerFirstFocusRequester = remember { FocusRequester() }

    var lastFocusedRequester by remember { mutableStateOf<FocusRequester?>(null) }

    fun focusContentFromTop(): Boolean {
        if (heroPlayFocusRequester.safeRequestFocus()) return true
        if (topFilterChipsFocusRequester.safeRequestFocus()) return true
        if (!placePlatformBarAfterContinue && hasTopPlatformsBar && topPlatformsFocusRequester.safeRequestFocus()) return true
        if (showContinueWatchingSection && filteredContinueWatching.isNotEmpty() && continueFocusRequester.safeRequestFocus()) {
            return true
        }
        if (placePlatformBarAfterContinue && hasTopPlatformsBar && topPlatformsFocusRequester.safeRequestFocus()) return true
        for (cat in preLiveTvCategories) {
            val rowItems = homeCategoryRows[cat]?.items.orEmpty()
            val firstReq = categoryFirstCardRequesters[cat]
            val seeAllReq = categorySeeAllRequesters[cat]
            if (rowItems.isNotEmpty() && firstReq?.safeRequestFocus() == true) return true
            if (seeAllReq?.safeRequestFocus() == true) return true
        }
        if (liveTvChannels.isNotEmpty() && liveTvFirstFocusRequester.safeRequestFocus()) return true
        for (cat in postLiveTvCategories) {
            val rowItems = homeCategoryRows[cat]?.items.orEmpty()
            val firstReq = categoryFirstCardRequesters[cat]
            val seeAllReq = categorySeeAllRequesters[cat]
            if (rowItems.isNotEmpty() && firstReq?.safeRequestFocus() == true) return true
            if (seeAllReq?.safeRequestFocus() == true) return true
        }
        return when {
            orderedPlatforms.isNotEmpty() && platformsChipFocusRequester.safeRequestFocus() -> true
            hasActiveProviderSection && providerFirstFocusRequester.safeRequestFocus() -> true
            else -> false
        }
    }

    fun restoreFocusToBottomOrContent(): Boolean {
        if (lastFocusedRequester != null && lastFocusedRequester!!.safeRequestFocus()) return true
        if (hasActiveProviderSection && providerFirstFocusRequester.safeRequestFocus()) return true
        if (!isHomePlatformLoading && homePlatformItems.isNotEmpty() && platformsPosterFocusRequester.safeRequestFocus()) return true
        if (orderedPlatforms.isNotEmpty() && platformsChipFocusRequester.safeRequestFocus()) return true
        if (liveTvChannels.isNotEmpty() && liveTvFirstFocusRequester.safeRequestFocus()) return true
        for (cat in orderedCategories.asReversed()) {
            val rowItems = homeCategoryRows[cat]?.items.orEmpty()
            val firstReq = categoryFirstCardRequesters[cat]
            val seeAllReq = categorySeeAllRequesters[cat]
            if (rowItems.isNotEmpty() && firstReq?.safeRequestFocus() == true) return true
            if (seeAllReq?.safeRequestFocus() == true) return true
        }
        if (showContinueWatchingSection && continueWatchingItems.isNotEmpty() && continueFocusRequester.safeRequestFocus()) return true
        return heroPlayFocusRequester.safeRequestFocus()
    }

    val focusFromTopAction by rememberUpdatedState(newValue = { focusContentFromTop() })
    val restoreFocusAction by rememberUpdatedState(newValue = { restoreFocusToBottomOrContent() })

    LaunchedEffect(Unit) {
        onRegisterRestoreFocusTop?.invoke { focusFromTopAction() }
        onRegisterRestoreFocus?.invoke { restoreFocusAction() }
    }

    // "Tümünü Gör" kapatıldığında odağı doğrudan ilgili kategori satırına geri döndür (scroll pozisyonunu koruyarak)
    LaunchedEffect(returnToCategory) {
        val cat = returnToCategory ?: return@LaunchedEffect
        if (isTv) {
            val seeAllReq = categorySeeAllRequesters[cat]
            val firstReq = categoryFirstCardRequesters[cat]
            repeat(8) { attempt ->
                delay(if (attempt == 0) 60L else 45L)
                if (seeAllReq?.safeRequestFocus() == true) {
                    lastFocusedRequester = seeAllReq
                    onItemFocused(seeAllReq)
                    onReturnToCategoryHandled()
                    return@LaunchedEffect
                }
                if (firstReq?.safeRequestFocus() == true) {
                    lastFocusedRequester = firstReq
                    onItemFocused(firstReq)
                    onReturnToCategoryHandled()
                    return@LaunchedEffect
                }
            }
        }
        onReturnToCategoryHandled()
    }

    var focusedSectionKey by remember { mutableStateOf<Any?>(null) }
    var isHeroFocused by remember { mutableStateOf(true) }
    var sectionScrollJob by remember { mutableStateOf<Job?>(null) }
    var focusTransitionJob by remember { mutableStateOf<Job?>(null) }
    var pendingFocusSectionKey by remember { mutableStateOf<Any?>(null) }

    @OptIn(ExperimentalFoundationApi::class)
    val parentBringIntoViewSpec = LocalBringIntoViewSpec.current
    val outerBringIntoViewSpec = remember(isTv, parentBringIntoViewSpec) {
        if (isTv) NoOpBringIntoViewSpec else parentBringIntoViewSpec
    }

    fun resolveSectionIndex(sectionIndex: Int, sectionKey: Any?): Int {
        if (sectionKey != null) {
            feedListState.layoutInfo.visibleItemsInfo.firstOrNull { it.key == sectionKey }?.index?.let { return it }
        }
        if (sectionIndex >= 0) return sectionIndex
        return when {
            sectionKey == "home_top_filter_chips" -> idxTopChips
            sectionKey == "home_platforms_bar" -> idxTopPlatforms
            sectionKey == "home_continue_watching" -> idxContinue
            sectionKey == "home_live_tv" -> idxLiveTv
            sectionKey == "home_active_provider_showcase" -> idxProvider
            (sectionKey as? String)?.startsWith("home_cat_") == true -> {
                val catName = sectionKey.removePrefix("home_cat_")
                val catIndex = orderedCategories.indexOfFirst { it.name == catName }
                if (catIndex >= 0) lazyIndexForCategory(catIndex) else -1
            }
            else -> -1
        }
    }

    fun snapSectionToTop(sectionIndex: Int, sectionKey: Any? = null) {
        if (!isTv) return
        // Programmatik yukarı/aşağı odak geçişi başka bir bölüme giderken mevcut satırın onFocusChanged olayı onu iptal etmesin
        if (focusTransitionJob?.isActive == true && pendingFocusSectionKey != null && pendingFocusSectionKey != sectionKey) {
            return
        }
        if (sectionKey != null) {
            focusedSectionKey = sectionKey
        }
        val fallbackIdx = resolveSectionIndex(sectionIndex, sectionKey)
        if (fallbackIdx < 0) return
        sectionScrollJob?.cancel()
        sectionScrollJob = scope.launch {
            withFrameNanos { }
            val realIndex = resolveSectionIndex(fallbackIdx, sectionKey)
            if (realIndex >= 0 && (feedListState.firstVisibleItemIndex != realIndex ||
                feedListState.firstVisibleItemScrollOffset != 0)
            ) {
                runCatching {
                    feedListState.animateScrollToItem(index = realIndex, scrollOffset = 0)
                }
            }
        }
    }

    fun focusHeroFromFeed(): Boolean {
        if (!isTv) return false
        isHeroFocused = true
        focusedSectionKey = null
        pendingFocusSectionKey = null
        lastFocusedRequester = heroPlayFocusRequester
        onItemFocused(heroPlayFocusRequester)
        focusTransitionJob?.cancel()
        sectionScrollJob?.cancel()
        focusTransitionJob = scope.launch {
            runCatching { feedListState.animateScrollToItem(index = 0, scrollOffset = 0) }
            withFrameNanos { }
            repeat(12) { attempt ->
                if (heroPlayFocusRequester.safeRequestFocus()) return@launch
                withFrameNanos { }
                delay(if (attempt == 0) 20L else 30L)
            }
        }
        return true
    }

    fun scrollAndFocusSection(
        targetIndex: Int,
        primaryRequester: FocusRequester,
        fallbackRequester: FocusRequester? = null,
        directionIsDown: Boolean = true,
        sectionKey: Any? = null,
        onFocusFailed: (() -> Boolean)? = null
    ): Boolean {
        if (!isTv) return false
        val resolvedTargetIndex = resolveSectionIndex(targetIndex, sectionKey)
        if (resolvedTargetIndex < 0) return false
        isHeroFocused = false
        if (sectionKey != null) {
            focusedSectionKey = sectionKey
        }
        val isTargetVisible = feedListState.layoutInfo.visibleItemsInfo.any {
            (sectionKey != null && it.key == sectionKey) || it.index == resolvedTargetIndex
        }
        if (primaryRequester.safeRequestFocus()) {
            focusTransitionJob?.cancel()
            pendingFocusSectionKey = null
            lastFocusedRequester = primaryRequester
            onItemFocused(primaryRequester)
            snapSectionToTop(resolvedTargetIndex, sectionKey)
            return true
        }
        if (isTargetVisible && fallbackRequester != null && fallbackRequester.safeRequestFocus()) {
            focusTransitionJob?.cancel()
            pendingFocusSectionKey = null
            lastFocusedRequester = fallbackRequester
            onItemFocused(fallbackRequester)
            snapSectionToTop(resolvedTargetIndex, sectionKey)
            return true
        }

        focusTransitionJob?.cancel()
        sectionScrollJob?.cancel()
        pendingFocusSectionKey = sectionKey
        focusTransitionJob = scope.launch {
            try {
                runCatching {
                    feedListState.animateScrollToItem(index = resolvedTargetIndex, scrollOffset = 0)
                }
                withFrameNanos { }
                repeat(12) { attempt ->
                    if (primaryRequester.safeRequestFocus()) {
                        lastFocusedRequester = primaryRequester
                        onItemFocused(primaryRequester)
                        pendingFocusSectionKey = null
                        val snappedIdx = resolveSectionIndex(resolvedTargetIndex, sectionKey)
                        if (snappedIdx >= 0 && (feedListState.firstVisibleItemIndex != snappedIdx ||
                            feedListState.firstVisibleItemScrollOffset != 0)
                        ) {
                            runCatching { feedListState.animateScrollToItem(index = snappedIdx, scrollOffset = 0) }
                        }
                        return@launch
                    }
                    if (fallbackRequester != null && fallbackRequester.safeRequestFocus()) {
                        lastFocusedRequester = fallbackRequester
                        onItemFocused(fallbackRequester)
                        pendingFocusSectionKey = null
                        val snappedIdx = resolveSectionIndex(resolvedTargetIndex, sectionKey)
                        if (snappedIdx >= 0 && (feedListState.firstVisibleItemIndex != snappedIdx ||
                            feedListState.firstVisibleItemScrollOffset != 0)
                        ) {
                            runCatching { feedListState.animateScrollToItem(index = snappedIdx, scrollOffset = 0) }
                        }
                        return@launch
                    }
                    withFrameNanos { }
                    delay(if (attempt == 0) 20L else 30L)
                }
                pendingFocusSectionKey = null
                if (onFocusFailed?.invoke() == true) {
                    return@launch
                }
                runCatching {
                    focusManager.moveFocus(if (directionIsDown) FocusDirection.Down else FocusDirection.Up)
                }
            } finally {
                if (pendingFocusSectionKey == sectionKey) {
                    pendingFocusSectionKey = null
                }
            }
        }
        return true
    }

    fun focusTopChipsRow(): Boolean = scrollAndFocusSection(
        targetIndex = idxTopChips,
        primaryRequester = topFilterChipsFocusRequester,
        directionIsDown = false,
        sectionKey = "home_top_filter_chips",
        onFocusFailed = { focusHeroFromFeed() }
    )

    fun focusSectionAboveCategories(): Boolean = when {
        placePlatformBarAfterContinue && hasTopPlatformsBar -> scrollAndFocusSection(
            targetIndex = idxTopPlatforms,
            primaryRequester = topPlatformsFocusRequester,
            directionIsDown = false,
            sectionKey = "home_platforms_bar",
            onFocusFailed = {
                if (showContinueWatchingSection && filteredContinueWatching.isNotEmpty()) {
                    scrollAndFocusSection(idxContinue, continueFocusRequester, directionIsDown = false, sectionKey = "home_continue_watching", onFocusFailed = { focusTopChipsRow() })
                } else {
                    focusTopChipsRow()
                }
            }
        )
        showContinueWatchingSection && filteredContinueWatching.isNotEmpty() -> scrollAndFocusSection(
            targetIndex = idxContinue,
            primaryRequester = continueFocusRequester,
            directionIsDown = false,
            sectionKey = "home_continue_watching",
            onFocusFailed = {
                if (!placePlatformBarAfterContinue && hasTopPlatformsBar) {
                    scrollAndFocusSection(idxTopPlatforms, topPlatformsFocusRequester, directionIsDown = false, sectionKey = "home_platforms_bar", onFocusFailed = { focusTopChipsRow() })
                } else {
                    focusTopChipsRow()
                }
            }
        )
        !placePlatformBarAfterContinue && hasTopPlatformsBar -> scrollAndFocusSection(
            targetIndex = idxTopPlatforms,
            primaryRequester = topPlatformsFocusRequester,
            directionIsDown = false,
            sectionKey = "home_platforms_bar",
            onFocusFailed = { focusTopChipsRow() }
        )
        isTv -> focusTopChipsRow()
        isTop10Drawn -> scrollAndFocusSection(idxHero, heroPlayFocusRequester, directionIsDown = false)
        else -> focusTopChipsRow()
    }

    fun focusCategoryRow(catIndex: Int, directionIsDown: Boolean): Boolean {
        val category = orderedCategories.getOrNull(catIndex) ?: return false
        val firstReq = categoryFirstCardRequesters[category] ?: return false
        val seeAllReq = categorySeeAllRequesters[category]
        val rowState = homeCategoryRows[category]
        val hasItems = rowState?.items?.isNotEmpty() == true
        val isLoadingEmpty = rowState?.isLoadingInitial == true && !hasItems
        val isTop10Row = category == HomeCategoryType.TOP_10_TR ||
            category.title.contains("Top 10", ignoreCase = true) ||
            category.title.contains("İlk 10", ignoreCase = true)

        fun stepNextSection(): Boolean {
            return if (directionIsDown) {
                if (catIndex + 1 == liveTvInsertAfterIndex) {
                    scrollAndFocusSection(idxLiveTv, liveTvFirstFocusRequester, liveTvSeeAllFocusRequester, directionIsDown = true, sectionKey = "home_live_tv")
                } else if (catIndex + 1 < orderedCategories.size) {
                    focusCategoryRow(catIndex + 1, directionIsDown = true)
                } else if (hasActiveProviderSection) {
                    scrollAndFocusSection(idxProvider, providerFirstFocusRequester, directionIsDown = true, sectionKey = "home_active_provider_showcase")
                } else {
                    onMoveDownToBottomBar?.invoke() ?: false
                }
            } else {
                if (catIndex == liveTvInsertAfterIndex) {
                    scrollAndFocusSection(
                        idxLiveTv,
                        liveTvFirstFocusRequester,
                        liveTvSeeAllFocusRequester,
                        directionIsDown = false,
                        sectionKey = "home_live_tv",
                        onFocusFailed = {
                            if (preLiveTvCategories.isNotEmpty()) focusCategoryRow(preLiveTvCategories.lastIndex, directionIsDown = false)
                            else focusSectionAboveCategories()
                        }
                    )
                } else if (catIndex == 0) {
                    focusSectionAboveCategories()
                } else {
                    focusCategoryRow(catIndex - 1, directionIsDown = false)
                }
            }
        }

        // Yükleniyor durumunda ve "Tümünü Gör" butonu da yoksa odaklanabilir öğe yoktur; bir sonraki satıra geç
        if (isLoadingEmpty && (isTop10Row || seeAllReq == null)) {
            return stepNextSection()
        }

        val catKey = "home_cat_${category.name}"
        val primary = when {
            isLoadingEmpty -> seeAllReq ?: firstReq
            else -> firstReq
        }
        val fallback = when {
            isLoadingEmpty -> firstReq
            !isTop10Row -> seeAllReq
            else -> null
        }
        return scrollAndFocusSection(
            targetIndex = lazyIndexForCategory(catIndex),
            primaryRequester = primary,
            fallbackRequester = fallback,
            directionIsDown = directionIsDown,
            sectionKey = catKey,
            onFocusFailed = { stepNextSection() }
        )
    }

    fun focusSectionBelowHeaderArea(): Boolean = when {
        preLiveTvCategories.isNotEmpty() -> focusCategoryRow(0, directionIsDown = true)
        else -> scrollAndFocusSection(
            targetIndex = idxLiveTv,
            primaryRequester = liveTvFirstFocusRequester,
            fallbackRequester = liveTvSeeAllFocusRequester,
            directionIsDown = true,
            sectionKey = "home_live_tv"
        )
    }

    val activeShelfItemFlow = remember { MutableStateFlow<ContentItem?>(null) }
    var debouncedShelfItem by remember { mutableStateOf<ContentItem?>(null) }
    LaunchedEffect(Unit) {
        @OptIn(FlowPreview::class)
        activeShelfItemFlow
            .debounce(if (isTv) 180L else 350L)
            .collectLatest { item -> debouncedShelfItem = item }
    }

    val homeTopFilterChips = remember(strings) {
        listOf(
            "Tümü" to strings.all,
            "Filmler" to strings.filterMovies,
            "Diziler" to strings.filterSeries,
            "Canlı TV" to strings.navLiveTv
        )
    }

    Column(modifier = Modifier.fillMaxSize()) {
        if (isTv) {
            TvCinematicHeroArea(
                heroItems = filteredHeroItems,
                isHeroFocused = isHeroFocused,
                focusedPreviewItem = debouncedShelfItem ?: filteredHeroItems.firstOrNull()?.toContentItem(),
                onPlayHeroNow = onPlayHeroNow,
                onOpenHeroDetails = onOpenHeroDetails,
                heroPlayFocusRequester = heroPlayFocusRequester,
                onFocusChange = { isHeroFocused = it },
                onMoveUp = onMoveUpToTopBar,
                onMoveDown = {
                    isHeroFocused = false
                    scrollAndFocusSection(
                        targetIndex = idxTopChips,
                        primaryRequester = topFilterChipsFocusRequester,
                        fallbackRequester = if (hasTopPlatformsBar && !placePlatformBarAfterContinue) topPlatformsFocusRequester else continueFocusRequester,
                        directionIsDown = true,
                        sectionKey = "home_top_filter_chips"
                    )
                },
                onMoveLeft = onMoveLeftToSideRail
            )
        }

        @OptIn(ExperimentalFoundationApi::class)
        CompositionLocalProvider(
            LocalBringIntoViewSpec provides outerBringIntoViewSpec
        ) {
            LazyColumn(
                state = feedListState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clipToBounds(),
                contentPadding = PaddingValues(
                    top = if (isTv) 0.dp else 4.dp,
                    bottom = if (isTv) 240.dp else 12.dp
                )
            ) {
            // 0A. Üst GlassChip Filtre Satırı (Tümü / Filmler / Diziler / Canlı TV)
            item(key = "home_top_filter_chips") {
                GlassTopFilterChipsRow(
                    chips = homeTopFilterChips,
                    selectedKey = activeHomeFilter,
                    onSelect = { chipKey ->
                        when (chipKey) {
                            "Canlı TV" -> onOpenLiveTvTab()
                            else -> onSelectHomeFilter(chipKey)
                        }
                    },
                    isTv = isTv,
                    firstChipFocusRequester = topFilterChipsFocusRequester,
                    onAnyFocusChanged = { focused ->
                        if (isTv && focused) {
                            isHeroFocused = false
                            focusedSectionKey = "home_top_filter_chips"
                            snapSectionToTop(idxTopChips, "home_top_filter_chips")
                        }
                    },
                    onMoveUp = {
                        if (isTv) focusHeroFromFeed() else (onMoveUpToTopBar?.invoke() ?: false)
                    },
                    onMoveDown = {
                        when {
                                !placePlatformBarAfterContinue && hasTopPlatformsBar -> scrollAndFocusSection(
                                    targetIndex = idxTopPlatforms,
                                    primaryRequester = topPlatformsFocusRequester,
                                    directionIsDown = true,
                                    sectionKey = "home_platforms_bar"
                                )
                                showContinueWatchingSection && filteredContinueWatching.isNotEmpty() -> scrollAndFocusSection(
                                    targetIndex = idxContinue,
                                    primaryRequester = continueFocusRequester,
                                    directionIsDown = true,
                                    sectionKey = "home_continue_watching"
                                )
                                placePlatformBarAfterContinue && hasTopPlatformsBar -> scrollAndFocusSection(
                                    targetIndex = idxTopPlatforms,
                                    primaryRequester = topPlatformsFocusRequester,
                                    directionIsDown = true,
                                    sectionKey = "home_platforms_bar"
                                )
                                preLiveTvCategories.isNotEmpty() -> focusCategoryRow(0, directionIsDown = true)
                                else -> scrollAndFocusSection(
                                    targetIndex = idxLiveTv,
                                    primaryRequester = liveTvFirstFocusRequester,
                                    fallbackRequester = liveTvSeeAllFocusRequester,
                                    directionIsDown = true,
                                    sectionKey = "home_live_tv"
                                )
                            }
                    },
                    onMoveLeftToSideRail = onMoveLeftToSideRail
                )
            }

            // 1. Trend Film Kart Şeridi (Hero)
            if (!isTv && isTop10Drawn) {
                item(key = "home_hero_carousel") {
                    HeroMovieCarousel(
                        items = filteredHeroItems,
                        savedKeySet = savedKeySet,
                        onPlayNow = onPlayHeroNow,
                        onOpenDetails = onOpenHeroDetails,
                        onToggleSave = onToggleSaveHero,
                        playButtonFocusRequester = heroPlayFocusRequester,
                        onMoveUpFromActions = {
                            scrollAndFocusSection(idxTopChips, topFilterChipsFocusRequester, directionIsDown = false, sectionKey = "home_top_filter_chips")
                            true
                        },
                        onMoveDownFromActions = {
                            when {
                                hasTopPlatformsBar && !placePlatformBarAfterContinue -> scrollAndFocusSection(idxTopPlatforms, topPlatformsFocusRequester, directionIsDown = true, sectionKey = "home_platforms_bar")
                                showContinueWatchingSection && filteredContinueWatching.isNotEmpty() -> scrollAndFocusSection(idxContinue, continueFocusRequester, directionIsDown = true, sectionKey = "home_continue_watching")
                                hasTopPlatformsBar && placePlatformBarAfterContinue -> scrollAndFocusSection(idxTopPlatforms, topPlatformsFocusRequester, directionIsDown = true, sectionKey = "home_platforms_bar")
                                preLiveTvCategories.isNotEmpty() -> focusCategoryRow(0, directionIsDown = true)
                                else -> scrollAndFocusSection(idxLiveTv, liveTvFirstFocusRequester, liveTvSeeAllFocusRequester, directionIsDown = true, sectionKey = "home_live_tv")
                            }
                        },
                        onMoveLeftToSideRail = onMoveLeftToSideRail
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                }
            }

            // 1B. Yuvarlak Platform Logoları (Eğer Top10 çiziliyorsa veya ContinueWatching yoksa)
            if (hasTopPlatformsBar && !placePlatformBarAfterContinue) {
                item(key = "home_platforms_bar") {
                    CircularReorderablePlatformBar(
                        platforms = orderedPlatforms,
                        selectedPlatformId = selectedHomePlatform?.id,
                        isTv = isTv,
                        onSelectPlatform = onOpenPlatformFromTopBar,
                        onMovePlatform = onMovePlatform,
                        onCommitPlatformOrder = onCommitPlatformOrder,
                        firstItemFocusRequester = topPlatformsFocusRequester,
                        onAnyFocusChanged = { focused ->
                            if (isTv && focused) {
                                isHeroFocused = false
                                focusedSectionKey = "home_platforms_bar"
                                snapSectionToTop(idxTopPlatforms, "home_platforms_bar")
                            }
                        },
                        onMoveUp = {
                            if (isTop10Drawn && !isTv) {
                                heroPlayFocusRequester.safeRequestFocus()
                                true
                            } else {
                                scrollAndFocusSection(
                                    targetIndex = idxTopChips,
                                    primaryRequester = topFilterChipsFocusRequester,
                                    directionIsDown = false,
                                    sectionKey = "home_top_filter_chips"
                                )
                            }
                        },
                        onMoveDown = {
                            when {
                                showContinueWatchingSection && filteredContinueWatching.isNotEmpty() -> scrollAndFocusSection(
                                    targetIndex = idxContinue,
                                    primaryRequester = continueFocusRequester,
                                    directionIsDown = true,
                                    sectionKey = "home_continue_watching"
                                )
                                preLiveTvCategories.isNotEmpty() -> focusCategoryRow(0, directionIsDown = true)
                                else -> scrollAndFocusSection(
                                    targetIndex = idxLiveTv,
                                    primaryRequester = liveTvFirstFocusRequester,
                                    fallbackRequester = liveTvSeeAllFocusRequester,
                                    directionIsDown = true,
                                    sectionKey = "home_live_tv"
                                )
                            }
                        },
                        onMoveLeftToSideRail = onMoveLeftToSideRail
                    )
                    Spacer(modifier = Modifier.height(if (isTv) 4.dp else 6.dp))
                }
            }

        // 2. İzlemeye Devam Et Videoları (TV'de boşken yer tutucu kutu gizlenir)
        if (showContinueWatchingSection) {
            item(key = "home_continue_watching") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .onFocusChanged { state ->
                            if (isTv && state.hasFocus) {
                                isHeroFocused = false
                                focusedSectionKey = "home_continue_watching"
                                snapSectionToTop(idxContinue, "home_continue_watching")
                            }
                        }
                        .onPreviewKeyEvent { ev ->
                            if (isTv && ev.type == KeyEventType.KeyDown) {
                                when (ev.key) {
                                    Key.DirectionUp -> {
                                        if (hasTopPlatformsBar && !placePlatformBarAfterContinue) {
                                            scrollAndFocusSection(
                                                targetIndex = idxTopPlatforms,
                                                primaryRequester = topPlatformsFocusRequester,
                                                directionIsDown = false,
                                                sectionKey = "home_platforms_bar"
                                            )
                                        } else if (!isTv && isTop10Drawn) {
                                            heroPlayFocusRequester.safeRequestFocus()
                                            true
                                        } else {
                                            focusTopChipsRow()
                                        }
                                    }
                                    Key.DirectionDown -> {
                                        if (hasTopPlatformsBar && placePlatformBarAfterContinue) {
                                            scrollAndFocusSection(
                                                targetIndex = idxTopPlatforms,
                                                primaryRequester = topPlatformsFocusRequester,
                                                directionIsDown = true,
                                                sectionKey = "home_platforms_bar"
                                            )
                                        } else {
                                            focusSectionBelowHeaderArea()
                                        }
                                    }
                                    else -> false
                                }
                            } else {
                                false
                            }
                        }
                ) {
                    HomeSectionHeader(
                        title = "İzlemeye Devam Et",
                        trailingLabel = if (filteredContinueWatching.isNotEmpty()) "${filteredContinueWatching.size} içerik" else null,
                        onSeeAll = null
                    )
                    if (filteredContinueWatching.isEmpty()) {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.PlayArrow,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Yarım bıraktığınız film ve diziler burada görünür.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    } else {
                        val continueRowState = rememberLazyListState()
                        @OptIn(ExperimentalFoundationApi::class)
                        CompositionLocalProvider(
                            LocalBringIntoViewSpec provides parentBringIntoViewSpec
                        ) {
                            LazyRow(
                                state = continueRowState,
                                contentPadding = PaddingValues(
                                    horizontal = 16.dp,
                                    vertical = if (isTv) 10.dp else 12.dp
                                ),
                                horizontalArrangement = Arrangement.spacedBy(if (isTv) 10.dp else 12.dp)
                            ) {
                                itemsIndexed(
                                    filteredContinueWatching,
                                    key = { idx, it -> "home_cw_${idx}_${it.contentKey}_${it.episodeKey}" }
                                ) { idx, progress ->
                                    val previewContentItem = remember(progress) {
                                        ContentItem(
                                            id = "cw_${progress.contentKey}",
                                            title = progress.title,
                                            posterUrl = progress.posterUrl,
                                            backdropUrl = progress.backdropUrl.ifBlank { progress.posterUrl },
                                            detailUrl = progress.contentDetailUrl,
                                            category = progress.category.ifBlank { if (progress.isSeries) "Dizi" else "Film" },
                                            year = progress.year
                                        )
                                    }
                                    ContinueWatchingCard(
                                        progress = progress,
                                        onClick = { onResumeWatchProgress(progress) },
                                        onRemove = { onRemoveContinueWatching(progress) },
                                        modifier = Modifier
                                            .stackedDeckScrollEffect(continueRowState, idx)
                                            .onFocusChanged { state ->
                                                if (state.hasFocus) {
                                                    activeShelfItemFlow.value = previewContentItem
                                                }
                                            }
                                            .then(
                                                if (idx == 0) {
                                                    Modifier
                                                        .focusRequester(continueFocusRequester)
                                                        .onFocusChanged { state ->
                                                            if (state.hasFocus) {
                                                                lastFocusedRequester = continueFocusRequester
                                                                onItemFocused(continueFocusRequester)
                                                                activeShelfItemFlow.value = previewContentItem
                                                            }
                                                        }
                                                        .then(
                                                            if (onMoveLeftToSideRail != null) {
                                                                Modifier.onPreviewKeyEvent { ev ->
                                                                    if (ev.type == KeyEventType.KeyDown && ev.key == Key.DirectionLeft) {
                                                                        onMoveLeftToSideRail()
                                                                    } else {
                                                                        false
                                                                    }
                                                                }
                                                            } else {
                                                                Modifier
                                                            }
                                                        )
                                                } else {
                                                    Modifier
                                                }
                                            )
                                    )
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(if (isTv) 2.dp else 8.dp))
                }
            }
        }

        // 2B. Yuvarlak Platform Logoları (İzlemeye Devam Et bölümünün hemen altında)
        if (hasTopPlatformsBar && placePlatformBarAfterContinue) {
            item(key = "home_platforms_bar") {
                CircularReorderablePlatformBar(
                    platforms = orderedPlatforms,
                    selectedPlatformId = selectedHomePlatform?.id,
                    isTv = isTv,
                    onSelectPlatform = onOpenPlatformFromTopBar,
                    onMovePlatform = onMovePlatform,
                    onCommitPlatformOrder = onCommitPlatformOrder,
                    firstItemFocusRequester = topPlatformsFocusRequester,
                    onAnyFocusChanged = { focused ->
                        if (isTv && focused) {
                            isHeroFocused = false
                            focusedSectionKey = "home_platforms_bar"
                            snapSectionToTop(idxTopPlatforms, "home_platforms_bar")
                        }
                    },
                    onMoveUp = {
                        when {
                            showContinueWatchingSection && filteredContinueWatching.isNotEmpty() -> scrollAndFocusSection(
                                targetIndex = idxContinue,
                                primaryRequester = continueFocusRequester,
                                directionIsDown = false,
                                sectionKey = "home_continue_watching",
                                onFocusFailed = { focusTopChipsRow() }
                            )
                            !isTv && isTop10Drawn -> {
                                heroPlayFocusRequester.safeRequestFocus()
                                true
                            }
                            else -> focusTopChipsRow()
                        }
                    },
                    onMoveDown = { focusSectionBelowHeaderArea() },
                    onMoveLeftToSideRail = onMoveLeftToSideRail
                )
                Spacer(modifier = Modifier.height(if (isTv) 4.dp else 6.dp))
            }
        }

        // 3..16. 14 Ana Sayfa Keşif ve Bana Özel Kategorisi (Tembel yükleme + sonsuz yatay sayfalama + Tümünü Gör)
        val renderCategoryRow: (Int, HomeCategoryType) -> Unit = { catIndex, category ->
            val sectionIndex = lazyIndexForCategory(catIndex)
            item(key = "home_cat_${category.name}") {
                val rowState = homeCategoryRows[category] ?: HomeCategoryRowState(category = category)
                val firstCardRequester = categoryFirstCardRequesters.getValue(category)
                val seeAllRequester = categorySeeAllRequesters.getValue(category)
                val rowListState = rememberLazyListState()

                LaunchedEffect(category) {
                    onEnsureCategoryLoaded(category)
                }

                // Yatay kaydırmada sona yaklaşıldığında otomatik sonraki sayfayı yükle
                LaunchedEffect(rowListState, rowState.items.size, rowState.hasMore, rowState.isLoadingMore, rowState.isLoadingInitial) {
                    snapshotFlow {
                        val lastVisible = rowListState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1
                        val total = rowListState.layoutInfo.totalItemsCount
                        lastVisible to total
                    }.distinctUntilChanged().collect { (lastVisible, total) ->
                        if (total > 0 && lastVisible >= total - 4 && rowState.hasMore && !rowState.isLoadingMore && !rowState.isLoadingInitial) {
                            onLoadMoreCategory(category)
                        }
                    }
                }

                LaunchedEffect(rowListState, rowState.items.size) {
                    snapshotFlow {
                        val visible = rowListState.layoutInfo.visibleItemsInfo
                        val firstIdx = visible.firstOrNull()?.index ?: 0
                        val lastIdx = visible.lastOrNull()?.index ?: -1
                        firstIdx to lastIdx
                    }.distinctUntilChanged().collect { (firstIdx, lastIdx) ->
                        val items = rowState.items
                        if (items.isNotEmpty() && lastIdx >= firstIdx) {
                            val start = firstIdx.coerceAtLeast(0)
                            val end = (lastIdx + 3).coerceAtMost(items.lastIndex)
                            if (start <= end) {
                                onEnrichVisibleItems(items.subList(start, end + 1))
                            }
                        }
                    }
                }

                val moveUpFromCategory: () -> Boolean = {
                    if (catIndex == liveTvInsertAfterIndex) {
                        scrollAndFocusSection(
                            idxLiveTv,
                            liveTvFirstFocusRequester,
                            liveTvSeeAllFocusRequester,
                            directionIsDown = false,
                            sectionKey = "home_live_tv",
                            onFocusFailed = {
                                if (preLiveTvCategories.isNotEmpty()) {
                                    focusCategoryRow(preLiveTvCategories.lastIndex, directionIsDown = false)
                                } else {
                                    focusSectionAboveCategories()
                                }
                            }
                        )
                    } else if (catIndex == 0) {
                        focusSectionAboveCategories()
                    } else {
                        focusCategoryRow(catIndex - 1, directionIsDown = false)
                    }
                }

                val moveDownFromCategory: () -> Boolean = {
                    if (catIndex + 1 == liveTvInsertAfterIndex) {
                        scrollAndFocusSection(
                            idxLiveTv,
                            liveTvFirstFocusRequester,
                            liveTvSeeAllFocusRequester,
                            directionIsDown = true,
                            sectionKey = "home_live_tv"
                        )
                    } else if (catIndex + 1 < orderedCategories.size) {
                        focusCategoryRow(catIndex + 1, directionIsDown = true)
                    } else if (hasActiveProviderSection) {
                        scrollAndFocusSection(
                            idxProvider,
                            providerFirstFocusRequester,
                            directionIsDown = true,
                            sectionKey = "home_active_provider_showcase"
                        )
                    } else {
                        onMoveDownToBottomBar?.invoke() ?: false
                    }
                }

                val isTop10Row = category == HomeCategoryType.TOP_10_TR ||
                    category.title.contains("Top 10", ignoreCase = true) ||
                    category.title.contains("İlk 10", ignoreCase = true)

                val catKey = "home_cat_${category.name}"
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .onFocusChanged { state ->
                            if (isTv && state.hasFocus) {
                                isHeroFocused = false
                                focusedSectionKey = catKey
                                snapSectionToTop(sectionIndex, catKey)
                            }
                        }
                ) {
                    HomeSectionHeader(
                        title = category.title,
                        trailingLabel = if (isTop10Row) null else "Tümünü Gör",
                        onSeeAll = if (isTop10Row) null else { { onOpenCategorySeeAll(category) } },
                        seeAllFocusRequester = seeAllRequester,
                        onMoveUp = moveUpFromCategory,
                        onMoveDown = {
                            if (rowState.items.isNotEmpty()) {
                                if (firstCardRequester.safeRequestFocus()) {
                                    lastFocusedRequester = firstCardRequester
                                    onItemFocused(firstCardRequester)
                                    true
                                } else {
                                    moveDownFromCategory()
                                }
                            } else {
                                moveDownFromCategory()
                            }
                        }
                    )

                    when {
                        rowState.isLoadingInitial && rowState.items.isEmpty() -> {
                            HomeRowLoadingPlaceholder()
                        }
                        rowState.items.isEmpty() -> {
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 6.dp)
                                    .focusRequester(firstCardRequester)
                                    .onPreviewKeyEvent { ev ->
                                        if (isTv && ev.type == KeyEventType.KeyDown) {
                                            when (ev.key) {
                                                Key.DirectionUp -> moveUpFromCategory()
                                                Key.DirectionDown -> moveDownFromCategory()
                                                Key.DirectionLeft -> onMoveLeftToSideRail?.invoke() ?: false
                                                else -> false
                                            }
                                        } else {
                                            false
                                        }
                                    }
                                    .tvFocusHighlight(shape = RoundedCornerShape(14.dp), scaleOnFocus = 1.01f)
                                    .clickable { onEnsureCategoryLoaded(category) },
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = rowState.errorMessage ?: "İçerikler yüklenemedi. Yenilemek için dokunun.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Icon(
                                        imageVector = Icons.Default.Refresh,
                                        contentDescription = "Yenile",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                        else -> {
                            @OptIn(ExperimentalFoundationApi::class)
                            CompositionLocalProvider(
                                LocalBringIntoViewSpec provides parentBringIntoViewSpec
                            ) {
                                LazyRow(
                                    state = rowListState,
                                    contentPadding = PaddingValues(
                                        horizontal = 16.dp,
                                        vertical = if (isTv) 10.dp else 12.dp
                                    ),
                                    horizontalArrangement = Arrangement.spacedBy(if (isTv) 10.dp else 12.dp),
                                    modifier = Modifier.onPreviewKeyEvent { ev ->
                                        if (isTv && ev.type == KeyEventType.KeyDown) {
                                            when (ev.key) {
                                                Key.DirectionUp -> moveUpFromCategory()
                                                Key.DirectionDown -> moveDownFromCategory()
                                                else -> false
                                            }
                                        } else {
                                            false
                                        }
                                    }
                                ) {
                                    itemsIndexed(
                                        if (isTop10Row) rowState.items.take(10) else rowState.items,
                                        key = { idx, it -> "hcat_${category.name}_${idx}_${it.id}_${it.detailUrl}" }
                                    ) { idx, item ->
                                        val isFav = WatchProgressHelper.extractContentKey(item.detailUrl) in favoriteKeySet

                                        val focusModifier = Modifier.onFocusChanged { state ->
                                            if (state.hasFocus) {
                                                activeShelfItemFlow.value = item
                                            }
                                        }

                                        if (isTop10Row && idx < 10) {
                                            Top10PosterCard(
                                                rank = idx + 1,
                                                contentItem = item,
                                                isFavorite = isFav,
                                                onClick = { onContentItemSelected(item) },
                                                onToggleFavorite = { onToggleFavorite(item) },
                                                onDismiss = { onDismissHomeItem(item) },
                                                modifier = Modifier
                                                    .stackedDeckScrollEffect(rowListState, idx)
                                                    .then(focusModifier)
                                                    .then(
                                                        if (idx == 0) {
                                                            Modifier
                                                                .focusRequester(firstCardRequester)
                                                                .onFocusChanged { state ->
                                                                    if (state.hasFocus) {
                                                                        lastFocusedRequester = firstCardRequester
                                                                        onItemFocused(firstCardRequester)
                                                                        activeShelfItemFlow.value = item
                                                                    }
                                                                }
                                                                .then(
                                                                    if (onMoveLeftToSideRail != null) {
                                                                        Modifier.onPreviewKeyEvent { ev ->
                                                                            if (ev.type == KeyEventType.KeyDown && ev.key == Key.DirectionLeft) {
                                                                                onMoveLeftToSideRail()
                                                                            } else {
                                                                                false
                                                                            }
                                                                        }
                                                                    } else {
                                                                        Modifier
                                                                    }
                                                                )
                                                        } else Modifier
                                                    )
                                            )
                                        } else {
                                            FalconPosterCard(
                                                contentItem = item,
                                                isFavorite = isFav,
                                                onClick = { onContentItemSelected(item) },
                                                onToggleFavorite = { onToggleFavorite(item) },
                                                onDismiss = { onDismissHomeItem(item) },
                                                compact = isTv,
                                                badgeText = if (category == HomeCategoryType.NEW_RELEASES) "YENİ" else null,
                                                isGoldenBadge = category == HomeCategoryType.HIGH_RATED_8_PLUS,
                                                modifier = Modifier
                                                    .width(if (isTv) 96.dp else 115.dp)
                                                    .stackedDeckScrollEffect(rowListState, idx)
                                                    .then(focusModifier)
                                                    .then(
                                                        if (idx == 0) {
                                                            Modifier
                                                                .focusRequester(firstCardRequester)
                                                                .onFocusChanged { state ->
                                                                    if (state.hasFocus) {
                                                                        lastFocusedRequester = firstCardRequester
                                                                        onItemFocused(firstCardRequester)
                                                                        activeShelfItemFlow.value = item
                                                                    }
                                                                }
                                                                .then(
                                                                    if (onMoveLeftToSideRail != null) {
                                                                        Modifier.onPreviewKeyEvent { ev ->
                                                                            if (ev.type == KeyEventType.KeyDown && ev.key == Key.DirectionLeft) {
                                                                                onMoveLeftToSideRail()
                                                                            } else {
                                                                                false
                                                                            }
                                                                        }
                                                                    } else {
                                                                        Modifier
                                                                    }
                                                                )
                                                        } else Modifier
                                                    )
                                            )
                                        }
                                    }

                                    if (rowState.isLoadingMore) {
                                        item(key = "hcat_loading_${category.name}") {
                                            Box(
                                                modifier = Modifier
                                                    .width(72.dp)
                                                    .height(if (isTv) 144.dp else 172.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                CircularProgressIndicator(
                                                    color = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(22.dp),
                                                    strokeWidth = 2.dp
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(if (isTv) 2.dp else 6.dp))
                }
            }
        }

        preLiveTvCategories.forEachIndexed { idx, category -> renderCategoryRow(idx, category) }

        // 18. Başlıca TV Kanalları (Canlı TV ile aynı sırada öncelikle favori kanallar)
        item(key = "home_live_tv") {
            val orderedLiveChannels = remember(liveTvChannels, favoriteKeySet) {
                DiscoveryCatalogs.orderLiveTvChannelsFavoritesFirst(
                    channels = liveTvChannels,
                    favoriteKeySet = favoriteKeySet
                )
            }
            val favoriteLiveCount = remember(orderedLiveChannels, favoriteKeySet) {
                orderedLiveChannels.count {
                    DiscoveryCatalogs.liveTvFavoriteKey(it.streamUrl) in favoriteKeySet
                }
            }
            val showcaseLiveChannels = remember(orderedLiveChannels, favoriteLiveCount) {
                val maxVisible = maxOf(18, favoriteLiveCount).coerceAtMost(48)
                orderedLiveChannels.take(maxVisible)
            }
            val liveTvRowState = rememberLazyListState()
            val topChannelId = showcaseLiveChannels.firstOrNull()?.id
            LaunchedEffect(topChannelId, favoriteLiveCount) {
                if (showcaseLiveChannels.isNotEmpty() &&
                    (liveTvRowState.firstVisibleItemIndex > 0 || liveTvRowState.firstVisibleItemScrollOffset > 0)
                ) {
                    liveTvRowState.scrollToItem(0)
                }
            }

            val moveUpFromLiveTv: () -> Boolean = {
                if (preLiveTvCategories.isNotEmpty()) {
                    focusCategoryRow(preLiveTvCategories.lastIndex, directionIsDown = false)
                } else {
                    focusSectionAboveCategories()
                }
            }
            val moveDownFromLiveTv: () -> Boolean = {
                when {
                    postLiveTvCategories.isNotEmpty() -> focusCategoryRow(liveTvInsertAfterIndex, directionIsDown = true)
                    hasActiveProviderSection -> scrollAndFocusSection(
                        idxProvider,
                        providerFirstFocusRequester,
                        directionIsDown = true,
                        sectionKey = "home_active_provider_showcase"
                    )
                    else -> onMoveDownToBottomBar?.invoke() ?: false
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .onFocusChanged { state ->
                        if (isTv && state.hasFocus) {
                            isHeroFocused = false
                            focusedSectionKey = "home_live_tv"
                            snapSectionToTop(idxLiveTv, "home_live_tv")
                        }
                    }
            ) {
                HomeSectionHeader(
                    title = "Başlıca TV Kanalları",
                    trailingLabel = if (favoriteLiveCount > 0) "$favoriteLiveCount favori" else null,
                    onSeeAll = onOpenLiveTvTab,
                    seeAllFocusRequester = liveTvSeeAllFocusRequester,
                    onMoveUp = moveUpFromLiveTv,
                    onMoveDown = {
                        if (showcaseLiveChannels.isNotEmpty()) {
                            liveTvFirstFocusRequester.safeRequestFocus()
                            true
                        } else {
                            moveDownFromLiveTv()
                        }
                    }
                )
                @OptIn(ExperimentalFoundationApi::class)
                CompositionLocalProvider(
                    LocalBringIntoViewSpec provides parentBringIntoViewSpec
                ) {
                    LazyRow(
                        state = liveTvRowState,
                        contentPadding = PaddingValues(
                            horizontal = 16.dp,
                            vertical = if (isTv) 10.dp else 12.dp
                        ),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.onPreviewKeyEvent { ev ->
                            if (isTv && ev.type == KeyEventType.KeyDown) {
                                when (ev.key) {
                                    Key.DirectionUp -> moveUpFromLiveTv()
                                    Key.DirectionDown -> moveDownFromLiveTv()
                                    else -> false
                                }
                            } else {
                                false
                            }
                        }
                    ) {
                        itemsIndexed(
                            showcaseLiveChannels,
                            key = { idx, ch -> "htv_${idx}_${ch.id}" }
                        ) { idx, channel ->
                            val isFav = DiscoveryCatalogs.liveTvFavoriteKey(channel.streamUrl) in favoriteKeySet
                            val channelEpg = liveTvEpgMap[DiscoveryCatalogs.liveTvChannelStableKey(channel)]
                            HomeLiveTvMiniCard(
                                channel = channel,
                                isFavorite = isFav,
                                epgInfo = channelEpg,
                                onClick = { onPlayLiveTvChannel(channel) },
                                modifier = Modifier
                                    .stackedDeckScrollEffect(liveTvRowState, idx)
                                    .then(
                                        if (idx == 0) {
                                            Modifier
                                                .focusRequester(liveTvFirstFocusRequester)
                                                .then(
                                                    if (onMoveLeftToSideRail != null) {
                                                        Modifier.onPreviewKeyEvent { ev ->
                                                            if (ev.type == KeyEventType.KeyDown && ev.key == Key.DirectionLeft) {
                                                                onMoveLeftToSideRail()
                                                            } else {
                                                                false
                                                            }
                                                        }
                                                    } else {
                                                        Modifier
                                                    }
                                                )
                                        } else {
                                            Modifier
                                        }
                                    )
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(if (isTv) 2.dp else 10.dp))
            }
        }

        postLiveTvCategories.forEachIndexed { offset, category -> renderCategoryRow(liveTvInsertAfterIndex + offset, category) }

        // 19. Aktif Site Kaynağı Vitrini (varsa)
        if (hasActiveProviderSection && activeProvider != null) {
            item(key = "home_active_provider_showcase") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .onFocusChanged { state ->
                            if (isTv && state.hasFocus) {
                                isHeroFocused = false
                                focusedSectionKey = "home_active_provider_showcase"
                                snapSectionToTop(idxProvider, "home_active_provider_showcase")
                            }
                        }
                ) {
                    HomeSectionHeader(
                        title = "Kaynak: ${activeProvider.name}",
                        trailingLabel = "Değiştir",
                        onSeeAll = onOpenProviderManager,
                        onMoveUp = {
                            if (postLiveTvCategories.isNotEmpty()) {
                                focusCategoryRow(orderedCategories.lastIndex, directionIsDown = false)
                            } else {
                                scrollAndFocusSection(
                                    idxLiveTv,
                                    liveTvFirstFocusRequester,
                                    liveTvSeeAllFocusRequester,
                                    directionIsDown = false,
                                    sectionKey = "home_live_tv"
                                )
                            }
                        },
                        onMoveDown = {
                            providerFirstFocusRequester.safeRequestFocus()
                        }
                    )
                    val distinctProviderItems = remember(providerCatalogItems) {
                        providerCatalogItems
                            .distinctBy { it.detailUrl.trim().lowercase().ifBlank { it.title } }
                            .take(16)
                    }
                    val providerRowState = rememberLazyListState()
                    @OptIn(ExperimentalFoundationApi::class)
                    CompositionLocalProvider(
                        LocalBringIntoViewSpec provides parentBringIntoViewSpec
                    ) {
                        LazyRow(
                            state = providerRowState,
                            contentPadding = PaddingValues(
                                horizontal = 16.dp,
                                vertical = if (isTv) 10.dp else 12.dp
                            ),
                            horizontalArrangement = Arrangement.spacedBy(if (isTv) 10.dp else 12.dp),
                            modifier = Modifier.onPreviewKeyEvent { ev ->
                                if (isTv && ev.type == KeyEventType.KeyDown) {
                                    when (ev.key) {
                                        Key.DirectionUp -> if (postLiveTvCategories.isNotEmpty()) {
                                            focusCategoryRow(orderedCategories.lastIndex, directionIsDown = false)
                                        } else {
                                            scrollAndFocusSection(
                                                idxLiveTv,
                                                liveTvFirstFocusRequester,
                                                liveTvSeeAllFocusRequester,
                                                directionIsDown = false,
                                                sectionKey = "home_live_tv"
                                            )
                                        }
                                        Key.DirectionDown -> onMoveDownToBottomBar?.invoke() ?: false
                                        else -> false
                                    }
                                } else {
                                    false
                                }
                            }
                        ) {
                            itemsIndexed(
                                distinctProviderItems,
                                key = { idx, it -> "hsrc_${idx}_${it.detailUrl}_${it.title}" }
                            ) { idx, item ->
                                val isFav = WatchProgressHelper.extractContentKey(item.detailUrl) in favoriteKeySet
                                FalconPosterCard(
                                    contentItem = item,
                                    isFavorite = isFav,
                                    onClick = { onContentItemSelected(item) },
                                    onToggleFavorite = { onToggleFavorite(item) },
                                    compact = isTv,
                                    modifier = Modifier
                                        .width(if (isTv) 96.dp else 115.dp)
                                        .stackedDeckScrollEffect(providerRowState, idx)
                                        .onFocusChanged { state ->
                                            if (state.hasFocus) {
                                                activeShelfItemFlow.value = item
                                            }
                                        }
                                        .then(
                                            if (idx == 0) {
                                                Modifier
                                                    .focusRequester(providerFirstFocusRequester)
                                                    .then(
                                                        if (onMoveLeftToSideRail != null) {
                                                            Modifier.onPreviewKeyEvent { ev ->
                                                                if (ev.type == KeyEventType.KeyDown && ev.key == Key.DirectionLeft) {
                                                                    onMoveLeftToSideRail()
                                                                } else {
                                                                    false
                                                                }
                                                            }
                                                        } else {
                                                            Modifier
                                                        }
                                                    )
                                            } else {
                                                Modifier
                                            }
                                        )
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

/**
 * Ana Sayfa 14 kategorisinden biri için "Tümünü Gör" dikey poster ızgarası.
 * TV/Fire TV kumandasında BACK ile kapandığında yalnızca bu ızgarayı kapatır.
 */
@Composable
fun HomeCategorySeeAllGrid(
    category: HomeCategoryType,
    rowState: HomeCategoryRowState,
    favoriteKeySet: Set<String>,
    onClose: () -> Unit,
    onRetry: () -> Unit,
    onEnsureLoaded: () -> Unit = onRetry,
    onLoadMore: () -> Unit,
    onContentItemSelected: (ContentItem) -> Unit,
    onToggleFavorite: (ContentItem) -> Unit,
    onDismissHomeItem: (ContentItem) -> Unit,
    onEnrichVisibleItems: (List<ContentItem>) -> Unit = {},
    gridState: LazyGridState = rememberLazyGridState(),
    contentEntryFocusRequester: FocusRequester = remember { FocusRequester() },
    onItemFocused: (FocusRequester) -> Unit = {},
    onRegisterRestoreFocus: (((() -> Boolean) -> Unit))? = null,
    onRegisterRestoreFocusTop: (((() -> Boolean) -> Unit))? = null,
    onMoveUpToTopBar: (() -> Boolean)? = null,
    onMoveLeftToSideRail: (() -> Boolean)? = null
) {
    val context = LocalContext.current
    val isTv = remember(context) { isTelevisionDevice(context) }
    val backButtonFocusRequester = remember { FocusRequester() }
    val firstItemFocusRequester = contentEntryFocusRequester

    fun focusGridTop(): Boolean {
        if (rowState.items.isNotEmpty() && firstItemFocusRequester.safeRequestFocus()) return true
        return backButtonFocusRequester.safeRequestFocus()
    }

    val focusGridTopAction by rememberUpdatedState(newValue = { focusGridTop() })

    LaunchedEffect(Unit) {
        onRegisterRestoreFocusTop?.invoke { focusGridTopAction() }
        onRegisterRestoreFocus?.invoke { focusGridTopAction() }
    }

    // Açıldığında liste boşsa (gerçek aktif iş yoksa) otomatik yüklemeyi tetikle, az öğe varsa ek sayfa getir
    LaunchedEffect(category) {
        if (rowState.items.isEmpty()) {
            onEnsureLoaded()
        } else if (rowState.items.size < 20 && rowState.hasMore && !rowState.isLoadingMore && !rowState.isLoadingInitial) {
            onLoadMore()
        }
    }

    // TV'de "Tümünü Gör" açılınca odağı doğrudan ilk karta (veya geri butonuna) ver
    LaunchedEffect(category, rowState.items.isNotEmpty(), isTv) {
        if (isTv) {
            repeat(6) { attempt ->
                delay(if (attempt == 0) 70L else 50L)
                if (focusGridTop()) return@LaunchedEffect
            }
        }
    }

    // Aşağı kaydırdıkça otomatik sonsuz sayfalama
    LaunchedEffect(gridState, rowState.items.size, rowState.hasMore, rowState.isLoadingMore, rowState.isLoadingInitial) {
        snapshotFlow {
            val lastVisible = gridState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1
            val total = gridState.layoutInfo.totalItemsCount
            lastVisible to total
        }.distinctUntilChanged().collect { (lastVisible, total) ->
            if (total > 0 && lastVisible >= total - 6 && rowState.hasMore && !rowState.isLoadingMore && !rowState.isLoadingInitial) {
                onLoadMore()
            }
        }
    }

    LaunchedEffect(gridState, rowState.items.size) {
        snapshotFlow {
            val visible = gridState.layoutInfo.visibleItemsInfo
            val firstIdx = visible.firstOrNull()?.index ?: 0
            val lastIdx = visible.lastOrNull()?.index ?: -1
            firstIdx to lastIdx
        }.distinctUntilChanged().collect { (firstIdx, lastIdx) ->
            val items = rowState.items
            if (items.isNotEmpty() && lastIdx >= firstIdx) {
                val start = firstIdx.coerceAtLeast(0)
                val end = (lastIdx + 4).coerceAtMost(items.lastIndex)
                if (start <= end) {
                    onEnrichVisibleItems(items.subList(start, end + 1))
                }
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Üst başlık: Geri butonu + Kategori adı + içerik sayısı + Yenile
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                modifier = Modifier
                    .focusRequester(backButtonFocusRequester)
                    .onFocusChanged { if (it.hasFocus) onItemFocused(backButtonFocusRequester) }
                    .onPreviewKeyEvent { ev ->
                        if (isTv && ev.type == KeyEventType.KeyDown) {
                            when (ev.key) {
                                Key.DirectionUp -> onMoveUpToTopBar?.invoke() ?: false
                                Key.DirectionDown -> {
                                    if (rowState.items.isNotEmpty()) firstItemFocusRequester.safeRequestFocus() else false
                                }
                                Key.DirectionLeft -> onMoveLeftToSideRail?.invoke() ?: false
                                else -> false
                            }
                        } else {
                            false
                        }
                    }
                    .tvFocusHighlight(shape = RoundedCornerShape(12.dp), scaleOnFocus = 1.06f)
                    .clickable { onClose() },
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Geri",
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Geri",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = category.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (rowState.items.isNotEmpty()) {
                    Text(
                        text = "${rowState.items.size} içerik",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            IconButton(
                onClick = onRetry,
                modifier = Modifier
                    .tvFocusHighlight(shape = CircleShape, scaleOnFocus = 1.08f)
                    .clip(CircleShape)
            ) {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = "Yenile",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }

        when {
            rowState.isLoadingInitial && rowState.items.isEmpty() -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                }
            }
            rowState.items.isEmpty() -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = rowState.errorMessage ?: "Bu kategoride içerik bulunamadı.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(
                            onClick = onRetry,
                            modifier = Modifier.tvFocusHighlight(shape = RoundedCornerShape(10.dp))
                        ) {
                            Text("Yeniden Dene")
                        }
                    }
                }
            }
            else -> {
                LazyVerticalGrid(
                    state = gridState,
                    columns = GridCells.Adaptive(minSize = if (isTv) 128.dp else 108.dp),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    gridItemsIndexed(
                        items = rowState.items,
                        key = { idx, it -> "seeall_${category.name}_${idx}_${it.id}_${it.detailUrl}" }
                    ) { idx, item ->
                        val isFav = WatchProgressHelper.extractContentKey(item.detailUrl) in favoriteKeySet
                        FalconPosterCard(
                            contentItem = item,
                            isFavorite = isFav,
                            onClick = { onContentItemSelected(item) },
                            onToggleFavorite = { onToggleFavorite(item) },
                            onDismiss = { onDismissHomeItem(item) },
                            modifier = if (idx == 0) {
                                Modifier
                                    .focusRequester(firstItemFocusRequester)
                                    .onFocusChanged { if (it.hasFocus) onItemFocused(firstItemFocusRequester) }
                                    .then(
                                        if (onMoveLeftToSideRail != null) {
                                            Modifier.onPreviewKeyEvent { ev ->
                                                if (ev.type == KeyEventType.KeyDown && ev.key == Key.DirectionLeft) {
                                                    onMoveLeftToSideRail()
                                                } else {
                                                    false
                                                }
                                            }
                                        } else {
                                            Modifier
                                        }
                                    )
                            } else {
                                Modifier
                            }
                        )
                    }

                    if (rowState.isLoadingMore) {
                        item(
                            key = "seeall_loading_${category.name}",
                            span = { GridItemSpan(maxLineSpan) }
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 16.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(26.dp),
                                    strokeWidth = 2.5.dp
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeSectionHeader(
    title: String,
    trailingLabel: String? = null,
    onSeeAll: (() -> Unit)?,
    seeAllFocusRequester: FocusRequester? = null,
    onMoveUp: (() -> Boolean)? = null,
    onMoveDown: (() -> Boolean)? = null
) {
    val context = LocalContext.current
    val isTv = remember(context) { isTelevisionDevice(context) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                start = 16.dp,
                end = 16.dp,
                top = if (isTv) 2.dp else 8.dp,
                bottom = if (isTv) 1.dp else 8.dp
            ),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = if (isTv) FontWeight.SemiBold else FontWeight.Bold,
            fontSize = if (isTv) 13.5.sp else 18.sp,
            lineHeight = if (isTv) 17.sp else 24.sp,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (onSeeAll != null) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .then(
                        if (seeAllFocusRequester != null) Modifier.focusRequester(seeAllFocusRequester)
                        else Modifier
                    )
                    .onPreviewKeyEvent { ev ->
                        if (ev.type == KeyEventType.KeyDown) {
                            when (ev.key) {
                                Key.DirectionUp -> onMoveUp?.invoke() ?: false
                                Key.DirectionDown -> onMoveDown?.invoke() ?: false
                                else -> false
                            }
                        } else {
                            false
                        }
                    }
                    .tvFocusHighlight(
                        shape = RoundedCornerShape(16.dp),
                        scaleOnFocus = 1.06f,
                        focusedBackgroundColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                    )
                    .clip(RoundedCornerShape(16.dp))
                    .clickable { onSeeAll() }
                    .padding(horizontal = 8.dp, vertical = if (isTv) 2.dp else 4.dp)
            ) {
                Text(
                    text = trailingLabel ?: "Tümü",
                    style = if (isTv) {
                        MaterialTheme.typography.labelMedium.copy(fontSize = 11.5.sp, lineHeight = 14.sp)
                    } else {
                        MaterialTheme.typography.labelMedium
                    },
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold
                )
                Icon(
                    imageVector = Icons.Default.ChevronRight,
                    contentDescription = "Tümü",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(if (isTv) 14.dp else 18.dp)
                )
            }
        } else if (!trailingLabel.isNullOrBlank()) {
            Text(
                text = trailingLabel,
                style = if (isTv) {
                    MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp, lineHeight = 14.sp)
                } else {
                    MaterialTheme.typography.labelSmall
                },
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun HomeRowLoadingPlaceholder() {
    val context = LocalContext.current
    val isTv = remember(context) { isTelevisionDevice(context) }

    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = if (isTv) 10.dp else 8.dp),
        horizontalArrangement = Arrangement.spacedBy(if (isTv) 10.dp else 12.dp)
    ) {
        items(6) {
            Box(
                modifier = Modifier
                    .width(if (isTv) 96.dp else 115.dp)
                    .height(if (isTv) 144.dp else 170.dp)
                    .shimmerEffect(shape = RoundedCornerShape(if (isTv) 12.dp else 14.dp))
            )
        }
    }
}

/**
 * Netflix tarzı dev boyutlu konturlu sıra numaralı "Top 10" kartı.
 */
@Composable
fun Top10PosterCard(
    rank: Int,
    contentItem: ContentItem,
    isFavorite: Boolean,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isTv = remember(context) { isTelevisionDevice(context) }
    var isCardFocused by remember { mutableStateOf(false) }

    val isDoubleDigit = rank >= 10
    val posterWidth = if (isTv) 96.dp else 98.dp
    val cardWidth = if (isDoubleDigit) {
        if (isTv) 172.dp else 175.dp
    } else {
        if (isTv) 144.dp else 145.dp
    }
    // Normal poster kartı yüksekliği ile tam uyum (afiş 2:3 + spacer + tek satır başlık)
    val cardHeight = if (isTv) 164.dp else 174.dp

    Box(
        modifier = modifier
            .width(cardWidth)
            .height(cardHeight)
            .onFocusChanged { isCardFocused = it.hasFocus },
        contentAlignment = Alignment.TopStart
    ) {
        // Dev Boyutlu Dev Konturlu Sıra Numarası (Amazon Prime Stili - içi boş, dış çizgisi net beyaz-gümüş konturlu)
        val rankFontSize = if (isDoubleDigit) {
            if (isTv) 78.sp else 76.sp
        } else {
            if (isTv) 94.sp else 90.sp
        }
        val rankLetterSpacing = if (isDoubleDigit) (-8).sp else (-4).sp
        val rankStrokeColor = if (isCardFocused) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.primary.copy(alpha = 0.78f)
        }
        val rankStrokeWidth = if (isCardFocused) 5.5f else 4f

        Box(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(
                    start = if (isDoubleDigit) 2.dp else 4.dp,
                    top = if (isTv) 28.dp else 34.dp
                )
        ) {
            // Arka kontrast konturu (koyu gölge; her arka planda 100% net okunurluk sağlar)
            Text(
                text = "$rank",
                fontSize = rankFontSize,
                fontWeight = FontWeight.Black,
                fontFamily = FontFamily.SansSerif,
                style = TextStyle(
                    drawStyle = Stroke(
                        width = rankStrokeWidth + 2.5f,
                        join = StrokeJoin.Round
                    )
                ),
                color = Color.Black.copy(alpha = 0.55f),
                letterSpacing = rankLetterSpacing,
                maxLines = 1,
                softWrap = false
            )
            // Ön kontur (içi tamamen şeffaf/boş, dış çizgisi net beyaz-gümüş konturlu)
            Text(
                text = "$rank",
                fontSize = rankFontSize,
                fontWeight = FontWeight.Black,
                fontFamily = FontFamily.SansSerif,
                style = TextStyle(
                    drawStyle = Stroke(
                        width = rankStrokeWidth,
                        join = StrokeJoin.Round
                    )
                ),
                color = rankStrokeColor,
                letterSpacing = rankLetterSpacing,
                maxLines = 1,
                softWrap = false
            )
        }

        // Afiş Kartı (sağ tarafa dayalı; başlık metni kesilmeden tam sığar)
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .width(posterWidth)
                .fillMaxHeight()
        ) {
            FalconPosterCard(
                contentItem = contentItem,
                isFavorite = isFavorite,
                onClick = onClick,
                onToggleFavorite = onToggleFavorite,
                onDismiss = onDismiss,
                compact = isTv,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
private fun HomeLiveTvMiniCard(
    channel: LiveTvChannel,
    isFavorite: Boolean = false,
    epgInfo: ChannelEpgInfo? = null,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var logoLoaded by remember(channel.logoUrl) { mutableStateOf(false) }
    var epgNowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(epgInfo) {
        if (epgInfo == null) return@LaunchedEffect
        while (true) {
            epgNowMs = System.currentTimeMillis()
            delay(30_000L)
        }
    }
    val activeProgram = epgInfo?.activeAt(epgNowMs)
    val accent = Color(channel.accentHex)

    Surface(
        modifier = modifier
            .width(126.dp)
            .tvFocusHighlight(shape = RoundedCornerShape(14.dp), scaleOnFocus = 1.05f)
            .clickable { onClick() },
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
        border = BorderStroke(
            1.dp,
            if (isFavorite) {
                Color(0xFFEF4444).copy(alpha = 0.45f)
            } else {
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
            }
        )
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(accent.copy(alpha = 0.9f), accent.copy(alpha = 0.55f))
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (!logoLoaded) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Tv,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.85f),
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = channel.name.take(6).uppercase(),
                            color = Color.White,
                            fontWeight = FontWeight.Black,
                            fontSize = 11.sp
                        )
                    }
                }
                if (channel.logoUrl.isNotBlank()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(if (logoLoaded) Color.White.copy(alpha = 0.94f) else Color.Transparent),
                        contentAlignment = Alignment.Center
                    ) {
                        AsyncImage(
                            model = channel.logoUrl,
                            contentDescription = channel.name,
                            contentScale = ContentScale.Fit,
                            onSuccess = { logoLoaded = true },
                            onError = { logoLoaded = false },
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(6.dp)
                        )
                    }
                }
                if (isFavorite) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(3.dp)
                            .size(18.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.55f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Favorite,
                            contentDescription = "Favori",
                            tint = Color(0xFFEF4444),
                            modifier = Modifier.size(11.dp)
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(7.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFEF4444))
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = channel.name,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (activeProgram != null) {
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = activeProgram.title,
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(3.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .clip(RoundedCornerShape(50))
                        .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.14f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(activeProgram.progressAt(epgNowMs))
                            .fillMaxSize()
                            .clip(RoundedCornerShape(50))
                            .background(MaterialTheme.colorScheme.primary)
                    )
                }
            }
        }
    }
}

@Composable
private fun HomePlatformLogoChip(
    platform: StreamingPlatform,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var logoLoaded by remember(platform.logoUrl) { mutableStateOf(false) }
    val brandBg = Color(platform.brandColorHex)
    val brandText = Color(platform.accentTextColorHex)
    val chipShape = RoundedCornerShape(14.dp)

    val localLogoRes = platform.localLogoRes

    val hasRemoteLogo = platform.logoUrl.isNotBlank()
    Box(
        modifier = modifier
            .size(width = 72.dp, height = 56.dp)
            .tvFocusHighlight(
                shape = chipShape,
                scaleOnFocus = 1.06f,
                borderColor = if (localLogoRes != null) MaterialTheme.colorScheme.primary else brandBg,
                glowColor = brandBg
            )
            .clip(chipShape)
            .then(
                when {
                    localLogoRes != null -> Modifier.background(Color.White)
                    !hasRemoteLogo -> Modifier.background(
                        Brush.linearGradient(
                            colors = listOf(brandBg.copy(alpha = 0.96f), brandBg.copy(alpha = 0.68f))
                        )
                    )
                    else -> Modifier.background(Color(0xFF14141E))
                }
            )
            .border(
                width = if (isSelected) 2.5.dp else 1.dp,
                color = if (isSelected) (if (localLogoRes != null) MaterialTheme.colorScheme.primary else brandBg) else Color.White.copy(alpha = 0.15f),
                shape = chipShape
            )
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        if (localLogoRes != null) {
            Image(
                painter = painterResource(id = localLogoRes),
                contentDescription = platform.name,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(6.dp)
            )
        } else {
            if (!logoLoaded) {
                Text(
                    text = platform.shortMark,
                    color = brandText,
                    fontWeight = FontWeight.Black,
                    fontSize = when {
                        platform.shortMark.length <= 2 -> 18.sp
                        platform.shortMark.length <= 5 -> 12.sp
                        else -> 9.5.sp
                    },
                    letterSpacing = if (platform.shortMark.equals("PIXAR", ignoreCase = true)) 1.sp else 0.2.sp,
                    maxLines = 1,
                    softWrap = false,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }
            if (hasRemoteLogo) {
                AsyncImage(
                    model = platform.logoUrl,
                    contentDescription = platform.name,
                    contentScale = ContentScale.Crop,
                    onSuccess = { logoLoaded = true },
                    onError = { logoLoaded = false },
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}

/**
 * Yatay içerik raflarındaki (LazyRow) kartlara hafif, GPU dostu "kart destesi" (stacked deck) kaydırma efekti uygular.
 * Sol kenardan çıkmak üzere olan kartlar hafifçe küçülür (1.0f -> 0.88f), şeffaflaşır (1.0f -> 0.55f)
 * ve hafifçe sağa/içeri kayarak üst üste binen bir kart destesi hissi verir.
 * Sağdan ekrana giren ve ortada duran kartlar tam boyutunda (1.0f) ve tam canlılığında (alpha = 1.0f) kalır.
 * Yalnızca graphicsLayer katmanında çalışır; tıklama alanı, D-Pad odak sırası ve odak büyüme animasyonunu etkilemez.
 */
internal fun Modifier.stackedDeckScrollEffect(
    lazyListState: LazyListState,
    itemIndex: Int
): Modifier = this.graphicsLayer {
    val visibleItems = lazyListState.layoutInfo.visibleItemsInfo
    var itemInfo: LazyListItemInfo? = null
    for (i in 0 until visibleItems.size) {
        val info = visibleItems[i]
        if (info.index == itemIndex) {
            itemInfo = info
            break
        }
    }

    if (itemInfo == null || itemInfo.offset >= 0) {
        scaleX = 1f
        scaleY = 1f
        alpha = 1f
        translationX = 0f
    } else {
        val itemSize = itemInfo.size.toFloat().coerceAtLeast(1f)
        val exitProgress = (-itemInfo.offset / itemSize).coerceIn(0f, 1f)
        val scale = lerp(1.0f, 0.88f, exitProgress)
        scaleX = scale
        scaleY = scale
        alpha = lerp(1.0f, 0.55f, exitProgress)
        translationX = exitProgress * itemSize * 0.18f
    }
}
