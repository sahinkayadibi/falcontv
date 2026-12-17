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
import androidx.compose.ui.graphics.TransformOrigin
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
 * Uygulama açılışında çalışan hafif, GPU hızlandırmalı (~1.15sn) Falcon TV animasyonu.
 * Sadece [graphicsLayer] dönüşümleri kullanır, arka planda ana ekran yüklemesini engellemez
 * ve dokunulduğunda anında geçilebilir.
 */
@Composable
fun SplashAnimationOverlay(
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    val logoProgress = remember { Animatable(0f) }
    val auraScale = remember { Animatable(0.65f) }
    val titleProgress = remember { Animatable(0f) }
    val streakProgress = remember { Animatable(0f) }
    val overlayAlpha = remember { Animatable(1f) }

    val density = LocalDensity.current
    val swoopDistancePx = with(density) { 24.dp.toPx() }
    val titleRisePx = with(density) { 12.dp.toPx() }

    LaunchedEffect(Unit) {
        // 1. Faz: Şahin logosunun kanat çırpar gibi süzülerek girişi + yumuşak aura
        val logoJob = launch {
            logoProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing)
            )
        }
        val auraJob = launch {
            auraScale.animateTo(
                targetValue = 1.18f,
                animationSpec = tween(durationMillis = 680, easing = LinearOutSlowInEasing)
            )
        }
        delay(170)
        // 2. Faz: FALCON TV başlığı ve ışık çizgisi geçişi
        val titleJob = launch {
            titleProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing)
            )
        }
        val streakJob = launch {
            streakProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 440, easing = FastOutSlowInEasing)
            )
        }
        logoJob.join()
        titleJob.join()
        streakJob.join()
        auraJob.join()

        // 3. Faz: Kısa bekleme ve pürüzsüz kapanış
        delay(220)
        overlayAlpha.animateTo(
            targetValue = 0f,
            animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing)
        )
        onFinished()
    }

    SplashVisualContent(
        logoProgress = logoProgress.value,
        auraScale = auraScale.value,
        titleProgress = titleProgress.value,
        streakProgress = streakProgress.value,
        overlayAlpha = overlayAlpha.value,
        swoopDistancePx = swoopDistancePx,
        titleRisePx = titleRisePx,
        onSkip = onFinished,
        modifier = modifier
    )
}

@Composable
private fun SplashVisualContent(
    logoProgress: Float,
    auraScale: Float,
    titleProgress: Float,
    streakProgress: Float,
    overlayAlpha: Float,
    swoopDistancePx: Float,
    titleRisePx: Float,
    onSkip: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val backgroundBrush = remember {
        Brush.verticalGradient(
            colors = listOf(
                Color(0xFF070A16),
                Color(0xFF130E2C),
                Color(0xFF070A16)
            )
        )
    }
    val auraBrush = remember {
        Brush.radialGradient(
            colors = listOf(
                Color(0x5238BDF8),
                Color(0x387C3AED),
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
                Color(0xFFEC4899)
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
                // Hafif radial cyan-violet aura halkası
                Box(
                    modifier = Modifier
                        .size(160.dp)
                        .graphicsLayer {
                            scaleX = auraScale
                            scaleY = auraScale
                            alpha = (logoProgress * 0.9f).coerceIn(0f, 1f)
                        }
                        .clip(CircleShape)
                        .background(auraBrush)
                )

                // Modern yuvarlatılmış Falcon TV logo rozeti
                Box(
                    modifier = Modifier
                        .size(114.dp)
                        .graphicsLayer {
                            val scale = 0.78f + (0.22f * logoProgress)
                            scaleX = scale
                            scaleY = scale
                            translationX = -swoopDistancePx * (1f - logoProgress)
                            alpha = logoProgress
                        }
                        .clip(RoundedCornerShape(28.dp))
                        .border(
                            width = 1.5.dp,
                            brush = rimBrush,
                            shape = RoundedCornerShape(28.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_launcher_background),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Image(
                        painter = painterResource(id = R.drawable.ic_launcher_foreground),
                        contentDescription = "Falcon TV Logo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                scaleX = 1.18f
                                scaleY = 1.18f
                            }
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // FALCON TV başlık satırı
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.graphicsLayer {
                    alpha = titleProgress
                    translationY = titleRisePx * (1f - titleProgress)
                }
            ) {
                Text(
                    text = "FALCON",
                    color = Color.White,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 3.sp
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(7.dp))
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color(0xFF0EA5E9), Color(0xFF7C3AED))
                            )
                        )
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = "TV",
                        color = Color.White,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 1.5.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Şahin kanat izi ışık çizgisi
            Box(
                modifier = Modifier
                    .width(136.dp)
                    .height(3.dp)
                    .graphicsLayer {
                        scaleX = streakProgress.coerceAtLeast(0.01f)
                        alpha = titleProgress
                        transformOrigin = TransformOrigin(0f, 0.5f)
                    }
                    .clip(RoundedCornerShape(50))
                    .background(streakBrush)
            )
        }
    }
}

/**
 * İçerik detayı açılma veya video akışı ayıklama bekleme süreçleri için tam ekran yarı-saydam
 * hafif Falcon TV yükleme katmanı. Sadece GPU [graphicsLayer] kullanır ve bitince bileşimden çıkar.
 */
@Composable
fun FalconLoadingOverlay(
    message: String,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .zIndex(50f)
            .background(Color(0xB8070A16)),
        contentAlignment = Alignment.Center
    ) {
        FalconLoadingBadge(
            message = message,
            compact = false
        )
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
                    painter = painterResource(id = R.drawable.ic_launcher_background),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Image(
                    painter = painterResource(id = R.drawable.ic_launcher_foreground),
                    contentDescription = "Falcon TV",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = 1.18f
                            scaleY = 1.18f
                        }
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
        logoProgress = 1f,
        auraScale = 1.12f,
        titleProgress = 1f,
        streakProgress = 1f,
        overlayAlpha = 1f,
        swoopDistancePx = 0f,
        titleRisePx = 0f,
        onSkip = {}
    )
}

@Preview(name = "Falcon Loading Badge")
@Composable
private fun FalconLoadingBadgePreview() {
    FalconLoadingBadge(message = "Video bağlantısı ayıklanıyor...")
}
