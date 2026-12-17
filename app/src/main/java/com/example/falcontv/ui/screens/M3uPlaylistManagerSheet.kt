package com.example.falcontv.ui.screens

import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.falcontv.data.model.UserM3uPlaylist
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class M3uInputMode {
    URL,
    FILE,
    TEXT
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun M3uPlaylistManagerSheet(
    playlists: List<UserM3uPlaylist>,
    isLoading: Boolean,
    onAddFromUrl: (name: String, url: String, onResult: (Result<UserM3uPlaylist>) -> Unit) -> Unit,
    onAddFromUri: (name: String, uri: Uri, fallbackFileName: String, onResult: (Result<UserM3uPlaylist>) -> Unit) -> Unit,
    onAddFromContent: (name: String, content: String, onResult: (Result<UserM3uPlaylist>) -> Unit) -> Unit,
    onRefreshPlaylist: (playlistId: String, onResult: (Result<Int>) -> Unit) -> Unit,
    onToggleEnabled: (playlistId: String, enabled: Boolean) -> Unit,
    onDeletePlaylist: (playlistId: String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val scope = rememberCoroutineScope()
    val urlChipFocusRequester = remember { FocusRequester() }

    var inputMode by remember { mutableStateOf(M3uInputMode.URL) }
    var nameInput by remember { mutableStateOf("") }
    var urlInput by remember { mutableStateOf("") }
    var rawTextInput by remember { mutableStateOf("") }
    var isReadingFile by remember { mutableStateOf(false) }
    var feedbackError by remember { mutableStateOf<String?>(null) }
    var feedbackSuccess by remember { mutableStateOf<String?>(null) }

    val busy = isLoading || isReadingFile

    LaunchedEffect(Unit) {
        delay(80L)
        urlChipFocusRequester.safeRequestFocus()
    }

    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            isReadingFile = true
            feedbackError = null
            feedbackSuccess = null
            try {
                val fileName = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                            ?.use { cursor ->
                                if (cursor.moveToFirst()) cursor.getString(0) else null
                            }
                    }.getOrNull()
                        ?.substringBeforeLast('.')
                        ?.trim()
                        .orEmpty()
                }

                onAddFromUri(nameInput, uri, fileName) { res ->
                    res.onSuccess { added ->
                        feedbackError = null
                        feedbackSuccess = "\"${added.name}\" eklendi (${added.channelCount} kanal)."
                        nameInput = ""
                    }.onFailure { err ->
                        feedbackSuccess = null
                        feedbackError = err.message ?: "M3U dosyası ayrıştırılamadı."
                    }
                }
            } catch (e: Exception) {
                feedbackError = "Dosya okuma hatası: ${e.localizedMessage ?: "Bilinmeyen hata"}"
            } finally {
                isReadingFile = false
            }
        }
    }

    AdaptiveSheetContainer(onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.PlaylistAdd,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "Kişisel M3U / M3U8 Listeleri",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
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

            Spacer(modifier = Modifier.height(6.dp))

            // Cloud Sync Info Banner
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.CloudSync,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Kendi M3U / M3U8 linklerini ekle; URL listeleri Falcon Bulut üzerinden telefon, tablet ve Fire TV arasında otomatik eşitlenir.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Mode switcher chips: URL / Dosya / Metin
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = inputMode == M3uInputMode.URL,
                    onClick = {
                        inputMode = M3uInputMode.URL
                        feedbackError = null
                    },
                    leadingIcon = { Icon(Icons.Default.Link, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text("URL Ekle", fontSize = 12.sp, maxLines = 1) },
                    modifier = Modifier
                        .weight(1f)
                        .focusRequester(urlChipFocusRequester)
                        .tvFocusHighlight(shape = RoundedCornerShape(10.dp))
                )
                FilterChip(
                    selected = inputMode == M3uInputMode.FILE,
                    onClick = {
                        inputMode = M3uInputMode.FILE
                        feedbackError = null
                    },
                    leadingIcon = { Icon(Icons.Default.FolderOpen, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text("Dosya", fontSize = 12.sp, maxLines = 1) },
                    modifier = Modifier
                        .weight(1f)
                        .tvFocusHighlight(shape = RoundedCornerShape(10.dp))
                )
                FilterChip(
                    selected = inputMode == M3uInputMode.TEXT,
                    onClick = {
                        inputMode = M3uInputMode.TEXT
                        feedbackError = null
                    },
                    leadingIcon = { Icon(Icons.Default.Description, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text("Metin", fontSize = 12.sp, maxLines = 1) },
                    modifier = Modifier
                        .weight(1f)
                        .tvFocusHighlight(shape = RoundedCornerShape(10.dp))
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = nameInput,
                onValueChange = { nameInput = it },
                label = { Text("Liste Adı (isteğe bağlı)") },
                placeholder = { Text("Örn: Ev IPTV Listem") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .tvDpadTextFieldNavigation(focusManager)
            )

            Spacer(modifier = Modifier.height(10.dp))

            when (inputMode) {
                M3uInputMode.URL -> {
                    OutlinedTextField(
                        value = urlInput,
                        onValueChange = {
                            urlInput = it
                            feedbackError = null
                        },
                        label = { Text("M3U / M3U8 URL Adresi") },
                        placeholder = { Text("https://ornek.com/liste.m3u8") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Uri,
                            autoCorrectEnabled = false
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .tvDpadTextFieldNavigation(focusManager)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = {
                            feedbackError = null
                            feedbackSuccess = null
                            onAddFromUrl(nameInput, urlInput) { res ->
                                res.onSuccess { added ->
                                    feedbackError = null
                                    feedbackSuccess = "\"${added.name}\" eklendi (${added.channelCount} kanal)."
                                    nameInput = ""
                                    urlInput = ""
                                }.onFailure { err ->
                                    feedbackSuccess = null
                                    feedbackError = err.message ?: "M3U adresi eklenemedi."
                                }
                            }
                        },
                        enabled = !busy,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .tvFocusHighlight(shape = RoundedCornerShape(14.dp))
                    ) {
                        if (busy) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Liste İndiriliyor...", fontWeight = FontWeight.Bold)
                        } else {
                            Icon(Icons.AutoMirrored.Filled.PlaylistAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("URL Listesini Ekle", fontWeight = FontWeight.Bold)
                        }
                    }
                }

                M3uInputMode.FILE -> {
                    Text(
                        text = "Cihazındaki .m3u veya .m3u8 dosyasını seçerek Canlı TV sekmesine ekleyebilirsin.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = {
                            runCatching {
                                filePickerLauncher.launch(
                                    arrayOf(
                                        "audio/x-mpegurl",
                                        "application/vnd.apple.mpegurl",
                                        "application/x-mpegurl",
                                        "text/plain",
                                        "*/*"
                                    )
                                )
                            }.onFailure {
                                feedbackError = "Bu TV cihazında sistem dosya seçicisi bulunamadı. URL Ekle veya Metin sekmesini kullanabilirsiniz."
                            }
                        },
                        enabled = !busy,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .tvFocusHighlight(shape = RoundedCornerShape(14.dp))
                    ) {
                        if (busy) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Dosya Okunuyor...", fontWeight = FontWeight.Bold)
                        } else {
                            Icon(Icons.Default.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(".m3u / .m3u8 Dosyası Seç", fontWeight = FontWeight.Bold)
                        }
                    }
                }

                M3uInputMode.TEXT -> {
                    OutlinedTextField(
                        value = rawTextInput,
                        onValueChange = {
                            rawTextInput = it
                            feedbackError = null
                        },
                        label = { Text("M3U / M3U8 İçeriği (#EXTM3U ...)") },
                        placeholder = { Text("#EXTM3U\n#EXTINF:-1 group-title=\"Ulusal\",Kanal Adı\nhttps://.../stream.m3u8") },
                        minLines = 4,
                        maxLines = 8,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Ascii,
                            autoCorrectEnabled = false
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = {
                            feedbackError = null
                            feedbackSuccess = null
                            onAddFromContent(nameInput, rawTextInput) { res ->
                                res.onSuccess { added ->
                                    feedbackError = null
                                    feedbackSuccess = "\"${added.name}\" eklendi (${added.channelCount} kanal)."
                                    nameInput = ""
                                    rawTextInput = ""
                                }.onFailure { err ->
                                    feedbackSuccess = null
                                    feedbackError = err.message ?: "M3U metni ayrıştırılamadı."
                                }
                            }
                        },
                        enabled = !busy,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .tvFocusHighlight(shape = RoundedCornerShape(14.dp))
                    ) {
                        Icon(Icons.AutoMirrored.Filled.PlaylistAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Metin Listesini Ekle", fontWeight = FontWeight.Bold)
                    }
                }
            }

            if (busy) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Büyük IPTV / M3U listeleri 30–60 saniye sürebilir; liste indiriliyor ve kanallar ayrıştırılıyor...",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall
                )
            }

            feedbackError?.let { err ->
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = err,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall
                )
            }
            feedbackSuccess?.let { ok ->
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = ok,
                    color = MaterialTheme.colorScheme.tertiary,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Spacer(modifier = Modifier.height(18.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = "Kayıtlı M3U Listelerim (${playlists.size})",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(10.dp))

            if (playlists.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Henüz kişisel M3U / M3U8 listesi eklenmedi.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    playlists.forEach { playlist ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                            border = BorderStroke(
                                1.dp,
                                if (playlist.enabled) MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                                else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = playlist.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "${playlist.channelCount} kanal • ${if (playlist.isRemoteUrl) "URL" else "Yerel"}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (playlist.sourceUrl.isNotBlank()) {
                                        Text(
                                            text = playlist.sourceUrl,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                Switch(
                                    checked = playlist.enabled,
                                    onCheckedChange = { onToggleEnabled(playlist.id, it) },
                                    modifier = Modifier.tvFocusHighlight(shape = RoundedCornerShape(16.dp))
                                )

                                if (playlist.isRemoteUrl) {
                                    IconButton(
                                        onClick = {
                                            feedbackError = null
                                            feedbackSuccess = null
                                            onRefreshPlaylist(playlist.id) { res ->
                                                res.onSuccess { count ->
                                                    feedbackSuccess = "\"${playlist.name}\" yenilendi ($count kanal)."
                                                }.onFailure { err ->
                                                    feedbackError = err.message ?: "Yenileme başarısız."
                                                }
                                            }
                                        },
                                        enabled = !busy,
                                        modifier = Modifier.tvFocusHighlight(shape = CircleShape)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Refresh,
                                            contentDescription = "Yenile",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }

                                IconButton(
                                    onClick = {
                                        onDeletePlaylist(playlist.id)
                                        feedbackSuccess = "\"${playlist.name}\" silindi."
                                    },
                                    modifier = Modifier.tvFocusHighlight(shape = CircleShape)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Delete,
                                        contentDescription = "Sil",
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
