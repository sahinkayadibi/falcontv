package com.example.falcontv.data.parser

import android.content.Context
import android.util.Xml
import com.example.falcontv.data.model.DiscoveryCatalogs
import com.example.falcontv.data.model.LiveTvChannel
import com.example.falcontv.data.scraper.ResilientDns
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.xmlpull.v1.XmlPullParser
import java.io.BufferedInputStream
import java.io.InputStream
import java.text.Normalizer
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.UUID
import java.util.concurrent.TimeUnit
import java.util.zip.GZIPInputStream

private const val EPG_PREFS_NAME = "falcontv_epg_prefs"
private const val EPG_SOURCES_KEY = "epg_sources_v1"
private const val EPG_SOURCES_DELETED_TS_KEY = "epg_sources_deleted_ts_v1"
private const val EPG_CACHE_KEY = "epg_programs_cache_v1"
private const val MAX_LOOKAHEAD_MS = 12L * 60L * 60L * 1000L

data class EpgSource(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val url: String,
    val enabled: Boolean = true,
    val addedAt: Long = System.currentTimeMillis(),
    val lastUpdatedAt: Long = 0L,
    val matchedChannelCount: Int = 0,
    val editedAt: Long = 0L
) {
    fun sanitized(): EpgSource {
        val safeUrl = safeString(url).trim()
        val safeName = safeString(name).trim().ifBlank { safeUrl }
        return EpgSource(
            id = safeString(id).trim().ifBlank { UUID.randomUUID().toString() },
            name = safeName,
            url = safeUrl,
            enabled = enabled,
            addedAt = addedAt.coerceAtLeast(0L),
            lastUpdatedAt = lastUpdatedAt.coerceAtLeast(0L),
            matchedChannelCount = matchedChannelCount.coerceAtLeast(0),
            editedAt = editedAt.coerceAtLeast(0L)
        )
    }

    private companion object {
        fun safeString(value: String?): String = value.orEmpty()
    }
}

data class EpgProgram(
    val title: String,
    val startTime: Long,
    val endTime: Long,
    val iconUrl: String? = null
) {
    fun isActiveAt(nowMs: Long): Boolean = nowMs in startTime until endTime

    fun progressAt(nowMs: Long): Float {
        val duration = (endTime - startTime).coerceAtLeast(1L)
        return ((nowMs - startTime).toFloat() / duration.toFloat()).coerceIn(0f, 1f)
    }

    fun timeRangeLabel(): String {
        val fmt = SimpleDateFormat("HH:mm", Locale.getDefault())
        return "${fmt.format(Date(startTime))} - ${fmt.format(Date(endTime))}"
    }
}

data class ChannelEpgInfo(
    val currentProgram: EpgProgram? = null,
    val nextProgram: EpgProgram? = null,
    val upcomingPrograms: List<EpgProgram> = emptyList(),
    val channelIconUrl: String? = null
) {
    fun activeAt(nowMs: Long): EpgProgram? {
        currentProgram?.let { if (it.isActiveAt(nowMs)) return it }
        nextProgram?.let { if (it.isActiveAt(nowMs)) return it }
        upcomingPrograms.firstOrNull { it.isActiveAt(nowMs) }?.let { return it }
        return null
    }

    fun upcomingListAfter(nowMs: Long): List<EpgProgram> {
        val active = activeAt(nowMs)
        val all = buildList {
            currentProgram?.let { add(it) }
            nextProgram?.let { add(it) }
            addAll(upcomingPrograms)
        }
        return all
            .filter { it != active && it.endTime > nowMs && (active == null || it.startTime >= active.startTime) }
            .distinctBy { it.startTime to it.title }
            .sortedBy { it.startTime }
    }

    fun upcomingAfter(nowMs: Long): EpgProgram? {
        return upcomingListAfter(nowMs).firstOrNull()
    }
}

data class EpgRefreshResult(
    val epgByChannelKey: Map<String, ChannelEpgInfo>,
    val updatedSources: List<EpgSource>,
    val matchedChannelCount: Int,
    val failedSourceErrors: List<String> = emptyList()
)

class LiveTvEpgManager(context: Context) {

    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences(EPG_PREFS_NAME, Context.MODE_PRIVATE)
    private val gson = Gson()
    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .dns(ResilientDns)
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()
    }

    fun getSources(): List<EpgSource> = synchronized(STORAGE_LOCK) {
        val raw = prefs.getString(EPG_SOURCES_KEY, null) ?: return emptyList()
        return try {
            val type = object : TypeToken<List<EpgSource?>>() {}.type
            gson.fromJson<List<EpgSource?>>(raw, type)
                ?.filterNotNull()
                ?.map { it.sanitized() }
                ?.filter { it.url.isNotBlank() }
                .orEmpty()
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun getSourcesDeletedAt(): Map<String, Long> = synchronized(STORAGE_LOCK) {
        val raw = prefs.getString(EPG_SOURCES_DELETED_TS_KEY, null) ?: return emptyMap()
        return try {
            val type = object : TypeToken<Map<String?, Long?>>() {}.type
            val parsed = gson.fromJson<Map<String?, Long?>>(raw, type).orEmpty()
            val out = LinkedHashMap<String, Long>(parsed.size)
            for ((k, v) in parsed) {
                if (!k.isNullOrBlank() && v != null && v > 0L) {
                    out[k] = v
                }
            }
            out
        } catch (_: Exception) {
            emptyMap()
        }
    }

    fun saveSources(sources: List<EpgSource>) = synchronized(STORAGE_LOCK) {
        val sanitized = sources.map { it.sanitized() }.filter { it.url.isNotBlank() }
        prefs.edit().putString(EPG_SOURCES_KEY, gson.toJson(sanitized)).apply()
    }

    fun applySyncedSources(
        sources: List<EpgSource>,
        deletedAt: Map<String, Long>
    ): Boolean = synchronized(STORAGE_LOCK) {
        val previous = getSources()
        val sanitized = sources.map { it.sanitized() }.filter { it.url.isNotBlank() }
        val prevSig = previous.map { Triple(canonicalSourceKey(it.url), it.name, it.enabled) }
        val nextSig = sanitized.map { Triple(canonicalSourceKey(it.url), it.name, it.enabled) }
        prefs.edit()
            .putString(EPG_SOURCES_KEY, gson.toJson(sanitized))
            .putString(EPG_SOURCES_DELETED_TS_KEY, gson.toJson(deletedAt))
            .apply()
        if (sanitized.none { it.enabled }) {
            clearCachedEpg()
        }
        prevSig != nextSig
    }

    fun addSource(rawName: String, rawUrl: String): Result<EpgSource> = synchronized(STORAGE_LOCK) {
        val normalizedUrl = normalizeEpgUrl(rawUrl)
            ?: return Result.failure(IllegalArgumentException("Geçerli bir http:// veya https:// XMLTV EPG bağlantısı girin."))

        val existing = getSources()
        if (existing.any { it.url.equals(normalizedUrl, ignoreCase = true) }) {
            return Result.failure(IllegalStateException("Bu EPG bağlantısı zaten ekli."))
        }

        val now = System.currentTimeMillis()
        val resolvedName = rawName.trim().ifBlank { deriveSourceNameFromUrl(normalizedUrl) }
        val newSource = EpgSource(
            id = "epg_${UUID.randomUUID().toString().take(8)}",
            name = resolvedName,
            url = normalizedUrl,
            enabled = true,
            addedAt = now,
            lastUpdatedAt = 0L,
            editedAt = now
        )
        val urlKey = canonicalSourceKey(normalizedUrl)
        val deletedMap = getSourcesDeletedAt().toMutableMap()
        deletedMap.remove(newSource.id)
        if (urlKey.isNotBlank()) {
            deletedMap.remove(urlKey)
            deletedMap.remove("url:$urlKey")
        }
        prefs.edit()
            .putString(EPG_SOURCES_KEY, gson.toJson(existing + newSource))
            .putString(EPG_SOURCES_DELETED_TS_KEY, gson.toJson(deletedMap))
            .apply()
        Result.success(newSource)
    }

    fun setSourceEnabled(sourceId: String, enabled: Boolean): List<EpgSource> = synchronized(STORAGE_LOCK) {
        val now = System.currentTimeMillis()
        val updated = getSources().map { source ->
            if (source.id == sourceId) source.copy(enabled = enabled, editedAt = now) else source
        }
        saveSources(updated)
        updated
    }

    fun removeSource(sourceId: String): List<EpgSource> = synchronized(STORAGE_LOCK) {
        val existing = getSources()
        val removed = existing.firstOrNull { it.id == sourceId }
        val updated = existing.filterNot { it.id == sourceId }
        val now = System.currentTimeMillis()
        val deletedMap = getSourcesDeletedAt().toMutableMap()
        if (sourceId.isNotBlank()) {
            deletedMap[sourceId] = now
        }
        val urlKey = removed?.url?.let(::canonicalSourceKey).orEmpty()
        if (urlKey.isNotBlank()) {
            deletedMap["url:$urlKey"] = now
        }
        prefs.edit()
            .putString(EPG_SOURCES_KEY, gson.toJson(updated))
            .putString(EPG_SOURCES_DELETED_TS_KEY, gson.toJson(deletedMap))
            .apply()
        if (updated.none { it.enabled }) {
            clearCachedEpg()
        }
        updated
    }

    fun loadCachedEpg(nowMs: Long = System.currentTimeMillis()): Map<String, ChannelEpgInfo> =
        synchronized(STORAGE_LOCK) {
            val raw = prefs.getString(EPG_CACHE_KEY, null) ?: return emptyMap()
            return try {
                val type = object : TypeToken<Map<String?, ChannelEpgInfo?>>() {}.type
                val parsed = gson.fromJson<Map<String?, ChannelEpgInfo?>>(raw, type).orEmpty()
                parsed.entries.mapNotNull { (key, info) ->
                    if (key.isNullOrBlank() || info == null) return@mapNotNull null
                    val validCurrent = info.currentProgram
                        ?.takeIf { (it.title as String?)?.isNotBlank() == true && it.endTime > nowMs }
                    val validNext = info.nextProgram
                        ?.takeIf { (it.title as String?)?.isNotBlank() == true && it.endTime > nowMs }
                    val validUpcoming = (info.upcomingPrograms as List<EpgProgram>?)
                        .orEmpty()
                        .filter { (it.title as String?)?.isNotBlank() == true && it.endTime > nowMs }
                    val validIcon = M3uPlaylistParser.normalizeLogoUrl(info.channelIconUrl).ifBlank { null }

                    val normalized = if (validCurrent != null) {
                        ChannelEpgInfo(
                            currentProgram = validCurrent,
                            nextProgram = validNext,
                            upcomingPrograms = validUpcoming,
                            channelIconUrl = validIcon
                        )
                    } else if (validNext != null && validNext.isActiveAt(nowMs)) {
                        ChannelEpgInfo(
                            currentProgram = validNext,
                            nextProgram = validUpcoming.firstOrNull(),
                            upcomingPrograms = validUpcoming.drop(1),
                            channelIconUrl = validIcon
                        )
                    } else {
                        val activeFromUpcoming = validUpcoming.firstOrNull { it.isActiveAt(nowMs) }
                        if (activeFromUpcoming != null) {
                            val rest = validUpcoming.filter { it != activeFromUpcoming && it.startTime >= activeFromUpcoming.startTime }
                            ChannelEpgInfo(
                                currentProgram = activeFromUpcoming,
                                nextProgram = rest.firstOrNull(),
                                upcomingPrograms = rest.drop(1),
                                channelIconUrl = validIcon
                            )
                        } else if (validNext != null) {
                            ChannelEpgInfo(
                                currentProgram = null,
                                nextProgram = validNext,
                                upcomingPrograms = validUpcoming,
                                channelIconUrl = validIcon
                            )
                        } else {
                            ChannelEpgInfo(
                                currentProgram = null,
                                nextProgram = validUpcoming.firstOrNull(),
                                upcomingPrograms = validUpcoming.drop(1),
                                channelIconUrl = validIcon
                            )
                        }
                    }
                    if (normalized.currentProgram != null ||
                        normalized.nextProgram != null ||
                        normalized.upcomingPrograms.isNotEmpty() ||
                        !normalized.channelIconUrl.isNullOrBlank()
                    ) {
                        key to normalized
                    } else {
                        null
                    }
                }.toMap()
            } catch (_: Exception) {
                emptyMap()
            }
        }

    fun saveCachedEpg(map: Map<String, ChannelEpgInfo>) = synchronized(STORAGE_LOCK) {
        if (map.isEmpty()) {
            prefs.edit().remove(EPG_CACHE_KEY).apply()
        } else {
            prefs.edit().putString(EPG_CACHE_KEY, gson.toJson(map)).apply()
        }
    }

    fun clearCachedEpg() = synchronized(STORAGE_LOCK) {
        prefs.edit().remove(EPG_CACHE_KEY).apply()
    }

    /**
     * Streams every enabled XMLTV EPG source (supports plain `.xml` and `.xml.gz` GZIP) using
     * [XmlPullParser] and retains ONLY current + next program entries matching [channels].
     */
    suspend fun refreshEnabledSources(
        channels: List<LiveTvChannel>,
        nowMs: Long = System.currentTimeMillis()
    ): EpgRefreshResult = withContext(Dispatchers.IO) {
        val allSources = getSources()
        val enabledSources = allSources.filter { it.enabled && it.url.isNotBlank() }
        if (enabledSources.isEmpty() || channels.isEmpty()) {
            if (enabledSources.isEmpty()) clearCachedEpg()
            return@withContext EpgRefreshResult(
                epgByChannelKey = emptyMap(),
                updatedSources = allSources,
                matchedChannelCount = 0
            )
        }

        val lookup = ChannelLookupIndex.build(channels)
        val combinedPrograms = HashMap<String, MutableChannelPrograms>(channels.size)
        val sourceMatchCounts = HashMap<String, Int>(enabledSources.size)
        val sourceUpdatedTimes = HashMap<String, Long>(enabledSources.size)
        val failures = mutableListOf<String>()

        for (source in enabledSources) {
            try {
                val perSourceMatches = fetchAndParseSource(
                    url = source.url,
                    lookup = lookup,
                    sink = combinedPrograms,
                    nowMs = nowMs
                )
                sourceMatchCounts[source.id] = perSourceMatches
                sourceUpdatedTimes[source.id] = System.currentTimeMillis()
            } catch (e: Exception) {
                failures.add("${source.name}: ${e.localizedMessage ?: "İndirilemedi"}")
            }
        }

        val finalMap = HashMap<String, ChannelEpgInfo>(combinedPrograms.size)
        combinedPrograms.forEach { (key, slot) ->
            val sortedUpcoming = slot.upcomingCandidates.distinctBy { it.startTime }.sortedBy { it.startTime }.filter { it.endTime > nowMs }
            val nextProg = slot.next ?: sortedUpcoming.firstOrNull()
            val upcomings = if (slot.next != null) {
                sortedUpcoming.filter { it.startTime > slot.next!!.startTime }
            } else {
                sortedUpcoming.drop(1)
            }.take(4)

            if (slot.current != null || nextProg != null || upcomings.isNotEmpty() || !slot.channelIconUrl.isNullOrBlank()) {
                finalMap[key] = ChannelEpgInfo(
                    currentProgram = slot.current,
                    nextProgram = nextProg,
                    upcomingPrograms = upcomings,
                    channelIconUrl = slot.channelIconUrl
                )
            }
        }

        val updatedSources = synchronized(STORAGE_LOCK) {
            val latestSources = getSources()
            val merged = latestSources.map { src ->
                val updatedAt = sourceUpdatedTimes[src.id]
                if (updatedAt != null) {
                    src.copy(
                        lastUpdatedAt = updatedAt,
                        matchedChannelCount = sourceMatchCounts[src.id] ?: src.matchedChannelCount
                    )
                } else {
                    src
                }
            }
            saveSources(merged)
            merged
        }
        if (finalMap.isNotEmpty() || failures.isEmpty()) {
            saveCachedEpg(finalMap)
        }

        EpgRefreshResult(
            epgByChannelKey = finalMap,
            updatedSources = updatedSources,
            matchedChannelCount = finalMap.size,
            failedSourceErrors = failures
        )
    }

    private fun fetchAndParseSource(
        url: String,
        lookup: ChannelLookupIndex,
        sink: MutableMap<String, MutableChannelPrograms>,
        nowMs: Long
    ): Int {
        val request = Request.Builder()
            .url(url)
            .header(
                "User-Agent",
                "Mozilla/5.0 (Linux; Android 14; FalconTV) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/130.0.0.0 Safari/537.36"
            )
            .header("Accept", "application/xml, text/xml, application/gzip, application/x-gzip, */*")
            .build()

        httpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IllegalStateException("HTTP ${response.code}")
            }
            val body = response.body ?: throw IllegalStateException("Boş yanıt")
            body.byteStream().use { rawStream ->
                val buffered = BufferedInputStream(rawStream, 16 * 1024)
                val isGzip = detectGzipStream(buffered, url, response.header("Content-Encoding"))
                val xmlStream: InputStream = if (isGzip) {
                    GZIPInputStream(buffered, 16 * 1024)
                } else {
                    buffered
                }
                xmlStream.use { stream ->
                    return parseXmltvStream(
                        inputStream = stream,
                        lookup = lookup,
                        sink = sink,
                        nowMs = nowMs
                    )
                }
            }
        }
    }

    private fun detectGzipStream(
        buffered: BufferedInputStream,
        url: String,
        contentEncoding: String?
    ): Boolean {
        buffered.mark(2)
        val b0 = buffered.read()
        val b1 = buffered.read()
        buffered.reset()
        if (b0 == 0x1F && b1 == 0x8B) return true
        if (contentEncoding?.contains("gzip", ignoreCase = true) == true) return true
        return url.substringBefore('?').endsWith(".gz", ignoreCase = true)
    }

    /**
     * Memory-friendly streaming XMLTV parser:
     * 1. Maps `<channel id="...">` + `<display-name>` to local channels only (unmatched channels ignored).
     * 2. Streams `<programme>` nodes and skips unmatched, past, or far-future programmes without allocating.
     * 3. Keeps strictly at most current + next [EpgProgram] per matched local channel.
     */
    internal fun parseXmltvStream(
        inputStream: InputStream,
        lookup: ChannelLookupIndex,
        sink: MutableMap<String, MutableChannelPrograms>,
        nowMs: Long
    ): Int {
        val parser = Xml.newPullParser()
        parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
        parser.setInput(inputStream, null)

        val xmlIdToLocalKeys = HashMap<String, Set<String>>(256)
        val matchedLocalKeysInSource = HashSet<String>()
        val utcCalendar = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
        val localTimeZone = TimeZone.getDefault()
        val maxFutureMs = nowMs + MAX_LOOKAHEAD_MS

        var eventType = parser.eventType
        while (eventType != XmlPullParser.END_DOCUMENT) {
            if (eventType == XmlPullParser.START_TAG) {
                when (parser.name?.lowercase(Locale.ROOT)) {
                    "channel" -> {
                        val xmlId = parser.getAttributeValue(null, "id")?.trim().orEmpty()
                        val matched = LinkedHashSet<String>()
                        if (xmlId.isNotEmpty()) {
                            lookup.matchTvgIdOrName(xmlId, matched)
                        }
                        var parsedChannelIcon: String? = null
                        val depth = parser.depth
                        while (true) {
                            val next = parser.next()
                            if (next == XmlPullParser.END_DOCUMENT) break
                            if (next == XmlPullParser.END_TAG && parser.depth == depth) break
                            if (next == XmlPullParser.START_TAG) {
                                when {
                                    parser.name.equals("display-name", ignoreCase = true) -> {
                                        val displayName = readSimpleElementText(parser).trim()
                                        if (displayName.isNotEmpty()) {
                                            lookup.matchDisplayName(displayName, matched)
                                        }
                                    }
                                    parser.name.equals("icon", ignoreCase = true) -> {
                                        val src = M3uPlaylistParser.normalizeLogoUrl(parser.getAttributeValue(null, "src"))
                                        if (src.isNotEmpty() && parsedChannelIcon == null) {
                                            parsedChannelIcon = src
                                        }
                                        skipCurrentElement(parser)
                                    }
                                    else -> skipCurrentElement(parser)
                                }
                            }
                        }
                        if (matched.isNotEmpty()) {
                            if (xmlId.isNotEmpty()) {
                                xmlIdToLocalKeys[xmlId] = matched
                                xmlIdToLocalKeys[xmlId.lowercase(Locale.ROOT)] = matched
                            }
                            if (!parsedChannelIcon.isNullOrBlank()) {
                                for (localKey in matched) {
                                    val slot = sink.getOrPut(localKey) { MutableChannelPrograms() }
                                    if (slot.channelIconUrl.isNullOrBlank()) {
                                        slot.channelIconUrl = parsedChannelIcon
                                    }
                                }
                            }
                        }
                    }

                    "programme" -> {
                        val xmlChannelId = parser.getAttributeValue(null, "channel")?.trim().orEmpty()
                        val targetKeys = resolveProgrammeTargets(xmlChannelId, xmlIdToLocalKeys, lookup)
                        if (targetKeys.isEmpty()) {
                            skipCurrentElement(parser)
                        } else {
                            val startAttr = parser.getAttributeValue(null, "start")
                            val stopAttr = parser.getAttributeValue(null, "stop")
                            val startMs = parseXmltvTime(startAttr, utcCalendar, localTimeZone)
                            val endMs = parseXmltvTime(stopAttr, utcCalendar, localTimeZone)

                            val isCurrent = startMs > 0L && endMs > startMs && nowMs in startMs until endMs
                            val isNextCandidate = startMs >= nowMs && endMs > startMs && startMs <= maxFutureMs

                            if (!isCurrent && !isNextCandidate) {
                                skipCurrentElement(parser)
                            } else {
                                val needsTitle = targetKeys.any { localKey ->
                                    val slot = sink[localKey]
                                    if (isCurrent) {
                                        slot?.current == null || startMs >= slot.current!!.startTime
                                    } else {
                                        true
                                    }
                                }
                                if (!needsTitle) {
                                    skipCurrentElement(parser)
                                } else {
                                    val (title, iconUrl) = readProgrammeDetailsAndFinish(parser)
                                    if (title.isNotEmpty()) {
                                        val prog = EpgProgram(
                                            title = title,
                                            startTime = startMs,
                                            endTime = endMs,
                                            iconUrl = iconUrl
                                        )
                                        for (localKey in targetKeys) {
                                            val slot = sink.getOrPut(localKey) { MutableChannelPrograms() }
                                            if (isCurrent) {
                                                if (slot.current == null || prog.startTime >= slot.current!!.startTime) {
                                                    slot.current = prog
                                                }
                                            } else if (isNextCandidate) {
                                                slot.upcomingCandidates.add(prog)
                                            }
                                            matchedLocalKeysInSource.add(localKey)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            eventType = parser.next()
        }
        return matchedLocalKeysInSource.size
    }

    private fun resolveProgrammeTargets(
        xmlChannelId: String,
        xmlIdToLocalKeys: MutableMap<String, Set<String>>,
        lookup: ChannelLookupIndex
    ): Set<String> {
        if (xmlChannelId.isEmpty()) return emptySet()
        xmlIdToLocalKeys[xmlChannelId]?.let { return it }
        val lower = xmlChannelId.lowercase(Locale.ROOT)
        xmlIdToLocalKeys[lower]?.let { return it }

        val matched = LinkedHashSet<String>()
        lookup.matchTvgIdOrName(xmlChannelId, matched)
        val stored = if (matched.isEmpty()) emptySet() else matched
        xmlIdToLocalKeys[xmlChannelId] = stored
        xmlIdToLocalKeys[lower] = stored
        return stored
    }

    private fun readProgrammeDetailsAndFinish(parser: XmlPullParser): Pair<String, String?> {
        val depth = parser.depth
        var firstTitle = ""
        var turkishTitle = ""
        var iconUrl: String? = null
        while (true) {
            val next = parser.next()
            if (next == XmlPullParser.END_DOCUMENT) break
            if (next == XmlPullParser.END_TAG && parser.depth == depth) break
            if (next == XmlPullParser.START_TAG) {
                if (parser.name.equals("title", ignoreCase = true)) {
                    val lang = parser.getAttributeValue(null, "lang")?.trim().orEmpty()
                    val text = readSimpleElementText(parser).trim()
                    if (text.isNotEmpty()) {
                        if (firstTitle.isEmpty()) firstTitle = text
                        if (lang.startsWith("tr", ignoreCase = true) && turkishTitle.isEmpty()) {
                            turkishTitle = text
                        }
                    }
                } else if (parser.name.equals("icon", ignoreCase = true)) {
                    val src = parser.getAttributeValue(null, "src")?.trim()
                    if (!src.isNullOrEmpty() && iconUrl == null) {
                        iconUrl = src
                    }
                    skipCurrentElement(parser)
                } else {
                    skipCurrentElement(parser)
                }
            }
        }
        val finalTitle = turkishTitle.ifEmpty { firstTitle }
        return finalTitle to iconUrl
    }

    private fun readSimpleElementText(parser: XmlPullParser): String {
        val depth = parser.depth
        val sb = StringBuilder()
        while (true) {
            val next = parser.next()
            if (next == XmlPullParser.END_DOCUMENT) break
            if (next == XmlPullParser.TEXT) {
                sb.append(parser.text.orEmpty())
            } else if (next == XmlPullParser.END_TAG && parser.depth == depth) {
                break
            } else if (next == XmlPullParser.START_TAG) {
                skipCurrentElement(parser)
            }
        }
        return sb.toString()
    }

    private fun skipCurrentElement(parser: XmlPullParser) {
        val startDepth = parser.depth
        while (true) {
            val next = parser.next()
            if (next == XmlPullParser.END_DOCUMENT) return
            if (next == XmlPullParser.END_TAG && parser.depth == startDepth) return
        }
    }

    internal data class MutableChannelPrograms(
        var current: EpgProgram? = null,
        var next: EpgProgram? = null,
        val upcomingCandidates: MutableList<EpgProgram> = mutableListOf(),
        var channelIconUrl: String? = null
    )

    internal class ChannelLookupIndex private constructor(
        private val byExactId: Map<String, Set<String>>,
        private val byNormalizedName: Map<String, Set<String>>,
        private val byCompactName: Map<String, Set<String>>
    ) {
        fun matchTvgIdOrName(rawId: String, out: MutableSet<String>) {
            val exact = normalizeRawId(rawId)
            if (exact.isNotEmpty()) {
                byExactId[exact]?.let { out.addAll(it) }
                // Also try stripping domain suffix like "trt1.tr" -> "trt1"
                val beforeDot = exact.substringBefore('.')
                if (beforeDot.isNotEmpty() && beforeDot != exact) {
                    byExactId[beforeDot]?.let { out.addAll(it) }
                    byCompactName[beforeDot]?.let { out.addAll(it) }
                }
            }
            matchDisplayName(rawId, out)
        }

        fun matchDisplayName(rawName: String, out: MutableSet<String>) {
            val norm = normalizeChannelName(rawName)
            if (norm.isNotEmpty()) {
                byNormalizedName[norm]?.let { out.addAll(it) }
                val compact = norm.replace(" ", "")
                if (compact.length >= 2) {
                    byCompactName[compact]?.let { out.addAll(it) }
                }
            }
        }

        companion object {
            fun build(channels: List<LiveTvChannel>): ChannelLookupIndex {
                val byExactId = HashMap<String, MutableSet<String>>(channels.size * 2)
                val byNormalizedName = HashMap<String, MutableSet<String>>(channels.size * 2)
                val byCompactName = HashMap<String, MutableSet<String>>(channels.size * 2)

                for (ch in channels) {
                    val stableKey = DiscoveryCatalogs.liveTvChannelStableKey(ch)
                    if (stableKey.isBlank()) continue

                    if (ch.tvgId.isNotBlank()) {
                        val exactId = normalizeRawId(ch.tvgId)
                        if (exactId.isNotEmpty()) {
                            byExactId.getOrPut(exactId) { LinkedHashSet() }.add(stableKey)
                            val beforeDot = exactId.substringBefore('.')
                            if (beforeDot.isNotEmpty()) {
                                byExactId.getOrPut(beforeDot) { LinkedHashSet() }.add(stableKey)
                            }
                        }
                        val idAsName = normalizeChannelName(ch.tvgId)
                        if (idAsName.isNotEmpty()) {
                            byNormalizedName.getOrPut(idAsName) { LinkedHashSet() }.add(stableKey)
                            val compact = idAsName.replace(" ", "")
                            if (compact.length >= 2) {
                                byCompactName.getOrPut(compact) { LinkedHashSet() }.add(stableKey)
                            }
                        }
                    }

                    val normName = normalizeChannelName(ch.name)
                    if (normName.isNotEmpty()) {
                        byNormalizedName.getOrPut(normName) { LinkedHashSet() }.add(stableKey)
                        val compact = normName.replace(" ", "")
                        if (compact.length >= 2) {
                            byCompactName.getOrPut(compact) { LinkedHashSet() }.add(stableKey)
                        }
                    }
                }
                return ChannelLookupIndex(byExactId, byNormalizedName, byCompactName)
            }
        }
    }

    companion object {
        private val STORAGE_LOCK = Any()
        private val COUNTRY_PREFIX_REGEX = Regex("""^(tr|uk|us|de|fr|nl|be|az|eu)\s*[:|\-_/]\s*""")
        private val QUALITY_TOKEN_REGEX = Regex("""\b(uhd|fhd|hd|sd|4k|hevc|h265|raw|vip|backup|yedek|turkiye|turkey|tr)\b""")
        private val NON_ALNUM_REGEX = Regex("""[^a-z0-9\s]+""")
        private val MULTI_SPACE_REGEX = Regex("""\s+""")

        fun canonicalSourceKey(rawUrl: String): String =
            normalizeEpgUrl(rawUrl)?.lowercase(Locale.ROOT) ?: rawUrl.trim().lowercase(Locale.ROOT)

        fun normalizeEpgUrl(rawUrl: String): String? {
            val trimmed = rawUrl.trim()
            if (trimmed.isBlank()) return null
            val withScheme = if (trimmed.startsWith("http://", ignoreCase = true) ||
                trimmed.startsWith("https://", ignoreCase = true)
            ) {
                trimmed
            } else {
                "https://$trimmed"
            }
            val validHost = withScheme
                .removePrefix("https://")
                .removePrefix("http://")
                .substringBefore('/')
                .trim()
            return if (validHost.contains('.') || validHost.contains(':')) withScheme else null
        }

        fun deriveSourceNameFromUrl(url: String): String {
            val cleaned = url.trim().substringBefore('?').trimEnd('/')
            val fileSeg = cleaned.substringAfterLast('/', "")
                .removeSuffix(".gz")
                .removeSuffix(".xml")
                .replace('_', ' ')
                .replace('-', ' ')
                .trim()
            val host = cleaned
                .removePrefix("https://")
                .removePrefix("http://")
                .substringBefore('/')
                .substringBefore(':')
                .removePrefix("www.")
                .trim()
            return when {
                fileSeg.isNotBlank() && !fileSeg.equals("epg", ignoreCase = true) &&
                    !fileSeg.equals("guide", ignoreCase = true) &&
                    !fileSeg.equals("xmltv", ignoreCase = true) ->
                    fileSeg.replaceFirstChar { it.titlecase(Locale.getDefault()) }.take(32)
                host.isNotBlank() -> host.take(32)
                else -> "EPG Rehberi"
            }
        }

        fun normalizeRawId(raw: String): String =
            raw.trim()
                .lowercase(Locale.ROOT)
                .replace("i\u0307", "i")
                .replace('ı', 'i')

        fun normalizeChannelName(raw: String): String {
            if (raw.isBlank()) return ""
            var s = raw.trim()
                .replace('İ', 'i')
                .replace('I', 'i')
                .replace('ı', 'i')
                .replace('Ş', 's')
                .replace('ş', 's')
                .replace('Ğ', 'g')
                .replace('ğ', 'g')
                .replace('Ü', 'u')
                .replace('ü', 'u')
                .replace('Ö', 'o')
                .replace('ö', 'o')
                .replace('Ç', 'c')
                .replace('ç', 'c')
                .lowercase(Locale.ROOT)
            s = Normalizer.normalize(s, Normalizer.Form.NFD).replace(Regex("""\p{InCombiningDiacriticalMarks}+"""), "")
            s = COUNTRY_PREFIX_REGEX.replace(s, "")
            s = NON_ALNUM_REGEX.replace(s, " ")
            s = QUALITY_TOKEN_REGEX.replace(s, " ")
            val normalized = MULTI_SPACE_REGEX.replace(s, " ").trim()
            if (normalized == "now" || normalized == "now tv" || normalized == "nowtv" ||
                normalized == "fox tv" || normalized == "foxtv"
            ) {
                return "fox"
            }
            return normalized
        }

        /**
         * Parses XMLTV timestamps such as `20261231183000 +0300`, `20261231183000`, `202612311830 +0000`.
         */
        internal fun parseXmltvTime(
            raw: String?,
            utcCalendar: Calendar,
            localTimeZone: TimeZone
        ): Long {
            if (raw.isNullOrBlank()) return -1L
            val s = raw.trim()
            if (s.length < 12) return -1L

            val year = parseDigits(s, 0, 4)
            val month = parseDigits(s, 4, 2)
            val day = parseDigits(s, 6, 2)
            val hour = parseDigits(s, 8, 2)
            val minute = parseDigits(s, 10, 2)
            val second = if (s.length >= 14 && s[12].isDigit() && s[13].isDigit()) {
                parseDigits(s, 12, 2)
            } else {
                0
            }
            if (year < 1970 || month !in 1..12 || day !in 1..31 ||
                hour !in 0..23 || minute !in 0..59 || second !in 0..59
            ) {
                return -1L
            }

            utcCalendar.clear()
            utcCalendar.set(year, month - 1, day, hour, minute, second)
            val utcBaseMs = utcCalendar.timeInMillis

            val tzStart = s.indexOfFirst { it == '+' || it == '-' || it == 'Z' || it == 'z' }
            return if (tzStart < 0) {
                // No explicit offset in XMLTV -> interpret in device local timezone
                val offsetMs = localTimeZone.getOffset(utcBaseMs)
                utcBaseMs - offsetMs
            } else {
                val signChar = s[tzStart]
                if (signChar == 'Z' || signChar == 'z') {
                    utcBaseMs
                } else {
                    val sign = if (signChar == '-') -1 else 1
                    val tzDigits = s.substring(tzStart + 1).filter { it.isDigit() }
                    val tzHours = if (tzDigits.length >= 2) parseDigits(tzDigits, 0, 2) else 0
                    val tzMins = if (tzDigits.length >= 4) parseDigits(tzDigits, 2, 2) else 0
                    if (tzHours < 0 || tzMins < 0) {
                        utcBaseMs
                    } else {
                        val offsetMs = sign * ((tzHours * 60L) + tzMins) * 60_000L
                        utcBaseMs - offsetMs
                    }
                }
            }
        }

        private fun parseDigits(s: String, start: Int, len: Int): Int {
            if (start + len > s.length) return -1
            var value = 0
            for (i in start until start + len) {
                val c = s[i]
                if (c < '0' || c > '9') return -1
                value = value * 10 + (c - '0')
            }
            return value
        }
    }
}
