package com.example.falcontv.ui.screens

import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cast
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.falcontv.data.model.VoiceAssistantSettings
import com.example.falcontv.data.voice.VoiceRecommendationCard
import com.example.falcontv.data.voice.VoiceTarget
import com.example.falcontv.data.voice.VoiceUiState
import com.example.falcontv.data.voice.VoiceUiStatus
import kotlinx.coroutines.delay

/**
 * 3 Katmanlı Sesli Asistan paneli.
 * Fire OS 8 / API 30 uyumu için canlı `Modifier.blur` / `RenderEffect` KULLANMAZ;
 * koyu opak (~0.94f) yüzey ve TV D-Pad uyumlu `.tvFocusHighlight()` kullanır.
 */
@Composable
fun VoiceAssistantSheet(
    uiState: VoiceUiState,
    voiceSettings: VoiceAssistantSettings,
    isTv: Boolean,
    launchRequestNonce: Int,
    onSelectTarget: (VoiceTarget) -> Unit,
    onSpeechListeningStarted: () -> Unit,
    onTranscriptReceived: (String) -> Unit,
    onSpeechCancelledOrError: (String?) -> Unit,
    onCardSelected: (VoiceRecommendationCard) -> Unit,
    onRetrySpeak: () -> Unit,
    onDismiss: () -> Unit
) {
    val retryFocusRequester = remember { FocusRequester() }
    val scrollState = rememberScrollState()
    var lastLaunchedNonce by remember { mutableIntStateOf(0) }

    val speechLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val matches = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            val best = matches?.firstOrNull { !it.isNullOrBlank() }?.trim().orEmpty()
            if (best.isNotBlank()) {
                onTranscriptReceived(best)
            } else {
                onSpeechCancelledOrError("Ses algılanamadı. Tekrar konuşmayı deneyin.")
            }
        } else {
            onSpeechCancelledOrError(null)
        }
    }

    fun launchSpeechRecognizer() {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "tr-TR")
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "tr-TR")
            putExtra(RecognizerIntent.EXTRA_ONLY_RETURN_LANGUAGE_PREFERENCE, false)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
            putExtra(RecognizerIntent.EXTRA_PROMPT, "FalconTV Sesli Asistan — Ne izlemek istersiniz?")
        }
        onSpeechListeningStarted()
        val launched = runCatching {
            speechLauncher.launch(intent)
            true
        }.getOrDefault(false)
        if (!launched) {
            onSpeechCancelledOrError("Bu cihazda ses tanıma servisi başlatılamadı.")
        }
    }

    LaunchedEffect(launchRequestNonce, uiState.isVisible) {
        if (uiState.isVisible && launchRequestNonce > 0 && launchRequestNonce != lastLaunchedNonce) {
            lastLaunchedNonce = launchRequestNonce
            delay(80L)
            launchSpeechRecognizer()
        }
    }

    LaunchedEffect(isTv, uiState.status, uiState.cards.size) {
        if (isTv && !uiState.isBusy && uiState.cards.isEmpty()) {
            delay(90L)
            retryFocusRequester.safeRequestFocus()
        }
    }

    val panelBackground = Color(0xF00B1020) // ~0.94f koyu opak (blur yok)
    val cardBackground = Color(0xEB131B2E)
    val accentBlue = Color(0xFF00A8FF)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            dismissOnBackPress = true,
            dismissOnClickOutside = !uiState.isBusy,
            usePlatformDefaultWidth = false
        )
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = panelBackground,
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
            shadowElevation = 18.dp,
            modifier = Modifier
                .fillMaxWidth(if (isTv) 0.62f else 0.92f)
                .widthIn(max = 620.dp)
                .heightIn(max = if (isTv) 540.dp else 640.dp)
                .padding(horizontal = 8.dp, vertical = 12.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(scrollState)
                    .padding(horizontal = 20.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Üst Başlık
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(accentBlue.copy(alpha = 0.18f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Mic,
                            contentDescription = null,
                            tint = accentBlue,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Sesli Asistan",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        val tierCaption = buildList {
                            add("Yerel Motor")
                            if (voiceSettings.voiceGeminiFallbackEnabled) add("Gemini Yedek")
                            if (voiceSettings.voiceLanBridgeEnabled) add(if (isTv) "TV Alıcı" else "LAN TV")
                        }.joinToString(" • ")
                        Text(
                            text = tierCaption,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF94A3B8)
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(36.dp)
                            .tvFocusHighlight(shape = CircleShape, isTv = isTv)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Kapat",
                            tint = Color(0xFFCBD5E1),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                // Mobilde Katman 3 açıksa Hedef Seçici Çipi ("Bu Cihaz" / "TV'de Aç")
                if (voiceSettings.voiceLanBridgeEnabled && !isTv) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val isLocal = uiState.selectedTarget == VoiceTarget.LOCAL
                        val isLanTv = uiState.selectedTarget == VoiceTarget.LAN_TV
                        val tvLabel = if (uiState.discoveredTvName.isNotBlank()) {
                            "TV'de Aç • ${uiState.discoveredTvName.take(18)}"
                        } else {
                            "TV'de Aç"
                        }

                        FilterChip(
                            selected = isLocal,
                            onClick = { onSelectTarget(VoiceTarget.LOCAL) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.PhoneAndroid,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = {
                                Text(
                                    text = "Bu Cihaz",
                                    maxLines = 1,
                                    fontWeight = if (isLocal) FontWeight.Bold else FontWeight.Medium
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = accentBlue.copy(alpha = 0.24f),
                                selectedLabelColor = Color.White,
                                selectedLeadingIconColor = accentBlue,
                                containerColor = cardBackground,
                                labelColor = Color(0xFFCBD5E1)
                            ),
                            modifier = Modifier.tvFocusHighlight(shape = RoundedCornerShape(10.dp), isTv = isTv)
                        )

                        FilterChip(
                            selected = isLanTv,
                            onClick = { onSelectTarget(VoiceTarget.LAN_TV) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.Tv,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = {
                                Text(
                                    text = tvLabel,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    fontWeight = if (isLanTv) FontWeight.Bold else FontWeight.Medium
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = accentBlue.copy(alpha = 0.24f),
                                selectedLabelColor = Color.White,
                                selectedLeadingIconColor = accentBlue,
                                containerColor = cardBackground,
                                labelColor = Color(0xFFCBD5E1)
                            ),
                            modifier = Modifier.tvFocusHighlight(shape = RoundedCornerShape(10.dp), isTv = isTv)
                        )
                    }
                }

                // Aktif Katman / Durum Satırı
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = cardBackground,
                    border = BorderStroke(
                        width = 1.dp,
                        color = when (uiState.status) {
                            VoiceUiStatus.ERROR -> Color(0xFFEF4444).copy(alpha = 0.55f)
                            VoiceUiStatus.SUCCESS -> Color(0xFF10B981).copy(alpha = 0.5f)
                            VoiceUiStatus.GEMINI_ANALYZING, VoiceUiStatus.LAN_SENDING, VoiceUiStatus.LOCAL_MATCH ->
                                accentBlue.copy(alpha = 0.5f)
                            else -> Color.White.copy(alpha = 0.08f)
                        }
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            when (uiState.status) {
                                VoiceUiStatus.LISTENING,
                                VoiceUiStatus.LOCAL_MATCH,
                                VoiceUiStatus.GEMINI_ANALYZING,
                                VoiceUiStatus.LAN_SENDING -> {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp,
                                        color = accentBlue
                                    )
                                }
                                VoiceUiStatus.SUCCESS -> {
                                    Icon(
                                        imageVector = Icons.Default.CheckCircle,
                                        contentDescription = null,
                                        tint = Color(0xFF10B981),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                VoiceUiStatus.ERROR, VoiceUiStatus.NO_MATCH -> {
                                    Icon(
                                        imageVector = Icons.Default.ErrorOutline,
                                        contentDescription = null,
                                        tint = if (uiState.status == VoiceUiStatus.ERROR) Color(0xFFF87171) else Color(0xFFFBBF24),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                VoiceUiStatus.IDLE -> {
                                    Icon(
                                        imageVector = if (uiState.selectedTarget == VoiceTarget.LAN_TV) Icons.Default.Cast else Icons.Default.Mic,
                                        contentDescription = null,
                                        tint = accentBlue,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }

                            val defaultLabel = when (uiState.status) {
                                VoiceUiStatus.LISTENING -> "Dinleniyor..."
                                VoiceUiStatus.LOCAL_MATCH -> "Yerel eşleşme..."
                                VoiceUiStatus.GEMINI_ANALYZING -> "Gemini analiz ediyor..."
                                VoiceUiStatus.LAN_SENDING -> "TV'ye gönderiliyor..."
                                VoiceUiStatus.SUCCESS -> "Tamamlandı"
                                VoiceUiStatus.NO_MATCH -> "Eşleşme bulunamadı"
                                VoiceUiStatus.ERROR -> "İşlem başarısız"
                                VoiceUiStatus.IDLE -> "Konuşmak için \"Tekrar Konuş\"a basın"
                            }
                            Text(
                                text = uiState.statusLabel.ifBlank { defaultLabel },
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White
                            )
                        }

                        if (uiState.transcript.isNotBlank()) {
                            Text(
                                text = "“${uiState.transcript}”",
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Medium,
                                color = Color(0xFFE2E8F0)
                            )
                        } else if (!uiState.isBusy && uiState.errorMessage.isNullOrBlank() && uiState.replyMessage.isBlank()) {
                            Text(
                                text = "Örnek: \"TRT 1'i aç\", \"Spor kanallarını aç\", \"Favoriler\", \"Interstellar filmini aç\"",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFF94A3B8)
                            )
                        }

                        val displayMsg = uiState.errorMessage?.takeIf { it.isNotBlank() }
                            ?: uiState.replyMessage.takeIf { it.isNotBlank() }
                        if (displayMsg != null) {
                            Text(
                                text = displayMsg,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (!uiState.errorMessage.isNullOrBlank()) {
                                    Color(0xFFFCA5A5)
                                } else {
                                    Color(0xFFCBD5E1)
                                }
                            )
                        }
                    }
                }

                // Tıklanabilir Öneri / EPG Kartları
                if (uiState.cards.isNotEmpty()) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (uiState.replyTitle.isNotBlank()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.SmartToy,
                                    contentDescription = null,
                                    tint = accentBlue,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = uiState.replyTitle,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                        }

                        uiState.cards.forEach { card ->
                            val cardShape = RoundedCornerShape(13.dp)
                            Surface(
                                shape = cardShape,
                                color = cardBackground,
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .tvFocusHighlight(
                                        shape = cardShape,
                                        borderColor = accentBlue,
                                        scaleFactor = 1.02f,
                                        isTv = isTv
                                    )
                                    .clip(cardShape)
                                    .clickable { onCardSelected(card) }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = if (card.channel != null) Icons.Default.LiveTv else Icons.Default.Movie,
                                        contentDescription = null,
                                        tint = accentBlue,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = card.title,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (card.subtitle.isNotBlank()) {
                                            Text(
                                                text = card.subtitle,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = Color(0xFF94A3B8),
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    if (card.badge.isNotBlank()) {
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(
                                                    if (card.badge == "CANLI") Color(0xFFE11D48)
                                                    else accentBlue.copy(alpha = 0.22f)
                                                )
                                                .padding(horizontal = 7.dp, vertical = 3.dp)
                                        ) {
                                            Text(
                                                text = card.badge,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color.White,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))

                // Alt Aksiyon Butonları (Tekrar Konuş / Kapat)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = onRetrySpeak,
                        enabled = !uiState.isBusy,
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accentBlue,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .focusRequester(retryFocusRequester)
                            .tvFocusHighlight(
                                shape = RoundedCornerShape(12.dp),
                                borderColor = Color.White,
                                scaleFactor = 1.03f,
                                isTv = isTv
                            )
                    ) {
                        Icon(
                            imageVector = Icons.Default.Mic,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Tekrar Konuş",
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }

                    OutlinedButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                        modifier = Modifier
                            .tvFocusHighlight(
                                shape = RoundedCornerShape(12.dp),
                                borderColor = accentBlue,
                                scaleFactor = 1.03f,
                                isTv = isTv
                            )
                    ) {
                        Text(
                            text = "Kapat",
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}
