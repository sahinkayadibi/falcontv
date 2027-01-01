package com.example.falcontv.data.repository

import android.content.Context
import android.util.Log
import com.example.falcontv.data.model.SiteProvider
import com.example.falcontv.data.model.UserM3uPlaylist
import com.example.falcontv.data.parser.M3uPlaylistParser
import com.google.gson.Gson
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.UUID
import java.util.concurrent.TimeUnit

data class RemoteM3uDto(
    val name: String? = null,
    val url: String? = null
)

data class RemoteSiteSourceDto(
    val name: String? = null,
    val baseUrl: String? = null,
    val enabled: Boolean? = true
)

data class RemoteConfigDto(
    val version: Int = 1,
    val m3uLists: List<RemoteM3uDto>? = null,
    val siteSources: List<RemoteSiteSourceDto>? = null
)

class RemoteConfigRepository(private val context: Context) {
    private val prefs = context.getSharedPreferences("falcon_remote_config", Context.MODE_PRIVATE)
    private val gson = Gson()
    private val client = OkHttpClient.Builder()
        .connectTimeout(5, TimeUnit.SECONDS)
        .readTimeout(5, TimeUnit.SECONDS)
        .build()

    companion object {
        private const val DEFAULT_REMOTE_CONFIG_URL = "https://raw.githubusercontent.com/sahinkayadibi/falcontv-config/refs/heads/main/falcontv_sources.json"
        private const val KEY_CACHED_JSON = "cached_remote_config_json"
        private const val KEY_LAST_UPDATE_TIME = "last_remote_config_update"
    }

    suspend fun fetchAndSaveConfig(): Boolean = withContext(Dispatchers.IO) {
        try {
            val request = Request.Builder().url(DEFAULT_REMOTE_CONFIG_URL).build()
            val response = client.newCall(request).execute()
            if (response.isSuccessful) {
                val json = response.body?.string()
                if (!json.isNullOrBlank()) {
                    // Test parsing
                    val dto = gson.fromJson(json, RemoteConfigDto::class.java)
                    if (dto != null) {
                        prefs.edit()
                            .putString(KEY_CACHED_JSON, json)
                            .putLong(KEY_LAST_UPDATE_TIME, System.currentTimeMillis())
                            .apply()
                        return@withContext true
                    }
                }
            }
        } catch (e: Exception) {
            Log.e("RemoteConfig", "Error fetching config", e)
        }
        false
    }

    fun getLastUpdateTime(): Long {
        return prefs.getLong(KEY_LAST_UPDATE_TIME, 0L)
    }

    fun getRemoteM3uLists(): List<UserM3uPlaylist> {
        val json = prefs.getString(KEY_CACHED_JSON, null) ?: return emptyList()
        return try {
            val dto = gson.fromJson(json, RemoteConfigDto::class.java)
            dto?.m3uLists?.mapNotNull { item ->
                val nm = item.name.orEmpty().trim()
                val ur = item.url.orEmpty().trim()
                if (nm.isNotEmpty() && ur.isNotEmpty()) {
                    val normalizedUrl = M3uPlaylistParser.normalizeM3uSourceUrl(ur)
                    UserM3uPlaylist(
                        id = M3uPlaylistParser.canonicalM3uPlaylistId(normalizedUrl),
                        name = nm,
                        sourceUrl = normalizedUrl,
                        addedAt = 0L,
                        lastUpdatedAt = 0L,
                        isRemoteDefault = true
                    )
                } else null
            } ?: emptyList()
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun getRemoteSiteSources(): List<SiteProvider> {
        val json = prefs.getString(KEY_CACHED_JSON, null) ?: return emptyList()
        return try {
            val dto = gson.fromJson(json, RemoteConfigDto::class.java)
            dto?.siteSources?.mapNotNull { item ->
                val nm = item.name.orEmpty().trim()
                val base = item.baseUrl.orEmpty().trim()
                if (nm.isNotEmpty() && base.isNotEmpty()) {
                    SiteProvider(
                        id = UUID.nameUUIDFromBytes(base.toByteArray()).toString(),
                        name = nm,
                        mainUrl = base,
                        isEnabled = item.enabled ?: true,
                        isCustom = false,
                        isRemoteDefault = true
                    )
                } else null
            } ?: emptyList()
        } catch (e: Exception) {
            emptyList()
        }
    }
}
