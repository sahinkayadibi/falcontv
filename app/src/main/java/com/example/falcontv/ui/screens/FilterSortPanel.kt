package com.example.falcontv.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.falcontv.data.model.DiscoveryCatalogs
import com.example.falcontv.data.model.GenreCategory
import com.example.falcontv.ui.viewmodel.FilterSortState
import com.example.falcontv.ui.viewmodel.SortOrder
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FilterSortPanel(
    isTv: Boolean,
    genres: List<GenreCategory>,
    filterState: FilterSortState,
    onDismiss: () -> Unit,
    onUpdateFilter: ((FilterSortState) -> FilterSortState) -> Unit,
    onClearFilter: () -> Unit
) {
    val req = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        delay(100)
        req.safeRequestFocus()
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(if (isTv) 0.6f else 0.95f)
                .fillMaxHeight(0.85f)
                .padding(16.dp),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
            ) {
                Text(
                    text = "Filtrele ve Sırala",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(16.dp))

                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    item {
                        Text("Sıralama", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(8.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(SortOrder.entries) { order ->
                                FilterChip(
                                    selected = filterState.sortOrder == order,
                                    onClick = { onUpdateFilter { it.copy(sortOrder = order) } },
                                    label = { Text(order.label) },
                                    modifier = Modifier.tvFocusHighlight()
                                )
                            }
                        }
                    }

                    item {
                        Text("Tür (Çoklu Seçim)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(8.dp))
                        val selectableGenres = genres.filter { it.id != 0 }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(selectableGenres) { genre ->
                                val isSelected = genre.id in filterState.selectedGenres
                                FilterChip(
                                    selected = isSelected,
                                    onClick = {
                                        onUpdateFilter {
                                            val newSet = if (isSelected) it.selectedGenres - genre.id else it.selectedGenres + genre.id
                                            it.copy(selectedGenres = newSet)
                                        }
                                    },
                                    label = { Text(genre.name) },
                                    modifier = Modifier.tvFocusHighlight()
                                )
                            }
                        }
                    }

                    item {
                        Text("IMDb Puanı (Min)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(8.dp))
                        val ratings = listOf(0.0, 5.0, 6.0, 7.0, 8.0, 9.0)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(ratings) { rating ->
                                FilterChip(
                                    selected = filterState.minRating == rating,
                                    onClick = { onUpdateFilter { it.copy(minRating = rating) } },
                                    label = { Text(if (rating == 0.0) "Tümü" else "$rating+") },
                                    modifier = Modifier.tvFocusHighlight()
                                )
                            }
                        }
                    }

                    item {
                        Text("Platform (İsteğe Bağlı)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(8.dp))
                        val platforms = DiscoveryCatalogs.DEFAULT_PLATFORMS
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(platforms) { platform ->
                                val isSelected = platform.id in filterState.selectedPlatforms
                                FilterChip(
                                    selected = isSelected,
                                    onClick = {
                                        onUpdateFilter {
                                            val newSet = if (isSelected) it.selectedPlatforms - platform.id else it.selectedPlatforms + platform.id
                                            it.copy(selectedPlatforms = newSet)
                                        }
                                    },
                                    label = { Text(platform.name) },
                                    modifier = Modifier.tvFocusHighlight()
                                )
                            }
                        }
                    }

                    item {
                        Text("Yapım Yılı", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(8.dp))
                        val years = listOf("Tümü", "2024+", "2024", "2023", "2020 Sonrası", "2010 Öncesi")
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(years) { yearLabel ->
                                val isSelected = when (yearLabel) {
                                    "Tümü" -> filterState.minYear == null && filterState.maxYear == null
                                    "2024+" -> filterState.minYear == 2024 && filterState.maxYear == null
                                    "2024" -> filterState.minYear == 2024 && filterState.maxYear == 2024
                                    "2023" -> filterState.minYear == 2023 && filterState.maxYear == 2023
                                    "2020 Sonrası" -> filterState.minYear == 2020 && filterState.maxYear == null
                                    "2010 Öncesi" -> filterState.minYear == null && filterState.maxYear == 2010
                                    else -> false
                                }
                                FilterChip(
                                    selected = isSelected,
                                    onClick = {
                                        onUpdateFilter {
                                            when (yearLabel) {
                                                "Tümü" -> it.copy(minYear = null, maxYear = null)
                                                "2024+" -> it.copy(minYear = 2024, maxYear = null)
                                                "2024" -> it.copy(minYear = 2024, maxYear = 2024)
                                                "2023" -> it.copy(minYear = 2023, maxYear = 2023)
                                                "2020 Sonrası" -> it.copy(minYear = 2020, maxYear = null)
                                                "2010 Öncesi" -> it.copy(minYear = null, maxYear = 2010)
                                                else -> it
                                            }
                                        }
                                    },
                                    label = { Text(yearLabel) },
                                    modifier = Modifier.tvFocusHighlight()
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(
                        onClick = onClearFilter,
                        modifier = Modifier.tvFocusHighlight()
                    ) {
                        Text("Temizle", color = MaterialTheme.colorScheme.error)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = onDismiss,
                        modifier = Modifier
                            .focusRequester(req)
                            .tvFocusHighlight()
                    ) {
                        Text("Uygula / Kapat")
                    }
                }
            }
        }
    }
}
