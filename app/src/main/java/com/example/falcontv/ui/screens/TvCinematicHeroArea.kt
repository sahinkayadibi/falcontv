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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import coil.compose.AsyncImage
import com.example.falcontv.data.model.ContentItem
import com.example.falcontv.data.model.HeroBannerItem
import com.example.falcontv.data.model.resolvePlatformLogo
import kotlinx.coroutines.launch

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
    val targetHeight = if (isHeroFocused) (screenHeight * 0.60f) else (screenHeight * 0.42f)
    val heroAreaHeight by animateDpAsState(targetValue = targetHeight, animationSpec = tween(300), label = "hero_height")

    val pagerState = rememberPagerState(pageCount = { heroItems.size })
    val scope = rememberCoroutineScope()

    var isPlayFocused by remember { mutableStateOf(false) }
    var isDetailsFocused by remember { mutableStateOf(false) }
    val detailsFocusRequester = remember { FocusRequester() }

    Box(modifier = modifier
        .fillMaxWidth()
        .height(heroAreaHeight)
        .background(Color(0xFF0B0B0F))
    ) {
        if (isHeroFocused) {
            if (heroItems.isNotEmpty()) {
                val currentHero = heroItems[pagerState.currentPage]

                // Backdrop
                AsyncImage(
                    model = currentHero.backdropUrl,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )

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
                            modifier = Modifier.height(80.dp).padding(bottom = 16.dp)
                        )
                    } else {
                        Text(
                            text = currentHero.title,
                            color = Color.White,
                            style = MaterialTheme.typography.displaySmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(bottom = 16.dp)
                        )
                    }

                    Text(
                        text = currentHero.overview,
                        color = Color.LightGray,
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(bottom = 24.dp)
                    )

                    Row(
                        modifier = Modifier.onPreviewKeyEvent { ev ->
                            if (ev.type == KeyEventType.KeyDown) {
                                when (ev.key) {
                                    Key.DirectionDown -> {
                                        onMoveDown?.invoke() ?: false
                                    }
                                    Key.DirectionUp -> {
                                        onMoveUp?.invoke() ?: false
                                    }
                                    Key.DirectionLeft -> {
                                        if (isPlayFocused) {
                                            if (pagerState.currentPage > 0) {
                                                scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) }
                                                true
                                            } else {
                                                onMoveLeft?.invoke() ?: false
                                            }
                                        } else false
                                    }
                                    Key.DirectionRight -> {
                                        if (isDetailsFocused) {
                                            if (pagerState.currentPage < heroItems.size - 1) {
                                                scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                                                true
                                            } else false
                                        } else false
                                    }
                                    else -> false
                                }
                            } else false
                        }
                    ) {
                        Button(
                            onClick = { onPlayHeroNow(currentHero) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isPlayFocused) Color.White else Color(0x33FFFFFF),
                                contentColor = if (isPlayFocused) Color.Black else Color.White
                            ),
                            modifier = Modifier
                                .focusRequester(heroPlayFocusRequester)
                                .onFocusChanged {
                                    isPlayFocused = it.isFocused
                                    if (it.isFocused) onFocusChange(true)
                                }
                        ) {
                            Text("Hemen İzle")
                        }

                        Spacer(modifier = Modifier.width(16.dp))

                        Button(
                            onClick = { onOpenHeroDetails(currentHero) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isDetailsFocused) Color.White else Color(0x33FFFFFF),
                                contentColor = if (isDetailsFocused) Color.Black else Color.White
                            ),
                            modifier = Modifier
                                .focusRequester(detailsFocusRequester)
                                .onFocusChanged {
                                    isDetailsFocused = it.isFocused
                                    if (it.isFocused) onFocusChange(true)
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
                                .size(if (index == pagerState.currentPage) 8.dp else 6.dp)
                                .background(
                                    color = if (index == pagerState.currentPage) Color.White else Color.Gray,
                                    shape = CircleShape
                                )
                        )
                    }
                }
            }
        } else {
            // Live Preview Mode
            Crossfade(targetState = focusedPreviewItem, animationSpec = tween(400)) { item ->
                if (item != null) {
                    val bgUrl = item.backdropUrl?.takeIf { it.isNotBlank() } ?: item.posterUrl

                    AsyncImage(
                        model = bgUrl,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )

                    Box(modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(Color(0xFF0B0B0F), Color(0xAA0B0B0F), Color.Transparent),
                                startX = 0f,
                                endX = 1000f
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

                    Column(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(0.55f)
                            .padding(start = 56.dp, bottom = 24.dp),
                        verticalArrangement = Arrangement.Bottom
                    ) {
                        val platformLogoRes = resolvePlatformLogo(item.detailUrl)
                        if (platformLogoRes != null) {
                            AsyncImage(
                                model = platformLogoRes,
                                contentDescription = null,
                                modifier = Modifier.height(24.dp).padding(bottom = 8.dp)
                            )
                        } else if (!item.logoUrl.isNullOrBlank()) {
                            AsyncImage(
                                model = item.logoUrl,
                                contentDescription = null,
                                modifier = Modifier.height(40.dp).padding(bottom = 8.dp)
                            )
                        }

                        Text(
                            text = item.title,
                            color = Color.White,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(bottom = 4.dp)
                        )

                        val metaInfo = listOfNotNull(
                            item.category.takeIf { it.isNotBlank() },
                            item.year.takeIf { it.isNotBlank() },
                            if (item.rating.isNotBlank() && item.rating != "0.0") "★ ${item.rating}" else null
                        ).joinToString(" • ")

                        Text(
                            text = metaInfo,
                            color = Color.LightGray,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )

                    }
                }
            }
        }
    }
}
