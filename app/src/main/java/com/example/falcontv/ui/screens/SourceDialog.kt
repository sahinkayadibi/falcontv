package com.example.falcontv.ui.screens

import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Api
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.falcontv.data.model.SavedRepo
import kotlinx.coroutines.delay
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SourceDialog(
    currentUrl: String,
    savedRepos: List<SavedRepo>,
    onDismiss: () -> Unit,
    onSelectRepo: (SavedRepo) -> Unit,
    onAddRepo: (String, String) -> Unit,
    onDeleteRepo: (String) -> Unit
) {
    var selectedMode by remember { mutableStateOf<String?>(null) }
    var repoTitleInput by remember { mutableStateOf("") }
    var repoUrlInput by remember { mutableStateOf("") }
    var pickerError by remember { mutableStateOf<String?>(null) }

    // Xtream states
    var xtreamBaseUrl by remember { mutableStateOf("") }
    var xtreamUsername by remember { mutableStateOf("") }
    var xtreamPassword by remember { mutableStateOf("") }

    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val firstOptionFocusRequester = remember { FocusRequester() }

    LaunchedEffect(selectedMode) {
        pickerError = null
        if (selectedMode == null) {
            delay(80L)
            firstOptionFocusRequester.safeRequestFocus()
        }
    }

    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        uri?.let {
            try {
                val inputStream: InputStream = context.contentResolver.openInputStream(it) ?: return@let
                val fileName = "local_m3u_${System.currentTimeMillis()}.m3u"
                val file = File(context.filesDir, fileName)
                inputStream.use { input ->
                    FileOutputStream(file).use { output ->
                        input.copyTo(output)
                    }
                }
                val displayName = runCatching {
                    context.contentResolver.query(it, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                        ?.use { cursor ->
                            val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                            if (idx >= 0 && cursor.moveToFirst()) cursor.getString(idx) else null
                        }
                }.getOrNull()
                    ?.substringBeforeLast('.')
                    ?.trim()
                    .orEmpty()
                val resolvedTitle = repoTitleInput.trim()
                    .ifBlank { displayName.ifBlank { "Yerel M3U Listesi" } }
                onAddRepo(resolvedTitle, "file://${file.absolutePath}")
                onDismiss()
            } catch (e: Exception) {
                pickerError = "Dosya okunamadı: ${e.localizedMessage ?: "Bilinmeyen hata"}"
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "İçerik Girme İşlemi",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            if (selectedMode == null) {
                // Main Options
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SourceTypeButton(
                        title = "JSON KOD GİR",
                        icon = Icons.AutoMirrored.Filled.List,
                        modifier = Modifier.focusRequester(firstOptionFocusRequester)
                    ) { selectedMode = "JSON KOD GİR" }
                    SourceTypeButton("M3U URL", Icons.Default.Language) { selectedMode = "M3U URL" }
                    SourceTypeButton("Xtream API", Icons.Default.Api) { selectedMode = "Xtream API" }
                    SourceTypeButton("Stalker MAC", Icons.Default.Dns) { selectedMode = "Stalker MAC" }
                    SourceTypeButton("CİHAZDAN M3U YÜKLE", Icons.Default.UploadFile) { selectedMode = "CİHAZDAN M3U YÜKLE" }

                    if (savedRepos.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "Eklenen Kaynaklar",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 200.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(savedRepos.size) { index ->
                                val repo = savedRepos[index]
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .tvFocusHighlight(
                                            shape = RoundedCornerShape(10.dp),
                                            scaleOnFocus = 1.01f,
                                            focusedBackgroundColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                                        )
                                        .clickable {
                                            onSelectRepo(repo)
                                            onDismiss()
                                        }
                                        .padding(horizontal = 8.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = repo.title,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = repo.url,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    IconButton(
                                        onClick = { onDeleteRepo(repo.id) },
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
                    }
                }
            } else {
                // Form based on mode
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                ) {
                    Text(
                        text = selectedMode ?: "",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    if (selectedMode == "Stalker MAC") {
                        Text(
                            text = "Bu özellik şu an yapım aşamasındadır.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else if (selectedMode == "CİHAZDAN M3U YÜKLE") {
                        OutlinedTextField(
                            value = repoTitleInput,
                            onValueChange = { repoTitleInput = it },
                            label = { Text("Liste Adı (İsteğe Bağlı)") },
                            placeholder = { Text("Örn: Ev IPTV Listem") },
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .tvDpadTextFieldNavigation(focusManager)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Cihazınızdaki .m3u veya .m3u8 dosyasını seçmek için aşağıdaki butona tıklayın. Seçilen liste Canlı TV ve eşitlediğiniz diğer cihazlarda otomatik aktif olur.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else if (selectedMode == "Xtream API") {
                        OutlinedTextField(
                            value = repoTitleInput,
                            onValueChange = { repoTitleInput = it },
                            label = { Text("Başlık (Örn: Benim İptv)") },
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .tvDpadTextFieldNavigation(focusManager)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = xtreamBaseUrl,
                            onValueChange = { xtreamBaseUrl = it },
                            label = { Text("Sunucu Adresi (URL)") },
                            placeholder = { Text("http://example.com:8080") },
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .tvDpadTextFieldNavigation(focusManager)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = xtreamUsername,
                            onValueChange = { xtreamUsername = it },
                            label = { Text("Kullanıcı Adı (Username)") },
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .tvDpadTextFieldNavigation(focusManager)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = xtreamPassword,
                            onValueChange = { xtreamPassword = it },
                            label = { Text("Şifre (Password)") },
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .tvDpadTextFieldNavigation(focusManager)
                        )
                    } else {
                        OutlinedTextField(
                            value = repoTitleInput,
                            onValueChange = { repoTitleInput = it },
                            label = { Text("Başlık (Örn: TurkTV)") },
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .tvDpadTextFieldNavigation(focusManager)
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        val isMultilineJson = selectedMode == "JSON KOD GİR"
                        OutlinedTextField(
                            value = repoUrlInput,
                            onValueChange = { repoUrlInput = it },
                            label = { Text(if (isMultilineJson) "Bağlantı Adresi (URL) veya JSON Kodu" else "Bağlantı Adresi (URL)") },
                            placeholder = { Text(if (isMultilineJson) "https://... veya { ... }" else "https://...") },
                            singleLine = !isMultilineJson,
                            minLines = if (isMultilineJson) 3 else 1,
                            maxLines = if (isMultilineJson) 8 else 1,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = if (isMultilineJson) KeyboardType.Ascii else KeyboardType.Uri,
                                autoCorrectEnabled = false
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .then(
                                    if (!isMultilineJson) Modifier.tvDpadTextFieldNavigation(focusManager)
                                    else Modifier
                                )
                        )
                    }

                    pickerError?.let { err ->
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = err,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        },
        confirmButton = {
            if (selectedMode != null) {
                Button(
                    onClick = {
                        if (selectedMode == "CİHAZDAN M3U YÜKLE") {
                            runCatching {
                                filePickerLauncher.launch(arrayOf("*/*"))
                            }.onFailure {
                                pickerError = "Bu TV cihazında sistem dosya seçicisi bulunamadı. Lütfen M3U URL veya JSON KOD GİR seçeneğini kullanın."
                            }
                        } else if (selectedMode == "Xtream API") {
                            if (xtreamBaseUrl.isNotBlank() && xtreamUsername.isNotBlank() && xtreamPassword.isNotBlank()) {
                                val cleanUrl = xtreamBaseUrl.trim().removeSuffix("/")
                                val m3uUrl = "$cleanUrl/get.php?username=${xtreamUsername.trim()}&password=${xtreamPassword.trim()}&type=m3u_plus&output=ts"
                                onAddRepo(repoTitleInput.ifBlank { "Xtream İptv" }, m3uUrl)
                                onDismiss()
                            } else {
                                selectedMode = null
                            }
                        } else {
                            if (repoUrlInput.isNotBlank()) {
                                onAddRepo(repoTitleInput, repoUrlInput)
                                onDismiss()
                            } else {
                                selectedMode = null // Go back
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    modifier = Modifier.tvFocusHighlight(shape = RoundedCornerShape(12.dp))
                ) {
                    val btnText = when (selectedMode) {
                        "CİHAZDAN M3U YÜKLE" -> "DOSYA SEÇ VE YÜKLE"
                        "Xtream API" -> if (xtreamBaseUrl.isNotBlank()) "KAYDET VE BAŞLA" else "Geri"
                        else -> if (repoUrlInput.isNotBlank()) "KAYDET VE BAŞLA" else "Geri"
                    }
                    Text(btnText)
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = {
                    if (selectedMode != null) {
                        selectedMode = null
                    } else {
                        onDismiss()
                    }
                },
                modifier = Modifier.tvFocusHighlight(shape = RoundedCornerShape(12.dp))
            ) {
                Text(if (selectedMode == null) "İptal" else "Vazgeç")
            }
        },
        shape = RoundedCornerShape(16.dp)
    )
}

@Composable
fun SourceTypeButton(
    title: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        colors = ButtonDefaults.buttonColors(
            containerColor = Color(0xFF0F172A)
        ),
        shape = RoundedCornerShape(24.dp),
        modifier = modifier
            .fillMaxWidth()
            .height(52.dp)
            .tvFocusHighlight(
                shape = RoundedCornerShape(24.dp),
                borderColor = Color(0xFFFBBF24),
                scaleOnFocus = 1.02f
            )
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(imageVector = icon, contentDescription = title, tint = Color(0xFFFBBF24))
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = title,
                color = Color(0xFFFBBF24),
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp
            )
        }
    }
}
