package com.example.falcontv.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ClosedCaption
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.HighQuality
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Mail
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
import com.example.falcontv.BuildConfig
import com.example.falcontv.R
import com.example.falcontv.data.model.AccountAuthMethod
import com.example.falcontv.data.model.AccountSheetTab
import com.example.falcontv.data.model.AppLanguage
import com.example.falcontv.data.model.AppOrientationMode
import com.example.falcontv.data.model.AppThemeMode
import com.example.falcontv.data.model.AudioLanguagePreference
import com.example.falcontv.data.model.BottomNavTab
import com.example.falcontv.data.model.ContentItem
import com.example.falcontv.data.model.DiscoveryCatalogs
import com.example.falcontv.data.model.DownloadedItem
import com.example.falcontv.data.model.HiddenContentHelper
import com.example.falcontv.data.model.MyListSection
import com.example.falcontv.data.model.SiteProvider
import com.example.falcontv.data.model.SourceSelectionMode
import com.example.falcontv.data.model.SubtitleLanguagePreference
import com.example.falcontv.data.model.SubtitleStyleDefaults
import com.example.falcontv.data.model.VideoQualityPreference
import com.example.falcontv.data.model.WatchProgress
import com.example.falcontv.data.model.WatchProgressHelper
import com.example.falcontv.data.scraper.ProviderContentMatcher
import com.example.falcontv.data.update.AppUpdateState
import com.example.falcontv.ui.theme.LocalFalconStrings
import com.example.falcontv.ui.viewmodel.CatalogUiState
import com.example.falcontv.ui.viewmodel.MainViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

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
    menuKeyToggleCount: Int = 0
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
    val pairedDevices by viewModel.pairedDevices.collectAsState()
    val playbackSettings by viewModel.playbackSettings.collectAsState()
    val appSettings by viewModel.appSettings.collectAsState()
    val activeBottomTab by viewModel.activeBottomTab.collectAsState()
    val selectedMovieGenreId by viewModel.selectedMovieGenreId.collectAsState()
    val movieFilterState by viewModel.movieFilterState.collectAsState()
    val movieGenreState by viewModel.movieGenreState.collectAsState()
    val selectedSeriesGenreId by viewModel.selectedSeriesGenreId.collectAsState()
    val seriesFilterState by viewModel.seriesFilterState.collectAsState()
    val seriesGenreState by viewModel.seriesGenreState.collectAsState()
    val liveTvCategories by viewModel.liveTvCategories.collectAsState()
    val selectedLiveTvCategory by viewModel.selectedLiveTvCategory.collectAsState()
    val liveTvChannels by viewModel.liveTvChannels.collectAsState()
    val userM3uPlaylists by viewModel.userM3uPlaylists.collectAsState()
    val isLoadingM3uPlaylist by viewModel.isLoadingM3uPlaylist.collectAsState()
    val excludedM3uCount by viewModel.excludedM3uCount.collectAsState()
    val selectedPlatformCategory by viewModel.selectedPlatformCategory.collectAsState()
    val orderedPlatforms by viewModel.orderedPlatforms.collectAsState()
    val selectedPlatform by viewModel.selectedPlatform.collectAsState()
    val platformContentState by viewModel.platformContentState.collectAsState()
    val heroBannerItems by viewModel.heroBannerItems.collectAsState()
    val homeFeaturedMovies by viewModel.homeFeaturedMovies.collectAsState()
    val homeFeaturedSeries by viewModel.homeFeaturedSeries.collectAsState()
    val homeSelectedPlatform by viewModel.homeSelectedPlatform.collectAsState()
    val homePlatformItems by viewModel.homePlatformItems.collectAsState()
    val isHomePlatformLoading by viewModel.isHomePlatformLoading.collectAsState()

    val visibleSavedItems = remember(savedItems, hiddenItems) {
        HiddenContentHelper.filterVisibleItems(savedItems, hiddenItems)
    }
    val visibleFavoriteItems = remember(favoriteItems, hiddenItems) {
        HiddenContentHelper.filterVisibleItems(favoriteItems, hiddenItems)
    }
    val visibleContinueWatchingItems = remember(continueWatchingItems, hiddenItems) {
        HiddenContentHelper.filterVisibleContinueWatching(continueWatchingItems, hiddenItems)
    }
    val visibleHeroBannerItems = remember(heroBannerItems, hiddenItems) {
        HiddenContentHelper.filterVisibleHeroes(heroBannerItems, hiddenItems)
    }
    val visibleHomeFeaturedMovies = remember(homeFeaturedMovies, hiddenItems) {
        HiddenContentHelper.filterVisibleItems(homeFeaturedMovies, hiddenItems)
    }
    val visibleHomeFeaturedSeries = remember(homeFeaturedSeries, hiddenItems) {
        HiddenContentHelper.filterVisibleItems(homeFeaturedSeries, hiddenItems)
    }
    val visibleHomePlatformItems = remember(homePlatformItems, hiddenItems) {
        HiddenContentHelper.filterVisibleItems(homePlatformItems, hiddenItems)
    }
    val visibleMovieGenreState = remember(movieGenreState, hiddenItems) {
        when (val st = movieGenreState) {
            is CatalogUiState.Success -> CatalogUiState.Success(
                HiddenContentHelper.filterVisibleItems(st.items, hiddenItems)
            )
            else -> st
        }
    }
    val visibleSeriesGenreState = remember(seriesGenreState, hiddenItems) {
        when (val st = seriesGenreState) {
            is CatalogUiState.Success -> CatalogUiState.Success(
                HiddenContentHelper.filterVisibleItems(st.items, hiddenItems)
            )
            else -> st
        }
    }
    val visiblePlatformContentState = remember(platformContentState, hiddenItems) {
        when (val st = platformContentState) {
            is CatalogUiState.Success -> CatalogUiState.Success(
                HiddenContentHelper.filterVisibleItems(st.items, hiddenItems)
            )
            else -> st
        }
    }
    val visibleCatalogState = remember(catalogState, hiddenItems) {
        when (val st = catalogState) {
            is CatalogUiState.Success -> CatalogUiState.Success(
                HiddenContentHelper.filterVisibleItems(st.items, hiddenItems)
            )
            else -> st
        }
    }
    
    val visibleForYouState = remember(forYouState, hiddenItems) {
        when (val st = forYouState) {
            is CatalogUiState.Success -> CatalogUiState.Success(
                HiddenContentHelper.filterVisibleItems(st.items, hiddenItems)
            )
            else -> st
        }
    }

    val isMyListView = activeMainTab == "Listem" || selectedCategory == "❤️ Listem"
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

    var expandedDrawerSection by remember { mutableStateOf<String?>(null) }

    val context = LocalContext.current
    val isTv = remember(context) { isTelevisionDevice(context) }
    val configuration = androidx.compose.ui.platform.LocalConfiguration.current
    val useSideRail = isTv || configuration.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current
    val drawerFirstItemFocusRequester = remember { FocusRequester() }
    val menuButtonFocusRequester = remember { FocusRequester() }
    val activeContentFocusRequester = remember { FocusRequester() }
    val myListCategoryFocusRequester = remember { FocusRequester() }
    val myListPosterFocusRequester = remember { FocusRequester() }
    val bottomNavFocusRequester = remember { FocusRequester() }
    var lastFocusedContentRequester by remember { mutableStateOf<FocusRequester?>(null) }
    var restoreTabContentFocusTop by remember { mutableStateOf<(() -> Boolean)?>(null) }
    var restoreTabContentFocus by remember { mutableStateOf<(() -> Boolean)?>(null) }
    var isMenuButtonFocused by remember { mutableStateOf(false) }
    var isSearchFieldFocused by remember { mutableStateOf(false) }
    var wasDrawerOpen by remember { mutableStateOf(false) }

    fun focusTopContent(): Boolean {
        if (isMyListView) {
            if (activeContentFocusRequester.safeRequestFocus()) return true
            if (myListCategoryFocusRequester.safeRequestFocus()) return true
            if (myListPosterFocusRequester.safeRequestFocus()) return true
        }
        if (restoreTabContentFocusTop?.invoke() == true) return true
        if (activeContentFocusRequester.safeRequestFocus()) return true
        return focusManager.moveFocus(FocusDirection.Down)
    }

    fun focusActiveMiddleContent(): Boolean {
        if (lastFocusedContentRequester != null && lastFocusedContentRequester!!.safeRequestFocus()) return true
        if (isMyListView) {
            if (myListPosterFocusRequester.safeRequestFocus()) return true
            if (myListCategoryFocusRequester.safeRequestFocus()) return true
        }
        if (restoreTabContentFocus?.invoke() == true) return true
        if (activeContentFocusRequester.safeRequestFocus()) return true
        return focusManager.moveFocus(FocusDirection.Up)
    }

    LaunchedEffect(activeBottomTab, isMyListView, searchQuery) {
        lastFocusedContentRequester = null
    }

    // TV'de ilk açılışta veya alt sekme değiştiğinde odağı otomatik olarak orta içeriğe ver
    LaunchedEffect(activeBottomTab, isMyListView, isTv) {
        if (isTv && !drawerState.isOpen) {
            repeat(6) { attempt ->
                delay(if (attempt == 0) 90L else 60L)
                if (activeContentFocusRequester.safeRequestFocus()) return@LaunchedEffect
            }
        }
    }

    // Kumandanın Menü tuşuna (KEYCODE_MENU) basıldığında sol menüyü aç / kapat
    LaunchedEffect(menuKeyToggleCount) {
        if (menuKeyToggleCount > 0) {
            if (drawerState.isOpen) {
                drawerState.close()
            } else {
                drawerState.open()
            }
        }
    }

    // Sol menü açılınca kumanda odağını menü içine al, kapanınca orta içeriğe (veya menü tuşuna) döndür
    LaunchedEffect(drawerState.currentValue, drawerState.isAnimationRunning) {
        if (drawerState.isOpen && !drawerState.isAnimationRunning) {
            wasDrawerOpen = true
            delay(80)
            runCatching { drawerFirstItemFocusRequester.requestFocus() }
        } else if (!drawerState.isOpen && !drawerState.isAnimationRunning && wasDrawerOpen) {
            wasDrawerOpen = false
            delay(100)
            if (!activeContentFocusRequester.safeRequestFocus()) {
                runCatching { menuButtonFocusRequester.requestFocus() }
            }
        }
    }

    BackHandler(enabled = drawerState.isOpen) {
        scope.launch { drawerState.close() }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(
                drawerContainerColor = MaterialTheme.colorScheme.background,
                modifier = Modifier
                    .width(304.dp)
                    .focusProperties { canFocus = drawerState.isOpen }
                    .onPreviewKeyEvent { keyEvent ->
                        if (drawerState.isOpen && keyEvent.type == KeyEventType.KeyDown) {
                            when (keyEvent.key) {
                                Key.DirectionRight -> {
                                    scope.launch { drawerState.close() }
                                    true
                                }
                                else -> false
                            }
                        } else {
                            false
                        }
                    }
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState())
                        .padding(vertical = 20.dp, horizontal = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // App Logo / Brand Header Box
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.ic_launcher_foreground),
                                contentDescription = "Falcon TV Logo",
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(10.dp))
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.primary
                                    ) {
                                        Text(
                                            text = "FALCON",
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                            fontWeight = FontWeight.Black,
                                            color = Color.White,
                                            fontSize = 10.sp,
                                            letterSpacing = 1.sp
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "TV",
                                        fontWeight = FontWeight.ExtraBold,
                                        color = MaterialTheme.colorScheme.onBackground,
                                        fontSize = 16.sp
                                    )
                                }
                                Text(
                                    text = if (userAccount.isSignedIn) userAccount.displayName else strings.signedOut,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    // Ana Sayfa Kutucuğu
                    val isHomeSelected = activeMainTab == "Tümü" && activeBottomTab == BottomNavTab.HOME
                    var isHomeItemFocused by remember { mutableStateOf(false) }
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = when {
                            isHomeItemFocused -> MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)
                            isHomeSelected -> MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                            else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f)
                        },
                        border = BorderStroke(
                            width = if (isHomeItemFocused) 2.5.dp else 1.dp,
                            color = when {
                                isHomeItemFocused -> Color.White
                                isHomeSelected -> MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                                else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)
                            }
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .scale(if (isHomeItemFocused) 1.02f else 1f)
                            .clip(RoundedCornerShape(16.dp))
                            .focusRequester(drawerFirstItemFocusRequester)
                            .onFocusChanged { isHomeItemFocused = it.isFocused }
                            .clickable {
                                viewModel.selectBottomTab(BottomNavTab.HOME)
                                scope.launch { drawerState.close() }
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Home,
                                    contentDescription = strings.home,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = strings.home,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (isHomeSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    // 1. HESAP KUTUCUĞU
                    DrawerSectionCard(
                        icon = Icons.Default.AccountCircle,
                        title = strings.account,
                        trailingText = if (userAccount.isSignedIn) userAccount.displayName.take(12) else strings.signedOut,
                        expanded = expandedDrawerSection == "account",
                        onToggle = {
                            expandedDrawerSection = if (expandedDrawerSection == "account") null else "account"
                        }
                    ) {
                        DrawerSubItem(
                            icon = Icons.Default.Mail,
                            title = strings.signInWithEmail,
                            trailingText = if (userAccount.authMethod == AccountAuthMethod.EMAIL && userAccount.isSignedIn) "Bağlı" else null,
                            onClick = {
                                scope.launch { drawerState.close() }
                                viewModel.showAccountDialog(AccountSheetTab.EMAIL)
                            }
                        )
                        DrawerSubItem(
                            icon = Icons.Default.QrCode2,
                            title = strings.signInWithPairingCode,
                            trailingText = if (userAccount.authMethod == AccountAuthMethod.PAIRING_CODE && userAccount.isSignedIn) userAccount.pairingCode else null,
                            onClick = {
                                scope.launch { drawerState.close() }
                                viewModel.showAccountDialog(AccountSheetTab.PAIRING_CODE)
                            }
                        )
                        DrawerSubItem(
                            icon = Icons.Default.Devices,
                            title = strings.pairedDevices,
                            trailingText = "${pairedDevices.size}",
                            onClick = {
                                scope.launch { drawerState.close() }
                                viewModel.showAccountDialog(AccountSheetTab.PAIRED_DEVICES)
                            }
                        )
                        if (pairedDevices.isNotEmpty()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 16.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                pairedDevices.forEach { device ->
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.28f)),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable {
                                                scope.launch { drawerState.close() }
                                                viewModel.showAccountDialog(AccountSheetTab.PAIRED_DEVICES)
                                            }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = if (device.deviceType.contains("TV", ignoreCase = true)) {
                                                    Icons.Default.Tv
                                                } else {
                                                    Icons.Default.PhoneAndroid
                                                },
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(15.dp)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = device.name,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                            if (device.isCurrentDevice) {
                                                Text(
                                                    text = "Bu Cihaz",
                                                    fontSize = 9.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        if (userAccount.isSignedIn) {
                            DrawerSubItem(
                                icon = Icons.AutoMirrored.Filled.Logout,
                                title = strings.signOut,
                                trailingText = userAccount.displayName.take(12).ifBlank { null },
                                onClick = {
                                    viewModel.signOutAccount()
                                    scope.launch { drawerState.close() }
                                }
                            )
                        }
                    }

                    // 2. LİSTEM KUTUCUĞU
                    DrawerSectionCard(
                        icon = Icons.Default.Bookmark,
                        title = strings.myList,
                        trailingText = "${visibleSavedItems.size + visibleFavoriteItems.size + downloadedItems.size}",
                        expanded = expandedDrawerSection == "my_list",
                        onToggle = {
                            expandedDrawerSection = if (expandedDrawerSection == "my_list") null else "my_list"
                        }
                    ) {
                        DrawerSubItem(
                            icon = Icons.Default.BookmarkBorder,
                            title = strings.savedItems,
                            selected = activeMainTab == "Listem" && activeMyListSection == MyListSection.SAVED,
                            trailingText = if (visibleSavedItems.isNotEmpty()) "${visibleSavedItems.size}" else null,
                            onClick = {
                                viewModel.openMyListSection(MyListSection.SAVED)
                                scope.launch { drawerState.close() }
                            }
                        )
                        DrawerSubItem(
                            icon = Icons.Default.FavoriteBorder,
                            title = strings.favorites,
                            selected = activeMainTab == "Listem" && activeMyListSection == MyListSection.FAVORITES,
                            trailingText = if (visibleFavoriteItems.isNotEmpty()) "${visibleFavoriteItems.size}" else null,
                            onClick = {
                                viewModel.openMyListSection(MyListSection.FAVORITES)
                                scope.launch { drawerState.close() }
                            }
                        )
                        DrawerSubItem(
                            icon = Icons.Default.FileDownload,
                            title = strings.downloads,
                            selected = activeMainTab == "Listem" && activeMyListSection == MyListSection.DOWNLOADS,
                            trailingText = if (downloadedItems.isNotEmpty()) "${downloadedItems.size}" else null,
                            onClick = {
                                viewModel.openMyListSection(MyListSection.DOWNLOADS)
                                scope.launch { drawerState.close() }
                            }
                        )
                        DrawerSubItem(
                            icon = Icons.Default.VisibilityOff,
                            title = strings.hiddenItems,
                            selected = activeMainTab == "Listem" && activeMyListSection == MyListSection.HIDDEN,
                            trailingText = if (hiddenItems.isNotEmpty()) "${hiddenItems.size}" else null,
                            onClick = {
                                viewModel.openMyListSection(MyListSection.HIDDEN)
                                scope.launch { drawerState.close() }
                            }
                        )
                    }

                    // 3. OYNATMA KUTUCUĞU
                    DrawerSectionCard(
                        icon = Icons.Default.PlayCircle,
                        title = strings.playback,
                        expanded = expandedDrawerSection == "playback",
                        onToggle = {
                            expandedDrawerSection = if (expandedDrawerSection == "playback") null else "playback"
                        }
                    ) {
                        DrawerSubItem(
                            icon = Icons.Default.Link,
                            title = strings.sourceSelection,
                            trailingText = if (playbackSettings.sourceSelectionMode == SourceSelectionMode.AUTOMATIC) {
                                strings.automatic
                            } else {
                                "Son bağlantı"
                            },
                            onClick = {
                                scope.launch { drawerState.close() }
                                viewModel.showPlaybackSettingsDialog("source")
                            }
                        )
                        DrawerSubItem(
                            icon = Icons.Default.SkipNext,
                            title = strings.upNext,
                            trailingText = if (playbackSettings.autoPlayNextEpisode) "Açık" else "Kapalı",
                            onClick = {
                                scope.launch { drawerState.close() }
                                viewModel.showPlaybackSettingsDialog("next")
                            }
                        )
                        DrawerSubItem(
                            icon = Icons.Default.FastForward,
                            title = strings.skipIntrosCredits,
                            trailingText = if (playbackSettings.skipIntrosAndCredits) "Açık" else "Kapalı",
                            onClick = {
                                scope.launch { drawerState.close() }
                                viewModel.showPlaybackSettingsDialog("skip")
                            }
                        )
                        DrawerSubItem(
                            icon = Icons.Default.HighQuality,
                            title = strings.video,
                            trailingText = when (playbackSettings.videoQuality) {
                                VideoQualityPreference.AUTO -> strings.automatic
                                VideoQualityPreference.HIGHEST -> "Yüksek"
                                VideoQualityPreference.LOW -> strings.lowQuality
                            },
                            onClick = {
                                scope.launch { drawerState.close() }
                                viewModel.showPlaybackSettingsDialog("video")
                            }
                        )
                        DrawerSubItem(
                            icon = Icons.Default.Audiotrack,
                            title = strings.audio,
                            trailingText = if (playbackSettings.preferredAudioLanguage == AudioLanguagePreference.TURKISH) {
                                strings.turkish
                            } else {
                                strings.original
                            },
                            onClick = {
                                scope.launch { drawerState.close() }
                                viewModel.showPlaybackSettingsDialog("audio")
                            }
                        )
                        DrawerSubItem(
                            icon = Icons.Default.Subtitles,
                            title = strings.subtitle,
                            trailingText = if (playbackSettings.preferredSubtitleLanguage == SubtitleLanguagePreference.TURKISH) {
                                strings.turkish
                            } else {
                                strings.original
                            },
                            onClick = {
                                scope.launch { drawerState.close() }
                                viewModel.showPlaybackSettingsDialog("subtitle")
                            }
                        )
                        DrawerSubItem(
                            icon = Icons.Default.ClosedCaption,
                            title = strings.externalSubtitle,
                            trailingText = "%${(playbackSettings.subtitleTextSizeScale * 100f).roundToInt()} • ${SubtitleStyleDefaults.colorNameTr(playbackSettings.subtitleTextColorHex)}",
                            onClick = {
                                scope.launch { drawerState.close() }
                                viewModel.showPlaybackSettingsDialog("external_subtitle")
                            }
                        )
                    }

                    // 4. KAYNAK KUTUCUĞU
                    DrawerSectionCard(
                        icon = Icons.Default.Extension,
                        title = strings.source,
                        expanded = expandedDrawerSection == "source",
                        onToggle = {
                            expandedDrawerSection = if (expandedDrawerSection == "source") null else "source"
                        }
                    ) {
                        DrawerSubItem(
                            icon = Icons.AutoMirrored.Filled.PlaylistAdd,
                            title = strings.contentEntry,
                            onClick = {
                                scope.launch { drawerState.close() }
                                onOpenSourceDialog()
                            }
                        )
                        DrawerSubItem(
                            icon = Icons.Default.Extension,
                            title = strings.siteSources,
                            trailingText = activeProvider?.name ?: "Tümü",
                            onClick = {
                                scope.launch { drawerState.close() }
                                onOpenProviderManager()
                            }
                        )
                    }

                    // 5. AYARLAR KUTUCUĞU
                    DrawerSectionCard(
                        icon = Icons.Default.Settings,
                        title = strings.settings,
                        expanded = expandedDrawerSection == "settings",
                        onToggle = {
                            expandedDrawerSection = if (expandedDrawerSection == "settings") null else "settings"
                        }
                    ) {
                        DrawerSubItem(
                            icon = Icons.Default.Palette,
                            title = strings.theme,
                            trailingText = when (appSettings.themeMode) {
                                AppThemeMode.DARK -> "Koyu"
                                AppThemeMode.AMOLED -> "AMOLED"
                                AppThemeMode.LIGHT -> "Açık"
                                AppThemeMode.SYSTEM -> "Sistem"
                            },
                            onClick = {
                                scope.launch { drawerState.close() }
                                viewModel.showAppSettingsDialog("theme")
                            }
                        )
                        DrawerSubItem(
                            icon = Icons.Default.Language,
                            title = strings.appLanguage,
                            trailingText = when (appSettings.language) {
                                AppLanguage.TURKISH -> "TR"
                                AppLanguage.ENGLISH -> "EN"
                                AppLanguage.SYSTEM -> "Sistem"
                            },
                            onClick = {
                                scope.launch { drawerState.close() }
                                viewModel.showAppSettingsDialog("language")
                            }
                        )
                        DrawerSubItem(
                            icon = Icons.Default.ScreenRotation,
                            title = strings.screenOrientation,
                            trailingText = when (appSettings.orientationMode) {
                                AppOrientationMode.PORTRAIT -> strings.orientationPortrait
                                AppOrientationMode.LANDSCAPE -> strings.orientationLandscape
                                AppOrientationMode.AUTO -> strings.orientationAuto
                            },
                            onClick = {
                                scope.launch { drawerState.close() }
                                viewModel.showAppSettingsDialog("orientation")
                            }
                        )
                        DrawerSubItem(
                            icon = Icons.Default.AutoAwesome,
                            title = strings.splashAnimation,
                            trailingText = if (appSettings.showSplashAnimation) {
                                strings.enabledLabel
                            } else {
                                strings.disabledLabel
                            },
                            onClick = {
                                scope.launch { drawerState.close() }
                                viewModel.showAppSettingsDialog("splash")
                            }
                        )
                        val drawerUpdateState by viewModel.appUpdateState.collectAsState()
                        DrawerSubItem(
                            icon = Icons.Default.SystemUpdate,
                            title = strings.appUpdate,
                            trailingText = when (drawerUpdateState) {
                                is AppUpdateState.Available,
                                is AppUpdateState.ReadyToInstall -> "Yeni!"
                                is AppUpdateState.Downloading -> "İniyor..."
                                else -> "v${BuildConfig.VERSION_NAME}"
                            },
                            onClick = {
                                scope.launch { drawerState.close() }
                                viewModel.showAppSettingsDialog("update")
                            }
                        )
                    }
                }
            }
        }
    ) {
        // Main Content Area
        Scaffold(
            modifier = Modifier
                .fillMaxSize()
                .focusProperties { canFocus = !drawerState.isOpen }
                .onPreviewKeyEvent { keyEvent ->
                    if (!drawerState.isOpen && keyEvent.type == KeyEventType.KeyDown && keyEvent.key == Key.DirectionLeft) {
                        when {
                            isMenuButtonFocused -> {
                                scope.launch { drawerState.open() }
                                true
                            }
                            isSearchFieldFocused && searchQuery.isNotEmpty() -> false
                            else -> {
                                val movedLeft = focusManager.moveFocus(FocusDirection.Left)
                                if (!movedLeft) {
                                    scope.launch { drawerState.open() }
                                }
                                true
                            }
                        }
                    } else {
                        false
                    }
                },
            topBar = {
                val searchPlaceholder = when {
                    isMyListView -> strings.searchInListPlaceholder
                    activeBottomTab == BottomNavTab.MOVIES -> "Film ara..."
                    activeBottomTab == BottomNavTab.SERIES -> "Dizi ara..."
                    activeBottomTab == BottomNavTab.LIVE_TV -> "Canlı TV kanalı ara..."
                    activeBottomTab == BottomNavTab.PLATFORMS -> {
                        selectedPlatform?.let { "${it.name} içinde ara..." } ?: "Platform ara..."
                    }
                    else -> strings.searchPlaceholder
                }
                FalconTopHeaderBar(
                    searchQuery = searchQuery,
                    searchPlaceholder = searchPlaceholder,
                    isMyListActive = isMyListView,
                    savedCount = savedItems.size,
                    showMenuButton = !useSideRail,
                    onOpenDrawer = { scope.launch { drawerState.open() } },
                    onSearchQueryChanged = onSearchQueryChanged,
                    onToggleMyList = {
                        if (isMyListView) {
                            viewModel.selectBottomTab(BottomNavTab.HOME)
                        } else {
                            viewModel.openMyListSection(MyListSection.SAVED)
                        }
                    },
                    menuButtonFocusRequester = menuButtonFocusRequester,
                    onMenuFocusChanged = { isMenuButtonFocused = it },
                    onSearchFocusChanged = { isSearchFieldFocused = it },
                    onMoveDownToContent = { focusTopContent() }
                )
            },
            bottomBar = {
                if (!useSideRail) {
                    FalconBottomBar(
                        activeBottomTab = activeBottomTab,
                        onTabSelected = { viewModel.selectBottomTab(it) },
                        isMyListView = isMyListView,
                        isTv = isTv,
                        onFocusActiveMiddleContent = { focusActiveMiddleContent() }
                    )
                }
            },
            containerColor = MaterialTheme.colorScheme.background
        ) { innerPadding ->
            Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                if (useSideRail) {
                    FalconSideRail(
                        activeBottomTab = activeBottomTab,
                        onTabSelected = { viewModel.selectBottomTab(it) },
                        isMyListView = isMyListView,
                        isTv = isTv,
                        onFocusActiveContent = { focusTopContent() },
                        onOpenDrawer = { scope.launch { drawerState.open() } },
                        menuButtonFocusRequester = menuButtonFocusRequester
                    )
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    // Active Provider / Folder Banner (always shown when a single site source is selected, searching, or browsing a folder)
                    val isGlobalSearchTab = activeBottomTab == BottomNavTab.HOME ||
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
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(8.dp)
                                    ) {}
                                    Spacer(modifier = Modifier.width(8.dp))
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
                                                menuButtonFocusRequester.safeRequestFocus()
                                                true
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
                            contentPadding = PaddingValues(horizontal = 16.dp),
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
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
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
                            onRetry = { viewModel.loadMoviesForGenre(selectedMovieGenreId) },
                            onContentItemSelected = onContentItemSelected,
                            onToggleFavorite = onToggleFavorite,
                            contentEntryFocusRequester = activeContentFocusRequester,
                            onItemFocused = { lastFocusedContentRequester = it },
                            onRegisterRestoreFocus = { restoreTabContentFocus = it },
                            onMoveUpToTopBar = { menuButtonFocusRequester.safeRequestFocus() },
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
                            onRetry = { viewModel.loadSeriesForGenre(selectedSeriesGenreId) },
                            onContentItemSelected = onContentItemSelected,
                            onToggleFavorite = onToggleFavorite,
                            contentEntryFocusRequester = activeContentFocusRequester,
                            onItemFocused = { lastFocusedContentRequester = it },
                            onRegisterRestoreFocus = { restoreTabContentFocus = it },
                            onMoveUpToTopBar = { menuButtonFocusRequester.safeRequestFocus() },
                            onMoveDownToBottomBar = { bottomNavFocusRequester.safeRequestFocus() }
                        )
                    } else if (!isMyListView && activeBottomTab == BottomNavTab.LIVE_TV) {
                        LiveTvTabContent(
                            categories = liveTvCategories,
                            selectedCategory = selectedLiveTvCategory,
                            channels = liveTvChannels,
                            searchQuery = searchQuery,
                            favoriteKeySet = favoriteKeySet,
                            userM3uPlaylistsCount = userM3uPlaylists.size,
                            hasRemoteM3uPlaylists = userM3uPlaylists.any { it.enabled && it.isRemoteUrl },
                            isLoadingM3u = isLoadingM3uPlaylist,
                            excludedM3uCount = excludedM3uCount,
                            onSelectCategory = { viewModel.selectLiveTvCategory(it) },
                            onPlayChannel = { viewModel.playLiveTvChannel(it) },
                            onToggleFavorite = onToggleFavorite,
                            onOpenM3uManager = { viewModel.setShowM3uManagerSheet(true) },
                            onRefreshRemoteM3u = { viewModel.refreshAllRemoteM3uPlaylists() },
                            onDeleteM3uChannel = { viewModel.deleteM3uChannel(it) },
                            onDeleteM3uCategory = { viewModel.deleteM3uCategory(it) },
                            onRestoreDeletedM3uItems = { viewModel.restoreDeletedM3uItems() },
                            onMoveCategory = { fromCat, toCat -> viewModel.moveLiveTvCategory(fromCat, toCat) },
                            onCommitCategoryOrder = { viewModel.commitLiveTvCategoryOrder() },
                            onMoveChannel = { fromId, toId -> viewModel.moveLiveTvChannel(fromId, toId) },
                            onCommitChannelOrder = { activeCat -> viewModel.commitLiveTvChannelOrder(activeCat) },
                            contentEntryFocusRequester = activeContentFocusRequester,
                            onItemFocused = { lastFocusedContentRequester = it },
                            onRegisterRestoreFocus = { restoreTabContentFocus = it },
                            onMoveUpToTopBar = { menuButtonFocusRequester.safeRequestFocus() },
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
                            onMovePlatform = { fromId, toId -> viewModel.movePlatformById(fromId, toId) },
                            onSelectPlatform = { viewModel.selectPlatform(it) },
                            onRetryPlatformContent = { viewModel.retrySelectedPlatformContent() },
                            onContentItemSelected = onContentItemSelected,
                            onToggleFavorite = onToggleFavorite,
                            contentEntryFocusRequester = activeContentFocusRequester,
                            onItemFocused = { lastFocusedContentRequester = it },
                            onRegisterRestoreFocus = { restoreTabContentFocus = it },
                            onMoveUpToTopBar = { menuButtonFocusRequester.safeRequestFocus() },
                            onMoveDownToBottomBar = { bottomNavFocusRequester.safeRequestFocus() }
                        )
                    } else if (!isMyListView && activeBottomTab == BottomNavTab.HOME && searchQuery.isBlank() && activeFolder == null && selectedCategory == "Tümü") {
                        val providerItems = (visibleCatalogState as? CatalogUiState.Success)?.items.orEmpty()
                        HomeShowcaseFeed(
                            heroItems = visibleHeroBannerItems,
                            continueWatchingItems = visibleContinueWatchingItems,
                            featuredMovies = visibleHomeFeaturedMovies,
                            featuredSeries = visibleHomeFeaturedSeries,
                            liveTvChannels = liveTvChannels,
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
                            onOpenMoviesTab = { viewModel.selectBottomTab(BottomNavTab.MOVIES) },
                            onOpenSeriesTab = { viewModel.selectBottomTab(BottomNavTab.SERIES) },
                            onOpenLiveTvTab = { viewModel.selectBottomTab(BottomNavTab.LIVE_TV) },
                            onOpenPlatformsTab = { viewModel.selectBottomTab(BottomNavTab.PLATFORMS) },
                            onSelectHomePlatform = { viewModel.selectHomePlatform(it) },
                            onPlayLiveTvChannel = { viewModel.playLiveTvChannel(it) },
                            onContentItemSelected = onContentItemSelected,
                            onToggleFavorite = onToggleFavorite,
                            onOpenProviderManager = onOpenProviderManager,
                            contentEntryFocusRequester = activeContentFocusRequester,
                            onItemFocused = { lastFocusedContentRequester = it },
                            onRegisterRestoreFocus = { restoreTabContentFocus = it },
                            onRegisterRestoreFocusTop = { restoreTabContentFocusTop = it },
                            onMoveUpToTopBar = { menuButtonFocusRequester.safeRequestFocus() },
                            onMoveDownToBottomBar = { bottomNavFocusRequester.safeRequestFocus() }
                        )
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
                                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                                            ) {
                                                Text("Yeniden Dene")
                                            }
                                            Spacer(modifier = Modifier.width(8.dp))
                                            OutlinedButton(onClick = onOpenProviderManager) {
                                                Text("Kaynak Seç")
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(8.dp))
                                        OutlinedButton(
                                            onClick = { viewModel.healActiveProvider() },
                                            modifier = Modifier.fillMaxWidth()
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
                                        when (activeMainTab) {
                                            "Canlı TV" -> catLower.contains("tv") || catLower.contains("canlı") || catLower.contains("haber") || catLower.contains("spor") || catLower.contains("belgesel") || catLower.contains("çocuk") || catLower.contains("ulusal")
                                            "Film" -> !catLower.contains("tv") && !catLower.contains("canlı") && !catLower.contains("dizi") && !catLower.contains("series") && !catLower.contains("sezon") && !catLower.contains("bölüm") && (catLower.contains("film") || catLower.contains("movie") || catLower.contains("sinema") || catLower.contains("vod") || catLower.contains("aksiyon") || catLower.contains("komedi") || catLower.contains("korku") || catLower.contains("belgesel") || catLower.contains("genel"))
                                            "Dizi" -> catLower.contains("dizi") || catLower.contains("series") || catLower.contains("sezon") || catLower.contains("bölüm")
                                            else -> true
                                        }
                                    }
                                }
                            }

                            // DYNAMICALLY EXTRACT ALL UNIQUE CATEGORIES / FOLDERS FROM CURRENT TAB ITEMS
                            val dynamicCategories = remember(mainTabItems, activeMainTab, isMyListView) {
                                if (isMyListView) {
                                    listOf("Tümü", "Film", "Dizi")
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
                                    contentPadding = PaddingValues(horizontal = 16.dp),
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
                                isRemoteSearchResult,
                                isMyListView
                            ) {
                                if (isMyListView) {
                                    mainTabItems.filter { item ->
                                        val catLower = item.category.lowercase()
                                        val urlLower = item.detailUrl.lowercase()
                                        val isSeries = catLower.contains("dizi") || catLower.contains("series") || catLower.contains("sezon") || catLower.contains("bölüm") || urlLower.contains("/dizi/")
                                        val isMovie = !isSeries && !catLower.contains("tv") && !catLower.contains("canlı")

                                        val matchesCategory = when (effectiveSelectedCategory) {
                                            "Film" -> isMovie
                                            "Dizi" -> isSeries
                                            else -> true
                                        }

                                        val matchesSearch = if (normSearch.isBlank()) true else {
                                            ProviderContentMatcher.normalizeForFilter(item.title).contains(normSearch) ||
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
                                        val matchesFolder = if (activeFolder != null) currentCat.equals(activeFolder, ignoreCase = true)
                                        else if (effectiveSelectedCategory == "Tümü" || effectiveSelectedCategory == "❤️ Listem") true
                                        else currentCat.equals(effectiveSelectedCategory, ignoreCase = true)

                                        val matchesSearch = if (normSearch.isBlank() || (isRemoteSearchResult && !isMyListView)) true else {
                                            ProviderContentMatcher.normalizeForFilter(item.title).contains(normSearch) ||
                                            ProviderContentMatcher.normalizeForFilter(currentCat).contains(normSearch)
                                        }

                                        if (normSearch.isNotBlank() && (!isRemoteSearchResult || isMyListView)) matchesSearch else (matchesFolder && matchesSearch)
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
                                                        val scopeLabel = activeProvider?.name?.let { "$it üzerinde " } ?: ""
                                                        "\"${searchQuery.trim()}\" için ${scopeLabel}sonuç bulunamadı."
                                                    }
                                                    else -> "Aramanıza uygun yayın bulunamadı."
                                                },
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                textAlign = TextAlign.Center
                                            )
                                            if (!isMyListView && activeProvider != null && searchQuery.isBlank()) {
                                                Spacer(modifier = Modifier.height(16.dp))
                                                OutlinedButton(onClick = { viewModel.healActiveProvider() }) {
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
                                                LazyRow(
                                                    contentPadding = PaddingValues(horizontal = 16.dp),
                                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                                ) {
                                                    itemsIndexed(
                                                        visibleContinueWatchingItems,
                                                        key = { idx, it -> "cw_${idx}_${it.contentKey}_${it.episodeKey}" }
                                                    ) { _, progress ->
                                                        ContinueWatchingCard(
                                                            progress = progress,
                                                            onClick = { onResumeWatchProgress(progress) },
                                                            onRemove = { onRemoveContinueWatching(progress) }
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
                                                LazyRow(
                                                    contentPadding = PaddingValues(horizontal = 16.dp),
                                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                                ) {
                                                    itemsIndexed(
                                                        visibleForYouState.items,
                                                        key = { _, it -> "foryou_${it.id}" }
                                                    ) { _, item ->
                                                        val isFav = visibleFavoriteItems.any { f -> f.id == item.id }
                                                        FalconPosterCard(
                                                            contentItem = item,
                                                            isFavorite = isFav,
                                                            onClick = { onContentItemSelected(item) },
                                                            onToggleFavorite = { onToggleFavorite(item) },
                                                            onDismiss = { viewModel.dismissForYouItem(item) }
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
                                                LazyRow(
                                                    contentPadding = PaddingValues(horizontal = 16.dp),
                                                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                                                ) {
                                                    itemsIndexed(
                                                        catItems,
                                                        key = { idx, item -> "cat_${idx}_${item.detailUrl}_${item.title}" }
                                                    ) { _, item ->
                                                        val isFav = WatchProgressHelper.extractContentKey(item.detailUrl) in favoriteKeySet
                                                        val isTv = item.category.lowercase().contains("tv") || item.category.lowercase().contains("canlı") || item.category.lowercase().contains("haber") || item.category.lowercase().contains("spor") || item.category.lowercase().contains("belgesel") || item.category.lowercase().contains("çocuk") || item.category.lowercase().contains("ulusal")
                                                        if (isTv) {
                                                            ChannelCard(
                                                                contentItem = item,
                                                                isFavorite = isFav,
                                                                onClick = { onContentItemSelected(item) },
                                                                onToggleFavorite = { onToggleFavorite(item) },
                                                                modifier = Modifier.width(130.dp)
                                                            )
                                                        } else {
                                                            FalconPosterCard(
                                                                contentItem = item,
                                                                isFavorite = isFav,
                                                                onClick = { onContentItemSelected(item) },
                                                                onToggleFavorite = { onToggleFavorite(item) },
                                                                modifier = Modifier.width(115.dp)
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                } else {
                                    LazyVerticalGrid(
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
                                    }
                                }
                            }
                        }
                    }
                    }
                }

                // Stream / Detail Loading Overlay (Hafif GPU Falcon animasyonu)
                if (isLoadingDetail || isExtractingStream) {
                    FalconLoadingOverlay(
                        message = if (isLoadingDetail) "İçerik yükleniyor..." else "Video bağlantısı ayıklanıyor..."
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
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                            ) {
                                Text("Tamam")
                            }
                        }
                    )
                }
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
    val scale by animateFloatAsState(
        targetValue = if (isFocused) 1.05f else 1f,
        animationSpec = tween(durationMillis = 300),
        label = "scale_anim"
    )

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .height(120.dp)
            .scale(scale)
            .onFocusChanged { isFocused = it.isFocused }
            .then(
                if (isFocused) Modifier.border(2.5.dp, Color.White, RoundedCornerShape(16.dp))
                else Modifier
            )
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
    val scale by animateFloatAsState(
        targetValue = if (isFocused) 1.05f else 1f,
        animationSpec = tween(durationMillis = 300),
        label = "scale_anim"
    )

    Card(
        modifier = modifier
            .scale(scale)
            .onFocusChanged { isFocused = it.hasFocus }
            .then(
                if (isFocused) Modifier.border(2.5.dp, Color.White, RoundedCornerShape(12.dp))
                else Modifier
            )
            .clickable { onClick() },
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isFocused) 8.dp else 4.dp)
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(90.dp)
                    .clip(RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp))
                    .background(Color.DarkGray.copy(alpha = 0.5f)),
                contentAlignment = Alignment.Center
            ) {
                if (contentItem.posterUrl.isNotBlank()) {
                    AsyncImage(
                        model = contentItem.posterUrl,
                        contentDescription = contentItem.title,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(12.dp)
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.Tv,
                        contentDescription = "Kanal",
                        modifier = Modifier.size(40.dp),
                        tint = Color.White.copy(alpha = 0.5f)
                    )
                }

                // Favorite Heart Button (Top Right)
                IconButton(
                    onClick = onToggleFavorite,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(2.dp)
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

            Text(
                text = contentItem.title,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp)
            )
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
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isTv = remember(context) { isTelevisionDevice(context) }
    var isFocused by remember { mutableStateOf(false) }
    var showDismissMenu by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (isFocused) 1.05f else 1f,
        animationSpec = tween(durationMillis = 300),
        label = "scale_anim"
    )

    if (showDismissMenu) {
        AlertDialog(
            onDismissRequest = { showDismissMenu = false },
            title = { Text("Önerilerden Kaldır", color = MaterialTheme.colorScheme.onSurface) },
            text = { Text("Bu içerik 'Size Özel' listesinden kaldırılsın mı?") },
            confirmButton = {
                TextButton(onClick = { 
                    showDismissMenu = false
                    onDismiss?.invoke() 
                }) { Text("Kaldır", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { showDismissMenu = false }) { Text("İptal", color = MaterialTheme.colorScheme.onSurfaceVariant) }
            },
            containerColor = MaterialTheme.colorScheme.surface,
            titleContentColor = MaterialTheme.colorScheme.onSurface
        )
    }

    Column(
        modifier = modifier
            .scale(scale)
            .onFocusChanged { isFocused = it.hasFocus }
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
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .then(
                    if (isFocused) Modifier.border(2.5.dp, Color.White, RoundedCornerShape(16.dp))
                    else Modifier
                )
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
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(6.dp)
                )
            }

            IconButton(
                onClick = onToggleFavorite,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(4.dp)
                    .size(32.dp)
                    .focusProperties { canFocus = !isTv }
            ) {
                Icon(
                    imageVector = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                    contentDescription = "Favori",
                    tint = if (isFavorite) Color.Red else Color.White.copy(alpha = 0.8f),
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = contentItem.title,
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            color = MaterialTheme.colorScheme.onBackground
        )

        Text(
            text = if (contentItem.year.isNotBlank()) contentItem.year else "2026",
            fontSize = 12.sp,
            color = Color(0xFF9E9E9E),
            maxLines = 1
        )
    }
}

/** Posterin sol üst köşesinde gösterilen IMDb/TMDb puan rozeti. */
@Composable
fun PosterRatingBadge(
    rating: String,
    modifier: Modifier = Modifier
) {
    if (rating.isBlank()) return
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(Color.Black.copy(alpha = 0.72f))
            .padding(horizontal = 6.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "★",
            color = Color(0xFFF5C518),
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.width(3.dp))
        Text(
            text = rating,
            color = Color.White,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1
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
    var isCardFocused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (isCardFocused) 1.04f else 1f,
        animationSpec = tween(durationMillis = 220),
        label = "cw_scale"
    )

    Column(
        modifier = modifier
            .width(196.dp)
            .scale(scale)
            .onFocusChanged { isCardFocused = it.hasFocus }
            .clickable { onClick() }
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(114.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0xFF1A1A26))
                .then(
                    if (isCardFocused) Modifier.border(2.5.dp, Color.White, RoundedCornerShape(12.dp))
                    else Modifier
                )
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

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Black.copy(alpha = 0.15f),
                                Color.Black.copy(alpha = 0.72f)
                            )
                        )
                    )
            )

            // Center Play Pill
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.9f),
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(40.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.PlayArrow,
                    contentDescription = "Devam Et",
                    tint = Color.White,
                    modifier = Modifier
                        .padding(8.dp)
                        .fillMaxSize()
                )
            }

            // Episode Code badge (for series)
            if (progress.episodeCode.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(6.dp)
                ) {
                    Text(
                        text = progress.episodeCode,
                        color = Color.White,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }

            // Remove from Continue Watching button
            Surface(
                shape = CircleShape,
                color = Color.Black.copy(alpha = 0.6f),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
                    .size(24.dp)
                    .focusProperties { canFocus = !isTv }
                    .tvFocusHighlight(shape = CircleShape, scaleOnFocus = 1.15f)
                    .clickable { onRemove() }
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Kaldır",
                    tint = Color.White,
                    modifier = Modifier
                        .padding(4.dp)
                        .fillMaxSize()
                )
            }

            // Timestamp chip bottom-right above progress bar
            Surface(
                shape = RoundedCornerShape(4.dp),
                color = Color.Black.copy(alpha = 0.65f),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 6.dp, bottom = 8.dp)
            ) {
                Text(
                    text = WatchProgressHelper.formatTimestamp(progress.positionMs),
                    color = Color.White,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                )
            }

            // Progress bar along bottom edge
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
                        .fillMaxWidth(progress.progressFraction.coerceIn(0.03f, 1f))
                        .background(MaterialTheme.colorScheme.primary)
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = progress.title,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        val subtitleText = buildString {
            if (progress.episodeTitle.isNotBlank() && !progress.episodeTitle.equals(progress.title, ignoreCase = true)) {
                append(progress.episodeTitle)
                append(" • ")
            }
            append(WatchProgressHelper.formatRemainingLabel(progress))
        }
        Text(
            text = subtitleText,
            fontSize = 11.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun DrawerSectionCard(
    icon: ImageVector,
    title: String,
    trailingText: String? = null,
    expanded: Boolean,
    onToggle: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    var isFocused by remember { mutableStateOf(false) }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = when {
            isFocused -> MaterialTheme.colorScheme.primary.copy(alpha = 0.24f)
            expanded -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.62f)
            else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.40f)
        },
        border = BorderStroke(
            width = if (isFocused) 2.5.dp else 1.dp,
            color = when {
                isFocused -> Color.White
                expanded -> MaterialTheme.colorScheme.primary.copy(alpha = 0.40f)
                else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.30f)
            }
        ),
        modifier = Modifier
            .fillMaxWidth()
            .scale(if (isFocused) 1.02f else 1f)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .onFocusChanged { isFocused = it.isFocused }
                    .clickable { onToggle() }
                    .padding(horizontal = 12.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(
                            if (expanded || isFocused) MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)
                            else MaterialTheme.colorScheme.primary.copy(alpha = 0.13f)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                if (!trailingText.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.75f),
                        modifier = Modifier.padding(end = 6.dp)
                    ) {
                        Text(
                            text = trailingText,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }
                Icon(
                    imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = null,
                    tint = if (expanded || isFocused) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 8.dp, end = 8.dp, bottom = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                    content = content
                )
            }
        }
    }
}

@Composable
private fun DrawerSubItem(
    icon: ImageVector,
    title: String,
    selected: Boolean = false,
    trailingText: String? = null,
    onClick: () -> Unit
) {
    var isFocused by remember { mutableStateOf(false) }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = when {
            isFocused -> MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)
            selected -> MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
            else -> MaterialTheme.colorScheme.surface.copy(alpha = 0.55f)
        },
        border = if (isFocused) BorderStroke(2.dp, Color.White) else null,
        modifier = Modifier
            .fillMaxWidth()
            .scale(if (isFocused) 1.02f else 1f)
            .padding(vertical = 2.dp)
            .clip(RoundedCornerShape(12.dp))
            .onFocusChanged { isFocused = it.isFocused }
            .clickable { onClick() }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(17.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (!trailingText.isNullOrBlank()) {
                Spacer(modifier = Modifier.width(6.dp))
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                ) {
                    Text(
                        text = trailingText,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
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
fun FalconBottomBar(activeBottomTab: BottomNavTab, onTabSelected: (BottomNavTab) -> Unit, isMyListView: Boolean, isTv: Boolean, onFocusActiveMiddleContent: () -> Boolean) {
    val strings = LocalFalconStrings.current
    val navItems = listOf(BottomNavTab.HOME to strings.home to Icons.Default.Home, BottomNavTab.MOVIES to strings.navMovies to Icons.Default.Movie, BottomNavTab.SERIES to strings.navSeries to Icons.Default.VideoLibrary, BottomNavTab.LIVE_TV to strings.navLiveTv to Icons.Default.Tv, BottomNavTab.PLATFORMS to strings.navPlatforms to Icons.Default.Apps)
    Row(
        modifier = Modifier.fillMaxWidth().background(Color(0xFF121216).copy(alpha = 0.95f)).drawBehind { drawLine(Color.White.copy(alpha = 0.08f), Offset(0f, 0f), Offset(size.width, 0f), 1.dp.toPx()) }.tvSafeOverscanPadding(isTv, horizontal = 16.dp, vertical = 4.dp).onPreviewKeyEvent { ev -> if (isTv && ev.type == KeyEventType.KeyDown && ev.key == Key.DirectionUp) onFocusActiveMiddleContent() else false }.padding(horizontal = 8.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        navItems.forEachIndexed { idx, item ->
            val tab = item.first.first; val label = item.first.second; val icon = item.second
            val isSelected = !isMyListView && activeBottomTab == tab
            Box(
                modifier = Modifier.weight(1f).height(48.dp).tvFocusHighlight(shape = RoundedCornerShape(50)).clip(RoundedCornerShape(50)).background(if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.2f) else Color.Transparent).clickable { onTabSelected(tab) },
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(imageVector = icon, contentDescription = label, tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(text = label, fontSize = 10.sp, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium, color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}


@Composable
fun FalconSideRail(activeBottomTab: BottomNavTab, onTabSelected: (BottomNavTab) -> Unit, isMyListView: Boolean, isTv: Boolean, onFocusActiveContent: () -> Boolean, onOpenDrawer: () -> Unit, menuButtonFocusRequester: FocusRequester) {
    val strings = LocalFalconStrings.current
    var isMenuFocused by remember { mutableStateOf(false) }
    val navItems = listOf(BottomNavTab.HOME to strings.home to Icons.Default.Home, BottomNavTab.MOVIES to strings.navMovies to Icons.Default.Movie, BottomNavTab.SERIES to strings.navSeries to Icons.Default.VideoLibrary, BottomNavTab.LIVE_TV to strings.navLiveTv to Icons.Default.Tv, BottomNavTab.PLATFORMS to strings.navPlatforms to Icons.Default.Apps)
    Column(
        modifier = Modifier.fillMaxHeight().width(64.dp).background(Color(0xFF121216).copy(alpha = 0.95f)).drawBehind { drawLine(Color.White.copy(alpha = 0.08f), Offset(size.width, 0f), Offset(size.width, size.height), 1.dp.toPx()) }.verticalScroll(rememberScrollState()).tvSafeOverscanPadding(isTv, horizontal = 4.dp, vertical = 16.dp).onPreviewKeyEvent { ev -> if (isTv && ev.type == KeyEventType.KeyDown && ev.key == Key.DirectionRight) onFocusActiveContent() else false }.padding(horizontal = 4.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Box(modifier = Modifier.size(44.dp).scale(if (isMenuFocused) 1.08f else 1f).clip(RoundedCornerShape(13.dp)).background(if (isMenuFocused) MaterialTheme.colorScheme.primary.copy(alpha = 0.25f) else MaterialTheme.colorScheme.surfaceVariant).border(width = if (isMenuFocused) 2.5.dp else 1.dp, color = if (isMenuFocused) Color.White else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f), shape = RoundedCornerShape(13.dp)).focusRequester(menuButtonFocusRequester).onFocusChanged { isMenuFocused = it.isFocused }.clickable { onOpenDrawer() }, contentAlignment = Alignment.Center) {
            Image(painter = painterResource(id = R.drawable.ic_launcher_foreground), contentDescription = " Falcon TV Men�\, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
 Box(modifier = Modifier.fillMaxSize().background(if (isMenuFocused) MaterialTheme.colorScheme.primary.copy(alpha = 0.52f) else Color.Black.copy(alpha = 0.42f)))
 Icon(imageVector = Icons.Default.Menu, contentDescription = \Men�y� A�\, tint = Color.White, modifier = Modifier.size(22.dp))
 }
 Spacer(modifier = Modifier.height(16.dp))
 navItems.forEachIndexed { idx, item ->
 val tab = item.first.first; val label = item.first.second; val icon = item.second
 val isSelected = !isMyListView && activeBottomTab == tab
 Box(modifier = Modifier.size(56.dp).tvFocusHighlight(shape = RoundedCornerShape(16.dp), scaleOnFocus = 1.1f).clip(RoundedCornerShape(16.dp)).background(if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.2f) else Color.Transparent).clickable { onTabSelected(tab) }, contentAlignment = Alignment.Center) {
 Column(horizontalAlignment = Alignment.CenterHorizontally) {
 Icon(imageVector = icon, contentDescription = label, tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(22.dp))
 Spacer(modifier = Modifier.height(4.dp))
 Text(text = label, fontSize = 9.sp, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium, color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
 }
 }
 }
 }
}

