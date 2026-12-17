package com.example.falcontv.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DragIndicator
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.compose.foundation.Image
import androidx.compose.ui.res.painterResource
import coil.compose.AsyncImage
import com.example.falcontv.R
import com.example.falcontv.data.model.ContentItem
import com.example.falcontv.data.model.DiscoveryCatalogs
import com.example.falcontv.data.model.GenreCategory
import com.example.falcontv.data.model.LiveTvChannel
import com.example.falcontv.data.model.StreamingPlatform
import com.example.falcontv.data.model.WatchProgressHelper
import com.example.falcontv.data.scraper.ProviderContentMatcher
import com.example.falcontv.ui.viewmodel.CatalogUiState

/**
 * Film ve Dizi alt sekmeleri için tür bazlı kategori + poster kart ızgarası.
 */
@Composable
fun GenrePosterTabContent(
    genres: List<GenreCategory>,
    selectedGenreId: Int,
    catalogState: CatalogUiState,
    searchQuery: String,
    favoriteKeySet: Set<String>,
    emptyLabel: String,
    onSelectGenre: (Int) -> Unit,
    onRetry: () -> Unit,
    onContentItemSelected: (ContentItem) -> Unit,
    onToggleFavorite: (ContentItem) -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(genres, key = { it.id }) { genre ->
                val isSelected = genre.id == selectedGenreId
                FilterChip(
                    selected = isSelected,
                    onClick = { onSelectGenre(genre.id) },
                    label = {
                        Text(
                            text = genre.name,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                        selectedLabelColor = Color.White
                    ),
                    shape = RoundedCornerShape(20.dp)
                )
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
                            Text(
                                text = "İçerikler Alınamadı",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.error,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = catalogState.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            Button(onClick = onRetry) {
                                Text("Yeniden Dene")
                            }
                        }
                    }
                }
            }
            is CatalogUiState.Success -> {
                val normSearch = ProviderContentMatcher.normalizeForFilter(searchQuery)
                val filteredItems = remember(catalogState.items, normSearch) {
                    if (normSearch.isBlank()) catalogState.items
                    else catalogState.items.filter { item ->
                        ProviderContentMatcher.normalizeForFilter(item.title).contains(normSearch) ||
                            ProviderContentMatcher.normalizeForFilter(item.category).contains(normSearch) ||
                            item.year.contains(normSearch)
                    }
                }

                if (filteredItems.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (searchQuery.isNotBlank()) {
                                "\"${searchQuery.trim()}\" için sonuç bulunamadı."
                            } else {
                                emptyLabel
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 110.dp),
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalArrangement = Arrangement.spacedBy(18.dp)
                    ) {
                        itemsIndexed(
                            filteredItems,
                            key = { idx, item -> "tab_${idx}_${item.id}_${item.detailUrl}" }
                        ) { _, item ->
                            val isFav = WatchProgressHelper.extractContentKey(item.detailUrl) in favoriteKeySet
                            FalconPosterCard(
                                contentItem = item,
                                isFavorite = isFav,
                                onClick = { onContentItemSelected(item) },
                                onToggleFavorite = { onToggleFavorite(item) },
                                modifier = Modifier.fillMaxWidth()
                            )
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
@Composable
fun LiveTvTabContent(
    categories: List<String>,
    selectedCategory: String,
    channels: List<LiveTvChannel>,
    searchQuery: String,
    favoriteKeySet: Set<String>,
    userM3uPlaylistsCount: Int = 0,
    hasRemoteM3uPlaylists: Boolean = false,
    isLoadingM3u: Boolean = false,
    onSelectCategory: (String) -> Unit,
    onPlayChannel: (LiveTvChannel) -> Unit,
    onToggleFavorite: (ContentItem) -> Unit,
    onOpenM3uManager: () -> Unit = {},
    onRefreshRemoteM3u: () -> Unit = {}
) {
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
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Kişisel M3U / M3U8 Liste Yönetim Çubuğu
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilledTonalButton(
                onClick = onOpenM3uManager,
                shape = RoundedCornerShape(14.dp),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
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

            if (hasRemoteM3uPlaylists) {
                OutlinedButton(
                    onClick = onRefreshRemoteM3u,
                    enabled = !isLoadingM3u,
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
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

        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(categories, key = { it }) { category ->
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
                    shape = RoundedCornerShape(20.dp)
                )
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
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                itemsIndexed(
                    filteredChannels,
                    key = { idx, channel -> "ch_${idx}_${channel.id}" }
                ) { _, channel ->
                    val contentItem = remember(channel) { channel.toContentItem() }
                    val isFav = WatchProgressHelper.extractContentKey(contentItem.detailUrl) in favoriteKeySet
                    LiveTvChannelListRow(
                        channel = channel,
                        isFavorite = isFav,
                        onClick = { onPlayChannel(channel) },
                        onToggleFavorite = { onToggleFavorite(contentItem) }
                    )
                }
            }
        }
    }
}

@Composable
private fun LiveTvChannelListRow(
    channel: LiveTvChannel,
    isFavorite: Boolean,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    var logoLoaded by remember(channel.logoUrl) { mutableStateOf(false) }
    val accent = Color(channel.accentHex)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Kanal Logosu
            Box(
                modifier = Modifier
                    .size(width = 64.dp, height = 44.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                accent.copy(alpha = 0.92f),
                                accent.copy(alpha = 0.58f)
                            )
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (!logoLoaded) {
                    val initials = channel.name
                        .split(" ")
                        .filter { it.isNotBlank() }
                        .take(2)
                        .joinToString("") { it.take(1).uppercase() }
                        .ifBlank { "TV" }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Tv,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.85f),
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = initials,
                            color = Color.White,
                            fontWeight = FontWeight.Black,
                            fontSize = 12.sp
                        )
                    }
                }
                if (channel.logoUrl.isNotBlank()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(if (logoLoaded) Color.White.copy(alpha = 0.94f) else Color.Transparent),
                        contentAlignment = Alignment.Center
                    ) {
                        AsyncImage(
                            model = channel.logoUrl,
                            contentDescription = channel.name,
                            contentScale = ContentScale.Fit,
                            onSuccess = { logoLoaded = true },
                            onError = { logoLoaded = false },
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(6.dp)
                        )
                    }
                }
            }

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
            }

            IconButton(
                onClick = onToggleFavorite,
                modifier = Modifier.size(36.dp)
            ) {
                Icon(
                    imageVector = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                    contentDescription = "Favori",
                    tint = if (isFavorite) Color(0xFFEF4444) else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }

            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(34.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.PlayArrow,
                    contentDescription = "İzle",
                    tint = Color.White,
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
    onSelectPlatform: (StreamingPlatform?) -> Unit,
    onRetryPlatformContent: () -> Unit,
    onContentItemSelected: (ContentItem) -> Unit,
    onToggleFavorite: (ContentItem) -> Unit
) {
    val normSearch = ProviderContentMatcher.normalizeForFilter(searchQuery)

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

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        // Platform Kategorileri
        item(key = "platform_categories") {
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(categories, key = { it }) { category ->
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
                        shape = RoundedCornerShape(20.dp)
                    )
                }
            }
        }

        // Sürükle-bırak bilgilendirme satırı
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
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "İçerikler için logoya dokunun • Sıralamak için basılı tutup sürükleyin",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Sadece Logolardan Oluşan Sürüklenebilir Platform Izgarası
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
                DraggablePlatformLogoGrid(
                    platforms = visiblePlatforms,
                    selectedPlatformId = selectedPlatform?.id,
                    onSelectPlatform = { platform ->
                        if (selectedPlatform?.id == platform.id) {
                            onSelectPlatform(null)
                        } else {
                            onSelectPlatform(platform)
                        }
                    },
                    onMovePlatform = onMovePlatform,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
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
                    IconButton(onClick = { onSelectPlatform(null) }) {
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
                                Button(onClick = onRetryPlatformContent) {
                                    Text("Yeniden Dene")
                                }
                            }
                        }
                    }
                }
                is CatalogUiState.Success -> {
                    val filteredContent = if (normSearch.isBlank()) {
                        platformContentState.items
                    } else {
                        platformContentState.items.filter { item ->
                            ProviderContentMatcher.normalizeForFilter(item.title).contains(normSearch) ||
                                item.year.contains(normSearch)
                        }
                    }

                    if (filteredContent.isEmpty()) {
                        item(key = "platform_content_empty") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(32.dp),
                                contentAlignment = Alignment.Center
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
                            }
                        }
                    } else {
                        val rows = filteredContent.chunked(3)
                        itemsIndexed(
                            items = rows,
                            key = { idx, row -> "plat_row_${idx}_" + row.joinToString("_") { it.id } }
                        ) { _, rowItems ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                rowItems.forEach { item ->
                                    val isFav = WatchProgressHelper.extractContentKey(item.detailUrl) in favoriteKeySet
                                    FalconPosterCard(
                                        contentItem = item,
                                        isFavorite = isFav,
                                        onClick = { onContentItemSelected(item) },
                                        onToggleFavorite = { onToggleFavorite(item) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                repeat(3 - rowItems.size) {
                                    Spacer(modifier = Modifier.weight(1f))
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
    val currentPlatforms by rememberUpdatedState(platforms)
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
                detectTapGestures(
                    onTap = { tapPos ->
                        val hitId = tileRects.entries.firstOrNull { (_, rect) ->
                            rect.contains(tapPos)
                        }?.key
                        val tappedPlatform = hitId?.let { id ->
                            currentPlatforms.firstOrNull { it.id == id }
                        }
                        if (tappedPlatform != null) {
                            currentOnSelect(tappedPlatform)
                        }
                    }
                )
            }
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
    modifier: Modifier = Modifier
) {
    var logoLoaded by remember(platform.logoUrl) { mutableStateOf(false) }
    val brandBg = Color(platform.brandColorHex)
    val brandText = Color(platform.accentTextColorHex)
    val borderColor = when {
        isDragging -> MaterialTheme.colorScheme.primary
        isSelected -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
    }
    val borderWidth = if (isSelected || isDragging) 2.5.dp else 1.dp

    val localLogoRes = when (platform.id) {
        "tod" -> R.drawable.logo_bein_tod
        "blutv" -> R.drawable.logo_hbo_max
        else -> null
    }

    Box(
        modifier = modifier
            .semantics { contentDescription = platform.name }
            .clip(RoundedCornerShape(16.dp))
            .background(brandBg)
            .border(borderWidth, borderColor, RoundedCornerShape(16.dp)),
        contentAlignment = Alignment.Center
    ) {
        if (localLogoRes != null) {
            Image(
                painter = painterResource(id = localLogoRes),
                contentDescription = platform.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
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
