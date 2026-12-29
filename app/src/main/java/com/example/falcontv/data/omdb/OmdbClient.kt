package com.example.falcontv.data.omdb

import com.google.gson.Gson
import com.google.gson.annotations.SerializedName
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

data class OmdbResponse(
    @SerializedName("imdbRating") val imdbRating: String? = null
)

class OmdbClient(private val apiKey: String) {
    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()

    private val gson = Gson()
    private val imdbRatingCache = ConcurrentHashMap<String, String>()

    suspend fun getImdbRating(imdbId: String): String? = withContext(Dispatchers.IO) {
        if (apiKey.isBlank() || imdbId.isBlank()) return@withContext null

        imdbRatingCache[imdbId]?.let { return@withContext it }

        try {
            val url = "https://www.omdbapi.com/?i=$imdbId&apikey=$apiKey"
            val request = Request.Builder().url(url).build()
            client.newCall(request).execute().use { response ->
                if (response.isSuccessful) {
                    val body = response.body?.string()
                    if (body != null) {
                        val parsed = gson.fromJson(body, OmdbResponse::class.java)
                        val rating = parsed?.imdbRating?.trim()
                        if (!rating.isNullOrBlank() && rating != "N/A") {
                            imdbRatingCache[imdbId] = rating
                            return@withContext rating
                        }
                    }
                }
            }
        } catch (e: Exception) {
            // Sessizce null dön
        }

        return@withContext null
    }
}
