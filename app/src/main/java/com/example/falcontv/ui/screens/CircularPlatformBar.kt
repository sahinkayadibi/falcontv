package com.example.falcontv.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import coil.compose.AsyncImage
import com.example.falcontv.data.model.ContentItem
import com.example.falcontv.data.model.GenreCategory
import com.example.falcontv.data.model.StreamingPlatform
import com.example.falcontv.data.model.WatchProgressHelper
import com.example.falcontv.data.model.getPlatformTransparentLogoRes
import com.example.falcontv.data.model.requiresLightTintOnDarkSurface
import com.example.falcontv.ui.theme.GlassChip
import com.example.falcontv.ui.theme.GlassTheme
import com.example.falcontv.ui.viewmodel.CatalogUiState
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Ferah aralıklı modern GlassChip üst filtre çip satırı (Ana Sayfa & Keşfet ortak bileşeni).
 */
@Composable
fun GlassTopFilterChipsRow(
    chips: List<Pair<String, String>>,
    selectedKey: String,
    onSelect: (String) -> Unit,
    isTv: Boolean,
    modifier: Modifier = Modifier,
    firstChipFocusRequester: FocusRequester = remember { FocusRequester() },
    onMoveUp: (() -> Boolean)? = null,
    onMoveDown: (() -> Boolean)? = null,
    onMoveLeftToSideRail: (() -> Boolean)? = null,
    onAnyFocusChanged: (Boolean) -> Unit = {}
) {
    LazyRow(
        modifier = modifier
            .fillMaxWidth()
            .onFocusChanged { state -> onAnyFocusChanged(state.hasFocus) }
            .onPreviewKeyEvent { ev ->
                if (isTv && ev.type == KeyEventType.KeyDown) {
                    when (ev.key) {
                        Key.DirectionUp -> onMoveUp?.invoke() ?: false
                        Key.DirectionDown -> onMoveDown?.invoke() ?: false
                        else -> false
                    }
                } else {
                    false
                }
            },
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        itemsIndexed(chips, key = { _, pair -> "glass_top_chip_${pair.first}" }) { idx, (key, label) ->
            var isFocused by remember { mutableStateOf(false) }
            val isSelected = selectedKey.equals(key, ignoreCase = true)

            val textColor by animateColorAsState(
                targetValue = when {
                    isSelected -> GlassTheme.AccentCyan
                    isFocused -> GlassTheme.TextPrimary
                    else -> GlassTheme.TextSecondary
                },
                animationSpec = tween(180),
                label = "glassChipTextColor_$key"
            )

            GlassChip(
                isActive = isSelected,
                modifier = Modifier
                    .then(if (idx == 0) Modifier.focusRequester(firstChipFocusRequester) else Modifier)
                    .tvFocusHighlight(shape = RoundedCornerShape(50), scaleFactor = 1.04f, isTv = isTv)
                    .onFocusChanged { state -> isFocused = state.isFocused }
                    .onPreviewKeyEvent { ev ->
                        if (isTv && ev.type == KeyEventType.KeyDown && ev.key == Key.DirectionLeft && idx == 0) {
                            onMoveLeftToSideRail?.invoke() ?: false
                        } else {
                            false
                        }
                    }
                    .clickable { onSelect(key) }
            ) {
                Text(
                    text = label,
                    color = textColor,
                    fontSize = if (isTv) 12.5.sp else 13.sp,
                    fontWeight = if (isSelected || isFocused) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(
                        horizontal = if (isTv) 14.dp else 16.dp,
                        vertical = if (isTv) 7.dp else 8.dp
                    )
                )
            }
        }
    }
}

internal fun resolvePlatformShortLabel(platform: StreamingPlatform): String {
    return when (platform.id.lowercase()) {
        "prime_video" -> "Prime"
        "max" -> "HBO"
        "blutv" -> "BluTV"
        "disney_plus" -> "Disney+"
        "apple_tv" -> "Apple TV+"
        "paramount_plus" -> "Paramount+"
        "tod" -> "TOD"
        "trt" -> "TRT"
        "pixar" -> "PIXAR"
        "warner_bros" -> "Warner Bros."
        "universal" -> "Universal"
        else -> platform.name
    }
}

/**
 * Üstte yer alan yuvarlak cam platform logoları çubuğu (62.dp).
 *
 * - Mobil (`!isTv`): `detectDragGesturesAfterLongPress` + `HapticFeedback` ile basılı tutup
 *   sürükleyerek canlı yer değiştirme (1.1f ölçek), bırakınca kalıcı kayıt. Normal tek tık platformu açar.
 * - TV (`isTv`): Kumandada `OK` uzun basma ile "Taşıma Modu" (parlak cyan kenarlık + `◄ ►` rozeti),
 *   `Sol/Sağ` yön tuşlarıyla yer değiştirme, `OK` veya `Back` ile kaydedip normal moda dönme.
 *   Normal kısa `OK` platformu açar.
 */
@Composable
fun CircularReorderablePlatformBar(
    platforms: List<StreamingPlatform>,
    selectedPlatformId: String?,
    isTv: Boolean,
    onSelectPlatform: (StreamingPlatform) -> Unit,
    onMovePlatform: (fromId: String, toId: String) -> Unit,
    onCommitPlatformOrder: () -> Unit,
    modifier: Modifier = Modifier,
    firstItemFocusRequester: FocusRequester = remember { FocusRequester() },
    onMoveUp: (() -> Boolean)? = null,
    onMoveDown: (() -> Boolean)? = null,
    onMoveLeftToSideRail: (() -> Boolean)? = null,
    onAnyFocusChanged: (Boolean) -> Unit = {},
    showReorderHint: Boolean = true
) {
    if (platforms.isEmpty()) return

    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    val currentPlatforms by rememberUpdatedState(platforms)
    val currentOnSelect by rememberUpdatedState(onSelectPlatform)
    val currentOnMove by rememberUpdatedState(onMovePlatform)
    val currentOnCommit by rememberUpdatedState(onCommitPlatformOrder)

    // --- Mobil (!isTv) sürükle-bırak durumu ---
    var containerCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val itemRects = remember { mutableStateMapOf<String, Rect>() }
    var mobileDraggingId by remember { mutableStateOf<String?>(null) }
    var mobileDragPointerX by remember { mutableFloatStateOf(0f) }
    var mobileGrabOffsetX by remember { mutableFloatStateOf(0f) }

    // --- TV (isTv) Taşıma Modu durumu ---
    var tvMovingPlatformId by remember { mutableStateOf<String?>(null) }
    var tvBarHasFocus by remember { mutableStateOf(false) }
    var tvPendingLongPressJob by remember { mutableStateOf<Job?>(null) }
    var tvLongPressConsumed by remember { mutableStateOf(false) }
    val tvItemFocusRequesters = remember { mutableStateMapOf<String, FocusRequester>() }

    DisposableEffect(Unit) {
        onDispose {
            tvPendingLongPressJob?.cancel()
        }
    }

    LaunchedEffect(platforms) {
        val visibleIds = platforms.map { it.id }.toSet()
        itemRects.keys.filterNot { it in visibleIds }.forEach { itemRects.remove(it) }
        tvItemFocusRequesters.keys.filterNot { it in visibleIds }.forEach { tvItemFocusRequesters.remove(it) }
        if (tvMovingPlatformId != null && tvMovingPlatformId !in visibleIds) {
            tvMovingPlatformId = null
        }
    }

    // TV Taşıma Modu aktifken Back tuşu kaydet + çık yapar (ekrandan çıkmaz)
    if (isTv) {
        BackHandler(enabled = tvMovingPlatformId != null) {
            tvMovingPlatformId = null
            currentOnCommit()
        }
    }

    fun exitTvMoveMode(commit: Boolean = true) {
        tvPendingLongPressJob?.cancel()
        tvPendingLongPressJob = null
        if (tvMovingPlatformId != null) {
            tvMovingPlatformId = null
            if (commit) currentOnCommit()
        }
    }

    val edgeAutoScrollPx = with(density) { 48.dp.toPx() }
    val autoScrollStepPx = with(density) { 14.dp.toPx() }

    val mobileDragModifier = if (!isTv) {
        Modifier
            .onGloballyPositioned { containerCoords = it }
            .pointerInput(Unit) {
                detectDragGesturesAfterLongPress(
                    onDragStart = { startPos ->
                        val hitEntry = itemRects.entries.firstOrNull { (_, rect) ->
                            rect.contains(startPos)
                        }
                        if (hitEntry != null) {
                            mobileDraggingId = hitEntry.key
                            mobileDragPointerX = startPos.x
                            mobileGrabOffsetX = startPos.x - hitEntry.value.center.x
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        }
                    },
                    onDrag = { change, dragAmount ->
                        val activeId = mobileDraggingId ?: return@detectDragGesturesAfterLongPress
                        change.consume()
                        mobileDragPointerX += dragAmount.x

                        val containerWidth = containerCoords?.size?.width?.toFloat() ?: 0f
                        if (containerWidth > 0f) {
                            if (mobileDragPointerX < edgeAutoScrollPx) {
                                scope.launch { listState.scrollBy(-autoScrollStepPx) }
                            } else if (mobileDragPointerX > containerWidth - edgeAutoScrollPx) {
                                scope.launch { listState.scrollBy(autoScrollStepPx) }
                            }
                        }

                        val targetEntry = itemRects.entries.firstOrNull { (id, rect) ->
                            id != activeId && mobileDragPointerX in rect.left..rect.right
                        }
                        if (targetEntry != null) {
                            currentOnMove(activeId, targetEntry.key)
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                    },
                    onDragEnd = {
                        if (mobileDraggingId != null) {
                            mobileDraggingId = null
                            currentOnCommit()
                        }
                    },
                    onDragCancel = {
                        if (mobileDraggingId != null) {
                            mobileDraggingId = null
                            currentOnCommit()
                        }
                    }
                )
            }
    } else {
        Modifier
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .onFocusChanged { state ->
                tvBarHasFocus = state.hasFocus
                onAnyFocusChanged(state.hasFocus)
                if (isTv && !state.hasFocus && tvMovingPlatformId != null) {
                    exitTvMoveMode(commit = true)
                }
            }
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .then(mobileDragModifier)
        ) {
            LazyRow(
                state = listState,
                contentPadding = PaddingValues(
                    horizontal = 16.dp,
                    vertical = if (isTv) 10.dp else 8.dp
                ),
                horizontalArrangement = Arrangement.spacedBy(if (isTv) 12.dp else 14.dp),
                verticalAlignment = Alignment.Top
            ) {
                itemsIndexed(platforms, key = { _, p -> "circ_plat_${p.id}" }) { idx, platform ->
                    val isSelected = selectedPlatformId == platform.id
                    val isMobileDragging = !isTv && mobileDraggingId == platform.id
                    val isTvMoving = isTv && tvMovingPlatformId == platform.id

                    val itemFocusRequester = remember(platform.id) {
                        tvItemFocusRequesters.getOrPut(platform.id) { FocusRequester() }
                    }
                    val shouldAttachEntryRequester =
                        (selectedPlatformId == null && idx == 0) ||
                            (selectedPlatformId != null && selectedPlatformId == platform.id) ||
                            (selectedPlatformId != null && idx == 0 && platforms.none { it.id == selectedPlatformId })

                    var isItemFocused by remember { mutableStateOf(false) }

                    val currentRect = itemRects[platform.id]
                    val mobileTranslationX = if (isMobileDragging && currentRect != null) {
                        (mobileDragPointerX - mobileGrabOffsetX) - currentRect.center.x
                    } else {
                        0f
                    }

                    val scale by animateFloatAsState(
                        targetValue = when {
                            isMobileDragging -> 1.1f
                            isTvMoving -> 1.1f
                            else -> 1f
                        },
                        animationSpec = tween(160),
                        label = "circPlatScale_${platform.id}"
                    )

                    val tvKeyModifier = if (isTv) {
                        Modifier
                            .focusRequester(itemFocusRequester)
                            .then(
                                if (shouldAttachEntryRequester) {
                                    Modifier.focusRequester(firstItemFocusRequester)
                                } else {
                                    Modifier
                                }
                            )
                            .tvFocusHighlight(
                                shape = RoundedCornerShape(16.dp),
                                scaleFactor = 1.05f,
                                isTv = true
                            )
                            .onFocusChanged { state -> isItemFocused = state.isFocused }
                            .onPreviewKeyEvent { ev ->
                                val isOkKey = ev.key == Key.DirectionCenter ||
                                    ev.key == Key.Enter ||
                                    ev.key == Key.NumPadEnter

                                when (ev.type) {
                                    KeyEventType.KeyDown -> {
                                        if (isOkKey) {
                                            if (tvMovingPlatformId != null) {
                                                // Taşıma modundayken OK'a basınca KeyUp'ta çıkıp kaydedecek
                                                return@onPreviewKeyEvent true
                                            }
                                            val nativeEv = ev.nativeKeyEvent
                                            if (nativeEv.isLongPress || nativeEv.repeatCount >= 2) {
                                                tvPendingLongPressJob?.cancel()
                                                tvPendingLongPressJob = null
                                                tvLongPressConsumed = true
                                                tvMovingPlatformId = platform.id
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                return@onPreviewKeyEvent true
                                            }
                                            if (nativeEv.repeatCount == 0 && tvPendingLongPressJob == null) {
                                                tvLongPressConsumed = false
                                                tvPendingLongPressJob = scope.launch {
                                                    delay(480L)
                                                    tvLongPressConsumed = true
                                                    tvMovingPlatformId = platform.id
                                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                }
                                            }
                                            return@onPreviewKeyEvent true
                                        }

                                        val movingId = tvMovingPlatformId
                                        if (movingId != null) {
                                            when (ev.key) {
                                                Key.Back, Key.Escape -> {
                                                    exitTvMoveMode(commit = true)
                                                    true
                                                }
                                                Key.DirectionLeft -> {
                                                    val list = currentPlatforms
                                                    val curIdx = list.indexOfFirst { it.id == movingId }
                                                    if (curIdx > 0) {
                                                        val targetId = list[curIdx - 1].id
                                                        currentOnMove(movingId, targetId)
                                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                        scope.launch {
                                                            runCatching { listState.animateScrollToItem((curIdx - 1).coerceAtLeast(0)) }
                                                            delay(30L)
                                                            tvItemFocusRequesters[movingId]?.safeRequestFocus()
                                                        }
                                                    }
                                                    true
                                                }
                                                Key.DirectionRight -> {
                                                    val list = currentPlatforms
                                                    val curIdx = list.indexOfFirst { it.id == movingId }
                                                    if (curIdx in 0 until list.lastIndex) {
                                                        val targetId = list[curIdx + 1].id
                                                        currentOnMove(movingId, targetId)
                                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                        scope.launch {
                                                            runCatching { listState.animateScrollToItem(curIdx + 1) }
                                                            delay(30L)
                                                            tvItemFocusRequesters[movingId]?.safeRequestFocus()
                                                        }
                                                    }
                                                    true
                                                }
                                                Key.DirectionUp, Key.DirectionDown -> true
                                                else -> false
                                            }
                                        } else {
                                            when (ev.key) {
                                                Key.DirectionUp -> onMoveUp?.invoke() ?: false
                                                Key.DirectionDown -> onMoveDown?.invoke() ?: false
                                                Key.DirectionLeft -> {
                                                    if (idx == 0 && onMoveLeftToSideRail != null) {
                                                        onMoveLeftToSideRail()
                                                    } else {
                                                        false
                                                    }
                                                }
                                                else -> false
                                            }
                                        }
                                    }

                                    KeyEventType.KeyUp -> {
                                        if (isOkKey) {
                                            tvPendingLongPressJob?.cancel()
                                            tvPendingLongPressJob = null
                                            if (tvLongPressConsumed) {
                                                tvLongPressConsumed = false
                                                return@onPreviewKeyEvent true
                                            }
                                            if (tvMovingPlatformId != null) {
                                                exitTvMoveMode(commit = true)
                                            } else {
                                                currentOnSelect(platform)
                                            }
                                            return@onPreviewKeyEvent true
                                        }
                                        false
                                    }

                                    else -> false
                                }
                            }
                            .focusable()
                    } else {
                        Modifier
                            .onGloballyPositioned { childCoords ->
                                val parent = containerCoords
                                if (parent != null && parent.isAttached && childCoords.isAttached) {
                                    itemRects[platform.id] = parent.localBoundingBoxOf(childCoords, false)
                                }
                            }
                            .clickable {
                                if (mobileDraggingId == null) {
                                    currentOnSelect(platform)
                                }
                            }
                    }

                    CircularPlatformLogoItem(
                        platform = platform,
                        isSelected = isSelected,
                        isFocused = isItemFocused,
                        isReordering = isMobileDragging || isTvMoving,
                        showTvMoveArrows = isTvMoving,
                        modifier = Modifier
                            .zIndex(if (isMobileDragging || isTvMoving) 20f else 0f)
                            .graphicsLayer {
                                translationX = mobileTranslationX
                                scaleX = scale
                                scaleY = scale
                            }
                            .then(tvKeyModifier)
                    )
                }
            }
        }

        // TV'de odak veya taşıma modu bilgilendirme şeridi
        if (showReorderHint && isTv) {
            AnimatedVisibility(
                visible = tvBarHasFocus || tvMovingPlatformId != null,
                enter = fadeIn(tween(180)),
                exit = fadeOut(tween(150))
            ) {
                val isMoving = tvMovingPlatformId != null
                Text(
                    text = if (isMoving) {
                        "◄ ► Taşıma Modu • Sol/Sağ: Yer Değiştir • OK / Geri: Kaydet"
                    } else {
                        "OK: Aç • OK Basılı Tut: Platform Sırala"
                    },
                    color = if (isMoving) GlassTheme.AccentCyan else GlassTheme.TextSecondary,
                    fontSize = 11.sp,
                    fontWeight = if (isMoving) FontWeight.SemiBold else FontWeight.Normal,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 2.dp)
                )
            }
        }
    }
}

@Composable
private fun CircularPlatformLogoItem(
    platform: StreamingPlatform,
    isSelected: Boolean,
    isFocused: Boolean,
    isReordering: Boolean,
    showTvMoveArrows: Boolean,
    modifier: Modifier = Modifier
) {
    val label = remember(platform.id, platform.name) { resolvePlatformShortLabel(platform) }
    val localLogoRes = remember(platform.id, platform.name, platform.logoResId) {
        getPlatformTransparentLogoRes(platform.id)
            ?: getPlatformTransparentLogoRes(platform.name)
            ?: platform.localLogoRes
    }
    var remoteLogoLoaded by remember(platform.logoUrl) { mutableStateOf(false) }
    var remoteLogoFailed by remember(platform.logoUrl) { mutableStateOf(false) }

    val brandColor = Color(platform.brandColorHex)
    val accentTextColor = Color(platform.accentTextColorHex)
    val isHighlighted = isSelected || isReordering

    val borderBrush = when {
        isReordering -> SolidColor(GlassTheme.AccentCyan)
        isHighlighted -> Brush.linearGradient(
            colors = listOf(GlassTheme.AccentCyan, GlassTheme.AccentPurple)
        )
        else -> SolidColor(GlassTheme.BorderNormal)
    }
    val borderWidth = when {
        isReordering -> 2.5.dp
        isHighlighted -> 2.dp
        else -> 0.95.dp
    }

    val labelColor by animateColorAsState(
        targetValue = when {
            isReordering || isSelected -> GlassTheme.AccentCyan
            isFocused -> GlassTheme.TextPrimary
            else -> GlassTheme.TextSecondary
        },
        animationSpec = tween(160),
        label = "circPlatLabel_${platform.id}"
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .width(70.dp)
            .semantics { contentDescription = platform.name }
    ) {
        val glowAccentPrimary = GlassTheme.AccentCyan
        val glowAccentSecondary = GlassTheme.AccentPurple
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(62.dp)
                .drawBehind {
                    if (isHighlighted) {
                        val glowColor = if (isReordering) {
                            glowAccentPrimary.copy(alpha = 0.34f)
                        } else {
                            glowAccentPrimary.copy(alpha = 0.24f)
                        }
                        val secondaryGlow = if (isReordering) {
                            glowAccentPrimary.copy(alpha = 0.08f)
                        } else {
                            glowAccentSecondary.copy(alpha = 0.14f)
                        }
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(glowColor, secondaryGlow, Color.Transparent),
                                center = center,
                                radius = size.minDimension * 0.72f
                            ),
                            radius = size.minDimension * 0.72f
                        )
                    }
                }
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
                    .background(GlassTheme.GlassSurface)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(GlassTheme.GlassShineStart, GlassTheme.GlassShineEnd)
                        )
                    )
                    .border(width = borderWidth, brush = borderBrush, shape = CircleShape)
            ) {
                if (localLogoRes != null) {
                    val logoTintColorFilter = if (requiresLightTintOnDarkSurface(localLogoRes)) {
                        ColorFilter.tint(GlassTheme.TextPrimary)
                    } else {
                        null
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(
                                        brandColor.copy(alpha = 0.26f),
                                        Color.Transparent
                                    )
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            painter = painterResource(id = localLogoRes),
                            contentDescription = platform.name,
                            contentScale = ContentScale.Fit,
                            colorFilter = logoTintColorFilter,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(10.dp)
                        )
                    }
                } else {
                    // Logo yoksa veya yüklenirken/hata durumunda şık markalı tipografik monogram rozeti
                    if (!remoteLogoLoaded || remoteLogoFailed || platform.logoUrl.isBlank()) {
                        PlatformMonogramBadge(
                            shortMark = platform.shortMark,
                            brandColor = brandColor,
                            textColor = accentTextColor
                        )
                    }

                    if (platform.logoUrl.isNotBlank() && !remoteLogoFailed) {
                        AsyncImage(
                            model = platform.logoUrl,
                            contentDescription = platform.name,
                            contentScale = ContentScale.Crop,
                            onSuccess = { remoteLogoLoaded = true },
                            onError = {
                                remoteLogoLoaded = false
                                remoteLogoFailed = true
                            },
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(CircleShape)
                        )
                    }
                }
            }

            // TV Taşıma Modu ◄ ► göstergesi
            if (showTvMoveArrows) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .clip(RoundedCornerShape(50))
                        .background(Color(0xE6050814))
                        .border(1.dp, GlassTheme.AccentCyan, RoundedCornerShape(50))
                        .padding(horizontal = 6.dp, vertical = 1.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "◄ ►",
                        color = GlassTheme.AccentCyan,
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(5.dp))

        Text(
            text = label,
            color = labelColor,
            fontSize = 10.5.sp,
            fontWeight = if (isHighlighted) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun PlatformMonogramBadge(
    shortMark: String,
    brandColor: Color,
    textColor: Color
) {
    val cleanMark = shortMark.trim().ifBlank { "TV" }
    val fontSize = when {
        cleanMark.length <= 2 -> 20.sp
        cleanMark.length <= 3 -> 16.sp
        cleanMark.length <= 5 -> 12.sp
        cleanMark.length <= 7 -> 10.sp
        else -> 8.5.sp
    }
    val letterSpacing = when {
        cleanMark.equals("PIXAR", ignoreCase = true) -> 1.1.sp
        cleanMark.length <= 2 -> 0.8.sp
        cleanMark.length <= 4 -> 0.4.sp
        else -> 0.1.sp
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        brandColor.copy(alpha = 0.96f),
                        brandColor.copy(alpha = 0.68f)
                    )
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = cleanMark,
            color = textColor,
            fontSize = fontSize,
            fontWeight = FontWeight.Black,
            letterSpacing = letterSpacing,
            maxLines = 1,
            softWrap = false,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 4.dp)
        )
    }
}

/**
 * [Keşfet] sekmesi altında [Tümü] seçiliyken gösterilen birleşik keşif görünümü:
 * - Yuvarlak sıralanabilir platform logoları
 * - Hızlı Tür keşif çipleri
 * - Öne Çıkan Filmler rafı ("Tümünü Gör" -> Filmler)
 * - Öne Çıkan Diziler rafı ("Tümünü Gör" -> Diziler)
 */
@Composable
fun DiscoverAllTabContent(
    orderedPlatforms: List<StreamingPlatform>,
    movieGenres: List<GenreCategory>,
    movieCatalogState: CatalogUiState,
    seriesCatalogState: CatalogUiState,
    favoriteKeySet: Set<String>,
    isTv: Boolean,
    onSelectPlatform: (StreamingPlatform) -> Unit,
    onMovePlatform: (fromId: String, toId: String) -> Unit,
    onCommitPlatformOrder: () -> Unit,
    onOpenGenreMovies: (Int) -> Unit,
    onOpenMoviesTab: () -> Unit,
    onOpenSeriesTab: () -> Unit,
    onContentItemSelected: (ContentItem) -> Unit,
    onToggleFavorite: (ContentItem) -> Unit,
    listState: LazyListState = rememberLazyListState(),
    contentEntryFocusRequester: FocusRequester = remember { FocusRequester() },
    onRegisterRestoreFocus: (((() -> Boolean) -> Unit))? = null,
    onRegisterRestoreFocusTop: (((() -> Boolean) -> Unit))? = null,
    onMoveUpToTopChips: (() -> Boolean)? = null,
    onMoveLeftToSideRail: (() -> Boolean)? = null
) {
    val genresFocusRequester = remember { FocusRequester() }
    val moviesFirstFocusRequester = remember { FocusRequester() }
    val seriesFirstFocusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        onRegisterRestoreFocusTop?.invoke {
            contentEntryFocusRequester.safeRequestFocus() ||
                genresFocusRequester.safeRequestFocus() ||
                moviesFirstFocusRequester.safeRequestFocus()
        }
        onRegisterRestoreFocus?.invoke {
            contentEntryFocusRequester.safeRequestFocus() ||
                genresFocusRequester.safeRequestFocus() ||
                moviesFirstFocusRequester.safeRequestFocus()
        }
    }

    val quickGenres = remember(movieGenres) {
        movieGenres.filter { it.id > 0 }.take(10)
    }
    val movieItems = (movieCatalogState as? CatalogUiState.Success)?.items.orEmpty()
    val seriesItems = (seriesCatalogState as? CatalogUiState.Success)?.items.orEmpty()

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Yuvarlak Sıralanabilir Platformlar
        item(key = "discover_all_platforms") {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Platformlar",
                    color = GlassTheme.TextPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp)
                )
                CircularReorderablePlatformBar(
                    platforms = orderedPlatforms,
                    selectedPlatformId = null,
                    isTv = isTv,
                    onSelectPlatform = onSelectPlatform,
                    onMovePlatform = onMovePlatform,
                    onCommitPlatformOrder = onCommitPlatformOrder,
                    firstItemFocusRequester = contentEntryFocusRequester,
                    onMoveUp = onMoveUpToTopChips,
                    onMoveDown = {
                        genresFocusRequester.safeRequestFocus() || moviesFirstFocusRequester.safeRequestFocus()
                    },
                    onMoveLeftToSideRail = onMoveLeftToSideRail
                )
            }
        }

        // 2. Hızlı Tür Keşif Çipleri
        if (quickGenres.isNotEmpty()) {
            item(key = "discover_all_genres") {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Türlere Göre Keşfet",
                        color = GlassTheme.TextPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.onPreviewKeyEvent { ev ->
                            if (isTv && ev.type == KeyEventType.KeyDown) {
                                when (ev.key) {
                                    Key.DirectionUp -> contentEntryFocusRequester.safeRequestFocus()
                                    Key.DirectionDown -> moviesFirstFocusRequester.safeRequestFocus() || seriesFirstFocusRequester.safeRequestFocus()
                                    else -> false
                                }
                            } else {
                                false
                            }
                        }
                    ) {
                        itemsIndexed(quickGenres, key = { _, g -> "disc_genre_${g.id}" }) { idx, genre ->
                            var focused by remember { mutableStateOf(false) }
                            GlassChip(
                                isActive = false,
                                modifier = Modifier
                                    .then(if (idx == 0) Modifier.focusRequester(genresFocusRequester) else Modifier)
                                    .tvFocusHighlight(shape = RoundedCornerShape(50), scaleFactor = 1.04f, isTv = isTv)
                                    .onFocusChanged { focused = it.isFocused }
                                    .onPreviewKeyEvent { ev ->
                                        if (isTv && ev.type == KeyEventType.KeyDown && ev.key == Key.DirectionLeft && idx == 0) {
                                            onMoveLeftToSideRail?.invoke() ?: false
                                        } else {
                                            false
                                        }
                                    }
                                    .clickable { onOpenGenreMovies(genre.id) }
                            ) {
                                Text(
                                    text = genre.name,
                                    color = if (focused) GlassTheme.AccentCyan else GlassTheme.TextPrimary,
                                    fontSize = 12.5.sp,
                                    fontWeight = if (focused) FontWeight.Bold else FontWeight.Medium,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // 3. Öne Çıkan Filmler
        item(key = "discover_all_movies") {
            DiscoverShelfSection(
                title = "Öne Çıkan Filmler",
                items = movieItems.take(18),
                isLoading = movieCatalogState is CatalogUiState.Loading,
                favoriteKeySet = favoriteKeySet,
                isTv = isTv,
                firstItemFocusRequester = moviesFirstFocusRequester,
                onSeeAll = onOpenMoviesTab,
                onContentItemSelected = onContentItemSelected,
                onToggleFavorite = onToggleFavorite,
                onMoveUp = { genresFocusRequester.safeRequestFocus() || contentEntryFocusRequester.safeRequestFocus() },
                onMoveDown = { seriesFirstFocusRequester.safeRequestFocus() },
                onMoveLeftToSideRail = onMoveLeftToSideRail
            )
        }

        // 4. Öne Çıkan Diziler
        item(key = "discover_all_series") {
            DiscoverShelfSection(
                title = "Öne Çıkan Diziler",
                items = seriesItems.take(18),
                isLoading = seriesCatalogState is CatalogUiState.Loading,
                favoriteKeySet = favoriteKeySet,
                isTv = isTv,
                firstItemFocusRequester = seriesFirstFocusRequester,
                onSeeAll = onOpenSeriesTab,
                onContentItemSelected = onContentItemSelected,
                onToggleFavorite = onToggleFavorite,
                onMoveUp = { moviesFirstFocusRequester.safeRequestFocus() },
                onMoveDown = null,
                onMoveLeftToSideRail = onMoveLeftToSideRail
            )
        }
    }
}

@Composable
private fun DiscoverShelfSection(
    title: String,
    items: List<ContentItem>,
    isLoading: Boolean,
    favoriteKeySet: Set<String>,
    isTv: Boolean,
    firstItemFocusRequester: FocusRequester,
    onSeeAll: () -> Unit,
    onContentItemSelected: (ContentItem) -> Unit,
    onToggleFavorite: (ContentItem) -> Unit,
    onMoveUp: (() -> Boolean)? = null,
    onMoveDown: (() -> Boolean)? = null,
    onMoveLeftToSideRail: (() -> Boolean)? = null
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                color = GlassTheme.TextPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Tümünü Gör →",
                color = GlassTheme.AccentCyan,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .tvFocusHighlight(shape = RoundedCornerShape(50), scaleFactor = 1.04f, isTv = isTv)
                    .clip(RoundedCornerShape(50))
                    .clickable(onClick = onSeeAll)
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }

        if (isLoading && items.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(
                    color = GlassTheme.AccentCyan,
                    modifier = Modifier.size(26.dp),
                    strokeWidth = 2.5.dp
                )
            }
        } else if (items.isNotEmpty()) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.onPreviewKeyEvent { ev ->
                    if (isTv && ev.type == KeyEventType.KeyDown) {
                        when (ev.key) {
                            Key.DirectionUp -> onMoveUp?.invoke() ?: false
                            Key.DirectionDown -> onMoveDown?.invoke() ?: false
                            else -> false
                        }
                    } else {
                        false
                    }
                }
            ) {
                itemsIndexed(items, key = { idx, item -> "disc_shelf_${title}_${idx}_${item.id}" }) { idx, item ->
                    val isFav = WatchProgressHelper.extractContentKey(item.detailUrl) in favoriteKeySet
                    FalconPosterCard(
                        contentItem = item,
                        isFavorite = isFav,
                        onClick = { onContentItemSelected(item) },
                        onToggleFavorite = { onToggleFavorite(item) },
                        compact = isTv,
                        modifier = Modifier
                            .width(if (isTv) 104.dp else 118.dp)
                            .then(
                                if (idx == 0) {
                                    Modifier
                                        .focusRequester(firstItemFocusRequester)
                                        .onPreviewKeyEvent { ev ->
                                            if (isTv && ev.type == KeyEventType.KeyDown && ev.key == Key.DirectionLeft) {
                                                onMoveLeftToSideRail?.invoke() ?: false
                                            } else {
                                                false
                                            }
                                        }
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
