package com.example.falcontv.data.scraper

import com.example.falcontv.data.model.ContentDetail
import com.example.falcontv.data.model.ContentItem
import com.example.falcontv.data.model.Episode
import com.example.falcontv.data.model.StreamSourceOption
import com.google.gson.Gson
import com.google.gson.JsonArray
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import okhttp3.FormBody
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.net.URI
import java.net.URLDecoder
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import javax.crypto.Cipher
import javax.crypto.Mac
import javax.crypto.spec.IvParameterSpec
import javax.crypto.spec.SecretKeySpec

data class InatFeedDef(
    val id: String,
    val label: String,
    val path: String,
    val isSeriesFeed: Boolean
)

data class InatParsedEntry(
    val name: String,
    val cleanTitle: String,
    val url: String,
    val type: String,
    val posterUrl: String,
    val description: String,
    val headers: Map<String, String> = emptyMap(),
    val reg: Map<String, String> = emptyMap(),
    val isContainer: Boolean = false,
    val dataType: String = ""
)

data class InatItemDescriptor(
    val title: String,
    val url: String,
    val type: String,
    val posterUrl: String = "",
    val description: String = "",
    val category: String = "",
    val headers: Map<String, String> = emptyMap(),
    val reg: Map<String, String> = emptyMap(),
    val baseUrl: String = InatBoxScraper.DEFAULT_BASE_URL,
    val dataType: String = ""
)

data class InatStreamVariant(
    val label: String,
    val chUrl: String,
    val chType: String,
    val chHeaders: Map<String, String> = emptyMap(),
    val chReg: Map<String, String> = emptyMap(),
    val baseUrl: String = InatBoxScraper.DEFAULT_BASE_URL
)

data class InatEpisodeDescriptor(
    val title: String,
    val episodeCode: String = "",
    val variants: List<InatStreamVariant> = emptyList()
)

class InatBoxScraper(
    private val client: OkHttpClient = createDefaultPrimaryClient(),
    private val http11Client: OkHttpClient = createHttp11FallbackClient(client),
    private val retryBaseDelayMs: Long = DEFAULT_RETRY_BASE_DELAY_MS,
    private val requestSpacingMs: Long = DEFAULT_REQUEST_SPACING_MS
) {
    private val gson = Gson()
    private val random = SecureRandom()
    private val hostSemaphores = ConcurrentHashMap<String, Semaphore>()
    private val hostPaceMutexes = ConcurrentHashMap<String, Mutex>()
    private val hostNextAllowedMs = ConcurrentHashMap<String, Long>()

    @Volatile
    private var clockOffsetSec: Long = 0L

    private data class CachedList(
        val fetchedAtMs: Long,
        val entries: List<InatParsedEntry>
    )

    private val listCacheLock = Any()
    private val listCache = LinkedHashMap<String, CachedList>(MAX_LIST_CACHE_ENTRIES, 0.75f, true)

    private data class SignedResponse(
        val code: Int,
        val body: String,
        val error: Throwable? = null
    )

    companion object {
        const val DEFAULT_BASE_URL = "https://diziboxen.top"
        const val SCHEME_PREFIX = "inatbox://"
        const val ITEM_PREFIX = "inatbox://item/"
        const val EPISODE_PREFIX = "inatbox://ep/"
        const val VARIANT_PREFIX = "inatbox://variant/"

        private const val LIST_CACHE_TTL_MS = 30 * 60 * 1000L
        private const val MAX_LIST_CACHE_ENTRIES = 64
        private const val PER_HOST_CONCURRENCY = 2
        private const val MAX_REQUEST_ATTEMPTS = 3
        private const val DEFAULT_RETRY_BASE_DELAY_MS = 500L
        private const val DEFAULT_REQUEST_SPACING_MS = 120L
        private const val STATIC_RAW_KEY = "a4osa8x1yl4w3vrk"
        private const val BROWSER_USER_AGENT =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/130.0.0.0 Safari/537.36"

        private val TRANSPORT_FALLBACK_CODES = setOf(403, 520)
        private val RETRYABLE_HTTP_CODES = setOf(403, 408, 429, 500, 502, 503, 504, 520, 521, 522, 523, 524)

        fun createDefaultPrimaryClient(): OkHttpClient = OkHttpClient.Builder()
            .dns(ResilientDns)
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()

        fun createHttp11FallbackClient(base: OkHttpClient): OkHttpClient = base.newBuilder()
            .protocols(listOf(Protocol.HTTP_1_1))
            .build()

        private const val ENCODED_SIGNING_KEY_HEX =
            "4c50054a43216168797045480a046734372e298080c489a2f8a4b8b5819a9f93efb3bbf0f2525a4ca6"
        private const val CERT_SHA256 =
            "7cc771973665660f0653fce2e9490e48b92be8432a88d74f91703a716f6b4692"

        private val SIGNING_KEY: ByteArray by lazy { deriveSigningKey() }

        private val HEX_64_REGEX = Regex("""^[0-9a-fA-F]{64}$""")
        private val BASE64_PART_REGEX = Regex("""^[A-Za-z0-9+/=\s_-]+$""")
        private val TRAILING_NEW_TAG_REGEX = Regex("""\s*[-–]\s*\(?yeni\)?\s*$""", RegexOption.IGNORE_CASE)
        private val SEASON_NUMBER_REGEX = Regex("""(?i)(?:^|\b)0*(\d{1,2})\s*[.\- ]*\s*sezon|\bsezon\s*0*(\d{1,2})\b|\bS0*(\d{1,2})\b""")
        private val EPISODE_NUMBER_REGEX = Regex("""(?i)(?:S0*(\d{1,2})\s*[-_.\s]*0*(\d{1,3})\s*[.\- ]*(?:b[öo]l[üu]m|ep))|(?:S0*(\d{1,2})\s*E0*(\d{1,3}))|(?:0*(\d{1,3})\s*[.\- ]*(?:b[öo]l[üu]m|episode|ep)\b)""")
        private val VK_HLS_REGEX = Regex(""""hls[^"]*"\s*:\s*"([^"]+)"""")
        private val VK_MP4_REGEX = Regex(""""url(\d{3,4})"\s*:\s*"(https?:[^"]+)"""")
        private val FALLBACK_MEDIA_URL_REGEXES = listOf(
            Regex("""(https?:\\?/\\?/[^\s"'<>\\]+\.m3u8[^\s"'<>\\]*)""", RegexOption.IGNORE_CASE),
            Regex("""(https?:\\?/\\?/[^\s"'<>\\]+\.mpd[^\s"'<>\\]*)""", RegexOption.IGNORE_CASE),
            Regex("""(https?:\\?/\\?/[^\s"'<>\\]+\.mp4[^\s"'<>\\]*)""", RegexOption.IGNORE_CASE)
        )

        private val HOST_ALTERNATES = mapOf(
            "diziboxen.help" to "diziboxen.top",
            "sprboxs.bar" to "sprbox.top",
            "dizilabmedia.click" to "dizilabmedia.top",
            "4k.filmizleeeee.cfd" to "str.filmizleeeee.cfd"
        )

        val FEEDS: List<InatFeedDef> = listOf(
            InatFeedDef("nf", "Netflix", "/CDN/001/002/dizibox/v2/nf/index.php", isSeriesFeed = true),
            InatFeedDef("dsny", "Disney+", "/CDN/001/002/dizibox/v2/dsny/index.php", isSeriesFeed = true),
            InatFeedDef("amz", "Amazon Prime", "/CDN/001/002/dizibox/v2/amz/index.php", isSeriesFeed = true),
            InatFeedDef("hb", "HBO Max", "/CDN/001/002/dizibox/v2/hb/index.php", isSeriesFeed = true),
            InatFeedDef("yabanci_dizi", "Yabancı Diziler", "/CDN/001/002/dizibox/v2/yabanci-dizi/index.php", isSeriesFeed = true),
            InatFeedDef("ex", "EXXEN", "/CDN/001/002/dizibox/v2/ex/index.php", isSeriesFeed = true),
            InatFeedDef("ga", "Gain", "/CDN/001/002/dizibox/v2/ga/index.php", isSeriesFeed = true),
            InatFeedDef("tbi", "Tabii", "/CDN/001/002/dizibox/v2/tbi/index.php", isSeriesFeed = true),
            InatFeedDef("yerli_dizi", "Yerli Diziler", "/CDN/001/002/dizibox/v2/yerli-dizi/index.php", isSeriesFeed = true),
            InatFeedDef("mubi", "MUBI Filmleri", "/CDN/001/002/dizibox/v2/film/mubi.php", isSeriesFeed = false),
            InatFeedDef("yerli_film", "Yerli Filmler", "/CDN/001/002/dizibox/v2/film/yerli-filmler.php", isSeriesFeed = false)
        )

        fun isInatBoxUrl(url: String): Boolean = url.startsWith(SCHEME_PREFIX, ignoreCase = true)

        internal fun deriveSigningKey(): ByteArray {
            val raw = hexToBytes(ENCODED_SIGNING_KEY_HEX)
            val salt = raw[40].toInt() and 0xFF
            return ByteArray(40) { i ->
                val v = (raw[i].toInt() and 0xFF) xor
                    salt xor
                    ((i * 7) and 0xFF) xor
                    0xA5 xor
                    CERT_SHA256[i].code
                v.toByte()
            }
        }

        internal fun hexToBytes(hex: String): ByteArray {
            val clean = hex.trim()
            val out = ByteArray(clean.length / 2)
            for (i in out.indices) {
                val hi = Character.digit(clean[i * 2], 16)
                val lo = Character.digit(clean[i * 2 + 1], 16)
                out[i] = ((hi shl 4) or lo).toByte()
            }
            return out
        }

        internal fun toHex(bytes: ByteArray): String {
            val chars = CharArray(bytes.size * 2)
            val hexChars = "0123456789abcdef"
            for (i in bytes.indices) {
                val v = bytes[i].toInt() and 0xFF
                chars[i * 2] = hexChars[v ushr 4]
                chars[i * 2 + 1] = hexChars[v and 0x0F]
            }
            return String(chars)
        }

        internal fun sha256Hex(text: String): String {
            val digest = MessageDigest.getInstance("SHA-256").digest(text.toByteArray(Charsets.UTF_8))
            return toHex(digest)
        }

        internal fun hmacSha256Hex(key: ByteArray, message: String): String {
            val mac = Mac.getInstance("HmacSHA256")
            mac.init(SecretKeySpec(key, "HmacSHA256"))
            return toHex(mac.doFinal(message.toByteArray(Charsets.UTF_8)))
        }

        internal fun stripTrailingChecksum(text: String): String {
            val trimmed = text.trim().removePrefix("\uFEFF")
            if (trimmed.length > 64) {
                val tail = trimmed.takeLast(64)
                if (HEX_64_REGEX.matches(tail)) {
                    val head = trimmed.dropLast(64).trimEnd()
                    if (head.endsWith("}") || head.endsWith("]") || head.contains(":")) {
                        return head
                    }
                }
            }
            return trimmed
        }

        /**
         * Decodes a single InatBox/InatTV AES-CBC layer formatted as `<base64_cipher>:<base64_iv>[<64hex>]`.
         */
        fun decodeLayer(raw: String, keyText: String): String {
            var body = raw.trim().removePrefix("\uFEFF")
            if (body.length > 64 && body.contains(':') && HEX_64_REGEX.matches(body.takeLast(64))) {
                body = body.dropLast(64)
            }
            val parts = body.split(':')
            if (parts.size != 2 || parts.any { it.isBlank() || !BASE64_PART_REGEX.matches(it) }) {
                throw IllegalArgumentException("Invalid InatBox AES payload format")
            }
            val encrypted = decodeBase64(parts[0])
            val iv = decodeBase64(parts[1])
            if (iv.size != 16 || encrypted.isEmpty() || encrypted.size % 16 != 0) {
                throw IllegalArgumentException("Invalid InatBox AES block/IV length")
            }
            val keyBytes = (keyText + "0000000000000000").take(16).toByteArray(Charsets.ISO_8859_1)
            val cipher = Cipher.getInstance("AES/CBC/PKCS5Padding")
            cipher.init(Cipher.DECRYPT_MODE, SecretKeySpec(keyBytes, "AES"), IvParameterSpec(iv))
            val decrypted = cipher.doFinal(encrypted)
            return String(decrypted, Charsets.UTF_8).removePrefix("\uFEFF")
        }

        /**
         * Decodes a double-encrypted InatTV catalog/detail response using [aesKey].
         */
        fun decodeDoubleLayer(raw: String, aesKey: String): String {
            val first = decodeLayer(raw, aesKey)
            val second = decodeLayer(first, aesKey)
            return stripTrailingChecksum(second)
        }

        /**
         * Resolves a stream-resolver response (`str.dizifilmboxx.top/VDD2/...`) by testing candidate
         * keys from [reg] (`Regex1`, `Regex2`, `Regex2p`) + static fallback for 1 or 2 AES layers.
         */
        fun decodeResolverPayload(raw: String, reg: Map<String, String>): JsonObject? {
            val trimmed = stripTrailingChecksum(raw)
            tryParseJsonObject(trimmed)?.let { return it }
            if (trimmed.startsWith("http://", ignoreCase = true) || trimmed.startsWith("https://", ignoreCase = true)) {
                return JsonObject().apply { addProperty("chUrl", trimmed) }
            }

            val candidateKeys = listOfNotNull(
                reg["Regex1"]?.trim()?.takeIf { it.isNotEmpty() },
                reg["Regex2"]?.trim()?.takeIf { it.isNotEmpty() },
                reg["Regex2p"]?.trim()?.takeIf { it.isNotEmpty() },
                STATIC_RAW_KEY
            ).distinct()

            for (k1 in candidateKeys) {
                val l1 = runCatching { decodeLayer(trimmed, k1).trim() }.getOrNull() ?: continue
                val l1Clean = stripTrailingChecksum(l1)
                tryParseJsonObject(l1Clean)?.let { return it }
                if (l1Clean.startsWith("http://", ignoreCase = true) || l1Clean.startsWith("https://", ignoreCase = true)) {
                    return JsonObject().apply { addProperty("chUrl", l1Clean) }
                }

                for (k2 in candidateKeys) {
                    val l2 = runCatching { decodeLayer(l1, k2).trim() }.getOrNull() ?: continue
                    val l2Clean = stripTrailingChecksum(l2)
                    tryParseJsonObject(l2Clean)?.let { return it }
                    if (l2Clean.startsWith("http://", ignoreCase = true) || l2Clean.startsWith("https://", ignoreCase = true)) {
                        return JsonObject().apply { addProperty("chUrl", l2Clean) }
                    }
                }
            }
            return null
        }

        private fun tryParseJsonObject(text: String): JsonObject? {
            val t = text.trim()
            if (!t.startsWith("{")) return null
            return runCatching {
                val elem = JsonParser.parseString(t)
                if (elem.isJsonObject) elem.asJsonObject else null
            }.getOrNull()
        }

        // Pure-Kotlin RFC 4648 Base64 / Base64URL codec (works on all Android APIs + JVM unit tests)
        private val B64_ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/"
        private val B64_URL_ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789-_"
        private val B64_DECODE_TABLE = IntArray(128) { -1 }.apply {
            for (i in B64_ALPHABET.indices) this[B64_ALPHABET[i].code] = i
            this['-'.code] = 62
            this['_'.code] = 63
        }

        internal fun decodeBase64(input: String): ByteArray {
            val cleaned = input.filter { !it.isWhitespace() && it != '=' }
            if (cleaned.isEmpty()) return ByteArray(0)
            val out = ByteArray((cleaned.length * 3) / 4)
            var outIdx = 0
            var buffer = 0
            var bits = 0
            for (ch in cleaned) {
                val code = ch.code
                val v = if (code in B64_DECODE_TABLE.indices) B64_DECODE_TABLE[code] else -1
                if (v < 0) throw IllegalArgumentException("Invalid Base64 char: $ch")
                buffer = (buffer shl 6) or v
                bits += 6
                if (bits >= 8) {
                    bits -= 8
                    out[outIdx++] = ((buffer shr bits) and 0xFF).toByte()
                }
            }
            return if (outIdx == out.size) out else out.copyOf(outIdx)
        }

        internal fun encodeBase64(bytes: ByteArray, urlSafe: Boolean = false): String {
            if (bytes.isEmpty()) return ""
            val alpha = if (urlSafe) B64_URL_ALPHABET else B64_ALPHABET
            val sb = StringBuilder(((bytes.size + 2) / 3) * 4)
            var i = 0
            while (i < bytes.size) {
                val b0 = bytes[i++].toInt() and 0xFF
                val hasB1 = i < bytes.size
                val b1 = if (hasB1) bytes[i++].toInt() and 0xFF else 0
                val hasB2 = i < bytes.size
                val b2 = if (hasB2) bytes[i++].toInt() and 0xFF else 0

                val triple = (b0 shl 16) or (b1 shl 8) or b2
                sb.append(alpha[(triple ushr 18) and 0x3F])
                sb.append(alpha[(triple ushr 12) and 0x3F])
                if (hasB1) {
                    sb.append(alpha[(triple ushr 6) and 0x3F])
                } else if (!urlSafe) {
                    sb.append('=')
                }
                if (hasB2) {
                    sb.append(alpha[triple and 0x3F])
                } else if (!urlSafe) {
                    sb.append('=')
                }
            }
            return sb.toString()
        }

        internal fun cleanInatTitle(raw: String): String {
            return raw.trim()
                .replace(TRAILING_NEW_TAG_REGEX, "")
                .replace(Regex("""\s+"""), " ")
                .trim()
        }

        internal fun isPromoEntry(name: String, url: String, type: String): Boolean {
            val lowerName = name.lowercase(Locale.ROOT)
            val lowerUrl = url.lowercase(Locale.ROOT)
            if (lowerName.startsWith("@") || lowerName.contains("inattvapk") || lowerName.contains("telegram")) {
                return true
            }
            if (lowerUrl.contains("x.com/") ||
                lowerUrl.contains("twitter.com/") ||
                lowerUrl.contains("t.me/") ||
                lowerUrl.contains("instagram.com/") ||
                lowerUrl.contains("youtube.com/@")
            ) {
                return true
            }
            if (type.equals("link_mode", ignoreCase = true) && !lowerUrl.contains(".m3u8") && !lowerUrl.contains(".mp4")) {
                return true
            }
            return false
        }

        internal fun sanitizeMediaHeaders(rawHeaders: Map<String, String>): Map<String, String> {
            val out = linkedMapOf<String, String>()
            for ((k, v) in rawHeaders) {
                val lower = k.trim().lowercase(Locale.ROOT)
                val value = v.trim()
                if (value.isBlank()) continue
                if (lower == "accept-encoding" || lower == "cookie" || lower == "authorization") continue
                val canonicalKey = when (lower) {
                    "user-agent", "useragent" -> "User-Agent"
                    "referer" -> "Referer"
                    "origin" -> "Origin"
                    "x-requested-with", "xrequestedwith" -> "X-Requested-With"
                    "cache-control" -> "Cache-Control"
                    else -> k.trim()
                }
                out[canonicalKey] = value
            }
            val ua = out["User-Agent"]
            if (ua.isNullOrBlank() || ua.equals("speedrestapi", ignoreCase = true)) {
                out["User-Agent"] = BROWSER_USER_AGENT
            }
            if (out["Referer"]?.equals("https://speedrestapi.com/", ignoreCase = true) == true) {
                out.remove("Referer")
            }
            return out
        }

        internal fun parseEntriesFromJson(jsonText: String): List<InatParsedEntry> {
            val elem = runCatching { JsonParser.parseString(jsonText) }.getOrNull() ?: return emptyList()
            val array: JsonArray = when {
                elem.isJsonArray -> elem.asJsonArray
                elem.isJsonObject -> {
                    val obj = elem.asJsonObject
                    val arr = obj.entrySet().firstOrNull { it.value.isJsonArray }?.value?.asJsonArray
                    arr ?: JsonArray().apply { add(obj) }
                }
                else -> return emptyList()
            }

            val result = mutableListOf<InatParsedEntry>()
            for (item in array) {
                if (!item.isJsonObject) continue
                val obj = item.asJsonObject
                val rawName = firstString(obj, "chName", "filmName", "sezonName", "diziName", "bolumName", "title", "name")
                val rawUrl = firstString(obj, "diziUrl", "sezonUrl", "url", "chUrl", "bolumUrl", "filmUrl")
                val rawType = firstString(obj, "type", "chType", "bolumType", "filmType", "diziType")
                val rawDataType = firstString(obj, "diziDataType", "sezonDataType", "filmDataType", "chDataType", "dataType")
                if (rawName.isBlank() || rawUrl.isBlank()) continue
                if (isPromoEntry(rawName, rawUrl, rawType)) continue

                val rawImg = firstString(obj, "chImg", "chResim", "filmImg", "filmResim", "diziImg", "diziResim", "img", "resim", "poster")
                    .replace(Regex("""^h+(?=https?://)"""), "")
                    .takeIf { it.startsWith("http", ignoreCase = true) }
                    .orEmpty()
                val rawDesc = firstString(obj, "diziDetay", "filmDetay", "chDetay", "detay", "plot", "description")
                    .takeUnless { it.equals("null", ignoreCase = true) }
                    .orEmpty()
                val headers = parseHeadersField(firstElement(obj, "diziHeaders", "headers", "chHeaders", "bolumHeaders", "filmHeaders"))
                val reg = parseStringMapField(firstElement(obj, "diziReg", "reg", "chReg", "bolumReg", "filmReg"))
                val isContainer = rawType.equals("dizi_mode", ignoreCase = true) ||
                    rawType.equals("sezon_mode", ignoreCase = true) ||
                    rawType.equals("sezonlar", ignoreCase = true) ||
                    rawType.equals("dizi", ignoreCase = true) ||
                    ((obj.has("diziUrl") || obj.has("sezonUrl")) && !obj.has("chUrl"))

                result.add(
                    InatParsedEntry(
                        name = rawName.trim(),
                        cleanTitle = cleanInatTitle(rawName),
                        url = rawUrl.trim(),
                        type = rawType.trim(),
                        posterUrl = rawImg,
                        description = rawDesc,
                        headers = headers,
                        reg = reg,
                        isContainer = isContainer,
                        dataType = rawDataType.trim()
                    )
                )
            }
            return result
        }

        internal fun isHtmlChallengeOrError(text: String): Boolean {
            return text.trimStart().startsWith("<")
        }

        internal fun isCloudflareIpBan(code: Int, body: String): Boolean {
            if (code != 403) return false
            return body.contains("error code: 1006", ignoreCase = true) ||
                (body.contains("1006") && body.contains("cloudflare", ignoreCase = true)) ||
                body.contains("access denied", ignoreCase = true)
        }

        internal fun buildHttpErrorMessage(code: Int, body: String): String {
            return when {
                isCloudflareIpBan(code, body) ->
                    "InatBox mevcut IP/VPN adresini engelledi (Cloudflare 403/1006). Farklı bir ağ veya VPN deneyin."
                code == 403 ->
                    "InatBox erişimi reddetti (HTTP 403). Biraz bekleyip veya farklı ağ/VPN ile tekrar deneyin."
                code == 520 ->
                    "InatBox sunucusu geçici yoğunluk/bağlantı hatası verdi (Cloudflare HTTP 520). Birkaç saniye bekleyip tekrar deneyin."
                code in 500..599 ->
                    "InatBox sunucusu geçici olarak yanıt vermiyor (HTTP $code). Biraz bekleyip tekrar deneyin."
                code == 0 ->
                    "InatBox sunucusuna bağlanılamadı. İnternet bağlantınızı veya alan adını kontrol edin."
                code in 200..299 && isHtmlChallengeOrError(body) ->
                    "InatBox yanıtı çözülemedi (Cloudflare koruması veya geçici sunucu hatası). Tekrar deneyin."
                else ->
                    "InatBox HTTP $code"
            }
        }

        internal fun decodeRawOrDoubleLayer(raw: String, key: String): String {
            val cleaned = stripTrailingChecksum(raw)
            if (cleaned.startsWith("[") || cleaned.startsWith("{")) {
                return cleaned
            }
            runCatching { decodeDoubleLayer(raw, key) }.getOrNull()?.let { decoded ->
                val trimmed = decoded.trim()
                if (trimmed.startsWith("[") || trimmed.startsWith("{")) {
                    return trimmed
                }
            }
            runCatching { stripTrailingChecksum(decodeLayer(raw, key)) }.getOrNull()?.let { decoded ->
                val trimmed = decoded.trim()
                if (trimmed.startsWith("[") || trimmed.startsWith("{")) {
                    return trimmed
                }
            }
            throw IllegalArgumentException("InatBox yanıtı çözülemedi")
        }

        internal fun unescapeLiteralPattern(value: String): String? {
            val sb = StringBuilder(value.length)
            var i = 0
            while (i < value.length) {
                val ch = value[i]
                if (ch == '\\') {
                    i++
                    if (i >= value.length || Character.isLetterOrDigit(value[i])) {
                        return null
                    }
                    sb.append(value[i])
                } else {
                    if (ch in ".*+?^${'$'}{}()|[]\\") {
                        return null
                    }
                    sb.append(ch)
                }
                i++
            }
            return sb.toString()
        }

        internal fun decodeCapturedUrl(value: String): String {
            val trimmed = value.trim()
            if (!trimmed.contains('\\')) return trimmed
            return runCatching {
                val el = JsonParser.parseString("\"$trimmed\"")
                if (el.isJsonPrimitive) el.asString else trimmed
            }.getOrDefault(
                trimmed.replace("\\/", "/").replace("\\u0026", "&")
            )
        }

        internal fun captureFirst(body: String, pattern: String): String? {
            if (pattern.isBlank() || pattern.length > 512) return null
            val marker = if (pattern.contains("(.*?)")) "(.*?)" else "(.*)"
            val markerIdx = pattern.indexOf(marker)
            if (markerIdx >= 0) {
                val prefix = unescapeLiteralPattern(pattern.substring(0, markerIdx))
                val suffix = unescapeLiteralPattern(pattern.substring(markerIdx + marker.length))
                if (prefix != null && suffix != null) {
                    val greedy = marker == "(.*)"
                    for (line in body.split('\r', '\n', '\u2028', '\u2029')) {
                        val matchStart = if (prefix.isEmpty()) 0 else line.indexOf(prefix)
                        if (matchStart < 0) continue
                        val start = matchStart + prefix.length
                        val end = when {
                            suffix.isEmpty() -> if (greedy) line.length else start
                            greedy -> line.lastIndexOf(suffix)
                            else -> line.indexOf(suffix, start)
                        }
                        if (end >= start) {
                            return line.substring(start, end)
                        }
                    }
                }
            }
            return runCatching {
                val m = Regex(pattern).find(body)
                m?.groupValues?.getOrNull(1)?.takeIf { it.isNotBlank() }
                    ?: m?.value?.takeIf { it.isNotBlank() }
            }.getOrNull()
        }

        internal fun captureTarget(
            body: String,
            pattern: String?,
            replace: Pair<String, String>? = null
        ): String? {
            if (!pattern.isNullOrBlank()) {
                val captured = captureFirst(body, pattern)?.let { decodeCapturedUrl(it) }
                if (!captured.isNullOrBlank()) {
                    val replaced = if (replace != null && replace.first.isNotEmpty()) {
                        captured.replace(replace.first, replace.second)
                    } else {
                        captured
                    }
                    if (replaced.isNotBlank()) return replaced
                }
            }
            for (fallbackRegex in FALLBACK_MEDIA_URL_REGEXES) {
                val m = fallbackRegex.find(body) ?: continue
                val found = m.groupValues.getOrNull(1)?.takeIf { it.isNotBlank() } ?: m.value
                val cleaned = decodeCapturedUrl(found).trim('\'', '"')
                if (cleaned.startsWith("http://", ignoreCase = true) ||
                    cleaned.startsWith("https://", ignoreCase = true)
                ) {
                    return cleaned
                }
            }
            return null
        }

        internal fun resolveWebTarget(url: String): String {
            val uri = runCatching { URI(url) }.getOrNull() ?: return url
            val path = uri.rawPath.orEmpty()
            val query = uri.rawQuery.orEmpty()
            if (path.endsWith("/yt.php", ignoreCase = true)) {
                val vid = query.split('&')
                    .firstOrNull { it.startsWith("v=") }
                    ?.substringAfter('=')
                    ?.takeIf { it.isNotBlank() }
                if (vid != null) return "https://www.youtube.com/watch?v=$vid"
            }
            if (path.endsWith("/web.php", ignoreCase = true)) {
                val encoded = query.split('&')
                    .firstOrNull { it.startsWith("url=") }
                    ?.substringAfter('=')
                if (!encoded.isNullOrBlank()) {
                    val decoded = runCatching { URLDecoder.decode(encoded, "UTF-8") }.getOrNull()
                    if (!decoded.isNullOrBlank() && decoded.startsWith("http", ignoreCase = true)) {
                        return decoded
                    }
                }
            }
            return url
        }

        private fun firstElement(obj: JsonObject, vararg keys: String): JsonElement? {
            for (key in keys) {
                val v = obj.get(key)
                if (v != null && !v.isJsonNull) {
                    if (v.isJsonPrimitive && v.asString.equals("null", ignoreCase = true)) continue
                    return v
                }
            }
            return null
        }

        private fun firstString(obj: JsonObject, vararg keys: String): String {
            val el = firstElement(obj, *keys) ?: return ""
            return if (el.isJsonPrimitive) el.asString.trim() else ""
        }

        private fun parseHeadersField(el: JsonElement?): Map<String, String> {
            val obj = unwrapFirstObject(el) ?: return emptyMap()
            val out = linkedMapOf<String, String>()
            for ((k, v) in obj.entrySet()) {
                if (v.isJsonPrimitive) {
                    val str = v.asString.trim()
                    if (str.isNotBlank() && !str.equals("null", ignoreCase = true)) {
                        out[k] = str
                    }
                }
            }
            return out
        }

        private fun parseStringMapField(el: JsonElement?): Map<String, String> = parseHeadersField(el)

        private fun unwrapFirstObject(el: JsonElement?): JsonObject? {
            if (el == null || el.isJsonNull) return null
            if (el.isJsonObject) return el.asJsonObject
            if (el.isJsonArray && el.asJsonArray.size() > 0) {
                val first = el.asJsonArray[0]
                if (first.isJsonObject) return first.asJsonObject
            }
            if (el.isJsonPrimitive && el.asString.trim().startsWith("{")) {
                return tryParseJsonObject(el.asString)
            }
            return null
        }

        internal fun rewriteOriginIfInatHost(url: String, configuredBaseUrl: String): String {
            val targetParsed = url.toHttpUrlOrNull() ?: return url
            val targetHost = targetParsed.host.lowercase(Locale.ROOT)
            val configuredParsed = configuredBaseUrl.toHttpUrlOrNull() ?: return url
            val configuredHost = configuredParsed.host.lowercase(Locale.ROOT)
            if (targetHost == configuredHost) return url
            val isDefaultInatHost = targetHost == "diziboxen.top" ||
                targetHost == "diziboxen.help" ||
                targetHost.startsWith("diziboxen.")
            return if (isDefaultInatHost) {
                targetParsed.newBuilder()
                    .scheme(configuredParsed.scheme)
                    .host(configuredHost)
                    .build()
                    .toString()
            } else {
                url
            }
        }
    }

    private fun randomAlphanumeric(length: Int): String {
        val alphabet = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789"
        return buildString(length) {
            repeat(length) { append(alphabet[random.nextInt(alphabet.length)]) }
        }
    }

    private fun randomHex(byteCount: Int): String {
        val bytes = ByteArray(byteCount)
        random.nextBytes(bytes)
        return toHex(bytes)
    }

    internal fun buildSignedHeaders(
        method: String,
        url: String,
        body: String,
        extraHeaders: Map<String, String> = emptyMap()
    ): Map<String, String> {
        val rawPath = runCatching {
            val p = URI(url).rawPath
            if (p.isNullOrBlank()) "/" else p
        }.getOrDefault("/")
        val ts = (System.currentTimeMillis() / 1000L + clockOffsetSec).toString()
        val nc = randomHex(16)
        val payload = "$method\n$rawPath\n$ts\n$nc\n${sha256Hex(body)}"
        val sg = hmacSha256Hex(SIGNING_KEY, payload)

        val headers = linkedMapOf(
            "user-agent" to "speedrestapi",
            "referer" to "https://speedrestapi.com/",
            "x-requested-with" to "com.bp.box",
            "cache-control" to "no-cache"
        )
        for ((k, v) in extraHeaders) {
            headers[k.lowercase(Locale.ROOT)] = v
        }
        headers["x-ts"] = ts
        headers["x-nc"] = nc
        headers["x-sg"] = sg
        return headers
    }

    private suspend fun paceHost(host: String) {
        if (requestSpacingMs <= 0L) return
        val mutex = hostPaceMutexes.computeIfAbsent(host) { Mutex() }
        val waitMs = mutex.withLock {
            val now = System.currentTimeMillis()
            val nextAllowed = hostNextAllowedMs[host] ?: 0L
            val scheduledAt = maxOf(now, nextAllowed)
            hostNextAllowedMs[host] = scheduledAt + requestSpacingMs
            scheduledAt - now
        }
        if (waitMs > 0L) {
            delay(waitMs)
        }
    }

    private fun isUsableResponse(resp: SignedResponse): Boolean {
        return resp.error == null &&
            resp.code in 200..299 &&
            resp.body.isNotBlank() &&
            !isHtmlChallengeOrError(resp.body)
    }

    private fun sendOnce(
        httpClient: OkHttpClient,
        method: String,
        targetUrl: String,
        body: String,
        formParams: List<Pair<String, String>>?,
        contentType: String?,
        extraHeaders: Map<String, String> = emptyMap(),
        forceCloseConnection: Boolean
    ): SignedResponse {
        val extra = linkedMapOf<String, String>()
        extraHeaders.forEach { (k, v) ->
            val cleanVal = v.trim()
            if (cleanVal.isNotBlank()) extra[k.lowercase(Locale.ROOT)] = cleanVal
        }
        if (contentType != null && formParams == null) {
            extra["content-type"] = contentType
        }
        if (forceCloseConnection) {
            extra["connection"] = "close"
        }
        val headers = buildSignedHeaders(method, targetUrl, body, extra)
        val reqBuilder = Request.Builder().url(targetUrl)
        headers.forEach { (k, v) -> reqBuilder.header(k, v) }
        if (method == "POST") {
            if (formParams != null) {
                val formBody = FormBody.Builder().apply {
                    formParams.forEach { (k, v) -> add(k, v) }
                }.build()
                reqBuilder.post(formBody)
            } else {
                val mediaType = (contentType ?: "application/x-www-form-urlencoded; charset=UTF-8").toMediaType()
                reqBuilder.post(body.toRequestBody(mediaType))
            }
        } else {
            reqBuilder.get()
        }
        return try {
            httpClient.newCall(reqBuilder.build()).execute().use { resp ->
                val serverTime = (resp.header("x-st") ?: resp.header("X-St"))?.trim()?.toLongOrNull()
                if (serverTime != null && serverTime > 1_000_000_000L) {
                    clockOffsetSec = serverTime - (System.currentTimeMillis() / 1000L)
                }
                SignedResponse(resp.code, resp.body?.string().orEmpty())
            }
        } catch (e: IOException) {
            SignedResponse(0, "", e)
        }
    }

    private fun executePlainGet(
        url: String,
        headers: Map<String, String>
    ): SignedResponse {
        val reqHeaders = sanitizeMediaHeaders(headers).toMutableMap()
        reqHeaders["Cache-Control"] = "no-cache"

        fun sendPlain(httpClient: OkHttpClient, forceClose: Boolean): SignedResponse {
            val reqBuilder = Request.Builder().url(url).get()
            reqHeaders.forEach { (k, v) -> reqBuilder.header(k, v) }
            if (forceClose) reqBuilder.header("Connection", "close")
            return try {
                httpClient.newCall(reqBuilder.build()).execute().use { resp ->
                    SignedResponse(resp.code, resp.body?.string().orEmpty())
                }
            } catch (e: IOException) {
                SignedResponse(0, "", e)
            }
        }

        var resp = sendPlain(client, forceClose = false)
        if ((resp.error != null || resp.code in TRANSPORT_FALLBACK_CODES || resp.body.isBlank()) &&
            http11Client !== client
        ) {
            val fb = sendPlain(http11Client, forceClose = true)
            if ((fb.error == null && fb.code in 200..299 && fb.body.isNotBlank()) ||
                (resp.error != null && fb.error == null) ||
                (resp.code == 0 && fb.code != 0)
            ) {
                resp = fb
            }
        }
        return resp
    }

    private suspend fun executeSignedRequest(
        method: String,
        url: String,
        body: String = "",
        formParams: List<Pair<String, String>>? = null,
        contentType: String? = null,
        extraHeaders: Map<String, String> = emptyMap()
    ): SignedResponse {
        val parsedInitial = url.toHttpUrlOrNull()
        val hostKey = parsedInitial?.host?.lowercase(Locale.ROOT).orEmpty().ifBlank { "default" }
        val semaphore = hostSemaphores.computeIfAbsent(hostKey) { Semaphore(PER_HOST_CONCURRENCY) }

        return semaphore.withPermit {
            val candidates = buildList {
                add(url)
                val altHost = parsedInitial?.host?.lowercase(Locale.ROOT)?.let { HOST_ALTERNATES[it] }
                if (parsedInitial != null && !altHost.isNullOrBlank()) {
                    add(parsedInitial.newBuilder().host(altHost).build().toString())
                }
            }.distinct()

            var lastResponse = SignedResponse(0, "")
            for (targetUrl in candidates) {
                val targetHost = targetUrl.toHttpUrlOrNull()?.host?.lowercase(Locale.ROOT) ?: hostKey
                for (attempt in 0 until MAX_REQUEST_ATTEMPTS) {
                    paceHost(targetHost)
                    val forceClose = attempt > 0
                    val activeClient = if (attempt == 1 && http11Client !== client) http11Client else client

                    var resp = sendOnce(
                        httpClient = activeClient,
                        method = method,
                        targetUrl = targetUrl,
                        body = body,
                        formParams = formParams,
                        contentType = contentType,
                        extraHeaders = extraHeaders,
                        forceCloseConnection = forceClose
                    )

                    val needsTransportFallback = attempt == 0 &&
                        http11Client !== client &&
                        (resp.error != null ||
                            resp.code in TRANSPORT_FALLBACK_CODES ||
                            (resp.code in 200..299 && (resp.body.isBlank() || isHtmlChallengeOrError(resp.body))))

                    if (needsTransportFallback) {
                        val fallbackResp = sendOnce(
                            httpClient = http11Client,
                            method = method,
                            targetUrl = targetUrl,
                            body = body,
                            formParams = formParams,
                            contentType = contentType,
                            extraHeaders = extraHeaders,
                            forceCloseConnection = true
                        )
                        if (isUsableResponse(fallbackResp) ||
                            (resp.error != null && fallbackResp.error == null) ||
                            (resp.code == 0 && fallbackResp.code != 0)
                        ) {
                            resp = fallbackResp
                        }
                    }

                    lastResponse = resp
                    if (isUsableResponse(resp)) {
                        return@withPermit resp
                    }
                    if (isCloudflareIpBan(resp.code, resp.body)) {
                        return@withPermit resp
                    }

                    val retryable = resp.error != null ||
                        resp.code in RETRYABLE_HTTP_CODES ||
                        (resp.code in 200..299 && (resp.body.isBlank() || isHtmlChallengeOrError(resp.body)))
                    if (!retryable) {
                        break
                    }
                    if (attempt < MAX_REQUEST_ATTEMPTS - 1 && retryBaseDelayMs > 0L) {
                        val backoffMs = if (attempt == 0) retryBaseDelayMs else (retryBaseDelayMs * 24L) / 10L
                        delay(backoffMs)
                    }
                }
            }
            lastResponse
        }
    }

    private fun getCachedList(cacheKey: String): List<InatParsedEntry>? {
        val now = System.currentTimeMillis()
        synchronized(listCacheLock) {
            val cached = listCache[cacheKey] ?: return null
            if (now - cached.fetchedAtMs < LIST_CACHE_TTL_MS) {
                return cached.entries
            }
            listCache.remove(cacheKey)
            return null
        }
    }

    private fun putCachedList(cacheKey: String, entries: List<InatParsedEntry>) {
        if (entries.isEmpty()) return
        val now = System.currentTimeMillis()
        synchronized(listCacheLock) {
            listCache[cacheKey] = CachedList(now, entries)
            while (listCache.size > MAX_LIST_CACHE_ENTRIES) {
                val eldestKey = listCache.entries.firstOrNull()?.key ?: break
                listCache.remove(eldestKey)
            }
        }
    }

    private suspend fun fetchRawJsonArray(url: String): List<InatParsedEntry> {
        val resp = executeSignedRequest(method = "GET", url = url)
        if (!isUsableResponse(resp)) {
            throw Exception(buildHttpErrorMessage(resp.code, resp.body))
        }
        val decrypted = runCatching { decodeRawOrDoubleLayer(resp.body, STATIC_RAW_KEY) }
            .getOrElse {
                throw Exception("InatBox yanıtı çözülemedi (Cloudflare koruması veya geçici sunucu hatası). Tekrar deneyin.")
            }
        return parseEntriesFromJson(decrypted)
    }

    private suspend fun fetchSignedJsonArray(url: String, dataType: String = ""): List<InatParsedEntry> {
        val mode = dataType.trim().lowercase(Locale.ROOT)
        val cacheKey = "$url|$mode"
        getCachedList(cacheKey)?.let { return it }

        val entries = if (mode == "raw_mode") {
            fetchRawJsonArray(url)
        } else {
            val aesKey = randomAlphanumeric(16)
            val body = "1=$aesKey&0=$aesKey"
            val resp = executeSignedRequest(
                method = "POST",
                url = url,
                body = body,
                formParams = listOf("1" to aesKey, "0" to aesKey),
                contentType = "application/x-www-form-urlencoded; charset=UTF-8"
            )
            if (resp.code == 405) {
                fetchRawJsonArray(url)
            } else if (!isUsableResponse(resp)) {
                throw Exception(buildHttpErrorMessage(resp.code, resp.body))
            } else {
                val decrypted = runCatching { decodeDoubleLayer(resp.body, aesKey) }
                    .recoverCatching { decodeRawOrDoubleLayer(resp.body, STATIC_RAW_KEY) }
                    .getOrNull()
                if (decrypted != null) {
                    parseEntriesFromJson(decrypted)
                } else {
                    // Single fallback attempt via raw_mode GET in case endpoint serves static-key payload
                    runCatching { fetchRawJsonArray(url) }.getOrElse {
                        throw Exception("InatBox yanıtı çözülemedi (Cloudflare koruması veya geçici sunucu hatası). Tekrar deneyin.")
                    }
                }
            }
        }

        if (entries.isNotEmpty()) {
            putCachedList(cacheKey, entries)
        }
        return entries
    }

    private suspend fun getFeedEntriesResult(baseUrl: String, feed: InatFeedDef): Result<List<InatParsedEntry>> {
        val cleanBase = baseUrl.trimEnd('/').ifBlank { DEFAULT_BASE_URL }
        val feedUrl = "$cleanBase${feed.path}"
        return runCatching { fetchSignedJsonArray(feedUrl) }
    }

    private suspend fun getFeedEntries(baseUrl: String, feed: InatFeedDef): List<InatParsedEntry> {
        return getFeedEntriesResult(baseUrl, feed).getOrDefault(emptyList())
    }

    private fun encodeDescriptor(prefix: String, obj: Any): String {
        val json = gson.toJson(obj)
        val b64 = encodeBase64(json.toByteArray(Charsets.UTF_8), urlSafe = true)
        return "$prefix$b64"
    }

    private inline fun <reified T> decodeDescriptor(url: String, prefix: String): T? {
        if (!url.startsWith(prefix)) return null
        return runCatching {
            val b64 = url.removePrefix(prefix)
            val json = String(decodeBase64(b64), Charsets.UTF_8)
            gson.fromJson(json, T::class.java)
        }.getOrNull()
    }

    private fun entryToContentItem(
        entry: InatParsedEntry,
        categoryLabel: String,
        baseUrl: String,
        providerName: String
    ): ContentItem {
        val descriptor = InatItemDescriptor(
            title = entry.cleanTitle,
            url = entry.url,
            type = entry.type,
            posterUrl = entry.posterUrl,
            description = entry.description,
            category = categoryLabel,
            headers = entry.headers,
            reg = entry.reg,
            baseUrl = baseUrl,
            dataType = entry.dataType
        )
        return ContentItem(
            title = entry.cleanTitle,
            posterUrl = entry.posterUrl,
            detailUrl = encodeDescriptor(ITEM_PREFIX, descriptor),
            category = categoryLabel,
            providerName = providerName
        )
    }

    suspend fun fetchCatalog(
        baseUrl: String,
        providerName: String = "InatBox"
    ): Result<List<ContentItem>> = withContext(Dispatchers.IO) {
        try {
            val cleanBase = baseUrl.trimEnd('/').ifBlank { DEFAULT_BASE_URL }
            val feedResults = coroutineScope {
                FEEDS.map { feed ->
                    async {
                        feed to getFeedEntriesResult(cleanBase, feed)
                    }
                }.awaitAll()
            }
            val allItems = feedResults.flatMap { (feed, res) ->
                res.getOrDefault(emptyList())
                    .take(60)
                    .map { entryToContentItem(it, feed.label, cleanBase, providerName) }
            }
            if (allItems.isEmpty()) {
                val firstError = feedResults.firstNotNullOfOrNull { it.second.exceptionOrNull() }
                Result.failure(
                    firstError ?: Exception("InatBox kataloğu yüklenemedi. Alan adını kontrol edin ($cleanBase).")
                )
            } else {
                Result.success(allItems.distinctBy { "${it.category}|${it.title.lowercase(Locale.ROOT)}" })
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun search(
        baseUrl: String,
        query: String,
        providerName: String = "InatBox"
    ): Result<List<ContentItem>> = withContext(Dispatchers.IO) {
        try {
            val cleanBase = baseUrl.trimEnd('/').ifBlank { DEFAULT_BASE_URL }
            val normQuery = normalizeForSearch(query)
            if (normQuery.isBlank()) return@withContext Result.success(emptyList())
            val queryTokens = normQuery.split(' ').filter { it.length >= 2 }

            val matched = coroutineScope {
                FEEDS.map { feed ->
                    async {
                        val entries = getFeedEntries(cleanBase, feed)
                        entries.mapNotNull { entry ->
                            val normTitle = normalizeForSearch(entry.cleanTitle)
                            val score = scoreMatch(normTitle, normQuery, queryTokens)
                            if (score > 0) {
                                score to entryToContentItem(entry, feed.label, cleanBase, providerName)
                            } else {
                                null
                            }
                        }
                    }
                }.awaitAll().flatten()
            }

            val sorted = matched
                .sortedByDescending { it.first }
                .map { it.second }
                .distinctBy { "${it.title.lowercase(Locale.ROOT)}|${it.category}" }
                .take(25)
            Result.success(sorted)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun fetchContentDetail(detailUrl: String): Result<ContentDetail> = withContext(Dispatchers.IO) {
        try {
            val item = decodeDescriptor<InatItemDescriptor>(detailUrl, ITEM_PREFIX)
                ?: return@withContext Result.failure(Exception("Geçersiz InatBox içerik adresi."))

            val isContainer = item.type.equals("dizi_mode", ignoreCase = true) ||
                item.type.equals("sezon_mode", ignoreCase = true) ||
                item.type.equals("sezonlar", ignoreCase = true) ||
                item.type.equals("dizi", ignoreCase = true) ||
                item.url.endsWith(".php", ignoreCase = true)

            if (!isContainer) {
                val variant = InatStreamVariant(
                    label = "Varsayılan",
                    chUrl = item.url,
                    chType = item.type,
                    chHeaders = item.headers,
                    chReg = item.reg,
                    baseUrl = item.baseUrl
                )
                val epUrl = encodeDescriptor(
                    EPISODE_PREFIX,
                    InatEpisodeDescriptor(title = item.title, variants = listOf(variant))
                )
                return@withContext Result.success(
                    ContentDetail(
                        title = item.title,
                        description = item.description,
                        posterUrl = item.posterUrl,
                        backdropUrl = item.posterUrl,
                        category = item.category.ifBlank { "InatBox" },
                        isSeries = false,
                        episodes = listOf(Episode(title = "Hemen İzle", url = epUrl, thumbnailUrl = item.posterUrl))
                    )
                )
            }

            val containerUrl = rewriteOriginIfInatHost(item.url, item.baseUrl)
            val firstLevel = fetchSignedJsonArray(containerUrl, item.dataType)
            if (firstLevel.isEmpty()) {
                return@withContext Result.failure(Exception("InatBox içerik bölümleri bulunamadı."))
            }

            // Check if firstLevel contains seasons/sub-containers or directly playable episodes/streams
            val seasonContainers = firstLevel.filter {
                it.isContainer ||
                    it.type.equals("sezonlar", ignoreCase = true) ||
                    it.url.endsWith(".php", ignoreCase = true)
            }
            if (seasonContainers.isEmpty()) {
                val episodes = buildEpisodesFromFlatEntries(firstLevel, item.baseUrl, item.title)
                val isSeries = episodes.size > 1 || episodes.any { it.episodeCode.isNotBlank() }
                return@withContext Result.success(
                    ContentDetail(
                        title = item.title,
                        description = item.description,
                        posterUrl = item.posterUrl,
                        backdropUrl = item.posterUrl,
                        category = item.category.ifBlank { "InatBox" },
                        isSeries = isSeries,
                        episodes = episodes
                    )
                )
            }

            // Fetch all season lists in parallel (preserving TR Dublaj / TR Altyazılı variants per episode!)
            data class SeasonBucket(
                val seasonNum: Int,
                val variantLabel: String,
                val entriesResult: Result<List<InatParsedEntry>>
            )

            val seasonBuckets = coroutineScope {
                seasonContainers.mapIndexed { idx, season ->
                    async {
                        val sUrl = rewriteOriginIfInatHost(season.url, item.baseUrl)
                        val sNum = extractSeasonNumber(season.name) ?: (idx + 1)
                        val variantLabel = detectVariantLabel(season.name)
                        val epsResult = runCatching { fetchSignedJsonArray(sUrl, season.dataType) }
                        SeasonBucket(sNum, variantLabel, epsResult)
                    }
                }.awaitAll()
            }

            if (seasonBuckets.all { it.entriesResult.isFailure }) {
                val firstError = seasonBuckets.firstNotNullOfOrNull { it.entriesResult.exceptionOrNull() }
                return@withContext Result.failure(
                    firstError ?: Exception("InatBox sezon bölümleri yüklenemedi.")
                )
            }

            data class GroupedEpisodeKey(val season: Int, val episode: Int)
            val grouped = linkedMapOf<GroupedEpisodeKey, MutableList<Pair<String, InatParsedEntry>>>()

            for (bucket in seasonBuckets) {
                val entries = bucket.entriesResult.getOrDefault(emptyList())
                entries.forEachIndexed { epIdx, entry ->
                    val parsedCode = parseEpisodeNumbers(entry.name, bucket.seasonNum, epIdx + 1)
                    val key = GroupedEpisodeKey(parsedCode.first, parsedCode.second)
                    grouped.getOrPut(key) { mutableListOf() }.add(bucket.variantLabel to entry)
                }
            }

            val episodes = grouped.entries
                .sortedWith(compareBy<Map.Entry<GroupedEpisodeKey, *>> { it.key.season }.thenBy { it.key.episode })
                .map { (key, variantPairs) ->
                    val code = "S${key.season} B${key.episode}"
                    val primaryEntry = variantPairs.first().second
                    val variants = variantPairs.map { (langLabel, entry) ->
                        InatStreamVariant(
                            label = langLabel,
                            chUrl = entry.url,
                            chType = entry.type,
                            chHeaders = entry.headers,
                            chReg = entry.reg,
                            baseUrl = item.baseUrl
                        )
                    }.distinctBy { "${it.label}|${it.chUrl}" }

                    val epUrl = encodeDescriptor(
                        EPISODE_PREFIX,
                        InatEpisodeDescriptor(
                            title = "${key.season}. Sezon ${key.episode}. Bölüm",
                            episodeCode = code,
                            variants = variants
                        )
                    )
                    Episode(
                        title = "${key.season}. Sezon ${key.episode}. Bölüm",
                        url = epUrl,
                        episodeCode = code,
                        thumbnailUrl = primaryEntry.posterUrl.ifBlank { item.posterUrl }
                    )
                }

            if (episodes.isEmpty()) {
                val firstError = seasonBuckets.firstNotNullOfOrNull { it.entriesResult.exceptionOrNull() }
                return@withContext Result.failure(
                    firstError ?: Exception("InatBox içerik bölümleri bulunamadı.")
                )
            }

            Result.success(
                ContentDetail(
                    title = item.title,
                    description = item.description,
                    posterUrl = item.posterUrl,
                    backdropUrl = item.posterUrl,
                    category = item.category.ifBlank { "InatBox" },
                    isSeries = episodes.size > 1 || episodes.any { it.episodeCode.isNotBlank() },
                    episodes = episodes
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun buildEpisodesFromFlatEntries(
        entries: List<InatParsedEntry>,
        baseUrl: String,
        fallbackTitle: String
    ): List<Episode> {
        return entries.mapIndexed { idx, entry ->
            val parsed = parseEpisodeNumbers(entry.name, 1, idx + 1)
            val hasCode = EPISODE_NUMBER_REGEX.containsMatchIn(entry.name)
            val code = if (hasCode) "S${parsed.first} B${parsed.second}" else ""
            val label = detectVariantLabel(entry.name)
            val variant = InatStreamVariant(
                label = label,
                chUrl = entry.url,
                chType = entry.type,
                chHeaders = entry.headers,
                chReg = entry.reg,
                baseUrl = baseUrl
            )
            val epUrl = encodeDescriptor(
                EPISODE_PREFIX,
                InatEpisodeDescriptor(
                    title = entry.cleanTitle.ifBlank { fallbackTitle },
                    episodeCode = code,
                    variants = listOf(variant)
                )
            )
            Episode(
                title = entry.cleanTitle.ifBlank { fallbackTitle },
                url = epUrl,
                episodeCode = code,
                thumbnailUrl = entry.posterUrl
            )
        }
    }

    suspend fun extractStream(inatUrl: String): Result<ExtractedStream> = withContext(Dispatchers.IO) {
        try {
            if (inatUrl.startsWith(VARIANT_PREFIX)) {
                val variant = decodeDescriptor<InatStreamVariant>(inatUrl, VARIANT_PREFIX)
                    ?: return@withContext Result.failure(Exception("Geçersiz InatBox kaynak adresi."))
                return@withContext resolveVariant(variant, allSourceOptions = emptyList(), activeId = null)
            }

            if (inatUrl.startsWith(ITEM_PREFIX)) {
                val detail = fetchContentDetail(inatUrl).getOrElse { return@withContext Result.failure(it) }
                val firstEp = detail.episodes.firstOrNull()
                    ?: return@withContext Result.failure(Exception("InatBox oynatılabilir bölüm bulunamadı."))
                return@withContext extractStream(firstEp.url)
            }

            val episode = decodeDescriptor<InatEpisodeDescriptor>(inatUrl, EPISODE_PREFIX)
                ?: return@withContext Result.failure(Exception("Geçersiz InatBox bölüm adresi."))

            val variants = episode.variants
            if (variants.isEmpty()) {
                return@withContext Result.failure(Exception("NO_VIDEO_AVAILABLE: InatBox bu içerik için yayın kaynağı döndürmedi."))
            }

            val sourceOptions = variants.mapIndexed { idx, v ->
                val vUrl = encodeDescriptor(VARIANT_PREFIX, v)
                StreamSourceOption(
                    id = "inatbox_${idx}_${v.chUrl.hashCode()}",
                    label = v.label,
                    languageLabel = v.label,
                    embedUrl = vUrl,
                    referer = v.chUrl.takeIf { it.startsWith("http") },
                    providerName = "InatBox",
                    isEpisodePage = false
                )
            }

            // Try each variant in order until one resolves cleanly
            var lastError: Throwable? = null
            for ((idx, variant) in variants.withIndex()) {
                val res = resolveVariant(
                    variant = variant,
                    allSourceOptions = sourceOptions,
                    activeId = sourceOptions[idx].id
                )
                if (res.isSuccess) {
                    return@withContext res
                }
                lastError = res.exceptionOrNull()
            }
            Result.failure(lastError ?: Exception("InatBox video akışı çözülemedi."))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private suspend fun resolveVariant(
        variant: InatStreamVariant,
        allSourceOptions: List<StreamSourceOption>,
        activeId: String?
    ): Result<ExtractedStream> {
        val rawType = variant.chType.trim().lowercase(Locale.ROOT)
            .replace(Regex("""_[us]_mode$"""), "_mode")
        val chUrl = variant.chUrl.trim()
        if (chUrl.isBlank()) {
            return Result.failure(Exception("InatBox akış adresi boş."))
        }

        // 1. VK Video (nok5_mode — used in MUBI, Yerli Filmler, and many InatTV entries)
        if (rawType == "nok5_mode" || (!chUrl.startsWith("http", ignoreCase = true) && chUrl.contains("video="))) {
            return resolveVkNok5(variant, allSourceOptions, activeId)
        }

        // 2. Direct stream (live_url_mode)
        if (rawType == "live_url_mode") {
            val cleanHeaders = sanitizeMediaHeaders(variant.chHeaders)
            return Result.success(
                ExtractedStream(
                    streamUrl = chUrl,
                    headers = cleanHeaders,
                    referer = cleanHeaders["Referer"] ?: chUrl,
                    userAgent = cleanHeaders["User-Agent"] ?: BROWSER_USER_AGENT,
                    isDirectStream = true,
                    sourceOptions = allSourceOptions,
                    activeSourceId = activeId
                )
            )
        }

        // 3. Web/link mode (unwrap /yt.php and /web.php redirects)
        if (rawType == "web_mode" || rawType == "link_mode") {
            val targetUrl = resolveWebTarget(chUrl)
            val cleanHeaders = sanitizeMediaHeaders(variant.chHeaders)
            return Result.success(
                ExtractedStream(
                    streamUrl = targetUrl,
                    headers = cleanHeaders,
                    referer = cleanHeaders["Referer"] ?: targetUrl,
                    userAgent = cleanHeaders["User-Agent"] ?: BROWSER_USER_AGENT,
                    isDirectStream = isDirectMediaUrl(targetUrl),
                    sourceOptions = allSourceOptions,
                    activeSourceId = activeId
                )
            )
        }

        // 4. SSprDrm_event (signed JSON endpoint + regex capture)
        if (rawType == "ssprdrm_event") {
            val resolverUrl = rewriteOriginIfInatHost(chUrl, variant.baseUrl)
            val resp = executeSignedRequest(
                method = "GET",
                url = resolverUrl,
                extraHeaders = variant.chHeaders + mapOf(
                    "content-type" to "application/json",
                    "accept" to "application/json"
                )
            )
            if (!isUsableResponse(resp)) {
                return Result.failure(Exception(buildHttpErrorMessage(resp.code, resp.body)))
            }
            val captured = captureTarget(resp.body, variant.chReg["Regex1"])
                ?: return Result.failure(Exception("InatBox etkinlik akışı çözülemedi."))
            val cleanHeaders = sanitizeMediaHeaders(variant.chHeaders)
            return Result.success(
                ExtractedStream(
                    streamUrl = captured,
                    headers = cleanHeaders,
                    referer = cleanHeaders["Referer"] ?: resolverUrl,
                    userAgent = cleanHeaders["User-Agent"] ?: BROWSER_USER_AGENT,
                    isDirectStream = true,
                    sourceOptions = allSourceOptions,
                    activeSourceId = activeId
                )
            )
        }

        // 5. HTML regex extraction modes (tekli_regex_mode, tekli_regex_no_sh_mode, tekli_regex_replace_mode)
        // These point to third-party embed pages (e.g., dzen.ru/embed/...) that return HTML — NOT signed InatBox AES!
        if (rawType == "tekli_regex_mode" ||
            rawType == "tekli_regex_no_sh_mode" ||
            rawType == "tekli_regex_replace_mode"
        ) {
            val cleanHeaders = sanitizeMediaHeaders(variant.chHeaders)
            val resp = executePlainGet(url = chUrl, headers = variant.chHeaders)
            val replacePair = if (rawType == "tekli_regex_replace_mode") {
                variant.chReg["Regex2"].orEmpty() to variant.chReg["Regex3"].orEmpty()
            } else {
                null
            }
            val captured = if (resp.error == null && resp.code in 200..299 && resp.body.isNotBlank()) {
                captureTarget(resp.body, variant.chReg["Regex1"], replacePair)
            } else {
                null
            }
            if (!captured.isNullOrBlank() &&
                (captured.startsWith("http://", ignoreCase = true) || captured.startsWith("https://", ignoreCase = true))
            ) {
                return Result.success(
                    ExtractedStream(
                        streamUrl = captured,
                        headers = cleanHeaders,
                        referer = cleanHeaders["Referer"] ?: chUrl,
                        userAgent = cleanHeaders["User-Agent"] ?: BROWSER_USER_AGENT,
                        isDirectStream = true,
                        sourceOptions = allSourceOptions,
                        activeSourceId = activeId
                    )
                )
            }
            // Fallback to embed extraction / WebView sniffer if regex didn't match (matching InatClient.resolve)
            return Result.success(
                ExtractedStream(
                    streamUrl = chUrl,
                    headers = cleanHeaders,
                    referer = cleanHeaders["Referer"] ?: chUrl,
                    userAgent = cleanHeaders["User-Agent"] ?: BROWSER_USER_AGENT,
                    isDirectStream = false,
                    sourceOptions = allSourceOptions,
                    activeSourceId = activeId
                )
            )
        }

        // 6. Signed encrypted resolver endpoints (tekli_regex_lb_sh_3_mode, regex_lb*, or fallback with Regex1)
        if (rawType.contains("regex_lb") || variant.chReg.containsKey("Regex1")) {
            val resolverUrl = rewriteOriginIfInatHost(chUrl, variant.baseUrl)
            val resp = executeSignedRequest(
                method = "GET",
                url = resolverUrl,
                extraHeaders = variant.chHeaders
            )
            if (resp.error != null || resp.code !in 200..299 || resp.body.isBlank()) {
                return Result.failure(Exception(buildHttpErrorMessage(resp.code, resp.body)))
            }
            val resolvedObj = decodeResolverPayload(resp.body, variant.chReg)
            if (resolvedObj != null) {
                val finalUrl = firstString(resolvedObj, "chUrl", "url", "streamUrl", "link")
                if (finalUrl.isNotBlank()) {
                    val extraPlayHeaders = parseHeadersField(
                        firstElement(resolvedObj, "playHeaders", "headers", "chHeaders")
                    )
                    val mergedHeaders = sanitizeMediaHeaders(variant.chHeaders + extraPlayHeaders)
                    val resolvedType = firstString(resolvedObj, "chType", "type", "mode")
                    val isEmbed = resolvedType.equals("web_mode", ignoreCase = true) ||
                        finalUrl.contains("/embed/", ignoreCase = true) ||
                        finalUrl.contains("player.php", ignoreCase = true)
                    return Result.success(
                        ExtractedStream(
                            streamUrl = finalUrl,
                            headers = mergedHeaders,
                            referer = mergedHeaders["Referer"] ?: resolverUrl,
                            userAgent = mergedHeaders["User-Agent"] ?: BROWSER_USER_AGENT,
                            isDirectStream = !isEmbed,
                            sourceOptions = allSourceOptions,
                            activeSourceId = activeId
                        )
                    )
                }
            }
            // Match InatClient.resolve fallback: try as embed if resolver returned non-AES payload
            val cleanHeaders = sanitizeMediaHeaders(variant.chHeaders)
            return Result.success(
                ExtractedStream(
                    streamUrl = chUrl,
                    headers = cleanHeaders,
                    referer = cleanHeaders["Referer"] ?: chUrl,
                    userAgent = cleanHeaders["User-Agent"] ?: BROWSER_USER_AGENT,
                    isDirectStream = false,
                    sourceOptions = allSourceOptions,
                    activeSourceId = activeId
                )
            )
        }

        // 7. Direct media URL without explicit mode
        if (isDirectMediaUrl(chUrl)) {
            val cleanHeaders = sanitizeMediaHeaders(variant.chHeaders)
            return Result.success(
                ExtractedStream(
                    streamUrl = chUrl,
                    headers = cleanHeaders,
                    referer = cleanHeaders["Referer"] ?: chUrl,
                    userAgent = cleanHeaders["User-Agent"] ?: BROWSER_USER_AGENT,
                    isDirectStream = true,
                    sourceOptions = allSourceOptions,
                    activeSourceId = activeId
                )
            )
        }

        // 8. Web/embed mode -> let SiteProviderScraper.extractFromEmbedUrl or BackgroundStreamSniffer resolve it
        val cleanHeaders = sanitizeMediaHeaders(variant.chHeaders)
        return Result.success(
            ExtractedStream(
                streamUrl = chUrl,
                headers = cleanHeaders,
                referer = cleanHeaders["Referer"] ?: chUrl,
                userAgent = cleanHeaders["User-Agent"] ?: BROWSER_USER_AGENT,
                isDirectStream = false,
                sourceOptions = allSourceOptions,
                activeSourceId = activeId
            )
        )
    }

    private fun resolveVkNok5(
        variant: InatStreamVariant,
        allSourceOptions: List<StreamSourceOption>,
        activeId: String?
    ): Result<ExtractedStream> {
        val endpoints = listOf("https://vkvideo.ru/al_video.php", "https://vk.com/al_video.php")
        val mediaType = "application/x-www-form-urlencoded; charset=UTF-8".toMediaType()
        val reqHeaders = sanitizeMediaHeaders(variant.chHeaders).toMutableMap()
        val ua = reqHeaders["User-Agent"] ?: BROWSER_USER_AGENT
        val referer = reqHeaders["Referer"] ?: "https://vk.com/"

        for (endpoint in endpoints) {
            val responseText = runCatching {
                val req = Request.Builder()
                    .url(endpoint)
                    .header("User-Agent", ua)
                    .header("Referer", referer)
                    .header("X-Requested-With", "XMLHttpRequest")
                    .post(variant.chUrl.toRequestBody(mediaType))
                    .build()
                client.newCall(req).execute().use { resp ->
                    if (resp.isSuccessful) resp.body?.string().orEmpty() else ""
                }
            }.getOrDefault("")

            if (responseText.isBlank()) continue

            val hlsMatch = VK_HLS_REGEX.find(responseText)?.groupValues?.getOrNull(1)
                ?.replace("\\/", "/")
                ?.takeIf { it.startsWith("http", ignoreCase = true) }

            val bestMp4 = VK_MP4_REGEX.findAll(responseText)
                .mapNotNull { m ->
                    val q = m.groupValues[1].toIntOrNull() ?: 0
                    val u = m.groupValues[2].replace("\\/", "/")
                    if (u.startsWith("http", ignoreCase = true)) q to u else null
                }
                .maxByOrNull { it.first }
                ?.second

            val streamUrl = hlsMatch ?: bestMp4
            if (!streamUrl.isNullOrBlank()) {
                return Result.success(
                    ExtractedStream(
                        streamUrl = streamUrl,
                        headers = mapOf("User-Agent" to ua, "Referer" to referer),
                        referer = referer,
                        userAgent = ua,
                        isDirectStream = true,
                        sourceOptions = allSourceOptions,
                        activeSourceId = activeId
                    )
                )
            }
        }
        return Result.failure(Exception("InatBox VK video akışı çözülemedi."))
    }

    private fun isDirectMediaUrl(url: String): Boolean {
        val lower = url.lowercase(Locale.ROOT)
        return lower.contains(".m3u8") ||
            lower.contains(".mp4") ||
            lower.contains("/hls/") ||
            lower.contains("master.txt")
    }

    private fun extractSeasonNumber(name: String): Int? {
        val m = SEASON_NUMBER_REGEX.find(name) ?: return null
        return m.groupValues.drop(1).firstOrNull { it.isNotBlank() }?.toIntOrNull()
    }

    private fun parseEpisodeNumbers(name: String, fallbackSeason: Int, fallbackEpisode: Int): Pair<Int, Int> {
        val m = EPISODE_NUMBER_REGEX.find(name) ?: return fallbackSeason to fallbackEpisode
        val g1 = m.groupValues[1].toIntOrNull()
        val g2 = m.groupValues[2].toIntOrNull()
        if (g1 != null && g2 != null) return g1 to g2
        val g3 = m.groupValues[3].toIntOrNull()
        val g4 = m.groupValues[4].toIntOrNull()
        if (g3 != null && g4 != null) return g3 to g4
        val g5 = m.groupValues[5].toIntOrNull()
        if (g5 != null) return fallbackSeason to g5
        return fallbackSeason to fallbackEpisode
    }

    private fun detectVariantLabel(name: String): String {
        val lower = name.replace('İ', 'i').replace('I', 'i').lowercase(Locale.ROOT)
        return when {
            lower.contains("dublaj") || lower.contains("tr dub") -> "TR Dublaj"
            lower.contains("altyaz") || lower.contains("tr sub") -> "TR Altyazılı"
            lower.contains("orijinal") || lower.contains("ingilizce") -> "Orijinal"
            lower.contains("4k") || lower.contains("uhd") -> "4K UHD"
            else -> "Varsayılan"
        }
    }

    private fun normalizeForSearch(text: String): String {
        return text
            .replace('İ', 'i').replace('I', 'i').replace('ı', 'i')
            .replace('Ğ', 'g').replace('ğ', 'g')
            .replace('Ü', 'u').replace('ü', 'u')
            .replace('Ş', 's').replace('ş', 's')
            .replace('Ö', 'o').replace('ö', 'o')
            .replace('Ç', 'c').replace('ç', 'c')
            .lowercase(Locale.ROOT)
            .replace(Regex("""[^a-z0-9\s]"""), " ")
            .replace(Regex("""\s+"""), " ")
            .trim()
    }

    private fun scoreMatch(normTitle: String, normQuery: String, queryTokens: List<String>): Int {
        if (normTitle.isBlank()) return 0
        if (normTitle == normQuery) return 100
        if (normTitle.startsWith(normQuery)) return 85
        if (normTitle.contains(normQuery)) return 70
        if (queryTokens.isEmpty()) return 0
        val titleTokens = normTitle.split(' ').toSet()
        val hits = queryTokens.count { qt -> titleTokens.any { it == qt || it.startsWith(qt) } }
        return if (hits == queryTokens.size) 60 else if (queryTokens.size >= 3 && hits >= queryTokens.size - 1) 40 else 0
    }
}
