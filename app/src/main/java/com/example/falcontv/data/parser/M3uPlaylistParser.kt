package com.example.falcontv.data.parser

import com.example.falcontv.data.model.LiveTvChannel
import java.io.BufferedReader
import java.io.StringReader
import java.net.URLDecoder
import java.net.URLEncoder
import java.security.MessageDigest
import java.util.Locale
import java.util.UUID

data class M3uParseResult(
    val channels: List<LiveTvChannel>,
    val totalEntriesSeen: Int = channels.size,
    val vodSkippedCount: Int = 0,
    val wasCapped: Boolean = false
)

/**
 * Pure-Kotlin streaming parser for personal M3U / M3U8 Live TV playlists (including large Xtream Codes `m3u_plus` lists).
 * Supports:
 * - Streaming line-by-line parsing from [BufferedReader] without loading multi-megabyte files into a single [String]
 * - Standard `#EXTM3U` + `#EXTINF` attributes (`tvg-name`, `tvg-logo`, `group-title`, `tvg-id`)
 * - `#EXTGRP:` category fallback
 * - Custom headers via `#EXTVLCOPT:`, `#KODIPROP:inputstream.adaptive.stream_headers=...`,
 *   and Kodi/IPTV pipe-suffix (`https://.../stream.m3u8|User-Agent=...&Referer=...`)
 * - Single direct `.m3u8` / `.ts` / `.mpd` stream URLs pasted without `#EXTINF` headers
 * - Smart live-TV prioritization when very large Xtream Codes playlists mix tens of thousands of VOD/Series items
 */
object M3uPlaylistParser {

    const val DEFAULT_MAX_CHANNELS = 25_000

    fun normalizeLogoUrl(rawUrl: String?): String {
        val cleaned = rawUrl
            ?.trim()
            ?.trim('"', '\'')
            ?.replace("\n", "")
            ?.replace("\r", "")
            ?.trim()
            .orEmpty()
        if (cleaned.isBlank()) return ""
        return when {
            cleaned.startsWith("//") -> "https:$cleaned"
            cleaned.startsWith("http://", ignoreCase = true) ||
                cleaned.startsWith("https://", ignoreCase = true) -> cleaned
            else -> ""
        }
    }

    fun normalizeM3uSourceUrl(rawUrl: String): String {
        val trimmed = rawUrl.trim()
        if (trimmed.isBlank()) return ""
        return if (trimmed.startsWith("http://", ignoreCase = true) ||
            trimmed.startsWith("https://", ignoreCase = true) ||
            trimmed.startsWith("file://", ignoreCase = true)
        ) {
            trimmed
        } else {
            "https://$trimmed"
        }
    }

    fun normalizeM3uUrlKey(rawUrl: String): String =
        normalizeM3uSourceUrl(rawUrl).lowercase(Locale.ROOT)

    fun canonicalM3uPlaylistId(rawUrl: String): String {
        val normalizedKey = normalizeM3uUrlKey(rawUrl)
        if (normalizedKey.isBlank()) return UUID.randomUUID().toString()
        return UUID.nameUUIDFromBytes(normalizedKey.toByteArray(Charsets.UTF_8)).toString()
    }

    private val ATTR_REGEX = Regex("""([A-Za-z0-9_-]+)\s*=\s*(?:"([^"]*)"|'([^']*)'|([^\s,]+))""")
    private val HEX_CHARS = charArrayOf('0', '1', '2', '3', '4', '5', '6', '7', '8', '9', 'a', 'b', 'c', 'd', 'e', 'f')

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
        if (rawText.isBlank()) return emptyList()
        return BufferedReader(StringReader(rawText)).use { reader ->
            parseStream(
                reader = reader,
                playlistId = playlistId,
                playlistName = playlistName,
                sourceUrl = sourceUrl
            ).channels
        }
    }

    fun parseStream(
        reader: BufferedReader,
        playlistId: String,
        playlistName: String,
        sourceUrl: String = "",
        maxChannels: Int = DEFAULT_MAX_CHANNELS
    ): M3uParseResult {
        val effectiveMax = maxChannels.coerceAtLeast(1)
        val liveChannels = ArrayList<LiveTvChannel>()
        val vodChannels = ArrayList<LiveTvChannel>()
        val seenUrls = HashSet<String>()
        val sha256 = runCatching { MessageDigest.getInstance("SHA-256") }.getOrNull()

        var nonEmptyLineCount = 0
        var firstNonEmptyLine = ""
        var sawExtTag = false
        var totalEntriesSeen = 0
        var vodSkippedCount = 0
        var wasCapped = false

        var pendingName = ""
        var pendingLogo = ""
        var pendingGroup = ""
        var pendingTvgId = ""
        val pendingHeaders = LinkedHashMap<String, String>()
        var pendingUserAgent: String? = null
        var pendingReferer: String? = null
        var pendingOrigin: String? = null

        fun resetPending() {
            pendingName = ""
            pendingLogo = ""
            pendingGroup = ""
            pendingTvgId = ""
            pendingHeaders.clear()
            pendingUserAgent = null
            pendingReferer = null
            pendingOrigin = null
        }

        while (true) {
            val rawLine = reader.readLine() ?: break
            var line = rawLine.trim()
            if (nonEmptyLineCount == 0 && line.startsWith("\uFEFF")) {
                line = line.removePrefix("\uFEFF").trim()
            }
            if (line.isEmpty()) continue
            nonEmptyLineCount++

            if (nonEmptyLineCount == 1) {
                firstNonEmptyLine = line
                val lowerFirst = line.lowercase(Locale.ROOT)
                if (lowerFirst.startsWith("<!doctype") ||
                    lowerFirst.startsWith("<html") ||
                    lowerFirst.startsWith("<head") ||
                    lowerFirst.startsWith("<?xml") ||
                    (lowerFirst.startsWith("{") && (lowerFirst.contains("\"user_info\"") || lowerFirst.contains("\"error\"")))
                ) {
                    throw IllegalStateException(
                        "Sunucu M3U listesi yerine web sayfası veya hata yanıtı döndürdü. Adresi ve hesap bilgilerinizi kontrol edin."
                    )
                }
            }

            // Detect direct HLS media/master manifests within the first 25 lines
            if (nonEmptyLineCount <= 25 &&
                (line.startsWith("#EXT-X-STREAM-INF", ignoreCase = true) ||
                    line.startsWith("#EXT-X-TARGETDURATION", ignoreCase = true) ||
                    line.startsWith("#EXT-X-MEDIA-SEQUENCE", ignoreCase = true))
            ) {
                if (sourceUrl.isNotBlank()) {
                    val direct = buildDirectUrlChannel(
                        rawUrl = sourceUrl,
                        playlistId = playlistId,
                        playlistName = playlistName,
                        sourceUrl = sourceUrl,
                        sha256 = sha256
                    )
                    return M3uParseResult(channels = listOf(direct), totalEntriesSeen = 1)
                }
                return M3uParseResult(channels = emptyList())
            }

            when {
                line.startsWith("#EXTM3U", ignoreCase = true) -> {
                    sawExtTag = true
                }

                line.startsWith("#EXTINF", ignoreCase = true) -> {
                    sawExtTag = true
                    resetPending()
                    val commaIdx = findDisplayNameCommaIndex(line)
                    val metaPart = if (commaIdx >= 0) line.substring(0, commaIdx) else line
                    val trailingName = if (commaIdx >= 0) line.substring(commaIdx + 1).trim() else ""

                    var attrTvgName = ""
                    if (metaPart.indexOf('=') >= 0) {
                        ATTR_REGEX.findAll(metaPart).forEach { match ->
                            val key = match.groupValues[1].lowercase(Locale.ROOT)
                            val value = match.groupValues[2]
                                .ifEmpty { match.groupValues[3] }
                                .ifEmpty { match.groupValues[4] }
                                .trim()
                            when (key) {
                                "tvg-id", "tvg_id", "channel-id" -> if (value.isNotBlank()) pendingTvgId = value
                                "tvg-logo", "tvg_logo", "logo", "channel-logo", "logo-url" -> {
                                    val normalizedLogo = normalizeLogoUrl(value)
                                    if (normalizedLogo.isNotBlank()) pendingLogo = normalizedLogo
                                }
                                "group-title", "group_title", "group" -> if (value.isNotBlank()) pendingGroup = value
                                "tvg-name", "tvg_name" -> if (value.isNotBlank()) attrTvgName = value
                                "http-user-agent", "user-agent" -> if (value.isNotBlank()) pendingUserAgent = value
                                "http-referrer", "http-referer", "referer", "referrer" -> if (value.isNotBlank()) pendingReferer = value
                            }
                        }
                    }
                    pendingName = trailingName.ifBlank { attrTvgName }
                }

                line.startsWith("#EXTGRP:", ignoreCase = true) -> {
                    sawExtTag = true
                    val grp = line.substringAfter(':').trim()
                    if (grp.isNotBlank() && pendingGroup.isBlank()) {
                        pendingGroup = grp
                    }
                }

                line.startsWith("#EXTVLCOPT:", ignoreCase = true) -> {
                    sawExtTag = true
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
                    sawExtTag = true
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
                    if (cleanUrl.isNotBlank()) {
                        val isVod = isVodOrSeriesStreamUrl(cleanUrl)
                        // Fast-skip excess VOD entries once we already have plenty of channels so huge Xtream lists stay light
                        val canAcceptVod = liveChannels.size < effectiveMax &&
                            (liveChannels.size + vodChannels.size) < effectiveMax
                        val canAcceptLive = liveChannels.size < effectiveMax

                        if (isVod && !canAcceptVod) {
                            totalEntriesSeen++
                            vodSkippedCount++
                            wasCapped = true
                        } else if (!isVod && !canAcceptLive) {
                            totalEntriesSeen++
                            wasCapped = true
                        } else if (seenUrls.add(cleanUrl)) {
                            totalEntriesSeen++
                            val mergedHeaders = if (pendingHeaders.isEmpty() && pipeHeaders.isEmpty()) {
                                emptyMap()
                            } else {
                                LinkedHashMap<String, String>(pendingHeaders.size + pipeHeaders.size).apply {
                                    putAll(pendingHeaders)
                                    putAll(pipeHeaders)
                                }
                            }

                            val finalUa = pipeUa ?: pendingUserAgent
                            val finalRef = pipeRef ?: pendingReferer
                            val finalOrigin = pipeOrigin ?: pendingOrigin
                            val finalCategory = normalizeCategory(pendingGroup, playlistName)
                            val indexForName = liveChannels.size + vodChannels.size + 1
                            val finalName = pendingName.ifBlank { deriveChannelNameFromUrl(cleanUrl, indexForName) }

                            val channel = LiveTvChannel(
                                id = buildStableChannelId(
                                    playlistId = playlistId,
                                    streamUrl = cleanUrl,
                                    index = indexForName - 1,
                                    sha256 = sha256,
                                    sourceUrl = sourceUrl
                                ),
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
                                playlistName = playlistName,
                                tvgId = pendingTvgId
                            )

                            if (isVod) {
                                vodChannels.add(channel)
                            } else {
                                liveChannels.add(channel)
                            }
                        }
                    }
                    resetPending()
                }
            }
        }

        // Single direct URL pasted as text without any #EXT headers
        if (nonEmptyLineCount == 1 && !sawExtTag && isPlayableStreamUrl(firstNonEmptyLine)) {
            val direct = buildDirectUrlChannel(
                rawUrl = firstNonEmptyLine,
                playlistId = playlistId,
                playlistName = playlistName,
                sourceUrl = sourceUrl,
                sha256 = sha256
            )
            return M3uParseResult(channels = listOf(direct), totalEntriesSeen = 1)
        }

        val combined = when {
            vodChannels.isEmpty() -> liveChannels
            liveChannels.isEmpty() -> vodChannels
            else -> {
                val remaining = (effectiveMax - liveChannels.size).coerceAtLeast(0)
                if (remaining <= 0) {
                    vodSkippedCount += vodChannels.size
                    wasCapped = true
                    liveChannels
                } else {
                    val keptVod = if (vodChannels.size > remaining) {
                        vodSkippedCount += (vodChannels.size - remaining)
                        wasCapped = true
                        vodChannels.subList(0, remaining)
                    } else {
                        vodChannels
                    }
                    ArrayList<LiveTvChannel>(liveChannels.size + keptVod.size).apply {
                        addAll(liveChannels)
                        addAll(keptVod)
                    }
                }
            }
        }

        return M3uParseResult(
            channels = combined,
            totalEntriesSeen = totalEntriesSeen,
            vodSkippedCount = vodSkippedCount,
            wasCapped = wasCapped
        )
    }

    fun isPlayableStreamUrl(line: String): Boolean {
        val lower = line.trim().lowercase(Locale.ROOT)
        return lower.startsWith("http://") ||
            lower.startsWith("https://") ||
            lower.startsWith("rtmp://") ||
            lower.startsWith("rtsp://")
    }

    internal fun isVodOrSeriesStreamUrl(url: String): Boolean {
        val lower = url.lowercase(Locale.ROOT)
        val path = lower.substringBefore('?').substringBefore('#')
        if (path.contains("/movie/") || path.contains("/series/") || path.contains("/vod/")) {
            return true
        }
        return path.endsWith(".mkv") || path.endsWith(".avi") || path.endsWith(".mov") || path.endsWith(".wmv")
    }

    fun derivePlaylistNameFromUrl(rawUrl: String): String {
        val cleaned = rawUrl.trim().substringBefore('?').substringBefore('|').trimEnd('/')
        val lastSeg = cleaned.substringAfterLast('/', "")
            .removeSuffix(".m3u8")
            .removeSuffix(".m3u")
            .replace('_', ' ')
            .replace('-', ' ')
            .trim()
        val isGenericScript = lastSeg.equals("playlist", ignoreCase = true) ||
            lastSeg.equals("index", ignoreCase = true) ||
            lastSeg.equals("get.php", ignoreCase = true) ||
            lastSeg.equals("playlist.php", ignoreCase = true) ||
            lastSeg.equals("player api.php", ignoreCase = true) ||
            lastSeg.endsWith(".php", ignoreCase = true)
        if (lastSeg.isNotBlank() && !isGenericScript) {
            return lastSeg.replaceFirstChar { it.titlecase(Locale.getDefault()) }.take(32)
        }
        val host = cleaned.removePrefix("https://")
            .removePrefix("http://")
            .substringBefore('/')
            .substringBefore(':')
            .removePrefix("www.")
        return host.ifBlank { "M3U Listem" }.take(32)
    }

    private fun buildDirectUrlChannel(
        rawUrl: String,
        playlistId: String,
        playlistName: String,
        sourceUrl: String = "",
        sha256: MessageDigest? = null
    ): LiveTvChannel {
        val (cleanUrl, headers, ua, ref, origin) = splitPipeHeaders(rawUrl)
        val displayName = playlistName.ifBlank { deriveChannelNameFromUrl(cleanUrl, 1) }
        val category = "M3U Listelerim"
        return LiveTvChannel(
            id = buildStableChannelId(
                playlistId = playlistId,
                streamUrl = cleanUrl,
                index = 0,
                sha256 = sha256,
                sourceUrl = sourceUrl
            ),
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

    fun buildStableChannelId(
        playlistId: String,
        streamUrl: String,
        index: Int = 0,
        sha256: MessageDigest? = null,
        sourceUrl: String = ""
    ): String {
        val normalizedUrlKey = normalizeM3uUrlKey(sourceUrl)
        val hashScope = normalizedUrlKey.ifBlank { playlistId }
        val prefixScope = if (normalizedUrlKey.isNotBlank()) {
            canonicalM3uPlaylistId(normalizedUrlKey).take(8)
        } else {
            playlistId.take(8)
        }
        val hash = runCatching {
            val md = sha256 ?: MessageDigest.getInstance("SHA-256")
            md.reset()
            val digest = md.digest("$hashScope|$streamUrl".toByteArray(Charsets.UTF_8))
            val chars = CharArray(12)
            for (i in 0 until 6) {
                val b = digest[i].toInt() and 0xFF
                chars[i * 2] = HEX_CHARS[b ushr 4]
                chars[i * 2 + 1] = HEX_CHARS[b and 0x0F]
            }
            String(chars)
        }.getOrDefault(index.toString())
        return "m3u_${prefixScope}_$hash"
    }

    private fun pickAccentColor(category: String): Long {
        val idx = (category.lowercase(Locale.ROOT).hashCode() and 0x7FFFFFFF) % CATEGORY_ACCENT_PALETTE.size
        return CATEGORY_ACCENT_PALETTE[idx]
    }

    /**
     * Detects whether a URL or input string entered in "Depo Ekleme" / "Site Ekle" is an M3U / M3U8 / Xtream playlist.
     */
    fun isLikelyM3uUrl(rawUrl: String): Boolean {
        val lower = rawUrl.trim().lowercase(Locale.ROOT)
        if (lower.isBlank() || lower.startsWith("{") || lower.startsWith("[")) return false
        if (lower.contains(".json") && !lower.contains(".m3u")) return false
        return lower.contains(".m3u") ||
            (lower.contains("/get.php?") && lower.contains("username=")) ||
            lower.contains("type=m3u") ||
            lower.contains("output=m3u") ||
            (lower.startsWith("file://") && (lower.endsWith(".m3u") || lower.endsWith(".m3u8")))
    }

    fun isRawM3uContent(rawText: String): Boolean {
        val trimmed = rawText.trimStart()
        return trimmed.startsWith("#EXTM3U", ignoreCase = true) ||
            trimmed.startsWith("#EXTINF:", ignoreCase = true)
    }

    /**
     * Serializes parsed [LiveTvChannel] entries into a compact, portable `#EXTM3U` text payload
     * (bounded by [maxChars]) so local/file M3U playlists sync cleanly across devices without external hosting.
     */
    fun serializeCompactM3u(
        channels: List<LiveTvChannel>,
        maxChars: Int = 350_000
    ): String {
        if (channels.isEmpty() || maxChars <= 32) return ""
        val sb = StringBuilder(minOf(maxChars, channels.size * 140 + 16))
        sb.append("#EXTM3U\n")
        for (ch in channels) {
            val stream = ch.streamUrl.trim()
            if (stream.isBlank()) continue
            val cleanName = ch.name.replace('\n', ' ').replace('\r', ' ').trim().ifBlank { "Kanal" }
            val cleanGroup = ch.category.replace('"', '\'').replace('\n', ' ').replace('\r', ' ').trim()
            val cleanLogo = ch.logoUrl.replace('"', '\'').replace('\n', ' ').replace('\r', ' ').trim()

            val headerPairs = LinkedHashMap<String, String>()
            ch.headers.forEach { (k, v) ->
                if (k.isNotBlank() && v.isNotBlank()) headerPairs[k] = v
            }
            if (!ch.userAgent.isNullOrBlank() && headerPairs.keys.none { it.equals("User-Agent", ignoreCase = true) }) {
                headerPairs["User-Agent"] = ch.userAgent
            }
            if (!ch.referer.isNullOrBlank() && headerPairs.keys.none { it.equals("Referer", ignoreCase = true) }) {
                headerPairs["Referer"] = ch.referer
            }
            if (!ch.origin.isNullOrBlank() && headerPairs.keys.none { it.equals("Origin", ignoreCase = true) }) {
                headerPairs["Origin"] = ch.origin
            }

            val cleanTvgId = ch.tvgId.replace('"', '\'').replace('\n', ' ').replace('\r', ' ').trim()
            val entryBuilder = StringBuilder(160)
            entryBuilder.append("#EXTINF:-1")
            if (cleanTvgId.isNotEmpty()) {
                entryBuilder.append(" tvg-id=\"").append(cleanTvgId).append('"')
            }
            if (cleanLogo.isNotEmpty()) {
                entryBuilder.append(" tvg-logo=\"").append(cleanLogo).append('"')
            }
            if (cleanGroup.isNotEmpty()) {
                entryBuilder.append(" group-title=\"").append(cleanGroup).append('"')
            }
            entryBuilder.append(',').append(cleanName).append('\n')
            entryBuilder.append(stream)
            if (headerPairs.isNotEmpty()) {
                entryBuilder.append('|')
                var first = true
                headerPairs.forEach { (k, v) ->
                    if (!first) entryBuilder.append('&')
                    first = false
                    entryBuilder.append(URLEncoder.encode(k, "UTF-8"))
                        .append('=')
                        .append(URLEncoder.encode(v, "UTF-8"))
                }
            }
            entryBuilder.append('\n')

            if (sb.length + entryBuilder.length > maxChars) {
                break
            }
            sb.append(entryBuilder)
        }
        return if (sb.length > "#EXTM3U\n".length) sb.toString() else ""
    }
}
