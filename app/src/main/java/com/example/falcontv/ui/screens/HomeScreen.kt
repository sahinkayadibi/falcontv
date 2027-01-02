package com.example.falcontv.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Tv
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.falcontv.data.model.AppThemeMode
import com.example.falcontv.data.model.BottomNavTab
import com.example.falcontv.data.model.ContentItem
import com.example.falcontv.data.model.DiscoveryCatalogs
import com.example.falcontv.data.model.DownloadedItem
import com.example.falcontv.data.model.EpisodeTrackingHelper
import com.example.falcontv.data.model.HeroBannerItem
import com.example.falcontv.data.model.HiddenContentHelper
import com.example.falcontv.data.model.HomeCategoryRowState
import com.example.falcontv.data.model.HomeCategoryType
import com.example.falcontv.data.model.KidsContentFilter
import com.example.falcontv.data.model.MyListSection
import com.example.falcontv.data.model.SiteProvider
import com.example.falcontv.data.model.UnseenNewEpisode
import com.example.falcontv.data.model.UserProfile
import com.example.falcontv.data.model.WatchProgress
import com.example.falcontv.data.model.WatchProgressHelper
import com.example.falcontv.data.model.getPlatformLogoRes
import com.example.falcontv.data.scraper.ProviderContentMatcher
import com.example.falcontv.data.voice.isSpeechRecognizerAvailable
import com.example.falcontv.ui.theme.GlassCard
import com.example.falcontv.ui.theme.GlassTheme
import com.example.falcontv.ui.theme.LocalFalconStrings
import com.example.falcontv.ui.viewmodel.CatalogUiState
import com.example.falcontv.ui.viewmodel.MainViewModel
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: MainViewModel,
    catalogState: CatalogUiState,
    activeProvider: SiteProvider?,
    searchQuery: String,
    favoriteItems: List<ContentItem>,
    continueWatchingItems: List<WatchProgress> = emptyList(),
    isLoadingDetail: Boolean,
    isExtractingStream: Boolean,
    streamExtractError: String?,
    onOpenProviderManager: () -> Unit,
    onOpenSourceDialog: () -> Unit,
    onRefresh: () -> Unit,
    onSearchQueryChanged: (String) -> Unit,
    onContentItemSelected: (ContentItem) -> Unit,
    onToggleFavorite: (ContentItem) -> Unit,
    onResumeWatchProgress: (WatchProgress) -> Unit = {},
    onRemoveContinueWatching: (WatchProgress) -> Unit = {},
    onClearError: () -> Unit,
    isSplashVisible: Boolean = false
) {
    val strings = LocalFalconStrings.current
    val selectedCategory by viewModel.selectedCategory.collectAsState()
    val activeMainTab by viewModel.activeMainTab.collectAsState()
    val isFolderViewMode by viewModel.isFolderViewMode.collectAsState()
    val activeFolder by viewModel.activeFolder.collectAsState()
    val isRemoteSearchResult by viewModel.isRemoteSearchResult.collectAsState()
    val savedItems by viewModel.savedItems.collectAsState()
    val downloadedItems by viewModel.downloadedItems.collectAsState()
    val hiddenItems by viewModel.hiddenItems.collectAsState()
    val activeMyListSection by viewModel.activeMyListSection.collectAsState()
    val forYouState by viewModel.forYouState.collectAsState()
    val userAccount by viewModel.userAccount.collectAsState()
    val lastConfigUpdateMillis by viewModel.lastConfigUpdateMillis.collectAsState()
    val pairedDevices by viewModel.pairedDevices.collectAsState()
    val playbackSettings by viewModel.playbackSettings.collectAsState()
    val appSettings by viewModel.appSettings.collectAsState()
    val omdbApiKey by viewModel.omdbApiKey.collectAsState()
    val activeBottomTab by viewModel.activeBottomTab.collectAsState()
    val discoverFilterTab by viewModel.discoverFilterTab.collectAsState()
    val selectedMovieGenreId by viewModel.selectedMovieGenreId.collectAsState()
    val movieFilterState by viewModel.movieFilterState.collectAsState()
    val movieGenreState by viewModel.movieGenreState.collectAsState()
    val moviePaginationState by viewModel.moviePaginationState.collectAsState()
    val selectedSeriesGenreId by viewModel.selectedSeriesGenreId.collectAsState()
    val seriesFilterState by viewModel.seriesFilterState.collectAsState()
    val seriesGenreState by viewModel.seriesGenreState.collectAsState()
    val seriesPaginationState by viewModel.seriesPaginationState.collectAsState()
    val liveTvCategories by viewModel.liveTvCategories.collectAsState()
    val liveTvFolderRenameMap by viewModel.liveTvFolderRenameMap.collectAsState()
    val selectedLiveTvCategory by viewModel.selectedLiveTvCategory.collectAsState()
    val liveTvChannels by viewModel.liveTvChannels.collectAsState()
    val userM3uPlaylists by viewModel.userM3uPlaylists.collectAsState()
    val isLoadingM3uPlaylist by viewModel.isLoadingM3uPlaylist.collectAsState()
    val epgSources by viewModel.epgSources.collectAsState()
    val liveTvEpgMap by viewModel.liveTvEpgMap.collectAsState()
    val isLoadingEpg by viewModel.isLoadingEpg.collectAsState()
    val excludedM3uCount by viewModel.excludedM3uCount.collectAsState()
    val hiddenDefaultLiveChannelsCount by viewModel.hiddenDefaultLiveChannelsCount.collectAsState()
    val lastLiveTvChannelKey by viewModel.lastLiveTvChannelKey.collectAsState()
    val pendingLiveTvReturnScrollNonce by viewModel.pendingLiveTvReturnScrollNonce.collectAsState()
    val selectedContentDetail by viewModel.selectedContentDetail.collectAsState()
    val selectedPlatformCategory by viewModel.selectedPlatformCategory.collectAsState()
    val orderedPlatforms by viewModel.orderedPlatforms.collectAsState()
    val selectedPlatform by viewModel.selectedPlatform.collectAsState()
    val platformContentState by viewModel.platformContentState.collectAsState()
    val platformPaginationState by viewModel.platformPaginationState.collectAsState()
    val heroBannerItems by viewModel.heroBannerItems.collectAsState()
    val homeCategoryRows by viewModel.homeCategoryRows.collectAsState()
    val activeSeeAllCategory by viewModel.activeSeeAllCategory.collectAsState()
    val homeSelectedPlatform by viewModel.homeSelectedPlatform.collectAsState()
    val homePlatformItems by viewModel.homePlatformItems.collectAsState()
    val isHomePlatformLoading by viewModel.isHomePlatformLoading.collectAsState()
    val appUpdateState by viewModel.appUpdateState.collectAsState()
    val accountDialogMode by viewModel.accountDialogMode.collectAsState()
    val playbackSettingsSection by viewModel.playbackSettingsSection.collectAsState()
    val appSettingsSection by viewModel.appSettingsSection.collectAsState()
    val isProviderManagerVisible by viewModel.isProviderManagerVisible.collectAsState()
    val isSourceDialogVisible by viewModel.isSourceDialogVisible.collectAsState()
    val showM3uManagerSheet by viewModel.showM3uManagerSheet.collectAsState()
    val showEpgManagerSheet by viewModel.showEpgManagerSheet.collectAsState()
    val showSelectiveRestoreLiveTvSheet by viewModel.showSelectiveRestoreLiveTvSheet.collectAsState()
    val isUpdateDialogVisible by viewModel.isUpdateDialogVisible.collectAsState()
    val searchHistory by viewModel.searchHistory.collectAsState()
    val searchSimilarItems by viewModel.searchSimilarItems.collectAsState()
    val isLoadingSearchSimilar by viewModel.isLoadingSearchSimilar.collectAsState()
    val unseenNewEpisodes by viewModel.unseenNewEpisodes.collectAsState()
    val profilesState by viewModel.profilesState.collectAsState()
    val activeProfile = profilesState.activeProfile
    val isKidsMode = profilesState.isKidsMode

    val visibleSavedItems = remember(savedItems, hiddenItems, isKidsMode) {
        KidsContentFilter.filterItems(
            HiddenContentHelper.filterVisibleItems(savedItems, hiddenItems),
            isKidsMode = isKidsMode,
            prioritizeKids = false
        )
    }
    val visibleFavoriteItems = remember(favoriteItems, hiddenItems, isKidsMode) {
        KidsContentFilter.filterItems(
            HiddenContentHelper.filterVisibleItems(favoriteItems, hiddenItems),
            isKidsMode = isKidsMode,
            prioritizeKids = false
        )
    }
    val visibleContinueWatchingItems = remember(continueWatchingItems, hiddenItems, isKidsMode) {
        val base = HiddenContentHelper.filterVisibleContinueWatching(continueWatchingItems, hiddenItems)
        if (!isKidsMode) base
        else base.filter { cw ->
            !KidsContentFilter.isBlockedGenreName(cw.category)
        }
    }
    val visibleHeroBannerItems = remember(heroBannerItems, hiddenItems, isKidsMode) {
        HiddenContentHelper.filterVisibleHeroes(heroBannerItems, hiddenItems)
            .filter { KidsContentFilter.isAllowedHeroBanner(it, isKidsMode) }
    }
    val hiddenHomeCategoryIds = appSettings.safeHiddenHomeCategoryIds
    val visibleHomeCategoryRows = remember(homeCategoryRows, hiddenItems, hiddenHomeCategoryIds, isKidsMode) {
        val baseRows = homeCategoryRows.filterKeys { it.id !in hiddenHomeCategoryIds }
        baseRows.mapValues { (_, row) ->
            val unhidden = if (hiddenItems.isEmpty()) row.items else HiddenContentHelper.filterVisibleItems(row.items, hiddenItems)
            row.copy(items = KidsContentFilter.filterItems(unhidden, isKidsMode = isKidsMode))
        }
    }
    val top10CategoryItems = visibleHomeCategoryRows[HomeCategoryType.TOP_10_TR]?.items.orEmpty()
    val top10HeroItems = remember(top10CategoryItems, visibleHeroBannerItems) {
        val heroMapByDetail = visibleHeroBannerItems.associateBy { it.detailUrl }
        val heroMapByTitle = visibleHeroBannerItems.associateBy { it.title.lowercase(java.util.Locale.ROOT) }
        fun sanitizeHeroOverview(text: String): String =
            text.trim().takeUnless {
                it.contains("yüksek kalitede izlemeye hazır", ignoreCase = true)
            }.orEmpty()

        if (top10CategoryItems.isNotEmpty()) {
            top10CategoryItems.take(10).mapIndexed { idx, item ->
                val rank = idx + 1
                val isMovie = !item.category.contains("Dizi", ignoreCase = true) &&
                        !item.detailUrl.contains("tv") &&
                        !item.detailUrl.contains("series")
                val typeLabel = if (isMovie) "FİLM" else "DİZİ"
                val badge = "TÜRKİYE'DE #$rank • $typeLabel"
                val resolvedGenre = item.genreIds
                    ?.takeIf { it.isNotEmpty() }
                    ?.let { DiscoveryCatalogs.resolveGenreName(it, isMovie = isMovie) }
                    ?.takeIf { it.isNotBlank() }
                    ?: item.category

                val existingHero = heroMapByDetail[item.detailUrl] ?: heroMapByTitle[item.title.lowercase(java.util.Locale.ROOT)]
                if (existingHero != null) {
                    existingHero.copy(
                        badgeLabel = badge,
                        overview = sanitizeHeroOverview(existingHero.overview),
                        primaryGenre = existingHero.primaryGenre.ifBlank { resolvedGenre },
                        backdropUrl = existingHero.backdropUrl.ifBlank { item.backdropUrl.orEmpty().ifBlank { item.posterUrl } },
                        logoUrl = existingHero.logoUrl.ifBlank { item.logoUrl.orEmpty() }
                    )
                } else {
                    val tmdbId = item.detailUrl.substringAfter("movie/").substringAfter("tv/").substringBefore("?").toIntOrNull() ?: 0
                    val ratingVal = item.rating.toDoubleOrNull() ?: 0.0
                    HeroBannerItem(
                        id = item.id,
                        tmdbId = tmdbId,
                        title = item.title,
                        originalTitle = "",
                        overview = "",
                        backdropUrl = item.backdropUrl.orEmpty().ifBlank { item.posterUrl },
                        posterUrl = item.posterUrl,
                        rating = ratingVal,
                        year = item.year,
                        durationLabel = "",
                        primaryGenre = resolvedGenre,
                        badgeLabel = badge,
                        detailUrl = item.detailUrl,
                        isMovie = isMovie,
                        logoUrl = item.logoUrl.orEmpty()
                    )
                }
            }
        } else {
            visibleHeroBannerItems.take(10).mapIndexed { idx, hero ->
                val rank = idx + 1
                val typeLabel = if (hero.isMovie) "FİLM" else "DİZİ"
                hero.copy(
                    badgeLabel = "TÜRKİYE'DE #$rank • $typeLabel",
                    overview = sanitizeHeroOverview(hero.overview)
                )
            }
        }
    }
    var enrichedTop10Heroes by remember { mutableStateOf<List<HeroBannerItem>>(emptyList()) }
    LaunchedEffect(top10HeroItems) {
        if (top10HeroItems.isEmpty()) {
            enrichedTop10Heroes = emptyList()
            return@LaunchedEffect
        }
        val tmdbClient = com.example.falcontv.data.tmdb.TmdbClient("b449f32abc0c4d9b7178470eb59fd20e")
        val enriched = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            coroutineScope {
                top10HeroItems.map { hero ->
                    async {
                        var bUrl = hero.backdropUrl
                        var lUrl = hero.logoUrl
                        var ov = hero.overview.trim().takeUnless {
                            it.contains("yüksek kalitede izlemeye hazır", ignoreCase = true)
                        }.orEmpty()
                        var genre = hero.primaryGenre
                        var year = hero.year
                        var rating = hero.rating

                        fun isGenericGenre(value: String): Boolean =
                            value.isBlank() ||
                                value.equals("Film", ignoreCase = true) ||
                                value.equals("Dizi", ignoreCase = true) ||
                                value.equals("Genel", ignoreCase = true)

                        fun applyTvDetail(tv: com.example.falcontv.data.tmdb.TmdbTvDetail) {
                            if (bUrl.isBlank() || bUrl == hero.posterUrl) {
                                bUrl = tv.fullBackdropUrl.ifBlank { hero.posterUrl }
                            }
                            if (lUrl.isBlank()) {
                                lUrl = tv.bestLogoUrl.orEmpty()
                            }
                            if (ov.isBlank()) {
                                ov = tv.overview?.trim().orEmpty()
                            }
                            tv.genres?.firstOrNull()?.name?.trim()?.takeIf { it.isNotBlank() }?.let { g ->
                                if (isGenericGenre(genre)) genre = g
                            }
                            if (year.isBlank() && tv.releaseYear.isNotBlank()) {
                                year = tv.releaseYear
                            }
                            if (rating <= 0.0 && tv.voteAverage > 0.0) {
                                rating = tv.voteAverage
                            }
                        }

                        fun applyMovieDetail(m: com.example.falcontv.data.tmdb.TmdbMovieDetail) {
                            if (bUrl.isBlank() || bUrl == hero.posterUrl) {
                                bUrl = m.fullBackdropUrl.ifBlank { hero.posterUrl }
                            }
                            if (lUrl.isBlank()) {
                                lUrl = m.bestLogoUrl.orEmpty()
                            }
                            if (ov.isBlank()) {
                                ov = m.overview?.trim().orEmpty()
                            }
                            m.genres?.firstOrNull()?.name?.trim()?.takeIf { it.isNotBlank() }?.let { g ->
                                if (isGenericGenre(genre)) genre = g
                            }
                            if (year.isBlank() && m.releaseYear.isNotBlank()) {
                                year = m.releaseYear
                            }
                            if (rating <= 0.0 && m.voteAverage > 0.0) {
                                rating = m.voteAverage
                            }
                        }

                        if (lUrl.isBlank() || bUrl.isBlank() || bUrl == hero.posterUrl || ov.isBlank() || isGenericGenre(genre)) {
                            val isTvShow = !hero.isMovie || hero.detailUrl.contains("tv")
                            if (hero.tmdbId > 0) {
                                if (isTvShow) {
                                    tmdbClient.getTvDetails(hero.tmdbId).getOrNull()?.let(::applyTvDetail)
                                } else {
                                    tmdbClient.getMovieDetails(hero.tmdbId).getOrNull()?.let(::applyMovieDetail)
                                }
                            } else if (hero.title.isNotBlank()) {
                                tmdbClient.searchMulti(hero.title).getOrNull()?.firstOrNull()?.let { top ->
                                    if (top.mediaType == "tv") {
                                        tmdbClient.getTvDetails(top.id).getOrNull()?.let(::applyTvDetail)
                                    } else {
                                        tmdbClient.getMovieDetails(top.id).getOrNull()?.let(::applyMovieDetail)
                                    }
                                }
                            }
                        }
                        hero.copy(
                            backdropUrl = bUrl.ifBlank { hero.posterUrl },
                            logoUrl = lUrl,
                            overview = ov,
                            primaryGenre = genre,
                            year = year,
                            rating = rating
                        )
                    }
                }.awaitAll()
            }
        }
        enrichedTop10Heroes = enriched
    }
    val finalTop10HeroItems = remember(top10HeroItems, enrichedTop10Heroes) {
        if (enrichedTop10Heroes.size == top10HeroItems.size && enrichedTop10Heroes.isNotEmpty()) {
            enrichedTop10Heroes
        } else {
            top10HeroItems
        }
    }
    val visibleHomePlatformItems = remember(homePlatformItems, hiddenItems, isKidsMode) {
        KidsContentFilter.filterItems(
            HiddenContentHelper.filterVisibleItems(homePlatformItems, hiddenItems),
            isKidsMode = isKidsMode
        )
    }
    val visibleMovieGenreState = remember(movieGenreState, hiddenItems, isKidsMode) {
        when (val st = movieGenreState) {
            is CatalogUiState.Success -> CatalogUiState.Success(
                KidsContentFilter.filterItems(
                    HiddenContentHelper.filterVisibleItems(st.items, hiddenItems),
                    isKidsMode = isKidsMode
                )
            )
            else -> st
        }
    }
    val visibleSeriesGenreState = remember(seriesGenreState, hiddenItems, isKidsMode) {
        when (val st = seriesGenreState) {
            is CatalogUiState.Success -> CatalogUiState.Success(
                KidsContentFilter.filterItems(
                    HiddenContentHelper.filterVisibleItems(st.items, hiddenItems),
                    isKidsMode = isKidsMode
                )
            )
            else -> st
        }
    }
    val visiblePlatformContentState = remember(platformContentState, hiddenItems, isKidsMode) {
        when (val st = platformContentState) {
            is CatalogUiState.Success -> CatalogUiState.Success(
                KidsContentFilter.filterItems(
                    HiddenContentHelper.filterVisibleItems(st.items, hiddenItems),
                    isKidsMode = isKidsMode
                )
            )
            else -> st
        }
    }
    val visibleCatalogState = remember(catalogState, hiddenItems, isKidsMode) {
        when (val st = catalogState) {
            is CatalogUiState.Success -> CatalogUiState.Success(
                KidsContentFilter.filterItems(
                    HiddenContentHelper.filterVisibleItems(st.items, hiddenItems),
                    isKidsMode = isKidsMode
                )
            )
            else -> st
        }
    }
    
    val visibleForYouState = remember(forYouState, hiddenItems, isKidsMode) {
        when (val st = forYouState) {
            is CatalogUiState.Success -> CatalogUiState.Success(
                KidsContentFilter.filterItems(
                    HiddenContentHelper.filterVisibleItems(st.items, hiddenItems),
                    isKidsMode = isKidsMode
                )
            )
            else -> st
        }
    }

    val isMyListView = activeBottomTab == BottomNavTab.MY_LIST ||
        activeMainTab == "Listem" ||
        selectedCategory == "❤️ Listem"
    val favoriteKeySet = remember(favoriteItems) {
        buildSet(favoriteItems.size * 2) {
            for (fav in favoriteItems) {
                add(WatchProgressHelper.extractContentKey(fav.detailUrl))
                add(DiscoveryCatalogs.liveTvFavoriteKey(fav.detailUrl))
            }
        }
    }
    val savedKeySet = remember(savedItems) {
        savedItems.map { WatchProgressHelper.extractContentKey(it.detailUrl) }.toSet()
    }

    val context = LocalContext.current
    val isTv = remember(context) { isTelevisionDevice(context) }
    val voiceAssistantSettings by viewModel.voiceAssistantSettings.collectAsState()
    val voicePlayerControlEvent by viewModel.voicePlayerControlEvent.collectAsState()
    val isSpeechAvailable = remember(context) { isSpeechRecognizerAvailable(context) }
    val showVoiceMic = voiceAssistantSettings.voiceAssistantEnabled && isSpeechAvailable
    val configuration = androidx.compose.ui.platform.LocalConfiguration.current
    var isLiveTvFullscreen by rememberSaveable { mutableStateOf(false) }
    var showLiveTvFolderManagerFromSettings by remember { mutableStateOf(false) }
    val useWideLiveTvLayout = isTv || (
        configuration.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE &&
            configuration.screenWidthDp >= 600
    )
    val isWideLiveTvFullscreen = useWideLiveTvLayout &&
        activeBottomTab == BottomNavTab.LIVE_TV &&
        !isMyListView &&
        isLiveTvFullscreen
    val useSideRail = (isTv || configuration.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE) && !isWideLiveTvFullscreen
    LaunchedEffect(activeBottomTab, isMyListView) {
        if (activeBottomTab != BottomNavTab.LIVE_TV || isMyListView) {
            isLiveTvFullscreen = false
        }
    }
    val focusManager = LocalFocusManager.current
    val topBarFocusRequester = remember { FocusRequester() }
    val newEpisodeBannerFocusRequester = remember { FocusRequester() }
    val sideRailActiveFocusRequester = remember { FocusRequester() }
    val activeContentFocusRequester = remember { FocusRequester() }
    val myListCategoryFocusRequester = remember { FocusRequester() }
    val myListPosterFocusRequester = remember { FocusRequester() }
    val bottomNavFocusRequester = remember { FocusRequester() }
    val searchHistoryFirstFocusRequester = remember { FocusRequester() }
    var isSearchBarFocused by remember { mutableStateOf(false) }
    var isHistoryBarFocused by remember { mutableStateOf(false) }
    var searchHistoryPinnedOnTouch by remember { mutableStateOf(false) }
    var lastFocusedContentRequester by remember { mutableStateOf<FocusRequester?>(null) }
    var displayedNewEpisodeBannerItems by remember { mutableStateOf<List<UnseenNewEpisode>>(emptyList()) }
    var isNewEpisodeBannerVisible by remember { mutableStateOf(false) }
    var isNewEpisodeBannerFocused by remember { mutableStateOf(false) }
    var isSearchOverlayVisible by remember { mutableStateOf(false) }

    val unseenNewEpisodeBatchKey = remember(unseenNewEpisodes) {
        unseenNewEpisodes.joinToString("|") { "${it.seriesId}:${it.episodeKey}" }
    }

    LaunchedEffect(unseenNewEpisodeBatchKey, isSplashVisible) {
        if (!isSplashVisible && unseenNewEpisodes.isNotEmpty()) {
            val snapshot = unseenNewEpisodes
            displayedNewEpisodeBannerItems = snapshot
            isNewEpisodeBannerVisible = true
            delay(6_000L)
            val wasFocused = isNewEpisodeBannerFocused
            isNewEpisodeBannerVisible = false
            if (wasFocused) {
                topBarFocusRequester.safeRequestFocus()
            }
            viewModel.markUnseenNewEpisodesSeen(snapshot.map { it.seriesId })
        }
    }
    val homeCoroutineScope = rememberCoroutineScope()
    var restoreTabContentFocusTop by remember { mutableStateOf<(() -> Boolean)?>(null) }
    var restoreTabContentFocus by remember { mutableStateOf<(() -> Boolean)?>(null) }
    var tabSelectFocusRequestId by remember { mutableIntStateOf(0) }
    val homeFeedListState = viewModel.homeFeedListState
    var returnToHomeCategory by remember { mutableStateOf<HomeCategoryType?>(null) }

    val isLiveTvTabActive = !isMyListView && activeBottomTab == BottomNavTab.LIVE_TV
    val hideTopSearchForLiveTv = isLiveTvFullscreen || (useWideLiveTvLayout && isLiveTvTabActive)
    val isSearchHistoryAllowedTab = !isMyListView &&
        !hideTopSearchForLiveTv &&
        (activeBottomTab == BottomNavTab.HOME || activeBottomTab == BottomNavTab.DISCOVER)

    val showSearchHistoryStrip = searchQuery.isBlank() &&
        searchHistory.isNotEmpty() &&
        isSearchHistoryAllowedTab &&
        (isSearchBarFocused || isHistoryBarFocused || (!isTv && searchHistoryPinnedOnTouch))

    LaunchedEffect(activeBottomTab, isMyListView, searchQuery, useWideLiveTvLayout, isLiveTvFullscreen) {
        if (searchQuery.isNotBlank() || !isSearchHistoryAllowedTab) {
            searchHistoryPinnedOnTouch = false
            isHistoryBarFocused = false
        }
        if (hideTopSearchForLiveTv) {
            val hadSearchFocus = isSearchBarFocused || isHistoryBarFocused
            isSearchBarFocused = false
            isHistoryBarFocused = false
            searchHistoryPinnedOnTouch = false
            isSearchOverlayVisible = false
            if (hadSearchFocus) {
                focusManager.clearFocus(force = false)
            }
        }
    }

    val isCurrentTabScrolledDown by remember(
        isMyListView,
        activeMyListSection,
        activeBottomTab,
        discoverFilterTab,
        activeSeeAllCategory,
        activeMainTab,
        activeFolder,
        selectedCategory,
        searchQuery
    ) {
        derivedStateOf {
            when {
                isMyListView -> {
                    if (activeMyListSection == MyListSection.DOWNLOADS) {
                        viewModel.myListDownloadsListState.firstVisibleItemIndex > 0 ||
                            viewModel.myListDownloadsListState.firstVisibleItemScrollOffset > 0
                    } else {
                        viewModel.myListGridState.firstVisibleItemIndex > 0 ||
                            viewModel.myListGridState.firstVisibleItemScrollOffset > 0
                    }
                }
                activeBottomTab == BottomNavTab.HOME -> {
                    if (activeSeeAllCategory != null) {
                        false
                    } else if (searchQuery.isBlank() && activeFolder == null && selectedCategory == "Tümü") {
                        homeFeedListState.firstVisibleItemIndex > 0 ||
                            homeFeedListState.firstVisibleItemScrollOffset > 0
                    } else if (activeMainTab == "Tümü" && searchQuery.isBlank() && selectedCategory == "Tümü") {
                        viewModel.catalogRowsListState.firstVisibleItemIndex > 0 ||
                            viewModel.catalogRowsListState.firstVisibleItemScrollOffset > 0
                    } else {
                        viewModel.catalogGridState.firstVisibleItemIndex > 0 ||
                            viewModel.catalogGridState.firstVisibleItemScrollOffset > 0
                    }
                }
                activeBottomTab == BottomNavTab.DISCOVER -> {
                    when {
                        searchQuery.isNotBlank() ->
                            viewModel.catalogGridState.firstVisibleItemIndex > 0 ||
                                viewModel.catalogGridState.firstVisibleItemScrollOffset > 0
                        discoverFilterTab == "Filmler" ->
                            viewModel.discoverMoviesGridState.firstVisibleItemIndex > 0 ||
                                viewModel.discoverMoviesGridState.firstVisibleItemScrollOffset > 0
                        discoverFilterTab == "Diziler" ->
                            viewModel.discoverSeriesGridState.firstVisibleItemIndex > 0 ||
                                viewModel.discoverSeriesGridState.firstVisibleItemScrollOffset > 0
                        else ->
                            viewModel.discoverAllListState.firstVisibleItemIndex > 0 ||
                                viewModel.discoverAllListState.firstVisibleItemScrollOffset > 0
                    }
                }
                activeBottomTab == BottomNavTab.MOVIES -> {
                    val gs = if (searchQuery.isBlank()) viewModel.discoverMoviesGridState else viewModel.catalogGridState
                    gs.firstVisibleItemIndex > 0 || gs.firstVisibleItemScrollOffset > 0
                }
                activeBottomTab == BottomNavTab.SERIES -> {
                    val gs = if (searchQuery.isBlank()) viewModel.discoverSeriesGridState else viewModel.catalogGridState
                    gs.firstVisibleItemIndex > 0 || gs.firstVisibleItemScrollOffset > 0
                }
                activeBottomTab == BottomNavTab.LIVE_TV -> {
                    viewModel.liveTvChannelListState.firstVisibleItemIndex > 0 ||
                        viewModel.liveTvChannelListState.firstVisibleItemScrollOffset > 0
                }
                activeBottomTab == BottomNavTab.PLATFORMS -> {
                    viewModel.platformsListState.firstVisibleItemIndex > 0 ||
                        viewModel.platformsListState.firstVisibleItemScrollOffset > 0
                }
                else -> false
            }
        }
    }

    val isAnySubSheetOpen = accountDialogMode != null ||
        playbackSettingsSection != null ||
        appSettingsSection != null ||
        isProviderManagerVisible ||
        isSourceDialogVisible ||
        showM3uManagerSheet ||
        showEpgManagerSheet ||
        showSelectiveRestoreLiveTvSheet ||
        showLiveTvFolderManagerFromSettings ||
        isUpdateDialogVisible
    val isAnyOverlayOrDetailOpen = isAnySubSheetOpen || selectedContentDetail != null
    var wasOverlayOrDetailOpen by remember { mutableStateOf(false) }

    fun focusTopContent(): Boolean {
        if (isMyListView) {
            if (activeContentFocusRequester.safeRequestFocus()) return true
            if (myListCategoryFocusRequester.safeRequestFocus()) return true
            if (myListPosterFocusRequester.safeRequestFocus()) return true
        }
        if (restoreTabContentFocusTop?.invoke() == true) return true
        if (activeContentFocusRequester.safeRequestFocus()) return true
        if (restoreTabContentFocus?.invoke() == true) return true
        return false
    }

    // 1. Önce alt katman (Tümünü Gör) açıksa Geri yalnızca onu kapatır ve alttaki liste satırını/odağını korur
    BackHandler(enabled = !isMyListView && activeBottomTab == BottomNavTab.HOME && activeSeeAllCategory != null) {
        returnToHomeCategory = activeSeeAllCategory
        viewModel.closeHomeCategorySeeAll()
    }

    // 2. Kaydırılabilir sekmede liste aşağıdaysa ilk Geri basışında en başa döner + TV'de en üst öğeye odak verir;
    //    liste zaten en baştayken (0, 0) devre dışı kalır ve normal geri davranışı çalışır.
    BackHandler(
        enabled = !isAnyOverlayOrDetailOpen &&
            !isLoadingDetail &&
            !isExtractingStream &&
            !isSplashVisible &&
            !isSearchOverlayVisible &&
            activeSeeAllCategory == null &&
            isCurrentTabScrolledDown
    ) {
        homeCoroutineScope.launch {
            when {
                isMyListView -> {
                    if (activeMyListSection == MyListSection.DOWNLOADS) {
                        runCatching { viewModel.myListDownloadsListState.animateScrollToItem(0) }
                    } else {
                        runCatching { viewModel.myListGridState.animateScrollToItem(0) }
                    }
                }
                activeBottomTab == BottomNavTab.HOME -> {
                    if (searchQuery.isBlank() && activeFolder == null && selectedCategory == "Tümü") {
                        runCatching { homeFeedListState.animateScrollToItem(0) }
                    } else if (activeMainTab == "Tümü" && searchQuery.isBlank() && selectedCategory == "Tümü") {
                        runCatching { viewModel.catalogRowsListState.animateScrollToItem(0) }
                    } else {
                        runCatching { viewModel.catalogGridState.animateScrollToItem(0) }
                    }
                }
                activeBottomTab == BottomNavTab.DISCOVER -> {
                    when {
                        searchQuery.isNotBlank() -> runCatching { viewModel.catalogGridState.animateScrollToItem(0) }
                        discoverFilterTab == "Filmler" -> runCatching { viewModel.discoverMoviesGridState.animateScrollToItem(0) }
                        discoverFilterTab == "Diziler" -> runCatching { viewModel.discoverSeriesGridState.animateScrollToItem(0) }
                        else -> runCatching { viewModel.discoverAllListState.animateScrollToItem(0) }
                    }
                }
                activeBottomTab == BottomNavTab.MOVIES -> {
                    val gs = if (searchQuery.isBlank()) viewModel.discoverMoviesGridState else viewModel.catalogGridState
                    runCatching { gs.animateScrollToItem(0) }
                }
                activeBottomTab == BottomNavTab.SERIES -> {
                    val gs = if (searchQuery.isBlank()) viewModel.discoverSeriesGridState else viewModel.catalogGridState
                    runCatching { gs.animateScrollToItem(0) }
                }
                activeBottomTab == BottomNavTab.LIVE_TV -> {
                    runCatching { viewModel.liveTvChannelListState.animateScrollToItem(0) }
                }
                activeBottomTab == BottomNavTab.PLATFORMS -> {
                    runCatching { viewModel.platformsListState.animateScrollToItem(0) }
                }
            }
            if (isTv) {
                repeat(6) {
                    delay(40L)
                    if (focusTopContent()) return@launch
                }
            }
        }
    }

    fun focusActiveMiddleContent(): Boolean {
        if (lastFocusedContentRequester != null && lastFocusedContentRequester!!.safeRequestFocus()) return true
        if (isMyListView) {
            if (myListPosterFocusRequester.safeRequestFocus()) return true
            if (myListCategoryFocusRequester.safeRequestFocus()) return true
        }
        if (restoreTabContentFocus?.invoke() == true) return true
        if (restoreTabContentFocusTop?.invoke() == true) return true
        if (activeContentFocusRequester.safeRequestFocus()) return true
        return focusManager.moveFocus(FocusDirection.Up)
    }

    fun moveRightFromSideRailToContent(): Boolean {
        if (focusManager.moveFocus(FocusDirection.Right)) return true
        if (isMyListView) {
            if (activeContentFocusRequester.safeRequestFocus()) return true
            if (myListCategoryFocusRequester.safeRequestFocus()) return true
            if (myListPosterFocusRequester.safeRequestFocus()) return true
        }
        if (restoreTabContentFocusTop?.invoke() == true) return true
        if (activeContentFocusRequester.safeRequestFocus()) return true
        if (restoreTabContentFocus?.invoke() == true) return true
        return topBarFocusRequester.safeRequestFocus()
    }

    LaunchedEffect(activeBottomTab, isMyListView, searchQuery) {
        lastFocusedContentRequester = null
        if (isMyListView || searchQuery.isNotBlank()) {
            restoreTabContentFocusTop = null
        }
    }

    // TV'de ilk açılışta (intro bittikten sonra) veya sekme seçildiğinde odağı konumunu koruyarak geri ver
    LaunchedEffect(activeBottomTab, isMyListView, tabSelectFocusRequestId, isTv, isSplashVisible) {
        if (isTv && !isAnyOverlayOrDetailOpen && !isSplashVisible) {
            if (!isMyListView && activeBottomTab == BottomNavTab.LIVE_TV && pendingLiveTvReturnScrollNonce > 0) {
                return@LaunchedEffect
            }
            repeat(6) { attempt ->
                delay(if (attempt == 0) 90L else 60L)
                if (isCurrentTabScrolledDown) {
                    if (lastFocusedContentRequester?.safeRequestFocus() == true) return@LaunchedEffect
                    if (restoreTabContentFocus?.invoke() == true) return@LaunchedEffect
                }
                if (focusTopContent()) return@LaunchedEffect
            }
        }
    }

    // Detay diyaloğu veya alt diyalog/sheet BACK ile kapanınca odağı kaldığı satıra/karta güvenli şekilde geri döndür
    LaunchedEffect(isAnyOverlayOrDetailOpen) {
        if (isAnyOverlayOrDetailOpen) {
            wasOverlayOrDetailOpen = true
        } else if (wasOverlayOrDetailOpen) {
            wasOverlayOrDetailOpen = false
            if (isTv) {
                repeat(5) { attempt ->
                    delay(if (attempt == 0) 80L else 55L)
                    if (lastFocusedContentRequester?.safeRequestFocus() == true) return@LaunchedEffect
                    if (restoreTabContentFocus?.invoke() == true) return@LaunchedEffect
                    if (focusTopContent()) return@LaunchedEffect
                }
            }
        }
    }

    val useGlassBackdrop = appSettings.themeMode != AppThemeMode.LIGHT &&
        !(appSettings.themeMode == AppThemeMode.SYSTEM && !isSystemInDarkTheme())
    val scaffoldContainerColor = if (useGlassBackdrop) Color.Transparent else MaterialTheme.colorScheme.background

    // Main Content Area (single-layer lightweight Scaffold without ModalNavigationDrawer)
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            if (hideTopSearchForLiveTv) return@Scaffold
            val searchPlaceholder = when {
                isMyListView -> strings.searchInListPlaceholder
                activeBottomTab == BottomNavTab.DISCOVER -> when (discoverFilterTab) {
                    "Filmler", "Film" -> "Film ara..."
                    "Diziler", "Dizi" -> "Dizi ara..."
                    else -> strings.searchPlaceholder
                }
                activeBottomTab == BottomNavTab.MOVIES -> "Film ara..."
                activeBottomTab == BottomNavTab.SERIES -> "Dizi ara..."
                activeBottomTab == BottomNavTab.PLATFORMS -> {
                    selectedPlatform?.let { "${it.name} içinde ara..." } ?: "Platform ara..."
                }
                activeBottomTab == BottomNavTab.LIVE_TV -> "Canlı TV kanalı ara..."
                activeBottomTab == BottomNavTab.SETTINGS -> "Ayarlarda ara..."
                else -> strings.searchPlaceholder
            }
            Surface(
                color = scaffoldContainerColor,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                ) {
                    FalconNewEpisodeTopBanner(
                        visible = isNewEpisodeBannerVisible && displayedNewEpisodeBannerItems.isNotEmpty(),
                        episodes = displayedNewEpisodeBannerItems,
                        isTv = isTv,
                        bannerFocusRequester = newEpisodeBannerFocusRequester,
                        onFocusChanged = { focused -> isNewEpisodeBannerFocused = focused },
                        onBannerClick = { leadEpisode ->
                            isNewEpisodeBannerVisible = false
                            isNewEpisodeBannerFocused = false
                            viewModel.openUnseenNewEpisodeDetail(leadEpisode)
                        },
                        onMoveDownToSearchBar = { topBarFocusRequester.safeRequestFocus() },
                        onMoveLeftToSideRail = if (useSideRail) {
                            { sideRailActiveFocusRequester.safeRequestFocus() }
                        } else {
                            null
                        }
                    )
                    if (!isTv || isSearchOverlayVisible) {
                        FalconTopHeaderBar(
                            searchQuery = searchQuery,
                            searchPlaceholder = searchPlaceholder,
                            isMyListActive = isMyListView,
                            savedCount = savedItems.size,
                            activeProfile = activeProfile,
                            onOpenProfileDialog = { viewModel.openProfileDialog() },
                            onSearchQueryChanged = onSearchQueryChanged,
                            onToggleMyList = {
                                searchHistoryPinnedOnTouch = false
                                if (isMyListView) {
                                    viewModel.selectBottomTab(BottomNavTab.HOME)
                                    tabSelectFocusRequestId++
                                } else {
                                    viewModel.openMyListSection(MyListSection.SAVED)
                                    tabSelectFocusRequestId++
                                }
                            },
                            topBarFocusRequester = topBarFocusRequester,
                            onSearchBarFocusChanged = { focused ->
                                isSearchBarFocused = focused
                                if (!isTv && focused && isSearchHistoryAllowedTab) {
                                    searchHistoryPinnedOnTouch = true
                                }
                            },
                            onSearchSubmitted = { submitted ->
                                viewModel.commitSearchToHistory(submitted)
                                searchHistoryPinnedOnTouch = false
                                if (isTv) isSearchOverlayVisible = false
                            },
                            onMoveDownToContent = {
                                if (isTv) isSearchOverlayVisible = false
                                if (showSearchHistoryStrip && searchHistoryFirstFocusRequester.safeRequestFocus()) {
                                    true
                                } else {
                                    focusTopContent()
                                }
                            },
                            onMoveLeftToSideRail = if (useSideRail) {
                                { 
                                    if (isTv) isSearchOverlayVisible = false
                                    sideRailActiveFocusRequester.safeRequestFocus() 
                                }
                            } else {
                                null
                            },
                            onMoveUpToNotificationBanner = if (isNewEpisodeBannerVisible && displayedNewEpisodeBannerItems.isNotEmpty()) {
                                { newEpisodeBannerFocusRequester.safeRequestFocus() }
                            } else {
                                null
                            },
                            applyStatusBarPadding = false,
                            showVoiceButton = showVoiceMic && !isMyListView && (
                                activeBottomTab == BottomNavTab.HOME ||
                                    activeBottomTab == BottomNavTab.DISCOVER ||
                                    activeBottomTab == BottomNavTab.MOVIES ||
                                    activeBottomTab == BottomNavTab.SERIES ||
                                    activeBottomTab == BottomNavTab.PLATFORMS ||
                                    activeBottomTab == BottomNavTab.LIVE_TV
                                ),
                            onOpenVoiceAssistant = { viewModel.openVoiceAssistant(isTvDevice = isTv) }
                        )
                    }
                }
            }
        },
        bottomBar = {
            if (!useSideRail && !isWideLiveTvFullscreen) {
                FalconBottomBar(
                    activeBottomTab = activeBottomTab,
                    onTabSelected = { tab ->
                        searchHistoryPinnedOnTouch = false
                        viewModel.selectBottomTab(tab)
                        tabSelectFocusRequestId++
                    },
                    isMyListView = isMyListView,
                    isTv = isTv,
                    onFocusActiveMiddleContent = { focusActiveMiddleContent() }
                )
            }
        },
        containerColor = scaffoldContainerColor
    ) { innerPadding ->
        Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            if (useSideRail) {
                FalconSideRail(
                    activeBottomTab = activeBottomTab,
                    onTabSelected = { tab ->
                        searchHistoryPinnedOnTouch = false
                        viewModel.selectBottomTab(tab)
                        tabSelectFocusRequestId++
                    },
                    onSearchClicked = {
                        isSearchOverlayVisible = true
                        tabSelectFocusRequestId++
                        // Will request focus in LaunchedEffect or something, actually topBarFocusRequester will do it
                    },
                    activeProfile = activeProfile,
                    onOpenProfileDialog = { viewModel.openProfileDialog() },
                    isMyListView = isMyListView,
                    isTv = isTv,
                    activeTabFocusRequester = sideRailActiveFocusRequester,
                    onMoveRightToContent = { moveRightFromSideRailToContent() },
                    showVoiceButton = showVoiceMic,
                    onVoiceClicked = { viewModel.openVoiceAssistant(isTvDevice = isTv) }
                )
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    if (showSearchHistoryStrip) {
                        FalconSearchHistoryStrip(
                            history = searchHistory,
                            firstItemFocusRequester = searchHistoryFirstFocusRequester,
                            isTv = isTv,
                            onSelectQuery = { selectedTerm ->
                                searchHistoryPinnedOnTouch = false
                                isHistoryBarFocused = false
                                viewModel.commitSearchToHistory(selectedTerm)
                                onSearchQueryChanged(selectedTerm)
                            },
                            onRemoveQuery = { removedTerm ->
                                val willBeEmpty = searchHistory.size <= 1
                                viewModel.removeSearchHistoryItem(removedTerm)
                                if (willBeEmpty) {
                                    searchHistoryPinnedOnTouch = false
                                    isHistoryBarFocused = false
                                    topBarFocusRequester.safeRequestFocus()
                                }
                            },
                            onClearAll = {
                                viewModel.clearSearchHistory()
                                searchHistoryPinnedOnTouch = false
                                isHistoryBarFocused = false
                                topBarFocusRequester.safeRequestFocus()
                            },
                            onFocusStateChanged = { focused ->
                                isHistoryBarFocused = focused
                            },
                            onMoveUpToSearchBar = {
                                topBarFocusRequester.safeRequestFocus()
                            },
                            onMoveDownToContent = {
                                isHistoryBarFocused = false
                                searchHistoryPinnedOnTouch = false
                                focusTopContent()
                            },
                            onMoveLeftToSideRail = if (useSideRail) {
                                {
                                    isHistoryBarFocused = false
                                    sideRailActiveFocusRequester.safeRequestFocus()
                                }
                            } else {
                                null
                            }
                        )
                    }

                    // Active Provider / Folder Banner (always shown when a single site source is selected, searching, or browsing a folder)
                    val isGlobalSearchTab = activeBottomTab == BottomNavTab.HOME ||
                        activeBottomTab == BottomNavTab.DISCOVER ||
                        activeBottomTab == BottomNavTab.MOVIES ||
                        activeBottomTab == BottomNavTab.SERIES
                    if (!isMyListView && isGlobalSearchTab && (activeProvider != null || searchQuery.isNotBlank() || activeFolder != null)) {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 4.dp)
                                .tvFocusHighlight(shape = RoundedCornerShape(10.dp), scaleOnFocus = 1.01f)
                                .clickable { onOpenProviderManager() },
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    val activeProvLogoRes = remember(activeProvider) { getPlatformLogoRes(activeProvider?.name) }
                                    if (activeProvLogoRes != null) {
                                        Box(
                                            modifier = Modifier
                                                .size(20.dp)
                                                .clip(RoundedCornerShape(4.dp))
                                                .background(Color.White),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Image(
                                                painter = painterResource(id = activeProvLogoRes),
                                                contentDescription = activeProvider?.name,
                                                contentScale = ContentScale.Fit,
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .padding(2.dp)
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(8.dp))
                                    } else {
                                        Surface(
                                            shape = CircleShape,
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(8.dp)
                                        ) {}
                                        Spacer(modifier = Modifier.width(8.dp))
                                    }
                                    Text(
                                        text = when {
                                            activeFolder != null -> "Klasör: $activeFolder"
                                            activeProvider != null -> "Seçili Kaynak: ${activeProvider.name}"
                                            else -> "Arama Kaynağı: Tüm Kaynaklar"
                                        },
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onBackground,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                if (activeFolder != null) {
                                    TextButton(
                                        onClick = { viewModel.setActiveFolder(null) },
                                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                                        modifier = Modifier.tvFocusHighlight(shape = RoundedCornerShape(8.dp))
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                            contentDescription = "Klasörden Çık",
                                            modifier = Modifier.size(16.dp),
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Klasörden Çık", fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
                                    }
                                } else if (activeProvider != null) {
                                    TextButton(
                                        onClick = { viewModel.clearActiveProvider() },
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                        modifier = Modifier.tvFocusHighlight(shape = RoundedCornerShape(8.dp))
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = "Tüm Kaynaklara Dön",
                                            modifier = Modifier.size(15.dp),
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "Tüm Kaynaklar",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                } else {
                                    Text(
                                        text = "Kaynak Değiştir",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }

                    // My List 4-section switcher (Kaydettiklerim / Favorilerim / İndirdiklerim / Gizlenenler)
                    if (isMyListView) {
                        LazyRow(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                                .onPreviewKeyEvent { ev ->
                                    if (isTv && ev.type == KeyEventType.KeyDown) {
                                        when (ev.key) {
                                            Key.DirectionUp -> {
                                                topBarFocusRequester.safeRequestFocus()
                                            }
                                            Key.DirectionDown -> {
                                                if (activeMyListSection == MyListSection.DOWNLOADS) {
                                                    false
                                                } else {
                                                    if (myListCategoryFocusRequester.safeRequestFocus()) {
                                                        true
                                                    } else {
                                                        myListPosterFocusRequester.safeRequestFocus()
                                                    }
                                                }
                                            }
                                            else -> false
                                        }
                                    } else {
                                        false
                                    }
                                },
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            item(key = "mylist_saved") {
                                FilterChip(
                                    selected = activeMyListSection == MyListSection.SAVED,
                                    onClick = { viewModel.setActiveMyListSection(MyListSection.SAVED) },
                                    label = { Text("${strings.savedItems} (${visibleSavedItems.size})", fontSize = 11.sp, maxLines = 1) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                                        selectedLabelColor = Color.White
                                    ),
                                    modifier = Modifier
                                        .focusRequester(activeContentFocusRequester)
                                        .tvFocusHighlight(shape = RoundedCornerShape(10.dp))
                                )
                            }
                            item(key = "mylist_favorites") {
                                FilterChip(
                                    selected = activeMyListSection == MyListSection.FAVORITES,
                                    onClick = { viewModel.setActiveMyListSection(MyListSection.FAVORITES) },
                                    label = { Text("${strings.favorites} (${visibleFavoriteItems.size})", fontSize = 11.sp, maxLines = 1) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                                        selectedLabelColor = Color.White
                                    ),
                                    modifier = Modifier.tvFocusHighlight(shape = RoundedCornerShape(10.dp))
                                )
                            }
                            item(key = "mylist_downloads") {
                                FilterChip(
                                    selected = activeMyListSection == MyListSection.DOWNLOADS,
                                    onClick = { viewModel.setActiveMyListSection(MyListSection.DOWNLOADS) },
                                    label = { Text("${strings.downloads} (${downloadedItems.size})", fontSize = 11.sp, maxLines = 1) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                                        selectedLabelColor = Color.White
                                    ),
                                    modifier = Modifier.tvFocusHighlight(shape = RoundedCornerShape(10.dp))
                                )
                            }
                            item(key = "mylist_hidden") {
                                FilterChip(
                                    selected = activeMyListSection == MyListSection.HIDDEN,
                                    onClick = { viewModel.setActiveMyListSection(MyListSection.HIDDEN) },
                                    label = { Text("${strings.hiddenItems} (${hiddenItems.size})", fontSize = 11.sp, maxLines = 1) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                                        selectedLabelColor = Color.White
                                    ),
                                    modifier = Modifier.tvFocusHighlight(shape = RoundedCornerShape(10.dp))
                                )
                            }
                        }

                        if (activeMyListSection == MyListSection.HIDDEN && hiddenItems.isNotEmpty()) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.VisibilityOff,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Gizlenen içerikler listelerde görünmez. İçeriğe girip \"Gizlendi\" butonuna basarak tekrar görünür yapabilirsiniz.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    TextButton(
                                        onClick = { viewModel.clearAllHiddenItems() },
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                        modifier = Modifier.tvFocusHighlight(shape = RoundedCornerShape(10.dp), scaleFactor = 1.03f)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Visibility,
                                            contentDescription = null,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Tümünü Göster", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            }
                        }
                    }

                    // [Keşfet] sekmesi üst filtre çipleri (Tümü / Filmler / Diziler)
                    val discoverTopChipsFocusRequester = remember { FocusRequester() }
                    if (!isMyListView && activeBottomTab == BottomNavTab.DISCOVER) {
                        val discoverChips = remember(strings) {
                            listOf(
                                "Tümü" to strings.all,
                                "Filmler" to strings.filterMovies,
                                "Diziler" to strings.filterSeries
                            )
                        }
                        GlassTopFilterChipsRow(
                            chips = discoverChips,
                            selectedKey = if (discoverFilterTab == "Platformlar") "Tümü" else discoverFilterTab,
                            onSelect = { selectedChip ->
                                viewModel.setDiscoverFilterTab(selectedChip)
                            },
                            isTv = isTv,
                            firstChipFocusRequester = discoverTopChipsFocusRequester,
                            onMoveUp = { topBarFocusRequester.safeRequestFocus() },
                            onMoveDown = { activeContentFocusRequester.safeRequestFocus() },
                            onMoveLeftToSideRail = if (useSideRail) {
                                { sideRailActiveFocusRequester.safeRequestFocus() }
                            } else {
                                null
                            }
                        )
                    }

                    // Dedicated Downloads View (Listem -> İndirdiklerim)
                    if (isMyListView && activeMyListSection == MyListSection.DOWNLOADS) {
                        val normSearch = ProviderContentMatcher.normalizeForFilter(searchQuery)
                        val filteredDownloads = remember(downloadedItems, normSearch) {
                            if (normSearch.isBlank()) downloadedItems
                            else downloadedItems.filter {
                                ProviderContentMatcher.normalizeForFilter(it.title).contains(normSearch) ||
                                    ProviderContentMatcher.normalizeForFilter(it.episodeTitle).contains(normSearch)
                            }
                        }
                        if (filteredDownloads.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(32.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (searchQuery.isBlank()) {
                                        "Henüz indirilmiş içerik yok.\nHerhangi bir film veya dizi detay ekranındaki \"İndir\" butonuna dokunarak ekleyebilirsiniz."
                                    } else {
                                        "\"${searchQuery.trim()}\" için indirilenlerde sonuç bulunamadı."
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        } else {
                            LazyColumn(
                                state = viewModel.myListDownloadsListState,
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                itemsIndexed(
                                    filteredDownloads,
                                    key = { idx, dl -> "${idx}_${dl.id}" }
                                ) { _, dlItem ->
                                    DownloadedItemCard(
                                        item = dlItem,
                                        onClick = { viewModel.openDownloadedItem(dlItem) },
                                        onDelete = { viewModel.removeDownloadedItem(dlItem.id) }
                                    )
                                }
                            }
                        }
                    } else if (!isMyListView && activeBottomTab == BottomNavTab.DISCOVER && discoverFilterTab == "Filmler" && searchQuery.isBlank()) {
                        GenrePosterTabContent(
                            genres = viewModel.movieGenres,
                            selectedGenreId = selectedMovieGenreId,
                            catalogState = visibleMovieGenreState,
                            searchQuery = searchQuery,
                            favoriteKeySet = favoriteKeySet,
                            emptyLabel = "Bu türde film bulunamadı.",
                            filterState = movieFilterState,
                            onUpdateFilter = { viewModel.updateMovieFilter(it) },
                            onClearFilter = { viewModel.clearMovieFilter() },
                            onSelectGenre = { viewModel.selectMovieGenre(it) },
                            onRetry = { viewModel.loadMoviesCatalog(forceRefresh = true) },
                            onContentItemSelected = onContentItemSelected,
                            onToggleFavorite = onToggleFavorite,
                            isSeriesTab = false,
                            isLoadingMore = moviePaginationState.isLoadingMore,
                            hasMorePages = moviePaginationState.hasMore,
                            onLoadMore = { viewModel.loadNextMoviesPage() },
                            onApplyQuickFilter = { genreId, modifier ->
                                viewModel.applyMovieQuickFilter(genreId, modifier)
                            },
                            gridState = viewModel.discoverMoviesGridState,
                            contentEntryFocusRequester = activeContentFocusRequester,
                            onItemFocused = { lastFocusedContentRequester = it },
                            onRegisterRestoreFocus = { restoreTabContentFocus = it },
                            onRegisterRestoreFocusTop = { restoreTabContentFocusTop = it },
                            onMoveUpToTopBar = { discoverTopChipsFocusRequester.safeRequestFocus() || topBarFocusRequester.safeRequestFocus() },
                            onMoveDownToBottomBar = { bottomNavFocusRequester.safeRequestFocus() }
                        )
                    } else if (!isMyListView && activeBottomTab == BottomNavTab.DISCOVER && discoverFilterTab == "Diziler" && searchQuery.isBlank()) {
                        GenrePosterTabContent(
                            genres = viewModel.seriesGenres,
                            selectedGenreId = selectedSeriesGenreId,
                            catalogState = visibleSeriesGenreState,
                            searchQuery = searchQuery,
                            favoriteKeySet = favoriteKeySet,
                            emptyLabel = "Bu türde dizi bulunamadı.",
                            filterState = seriesFilterState,
                            onUpdateFilter = { viewModel.updateSeriesFilter(it) },
                            onClearFilter = { viewModel.clearSeriesFilter() },
                            onSelectGenre = { viewModel.selectSeriesGenre(it) },
                            onRetry = { viewModel.loadSeriesCatalog(forceRefresh = true) },
                            onContentItemSelected = onContentItemSelected,
                            onToggleFavorite = onToggleFavorite,
                            isSeriesTab = true,
                            isLoadingMore = seriesPaginationState.isLoadingMore,
                            hasMorePages = seriesPaginationState.hasMore,
                            onLoadMore = { viewModel.loadNextSeriesPage() },
                            onApplyQuickFilter = { genreId, modifier ->
                                viewModel.applySeriesQuickFilter(genreId, modifier)
                            },
                            gridState = viewModel.discoverSeriesGridState,
                            contentEntryFocusRequester = activeContentFocusRequester,
                            onItemFocused = { lastFocusedContentRequester = it },
                            onRegisterRestoreFocus = { restoreTabContentFocus = it },
                            onRegisterRestoreFocusTop = { restoreTabContentFocusTop = it },
                            onMoveUpToTopBar = { discoverTopChipsFocusRequester.safeRequestFocus() || topBarFocusRequester.safeRequestFocus() },
                            onMoveDownToBottomBar = { bottomNavFocusRequester.safeRequestFocus() }
                        )
                    } else if (!isMyListView && activeBottomTab == BottomNavTab.DISCOVER && searchQuery.isBlank()) {
                        DiscoverAllTabContent(
                            orderedPlatforms = orderedPlatforms,
                            movieGenres = viewModel.movieGenres,
                            movieCatalogState = visibleMovieGenreState,
                            seriesCatalogState = visibleSeriesGenreState,
                            favoriteKeySet = favoriteKeySet,
                            isTv = isTv,
                            onSelectPlatform = { platform -> viewModel.openDiscoverPlatform(platform) },
                            onMovePlatform = { fromId, toId ->
                                viewModel.movePlatformById(fromId, toId, persistImmediately = false)
                            },
                            onCommitPlatformOrder = { viewModel.commitPlatformOrder() },
                            onOpenGenreMovies = { genreId ->
                                viewModel.selectMovieGenre(genreId)
                                viewModel.setDiscoverFilterTab("Filmler")
                            },
                            onOpenMoviesTab = { viewModel.setDiscoverFilterTab("Filmler") },
                            onOpenSeriesTab = { viewModel.setDiscoverFilterTab("Diziler") },
                            onContentItemSelected = onContentItemSelected,
                            onToggleFavorite = onToggleFavorite,
                            listState = viewModel.discoverAllListState,
                            contentEntryFocusRequester = activeContentFocusRequester,
                            onRegisterRestoreFocus = { restoreTabContentFocus = it },
                            onRegisterRestoreFocusTop = { restoreTabContentFocusTop = it },
                            onMoveUpToTopChips = { discoverTopChipsFocusRequester.safeRequestFocus() || topBarFocusRequester.safeRequestFocus() },
                            onMoveLeftToSideRail = if (useSideRail) {
                                { sideRailActiveFocusRequester.safeRequestFocus() }
                            } else {
                                null
                            }
                        )
                    } else if (!isMyListView && activeBottomTab == BottomNavTab.MOVIES && searchQuery.isBlank()) {
                        GenrePosterTabContent(
                            genres = viewModel.movieGenres,
                            selectedGenreId = selectedMovieGenreId,
                            catalogState = visibleMovieGenreState,
                            searchQuery = searchQuery,
                            favoriteKeySet = favoriteKeySet,
                            emptyLabel = "Bu türde film bulunamadı.",
                            filterState = movieFilterState,
                            onUpdateFilter = { viewModel.updateMovieFilter(it) },
                            onClearFilter = { viewModel.clearMovieFilter() },
                            onSelectGenre = { viewModel.selectMovieGenre(it) },
                            onRetry = { viewModel.loadMoviesCatalog(forceRefresh = true) },
                            onContentItemSelected = onContentItemSelected,
                            onToggleFavorite = onToggleFavorite,
                            isSeriesTab = false,
                            isLoadingMore = moviePaginationState.isLoadingMore,
                            hasMorePages = moviePaginationState.hasMore,
                            onLoadMore = { viewModel.loadNextMoviesPage() },
                            onApplyQuickFilter = { genreId, modifier ->
                                viewModel.applyMovieQuickFilter(genreId, modifier)
                            },
                            gridState = viewModel.discoverMoviesGridState,
                            contentEntryFocusRequester = activeContentFocusRequester,
                            onItemFocused = { lastFocusedContentRequester = it },
                            onRegisterRestoreFocus = { restoreTabContentFocus = it },
                            onRegisterRestoreFocusTop = { restoreTabContentFocusTop = it },
                            onMoveUpToTopBar = { topBarFocusRequester.safeRequestFocus() },
                            onMoveDownToBottomBar = { bottomNavFocusRequester.safeRequestFocus() }
                        )
                    } else if (!isMyListView && activeBottomTab == BottomNavTab.SERIES && searchQuery.isBlank()) {
                        GenrePosterTabContent(
                            genres = viewModel.seriesGenres,
                            selectedGenreId = selectedSeriesGenreId,
                            catalogState = visibleSeriesGenreState,
                            searchQuery = searchQuery,
                            favoriteKeySet = favoriteKeySet,
                            emptyLabel = "Bu türde dizi bulunamadı.",
                            filterState = seriesFilterState,
                            onUpdateFilter = { viewModel.updateSeriesFilter(it) },
                            onClearFilter = { viewModel.clearSeriesFilter() },
                            onSelectGenre = { viewModel.selectSeriesGenre(it) },
                            onRetry = { viewModel.loadSeriesCatalog(forceRefresh = true) },
                            onContentItemSelected = onContentItemSelected,
                            onToggleFavorite = onToggleFavorite,
                            isSeriesTab = true,
                            isLoadingMore = seriesPaginationState.isLoadingMore,
                            hasMorePages = seriesPaginationState.hasMore,
                            onLoadMore = { viewModel.loadNextSeriesPage() },
                            onApplyQuickFilter = { genreId, modifier ->
                                viewModel.applySeriesQuickFilter(genreId, modifier)
                            },
                            gridState = viewModel.discoverSeriesGridState,
                            contentEntryFocusRequester = activeContentFocusRequester,
                            onItemFocused = { lastFocusedContentRequester = it },
                            onRegisterRestoreFocus = { restoreTabContentFocus = it },
                            onRegisterRestoreFocusTop = { restoreTabContentFocusTop = it },
                            onMoveUpToTopBar = { topBarFocusRequester.safeRequestFocus() },
                            onMoveDownToBottomBar = { bottomNavFocusRequester.safeRequestFocus() }
                        )
                    } else if (!isMyListView && activeBottomTab == BottomNavTab.PLATFORMS) {
                        PlatformsTabContent(
                            categories = viewModel.platformCategories,
                            selectedCategory = selectedPlatformCategory,
                            orderedPlatforms = orderedPlatforms,
                            selectedPlatform = selectedPlatform,
                            platformContentState = visiblePlatformContentState,
                            searchQuery = searchQuery,
                            favoriteKeySet = favoriteKeySet,
                            onSelectCategory = { viewModel.selectPlatformCategory(it) },
                            onMovePlatform = { fromId, toId ->
                                viewModel.movePlatformById(fromId, toId, persistImmediately = false)
                            },
                            onCommitPlatformOrder = { viewModel.commitPlatformOrder() },
                            onSelectPlatform = { viewModel.selectPlatform(it) },
                            onRetryPlatformContent = { viewModel.retrySelectedPlatformContent() },
                            isLoadingMore = platformPaginationState.isLoadingMore,
                            hasMorePages = platformPaginationState.hasMore,
                            onLoadMore = { viewModel.loadNextPlatformPage() },
                            onContentItemSelected = onContentItemSelected,
                            onToggleFavorite = onToggleFavorite,
                            platformListState = viewModel.platformsListState,
                            contentEntryFocusRequester = activeContentFocusRequester,
                            onItemFocused = { lastFocusedContentRequester = it },
                            onRegisterRestoreFocus = { restoreTabContentFocus = it },
                            onRegisterRestoreFocusTop = { restoreTabContentFocusTop = it },
                            onMoveUpToTopBar = { topBarFocusRequester.safeRequestFocus() },
                            onMoveDownToBottomBar = { bottomNavFocusRequester.safeRequestFocus() }
                        )
                    } else if (!isMyListView && activeBottomTab == BottomNavTab.LIVE_TV) {
                        LiveTvTabContent(
                            isLiveTvFullscreen = isLiveTvFullscreen,
                            onFullscreenToggle = { isLiveTvFullscreen = it },
                            liveTvViewMode = appSettings.liveTvViewMode,
                            onLiveTvViewModeChange = {
                                viewModel.updateAppSettings { s -> s.copy(liveTvViewMode = it) }
                            },
                            categories = liveTvCategories,
                            selectedCategory = selectedLiveTvCategory,
                            channels = liveTvChannels,
                            folderRenameMap = liveTvFolderRenameMap,
                            searchQuery = searchQuery,
                            favoriteKeySet = favoriteKeySet,
                            userM3uPlaylistsCount = userM3uPlaylists.size,
                            hasRemoteM3uPlaylists = userM3uPlaylists.any { it.enabled && it.isRemoteUrl },
                            isLoadingM3u = isLoadingM3uPlaylist,
                            epgSourcesCount = epgSources.size,
                            isLoadingEpg = isLoadingEpg,
                            liveTvEpgMap = liveTvEpgMap,
                            excludedM3uCount = excludedM3uCount,
                            hiddenDefaultChannelsCount = hiddenDefaultLiveChannelsCount,
                            onSelectCategory = { viewModel.selectLiveTvCategory(it) },
                            onPlayChannel = { channel ->
                                if (searchQuery.trim().length >= 2) {
                                    viewModel.commitSearchToHistory(searchQuery)
                                }
                                viewModel.playLiveTvChannel(channel)
                            },
                            onToggleFavorite = onToggleFavorite,
                            onOpenM3uManager = { viewModel.setShowM3uManagerSheet(true) },
                            onOpenEpgManager = { viewModel.setShowEpgManagerSheet(true) },
                            onRefreshRemoteM3u = { viewModel.refreshAllRemoteM3uPlaylists() },
                            onDeleteM3uChannel = { viewModel.deleteM3uChannel(it) },
                            onDeleteLiveTvChannel = { viewModel.deleteLiveTvChannel(it) },
                            onDeleteLiveTvChannelsBatch = { viewModel.hideLiveTvChannelsBatch(it) },
                            onDeleteM3uCategory = { viewModel.deleteM3uCategory(it) },
                            onRestoreDeletedM3uItems = { viewModel.restoreDeletedM3uItems() },
                            onRestoreHiddenDefaultChannels = { viewModel.restoreHiddenDefaultLiveChannels() },
                            onMoveCategory = { fromCat, toCat -> viewModel.moveLiveTvCategory(fromCat, toCat) },
                            onCommitCategoryOrder = { viewModel.commitLiveTvCategoryOrder() },
                            onRenameLiveTvFolder = { raw, newName -> viewModel.renameLiveTvFolder(raw, newName) },
                            onMoveLiveTvFolder = { raw, dir -> viewModel.moveLiveTvFolder(raw, dir) },
                            onDeleteLiveTvFolder = { raw -> viewModel.deleteLiveTvFolder(raw) },
                            onMoveChannel = { fromId, toId -> viewModel.moveLiveTvChannel(fromId, toId) },
                            onMoveChannelsBatch = { ids, dir -> viewModel.moveLiveTvChannelsBatch(ids, dir, selectedLiveTvCategory) },
                            onCommitChannelOrder = { activeCat -> viewModel.commitLiveTvChannelOrder(activeCat) },
                            channelListState = viewModel.liveTvChannelListState,
                            categoryRowState = viewModel.liveTvCategoryRowState,
                            lastLiveTvChannelKey = lastLiveTvChannelKey,
                            liveTvReturnScrollNonce = pendingLiveTvReturnScrollNonce,
                            onLiveTvReturnScrollConsumed = { viewModel.consumeLiveTvReturnScroll() },
                            contentEntryFocusRequester = activeContentFocusRequester,
                            onItemFocused = { lastFocusedContentRequester = it },
                            onRegisterRestoreFocus = { restoreTabContentFocus = it },
                            onRegisterRestoreFocusTop = { restoreTabContentFocusTop = it },
                            onMoveUpToTopBar = { topBarFocusRequester.safeRequestFocus() },
                            onMoveDownToBottomBar = { bottomNavFocusRequester.safeRequestFocus() },
                            showVoiceButton = showVoiceMic,
                            onOpenVoiceAssistant = { viewModel.openVoiceAssistant(isTvDevice = isTv) },
                            voicePlayerControlEvent = voicePlayerControlEvent
                        )
                    } else if (!isMyListView && activeBottomTab == BottomNavTab.SETTINGS) {
                        val settingsLiveTvFoldersCount = remember(liveTvCategories) {
                            liveTvCategories.count {
                                it != "Tümü" && it != DiscoveryCatalogs.LIVE_TV_M3U_CATEGORY
                            }
                        }
                        SettingsTabContent(
                            userAccount = userAccount,
                            profilesState = profilesState,
                            pairedDevices = pairedDevices,
                            playbackSettings = playbackSettings,
                            appSettings = appSettings,
                            savedOmdbApiKey = omdbApiKey,
                            appUpdateState = appUpdateState,
                            activeProvider = activeProvider,
                            userM3uPlaylistsCount = userM3uPlaylists.size,
                            epgSourcesCount = epgSources.size,
                            liveTvFoldersCount = settingsLiveTvFoldersCount,
                            hiddenLiveTvItemsCount = hiddenDefaultLiveChannelsCount + excludedM3uCount,
                            isRefreshingLiveTv = isLoadingM3uPlaylist || isLoadingEpg,
                            savedCount = visibleSavedItems.size,
                            favoritesCount = visibleFavoriteItems.size,
                            downloadsCount = downloadedItems.size,
                            hiddenCount = hiddenItems.size,
                            searchQuery = searchQuery,
                            lastConfigUpdateMillis = lastConfigUpdateMillis,
                            onOpenProfileDialog = { viewModel.openProfileDialog() },
                            onQuickSwitchKidsMode = {
                                if (profilesState.isKidsMode) {
                                    viewModel.switchToAdultProfile()
                                } else {
                                    viewModel.switchToKidsProfile()
                                }
                            },
                            onOpenAccountDialog = { viewModel.showAccountDialog(it) },
                            onSignOutAccount = { viewModel.signOutAccount() },
                            onOpenPlaybackSettings = { viewModel.showPlaybackSettingsDialog(it) },
                            onOpenProviderManager = onOpenProviderManager,
                            onOpenSourceDialog = onOpenSourceDialog,
                            onOpenM3uManager = { viewModel.setShowM3uManagerSheet(true) },
                            onOpenEpgManager = { viewModel.setShowEpgManagerSheet(true) },
                            onOpenLiveTvFolders = { showLiveTvFolderManagerFromSettings = true },
                            onRestoreHiddenLiveTv = {
                                viewModel.setShowSelectiveRestoreLiveTvSheet(true)
                            },
                            onRefreshLiveTv = {
                                viewModel.refreshAllRemoteM3uPlaylists()
                                viewModel.refreshAllEpgSources()
                                android.widget.Toast.makeText(
                                    context,
                                    "Canlı TV listeleri ve EPG yenileniyor...",
                                    android.widget.Toast.LENGTH_SHORT
                                ).show()
                            },
                            onSyncRemoteConfig = {
                                viewModel.syncRemoteConfigManually { updated ->
                                    val msg = if (updated) "Kaynaklar güncellendi" else "Zaten güncel veya bağlantı hatası"
                                    android.widget.Toast.makeText(context, msg, android.widget.Toast.LENGTH_SHORT).show()
                                }
                            },
                            onCopySourcesJson = {
                                val jsonString = viewModel.exportSourcesToJson()
                                val clipboardManager = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as? android.content.ClipboardManager
                                val clip = android.content.ClipData.newPlainText("FalconTV Sources", jsonString)
                                clipboardManager?.setPrimaryClip(clip)
                                android.widget.Toast.makeText(context, "JSON panoya kopyalandı", android.widget.Toast.LENGTH_SHORT).show()
                            },
                            onOpenMyListSection = { viewModel.openMyListSection(it) },
                            onOpenAppSettings = { viewModel.showAppSettingsDialog(it) },
                            onToggleSplashAnimation = { viewModel.setShowSplashAnimation(it) },
                            onToggleIntroSound = { viewModel.setPlayIntroSound(it) },
                            onToggleAutoPlayNext = { viewModel.setAutoPlayNextEpisode(it) },
                            onToggleSkipIntrosCredits = { viewModel.setSkipIntrosAndCredits(it) },
                            onSetVideoQuality = { viewModel.updatePlaybackSettings { s -> s.copy(videoQuality = it) } },
                            onSetAudioLanguage = { viewModel.updatePlaybackSettings { s -> s.copy(preferredAudioLanguage = it) } },
                            onSetSourceSelectionMode = { viewModel.updatePlaybackSettings { s -> s.copy(sourceSelectionMode = it) } },
                            onSetAppLanguage = { viewModel.setAppLanguage(it) },
                            onSetAppThemeMode = { viewModel.setAppThemeMode(it) },
                            onSetAppOrientationMode = {
                                viewModel.updateAppSettings { s -> s.copy(orientationMode = it) }
                            },
                            onSetLiveTvViewMode = {
                                viewModel.updateAppSettings { s -> s.copy(liveTvViewMode = it) }
                            },
                            onToggleHomeCategoryVisibility = { id, isVisible ->
                                viewModel.toggleHomeCategoryVisibility(id, isVisible)
                            },
                            voiceAssistantSettings = voiceAssistantSettings,
                            onToggleVoiceAssistantEnabled = { enabled ->
                                viewModel.updateVoiceAssistantSettings { it.copy(voiceAssistantEnabled = enabled) }
                            },
                            onToggleVoiceGeminiFallback = { enabled ->
                                viewModel.updateVoiceAssistantSettings { it.copy(voiceGeminiFallbackEnabled = enabled) }
                            },
                            onToggleVoiceLanBridge = { enabled ->
                                viewModel.updateVoiceAssistantSettings { it.copy(voiceLanBridgeEnabled = enabled) }
                            },
                            onSetVoiceDefaultTarget = { target ->
                                viewModel.updateVoiceAssistantSettings { it.copy(voiceDefaultTarget = target) }
                            },
                            isAnyModalOpen = isAnySubSheetOpen || isLoadingDetail || isExtractingStream,
                            contentEntryFocusRequester = activeContentFocusRequester,
                            onItemFocused = { lastFocusedContentRequester = it },
                            onRegisterRestoreFocus = { restoreTabContentFocus = it },
                            onRegisterRestoreFocusTop = { restoreTabContentFocusTop = it },
                            onMoveUpToTopBar = { topBarFocusRequester.safeRequestFocus() },
                            onMoveLeftToSideRail = if (useSideRail) {
                                { sideRailActiveFocusRequester.safeRequestFocus() }
                            } else {
                                null
                            }
                        )
                    } else if (!isMyListView && activeBottomTab == BottomNavTab.HOME && searchQuery.isBlank() && activeFolder == null && selectedCategory == "Tümü") {
                        val seeAllCat = activeSeeAllCategory
                        if (seeAllCat != null) {
                            val seeAllRowState = visibleHomeCategoryRows[seeAllCat] ?: HomeCategoryRowState(category = seeAllCat)
                            HomeCategorySeeAllGrid(
                                category = seeAllCat,
                                rowState = seeAllRowState,
                                favoriteKeySet = favoriteKeySet,
                                onClose = {
                                    returnToHomeCategory = seeAllCat
                                    viewModel.closeHomeCategorySeeAll()
                                },
                                onEnsureLoaded = { viewModel.ensureHomeCategoryLoaded(seeAllCat) },
                                onRetry = { viewModel.ensureHomeCategoryLoaded(seeAllCat, forceRefresh = true) },
                                onLoadMore = { viewModel.loadMoreHomeCategory(seeAllCat) },
                                onContentItemSelected = onContentItemSelected,
                                onToggleFavorite = onToggleFavorite,
                                onDismissHomeItem = { viewModel.dismissHomeContentItem(it) },
                                onEnrichVisibleItems = { viewModel.enrichPlatformLogosForItems(it) },
                                gridState = viewModel.getSeeAllGridState(seeAllCat),
                                contentEntryFocusRequester = activeContentFocusRequester,
                                onItemFocused = { lastFocusedContentRequester = it },
                                onRegisterRestoreFocus = { restoreTabContentFocus = it },
                                onRegisterRestoreFocusTop = { restoreTabContentFocusTop = it },
                                onMoveUpToTopBar = { topBarFocusRequester.safeRequestFocus() },
                                onMoveLeftToSideRail = if (useSideRail) {
                                    { sideRailActiveFocusRequester.safeRequestFocus() }
                                } else {
                                    null
                                }
                            )
                        } else {
                            val providerItems = (visibleCatalogState as? CatalogUiState.Success)?.items.orEmpty()
                            
                            val dedupedHomeCategoryRows = remember(visibleHomeCategoryRows) {
                                val seenIds = mutableSetOf<String>()
                                val result = mutableMapOf<HomeCategoryType, HomeCategoryRowState>()

                                fun homeDedupKey(item: com.example.falcontv.data.model.ContentItem): String {
                                    return if (item.id.isNotBlank()) item.id
                                    else if (item.detailUrl.isNotBlank()) item.detailUrl
                                    else "${item.title.lowercase().trim()}_${item.year}"
                                }

                                // 1. TOP_10_TR gets first priority
                                val top10Cat = HomeCategoryType.TOP_10_TR
                                visibleHomeCategoryRows[top10Cat]?.let { rowState ->
                                    val filteredItems = rowState.items.filter { item ->
                                        seenIds.add(homeDedupKey(item))
                                    }.take(10) // Limit to 10 just in case
                                    if (filteredItems.isNotEmpty() || !rowState.hasLoadedInitial || rowState.isLoadingInitial || rowState.errorMessage != null) {
                                        result[top10Cat] = rowState.copy(items = filteredItems)
                                    }
                                }

                                // 2. Kids categories get second priority
                                val priorityCats = listOf(HomeCategoryType.KIDS_ANIMATION_MOVIES, HomeCategoryType.KIDS_ANIMATION_SERIES)
                                priorityCats.forEach { cat ->
                                    visibleHomeCategoryRows[cat]?.let { rowState ->
                                        val filteredItems = rowState.items.filter { item ->
                                            seenIds.add(homeDedupKey(item))
                                        }
                                        if (filteredItems.isNotEmpty() || !rowState.hasLoadedInitial || rowState.isLoadingInitial || rowState.errorMessage != null) {
                                            result[cat] = rowState.copy(items = filteredItems)
                                        }
                                    }
                                }
                                
                                // 3. The rest in order
                                HomeCategoryType.ORDERED_LIST.forEach { cat ->
                                    if (cat != top10Cat && cat !in priorityCats) {
                                        visibleHomeCategoryRows[cat]?.let { rowState ->
                                            val filteredItems = rowState.items.filter { item ->
                                                seenIds.add(homeDedupKey(item))
                                            }
                                            if (filteredItems.isNotEmpty() || !rowState.hasLoadedInitial || rowState.isLoadingInitial || rowState.errorMessage != null) {
                                                result[cat] = rowState.copy(items = filteredItems)
                                            }
                                        }
                                    }
                                }

                                HomeCategoryType.ORDERED_LIST.forEach { cat ->
                                    val rawSize = visibleHomeCategoryRows[cat]?.items?.size ?: 0
                                    val filteredSize = result[cat]?.items?.size ?: 0
                                    if (rawSize != filteredSize || filteredSize > 0) {
                                        android.util.Log.d("HomeDedup", "Satır=${cat.name} önce=$rawSize sonra=$filteredSize")
                                    }
                                }
                                
                                result
                            }
                            
                            HomeShowcaseFeed(
                                heroItems = finalTop10HeroItems,
                                continueWatchingItems = visibleContinueWatchingItems,
                                homeCategoryRows = dedupedHomeCategoryRows,
                                liveTvChannels = liveTvChannels,
                                liveTvEpgMap = liveTvEpgMap,
                                orderedPlatforms = orderedPlatforms,
                                selectedHomePlatform = homeSelectedPlatform,
                                homePlatformItems = visibleHomePlatformItems,
                                isHomePlatformLoading = isHomePlatformLoading,
                                activeProvider = activeProvider,
                                providerCatalogItems = providerItems,
                                favoriteKeySet = favoriteKeySet,
                                savedKeySet = savedKeySet,
                                onPlayHeroNow = { viewModel.quickPlayHeroItem(it) },
                                onOpenHeroDetails = { onContentItemSelected(it.toContentItem()) },
                                onToggleSaveHero = { viewModel.toggleSavedItem(it.toContentItem()) },
                                onResumeWatchProgress = onResumeWatchProgress,
                                onRemoveContinueWatching = onRemoveContinueWatching,
                                onEnsureCategoryLoaded = { viewModel.ensureHomeCategoryLoaded(it) },
                                onLoadMoreCategory = { viewModel.loadMoreHomeCategory(it) },
                                onOpenCategorySeeAll = { viewModel.openHomeCategorySeeAll(it) },
                                onDismissHomeItem = { viewModel.dismissHomeContentItem(it) },
                                onOpenLiveTvTab = { viewModel.selectBottomTab(BottomNavTab.LIVE_TV) },
                                onOpenPlatformsTab = { viewModel.selectBottomTab(BottomNavTab.PLATFORMS) },
                                onSelectHomePlatform = { viewModel.selectHomePlatform(it) },
                                onPlayLiveTvChannel = { viewModel.playLiveTvChannel(it) },
                                onContentItemSelected = onContentItemSelected,
                                onToggleFavorite = onToggleFavorite,
                                onOpenProviderManager = onOpenProviderManager,
                                onEnrichVisibleItems = { viewModel.enrichPlatformLogosForItems(it) },
                                feedListState = homeFeedListState,
                                returnToCategory = returnToHomeCategory,
                                onReturnToCategoryHandled = { returnToHomeCategory = null },
                                contentEntryFocusRequester = activeContentFocusRequester,
                                onItemFocused = { lastFocusedContentRequester = it },
                                onRegisterRestoreFocus = { restoreTabContentFocus = it },
                                onRegisterRestoreFocusTop = { restoreTabContentFocusTop = it },
                                onMoveUpToTopBar = { topBarFocusRequester.safeRequestFocus() },
                                onMoveDownToBottomBar = { bottomNavFocusRequester.safeRequestFocus() },
                                onMoveLeftToSideRail = if (useSideRail) {
                                    { sideRailActiveFocusRequester.safeRequestFocus() }
                                } else {
                                    null
                                },
                                activeHomeFilter = activeMainTab,
                                onSelectHomeFilter = { viewModel.setActiveMainTab(it) },
                                onOpenPlatformFromTopBar = { viewModel.openDiscoverPlatform(it) },
                                onMovePlatform = { fromId, toId ->
                                    viewModel.movePlatformById(fromId, toId, persistImmediately = false)
                                },
                                onCommitPlatformOrder = { viewModel.commitPlatformOrder() }
                            )
                        }
                    } else {
                    // Catalog State Processing
                    val myListSourceItems = when (activeMyListSection) {
                        MyListSection.SAVED -> visibleSavedItems
                        MyListSection.FAVORITES -> visibleFavoriteItems
                        MyListSection.DOWNLOADS -> emptyList()
                        MyListSection.HIDDEN -> hiddenItems
                    }
                    val effectiveCatalogState = if (isMyListView) {
                        CatalogUiState.Success(myListSourceItems)
                    } else {
                        visibleCatalogState
                    }
                    when (effectiveCatalogState) {
                        is CatalogUiState.Loading -> {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                                    Spacer(modifier = Modifier.height(16.dp))
                                    Text(
                                        text = "Listeler ve Klasörler Yükleniyor...",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                        is CatalogUiState.Error -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Card(
                                    colors = CardDefaults.cardColors(
                                        containerColor = MaterialTheme.colorScheme.surfaceVariant
                                    ),
                                    shape = RoundedCornerShape(16.dp)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(20.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(
                                            text = "Bağlantı Hatası",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.error,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Text(
                                            text = effectiveCatalogState.message,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Spacer(modifier = Modifier.height(16.dp))
                                        Row {
                                            Button(
                                                onClick = {
                                                    if (searchQuery.isNotBlank()) {
                                                        onSearchQueryChanged(searchQuery)
                                                    } else {
                                                        onRefresh()
                                                    }
                                                },
                                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                                modifier = Modifier.tvFocusHighlight(shape = RoundedCornerShape(50), scaleFactor = 1.04f)
                                            ) {
                                                Text("Yeniden Dene")
                                            }
                                            Spacer(modifier = Modifier.width(8.dp))
                                            OutlinedButton(
                                                onClick = onOpenProviderManager,
                                                modifier = Modifier.tvFocusHighlight(shape = RoundedCornerShape(50), scaleFactor = 1.04f)
                                            ) {
                                                Text("Kaynak Seç")
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(8.dp))
                                        OutlinedButton(
                                            onClick = { viewModel.healActiveProvider() },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .tvFocusHighlight(shape = RoundedCornerShape(50), scaleFactor = 1.02f)
                                        ) {
                                            Icon(Icons.Default.Build, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("AI ile Kaynağı Onar")
                                        }
                                    }
                                }
                            }
                        }
                        is CatalogUiState.Success -> {
                            val allItems = if (isMyListView) myListSourceItems else effectiveCatalogState.items

                            // FILTER BY MAIN TAB (Live TV vs Movie vs Series) using keywords/heuristics based on category names
                            val mainTabItems = remember(allItems, activeMainTab, isMyListView) {
                                if (activeMainTab == "Tümü" || isMyListView) {
                                    allItems
                                } else {
                                    allItems.filter { item ->
                                        val catLower = item.category.lowercase()
                                        val isSeries = ProviderContentMatcher.isSeriesContent(item) ||
                                            catLower.contains("sezon") ||
                                            catLower.contains("bölüm")
                                        val isLiveCat = catLower.contains("tv") || catLower.contains("canlı") || catLower.contains("haber") || catLower.contains("spor") || catLower.contains("ulusal")
                                        when (activeMainTab) {
                                            "Canlı TV" -> isLiveCat || catLower.contains("belgesel") || catLower.contains("çocuk")
                                            "Film", "Filmler" -> !isSeries && !isLiveCat
                                            "Dizi", "Diziler" -> isSeries
                                            else -> true
                                        }
                                    }
                                }
                            }

                            // DYNAMICALLY EXTRACT ALL UNIQUE CATEGORIES / FOLDERS FROM CURRENT TAB ITEMS
                            val dynamicCategories = remember(mainTabItems, activeMainTab, isMyListView, isRemoteSearchResult, searchQuery) {
                                if (isMyListView) {
                                    listOf("Tümü", "Film", "Dizi")
                                } else if (isRemoteSearchResult && searchQuery.isNotBlank()) {
                                    val cats = mutableListOf("Tümü", "❤️ Listem")
                                    if (mainTabItems.any { ProviderContentMatcher.isSeriesContent(it) }) {
                                        cats.add("Dizi")
                                    }
                                    if (mainTabItems.any { !ProviderContentMatcher.isSeriesContent(it) }) {
                                        cats.add("Film")
                                    }
                                    cats
                                } else {
                                    val cats = if (activeMainTab == "Listem") {
                                        mutableListOf("Tümü")
                                    } else {
                                        mutableListOf("Tümü", "❤️ Listem")
                                    }
                                    val uniqueCats = mainTabItems.map { it.category.ifBlank { "Genel" } }.distinct()
                                    cats.addAll(uniqueCats)
                                    cats
                                }
                            }

                            val effectiveSelectedCategory = if (selectedCategory in dynamicCategories) {
                                selectedCategory
                            } else {
                                "Tümü"
                            }

                            // Category Pills Row
                            if (isMyListView || dynamicCategories.size > 1) {
                                LazyRow(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp)
                                        .onPreviewKeyEvent { ev ->
                                            if (isTv && isMyListView && ev.type == KeyEventType.KeyDown) {
                                                when (ev.key) {
                                                    Key.DirectionUp -> {
                                                        activeContentFocusRequester.safeRequestFocus()
                                                        true
                                                    }
                                                    Key.DirectionDown -> {
                                                        if (myListPosterFocusRequester.safeRequestFocus()) {
                                                            true
                                                        } else {
                                                            bottomNavFocusRequester.safeRequestFocus()
                                                        }
                                                    }
                                                    else -> false
                                                }
                                            } else {
                                                false
                                            }
                                        },
                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    itemsIndexed(dynamicCategories) { idx, cat ->
                                        val isSelected = (cat == effectiveSelectedCategory && activeFolder == null)
                                        FilterChip(
                                            selected = isSelected,
                                            onClick = {
                                                if (cat == "❤️ Listem") {
                                                    val targetSection = if (savedItems.isNotEmpty() || favoriteItems.isEmpty()) {
                                                        MyListSection.SAVED
                                                    } else {
                                                        MyListSection.FAVORITES
                                                    }
                                                    viewModel.openMyListSection(targetSection)
                                                } else {
                                                    viewModel.setSelectedCategory(cat)
                                                }
                                            },
                                            label = { Text(cat, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                                selectedLabelColor = Color.White
                                            ),
                                            shape = RoundedCornerShape(20.dp),
                                            modifier = Modifier
                                                .then(
                                                    if (isMyListView && idx == 0) Modifier.focusRequester(myListCategoryFocusRequester)
                                                    else Modifier
                                                )
                                                .tvFocusHighlight(shape = RoundedCornerShape(20.dp))
                                        )
                                    }
                                }
                            }

                            // LOCALE-SAFE SEARCH & FILTERING LOGIC
                            val normSearch = ProviderContentMatcher.normalizeForFilter(searchQuery)

                            val filteredItems = remember(
                                mainTabItems,
                                activeFolder,
                                effectiveSelectedCategory,
                                normSearch,
                                searchQuery,
                                isRemoteSearchResult,
                                isMyListView
                            ) {
                                if (isMyListView) {
                                    mainTabItems.filter { item ->
                                        val catLower = item.category.lowercase()
                                        val isSeries = ProviderContentMatcher.isSeriesContent(item) ||
                                            catLower.contains("sezon") ||
                                            catLower.contains("bölüm")
                                        val isMovie = !isSeries && !catLower.contains("tv") && !catLower.contains("canlı")

                                        val matchesCategory = when (effectiveSelectedCategory) {
                                            "Film" -> isMovie
                                            "Dizi" -> isSeries
                                            else -> true
                                        }

                                        val matchesSearch = if (normSearch.isBlank()) true else {
                                            ProviderContentMatcher.scoreSearchRelevance(item, searchQuery) > 0 ||
                                                ProviderContentMatcher.normalizeForFilter(item.category).contains(normSearch)
                                        }

                                        matchesCategory && matchesSearch
                                    }.distinctBy { item ->
                                        item.detailUrl.trim().lowercase().ifBlank {
                                            "${item.title.trim().lowercase()}_${item.category.trim().lowercase()}"
                                        }
                                    }
                                } else {
                                    val matched = mainTabItems.filter { item ->
                                        val currentCat = item.category.ifBlank { "Genel" }
                                        val isSeries = ProviderContentMatcher.isSeriesContent(item)
                                        val matchesFolder = if (activeFolder != null) {
                                            currentCat.equals(activeFolder, ignoreCase = true)
                                        } else if (effectiveSelectedCategory == "Tümü" || effectiveSelectedCategory == "❤️ Listem") {
                                            true
                                        } else if (isRemoteSearchResult && normSearch.isNotBlank() && effectiveSelectedCategory == "Dizi") {
                                            isSeries
                                        } else if (isRemoteSearchResult && normSearch.isNotBlank() && effectiveSelectedCategory == "Film") {
                                            !isSeries
                                        } else {
                                            currentCat.equals(effectiveSelectedCategory, ignoreCase = true)
                                        }

                                        val matchesSearch = if (normSearch.isBlank() || (isRemoteSearchResult && !isMyListView)) {
                                            true
                                        } else {
                                            ProviderContentMatcher.scoreSearchRelevance(item, searchQuery) > 0
                                        }

                                        if (normSearch.isNotBlank() && (!isRemoteSearchResult || isMyListView)) {
                                            matchesSearch
                                        } else {
                                            matchesFolder && matchesSearch
                                        }
                                    }
                                    // Arama veya düz ızgara görünümünde aynı içeriğin birden fazla kategoriden tekrar etmesini önle
                                    if (normSearch.isNotBlank() || activeFolder != null || effectiveSelectedCategory != "Tümü" || activeMainTab != "Tümü") {
                                        matched.distinctBy { item ->
                                            item.detailUrl.trim().lowercase().ifBlank {
                                                "${item.title.trim().lowercase()}_${item.category.trim().lowercase()}"
                                            }
                                        }
                                    } else {
                                        matched
                                    }
                                }
                            }

                            val visibleSearchSimilarItems = remember(
                                searchSimilarItems,
                                filteredItems,
                                hiddenItems,
                                isKidsMode,
                                isRemoteSearchResult,
                                searchQuery,
                                isMyListView,
                                activeMainTab,
                                effectiveSelectedCategory
                            ) {
                                if (!isRemoteSearchResult || searchQuery.isBlank() || isMyListView || filteredItems.isEmpty()) {
                                    emptyList()
                                } else {
                                    val shownUrls = filteredItems.mapNotNull {
                                        HiddenContentHelper.canonicalKey(it.detailUrl).takeIf { k -> k.isNotBlank() }
                                    }.toSet()
                                    val shownTitles = filteredItems.mapNotNull {
                                        ProviderContentMatcher.normalizeForFilter(it.title).takeIf { t -> t.isNotBlank() }
                                    }.toSet()

                                    KidsContentFilter.filterItems(
                                        HiddenContentHelper.filterVisibleItems(searchSimilarItems, hiddenItems),
                                        isKidsMode = isKidsMode,
                                        prioritizeKids = false
                                    ).filter { item ->
                                        val canonUrl = HiddenContentHelper.canonicalKey(item.detailUrl)
                                        val normTitle = ProviderContentMatcher.normalizeForFilter(item.title)
                                        if (canonUrl.isNotBlank() && canonUrl in shownUrls) return@filter false
                                        if (normTitle.isNotBlank() && normTitle in shownTitles) return@filter false

                                        val isSeries = ProviderContentMatcher.isSeriesContent(item)
                                        val matchesMainTab = when (activeMainTab) {
                                            "Dizi", "Diziler" -> isSeries
                                            "Film", "Filmler" -> !isSeries
                                            else -> true
                                        }
                                        val matchesChip = when (effectiveSelectedCategory) {
                                            "Dizi" -> isSeries
                                            "Film" -> !isSeries
                                            else -> true
                                        }
                                        matchesMainTab && matchesChip
                                    }
                                }
                            }

                            // FOLDER GRID VIEW MODE
                            if (isFolderViewMode && activeFolder == null && searchQuery.isBlank() && !isMyListView) {
                                val foldersList = remember(mainTabItems) {
                                    mainTabItems.groupBy { it.category.ifBlank { "Genel" } }
                                }

                                LazyVerticalGrid(
                                    columns = GridCells.Adaptive(minSize = 110.dp),
                                    modifier = Modifier.fillMaxSize(),
                                    contentPadding = PaddingValues(16.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    items(foldersList.entries.toList(), key = { it.key }) { (folderName, folderItems) ->
                                        FolderCard(
                                            folderName = folderName,
                                            itemCount = folderItems.size,
                                            samplePoster = folderItems.firstOrNull()?.posterUrl ?: "",
                                            onClick = {
                                                viewModel.setActiveFolder(folderName)
                                                viewModel.setSelectedCategory(folderName)
                                            }
                                        )
                                    }
                                }
                            } else {
                                // NETFLIX STYLE / STANDARD MEDIA GRID
                                if (filteredItems.isEmpty()) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(32.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Text(
                                                text = when {
                                                    isMyListView && searchQuery.isBlank() && activeMyListSection == MyListSection.SAVED ->
                                                        "Kaydettiklerim listeniz henüz boş.\nİçerik detay ekranındaki \"Kaydet\" butonuna dokunarak ekleyebilirsiniz."
                                                    isMyListView && searchQuery.isBlank() && activeMyListSection == MyListSection.FAVORITES ->
                                                        "Favorilerim listeniz henüz boş.\nPosterlerdeki veya detay ekranındaki kalp butonuna dokunarak ekleyebilirsiniz."
                                                    isMyListView && searchQuery.isBlank() && activeMyListSection == MyListSection.HIDDEN ->
                                                        "Gizlenen içerik yok.\nİçerik detay ekranındaki \"Gizle\" butonuna dokunarak görmek istemediğiniz içerikleri gizleyebilirsiniz."
                                                    isMyListView ->
                                                        "\"${searchQuery.trim()}\" için listenizde sonuç bulunamadı."
                                                    searchQuery.isNotBlank() -> {
                                                        val scopeSuffix = activeProvider?.name?.let { "\n(Kaynak: $it)" } ?: ""
                                                        "Aramanızla eşleşen içerik bulunamadı.$scopeSuffix"
                                                    }
                                                    else -> "Aramanıza uygun yayın bulunamadı."
                                                },
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                textAlign = TextAlign.Center
                                            )
                                            if (!isMyListView && activeProvider != null && searchQuery.isBlank()) {
                                                Spacer(modifier = Modifier.height(16.dp))
                                                OutlinedButton(
                                                    onClick = { viewModel.healActiveProvider() },
                                                    modifier = Modifier.tvFocusHighlight(shape = RoundedCornerShape(50), scaleFactor = 1.04f)
                                                ) {
                                                    Icon(Icons.Default.Build, contentDescription = null, modifier = Modifier.size(16.dp))
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Text("AI ile Kaynağı Onar")
                                                }
                                            }
                                        }
                                    }
                                } else if (!isMyListView && activeMainTab == "Tümü" && searchQuery.isBlank() && effectiveSelectedCategory == "Tümü") {
                                    // NETFLIX STYLE HORIZONTAL ROWS
                                    val groupedItems = remember(filteredItems) {
                                        filteredItems.groupBy { it.category.ifBlank { "Genel" } }
                                    }
                                    LazyColumn(
                                        state = viewModel.catalogRowsListState,
                                        modifier = Modifier.fillMaxSize(),
                                        contentPadding = PaddingValues(bottom = 24.dp)
                                    ) {
                                        if (visibleContinueWatchingItems.isNotEmpty()) {
                                            item(key = "continue_watching_section") {
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(horizontal = 16.dp, vertical = 12.dp),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(
                                                        text = "İzlemeye Devam Et",
                                                        style = MaterialTheme.typography.titleMedium,
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 18.sp,
                                                        color = MaterialTheme.colorScheme.onBackground
                                                    )
                                                    Text(
                                                        text = "${visibleContinueWatchingItems.size} içerik",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.primary,
                                                        fontWeight = FontWeight.SemiBold
                                                    )
                                                }
                                                val continueRowState = rememberLazyListState()
                                                LazyRow(
                                                    state = continueRowState,
                                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                                ) {
                                                    itemsIndexed(
                                                        visibleContinueWatchingItems,
                                                        key = { idx, it -> "cw_${idx}_${it.contentKey}_${it.episodeKey}" }
                                                    ) { idx, progress ->
                                                        ContinueWatchingCard(
                                                            progress = progress,
                                                            onClick = { onResumeWatchProgress(progress) },
                                                            onRemove = { onRemoveContinueWatching(progress) },
                                                            modifier = Modifier.stackedDeckScrollEffect(continueRowState, idx)
                                                        )
                                                    }
                                                }
                                            }
                                        }

                                        if (visibleForYouState is CatalogUiState.Success && visibleForYouState.items.isNotEmpty()) {
                                            item {
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(horizontal = 16.dp, vertical = 12.dp),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(
                                                        text = "Size Özel",
                                                        style = MaterialTheme.typography.titleMedium,
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 18.sp,
                                                        color = MaterialTheme.colorScheme.primary
                                                    )
                                                    Text(
                                                        text = "Öneriler",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        fontWeight = FontWeight.SemiBold
                                                    )
                                                }
                                                val forYouRowState = rememberLazyListState()
                                                LazyRow(
                                                    state = forYouRowState,
                                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                                ) {
                                                    itemsIndexed(
                                                        visibleForYouState.items,
                                                        key = { _, it -> "foryou_${it.id}" }
                                                    ) { idx, item ->
                                                        val isFav = visibleFavoriteItems.any { f -> f.id == item.id }
                                                        FalconPosterCard(
                                                            contentItem = item,
                                                            isFavorite = isFav,
                                                            onClick = { onContentItemSelected(item) },
                                                            onToggleFavorite = { onToggleFavorite(item) },
                                                            onDismiss = { viewModel.dismissForYouItem(item) },
                                                            modifier = Modifier.stackedDeckScrollEffect(forYouRowState, idx)
                                                        )
                                                    }
                                                }
                                            }
                                        }

                                        groupedItems.forEach { (catName, catItems) ->
                                            item {
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(horizontal = 16.dp, vertical = 12.dp),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(
                                                        text = catName,
                                                        style = MaterialTheme.typography.titleMedium,
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 18.sp,
                                                        color = MaterialTheme.colorScheme.onBackground
                                                    )
                                                    Surface(
                                                        shape = CircleShape,
                                                        color = Color(0xFF222222),
                                                        modifier = Modifier
                                                            .size(32.dp)
                                                            .tvFocusHighlight(shape = CircleShape, scaleFactor = 1.08f)
                                                            .clickable { viewModel.setSelectedCategory(catName) }
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Default.ChevronRight,
                                                            contentDescription = "Tümü",
                                                            tint = Color.White,
                                                            modifier = Modifier.padding(6.dp)
                                                        )
                                                    }
                                                }
                                                val categoryRowState = rememberLazyListState()
                                                LazyRow(
                                                    state = categoryRowState,
                                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                                                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                                                ) {
                                                    itemsIndexed(
                                                        catItems,
                                                        key = { idx, item -> "cat_${idx}_${item.detailUrl}_${item.title}" }
                                                    ) { idx, item ->
                                                        val isFav = WatchProgressHelper.extractContentKey(item.detailUrl) in favoriteKeySet
                                                        val isTv = item.category.lowercase().contains("tv") || item.category.lowercase().contains("canlı") || item.category.lowercase().contains("haber") || item.category.lowercase().contains("spor") || item.category.lowercase().contains("belgesel") || item.category.lowercase().contains("çocuk") || item.category.lowercase().contains("ulusal")
                                                        if (isTv) {
                                                            ChannelCard(
                                                                contentItem = item,
                                                                isFavorite = isFav,
                                                                onClick = { onContentItemSelected(item) },
                                                                onToggleFavorite = { onToggleFavorite(item) },
                                                                modifier = Modifier
                                                                    .width(130.dp)
                                                                    .stackedDeckScrollEffect(categoryRowState, idx)
                                                            )
                                                        } else {
                                                            FalconPosterCard(
                                                                contentItem = item,
                                                                isFavorite = isFav,
                                                                onClick = { onContentItemSelected(item) },
                                                                onToggleFavorite = { onToggleFavorite(item) },
                                                                modifier = Modifier
                                                                    .width(115.dp)
                                                                    .stackedDeckScrollEffect(categoryRowState, idx)
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                } else {
                                    LazyVerticalGrid(
                                        state = if (isMyListView) viewModel.myListGridState else viewModel.catalogGridState,
                                        columns = GridCells.Adaptive(minSize = if (activeMainTab == "Canlı TV") 120.dp else 110.dp),
                                        modifier = Modifier.fillMaxSize(),
                                        contentPadding = PaddingValues(16.dp),
                                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(18.dp)
                                    ) {
                                        itemsIndexed(
                                            filteredItems,
                                            key = { idx, item -> "grid_${idx}_${item.detailUrl}_${item.title}" }
                                        ) { index, item ->
                                            val isFav = WatchProgressHelper.extractContentKey(item.detailUrl) in favoriteKeySet
                                            val isTv = activeMainTab == "Canlı TV" || item.category.lowercase().contains("tv") || item.category.lowercase().contains("canlı") || item.category.lowercase().contains("haber") || item.category.lowercase().contains("spor") || item.category.lowercase().contains("belgesel") || item.category.lowercase().contains("çocuk") || item.category.lowercase().contains("ulusal")
                                            val itemModifier = Modifier
                                                .then(
                                                    if (isMyListView && index == 0) Modifier.focusRequester(myListPosterFocusRequester)
                                                    else Modifier
                                                )
                                                .onFocusChanged { focusState ->
                                                    if (focusState.isFocused) {
                                                        lastFocusedContentRequester = null
                                                    }
                                                }
                                            if (isTv) {
                                                ChannelCard(
                                                    contentItem = item,
                                                    isFavorite = isFav,
                                                    onClick = { onContentItemSelected(item) },
                                                    onToggleFavorite = { onToggleFavorite(item) },
                                                    modifier = itemModifier.fillMaxWidth()
                                                )
                                            } else {
                                                FalconPosterCard(
                                                    contentItem = item,
                                                    isFavorite = isFav,
                                                    onClick = { onContentItemSelected(item) },
                                                    onToggleFavorite = { onToggleFavorite(item) },
                                                    modifier = itemModifier.fillMaxWidth()
                                                )
                                            }
                                        }

                                        if (isRemoteSearchResult &&
                                            searchQuery.isNotBlank() &&
                                            !isMyListView &&
                                            filteredItems.isNotEmpty() &&
                                            (visibleSearchSimilarItems.isNotEmpty() || isLoadingSearchSimilar)
                                        ) {
                                            item(
                                                span = { GridItemSpan(maxLineSpan) },
                                                key = "search_similar_section_header"
                                            ) {
                                                Column(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(top = 12.dp, bottom = 4.dp)
                                                ) {
                                                    HorizontalDivider(
                                                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                                                        modifier = Modifier.padding(bottom = 14.dp)
                                                    )
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.SpaceBetween,
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Text(
                                                            text = "Benzer İçerikler",
                                                            style = MaterialTheme.typography.titleMedium,
                                                            fontWeight = FontWeight.Bold,
                                                            fontSize = 18.sp,
                                                            color = MaterialTheme.colorScheme.onBackground
                                                        )
                                                        if (isLoadingSearchSimilar && visibleSearchSimilarItems.isEmpty()) {
                                                            Text(
                                                                text = "Hazırlanıyor...",
                                                                style = MaterialTheme.typography.labelSmall,
                                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                                            )
                                                        } else {
                                                            Text(
                                                                text = "${filteredItems.first().title} benzeri",
                                                                style = MaterialTheme.typography.labelSmall,
                                                                color = MaterialTheme.colorScheme.primary,
                                                                fontWeight = FontWeight.SemiBold,
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis
                                                            )
                                                        }
                                                    }
                                                }
                                            }

                                            itemsIndexed(
                                                visibleSearchSimilarItems,
                                                key = { idx, item -> "search_similar_${idx}_${item.detailUrl}_${item.title}" }
                                            ) { _, item ->
                                                val isFav = WatchProgressHelper.extractContentKey(item.detailUrl) in favoriteKeySet
                                                FalconPosterCard(
                                                    contentItem = item,
                                                    isFavorite = isFav,
                                                    onClick = { onContentItemSelected(item) },
                                                    onToggleFavorite = { onToggleFavorite(item) },
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .onFocusChanged { focusState ->
                                                            if (focusState.isFocused) {
                                                                lastFocusedContentRequester = null
                                                            }
                                                        }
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

                // Stream Extraction Loading Overlay (Hafif GPU Falcon animasyonu)
                if (isExtractingStream) {
                    FalconLoadingOverlay(
                        message = "Video bağlantısı ayıklanıyor..."
                    )
                }

                // Error Dialog
                streamExtractError?.let { err ->
                    AlertDialog(
                        onDismissRequest = onClearError,
                        title = { Text("Oynatıcı Hatası") },
                        text = { Text(err) },
                        confirmButton = {
                            Button(
                                onClick = onClearError,
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                modifier = Modifier.tvFocusHighlight(shape = RoundedCornerShape(50), scaleFactor = 1.04f)
                            ) {
                                Text("Tamam")
                            }
                        }
                    )
                }

                if (showLiveTvFolderManagerFromSettings) {
                    val settingsFolders = remember(liveTvChannels, liveTvCategories) {
                        val totalCounts = HashMap<String, Int>()
                        val m3uCounts = HashMap<String, Int>()
                        for (ch in liveTvChannels) {
                            val norm = DiscoveryCatalogs.normalizeLiveTvOrderCategoryKey(ch.category)
                            if (norm.isBlank()) continue
                            totalCounts[norm] = (totalCounts[norm] ?: 0) + 1
                            if (ch.playlistId.isNotBlank()) {
                                m3uCounts[norm] = (m3uCounts[norm] ?: 0) + 1
                            }
                        }
                        liveTvCategories
                            .filter { it != "Tümü" && it != DiscoveryCatalogs.LIVE_TV_M3U_CATEGORY }
                            .map { name ->
                                val norm = DiscoveryCatalogs.normalizeLiveTvOrderCategoryKey(name)
                                LiveTvFolderUi(
                                    name = name,
                                    totalCount = totalCounts[norm] ?: 0,
                                    m3uCount = m3uCounts[norm] ?: 0
                                )
                            }
                    }
                    M3uFolderManagerSheet(
                        folders = settingsFolders,
                        folderRenameMap = liveTvFolderRenameMap,
                        excludedM3uCount = excludedM3uCount,
                        hiddenDefaultChannelsCount = hiddenDefaultLiveChannelsCount,
                        onMoveFolder = { fromCat, toCat -> viewModel.moveLiveTvCategory(fromCat, toCat) },
                        onCommitFolderOrder = { viewModel.commitLiveTvCategoryOrder() },
                        onDeleteFolder = { folderName -> viewModel.deleteLiveTvFolder(folderName) },
                        onRestoreAll = { viewModel.restoreDeletedM3uItems() },
                        onRestoreHiddenDefaultChannels = { viewModel.restoreHiddenDefaultLiveChannels() },
                        onDismiss = { showLiveTvFolderManagerFromSettings = false }
                    )
                }
            }
        }
    }
}

@Composable
fun FolderCard(
    folderName: String,
    itemCount: Int,
    samplePoster: String,
    onClick: () -> Unit
) {
    var isFocused by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .height(120.dp)
            .tvFocusHighlight(shape = RoundedCornerShape(16.dp), scaleFactor = 1.04f)
            .onFocusChanged { isFocused = it.isFocused }
            .clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isFocused) 8.dp else 4.dp)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            if (samplePoster.isNotBlank()) {
                AsyncImage(
                    model = samplePoster,
                    contentDescription = folderName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Black.copy(alpha = 0.4f), Color.Black.copy(alpha = 0.85f))
                        )
                    )
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(10.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.9f),
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Folder,
                        contentDescription = "Klasör",
                        tint = Color.White,
                        modifier = Modifier
                            .padding(6.dp)
                            .fillMaxSize()
                    )
                }

                Column {
                    Text(
                        text = folderName,
                        fontWeight = FontWeight.Black,
                        fontSize = 13.sp,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "$itemCount Yayın / Kanal",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontSize = 10.sp
                    )
                }
            }
        }
    }
}

@Composable
fun ChannelCard(
    contentItem: ContentItem,
    isFavorite: Boolean,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isTv = remember(context) { isTelevisionDevice(context) }
    var isFocused by remember { mutableStateOf(false) }

    Card(
        modifier = modifier
            .tvFocusHighlight(shape = RoundedCornerShape(12.dp), scaleFactor = 1.04f, isTv = isTv)
            .onFocusChanged { isFocused = it.isFocused }
            .border(1.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(12.dp))
            .clickable { onClick() },
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF0F172A).copy(alpha = 0.6f)),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isFocused) 8.dp else 0.dp)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            horizontalAlignment = Alignment.Start
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                // Logo Box
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color.Black.copy(alpha = 0.4f)),
                    contentAlignment = Alignment.Center
                ) {
                    if (contentItem.posterUrl.isNotBlank()) {
                        AsyncImage(
                            model = contentItem.posterUrl,
                            contentDescription = contentItem.title,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(4.dp)
                        )
                    } else {
                        Text(
                            text = contentItem.title.take(1).uppercase(),
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp
                        )
                    }
                }

                // Favorite Heart Button (Top Right)
                IconButton(
                    onClick = onToggleFavorite,
                    modifier = Modifier
                        .size(30.dp)
                        .focusProperties { canFocus = !isTv }
                ) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                        contentDescription = "Favori",
                        tint = if (isFavorite) Color.Red else Color.White.copy(alpha = 0.7f),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            
            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = contentItem.title,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = Color.White
            )

            Spacer(modifier = Modifier.height(6.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                // Red/Cyan Dot
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(androidx.compose.foundation.shape.CircleShape)
                        .background(Color.Red)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "CANLI",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.Red
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = contentItem.category.ifBlank { "Genel" },
                    fontSize = 10.sp,
                    color = Color.White.copy(alpha = 0.6f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FalconPosterCard(
    contentItem: ContentItem,
    isFavorite: Boolean,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    onDismiss: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    badgeText: String? = null,
    isGoldenBadge: Boolean = false
) {
    val context = LocalContext.current
    val isTv = remember(context) { isTelevisionDevice(context) }
    var isFocused by remember { mutableStateOf(false) }
    var showDismissMenu by remember { mutableStateOf(false) }
    val posterShape = RoundedCornerShape(14.dp)
    val overlayPad = 6.dp
    val baseWidth = if (isTv) (if (compact) 148.dp else 164.dp) else (if (compact) 120.dp else 132.dp)

    if (showDismissMenu) {
        AlertDialog(
            onDismissRequest = { showDismissMenu = false },
            title = { Text("Önerilerden Kaldır", color = MaterialTheme.colorScheme.onSurface) },
            text = { Text("Bu içerik 'Size Özel' listesinden kaldırılsın mı?") },
            confirmButton = {
                TextButton(
                    onClick = { 
                        showDismissMenu = false
                        onDismiss?.invoke() 
                    },
                    modifier = Modifier.tvFocusHighlight(shape = RoundedCornerShape(10.dp), scaleFactor = 1.04f)
                ) { Text("Kaldır", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(
                    onClick = { showDismissMenu = false },
                    modifier = Modifier.tvFocusHighlight(shape = RoundedCornerShape(10.dp), scaleFactor = 1.04f)
                ) { Text("İptal", color = MaterialTheme.colorScheme.onSurfaceVariant) }
            },
            containerColor = MaterialTheme.colorScheme.surface,
            titleContentColor = MaterialTheme.colorScheme.onSurface
        )
    }

    Column(
        modifier = modifier
            .width(baseWidth)
            .tvFocusHighlight(shape = posterShape, scaleFactor = 1.04f, isTv = isTv)
            .onFocusChanged { isFocused = it.isFocused }
            .then(
                if (onDismiss != null) {
                    Modifier
                        .combinedClickable(
                            onClick = onClick,
                            onLongClick = { showDismissMenu = true }
                        )
                        .onKeyEvent { event ->
                            if (isFocused && event.key == Key.Menu && event.type == KeyEventType.KeyDown) {
                                showDismissMenu = true
                                true
                            } else false
                        }
                } else {
                    Modifier.clickable { onClick() }
                }
            )
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(2f / 3f)
                .clip(posterShape)
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .border(1.dp, Color.White.copy(alpha = 0.1f), posterShape)
        ) {
            if (contentItem.posterUrl.isNotBlank()) {
                AsyncImage(
                    model = contentItem.posterUrl,
                    contentDescription = contentItem.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }

            if (contentItem.rating.isNotBlank()) {
                PosterRatingBadge(
                    rating = contentItem.rating,
                    compact = compact,
                    isGolden = isGoldenBadge,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(overlayPad)
                )
            }
            
            if (badgeText != null) {
                Text(
                    text = badgeText,
                    color = Color.White,
                    fontSize = if (compact) 9.sp else 10.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(overlayPad)
                        .background(Color(0xFF0D9488), RoundedCornerShape(4.dp))
                        .padding(horizontal = 4.dp, vertical = 2.dp)
                )
            }

            if (contentItem.year.isNotBlank()) {
                PosterYearBadge(
                    year = contentItem.year,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(overlayPad)
                )
            }

            IconButton(
                onClick = onToggleFavorite,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(4.dp)
                    .size(if (compact) 26.dp else 32.dp)
                    .focusProperties { canFocus = !isTv }
            ) {
                Icon(
                    imageVector = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                    contentDescription = "Favori",
                    tint = if (isFavorite) Color.Red else Color.White.copy(alpha = 0.8f),
                    modifier = Modifier.size(if (compact) 16.dp else 20.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = contentItem.title,
            fontWeight = FontWeight.Medium,
            fontSize = if (isTv) 13.sp else if (compact) 12.sp else 12.5.sp,
            lineHeight = 15.5.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            color = Color(0xFFE2E8F0)
        )
    }
}

/** Posterin sol üst köşesinde gösterilen IMDb/TMDb puan rozeti. */
@Composable
fun PosterRatingBadge(
    rating: String,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    isGolden: Boolean = false
) {
    if (rating.isBlank()) return
    val textSize = if (compact) 10.sp else 11.sp
    val textLineHeight = if (compact) 13.sp else 14.sp
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(if (isGolden) Color(0xFFFBBF24).copy(alpha = 0.2f) else Color(0xFF050814).copy(alpha = 0.72f))
            .border(1.dp, if (isGolden) Color(0xFFFBBF24).copy(alpha = 0.6f) else Color.White.copy(alpha = 0.1f), RoundedCornerShape(6.dp))
            .padding(horizontal = 6.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "★",
            color = Color(0xFFFBBF24),
            fontSize = textSize,
            lineHeight = textLineHeight,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.width(3.dp))
        Text(
            text = rating,
            color = Color.White,
            fontSize = textSize,
            lineHeight = textLineHeight,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
    }
}

/** Posterin sağ alt köşesinde IMDb rozetiyle hizalı gösterilen yapım yılı rozeti. */
@Composable
fun PosterYearBadge(
    year: String,
    modifier: Modifier = Modifier
) {
    val cleanYear = year.trim()
    if (cleanYear.isBlank()) return
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(Color.Black.copy(alpha = 0.68f))
            .padding(horizontal = 5.dp, vertical = 2.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = cleanYear,
            color = Color(0xFFE5E7EB),
            fontSize = 10.sp,
            lineHeight = 13.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
fun ContinueWatchingCard(
    progress: WatchProgress,
    onClick: () -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isTv = remember(context) { isTelevisionDevice(context) }
    val remainingText = remember(progress) {
        val remaining = WatchProgressHelper.formatRemainingLabel(progress)
        if (progress.episodeCode.isNotBlank()) {
            "${progress.episodeCode} • $remaining"
        } else {
            remaining
        }
    }

    Column(
        modifier = modifier
            .width(if (isTv) 220.dp else 190.dp)
            .tvFocusHighlight(shape = RoundedCornerShape(12.dp), scaleFactor = 1.04f, isTv = isTv)
            .clickable { onClick() }
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0xFF14141F))
        ) {
            val imageUrl = progress.backdropUrl.ifBlank { progress.posterUrl }
            if (imageUrl.isNotBlank()) {
                AsyncImage(
                    model = imageUrl,
                    contentDescription = progress.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }

            // Dark gradient overlay
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.Black.copy(alpha = 0.82f)
                            ),
                            startY = 0.35f
                        )
                    )
            )

            // Center Play Icon
            val themeAccent = MaterialTheme.colorScheme.primary
            Surface(
                shape = CircleShape,
                color = themeAccent.copy(alpha = 0.92f),
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(36.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.PlayArrow,
                    contentDescription = "Devam Et",
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier
                        .padding(7.dp)
                        .fillMaxSize()
                )
            }

            // Remove button
            Surface(
                shape = CircleShape,
                color = Color.Black.copy(alpha = 0.65f),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
                    .size(22.dp)
                    .focusProperties { canFocus = !isTv }
                    .clickable { onRemove() }
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Kaldır",
                    tint = Color.White,
                    modifier = Modifier
                        .padding(3.dp)
                        .fillMaxSize()
                )
            }

            // Left bottom info: Episode code & remaining time
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 8.dp, bottom = 8.dp, end = 8.dp)
            ) {
                Text(
                    text = progress.title,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = remainingText,
                    fontSize = 10.5.sp,
                    color = Color(0xFFD1D5DB),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Thin theme-accent progress bar at bottom edge
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .height(3.5.dp)
                    .background(Color.White.copy(alpha = 0.2f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(progress.progressFraction.coerceIn(0.03f, 1f))
                        .background(themeAccent)
                )
            }
        }
    }
}

@Composable
private fun DownloadedItemCard(
    item: DownloadedItem,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier
            .fillMaxWidth()
            .tvFocusHighlight(shape = RoundedCornerShape(14.dp), scaleOnFocus = 1.01f)
            .clickable { onClick() }
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .width(64.dp)
                    .height(90.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.surface)
            ) {
                if (item.posterUrl.isNotBlank()) {
                    AsyncImage(
                        model = item.posterUrl,
                        contentDescription = item.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.FileDownload,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.align(Alignment.Center)
                    )
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (item.episodeCode.isNotBlank() || item.episodeTitle.isNotBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = listOf(item.episodeCode, item.episodeTitle)
                            .filter { it.isNotBlank() }
                            .joinToString(" • "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.2f)
                    ) {
                        Text(
                            text = "İndirildi",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)
                    ) {
                        Text(
                            text = item.qualityLabel,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    if (item.year.isNotBlank()) {
                        Text(
                            text = item.year,
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            IconButton(
                onClick = onDelete,
                modifier = Modifier.tvFocusHighlight(shape = CircleShape)
            ) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "Sil",
                    tint = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

@Composable
fun FalconBottomBar(
    activeBottomTab: BottomNavTab,
    onTabSelected: (BottomNavTab) -> Unit,
    isMyListView: Boolean,
    isTv: Boolean,
    onFocusActiveMiddleContent: () -> Boolean
) {
    val strings = LocalFalconStrings.current
    val navItems = remember(strings) {
        listOf(
            FalconRailNavItemSpec(BottomNavTab.HOME, strings.home, Icons.Rounded.Home, Icons.Outlined.Home),
            FalconRailNavItemSpec(BottomNavTab.DISCOVER, strings.navDiscover, Icons.Rounded.Explore, Icons.Outlined.Explore),
            FalconRailNavItemSpec(BottomNavTab.LIVE_TV, strings.navLiveTv, Icons.Rounded.Tv, Icons.Outlined.Tv),
            FalconRailNavItemSpec(BottomNavTab.MY_LIST, strings.myList, Icons.Rounded.Bookmark, Icons.Outlined.BookmarkBorder),
            FalconRailNavItemSpec(BottomNavTab.SETTINGS, strings.settings, Icons.Rounded.Settings, Icons.Outlined.Settings)
        )
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .tvSafeOverscanPadding(isTv, horizontal = 16.dp, vertical = 4.dp)
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .onPreviewKeyEvent { ev ->
                if (isTv && ev.type == KeyEventType.KeyDown && ev.key == Key.DirectionUp) {
                    onFocusActiveMiddleContent()
                } else {
                    false
                }
            }
    ) {
        val bottomBarAccentPrimary = MaterialTheme.colorScheme.primary
        val bottomBarAccentSecondary = GlassTheme.AccentPurple
        GlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .drawBehind {
                    drawLine(
                        brush = Brush.horizontalGradient(
                            colors = listOf(
                                Color.Transparent,
                                bottomBarAccentPrimary.copy(alpha = 0.48f),
                                Color.White.copy(alpha = 0.25f),
                                bottomBarAccentSecondary.copy(alpha = 0.42f),
                                Color.Transparent
                            )
                        ),
                        start = Offset(24.dp.toPx(), 0.75.dp.toPx()),
                        end = Offset(size.width - 24.dp.toPx(), 0.75.dp.toPx()),
                        strokeWidth = 1.dp.toPx()
                    )
                }
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                navItems.forEach { spec ->
                    val isSelected = when (spec.tab) {
                        BottomNavTab.MY_LIST -> isMyListView
                        BottomNavTab.DISCOVER -> !isMyListView && (
                            activeBottomTab == BottomNavTab.DISCOVER ||
                                activeBottomTab == BottomNavTab.MOVIES ||
                                activeBottomTab == BottomNavTab.SERIES ||
                                activeBottomTab == BottomNavTab.PLATFORMS
                            )
                        else -> !isMyListView && activeBottomTab == spec.tab
                    }

                    val iconTint by animateColorAsState(
                        targetValue = if (isSelected) bottomBarAccentPrimary else GlassTheme.TextSecondary,
                        animationSpec = tween(200),
                        label = "bottomIconTint_${spec.tab.name}"
                    )
                    val labelColor by animateColorAsState(
                        targetValue = if (isSelected) bottomBarAccentPrimary else GlassTheme.TextSecondary,
                        animationSpec = tween(200),
                        label = "bottomLabelColor_${spec.tab.name}"
                    )
                    val activePillBrush = Brush.verticalGradient(
                        colors = listOf(
                            bottomBarAccentPrimary.copy(alpha = 0.20f),
                            bottomBarAccentSecondary.copy(alpha = 0.10f)
                        )
                    )

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(56.dp)
                            .tvFocusHighlight(
                                shape = RoundedCornerShape(14.dp),
                                borderColor = bottomBarAccentPrimary,
                                glowColor = bottomBarAccentPrimary
                            )
                            .clip(RoundedCornerShape(14.dp))
                            .then(
                                if (isSelected) {
                                    Modifier
                                        .background(activePillBrush)
                                        .border(
                                            width = 0.85.dp,
                                            brush = Brush.linearGradient(
                                                colors = listOf(
                                                    bottomBarAccentPrimary.copy(alpha = 0.65f),
                                                    bottomBarAccentSecondary.copy(alpha = 0.35f)
                                                )
                                            ),
                                            shape = RoundedCornerShape(14.dp)
                                        )
                                } else {
                                    Modifier
                                }
                            )
                            .clickable { onTabSelected(spec.tab) },
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier.padding(horizontal = 2.dp)
                        ) {
                            Icon(
                                imageVector = if (isSelected) spec.roundedIcon else spec.outlinedIcon,
                                contentDescription = spec.label,
                                tint = iconTint,
                                modifier = Modifier.size(21.dp)
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = spec.label,
                                fontSize = 10.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = labelColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Box(
                                modifier = Modifier
                                    .size(if (isSelected) 4.5.dp else 0.dp)
                                    .clip(CircleShape)
                                    .background(bottomBarAccentPrimary)
                            )
                        }
                    }
                }
            }
        }
    }
}

private data class FalconRailNavItemSpec(
    val tab: BottomNavTab,
    val label: String,
    val roundedIcon: ImageVector,
    val outlinedIcon: ImageVector
)

@Composable
private fun FalconSideRailItem(
    label: String,
    roundedIcon: ImageVector,
    outlinedIcon: ImageVector,
    isSelected: Boolean,
    isRailFocused: Boolean,
    focusRequester: FocusRequester? = null,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var isItemFocused by remember { mutableStateOf(false) }
    val isActive = isSelected || isItemFocused

    // İkon boyut yaylanma animasyonu (1.0f -> 1.12f)
    val iconScale by animateFloatAsState(
        targetValue = if (isActive) 1.12f else 1.0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "railIconScale"
    )

    // Yumuşak renk geçişleri (tema vurgu rengine dinamik bağlı)
    val railAccent = MaterialTheme.colorScheme.primary
    val railAccentContainer = MaterialTheme.colorScheme.primaryContainer
    val iconTint by animateColorAsState(
        targetValue = when {
            isItemFocused -> railAccent
            isSelected -> railAccent
            else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f)
        },
        animationSpec = tween(durationMillis = 200),
        label = "railIconTint"
    )

    val textColor by animateColorAsState(
        targetValue = when {
            isItemFocused -> MaterialTheme.colorScheme.onSurface
            isSelected -> railAccent
            else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
        },
        animationSpec = tween(durationMillis = 200),
        label = "railTextColor"
    )

    // Tema vurgu degrade cam efekti (Brush.horizontalGradient)
    val backgroundBrush = when {
        isItemFocused -> Brush.horizontalGradient(
            colors = listOf(
                railAccent.copy(alpha = 0.35f),
                railAccentContainer.copy(alpha = 0.20f),
                Color.Transparent
            )
        )
        isSelected -> Brush.horizontalGradient(
            colors = listOf(
                railAccent.copy(alpha = 0.22f),
                railAccentContainer.copy(alpha = 0.10f),
                Color.Transparent
            )
        )
        else -> Brush.horizontalGradient(
            colors = listOf(Color.Transparent, Color.Transparent)
        )
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(56.dp)
            .then(
                if (focusRequester != null) Modifier.focusRequester(focusRequester)
                else Modifier
            )
            .onFocusChanged { isItemFocused = it.isFocused }
            .tvFocusHighlight(shape = RoundedCornerShape(16.dp), scaleFactor = 1.03f)
            .clip(RoundedCornerShape(16.dp))
            .background(backgroundBrush)
            .clickable { onClick() },
        contentAlignment = Alignment.CenterStart
    ) {
        // Sol kenarda dikey parlayan vurgu çubuğu
        AnimatedVisibility(
            visible = isActive,
            enter = fadeIn(tween(200)) + expandHorizontally(expandFrom = Alignment.Start),
            exit = fadeOut(tween(150)) + shrinkHorizontally(shrinkTowards = Alignment.Start),
            modifier = Modifier.align(Alignment.CenterStart)
        ) {
            Box(
                modifier = Modifier
                    .padding(start = 2.dp)
                    .width(3.dp)
                    .height(24.dp)
                    .clip(CircleShape)
                    .background(railAccent)
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 16.dp)
        ) {
            Icon(
                imageVector = if (isActive) roundedIcon else outlinedIcon,
                contentDescription = label,
                tint = iconTint,
                modifier = Modifier
                    .size(24.dp)
                    .graphicsLayer {
                        scaleX = iconScale
                        scaleY = iconScale
                    }
            )
            // Menü genişlerken metinlerin yumuşak fadeIn + expandHorizontally ile gelmesi
            AnimatedVisibility(
                visible = isRailFocused,
                enter = fadeIn(tween(250)) + expandHorizontally(expandFrom = Alignment.Start),
                exit = fadeOut(tween(150)) + shrinkHorizontally(shrinkTowards = Alignment.Start)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Spacer(modifier = Modifier.width(16.dp))
                    Text(
                        text = label,
                        fontSize = 14.sp,
                        fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                        color = textColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
fun FalconSideRail(
    activeBottomTab: BottomNavTab,
    onTabSelected: (BottomNavTab) -> Unit,
    onSearchClicked: () -> Unit,
    activeProfile: UserProfile? = null,
    onOpenProfileDialog: () -> Unit = {},
    isMyListView: Boolean,
    isTv: Boolean,
    activeTabFocusRequester: FocusRequester,
    onMoveRightToContent: () -> Boolean,
    showVoiceButton: Boolean = false,
    onVoiceClicked: () -> Unit = {}
) {
    val strings = LocalFalconStrings.current
    val primaryNavItems = remember(strings) {
        listOf(
            FalconRailNavItemSpec(BottomNavTab.HOME, strings.home, Icons.Rounded.Home, Icons.Outlined.Home),
            FalconRailNavItemSpec(BottomNavTab.DISCOVER, strings.navDiscover, Icons.Rounded.Explore, Icons.Outlined.Explore),
            FalconRailNavItemSpec(BottomNavTab.LIVE_TV, strings.navLiveTv, Icons.Rounded.Tv, Icons.Outlined.Tv),
            FalconRailNavItemSpec(BottomNavTab.MY_LIST, strings.myList, Icons.Rounded.Bookmark, Icons.Outlined.BookmarkBorder)
        )
    }
    val isSettingsSelected = !isMyListView && activeBottomTab == BottomNavTab.SETTINGS

    var isRailFocused by remember { mutableStateOf(false) }
    val expandedWidth by animateDpAsState(
        targetValue = if (isRailFocused) 200.dp else 64.dp,
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "railWidth"
    )
    val railBorderColor = GlassTheme.BorderNormal

    Column(
        modifier = Modifier
            .fillMaxHeight()
            .width(expandedWidth)
            .background(GlassTheme.GlassSurface)
            .drawBehind {
                drawLine(
                    color = railBorderColor,
                    start = Offset(size.width, 0f),
                    end = Offset(size.width, size.height),
                    strokeWidth = 1.dp.toPx()
                )
            }
            .tvSafeOverscanPadding(isTv, horizontal = 4.dp, vertical = 12.dp)
            .onPreviewKeyEvent { ev ->
                if (ev.type == KeyEventType.KeyDown && ev.key == Key.DirectionRight) {
                    onMoveRightToContent()
                } else {
                    false
                }
            }
            .onFocusChanged { isRailFocused = it.hasFocus }
            .padding(horizontal = 4.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (activeProfile != null) {
            var isProfileFocused by remember { mutableStateOf(false) }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .tvFocusHighlight(shape = RoundedCornerShape(16.dp), scaleFactor = 1.03f, isTv = isTv)
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        if (isProfileFocused) MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
                        else Color.Transparent
                    )
                    .onFocusChanged {
                        isProfileFocused = it.isFocused
                        if (it.hasFocus) isRailFocused = true
                    }
                    .clickable { onOpenProfileDialog() }
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(contentAlignment = Alignment.BottomCenter) {
                    ProfileAvatarView(profile = activeProfile, size = 34.dp, showBorder = true)
                    if (activeProfile.isKids && expandedWidth <= 120.dp) {
                        Box(
                            modifier = Modifier
                                .offset(y = 4.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(Color(0xFF10B981))
                                .padding(horizontal = 3.dp, vertical = 1.dp)
                        ) {
                            Text(
                                text = "Çocuk",
                                fontSize = 7.sp,
                                fontWeight = FontWeight.Black,
                                color = Color.White,
                                maxLines = 1
                            )
                        }
                    }
                }
                AnimatedVisibility(
                    visible = expandedWidth > 120.dp,
                    enter = fadeIn(tween(250)),
                    exit = fadeOut(tween(150))
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(start = 10.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f, fill = false)) {
                            Text(
                                text = activeProfile.name,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (activeProfile.isKids) {
                                KidsProfileIndicatorBadge(compact = true)
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
        }

        // Üst ana sekmeler (küçük yatay ekranlarda taşmayı önlemek için bağımsız kaydırılabilir)
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (isTv) {
                // TV için Arama Butonu
                var isSearchFocused by remember { mutableStateOf(false) }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .tvFocusHighlight(shape = RoundedCornerShape(24.dp), scaleFactor = 1.03f, isTv = isTv)
                        .clip(RoundedCornerShape(24.dp))
                        .background(
                            if (isSearchFocused) GlassTheme.AccentCyan.copy(alpha = 0.2f)
                            else Color.Transparent
                        )
                        .onFocusChanged { 
                            isSearchFocused = it.isFocused
                            isRailFocused = it.isFocused
                        }
                        .clickable { onSearchClicked() },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Start
                ) {
                    Spacer(modifier = Modifier.width(16.dp))
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = "Ara",
                        tint = if (isSearchFocused) GlassTheme.AccentCyan else GlassTheme.TextSecondary
                    )
                    Spacer(modifier = Modifier.width(16.dp))
                    AnimatedVisibility(
                        visible = expandedWidth > 120.dp,
                        enter = fadeIn(tween(250)),
                        exit = fadeOut(tween(150))
                    ) {
                        Text(
                            text = "Ara",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = if (isSearchFocused) GlassTheme.AccentCyan else GlassTheme.TextSecondary,
                            maxLines = 1
                        )
                    }
                }
                if (showVoiceButton) {
                    var isVoiceFocused by remember { mutableStateOf(false) }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .tvFocusHighlight(shape = RoundedCornerShape(24.dp), scaleFactor = 1.03f, isTv = isTv)
                            .clip(RoundedCornerShape(24.dp))
                            .background(
                                if (isVoiceFocused) GlassTheme.AccentCyan.copy(alpha = 0.2f)
                                else Color.Transparent
                            )
                            .onFocusChanged {
                                isVoiceFocused = it.isFocused
                                isRailFocused = it.isFocused
                            }
                            .clickable { onVoiceClicked() },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Start
                    ) {
                        Spacer(modifier = Modifier.width(16.dp))
                        Icon(
                            imageVector = Icons.Default.Mic,
                            contentDescription = "Sesli Asistan",
                            tint = if (isVoiceFocused) GlassTheme.AccentCyan else GlassTheme.TextSecondary
                        )
                        Spacer(modifier = Modifier.width(16.dp))
                        AnimatedVisibility(
                            visible = expandedWidth > 120.dp,
                            enter = fadeIn(tween(250)),
                            exit = fadeOut(tween(150))
                        ) {
                            Text(
                                text = "Sesli Asistan",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = if (isVoiceFocused) GlassTheme.AccentCyan else GlassTheme.TextSecondary,
                                maxLines = 1
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
            
            primaryNavItems.forEach { navItem ->
                val isSelected = when (navItem.tab) {
                    BottomNavTab.MY_LIST -> isMyListView
                    BottomNavTab.DISCOVER -> !isMyListView && (
                        activeBottomTab == BottomNavTab.DISCOVER ||
                            activeBottomTab == BottomNavTab.MOVIES ||
                            activeBottomTab == BottomNavTab.SERIES ||
                            activeBottomTab == BottomNavTab.PLATFORMS
                        )
                    else -> !isMyListView && activeBottomTab == navItem.tab
                }
                val attachActiveRequester = isSelected
                FalconSideRailItem(
                    label = navItem.label,
                    roundedIcon = navItem.roundedIcon,
                    outlinedIcon = navItem.outlinedIcon,
                    isSelected = isSelected,
                    isRailFocused = isRailFocused,
                    focusRequester = if (attachActiveRequester) activeTabFocusRequester else null,
                    onClick = { onTabSelected(navItem.tab) }
                )
            }
        }

        // Alt sabit Ayarlar (Çark) sekmesi
        HorizontalDivider(
            color = Color.White.copy(alpha = 0.08f),
            modifier = Modifier
                .fillMaxWidth(0.65f)
                .padding(vertical = 8.dp)
        )
        FalconSideRailItem(
            label = strings.settings,
            roundedIcon = Icons.Rounded.Settings,
            outlinedIcon = Icons.Outlined.Settings,
            isSelected = isSettingsSelected,
            isRailFocused = isRailFocused,
            focusRequester = if (isSettingsSelected) activeTabFocusRequester else null,
            onClick = { onTabSelected(BottomNavTab.SETTINGS) }
        )
    }
}

/**
 * Arama kutusunun hemen üstünde (en tepede) görünen, Falcon TV mor vurgu renginde (#8B5CF6)
 * nefes alan çerçeveli koyu buzlu cam yeni bölüm bildirim şeridi.
 * Açılışta D-Pad odağını asla çalmaz; görünürken tıklanırsa veya TV'de odaklanıp OK basılırsa
 * doğrudan ilgili dizinin detay ekranını açar.
 */
@Composable
private fun FalconNewEpisodeTopBanner(
    visible: Boolean,
    episodes: List<UnseenNewEpisode>,
    isTv: Boolean,
    bannerFocusRequester: FocusRequester,
    onFocusChanged: (Boolean) -> Unit,
    onBannerClick: (UnseenNewEpisode) -> Unit,
    onMoveDownToSearchBar: () -> Boolean,
    onMoveLeftToSideRail: (() -> Boolean)? = null
) {
    val lead = episodes.firstOrNull()
    val extraBadge = EpisodeTrackingHelper.formatBannerMoreBadge(episodes.size)

    AnimatedVisibility(
        visible = visible && lead != null,
        enter = slideInVertically(
            initialOffsetY = { fullHeight -> -fullHeight },
            animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing)
        ) + fadeIn(animationSpec = tween(durationMillis = 280)),
        exit = shrinkVertically(
            shrinkTowards = Alignment.Top,
            animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing)
        ) + fadeOut(animationSpec = tween(durationMillis = 220))
    ) {
        if (lead != null) {
            val accentPurple = MaterialTheme.colorScheme.primary
            val accentSoftText = MaterialTheme.colorScheme.onPrimaryContainer
            val pulseTransition = rememberInfiniteTransition(label = "newEpisodeBannerPulse")
            val borderPulseAlpha by pulseTransition.animateFloat(
                initialValue = 0.36f,
                targetValue = 0.98f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 1_150, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "borderPulseAlpha"
            )
            val iconGlowAlpha by pulseTransition.animateFloat(
                initialValue = 0.45f,
                targetValue = 1.0f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 900, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "iconGlowAlpha"
            )
            val iconPulseScale by pulseTransition.animateFloat(
                initialValue = 0.94f,
                targetValue = 1.10f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 900, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "iconPulseScale"
            )

            var isFocused by remember { mutableStateOf(false) }
            val bannerShape = RoundedCornerShape(14.dp)

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .tvSafeOverscanPadding(isTv = isTv, horizontal = 12.dp, vertical = 2.dp)
                    .padding(start = 14.dp, end = 14.dp, top = 6.dp, bottom = 2.dp)
            ) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(bannerFocusRequester)
                        .tvFocusHighlight(shape = bannerShape, scaleFactor = 1.01f, isTv = isTv)
                        .clip(bannerShape)
                        .onFocusChanged { state ->
                            isFocused = state.isFocused
                            onFocusChanged(state.isFocused)
                        }
                        .onPreviewKeyEvent { keyEvent ->
                            if (keyEvent.type == KeyEventType.KeyDown) {
                                when (keyEvent.key) {
                                    Key.DirectionDown -> onMoveDownToSearchBar()
                                    Key.DirectionLeft -> onMoveLeftToSideRail?.invoke() ?: false
                                    else -> false
                                }
                            } else {
                                false
                            }
                        }
                        .clickable { onBannerClick(lead) },
                    shape = bannerShape,
                    color = Color.Transparent,
                    border = BorderStroke(
                        width = 1.2.dp,
                        color = accentPurple.copy(alpha = if (isFocused) 0.5f else borderPulseAlpha)
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        Color(0xEB151226),
                                        Color(0xE622173B),
                                        Color(0xEB131222)
                                    )
                                )
                            )
                            .drawBehind {
                                drawRect(
                                    brush = Brush.horizontalGradient(
                                        colors = listOf(
                                            accentPurple.copy(alpha = 0.16f * borderPulseAlpha),
                                            Color.Transparent,
                                            accentPurple.copy(alpha = 0.12f * borderPulseAlpha)
                                        )
                                    )
                                )
                            }
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .scale(iconPulseScale)
                                .clip(CircleShape)
                                .background(accentPurple.copy(alpha = 0.24f * iconGlowAlpha))
                                .border(
                                    width = 1.dp,
                                    color = accentPurple.copy(alpha = 0.72f * iconGlowAlpha),
                                    shape = CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.NotificationsActive,
                                contentDescription = "Yeni bölüm bildirimi",
                                tint = accentSoftText.copy(alpha = iconGlowAlpha),
                                modifier = Modifier.size(16.dp)
                            )
                        }

                        Text(
                            text = "✨ ${EpisodeTrackingHelper.formatBannerPrimaryText(lead)}",
                            color = MaterialTheme.colorScheme.onSurface,
                            fontSize = if (isTv) 14.sp else 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )

                        if (extraBadge != null) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(accentPurple.copy(alpha = 0.28f))
                                    .border(
                                        width = 1.dp,
                                        color = accentPurple.copy(alpha = 0.7f),
                                        shape = RoundedCornerShape(999.dp)
                                    )
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            ) {
                                Text(
                                    text = extraBadge,
                                    color = accentSoftText,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                            }
                        }

                        Icon(
                            imageVector = Icons.Default.ChevronRight,
                            contentDescription = null,
                            tint = accentPurple,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

