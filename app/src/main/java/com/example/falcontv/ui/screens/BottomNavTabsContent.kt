package com.example.falcontv.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.combinedClickable
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DragIndicator
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Badge
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import coil.compose.AsyncImage
import com.example.falcontv.data.model.ContentItem
import com.example.falcontv.data.model.DiscoveryCatalogs
import com.example.falcontv.data.model.GenreCategory
import com.example.falcontv.data.model.LiveTvChannel
import com.example.falcontv.data.model.LiveTvViewMode
import com.example.falcontv.data.model.StreamingPlatform
import com.example.falcontv.data.model.WatchProgressHelper
import com.example.falcontv.data.parser.ChannelEpgInfo
import com.example.falcontv.data.parser.EpgSource
import com.example.falcontv.data.scraper.ProviderContentMatcher
import com.example.falcontv.ui.viewmodel.CatalogUiState
import com.example.falcontv.ui.viewmodel.FilterSortState
import com.example.falcontv.ui.viewmodel.OriginFilter
import com.example.falcontv.ui.viewmodel.SortOrder
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class QuickMediaFilter(val label: String) {
    ALL("Tümü"),
    ACTION("Aksiyon"),
    SCIFI("Bilim Kurgu"),
    DRAMA("Dram"),
    COMEDY("Komedi"),
    YEAR_2024_PLUS("2024+"),
    IMDB_7_PLUS("IMDb 7+"),
    TR_DUB("TR Dublaj")
}


private fun resolveQuickFilterGenreId(
    filter: QuickMediaFilter,
    genres: List<GenreCategory>,
    isSeries: Boolean
): Int? = when (filter) {
    QuickMediaFilter.ALL -> 0
    QuickMediaFilter.ACTION -> {
        genres.firstOrNull {
            it.name.contains("Aksiyon", ignoreCase = true) ||
                it.name.contains("Action", ignoreCase = true)
        }?.id ?: DiscoveryCatalogs.resolveGenreIdByName("Aksiyon", isSeries)
    }
    QuickMediaFilter.SCIFI -> {
        genres.firstOrNull {
            it.name.contains("Bilim", ignoreCase = true) ||
                it.name.contains("Sci-Fi", ignoreCase = true) ||
                it.name.contains("Science Fiction", ignoreCase = true)
        }?.id ?: DiscoveryCatalogs.resolveGenreIdByName("Bilim Kurgu", isSeries)
    }
    QuickMediaFilter.DRAMA -> {
        genres.firstOrNull {
            it.name.contains("Dram", ignoreCase = true) ||
                it.name.contains("Drama", ignoreCase = true)
        }?.id ?: DiscoveryCatalogs.resolveGenreIdByName("Dram", isSeries)
    }
    QuickMediaFilter.COMEDY -> {
        genres.firstOrNull {
            it.name.contains("Komedi", ignoreCase = true) ||
                it.name.contains("Comedy", ignoreCase = true)
        }?.id ?: DiscoveryCatalogs.resolveGenreIdByName("Komedi", isSeries)
    }
    else -> null
}

/**
 * Film ve Dizi alt sekmeleri için hızlı filtre hapları + poster kart ızgarası.
 */
@Composable
fun GenrePosterTabContent(
    genres: List<GenreCategory>,
    selectedGenreId: Int,
    catalogState: CatalogUiState,
    searchQuery: String,
    favoriteKeySet: Set<String>,
    emptyLabel: String,
    filterState: FilterSortState,
    onUpdateFilter: ((FilterSortState) -> FilterSortState) -> Unit,
    onClearFilter: () -> Unit,
    onSelectGenre: (Int) -> Unit,
    onRetry: () -> Unit,
    onAiHealRequested: () -> Unit = {},
    onContentItemSelected: (ContentItem) -> Unit,
    onToggleFavorite: (ContentItem) -> Unit,
    isSeriesTab: Boolean = false,
    isLoadingMore: Boolean = false,
    hasMorePages: Boolean = false,
    onLoadMore: () -> Unit = {},
    onApplyQuickFilter: ((Int, (FilterSortState) -> FilterSortState) -> Unit)? = null,
    gridState: LazyGridState = rememberLazyGridState(),
    contentEntryFocusRequester: FocusRequester = remember { FocusRequester() },
    onItemFocused: (FocusRequester) -> Unit = {},
    onRegisterRestoreFocus: (((() -> Boolean) -> Unit))? = null,
    onRegisterRestoreFocusTop: (((() -> Boolean) -> Unit))? = null,
    onMoveUpToTopBar: (() -> Boolean)? = null,
    onMoveDownToBottomBar: (() -> Boolean)? = null
) {
    val context = LocalContext.current
    val isTv = remember(context) { isTelevisionDevice(context) }
    val scope = rememberCoroutineScope()
    val gridItemRequesters = remember { mutableStateMapOf<Int, FocusRequester>() }
    val filterBarFocusRequester = remember { FocusRequester() }

    var lastFocusedGridIndex by remember { mutableStateOf<Int?>(null) }

    fun deriveQuickFilter(genreId: Int, state: FilterSortState): QuickMediaFilter {
        if (state.trDubOnly && genreId == 0 && state.selectedGenres.isEmpty()) {
            return QuickMediaFilter.TR_DUB
        }
        val effectiveSingleGenre = when {
            genreId > 0 -> genreId
            state.selectedGenres.size == 1 -> state.selectedGenres.first()
            else -> 0
        }
        if (effectiveSingleGenre > 0) {
            val matchingGenreFilter = QuickMediaFilter.entries.firstOrNull { filter ->
                filter != QuickMediaFilter.ALL &&
                    resolveQuickFilterGenreId(filter, genres, isSeriesTab) == effectiveSingleGenre
            }
            if (matchingGenreFilter != null) return matchingGenreFilter
        }
        if (genreId == 0 && state.selectedGenres.isEmpty()) {
            if (state.minYear == 2024 && state.maxYear == null && state.minRating == 0.0) {
                return QuickMediaFilter.YEAR_2024_PLUS
            }
            if (state.minRating == 7.0 && state.minYear == null && state.maxYear == null) {
                return QuickMediaFilter.IMDB_7_PLUS
            }
        }
        return QuickMediaFilter.ALL
    }

    var activeQuickFilter by remember(genres, isSeriesTab) {
        mutableStateOf(deriveQuickFilter(selectedGenreId, filterState))
    }

    // Dışarıdan (ör. FilterSortPanel veya Temizle) tür/filtre değişirse hızlı filtre seçimini senkron tut
    LaunchedEffect(selectedGenreId, filterState) {
        activeQuickFilter = deriveQuickFilter(selectedGenreId, filterState)
    }

    val filteredItems = remember(catalogState, searchQuery, filterState) {
        val raw = (catalogState as? CatalogUiState.Success)?.items.orEmpty()
        var items = raw
        val minY = filterState.minYear
        if (minY != null) {
            items = items.filter { item ->
                val y = item.year.toIntOrNull()
                y == null || y >= minY
            }
        }
        val maxY = filterState.maxYear
        if (maxY != null) {
            items = items.filter { item ->
                val y = item.year.toIntOrNull()
                y == null || y <= maxY
            }
        }
        if (filterState.originFilter == OriginFilter.LOCAL) {
            items = items.filter { it.isLocalOrigin() }
        } else if (filterState.originFilter == OriginFilter.FOREIGN) {
            items = items.filter { !it.isLocalOrigin() }
        }
        val normSearch = ProviderContentMatcher.normalizeForFilter(searchQuery)
        if (normSearch.isBlank()) items
        else items.filter { item ->
            ProviderContentMatcher.normalizeForFilter(item.title).contains(normSearch) ||
                ProviderContentMatcher.normalizeForFilter(item.category).contains(normSearch) ||
                item.year.contains(normSearch)
        }
    }

    // Izgarada sona yaklaşıldığında (son 6 öğe) sonraki sayfayı arka planda yükle
    val shouldLoadMore by remember(filteredItems.size, hasMorePages, isLoadingMore, searchQuery) {
        derivedStateOf {
            if (!hasMorePages || isLoadingMore || filteredItems.isEmpty() || searchQuery.isNotBlank()) {
                false
            } else {
                val lastVisibleIndex = gridState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1
                lastVisibleIndex >= (filteredItems.size - 6).coerceAtLeast(0)
            }
        }
    }

    LaunchedEffect(shouldLoadMore, filteredItems.size) {
        if (shouldLoadMore) {
            onLoadMore()
        }
    }

    fun resetAllFiltersAndScrollTop() {
        activeQuickFilter = QuickMediaFilter.ALL
        lastFocusedGridIndex = null
        onClearFilter()
        scope.launch { runCatching { gridState.scrollToItem(0) } }
    }

    fun resolveColumnsCount(): Int {
        val visible = gridState.layoutInfo.visibleItemsInfo
        if (visible.isEmpty()) return if (isTv) 5 else 3
        val firstRowY = visible.first().offset.y
        return visible.count { it.offset.y == firstRowY }.coerceAtLeast(1)
    }

    fun scrollAndFocusGridIndex(targetIndex: Int): Boolean {
        if (!isTv || filteredItems.isEmpty()) return false
        val clamped = targetIndex.coerceIn(0, filteredItems.lastIndex)
        lastFocusedGridIndex = clamped
        if (clamped >= (filteredItems.size - 6).coerceAtLeast(0) && hasMorePages && !isLoadingMore && searchQuery.isBlank()) {
            onLoadMore()
        }
        scope.launch {
            runCatching { gridState.scrollToItem(clamped) }
            repeat(10) { attempt ->
                delay(if (attempt == 0) 35L else 40L)
                val req = gridItemRequesters[clamped]
                if (req != null && req.safeRequestFocus()) {
                    onItemFocused(req)
                    return@launch
                }
            }
        }
        return true
    }

    LaunchedEffect(Unit) {
        onRegisterRestoreFocusTop?.invoke {
            if (contentEntryFocusRequester.safeRequestFocus()) {
                onItemFocused(contentEntryFocusRequester)
                true
            } else if (filteredItems.isNotEmpty()) {
                scrollAndFocusGridIndex(0)
            } else {
                false
            }
        }
        onRegisterRestoreFocus?.invoke {
            val targetIdx = lastFocusedGridIndex ?: filteredItems.lastIndex.takeIf { it >= 0 }
            if (targetIdx != null) {
                val req = gridItemRequesters[targetIdx]
                if (req != null && req.safeRequestFocus()) {
                    onItemFocused(req)
                    return@invoke true
                }
                return@invoke scrollAndFocusGridIndex(targetIdx)
            }
            contentEntryFocusRequester.safeRequestFocus()
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Film & Dizi Sekmeleri Tek Satırlık Hızlı Filtre Hapları
        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp, bottom = 4.dp)
                .onPreviewKeyEvent { ev ->
                    if (isTv && ev.type == KeyEventType.KeyDown) {
                        when (ev.key) {
                            Key.DirectionUp -> onMoveUpToTopBar?.invoke() ?: false
                            Key.DirectionDown -> {
                                if (filteredItems.isNotEmpty()) {
                                    scrollAndFocusGridIndex(0)
                                } else {
                                    onMoveDownToBottomBar?.invoke() ?: false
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
            itemsIndexed(QuickMediaFilter.entries, key = { _, f -> f.name }) { idx, quickFilter ->
                val isSelected = activeQuickFilter == quickFilter
                FilterChip(
                    selected = isSelected,
                    onClick = {
                        activeQuickFilter = quickFilter
                        lastFocusedGridIndex = null
                        when (quickFilter) {
                            QuickMediaFilter.ALL -> {
                                onClearFilter()
                            }
                            QuickMediaFilter.ACTION,
                            QuickMediaFilter.SCIFI,
                            QuickMediaFilter.DRAMA,
                            QuickMediaFilter.COMEDY -> {
                                val targetGenreId = resolveQuickFilterGenreId(quickFilter, genres, isSeriesTab) ?: 0
                                if (onApplyQuickFilter != null) {
                                    onApplyQuickFilter(targetGenreId) { current ->
                                        current.copy(
                                            selectedGenres = emptySet(),
                                            minYear = null,
                                            maxYear = null,
                                            minRating = 0.0,
                                            trDubOnly = false
                                        )
                                    }
                                } else if (targetGenreId > 0 && selectedGenreId != targetGenreId) {
                                    onSelectGenre(targetGenreId)
                                }
                            }
                            QuickMediaFilter.YEAR_2024_PLUS -> {
                                if (onApplyQuickFilter != null) {
                                    onApplyQuickFilter(0) { current ->
                                        current.copy(
                                            selectedGenres = emptySet(),
                                            minYear = 2024,
                                            maxYear = null,
                                            minRating = 0.0,
                                            trDubOnly = false
                                        )
                                    }
                                } else {
                                    if (selectedGenreId != 0) onSelectGenre(0)
                                    onUpdateFilter { it.copy(selectedGenres = emptySet(), minYear = 2024, maxYear = null, minRating = 0.0, trDubOnly = false) }
                                }
                            }
                            QuickMediaFilter.IMDB_7_PLUS -> {
                                if (onApplyQuickFilter != null) {
                                    onApplyQuickFilter(0) { current ->
                                        current.copy(
                                            selectedGenres = emptySet(),
                                            minYear = null,
                                            maxYear = null,
                                            minRating = 7.0,
                                            trDubOnly = false
                                        )
                                    }
                                } else {
                                    if (selectedGenreId != 0) onSelectGenre(0)
                                    onUpdateFilter { it.copy(selectedGenres = emptySet(), minYear = null, maxYear = null, minRating = 7.0, trDubOnly = false) }
                                }
                            }
                            QuickMediaFilter.TR_DUB -> {
                                if (onApplyQuickFilter != null) {
                                    onApplyQuickFilter(0) { current ->
                                        current.copy(
                                            selectedGenres = emptySet(),
                                            minYear = null,
                                            maxYear = null,
                                            minRating = 0.0,
                                            trDubOnly = true
                                        )
                                    }
                                } else {
                                    if (selectedGenreId != 0) onSelectGenre(0)
                                    onUpdateFilter { it.copy(selectedGenres = emptySet(), minYear = null, maxYear = null, minRating = 0.0, trDubOnly = true) }
                                }
                            }
                        }
                        scope.launch { runCatching { gridState.scrollToItem(0) } }
                    },
                    label = {
                        Text(
                            text = quickFilter.label,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f),
                        labelColor = MaterialTheme.colorScheme.onSurface,
                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = isSelected,
                        borderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f),
                        selectedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.9f),
                        borderWidth = 1.dp,
                        selectedBorderWidth = 1.5.dp
                    ),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier
                        .then(if (idx == 0) Modifier.focusRequester(contentEntryFocusRequester) else Modifier)
                        .focusProperties { down = filterBarFocusRequester }
                        .tvFocusHighlight(
                            shape = RoundedCornerShape(20.dp),
                            borderColor = MaterialTheme.colorScheme.primary,
                            scaleOnFocus = 1.05f
                        )
                )
            }
        }

        var showFilterPanel by remember { mutableStateOf(false) }

        if (showFilterPanel) {
            FilterSortPanel(
                isTv = isTv,
                genres = genres,
                filterState = filterState,
                onDismiss = { showFilterPanel = false },
                onUpdateFilter = { modifier ->
                    onUpdateFilter(modifier)
                    scope.launch { runCatching { gridState.scrollToItem(0) } }
                },
                onClearFilter = {
                    resetAllFiltersAndScrollTop()
                }
            )
        }

        val hasAnyActiveFilter = filterState.hasActiveFilters ||
            selectedGenreId != 0 ||
            activeQuickFilter != QuickMediaFilter.ALL

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = { showFilterPanel = true },
                modifier = Modifier
                    .focusRequester(filterBarFocusRequester)
                    .focusProperties {
                        up = contentEntryFocusRequester
                    }
                    .tvFocusHighlight(shape = RoundedCornerShape(12.dp)),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                )
            ) {
                Text("Filtrele / Sırala")
                if (filterState.hasActiveFilters) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Badge { Text("!") }
                }
            }

            if (hasAnyActiveFilter) {
                OutlinedButton(
                    onClick = { resetAllFiltersAndScrollTop() },
                    modifier = Modifier
                        .focusProperties {
                            up = contentEntryFocusRequester
                        }
                        .tvFocusHighlight(shape = RoundedCornerShape(12.dp))
                ) {
                    Text("Temizle")
                }
                OutlinedButton(
                    onClick = { resetAllFiltersAndScrollTop() },
                    modifier = Modifier
                        .focusable()
                        .tvFocusHighlight(shape = RoundedCornerShape(12.dp))
                ) {
                    Text("Temizle")
                }
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    if (filterState.sortOrder != SortOrder.DEFAULT) {
                        item { AssistChip(onClick = {}, label = { Text(filterState.sortOrder.label) }) }
                    }
                    if (filterState.minRating > 0.0) {
                        item { AssistChip(onClick = {}, label = { Text("IMDb ${filterState.minRating}+") }) }
                    }
                    if (filterState.minYear != null || filterState.maxYear != null) {
                        val lbl = when {
                            filterState.minYear == 2025 && filterState.maxYear == null -> "2025+"
                            filterState.minYear == 2024 && filterState.maxYear == 2024 -> "2024"
                            filterState.minYear == 2020 && filterState.maxYear == 2023 -> "2020-2023"
                            filterState.minYear == 2010 && filterState.maxYear == 2019 -> "2010-2019"
                            filterState.minYear == null && filterState.maxYear == 2009 -> "2010 Öncesi"
                            filterState.minYear != null && filterState.maxYear != null -> {
                                if (filterState.minYear == filterState.maxYear) "${filterState.minYear}"
                                else "${filterState.minYear}-${filterState.maxYear}"
                            }
                            filterState.minYear != null -> "${filterState.minYear}+"
                            else -> "2010 Öncesi"
                        }
                        item { AssistChip(onClick = {}, label = { Text(lbl) }) }
                    }
                    if (filterState.originFilter != OriginFilter.ALL) {
                        item { AssistChip(onClick = {}, label = { Text(filterState.originFilter.label) }) }
                    }
                    if (filterState.trDubOnly) {
                        item { AssistChip(onClick = {}, label = { Text("TR Dublaj") }) }
                    }
                    if (filterState.selectedGenres.isNotEmpty()) {
                        val selectedNames = filterState.selectedGenres.mapNotNull { gid ->
                            genres.firstOrNull { it.id == gid }?.name
                        }
                        if (selectedNames.isNotEmpty()) {
                            item { AssistChip(onClick = {}, label = { Text(selectedNames.joinToString(", ")) }) }
                        }
                    }
                }
            }
        }

        when (catalogState) {
            is CatalogUiState.Loading -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = "İçerikler yükleniyor...",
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
                            val isFilterError = catalogState.message == "EMPTY_FILTER"
                            Text(
                                text = if (isFilterError) "Sonuç Bulunamadı" else "İçerikler Alınamadı",
                                style = MaterialTheme.typography.titleMedium,
                                color = if (isFilterError) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.error,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = if (isFilterError) "Mevcut filtrelerinize uygun içerik bulunmuyor." else catalogState.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            Button(
                                onClick = if (isFilterError) {
                                    { resetAllFiltersAndScrollTop() }
                                } else onRetry,
                                modifier = Modifier.tvFocusHighlight(shape = RoundedCornerShape(12.dp))
                            ) {
                                Text(if (isFilterError) "Filtreleri Sıfırla" else "Yeniden Dene")
                            }
                        }
                    }
                }
            }
            is CatalogUiState.Success -> {
                if (filteredItems.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = if (searchQuery.isNotBlank()) {
                                    "\"${searchQuery.trim()}\" için sonuç bulunamadı."
                                } else if (activeQuickFilter != QuickMediaFilter.ALL) {
                                    "\"${activeQuickFilter.label}\" filtresine uygun içerik bulunamadı."
                                } else {
                                    emptyLabel
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            if (hasAnyActiveFilter) {
                                Spacer(modifier = Modifier.height(16.dp))
                                Button(
                                    onClick = { resetAllFiltersAndScrollTop() },
                                    modifier = Modifier.tvFocusHighlight(shape = RoundedCornerShape(12.dp))
                                ) {
                                    Text("Filtreleri Sıfırla")
                                }
                            }
                        }
                    }
                } else {
                    LazyVerticalGrid(
                        state = gridState,
                        columns = GridCells.Adaptive(minSize = if (isTv) 128.dp else 110.dp),
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalArrangement = Arrangement.spacedBy(18.dp)
                    ) {
                        itemsIndexed(
                            filteredItems,
                            key = { idx, item -> "tab_${idx}_${item.id}_${item.detailUrl}" }
                        ) { idx, item ->
                            val isFav = WatchProgressHelper.extractContentKey(item.detailUrl) in favoriteKeySet
                            val itemRequester = remember(idx) { FocusRequester() }
                            DisposableEffect(idx) {
                                gridItemRequesters[idx] = itemRequester
                                onDispose {
                                    if (gridItemRequesters[idx] === itemRequester) {
                                        gridItemRequesters.remove(idx)
                                    }
                                }
                            }
                            FalconPosterCard(
                                contentItem = item,
                                isFavorite = isFav,
                                onClick = { onContentItemSelected(item) },
                                onToggleFavorite = { onToggleFavorite(item) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .focusRequester(itemRequester)
                                    .onPreviewKeyEvent { ev ->
                                        if (isTv && ev.type == KeyEventType.KeyDown) {
                                            val cols = resolveColumnsCount()
                                            when (ev.key) {
                                                Key.DirectionDown -> {
                                                    val nextIdx = idx + cols
                                                    if (nextIdx < filteredItems.size) {
                                                        scrollAndFocusGridIndex(nextIdx)
                                                    } else {
                                                        if (hasMorePages && !isLoadingMore && searchQuery.isBlank()) {
                                                            onLoadMore()
                                                        }
                                                        onMoveDownToBottomBar?.invoke() ?: false
                                                    }
                                                }
                                                Key.DirectionUp -> {
                                                    val prevIdx = idx - cols
                                                    if (prevIdx >= 0) {
                                                        scrollAndFocusGridIndex(prevIdx)
                                                    } else {
                                                        filterBarFocusRequester.safeRequestFocus()
                                                        true
                                                    }
                                                }
                                                else -> false
                                            }
                                        } else {
                                            false
                                        }
                                    }
                            )
                        }

                        if (isLoadingMore) {
                            item(
                                key = "pagination_loading_footer",
                                span = { GridItemSpan(maxLineSpan) }
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 14.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(18.dp),
                                            strokeWidth = 2.dp,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = "Daha fazla yükleniyor...",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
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

/**
 * Canlı TV sekmesi: Türlere göre kategoriler ve altta logolarıyla & adlarıyla kanal listesi.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LiveTvTabContent(
    isLiveTvFullscreen: Boolean = false,
    onFullscreenToggle: (Boolean) -> Unit = {},
    liveTvViewMode: LiveTvViewMode = LiveTvViewMode.GUIDE_3COL,
    onLiveTvViewModeChange: (LiveTvViewMode) -> Unit = {},
    categories: List<String>,
    selectedCategory: String,
    channels: List<LiveTvChannel>,
    searchQuery: String,
    favoriteKeySet: Set<String>,
    userM3uPlaylistsCount: Int = 0,
    hasRemoteM3uPlaylists: Boolean = false,
    isLoadingM3u: Boolean = false,
    epgSourcesCount: Int = 0,
    isLoadingEpg: Boolean = false,
    liveTvEpgMap: Map<String, ChannelEpgInfo> = emptyMap(),
    excludedM3uCount: Int = 0,
    hiddenDefaultChannelsCount: Int = 0,
    onSelectCategory: (String) -> Unit,
    onPlayChannel: (LiveTvChannel) -> Unit,
    onToggleFavorite: (ContentItem) -> Unit,
    onOpenM3uManager: () -> Unit = {},
    onOpenEpgManager: () -> Unit = {},
    onRefreshRemoteM3u: () -> Unit = {},
    onDeleteM3uChannel: (LiveTvChannel) -> Unit = {},
    onDeleteLiveTvChannel: (LiveTvChannel) -> Unit = onDeleteM3uChannel,
    onDeleteLiveTvChannelsBatch: (List<LiveTvChannel>) -> Unit = {},
    onDeleteM3uCategory: (String) -> Unit = {},
    onRestoreDeletedM3uItems: () -> Unit = {},
    onRestoreHiddenDefaultChannels: () -> Unit = {},
    onMoveCategory: (fromCategory: String, toCategory: String) -> Unit = { _, _ -> },
    onCommitCategoryOrder: () -> Unit = {},
    onMoveChannel: (fromChannelId: String, toChannelId: String) -> Unit = { _, _ -> },
    onMoveChannelsBatch: (List<String>, String) -> Unit = { _, _ -> },
    onCommitChannelOrder: (selectedCategory: String) -> Unit = {},
    channelListState: LazyListState = rememberLazyListState(),
    categoryRowState: LazyListState = rememberLazyListState(),
    lastLiveTvChannelKey: String? = null,
    liveTvReturnScrollNonce: Int = 0,
    onLiveTvReturnScrollConsumed: () -> Unit = {},
    contentEntryFocusRequester: FocusRequester = remember { FocusRequester() },
    onItemFocused: (FocusRequester) -> Unit = {},
    onRegisterRestoreFocus: (((() -> Boolean) -> Unit))? = null,
    onRegisterRestoreFocusTop: (((() -> Boolean) -> Unit))? = null,
    onMoveUpToTopBar: (() -> Boolean)? = null,
    onMoveDownToBottomBar: (() -> Boolean)? = null
) {
    val context = LocalContext.current
    val isTv = remember(context) { isTelevisionDevice(context) }
    val configuration = LocalConfiguration.current
    val useWideLiveTvLayout = isTv || (
        configuration.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE &&
            configuration.screenWidthDp >= 600
    )

    if (useWideLiveTvLayout) {
        LiveTvTvGuide(
            isTv = isTv,
            isLiveTvFullscreen = isLiveTvFullscreen,
            onFullscreenToggle = onFullscreenToggle,
            liveTvViewMode = liveTvViewMode,
            onLiveTvViewModeChange = onLiveTvViewModeChange,
            categories = categories,
            selectedCategory = selectedCategory,
            channels = channels,
            searchQuery = searchQuery,
            favoriteKeySet = favoriteKeySet,
            liveTvEpgMap = liveTvEpgMap,
            onSelectCategory = onSelectCategory,
            onPlayChannel = onPlayChannel,
            onToggleFavorite = onToggleFavorite,
            onMoveChannel = onMoveChannel,
            onMoveChannelsBatch = onMoveChannelsBatch,
            onDeleteChannels = onDeleteLiveTvChannelsBatch,
            onCommitChannelOrder = onCommitChannelOrder,
            lastLiveTvChannelKey = lastLiveTvChannelKey,
            liveTvReturnScrollNonce = liveTvReturnScrollNonce,
            onLiveTvReturnScrollConsumed = onLiveTvReturnScrollConsumed,
            contentEntryFocusRequester = contentEntryFocusRequester,
            onItemFocused = onItemFocused,
            onRegisterRestoreFocus = onRegisterRestoreFocus,
            onRegisterRestoreFocusTop = onRegisterRestoreFocusTop
        )
        return
    }

    val scope = rememberCoroutineScope()
    val m3uFirstFocusRequester = remember { FocusRequester() }
    val categoryFirstFocusRequester = contentEntryFocusRequester
    val channelItemRequesters = remember { mutableStateMapOf<Int, FocusRequester>() }
    var lastFocusedChannelIndex by remember { mutableStateOf<Int?>(null) }
    val haptic = LocalHapticFeedback.current
    var epgNowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(liveTvEpgMap.isNotEmpty()) {
        if (liveTvEpgMap.isEmpty()) return@LaunchedEffect
        while (true) {
            epgNowMs = System.currentTimeMillis()
            delay(30_000L)
        }
    }
    val density = LocalDensity.current
    val latestOnMoveCategory by rememberUpdatedState(onMoveCategory)
    val latestOnCommitCategoryOrder by rememberUpdatedState(onCommitCategoryOrder)
    val latestOnMoveChannel by rememberUpdatedState(onMoveChannel)
    val latestOnCommitChannelOrder by rememberUpdatedState(onCommitChannelOrder)
    val latestSelectedCategory by rememberUpdatedState(selectedCategory)

    var pendingDeleteChannel by remember { mutableStateOf<LiveTvChannel?>(null) }
    var optionsTargetChannel by remember { mutableStateOf<LiveTvChannel?>(null) }
    var pendingDeleteCategory by remember { mutableStateOf<Pair<String, Int>?>(null) }
    var showFolderManagerSheet by remember { mutableStateOf(false) }

    var isMultiSelectMode by remember { mutableStateOf(false) }
    var selectedChannelIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var showMultiDeleteDialog by remember { mutableStateOf(false) }

    val allFolderItems = remember(channels, categories) {
        val totalCounts = HashMap<String, Int>()
        val m3uCounts = HashMap<String, Int>()
        for (ch in channels) {
            val norm = DiscoveryCatalogs.normalizeLiveTvOrderCategoryKey(ch.category)
            if (norm.isBlank()) continue
            totalCounts[norm] = (totalCounts[norm] ?: 0) + 1
            if (ch.playlistId.isNotBlank()) {
                m3uCounts[norm] = (m3uCounts[norm] ?: 0) + 1
            }
        }
        categories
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

    val selectedCategoryM3uCount = remember(allFolderItems, selectedCategory) {
        if (selectedCategory == "Tümü" || selectedCategory == DiscoveryCatalogs.LIVE_TV_M3U_CATEGORY) {
            0
        } else {
            allFolderItems.firstOrNull { it.name.equals(selectedCategory, ignoreCase = true) }?.m3uCount ?: 0
        }
    }

    val normSearch = ProviderContentMatcher.normalizeForFilter(searchQuery)
    val indexedChannels = remember(channels) {
        channels.map { ch ->
            ch to ProviderContentMatcher.normalizeForFilter("${ch.name} ${ch.category} ${ch.playlistName}")
        }
    }
    val filteredChannels = remember(indexedChannels, selectedCategory, normSearch) {
        indexedChannels.mapNotNull { (channel, searchBlob) ->
            val matchesCategory = when (selectedCategory) {
                "Tümü" -> true
                DiscoveryCatalogs.LIVE_TV_M3U_CATEGORY -> channel.playlistId.isNotBlank()
                else -> channel.category.equals(selectedCategory, ignoreCase = true)
            }
            if (matchesCategory && (normSearch.isBlank() || searchBlob.contains(normSearch))) {
                channel
            } else {
                null
            }
        }.distinctBy { it.id }
    }

    // Horizontal Category/Folder Drag-and-Drop State
    var draggingCategory by remember { mutableStateOf<String?>(null) }
    var categoryDragOffsetX by remember { mutableFloatStateOf(0f) }
    var categoryAutoScrollSpeed by remember { mutableFloatStateOf(0f) }

    fun trySwapDraggedCategory() {
        val activeCat = draggingCategory ?: return
        val visible = categoryRowState.layoutInfo.visibleItemsInfo
        val draggedInfo = visible.firstOrNull { it.key == activeCat } ?: return
        val centerX = draggedInfo.offset + categoryDragOffsetX + draggedInfo.size / 2f
        val targetInfo = visible.firstOrNull { item ->
            item.key != activeCat &&
                item.key != "Tümü" &&
                centerX >= item.offset &&
                centerX <= (item.offset + item.size)
        } ?: return
        val targetCat = targetInfo.key as? String ?: return
        val delta = (targetInfo.offset - draggedInfo.offset).toFloat()
        latestOnMoveCategory(activeCat, targetCat)
        categoryDragOffsetX -= delta
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    }

    LaunchedEffect(draggingCategory) {
        while (draggingCategory != null) {
            val speed = categoryAutoScrollSpeed
            if (speed != 0f) {
                categoryRowState.scrollBy(speed)
                trySwapDraggedCategory()
            }
            delay(16L)
        }
    }

    // Vertical Channel Drag-and-Drop State
    var draggingChannelId by remember { mutableStateOf<String?>(null) }
    var channelDragOffsetY by remember { mutableFloatStateOf(0f) }
    var channelAutoScrollSpeed by remember { mutableFloatStateOf(0f) }
    val latestFavChannelIds by rememberUpdatedState(
        remember(filteredChannels, favoriteKeySet) {
            filteredChannels
                .filter { WatchProgressHelper.extractContentKey(it.streamUrl) in favoriteKeySet }
                .map { it.id }
                .toSet()
        }
    )

    fun trySwapDraggedChannel() {
        val activeId = draggingChannelId ?: return
        val visible = channelListState.layoutInfo.visibleItemsInfo
        val draggedInfo = visible.firstOrNull { it.key == activeId } ?: return
        val centerY = draggedInfo.offset + channelDragOffsetY + draggedInfo.size / 2f
        val activeIsFav = activeId in latestFavChannelIds
        val targetInfo = visible.firstOrNull { item ->
            val candidateId = item.key as? String ?: return@firstOrNull false
            candidateId != activeId &&
                (candidateId in latestFavChannelIds) == activeIsFav &&
                centerY >= item.offset &&
                centerY <= (item.offset + item.size)
        } ?: return
        val targetId = targetInfo.key as? String ?: return
        val delta = (targetInfo.offset - draggedInfo.offset).toFloat()
        latestOnMoveChannel(activeId, targetId)
        channelDragOffsetY -= delta
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    }

    LaunchedEffect(draggingChannelId) {
        while (draggingChannelId != null) {
            val speed = channelAutoScrollSpeed
            if (speed != 0f) {
                channelListState.scrollBy(speed)
                trySwapDraggedChannel()
            }
            delay(16L)
        }
    }

    fun scrollAndFocusChannelIndex(targetIndex: Int): Boolean {
        if (!isTv || filteredChannels.isEmpty()) return false
        val clamped = targetIndex.coerceIn(0, filteredChannels.lastIndex)
        lastFocusedChannelIndex = clamped
        scope.launch {
            runCatching { channelListState.scrollToItem(clamped) }
            repeat(10) { attempt ->
                delay(if (attempt == 0) 35L else 40L)
                val req = channelItemRequesters[clamped]
                if (req != null && req.safeRequestFocus()) {
                    onItemFocused(req)
                    return@launch
                }
            }
        }
        return true
    }

    LaunchedEffect(liveTvReturnScrollNonce, lastLiveTvChannelKey, filteredChannels.size, selectedCategory) {
        if (liveTvReturnScrollNonce <= 0) return@LaunchedEffect
        val targetKey = lastLiveTvChannelKey
        if (targetKey.isNullOrBlank()) {
            onLiveTvReturnScrollConsumed()
            return@LaunchedEffect
        }
        val targetIdx = filteredChannels.indexOfFirst { ch ->
            DiscoveryCatalogs.liveTvChannelStableKey(ch) == targetKey || ch.id == targetKey
        }
        if (targetIdx < 0) {
            val existsInAll = channels.any { ch ->
                DiscoveryCatalogs.liveTvChannelStableKey(ch) == targetKey || ch.id == targetKey
            }
            if (existsInAll && selectedCategory != "Tümü") {
                onSelectCategory("Tümü")
                return@LaunchedEffect
            }
            onLiveTvReturnScrollConsumed()
            return@LaunchedEffect
        }
        lastFocusedChannelIndex = targetIdx
        runCatching { channelListState.scrollToItem(targetIdx) }
        if (isTv) {
            repeat(12) { attempt ->
                delay(if (attempt == 0) 45L else 40L)
                val req = channelItemRequesters[targetIdx]
                if (req != null && req.safeRequestFocus()) {
                    onItemFocused(req)
                    onLiveTvReturnScrollConsumed()
                    return@LaunchedEffect
                }
            }
        }
        onLiveTvReturnScrollConsumed()
    }

    LaunchedEffect(Unit) {
        onRegisterRestoreFocusTop?.invoke {
            if (categoryFirstFocusRequester.safeRequestFocus()) {
                onItemFocused(categoryFirstFocusRequester)
                true
            } else if (m3uFirstFocusRequester.safeRequestFocus()) {
                onItemFocused(m3uFirstFocusRequester)
                true
            } else if (filteredChannels.isNotEmpty()) {
                scrollAndFocusChannelIndex(0)
            } else {
                false
            }
        }
        onRegisterRestoreFocus?.invoke {
            val targetIdx = lastFocusedChannelIndex
                ?: channelListState.firstVisibleItemIndex.takeIf { it in filteredChannels.indices }
                ?: filteredChannels.lastIndex.takeIf { it >= 0 }
            if (targetIdx != null) {
                val req = channelItemRequesters[targetIdx]
                if (req != null && req.safeRequestFocus()) {
                    onItemFocused(req)
                    return@invoke true
                }
                return@invoke scrollAndFocusChannelIndex(targetIdx)
            }
            if (categoryFirstFocusRequester.safeRequestFocus()) {
                onItemFocused(categoryFirstFocusRequester)
                true
            } else if (m3uFirstFocusRequester.safeRequestFocus()) {
                onItemFocused(m3uFirstFocusRequester)
                true
            } else false
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        if (isMultiSelectMode) {
            LiveTvMultiSelectActionBar(
                isTv = isTv,
                selectedCount = selectedChannelIds.size,
                onSelectAll = {
                    if (selectedChannelIds.size == filteredChannels.size) {
                        selectedChannelIds = emptySet()
                    } else {
                        selectedChannelIds = filteredChannels.map { it.id }.toSet()
                    }
                },
                onMove = { dir ->
                    onMoveChannelsBatch(selectedChannelIds.toList(), dir)
                    selectedChannelIds = emptySet()
                    isMultiSelectMode = false
                },
                onDelete = { showMultiDeleteDialog = true },
                onCancel = {
                    selectedChannelIds = emptySet()
                    isMultiSelectMode = false
                }
            )
        }

        // Kişisel M3U / M3U8 Liste & Klasör Yönetim Çubuğu
        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp)
                .onPreviewKeyEvent { ev ->
                    if (isTv && ev.type == KeyEventType.KeyDown) {
                        when (ev.key) {
                            Key.DirectionUp -> onMoveUpToTopBar?.invoke() ?: false
                            Key.DirectionDown -> {
                                categoryFirstFocusRequester.safeRequestFocus()
                                true
                            }
                            else -> false
                        }
                    } else {
                        false
                    }
                },
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            item(key = "m3u_manager_btn") {
                FilledTonalButton(
                    onClick = onOpenM3uManager,
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                    modifier = Modifier
                        .focusRequester(m3uFirstFocusRequester)
                        .tvFocusHighlight(shape = RoundedCornerShape(14.dp))
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.PlaylistAdd,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (userM3uPlaylistsCount > 0) {
                            "M3U Listeleri ($userM3uPlaylistsCount)"
                        } else {
                            "M3U / M3U8 Ekle"
                        },
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            if (allFolderItems.isNotEmpty() || excludedM3uCount > 0 || hiddenDefaultChannelsCount > 0) {
                item(key = "m3u_folders_btn") {
                    OutlinedButton(
                        onClick = { showFolderManagerSheet = true },
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.tvFocusHighlight(shape = RoundedCornerShape(14.dp))
                    ) {
                        Icon(
                            imageVector = Icons.Default.Folder,
                            contentDescription = "Klasörleri Sırala ve Yönet",
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = if (allFolderItems.isNotEmpty()) {
                                "Klasörler (${allFolderItems.size})"
                            } else {
                                "Klasörler"
                            },
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            item(key = "epg_manager_btn") {
                OutlinedButton(
                    onClick = onOpenEpgManager,
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.tvFocusHighlight(shape = RoundedCornerShape(14.dp))
                ) {
                    if (isLoadingEpg) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(14.dp),
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                    } else {
                        Icon(
                            imageVector = Icons.Default.DateRange,
                            contentDescription = "EPG Listelerini Yönet",
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                    }
                    Text(
                        text = if (epgSourcesCount > 0) {
                            "EPG Listeleri ($epgSourcesCount)"
                        } else {
                            "EPG"
                        },
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            if (hiddenDefaultChannelsCount > 0) {
                item(key = "restore_hidden_default_channels_btn") {
                    OutlinedButton(
                        onClick = onRestoreHiddenDefaultChannels,
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.tvFocusHighlight(shape = RoundedCornerShape(14.dp))
                    ) {
                        Icon(
                            imageVector = Icons.Default.Restore,
                            contentDescription = "Gizlenen Varsayılan Kanalları Geri Yükle",
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "Gizlenen Varsayılan Kanalları Geri Yükle ($hiddenDefaultChannelsCount)",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            if (hasRemoteM3uPlaylists) {
                item(key = "m3u_refresh_btn") {
                    OutlinedButton(
                        onClick = onRefreshRemoteM3u,
                        enabled = !isLoadingM3u,
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.tvFocusHighlight(shape = RoundedCornerShape(14.dp))
                    ) {
                        if (isLoadingM3u) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(14.dp),
                                strokeWidth = 2.dp
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Yenileniyor", fontSize = 12.sp)
                        } else {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "M3U Listelerini Yenile",
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Yenile", fontSize = 12.sp)
                        }
                    }
                }
            }
        }

        LazyRow(
            state = categoryRowState,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp)
                .onPreviewKeyEvent { ev ->
                    if (isTv && ev.type == KeyEventType.KeyDown) {
                        when (ev.key) {
                            Key.DirectionUp -> {
                                if (!m3uFirstFocusRequester.safeRequestFocus()) {
                                    onMoveUpToTopBar?.invoke() ?: false
                                } else {
                                    true
                                }
                            }
                            Key.DirectionDown -> {
                                if (filteredChannels.isNotEmpty()) {
                                    scrollAndFocusChannelIndex(0)
                                } else {
                                    onMoveDownToBottomBar?.invoke() ?: false
                                }
                            }
                            else -> false
                        }
                    } else {
                        false
                    }
                }
                .pointerInput(density) {
                    val edgeZonePx = with(density) { 44.dp.toPx() }
                    detectDragGesturesAfterLongPress(
                        onDragStart = { startOffset ->
                            val layoutInfo = categoryRowState.layoutInfo
                            val hitItem = layoutInfo.visibleItemsInfo.firstOrNull { item ->
                                val visualStart = item.offset - layoutInfo.viewportStartOffset
                                startOffset.x.toInt() in visualStart..(visualStart + item.size)
                            }
                            val catKey = hitItem?.key as? String
                            if (catKey != null && catKey != "Tümü") {
                                draggingCategory = catKey
                                categoryDragOffsetX = 0f
                                categoryAutoScrollSpeed = 0f
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            }
                        },
                        onDrag = { change, dragAmount ->
                            if (draggingCategory == null) return@detectDragGesturesAfterLongPress
                            change.consume()
                            categoryDragOffsetX += dragAmount.x
                            val viewportWidth = categoryRowState.layoutInfo.viewportSize.width.toFloat()
                            val px = change.position.x
                            categoryAutoScrollSpeed = when {
                                px < edgeZonePx -> -18f
                                px > (viewportWidth - edgeZonePx) -> 18f
                                else -> 0f
                            }
                            trySwapDraggedCategory()
                        },
                        onDragEnd = {
                            if (draggingCategory != null) {
                                draggingCategory = null
                                categoryDragOffsetX = 0f
                                categoryAutoScrollSpeed = 0f
                                latestOnCommitCategoryOrder()
                            }
                        },
                        onDragCancel = {
                            if (draggingCategory != null) {
                                draggingCategory = null
                                categoryDragOffsetX = 0f
                                categoryAutoScrollSpeed = 0f
                                latestOnCommitCategoryOrder()
                            }
                        }
                    )
                },
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            itemsIndexed(categories, key = { _, cat -> cat }) { catIdx, category ->
                val isSelected = category == selectedCategory
                val isDragging = category == draggingCategory
                val dragScale by animateFloatAsState(
                    targetValue = if (isDragging) 1.08f else 1f,
                    label = "cat_drag_scale_$category"
                )
                FilterChip(
                    selected = isSelected,
                    onClick = { onSelectCategory(category) },
                    label = {
                        Text(
                            text = categoryDisplayLabel(category),
                            fontWeight = if (isSelected || isDragging) FontWeight.Bold else FontWeight.Normal
                        )
                    },
                    border = if (isDragging) {
                        BorderStroke(1.8.dp, MaterialTheme.colorScheme.primary)
                    } else {
                        FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = isSelected
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                        selectedLabelColor = Color.White
                    ),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier
                        .then(if (catIdx == 0) Modifier.focusRequester(categoryFirstFocusRequester) else Modifier)
                        .zIndex(if (isDragging) 20f else 0f)
                        .tvFocusHighlight(shape = RoundedCornerShape(20.dp))
                        .graphicsLayer {
                            translationX = if (isDragging) categoryDragOffsetX else 0f
                            scaleX = dragScale
                            scaleY = dragScale
                            shadowElevation = if (isDragging) 16f else 0f
                        }
                )
            }
        }

        // Seçili M3U klasörünü tek dokunuşla silme çubuğu
        if (selectedCategoryM3uCount > 0) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.28f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.25f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Folder,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "$selectedCategory • $selectedCategoryM3uCount M3U kanalı",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(
                        onClick = { pendingDeleteCategory = selectedCategory to selectedCategoryM3uCount },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier.tvFocusHighlight(shape = RoundedCornerShape(10.dp))
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeleteOutline,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Klasörü Sil", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        if (filteredChannels.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (searchQuery.isNotBlank()) {
                        "\"${searchQuery.trim()}\" için canlı TV kanalı bulunamadı."
                    } else {
                        "Bu kategoride kanal bulunamadı."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        } else {
            LazyColumn(
                state = channelListState,
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(density) {
                        val edgeZonePx = with(density) { 64.dp.toPx() }
                        detectDragGesturesAfterLongPress(
                            onDragStart = { startOffset ->
                                val layoutInfo = channelListState.layoutInfo
                                val hitItem = layoutInfo.visibleItemsInfo.firstOrNull { item ->
                                    val visualTop = item.offset - layoutInfo.viewportStartOffset
                                    startOffset.y.toInt() in visualTop..(visualTop + item.size)
                                }
                                val chId = hitItem?.key as? String
                                if (chId != null) {
                                    draggingChannelId = chId
                                    channelDragOffsetY = 0f
                                    channelAutoScrollSpeed = 0f
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                }
                            },
                            onDrag = { change, dragAmount ->
                                if (draggingChannelId == null) return@detectDragGesturesAfterLongPress
                                change.consume()
                                channelDragOffsetY += dragAmount.y
                                val viewportHeight = channelListState.layoutInfo.viewportSize.height.toFloat()
                                val py = change.position.y
                                channelAutoScrollSpeed = when {
                                    py < edgeZonePx -> -22f
                                    py > (viewportHeight - edgeZonePx) -> 22f
                                    else -> 0f
                                }
                                trySwapDraggedChannel()
                            },
                            onDragEnd = {
                                if (draggingChannelId != null) {
                                    draggingChannelId = null
                                    channelDragOffsetY = 0f
                                    channelAutoScrollSpeed = 0f
                                    latestOnCommitChannelOrder(latestSelectedCategory)
                                }
                            },
                            onDragCancel = {
                                if (draggingChannelId != null) {
                                    draggingChannelId = null
                                    channelDragOffsetY = 0f
                                    channelAutoScrollSpeed = 0f
                                    latestOnCommitChannelOrder(latestSelectedCategory)
                                }
                            }
                        )
                    },
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                itemsIndexed(
                    filteredChannels,
                    key = { _, channel -> channel.id }
                ) { chIdx, channel ->
                    val contentItem = remember(channel) { channel.toContentItem() }
                    val isFav = WatchProgressHelper.extractContentKey(contentItem.detailUrl) in favoriteKeySet
                    val isDragging = channel.id == draggingChannelId
                    val dragScale by animateFloatAsState(
                        targetValue = if (isDragging) 1.03f else 1f,
                        label = "ch_drag_scale_${channel.id}"
                    )
                    val rowRequester = remember(chIdx) { FocusRequester() }
                    DisposableEffect(chIdx) {
                        channelItemRequesters[chIdx] = rowRequester
                        onDispose {
                            if (channelItemRequesters[chIdx] === rowRequester) {
                                channelItemRequesters.remove(chIdx)
                            }
                        }
                    }
                    val channelEpg = remember(channel, liveTvEpgMap) {
                        liveTvEpgMap[DiscoveryCatalogs.liveTvChannelStableKey(channel)]
                    }
                    LiveTvChannelListRow(
                        channel = channel,
                        isFavorite = isFav,
                        epgInfo = channelEpg,
                        epgNowMs = epgNowMs,
                        isDragging = isDragging,
                        isMultiSelectMode = isMultiSelectMode,
                        isSelected = selectedChannelIds.contains(channel.id),
                        onClick = {
                            lastFocusedChannelIndex = chIdx
                            if (isMultiSelectMode) {
                                val nextSet = selectedChannelIds.toMutableSet()
                                if (!nextSet.add(channel.id)) nextSet.remove(channel.id)
                                selectedChannelIds = nextSet
                            } else {
                                onPlayChannel(channel)
                            }
                        },
                        onLongClick = {
                            optionsTargetChannel = channel
                        },
                        onToggleFavorite = { onToggleFavorite(contentItem) },
                        onDeleteChannel = { pendingDeleteChannel = channel },
                        primaryFocusRequester = rowRequester,
                        onRowFocused = {
                            lastFocusedChannelIndex = chIdx
                            onItemFocused(rowRequester)
                        },
                        modifier = Modifier
                            .onPreviewKeyEvent { ev ->
                                if (isTv && ev.type == KeyEventType.KeyDown) {
                                    when (ev.key) {
                                        Key.DirectionDown -> {
                                            if (chIdx < filteredChannels.lastIndex) {
                                                scrollAndFocusChannelIndex(chIdx + 1)
                                            } else {
                                                onMoveDownToBottomBar?.invoke() ?: false
                                            }
                                        }
                                        Key.DirectionUp -> {
                                            if (chIdx > 0) {
                                                scrollAndFocusChannelIndex(chIdx - 1)
                                            } else {
                                                categoryFirstFocusRequester.safeRequestFocus()
                                                true
                                            }
                                        }
                                        else -> false
                                    }
                                } else {
                                    false
                                }
                            }
                            .zIndex(if (isDragging) 20f else 0f)
                            .graphicsLayer {
                                translationY = if (isDragging) channelDragOffsetY else 0f
                                scaleX = dragScale
                                scaleY = dragScale
                                shadowElevation = if (isDragging) 20f else 0f
                            }
                    )
                }
            }
        }
    }

    // Uzun basma kanal seçenekleri menüsü (Favori + Çoklu Seçim + Kanalı Sil)
    optionsTargetChannel?.let { target ->
        val isFavTarget = remember(target, favoriteKeySet) {
            val contentKey = WatchProgressHelper.extractContentKey(target.streamUrl)
            val liveKey = DiscoveryCatalogs.liveTvFavoriteKey(target.streamUrl)
            liveKey in favoriteKeySet || contentKey in favoriteKeySet
        }
        AlertDialog(
            onDismissRequest = { optionsTargetChannel = null },
            title = {
                Text(
                    text = target.name,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            onToggleFavorite(target.toContentItem())
                            optionsTargetChannel = null
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .tvFocusHighlight(shape = RoundedCornerShape(10.dp))
                    ) {
                        Text(if (isFavTarget) "Favorilerden Çıkar" else "Favoriye Ekle")
                    }
                    Button(
                        onClick = {
                            isMultiSelectMode = true
                            selectedChannelIds = setOf(target.id)
                            optionsTargetChannel = null
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .tvFocusHighlight(shape = RoundedCornerShape(10.dp))
                    ) {
                        Text("Çoklu Seçim")
                    }
                    Button(
                        onClick = {
                            pendingDeleteChannel = target
                            optionsTargetChannel = null
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier
                            .fillMaxWidth()
                            .tvFocusHighlight(shape = RoundedCornerShape(10.dp))
                    ) {
                        Text("Kanalı Sil", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(
                    onClick = { optionsTargetChannel = null },
                    modifier = Modifier.tvFocusHighlight(shape = RoundedCornerShape(10.dp))
                ) {
                    Text("Kapat")
                }
            }
        )
    }

    // Çoklu kanal silme onay penceresi
    if (showMultiDeleteDialog) {
        val count = selectedChannelIds.size
        AlertDialog(
            onDismissRequest = { showMultiDeleteDialog = false },
            title = { Text(if (count > 1) "$count Kanalı Sil" else "Kanalı Sil", fontWeight = FontWeight.Bold) },
            text = {
                Text("Seçili $count kanal gizlenecek. İstediğiniz zaman Ayarlar → Canlı TV Ayarları → Gizlenenleri Geri Yükle bölümünden geri getirebilirsiniz.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        val toDelete = filteredChannels.filter { it.id in selectedChannelIds }
                        onDeleteLiveTvChannelsBatch(toDelete)
                        showMultiDeleteDialog = false
                        isMultiSelectMode = false
                        selectedChannelIds = emptySet()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.tvFocusHighlight(shape = RoundedCornerShape(12.dp))
                ) {
                    Text("Sil", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showMultiDeleteDialog = false },
                    modifier = Modifier.tvFocusHighlight(shape = RoundedCornerShape(12.dp))
                ) {
                    Text("İptal")
                }
            }
        )
    }

    // Tek kanal silme onay penceresi (hem M3U hem varsayılan sabit kanallar)
    pendingDeleteChannel?.let { target ->
        val isM3uChannel = target.playlistId.isNotBlank()
        AlertDialog(
            onDismissRequest = { pendingDeleteChannel = null },
            title = { Text("Kanalı Sil", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    if (isM3uChannel) {
                        "\"${target.name}\" kanalını M3U listenizden silmek istiyor musunuz?"
                    } else {
                        "\"${target.name}\" varsayılan kanalını Canlı TV listesinden kalıcı olarak gizlemek istiyor musunuz? İstediğiniz zaman Ayarlar'dan geri yükleyebilirsiniz."
                    }
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteLiveTvChannel(target)
                        pendingDeleteChannel = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.tvFocusHighlight(shape = RoundedCornerShape(12.dp))
                ) {
                    Text("Sil", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { pendingDeleteChannel = null },
                    modifier = Modifier.tvFocusHighlight(shape = RoundedCornerShape(12.dp))
                ) {
                    Text("İptal")
                }
            }
        )
    }

    // Klasör silme onay penceresi
    pendingDeleteCategory?.let { (catName, count) ->
        AlertDialog(
            onDismissRequest = { pendingDeleteCategory = null },
            title = { Text("Klasörü Sil", fontWeight = FontWeight.Bold) },
            text = {
                Text("\"$catName\" klasöründeki $count M3U kanalının tamamını listeden silmek istiyor musunuz? İstediğiniz zaman Klasörler penceresinden geri alabilirsiniz.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteM3uCategory(catName)
                        pendingDeleteCategory = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.tvFocusHighlight(shape = RoundedCornerShape(12.dp))
                ) {
                    Text("Klasörü Sil", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { pendingDeleteCategory = null },
                    modifier = Modifier.tvFocusHighlight(shape = RoundedCornerShape(12.dp))
                ) {
                    Text("İptal")
                }
            }
        )
    }

    // Canlı TV & M3U Klasörleri sürükle-bırak sıralama & silme / geri alma penceresi
    if (showFolderManagerSheet) {
        M3uFolderManagerSheet(
            folders = allFolderItems,
            excludedM3uCount = excludedM3uCount,
            hiddenDefaultChannelsCount = hiddenDefaultChannelsCount,
            onMoveFolder = onMoveCategory,
            onCommitFolderOrder = onCommitCategoryOrder,
            onDeleteFolder = { folderName -> onDeleteM3uCategory(folderName) },
            onRestoreAll = { onRestoreDeletedM3uItems() },
            onRestoreHiddenDefaultChannels = onRestoreHiddenDefaultChannels,
            onDismiss = { showFolderManagerSheet = false }
        )
    }
}

internal data class LiveTvFolderUi(
    val name: String,
    val totalCount: Int,
    val m3uCount: Int
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun M3uFolderManagerSheet(
    folders: List<LiveTvFolderUi>,
    excludedM3uCount: Int,
    hiddenDefaultChannelsCount: Int = 0,
    onMoveFolder: (fromCategory: String, toCategory: String) -> Unit,
    onCommitFolderOrder: () -> Unit,
    onDeleteFolder: (String) -> Unit,
    onRestoreAll: () -> Unit,
    onRestoreHiddenDefaultChannels: () -> Unit = {},
    onDismiss: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val latestOnMoveFolder by rememberUpdatedState(onMoveFolder)
    val latestOnCommitFolderOrder by rememberUpdatedState(onCommitFolderOrder)

    var folderSearch by remember { mutableStateOf("") }
    var lastDeletedFolder by remember { mutableStateOf<String?>(null) }

    val normSearch = ProviderContentMatcher.normalizeForFilter(folderSearch)
    val visibleFolders = remember(folders, normSearch) {
        if (normSearch.isBlank()) {
            folders
        } else {
            folders.filter { folder ->
                ProviderContentMatcher.normalizeForFilter(folder.name).contains(normSearch)
            }
        }
    }

    val folderListState = rememberLazyListState()
    var draggingFolder by remember { mutableStateOf<String?>(null) }
    var folderDragOffsetY by remember { mutableFloatStateOf(0f) }
    var folderAutoScrollSpeed by remember { mutableFloatStateOf(0f) }

    fun trySwapDraggedFolder() {
        val activeFolder = draggingFolder ?: return
        val visible = folderListState.layoutInfo.visibleItemsInfo
        val draggedInfo = visible.firstOrNull { it.key == activeFolder } ?: return
        val centerY = draggedInfo.offset + folderDragOffsetY + draggedInfo.size / 2f
        val targetInfo = visible.firstOrNull { item ->
            item.key != activeFolder &&
                centerY >= item.offset &&
                centerY <= (item.offset + item.size)
        } ?: return
        val targetFolder = targetInfo.key as? String ?: return
        val delta = (targetInfo.offset - draggedInfo.offset).toFloat()
        latestOnMoveFolder(activeFolder, targetFolder)
        folderDragOffsetY -= delta
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    }

    LaunchedEffect(draggingFolder) {
        while (draggingFolder != null) {
            val speed = folderAutoScrollSpeed
            if (speed != 0f) {
                folderListState.scrollBy(speed)
                trySwapDraggedFolder()
            }
            delay(16L)
        }
    }

    val focusManager = LocalFocusManager.current

    AdaptiveSheetContainer(onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 560.dp)
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Folder,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Klasörleri Sırala & Yönet",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${folders.size} klasör • Sıralamak için basılı tutup sürükleyin",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.tvFocusHighlight(shape = CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Kapat",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
                value = folderSearch,
                onValueChange = { folderSearch = it },
                placeholder = { Text("Klasör ara (örn: documentary, spor...)") },
                leadingIcon = {
                    Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                },
                trailingIcon = {
                    if (folderSearch.isNotEmpty()) {
                        IconButton(
                            onClick = { folderSearch = "" },
                            modifier = Modifier.tvFocusHighlight(shape = CircleShape)
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "Temizle", modifier = Modifier.size(16.dp))
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .tvDpadTextFieldNavigation(focusManager)
            )

            if (hiddenDefaultChannelsCount > 0) {
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.35f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Gizlenen Varsayılan Kanalları Geri Yükle ($hiddenDefaultChannelsCount)",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(
                            onClick = onRestoreHiddenDefaultChannels,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                            modifier = Modifier.tvFocusHighlight(shape = RoundedCornerShape(10.dp))
                        ) {
                            Icon(
                                imageVector = Icons.Default.Restore,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Geri Yükle", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            if (excludedM3uCount > 0) {
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (lastDeletedFolder != null) {
                                "\"$lastDeletedFolder\" silindi ($excludedM3uCount gizli kural)"
                            } else {
                                "$excludedM3uCount silinmiş klasör/kanal kuralı var"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(
                            onClick = {
                                lastDeletedFolder = null
                                onRestoreAll()
                            },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                            modifier = Modifier.tvFocusHighlight(shape = RoundedCornerShape(10.dp))
                        ) {
                            Icon(
                                imageVector = Icons.Default.Restore,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Tümünü Geri Al", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            if (visibleFolders.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 28.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (folderSearch.isNotBlank()) {
                            "\"${folderSearch.trim()}\" ile eşleşen klasör bulunamadı."
                        } else {
                            "Aktif M3U klasörü kalmadı."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    state = folderListState,
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .pointerInput(density) {
                            val edgeZonePx = with(density) { 56.dp.toPx() }
                            detectDragGesturesAfterLongPress(
                                onDragStart = { startOffset ->
                                    val layoutInfo = folderListState.layoutInfo
                                    val hitItem = layoutInfo.visibleItemsInfo.firstOrNull { item ->
                                        val visualTop = item.offset - layoutInfo.viewportStartOffset
                                        startOffset.y.toInt() in visualTop..(visualTop + item.size)
                                    }
                                    val folderKey = hitItem?.key as? String
                                    if (folderKey != null) {
                                        draggingFolder = folderKey
                                        folderDragOffsetY = 0f
                                        folderAutoScrollSpeed = 0f
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    }
                                },
                                onDrag = { change, dragAmount ->
                                    if (draggingFolder == null) return@detectDragGesturesAfterLongPress
                                    change.consume()
                                    folderDragOffsetY += dragAmount.y
                                    val viewportHeight = folderListState.layoutInfo.viewportSize.height.toFloat()
                                    val py = change.position.y
                                    folderAutoScrollSpeed = when {
                                        py < edgeZonePx -> -20f
                                        py > (viewportHeight - edgeZonePx) -> 20f
                                        else -> 0f
                                    }
                                    trySwapDraggedFolder()
                                },
                                onDragEnd = {
                                    if (draggingFolder != null) {
                                        draggingFolder = null
                                        folderDragOffsetY = 0f
                                        folderAutoScrollSpeed = 0f
                                        latestOnCommitFolderOrder()
                                    }
                                },
                                onDragCancel = {
                                    if (draggingFolder != null) {
                                        draggingFolder = null
                                        folderDragOffsetY = 0f
                                        folderAutoScrollSpeed = 0f
                                        latestOnCommitFolderOrder()
                                    }
                                }
                            )
                        },
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(visibleFolders, key = { it.name }) { folder ->
                        val folderName = folder.name
                        val isDragging = folderName == draggingFolder
                        val dragScale by animateFloatAsState(
                            targetValue = if (isDragging) 1.03f else 1f,
                            label = "folder_drag_scale_$folderName"
                        )
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isDragging) {
                                MaterialTheme.colorScheme.surfaceVariant
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                            },
                            border = BorderStroke(
                                if (isDragging) 1.8.dp else 1.dp,
                                if (isDragging) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)
                                }
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .zIndex(if (isDragging) 20f else 0f)
                                .graphicsLayer {
                                    translationY = if (isDragging) folderDragOffsetY else 0f
                                    scaleX = dragScale
                                    scaleY = dragScale
                                    shadowElevation = if (isDragging) 18f else 0f
                                }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.DragIndicator,
                                    contentDescription = "Sürükle",
                                    tint = if (isDragging) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
                                    },
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Icon(
                                    imageVector = Icons.Default.Folder,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = folderName,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${folder.totalCount} kanal",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (folder.m3uCount > 0) {
                                    IconButton(
                                        onClick = {
                                            lastDeletedFolder = folderName
                                            onDeleteFolder(folderName)
                                        },
                                        modifier = Modifier.tvFocusHighlight(shape = CircleShape)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Delete,
                                            contentDescription = "$folderName klasörünü sil",
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(20.dp)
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

@Composable
private fun LiveTvChannelListRow(
    channel: LiveTvChannel,
    isFavorite: Boolean,
    epgInfo: ChannelEpgInfo? = null,
    epgNowMs: Long = System.currentTimeMillis(),
    isDragging: Boolean = false,
    isMultiSelectMode: Boolean = false,
    isSelected: Boolean = false,
    onClick: () -> Unit,
    onLongClick: () -> Unit = {},
    onToggleFavorite: () -> Unit,
    onDeleteChannel: (() -> Unit)? = null,
    primaryFocusRequester: FocusRequester = remember { FocusRequester() },
    onRowFocused: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var rowHasFocus by remember { mutableStateOf(false) }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .onFocusChanged { state ->
                rowHasFocus = state.hasFocus
                if (state.hasFocus) {
                    onRowFocused()
                }
            },
        shape = RoundedCornerShape(14.dp),
        color = when {
            isDragging -> MaterialTheme.colorScheme.surfaceVariant
            rowHasFocus -> MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
            else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
        },
        border = BorderStroke(
            if (isDragging) 2.dp else 1.dp,
            if (isDragging) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Ana tıklanabilir / TV'de odaklanabilir kanal gövdesi (sağa basınca Sil / Favori butonlarına geçer)
            Row(
                modifier = Modifier
                    .weight(1f)
                    .focusRequester(primaryFocusRequester)
                    .tvFocusHighlight(
                        shape = RoundedCornerShape(10.dp),
                        scaleFactor = 1.01f,
                        focusedBackgroundColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                    )
                    .clip(RoundedCornerShape(10.dp))
                    .combinedClickable(
                        onClick = onClick,
                        onLongClick = onLongClick
                    )
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (isMultiSelectMode) {
                    if (isSelected) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = "Seçili",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp).padding(end = 4.dp)
                        )
                    } else {
                        Box(modifier = Modifier.padding(end = 4.dp).size(14.dp).border(1.5.dp, MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha=0.5f), CircleShape))
                    }
                } else {
                    Icon(
                        imageVector = Icons.Default.DragIndicator,
                        contentDescription = "Sıralamak için basılı tutup sürükleyin",
                        tint = if (isDragging) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.42f)
                        },
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                // Kanal Logosu (paylaşılan LiveTvChannelLogo + resolveChannelLogoUrl + koyu/nötr kontrastlı kapsül)
                LiveTvChannelLogo(
                    channel = channel,
                    epgInfo = epgInfo,
                    modifier = Modifier.size(width = 64.dp, height = 44.dp),
                    shape = RoundedCornerShape(10.dp),
                    monogramFontSize = 13.sp,
                    logoPadding = 5.dp
                )

                Spacer(modifier = Modifier.width(12.dp))

                // Kanal Adı ve Kategori Bilgisi
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = channel.name,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFFEF4444))
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "CANLI",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFFEF4444)
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                        ) {
                            Text(
                                text = channel.category,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                        if (channel.playlistName.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.16f)
                            ) {
                                Text(
                                    text = channel.playlistName,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.tertiary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }

                    val activeProgram = epgInfo?.activeAt(epgNowMs)
                    if (activeProgram != null) {
                        val nextProgram = epgInfo.upcomingAfter(epgNowMs)
                        val progress = activeProgram.progressAt(epgNowMs)
                        Spacer(modifier = Modifier.height(5.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Şu an yayında: ${activeProgram.title}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.90f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = activeProgram.timeRangeLabel(),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1
                            )
                        }
                        Spacer(modifier = Modifier.height(3.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(3.5.dp)
                                .clip(RoundedCornerShape(50))
                                .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.14f))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(progress)
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(50))
                                    .background(MaterialTheme.colorScheme.primary)
                            )
                        }
                        if (nextProgram != null) {
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Sonraki: ${nextProgram.title} (${nextProgram.timeRangeLabel()})",
                                fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            if (onDeleteChannel != null) {
                IconButton(
                    onClick = onDeleteChannel,
                    modifier = Modifier
                        .size(36.dp)
                        .tvFocusHighlight(shape = CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.Default.DeleteOutline,
                        contentDescription = "Kanalı Sil",
                        tint = MaterialTheme.colorScheme.error.copy(alpha = 0.85f),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            IconButton(
                onClick = onToggleFavorite,
                modifier = Modifier
                    .size(36.dp)
                    .tvFocusHighlight(shape = CircleShape)
            ) {
                Icon(
                    imageVector = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                    contentDescription = "Favori",
                    tint = if (isFavorite) Color(0xFFEF4444) else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }

            Surface(
                onClick = onClick,
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .size(34.dp)
                    .tvFocusHighlight(shape = CircleShape)
            ) {
                Icon(
                    imageVector = Icons.Default.PlayArrow,
                    contentDescription = "İzle",
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier
                        .padding(6.dp)
                        .fillMaxSize()
                )
            }
        }
    }
}

/**
 * Platformlar sekmesi:
 * - Üstte platform kategorileri (Tümü, Global, Yerli, Sinema & Sanat, Spor)
 * - Sadece platform logolarını gösteren, basılı tutup sürükleyerek sırası değiştirilebilen ızgara
 * - Bir logoya tıklandığında altta o platformun başlıca içeriklerini poster kartlarıyla gösterir
 */
@Composable
fun PlatformsTabContent(
    categories: List<String>,
    selectedCategory: String,
    orderedPlatforms: List<StreamingPlatform>,
    selectedPlatform: StreamingPlatform?,
    platformContentState: CatalogUiState,
    searchQuery: String,
    favoriteKeySet: Set<String>,
    onSelectCategory: (String) -> Unit,
    onMovePlatform: (fromId: String, toId: String) -> Unit,
    onCommitPlatformOrder: () -> Unit = {},
    onSelectPlatform: (StreamingPlatform?) -> Unit,
    onRetryPlatformContent: () -> Unit,
    isLoadingMore: Boolean = false,
    hasMorePages: Boolean = false,
    onLoadMore: () -> Unit = {},
    onAiHealRequested: () -> Unit = {},
    onContentItemSelected: (ContentItem) -> Unit,
    onToggleFavorite: (ContentItem) -> Unit,
    platformListState: LazyListState = rememberLazyListState(),
    contentEntryFocusRequester: FocusRequester = remember { FocusRequester() },
    onItemFocused: (FocusRequester) -> Unit = {},
    onRegisterRestoreFocus: (((() -> Boolean) -> Unit))? = null,
    onRegisterRestoreFocusTop: (((() -> Boolean) -> Unit))? = null,
    onMoveUpToTopBar: (() -> Boolean)? = null,
    onMoveDownToBottomBar: (() -> Boolean)? = null
) {
    val context = LocalContext.current
    val isTv = remember(context) { isTelevisionDevice(context) }
    val normSearch = ProviderContentMatcher.normalizeForFilter(searchQuery)

    val platformItemRequesters = remember { mutableStateMapOf<Int, FocusRequester>() }
    var lastFocusedPlatformIndex by remember { mutableStateOf<Int?>(null) }
    val firstPlatformItemFocusRequester = remember { FocusRequester() }
    var pendingFocusToFirstContent by remember { mutableStateOf(false) }

    val selectedPlatformId = selectedPlatform?.id
    val platformItems = (platformContentState as? CatalogUiState.Success)?.items.orEmpty()
    val firstPlatformItemKey = platformItems.firstOrNull()?.let { "${it.id}_${it.detailUrl}" }
    val colsCount = if (isTv) 5 else 3
    val filteredPlatformItems = remember(platformItems, normSearch) {
        if (normSearch.isBlank()) {
            platformItems
        } else {
            platformItems.filter { item ->
                ProviderContentMatcher.normalizeForFilter(item.title).contains(normSearch) ||
                    item.year.contains(normSearch)
            }
        }
    }
    val platformContentRows = remember(filteredPlatformItems, colsCount) {
        filteredPlatformItems.chunked(colsCount)
    }

    val shouldLoadMorePlatform by remember(
        selectedPlatformId,
        filteredPlatformItems.size,
        platformContentRows.size,
        hasMorePages,
        isLoadingMore,
        normSearch
    ) {
        derivedStateOf {
            if (selectedPlatformId == null || !hasMorePages || isLoadingMore || filteredPlatformItems.isEmpty() || normSearch.isNotBlank()) {
                false
            } else {
                val lastVisibleKey = platformListState.layoutInfo.visibleItemsInfo.lastOrNull()?.key as? String
                val lastVisibleRowIdx = if (lastVisibleKey != null && lastVisibleKey.startsWith("plat_row_")) {
                    lastVisibleKey.removePrefix("plat_row_").substringBefore('_').toIntOrNull()
                } else {
                    null
                }
                val thresholdRows = if (isTv) 2 else 3 // son 6-10 öğeye yaklaşınca otomatik tetikle
                if (lastVisibleRowIdx != null) {
                    lastVisibleRowIdx >= (platformContentRows.size - thresholdRows).coerceAtLeast(0)
                } else {
                    val totalLayoutItems = platformListState.layoutInfo.totalItemsCount
                    val lastVisibleIndex = platformListState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
                    totalLayoutItems > 0 && lastVisibleIndex >= (totalLayoutItems - thresholdRows).coerceAtLeast(0)
                }
            }
        }
    }

    LaunchedEffect(shouldLoadMorePlatform) {
        if (shouldLoadMorePlatform) {
            onLoadMore()
        }
    }

    LaunchedEffect(selectedPlatformId, firstPlatformItemKey, platformContentState) {
        if (pendingFocusToFirstContent && platformContentState is CatalogUiState.Success && platformItems.isNotEmpty()) {
            delay(80L)
            runCatching {
                firstPlatformItemFocusRequester.requestFocus()
            }
            pendingFocusToFirstContent = false
        }
    }

    val visiblePlatforms = remember(orderedPlatforms, selectedCategory, normSearch, selectedPlatform) {
        orderedPlatforms.filter { platform ->
            val matchesCat = selectedCategory == "Tümü" ||
                platform.category.equals(selectedCategory, ignoreCase = true)
            // Bir platform seçiliyken arama çubuğu içerikleri filtrelesin, platformlar gizlenmesin
            val matchesQuery = if (selectedPlatform != null || normSearch.isBlank()) {
                true
            } else {
                ProviderContentMatcher.normalizeForFilter(platform.name).contains(normSearch) ||
                    ProviderContentMatcher.normalizeForFilter(platform.category).contains(normSearch)
            }
            matchesCat && matchesQuery
        }
    }

    LaunchedEffect(Unit) {
        onRegisterRestoreFocusTop?.invoke {
            if (contentEntryFocusRequester.safeRequestFocus()) {
                onItemFocused(contentEntryFocusRequester)
                true
            } else false
        }
        onRegisterRestoreFocus?.invoke {
            val targetIdx = lastFocusedPlatformIndex ?: visiblePlatforms.lastIndex.takeIf { it >= 0 }
            if (targetIdx != null) {
                val req = platformItemRequesters[targetIdx]
                if (req != null && req.safeRequestFocus()) {
                    onItemFocused(req)
                    return@invoke true
                }
            }
            if (contentEntryFocusRequester.safeRequestFocus()) {
                onItemFocused(contentEntryFocusRequester)
                true
            } else false
        }
    }

    LazyColumn(
        state = platformListState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        // Platform Kategorileri
        item(key = "platform_categories") {
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
                    .onPreviewKeyEvent { ev ->
                        if (isTv && ev.type == KeyEventType.KeyDown && ev.key == Key.DirectionUp) {
                            onMoveUpToTopBar?.invoke() ?: false
                        } else {
                            false
                        }
                    },
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                itemsIndexed(categories, key = { _, cat -> cat }) { idx, category ->
                    val isSelected = category == selectedCategory
                    FilterChip(
                        selected = isSelected,
                        onClick = { onSelectCategory(category) },
                        label = {
                            Text(
                                text = category,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = Color.White
                        ),
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier
                            .then(if (idx == 0) Modifier.focusRequester(contentEntryFocusRequester) else Modifier)
                            .tvFocusHighlight(shape = RoundedCornerShape(20.dp))
                    )
                }
            }
        }

        // Sürükle-bırak / TV taşıma modu bilgilendirme satırı
        item(key = "platform_drag_hint") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.DragIndicator,
                    contentDescription = null,
                    tint = com.example.falcontv.ui.theme.GlassTheme.AccentCyan,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (isTv) {
                        "Açmak için OK • Sıralamak için OK tuşuna basılı tutup Sol/Sağ kullanın"
                    } else {
                        "İçerikler için logoya dokunun • Sıralamak için basılı tutup sürükleyin"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Yuvarlak Cam Sıralanabilir Platform Logoları Çubuğu
        item(key = "platform_logo_grid") {
            if (visiblePlatforms.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Bu kategoride platform bulunamadı.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                CircularReorderablePlatformBar(
                    platforms = visiblePlatforms,
                    selectedPlatformId = selectedPlatform?.id,
                    isTv = isTv,
                    onSelectPlatform = { platform ->
                        if (isTv) {
                            pendingFocusToFirstContent = true
                        }
                        if (selectedPlatform?.id == platform.id) {
                            onSelectPlatform(null)
                        } else {
                            onSelectPlatform(platform)
                        }
                    },
                    onMovePlatform = onMovePlatform,
                    onCommitPlatformOrder = onCommitPlatformOrder,
                    showReorderHint = false,
                    onMoveUp = { contentEntryFocusRequester.safeRequestFocus() },
                    onMoveDown = {
                        if (selectedPlatform != null && platformItems.isNotEmpty()) {
                            firstPlatformItemFocusRequester.safeRequestFocus()
                        } else {
                            onMoveDownToBottomBar?.invoke() ?: false
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                )
            }
        }

        // Seçili Platformun Başlıca İçerikleri
        if (selectedPlatform == null) {
            item(key = "platform_prompt_card") {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "Platform Seçin",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Başlıca film ve dizilerini görüntülemek için yukarıdan bir platform logosuna dokunun.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        } else {
            item(key = "selected_platform_header_${selectedPlatform.id}") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 12.dp, top = 16.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val headerLogoRes = selectedPlatform.localLogoRes
                        if (headerLogoRes != null) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color.White)
                                    .border(1.dp, Color.White.copy(alpha = 0.2f), RoundedCornerShape(8.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Image(
                                    painter = painterResource(id = headerLogoRes),
                                    contentDescription = selectedPlatform.name,
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(4.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                        } else if (selectedPlatform.logoUrl.isNotBlank()) {
                            AsyncImage(
                                model = selectedPlatform.logoUrl,
                                contentDescription = selectedPlatform.name,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .height(28.dp)
                                    .padding(end = 8.dp)
                            )
                        } else {
                            val headerBrandBg = Color(selectedPlatform.brandColorHex)
                            val headerBrandText = Color(selectedPlatform.accentTextColorHex)
                            Box(
                                modifier = Modifier
                                    .height(34.dp)
                                    .widthIn(min = 42.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(
                                        Brush.linearGradient(
                                            colors = listOf(
                                                headerBrandBg.copy(alpha = 0.96f),
                                                headerBrandBg.copy(alpha = 0.72f)
                                            )
                                        )
                                    )
                                    .border(1.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(8.dp))
                                    .padding(horizontal = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = selectedPlatform.shortMark,
                                    color = headerBrandText,
                                    fontWeight = FontWeight.Black,
                                    fontSize = if (selectedPlatform.shortMark.length <= 4) 12.sp else 9.5.sp,
                                    maxLines = 1
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${selectedPlatform.name} • Başlıca İçerikler",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = selectedPlatform.category,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    IconButton(
                        onClick = { onSelectPlatform(null) },
                        modifier = Modifier.tvFocusHighlight(shape = CircleShape)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Seçimi Kapat",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            when (platformContentState) {
                is CatalogUiState.Loading -> {
                    item(key = "platform_content_loading") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 40.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = "${selectedPlatform.name} içerikleri yükleniyor...",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
                is CatalogUiState.Error -> {
                    item(key = "platform_content_error") {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant
                            ),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = platformContentState.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Button(
                                    onClick = onRetryPlatformContent,
                                    modifier = Modifier.tvFocusHighlight(shape = RoundedCornerShape(12.dp))
                                ) {
                                    Text("Yeniden Dene")
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                OutlinedButton(
                                    onClick = onAiHealRequested,
                                    modifier = Modifier.tvFocusHighlight(shape = RoundedCornerShape(12.dp))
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
                    val filteredContent = filteredPlatformItems

                    if (filteredContent.isEmpty()) {
                        item(key = "platform_content_empty") {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(32.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = if (searchQuery.isNotBlank()) {
                                        "\"${searchQuery.trim()}\" için ${selectedPlatform.name} içeriği bulunamadı."
                                    } else {
                                        "${selectedPlatform.name} için içerik bulunamadı."
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                OutlinedButton(
                                    onClick = onAiHealRequested,
                                    modifier = Modifier.tvFocusHighlight(shape = RoundedCornerShape(12.dp))
                                ) {
                                    Icon(Icons.Default.Build, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("AI ile Kaynağı Onar")
                                }
                            }
                        }
                    } else {
                        val rows = platformContentRows
                        itemsIndexed(
                            items = rows,
                            key = { idx, row -> "plat_row_${idx}_${row.firstOrNull()?.id.orEmpty()}" }
                        ) { rowIdx, rowItems ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 8.dp)
                                    .onPreviewKeyEvent { ev ->
                                        if (isTv && ev.type == KeyEventType.KeyDown &&
                                            ev.key == Key.DirectionDown &&
                                            rowIdx == rows.lastIndex
                                        ) {
                                            if (normSearch.isBlank() && (hasMorePages || isLoadingMore)) {
                                                if (!isLoadingMore) {
                                                    onLoadMore()
                                                }
                                                true
                                            } else {
                                                onMoveDownToBottomBar?.invoke() ?: false
                                            }
                                        } else {
                                            false
                                        }
                                    },
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                rowItems.forEachIndexed { colIdx, item ->
                                    val flatIdx = rowIdx * colsCount + colIdx
                                    val isFav = WatchProgressHelper.extractContentKey(item.detailUrl) in favoriteKeySet
                                    val isFirstItem = rowIdx == 0 && colIdx == 0
                                    FalconPosterCard(
                                        contentItem = item,
                                        isFavorite = isFav,
                                        onClick = { onContentItemSelected(item) },
                                        onToggleFavorite = { onToggleFavorite(item) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .onFocusChanged { focusState ->
                                                if (focusState.hasFocus &&
                                                    normSearch.isBlank() &&
                                                    hasMorePages &&
                                                    !isLoadingMore &&
                                                    flatIdx >= (filteredContent.size - (if (isTv) 10 else 8)).coerceAtLeast(0)
                                                ) {
                                                    onLoadMore()
                                                }
                                            }
                                            .then(if (isFirstItem) Modifier.focusRequester(firstPlatformItemFocusRequester) else Modifier)
                                    )
                                }
                                repeat(colsCount - rowItems.size) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }

                        if (isLoadingMore) {
                            item(key = "platform_pagination_loading") {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 18.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(28.dp),
                                        strokeWidth = 2.5.dp,
                                        color = MaterialTheme.colorScheme.primary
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

/**
 * Sadece platform logolarını 4 sütunlu ızgarada gösteren ve ebeveyn düzeyinde
 * basılı tutup sürükleyerek yeniden sıralamayı destekleyen bileşen.
 * Sürükleme hareketi kapsayıcı Box üzerinde yakalandığı için satır/sütun değişiminde kesilmez.
 */
@Composable
private fun DraggablePlatformLogoGrid(
    platforms: List<StreamingPlatform>,
    selectedPlatformId: String?,
    onSelectPlatform: (StreamingPlatform) -> Unit,
    onMovePlatform: (fromId: String, toId: String) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val currentOnSelect by rememberUpdatedState(onSelectPlatform)
    val currentOnMove by rememberUpdatedState(onMovePlatform)

    var containerCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val tileRects = remember { mutableStateMapOf<String, Rect>() }

    var draggingId by remember { mutableStateOf<String?>(null) }
    var dragPointerPos by remember { mutableStateOf(Offset.Zero) }
    var grabOffsetFromCenter by remember { mutableStateOf(Offset.Zero) }

    // Görünmeyen öğelerin eski dikdörtgenlerini temizle
    LaunchedEffect(platforms) {
        val visibleIds = platforms.map { it.id }.toSet()
        tileRects.keys.filterNot { it in visibleIds }.forEach { tileRects.remove(it) }
    }

    val columns = 4
    val rows = remember(platforms) { platforms.chunked(columns) }

    Box(
        modifier = modifier
            .onGloballyPositioned { containerCoords = it }
            .pointerInput(Unit) {
                detectDragGesturesAfterLongPress(
                    onDragStart = { startPos ->
                        val hitEntry = tileRects.entries.firstOrNull { (_, rect) ->
                            rect.contains(startPos)
                        }
                        if (hitEntry != null) {
                            draggingId = hitEntry.key
                            dragPointerPos = startPos
                            grabOffsetFromCenter = startPos - hitEntry.value.center
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        }
                    },
                    onDrag = { change, dragAmount ->
                        val activeId = draggingId ?: return@detectDragGesturesAfterLongPress
                        change.consume()
                        dragPointerPos += dragAmount

                        val targetEntry = tileRects.entries.firstOrNull { (id, rect) ->
                            id != activeId && rect.contains(dragPointerPos)
                        }
                        if (targetEntry != null) {
                            currentOnMove(activeId, targetEntry.key)
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                    },
                    onDragEnd = {
                        draggingId = null
                    },
                    onDragCancel = {
                        draggingId = null
                    }
                )
            }
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            rows.forEach { rowPlatforms ->
                val rowHasDragged = rowPlatforms.any { it.id == draggingId }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .zIndex(if (rowHasDragged) 10f else 0f),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    rowPlatforms.forEach { platform ->
                        val isDragging = platform.id == draggingId
                        val isSelected = platform.id == selectedPlatformId
                        val currentRect = tileRects[platform.id]
                        val translation = if (isDragging && currentRect != null) {
                            (dragPointerPos - grabOffsetFromCenter) - currentRect.center
                        } else {
                            Offset.Zero
                        }
                        val dragScale by animateFloatAsState(
                            targetValue = if (isDragging) 1.12f else 1f,
                            label = "platform_drag_scale_${platform.id}"
                        )

                        PlatformLogoOnlyTile(
                            platform = platform,
                            isSelected = isSelected,
                            isDragging = isDragging,
                            onClick = { currentOnSelect(platform) },
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1.1f)
                                .zIndex(if (isDragging) 20f else 0f)
                                .onGloballyPositioned { childCoords ->
                                    val parent = containerCoords
                                    if (parent != null && parent.isAttached && childCoords.isAttached) {
                                        tileRects[platform.id] = parent.localBoundingBoxOf(childCoords, false)
                                    }
                                }
                                .graphicsLayer {
                                    translationX = translation.x
                                    translationY = translation.y
                                    scaleX = dragScale
                                    scaleY = dragScale
                                    shadowElevation = if (isDragging) 24f else 0f
                                }
                        )
                    }
                    repeat(columns - rowPlatforms.size) {
                        Spacer(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1.1f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PlatformLogoOnlyTile(
    platform: StreamingPlatform,
    isSelected: Boolean,
    isDragging: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var logoLoaded by remember(platform.logoUrl) { mutableStateOf(false) }
    val brandBg = Color(platform.brandColorHex)
    val brandText = Color(platform.accentTextColorHex)
    val tileShape = RoundedCornerShape(16.dp)
    val borderWidth = if (isSelected || isDragging) 2.5.dp else 1.dp

    val localLogoRes = platform.localLogoRes

    Box(
        modifier = modifier
            .semantics { contentDescription = platform.name }
            .tvFocusHighlight(
                shape = tileShape,
                borderColor = if (localLogoRes != null) MaterialTheme.colorScheme.primary else brandBg,
                borderWidth = 2.5.dp,
                scaleOnFocus = 1.06f,
                glowColor = brandBg
            )
            .clip(tileShape)
            .background(if (localLogoRes != null) Color.White else Color(0xFF14141E))
            .border(
                borderWidth,
                if (isSelected || isDragging) (if (localLogoRes != null) MaterialTheme.colorScheme.primary else brandBg) else Color.White.copy(alpha = 0.15f),
                tileShape
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        if (localLogoRes != null) {
            Image(
                painter = painterResource(id = localLogoRes),
                contentDescription = platform.name,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(8.dp)
            )
        } else {
            if (!logoLoaded) {
                Text(
                    text = platform.shortMark,
                    color = brandText,
                    fontWeight = FontWeight.Black,
                    fontSize = if (platform.shortMark.length <= 2) 22.sp else 15.sp,
                    letterSpacing = 0.5.sp,
                    maxLines = 1,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 6.dp)
                )
            }

            if (platform.logoUrl.isNotBlank()) {
                AsyncImage(
                    model = platform.logoUrl,
                    contentDescription = platform.name,
                    contentScale = ContentScale.Crop,
                    onSuccess = { logoLoaded = true },
                    onError = { logoLoaded = false },
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        // Seçili durum köşe göstergesi
        if (isSelected) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary)
                    .border(1.5.dp, Color.White, CircleShape)
            )
        }
    }
}

private fun ContentItem.isLocalOrigin(): Boolean {
    val cat = category.lowercase(Locale.ROOT)
    val tit = title.lowercase(Locale.ROOT)

    val hasYerliKeyword = cat.contains("yerli") || cat.contains("türkiye") || cat.contains("turkiye") ||
            cat.contains("türk dizisi") || cat.contains("türk filmi") ||
            tit.contains("yerli dizi") || tit.contains("yerli film")

    val isForeignDubSub = cat.contains("tr dublaj") || cat.contains("tr altyazı") ||
            cat.contains("türkçe dublaj") || cat.contains("türkçe altyazı") ||
            tit.contains("tr dublaj") || tit.contains("tr altyazı") ||
            tit.contains("türkçe dublaj") || tit.contains("türkçe altyazı")

    if (hasYerliKeyword) return true
    if (isForeignDubSub) return false
    return false
}

/**
 * Canlı TV XMLTV EPG kaynak yönetimi penceresi:
 * - Birden fazla `.xml` veya `.xml.gz` (GZIP) XMLTV bağlantısı ekleme
 * - Ad / URL görüntüleme, aktif/pasif yapma, silme ve "EPG Yenile" ile anlık güncelleme
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LiveTvEpgManagerSheet(
    sources: List<EpgSource>,
    isLoading: Boolean,
    onAddSource: (name: String, url: String, onResult: (Result<EpgSource>) -> Unit) -> Unit,
    onToggleEnabled: (sourceId: String, enabled: Boolean) -> Unit,
    onDeleteSource: (sourceId: String) -> Unit,
    onRefreshAll: (onResult: (Result<Int>) -> Unit) -> Unit,
    onDismiss: () -> Unit
) {
    val focusManager = LocalFocusManager.current
    val urlInputFocusRequester = remember { FocusRequester() }

    var nameInput by remember { mutableStateOf("") }
    var urlInput by remember { mutableStateOf("") }
    var feedbackError by remember { mutableStateOf<String?>(null) }
    var feedbackSuccess by remember { mutableStateOf<String?>(null) }

    val timeFmt = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }

    LaunchedEffect(Unit) {
        delay(80L)
        urlInputFocusRequester.safeRequestFocus()
    }

    AdaptiveSheetContainer(onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            // Başlık
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.DateRange,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp)
                    )
                    Column {
                        Text(
                            text = if (sources.isNotEmpty()) "EPG Listeleri (${sources.size})" else "EPG Yayın Rehberi",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "XMLTV (.xml / .xml.gz) bağlantıları ekleyin ve yönetin",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.tvFocusHighlight(shape = CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Kapat",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Yeni EPG Bağlantısı Ekleme Formu
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = nameInput,
                        onValueChange = { nameInput = it },
                        label = { Text("EPG Adı (İsteğe Bağlı)") },
                        placeholder = { Text("Örn: Türkiye EPG") },
                        singleLine = true,
                        enabled = !isLoading,
                        modifier = Modifier
                            .fillMaxWidth()
                            .tvFocusHighlight(
                                shape = RoundedCornerShape(6.dp),
                                scaleFactor = 1.01f,
                                includeChildFocus = true
                            )
                    )

                    OutlinedTextField(
                        value = urlInput,
                        onValueChange = {
                            urlInput = it
                            feedbackError = null
                        },
                        label = { Text("XMLTV EPG Linki (.xml veya .xml.gz)") },
                        placeholder = { Text("https://ornek.com/epg.xml.gz") },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Link,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        singleLine = true,
                        enabled = !isLoading,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(urlInputFocusRequester)
                            .tvFocusHighlight(
                                shape = RoundedCornerShape(6.dp),
                                scaleFactor = 1.01f,
                                includeChildFocus = true
                            )
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = {
                                focusManager.clearFocus()
                                feedbackError = null
                                feedbackSuccess = null
                                onAddSource(nameInput, urlInput) { res ->
                                    res.onSuccess { added ->
                                        nameInput = ""
                                        urlInput = ""
                                        feedbackSuccess = "\"${added.name}\" eklendi, yayın rehberi güncelleniyor..."
                                    }.onFailure { err ->
                                        feedbackError = err.message ?: "EPG bağlantısı eklenemedi."
                                    }
                                }
                            },
                            enabled = !isLoading && urlInput.isNotBlank(),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .tvFocusHighlight(shape = RoundedCornerShape(12.dp))
                        ) {
                            Text("EPG Ekle", fontWeight = FontWeight.Bold)
                        }

                        OutlinedButton(
                            onClick = {
                                focusManager.clearFocus()
                                feedbackError = null
                                feedbackSuccess = null
                                onRefreshAll { res ->
                                    res.onSuccess { matched ->
                                        feedbackSuccess = if (matched > 0) {
                                            "EPG güncellendi ($matched kanal eşleşti)."
                                        } else {
                                            "EPG yenilendi, eşleşen aktif program bulunamadı."
                                        }
                                    }.onFailure { err ->
                                        feedbackError = err.message ?: "EPG yenilenemedi."
                                    }
                                }
                            },
                            enabled = !isLoading && sources.any { it.enabled },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.tvFocusHighlight(shape = RoundedCornerShape(12.dp))
                        ) {
                            if (isLoading) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(15.dp),
                                    strokeWidth = 2.dp
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Yenileniyor")
                            } else {
                                Icon(
                                    imageVector = Icons.Default.Refresh,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text("EPG Yenile", fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }

            // Geri Bildirim Mesajı
            if (!feedbackError.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.75f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = feedbackError.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                    )
                }
            } else if (!feedbackSuccess.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.75f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = feedbackSuccess.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = "Kayıtlı EPG Bağlantıları (${sources.size})",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )

            Spacer(modifier = Modifier.height(8.dp))

            if (sources.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Henüz kayıtlı EPG bağlantısı yok. Yukarıdan bir XMLTV (.xml / .xml.gz) adresi ekleyerek kanallarınızda canlı yayın rehberini görebilirsiniz.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            } else {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    sources.forEach { source ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(
                                alpha = if (source.enabled) 0.62f else 0.30f
                            ),
                            border = BorderStroke(
                                1.dp,
                                if (source.enabled) {
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                                } else {
                                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)
                                }
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = source.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = source.url,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    val statusLabel = buildString {
                                        append(if (source.enabled) "Aktif" else "Pasif")
                                        if (source.matchedChannelCount > 0) {
                                            append(" • ${source.matchedChannelCount} kanal eşleşti")
                                        }
                                        if (source.lastUpdatedAt > 0L) {
                                            append(" • Son: ${timeFmt.format(Date(source.lastUpdatedAt))}")
                                        }
                                    }
                                    Text(
                                        text = statusLabel,
                                        fontSize = 11.sp,
                                        color = if (source.enabled) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
                                        },
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                Switch(
                                    checked = source.enabled,
                                    enabled = !isLoading,
                                    onCheckedChange = { checked ->
                                        onToggleEnabled(source.id, checked)
                                    },
                                    modifier = Modifier.tvFocusHighlight(shape = RoundedCornerShape(16.dp))
                                )

                                IconButton(
                                    onClick = { onDeleteSource(source.id) },
                                    enabled = !isLoading,
                                    modifier = Modifier
                                        .size(36.dp)
                                        .tvFocusHighlight(shape = CircleShape)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Delete,
                                        contentDescription = "EPG Bağlantısını Sil",
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(20.dp)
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
