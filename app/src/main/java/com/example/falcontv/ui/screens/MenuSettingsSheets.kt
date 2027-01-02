package com.example.falcontv.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ClosedCaption
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.HighQuality
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Mail
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.VpnKey
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TriStateCheckbox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.falcontv.BuildConfig
import com.example.falcontv.data.repository.MediaRepository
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
import com.example.falcontv.data.model.SubtitleBackgroundStyle
import com.example.falcontv.data.model.SubtitleEdgeStyle
import com.example.falcontv.data.model.SubtitleFontFamily
import com.example.falcontv.data.model.SubtitleLanguagePreference
import com.example.falcontv.data.model.SubtitleStyleDefaults
import com.example.falcontv.data.model.UserAccount
import com.example.falcontv.data.model.VideoQualityPreference
import com.example.falcontv.data.sync.SyncOutcome
import com.example.falcontv.data.sync.SyncStatusState
import com.example.falcontv.data.update.AppUpdateHelper
import com.example.falcontv.data.update.AppUpdateState
import com.example.falcontv.ui.theme.LocalFalconStrings
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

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
    val context = LocalContext.current
    val isTv = remember(context) { isTelevisionDevice(context) }
    val scope = rememberCoroutineScope()
    val primaryFocusRequester = remember { FocusRequester() }
    val emailEditToggleFocusRequester = remember { FocusRequester() }
    val emailFieldFocusRequester = remember { FocusRequester() }
    val passwordFieldFocusRequester = remember { FocusRequester() }
    val displayNameFieldFocusRequester = remember { FocusRequester() }
    val emailSubmitFocusRequester = remember { FocusRequester() }
    val pairingCodeFieldFocusRequester = remember { FocusRequester() }
    val deviceNameFieldFocusRequester = remember { FocusRequester() }
    val pairingSubmitFocusRequester = remember { FocusRequester() }
    var passwordEditTrigger by remember { mutableIntStateOf(0) }
    var activeTab by remember(initialMode) { mutableStateOf(initialMode) }
    val isEmailSignedIn = account.isSignedIn &&
        account.authMethod == AccountAuthMethod.EMAIL &&
        account.email.isNotBlank()
    var isEditingEmailForm by remember(isEmailSignedIn) { mutableStateOf(!isEmailSignedIn) }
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

    LaunchedEffect(activeTab, account.isSignedIn) {
        if (isTv) {
            delay(120)
            val focused = if (account.isSignedIn) {
                primaryFocusRequester.safeRequestFocus()
            } else {
                false
            }
            if (!focused) {
                when (activeTab) {
                    AccountSheetTab.EMAIL -> {
                        if (isEmailSignedIn && !isEditingEmailForm) {
                            emailEditToggleFocusRequester.safeRequestFocus()
                        } else {
                            emailFieldFocusRequester.safeRequestFocus()
                        }
                    }
                    AccountSheetTab.PAIRING_CODE -> pairingCodeFieldFocusRequester.safeRequestFocus()
                    AccountSheetTab.PAIRED_DEVICES -> primaryFocusRequester.safeRequestFocus()
                }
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
            SheetHeaderRow(
                icon = Icons.Default.AccountCircle,
                title = strings.account,
                onClose = onDismiss
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Active Account Status Card + Full-Width Sync & Sign-Out (Fire TV D-pad Friendly)
            if (account.isSignedIn) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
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
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusRequester(primaryFocusRequester)
                                .tvFocusHighlight(shape = RoundedCornerShape(12.dp))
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

                        OutlinedButton(
                            onClick = {
                                onSignOut()
                                feedbackError = null
                                feedbackSuccess = "Hesaptan çıkış yapıldı."
                            },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.75f)),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = MaterialTheme.colorScheme.error
                            ),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .tvFocusHighlight(
                                    shape = RoundedCornerShape(12.dp),
                                    borderColor = MaterialTheme.colorScheme.error
                                )
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Logout,
                                contentDescription = strings.signOut,
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Hesaptan ${strings.signOut}",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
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
                    modifier = Modifier
                        .weight(1f)
                        .then(
                            if (!account.isSignedIn && activeTab == AccountSheetTab.EMAIL) {
                                Modifier.focusRequester(primaryFocusRequester)
                            } else {
                                Modifier
                            }
                        )
                        .tvFocusHighlight(shape = RoundedCornerShape(10.dp))
                )
                FilterChip(
                    selected = activeTab == AccountSheetTab.PAIRING_CODE,
                    onClick = {
                        activeTab = AccountSheetTab.PAIRING_CODE
                        feedbackError = null
                    },
                    leadingIcon = { Icon(Icons.Default.QrCode2, contentDescription = null, modifier = Modifier.size(15.dp)) },
                    label = { Text("Kod", fontSize = 11.sp, maxLines = 1) },
                    modifier = Modifier
                        .weight(1f)
                        .then(
                            if (!account.isSignedIn && activeTab == AccountSheetTab.PAIRING_CODE) {
                                Modifier.focusRequester(primaryFocusRequester)
                            } else {
                                Modifier
                            }
                        )
                        .tvFocusHighlight(shape = RoundedCornerShape(10.dp))
                )
                FilterChip(
                    selected = activeTab == AccountSheetTab.PAIRED_DEVICES,
                    onClick = {
                        activeTab = AccountSheetTab.PAIRED_DEVICES
                        feedbackError = null
                    },
                    leadingIcon = { Icon(Icons.Default.Devices, contentDescription = null, modifier = Modifier.size(15.dp)) },
                    label = { Text("Cihazlar (${pairedDevices.size})", fontSize = 11.sp, maxLines = 1) },
                    modifier = Modifier
                        .weight(1.25f)
                        .then(
                            if (!account.isSignedIn && activeTab == AccountSheetTab.PAIRED_DEVICES) {
                                Modifier.focusRequester(primaryFocusRequester)
                            } else {
                                Modifier
                            }
                        )
                        .tvFocusHighlight(shape = RoundedCornerShape(10.dp))
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            when (activeTab) {
                AccountSheetTab.EMAIL -> {
                    if (isEmailSignedIn && !isEditingEmailForm) {
                        // Oturum zaten açıkken giriş kutularını gizle; sadece özet + Düzenle / Değiştir çubuğu göster
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Mail,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Aktif E-posta Oturumu",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = account.email,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                                    ) {
                                        Text(
                                            text = "Bağlı",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }

                                OutlinedButton(
                                    onClick = {
                                        emailInput = account.email
                                        displayNameInput = account.displayName
                                        passwordInput = ""
                                        feedbackError = null
                                        feedbackSuccess = null
                                        isEditingEmailForm = true
                                        scope.launch {
                                            delay(90L)
                                            emailFieldFocusRequester.safeRequestFocus()
                                        }
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .focusRequester(emailEditToggleFocusRequester)
                                        .tvFocusHighlight(shape = RoundedCornerShape(12.dp))
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Edit,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Düzenle / Değiştir", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    } else {
                        if (isTv && !isEmailSignedIn) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.QrCode2,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = "Fire TV İpucu: E-posta yazmak yerine 'Kod' sekmesinden telefondaki 6 haneli kodla hızlıca giriş yapabilirsiniz.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    TextButton(
                                        onClick = {
                                            activeTab = AccountSheetTab.PAIRING_CODE
                                            feedbackError = null
                                        },
                                        modifier = Modifier.tvFocusHighlight(shape = RoundedCornerShape(10.dp))
                                    ) {
                                        Text("Kod", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                        }
                        Text(
                            text = "Telefon ve Firestick'te aynı e-posta ve şifre ile giriş yapın; izleme geçmişi, favoriler, kaydedilenler, altyazı ayarları ve özel siteleriniz Falcon Bulut (AES-256 şifreli) ve Wi-Fi üzerinden otomatik eşitlenir.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        TvFriendlyOutlinedTextField(
                            value = emailInput,
                            onValueChange = {
                                emailInput = it
                                feedbackError = null
                            },
                            labelText = "E-posta adresi",
                            placeholderText = "ornek@mail.com",
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Email,
                                autoCorrectEnabled = false,
                                imeAction = ImeAction.Next
                            ),
                            shape = RoundedCornerShape(14.dp),
                            containerFocusRequester = emailFieldFocusRequester,
                            onNextOrDone = {
                                if (isTv) {
                                    // E-posta yazıp Next'e basınca doğrudan Şifre alanını yazma modunda aç
                                    passwordEditTrigger++
                                } else {
                                    passwordFieldFocusRequester.safeRequestFocus()
                                }
                            }
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        TvFriendlyOutlinedTextField(
                            value = passwordInput,
                            onValueChange = {
                                passwordInput = it
                                feedbackError = null
                            },
                            labelText = "Şifre",
                            placeholderText = "Şifrenizi girin",
                            isPassword = true,
                            passwordVisible = passwordVisible,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Password,
                                autoCorrectEnabled = false,
                                imeAction = if (isTv) ImeAction.Done else ImeAction.Next
                            ),
                            trailingIcon = if (!isTv) {
                                {
                                    IconButton(
                                        onClick = { passwordVisible = !passwordVisible },
                                        modifier = Modifier.tvFocusHighlight(shape = CircleShape)
                                    ) {
                                        Icon(
                                            imageVector = if (passwordVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                            contentDescription = null
                                        )
                                    }
                                }
                            } else null,
                            shape = RoundedCornerShape(14.dp),
                            containerFocusRequester = passwordFieldFocusRequester,
                            externalEditTrigger = passwordEditTrigger,
                            onNextOrDone = {
                                scope.launch {
                                    delay(60L)
                                    if (isTv) {
                                        // Şifre tamamlanınca klavyeyi kapat ve doğrudan Giriş Yap butonuna odaklan
                                        emailSubmitFocusRequester.safeRequestFocus()
                                    } else {
                                        displayNameFieldFocusRequester.safeRequestFocus()
                                    }
                                }
                            }
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        TvFriendlyOutlinedTextField(
                            value = displayNameInput,
                            onValueChange = { displayNameInput = it },
                            labelText = "Görünen ad (isteğe bağlı)",
                            placeholderText = "Örn: Salon TV",
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            shape = RoundedCornerShape(14.dp),
                            containerFocusRequester = displayNameFieldFocusRequester,
                            onNextOrDone = {
                                scope.launch {
                                    delay(60L)
                                    emailSubmitFocusRequester.safeRequestFocus()
                                }
                            }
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
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (isEmailSignedIn) {
                                OutlinedButton(
                                    onClick = {
                                        emailInput = account.email
                                        displayNameInput = account.displayName
                                        passwordInput = ""
                                        feedbackError = null
                                        isEditingEmailForm = false
                                        scope.launch {
                                            delay(90L)
                                            if (!emailEditToggleFocusRequester.safeRequestFocus()) {
                                                primaryFocusRequester.safeRequestFocus()
                                            }
                                        }
                                    },
                                    enabled = !isSyncingNow,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .weight(0.4f)
                                        .tvFocusHighlight(shape = RoundedCornerShape(14.dp))
                                ) {
                                    Text("İptal", fontWeight = FontWeight.SemiBold)
                                }
                            }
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
                                            isEditingEmailForm = false
                                            scope.launch {
                                                delay(100L)
                                                if (!emailEditToggleFocusRequester.safeRequestFocus()) {
                                                    primaryFocusRequester.safeRequestFocus()
                                                }
                                            }
                                        }.onFailure { err ->
                                            feedbackSuccess = null
                                            feedbackError = err.message
                                        }
                                    }
                                },
                                enabled = !isSyncingNow,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(if (isEmailSignedIn) 0.6f else 1f)
                                    .focusRequester(emailSubmitFocusRequester)
                                    .tvFocusHighlight(shape = RoundedCornerShape(14.dp))
                            ) {
                                if (isSyncingNow) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                        color = MaterialTheme.colorScheme.onPrimary
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Kaydediliyor...", fontWeight = FontWeight.Bold)
                                } else {
                                    Text(
                                        if (isEmailSignedIn) "Kaydet & Eşitle" else strings.signInWithEmail,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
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
                                onClick = onRegeneratePairingCode,
                                modifier = Modifier.tvFocusHighlight(shape = RoundedCornerShape(10.dp))
                            ) {
                                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Yeni Kod Üret")
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    TvFriendlyOutlinedTextField(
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
                        labelText = "Diğer Cihazın Eşleştirme Kodu (6 karakter)",
                        placeholderText = "ABC-123",
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Ascii,
                            autoCorrectEnabled = false,
                            imeAction = if (isTv) ImeAction.Done else ImeAction.Next
                        ),
                        shape = RoundedCornerShape(14.dp),
                        containerFocusRequester = pairingCodeFieldFocusRequester,
                        onNextOrDone = {
                            scope.launch {
                                delay(60L)
                                if (isTv) {
                                    pairingSubmitFocusRequester.safeRequestFocus()
                                } else {
                                    deviceNameFieldFocusRequester.safeRequestFocus()
                                }
                            }
                        }
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    TvFriendlyOutlinedTextField(
                        value = deviceNameInput,
                        onValueChange = { deviceNameInput = it },
                        labelText = "Cihaz Adı (isteğe bağlı, örn. Salon TV)",
                        placeholderText = "Fire TV / Telefonum",
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        shape = RoundedCornerShape(14.dp),
                        containerFocusRequester = deviceNameFieldFocusRequester,
                        onNextOrDone = {
                            scope.launch {
                                delay(60L)
                                pairingSubmitFocusRequester.safeRequestFocus()
                            }
                        }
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
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(pairingSubmitFocusRequester)
                            .tvFocusHighlight(shape = RoundedCornerShape(14.dp))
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
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.tvFocusHighlight(shape = RoundedCornerShape(12.dp))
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
                                                modifier = Modifier
                                                    .size(38.dp)
                                                    .tvFocusHighlight(shape = CircleShape)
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
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .tvFocusHighlight(shape = RoundedCornerShape(14.dp))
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
    val focusManager = LocalFocusManager.current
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
                    .tvFocusHighlight(shape = RoundedCornerShape(14.dp), scaleFactor = 1.01f)
                    .clip(RoundedCornerShape(14.dp))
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
                    TvFriendlyOutlinedTextField(
                        value = manualPeerInput,
                        onValueChange = onManualPeerChange,
                        labelText = "Diğer Cihaz IP Adresi (isteğe bağlı)",
                        placeholderText = "192.168.1.42:45872",
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        shape = RoundedCornerShape(12.dp),
                        onNextOrDone = { focusManager.moveFocus(FocusDirection.Down) }
                    )
                    TvFriendlyOutlinedTextField(
                        value = cloudUrlInput,
                        onValueChange = onCloudUrlChange,
                        labelText = "Özel Firebase RTDB URL (boş = varsayılan Falcon Bulut)",
                        placeholderText = "Varsayılan Falcon Bulut sunucusu aktif",
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        shape = RoundedCornerShape(12.dp),
                        onNextOrDone = { focusManager.moveFocus(FocusDirection.Down) }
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
                        modifier = Modifier
                            .align(Alignment.End)
                            .tvFocusHighlight(shape = RoundedCornerShape(10.dp))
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
    onSubtitleLanguageChange: (SubtitleLanguagePreference) -> Unit,
    onSubtitleAlwaysOnChange: (Boolean) -> Unit,
    onSubtitleTextSizeScaleChange: (Float) -> Unit = {},
    onSubtitleFontFamilyChange: (SubtitleFontFamily) -> Unit = {},
    onSubtitleBoldChange: (Boolean) -> Unit = {},
    onSubtitleTextColorHexChange: (Long) -> Unit = {},
    onSubtitleBackgroundStyleChange: (SubtitleBackgroundStyle) -> Unit = {},
    onSubtitleEdgeStyleChange: (SubtitleEdgeStyle) -> Unit = {},
    onResetSubtitleStyle: () -> Unit = {},
    onDismiss: () -> Unit
) {
    val strings = LocalFalconStrings.current
    val normalizedSettings = remember(settings) { settings.normalized() }
    val scrollState = rememberScrollState()

    AdaptiveSheetContainer(onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(scrollState)
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SheetHeaderRow(
                icon = Icons.Default.Subtitles,
                title = "Altyazı Ayarları",
                onClose = onDismiss
            )

            SettingSwitchCard(
                icon = Icons.Default.Subtitles,
                title = "Altyazı Her Zaman Açık",
                subtitle = "Video başladığında altyazı otomatik açılsın",
                checked = normalizedSettings.subtitlesAlwaysOn,
                highlighted = false,
                onCheckedChange = onSubtitleAlwaysOnChange
            )

            SettingSectionCard(
                icon = Icons.Default.Language,
                title = strings.subtitle,
                subtitle = "Tercih edilen öncelikli dil",
                highlighted = false
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ChoiceChipOption(
                        label = strings.turkish,
                        selected = normalizedSettings.preferredSubtitleLanguage == SubtitleLanguagePreference.TURKISH,
                        onClick = { onSubtitleLanguageChange(SubtitleLanguagePreference.TURKISH) },
                        modifier = Modifier.weight(1f)
                    )
                    ChoiceChipOption(
                        label = strings.original,
                        selected = normalizedSettings.preferredSubtitleLanguage == SubtitleLanguagePreference.ORIGINAL,
                        onClick = { onSubtitleLanguageChange(SubtitleLanguagePreference.ORIGINAL) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            SettingSectionCard(
                icon = Icons.Default.ClosedCaption,
                title = strings.externalSubtitle,
                subtitle = "Harici ve gömülü altyazılar için görünüm ayarları",
                highlighted = false
            ) {
                ExternalSubtitleAppearanceControls(
                    settings = normalizedSettings,
                    onSizeScaleChange = onSubtitleTextSizeScaleChange,
                    onFontFamilyChange = onSubtitleFontFamilyChange,
                    onBoldChange = onSubtitleBoldChange,
                    onTextColorChange = onSubtitleTextColorHexChange,
                    onBackgroundStyleChange = onSubtitleBackgroundStyleChange,
                    onEdgeStyleChange = onSubtitleEdgeStyleChange,
                    onReset = onResetSubtitleStyle
                )
            }
        }
    }
}

@Composable
private fun ExternalSubtitleAppearanceControls(
    settings: PlaybackSettings,
    onSizeScaleChange: (Float) -> Unit,
    onFontFamilyChange: (SubtitleFontFamily) -> Unit,
    onBoldChange: (Boolean) -> Unit,
    onTextColorChange: (Long) -> Unit,
    onBackgroundStyleChange: (SubtitleBackgroundStyle) -> Unit,
    onEdgeStyleChange: (SubtitleEdgeStyle) -> Unit,
    onReset: () -> Unit
) {
    val previewFontFamily = when (settings.subtitleFontFamily) {
        SubtitleFontFamily.DEFAULT -> FontFamily.Default
        SubtitleFontFamily.SANS_SERIF -> FontFamily.SansSerif
        SubtitleFontFamily.SERIF -> FontFamily.Serif
        SubtitleFontFamily.MONOSPACE -> FontFamily.Monospace
    }
    val previewTextColor = Color(settings.subtitleTextColorHex)
    val previewBgColor = Color(settings.subtitleBackgroundStyle.argbColor)
    val previewFontSizeSp = (14.5f * settings.subtitleTextSizeScale).coerceIn(11f, 28f).sp
    val previewShadow = when (settings.subtitleEdgeStyle) {
        SubtitleEdgeStyle.DROP_SHADOW -> Shadow(
            color = Color.Black,
            offset = Offset(2f, 2f),
            blurRadius = 4f
        )
        SubtitleEdgeStyle.OUTLINE -> Shadow(
            color = Color.Black,
            offset = Offset(0f, 0f),
            blurRadius = 6f
        )
        SubtitleEdgeStyle.RAISED -> Shadow(
            color = Color.Black,
            offset = Offset(1.5f, 2.5f),
            blurRadius = 1.5f
        )
        SubtitleEdgeStyle.NONE -> null
    }
    val sizePercent = (settings.subtitleTextSizeScale * 100f).roundToInt()

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Live Preview Frame
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(92.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFF15192B), Color(0xFF0A0D16), Color(0xFF1A1E2F))
                    )
                )
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
                .padding(horizontal = 12.dp, vertical = 10.dp),
            contentAlignment = Alignment.BottomCenter
        ) {
            Text(
                text = "CANLI ÖNİZLEME",
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.2.sp,
                color = Color.White.copy(alpha = 0.45f),
                modifier = Modifier.align(Alignment.TopStart)
            )
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(previewBgColor)
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    text = "Örnek Türkçe altyazı görünümü • çğıİöşü",
                    color = previewTextColor,
                    fontFamily = previewFontFamily,
                    fontWeight = if (settings.subtitleBold) FontWeight.Bold else FontWeight.Normal,
                    fontSize = previewFontSizeSp,
                    textAlign = TextAlign.Center,
                    style = TextStyle(shadow = previewShadow),
                    maxLines = 2
                )
            }
        }

        // 1. Boyut (Size)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Yazı Boyutu",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilledTonalIconButton(
                        onClick = { onSizeScaleChange((settings.subtitleTextSizeScale - 0.10f).coerceAtLeast(SubtitleStyleDefaults.MIN_TEXT_SIZE_SCALE)) },
                        modifier = Modifier
                            .size(32.dp)
                            .tvFocusHighlight(shape = CircleShape)
                    ) {
                        Icon(Icons.Default.Remove, contentDescription = "Küçült", modifier = Modifier.size(16.dp))
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                    ) {
                        Text(
                            text = "%$sizePercent",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    FilledTonalIconButton(
                        onClick = { onSizeScaleChange((settings.subtitleTextSizeScale + 0.10f).coerceAtMost(SubtitleStyleDefaults.MAX_TEXT_SIZE_SCALE)) },
                        modifier = Modifier
                            .size(32.dp)
                            .tvFocusHighlight(shape = CircleShape)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Büyüt", modifier = Modifier.size(16.dp))
                    }
                }
            }

            Slider(
                value = settings.subtitleTextSizeScale,
                onValueChange = onSizeScaleChange,
                valueRange = SubtitleStyleDefaults.MIN_TEXT_SIZE_SCALE..SubtitleStyleDefaults.MAX_TEXT_SIZE_SCALE,
                steps = 12,
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                SubtitleStyleDefaults.SIZE_PRESETS.forEach { (label, presetScale) ->
                    val isSelected = kotlin.math.abs(settings.subtitleTextSizeScale - presetScale) < 0.06f
                    ChoiceChipOption(
                        label = label,
                        selected = isSelected,
                        onClick = { onSizeScaleChange(presetScale) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // 2. Yazı Tipi (Font Family)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "Yazı Tipi",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold
            )
            val fontItems = SubtitleFontFamily.entries
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                fontItems.take(2).forEach { font ->
                    ChoiceChipOption(
                        label = font.labelTr,
                        selected = settings.subtitleFontFamily == font,
                        onClick = { onFontFamilyChange(font) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                fontItems.drop(2).forEach { font ->
                    ChoiceChipOption(
                        label = font.labelTr,
                        selected = settings.subtitleFontFamily == font,
                        onClick = { onFontFamilyChange(font) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // 3. Kalınlık (Weight)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "Yazı Kalınlığı",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ChoiceChipOption(
                    label = "Normal",
                    selected = !settings.subtitleBold,
                    onClick = { onBoldChange(false) },
                    modifier = Modifier.weight(1f)
                )
                ChoiceChipOption(
                    label = "Kalın",
                    selected = settings.subtitleBold,
                    onClick = { onBoldChange(true) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // 4. Yazı Rengi (Color Swatches)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Yazı Rengi",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = SubtitleStyleDefaults.colorNameTr(settings.subtitleTextColorHex),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                SubtitleStyleDefaults.COLOR_PRESETS.forEach { preset ->
                    val isSelected = settings.subtitleTextColorHex == preset.argbHex
                    Surface(
                        shape = CircleShape,
                        color = Color(preset.argbHex),
                        border = BorderStroke(
                            width = if (isSelected) 3.dp else 1.5.dp,
                            color = if (isSelected) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.45f)
                        ),
                        modifier = Modifier
                            .size(40.dp)
                            .tvFocusHighlight(shape = CircleShape, scaleOnFocus = 1.12f)
                            .clip(CircleShape)
                            .clickable { onTextColorChange(preset.argbHex) }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = preset.nameTr,
                                    tint = Color.Black,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // 5. Arka Plan / Fon (Background Style)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "Arka Plan (Fon)",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold
            )
            val bgStyles = SubtitleBackgroundStyle.entries
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                bgStyles.take(2).forEach { bg ->
                    ChoiceChipOption(
                        label = bg.labelTr,
                        selected = settings.subtitleBackgroundStyle == bg,
                        onClick = { onBackgroundStyleChange(bg) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                bgStyles.drop(2).forEach { bg ->
                    ChoiceChipOption(
                        label = bg.labelTr,
                        selected = settings.subtitleBackgroundStyle == bg,
                        onClick = { onBackgroundStyleChange(bg) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // 6. Kenarlık / Gölge (Edge Style)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "Kenarlık ve Gölge",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold
            )
            val edgeStyles = SubtitleEdgeStyle.entries
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                edgeStyles.take(2).forEach { edge ->
                    ChoiceChipOption(
                        label = edge.labelTr,
                        selected = settings.subtitleEdgeStyle == edge,
                        onClick = { onEdgeStyleChange(edge) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                edgeStyles.drop(2).forEach { edge ->
                    ChoiceChipOption(
                        label = edge.labelTr,
                        selected = settings.subtitleEdgeStyle == edge,
                        onClick = { onEdgeStyleChange(edge) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Reset button
        OutlinedButton(
            onClick = onReset,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .tvFocusHighlight(shape = RoundedCornerShape(12.dp))
        ) {
            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Altyazı Stilini Varsayılana Sıfırla", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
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
    onLiveTvViewModeChange: (com.example.falcontv.data.model.LiveTvViewMode) -> Unit,
    onOpenM3uManager: () -> Unit = {},
    onOpenEpgManager: () -> Unit = {},
    onRestoreHiddenLiveTv: () -> Unit = {},
    onRefreshLiveTv: () -> Unit = {},
    onShowSplashAnimationChange: (Boolean) -> Unit,
    onPlayIntroSoundChange: (Boolean) -> Unit,
    voiceAssistantSettings: com.example.falcontv.data.model.VoiceAssistantSettings = com.example.falcontv.data.model.VoiceAssistantSettings(),
    onToggleVoiceAssistantEnabled: (Boolean) -> Unit = {},
    onToggleVoiceGeminiFallback: (Boolean) -> Unit = {},
    onToggleVoiceLanBridge: (Boolean) -> Unit = {},
    onSetVoiceDefaultTarget: (com.example.falcontv.data.voice.VoiceTarget) -> Unit = {},
    savedOmdbApiKey: String = "",
    onSaveOmdbApiKey: (String) -> Boolean = { false },
    onClearOmdbApiKey: () -> Unit = {},
    onAutoCheckUpdatesChange: (Boolean) -> Unit = {},
    onRequestNotificationPermission: () -> Unit = {},
    onUpdateFeedUrlSave: (String) -> Unit = {},
    onResetUpdateFeedUrl: () -> Unit = {},
    onCheckForUpdates: () -> Unit = {},
    onOpenUpdateDialog: () -> Unit = {},
    onDismiss: () -> Unit
) {
    val strings = LocalFalconStrings.current
    val context = LocalContext.current
    val isTvDevice = remember(context) { isTelevisionDevice(context) }
    val scrollState = rememberScrollState()

    var voiceSectionY by remember { mutableIntStateOf(0) }
    var geminiSectionY by remember { mutableIntStateOf(0) }
    var omdbSectionY by remember { mutableIntStateOf(0) }
    var updateSectionY by remember { mutableIntStateOf(0) }
    val geminiEditButtonFocusRequester = remember { FocusRequester() }
    val omdbEditButtonFocusRequester = remember { FocusRequester() }

    LaunchedEffect(focusSection, isTvDevice) {
        when (focusSection) {
            "voice_assistant" -> {
                delay(90L)
                val targetY = if (voiceSectionY > 0) (voiceSectionY - 24).coerceAtLeast(0) else 0
                scrollState.animateScrollTo(targetY)
            }
            "ai_healing" -> {
                delay(90L)
                val targetY = if (geminiSectionY > 0) (geminiSectionY - 24).coerceAtLeast(0) else scrollState.maxValue
                scrollState.animateScrollTo(targetY)
                if (isTvDevice) {
                    delay(60L)
                    geminiEditButtonFocusRequester.safeRequestFocus()
                }
            }
            "omdb_api_key" -> {
                delay(90L)
                val targetY = if (omdbSectionY > 0) (omdbSectionY - 24).coerceAtLeast(0) else scrollState.maxValue
                scrollState.animateScrollTo(targetY)
                if (isTvDevice) {
                    delay(60L)
                    omdbEditButtonFocusRequester.safeRequestFocus()
                }
            }
            "update" -> {
                delay(90L)
                val targetY = if (updateSectionY > 0) (updateSectionY - 24).coerceAtLeast(0) else scrollState.maxValue
                scrollState.animateScrollTo(targetY)
            }
        }
    }

    AdaptiveSheetContainer(onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(scrollState)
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
                        Triple(AppThemeMode.OCEAN, strings.oceanTheme, Color(0xFF080F1E)),
                        Triple(AppThemeMode.CINEMA, strings.cinemaTheme, Color(0xFF0D0D0D)),
                        Triple(AppThemeMode.AURORA, strings.auroraTheme, Color(0xFF050814)),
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
                                .tvFocusHighlight(shape = RoundedCornerShape(12.dp), scaleFactor = 1.01f)
                                .clip(RoundedCornerShape(12.dp))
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

            // Canlı TV Ayarları
            SettingSectionCard(
                icon = Icons.Default.LiveTv,
                title = "Canlı TV Ayarları",
                subtitle = "Görünüm modu, M3U/EPG listeleri ve kanal yönetimi",
                highlighted = focusSection == "livetv" || focusSection == "livetv_view_mode"
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Canlı TV Görünümü",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ChoiceChipOption(
                            label = "3 Sütunlu Rehber",
                            selected = settings.liveTvViewMode == com.example.falcontv.data.model.LiveTvViewMode.GUIDE_3COL,
                            onClick = { onLiveTvViewModeChange(com.example.falcontv.data.model.LiveTvViewMode.GUIDE_3COL) },
                            modifier = Modifier.weight(1f)
                        )
                        ChoiceChipOption(
                            label = "Görsel Vitrin",
                            selected = settings.liveTvViewMode == com.example.falcontv.data.model.LiveTvViewMode.SHOWCASE_GRID,
                            onClick = { onLiveTvViewModeChange(com.example.falcontv.data.model.LiveTvViewMode.SHOWCASE_GRID) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                onDismiss()
                                onOpenM3uManager()
                            },
                            modifier = Modifier
                                .weight(1f)
                                .tvFocusHighlight(shape = RoundedCornerShape(10.dp), scaleFactor = 1.02f)
                        ) {
                            Text("M3U Listeleri", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = {
                                onDismiss()
                                onOpenEpgManager()
                            },
                            modifier = Modifier
                                .weight(1f)
                                .tvFocusHighlight(shape = RoundedCornerShape(10.dp), scaleFactor = 1.02f)
                        ) {
                            Text("EPG Listeleri", maxLines = 1)
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                onDismiss()
                                onRestoreHiddenLiveTv()
                            },
                            modifier = Modifier
                                .weight(1f)
                                .tvFocusHighlight(shape = RoundedCornerShape(10.dp), scaleFactor = 1.02f)
                        ) {
                            Text("Gizlenenleri Geri Yükle", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = onRefreshLiveTv,
                            modifier = Modifier
                                .weight(1f)
                                .tvFocusHighlight(shape = RoundedCornerShape(10.dp), scaleFactor = 1.02f)
                        ) {
                            Text("Yenile", maxLines = 1)
                        }
                    }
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
                        onCheckedChange = onShowSplashAnimationChange,
                        modifier = Modifier.tvFocusHighlight(shape = RoundedCornerShape(16.dp), scaleFactor = 1.06f)
                    )
                }
            }

            // d2. Açılış Sesi (Açık / Kapalı)
            val playIntroSound = settings.playIntroSound ?: isTvDevice
            SettingSectionCard(
                icon = Icons.Default.Audiotrack,
                title = "Açılış Sesi (Intro)",
                subtitle = "Uygulama açılışında intro sesini çal",
                highlighted = focusSection == "intro_sound"
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (playIntroSound) strings.enabledLabel else strings.disabledLabel,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = if (playIntroSound) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Switch(
                        checked = playIntroSound,
                        onCheckedChange = onPlayIntroSoundChange,
                        modifier = Modifier.tvFocusHighlight(shape = RoundedCornerShape(16.dp), scaleFactor = 1.06f)
                    )
                }
            }

            // d2. Sesli Asistan (3 Katmanlı Yerel Tercihler)
            val speechAvailableInSheet = remember(context) {
                com.example.falcontv.data.voice.isSpeechRecognizerAvailable(context)
            }
            val geminiScope = rememberCoroutineScope()
            val aiSettingsRepo = remember(context.applicationContext) { com.example.falcontv.data.repository.AiSettingsRepository(context.applicationContext) }
            var savedAiKey by remember { mutableStateOf(aiSettingsRepo.getApiKey().orEmpty()) }
            var showGeminiKeyDialog by remember { mutableStateOf(false) }
            var geminiSavedMessage by remember { mutableStateOf<String?>(null) }
            val hasSavedAiKey = savedAiKey.isNotBlank()

            SettingSectionCard(
                icon = Icons.Default.Mic,
                title = "Sesli Asistan",
                subtitle = "Cihaz bazlı mikrofon, Gemini yedek ve LAN TV köprüsü tercihleri",
                highlighted = focusSection == "voice_assistant",
                modifier = Modifier.onGloballyPositioned { coords ->
                    voiceSectionY = coords.positionInParent().y.roundToInt()
                }
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Sesli Asistan (Mikrofon Butonu)",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (speechAvailableInSheet) {
                                    "Ses tanıma servisi (ACTION_RECOGNIZE_SPEECH) bu cihazda kullanılabilir"
                                } else {
                                    "Bu cihazda ses tanıma servisi bulunamadı (mikrofon otomatik gizlenir)"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (speechAvailableInSheet) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Switch(
                            checked = voiceAssistantSettings.voiceAssistantEnabled,
                            onCheckedChange = onToggleVoiceAssistantEnabled,
                            modifier = Modifier.tvFocusHighlight(shape = RoundedCornerShape(16.dp), scaleFactor = 1.06f)
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Gemini Akıllı Yedek (Opsiyonel)",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (hasSavedAiKey) {
                                    "API anahtarı kayıtlı (${com.example.falcontv.data.repository.AiSettingsRepository.maskApiKey(savedAiKey)})"
                                } else {
                                    "Gemini API anahtarı eksik — aşağıdan ekleyin"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (hasSavedAiKey) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.error
                                }
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Switch(
                            checked = voiceAssistantSettings.voiceGeminiFallbackEnabled,
                            onCheckedChange = onToggleVoiceGeminiFallback,
                            modifier = Modifier.tvFocusHighlight(shape = RoundedCornerShape(16.dp), scaleFactor = 1.06f)
                        )
                    }

                    if (!hasSavedAiKey) {
                        OutlinedButton(
                            onClick = {
                                geminiSavedMessage = null
                                showGeminiKeyDialog = true
                            },
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier.tvFocusHighlight(shape = RoundedCornerShape(10.dp))
                        ) {
                            Icon(
                                imageVector = Icons.Default.VpnKey,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Gemini API Anahtarı Ekle", fontWeight = FontWeight.SemiBold)
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "LAN TV Köprüsü (\"TV'de Aç\")",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (isTvDevice) {
                                    "Telefondan Gelen Komutları Kabul Et"
                                } else {
                                    "Aynı Wi-Fi'deki FalconTV TV cihazına sesli komut gönder"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Switch(
                            checked = voiceAssistantSettings.voiceLanBridgeEnabled,
                            onCheckedChange = onToggleVoiceLanBridge,
                            modifier = Modifier.tvFocusHighlight(shape = RoundedCornerShape(16.dp), scaleFactor = 1.06f)
                        )
                    }

                    if (!isTvDevice && voiceAssistantSettings.voiceLanBridgeEnabled) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val localSelected = voiceAssistantSettings.voiceDefaultTarget == com.example.falcontv.data.voice.VoiceTarget.LOCAL
                            val tvSelected = voiceAssistantSettings.voiceDefaultTarget == com.example.falcontv.data.voice.VoiceTarget.LAN_TV
                            FilterChip(
                                selected = localSelected,
                                onClick = { onSetVoiceDefaultTarget(com.example.falcontv.data.voice.VoiceTarget.LOCAL) },
                                label = { Text("Bu Cihaz") },
                                modifier = Modifier.tvFocusHighlight(shape = RoundedCornerShape(10.dp))
                            )
                            FilterChip(
                                selected = tvSelected,
                                onClick = { onSetVoiceDefaultTarget(com.example.falcontv.data.voice.VoiceTarget.LAN_TV) },
                                label = { Text("TV'de Aç") },
                                modifier = Modifier.tvFocusHighlight(shape = RoundedCornerShape(10.dp))
                            )
                        }
                    }
                }
            }

            // e. AI Kaynak Onarma (Gemini)
            SettingSectionCard(
                icon = Icons.Default.SmartToy,
                title = "AI Kaynak Onarma (Gemini)",
                subtitle = "Bozulan site kurallarını yapay zeka ile düzeltin",
                highlighted = focusSection == "ai_healing",
                modifier = Modifier.onGloballyPositioned { coords ->
                    geminiSectionY = coords.positionInParent().y.roundToInt()
                }
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "İçerik çekme kaynakları bozulduğunda, kendi Gemini API anahtarınızı kullanarak kuralları AI ile onarabilirsiniz. Anahtar cihazınızda güvenle (şifreli) saklanır.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.65f),
                        border = BorderStroke(
                            1.dp,
                            if (hasSavedAiKey) MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                            else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.VpnKey,
                                contentDescription = null,
                                tint = if (hasSavedAiKey) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (hasSavedAiKey) "API Anahtarı Kayıtlı" else "API Anahtarı Kayıtlı Değil",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                if (hasSavedAiKey) {
                                    Text(
                                        text = com.example.falcontv.data.repository.AiSettingsRepository.maskApiKey(savedAiKey),
                                        style = MaterialTheme.typography.bodySmall,
                                        fontFamily = FontFamily.Monospace,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                            OutlinedButton(
                                onClick = {
                                    geminiSavedMessage = null
                                    showGeminiKeyDialog = true
                                },
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier
                                    .focusRequester(geminiEditButtonFocusRequester)
                                    .tvFocusHighlight(shape = RoundedCornerShape(10.dp))
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Edit,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = if (hasSavedAiKey) "Düzenle" else "Anahtar Ekle",
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                    geminiSavedMessage?.let { msg ->
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.tertiary
                        )
                    }
                }
            }

            if (showGeminiKeyDialog) {
                GeminiApiKeyDialog(
                    savedGeminiApiKey = savedAiKey,
                    saveButtonLabel = strings.save,
                    onSave = { trimmedKey ->
                        if (aiSettingsRepo.saveApiKey(trimmedKey)) {
                            savedAiKey = trimmedKey
                            geminiSavedMessage = "API Anahtarı güvenli şekilde kaydedildi."
                        }
                        showGeminiKeyDialog = false
                        geminiScope.launch {
                            delay(90L)
                            geminiEditButtonFocusRequester.safeRequestFocus()
                        }
                    },
                    onKeepExisting = {
                        geminiSavedMessage = "Boş bırakıldığı için mevcut API anahtarı korundu."
                        showGeminiKeyDialog = false
                        geminiScope.launch {
                            delay(90L)
                            geminiEditButtonFocusRequester.safeRequestFocus()
                        }
                    },
                    onDismiss = {
                        showGeminiKeyDialog = false
                        geminiSavedMessage = if (hasSavedAiKey) "Mevcut API anahtarı korundu." else geminiSavedMessage
                        geminiScope.launch {
                            delay(90L)
                            geminiEditButtonFocusRequester.safeRequestFocus()
                        }
                    }
                )
            }

            // e2. OMDb API Anahtarı (IMDb puanı için)
            val omdbScope = rememberCoroutineScope()
            var showOmdbKeyDialog by remember { mutableStateOf(false) }
            var omdbFeedbackMessage by remember { mutableStateOf<String?>(null) }
            val hasSavedOmdbKey = savedOmdbApiKey.isNotBlank()
            val hasBuildConfigOmdbKey = BuildConfig.OMDB_API_KEY.isNotBlank()

            SettingSectionCard(
                icon = Icons.Default.VpnKey,
                title = "OMDb API Anahtarı (IMDb puanı için)",
                subtitle = if (hasBuildConfigOmdbKey) {
                    "İsteğe bağlı kişisel anahtar (boşsa varsayılan yedek kullanılır)"
                } else {
                    "IMDb puanlarını çekmek için kişisel OMDb API anahtarı"
                },
                highlighted = focusSection == "omdb_api_key",
                modifier = Modifier.onGloballyPositioned { coords ->
                    omdbSectionY = coords.positionInParent().y.roundToInt()
                }
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.65f),
                        border = BorderStroke(
                            1.dp,
                            if (hasSavedOmdbKey) MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                            else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.VpnKey,
                                contentDescription = null,
                                tint = if (hasSavedOmdbKey) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = when {
                                        hasSavedOmdbKey -> "Özel OMDb API Anahtarı Kayıtlı"
                                        hasBuildConfigOmdbKey -> "Varsayılan (BuildConfig) Anahtar Aktif"
                                        else -> "Kayıtlı Anahtar Yok"
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                if (hasSavedOmdbKey) {
                                    Text(
                                        text = com.example.falcontv.data.repository.AiSettingsRepository.maskApiKey(savedOmdbApiKey),
                                        style = MaterialTheme.typography.bodySmall,
                                        fontFamily = FontFamily.Monospace,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                            OutlinedButton(
                                onClick = {
                                    omdbFeedbackMessage = null
                                    showOmdbKeyDialog = true
                                },
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier
                                    .focusRequester(omdbEditButtonFocusRequester)
                                    .tvFocusHighlight(shape = RoundedCornerShape(10.dp))
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Edit,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = if (hasSavedOmdbKey) "Düzenle" else "OMDb Anahtarı Gir",
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    omdbFeedbackMessage?.let { msg ->
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.tertiary
                        )
                    }
                }
            }

            if (showOmdbKeyDialog) {
                OmdbApiKeyDialog(
                    savedOmdbApiKey = savedOmdbApiKey,
                    hasBuildConfigOmdbKey = hasBuildConfigOmdbKey,
                    saveButtonLabel = strings.save,
                    onSave = { trimmedKey ->
                        if (onSaveOmdbApiKey(trimmedKey)) {
                            omdbFeedbackMessage = "OMDb API anahtarı kaydedildi ve IMDb puan önbelleği yenilendi."
                            showOmdbKeyDialog = false
                            omdbScope.launch {
                                delay(90L)
                                omdbEditButtonFocusRequester.safeRequestFocus()
                            }
                        }
                    },
                    onKeepExisting = {
                        omdbFeedbackMessage = "Yeni değer girilmedi; mevcut kayıtlı anahtar korundu."
                        showOmdbKeyDialog = false
                        omdbScope.launch {
                            delay(90L)
                            omdbEditButtonFocusRequester.safeRequestFocus()
                        }
                    },
                    onClear = {
                        onClearOmdbApiKey()
                        omdbFeedbackMessage = if (hasBuildConfigOmdbKey) {
                            "Kayıtlı anahtar temizlendi; varsayılan (BuildConfig) anahtara dönüldü."
                        } else {
                            "Kayıtlı OMDb API anahtarı temizlendi."
                        }
                        showOmdbKeyDialog = false
                        omdbScope.launch {
                            delay(90L)
                            omdbEditButtonFocusRequester.safeRequestFocus()
                        }
                    },
                    onDismiss = {
                        showOmdbKeyDialog = false
                        omdbScope.launch {
                            delay(90L)
                            omdbEditButtonFocusRequester.safeRequestFocus()
                        }
                    }
                )
            }

            // f. Uygulama Güncellemesi (Uygulama İçi OTA Güncelleme)
            var feedUrlInput by remember(settings.updateFeedUrl) {
                mutableStateOf(settings.updateFeedUrl.ifBlank { AppUpdateHelper.DEFAULT_UPDATE_FEED_URL })
            }
            var showFeedEditor by remember { mutableStateOf(false) }
            var feedSavedMessage by remember { mutableStateOf<String?>(null) }

            SettingSectionCard(
                icon = Icons.Default.SystemUpdate,
                title = strings.appUpdate,
                subtitle = "Mevcut sürüm: v${BuildConfig.VERSION_NAME} (Kod: ${BuildConfig.VERSION_CODE})",
                highlighted = focusSection == "update",
                modifier = Modifier.onGloballyPositioned { coords ->
                    updateSectionY = coords.positionInParent().y.roundToInt()
                }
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
                            onCheckedChange = onAutoCheckUpdatesChange,
                            modifier = Modifier.tvFocusHighlight(shape = RoundedCornerShape(16.dp), scaleFactor = 1.06f)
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
                                TextButton(
                                    onClick = onRequestNotificationPermission,
                                    modifier = Modifier.tvFocusHighlight(shape = RoundedCornerShape(10.dp), scaleFactor = 1.03f)
                                ) {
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
                            modifier = Modifier
                                .weight(1f)
                                .tvFocusHighlight(shape = RoundedCornerShape(50), scaleFactor = 1.03f)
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
                            },
                            modifier = Modifier.tvFocusHighlight(shape = RoundedCornerShape(50), scaleFactor = 1.03f)
                        ) {
                            Text(if (showFeedEditor) "Gizle" else "Kaynak")
                        }
                    }

                    if (showFeedEditor) {
                        TvFriendlyOutlinedTextField(
                            value = feedUrlInput,
                            onValueChange = {
                                feedUrlInput = it
                                feedSavedMessage = null
                            },
                            labelText = strings.updateSourceUrl,
                            placeholderText = "https://github.com/kullanici/repo veya update.json",
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            shape = RoundedCornerShape(12.dp)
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
                                modifier = Modifier
                                    .weight(1f)
                                    .tvFocusHighlight(shape = RoundedCornerShape(50), scaleFactor = 1.03f)
                            ) {
                                Text(strings.save)
                            }
                            OutlinedButton(
                                onClick = {
                                    onResetUpdateFeedUrl()
                                    feedUrlInput = AppUpdateHelper.DEFAULT_UPDATE_FEED_URL
                                    feedSavedMessage = "Varsayılan GitHub kaynağı geri yüklendi."
                                },
                                modifier = Modifier.tvFocusHighlight(shape = RoundedCornerShape(50), scaleFactor = 1.03f)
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
                    val currentVersionStr = "v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})"
                    val targetVersionStr = if (info.versionCode != null && info.versionCode > 0) {
                        "v${info.versionName} (${info.versionCode})"
                    } else {
                        "v${info.versionName}"
                    }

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
                                text = "$currentVersionStr  →  $targetVersionStr",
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

                    val cleanNotes = remember(info.releaseNotes) {
                        AppUpdateHelper.cleanReleaseNotes(info.releaseNotes)
                    }

                    if (cleanNotes.isNotBlank()) {
                        Text(
                            text = "Yenilikler",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 180.dp)
                                .verticalScroll(rememberScrollState())
                                .focusable()
                                .tvFocusHighlight(
                                    shape = RoundedCornerShape(10.dp),
                                    scaleOnFocus = 1.0f,
                                    focusedBackgroundColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                                )
                        ) {
                            Text(
                                text = cleanNotes,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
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
                    Button(
                        onClick = onStartDownload,
                        modifier = Modifier.tvFocusHighlight(shape = RoundedCornerShape(50), scaleFactor = 1.04f)
                    ) {
                        Text("İndir ve Kur")
                    }
                }
                is AppUpdateState.Downloading -> {
                    OutlinedButton(
                        onClick = onCancelDownload,
                        modifier = Modifier.tvFocusHighlight(shape = RoundedCornerShape(50), scaleFactor = 1.04f)
                    ) {
                        Text("İptal")
                    }
                }
                is AppUpdateState.ReadyToInstall -> {
                    if (updateState.needsInstallPermission) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = onOpenPermissionSettings,
                                modifier = Modifier.tvFocusHighlight(shape = RoundedCornerShape(50), scaleFactor = 1.04f)
                            ) {
                                Text("İzin Ver")
                            }
                            Button(
                                onClick = onInstallNow,
                                modifier = Modifier.tvFocusHighlight(shape = RoundedCornerShape(50), scaleFactor = 1.04f)
                            ) {
                                Text("Şimdi Kur")
                            }
                        }
                    } else {
                        Button(
                            onClick = onInstallNow,
                            modifier = Modifier.tvFocusHighlight(shape = RoundedCornerShape(50), scaleFactor = 1.04f)
                        ) {
                            Text("Şimdi Kur")
                        }
                    }
                }
                is AppUpdateState.Error -> {
                    Button(
                        onClick = onRetryCheck,
                        modifier = Modifier.tvFocusHighlight(shape = RoundedCornerShape(50), scaleFactor = 1.04f)
                    ) {
                        Text("Tekrar Dene")
                    }
                }
                else -> {
                    Button(
                        onClick = { onDismiss(false) },
                        modifier = Modifier.tvFocusHighlight(shape = RoundedCornerShape(50), scaleFactor = 1.04f)
                    ) {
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
                    },
                    modifier = Modifier.tvFocusHighlight(shape = RoundedCornerShape(10.dp), scaleFactor = 1.04f)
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
        IconButton(
            onClick = onClose,
            modifier = Modifier.tvFocusHighlight(shape = CircleShape)
        ) {
            Icon(Icons.Default.Close, contentDescription = "Kapat")
        }
    }
}

@Composable
private fun GeminiApiKeyDialog(
    savedGeminiApiKey: String,
    saveButtonLabel: String,
    onSave: (String) -> Unit,
    onKeepExisting: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val view = LocalView.current
    val isTvDevice = remember(context) { isTelevisionDevice(context) }
    val dialogScope = rememberCoroutineScope()
    val geminiDialogInputFocusRequester = remember { FocusRequester() }
    val geminiDialogSaveFocusRequester = remember { FocusRequester() }
    var geminiKeyInput by remember { mutableStateOf("") }
    var geminiDialogError by remember { mutableStateOf<String?>(null) }
    val hasSavedGeminiKey = savedGeminiApiKey.isNotBlank()

    LaunchedEffect(isTvDevice) {
        if (isTvDevice) {
            delay(90L)
            geminiDialogInputFocusRequester.safeRequestFocus()
        }
    }

    val safeDismiss = {
        hideSoftKeyboardForcefully(context, view)
        onDismiss()
    }

    Dialog(
        onDismissRequest = safeDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = true
        )
    ) {
        ForceHideImeOnPauseEffect()
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
            tonalElevation = 8.dp,
            modifier = Modifier
                .fillMaxWidth(if (isTvDevice) 0.72f else 0.92f)
                .widthIn(min = 320.dp, max = 560.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.SmartToy,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "AI Kaynak Onarma (Gemini)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                }

                TvFriendlyOutlinedTextField(
                    value = geminiKeyInput,
                    onValueChange = {
                        geminiKeyInput = it
                        geminiDialogError = null
                    },
                    labelText = if (hasSavedGeminiKey) "Yeni Gemini API Key" else "Gemini API Key",
                    placeholderText = "AIzaSy...",
                    keyboardOptions = KeyboardOptions(
                        autoCorrectEnabled = false,
                        imeAction = ImeAction.Done
                    ),
                    shape = RoundedCornerShape(12.dp),
                    containerFocusRequester = geminiDialogInputFocusRequester,
                    onNextOrDone = {
                        dialogScope.launch {
                            delay(60L)
                            geminiDialogSaveFocusRequester.safeRequestFocus()
                        }
                    }
                )

                if (hasSavedGeminiKey) {
                    Text(
                        text = "Mevcut anahtar (${com.example.falcontv.data.repository.AiSettingsRepository.maskApiKey(savedGeminiApiKey)}) korunur; boş bırakıp kapatırsanız silinmez.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                geminiDialogError?.let { err ->
                    Text(
                        text = err,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = safeDismiss,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(0.45f)
                            .tvFocusHighlight(shape = RoundedCornerShape(12.dp))
                    ) {
                        Text("İptal", fontWeight = FontWeight.SemiBold)
                    }
                    Button(
                        onClick = {
                            val trimmed = geminiKeyInput.trim()
                            when {
                                trimmed.isNotBlank() -> {
                                    hideSoftKeyboardForcefully(context, view)
                                    onSave(trimmed)
                                }
                                hasSavedGeminiKey -> {
                                    hideSoftKeyboardForcefully(context, view)
                                    onKeepExisting()
                                }
                                else -> {
                                    geminiDialogError = "Lütfen geçerli bir Gemini API anahtarı girin."
                                }
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(0.55f)
                            .focusRequester(geminiDialogSaveFocusRequester)
                            .tvFocusHighlight(shape = RoundedCornerShape(12.dp))
                    ) {
                        Text(saveButtonLabel, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun OmdbApiKeyDialog(
    savedOmdbApiKey: String,
    hasBuildConfigOmdbKey: Boolean,
    saveButtonLabel: String,
    onSave: (String) -> Unit,
    onKeepExisting: () -> Unit,
    onClear: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val view = LocalView.current
    val isTvDevice = remember(context) { isTelevisionDevice(context) }
    val dialogScope = rememberCoroutineScope()
    val omdbDialogInputFocusRequester = remember { FocusRequester() }
    val omdbDialogSaveFocusRequester = remember { FocusRequester() }
    var omdbKeyInput by remember { mutableStateOf("") }
    var omdbKeyVisible by remember { mutableStateOf(false) }
    var omdbDialogError by remember { mutableStateOf<String?>(null) }
    val hasSavedOmdbKey = savedOmdbApiKey.isNotBlank()

    LaunchedEffect(isTvDevice) {
        if (isTvDevice) {
            delay(90L)
            omdbDialogInputFocusRequester.safeRequestFocus()
        }
    }

    val safeDismiss = {
        hideSoftKeyboardForcefully(context, view)
        onDismiss()
    }

    Dialog(
        onDismissRequest = safeDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = true
        )
    ) {
        ForceHideImeOnPauseEffect()
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
            tonalElevation = 8.dp,
            modifier = Modifier
                .fillMaxWidth(if (isTvDevice) 0.72f else 0.92f)
                .widthIn(min = 320.dp, max = 560.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.VpnKey,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "OMDb API Anahtarı (IMDb puanı için)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                }

                TvFriendlyOutlinedTextField(
                    value = omdbKeyInput,
                    onValueChange = {
                        omdbKeyInput = it
                        omdbDialogError = null
                    },
                    labelText = if (hasSavedOmdbKey) "Yeni OMDb API Anahtarı" else "OMDb API Anahtarı",
                    placeholderText = "Örn: a1b2c3d4",
                    isPassword = true,
                    passwordVisible = omdbKeyVisible,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Password,
                        autoCorrectEnabled = false,
                        imeAction = ImeAction.Done
                    ),
                    trailingIcon = if (!isTvDevice) {
                        {
                            IconButton(
                                onClick = { omdbKeyVisible = !omdbKeyVisible },
                                modifier = Modifier.tvFocusHighlight(shape = CircleShape)
                            ) {
                                Icon(
                                    imageVector = if (omdbKeyVisible) {
                                        Icons.Default.VisibilityOff
                                    } else {
                                        Icons.Default.Visibility
                                    },
                                    contentDescription = if (omdbKeyVisible) "Anahtarı gizle" else "Anahtarı göster"
                                )
                            }
                        }
                    } else null,
                    shape = RoundedCornerShape(12.dp),
                    containerFocusRequester = omdbDialogInputFocusRequester,
                    onNextOrDone = {
                        dialogScope.launch {
                            delay(60L)
                            omdbDialogSaveFocusRequester.safeRequestFocus()
                        }
                    }
                )

                if (hasSavedOmdbKey) {
                    Text(
                        text = "Mevcut anahtar (${com.example.falcontv.data.repository.AiSettingsRepository.maskApiKey(savedOmdbApiKey)}) korunur; varsayılan yedeğe dönmek için Temizle butonunu kullanın.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (isTvDevice) {
                    OutlinedButton(
                        onClick = { omdbKeyVisible = !omdbKeyVisible },
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.tvFocusHighlight(shape = RoundedCornerShape(10.dp))
                    ) {
                        Icon(
                            imageVector = if (omdbKeyVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (omdbKeyVisible) "Anahtarı Gizle" else "Anahtarı Göster",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                omdbDialogError?.let { err ->
                    Text(
                        text = err,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = safeDismiss,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(if (hasSavedOmdbKey) 0.30f else 0.45f)
                            .tvFocusHighlight(shape = RoundedCornerShape(12.dp))
                    ) {
                        Text("İptal", fontWeight = FontWeight.SemiBold, maxLines = 1)
                    }
                    if (hasSavedOmdbKey) {
                        OutlinedButton(
                            onClick = {
                                hideSoftKeyboardForcefully(context, view)
                                onClear()
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(0.35f)
                                .tvFocusHighlight(shape = RoundedCornerShape(12.dp))
                        ) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Temizle", fontWeight = FontWeight.SemiBold, maxLines = 1)
                        }
                    }
                    Button(
                        onClick = {
                            val trimmed = omdbKeyInput.trim()
                            when {
                                trimmed.isNotBlank() -> {
                                    hideSoftKeyboardForcefully(context, view)
                                    onSave(trimmed)
                                }
                                hasSavedOmdbKey -> {
                                    hideSoftKeyboardForcefully(context, view)
                                    onKeepExisting()
                                }
                                else -> {
                                    omdbDialogError = if (hasBuildConfigOmdbKey) {
                                        "Anahtar girilmedi; varsayılan (BuildConfig) anahtar kullanılıyor."
                                    } else {
                                        "Lütfen geçerli bir OMDb API anahtarı girin."
                                    }
                                }
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(if (hasSavedOmdbKey) 0.35f else 0.55f)
                            .focusRequester(omdbDialogSaveFocusRequester)
                            .tvFocusHighlight(shape = RoundedCornerShape(12.dp))
                    ) {
                        Text(saveButtonLabel, fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingSectionCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    highlighted: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = if (highlighted) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null,
        modifier = modifier.fillMaxWidth()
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
            .tvFocusHighlight(shape = RoundedCornerShape(16.dp), scaleFactor = 1.01f)
            .clip(RoundedCornerShape(16.dp))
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
                onCheckedChange = null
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
        modifier = modifier.tvFocusHighlight(shape = RoundedCornerShape(10.dp))
    )
}

/**
 * Kanal ve klasör bazlı seçici geri yükleme penceresi.
 * Varsayılan gizli kanallar ve silinen M3U kanalları klasör başlıkları altında gruplanır;
 * TV D-Pad ve mobil dokunmatik ile tekil veya klasör bazlı geri yükleme yapılabilir.
 */
@Composable
fun SelectiveRestoreLiveTvSheet(
    hiddenChannels: List<MediaRepository.HiddenLiveTvChannel>,
    folderRenameMap: Map<String, String> = emptyMap(),
    onRestoreSelected: (List<MediaRepository.HiddenLiveTvChannel>) -> Unit,
    onRestoreAll: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val isTv = remember(context) { isTelevisionDevice(context) }

    fun itemId(item: MediaRepository.HiddenLiveTvChannel): String =
        "${if (item.isDefault) "def" else "m3u"}|${item.playlistId}|${item.canonicalKey}"

    val groupedFolders = remember(hiddenChannels) {
        hiddenChannels
            .groupBy { it.groupTitle.ifBlank { "Diğer" } }
            .entries
            .sortedWith(
                compareBy<Map.Entry<String, List<MediaRepository.HiddenLiveTvChannel>>> { entry ->
                    when (entry.key) {
                        "Varsayılan Kanallar" -> 0
                        "Diğer" -> 2
                        else -> 1
                    }
                }.thenBy { it.key.lowercase(Locale.ROOT) }
            )
            .map { (folder, items) ->
                folder to items.sortedBy { it.name.lowercase(Locale.ROOT) }
            }
    }

    var selectedIds by remember(hiddenChannels) {
        mutableStateOf(
            hiddenChannels
                .map { itemId(it) }
                .filter { it.isNotBlank() }
                .toSet()
                .let { emptySet<String>() }
        )
    }

    val validItemIds = remember(hiddenChannels) { hiddenChannels.map { itemId(it) }.toSet() }
    val effectiveSelectedIds = remember(selectedIds, validItemIds) {
        selectedIds.intersect(validItemIds)
    }
    val selectedItems = remember(hiddenChannels, effectiveSelectedIds) {
        hiddenChannels.filter { itemId(it) in effectiveSelectedIds }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = true
        )
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
            tonalElevation = 8.dp,
            modifier = Modifier
                .fillMaxWidth(if (isTv) 0.72f else 0.94f)
                .widthIn(max = 680.dp)
                .heightIn(min = 260.dp, max = if (isTv) 560.dp else 640.dp)
                .padding(vertical = 12.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = if (isTv) 20.dp else 16.dp, vertical = 16.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Restore,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Gizlenenleri Geri Yükle",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (hiddenChannels.isEmpty()) {
                                "Tüm Canlı TV kanalları görünür durumda"
                            } else {
                                "${hiddenChannels.size} gizli kanal • Klasör veya tekil seçim yapın"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.tvFocusHighlight(shape = CircleShape, isTv = isTv)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Kapat"
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))

                // Body
                if (hiddenChannels.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                            .padding(vertical = 40.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Default.LiveTv,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                                modifier = Modifier.size(40.dp)
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "Gizlenmiş Canlı TV kanalı bulunmuyor.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        groupedFolders.forEach { (folderTitle, folderItems) ->
                            val folderIds = folderItems.map { itemId(it) }
                            val selectedInFolder = folderIds.count { it in effectiveSelectedIds }
                            val toggleState = when {
                                selectedInFolder == 0 -> ToggleableState.Off
                                selectedInFolder == folderIds.size -> ToggleableState.On
                                else -> ToggleableState.Indeterminate
                            }

                            item(key = "restore_folder_$folderTitle") {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f),
                                    border = BorderStroke(
                                        1.dp,
                                        if (selectedInFolder > 0) {
                                            MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                                        } else {
                                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)
                                        }
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 4.dp)
                                        .tvFocusHighlight(shape = RoundedCornerShape(12.dp), scaleFactor = 1.01f, isTv = isTv)
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable {
                                            selectedIds = if (selectedInFolder == folderIds.size) {
                                                effectiveSelectedIds - folderIds.toSet()
                                            } else {
                                                effectiveSelectedIds + folderIds
                                            }
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        TriStateCheckbox(
                                            state = toggleState,
                                            onClick = null
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Icon(
                                            imageVector = Icons.Default.Folder,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = resolveFolderDisplayName(folderTitle, folderRenameMap),
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                                        ) {
                                            Text(
                                                text = if (selectedInFolder > 0) {
                                                    "$selectedInFolder / ${folderItems.size}"
                                                } else {
                                                    "${folderItems.size} gizli"
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            items(
                                items = folderItems,
                                key = { ch -> "restore_item_${itemId(ch)}" }
                            ) { ch ->
                                val id = itemId(ch)
                                val checked = id in effectiveSelectedIds
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (checked) {
                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                                    } else {
                                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 16.dp)
                                        .tvFocusHighlight(shape = RoundedCornerShape(10.dp), scaleFactor = 1.01f, isTv = isTv)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable {
                                            selectedIds = if (checked) {
                                                effectiveSelectedIds - id
                                            } else {
                                                effectiveSelectedIds + id
                                            }
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Checkbox(
                                            checked = checked,
                                            onCheckedChange = null
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = ch.name,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = if (checked) FontWeight.SemiBold else FontWeight.Normal,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                Spacer(modifier = Modifier.height(12.dp))

                // Bottom Action Buttons
                if (isTv) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = {
                                onRestoreSelected(selectedItems)
                                if (selectedItems.size >= hiddenChannels.size) {
                                    onDismiss()
                                }
                            },
                            enabled = selectedItems.isNotEmpty(),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1.4f)
                                .tvFocusHighlight(shape = RoundedCornerShape(12.dp), isTv = true)
                        ) {
                            Text(
                                text = "Seçilenleri Geri Yükle (${selectedItems.size})",
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                onRestoreAll()
                                onDismiss()
                            },
                            enabled = hiddenChannels.isNotEmpty(),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .tvFocusHighlight(shape = RoundedCornerShape(12.dp), isTv = true)
                        ) {
                            Text(
                                text = "Tümünü Geri Yükle",
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        OutlinedButton(
                            onClick = onDismiss,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.tvFocusHighlight(shape = RoundedCornerShape(12.dp), isTv = true)
                        ) {
                            Text("Kapat", maxLines = 1)
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                onRestoreSelected(selectedItems)
                                if (selectedItems.size >= hiddenChannels.size) {
                                    onDismiss()
                                }
                            },
                            enabled = selectedItems.isNotEmpty(),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .tvFocusHighlight(shape = RoundedCornerShape(12.dp), isTv = false)
                        ) {
                            Text(
                                text = "Seçilenleri Geri Yükle (${selectedItems.size})",
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    onRestoreAll()
                                    onDismiss()
                                },
                                enabled = hiddenChannels.isNotEmpty(),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .tvFocusHighlight(shape = RoundedCornerShape(12.dp), isTv = false)
                            ) {
                                Text("Tümünü Geri Yükle", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            OutlinedButton(
                                onClick = onDismiss,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.tvFocusHighlight(shape = RoundedCornerShape(12.dp), isTv = false)
                            ) {
                                Text("Kapat", maxLines = 1)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun LiveTvFolderOptionsPanelContent(
    rawGroupTitle: String,
    displayName: String,
    channelCount: Int,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    isTv: Boolean,
    onMoveFolder: (direction: String) -> Unit,
    onRequestRename: () -> Unit,
    onRequestDelete: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    firstFocusRequester: FocusRequester = remember { FocusRequester() }
) {
    val accentBlue = Color(0xFF38BDF8)
    val btnShape = RoundedCornerShape(10.dp)
    val defaultDisplay = categoryDisplayLabel(rawGroupTitle)
    val isCustomRenamed = !displayName.equals(defaultDisplay, ignoreCase = false)

    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.Folder,
                contentDescription = null,
                tint = accentBlue,
                modifier = Modifier.size(if (isTv) 20.dp else 18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Klasör Seçenekleri",
                color = Color.White,
                fontSize = if (isTv) 19.sp else 16.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (!isTv) {
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Kapat",
                        tint = Color.White
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = displayName,
            color = accentBlue,
            fontSize = if (isTv) 15.sp else 14.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = if (isCustomRenamed) {
                "$channelCount kanal • Orijinal: $defaultDisplay"
            } else {
                "$channelCount kanal"
            },
            color = Color(0xFF94A3B8),
            fontSize = 11.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )

        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = "Sıra Taşı",
            color = Color(0xFFCBD5E1),
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(modifier = Modifier.height(6.dp))

        val moveBtnPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = { onMoveFolder("UP") },
                shape = btnShape,
                contentPadding = moveBtnPadding,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF1E3A5F).copy(alpha = if (canMoveUp) 1f else 0.5f),
                    contentColor = Color.White.copy(alpha = if (canMoveUp) 1f else 0.6f)
                ),
                modifier = Modifier
                    .weight(1f)
                    .focusRequester(firstFocusRequester)
                    .tvFocusHighlight(shape = btnShape, isTv = isTv)
            ) {
                Text("Yukarı", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
            }
            Button(
                onClick = { onMoveFolder("DOWN") },
                shape = btnShape,
                contentPadding = moveBtnPadding,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF1E3A5F).copy(alpha = if (canMoveDown) 1f else 0.5f),
                    contentColor = Color.White.copy(alpha = if (canMoveDown) 1f else 0.6f)
                ),
                modifier = Modifier
                    .weight(1f)
                    .tvFocusHighlight(shape = btnShape, isTv = isTv)
            ) {
                Text("Aşağı", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = { onMoveFolder("TOP") },
                shape = btnShape,
                contentPadding = moveBtnPadding,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF1E3A5F).copy(alpha = if (canMoveUp) 1f else 0.5f),
                    contentColor = Color.White.copy(alpha = if (canMoveUp) 1f else 0.6f)
                ),
                modifier = Modifier
                    .weight(1f)
                    .tvFocusHighlight(shape = btnShape, isTv = isTv)
            ) {
                Text("En Üste", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
            }
            Button(
                onClick = { onMoveFolder("BOTTOM") },
                shape = btnShape,
                contentPadding = moveBtnPadding,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF1E3A5F).copy(alpha = if (canMoveDown) 1f else 0.5f),
                    contentColor = Color.White.copy(alpha = if (canMoveDown) 1f else 0.6f)
                ),
                modifier = Modifier
                    .weight(1f)
                    .tvFocusHighlight(shape = btnShape, isTv = isTv)
            ) {
                Text("En Alta", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
            }
        }

        Spacer(modifier = Modifier.height(14.dp))
        HorizontalDivider(color = Color.White.copy(alpha = 0.12f))
        Spacer(modifier = Modifier.height(12.dp))

        val actionBtnPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
        Button(
            onClick = onRequestRename,
            shape = btnShape,
            contentPadding = actionBtnPadding,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp)
                .tvFocusHighlight(shape = btnShape, isTv = isTv)
        ) {
            Icon(
                imageVector = Icons.Default.Edit,
                contentDescription = null,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text("Adını Değiştir", fontWeight = FontWeight.SemiBold, maxLines = 1)
        }

        Button(
            onClick = onRequestDelete,
            shape = btnShape,
            contentPadding = actionBtnPadding,
            colors = ButtonDefaults.buttonColors(
                containerColor = Color(0xFFDC2626),
                contentColor = Color.White
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp)
                .tvFocusHighlight(shape = btnShape, isTv = isTv)
        ) {
            Icon(
                imageVector = Icons.Default.Delete,
                contentDescription = null,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text("Klasörü Sil", color = Color.White, fontWeight = FontWeight.Bold, maxLines = 1)
        }

        Spacer(modifier = Modifier.height(10.dp))
        OutlinedButton(
            onClick = onDismiss,
            shape = btnShape,
            contentPadding = actionBtnPadding,
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
            modifier = Modifier
                .fillMaxWidth()
                .tvFocusHighlight(shape = btnShape, isTv = isTv)
        ) {
            Text("Kapat", color = Color.White, maxLines = 1)
        }
    }
}

@Composable
internal fun LiveTvFolderOptionsDialog(
    rawGroupTitle: String,
    displayName: String,
    channelCount: Int,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    isTv: Boolean,
    onMoveFolder: (direction: String) -> Unit,
    onRequestRename: () -> Unit,
    onRequestDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    val firstFocusRequester = remember { FocusRequester() }
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = true
        )
    ) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = Color(0xFF111827).copy(alpha = 0.94f),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
            modifier = Modifier
                .fillMaxWidth(if (isTv) 0.42f else 0.88f)
                .widthIn(max = 360.dp)
                .heightIn(max = 520.dp)
                .padding(vertical = 12.dp)
        ) {
            LiveTvFolderOptionsPanelContent(
                rawGroupTitle = rawGroupTitle,
                displayName = displayName,
                channelCount = channelCount,
                canMoveUp = canMoveUp,
                canMoveDown = canMoveDown,
                isTv = isTv,
                firstFocusRequester = firstFocusRequester,
                onMoveFolder = onMoveFolder,
                onRequestRename = onRequestRename,
                onRequestDelete = onRequestDelete,
                onDismiss = onDismiss,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
    LaunchedEffect(isTv) {
        if (isTv) {
            delay(60L)
            firstFocusRequester.safeRequestFocus()
        }
    }
}

@Composable
internal fun LiveTvFolderRenameDialog(
    rawGroupTitle: String,
    currentDisplayName: String,
    isTv: Boolean,
    onConfirmRename: (newName: String) -> Unit,
    onDismiss: () -> Unit
) {
    val focusManager = LocalFocusManager.current
    val btnShape = RoundedCornerShape(10.dp)
    var inputText by remember(rawGroupTitle, currentDisplayName) {
        mutableStateOf(currentDisplayName)
    }
    val defaultName = remember(rawGroupTitle) { categoryDisplayLabel(rawGroupTitle) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF0F172A),
        title = {
            Text(
                text = "Klasör Adını Değiştir",
                color = Color.White,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Orijinal ad: $defaultName",
                    color = Color(0xFF94A3B8),
                    fontSize = 12.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                OutlinedTextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    singleLine = true,
                    label = { Text("Klasör Adı") },
                    placeholder = { Text(defaultName) },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(
                        onDone = {
                            onConfirmRename(inputText.trim())
                            onDismiss()
                        }
                    ),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedBorderColor = Color(0xFF38BDF8),
                        unfocusedBorderColor = Color.White.copy(alpha = 0.25f),
                        focusedLabelColor = Color(0xFF38BDF8),
                        unfocusedLabelColor = Color(0xFF94A3B8)
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .tvDpadTextFieldNavigation(focusManager)
                )
                OutlinedButton(
                    onClick = {
                        onConfirmRename("")
                        onDismiss()
                    },
                    shape = btnShape,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .tvFocusHighlight(shape = btnShape, isTv = isTv)
                ) {
                    Icon(
                        imageVector = Icons.Default.Restore,
                        contentDescription = null,
                        tint = Color(0xFF38BDF8),
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Varsayılana Sıfırla", color = Color.White, fontSize = 13.sp, maxLines = 1)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onConfirmRename(inputText.trim())
                    onDismiss()
                },
                shape = btnShape,
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                modifier = Modifier.tvFocusHighlight(shape = btnShape, isTv = isTv)
            ) {
                Text("Kaydet", fontWeight = FontWeight.Bold, maxLines = 1)
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onDismiss,
                shape = btnShape,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
                modifier = Modifier.tvFocusHighlight(shape = btnShape, isTv = isTv)
            ) {
                Text("İptal", color = Color.White, maxLines = 1)
            }
        }
    )
}

@Composable
internal fun LiveTvFolderDeleteConfirmDialog(
    displayName: String,
    channelCount: Int,
    isTv: Boolean,
    onConfirmDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    val btnShape = RoundedCornerShape(10.dp)
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF0F172A),
        title = {
            Text(
                text = "Klasörü Sil",
                color = Color.White,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Text(
                text = "\"$displayName\" klasörü ve içindeki $channelCount kanal silinsin mi? İsterseniz Ayarlar > Canlı TV Ayarları > Gizlenenleri Geri Yükle'den geri alabilirsiniz.",
                color = Color.White.copy(alpha = 0.85f),
                fontSize = 14.sp
            )
        },
        confirmButton = {
            Button(
                onClick = {
                    onConfirmDelete()
                    onDismiss()
                },
                shape = btnShape,
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFFDC2626),
                    contentColor = Color.White
                ),
                modifier = Modifier.tvFocusHighlight(shape = btnShape, isTv = isTv)
            ) {
                Text("Klasörü Sil", color = Color.White, fontWeight = FontWeight.Bold, maxLines = 1)
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onDismiss,
                shape = btnShape,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
                modifier = Modifier.tvFocusHighlight(shape = btnShape, isTv = isTv)
            ) {
                Text("İptal", color = Color.White, maxLines = 1)
            }
        }
    )
}
