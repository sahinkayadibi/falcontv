package com.example.falcontv.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Api
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.LocalContext
import android.net.Uri
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import com.example.falcontv.data.model.SavedRepo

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
    
    // Xtream states
    var xtreamBaseUrl by remember { mutableStateOf("") }
    var xtreamUsername by remember { mutableStateOf("") }
    var xtreamPassword by remember { mutableStateOf("") }
    
    val context = LocalContext.current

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
                onAddRepo("Yerel M3U Listesi", "file://${file.absolutePath}")
                onDismiss()
            } catch (e: Exception) {
                e.printStackTrace()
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
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SourceTypeButton("JSON KOD GİR", Icons.AutoMirrored.Filled.List) { selectedMode = "JSON KOD GİR" }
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
                                        .clickable {
                                            onSelectRepo(repo)
                                            onDismiss()
                                        }
                                        .padding(vertical = 4.dp),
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
                                        onClick = { onDeleteRepo(repo.id) }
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
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = selectedMode ?: "",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    if (selectedMode == "Stalker MAC") {
                        Text("Bu özellik şu an yapım aşamasındadır.",
                             color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else if (selectedMode == "CİHAZDAN M3U YÜKLE") {
                        Text("Cihazınızdaki .m3u veya .m3u8 dosyasını seçmek için aşağıdaki butona tıklayın.",
                             color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else if (selectedMode == "Xtream API") {
                        OutlinedTextField(
                            value = repoTitleInput,
                            onValueChange = { repoTitleInput = it },
                            label = { Text("Başlık (Örn: Benim İptv)") },
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = xtreamBaseUrl,
                            onValueChange = { xtreamBaseUrl = it },
                            label = { Text("Sunucu Adresi (URL)") },
                            placeholder = { Text("http://example.com:8080") },
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = xtreamUsername,
                            onValueChange = { xtreamUsername = it },
                            label = { Text("Kullanıcı Adı (Username)") },
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = xtreamPassword,
                            onValueChange = { xtreamPassword = it },
                            label = { Text("Şifre (Password)") },
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                    } else {
                        OutlinedTextField(
                            value = repoTitleInput,
                            onValueChange = { repoTitleInput = it },
                            label = { Text("Başlık (Örn: TurkTV)") },
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        OutlinedTextField(
                            value = repoUrlInput,
                            onValueChange = { repoUrlInput = it },
                            label = { Text(if (selectedMode == "JSON KOD GİR") "Bağlantı Adresi (URL) veya JSON Kodu" else "Bağlantı Adresi (URL)") },
                            placeholder = { Text(if (selectedMode == "JSON KOD GİR") "https://... veya { ... }" else "https://...") },
                            singleLine = selectedMode != "JSON KOD GİR",
                            minLines = if (selectedMode == "JSON KOD GİR") 3 else 1,
                            maxLines = if (selectedMode == "JSON KOD GİR") 8 else 1,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = if (selectedMode == "JSON KOD GİR") KeyboardType.Ascii else KeyboardType.Uri,
                                autoCorrectEnabled = false
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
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
                            filePickerLauncher.launch(arrayOf("*/*"))
                        } else if (selectedMode == "Xtream API") {
                            if (xtreamBaseUrl.isNotBlank() && xtreamUsername.isNotBlank() && xtreamPassword.isNotBlank()) {
                                val cleanUrl = xtreamBaseUrl.trim().removeSuffix("/")
                                val m3uUrl = "$cleanUrl/get.php?username=${xtreamUsername.trim()}&password=${xtreamPassword.trim()}&type=m3u_plus&output=ts"
                                onAddRepo(repoTitleInput.ifBlank { "Xtream İptv" }, m3uUrl)
                                onDismiss()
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
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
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
            TextButton(onClick = onDismiss) {
                Text(if (selectedMode == null) "İptal" else "Vazgeç")
            }
        },
        shape = RoundedCornerShape(16.dp)
    )
}

@Composable
fun SourceTypeButton(title: String, icon: ImageVector, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        colors = ButtonDefaults.buttonColors(
            containerColor = Color(0xFF0F172A) // Dark blue matching image
        ),
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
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
                color = Color(0xFFFBBF24), // Amber/Yellow text
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp
            )
        }
    }
}
