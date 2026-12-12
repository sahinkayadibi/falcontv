package com.example.falcontv.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import androidx.compose.foundation.Image
import androidx.compose.ui.res.painterResource
import com.example.falcontv.R
import com.example.falcontv.data.model.ContentItem
import com.example.falcontv.data.model.SiteProvider
import com.example.falcontv.data.model.WatchProgress
import com.example.falcontv.data.model.WatchProgressHelper
import com.example.falcontv.ui.viewmodel.CatalogUiState
import kotlinx.coroutines.launch
import java.util.Locale

import com.example.falcontv.ui.viewmodel.MainViewModel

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
    onClearError: () -> Unit
) {
    val selectedCategory by viewModel.selectedCategory.collectAsState()
    val activeMainTab by viewModel.activeMainTab.collectAsState()
    val isFolderViewMode by viewModel.isFolderViewMode.collectAsState()
    val activeFolder by viewModel.activeFolder.collectAsState()

    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(
                drawerContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.95f),
                modifier = Modifier.width(260.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxHeight()
                        .padding(vertical = 24.dp, horizontal = 12.dp)
                ) {
                        // App Logo / Title
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = 32.dp, start = 8.dp)) {
                            Image(
                                painter = painterResource(id = R.drawable.ic_launcher_foreground),
                                contentDescription = "Falcon TV Logo",
                                modifier = Modifier
                                    .size(36.dp)
                                    .padding(end = 8.dp)
                            )
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(end = 8.dp)
                            ) {
                                Text(
                                    text = "FALCON",
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    fontWeight = FontWeight.Black,
                                    color = Color.White,
                                    fontSize = 11.sp,
                                    letterSpacing = 1.sp
                                )
                            }
                            Text(
                                text = "TV",
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground,
                                fontSize = 16.sp
                            )
                        }

                    // Menu Items
                    val menuItems = listOf(
                        Triple("Tümü", Icons.Default.Home) { viewModel.setActiveMainTab("Tümü") },
                        Triple("Canlı TV", Icons.Default.Tv) { viewModel.setActiveMainTab("Canlı TV") },
                        Triple("Film", Icons.Default.Movie) { viewModel.setActiveMainTab("Film") },
                        Triple("Dizi", Icons.Default.VideoLibrary) { viewModel.setActiveMainTab("Dizi") },
                        Triple("Görünüm", if (isFolderViewMode) Icons.Default.GridView else Icons.Default.Folder) { viewModel.setFolderViewMode(!isFolderViewMode) },
                        Triple("Eklentiler", Icons.Default.Extension) { onOpenProviderManager() },
                        Triple("Yenile", Icons.Default.Refresh) { onRefresh() },
                        Triple("Ayarlar", Icons.Default.Settings) { onOpenSourceDialog() }
                    )

                    menuItems.forEach { (title, icon, action) ->
                        NavigationDrawerItem(
                            selected = activeMainTab == title,
                            onClick = {
                                action()
                                scope.launch { drawerState.close() }
                            },
                            icon = {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = title,
                                    tint = if (activeMainTab == title) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            },
                            label = { Text(text = title) },
                            colors = NavigationDrawerItemDefaults.colors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f),
                                unselectedContainerColor = Color.Transparent,
                            ),
                            modifier = Modifier.padding(bottom = 8.dp)
                        )
                    }
                }
            }
        }
    ) {
        // Main Content Area
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text(activeMainTab, fontWeight = FontWeight.Bold) },
                    navigationIcon = {
                        IconButton(onClick = { scope.launch { drawerState.open() } }) {
                            Icon(Icons.Default.Menu, contentDescription = "Menü")
                        }
                    },
                    actions = {
                        IconButton(onClick = { viewModel.setFolderViewMode(!isFolderViewMode) }) {
                            Icon(if (isFolderViewMode) Icons.Default.GridView else Icons.Default.Folder, contentDescription = "Görünüm")
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
                )
            },
            containerColor = MaterialTheme.colorScheme.background
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    // Active Provider / Folder Banner
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp)
                            .clickable { onOpenProviderManager() },
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(8.dp)
                                ) {}
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (activeFolder != null) "Klasör: $activeFolder" else "Kaynak: ${activeProvider?.name ?: "Tümü (Seçiniz)"}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onBackground,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }

                            if (activeFolder != null) {
                                TextButton(
                                    onClick = { viewModel.setActiveFolder(null) },
                                    contentPadding = PaddingValues(0.dp)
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
                            } else {
                                Text(
                                    text = if (isFolderViewMode) "Klasör Modu" else "Tüm Liste",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    // Search Bar
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = onSearchQueryChanged,
                        placeholder = { Text("Kanal, film veya klasör ara...", color = MaterialTheme.colorScheme.onSurfaceVariant) },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.surfaceVariant,
                            focusedContainerColor = MaterialTheme.colorScheme.surface,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surface
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp)
                    )

                    // Catalog State Processing
                    when (catalogState) {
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
                                            text = catalogState.message,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Spacer(modifier = Modifier.height(16.dp))
                                        Row {
                                            Button(
                                                onClick = onRefresh,
                                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                                            ) {
                                                Text("Yeniden Dene")
                                            }
                                            Spacer(modifier = Modifier.width(8.dp))
                                            OutlinedButton(onClick = onOpenProviderManager) {
                                                Text("Kaynak Seç")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        is CatalogUiState.Success -> {
                            val allItems = if (selectedCategory == "❤️ Favori") favoriteItems else catalogState.items

                            // FILTER BY MAIN TAB (Live TV vs Movie vs Series) using keywords/heuristics based on category names
                            val mainTabItems = remember(allItems, activeMainTab) {
                                if (activeMainTab == "Tümü" || selectedCategory == "❤️ Favori") {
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
                            val dynamicCategories = remember(mainTabItems) {
                                val cats = mutableListOf("Tümü", "❤️ Favori")
                                val uniqueCats = mainTabItems.map { it.category.ifBlank { "Genel" } }.distinct()
                                cats.addAll(uniqueCats)
                                cats
                            }

                            // Category Pills Row
                            LazyRow(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(dynamicCategories) { cat ->
                                    val isSelected = (cat == selectedCategory && activeFolder == null)
                                    FilterChip(
                                        selected = isSelected,
                                        onClick = {
                                            viewModel.setSelectedCategory(cat)
                                        },
                                        label = { Text(cat, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                                            selectedLabelColor = Color.White
                                        ),
                                        shape = RoundedCornerShape(20.dp)
                                    )
                                }
                            }

                            // TURKISH CASE-INSENSITIVE SEARCH & FILTERING LOGIC
                            val trLocale = Locale.forLanguageTag("tr-TR")
                            val normSearch = searchQuery.trim().lowercase(trLocale)

                            val filteredItems = mainTabItems.filter { item ->
                                val currentCat = item.category.ifBlank { "Genel" }
                                val matchesFolder = if (activeFolder != null) currentCat.equals(activeFolder, ignoreCase = true)
                                else if (selectedCategory == "Tümü" || selectedCategory == "❤️ Favori") true
                                else currentCat.equals(selectedCategory, ignoreCase = true)

                                val matchesSearch = if (normSearch.isBlank()) true else {
                                    item.title.lowercase(trLocale).contains(normSearch) ||
                                    currentCat.lowercase(trLocale).contains(normSearch)
                                }

                                if (normSearch.isNotBlank()) matchesSearch else (matchesFolder && matchesSearch)
                            }

                            // FOLDER GRID VIEW MODE
                            if (isFolderViewMode && activeFolder == null && searchQuery.isBlank() && selectedCategory != "❤️ Favori") {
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
                                        Text(
                                            text = if (selectedCategory == "❤️ Favori") "Henüz favorilere eklenmiş kanal/film yok." else "Aramanıza uygun yayın bulunamadı.",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                } else if (activeMainTab == "Tümü" && searchQuery.isBlank() && selectedCategory == "Tümü") {
                                    // NETFLIX STYLE HORIZONTAL ROWS
                                    val groupedItems = remember(filteredItems) {
                                        filteredItems.groupBy { it.category.ifBlank { "Genel" } }
                                    }
                                    LazyColumn(
                                        modifier = Modifier.fillMaxSize(),
                                        contentPadding = PaddingValues(bottom = 24.dp)
                                    ) {
                                        if (continueWatchingItems.isNotEmpty()) {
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
                                                        color = Color.White
                                                    )
                                                    Text(
                                                        text = "${continueWatchingItems.size} içerik",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.primary,
                                                        fontWeight = FontWeight.SemiBold
                                                    )
                                                }
                                                LazyRow(
                                                    contentPadding = PaddingValues(horizontal = 16.dp),
                                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                                ) {
                                                    items(
                                                        continueWatchingItems,
                                                        key = { "cw_${it.contentKey}_${it.episodeKey}" }
                                                    ) { progress ->
                                                        ContinueWatchingCard(
                                                            progress = progress,
                                                            onClick = { onResumeWatchProgress(progress) },
                                                            onRemove = { onRemoveContinueWatching(progress) }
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
                                                        color = Color.White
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
                                                    items(catItems, key = { it.detailUrl + it.title }) { item ->
                                                        val isFav = favoriteItems.any { it.detailUrl == item.detailUrl }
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
                                        items(filteredItems, key = { it.detailUrl + it.title }) { item ->
                                            val isFav = favoriteItems.any { it.detailUrl == item.detailUrl }
                                            val isTv = activeMainTab == "Canlı TV" || item.category.lowercase().contains("tv") || item.category.lowercase().contains("canlı") || item.category.lowercase().contains("haber") || item.category.lowercase().contains("spor") || item.category.lowercase().contains("belgesel") || item.category.lowercase().contains("çocuk") || item.category.lowercase().contains("ulusal")
                                            if (isTv) {
                                                ChannelCard(
                                                    contentItem = item,
                                                    isFavorite = isFav,
                                                    onClick = { onContentItemSelected(item) },
                                                    onToggleFavorite = { onToggleFavorite(item) },
                                                    modifier = Modifier.fillMaxWidth()
                                                )
                                            } else {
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
                }

                // Stream / Detail Loading Overlay
                if (isLoadingDetail || isExtractingStream) {
                    Surface(
                        modifier = Modifier.fillMaxSize(),
                        color = Color.Black.copy(alpha = 0.7f)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Card(
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surface
                                ),
                                shape = RoundedCornerShape(16.dp),
                                elevation = CardDefaults.cardElevation(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(24.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(36.dp),
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Spacer(modifier = Modifier.width(16.dp))
                                    Text(
                                        if (isLoadingDetail) "Kanal yükleniyor..." else "Video bağlantısı ayıklanıyor...",
                                        color = MaterialTheme.colorScheme.onSurface,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                        }
                    }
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
    var isFocused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (isFocused) 1.05f else 1f,
        animationSpec = tween(durationMillis = 300),
        label = "scale_anim"
    )

    Card(
        modifier = modifier
            .scale(scale)
            .onFocusChanged { isFocused = it.isFocused }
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

@Composable
fun FalconPosterCard(
    contentItem: ContentItem,
    isFavorite: Boolean,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    modifier: Modifier = Modifier
) {
    var isFocused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (isFocused) 1.05f else 1f,
        animationSpec = tween(durationMillis = 300),
        label = "scale_anim"
    )

    Column(
        modifier = modifier
            .scale(scale)
            .onFocusChanged { isFocused = it.isFocused }
            .clickable { onClick() }
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(175.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
        ) {
            if (contentItem.posterUrl.isNotBlank()) {
                AsyncImage(
                    model = contentItem.posterUrl,
                    contentDescription = contentItem.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }

            IconButton(
                onClick = onToggleFavorite,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(4.dp)
                    .size(32.dp)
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
            color = Color.White
        )

        Text(
            text = if (contentItem.year.isNotBlank()) contentItem.year else "2026",
            fontSize = 12.sp,
            color = Color(0xFF9E9E9E),
            maxLines = 1
        )
    }
}

@Composable
fun ContinueWatchingCard(
    progress: WatchProgress,
    onClick: () -> Unit,
    onRemove: () -> Unit
) {
    Column(
        modifier = Modifier
            .width(196.dp)
            .clickable { onClick() }
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(114.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0xFF1A1A26))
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
            color = Color.White,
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
            color = Color(0xFFB0B0C0),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
