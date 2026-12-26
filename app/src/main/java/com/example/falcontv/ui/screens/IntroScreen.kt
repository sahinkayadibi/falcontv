package com.example.falcontv.ui.screens

import android.content.res.Configuration
import androidx.annotation.OptIn
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.example.falcontv.R
import kotlinx.coroutines.delay

@OptIn(UnstableApi::class)
@Composable
fun IntroScreen(
    playIntroSound: Boolean,
    onIntroFinished: () -> Unit
) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current

    var hasStarted by remember { mutableStateOf(false) }
    var isZooming by remember { mutableStateOf(false) }
    var isFinished by remember { mutableStateOf(false) }

    val zoomAnim = remember { Animatable(0f) }

    // Fallback: If video does not start within 3 seconds, exit.
    LaunchedEffect(Unit) {
        delay(3000)
        if (!hasStarted && !isFinished) {
            isFinished = true
            onIntroFinished()
        }
    }

    val exoPlayer = remember {
        ExoPlayer.Builder(context).build().apply {
            val uri = android.net.Uri.parse("android.resource://${context.packageName}/${R.raw.falcon_intro}")
            setMediaItem(MediaItem.fromUri(uri))
            setPlaybackSpeed(1.8f)
            volume = if (playIntroSound) 0.7f else 0f
            prepare()
            playWhenReady = true
        }
    }

    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_READY) {
                    hasStarted = true
                }
                if (playbackState == Player.STATE_ENDED) {
                    if (!isZooming && !isFinished) {
                        isZooming = true
                    }
                }
            }

            override fun onIsPlayingChanged(isPlaying: Boolean) {
                if (isPlaying) {
                    hasStarted = true
                }
            }
        }
        exoPlayer.addListener(listener)

        onDispose {
            exoPlayer.removeListener(listener)
            exoPlayer.release()
        }
    }

    // Monitor position to trigger zoom-through 450ms before end (in wall-clock time)
    LaunchedEffect(hasStarted) {
        if (hasStarted) {
            while (!isZooming && !isFinished) {
                val duration = exoPlayer.duration
                val position = exoPlayer.currentPosition
                if (duration > 0) {
                    val remainingMediaMs = duration - position
                    // At 1.8x playback speed, 450ms wall-clock time equals 450 * 1.8 = 810ms media time
                    if (remainingMediaMs <= 810) {
                        isZooming = true
                        break
                    }
                }
                delay(30)
            }
        }
    }

    // Zoom-Through Animation: scale 1.0f -> 3.2f, alpha 1.0f -> 0f over 450ms
    LaunchedEffect(isZooming) {
        if (isZooming) {
            zoomAnim.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = 450,
                    easing = FastOutLinearInEasing
                )
            )
            if (!isFinished) {
                isFinished = true
                onIntroFinished()
            }
        }
    }

    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
    val targetResizeMode = if (isLandscape) {
        AspectRatioFrameLayout.RESIZE_MODE_ZOOM
    } else {
        AspectRatioFrameLayout.RESIZE_MODE_FIT
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF07070A))
    ) {
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    player = exoPlayer
                    useController = false
                    resizeMode = targetResizeMode
                }
            },
            update = { playerView ->
                playerView.resizeMode = targetResizeMode
            },
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val progress = zoomAnim.value
                    val scale = 1.0f + 2.2f * progress
                    scaleX = scale
                    scaleY = scale
                    alpha = 1.0f - progress
                }
        )
    }
}
