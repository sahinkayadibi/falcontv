package com.example.falcontv.data.scraper

import com.example.falcontv.data.model.ContentDetail
import com.example.falcontv.data.model.ContentItem
import com.example.falcontv.data.model.Episode
import com.example.falcontv.data.model.SiteProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.jsoup.Jsoup
import java.util.regex.Pattern
import com.google.gson.JsonParser
import okhttp3.FormBody

class SiteProviderScraper(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, java.util.concurrent.TimeUnit.SECONDS)
        .readTimeout(15, java.util.concurrent.TimeUnit.SECONDS)
        .followRedirects(true)
        .build()
) {
    private val userAgent = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/122.0.0.0 Safari/537.36"

    private fun getRealDomain(provider: SiteProvider): String {
        val name = provider.name.lowercase()
        return when {
            name.contains("hdfilmcehennemi") -> if (provider.mainUrl.startsWith("http")) provider.mainUrl.trimEnd('/') else "https://www.hdfilmcehennemi.life"
            name.contains("dizibox") -> "https://www.dizibox.pw"
            else -> provider.mainUrl.substringBefore(".cs3").trimEnd('/')
        }
    }

    suspend fun fetchCatalog(provider: SiteProvider, ua: String? = null, cookie: String? = null, htmlFromWebView: String? = null): Result<List<ContentItem>> = withContext(Dispatchers.IO) {
        try {
            val domain = getRealDomain(provider)
            val isHdFilm = provider.name.contains("HdFilmCehennemi", ignoreCase = true)
            val catalogUrl = if (isHdFilm) {
                "$domain/category/tavsiye-filmler-izle2/page/1/"
            } else {
                domain
            }

            val html = if (htmlFromWebView != null) {
                htmlFromWebView
            } else {
                val reqBuilder = Request.Builder()
                    .url(catalogUrl)
                    .header("User-Agent", ua ?: userAgent)
                    .header("Referer", domain)
                    
                cookie?.let { reqBuilder.header("Cookie", it) }
                val req = reqBuilder.build()

                val response = client.newCall(req).execute()
                if (!response.isSuccessful) {
                    return@withContext Result.failure(Exception("Siteye erişilemedi: HTTP ${response.code}"))
                }
                response.body?.string() ?: ""
            }

            val doc = Jsoup.parse(html, catalogUrl)
            val items = mutableListOf<ContentItem>()

            val elements = doc.select("article, .poster-item, .film-box, .anime-card, .entry, .post, .item, .col-item, .card, .poster, .card-movie, .movie-poster, div.card-body div.row div.poster-container, div.card-body div.row div.col-6")
            for (el in elements) {
                val linkEl = el.select("a").first() ?: continue
                val detailUrl = linkEl.attr("abs:href")
                if (detailUrl.isBlank()) continue

                val title = el.select(".title, h2, h3, h4, .name").first()?.text()
                    ?: linkEl.attr("title").ifEmpty { linkEl.select("img").attr("alt") }

                if (title.isBlank()) continue

                val imgEl = el.select("img").first()
                var poster = imgEl?.attr("abs:src") ?: ""
                if (poster.isBlank() || poster.contains("data:image")) {
                    poster = imgEl?.attr("abs:data-src") ?: imgEl?.attr("abs:data-lazy-src") ?: ""
                }

                items.add(
                    ContentItem(
                        title = title.trim(),
                        posterUrl = poster,
                        detailUrl = detailUrl,
                        category = provider.name,
                        providerName = provider.name
                    )
                )
            }

            if (items.isEmpty()) {
                val allLinks = doc.select("a[href]")
                for (a in allLinks) {
                    val href = a.attr("abs:href")
                    val text = a.text().trim()
                    val img = a.select("img").attr("abs:src")

                    if (text.length > 3 && (href.contains("/dizi/") || href.contains("/anime/") || href.contains("/film/") || href.contains("/izle/"))) {
                        items.add(
                            ContentItem(
                                title = text,
                                posterUrl = img,
                                detailUrl = href,
                                category = provider.name,
                                providerName = provider.name
                            )
                        )
                    }
                }
            }

            Result.success(items.distinctBy { it.detailUrl })
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun search(provider: SiteProvider, query: String, ua: String? = null, cookie: String? = null, htmlFromWebView: String? = null): Result<List<ContentItem>> = withContext(Dispatchers.IO) {
        try {
            val domain = getRealDomain(provider)
            val isHdFilm = provider.name.contains("HdFilmCehennemi", ignoreCase = true)
            
            val searchUrl = if (isHdFilm) {
                "$domain/search/"
            } else {
                "$domain/?s=${query.trim()}"
            }
            
            val html = if (htmlFromWebView != null) {
                htmlFromWebView
            } else {
                val reqBuilder = if (isHdFilm) {
                    val formBody = FormBody.Builder().add("query", query).build()
                    Request.Builder()
                        .url(searchUrl)
                        .post(formBody)
                        .header("User-Agent", ua ?: userAgent)
                        .header("Accept", "application/json, text/javascript, */*; q=0.01")
                        .header("X-Requested-With", "XMLHttpRequest")
                        .header("Referer", "$domain/")
                } else {
                    Request.Builder()
                        .url(searchUrl)
                        .header("User-Agent", ua ?: userAgent)
                        .header("Referer", domain)
                }
                    
                cookie?.let { reqBuilder.header("Cookie", it) }
                val req = reqBuilder.build()

                val response = client.newCall(req).execute()
                response.body?.string() ?: ""
            }
            val items = mutableListOf<ContentItem>()
            
            if (isHdFilm) {
                try {
                    val root = JsonParser.parseString(html).asJsonObject
                    if (root.has("result")) {
                        val resultArr = root.getAsJsonArray("result")
                        for (i in 0 until resultArr.size()) {
                            val obj = resultArr.get(i).asJsonObject
                            val title = obj.get("title")?.asString ?: continue
                            val slug = obj.get("slug")?.asString
                            val slugPrefix = obj.get("slug_prefix")?.asString ?: ""
                            val urlPart = obj.get("url")?.asString ?: if (!slug.isNullOrBlank()) "$slugPrefix$slug" else continue
                            val posterPart = obj.get("poster")?.asString ?: ""

                            val detailUrl = if (urlPart.startsWith("http")) urlPart else "$domain/$urlPart"
                            var poster = if (posterPart.startsWith("http")) posterPart else "$domain/uploads/poster/$posterPart"
                            if (poster.endsWith("/")) poster = poster.dropLast(1)

                            items.add(
                                ContentItem(
                                    title = title,
                                    posterUrl = poster,
                                    detailUrl = detailUrl,
                                    category = provider.name,
                                    providerName = provider.name
                                )
                            )
                        }
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            } else {
                val doc = Jsoup.parse(html, searchUrl)
                val elements = doc.select("article, .poster-item, .film-box, .anime-card, .entry, .post, .item, .card, .poster, .card-movie, .poster-container")
                for (el in elements) {
                    val linkEl = el.select("a").first() ?: continue
                    val detailUrl = linkEl.attr("abs:href")
                    val title = el.select(".title, h2, h3, h4, .name").text().ifEmpty { linkEl.attr("title") }.ifEmpty { el.select("img").attr("alt") }
                    val poster = el.select("img").attr("abs:src").ifEmpty { el.select("img").attr("abs:data-src") }
    
                    if (title.isNotBlank() && detailUrl.isNotBlank()) {
                        items.add(
                            ContentItem(
                                title = title,
                                posterUrl = poster,
                                detailUrl = detailUrl,
                                category = provider.name,
                                providerName = provider.name
                            )
                        )
                    }
                }
            }
            Result.success(items.distinctBy { it.detailUrl })
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun fetchContentDetail(detailUrl: String, ua: String? = null, cookie: String? = null, htmlFromWebView: String? = null): Result<ContentDetail> = withContext(Dispatchers.IO) {
        try {
            val html = if (htmlFromWebView != null) {
                htmlFromWebView
            } else {
                val reqBuilder = Request.Builder()
                    .url(detailUrl)
                    .header("User-Agent", ua ?: userAgent)
                    
                cookie?.let { reqBuilder.header("Cookie", it) }
                val req = reqBuilder.build()

                val response = client.newCall(req).execute()
                response.body?.string() ?: ""
            }
            val doc = Jsoup.parse(html, detailUrl)

            val title = doc.select("h1, .entry-title, .anime-title, .title").first()?.text() ?: "İçerik Detayı"
            val description = doc.select(".description, .synopsis, .summary, .entry-content p, #sinopsis p, .ozet, .movie-summary").text()
            val posterUrl = doc.select(".poster img, .cover img, .anime-poster img, .movie-poster img").attr("abs:src")

            val episodes = mutableListOf<Episode>()
            val epElements = doc.select(".episodes a, .bolumler a, .episode-list a, ul.episodes li a, .list-episodes a, select option")

            for (el in epElements) {
                val epUrl = el.attr("abs:href").ifEmpty { el.attr("value") }
                val epTitle = el.text().trim().ifEmpty { "Bölüm ${episodes.size + 1}" }

                if (epUrl.isNotBlank() && (epUrl.startsWith("http://") || epUrl.startsWith("https://"))) {
                    episodes.add(Episode(title = epTitle, url = epUrl))
                }
            }

            if (episodes.isEmpty()) {
                episodes.add(Episode(title = "Hemen İzle", url = detailUrl))
            }

            Result.success(
                ContentDetail(
                    title = title,
                    posterUrl = posterUrl,
                    description = description,
                    episodes = episodes.distinctBy { it.url }
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun extractStreamFromEpisode(episodeUrl: String, ua: String? = null, cookie: String? = null, htmlFromWebView: String? = null): Result<String> = withContext(Dispatchers.IO) {
        try {
            val html = if (htmlFromWebView != null) {
                htmlFromWebView
            } else {
                val reqBuilder = Request.Builder()
                    .url(episodeUrl)
                    .header("User-Agent", ua ?: userAgent)
                    .header("Referer", episodeUrl)
                    
                cookie?.let { reqBuilder.header("Cookie", it) }
                val req = reqBuilder.build()

                val response = client.newCall(req).execute()
                response.body?.string() ?: ""
            }
            val doc = Jsoup.parse(html, episodeUrl)

            // 1. Direct <video> or <source> tags
            val videoSrc = doc.select("video source").attr("src").ifEmpty { doc.select("video").attr("src") }
            if (videoSrc.isNotBlank()) {
                return@withContext Result.success(buildAbsUrl(episodeUrl, videoSrc))
            }

            // 2. Scan ALL iframe / embed elements and resolve them to direct .mp4 / .m3u8 stream links
            val allIframes = doc.select("iframe[src], iframe[data-src], iframe[data-url], iframe[data-video]")
            for (iframe in allIframes) {
                val rawSrc = iframe.attr("src")
                    .ifEmpty { iframe.attr("data-src") }
                    .ifEmpty { iframe.attr("data-url") }
                    .ifEmpty { iframe.attr("data-video") }

                if (rawSrc.isBlank() || rawSrc.startsWith("about:") || rawSrc.startsWith("javascript:")) continue
                
                // HdFilmCehennemi için url çözümleme
                var processedSrc = rawSrc
                if(processedSrc.startsWith("//")) {
                     processedSrc = "https:$processedSrc"
                }

                val fullIframeUrl = buildAbsUrl(episodeUrl, processedSrc)

                // Try dedicated host resolvers first
                val resolvedStream = resolveVideoHost(fullIframeUrl, episodeUrl)
                if (resolvedStream != null) {
                    return@withContext Result.success(resolvedStream)
                }
            }

            // 3. Scan option tab links (server selector sub-pages)
            val optionLinks = doc.select("nav.card-nav a[href], .nav-tabs a[href], .options-list a[href], .video-options a[href]")
            for (opt in optionLinks) {
                val optUrl = opt.attr("abs:href")
                if (optUrl.isBlank() || optUrl == episodeUrl) continue
                try {
                    val optReq = Request.Builder().url(optUrl).header("User-Agent", userAgent).header("Referer", episodeUrl).build()
                    val optResp = client.newCall(optReq).execute()
                    val optHtml = optResp.body?.string() ?: ""
                    val optDoc = Jsoup.parse(optHtml, optUrl)

                    val optIframes = optDoc.select("iframe[src], iframe[data-src], iframe[data-url]")
                    for (iframe in optIframes) {
                        val rawSrc = iframe.attr("src").ifEmpty { iframe.attr("data-src") }.ifEmpty { iframe.attr("data-url") }
                        if (rawSrc.isBlank() || rawSrc.startsWith("about:") || rawSrc.startsWith("javascript:")) continue
                        val fullIframeUrl = buildAbsUrl(optUrl, if (rawSrc.startsWith("//")) "https:$rawSrc" else rawSrc)
                        val resolvedStream = resolveVideoHost(fullIframeUrl, optUrl)
                        if (resolvedStream != null) {
                            return@withContext Result.success(resolvedStream)
                        }
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }

            // 4. Scan data-url / data-src attributes on div, button, li elements (server selector tabs)
            val dataElements = doc.select("[data-url], [data-src], [data-video], [data-embed]")
            for (el in dataElements) {
                val dataVal = el.attr("data-url")
                    .ifEmpty { el.attr("data-src") }
                    .ifEmpty { el.attr("data-video") }
                    .ifEmpty { el.attr("data-embed") }

                if (dataVal.contains(".m3u8") || dataVal.contains(".mp4")) {
                    return@withContext Result.success(buildAbsUrl(episodeUrl, dataVal))
                } else if (dataVal.startsWith("http://") || dataVal.startsWith("https://") || dataVal.startsWith("//")) {
                    val fullUrl = buildAbsUrl(episodeUrl, dataVal)
                    val resolvedStream = resolveVideoHost(fullUrl, episodeUrl)
                    if (resolvedStream != null) return@withContext Result.success(resolvedStream)
                }
            }

            // 4. Regex search for direct .m3u8 or .mp4 inside page script tags
            val directStream = findDirectMediaUrl(html)
            if (directStream != null) {
                return@withContext Result.success(directStream)
            }

            Result.failure(Exception("Bölüm sayfasından doğrudan oynatılabilir video adresi çıkarılamadı."))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Dedicated resolver for major video hosts (Rapidrame, HdFilmCehennemi, Sibnet, Vidmoly, OK.ru, VK, Fembed, HLS/MP4 embed pages).
     */
    private fun resolveVideoHost(embedUrl: String, parentReferer: String): String? {
        try {
            // Rapidrame / HdFilmCehennemi Local Player Resolver
            if (embedUrl.contains("hdfilmcehennemi") || embedUrl.contains("rapidrame") || embedUrl.contains("kayan.site") || embedUrl.contains("/player/")) {
                val req = Request.Builder()
                    .url(embedUrl)
                    .header("User-Agent", userAgent)
                    .header("Referer", parentReferer)
                    .build()
                val resp = client.newCall(req).execute()
                val html = resp.body?.string() ?: ""

                val scriptTags = Jsoup.parse(html, embedUrl).select("script")
                for (s in scriptTags) {
                    val scriptData = s.data()
                    val textToSearch = if (scriptData.contains("eval(function")) unpackJs(scriptData) else scriptData

                    val fileLinkPattern = Pattern.compile("""file_link\s*=\s*["']([^"']+)["']""")
                    val flMatcher = fileLinkPattern.matcher(textToSearch)
                    if (flMatcher.find()) {
                        val encoded = flMatcher.group(1)
                        if (encoded != null) {
                            val decoded = decodeBase64(encoded)
                            if (decoded != null) return decoded
                        }
                    }

                    val directMedia = findDirectMediaUrl(textToSearch)
                    if (directMedia != null) return directMedia
                }
            }

            // Sibnet Direct Resolver
            if (embedUrl.contains("sibnet.ru")) {
                val req = Request.Builder()
                    .url(embedUrl)
                    .header("User-Agent", userAgent)
                    .header("Referer", "https://video.sibnet.ru/")
                    .build()
                val resp = client.newCall(req).execute()
                val html = resp.body?.string() ?: ""
                val pattern = Pattern.compile("""/v/[^\s"'<>]+\.mp4""")
                val matcher = pattern.matcher(html)
                if (matcher.find()) {
                    return "https://video.sibnet.ru" + matcher.group(0)
                }
            }

            // Vidmoly Direct Resolver
            if (embedUrl.contains("vidmoly")) {
                val req = Request.Builder()
                    .url(embedUrl)
                    .header("User-Agent", userAgent)
                    .header("Referer", "https://vidmoly.me/")
                    .build()
                val resp = client.newCall(req).execute()
                val html = resp.body?.string() ?: ""
                val pattern = Pattern.compile("""file\s*:\s*["'](https?://[^\s"'<>]+\.m3u8[^\s"'<>]*)["']""")
                val matcher = pattern.matcher(html)
                if (matcher.find()) {
                    return matcher.group(1)
                }
            }

            // OK.ru Direct Resolver
            if (embedUrl.contains("ok.ru") || embedUrl.contains("odnoklassniki")) {
                val req = Request.Builder()
                    .url(embedUrl)
                    .header("User-Agent", userAgent)
                    .build()
                val resp = client.newCall(req).execute()
                val html = resp.body?.string() ?: ""
                val pattern = Pattern.compile("""(https?://[^\s"'<>]+\.(?:m3u8|mp4)[^\s"'<>]*\?*[^"']*)""")
                val matcher = pattern.matcher(html)
                if (matcher.find()) {
                    return matcher.group(1)
                }
            }

            // Generic HTTP Fetch on Embed Page to extract HLS/MP4 link
            val req = Request.Builder()
                .url(embedUrl)
                .header("User-Agent", userAgent)
                .header("Referer", parentReferer)
                .build()

            val resp = client.newCall(req).execute()
            if (resp.isSuccessful) {
                val embedHtml = resp.body?.string() ?: ""
                val foundUrl = findDirectMediaUrl(embedHtml)
                if (foundUrl != null) return foundUrl
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return null
    }

    private fun unpackJs(packedJs: String): String {
        try {
            val pattern = Pattern.compile("""eval\(function\(p,a,c,k,e,d\)\{.*?\}\('(.*?)',(\d+),(\d+),'(.*?)'\.split\('\|'\)""", Pattern.DOTALL)
            val matcher = pattern.matcher(packedJs)
            if (matcher.find()) {
                val p = matcher.group(1) ?: return packedJs
                val a = matcher.group(2)?.toIntOrNull() ?: 10
                val c = matcher.group(3)?.toIntOrNull() ?: 0
                val k = matcher.group(4)?.split("|") ?: emptyList()

                var result = p
                for (i in c - 1 downTo 0) {
                    val key = if (i < k.size && k[i].isNotEmpty()) k[i] else i.toString(a)
                    val radixStr = i.toString(a)
                    result = result.replace(Regex("\\b$radixStr\\b"), key)
                }
                return result
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return packedJs
    }

    private fun decodeBase64(str: String): String? {
        return try {
            val cleaned = str.trim()
            val decodedBytes = android.util.Base64.decode(cleaned, android.util.Base64.DEFAULT)
            val result = String(decodedBytes, Charsets.UTF_8)
            if (result.contains("http://") || result.contains("https://") || result.contains(".m3u8") || result.contains(".mp4")) {
                result
            } else null
        } catch (e: Exception) {
            null
        }
    }

    private fun findDirectMediaUrl(html: String): String? {
        // Regex search for .m3u8 or .mp4 files
        val pattern = Pattern.compile("""(https?://[^\s"'<>]+\.(?:m3u8|mp4)[^\s"'<>]*\?*[^"'<>]*)""")
        val matcher = pattern.matcher(html)
        if (matcher.find()) {
            return matcher.group(1)
        }

        // Regex for player sources array / file property
        val filePattern = Pattern.compile("""(?:file|src|source)\s*:\s*["'](https?://[^"']+)["']""")
        val fileMatcher = filePattern.matcher(html)
        if (fileMatcher.find()) {
            val url = fileMatcher.group(1)
            if (url != null && (url.contains(".m3u8") || url.contains(".mp4") || url.contains("video"))) {
                return url
            }
        }
        return null
    }

    private fun buildAbsUrl(base: String, rel: String): String {
        return if (rel.startsWith("http://") || rel.startsWith("https://")) {
            rel
        } else if (rel.startsWith("//")) {
            "https:$rel"
        } else {
            val baseTrimmed = if (base.endsWith("/")) base.dropLast(1) else base
            val relTrimmed = if (rel.startsWith("/")) rel else "/$rel"
            baseTrimmed + relTrimmed
        }
    }
}
