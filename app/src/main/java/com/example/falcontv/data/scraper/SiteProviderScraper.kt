package com.example.falcontv.data.scraper

import com.example.falcontv.data.model.ContentDetail
import com.example.falcontv.data.model.ContentItem
import com.example.falcontv.data.model.Episode
import com.example.falcontv.data.model.SiteProvider
import com.example.falcontv.data.model.StreamSourceOption
import com.example.falcontv.data.model.SubtitleTrack
import com.google.gson.JsonParser
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.Dispatcher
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
        .dns(ResilientDns)
        .dispatcher(Dispatcher().apply {
            maxRequests = 64
            maxRequestsPerHost = 16
        })
        .connectionPool(okhttp3.ConnectionPool(16, 5, TimeUnit.MINUTES))
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build(),
    private val dynamicSelectorRepository: com.example.falcontv.data.repository.DynamicSelectorRepository? = null
) {
    @Volatile
    var onDomainRedirected: ((requestedOrigin: String, finalOrigin: String) -> Unit)? = null

    internal enum class ProviderKind { DIZIBOX, HDFILM, INATBOX, OTHER }

    private companion object {
        const val DIZIBOX_BASE_URL = "https://www.dizibox.live"
        const val HDFILM_BASE_URL = "https://www.hdfilmcehennemi.nl"
        const val INATBOX_BASE_URL = "https://diziboxen.top"
        const val DEFAULT_USER_AGENT =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/130.0.0.0 Safari/537.36"

        val KNOWN_PROVIDER_DOMAINS = mapOf(
            "hdfilmcehennemi" to HDFILM_BASE_URL,
            "dizibox" to DIZIBOX_BASE_URL,
            "ddizibox" to DIZIBOX_BASE_URL,
            "inatbox" to INATBOX_BASE_URL,
            "inattv" to INATBOX_BASE_URL,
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
            "www.hdfilmcehennemi.de"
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

        const val MAX_HTML_BODY_BYTES = 2 * 1024 * 1024L
        const val MAX_M3U8_BODY_BYTES = 256 * 1024L

        val HLS_RES_REGEX = Regex("""RESOLUTION\s*=\s*(\d+)\s*x\s*(\d+)""", RegexOption.IGNORE_CASE)
        val HLS_EXTINF_REGEX = Regex("""#EXTINF:\s*([0-9]+(?:\.[0-9]+)?)""", RegexOption.IGNORE_CASE)
        val DIRECT_MEDIA_OBJ_REGEX = Regex("""\{[^{}]{10,450}\}""")
        val DIRECT_MEDIA_OBJ_URL_REGEX = Regex("""(?:["']?(?:file|src|source|url)["']?\s*:\s*["'](https?://[^"'<>]+)["'])""", RegexOption.IGNORE_CASE)
        val DIRECT_MEDIA_OBJ_LABEL_REGEX = Regex("""(?:["']?(?:label|res|size|quality|name)["']?\s*:\s*["']?([A-Za-z0-9\s]{2,20})["']?)""", RegexOption.IGNORE_CASE)
        val DIRECT_MEDIA_URL_PATTERN: Pattern = Pattern.compile("""(https?://[^\s"'<>]+\.(?:m3u8|mp4)[^\s"'<>]*\?*[^"'<>]*)""")
        val DIRECT_MEDIA_FILE_PATTERN: Pattern = Pattern.compile("""(?:file|src|source)\s*:\s*["'](https?://[^"']+)["']""")
    }

    private fun okhttp3.Response.readBoundedString(maxBytes: Long = MAX_HTML_BODY_BYTES): String {
        val responseBody = body ?: return ""
        val source = responseBody.source()
        source.request(maxBytes)
        val buffer = source.buffer
        val size = buffer.size.coerceAtMost(maxBytes)
        return if (size <= 0L) "" else buffer.readUtf8(size)
    }

    private fun normalizeName(name: String): String =
        name.lowercase().filter(Char::isLetterOrDigit)

    private fun isClassicDiziboxHost(host: String): Boolean {
        val clean = host.lowercase().removePrefix("www.")
        if (clean.isBlank() || clean.contains("diziboxen") || clean.contains("ddizibox")) return false
        return clean.startsWith("dizibox.") || clean.contains("dizibox")
    }

    private fun providerKind(provider: SiteProvider): ProviderKind {
        val norm = normalizeName(provider.name)
        val host = provider.mainUrl.toHttpUrlOrNull()?.host?.lowercase().orEmpty()
        val isPluginUrl = provider.mainUrl.trim().endsWith(".cs3", ignoreCase = true) ||
            host.contains("githubusercontent.com") || host.contains("github.com")
        return when {
            norm == "inatbox" || norm == "inattv" || host.contains("diziboxen") -> ProviderKind.INATBOX
            norm == "hdfilmcehennemi" || host.contains("hdfilmcehennemi") -> ProviderKind.HDFILM
            !isPluginUrl && host.contains("ddizibox") -> ProviderKind.OTHER
            isClassicDiziboxHost(host) -> ProviderKind.DIZIBOX
            (isPluginUrl || host.isBlank()) && (norm == "dizibox" || norm == "ddizibox") -> ProviderKind.DIZIBOX
            else -> ProviderKind.OTHER
        }
    }

    private fun notifyIfDomainRedirected(requestedUrl: String, finalUrl: String) {
        val newOrigin = SiteDomainHelper.shouldAutoAdoptRedirect(requestedUrl, finalUrl) ?: return
        val reqParsed = requestedUrl.toHttpUrlOrNull() ?: return
        val requestedOrigin = "${reqParsed.scheme}://${reqParsed.host}"
        onDomainRedirected?.invoke(requestedOrigin, newOrigin)
    }

    fun resolveProviderDomain(provider: SiteProvider): String {
        val configuredUrl = provider.mainUrl.trim()
        val parsed = configuredUrl.toHttpUrlOrNull()
        val configuredHost = parsed?.host?.lowercase().orEmpty()
        val isPluginBinaryUrl = configuredUrl.endsWith(".cs3", ignoreCase = true) ||
            configuredHost.contains("githubusercontent.com") ||
            configuredHost.contains("github.com")

        return when (providerKind(provider)) {
            ProviderKind.INATBOX -> {
                if (!isPluginBinaryUrl && configuredHost.isNotBlank()) {
                    parsed?.newBuilder()?.encodedPath("/")?.query(null)?.fragment(null)?.build()?.toString()?.trimEnd('/')
                        ?: INATBOX_BASE_URL
                } else {
                    INATBOX_BASE_URL
                }
            }
            ProviderKind.DIZIBOX -> {
                if (!isPluginBinaryUrl && configuredHost.contains("dizibox") && !configuredHost.contains("diziboxen")) {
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

    internal fun detectSeasonNumber(text: String): Int? {
        if (text.isBlank()) return null
        val patterns = listOf(
            Regex("""(?i)(?:^|[^0-9])(\d{1,2})\s*[.\-_/\s]+\s*sezon\b"""),
            Regex("""(?i)(?:sezon|season)[\s.\-_/=]+(\d{1,2})\b"""),
            Regex("""(?i)\bS\s*(\d{1,2})\b""")
        )
        return patterns.firstNotNullOfOrNull { regex ->
            regex.find(text)?.groupValues?.getOrNull(1)?.toIntOrNull()?.takeIf { it in 1..50 }
        }
    }

    internal fun extractEpisodeCode(
        title: String,
        url: String,
        fallbackSeason: Int? = null
    ): String {
        val haystack = "$title $url"
        val fullPatterns = listOf(
            Regex("""(?i)\bS\s*(\d{1,2})\s*[.\-_ ]*[EB]\s*(\d{1,3})\b"""),
            Regex("""(?i)(?:^|[^0-9])(\d{1,2})\s*[.\-_/\s]+\s*sezon(?:[^0-9]{0,24}?)(\d{1,3})\s*[.\-_/\s]+\s*(?:bölüm|bolum|episode|ep)\b"""),
            Regex("""(?i)(?:sezon|season)[\s.\-_/]*(\d{1,2})\b(?:[^0-9]{0,24}?)(?:bölüm|bolum|episode|ep)[\s.\-_/]*(\d{1,3})\b"""),
            Regex("""(?i)(?:^|[^0-9])(\d{1,2})\s*[.\-_/\s]+\s*sezon(?:[^0-9]{0,24}?)(?:bölüm|bolum|episode|ep)[\s.\-_/]*(\d{1,3})\b"""),
            Regex("""(?i)\b(\d{1,2})\s*x\s*(\d{1,3})\b""")
        )
        val fullMatch = fullPatterns.firstNotNullOfOrNull { it.find(haystack) }
        if (fullMatch != null) {
            val season = fullMatch.groupValues[1].toIntOrNull()
            val episode = fullMatch.groupValues[2].toIntOrNull()
            if (season != null && episode != null && season in 1..50 && episode in 1..999) {
                return "S$season B$episode"
            }
        }

        val seasonHint = fallbackSeason?.takeIf { it in 1..50 } ?: detectSeasonNumber(haystack)
        if (seasonHint != null) {
            val epOnlyPatterns = listOf(
                Regex("""(?i)(?:^|[^0-9])(\d{1,3})\s*[.\-_/\s]+\s*(?:bölüm|bolum|episode|ep)\b"""),
                Regex("""(?i)(?:bölüm|bolum|episode|ep)[\s.\-_/]+(\d{1,3})\b""")
            )
            val epMatch = epOnlyPatterns.firstNotNullOfOrNull { it.find(haystack) }
            val epNum = epMatch?.groupValues?.getOrNull(1)?.toIntOrNull()
            if (epNum != null && epNum in 1..999) {
                return "S$seasonHint B$epNum"
            }
        }
        return ""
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
            lowerUrl.contains("wp-login") || lowerUrl.contains("dmca") ||
            lowerUrl.contains("mobil-uygulama") || lowerUrl.contains("-apk") ||
            lowerUrl.contains("/tur/") || lowerUrl.contains("/kategori/") ||
            lowerUrl.contains("/etiket/") || lowerUrl.contains("/tag/") ||
            lowerUrl.contains("/oyuncu/") || lowerUrl.contains("/yonetmen/") ||
            lowerUrl.contains("/yil/") || lowerUrl.contains("/sayfa/")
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
                client.executeCancellable(req).use { response ->
                    notifyIfDomainRedirected(catalogUrl, response.request.url.toString())
                    if (!response.isSuccessful) {
                        return@withContext Result.failure(Exception("Siteye erişilemedi: HTTP ${response.code}"))
                    }
                    response.readBoundedString()
                }
            }

            val doc = Jsoup.parse(html, catalogUrl)
            val items = parseCatalogDocument(doc, kind, provider.name)
            Result.success(items.distinctBy { it.detailUrl })
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    internal fun parseCatalogDocument(
        doc: Document,
        kind: ProviderKind = ProviderKind.OTHER,
        providerName: String
    ): List<ContentItem> {
        val items = mutableListOf<ContentItem>()

        // 1. AI YENİDEN ONARILAN (DYNAMIC) SEÇİCİ KONTROLÜ
        if (dynamicSelectorRepository != null) {
            val customCard = dynamicSelectorRepository.getSelector(providerName, "catalog_card", "")
            if (customCard.isNotEmpty() && customCard != "article, .movie-card, .item, .poster-item, .card") {
                val customTitle = dynamicSelectorRepository.getSelector(providerName, "catalog_title", ".title, h2, h3, h4, .name")
                val customLink = dynamicSelectorRepository.getSelector(providerName, "catalog_link", "a")
                val customImg = dynamicSelectorRepository.getSelector(providerName, "catalog_img", "img")

                val dynamicCards = doc.select(customCard)
                if (dynamicCards.isNotEmpty()) {
                    for (card in dynamicCards) {
                        val aTag = card.selectFirst(customLink) ?: continue
                        val detailUrl = aTag.attr("abs:href")
                        val title = card.selectFirst(customTitle)?.text()?.trim() ?: ""
                        val posterUrl = card.selectFirst(customImg)?.attr("abs:src")
                            ?.ifBlank { card.selectFirst(customImg)?.attr("abs:data-src") }
                            ?: ""

                        if (title.isNotBlank() && detailUrl.isNotBlank()) {
                            items.add(
                                ContentItem(
                                    id = "ai_${detailUrl.hashCode()}",
                                    title = title,
                                    posterUrl = posterUrl,
                                    detailUrl = detailUrl,
                                    category = "İçerik",
                                    providerName = providerName,
                                    platforms = emptyList()
                                )
                            )
                        }
                    }
                    if (items.isNotEmpty()) return items // Başarılıysa diğer (hardcoded) yöntemleri atla
                }
            }
        }

        // FilmMakinesi specific card structure: div.film-list div.item-relative > a.item[data-title]
        val fmCards = doc.select("div.film-list div.item-relative")
        if (fmCards.isNotEmpty()) {
            for (card in fmCards) {
                val aTag = card.selectFirst("a.item[href], a[href]") ?: continue
                val detailUrl = aTag.attr("abs:href")
                val title = aTag.attr("data-title").trim()
                    .ifBlank { aTag.attr("title").trim() }
                    .ifBlank { card.selectFirst(".title, h2, h3")?.text()?.trim().orEmpty() }
                    .ifBlank { aTag.selectFirst("img")?.attr("alt")?.trim().orEmpty() }
                if (isIgnoredLink(detailUrl, title)) continue
                val img = aTag.selectFirst("img") ?: card.selectFirst("img")
                var poster = img?.let {
                    it.absUrl("data-src").ifBlank { it.absUrl("data-lazy-src") }.ifBlank { it.absUrl("src") }
                }.orEmpty()
                if (poster.contains("data:image")) poster = ""
                val category = if (detailUrl.contains("/dizi/", ignoreCase = true)) "Dizi" else "Film"
                val yearRaw = aTag.attr("data-year").trim()
                    .ifBlank { card.selectFirst(".year, .yil, .date")?.text()?.trim().orEmpty() }
                val parsedYear = Regex("""\b((?:19|20)\d{2})\b""").find(yearRaw)?.groupValues?.getOrNull(1).orEmpty()
                items.add(
                    ContentItem(
                        title = title,
                        posterUrl = poster,
                        detailUrl = detailUrl,
                        category = category,
                        providerName = providerName,
                        year = parsedYear
                    )
                )
            }
            if (items.isNotEmpty()) return items.distinctBy { it.detailUrl }
        }

        // FullHDFilmizlesene specific card structure: li.film > span.film-title
        val fhdCards = doc.select("li.film")
        if (fhdCards.isNotEmpty()) {
            for (card in fhdCards) {
                val aTag = card.selectFirst("a[href]") ?: continue
                val detailUrl = aTag.attr("abs:href")
                val title = card.selectFirst("span.film-title, .film-title")?.text()?.trim().orEmpty()
                    .ifBlank { aTag.attr("title").trim() }
                if (isIgnoredLink(detailUrl, title)) continue
                val img = card.selectFirst("img")
                var poster = img?.let {
                    it.absUrl("data-src").ifBlank { it.absUrl("data-lazy-src") }.ifBlank { it.absUrl("src") }
                }.orEmpty()
                if (poster.contains("data:image")) poster = ""
                val year = card.selectFirst("span.film-yil, .yil, .year")?.text()?.trim().orEmpty()
                items.add(
                    ContentItem(
                        title = title,
                        posterUrl = poster,
                        detailUrl = detailUrl,
                        category = "Film",
                        providerName = providerName,
                        year = Regex("""\b((?:19|20)\d{2})\b""").find(year)?.groupValues?.getOrNull(1).orEmpty()
                    )
                )
            }
            if (items.isNotEmpty()) return items.distinctBy { it.detailUrl }
        }

        val elements = when (kind) {
            ProviderKind.DIZIBOX -> doc.select(
                "article.detailed-article, article, .series-item, .dizi-item, .poster-item, .post, .item, .card"
            )
            ProviderKind.HDFILM -> doc.select(
                "div.poster-container, article, .film-box, .movie-item, .film-item, .poster-item, .movie-poster, .card-movie, .item"
            )
            ProviderKind.INATBOX, ProviderKind.OTHER -> doc.select(
                "a.poster[href], article, .poster-item, .film-box, .movie-item, .anime-card, .entry, " +
                    ".post, .item, .col-item, .card, .poster, .card-movie, .movie-poster, .poster-container, .movie-box, .film-card, .movie"
            )
        }

        for (el in elements) {
            val linkEl = when {
                el.tagName().equals("a", ignoreCase = true) && el.hasAttr("href") -> el
                kind == ProviderKind.DIZIBOX -> el.selectFirst("h3 a[href], h2 a[href], a.poster-link[href], a[href*=/diziler/], a[href]")
                else -> el.selectFirst("a[href]")
            } ?: continue
            val detailUrl = linkEl.attr("abs:href")
            val title = linkEl.attr("data-title").trim()
                .ifBlank { el.selectFirst("span.film-title, strong.poster-title, h2.title, h3 a, .title, .name, .film-title, .movie-title, h2, h3, h4")?.text()?.trim().orEmpty() }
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
            val yearSource = el.selectFirst(".year, .poster-year, .film-year, .date, .meta, span.year")?.text().orEmpty()
            val parsedYear = Regex("""\b((?:19|20)\d{2})\b""").find(yearSource)?.groupValues?.getOrNull(1).orEmpty()

            items.add(
                ContentItem(
                    title = title.trim(),
                    posterUrl = poster,
                    detailUrl = detailUrl,
                    category = providerName,
                    providerName = providerName,
                    year = parsedYear
                )
            )
        }

        if (items.isEmpty()) {
            val allLinks = doc.select("a[href]")
            for (a in allLinks) {
                val href = a.attr("abs:href")
                val text = a.attr("data-title").trim()
                    .ifBlank { a.selectFirst("h1, h2, h3, h4, strong, .title, .name")?.text()?.trim().orEmpty() }
                    .ifBlank { a.attr("title").trim() }
                    .ifBlank { a.selectFirst("img")?.attr("alt")?.trim()?.replace(Regex("""(?i)\s+(?:dizi|film)\s+izle$"""), "")?.trim().orEmpty() }
                    .ifBlank { a.text().trim() }
                val img = a.selectFirst("img")?.let {
                    it.absUrl("data-src").ifBlank { it.absUrl("data-lazy-src") }.ifBlank { it.absUrl("src") }
                }.orEmpty().let { if (it.contains("data:image")) "" else it }

                val isContentPath = when (kind) {
                    ProviderKind.DIZIBOX -> href.contains("/diziler/") || href.contains("/dizi/") || href.contains("-sezon-")
                    ProviderKind.HDFILM -> href.contains("/film/") || href.contains("-izle") || href.contains("/dizi/")
                    ProviderKind.INATBOX, ProviderKind.OTHER ->
                        href.contains("/dizi/") || href.contains("/diziler/") ||
                            href.contains("/series/") || href.contains("/anime/") ||
                            href.contains("/film/") || href.contains("/filmler/") ||
                            href.contains("/movie/") || href.contains("/izle/") ||
                            href.contains("-izle")
                }
                if (text.length > 2 && isContentPath && !isIgnoredLink(href, text)) {
                    val year = Regex("""\b((?:19|20)\d{2})\b""")
                        .find(a.selectFirst("p, .year, .date, span.year")?.text().orEmpty())
                        ?.groupValues?.getOrNull(1)
                        .orEmpty()
                    val cat = when {
                        href.contains("/dizi/", ignoreCase = true) || href.contains("/diziler/", ignoreCase = true) || href.contains("/series/", ignoreCase = true) -> "Dizi"
                        href.contains("/film/", ignoreCase = true) || href.contains("/filmler/", ignoreCase = true) || href.contains("/movie/", ignoreCase = true) -> "Film"
                        else -> providerName
                    }
                    items.add(
                        ContentItem(
                            title = text,
                            posterUrl = img,
                            detailUrl = href,
                            category = cat,
                            providerName = providerName,
                            year = year
                        )
                    )
                }
            }
        }

        return items.distinctBy { it.detailUrl }
    }

    private suspend fun fetchHdFilmCatalogViaApi(
        domain: String,
        providerName: String,
        ua: String?,
        cookie: String?
    ): List<ContentItem> = coroutineScope {
        val endpoints = listOf(
            "$domain/load/page/1/home/" to "Film",
            "$domain/load/page/2/home/" to "Film",
            "$domain/load/page/1/home-series/" to "Dizi",
            "$domain/load/page/2/home-series/" to "Dizi"
        )
        endpoints.map { (url, typeCategory) ->
            async(Dispatchers.IO) {
                val pageItems = mutableListOf<ContentItem>()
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
                    if (body.isBlank() || body.contains("Sayfa Bulunamadı", ignoreCase = true)) {
                        return@async pageItems
                    }
                    val htmlChunk = try {
                        val obj = JsonParser.parseString(body).asJsonObject
                        obj.get("html")?.asString.orEmpty()
                    } catch (_: Exception) {
                        body
                    }
                    if (htmlChunk.isBlank()) return@async pageItems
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
                        pageItems.add(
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
                    // Continue with other pages
                }
                pageItems
            }
        }.awaitAll().flatten()
    }

    fun buildPrimarySearchUrl(provider: SiteProvider, domain: String, query: String): String {
        val trimmedQuery = query.trim()
        val encoded = URLEncoder.encode(trimmedQuery, "UTF-8")
        val lowerDomain = domain.lowercase()
        return when (providerKind(provider)) {
            ProviderKind.HDFILM -> "$domain/search/?q=$encoded"
            ProviderKind.DIZIBOX -> "$domain/search/${encoded.replace("%20", "+")}/"
            ProviderKind.INATBOX, ProviderKind.OTHER -> when {
                lowerDomain.contains("filmmodu") -> "$domain/ara?q=$encoded"
                lowerDomain.contains("filmmakinesi") -> "$domain/arama/?s=$encoded"
                lowerDomain.contains("fullhdfilmizlesene") -> "$domain/arama/${encoded.replace("+", "%20")}"
                else -> "$domain/".toHttpUrlOrNull()?.newBuilder()
                    ?.addQueryParameter("s", trimmedQuery)
                    ?.build()?.toString() ?: "$domain/?s=$encoded"
            }
        }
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

            if (kind == ProviderKind.OTHER && htmlFromWebView == null) {
                return@withContext searchGenericSite(provider, domain, trimmedQuery, ua, cookie)
            }

            val searchUrl = buildPrimarySearchUrl(provider, domain, trimmedQuery)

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

                try {
                    client.executeCancellable(reqBuilder.build()).use { response ->
                        notifyIfDomainRedirected(searchUrl, response.request.url.toString())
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
                                val legacyBody = client.executeCancellable(legacyReq).use { legacyResp ->
                                    if (legacyResp.isSuccessful) legacyResp.readBoundedString() else null
                                }
                                if (!legacyBody.isNullOrBlank()) {
                                    return@use legacyBody
                                }
                            }
                            if (kind == ProviderKind.DIZIBOX && code != 403 && code != 503) {
                                val genericItems = searchGenericSite(provider, domain, trimmedQuery, ua, cookie)
                                    .getOrNull()
                                    .orEmpty()
                                if (genericItems.isNotEmpty()) {
                                    return@withContext Result.success(genericItems)
                                }
                                val fallbackItems = searchDiziboxViaCatalogFallback(provider, trimmedQuery, ua, cookie)
                                if (fallbackItems != null) {
                                    return@withContext Result.success(fallbackItems)
                                }
                            }
                            return@withContext Result.failure(Exception("Site araması başarısız: HTTP $code"))
                        }
                        response.readBoundedString()
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    if (kind == ProviderKind.DIZIBOX) {
                        val genericItems = searchGenericSite(provider, domain, trimmedQuery, ua, cookie)
                            .getOrNull()
                            .orEmpty()
                        if (genericItems.isNotEmpty()) {
                            return@withContext Result.success(genericItems)
                        }
                        val fallbackItems = searchDiziboxViaCatalogFallback(provider, trimmedQuery, ua, cookie)
                        if (!fallbackItems.isNullOrEmpty()) {
                            return@withContext Result.success(fallbackItems)
                        }
                    }
                    throw e
                }
            }

            val items = mutableListOf<ContentItem>()

            if (isHdFilm) {
                items.addAll(parseHdFilmSearchResponse(html, domain, provider.name))
            } else if (kind == ProviderKind.OTHER) {
                items.addAll(parseGenericSearchHtml(html, searchUrl, domain, provider.name))
            }

            if (items.isEmpty()) {
                items.addAll(parseSearchDocument(Jsoup.parse(html, searchUrl), kind, provider.name))
            }

            if (items.isEmpty() && isHdFilm && htmlFromWebView == null) {
                val asciiQuery = normalizeHdFilmFallbackQuery(trimmedQuery)
                if (asciiQuery.isNotBlank() && !asciiQuery.equals(trimmedQuery, ignoreCase = true)) {
                    val fallbackUrl = "$domain/search/?q=${URLEncoder.encode(asciiQuery, "UTF-8")}"
                    val fallbackReq = Request.Builder()
                        .url(fallbackUrl)
                        .header("User-Agent", ua ?: DEFAULT_USER_AGENT)
                        .header("Accept", "application/json, text/javascript, */*; q=0.01")
                        .header("X-Requested-With", "fetch")
                        .header("Referer", "$domain/")
                        .apply { if (!cookie.isNullOrBlank()) header("Cookie", cookie) }
                        .build()
                    val fallbackBody = try {
                        client.executeCancellable(fallbackReq).use { resp ->
                            if (resp.isSuccessful) resp.readBoundedString() else ""
                        }
                    } catch (e: CancellationException) {
                        throw e
                    } catch (_: Exception) {
                        ""
                    }
                    if (fallbackBody.isNotBlank()) {
                        items.addAll(parseHdFilmSearchResponse(fallbackBody, domain, provider.name))
                        if (items.isEmpty()) {
                            items.addAll(parseSearchDocument(Jsoup.parse(fallbackBody, fallbackUrl), kind, provider.name))
                        }
                    }
                }
            }

            if (items.isEmpty() && kind == ProviderKind.DIZIBOX && htmlFromWebView == null) {
                val genericItems = searchGenericSite(provider, domain, trimmedQuery, ua, cookie)
                    .getOrNull()
                    .orEmpty()
                if (genericItems.isNotEmpty()) {
                    return@withContext Result.success(genericItems)
                }
                val fallback = searchDiziboxViaCatalogFallback(provider, trimmedQuery, ua, cookie)
                if (!fallback.isNullOrEmpty()) {
                    return@withContext Result.success(fallback)
                }
            }

            Result.success(items.distinctBy { it.detailUrl })
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun normalizeHdFilmFallbackQuery(query: String): String {
        return query
            .replace('İ', 'I').replace('ı', 'i')
            .replace('Ğ', 'G').replace('ğ', 'g')
            .replace('Ü', 'U').replace('ü', 'u')
            .replace('Ş', 'S').replace('ş', 's')
            .replace('Ö', 'O').replace('ö', 'o')
            .replace('Ç', 'C').replace('ç', 'c')
            .replace(Regex("""[:\-–—_.,!?/'"()]+"""), " ")
            .replace(Regex("""\s+"""), " ")
            .trim()
    }

    private suspend fun searchGenericSite(
        provider: SiteProvider,
        domain: String,
        query: String,
        ua: String?,
        cookie: String?
    ): Result<List<ContentItem>> {
        val encoded = URLEncoder.encode(query, "UTF-8")
        val plusEncoded = encoded.replace("%20", "+")
        val pathEncoded = encoded.replace("+", "%20")
        val lowerDomain = domain.lowercase()
        val deadlineMs = System.currentTimeMillis() + 10_000L

        val genericClient = client.newBuilder()
            .connectTimeout(4, TimeUnit.SECONDS)
            .readTimeout(6, TimeUnit.SECONDS)
            .build()

        var hostUnreachable = false
        var timeoutCount = 0

        fun isHostFatalError(e: Throwable): Boolean =
            e is java.net.UnknownHostException ||
                e is java.net.ConnectException ||
                e is javax.net.ssl.SSLException

        // HDFilmIzle family uses AJAX POST /search/ returning a JSON array
        suspend fun tryAjaxPostSearch(): Result<List<ContentItem>>? {
            if (hostUnreachable || System.currentTimeMillis() > deadlineMs) return null
            return try {
                val postReq = Request.Builder()
                    .url("$domain/search/")
                    .post(FormBody.Builder().add("query", query).build())
                    .header("User-Agent", ua ?: DEFAULT_USER_AGENT)
                    .header("Accept", "application/json, text/javascript, */*; q=0.01")
                    .header("X-Requested-With", "XMLHttpRequest")
                    .header("Referer", "$domain/")
                    .apply { if (!cookie.isNullOrBlank()) header("Cookie", cookie) }
                    .build()
                val (code, body, finalUrl) = genericClient.executeCancellable(postReq).use { resp ->
                    Triple(resp.code, if (resp.isSuccessful) resp.body?.string().orEmpty() else "", resp.request.url.toString())
                }
                notifyIfDomainRedirected("$domain/search/", finalUrl)
                if (code == 403 || code == 503) {
                    return Result.failure(Exception("Site araması başarısız: HTTP $code"))
                }
                if (code in 200..299 && body.isNotBlank()) {
                    val parsed = parseGenericSearchHtml(body, finalUrl, domain, provider.name)
                    if (parsed.isNotEmpty()) {
                        return Result.success(parsed.distinctBy { it.detailUrl })
                    }
                }
                null
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                if (isHostFatalError(e)) hostUnreachable = true
                if (e is java.net.SocketTimeoutException) timeoutCount++
                null
            }
        }

        // Classic DiziPal family uses AJAX POST /api/search-autocomplete returning a JSON object map
        suspend fun tryDizipalAutocompleteSearch(): Result<List<ContentItem>>? {
            if (hostUnreachable || System.currentTimeMillis() > deadlineMs) return null
            return try {
                val postReq = Request.Builder()
                    .url("$domain/api/search-autocomplete")
                    .post(FormBody.Builder().add("query", query).build())
                    .header("User-Agent", ua ?: DEFAULT_USER_AGENT)
                    .header("Accept", "application/json, text/javascript, */*; q=0.01")
                    .header("X-Requested-With", "XMLHttpRequest")
                    .header("Referer", "$domain/")
                    .apply { if (!cookie.isNullOrBlank()) header("Cookie", cookie) }
                    .build()
                val (code, body, finalUrl) = genericClient.executeCancellable(postReq).use { resp ->
                    Triple(resp.code, if (resp.isSuccessful) resp.body?.string().orEmpty() else "", resp.request.url.toString())
                }
                notifyIfDomainRedirected("$domain/api/search-autocomplete", finalUrl)
                if (code == 403 || code == 503) {
                    return Result.failure(Exception("Site araması başarısız: HTTP $code"))
                }
                if (code in 200..299 && body.isNotBlank()) {
                    val parsed = parseGenericSearchHtml(body, finalUrl, domain, provider.name)
                    if (parsed.isNotEmpty()) {
                        return Result.success(parsed.distinctBy { it.detailUrl })
                    }
                }
                null
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                if (isHostFatalError(e)) hostUnreachable = true
                if (e is java.net.SocketTimeoutException) timeoutCount++
                null
            }
        }

        if (lowerDomain.contains("dizipal")) {
            tryDizipalAutocompleteSearch()?.let { return it }
        }

        if (lowerDomain.contains("hdfilmizle")) {
            tryAjaxPostSearch()?.let { return it }
        }

        val initialCandidates = when {
            lowerDomain.contains("ddizibox") -> listOf(
                "$domain/ara/oneri?q=$pathEncoded",
                "$domain/ara?q=$encoded",
                "$domain/api/v1/search?q=$encoded"
            )
            lowerDomain.contains("dizipal") -> listOf(
                "$domain/api/v1/search?q=$encoded",
                "$domain/?s=$encoded",
                "$domain/arama?q=$encoded",
                "$domain/search?q=$encoded",
                "$domain/arama/?s=$encoded"
            )
            lowerDomain.contains("filmmakinesi") -> listOf(
                "$domain/arama/?s=$encoded",
                "$domain/?s=$encoded"
            )
            lowerDomain.contains("fullhdfilmizlesene") -> listOf(
                "$domain/arama/$pathEncoded",
                "$domain/?s=$encoded"
            )
            lowerDomain.contains("filmmodu") -> listOf(
                "$domain/ara?q=$encoded",
                "$domain/?s=$encoded"
            )
            else -> listOf(
                "$domain/?s=$encoded",
                "$domain/ara/oneri?q=$pathEncoded",
                "$domain/ara?q=$encoded",
                "$domain/api/v1/search?q=$encoded",
                "$domain/arama/?s=$encoded",
                "$domain/arama/$pathEncoded",
                "$domain/search/?q=$encoded",
                "$domain/search/$plusEncoded/",
                "$domain/arama?q=$encoded"
            )
        }
        val queue = ArrayDeque<String>(initialCandidates)
        val triedUrls = mutableSetOf<String>()
        var lastError: Exception? = null
        var fallbackUnmatchedItems: List<ContentItem>? = null

        while (queue.isNotEmpty()) {
            if (hostUnreachable || timeoutCount >= 2 || System.currentTimeMillis() > deadlineMs) break
            val candidateUrl = queue.removeFirst()
            if (!triedUrls.add(candidateUrl)) continue
            try {
                val isJsonEndpoint = candidateUrl.contains("/ara/oneri", ignoreCase = true) ||
                    candidateUrl.contains("/api/", ignoreCase = true)
                val reqBuilder = Request.Builder()
                    .url(candidateUrl)
                    .header("User-Agent", ua ?: DEFAULT_USER_AGENT)
                    .header("Accept-Language", "tr-TR,tr;q=0.9")
                    .header("Referer", "$domain/")
                if (isJsonEndpoint) {
                    reqBuilder.header("Accept", "application/json, text/javascript, */*; q=0.01")
                    reqBuilder.header("X-Requested-With", "XMLHttpRequest")
                }
                if (!cookie.isNullOrBlank()) {
                    reqBuilder.header("Cookie", cookie)
                }
                val (code, body, finalUrl) = genericClient.executeCancellable(reqBuilder.build()).use { resp ->
                    Triple(resp.code, if (resp.isSuccessful) resp.body?.string().orEmpty() else "", resp.request.url.toString())
                }
                notifyIfDomainRedirected(candidateUrl, finalUrl)
                if (code == 403 || code == 503) {
                    return Result.failure(Exception("Site araması başarısız: HTTP $code"))
                }
                if (code !in 200..299 || body.isBlank()) {
                    lastError = Exception("Site araması başarısız: HTTP $code")
                    continue
                }
                val parsed = parseGenericSearchHtml(body, finalUrl, domain, provider.name)
                val trimmedBody = body.trimStart()
                val isHtml = !trimmedBody.startsWith("{") && !trimmedBody.startsWith("[")

                if (isHtml) {
                    val discovered = discoverSearchEndpointsFromHtml(body, finalUrl, query)
                    // Prioritize site-advertised search endpoints (JSON-LD SearchAction / <form>)
                    // right at the front of the queue whenever we haven't tried them yet.
                    for (url in discovered.asReversed()) {
                        if (url !in triedUrls && url !in queue) {
                            queue.addFirst(url)
                        }
                    }
                }

                if (parsed.isNotEmpty()) {
                    val isEcho = isHtml && isLikelyHomepageEcho(
                        html = body,
                        requestUrl = candidateUrl,
                        finalUrl = finalUrl,
                        domain = domain,
                        parsedItems = parsed,
                        query = query
                    )
                    if (isEcho) {
                        continue
                    }
                    val matching = parsed.filter { matchesSearchQueryLoosely(it.title, query) }
                    if (matching.isNotEmpty() || !isRootQueryProbe(candidateUrl)) {
                        val ranked = if (matching.isNotEmpty()) {
                            (matching + parsed).distinctBy { it.detailUrl }
                        } else {
                            parsed.distinctBy { it.detailUrl }
                        }
                        return Result.success(ranked)
                    } else if (fallbackUnmatchedItems == null) {
                        fallbackUnmatchedItems = parsed.distinctBy { it.detailUrl }
                    }
                }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                lastError = e
                if (isHostFatalError(e)) {
                    hostUnreachable = true
                    break
                }
                if (e is java.net.SocketTimeoutException) {
                    timeoutCount++
                }
            }
        }

        if (!hostUnreachable && timeoutCount < 2 && System.currentTimeMillis() <= deadlineMs) {
            if (!lowerDomain.contains("hdfilmizle")) {
                tryAjaxPostSearch()?.let { return it }
            }
            if (!lowerDomain.contains("dizipal")) {
                tryDizipalAutocompleteSearch()?.let { return it }
            }
        }

        if (!fallbackUnmatchedItems.isNullOrEmpty()) {
            return Result.success(fallbackUnmatchedItems)
        }
        return if (lastError != null) Result.failure(lastError) else Result.success(emptyList())
    }

    private fun isRootQueryProbe(url: String): Boolean {
        val parsed = url.toHttpUrlOrNull() ?: return false
        val path = parsed.encodedPath.trim('/')
        return path.isEmpty() && (!parsed.queryParameter("s").isNullOrBlank() || !parsed.queryParameter("q").isNullOrBlank())
    }

    internal fun matchesSearchQueryLoosely(title: String, query: String): Boolean {
        val normTitle = ProviderContentMatcher.normalizeForFilter(title)
        val normQuery = ProviderContentMatcher.normalizeForFilter(query)
        if (normTitle.isBlank() || normQuery.isBlank()) return false
        if (normTitle.contains(normQuery)) return true
        val tokens = normQuery.split(' ').filter { it.length >= 2 }
        if (tokens.isEmpty()) return false
        val titleTokens = normTitle.split(' ').filter { it.isNotBlank() }
        val matched = tokens.count { qt ->
            normTitle.contains(qt) || (qt.length >= 3 && titleTokens.any { tt -> tt.startsWith(qt) })
        }
        return if (tokens.size == 1) matched == 1 else matched * 2 >= tokens.size
    }

    internal fun discoverSearchEndpointsFromHtml(
        html: String,
        pageUrl: String,
        query: String
    ): List<String> {
        val discovered = linkedSetOf<String>()
        val encoded = URLEncoder.encode(query.trim(), "UTF-8")
        val pathEncoded = encoded.replace("+", "%20")

        // 1. JSON-LD SearchAction urlTemplate (e.g. "https://ddizibox.icu/ara?q={search_term_string}")
        val templateRegex = Regex(""""urlTemplate"\s*:\s*"([^"]+)"""")
        for (match in templateRegex.findAll(html)) {
            val rawTemplate = match.groupValues[1].replace("\\/", "/").trim()
            if (rawTemplate.isBlank()) continue
            val replaced = rawTemplate
                .replace("{search_term_string}", encoded, ignoreCase = true)
                .replace("{query}", encoded, ignoreCase = true)
                .replace("{q}", encoded, ignoreCase = true)
                .replace("{search}", encoded, ignoreCase = true)
            if (replaced != rawTemplate) {
                val resolved = resolveUrl(pageUrl, replaced)
                if (resolved.startsWith("http")) {
                    // If site advertises /ara?q=..., also check /ara/oneri?q=... JSON endpoint first
                    val parsed = resolved.toHttpUrlOrNull()
                    if (parsed != null && parsed.encodedPath.equals("/ara", ignoreCase = true)) {
                        val origin = "${parsed.scheme}://${parsed.host}"
                        discovered.add("$origin/ara/oneri?q=$pathEncoded")
                    }
                    discovered.add(resolved)
                }
            }
        }

        // 2. HTML search <form> elements with GET method and search input
        runCatching {
            val doc = Jsoup.parse(html, pageUrl)
            val searchParamNames = setOf("q", "s", "query", "ara", "search", "keyword", "kelime", "arama")
            for (form in doc.select("form")) {
                val method = form.attr("method").trim()
                if (method.isNotBlank() && !method.equals("get", ignoreCase = true)) continue
                val input = form.select("input[name]").firstOrNull { inp ->
                    val type = inp.attr("type").trim().lowercase()
                    val name = inp.attr("name").trim().lowercase()
                    type != "hidden" && type != "submit" && type != "button" &&
                        (type == "search" || name in searchParamNames)
                } ?: continue
                val paramName = input.attr("name").trim()
                val rawAction = form.attr("action").trim()
                val actionUrl = if (rawAction.isBlank()) pageUrl else resolveUrl(pageUrl, rawAction)
                val built = actionUrl.toHttpUrlOrNull()?.newBuilder()
                    ?.setQueryParameter(paramName, query.trim())
                    ?.build()
                    ?.toString()
                if (!built.isNullOrBlank()) {
                    val parsed = built.toHttpUrlOrNull()
                    if (parsed != null && parsed.encodedPath.equals("/ara", ignoreCase = true)) {
                        val origin = "${parsed.scheme}://${parsed.host}"
                        discovered.add("$origin/ara/oneri?q=$pathEncoded")
                    }
                    discovered.add(built)
                }
            }
        }

        return discovered.toList()
    }

    internal fun isLikelyHomepageEcho(
        html: String,
        requestUrl: String,
        finalUrl: String,
        domain: String,
        parsedItems: List<ContentItem>,
        query: String
    ): Boolean {
        if (parsedItems.isEmpty()) return false
        if (parsedItems.any { matchesSearchQueryLoosely(it.title, query) }) return false

        val cleanDomain = domain.trimEnd('/').lowercase()
        val isRootProbe = isRootQueryProbe(requestUrl) ||
            finalUrl.trimEnd('/').lowercase() == cleanDomain

        if (!isRootProbe) return false

        val doc = Jsoup.parse(html, finalUrl)
        val canonical = doc.selectFirst("link[rel=canonical]")?.attr("abs:href")?.trimEnd('/')?.lowercase().orEmpty()
        val canonicalIsHomepage = canonical.isNotBlank() &&
            (canonical == cleanDomain || canonical.removePrefix("https://www.") == cleanDomain.removePrefix("https://"))

        val pageTitleNorm = ProviderContentMatcher.normalizeForFilter(doc.title())
        val queryNorm = ProviderContentMatcher.normalizeForFilter(query)
        val titleMentionsSearch = pageTitleNorm.contains("arama") ||
            pageTitleNorm.contains("search") ||
            pageTitleNorm.contains("sonuc") ||
            pageTitleNorm.contains("result") ||
            (queryNorm.length >= 3 && pageTitleNorm.contains(queryNorm))

        if (canonicalIsHomepage && !titleMentionsSearch) return true
        if (parsedItems.size >= 10 && !titleMentionsSearch) return true
        return false
    }

    internal fun buildDirectSlugCandidates(
        domain: String,
        title: String,
        originalTitle: String = "",
        expectSeries: Boolean = false
    ): List<String> {
        val base = domain.trimEnd('/')
        if (base.isBlank()) return emptyList()

        fun toSlug(raw: String): String {
            val cleaned = raw
                .replace(Regex("""\(\s*(?:19|20)\d{2}\s*\)"""), " ")
                .replace(Regex("""(?i)\b(?:full\s*hd|hd\s*film|film\s*izle|dizi\s*izle|izle)\b"""), " ")
                .trim()
            return buildString(cleaned.length) {
                for (ch in cleaned) {
                    when (ch) {
                        'İ', 'I', 'ı' -> append('i')
                        'Ğ', 'ğ' -> append('g')
                        'Ü', 'ü' -> append('u')
                        'Ş', 'ş' -> append('s')
                        'Ö', 'ö' -> append('o')
                        'Ç', 'ç' -> append('c')
                        else -> {
                            val lower = ch.lowercaseChar()
                            when {
                                lower in 'a'..'z' || lower in '0'..'9' -> append(lower)
                                else -> append('-')
                            }
                        }
                    }
                }
            }.replace(Regex("""-+"""), "-").trim('-')
        }

        val slugs = listOf(title, originalTitle)
            .map(::toSlug)
            .filter { it.length >= 2 }
            .distinct()

        val candidates = linkedSetOf<String>()
        for (slug in slugs) {
            if (expectSeries) {
                candidates.add("$base/dizi/$slug")
                candidates.add("$base/diziler/$slug")
                candidates.add("$base/series/$slug")
                candidates.add("$base/$slug")
            } else {
                candidates.add("$base/film/$slug")
                candidates.add("$base/filmler/$slug")
                candidates.add("$base/$slug")
            }
        }
        return candidates.take(6)
    }

    internal fun parseGenericSearchHtml(
        html: String,
        baseUrl: String,
        domain: String,
        providerName: String
    ): List<ContentItem> {
        val trimmed = html.trimStart()
        if (trimmed.startsWith("[")) {
            val fromJsonArray = parseJsonArraySearchResponse(trimmed, domain, providerName)
            if (fromJsonArray.isNotEmpty()) return fromJsonArray
        }
        if (trimmed.startsWith("{")) {
            val fromJson = parseHdFilmSearchResponse(trimmed, domain, providerName)
            if (fromJson.isNotEmpty()) return fromJson
            val fromJsonMap = parseJsonMapSearchResponse(trimmed, domain, providerName, sourceUrl = baseUrl)
            if (fromJsonMap.isNotEmpty()) return fromJsonMap
        }
        return parseSearchDocument(Jsoup.parse(html, baseUrl), ProviderKind.OTHER, providerName)
    }

    internal fun parseJsonMapSearchResponse(
        body: String,
        domain: String,
        providerName: String,
        sourceUrl: String = ""
    ): List<ContentItem> {
        val items = mutableListOf<ContentItem>()
        try {
            val root = JsonParser.parseString(body)
            if (!root.isJsonObject) return emptyList()
            val rootObj = root.asJsonObject
            val isRestApiV1 = sourceUrl.contains("/api/v1/", ignoreCase = true)

            fun extractFromObject(obj: com.google.gson.JsonObject) {
                val title = obj.get("title")?.takeIf { !it.isJsonNull && it.isJsonPrimitive }?.asString?.trim().orEmpty()
                    .ifBlank { obj.get("name")?.takeIf { !it.isJsonNull && it.isJsonPrimitive }?.asString?.trim().orEmpty() }
                if (title.isBlank()) return

                val type = obj.get("type")?.takeIf { !it.isJsonNull && it.isJsonPrimitive }?.asString?.trim().orEmpty()
                val usePluralRoutes = isRestApiV1 || obj.has("poster_url")
                val rawUrl = obj.get("url")?.takeIf { !it.isJsonNull && it.isJsonPrimitive }?.asString?.trim().orEmpty()
                    .ifBlank {
                        val slug = obj.get("slug")?.takeIf { !it.isJsonNull && it.isJsonPrimitive }?.asString?.trim().orEmpty()
                        when {
                            slug.isBlank() -> ""
                            slug.startsWith("http") || slug.startsWith("/") -> slug
                            type.equals("dizi", ignoreCase = true) ||
                                type.equals("series", ignoreCase = true) ||
                                type.equals("tv", ignoreCase = true) ->
                                if (usePluralRoutes) "/diziler/$slug" else "/dizi/$slug"
                            else ->
                                if (usePluralRoutes) "/filmler/$slug" else "/film/$slug"
                        }
                    }
                if (rawUrl.isBlank()) return
                val detailUrl = resolveUrl(domain, rawUrl)
                if (isIgnoredLink(detailUrl, title)) return

                val rawPoster = obj.get("poster_url")?.takeIf { !it.isJsonNull && it.isJsonPrimitive }?.asString?.trim().orEmpty()
                    .ifBlank { obj.get("poster")?.takeIf { !it.isJsonNull && it.isJsonPrimitive }?.asString?.trim().orEmpty() }
                    .ifBlank { obj.get("thumb_url")?.takeIf { !it.isJsonNull && it.isJsonPrimitive }?.asString?.trim().orEmpty() }
                    .ifBlank { obj.get("image")?.takeIf { !it.isJsonNull && it.isJsonPrimitive }?.asString?.trim().orEmpty() }
                val posterUrl = if (rawPoster.isNotBlank()) resolveUrl(domain, rawPoster) else ""
                val year = obj.get("year")?.takeIf { !it.isJsonNull && it.isJsonPrimitive }?.asString?.trim().orEmpty()
                val category = when {
                    type.equals("dizi", ignoreCase = true) ||
                        type.equals("series", ignoreCase = true) ||
                        type.equals("tv", ignoreCase = true) ||
                        detailUrl.contains("/dizi/", ignoreCase = true) ||
                        detailUrl.contains("/diziler/", ignoreCase = true) ||
                        detailUrl.contains("/series/", ignoreCase = true) -> "Dizi"
                    type.equals("anime", ignoreCase = true) ||
                        detailUrl.contains("/anime/", ignoreCase = true) -> "Anime"
                    type.equals("film", ignoreCase = true) ||
                        type.equals("movie", ignoreCase = true) ||
                        detailUrl.contains("/film/", ignoreCase = true) ||
                        detailUrl.contains("/filmler/", ignoreCase = true) ||
                        detailUrl.contains("/movie/", ignoreCase = true) -> "Film"
                    else -> providerName
                }

                items.add(
                    ContentItem(
                        title = title,
                        posterUrl = posterUrl,
                        detailUrl = detailUrl,
                        category = category,
                        providerName = providerName,
                        year = year
                    )
                )
            }

            val skippedKeys = setOf("people", "actors", "cast", "oyuncular", "counts", "meta", "pagination")

            // First check common container arrays/maps (data, results, items, movies, series, anime)
            for (containerKey in listOf("data", "results", "items", "movies", "series", "anime", "films", "diziler", "filmler")) {
                val container = rootObj.get(containerKey) ?: continue
                when {
                    container.isJsonArray -> {
                        for (el in container.asJsonArray) {
                            if (el.isJsonObject) extractFromObject(el.asJsonObject)
                        }
                    }
                    container.isJsonObject -> {
                        for ((_, v) in container.asJsonObject.entrySet()) {
                            if (v.isJsonObject) extractFromObject(v.asJsonObject)
                        }
                    }
                }
            }

            // Classic DiziPal map: { "1234": { "title": "Gassal", "url": "/dizi/gassal", "type": "series" }, ... }
            if (items.isEmpty()) {
                for ((key, value) in rootObj.entrySet()) {
                    if (key.lowercase() in skippedKeys) continue
                    if (value.isJsonObject) {
                        extractFromObject(value.asJsonObject)
                    } else if (value.isJsonArray) {
                        for (el in value.asJsonArray) {
                            if (el.isJsonObject) extractFromObject(el.asJsonObject)
                        }
                    }
                }
            }
        } catch (_: Exception) {
            // Fall through to HTML parsing
        }
        return items.distinctBy { it.detailUrl }
    }

    internal fun parseJsonArraySearchResponse(
        body: String,
        domain: String,
        providerName: String
    ): List<ContentItem> {
        val items = mutableListOf<ContentItem>()
        try {
            val root = JsonParser.parseString(body)
            if (!root.isJsonArray) return emptyList()
            for (elem in root.asJsonArray) {
                if (!elem.isJsonObject) continue
                val obj = elem.asJsonObject
                val title = obj.get("name")?.takeIf { !it.isJsonNull }?.asString?.trim().orEmpty()
                    .ifBlank { obj.get("title")?.takeIf { !it.isJsonNull }?.asString?.trim().orEmpty() }
                if (title.isBlank()) continue

                val rawUrl = obj.get("url")?.takeIf { !it.isJsonNull }?.asString?.trim().orEmpty()
                    .ifBlank {
                        val slug = obj.get("slug")?.takeIf { !it.isJsonNull }?.asString?.trim().orEmpty()
                        val type = obj.get("type")?.takeIf { !it.isJsonNull }?.asString?.trim().orEmpty()
                        when {
                            slug.isBlank() -> ""
                            slug.startsWith("http") || slug.startsWith("/") -> slug
                            type.equals("dizi", ignoreCase = true) ||
                                type.equals("series", ignoreCase = true) ||
                                type.equals("tv", ignoreCase = true) -> "/dizi/$slug/"
                            else -> "/$slug/"
                        }
                    }
                if (rawUrl.isBlank()) continue
                val detailUrl = resolveUrl(domain, rawUrl)
                if (isIgnoredLink(detailUrl, title)) continue

                val rawPoster = obj.get("thumb_url")?.takeIf { !it.isJsonNull }?.asString?.trim().orEmpty()
                    .ifBlank { obj.get("poster")?.takeIf { !it.isJsonNull }?.asString?.trim().orEmpty() }
                    .ifBlank { obj.get("image")?.takeIf { !it.isJsonNull }?.asString?.trim().orEmpty() }
                val posterUrl = if (rawPoster.isNotBlank()) resolveUrl(domain, rawPoster) else ""
                val year = obj.get("year")?.takeIf { !it.isJsonNull }?.asString?.trim().orEmpty()
                val type = obj.get("type")?.takeIf { !it.isJsonNull }?.asString?.trim().orEmpty()
                val category = when {
                    type.equals("dizi", ignoreCase = true) ||
                        type.equals("series", ignoreCase = true) ||
                        type.equals("tv", ignoreCase = true) ||
                        detailUrl.contains("/dizi/", ignoreCase = true) -> "Dizi"
                    else -> "Film"
                }

                items.add(
                    ContentItem(
                        title = title,
                        posterUrl = posterUrl,
                        detailUrl = detailUrl,
                        category = category,
                        providerName = providerName,
                        year = year
                    )
                )
            }
        } catch (_: Exception) {
            // Fall through to HTML parsing
        }
        return items
    }

    private fun parseSearchDocument(
        doc: Document,
        kind: ProviderKind,
        providerName: String
    ): List<ContentItem> {
        // FilmMakinesi search cards
        if (kind == ProviderKind.OTHER) {
            val fmCards = doc.select("div.film-list div.item-relative")
            if (fmCards.isNotEmpty()) {
                val fmItems = parseCatalogDocument(doc, kind, providerName)
                if (fmItems.isNotEmpty()) return fmItems
            }
            val fhdCards = doc.select("li.film")
            if (fhdCards.isNotEmpty()) {
                val fhdItems = parseCatalogDocument(doc, kind, providerName)
                if (fhdItems.isNotEmpty()) return fhdItems
            }
        }

        val items = mutableListOf<ContentItem>()
        val elements = when (kind) {
            ProviderKind.DIZIBOX -> {
                val detailed = doc.select("article.detailed-article")
                if (detailed.isNotEmpty()) detailed
                else doc.select("article, .series-item, .dizi-item, .poster-item, .post, .item, .card")
            }
            ProviderKind.HDFILM -> doc.select("div.poster-container, article, .film-box, .movie-item, .film-item, .poster-item, .card-movie, .item")
            ProviderKind.INATBOX, ProviderKind.OTHER -> doc.select(
                "div.sx-item, a.poster[href], article, div.post-item, div.episode-item, div.search-item, li.search-item, " +
                    ".result-item, .search-result, .search-card, .content-card, .poster-item, .film-box, " +
                    ".movie-item, .series-item, .dizi-item, .anime-card, .entry, .post, .item, .card, " +
                    ".poster, .card-movie, .poster-container, .movie-box, .film-card, .movie"
            )
        }

        for (el in elements) {
            val linkEl = when {
                el.tagName().equals("a", ignoreCase = true) && el.hasAttr("href") -> el
                kind == ProviderKind.DIZIBOX -> el.selectFirst("h3 a[href], h2 a[href], a[href*=/diziler/], a[href]")
                else -> el.selectFirst("h2 a[href], h3 a[href], h4 a[href], a.item[href], a.poster[href], a[href]")
            } ?: continue
            val detailUrl = linkEl.attr("abs:href")
            val title = linkEl.attr("data-title").trim()
                .ifBlank { el.selectFirst("span.film-title, strong.poster-title, h3 a, h2.title, .title, .name, .film-title, .movie-title, h2, h3, h4")?.text()?.trim().orEmpty() }
                .ifBlank { linkEl.attr("title").trim() }
                .ifBlank {
                    el.select("img").attr("alt").trim()
                        .replace(Regex("""(?i)\s+(?:dizi|film)\s+izle$"""), "")
                        .trim()
                }
                .ifBlank { linkEl.text().trim() }
            if (isIgnoredLink(detailUrl, title)) continue

            val image = el.selectFirst("img")
            var poster = image?.let {
                it.absUrl("data-src")
                    .ifBlank { it.absUrl("data-lazy-src") }
                    .ifBlank { it.absUrl("src") }
            }.orEmpty()
            if (poster.contains("data:image")) poster = ""

            val yearSource = when (kind) {
                ProviderKind.DIZIBOX -> el.selectFirst(".custom-fields-container")?.text().orEmpty()
                else -> linkEl.attr("data-year").trim()
                    .ifBlank { el.attr("data-year").trim() }
                    .ifBlank {
                        el.selectFirst(".year, .poster-year, .date, .meta, .custom-fields-container, .film-year, span.year, span.film-yil, p")?.text().orEmpty()
                    }
            }
            val parsedYear = Regex("""\b((?:19|20)\d{2})\b""")
                .find(yearSource)
                ?.groupValues?.getOrNull(1)
                .orEmpty()

            val category = when {
                kind == ProviderKind.DIZIBOX -> "Dizi"
                detailUrl.contains("/dizi", ignoreCase = true) ||
                    detailUrl.contains("/series", ignoreCase = true) ||
                    detailUrl.contains("/tv/", ignoreCase = true) -> "Dizi"
                detailUrl.contains("/film", ignoreCase = true) ||
                    detailUrl.contains("/movie", ignoreCase = true) -> "Film"
                else -> providerName
            }

            items.add(
                ContentItem(
                    title = title,
                    posterUrl = poster,
                    detailUrl = detailUrl,
                    category = category,
                    providerName = providerName,
                    year = parsedYear
                )
            )
        }

        // Tailwind / Next.js / minimal custom sites without semantic CSS card classes:
        // scan same-host anchors pointing to /dizi/, /diziler/, /series/, /film/, /filmler/, /movie/
        if (items.isEmpty() && kind == ProviderKind.OTHER) {
            val baseHost = doc.location().toHttpUrlOrNull()?.host?.lowercase()?.removePrefix("www.")
            for (anchor in doc.select("a[href]")) {
                val href = anchor.attr("abs:href")
                if (!href.startsWith("http")) continue
                val parsedHref = href.toHttpUrlOrNull() ?: continue
                if (!baseHost.isNullOrBlank() &&
                    !parsedHref.host.lowercase().removePrefix("www.").equals(baseHost, ignoreCase = true)
                ) continue

                val pathLower = parsedHref.encodedPath.lowercase()
                val isSeriesPath = pathLower.contains("/dizi/") || pathLower.contains("/diziler/") || pathLower.contains("/series/")
                val isMoviePath = pathLower.contains("/film/") || pathLower.contains("/filmler/") || pathLower.contains("/movie/")
                if (!isSeriesPath && !isMoviePath) continue

                val rawTitle = anchor.attr("data-title").trim()
                    .ifBlank { anchor.selectFirst("h1, h2, h3, h4, strong, span.title, .name, .title")?.text()?.trim().orEmpty() }
                    .ifBlank { anchor.attr("title").trim() }
                    .ifBlank { anchor.selectFirst("img")?.attr("alt")?.trim().orEmpty() }
                    .ifBlank { anchor.text().trim() }
                val cleanTitle = rawTitle.replace(Regex("""\s+"""), " ").trim()
                if (cleanTitle.length < 2 || isIgnoredLink(href, cleanTitle)) continue

                val img = anchor.selectFirst("img")
                var poster = img?.let {
                    it.absUrl("data-src").ifBlank { it.absUrl("data-lazy-src") }.ifBlank { it.absUrl("src") }
                }.orEmpty()
                if (poster.contains("data:image")) poster = ""

                val year = Regex("""\b((?:19|20)\d{2})\b""").find(anchor.text())?.groupValues?.getOrNull(1).orEmpty()
                items.add(
                    ContentItem(
                        title = cleanTitle,
                        posterUrl = poster,
                        detailUrl = href,
                        category = if (isSeriesPath) "Dizi" else "Film",
                        providerName = providerName,
                        year = year
                    )
                )
            }
        }
        return items.distinctBy { it.detailUrl }
    }

    private suspend fun searchDiziboxViaCatalogFallback(
        provider: SiteProvider,
        query: String,
        ua: String?,
        cookie: String?
    ): List<ContentItem>? {
        val catalog = fetchCatalog(provider, ua, cookie).getOrNull() ?: return null
        return catalog.filter { item -> matchesSearchQueryLoosely(item.title, query) }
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
                client.executeCancellable(req).use { response ->
                    if (!response.isSuccessful) {
                        return@withContext Result.failure(Exception("Detay sayfası yüklenemedi: HTTP ${response.code}"))
                    }
                    response.readBoundedString()
                }
            }
            val doc = Jsoup.parse(html, detailUrl)
            val isDizibox = detailUrl.contains("dizibox", ignoreCase = true) &&
                !detailUrl.contains("ddizibox", ignoreCase = true) &&
                !detailUrl.contains("diziboxen", ignoreCase = true)
            val isHdFilm = detailUrl.contains("hdfilmcehennemi", ignoreCase = true)

            val title = extractCleanDetailTitle(doc)
            val description = doc.select(
                "article.post-info-content > p, .post-info-content > p, article.text-white > p, " +
                    "div.info-description p, div.ozet-ic > p, .tv-story p, .series-story p, " +
                    ".description, .synopsis, .summary, .entry-content p, #sinopsis p, .ozet, .movie-summary, .series-summary"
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

                // Fetch additional season pages (e.g. 2. Sezon, 3. Sezon) in parallel so multi-season
                // TMDb series resolve all seasons cleanly without stalling.
                val existingEpUrls = episodes.map { it.url.trimEnd('/') }.toHashSet()
                val seasonUrls = findDiziboxSeasonLinks(doc, detailUrl)
                    .filterNot { it.trimEnd('/').equals(detailUrl.trimEnd('/'), ignoreCase = true) }
                    .take(4)
                if (seasonUrls.isNotEmpty()) {
                    val seasonClient = client.newBuilder()
                        .connectTimeout(6, TimeUnit.SECONDS)
                        .readTimeout(8, TimeUnit.SECONDS)
                        .build()
                    val seasonEpisodes = coroutineScope {
                        seasonUrls.map { seasonUrl ->
                            async(Dispatchers.IO) {
                                val list = mutableListOf<Episode>()
                                try {
                                    val seasonReq = buildGetRequest(seasonUrl, ua, cookie, referer = detailUrl)
                                    seasonClient.executeCancellable(seasonReq).use { seasonResp ->
                                        if (seasonResp.isSuccessful) {
                                            val seasonHtml = seasonResp.readBoundedString()
                                            val seasonDoc = Jsoup.parse(seasonHtml, seasonUrl)
                                            collectDiziboxEpisodes(seasonDoc, seasonUrl, list)
                                        }
                                    }
                                } catch (e: CancellationException) {
                                    throw e
                                } catch (_: Exception) {
                                    // Continue with other seasons
                                }
                                list
                            }
                        }.awaitAll()
                    }
                    for (seasonList in seasonEpisodes) {
                        for (ep in seasonList) {
                            if (existingEpUrls.add(ep.url.trimEnd('/'))) {
                                episodes.add(ep)
                            }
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

            // FilmMakinesi series episode list: div#sezonTabContent div.col-12
            if (episodes.isEmpty()) {
                val fmEpCards = doc.select("div#sezonTabContent div.col-12")
                for (card in fmEpCards) {
                    val epUrl = card.selectFirst("a[href]")?.attr("abs:href").orEmpty()
                    if (!epUrl.startsWith("http") || epUrl.trimEnd('/') == detailUrl.trimEnd('/')) continue
                    val epRawTitle = card.selectFirst("div.ep-title")?.text()?.trim().orEmpty()
                    val epSubName = card.selectFirst("div.ep-details span")?.text()?.trim().orEmpty()
                    val displayTitle = listOf(epRawTitle, epSubName).filter { it.isNotBlank() }.joinToString(" • ")
                        .ifBlank { "Bölüm ${episodes.size + 1}" }
                    episodes.add(
                        Episode(
                            title = displayTitle,
                            url = epUrl,
                            episodeCode = extractEpisodeCode(epRawTitle.ifBlank { displayTitle }, epUrl)
                        )
                    )
                }
            }

            if (episodes.isEmpty()) {
                collectGenericEpisodes(doc, detailUrl, detailUrl, episodes)

                // Fetch additional season pages (e.g. DiziPal #season-options-list, .season-tabs, /sezon-2)
                if (!isDizibox && !isHdFilm) {
                    val existingEpUrls = episodes.map { it.url.trimEnd('/') }.toHashSet()
                    val seasonUrls = findGenericSeasonLinks(doc, detailUrl)
                        .filterNot { it.trimEnd('/').equals(detailUrl.trimEnd('/'), ignoreCase = true) }
                        .take(6)
                    if (seasonUrls.isNotEmpty()) {
                        val seasonClient = client.newBuilder()
                            .connectTimeout(6, TimeUnit.SECONDS)
                            .readTimeout(8, TimeUnit.SECONDS)
                            .build()
                        val seasonEpisodes = coroutineScope {
                            seasonUrls.map { seasonUrl ->
                                async(Dispatchers.IO) {
                                    val list = mutableListOf<Episode>()
                                    try {
                                        val seasonReq = buildGetRequest(seasonUrl, ua, cookie, referer = detailUrl)
                                        seasonClient.executeCancellable(seasonReq).use { seasonResp ->
                                            if (seasonResp.isSuccessful) {
                                                val seasonHtml = seasonResp.readBoundedString()
                                                val seasonDoc = Jsoup.parse(seasonHtml, seasonUrl)
                                                collectGenericEpisodes(seasonDoc, seasonUrl, detailUrl, list)
                                            }
                                        }
                                    } catch (e: CancellationException) {
                                        throw e
                                    } catch (_: Exception) {
                                        // Continue with other seasons
                                    }
                                    list
                                }
                            }.awaitAll()
                        }
                        for (seasonList in seasonEpisodes) {
                            for (ep in seasonList) {
                                if (existingEpUrls.add(ep.url.trimEnd('/'))) {
                                    episodes.add(ep)
                                }
                            }
                        }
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
                    episodes = episodes.distinctBy { it.url.trimEnd('/') }
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    internal fun collectGenericEpisodes(
        doc: Document,
        pageUrl: String,
        detailUrl: String,
        out: MutableList<Episode>
    ) {
        val pageSeasonHint = detectSeasonNumber(pageUrl) ?: 1
        val seen = out.map { it.url.trimEnd('/') }.toHashSet()

        fun resolveContainerSeason(el: org.jsoup.nodes.Element): Int {
            var cur: org.jsoup.nodes.Element? = el
            var depth = 0
            while (cur != null && depth < 6) {
                val dataSeason = cur.attr("data-season").ifBlank { cur.attr("data-sezon") }.toIntOrNull()
                if (dataSeason != null && dataSeason in 1..50) return dataSeason
                val idSeason = detectSeasonNumber(cur.id())
                if (idSeason != null) return idSeason
                cur = cur.parent()
                depth++
            }
            return pageSeasonHint
        }

        fun addEpisode(epUrl: String, epTitle: String, seasonHint: Int) {
            val trimmed = epUrl.trimEnd('/')
            if (!epUrl.startsWith("http") ||
                trimmed.equals(detailUrl.trimEnd('/'), ignoreCase = true) ||
                isDiziboxSeriesRootUrl(epUrl) ||
                !seen.add(trimmed)
            ) return
            val cleanTitle = epTitle.replace(Regex("""\s+"""), " ").trim()
                .ifBlank { "Bölüm ${out.size + 1}" }
            out.add(
                Episode(
                    title = cleanTitle,
                    url = epUrl,
                    episodeCode = extractEpisodeCode(cleanTitle, epUrl, fallbackSeason = seasonHint)
                )
            )
        }

        // 1. DiziPal / custom series card items (div.episode-item, li.episode-item, article.type2 ul li)
        val dpCards = doc.select("div.episode-item, li.episode-item, article.type2 ul li, div.last-episodes .episode-item")
        for (card in dpCards) {
            val anchor = if (card.tagName().equals("a", ignoreCase = true)) card else card.selectFirst("a[href]") ?: continue
            val epUrl = anchor.attr("abs:href")
            val namePart = card.selectFirst("div.name, .episode-name, .ep-name, h3, h4")?.text()?.trim().orEmpty()
            val epPart = card.selectFirst("div.episode, .episode-title, .ep-title, span.episode, .date")?.text()?.trim().orEmpty()
            val epTitle = listOf(epPart, namePart)
                .filter { it.isNotBlank() }
                .distinct()
                .joinToString(" • ")
                .ifBlank { anchor.text().trim() }
                .ifBlank { anchor.attr("title").trim() }
            addEpisode(epUrl, epTitle, resolveContainerSeason(card))
        }

        // 2. Standard episode list selectors across Turkish & WordPress series themes
        if (out.isEmpty()) {
            val epElements = doc.select(
                "a.season-episode[href], a.episode-item[href], .episode-item a[href], " +
                    ".episodes a, .episodes-list a, .episode-list a, .list-episodes a, " +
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
                addEpisode(epUrl, epTitle, resolveContainerSeason(el))
            }
        }

        // 3. Generic episode-URL anchor scan fallback (for Tailwind / Next.js / classless custom sites)
        if (out.isEmpty()) {
            val baseHost = pageUrl.toHttpUrlOrNull()?.host?.lowercase()?.removePrefix("www.")
            val seriesSlug = detailUrl.toHttpUrlOrNull()?.pathSegments
                ?.lastOrNull { it.isNotBlank() }
                ?.lowercase()
            val epUrlPattern = Regex(
                """(?i)(?:-\d{1,2}-sezon-\d{1,3}-bolum|sezon[-/]\d{1,2}[-/]bolum[-/]\d{1,3}|season[-/]\d{1,2}[-/]episode[-/]\d{1,3}|/bolum[-/]?\d+|/bolumler/[^/?#]+|\b\d{1,3}-bolum\b|\bs\d{1,2}[eb]\d{1,3}\b)"""
            )
            val matchedLinks = mutableListOf<Triple<String, String, Int>>()
            for (link in doc.select("a[href]")) {
                val url = link.attr("abs:href")
                if (!url.startsWith("http")) continue
                val parsed = url.toHttpUrlOrNull() ?: continue
                if (!baseHost.isNullOrBlank() &&
                    !parsed.host.lowercase().removePrefix("www.").equals(baseHost, ignoreCase = true)
                ) continue
                if (epUrlPattern.containsMatchIn(url)) {
                    val epTitle = link.text().trim()
                        .ifBlank { link.attr("title").trim() }
                        .ifBlank { link.attr("aria-label").trim() }
                    matchedLinks.add(Triple(url, epTitle, resolveContainerSeason(link)))
                }
            }
            // If some links explicitly belong to this series slug, drop unrelated sidebar "Son Bölümler" links
            val filteredLinks = if (!seriesSlug.isNullOrBlank() && seriesSlug.length >= 3) {
                val slugMatches = matchedLinks.filter { it.first.lowercase().contains(seriesSlug) }
                if (slugMatches.isNotEmpty()) slugMatches else matchedLinks
            } else {
                matchedLinks
            }
            for ((url, epTitle, seasonHint) in filteredLinks) {
                addEpisode(url, epTitle, seasonHint)
            }
        }
    }

    internal fun findGenericSeasonLinks(doc: Document, detailUrl: String): List<String> {
        val seasonUrls = linkedSetOf<String>()
        val baseHost = detailUrl.toHttpUrlOrNull()?.host?.lowercase()?.removePrefix("www.")
        val seasonUrlPattern = Regex("""(?i)(?:/sezon[-/]?\d{1,2}|[-/]\d{1,2}-sezon(?:-[^/"']+)?|[?&]season=\d{1,2}|[?&]sezon=\d{1,2})/?$""")

        fun consider(rawUrl: String) {
            val cleanedRaw = rawUrl.trim().substringBefore('#')
            val resolved = resolveUrl(detailUrl, cleanedRaw).substringBefore('#')
            if (!resolved.startsWith("http")) return
            val parsed = resolved.toHttpUrlOrNull() ?: return
            if (!baseHost.isNullOrBlank() &&
                !parsed.host.lowercase().removePrefix("www.").equals(baseHost, ignoreCase = true)
            ) return
            if (resolved.trimEnd('/').equals(detailUrl.substringBefore('#').trimEnd('/'), ignoreCase = true)) return
            val lower = resolved.lowercase()
            if (lower.contains("-bolum") || lower.contains("/bolum") || lower.contains("/episode")) return
            seasonUrls.add(resolved)
        }

        doc.select(
            "#season-options-list a[href], .season-tabs a[href], .seasons-list a[href], " +
                ".season-menu a[href], .season-selector a[href], ul.seasons li a[href]"
        ).forEach { link ->
            consider(link.attr("abs:href"))
        }

        doc.select("a[href]").forEach { link ->
            val url = link.attr("abs:href").substringBefore('#')
            if (seasonUrlPattern.containsMatchIn(url)) {
                consider(url)
            }
        }

        doc.select("select option[value]").forEach { opt ->
            val rawVal = opt.attr("value").trim().substringBefore('#')
            if (seasonUrlPattern.containsMatchIn(rawVal)) {
                consider(rawVal)
            }
        }

        return seasonUrls.toList()
    }

    private fun extractCleanDetailTitle(doc: Document): String {
        val fmH1 = doc.selectFirst("h1.title")?.ownText()?.trim()?.takeIf { it.isNotBlank() }
        val candidates = listOf(
            fmH1,
            doc.selectFirst("div.izle-titles")?.text(),
            doc.selectFirst("h1.section-title")?.text(),
            doc.selectFirst("div.card-header > h1")?.text(),
            doc.selectFirst("div.card-header > h2")?.text(),
            doc.selectFirst("h1.entry-title")?.text(),
            doc.selectFirst("h1")?.text(),
            doc.selectFirst(".series-title")?.text(),
            doc.selectFirst(".movie-title")?.text(),
            doc.selectFirst(".anime-title")?.text(),
            doc.selectFirst("meta[property=og:title]")?.attr("content"),
            doc.selectFirst(".title")?.text(),
            doc.title().substringBefore(" | ").substringBefore(" - ")
        )
        for (raw in candidates) {
            val cleaned = raw?.trim()
                ?.substringBefore(" izle")
                ?.substringBefore(" İzle")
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
        val seasonPattern = Regex("""(?i)[-/]\d{1,2}-sezon(?:-[^/"']+)?/?$""")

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
        htmlFromWebView: String? = null,
        isPreScan: Boolean = false
    ): Result<ExtractedStream> = withContext(Dispatchers.IO) {
        try {
            val effectiveUa = ua ?: DEFAULT_USER_AGENT
            val activeClient = if (isPreScan) {
                client.newBuilder()
                    .connectTimeout(4, TimeUnit.SECONDS)
                    .readTimeout(5, TimeUnit.SECONDS)
                    .build()
            } else {
                client
            }
            val html = if (htmlFromWebView != null) {
                htmlFromWebView
            } else {
                val req = buildGetRequest(episodeUrl, effectiveUa, cookie, referer = episodeUrl)
                activeClient.executeCancellable(req).use { response ->
                    if (!response.isSuccessful) {
                        return@withContext Result.failure(Exception("Bölüm sayfası yüklenemedi: HTTP ${response.code}"))
                    }
                    response.readBoundedString()
                }
            }
            val doc = Jsoup.parse(html, episodeUrl)

            // 0. Dizibox dedicated flow: #video-area iframe -> king.php?wmode=opaque&v=... -> #Player iframe -> /embed/sheila/
            if (episodeUrl.contains("dizibox", ignoreCase = true) &&
                !episodeUrl.contains("ddizibox", ignoreCase = true)
            ) {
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

            // 0.7. FilmMakinesi dedicated flow: div.after-player iframe[data-src|src] + div.video-parts a[data-video_url]
            if (episodeUrl.contains("filmmakinesi", ignoreCase = true) ||
                doc.selectFirst("div.after-player iframe, div.video-parts a[data-video_url]") != null
            ) {
                val fmStream = extractFilmMakinesiStream(doc, episodeUrl, effectiveUa, cookie)
                if (fmStream != null) {
                    return@withContext Result.success(fmStream)
                }
            }

            // 0.8. FullHDFilmizlesene / SCX JSON flow: var scx = {...} -> ROT13 + Base64 -> RapidVid / VidMoxy / Trstx
            if (html.contains("var scx =") || html.contains("scx = {")) {
                val scxStream = extractScxStream(doc, html, episodeUrl, effectiveUa, cookie)
                if (scxStream != null) {
                    return@withContext Result.success(scxStream)
                }
            }

            // 0.85. Pilavyer deferred-template player (e.g. ddizibox.icu):
            // <div data-pv="SLUG"> + <script src="BASE/(assets/js/core|e/c).js"> -> BASE/assets/js/s.php?s=SLUG -> window.__PLAYER__
            val pilavyerStream = extractPilavyerStream(html, episodeUrl, effectiveUa)
            if (pilavyerStream != null) {
                return@withContext Result.success(pilavyerStream)
            }

            // 0.9. Next.js / Laravel REST v1 & OpenGraph og:video flow (e.g. dizipalorjinal / videoplays.cfd)
            val restApiOrOgStream = extractRestApiOrOgVideoStream(doc, html, episodeUrl, effectiveUa, cookie)
            if (restApiOrOgStream != null) {
                return@withContext Result.success(restApiOrOgStream)
            }

            // 1. Direct <video> or <source> tags (score all candidates so 1080p/master wins over 480p)
            val videoCandidates = mutableListOf<Pair<String, String>>()
            for (srcEl in doc.select("video source[src], video source[data-src]")) {
                val url = srcEl.absUrl("src").ifBlank { srcEl.absUrl("data-src") }
                if (url.isNotBlank() && !isTrapStreamUrl(url)) {
                    val hint = listOf(
                        srcEl.attr("label"),
                        srcEl.attr("size"),
                        srcEl.attr("res"),
                        srcEl.attr("data-res"),
                        srcEl.attr("title")
                    ).firstOrNull { it.isNotBlank() }.orEmpty()
                    videoCandidates.add(buildAbsUrl(episodeUrl, url) to hint)
                }
            }
            for (vidEl in doc.select("video")) {
                val url = vidEl.absUrl("src").ifBlank { vidEl.absUrl("data-src") }
                if (url.isNotBlank() && !isTrapStreamUrl(url)) {
                    videoCandidates.add(buildAbsUrl(episodeUrl, url) to "")
                }
            }
            val bestVideoSrc = pickBestMediaUrl(videoCandidates)
            if (!bestVideoSrc.isNullOrBlank()) {
                return@withContext Result.success(
                    ExtractedStream(
                        streamUrl = bestVideoSrc,
                        headers = buildPlaybackHeaders(episodeUrl, effectiveUa, cookie),
                        referer = episodeUrl,
                        userAgent = effectiveUa
                    )
                )
            }

            // 2. Scan ALL iframe / embed elements and resolve them to direct .mp4 / .m3u8 stream links
            val discoveredPlayerIframes = mutableListOf<String>()
            val allIframes = doc.select(
                "div.after-player iframe, div.card-video > iframe, #video-area iframe, iframe.vpx, " +
                    "iframe[data-src], iframe[data-litespeed-src], iframe[src], iframe[data-url], " +
                    "iframe[data-video], iframe[data-video_url], iframe[data-embed], iframe[data-iframe]"
            )
            for (iframe in allIframes) {
                val rawSrc = iframe.attr("data-src")
                    .ifEmpty { iframe.attr("data-litespeed-src") }
                    .ifEmpty { iframe.attr("src") }
                    .ifEmpty { iframe.attr("data-url") }
                    .ifEmpty { iframe.attr("data-video") }
                    .ifEmpty { iframe.attr("data-video_url") }
                    .ifEmpty { iframe.attr("data-embed") }
                    .ifEmpty { iframe.attr("data-iframe") }

                if (rawSrc.isBlank() || rawSrc.startsWith("about:") || rawSrc.startsWith("javascript:") || rawSrc.contains("\${")) continue

                val fullIframeUrl = buildAbsUrl(episodeUrl, rawSrc)
                if (isLikelyPlayerIframeUrl(fullIframeUrl) && fullIframeUrl !in discoveredPlayerIframes) {
                    discoveredPlayerIframes.add(fullIframeUrl)
                }
                val resolvedStream = resolveVideoHost(fullIframeUrl, episodeUrl, effectiveUa, cookie)
                if (resolvedStream != null) {
                    return@withContext Result.success(resolvedStream)
                }
            }

            // 3. Scan option tab links (server selector sub-pages, including HDFilmCehennemi card-nav & Turkish part tabs)
            val optionLinks = doc.select(
                "nav.nav.card-nav.nav-slider a.nav-link[href], nav.card-nav a[href], .nav-tabs a[href], " +
                    ".nav-pills a[href], .options-list a[href], .video-options a[href], .server-list a[href], " +
                    ".player-tabs a[href], .parts a[href], .part-list a[href], .alternatifler a[href], " +
                    ".video-parts a[href], [role=tab][href]"
            )
            val maxOptionTabs = if (isPreScan) 3 else 8
            for (opt in optionLinks.take(maxOptionTabs)) {
                val optUrl = opt.attr("abs:href")
                if (optUrl.isBlank() || optUrl == episodeUrl || optUrl.startsWith("javascript:") || optUrl.startsWith("#")) continue
                try {
                    val optReq = buildGetRequest(optUrl, effectiveUa, cookie, referer = episodeUrl)
                    val optHtml = activeClient.executeCancellable(optReq).use { optResp ->
                        if (!optResp.isSuccessful) return@use ""
                        optResp.readBoundedString()
                    }
                    if (optHtml.isBlank()) continue
                    val optDoc = Jsoup.parse(optHtml, optUrl)

                    if (optUrl.contains("dizibox", ignoreCase = true)) {
                        val diziboxStream = extractDiziboxStream(optDoc, optUrl, effectiveUa, cookie)
                        if (diziboxStream != null) {
                            return@withContext Result.success(diziboxStream)
                        }
                    }

                    val optIframes = optDoc.select(
                        "div.after-player iframe, div.card-video > iframe, #video-area iframe, iframe.vpx, " +
                            "iframe[data-src], iframe[data-litespeed-src], iframe[src], iframe[data-url]"
                    )
                    for (iframe in optIframes) {
                        val rawSrc = iframe.attr("data-src")
                            .ifEmpty { iframe.attr("data-litespeed-src") }
                            .ifEmpty { iframe.attr("src") }
                            .ifEmpty { iframe.attr("data-url") }
                        if (rawSrc.isBlank() || rawSrc.startsWith("about:") || rawSrc.startsWith("javascript:") || rawSrc.contains("\${")) continue
                        val fullIframeUrl = buildAbsUrl(optUrl, rawSrc)
                        if (isLikelyPlayerIframeUrl(fullIframeUrl) && fullIframeUrl !in discoveredPlayerIframes) {
                            discoveredPlayerIframes.add(fullIframeUrl)
                        }
                        val resolvedStream = resolveVideoHost(fullIframeUrl, optUrl, effectiveUa, cookie)
                        if (resolvedStream != null) {
                            return@withContext Result.success(resolvedStream)
                        }
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }

            // 4. Scan data-url / data-src / data-video_url / data-iframe attributes on div, button, li, a elements
            val dataElements = doc.select("[data-video_url], [data-iframe], [data-url], [data-src], [data-video], [data-embed], [data-player]")
            for (el in dataElements) {
                if (el.tagName().equals("img", ignoreCase = true)) continue
                val dataVal = el.attr("data-video_url")
                    .ifEmpty { el.attr("data-iframe") }
                    .ifEmpty { el.attr("data-url") }
                    .ifEmpty { el.attr("data-src") }
                    .ifEmpty { el.attr("data-video") }
                    .ifEmpty { el.attr("data-embed") }
                    .ifEmpty { el.attr("data-player") }

                if (dataVal.isBlank() || dataVal.contains("\${")) continue
                val lowerVal = dataVal.lowercase()
                if (lowerVal.endsWith(".jpg") || lowerVal.endsWith(".jpeg") || lowerVal.endsWith(".png") ||
                    lowerVal.endsWith(".webp") || lowerVal.endsWith(".svg") || lowerVal.endsWith(".gif")
                ) continue

                if ((lowerVal.contains(".m3u8") || lowerVal.contains(".mp4") || lowerVal.contains("/m8/")) && !isTrapStreamUrl(dataVal)) {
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
                    if (isLikelyPlayerIframeUrl(fullUrl) && fullUrl !in discoveredPlayerIframes) {
                        discoveredPlayerIframes.add(fullUrl)
                    }
                    val resolvedStream = resolveVideoHost(fullUrl, episodeUrl, effectiveUa, cookie)
                    if (resolvedStream != null) return@withContext Result.success(resolvedStream)
                }
            }

            // 5. Regex search for direct .m3u8 or .mp4 inside page script tags (excluding ld+json trap URLs)
            val directStream = findDirectMediaUrl(stripLdJsonScripts(html))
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

            // 6. Generic auto-sniffer handoff: hand clean player iframe(s) directly to BackgroundStreamSniffer
            if (discoveredPlayerIframes.isNotEmpty()) {
                val primaryEmbed = discoveredPlayerIframes.first()
                val providerLabel = SiteDomainHelper.deriveSiteName(episodeUrl)
                val options = discoveredPlayerIframes.mapIndexed { idx, emb ->
                    val host = SiteDomainHelper.extractHostDisplay(emb)
                    StreamSourceOption(
                        id = "embed_${idx + 1}_${emb.hashCode()}",
                        label = "Kaynak ${idx + 1} • $host",
                        languageLabel = "Varsayılan",
                        embedUrl = emb,
                        referer = episodeUrl,
                        providerName = providerLabel
                    )
                }
                return@withContext Result.success(
                    ExtractedStream(
                        streamUrl = primaryEmbed,
                        headers = buildPlaybackHeaders(episodeUrl, effectiveUa, cookie),
                        referer = episodeUrl,
                        userAgent = effectiveUa,
                        isDirectStream = false,
                        fallbackEmbedUrls = discoveredPlayerIframes.drop(1),
                        sourceOptions = options,
                        activeSourceId = options.firstOrNull()?.id
                    )
                )
            }

            Result.failure(Exception("Bölüm sayfasından doğrudan oynatılabilir video adresi çıkarılamadı."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun isLikelyPlayerIframeUrl(url: String): Boolean {
        val lower = url.lowercase()
        if (!lower.startsWith("http")) return false
        val ignoredHosts = listOf(
            "youtube.com", "youtu.be", "youtube-nocookie.com",
            "facebook.com", "twitter.com", "instagram.com", "disqus.com",
            "doubleclick.net", "googlesyndication.com", "google.com/recaptcha",
            "googletagmanager.com", "yandex.ru/metrika", "criteo.com", "taboola.com"
        )
        return ignoredHosts.none { lower.contains(it) }
    }

    internal fun parseDiziboxSourceOptions(
        doc: Document,
        episodeUrl: String
    ): Pair<List<StreamSourceOption>, String?> {
        val options = mutableListOf<StreamSourceOption>()
        val seenUrls = linkedSetOf<String>()
        var activeId: String? = null
        val normalizedCurrent = episodeUrl.trimEnd('/')

        val selectOptions = doc.select("select.woca-linkpages-dd option, .video-toolbar select option")
        for ((index, opt) in selectOptions.withIndex()) {
            val rawUrl = opt.attr("value").trim()
                .ifBlank { opt.attr("href").trim() }
                .ifBlank { if (opt.hasAttr("selected")) episodeUrl else "" }
            if (rawUrl.isBlank() || rawUrl.startsWith("#")) continue
            val resolvedUrl = resolveUrl(episodeUrl, rawUrl)
            if (!resolvedUrl.startsWith("http")) continue
            val key = resolvedUrl.trimEnd('/').lowercase()
            if (!seenUrls.add(key)) continue

            val rawName = opt.text().trim().ifBlank { "Kaynak ${index + 1}" }
            val lowerName = rawName.replace('İ', 'i').replace('I', 'ı').lowercase(java.util.Locale.ROOT)
            val (langLabel, displayLabel) = when {
                lowerName.contains("ingilizce") || lowerName.contains("english") -> {
                    val label = if (lowerName == "ingilizce" || lowerName == "english") {
                        "Orijinal (İngilizce)"
                    } else {
                        "Orijinal (İngilizce) • $rawName"
                    }
                    "Orijinal (İngilizce)" to label
                }
                lowerName.contains("dublaj") ->
                    "Türkçe (Dublaj)" to "Türkçe (Dublaj) • $rawName"
                else ->
                    "Türkçe Altyazılı" to "Türkçe Altyazılı • $rawName"
            }
            val optId = "dizibox_${index + 1}_${key.hashCode()}"
            if (opt.hasAttr("selected") || resolvedUrl.trimEnd('/').equals(normalizedCurrent, ignoreCase = true)) {
                activeId = optId
            }
            options.add(
                StreamSourceOption(
                    id = optId,
                    label = displayLabel,
                    languageLabel = langLabel,
                    embedUrl = resolvedUrl,
                    referer = episodeUrl,
                    providerName = "Dizibox",
                    isEpisodePage = true
                )
            )
        }

        if (options.isEmpty()) {
            val defaultId = "dizibox_default_${normalizedCurrent.lowercase().hashCode()}"
            activeId = defaultId
            options.add(
                StreamSourceOption(
                    id = defaultId,
                    label = "Türkçe Altyazılı • DBX Pro",
                    languageLabel = "Türkçe Altyazılı",
                    embedUrl = episodeUrl,
                    referer = episodeUrl,
                    providerName = "Dizibox",
                    isEpisodePage = true
                )
            )
        } else if (activeId == null) {
            activeId = options.first().id
        }

        return options to activeId
    }

    private fun extractDiziboxStream(
        doc: Document,
        episodeUrl: String,
        ua: String,
        cookie: String?
    ): ExtractedStream? {
        val (diziboxOptions, activeSourceId) = parseDiziboxSourceOptions(doc, episodeUrl)
        val candidateIframes = doc.select("#video-area iframe[src], #video-area iframe[data-src], iframe[src*=king.php], iframe[data-src*=king.php]")
        for (iframe in candidateIframes) {
            val rawSrc = iframe.attr("src").ifBlank { iframe.attr("data-src") }
            if (rawSrc.isBlank()) continue
            val playerUrl = buildAbsUrl(episodeUrl, rawSrc)
            if (!playerUrl.contains("king.php", ignoreCase = true)) {
                val resolved = resolveVideoHost(playerUrl, episodeUrl, ua, cookie)
                if (resolved != null) {
                    return resolved.copy(
                        sourceOptions = diziboxOptions,
                        activeSourceId = activeSourceId
                    )
                }
                return ExtractedStream(
                    streamUrl = playerUrl,
                    headers = buildPlaybackHeaders(episodeUrl, ua, if (sameRegistrableHost(playerUrl, episodeUrl)) cookie else null),
                    referer = episodeUrl,
                    userAgent = ua,
                    isDirectStream = false,
                    sourceOptions = diziboxOptions,
                    activeSourceId = activeSourceId
                )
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
                val innerSrc = kingDoc.selectFirst("#Player iframe[src], #Player iframe[data-src], iframe[src*=/embed/], iframe[data-src*=/embed/], iframe[src]")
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
                            userAgent = ua,
                            sourceOptions = diziboxOptions,
                            activeSourceId = activeSourceId
                        )
                    }
                }

                val fallback = resolveVideoHost(embedUrl, kingUrl, ua, cookie)
                if (fallback != null) {
                    return fallback.copy(
                        sourceOptions = diziboxOptions,
                        activeSourceId = activeSourceId
                    )
                }

                // Let BackgroundStreamSniffer handle non-sheila embeds (Moly+, Odnok, etc.) invisibly
                return ExtractedStream(
                    streamUrl = embedUrl,
                    headers = buildPlaybackHeaders(kingUrl, ua, null),
                    referer = kingUrl,
                    userAgent = ua,
                    isDirectStream = false,
                    sourceOptions = diziboxOptions,
                    activeSourceId = activeSourceId
                )
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
        return null
    }

    /**
     * FilmMakinesi dedicated stream extractor:
     * - Primary iframe: `div.after-player iframe[data-src|src]` (CloseLoad / Rapid)
     * - Extra parts/dublaj tabs: `div.video-parts a[data-video_url]`
     */
    private fun extractFilmMakinesiStream(
        doc: Document,
        episodeUrl: String,
        ua: String,
        cookie: String?
    ): ExtractedStream? {
        val pageOriginReferer = originOf(episodeUrl)?.plus("/") ?: episodeUrl
        val embedEntries = mutableListOf<Pair<String, String>>() // (label, embedUrl)
        val seenUrls = linkedSetOf<String>()

        fun addEmbed(label: String, rawUrl: String?) {
            val cleaned = rawUrl?.trim().orEmpty()
            if (cleaned.isBlank() || cleaned.startsWith("about:") || cleaned.startsWith("javascript:")) return
            val abs = buildAbsUrl(episodeUrl, cleaned)
            if (!isLikelyPlayerIframeUrl(abs)) return
            if (seenUrls.add(abs.lowercase())) {
                embedEntries.add(label to abs)
            }
        }

        val mainIframe = doc.selectFirst("div.after-player iframe")
        if (mainIframe != null) {
            val rawMain = mainIframe.attr("data-src").ifBlank { mainIframe.attr("src") }
            val hostLabel = SiteDomainHelper.extractHostDisplay(buildAbsUrl(episodeUrl, rawMain))
            addEmbed("Ana Kaynak • $hostLabel", rawMain)
        }

        for ((idx, part) in doc.select("div.video-parts a[data-video_url], div.video-parts a[data-src]").withIndex()) {
            val rawUrl = part.attr("data-video_url").ifBlank { part.attr("data-src") }
            val text = part.text().trim().ifBlank { "Alternatif ${idx + 1}" }
            addEmbed(text, rawUrl)
        }

        if (embedEntries.isEmpty()) return null

        val sourceOptions = embedEntries.mapIndexed { idx, (label, embUrl) ->
            val lower = label.lowercase()
            val langLabel = when {
                lower.contains("dublaj") -> "Türkçe Dublaj"
                lower.contains("altyaz") -> "Türkçe Altyazılı"
                else -> "FilmMakinesi"
            }
            StreamSourceOption(
                id = "fm_${idx + 1}_${embUrl.hashCode()}",
                label = label,
                languageLabel = langLabel,
                embedUrl = embUrl,
                referer = pageOriginReferer,
                providerName = "FilmMakinesi"
            )
        }

        for ((idx, entry) in embedEntries.withIndex()) {
            val (_, embUrl) = entry
            val resolved = resolveVideoHost(embUrl, pageOriginReferer, ua, cookie)
            if (resolved != null) {
                return resolved.copy(
                    sourceOptions = sourceOptions,
                    activeSourceId = sourceOptions.getOrNull(idx)?.id ?: sourceOptions.firstOrNull()?.id
                )
            }
        }

        // Static decode failed -> hand all discovered FilmMakinesi player embeds to BackgroundStreamSniffer with proper Referer
        return ExtractedStream(
            streamUrl = embedEntries.first().second,
            headers = buildPlaybackHeaders(pageOriginReferer, ua, null),
            referer = pageOriginReferer,
            userAgent = ua,
            isDirectStream = false,
            fallbackEmbedUrls = embedEntries.drop(1).map { it.second },
            sourceOptions = sourceOptions,
            activeSourceId = sourceOptions.firstOrNull()?.id
        )
    }

    /**
     * FullHDFilmizlesene (`var scx = {...}`) embed extractor:
     * Decodes ROT13 + Base64 tokens in `scx.<key>.sx.t` into RapidVid / VidMoxy / Trstx / TurboImgz embeds.
     */
    internal fun decodeScxEmbedUrls(html: String): List<Pair<String, String>> {
        val scxJson = Regex("""(?:var\s+)?scx\s*=\s*(\{[\s\S]*?\})\s*;""").find(html)?.groupValues?.getOrNull(1)
            ?: return emptyList()
        val root = runCatching { JsonParser.parseString(scxJson).asJsonObject }.getOrNull() ?: return emptyList()
        val keyOrder = listOf("atom", "advid", "advidprox", "proton", "fast", "fastly", "tr", "en")
        val results = mutableListOf<Pair<String, String>>()
        val seen = linkedSetOf<String>()

        fun decodeToken(rawToken: String): String? {
            val rotated = rot13String(rawToken.trim())
            val bytes = base64DecodeBytes(rotated) ?: return null
            val decoded = String(bytes, Charsets.UTF_8).trim()
            return decoded.takeIf { it.startsWith("http://") || it.startsWith("https://") || it.startsWith("//") }
                ?.let { if (it.startsWith("//")) "https:$it" else it }
        }

        fun formatKeyLabel(key: String, subKey: String? = null): String {
            val base = when (key.lowercase()) {
                "atom" -> "Atom (RapidVid)"
                "advid", "advidprox" -> "VidMoxy"
                "proton" -> "Proton"
                "fast", "fastly" -> "Fast"
                "tr" -> "Türkçe Dublaj"
                "en" -> "Türkçe Altyazılı"
                else -> key.replaceFirstChar { it.uppercase() }
            }
            return if (!subKey.isNullOrBlank() && !subKey.equals(key, ignoreCase = true)) {
                "$base • ${subKey.uppercase()}"
            } else {
                base
            }
        }

        val keysToScan = (keyOrder + root.keySet()).distinct()
        for (key in keysToScan) {
            val entry = root.get(key)?.takeIf { it.isJsonObject }?.asJsonObject ?: continue
            val sx = entry.get("sx")?.takeIf { it.isJsonObject }?.asJsonObject ?: continue
            val tElem = sx.get("t") ?: continue
            when {
                tElem.isJsonArray -> {
                    for (item in tElem.asJsonArray) {
                        if (!item.isJsonPrimitive) continue
                        val url = decodeToken(item.asString) ?: continue
                        if (seen.add(url.lowercase())) {
                            results.add(formatKeyLabel(key) to url)
                        }
                    }
                }
                tElem.isJsonObject -> {
                    for ((subKey, subVal) in tElem.asJsonObject.entrySet()) {
                        when {
                            subVal.isJsonPrimitive -> {
                                val url = decodeToken(subVal.asString) ?: continue
                                if (seen.add(url.lowercase())) {
                                    results.add(formatKeyLabel(key, subKey) to url)
                                }
                            }
                            subVal.isJsonArray -> {
                                for (item in subVal.asJsonArray) {
                                    if (!item.isJsonPrimitive) continue
                                    val url = decodeToken(item.asString) ?: continue
                                    if (seen.add(url.lowercase())) {
                                        results.add(formatKeyLabel(key, subKey) to url)
                                    }
                                }
                            }
                        }
                    }
                }
                tElem.isJsonPrimitive -> {
                    val url = decodeToken(tElem.asString) ?: continue
                    if (seen.add(url.lowercase())) {
                        results.add(formatKeyLabel(key) to url)
                    }
                }
            }
        }
        return results
    }

    private fun extractScxStream(
        doc: Document,
        html: String,
        episodeUrl: String,
        ua: String,
        cookie: String?
    ): ExtractedStream? {
        val embeds = decodeScxEmbedUrls(html)
        if (embeds.isEmpty()) return null
        val pageOriginReferer = originOf(episodeUrl)?.plus("/") ?: episodeUrl
        val providerLabel = SiteDomainHelper.deriveSiteName(episodeUrl)

        val sourceOptions = embeds.mapIndexed { idx, (label, embUrl) ->
            val lower = label.lowercase()
            val langLabel = when {
                lower.contains("dublaj") -> "Türkçe Dublaj"
                lower.contains("altyaz") -> "Türkçe Altyazılı"
                else -> "Çift Dil / Altyazılı"
            }
            StreamSourceOption(
                id = "scx_${idx + 1}_${embUrl.hashCode()}",
                label = label,
                languageLabel = langLabel,
                embedUrl = embUrl,
                referer = pageOriginReferer,
                providerName = providerLabel
            )
        }

        for ((idx, entry) in embeds.withIndex()) {
            val (_, embUrl) = entry
            val resolved = resolveVideoHost(embUrl, pageOriginReferer, ua, cookie)
            if (resolved != null) {
                return resolved.copy(
                    sourceOptions = sourceOptions,
                    activeSourceId = sourceOptions.getOrNull(idx)?.id ?: sourceOptions.firstOrNull()?.id
                )
            }
        }

        return ExtractedStream(
            streamUrl = embeds.first().second,
            headers = buildPlaybackHeaders(pageOriginReferer, ua, null),
            referer = pageOriginReferer,
            userAgent = ua,
            isDirectStream = false,
            fallbackEmbedUrls = embeds.drop(1).map { it.second },
            sourceOptions = sourceOptions,
            activeSourceId = sourceOptions.firstOrNull()?.id
        )
    }

    internal fun parseRestV1VideoSources(jsonBody: String): List<Pair<String, String>> {
        val out = mutableListOf<Pair<String, String>>()
        try {
            val root = JsonParser.parseString(jsonBody)
            if (!root.isJsonObject) return emptyList()
            val data = root.asJsonObject.get("data")?.takeIf { it.isJsonObject }?.asJsonObject
                ?: root.asJsonObject
            val arr = data.get("video_sources")?.takeIf { it.isJsonArray }?.asJsonArray
                ?: data.get("sources")?.takeIf { it.isJsonArray }?.asJsonArray
                ?: data.get("embeds")?.takeIf { it.isJsonArray }?.asJsonArray
                ?: return emptyList()

            for (el in arr) {
                if (!el.isJsonObject) continue
                val obj = el.asJsonObject
                val isActive = obj.get("is_active")?.takeIf { !it.isJsonNull && it.isJsonPrimitive }?.asBoolean ?: true
                if (!isActive) continue
                val embedUrl = obj.get("embed_url")?.takeIf { !it.isJsonNull && it.isJsonPrimitive }?.asString?.trim().orEmpty()
                    .ifBlank { obj.get("url")?.takeIf { !it.isJsonNull && it.isJsonPrimitive }?.asString?.trim().orEmpty() }
                if (!embedUrl.startsWith("http")) continue
                val langRaw = obj.get("language_type")?.takeIf { !it.isJsonNull && it.isJsonPrimitive }?.asString?.trim().orEmpty()
                    .ifBlank { obj.get("language")?.takeIf { !it.isJsonNull && it.isJsonPrimitive }?.asString?.trim().orEmpty() }
                val langLabel = when {
                    langRaw.contains("dublaj", ignoreCase = true) -> "Türkçe Dublaj"
                    langRaw.contains("altyaz", ignoreCase = true) || langRaw.contains("sub", ignoreCase = true) -> "Türkçe Altyazılı"
                    langRaw.contains("dual", ignoreCase = true) || langRaw.contains("çift", ignoreCase = true) -> "Çift Dil"
                    langRaw.isNotBlank() -> langRaw
                    else -> "Varsayılan"
                }
                out.add(embedUrl to langLabel)
            }
        } catch (_: Exception) {
            // Ignore malformed JSON
        }
        return out
    }

    /**
     * Discovers Pilavyer auto-mount player targets inside static or `<template data-tbx-defer>` HTML:
     * `<div data-pv="SLUG">` (or `PV.mount('SLUG', ...)`) paired with `<script src="BASE/(assets/js/core|e/c).js">`.
     * Returns `(embedUrl, playerBaseUrl)` pairs.
     */
    internal fun parsePilavyerEmbedTargets(html: String): List<Pair<String, String>> {
        if (!html.contains("data-pv", ignoreCase = true) && !html.contains("PV.mount", ignoreCase = true)) {
            return emptyList()
        }
        val baseRegex = Regex(
            """(https?://[^"'\s<>]+?)/(?:assets/js/core|e/c)\.js(?:[?#][^"'\s<>]*)?""",
            RegexOption.IGNORE_CASE
        )
        val playerBase = baseRegex.find(html)?.groupValues?.getOrNull(1)?.trimEnd('/') ?: return emptyList()
        val slugs = linkedSetOf<String>()

        Regex("""data-pv\s*=\s*["']([A-Za-z0-9_-]{6,})["']""", RegexOption.IGNORE_CASE)
            .findAll(html)
            .forEach { m -> slugs.add(m.groupValues[1]) }

        Regex("""PV\.mount\s*\(\s*["']([A-Za-z0-9_-]{6,})["']""")
            .findAll(html)
            .forEach { m -> slugs.add(m.groupValues[1]) }

        return slugs.map { slug ->
            val encoded = URLEncoder.encode(slug, "UTF-8")
            "$playerBase/assets/js/s.php?s=$encoded" to playerBase
        }
    }

    /**
     * Parses `window.__PLAYER__ = { "stream": "...", "subs": [...], "audios": [...] };`
     * returned by Pilavyer's `/assets/js/s.php?s=SLUG` embed page.
     */
    internal fun parsePilavyerPlayerJson(
        embedHtml: String,
        playerBaseUrl: String,
        ua: String
    ): ExtractedStream? {
        val markerIdx = embedHtml.indexOf("window.__PLAYER__")
        if (markerIdx < 0) return null
        val jsonStart = embedHtml.indexOf('{', markerIdx)
        if (jsonStart < 0) return null

        // Extract balanced JSON object (handling string literals cleanly)
        var depth = 0
        var inString = false
        var escaped = false
        var jsonEnd = -1
        for (i in jsonStart until embedHtml.length) {
            val ch = embedHtml[i]
            if (inString) {
                if (escaped) {
                    escaped = false
                } else if (ch == '\\') {
                    escaped = true
                } else if (ch == '"') {
                    inString = false
                }
            } else {
                when (ch) {
                    '"' -> inString = true
                    '{' -> depth++
                    '}' -> {
                        depth--
                        if (depth == 0) {
                            jsonEnd = i
                            break
                        }
                    }
                }
            }
        }
        if (jsonEnd <= jsonStart) return null

        return try {
            val jsonStr = embedHtml.substring(jsonStart, jsonEnd + 1)
            val root = JsonParser.parseString(jsonStr).asJsonObject
            val streamUrl = root.get("stream")?.takeIf { it.isJsonPrimitive }?.asString?.trim().orEmpty()
            if (!streamUrl.startsWith("http", ignoreCase = true)) return null

            val origin = originOf(playerBaseUrl)?.trimEnd('/') ?: originOf(streamUrl)?.trimEnd('/').orEmpty()
            val referer = if (origin.isNotBlank()) "$origin/" else playerBaseUrl

            val subtitles = mutableListOf<SubtitleTrack>()
            val subsArr = root.get("subs")?.takeIf { it.isJsonArray }?.asJsonArray
            subsArr?.forEach { el ->
                if (!el.isJsonObject) return@forEach
                val subObj = el.asJsonObject
                val src = subObj.get("src")?.takeIf { it.isJsonPrimitive }?.asString?.trim().orEmpty()
                if (!src.startsWith("http", ignoreCase = true)) return@forEach
                val lang = subObj.get("lang")?.takeIf { it.isJsonPrimitive }?.asString?.trim()
                    .orEmpty().ifBlank { "tr" }
                val rawLabel = subObj.get("label")?.takeIf { it.isJsonPrimitive }?.asString?.trim().orEmpty()
                val label = when {
                    rawLabel.equals("Turkish", ignoreCase = true) || lang.equals("tr", ignoreCase = true) -> "Türkçe"
                    rawLabel.equals("English", ignoreCase = true) || lang.equals("en", ignoreCase = true) -> "İngilizce"
                    rawLabel.isNotBlank() -> rawLabel
                    else -> lang.uppercase()
                }
                subtitles.add(
                    SubtitleTrack(
                        url = src,
                        label = label,
                        language = lang,
                        mimeType = "text/vtt"
                    )
                )
            }

            val audioHints = mutableListOf<String>()
            val audiosArr = root.get("audios")?.takeIf { it.isJsonArray }?.asJsonArray
            audiosArr?.forEach { el ->
                if (!el.isJsonObject) return@forEach
                val audObj = el.asJsonObject
                val label = audObj.get("label")?.takeIf { it.isJsonPrimitive }?.asString?.trim().orEmpty()
                val lang = audObj.get("lang")?.takeIf { it.isJsonPrimitive }?.asString?.trim().orEmpty()
                val hint = when {
                    label.equals("Turkish", ignoreCase = true) || lang.equals("tr", ignoreCase = true) -> "Türkçe"
                    label.equals("English", ignoreCase = true) || lang.equals("en", ignoreCase = true) -> "İngilizce"
                    label.isNotBlank() -> label
                    else -> lang
                }
                if (hint.isNotBlank()) audioHints.add(hint)
            }

            val headers = buildMap {
                put("User-Agent", ua)
                put("Referer", referer)
                if (origin.isNotBlank()) put("Origin", origin)
            }

            ExtractedStream(
                streamUrl = streamUrl,
                headers = headers,
                referer = referer,
                userAgent = ua,
                isDirectStream = true,
                subtitles = subtitles,
                audioTrackHints = audioHints
            )
        } catch (_: Exception) {
            null
        }
    }

    private suspend fun extractPilavyerStream(
        html: String,
        episodeUrl: String,
        ua: String
    ): ExtractedStream? {
        val targets = parsePilavyerEmbedTargets(html)
        if (targets.isEmpty()) return null

        val parentOrigin = originOf(episodeUrl)?.trimEnd('/')?.plus("/") ?: episodeUrl
        val pilavyerClient = client.newBuilder()
            .connectTimeout(5, TimeUnit.SECONDS)
            .readTimeout(8, TimeUnit.SECONDS)
            .build()

        for ((embedUrl, playerBase) in targets) {
            try {
                val req = Request.Builder()
                    .url(embedUrl)
                    .header("User-Agent", ua)
                    .header("Referer", parentOrigin)
                    .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
                    .header("Accept-Language", "tr-TR,tr;q=0.9,en-US;q=0.8")
                    .build()
                val embedHtml = pilavyerClient.executeCancellable(req).use { resp ->
                    if (resp.isSuccessful) resp.body?.string().orEmpty() else ""
                }
                if (embedHtml.isNotBlank()) {
                    parsePilavyerPlayerJson(embedHtml, playerBase, ua)?.let { return it }
                }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (_: Exception) {
                // Try next target if any
            }
        }
        return null
    }

    private suspend fun extractRestApiOrOgVideoStream(
        doc: Document,
        html: String,
        episodeUrl: String,
        ua: String,
        cookie: String?
    ): ExtractedStream? {
        val candidates = mutableListOf<Pair<String, String>>()
        val seenUrls = linkedSetOf<String>()

        fun addCandidate(rawUrl: String, langLabel: String) {
            val abs = buildAbsUrl(episodeUrl, rawUrl.trim())
            if (abs.startsWith("http") && isLikelyPlayerIframeUrl(abs) && seenUrls.add(abs)) {
                candidates.add(abs to langLabel)
            }
        }

        // 1. Next.js / Laravel REST v1 episode or movie endpoint (/api/v1/episodes/{slug}, /api/v1/movies/{slug})
        val parsedEpisodeUrl = episodeUrl.toHttpUrlOrNull()
        val path = parsedEpisodeUrl?.encodedPath.orEmpty()
        val episodeOrigin = originOf(episodeUrl)?.trimEnd('/')
        val apiEndpoint = when {
            episodeOrigin.isNullOrBlank() -> null
            path.startsWith("/bolumler/", ignoreCase = true) -> {
                val slug = path.removePrefix("/bolumler/").trim('/').substringBefore('/')
                if (slug.isNotBlank()) "$episodeOrigin/api/v1/episodes/$slug" else null
            }
            path.startsWith("/filmler/", ignoreCase = true) -> {
                val slug = path.removePrefix("/filmler/").trim('/').substringBefore('/')
                if (slug.isNotBlank()) "$episodeOrigin/api/v1/movies/$slug" else null
            }
            else -> null
        }

        if (apiEndpoint != null && (html.contains("/_next/", ignoreCase = true) || doc.selectFirst("iframe") == null)) {
            try {
                val apiClient = client.newBuilder()
                    .connectTimeout(4, TimeUnit.SECONDS)
                    .readTimeout(6, TimeUnit.SECONDS)
                    .build()
                val req = Request.Builder()
                    .url(apiEndpoint)
                    .header("User-Agent", ua)
                    .header("Accept", "application/json")
                    .header("Referer", episodeUrl)
                    .apply { if (!cookie.isNullOrBlank()) header("Cookie", cookie) }
                    .build()
                val body = apiClient.executeCancellable(req).use { resp ->
                    if (resp.isSuccessful) resp.body?.string().orEmpty() else ""
                }
                if (body.isNotBlank()) {
                    for ((embedUrl, langLabel) in parseRestV1VideoSources(body)) {
                        addCandidate(embedUrl, langLabel)
                    }
                }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (_: Exception) {
                // Fall back to OpenGraph og:video meta tags
            }
        }

        // 2. OpenGraph / Twitter player meta tags (common in Next.js SSR pages without inline <iframe>)
        for (meta in doc.select("meta[property=og:video], meta[property=og:video:secure_url], meta[name=twitter:player]")) {
            val content = meta.attr("content").trim()
            if (content.isNotBlank()) {
                addCandidate(content, "Varsayılan")
            }
        }

        if (candidates.isEmpty()) return null

        val providerLabel = SiteDomainHelper.deriveSiteName(episodeUrl)
        val sourceOptions = candidates.mapIndexed { idx, (emb, langLabel) ->
            val host = SiteDomainHelper.extractHostDisplay(emb)
            val label = if (langLabel != "Varsayılan") "$langLabel • $host" else "Kaynak ${idx + 1} • $host"
            StreamSourceOption(
                id = "rest_${idx + 1}_${emb.hashCode()}",
                label = label,
                languageLabel = langLabel,
                embedUrl = emb,
                referer = episodeUrl,
                providerName = providerLabel
            )
        }

        for ((index, candidate) in candidates.withIndex()) {
            val embedUrl = candidate.first
            val resolved = resolveVideoHost(embedUrl, episodeUrl, ua, cookie)
            if (resolved != null) {
                val remaining = candidates.map { it.first }.filterNot { it == embedUrl }
                return resolved.copy(
                    fallbackEmbedUrls = (resolved.fallbackEmbedUrls + remaining).distinct(),
                    sourceOptions = sourceOptions,
                    activeSourceId = sourceOptions.getOrNull(index)?.id
                )
            }
        }

        val primaryEmbed = candidates.first().first
        return ExtractedStream(
            streamUrl = primaryEmbed,
            headers = buildPlaybackHeaders(episodeUrl, ua, cookie),
            referer = episodeUrl,
            userAgent = ua,
            isDirectStream = false,
            fallbackEmbedUrls = candidates.drop(1).map { it.first },
            sourceOptions = sourceOptions,
            activeSourceId = sourceOptions.firstOrNull()?.id
        )
    }

    internal fun parseVideoPlaysTokenResponse(
        jsonBody: String,
        playerOrigin: String,
        videoId: String
    ): String? {
        return try {
            val root = JsonParser.parseString(jsonBody)
            if (!root.isJsonObject) return null
            val obj = root.asJsonObject
            val playlistUrl = obj.get("playlist_url")
                ?.takeIf { !it.isJsonNull && it.isJsonPrimitive }
                ?.asString?.trim().orEmpty()
            if (playlistUrl.startsWith("http")) return playlistUrl
            val token = obj.get("token")
                ?.takeIf { !it.isJsonNull && it.isJsonPrimitive }
                ?.asString?.trim().orEmpty()
            if (token.isNotBlank()) {
                val base = obj.get("storage_base_url")
                    ?.takeIf { !it.isJsonNull && it.isJsonPrimitive }
                    ?.asString?.trim()?.trimEnd('/').orEmpty()
                    .ifBlank { playerOrigin.trimEnd('/') }
                "$base/api/videos/$videoId/master.m3u8?token=${URLEncoder.encode(token, "UTF-8")}"
            } else {
                null
            }
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Direct resolver for self-hosted VideoPlays HLS players (`https://videoplays.cfd/player.html?video=37`,
     * `videoplay.vip`, etc.) that expose `/api/videos/{id}/token` returning a signed `master.m3u8` URL.
     */
    private fun resolveVideoPlaysEmbed(
        embedUrl: String,
        parentReferer: String,
        ua: String
    ): ExtractedStream? {
        val match = Regex("""(?i)^(https?://[^/]+)(?:/[^?#]*)?/player\.html\?[^#]*\bvideo=(\d+)""")
            .find(embedUrl) ?: return null
        val playerOrigin = match.groupValues[1].trimEnd('/')
        val videoId = match.groupValues[2]

        val refOrigin = originOf(parentReferer)?.trimEnd('/')?.takeIf { it.isNotBlank() }
            ?.let { "$it/" } ?: "$playerOrigin/"
        val encodedRef = URLEncoder.encode(refOrigin, "UTF-8")
        val tokenUrl = "$playerOrigin/api/videos/$videoId/token?embed_referrer=$encodedRef"

        val apiClient = client.newBuilder()
            .connectTimeout(5, TimeUnit.SECONDS)
            .readTimeout(8, TimeUnit.SECONDS)
            .build()

        val tokenReq = Request.Builder()
            .url(tokenUrl)
            .header("User-Agent", ua)
            .header("Accept", "application/json")
            .header("Referer", embedUrl)
            .build()

        val tokenBody = apiClient.newCall(tokenReq).execute().use { resp ->
            if (!resp.isSuccessful) return null
            resp.body?.string().orEmpty()
        }
        val playlistUrl = parseVideoPlaysTokenResponse(tokenBody, playerOrigin, videoId) ?: return null

        // Best-effort subtitle lookup from /api/videos/{id}
        val subtitles = mutableListOf<SubtitleTrack>()
        try {
            val infoReq = Request.Builder()
                .url("$playerOrigin/api/videos/$videoId")
                .header("User-Agent", ua)
                .header("Accept", "application/json")
                .header("Referer", embedUrl)
                .build()
            val infoBody = apiClient.newCall(infoReq).execute().use { resp ->
                if (resp.isSuccessful) resp.body?.string().orEmpty() else ""
            }
            if (infoBody.isNotBlank()) {
                val root = JsonParser.parseString(infoBody)
                val subsArr = root.takeIf { it.isJsonObject }?.asJsonObject
                    ?.get("subtitles")?.takeIf { it.isJsonArray }?.asJsonArray
                if (subsArr != null) {
                    for ((idx, el) in subsArr.withIndex()) {
                        if (!el.isJsonObject) continue
                        val subObj = el.asJsonObject
                        val rawSubUrl = subObj.get("url")?.takeIf { !it.isJsonNull && it.isJsonPrimitive }?.asString?.trim().orEmpty()
                            .ifBlank { subObj.get("file")?.takeIf { !it.isJsonNull && it.isJsonPrimitive }?.asString?.trim().orEmpty() }
                            .ifBlank { subObj.get("src")?.takeIf { !it.isJsonNull && it.isJsonPrimitive }?.asString?.trim().orEmpty() }
                        if (rawSubUrl.isBlank()) continue
                        val absSubUrl = resolveUrl(playerOrigin, rawSubUrl)
                        val label = subObj.get("label")?.takeIf { !it.isJsonNull && it.isJsonPrimitive }?.asString?.trim().orEmpty()
                            .ifBlank { subObj.get("language")?.takeIf { !it.isJsonNull && it.isJsonPrimitive }?.asString?.trim().orEmpty() }
                            .ifBlank { "Altyazı ${idx + 1}" }
                        val lang = when {
                            label.contains("türk", ignoreCase = true) || label.equals("tr", ignoreCase = true) || label.equals("tur", ignoreCase = true) -> "tr"
                            label.contains("ingiliz", ignoreCase = true) || label.contains("english", ignoreCase = true) || label.equals("en", ignoreCase = true) -> "en"
                            else -> "tr"
                        }
                        subtitles.add(SubtitleTrack(url = absSubUrl, label = label, language = lang))
                    }
                }
            }
        } catch (_: Exception) {
            // Subtitles are optional
        }

        val playerReferer = "$playerOrigin/"
        return ExtractedStream(
            streamUrl = playlistUrl,
            headers = mapOf(
                "Referer" to playerReferer,
                "Origin" to playerOrigin,
                "User-Agent" to ua
            ),
            referer = playerReferer,
            userAgent = ua,
            subtitles = subtitles
        )
    }

    /**
     * Dedicated resolver for major video hosts:
     * CloseLoad / FilmMakinesi Rapid (2026 Split-Cipher), RapidVid / VidMoxy / Trstx (`av()`),
     * Vidrame (`(function(d,k){...})`), Rapidrame / HdFilmCehennemi, Sibnet, Vidmoly, OK.ru, and generic packed embeds.
     */
    private fun resolveVideoHost(
        embedUrl: String,
        parentReferer: String,
        ua: String,
        cookie: String?
    ): ExtractedStream? {
        try {
            val sameHostCookie = if (sameRegistrableHost(embedUrl, parentReferer)) cookie else null
            // Avoid leaking an Android/Mobile WebView UA from a parent site's Cloudflare session
            // to third-party embed hosts, which can cap playlist quality at 720p for mobile UAs.
            val hostUa = if (
                sameHostCookie == null &&
                (ua.contains("Mobile", ignoreCase = true) ||
                    ua.contains("; wv)", ignoreCase = true) ||
                    ua.contains("Android", ignoreCase = true))
            ) {
                DEFAULT_USER_AGENT
            } else {
                ua
            }
            val lowerEmbed = embedUrl.lowercase()

            // Self-hosted VideoPlays HLS player (player.html?video={id} -> /api/videos/{id}/token -> master.m3u8)
            resolveVideoPlaysEmbed(embedUrl, parentReferer, hostUa)?.let { return it }

            // Pilavyer embed iframe (/assets/js/s.php?s=... -> window.__PLAYER__)
            if (lowerEmbed.contains("/assets/js/s.php") || lowerEmbed.contains("pilavyer")) {
                val parentOrigin = originOf(parentReferer)?.trimEnd('/')?.plus("/") ?: parentReferer
                val req = buildGetRequest(embedUrl, hostUa, null, referer = parentOrigin)
                val embedHtml = client.newCall(req).execute().use { resp ->
                    if (resp.isSuccessful) resp.body?.string().orEmpty() else ""
                }
                if (embedHtml.isNotBlank()) {
                    val playerBase = originOf(embedUrl)?.trimEnd('/') ?: embedUrl
                    parsePilavyerPlayerJson(embedHtml, playerBase, hostUa)?.let { return it }
                }
            }

            // Sibnet Direct Resolver
            if (lowerEmbed.contains("sibnet.ru")) {
                val req = buildGetRequest(embedUrl, hostUa, null, referer = "https://video.sibnet.ru/")
                val html = client.newCall(req).execute().use { it.body?.string() ?: "" }
                val pattern = Pattern.compile("""/v/[^\s"'<>]+\.mp4""")
                val matcher = pattern.matcher(html)
                if (matcher.find()) {
                    return ExtractedStream(
                        streamUrl = "https://video.sibnet.ru" + matcher.group(0),
                        headers = mapOf("Referer" to "https://video.sibnet.ru/", "User-Agent" to hostUa),
                        referer = "https://video.sibnet.ru/",
                        userAgent = hostUa
                    )
                }
            }

            // Vidmoly Direct Resolver (pick master/highest quality among all file entries)
            if (lowerEmbed.contains("vidmoly")) {
                val req = buildGetRequest(embedUrl, hostUa, null, referer = "https://vidmoly.me/")
                val html = client.newCall(req).execute().use { it.body?.string() ?: "" }
                val bestVidmoly = findDirectMediaUrl(html)
                if (!bestVidmoly.isNullOrBlank()) {
                    return ExtractedStream(
                        streamUrl = bestVidmoly,
                        headers = mapOf("Referer" to embedUrl, "User-Agent" to hostUa),
                        referer = embedUrl,
                        userAgent = hostUa
                    )
                }
            }

            // OK.ru Direct Resolver (prefer HLS manifest or highest resolution variant: full 1080p > hd 720p > sd 480p)
            if (lowerEmbed.contains("ok.ru") || lowerEmbed.contains("odnoklassniki")) {
                val req = buildGetRequest(embedUrl, hostUa, null, referer = parentReferer)
                val html = client.newCall(req).execute().use { it.body?.string() ?: "" }
                val unescaped = html
                    .replace("&quot;", "\"")
                    .replace("\\u0026", "&")
                    .replace("\\/", "/")
                val okCandidates = mutableListOf<Pair<String, String>>()
                Regex("""(?:hlsManifestUrl|ondemandHls)\s*"\s*:\s*"(https?://[^"]+)""", RegexOption.IGNORE_CASE)
                    .findAll(unescaped)
                    .forEach { m ->
                        val u = m.groupValues[1]
                        if (!isTrapStreamUrl(u)) okCandidates.add(u to "master")
                    }
                Regex("""\{\s*"name"\s*:\s*"([^"]+)"[^{}]*?"url"\s*:\s*"(https?://[^"]+)"""", RegexOption.IGNORE_CASE)
                    .findAll(unescaped)
                    .forEach { m ->
                        val name = m.groupValues[1]
                        val u = m.groupValues[2]
                        if (!isTrapStreamUrl(u)) okCandidates.add(u to name)
                    }
                val bestOk = pickBestMediaUrl(okCandidates) ?: findDirectMediaUrl(unescaped)
                if (!bestOk.isNullOrBlank()) {
                    return ExtractedStream(
                        streamUrl = bestOk,
                        headers = mapOf("Referer" to embedUrl, "User-Agent" to hostUa),
                        referer = embedUrl,
                        userAgent = hostUa
                    )
                }
            }

            // Unified HTTP fetch & multi-algorithm embed HTML decoder (CloseLoad, RapidVid, VidMoxy, Vidrame, Rapidrame, generic)
            val req = buildGetRequest(embedUrl, hostUa, sameHostCookie, referer = parentReferer)
            val embedHtml = client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return null
                resp.body?.string().orEmpty()
            }
            if (embedHtml.isBlank()) return null

            return decodeEmbedPageHtml(embedHtml, embedUrl, hostUa, sameHostCookie)
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return null
    }

    /**
     * Decodes a fetched embed player page HTML into an [ExtractedStream] using:
     * 1) CloseLoad / Rapid 2026 polymorphic Split-Cipher (`splitCipherDecode`)
     * 2) RapidVid / VidMoxy / Trstx `av('...')` reverse+Base64+key-shift decoder
     * 3) Vidrame inline XOR array `(function(d,k){...})([...],"key")`
     * 4) HDFilmCehennemi `dc_*` / `file_link` / unpacked P.A.C.K.E.R scripts
     * 5) Direct `.m3u8` / `.mp4` / `/m8/` URLs (rejecting fake `ld+json` trap URLs)
     */
    internal fun decodeEmbedPageHtml(
        embedHtml: String,
        embedUrl: String,
        ua: String = DEFAULT_USER_AGENT,
        cookie: String? = null
    ): ExtractedStream? {
        val embedOrigin = originOf(embedUrl)
        val embedReferer = embedOrigin?.plus("/") ?: embedUrl
        val pageHost = embedUrl.toHttpUrlOrNull()?.host.orEmpty()
        val unpacked = if (embedHtml.contains("eval(function(p,a,c,k,e")) unpackJs(embedHtml) else ""
        val combined = buildString {
            append(embedHtml)
            if (unpacked.isNotBlank() && unpacked != embedHtml) {
                append('\n')
                append(unpacked)
            }
        }
        val subtitles = decodeHdFilmSubtitles(embedHtml, embedUrl)
            .ifEmpty { extractGenericEmbedSubtitles(combined, embedUrl) }

        fun makeDirectStream(url: String): ExtractedStream {
            val cleanUrl = url.replace("\\/", "/").trim()
            val headers = buildPlaybackHeaders(embedReferer, ua, cookie)
            val audioHints = inspectHlsAudioTracks(cleanUrl, headers)
            return ExtractedStream(
                streamUrl = cleanUrl,
                headers = headers,
                referer = embedReferer,
                userAgent = ua,
                isDirectStream = true,
                subtitles = subtitles,
                audioTrackHints = audioHints
            )
        }

        // 1. CloseLoad / FilmMakinesi Rapid 2026 Split-Cipher
        if (pageHost.isNotBlank()) {
            val splitCipherUrl = findSplitCipherUrl(combined, pageHost)
            if (!splitCipherUrl.isNullOrBlank() && !isTrapStreamUrl(splitCipherUrl)) {
                return makeDirectStream(splitCipherUrl)
            }
        }

        // 2. RapidVid / VidMoxy / Trstx `av('...')` decoder
        val rapidVidUrl = decodeRapidVidAv(combined)
        if (!rapidVidUrl.isNullOrBlank() && !isTrapStreamUrl(rapidVidUrl)) {
            return makeDirectStream(rapidVidUrl)
        }

        // 3. Vidrame inline XOR array decoder
        val vidrameUrl = decodeVidrameXor(combined)
        if (!vidrameUrl.isNullOrBlank() && !isTrapStreamUrl(vidrameUrl)) {
            return makeDirectStream(vidrameUrl)
        }

        // 4. HDFilmCehennemi `dc_*` / `file_link` decoders
        val fileLinkMatch = Regex("""file_link\s*=\s*["']([^"']+)["']""").find(combined)
        if (fileLinkMatch != null) {
            val decoded = decodeBase64(fileLinkMatch.groupValues[1])
            if (!decoded.isNullOrBlank() && !isTrapStreamUrl(decoded)) {
                return makeDirectStream(decoded)
            }
        }

        val hdDecoded = decodeHdFilmPlayerHtml(embedHtml)
        if (!hdDecoded.isNullOrBlank() && !isTrapStreamUrl(hdDecoded)) {
            return makeDirectStream(hdDecoded)
        }

        // 5. Generic direct media URL inside unpacked/plain HTML (strictly excluding ld+json trap blocks)
        val strippedCombined = stripLdJsonScripts(combined)
        val directUrl = findDirectMediaUrl(strippedCombined)
        if (!directUrl.isNullOrBlank() && !isTrapStreamUrl(directUrl)) {
            return makeDirectStream(directUrl)
        }

        return null
    }

    internal fun findSplitCipherUrl(js: String, host: String): String? {
        val varName = Regex("""sources\s*:\s*\[\s*\{\s*file\s*:\s*([A-Za-z_$][\w$]*)""")
            .find(js)?.groupValues?.getOrNull(1) ?: return null
        val assignMatch = Regex(
            """(?:var|let|const)\s+${Regex.escape(varName)}\s*=\s*[\w$]+\(\s*["']([^"']*)["']\.split\(\s*["']([^"']*)["']\s*\)\s*\)"""
        ).find(js) ?: return null
        val parts = assignMatch.groupValues[1].replace("\\/", "/").split(assignMatch.groupValues[2])
        if (parts.size < 10) return null
        return runCatching { splitCipherDecode(parts, host) }
            .getOrNull()
            ?.takeIf { it.startsWith("http://") || it.startsWith("https://") }
    }

    internal fun splitCipherDecode(partsIn: List<String>, host: String): String {
        val parts = partsIn.toMutableList()
        val n = parts.size - 2
        val opsIdx = 8 + (n % 5)
        if (opsIdx !in parts.indices) return ""
        val ops = parts.removeAt(opsIdx)
        val keyIdx = n % 7
        if (keyIdx !in parts.indices) return ""
        val key = parts.removeAt(keyIdx) + host
        var q = parts.joinToString("")

        var hk = 0
        var i9 = 0
        key.forEachIndexed { idx, ch ->
            val c = ch.code
            hk = (hk * 37 + c) % 241
            i9 = (i9 + ((c shl 1) xor idx)) and 255
        }
        val x0 = (hk * 3 + i9) % 256
        val step = (i9 % 11) + 5
        var u = ((i9 * 251 + hk) % 65519) + 1

        for (ch in ops.reversed()) {
            q = when (ch) {
                '7' -> {
                    val decoded = base64DecodeBytes(q) ?: return ""
                    String(decoded, Charsets.ISO_8859_1)
                }
                '3' -> q.reversed()
                else -> {
                    val sh = (26 - ((ch.code - 96) % 26) + 26) % 26
                    buildString(q.length) {
                        for (c in q) {
                            when (c) {
                                in 'A'..'Z' -> append(((c.code - 65 + sh) % 26 + 65).toChar())
                                in 'a'..'z' -> append(((c.code - 97 + sh) % 26 + 97).toChar())
                                else -> append(c)
                            }
                        }
                    }
                }
            }
        }

        val len = q.length
        if (len == 0) return ""
        val t = IntArray(len)
        for (v in len - 1 downTo 1) {
            u = (u * 97 + 41) % 65519
            t[v] = u % (v + 1)
        }
        val arr = q.toCharArray()
        for (v in 1 until len) {
            val j = t[v]
            val tmp = arr[v]
            arr[v] = arr[j]
            arr[j] = tmp
        }

        var d = x0
        val out = StringBuilder(len)
        for (ch in arr) {
            val c = ch.code
            d = (d * 5 + step) % 256
            out.append((c xor d).toChar())
            d = (d + c) % 256
        }
        return out.toString()
    }

    internal fun decodeRapidVidAv(html: String): String? {
        val avPayload = Regex("""\bav\(\s*['"]([A-Za-z0-9+/=_-]{24,})['"]\s*\)""")
            .find(html)?.groupValues?.getOrNull(1) ?: return null
        val shiftKey = Regex("""(?:let|var|const)\s+\w+\s*=\s*["']([A-Za-z0-9]{2,12})["']\s*\[""")
            .find(html)?.groupValues?.getOrNull(1) ?: "K9L"
        val reversed = avPayload.reversed()
        val firstBytes = base64DecodeBytes(reversed) ?: return null
        val shifted = buildString(firstBytes.size) {
            for (i in firstBytes.indices) {
                val keyChar = shiftKey[i % shiftKey.length].code
                val shift = (keyChar % 5) + 1
                val b = (firstBytes[i].toInt() and 0xFF) - shift
                append(b.toChar())
            }
        }
        val finalBytes = base64DecodeBytes(shifted) ?: return null
        val url = String(finalBytes, Charsets.UTF_8).trim()
        return url.takeIf { it.startsWith("http://") || it.startsWith("https://") }
    }

    internal fun decodeVidrameXor(html: String): String? {
        val pattern = Regex(
            """\(function\s*\(\s*\w+\s*,\s*\w+\s*\)\s*\{[\s\S]{0,260}?\(\s*\w+\s*\*\s*(\d+)\s*\+\s*(\d+)\s*\)\s*&\s*255[\s\S]{0,80}?\}\)\s*\(\s*\[([\d,\s]+)\]\s*,\s*["']([^"']+)["']\s*\)"""
        )
        for (match in pattern.findAll(html)) {
            val mult = match.groupValues[1].toIntOrNull() ?: continue
            val add = match.groupValues[2].toIntOrNull() ?: continue
            val nums = match.groupValues[3].split(',').mapNotNull { it.trim().toIntOrNull() }
            val key = match.groupValues[4]
            if (nums.isEmpty() || key.isEmpty()) continue

            val decoded = buildString(nums.size) {
                for (i in nums.indices) {
                    val ch = nums[i] xor key[i % key.length].code xor ((i * mult + add) and 255)
                    append(ch.toChar())
                }
            }.trim()
            if (decoded.startsWith("http://") || decoded.startsWith("https://")) {
                return decoded
            }
        }
        return null
    }

    private fun extractGenericEmbedSubtitles(text: String, embedUrl: String): List<SubtitleTrack> {
        val out = mutableListOf<SubtitleTrack>()
        val seen = hashSetOf<String>()
        val vttRegex = Regex("""["'](https?:\\?/\\?/[^"'\s<>]+?\.(?:vtt|srt)(?:\?[^"'\s<>]*)?)["']""", RegexOption.IGNORE_CASE)
        for (m in vttRegex.findAll(text)) {
            val raw = m.groupValues[1].replace("\\/", "/")
            if (raw.contains("thumb", ignoreCase = true) || raw.contains("sprite", ignoreCase = true)) continue
            val resolved = resolveUrl(embedUrl, raw)
            if (seen.add(resolved.lowercase())) {
                val lower = resolved.lowercase()
                val isEn = lower.contains("_en") || lower.contains("-en") || lower.contains("english")
                out.add(
                    SubtitleTrack(
                        url = resolved,
                        label = if (isEn) "İngilizce" else "Türkçe",
                        language = if (isEn) "en" else "tr"
                    )
                )
            }
        }
        return out
    }

    private fun stripLdJsonScripts(html: String): String {
        return html.replace(
            Regex("""<script[^>]*type\s*=\s*["']application/ld\+json["'][^>]*>[\s\S]*?</script>""", RegexOption.IGNORE_CASE),
            ""
        )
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
            val lowerEmbed = embedUrl.lowercase()
            val isHdFilmEmbed = lowerEmbed.contains("hdfilmcehennemi") ||
                lowerEmbed.contains("/rplayer/") ||
                lowerEmbed.contains("/video/embed/") ||
                lowerEmbed.contains("rapidrame")
            val direct = if (isHdFilmEmbed) {
                resolveHdFilmPlayer(embedUrl, referer, effectiveUa, cookie)
                    ?: resolveVideoHost(embedUrl, referer, effectiveUa, cookie)
            } else {
                resolveVideoHost(embedUrl, referer, effectiveUa, cookie)
                    ?: resolveHdFilmPlayer(embedUrl, referer, effectiveUa, cookie)
            }
            if (direct != null) {
                Result.success(direct)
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
        } catch (e: CancellationException) {
            throw e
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

    private suspend fun extractHdFilmCehennemiStream(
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
                    referer = episodeUrl,
                    providerName = "HdFilmCehennemi",
                    isEpisodePage = false
                )
            )
        }

        // 1. Modern hdfilmcehennemi.nl source buttons: fetch all /video/{id}/ endpoints IN PARALLEL
        // with a tight per-button timeout so one slow mirror never stalls video startup.
        val altButtons = parseHdFilmAlternativeButtons(doc)
        val fastApiClient = client.newBuilder()
            .connectTimeout(3, TimeUnit.SECONDS)
            .readTimeout(4, TimeUnit.SECONDS)
            .build()
        val buttonIframeResults = coroutineScope {
            altButtons.map { (videoId, langLabel, playerLabel) ->
                async(Dispatchers.IO) {
                    val found = mutableListOf<Triple<String, String, String>>()
                    withTimeoutOrNull(3_500L) {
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
                            val body = fastApiClient.executeCancellable(apiReq).use { resp ->
                                if (!resp.isSuccessful) return@use ""
                                resp.body?.string() ?: ""
                            }
                            if (body.isNotBlank()) {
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
                                        found.add(Triple("vid_$videoId", effectivePlayer, resolved))
                                        extractQueryParam(resolved, "rapidrame_id")?.let { rid ->
                                            found.add(Triple("rplayer_$rid", "Rapidrame", "$origin/rplayer/$rid/"))
                                        }
                                    }
                                }
                            }
                        } catch (e: kotlinx.coroutines.CancellationException) {
                            throw e
                        } catch (_: Exception) {
                            // Continue with other buttons
                        }
                    }
                    langLabel to found
                }
            }.awaitAll()
        }
        for ((langLabel, entries) in buttonIframeResults) {
            for ((optId, effectivePlayer, embedUrl) in entries) {
                addOption(optId, langLabel, effectivePlayer, embedUrl)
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

        // Prefer DUAL + Rapidrame first (same hdfilmcehennemi.nl host with warm cf_clearance,
        // carries full TR + Original #EXT-X-MEDIA audio tracks + subtitles, and decodes statically
        // via Base-62 P.A.C.K.E.R. without waiting on slower/blocked hdfilmcehennemi.mobi Close embeds).
        val orderedOptions = sourceOptions.sortedByDescending { opt ->
            val l = opt.label.lowercase()
            val isRapidrame = opt.embedUrl.contains("/rplayer/", ignoreCase = true) ||
                opt.embedUrl.contains("rapidrame", ignoreCase = true)
            val isDual = l.contains("dual") || l.contains("çift")
            when {
                isDual && isRapidrame -> 4
                isDual -> 3
                (l.contains("altyaz") || l.contains("orijinal")) && isRapidrame -> 2
                l.contains("altyaz") || l.contains("orijinal") -> 2
                l.contains("dublaj") || l.contains("türkçe") -> 1
                else -> 0
            }
        }

        val primaryOption = orderedOptions.firstOrNull() ?: return null

        // Try static decoding on the top-priority option first (fast path: <1s with Base-62 unpackJs).
        // If it fails static decode, hand it directly to BackgroundStreamSniffer rather than stalling
        // on secondary/unreachable hosts like hdfilmcehennemi.mobi.
        val directPrimary = resolveHdFilmPlayer(primaryOption.embedUrl, episodeUrl, ua, cookie)
        if (directPrimary != null) {
            return directPrimary.copy(
                sourceOptions = orderedOptions,
                activeSourceId = primaryOption.id
            )
        }

        val remainingEmbeds = orderedOptions
            .filter { it.id != primaryOption.id }
            .map { it.embedUrl }

        return ExtractedStream(
            streamUrl = primaryOption.embedUrl,
            headers = buildPlaybackHeaders(
                episodeUrl,
                ua,
                if (sameRegistrableHost(primaryOption.embedUrl, episodeUrl)) cookie else null
            ),
            referer = episodeUrl,
            userAgent = ua,
            isDirectStream = false,
            fallbackEmbedUrls = remainingEmbeds,
            sourceOptions = orderedOptions,
            activeSourceId = primaryOption.id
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
            val embedClient = client.newBuilder()
                .connectTimeout(6, TimeUnit.SECONDS)
                .readTimeout(8, TimeUnit.SECONDS)
                .build()
            val req = buildGetRequest(embedUrl, ua, sameHostCookie, referer = pageReferer)
            val (finalUrl, html) = embedClient.newCall(req).execute().use { resp ->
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

        // 2.5. DiziPal / PlayerJS bracket-label format: "subtitle":"[Türkçe]https://.../tr.vtt,[İngilizce]https://.../en.vtt"
        val bracketSubRegex = Regex("""\[([^\[\]]{2,32})]\s*((?:https?:)?//[^"',\s<>\\]+\.(?:vtt|srt)(?:\?[^"',\s<>\\]*)?|/[^"',\s<>\\]+\.(?:vtt|srt)(?:\?[^"',\s<>\\]*)?)""", RegexOption.IGNORE_CASE)
        for (match in bracketSubRegex.findAll(html)) {
            val label = match.groupValues[1].trim()
            val url = match.groupValues[2].trim()
            addSub(url, label)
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
            .distinct()
            .map { it to "" }
            .toList()
        return pickBestMediaUrl(candidates)
    }

    fun inspectHlsAudioTracks(streamUrl: String, headers: Map<String, String>): List<String> {
        val lower = streamUrl.lowercase()
        val looksLikeHls = lower.contains(".m3u8") ||
            lower.contains("master.txt") ||
            lower.contains("junior.txt") ||
            lower.contains("/hls/") ||
            lower.contains("/hls2/") ||
            lower.contains("/m8/")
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

    data class HlsStreamProbe(
        val width: Int = 0,
        val height: Int = 0,
        val durationMs: Long = 0L
    )

    /**
     * Fetches an HLS master playlist with a tight timeout and returns the highest
     * `(width, height)` pair declared in `#EXT-X-STREAM-INF:...RESOLUTION=WxH`.
     */
    suspend fun inspectHlsMaxResolution(
        streamUrl: String,
        headers: Map<String, String>,
        timeoutMs: Long = 2_000L
    ): Pair<Int, Int> {
        val probe = inspectHlsQualityAndDuration(
            streamUrl = streamUrl,
            headers = headers,
            fetchVariantDuration = false,
            timeoutMs = timeoutMs
        )
        return probe.width to probe.height
    }

    /**
     * Lightweight HTTP-only HLS probe: reads max `(width, height)` from `#EXT-X-STREAM-INF`
     * and optionally resolves the highest variant playlist once to sum `#EXTINF`
     * segment durations for safe 1080p switch verification (`<= 5s` diff).
     * Runs network IO on [Dispatchers.IO] (cancellable) and manifest parsing on [Dispatchers.Default].
     */
    suspend fun inspectHlsQualityAndDuration(
        streamUrl: String,
        headers: Map<String, String>,
        fetchVariantDuration: Boolean = true,
        timeoutSeconds: Long = 4L,
        timeoutMs: Long = timeoutSeconds * 1_000L
    ): HlsStreamProbe = withContext(Dispatchers.IO) {
        val lower = streamUrl.lowercase()
        val looksLikeHls = lower.contains(".m3u8") ||
            lower.contains("master.txt") ||
            lower.contains("junior.txt") ||
            lower.contains("/hls/") ||
            lower.contains("/hls2/") ||
            lower.contains("/m8/") ||
            lower.contains("/m3u8")
        if (!looksLikeHls) return@withContext HlsStreamProbe()
        val effectiveTimeoutMs = timeoutMs.coerceIn(1_000L, 8_000L)
        try {
            val quickClient = client.newBuilder()
                .connectTimeout(effectiveTimeoutMs, TimeUnit.MILLISECONDS)
                .readTimeout(effectiveTimeoutMs, TimeUnit.MILLISECONDS)
                .build()

            suspend fun fetchText(targetUrl: String, readTimeoutMs: Long = effectiveTimeoutMs): Pair<String, String>? {
                val c = if (readTimeoutMs == effectiveTimeoutMs) {
                    quickClient
                } else {
                    client.newBuilder()
                        .connectTimeout(readTimeoutMs, TimeUnit.MILLISECONDS)
                        .readTimeout(readTimeoutMs, TimeUnit.MILLISECONDS)
                        .build()
                }
                val reqBuilder = Request.Builder().url(targetUrl)
                headers.forEach { (k, v) ->
                    if (k.isNotBlank() && v.isNotBlank()) reqBuilder.header(k, v)
                }
                if (!headers.keys.any { it.equals("User-Agent", ignoreCase = true) }) {
                    reqBuilder.header("User-Agent", DEFAULT_USER_AGENT)
                }
                return c.executeCancellable(reqBuilder.build()).use { resp ->
                    if (!resp.isSuccessful) return null
                    val finalUrl = resp.request.url.toString()
                    finalUrl to resp.readBoundedString(MAX_M3U8_BODY_BYTES)
                }
            }

            val (effectiveUrl, body) = fetchText(streamUrl, readTimeoutMs = effectiveTimeoutMs)
                ?: return@withContext HlsStreamProbe()
            val (bestW, bestH, bestVariantRel, directDurationMs) = withContext(Dispatchers.Default) {
                val (w, h, variantRel) = parseHlsMaxResolutionAndVariant(body)
                val dur = if (fetchVariantDuration) parseHlsPlaylistDurationMs(body) else 0L
                listOf(w, h, variantRel, dur)
            }
            val parsedW = bestW as Int
            val parsedH = bestH as Int
            val parsedVariantRel = bestVariantRel as String?
            var durationMs = directDurationMs as Long

            if (durationMs <= 0L && fetchVariantDuration && !parsedVariantRel.isNullOrBlank()) {
                val variantUrl = resolveRelativeUrl(effectiveUrl, parsedVariantRel)
                if (!variantUrl.isNullOrBlank()) {
                    val variantBody = fetchText(variantUrl, readTimeoutMs = effectiveTimeoutMs.coerceAtMost(3_000L))?.second.orEmpty()
                    if (variantBody.isNotBlank()) {
                        durationMs = withContext(Dispatchers.Default) {
                            parseHlsPlaylistDurationMs(variantBody)
                        }
                    }
                }
            }
            HlsStreamProbe(width = parsedW, height = parsedH, durationMs = durationMs)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            HlsStreamProbe()
        }
    }

    internal fun parseHlsMaxResolution(manifest: String): Pair<Int, Int> {
        val (w, h, _) = parseHlsMaxResolutionAndVariant(manifest)
        return w to h
    }

    internal fun parseHlsMaxResolutionAndVariant(manifest: String): Triple<Int, Int, String?> {
        if (!manifest.contains("#EXT-X-STREAM-INF", ignoreCase = true)) return Triple(0, 0, null)
        val lines = manifest.lines()
        var bestW = 0
        var bestH = 0
        var bestScore = 0L
        var bestUri: String? = null
        var i = 0
        while (i < lines.size) {
            val line = lines[i].trim()
            if (line.startsWith("#EXT-X-STREAM-INF", ignoreCase = true)) {
                val m = HLS_RES_REGEX.find(line)
                if (m != null) {
                    val w = m.groupValues[1].toIntOrNull()
                    val h = m.groupValues[2].toIntOrNull()
                    if (w != null && h != null) {
                        var candidateUri: String? = null
                        var j = i + 1
                        while (j < lines.size) {
                            val nextLine = lines[j].trim()
                            if (nextLine.isNotEmpty() && !nextLine.startsWith("#")) {
                                candidateUri = nextLine
                                break
                            }
                            if (nextLine.startsWith("#EXT-X-STREAM-INF", ignoreCase = true)) break
                            j++
                        }
                        val score = w.toLong() * h.toLong()
                        if (score > bestScore) {
                            bestScore = score
                            bestW = w
                            bestH = h
                            bestUri = candidateUri
                        }
                    }
                }
            }
            i++
        }
        return Triple(bestW, bestH, bestUri)
    }

    internal fun parseHlsPlaylistDurationMs(manifest: String): Long {
        if (!manifest.contains("#EXTINF:", ignoreCase = true)) return 0L
        var totalSeconds = 0.0
        var count = 0
        for (rawLine in manifest.lineSequence()) {
            val line = rawLine.trim()
            if (!line.startsWith("#EXTINF:", ignoreCase = true)) continue
            val sec = HLS_EXTINF_REGEX.find(line)?.groupValues?.getOrNull(1)?.toDoubleOrNull() ?: continue
            if (sec > 0.0 && sec < 3600.0) {
                totalSeconds += sec
                count++
            }
        }
        val hasEndList = manifest.contains("#EXT-X-ENDLIST", ignoreCase = true)
        if (count == 0 || (!hasEndList && totalSeconds < 120.0)) return 0L
        return (totalSeconds * 1_000.0).toLong()
    }

    private fun resolveRelativeUrl(baseUrl: String, relativeOrAbsolute: String): String? {
        val trimmed = relativeOrAbsolute.trim()
        if (trimmed.isBlank()) return null
        if (trimmed.startsWith("http://", ignoreCase = true) || trimmed.startsWith("https://", ignoreCase = true)) {
            return trimmed
        }
        return try {
            java.net.URI(baseUrl).resolve(trimmed).toString()
        } catch (_: Exception) {
            null
        }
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
            lower.contains("junior.txt") ||
            lower.contains("/hls/") ||
            lower.contains("/hls2/") ||
            lower.contains("/m8/") ||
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

    private fun encodeBase(value: Int, radix: Int): String {
        val alphabet = "0123456789abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ"
        if (radix < 2 || radix > alphabet.length) return value.toString()
        if (value == 0) return "0"
        val sb = StringBuilder()
        var n = value
        while (n > 0) {
            sb.append(alphabet[n % radix])
            n /= radix
        }
        return sb.reverse().toString()
    }

    internal fun unpackJs(packedJs: String): String {
        try {
            val pattern = Pattern.compile(
                """eval\(function\(p,a,c,k,e,[dr]\)\{.*?\}\('((?:\\.|[^'\\])*)',\s*(\d+),\s*(\d+),\s*'((?:\\.|[^'\\])*)'\.split\('\|'\)""",
                Pattern.DOTALL
            )
            val matcher = pattern.matcher(packedJs)
            val unpackedBlocks = StringBuilder()
            var foundAny = false
            while (matcher.find()) {
                foundAny = true
                val rawP = matcher.group(1) ?: continue
                val p = rawP.replace("\\'", "'").replace("\\\\", "\\")
                val a = matcher.group(2)?.toIntOrNull()?.coerceIn(2, 62) ?: 10
                val c = matcher.group(3)?.toIntOrNull() ?: 0
                val k = matcher.group(4)?.split("|") ?: emptyList()

                val symtab = HashMap<String, String>(c.coerceAtLeast(16))
                for (i in 0 until c) {
                    val token = encodeBase(i, a)
                    val replacement = if (i < k.size && k[i].isNotEmpty()) k[i] else token
                    symtab[token] = replacement
                }

                val wordRegex = Regex("""\b\w+\b""")
                val unpacked = wordRegex.replace(p) { match ->
                    symtab[match.value] ?: match.value
                }
                unpackedBlocks.append(unpacked).append('\n')
            }
            if (foundAny) return unpackedBlocks.toString()
        } catch (_: Exception) {
            // Fall back to original script on malformed packer payloads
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

    internal fun pickBestMediaUrl(candidates: List<Pair<String, String>>): String? {
        if (candidates.isEmpty()) return null
        return candidates
            .filter { (url, _) ->
                url.isNotBlank() &&
                    (url.startsWith("http://") || url.startsWith("https://")) &&
                    !isTrapStreamUrl(url) &&
                    !BackgroundStreamSniffer.AUDIO_ONLY_PLAYLIST_REGEX.containsMatchIn(url)
            }
            .maxByOrNull { (url, label) ->
                BackgroundStreamSniffer.scoreStreamCandidateUrl(url, label)
            }
            ?.first
    }

    internal fun findDirectMediaUrl(html: String): String? {
        val cleaned = if (html.contains("\\/")) html.replace("\\/", "/") else html
        val candidates = mutableListOf<Pair<String, String>>()
        val seen = HashSet<String>()

        fun addCandidate(url: String?, label: String = "") {
            if (url.isNullOrBlank() || isTrapStreamUrl(url)) return
            val trimmed = url.trim()
            val key = "$trimmed|${label.trim().lowercase()}"
            if (seen.add(key)) {
                candidates.add(trimmed to label.trim())
            }
        }

        // 1. JSON / JS source objects with explicit quality label/res/size (e.g. {file:"...", label:"1080p"})
        for (match in DIRECT_MEDIA_OBJ_REGEX.findAll(cleaned)) {
            val block = match.value
            val url = DIRECT_MEDIA_OBJ_URL_REGEX.find(block)?.groupValues?.getOrNull(1) ?: continue
            if (url.contains(".m3u8", ignoreCase = true) ||
                url.contains(".mp4", ignoreCase = true) ||
                url.contains("master.txt", ignoreCase = true) ||
                url.contains("junior.txt", ignoreCase = true) ||
                url.contains("/m8/", ignoreCase = true) ||
                url.contains("/hls/", ignoreCase = true) ||
                url.contains("/hls2/", ignoreCase = true)
            ) {
                val label = DIRECT_MEDIA_OBJ_LABEL_REGEX.find(block)?.groupValues?.getOrNull(1).orEmpty()
                addCandidate(url, label)
            }
        }

        // 2. Direct .m3u8 / .mp4 URLs anywhere in HTML/scripts
        val matcher = DIRECT_MEDIA_URL_PATTERN.matcher(cleaned)
        while (matcher.find()) {
            addCandidate(matcher.group(1))
        }

        // 3. Generic file/src/source properties pointing to HLS/video endpoints
        val fileMatcher = DIRECT_MEDIA_FILE_PATTERN.matcher(cleaned)
        while (fileMatcher.find()) {
            val url = fileMatcher.group(1)
            if (url != null &&
                (url.contains(".m3u8") || url.contains(".mp4") || url.contains("master.txt") ||
                    url.contains("junior.txt") || url.contains("/m8/") || url.contains("/hls/") || url.contains("video"))
            ) {
                addCandidate(url)
            }
        }

        return pickBestMediaUrl(candidates)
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
