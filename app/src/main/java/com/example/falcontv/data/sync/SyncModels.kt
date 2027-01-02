package com.example.falcontv.data.sync

import com.example.falcontv.data.model.AppSettings
import com.example.falcontv.data.model.ContentItem
import com.example.falcontv.data.model.PairedDevice
import com.example.falcontv.data.model.PlaybackSettings
import com.example.falcontv.data.model.SavedRepo
import com.example.falcontv.data.model.SiteProvider
import com.example.falcontv.data.model.UserM3uPlaylist
import com.example.falcontv.data.model.WatchProgress
import com.example.falcontv.data.parser.EpgSource
import com.example.falcontv.data.repository.MediaRepository.M3uPlaylistExclusions

/**
 * Full user state exchanged between paired Falcon TV devices (Phone <-> Fire TV / Android TV).
 */
data class SyncSnapshot(
    val schemaVersion: Int = CURRENT_SCHEMA_VERSION,
    val deviceId: String = "",
    val deviceName: String = "",
    val deviceType: String = "Android",
    val updatedAt: Long = System.currentTimeMillis(),
    val favorites: List<ContentItem> = emptyList(),
    val favoriteAddedAt: Map<String, Long> = emptyMap(),
    val favoriteDeletedAt: Map<String, Long> = emptyMap(),
    val savedItems: List<ContentItem> = emptyList(),
    val savedAddedAt: Map<String, Long> = emptyMap(),
    val savedDeletedAt: Map<String, Long> = emptyMap(),
    val watchProgress: List<WatchProgress> = emptyList(),
    val watchProgressDeletedAt: Map<String, Long> = emptyMap(),
    val customSiteProviders: List<SiteProvider> = emptyList(),
    val domainOverrides: Map<String, String> = emptyMap(),
    val nameOverrides: Map<String, String> = emptyMap(),
    val pairedDevices: List<PairedDevice> = emptyList(),
    val userM3uPlaylists: List<UserM3uPlaylist> = emptyList(),
    val userM3uPlaylistsDeletedAt: Map<String, Long> = emptyMap(),
    val epgSources: List<EpgSource> = emptyList(),
    val epgSourcesDeletedAt: Map<String, Long> = emptyMap(),
    val m3uExclusions: Map<String, M3uPlaylistExclusions> = emptyMap(),
    val m3uExclusionsRestoredAt: Long = 0L,
    val hiddenDefaultLiveChannelKeys: Set<String> = emptySet(),
    val hiddenDefaultLiveChannelDeletedAt: Map<String, Long> = emptyMap(),
    val hiddenDefaultLiveChannelRestoredAt: Long = 0L,
    val liveTvChannelOrderMap: Map<String, List<String>> = emptyMap(),
    val liveTvChannelOrderUpdatedAt: Long = 0L,
    val liveTvChannelOrderCategoryUpdatedAt: Map<String, Long> = emptyMap(),
    val liveTvCategoryOrder: List<String> = emptyList(),
    val liveTvCategoryOrderUpdatedAt: Long = 0L,
    val liveTvFolderRenameMap: Map<String, String> = emptyMap(),
    val liveTvFolderRenameUpdatedAt: Long = 0L,
    val liveTvFolderOrder: List<String> = emptyList(),
    val liveTvFolderOrderUpdatedAt: Long = 0L,
    val hiddenLiveTvFolders: Set<String> = emptySet(),
    val hiddenLiveTvFoldersUpdatedAt: Long = 0L,
    val appSettings: AppSettings? = null,
    val appSettingsUpdatedAt: Long = 0L,
    val playbackSettings: PlaybackSettings? = null,
    val playbackSettingsUpdatedAt: Long = 0L,
    val omdbApiKey: String = "",
    val omdbApiKeyUpdatedAt: Long = 0L,
    val pairedDevicesDeletedAt: Map<String, Long> = emptyMap(),
    val savedRepositories: List<SavedRepo> = emptyList(),
    val savedRepositoriesAddedAt: Map<String, Long> = emptyMap(),
    val savedRepositoriesDeletedAt: Map<String, Long> = emptyMap(),
    val activeRepositoryUrl: String = "",
    // Optional encrypted account handoff fields (populated only in authenticated pairing replies)
    val sharedAccountEmail: String = "",
    val sharedAccountDisplayName: String = "",
    val sharedChannelId: String = "",
    val sharedSecretKeyBase64: String = "",
    val sharedCloudSyncUrl: String = ""
) {
    companion object {
        const val CURRENT_SCHEMA_VERSION = 1
    }
}

/**
 * Encrypted wire envelope sent over LAN HTTP or optional HTTPS Cloud REST endpoint.
 */
data class SyncEncryptedEnvelope(
    val version: Int = 1,
    val channelId: String = "",
    val senderDeviceId: String = "",
    val senderDeviceName: String = "",
    val senderDeviceType: String = "",
    val senderPort: Int = 0,
    val updatedAt: Long = System.currentTimeMillis(),
    val ivBase64: String = "",
    val cipherTextBase64: String = ""
)

data class LanPeerEndpoint(
    val deviceId: String,
    val deviceName: String,
    val deviceType: String,
    val host: String,
    val port: Int,
    val channelId: String
)

data class DiscoveredLanDevice(
    val deviceId: String,
    val deviceName: String,
    val deviceType: String,
    val host: String,
    val port: Int,
    val matchesChannel: Boolean
)

data class SyncOutcome(
    val syncedPeers: Int,
    val syncedViaCloud: Boolean,
    val syncedViaLan: Boolean,
    val favoritesCount: Int,
    val savedCount: Int,
    val watchProgressCount: Int,
    val customSitesCount: Int,
    val m3uPlaylistsCount: Int = 0,
    val repositoriesCount: Int = 0,
    val peerNames: List<String> = emptyList(),
    val summaryMessage: String,
    val sharedAccountEmail: String = "",
    val sharedAccountDisplayName: String = "",
    val sharedChannelId: String = "",
    val sharedSecretKeyBase64: String = "",
    val sharedCloudSyncUrl: String = ""
)

sealed class SyncStatusState {
    data object Idle : SyncStatusState()
    data class Syncing(val message: String) : SyncStatusState()
    data class Success(
        val summary: String,
        val syncedAt: Long = System.currentTimeMillis(),
        val viaLan: Boolean = false,
        val viaCloud: Boolean = false
    ) : SyncStatusState()
    data class Info(val message: String) : SyncStatusState()
    data class Error(val message: String) : SyncStatusState()
}
