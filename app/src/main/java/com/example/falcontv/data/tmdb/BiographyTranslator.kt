package com.example.falcontv.data.tmdb

import android.util.LruCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import java.net.URLEncoder
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.coroutines.suspendCoroutine

object BiographyTranslator {
    private val cache = LruCache<String, String>(120)

    private val client = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(8, TimeUnit.SECONDS)
        .build()

    // Çok basit bir "zaten Türkçe mi?" kontrolü
    fun isProbablyTurkish(text: String): Boolean {
        if (text.isBlank()) return true
        val trChars = listOf('ç', 'ğ', 'ı', 'ö', 'ş', 'ü', 'Ç', 'Ğ', 'İ', 'Ö', 'Ş', 'Ü')
        val charCount = text.count { it in trChars }
        // Eğer belli bir oranda Türkçe karakter varsa Türkçedir
        if (charCount > text.length * 0.005) return true

        val commonTrWords = listOf(" ve ", " bir ", " için ", " bu ", " ile ", " olarak ")
        val lowerText = text.lowercase()
        return commonTrWords.any { lowerText.contains(it) }
    }

    suspend fun translate(text: String, personId: String): Result<String> = withContext(Dispatchers.IO) {
        val cacheKey = "tr_${personId}_${text.hashCode()}"
        cache.get(cacheKey)?.let { return@withContext Result.success(it) }

        if (text.isBlank()) return@withContext Result.success("")

        try {
            // Uzun metinleri URL limitine takılmamak için paragraflara bölelim
            val chunks = text.split("\n\n").filter { it.isNotBlank() }
            val translatedChunks = mutableListOf<String>()

            for (chunk in chunks) {
                // Eğer chunk hala çok uzunsa noktalardan bölelim (Google Translate q limiti yaklaşık 2-4KB'dır, \n\n genelde yeterlidir ama garanti olsun)
                val sentences = if (chunk.length > 2000) chunk.split(Regex("(?<=[.!?])\\s+")) else listOf(chunk)

                for (sentence in sentences) {
                    if (sentence.isBlank()) continue

                    val encodedText = URLEncoder.encode(sentence, "UTF-8")
                    val url = "https://translate.googleapis.com/translate_a/single?client=gtx&sl=auto&tl=tr&dt=t&q=$encodedText"

                    val request = Request.Builder()
                        .url(url)
                        .header("User-Agent", "Mozilla/5.0")
                        .build()

                    val responseStr = client.newCall(request).execute().use { response ->
                        if (!response.isSuccessful) throw Exception("HTTP ${response.code}")
                        response.body?.string() ?: throw Exception("Boş gövde")
                    }

                    // JSON formatı: [[["Çeviri","Orijinal",null,null,1]],null,"en"]
                    val jsonArray = JSONArray(responseStr)
                    val partsArray = jsonArray.optJSONArray(0)
                    if (partsArray != null) {
                        val sb = java.lang.StringBuilder()
                        for (i in 0 until partsArray.length()) {
                            val part = partsArray.optJSONArray(i)
                            if (part != null && part.length() > 0) {
                                sb.append(part.optString(0, ""))
                            }
                        }
                        translatedChunks.add(sb.toString())
                    } else {
                        throw Exception("Beklenmeyen JSON formatı")
                    }
                }
            }

            val resultText = translatedChunks.joinToString("\n\n")
            cache.put(cacheKey, resultText)
            Result.success(resultText)
        } catch (e: Exception) {
            e.printStackTrace()
            Result.failure(e)
        }
    }
}
