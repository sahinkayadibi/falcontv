package com.example.falcontv.data.repository

import android.content.Context
import android.webkit.CookieManager
import android.webkit.WebSettings
import com.example.falcontv.data.model.ContentDetail
import com.example.falcontv.data.model.ContentItem
import com.example.falcontv.data.model.MediaItem
import com.example.falcontv.data.model.SavedRepo
import com.example.falcontv.data.model.SiteProvider
import com.example.falcontv.data.model.StreamSourceOption
import com.example.falcontv.data.model.SubtitleTrack
import com.example.falcontv.data.parser.JsonPlaylistParser
import com.example.falcontv.data.scraper.BackgroundStreamSniffer
import com.example.falcontv.data.scraper.SiteProviderScraper
import com.google.gson.Gson
import com.google.gson.JsonParser
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

private data class CfCredentials(
    val cookie: String,
    val userAgent: String,
    @Volatile var html: String? = null,
    @Volatile var htmlUrl: String? = null
)

class MediaRepository(
    context: Context,
    private val jsonParser: JsonPlaylistParser = JsonPlaylistParser(),
    private val siteScraper: SiteProviderScraper = SiteProviderScraper(),
    private val streamSniffer: BackgroundStreamSniffer = BackgroundStreamSniffer(context)
) {
    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences("falcontv_prefs", Context.MODE_PRIVATE)
    private val gson = Gson()
    private val cfCredentialsByHost = ConcurrentHashMap<String, CfCredentials>()
    private val defaultWebViewUserAgent: String by lazy {
        try {
            WebSettings.getDefaultUserAgent(appContext)
        } catch (_: Exception) {
            "Mozilla/5.0 (Linux; Android 14; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/130.0.0.0 Mobile Safari/537.36"
        }
    }

    private fun hostKey(url: String): String {
        return url.toHttpUrlOrNull()?.host?.lowercase()?.removePrefix("www.") ?: ""
    }

    private fun credentialsForUrl(url: String): CfCredentials? {
        val key = hostKey(url)
        if (key.isBlank()) return null
        cfCredentialsByHost[key]?.let { return it }
        val webCookie = try {
            CookieManager.getInstance().getCookie(url)
        } catch (_: Exception) {
            null
        }
        return if (!webCookie.isNullOrBlank()) {
            CfCredentials(
                cookie = webCookie,
                userAgent = defaultWebViewUserAgent
            )
        } else {
            null
        }
    }

    private fun consumeCachedHtml(url: String): String? {
        val key = hostKey(url)
        val creds = cfCredentialsByHost[key] ?: return null
        val cachedForUrl = creds.htmlUrl?.trimEnd('/')
        if (cachedForUrl != null && !cachedForUrl.equals(url.trimEnd('/'), ignoreCase = true)) {
            return null
        }
        val html = creds.html
        creds.html = null
        creds.htmlUrl = null
        return html
    }

    fun updateCloudflareCredentials(cookie: String, userAgent: String, html: String?, url: String? = null) {
        val key = url?.let { hostKey(it) }.orEmpty()
        val creds = CfCredentials(cookie = cookie, userAgent = userAgent, html = html, htmlUrl = url)
        if (key.isNotBlank()) {
            cfCredentialsByHost[key] = creds
        } else {
            cfCredentialsByHost["default"] = creds
        }
    }

    fun resolveProviderUrl(provider: SiteProvider): String = siteScraper.resolveProviderDomain(provider)

    fun getHdFilmCehennemiProvider(): SiteProvider = getDefaultSiteProviders().first()

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .followRedirects(true)
        .addInterceptor { chain ->
            var request = chain.request()
            val creds = credentialsForUrl(request.url.toString()) ?: cfCredentialsByHost["default"]
            creds?.userAgent?.let { request = request.newBuilder().header("User-Agent", it).build() }
            creds?.cookie?.let { request = request.newBuilder().header("Cookie", it).build() }
            chain.proceed(request)
        }
        .build()

    // --- REPOSITORY / PLAYLIST SAVING ---

    fun getSavedJsonUrl(): String {
        return prefs.getString("active_json_url", "https://raw.githubusercontent.com/GitLatte/patr0n/refs/heads/site/lists/power-sinema.m3u") ?: "https://raw.githubusercontent.com/GitLatte/patr0n/refs/heads/site/lists/power-sinema.m3u"
    }

    fun saveJsonUrl(url: String) {
        prefs.edit().putString("active_json_url", url.trim()).apply()
    }

    fun getSavedRepositories(): List<SavedRepo> {
        val powerSeriesRepo = SavedRepo(title = "Power Yabancı Dizi M3U", url = "file://C:/Users/sahin/Downloads/Music/power-yabanci-dizi.m3u")
        val powerRepo = SavedRepo(title = "Power Sinema M3U", url = "https://raw.githubusercontent.com/GitLatte/patr0n/refs/heads/site/lists/power-sinema.m3u")
        val json = prefs.getString("saved_repositories_list", null) ?: return getDefaultSavedRepos()
        val list = try {
            val type = object : TypeToken<List<SavedRepo>>() {}.type
            gson.fromJson<List<SavedRepo>>(json, type) ?: getDefaultSavedRepos()
        } catch (e: Exception) {
            getDefaultSavedRepos()
        }
        val mutable = list.toMutableList()
        if (!mutable.any { it.url == powerSeriesRepo.url }) {
            mutable.add(0, powerSeriesRepo)
        }
        if (!mutable.any { it.url == powerRepo.url }) {
            mutable.add(1, powerRepo)
        }
        return mutable
    }

    fun addSavedRepository(title: String, url: String) {
        val trimmedUrl = url.trim()
        if (trimmedUrl.isBlank()) return

        val currentList = getSavedRepositories().toMutableList()
        val existingIndex = currentList.indexOfFirst { it.url == trimmedUrl }
        val name = title.ifBlank { "Depo ${currentList.size + 1}" }

        if (existingIndex != -1) {
            currentList[existingIndex] = currentList[existingIndex].copy(title = name)
        } else {
            currentList.add(SavedRepo(title = name, url = trimmedUrl))
        }

        prefs.edit().putString("saved_repositories_list", gson.toJson(currentList)).apply()
        saveJsonUrl(trimmedUrl)
    }

    fun deleteSavedRepository(repoId: String) {
        val currentList = getSavedRepositories().toMutableList()
        currentList.removeAll { it.id == repoId }
        prefs.edit().putString("saved_repositories_list", gson.toJson(currentList)).apply()
    }

    private fun getDefaultSavedRepos(): List<SavedRepo> {
        return listOf(
            SavedRepo(title = "Power Yabancı Dizi M3U", url = "file://C:/Users/sahin/Downloads/Music/power-yabanci-dizi.m3u"),
            SavedRepo(title = "Power Sinema M3U", url = "https://raw.githubusercontent.com/GitLatte/patr0n/refs/heads/site/lists/power-sinema.m3u"),
            SavedRepo(title = "Türk TV M3U Listesi", url = "https://antensiztv.com.tr/turktv.m3u"),
            SavedRepo(title = "Anizm Anime Deposu", url = "https://anizm.net")
        )
    }

    // --- FAVORITES SYSTEM ---

    fun getFavoriteItems(): List<ContentItem> {
        val json = prefs.getString("favorites_items_list", null) ?: return emptyList()
        return try {
            val type = object : TypeToken<List<ContentItem>>() {}.type
            gson.fromJson<List<ContentItem>>(json, type) ?: emptyList()
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun toggleFavorite(item: ContentItem): Boolean {
        val current = getFavoriteItems().toMutableList()
        val existingIndex = current.indexOfFirst { it.detailUrl == item.detailUrl }
        val isNowFavorite: Boolean

        if (existingIndex != -1) {
            current.removeAt(existingIndex)
            isNowFavorite = false
        } else {
            current.add(item)
            isNowFavorite = true
        }

        prefs.edit().putString("favorites_items_list", gson.toJson(current)).apply()
        return isNowFavorite
    }

    fun isFavorite(detailUrl: String): Boolean {
        return getFavoriteItems().any { it.detailUrl == detailUrl }
    }

    // --- FETCHING LOGIC ---

    suspend fun fetchProviders(input: String): Result<List<SiteProvider>> = withContext(Dispatchers.IO) {
        val trimmedInput = input.trim()

        if (trimmedInput.isBlank()) {
            return@withContext Result.success(getDefaultSiteProviders())
        }
        
        if (trimmedInput.startsWith("file://")) {
            return@withContext try {
                val file = File(trimmedInput.removePrefix("file://"))
                val content = file.readText()
                val repoTitle = getSavedRepositories().find { it.url == trimmedInput }?.title ?: "Yerel Liste"
                val playlist = jsonParser.parse(content, repoTitle)
                if (playlist.items.isNotEmpty()) {
                    Result.success(listOf(SiteProvider(name = repoTitle, mainUrl = trimmedInput, description = "Yerel M3U Dosyası")))
                } else {
                    Result.failure(Exception("Yerel dosyada geçerli yayın bulunamadı."))
                }
            } catch (e: Exception) {
                Result.failure(Exception("Yerel dosya okunamadı: ${e.localizedMessage}"))
            }
        }

        if (trimmedInput.startsWith("{") || trimmedInput.startsWith("[")) {
            val providers = jsonParser.parseSiteProviders(trimmedInput)
            return@withContext if (providers.isNotEmpty()) {
                Result.success(providers)
            } else {
                val repoTitle = getSavedRepositories().find { it.url == trimmedInput }?.title ?: "Özel Liste"
                val playlist = jsonParser.parse(trimmedInput, repoTitle)
                if (playlist.items.isNotEmpty()) {
                    Result.success(listOf(SiteProvider(name = repoTitle, mainUrl = "local_json", description = "Özel JSON Listesi")))
                } else {
                    Result.failure(Exception("Girdiğiniz JSON metninde eklenti veya yayın bulunamadı."))
                }
            }
        }

        try {
            val req = Request.Builder()
                .url(trimmedInput)
                .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Safari/537.36")
                .header("Accept", "application/json, text/plain, */*")
                .build()

            val response = client.newCall(req).execute()
            if (!response.isSuccessful) {
                return@withContext Result.failure(Exception("Depo Sunucu Hatası: HTTP ${response.code}"))
            }

            val jsonText = response.body?.string() ?: ""
            var providers = jsonParser.parseSiteProviders(jsonText)

            if (jsonText.contains("pluginLists")) {
                try {
                    val elem = JsonParser.parseString(jsonText)
                    if (elem.isJsonObject && elem.asJsonObject.has("pluginLists")) {
                        val pluginLists = elem.asJsonObject.getAsJsonArray("pluginLists")
                        val mergedProviders = providers.toMutableList()

                        for (urlElem in pluginLists) {
                            if (urlElem.isJsonPrimitive) {
                                val subUrl = urlElem.asString
                                fetchSubProviders(subUrl)?.let { subList ->
                                    mergedProviders.addAll(subList)
                                }
                            }
                        }
                        if (mergedProviders.isNotEmpty()) {
                            providers = mergedProviders.distinctBy { it.mainUrl }
                        }
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }

            if (providers.isNotEmpty()) {
                Result.success(providers)
            } else {
                val repoTitle = getSavedRepositories().find { it.url == trimmedInput }?.title ?: "Özel Liste"
                val playlist = jsonParser.parse(jsonText, repoTitle)
                if (playlist.items.isNotEmpty()) {
                    Result.success(listOf(SiteProvider(name = repoTitle, mainUrl = trimmedInput, description = "Özel Playlist Deposu")))
                } else {
                    Result.failure(Exception("Eklenen depoda geçerli eklenti veya yayın adresi bulunamadı."))
                }
            }
        } catch (e: Exception) {
            Result.failure(Exception("Depo adresi yüklenemedi: ${e.localizedMessage ?: "Bağlantı Hatası"}"))
        }
    }

    private fun fetchSubProviders(url: String): List<SiteProvider>? {
        return try {
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64)")
                .build()
            val resp = client.newCall(req).execute()
            if (resp.isSuccessful) {
                val json = resp.body?.string() ?: ""
                jsonParser.parseSiteProviders(json)
            } else null
        } catch (e: Exception) {
            null
        }
    }

    suspend fun fetchProviderCatalog(provider: SiteProvider): Result<List<ContentItem>> {
        if ((provider.mainUrl.startsWith("http") || provider.mainUrl.startsWith("file://")) && (provider.mainUrl.contains(".json") || provider.mainUrl.contains(".m3u") || provider.mainUrl.contains(".m3u8"))) {
            val playlistRes = fetchDirectPlaylist(provider.mainUrl)
            if (playlistRes.isSuccess) {
                val items = playlistRes.getOrNull()?.items?.map { m ->
                    ContentItem(
                        title = m.title,
                        posterUrl = m.posterUrl,
                        detailUrl = m.streamUrl,
                        category = m.category,
                        providerName = provider.name
                    )
                } ?: emptyList()
                if (items.isNotEmpty()) return Result.success(items)
            }
        }
        
        val resolvedDomain = siteScraper.resolveProviderDomain(provider)
        val creds = credentialsForUrl(resolvedDomain)
        val cachedHtml = consumeCachedHtml(resolvedDomain)

        // Önce normal istek atmayı dener, Cloudflare 403 veya 503 verirse Bypass denemesi yapar
        val result = siteScraper.fetchCatalog(provider, creds?.userAgent, creds?.cookie, cachedHtml)

        if (result.isFailure) {
            val msg = result.exceptionOrNull()?.message ?: ""
            if (msg.contains("HTTP 403") || msg.contains("HTTP 503")) {
                return Result.failure(Exception("CLOUDFLARE_REQUIRED:$resolvedDomain"))
            }
        }

        return result
    }

    private suspend fun fetchDirectPlaylist(url: String) = withContext(Dispatchers.IO) {
        try {
            if (url.startsWith("file://")) {
                val path = url.removePrefix("file://")
                var file = File(path)
                if (!file.exists()) {
                    file = File("/sdcard/Download/power-yabanci-dizi.m3u")
                }
                if (file.exists()) {
                    return@withContext Result.success(jsonParser.parse(file.readText(), "Yerel Dizi Listesi"))
                }
            }

            val req = Request.Builder()
                .url(url)
                .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64)")
                .build()
            val resp = client.newCall(req).execute()
            if (resp.isSuccessful) {
                val body = resp.body?.string() ?: ""
                Result.success(jsonParser.parse(body))
            } else Result.failure(Exception("HTTP ${resp.code}"))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun searchProvider(provider: SiteProvider, query: String): Result<List<ContentItem>> {
        val resolvedDomain = siteScraper.resolveProviderDomain(provider)
        val creds = credentialsForUrl(resolvedDomain)
        val cachedHtml = consumeCachedHtml(resolvedDomain)
        val result = siteScraper.search(provider, query, creds?.userAgent, creds?.cookie, cachedHtml)
        if (result.isFailure) {
            val msg = result.exceptionOrNull()?.message ?: ""
            if (msg.contains("HTTP 403") || msg.contains("HTTP 503")) {
                return Result.failure(Exception("CLOUDFLARE_REQUIRED:$resolvedDomain"))
            }
        }
        return result
    }

    suspend fun searchMovieWatchPageHtml(title: String): String? = withContext(Dispatchers.IO) {
        try {
            val matches = searchProvider(getHdFilmCehennemiProvider(), title).getOrNull().orEmpty()
            matches.firstOrNull { it.detailUrl.startsWith("http") }?.detailUrl
        } catch (_: Exception) {
            null
        }
    }

    suspend fun fetchContentDetail(detailUrl: String): Result<ContentDetail> {
        if (detailUrl.endsWith(".m3u8") || detailUrl.endsWith(".mp4") || detailUrl.contains(".m3u8?") ||
            (detailUrl.contains("vixolity", ignoreCase = true) && detailUrl.contains("/vs/", ignoreCase = true))) {
            return Result.success(
                ContentDetail(
                    title = "Direkt Yayın",
                    episodes = listOf(com.example.falcontv.data.model.Episode(title = "Hemen İzle", url = detailUrl))
                )
            )
        }

        val creds = credentialsForUrl(detailUrl)
        val cachedHtml = consumeCachedHtml(detailUrl)
        val result = siteScraper.fetchContentDetail(detailUrl, creds?.userAgent, creds?.cookie, cachedHtml)
        if (result.isFailure) {
            val msg = result.exceptionOrNull()?.message ?: ""
            if (msg.contains("HTTP 403") || msg.contains("HTTP 503")) {
                // First attempt invisible background Cloudflare clearance before ever showing a visible dialog
                val silent = streamSniffer.fetchPageSilently(detailUrl, timeoutMs = 8_000L)
                val silentPage = silent.getOrNull()
                if (silentPage != null) {
                    updateCloudflareCredentials(
                        cookie = silentPage.cookie,
                        userAgent = silentPage.userAgent,
                        html = null,
                        url = silentPage.finalUrl
                    )
                    return siteScraper.fetchContentDetail(
                        detailUrl = detailUrl,
                        ua = silentPage.userAgent,
                        cookie = silentPage.cookie,
                        htmlFromWebView = silentPage.html
                    )
                }
                return Result.failure(Exception("CLOUDFLARE_REQUIRED:$detailUrl"))
            }
        }
        return result
    }

    suspend fun extractEpisodeStream(episodeUrl: String): Result<MediaItem> {
        if (isDirectPlayableStreamUrl(episodeUrl)) {
            return Result.success(
                MediaItem(
                    title = "Video",
                    streamUrl = episodeUrl,
                    referer = episodeUrl
                )
            )
        }

        val isProtectedProvider = episodeUrl.contains("dizibox", ignoreCase = true) ||
            episodeUrl.contains("hdfilmcehennemi", ignoreCase = true)

        var creds = credentialsForUrl(episodeUrl)
        val cachedHtml = consumeCachedHtml(episodeUrl)
        var staticResult = siteScraper.extractStreamFromEpisode(episodeUrl, creds?.userAgent, creds?.cookie, cachedHtml)

        // If protected provider returned Cloudflare 403/503, try invisible background clearance first
        val initialError = staticResult.exceptionOrNull()?.message.orEmpty()
        if (isProtectedProvider && (initialError.contains("HTTP 403") || initialError.contains("HTTP 503"))) {
            val silent = streamSniffer.fetchPageSilently(episodeUrl, timeoutMs = 8_000L)
            val silentPage = silent.getOrNull()
            if (silentPage != null) {
                updateCloudflareCredentials(
                    cookie = silentPage.cookie,
                    userAgent = silentPage.userAgent,
                    html = null,
                    url = silentPage.finalUrl
                )
                creds = credentialsForUrl(episodeUrl)
                staticResult = siteScraper.extractStreamFromEpisode(
                    episodeUrl = episodeUrl,
                    ua = silentPage.userAgent,
                    cookie = silentPage.cookie,
                    htmlFromWebView = silentPage.html
                )
            } else {
                return Result.failure(Exception("CLOUDFLARE_REQUIRED:$episodeUrl"))
            }
        }

        val postError = staticResult.exceptionOrNull()?.message.orEmpty()
        if (postError.startsWith("NO_VIDEO_AVAILABLE:")) {
            return Result.failure(Exception(postError))
        }

        if (staticResult.isSuccess) {
            val extracted = staticResult.getOrNull()
            val stream = extracted?.streamUrl
            if (extracted != null && stream != null) {
                if (extracted.isDirectStream && isDirectPlayableStreamUrl(stream)) {
                    return Result.success(
                        MediaItem(
                            title = "Video",
                            streamUrl = stream,
                            headers = extracted.headers,
                            userAgent = extracted.userAgent,
                            referer = extracted.referer ?: episodeUrl,
                            origin = extracted.headers["Origin"],
                            subtitles = extracted.subtitles,
                            sourceOptions = extracted.sourceOptions,
                            activeSourceId = extracted.activeSourceId,
                            audioTrackHints = extracted.audioTrackHints
                        )
                    )
                } else if (!extracted.isDirectStream && stream.startsWith("http")) {
                    // Static decoder resolved player embed URL(s) (e.g. Close / Rapidrame); execute them invisibly
                    val embedCandidates = (listOf(stream) + extracted.fallbackEmbedUrls)
                        .filter { it.startsWith("http") }
                        .distinct()
                        .take(2)
                    val embedReferer = extracted.referer ?: episodeUrl
                    var lastErr: Throwable? = null
                    for (embedUrl in embedCandidates) {
                        val sniffRes = streamSniffer.sniffStreamUrl(
                            pageUrl = embedUrl,
                            timeoutMs = 15_000L,
                            referer = embedReferer
                        )
                        if (sniffRes.isSuccess) {
                            val res = sniffRes.getOrThrow()
                            val matchedOptionId = extracted.sourceOptions
                                .firstOrNull { it.embedUrl == embedUrl }?.id
                                ?: extracted.activeSourceId
                            val built = buildSniffedMediaItem(
                                res = res,
                                fallbackReferer = embedReferer,
                                extraSubtitles = extracted.subtitles,
                                sourceOptions = extracted.sourceOptions,
                                activeSourceId = matchedOptionId
                            )
                            val hints = withContext(Dispatchers.IO) {
                                siteScraper.inspectHlsAudioTracks(built.streamUrl, built.headers)
                            }
                            return Result.success(built.copy(audioTrackHints = hints))
                        }
                        lastErr = sniffRes.exceptionOrNull()
                    }
                    // If sniffing preferred DUAL Close embed failed, fall back seamlessly to already-decoded direct stream
                    val fallbackDirect = extracted.fallbackDirectStream
                    if (fallbackDirect != null && isDirectPlayableStreamUrl(fallbackDirect.streamUrl)) {
                        return Result.success(
                            MediaItem(
                                title = "Video",
                                streamUrl = fallbackDirect.streamUrl,
                                headers = fallbackDirect.headers,
                                userAgent = fallbackDirect.userAgent,
                                referer = fallbackDirect.referer ?: episodeUrl,
                                origin = fallbackDirect.headers["Origin"],
                                subtitles = fallbackDirect.subtitles,
                                sourceOptions = fallbackDirect.sourceOptions.ifEmpty { extracted.sourceOptions },
                                activeSourceId = fallbackDirect.activeSourceId ?: extracted.activeSourceId,
                                audioTrackHints = fallbackDirect.audioTrackHints
                            )
                        )
                    }
                    return Result.failure(lastErr ?: Exception("Video oynatıcı akışı çıkarılamadı."))
                }
            }
        }

        val hasCloudflareClearance = creds?.cookie
            ?.split(";")
            ?.any { it.trim().startsWith("cf_clearance=") } == true
        if (isProtectedProvider && !hasCloudflareClearance &&
            (postError.contains("HTTP 403") || postError.contains("HTTP 503"))) {
            return Result.failure(Exception("CLOUDFLARE_REQUIRED:$episodeUrl"))
        }

        val sniffTimeoutMs = if (isProtectedProvider) 20_000L else 15_000L
        val sniffResult = streamSniffer.sniffStreamUrl(episodeUrl, timeoutMs = sniffTimeoutMs)
        if (isProtectedProvider && !hasCloudflareClearance && sniffResult.isFailure) {
            val error = sniffResult.exceptionOrNull()?.message.orEmpty()
            if (error.contains("timeout", ignoreCase = true) ||
                error.contains("zaman aşımı", ignoreCase = true) ||
                error.contains("HTTP 403") ||
                error.contains("HTTP 503")) {
                return Result.failure(Exception("CLOUDFLARE_REQUIRED:$episodeUrl"))
            }
        }
        return sniffResult.map { res ->
            val built = buildSniffedMediaItem(res, episodeUrl)
            val hints = withContext(Dispatchers.IO) {
                siteScraper.inspectHlsAudioTracks(built.streamUrl, built.headers)
            }
            built.copy(audioTrackHints = hints)
        }
    }

    suspend fun extractStreamForSourceOption(
        option: StreamSourceOption,
        allOptions: List<StreamSourceOption>
    ): Result<MediaItem> {
        val referer = option.referer ?: option.embedUrl
        val creds = credentialsForUrl(referer) ?: credentialsForUrl(option.embedUrl)
        val staticRes = siteScraper.extractFromEmbedUrl(
            embedUrl = option.embedUrl,
            referer = referer,
            ua = creds?.userAgent,
            cookie = creds?.cookie
        )
        val extracted = staticRes.getOrNull()
        if (extracted != null && extracted.isDirectStream && isDirectPlayableStreamUrl(extracted.streamUrl)) {
            return Result.success(
                MediaItem(
                    title = "Video",
                    streamUrl = extracted.streamUrl,
                    headers = extracted.headers,
                    userAgent = extracted.userAgent,
                    referer = extracted.referer ?: referer,
                    origin = extracted.headers["Origin"],
                    subtitles = extracted.subtitles,
                    sourceOptions = allOptions,
                    activeSourceId = option.id,
                    audioTrackHints = extracted.audioTrackHints
                )
            )
        }
        val sniffRes = streamSniffer.sniffStreamUrl(
            pageUrl = option.embedUrl,
            timeoutMs = 15_000L,
            referer = referer
        )
        return sniffRes.map { res ->
            val built = buildSniffedMediaItem(
                res = res,
                fallbackReferer = referer,
                extraSubtitles = extracted?.subtitles.orEmpty(),
                sourceOptions = allOptions,
                activeSourceId = option.id
            )
            val hints = withContext(Dispatchers.IO) {
                siteScraper.inspectHlsAudioTracks(built.streamUrl, built.headers)
            }
            built.copy(audioTrackHints = hints)
        }
    }

    private fun buildSniffedMediaItem(
        res: com.example.falcontv.data.scraper.StreamResult,
        fallbackReferer: String,
        extraSubtitles: List<SubtitleTrack> = emptyList(),
        sourceOptions: List<StreamSourceOption> = emptyList(),
        activeSourceId: String? = null
    ): MediaItem {
        val headers = mutableMapOf<String, String>()
        res.cookie?.let { headers["Cookie"] = it }
        val effectiveReferer = res.referer ?: fallbackReferer
        headers["Referer"] = effectiveReferer
        res.origin?.let { headers["Origin"] = it }
        val mergedSubs = (res.subtitles + extraSubtitles).distinctBy { it.url }
        return MediaItem(
            title = "Video",
            streamUrl = res.url,
            headers = headers,
            userAgent = res.userAgent,
            referer = effectiveReferer,
            origin = res.origin,
            subtitles = mergedSubs,
            sourceOptions = sourceOptions,
            activeSourceId = activeSourceId
        )
    }

    private fun isDirectPlayableStreamUrl(url: String): Boolean {
        return url.contains(".m3u8", ignoreCase = true) ||
            url.contains(".mp4", ignoreCase = true) ||
            url.contains("master.txt", ignoreCase = true) ||
            url.contains("junior.txt", ignoreCase = true) ||
            url.contains("/hls/", ignoreCase = true) ||
            url.contains("/hls2/", ignoreCase = true) ||
            url.contains("sibnet.ru", ignoreCase = true) ||
            url.contains("/embed/sheila/", ignoreCase = true) ||
            (url.contains("vixolity", ignoreCase = true) && url.contains("/vs/", ignoreCase = true))
    }

    fun getDefaultSiteProviders(): List<SiteProvider> {
        return listOf(
            SiteProvider(
                name = "HdFilmCehennemi",
                mainUrl = "https://www.hdfilmcehennemi.nl",
                description = "HdFilmCehennemi — Full HD Türkçe Dublaj & Altyazılı Film/Dizi Arşivi",
                version = "v1",
                language = "TR"
            ),
            SiteProvider(
                name = "Dizibox",
                mainUrl = "https://www.dizibox.live",
                description = "Dizibox — yabancı diziler ve bölüm arşivi",
                version = "v1",
                language = "TR"
            ),
            SiteProvider(
                name = "Anizm",
                mainUrl = "https://anizm.net",
                description = "Anizm — Türkçe altyazılı anime izle",
                version = "v15",
                language = "TR"
            ),
            SiteProvider(
                name = "AsyaAnimeleri",
                mainUrl = "https://asyaanimeleri.com",
                description = "AsyaAnimeleri — Türkçe altyazılı anime ve donghua arşivi",
                version = "v21",
                language = "TR"
            ),
            SiteProvider(
                name = "AsyaDizi",
                mainUrl = "https://asyadizi.com",
                description = "AsyaDizi — Türkçe içerik ve Asya dizileri",
                version = "v14",
                language = "TR"
            ),
            SiteProvider(
                name = "Asyadizileriizle",
                mainUrl = "https://asyadizileriizle.com",
                description = "Asyadizileriizle — Türkçe içerik",
                version = "v17",
                language = "TR"
            ),
            SiteProvider(
                name = "AsyaFanatikleri",
                mainUrl = "https://asyafanatikleri.net",
                description = "Asya Fanatikleri — Kore/Çin/Japon/Tayland dizileri ve filmleri",
                version = "v13",
                language = "TR"
            ),
            SiteProvider(
                name = "AsyaFilmIzle",
                mainUrl = "https://asyafilmizle.com",
                description = "AsyaFilmIzle Kore, Çin, Japonya, Tayland dizileri ve Asya filmleri",
                version = "v6",
                language = "TR"
            ),
            SiteProvider(
                name = "AsyaMax",
                mainUrl = "https://asyamax.resmi.yt",
                description = "AsyaMax — Türkçe altyazılı Asya dizileri ve filmleri",
                version = "v7",
                language = "TR"
            ),
            SiteProvider(
                name = "AsyaWatch",
                mainUrl = "https://asyawatch.net",
                description = "AsyaWatch — Kore ve Asya web dramaları, Türkçe altyazılı",
                version = "v19",
                language = "TR"
            )
        )
    }
}
