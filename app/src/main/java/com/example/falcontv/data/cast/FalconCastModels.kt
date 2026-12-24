package com.example.falcontv.data.cast

import com.example.falcontv.data.model.MediaItem
import com.example.falcontv.data.model.SubtitleTrack
import com.google.gson.Gson
import java.nio.charset.StandardCharsets
import java.util.Locale
import java.util.UUID

/**
 * Payload sent over LAN from Phone/Tablet FALCON TV to a TV running FALCON TV
 * so the TV immediately starts playing the same content from the current timestamp.
 */
data class CastPlaybackPayload(
    val contentId: String = "",
    val title: String = "",
    val streamUrl: String = "",
    val episodeLabel: String = "",
    val episodeUrl: String = "",
    val contentDetailUrl: String = "",
    val posterUrl: String = "",
    val category: String = "",
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val isSeries: Boolean = false,
    val isLiveTv: Boolean = false,
    val headers: Map<String, String> = emptyMap(),
    val userAgent: String? = null,
    val referer: String? = null,
    val origin: String? = null,
    val subtitles: List<SubtitleTrack> = emptyList(),
    val sourcePageUrl: String? = null,
    val senderDeviceName: String = "",
    val sentAtMs: Long = System.currentTimeMillis()
)

/**
 * Discovered FALCON TV receiver on the local network (mDNS / NSD).
 */
data class CastDeviceInfo(
    val serviceName: String,
    val displayName: String,
    val host: String,
    val port: Int
) {
    val endpointKey: String
        get() = "$host:$port"
}

/**
 * Response returned by the TV's local HTTP cast server.
 */
data class CastCommandResponse(
    val status: String = "",
    val message: String = "",
    val deviceName: String = "",
    val port: Int = 0
) {
    val isOk: Boolean
        get() = status.equals("ok", ignoreCase = true)
}

/**
 * Pure protocol/serialization helpers for FALCON TV local cast.
 */
object FalconCastProtocol {
    const val SERVICE_TYPE = "_falcontv._tcp."
    const val DEFAULT_PORT = 8989
    const val PATH_PLAY = "/cast/play"
    const val PATH_PING = "/cast/ping"
    const val MAX_SERVICE_NAME_BYTES = 63

    private val gson = Gson()

    fun toJson(payload: CastPlaybackPayload): String = gson.toJson(payload)

    fun toResponseJson(response: CastCommandResponse): String = gson.toJson(response)

    fun parseResponse(json: String): CastCommandResponse? {
        if (json.isBlank()) return null
        return runCatching {
            gson.fromJson(json, CastCommandResponse::class.java)
        }.getOrNull()
    }

    fun parsePayload(json: String): CastPlaybackPayload? {
        if (json.isBlank()) return null
        val raw = runCatching {
            gson.fromJson(json, CastPlaybackPayload::class.java)
        }.getOrNull() ?: return null

        val cleanUrl = raw.streamUrl.trim()
        if (cleanUrl.isBlank()) return null
        val isSupportedScheme = cleanUrl.startsWith("http://", ignoreCase = true) ||
            cleanUrl.startsWith("https://", ignoreCase = true)
        if (!isSupportedScheme) return null

        val safeHeaders = raw.headers
            .orEmpty()
            .filterKeys { it.isNotBlank() }
            .filterValues { it.isNotBlank() }

        val safeSubtitles = raw.subtitles
            .orEmpty()
            .filter { it.url.isNotBlank() }

        return raw.copy(
            contentId = raw.contentId.orEmpty().trim(),
            title = raw.title.orEmpty().trim().ifBlank { "FALCON TV Yayını" },
            streamUrl = cleanUrl,
            episodeLabel = raw.episodeLabel.orEmpty().trim(),
            episodeUrl = raw.episodeUrl.orEmpty().trim(),
            contentDetailUrl = raw.contentDetailUrl.orEmpty().trim(),
            posterUrl = raw.posterUrl.orEmpty().trim(),
            category = raw.category.orEmpty().trim(),
            positionMs = raw.positionMs.coerceAtLeast(0L),
            durationMs = raw.durationMs.coerceAtLeast(0L),
            headers = safeHeaders,
            userAgent = raw.userAgent?.trim()?.takeIf { it.isNotBlank() },
            referer = raw.referer?.trim()?.takeIf { it.isNotBlank() },
            origin = raw.origin?.trim()?.takeIf { it.isNotBlank() },
            subtitles = safeSubtitles,
            sourcePageUrl = raw.sourcePageUrl?.trim()?.takeIf { it.isNotBlank() },
            senderDeviceName = raw.senderDeviceName.orEmpty().trim()
        )
    }

    fun toMediaItem(payload: CastPlaybackPayload): MediaItem {
        val baseTitle = payload.title.trim().ifBlank { "FALCON TV Yayını" }
        val episodeSuffix = payload.episodeLabel.trim()
        val displayTitle = if (
            episodeSuffix.isNotBlank() &&
            !baseTitle.contains(episodeSuffix, ignoreCase = true)
        ) {
            "$baseTitle - $episodeSuffix"
        } else {
            baseTitle
        }

        val effectiveId = payload.contentId.trim().ifBlank {
            "cast_${UUID.randomUUID()}"
        }

        val effectiveStartMs = if (payload.isLiveTv) 0L else payload.positionMs.coerceAtLeast(0L)

        return MediaItem(
            id = effectiveId,
            title = displayTitle,
            posterUrl = payload.posterUrl,
            streamUrl = payload.streamUrl,
            category = payload.category.ifBlank {
                if (payload.isLiveTv) "Canlı TV" else "Cast Yayını"
            },
            headers = payload.headers,
            userAgent = payload.userAgent,
            referer = payload.referer,
            origin = payload.origin,
            subtitles = payload.subtitles,
            startPositionMs = effectiveStartMs,
            sourcePageUrl = payload.sourcePageUrl
        )
    }

    fun matchesServiceType(candidateType: String?): Boolean {
        if (candidateType.isNullOrBlank()) return false
        val normalizedCandidate = candidateType.trim().trimEnd('.')
        val normalizedExpected = SERVICE_TYPE.trimEnd('.')
        return normalizedCandidate.equals(normalizedExpected, ignoreCase = true)
    }

    fun sanitizeServiceName(rawName: String): String {
        val cleaned = rawName
            .replace(Regex("[\\r\\n\\t]+"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
            .ifBlank { "FALCON TV" }

        val bytes = cleaned.toByteArray(StandardCharsets.UTF_8)
        if (bytes.size <= MAX_SERVICE_NAME_BYTES) return cleaned

        val sb = StringBuilder()
        var currentBytes = 0
        for (ch in cleaned) {
            val chBytes = ch.toString().toByteArray(StandardCharsets.UTF_8).size
            if (currentBytes + chBytes > MAX_SERVICE_NAME_BYTES) break
            sb.append(ch)
            currentBytes += chBytes
        }
        return sb.toString().trim().ifBlank { "FALCON TV" }
    }

    fun formatPosition(positionMs: Long): String {
        val totalSeconds = (positionMs.coerceAtLeast(0L)) / 1000L
        val hours = totalSeconds / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L
        return if (hours > 0L) {
            String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(Locale.US, "%02d:%02d", minutes, seconds)
        }
    }
}
