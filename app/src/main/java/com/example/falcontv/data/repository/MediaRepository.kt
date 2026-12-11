package com.example.falcontv.data.repository

import android.content.Context
import com.example.falcontv.data.model.ContentDetail
import com.example.falcontv.data.model.ContentItem
import com.example.falcontv.data.model.MediaItem
import com.example.falcontv.data.model.SavedRepo
import com.example.falcontv.data.model.SiteProvider
import com.example.falcontv.data.parser.JsonPlaylistParser
import com.example.falcontv.data.scraper.BackgroundStreamSniffer
import com.example.falcontv.data.scraper.SiteProviderScraper
import com.google.gson.Gson
import com.google.gson.JsonParser
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.util.concurrent.TimeUnit

class MediaRepository(
    context: Context,
    private val jsonParser: JsonPlaylistParser = JsonPlaylistParser(),
    private val siteScraper: SiteProviderScraper = SiteProviderScraper(),
    private val streamSniffer: BackgroundStreamSniffer = BackgroundStreamSniffer(context)
) {
    private val prefs = context.getSharedPreferences("falcontv_prefs", Context.MODE_PRIVATE)
    private val gson = Gson()

    @Volatile
    private var currentCfCookie: String? = null
    @Volatile
    private var currentCfUserAgent: String? = null
    @Volatile
    private var currentCfHtml: String? = null

    fun updateCloudflareCredentials(cookie: String, userAgent: String, html: String?) {
        currentCfCookie = cookie
        currentCfUserAgent = userAgent
        currentCfHtml = html
    }

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .followRedirects(true)
        .addInterceptor { chain ->
            var request = chain.request()
            currentCfUserAgent?.let { request = request.newBuilder().header("User-Agent", it).build() }
            currentCfCookie?.let { request = request.newBuilder().header("Cookie", it).build() }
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
        
        // Önce normal istek atmayı dener, Cloudflare 403 veya 503 verirse Bypass denemesi yapar
        var result = siteScraper.fetchCatalog(provider, currentCfUserAgent, currentCfCookie, currentCfHtml)
        currentCfHtml = null
        
        if (result.isFailure) {
            val msg = result.exceptionOrNull()?.message ?: ""
            if (msg.contains("HTTP 403") || msg.contains("HTTP 503")) {
                return Result.failure(Exception("CLOUDFLARE_REQUIRED:${provider.mainUrl}"))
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
        var result = siteScraper.search(provider, query, currentCfUserAgent, currentCfCookie, currentCfHtml)
        currentCfHtml = null
        if (result.isFailure) {
            val msg = result.exceptionOrNull()?.message ?: ""
            if (msg.contains("HTTP 403") || msg.contains("HTTP 503")) {
                return Result.failure(Exception("CLOUDFLARE_REQUIRED:${provider.mainUrl}"))
            }
        }
        return result
    }

    suspend fun searchMovieWatchPageHtml(title: String): String? = withContext(Dispatchers.IO) {
        try {
            val encodedQuery = java.net.URLEncoder.encode(title, "UTF-8")
            val searchUrl = "https://www.hdfilmcehennemi.life/search/"
            val formBody = okhttp3.FormBody.Builder().add("query", title).build()
            val req = Request.Builder()
                .url(searchUrl)
                .post(formBody)
                .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Safari/537.36")
                .header("Accept", "application/json, text/javascript, */*; q=0.01")
                .header("X-Requested-With", "XMLHttpRequest")
                .header("Referer", "https://www.hdfilmcehennemi.life/")
                .build()

            val resp = client.newCall(req).execute()
            val bodyText = resp.body?.string() ?: ""
            android.util.Log.d("FalconTV", "searchMovieWatchPageHtml API resp: $bodyText")

            if (bodyText.contains("result")) {
                val root = JsonParser.parseString(bodyText).asJsonObject
                if (root.has("result")) {
                    val arr = root.getAsJsonArray("result")
                    if (arr.size() > 0) {
                        val firstObj = arr.get(0).asJsonObject
                        val slug = firstObj.get("slug")?.asString
                        val slugPrefix = firstObj.get("slug_prefix")?.asString ?: ""
                        val urlPart = firstObj.get("url")?.asString ?: if (!slug.isNullOrBlank()) "$slugPrefix$slug" else null

                        if (!urlPart.isNullOrBlank()) {
                            val fullUrl = if (urlPart.startsWith("http")) urlPart else "https://www.hdfilmcehennemi.life/$urlPart"
                            val finalUrl = if (fullUrl.endsWith("/")) fullUrl else "$fullUrl/"
                            android.util.Log.d("FalconTV", "searchMovieWatchPageHtml matched API url: $finalUrl")
                            return@withContext finalUrl
                        }
                    }
                }
            }

            val htmlSearchUrl = "https://www.hdfilmcehennemi.life/arama/$encodedQuery/"
            val htmlReq = Request.Builder().url(htmlSearchUrl).header("User-Agent", "Mozilla/5.0").build()
            val htmlResp = client.newCall(htmlReq).execute()
            val html = htmlResp.body?.string() ?: ""
            val doc = org.jsoup.Jsoup.parse(html, htmlSearchUrl)
            val firstLink = doc.select("a[href]").firstOrNull { 
                val href = it.attr("abs:href")
                href.contains("hdfilmcehennemi") && !href.contains("/arama/") && !href.contains("/category/") && (href.contains("-izle") || href.contains("/film/"))
            }
            firstLink?.attr("abs:href")
        } catch (e: Exception) {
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

        var result = siteScraper.fetchContentDetail(detailUrl, currentCfUserAgent, currentCfCookie, currentCfHtml)
        currentCfHtml = null
        if (result.isFailure) {
            val msg = result.exceptionOrNull()?.message ?: ""
            if (msg.contains("HTTP 403") || msg.contains("HTTP 503")) {
                return Result.failure(Exception("CLOUDFLARE_REQUIRED:${detailUrl}"))
            }
        }
        return result
    }

    suspend fun extractEpisodeStream(episodeUrl: String): Result<MediaItem> {
        if (episodeUrl.endsWith(".m3u8") || episodeUrl.endsWith(".mp4") || episodeUrl.contains(".m3u8?") ||
            (episodeUrl.contains("vixolity", ignoreCase = true) && episodeUrl.contains("/vs/", ignoreCase = true))) {
            return Result.success(
                MediaItem(
                    title = "Video",
                    streamUrl = episodeUrl,
                    referer = episodeUrl
                )
            )
        }

        val staticResult = siteScraper.extractStreamFromEpisode(episodeUrl, currentCfUserAgent, currentCfCookie, currentCfHtml)
        currentCfHtml = null
        if (staticResult.isSuccess) {
            val stream = staticResult.getOrNull()
            if (stream != null && (stream.contains(".m3u8") || stream.contains(".mp4") || stream.contains("sibnet.ru"))) {
                return Result.success(
                    MediaItem(
                        title = "Video",
                        streamUrl = stream,
                        referer = episodeUrl
                    )
                )
            }
        }

        val sniffResult = streamSniffer.sniffStreamUrl(episodeUrl)
        return sniffResult.map { res ->
            val headers = mutableMapOf<String, String>()
            res.cookie?.let { headers["Cookie"] = it }
            headers["Referer"] = episodeUrl
            MediaItem(
                title = "Video",
                streamUrl = res.url,
                headers = headers,
                referer = episodeUrl
            )
        }
    }

    fun getDefaultSiteProviders(): List<SiteProvider> {
        return listOf(
            SiteProvider(
                name = "HdFilmCehennemi",
                mainUrl = "https://www.hdfilmcehennemi.life",
                description = "HdFilmCehennemi — Full HD Türkçe Dublaj & Altyazılı Film/Dizi Arşivi",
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
            ),
            SiteProvider(
                name = "HdFilmCehennemi",
                mainUrl = "https://www.hdfilmcehennemi.de",
                description = "HdFilmCehennemi — Türkçe dublaj/altyazılı film arşivi",
                version = "v2",
                language = "TR"
            )
        )
    }
}
