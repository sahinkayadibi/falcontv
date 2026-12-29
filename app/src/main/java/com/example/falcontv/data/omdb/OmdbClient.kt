package com.example.falcontv.data.omdb

import android.util.Log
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
    @SerializedName("Response") val response: String? = null,
    @SerializedName("Error") val error: String? = null,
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

    private fun sanitizeForLog(raw: String?, apiKey: String): String {
        if (raw.isNullOrBlank()) return ""
        var sanitized = raw.replace(API_KEY_PARAM_REGEX, "$1***")
        if (apiKey.isNotBlank()) {
            sanitized = sanitized.replace(apiKey, "***")
        }
        return sanitized
    }

    fun clearCache() {
        synchronized(cacheKeyLock) {
            imdbRatingCache.clear()
            lastUsedApiKey = null
        }
    }

    suspend fun getImdbRating(imdbId: String): String? = withContext(Dispatchers.IO) {
        val cleanImdbId = imdbId.trim()
        val effectiveApiKey = resolveApiKey()

        synchronized(cacheKeyLock) {
            if (lastUsedApiKey != null && lastUsedApiKey != effectiveApiKey) {
                imdbRatingCache.clear()
            }
            lastUsedApiKey = effectiveApiKey.ifBlank { null }
        }

        if (effectiveApiKey.isBlank() || cleanImdbId.isBlank()) return@withContext null

        imdbRatingCache[cleanImdbId]?.let { return@withContext it }

        try {
            val url = HttpUrl.Builder()
                .scheme("https")
                .host("www.omdbapi.com")
                .addQueryParameter("i", cleanImdbId)
                .addQueryParameter("apikey", effectiveApiKey)
                .build()
            val request = Request.Builder().url(url).build()
            client.newCall(request).execute().use { response ->
                val statusCode = response.code
                val body = response.body?.string()
                val parsed = if (!body.isNullOrBlank()) {
                    runCatching { gson.fromJson(body, OmdbResponse::class.java) }.getOrNull()
                } else {
                    null
                }

                if (statusCode != 200) {
                    Log.e(TAG, "HTTP status=$statusCode")
                }

                if (parsed?.response.equals("False", ignoreCase = true)) {
                    val errorMsg = sanitizeForLog(parsed?.error, effectiveApiKey)
                        .ifBlank { "Unknown OMDb error" }
                    Log.e(TAG, "OMDb Response=False, Error=$errorMsg")
                    return@withContext null
                }

                if (statusCode == 200) {
                    val rating = parsed?.imdbRating?.trim()
                    if (!rating.isNullOrBlank() && rating != "N/A") {
                        synchronized(cacheKeyLock) {
                            if (lastUsedApiKey == effectiveApiKey) {
                                imdbRatingCache[cleanImdbId] = rating
                            }
                        }
                        return@withContext rating
                    }
                }
            }
        } catch (e: Exception) {
            val sanitizedMessage = sanitizeForLog(e.message, effectiveApiKey)
            Log.e(
                TAG,
                if (sanitizedMessage.isNotBlank()) {
                    "${e::class.java.simpleName}: $sanitizedMessage"
                } else {
                    e::class.java.simpleName
                }
            )
        }

        return@withContext null
    }

    companion object {
        private const val TAG = "OmdbClient"
        private val API_KEY_PARAM_REGEX = Regex("(?i)(apikey=)[^&\\s]+")
    }
}
