package com.example.falcontv.ui.screens

import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.falcontv.data.model.CastMember
import com.example.falcontv.data.model.ContentDetail
import com.example.falcontv.data.model.Episode

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ContentDetailScreen(
    detail: ContentDetail,
    onPlayEpisode: (Episode) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var isAddedToList by remember { mutableStateOf(false) }
    var episodeSearchQuery by remember { mutableStateOf("") }

    val sampleCast = if (detail.cast.isNotEmpty()) detail.cast else listOf(
        CastMember("Serkan Çayoğlu", "Sultan Mehmed", "https://image.tmdb.org/t/p/w185/eQ1Y11rO3J8Gv67aJ17pX123.jpg"),
        CastMember("Ertuğrul Postoğlu", "İshak Paşa", "https://image.tmdb.org/t/p/w185/87x19Y12398413aP.jpg"),
        CastMember("Ali Sinan Demir", "Kurtçu Doğan", "https://image.tmdb.org/t/p/w185/55Y18745aP12.jpg"),
        CastMember("Recep Çavdar", "Saruca Paşa", "https://image.tmdb.org/t/p/w185/90x187aP.jpg")
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize()
        ) {
            // 1. BACKDROP & HERO TITLE AREA
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(380.dp)
                ) {
                    if (detail.posterUrl.isNotBlank()) {
                        AsyncImage(
                            model = if (detail.backdropUrl.isNotBlank()) detail.backdropUrl else detail.posterUrl,
                            contentDescription = detail.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    // Fading gradient to pure black
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color.Black.copy(alpha = 0.3f),
                                        Color.Black.copy(alpha = 0.5f),
                                        Color.Black
                                    )
                                )
                            )
                    )

                    // Floating Title & Category in Header
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(horizontal = 20.dp, vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = detail.title.uppercase(),
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Black,
                            color = Color.White,
                            lineHeight = 28.sp,
                            letterSpacing = 1.sp,
                            modifier = Modifier.padding(bottom = 6.dp)
                        )
                        Text(
                            text = detail.category,
                            fontSize = 13.sp,
                            color = Color(0xFFB0B0B0),
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            // 2. MAIN PRIMARY PLAY BUTTON
            item {
                Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
                    Button(
                        onClick = {
                            if (detail.episodes.isNotEmpty()) {
                                onPlayEpisode(detail.episodes.first())
                            } else {
                                onPlayEpisode(Episode(title = detail.title, url = detail.posterUrl))
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color.White),
                        shape = RoundedCornerShape(30.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.PlayArrow, contentDescription = "Oynat", tint = Color.Black, modifier = Modifier.size(24.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("S1 B1 oynat", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = Color.Black)
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    // 3. ACTION BUTTONS ROW (a. İndir, b. Paylaş/Dışarı Aç, c. Bir daha gösterme, d. Listeye ekle)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // a. İndir
                        Surface(
                            shape = CircleShape,
                            color = Color(0xFF2B2B2B),
                            modifier = Modifier
                                .size(48.dp)
                                .clickable {
                                    Toast.makeText(context, "${detail.title} indirme listesine eklendi", Toast.LENGTH_SHORT).show()
                                }
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                Icon(Icons.Default.FileDownload, contentDescription = "İndir", tint = Color.White, modifier = Modifier.size(22.dp))
                            }
                        }

                        // b. Paylaş / Dışarı Aç
                        Surface(
                            shape = CircleShape,
                            color = Color(0xFF2B2B2B),
                            modifier = Modifier
                                .size(48.dp)
                                .clickable {
                                    val sendIntent: Intent = Intent().apply {
                                        action = Intent.ACTION_SEND
                                        putExtra(Intent.EXTRA_TEXT, "FalconTV ile izle: ${detail.title}")
                                        type = "text/plain"
                                    }
                                    context.startActivity(Intent.createChooser(sendIntent, "Paylaş"))
                                }
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = "Paylaş", tint = Color.White, modifier = Modifier.size(22.dp))
                            }
                        }

                        // c. Bir daha gösterme
                        Surface(
                            shape = CircleShape,
                            color = Color(0xFF2B2B2B),
                            modifier = Modifier
                                .size(48.dp)
                                .clickable {
                                    Toast.makeText(context, "${detail.title} gizlendi", Toast.LENGTH_SHORT).show()
                                    onDismiss()
                                }
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                Icon(Icons.Default.VisibilityOff, contentDescription = "Bir daha gösterme", tint = Color.White, modifier = Modifier.size(22.dp))
                            }
                        }

                        // d. Listeye ekle / Favori
                        Surface(
                            shape = CircleShape,
                            color = Color(0xFF2B2B2B),
                            modifier = Modifier
                                .size(48.dp)
                                .clickable {
                                    isAddedToList = !isAddedToList
                                    val msg = if (isAddedToList) "${detail.title} listeye eklendi" else "${detail.title} listeden çıkarıldı"
                                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                }
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                Icon(
                                    imageVector = if (isAddedToList) Icons.Default.Check else Icons.Default.Add,
                                    contentDescription = "Listeye ekle",
                                    tint = if (isAddedToList) Color.Green else Color.White,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }
                }
            }

            // 4. OYUNCULAR (CAST SECTION)
            item {
                Column(modifier = Modifier.padding(top = 20.dp)) {
                    Text(
                        text = "Oyuncular",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
                    )

                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        items(sampleCast) { actor ->
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.width(90.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = Color(0xFF2B2B2B),
                                    modifier = Modifier.size(72.dp)
                                ) {
                                    AsyncImage(
                                        model = actor.imageUrl,
                                        contentDescription = actor.name,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = actor.name,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = actor.character,
                                    fontSize = 11.sp,
                                    color = Color.Gray,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            // 5. META INFO & DESCRIPTION
            item {
                Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 20.dp)) {
                    Text(
                        text = "${detail.year} - ${detail.duration}",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Yönetmen: ${detail.director}",
                        fontSize = 13.sp,
                        color = Color(0xFFB0B0B0)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = if (detail.description.isNotBlank()) detail.description else "Tarihin akışını değiştiren büyük lider Sultan Mehmed'in mücadelesi ve yaşadığı dönemin atmosferiyle büyülenmeye hazır olun!",
                        fontSize = 13.sp,
                        color = Color(0xFFD0D0D0),
                        lineHeight = 19.sp
                    )
                }
            }

            // 6. SEZONLAR & BÖLÜMLER (SEASON & EPISODES SECTION)
            item {
                Column(modifier = Modifier.padding(horizontal = 20.dp)) {
                    Text(
                        text = "1. sezon",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    // Episode Search Bar
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = episodeSearchQuery,
                            onValueChange = { episodeSearchQuery = it },
                            placeholder = { Text("Başlığı, konuyu veya n...", fontSize = 12.sp, color = Color.Gray) },
                            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = Color.Gray, modifier = Modifier.size(18.dp)) },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = Color(0xFF444444),
                                unfocusedBorderColor = Color(0xFF222222),
                                focusedContainerColor = Color(0xFF181818),
                                unfocusedContainerColor = Color(0xFF181818)
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFF2B2B2B),
                            modifier = Modifier
                                .height(46.dp)
                                .clickable { }
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 14.dp)) {
                                Text("Git", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            }
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFF2B2B2B),
                            modifier = Modifier
                                .height(46.dp)
                                .clickable { }
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
                                Text("Düzenlemek", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        val epCount = if (detail.episodes.isNotEmpty()) detail.episodes.size else 94
                        Text("$epCount / $epCount bölüm", fontSize = 12.sp, color = Color.Gray)
                        Text("Bölüm: İlten sonuncuya", fontSize = 12.sp, color = Color.Gray)
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                }
            }

            // EPISODES HORIZONTAL CARDS
            item {
                val displayEpisodes = if (detail.episodes.isNotEmpty()) detail.episodes else listOf(
                    Episode(title = "Genç Sultan", url = "", episodeCode = "S1 B1", duration = "2s 42dk", airDate = "27 Şubat 2024"),
                    Episode(title = "Korsanlar", url = "", episodeCode = "S1 B2", duration = "2s 25dk", airDate = "5 Mart 2024")
                )

                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    items(displayEpisodes) { ep ->
                        Card(
                            modifier = Modifier
                                .width(260.dp)
                                .clickable { onPlayEpisode(ep) },
                            colors = CardDefaults.cardColors(containerColor = Color(0xFF1A1A1A)),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Column {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(140.dp)
                                        .background(Color.DarkGray)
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
                                        color = Color.Black.copy(alpha = 0.75f),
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

                                    Column(
                                        modifier = Modifier
                                            .align(Alignment.BottomStart)
                                            .padding(10.dp)
                                    ) {
                                        Text(
                                            text = ep.title,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 15.sp,
                                            color = Color.White
                                        )
                                        Text(
                                            text = "${detail.title} ${ep.title} Özeti...",
                                            fontSize = 11.sp,
                                            color = Color.LightGray,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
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

            // 7. FRAGMANLAR (TRAILERS SECTION)
            item {
                Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 20.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Fragmanlar", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = Color(0xFF222222)
                        ) {
                            Text("Trailer ∨", color = Color.White, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF181818))
                    ) {
                        Column {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(160.dp)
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
                                        .padding(8.dp)
                                ) {
                                    Text("TRT 1", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 10.sp, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                                }
                            }
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text("${detail.title} Fragman Yakında!", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color.White)
                                Text(detail.year, fontSize = 11.sp, color = Color.Gray)
                            }
                        }
                    }
                }
            }

            // 8. DİZİ DETAYLARI (DETAILS TABLE AT BOTTOM)
            item {
                Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)) {
                    Text("Dizi detayları", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    Spacer(modifier = Modifier.height(14.dp))

                    DetailTableRow(label = "Durum", value = detail.status)
                    HorizontalDivider(color = Color(0xFF222222))
                    DetailTableRow(label = "Yayın bilgisi", value = detail.year)
                    HorizontalDivider(color = Color(0xFF222222))
                    DetailTableRow(label = "Süre", value = detail.duration)
                    HorizontalDivider(color = Color(0xFF222222))
                    DetailTableRow(label = "Menşe ülke", value = detail.country)

                    Spacer(modifier = Modifier.height(40.dp))
                }
            }
        }

        // FLOATING BACK BUTTON AT TOP-LEFT
        IconButton(
            onClick = onDismiss,
            modifier = Modifier
                .padding(16.dp)
                .statusBarsPadding()
                .background(Color.Black.copy(alpha = 0.6f), CircleShape)
        ) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Geri", tint = Color.White)
        }
    }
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
