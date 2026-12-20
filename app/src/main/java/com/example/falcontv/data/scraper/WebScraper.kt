package com.example.falcontv.data.scraper

import com.example.falcontv.data.model.MediaItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.jsoup.Jsoup
import java.util.concurrent.TimeUnit
import java.util.regex.Pattern

/**
 * Interface for Web Content Extraction / Scraping from web pages safely.
 */
interface WebScraper {
    suspend fun extractStreamUrl(pageUrl: String, headers: Map<String, String> = emptyMap()): Result<String>
    suspend fun fetchPageItems(catalogUrl: String): Result<List<MediaItem>>
}

/**
 * Standard WebScraper implementation powered by OkHttp and Jsoup.
 * Safely extracts video sources (e.g. iframe src, video source tags, m3u8/mp4 URLs).
 */
class GenericWebScraper(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .followRedirects(true)
        .build(),
    private val selectorRepo: com.example.falcontv.data.repository.DynamicSelectorRepository? = null,
    private val providerName: String = "Generic"
) : WebScraper {

    private val defaultUserAgent = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/122.0.0.0 Safari/537.36"

    override suspend fun extractStreamUrl(
        pageUrl: String,
        headers: Map<String, String>
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            val reqBuilder = Request.Builder()
                .url(pageUrl)
                .header("User-Agent", headers["User-Agent"] ?: defaultUserAgent)
            
            headers.forEach { (key, value) ->
                if (key.lowercase() != "user-agent") {
                    reqBuilder.header(key, value)
                }
            }

            val response = client.newCall(reqBuilder.build()).execute()
            if (!response.isSuccessful) {
                return@withContext Result.failure(Exception("HTTP Hata: ${response.code}"))
            }

            val html = response.body?.string() ?: ""
            val doc = Jsoup.parse(html, pageUrl)

            // 1. Try finding <video> or <source> tags
            val videoSourceSelector = selectorRepo?.getSelector(providerName, "video_source", "video source") ?: "video source"
            val sourceSrc = doc.select(videoSourceSelector).attr("src")
            if (sourceSrc.isNotBlank()) {
                return@withContext Result.success(buildWithAbsUrl(pageUrl, sourceSrc))
            }

            val videoSelector = selectorRepo?.getSelector(providerName, "video", "video") ?: "video"
            val videoSrc = doc.select(videoSelector).attr("src")
            if (videoSrc.isNotBlank()) {
                return@withContext Result.success(buildWithAbsUrl(pageUrl, videoSrc))
            }

            // 2. Try finding iframe sources (embed players)
            val iframeSelector = selectorRepo?.getSelector(providerName, "iframe", "iframe[src*=player], iframe[src*=embed], iframe[src*=stream]") ?: "iframe[src*=player], iframe[src*=embed], iframe[src*=stream]"
            val iframeSrc = doc.select(iframeSelector).attr("src")
            if (iframeSrc.isNotBlank()) {
                val fullIframeUrl = buildWithAbsUrl(pageUrl, iframeSrc)
                // Recursive attempt on embed page
                return@withContext extractStreamUrl(fullIframeUrl, mapOf("Referer" to pageUrl))
            }

            // 3. Regex search for m3u8 or mp4 links in JS scripts
            val m3u8Pattern = Pattern.compile("""(https?://[^\s"'<>]+\.(?:m3u8|mp4))""")
            val matcher = m3u8Pattern.matcher(html)
            if (matcher.find()) {
                val streamUrl = matcher.group(1)
                if (streamUrl != null) {
                    return@withContext Result.success(streamUrl)
                }
            }

            Result.failure(Exception("Sayfada oynatılabilir medya akışı bulunamadı."))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun fetchPageItems(catalogUrl: String): Result<List<MediaItem>> = withContext(Dispatchers.IO) {
        try {
            val req = Request.Builder()
                .url(catalogUrl)
                .header("User-Agent", defaultUserAgent)
                .build()

            val response = client.newCall(req).execute()
            val html = response.body?.string() ?: ""
            val doc = Jsoup.parse(html, catalogUrl)

            val items = mutableListOf<MediaItem>()
            // Generic card selector strategy
            val cardSelector = selectorRepo?.getSelector(providerName, "catalog_card", "article, .movie-card, .item, .poster-item, .card") ?: "article, .movie-card, .item, .poster-item, .card"
            val titleSelector = selectorRepo?.getSelector(providerName, "catalog_title", ".title, h2, h3, h4, .name") ?: ".title, h2, h3, h4, .name"
            val linkSelector = selectorRepo?.getSelector(providerName, "catalog_link", "a") ?: "a"
            val imgSelector = selectorRepo?.getSelector(providerName, "catalog_img", "img") ?: "img"
            
            val cards = doc.select(cardSelector)
            for (card in cards) {
                val title = card.select(titleSelector).text()
                val link = card.select(linkSelector).attr("abs:href")
                val poster = card.select(imgSelector).attr("abs:src").ifEmpty { card.select(imgSelector).attr("abs:data-src") }

                if (title.isNotBlank() && link.isNotBlank()) {
                    items.add(
                        MediaItem(
                            title = title,
                            streamUrl = link,
                            posterUrl = poster,
                            category = "Web İçerikleri"
                        )
                    )
                }
            }
            Result.success(items)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun buildWithAbsUrl(baseUrl: String, relUrl: String): String {
        return if (relUrl.startsWith("http://") || relUrl.startsWith("https://")) {
            relUrl
        } else if (relUrl.startsWith("//")) {
            "https:$relUrl"
        } else {
            val base = if (baseUrl.endsWith("/")) baseUrl.dropLast(1) else baseUrl
            val rel = if (relUrl.startsWith("/")) relUrl else "/$relUrl"
            base + rel
        }
    }
}
