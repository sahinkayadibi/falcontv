package com.example.falcontv.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.HighQuality
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Mail
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.*
import androidx.compose.runtime.*
import com.example.falcontv.BuildConfig
import com.example.falcontv.data.sync.SyncOutcome
import com.example.falcontv.data.sync.SyncStatusState
import com.example.falcontv.data.update.AppUpdateHelper
import com.example.falcontv.data.update.AppUpdateState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.falcontv.data.model.AccountAuthMethod
import com.example.falcontv.data.model.AccountHelper
import com.example.falcontv.data.model.AccountSheetTab
import com.example.falcontv.data.model.AppLanguage
import com.example.falcontv.data.model.AppOrientationMode
import com.example.falcontv.data.model.AppSettings
import com.example.falcontv.data.model.AppThemeMode
import com.example.falcontv.data.model.AudioLanguagePreference
import com.example.falcontv.data.model.PairedDevice
import com.example.falcontv.data.model.PlaybackSettings
import com.example.falcontv.data.model.SourceSelectionMode
import com.example.falcontv.data.model.SubtitleLanguagePreference
import com.example.falcontv.data.model.UserAccount
import com.example.falcontv.data.model.VideoQualityPreference
import com.example.falcontv.ui.theme.LocalFalconStrings

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountSheet(
    account: UserAccount,
    pairedDevices: List<PairedDevice>,
    syncStatus: SyncStatusState = SyncStatusState.Idle,
    localPairingCode: String = AccountHelper.generatePairingCode(),
    localSyncAddress: String = "",
    initialMode: AccountSheetTab,
    onRegeneratePairingCode: () -> Unit = {},
    onSignInWithEmail: (
        email: String,
        password: String,
        displayName: String,
        cloudSyncUrl: String,
        manualPeerAddress: String,
        onResult: (Result<SyncOutcome>) -> Unit
    ) -> Unit,
    onSignInWithPairingCode: (
        code: String,
        deviceName: String,
        cloudSyncUrl: String,
        manualPeerAddress: String,
        onResult: (Result<SyncOutcome>) -> Unit
    ) -> Unit,
    onSyncNow: (manualPeerAddress: String, onResult: (Result<SyncOutcome>) -> Unit) -> Unit = { _, _ -> },
    onSaveCloudSyncUrl: (url: String, onResult: (Result<UserAccount>) -> Unit) -> Unit = { _, _ -> },
    onRemovePairedDevice: (String) -> Unit,
    onSignOut: () -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalFalconStrings.current
    var activeTab by remember(initialMode) { mutableStateOf(initialMode) }
    var emailInput by remember(account.email) { mutableStateOf(account.email) }
    var passwordInput by remember { mutableStateOf("") }
    var displayNameInput by remember(account.displayName) {
        mutableStateOf(if (account.authMethod == AccountAuthMethod.EMAIL) account.displayName else "")
    }
    var passwordVisible by remember { mutableStateOf(false) }

    var pairingCodeInput by remember { mutableStateOf("") }
    var deviceNameInput by remember { mutableStateOf("") }
    var manualPeerInput by remember { mutableStateOf("") }
    var cloudUrlInput by remember(account.cloudSyncUrl) { mutableStateOf(account.cloudSyncUrl) }
    var showAdvancedSyncOptions by remember { mutableStateOf(account.cloudSyncUrl.isNotBlank()) }
    var isBusy by remember { mutableStateOf(false) }
    var feedbackError by remember { mutableStateOf<String?>(null) }
    var feedbackSuccess by remember { mutableStateOf<String?>(null) }

    val isSyncingNow = isBusy || syncStatus is SyncStatusState.Syncing

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            SheetHeaderRow(
                icon = Icons.Default.AccountCircle,
                title = strings.account,
                onClose = onDismiss
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Active Account Status Card + Sync Now
            if (account.isSignedIn) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = account.displayName.ifBlank { strings.account },
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = when (account.authMethod) {
                                        AccountAuthMethod.EMAIL -> account.email
                                        AccountAuthMethod.PAIRING_CODE -> "Eşleştirme Kodu: ${account.pairingCode}"
                                        AccountAuthMethod.NONE -> ""
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (account.lastSyncedAt > 0L) {
                                    val timeStr = remember(account.lastSyncedAt) {
                                        SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(account.lastSyncedAt))
                                    }
                                    Text(
                                        text = "Son eşitleme: $timeStr",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.tertiary
                                    )
                                }
                            }
                            OutlinedButton(
                                onClick = {
                                    onSignOut()
                                    feedbackError = null
                                    feedbackSuccess = "Hesaptan çıkış yapıldı."
                                },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Logout,
                                    contentDescription = strings.signOut,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(strings.signOut, fontSize = 12.sp)
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Button(
                            onClick = {
                                isBusy = true
                                feedbackError = null
                                feedbackSuccess = null
                                onSyncNow(manualPeerInput) { res ->
                                    isBusy = false
                                    res.onSuccess { outcome ->
                                        feedbackSuccess = outcome.summaryMessage
                                    }.onFailure { err ->
                                        feedbackError = err.message
                                    }
                                }
                            },
                            enabled = !isSyncingNow,
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            if (isSyncingNow) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Eşitleniyor...", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                            } else {
                                Icon(Icons.Default.Sync, contentDescription = null, modifier = Modifier.size(17.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Şimdi Eşitle (Wi-Fi / Bulut)", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
            }

            // Live Sync Status Banner
            when (syncStatus) {
                is SyncStatusState.Syncing -> {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = syncStatus.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                }
                is SyncStatusState.Success -> {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (syncStatus.viaCloud) Icons.Default.CloudSync else Icons.Default.Wifi,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = syncStatus.summary,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                }
                is SyncStatusState.Info -> {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Wifi,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = syncStatus.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                }
                is SyncStatusState.Error -> {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.ErrorOutline,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = syncStatus.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                }
                else -> Unit
            }

            // Tab Switcher: Mail / Eşleştirme Kodu / Eşleştirilmiş Cihazlar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(
                    selected = activeTab == AccountSheetTab.EMAIL,
                    onClick = {
                        activeTab = AccountSheetTab.EMAIL
                        feedbackError = null
                    },
                    leadingIcon = { Icon(Icons.Default.Mail, contentDescription = null, modifier = Modifier.size(15.dp)) },
                    label = { Text("Mail", fontSize = 11.sp, maxLines = 1) },
                    modifier = Modifier.weight(1f)
                )
                FilterChip(
                    selected = activeTab == AccountSheetTab.PAIRING_CODE,
                    onClick = {
                        activeTab = AccountSheetTab.PAIRING_CODE
                        feedbackError = null
                    },
                    leadingIcon = { Icon(Icons.Default.QrCode2, contentDescription = null, modifier = Modifier.size(15.dp)) },
                    label = { Text("Kod", fontSize = 11.sp, maxLines = 1) },
                    modifier = Modifier.weight(1f)
                )
                FilterChip(
                    selected = activeTab == AccountSheetTab.PAIRED_DEVICES,
                    onClick = {
                        activeTab = AccountSheetTab.PAIRED_DEVICES
                        feedbackError = null
                    },
                    leadingIcon = { Icon(Icons.Default.Devices, contentDescription = null, modifier = Modifier.size(15.dp)) },
                    label = { Text("Cihazlar (${pairedDevices.size})", fontSize = 11.sp, maxLines = 1) },
                    modifier = Modifier.weight(1.25f)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            when (activeTab) {
                AccountSheetTab.EMAIL -> {
                    Text(
                        text = "Telefon ve Firestick'te aynı e-posta ve şifre ile giriş yapın; izleme geçmişi, favoriler, kaydedilenler ve özel siteleriniz Falcon Bulut (AES-256 şifreli) ve Wi-Fi üzerinden otomatik eşitlenir.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = emailInput,
                        onValueChange = {
                            emailInput = it
                            feedbackError = null
                        },
                        label = { Text("E-posta adresi") },
                        placeholder = { Text("ornek@mail.com") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Email,
                            autoCorrectEnabled = false
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = passwordInput,
                        onValueChange = {
                            passwordInput = it
                            feedbackError = null
                        },
                        label = { Text("Şifre") },
                        singleLine = true,
                        visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Password,
                            autoCorrectEnabled = false
                        ),
                        trailingIcon = {
                            IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                Icon(
                                    imageVector = if (passwordVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                    contentDescription = null
                                )
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = displayNameInput,
                        onValueChange = { displayNameInput = it },
                        label = { Text("Görünen ad (isteğe bağlı)") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    AdvancedSyncOptionsSection(
                        expanded = showAdvancedSyncOptions,
                        onToggle = { showAdvancedSyncOptions = !showAdvancedSyncOptions },
                        cloudUrlInput = cloudUrlInput,
                        onCloudUrlChange = { cloudUrlInput = it },
                        manualPeerInput = manualPeerInput,
                        onManualPeerChange = { manualPeerInput = it },
                        localSyncAddress = localSyncAddress,
                        onSaveCloudUrl = {
                            isBusy = true
                            onSaveCloudSyncUrl(cloudUrlInput) {
                                isBusy = false
                                feedbackError = null
                                feedbackSuccess = if (cloudUrlInput.isBlank()) {
                                    "Varsayılan Falcon Bulut sunucusu aktif edildi."
                                } else {
                                    "Özel bulut eşitleme adresi kaydedildi."
                                }
                            }
                        }
                    )

                    Spacer(modifier = Modifier.height(14.dp))
                    Button(
                        onClick = {
                            isBusy = true
                            feedbackError = null
                            feedbackSuccess = null
                            onSignInWithEmail(
                                emailInput,
                                passwordInput,
                                displayNameInput,
                                cloudUrlInput,
                                manualPeerInput
                            ) { res ->
                                isBusy = false
                                res.onSuccess { outcome ->
                                    feedbackError = null
                                    feedbackSuccess = outcome.summaryMessage
                                    passwordInput = ""
                                }.onFailure { err ->
                                    feedbackSuccess = null
                                    feedbackError = err.message
                                }
                            }
                        },
                        enabled = !isSyncingNow,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (isSyncingNow) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Giriş ve Eşitleme Yapılıyor...", fontWeight = FontWeight.Bold)
                        } else {
                            Text(strings.signInWithEmail, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                AccountSheetTab.PAIRING_CODE -> {
                    // Live hosted pairing code for linking from another device on the same Wi-Fi
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "Bu Cihazın Eşleştirme Kodu (Bulut + Wi-Fi Aktif)",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = localPairingCode,
                                fontSize = 28.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 4.sp,
                                color = MaterialTheme.colorScheme.primary,
                                textAlign = TextAlign.Center
                            )
                            if (localSyncAddress.isNotBlank()) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Wi-Fi Adresi: $localSyncAddress",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Diğer cihazda (Firestick / Telefon) Hesap → Kod ekranından bu 6 haneli kodu girin; bulut veya aynı Wi-Fi üzerinden tüm verileriniz otomatik eşitlenir.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            TextButton(
                                onClick = onRegeneratePairingCode
                            ) {
                                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Yeni Kod Üret")
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    OutlinedTextField(
                        value = pairingCodeInput,
                        onValueChange = { raw ->
                            pairingCodeInput = raw
                                .replace('İ', 'I')
                                .replace('ı', 'I')
                                .uppercase(Locale.ROOT)
                                .filter { ch -> ch in 'A'..'Z' || ch in '0'..'9' || ch == '-' || ch == ' ' }
                                .take(9)
                            feedbackError = null
                        },
                        label = { Text("Diğer Cihazın Eşleştirme Kodu (6 karakter)") },
                        placeholder = { Text("ABC-123") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Ascii,
                            autoCorrectEnabled = false
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = deviceNameInput,
                        onValueChange = { deviceNameInput = it },
                        label = { Text("Cihaz Adı (isteğe bağlı, örn. Salon TV)") },
                        placeholder = { Text("Fire TV / Telefonum") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    AdvancedSyncOptionsSection(
                        expanded = showAdvancedSyncOptions,
                        onToggle = { showAdvancedSyncOptions = !showAdvancedSyncOptions },
                        cloudUrlInput = cloudUrlInput,
                        onCloudUrlChange = { cloudUrlInput = it },
                        manualPeerInput = manualPeerInput,
                        onManualPeerChange = { manualPeerInput = it },
                        localSyncAddress = localSyncAddress,
                        onSaveCloudUrl = {
                            isBusy = true
                            onSaveCloudSyncUrl(cloudUrlInput) {
                                isBusy = false
                                feedbackError = null
                                feedbackSuccess = "Bulut eşitleme adresi kaydedildi."
                            }
                        }
                    )

                    Spacer(modifier = Modifier.height(14.dp))
                    Button(
                        onClick = {
                            isBusy = true
                            feedbackError = null
                            feedbackSuccess = null
                            onSignInWithPairingCode(
                                pairingCodeInput,
                                deviceNameInput,
                                cloudUrlInput,
                                manualPeerInput
                            ) { res ->
                                isBusy = false
                                res.onSuccess { outcome ->
                                    feedbackError = null
                                    feedbackSuccess = outcome.summaryMessage
                                    pairingCodeInput = ""
                                    deviceNameInput = ""
                                }.onFailure { err ->
                                    feedbackSuccess = null
                                    feedbackError = err.message
                                }
                            }
                        },
                        enabled = !isSyncingNow,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (isSyncingNow) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Cihaz Aranıyor ve Eşitleniyor...", fontWeight = FontWeight.Bold)
                        } else {
                            Text(strings.signInWithPairingCode, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                AccountSheetTab.PAIRED_DEVICES -> {
                    if (pairedDevices.isEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "Henüz eşleştirilmiş cihaz bulunmuyor.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Button(
                                    onClick = { activeTab = AccountSheetTab.PAIRING_CODE },
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text("Yeni Cihaz Eşleştir")
                                }
                            }
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            pairedDevices.forEach { device ->
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                    border = BorderStroke(
                                        1.dp,
                                        if (device.isCurrentDevice) MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                                        else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(38.dp)
                                                .clip(CircleShape)
                                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = if (device.deviceType.contains("TV", ignoreCase = true) ||
                                                    device.deviceType.contains("Fire", ignoreCase = true)
                                                ) {
                                                    Icons.Default.Tv
                                                } else {
                                                    Icons.Default.PhoneAndroid
                                                },
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = device.name,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            val subtitle = buildString {
                                                append(if (device.isCurrentDevice) "Bu Cihaz (${device.deviceType})" else device.deviceType)
                                                if (device.lastHost.isNotBlank()) {
                                                    append(" • ")
                                                    append(device.lastHost)
                                                } else if (device.pairingCode.isNotBlank()) {
                                                    append(" • ")
                                                    append(device.pairingCode)
                                                }
                                            }
                                            Text(
                                                text = subtitle,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        if (!device.isCurrentDevice) {
                                            IconButton(
                                                onClick = { onRemovePairedDevice(device.id) },
                                                modifier = Modifier.size(34.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Delete,
                                                    contentDescription = "Cihazı Kaldır",
                                                    tint = MaterialTheme.colorScheme.error,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            OutlinedButton(
                                onClick = { activeTab = AccountSheetTab.PAIRING_CODE },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Default.QrCode2, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Yeni Cihaz Eşleştir")
                            }
                        }
                    }
                }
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
        }
    }
}

@Composable
private fun AdvancedSyncOptionsSection(
    expanded: Boolean,
    onToggle: () -> Unit,
    cloudUrlInput: String,
    onCloudUrlChange: (String) -> Unit,
    manualPeerInput: String,
    onManualPeerChange: (String) -> Unit,
    localSyncAddress: String,
    onSaveCloudUrl: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onToggle() }
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.CloudSync,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Gelişmiş: Özel Bulut URL / Manuel Wi-Fi IP (Varsayılan Bulut Aktif)",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }

            if (expanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = manualPeerInput,
                        onValueChange = onManualPeerChange,
                        label = { Text("Diğer Cihaz IP Adresi (isteğe bağlı)") },
                        placeholder = { Text("192.168.1.42:45872") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = cloudUrlInput,
                        onValueChange = onCloudUrlChange,
                        label = { Text("Özel Firebase RTDB URL (boş = varsayılan Falcon Bulut)") },
                        placeholder = { Text("Varsayılan Falcon Bulut sunucusu aktif") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        text = if (localSyncAddress.isNotBlank()) {
                            "Varsayılan Falcon Bulut (AES-256 şifreli) otomatik aktif. Boş bırakırsanız tüm cihazlar doğrudan Falcon Bulut'a bağlanır • Wi-Fi: $localSyncAddress"
                        } else {
                            "Varsayılan Falcon Bulut (AES-256 şifreli) otomatik aktif. Boş bırakırsanız tüm cihazlar doğrudan Falcon Bulut'a bağlanır."
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedButton(
                        onClick = onSaveCloudUrl,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Text("Bulut URL'yi Kaydet", fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlaybackSettingsSheet(
    settings: PlaybackSettings,
    focusSection: String?,
    onSourceSelectionModeChange: (SourceSelectionMode) -> Unit,
    onAutoPlayNextChange: (Boolean) -> Unit,
    onSkipIntrosCreditsChange: (Boolean) -> Unit,
    onVideoQualityChange: (VideoQualityPreference) -> Unit,
    onAudioLanguageChange: (AudioLanguagePreference) -> Unit,
    onSubtitleLanguageChange: (SubtitleLanguagePreference) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalFalconStrings.current

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SheetHeaderRow(
                icon = Icons.Default.PlayCircle,
                title = strings.playback,
                onClose = onDismiss
            )

            // a. Kaynak Seçimi
            SettingSectionCard(
                icon = Icons.Default.Link,
                title = strings.sourceSelection,
                subtitle = if (settings.sourceSelectionMode == SourceSelectionMode.LAST_CONNECTION && settings.lastUsedProviderName.isNotBlank()) {
                    "Son kullanılan kaynak: ${settings.lastUsedProviderName}"
                } else {
                    "Akış kaynağının nasıl seçileceğini belirleyin"
                },
                highlighted = focusSection == "source"
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ChoiceChipOption(
                        label = strings.automatic,
                        selected = settings.sourceSelectionMode == SourceSelectionMode.AUTOMATIC,
                        onClick = { onSourceSelectionModeChange(SourceSelectionMode.AUTOMATIC) },
                        modifier = Modifier.weight(1f)
                    )
                    ChoiceChipOption(
                        label = strings.useLastConnection,
                        selected = settings.sourceSelectionMode == SourceSelectionMode.LAST_CONNECTION,
                        onClick = { onSourceSelectionModeChange(SourceSelectionMode.LAST_CONNECTION) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // b. Sıradaki
            SettingSwitchCard(
                icon = Icons.Default.SkipNext,
                title = strings.upNext,
                subtitle = strings.autoPlayNextEpisode,
                checked = settings.autoPlayNextEpisode,
                highlighted = focusSection == "next",
                onCheckedChange = onAutoPlayNextChange
            )

            // c. Girişleri, Özetleri, Jenerikleri atlama
            SettingSwitchCard(
                icon = Icons.Default.FastForward,
                title = strings.skipIntrosCredits,
                subtitle = "Oynatıcıda giriş, özet ve jenerik atlama düğmelerini etkinleştirir",
                checked = settings.skipIntrosAndCredits,
                highlighted = focusSection == "skip",
                onCheckedChange = onSkipIntrosCreditsChange
            )

            // d. Video
            SettingSectionCard(
                icon = Icons.Default.HighQuality,
                title = strings.video,
                subtitle = "Varsayılan video akış kalitesi",
                highlighted = focusSection == "video"
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ChoiceChipOption(
                        label = strings.automatic,
                        selected = settings.videoQuality == VideoQualityPreference.AUTO,
                        onClick = { onVideoQualityChange(VideoQualityPreference.AUTO) },
                        modifier = Modifier.weight(1f)
                    )
                    ChoiceChipOption(
                        label = strings.highestQuality,
                        selected = settings.videoQuality == VideoQualityPreference.HIGHEST,
                        onClick = { onVideoQualityChange(VideoQualityPreference.HIGHEST) },
                        modifier = Modifier.weight(1f)
                    )
                    ChoiceChipOption(
                        label = strings.lowQuality,
                        selected = settings.videoQuality == VideoQualityPreference.LOW,
                        onClick = { onVideoQualityChange(VideoQualityPreference.LOW) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // e. Ses
            SettingSectionCard(
                icon = Icons.Default.Audiotrack,
                title = strings.audio,
                subtitle = "Tercih edilen öncelikli dil",
                highlighted = focusSection == "audio"
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ChoiceChipOption(
                        label = strings.turkish,
                        selected = settings.preferredAudioLanguage == AudioLanguagePreference.TURKISH,
                        onClick = { onAudioLanguageChange(AudioLanguagePreference.TURKISH) },
                        modifier = Modifier.weight(1f)
                    )
                    ChoiceChipOption(
                        label = strings.original,
                        selected = settings.preferredAudioLanguage == AudioLanguagePreference.ORIGINAL,
                        onClick = { onAudioLanguageChange(AudioLanguagePreference.ORIGINAL) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // f. Altyazı
            SettingSectionCard(
                icon = Icons.Default.Subtitles,
                title = strings.subtitle,
                subtitle = "Tercih edilen öncelikli dil",
                highlighted = focusSection == "subtitle"
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ChoiceChipOption(
                        label = strings.turkish,
                        selected = settings.preferredSubtitleLanguage == SubtitleLanguagePreference.TURKISH,
                        onClick = { onSubtitleLanguageChange(SubtitleLanguagePreference.TURKISH) },
                        modifier = Modifier.weight(1f)
                    )
                    ChoiceChipOption(
                        label = strings.original,
                        selected = settings.preferredSubtitleLanguage == SubtitleLanguagePreference.ORIGINAL,
                        onClick = { onSubtitleLanguageChange(SubtitleLanguagePreference.ORIGINAL) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppSettingsSheet(
    settings: AppSettings,
    focusSection: String?,
    updateState: AppUpdateState = AppUpdateState.Idle,
    notificationsEnabled: Boolean = true,
    onThemeModeChange: (AppThemeMode) -> Unit,
    onLanguageChange: (AppLanguage) -> Unit,
    onOrientationModeChange: (AppOrientationMode) -> Unit,
    onShowSplashAnimationChange: (Boolean) -> Unit,
    onAutoCheckUpdatesChange: (Boolean) -> Unit = {},
    onRequestNotificationPermission: () -> Unit = {},
    onUpdateFeedUrlSave: (String) -> Unit = {},
    onResetUpdateFeedUrl: () -> Unit = {},
    onCheckForUpdates: () -> Unit = {},
    onOpenUpdateDialog: () -> Unit = {},
    onDismiss: () -> Unit
) {
    val strings = LocalFalconStrings.current

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            SheetHeaderRow(
                icon = Icons.Default.Palette,
                title = strings.settings,
                onClose = onDismiss
            )

            // a. Tema
            SettingSectionCard(
                icon = Icons.Default.Palette,
                title = strings.theme,
                subtitle = "Uygulama görünüm temasını seçin",
                highlighted = focusSection == "theme"
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    val themeOptions = listOf(
                        Triple(AppThemeMode.DARK, strings.darkTheme, Color(0xFF14141E)),
                        Triple(AppThemeMode.AMOLED, strings.amoledTheme, Color(0xFF000000)),
                        Triple(AppThemeMode.LIGHT, strings.lightTheme, Color(0xFFF3F4F6)),
                        Triple(AppThemeMode.SYSTEM, strings.systemDefault, Color(0xFF6B7280))
                    )
                    themeOptions.forEach { (mode, label, swatch) ->
                        val selected = settings.themeMode == mode
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                            } else {
                                MaterialTheme.colorScheme.surface
                            },
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onThemeModeChange(mode) }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(18.dp)
                                        .clip(CircleShape)
                                        .background(swatch)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                    modifier = Modifier.weight(1f)
                                )
                                if (selected) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // b. Uygulama Dili
            SettingSectionCard(
                icon = Icons.Default.Language,
                title = strings.appLanguage,
                subtitle = "Arayüz dilini belirleyin",
                highlighted = focusSection == "language"
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ChoiceChipOption(
                        label = "Türkçe",
                        selected = settings.language == AppLanguage.TURKISH,
                        onClick = { onLanguageChange(AppLanguage.TURKISH) },
                        modifier = Modifier.weight(1f)
                    )
                    ChoiceChipOption(
                        label = "English",
                        selected = settings.language == AppLanguage.ENGLISH,
                        onClick = { onLanguageChange(AppLanguage.ENGLISH) },
                        modifier = Modifier.weight(1f)
                    )
                    ChoiceChipOption(
                        label = strings.systemDefault,
                        selected = settings.language == AppLanguage.SYSTEM,
                        onClick = { onLanguageChange(AppLanguage.SYSTEM) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // c. Ekran Yönü (Dikey / Yatay / Otomatik)
            SettingSectionCard(
                icon = Icons.Default.ScreenRotation,
                title = strings.screenOrientation,
                subtitle = strings.screenOrientationDesc,
                highlighted = focusSection == "orientation"
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ChoiceChipOption(
                        label = strings.orientationPortrait,
                        selected = settings.orientationMode == AppOrientationMode.PORTRAIT,
                        onClick = { onOrientationModeChange(AppOrientationMode.PORTRAIT) },
                        modifier = Modifier.weight(1f)
                    )
                    ChoiceChipOption(
                        label = strings.orientationLandscape,
                        selected = settings.orientationMode == AppOrientationMode.LANDSCAPE,
                        onClick = { onOrientationModeChange(AppOrientationMode.LANDSCAPE) },
                        modifier = Modifier.weight(1f)
                    )
                    ChoiceChipOption(
                        label = strings.orientationAuto,
                        selected = settings.orientationMode == AppOrientationMode.AUTO,
                        onClick = { onOrientationModeChange(AppOrientationMode.AUTO) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // d. Açılış Animasyonu (Göster / Kapat)
            SettingSectionCard(
                icon = Icons.Default.AutoAwesome,
                title = strings.splashAnimation,
                subtitle = strings.splashAnimationDesc,
                highlighted = focusSection == "splash"
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (settings.showSplashAnimation) {
                            strings.enabledLabel
                        } else {
                            strings.disabledLabel
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = if (settings.showSplashAnimation) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                    Switch(
                        checked = settings.showSplashAnimation,
                        onCheckedChange = onShowSplashAnimationChange
                    )
                }
            }

            // e. Uygulama Güncellemesi (Uygulama İçi OTA Güncelleme)
            var feedUrlInput by remember(settings.updateFeedUrl) {
                mutableStateOf(settings.updateFeedUrl.ifBlank { AppUpdateHelper.DEFAULT_UPDATE_FEED_URL })
            }
            var showFeedEditor by remember { mutableStateOf(false) }
            var feedSavedMessage by remember { mutableStateOf<String?>(null) }

            SettingSectionCard(
                icon = Icons.Default.SystemUpdate,
                title = strings.appUpdate,
                subtitle = "Mevcut sürüm: v${BuildConfig.VERSION_NAME} (Kod: ${BuildConfig.VERSION_CODE})",
                highlighted = focusSection == "update"
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.autoCheckUpdates,
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Text(
                                text = if (settings.autoCheckUpdates) {
                                    "Arka planda 6 saatte bir kontrol edilir"
                                } else {
                                    "Arka plan kontrolü kapalı"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = settings.autoCheckUpdates,
                            onCheckedChange = onAutoCheckUpdatesChange
                        )
                    }

                    if (settings.autoCheckUpdates && !notificationsEnabled) {
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Sistem bildirim izni kapalı; arka plan bildirimi görünmeyebilir.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(onClick = onRequestNotificationPermission) {
                                    Text("İzin Ver", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    // Live Update Status Banner
                    when (updateState) {
                        is AppUpdateState.Checking -> {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp
                                )
                                Text(
                                    text = "Güncellemeler denetleniyor...",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        is AppUpdateState.UpToDate -> {
                            Text(
                                text = "✓ Uygulama güncel (v${updateState.currentVersionName})",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.tertiary
                            )
                        }
                        is AppUpdateState.Available -> {
                            val sizePart = AppUpdateHelper.formatByteSize(updateState.info.apkSizeBytes)
                                .takeIf { it.isNotBlank() }?.let { " • $it" }.orEmpty()
                            Text(
                                text = "Yeni sürüm hazır: v${updateState.info.versionName}$sizePart",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        is AppUpdateState.Downloading -> {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = "İndiriliyor: %${updateState.progressPercent}",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                LinearProgressIndicator(
                                    progress = { (updateState.progressPercent / 100f).coerceIn(0f, 1f) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(3.dp))
                                )
                            }
                        }
                        is AppUpdateState.ReadyToInstall -> {
                            Text(
                                text = "v${updateState.info.versionName} indirildi ve kuruluma hazır.",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.tertiary
                            )
                        }
                        is AppUpdateState.Error -> {
                            if (!updateState.isSilent) {
                                Text(
                                    text = updateState.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                        AppUpdateState.Idle -> Unit
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val primaryButtonLabel = when (updateState) {
                            is AppUpdateState.Available -> "Güncelle (v${updateState.info.versionName})"
                            is AppUpdateState.Downloading -> "İndirmeyi Göster"
                            is AppUpdateState.ReadyToInstall -> "Şimdi Kur"
                            else -> strings.checkForUpdates
                        }
                        Button(
                            onClick = {
                                when (updateState) {
                                    is AppUpdateState.Available,
                                    is AppUpdateState.Downloading,
                                    is AppUpdateState.ReadyToInstall -> onOpenUpdateDialog()
                                    else -> onCheckForUpdates()
                                }
                            },
                            enabled = updateState !is AppUpdateState.Checking,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(primaryButtonLabel, maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = {
                                showFeedEditor = !showFeedEditor
                                feedSavedMessage = null
                            }
                        ) {
                            Text(if (showFeedEditor) "Gizle" else "Kaynak")
                        }
                    }

                    if (showFeedEditor) {
                        OutlinedTextField(
                            value = feedUrlInput,
                            onValueChange = {
                                feedUrlInput = it
                                feedSavedMessage = null
                            },
                            label = { Text(strings.updateSourceUrl) },
                            placeholder = { Text("https://github.com/kullanici/repo veya update.json") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = {
                                    onUpdateFeedUrlSave(feedUrlInput)
                                    feedSavedMessage = "Güncelleme kaynağı kaydedildi."
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(strings.save)
                            }
                            OutlinedButton(
                                onClick = {
                                    onResetUpdateFeedUrl()
                                    feedUrlInput = AppUpdateHelper.DEFAULT_UPDATE_FEED_URL
                                    feedSavedMessage = "Varsayılan GitHub kaynağı geri yüklendi."
                                }
                            ) {
                                Text("Varsayılan")
                            }
                        }
                        feedSavedMessage?.let { msg ->
                            Text(
                                text = msg,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.tertiary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AppUpdateDialog(
    updateState: AppUpdateState,
    onStartDownload: () -> Unit,
    onCancelDownload: () -> Unit,
    onInstallNow: () -> Unit,
    onOpenPermissionSettings: () -> Unit,
    onRetryCheck: () -> Unit,
    onDismiss: (remindLater: Boolean) -> Unit
) {
    val isMandatory = when (updateState) {
        is AppUpdateState.Available -> updateState.info.mandatory
        is AppUpdateState.Downloading -> updateState.info.mandatory
        is AppUpdateState.ReadyToInstall -> updateState.info.mandatory
        else -> false
    }

    AlertDialog(
        onDismissRequest = {
            if (!isMandatory && updateState !is AppUpdateState.Downloading) {
                onDismiss(false)
            }
        },
        icon = {
            Icon(
                imageVector = Icons.Default.SystemUpdate,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(32.dp)
            )
        },
        title = {
            val titleText = when (updateState) {
                is AppUpdateState.Available -> "Yeni Güncelleme Mevcut"
                is AppUpdateState.Downloading -> "Güncelleme İndiriliyor"
                is AppUpdateState.ReadyToInstall -> "Kuruluma Hazır"
                is AppUpdateState.Error -> "Güncelleme Hatası"
                else -> "Uygulama Güncellemesi"
            }
            Text(
                text = titleText,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val info = when (updateState) {
                    is AppUpdateState.Available -> updateState.info
                    is AppUpdateState.Downloading -> updateState.info
                    is AppUpdateState.ReadyToInstall -> updateState.info
                    else -> null
                }

                if (info != null) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "v${BuildConfig.VERSION_NAME}  →  v${info.versionName}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            val sizeText = AppUpdateHelper.formatByteSize(info.apkSizeBytes)
                            if (sizeText.isNotBlank()) {
                                Text(
                                    text = sizeText,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    if (info.releaseNotes.isNotBlank()) {
                        Text(
                            text = "Yenilikler",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = info.releaseNotes,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                when (updateState) {
                    is AppUpdateState.Downloading -> {
                        val downloadedLabel = AppUpdateHelper.formatByteSize(updateState.downloadedBytes)
                        val totalLabel = AppUpdateHelper.formatByteSize(updateState.totalBytes)
                        val detailText = if (totalLabel.isNotBlank()) {
                            "%${updateState.progressPercent} • $downloadedLabel / $totalLabel"
                        } else {
                            "İndiriliyor • $downloadedLabel"
                        }
                        LinearProgressIndicator(
                            progress = { (updateState.progressPercent / 100f).coerceIn(0f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp))
                        )
                        Text(
                            text = detailText,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    is AppUpdateState.ReadyToInstall -> {
                        if (updateState.needsInstallPermission) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Kurulum için Android ayarlarından Falcon TV'ye \"Bilinmeyen uygulamaları yükle\" iznini vermeniz gerekiyor. İzin verdikten sonra geri dönüp \"Şimdi Kur\"a dokunun.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        } else {
                            Text(
                                text = "Güncelleme paketi doğrulandı. Kurulumu başlatmak için \"Şimdi Kur\"a dokunun.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.tertiary,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                    is AppUpdateState.Error -> {
                        Text(
                            text = updateState.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                    else -> Unit
                }
            }
        },
        confirmButton = {
            when (updateState) {
                is AppUpdateState.Available -> {
                    Button(onClick = onStartDownload) {
                        Text("İndir ve Kur")
                    }
                }
                is AppUpdateState.Downloading -> {
                    OutlinedButton(onClick = onCancelDownload) {
                        Text("İptal")
                    }
                }
                is AppUpdateState.ReadyToInstall -> {
                    if (updateState.needsInstallPermission) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = onOpenPermissionSettings) {
                                Text("İzin Ver")
                            }
                            Button(onClick = onInstallNow) {
                                Text("Şimdi Kur")
                            }
                        }
                    } else {
                        Button(onClick = onInstallNow) {
                            Text("Şimdi Kur")
                        }
                    }
                }
                is AppUpdateState.Error -> {
                    Button(onClick = onRetryCheck) {
                        Text("Tekrar Dene")
                    }
                }
                else -> {
                    Button(onClick = { onDismiss(false) }) {
                        Text("Tamam")
                    }
                }
            }
        },
        dismissButton = {
            if (!isMandatory && updateState !is AppUpdateState.Downloading) {
                TextButton(
                    onClick = {
                        onDismiss(updateState is AppUpdateState.Available)
                    }
                ) {
                    Text(if (updateState is AppUpdateState.Available) "Sonra Hatırlat" else "Kapat")
                }
            }
        }
    )
}

@Composable
private fun SheetHeaderRow(
    icon: ImageVector,
    title: String,
    onClose: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        }
        IconButton(onClick = onClose) {
            Icon(Icons.Default.Close, contentDescription = null)
        }
    }
}

@Composable
private fun SettingSectionCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    highlighted: Boolean,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = if (highlighted) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            content()
        }
    }
}

@Composable
private fun SettingSwitchCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    highlighted: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = if (highlighted) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null,
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange
            )
        }
    }
}

@Composable
private fun ChoiceChipOption(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = {
            Text(
                text = label,
                fontSize = 12.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                maxLines = 1
            )
        },
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = MaterialTheme.colorScheme.primary,
            selectedLabelColor = Color.White
        ),
        modifier = modifier
    )
}
