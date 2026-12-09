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
        .build()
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
            val sourceSrc = doc.select("video source").attr("src")
            if (sourceSrc.isNotBlank()) {
                return@withContext Result.success(buildWithAbsUrl(pageUrl, sourceSrc))
            }

            val videoSrc = doc.select("video").attr("src")
            if (videoSrc.isNotBlank()) {
                return@withContext Result.success(buildWithAbsUrl(pageUrl, videoSrc))
            }

            // 2. Try finding iframe sources (embed players)
            val iframeSrc = doc.select("iframe[src*=player], iframe[src*=embed], iframe[src*=stream]").attr("src")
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
            val cards = doc.select("article, .movie-card, .item, .poster-item, .card")
            for (card in cards) {
                val title = card.select(".title, h2, h3, h4, .name").text()
                val link = card.select("a").attr("abs:href")
                val poster = card.select("img").attr("abs:src").ifEmpty { card.select("img").attr("abs:data-src") }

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
