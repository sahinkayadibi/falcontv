package com.example.falcontv.data.sync

import com.example.falcontv.data.model.ContentItem
import com.example.falcontv.data.model.PairedDevice
import com.example.falcontv.data.model.SavedRepo
import com.example.falcontv.data.model.SiteProvider
import com.example.falcontv.data.model.UserM3uPlaylist
import com.example.falcontv.data.model.WatchProgress
import com.example.falcontv.data.model.WatchProgressHelper
import com.example.falcontv.data.scraper.SiteDomainHelper
import java.util.Locale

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
        val extracted = WatchProgressHelper.extractContentKey(item.detailUrl)
        return extracted.ifBlank { item.detailUrl.trim().lowercase(Locale.ROOT) }
    }

    fun canonicalSavedRepoKey(url: String): String {
        return url.trim().lowercase(Locale.ROOT)
    }

    fun isSyncableSavedRepoUrl(url: String): Boolean {
        val trimmed = url.trim()
        return trimmed.isNotBlank() && !trimmed.startsWith("file://", ignoreCase = true)
    }

    fun merge(
        local: SyncSnapshot,
        remote: SyncSnapshot,
        localDeviceId: String = local.deviceId,
        retiredLocalDeviceIds: Set<String> = emptySet()
    ): SyncSnapshot {
        val now = maxOf(local.updatedAt, remote.updatedAt, System.currentTimeMillis())

        val (mergedFavorites, mergedFavAdded, mergedFavDeleted) = mergeContentLists(
            localItems = local.favorites,
            localAddedAt = local.favoriteAddedAt,
            localDeletedAt = local.favoriteDeletedAt,
            localFallbackTs = local.updatedAt,
            remoteItems = remote.favorites,
            remoteAddedAt = remote.favoriteAddedAt,
            remoteDeletedAt = remote.favoriteDeletedAt,
            remoteFallbackTs = remote.updatedAt
        )

        val (mergedSaved, mergedSavedAdded, mergedSavedDeleted) = mergeContentLists(
            localItems = local.savedItems,
            localAddedAt = local.savedAddedAt,
            localDeletedAt = local.savedDeletedAt,
            localFallbackTs = local.updatedAt,
            remoteItems = remote.savedItems,
            remoteAddedAt = remote.savedAddedAt,
            remoteDeletedAt = remote.savedDeletedAt,
            remoteFallbackTs = remote.updatedAt
        )

        val (mergedWatchProgress, mergedWatchDeleted) = mergeWatchProgress(
            localList = local.watchProgress,
            localDeleted = local.watchProgressDeletedAt,
            remoteList = remote.watchProgress,
            remoteDeleted = remote.watchProgressDeletedAt
        )

        val mergedCustomSites = mergeCustomSiteProviders(
            localSites = local.customSiteProviders,
            remoteSites = remote.customSiteProviders
        )

        val mergedDomainOverrides = mergeStringMaps(
            localMap = local.domainOverrides,
            localTs = local.updatedAt,
            remoteMap = remote.domainOverrides,
            remoteTs = remote.updatedAt
        )

        val mergedNameOverrides = mergeStringMaps(
            localMap = local.nameOverrides,
            localTs = local.updatedAt,
            remoteMap = remote.nameOverrides,
            remoteTs = remote.updatedAt
        )

        val (mergedDevices, mergedDevicesDeleted) = mergePairedDevices(
            localDevices = local.pairedDevices,
            remoteDevices = remote.pairedDevices,
            localDeviceId = localDeviceId,
            localDeletedAt = local.pairedDevicesDeletedAt.orEmpty(),
            remoteDeletedAt = remote.pairedDevicesDeletedAt.orEmpty(),
            retiredLocalDeviceIds = retiredLocalDeviceIds
        )

        val (mergedM3uPlaylists, mergedM3uDeleted) = mergeUserM3uPlaylists(
            localList = local.userM3uPlaylists.orEmpty(),
            localDeleted = local.userM3uPlaylistsDeletedAt.orEmpty(),
            remoteList = remote.userM3uPlaylists.orEmpty(),
            remoteDeleted = remote.userM3uPlaylistsDeletedAt.orEmpty()
        )

        val (mergedSavedRepos, mergedReposAdded, mergedReposDeleted) = mergeSavedRepositories(
            localRepos = local.savedRepositories.orEmpty(),
            localAddedAt = local.savedRepositoriesAddedAt.orEmpty(),
            localDeletedAt = local.savedRepositoriesDeletedAt.orEmpty(),
            localFallbackTs = local.updatedAt,
            remoteRepos = remote.savedRepositories.orEmpty(),
            remoteAddedAt = remote.savedRepositoriesAddedAt.orEmpty(),
            remoteDeletedAt = remote.savedRepositoriesDeletedAt.orEmpty(),
            remoteFallbackTs = remote.updatedAt
        )

        val localActiveRepo = local.activeRepositoryUrl.orEmpty().takeIf(::isSyncableSavedRepoUrl).orEmpty()
        val remoteActiveRepo = remote.activeRepositoryUrl.orEmpty().takeIf(::isSyncableSavedRepoUrl).orEmpty()

        val remoteIsNewer = remote.updatedAt > local.updatedAt

        val mergedM3uExclusions = if (remoteIsNewer) {
            remote.m3uExclusions.ifEmpty { local.m3uExclusions }
        } else {
            local.m3uExclusions.ifEmpty { remote.m3uExclusions }
        }

        val mergedAppSettings = if (remoteIsNewer) {
            remote.appSettings ?: local.appSettings
        } else {
            local.appSettings ?: remote.appSettings
        }

        val (mergedPlaybackSettings, mergedPlaybackUpdatedAt) = mergePlaybackSettings(
            local = local,
            remote = remote
        )

        val (mergedOmdbApiKey, mergedOmdbApiKeyUpdatedAt) = mergeOmdbApiKey(
            local = local,
            remote = remote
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
            deviceId = localDeviceId.ifBlank { local.deviceId },
            deviceName = local.deviceName,
            deviceType = local.deviceType,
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
            savedRepositories = mergedSavedRepos,
            savedRepositoriesAddedAt = trimTombstones(mergedReposAdded),
            savedRepositoriesDeletedAt = trimTombstones(mergedReposDeleted),
            activeRepositoryUrl = mergedActiveRepoUrl,
            m3uExclusions = mergedM3uExclusions,
            appSettings = mergedAppSettings,
            playbackSettings = mergedPlaybackSettings,
            playbackSettingsUpdatedAt = mergedPlaybackUpdatedAt,
            omdbApiKey = mergedOmdbApiKey,
            omdbApiKeyUpdatedAt = mergedOmdbApiKeyUpdatedAt
        )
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
        localItems.forEach { item ->
            val key = canonicalContentKey(item)
            if (key.isNotBlank() && !localByKey.containsKey(key)) {
                localByKey[key] = item
            }
        }
        val remoteByKey = LinkedHashMap<String, ContentItem>()
        remoteItems.forEach { item ->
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
                    localItem != null && remoteItem == null -> localItem
                    localItem == null && remoteItem != null -> remoteItem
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

    private fun preferRicherContentItem(primary: ContentItem, fallback: ContentItem): ContentItem {
        val pPoster = primary.posterUrl
        val fPoster = fallback.posterUrl
        val pYear = primary.year
        val fYear = fallback.year
        val pCat = primary.category
        val fCat = fallback.category
        val pProv = primary.providerName
        val fProv = fallback.providerName
        val pRating = primary.rating
        val fRating = fallback.rating
        val pBackdrop = primary.backdropUrl ?: ""
        val fBackdrop = fallback.backdropUrl ?: ""
        val pLogo = primary.logoUrl ?: ""
        val fLogo = fallback.logoUrl ?: ""

        return primary.copy(
            id = primary.id,
            title = primary.title,
            detailUrl = primary.detailUrl,
            posterUrl = if (pPoster.isBlank()) fPoster else pPoster,
            year = if (pYear.isBlank()) fYear else pYear,
            category = if (pCat.isBlank()) fCat else pCat,
            providerName = if (pProv.isBlank()) fProv else pProv,
            rating = if (pRating.isBlank()) fRating else pRating,
            backdropUrl = if (pBackdrop.isBlank()) fBackdrop else pBackdrop,
            logoUrl = if (pLogo.isBlank()) fLogo else pLogo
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

        fun consider(entry: WatchProgress) {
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
        for (raw in devices) {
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
    ): Pair<List<UserM3uPlaylist>, Map<String, Long>> {
        val mergedDeleted = HashMap<String, Long>()
        (localDeleted.keys + remoteDeleted.keys).forEach { key ->
            val maxTs = maxOf(localDeleted[key] ?: 0L, remoteDeleted[key] ?: 0L)
            if (maxTs > 0L) mergedDeleted[key] = maxTs
        }

        val byKey = LinkedHashMap<String, UserM3uPlaylist>()

        fun keyFor(p: UserM3uPlaylist): String {
            val urlKey = p.sourceUrl.trim().lowercase(Locale.ROOT)
            return if (urlKey.isNotBlank()) "url:$urlKey" else "id:${p.id}"
        }

        fun consider(playlist: UserM3uPlaylist) {
            if (playlist.id.isBlank()) return
            val key = keyFor(playlist)
            val ts = maxOf(playlist.lastUpdatedAt, playlist.addedAt)
            val delTs = maxOf(mergedDeleted[playlist.id] ?: 0L, mergedDeleted[key] ?: 0L)
            if (delTs > ts) return

            val existing = byKey[key]
            if (existing == null) {
                byKey[key] = playlist
            } else {
                val existingTs = maxOf(existing.lastUpdatedAt, existing.addedAt)
                val incomingWins = ts > existingTs
                val primary = if (incomingWins) playlist else existing
                val fallback = if (incomingWins) existing else playlist
                byKey[key] = primary.copy(
                    rawContent = primary.rawContent.ifBlank { fallback.rawContent },
                    channelCount = if (primary.channelCount > 0) primary.channelCount else fallback.channelCount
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
        localRepos.forEach { repo ->
            if (!isSyncableSavedRepoUrl(repo.url)) return@forEach
            val key = canonicalSavedRepoKey(repo.url)
            if (key.isNotBlank() && !localByKey.containsKey(key)) {
                localByKey[key] = repo
            }
        }
        val remoteByKey = LinkedHashMap<String, SavedRepo>()
        remoteRepos.forEach { repo ->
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
}
