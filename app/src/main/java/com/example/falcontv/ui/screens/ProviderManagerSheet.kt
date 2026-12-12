package com.example.falcontv.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Language
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.falcontv.data.model.SiteProvider
import com.example.falcontv.data.scraper.SiteDomainHelper

private val QUICK_TLDS = listOf(".nl", ".ws", ".pw", ".life", ".live", ".org", ".net", ".com", ".com.tr")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProviderManagerSheet(
    providers: List<SiteProvider>,
    activeProvider: SiteProvider?,
    resolveDisplayHost: (SiteProvider) -> String,
    hasDomainOverride: (SiteProvider) -> Boolean,
    onSelectProvider: (SiteProvider) -> Unit,
    onToggleEnabled: (SiteProvider, Boolean) -> Unit,
    onUpdateDomain: (SiteProvider, String) -> Boolean,
    onResetDomain: (SiteProvider) -> Unit,
    onAddCustomSite: (name: String, url: String) -> Boolean,
    onDeleteCustomSite: (SiteProvider) -> Unit,
    onDismiss: () -> Unit,
    onOpenSourceSettings: () -> Unit
) {
    var editingProvider by remember { mutableStateOf<SiteProvider?>(null) }
    var showAddSiteDialog by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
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
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    FilledTonalButton(
                        onClick = { showAddSiteDialog = true },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier.height(34.dp)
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
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text("Depolar", color = MaterialTheme.colorScheme.primary, fontSize = 12.sp)
                    }
                }
            }

            Text(
                text = "Site uzantısı değiştiğinde kalem ikonundan (.ws, .pw, .life vb.) güncelleyebilir veya yeni site ekleyebilirsiniz.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp, bottom = 10.dp)
            )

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
                        .heightIn(max = 500.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(providers, key = { "${it.name}_${it.id}" }) { provider ->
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
                            onDeleteCustom = if (provider.isCustom) {
                                { onDeleteCustomSite(provider) }
                            } else {
                                null
                            }
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    editingProvider?.let { target ->
        EditProviderDomainDialog(
            provider = target,
            currentUrl = SiteDomainHelper.normalizeSiteUrl(resolveDisplayHost(target)) ?: target.mainUrl,
            hasOverride = hasDomainOverride(target),
            onDismiss = { editingProvider = null },
            onSave = { input ->
                val ok = onUpdateDomain(target, input)
                if (ok) editingProvider = null
                ok
            },
            onReset = {
                onResetDomain(target)
                editingProvider = null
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
    onDeleteCustom: (() -> Unit)?
) {
    val isEditableWebSite = !provider.mainUrl.startsWith("file://") &&
        !provider.mainUrl.endsWith(".m3u", ignoreCase = true) &&
        !provider.mainUrl.endsWith(".m3u8", ignoreCase = true) &&
        !provider.mainUrl.endsWith(".json", ignoreCase = true)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (provider.isEnabled) 1f else 0.55f)
            .clickable { onSelect() },
        shape = RoundedCornerShape(12.dp),
        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f) else MaterialTheme.colorScheme.surfaceVariant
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
                        color = Color.White,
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

            if (isEditableWebSite) {
                IconButton(
                    onClick = onEditDomain,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = "Uzantı / Adres Düzenle",
                        tint = Color.White.copy(alpha = 0.85f),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            if (onDeleteCustom != null) {
                IconButton(
                    onClick = onDeleteCustom,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Siteyi Sil",
                        tint = MaterialTheme.colorScheme.error.copy(alpha = 0.9f),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            if (isEditableWebSite) {
                Switch(
                    checked = provider.isEnabled,
                    onCheckedChange = onToggleEnabled,
                    modifier = Modifier.padding(start = 2.dp)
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
    onSave: (String) -> Boolean,
    onReset: () -> Unit
) {
    var input by remember(provider.mainUrl) { mutableStateOf(currentUrl) }
    var errorText by remember { mutableStateOf<String?>(null) }

    val previewUrl = remember(input, currentUrl) {
        SiteDomainHelper.applyDomainOrTldUpdate(currentUrl, input)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "${provider.name} — Adres / Uzantı",
                fontWeight = FontWeight.Bold,
                fontSize = 17.sp
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Sadece yeni uzantıyı (ör. .ws, .pw, .life) veya tam adresi yazabilirsiniz:",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedTextField(
                    value = input,
                    onValueChange = {
                        input = it
                        errorText = null
                    },
                    label = { Text("Yeni uzantı veya tam adres") },
                    placeholder = { Text(".ws veya https://...") },
                    singleLine = true,
                    isError = errorText != null,
                    modifier = Modifier.fillMaxWidth()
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
                            label = { Text(tld, fontSize = 12.sp) }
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
                    if (!onSave(input)) {
                        errorText = "Geçerli bir uzantı (.ws gibi) veya web adresi girin."
                    }
                }
            ) {
                Text("Kaydet")
            }
        },
        dismissButton = {
            Row {
                if (hasOverride) {
                    TextButton(onClick = onReset) {
                        Text("Varsayılan")
                    }
                }
                TextButton(onClick = onDismiss) {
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
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = nameInput,
                    onValueChange = { nameInput = it },
                    label = { Text("Site Adı (İsteğe bağlı)") },
                    placeholder = {
                        Text(derivedName.ifBlank { "Otomatik belirlenir" })
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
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
                }
            ) {
                Text("Ekle")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("İptal")
            }
        }
    )
}
