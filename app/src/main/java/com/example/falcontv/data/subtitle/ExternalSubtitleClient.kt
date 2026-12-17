package com.example.falcontv.data.subtitle

import android.net.Uri
import androidx.media3.common.MimeTypes
import com.example.falcontv.data.model.SubtitleTrack
import com.example.falcontv.data.scraper.ResilientDns
import com.example.falcontv.data.scraper.executeCancellable
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.ByteArrayInputStream
import java.io.File
import java.net.URLEncoder
import java.nio.ByteBuffer
import java.nio.charset.Charset
import java.nio.charset.CodingErrorAction
import java.security.MessageDigest
import java.util.Locale
import java.util.concurrent.TimeUnit
import java.util.zip.GZIPInputStream
import java.util.zip.ZipInputStream

enum class SubtitleSearchLanguage(
    val code3: String,
    val iso2: String,
    val displayName: String
) {
    TURKISH("tur", "tr", "Türkçe"),
    ENGLISH("eng", "en", "İngilizce"),
    GERMAN("ger", "de", "Almanca"),
    FRENCH("fre", "fr", "Fransızca"),
    SPANISH("spa", "es", "İspanyolca"),
    ARABIC("ara", "ar", "Arapça"),
    RUSSIAN("rus", "ru", "Rusça"),
    ITALIAN("ita", "it", "İtalyanca"),
    ALL("all", "und", "Tüm Diller");

    companion object {
        fun fromCode(code: String?): SubtitleSearchLanguage {
            val norm = code?.trim()?.lowercase(Locale.ROOT).orEmpty()
            return entries.firstOrNull {
                it.code3 == norm || it.iso2 == norm ||
                    (norm == "deu" && it == GERMAN) ||
                    (norm == "fra" && it == FRENCH)
            } ?: TURKISH
        }
    }
}

data class ExternalSubtitleResult(
    val id: String,
    val fileName: String,
    val languageName: String,
    val languageIso2: String,
    val downloadUrl: String,
    val downloadCount: Int = 0,
    val encoding: String = "",
    val format: String = "srt",
    val source: String = "OpenSubtitles"
)

data class SubtitleSearchContext(
    val query: String,
    val imdbId: String? = null,
    val isSeries: Boolean = false,
    val season: Int? = null,
    val episode: Int? = null
)

/**
 * Pure-Kotlin external subtitle search & download client.
 * - Searches OpenSubtitles.org REST API (no API key required) with automatic fallback to OpenSubtitles v3 addon.
 * - Downloads `.srt`, `.vtt`, `.gz`, or `.zip` subtitles, automatically decompresses them,
 *   converts legacy encodings (e.g. Turkish CP1254 / ISO-8859-9) to clean UTF-8, and caches locally for ExoPlayer.
 */
class ExternalSubtitleClient {

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .dns(ResilientDns)
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(25, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()
    }

    suspend fun search(
        query: String,
        language: SubtitleSearchLanguage = SubtitleSearchLanguage.TURKISH,
        imdbId: String? = null,
        season: Int? = null,
        episode: Int? = null
    ): Result<List<ExternalSubtitleResult>> = withContext(Dispatchers.IO) {
        val cleanQuery = query.trim()
        val cleanImdb = imdbId?.trim()?.takeIf { it.startsWith("tt", ignoreCase = true) }
        if (cleanQuery.isBlank() && cleanImdb.isNullOrBlank()) {
            return@withContext Result.failure(IllegalArgumentException("Arama yapmak için film veya dizi adı girin."))
        }

        val combined = LinkedHashMap<String, ExternalSubtitleResult>()
        var lastError: Throwable? = null

        // 1) OpenSubtitles.org REST API by IMDb ID (most accurate match)
        if (!cleanImdb.isNullOrBlank()) {
            val imdbSearchUrl = buildOpenSubtitlesRestSearchUrl(
                imdbId = cleanImdb,
                query = null,
                season = season,
                episode = episode,
                language = language
            )
            fetchOpenSubtitlesRest(imdbSearchUrl).onSuccess { list ->
                list.forEach { combined.putIfAbsent(it.downloadUrl, it) }
            }.onFailure { lastError = it }
        }

        // 2) OpenSubtitles.org REST API by text query (if no IMDb ID or IMDb query returned nothing)
        if (combined.isEmpty() && cleanQuery.isNotBlank()) {
            val querySearchUrl = buildOpenSubtitlesRestSearchUrl(
                imdbId = null,
                query = cleanQuery,
                season = season,
                episode = episode,
                language = language
            )
            fetchOpenSubtitlesRest(querySearchUrl).onSuccess { list ->
                list.forEach { combined.putIfAbsent(it.downloadUrl, it) }
            }.onFailure { lastError = it }
        }

        // 3) Fallback: OpenSubtitles v3 public catalog (already UTF-8 transcoded) when IMDb ID is known
        if (combined.isEmpty() && !cleanImdb.isNullOrBlank()) {
            fetchStremioOpenSubtitlesV3(
                imdbId = cleanImdb,
                season = season,
                episode = episode,
                language = language
            ).onSuccess { list ->
                list.forEach { combined.putIfAbsent(it.downloadUrl, it) }
            }.onFailure { if (lastError == null) lastError = it }
        }

        if (combined.isEmpty() && lastError != null) {
            return@withContext Result.failure(
                Exception("OpenSubtitles araması başarısız oldu: ${lastError.localizedMessage ?: "Bağlantı hatası"}")
            )
        }

        val sorted = combined.values
            .sortedByDescending { it.downloadCount }
            .take(30)
        Result.success(sorted)
    }

    suspend fun downloadAndCacheSubtitle(
        cacheDir: File,
        rawUrl: String,
        label: String,
        languageIso2: String = "tr",
        encodingHint: String = ""
    ): Result<SubtitleTrack> = withContext(Dispatchers.IO) {
        val normalizedUrl = normalizeExternalSubtitleUrl(rawUrl)
            ?: return@withContext Result.failure(IllegalArgumentException("Geçerli bir altyazı URL adresi girin."))

        val req = Request.Builder()
            .url(normalizedUrl)
            .header("User-Agent", OS_REST_USER_AGENT)
            .header("X-User-Agent", OS_REST_USER_AGENT)
            .header("Accept", "*/*")
            .build()

        runCatching {
            val rawBytes = client.executeCancellable(req).use { resp ->
                if (!resp.isSuccessful) {
                    throw IllegalStateException("Altyazı indirilemedi (HTTP ${resp.code}).")
                }
                val bytes = resp.body?.bytes()
                if (bytes == null || bytes.isEmpty()) {
                    throw IllegalStateException("İndirilen altyazı dosyası boş.")
                }
                bytes
            }
            cacheSubtitleBytes(
                cacheDir = cacheDir,
                rawBytes = rawBytes,
                sourceKey = normalizedUrl,
                label = label,
                languageIso2 = languageIso2,
                encodingHint = encodingHint
            )
        }
    }

    fun cacheSubtitleBytes(
        cacheDir: File,
        rawBytes: ByteArray,
        sourceKey: String,
        label: String,
        languageIso2: String = "tr",
        encodingHint: String = ""
    ): SubtitleTrack {
        val extractedBytes = extractCompressedSubtitleBytes(rawBytes)
        val decodedText = decodeSubtitleBytesToUtf8(
            bytes = extractedBytes,
            languageIso2 = languageIso2,
            encodingHint = encodingHint
        ).removePrefix("\uFEFF").trim()

        if (decodedText.isBlank()) {
            throw IllegalStateException("Altyazı dosyası okunamadı veya boş.")
        }
        val lowerHead = decodedText.take(200).lowercase(Locale.ROOT)
        if (lowerHead.startsWith("<!doctype") || lowerHead.startsWith("<html")) {
            throw IllegalStateException("Bu bağlantı doğrudan bir altyazı dosyası (.srt / .vtt) döndürmüyor.")
        }
        if (!decodedText.contains("-->")) {
            throw IllegalStateException("Geçerli SRT veya VTT altyazı zaman damgası bulunamadı.")
        }

        val isVtt = decodedText.startsWith("WEBVTT", ignoreCase = true)
        val ext = if (isVtt) "vtt" else "srt"
        val mimeType = if (isVtt) MimeTypes.TEXT_VTT else MimeTypes.APPLICATION_SUBRIP

        val subDir = File(cacheDir, "external_subtitles")
        if (!subDir.exists()) subDir.mkdirs()
        val existingFiles = subDir.listFiles()
        if (existingFiles != null && existingFiles.size > 40) {
            existingFiles.sortedBy { it.lastModified() }
                .take(existingFiles.size - 30)
                .forEach { runCatching { it.delete() } }
        }

        val hash = sha256Short("$sourceKey|$languageIso2|${decodedText.length}")
        val outFile = File(subDir, "ext_${hash}.$ext")
        outFile.writeText(decodedText, Charsets.UTF_8)

        val cleanLabel = label.trim().ifBlank {
            "${SubtitleSearchLanguage.fromCode(languageIso2).displayName} (Harici)"
        }
        return SubtitleTrack(
            url = Uri.fromFile(outFile).toString(),
            label = cleanLabel,
            language = languageIso2.ifBlank { "und" },
            mimeType = mimeType
        )
    }

    private suspend fun fetchOpenSubtitlesRest(url: String): Result<List<ExternalSubtitleResult>> = runCatching {
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", OS_REST_USER_AGENT)
            .header("X-User-Agent", OS_REST_USER_AGENT)
            .header("Accept", "application/json")
            .build()
        client.executeCancellable(req).use { resp ->
            if (!resp.isSuccessful) {
                throw IllegalStateException("HTTP ${resp.code}")
            }
            val body = resp.body?.string().orEmpty().trim()
            if (body.isBlank() || !body.startsWith("[")) {
                return@use emptyList()
            }
            parseOpenSubtitlesRestJson(body)
        }
    }

    private suspend fun fetchStremioOpenSubtitlesV3(
        imdbId: String,
        season: Int?,
        episode: Int?,
        language: SubtitleSearchLanguage
    ): Result<List<ExternalSubtitleResult>> = runCatching {
        val url = if (season != null && episode != null && season > 0 && episode > 0) {
            "https://opensubtitles-v3.strem.io/subtitles/series/$imdbId:$season:$episode.json"
        } else {
            "https://opensubtitles-v3.strem.io/subtitles/movie/$imdbId.json"
        }
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", "FalconTV/6.6 (Android)")
            .header("Accept", "application/json")
            .build()
        client.executeCancellable(req).use { resp ->
            if (!resp.isSuccessful) throw IllegalStateException("HTTP ${resp.code}")
            val body = resp.body?.string().orEmpty()
            val rootEl = JsonParser.parseString(body)
            if (!rootEl.isJsonObject) return@use emptyList()
            val arr = rootEl.asJsonObject.getAsJsonArray("subtitles") ?: return@use emptyList()
            val out = mutableListOf<ExternalSubtitleResult>()
            for (i in 0 until arr.size()) {
                val el = arr[i]
                if (!el.isJsonObject) continue
                val obj = el.asJsonObject
                val subLang3 = obj.optString("lang").trim().lowercase(Locale.ROOT)
                if (language != SubtitleSearchLanguage.ALL &&
                    subLang3 != language.code3 &&
                    !(language == SubtitleSearchLanguage.GERMAN && subLang3 == "deu") &&
                    !(language == SubtitleSearchLanguage.FRENCH && subLang3 == "fra")
                ) {
                    continue
                }
                val dlUrl = obj.optString("url").trim()
                if (!dlUrl.startsWith("http")) continue
                val mappedLang = SubtitleSearchLanguage.fromCode(subLang3)
                val id = obj.optString("id").ifBlank { "osv3_$i" }
                out.add(
                    ExternalSubtitleResult(
                        id = id,
                        fileName = "OpenSubtitles ${mappedLang.displayName} #${out.size + 1}.srt",
                        languageName = mappedLang.displayName,
                        languageIso2 = mappedLang.iso2,
                        downloadUrl = dlUrl,
                        downloadCount = 1_000 - i,
                        encoding = "UTF-8",
                        format = "srt",
                        source = "OpenSubtitles"
                    )
                )
            }
            out
        }
    }

    internal companion object {
        private const val OS_REST_USER_AGENT = "VLSub 0.11.1"

        /**
         * Builds an OpenSubtitles.org REST search URL.
         * The legacy REST API requires path parameters in strict alphabetical order:
         * `episode`, `imdbid`, `query`, `season`, `sublanguageid`.
         */
        fun buildOpenSubtitlesRestSearchUrl(
            imdbId: String?,
            query: String?,
            season: Int?,
            episode: Int?,
            language: SubtitleSearchLanguage
        ): String {
            val segments = mutableListOf<Pair<String, String>>()
            if (episode != null && episode > 0) {
                segments.add("episode" to episode.toString())
            }
            val imdbDigits = imdbId?.trim()?.removePrefix("tt")?.removePrefix("TT")
                ?.filter { it.isDigit() }
            if (!imdbDigits.isNullOrBlank()) {
                segments.add("imdbid" to imdbDigits.padStart(7, '0'))
            }
            val cleanedQuery = query?.trim()
                ?.replace(Regex("""[/\\?#&%]+"""), " ")
                ?.replace(Regex("""\s+"""), " ")
                ?.trim()
            if (!cleanedQuery.isNullOrBlank()) {
                val encoded = URLEncoder.encode(cleanedQuery.lowercase(Locale.ROOT), "UTF-8")
                    .replace("+", "%20")
                segments.add("query" to encoded)
            }
            if (season != null && season > 0) {
                segments.add("season" to season.toString())
            }
            if (language != SubtitleSearchLanguage.ALL) {
                segments.add("sublanguageid" to language.code3)
            }
            segments.sortBy { it.first }
            val path = segments.joinToString("/") { (k, v) -> "$k-$v" }
            return "https://rest.opensubtitles.org/search/$path"
        }

        private fun JsonObject.optString(key: String): String {
            val el = get(key) ?: return ""
            return if (el.isJsonPrimitive) el.asString else ""
        }

        fun parseOpenSubtitlesRestJson(jsonArrayText: String): List<ExternalSubtitleResult> {
            val parsedEl = JsonParser.parseString(jsonArrayText)
            if (!parsedEl.isJsonArray) return emptyList()
            val arr = parsedEl.asJsonArray
            val out = ArrayList<ExternalSubtitleResult>(arr.size())
            for (i in 0 until arr.size()) {
                val el = arr[i]
                if (!el.isJsonObject) continue
                val obj = el.asJsonObject
                val dlLink = obj.optString("SubDownloadLink").trim()
                if (!dlLink.startsWith("http")) continue
                val format = obj.optString("SubFormat").trim().lowercase(Locale.ROOT).ifBlank { "srt" }
                if (format != "srt" && format != "vtt" && format != "sub" && format != "ass") continue
                val fileName = obj.optString("SubFileName").trim()
                    .ifBlank { obj.optString("MovieReleaseName").trim() }
                    .ifBlank { "OpenSubtitles.$format" }
                val iso2 = obj.optString("ISO639").trim().lowercase(Locale.ROOT).ifBlank { "und" }
                val lang3 = obj.optString("SubLanguageID").trim().lowercase(Locale.ROOT)
                val mappedLang = SubtitleSearchLanguage.fromCode(lang3.ifBlank { iso2 })
                val langName = if (mappedLang != SubtitleSearchLanguage.TURKISH || lang3 == "tur" || iso2 == "tr") {
                    mappedLang.displayName
                } else {
                    obj.optString("LanguageName").trim().ifBlank { iso2.uppercase(Locale.ROOT) }
                }
                val downloads = obj.optString("SubDownloadsCnt").toIntOrNull() ?: 0
                val encoding = obj.optString("SubEncoding").trim()
                val id = obj.optString("IDSubtitleFile").ifBlank { "os_$i" }
                out.add(
                    ExternalSubtitleResult(
                        id = id,
                        fileName = fileName,
                        languageName = langName,
                        languageIso2 = iso2,
                        downloadUrl = dlLink,
                        downloadCount = downloads,
                        encoding = encoding,
                        format = format,
                        source = "OpenSubtitles.org"
                    )
                )
            }
            return out
        }

        /**
         * Normalizes user-entered subtitle URLs, including direct opensubtitles.org page URLs
         * like `https://www.opensubtitles.org/tr/subtitles/1234567/...` -> `https://dl.opensubtitles.org/en/download/sub/1234567`.
         */
        fun normalizeExternalSubtitleUrl(rawUrl: String): String? {
            val trimmed = rawUrl.trim()
            if (trimmed.isBlank()) return null
            val withScheme = if (trimmed.startsWith("http://", ignoreCase = true) ||
                trimmed.startsWith("https://", ignoreCase = true)
            ) {
                trimmed
            } else {
                "https://$trimmed"
            }
            // Convert opensubtitles.org subtitle page URL directly to its downloadable ZIP/SRT endpoint
            val osPageMatch = Regex(
                """(?i)^https?://(?:www\.)?opensubtitles\.org/[a-z]{2}/subtitles/(\d+)(?:/|$)"""
            ).find(withScheme)
            if (osPageMatch != null) {
                return "https://dl.opensubtitles.org/en/download/sub/${osPageMatch.groupValues[1]}"
            }
            val osDirectFileMatch = Regex(
                """(?i)^https?://(?:www\.)?opensubtitles\.org/[a-z]{2}/subtitleserve/sub/(\d+)"""
            ).find(withScheme)
            if (osDirectFileMatch != null) {
                return "https://dl.opensubtitles.org/en/download/sub/${osDirectFileMatch.groupValues[1]}"
            }
            return withScheme
        }

        fun extractCompressedSubtitleBytes(rawBytes: ByteArray): ByteArray {
            if (rawBytes.size >= 2) {
                val b0 = rawBytes[0].toInt() and 0xFF
                val b1 = rawBytes[1].toInt() and 0xFF
                // GZIP magic bytes: 1F 8B
                if (b0 == 0x1F && b1 == 0x8B) {
                    return GZIPInputStream(ByteArrayInputStream(rawBytes)).use { it.readBytes() }
                }
                // ZIP magic bytes: 50 4B (PK)
                if (b0 == 0x50 && b1 == 0x4B) {
                    ZipInputStream(ByteArrayInputStream(rawBytes)).use { zis ->
                        var fallbackEntryBytes: ByteArray? = null
                        while (true) {
                            val entry = zis.nextEntry ?: break
                            if (!entry.isDirectory) {
                                val lowerName = entry.name.lowercase(Locale.ROOT)
                                if (lowerName.endsWith(".srt") || lowerName.endsWith(".vtt")) {
                                    return zis.readBytes()
                                }
                                if (fallbackEntryBytes == null && lowerName.endsWith(".sub")) {
                                    fallbackEntryBytes = zis.readBytes()
                                }
                            }
                        }
                        if (fallbackEntryBytes != null) return fallbackEntryBytes
                    }
                }
            }
            return rawBytes
        }

        /**
         * Decodes subtitle bytes cleanly to a Kotlin String, preventing Turkish mojibake
         * when OpenSubtitles serves legacy CP1254 / ISO-8859-9 files.
         */
        fun decodeSubtitleBytesToUtf8(
            bytes: ByteArray,
            languageIso2: String = "tr",
            encodingHint: String = ""
        ): String {
            // Check UTF-8 / UTF-16 BOMs first
            if (bytes.size >= 3 &&
                (bytes[0].toInt() and 0xFF) == 0xEF &&
                (bytes[1].toInt() and 0xFF) == 0xBB &&
                (bytes[2].toInt() and 0xFF) == 0xBF
            ) {
                return String(bytes, 3, bytes.size - 3, Charsets.UTF_8)
            }
            if (bytes.size >= 2) {
                val b0 = bytes[0].toInt() and 0xFF
                val b1 = bytes[1].toInt() and 0xFF
                if (b0 == 0xFF && b1 == 0xFE) return String(bytes, Charsets.UTF_16LE)
                if (b0 == 0xFE && b1 == 0xFF) return String(bytes, Charsets.UTF_16BE)
            }

            // Try strict UTF-8 decoding first; valid UTF-8 passes cleanly, CP1254 Turkish bytes fail fast
            val utf8Decoded = runCatching {
                val decoder = Charsets.UTF_8.newDecoder()
                    .onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT)
                decoder.decode(ByteBuffer.wrap(bytes)).toString()
            }.getOrNull()
            if (utf8Decoded != null) return utf8Decoded

            val candidateCharsets = buildList {
                val hint = encodingHint.trim().uppercase(Locale.ROOT)
                when {
                    hint.contains("1254") || hint.contains("8859-9") || hint.contains("TURK") -> add("windows-1254")
                    hint.contains("1256") || hint.contains("ARAB") -> add("windows-1256")
                    hint.contains("1251") || hint.contains("CYR") -> add("windows-1251")
                    hint.contains("1250") -> add("windows-1250")
                    hint.contains("1252") || hint.contains("8859-1") -> add("windows-1252")
                    hint.isNotBlank() -> add(hint)
                }
                when (languageIso2.lowercase(Locale.ROOT)) {
                    "tr", "tur" -> add("windows-1254")
                    "ar", "ara" -> add("windows-1256")
                    "ru", "rus" -> add("windows-1251")
                    else -> add("windows-1252")
                }
                add("windows-1254")
                add("ISO-8859-9")
                add("windows-1252")
            }.distinct()

            for (name in candidateCharsets) {
                val decoded = runCatching { String(bytes, Charset.forName(name)) }.getOrNull()
                if (decoded != null) return decoded
            }
            return String(bytes, Charsets.UTF_8)
        }

        fun extractSeasonEpisodeHint(vararg sources: String?): Pair<Int?, Int?> {
            val combined = sources.filterNotNull().joinToString(" ")
            if (combined.isBlank()) return null to null

            // S01E02 / S1 B2 / S2.E3
            Regex("""(?i)\bS(\d{1,2})\s*[EB.]\s*(\d{1,3})\b""").find(combined)?.let { m ->
                return m.groupValues[1].toIntOrNull() to m.groupValues[2].toIntOrNull()
            }
            // season=2&episode=3 or sezon-2/bolum-3
            val sQuery = Regex("""(?i)(?:season|sezon)[=/_-](\d{1,2})""").find(combined)?.groupValues?.get(1)?.toIntOrNull()
            val eQuery = Regex("""(?i)(?:episode|bolum|bölüm)[=/_-](\d{1,3})""").find(combined)?.groupValues?.get(1)?.toIntOrNull()
            if (sQuery != null || eQuery != null) {
                return (sQuery ?: 1) to eQuery
            }
            // "2. Sezon 3. Bölüm" or "3. Bölüm"
            val sText = Regex("""(?i)(\d{1,2})\.\s*sezon""").find(combined)?.groupValues?.get(1)?.toIntOrNull()
            val eText = Regex("""(?i)(\d{1,3})\.\s*(?:bölüm|bolum)""").find(combined)?.groupValues?.get(1)?.toIntOrNull()
            if (sText != null || eText != null) {
                return (sText ?: 1) to eText
            }
            return null to null
        }

        private fun sha256Short(input: String): String {
            return runCatching {
                val md = MessageDigest.getInstance("SHA-256")
                md.digest(input.toByteArray(Charsets.UTF_8))
                    .take(8)
                    .joinToString("") { "%02x".format(it) }
            }.getOrDefault(input.hashCode().toUInt().toString(16))
        }
    }
}
