package com.example.falcontv.data.scraper

import com.example.falcontv.data.model.ContentDetail
import com.example.falcontv.data.model.ContentItem
import com.example.falcontv.data.model.Episode
import com.example.falcontv.data.model.SiteProvider
import com.example.falcontv.data.model.StreamSourceOption
import com.example.falcontv.data.model.SubtitleTrack
import com.google.gson.JsonParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.FormBody
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import java.net.URLEncoder
import java.util.concurrent.TimeUnit
import java.util.regex.Pattern

data class ExtractedStream(
    val streamUrl: String,
    val headers: Map<String, String> = emptyMap(),
    val referer: String? = null,
    val userAgent: String? = null,
    val isDirectStream: Boolean = true,
    val fallbackEmbedUrls: List<String> = emptyList(),
    val subtitles: List<SubtitleTrack> = emptyList(),
    val sourceOptions: List<StreamSourceOption> = emptyList(),
    val activeSourceId: String? = null,
    val audioTrackHints: List<String> = emptyList(),
    val fallbackDirectStream: ExtractedStream? = null
)

class SiteProviderScraper(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()
) {
    private enum class ProviderKind { DIZIBOX, HDFILM, OTHER }

    private companion object {
        const val DIZIBOX_BASE_URL = "https://www.dizibox.live"
        const val HDFILM_BASE_URL = "https://www.hdfilmcehennemi.nl"
        const val DEFAULT_USER_AGENT =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/130.0.0.0 Safari/537.36"

        val KNOWN_PROVIDER_DOMAINS = mapOf(
            "hdfilmcehennemi" to HDFILM_BASE_URL,
            "dizibox" to DIZIBOX_BASE_URL,
            "ddizibox" to DIZIBOX_BASE_URL,
            "anizm" to "https://anizm.net",
            "asyaanimeleri" to "https://asyaanimeleri.com",
            "asyadizi" to "https://asyadizi.com",
            "asyadizileriizle" to "https://asyadizileriizle.com",
            "asyafanatikleri" to "https://asyafanatikleri.net",
            "asyafilmizle" to "https://asyafilmizle.com",
            "asyamax" to "https://asyamax.resmi.yt",
            "asyawatch" to "https://asyawatch.net"
        )

        val DEAD_HDFILM_HOSTS = setOf(
            "hdfilmcehennemi.de",
            "www.hdfilmcehennemi.de",
            "hdfilmcehennemi.life",
            "www.hdfilmcehennemi.life",
            "hdfilmcehennemi.sh",
            "www.hdfilmcehennemi.sh"
        )

        val INVALID_TITLE_MARKERS = setOf(
            "üye girişi",
            "uye girisi",
            "giriş yap",
            "giris yap",
            "kayıt ol",
            "kayit ol",
            "login",
            "sign in",
            "menü",
            "menu"
        )
    }

    private fun normalizeName(name: String): String =
        name.lowercase().filter(Char::isLetterOrDigit)

    private fun providerKind(provider: SiteProvider): ProviderKind {
        return when (normalizeName(provider.name)) {
            "hdfilmcehennemi" -> ProviderKind.HDFILM
            "dizibox", "ddizibox" -> ProviderKind.DIZIBOX
            else -> ProviderKind.OTHER
        }
    }

    fun resolveProviderDomain(provider: SiteProvider): String {
        val configuredUrl = provider.mainUrl.trim()
        val parsed = configuredUrl.toHttpUrlOrNull()
        val configuredHost = parsed?.host?.lowercase().orEmpty()
        val isPluginBinaryUrl = configuredUrl.endsWith(".cs3", ignoreCase = true) ||
            configuredHost.contains("githubusercontent.com") ||
            configuredHost.contains("github.com")

        return when (providerKind(provider)) {
            ProviderKind.DIZIBOX -> {
                if (!isPluginBinaryUrl && configuredHost.contains("dizibox")) {
                    parsed?.newBuilder()?.encodedPath("/")?.query(null)?.fragment(null)?.build()?.toString()?.trimEnd('/')
                        ?: DIZIBOX_BASE_URL
                } else {
                    DIZIBOX_BASE_URL
                }
            }
            ProviderKind.HDFILM -> {
                if (!isPluginBinaryUrl &&
                    configuredHost.contains("hdfilmcehennemi") &&
                    configuredHost !in DEAD_HDFILM_HOSTS
                ) {
                    parsed?.newBuilder()?.encodedPath("/")?.query(null)?.fragment(null)?.build()?.toString()?.trimEnd('/')
                        ?: HDFILM_BASE_URL
                } else {
                    HDFILM_BASE_URL
                }
            }
            ProviderKind.OTHER -> {
                if (!isPluginBinaryUrl && configuredHost.isNotBlank()) {
                    configuredUrl.trimEnd('/')
                } else {
                    KNOWN_PROVIDER_DOMAINS[normalizeName(provider.name)]
                        ?: configuredUrl.substringBefore(".cs3").trimEnd('/')
                }
            }
        }
    }

    private fun extractEpisodeCode(title: String, url: String): String {
        val haystack = "$title $url"
        val patterns = listOf(
            Regex("""(?i)\bS\s*(\d{1,2})\s*E\s*(\d{1,3})\b"""),
            Regex("""(?i)\b(\d{1,2})\s*[. -]*sezon\b.*?\b(\d{1,3})\s*[. -]*(?:bölüm|bolum|episode|ep)\b"""),
            Regex("""(?i)\b(?:sezon|season)\s*(\d{1,2})\b.*?\b(?:bölüm|bolum|episode|ep)\s*(\d{1,3})\b"""),
            Regex("""(?i)-(\d{1,2})-sezon-(\d{1,3})-bolum"""),
            Regex("""(?i)\b(\d{1,2})\s*x\s*(\d{1,3})\b""")
        )
        val match = patterns.firstNotNullOfOrNull { it.find(haystack) } ?: return ""
        val season = match.groupValues[1].toIntOrNull() ?: return ""
        val episode = match.groupValues[2].toIntOrNull() ?: return ""
        return "S$season B$episode"
    }

    private fun buildGetRequest(
        url: String,
        ua: String?,
        cookie: String?,
        referer: String? = null
    ): Request {
        val builder = Request.Builder()
            .url(url)
            .header("User-Agent", ua ?: DEFAULT_USER_AGENT)
            .header("Accept-Language", "tr-TR,tr;q=0.9,en-US;q=0.8,en;q=0.7")
        if (!referer.isNullOrBlank()) {
            builder.header("Referer", referer)
        }
        if (!cookie.isNullOrBlank()) {
            builder.header("Cookie", cookie)
        }
        return builder.build()
    }

    private fun isIgnoredLink(url: String, title: String): Boolean {
        val lowerUrl = url.lowercase()
        val lowerTitle = title.trim().lowercase()
        if (lowerTitle.isBlank() || lowerTitle in INVALID_TITLE_MARKERS) return true
        if (lowerUrl.isBlank() || lowerUrl.startsWith("javascript:") || lowerUrl.startsWith("#")) return true
        if (lowerUrl.contains("/giris") || lowerUrl.contains("/kayit") || lowerUrl.contains("/uye") ||
            lowerUrl.contains("/iletisim") || lowerUrl.contains("/hakkimizda") ||
            lowerUrl.contains("wp-login") || lowerUrl.contains("dmca")
        ) return true
        return false
    }

    suspend fun fetchCatalog(
        provider: SiteProvider,
        ua: String? = null,
        cookie: String? = null,
        htmlFromWebView: String? = null
    ): Result<List<ContentItem>> = withContext(Dispatchers.IO) {
        try {
            val domain = resolveProviderDomain(provider)
            val kind = providerKind(provider)
            val catalogUrl = "$domain/"

            if (kind == ProviderKind.HDFILM && htmlFromWebView == null) {
                val apiItems = fetchHdFilmCatalogViaApi(domain, provider.name, ua, cookie)
                if (apiItems.isNotEmpty()) {
                    return@withContext Result.success(apiItems.distinctBy { it.detailUrl })
                }
            }

            val html = if (htmlFromWebView != null) {
                htmlFromWebView
            } else {
                val req = buildGetRequest(catalogUrl, ua, cookie, referer = domain)
                client.newCall(req).execute().use { response ->
                    if (!response.isSuccessful) {
                        return@withContext Result.failure(Exception("Siteye erişilemedi: HTTP ${response.code}"))
                    }
                    response.body?.string() ?: ""
                }
            }

            val doc = Jsoup.parse(html, catalogUrl)
            val items = mutableListOf<ContentItem>()

            val elements = when (kind) {
                ProviderKind.DIZIBOX -> doc.select(
                    "article.detailed-article, article, .series-item, .dizi-item, .poster-item, .post, .item, .card"
                )
                ProviderKind.HDFILM -> doc.select(
                    "div.poster-container, article, .film-box, .movie-item, .film-item, .poster-item, .movie-poster, .card-movie, .item"
                )
                ProviderKind.OTHER -> doc.select(
                    "article, .poster-item, .film-box, .anime-card, .entry, .post, .item, .col-item, .card, .poster, .card-movie, .movie-poster, .poster-container"
                )
            }

            for (el in elements) {
                val linkEl = when (kind) {
                    ProviderKind.DIZIBOX -> el.selectFirst("h3 a[href], h2 a[href], a.poster-link[href], a[href*=/diziler/], a[href]")
                    else -> el.selectFirst("a[href]")
                } ?: continue
                val detailUrl = linkEl.attr("abs:href")
                val title = el.selectFirst("h2.title, h3 a, .title, .name, h2, h3, h4")?.text()?.trim().orEmpty()
                    .ifBlank { linkEl.attr("title").trim() }
                    .ifBlank { el.select("img").attr("alt").trim() }
                    .ifBlank { linkEl.text().trim() }

                if (isIgnoredLink(detailUrl, title)) continue

                val imgEl = el.selectFirst("img")
                var poster = imgEl?.let {
                    it.absUrl("data-src")
                        .ifBlank { it.absUrl("data-lazy-src") }
                        .ifBlank { it.absUrl("data-original") }
                        .ifBlank { it.absUrl("src") }
                }.orEmpty()
                if (poster.contains("data:image")) {
                    poster = ""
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
                    val text = a.text().trim().ifBlank { a.attr("title").trim() }
                    val img = a.selectFirst("img")?.let {
                        it.absUrl("data-src").ifBlank { it.absUrl("src") }
                    }.orEmpty()

                    val isContentPath = when (kind) {
                        ProviderKind.DIZIBOX -> href.contains("/diziler/") || href.contains("/dizi/") || href.contains("-sezon-")
                        ProviderKind.HDFILM -> href.contains("/film/") || href.contains("-izle") || href.contains("/dizi/")
                        ProviderKind.OTHER -> href.contains("/dizi/") || href.contains("/anime/") || href.contains("/film/") || href.contains("/izle/")
                    }
                    if (text.length > 2 && isContentPath && !isIgnoredLink(href, text)) {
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

    private fun fetchHdFilmCatalogViaApi(
        domain: String,
        providerName: String,
        ua: String?,
        cookie: String?
    ): List<ContentItem> {
        val items = mutableListOf<ContentItem>()
        val endpoints = listOf(
            "$domain/load/page/1/home/" to "Film",
            "$domain/load/page/1/home-series/" to "Dizi"
        )
        for ((url, typeCategory) in endpoints) {
            try {
                val reqBuilder = Request.Builder()
                    .url(url)
                    .header("User-Agent", ua ?: DEFAULT_USER_AGENT)
                    .header("Accept", "*/*")
                    .header("X-Requested-With", "fetch")
                    .header("Referer", "$domain/")
                if (!cookie.isNullOrBlank()) {
                    reqBuilder.header("Cookie", cookie)
                }
                val body = client.newCall(reqBuilder.build()).execute().use { resp ->
                    if (!resp.isSuccessful) return@use ""
                    resp.body?.string() ?: ""
                }
                if (body.isBlank() || body.contains("Sayfa Bulunamadı", ignoreCase = true)) continue
                val htmlChunk = try {
                    val obj = JsonParser.parseString(body).asJsonObject
                    obj.get("html")?.asString.orEmpty()
                } catch (_: Exception) {
                    body
                }
                if (htmlChunk.isBlank()) continue
                val doc = Jsoup.parse(htmlChunk, "$domain/")
                for (anchor in doc.select("a.poster[href], a[href]")) {
                    val detailUrl = anchor.attr("abs:href")
                    val title = anchor.attr("title").trim()
                        .ifBlank { anchor.selectFirst("strong.poster-title, h2.title, .title")?.text()?.trim().orEmpty() }
                    if (isIgnoredLink(detailUrl, title)) continue
                    val img = anchor.selectFirst("img")
                    var poster = img?.let {
                        it.absUrl("data-src")
                            .ifBlank { it.absUrl("data-lazy-src") }
                            .ifBlank { it.absUrl("src") }
                    }.orEmpty()
                    if (poster.contains("data:image")) poster = ""
                    val year = anchor.select("div.poster-meta span")
                        .map { it.text().trim() }
                        .firstOrNull { Regex("""^(?:19|20)\d{2}$""").matches(it) }
                        .orEmpty()
                    val resolvedCategory = if (detailUrl.contains("/dizi/", ignoreCase = true)) "Dizi" else typeCategory
                    items.add(
                        ContentItem(
                            title = title,
                            posterUrl = poster,
                            detailUrl = detailUrl,
                            category = resolvedCategory,
                            providerName = providerName,
                            year = year
                        )
                    )
                }
            } catch (_: Exception) {
                // Continue to fallback
            }
        }
        return items
    }

    suspend fun search(
        provider: SiteProvider,
        query: String,
        ua: String? = null,
        cookie: String? = null,
        htmlFromWebView: String? = null
    ): Result<List<ContentItem>> = withContext(Dispatchers.IO) {
        try {
            val domain = resolveProviderDomain(provider)
            val kind = providerKind(provider)
            val isHdFilm = kind == ProviderKind.HDFILM
            val trimmedQuery = query.trim()

            val searchUrl = when (kind) {
                ProviderKind.HDFILM -> {
                    val encoded = URLEncoder.encode(trimmedQuery, "UTF-8")
                    "$domain/search/?q=$encoded"
                }
                ProviderKind.DIZIBOX -> {
                    val encoded = URLEncoder.encode(trimmedQuery, "UTF-8").replace("%20", "+")
                    "$domain/search/$encoded/"
                }
                ProviderKind.OTHER -> "$domain/".toHttpUrlOrNull()?.newBuilder()
                    ?.addQueryParameter("s", trimmedQuery)
                    ?.build()?.toString() ?: "$domain/?s=${URLEncoder.encode(trimmedQuery, "UTF-8")}"
            }

            val html = if (htmlFromWebView != null) {
                htmlFromWebView
            } else {
                val reqBuilder = if (isHdFilm) {
                    Request.Builder()
                        .url(searchUrl)
                        .header("User-Agent", ua ?: DEFAULT_USER_AGENT)
                        .header("Accept", "application/json, text/javascript, */*; q=0.01")
                        .header("X-Requested-With", "fetch")
                        .header("Referer", "$domain/")
                } else {
                    Request.Builder()
                        .url(searchUrl)
                        .header("User-Agent", ua ?: DEFAULT_USER_AGENT)
                        .header("Accept-Language", "tr-TR,tr;q=0.9")
                        .header("Referer", "$domain/")
                }

                if (!cookie.isNullOrBlank()) {
                    reqBuilder.header("Cookie", cookie)
                }

                client.newCall(reqBuilder.build()).execute().use { response ->
                    if (!response.isSuccessful) {
                        val code = response.code
                        if (isHdFilm && code == 404) {
                            val legacyReq = Request.Builder()
                                .url("$domain/search/")
                                .post(FormBody.Builder().add("query", trimmedQuery).build())
                                .header("User-Agent", ua ?: DEFAULT_USER_AGENT)
                                .header("Accept", "application/json, text/javascript, */*; q=0.01")
                                .header("X-Requested-With", "XMLHttpRequest")
                                .header("Referer", "$domain/")
                                .apply { if (!cookie.isNullOrBlank()) header("Cookie", cookie) }
                                .build()
                            val legacyBody = client.newCall(legacyReq).execute().use { legacyResp ->
                                if (legacyResp.isSuccessful) legacyResp.body?.string() ?: "" else null
                            }
                            if (!legacyBody.isNullOrBlank()) {
                                return@use legacyBody
                            }
                        }
                        if (kind == ProviderKind.DIZIBOX && code != 403 && code != 503) {
                            val fallbackItems = searchDiziboxViaCatalogFallback(provider, trimmedQuery, ua, cookie)
                            if (fallbackItems != null) {
                                return@withContext Result.success(fallbackItems)
                            }
                        }
                        return@withContext Result.failure(Exception("Site araması başarısız: HTTP $code"))
                    }
                    response.body?.string() ?: ""
                }
            }

            val items = mutableListOf<ContentItem>()

            if (isHdFilm) {
                items.addAll(parseHdFilmSearchResponse(html, domain, provider.name))
            }

            if (items.isEmpty()) {
                val doc = Jsoup.parse(html, searchUrl)
                val elements = when (kind) {
                    ProviderKind.DIZIBOX -> {
                        val detailed = doc.select("article.detailed-article")
                        if (detailed.isNotEmpty()) detailed
                        else doc.select("article, .series-item, .dizi-item, .poster-item, .post, .item, .card")
                    }
                    ProviderKind.HDFILM -> doc.select("div.poster-container, article, .film-box, .movie-item, .film-item, .poster-item, .card-movie, .item")
                    ProviderKind.OTHER -> doc.select("article, .poster-item, .film-box, .anime-card, .entry, .post, .item, .card, .poster, .card-movie, .poster-container")
                }

                for (el in elements) {
                    val linkEl = when (kind) {
                        ProviderKind.DIZIBOX -> el.selectFirst("h3 a[href], h2 a[href], a[href*=/diziler/], a[href]")
                        else -> el.selectFirst("a[href]")
                    } ?: continue
                    val detailUrl = linkEl.attr("abs:href")
                    val title = el.selectFirst("h3 a, h2.title, .title, .name, h2, h3, h4")?.text()?.trim().orEmpty()
                        .ifBlank { linkEl.attr("title").trim() }
                        .ifBlank { el.select("img").attr("alt").trim() }
                        .ifBlank { linkEl.text().trim() }
                    if (isIgnoredLink(detailUrl, title)) continue

                    val image = el.selectFirst("img")
                    val poster = image?.let {
                        it.absUrl("data-src")
                            .ifBlank { it.absUrl("data-lazy-src") }
                            .ifBlank { it.absUrl("src") }
                    }.orEmpty()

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

            if (items.isEmpty() && kind == ProviderKind.DIZIBOX) {
                val fallback = searchDiziboxViaCatalogFallback(provider, trimmedQuery, ua, cookie)
                if (!fallback.isNullOrEmpty()) {
                    return@withContext Result.success(fallback)
                }
            }

            Result.success(items.distinctBy { it.detailUrl })
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private suspend fun searchDiziboxViaCatalogFallback(
        provider: SiteProvider,
        query: String,
        ua: String?,
        cookie: String?
    ): List<ContentItem>? {
        val catalog = fetchCatalog(provider, ua, cookie).getOrNull() ?: return null
        val normalizedQuery = query.lowercase()
        val terms = normalizedQuery.split(Regex("\\s+")).filter { it.length >= 2 }
        return catalog.filter { item ->
            val title = item.title.lowercase()
            title.contains(normalizedQuery) || (terms.isNotEmpty() && terms.all(title::contains))
        }
    }

    suspend fun fetchContentDetail(
        detailUrl: String,
        ua: String? = null,
        cookie: String? = null,
        htmlFromWebView: String? = null
    ): Result<ContentDetail> = withContext(Dispatchers.IO) {
        try {
            val html = if (htmlFromWebView != null) {
                htmlFromWebView
            } else {
                val req = buildGetRequest(detailUrl, ua, cookie, referer = detailUrl)
                client.newCall(req).execute().use { response ->
                    if (!response.isSuccessful) {
                        return@withContext Result.failure(Exception("Detay sayfası yüklenemedi: HTTP ${response.code}"))
                    }
                    response.body?.string() ?: ""
                }
            }
            val doc = Jsoup.parse(html, detailUrl)
            val isDizibox = detailUrl.contains("dizibox", ignoreCase = true)
            val isHdFilm = detailUrl.contains("hdfilmcehennemi", ignoreCase = true)

            val title = extractCleanDetailTitle(doc)
            val description = doc.select(
                "article.post-info-content > p, .post-info-content > p, article.text-white > p, .tv-story p, .series-story p, .description, .synopsis, .summary, .entry-content p, #sinopsis p, .ozet, .movie-summary, .series-summary"
            ).text().ifBlank {
                doc.selectFirst("meta[name=description]")?.attr("content").orEmpty()
            }
            val posterUrl = doc.select(
                "aside.post-info-poster img.lazyload, aside.post-info-poster img, .post-info-poster img, .poster img, .cover img, .anime-poster img, .movie-poster img, .series-poster img, img.img-fluid"
            ).firstOrNull {
                val src = it.absUrl("data-src").ifBlank { it.absUrl("src") }
                src.isNotBlank() && !src.contains("data:image")
            }?.let {
                it.absUrl("data-src").ifBlank { it.absUrl("data-lazy-src") }.ifBlank { it.absUrl("src") }
            }.orEmpty().ifBlank {
                doc.selectFirst("meta[property=og:image]")?.let { resolveUrl(detailUrl, it.attr("content")) }.orEmpty()
            }

            val episodes = mutableListOf<Episode>()

            if (isDizibox) {
                collectDiziboxEpisodes(doc, detailUrl, episodes)

                // If series detail page lists season tabs but not episodes directly, follow season pages
                if (episodes.isEmpty()) {
                    val seasonUrls = findDiziboxSeasonLinks(doc, detailUrl).take(2)
                    for (seasonUrl in seasonUrls) {
                        try {
                            val seasonReq = buildGetRequest(seasonUrl, ua, cookie, referer = detailUrl)
                            client.newCall(seasonReq).execute().use { seasonResp ->
                                if (seasonResp.isSuccessful) {
                                    val seasonHtml = seasonResp.body?.string() ?: ""
                                    val seasonDoc = Jsoup.parse(seasonHtml, seasonUrl)
                                    collectDiziboxEpisodes(seasonDoc, seasonUrl, episodes)
                                }
                            }
                        } catch (_: Exception) {
                            // Continue to next season link
                        }
                    }
                }
            }

            if (episodes.isEmpty() && isHdFilm) {
                val modernHdEpElements = doc.select("div.seasons-tab-content a[href]")
                for (el in modernHdEpElements) {
                    val epUrl = el.attr("abs:href")
                    val epTitle = el.selectFirst("h4")?.text()?.trim()
                        ?.ifBlank { el.text().trim() }
                        .orEmpty()
                        .ifBlank { "Bölüm ${episodes.size + 1}" }
                    if (epUrl.startsWith("http") && epUrl.trimEnd('/') != detailUrl.trimEnd('/')) {
                        episodes.add(
                            Episode(
                                title = epTitle,
                                url = epUrl,
                                episodeCode = extractEpisodeCode(epTitle, epUrl)
                            )
                        )
                    }
                }

                if (episodes.isEmpty()) {
                    val hdEpElements = doc.select("div#seasonsTabs-tabContent div.card-list-item a[href]")
                    for (el in hdEpElements) {
                        val epUrl = el.attr("abs:href")
                        val epTitle = el.selectFirst("h3")?.text()?.trim()
                            ?.ifBlank { el.text().trim() }
                            .orEmpty()
                            .ifBlank { "Bölüm ${episodes.size + 1}" }
                        if (epUrl.startsWith("http") && epUrl.trimEnd('/') != detailUrl.trimEnd('/')) {
                            episodes.add(
                                Episode(
                                    title = epTitle,
                                    url = epUrl,
                                    episodeCode = extractEpisodeCode(epTitle, epUrl)
                                )
                            )
                        }
                    }
                }

                if (episodes.isEmpty()) {
                    for (el in doc.select("a[href*='/bolum-']")) {
                        val epUrl = el.attr("abs:href")
                        val epTitle = el.selectFirst("h4, h3")?.text()?.trim()
                            ?.ifBlank { el.text().trim() }
                            .orEmpty()
                            .ifBlank { "Bölüm ${episodes.size + 1}" }
                        if (epUrl.startsWith("http") && epUrl.trimEnd('/') != detailUrl.trimEnd('/')) {
                            episodes.add(
                                Episode(
                                    title = epTitle,
                                    url = epUrl,
                                    episodeCode = extractEpisodeCode(epTitle, epUrl)
                                )
                            )
                        }
                    }
                }
            }

            if (episodes.isEmpty()) {
                val epElements = doc.select(
                    "a.season-episode[href], .episodes a, .episodes-list a, .episode-list a, .list-episodes a, " +
                        ".season-episodes a, .seasons a, .season-list a, .bolumler a, .bolum-list a, " +
                        ".dizi-bolumleri a, #episodes a, #bolumler a, ul.episodes li a"
                )

                for (el in epElements) {
                    val epUrl = el.attr("abs:href")
                        .ifEmpty { el.attr("abs:data-href") }
                        .ifEmpty { el.attr("abs:data-url") }
                        .ifEmpty { el.attr("value") }
                    val epTitle = el.text().trim()
                        .ifEmpty { el.attr("title").trim() }
                        .ifEmpty { el.attr("aria-label").trim() }
                        .ifEmpty { "Bölüm ${episodes.size + 1}" }

                    if (epUrl.startsWith("http") &&
                        epUrl.trimEnd('/') != detailUrl.trimEnd('/') &&
                        !isDiziboxSeriesRootUrl(epUrl)
                    ) {
                        episodes.add(
                            Episode(
                                title = epTitle,
                                url = epUrl,
                                episodeCode = extractEpisodeCode(epTitle, epUrl)
                            )
                        )
                    }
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

    private fun extractCleanDetailTitle(doc: Document): String {
        val candidates = listOf(
            doc.selectFirst("h1.section-title")?.text(),
            doc.selectFirst("div.card-header > h1")?.text(),
            doc.selectFirst("div.card-header > h2")?.text(),
            doc.selectFirst("h1.entry-title")?.text(),
            doc.selectFirst("h1")?.text(),
            doc.selectFirst(".series-title")?.text(),
            doc.selectFirst(".movie-title")?.text(),
            doc.selectFirst(".anime-title")?.text(),
            doc.selectFirst("meta[property=og:title]")?.attr("content"),
            doc.selectFirst(".title")?.text()
        )
        for (raw in candidates) {
            val cleaned = raw?.trim()
                ?.substringBefore(" izle")
                ?.removeSuffix("Filminin Bilgileri")
                ?.trim()
                .orEmpty()
            if (cleaned.isNotBlank() && cleaned.lowercase() !in INVALID_TITLE_MARKERS) {
                return cleaned
            }
        }
        return "İçerik Detayı"
    }

    private fun isDiziboxSeriesRootUrl(url: String): Boolean {
        val path = url.toHttpUrlOrNull()?.encodedPath?.trim('/') ?: return false
        return path.startsWith("diziler/") && !path.contains("-bolum") && path.count { it == '/' } <= 1
    }

    private fun collectDiziboxEpisodes(doc: Document, pageUrl: String, out: MutableList<Episode>) {
        // Primary: exact Dizibox episode anchor class ("season-episode...")
        val seasonEpLinks = doc.select("a.season-episode[href], a[class*=season-episode][href]")
        for (link in seasonEpLinks) {
            val url = link.attr("abs:href")
            if (!url.startsWith("http") || url.trimEnd('/') == pageUrl.trimEnd('/')) continue
            val epTitle = link.text().trim()
                .ifBlank { link.attr("title").trim() }
                .ifBlank { "Bölüm ${out.size + 1}" }
            out.add(
                Episode(
                    title = epTitle,
                    url = url,
                    episodeCode = extractEpisodeCode(epTitle, url)
                )
            )
        }

        if (out.isNotEmpty()) return

        // Secondary: any link whose URL clearly looks like a Dizibox episode page (-sezon-...-bolum)
        val epUrlPattern = Regex("""(?i)(?:-\d{1,2}-sezon-\d{1,3}-bolum|/bolum[-/]?\d+|\bs\d{1,2}e\d{1,3}\b)""")
        for (link in doc.select("a[href]")) {
            val url = link.attr("abs:href")
            if (!url.startsWith("http") || url.trimEnd('/') == pageUrl.trimEnd('/') || isDiziboxSeriesRootUrl(url)) continue
            if (epUrlPattern.containsMatchIn(url)) {
                val epTitle = link.text().trim()
                    .ifBlank { link.attr("title").trim() }
                    .ifBlank { "Bölüm ${out.size + 1}" }
                out.add(
                    Episode(
                        title = epTitle,
                        url = url,
                        episodeCode = extractEpisodeCode(epTitle, url)
                    )
                )
            }
        }
    }

    private fun findDiziboxSeasonLinks(doc: Document, detailUrl: String): List<String> {
        val seasonUrls = linkedSetOf<String>()
        val seasonPattern = Regex("""(?i)-\d{1,2}-sezon(?:-[^/"']+)?/?$""")

        doc.select("a[href]").forEach { link ->
            val url = link.attr("abs:href")
            if (url.startsWith("http") &&
                url.trimEnd('/') != detailUrl.trimEnd('/') &&
                !url.contains("-bolum", ignoreCase = true) &&
                (seasonPattern.containsMatchIn(url) || url.contains("/sezon/", ignoreCase = true))
            ) {
                seasonUrls.add(url)
            }
        }

        doc.select("select option[value]").forEach { opt ->
            val rawVal = opt.attr("value").trim()
            val url = resolveUrl(detailUrl, rawVal)
            if (url.startsWith("http") &&
                url.trimEnd('/') != detailUrl.trimEnd('/') &&
                !url.contains("-bolum", ignoreCase = true) &&
                seasonPattern.containsMatchIn(url)
            ) {
                seasonUrls.add(url)
            }
        }

        return seasonUrls.toList()
    }

    suspend fun extractStreamFromEpisode(
        episodeUrl: String,
        ua: String? = null,
        cookie: String? = null,
        htmlFromWebView: String? = null
    ): Result<ExtractedStream> = withContext(Dispatchers.IO) {
        try {
            val effectiveUa = ua ?: DEFAULT_USER_AGENT
            val html = if (htmlFromWebView != null) {
                htmlFromWebView
            } else {
                val req = buildGetRequest(episodeUrl, effectiveUa, cookie, referer = episodeUrl)
                client.newCall(req).execute().use { response ->
                    if (!response.isSuccessful) {
                        return@withContext Result.failure(Exception("Bölüm sayfası yüklenemedi: HTTP ${response.code}"))
                    }
                    response.body?.string() ?: ""
                }
            }
            val doc = Jsoup.parse(html, episodeUrl)

            // 0. Dizibox dedicated flow: #video-area iframe -> king.php?wmode=opaque&v=... -> #Player iframe -> /embed/sheila/
            if (episodeUrl.contains("dizibox", ignoreCase = true)) {
                val diziboxStream = extractDiziboxStream(doc, episodeUrl, effectiveUa, cookie)
                if (diziboxStream != null) {
                    return@withContext Result.success(diziboxStream)
                }
            }

            // 0.5. HDFilmCehennemi dedicated flow: div.alternative-links [data-video] -> /video/{id}/ -> Close / Rapidrame player
            if (episodeUrl.contains("hdfilmcehennemi", ignoreCase = true)) {
                val hdFilmStream = extractHdFilmCehennemiStream(doc, episodeUrl, effectiveUa, cookie)
                if (hdFilmStream != null) {
                    return@withContext Result.success(hdFilmStream)
                }
                if (isHdFilmPageWithoutVideo(doc, html)) {
                    return@withContext Result.failure(
                        Exception("NO_VIDEO_AVAILABLE:Bu içerik henüz yayınlanmamış (Pek Yakında) veya sitede oynatılabilir video kaynağı bulunmuyor.")
                    )
                }
            }

            // 1. Direct <video> or <source> tags
            val videoSrc = doc.select("video source[src], video source[data-src]").first()?.let {
                it.absUrl("src").ifBlank { it.absUrl("data-src") }
            }.orEmpty().ifEmpty {
                doc.select("video").first()?.let { it.absUrl("src").ifBlank { it.absUrl("data-src") } }.orEmpty()
            }
            if (videoSrc.isNotBlank()) {
                val absUrl = buildAbsUrl(episodeUrl, videoSrc)
                return@withContext Result.success(
                    ExtractedStream(
                        streamUrl = absUrl,
                        headers = buildPlaybackHeaders(episodeUrl, effectiveUa, cookie),
                        referer = episodeUrl,
                        userAgent = effectiveUa
                    )
                )
            }

            // 2. Scan ALL iframe / embed elements and resolve them to direct .mp4 / .m3u8 stream links
            val allIframes = doc.select("div.card-video > iframe, #video-area iframe, iframe[src], iframe[data-src], iframe[data-url], iframe[data-video], iframe[data-embed]")
            for (iframe in allIframes) {
                val rawSrc = iframe.attr("data-src")
                    .ifEmpty { iframe.attr("src") }
                    .ifEmpty { iframe.attr("data-url") }
                    .ifEmpty { iframe.attr("data-video") }
                    .ifEmpty { iframe.attr("data-embed") }

                if (rawSrc.isBlank() || rawSrc.startsWith("about:") || rawSrc.startsWith("javascript:")) continue

                val fullIframeUrl = buildAbsUrl(episodeUrl, rawSrc)
                val resolvedStream = resolveVideoHost(fullIframeUrl, episodeUrl, effectiveUa, cookie)
                if (resolvedStream != null) {
                    return@withContext Result.success(resolvedStream)
                }
            }

            // 3. Scan option tab links (server selector sub-pages, including HDFilmCehennemi card-nav)
            val optionLinks = doc.select(
                "nav.nav.card-nav.nav-slider a.nav-link[href], nav.card-nav a[href], .nav-tabs a[href], " +
                    ".nav-pills a[href], .options-list a[href], .video-options a[href], .server-list a[href], " +
                    ".player-tabs a[href], [role=tab][href]"
            )
            for (opt in optionLinks) {
                val optUrl = opt.attr("abs:href")
                if (optUrl.isBlank() || optUrl == episodeUrl || optUrl.startsWith("javascript:")) continue
                try {
                    val optReq = buildGetRequest(optUrl, effectiveUa, cookie, referer = episodeUrl)
                    val optHtml = client.newCall(optReq).execute().use { optResp ->
                        if (!optResp.isSuccessful) return@use ""
                        optResp.body?.string() ?: ""
                    }
                    if (optHtml.isBlank()) continue
                    val optDoc = Jsoup.parse(optHtml, optUrl)

                    if (optUrl.contains("dizibox", ignoreCase = true)) {
                        val diziboxStream = extractDiziboxStream(optDoc, optUrl, effectiveUa, cookie)
                        if (diziboxStream != null) {
                            return@withContext Result.success(diziboxStream)
                        }
                    }

                    val optIframes = optDoc.select("div.card-video > iframe, #video-area iframe, iframe[data-src], iframe[src], iframe[data-url]")
                    for (iframe in optIframes) {
                        val rawSrc = iframe.attr("data-src")
                            .ifEmpty { iframe.attr("src") }
                            .ifEmpty { iframe.attr("data-url") }
                        if (rawSrc.isBlank() || rawSrc.startsWith("about:") || rawSrc.startsWith("javascript:")) continue
                        val fullIframeUrl = buildAbsUrl(optUrl, rawSrc)
                        val resolvedStream = resolveVideoHost(fullIframeUrl, optUrl, effectiveUa, cookie)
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
                    val absUrl = buildAbsUrl(episodeUrl, dataVal)
                    return@withContext Result.success(
                        ExtractedStream(
                            streamUrl = absUrl,
                            headers = buildPlaybackHeaders(episodeUrl, effectiveUa, cookie),
                            referer = episodeUrl,
                            userAgent = effectiveUa
                        )
                    )
                } else if (dataVal.startsWith("http://") || dataVal.startsWith("https://") || dataVal.startsWith("//")) {
                    val fullUrl = buildAbsUrl(episodeUrl, dataVal)
                    val resolvedStream = resolveVideoHost(fullUrl, episodeUrl, effectiveUa, cookie)
                    if (resolvedStream != null) return@withContext Result.success(resolvedStream)
                }
            }

            // 5. Regex search for direct .m3u8 or .mp4 inside page script tags
            val directStream = findDirectMediaUrl(html)
            if (directStream != null) {
                return@withContext Result.success(
                    ExtractedStream(
                        streamUrl = directStream,
                        headers = buildPlaybackHeaders(episodeUrl, effectiveUa, cookie),
                        referer = episodeUrl,
                        userAgent = effectiveUa
                    )
                )
            }

            Result.failure(Exception("Bölüm sayfasından doğrudan oynatılabilir video adresi çıkarılamadı."))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun extractDiziboxStream(
        doc: Document,
        episodeUrl: String,
        ua: String,
        cookie: String?
    ): ExtractedStream? {
        val candidateIframes = doc.select("#video-area iframe[src], #video-area iframe[data-src], iframe[src*=king.php], iframe[data-src*=king.php]")
        for (iframe in candidateIframes) {
            val rawSrc = iframe.attr("src").ifBlank { iframe.attr("data-src") }
            if (rawSrc.isBlank()) continue
            val playerUrl = buildAbsUrl(episodeUrl, rawSrc)
            if (!playerUrl.contains("king.php", ignoreCase = true)) {
                val resolved = resolveVideoHost(playerUrl, episodeUrl, ua, cookie)
                if (resolved != null) return resolved
                continue
            }

            val kingUrl = if (playerUrl.contains("king.php?v=", ignoreCase = true) &&
                !playerUrl.contains("wmode=opaque", ignoreCase = true)
            ) {
                playerUrl.replace("king.php?v=", "king.php?wmode=opaque&v=")
            } else {
                playerUrl
            }

            try {
                val kingReq = buildGetRequest(kingUrl, ua, cookie, referer = episodeUrl)
                val kingHtml = client.newCall(kingReq).execute().use { resp ->
                    if (!resp.isSuccessful) return@use ""
                    resp.body?.string() ?: ""
                }
                if (kingHtml.isBlank()) continue

                val kingDoc = Jsoup.parse(kingHtml, kingUrl)
                val innerSrc = kingDoc.selectFirst("#Player iframe[src], #Player iframe[data-src], iframe[src*=/embed/], iframe[data-src*=/embed/]")
                    ?.let { it.attr("src").ifBlank { it.attr("data-src") } }
                    .orEmpty()
                if (innerSrc.isBlank()) continue

                val embedUrl = buildAbsUrl(episodeUrl, innerSrc)
                if (embedUrl.contains("/embed/")) {
                    val sheilaUrl = embedUrl.replace("/embed/", "/embed/sheila/")
                    val playlistReq = buildGetRequest(sheilaUrl, ua, null, referer = embedUrl)
                    val playlistBody = client.newCall(playlistReq).execute().use { resp ->
                        if (!resp.isSuccessful) return@use ""
                        resp.body?.string() ?: ""
                    }
                    if (playlistBody.contains("#EXTM3U")) {
                        val streamUrl = if (sheilaUrl.contains(".m3u8", ignoreCase = true) || sheilaUrl.contains("#")) {
                            sheilaUrl
                        } else {
                            "$sheilaUrl#.m3u8"
                        }
                        return ExtractedStream(
                            streamUrl = streamUrl,
                            headers = mapOf("Referer" to embedUrl, "User-Agent" to ua),
                            referer = embedUrl,
                            userAgent = ua
                        )
                    }
                }

                val fallback = resolveVideoHost(embedUrl, kingUrl, ua, cookie)
                if (fallback != null) return fallback
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
        return null
    }

    /**
     * Dedicated resolver for major video hosts (Rapidrame, HdFilmCehennemi, Sibnet, Vidmoly, OK.ru, VK, Fembed, HLS/MP4 embed pages).
     */
    private fun resolveVideoHost(
        embedUrl: String,
        parentReferer: String,
        ua: String,
        cookie: String?
    ): ExtractedStream? {
        try {
            val sameHostCookie = if (sameRegistrableHost(embedUrl, parentReferer)) cookie else null

            // Rapidrame / HdFilmCehennemi Local Player Resolver
            if (embedUrl.contains("hdfilmcehennemi") || embedUrl.contains("rapidrame") || embedUrl.contains("kayan.site") || embedUrl.contains("/player/")) {
                val req = buildGetRequest(embedUrl, ua, sameHostCookie, referer = parentReferer)
                val html = client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) "" else resp.body?.string() ?: ""
                }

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
                            if (decoded != null) {
                                return ExtractedStream(
                                    streamUrl = decoded,
                                    headers = buildPlaybackHeaders(embedUrl, ua, sameHostCookie),
                                    referer = embedUrl,
                                    userAgent = ua
                                )
                            }
                        }
                    }

                    val directMedia = findDirectMediaUrl(textToSearch)
                    if (directMedia != null) {
                        return ExtractedStream(
                            streamUrl = directMedia,
                            headers = buildPlaybackHeaders(embedUrl, ua, sameHostCookie),
                            referer = embedUrl,
                            userAgent = ua
                        )
                    }
                }
            }

            // Sibnet Direct Resolver
            if (embedUrl.contains("sibnet.ru")) {
                val req = buildGetRequest(embedUrl, ua, null, referer = "https://video.sibnet.ru/")
                val html = client.newCall(req).execute().use { it.body?.string() ?: "" }
                val pattern = Pattern.compile("""/v/[^\s"'<>]+\.mp4""")
                val matcher = pattern.matcher(html)
                if (matcher.find()) {
                    return ExtractedStream(
                        streamUrl = "https://video.sibnet.ru" + matcher.group(0),
                        headers = mapOf("Referer" to "https://video.sibnet.ru/", "User-Agent" to ua),
                        referer = "https://video.sibnet.ru/",
                        userAgent = ua
                    )
                }
            }

            // Vidmoly Direct Resolver
            if (embedUrl.contains("vidmoly")) {
                val req = buildGetRequest(embedUrl, ua, null, referer = "https://vidmoly.me/")
                val html = client.newCall(req).execute().use { it.body?.string() ?: "" }
                val pattern = Pattern.compile("""file\s*:\s*["'](https?://[^\s"'<>]+\.m3u8[^\s"'<>]*)["']""")
                val matcher = pattern.matcher(html)
                if (matcher.find()) {
                    val found = matcher.group(1)
                    if (found != null) {
                        return ExtractedStream(
                            streamUrl = found,
                            headers = mapOf("Referer" to embedUrl, "User-Agent" to ua),
                            referer = embedUrl,
                            userAgent = ua
                        )
                    }
                }
            }

            // OK.ru Direct Resolver
            if (embedUrl.contains("ok.ru") || embedUrl.contains("odnoklassniki")) {
                val req = buildGetRequest(embedUrl, ua, null, referer = parentReferer)
                val html = client.newCall(req).execute().use { it.body?.string() ?: "" }
                val pattern = Pattern.compile("""(https?://[^\s"'<>]+\.(?:m3u8|mp4)[^\s"'<>]*\?*[^"']*)""")
                val matcher = pattern.matcher(html)
                if (matcher.find()) {
                    val found = matcher.group(1)
                    if (found != null) {
                        return ExtractedStream(
                            streamUrl = found,
                            headers = mapOf("Referer" to embedUrl, "User-Agent" to ua),
                            referer = embedUrl,
                            userAgent = ua
                        )
                    }
                }
            }

            // Generic HTTP Fetch on Embed Page to extract HLS/MP4 link
            val req = buildGetRequest(embedUrl, ua, sameHostCookie, referer = parentReferer)
            client.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) {
                    val embedHtml = resp.body?.string() ?: ""
                    val foundUrl = findDirectMediaUrl(embedHtml)
                    if (foundUrl != null) {
                        return ExtractedStream(
                            streamUrl = foundUrl,
                            headers = buildPlaybackHeaders(embedUrl, ua, sameHostCookie),
                            referer = embedUrl,
                            userAgent = ua
                        )
                    }
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return null
    }

    internal fun parseHdFilmSearchResponse(
        body: String,
        domain: String,
        providerName: String
    ): List<ContentItem> {
        val items = mutableListOf<ContentItem>()
        try {
            val root = JsonParser.parseString(body).asJsonObject
            // Modern hdfilmcehennemi.nl format: { "results": [ "<a class='search-result' ...>...</a>", ... ] }
            if (root.has("results") && root.get("results").isJsonArray) {
                val resultsArr = root.getAsJsonArray("results")
                for (i in 0 until resultsArr.size()) {
                    val elem = resultsArr.get(i)
                    if (!elem.isJsonPrimitive) continue
                    val snippetHtml = elem.asString
                    val doc = Jsoup.parse(snippetHtml, "$domain/")
                    val anchor = doc.selectFirst("a.search-result[href], a[href]") ?: continue
                    val detailUrl = anchor.attr("abs:href")
                    val title = doc.selectFirst("h4.title, .title")?.text()?.trim().orEmpty()
                        .ifBlank { anchor.attr("title").trim() }
                        .ifBlank { doc.selectFirst("img")?.attr("alt")?.trim().orEmpty() }
                    if (isIgnoredLink(detailUrl, title)) continue

                    val rawPoster = doc.selectFirst("img")?.let {
                        it.absUrl("src").ifBlank { it.absUrl("data-src") }
                    }.orEmpty()
                    val poster = rawPoster.replace("/thumb/", "/list/")
                    val year = doc.selectFirst("span.year")?.text()?.trim().orEmpty()
                    val typeText = doc.selectFirst("span.type")?.text()?.trim().orEmpty()
                    val isSeries = detailUrl.contains("/dizi/", ignoreCase = true) ||
                        typeText.contains("dizi", ignoreCase = true)

                    items.add(
                        ContentItem(
                            title = title,
                            posterUrl = poster,
                            detailUrl = detailUrl,
                            category = if (isSeries) "Dizi" else "Film",
                            providerName = providerName,
                            year = year
                        )
                    )
                }
            }

            // Legacy format: { "result": [ { "title": "...", "slug": "...", "slug_prefix": "...", "poster": "..." } ] }
            if (items.isEmpty() && root.has("result") && root.get("result").isJsonArray) {
                val resultArr = root.getAsJsonArray("result")
                for (i in 0 until resultArr.size()) {
                    val obj = resultArr.get(i).asJsonObject
                    val title = obj.get("title")?.asString ?: continue
                    val slug = obj.get("slug")?.asString
                    val slugPrefix = obj.get("slug_prefix")?.asString ?: ""
                    val urlPart = obj.get("url")?.asString
                        ?: if (!slug.isNullOrBlank()) "$slugPrefix$slug" else continue
                    val posterPart = obj.get("poster")?.asString ?: ""

                    val detailUrl = resolveUrl(domain, urlPart)
                    var poster = if (posterPart.isBlank()) "" else if (posterPart.startsWith("http")) posterPart else resolveUrl("$domain/uploads/poster/", posterPart)
                    if (poster.endsWith("/")) poster = poster.dropLast(1)

                    items.add(
                        ContentItem(
                            title = title,
                            posterUrl = poster,
                            detailUrl = detailUrl,
                            category = if (detailUrl.contains("/dizi/", ignoreCase = true)) "Dizi" else "Film",
                            providerName = providerName
                        )
                    )
                }
            }
        } catch (_: Exception) {
            // Fallback to HTML parsing in caller
        }
        return items
    }

    /**
     * Resolves a specific embed player URL (e.g. chosen by the user when switching between
     * Türkçe Dublaj / Türkçe Altyazılı / Çift Dil inside the player).
     */
    suspend fun extractFromEmbedUrl(
        embedUrl: String,
        referer: String,
        ua: String? = null,
        cookie: String? = null
    ): Result<ExtractedStream> = withContext(Dispatchers.IO) {
        try {
            val effectiveUa = ua ?: DEFAULT_USER_AGENT
            val direct = resolveHdFilmPlayer(embedUrl, referer, effectiveUa, cookie)
                ?: resolveVideoHost(embedUrl, referer, effectiveUa, cookie)
            if (direct != null) {
                val audioHints = inspectHlsAudioTracks(direct.streamUrl, direct.headers)
                Result.success(direct.copy(audioTrackHints = audioHints))
            } else {
                Result.success(
                    ExtractedStream(
                        streamUrl = embedUrl,
                        headers = buildPlaybackHeaders(referer, effectiveUa, if (sameRegistrableHost(embedUrl, referer)) cookie else null),
                        referer = referer,
                        userAgent = effectiveUa,
                        isDirectStream = false
                    )
                )
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    internal fun parseHdFilmAlternativeButtons(doc: Document): List<Triple<String, String, String>> {
        // Returns list of (videoId, languageLabel, playerLabel)
        val out = mutableListOf<Triple<String, String, String>>()
        val seenIds = hashSetOf<String>()

        fun cleanLabel(raw: String): String = raw
            .replace(Regex("""\([^)]*\)"""), " ")
            .split(Regex("""\s+"""))
            .filter { it.isNotBlank() }
            .filterNot { it.contains("bet", ignoreCase = true) || it.contains("reklam", ignoreCase = true) }
            .joinToString(" ")
            .trim()

        fun normalizeLanguageName(code: String, tabText: String, fallbackHint: String): String {
            val c = code.trim().lowercase()
            val t = tabText.trim().lowercase()
            val h = fallbackHint.trim().lowercase()
            return when {
                c == "dual" || c == "cift" || c == "çift" || c == "tr-en" ||
                    t.contains("dual") || t.contains("çift") || t.contains("dublaj & altyaz") ->
                    "Çift Dil (Türkçe / Orijinal)"
                c == "tr" || c == "tur" || c == "dublaj" || c.contains("dublaj") || t.contains("dublaj") ->
                    "Türkçe (Dublaj)"
                c == "en" || c == "eng" || c == "org" || c == "orijinal" || c == "sub" ||
                    c.contains("altyaz") || t.contains("altyaz") || t.contains("orijinal") ->
                    "Orijinal (Türkçe Altyazılı)"
                tabText.isNotBlank() -> tabText.trim()
                h.contains("dual") || h.contains("çift") -> "Çift Dil (Türkçe / Orijinal)"
                h.contains("dublaj") -> "Türkçe (Dublaj)"
                h.contains("altyaz") || h.contains("orijinal") -> "Orijinal (Türkçe Altyazılı)"
                else -> ""
            }
        }

        // Read language tab names (e.g. <button class="language-link" data-lang="en">Türkçe Altyazılı</button>)
        val tabNamesByCode = HashMap<String, String>()
        for (tab in doc.select(".language-link[data-lang], .language-tab [data-lang], button[data-lang]:not([data-video]), a[data-lang]:not([data-video])")) {
            val code = tab.attr("data-lang").trim().lowercase()
            val name = cleanLabel(tab.text())
            if (code.isNotBlank() && name.isNotBlank()) {
                tabNamesByCode.putIfAbsent(code, name)
            }
        }

        val groups = doc.select("div.alternative-links")
        if (groups.isNotEmpty()) {
            for (group in groups) {
                val code = group.attr("data-lang").trim().lowercase()
                val tabText = tabNamesByCode[code].orEmpty()
                for (btn in group.select("[data-video]")) {
                    val id = btn.attr("data-video").trim()
                    if (id.isBlank() || !seenIds.add(id)) continue
                    val rawBtnText = btn.text().trim()
                    val btnCode = btn.attr("data-lang").trim().lowercase().ifBlank { code }
                    val langLabel = normalizeLanguageName(btnCode, tabNamesByCode[btnCode] ?: tabText, "$rawBtnText ${btn.attr("title")}")
                    val playerLabel = cleanLabel(
                        rawBtnText.replace(Regex("""(?i)türkçe\s*(dublaj|altyazılı|altyazi)|dublaj|altyazılı|altyazi|dual|çift\s*dil"""), "")
                    ).ifBlank { "Oynatıcı" }
                    out.add(Triple(id, langLabel, playerLabel))
                }
            }
        }

        if (out.isEmpty()) {
            for (btn in doc.select("button.alternative-link[data-video], .alternative-link[data-video]")) {
                val id = btn.attr("data-video").trim()
                if (id.isBlank() || !seenIds.add(id)) continue
                val rawBtnText = btn.text().trim()
                val btnCode = btn.attr("data-lang").trim().lowercase()
                val langLabel = normalizeLanguageName(btnCode, tabNamesByCode[btnCode].orEmpty(), "$rawBtnText ${btn.attr("title")}")
                val playerLabel = cleanLabel(
                    rawBtnText.replace(Regex("""(?i)türkçe\s*(dublaj|altyazılı|altyazi)|dublaj|altyazılı|altyazi|dual|çift\s*dil"""), "")
                ).ifBlank { "Kaynak ${out.size + 1}" }
                out.add(Triple(id, langLabel, playerLabel))
            }
        }
        return out
    }

    private fun canonicalEmbedKey(embedUrl: String): String {
        val trimmed = embedUrl.trim().trimEnd('/')
        val lower = trimmed.lowercase()
        val closeMatch = Regex("""https?://[^/]+/video/embed/([^/?#]+)""").find(lower)
        if (closeMatch != null) {
            return "close:${closeMatch.groupValues[1]}"
        }
        val rplayerMatch = Regex("""https?://[^/]+/rplayer/([^/?#]+)""").find(lower)
        if (rplayerMatch != null) {
            return "rplayer:${rplayerMatch.groupValues[1]}"
        }
        return lower
    }

    private fun isCloseEmbedUrl(url: String): Boolean {
        val lower = url.lowercase()
        return lower.contains("/video/embed/") || lower.contains("closeload")
    }

    private fun isDualLanguageOption(option: StreamSourceOption): Boolean {
        val l = "${option.label} ${option.languageLabel}".lowercase()
        return l.contains("dual") || l.contains("çift")
    }

    private fun extractHdFilmCehennemiStream(
        doc: Document,
        episodeUrl: String,
        ua: String,
        cookie: String?
    ): ExtractedStream? {
        val origin = originOf(episodeUrl) ?: HDFILM_BASE_URL
        val sourceOptions = mutableListOf<StreamSourceOption>()
        val seenEmbedKeys = linkedSetOf<String>()
        val labelCounts = HashMap<String, Int>()

        fun addOption(id: String, langLabel: String, playerLabel: String, embedUrl: String) {
            if (!embedUrl.startsWith("http")) return
            val dedupKey = "${canonicalEmbedKey(embedUrl)}|${langLabel.lowercase()}"
            if (!seenEmbedKeys.add(dedupKey)) return
            val baseLabel = if (langLabel.isNotBlank() && !playerLabel.contains(langLabel, ignoreCase = true)) {
                "$langLabel • $playerLabel"
            } else {
                langLabel.ifBlank { playerLabel }
            }
            val count = (labelCounts[baseLabel] ?: 0) + 1
            labelCounts[baseLabel] = count
            val uniqueLabel = if (count > 1) "$baseLabel #$count" else baseLabel
            sourceOptions.add(
                StreamSourceOption(
                    id = id,
                    label = uniqueLabel,
                    languageLabel = langLabel.ifBlank { playerLabel },
                    embedUrl = embedUrl,
                    referer = episodeUrl
                )
            )
        }

        // 1. Modern hdfilmcehennemi.nl source buttons: div.alternative-links [data-video] -> GET /video/{id}/
        val altButtons = parseHdFilmAlternativeButtons(doc)
        for ((videoId, langLabel, playerLabel) in altButtons) {
            try {
                val apiUrl = "$origin/video/$videoId/"
                val apiReq = Request.Builder()
                    .url(apiUrl)
                    .header("User-Agent", ua)
                    .header("X-Requested-With", "fetch")
                    .header("Accept", "*/*")
                    .header("Content-Type", "application/json")
                    .header("Referer", episodeUrl)
                    .apply { if (!cookie.isNullOrBlank()) header("Cookie", cookie) }
                    .build()
                val body = client.newCall(apiReq).execute().use { resp ->
                    if (!resp.isSuccessful) return@use ""
                    resp.body?.string() ?: ""
                }
                if (body.isBlank()) continue
                val htmlChunk = try {
                    val root = JsonParser.parseString(body).asJsonObject
                    root.getAsJsonObject("data")?.get("html")?.asString
                        ?: root.get("html")?.asString
                        ?: body
                } catch (_: Exception) {
                    body
                }
                val iframeDoc = Jsoup.parse(htmlChunk, episodeUrl)
                for (frame in iframeDoc.select("iframe")) {
                    val rawSrc = frame.attr("data-src")
                        .ifBlank { frame.attr("data-lazy-src") }
                        .ifBlank { frame.attr("src") }
                        .replace("\\/", "/")
                        .replace("{rapidrame_id}", "")
                        .trim()
                    if (rawSrc.isBlank() || rawSrc.contains("youtube", ignoreCase = true)) continue
                    val resolved = resolveUrl(episodeUrl, rawSrc)
                    if (resolved.startsWith("http")) {
                        val effectivePlayer = if (isCloseEmbedUrl(resolved)) "Close"
                        else if (resolved.contains("/rplayer/", ignoreCase = true)) "Rapidrame"
                        else playerLabel
                        addOption("vid_$videoId", langLabel, effectivePlayer, resolved)
                        extractQueryParam(resolved, "rapidrame_id")?.let { rid ->
                            addOption("rplayer_$rid", langLabel, "Rapidrame", "$origin/rplayer/$rid/")
                        }
                    }
                }
            } catch (_: Exception) {
                // Continue to next source button
            }
        }

        // 2. Directly embedded player iframes on the page (only if not already captured above)
        for (frame in doc.select("div.video-container iframe, div.card-video iframe, iframe.close, iframe.rapidrame, iframe[data-src], iframe[src]")) {
            val rawSrc = frame.attr("data-src")
                .ifBlank { frame.attr("data-lazy-src") }
                .ifBlank { frame.attr("src") }
                .trim()
            if (rawSrc.isBlank() || rawSrc.startsWith("about:") || rawSrc.startsWith("javascript:")) continue
            val resolved = resolveUrl(episodeUrl, rawSrc)
            val lower = resolved.lowercase()
            if (lower.contains("youtube") || lower.contains("youtu.be")) continue
            if (lower.contains("/video/embed/") || lower.contains("/rplayer/") ||
                lower.contains("hdfilmcehennemi") || lower.contains("rapidrame") || lower.contains("closeload")
            ) {
                val canonical = canonicalEmbedKey(resolved)
                val alreadyExistsForAnyLang = sourceOptions.any { canonicalEmbedKey(it.embedUrl) == canonical }
                if (!alreadyExistsForAnyLang) {
                    val fallbackPlayer = if (isCloseEmbedUrl(resolved)) "Close"
                    else if (lower.contains("/rplayer/")) "Rapidrame"
                    else "Oynatıcı"
                    addOption("iframe_${sourceOptions.size + 1}", "Varsayılan", fallbackPlayer, resolved)
                }
                extractQueryParam(resolved, "rapidrame_id")?.let { rid ->
                    val rplayerUrl = "$origin/rplayer/$rid/"
                    val rCanonical = canonicalEmbedKey(rplayerUrl)
                    if (sourceOptions.none { canonicalEmbedKey(it.embedUrl) == rCanonical }) {
                        addOption("rplayer_$rid", "Varsayılan", "Rapidrame", rplayerUrl)
                    }
                }
            }
        }

        // Prefer DUAL + Close first (CloseLoad carries full TR + Original #EXT-X-MEDIA audio tracks),
        // then DUAL + Rapidrame, then Orijinal / Altyazılı, then Türkçe Dublaj.
        val orderedOptions = sourceOptions.sortedByDescending { opt ->
            val l = opt.label.lowercase()
            val isClose = isCloseEmbedUrl(opt.embedUrl)
            when {
                (l.contains("dual") || l.contains("çift")) && isClose -> 4
                l.contains("dual") || l.contains("çift") -> 3
                l.contains("altyaz") || l.contains("orijinal") -> 2
                l.contains("dublaj") || l.contains("türkçe") -> 1
                else -> 0
            }
        }

        // Try static decoding, verifying multi-audio on DUAL options so we never silently settle
        // for a single-audio Rapidrame stream when Close (true TR + Original DUAL) can be sniffed.
        val unresolvedDualCloseOptions = mutableListOf<StreamSourceOption>()
        var singleAudioFallback: ExtractedStream? = null

        for (option in orderedOptions) {
            val direct = resolveHdFilmPlayer(option.embedUrl, episodeUrl, ua, cookie)
            if (direct != null) {
                val audioHints = inspectHlsAudioTracks(direct.streamUrl, direct.headers)
                val enriched = direct.copy(
                    sourceOptions = orderedOptions,
                    activeSourceId = option.id,
                    audioTrackHints = audioHints
                )
                val needsBetterDualSource = isDualLanguageOption(option) &&
                    audioHints.size < 2 &&
                    !isCloseEmbedUrl(option.embedUrl) &&
                    (unresolvedDualCloseOptions.isNotEmpty() ||
                        orderedOptions.any { it.id != option.id && isDualLanguageOption(it) && isCloseEmbedUrl(it.embedUrl) })

                if (!needsBetterDualSource) {
                    return enriched
                }
                if (singleAudioFallback == null) {
                    singleAudioFallback = enriched
                }
            } else if (isDualLanguageOption(option) && isCloseEmbedUrl(option.embedUrl)) {
                unresolvedDualCloseOptions.add(option)
            }
        }

        // If a DUAL Close embed couldn't be statically decoded (e.g. rotated location.hostname cipher),
        // prefer sniffing Close in BackgroundStreamSniffer and keep any decoded Rapidrame as instant fallback.
        val primaryOption = unresolvedDualCloseOptions.firstOrNull()
            ?: if (singleAudioFallback != null) return singleAudioFallback else orderedOptions.firstOrNull()
            ?: return null

        val remainingEmbeds = orderedOptions
            .filter { it.id != primaryOption.id }
            .map { it.embedUrl }

        return ExtractedStream(
            streamUrl = primaryOption.embedUrl,
            headers = buildPlaybackHeaders(episodeUrl, ua, if (sameRegistrableHost(primaryOption.embedUrl, episodeUrl)) cookie else null),
            referer = episodeUrl,
            userAgent = ua,
            isDirectStream = false,
            fallbackEmbedUrls = remainingEmbeds,
            sourceOptions = orderedOptions,
            activeSourceId = primaryOption.id,
            fallbackDirectStream = singleAudioFallback
        )
    }

    private fun isHdFilmPageWithoutVideo(doc: Document, html: String): Boolean {
        val bodyText = doc.body().text()
        if (CloudflarePageInspector.isChallengePage(doc.title(), bodyText, html)) {
            return false
        }
        val hasAlternativeButtons = doc.select("div.alternative-links [data-video], button.alternative-link[data-video], .alternative-link[data-video]").isNotEmpty()
        if (hasAlternativeButtons) return false

        val hasNonTrailerIframe = doc.select("iframe[src], iframe[data-src], iframe[data-lazy-src]").any { frame ->
            val src = frame.attr("data-src")
                .ifBlank { frame.attr("data-lazy-src") }
                .ifBlank { frame.attr("src") }
                .lowercase()
            src.isNotBlank() &&
                !src.startsWith("about:") &&
                !src.startsWith("javascript:") &&
                !src.contains("youtube") &&
                !src.contains("youtu.be") &&
                !src.contains("google") &&
                !src.contains("facebook") &&
                !src.contains("disqus")
        }
        if (hasNonTrailerIframe) return false

        val hasDirectVideoTag = doc.select("video[src], video source[src], video source[data-src]").isNotEmpty()
        if (hasDirectVideoTag) return false

        val looksLikeRealDetailPage = bodyText.contains("Pek Yakında", ignoreCase = true) ||
            doc.selectFirst("div.post-info-content, h1.section-title, div.seasons-tab-content") != null
        return looksLikeRealDetailPage
    }

    private fun resolveHdFilmPlayer(
        embedUrl: String,
        pageReferer: String,
        ua: String,
        cookie: String?
    ): ExtractedStream? {
        try {
            val sameHostCookie = if (sameRegistrableHost(embedUrl, pageReferer)) cookie else null
            val req = buildGetRequest(embedUrl, ua, sameHostCookie, referer = pageReferer)
            val (finalUrl, html) = client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return null
                resp.request.url.toString() to (resp.body?.string() ?: "")
            }
            if (html.isBlank()) return null

            val decodedUrl = decodeHdFilmPlayerHtml(html) ?: return null
            val embedOrigin = originOf(finalUrl)
            val headers = mutableMapOf(
                "Referer" to finalUrl,
                "User-Agent" to ua,
                "Accept" to "*/*"
            )
            if (!embedOrigin.isNullOrBlank()) {
                headers["Origin"] = embedOrigin
            }
            if (!sameHostCookie.isNullOrBlank()) {
                headers["Cookie"] = sameHostCookie
            }

            return ExtractedStream(
                streamUrl = decodedUrl,
                headers = headers,
                referer = finalUrl,
                userAgent = ua,
                isDirectStream = true,
                subtitles = decodeHdFilmSubtitles(html, finalUrl)
            )
        } catch (_: Exception) {
            return null
        }
    }

    internal fun decodeHdFilmSubtitles(html: String, baseUrl: String): List<SubtitleTrack> {
        val byUrl = LinkedHashMap<String, SubtitleTrack>()
        val doc = Jsoup.parse(html, baseUrl)

        fun addSub(rawUrl: String, rawLabel: String = "", rawLang: String = "") {
            val cleaned = rawUrl.replace("\\/", "/").trim()
            if (cleaned.isBlank()) return
            val abs = resolveUrl(baseUrl, cleaned)
            val path = abs.lowercase().substringBefore('?').substringBefore('#')
            if (!abs.startsWith("http") || (!path.endsWith(".vtt") && !path.endsWith(".srt"))) return
            val combined = "$path ${rawLabel.lowercase()}"
            if (combined.contains("thumb") || combined.contains("sprite") || combined.contains("storyboard")) return

            val sample = "${rawLabel.lowercase()} ${rawLang.lowercase()} $path"
            val (label, lang) = when {
                sample.contains("türkçe") || sample.contains("turkce") || sample.contains("turkish") ||
                    Regex("""[/_.-](?:tr|tur)(?:[/_.-]|$)""").containsMatchIn(sample) ||
                    rawLang.equals("tr", ignoreCase = true) ->
                    rawLabel.ifBlank { "Türkçe" } to "tr"
                sample.contains("ingilizce") || sample.contains("english") ||
                    Regex("""[/_.-](?:en|eng)(?:[/_.-]|$)""").containsMatchIn(sample) ||
                    rawLang.equals("en", ignoreCase = true) ->
                    rawLabel.ifBlank { "İngilizce" } to "en"
                else ->
                    rawLabel.ifBlank { "Altyazı" } to rawLang.ifBlank { "und" }
            }
            byUrl.putIfAbsent(abs, SubtitleTrack(url = abs, label = label, language = lang))
        }

        // 1. HTML <track> elements
        for (track in doc.select("track[src]")) {
            val kind = track.attr("kind").lowercase()
            if (kind == "thumbnails" || kind == "chapters" || kind == "metadata") continue
            addSub(
                rawUrl = track.attr("src"),
                rawLabel = track.attr("label").trim(),
                rawLang = track.attr("srclang").trim()
            )
        }

        // 2. JWPlayer / VideoJS JS track objects: { file: "...vtt", label: "Türkçe", kind: "captions" }
        val trackObjRegex = Regex("""\{[^{}]*?(?:file|src)\s*:\s*["']([^"']+\.(?:vtt|srt)[^"']*)["'][^{}]*?\}""", RegexOption.IGNORE_CASE)
        val labelRegex = Regex("""label\s*:\s*["']([^"']+)["']""", RegexOption.IGNORE_CASE)
        val kindRegex = Regex("""kind\s*:\s*["']([^"']+)["']""", RegexOption.IGNORE_CASE)
        for (match in trackObjRegex.findAll(html)) {
            val block = match.value
            val kind = kindRegex.find(block)?.groupValues?.getOrNull(1)?.lowercase().orEmpty()
            if (kind == "thumbnails" || kind == "chapters" || kind == "metadata") continue
            val fileUrl = match.groupValues[1]
            val label = labelRegex.find(block)?.groupValues?.getOrNull(1).orEmpty()
            addSub(fileUrl, label)
        }

        // 3. Direct .vtt / .srt URLs anywhere in scripts
        val directSubRegex = Regex("""["']((?:https?:)?//[^"'\\s<>]+\.(?:vtt|srt)(?:\?[^"'\\s<>]*)?|/[^"'\\s<>]+\.(?:vtt|srt)(?:\?[^"'\\s<>]*)?)["']""", RegexOption.IGNORE_CASE)
        for (match in directSubRegex.findAll(html)) {
            addSub(match.groupValues[1])
        }

        return byUrl.values.toList()
    }

    internal fun decodeHdFilmPlayerHtml(html: String): String? {
        val doc = Jsoup.parse(html)
        val scripts = doc.select("script")
            .filterNot { it.attr("type").contains("ld+json", ignoreCase = true) }
            .map { it.data() }
            .filter { it.isNotBlank() }

        val combined = buildString {
            append(html)
            for (s in scripts) {
                if (s.contains("eval(function")) {
                    append('\n')
                    append(unpackJs(s))
                }
            }
        }

        // 1. dc_hello("...")
        Regex("""dc_hello\(\s*["']([^"']+)["']\s*\)""", RegexOption.IGNORE_CASE)
            .find(combined)
            ?.groupValues?.getOrNull(1)
            ?.let { input ->
                val url = dcHello(input)
                if (isPlausibleHdFilmStream(url) && !isTrapStreamUrl(url!!)) return url
            }

        // 2. dc_*(["part1", "part2", ...]) -> try all rotated algorithm variants
        Regex("""dc_\w+\(\s*\[(.*?)\]\s*\)""", RegexOption.DOT_MATCHES_ALL)
            .findAll(combined)
            .forEach { match ->
                val parts = Regex("""["']([^"']+)["']""")
                    .findAll(match.groupValues[1])
                    .map { it.groupValues[1] }
                    .toList()
                if (parts.isNotEmpty()) {
                    val decodedCandidates = listOfNotNull(
                        if (combined.contains("var acc = 141") && combined.contains("acc + 6")) dcCurrent(parts) else null,
                        dcNew(parts),
                        dcVariant1(parts),
                        dcVariant2(parts)
                    )
                    for (decoded in decodedCandidates) {
                        val url = extractHttpSubstring(decoded)
                        if (isPlausibleHdFilmStream(url) && !isTrapStreamUrl(url!!)) return url
                    }
                }
            }

        // 3. Legacy file_link="..." (Base64)
        Regex("""file_link\s*=\s*["']([^"']+)["']""")
            .find(combined)
            ?.groupValues?.getOrNull(1)
            ?.let { encoded ->
                val decoded = decodeBase64(encoded)
                if (isPlausibleHdFilmStream(decoded) && !isTrapStreamUrl(decoded!!)) return decoded
            }

        // 4. Direct HLS / master.txt / MP4 URL inside scripts (strictly rejecting trap filmakinesimp4 / playmix)
        val candidates = Regex("""https?://[^\s"'<>\\]+(?:\.m3u8|/master\.txt|/hls2?/[^\s"'<>\\]+|\.mp4(?:\?[^\s"'<>\\]*)?)""")
            .findAll(combined)
            .map { it.value.replace("\\/", "/") }
            .filter { isPlausibleHdFilmStream(it) && !isTrapStreamUrl(it) }
            .toList()
        return candidates.firstOrNull()
    }

    fun inspectHlsAudioTracks(streamUrl: String, headers: Map<String, String>): List<String> {
        val lower = streamUrl.lowercase()
        val looksLikeHls = lower.contains(".m3u8") ||
            lower.contains("master.txt") ||
            lower.contains("junior.txt") ||
            lower.contains("/hls/") ||
            lower.contains("/hls2/")
        if (!looksLikeHls) return emptyList()
        return try {
            val quickClient = client.newBuilder()
                .connectTimeout(4, TimeUnit.SECONDS)
                .readTimeout(4, TimeUnit.SECONDS)
                .build()
            val reqBuilder = Request.Builder().url(streamUrl)
            headers.forEach { (k, v) ->
                if (k.isNotBlank() && v.isNotBlank()) reqBuilder.header(k, v)
            }
            if (!headers.keys.any { it.equals("User-Agent", ignoreCase = true) }) {
                reqBuilder.header("User-Agent", DEFAULT_USER_AGENT)
            }
            val body = quickClient.newCall(reqBuilder.build()).execute().use { resp ->
                if (!resp.isSuccessful) return emptyList()
                resp.body?.string().orEmpty()
            }
            parseHlsAudioTracks(body)
        } catch (_: Exception) {
            emptyList()
        }
    }

    internal fun parseHlsAudioTracks(manifest: String): List<String> {
        if (!manifest.contains("#EXT-X-MEDIA", ignoreCase = true)) return emptyList()
        val out = mutableListOf<String>()
        val nameRegex = Regex("""NAME="([^"]+)"""", RegexOption.IGNORE_CASE)
        val langRegex = Regex("""LANGUAGE="([^"]+)"""", RegexOption.IGNORE_CASE)

        for (rawLine in manifest.lineSequence()) {
            val line = rawLine.trim()
            if (!line.startsWith("#EXT-X-MEDIA:", ignoreCase = true)) continue
            if (!line.contains("TYPE=AUDIO", ignoreCase = true)) continue
            val rawName = nameRegex.find(line)?.groupValues?.getOrNull(1)?.trim().orEmpty()
            val rawLang = langRegex.find(line)?.groupValues?.getOrNull(1)?.trim().orEmpty()
            val normalized = normalizeHlsAudioLabel(rawName, rawLang, out.size + 1)
            out.add(normalized)
        }
        return out
    }

    private fun normalizeHlsAudioLabel(rawName: String, rawLang: String, index: Int): String {
        val combined = "${rawName.lowercase()} ${rawLang.lowercase()}"
        return when {
            combined.contains("türkçe") || combined.contains("turkce") ||
                combined.contains("turkish") || combined.contains("dublaj") ||
                rawLang.equals("tr", ignoreCase = true) || rawLang.equals("tur", ignoreCase = true) ||
                rawName.equals("tr", ignoreCase = true) || rawName.equals("tur", ignoreCase = true) ->
                "Türkçe"
            combined.contains("english") || combined.contains("ingilizce") ||
                rawLang.equals("en", ignoreCase = true) || rawLang.equals("eng", ignoreCase = true) ||
                rawName.equals("en", ignoreCase = true) || rawName.equals("eng", ignoreCase = true) ->
                "Orijinal (İngilizce)"
            combined.contains("orijinal") || combined.contains("original") ||
                rawName.equals("org", ignoreCase = true) || rawLang.equals("org", ignoreCase = true) ->
                "Orijinal"
            rawName.isNotBlank() -> rawName
            rawLang.isNotBlank() && !rawLang.equals("und", ignoreCase = true) -> rawLang.uppercase()
            else -> "Ses $index"
        }
    }

    private fun isTrapStreamUrl(url: String): Boolean {
        val lower = url.lowercase()
        return lower.contains("filmakinesimp4") || lower.contains("playmix")
    }

    private fun isPlausibleHdFilmStream(url: String?): Boolean {
        if (url.isNullOrBlank()) return false
        if (!url.startsWith("http://") && !url.startsWith("https://")) return false
        val lower = url.lowercase()
        if (lower.endsWith(".vtt") || lower.endsWith(".srt") || lower.endsWith(".jpg") ||
            lower.endsWith(".png") || lower.endsWith(".webp") || lower.endsWith(".js") ||
            lower.endsWith(".css") || lower.contains("youtube.com") || lower.contains("youtu.be")
        ) return false
        return lower.contains(".m3u8") ||
            lower.contains("master.txt") ||
            lower.contains("/hls/") ||
            lower.contains("/hls2/") ||
            lower.contains(".mp4")
    }

    private fun extractHttpSubstring(raw: String?): String? {
        if (raw.isNullOrBlank()) return null
        val idx = raw.indexOf("http")
        if (idx < 0) return null
        return raw.substring(idx).trim()
    }

    private fun dcHello(base64Input: String): String? {
        val first = base64DecodeBytes(base64Input)?.toString(Charsets.UTF_8) ?: return null
        val reversed = first.reversed()
        val second = base64DecodeBytes(reversed)?.toString(Charsets.UTF_8) ?: return null
        val link = when {
            second.contains("+") -> second.substringAfterLast("+")
            second.contains(" ") -> second.substringAfterLast(" ")
            second.contains("|") -> second.substringAfterLast("|")
            else -> second
        }
        return extractHttpSubstring(link)
    }

    private fun dcCurrent(parts: List<String>): String? {
        val rotated = parts.joinToString("").map { char ->
            when (char) {
                in 'a'..'z' -> 'a' + ((char - 'a' + 20) % 26)
                in 'A'..'Z' -> 'A' + ((char - 'A' + 20) % 26)
                else -> char
            }
        }.joinToString("")
        val first = base64DecodeBytes(rotated)?.toString(Charsets.ISO_8859_1) ?: return null
        val second = base64DecodeBytes(first)?.toString(Charsets.ISO_8859_1) ?: return null
        val cipher = base64DecodeBytes(second) ?: return null
        var acc = 141
        return buildString(cipher.size) {
            cipher.forEach { byte ->
                val value = byte.toInt() and 0xff
                acc = (acc + 6) and 0xff
                append((value xor acc).toChar())
                acc = (acc + value) and 0xff
            }
        }
    }

    private fun rot13String(input: String): String = buildString(input.length) {
        for (c in input) {
            when (c) {
                in 'a'..'z' -> append('a' + ((c - 'a' + 13) % 26))
                in 'A'..'Z' -> append('A' + ((c - 'A' + 13) % 26))
                else -> append(c)
            }
        }
    }

    private fun unmixHdFilmChars(input: String): String = buildString(input.length) {
        for ((i, ch) in input.withIndex()) {
            val code = ((ch.code - (399756995 % (i + 5))) % 256 + 256) % 256
            append(code.toChar())
        }
    }

    private fun dcNew(parts: List<String>): String? {
        val decodedBytes = base64DecodeBytes(parts.joinToString("")) ?: return null
        val reversed = String(decodedBytes, Charsets.ISO_8859_1).reversed()
        return unmixHdFilmChars(rot13String(reversed))
    }

    private fun dcVariant1(parts: List<String>): String? {
        val reversed = parts.joinToString("").reversed()
        val decodedBytes = base64DecodeBytes(rot13String(reversed)) ?: return null
        return unmixHdFilmChars(String(decodedBytes, Charsets.ISO_8859_1))
    }

    private fun dcVariant2(parts: List<String>): String? {
        val reversed = parts.joinToString("").reversed()
        val decodedBytes = base64DecodeBytes(reversed) ?: return null
        return unmixHdFilmChars(rot13String(String(decodedBytes, Charsets.ISO_8859_1)))
    }

    private fun extractQueryParam(url: String, key: String): String? {
        return url.toHttpUrlOrNull()?.queryParameter(key)?.takeIf { it.isNotBlank() }
    }

    private fun originOf(url: String): String? {
        val parsed = url.toHttpUrlOrNull() ?: return null
        val portSuffix = if ((parsed.scheme == "https" && parsed.port != 443) ||
            (parsed.scheme == "http" && parsed.port != 80)
        ) ":${parsed.port}" else ""
        return "${parsed.scheme}://${parsed.host}$portSuffix"
    }

    private fun buildPlaybackHeaders(referer: String, ua: String, cookie: String?): Map<String, String> {
        val headers = mutableMapOf(
            "Referer" to referer,
            "User-Agent" to ua
        )
        originOf(referer)?.let { headers["Origin"] = it }
        if (!cookie.isNullOrBlank()) {
            headers["Cookie"] = cookie
        }
        return headers
    }

    private fun sameRegistrableHost(urlA: String, urlB: String): Boolean {
        val hostA = urlA.toHttpUrlOrNull()?.host?.lowercase()?.removePrefix("www.") ?: return false
        val hostB = urlB.toHttpUrlOrNull()?.host?.lowercase()?.removePrefix("www.") ?: return false
        return hostA == hostB || hostA.endsWith(".$hostB") || hostB.endsWith(".$hostA")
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

    private fun base64DecodeBytes(input: String): ByteArray? {
        val cleaned = input.trim().filterNot { it.isWhitespace() }
        if (cleaned.isEmpty()) return null
        val lookup = IntArray(128) { -1 }
        val alphabet = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/"
        for (i in alphabet.indices) lookup[alphabet[i].code] = i
        lookup['-'.code] = 62
        lookup['_'.code] = 63

        val out = ArrayList<Byte>((cleaned.length * 3) / 4)
        var buffer = 0
        var bits = 0
        for (ch in cleaned) {
            if (ch == '=') break
            val code = ch.code
            if (code >= 128) return null
            val v = lookup[code]
            if (v < 0) return null
            buffer = (buffer shl 6) or v
            bits += 6
            if (bits >= 8) {
                bits -= 8
                out.add(((buffer shr bits) and 0xFF).toByte())
            }
        }
        return out.toByteArray()
    }

    private fun decodeBase64(str: String): String? {
        return try {
            val decodedBytes = base64DecodeBytes(str) ?: return null
            val result = String(decodedBytes, Charsets.UTF_8)
            if (result.contains("http://") || result.contains("https://") || result.contains(".m3u8") || result.contains(".mp4")) {
                result
            } else null
        } catch (_: Exception) {
            null
        }
    }

    private fun findDirectMediaUrl(html: String): String? {
        val pattern = Pattern.compile("""(https?://[^\s"'<>]+\.(?:m3u8|mp4)[^\s"'<>]*\?*[^"'<>]*)""")
        val matcher = pattern.matcher(html)
        if (matcher.find()) {
            return matcher.group(1)
        }

        val filePattern = Pattern.compile("""(?:file|src|source)\s*:\s*["'](https?://[^"']+)["']""")
        val fileMatcher = filePattern.matcher(html)
        if (fileMatcher.find()) {
            val url = fileMatcher.group(1)
            if (url != null && (url.contains(".m3u8") || url.contains(".mp4") || url.contains("master.txt") || url.contains("video"))) {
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

    private fun resolveUrl(base: String, rawUrl: String): String {
        val value = rawUrl.trim()
        if (value.isBlank()) return ""
        return base.toHttpUrlOrNull()?.resolve(value)?.toString() ?: buildAbsUrl(base, value)
    }
}
