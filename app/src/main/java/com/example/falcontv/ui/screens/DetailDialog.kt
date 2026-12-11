package com.example.falcontv.ui.screens

import android.content.Intent
import android.net.Uri
import android.view.ViewGroup
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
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
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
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
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import com.example.falcontv.data.model.ContentDetail
import com.example.falcontv.data.model.ContentItem
import com.example.falcontv.data.model.Episode

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ContentDetailScreen(
    detail: ContentDetail,
    onPlayEpisode: (Episode) -> Unit,
    onDismiss: () -> Unit,
    onSelectSimilarContent: ((ContentItem) -> Unit)? = null
) {
    val context = LocalContext.current
    var isAddedToList by remember { mutableStateOf(false) }
    var episodeSearchQuery by remember { mutableStateOf("") }
    var isTrailerDialogOpen by remember { mutableStateOf(false) }

    val isSeries = detail.isSeries || detail.episodes.size > 1

    val sectionTabs = if (isSeries) {
        listOf("Bölümler", "Oyuncular", "Fragmanlar", "Benzerler", "Detaylar")
    } else {
        listOf("Oyuncular", "Fragmanlar", "Benzerler", "Detaylar")
    }

    var activeTab by remember(detail) {
        mutableStateOf(if (isSeries) "Bölümler" else "Oyuncular")
    }

    val displayCast = detail.cast
    val displaySimilarItems = detail.similarItems

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0A0A0F))
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize()
        ) {
            // 1. BACKDROP & HERO AREA (NUVIO-ONE STYLE)
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(390.dp)
                ) {
                    if (detail.posterUrl.isNotBlank() || detail.backdropUrl.isNotBlank()) {
                        AsyncImage(
                            model = if (detail.backdropUrl.isNotBlank()) detail.backdropUrl else detail.posterUrl,
                            contentDescription = detail.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    // Multi-stop Vignette Gradient to pure deep dark background
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color.Black.copy(alpha = 0.2f),
                                        Color.Black.copy(alpha = 0.5f),
                                        Color(0xFF0A0A0F).copy(alpha = 0.95f),
                                        Color(0xFF0A0A0F)
                                    )
                                )
                            )
                    )

                    // Floating Title & Badges Header
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(horizontal = 20.dp, vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = detail.title.uppercase(),
                            fontSize = 26.sp,
                            fontWeight = FontWeight.Black,
                            color = Color.White,
                            lineHeight = 30.sp,
                            letterSpacing = 1.2.sp,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )

                        // NUVIO-ONE RATING BADGES (IMDb, TMDb, Age, Status)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(bottom = 10.dp)
                        ) {
                            // IMDb Badge
                            Surface(
                                color = Color(0xFFF5C518),
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                ) {
                                    Icon(
                                        Icons.Default.Star,
                                        contentDescription = "IMDb",
                                        tint = Color.Black,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Text(
                                        text = "${detail.imdbRating} IMDb",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp,
                                        color = Color.Black
                                    )
                                }
                            }

                            // TMDb Badge
                            Surface(
                                color = Color(0xFF01B4E4),
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = "${detail.tmdbRating} TMDb",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                )
                            }

                            // Age Rating Badge
                            Surface(
                                color = Color.Transparent,
                                shape = RoundedCornerShape(6.dp),
                                modifier = Modifier.border(1.dp, Color(0xFFFF4757), RoundedCornerShape(6.dp))
                            ) {
                                Text(
                                    text = detail.ageRating,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp,
                                    color = Color(0xFFFF4757),
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                )
                            }

                            // Status Badge
                            Surface(
                                color = Color(0xFF10B981).copy(alpha = 0.2f),
                                shape = RoundedCornerShape(6.dp),
                                modifier = Modifier.border(1.dp, Color(0xFF10B981), RoundedCornerShape(6.dp))
                            ) {
                                Text(
                                    text = detail.status.uppercase(),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp,
                                    color = Color(0xFF10B981),
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                )
                            }
                        }

                        // GENRE CHIPS ROW
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(bottom = 6.dp)
                        ) {
                            items(detail.genres) { genre ->
                                Surface(
                                    color = Color(0xFF1E1E2C),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text(
                                        text = genre,
                                        fontSize = 11.sp,
                                        color = Color(0xFFDDD6FE),
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 2. MAIN PLAY & ACTION BUTTONS ROW
            item {
                Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)) {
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
                            .height(52.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Default.PlayArrow,
                                contentDescription = "Oynat",
                                tint = Color.Black,
                                modifier = Modifier.size(26.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isSeries) {
                                    val code = detail.episodes.firstOrNull()?.episodeCode?.ifBlank { "S1 B1" } ?: "S1 B1"
                                    "$code Oynat"
                                } else {
                                    "OYNAT"
                                },
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                color = Color.Black
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // ACTION ICON BUTTONS (Favoriler, Fragman, İndir, Paylaş, Bir daha gösterme)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Favoriler / Listem
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Surface(
                                shape = CircleShape,
                                color = if (isAddedToList) Color(0xFF8B5CF6) else Color(0xFF1E1E2C),
                                modifier = Modifier
                                    .size(46.dp)
                                    .clickable {
                                        isAddedToList = !isAddedToList
                                        val msg = if (isAddedToList) "${detail.title} favorilere eklendi" else "${detail.title} favorilerden çıkarıldı"
                                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                    }
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                    Icon(
                                        imageVector = if (isAddedToList) Icons.Default.Check else Icons.Default.Add,
                                        contentDescription = "Favori",
                                        tint = Color.White,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text("Listem", fontSize = 11.sp, color = Color.Gray)
                        }

                        // Fragman İzle
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Surface(
                                shape = CircleShape,
                                color = Color(0xFF1E1E2C),
                                modifier = Modifier
                                    .size(46.dp)
                                    .clickable { isTrailerDialogOpen = true }
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                    Icon(
                                        Icons.Default.Movie,
                                        contentDescription = "Fragman",
                                        tint = Color(0xFFFF4757),
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text("Fragman", fontSize = 11.sp, color = Color.Gray)
                        }

                        // İndir
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Surface(
                                shape = CircleShape,
                                color = Color(0xFF1E1E2C),
                                modifier = Modifier
                                    .size(46.dp)
                                    .clickable {
                                        Toast.makeText(context, "${detail.title} indirme kuyruğuna alındı", Toast.LENGTH_SHORT).show()
                                    }
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                    Icon(
                                        Icons.Default.FileDownload,
                                        contentDescription = "İndir",
                                        tint = Color.White,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text("İndir", fontSize = 11.sp, color = Color.Gray)
                        }

                        // Paylaş
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Surface(
                                shape = CircleShape,
                                color = Color(0xFF1E1E2C),
                                modifier = Modifier
                                    .size(46.dp)
                                    .clickable {
                                        val sendIntent = Intent().apply {
                                            action = Intent.ACTION_SEND
                                            putExtra(Intent.EXTRA_TEXT, "FalconTV'de harika bir içerik: ${detail.title}")
                                            type = "text/plain"
                                        }
                                        context.startActivity(Intent.createChooser(sendIntent, "FalconTV Paylaş"))
                                    }
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                    Icon(
                                        Icons.AutoMirrored.Filled.OpenInNew,
                                        contentDescription = "Paylaş",
                                        tint = Color.White,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text("Paylaş", fontSize = 11.sp, color = Color.Gray)
                        }

                        // Bir daha gösterme
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Surface(
                                shape = CircleShape,
                                color = Color(0xFF1E1E2C),
                                modifier = Modifier
                                    .size(46.dp)
                                    .clickable {
                                        Toast.makeText(context, "${detail.title} gizlendi", Toast.LENGTH_SHORT).show()
                                        onDismiss()
                                    }
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                    Icon(
                                        Icons.Default.VisibilityOff,
                                        contentDescription = "Gizle",
                                        tint = Color.White,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text("Gizle", fontSize = 11.sp, color = Color.Gray)
                        }
                    }
                }
            }

            // 3. SYNOPSIS (SUMMARY DESCRIPTION)
            item {
                Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp)) {
                    Text(
                        text = "${detail.year} • ${detail.duration} • ${detail.country}",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF8B5CF6)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = if (detail.description.isNotBlank()) detail.description else "Falcon TV özel koleksiyonundan sürükleyici bir yapım. Sinematik atmosferi ve güçlü hikayesiyle keyifli seyirler dileriz!",
                        fontSize = 13.sp,
                        color = Color(0xFFD0D0D0),
                        lineHeight = 20.sp
                    )
                }
            }

            // 4. NUVIO-ONE STYLE INTERACTIVE SECTION TAB BAR
            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(vertical = 12.dp)
                ) {
                    items(sectionTabs) { tab ->
                        val isSelected = activeTab == tab
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = if (isSelected) Color(0xFF8B5CF6) else Color(0xFF1E1E2C),
                            modifier = Modifier.clickable { activeTab = tab }
                        ) {
                            Text(
                                text = tab,
                                color = if (isSelected) Color.White else Color.LightGray,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                fontSize = 13.sp,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }

            // 5. BÖLÜMLER SEKSİYONU (SADECE DİZİLER İÇİN)
            if (isSeries && activeTab == "Bölümler") {
                item {
                    Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Bölümler",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Text(
                                text = "${detail.episodes.size} Bölüm",
                                fontSize = 12.sp,
                                color = Color.Gray
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))

                        if (detail.episodes.size > 5) {
                            OutlinedTextField(
                                value = episodeSearchQuery,
                                onValueChange = { episodeSearchQuery = it },
                                placeholder = { Text("Bölümlerde ara...", fontSize = 12.sp, color = Color.Gray) },
                                leadingIcon = {
                                    Icon(
                                        Icons.Default.Search,
                                        contentDescription = null,
                                        tint = Color.Gray,
                                        modifier = Modifier.size(18.dp)
                                    )
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = Color(0xFF8B5CF6),
                                    unfocusedBorderColor = Color(0xFF2E2E3E),
                                    focusedContainerColor = Color(0xFF14141E),
                                    unfocusedContainerColor = Color(0xFF14141E)
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                        }
                    }
                }

                item {
                    val filteredEpisodes = detail.episodes.filter { ep ->
                        ep.title.contains(episodeSearchQuery, ignoreCase = true) ||
                                ep.episodeCode.contains(episodeSearchQuery, ignoreCase = true)
                    }

                    if (filteredEpisodes.isNotEmpty()) {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 20.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            items(filteredEpisodes) { ep ->
                                Card(
                                    modifier = Modifier
                                        .width(260.dp)
                                        .clickable { onPlayEpisode(ep) },
                                    colors = CardDefaults.cardColors(containerColor = Color(0xFF14141E)),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Column {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(140.dp)
                                                .background(Color(0xFF1E1E2C))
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
                                                color = Color.Black.copy(alpha = 0.65f),
                                                shape = CircleShape,
                                                modifier = Modifier.align(Alignment.Center)
                                            ) {
                                                Icon(
                                                    Icons.Default.PlayArrow,
                                                    contentDescription = "Oynat",
                                                    tint = Color.White,
                                                    modifier = Modifier.padding(10.dp).size(24.dp)
                                                )
                                            }

                                            if (ep.episodeCode.isNotBlank()) {
                                                Surface(
                                                    color = Color(0xFF8B5CF6),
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
                                            }
                                        }

                                        Column(modifier = Modifier.padding(12.dp)) {
                                            Text(
                                                text = ep.title,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 14.sp,
                                                color = Color.White,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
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
                    }
                }
            }

            // 6. OYUNCULAR SEKSİYONU (CAST SECTION)
            if (activeTab == "Oyuncular" || (isSeries && activeTab == "Bölümler")) {
                item {
                    Column(modifier = Modifier.padding(top = 22.dp)) {
                        Text(
                            text = "Oyuncular ve Kadro",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
                        )

                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 20.dp),
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            items(displayCast) { actor ->
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.width(86.dp)
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = Color(0xFF1E1E2C),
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
            }

            // 7. FRAGMANLAR SEKSİYONU (TRAILERS SECTION)
            if (activeTab == "Fragmanlar" || (isSeries && activeTab == "Bölümler")) {
                item {
                    Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 22.dp)) {
                        Text(
                            text = "Resmi Fragmanlar",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.height(12.dp))

                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { isTrailerDialogOpen = true },
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = Color(0xFF14141E))
                        ) {
                            Column {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(170.dp)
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
                                            .padding(10.dp)
                                    ) {
                                        Text(
                                            text = "HD 4K",
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 10.sp,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }

                                    Surface(
                                        color = Color.Black.copy(alpha = 0.7f),
                                        shape = CircleShape,
                                        modifier = Modifier.align(Alignment.Center)
                                    ) {
                                        Icon(
                                            Icons.Default.PlayArrow,
                                            contentDescription = "Oynat",
                                            tint = Color.White,
                                            modifier = Modifier.padding(12.dp).size(28.dp)
                                        )
                                    }
                                }
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Text(
                                        text = "${detail.title} - Orijinal Tanıtım Fragmanı",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        color = Color.White
                                    )
                                    Text(
                                        text = "Falcon TV Özel Çözünürlük • ${detail.year}",
                                        fontSize = 12.sp,
                                        color = Color.Gray
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 8. DAHA FAZLA BENZER İÇERİK (MORE LIKE THIS SECTION)
            if (activeTab == "Benzerler" || (isSeries && activeTab == "Bölümler")) {
                item {
                    Column(modifier = Modifier.padding(top = 10.dp)) {
                        Text(
                            text = "Daha Fazla Benzer İçerik",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
                        )

                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 20.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            items(displaySimilarItems) { similar ->
                                Card(
                                    modifier = Modifier
                                        .width(130.dp)
                                        .clickable {
                                            onSelectSimilarContent?.invoke(similar)
                                        },
                                    colors = CardDefaults.cardColors(containerColor = Color(0xFF14141E)),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Column {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(180.dp)
                                                .background(Color(0xFF1E1E2C))
                                        ) {
                                            if (similar.posterUrl.isNotBlank()) {
                                                AsyncImage(
                                                    model = similar.posterUrl,
                                                    contentDescription = similar.title,
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier.fillMaxSize()
                                                )
                                            }
                                        }
                                        Column(modifier = Modifier.padding(8.dp)) {
                                            Text(
                                                text = similar.title,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 12.sp,
                                                color = Color.White,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = similar.year,
                                                fontSize = 11.sp,
                                                color = Color.Gray
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 9. DİZİ / FİLM DETAYLARI TABLOSU (META DETAILS TABLE)
            if (activeTab == "Detaylar" || (isSeries && activeTab == "Bölümler")) {
                item {
                    Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 22.dp)) {
                        Text(
                            text = "Yapım Detayları",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.height(14.dp))

                        DetailTableRow(label = "Yayın Durumu", value = detail.status)
                        HorizontalDivider(color = Color(0xFF1E1E2C))
                        DetailTableRow(label = "Yayın Yılı", value = detail.year)
                        HorizontalDivider(color = Color(0xFF1E1E2C))
                        DetailTableRow(label = "Süre", value = detail.duration)
                        HorizontalDivider(color = Color(0xFF1E1E2C))
                        DetailTableRow(label = "Yönetmen", value = detail.director)
                        HorizontalDivider(color = Color(0xFF1E1E2C))
                        DetailTableRow(label = "Menşe Ülke", value = detail.country)
                        HorizontalDivider(color = Color(0xFF1E1E2C))
                        DetailTableRow(label = "Platform", value = "Falcon TV VIP")

                        Spacer(modifier = Modifier.height(40.dp))
                    }
                }
            }
        }

        // FLOATING BACK BUTTON AT TOP-LEFT OVER BACKDROP
        IconButton(
            onClick = onDismiss,
            modifier = Modifier
                .padding(16.dp)
                .statusBarsPadding()
                .background(Color.Black.copy(alpha = 0.6f), CircleShape)
        ) {
            Icon(
                Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Geri",
                tint = Color.White
            )
        }

        // EMBEDDED IN-APP TRAILER PLAYER DIALOG (YOUTUBE REKLAMSIZ GÖMÜLÜ OYNATICI)
        if (isTrailerDialogOpen) {
            val trailerEmbedUrl = remember(detail) {
                if (detail.trailerUrl.isNotBlank() && (detail.trailerUrl.contains("youtube.com") || detail.trailerUrl.contains("youtu.be"))) {
                    if (detail.trailerUrl.contains("embed/")) {
                        detail.trailerUrl
                    } else if (detail.trailerUrl.contains("v=")) {
                        val key = detail.trailerUrl.substringAfter("v=").substringBefore("&")
                        "https://www.youtube-nocookie.com/embed/$key?autoplay=1&playsinline=1&rel=0"
                    } else {
                        val key = detail.trailerUrl.substringAfterLast("/")
                        "https://www.youtube-nocookie.com/embed/$key?autoplay=1&playsinline=1&rel=0"
                    }
                } else if (detail.trailerUrl.startsWith("http")) {
                    detail.trailerUrl
                } else {
                    "https://www.youtube-nocookie.com/embed?listType=search&list=${Uri.encode(detail.title + " fragman")}&autoplay=1"
                }
            }

            Dialog(onDismissRequest = { isTrailerDialogOpen = false }) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = Color(0xFF14141E),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(8.dp)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${detail.title} - Fragman",
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = { isTrailerDialogOpen = false }) {
                                Icon(Icons.Default.Close, contentDescription = "Kapat", tint = Color.White)
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(230.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color.Black)
                        ) {
                            AndroidView(
                                factory = { ctx ->
                                    WebView(ctx).apply {
                                        layoutParams = ViewGroup.LayoutParams(
                                            ViewGroup.LayoutParams.MATCH_PARENT,
                                            ViewGroup.LayoutParams.MATCH_PARENT
                                        )
                                        settings.apply {
                                            javaScriptEnabled = true
                                            domStorageEnabled = true
                                            mediaPlaybackRequiresUserGesture = false
                                            mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
                                            userAgentString = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Safari/537.36"
                                        }
                                        webChromeClient = WebChromeClient()
                                        webViewClient = WebViewClient()
                                        loadUrl(trailerEmbedUrl)
                                    }
                                },
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                }
            }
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
