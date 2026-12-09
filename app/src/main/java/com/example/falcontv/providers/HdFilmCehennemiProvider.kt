package com.example.falcontv.providers

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.jsoup.Jsoup

class HdFilmCehennemiProvider : VideoProvider {
    override val name: String = "HdFilmCehennemi"
    override val baseUrl: String = "https://www.hdfilmcehennemi.life" // Güncel domaine göre değişebilir

    private val client = OkHttpClient.Builder()
        .addInterceptor { chain ->
            val request = chain.request().newBuilder()
                .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36")
                .build()
            chain.proceed(request)
        }
        .build()

    override suspend fun search(query: String): List<SearchResponse> = withContext(Dispatchers.IO) {
        val results = mutableListOf<SearchResponse>()
        try {
            // Arama URL'si genelde /arama/{sorgu}/ veya /?s={sorgu} şeklindedir
            val searchUrl = "$baseUrl/arama/$query/"
            val request = Request.Builder().url(searchUrl).build()
            val response = client.newCall(request).execute()

            if (response.isSuccessful) {
                val html = response.body?.string() ?: return@withContext emptyList()
                val document = Jsoup.parse(html)

                // Genelde filmler "card", "poster", "poster-container" veya "card-movie" gibi css classlarında tutulur
                val elements = document.select(".poster, .card-movie, .movie-poster")

                for (element in elements) {
                    val aTag = element.select("a").first()
                    val imgTag = element.select("img").first()

                    val url = aTag?.attr("href") ?: continue
                    val title = imgTag?.attr("alt") ?: aTag.attr("title") ?: "Bilinmeyen Film"

                    var poster = imgTag?.attr("data-src") ?: imgTag?.attr("src") ?: ""
                    if (poster.isNotEmpty() && !poster.startsWith("http")) {
                        poster = baseUrl + poster
                    }

                    results.add(
                        SearchResponse(
                            title = title,
                            url = url,
                            posterUrl = poster
                        )
                    )
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        results
    }

    override suspend fun getDetails(url: String): MovieDetails = withContext(Dispatchers.IO) {
        try {
            val request = Request.Builder().url(url).build()
            val response = client.newCall(request).execute()

            val html = response.body?.string() ?: throw Exception("Sayfa yüklenemedi")
            val document = Jsoup.parse(html)

            val title = document.select("h1").text()
            val description = document.select(".ozet, .summary, .movie-summary").text()

            // Gerçek video linklerini bulmak için iframe veya player taglerine bakıyoruz.
            // HdFilmCehennemi genellikle farklı kaynaklar sunar (Rapidrame, Vidmoly vs.)
            // Bu örnekte iframe linklerini alıyoruz. Cloudstream eklentileri burada iframe içindeki videoyu extract eder.
            val iframes = document.select("iframe")
            val videoLinks = mutableListOf<VideoLink>()

            for (iframe in iframes) {
                val src = iframe.attr("src")
                if (src.isNotEmpty()) {
                    videoLinks.add(VideoLink(name = "Player Linki", url = src, isM3u8 = false))
                }
            }

            MovieDetails(
                title = title,
                description = description,
                posterUrl = null,
                videoLinks = videoLinks
            )
        } catch (e: Exception) {
            e.printStackTrace()
            MovieDetails("Hata", "Açıklama alınamadı", null, emptyList())
        }
    }
}
