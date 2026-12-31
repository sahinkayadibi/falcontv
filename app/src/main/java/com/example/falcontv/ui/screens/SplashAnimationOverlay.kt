package com.example.falcontv.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.falcontv.R
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Uygulama açılışında 1 saniyeden kısa süren (~800 ms), koyu zemin üzerinde Falcon TV logosunun
 * hafifçe parlayıp (`scale` + `alpha`) ana sayfaya aktığı minimalist açılış geçişi.
 * Yalnızca GPU hızlandırmalı [graphicsLayer] dönüşümleri kullanır, arka planda ana sayfa
 * veri yüklemesini kesinlikle bekletmez ve dokunma/tuş ile anında geçilebilir.
 */
@Composable
fun SplashAnimationOverlay(
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    val logoScale = remember { Animatable(0.86f) }
    val logoAlpha = remember { Animatable(0f) }
    val glowScale = remember { Animatable(0.72f) }
    val glowAlpha = remember { Animatable(0f) }
    val titleAlpha = remember { Animatable(0f) }
    val overlayAlpha = remember { Animatable(1f) }

    LaunchedEffect(Unit) {
        // 1. Faz (0..380 ms): Koyu zemin üzerinde logo hafifçe parlayarak görünür (scale + alpha)
        val scaleInJob = launch {
            logoScale.animateTo(
                targetValue = 1.0f,
                animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing)
            )
        }
        val alphaInJob = launch {
            logoAlpha.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 320, easing = LinearOutSlowInEasing)
            )
        }
        val glowScaleJob = launch {
            glowScale.animateTo(
                targetValue = 1.18f,
                animationSpec = tween(durationMillis = 480, easing = LinearOutSlowInEasing)
            )
        }
        val glowAlphaJob = launch {
            glowAlpha.animateTo(
                targetValue = 0.88f,
                animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing)
            )
        }
        val titleJob = launch {
            delay(110L)
            titleAlpha.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 250, easing = FastOutSlowInEasing)
            )
        }

        scaleInJob.join()
        alphaInJob.join()
        titleJob.join()

        // 2. Faz (380..560 ms): Kısa parlama nefesi (180 ms)
        val breathJob = launch {
            logoScale.animateTo(
                targetValue = 1.04f,
                animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing)
            )
        }
        glowScaleJob.join()
        glowAlphaJob.join()
        breathJob.join()

        // 3. Faz (560..800 ms): Hafif ileri süzülerek ana sayfaya pürüzsüz geçiş (240 ms)
        val exitScaleJob = launch {
            logoScale.animateTo(
                targetValue = 1.10f,
                animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing)
            )
        }
        val exitGlowJob = launch {
            glowAlpha.animateTo(
                targetValue = 0f,
                animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing)
            )
        }
        val exitOverlayJob = launch {
            overlayAlpha.animateTo(
                targetValue = 0f,
                animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing)
            )
        }
        exitScaleJob.join()
        exitGlowJob.join()
        exitOverlayJob.join()
        onFinished()
    }

    SplashVisualContent(
        logoScale = logoScale.value,
        logoAlpha = logoAlpha.value,
        glowScale = glowScale.value,
        glowAlpha = glowAlpha.value,
        titleAlpha = titleAlpha.value,
        overlayAlpha = overlayAlpha.value,
        onSkip = onFinished,
        modifier = modifier
    )
}

@Composable
private fun SplashVisualContent(
    logoScale: Float,
    logoAlpha: Float,
    glowScale: Float,
    glowAlpha: Float,
    titleAlpha: Float,
    overlayAlpha: Float,
    onSkip: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val backgroundBrush = remember {
        Brush.verticalGradient(
            colors = listOf(
                Color(0xFF070810),
                Color(0xFF0E0B1D),
                Color(0xFF070810)
            )
        )
    }
    val glowBrush = remember {
        Brush.radialGradient(
            colors = listOf(
                Color(0x668B5CF6),
                Color(0x2E38BDF8),
                Color.Transparent
            )
        )
    }
    val rimBrush = remember {
        Brush.linearGradient(
            colors = listOf(
                Color(0xFF38BDF8).copy(alpha = 0.85f),
                Color(0xFF8B5CF6),
                Color(0xFFC4B5FD).copy(alpha = 0.75f)
            )
        )
    }

    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        focusRequester.safeRequestFocus()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .zIndex(99f)
            .graphicsLayer { alpha = overlayAlpha }
            .background(backgroundBrush)
            .focusRequester(focusRequester)
            .onPreviewKeyEvent { keyEvent ->
                if (keyEvent.type == KeyEventType.KeyDown) {
                    when (keyEvent.key) {
                        Key.DirectionCenter,
                        Key.Enter,
                        Key.NumPadEnter,
                        Key.Back,
                        Key.Escape -> {
                            onSkip()
                            true
                        }
                        else -> false
                    }
                } else {
                    false
                }
            }
            .focusable()
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onSkip
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier.size(164.dp),
                contentAlignment = Alignment.Center
            ) {
                // Yumuşak mor-camgöbeği parlama halkası
                Box(
                    modifier = Modifier
                        .size(164.dp)
                        .graphicsLayer {
                            scaleX = glowScale
                            scaleY = glowScale
                            alpha = glowAlpha.coerceIn(0f, 1f)
                        }
                        .clip(CircleShape)
                        .background(glowBrush)
                )

                // Minimalist yuvarlatılmış Falcon TV logosu
                Box(
                    modifier = Modifier
                        .size(108.dp)
                        .graphicsLayer {
                            scaleX = logoScale
                            scaleY = logoScale
                            alpha = logoAlpha.coerceIn(0f, 1f)
                        }
                        .clip(RoundedCornerShape(26.dp))
                        .border(
                            width = 1.5.dp,
                            brush = rimBrush,
                            shape = RoundedCornerShape(26.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_falcon_entry_logo),
                        contentDescription = "Falcon TV Logo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Minimalist FALCON TV yazısı
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp),
                modifier = Modifier.graphicsLayer {
                    alpha = titleAlpha.coerceIn(0f, 1f)
                    val textScale = 0.96f + (0.04f * titleAlpha.coerceIn(0f, 1f))
                    scaleX = textScale
                    scaleY = textScale
                }
            ) {
                Text(
                    text = "FALCON",
                    color = Color.White,
                    fontSize = 23.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 3.2.sp
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0xFF8B5CF6))
                        .padding(horizontal = 7.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = "TV",
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 1.4.sp
                    )
                }
            }
        }
    }
}

/**
 * İçerik detayı açılma veya video akışı ayıklama bekleme süreçleri için tam ekran opak
 * hafif Falcon TV yükleme katmanı. Sadece GPU [graphicsLayer] kullanır ve bitince bileşimden çıkar.
 */
@Composable
fun FalconLoadingOverlay(
    message: String,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "falcon_loading")
    val pulse by infiniteTransition.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.04f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "falcon_pulse"
    )
    val streakSlide by infiniteTransition.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1050, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "falcon_streak"
    )

    val streakBrush = remember {
        Brush.horizontalGradient(
            colors = listOf(
                Color.Transparent,
                Color(0xFF38BDF8),
                Color(0xFF8B5CF6),
                Color(0xFFEC4899),
                Color.Transparent
            )
        )
    }

    val density = LocalDensity.current
    val trackWidthPx = with(density) { 160.dp.toPx() }

    Box(
        modifier = modifier
            .fillMaxSize()
            .zIndex(50f)
            .background(Color(0xFF0C0B10))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {}
            ),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(id = R.drawable.ic_falcon_entry_logo),
            contentDescription = "Falcon TV Logo",
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = 72.dp)
                .graphicsLayer {
                    scaleX = pulse
                    scaleY = pulse
                }
        )

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 56.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .width(160.dp)
                    .height(3.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Color.White.copy(alpha = 0.10f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .width(160.dp * 0.62f)
                        .graphicsLayer {
                            translationX = streakSlide * trackWidthPx
                        }
                        .clip(RoundedCornerShape(50))
                        .background(streakBrush)
                )
            }

            if (message.isNotBlank()) {
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = message,
                    color = Color.White.copy(alpha = 0.92f),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * Video oynatıcı tamponlama/kaynak geçişi ve yükleme katmanı içinde kullanılan
 * ultra hafif, GPU hızlandırmalı Falcon TV animasyon rozeti.
 */
@Composable
fun FalconLoadingBadge(
    message: String,
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "falcon_loading")
    val pulse by infiniteTransition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 850, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "falcon_pulse"
    )
    val streakSlide by infiniteTransition.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1050, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "falcon_streak"
    )

    val auraBrush = remember {
        Brush.radialGradient(
            colors = listOf(
                Color(0x6638BDF8),
                Color(0x447C3AED),
                Color.Transparent
            )
        )
    }
    val rimBrush = remember {
        Brush.linearGradient(
            colors = listOf(
                Color(0xFF38BDF8),
                Color(0xFF8B5CF6),
                Color(0xFFEC4899)
            )
        )
    }
    val streakBrush = remember {
        Brush.horizontalGradient(
            colors = listOf(
                Color.Transparent,
                Color(0xFF38BDF8),
                Color(0xFF8B5CF6),
                Color(0xFFEC4899),
                Color.Transparent
            )
        )
    }

    val logoSize = if (compact) 54.dp else 66.dp
    val auraSize = if (compact) 80.dp else 96.dp
    val trackWidth = if (compact) 88.dp else 112.dp
    val density = LocalDensity.current
    val trackWidthPx = with(density) { trackWidth.toPx() }

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(22.dp))
            .background(Color(0xE80C1022))
            .border(
                width = 1.dp,
                color = Color(0x408B5CF6),
                shape = RoundedCornerShape(22.dp)
            )
            .padding(
                horizontal = if (compact) 22.dp else 28.dp,
                vertical = if (compact) 16.dp else 20.dp
            ),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier.size(auraSize),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(auraSize)
                    .graphicsLayer {
                        scaleX = pulse * 1.08f
                        scaleY = pulse * 1.08f
                        alpha = 0.45f + ((pulse - 0.94f) / 0.11f) * 0.45f
                    }
                    .clip(CircleShape)
                    .background(auraBrush)
            )
            Box(
                modifier = Modifier
                    .size(logoSize)
                    .graphicsLayer {
                        scaleX = pulse
                        scaleY = pulse
                    }
                    .clip(RoundedCornerShape(if (compact) 16.dp else 18.dp))
                    .border(
                        width = 1.25.dp,
                        brush = rimBrush,
                        shape = RoundedCornerShape(if (compact) 16.dp else 18.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_falcon_entry_logo),
                    contentDescription = "Falcon TV",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        Spacer(modifier = Modifier.height(if (compact) 8.dp else 10.dp))

        // Kayan şahin ışık çizgisi
        Box(
            modifier = Modifier
                .width(trackWidth)
                .height(3.dp)
                .clip(RoundedCornerShape(50))
                .background(Color.White.copy(alpha = 0.10f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .width(trackWidth * 0.62f)
                    .graphicsLayer {
                        translationX = streakSlide * trackWidthPx
                    }
                    .clip(RoundedCornerShape(50))
                    .background(streakBrush)
            )
        }

        if (message.isNotBlank()) {
            Spacer(modifier = Modifier.height(if (compact) 8.dp else 10.dp))
            Text(
                text = message,
                color = Color.White.copy(alpha = 0.92f),
                fontSize = if (compact) 12.sp else 13.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Preview(name = "Falcon TV Splash", showSystemUi = true)
@Composable
private fun SplashAnimationPreview() {
    SplashVisualContent(
        logoScale = 1f,
        logoAlpha = 1f,
        glowScale = 1.14f,
        glowAlpha = 0.85f,
        titleAlpha = 1f,
        overlayAlpha = 1f,
        onSkip = {}
    )
}

@Preview(name = "Falcon Loading Badge")
@Composable
private fun FalconLoadingBadgePreview() {
    FalconLoadingBadge(message = "Video bağlantısı ayıklanıyor...")
}
