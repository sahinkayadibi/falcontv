package com.example.falcontv.ui.player

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.rounded.Cast
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.falcontv.data.cast.CastDeviceInfo
import com.example.falcontv.data.cast.CastPlaybackPayload
import com.example.falcontv.data.cast.FalconCastClient
import com.example.falcontv.data.cast.FalconCastDeviceDiscoverer
import com.example.falcontv.data.cast.FalconCastProtocol
import com.example.falcontv.ui.screens.tvFocusHighlight
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val NSD_AUTO_FALLBACK_TIMEOUT_MS = 3_000L

/**
 * Phone/Tablet Cast picker dialog:
 * 1) Discovers active FALCON TV devices on the local network via NSD ("_falcontv._tcp.").
 * 2) Lets the user send the current stream + episode + exact timestamp directly to a TV.
 * 3) Automatically falls back to Android system Cast / Wireless Display settings if no
 *    FALCON TV is found on the LAN, or immediately if the user picks "Ekran Paylaş / Kablosuz Ekran".
 */
@Composable
internal fun FalconCastPickerDialog(
    contentTitle: String,
    episodeLabel: String,
    positionMs: Long,
    isLiveTv: Boolean,
    onBuildPayload: () -> CastPlaybackPayload?,
    onCastSuccess: (CastDeviceInfo) -> Unit,
    onFallbackToSystemCast: (autoFallback: Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val latestOnBuildPayload by rememberUpdatedState(onBuildPayload)
    val latestOnCastSuccess by rememberUpdatedState(onCastSuccess)
    val latestOnFallback by rememberUpdatedState(onFallbackToSystemCast)

    val discoverer = remember(context) { FalconCastDeviceDiscoverer(context) }
    val discoveredDevices by discoverer.devices.collectAsState()
    val isDiscovering by discoverer.isDiscovering.collectAsState()
    val discoveryError by discoverer.discoveryError.collectAsState()

    var sendingEndpointKey by remember { mutableStateOf<String?>(null) }
    var sendError by remember { mutableStateOf<String?>(null) }
    var hasTriggeredAutoFallback by remember { mutableStateOf(false) }

    DisposableEffect(discoverer) {
        val started = discoverer.startDiscovery()
        if (!started && !hasTriggeredAutoFallback) {
            hasTriggeredAutoFallback = true
            latestOnFallback(true)
        }
        onDispose {
            discoverer.release()
        }
    }

    LaunchedEffect(discoveryError, discoveredDevices.size) {
        if (discoveryError != null &&
            discoveredDevices.isEmpty() &&
            sendingEndpointKey == null &&
            !hasTriggeredAutoFallback
        ) {
            hasTriggeredAutoFallback = true
            latestOnFallback(true)
        }
    }

    LaunchedEffect(discoverer) {
        delay(NSD_AUTO_FALLBACK_TIMEOUT_MS)
        if (discoverer.devices.value.isEmpty() &&
            sendingEndpointKey == null &&
            !hasTriggeredAutoFallback
        ) {
            hasTriggeredAutoFallback = true
            latestOnFallback(true)
        }
    }

    val playbackSubtitle = remember(contentTitle, episodeLabel, positionMs, isLiveTv) {
        buildString {
            append(contentTitle.ifBlank { "FALCON TV Yayını" })
            if (episodeLabel.isNotBlank() && !contentTitle.contains(episodeLabel, ignoreCase = true)) {
                append(" • ").append(episodeLabel)
            }
            if (isLiveTv) {
                append(" • Canlı")
            } else if (positionMs >= 1_000L) {
                append(" • ").append(FalconCastProtocol.formatPosition(positionMs))
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.62f))
                .clickable(onClick = onDismiss)
                .padding(horizontal = 20.dp, vertical = 24.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = Color(0xF212141E),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                modifier = Modifier
                    .widthIn(min = 290.dp, max = 440.dp)
                    .heightIn(max = 520.dp)
                    .clickable(enabled = false, onClick = {})
            ) {
                Column(
                    modifier = Modifier
                        .padding(horizontal = 18.dp, vertical = 16.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    // Header
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.18f),
                            modifier = Modifier.size(36.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Cast,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "TV'ye Yayınla",
                                color = Color.White,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = playbackSubtitle,
                                color = Color.White.copy(alpha = 0.68f),
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.tvFocusHighlight(shape = CircleShape, scaleFactor = 1.08f)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Kapat",
                                tint = Color.White.copy(alpha = 0.8f)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    HorizontalDivider(color = Color.White.copy(alpha = 0.10f))
                    Spacer(modifier = Modifier.height(12.dp))

                    // Discovered FALCON TV devices
                    Text(
                        text = "YEREL AĞDAKİ FALCON TV CİHAZLARI",
                        color = Color.White.copy(alpha = 0.55f),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.6.sp
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    if (discoveredDevices.isEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = Color.White.copy(alpha = 0.06f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                if (isDiscovering) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Text(
                                    text = if (isDiscovering) {
                                        "Aynı Wi-Fi ağında FALCON TV aranıyor..."
                                    } else {
                                        "Açık FALCON TV cihazı bulunamadı."
                                    },
                                    color = Color.White.copy(alpha = 0.82f),
                                    fontSize = 13.sp
                                )
                            }
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            discoveredDevices.forEach { device ->
                                val isSendingThis = sendingEndpointKey == device.endpointKey
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                                    border = BorderStroke(
                                        1.dp,
                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .tvFocusHighlight(shape = RoundedCornerShape(14.dp), scaleFactor = 1.01f)
                                        .clickable(enabled = sendingEndpointKey == null) {
                                            val payload = latestOnBuildPayload()
                                            if (payload == null) {
                                                sendError = "Aktif yayın akışı hazırlanamadı."
                                                return@clickable
                                            }
                                            sendError = null
                                            sendingEndpointKey = device.endpointKey
                                            scope.launch {
                                                val result = FalconCastClient.sendPlayback(device, payload)
                                                sendingEndpointKey = null
                                                result.onSuccess {
                                                    latestOnCastSuccess(device)
                                                }.onFailure { err ->
                                                    sendError = "TV'ye gönderilemedi: ${err.message ?: "Bağlantı hatası"}"
                                                }
                                            }
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Tv,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(22.dp)
                                        )
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = device.displayName,
                                                color = Color.White,
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = if (isSendingThis) {
                                                    "Yayın TV'ye aktarılıyor..."
                                                } else if (isLiveTv) {
                                                    "${device.host} • Canlı yayını TV'de aç"
                                                } else {
                                                    "${device.host} • ${FalconCastProtocol.formatPosition(positionMs)} konumundan devam et"
                                                },
                                                color = Color.White.copy(alpha = 0.68f),
                                                fontSize = 12.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        if (isSendingThis) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(18.dp),
                                                strokeWidth = 2.dp,
                                                color = Color.White
                                            )
                                        } else {
                                            Icon(
                                                imageVector = Icons.Default.ChevronRight,
                                                contentDescription = null,
                                                tint = Color.White.copy(alpha = 0.65f)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (!sendError.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = sendError.orEmpty(),
                            color = Color(0xFFFF8A80),
                            fontSize = 12.sp
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    HorizontalDivider(color = Color.White.copy(alpha = 0.10f))
                    Spacer(modifier = Modifier.height(12.dp))

                    // System Cast / Wireless Display fallback option
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color.White.copy(alpha = 0.08f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .tvFocusHighlight(shape = RoundedCornerShape(14.dp), scaleFactor = 1.01f)
                            .clickable(enabled = sendingEndpointKey == null) {
                                hasTriggeredAutoFallback = true
                                latestOnFallback(false)
                            }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Cast,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Ekran Paylaş / Kablosuz Ekran",
                                    color = Color.White,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "Android sistem yayınlama ayarını aç",
                                    color = Color.White.copy(alpha = 0.65f),
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Icon(
                                imageVector = Icons.Default.ChevronRight,
                                contentDescription = null,
                                tint = Color.White.copy(alpha = 0.65f)
                            )
                        }
                    }
                }
            }
        }
    }
}
