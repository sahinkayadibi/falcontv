package com.example.falcontv.data.repository

import android.annotation.SuppressLint
import android.content.Context
import android.provider.Settings
import android.webkit.CookieManager
import android.webkit.WebSettings
import com.example.falcontv.data.model.AccountAuthMethod
import com.example.falcontv.data.model.AccountHelper
import com.example.falcontv.data.model.AppSettings
import com.example.falcontv.data.model.ContentDetail
import com.example.falcontv.data.model.ContentItem
import com.example.falcontv.data.model.DiscoveryCatalogs
import com.example.falcontv.data.model.DismissedItem
import com.example.falcontv.data.model.DownloadedItem
import com.example.falcontv.data.model.EpisodeTrackingHelper
import com.example.falcontv.data.model.HiddenContentHelper
import com.example.falcontv.data.model.LiveTvChannel
import com.example.falcontv.data.model.MediaItem
import com.example.falcontv.data.model.PairedDevice
import com.example.falcontv.data.model.PlaybackSettings
import com.example.falcontv.data.model.SavedRepo
import com.example.falcontv.data.model.SiteProvider
import com.example.falcontv.data.model.StreamSourceOption
import com.example.falcontv.data.model.SubtitleTrack
import com.example.falcontv.data.model.TrackedSeriesRef
import com.example.falcontv.data.model.UnseenNewEpisode
import com.example.falcontv.data.model.UserAccount
import com.example.falcontv.data.model.UserM3uPlaylist
import com.example.falcontv.data.model.WatchProgress
import com.example.falcontv.data.model.WatchProgressHelper
import com.example.falcontv.data.parser.JsonPlaylistParser
import com.example.falcontv.data.parser.LiveTvEpgManager
import com.example.falcontv.data.parser.M3uParseResult
import com.example.falcontv.data.parser.M3uPlaylistParser
import com.example.falcontv.data.scraper.BackgroundStreamSniffer
import com.example.falcontv.data.scraper.InatBoxScraper
import com.example.falcontv.data.scraper.ProviderContentMatcher
import com.example.falcontv.data.scraper.ResilientDns
import com.example.falcontv.data.scraper.SiteDomainHelper
import com.example.falcontv.data.scraper.SiteProviderScraper
import com.example.falcontv.data.scraper.StreamPlaybackUtils
import com.example.falcontv.data.scraper.executeCancellable
import com.example.falcontv.data.sync.SyncMerger
import com.example.falcontv.data.sync.SyncSnapshot
import com.google.gson.Gson
import com.google.gson.JsonParser
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import org.jsoup.Jsoup
import java.io.BufferedReader
import java.io.BufferedWriter
import java.io.File
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.security.MessageDigest
import java.util.Locale
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream

private const val PLAYBACK_SETTINGS_KEY = "playback_settings_v1"
private const val PLAYBACK_SETTINGS_UPDATED_AT_KEY = "playback_settings_updated_at_v1"
private const val PLAYBACK_BACKUP_FILE_NAME = "playback_settings_backup.json"
private const val APP_SETTINGS_KEY = "app_settings_v1"
private const val APP_SETTINGS_UPDATED_AT_KEY = "app_settings_updated_at_v1"
private const val VOICE_ASSISTANT_SETTINGS_KEY = "voice_assistant_settings_v1"
private const val M3U_EXCLUSIONS_RESTORED_AT_KEY = "user_m3u_exclusions_restored_at_v1"
private const val HIDDEN_DEFAULT_LIVE_CHANNEL_DELETED_TS_KEY = "hidden_default_live_channel_deleted_ts_v1"
private const val HIDDEN_DEFAULT_LIVE_CHANNEL_RESTORED_AT_KEY = "hidden_default_live_channel_restored_at_v1"
private const val LIVE_TV_CHANNEL_ORDER_UPDATED_AT_KEY = "live_tv_channel_order_updated_at_v1"
private const val LIVE_TV_CHANNEL_ORDER_CAT_UPDATED_AT_KEY = "live_tv_channel_order_cat_updated_at_v1"
private const val LIVE_TV_CATEGORY_ORDER_UPDATED_AT_KEY = "live_tv_category_order_updated_at_v1"
private const val LIVE_TV_FOLDER_RENAME_MAP_KEY = "live_tv_folder_rename_map_v1"
private const val LIVE_TV_FOLDER_RENAME_UPDATED_AT_KEY = "live_tv_folder_rename_updated_at_v1"
private const val LIVE_TV_FOLDER_ORDER_KEY = "live_tv_folder_order_v1"
private const val LIVE_TV_FOLDER_ORDER_UPDATED_AT_KEY = "live_tv_folder_order_updated_at_v1"
private const val HIDDEN_LIVE_TV_FOLDERS_KEY = "hidden_live_tv_folders_v1"
private const val HIDDEN_LIVE_TV_FOLDERS_UPDATED_AT_KEY = "hidden_live_tv_folders_updated_at_v1"
private const val SEARCH_HISTORY_KEY = "search_history_v1"
private const val MAX_SEARCH_HISTORY_ITEMS = 18
private const val LOCAL_DEVICE_ID_KEY = "local_device_uuid_v1"
private const val RETIRED_LOCAL_DEVICE_IDS_KEY = "retired_local_device_ids_v1"
private const val PAIRED_DEVICES_KEY = "paired_devices_list_v1"
private const val PAIRED_DEVICES_DELETED_TS_KEY = "paired_devices_deleted_ts_v1"
private const val CONTENT_1080P_SOURCE_MEMORY_KEY = "content_1080p_source_memory_v1"
private const val OMDB_API_KEY_PREF = "omdb_api_key"
private const val OMDB_API_KEY_UPDATED_AT_PREF = "omdb_api_key_updated_at_v1"
private const val M3U_CANONICAL_ID_MIGRATION_VERSION_KEY = "m3u_canonical_id_migration_v"
private const val CURRENT_M3U_ID_MIGRATION_VERSION = 1

private data class CfCredentials(
    val cookie: String,
    val userAgent: String,
    @Volatile var html: String? = null,
    @Volatile var htmlUrl: String? = null
)

class MediaRepository(
    context: Context,
    private val jsonParser: JsonPlaylistParser = JsonPlaylistParser(),
    private val siteScraper: SiteProviderScraper = SiteProviderScraper(dynamicSelectorRepository = DynamicSelectorRepository(context)),
    private val inatBoxScraper: InatBoxScraper = InatBoxScraper(),
    streamSniffer: BackgroundStreamSniffer? = null
) {
    private val appContext = context.applicationContext
    private val streamSniffer: BackgroundStreamSniffer by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        streamSniffer ?: BackgroundStreamSniffer(appContext)
    }
    private val remoteConfig = RemoteConfigRepository(appContext)
    private val epgManager by lazy { LiveTvEpgManager(appContext) }
    @Volatile
    private var m3uIdsMigrated = false
    private val prefs = appContext.getSharedPreferences("falcontv_prefs", Context.MODE_PRIVATE)
    private val platformOrderPrefs by lazy {
        appContext.getSharedPreferences("platform_order_prefs", Context.MODE_PRIVATE)
    }
    private val playbackBackupPrefs by lazy {
        appContext.getSharedPreferences("falcontv_playback_backup", Context.MODE_PRIVATE)
    }
    private val gson = Gson()
    private val cfCredentialsByHost = ConcurrentHashMap<String, CfCredentials>()
    private val defaultWebViewUserAgent: String by lazy {
        try {
            WebSettings.getDefaultUserAgent(appContext)
        } catch (_: Exception) {
            "Mozilla/5.0 (Linux; Android 14; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/130.0.0.0 Mobile Safari/537.36"
        }
    }

    private fun hostKey(url: String): String {
        return url.toHttpUrlOrNull()?.host?.lowercase()?.removePrefix("www.") ?: ""
    }

    private fun credentialsForUrl(url: String, allowWebViewCookies: Boolean = true): CfCredentials? {
        val key = hostKey(url)
        if (key.isBlank()) return null
        cfCredentialsByHost[key]?.let { return it }
        if (!allowWebViewCookies) return null
        val webCookie = try {
            CookieManager.getInstance().getCookie(url)
        } catch (_: Exception) {
            null
        }
        return if (!webCookie.isNullOrBlank()) {
            val uaForCookie = if (webCookie.contains("cf_clearance=", ignoreCase = true)) {
                defaultWebViewUserAgent
            } else {
                StreamPlaybackUtils.DEFAULT_USER_AGENT
            }
            CfCredentials(
                cookie = webCookie,
                userAgent = uaForCookie
            )
        } else {
            null
        }
    }

    private fun consumeCachedHtml(url: String): String? {
        val key = hostKey(url)
        val creds = cfCredentialsByHost[key] ?: return null
        val cachedForUrl = creds.htmlUrl?.trimEnd('/')
        if (cachedForUrl != null && !cachedForUrl.equals(url.trimEnd('/'), ignoreCase = true)) {
            return null
        }
        val html = creds.html
        creds.html = null
        creds.htmlUrl = null
        return html
    }

    fun updateCloudflareCredentials(cookie: String, userAgent: String, html: String?, url: String? = null) {
        val key = url?.let { hostKey(it) }.orEmpty()
        val boundedHtml = html?.takeIf { it.length <= 1_500_000 }
        // Evict stale unconsumed HTML blobs and cap host cache size to prevent RSS growth
        if (cfCredentialsByHost.size >= 24) {
            cfCredentialsByHost.values.forEach { entry ->
                entry.html = null
                entry.htmlUrl = null
            }
            val oldestKey = cfCredentialsByHost.keys.firstOrNull { it != key }
            if (oldestKey != null) cfCredentialsByHost.remove(oldestKey)
        }
        val creds = CfCredentials(cookie = cookie, userAgent = userAgent, html = boundedHtml, htmlUrl = if (boundedHtml != null) url else null)
        if (key.isNotBlank()) {
            cfCredentialsByHost[key] = creds
        } else {
            cfCredentialsByHost["default"] = creds
        }
    }

    init {
        siteScraper.onDomainRedirected = { requestedOrigin, finalOrigin ->
            adoptRedirectedDomain(requestedOrigin, finalOrigin)
        }
    }

    fun resolveProviderUrl(provider: SiteProvider): String = siteScraper.resolveProviderDomain(provider)

    fun getHdFilmCehennemiProvider(): SiteProvider =
        getManagedSiteProviders().firstOrNull {
            it.name.contains("hdfilmcehennemi", ignoreCase = true) ||
                resolveProviderUrl(it).contains("hdfilmcehennemi", ignoreCase = true)
        } ?: getDefaultSiteProviders().first()

    fun isInatBoxProvider(provider: SiteProvider): Boolean {
        val cleanName = provider.name.lowercase(Locale.ROOT).filter(Char::isLetterOrDigit)
        val resolved = resolveProviderUrl(provider).lowercase(Locale.ROOT)
        return cleanName == "inatbox" || cleanName == "inattv" || resolved.contains("diziboxen")
    }

    fun getDiziboxProvider(): SiteProvider =
        getManagedSiteProviders().firstOrNull {
            val resolved = resolveProviderUrl(it).lowercase(Locale.ROOT)
            val isModernDdizibox = resolved.contains("ddizibox") || it.name.lowercase(Locale.ROOT).contains("ddizibox")
            !isInatBoxProvider(it) && !isModernDdizibox && (
                it.name.equals("Dizibox", ignoreCase = true) ||
                    (it.name.contains("dizibox", ignoreCase = true) && !it.name.contains("diziboxen", ignoreCase = true)) ||
                    (resolved.contains("dizibox") && !resolved.contains("diziboxen"))
                )
        } ?: getDefaultSiteProviders().firstOrNull { it.name.equals("Dizibox", ignoreCase = true) }
            ?: SiteProvider(
                name = "Dizibox",
                mainUrl = "https://www.dizibox.live",
                description = "Dizibox — yabancı diziler ve bölüm arşivi",
                version = "v1",
                language = "TR"
            )

    fun getInatBoxProvider(): SiteProvider =
        getManagedSiteProviders().firstOrNull { isInatBoxProvider(it) }
            ?: getDefaultSiteProviders().firstOrNull { it.name.equals("InatBox", ignoreCase = true) }
            ?: SiteProvider(
                name = "InatBox",
                mainUrl = "https://diziboxen.top",
                description = "InatBox / InatTV — Netflix, Disney+, Prime, Exxen, Tabii, MUBI, Yabancı & Yerli Dizi/Film",
                version = "v19",
                language = "TR"
            )

    // --- DYNAMIC SITE DOMAINS & USER CUSTOM SITES ---

    private fun providerKey(provider: SiteProvider): String {
        val cleanName = provider.name.lowercase(Locale.ROOT).replace(Regex("[^a-z0-9]"), "")
        if (cleanName == "inattv" || cleanName == "inatbox") return "inatbox"
        if (cleanName.isNotBlank()) return cleanName
        return SiteDomainHelper.extractHostDisplay(provider.mainUrl).lowercase(Locale.ROOT)
    }

    fun getDomainOverrides(): Map<String, String> {
        val json = prefs.getString("provider_domain_overrides_map", null) ?: return emptyMap()
        return try {
            val type = object : TypeToken<Map<String, String>>() {}.type
            gson.fromJson<Map<String, String>>(json, type) ?: emptyMap()
        } catch (_: Exception) {
            emptyMap()
        }
    }

    private fun saveDomainOverrides(map: Map<String, String>) {
        prefs.edit().putString("provider_domain_overrides_map", gson.toJson(map)).apply()
    }

    private fun getDisabledProviderKeys(): Set<String> {
        return prefs.getStringSet("provider_disabled_keys", emptySet())?.toSet() ?: emptySet()
    }

    private fun getDeletedProviderKeys(): Set<String> {
        return prefs.getStringSet("provider_deleted_keys_v1", emptySet())?.toSet() ?: emptySet()
    }

    private fun getNameOverrides(): Map<String, String> {
        val json = prefs.getString("provider_name_overrides_v1", null) ?: return emptyMap()
        return try {
            val type = object : TypeToken<Map<String, String>>() {}.type
            gson.fromJson<Map<String, String>>(json, type) ?: emptyMap()
        } catch (_: Exception) {
            emptyMap()
        }
    }

    private fun saveNameOverrides(map: Map<String, String>) {
        prefs.edit().putString("provider_name_overrides_v1", gson.toJson(map)).apply()
    }

    private fun resolveCanonicalProviderKey(provider: SiteProvider): String {
        val directKey = providerKey(provider)
        val nameOverrides = getNameOverrides()
        if (nameOverrides.containsKey(directKey)) return directKey
        val matchedOriginal = nameOverrides.entries.firstOrNull { (_, renamed) ->
            renamed.equals(provider.name, ignoreCase = true)
        }?.key
        return matchedOriginal ?: directKey
    }

    fun getCustomSiteProviders(): List<SiteProvider> {
        val json = prefs.getString("custom_site_providers_list", null) ?: return emptyList()
        return try {
            val type = object : TypeToken<List<SiteProvider?>>() {}.type
            (gson.fromJson<List<SiteProvider?>>(json, type) ?: emptyList())
                .filterNotNull()
                .map { it.sanitized().copy(isCustom = true) }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun saveCustomSiteProviders(list: List<SiteProvider>) {
        prefs.edit().putString("custom_site_providers_list", gson.toJson(list)).apply()
    }

    fun applyUserPreferencesToProvider(provider: SiteProvider): SiteProvider {
        val key = resolveCanonicalProviderKey(provider)
        val overrides = getDomainOverrides()
        val nameOverrides = getNameOverrides()
        val disabledKeys = getDisabledProviderKeys()
        val effectiveUrl = overrides[key] ?: provider.mainUrl
        val effectiveName = nameOverrides[key]?.takeIf { it.isNotBlank() } ?: provider.name
        return provider.copy(
            name = effectiveName,
            mainUrl = effectiveUrl,
            isEnabled = key !in disabledKeys
        )
    }

    fun getManagedSiteProviders(extraProviders: List<SiteProvider> = emptyList()): List<SiteProvider> {
        val seenKeys = linkedSetOf<String>()
        val deletedKeys = getDeletedProviderKeys()
        val result = mutableListOf<SiteProvider>()

        fun addIfNew(raw: SiteProvider) {
            val rawKey = resolveCanonicalProviderKey(raw)
            if (rawKey in deletedKeys) return
            val configured = applyUserPreferencesToProvider(raw)
            val resolvedUrl = resolveProviderUrl(configured)
            if (SiteDomainHelper.isUnresolvedPluginBinaryUrl(resolvedUrl)) {
                return
            }
            if (seenKeys.add(rawKey)) {
                result.add(configured)
            }
        }

        getDefaultSiteProviders().forEach(::addIfNew)
        remoteConfig.getRemoteSiteSources().forEach(::addIfNew)
        getCustomSiteProviders().forEach(::addIfNew)
        extraProviders.forEach(::addIfNew)
        return result
    }

    fun updateProviderDomain(
        provider: SiteProvider,
        userInput: String,
        newName: String? = null
    ): SiteProvider? {
        val currentEffective = resolveProviderUrl(provider)
        val trimmedInput = userInput.trim()
        val updatedUrl = if (SiteDomainHelper.isDirectPlaylistUrl(trimmedInput) ||
            trimmedInput.startsWith("http://", ignoreCase = true) && trimmedInput.endsWith(".json", ignoreCase = true) ||
            trimmedInput.startsWith("https://", ignoreCase = true) && trimmedInput.endsWith(".json", ignoreCase = true)
        ) {
            trimmedInput
        } else {
            SiteDomainHelper.applyDomainOrTldUpdate(currentEffective, trimmedInput) ?: return null
        }

        val canonicalKey = resolveCanonicalProviderKey(provider)
        val cleanNewName = newName?.trim()?.takeIf { it.isNotBlank() }

        if (provider.isCustom) {
            val customList = getCustomSiteProviders().toMutableList()
            val idx = customList.indexOfFirst {
                it.id == provider.id || resolveCanonicalProviderKey(it) == canonicalKey
            }
            if (idx != -1) {
                val updatedCustom = customList[idx].copy(
                    name = cleanNewName ?: customList[idx].name,
                    mainUrl = updatedUrl
                )
                customList[idx] = updatedCustom
                saveCustomSiteProviders(customList)
                val newKey = providerKey(updatedCustom)
                val overrides = getDomainOverrides().toMutableMap()
                overrides.remove(canonicalKey)
                overrides[newKey] = updatedUrl
                saveDomainOverrides(overrides)
                return updatedCustom
            }
        }

        val overrides = getDomainOverrides().toMutableMap()
        overrides[canonicalKey] = updatedUrl
        saveDomainOverrides(overrides)

        if (cleanNewName != null) {
            val nameOverrides = getNameOverrides().toMutableMap()
            nameOverrides[canonicalKey] = cleanNewName
            saveNameOverrides(nameOverrides)
        }

        return provider.copy(
            name = cleanNewName ?: provider.name,
            mainUrl = updatedUrl
        )
    }

    fun resetProviderDomain(provider: SiteProvider) {
        val key = resolveCanonicalProviderKey(provider)
        val overrides = getDomainOverrides().toMutableMap()
        if (overrides.remove(key) != null) {
            saveDomainOverrides(overrides)
        }
        val nameOverrides = getNameOverrides().toMutableMap()
        if (nameOverrides.remove(key) != null) {
            saveNameOverrides(nameOverrides)
        }
    }

    fun hasDomainOverride(provider: SiteProvider): Boolean {
        if (provider.isCustom) return false
        val key = resolveCanonicalProviderKey(provider)
        return getDomainOverrides().containsKey(key) || getNameOverrides().containsKey(key)
    }

    fun setProviderEnabled(provider: SiteProvider, enabled: Boolean) {
        val key = resolveCanonicalProviderKey(provider)
        val disabled = getDisabledProviderKeys().toMutableSet()
        if (enabled) {
            disabled.remove(key)
        } else {
            disabled.add(key)
        }
        prefs.edit().putStringSet("provider_disabled_keys", disabled).apply()

        if (provider.isCustom) {
            val customList = getCustomSiteProviders().toMutableList()
            val idx = customList.indexOfFirst { it.id == provider.id || providerKey(it) == key }
            if (idx != -1) {
                customList[idx] = customList[idx].copy(isEnabled = enabled)
                saveCustomSiteProviders(customList)
            }
        }
    }

    fun addCustomSiteProvider(name: String, rawUrl: String): SiteProvider? {
        val normalizedUrl = SiteDomainHelper.normalizeSiteUrl(rawUrl) ?: return null
        val finalName = name.trim().ifBlank { SiteDomainHelper.deriveSiteName(normalizedUrl) }
        val newProvider = SiteProvider(
            name = finalName,
            mainUrl = normalizedUrl,
            description = "${SiteDomainHelper.extractHostDisplay(normalizedUrl)} — Otomatik site kaynağı",
            version = "Özel",
            language = "TR",
            isEnabled = true,
            isCustom = true
        )
        val customList = getCustomSiteProviders().toMutableList()
        val key = providerKey(newProvider)
        val existingIdx = customList.indexOfFirst {
            providerKey(it) == key ||
                SiteDomainHelper.extractHostDisplay(it.mainUrl).equals(
                    SiteDomainHelper.extractHostDisplay(normalizedUrl),
                    ignoreCase = true
                )
        }
        if (existingIdx != -1) {
            customList[existingIdx] = newProvider.copy(id = customList[existingIdx].id)
        } else {
            customList.add(0, newProvider)
        }
        saveCustomSiteProviders(customList)

        val disabled = getDisabledProviderKeys().toMutableSet()
        if (disabled.remove(key)) {
            prefs.edit().putStringSet("provider_disabled_keys", disabled).apply()
        }
        val deleted = getDeletedProviderKeys().toMutableSet()
        if (deleted.remove(key)) {
            prefs.edit().putStringSet("provider_deleted_keys_v1", deleted).apply()
        }
        return newProvider
    }

    fun removeSiteProvider(provider: SiteProvider) {
        val key = resolveCanonicalProviderKey(provider)
        if (provider.isCustom) {
            val customList = getCustomSiteProviders().filterNot {
                it.id == provider.id || providerKey(it) == key
            }
            saveCustomSiteProviders(customList)
        } else {
            val deleted = getDeletedProviderKeys().toMutableSet()
            deleted.add(key)
            prefs.edit().putStringSet("provider_deleted_keys_v1", deleted).apply()
        }

        val overrides = getDomainOverrides().toMutableMap()
        if (overrides.remove(key) != null) {
            saveDomainOverrides(overrides)
        }
        val nameOverrides = getNameOverrides().toMutableMap()
        if (nameOverrides.remove(key) != null) {
            saveNameOverrides(nameOverrides)
        }
        val disabled = getDisabledProviderKeys().toMutableSet()
        if (disabled.remove(key)) {
            prefs.edit().putStringSet("provider_disabled_keys", disabled).apply()
        }
    }

    fun removeCustomSiteProvider(provider: SiteProvider) {
        removeSiteProvider(provider)
    }

    fun getDeletedProvidersCount(): Int = getDeletedProviderKeys().size

    fun restoreDeletedSiteProviders() {
        prefs.edit().remove("provider_deleted_keys_v1").apply()
    }

    private fun adoptRedirectedDomain(requestedOrigin: String, finalOrigin: String) {
        val reqHost = SiteDomainHelper.extractHostDisplay(requestedOrigin)
        val matching = getManagedSiteProviders().firstOrNull {
            SiteDomainHelper.extractHostDisplay(resolveProviderUrl(it)).equals(reqHost, ignoreCase = true)
        } ?: return
        val newNormalized = SiteDomainHelper.normalizeSiteUrl(finalOrigin) ?: return
        android.util.Log.d("FalconTV", "Auto-updating redirected domain for ${matching.name}: $requestedOrigin -> $newNormalized")
        updateProviderDomain(matching, newNormalized)
    }

    private val client = OkHttpClient.Builder()
        .dns(ResilientDns)
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .followRedirects(true)
        .addInterceptor { chain ->
            var request = chain.request()
            val creds = credentialsForUrl(request.url.toString()) ?: cfCredentialsByHost["default"]
            creds?.userAgent?.let { request = request.newBuilder().header("User-Agent", it).build() }
            creds?.cookie?.let { request = request.newBuilder().header("Cookie", it).build() }
            chain.proceed(request)
        }
        .build()

    /**
     * Dedicated OkHttp client for large IPTV / Xtream Codes (`type=m3u_plus`) playlists.
     * Large providers dynamically generate 20–150 MB playlists on the fly and regularly take 20–90 seconds
     * before finishing delivery; keeping this isolated avoids interfering with normal scraping timeouts
     * and avoids attaching unrelated Cloudflare cookies/UAs to IPTV requests.
     */
    private val m3uClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .dns(ResilientDns)
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(120, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .callTimeout(180, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .retryOnConnectionFailure(true)
            .build()
    }

    // --- REPOSITORY / PLAYLIST SAVING ---

    fun getSavedJsonUrl(): String {
        return prefs.getString("active_json_url", "https://raw.githubusercontent.com/GitLatte/patr0n/refs/heads/site/lists/power-sinema.m3u") ?: "https://raw.githubusercontent.com/GitLatte/patr0n/refs/heads/site/lists/power-sinema.m3u"
    }

    fun saveJsonUrl(url: String) = synchronized(syncStorageLock) {
        val trimmed = url.trim()
        val editor = prefs.edit().putString("active_json_url", trimmed)
        if (SyncMerger.isSyncableSavedRepoUrl(trimmed)) {
            editor.putLong("sync_local_updated_at_v1", System.currentTimeMillis())
        }
        editor.apply()
    }

    fun getSavedRepositories(): List<SavedRepo> = synchronized(syncStorageLock) {
        val json = prefs.getString("saved_repositories_list", null) ?: return@synchronized getDefaultSavedRepos()
        val list = try {
            val type = object : TypeToken<List<SavedRepo?>>() {}.type
            (gson.fromJson<List<SavedRepo?>>(json, type) ?: getDefaultSavedRepos())
                .filterNotNull()
                .map { SyncMerger.sanitizeSavedRepo(it) }
        } catch (_: Exception) {
            getDefaultSavedRepos()
        }
        // Strip legacy non-Android desktop file paths if present from older installs
        list.filterNot { it.url.startsWith("file://C:/", ignoreCase = true) }
    }

    fun addSavedRepository(title: String, url: String): SavedRepo? = synchronized(syncStorageLock) {
        val trimmedUrl = url.trim()
        if (trimmedUrl.isBlank()) return@synchronized null

        val now = System.currentTimeMillis()
        val currentList = getSavedRepositories().toMutableList()
        val existingIndex = currentList.indexOfFirst { it.url.equals(trimmedUrl, ignoreCase = true) }
        val name = title.trim().ifBlank { "Depo ${currentList.size + 1}" }

        val savedRepo = if (existingIndex != -1) {
            currentList[existingIndex].copy(title = name, url = trimmedUrl).also {
                currentList[existingIndex] = it
            }
        } else {
            SavedRepo(title = name, url = trimmedUrl).also {
                currentList.add(it)
            }
        }

        val editor = prefs.edit()
            .putString("saved_repositories_list", gson.toJson(currentList))
            .putString("active_json_url", trimmedUrl)

        if (SyncMerger.isSyncableSavedRepoUrl(trimmedUrl)) {
            val key = SyncMerger.canonicalSavedRepoKey(trimmedUrl)
            val addedMap = getLongMap("saved_repos_added_ts_v1")
            val deletedMap = getLongMap("saved_repos_deleted_ts_v1")
            addedMap[key] = now
            deletedMap.remove(key)
            editor
                .putString("saved_repos_added_ts_v1", gson.toJson(addedMap))
                .putString("saved_repos_deleted_ts_v1", gson.toJson(deletedMap))
                .putLong("sync_local_updated_at_v1", now)
        }
        editor.apply()
        savedRepo
    }

    fun deleteSavedRepository(repoId: String): SavedRepo? = synchronized(syncStorageLock) {
        val now = System.currentTimeMillis()
        val currentList = getSavedRepositories().toMutableList()
        val target = currentList.firstOrNull { it.id == repoId }
        currentList.removeAll { it.id == repoId }

        val editor = prefs.edit().putString("saved_repositories_list", gson.toJson(currentList))
        if (target != null && SyncMerger.isSyncableSavedRepoUrl(target.url)) {
            val key = SyncMerger.canonicalSavedRepoKey(target.url)
            val deletedMap = getLongMap("saved_repos_deleted_ts_v1")
            deletedMap[key] = now
            editor
                .putString("saved_repos_deleted_ts_v1", gson.toJson(deletedMap))
                .putLong("sync_local_updated_at_v1", now)
        }
        editor.apply()
        target
    }

    private fun getDefaultSavedRepos(): List<SavedRepo> {
        return listOf(
            SavedRepo(title = "Power Sinema M3U", url = "https://raw.githubusercontent.com/GitLatte/patr0n/refs/heads/site/lists/power-sinema.m3u"),
            SavedRepo(title = "Türk TV M3U Listesi", url = "https://antensiztv.com.tr/turktv.m3u"),
            SavedRepo(title = "Anizm Anime Deposu", url = "https://anizm.net")
        )
    }

    // --- FAVORITES SYSTEM ---

    private val syncStorageLock = Any()

    private fun getLongMap(prefKey: String): MutableMap<String, Long> {
        val json = prefs.getString(prefKey, null) ?: return HashMap()
        return try {
            val type = object : TypeToken<Map<String, Long>>() {}.type
            val parsed = gson.fromJson<Map<String, Long>>(json, type) ?: emptyMap()
            HashMap(parsed)
        } catch (_: Exception) {
            HashMap()
        }
    }

    private fun saveLongMap(prefKey: String, map: Map<String, Long>) {
        prefs.edit().putString(prefKey, gson.toJson(map)).apply()
    }

    fun getDismissedRecommendations(): List<DismissedItem> = synchronized(syncStorageLock) {
        val json = prefs.getString("dismissed_recommendations_v1", null) ?: return emptyList()
        return try {
            val type = object : TypeToken<List<DismissedItem>>() {}.type
            gson.fromJson(json, type) ?: emptyList()
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun dismissRecommendation(item: ContentItem) = synchronized(syncStorageLock) {
        val current = getDismissedRecommendations().toMutableList()
        if (current.none { it.id == item.id || it.detailUrl == item.detailUrl }) {
            current.add(
                DismissedItem(
                    id = item.id,
                    title = item.title,
                    category = item.category,
                    detailUrl = item.detailUrl
                )
            )
            prefs.edit().putString("dismissed_recommendations_v1", gson.toJson(current)).apply()
        }
    }

    fun getFavoriteItems(): List<ContentItem> {
        val json = prefs.getString("favorites_items_list", null) ?: return emptyList()
        return try {
            val type = object : TypeToken<List<ContentItem?>>() {}.type
            (gson.fromJson<List<ContentItem?>>(json, type) ?: emptyList())
                .filterNotNull()
                .map { it.sanitized() }
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun getFavoriteAddedTimestamps(): Map<String, Long> = synchronized(syncStorageLock) {
        getLongMap("favorites_added_ts_v1")
    }

    fun getSavedAddedTimestamps(): Map<String, Long> = synchronized(syncStorageLock) {
        getLongMap("saved_added_ts_v1")
    }

    fun toggleFavorite(item: ContentItem): Boolean = synchronized(syncStorageLock) {
        val current = getFavoriteItems().toMutableList()
        val targetKey = WatchProgressHelper.extractContentKey(item.detailUrl)
            .ifBlank { item.detailUrl.trim().lowercase(Locale.ROOT) }
        val existingIndex = current.indexOfFirst {
            it.detailUrl == item.detailUrl ||
                (targetKey.isNotBlank() && WatchProgressHelper.extractContentKey(it.detailUrl) == targetKey)
        }
        val now = System.currentTimeMillis()
        val addedMap = getLongMap("favorites_added_ts_v1")
        val deletedMap = getLongMap("favorites_deleted_ts_v1")
        val isNowFavorite: Boolean

        if (existingIndex != -1) {
            current.removeAt(existingIndex)
            isNowFavorite = false
            if (targetKey.isNotBlank()) deletedMap[targetKey] = now
        } else {
            current.add(0, item)
            isNowFavorite = true
            if (targetKey.isNotBlank()) {
                addedMap[targetKey] = now
                deletedMap.remove(targetKey)
            }
        }

        prefs.edit()
            .putString("favorites_items_list", gson.toJson(current))
            .putString("favorites_added_ts_v1", gson.toJson(addedMap))
            .putString("favorites_deleted_ts_v1", gson.toJson(deletedMap))
            .putLong("sync_local_updated_at_v1", now)
            .apply()
        isNowFavorite
    }

    fun isFavorite(detailUrl: String): Boolean {
        val targetKey = WatchProgressHelper.extractContentKey(detailUrl)
        return getFavoriteItems().any {
            it.detailUrl == detailUrl ||
                (targetKey.isNotBlank() && WatchProgressHelper.extractContentKey(it.detailUrl) == targetKey)
        }
    }

    // --- SAVED ITEMS (KAYDETTİKLERİM) ---

    fun getSavedItems(): List<ContentItem> {
        val json = prefs.getString("saved_items_list_v1", null) ?: return emptyList()
        return try {
            val type = object : TypeToken<List<ContentItem?>>() {}.type
            (gson.fromJson<List<ContentItem?>>(json, type) ?: emptyList())
                .filterNotNull()
                .map { it.sanitized() }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun toggleSavedItem(item: ContentItem): Boolean = synchronized(syncStorageLock) {
        val current = getSavedItems().toMutableList()
        val targetKey = WatchProgressHelper.extractContentKey(item.detailUrl)
            .ifBlank { item.detailUrl.trim().lowercase(Locale.ROOT) }
        val existingIndex = current.indexOfFirst {
            it.detailUrl == item.detailUrl ||
                (targetKey.isNotBlank() && WatchProgressHelper.extractContentKey(it.detailUrl) == targetKey)
        }
        val now = System.currentTimeMillis()
        val addedMap = getLongMap("saved_added_ts_v1")
        val deletedMap = getLongMap("saved_deleted_ts_v1")
        val isNowSaved: Boolean
        if (existingIndex != -1) {
            current.removeAt(existingIndex)
            isNowSaved = false
            if (targetKey.isNotBlank()) deletedMap[targetKey] = now
        } else {
            current.add(0, item)
            isNowSaved = true
            if (targetKey.isNotBlank()) {
                addedMap[targetKey] = now
                deletedMap.remove(targetKey)
            }
        }
        prefs.edit()
            .putString("saved_items_list_v1", gson.toJson(current))
            .putString("saved_added_ts_v1", gson.toJson(addedMap))
            .putString("saved_deleted_ts_v1", gson.toJson(deletedMap))
            .putLong("sync_local_updated_at_v1", now)
            .apply()
        isNowSaved
    }

    // --- HIDDEN ITEMS (GİZLENEN İÇERİKLER) ---

    fun getHiddenItems(): List<ContentItem> {
        val json = prefs.getString("hidden_items_list_v1", null) ?: return emptyList()
        return try {
            val type = object : TypeToken<List<ContentItem?>>() {}.type
            (gson.fromJson<List<ContentItem?>>(json, type) ?: emptyList())
                .filterNotNull()
                .map { it.sanitized() }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun toggleHiddenItem(item: ContentItem): Boolean = synchronized(syncStorageLock) {
        val current = getHiddenItems().toMutableList()
        val existingIndex = current.indexOfFirst { existing ->
            HiddenContentHelper.matches(item.detailUrl, item.title, item.year, existing)
        }
        val isNowHidden: Boolean
        if (existingIndex != -1) {
            current.removeAt(existingIndex)
            isNowHidden = false
        } else {
            current.add(0, item)
            isNowHidden = true
        }
        prefs.edit()
            .putString("hidden_items_list_v1", gson.toJson(current))
            .apply()
        isNowHidden
    }

    fun unhideItem(item: ContentItem) = synchronized(syncStorageLock) {
        val updated = getHiddenItems().filterNot { existing ->
            HiddenContentHelper.matches(item.detailUrl, item.title, item.year, existing)
        }
        prefs.edit()
            .putString("hidden_items_list_v1", gson.toJson(updated))
            .apply()
    }

    fun clearAllHiddenItems() = synchronized(syncStorageLock) {
        prefs.edit().remove("hidden_items_list_v1").apply()
    }

    // --- DOWNLOADED ITEMS (İNDİRDİKLERİM) ---

    fun getDownloadedItems(): List<DownloadedItem> {
        val json = prefs.getString("downloaded_items_list_v1", null) ?: return emptyList()
        return try {
            val type = object : TypeToken<List<DownloadedItem>>() {}.type
            (gson.fromJson<List<DownloadedItem>>(json, type) ?: emptyList())
                .sortedByDescending { it.downloadedAt }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun addOrUpdateDownload(item: DownloadedItem): Boolean {
        val current = getDownloadedItems().toMutableList()
        val targetKey = WatchProgressHelper.extractContentKey(item.episodeUrl, item.detailUrl)
        val existingIndex = current.indexOfFirst {
            it.id == item.id ||
                (targetKey.isNotBlank() && WatchProgressHelper.extractContentKey(it.episodeUrl, it.detailUrl) == targetKey)
        }
        val isNew = existingIndex == -1
        if (existingIndex != -1) {
            current[existingIndex] = item
        } else {
            current.add(0, item)
        }
        prefs.edit().putString("downloaded_items_list_v1", gson.toJson(current)).apply()
        return isNew
    }

    fun removeDownloadedItem(id: String) {
        val updated = getDownloadedItems().filterNot { it.id == id }
        prefs.edit().putString("downloaded_items_list_v1", gson.toJson(updated)).apply()
    }

    // --- ACCOUNT (HESAP) & DEVICE IDENTITY ---

    @SuppressLint("HardwareIds")
    fun getOrCreateLocalDeviceId(): String = synchronized(syncStorageLock) {
        val androidId = runCatching {
            Settings.Secure.getString(appContext.contentResolver, Settings.Secure.ANDROID_ID)?.trim().orEmpty()
        }.getOrDefault("")

        val isStableAndroidId = androidId.length >= 6 &&
            !androidId.equals("9774d56d682e549c", ignoreCase = true) &&
            !androidId.all { it == '0' }

        val storedPrimary = prefs.getString(LOCAL_DEVICE_ID_KEY, null)?.trim().orEmpty()
        val storedBackup = playbackBackupPrefs.getString(LOCAL_DEVICE_ID_KEY, null)?.trim().orEmpty()

        val resolvedId = if (isStableAndroidId) {
            val digest = MessageDigest.getInstance("SHA-256")
                .digest("falcontv_device_v2:$androidId".toByteArray(Charsets.UTF_8))
            val hex = digest.joinToString("") { "%02x".format(it) }.take(16)
            "dev_$hex"
        } else {
            storedPrimary.ifBlank { storedBackup }.ifBlank {
                "dev_${UUID.randomUUID().toString().replace("-", "").take(16)}"
            }
        }

        // If migrating from an old random UUID to the stable deterministic ID, record the old UUID so
        // it gets cleaned up from both local and cloud paired device lists.
        val legacyIdsToRetire = buildList {
            if (storedPrimary.isNotBlank() && storedPrimary != resolvedId) add(storedPrimary)
            if (storedBackup.isNotBlank() && storedBackup != resolvedId) add(storedBackup)
        }
        if (legacyIdsToRetire.isNotEmpty()) {
            val retired = getRetiredLocalDeviceIdsInternal().toMutableSet()
            retired.addAll(legacyIdsToRetire)
            prefs.edit().putStringSet(RETIRED_LOCAL_DEVICE_IDS_KEY, retired).apply()
            playbackBackupPrefs.edit().putStringSet(RETIRED_LOCAL_DEVICE_IDS_KEY, retired).apply()

            val deletedMap = getLongMap(PAIRED_DEVICES_DELETED_TS_KEY).toMutableMap()
            val now = System.currentTimeMillis()
            legacyIdsToRetire.forEach { oldId -> deletedMap[oldId] = now }
            prefs.edit().putString(PAIRED_DEVICES_DELETED_TS_KEY, gson.toJson(deletedMap)).apply()
        }

        if (storedPrimary != resolvedId) {
            prefs.edit().putString(LOCAL_DEVICE_ID_KEY, resolvedId).apply()
        }
        if (storedBackup != resolvedId) {
            playbackBackupPrefs.edit().putString(LOCAL_DEVICE_ID_KEY, resolvedId).apply()
        }
        resolvedId
    }

    fun getRetiredLocalDeviceIds(): Set<String> = synchronized(syncStorageLock) {
        getRetiredLocalDeviceIdsInternal()
    }

    private fun getRetiredLocalDeviceIdsInternal(): Set<String> {
        val primary = prefs.getStringSet(RETIRED_LOCAL_DEVICE_IDS_KEY, emptySet()).orEmpty()
        val backup = playbackBackupPrefs.getStringSet(RETIRED_LOCAL_DEVICE_IDS_KEY, emptySet()).orEmpty()
        return (primary + backup).filter { it.isNotBlank() }.toSet()
    }

    fun getOrCreateLocalPairingCode(): String {
        val existing = prefs.getString("local_pairing_code_v1", null)?.trim().orEmpty()
        if (AccountHelper.isValidPairingCode(existing)) {
            return AccountHelper.formatPairingCode(existing)
        }
        return regenerateLocalPairingCode()
    }

    fun regenerateLocalPairingCode(): String {
        val fresh = AccountHelper.generatePairingCode()
        prefs.edit().putString("local_pairing_code_v1", fresh).apply()
        return fresh
    }

    fun getUserAccount(): UserAccount {
        val json = prefs.getString("user_account_v1", null) ?: return UserAccount()
        return try {
            val parsed = gson.fromJson(json, UserAccount::class.java) ?: return UserAccount()
            @Suppress("USELESS_ELVIS")
            parsed.copy(
                authMethod = parsed.authMethod ?: AccountAuthMethod.NONE,
                email = parsed.email ?: "",
                displayName = parsed.displayName ?: "",
                pairingCode = parsed.pairingCode ?: "",
                syncChannelId = parsed.syncChannelId ?: "",
                syncSecretKeyBase64 = parsed.syncSecretKeyBase64 ?: "",
                cloudSyncUrl = parsed.cloudSyncUrl ?: "",
                lastSyncSummary = parsed.lastSyncSummary ?: ""
            )
        } catch (_: Exception) {
            UserAccount()
        }
    }

    fun saveUserAccount(account: UserAccount) {
        prefs.edit().putString("user_account_v1", gson.toJson(account)).apply()
    }

    fun clearUserAccount() {
        prefs.edit().remove("user_account_v1").apply()
    }

    // --- PAIRED DEVICES (EŞLEŞTİRİLMİŞ CİHAZLAR) ---

    fun getPairedDevices(): List<PairedDevice> = synchronized(syncStorageLock) {
        val json = prefs.getString(PAIRED_DEVICES_KEY, null) ?: return@synchronized emptyList()
        return@synchronized try {
            val type = object : TypeToken<List<PairedDevice>>() {}.type
            val rawList = gson.fromJson<List<PairedDevice>>(json, type) ?: emptyList()
            val localId = getOrCreateLocalDeviceId()
            val retiredIds = getRetiredLocalDeviceIdsInternal()
            val deletedMap = getLongMap(PAIRED_DEVICES_DELETED_TS_KEY)
            val sanitized = rawList.map { dev ->
                @Suppress("USELESS_ELVIS")
                dev.copy(
                    id = if (dev.id == "current_device") localId else (dev.id ?: ""),
                    name = dev.name ?: "Cihaz",
                    deviceType = dev.deviceType ?: "Android",
                    pairingCode = dev.pairingCode ?: "",
                    lastHost = dev.lastHost ?: "",
                    isCurrentDevice = dev.id == localId || dev.id == "current_device"
                )
            }
            val deduped = SyncMerger.deduplicatePairedDevices(
                devices = sanitized,
                localDeviceId = localId,
                retiredDeviceIds = retiredIds,
                deletedAtById = deletedMap
            )
            if (deduped.size != rawList.size || deduped != sanitized) {
                prefs.edit().putString(PAIRED_DEVICES_KEY, gson.toJson(deduped)).apply()
            }
            deduped
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun savePairedDevices(devices: List<PairedDevice>) = synchronized(syncStorageLock) {
        val localId = getOrCreateLocalDeviceId()
        val deduped = SyncMerger.deduplicatePairedDevices(
            devices = devices,
            localDeviceId = localId,
            retiredDeviceIds = getRetiredLocalDeviceIdsInternal(),
            deletedAtById = getLongMap(PAIRED_DEVICES_DELETED_TS_KEY)
        )
        prefs.edit().putString(PAIRED_DEVICES_KEY, gson.toJson(deduped)).apply()
    }

    fun addOrUpdatePairedDevice(device: PairedDevice) = synchronized(syncStorageLock) {
        val localId = getOrCreateLocalDeviceId()
        val normalizedIncoming = device.copy(
            id = if (device.id == "current_device" || device.isCurrentDevice) localId else device.id.trim(),
            isCurrentDevice = device.isCurrentDevice || device.id == localId || device.id == "current_device"
        )
        val current = getPairedDevices().toMutableList()
        val incomingSig = SyncMerger.normalizeDeviceSignature(normalizedIncoming.name, normalizedIncoming.deviceType)
        val idx = current.indexOfFirst { existing ->
            existing.id == normalizedIncoming.id ||
                (incomingSig.isNotBlank() &&
                    SyncMerger.normalizeDeviceSignature(existing.name, existing.deviceType) == incomingSig) ||
                (normalizedIncoming.pairingCode.isNotBlank() && !normalizedIncoming.isCurrentDevice &&
                    !existing.isCurrentDevice &&
                    existing.pairingCode.equals(normalizedIncoming.pairingCode, ignoreCase = true))
        }
        if (idx >= 0) {
            val existing = current[idx]
            current[idx] = normalizedIncoming.copy(
                id = if (normalizedIncoming.isCurrentDevice) localId else normalizedIncoming.id.ifBlank { existing.id },
                name = normalizedIncoming.name.ifBlank { existing.name },
                deviceType = normalizedIncoming.deviceType.ifBlank { existing.deviceType },
                pairingCode = normalizedIncoming.pairingCode.ifBlank { existing.pairingCode },
                lastHost = normalizedIncoming.lastHost.ifBlank { existing.lastHost },
                lastPort = if (normalizedIncoming.lastPort > 0) normalizedIncoming.lastPort else existing.lastPort,
                pairedAt = maxOf(normalizedIncoming.pairedAt, existing.pairedAt),
                lastSyncedAt = maxOf(normalizedIncoming.lastSyncedAt, existing.lastSyncedAt)
            )
        } else {
            current.add(0, normalizedIncoming)
        }
        val deduped = SyncMerger.deduplicatePairedDevices(
            devices = current,
            localDeviceId = localId,
            retiredDeviceIds = getRetiredLocalDeviceIdsInternal(),
            deletedAtById = getLongMap(PAIRED_DEVICES_DELETED_TS_KEY)
        )
        prefs.edit().putString(PAIRED_DEVICES_KEY, gson.toJson(deduped)).apply()
    }

    fun removePairedDevice(deviceId: String) = synchronized(syncStorageLock) {
        val cleanId = deviceId.trim()
        val updated = getPairedDevices().filterNot { it.id == cleanId }
        val deletedMap = getLongMap(PAIRED_DEVICES_DELETED_TS_KEY).toMutableMap()
        val now = System.currentTimeMillis()
        if (cleanId.isNotBlank()) {
            deletedMap[cleanId] = now
        }
        prefs.edit()
            .putString(PAIRED_DEVICES_KEY, gson.toJson(updated))
            .putString(PAIRED_DEVICES_DELETED_TS_KEY, gson.toJson(deletedMap))
            .putLong("sync_local_updated_at_v1", now)
            .apply()
    }

    // --- CROSS-DEVICE SYNC SNAPSHOT EXPORT / APPLY ---

    fun markSyncLocalUpdated(now: Long = System.currentTimeMillis()) = synchronized(syncStorageLock) {
        val prevSync = prefs.getLong("sync_local_updated_at_v1", 0L)
        prefs.edit().putLong("sync_local_updated_at_v1", maxOf(prevSync, now)).apply()
    }

    fun exportSyncSnapshot(deviceName: String, deviceType: String): SyncSnapshot = synchronized(syncStorageLock) {
        migrateLegacyM3uIdsIfNeeded()
        val localId = getOrCreateLocalDeviceId()
        // Never fabricate System.currentTimeMillis() on untouched installs; leave 0L so cloud data wins.
        val updatedAt = prefs.getLong("sync_local_updated_at_v1", 0L)
        val syncableRepos = getSavedRepositories().filter { SyncMerger.isSyncableSavedRepoUrl(it.url) }
        val activeUrl = getSavedJsonUrl().takeIf { SyncMerger.isSyncableSavedRepoUrl(it) }.orEmpty()
        val account = getUserAccount()
        val isSignedInAccount = account.isSignedIn && account.syncChannelId.isNotBlank()
        SyncSnapshot(
            schemaVersion = SyncSnapshot.CURRENT_SCHEMA_VERSION,
            deviceId = localId,
            deviceName = deviceName,
            deviceType = deviceType,
            updatedAt = updatedAt,
            favorites = getFavoriteItems(),
            favoriteAddedAt = getLongMap("favorites_added_ts_v1"),
            favoriteDeletedAt = getLongMap("favorites_deleted_ts_v1"),
            savedItems = getSavedItems(),
            savedAddedAt = getLongMap("saved_added_ts_v1"),
            savedDeletedAt = getLongMap("saved_deleted_ts_v1"),
            watchProgress = getAllWatchProgress(),
            watchProgressDeletedAt = getLongMap("watch_progress_deleted_ts_v1"),
            customSiteProviders = getCustomSiteProviders(),
            domainOverrides = getDomainOverrides(),
            nameOverrides = getNameOverrides(),
            pairedDevices = getPairedDevices(),
            pairedDevicesDeletedAt = getLongMap(PAIRED_DEVICES_DELETED_TS_KEY),
            userM3uPlaylists = getUserM3uPlaylistsForSync(),
            userM3uPlaylistsDeletedAt = getLongMap("user_m3u_deleted_ts_v1"),
            epgSources = epgManager.getSources(),
            epgSourcesDeletedAt = epgManager.getSourcesDeletedAt(),
            savedRepositories = syncableRepos,
            savedRepositoriesAddedAt = getLongMap("saved_repos_added_ts_v1"),
            savedRepositoriesDeletedAt = getLongMap("saved_repos_deleted_ts_v1"),
            activeRepositoryUrl = activeUrl,
            m3uExclusions = getM3uExclusionsMapInternal(),
            m3uExclusionsRestoredAt = prefs.getLong(M3U_EXCLUSIONS_RESTORED_AT_KEY, 0L),
            hiddenDefaultLiveChannelKeys = getHiddenDefaultLiveChannelKeysInternal(),
            hiddenDefaultLiveChannelDeletedAt = getLongMap(HIDDEN_DEFAULT_LIVE_CHANNEL_DELETED_TS_KEY),
            hiddenDefaultLiveChannelRestoredAt = prefs.getLong(HIDDEN_DEFAULT_LIVE_CHANNEL_RESTORED_AT_KEY, 0L),
            liveTvChannelOrderMap = getLiveTvChannelOrderMapInternal(),
            liveTvChannelOrderUpdatedAt = prefs.getLong(LIVE_TV_CHANNEL_ORDER_UPDATED_AT_KEY, 0L),
            liveTvChannelOrderCategoryUpdatedAt = getLongMap(LIVE_TV_CHANNEL_ORDER_CAT_UPDATED_AT_KEY),
            liveTvCategoryOrder = getLiveTvCategoryOrderInternal(),
            liveTvCategoryOrderUpdatedAt = prefs.getLong(LIVE_TV_CATEGORY_ORDER_UPDATED_AT_KEY, 0L),
            liveTvFolderRenameMap = getLiveTvFolderRenameMapInternal(),
            liveTvFolderRenameUpdatedAt = prefs.getLong(LIVE_TV_FOLDER_RENAME_UPDATED_AT_KEY, 0L),
            liveTvFolderOrder = getLiveTvFolderOrderInternal(),
            liveTvFolderOrderUpdatedAt = prefs.getLong(LIVE_TV_FOLDER_ORDER_UPDATED_AT_KEY, 0L),
            hiddenLiveTvFolders = getHiddenLiveTvFoldersInternal(),
            hiddenLiveTvFoldersUpdatedAt = prefs.getLong(HIDDEN_LIVE_TV_FOLDERS_UPDATED_AT_KEY, 0L),
            appSettings = getAppSettings(),
            appSettingsUpdatedAt = getAppSettingsUpdatedAt(),
            playbackSettings = getPlaybackSettings(),
            playbackSettingsUpdatedAt = getPlaybackSettingsUpdatedAt(),
            omdbApiKey = if (isSignedInAccount) getOmdbApiKey() else "",
            omdbApiKeyUpdatedAt = if (isSignedInAccount) getOmdbApiKeyUpdatedAt() else 0L
        )
    }

    fun applyMergedSyncSnapshot(rawMerged: SyncSnapshot) = synchronized(syncStorageLock) {
        migrateLegacyM3uIdsIfNeeded()
        val merged = SyncMerger.sanitizeSnapshot(rawMerged)
        val mergedPlaylists = merged.userM3uPlaylists.toMutableList()
        val deletedM3uMap = merged.userM3uPlaylistsDeletedAt

        // Ensure any custom M3U / Xtream repository synced from "Depo Ekleme" is also active in Live TV M3U playlists
        val defaultRepoKeys = getDefaultSavedRepos().map { SyncMerger.canonicalSavedRepoKey(it.url) }.toSet()
        val existingPlaylistUrlKeys = mergedPlaylists
            .mapNotNull { M3uPlaylistParser.normalizeM3uUrlKey(it.sourceUrl).takeIf { u -> u.isNotEmpty() } }
            .toMutableSet()

        merged.savedRepositories.orEmpty().forEach { repo ->
            val cleanUrl = repo.url.trim()
            val normalizedUrl = M3uPlaylistParser.normalizeM3uSourceUrl(cleanUrl)
            val urlKey = SyncMerger.canonicalSavedRepoKey(cleanUrl)
            val normM3uKey = M3uPlaylistParser.normalizeM3uUrlKey(normalizedUrl)
            if (urlKey !in defaultRepoKeys &&
                normM3uKey !in existingPlaylistUrlKeys &&
                SyncMerger.isSyncableSavedRepoUrl(cleanUrl) &&
                M3uPlaylistParser.isLikelyM3uUrl(cleanUrl)
            ) {
                val repoAddTs = merged.savedRepositoriesAddedAt.orEmpty()[urlKey] ?: merged.updatedAt
                val m3uDelTs = maxOf(
                    deletedM3uMap["url:$urlKey"] ?: 0L,
                    deletedM3uMap["url:$normM3uKey"] ?: 0L
                )
                if (repoAddTs >= m3uDelTs) {
                    existingPlaylistUrlKeys.add(normM3uKey)
                    val deterministicId = if (normalizedUrl.isNotBlank()) {
                        M3uPlaylistParser.canonicalM3uPlaylistId(normalizedUrl)
                    } else {
                        "repo_${repo.id}"
                    }
                    mergedPlaylists.add(
                        UserM3uPlaylist(
                            id = deterministicId,
                            name = repo.title.ifBlank { M3uPlaylistParser.derivePlaylistNameFromUrl(normalizedUrl) },
                            sourceUrl = normalizedUrl,
                            rawContent = "",
                            channelCount = 0,
                            enabled = true,
                            addedAt = repoAddTs,
                            lastUpdatedAt = repoAddTs
                        )
                    )
                }
            }
        }

        val currentPlaylists = getUserM3uPlaylists()
        val existingById = currentPlaylists.associateBy { it.id }
        val existingByUrl = currentPlaylists
            .mapNotNull { pl ->
                M3uPlaylistParser.normalizeM3uUrlKey(pl.sourceUrl)
                    .takeIf { it.isNotBlank() }
                    ?.let { it to pl }
            }
            .toMap()
        val payloadsToCache = ArrayList<Pair<UserM3uPlaylist, String>>()
        val restoredPlaylists = mergedPlaylists.map { incoming ->
            val existing = existingById[incoming.id]
                ?: existingByUrl[M3uPlaylistParser.normalizeM3uUrlKey(incoming.sourceUrl)]
            val effectiveRaw = when {
                incoming.rawContent.isNotBlank() -> incoming.rawContent
                existing != null && existing.rawContent.isNotBlank() -> existing.rawContent
                else -> ""
            }
            if (!incoming.isRemoteUrl && effectiveRaw.isNotBlank()) {
                payloadsToCache.add(incoming to effectiveRaw)
            }
            // Keep SharedPreferences lightweight (< 150 KB per playlist); full channel list lives in compressed file cache
            val prefsRaw = when {
                incoming.isRemoteUrl -> ""
                effectiveRaw.length > 150_000 -> ""
                else -> effectiveRaw
            }
            incoming.copy(rawContent = prefsRaw)
        }

        val localId = getOrCreateLocalDeviceId()
        val dedupedDevices = SyncMerger.deduplicatePairedDevices(
            devices = merged.pairedDevices,
            localDeviceId = localId,
            retiredDeviceIds = getRetiredLocalDeviceIdsInternal(),
            deletedAtById = merged.pairedDevicesDeletedAt.orEmpty()
        )

        val editor = prefs.edit()
            .putString("favorites_items_list", gson.toJson(merged.favorites))
            .putString("favorites_added_ts_v1", gson.toJson(merged.favoriteAddedAt))
            .putString("favorites_deleted_ts_v1", gson.toJson(merged.favoriteDeletedAt))
            .putString("saved_items_list_v1", gson.toJson(merged.savedItems))
            .putString("saved_added_ts_v1", gson.toJson(merged.savedAddedAt))
            .putString("saved_deleted_ts_v1", gson.toJson(merged.savedDeletedAt))
            .putString("watch_progress_list_v1", gson.toJson(merged.watchProgress))
            .putString("watch_progress_deleted_ts_v1", gson.toJson(merged.watchProgressDeletedAt))
            .putString(PAIRED_DEVICES_KEY, gson.toJson(dedupedDevices))
            .putString(PAIRED_DEVICES_DELETED_TS_KEY, gson.toJson(merged.pairedDevicesDeletedAt.orEmpty()))
            .putString("user_m3u_playlists_v1", gson.toJson(restoredPlaylists))
            .putString("user_m3u_deleted_ts_v1", gson.toJson(deletedM3uMap))
            .putLong("sync_local_updated_at_v1", merged.updatedAt)

        val incomingRepos = merged.savedRepositories.orEmpty()
        val incomingReposDeleted = merged.savedRepositoriesDeletedAt.orEmpty()
        if (incomingRepos.isNotEmpty() || incomingReposDeleted.isNotEmpty()) {
            val localDeviceOnlyRepos = getSavedRepositories().filter { !SyncMerger.isSyncableSavedRepoUrl(it.url) }
            val combinedRepos = incomingRepos + localDeviceOnlyRepos
            editor
                .putString("saved_repositories_list", gson.toJson(combinedRepos))
                .putString("saved_repos_added_ts_v1", gson.toJson(merged.savedRepositoriesAddedAt.orEmpty()))
                .putString("saved_repos_deleted_ts_v1", gson.toJson(incomingReposDeleted))
            val activeRepo = merged.activeRepositoryUrl.orEmpty()
            if (activeRepo.isNotBlank() && !getSavedJsonUrl().startsWith("file://", ignoreCase = true)) {
                editor.putString("active_json_url", activeRepo)
            }
        }

        val cleanedExclusions = merged.m3uExclusions.filterValues {
            it.totalExcludedCount > 0 || it.restoredAt > 0L
        }
        if (cleanedExclusions.isNotEmpty()) {
            editor.putString("user_m3u_exclusions_v1", gson.toJson(cleanedExclusions))
        } else if (merged.m3uExclusionsRestoredAt > 0L) {
            editor.remove("user_m3u_exclusions_v1")
        }
        if (merged.m3uExclusionsRestoredAt > 0L) {
            editor.putLong(M3U_EXCLUSIONS_RESTORED_AT_KEY, merged.m3uExclusionsRestoredAt)
        }

        if (merged.hiddenDefaultLiveChannelKeys.isNotEmpty() ||
            merged.hiddenDefaultLiveChannelDeletedAt.isNotEmpty() ||
            merged.hiddenDefaultLiveChannelRestoredAt > 0L
        ) {
            if (merged.hiddenDefaultLiveChannelKeys.isNotEmpty()) {
                editor.putStringSet("hidden_default_live_channel_keys", merged.hiddenDefaultLiveChannelKeys)
            } else {
                editor.remove("hidden_default_live_channel_keys")
            }
            editor.putString(
                HIDDEN_DEFAULT_LIVE_CHANNEL_DELETED_TS_KEY,
                gson.toJson(merged.hiddenDefaultLiveChannelDeletedAt)
            )
            if (merged.hiddenDefaultLiveChannelRestoredAt > 0L) {
                editor.putLong(
                    HIDDEN_DEFAULT_LIVE_CHANNEL_RESTORED_AT_KEY,
                    merged.hiddenDefaultLiveChannelRestoredAt
                )
            }
        }

        if (merged.liveTvChannelOrderMap.isNotEmpty() ||
            merged.liveTvChannelOrderUpdatedAt > 0L ||
            merged.liveTvChannelOrderCategoryUpdatedAt.isNotEmpty()
        ) {
            editor.putString("live_tv_channel_order_map_v1", gson.toJson(merged.liveTvChannelOrderMap))
            if (merged.liveTvChannelOrderUpdatedAt > 0L) {
                editor.putLong(LIVE_TV_CHANNEL_ORDER_UPDATED_AT_KEY, merged.liveTvChannelOrderUpdatedAt)
            }
            if (merged.liveTvChannelOrderCategoryUpdatedAt.isNotEmpty()) {
                editor.putString(
                    LIVE_TV_CHANNEL_ORDER_CAT_UPDATED_AT_KEY,
                    gson.toJson(merged.liveTvChannelOrderCategoryUpdatedAt)
                )
            }
        }

        if (merged.liveTvFolderRenameMap.isNotEmpty() || merged.liveTvFolderRenameUpdatedAt > 0L) {
            if (merged.liveTvFolderRenameMap.isNotEmpty()) {
                editor.putString(LIVE_TV_FOLDER_RENAME_MAP_KEY, gson.toJson(merged.liveTvFolderRenameMap))
            } else {
                editor.remove(LIVE_TV_FOLDER_RENAME_MAP_KEY)
            }
            if (merged.liveTvFolderRenameUpdatedAt > 0L) {
                editor.putLong(LIVE_TV_FOLDER_RENAME_UPDATED_AT_KEY, merged.liveTvFolderRenameUpdatedAt)
            }
        }

        val effectiveMergedFolderOrder = merged.liveTvFolderOrder.ifEmpty { merged.liveTvCategoryOrder }
        val effectiveMergedFolderOrderTs = maxOf(
            merged.liveTvFolderOrderUpdatedAt,
            merged.liveTvCategoryOrderUpdatedAt
        )
        if (effectiveMergedFolderOrder.isNotEmpty() || effectiveMergedFolderOrderTs > 0L) {
            val serializedOrder = gson.toJson(effectiveMergedFolderOrder)
            editor.putString(LIVE_TV_FOLDER_ORDER_KEY, serializedOrder)
            editor.putString("live_tv_category_order_v1", serializedOrder)
            if (effectiveMergedFolderOrderTs > 0L) {
                editor.putLong(LIVE_TV_FOLDER_ORDER_UPDATED_AT_KEY, effectiveMergedFolderOrderTs)
                editor.putLong(LIVE_TV_CATEGORY_ORDER_UPDATED_AT_KEY, effectiveMergedFolderOrderTs)
            }
        }

        if (merged.hiddenLiveTvFolders.isNotEmpty() || merged.hiddenLiveTvFoldersUpdatedAt > 0L) {
            if (merged.hiddenLiveTvFolders.isNotEmpty()) {
                editor.putStringSet(HIDDEN_LIVE_TV_FOLDERS_KEY, merged.hiddenLiveTvFolders)
            } else {
                editor.remove(HIDDEN_LIVE_TV_FOLDERS_KEY)
            }
            if (merged.hiddenLiveTvFoldersUpdatedAt > 0L) {
                editor.putLong(HIDDEN_LIVE_TV_FOLDERS_UPDATED_AT_KEY, merged.hiddenLiveTvFoldersUpdatedAt)
            }
        }

        merged.appSettings?.let { incomingApp ->
            val normalizedApp = incomingApp.normalized()
            val resolvedAppTs = merged.appSettingsUpdatedAt.takeIf { it > 0L }
                ?: getAppSettingsUpdatedAt()
            editor.putString(APP_SETTINGS_KEY, gson.toJson(normalizedApp))
            if (resolvedAppTs > 0L) {
                editor.putLong(APP_SETTINGS_UPDATED_AT_KEY, resolvedAppTs)
            }
        }

        editor.apply()

        merged.playbackSettings?.let { incomingPlayback ->
            val normalizedPlayback = incomingPlayback.normalized()
            val resolvedTs = merged.playbackSettingsUpdatedAt.takeIf { it > 0L }
                ?: getPlaybackSettingsUpdatedAt()
            persistPlaybackSettings(normalizedPlayback, resolvedTs, markSyncUpdated = false)
        }

        val incomingOmdbKey = merged.omdbApiKey.orEmpty().trim()
        val incomingOmdbTs = merged.omdbApiKeyUpdatedAt
        if (incomingOmdbTs > 0L || incomingOmdbKey.isNotBlank()) {
            val resolvedOmdbTs = incomingOmdbTs.takeIf { it > 0L } ?: getOmdbApiKeyUpdatedAt()
            persistOmdbApiKey(
                apiKey = incomingOmdbKey,
                updatedAt = resolvedOmdbTs,
                markSyncUpdated = false
            )
        }

        // Ensure local/inline M3U playlists synced from another device immediately populate cached channels
        payloadsToCache.forEach { (playlist, rawText) ->
            val cached = getCachedM3uChannels(playlist.id)
            if (cached.isEmpty() || (playlist.channelCount > 0 && cached.size != playlist.channelCount)) {
                val parsed = M3uPlaylistParser.parse(rawText, playlist.id, playlist.name)
                if (parsed.isNotEmpty()) {
                    saveCachedM3uChannels(playlist.id, parsed)
                }
            }
        }

        epgManager.applySyncedSources(
            sources = merged.epgSources,
            deletedAt = merged.epgSourcesDeletedAt
        )

        saveCustomSiteProviders(merged.customSiteProviders)
        saveDomainOverrides(merged.domainOverrides)
        saveNameOverrides(merged.nameOverrides)
    }

    // --- ONE-TIME MIGRATION: CANONICAL M3U PLAYLIST & CHANNEL IDS ---

    fun migrateLegacyM3uIdsIfNeeded() = synchronized(syncStorageLock) {
        if (m3uIdsMigrated) return@synchronized
        if (prefs.getInt(M3U_CANONICAL_ID_MIGRATION_VERSION_KEY, 0) >= CURRENT_M3U_ID_MIGRATION_VERSION) {
            m3uIdsMigrated = true
            return@synchronized
        }

        val rawJson = prefs.getString("user_m3u_playlists_v1", null)
        val storedLists = try {
            if (rawJson != null) {
                val type = object : TypeToken<List<UserM3uPlaylist?>>() {}.type
                (gson.fromJson<List<UserM3uPlaylist?>>(rawJson, type) ?: emptyList())
                    .filterNotNull()
                    .map { SyncMerger.sanitizeUserM3uPlaylist(it) }
            } else emptyList()
        } catch (_: Exception) {
            emptyList()
        }
        val remoteLists = remoteConfig.getRemoteM3uLists()
        val deletedMap = getLongMap("user_m3u_deleted_ts_v1")
        val exclusionsMap = getM3uExclusionsMapInternal()
        val channelOrderMap = getLiveTvChannelOrderMapInternal()

        val playlistIdRemap = LinkedHashMap<String, String>()
        val channelIdRemap = LinkedHashMap<String, String>()
        val sha256 = runCatching { MessageDigest.getInstance("SHA-256") }.getOrNull()
        val processedCacheCanonicalIds = HashSet<String>()

        fun migrateUrlPlaylistCache(oldIds: Collection<String>, rawSourceUrl: String) {
            val normalizedUrl = M3uPlaylistParser.normalizeM3uSourceUrl(rawSourceUrl)
            if (normalizedUrl.isBlank()) return
            val canonicalId = M3uPlaylistParser.canonicalM3uPlaylistId(normalizedUrl)
            val candidateIds = LinkedHashSet<String>()
            oldIds.forEach { oldId ->
                if (oldId.isNotBlank()) {
                    candidateIds.add(oldId)
                    if (oldId != canonicalId) {
                        playlistIdRemap[oldId] = canonicalId
                    }
                }
            }
            candidateIds.add(canonicalId)

            var chosenSourceChannels: List<LiveTvChannel> = emptyList()
            for (candId in candidateIds) {
                val cached = getCachedM3uChannels(candId)
                if (cached.isNotEmpty()) {
                    cached.forEachIndexed { idx, ch ->
                        if (ch.streamUrl.isNotBlank()) {
                            val newChId = M3uPlaylistParser.buildStableChannelId(
                                playlistId = canonicalId,
                                streamUrl = ch.streamUrl,
                                index = idx,
                                sha256 = sha256,
                                sourceUrl = normalizedUrl
                            )
                            if (ch.id.isNotBlank() && ch.id != newChId) {
                                channelIdRemap[ch.id] = newChId
                            }
                        }
                    }
                    if (chosenSourceChannels.isEmpty()) {
                        chosenSourceChannels = cached
                    }
                }
            }

            if (chosenSourceChannels.isNotEmpty() && processedCacheCanonicalIds.add(canonicalId)) {
                var needsCacheRewrite = !m3uCacheFileFor(canonicalId).exists()
                val updatedChannels = chosenSourceChannels.mapIndexed { idx, ch ->
                    if (ch.streamUrl.isNotBlank()) {
                        val newChId = M3uPlaylistParser.buildStableChannelId(
                            playlistId = canonicalId,
                            streamUrl = ch.streamUrl,
                            index = idx,
                            sha256 = sha256,
                            sourceUrl = normalizedUrl
                        )
                        if (ch.id != newChId || ch.playlistId != canonicalId) {
                            needsCacheRewrite = true
                        }
                        ch.copy(id = newChId, playlistId = canonicalId)
                    } else {
                        ch
                    }
                }
                if (needsCacheRewrite) {
                    saveCachedM3uChannels(canonicalId, updatedChannels)
                }
            }

            for (oldId in candidateIds) {
                if (oldId != canonicalId) {
                    runCatching { m3uCacheFileFor(oldId).delete() }
                    val legacyPrefKey = "user_m3u_channels_$oldId"
                    if (prefs.contains(legacyPrefKey)) {
                        prefs.edit().remove(legacyPrefKey).apply()
                    }
                }
            }
        }

        // Group stored URL playlists by canonical ID so duplicate legacy IDs for the same URL all remap cleanly
        val idsByUrl = LinkedHashMap<String, MutableSet<String>>()
        val sampleUrlByKey = LinkedHashMap<String, String>()
        storedLists.forEach { pl ->
            val key = M3uPlaylistParser.normalizeM3uUrlKey(pl.sourceUrl)
            if (key.isNotBlank()) {
                idsByUrl.getOrPut(key) { LinkedHashSet() }.add(pl.id)
                sampleUrlByKey.putIfAbsent(key, pl.sourceUrl)
            }
        }
        remoteLists.forEach { pl ->
            val key = M3uPlaylistParser.normalizeM3uUrlKey(pl.sourceUrl)
            if (key.isNotBlank()) {
                val bucket = idsByUrl.getOrPut(key) { LinkedHashSet() }
                bucket.add(pl.id)
                val legacyRawUuid = UUID.nameUUIDFromBytes(pl.sourceUrl.trim().toByteArray(Charsets.UTF_8)).toString()
                bucket.add(legacyRawUuid)
                sampleUrlByKey.putIfAbsent(key, pl.sourceUrl)
            }
        }
        for ((urlKey, ids) in idsByUrl) {
            migrateUrlPlaylistCache(ids, sampleUrlByKey[urlKey] ?: urlKey)
        }

        // 1. Rebuild stored user_m3u_playlists_v1 with canonical IDs (keeping local/URL-less playlists intact)
        var storedListsChanged = false
        val dedupedPlaylists = LinkedHashMap<String, UserM3uPlaylist>()
        for (pl in storedLists) {
            val migratedPl = if (pl.sourceUrl.isNotBlank()) {
                val normUrl = M3uPlaylistParser.normalizeM3uSourceUrl(pl.sourceUrl)
                val canonicalId = M3uPlaylistParser.canonicalM3uPlaylistId(normUrl)
                if (pl.id != canonicalId || pl.sourceUrl != normUrl) {
                    storedListsChanged = true
                }
                pl.copy(id = canonicalId, sourceUrl = normUrl)
            } else {
                pl
            }
            val existing = dedupedPlaylists[migratedPl.id]
            if (existing == null) {
                dedupedPlaylists[migratedPl.id] = migratedPl
            } else {
                storedListsChanged = true
                val existingTs = maxOf(existing.lastUpdatedAt, existing.addedAt)
                val incomingTs = maxOf(migratedPl.lastUpdatedAt, migratedPl.addedAt)
                val primary = if (incomingTs > existingTs) migratedPl else existing
                val fallback = if (incomingTs > existingTs) existing else migratedPl
                dedupedPlaylists[migratedPl.id] = primary.copy(
                    channelCount = if (primary.channelCount > 0) primary.channelCount else fallback.channelCount,
                    rawContent = primary.rawContent.ifBlank { fallback.rawContent }
                )
            }
        }

        // 2. Remap user_m3u_deleted_ts_v1 keys
        var deletedMapChanged = false
        val migratedDeletedMap = LinkedHashMap<String, Long>(deletedMap.size)
        for ((k, ts) in deletedMap) {
            val newKey = playlistIdRemap[k] ?: k
            if (newKey != k) deletedMapChanged = true
            migratedDeletedMap[newKey] = maxOf(migratedDeletedMap[newKey] ?: 0L, ts)
        }

        // 3. Remap m3uExclusions playlist keys and channel IDs
        var exclusionsChanged = false
        val migratedExclusions = LinkedHashMap<String, M3uPlaylistExclusions>(exclusionsMap.size)
        for ((pid, ex) in exclusionsMap) {
            val targetPid = playlistIdRemap[pid] ?: pid
            if (targetPid != pid) exclusionsChanged = true

            val remappedChIds = LinkedHashSet<String>(ex.excludedChannelIds.size)
            for (chId in ex.excludedChannelIds) {
                val newChId = channelIdRemap[chId] ?: chId
                if (newChId != chId) exclusionsChanged = true
                remappedChIds.add(newChId)
            }
            val remappedChTs = LinkedHashMap<String, Long>(ex.excludedChannelDeletedAt.size)
            for ((chId, ts) in ex.excludedChannelDeletedAt) {
                val newChId = channelIdRemap[chId] ?: chId
                if (newChId != chId) exclusionsChanged = true
                remappedChTs[newChId] = maxOf(remappedChTs[newChId] ?: 0L, ts)
            }

            val remappedEntry = ex.copy(
                excludedChannelIds = remappedChIds,
                excludedChannelDeletedAt = remappedChTs
            )
            val existing = migratedExclusions[targetPid]
            if (existing == null) {
                migratedExclusions[targetPid] = remappedEntry
            } else {
                exclusionsChanged = true
                val mergedCatTs = LinkedHashMap(existing.excludedCategoryDeletedAt)
                remappedEntry.excludedCategoryDeletedAt.forEach { (cat, ts) ->
                    mergedCatTs[cat] = maxOf(mergedCatTs[cat] ?: 0L, ts)
                }
                val mergedChTs = LinkedHashMap(existing.excludedChannelDeletedAt)
                remappedEntry.excludedChannelDeletedAt.forEach { (chId, ts) ->
                    mergedChTs[chId] = maxOf(mergedChTs[chId] ?: 0L, ts)
                }
                migratedExclusions[targetPid] = M3uPlaylistExclusions(
                    excludedCategories = existing.excludedCategories + remappedEntry.excludedCategories,
                    excludedChannelIds = existing.excludedChannelIds + remappedEntry.excludedChannelIds,
                    excludedCategoryDeletedAt = mergedCatTs,
                    excludedChannelDeletedAt = mergedChTs,
                    restoredAt = maxOf(existing.restoredAt, remappedEntry.restoredAt)
                )
            }
        }

        // 4. Remap liveTvChannelOrderMap channel IDs
        var orderMapChanged = false
        val migratedOrderMap = LinkedHashMap<String, List<String>>(channelOrderMap.size)
        for ((catKey, ids) in channelOrderMap) {
            val remapped = ids.map { id ->
                val mapped = channelIdRemap[id] ?: id
                if (mapped != id) orderMapChanged = true
                mapped
            }.distinct()
            migratedOrderMap[catKey] = remapped
        }

        val editor = prefs.edit()
            .putInt(M3U_CANONICAL_ID_MIGRATION_VERSION_KEY, CURRENT_M3U_ID_MIGRATION_VERSION)
        if (storedListsChanged) {
            editor.putString("user_m3u_playlists_v1", gson.toJson(dedupedPlaylists.values.toList()))
        }
        if (deletedMapChanged) {
            editor.putString("user_m3u_deleted_ts_v1", gson.toJson(migratedDeletedMap))
        }
        if (exclusionsChanged) {
            val cleaned = migratedExclusions.filterValues { it.totalExcludedCount > 0 || it.restoredAt > 0L }
            editor.putString("user_m3u_exclusions_v1", gson.toJson(cleaned))
        }
        if (orderMapChanged) {
            editor.putString("live_tv_channel_order_map_v1", gson.toJson(migratedOrderMap))
        }
        if (storedListsChanged || deletedMapChanged || exclusionsChanged || orderMapChanged) {
            val now = System.currentTimeMillis()
            val prevSync = prefs.getLong("sync_local_updated_at_v1", 0L)
            editor.putLong("sync_local_updated_at_v1", maxOf(prevSync, now))
        }
        editor.apply()
        m3uIdsMigrated = true
    }

    // --- PERSONAL M3U / M3U8 LIVE TV PLAYLISTS ---

    fun getUserM3uPlaylists(): List<UserM3uPlaylist> = synchronized(syncStorageLock) {
        val json = prefs.getString("user_m3u_playlists_v1", null)
        val localLists = try {
            if (json != null) {
                val type = object : TypeToken<List<UserM3uPlaylist?>>() {}.type
                (gson.fromJson<List<UserM3uPlaylist?>>(json, type) ?: emptyList())
                    .filterNotNull()
                    .map { SyncMerger.sanitizeUserM3uPlaylist(it) }
            } else emptyList()
        } catch (_: Exception) {
            emptyList()
        }

        val remoteLists = remoteConfig.getRemoteM3uLists()
        val deletedMap = getLongMap("user_m3u_deleted_ts_v1")

        filterDeletedAndDeduplicateM3uPlaylists(
            localLists = localLists,
            remoteLists = remoteLists,
            deletedMap = deletedMap
        )
    }

    suspend fun syncRemoteConfigNow(): Boolean {
        return remoteConfig.fetchAndSaveConfig()
    }

    fun getRemoteConfigLastUpdateTime(): Long {
        return remoteConfig.getLastUpdateTime()
    }

    private fun getUserM3uPlaylistsForSync(): List<UserM3uPlaylist> {
        // Remote URLs sync by URL; local file / pasted M3U lists serialize compact #EXTM3U up to 350 KB so channels work immediately on other devices
        return getUserM3uPlaylists().map { playlist ->
            when {
                playlist.isRemoteUrl -> playlist.copy(rawContent = "")
                playlist.rawContent.isNotBlank() && playlist.rawContent.length <= 350_000 -> playlist
                else -> {
                    val cached = getCachedM3uChannels(playlist.id)
                    val compact = M3uPlaylistParser.serializeCompactM3u(cached, maxChars = 350_000)
                    playlist.copy(rawContent = compact)
                }
            }
        }
    }

    fun cacheHydratedM3uChannels(
        playlistId: String,
        parsedChannels: List<LiveTvChannel>
    ) = synchronized(syncStorageLock) {
        if (parsedChannels.isEmpty()) return@synchronized
        saveCachedM3uChannels(playlistId, parsedChannels)
        val current = getUserM3uPlaylists()
        var changed = false
        val updated = current.map { item ->
            if (item.id == playlistId && item.channelCount != parsedChannels.size) {
                changed = true
                item.copy(channelCount = parsedChannels.size)
            } else {
                item
            }
        }
        if (changed) {
            prefs.edit()
                .putString("user_m3u_playlists_v1", gson.toJson(updated))
                .apply()
        }
    }

    fun saveUserM3uPlaylist(
        playlist: UserM3uPlaylist,
        parsedChannels: List<LiveTvChannel>
    ): UserM3uPlaylist = synchronized(syncStorageLock) {
        val now = System.currentTimeMillis()
        // Never persist huge raw M3U text (> 150 KB) into SharedPreferences; parsed channels live in file cache
        val safeRawContent = when {
            playlist.isRemoteUrl -> ""
            playlist.rawContent.length > 150_000 -> ""
            else -> playlist.rawContent
        }
        val finalPlaylist = playlist.copy(
            rawContent = safeRawContent,
            channelCount = parsedChannels.size,
            lastUpdatedAt = now
        )
        val current = getUserM3uPlaylists().toMutableList()
        val normUrl = finalPlaylist.sourceUrl.trim().lowercase(Locale.ROOT)
        current.removeAll {
            it.id == finalPlaylist.id ||
                (normUrl.isNotBlank() && it.sourceUrl.trim().lowercase(Locale.ROOT) == normUrl)
        }
        current.add(0, finalPlaylist)

        val deletedMap = getLongMap("user_m3u_deleted_ts_v1")
        deletedMap.remove(finalPlaylist.id)
        if (normUrl.isNotBlank()) deletedMap.remove("url:$normUrl")

        prefs.edit()
            .putString("user_m3u_playlists_v1", gson.toJson(current))
            .putString("user_m3u_deleted_ts_v1", gson.toJson(deletedMap))
            .putLong("sync_local_updated_at_v1", now)
            .apply()

        saveCachedM3uChannels(finalPlaylist.id, parsedChannels)
        finalPlaylist
    }

    fun setUserM3uPlaylistEnabled(playlistId: String, enabled: Boolean) = synchronized(syncStorageLock) {
        val now = System.currentTimeMillis()
        val updated = getUserM3uPlaylists().map {
            if (it.id == playlistId) it.copy(enabled = enabled, lastUpdatedAt = now) else it
        }
        prefs.edit()
            .putString("user_m3u_playlists_v1", gson.toJson(updated))
            .putLong("sync_local_updated_at_v1", now)
            .apply()
    }

    fun removeUserM3uPlaylist(playlistId: String) = synchronized(syncStorageLock) {
        val now = System.currentTimeMillis()
        val current = getUserM3uPlaylists()
        val target = current.firstOrNull { it.id == playlistId }
        val updated = current.filterNot { it.id == playlistId }

        val deletedMap = getLongMap("user_m3u_deleted_ts_v1")
        deletedMap[playlistId] = now
        val normUrl = target?.sourceUrl?.trim()?.lowercase(Locale.ROOT).orEmpty()
        if (normUrl.isNotBlank()) {
            deletedMap["url:$normUrl"] = now
        }

        val exclusions = getM3uExclusionsMapInternal().toMutableMap()
        exclusions.remove(playlistId)

        prefs.edit()
            .putString("user_m3u_playlists_v1", gson.toJson(updated))
            .putString("user_m3u_deleted_ts_v1", gson.toJson(deletedMap))
            .putString("user_m3u_exclusions_v1", gson.toJson(exclusions))
            .remove("user_m3u_channels_${playlistId}")
            .putLong("sync_local_updated_at_v1", now)
            .apply()

        runCatching { m3uCacheFileFor(playlistId).delete() }
    }

    data class M3uPlaylistExclusions(
        val excludedCategories: Set<String> = emptySet(),
        val excludedChannelIds: Set<String> = emptySet(),
        val excludedCategoryDeletedAt: Map<String, Long> = emptyMap(),
        val excludedChannelDeletedAt: Map<String, Long> = emptyMap(),
        val restoredAt: Long = 0L
    ) {
        val totalExcludedCount: Int
            get() = excludedCategories.size + excludedChannelIds.size
    }

    fun getM3uExclusionsMap(): Map<String, M3uPlaylistExclusions> = synchronized(syncStorageLock) {
        getM3uExclusionsMapInternal()
    }

    fun saveM3uExclusionsMap(map: Map<String, M3uPlaylistExclusions>) = synchronized(syncStorageLock) {
        saveM3uExclusionsMapInternal(map, markSyncUpdated = true)
    }

    private fun getM3uExclusionsMapInternal(): Map<String, M3uPlaylistExclusions> {
        val json = prefs.getString("user_m3u_exclusions_v1", null) ?: return emptyMap()
        return try {
            val type = object : TypeToken<Map<String?, M3uPlaylistExclusions?>>() {}.type
            val raw = gson.fromJson<Map<String?, M3uPlaylistExclusions?>>(json, type) ?: return emptyMap()
            SyncMerger.sanitizeM3uExclusionsMap(raw)
        } catch (_: Exception) {
            emptyMap()
        }
    }

    private fun saveM3uExclusionsMapInternal(
        map: Map<String, M3uPlaylistExclusions>,
        markSyncUpdated: Boolean = false,
        updatedAt: Long = System.currentTimeMillis()
    ) {
        val cleaned = map.filterValues { it.totalExcludedCount > 0 || it.restoredAt > 0L }
        val editor = prefs.edit()
            .putString("user_m3u_exclusions_v1", gson.toJson(cleaned))
        if (markSyncUpdated && updatedAt > 0L) {
            val prevSync = prefs.getLong("sync_local_updated_at_v1", 0L)
            editor.putLong("sync_local_updated_at_v1", maxOf(prevSync, updatedAt))
        }
        editor.apply()
    }

    fun getExcludedM3uItemCount(playlistId: String? = null): Int = synchronized(syncStorageLock) {
        val map = getM3uExclusionsMapInternal()
        if (playlistId != null) {
            map[playlistId]?.totalExcludedCount ?: 0
        } else {
            val enabledIds = getUserM3uPlaylists().filter { it.enabled }.map { it.id }.toSet()
            map.filterKeys { it in enabledIds }.values.sumOf { it.totalExcludedCount }
        }
    }

    fun excludeM3uChannel(playlistId: String, channelId: String) = synchronized(syncStorageLock) {
        if (playlistId.isBlank() || channelId.isBlank()) return@synchronized
        val now = System.currentTimeMillis()
        val map = getM3uExclusionsMapInternal().toMutableMap()
        val current = map[playlistId] ?: M3uPlaylistExclusions()
        map[playlistId] = current.copy(
            excludedChannelIds = current.excludedChannelIds + channelId,
            excludedChannelDeletedAt = current.excludedChannelDeletedAt + (channelId to now)
        )
        saveM3uExclusionsMapInternal(map, markSyncUpdated = true, updatedAt = now)
    }

    fun excludeM3uCategory(categoryName: String, playlistId: String? = null) = synchronized(syncStorageLock) {
        val normCat = normalizeM3uCategoryKey(categoryName)
        if (normCat.isBlank()) return@synchronized
        val now = System.currentTimeMillis()
        val map = getM3uExclusionsMapInternal().toMutableMap()
        val targetPlaylistIds = if (playlistId != null) {
            listOf(playlistId)
        } else {
            getUserM3uPlaylists().filter { it.enabled }.map { it.id }
        }
        for (pid in targetPlaylistIds) {
            val current = map[pid] ?: M3uPlaylistExclusions()
            map[pid] = current.copy(
                excludedCategories = current.excludedCategories + normCat,
                excludedCategoryDeletedAt = current.excludedCategoryDeletedAt + (normCat to now)
            )
        }
        saveM3uExclusionsMapInternal(map, markSyncUpdated = true, updatedAt = now)
    }

    fun restoreM3uExclusions(playlistId: String? = null) = synchronized(syncStorageLock) {
        val now = System.currentTimeMillis()
        if (playlistId == null) {
            val prevSync = prefs.getLong("sync_local_updated_at_v1", 0L)
            prefs.edit()
                .remove("user_m3u_exclusions_v1")
                .putLong(M3U_EXCLUSIONS_RESTORED_AT_KEY, now)
                .remove(HIDDEN_LIVE_TV_FOLDERS_KEY)
                .putLong(HIDDEN_LIVE_TV_FOLDERS_UPDATED_AT_KEY, now)
                .putLong("sync_local_updated_at_v1", maxOf(prevSync, now))
                .apply()
        } else {
            val map = getM3uExclusionsMapInternal().toMutableMap()
            map[playlistId] = M3uPlaylistExclusions(restoredAt = now)
            saveM3uExclusionsMapInternal(map, markSyncUpdated = true, updatedAt = now)
        }
    }

    // --- HIDDEN DEFAULT LIVE TV CHANNELS (KALICI SABİT KANAL GİZLEME) ---

    private fun getHiddenDefaultLiveChannelKeysInternal(): Set<String> {
        return prefs.getStringSet("hidden_default_live_channel_keys", null)
            ?.map { it.trim().lowercase(java.util.Locale.ROOT) }
            ?.filter { it.isNotBlank() }
            ?.toSet()
            .orEmpty()
    }

    fun getHiddenDefaultLiveChannelKeys(): Set<String> = synchronized(syncStorageLock) {
        getHiddenDefaultLiveChannelKeysInternal()
    }

    data class HiddenLiveTvChannel(
        val canonicalKey: String,
        val name: String,
        val groupTitle: String,
        val playlistId: String,
        val isDefault: Boolean,
        val excludedCategoryKey: String? = null
    )

    fun getHiddenLiveTvChannels(): List<HiddenLiveTvChannel> = synchronized(syncStorageLock) {
        val result = mutableListOf<HiddenLiveTvChannel>()

        val defaultHiddenKeys = getHiddenDefaultLiveChannelKeysInternal()
        if (defaultHiddenKeys.isNotEmpty()) {
            val defaultChannels = DiscoveryCatalogs.DEFAULT_LIVE_TV_CHANNELS
            val defaultMap = defaultChannels.associateBy { DiscoveryCatalogs.liveTvChannelStableKey(it) }
            for (key in defaultHiddenKeys) {
                val ch = defaultMap[key]
                if (ch != null) {
                    result.add(HiddenLiveTvChannel(key, ch.name, "Varsayılan Kanallar", "default", true))
                } else {
                    result.add(HiddenLiveTvChannel(key, "Bilinmeyen Kanal ($key)", "Diğer", "default", true))
                }
            }
        }

        val m3uExclusions = getM3uExclusionsMapInternal()
        val enabledPlaylists = getUserM3uPlaylists().filter { it.enabled }
        for (playlist in enabledPlaylists) {
            val ex = m3uExclusions[playlist.id] ?: continue
            val excludedIds = ex.excludedChannelIds
            val excludedCats = ex.excludedCategories
            if (excludedIds.isEmpty() && excludedCats.isEmpty()) continue

            val cached = getCachedM3uChannels(playlist.id).ifEmpty {
                if (!playlist.isRemoteUrl && playlist.rawContent.isNotBlank()) {
                    M3uPlaylistParser.parse(playlist.rawContent, playlist.id, playlist.name)
                } else {
                    emptyList()
                }
            }
            val matchedExcludedCatKeys = mutableSetOf<String>()
            val seenIds = mutableSetOf<String>()
            for (ch in cached) {
                val normCat = normalizeM3uCategoryKey(ch.category)
                val inExcludedCat = normCat in excludedCats
                val inExcludedId = ch.id in excludedIds
                if (!inExcludedCat && !inExcludedId) continue
                if (!seenIds.add(ch.id)) continue
                if (inExcludedCat) matchedExcludedCatKeys.add(normCat)
                result.add(
                    HiddenLiveTvChannel(
                        canonicalKey = ch.id,
                        name = ch.name,
                        groupTitle = ch.category.ifBlank { "Diğer" },
                        playlistId = playlist.id,
                        isDefault = false,
                        excludedCategoryKey = normCat.takeIf { inExcludedCat }
                    )
                )
            }

            // Önbellekte kanalı kalmamış yetim gizli kategoriler
            for (catKey in excludedCats) {
                if (catKey !in matchedExcludedCatKeys) {
                    result.add(
                        HiddenLiveTvChannel(
                            canonicalKey = "cat:$catKey",
                            name = "Klasör: $catKey",
                            groupTitle = "Diğer",
                            playlistId = playlist.id,
                            isDefault = false,
                            excludedCategoryKey = catKey
                        )
                    )
                }
            }

            // Önbellekte bulunmayan yetim gizli kanal ID'leri
            val cachedIds = cached.map { it.id }.toSet()
            for (id in excludedIds) {
                if (id !in cachedIds) {
                    result.add(HiddenLiveTvChannel(id, "Bilinmeyen Kanal", "Diğer", playlist.id, false))
                }
            }
        }
        return result
    }

    fun restoreHiddenLiveTvChannelsBatch(selectedItems: List<HiddenLiveTvChannel>) = synchronized(syncStorageLock) {
        if (selectedItems.isEmpty()) return@synchronized
        val now = System.currentTimeMillis()
        val keepTs = now + 1L
        var defaultModified = false
        var m3uModified = false

        val defaultKeysToRestore = selectedItems.filter { it.isDefault }.map { it.canonicalKey }.toSet()
        var updatedDefaultKeys: Set<String>? = null
        var updatedDefaultDeletedMap: Map<String, Long>? = null
        if (defaultKeysToRestore.isNotEmpty()) {
            val currentKeys = getHiddenDefaultLiveChannelKeysInternal().toMutableSet()
            if (currentKeys.removeAll(defaultKeysToRestore)) {
                val deletedMap = getLongMap(HIDDEN_DEFAULT_LIVE_CHANNEL_DELETED_TS_KEY).toMutableMap()
                for (k in defaultKeysToRestore) {
                    deletedMap.remove(k)
                }
                // v9.67 SyncMerger uyumu: restoredAt=now yapılırken gizli kalan kayıtların deletedAt'i keepTs ile korunur
                for (remaining in currentKeys) {
                    deletedMap[remaining] = maxOf(deletedMap[remaining] ?: 0L, keepTs)
                }
                updatedDefaultKeys = currentKeys
                updatedDefaultDeletedMap = deletedMap
                defaultModified = true
            }
        }

        val m3uItemsToRestore = selectedItems.filter { !it.isDefault }
        var updatedM3uMap: Map<String, M3uPlaylistExclusions>? = null
        if (m3uItemsToRestore.isNotEmpty()) {
            val m3uMap = getM3uExclusionsMapInternal().toMutableMap()
            val groupedByPlaylist = m3uItemsToRestore.groupBy { it.playlistId }
            for ((pid, items) in groupedByPlaylist) {
                val current = m3uMap[pid] ?: continue
                val newExcludedIds = current.excludedChannelIds.toMutableSet()
                val newExcludedIdDeletedAt = current.excludedChannelDeletedAt.toMutableMap()
                val newExcludedCats = current.excludedCategories.toMutableSet()
                val newExcludedCatDeletedAt = current.excludedCategoryDeletedAt.toMutableMap()

                val selectedIds = items.filterNot { it.canonicalKey.startsWith("cat:") }.map { it.canonicalKey }.toSet()
                val affectedExcludedCats = items.mapNotNull { it.excludedCategoryKey }.filter { it in newExcludedCats }.toSet()

                if (affectedExcludedCats.isNotEmpty()) {
                    val cached = getCachedM3uChannels(pid)
                    for (catKey in affectedExcludedCats) {
                        newExcludedCats.remove(catKey)
                        newExcludedCatDeletedAt.remove(catKey)
                        // Aynı klasördeki seçilmemiş kardeş kanalları gizli bırak
                        val unselectedSiblings = cached.filter {
                            normalizeM3uCategoryKey(it.category) == catKey && it.id !in selectedIds
                        }
                        for (sibling in unselectedSiblings) {
                            newExcludedIds.add(sibling.id)
                            newExcludedIdDeletedAt[sibling.id] = maxOf(newExcludedIdDeletedAt[sibling.id] ?: 0L, keepTs)
                        }
                    }
                    m3uModified = true
                }

                for (id in selectedIds) {
                    if (newExcludedIds.remove(id)) m3uModified = true
                    if (newExcludedIdDeletedAt.remove(id) != null) m3uModified = true
                }

                if (m3uModified) {
                    // v9.67 SyncMerger uyumu: playlist restoredAt=now, hâlâ gizli kalanların deletedAt=keepTs
                    for (remainingId in newExcludedIds) {
                        newExcludedIdDeletedAt[remainingId] = maxOf(newExcludedIdDeletedAt[remainingId] ?: 0L, keepTs)
                    }
                    for (remainingCat in newExcludedCats) {
                        newExcludedCatDeletedAt[remainingCat] = maxOf(newExcludedCatDeletedAt[remainingCat] ?: 0L, keepTs)
                    }
                    m3uMap[pid] = current.copy(
                        excludedCategories = newExcludedCats,
                        excludedChannelIds = newExcludedIds,
                        excludedCategoryDeletedAt = newExcludedCatDeletedAt,
                        excludedChannelDeletedAt = newExcludedIdDeletedAt,
                        restoredAt = maxOf(current.restoredAt, now)
                    )
                }
            }
            if (m3uModified) {
                updatedM3uMap = m3uMap.filterValues { it.totalExcludedCount > 0 || it.restoredAt > 0L }
            }
        }

        // Geri yüklenen kanalların ait olduğu klasörleri hiddenLiveTvFolders kara listesinden otomatik çıkar
        val restoredFolderNormKeys = HashSet<String>()
        val defaultChannelByKey = if (defaultKeysToRestore.isNotEmpty()) {
            DiscoveryCatalogs.DEFAULT_LIVE_TV_CHANNELS.associateBy {
                DiscoveryCatalogs.liveTvChannelStableKey(it)
            }
        } else {
            emptyMap()
        }
        for (item in selectedItems) {
            val normGroup = DiscoveryCatalogs.normalizeLiveTvOrderCategoryKey(item.groupTitle)
            if (normGroup.isNotBlank()) restoredFolderNormKeys.add(normGroup)
            item.excludedCategoryKey?.let { exCat ->
                val normEx = DiscoveryCatalogs.normalizeLiveTvOrderCategoryKey(exCat)
                if (normEx.isNotBlank()) restoredFolderNormKeys.add(normEx)
            }
            if (item.isDefault) {
                defaultChannelByKey[item.canonicalKey]?.category?.let { defCat ->
                    val normDef = DiscoveryCatalogs.normalizeLiveTvOrderCategoryKey(defCat)
                    if (normDef.isNotBlank()) restoredFolderNormKeys.add(normDef)
                }
            }
        }
        var hiddenFoldersModified = false
        var updatedHiddenFolders: Set<String>? = null
        if (restoredFolderNormKeys.isNotEmpty()) {
            val currentHiddenFolders = getHiddenLiveTvFoldersInternal()
            if (currentHiddenFolders.isNotEmpty()) {
                val remainingFolders = currentHiddenFolders.filterNot { folder ->
                    DiscoveryCatalogs.normalizeLiveTvOrderCategoryKey(folder) in restoredFolderNormKeys
                }.toSet()
                if (remainingFolders.size != currentHiddenFolders.size) {
                    updatedHiddenFolders = remainingFolders
                    hiddenFoldersModified = true
                }
            }
        }

        if (defaultModified || m3uModified || hiddenFoldersModified) {
            val prevSync = prefs.getLong("sync_local_updated_at_v1", 0L)
            val editor = prefs.edit()
            editor.putLong("sync_local_updated_at_v1", maxOf(prevSync, keepTs))
            if (defaultModified) {
                editor.putLong(HIDDEN_DEFAULT_LIVE_CHANNEL_RESTORED_AT_KEY, now)
                val keys = updatedDefaultKeys.orEmpty()
                if (keys.isEmpty()) {
                    editor.remove("hidden_default_live_channel_keys")
                    editor.remove(HIDDEN_DEFAULT_LIVE_CHANNEL_DELETED_TS_KEY)
                } else {
                    editor.putStringSet("hidden_default_live_channel_keys", keys)
                    editor.putString(HIDDEN_DEFAULT_LIVE_CHANNEL_DELETED_TS_KEY, gson.toJson(updatedDefaultDeletedMap.orEmpty()))
                }
            }
            if (m3uModified) {
                editor.putString("user_m3u_exclusions_v1", gson.toJson(updatedM3uMap.orEmpty()))
            }
            if (hiddenFoldersModified) {
                val folders = updatedHiddenFolders.orEmpty()
                if (folders.isEmpty()) {
                    editor.remove(HIDDEN_LIVE_TV_FOLDERS_KEY)
                } else {
                    editor.putStringSet(HIDDEN_LIVE_TV_FOLDERS_KEY, folders)
                }
                editor.putLong(HIDDEN_LIVE_TV_FOLDERS_UPDATED_AT_KEY, now)
            }
            editor.apply()
        }
    }

    fun restoreAllHiddenLiveTvChannels() = synchronized(syncStorageLock) {
        val now = System.currentTimeMillis()
        val prevSync = prefs.getLong("sync_local_updated_at_v1", 0L)
        prefs.edit()
            .remove("hidden_default_live_channel_keys")
            .remove(HIDDEN_DEFAULT_LIVE_CHANNEL_DELETED_TS_KEY)
            .putLong(HIDDEN_DEFAULT_LIVE_CHANNEL_RESTORED_AT_KEY, now)
            .remove("user_m3u_exclusions_v1")
            .putLong(M3U_EXCLUSIONS_RESTORED_AT_KEY, now)
            .remove(HIDDEN_LIVE_TV_FOLDERS_KEY)
            .putLong(HIDDEN_LIVE_TV_FOLDERS_UPDATED_AT_KEY, now)
            .putLong("sync_local_updated_at_v1", maxOf(prevSync, now))
            .apply()
    }

    fun getHiddenDefaultLiveChannelCount(): Int = getHiddenDefaultLiveChannelKeys().size

    fun hideLiveTvChannelsBatch(channels: List<LiveTvChannel>) = synchronized(syncStorageLock) {
        if (channels.isEmpty()) return@synchronized
        var modified = false
        val now = System.currentTimeMillis()
        val m3uMap = getM3uExclusionsMapInternal().toMutableMap()
        var m3uModified = false

        val defaultKeys = getHiddenDefaultLiveChannelKeysInternal().toMutableSet()
        val defaultDeletedMap = getLongMap(HIDDEN_DEFAULT_LIVE_CHANNEL_DELETED_TS_KEY).toMutableMap()
        var defaultModified = false

        for (channel in channels) {
            if (channel.playlistId.isBlank() || channel.playlistId == "default") {
                val key = DiscoveryCatalogs.liveTvChannelStableKey(channel)
                if (key.isNotBlank()) {
                    defaultKeys.add(key)
                    defaultDeletedMap[key] = now
                    defaultModified = true
                    modified = true
                }
            } else if (channel.id.isNotBlank()) {
                val pid = channel.playlistId
                val current = m3uMap[pid] ?: M3uPlaylistExclusions()
                m3uMap[pid] = current.copy(
                    excludedChannelIds = current.excludedChannelIds + channel.id,
                    excludedChannelDeletedAt = current.excludedChannelDeletedAt + (channel.id to now)
                )
                m3uModified = true
                modified = true
            }
        }

        if (modified) {
            val prevSync = prefs.getLong("sync_local_updated_at_v1", 0L)
            val editor = prefs.edit()
            editor.putLong("sync_local_updated_at_v1", maxOf(prevSync, now))
            if (defaultModified) {
                editor.putStringSet("hidden_default_live_channel_keys", defaultKeys)
                editor.putString(HIDDEN_DEFAULT_LIVE_CHANNEL_DELETED_TS_KEY, gson.toJson(defaultDeletedMap))
            }
            if (m3uModified) {
                editor.putString("user_m3u_exclusions_v1", gson.toJson(m3uMap))
            }
            editor.apply()
        }
    }

    fun hideDefaultLiveChannel(channel: LiveTvChannel) = synchronized(syncStorageLock) {
        val key = DiscoveryCatalogs.liveTvChannelStableKey(channel)
        if (key.isBlank()) return@synchronized
        val now = System.currentTimeMillis()
        val updated = getHiddenDefaultLiveChannelKeysInternal() + key
        val deletedMap = getLongMap(HIDDEN_DEFAULT_LIVE_CHANNEL_DELETED_TS_KEY).toMutableMap()
        deletedMap[key] = now
        val prevSync = prefs.getLong("sync_local_updated_at_v1", 0L)
        prefs.edit()
            .putStringSet("hidden_default_live_channel_keys", updated)
            .putString(HIDDEN_DEFAULT_LIVE_CHANNEL_DELETED_TS_KEY, gson.toJson(deletedMap))
            .putLong("sync_local_updated_at_v1", maxOf(prevSync, now))
            .apply()
    }

    fun restoreHiddenDefaultLiveChannels() = synchronized(syncStorageLock) {
        val now = System.currentTimeMillis()
        val prevSync = prefs.getLong("sync_local_updated_at_v1", 0L)
        prefs.edit()
            .remove("hidden_default_live_channel_keys")
            .remove(HIDDEN_DEFAULT_LIVE_CHANNEL_DELETED_TS_KEY)
            .putLong(HIDDEN_DEFAULT_LIVE_CHANNEL_RESTORED_AT_KEY, now)
            .putLong("sync_local_updated_at_v1", maxOf(prevSync, now))
            .apply()
    }

    private fun m3uCacheFileFor(playlistId: String): File {
        val dir = File(appContext.filesDir, "m3u_cache")
        if (!dir.exists()) dir.mkdirs()
        val safeName = playlistId.replace(Regex("[^A-Za-z0-9_-]"), "_").take(64).ifBlank { "default" }
        return File(dir, "$safeName.json.gz")
    }

    fun getCachedM3uChannels(playlistId: String): List<LiveTvChannel> {
        val cacheFile = m3uCacheFileFor(playlistId)
        val type = object : TypeToken<List<LiveTvChannel>>() {}.type
        if (cacheFile.exists() && cacheFile.length() > 0L) {
            val fromDisk = runCatching {
                BufferedReader(
                    InputStreamReader(
                        GZIPInputStream(cacheFile.inputStream().buffered(32 * 1024)),
                        Charsets.UTF_8
                    ),
                    32 * 1024
                ).use { reader ->
                    gson.fromJson<List<LiveTvChannel>>(reader, type) ?: emptyList()
                }
            }.getOrNull()
            if (fromDisk != null) return fromDisk.map { sanitizeCachedLiveTvChannel(it) }
        }

        // Migrate legacy SharedPreferences cache to compressed file cache automatically
        val legacyKey = "user_m3u_channels_${playlistId}"
        val json = prefs.getString(legacyKey, null) ?: return emptyList()
        val migrated = try {
            gson.fromJson<List<LiveTvChannel>>(json, type)?.map { sanitizeCachedLiveTvChannel(it) } ?: emptyList()
        } catch (_: Exception) {
            emptyList()
        }
        if (migrated.isNotEmpty()) {
            saveCachedM3uChannels(playlistId, migrated)
        } else {
            prefs.edit().remove(legacyKey).apply()
        }
        return migrated
    }

    private fun sanitizeCachedLiveTvChannel(ch: LiveTvChannel): LiveTvChannel {
        val rawLogo: String? = ch.logoUrl
        val safeLogo = M3uPlaylistParser.normalizeLogoUrl(rawLogo.orEmpty())
        val rawTvgId: String? = ch.tvgId
        val rawCategory: String? = ch.category
        val rawPlaylistId: String? = ch.playlistId
        val rawPlaylistName: String? = ch.playlistName
        val rawHeaders: Map<String, String>? = ch.headers
        return if (
            rawLogo == safeLogo &&
            rawTvgId != null &&
            rawCategory != null &&
            rawPlaylistId != null &&
            rawPlaylistName != null &&
            rawHeaders != null
        ) {
            ch
        } else {
            ch.copy(
                logoUrl = safeLogo,
                tvgId = rawTvgId.orEmpty(),
                category = rawCategory.orEmpty().ifBlank { "M3U Listelerim" },
                playlistId = rawPlaylistId.orEmpty(),
                playlistName = rawPlaylistName.orEmpty(),
                headers = rawHeaders ?: emptyMap()
            )
        }
    }

    fun saveCachedM3uChannels(playlistId: String, channels: List<LiveTvChannel>) {
        val targetFile = m3uCacheFileFor(playlistId)
        val tempFile = File(targetFile.parentFile, "${targetFile.name}.tmp")
        runCatching {
            BufferedWriter(
                OutputStreamWriter(
                    GZIPOutputStream(tempFile.outputStream().buffered(32 * 1024)),
                    Charsets.UTF_8
                ),
                32 * 1024
            ).use { writer ->
                gson.toJson(channels, writer)
            }
            if (targetFile.exists()) targetFile.delete()
            if (!tempFile.renameTo(targetFile)) {
                tempFile.copyTo(targetFile, overwrite = true)
                tempFile.delete()
            }
        }.onFailure {
            runCatching { tempFile.delete() }
        }
        // Clean up legacy SharedPreferences key so falcontv_prefs.xml never bloats
        val legacyKey = "user_m3u_channels_${playlistId}"
        if (prefs.contains(legacyKey)) {
            prefs.edit().remove(legacyKey).apply()
        }
    }

    fun getAllEnabledM3uChannels(): List<LiveTvChannel> {
        val playlists = getUserM3uPlaylists().filter { it.enabled }
        val exclusionsByPlaylist = synchronized(syncStorageLock) { getM3uExclusionsMapInternal() }
        val result = ArrayList<LiveTvChannel>()
        for (playlist in playlists) {
            val rawChannels = getCachedM3uChannels(playlist.id).ifEmpty {
                if (!playlist.isRemoteUrl && playlist.rawContent.isNotBlank()) {
                    val parsed = M3uPlaylistParser.parse(playlist.rawContent, playlist.id, playlist.name)
                    if (parsed.isNotEmpty()) {
                        saveCachedM3uChannels(playlist.id, parsed)
                    }
                    parsed
                } else {
                    emptyList()
                }
            }
            val exclusions = exclusionsByPlaylist[playlist.id]
            result.addAll(filterExcludedM3uChannels(rawChannels, exclusions))
        }
        return result
    }

    suspend fun fetchAndParseM3uPlaylistFromUrl(
        rawUrl: String,
        playlistId: String,
        playlistName: String
    ): Result<M3uParseResult> = withContext(Dispatchers.IO) {
        val withScheme = M3uPlaylistParser.normalizeM3uSourceUrl(rawUrl)
        val parsedUrl = withScheme.toHttpUrlOrNull()
            ?: return@withContext Result.failure(IllegalArgumentException("Geçerli bir M3U / M3U8 URL adresi girin."))

        val userAgents = listOf(
            "VLC/3.0.20 LibVLC/3.0.20",
            "Mozilla/5.0 (Linux; Android 14; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/130.0.0.0 Mobile Safari/537.36"
        )

        var lastError: Throwable? = null
        for ((attemptIdx, ua) in userAgents.withIndex()) {
            val req = Request.Builder()
                .url(parsedUrl)
                .header("User-Agent", ua)
                .header("Accept", "*/*")
                .build()

            val attempt = runCatching {
                m3uClient.executeCancellable(req).use { resp ->
                    if (!resp.isSuccessful) {
                        throw M3uHttpStatusException(resp.code)
                    }
                    val body = resp.body
                        ?: throw IllegalStateException("M3U listesi boş döndü.")
                    val charset = body.contentType()?.charset(Charsets.UTF_8) ?: Charsets.UTF_8
                    BufferedReader(
                        InputStreamReader(body.byteStream().buffered(64 * 1024), charset),
                        64 * 1024
                    ).use { reader ->
                        M3uPlaylistParser.parseStream(
                            reader = reader,
                            playlistId = playlistId,
                            playlistName = playlistName,
                            sourceUrl = withScheme
                        )
                    }
                }
            }
            if (attempt.isSuccess) {
                return@withContext attempt
            }
            val err = attempt.exceptionOrNull()
            lastError = err
            // Retry with browser User-Agent only if server explicitly blocked the IPTV User-Agent
            val retryWithAlternateUa = err is M3uHttpStatusException &&
                err.code in setOf(403, 406, 451) &&
                attemptIdx < userAgents.lastIndex
            if (!retryWithAlternateUa) {
                break
            }
        }

        Result.failure(Exception(formatM3uFetchError(lastError)))
    }

    suspend fun fetchM3uPlaylistFromUrl(rawUrl: String): Result<String> = withContext(Dispatchers.IO) {
        val trimmed = rawUrl.trim()
        val withScheme = if (trimmed.startsWith("http://", ignoreCase = true) ||
            trimmed.startsWith("https://", ignoreCase = true)
        ) {
            trimmed
        } else {
            "https://$trimmed"
        }
        val parsedUrl = withScheme.toHttpUrlOrNull()
            ?: return@withContext Result.failure(IllegalArgumentException("Geçerli bir M3U / M3U8 URL adresi girin."))

        val req = Request.Builder()
            .url(parsedUrl)
            .header("User-Agent", "VLC/3.0.20 LibVLC/3.0.20")
            .header("Accept", "*/*")
            .build()

        runCatching {
            m3uClient.executeCancellable(req).use { resp ->
                if (!resp.isSuccessful) {
                    throw M3uHttpStatusException(resp.code)
                }
                val body = resp.body?.string().orEmpty()
                if (body.isBlank()) {
                    throw IllegalStateException("M3U listesi boş döndü.")
                }
                body
            }
        }.recoverCatching { err ->
            throw Exception(formatM3uFetchError(err), err)
        }
    }

    private class M3uHttpStatusException(val code: Int) :
        IllegalStateException("M3U adresi indirilemedi (HTTP $code).")

    private fun formatM3uFetchError(err: Throwable?): String {
        return when (err) {
            is SocketTimeoutException ->
                "Sunucu çok geç yanıt verdi (zaman aşımı). Büyük IPTV sunucuları yoğun olabilir; birkaç saniye sonra tekrar deneyin."
            is UnknownHostException ->
                "M3U sunucu adresi çözümlenemedi. Bağlantı adresini ve internet bağlantınızı kontrol edin."
            is ConnectException ->
                "M3U sunucusuna bağlanılamadı. Sunucu kapalı veya erişilemiyor olabilir."
            is M3uHttpStatusException -> when (err.code) {
                401, 403 -> "M3U sunucusu erişimi reddetti (HTTP ${err.code}). Kullanıcı adı, şifre veya abonelik durumunu kontrol edin."
                404 -> "M3U listesi bu adreste bulunamadı (HTTP 404)."
                else -> "M3U adresi indirilemedi (HTTP ${err.code})."
            }
            else -> err?.message?.takeIf { it.isNotBlank() } ?: "M3U listesi indirilemedi."
        }
    }

    // --- PLAYBACK SETTINGS (OYNATMA AYARLARI) ---

    fun getPlaybackSettingsUpdatedAt(): Long {
        val primary = prefs.getLong(PLAYBACK_SETTINGS_UPDATED_AT_KEY, 0L)
        if (primary > 0L) return primary
        return playbackBackupPrefs.getLong(PLAYBACK_SETTINGS_UPDATED_AT_KEY, 0L)
    }

    fun getPlaybackSettings(): PlaybackSettings {
        val primaryJson = prefs.getString(PLAYBACK_SETTINGS_KEY, null)
        val backupPrefsJson = playbackBackupPrefs.getString(PLAYBACK_SETTINGS_KEY, null)
        val backupFileJson = readPlaybackBackupFile()

        // 1) Ana kayıt, 2) ikinci SharedPreferences yedeği, 3) dosya yedeği sırasıyla dene.
        for ((index, candidate) in listOf(primaryJson, backupPrefsJson, backupFileJson).withIndex()) {
            val parsed = PlaybackSettings.fromJsonLenient(candidate) ?: continue
            if (index > 0) {
                // Ana kayıt eksik/bozuksa yedekten geri yükle (zaman damgasını bozmadan)
                persistPlaybackSettings(
                    settings = parsed,
                    updatedAt = getPlaybackSettingsUpdatedAt(),
                    markSyncUpdated = false
                )
            }
            return parsed
        }
        return PlaybackSettings()
    }

    fun savePlaybackSettings(
        settings: PlaybackSettings,
        updateTimestamp: Boolean = true
    ) {
        val now = if (updateTimestamp) System.currentTimeMillis() else getPlaybackSettingsUpdatedAt()
        persistPlaybackSettings(
            settings = settings.normalized(),
            updatedAt = now,
            markSyncUpdated = updateTimestamp
        )
    }

    private fun persistPlaybackSettings(
        settings: PlaybackSettings,
        updatedAt: Long = getPlaybackSettingsUpdatedAt(),
        markSyncUpdated: Boolean = false
    ) {
        val normalized = settings.normalized()
        val json = gson.toJson(normalized)
        val primaryEditor = prefs.edit().putString(PLAYBACK_SETTINGS_KEY, json)
        val backupEditor = playbackBackupPrefs.edit().putString(PLAYBACK_SETTINGS_KEY, json)
        if (updatedAt > 0L) {
            primaryEditor.putLong(PLAYBACK_SETTINGS_UPDATED_AT_KEY, updatedAt)
            backupEditor.putLong(PLAYBACK_SETTINGS_UPDATED_AT_KEY, updatedAt)
        }
        if (markSyncUpdated && updatedAt > 0L) {
            val prevSync = prefs.getLong("sync_local_updated_at_v1", 0L)
            primaryEditor.putLong("sync_local_updated_at_v1", maxOf(prevSync, updatedAt))
        }
        primaryEditor.apply()
        backupEditor.apply()
        runCatching { File(appContext.filesDir, PLAYBACK_BACKUP_FILE_NAME).writeText(json) }
    }

    private fun readPlaybackBackupFile(): String? = runCatching {
        File(appContext.filesDir, PLAYBACK_BACKUP_FILE_NAME).takeIf { it.isFile }?.readText()
    }.getOrNull()

    // --- SEARCH HISTORY (ARAMA GEÇMİŞİ) ---

    fun getSearchHistory(): List<String> {
        val json = prefs.getString(SEARCH_HISTORY_KEY, null) ?: return emptyList()
        return try {
            val type = object : TypeToken<List<String>>() {}.type
            val raw = gson.fromJson<List<String>>(json, type) ?: emptyList()
            val seen = LinkedHashSet<String>()
            val result = ArrayList<String>(raw.size)
            for (entry in raw) {
                val clean = entry.trim()
                val key = clean.lowercase(Locale.ROOT)
                if (clean.length >= 2 && seen.add(key)) {
                    result.add(clean)
                    if (result.size >= MAX_SEARCH_HISTORY_ITEMS) break
                }
            }
            result
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun addSearchHistory(query: String): List<String> {
        val clean = query.trim()
        if (clean.length < 2) return getSearchHistory()
        val key = clean.lowercase(Locale.ROOT)
        val updated = ArrayList<String>(MAX_SEARCH_HISTORY_ITEMS)
        updated.add(clean)
        for (existing in getSearchHistory()) {
            if (!existing.trim().lowercase(Locale.ROOT).equals(key, ignoreCase = false)) {
                updated.add(existing)
                if (updated.size >= MAX_SEARCH_HISTORY_ITEMS) break
            }
        }
        prefs.edit().putString(SEARCH_HISTORY_KEY, gson.toJson(updated)).apply()
        return updated
    }

    fun removeSearchHistoryItem(query: String): List<String> {
        val key = query.trim().lowercase(Locale.ROOT)
        val updated = getSearchHistory().filterNot { it.trim().lowercase(Locale.ROOT) == key }
        prefs.edit().putString(SEARCH_HISTORY_KEY, gson.toJson(updated)).apply()
        return updated
    }

    fun clearSearchHistory(): List<String> {
        prefs.edit().remove(SEARCH_HISTORY_KEY).apply()
        return emptyList()
    }

    // --- APP SETTINGS (TEMA & UYGULAMA DİLİ) ---

    fun getAppSettingsUpdatedAt(): Long {
        return prefs.getLong(APP_SETTINGS_UPDATED_AT_KEY, 0L)
    }

    fun getAppSettings(): AppSettings {
        val json = prefs.getString(APP_SETTINGS_KEY, null) ?: return AppSettings()
        return AppSettings.fromJsonLenient(json) ?: try {
            val parsed = gson.fromJson(json, AppSettings::class.java) ?: return AppSettings()
            val defaults = AppSettings()
            var normalized = parsed.normalized()
            if (!json.contains("\"showSplashAnimation\"")) {
                normalized = normalized.copy(showSplashAnimation = defaults.showSplashAnimation)
            }
            if (!json.contains("\"orientationMode\"")) {
                normalized = normalized.copy(orientationMode = defaults.orientationMode)
            }
            if (!json.contains("\"autoCheckUpdates\"")) {
                normalized = normalized.copy(autoCheckUpdates = defaults.autoCheckUpdates)
            }
            normalized
        } catch (_: Exception) {
            AppSettings()
        }
    }

    fun saveAppSettings(
        settings: AppSettings,
        updateTimestamp: Boolean = true
    ) = synchronized(syncStorageLock) {
        val normalized = settings.normalized()
        val now = if (updateTimestamp) System.currentTimeMillis() else getAppSettingsUpdatedAt()
        val editor = prefs.edit().putString(APP_SETTINGS_KEY, gson.toJson(normalized))
        if (now > 0L) {
            editor.putLong(APP_SETTINGS_UPDATED_AT_KEY, now)
        }
        if (updateTimestamp && now > 0L) {
            val prevSync = prefs.getLong("sync_local_updated_at_v1", 0L)
            editor.putLong("sync_local_updated_at_v1", maxOf(prevSync, now))
        }
        editor.apply()
    }

    // --- SESLİ ASİSTAN YEREL AYARLARI (Cihaz bazlı, SyncSnapshot'a dahil edilmez) ---

    fun getVoiceAssistantSettings(): com.example.falcontv.data.model.VoiceAssistantSettings {
        val json = prefs.getString(VOICE_ASSISTANT_SETTINGS_KEY, null)
            ?: return com.example.falcontv.data.model.VoiceAssistantSettings()
        return com.example.falcontv.data.model.VoiceAssistantSettings.fromJsonLenient(json)
            ?: com.example.falcontv.data.model.VoiceAssistantSettings()
    }

    fun saveVoiceAssistantSettings(settings: com.example.falcontv.data.model.VoiceAssistantSettings) {
        val normalized = settings.normalized()
        prefs.edit().putString(VOICE_ASSISTANT_SETTINGS_KEY, gson.toJson(normalized)).apply()
    }

    fun getOmdbApiKey(): String {
        return prefs.getString(OMDB_API_KEY_PREF, null)?.trim().orEmpty()
    }

    fun getOmdbApiKeyUpdatedAt(): Long {
        return prefs.getLong(OMDB_API_KEY_UPDATED_AT_PREF, 0L)
    }

    fun saveOmdbApiKey(apiKey: String) {
        val now = System.currentTimeMillis()
        persistOmdbApiKey(apiKey = apiKey, updatedAt = now, markSyncUpdated = true)
    }

    fun clearOmdbApiKey() {
        val now = System.currentTimeMillis()
        persistOmdbApiKey(apiKey = "", updatedAt = now, markSyncUpdated = true)
    }

    private fun persistOmdbApiKey(
        apiKey: String,
        updatedAt: Long,
        markSyncUpdated: Boolean
    ) {
        val trimmed = apiKey.trim()
        val editor = prefs.edit()
        if (trimmed.isBlank()) {
            editor.remove(OMDB_API_KEY_PREF)
        } else {
            editor.putString(OMDB_API_KEY_PREF, trimmed)
        }
        if (updatedAt > 0L) {
            editor.putLong(OMDB_API_KEY_UPDATED_AT_PREF, updatedAt)
        }
        if (markSyncUpdated && updatedAt > 0L) {
            val prevSync = prefs.getLong("sync_local_updated_at_v1", 0L)
            editor.putLong("sync_local_updated_at_v1", maxOf(prevSync, updatedAt))
        }
        editor.apply()
    }

    // --- NEW EPISODE TRACKING & NOTIFICATIONS ---

    private val episodeTrackingLock = Any()

    fun getTrackedSeriesForEpisodeNotifications(): List<TrackedSeriesRef> {
        return EpisodeTrackingHelper.buildTrackedSeriesList(
            favorites = getFavoriteItems(),
            continueWatching = getContinueWatchingItems(),
            hiddenItems = getHiddenItems()
        )
    }

    fun getLastKnownEpisodes(): Map<String, String> = synchronized(episodeTrackingLock) {
        val json = prefs.getString("tracked_series_last_known_episodes_v1", null) ?: return emptyMap()
        try {
            val type = object : TypeToken<Map<String, String>>() {}.type
            gson.fromJson<Map<String, String>>(json, type) ?: emptyMap()
        } catch (_: Exception) {
            emptyMap()
        }
    }

    fun saveLastKnownEpisode(seriesId: String, episodeKey: String) = synchronized(episodeTrackingLock) {
        if (seriesId.isBlank() || episodeKey.isBlank()) return
        val current = getLastKnownEpisodes().toMutableMap()
        val existing = current[seriesId]
        if (existing != null && !EpisodeTrackingHelper.isNewerEpisode(episodeKey, existing)) {
            return
        }
        current[seriesId] = episodeKey
        prefs.edit()
            .putString("tracked_series_last_known_episodes_v1", gson.toJson(current))
            .apply()
    }

    fun saveLastKnownEpisodes(map: Map<String, String>) = synchronized(episodeTrackingLock) {
        prefs.edit()
            .putString("tracked_series_last_known_episodes_v1", gson.toJson(map))
            .apply()
    }

    fun getUnseenNewEpisodes(): List<UnseenNewEpisode> = synchronized(episodeTrackingLock) {
        val json = prefs.getString("unseen_new_episodes_v1", null) ?: return emptyList()
        try {
            val type = object : TypeToken<List<UnseenNewEpisode>>() {}.type
            (gson.fromJson<List<UnseenNewEpisode>>(json, type) ?: emptyList())
                .sortedByDescending { it.detectedAt }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun saveUnseenNewEpisodes(items: List<UnseenNewEpisode>) = synchronized(episodeTrackingLock) {
        prefs.edit()
            .putString("unseen_new_episodes_v1", gson.toJson(items.take(20)))
            .apply()
    }

    fun addUnseenNewEpisodes(newItems: List<UnseenNewEpisode>): List<UnseenNewEpisode> = synchronized(episodeTrackingLock) {
        if (newItems.isEmpty()) return getUnseenNewEpisodes()
        val merged = EpisodeTrackingHelper.mergeUnseenEpisodes(
            existing = getUnseenNewEpisodes(),
            newlyDetected = newItems
        )
        saveUnseenNewEpisodes(merged)
        merged
    }

    fun markUnseenNewEpisodesSeen(seriesIds: Collection<String>? = null): List<UnseenNewEpisode> = synchronized(episodeTrackingLock) {
        val remaining = if (seriesIds == null) {
            emptyList()
        } else {
            val idSet = seriesIds.toSet()
            getUnseenNewEpisodes().filterNot { it.seriesId in idSet }
        }
        saveUnseenNewEpisodes(remaining)
        remaining
    }

    fun getNotifiedEpisodeKeys(): Map<String, String> = synchronized(episodeTrackingLock) {
        val json = prefs.getString("notified_series_episodes_v1", null) ?: return emptyMap()
        try {
            val type = object : TypeToken<Map<String, String>>() {}.type
            gson.fromJson<Map<String, String>>(json, type) ?: emptyMap()
        } catch (_: Exception) {
            emptyMap()
        }
    }

    fun markEpisodeNotified(seriesId: String, episodeKey: String) = synchronized(episodeTrackingLock) {
        if (seriesId.isBlank() || episodeKey.isBlank()) return
        val current = getNotifiedEpisodeKeys().toMutableMap()
        current[seriesId] = episodeKey
        prefs.edit()
            .putString("notified_series_episodes_v1", gson.toJson(current))
            .apply()
    }

    fun getLastEpisodeCheckAt(): Long {
        return prefs.getLong("last_episode_check_at_v1", 0L)
    }

    fun saveLastEpisodeCheckAt(timestampMs: Long) {
        prefs.edit().putLong("last_episode_check_at_v1", timestampMs).apply()
    }

    fun hasPromptedNotificationPermission(): Boolean {
        return prefs.getBoolean("notification_permission_prompted_v1", false)
    }

    fun markNotificationPermissionPrompted() {
        prefs.edit().putBoolean("notification_permission_prompted_v1", true).apply()
    }

    // --- PLATFORM ORDER PREFERENCE (PLATFORMLAR SIRALAMASI) ---

    fun getPlatformOrderIds(): List<String> {
        val rawJson = try {
            platformOrderPrefs.getString("platform_order_ids_v1", null)
                ?.takeIf { it.isNotBlank() }
                ?: prefs.getString("platform_order_ids_v1", null)
                    ?.takeIf { it.isNotBlank() }
                    ?.also { legacyJson ->
                        runCatching {
                            platformOrderPrefs.edit()
                                .putString("platform_order_ids_v1", legacyJson)
                                .apply()
                        }
                    }
        } catch (_: Throwable) {
            null
        } ?: return emptyList()

        return try {
            val type = object : TypeToken<List<String?>>() {}.type
            val parsed = gson.fromJson<List<String?>>(rawJson, type) ?: emptyList()
            parsed.mapNotNull { it?.trim()?.takeIf(String::isNotEmpty) }.distinct()
        } catch (_: Throwable) {
            emptyList()
        }
    }

    fun savePlatformOrderIds(orderIds: List<String>) {
        val cleaned = orderIds.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
        runCatching {
            val encoded = gson.toJson(cleaned)
            platformOrderPrefs.edit().putString("platform_order_ids_v1", encoded).apply()
        }
    }

    // --- CONTENT / SERIES 1080P SOURCE MEMORY (LRU 100) ---

    private val content1080pSourceMemoryLock = Any()

    private fun readContent1080pSourceMemoryLocked(): List<com.example.falcontv.ui.player.Content1080pSourceEntry> {
        val json = prefs.getString(CONTENT_1080P_SOURCE_MEMORY_KEY, null) ?: return emptyList()
        return try {
            val type = object : TypeToken<List<com.example.falcontv.ui.player.Content1080pSourceEntry>>() {}.type
            gson.fromJson<List<com.example.falcontv.ui.player.Content1080pSourceEntry>>(json, type) ?: emptyList()
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun writeContent1080pSourceMemoryLocked(
        entries: List<com.example.falcontv.ui.player.Content1080pSourceEntry>
    ) {
        prefs.edit().putString(CONTENT_1080P_SOURCE_MEMORY_KEY, gson.toJson(entries)).apply()
    }

    fun getPreferred1080pProviderForContent(contentKey: String): String? = synchronized(content1080pSourceMemoryLock) {
        val current = readContent1080pSourceMemoryLocked()
        val (provider, touched) = com.example.falcontv.ui.player.Content1080pSourceMemoryHelper.touchAndGetProvider(
            existing = current,
            contentKey = contentKey
        )
        if (provider != null && touched != current) {
            writeContent1080pSourceMemoryLocked(touched)
        }
        provider
    }

    fun recordPreferred1080pProviderForContent(contentKey: String, providerName: String) =
        synchronized(content1080pSourceMemoryLock) {
            val current = readContent1080pSourceMemoryLocked()
            val updated = com.example.falcontv.ui.player.Content1080pSourceMemoryHelper.record(
                existing = current,
                contentKey = contentKey,
                providerName = providerName
            )
            if (updated != current) {
                writeContent1080pSourceMemoryLocked(updated)
            }
        }

    fun removePreferred1080pProviderForContent(contentKey: String, providerName: String? = null) =
        synchronized(content1080pSourceMemoryLock) {
            val current = readContent1080pSourceMemoryLocked()
            val updated = com.example.falcontv.ui.player.Content1080pSourceMemoryHelper.remove(
                existing = current,
                contentKey = contentKey,
                providerName = providerName
            )
            if (updated != current) {
                writeContent1080pSourceMemoryLocked(updated)
            }
        }

    // --- LIVE TV CATEGORY & CHANNEL ORDER PREFERENCES ---

    private fun getLiveTvCategoryOrderInternal(): List<String> {
        val json = prefs.getString("live_tv_category_order_v1", null) ?: return emptyList()
        return try {
            val type = object : TypeToken<List<String>>() {}.type
            gson.fromJson<List<String>>(json, type) ?: emptyList()
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun getLiveTvCategoryOrder(): List<String> = synchronized(syncStorageLock) {
        getLiveTvFolderOrderInternal()
    }

    fun saveLiveTvCategoryOrder(order: List<String>) = saveLiveTvFolderOrder(order)

    private fun getLiveTvFolderRenameMapInternal(): Map<String, String> {
        val json = prefs.getString(LIVE_TV_FOLDER_RENAME_MAP_KEY, null) ?: return emptyMap()
        return try {
            val type = object : TypeToken<Map<String, String>>() {}.type
            val raw = gson.fromJson<Map<String, String>>(json, type) ?: return emptyMap()
            raw.entries
                .mapNotNull { (k, v) ->
                    val ck = k.trim()
                    val cv = v.trim()
                    if (ck.isNotBlank() && cv.isNotBlank() && !DiscoveryCatalogs.isSystemLiveTvCategory(ck)) {
                        ck to cv
                    } else {
                        null
                    }
                }
                .toMap()
        } catch (_: Exception) {
            emptyMap()
        }
    }

    fun getLiveTvFolderRenameMap(): Map<String, String> = synchronized(syncStorageLock) {
        getLiveTvFolderRenameMapInternal()
    }

    fun renameLiveTvFolder(rawGroupTitle: String, newName: String): Map<String, String> = synchronized(syncStorageLock) {
        val cleanKey = rawGroupTitle.trim()
        if (cleanKey.isBlank() || DiscoveryCatalogs.isSystemLiveTvCategory(cleanKey)) {
            return@synchronized getLiveTvFolderRenameMapInternal()
        }
        val cleanValue = newName.trim()
        val normTarget = DiscoveryCatalogs.normalizeLiveTvOrderCategoryKey(cleanKey)
        val updated = LinkedHashMap<String, String>()
        for ((k, v) in getLiveTvFolderRenameMapInternal()) {
            if (k != cleanKey && DiscoveryCatalogs.normalizeLiveTvOrderCategoryKey(k) != normTarget) {
                updated[k] = v
            }
        }
        if (cleanValue.isNotBlank()) {
            updated[cleanKey] = cleanValue
        }
        val now = System.currentTimeMillis()
        val prevSync = prefs.getLong("sync_local_updated_at_v1", 0L)
        val editor = prefs.edit()
            .putLong(LIVE_TV_FOLDER_RENAME_UPDATED_AT_KEY, now)
            .putLong("sync_local_updated_at_v1", maxOf(prevSync, now))
        if (updated.isEmpty()) {
            editor.remove(LIVE_TV_FOLDER_RENAME_MAP_KEY)
        } else {
            editor.putString(LIVE_TV_FOLDER_RENAME_MAP_KEY, gson.toJson(updated))
        }
        editor.apply()
        updated
    }

    private fun getLiveTvFolderOrderInternal(): List<String> {
        val json = prefs.getString(LIVE_TV_FOLDER_ORDER_KEY, null)
            ?: prefs.getString("live_tv_category_order_v1", null)
            ?: return emptyList()
        return try {
            val type = object : TypeToken<List<String>>() {}.type
            (gson.fromJson<List<String>>(json, type) ?: emptyList())
                .map { it.trim() }
                .filter { it.isNotBlank() && !DiscoveryCatalogs.isSystemLiveTvCategory(it) }
                .distinct()
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun getLiveTvFolderOrder(): List<String> = synchronized(syncStorageLock) {
        getLiveTvFolderOrderInternal()
    }

    fun saveLiveTvFolderOrder(order: List<String>) = synchronized(syncStorageLock) {
        val now = System.currentTimeMillis()
        val cleaned = order
            .map { it.trim() }
            .filter { it.isNotBlank() && !DiscoveryCatalogs.isSystemLiveTvCategory(it) }
            .distinct()
        val serialized = gson.toJson(cleaned)
        val prevSync = prefs.getLong("sync_local_updated_at_v1", 0L)
        prefs.edit()
            .putString(LIVE_TV_FOLDER_ORDER_KEY, serialized)
            .putLong(LIVE_TV_FOLDER_ORDER_UPDATED_AT_KEY, now)
            .putString("live_tv_category_order_v1", serialized)
            .putLong(LIVE_TV_CATEGORY_ORDER_UPDATED_AT_KEY, now)
            .putLong("sync_local_updated_at_v1", maxOf(prevSync, now))
            .apply()
    }

    private fun getHiddenLiveTvFoldersInternal(): Set<String> {
        return prefs.getStringSet(HIDDEN_LIVE_TV_FOLDERS_KEY, null)
            ?.map { it.trim() }
            ?.filter { it.isNotBlank() && !DiscoveryCatalogs.isSystemLiveTvCategory(it) }
            ?.toSet()
            .orEmpty()
    }

    fun getHiddenLiveTvFolders(): Set<String> = synchronized(syncStorageLock) {
        getHiddenLiveTvFoldersInternal()
    }

    fun deleteLiveTvFolder(
        rawGroupTitle: String,
        channelsInFolder: List<LiveTvChannel>
    ) = synchronized(syncStorageLock) {
        val cleanFolder = rawGroupTitle.trim()
        if (cleanFolder.isBlank() || DiscoveryCatalogs.isSystemLiveTvCategory(cleanFolder)) return@synchronized
        val now = System.currentTimeMillis()

        val m3uMap = getM3uExclusionsMapInternal().toMutableMap()
        var m3uModified = false
        val defaultKeys = getHiddenDefaultLiveChannelKeysInternal().toMutableSet()
        val defaultDeletedMap = getLongMap(HIDDEN_DEFAULT_LIVE_CHANNEL_DELETED_TS_KEY).toMutableMap()
        var defaultModified = false

        for (channel in channelsInFolder) {
            if (channel.playlistId.isBlank() || channel.playlistId == "default") {
                val key = DiscoveryCatalogs.liveTvChannelStableKey(channel)
                if (key.isNotBlank()) {
                    defaultKeys.add(key)
                    defaultDeletedMap[key] = now
                    defaultModified = true
                }
            } else if (channel.id.isNotBlank()) {
                val pid = channel.playlistId
                val current = m3uMap[pid] ?: M3uPlaylistExclusions()
                m3uMap[pid] = current.copy(
                    excludedChannelIds = current.excludedChannelIds + channel.id,
                    excludedChannelDeletedAt = current.excludedChannelDeletedAt + (channel.id to now)
                )
                m3uModified = true
            }
        }

        val hiddenFolders = getHiddenLiveTvFoldersInternal().toMutableSet()
        hiddenFolders.add(cleanFolder)

        val prevSync = prefs.getLong("sync_local_updated_at_v1", 0L)
        val editor = prefs.edit()
            .putStringSet(HIDDEN_LIVE_TV_FOLDERS_KEY, hiddenFolders)
            .putLong(HIDDEN_LIVE_TV_FOLDERS_UPDATED_AT_KEY, now)
            .putLong("sync_local_updated_at_v1", maxOf(prevSync, now))
        if (defaultModified) {
            editor.putStringSet("hidden_default_live_channel_keys", defaultKeys)
            editor.putString(HIDDEN_DEFAULT_LIVE_CHANNEL_DELETED_TS_KEY, gson.toJson(defaultDeletedMap))
        }
        if (m3uModified) {
            editor.putString("user_m3u_exclusions_v1", gson.toJson(m3uMap))
        }
        editor.apply()
    }

    private fun getLiveTvChannelOrderMapInternal(): Map<String, List<String>> {
        val json = prefs.getString("live_tv_channel_order_map_v1", null) ?: return emptyMap()
        return try {
            val type = object : TypeToken<Map<String, List<String>>>() {}.type
            gson.fromJson<Map<String, List<String>>>(json, type) ?: emptyMap()
        } catch (_: Exception) {
            emptyMap()
        }
    }

    fun getLiveTvChannelOrderMap(): Map<String, List<String>> = synchronized(syncStorageLock) {
        getLiveTvChannelOrderMapInternal()
    }

    fun saveLiveTvChannelOrderForCategory(
        categoryKey: String,
        orderedChannelIds: List<String>
    ) = saveLiveTvChannelOrdersBatch(mapOf(categoryKey to orderedChannelIds))

    fun saveLiveTvChannelOrdersBatch(
        updates: Map<String, List<String>>
    ) = synchronized(syncStorageLock) {
        val validUpdates = updates.filterKeys { it.isNotBlank() }
        if (validUpdates.isEmpty()) return@synchronized
        val now = System.currentTimeMillis()
        val current = getLiveTvChannelOrderMapInternal().toMutableMap()
        val catTimestamps = getLongMap(LIVE_TV_CHANNEL_ORDER_CAT_UPDATED_AT_KEY).toMutableMap()
        for ((categoryKey, orderedChannelIds) in validUpdates) {
            // Cap stored IDs for huge "__all__" lists so SharedPreferences remains fast
            val maxEntries = if (categoryKey == DiscoveryCatalogs.LIVE_TV_ALL_ORDER_KEY) 400 else 1500
            current[categoryKey] = orderedChannelIds.distinct().take(maxEntries)
            catTimestamps[categoryKey] = now
        }
        val prevSync = prefs.getLong("sync_local_updated_at_v1", 0L)
        prefs.edit()
            .putString("live_tv_channel_order_map_v1", gson.toJson(current))
            .putLong(LIVE_TV_CHANNEL_ORDER_UPDATED_AT_KEY, now)
            .putString(LIVE_TV_CHANNEL_ORDER_CAT_UPDATED_AT_KEY, gson.toJson(catTimestamps))
            .putLong("sync_local_updated_at_v1", maxOf(prevSync, now))
            .apply()
    }

    // --- WATCH PROGRESS / CONTINUE WATCHING SYSTEM ---

    fun getAllWatchProgress(): List<WatchProgress> {
        val json = prefs.getString("watch_progress_list_v1", null) ?: return emptyList()
        return try {
            val type = object : TypeToken<List<WatchProgress?>>() {}.type
            (gson.fromJson<List<WatchProgress?>>(json, type) ?: emptyList())
                .filterNotNull()
                .map { SyncMerger.sanitizeWatchProgress(it) }
                .sortedByDescending { it.lastWatchedAt }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun getContinueWatchingItems(): List<WatchProgress> {
        val all = getAllWatchProgress()
        // Keep only the most recently watched episode per movie/series, and show only resumable ones
        return all
            .groupBy { it.contentKey }
            .values
            .mapNotNull { entries -> entries.maxByOrNull { it.lastWatchedAt } }
            .filter { it.isResumable }
            .sortedByDescending { it.lastWatchedAt }
            .take(20)
    }

    fun getWatchProgressForEpisode(episodeUrl: String): WatchProgress? {
        val key = WatchProgressHelper.normalizeEpisodeKey(episodeUrl)
        if (key.isBlank()) return null
        return getAllWatchProgress().firstOrNull { it.episodeKey == key }
    }

    fun saveWatchProgress(progress: WatchProgress) = synchronized(syncStorageLock) {
        if (progress.episodeKey.isBlank() || progress.durationMs <= 0L) return
        if (progress.positionMs < WatchProgressHelper.MIN_SAVE_POSITION_MS && !progress.isCompleted) return

        val now = System.currentTimeMillis()
        val current = getAllWatchProgress().toMutableList()
        current.removeAll { it.episodeKey == progress.episodeKey }
        current.add(0, progress.copy(lastWatchedAt = now))
        val trimmed = current.take(80)
        val deletedMap = getLongMap("watch_progress_deleted_ts_v1")
        if (progress.contentKey.isNotBlank()) {
            deletedMap.remove(progress.contentKey)
        }
        prefs.edit()
            .putString("watch_progress_list_v1", gson.toJson(trimmed))
            .putString("watch_progress_deleted_ts_v1", gson.toJson(deletedMap))
            .putLong("sync_local_updated_at_v1", now)
            .apply()
    }

    fun removeWatchProgressByContentKey(contentKey: String) = synchronized(syncStorageLock) {
        if (contentKey.isBlank()) return
        val now = System.currentTimeMillis()
        val updated = getAllWatchProgress().filterNot { it.contentKey == contentKey }
        val deletedMap = getLongMap("watch_progress_deleted_ts_v1")
        deletedMap[contentKey] = now
        prefs.edit()
            .putString("watch_progress_list_v1", gson.toJson(updated))
            .putString("watch_progress_deleted_ts_v1", gson.toJson(deletedMap))
            .putLong("sync_local_updated_at_v1", now)
            .apply()
    }

    // --- FETCHING LOGIC ---

    suspend fun fetchProviders(input: String): Result<List<SiteProvider>> = withContext(Dispatchers.IO) {
        val trimmedInput = input.trim()

        if (trimmedInput.isBlank()) {
            return@withContext Result.success(getDefaultSiteProviders())
        }
        
        if (trimmedInput.startsWith("file://")) {
            return@withContext try {
                val file = File(trimmedInput.removePrefix("file://"))
                val content = file.readText()
                val repoTitle = getSavedRepositories().find { it.url == trimmedInput }?.title ?: "Yerel Liste"
                val playlist = jsonParser.parse(content, repoTitle)
                if (playlist.items.isNotEmpty()) {
                    Result.success(listOf(SiteProvider(name = repoTitle, mainUrl = trimmedInput, description = "Yerel M3U Dosyası")))
                } else {
                    Result.failure(Exception("Yerel dosyada geçerli yayın bulunamadı."))
                }
            } catch (e: Exception) {
                Result.failure(Exception("Yerel dosya okunamadı: ${e.localizedMessage}"))
            }
        }

        if (trimmedInput.startsWith("{") || trimmedInput.startsWith("[")) {
            val providers = jsonParser.parseSiteProviders(trimmedInput)
            return@withContext if (providers.isNotEmpty()) {
                Result.success(providers)
            } else {
                val repoTitle = getSavedRepositories().find { it.url == trimmedInput }?.title ?: "Özel Liste"
                val playlist = jsonParser.parse(trimmedInput, repoTitle)
                if (playlist.items.isNotEmpty()) {
                    Result.success(listOf(SiteProvider(name = repoTitle, mainUrl = "local_json", description = "Özel JSON Listesi")))
                } else {
                    Result.failure(Exception("Girdiğiniz JSON metninde eklenti veya yayın bulunamadı."))
                }
            }
        }

        try {
            val req = Request.Builder()
                .url(trimmedInput)
                .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Safari/537.36")
                .header("Accept", "application/json, text/plain, */*")
                .build()

            val jsonText = client.newCall(req).execute().use { response ->
                if (!response.isSuccessful) {
                    return@withContext Result.failure(Exception("Depo Sunucu Hatası: HTTP ${response.code}"))
                }
                response.body?.string() ?: ""
            }
            var providers = jsonParser.parseSiteProviders(jsonText)

            if (jsonText.contains("pluginLists")) {
                try {
                    val elem = JsonParser.parseString(jsonText)
                    if (elem.isJsonObject && elem.asJsonObject.has("pluginLists")) {
                        val pluginLists = elem.asJsonObject.getAsJsonArray("pluginLists")
                        val mergedProviders = providers.toMutableList()

                        for (urlElem in pluginLists) {
                            if (urlElem.isJsonPrimitive) {
                                val subUrl = urlElem.asString
                                fetchSubProviders(subUrl)?.let { subList ->
                                    mergedProviders.addAll(subList)
                                }
                            }
                        }
                        if (mergedProviders.isNotEmpty()) {
                            providers = mergedProviders.distinctBy { it.mainUrl }
                        }
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }

            if (providers.isNotEmpty()) {
                Result.success(providers)
            } else {
                val repoTitle = getSavedRepositories().find { it.url == trimmedInput }?.title ?: "Özel Liste"
                val playlist = jsonParser.parse(jsonText, repoTitle)
                if (playlist.items.isNotEmpty()) {
                    Result.success(listOf(SiteProvider(name = repoTitle, mainUrl = trimmedInput, description = "Özel Playlist Deposu")))
                } else {
                    Result.failure(Exception("Eklenen depoda geçerli eklenti veya yayın adresi bulunamadı."))
                }
            }
        } catch (e: Exception) {
            Result.failure(Exception("Depo adresi yüklenemedi: ${e.localizedMessage ?: "Bağlantı Hatası"}"))
        }
    }

    private fun fetchSubProviders(url: String): List<SiteProvider>? {
        return try {
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64)")
                .build()
            client.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) {
                    val json = resp.body?.string() ?: ""
                    jsonParser.parseSiteProviders(json)
                } else null
            }
        } catch (e: Exception) {
            null
        }
    }

    fun isDirectPlaylistProvider(provider: SiteProvider): Boolean {
        val url = provider.mainUrl
        return (url.startsWith("http", ignoreCase = true) || url.startsWith("file://", ignoreCase = true)) &&
            SiteDomainHelper.isDirectPlaylistUrl(url)
    }

    suspend fun fetchProviderCatalog(provider: SiteProvider): Result<List<ContentItem>> {
        if (isDirectPlaylistProvider(provider)) {
            val playlistRes = fetchDirectPlaylist(provider.mainUrl)
            if (playlistRes.isSuccess) {
                val items = playlistRes.getOrNull()?.items?.map { m ->
                    ContentItem(
                        title = m.title,
                        posterUrl = m.posterUrl,
                        detailUrl = m.streamUrl,
                        category = m.category,
                        providerName = provider.name
                    )
                } ?: emptyList()
                if (items.isNotEmpty()) return Result.success(items)
            }
        }
        
        if (isInatBoxProvider(provider)) {
            return inatBoxScraper.fetchCatalog(resolveProviderUrl(provider), provider.name)
        }

        val resolvedDomain = siteScraper.resolveProviderDomain(provider)
        val creds = credentialsForUrl(resolvedDomain)
        val cachedHtml = consumeCachedHtml(resolvedDomain)

        // Önce normal istek atmayı dener, Cloudflare 403 veya 503 verirse sessiz WebView doğrulaması dener
        val result = siteScraper.fetchCatalog(provider, creds?.userAgent, creds?.cookie, cachedHtml)

        if (result.isFailure) {
            val msg = result.exceptionOrNull()?.message ?: ""
            if (msg.contains("HTTP 403") || msg.contains("HTTP 503")) {
                val silent = streamSniffer.fetchPageSilently(resolvedDomain, timeoutMs = 8_000L)
                val silentPage = silent.getOrNull()
                if (silentPage != null) {
                    updateCloudflareCredentials(
                        cookie = silentPage.cookie,
                        userAgent = silentPage.userAgent,
                        html = null,
                        url = silentPage.finalUrl
                    )
                    val retry = siteScraper.fetchCatalog(
                        provider = provider,
                        ua = silentPage.userAgent.ifBlank { creds?.userAgent },
                        cookie = silentPage.cookie.ifBlank { creds?.cookie },
                        htmlFromWebView = silentPage.html
                    )
                    if (retry.isSuccess) return retry
                }
                return Result.failure(Exception("CLOUDFLARE_REQUIRED:$resolvedDomain"))
            }
        }

        return result
    }

    private suspend fun fetchDirectPlaylist(url: String) = withContext(Dispatchers.IO) {
        try {
            if (url.startsWith("file://")) {
                val path = url.removePrefix("file://")
                val file = File(path)
                if (file.exists() && file.canRead()) {
                    return@withContext Result.success(jsonParser.parse(file.readText(), "Yerel M3U Listesi"))
                }
                return@withContext Result.failure(Exception("Yerel dosya bulunamadı: $path"))
            }

            val req = Request.Builder()
                .url(url)
                .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64)")
                .build()
            client.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) {
                    val body = resp.body?.string() ?: ""
                    Result.success(jsonParser.parse(body))
                } else Result.failure(Exception("HTTP ${resp.code}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun searchProvider(
        provider: SiteProvider,
        query: String,
        allowWebViewSniffing: Boolean = true
    ): Result<List<ContentItem>> {
        if (isInatBoxProvider(provider)) {
            return inatBoxScraper.search(resolveProviderUrl(provider), query, provider.name)
                .map { items -> ProviderContentMatcher.filterAndSortByRelevance(items, query) }
        }
        val resolvedDomain = siteScraper.resolveProviderDomain(provider)
        val creds = credentialsForUrl(resolvedDomain, allowWebViewCookies = allowWebViewSniffing)
        val cachedHtml = consumeCachedHtml(resolvedDomain)
        val result = siteScraper.search(provider, query, creds?.userAgent, creds?.cookie, cachedHtml)
        if (result.isFailure) {
            val msg = result.exceptionOrNull()?.message ?: ""
            if (msg.contains("HTTP 403") || msg.contains("HTTP 503")) {
                val primarySearchUrl = siteScraper.buildPrimarySearchUrl(provider, resolvedDomain, query)
                if (!allowWebViewSniffing) {
                    return Result.failure(Exception("CLOUDFLARE_REQUIRED:$primarySearchUrl"))
                }
                // Fetch the actual search URL invisibly in WebView so TLS/WAF-protected sites
                // (e.g. FilmModu) return search results directly in the background without popping a visible dialog.
                val silentSearch = streamSniffer.fetchPageSilently(primarySearchUrl, timeoutMs = 9_000L).getOrNull()
                if (silentSearch != null) {
                    updateCloudflareCredentials(
                        cookie = silentSearch.cookie,
                        userAgent = silentSearch.userAgent,
                        html = null,
                        url = silentSearch.finalUrl
                    )
                    val parsedFromWebView = siteScraper.search(
                        provider = provider,
                        query = query,
                        ua = silentSearch.userAgent.ifBlank { creds?.userAgent },
                        cookie = silentSearch.cookie.ifBlank { creds?.cookie },
                        htmlFromWebView = silentSearch.html
                    )
                    if (parsedFromWebView.isSuccess && !parsedFromWebView.getOrNull().isNullOrEmpty()) {
                        return parsedFromWebView.map { items ->
                            ProviderContentMatcher.filterAndSortByRelevance(items, query)
                        }
                    }
                    // If the silent search page loaded cleanly (not a Cloudflare challenge), try one OkHttp search
                    // with the fresh WebView cookies; if still blocked by OkHttp TLS fingerprint, return empty
                    // cleanly instead of popping a visible website dialog in an infinite loop.
                    val retryWithFreshCookies = siteScraper.search(
                        provider = provider,
                        query = query,
                        ua = silentSearch.userAgent.ifBlank { creds?.userAgent },
                        cookie = silentSearch.cookie.ifBlank { creds?.cookie },
                        htmlFromWebView = null
                    )
                    if (retryWithFreshCookies.isSuccess) {
                        return retryWithFreshCookies.map { items ->
                            ProviderContentMatcher.filterAndSortByRelevance(items, query)
                        }
                    }
                    return parsedFromWebView.recover { emptyList() }
                }
                return Result.failure(Exception("CLOUDFLARE_REQUIRED:$primarySearchUrl"))
            }
        }
        return result.map { items -> ProviderContentMatcher.filterAndSortByRelevance(items, query) }
    }

    /**
     * Direct slug fallback for user-added custom sites whose search endpoint is JS-only/modal-only
     * or returns no results (e.g. DiziPal `/dizi/gassal`). Probes candidate URLs, verifies the page
     * title matches via [ProviderContentMatcher], and caches the fetched HTML for instant detail parsing.
     */
    suspend fun probeCustomSiteDirectMatch(
        provider: SiteProvider,
        title: String,
        originalTitle: String,
        year: String,
        expectSeries: Boolean,
        allowWebViewSniffing: Boolean = true
    ): Pair<ContentItem?, String?> = withContext(Dispatchers.IO) {
        val domain = siteScraper.resolveProviderDomain(provider)
        val candidates = siteScraper.buildDirectSlugCandidates(domain, title, originalTitle, expectSeries)
        if (candidates.isEmpty()) return@withContext null to null

        val probeClient = client.newBuilder()
            .connectTimeout(4, TimeUnit.SECONDS)
            .readTimeout(5, TimeUnit.SECONDS)
            .build()

        var cloudflareUrl: String? = null
        var triedSilentCf = false
        var timeoutCount = 0

        for (candidateUrl in candidates) {
            if (timeoutCount >= 2) break
            try {
                val req = Request.Builder()
                    .url(candidateUrl)
                    .header("Accept-Language", "tr-TR,tr;q=0.9,en-US;q=0.8")
                    .header("Referer", "$domain/")
                    .build()

                var fetchedHtml = ""
                var finalUrl = candidateUrl
                val initialCreds = credentialsForUrl(candidateUrl, allowWebViewCookies = allowWebViewSniffing)
                var usedCookie = initialCreds?.cookie.orEmpty()
                var usedUa = initialCreds?.userAgent.orEmpty()

                val code = probeClient.executeCancellable(req).use { resp ->
                    finalUrl = resp.request.url.toString()
                    if (resp.isSuccessful) {
                        val src = resp.body?.source()
                        if (src != null) {
                            src.request(2L * 1024L * 1024L)
                            val buf = src.buffer
                            val sz = buf.size.coerceAtMost(2L * 1024L * 1024L)
                            fetchedHtml = if (sz > 0L) buf.readUtf8(sz) else ""
                        }
                    }
                    resp.code
                }

                if ((code == 403 || code == 503) && allowWebViewSniffing && !triedSilentCf) {
                    triedSilentCf = true
                    val silentPage = streamSniffer.fetchPageSilently(candidateUrl, timeoutMs = 8_000L).getOrNull()
                    if (silentPage != null && silentPage.html.length > 200) {
                        fetchedHtml = silentPage.html
                        finalUrl = silentPage.finalUrl
                        usedCookie = silentPage.cookie
                        usedUa = silentPage.userAgent
                        updateCloudflareCredentials(
                            cookie = usedCookie,
                            userAgent = usedUa,
                            html = null,
                            url = finalUrl
                        )
                    } else {
                        cloudflareUrl = candidateUrl
                        break
                    }
                } else if (code == 403 || code == 503) {
                    cloudflareUrl = candidateUrl
                    break
                }

                if (fetchedHtml.length < 200) continue
                val doc = Jsoup.parse(fetchedHtml, finalUrl)
                val rawDocTitle = doc.title().lowercase(Locale.ROOT)
                if (rawDocTitle.contains("404") ||
                    rawDocTitle.contains("sayfa bulunamad") ||
                    rawDocTitle.contains("page not found") ||
                    rawDocTitle.contains("bulunamadi")
                ) continue

                val extractedTitle = listOf(
                    doc.selectFirst("h1")?.text(),
                    doc.selectFirst("meta[property=og:title]")?.attr("content"),
                    doc.title().substringBefore(" | ").substringBefore(" - ")
                ).firstNotNullOfOrNull { raw ->
                    raw?.trim()
                        ?.substringBefore(" izle")
                        ?.substringBefore(" İzle")
                        ?.trim()
                        ?.takeIf { it.length >= 2 }
                }.orEmpty()
                if (extractedTitle.isBlank()) continue

                val item = ContentItem(
                    title = extractedTitle,
                    posterUrl = doc.selectFirst("meta[property=og:image]")?.attr("content").orEmpty(),
                    detailUrl = finalUrl,
                    category = if (expectSeries) "Dizi" else "Film",
                    providerName = provider.name,
                    year = Regex("""\b((?:19|20)\d{2})\b""").find(doc.title())?.groupValues?.getOrNull(1).orEmpty()
                )
                val matched = ProviderContentMatcher.findBestMatch(
                    candidates = listOf(item),
                    title = title,
                    originalTitle = originalTitle,
                    year = year,
                    expectSeries = expectSeries
                )
                if (matched != null) {
                    android.util.Log.d("FalconTV", "Custom site direct slug matched on ${provider.name}: $finalUrl")
                    if (allowWebViewSniffing) {
                        updateCloudflareCredentials(
                            cookie = usedCookie,
                            userAgent = usedUa.ifBlank { defaultWebViewUserAgent },
                            html = fetchedHtml,
                            url = finalUrl
                        )
                    }
                    return@withContext matched to null
                }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (_: java.net.UnknownHostException) {
                break
            } catch (_: java.net.ConnectException) {
                break
            } catch (_: javax.net.ssl.SSLException) {
                break
            } catch (_: java.net.SocketTimeoutException) {
                timeoutCount++
            } catch (_: Exception) {
                // Try next slug candidate
            }
        }
        null to cloudflareUrl
    }

    /**
     * Probes common Turkish series episode URL patterns under [seriesUrl] when a custom site's
     * series detail page did not expose episode links statically (e.g. JS-rendered season tabs).
     */
    suspend fun probeCustomSiteEpisodeUrl(
        seriesUrl: String,
        season: Int,
        episode: Int,
        allowWebViewSniffing: Boolean = true
    ): String? = withContext(Dispatchers.IO) {
        val base = seriesUrl.trimEnd('/')
        if (!base.startsWith("http")) return@withContext null
        val rootOrigin = base.toHttpUrlOrNull()?.let { "${it.scheme}://${it.host}" } ?: return@withContext null
        val slug = base.substringAfterLast('/').takeIf { it.isNotBlank() }

        val candidates = linkedSetOf(
            "$base/sezon-$season/bolum-$episode",
            "$base/$season-sezon-$episode-bolum",
            "$base/$season-sezon/$episode-bolum"
        ).apply {
            if (!slug.isNullOrBlank()) {
                add("$rootOrigin/bolumler/$slug-s${season}b${episode}")
                add("$rootOrigin/$slug-$season-sezon-$episode-bolum")
                add("$rootOrigin/$slug-$season-sezon-$episode-bolum-izle")
            }
        }

        val probeClient = client.newBuilder()
            .connectTimeout(4, TimeUnit.SECONDS)
            .readTimeout(5, TimeUnit.SECONDS)
            .build()

        var timeoutCount = 0
        for (candidateUrl in candidates) {
            if (timeoutCount >= 2) break
            try {
                val req = Request.Builder()
                    .url(candidateUrl)
                    .header("Accept-Language", "tr-TR,tr;q=0.9")
                    .header("Referer", "$base/")
                    .build()
                val (code, html, finalUrl) = probeClient.executeCancellable(req).use { resp ->
                    val boundedBody = if (resp.isSuccessful) {
                        val src = resp.body?.source()
                        if (src != null) {
                            src.request(2L * 1024L * 1024L)
                            val buf = src.buffer
                            val sz = buf.size.coerceAtMost(2L * 1024L * 1024L)
                            if (sz > 0L) buf.readUtf8(sz) else ""
                        } else ""
                    } else ""
                    Triple(resp.code, boundedBody, resp.request.url.toString())
                }
                if (code !in 200..299 || html.length < 200) continue
                val titleLower = Jsoup.parse(html, finalUrl).title().lowercase(Locale.ROOT)
                if (titleLower.contains("404") || titleLower.contains("bulunamad") || titleLower.contains("not found")) continue
                if (finalUrl.trimEnd('/').equals(base, ignoreCase = true)) continue
                if (allowWebViewSniffing) {
                    val creds = credentialsForUrl(finalUrl, allowWebViewCookies = true)
                    updateCloudflareCredentials(
                        cookie = creds?.cookie.orEmpty(),
                        userAgent = creds?.userAgent ?: defaultWebViewUserAgent,
                        html = html,
                        url = finalUrl
                    )
                }
                android.util.Log.d("FalconTV", "Direct custom episode URL matched: $finalUrl")
                return@withContext finalUrl
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (_: java.net.UnknownHostException) {
                break
            } catch (_: java.net.ConnectException) {
                break
            } catch (_: javax.net.ssl.SSLException) {
                break
            } catch (_: java.net.SocketTimeoutException) {
                timeoutCount++
            } catch (_: Exception) {
                // Try next episode URL pattern
            }
        }
        null
    }

    suspend fun searchMovieWatchPageHtml(title: String): String? = withContext(Dispatchers.IO) {
        try {
            val matches = searchProvider(getHdFilmCehennemiProvider(), title).getOrNull().orEmpty()
            matches.firstOrNull { it.detailUrl.startsWith("http") }?.detailUrl
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }
    }

    suspend fun fetchContentDetail(
        detailUrl: String,
        allowWebViewSniffing: Boolean = true
    ): Result<ContentDetail> {
        if (InatBoxScraper.isInatBoxUrl(detailUrl)) {
            return inatBoxScraper.fetchContentDetail(detailUrl)
        }
        if (detailUrl.endsWith(".m3u8") || detailUrl.endsWith(".mp4") || detailUrl.contains(".m3u8?") ||
            (detailUrl.contains("vixolity", ignoreCase = true) && detailUrl.contains("/vs/", ignoreCase = true))) {
            return Result.success(
                ContentDetail(
                    title = "Direkt Yayın",
                    episodes = listOf(com.example.falcontv.data.model.Episode(title = "Hemen İzle", url = detailUrl))
                )
            )
        }

        val creds = credentialsForUrl(detailUrl, allowWebViewCookies = allowWebViewSniffing)
        val cachedHtml = consumeCachedHtml(detailUrl)
        val result = siteScraper.fetchContentDetail(detailUrl, creds?.userAgent, creds?.cookie, cachedHtml)
        if (result.isFailure) {
            val msg = result.exceptionOrNull()?.message ?: ""
            if (msg.contains("HTTP 403") || msg.contains("HTTP 503")) {
                if (!allowWebViewSniffing) {
                    return Result.failure(Exception("CLOUDFLARE_REQUIRED:$detailUrl"))
                }
                // First attempt invisible background Cloudflare clearance before ever showing a visible dialog
                val silent = streamSniffer.fetchPageSilently(detailUrl, timeoutMs = 8_000L)
                val silentPage = silent.getOrNull()
                if (silentPage != null) {
                    updateCloudflareCredentials(
                        cookie = silentPage.cookie,
                        userAgent = silentPage.userAgent,
                        html = null,
                        url = silentPage.finalUrl
                    )
                    return siteScraper.fetchContentDetail(
                        detailUrl = detailUrl,
                        ua = silentPage.userAgent,
                        cookie = silentPage.cookie,
                        htmlFromWebView = silentPage.html
                    )
                }
                return Result.failure(Exception("CLOUDFLARE_REQUIRED:$detailUrl"))
            }
        }
        return result
    }

    suspend fun extractEpisodeStream(
        episodeUrl: String,
        allowWebViewSniffing: Boolean = true
    ): Result<MediaItem> {
        if (!allowWebViewSniffing) {
            return extractEpisodeStreamLightweight(episodeUrl)
        }
        if (InatBoxScraper.isInatBoxUrl(episodeUrl)) {
            val inatRes = inatBoxScraper.extractStream(episodeUrl)
            return inatRes.fold(
                onSuccess = { extracted ->
                    suspend fun resolveInatExtracted(
                        candidate: com.example.falcontv.data.scraper.ExtractedStream,
                        sourceOptions: List<StreamSourceOption>,
                        activeId: String?
                    ): Result<MediaItem> {
                        if (candidate.isDirectStream && isDirectPlayableStreamUrl(candidate.streamUrl)) {
                            return Result.success(
                                buildNormalizedMediaItem(
                                    streamUrl = candidate.streamUrl,
                                    referer = candidate.referer ?: candidate.streamUrl,
                                    origin = candidate.headers["Origin"],
                                    userAgent = candidate.userAgent,
                                    cookie = null,
                                    extraHeaders = candidate.headers,
                                    subtitles = candidate.subtitles,
                                    sourceOptions = sourceOptions,
                                    activeSourceId = activeId,
                                    audioTrackHints = candidate.audioTrackHints,
                                    sourcePageUrl = episodeUrl
                                )
                            )
                        }
                        if (!candidate.streamUrl.startsWith("http", ignoreCase = true)) {
                            return Result.failure(Exception("InatBox oynatılabilir yayın akışı bulunamadı."))
                        }
                        val embedReferer = candidate.referer ?: candidate.streamUrl
                        val staticEmbed = siteScraper.extractFromEmbedUrl(
                            embedUrl = candidate.streamUrl,
                            referer = embedReferer,
                            ua = candidate.userAgent,
                            cookie = null
                        ).getOrNull()
                        if (staticEmbed != null && staticEmbed.isDirectStream && isDirectPlayableStreamUrl(staticEmbed.streamUrl)) {
                            return Result.success(
                                buildNormalizedMediaItem(
                                    streamUrl = staticEmbed.streamUrl,
                                    referer = staticEmbed.referer ?: embedReferer,
                                    origin = staticEmbed.headers["Origin"],
                                    userAgent = staticEmbed.userAgent ?: candidate.userAgent,
                                    cookie = null,
                                    extraHeaders = candidate.headers + staticEmbed.headers,
                                    subtitles = (staticEmbed.subtitles + candidate.subtitles).distinctBy { it.url },
                                    sourceOptions = sourceOptions,
                                    activeSourceId = activeId,
                                    sourcePageUrl = episodeUrl
                                )
                            )
                        }
                        val sniffRes = streamSniffer.sniffStreamUrl(
                            pageUrl = candidate.streamUrl,
                            timeoutMs = 15_000L,
                            referer = embedReferer
                        )
                        if (sniffRes.isFailure) {
                            StreamPlaybackUtils.logSourceFailure(
                                stage = "InatBoxEmbed",
                                sourceLabel = "InatBox",
                                targetUrl = candidate.streamUrl,
                                referer = embedReferer,
                                error = sniffRes.exceptionOrNull()
                            )
                        }
                        return sniffRes.map { res ->
                            buildSniffedMediaItem(
                                res = res,
                                fallbackReferer = embedReferer,
                                extraSubtitles = candidate.subtitles,
                                sourceOptions = sourceOptions,
                                activeSourceId = activeId,
                                sourcePageUrl = episodeUrl
                            )
                        }
                    }

                    val primaryRes = resolveInatExtracted(
                        candidate = extracted,
                        sourceOptions = extracted.sourceOptions,
                        activeId = extracted.activeSourceId
                    )
                    if (primaryRes.isSuccess) return primaryRes

                    var lastErr: Throwable? = primaryRes.exceptionOrNull()
                    val alternateVariants = extracted.sourceOptions.filter { opt ->
                        opt.id != extracted.activeSourceId && InatBoxScraper.isInatBoxUrl(opt.embedUrl)
                    }
                    for (altOpt in alternateVariants) {
                        val altExtracted = inatBoxScraper.extractStream(altOpt.embedUrl).getOrElse { err ->
                            StreamPlaybackUtils.logSourceFailure(
                                stage = "InatBoxVariant",
                                sourceLabel = "InatBox:${altOpt.label}",
                                targetUrl = altOpt.referer ?: altOpt.embedUrl,
                                referer = altOpt.referer,
                                error = err
                            )
                            lastErr = err
                            continue
                        }
                        val altResolved = resolveInatExtracted(
                            candidate = altExtracted,
                            sourceOptions = extracted.sourceOptions,
                            activeId = altOpt.id
                        )
                        if (altResolved.isSuccess) return altResolved
                        lastErr = altResolved.exceptionOrNull()
                    }
                    Result.failure(lastErr ?: Exception("InatBox oynatılabilir yayın akışı bulunamadı."))
                },
                onFailure = { err ->
                    StreamPlaybackUtils.logSourceFailure(
                        stage = "InatBoxExtract",
                        sourceLabel = "InatBox",
                        targetUrl = episodeUrl,
                        referer = episodeUrl,
                        error = err
                    )
                    Result.failure(err)
                }
            )
        }

        if (isDirectPlayableStreamUrl(episodeUrl)) {
            return Result.success(
                buildNormalizedMediaItem(
                    streamUrl = episodeUrl,
                    referer = episodeUrl,
                    sourcePageUrl = episodeUrl
                )
            )
        }

        val isKnownProtectedProvider = episodeUrl.contains("dizibox", ignoreCase = true) ||
            episodeUrl.contains("hdfilmcehennemi", ignoreCase = true) ||
            episodeUrl.contains("filmmakinesi", ignoreCase = true)

        var creds = credentialsForUrl(episodeUrl)
        val cachedHtml = consumeCachedHtml(episodeUrl)
        var staticResult = siteScraper.extractStreamFromEpisode(episodeUrl, creds?.userAgent, creds?.cookie, cachedHtml)

        // If ANY site (built-in or user-added) returned Cloudflare/WAF 403/503, try invisible background clearance first
        val initialError = staticResult.exceptionOrNull()?.message.orEmpty()
        val hitCloudflareHttpBlock = initialError.contains("HTTP 403") || initialError.contains("HTTP 503")
        if (hitCloudflareHttpBlock) {
            StreamPlaybackUtils.logSourceFailure(
                stage = "EpisodeFetch",
                sourceLabel = SiteDomainHelper.deriveSiteName(episodeUrl),
                targetUrl = episodeUrl,
                referer = episodeUrl,
                error = staticResult.exceptionOrNull()
            )
            val silent = streamSniffer.fetchPageSilently(episodeUrl, timeoutMs = 12_000L)
            val silentPage = silent.getOrNull()
            if (silentPage != null) {
                updateCloudflareCredentials(
                    cookie = silentPage.cookie,
                    userAgent = silentPage.userAgent,
                    html = null,
                    url = silentPage.finalUrl
                )
                creds = credentialsForUrl(episodeUrl)
                staticResult = siteScraper.extractStreamFromEpisode(
                    episodeUrl = episodeUrl,
                    ua = silentPage.userAgent,
                    cookie = silentPage.cookie,
                    htmlFromWebView = silentPage.html
                )
            } else {
                return Result.failure(Exception("CLOUDFLARE_REQUIRED:$episodeUrl"))
            }
        }

        val postError = staticResult.exceptionOrNull()?.message.orEmpty()
        if (postError.startsWith("NO_VIDEO_AVAILABLE:")) {
            return Result.failure(Exception(postError))
        }

        if (staticResult.isSuccess) {
            val extracted = staticResult.getOrNull()
            val stream = extracted?.streamUrl
            if (extracted != null && stream != null) {
                if (extracted.isDirectStream && isDirectPlayableStreamUrl(stream)) {
                    return Result.success(
                        buildNormalizedMediaItem(
                            streamUrl = stream,
                            referer = extracted.referer ?: episodeUrl,
                            origin = extracted.headers["Origin"],
                            userAgent = extracted.userAgent ?: creds?.userAgent,
                            cookie = credentialsForUrl(stream)?.cookie,
                            extraHeaders = extracted.headers,
                            subtitles = extracted.subtitles,
                            sourceOptions = extracted.sourceOptions,
                            activeSourceId = extracted.activeSourceId,
                            audioTrackHints = extracted.audioTrackHints,
                            sourcePageUrl = episodeUrl
                        )
                    )
                } else if (!extracted.isDirectStream && stream.startsWith("http")) {
                    // Static decoder resolved player embed URL(s) (e.g. CloseLoad / Rapidrame / RapidVid);
                    // try ALL discovered embed servers sequentially before giving up on this site.
                    val optionEmbeds = extracted.sourceOptions
                        .filterNot { it.isEpisodePage }
                        .map { it.embedUrl }
                    val embedCandidates = (listOf(stream) + extracted.fallbackEmbedUrls + optionEmbeds)
                        .filter { it.startsWith("http", ignoreCase = true) }
                        .distinct()
                        .take(10)
                    val embedReferer = extracted.referer ?: episodeUrl
                    val providerLabel = SiteDomainHelper.deriveSiteName(episodeUrl)
                    var lastErr: Throwable? = null
                    for ((idx, embedUrl) in embedCandidates.withIndex()) {
                        val matchedOption = extracted.sourceOptions.firstOrNull { it.embedUrl == embedUrl }
                        val candidateReferer = matchedOption?.referer?.takeIf { it.isNotBlank() } ?: embedReferer
                        val candidateCreds = credentialsForUrl(embedUrl) ?: creds

                        // For fallback embeds (e.g. Rapidrame after Close), try fast static decode before WebView
                        if (idx > 0) {
                            val fallbackStaticRes = siteScraper.extractFromEmbedUrl(
                                embedUrl = embedUrl,
                                referer = candidateReferer,
                                ua = candidateCreds?.userAgent,
                                cookie = candidateCreds?.cookie
                            )
                            val fallbackStatic = fallbackStaticRes.getOrNull()
                            if (fallbackStatic != null && fallbackStatic.isDirectStream &&
                                isDirectPlayableStreamUrl(fallbackStatic.streamUrl)
                            ) {
                                val matchedOptionId = matchedOption?.id ?: extracted.activeSourceId
                                return Result.success(
                                    buildNormalizedMediaItem(
                                        streamUrl = fallbackStatic.streamUrl,
                                        referer = fallbackStatic.referer ?: candidateReferer,
                                        origin = fallbackStatic.headers["Origin"],
                                        userAgent = fallbackStatic.userAgent ?: candidateCreds?.userAgent,
                                        cookie = credentialsForUrl(fallbackStatic.streamUrl)?.cookie,
                                        extraHeaders = fallbackStatic.headers,
                                        subtitles = (fallbackStatic.subtitles + extracted.subtitles).distinctBy { it.url },
                                        sourceOptions = extracted.sourceOptions,
                                        activeSourceId = matchedOptionId,
                                        sourcePageUrl = episodeUrl
                                    )
                                )
                            }
                            if (fallbackStaticRes.isFailure) {
                                StreamPlaybackUtils.logSourceFailure(
                                    stage = "EmbedStaticDecode",
                                    sourceLabel = "$providerLabel:${matchedOption?.label ?: "Embed#${idx + 1}"}",
                                    targetUrl = embedUrl,
                                    referer = candidateReferer,
                                    error = fallbackStaticRes.exceptionOrNull()
                                )
                            }
                        }

                        val sniffRes = streamSniffer.sniffStreamUrl(
                            pageUrl = embedUrl,
                            timeoutMs = 15_000L,
                            referer = candidateReferer
                        )
                        if (sniffRes.isSuccess) {
                            val res = sniffRes.getOrThrow()
                            val matchedOptionId = matchedOption?.id ?: extracted.activeSourceId
                            return Result.success(
                                buildSniffedMediaItem(
                                    res = res,
                                    fallbackReferer = candidateReferer,
                                    extraSubtitles = extracted.subtitles,
                                    sourceOptions = extracted.sourceOptions,
                                    activeSourceId = matchedOptionId,
                                    sourcePageUrl = episodeUrl
                                )
                            )
                        }
                        val err = sniffRes.exceptionOrNull()
                        StreamPlaybackUtils.logSourceFailure(
                            stage = "EmbedSniff",
                            sourceLabel = "$providerLabel:${matchedOption?.label ?: "Embed#${idx + 1}"}",
                            targetUrl = embedUrl,
                            referer = candidateReferer,
                            error = err,
                            extraDetail = "attempt=${idx + 1}/${embedCandidates.size}"
                        )
                        lastErr = err
                    }
                    // If sniffing preferred DUAL Close embed failed, fall back seamlessly to already-decoded direct stream
                    val fallbackDirect = extracted.fallbackDirectStream
                    if (fallbackDirect != null && isDirectPlayableStreamUrl(fallbackDirect.streamUrl)) {
                        return Result.success(
                            buildNormalizedMediaItem(
                                streamUrl = fallbackDirect.streamUrl,
                                referer = fallbackDirect.referer ?: episodeUrl,
                                origin = fallbackDirect.headers["Origin"],
                                userAgent = fallbackDirect.userAgent ?: creds?.userAgent,
                                cookie = credentialsForUrl(fallbackDirect.streamUrl)?.cookie,
                                extraHeaders = fallbackDirect.headers,
                                subtitles = fallbackDirect.subtitles,
                                sourceOptions = fallbackDirect.sourceOptions.ifEmpty { extracted.sourceOptions },
                                activeSourceId = fallbackDirect.activeSourceId ?: extracted.activeSourceId,
                                audioTrackHints = fallbackDirect.audioTrackHints,
                                sourcePageUrl = episodeUrl
                            )
                        )
                    }
                    return Result.failure(lastErr ?: Exception("Video oynatıcı akışı çıkarılamadı."))
                }
            }
        }

        val hasCloudflareClearance = creds?.cookie
            ?.split(";")
            ?.any { it.trim().startsWith("cf_clearance=") } == true
        val needsCloudflareFallback = isKnownProtectedProvider || hitCloudflareHttpBlock
        if (needsCloudflareFallback && !hasCloudflareClearance &&
            (postError.contains("HTTP 403") || postError.contains("HTTP 503"))) {
            return Result.failure(Exception("CLOUDFLARE_REQUIRED:$episodeUrl"))
        }

        val sniffTimeoutMs = if (needsCloudflareFallback) 20_000L else 15_000L
        val sniffResult = streamSniffer.sniffStreamUrl(episodeUrl, timeoutMs = sniffTimeoutMs, referer = episodeUrl)
        if (sniffResult.isFailure) {
            StreamPlaybackUtils.logSourceFailure(
                stage = "EpisodeSniff",
                sourceLabel = SiteDomainHelper.deriveSiteName(episodeUrl),
                targetUrl = episodeUrl,
                referer = episodeUrl,
                error = sniffResult.exceptionOrNull()
            )
        }
        if (needsCloudflareFallback && !hasCloudflareClearance && sniffResult.isFailure) {
            val error = sniffResult.exceptionOrNull()?.message.orEmpty()
            if (error.contains("timeout", ignoreCase = true) ||
                error.contains("zaman aşımı", ignoreCase = true) ||
                error.contains("HTTP 403") ||
                error.contains("HTTP 503")) {
                return Result.failure(Exception("CLOUDFLARE_REQUIRED:$episodeUrl"))
            }
        }
        return sniffResult.map { res ->
            buildSniffedMediaItem(res, episodeUrl, sourcePageUrl = episodeUrl)
        }
    }

    suspend fun extractStreamForSourceOption(
        option: StreamSourceOption,
        allOptions: List<StreamSourceOption>
    ): Result<MediaItem> {
        if (option.isEpisodePage) {
            val epResult = extractEpisodeStream(option.embedUrl)
            return epResult.map { resolved ->
                val providerTag = option.providerName.ifBlank {
                    when {
                        InatBoxScraper.isInatBoxUrl(option.embedUrl) -> "InatBox"
                        option.embedUrl.contains("dizibox", ignoreCase = true) && !option.embedUrl.contains("diziboxen", ignoreCase = true) -> "Dizibox"
                        option.embedUrl.contains("hdfilmcehennemi", ignoreCase = true) -> "HdFilmCehennemi"
                        else -> SiteDomainHelper.deriveSiteName(option.embedUrl)
                    }
                }
                val discovered = resolved.sourceOptions.map {
                    if (it.providerName.isBlank() && providerTag.isNotBlank()) it.copy(providerName = providerTag) else it
                }
                val mergedOptions = if (discovered.isNotEmpty() && providerTag.isNotBlank()) {
                    val others = allOptions.filterNot {
                        it.providerName.equals(providerTag, ignoreCase = true) ||
                            it.embedUrl.trimEnd('/').equals(option.embedUrl.trimEnd('/'), ignoreCase = true)
                    }
                    (others + discovered).distinctBy { "${it.providerName.lowercase()}|${it.embedUrl.trimEnd('/').lowercase()}" }
                } else {
                    allOptions
                }
                val matchedActiveId = resolved.activeSourceId
                    ?.takeIf { id -> mergedOptions.any { it.id == id } }
                    ?: mergedOptions.firstOrNull {
                        it.embedUrl.trimEnd('/').equals(option.embedUrl.trimEnd('/'), ignoreCase = true)
                    }?.id
                    ?: option.id
                resolved.copy(
                    sourceOptions = mergedOptions,
                    activeSourceId = matchedActiveId,
                    sourcePageUrl = option.embedUrl
                )
            }
        }

        if (InatBoxScraper.isInatBoxUrl(option.embedUrl)) {
            return extractEpisodeStream(option.embedUrl).map { resolved ->
                resolved.copy(
                    sourceOptions = allOptions,
                    activeSourceId = option.id,
                    sourcePageUrl = option.embedUrl
                )
            }
        }

        val referer = option.referer ?: option.embedUrl
        val creds = credentialsForUrl(referer) ?: credentialsForUrl(option.embedUrl)
        val staticRes = siteScraper.extractFromEmbedUrl(
            embedUrl = option.embedUrl,
            referer = referer,
            ua = creds?.userAgent,
            cookie = creds?.cookie
        )
        val extracted = staticRes.getOrNull()
        if (extracted != null && extracted.isDirectStream && isDirectPlayableStreamUrl(extracted.streamUrl)) {
            return Result.success(
                buildNormalizedMediaItem(
                    streamUrl = extracted.streamUrl,
                    referer = extracted.referer ?: referer,
                    origin = extracted.headers["Origin"],
                    userAgent = extracted.userAgent ?: creds?.userAgent,
                    cookie = credentialsForUrl(extracted.streamUrl)?.cookie,
                    extraHeaders = extracted.headers,
                    subtitles = extracted.subtitles,
                    sourceOptions = allOptions,
                    activeSourceId = option.id,
                    audioTrackHints = extracted.audioTrackHints,
                    sourcePageUrl = option.embedUrl
                )
            )
        }
        val sniffRes = streamSniffer.sniffStreamUrl(
            pageUrl = option.embedUrl,
            timeoutMs = 15_000L,
            referer = referer
        )
        if (sniffRes.isFailure) {
            StreamPlaybackUtils.logSourceFailure(
                stage = "SourceOptionSniff",
                sourceLabel = option.providerName.ifBlank { option.label },
                targetUrl = option.embedUrl,
                referer = referer,
                error = sniffRes.exceptionOrNull()
            )
        }
        return sniffRes.map { res ->
            buildSniffedMediaItem(
                res = res,
                fallbackReferer = referer,
                extraSubtitles = extracted?.subtitles.orEmpty(),
                sourceOptions = allOptions,
                activeSourceId = option.id,
                sourcePageUrl = option.embedUrl
            )
        }
    }

    /**
     * Fire TV Stick dostu hafif HTTP/API çıkarıcı:
     * Arka planda video oynatılırken 1080p taraması sırasında ASLA WebView ([streamSniffer]) açmaz.
     * Yalnızca InatBox API + statik HTML/embed çıkarıcılarını kullanır.
     */
    suspend fun extractEpisodeStreamLightweight(episodeUrl: String): Result<MediaItem> {
        if (InatBoxScraper.isInatBoxUrl(episodeUrl)) {
            val inatRes = inatBoxScraper.extractStream(episodeUrl)
            return inatRes.fold(
                onSuccess = { extracted ->
                    suspend fun resolveInatLightweight(
                        candidate: com.example.falcontv.data.scraper.ExtractedStream,
                        sourceOptions: List<StreamSourceOption>,
                        activeId: String?
                    ): Result<MediaItem> {
                        if (candidate.isDirectStream && isDirectPlayableStreamUrl(candidate.streamUrl)) {
                            return Result.success(
                                buildNormalizedMediaItem(
                                    streamUrl = candidate.streamUrl,
                                    referer = candidate.referer ?: candidate.streamUrl,
                                    origin = candidate.headers["Origin"],
                                    userAgent = candidate.userAgent,
                                    cookie = null,
                                    extraHeaders = candidate.headers,
                                    subtitles = candidate.subtitles,
                                    sourceOptions = sourceOptions,
                                    activeSourceId = activeId,
                                    audioTrackHints = candidate.audioTrackHints,
                                    sourcePageUrl = episodeUrl,
                                    allowWebViewCookies = false
                                )
                            )
                        }
                        if (!candidate.streamUrl.startsWith("http", ignoreCase = true)) {
                            return Result.failure(Exception("Hafif InatBox akışı bulunamadı."))
                        }
                        val embedReferer = candidate.referer ?: candidate.streamUrl
                        val staticEmbed = siteScraper.extractFromEmbedUrl(
                            embedUrl = candidate.streamUrl,
                            referer = embedReferer,
                            ua = candidate.userAgent,
                            cookie = null
                        ).getOrNull()
                        if (staticEmbed != null && staticEmbed.isDirectStream && isDirectPlayableStreamUrl(staticEmbed.streamUrl)) {
                            return Result.success(
                                buildNormalizedMediaItem(
                                    streamUrl = staticEmbed.streamUrl,
                                    referer = staticEmbed.referer ?: embedReferer,
                                    origin = staticEmbed.headers["Origin"],
                                    userAgent = staticEmbed.userAgent ?: candidate.userAgent,
                                    cookie = null,
                                    extraHeaders = candidate.headers + staticEmbed.headers,
                                    subtitles = (staticEmbed.subtitles + candidate.subtitles).distinctBy { it.url },
                                    sourceOptions = sourceOptions,
                                    activeSourceId = activeId,
                                    audioTrackHints = staticEmbed.audioTrackHints.ifEmpty { candidate.audioTrackHints },
                                    sourcePageUrl = episodeUrl,
                                    allowWebViewCookies = false
                                )
                            )
                        }
                        return Result.failure(Exception("WebView gerektiren InatBox embed atlandı."))
                    }

                    val primaryRes = resolveInatLightweight(
                        candidate = extracted,
                        sourceOptions = extracted.sourceOptions,
                        activeId = extracted.activeSourceId
                    )
                    if (primaryRes.isSuccess) return primaryRes

                    val alternateVariants = extracted.sourceOptions
                        .filter { opt -> opt.id != extracted.activeSourceId && InatBoxScraper.isInatBoxUrl(opt.embedUrl) }
                        .take(2)
                    for (altOpt in alternateVariants) {
                        val altExtracted = inatBoxScraper.extractStream(altOpt.embedUrl).getOrNull() ?: continue
                        val altResolved = resolveInatLightweight(
                            candidate = altExtracted,
                            sourceOptions = extracted.sourceOptions,
                            activeId = altOpt.id
                        )
                        if (altResolved.isSuccess) return altResolved
                    }
                    Result.failure(Exception("Hafif InatBox 1080p akışı bulunamadı."))
                },
                onFailure = { Result.failure(it) }
            )
        }

        if (isDirectPlayableStreamUrl(episodeUrl)) {
            return Result.success(
                buildNormalizedMediaItem(
                    streamUrl = episodeUrl,
                    referer = episodeUrl,
                    sourcePageUrl = episodeUrl,
                    allowWebViewCookies = false
                )
            )
        }

        val creds = credentialsForUrl(episodeUrl, allowWebViewCookies = false)
        val staticResult = siteScraper.extractStreamFromEpisode(
            episodeUrl = episodeUrl,
            ua = creds?.userAgent,
            cookie = creds?.cookie,
            htmlFromWebView = null,
            isPreScan = true
        )
        val extracted = staticResult.getOrNull()
            ?: return Result.failure(staticResult.exceptionOrNull() ?: Exception("Hafif akış çıkarılamadı."))

        val stream = extracted.streamUrl
        if (extracted.isDirectStream && isDirectPlayableStreamUrl(stream)) {
            return Result.success(
                buildNormalizedMediaItem(
                    streamUrl = stream,
                    referer = extracted.referer ?: episodeUrl,
                    origin = extracted.headers["Origin"],
                    userAgent = extracted.userAgent ?: creds?.userAgent,
                    cookie = credentialsForUrl(stream, allowWebViewCookies = false)?.cookie,
                    extraHeaders = extracted.headers,
                    subtitles = extracted.subtitles,
                    sourceOptions = extracted.sourceOptions,
                    activeSourceId = extracted.activeSourceId,
                    audioTrackHints = extracted.audioTrackHints,
                    sourcePageUrl = episodeUrl,
                    allowWebViewCookies = false
                )
            )
        }

        val fallbackDirect = extracted.fallbackDirectStream
        if (fallbackDirect != null && isDirectPlayableStreamUrl(fallbackDirect.streamUrl)) {
            return Result.success(
                buildNormalizedMediaItem(
                    streamUrl = fallbackDirect.streamUrl,
                    referer = fallbackDirect.referer ?: episodeUrl,
                    origin = fallbackDirect.headers["Origin"],
                    userAgent = fallbackDirect.userAgent ?: creds?.userAgent,
                    cookie = credentialsForUrl(fallbackDirect.streamUrl, allowWebViewCookies = false)?.cookie,
                    extraHeaders = fallbackDirect.headers,
                    subtitles = fallbackDirect.subtitles,
                    sourceOptions = fallbackDirect.sourceOptions.ifEmpty { extracted.sourceOptions },
                    activeSourceId = fallbackDirect.activeSourceId ?: extracted.activeSourceId,
                    audioTrackHints = fallbackDirect.audioTrackHints,
                    sourcePageUrl = episodeUrl,
                    allowWebViewCookies = false
                )
            )
        }

        if (!extracted.isDirectStream && stream.startsWith("http", ignoreCase = true)) {
            val optionEmbeds = extracted.sourceOptions
                .filterNot { it.isEpisodePage }
                .map { it.embedUrl }
            val embedCandidates = (listOf(stream) + extracted.fallbackEmbedUrls + optionEmbeds)
                .filter { it.startsWith("http", ignoreCase = true) }
                .distinct()
                .take(3)
            val embedReferer = extracted.referer ?: episodeUrl
            for (embedUrl in embedCandidates) {
                val matchedOption = extracted.sourceOptions.firstOrNull { it.embedUrl == embedUrl }
                val candidateReferer = matchedOption?.referer?.takeIf { it.isNotBlank() } ?: embedReferer
                val candidateCreds = credentialsForUrl(embedUrl, allowWebViewCookies = false) ?: creds
                val staticEmbed = siteScraper.extractFromEmbedUrl(
                    embedUrl = embedUrl,
                    referer = candidateReferer,
                    ua = candidateCreds?.userAgent,
                    cookie = candidateCreds?.cookie
                ).getOrNull()
                if (staticEmbed != null && staticEmbed.isDirectStream && isDirectPlayableStreamUrl(staticEmbed.streamUrl)) {
                    val matchedOptionId = matchedOption?.id ?: extracted.activeSourceId
                    return Result.success(
                        buildNormalizedMediaItem(
                            streamUrl = staticEmbed.streamUrl,
                            referer = staticEmbed.referer ?: candidateReferer,
                            origin = staticEmbed.headers["Origin"],
                            userAgent = staticEmbed.userAgent ?: candidateCreds?.userAgent,
                            cookie = credentialsForUrl(staticEmbed.streamUrl, allowWebViewCookies = false)?.cookie,
                            extraHeaders = staticEmbed.headers,
                            subtitles = (staticEmbed.subtitles + extracted.subtitles).distinctBy { it.url },
                            sourceOptions = extracted.sourceOptions,
                            activeSourceId = matchedOptionId,
                            audioTrackHints = staticEmbed.audioTrackHints.ifEmpty { extracted.audioTrackHints },
                            sourcePageUrl = episodeUrl,
                            allowWebViewCookies = false
                        )
                    )
                }
            }
        }

        return Result.failure(Exception("WebView gerektiren kaynak arka plan taramasında atlandı."))
    }

    /**
     * Arka plan 1080p taraması için WebView açmayan hafif kaynak çıkarıcı.
     */
    suspend fun extractStreamForSourceOptionLightweight(
        option: StreamSourceOption,
        allOptions: List<StreamSourceOption>
    ): Result<MediaItem> {
        if (option.isEpisodePage) {
            val epResult = extractEpisodeStreamLightweight(option.embedUrl)
            return epResult.map { resolved ->
                val providerTag = option.providerName.ifBlank {
                    when {
                        InatBoxScraper.isInatBoxUrl(option.embedUrl) -> "InatBox"
                        option.embedUrl.contains("dizibox", ignoreCase = true) && !option.embedUrl.contains("diziboxen", ignoreCase = true) -> "Dizibox"
                        option.embedUrl.contains("hdfilmcehennemi", ignoreCase = true) -> "HdFilmCehennemi"
                        else -> SiteDomainHelper.deriveSiteName(option.embedUrl)
                    }
                }
                val discovered = resolved.sourceOptions.map {
                    if (it.providerName.isBlank() && providerTag.isNotBlank()) it.copy(providerName = providerTag) else it
                }
                val mergedOptions = if (discovered.isNotEmpty() && providerTag.isNotBlank()) {
                    val others = allOptions.filterNot {
                        it.providerName.equals(providerTag, ignoreCase = true) ||
                            it.embedUrl.trimEnd('/').equals(option.embedUrl.trimEnd('/'), ignoreCase = true)
                    }
                    (others + discovered).distinctBy { "${it.providerName.lowercase()}|${it.embedUrl.trimEnd('/').lowercase()}" }
                } else {
                    allOptions
                }
                val matchedActiveId = resolved.activeSourceId
                    ?.takeIf { id -> mergedOptions.any { it.id == id } }
                    ?: mergedOptions.firstOrNull {
                        it.embedUrl.trimEnd('/').equals(option.embedUrl.trimEnd('/'), ignoreCase = true)
                    }?.id
                    ?: option.id
                resolved.copy(
                    sourceOptions = mergedOptions,
                    activeSourceId = matchedActiveId,
                    sourcePageUrl = option.embedUrl
                )
            }
        }

        if (InatBoxScraper.isInatBoxUrl(option.embedUrl)) {
            return extractEpisodeStreamLightweight(option.embedUrl).map { resolved ->
                resolved.copy(
                    sourceOptions = allOptions,
                    activeSourceId = option.id,
                    sourcePageUrl = option.embedUrl
                )
            }
        }

        val referer = option.referer ?: option.embedUrl
        val creds = credentialsForUrl(referer, allowWebViewCookies = false)
            ?: credentialsForUrl(option.embedUrl, allowWebViewCookies = false)
        val staticRes = siteScraper.extractFromEmbedUrl(
            embedUrl = option.embedUrl,
            referer = referer,
            ua = creds?.userAgent,
            cookie = creds?.cookie
        )
        val extracted = staticRes.getOrNull()
        if (extracted != null && extracted.isDirectStream && isDirectPlayableStreamUrl(extracted.streamUrl)) {
            return Result.success(
                buildNormalizedMediaItem(
                    streamUrl = extracted.streamUrl,
                    referer = extracted.referer ?: referer,
                    origin = extracted.headers["Origin"],
                    userAgent = extracted.userAgent ?: creds?.userAgent,
                    cookie = credentialsForUrl(extracted.streamUrl, allowWebViewCookies = false)?.cookie,
                    extraHeaders = extracted.headers,
                    subtitles = extracted.subtitles,
                    sourceOptions = allOptions,
                    activeSourceId = option.id,
                    audioTrackHints = extracted.audioTrackHints,
                    sourcePageUrl = option.embedUrl,
                    allowWebViewCookies = false
                )
            )
        }
        return Result.failure(staticRes.exceptionOrNull() ?: Exception("Hafif kaynak çıkarılamadı."))
    }

    /**
     * Quickly probes the maximum available video resolution `(width, height)` for an extracted stream
     * by inspecting its HLS master playlist (`#EXT-X-STREAM-INF:RESOLUTION=WxH`) or URL hints.
     */
    suspend fun probeStreamMaxResolution(
        mediaItem: MediaItem,
        timeoutSeconds: Long = 2L,
        timeoutMs: Long = timeoutSeconds * 1_000L
    ): Pair<Int, Int> {
        val probe = probeStreamQualityAndDuration(
            mediaItem = mediaItem,
            fetchVariantDuration = false,
            timeoutSeconds = timeoutSeconds,
            timeoutMs = timeoutMs
        )
        return probe.width to probe.height
    }

    /**
     * Lightweight HTTP probe returning both max resolution `(width, height)` and estimated VOD
     * duration (`durationMs`) from the HLS playlist when available.
     */
    suspend fun probeStreamQualityAndDuration(
        mediaItem: MediaItem,
        fetchVariantDuration: Boolean = true,
        timeoutSeconds: Long = 4L,
        timeoutMs: Long = timeoutSeconds * 1_000L
    ): SiteProviderScraper.HlsStreamProbe = withContext(Dispatchers.IO) {
        val normalized = StreamPlaybackUtils.normalizeHeadersForMediaItem(mediaItem)
        val manifestProbe = siteScraper.inspectHlsQualityAndDuration(
            streamUrl = mediaItem.streamUrl,
            headers = normalized.requestHeaders,
            fetchVariantDuration = fetchVariantDuration,
            timeoutSeconds = timeoutSeconds,
            timeoutMs = timeoutMs
        )
        if (manifestProbe.height > 0 || manifestProbe.width > 0) {
            return@withContext manifestProbe
        }
        val (hintW, hintH) = com.example.falcontv.ui.player.PlayerPlaybackHelper.inferResolutionHintFromText(
            "${mediaItem.streamUrl} ${mediaItem.category}"
        )
        manifestProbe.copy(width = hintW, height = hintH)
    }

    private fun buildNormalizedMediaItem(
        streamUrl: String,
        referer: String?,
        origin: String? = null,
        userAgent: String? = null,
        cookie: String? = null,
        extraHeaders: Map<String, String> = emptyMap(),
        subtitles: List<SubtitleTrack> = emptyList(),
        sourceOptions: List<StreamSourceOption> = emptyList(),
        activeSourceId: String? = null,
        audioTrackHints: List<String> = emptyList(),
        sourcePageUrl: String? = null,
        allowWebViewCookies: Boolean = true
    ): MediaItem {
        val streamCreds = credentialsForUrl(streamUrl, allowWebViewCookies = allowWebViewCookies)
        val mergedCookie = StreamPlaybackUtils.mergeCookieHeaders(cookie, streamCreds?.cookie)
        val normalized = StreamPlaybackUtils.normalizeHeaders(
            referer = referer,
            origin = origin,
            userAgent = userAgent ?: streamCreds?.userAgent,
            cookie = mergedCookie,
            extraHeaders = extraHeaders
        )
        return MediaItem(
            title = "Video",
            streamUrl = streamUrl,
            headers = normalized.requestHeaders,
            userAgent = normalized.userAgent,
            referer = normalized.referer,
            origin = normalized.origin,
            subtitles = subtitles,
            sourceOptions = sourceOptions,
            activeSourceId = activeSourceId,
            audioTrackHints = audioTrackHints,
            sourcePageUrl = sourcePageUrl
        )
    }

    private fun buildSniffedMediaItem(
        res: com.example.falcontv.data.scraper.StreamResult,
        fallbackReferer: String,
        extraSubtitles: List<SubtitleTrack> = emptyList(),
        sourceOptions: List<StreamSourceOption> = emptyList(),
        activeSourceId: String? = null,
        sourcePageUrl: String? = null
    ): MediaItem {
        val effectiveReferer = res.referer?.takeIf { it.isNotBlank() } ?: fallbackReferer
        val mergedSubs = (res.subtitles + extraSubtitles).distinctBy { it.url }
        return buildNormalizedMediaItem(
            streamUrl = res.url,
            referer = effectiveReferer,
            origin = res.origin,
            userAgent = res.userAgent,
            cookie = res.cookie,
            subtitles = mergedSubs,
            sourceOptions = sourceOptions,
            activeSourceId = activeSourceId,
            sourcePageUrl = sourcePageUrl
        )
    }

    internal companion object {
        fun normalizeM3uCategoryKey(categoryName: String): String =
            categoryName.trim().lowercase(Locale.ROOT)

        fun filterDeletedAndDeduplicateM3uPlaylists(
            localLists: List<UserM3uPlaylist>,
            remoteLists: List<UserM3uPlaylist>,
            deletedMap: Map<String, Long>
        ): List<UserM3uPlaylist> {
            val merged = mutableListOf<UserM3uPlaylist>()
            val seenUrls = mutableSetOf<String>()
            val seenIds = mutableSetOf<String>()

            fun addIfNewAndNotDeleted(p: UserM3uPlaylist) {
                val ts = maxOf(p.lastUpdatedAt, p.addedAt)
                val idDelTs = deletedMap[p.id] ?: 0L
                if (idDelTs > 0L && idDelTs > ts) return

                val normUrl = M3uPlaylistParser.normalizeM3uUrlKey(p.sourceUrl)
                if (normUrl.isNotBlank()) {
                    val urlDelTs = deletedMap["url:$normUrl"] ?: 0L
                    if (urlDelTs > 0L && urlDelTs > ts) return
                }

                if (seenIds.add(p.id)) {
                    if (normUrl.isNotBlank()) seenUrls.add(normUrl)
                    merged.add(p)
                } else if (normUrl.isNotBlank() && !seenUrls.contains(normUrl)) {
                    seenUrls.add(normUrl)
                    merged.add(p)
                }
            }

            localLists.forEach(::addIfNewAndNotDeleted)
            remoteLists.forEach { remote ->
                val normUrl = M3uPlaylistParser.normalizeM3uUrlKey(remote.sourceUrl)
                if (normUrl.isNotBlank() && !seenUrls.contains(normUrl)) {
                    addIfNewAndNotDeleted(remote)
                }
            }

            return merged.sortedByDescending { it.addedAt }
        }

        fun filterExcludedM3uChannels(
            channels: List<LiveTvChannel>,
            exclusions: M3uPlaylistExclusions?
        ): List<LiveTvChannel> {
            if (exclusions == null || exclusions.totalExcludedCount == 0) return channels
            val hiddenCats = exclusions.excludedCategories
            val hiddenIds = exclusions.excludedChannelIds
            return channels.filter { ch ->
                ch.id !in hiddenIds && normalizeM3uCategoryKey(ch.category) !in hiddenCats
            }
        }

        fun isDirectPlayableStreamUrl(url: String): Boolean {
            return url.contains(".m3u8", ignoreCase = true) ||
                url.contains("/m3u8", ignoreCase = true) ||
                url.contains("/m8/", ignoreCase = true) ||
                url.contains(".mp4", ignoreCase = true) ||
                url.contains("master.txt", ignoreCase = true) ||
                url.contains("junior.txt", ignoreCase = true) ||
                url.contains("/hls/", ignoreCase = true) ||
                url.contains("/hls2/", ignoreCase = true) ||
                url.contains("/api/stream.php", ignoreCase = true) ||
                url.contains("sibnet.ru", ignoreCase = true) ||
                url.contains("/embed/sheila/", ignoreCase = true) ||
                (url.contains("vixolity", ignoreCase = true) && url.contains("/vs/", ignoreCase = true))
        }
    }

    fun getDefaultSiteProviders(): List<SiteProvider> {
        return listOf(
            SiteProvider(
                name = "HdFilmCehennemi",
                mainUrl = "https://www.hdfilmcehennemi.nl",
                description = "HdFilmCehennemi — Full HD Türkçe Dublaj & Altyazılı Film/Dizi Arşivi",
                version = "v1",
                language = "TR"
            ),
            SiteProvider(
                name = "Dizibox",
                mainUrl = "https://www.dizibox.live",
                description = "Dizibox — yabancı diziler ve bölüm arşivi",
                version = "v1",
                language = "TR"
            ),
            SiteProvider(
                name = "InatBox",
                mainUrl = "https://diziboxen.top",
                description = "InatBox / InatTV — Netflix, Disney+, Prime, Exxen, Tabii, MUBI, Yabancı & Yerli Dizi/Film",
                version = "v19",
                language = "TR"
            ),
            SiteProvider(
                name = "Anizm",
                mainUrl = "https://anizm.net",
                description = "Anizm — Türkçe altyazılı anime izle",
                version = "v15",
                language = "TR"
            ),
            SiteProvider(
                name = "AsyaAnimeleri",
                mainUrl = "https://asyaanimeleri.com",
                description = "AsyaAnimeleri — Türkçe altyazılı anime ve donghua arşivi",
                version = "v21",
                language = "TR"
            ),
            SiteProvider(
                name = "AsyaDizi",
                mainUrl = "https://asyadizi.com",
                description = "AsyaDizi — Türkçe içerik ve Asya dizileri",
                version = "v14",
                language = "TR"
            ),
            SiteProvider(
                name = "Asyadizileriizle",
                mainUrl = "https://asyadizileriizle.com",
                description = "Asyadizileriizle — Türkçe içerik",
                version = "v17",
                language = "TR"
            ),
            SiteProvider(
                name = "AsyaFanatikleri",
                mainUrl = "https://asyafanatikleri.net",
                description = "Asya Fanatikleri — Kore/Çin/Japon/Tayland dizileri ve filmleri",
                version = "v13",
                language = "TR"
            ),
            SiteProvider(
                name = "AsyaFilmIzle",
                mainUrl = "https://asyafilmizle.com",
                description = "AsyaFilmIzle Kore, Çin, Japonya, Tayland dizileri ve Asya filmleri",
                version = "v6",
                language = "TR"
            ),
            SiteProvider(
                name = "AsyaMax",
                mainUrl = "https://asyamax.resmi.yt",
                description = "AsyaMax — Türkçe altyazılı Asya dizileri ve filmleri",
                version = "v7",
                language = "TR"
            ),
            SiteProvider(
                name = "AsyaWatch",
                mainUrl = "https://asyawatch.net",
                description = "AsyaWatch — Kore ve Asya web dramaları, Türkçe altyazılı",
                version = "v19",
                language = "TR"
            )
        )
    }
}
