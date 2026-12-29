package com.example.falcontv.data.omdb

import com.example.falcontv.BuildConfig
import com.google.gson.Gson
import com.google.gson.annotations.SerializedName
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

data class OmdbResponse(
    @SerializedName("imdbRating") val imdbRating: String? = null
)

class OmdbClient(
    private val defaultApiKey: String = BuildConfig.OMDB_API_KEY,
    private val userApiKeyProvider: () -> String = { "" }
) {
    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()

    private val gson = Gson()
    private val imdbRatingCache = ConcurrentHashMap<String, String>()
    private val cacheKeyLock = Any()

    @Volatile
    private var lastUsedApiKey: String? = null

    private fun resolveApiKey(): String {
        val userKey = runCatching { userApiKeyProvider().trim() }.getOrDefault("")
        if (userKey.isNotBlank()) return userKey
        return defaultApiKey.trim().ifBlank { BuildConfig.OMDB_API_KEY.trim() }
    }

    fun clearCache() {
        synchronized(cacheKeyLock) {
            imdbRatingCache.clear()
            lastUsedApiKey = null
        }
    }

    suspend fun getImdbRating(imdbId: String): String? = withContext(Dispatchers.IO) {
        val effectiveApiKey = resolveApiKey()
        if (effectiveApiKey.isBlank() || imdbId.isBlank()) return@withContext null

        synchronized(cacheKeyLock) {
            if (lastUsedApiKey != null && lastUsedApiKey != effectiveApiKey) {
                imdbRatingCache.clear()
            }
            lastUsedApiKey = effectiveApiKey
        }

        imdbRatingCache[imdbId]?.let { return@withContext it }

        try {
            val url = HttpUrl.Builder()
                .scheme("https")
                .host("www.omdbapi.com")
                .addQueryParameter("i", imdbId)
                .addQueryParameter("apikey", effectiveApiKey)
                .build()
            val request = Request.Builder().url(url).build()
            client.newCall(request).execute().use { response ->
                if (response.isSuccessful) {
                    val body = response.body?.string()
                    if (body != null) {
                        val parsed = gson.fromJson(body, OmdbResponse::class.java)
                        val rating = parsed?.imdbRating?.trim()
                        if (!rating.isNullOrBlank() && rating != "N/A") {
                            synchronized(cacheKeyLock) {
                                if (lastUsedApiKey == effectiveApiKey) {
                                    imdbRatingCache[imdbId] = rating
                                }
                            }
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
