package com.example.falcontv.ui.screens

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.ActivityInfo
import android.net.Uri
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed as gridItemsIndexed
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
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import java.util.Locale
import kotlin.math.abs
import coil.Coil
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.request.SuccessResult
import coil.size.Precision
import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.example.falcontv.data.model.CastMember
import com.example.falcontv.data.model.ContentDetail
import com.example.falcontv.data.model.ContentItem
import com.example.falcontv.data.model.Episode
import com.example.falcontv.data.model.WatchProgress
import com.example.falcontv.data.model.WatchProgressHelper
import kotlinx.coroutines.delay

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
    var isTrailerDialogOpen by remember { mutableStateOf(false) }
    var isTrailerFullscreen by remember { mutableStateOf(false) }
    var trailerWebView by remember { mutableStateOf<WebView?>(null) }
    var fullscreenVideoView by remember { mutableStateOf<View?>(null) }
    var fullscreenCallback by remember { mutableStateOf<WebChromeClient.CustomViewCallback?>(null) }
    val activity = remember(context) { context.findActivity() }
    var previousRequestedOrientation by remember { mutableIntStateOf(ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED) }

    LaunchedEffect(detail.title, isTv) {
        if (isTv) {
            delay(100L)
            primaryPlayFocusRequester.safeRequestFocus()
        }
    }

    DisposableEffect(lifecycleOwner, isTrailerDialogOpen) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> {
                    trailerWebView?.let { wv ->
                        runCatching {
                            wv.evaluateJavascript(
                                "document.querySelectorAll('video,audio').forEach(function(m){try{m.pause();}catch(e){}});",
                                null
                            )
                            wv.onPause()
                        }
                    }
                }
                Lifecycle.Event.ON_RESUME -> {
                    trailerWebView?.let { wv ->
                        runCatching { wv.onResume() }
                    }
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val isSeries = detail.isSeries || detail.episodes.size > 1

    val ambientPosterUrl = remember(detail.posterUrl, detail.backdropUrl) {
        detail.posterUrl.ifBlank { detail.backdropUrl }
    }
    val ambientFallbackUrl = remember(detail.posterUrl, detail.backdropUrl) {
        if (detail.posterUrl.isNotBlank() && detail.backdropUrl.isNotBlank()) detail.backdropUrl else ""
    }
    val ambientAtmosphere = rememberAmbientPosterAtmosphere(
        posterUrl = ambientPosterUrl,
        fallbackUrl = ambientFallbackUrl
    )
    val ambientSurfaceBase by animateColorAsState(
        targetValue = lerp(Color(0xFF141418), ambientAtmosphere.extractedColor, 0.25f),
        animationSpec = tween(durationMillis = 350),
        label = "detailAmbientSurface"
    )
    val ambientButtonColor = ambientSurfaceBase.copy(alpha = 0.62f)
    val ambientCardColor = ambientSurfaceBase.copy(alpha = 0.66f)
    val ambientBorderColor = lerp(ambientSurfaceBase, Color.White, 0.18f).copy(alpha = 0.55f)
    val ambientScrimBrush = remember {
        Brush.verticalGradient(
            colorStops = arrayOf(
                0.0f to Color.Black.copy(alpha = 0.35f),
                0.5f to Color.Black.copy(alpha = 0.65f),
                1.0f to Color.Black.copy(alpha = 0.78f)
            )
        )
    }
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

    // 1. Taban Katmanı: Sabit çok koyu nötr zemin
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0A0A0C))
    ) {
        // 2. Tüm Sayfayı Saran "Ambient Poster" Katmanı
        ambientAtmosphere.bitmap?.let { ambientBitmap ->
            Image(
                bitmap = ambientBitmap,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                filterQuality = FilterQuality.High,
                modifier = Modifier.fillMaxSize()
            )
        }

        // 3. Okunabilirlik Perdesi (Nötr Koyu Scrim)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(ambientScrimBrush)
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Transparent)
                .navigationBarsPadding(),
            contentPadding = PaddingValues(bottom = 24.dp)
        ) {
            // 1. BACKDROP & HERO AREA (NUVIO-ONE STYLE)
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(390.dp)
                ) {
                    if (detail.posterUrl.isNotBlank() || detail.backdropUrl.isNotBlank()) {
                        AsyncImage(
                            model = if (detail.backdropUrl.isNotBlank()) detail.backdropUrl else detail.posterUrl,
                            contentDescription = detail.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                                .drawWithContent {
                                    drawContent()
                                    drawRect(
                                        brush = Brush.verticalGradient(
                                            colorStops = arrayOf(
                                                0.0f to Color.Black,
                                                0.55f to Color.Black,
                                                0.85f to Color.Black.copy(alpha = 0.35f),
                                                1.0f to Color.Transparent
                                            )
                                        ),
                                        blendMode = BlendMode.DstIn
                                    )
                                }
                        )
                    }

                    // Soft readability vignette over hero fading cleanly to transparent
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colorStops = arrayOf(
                                        0.0f to Color.Black.copy(alpha = 0.22f),
                                        0.50f to Color.Black.copy(alpha = 0.38f),
                                        0.85f to Color.Black.copy(alpha = 0.20f),
                                        1.0f to Color.Transparent
                                    )
                                )
                            )
                    )

                    // Floating Title & Badges Header
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(horizontal = 20.dp, vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        var logoLoadFailed by remember(detail.logoUrl) { mutableStateOf(false) }
                        val showLogo = !detail.logoUrl.isNullOrBlank() && !logoLoadFailed

                        if (showLogo) {
                            val maxLogoHeight = if (isTv) 120.dp else 100.dp
                            AsyncImage(
                                model = detail.logoUrl,
                                contentDescription = detail.title,
                                contentScale = ContentScale.Fit,
                                onError = { logoLoadFailed = true },
                                modifier = Modifier
                                    .fillMaxWidth(0.70f)
                                    .heightIn(max = maxLogoHeight)
                                    .padding(bottom = 8.dp)
                            )
                        } else {
                            Text(
                                text = detail.title.uppercase(),
                                fontSize = 26.sp,
                                fontWeight = FontWeight.Black,
                                color = Color.White,
                                lineHeight = 30.sp,
                                letterSpacing = 1.2.sp,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(bottom = 8.dp)
                            )
                        }

                        // NUVIO-ONE RATING BADGES (IMDb, TMDb, Age, Status)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(bottom = 10.dp)
                        ) {
                            // IMDb Badge
                            Surface(
                                color = Color(0xFFF5C518),
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                ) {
                                    Icon(
                                        Icons.Default.Star,
                                        contentDescription = "IMDb",
                                        tint = Color.Black,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Text(
                                        text = "${detail.imdbRating} IMDb",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp,
                                        color = Color.Black
                                    )
                                }
                            }

                            // TMDb Badge
                            Surface(
                                color = Color(0xFF01B4E4),
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = "${detail.tmdbRating} TMDb",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                )
                            }

                            // Smart Signs & Age Rating Badges
                            val smartSigns = remember(detail) { detail.getSmartSigns() }
                            if (smartSigns.isNotEmpty()) {
                                SmartSignBadgesRow(signs = smartSigns)
                            } else if (detail.ageRating.isNotBlank()) {
                                Surface(
                                    color = Color.Transparent,
                                    shape = RoundedCornerShape(6.dp),
                                    modifier = Modifier.border(1.dp, Color(0xFFFF4757), RoundedCornerShape(6.dp))
                                ) {
                                    Text(
                                        text = detail.ageRating,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp,
                                        color = Color(0xFFFF4757),
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                    )
                                }
                            }

                            // Status Badge
                            Surface(
                                color = Color(0xFF10B981).copy(alpha = 0.2f),
                                shape = RoundedCornerShape(6.dp),
                                modifier = Modifier.border(1.dp, Color(0xFF10B981), RoundedCornerShape(6.dp))
                            ) {
                                Text(
                                    text = detail.status.uppercase(),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp,
                                    color = Color(0xFF10B981),
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                )
                            }
                        }

                        // GENRE CHIPS ROW
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(bottom = 6.dp)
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
                                            val code = primaryEpisode?.episodeCode?.ifBlank { "S1 B1" } ?: "S1 B1"
                                            "$code Devam Et • ${WatchProgressHelper.formatTimestamp(resumeProgress.positionMs)}"
                                        }
                                        resumeProgress != null -> {
                                            "DEVAM ET • ${WatchProgressHelper.formatTimestamp(resumeProgress.positionMs)}"
                                        }
                                        isSeries -> {
                                            val code = detail.episodes.firstOrNull()?.episodeCode?.ifBlank { "S1 B1" } ?: "S1 B1"
                                            "$code Oynat"
                                        }
                                        else -> "OYNAT"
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
                                    .clickable { isTrailerDialogOpen = true }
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
                                        color = if (isSelected) Color(0xFF39352B) else ambientSurfaceBase.copy(alpha = 0.55f),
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

                item {
                    val filteredEpisodes = (episodesBySeason[selectedSeason] ?: detail.episodes).filter { ep ->
                        ep.title.contains(episodeSearchQuery, ignoreCase = true) ||
                                ep.episodeCode.contains(episodeSearchQuery, ignoreCase = true)
                    }

                    if (filteredEpisodes.isNotEmpty()) {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 20.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            items(filteredEpisodes) { ep ->
                                Card(
                                    modifier = Modifier
                                        .width(260.dp)
                                        .tvFocusHighlight(shape = RoundedCornerShape(14.dp), scaleOnFocus = 1.03f)
                                        .clickable(enabled = ep.url.isNotBlank()) { onPlayEpisode(ep) },
                                    colors = CardDefaults.cardColors(containerColor = ambientCardColor),
                                    border = BorderStroke(1.dp, ambientBorderColor),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Column {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(140.dp)
                                                .background(ambientSurfaceBase.copy(alpha = 0.60f))
                                        ) {
                                            if (ep.thumbnailUrl.isNotBlank() || detail.posterUrl.isNotBlank()) {
                                                AsyncImage(
                                                    model = if (ep.thumbnailUrl.isNotBlank()) ep.thumbnailUrl else detail.posterUrl,
                                                    contentDescription = ep.title,
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier.fillMaxSize()
                                                )
                                            }

                                            Surface(
                                                color = Color.Black.copy(alpha = 0.65f),
                                                shape = CircleShape,
                                                modifier = Modifier.align(Alignment.Center)
                                            ) {
                                                Icon(
                                                    Icons.Default.PlayArrow,
                                                    contentDescription = "Oynat",
                                                    tint = Color.White,
                                                    modifier = Modifier.padding(10.dp).size(24.dp)
                                                )
                                            }

                                            if (ep.episodeCode.isNotBlank()) {
                                                Surface(
                                                    color = Color(0xFF8B5CF6),
                                                    shape = RoundedCornerShape(4.dp),
                                                    modifier = Modifier
                                                        .align(Alignment.TopStart)
                                                        .padding(8.dp)
                                                ) {
                                                    Text(
                                                        text = ep.episodeCode,
                                                        color = Color.White,
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 11.sp,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }

                                            val epProgress = watchProgressByEpisodeKey[
                                                WatchProgressHelper.normalizeEpisodeKey(ep.url)
                                            ]
                                            if (epProgress != null && epProgress.isCompleted) {
                                                Surface(
                                                    color = Color(0xFF10B981).copy(alpha = 0.9f),
                                                    shape = RoundedCornerShape(4.dp),
                                                    modifier = Modifier
                                                        .align(Alignment.TopEnd)
                                                        .padding(8.dp)
                                                ) {
                                                    Text(
                                                        text = "İzlendi",
                                                        color = Color.White,
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 10.sp,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                    )
                                                }
                                            } else if (epProgress != null && epProgress.isResumable) {
                                                Surface(
                                                    color = Color.Black.copy(alpha = 0.72f),
                                                    shape = RoundedCornerShape(4.dp),
                                                    modifier = Modifier
                                                        .align(Alignment.BottomEnd)
                                                        .padding(end = 8.dp, bottom = 10.dp)
                                                ) {
                                                    Text(
                                                        text = WatchProgressHelper.formatTimestamp(epProgress.positionMs),
                                                        color = Color.White,
                                                        fontWeight = FontWeight.SemiBold,
                                                        fontSize = 10.sp,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }

                                            if (epProgress != null && epProgress.progressFraction > 0.01f) {
                                                Box(
                                                    modifier = Modifier
                                                        .align(Alignment.BottomStart)
                                                        .fillMaxWidth()
                                                        .height(4.dp)
                                                        .background(Color.White.copy(alpha = 0.25f))
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .fillMaxHeight()
                                                            .fillMaxWidth(epProgress.progressFraction.coerceIn(0.03f, 1f))
                                                            .background(
                                                                if (epProgress.isCompleted) Color(0xFF10B981) else Color(0xFF8B5CF6)
                                                            )
                                                    )
                                                }
                                            }
                                        }

                                        Column(modifier = Modifier.padding(12.dp)) {
                                            Text(
                                                text = ep.title,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 14.sp,
                                                color = Color.White,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(ep.duration, fontSize = 11.sp, color = Color.Gray)
                                                Text(ep.airDate, fontSize = 11.sp, color = Color.Gray)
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
                                .tvFocusHighlight(shape = RoundedCornerShape(16.dp), scaleOnFocus = 1.02f)
                                .clickable { isTrailerDialogOpen = true },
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
                                        model = if (detail.backdropUrl.isNotBlank()) detail.backdropUrl else detail.posterUrl,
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
                                                .background(ambientSurfaceBase.copy(alpha = 0.60f))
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
        }

        // In-app YouTube trailer player with a custom fullscreen surface.
        if (isTrailerDialogOpen) {
            val trailerCloseFocusRequester = remember { FocusRequester() }
            LaunchedEffect(isTrailerFullscreen) {
                if (!isTrailerFullscreen) {
                    delay(80L)
                    trailerCloseFocusRequester.safeRequestFocus()
                }
            }
            val trailerEmbedUrl = remember(detail) {
                if (detail.trailerUrl.isNotBlank() && (detail.trailerUrl.contains("youtube.com") || detail.trailerUrl.contains("youtu.be"))) {
                    if (detail.trailerUrl.contains("embed/")) {
                        detail.trailerUrl
                    } else if (detail.trailerUrl.contains("v=")) {
                        val key = detail.trailerUrl.substringAfter("v=").substringBefore("&")
                        "https://www.youtube-nocookie.com/embed/$key?autoplay=1&playsinline=1&rel=0"
                    } else {
                        val key = detail.trailerUrl.substringAfterLast("/")
                        "https://www.youtube-nocookie.com/embed/$key?autoplay=1&playsinline=1&rel=0"
                    }
                } else if (detail.trailerUrl.startsWith("http")) {
                    detail.trailerUrl
                } else {
                    "https://www.youtube.com/results?search_query=${Uri.encode(detail.title + " official trailer")}"
                }
            }

            fun leaveTrailerFullscreen() {
                fullscreenVideoView?.let { videoView ->
                    (videoView.parent as? ViewGroup)?.removeView(videoView)
                }
                fullscreenVideoView = null
                trailerWebView?.visibility = View.VISIBLE
                fullscreenCallback?.onCustomViewHidden()
                fullscreenCallback = null
                isTrailerFullscreen = false
                activity?.let { host ->
                    if (!isTv) {
                        host.requestedOrientation = previousRequestedOrientation
                    }
                    WindowInsetsControllerCompat(host.window, host.window.decorView)
                        .show(WindowInsetsCompat.Type.systemBars())
                }
            }

            BackHandler(enabled = isTrailerFullscreen) {
                leaveTrailerFullscreen()
            }

            Dialog(
                onDismissRequest = {
                    if (isTrailerFullscreen) leaveTrailerFullscreen()
                    isTrailerDialogOpen = false
                },
                properties = DialogProperties(
                    usePlatformDefaultWidth = false,
                    decorFitsSystemWindows = !isTrailerFullscreen
                )
            ) {
                val dialogView = LocalView.current
                SideEffect {
                    val dialogWindow = (dialogView as? DialogWindowProvider)?.window
                        ?: (dialogView.parent as? DialogWindowProvider)?.window
                        ?: (dialogView.parent?.parent as? DialogWindowProvider)?.window
                    dialogWindow?.setLayout(
                        WindowManager.LayoutParams.MATCH_PARENT,
                        if (isTrailerFullscreen) {
                            WindowManager.LayoutParams.MATCH_PARENT
                        } else {
                            WindowManager.LayoutParams.WRAP_CONTENT
                        }
                    )
                }

                Surface(
                    shape = if (isTrailerFullscreen) RoundedCornerShape(0.dp) else RoundedCornerShape(20.dp),
                    color = if (isTrailerFullscreen) Color.Black else Color(0xFF14141E),
                    modifier = if (isTrailerFullscreen) {
                        Modifier.fillMaxSize()
                    } else {
                        Modifier
                            .fillMaxWidth(if (isTv) 0.84f else 0.96f)
                            .padding(8.dp)
                    }
                ) {
                    Column(
                        modifier = if (isTrailerFullscreen) Modifier.fillMaxSize() else Modifier.padding(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        if (!isTrailerFullscreen) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${detail.title} - Fragman",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = { isTrailerDialogOpen = false },
                                    modifier = Modifier
                                        .focusRequester(trailerCloseFocusRequester)
                                        .tvFocusHighlight(shape = CircleShape)
                                ) {
                                    Icon(Icons.Default.Close, contentDescription = "Kapat", tint = Color.White)
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                        }

                        Box(
                            modifier = if (isTrailerFullscreen) {
                                Modifier.fillMaxSize()
                            } else {
                                Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(16f / 9f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color.Black)
                            },
                            contentAlignment = Alignment.Center
                        ) {
                            AndroidView(
                                factory = { ctx ->
                                    FrameLayout(ctx).apply {
                                        val container = this
                                        val playerView = try {
                                            WebView(ctx)
                                        } catch (_: Throwable) {
                                            null
                                        }
                                        if (playerView != null) {
                                            playerView.apply {
                                                trailerWebView = this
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
                                                webChromeClient = object : WebChromeClient() {
                                                    override fun onShowCustomView(
                                                        view: View?,
                                                        callback: CustomViewCallback?
                                                    ) {
                                                        if (view == null) return
                                                        (view.parent as? ViewGroup)?.removeView(view)
                                                        container.addView(
                                                            view,
                                                            FrameLayout.LayoutParams(
                                                                ViewGroup.LayoutParams.MATCH_PARENT,
                                                                ViewGroup.LayoutParams.MATCH_PARENT
                                                            )
                                                        )
                                                        trailerWebView?.visibility = View.GONE
                                                        fullscreenVideoView = view
                                                        fullscreenCallback = callback
                                                        isTrailerFullscreen = true
                                                        activity?.let { host ->
                                                            if (!isTv) {
                                                                previousRequestedOrientation = host.requestedOrientation
                                                                host.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                                                            }
                                                            WindowInsetsControllerCompat(host.window, host.window.decorView)
                                                                .hide(WindowInsetsCompat.Type.systemBars())
                                                        }
                                                    }

                                                    override fun onHideCustomView() {
                                                        leaveTrailerFullscreen()
                                                    }
                                                }
                                                webViewClient = WebViewClient()
                                            }
                                            container.addView(
                                                playerView,
                                                FrameLayout.LayoutParams(
                                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                                    ViewGroup.LayoutParams.MATCH_PARENT
                                                )
                                            )
                                            playerView.loadUrl(
                                                trailerEmbedUrl,
                                                mapOf("Referer" to "https://com.example.falcontv/")
                                            )
                                        }
                                    }
                                },
                                update = { container ->
                                    trailerWebView?.let { playerView ->
                                        if (playerView.parent !== container && fullscreenVideoView == null) {
                                            (playerView.parent as? ViewGroup)?.removeView(playerView)
                                            container.addView(
                                                playerView,
                                                FrameLayout.LayoutParams(
                                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                                    ViewGroup.LayoutParams.MATCH_PARENT
                                                )
                                            )
                                        }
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
                                    fullscreenVideoView?.let { videoView ->
                                        (videoView.parent as? ViewGroup)?.removeView(videoView)
                                    }
                                    trailerWebView = null
                                    fullscreenVideoView = null
                                },
                                modifier = Modifier.fillMaxSize()
                            )

                            if (isTrailerFullscreen) {
                                IconButton(
                                    onClick = { leaveTrailerFullscreen() },
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(12.dp)
                                        .background(Color.Black.copy(alpha = 0.5f), CircleShape)
                                        .tvFocusHighlight(shape = CircleShape)
                                ) {
                                    Icon(Icons.Default.Close, contentDescription = "Tam ekrandan çık", tint = Color.White)
                                }
                            }
                        }
                    }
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

private data class AmbientPosterAtmosphere(
    val bitmap: ImageBitmap? = null,
    val extractedColor: Color = Color(0xFF1A1A1F)
)

@Composable
private fun rememberAmbientPosterAtmosphere(
    posterUrl: String,
    fallbackUrl: String = ""
): AmbientPosterAtmosphere {
    val context = LocalContext.current
    var atmosphere by remember(posterUrl) { mutableStateOf(AmbientPosterAtmosphere()) }

    LaunchedEffect(posterUrl, fallbackUrl) {
        val candidateUrls = listOf(posterUrl, fallbackUrl).filter { it.isNotBlank() }.distinct()
        if (candidateUrls.isEmpty()) {
            atmosphere = AmbientPosterAtmosphere()
            return@LaunchedEffect
        }
        atmosphere = withContext(Dispatchers.Default) {
            val loader = Coil.imageLoader(context)
            var loadedBitmap: Bitmap? = null
            for (url in candidateUrls) {
                val decoded = runCatching {
                    val request = ImageRequest.Builder(context)
                        .data(url)
                        .size(48, 72)
                        .precision(Precision.INEXACT)
                        .allowHardware(false)
                        .bitmapConfig(Bitmap.Config.ARGB_8888)
                        .build()
                    val drawable = (loader.execute(request) as? SuccessResult)?.drawable
                    (drawable as? BitmapDrawable)?.bitmap
                }.getOrNull()
                if (decoded != null && !decoded.isRecycled && decoded.width > 0 && decoded.height > 0) {
                    loadedBitmap = decoded
                    break
                }
            }

            val sourceBitmap = loadedBitmap ?: return@withContext AmbientPosterAtmosphere()
            val (targetW, targetH) = if (sourceBitmap.width >= sourceBitmap.height) {
                72 to maxOf(1, (72f * sourceBitmap.height / sourceBitmap.width).toInt())
            } else {
                maxOf(1, (72f * sourceBitmap.width / sourceBitmap.height).toInt()) to 72
            }
            val tinyBitmap = runCatching {
                if (sourceBitmap.width == targetW && sourceBitmap.height == targetH) {
                    sourceBitmap
                } else {
                    Bitmap.createScaledBitmap(sourceBitmap, targetW, targetH, true)
                }
            }.getOrElse { sourceBitmap }

            val extractedColor = extractMutedPosterColor(tinyBitmap)
            val blurredBitmap = applyFastSoftwareBlur(tinyBitmap, radius = 3)
            if (tinyBitmap !== sourceBitmap && tinyBitmap !== blurredBitmap && !tinyBitmap.isRecycled) {
                tinyBitmap.recycle()
            }
            AmbientPosterAtmosphere(
                bitmap = blurredBitmap.asImageBitmap(),
                extractedColor = extractedColor
            )
        }
    }

    return atmosphere
}

private fun extractMutedPosterColor(bitmap: Bitmap): Color {
    val fallback = Color(0xFF1A1A1F)
    if (bitmap.isRecycled || bitmap.width <= 0 || bitmap.height <= 0) return fallback
    val readable = if (bitmap.config == Bitmap.Config.ARGB_8888) {
        bitmap
    } else {
        runCatching { bitmap.copy(Bitmap.Config.ARGB_8888, false) }.getOrNull() ?: return fallback
    }
    return try {
        val pixels = IntArray(readable.width * readable.height)
        readable.getPixels(pixels, 0, readable.width, 0, 0, readable.width, readable.height)
        val hsv = FloatArray(3)

        var mutedR = 0f
        var mutedG = 0f
        var mutedB = 0f
        var mutedWeightSum = 0f

        var avgR = 0L
        var avgG = 0L
        var avgB = 0L
        var avgCount = 0

        for (pixel in pixels) {
            val alpha = (pixel ushr 24) and 0xFF
            if (alpha < 128) continue
            val r = (pixel ushr 16) and 0xFF
            val g = (pixel ushr 8) and 0xFF
            val b = pixel and 0xFF
            android.graphics.Color.RGBToHSV(r, g, b, hsv)
            val sat = hsv[1]
            val value = hsv[2]

            if (value in 0.06f..0.90f) {
                avgR += r
                avgG += g
                avgB += b
                avgCount++
            }
            if (sat >= 0.12f && value in 0.12f..0.78f) {
                val satScore = 1f - abs(sat - 0.42f).coerceAtMost(0.42f) / 0.42f
                val valScore = 1f - abs(value - 0.40f).coerceAtMost(0.40f) / 0.40f
                val weight = 0.25f + satScore * 0.45f + valScore * 0.30f
                mutedR += r * weight
                mutedG += g * weight
                mutedB += b * weight
                mutedWeightSum += weight
            }
        }

        val finalR: Int
        val finalG: Int
        val finalB: Int
        when {
            mutedWeightSum > 0f -> {
                finalR = (mutedR / mutedWeightSum).toInt().coerceIn(0, 255)
                finalG = (mutedG / mutedWeightSum).toInt().coerceIn(0, 255)
                finalB = (mutedB / mutedWeightSum).toInt().coerceIn(0, 255)
            }
            avgCount > 0 -> {
                finalR = (avgR / avgCount).toInt().coerceIn(0, 255)
                finalG = (avgG / avgCount).toInt().coerceIn(0, 255)
                finalB = (avgB / avgCount).toInt().coerceIn(0, 255)
            }
            else -> return fallback
        }

        android.graphics.Color.RGBToHSV(finalR, finalG, finalB, hsv)
        hsv[1] = hsv[1].coerceAtMost(0.60f)
        hsv[2] = hsv[2].coerceIn(0.18f, 0.58f)
        Color(android.graphics.Color.HSVToColor(hsv))
    } catch (_: Throwable) {
        fallback
    } finally {
        if (readable !== bitmap && !readable.isRecycled) {
            readable.recycle()
        }
    }
}


