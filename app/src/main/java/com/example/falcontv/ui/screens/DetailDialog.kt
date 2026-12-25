package com.example.falcontv.ui.screens

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.ActivityInfo
import android.graphics.drawable.BitmapDrawable
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.Warning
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.movableContentOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.zIndex
import androidx.core.graphics.ColorUtils
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.palette.graphics.Palette
import coil.Coil
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.request.SuccessResult
import com.example.falcontv.data.model.CastMember
import com.example.falcontv.data.model.ContentDetail
import com.example.falcontv.data.model.ContentItem
import com.example.falcontv.data.model.Episode
import com.example.falcontv.data.model.WatchProgress
import com.example.falcontv.data.model.WatchProgressHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.util.Locale
import androidx.compose.foundation.lazy.grid.itemsIndexed as gridItemsIndexed


fun formatSeconds(seconds: Float): String {
    val totalSecs = seconds.toInt()
    val m = totalSecs / 60
    val s = totalSecs % 60
    return String.format(java.util.Locale.US, "%d:%02d", m, s)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ContentDetailScreen(
    detail: ContentDetail,
    onPlayEpisode: (Episode) -> Unit,
    onDismiss: () -> Unit,
    onPlayFromBeginning: (Episode) -> Unit = onPlayEpisode,
    watchProgressByEpisodeKey: Map<String, WatchProgress> = emptyMap(),
    onSelectSimilarContent: ((ContentItem) -> Unit)? = null,
    onLoadActorCredits: (suspend (CastMember) -> Result<List<ContentItem>>)? = null,
    isSaved: Boolean = false,
    onToggleSaved: () -> Boolean = { false },
    isFavorite: Boolean = false,
    onToggleFavorite: () -> Boolean = { false },
    isDownloaded: Boolean = false,
    onDownload: () -> Boolean = { false },
    isHidden: Boolean = false,
    onToggleHidden: () -> Boolean = { false },
    isExtractingStream: Boolean = false,
    streamExtractError: String? = null,
    onClearStreamError: () -> Unit = {}
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val focusManager = LocalFocusManager.current
    val isTv = remember(context) { isTelevisionDevice(context) }
    val primaryPlayFocusRequester = remember { FocusRequester() }
    var episodeSearchQuery by remember { mutableStateOf("") }
    var selectedActor by remember(detail.title) { mutableStateOf<CastMember?>(null) }
    var isInlineTrailerPlaying by remember(detail) { mutableStateOf(false) }
    var isTrailerFullscreen by remember(detail) { mutableStateOf(false) }
    var youtubePlayerInstance by remember { mutableStateOf<com.pierfrancescosoffritti.androidyoutubeplayer.core.player.YouTubePlayer?>(null) }
    var isTrailerPlaying by remember { mutableStateOf(false) }
    var trailerCurrentTime by remember { mutableFloatStateOf(0f) }
    var trailerTotalDuration by remember { mutableFloatStateOf(0f) }
    var isTrailerMuted by remember { mutableStateOf(false) }
    var showTrailerControls by remember { mutableStateOf(true) }
    val trailerCardFocusRequester = remember { FocusRequester() }

    val activity = remember(context) { context.findActivity() }
    var previousRequestedOrientation by remember { mutableIntStateOf(ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED) }

    val youtubeId = remember(detail.trailerUrl) {
        extractYouTubeId(detail.trailerUrl)
    }

    var hasVideoStarted by remember(youtubeId, isInlineTrailerPlaying) { mutableStateOf(false) }
    var isPlayingOrBuffering by remember(youtubeId, isInlineTrailerPlaying) { mutableStateOf(false) }
    var isTrailerTimeout by remember(youtubeId, isInlineTrailerPlaying) { mutableStateOf(false) }
    var trailerError by remember(youtubeId, isInlineTrailerPlaying) { mutableStateOf<com.pierfrancescosoffritti.androidyoutubeplayer.core.player.PlayerConstants.PlayerError?>(null) }
    val trailerThumbnailUrl = remember(detail.backdropUrl, detail.posterUrl) {
        detail.backdropUrl.orEmpty().ifBlank { detail.posterUrl }
    }

    LaunchedEffect(isInlineTrailerPlaying, youtubeId) {
        if (isInlineTrailerPlaying && !youtubeId.isNullOrBlank()) {
            isTrailerTimeout = false
            isPlayingOrBuffering = false
            delay(6000L)
            if (!isPlayingOrBuffering) {
                isTrailerTimeout = true
            }
        }
    }

    LaunchedEffect(showTrailerControls) {
        if (showTrailerControls) {
            delay(3000)
            showTrailerControls = false
        }
    }

    LaunchedEffect(isTrailerFullscreen) {
        activity?.let { host ->
            if (isTrailerFullscreen) {
                if (!isTv) {
                    previousRequestedOrientation = host.requestedOrientation
                    host.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                }
                WindowInsetsControllerCompat(host.window, host.window.decorView)
                    .hide(WindowInsetsCompat.Type.systemBars())
            } else {
                if (!isTv) {
                    host.requestedOrientation = previousRequestedOrientation
                }
                WindowInsetsControllerCompat(host.window, host.window.decorView)
                    .show(WindowInsetsCompat.Type.systemBars())
            }
        }
    }

    BackHandler(enabled = isTrailerFullscreen) {
        isTrailerFullscreen = false
    }

    val trailerPlayerContent = remember(youtubeId, trailerThumbnailUrl) {
        movableContentOf { modifier: Modifier ->
            Box(
                modifier = modifier
                    .background(Color.Black)
                    .clickable { showTrailerControls = !showTrailerControls }
            ) {
                if (youtubeId.isNullOrBlank()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color(0xFF1E293B))
                            .padding(16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Geçerli fragman bağlantısı bulunamadı",
                            color = Color.White,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                } else if (trailerError != null || isTrailerTimeout) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color(0xFF1E293B))
                            .padding(16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Warning,
                                contentDescription = null,
                                tint = Color(0xFFF59E0B),
                                modifier = Modifier.size(36.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = if (trailerError != null) "Bu fragman gömülü oynatmaya izin vermiyor" else "Fragman yüklenemedi",
                                color = Color.White,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Surface(
                                onClick = {
                                    val intent = Intent(
                                        Intent.ACTION_VIEW,
                                        Uri.parse("https://www.youtube.com/watch?v=$youtubeId")
                                    )
                                    runCatching { context.startActivity(intent) }.onFailure {
                                        Toast.makeText(context, "YouTube açılamadı", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                shape = RoundedCornerShape(8.dp),
                                color = Color(0xFFEF4444),
                                modifier = Modifier.tvFocusHighlight(shape = RoundedCornerShape(8.dp))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "YouTube'da Aç",
                                        color = Color.White,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                } else {
                    var isInitialized by remember { mutableStateOf(false) }

                    AndroidView(
                        factory = { ctx ->
                            com.pierfrancescosoffritti.androidyoutubeplayer.core.player.views.YouTubePlayerView(ctx).apply {
                                layoutParams = android.view.ViewGroup.LayoutParams(
                                    android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                                    android.view.ViewGroup.LayoutParams.MATCH_PARENT
                                )
                                enableAutomaticInitialization = false
                                if (!isInitialized) {
                                    isInitialized = true
                                    val options = com.pierfrancescosoffritti.androidyoutubeplayer.core.player.options.IFramePlayerOptions.Builder()
                                        .controls(0)
                                        .autoplay(1)
                                        .rel(0)
                                        .ivLoadPolicy(3)
                                        .build()

                                    val listener = object : com.pierfrancescosoffritti.androidyoutubeplayer.core.player.listeners.AbstractYouTubePlayerListener() {
                                        override fun onReady(youTubePlayer: com.pierfrancescosoffritti.androidyoutubeplayer.core.player.YouTubePlayer) {
                                            youtubePlayerInstance = youTubePlayer
                                            hasVideoStarted = true
                                            youTubePlayer.loadVideo(youtubeId, 0f)
                                            youTubePlayer.play()
                                        }
                                        override fun onStateChange(
                                            youTubePlayer: com.pierfrancescosoffritti.androidyoutubeplayer.core.player.YouTubePlayer,
                                            state: com.pierfrancescosoffritti.androidyoutubeplayer.core.player.PlayerConstants.PlayerState
                                        ) {
                                            when (state) {
                                                com.pierfrancescosoffritti.androidyoutubeplayer.core.player.PlayerConstants.PlayerState.PLAYING -> {
                                                    isTrailerPlaying = true
                                                    hasVideoStarted = true
                                                    isPlayingOrBuffering = true
                                                }
                                                com.pierfrancescosoffritti.androidyoutubeplayer.core.player.PlayerConstants.PlayerState.BUFFERING -> {
                                                    isTrailerPlaying = false
                                                    hasVideoStarted = true
                                                    isPlayingOrBuffering = true
                                                }
                                                else -> {
                                                    isTrailerPlaying = false
                                                }
                                            }
                                        }
                                        override fun onError(
                                            youTubePlayer: com.pierfrancescosoffritti.androidyoutubeplayer.core.player.YouTubePlayer,
                                            error: com.pierfrancescosoffritti.androidyoutubeplayer.core.player.PlayerConstants.PlayerError
                                        ) {
                                            trailerError = error
                                        }
                                        override fun onCurrentSecond(
                                            youTubePlayer: com.pierfrancescosoffritti.androidyoutubeplayer.core.player.YouTubePlayer,
                                            second: Float
                                        ) {
                                            trailerCurrentTime = second
                                        }
                                        override fun onVideoDuration(
                                            youTubePlayer: com.pierfrancescosoffritti.androidyoutubeplayer.core.player.YouTubePlayer,
                                            duration: Float
                                        ) {
                                            trailerTotalDuration = duration
                                        }
                                    }
                                    initialize(listener, options)
                                }
                                runCatching {
                                    lifecycleOwner.lifecycle.addObserver(this)
                                }
                            }
                        },
                        modifier = Modifier.fillMaxSize(),
                        onRelease = { view ->
                            isInitialized = false
                            hasVideoStarted = false
                            trailerError = null
                            youtubePlayerInstance?.pause()
                            runCatching {
                                lifecycleOwner.lifecycle.removeObserver(view)
                            }
                            runCatching {
                                view.release()
                            }
                            youtubePlayerInstance = null
                        }
                    )

                    if (!hasVideoStarted) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            if (trailerThumbnailUrl.isNotBlank()) {
                                AsyncImage(
                                    model = trailerThumbnailUrl,
                                    contentDescription = "Fragman Kapak",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(Color.Black)
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color.Black.copy(alpha = 0.4f))
                            )
                            CircularProgressIndicator(
                                modifier = Modifier.size(36.dp),
                                color = Color.White,
                                strokeWidth = 3.dp
                            )
                        }
                    }

                    androidx.compose.animation.AnimatedVisibility(
                        visible = showTrailerControls && hasVideoStarted,
                        enter = androidx.compose.animation.fadeIn(),
                        exit = androidx.compose.animation.fadeOut(),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.6f))) {
                            Row(
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(bottom = 16.dp, start = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(
                                    onClick = {
                                        if (isTrailerPlaying) youtubePlayerInstance?.pause() else youtubePlayerInstance?.play()
                                        showTrailerControls = true
                                    },
                                    modifier = Modifier.tvFocusHighlight(shape = CircleShape)
                                ) {
                                    Icon(
                                        imageVector = if (isTrailerPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                        contentDescription = "Oynat/Duraklat",
                                        tint = Color.White
                                    )
                                }
                                Text(
                                    text = "${formatSeconds(trailerCurrentTime)} / ${formatSeconds(trailerTotalDuration)}",
                                    color = Color.White,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }

                            Row(
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(bottom = 16.dp, end = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(
                                    onClick = {
                                        if (isTrailerMuted) youtubePlayerInstance?.unMute() else youtubePlayerInstance?.mute()
                                        isTrailerMuted = !isTrailerMuted
                                        showTrailerControls = true
                                    },
                                    modifier = Modifier.tvFocusHighlight(shape = CircleShape)
                                ) {
                                    Icon(
                                        imageVector = if (isTrailerMuted) Icons.Default.VolumeOff else Icons.Default.VolumeUp,
                                        contentDescription = "Sesi Aç/Kapat",
                                        tint = Color.White
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        isTrailerFullscreen = !isTrailerFullscreen
                                        showTrailerControls = true
                                    },
                                    modifier = Modifier.tvFocusHighlight(shape = CircleShape)
                                ) {
                                    Icon(
                                        imageVector = if (isTrailerFullscreen) Icons.Default.FullscreenExit else Icons.Default.Fullscreen,
                                        contentDescription = "Tam Ekran",
                                        tint = Color.White
                                    )
                                }
                            }

                            androidx.compose.material3.Slider(
                                value = trailerCurrentTime,
                                onValueChange = { trailerCurrentTime = it; showTrailerControls = true },
                                onValueChangeFinished = { youtubePlayerInstance?.seekTo(trailerCurrentTime) },
                                valueRange = 0f..trailerTotalDuration.coerceAtLeast(1f),
                                colors = androidx.compose.material3.SliderDefaults.colors(
                                    thumbColor = Color(0xFF8B5CF6),
                                    activeTrackColor = Color(0xFF8B5CF6),
                                    inactiveTrackColor = Color.White.copy(alpha = 0.3f)
                                ),
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .fillMaxWidth()
                                    .height(10.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    val isSeries = detail.isSeries || detail.episodes.size > 1

    val heroBackdropUrl = remember(detail.backdropUrl, detail.posterUrl) {
        detail.backdropUrl.orEmpty().ifBlank { detail.posterUrl }
    }
    val paletteSourceUrl = remember(detail.posterUrl, detail.backdropUrl) {
        detail.posterUrl.ifBlank { detail.backdropUrl.orEmpty() }
    }
    val paletteFallbackUrl = remember(detail.posterUrl, detail.backdropUrl) {
        if (detail.posterUrl.isNotBlank() && detail.backdropUrl.orEmpty().isNotBlank()) detail.backdropUrl.orEmpty() else ""
    }
    val dominantDarkColor = rememberPaletteDominantDarkColor(
        primaryImageUrl = paletteSourceUrl,
        fallbackImageUrl = paletteFallbackUrl
    )
    val ambientButtonColor = Color.White.copy(alpha = 0.09f)
    val ambientCardColor = Color.White.copy(alpha = 0.06f)
    val ambientBorderColor = Color.White.copy(alpha = 0.16f)
    val themeAccentColor = Color(0xFF8B5CF6)

    val sectionTabs = if (isSeries) {
        listOf("Bölümler", "Oyuncular", "Fragmanlar", "Benzerler", "Detaylar")
    } else {
        listOf("Oyuncular", "Fragmanlar", "Benzerler", "Detaylar")
    }

    var activeTab by remember(detail) {
        mutableStateOf(if (isSeries) "Bölümler" else "Oyuncular")
    }

    val displayCast = detail.cast
    val displaySimilarItems = detail.similarItems
    val episodesBySeason = remember(detail.episodes) {
        val seasonPattern = Regex("""(?:s|sezon\s*)(\d+)""", RegexOption.IGNORE_CASE)
        detail.episodes.groupBy { episode ->
            seasonPattern.find(episode.episodeCode)?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 1
        }.toSortedMap()
    }
    val resumeCandidate = remember(detail.episodes, watchProgressByEpisodeKey) {
        detail.episodes.mapNotNull { ep ->
            val progress = watchProgressByEpisodeKey[WatchProgressHelper.normalizeEpisodeKey(ep.url)]
            if (progress != null && progress.isResumable) ep to progress else null
        }.maxByOrNull { it.second.lastWatchedAt }
    }
    var selectedSeason by remember(detail) {
        val initialSeason = resumeCandidate?.first?.let { ep ->
            Regex("""(?:s|sezon\s*)(\d+)""", RegexOption.IGNORE_CASE)
                .find(ep.episodeCode)?.groupValues?.getOrNull(1)?.toIntOrNull()
        } ?: episodesBySeason.keys.firstOrNull() ?: 1
        mutableIntStateOf(initialSeason)
    }

    // TV modunda detay ekranı açıldığında D-Pad odağını otomatik olarak birincil Oynat / İzlemeye Devam Et butonuna al
    LaunchedEffect(isInlineTrailerPlaying, activeTab) {
        if (isInlineTrailerPlaying && activeTab == "Fragmanlar") {
            delay(100L)
            trailerCardFocusRequester.safeRequestFocus()
        }
    }

    LaunchedEffect(detail.title, detail.episodes.size, resumeCandidate?.first?.url, isTv) {
        if (isTv) {
            repeat(5) { attempt ->
                delay(if (attempt == 0) 80L else 60L)
                if (primaryPlayFocusRequester.safeRequestFocus()) {
                    return@LaunchedEffect
                }
            }
        }
    }

    val technicalBadges = remember(detail, isSeries, episodesBySeason.size) {
        buildDetailTechnicalBadges(
            detail = detail,
            isSeries = isSeries,
            seasonCount = episodesBySeason.size
        )
    }

    // 1. Taban Katmanı: Palette API ile içerikten çekilen baskın koyu renk
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(dominantDarkColor)
    ) {
        // 2. İçerik (Infuse / Plex tarzı üst-sağ net arka plan + sola ve alta baskın koyu erime)
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Transparent)
                .navigationBarsPadding(),
            contentPadding = PaddingValues(bottom = 24.dp)
        ) {
            // 1. INFUSE / PLEX HERO BACKDROP & HEADER AREA
            item {
                val heroHeight = if (isTv) 340.dp else 380.dp
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(heroHeight)
                        .background(dominantDarkColor)
                ) {
                    // Üst-sağ kısımda net duran arka plan görseli
                    if (heroBackdropUrl.isNotBlank()) {
                        AsyncImage(
                            model = heroBackdropUrl,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            alignment = Alignment.TopCenter,
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .fillMaxWidth(if (isTv) 0.74f else 1f)
                                .fillMaxHeight()
                        )
                    }

                    // Sola doğru baskın koyu renkle yumuşak erime (üst-sağ net kalır)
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

                    // Alta doğru baskın koyu renkle pürüzsüz erime
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    0.00f to dominantDarkColor.copy(alpha = 0.16f),
                                    0.36f to Color.Transparent,
                                    0.66f to dominantDarkColor.copy(alpha = 0.72f),
                                    0.88f to dominantDarkColor.copy(alpha = 0.96f),
                                    1.00f to dominantDarkColor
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

                        // Minimal Kutucuklu Teknik Rozetler (1080p, TR Dublaj, TR Altyazı, IMDb, Yıl, Süre)
                        LazyRow(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp),
                            modifier = Modifier.padding(bottom = 10.dp)
                        ) {
                            items(technicalBadges, key = { it.label }) { badge ->
                                Surface(
                                    color = badge.containerColor,
                                    border = BorderStroke(1.dp, badge.borderColor),
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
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
                                            fontSize = 11.sp,
                                            color = badge.textColor,
                                            letterSpacing = 0.3.sp,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }

                            // Akıllı işaretler & yaş sınırı (varsa koru)
                            val smartSigns = detail.getSmartSigns()
                            if (smartSigns.isNotEmpty()) {
                                item(key = "smart_signs") {
                                    SmartSignBadgesRow(signs = smartSigns)
                                }
                            } else if (detail.ageRating.isNotBlank()) {
                                item(key = "age_rating") {
                                    Surface(
                                        color = Color.White.copy(alpha = 0.08f),
                                        shape = RoundedCornerShape(6.dp),
                                        border = BorderStroke(1.dp, Color(0xFFFF4757).copy(alpha = 0.7f))
                                    ) {
                                        Text(
                                            text = detail.ageRating,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 11.sp,
                                            color = Color(0xFFFF6B7A),
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }

                            if (detail.status.isNotBlank()) {
                                item(key = "status_badge") {
                                    Surface(
                                        color = Color(0xFF10B981).copy(alpha = 0.15f),
                                        shape = RoundedCornerShape(6.dp),
                                        border = BorderStroke(1.dp, Color(0xFF10B981).copy(alpha = 0.55f))
                                    ) {
                                        Text(
                                            text = detail.status.uppercase(),
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 10.sp,
                                            color = Color(0xFF34D399),
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }

                        // GENRE CHIPS ROW
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(bottom = 2.dp)
                        ) {
                            items(detail.genres) { genre ->
                                Surface(
                                    color = ambientButtonColor,
                                    border = BorderStroke(1.dp, ambientBorderColor),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text(
                                        text = genre,
                                        fontSize = 11.sp,
                                        color = Color(0xFFDDD6FE),
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 2. MAIN PLAY & ACTION BUTTONS ROW
            item {
                Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)) {
                    val primaryEpisode = resumeCandidate?.first ?: detail.episodes.firstOrNull()
                    val resumeProgress = resumeCandidate?.second

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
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
                            colors = ButtonDefaults.buttonColors(containerColor = Color.White),
                            shape = RoundedCornerShape(30.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(52.dp)
                                .focusRequester(primaryPlayFocusRequester)
                                .tvFocusHighlight(
                                    shape = RoundedCornerShape(30.dp),
                                    borderColor = Color(0xFF8B5CF6),
                                    borderWidth = 3.dp,
                                    scaleOnFocus = 1.03f
                                )
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Default.PlayArrow,
                                    contentDescription = "Oynat",
                                    tint = Color.Black,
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
                                        isSeries -> {
                                            val code = detail.episodes.firstOrNull()?.episodeCode?.ifBlank { "1. Bölüm" } ?: "1. Bölüm"
                                            "Oynat • $code"
                                        }
                                        else -> "Oynat"
                                    },
                                    fontWeight = FontWeight.Bold,
                                    fontSize = if (resumeProgress != null) 14.sp else 16.sp,
                                    color = Color.Black,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        if (resumeProgress != null && primaryEpisode != null) {
                            Surface(
                                shape = CircleShape,
                                color = ambientButtonColor,
                                border = BorderStroke(1.dp, ambientBorderColor),
                                modifier = Modifier
                                    .size(52.dp)
                                    .tvFocusHighlight(shape = CircleShape, scaleOnFocus = 1.08f)
                                    .clickable { onPlayFromBeginning(primaryEpisode) }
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
                                        .background(Color(0xFF8B5CF6))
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

                    // ACTION ICON BUTTONS (Kaydet, Favori, Fragman, İndir, Paylaş)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Kaydettiklerim
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Surface(
                                shape = CircleShape,
                                color = if (isSaved) Color(0xFF8B5CF6) else ambientButtonColor,
                                border = if (isSaved) null else BorderStroke(1.dp, ambientBorderColor),
                                modifier = Modifier
                                    .size(46.dp)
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
                                color = if (isSaved) Color(0xFFC4B5FD) else Color.Gray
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
                                color = if (isFavorite) Color(0xFFFDA4AF) else Color.Gray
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
                                    .clickable {
                                        if (!youtubeId.isNullOrBlank()) {
                                            activeTab = "Fragmanlar"
                                            isInlineTrailerPlaying = true
                                        } else {
                                            Toast.makeText(context, "Geçerli fragman bağlantısı bulunamadı", Toast.LENGTH_SHORT).show()
                                        }
                                    }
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
                            Text("Fragman", fontSize = 11.sp, color = Color.Gray)
                        }

                        // İndir -> İndirdiklerim
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Surface(
                                shape = CircleShape,
                                color = if (isDownloaded) Color(0xFF10B981) else ambientButtonColor,
                                border = if (isDownloaded) null else BorderStroke(1.dp, ambientBorderColor),
                                modifier = Modifier
                                    .size(46.dp)
                                    .tvFocusHighlight(shape = CircleShape, scaleOnFocus = 1.1f)
                                    .clickable {
                                        val isNew = onDownload()
                                        val msg = if (isNew) {
                                            "${detail.title} İndirdiklerim listesine eklendi"
                                        } else {
                                            "${detail.title} zaten İndirdiklerim listesinde"
                                        }
                                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                    }
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                    Icon(
                                        imageVector = if (isDownloaded) Icons.Default.Check else Icons.Default.FileDownload,
                                        contentDescription = "İndir",
                                        tint = Color.White,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = if (isDownloaded) "İndirildi" else "İndir",
                                fontSize = 11.sp,
                                color = if (isDownloaded) Color(0xFF6EE7B7) else Color.Gray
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
                            Text("Paylaş", fontSize = 11.sp, color = Color.Gray)
                        }

                        // Bir daha gösterme / Gizle
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Surface(
                                shape = CircleShape,
                                color = if (isHidden) Color(0xFF7C3AED) else ambientButtonColor,
                                border = if (isHidden) null else BorderStroke(1.dp, ambientBorderColor),
                                modifier = Modifier
                                    .size(46.dp)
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
                                if (isHidden) "Gizlendi" else "Gizle",
                                fontSize = 11.sp,
                                color = if (isHidden) Color(0xFF8B5CF6) else Color.Gray
                            )
                        }
                    }
                }
            }

            // 3. SYNOPSIS (SUMMARY DESCRIPTION)
            item {
                Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp)) {
                    Text(
                        text = "${detail.year} • ${detail.duration} • ${detail.country}",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF8B5CF6)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = if (detail.description.isNotBlank()) detail.description else "Falcon TV özel koleksiyonundan sürükleyici bir yapım. Sinematik atmosferi ve güçlü hikayesiyle keyifli seyirler dileriz!",
                        fontSize = 13.sp,
                        color = Color(0xFFD0D0D0),
                        lineHeight = 20.sp
                    )
                }
            }

            // 4. NUVIO-ONE STYLE INTERACTIVE SECTION TAB BAR
            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(vertical = 12.dp)
                ) {
                    items(sectionTabs) { tab ->
                        val isSelected = activeTab == tab
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = if (isSelected) Color(0xFF8B5CF6) else ambientButtonColor,
                            border = if (isSelected) null else BorderStroke(1.dp, ambientBorderColor),
                            modifier = Modifier
                                .tvFocusHighlight(shape = RoundedCornerShape(20.dp), scaleOnFocus = 1.05f)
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

            // 5. BÖLÜMLER SEKSİYONU (SADECE DİZİLER İÇİN)
            if (isSeries && activeTab == "Bölümler") {
                item {
                    Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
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
                        Spacer(modifier = Modifier.height(10.dp))

                        if (episodesBySeason.isNotEmpty()) {
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                contentPadding = PaddingValues(vertical = 2.dp)
                            ) {
                                items(episodesBySeason.keys.toList()) { season ->
                                    val isSelected = season == selectedSeason
                                    Surface(
                                        modifier = Modifier
                                            .tvFocusHighlight(shape = RoundedCornerShape(14.dp), scaleOnFocus = 1.04f)
                                            .clickable { selectedSeason = season },
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (isSelected) Color(0xFF39352B) else ambientCardColor,
                                        border = BorderStroke(
                                            1.dp,
                                            if (isSelected) Color(0xFF8B8068) else ambientBorderColor
                                        )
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
                            Spacer(modifier = Modifier.height(10.dp))
                        }

                        if (detail.episodes.size > 5) {
                            TvFriendlySearchTextField(
                                value = episodeSearchQuery,
                                onValueChange = { episodeSearchQuery = it },
                                placeholderText = "Bölümlerde ara...",
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                        }
                    }
                }

                val filteredEpisodes = (episodesBySeason[selectedSeason] ?: detail.episodes).filter { ep ->
                    ep.title.contains(episodeSearchQuery, ignoreCase = true) ||
                        ep.episodeCode.contains(episodeSearchQuery, ignoreCase = true)
                }

                if (filteredEpisodes.isNotEmpty()) {
                    items(
                        items = filteredEpisodes,
                        key = { ep -> "ep_${selectedSeason}_${ep.episodeCode}_${ep.url}" }
                    ) { ep ->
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
                                    borderColor = Color(0xFF8B5CF6),
                                    scaleOnFocus = 1.02f
                                )
                                .clickable(enabled = ep.url.isNotBlank()) { onPlayEpisode(ep) },
                            color = ambientCardColor,
                            border = BorderStroke(
                                width = 1.dp,
                                color = when {
                                    isInProgress -> Color(0xFF8B5CF6).copy(alpha = 0.55f)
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
                                                    .background(Color(0xFF8B5CF6))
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
                                                color = Color(0xFF8B5CF6).copy(alpha = 0.20f),
                                                border = BorderStroke(1.dp, Color(0xFF8B5CF6).copy(alpha = 0.60f)),
                                                shape = RoundedCornerShape(8.dp)
                                            ) {
                                                Text(
                                                    text = WatchProgressHelper.formatRemainingLabel(epProgress),
                                                    color = Color(0xFFDDD6FE),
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

                item {
                    val currentSeasonEpisodes = episodesBySeason[selectedSeason] ?: emptyList()
                    EpisodeRatingMap(
                        episodes = currentSeasonEpisodes,
                        selectedSeason = selectedSeason,
                        onSeasonSelected = { selectedSeason = it },
                        allSeasons = episodesBySeason.keys.toList(),
                        onPlayEpisode = onPlayEpisode,
                        accentColor = themeAccentColor,
                        cardColor = ambientCardColor,
                        cardBorderColor = ambientBorderColor
                    )
                }
            }

            // 6. OYUNCULAR SEKSİYONU (CAST SECTION)
            if (activeTab == "Oyuncular" || (isSeries && activeTab == "Bölümler")) {
                item {
                    Column(modifier = Modifier.padding(top = 22.dp)) {
                        Text(
                            text = "Oyuncular ve Kadro",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
                        )

                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(
                                items = displayCast,
                                key = { actor -> "${actor.personId}_${actor.name}_${actor.character}" }
                            ) { actor ->
                                val cardShape = RoundedCornerShape(14.dp)
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .width(96.dp)
                                        .clip(cardShape)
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
            if (activeTab == "Fragmanlar" || (isSeries && activeTab == "Bölümler")) {
                item {
                    Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 22.dp)) {
                        Text(
                            text = "Resmi Fragmanlar",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.height(12.dp))

                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusRequester(trailerCardFocusRequester)
                                .tvFocusHighlight(shape = RoundedCornerShape(16.dp), scaleOnFocus = 1.02f)
                                .clickable(enabled = !isInlineTrailerPlaying) {
                                    if (!youtubeId.isNullOrBlank()) {
                                        isInlineTrailerPlaying = true
                                    } else {
                                        Toast.makeText(context, "Geçerli fragman bağlantısı bulunamadı", Toast.LENGTH_SHORT).show()
                                    }
                                },
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = ambientCardColor),
                            border = BorderStroke(1.dp, ambientBorderColor)
                        ) {
                            if (isInlineTrailerPlaying && !isTrailerFullscreen) {
                                trailerPlayerContent(Modifier.fillMaxWidth().aspectRatio(16f/9f))
                            } else {
                                Column {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(170.dp)
                                    ) {
                                        AsyncImage(
                                            model = if (detail.backdropUrl.orEmpty().isNotBlank()) detail.backdropUrl else detail.posterUrl,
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
            }

            // 8. DAHA FAZLA BENZER İÇERİK (MORE LIKE THIS SECTION)
            if (activeTab == "Benzerler" || (isSeries && activeTab == "Bölümler")) {
                item {
                    Column(modifier = Modifier.padding(top = 10.dp)) {
                        Text(
                            text = "Daha Fazla Benzer İçerik",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
                        )

                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 20.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            items(displaySimilarItems) { similar ->
                                Card(
                                    modifier = Modifier
                                        .width(130.dp)
                                        .tvFocusHighlight(shape = RoundedCornerShape(12.dp), scaleOnFocus = 1.04f)
                                        .clickable {
                                            onSelectSimilarContent?.invoke(similar)
                                        },
                                    colors = CardDefaults.cardColors(containerColor = ambientCardColor),
                                    border = BorderStroke(1.dp, ambientBorderColor),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Column {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(180.dp)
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
                                        Column(modifier = Modifier.padding(8.dp)) {
                                            Text(
                                                text = similar.title,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 12.sp,
                                                color = Color.White,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = similar.year,
                                                fontSize = 11.sp,
                                                color = Color.Gray
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 9. DİZİ / FİLM DETAYLARI TABLOSU (META DETAILS TABLE)
            if (activeTab == "Detaylar" || (isSeries && activeTab == "Bölümler")) {
                item {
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
                            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
                                DetailTableRow(label = "Yayın Durumu", value = detail.status)
                                HorizontalDivider(color = ambientBorderColor.copy(alpha = 0.45f))
                                DetailTableRow(label = "Yayın Yılı", value = detail.year)
                                HorizontalDivider(color = ambientBorderColor.copy(alpha = 0.45f))
                                DetailTableRow(label = "Süre", value = detail.duration)
                                HorizontalDivider(color = ambientBorderColor.copy(alpha = 0.45f))
                                DetailTableRow(label = "Yönetmen", value = detail.director)
                                HorizontalDivider(color = ambientBorderColor.copy(alpha = 0.45f))
                                DetailTableRow(label = "Menşe Ülke", value = detail.country)
                                HorizontalDivider(color = ambientBorderColor.copy(alpha = 0.45f))
                                DetailTableRow(label = "Platform", value = "Falcon TV VIP")
                            }
                        }

                        Spacer(modifier = Modifier.height(40.dp))
                    }
                }
            }
        }

        // FLOATING BACK BUTTON AT TOP-LEFT OVER BACKDROP
        IconButton(
            onClick = onDismiss,
            modifier = Modifier
                .tvSafeOverscanPadding(isTv = isTv, horizontal = 14.dp, vertical = 10.dp)
                .padding(16.dp)
                .statusBarsPadding()
                .background(ambientButtonColor, CircleShape)
                .border(1.dp, ambientBorderColor, CircleShape)
                .tvFocusHighlight(shape = CircleShape, scaleOnFocus = 1.08f)
        ) {
            Icon(
                Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Geri",
                tint = Color.White
            )
        }

        if (isExtractingStream) {
            FalconLoadingOverlay(
                message = "Video kaynağı aranıyor..."
            )
        }

        streamExtractError?.let { error ->
            val okFocusRequester = remember { FocusRequester() }
            LaunchedEffect(error) {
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
            if (isTrailerFullscreen) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black)
                    .zIndex(100f)
            ) {
                trailerPlayerContent(Modifier.fillMaxSize())
            }
        }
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
                                            .clip(cardShape)
                                            .tvFocusHighlight(
                                                shape = cardShape,
                                                scaleOnFocus = 1.05f,
                                                focusedBackgroundColor = Color.White.copy(alpha = 0.12f)
                                            )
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

private fun extractYouTubeId(url: String?): String? {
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
fun DetailTableRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, color = Color(0xFFB0B0B0), fontSize = 14.sp)
        Text(value, color = Color.White, fontWeight = FontWeight.Medium, fontSize = 14.sp)
    }
}

@Composable
private fun EpisodeRatingMap(
    episodes: List<Episode>,
    selectedSeason: Int,
    onSeasonSelected: (Int) -> Unit,
    allSeasons: List<Int>,
    onPlayEpisode: (Episode) -> Unit,
    accentColor: Color,
    cardColor: Color = Color(0xFF14141E).copy(alpha = 0.85f),
    cardBorderColor: Color = Color.White.copy(alpha = 0.08f)
) {
    val ratedEpisodes = remember(episodes) { episodes.filter { it.voteAverage > 0.0 } }
    if (ratedEpisodes.isEmpty()) return

    val context = LocalContext.current
    val isTv = remember(context) { isTelevisionDevice(context) }

    val seasonAvg = remember(ratedEpisodes) {
        if (ratedEpisodes.isNotEmpty()) ratedEpisodes.map { it.voteAverage }.average() else 0.0
    }

    val bestEpisode = remember(ratedEpisodes) { ratedEpisodes.maxByOrNull { it.voteAverage } }
    val worstEpisode = remember(ratedEpisodes) { ratedEpisodes.minByOrNull { it.voteAverage } }

    var selectedPreviewEpisode by remember(selectedSeason) { mutableStateOf<Episode?>(null) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp)
            .background(cardColor, shape = RoundedCornerShape(16.dp))
            .border(BorderStroke(1.dp, cardBorderColor), shape = RoundedCornerShape(16.dp))
            .padding(16.dp)
    ) {
        // Header Row: Title & Avg Summary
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
                        text = "Ortalama ${String.format(Locale.US, "%.1f", seasonAvg)} • ${ratedEpisodes.size} bölüm derecelendirildi",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFFBBF24)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Season Selector Chips if multiple seasons
        if (allSeasons.size > 1) {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(bottom = 12.dp)
            ) {
                items(allSeasons) { season ->
                    val isSelected = season == selectedSeason
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (isSelected) accentColor else cardColor,
                        border = if (isSelected) null else BorderStroke(1.dp, cardBorderColor),
                        modifier = Modifier
                            .tvFocusHighlight(shape = RoundedCornerShape(12.dp), scaleOnFocus = 1.05f)
                            .clickable { onSeasonSelected(season) }
                    ) {
                        Text(
                            text = "$season. Sezon",
                            fontSize = 12.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) Color.White else Color.LightGray,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }

        // Episode Rating Grid (10 items per row)
        val chunkedEpisodes = remember(episodes) { episodes.chunked(10) }
        chunkedEpisodes.forEach { rowEpisodes ->
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.padding(vertical = 3.dp)
            ) {
                rowEpisodes.forEach { ep ->
                    val rating = ep.voteAverage
                    val boxColor = when {
                        rating >= 9.0 -> Color(0xFF1E7E34) // Dark Green
                        rating >= 8.0 -> Color(0xFF4CAF50) // Light Green
                        rating >= 7.0 -> Color(0xFFFBC02D) // Yellow
                        rating >= 6.0 -> Color(0xFFE65100) // Orange
                        rating > 0.0 -> Color(0xFFD32F2F)  // Red
                        else -> Color(0xFF333344)           // Unrated fallback
                    }

                    val isSelected = selectedPreviewEpisode == ep
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = boxColor,
                        border = if (isSelected) BorderStroke(2.dp, Color.White) else null,
                        modifier = Modifier
                            .size(if (isTv) 38.dp else 34.dp)
                            .tvFocusHighlight(shape = RoundedCornerShape(8.dp), scaleOnFocus = 1.15f)
                            .clickable {
                                selectedPreviewEpisode = if (selectedPreviewEpisode == ep) null else ep
                            }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = if (rating > 0.0) String.format(Locale.US, "%.1f", rating) else "-",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (rating >= 7.0 && rating < 8.0) Color.Black else Color.White
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Selected Episode Preview Card (If focused/clicked)
        selectedPreviewEpisode?.let { ep ->
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = cardColor,
                border = BorderStroke(1.dp, accentColor.copy(alpha = 0.5f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp)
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
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = accentColor,
                        modifier = Modifier
                            .tvFocusHighlight(shape = RoundedCornerShape(8.dp), scaleOnFocus = 1.05f)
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

        // Color Scale Legend
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            RatingLegendItem("9.0+", Color(0xFF1E7E34))
            RatingLegendItem("8.0-8.9", Color(0xFF4CAF50))
            RatingLegendItem("7.0-7.9", Color(0xFFFBC02D))
            RatingLegendItem("6.0-6.9", Color(0xFFE65100))
            RatingLegendItem("< 6.0", Color(0xFFD32F2F))
        }

        // Highest & Lowest Badges Summary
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
    isSeries: Boolean,
    seasonCount: Int
): List<DetailTechBadge> {
    val badges = mutableListOf<DetailTechBadge>()
    val combinedText = buildString {
        append(detail.title).append(' ')
        append(detail.originalTitle).append(' ')
        append(detail.category).append(' ')
        append(detail.description).append(' ')
        append(detail.country).append(' ')
        detail.episodes.take(3).forEach {
            append(it.title).append(' ')
            append(it.url).append(' ')
        }
    }.lowercase(Locale.ROOT)

    // Çözünürlük rozeti (mevcut veriye göre 4K / 720p / 1080p)
    val qualityLabel = when {
        combinedText.contains("2160p") || combinedText.contains("4k") -> "4K UHD"
        combinedText.contains("720p") -> "720p"
        else -> "1080p"
    }
    badges += DetailTechBadge(
        label = qualityLabel,
        containerColor = Color(0xFF8B5CF6).copy(alpha = 0.20f),
        borderColor = Color(0xFF8B5CF6).copy(alpha = 0.65f),
        textColor = Color(0xFFEDE9FE)
    )

    // Dil / Altyazı rozetleri (TR Dublaj / TR Altyazı)
    val isTurkishOrigin = detail.country.contains("türkiye", ignoreCase = true) ||
        detail.country.contains("turkey", ignoreCase = true)
    val mentionsDual = combinedText.contains("çift dil") ||
        combinedText.contains("cift dil") ||
        combinedText.contains("dual")
    val mentionsDub = mentionsDual ||
        combinedText.contains("dublaj") ||
        combinedText.contains("tr dub")
    val mentionsSub = mentionsDual ||
        combinedText.contains("altyaz") ||
        combinedText.contains("alt yaz")

    if (mentionsDub || isTurkishOrigin) {
        badges += DetailTechBadge(label = "TR Dublaj")
    }
    if (mentionsSub || (!mentionsDub && !isTurkishOrigin)) {
        badges += DetailTechBadge(label = "TR Altyazı")
    }

    // IMDb puanı
    val cleanImdb = detail.imdbRating.trim()
    val imdbScore = cleanImdb.replace(",", ".").replace(Regex("[^0-9.]"), "").toDoubleOrNull() ?: 0.0
    if (cleanImdb.isNotBlank() && imdbScore > 0.0) {
        badges += DetailTechBadge(
            label = "IMDb $cleanImdb",
            containerColor = Color(0xFFF5C518).copy(alpha = 0.16f),
            borderColor = Color(0xFFF5C518).copy(alpha = 0.60f),
            textColor = Color(0xFFFDE68A),
            showStar = true
        )
    }

    // Yıl
    val cleanYear = detail.year.trim()
    if (cleanYear.isNotBlank()) {
        badges += DetailTechBadge(label = cleanYear)
    }

    // Süre veya sezon bilgisi
    val cleanDuration = detail.duration.trim()
    if (cleanDuration.isNotBlank()) {
        badges += DetailTechBadge(label = cleanDuration)
    } else if (isSeries && seasonCount > 0) {
        badges += DetailTechBadge(label = "$seasonCount Sezon")
    }

    return badges
}

@Composable
private fun rememberPaletteDominantDarkColor(
    primaryImageUrl: String,
    fallbackImageUrl: String,
    defaultColor: Color = Color(0xFF0A0E1A)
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
                        val blended = ColorUtils.blendARGB(swatchRgb, 0xFF070A12.toInt(), 0.50f)
                        val hsl = FloatArray(3)
                        ColorUtils.colorToHSL(blended, hsl)
                        hsl[1] = hsl[1].coerceAtMost(0.55f)
                        hsl[2] = hsl[2].coerceIn(0.05f, 0.16f)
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

