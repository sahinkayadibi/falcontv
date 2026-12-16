package com.example.falcontv.data.parser

import com.example.falcontv.data.model.LiveTvChannel
import java.net.URLDecoder
import java.security.MessageDigest
import java.util.Locale

/**
 * Pure-Kotlin parser for personal M3U / M3U8 Live TV playlists.
 * Supports:
 * - Standard `#EXTM3U` + `#EXTINF` attributes (`tvg-name`, `tvg-logo`, `group-title`, `tvg-id`)
 * - `#EXTGRP:` category fallback
 * - Custom headers via `#EXTVLCOPT:`, `#KODIPROP:inputstream.adaptive.stream_headers=...`,
 *   and Kodi/IPTV pipe-suffix (`https://.../stream.m3u8|User-Agent=...&Referer=...`)
 * - Single direct `.m3u8` / `.ts` / `.mpd` stream URLs pasted without `#EXTINF` headers
 */
object M3uPlaylistParser {

    private val ATTR_REGEX = Regex("""([A-Za-z0-9_-]+)\s*=\s*(?:"([^"]*)"|'([^']*)'|([^\s,]+))""")

    private val CATEGORY_ACCENT_PALETTE = longArrayOf(
        0xFF8B5CF6, // Violet
        0xFF0EA5E9, // Sky
        0xFF10B981, // Emerald
        0xFFF59E0B, // Amber
        0xFFEC4899, // Pink
        0xFF3B82F6, // Blue
        0xFFEF4444, // Red
        0xFF14B8A6  // Teal
    )

    fun parse(
        rawText: String,
        playlistId: String,
        playlistName: String,
        sourceUrl: String = ""
    ): List<LiveTvChannel> {
        val cleanedText = rawText.removePrefix("\uFEFF").trim()
        if (cleanedText.isBlank()) return emptyList()

        val lines = cleanedText.lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .toList()

        // If the fetched response is itself an HLS media/master playlist (#EXT-X-STREAM-INF / #EXTINF:6.0,)
        // rather than a channel list, treat the sourceUrl itself as a single direct live channel!
        val looksLikeHlsMediaManifest = lines.any {
            it.startsWith("#EXT-X-STREAM-INF", ignoreCase = true) ||
                it.startsWith("#EXT-X-TARGETDURATION", ignoreCase = true) ||
                it.startsWith("#EXT-X-MEDIA-SEQUENCE", ignoreCase = true)
        }
        if (looksLikeHlsMediaManifest && sourceUrl.isNotBlank()) {
            return listOf(
                buildDirectUrlChannel(
                    rawUrl = sourceUrl,
                    playlistId = playlistId,
                    playlistName = playlistName
                )
            )
        }

        // Single direct URL pasted as text
        if (lines.size == 1 && isPlayableStreamUrl(lines.first())) {
            return listOf(
                buildDirectUrlChannel(
                    rawUrl = lines.first(),
                    playlistId = playlistId,
                    playlistName = playlistName
                )
            )
        }

        val channels = ArrayList<LiveTvChannel>()
        val seenUrls = HashSet<String>()

        var pendingName = ""
        var pendingLogo = ""
        var pendingGroup = ""
        val pendingHeaders = LinkedHashMap<String, String>()
        var pendingUserAgent: String? = null
        var pendingReferer: String? = null
        var pendingOrigin: String? = null

        fun resetPending() {
            pendingName = ""
            pendingLogo = ""
            pendingGroup = ""
            pendingHeaders.clear()
            pendingUserAgent = null
            pendingReferer = null
            pendingOrigin = null
        }

        for (line in lines) {
            when {
                line.startsWith("#EXTM3U", ignoreCase = true) -> Unit

                line.startsWith("#EXTINF", ignoreCase = true) -> {
                    // Start a fresh entry on every #EXTINF
                    resetPending()
                    val commaIdx = findDisplayNameCommaIndex(line)
                    val metaPart = if (commaIdx >= 0) line.substring(0, commaIdx) else line
                    val trailingName = if (commaIdx >= 0) line.substring(commaIdx + 1).trim() else ""

                    var attrTvgName = ""
                    ATTR_REGEX.findAll(metaPart).forEach { match ->
                        val key = match.groupValues[1].lowercase(Locale.ROOT)
                        val value = match.groupValues[2]
                            .ifEmpty { match.groupValues[3] }
                            .ifEmpty { match.groupValues[4] }
                            .trim()
                        when (key) {
                            "tvg-logo", "logo" -> if (value.isNotBlank()) pendingLogo = value
                            "group-title", "group" -> if (value.isNotBlank()) pendingGroup = value
                            "tvg-name" -> if (value.isNotBlank()) attrTvgName = value
                            "http-user-agent", "user-agent" -> if (value.isNotBlank()) pendingUserAgent = value
                            "http-referrer", "http-referer", "referer", "referrer" -> if (value.isNotBlank()) pendingReferer = value
                        }
                    }
                    pendingName = trailingName.ifBlank { attrTvgName }
                }

                line.startsWith("#EXTGRP:", ignoreCase = true) -> {
                    val grp = line.substringAfter(':').trim()
                    if (grp.isNotBlank() && pendingGroup.isBlank()) {
                        pendingGroup = grp
                    }
                }

                line.startsWith("#EXTVLCOPT:", ignoreCase = true) -> {
                    val opt = line.substringAfter(':').trim()
                    val eqIdx = opt.indexOf('=')
                    if (eqIdx > 0) {
                        val key = opt.substring(0, eqIdx).trim().lowercase(Locale.ROOT)
                        val value = opt.substring(eqIdx + 1).trim()
                        if (value.isNotBlank()) {
                            when (key) {
                                "http-user-agent" -> pendingUserAgent = value
                                "http-referrer", "http-referer" -> pendingReferer = value
                                "http-origin" -> pendingOrigin = value
                            }
                        }
                    }
                }

                line.startsWith("#KODIPROP:", ignoreCase = true) -> {
                    val prop = line.substringAfter(':').trim()
                    val eqIdx = prop.indexOf('=')
                    if (eqIdx > 0) {
                        val key = prop.substring(0, eqIdx).trim().lowercase(Locale.ROOT)
                        val value = prop.substring(eqIdx + 1).trim()
                        if (key.endsWith("stream_headers") || key.endsWith("manifest_headers")) {
                            parseHeaderQueryString(value, pendingHeaders) { k, v ->
                                when (k.lowercase(Locale.ROOT)) {
                                    "user-agent" -> pendingUserAgent = v
                                    "referer", "referrer" -> pendingReferer = v
                                    "origin" -> pendingOrigin = v
                                }
                            }
                        }
                    }
                }

                line.startsWith("#") -> Unit

                isPlayableStreamUrl(line) -> {
                    val (cleanUrl, pipeHeaders, pipeUa, pipeRef, pipeOrigin) = splitPipeHeaders(line)
                    if (cleanUrl.isNotBlank() && seenUrls.add(cleanUrl)) {
                        val mergedHeaders = LinkedHashMap<String, String>()
                        mergedHeaders.putAll(pendingHeaders)
                        mergedHeaders.putAll(pipeHeaders)

                        val finalUa = pipeUa ?: pendingUserAgent
                        val finalRef = pipeRef ?: pendingReferer
                        val finalOrigin = pipeOrigin ?: pendingOrigin
                        val finalCategory = normalizeCategory(pendingGroup, playlistName)
                        val finalName = pendingName.ifBlank { deriveChannelNameFromUrl(cleanUrl, channels.size + 1) }

                        channels.add(
                            LiveTvChannel(
                                id = buildStableChannelId(playlistId, cleanUrl, channels.size),
                                name = finalName,
                                category = finalCategory,
                                logoUrl = pendingLogo,
                                streamUrl = cleanUrl,
                                accentHex = pickAccentColor(finalCategory),
                                headers = mergedHeaders,
                                userAgent = finalUa,
                                referer = finalRef,
                                origin = finalOrigin,
                                playlistId = playlistId,
                                playlistName = playlistName
                            )
                        )
                    }
                    resetPending()
                }
            }
        }

        return channels
    }

    fun isPlayableStreamUrl(line: String): Boolean {
        val lower = line.trim().lowercase(Locale.ROOT)
        return lower.startsWith("http://") ||
            lower.startsWith("https://") ||
            lower.startsWith("rtmp://") ||
            lower.startsWith("rtsp://")
    }

    fun derivePlaylistNameFromUrl(rawUrl: String): String {
        val cleaned = rawUrl.trim().substringBefore('?').substringBefore('|').trimEnd('/')
        val lastSeg = cleaned.substringAfterLast('/', "")
            .removeSuffix(".m3u8")
            .removeSuffix(".m3u")
            .replace('_', ' ')
            .replace('-', ' ')
            .trim()
        if (lastSeg.isNotBlank() && !lastSeg.equals("playlist", ignoreCase = true) && !lastSeg.equals("index", ignoreCase = true)) {
            return lastSeg.replaceFirstChar { it.titlecase(Locale.getDefault()) }.take(32)
        }
        val host = cleaned.removePrefix("https://").removePrefix("http://").substringBefore('/').removePrefix("www.")
        return host.ifBlank { "M3U Listem" }.take(32)
    }

    private fun buildDirectUrlChannel(
        rawUrl: String,
        playlistId: String,
        playlistName: String
    ): LiveTvChannel {
        val (cleanUrl, headers, ua, ref, origin) = splitPipeHeaders(rawUrl)
        val displayName = playlistName.ifBlank { deriveChannelNameFromUrl(cleanUrl, 1) }
        val category = "M3U Listelerim"
        return LiveTvChannel(
            id = buildStableChannelId(playlistId, cleanUrl, 0),
            name = displayName,
            category = category,
            logoUrl = "",
            streamUrl = cleanUrl,
            accentHex = pickAccentColor(category),
            headers = headers,
            userAgent = ua,
            referer = ref,
            origin = origin,
            playlistId = playlistId,
            playlistName = playlistName.ifBlank { displayName }
        )
    }

    private fun findDisplayNameCommaIndex(extInfLine: String): Int {
        var inDoubleQuotes = false
        var inSingleQuotes = false
        for (i in extInfLine.indices) {
            when (extInfLine[i]) {
                '"' -> if (!inSingleQuotes) inDoubleQuotes = !inDoubleQuotes
                '\'' -> if (!inDoubleQuotes) inSingleQuotes = !inSingleQuotes
                ',' -> if (!inDoubleQuotes && !inSingleQuotes) return i
            }
        }
        return extInfLine.lastIndexOf(',')
    }

    private data class ParsedUrlWithHeaders(
        val url: String,
        val headers: Map<String, String>,
        val userAgent: String?,
        val referer: String?,
        val origin: String?
    )

    private fun splitPipeHeaders(rawLine: String): ParsedUrlWithHeaders {
        val pipeIdx = rawLine.indexOf('|')
        if (pipeIdx < 0) {
            return ParsedUrlWithHeaders(rawLine.trim(), emptyMap(), null, null, null)
        }
        val baseUrl = rawLine.substring(0, pipeIdx).trim()
        val headerPart = rawLine.substring(pipeIdx + 1).trim()
        val headers = LinkedHashMap<String, String>()
        var ua: String? = null
        var ref: String? = null
        var origin: String? = null

        parseHeaderQueryString(headerPart, headers) { k, v ->
            when (k.lowercase(Locale.ROOT)) {
                "user-agent" -> ua = v
                "referer", "referrer" -> ref = v
                "origin" -> origin = v
            }
        }
        return ParsedUrlWithHeaders(baseUrl, headers, ua, ref, origin)
    }

    private fun parseHeaderQueryString(
        raw: String,
        targetMap: MutableMap<String, String>,
        onSpecialHeader: (key: String, value: String) -> Unit
    ) {
        if (raw.isBlank()) return
        raw.split('&').forEach { pair ->
            val eqIdx = pair.indexOf('=')
            if (eqIdx > 0) {
                val rawKey = pair.substring(0, eqIdx).trim()
                val rawVal = pair.substring(eqIdx + 1).trim()
                val decodedKey = runCatching { URLDecoder.decode(rawKey, "UTF-8") }.getOrDefault(rawKey).trim()
                val decodedVal = runCatching { URLDecoder.decode(rawVal, "UTF-8") }.getOrDefault(rawVal).trim()
                if (decodedKey.isNotBlank() && decodedVal.isNotBlank()) {
                    targetMap[decodedKey] = decodedVal
                    onSpecialHeader(decodedKey, decodedVal)
                }
            }
        }
    }

    private fun normalizeCategory(rawGroup: String, playlistName: String): String {
        val trimmed = rawGroup.trim()
        if (trimmed.isBlank()) return playlistName.ifBlank { "M3U Listelerim" }
        val lower = trimmed.lowercase(Locale.ROOT)
        return when {
            lower == "ulusal" || lower == "national" || lower == "genel" -> "Ulusal"
            lower == "haber" || lower == "news" -> "Haber"
            lower == "spor" || lower == "sports" || lower == "sport" -> "Spor"
            lower == "belgesel" || lower == "documentary" -> "Belgesel"
            lower == "çocuk" || lower == "cocuk" || lower == "kids" -> "Çocuk"
            lower == "müzik" || lower == "muzik" || lower == "music" -> "Müzik"
            lower == "sinema" || lower == "film" || lower == "movies" -> "Sinema"
            else -> trimmed.take(28)
        }
    }

    private fun deriveChannelNameFromUrl(url: String, index: Int): String {
        val lastSeg = url.substringBefore('?').substringAfterLast('/', "")
            .removeSuffix(".m3u8")
            .removeSuffix(".ts")
            .replace('_', ' ')
            .replace('-', ' ')
            .trim()
        return if (lastSeg.isNotBlank() && !lastSeg.equals("index", ignoreCase = true) && !lastSeg.equals("master", ignoreCase = true)) {
            lastSeg.replaceFirstChar { it.titlecase(Locale.getDefault()) }.take(36)
        } else {
            "Kanal #$index"
        }
    }

    private fun buildStableChannelId(playlistId: String, streamUrl: String, index: Int): String {
        val hash = runCatching {
            val md = MessageDigest.getInstance("SHA-256")
            md.digest("$playlistId|$streamUrl".toByteArray(Charsets.UTF_8))
                .take(6)
                .joinToString("") { "%02x".format(it) }
        }.getOrDefault(index.toString())
        return "m3u_${playlistId.take(8)}_$hash"
    }

    private fun pickAccentColor(category: String): Long {
        val idx = (category.lowercase(Locale.ROOT).hashCode() and 0x7FFFFFFF) % CATEGORY_ACCENT_PALETTE.size
        return CATEGORY_ACCENT_PALETTE[idx]
    }
}
