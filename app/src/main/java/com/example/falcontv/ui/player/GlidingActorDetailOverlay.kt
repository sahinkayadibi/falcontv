package com.example.falcontv.ui.player

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import com.example.falcontv.data.tmdb.BiographyTranslator
import com.example.falcontv.ui.screens.tvFocusHighlight
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.falcontv.data.tmdb.TmdbCastMember
import com.example.falcontv.data.tmdb.TmdbPersonDetailResponse
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin

private val GlideAxisXEasing = CubicBezierEasing(0.18f, 1f, 0.34f, 1f)
private val GlideAxisYEasing = CubicBezierEasing(0.28f, 0.90f, 0.42f, 1f)

/**
 * Floating actor detail overlay that glides smoothly from the tapped/selected actor card bounds
 * to the center of the screen using GPU-only [graphicsLayer] transforms (no layout animation,
 * no blur/RenderEffect) for 60fps performance on Fire TV Stick and mobile devices.
 */
@Composable
internal fun GlidingActorDetailOverlay(
    actor: TmdbCastMember,
    actorDetail: TmdbPersonDetailResponse?,
    isLoading: Boolean,
    hasError: Boolean,
    isTv: Boolean,
    isLandscape: Boolean,
    startBounds: Rect?,
    rootSizePx: IntSize,
    progress: Float,
    isClosing: Boolean,
    onClose: () -> Unit,
    onPlayKeyDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val configuration = LocalConfiguration.current
    val screenWidthDp = configuration.screenWidthDp.dp
    val screenHeightDp = configuration.screenHeightDp.dp
    val clampedProgress = progress.coerceIn(0f, 1f)

    val bioScrollState = rememberScrollState()
    val scrollScope = rememberCoroutineScope()
    val cardFocusRequester = remember { FocusRequester() }

    LaunchedEffect(actor.id) {
        bioScrollState.scrollTo(0)
        if (isTv) {
            delay(40L)
            runCatching { cardFocusRequester.requestFocus() }
        }
    }

    val cardWidthDp = when {
        isTv -> (screenWidthDp * 0.56f).coerceIn(440.dp, 620.dp)
        isLandscape -> (screenWidthDp * 0.74f).coerceIn(360.dp, 540.dp)
        else -> (screenWidthDp * 0.80f).coerceIn(280.dp, 390.dp)
    }
    val cardMaxHeightDp = when {
        isTv -> (screenHeightDp * 0.72f).coerceIn(320.dp, 520.dp)
        isLandscape -> (screenHeightDp * 0.78f).coerceIn(230.dp, 380.dp)
        else -> (screenHeightDp * 0.72f).coerceIn(300.dp, 520.dp)
    }

    // Detail rows/biography fade in smoothly after card approaches center, and fade out early on collapse
    val detailBodyAlpha = if (isClosing) {
        ((clampedProgress - 0.42f) / 0.32f).coerceIn(0f, 1f)
    } else {
        ((clampedProgress - 0.35f) / 0.45f).coerceIn(0f, 1f)
    }

    val cardShape = RoundedCornerShape(20.dp)
    val themePrimary = MaterialTheme.colorScheme.primary
    val themeSecondary = MaterialTheme.colorScheme.secondary
    val borderBrush = remember(themePrimary, themeSecondary) {
        Brush.linearGradient(
            colors = listOf(
                themePrimary.copy(alpha = 0.72f),
                themeSecondary.copy(alpha = 0.72f)
            )
        )
    }
    val arcLiftPx = with(density) { 10.dp.toPx() }
    val scrollStepPx = with(density) { 72.dp.toPx().toInt() }

    val initials = remember(actor.name) {
        actor.name
            .trim()
            .split(Regex("\\s+"))
            .filter { it.isNotEmpty() }
            .take(2)
            .joinToString("") { it.first().uppercaseChar().toString() }
    }

    val matchingDetail = actorDetail?.takeIf { it.id == actor.id }
    val highResPhotoUrl = matchingDetail?.fullProfileUrl?.takeIf { it.isNotBlank() }
        ?: actor.fullProfileUrl

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.56f * clampedProgress))
            .pointerInput(onClose) {
                detectTapGestures(onTap = { onClose() })
            }
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .width(cardWidthDp)
                .heightIn(max = cardMaxHeightDp)
                .graphicsLayer {
                    val p = clampedProgress
                    val pX = GlideAxisXEasing.transform(p)
                    val pY = GlideAxisYEasing.transform(p)
                    val cardW = size.width.coerceAtLeast(1f)
                    val cardH = size.height.coerceAtLeast(1f)
                    val rootW = rootSizePx.width.toFloat().coerceAtLeast(cardW)
                    val rootH = rootSizePx.height.toFloat().coerceAtLeast(cardH)
                    val endCenterX = rootW * 0.5f
                    val endCenterY = rootH * 0.5f

                    val bounds = startBounds
                    val hasValidStartBounds = bounds != null &&
                        bounds.width > 1f &&
                        bounds.height > 1f &&
                        bounds.right > 0f &&
                        bounds.left < rootW &&
                        bounds.bottom > 0f &&
                        bounds.top < rootH

                    val startCenterX = if (hasValidStartBounds) bounds!!.center.x else rootW * 0.5f
                    val startCenterY = if (hasValidStartBounds) bounds!!.center.y else rootH * 0.14f
                    val startScaleX = if (hasValidStartBounds) {
                        (bounds!!.width / cardW).coerceIn(0.22f, 0.85f)
                    } else {
                        0.36f
                    }
                    val startScaleY = if (hasValidStartBounds) {
                        (bounds!!.height / cardH).coerceIn(0.18f, 0.85f)
                    } else {
                        0.30f
                    }

                    val midFlightBump = sin(p * PI).toFloat()
                    translationX = (startCenterX - endCenterX) * (1f - pX)
                    translationY = (startCenterY - endCenterY) * (1f - pY) - (arcLiftPx * midFlightBump)
                    scaleX = startScaleX + (1f - startScaleX) * p + (0.02f * midFlightBump)
                    scaleY = startScaleY + (1f - startScaleY) * p + (0.02f * midFlightBump)
                    alpha = if (hasValidStartBounds) {
                        (p / 0.16f).coerceIn(0f, 1f)
                    } else {
                        p
                    }
                    shadowElevation = (6.dp.toPx() + 18.dp.toPx() * p + 6.dp.toPx() * midFlightBump)
                    shape = cardShape
                    clip = true
                }
                .background(Color(0xFF0B1022).copy(alpha = 0.92f), cardShape)
                .border(BorderStroke(1.dp, borderBrush), cardShape)
                .pointerInput(Unit) {
                    detectTapGestures(onTap = {})
                }
                .focusRequester(cardFocusRequester)
                .focusable()
                .onPreviewKeyEvent { keyEvent ->
                    val nativeKeyCode = keyEvent.nativeKeyEvent.keyCode
                    val isKeyDown = keyEvent.type == KeyEventType.KeyDown ||
                        keyEvent.nativeKeyEvent.action == android.view.KeyEvent.ACTION_DOWN
                    if (!isKeyDown) return@onPreviewKeyEvent false

                    val isPlayOrPlayPause = keyEvent.key == Key.MediaPlay ||
                        keyEvent.key == Key.MediaPlayPause ||
                        nativeKeyCode == android.view.KeyEvent.KEYCODE_MEDIA_PLAY ||
                        nativeKeyCode == android.view.KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE
                    if (isPlayOrPlayPause) {
                        onPlayKeyDismiss()
                        return@onPreviewKeyEvent true
                    }

                    val isBackKey = keyEvent.key == Key.Back ||
                        keyEvent.key == Key.Escape ||
                        nativeKeyCode == android.view.KeyEvent.KEYCODE_BACK ||
                        nativeKeyCode == android.view.KeyEvent.KEYCODE_ESCAPE
                    if (isBackKey) {
                        onClose()
                        return@onPreviewKeyEvent true
                    }

                    when (keyEvent.key) {
                        Key.DirectionDown -> {
                            scrollScope.launch {
                                val next = (bioScrollState.value + scrollStepPx)
                                    .coerceAtMost(bioScrollState.maxValue)
                                bioScrollState.animateScrollTo(next)
                            }
                            true
                        }
                        Key.DirectionUp -> {
                            scrollScope.launch {
                                val next = (bioScrollState.value - scrollStepPx).coerceAtLeast(0)
                                bioScrollState.animateScrollTo(next)
                            }
                            true
                        }
                        Key.DirectionLeft, Key.DirectionRight -> true
                        else -> false
                    }
                }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(if (isTv) 20.dp else 18.dp)
            ) {
                // Header: Always visible from progress = 0f so the card morph feels seamless
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    val photoSize = if (isTv) 72.dp else 62.dp
                    if (highResPhotoUrl.isNotBlank()) {
                        AsyncImage(
                            model = highResPhotoUrl,
                            contentDescription = actor.name,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(photoSize)
                                .clip(CircleShape)
                                .border(1.5.dp, borderBrush, CircleShape)
                                .background(Color.White.copy(alpha = 0.08f))
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(photoSize)
                                .clip(CircleShape)
                                .border(1.5.dp, borderBrush, CircleShape)
                                .background(themePrimary.copy(alpha = 0.28f)),
                            contentAlignment = Alignment.Center
                        ) {
                            if (initials.isNotEmpty()) {
                                Text(
                                    text = initials,
                                    color = Color.White,
                                    fontSize = if (isTv) 20.sp else 17.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Default.Person,
                                    contentDescription = null,
                                    tint = Color.White.copy(alpha = 0.80f),
                                    modifier = Modifier.size(30.dp)
                                )
                            }
                        }
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = actor.name,
                            color = Color.White,
                            fontSize = if (isTv) 20.sp else 17.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        val charName = actor.character?.trim().orEmpty()
                        if (charName.isNotBlank()) {
                            Text(
                                text = charName,
                                color = themePrimary,
                                fontSize = if (isTv) 14.sp else 12.5.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    if (!isTv) {
                        Surface(
                            shape = CircleShape,
                            color = Color.White.copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f)),
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = onClose
                                )
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Kapat",
                                    tint = Color.White.copy(alpha = 0.90f),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                HorizontalDivider(
                    color = Color.White.copy(alpha = 0.14f * detailBodyAlpha)
                )
                Spacer(modifier = Modifier.height(12.dp))

                // Scrollable detail content with early/late alpha transition
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .graphicsLayer { alpha = detailBodyAlpha }
                        .verticalScroll(bioScrollState),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (isLoading) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 28.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                CircularProgressIndicator(
                                    color = themePrimary,
                                    strokeWidth = 2.5.dp,
                                    modifier = Modifier.size(28.dp)
                                )
                                Text(
                                    text = "Oyuncu bilgileri yükleniyor...",
                                    color = Color.White.copy(alpha = 0.68f),
                                    fontSize = 12.sp
                                )
                            }
                        }
                    } else if (matchingDetail != null) {
                        val birthText = formatActorBirthdayTr(matchingDetail.birthday)
                        val ageText = calculateActorAge(matchingDetail.birthday)
                        val birthSummary = buildString {
                            if (birthText.isNotBlank()) {
                                append(birthText)
                                if (ageText.isNotBlank()) append(" ($ageText)")
                            }
                        }
                        val placeOfBirth = matchingDetail.placeOfBirth?.trim().orEmpty()
                        val biography = matchingDetail.biography?.trim().orEmpty()

                        val topCredits = remember(matchingDetail) {
                            matchingDetail.combinedCredits?.cast.orEmpty()
                                .filter { !it.displayTitle.isNullOrBlank() }
                                .sortedByDescending { it.popularity ?: 0.0 }
                                .distinctBy { it.displayTitle }
                                .take(5)
                        }

                        if (birthSummary.isNotBlank() || placeOfBirth.isNotBlank()) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                if (birthSummary.isNotBlank()) {
                                    ActorMetaInfoRow(
                                        label = "Doğum Tarihi",
                                        value = birthSummary,
                                        isTv = isTv
                                    )
                                }
                                if (placeOfBirth.isNotBlank()) {
                                    ActorMetaInfoRow(
                                        label = "Doğum Yeri",
                                        value = placeOfBirth,
                                        isTv = isTv
                                    )
                                }
                            }
                        }

                        if (biography.isNotBlank()) {
                            // Çeviri durumu için değişkenler
                            var isTranslating by remember(matchingDetail.id) { mutableStateOf(false) }
                            var translatedBio by remember(matchingDetail.id) { mutableStateOf<String?>(null) }
                            var showTranslated by remember(matchingDetail.id) { mutableStateOf(false) }
                            var translationError by remember(matchingDetail.id) { mutableStateOf(false) }
                            val scope = rememberCoroutineScope()
                            val isTr = remember(biography) { BiographyTranslator.isProbablyTurkish(biography) }

                            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Biyografi",
                                        color = themePrimary,
                                        fontSize = if (isTv) 13.sp else 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    
                                    if (!isTr) {
                                        val interactionSource = remember { MutableInteractionSource() }
                                        val isFocused by interactionSource.collectIsFocusedAsState()
                                        
                                        Row(
                                            modifier = Modifier
                                                .tvFocusHighlight(shape = RoundedCornerShape(50), scaleFactor = 1.04f, isTv = isTv)
                                                .focusable(interactionSource = interactionSource)
                                                .clip(RoundedCornerShape(50))
                                                .background(
                                                    if (isFocused) themePrimary.copy(alpha = 0.22f)
                                                    else themePrimary.copy(alpha = 0.10f)
                                                )
                                                .border(
                                                    width = 1.dp,
                                                    color = themePrimary.copy(alpha = 0.55f),
                                                    shape = RoundedCornerShape(50)
                                                )
                                                .clickable(
                                                    interactionSource = interactionSource,
                                                    indication = null,
                                                    enabled = !isTranslating
                                                ) {
                                                    if (translatedBio != null) {
                                                        showTranslated = !showTranslated
                                                    } else {
                                                        isTranslating = true
                                                        translationError = false
                                                        scope.launch {
                                                            val result = BiographyTranslator.translate(biography, matchingDetail.id.toString())
                                                            result.onSuccess {
                                                                translatedBio = it
                                                                showTranslated = true
                                                                isTranslating = false
                                                            }.onFailure {
                                                                translationError = true
                                                                isTranslating = false
                                                            }
                                                        }
                                                    }
                                                }
                                                .padding(horizontal = 8.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            if (isTranslating) {
                                                CircularProgressIndicator(
                                                    color = themePrimary,
                                                    strokeWidth = 1.5.dp,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                                Text(
                                                    text = "Çevriliyor...",
                                                    color = Color.White.copy(alpha = 0.9f),
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Medium
                                                )
                                            } else {
                                                Icon(
                                                    imageVector = Icons.Rounded.Translate,
                                                    contentDescription = "Çevir",
                                                    tint = Color.White.copy(alpha = 0.9f),
                                                    modifier = Modifier.size(14.dp)
                                                )
                                                Text(
                                                    text = if (showTranslated) "Orijinali Göster" else "Türkçeye Çevir",
                                                    color = Color.White.copy(alpha = 0.9f),
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Medium
                                                )
                                            }
                                        }
                                    }
                                }
                                
                                if (translationError) {
                                    Text(
                                        text = "Çeviri alınamadı, tekrar dene",
                                        color = Color(0xFFF87171),
                                        fontSize = 11.sp
                                    )
                                }

                                Crossfade(targetState = if (showTranslated) translatedBio else biography, label = "bioCrossfade") { textToShow ->
                                    Text(
                                        text = textToShow ?: biography,
                                        color = Color.White.copy(alpha = 0.88f),
                                        fontSize = if (isTv) 13.5.sp else 12.5.sp,
                                        lineHeight = if (isTv) 20.sp else 18.sp
                                    )
                                }
                            }
                        } else if (birthSummary.isBlank() && placeOfBirth.isBlank() && topCredits.isEmpty()) {
                            Text(
                                text = "Bu oyuncu için ek biyografi bilgisi bulunamadı.",
                                color = Color.White.copy(alpha = 0.68f),
                                fontSize = if (isTv) 13.5.sp else 12.5.sp
                            )
                        }

                        if (topCredits.isNotEmpty()) {
                            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                Text(
                                    text = "Öne Çıkan Yapımlar",
                                    color = themePrimary,
                                    fontSize = if (isTv) 13.sp else 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    topCredits.forEach { credit ->
                                        val yearStr = credit.releaseYear.ifBlank { "" }
                                        Text(
                                            text = "• ${credit.displayTitle}${if (yearStr.isNotBlank()) " ($yearStr)" else ""}",
                                            color = Color.White.copy(alpha = 0.90f),
                                            fontSize = if (isTv) 13.sp else 12.sp,
                                            lineHeight = if (isTv) 18.sp else 16.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        Text(
                            text = if (hasError) {
                                "Oyuncu detay bilgisi şu anda alınamadı."
                            } else {
                                "Bu oyuncu için ek biyografi bilgisi bulunamadı."
                            },
                            color = Color.White.copy(alpha = 0.70f),
                            fontSize = if (isTv) 13.5.sp else 12.5.sp
                        )
                    }
                }

                if (isTv) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = if (bioScrollState.maxValue > 0) {
                            "▲▼ Kaydır  •  Geri: Kapat  •  Play: İzlemeye Devam"
                        } else {
                            "Geri: Kapat  •  Play: İzlemeye Devam"
                        },
                        color = Color.White.copy(alpha = 0.48f * detailBodyAlpha),
                        fontSize = 10.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun ActorMetaInfoRow(
    label: String,
    value: String,
    isTv: Boolean
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = "$label:",
            color = Color.White.copy(alpha = 0.60f),
            fontSize = if (isTv) 12.5.sp else 11.5.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
        Text(
            text = value,
            color = Color.White.copy(alpha = 0.92f),
            fontSize = if (isTv) 12.5.sp else 11.5.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
    }
}

private fun formatActorBirthdayTr(birthday: String?): String {
    if (birthday.isNullOrBlank()) return ""
    val trimmed = birthday.trim()
    val parts = trimmed.split("-")
    return if (parts.size >= 3 && parts[0].length == 4) {
        "${parts[2].padStart(2, '0')}.${parts[1].padStart(2, '0')}.${parts[0]}"
    } else {
        trimmed
    }
}

private fun calculateActorAge(birthday: String?): String {
    if (birthday.isNullOrBlank()) return ""
    return runCatching {
        val parts = birthday.trim().split("-")
        if (parts.size >= 3) {
            val birthYear = parts[0].toInt()
            val birthMonth = parts[1].toInt()
            val birthDay = parts[2].toInt()
            val today = java.util.Calendar.getInstance()
            var age = today.get(java.util.Calendar.YEAR) - birthYear
            val currentMonth = today.get(java.util.Calendar.MONTH) + 1
            val currentDay = today.get(java.util.Calendar.DAY_OF_MONTH)
            if (currentMonth < birthMonth || (currentMonth == birthMonth && currentDay < birthDay)) {
                age--
            }
            if (age in 0..120) "$age yaş" else ""
        } else ""
    }.getOrDefault("")
}
