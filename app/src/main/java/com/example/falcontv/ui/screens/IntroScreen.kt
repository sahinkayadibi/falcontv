package com.example.falcontv.ui.screens

// removed isTelevisionDevice
import android.media.MediaPlayer
import androidx.annotation.OptIn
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
    var isFinished by remember { mutableStateOf(false) }

    // Fallback: 2.5 seconds timeout
    LaunchedEffect(Unit) {
        delay(2500)
        if (!isFinished) {
            isFinished = true
            onIntroFinished()
        }
    }

    val exoPlayer = remember {
        ExoPlayer.Builder(context).build().apply {
            val uri = android.net.Uri.parse("android.resource://${context.packageName}/${R.raw.falcon_intro}")
            setMediaItem(MediaItem.fromUri(uri))
            prepare()
            playWhenReady = true
        }
    }

    val mediaPlayer = remember {
        if (playIntroSound) {
            MediaPlayer.create(context, R.raw.falcon_intro_audio)
        } else null
    }

    DisposableEffect(Unit) {
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_ENDED) {
                    if (!isFinished) {
                        isFinished = true
                        onIntroFinished()
                    }
                }
            }
        }
        exoPlayer.addListener(listener)

        onDispose {
            exoPlayer.removeListener(listener)
            exoPlayer.release()
            mediaPlayer?.release()
        }
    }

    // Audio Sync (0.4s)
    LaunchedEffect(exoPlayer) {
        if (playIntroSound && mediaPlayer != null) {
            while (exoPlayer.currentPosition < 400 && !isFinished) {
                delay(10)
            }
            if (!isFinished) {
                mediaPlayer.start()
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    player = exoPlayer
                    useController = false
                    resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                }
            },
            modifier = Modifier.fillMaxSize()
        )
    }
}
