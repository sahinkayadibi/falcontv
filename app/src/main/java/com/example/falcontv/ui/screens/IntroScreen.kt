package com.example.falcontv.ui.screens

import android.content.ContentResolver
import android.net.Uri
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.example.falcontv.R
import kotlinx.coroutines.delay
import android.graphics.Color as AndroidColor

private const val VORTEX_TRIGGER_POSITION_MS = 2_850L
private const val VORTEX_TRANSITION_DURATION_MS = 800
private const val POSITION_POLL_INTERVAL_MS = 33L
private const val INTRO_SAFETY_TIMEOUT_MS = 6_000L
private val VortexTransitionEasing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

@OptIn(UnstableApi::class)
@Composable
fun IntroScreen(
    playIntroSound: Boolean,
    transitionProgress: Animatable<Float, AnimationVector1D>,
    onIntroFinished: () -> Unit
) {
    val context = LocalContext.current
    val latestOnIntroFinished by rememberUpdatedState(onIntroFinished)
    val introFocusRequester = remember { FocusRequester() }
    val initialVolume = remember(playIntroSound) { if (playIntroSound) 1f else 0f }

    var isPlayerReady by remember { mutableStateOf(false) }
    var hasTriggeredTransition by remember { mutableStateOf(false) }
    var hasFinished by remember { mutableStateOf(false) }
    var isPlayerReleased by remember { mutableStateOf(false) }

    val exoPlayer = remember(context) {
        ExoPlayer.Builder(context).build().apply {
            val rawUri = Uri.Builder()
                .scheme(ContentResolver.SCHEME_ANDROID_RESOURCE)
                .authority(context.packageName)
                .appendPath(R.raw.falcon_intro.toString())
                .build()
            setMediaItem(MediaItem.fromUri(rawUri))
            repeatMode = Player.REPEAT_MODE_OFF
            volume = initialVolume
            playWhenReady = true
            prepare()
        }
    }

    fun releasePlayerSafely() {
        if (!isPlayerReleased) {
            isPlayerReleased = true
            runCatching { exoPlayer.stop() }
            runCatching { exoPlayer.release() }
        }
    }

    fun triggerVortexTransition() {
        if (!hasTriggeredTransition && !hasFinished) {
            hasTriggeredTransition = true
        }
    }

    fun finishIntroSafely() {
        if (!hasFinished) {
            hasFinished = true
            releasePlayerSafely()
            latestOnIntroFinished()
        }
    }

    // Fire TV D-Pad odağını intro katmanında kilitle
    LaunchedEffect(Unit) {
        repeat(4) { attempt ->
            if (introFocusRequester.safeRequestFocus()) return@LaunchedEffect
            delay(if (attempt == 0) 30L else 50L)
        }
    }

    // Geri tuşu ile erken atlama / güvenli çıkış (arka plandaki çıkış diyaloğunu tetiklemeden)
    BackHandler(enabled = !hasFinished) {
        triggerVortexTransition()
    }

    // Hata veya beklenmedik takılmaya karşı güvenlik zaman aşımı (siyah ekranda kalmayı önler)
    LaunchedEffect(Unit) {
        delay(INTRO_SAFETY_TIMEOUT_MS)
        if (!hasTriggeredTransition && !hasFinished) {
            triggerVortexTransition()
        }
        delay(VORTEX_TRANSITION_DURATION_MS + 400L)
        if (!hasFinished) {
            finishIntroSafely()
        }
    }

    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                when (playbackState) {
                    Player.STATE_READY -> {
                        isPlayerReady = true
                    }
                    Player.STATE_ENDED -> {
                        triggerVortexTransition()
                    }
                }
            }

            override fun onIsPlayingChanged(isPlaying: Boolean) {
                if (isPlaying) {
                    isPlayerReady = true
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                triggerVortexTransition()
            }
        }
        exoPlayer.addListener(listener)

        onDispose {
            exoPlayer.removeListener(listener)
            releasePlayerSafely()
        }
    }

    // Video STATE_READY / oynatılırken gerçek zamanlı currentPosition kontrolü (2850 ms girdap anı)
    LaunchedEffect(exoPlayer, isPlayerReady) {
        if (!isPlayerReady) return@LaunchedEffect
        while (!hasTriggeredTransition && !hasFinished && !isPlayerReleased) {
            val state = exoPlayer.playbackState
            val positionMs = exoPlayer.currentPosition
            if (state == Player.STATE_ENDED ||
                ((exoPlayer.isPlaying || state == Player.STATE_READY) && positionMs >= VORTEX_TRIGGER_POSITION_MS)
            ) {
                triggerVortexTransition()
                break
            }
            delay(POSITION_POLL_INTERVAL_MS)
        }
    }

    // 2850 ms -> 3650 ms eşzamanlı 800 ms girdap geçişi + ses fade-out
    LaunchedEffect(hasTriggeredTransition) {
        if (!hasTriggeredTransition) return@LaunchedEffect
        transitionProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(
                durationMillis = VORTEX_TRANSITION_DURATION_MS,
                easing = VortexTransitionEasing
            )
        ) {
            if (!isPlayerReleased && initialVolume > 0f) {
                runCatching {
                    exoPlayer.volume = (initialVolume * (1f - value)).coerceIn(0f, 1f)
                }
            }
        }
        if (!isPlayerReleased) {
            runCatching { exoPlayer.volume = 0f }
        }
        finishIntroSafely()
    }

    // Dış odak & dokunma kalkanı (intro oynarken alt katmandaki görünmez ana sayfaya sızıntıyı önler)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .clipToBounds()
            .focusRequester(introFocusRequester)
            .focusProperties {
                up = FocusRequester.Cancel
                down = FocusRequester.Cancel
                left = FocusRequester.Cancel
                right = FocusRequester.Cancel
                next = FocusRequester.Cancel
                previous = FocusRequester.Cancel
            }
            .focusable()
            .onPreviewKeyEvent { keyEvent ->
                when (keyEvent.key) {
                    Key.DirectionUp,
                    Key.DirectionDown,
                    Key.DirectionLeft,
                    Key.DirectionRight,
                    Key.DirectionCenter,
                    Key.Enter,
                    Key.NumPadEnter,
                    Key.Spacebar,
                    Key.Tab,
                    Key.PageUp,
                    Key.PageDown -> true
                    else -> false
                }
            }
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        awaitPointerEvent(PointerEventPass.Initial)
                            .changes
                            .forEach { it.consume() }
                    }
                }
            }
    ) {
        // Yalnızca video + #000000 zemin; animasyon sırasında sadece graphicsLayer güncellenir
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val progress = transitionProgress.value
                    val scale = 1.0f + (0.12f * progress)
                    scaleX = scale
                    scaleY = scale
                    alpha = 1.0f - progress
                }
                .background(Color.Black)
        ) {
            AndroidView(
                factory = { ctx ->
                    (LayoutInflater.from(ctx).inflate(R.layout.view_intro_player, null, false) as PlayerView).apply {
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                        player = exoPlayer
                        useController = false
                        resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                        setShutterBackgroundColor(AndroidColor.BLACK)
                        setBackgroundColor(AndroidColor.BLACK)
                        isFocusable = false
                        isFocusableInTouchMode = false
                        descendantFocusability = ViewGroup.FOCUS_BLOCK_DESCENDANTS
                    }
                },
                onRelease = { playerView ->
                    playerView.player = null
                },
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}
