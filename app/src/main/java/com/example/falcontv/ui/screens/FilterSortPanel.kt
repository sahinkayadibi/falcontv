package com.example.falcontv.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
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
import com.example.falcontv.ui.viewmodel.OriginFilter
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

                val chipColors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                    selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary
                )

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
                                    colors = chipColors,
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
                                    colors = chipColors,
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
                                    colors = chipColors,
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
                                    colors = chipColors,
                                    modifier = Modifier.tvFocusHighlight()
                                )
                            }
                        }
                    }

                    item {
                        Text("Yapım / Menşei", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(8.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(OriginFilter.entries) { origin ->
                                FilterChip(
                                    selected = filterState.originFilter == origin,
                                    onClick = { onUpdateFilter { it.copy(originFilter = origin) } },
                                    label = { Text(origin.label) },
                                    colors = chipColors,
                                    modifier = Modifier.tvFocusHighlight()
                                )
                            }
                        }
                    }

                    item {
                        Text("Yapım Yılı", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(8.dp))
                        val years = listOf("Tümü", "2025+", "2024", "2020-2023", "2010-2019", "2010 Öncesi")
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(years) { yearLabel ->
                                val isSelected = when (yearLabel) {
                                    "Tümü" -> filterState.minYear == null && filterState.maxYear == null
                                    "2025+" -> filterState.minYear == 2025 && filterState.maxYear == null
                                    "2024" -> filterState.minYear == 2024 && filterState.maxYear == 2024
                                    "2020-2023" -> filterState.minYear == 2020 && filterState.maxYear == 2023
                                    "2010-2019" -> filterState.minYear == 2010 && filterState.maxYear == 2019
                                    "2010 Öncesi" -> filterState.minYear == null && filterState.maxYear == 2009
                                    else -> false
                                }
                                FilterChip(
                                    selected = isSelected,
                                    onClick = {
                                        onUpdateFilter {
                                            when (yearLabel) {
                                                "Tümü" -> it.copy(minYear = null, maxYear = null)
                                                "2025+" -> it.copy(minYear = 2025, maxYear = null)
                                                "2024" -> it.copy(minYear = 2024, maxYear = 2024)
                                                "2020-2023" -> it.copy(minYear = 2020, maxYear = 2023)
                                                "2010-2019" -> it.copy(minYear = 2010, maxYear = 2019)
                                                "2010 Öncesi" -> it.copy(minYear = null, maxYear = 2009)
                                                else -> it
                                            }
                                        }
                                    },
                                    label = { Text(yearLabel) },
                                    colors = chipColors,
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
