package com.example.falcontv.ui.screens

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.falcontv.data.model.ContentItem
import com.example.falcontv.data.model.DiscoveryCatalogs
import com.example.falcontv.data.model.HeroBannerItem
import com.example.falcontv.data.model.resolvePlatformLogo
import com.example.falcontv.data.tmdb.TmdbClient
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale

@Composable
fun TvCinematicHeroArea(
    heroItems: List<HeroBannerItem>,
    isHeroFocused: Boolean,
    focusedPreviewItem: ContentItem?,
    onPlayHeroNow: (HeroBannerItem) -> Unit,
    onOpenHeroDetails: (HeroBannerItem) -> Unit,
    heroPlayFocusRequester: FocusRequester,
    onFocusChange: (Boolean) -> Unit,
    onMoveUp: (() -> Boolean)?,
    onMoveDown: (() -> Boolean)?,
    onMoveLeft: (() -> Boolean)?,
    modifier: Modifier = Modifier
) {
    val configuration = LocalConfiguration.current
    val screenHeight = configuration.screenHeightDp.dp
    val targetHeight = if (isHeroFocused) (screenHeight * 0.60f) else (screenHeight * 0.55f)
    val heroAreaHeight by animateDpAsState(targetValue = targetHeight, animationSpec = tween(300), label = "hero_height")
    val previewOverviewCache = remember { mutableMapOf<String, String>() }
    val previewLogoCache = remember { mutableMapOf<String, String>() }
    val previewAgeRatingCache = remember { mutableMapOf<String, String>() }
    val previewTmdbClient = remember { TmdbClient("b449f32abc0c4d9b7178470eb59fd20e") }

    val pagerState = rememberPagerState(pageCount = { heroItems.size })
    val scope = rememberCoroutineScope()

    var isPlayFocused by remember { mutableStateOf(false) }
    var isDetailsFocused by remember { mutableStateOf(false) }
    val detailsFocusRequester = remember { FocusRequester() }

    var autoScrollResetToken by remember { mutableIntStateOf(0) }
    var activeTargetPage by remember { mutableIntStateOf(0) }
    var slideJob by remember { mutableStateOf<Job?>(null) }

    LaunchedEffect(heroItems.size) {
        if (heroItems.isNotEmpty() && activeTargetPage >= heroItems.size) {
            activeTargetPage = 0
            pagerState.scrollToPage(0)
        }
    }

    LaunchedEffect(pagerState.settledPage) {
        if (slideJob?.isActive != true && heroItems.isNotEmpty()) {
            activeTargetPage = pagerState.settledPage.coerceIn(0, heroItems.lastIndex)
        }
    }

    // Otomatik slayt geçişi: kullanıcı manuel değiştirdiğinde zamanlayıcı sıfırlanır
    LaunchedEffect(isHeroFocused, heroItems.size, pagerState.settledPage, autoScrollResetToken) {
        if (isHeroFocused && heroItems.size > 1) {
            delay(7000L)
            val next = (pagerState.currentPage + 1) % heroItems.size
            activeTargetPage = next
            pagerState.animateScrollToPage(next)
        }
    }

    fun goToSlide(targetPage: Int, isManual: Boolean) {
        if (heroItems.size <= 1) return
        val safeTarget = targetPage.coerceIn(0, heroItems.lastIndex)
        activeTargetPage = safeTarget
        if (isManual) {
            autoScrollResetToken++
        }
        slideJob?.cancel()
        slideJob = scope.launch {
            pagerState.animateScrollToPage(safeTarget)
        }
    }

    Box(modifier = modifier
        .fillMaxWidth()
        .height(heroAreaHeight)
        .clipToBounds()
        .background(Color(0xFF0B0B0F))
    ) {
        if (isHeroFocused) {
            if (heroItems.isNotEmpty()) {
                val safeCurrentPage = pagerState.currentPage.coerceIn(0, heroItems.lastIndex)
                val currentHero = heroItems[safeCurrentPage]

                // Backdrop Pager (butonlar pager dışında olduğundan slayt değişirken odak korunur)
                HorizontalPager(
                    state = pagerState,
                    userScrollEnabled = false,
                    beyondViewportPageCount = 1,
                    modifier = Modifier.fillMaxSize()
                ) { page ->
                    val slideHero = heroItems.getOrNull(page) ?: return@HorizontalPager
                    AsyncImage(
                        model = slideHero.backdropUrl.ifBlank { slideHero.posterUrl },
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        alignment = Alignment.TopCenter,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                // Gradient
                Box(modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(Color(0xFF0B0B0F), Color(0xAA0B0B0F), Color.Transparent),
                            startX = 0f,
                            endX = 1200f
                        )
                    )
                )
                Box(modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Transparent, Color(0xAA0B0B0F), Color(0xFF0B0B0F)),
                            startY = 0f,
                            endY = Float.POSITIVE_INFINITY
                        )
                    )
                )

                // Left Content
                Column(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(0.5f)
                        .padding(start = 56.dp, bottom = 48.dp),
                    verticalArrangement = Arrangement.Bottom
                ) {
                    Text(
                        text = currentHero.badgeLabel,
                        color = MaterialTheme.colorScheme.primary,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )

                    if (currentHero.logoUrl.isNotEmpty()) {
                        AsyncImage(
                            model = currentHero.logoUrl,
                            contentDescription = currentHero.title,
                            contentScale = ContentScale.Fit,
                            alignment = Alignment.CenterStart,
                            modifier = Modifier
                                .height(76.dp)
                                .padding(bottom = 10.dp)
                        )
                    } else {
                        Text(
                            text = currentHero.title,
                            color = Color.White,
                            style = MaterialTheme.typography.displaySmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(bottom = 10.dp)
                        )
                    }

                    val heroMetaInfo = listOfNotNull(
                        currentHero.primaryGenre.trim().takeIf { it.isNotBlank() },
                        currentHero.year.trim().takeIf { it.isNotBlank() },
                        if (currentHero.rating > 0.0) {
                            "★ ${String.format(Locale.US, "%.1f", currentHero.rating)}"
                        } else {
                            null
                        }
                    ).joinToString(" • ")

                    val cleanOverview = currentHero.overview
                        .trim()
                        .takeUnless { it.contains("yüksek kalitede izlemeye hazır", ignoreCase = true) }
                        .orEmpty()

                    if (heroMetaInfo.isNotBlank()) {
                        Text(
                            text = heroMetaInfo,
                            color = Color.White.copy(alpha = 0.88f),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(bottom = if (cleanOverview.isNotBlank()) 8.dp else 20.dp)
                        )
                    }

                    if (cleanOverview.isNotBlank()) {
                        Text(
                            text = cleanOverview,
                            color = Color.LightGray,
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(bottom = 20.dp)
                        )
                    } else if (heroMetaInfo.isBlank()) {
                        Spacer(modifier = Modifier.height(16.dp))
                    }

                    Row {
                        Button(
                            onClick = { onPlayHeroNow(currentHero) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isPlayFocused) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.82f)
                                },
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier
                                .focusRequester(heroPlayFocusRequester)
                                .tvFocusHighlight(shape = RoundedCornerShape(50), scaleFactor = 1.05f, isTv = true)
                                .onFocusChanged {
                                    isPlayFocused = it.isFocused
                                    if (it.isFocused) onFocusChange(true)
                                }
                                .onPreviewKeyEvent { ev ->
                                    if (ev.type == KeyEventType.KeyDown) {
                                        when (ev.key) {
                                            Key.DirectionLeft -> {
                                                val currentIdx = if (slideJob?.isActive == true) {
                                                    activeTargetPage
                                                } else {
                                                    pagerState.currentPage
                                                }
                                                if (heroItems.size > 1 && currentIdx > 0) {
                                                    goToSlide(currentIdx - 1, isManual = true)
                                                    true
                                                } else {
                                                    onMoveLeft?.invoke() ?: false
                                                }
                                            }
                                            Key.DirectionRight -> {
                                                detailsFocusRequester.safeRequestFocus()
                                                true
                                            }
                                            Key.DirectionUp -> onMoveUp?.invoke() ?: false
                                            Key.DirectionDown -> onMoveDown?.invoke() ?: false
                                            else -> false
                                        }
                                    } else {
                                        false
                                    }
                                }
                        ) {
                            Text("Hemen İzle")
                        }

                        Spacer(modifier = Modifier.width(16.dp))

                        Button(
                            onClick = { onOpenHeroDetails(currentHero) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isDetailsFocused) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    Color(0x33FFFFFF)
                                },
                                contentColor = if (isDetailsFocused) MaterialTheme.colorScheme.onPrimary else Color.White
                            ),
                            modifier = Modifier
                                .focusRequester(detailsFocusRequester)
                                .tvFocusHighlight(shape = RoundedCornerShape(50), scaleFactor = 1.05f, isTv = true)
                                .onFocusChanged {
                                    isDetailsFocused = it.isFocused
                                    if (it.isFocused) onFocusChange(true)
                                }
                                .onPreviewKeyEvent { ev ->
                                    if (ev.type == KeyEventType.KeyDown) {
                                        when (ev.key) {
                                            Key.DirectionLeft -> {
                                                heroPlayFocusRequester.safeRequestFocus()
                                                true
                                            }
                                            Key.DirectionRight -> {
                                                if (heroItems.size > 1) {
                                                    val currentIdx = if (slideJob?.isActive == true) {
                                                        activeTargetPage
                                                    } else {
                                                        pagerState.currentPage
                                                    }
                                                    val next = (currentIdx + 1) % heroItems.size
                                                    goToSlide(next, isManual = true)
                                                }
                                                true
                                            }
                                            Key.DirectionUp -> onMoveUp?.invoke() ?: false
                                            Key.DirectionDown -> onMoveDown?.invoke() ?: false
                                            else -> false
                                        }
                                    } else {
                                        false
                                    }
                                }
                        ) {
                            Text("Detaylar")
                        }
                    }
                }

                // Indicators
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 16.dp),
                    horizontalArrangement = Arrangement.Center
                ) {
                    repeat(heroItems.size) { index ->
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 4.dp)
                                .size(if (index == safeCurrentPage) 8.dp else 6.dp)
                                .background(
                                    color = if (index == safeCurrentPage) Color.White else Color.Gray,
                                    shape = CircleShape
                                )
                        )
                    }
                }
            }
        } else {
            // Live Preview Mode (Amazon Prime Video oranları)
            Crossfade(
                targetState = focusedPreviewItem,
                animationSpec = tween(350),
                label = "tv_live_preview_crossfade"
            ) { item ->
                if (item != null) {
                    val directOverview = remember(item.overview) {
                        item.overview
                            ?.trim()
                            ?.takeUnless { it.contains("yüksek kalitede izlemeye hazır", ignoreCase = true) }
                            .orEmpty()
                    }
                    val directLogoUrl = remember(item.logoUrl) { item.logoUrl?.trim().orEmpty() }
                    val cacheKey = item.detailUrl.ifBlank { item.id }

                    var fetchedOverview by remember(cacheKey) {
                        mutableStateOf(previewOverviewCache[cacheKey].orEmpty())
                    }
                    var fetchedLogoUrl by remember(cacheKey) {
                        mutableStateOf(previewLogoCache[cacheKey].orEmpty())
                    }
                    var fetchedAgeRating by remember(cacheKey) {
                        mutableStateOf(previewAgeRatingCache[cacheKey].orEmpty())
                    }

                    LaunchedEffect(cacheKey, directOverview, directLogoUrl) {
                        val needsOverview = directOverview.isBlank() && fetchedOverview.isBlank()
                        val needsLogo = directLogoUrl.isBlank() && fetchedLogoUrl.isBlank()
                        if (!needsOverview && !needsLogo) return@LaunchedEffect

                        val url = item.detailUrl
                        var resolvedOverview: String? = null
                        var resolvedLogo: String? = null
                        var resolvedAgeRating: String? = null

                        if (url.startsWith("tmdb://movie/", ignoreCase = true)) {
                            val tmdbId = url.substringAfter("tmdb://movie/").substringBefore("?").substringBefore("/").toIntOrNull()
                            if (tmdbId != null && tmdbId > 0) {
                                val detail = previewTmdbClient.getMovieDetails(tmdbId).getOrNull()
                                resolvedOverview = detail?.overview
                                resolvedLogo = detail?.bestLogoUrl
                                resolvedAgeRating = detail?.computedAgeRating
                            }
                        } else if (url.startsWith("tmdb://tv/", ignoreCase = true)) {
                            val tmdbId = url.substringAfter("tmdb://tv/").substringBefore("?").substringBefore("/").toIntOrNull()
                            if (tmdbId != null && tmdbId > 0) {
                                val detail = previewTmdbClient.getTvDetails(tmdbId).getOrNull()
                                resolvedOverview = detail?.overview
                                resolvedLogo = detail?.bestLogoUrl
                                resolvedAgeRating = detail?.computedAgeRating
                            }
                        } else if (item.title.isNotBlank()) {
                            val firstMatch = previewTmdbClient.searchMulti(item.title).getOrNull()?.firstOrNull()
                            if (firstMatch != null) {
                                when (firstMatch.mediaType) {
                                    "tv" -> {
                                        val detail = previewTmdbClient.getTvDetails(firstMatch.id).getOrNull()
                                        resolvedOverview = detail?.overview
                                        resolvedLogo = detail?.bestLogoUrl
                                        resolvedAgeRating = detail?.computedAgeRating
                                    }
                                    "movie" -> {
                                        val detail = previewTmdbClient.getMovieDetails(firstMatch.id).getOrNull()
                                        resolvedOverview = detail?.overview
                                        resolvedLogo = detail?.bestLogoUrl
                                        resolvedAgeRating = detail?.computedAgeRating
                                    }
                                }
                            }
                        }

                        val cleanResolvedOverview = resolvedOverview
                            ?.trim()
                            ?.takeUnless { it.contains("yüksek kalitede izlemeye hazır", ignoreCase = true) }
                            .orEmpty()
                        if (cleanResolvedOverview.isNotBlank()) {
                            previewOverviewCache[cacheKey] = cleanResolvedOverview
                            fetchedOverview = cleanResolvedOverview
                        }
                        if (resolvedLogo != null && resolvedLogo.isNotBlank()) {
                            previewLogoCache[cacheKey] = resolvedLogo
                            fetchedLogoUrl = resolvedLogo
                        }
                        if (resolvedAgeRating != null && resolvedAgeRating.isNotBlank()) {
                            previewAgeRatingCache[cacheKey] = resolvedAgeRating
                            fetchedAgeRating = resolvedAgeRating
                        }

                        val cleanResolvedLogo = resolvedLogo?.trim().orEmpty()
                        if (cleanResolvedLogo.isNotBlank()) {
                            previewLogoCache[cacheKey] = cleanResolvedLogo
                            fetchedLogoUrl = cleanResolvedLogo
                        }
                    }

                    val displayOverview = directOverview.ifBlank { fetchedOverview }
                    val effectiveLogoUrl = directLogoUrl.ifBlank { fetchedLogoUrl }
                    val bgUrl = item.backdropUrl?.takeIf { it.isNotBlank() } ?: item.posterUrl

                    Box(modifier = Modifier.fillMaxSize()) {
                        // Sağdaki Backdrop Görseli (TopCenter ile yüzler/başlar kesilmez)
                        AsyncImage(
                            model = bgUrl,
                            contentDescription = item.title,
                            contentScale = ContentScale.Crop,
                            alignment = Alignment.TopCenter,
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .fillMaxWidth(0.70f)
                                .fillMaxHeight()
                        )

                        // Sol metin alanını backdrop ile yumuşakça birleştiren yatay gradyan
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.horizontalGradient(
                                        colorStops = arrayOf(
                                            0.0f to Color(0xFF0B0B0F),
                                            0.30f to Color(0xFF0B0B0F),
                                            0.46f to Color(0xCC0B0B0F),
                                            0.62f to Color(0x440B0B0F),
                                            0.78f to Color.Transparent
                                        )
                                    )
                                )
                        )

                        // Alt sınırı kategori raflarına pürüzsüz bağlayan dikey gradyan
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        colorStops = arrayOf(
                                            0.0f to Color.Transparent,
                                            0.65f to Color.Transparent,
                                            0.88f to Color(0xBB0B0B0F),
                                            1.0f to Color(0xFF0B0B0F)
                                        )
                                    )
                                )
                        )

                        // Sol Bilgi Sütunu: Şeffaf platform logosu, başlık/logoUrl, meta satırı ve 2-3 satır özet
                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .fillMaxHeight()
                                .fillMaxWidth(0.54f)
                                .padding(start = 24.dp, top = 12.dp, bottom = 14.dp, end = 12.dp),
                            verticalArrangement = Arrangement.Bottom
                        ) {
                            val platformLogo = remember(
                                item.providerName,
                                item.platformLogoUrl,
                                item.platforms,
                                item.isPlatformLogoSquare
                            ) {
                                resolvePlatformLogo(
                                    providerName = item.providerName,
                                    platformLogoUrl = item.platformLogoUrl,
                                    platformIds = item.platforms,
                                    isSquareIcon = item.isPlatformLogoSquare
                                )
                            }

                            if (platformLogo != null) {
                                val logoColorFilter = if (platformLogo.requiresLightTintOnDark) {
                                    androidx.compose.ui.graphics.ColorFilter.tint(Color.White)
                                } else {
                                    null
                                }
                                when {
                                    platformLogo.isCompactLogo -> {
                                        AsyncImage(
                                            model = platformLogo.model,
                                            contentDescription = item.providerName.ifBlank { "Platform" },
                                            contentScale = ContentScale.Fit,
                                            alignment = Alignment.CenterStart,
                                            colorFilter = logoColorFilter,
                                            modifier = Modifier
                                                .padding(bottom = 6.dp)
                                                .sizeIn(maxWidth = 36.dp, maxHeight = 22.dp)
                                        )
                                    }
                                    platformLogo.isSquareIcon -> {
                                        AsyncImage(
                                            model = platformLogo.model,
                                            contentDescription = item.providerName.ifBlank { "Platform" },
                                            contentScale = ContentScale.Crop,
                                            colorFilter = logoColorFilter,
                                            modifier = Modifier
                                                .padding(bottom = 6.dp)
                                                .size(24.dp)
                                                .clip(RoundedCornerShape(6.dp))
                                        )
                                    }
                                    else -> {
                                        AsyncImage(
                                            model = platformLogo.model,
                                            contentDescription = item.providerName.ifBlank { "Platform" },
                                            contentScale = ContentScale.Fit,
                                            alignment = Alignment.CenterStart,
                                            colorFilter = logoColorFilter,
                                            modifier = Modifier
                                                .padding(bottom = 6.dp)
                                                .height(22.dp)
                                                .widthIn(max = 104.dp)
                                        )
                                    }
                                }
                            }

                            var titleLogoFailed by remember(effectiveLogoUrl) { mutableStateOf(false) }
                            val showTitleLogo = effectiveLogoUrl.isNotBlank() && !titleLogoFailed

                            if (showTitleLogo) {
                                AsyncImage(
                                    model = effectiveLogoUrl,
                                    contentDescription = item.title,
                                    contentScale = ContentScale.Fit,
                                    alignment = Alignment.CenterStart,
                                    onError = { titleLogoFailed = true },
                                    modifier = Modifier
                                        .heightIn(min = 36.dp, max = 56.dp)
                                        .widthIn(max = 260.dp)
                                        .padding(bottom = 6.dp)
                                )
                            } else {
                                Text(
                                    text = item.title,
                                    color = Color.White,
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(bottom = 6.dp)
                                )
                            }

                            val genreText = remember(item.category, item.genreIds, item.detailUrl) {
                                val rawCat = item.category.trim()
                                val isGeneric = rawCat.isBlank() ||
                                    rawCat.equals("Genel", ignoreCase = true) ||
                                    rawCat.equals("Film", ignoreCase = true) ||
                                    rawCat.equals("Dizi", ignoreCase = true)
                                if (!isGeneric) {
                                    rawCat
                                } else {
                                    val isMovie = !item.detailUrl.contains("tv", ignoreCase = true) &&
                                        !rawCat.equals("Dizi", ignoreCase = true)
                                    item.genreIds?.takeIf { it.isNotEmpty() }
                                        ?.let { DiscoveryCatalogs.resolveGenreName(it, isMovie = isMovie) }
                                        ?.takeIf { it.isNotBlank() }
                                        ?: rawCat.takeIf { it.isNotBlank() }
                                }
                            }

                            val ratingText = item.rating.trim()
                                .takeIf { it.isNotBlank() && it != "0.0" && it != "0" }
                                ?.let { "★ $it" }

                            val metaInfo = listOfNotNull(
                                genreText,
                                item.year.trim().takeIf { it.isNotBlank() },
                                ratingText
                            ).joinToString(" • ")

                            if (metaInfo.isNotBlank() || fetchedAgeRating.isNotBlank()) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (metaInfo.isNotBlank()) {
                                        Text(
                                            text = metaInfo,
                                            color = Color.White.copy(alpha = 0.88f),
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.padding(bottom = 6.dp)
                                        )
                                    }
                                    if (fetchedAgeRating.isNotBlank()) {
                                        val ageSign = com.example.falcontv.data.model.SmartSign.parseAgeRating(fetchedAgeRating)
                                        if (ageSign != null) {
                                            Spacer(modifier = Modifier.width(6.dp))
                                            SmartSignsRow(
                                                signs = listOf(ageSign),
                                                showLabels = false,
                                                modifier = Modifier.padding(bottom = 6.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            if (displayOverview.isNotBlank()) {
                                Text(
                                    text = displayOverview,
                                    color = Color.White.copy(alpha = 0.78f),
                                    style = MaterialTheme.typography.bodySmall,
                                    lineHeight = 18.sp,
                                    maxLines = 3,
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
