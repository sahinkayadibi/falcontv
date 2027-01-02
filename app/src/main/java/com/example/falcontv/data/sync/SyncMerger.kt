package com.example.falcontv.data.sync

import com.example.falcontv.data.model.ContentItem
import com.example.falcontv.data.model.DiscoveryCatalogs
import com.example.falcontv.data.model.PairedDevice
import com.example.falcontv.data.model.SavedRepo
import com.example.falcontv.data.model.SiteProvider
import com.example.falcontv.data.model.UserM3uPlaylist
import com.example.falcontv.data.model.WatchProgress
import com.example.falcontv.data.model.WatchProgressHelper
import com.example.falcontv.data.parser.EpgSource
import com.example.falcontv.data.parser.LiveTvEpgManager
import com.example.falcontv.data.parser.M3uPlaylistParser
import com.example.falcontv.data.repository.MediaRepository.M3uPlaylistExclusions
import com.example.falcontv.data.scraper.SiteDomainHelper
import java.util.Locale
import java.util.UUID

/**
 * Deterministic, conflict-free merge logic for Falcon TV user data across devices.
 * Pure Kotlin (no Android framework calls) so it is 100% unit-testable.
 */
object SyncMerger {

    private const val MAX_WATCH_PROGRESS_ENTRIES = 80
    private const val MAX_TOMBSTONE_ENTRIES = 250
    private val DEVICE_NON_ALNUM_REGEX = Regex("""[^\p{L}\p{N}]+""")
    private val GENERIC_DEVICE_NAMES = setOf("cihaz", "falcon tv", "falcon cihazi", "device", "android")

    fun normalizeDeviceSignature(name: String, deviceType: String): String {
        val normName = name
            .replace('İ', 'i')
            .replace('I', 'i')
            .replace('ı', 'i')
            .replace('Ğ', 'g')
            .replace('ğ', 'g')
            .replace('Ü', 'u')
            .replace('ü', 'u')
            .replace('Ş', 's')
            .replace('ş', 's')
            .replace('Ö', 'o')
            .replace('ö', 'o')
            .replace('Ç', 'c')
            .replace('ç', 'c')
            .lowercase(Locale.ROOT)
            .replace(DEVICE_NON_ALNUM_REGEX, " ")
            .trim()
        if (normName.isBlank() || normName in GENERIC_DEVICE_NAMES) return ""
        val normType = deviceType.trim().lowercase(Locale.ROOT)
        return "$normName|$normType"
    }

    fun canonicalContentKey(item: ContentItem): String {
        val detail = safeString(item.detailUrl)
        val extracted = WatchProgressHelper.extractContentKey(detail)
        return extracted.ifBlank { detail.trim().lowercase(Locale.ROOT) }
    }

    fun canonicalSavedRepoKey(url: String): String {
        return safeString(url).trim().lowercase(Locale.ROOT)
    }

    fun isSyncableSavedRepoUrl(url: String): Boolean {
        val trimmed = safeString(url).trim()
        return trimmed.isNotBlank() && !trimmed.startsWith("file://", ignoreCase = true)
    }

    fun sanitizeWatchProgress(entry: WatchProgress): WatchProgress = WatchProgress(
        episodeKey = safeString(entry.episodeKey),
        contentKey = safeString(entry.contentKey),
        title = safeString(entry.title),
        episodeTitle = safeString(entry.episodeTitle),
        episodeCode = safeString(entry.episodeCode),
        episodeUrl = safeString(entry.episodeUrl),
        contentDetailUrl = safeString(entry.contentDetailUrl),
        posterUrl = safeString(entry.posterUrl),
        backdropUrl = safeString(entry.backdropUrl),
        category = safeString(entry.category),
        year = safeString(entry.year),
        isSeries = entry.isSeries,
        positionMs = entry.positionMs,
        durationMs = entry.durationMs,
        lastWatchedAt = entry.lastWatchedAt
    )

    fun sanitizePairedDevice(dev: PairedDevice): PairedDevice = PairedDevice(
        id = safeString(dev.id),
        name = safeString(dev.name),
        deviceType = safeString(dev.deviceType).ifBlank { "Android" },
        pairingCode = safeString(dev.pairingCode),
        pairedAt = dev.pairedAt,
        isCurrentDevice = dev.isCurrentDevice,
        lastHost = safeString(dev.lastHost),
        lastPort = dev.lastPort,
        lastSyncedAt = dev.lastSyncedAt
    )

    fun sanitizeUserM3uPlaylist(playlist: UserM3uPlaylist): UserM3uPlaylist = UserM3uPlaylist(
        id = safeString(playlist.id),
        name = safeString(playlist.name),
        sourceUrl = safeString(playlist.sourceUrl),
        rawContent = safeString(playlist.rawContent),
        channelCount = playlist.channelCount,
        enabled = playlist.enabled,
        addedAt = playlist.addedAt,
        lastUpdatedAt = playlist.lastUpdatedAt,
        isRemoteDefault = playlist.isRemoteDefault
    )

    fun sanitizeSavedRepo(repo: SavedRepo): SavedRepo = SavedRepo(
        id = safeString(repo.id).ifBlank { UUID.randomUUID().toString() },
        title = safeString(repo.title),
        url = safeString(repo.url)
    )

    fun sanitizeM3uExclusionsMap(raw: Map<*, *>?): Map<String, M3uPlaylistExclusions> {
        if (raw == null) return emptyMap()
        val result = LinkedHashMap<String, M3uPlaylistExclusions>(raw.size)
        for ((k, v) in raw) {
            val key = k as? String ?: continue
            val ex = v as? M3uPlaylistExclusions ?: continue
            val cleanCats = safeStringSet(ex.excludedCategories)
            val cleanChannels = safeStringSet(ex.excludedChannelIds)
            val cleanCatTs = safeLongMap(ex.excludedCategoryDeletedAt)
            val cleanChannelTs = safeLongMap(ex.excludedChannelDeletedAt)
            result[key] = M3uPlaylistExclusions(
                excludedCategories = cleanCats,
                excludedChannelIds = cleanChannels,
                excludedCategoryDeletedAt = cleanCatTs,
                excludedChannelDeletedAt = cleanChannelTs,
                restoredAt = ex.restoredAt.coerceAtLeast(0L)
            )
        }
        return result
    }

    fun sanitizeStringListMap(raw: Map<*, *>?): Map<String, List<String>> {
        if (raw == null) return emptyMap()
        val result = LinkedHashMap<String, List<String>>(raw.size)
        for ((k, v) in raw) {
            val key = (k as? String)?.trim()?.takeIf { it.isNotBlank() } ?: continue
            val list = (v as? List<*>)?.mapNotNull { (it as? String)?.trim()?.takeIf { s -> s.isNotBlank() } }
                ?.distinct()
                .orEmpty()
            result[key] = list
        }
        return result
    }

    fun sanitizeSnapshot(snapshot: SyncSnapshot): SyncSnapshot = SyncSnapshot(
        schemaVersion = snapshot.schemaVersion,
        deviceId = safeString(snapshot.deviceId),
        deviceName = safeString(snapshot.deviceName),
        deviceType = safeString(snapshot.deviceType).ifBlank { "Android" },
        updatedAt = snapshot.updatedAt,
        favorites = safeList(snapshot.favorites).map { it.sanitized() },
        favoriteAddedAt = safeLongMap(snapshot.favoriteAddedAt),
        favoriteDeletedAt = safeLongMap(snapshot.favoriteDeletedAt),
        savedItems = safeList(snapshot.savedItems).map { it.sanitized() },
        savedAddedAt = safeLongMap(snapshot.savedAddedAt),
        savedDeletedAt = safeLongMap(snapshot.savedDeletedAt),
        watchProgress = safeList(snapshot.watchProgress).map(::sanitizeWatchProgress),
        watchProgressDeletedAt = safeLongMap(snapshot.watchProgressDeletedAt),
        customSiteProviders = safeList(snapshot.customSiteProviders).map { it.sanitized() },
        domainOverrides = safeStringMap(snapshot.domainOverrides),
        nameOverrides = safeStringMap(snapshot.nameOverrides),
        pairedDevices = safeList(snapshot.pairedDevices).map(::sanitizePairedDevice),
        userM3uPlaylists = safeList(snapshot.userM3uPlaylists).map(::sanitizeUserM3uPlaylist),
        userM3uPlaylistsDeletedAt = safeLongMap(snapshot.userM3uPlaylistsDeletedAt),
        epgSources = safeList(snapshot.epgSources)
            .map { AccountSyncManager.sanitizeEpgSource(it) }
            .filter { it.url.isNotBlank() },
        epgSourcesDeletedAt = safeLongMap(snapshot.epgSourcesDeletedAt),
        m3uExclusions = sanitizeM3uExclusionsMap(snapshot.m3uExclusions),
        m3uExclusionsRestoredAt = snapshot.m3uExclusionsRestoredAt.coerceAtLeast(0L),
        hiddenDefaultLiveChannelKeys = safeStringSet(snapshot.hiddenDefaultLiveChannelKeys)
            .map { it.trim().lowercase(Locale.ROOT) }
            .filter { it.isNotBlank() }
            .toSet(),
        hiddenDefaultLiveChannelDeletedAt = safeLongMap(snapshot.hiddenDefaultLiveChannelDeletedAt)
            .entries
            .associate { (k, v) -> k.trim().lowercase(Locale.ROOT) to v }
            .filterKeys { it.isNotBlank() },
        hiddenDefaultLiveChannelRestoredAt = snapshot.hiddenDefaultLiveChannelRestoredAt.coerceAtLeast(0L),
        liveTvChannelOrderMap = sanitizeStringListMap(snapshot.liveTvChannelOrderMap),
        liveTvChannelOrderUpdatedAt = snapshot.liveTvChannelOrderUpdatedAt.coerceAtLeast(0L),
        liveTvChannelOrderCategoryUpdatedAt = safeLongMap(snapshot.liveTvChannelOrderCategoryUpdatedAt),
        liveTvCategoryOrder = safeList(snapshot.liveTvCategoryOrder)
            .map { it.trim() }
            .filter { it.isNotBlank() && !DiscoveryCatalogs.isSystemLiveTvCategory(it) }
            .distinct(),
        liveTvCategoryOrderUpdatedAt = snapshot.liveTvCategoryOrderUpdatedAt.coerceAtLeast(0L),
        liveTvFolderRenameMap = safeStringMap(snapshot.liveTvFolderRenameMap)
            .entries
            .mapNotNull { (k, v) ->
                val cleanKey = k.trim()
                val cleanVal = v.trim()
                if (cleanKey.isNotBlank() && cleanVal.isNotBlank() && !DiscoveryCatalogs.isSystemLiveTvCategory(cleanKey)) {
                    cleanKey to cleanVal
                } else {
                    null
                }
            }
            .toMap(),
        liveTvFolderRenameUpdatedAt = snapshot.liveTvFolderRenameUpdatedAt.coerceAtLeast(0L),
        liveTvFolderOrder = safeList(snapshot.liveTvFolderOrder)
            .map { it.trim() }
            .filter { it.isNotBlank() && !DiscoveryCatalogs.isSystemLiveTvCategory(it) }
            .distinct(),
        liveTvFolderOrderUpdatedAt = snapshot.liveTvFolderOrderUpdatedAt.coerceAtLeast(0L),
        hiddenLiveTvFolders = safeStringSet(snapshot.hiddenLiveTvFolders)
            .map { it.trim() }
            .filter { it.isNotBlank() && !DiscoveryCatalogs.isSystemLiveTvCategory(it) }
            .toSet(),
        hiddenLiveTvFoldersUpdatedAt = snapshot.hiddenLiveTvFoldersUpdatedAt.coerceAtLeast(0L),
        appSettings = snapshot.appSettings?.normalized(),
        appSettingsUpdatedAt = snapshot.appSettingsUpdatedAt.coerceAtLeast(0L),
        playbackSettings = snapshot.playbackSettings?.normalized(),
        playbackSettingsUpdatedAt = snapshot.playbackSettingsUpdatedAt,
        omdbApiKey = safeString(snapshot.omdbApiKey),
        omdbApiKeyUpdatedAt = snapshot.omdbApiKeyUpdatedAt,
        pairedDevicesDeletedAt = safeLongMap(snapshot.pairedDevicesDeletedAt),
        savedRepositories = safeList(snapshot.savedRepositories).map(::sanitizeSavedRepo),
        savedRepositoriesAddedAt = safeLongMap(snapshot.savedRepositoriesAddedAt),
        savedRepositoriesDeletedAt = safeLongMap(snapshot.savedRepositoriesDeletedAt),
        activeRepositoryUrl = safeString(snapshot.activeRepositoryUrl),
        sharedAccountEmail = safeString(snapshot.sharedAccountEmail),
        sharedAccountDisplayName = safeString(snapshot.sharedAccountDisplayName),
        sharedChannelId = safeString(snapshot.sharedChannelId),
        sharedSecretKeyBase64 = safeString(snapshot.sharedSecretKeyBase64),
        sharedCloudSyncUrl = safeString(snapshot.sharedCloudSyncUrl)
    )

    fun merge(
        local: SyncSnapshot,
        remote: SyncSnapshot,
        localDeviceId: String = local.deviceId,
        retiredLocalDeviceIds: Set<String> = emptySet()
    ): SyncSnapshot {
        val safeLocal = sanitizeSnapshot(local)
        val safeRemote = sanitizeSnapshot(remote)
        val resolvedLocalDeviceId = safeString(localDeviceId).ifBlank { safeLocal.deviceId }
        val now = maxOf(safeLocal.updatedAt, safeRemote.updatedAt, System.currentTimeMillis())

        val (mergedFavorites, mergedFavAdded, mergedFavDeleted) = mergeContentLists(
            localItems = safeLocal.favorites,
            localAddedAt = safeLocal.favoriteAddedAt,
            localDeletedAt = safeLocal.favoriteDeletedAt,
            localFallbackTs = safeLocal.updatedAt,
            remoteItems = safeRemote.favorites,
            remoteAddedAt = safeRemote.favoriteAddedAt,
            remoteDeletedAt = safeRemote.favoriteDeletedAt,
            remoteFallbackTs = safeRemote.updatedAt
        )

        val (mergedSaved, mergedSavedAdded, mergedSavedDeleted) = mergeContentLists(
            localItems = safeLocal.savedItems,
            localAddedAt = safeLocal.savedAddedAt,
            localDeletedAt = safeLocal.savedDeletedAt,
            localFallbackTs = safeLocal.updatedAt,
            remoteItems = safeRemote.savedItems,
            remoteAddedAt = safeRemote.savedAddedAt,
            remoteDeletedAt = safeRemote.savedDeletedAt,
            remoteFallbackTs = safeRemote.updatedAt
        )

        val (mergedWatchProgress, mergedWatchDeleted) = mergeWatchProgress(
            localList = safeLocal.watchProgress,
            localDeleted = safeLocal.watchProgressDeletedAt,
            remoteList = safeRemote.watchProgress,
            remoteDeleted = safeRemote.watchProgressDeletedAt
        )

        val mergedCustomSites = mergeCustomSiteProviders(
            localSites = safeLocal.customSiteProviders,
            remoteSites = safeRemote.customSiteProviders
        )

        val mergedDomainOverrides = mergeStringMaps(
            localMap = safeLocal.domainOverrides,
            localTs = safeLocal.updatedAt,
            remoteMap = safeRemote.domainOverrides,
            remoteTs = safeRemote.updatedAt
        )

        val mergedNameOverrides = mergeStringMaps(
            localMap = safeLocal.nameOverrides,
            localTs = safeLocal.updatedAt,
            remoteMap = safeRemote.nameOverrides,
            remoteTs = safeRemote.updatedAt
        )

        val (mergedDevices, mergedDevicesDeleted) = mergePairedDevices(
            localDevices = safeLocal.pairedDevices,
            remoteDevices = safeRemote.pairedDevices,
            localDeviceId = resolvedLocalDeviceId,
            localDeletedAt = safeLocal.pairedDevicesDeletedAt,
            remoteDeletedAt = safeRemote.pairedDevicesDeletedAt,
            retiredLocalDeviceIds = retiredLocalDeviceIds
        )

        val (mergedM3uPlaylists, mergedM3uDeleted, playlistIdRemap) = mergeUserM3uPlaylists(
            localList = safeLocal.userM3uPlaylists,
            localDeleted = safeLocal.userM3uPlaylistsDeletedAt,
            remoteList = safeRemote.userM3uPlaylists,
            remoteDeleted = safeRemote.userM3uPlaylistsDeletedAt
        )

        val (mergedEpgSources, mergedEpgDeleted) = mergeEpgSources(
            localList = safeLocal.epgSources,
            localDeleted = safeLocal.epgSourcesDeletedAt,
            remoteList = safeRemote.epgSources,
            remoteDeleted = safeRemote.epgSourcesDeletedAt
        )

        val (mergedSavedRepos, mergedReposAdded, mergedReposDeleted) = mergeSavedRepositories(
            localRepos = safeLocal.savedRepositories,
            localAddedAt = safeLocal.savedRepositoriesAddedAt,
            localDeletedAt = safeLocal.savedRepositoriesDeletedAt,
            localFallbackTs = safeLocal.updatedAt,
            remoteRepos = safeRemote.savedRepositories,
            remoteAddedAt = safeRemote.savedRepositoriesAddedAt,
            remoteDeletedAt = safeRemote.savedRepositoriesDeletedAt,
            remoteFallbackTs = safeRemote.updatedAt
        )

        val localActiveRepo = safeLocal.activeRepositoryUrl.takeIf(::isSyncableSavedRepoUrl).orEmpty()
        val remoteActiveRepo = safeRemote.activeRepositoryUrl.takeIf(::isSyncableSavedRepoUrl).orEmpty()

        val remoteIsNewer = safeRemote.updatedAt > safeLocal.updatedAt

        val (mergedM3uExclusions, mergedM3uExclusionsRestoredAt) = mergeM3uExclusions(
            local = safeLocal,
            remote = safeRemote,
            playlistIdRemap = playlistIdRemap
        )

        val (mergedHiddenDefaultKeys, mergedHiddenDefaultDeletedAt, mergedHiddenDefaultRestoredAt) =
            mergeHiddenDefaultLiveChannels(
                local = safeLocal,
                remote = safeRemote
            )

        val (mergedChannelOrderMap, mergedChannelOrderUpdatedAt, mergedChannelOrderCatUpdatedAt) =
            mergeLiveTvChannelOrder(
                local = safeLocal,
                remote = safeRemote
            )

        val (mergedCategoryOrder, mergedCategoryOrderUpdatedAt) = mergeLiveTvCategoryOrder(
            local = safeLocal,
            remote = safeRemote
        )

        val (mergedFolderRenameMap, mergedFolderRenameUpdatedAt) = mergeLiveTvFolderRenameMap(
            local = safeLocal,
            remote = safeRemote
        )

        val (mergedFolderOrder, mergedFolderOrderUpdatedAt) = mergeLiveTvFolderOrder(
            local = safeLocal,
            remote = safeRemote
        )

        val (mergedHiddenFolders, mergedHiddenFoldersUpdatedAt) = mergeHiddenLiveTvFolders(
            local = safeLocal,
            remote = safeRemote
        )

        val (mergedAppSettings, mergedAppSettingsUpdatedAt) = mergeAppSettings(
            local = safeLocal,
            remote = safeRemote
        )

        val (mergedPlaybackSettings, mergedPlaybackUpdatedAt) = mergePlaybackSettings(
            local = safeLocal,
            remote = safeRemote
        )

        val (mergedOmdbApiKey, mergedOmdbApiKeyUpdatedAt) = mergeOmdbApiKey(
            local = safeLocal,
            remote = safeRemote
        )

        val candidateActiveRepo = if (remoteIsNewer) {
            remoteActiveRepo.ifBlank { localActiveRepo }
        } else {
            localActiveRepo.ifBlank { remoteActiveRepo }
        }
        val activeRepoKeys = mergedSavedRepos.map { canonicalSavedRepoKey(it.url) }.toSet()
        val mergedActiveRepoUrl = when {
            candidateActiveRepo.isNotBlank() &&
                (activeRepoKeys.isEmpty() || canonicalSavedRepoKey(candidateActiveRepo) in activeRepoKeys) ->
                candidateActiveRepo
            mergedSavedRepos.isNotEmpty() -> mergedSavedRepos.first().url
            else -> ""
        }

        return SyncSnapshot(
            schemaVersion = SyncSnapshot.CURRENT_SCHEMA_VERSION,
            deviceId = resolvedLocalDeviceId,
            deviceName = safeLocal.deviceName,
            deviceType = safeLocal.deviceType,
            updatedAt = now,
            favorites = mergedFavorites,
            favoriteAddedAt = trimTombstones(mergedFavAdded),
            favoriteDeletedAt = trimTombstones(mergedFavDeleted),
            savedItems = mergedSaved,
            savedAddedAt = trimTombstones(mergedSavedAdded),
            savedDeletedAt = trimTombstones(mergedSavedDeleted),
            watchProgress = mergedWatchProgress,
            watchProgressDeletedAt = trimTombstones(mergedWatchDeleted),
            customSiteProviders = mergedCustomSites,
            domainOverrides = mergedDomainOverrides,
            nameOverrides = mergedNameOverrides,
            pairedDevices = mergedDevices,
            pairedDevicesDeletedAt = trimTombstones(mergedDevicesDeleted),
            userM3uPlaylists = mergedM3uPlaylists,
            userM3uPlaylistsDeletedAt = trimTombstones(mergedM3uDeleted),
            epgSources = mergedEpgSources,
            epgSourcesDeletedAt = trimTombstones(mergedEpgDeleted),
            savedRepositories = mergedSavedRepos,
            savedRepositoriesAddedAt = trimTombstones(mergedReposAdded),
            savedRepositoriesDeletedAt = trimTombstones(mergedReposDeleted),
            activeRepositoryUrl = mergedActiveRepoUrl,
            m3uExclusions = mergedM3uExclusions,
            m3uExclusionsRestoredAt = mergedM3uExclusionsRestoredAt,
            hiddenDefaultLiveChannelKeys = mergedHiddenDefaultKeys,
            hiddenDefaultLiveChannelDeletedAt = trimTombstones(mergedHiddenDefaultDeletedAt),
            hiddenDefaultLiveChannelRestoredAt = mergedHiddenDefaultRestoredAt,
            liveTvChannelOrderMap = mergedChannelOrderMap,
            liveTvChannelOrderUpdatedAt = mergedChannelOrderUpdatedAt,
            liveTvChannelOrderCategoryUpdatedAt = mergedChannelOrderCatUpdatedAt,
            liveTvCategoryOrder = mergedCategoryOrder,
            liveTvCategoryOrderUpdatedAt = mergedCategoryOrderUpdatedAt,
            liveTvFolderRenameMap = mergedFolderRenameMap,
            liveTvFolderRenameUpdatedAt = mergedFolderRenameUpdatedAt,
            liveTvFolderOrder = mergedFolderOrder,
            liveTvFolderOrderUpdatedAt = mergedFolderOrderUpdatedAt,
            hiddenLiveTvFolders = mergedHiddenFolders,
            hiddenLiveTvFoldersUpdatedAt = mergedHiddenFoldersUpdatedAt,
            appSettings = mergedAppSettings,
            appSettingsUpdatedAt = mergedAppSettingsUpdatedAt,
            playbackSettings = mergedPlaybackSettings,
            playbackSettingsUpdatedAt = mergedPlaybackUpdatedAt,
            omdbApiKey = mergedOmdbApiKey,
            omdbApiKeyUpdatedAt = mergedOmdbApiKeyUpdatedAt
        )
    }

    private fun mergeAppSettings(
        local: SyncSnapshot,
        remote: SyncSnapshot
    ): Pair<com.example.falcontv.data.model.AppSettings?, Long> {
        val localSettings = local.appSettings?.normalized()
        val remoteSettings = remote.appSettings?.normalized()
        if (localSettings == null && remoteSettings == null) return null to 0L
        if (localSettings == null) {
            val ts = remote.appSettingsUpdatedAt.takeIf { it > 0L } ?: remote.updatedAt
            return remoteSettings to ts
        }
        if (remoteSettings == null) {
            return localSettings to local.appSettingsUpdatedAt
        }

        val localTs = local.appSettingsUpdatedAt
        val remoteTs = remote.appSettingsUpdatedAt

        if (localTs > 0L || remoteTs > 0L) {
            return when {
                remoteTs > localTs -> remoteSettings to remoteTs
                localTs > remoteTs -> localSettings to localTs
                remote.updatedAt > local.updatedAt -> remoteSettings to remoteTs
                else -> localSettings to localTs
            }
        }

        // Migration protection: both timestamps are 0L (legacy cloud snapshot or untouched install)
        val localCustomized = localSettings.isDifferentFromDefaults()
        val remoteCustomized = remoteSettings.isDifferentFromDefaults()
        return when {
            remoteCustomized && !localCustomized -> {
                remoteSettings to (remote.updatedAt.takeIf { it > 0L } ?: 1L)
            }
            localCustomized && !remoteCustomized -> {
                localSettings to (local.updatedAt.takeIf { it > 0L } ?: 1L)
            }
            remote.updatedAt > local.updatedAt -> {
                remoteSettings to remote.updatedAt
            }
            else -> {
                localSettings to local.updatedAt
            }
        }
    }

    private fun remapM3uExclusions(
        source: Map<String, M3uPlaylistExclusions>,
        playlistIdRemap: Map<String, String>,
        fallbackTs: Long
    ): Map<String, M3uPlaylistExclusions> {
        if (source.isEmpty() || playlistIdRemap.isEmpty()) return source
        val remapped = LinkedHashMap<String, M3uPlaylistExclusions>(source.size)
        for ((pid, ex) in source) {
            val targetPid = playlistIdRemap[pid] ?: pid
            val existing = remapped[targetPid]
            if (existing == null) {
                remapped[targetPid] = ex
            } else {
                val mergedChannels = LinkedHashSet<String>(existing.excludedChannelIds).apply {
                    addAll(ex.excludedChannelIds)
                }
                val mergedChannelTs = LinkedHashMap<String, Long>(existing.excludedChannelDeletedAt)
                existing.excludedChannelIds.forEach { chId ->
                    mergedChannelTs.putIfAbsent(chId, fallbackTs)
                }
                ex.excludedChannelIds.forEach { chId ->
                    val ts = ex.excludedChannelDeletedAt[chId] ?: fallbackTs
                    mergedChannelTs[chId] = maxOf(mergedChannelTs[chId] ?: 0L, ts)
                }
                ex.excludedChannelDeletedAt.forEach { (chId, ts) ->
                    mergedChannelTs[chId] = maxOf(mergedChannelTs[chId] ?: 0L, ts)
                }

                val mergedCats = LinkedHashSet<String>(existing.excludedCategories).apply {
                    addAll(ex.excludedCategories)
                }
                val mergedCatTs = LinkedHashMap<String, Long>(existing.excludedCategoryDeletedAt)
                existing.excludedCategories.forEach { cat ->
                    mergedCatTs.putIfAbsent(cat, fallbackTs)
                }
                ex.excludedCategories.forEach { cat ->
                    val ts = ex.excludedCategoryDeletedAt[cat] ?: fallbackTs
                    mergedCatTs[cat] = maxOf(mergedCatTs[cat] ?: 0L, ts)
                }
                ex.excludedCategoryDeletedAt.forEach { (cat, ts) ->
                    mergedCatTs[cat] = maxOf(mergedCatTs[cat] ?: 0L, ts)
                }

                remapped[targetPid] = M3uPlaylistExclusions(
                    excludedCategories = mergedCats,
                    excludedChannelIds = mergedChannels,
                    excludedCategoryDeletedAt = mergedCatTs,
                    excludedChannelDeletedAt = mergedChannelTs,
                    restoredAt = maxOf(existing.restoredAt, ex.restoredAt)
                )
            }
        }
        return remapped
    }

    private fun mergeM3uExclusions(
        local: SyncSnapshot,
        remote: SyncSnapshot,
        playlistIdRemap: Map<String, String> = emptyMap()
    ): Pair<Map<String, M3uPlaylistExclusions>, Long> {
        val globalRestoredAt = maxOf(local.m3uExclusionsRestoredAt, remote.m3uExclusionsRestoredAt)
        val localFallbackTs = local.updatedAt.takeIf { it > 0L } ?: 1L
        val remoteFallbackTs = remote.updatedAt.takeIf { it > 0L } ?: 1L
        val localExclusions = remapM3uExclusions(local.m3uExclusions, playlistIdRemap, localFallbackTs)
        val remoteExclusions = remapM3uExclusions(remote.m3uExclusions, playlistIdRemap, remoteFallbackTs)
        val allPlaylistIds = LinkedHashSet<String>().apply {
            addAll(localExclusions.keys)
            addAll(remoteExclusions.keys)
        }
        val merged = LinkedHashMap<String, M3uPlaylistExclusions>(allPlaylistIds.size)

        for (pid in allPlaylistIds) {
            val lEx = localExclusions[pid]
            val rEx = remoteExclusions[pid]
            val playlistRestoredAt = maxOf(
                globalRestoredAt,
                lEx?.restoredAt ?: 0L,
                rEx?.restoredAt ?: 0L
            )

            val allChannelIds = LinkedHashSet<String>().apply {
                lEx?.let { addAll(it.excludedChannelIds); addAll(it.excludedChannelDeletedAt.keys) }
                rEx?.let { addAll(it.excludedChannelIds); addAll(it.excludedChannelDeletedAt.keys) }
            }
            val mergedChannelIds = LinkedHashSet<String>()
            val mergedChannelDeletedAt = LinkedHashMap<String, Long>()
            for (chId in allChannelIds) {
                val lTs = lEx?.excludedChannelDeletedAt?.get(chId)
                    ?: if (lEx != null && chId in lEx.excludedChannelIds) localFallbackTs else 0L
                val rTs = rEx?.excludedChannelDeletedAt?.get(chId)
                    ?: if (rEx != null && chId in rEx.excludedChannelIds) remoteFallbackTs else 0L
                val bestTs = maxOf(lTs, rTs)
                if (bestTs > 0L && bestTs > playlistRestoredAt) {
                    mergedChannelIds.add(chId)
                    mergedChannelDeletedAt[chId] = bestTs
                }
            }

            val allCatKeys = LinkedHashSet<String>().apply {
                lEx?.let { addAll(it.excludedCategories); addAll(it.excludedCategoryDeletedAt.keys) }
                rEx?.let { addAll(it.excludedCategories); addAll(it.excludedCategoryDeletedAt.keys) }
            }
            val mergedCatKeys = LinkedHashSet<String>()
            val mergedCatDeletedAt = LinkedHashMap<String, Long>()
            for (cat in allCatKeys) {
                val lTs = lEx?.excludedCategoryDeletedAt?.get(cat)
                    ?: if (lEx != null && cat in lEx.excludedCategories) localFallbackTs else 0L
                val rTs = rEx?.excludedCategoryDeletedAt?.get(cat)
                    ?: if (rEx != null && cat in rEx.excludedCategories) remoteFallbackTs else 0L
                val bestTs = maxOf(lTs, rTs)
                if (bestTs > 0L && bestTs > playlistRestoredAt) {
                    mergedCatKeys.add(cat)
                    mergedCatDeletedAt[cat] = bestTs
                }
            }

            val effectiveEntry = M3uPlaylistExclusions(
                excludedCategories = mergedCatKeys,
                excludedChannelIds = mergedChannelIds,
                excludedCategoryDeletedAt = trimTombstones(mergedCatDeletedAt),
                excludedChannelDeletedAt = trimTombstones(mergedChannelDeletedAt),
                restoredAt = playlistRestoredAt
            )
            if (effectiveEntry.totalExcludedCount > 0 || effectiveEntry.restoredAt > 0L) {
                merged[pid] = effectiveEntry
            }
        }
        return merged to globalRestoredAt
    }

    private fun mergeHiddenDefaultLiveChannels(
        local: SyncSnapshot,
        remote: SyncSnapshot
    ): Triple<Set<String>, Map<String, Long>, Long> {
        val restoredAt = maxOf(
            local.hiddenDefaultLiveChannelRestoredAt,
            remote.hiddenDefaultLiveChannelRestoredAt
        )
        val localFallbackTs = local.updatedAt.takeIf { it > 0L } ?: 1L
        val remoteFallbackTs = remote.updatedAt.takeIf { it > 0L } ?: 1L

        val allKeys = LinkedHashSet<String>().apply {
            addAll(local.hiddenDefaultLiveChannelKeys)
            addAll(local.hiddenDefaultLiveChannelDeletedAt.keys)
            addAll(remote.hiddenDefaultLiveChannelKeys)
            addAll(remote.hiddenDefaultLiveChannelDeletedAt.keys)
        }
        val activeHidden = LinkedHashSet<String>()
        val deletedAt = LinkedHashMap<String, Long>()

        for (key in allKeys) {
            val lTs = local.hiddenDefaultLiveChannelDeletedAt[key]
                ?: if (key in local.hiddenDefaultLiveChannelKeys) localFallbackTs else 0L
            val rTs = remote.hiddenDefaultLiveChannelDeletedAt[key]
                ?: if (key in remote.hiddenDefaultLiveChannelKeys) remoteFallbackTs else 0L
            val bestTs = maxOf(lTs, rTs)
            if (bestTs > 0L && bestTs > restoredAt) {
                activeHidden.add(key)
                deletedAt[key] = bestTs
            }
        }
        return Triple(activeHidden, deletedAt, restoredAt)
    }

    private fun mergeLiveTvChannelOrder(
        local: SyncSnapshot,
        remote: SyncSnapshot
    ): Triple<Map<String, List<String>>, Long, Map<String, Long>> {
        val allCategories = LinkedHashSet<String>().apply {
            addAll(local.liveTvChannelOrderMap.keys)
            addAll(remote.liveTvChannelOrderMap.keys)
        }
        val mergedMap = LinkedHashMap<String, List<String>>(allCategories.size)
        val mergedCatTs = LinkedHashMap<String, Long>(allCategories.size)

        for (cat in allCategories) {
            val lOrder = local.liveTvChannelOrderMap[cat]
            val rOrder = remote.liveTvChannelOrderMap[cat]
            val lTs = local.liveTvChannelOrderCategoryUpdatedAt[cat]
                ?: if (lOrder != null) local.liveTvChannelOrderUpdatedAt else 0L
            val rTs = remote.liveTvChannelOrderCategoryUpdatedAt[cat]
                ?: if (rOrder != null) remote.liveTvChannelOrderUpdatedAt else 0L

            val pickRemote = when {
                lOrder == null && rOrder != null -> true
                lOrder != null && rOrder == null -> false
                rTs > lTs -> true
                lTs > rTs -> false
                else -> remote.updatedAt > local.updatedAt
            }
            if (pickRemote && rOrder != null) {
                mergedMap[cat] = rOrder
                val ts = rTs.takeIf { it > 0L } ?: remote.liveTvChannelOrderUpdatedAt
                if (ts > 0L) mergedCatTs[cat] = ts
            } else if (lOrder != null) {
                mergedMap[cat] = lOrder
                val ts = lTs.takeIf { it > 0L } ?: local.liveTvChannelOrderUpdatedAt
                if (ts > 0L) mergedCatTs[cat] = ts
            }
        }

        val overallTs = maxOf(
            local.liveTvChannelOrderUpdatedAt,
            remote.liveTvChannelOrderUpdatedAt,
            mergedCatTs.values.maxOrNull() ?: 0L
        )
        return Triple(mergedMap, overallTs, mergedCatTs)
    }

    private fun mergeLiveTvCategoryOrder(
        local: SyncSnapshot,
        remote: SyncSnapshot
    ): Pair<List<String>, Long> {
        val lOrder = local.liveTvCategoryOrder
        val rOrder = remote.liveTvCategoryOrder
        if (lOrder.isEmpty() && rOrder.isEmpty()) {
            return emptyList<String>() to maxOf(local.liveTvCategoryOrderUpdatedAt, remote.liveTvCategoryOrderUpdatedAt)
        }
        val lTs = local.liveTvCategoryOrderUpdatedAt
        val rTs = remote.liveTvCategoryOrderUpdatedAt
        val pickRemote = when {
            lOrder.isEmpty() -> true
            rOrder.isEmpty() -> false
            rTs > lTs -> true
            lTs > rTs -> false
            else -> remote.updatedAt > local.updatedAt
        }
        return if (pickRemote) {
            rOrder to maxOf(rTs, lTs)
        } else {
            lOrder to maxOf(lTs, rTs)
        }
    }

    private fun mergeLiveTvFolderRenameMap(
        local: SyncSnapshot,
        remote: SyncSnapshot
    ): Pair<Map<String, String>, Long> {
        val lMap = local.liveTvFolderRenameMap
        val rMap = remote.liveTvFolderRenameMap
        val lTs = local.liveTvFolderRenameUpdatedAt
        val rTs = remote.liveTvFolderRenameUpdatedAt
        if (lTs > 0L || rTs > 0L) {
            return when {
                rTs > lTs -> rMap to rTs
                lTs > rTs -> lMap to lTs
                else -> mergeStringMaps(lMap, local.updatedAt, rMap, remote.updatedAt) to maxOf(lTs, rTs)
            }
        }
        return mergeStringMaps(lMap, local.updatedAt, rMap, remote.updatedAt) to 0L
    }

    private fun mergeLiveTvFolderOrder(
        local: SyncSnapshot,
        remote: SyncSnapshot
    ): Pair<List<String>, Long> {
        val lOrder = local.liveTvFolderOrder.ifEmpty { local.liveTvCategoryOrder }
        val rOrder = remote.liveTvFolderOrder.ifEmpty { remote.liveTvCategoryOrder }
        val lTs = maxOf(local.liveTvFolderOrderUpdatedAt, local.liveTvCategoryOrderUpdatedAt)
        val rTs = maxOf(remote.liveTvFolderOrderUpdatedAt, remote.liveTvCategoryOrderUpdatedAt)
        if (lOrder.isEmpty() && rOrder.isEmpty()) {
            return emptyList<String>() to maxOf(lTs, rTs)
        }
        val pickRemote = when {
            lOrder.isEmpty() -> true
            rOrder.isEmpty() -> false
            rTs > lTs -> true
            lTs > rTs -> false
            else -> remote.updatedAt > local.updatedAt
        }
        return if (pickRemote) {
            rOrder to maxOf(rTs, lTs)
        } else {
            lOrder to maxOf(lTs, rTs)
        }
    }

    private fun mergeHiddenLiveTvFolders(
        local: SyncSnapshot,
        remote: SyncSnapshot
    ): Pair<Set<String>, Long> {
        val lSet = local.hiddenLiveTvFolders
        val rSet = remote.hiddenLiveTvFolders
        val lTs = local.hiddenLiveTvFoldersUpdatedAt
        val rTs = remote.hiddenLiveTvFoldersUpdatedAt
        if (lTs > 0L || rTs > 0L) {
            return when {
                rTs > lTs -> rSet to rTs
                lTs > rTs -> lSet to lTs
                else -> (lSet + rSet) to maxOf(lTs, rTs)
            }
        }
        return (lSet + rSet) to 0L
    }

    private fun mergeOmdbApiKey(
        local: SyncSnapshot,
        remote: SyncSnapshot
    ): Pair<String, Long> {
        val localKey = local.omdbApiKey.orEmpty().trim()
        val remoteKey = remote.omdbApiKey.orEmpty().trim()
        val localTs = local.omdbApiKeyUpdatedAt
        val remoteTs = remote.omdbApiKeyUpdatedAt

        if (localTs > 0L || remoteTs > 0L) {
            return when {
                remoteTs > localTs -> remoteKey to remoteTs
                localTs > remoteTs -> localKey to localTs
                remoteKey.isNotBlank() && localKey.isBlank() -> remoteKey to remoteTs
                localKey.isNotBlank() && remoteKey.isBlank() -> localKey to localTs
                remote.updatedAt > local.updatedAt -> remoteKey to remoteTs
                else -> localKey to localTs
            }
        }

        // Migration protection: both timestamps are 0L (legacy snapshot or untouched install)
        return when {
            remoteKey.isNotBlank() && localKey.isBlank() -> {
                remoteKey to (remote.updatedAt.takeIf { it > 0L } ?: 1L)
            }
            localKey.isNotBlank() && remoteKey.isBlank() -> {
                localKey to (local.updatedAt.takeIf { it > 0L } ?: 1L)
            }
            remote.updatedAt > local.updatedAt -> {
                remoteKey to 0L
            }
            else -> {
                localKey to 0L
            }
        }
    }

    private fun mergePlaybackSettings(
        local: SyncSnapshot,
        remote: SyncSnapshot
    ): Pair<com.example.falcontv.data.model.PlaybackSettings?, Long> {
        val localSettings = local.playbackSettings?.normalized()
        val remoteSettings = remote.playbackSettings?.normalized()
        if (localSettings == null && remoteSettings == null) return null to 0L
        if (localSettings == null) {
            val ts = remote.playbackSettingsUpdatedAt.takeIf { it > 0L } ?: remote.updatedAt
            return remoteSettings to ts
        }
        if (remoteSettings == null) {
            return localSettings to local.playbackSettingsUpdatedAt
        }

        val localTs = local.playbackSettingsUpdatedAt
        val remoteTs = remote.playbackSettingsUpdatedAt

        if (localTs > 0L || remoteTs > 0L) {
            return when {
                remoteTs > localTs -> remoteSettings to remoteTs
                localTs > remoteTs -> localSettings to localTs
                remote.updatedAt > local.updatedAt -> remoteSettings to remoteTs
                else -> localSettings to localTs
            }
        }

        // Migration protection: both timestamps are 0L (legacy cloud snapshot or fresh install)
        val localCustomized = localSettings.isDifferentFromDefaults()
        val remoteCustomized = remoteSettings.isDifferentFromDefaults()
        return when {
            remoteCustomized && !localCustomized -> {
                remoteSettings to (remote.updatedAt.takeIf { it > 0L } ?: 1L)
            }
            localCustomized && !remoteCustomized -> {
                localSettings to (local.updatedAt.takeIf { it > 0L } ?: 1L)
            }
            remote.updatedAt > local.updatedAt -> {
                remoteSettings to remote.updatedAt
            }
            else -> {
                localSettings to local.updatedAt
            }
        }
    }

    private fun mergeContentLists(
        localItems: List<ContentItem>,
        localAddedAt: Map<String, Long>,
        localDeletedAt: Map<String, Long>,
        localFallbackTs: Long,
        remoteItems: List<ContentItem>,
        remoteAddedAt: Map<String, Long>,
        remoteDeletedAt: Map<String, Long>,
        remoteFallbackTs: Long
    ): Triple<List<ContentItem>, Map<String, Long>, Map<String, Long>> {
        val localByKey = LinkedHashMap<String, ContentItem>()
        safeList(localItems).forEach { rawItem ->
            val item = rawItem.sanitized()
            val key = canonicalContentKey(item)
            if (key.isNotBlank() && !localByKey.containsKey(key)) {
                localByKey[key] = item
            }
        }
        val remoteByKey = LinkedHashMap<String, ContentItem>()
        safeList(remoteItems).forEach { rawItem ->
            val item = rawItem.sanitized()
            val key = canonicalContentKey(item)
            if (key.isNotBlank() && !remoteByKey.containsKey(key)) {
                remoteByKey[key] = item
            }
        }

        val allKeys = LinkedHashSet<String>().apply {
            addAll(localByKey.keys)
            addAll(remoteByKey.keys)
            addAll(localAddedAt.keys)
            addAll(remoteAddedAt.keys)
            addAll(localDeletedAt.keys)
            addAll(remoteDeletedAt.keys)
        }

        val mergedAdded = HashMap<String, Long>()
        val mergedDeleted = HashMap<String, Long>()
        val activeEntries = ArrayList<Pair<Long, ContentItem>>()

        val safeLocalFallback = if (localFallbackTs > 0L) localFallbackTs else 1L
        val safeRemoteFallback = if (remoteFallbackTs > 0L) remoteFallbackTs else 1L

        for (key in allKeys) {
            val localItem = localByKey[key]
            val remoteItem = remoteByKey[key]

            val localAdd = localAddedAt[key] ?: if (localItem != null) safeLocalFallback else 0L
            val remoteAdd = remoteAddedAt[key] ?: if (remoteItem != null) safeRemoteFallback else 0L
            val bestAdd = maxOf(localAdd, remoteAdd)
            if (bestAdd > 0L) mergedAdded[key] = bestAdd

            val localDel = localDeletedAt[key] ?: 0L
            val remoteDel = remoteDeletedAt[key] ?: 0L
            val bestDel = maxOf(localDel, remoteDel)
            if (bestDel > 0L) mergedDeleted[key] = bestDel

            // Item stays active unless a strictly newer delete tombstone supersedes the add timestamp
            if (bestAdd > 0L && bestAdd >= bestDel) {
                val chosen = when {
                    localItem != null && remoteItem == null -> localItem.sanitized()
                    localItem == null && remoteItem != null -> remoteItem.sanitized()
                    localItem != null && remoteItem != null -> {
                        if (remoteAdd > localAdd) preferRicherContentItem(remoteItem, localItem)
                        else preferRicherContentItem(localItem, remoteItem)
                    }
                    else -> null
                }
                if (chosen != null) {
                    activeEntries.add(bestAdd to chosen)
                }
            }
        }

        val sortedItems = activeEntries
            .sortedByDescending { it.first }
            .map { it.second }

        return Triple(sortedItems, mergedAdded, mergedDeleted)
    }

    internal fun preferRicherContentItem(primary: ContentItem, fallback: ContentItem): ContentItem {
        val p = primary.sanitized()
        val f = fallback.sanitized()
        val pPoster = p.posterUrl
        val fPoster = f.posterUrl
        val pYear = p.year
        val fYear = f.year
        val pCat = p.category
        val fCat = f.category
        val pProv = p.providerName
        val fProv = f.providerName
        val pRating = p.rating
        val fRating = f.rating
        val pBackdrop = p.backdropUrl.orEmpty()
        val fBackdrop = f.backdropUrl.orEmpty()
        val pLogo = p.logoUrl.orEmpty()
        val fLogo = f.logoUrl.orEmpty()
        val pPlatformLogo = p.platformLogoUrl.orEmpty()
        val fPlatformLogo = f.platformLogoUrl.orEmpty()
        val pOverview = p.overview.orEmpty()
        val fOverview = f.overview.orEmpty()
        val pAgeRating = p.safeAgeRating
        val fAgeRating = f.safeAgeRating
        val resolvedGenres = p.genreIds?.takeIf { it.isNotEmpty() } ?: f.genreIds
        val resolvedPlatforms = p.platforms?.takeIf { it.isNotEmpty() } ?: f.platforms

        return p.copy(
            id = p.id.ifBlank { f.id },
            title = p.title.ifBlank { f.title },
            detailUrl = p.detailUrl.ifBlank { f.detailUrl },
            posterUrl = pPoster.ifBlank { fPoster },
            year = pYear.ifBlank { fYear },
            category = pCat.ifBlank { fCat },
            providerName = pProv.ifBlank { fProv },
            rating = pRating.ifBlank { fRating },
            backdropUrl = pBackdrop.ifBlank { fBackdrop },
            logoUrl = pLogo.ifBlank { fLogo },
            genreIds = resolvedGenres,
            platforms = resolvedPlatforms,
            platformLogoUrl = pPlatformLogo.ifBlank { fPlatformLogo }.takeIf { it.isNotBlank() },
            isPlatformLogoSquare = if (pPlatformLogo.isNotBlank()) p.isPlatformLogoSquare else f.isPlatformLogoSquare,
            overview = pOverview.ifBlank { fOverview }.takeIf { it.isNotBlank() },
            isAdult = p.isAdult || f.isAdult,
            ageRating = pAgeRating.ifBlank { fAgeRating }.takeIf { it.isNotBlank() }
        )
    }

    private fun mergeWatchProgress(
        localList: List<WatchProgress>,
        localDeleted: Map<String, Long>,
        remoteList: List<WatchProgress>,
        remoteDeleted: Map<String, Long>
    ): Pair<List<WatchProgress>, Map<String, Long>> {
        val mergedDeleted = HashMap<String, Long>()
        (localDeleted.keys + remoteDeleted.keys).forEach { key ->
            val maxTs = maxOf(localDeleted[key] ?: 0L, remoteDeleted[key] ?: 0L)
            if (maxTs > 0L) mergedDeleted[key] = maxTs
        }

        val byEpisodeKey = HashMap<String, WatchProgress>()

        fun consider(rawEntry: WatchProgress) {
            val entry = sanitizeWatchProgress(rawEntry)
            val epKey = entry.episodeKey.ifBlank { WatchProgressHelper.normalizeEpisodeKey(entry.episodeUrl) }
            if (epKey.isBlank() || entry.durationMs <= 0L) return
            val contentKey = entry.contentKey.ifBlank {
                WatchProgressHelper.extractContentKey(entry.episodeUrl, entry.contentDetailUrl)
            }
            val deletedAt = mergedDeleted[contentKey] ?: 0L
            if (deletedAt > entry.lastWatchedAt) return

            val normalized = entry.copy(episodeKey = epKey, contentKey = contentKey)
            val existing = byEpisodeKey[epKey]
            if (existing == null) {
                byEpisodeKey[epKey] = normalized
            } else {
                val incomingWins = normalized.lastWatchedAt > existing.lastWatchedAt ||
                    (normalized.lastWatchedAt == existing.lastWatchedAt && normalized.positionMs > existing.positionMs)
                if (incomingWins) {
                    byEpisodeKey[epKey] = normalized.copy(
                        posterUrl = normalized.posterUrl.ifBlank { existing.posterUrl },
                        backdropUrl = normalized.backdropUrl.ifBlank { existing.backdropUrl },
                        episodeTitle = normalized.episodeTitle.ifBlank { existing.episodeTitle },
                        episodeCode = normalized.episodeCode.ifBlank { existing.episodeCode }
                    )
                }
            }
        }

        localList.forEach(::consider)
        remoteList.forEach(::consider)

        val sorted = byEpisodeKey.values
            .sortedByDescending { it.lastWatchedAt }
            .take(MAX_WATCH_PROGRESS_ENTRIES)

        return sorted to mergedDeleted
    }

    private fun mergeCustomSiteProviders(
        localSites: List<SiteProvider>,
        remoteSites: List<SiteProvider>
    ): List<SiteProvider> {
        val byHost = LinkedHashMap<String, SiteProvider>()

        fun keyFor(site: SiteProvider): String {
            val host = SiteDomainHelper.extractHostDisplay(site.mainUrl).lowercase(Locale.ROOT)
            return host.ifBlank { site.mainUrl.trim().lowercase(Locale.ROOT) }
        }

        localSites.filter { it.isCustom }.forEach { site ->
            val key = keyFor(site)
            if (key.isNotBlank()) byHost[key] = site
        }
        remoteSites.filter { it.isCustom }.forEach { site ->
            val key = keyFor(site)
            if (key.isNotBlank() && !byHost.containsKey(key)) {
                byHost[key] = site
            }
        }
        return byHost.values.toList()
    }

    private fun mergeStringMaps(
        localMap: Map<String, String>,
        localTs: Long,
        remoteMap: Map<String, String>,
        remoteTs: Long
    ): Map<String, String> {
        val result = LinkedHashMap<String, String>()
        if (remoteTs > localTs) {
            result.putAll(localMap)
            result.putAll(remoteMap)
        } else {
            result.putAll(remoteMap)
            result.putAll(localMap)
        }
        return result
    }

    fun deduplicatePairedDevices(
        devices: List<PairedDevice>,
        localDeviceId: String,
        retiredDeviceIds: Set<String> = emptySet(),
        deletedAtById: Map<String, Long> = emptyMap()
    ): List<PairedDevice> {
        val byId = LinkedHashMap<String, PairedDevice>()

        fun mergePair(a: PairedDevice, b: PairedDevice): PairedDevice {
            val aIsCurrent = a.id == localDeviceId
            val bIsCurrent = b.id == localDeviceId
            val aActivity = maxOf(a.lastSyncedAt, a.pairedAt)
            val bActivity = maxOf(b.lastSyncedAt, b.pairedAt)
            val primary = when {
                aIsCurrent && !bIsCurrent -> a
                bIsCurrent && !aIsCurrent -> b
                bActivity > aActivity -> b
                aActivity > bActivity -> a
                b.lastHost.isNotBlank() && a.lastHost.isBlank() -> b
                else -> a
            }
            val secondary = if (primary === a) b else a
            return primary.copy(
                isCurrentDevice = primary.id == localDeviceId,
                name = primary.name.ifBlank { secondary.name },
                deviceType = primary.deviceType.ifBlank { secondary.deviceType },
                pairingCode = primary.pairingCode.ifBlank { secondary.pairingCode },
                lastHost = primary.lastHost.ifBlank { secondary.lastHost },
                lastPort = if (primary.lastPort > 0) primary.lastPort else secondary.lastPort,
                pairedAt = maxOf(primary.pairedAt, secondary.pairedAt),
                lastSyncedAt = maxOf(primary.lastSyncedAt, secondary.lastSyncedAt)
            )
        }

        // Pass 1: Normalize IDs, skip retired/deleted entries, and merge identical device IDs
        for (rawEntry in safeList(devices)) {
            val raw = sanitizePairedDevice(rawEntry)
            val resolvedId = if (raw.id == "current_device") localDeviceId else raw.id.trim()
            if (resolvedId.isBlank()) continue
            if (resolvedId != localDeviceId && resolvedId in retiredDeviceIds) continue
            val activityTs = maxOf(raw.lastSyncedAt, raw.pairedAt)
            val deletedTs = deletedAtById[resolvedId] ?: 0L
            if (resolvedId != localDeviceId && deletedTs > activityTs) continue

            val normalized = raw.copy(
                id = resolvedId,
                isCurrentDevice = resolvedId == localDeviceId
            )
            val existing = byId[resolvedId]
            byId[resolvedId] = if (existing == null) normalized else mergePair(existing, normalized)
        }

        // Pass 2: Deduplicate physically identical devices (same normalized model/name + type)
        val bySignature = LinkedHashMap<String, PairedDevice>()
        val unkeyed = ArrayList<PairedDevice>()

        for (device in byId.values) {
            val sig = normalizeDeviceSignature(device.name, device.deviceType)
            if (sig.isBlank()) {
                unkeyed.add(device)
            } else {
                val existing = bySignature[sig]
                bySignature[sig] = if (existing == null) device else mergePair(existing, device)
            }
        }

        return (bySignature.values + unkeyed)
            .sortedWith(
                compareByDescending<PairedDevice> { it.isCurrentDevice }
                    .thenByDescending { maxOf(it.lastSyncedAt, it.pairedAt) }
                    .thenByDescending { it.pairedAt }
            )
    }

    private fun mergePairedDevices(
        localDevices: List<PairedDevice>,
        remoteDevices: List<PairedDevice>,
        localDeviceId: String,
        localDeletedAt: Map<String, Long>,
        remoteDeletedAt: Map<String, Long>,
        retiredLocalDeviceIds: Set<String>
    ): Pair<List<PairedDevice>, Map<String, Long>> {
        val mergedDeleted = HashMap<String, Long>()
        (localDeletedAt.keys + remoteDeletedAt.keys).forEach { id ->
            val maxTs = maxOf(localDeletedAt[id] ?: 0L, remoteDeletedAt[id] ?: 0L)
            if (maxTs > 0L) mergedDeleted[id] = maxTs
        }
        val now = System.currentTimeMillis()
        retiredLocalDeviceIds.forEach { retiredId ->
            if (retiredId.isNotBlank() && retiredId != localDeviceId) {
                mergedDeleted[retiredId] = maxOf(mergedDeleted[retiredId] ?: 0L, now)
            }
        }

        val deduped = deduplicatePairedDevices(
            devices = localDevices + remoteDevices,
            localDeviceId = localDeviceId,
            retiredDeviceIds = retiredLocalDeviceIds,
            deletedAtById = mergedDeleted
        )
        return deduped to mergedDeleted
    }

    private fun mergeUserM3uPlaylists(
        localList: List<UserM3uPlaylist>,
        localDeleted: Map<String, Long>,
        remoteList: List<UserM3uPlaylist>,
        remoteDeleted: Map<String, Long>
    ): Triple<List<UserM3uPlaylist>, Map<String, Long>, Map<String, String>> {
        val mergedDeleted = HashMap<String, Long>()
        (localDeleted.keys + remoteDeleted.keys).forEach { key ->
            val maxTs = maxOf(localDeleted[key] ?: 0L, remoteDeleted[key] ?: 0L)
            if (maxTs > 0L) mergedDeleted[key] = maxTs
        }

        val byKey = LinkedHashMap<String, UserM3uPlaylist>()
        val originalIdsByKey = LinkedHashMap<String, MutableSet<String>>()

        fun keyFor(p: UserM3uPlaylist): Pair<String, String> {
            val urlKey = M3uPlaylistParser.normalizeM3uUrlKey(p.sourceUrl)
            return if (urlKey.isNotBlank()) "url:$urlKey" to urlKey else "id:${p.id}" to ""
        }

        fun consider(rawPlaylist: UserM3uPlaylist) {
            val playlist = sanitizeUserM3uPlaylist(rawPlaylist)
            if (playlist.id.isBlank()) return
            val (key, urlKey) = keyFor(playlist)
            val canonicalId = if (urlKey.isNotBlank()) {
                M3uPlaylistParser.canonicalM3uPlaylistId(urlKey)
            } else {
                playlist.id
            }
            val normalizedPlaylist = if (urlKey.isNotBlank()) {
                playlist.copy(
                    id = canonicalId,
                    sourceUrl = M3uPlaylistParser.normalizeM3uSourceUrl(playlist.sourceUrl)
                )
            } else {
                playlist
            }
            val ts = maxOf(normalizedPlaylist.lastUpdatedAt, normalizedPlaylist.addedAt)
            val delTs = maxOf(
                mergedDeleted[playlist.id] ?: 0L,
                mergedDeleted[canonicalId] ?: 0L,
                mergedDeleted[key] ?: 0L
            )
            if (delTs > ts) return

            originalIdsByKey.getOrPut(key) { LinkedHashSet() }.add(playlist.id)

            val existing = byKey[key]
            if (existing == null) {
                byKey[key] = normalizedPlaylist
            } else {
                val existingTs = maxOf(existing.lastUpdatedAt, existing.addedAt)
                val incomingWins = when {
                    ts > existingTs -> true
                    ts < existingTs -> false
                    !normalizedPlaylist.isRemoteDefault && existing.isRemoteDefault -> true
                    normalizedPlaylist.isRemoteDefault && !existing.isRemoteDefault -> false
                    else -> normalizedPlaylist.channelCount > existing.channelCount
                }
                val primary = if (incomingWins) normalizedPlaylist else existing
                val fallback = if (incomingWins) existing else normalizedPlaylist
                byKey[key] = primary.copy(
                    id = canonicalId,
                    rawContent = primary.rawContent.ifBlank { fallback.rawContent },
                    channelCount = if (primary.channelCount > 0) primary.channelCount else fallback.channelCount
                )
            }
        }

        localList.forEach(::consider)
        remoteList.forEach(::consider)

        val playlistIdRemap = LinkedHashMap<String, String>()
        for ((key, winner) in byKey) {
            originalIdsByKey[key].orEmpty().forEach { origId ->
                if (origId.isNotBlank() && origId != winner.id) {
                    playlistIdRemap[origId] = winner.id
                }
            }
        }

        val sorted = byKey.values
            .sortedByDescending { it.addedAt }
        return Triple(sorted, mergedDeleted, playlistIdRemap)
    }

    internal fun mergeEpgSources(
        localList: List<EpgSource>,
        localDeleted: Map<String, Long>,
        remoteList: List<EpgSource>,
        remoteDeleted: Map<String, Long>
    ): Pair<List<EpgSource>, Map<String, Long>> {
        val mergedDeleted = HashMap<String, Long>()
        (localDeleted.keys + remoteDeleted.keys).forEach { key ->
            val maxTs = maxOf(localDeleted[key] ?: 0L, remoteDeleted[key] ?: 0L)
            if (maxTs > 0L) mergedDeleted[key] = maxTs
        }

        val byKey = LinkedHashMap<String, EpgSource>()

        fun effectiveTs(source: EpgSource): Long =
            if (source.editedAt > 0L) source.editedAt else maxOf(source.lastUpdatedAt, source.addedAt)

        fun consider(rawSource: EpgSource) {
            val source = AccountSyncManager.sanitizeEpgSource(rawSource)
            if (source.url.isBlank()) return
            val urlKey = LiveTvEpgManager.canonicalSourceKey(source.url)
            val key = if (urlKey.isNotBlank()) "url:$urlKey" else "id:${source.id}"
            val ts = effectiveTs(source)
            val delTs = maxOf(
                mergedDeleted[source.id] ?: 0L,
                mergedDeleted[key] ?: 0L,
                if (urlKey.isNotBlank()) mergedDeleted[urlKey] ?: 0L else 0L
            )
            if (delTs > ts) return

            val existing = byKey[key]
            if (existing == null) {
                byKey[key] = source
            } else {
                val existingTs = effectiveTs(existing)
                val incomingWins = when {
                    ts > existingTs -> true
                    ts < existingTs -> false
                    else -> source.matchedChannelCount > existing.matchedChannelCount
                }
                val primary = if (incomingWins) source else existing
                val fallback = if (incomingWins) existing else source
                byKey[key] = primary.copy(
                    name = primary.name.ifBlank { fallback.name },
                    addedAt = if (primary.addedAt > 0L) primary.addedAt else fallback.addedAt,
                    lastUpdatedAt = maxOf(primary.lastUpdatedAt, fallback.lastUpdatedAt),
                    editedAt = maxOf(primary.editedAt, fallback.editedAt),
                    matchedChannelCount = if (primary.matchedChannelCount > 0) primary.matchedChannelCount else fallback.matchedChannelCount
                )
            }
        }

        localList.forEach(::consider)
        remoteList.forEach(::consider)

        val sorted = byKey.values
            .sortedByDescending { it.addedAt }
        return sorted to mergedDeleted
    }

    private fun mergeSavedRepositories(
        localRepos: List<SavedRepo>,
        localAddedAt: Map<String, Long>,
        localDeletedAt: Map<String, Long>,
        localFallbackTs: Long,
        remoteRepos: List<SavedRepo>,
        remoteAddedAt: Map<String, Long>,
        remoteDeletedAt: Map<String, Long>,
        remoteFallbackTs: Long
    ): Triple<List<SavedRepo>, Map<String, Long>, Map<String, Long>> {
        val localByKey = LinkedHashMap<String, SavedRepo>()
        safeList(localRepos).forEach { rawRepo ->
            val repo = sanitizeSavedRepo(rawRepo)
            if (!isSyncableSavedRepoUrl(repo.url)) return@forEach
            val key = canonicalSavedRepoKey(repo.url)
            if (key.isNotBlank() && !localByKey.containsKey(key)) {
                localByKey[key] = repo
            }
        }
        val remoteByKey = LinkedHashMap<String, SavedRepo>()
        safeList(remoteRepos).forEach { rawRepo ->
            val repo = sanitizeSavedRepo(rawRepo)
            if (!isSyncableSavedRepoUrl(repo.url)) return@forEach
            val key = canonicalSavedRepoKey(repo.url)
            if (key.isNotBlank() && !remoteByKey.containsKey(key)) {
                remoteByKey[key] = repo
            }
        }

        val allKeys = LinkedHashSet<String>().apply {
            addAll(localByKey.keys)
            addAll(remoteByKey.keys)
            addAll(localAddedAt.keys)
            addAll(remoteAddedAt.keys)
            addAll(localDeletedAt.keys)
            addAll(remoteDeletedAt.keys)
        }

        val mergedAdded = HashMap<String, Long>()
        val mergedDeleted = HashMap<String, Long>()
        val activeRepos = ArrayList<SavedRepo>()

        val safeLocalFallback = if (localFallbackTs > 0L) localFallbackTs else 1L
        val safeRemoteFallback = if (remoteFallbackTs > 0L) remoteFallbackTs else 1L

        for (key in allKeys) {
            val localRepo = localByKey[key]
            val remoteRepo = remoteByKey[key]

            val localAdd = localAddedAt[key] ?: if (localRepo != null) safeLocalFallback else 0L
            val remoteAdd = remoteAddedAt[key] ?: if (remoteRepo != null) safeRemoteFallback else 0L
            val bestAdd = maxOf(localAdd, remoteAdd)
            if (bestAdd > 0L) mergedAdded[key] = bestAdd

            val localDel = localDeletedAt[key] ?: 0L
            val remoteDel = remoteDeletedAt[key] ?: 0L
            val bestDel = maxOf(localDel, remoteDel)
            if (bestDel > 0L) mergedDeleted[key] = bestDel

            if (bestAdd > 0L && bestAdd >= bestDel) {
                val chosen = when {
                    localRepo != null && remoteRepo == null -> localRepo
                    localRepo == null && remoteRepo != null -> remoteRepo
                    localRepo != null && remoteRepo != null -> {
                        if (remoteAdd > localAdd) {
                            remoteRepo.copy(title = remoteRepo.title.ifBlank { localRepo.title })
                        } else {
                            localRepo.copy(title = localRepo.title.ifBlank { remoteRepo.title })
                        }
                    }
                    else -> null
                }
                if (chosen != null) {
                    activeRepos.add(chosen)
                }
            }
        }

        return Triple(activeRepos, mergedAdded, mergedDeleted)
    }

    private fun trimTombstones(map: Map<String, Long>): Map<String, Long> {
        if (map.size <= MAX_TOMBSTONE_ENTRIES) return map
        return map.entries
            .sortedByDescending { it.value }
            .take(MAX_TOMBSTONE_ENTRIES)
            .associate { it.key to it.value }
    }

    private fun safeString(value: String?): String = value.orEmpty()

    private fun <T> safeList(value: List<T?>?): List<T> = value?.filterNotNull().orEmpty()

    private fun safeStringSet(value: Set<String?>?): Set<String> =
        value?.filterNotNull()?.filter { it.isNotBlank() }?.toSet().orEmpty()

    private fun safeLongMap(value: Map<*, *>?): Map<String, Long> {
        if (value == null) return emptyMap()
        val out = LinkedHashMap<String, Long>(value.size)
        for ((k, v) in value) {
            val key = k as? String ?: continue
            val num = (v as? Number)?.toLong() ?: continue
            out[key] = num
        }
        return out
    }

    private fun safeStringMap(value: Map<*, *>?): Map<String, String> {
        if (value == null) return emptyMap()
        val out = LinkedHashMap<String, String>(value.size)
        for ((k, v) in value) {
            val key = k as? String ?: continue
            val str = v as? String ?: continue
            out[key] = str
        }
        return out
    }
}
