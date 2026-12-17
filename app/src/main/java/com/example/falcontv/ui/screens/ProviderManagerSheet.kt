package com.example.falcontv.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.falcontv.data.model.SiteProvider
import com.example.falcontv.data.scraper.SiteDomainHelper
import kotlinx.coroutines.delay

private val QUICK_TLDS = listOf(".nl", ".ws", ".pw", ".life", ".live", ".org", ".net", ".com", ".com.tr")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProviderManagerSheet(
    providers: List<SiteProvider>,
    activeProvider: SiteProvider?,
    deletedCount: Int = 0,
    resolveDisplayHost: (SiteProvider) -> String,
    resolveFullUrl: (SiteProvider) -> String = resolveDisplayHost,
    hasDomainOverride: (SiteProvider) -> Boolean,
    onSelectAllProviders: () -> Unit = {},
    onSelectProvider: (SiteProvider) -> Unit,
    onToggleEnabled: (SiteProvider, Boolean) -> Unit,
    onUpdateDomain: (SiteProvider, String, String?) -> Boolean,
    onResetDomain: (SiteProvider) -> Unit,
    onAddCustomSite: (name: String, url: String) -> Boolean,
    onDeleteCustomSite: (SiteProvider) -> Unit,
    onRestoreDeletedSites: () -> Unit = {},
    onDismiss: () -> Unit,
    onOpenSourceSettings: () -> Unit
) {
    var editingProvider by remember { mutableStateOf<SiteProvider?>(null) }
    var deletingProvider by remember { mutableStateOf<SiteProvider?>(null) }
    var showAddSiteDialog by remember { mutableStateOf(false) }
    val allSourcesFocusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        delay(80L)
        allSourcesFocusRequester.safeRequestFocus()
    }

    AdaptiveSheetContainer(onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.Extension,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Site Kaynakları (${providers.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    FilledTonalButton(
                        onClick = { showAddSiteDialog = true },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier
                            .height(34.dp)
                            .tvFocusHighlight(shape = RoundedCornerShape(17.dp))
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "Site Ekle",
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Site Ekle", fontSize = 12.sp)
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    TextButton(
                        onClick = {
                            onDismiss()
                            onOpenSourceSettings()
                        },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        modifier = Modifier.tvFocusHighlight(shape = RoundedCornerShape(10.dp))
                    ) {
                        Text("Depolar", color = MaterialTheme.colorScheme.primary, fontSize = 12.sp)
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(34.dp)
                            .tvFocusHighlight(shape = CircleShape)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Kapat",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Tüm kaynakları kalem ikonuyla düzenleyebilir veya çöp kutusuyla silebilirsiniz.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                if (deletedCount > 0) {
                    TextButton(
                        onClick = onRestoreDeletedSites,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                        modifier = Modifier.tvFocusHighlight(shape = RoundedCornerShape(10.dp))
                    ) {
                        Icon(
                            imageVector = Icons.Default.Restore,
                            contentDescription = "Geri Yükle",
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Geri Yükle ($deletedCount)", fontSize = 11.sp)
                    }
                }
            }

            val isAllSourcesSelected = activeProvider == null
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp)
                    .focusRequester(allSourcesFocusRequester)
                    .tvFocusHighlight(
                        shape = RoundedCornerShape(12.dp),
                        scaleOnFocus = 1.01f
                    )
                    .clickable {
                        onSelectAllProviders()
                        onDismiss()
                    },
                shape = RoundedCornerShape(12.dp),
                color = if (isAllSourcesSelected) {
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                } else {
                    MaterialTheme.colorScheme.surfaceVariant
                }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Public,
                            contentDescription = "Tüm Kaynaklar",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Tüm Kaynaklar (Genel Arama)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "TMDb + HDFilmCehennemi + Ekli Özel Siteler",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (isAllSourcesSelected) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = "Seçili",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    } else {
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Seç",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            if (providers.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("Hiç site kaynağı bulunamadı.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .heightIn(max = 460.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    itemsIndexed(
                        providers,
                        key = { idx, provider -> "${idx}_${provider.id}_${provider.name}" }
                    ) { _, provider ->
                        val isSelected = activeProvider != null &&
                            (provider.name.equals(activeProvider.name, ignoreCase = true) ||
                                provider.mainUrl == activeProvider.mainUrl)
                        ProviderItemRow(
                            provider = provider,
                            displayHost = resolveDisplayHost(provider),
                            isSelected = isSelected,
                            onSelect = {
                                onSelectProvider(provider)
                                onDismiss()
                            },
                            onEditDomain = { editingProvider = provider },
                            onToggleEnabled = { enabled -> onToggleEnabled(provider, enabled) },
                            onDelete = { deletingProvider = provider }
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    editingProvider?.let { target ->
        val resolvedUrl = resolveFullUrl(target).ifBlank { target.mainUrl }
        EditProviderDomainDialog(
            provider = target,
            currentUrl = resolvedUrl,
            hasOverride = hasDomainOverride(target),
            onDismiss = { editingProvider = null },
            onSave = { newName, inputUrl ->
                val ok = onUpdateDomain(target, inputUrl, newName)
                if (ok) editingProvider = null
                ok
            },
            onReset = {
                onResetDomain(target)
                editingProvider = null
            }
        )
    }

    deletingProvider?.let { target ->
        AlertDialog(
            onDismissRequest = { deletingProvider = null },
            title = { Text("Kaynağı Sil", fontWeight = FontWeight.Bold) },
            text = {
                Text("\"${target.name}\" kaynağını listeden silmek istediğinize emin misiniz?")
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteCustomSite(target)
                        deletingProvider = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.tvFocusHighlight(shape = RoundedCornerShape(12.dp))
                ) {
                    Text("Sil")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { deletingProvider = null },
                    modifier = Modifier.tvFocusHighlight(shape = RoundedCornerShape(12.dp))
                ) {
                    Text("İptal")
                }
            }
        )
    }

    if (showAddSiteDialog) {
        AddCustomSiteDialog(
            onDismiss = { showAddSiteDialog = false },
            onAdd = { name, url ->
                val ok = onAddCustomSite(name, url)
                if (ok) showAddSiteDialog = false
                ok
            }
        )
    }
}

@Composable
fun ProviderItemRow(
    provider: SiteProvider,
    displayHost: String,
    isSelected: Boolean,
    onSelect: () -> Unit,
    onEditDomain: () -> Unit,
    onToggleEnabled: (Boolean) -> Unit,
    onDelete: () -> Unit
) {
    val isWebSite = !provider.mainUrl.startsWith("file://")

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (provider.isEnabled) 1f else 0.55f),
        shape = RoundedCornerShape(12.dp),
        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f) else MaterialTheme.colorScheme.surfaceVariant
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(8.dp))
                    .tvFocusHighlight(
                        shape = RoundedCornerShape(8.dp),
                        scaleOnFocus = 1.01f,
                        focusedBackgroundColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                    )
                    .clickable { onSelect() }
                    .padding(vertical = 2.dp, horizontal = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(MaterialTheme.colorScheme.surface)
                ) {
                    if (provider.iconUrl.isNotBlank()) {
                        AsyncImage(
                            model = provider.iconUrl,
                            contentDescription = provider.name,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Icon(
                            imageVector = if (provider.isCustom) Icons.Default.Language else Icons.Default.Extension,
                            contentDescription = null,
                            modifier = Modifier
                                .padding(8.dp)
                                .fillMaxSize(),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                Spacer(modifier = Modifier.width(10.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = provider.name,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Surface(
                            color = if (provider.isCustom) {
                                MaterialTheme.colorScheme.tertiary.copy(alpha = 0.22f)
                            } else {
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)
                            },
                            shape = RoundedCornerShape(4.dp)
                        ) {
                            Text(
                                text = if (provider.isCustom) "Özel" else "${provider.language} ${provider.version}",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (provider.isCustom) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                            )
                        }
                    }
                    Text(
                        text = displayHost,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.9f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Her kaynak düzenlenebilir
            if (isWebSite) {
                IconButton(
                    onClick = onEditDomain,
                    modifier = Modifier
                        .size(34.dp)
                        .tvFocusHighlight(shape = CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = "Kaynağı Düzenle",
                        tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            // Her kaynak silinebilir
            IconButton(
                onClick = onDelete,
                modifier = Modifier
                    .size(34.dp)
                    .tvFocusHighlight(shape = CircleShape)
            ) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "Kaynağı Sil",
                    tint = MaterialTheme.colorScheme.error.copy(alpha = 0.9f),
                    modifier = Modifier.size(18.dp)
                )
            }

            if (isWebSite) {
                Switch(
                    checked = provider.isEnabled,
                    onCheckedChange = onToggleEnabled,
                    modifier = Modifier
                        .padding(start = 2.dp)
                        .tvFocusHighlight(shape = RoundedCornerShape(16.dp))
                )
            }
        }
    }
}

@Composable
private fun EditProviderDomainDialog(
    provider: SiteProvider,
    currentUrl: String,
    hasOverride: Boolean,
    onDismiss: () -> Unit,
    onSave: (newName: String, newUrlOrTld: String) -> Boolean,
    onReset: () -> Unit
) {
    val focusManager = LocalFocusManager.current
    var nameInput by remember(provider.name) { mutableStateOf(provider.name) }
    var input by remember(provider.mainUrl, currentUrl) { mutableStateOf(currentUrl) }
    var errorText by remember { mutableStateOf<String?>(null) }

    val previewUrl = remember(input, currentUrl) {
        val trimmed = input.trim()
        if (SiteDomainHelper.isDirectPlaylistUrl(trimmed) ||
            trimmed.endsWith(".json", ignoreCase = true)
        ) {
            trimmed
        } else {
            SiteDomainHelper.applyDomainOrTldUpdate(currentUrl, trimmed)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Kaynağı Düzenle",
                fontWeight = FontWeight.Bold,
                fontSize = 17.sp
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = nameInput,
                    onValueChange = { nameInput = it },
                    label = { Text("Kaynak Adı") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .tvDpadTextFieldNavigation(focusManager)
                )

                Text(
                    text = "Yeni uzantıyı (ör. .ws, .pw, .life) veya tam adresi yazabilirsiniz:",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedTextField(
                    value = input,
                    onValueChange = {
                        input = it
                        errorText = null
                    },
                    label = { Text("Adres veya uzantı") },
                    placeholder = { Text(".ws veya https://...") },
                    singleLine = true,
                    isError = errorText != null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .tvDpadTextFieldNavigation(focusManager)
                )

                // Quick one-tap TLD chips
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    QUICK_TLDS.forEach { tld ->
                        AssistChip(
                            onClick = {
                                input = tld
                                errorText = null
                            },
                            label = { Text(tld, fontSize = 12.sp) },
                            modifier = Modifier.tvFocusHighlight(shape = RoundedCornerShape(8.dp))
                        )
                    }
                }

                if (previewUrl != null) {
                    Text(
                        text = "Uygulanacak adres: $previewUrl",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Medium
                    )
                }

                errorText?.let { err ->
                    Text(
                        text = err,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (!onSave(nameInput, input)) {
                        errorText = "Geçerli bir uzantı (.ws gibi) veya web adresi girin."
                    }
                },
                modifier = Modifier.tvFocusHighlight(shape = RoundedCornerShape(12.dp))
            ) {
                Text("Kaydet")
            }
        },
        dismissButton = {
            Row {
                if (hasOverride) {
                    TextButton(
                        onClick = onReset,
                        modifier = Modifier.tvFocusHighlight(shape = RoundedCornerShape(12.dp))
                    ) {
                        Text("Varsayılan")
                    }
                }
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.tvFocusHighlight(shape = RoundedCornerShape(12.dp))
                ) {
                    Text("İptal")
                }
            }
        }
    )
}

@Composable
private fun AddCustomSiteDialog(
    onDismiss: () -> Unit,
    onAdd: (name: String, url: String) -> Boolean
) {
    val focusManager = LocalFocusManager.current
    var urlInput by remember { mutableStateOf("") }
    var nameInput by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }

    val normalizedPreview = remember(urlInput) {
        SiteDomainHelper.normalizeSiteUrl(urlInput)
    }
    val derivedName = remember(normalizedPreview) {
        normalizedPreview?.let { SiteDomainHelper.deriveSiteName(it) }.orEmpty()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Yeni Site Kaynağı Ekle",
                fontWeight = FontWeight.Bold,
                fontSize = 17.sp
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Herhangi bir film veya dizi sitesinin adresini ekleyin. Sistem arama, bölüm bulma ve video yakalamayı otomatik dener ve oynatıcı içi kaynak listesine ekler.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedTextField(
                    value = urlInput,
                    onValueChange = {
                        urlInput = it
                        errorText = null
                    },
                    label = { Text("Site Adresi (URL)") },
                    placeholder = { Text("https://www.ornek-site.com") },
                    singleLine = true,
                    isError = errorText != null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .tvDpadTextFieldNavigation(focusManager)
                )

                OutlinedTextField(
                    value = nameInput,
                    onValueChange = { nameInput = it },
                    label = { Text("Site Adı (İsteğe bağlı)") },
                    placeholder = {
                        Text(derivedName.ifBlank { "Otomatik belirlenir" })
                    },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .tvDpadTextFieldNavigation(focusManager)
                )

                errorText?.let { err ->
                    Text(
                        text = err,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (!onAdd(nameInput, urlInput)) {
                        errorText = "Geçerli bir site adresi girin (ör. orneksite.com)."
                    }
                },
                modifier = Modifier.tvFocusHighlight(shape = RoundedCornerShape(12.dp))
            ) {
                Text("Ekle")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.tvFocusHighlight(shape = RoundedCornerShape(12.dp))
            ) {
                Text("İptal")
            }
        }
    )
}
