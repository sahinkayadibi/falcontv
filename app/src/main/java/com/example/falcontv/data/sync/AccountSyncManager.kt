package com.example.falcontv.data.sync

import android.app.UiModeManager
import android.content.Context
import android.content.res.Configuration
import android.net.wifi.WifiManager
import android.os.Build
import com.example.falcontv.data.model.AccountAuthMethod
import com.example.falcontv.data.model.AccountHelper
import com.example.falcontv.data.model.PairedDevice
import com.example.falcontv.data.model.UserAccount
import com.example.falcontv.data.model.UserProfile
import com.example.falcontv.data.parser.EpgSource
import com.example.falcontv.data.repository.MediaRepository
import com.google.gson.Gson
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

/**
 * Coordinates cross-device sync (Phone <-> Amazon Firestick / Android TV) over:
 * 1. Zero-config Local Wi-Fi (UDP broadcast discovery + AES-256-GCM encrypted HTTP exchange)
 * 2. Optional Cloud Sync URL (Firebase Realtime Database REST API via pure HTTPS — no Play Services)
 */
class AccountSyncManager(
    private val appContext: Context,
    private val repository: MediaRepository,
    private val scope: CoroutineScope,
    private val onDataMerged: () -> Unit,
    private val isVoiceLanReceiverEnabled: () -> Boolean = { false },
    private val onIncomingVoiceRemoteCommand: (command: com.example.falcontv.data.voice.VoiceRemoteCommand, senderName: String) -> String? = { _, _ -> null },
    private val gson: Gson = Gson(),
    private val cloudClient: CloudSyncClient = CloudSyncClient()
) {
    private val syncMutex = Mutex()
    private val activeKeysByChannel = ConcurrentHashMap<String, ActiveChannelEntry>()

    private val _syncStatus = MutableStateFlow<SyncStatusState>(SyncStatusState.Idle)
    val syncStatus: StateFlow<SyncStatusState> = _syncStatus.asStateFlow()

    private val _localPairingCode = MutableStateFlow(repository.getOrCreateLocalPairingCode())
    val localPairingCode: StateFlow<String> = _localPairingCode.asStateFlow()

    private val _localAddressLabel = MutableStateFlow("")
    val localAddressLabel: StateFlow<String> = _localAddressLabel.asStateFlow()

    val localDeviceId: String = repository.getOrCreateLocalDeviceId()
    val localDeviceName: String = buildCurrentDeviceName()
    val localDeviceType: String = detectDeviceType(appContext)

    private var debouncedSyncJob: Job? = null
    private var foregroundCloudWatchJob: Job? = null
    private var listenerMulticastLock: WifiManager.MulticastLock? = null
    @Volatile
    private var lastObservedCloudDigest: String = ""
    @Volatile
    private var lastCloudPollAtMs: Long = 0L
    @Volatile
    private var cloudPairingWindowUntilMs: Long = 0L
    @Volatile
    private var lastPairingCodeCloudPublishAtMs: Long = 0L

    private data class ActiveChannelEntry(
        val channelId: String,
        val secretKey: ByteArray,
        val pairingCode: String = "",
        val isPairingListener: Boolean = false
    )

    private val lanTransport = LanSyncTransport(
        localDeviceId = localDeviceId,
        localDeviceName = localDeviceName,
        localDeviceType = localDeviceType,
        activeChannelIdsProvider = { activeKeysByChannel.keys.toSet() },
        onIncomingEnvelope = { envelope, remoteHost ->
            handleIncomingLanEnvelope(envelope, remoteHost)
        },
        voiceRemoteEnabledProvider = isVoiceLanReceiverEnabled,
        onIncomingRemoteCommand = { envelope, _ ->
            handleIncomingVoiceRemoteCommand(envelope)
        },
        gson = gson
    )

    fun start() {
        refreshRegisteredChannels()
        acquireListenerMulticastLock()
        lanTransport.start()
        refreshLocalAddressLabel()
        ensureCurrentDeviceEntry()
        startForegroundCloudWatcher()
        val now = System.currentTimeMillis()
        if (now - lastPairingCodeCloudPublishAtMs >= 45_000L) {
            publishLocalPairingCodeToCloudAsync()
        }
    }

    fun onBackground() {
        foregroundCloudWatchJob?.cancel()
        foregroundCloudWatchJob = null
        releaseListenerMulticastLock()
    }

    fun stop() {
        debouncedSyncJob?.cancel()
        foregroundCloudWatchJob?.cancel()
        foregroundCloudWatchJob = null
        releaseListenerMulticastLock()
        lanTransport.stop()
    }

    private fun acquireListenerMulticastLock() {
        runCatching {
            val existing = listenerMulticastLock
            if (existing?.isHeld == true) return
            val wifi = appContext.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
            listenerMulticastLock = wifi?.createMulticastLock("falcontv_lan_sync_listener")?.apply {
                setReferenceCounted(false)
                acquire()
            }
        }
    }

    private fun releaseListenerMulticastLock() {
        runCatching {
            if (listenerMulticastLock?.isHeld == true) {
                listenerMulticastLock?.release()
            }
        }
        listenerMulticastLock = null
    }

    fun refreshLocalAddressLabel() {
        val ip = LanSyncTransport.getLocalIpv4Address()
        val port = lanTransport.listeningTcpPort.takeIf { it > 0 } ?: LanSyncTransport.DEFAULT_TCP_PORT
        _localAddressLabel.value = if (ip.isNotBlank()) "$ip:$port" else ""
    }

    fun regenerateLocalPairingCode(): String {
        val oldCode = _localPairingCode.value
        val fresh = repository.regenerateLocalPairingCode()
        _localPairingCode.value = fresh
        refreshRegisteredChannels()
        scope.launch(Dispatchers.IO) {
            val cloudBase = cloudClient.resolveEffectiveCloudBaseUrl(repository.getUserAccount().cloudSyncUrl)
            if (AccountHelper.isValidPairingCode(oldCode)) {
                cloudClient.delete(cloudBase, SyncCrypto.derivePairingCodeChannelId(oldCode))
            }
            publishLocalPairingCodeToCloud()
        }
        return fresh
    }

    fun publishLocalPairingCodeToCloudAsync() {
        scope.launch(Dispatchers.IO) {
            publishLocalPairingCodeToCloud()
        }
    }

    private suspend fun publishLocalPairingCodeToCloud() {
        val code = _localPairingCode.value
        if (!AccountHelper.isValidPairingCode(code)) return
        val account = repository.getUserAccount()
        val cloudBase = cloudClient.resolveEffectiveCloudBaseUrl(account.cloudSyncUrl)
        if (cloudBase.isBlank()) return

        val pairChannel = SyncCrypto.derivePairingCodeChannelId(code)
        val pairKey = SyncCrypto.derivePairingCodeKey(code)
        val baseSnapshot = repository.exportSyncSnapshot(localDeviceName, localDeviceType)
            .copy(omdbApiKey = "", omdbApiKeyUpdatedAt = 0L)
        val pairingSnapshot = if (account.isSignedIn && account.syncChannelId.isNotBlank()) {
            baseSnapshot.copy(
                sharedAccountEmail = account.email,
                sharedAccountDisplayName = account.displayName,
                sharedChannelId = account.syncChannelId,
                sharedSecretKeyBase64 = account.syncSecretKeyBase64,
                sharedCloudSyncUrl = account.cloudSyncUrl
            )
        } else {
            baseSnapshot.copy(sharedCloudSyncUrl = account.cloudSyncUrl)
        }
        val envelope = encryptSnapshot(pairingSnapshot, pairChannel, pairKey)
        cloudClient.push(cloudBase, pairChannel, envelope).onSuccess {
            val now = System.currentTimeMillis()
            lastPairingCodeCloudPublishAtMs = now
            cloudPairingWindowUntilMs = now + PAIRING_CLOUD_WATCH_WINDOW_MS
        }
    }

    private fun startForegroundCloudWatcher() {
        if (foregroundCloudWatchJob?.isActive == true) return
        foregroundCloudWatchJob = scope.launch(Dispatchers.IO) {
            while (true) {
                delay(FOREGROUND_CLOUD_POLL_INTERVAL_MS)
                pollCloudForRemoteUpdatesSafely()
            }
        }
    }

    fun checkCloudUpdatesIfDueAsync(minIntervalMs: Long = 8_000L) {
        val now = System.currentTimeMillis()
        if (now - lastCloudPollAtMs < minIntervalMs) return
        scope.launch(Dispatchers.IO) {
            pollCloudForRemoteUpdatesSafely()
        }
    }

    private suspend fun pollCloudForRemoteUpdatesSafely() {
        if (syncMutex.isLocked) return
        lastCloudPollAtMs = System.currentTimeMillis()
        val account = repository.getUserAccount()
        val cloudUrl = cloudClient.resolveEffectiveCloudBaseUrl(account.cloudSyncUrl)
        if (cloudUrl.isBlank()) return

        if (account.isSignedIn && account.syncChannelId.isNotBlank()) {
            val keyBytes = SyncCrypto.decodeKeyBase64(account.syncSecretKeyBase64) ?: return
            val remoteEnvelope = cloudClient.pull(cloudUrl, account.syncChannelId)
                .getOrNull()
                ?.let(::sanitizeEnvelope)
                ?: return
            val digest = envelopeDigest(remoteEnvelope)
            if (digest == lastObservedCloudDigest) return
            if (remoteEnvelope.senderDeviceId == localDeviceId) {
                lastObservedCloudDigest = digest
                return
            }
            syncMutex.withLock {
                val retiredIds = repository.getRetiredLocalDeviceIds()
                val localBefore = repository.exportSyncSnapshot(localDeviceName, localDeviceType)
                val decrypted = decryptEnvelope(remoteEnvelope, keyBytes) ?: return
                var merged = SyncMerger.merge(
                    local = localBefore,
                    remote = decrypted,
                    localDeviceId = localDeviceId,
                    retiredLocalDeviceIds = retiredIds
                )
                val peerId = remoteEnvelope.senderDeviceId.ifBlank { decrypted.deviceId }
                val peerName = remoteEnvelope.senderDeviceName.ifBlank { decrypted.deviceName }.ifBlank { "Falcon TV" }
                val peerType = remoteEnvelope.senderDeviceType.ifBlank { decrypted.deviceType }.ifBlank { "Android" }
                val now = System.currentTimeMillis()
                merged = upsertPeerInSnapshot(
                    snapshot = merged,
                    peerId = peerId,
                    peerName = peerName,
                    peerType = peerType,
                    pairingCode = account.pairingCode,
                    now = now,
                    retiredIds = retiredIds
                )
                repository.applyMergedSyncSnapshot(merged)

                // Self-healing channel adoption: if this device was paired via a 6-digit code and an Email or
                // master group device sent a canonical sharedChannelId handoff, switch to that shared channel!
                val adoptedSharedKey = if (decrypted.sharedChannelId.isNotBlank() &&
                    decrypted.sharedChannelId != account.syncChannelId
                ) {
                    SyncCrypto.decodeKeyBase64(decrypted.sharedSecretKeyBase64)
                } else {
                    null
                }

                val summary = "Bulut eşitlendi ($peerName) • ${buildSyncStatsLabel(merged)}"
                val updatedAccount = if (adoptedSharedKey != null && account.authMethod == AccountAuthMethod.PAIRING_CODE) {
                    if (decrypted.sharedAccountEmail.isNotBlank()) {
                        UserAccount(
                            isSignedIn = true,
                            authMethod = AccountAuthMethod.EMAIL,
                            email = decrypted.sharedAccountEmail,
                            displayName = decrypted.sharedAccountDisplayName.ifBlank { account.displayName },
                            pairingCode = account.pairingCode,
                            signedInAt = account.signedInAt.takeIf { it > 0L } ?: now,
                            syncChannelId = decrypted.sharedChannelId,
                            syncSecretKeyBase64 = decrypted.sharedSecretKeyBase64,
                            cloudSyncUrl = decrypted.sharedCloudSyncUrl.ifBlank { account.cloudSyncUrl },
                            lastSyncedAt = now,
                            lastSyncSummary = summary
                        )
                    } else {
                        account.copy(
                            syncChannelId = decrypted.sharedChannelId,
                            syncSecretKeyBase64 = decrypted.sharedSecretKeyBase64,
                            cloudSyncUrl = decrypted.sharedCloudSyncUrl.ifBlank { account.cloudSyncUrl },
                            lastSyncedAt = now,
                            lastSyncSummary = summary
                        )
                    }
                } else {
                    account.copy(
                        lastSyncedAt = now,
                        lastSyncSummary = summary
                    )
                }
                repository.saveUserAccount(updatedAccount)
                if (updatedAccount.syncChannelId != account.syncChannelId) {
                    refreshRegisteredChannels()
                }

                val activeKeyForPush = adoptedSharedKey ?: keyBytes
                val activeChannelForPush = updatedAccount.syncChannelId
                val activeCloudForPush = cloudClient.resolveEffectiveCloudBaseUrl(updatedAccount.cloudSyncUrl)
                val shouldPushBack = adoptedSharedKey != null || snapshotHasAdditionalLocalItems(merged, decrypted)
                if (shouldPushBack && activeCloudForPush.isNotBlank()) {
                    val pushSnap = repository.exportSyncSnapshot(localDeviceName, localDeviceType)
                    val pushedEnv = encryptSnapshot(pushSnap, activeChannelForPush, activeKeyForPush)
                    cloudClient.push(activeCloudForPush, activeChannelForPush, pushedEnv).onSuccess {
                        lastObservedCloudDigest = envelopeDigest(pushedEnv)
                    }.onFailure {
                        lastObservedCloudDigest = digest
                    }
                } else {
                    lastObservedCloudDigest = digest
                }

                _syncStatus.value = SyncStatusState.Success(
                    summary = summary,
                    syncedAt = now,
                    viaLan = false,
                    viaCloud = true
                )
                withContext(Dispatchers.Main) {
                    onDataMerged()
                }
            }
            return
        }

        // Unpaired device (e.g. Fire TV Stick on Home or Account screen): continuously check if another
        // device paired with our 6-digit code over Cloud — works even when Account dialog is closed!
        if (!account.isSignedIn) {
            val code = _localPairingCode.value
            if (!AccountHelper.isValidPairingCode(code)) return
            val formattedCode = AccountHelper.formatPairingCode(code)
            val pairChannel = SyncCrypto.derivePairingCodeChannelId(formattedCode)
            val pairKey = SyncCrypto.derivePairingCodeKey(formattedCode)
            val remoteEnvelope = cloudClient.pull(cloudUrl, pairChannel)
                .getOrNull()
                ?.let(::sanitizeEnvelope)
                ?: return
            if (remoteEnvelope.senderDeviceId.isBlank() || remoteEnvelope.senderDeviceId == localDeviceId) return

            syncMutex.withLock {
                val retiredIds = repository.getRetiredLocalDeviceIds()
                val decrypted = decryptEnvelope(remoteEnvelope, pairKey) ?: return
                var merged = SyncMerger.merge(
                    local = repository.exportSyncSnapshot(localDeviceName, localDeviceType),
                    remote = decrypted,
                    localDeviceId = localDeviceId,
                    retiredLocalDeviceIds = retiredIds
                )
                val peerId = remoteEnvelope.senderDeviceId.ifBlank { decrypted.deviceId }
                val peerName = remoteEnvelope.senderDeviceName.ifBlank { decrypted.deviceName }.ifBlank { "Falcon TV" }
                val peerType = remoteEnvelope.senderDeviceType.ifBlank { decrypted.deviceType }.ifBlank { "Android" }
                val now = System.currentTimeMillis()
                merged = upsertPeerInSnapshot(
                    snapshot = merged,
                    peerId = peerId,
                    peerName = peerName,
                    peerType = peerType,
                    pairingCode = formattedCode,
                    now = now,
                    retiredIds = retiredIds
                )
                repository.applyMergedSyncSnapshot(merged)

                val sharedKeyBytes = if (decrypted.sharedChannelId.isNotBlank()) {
                    SyncCrypto.decodeKeyBase64(decrypted.sharedSecretKeyBase64)
                } else {
                    null
                }
                val summary = "$peerName ile Bulut eşitlendi • ${buildSyncStatsLabel(merged)}"
                val promotedAccount = when {
                    sharedKeyBytes != null && decrypted.sharedAccountEmail.isNotBlank() -> {
                        UserAccount(
                            isSignedIn = true,
                            authMethod = AccountAuthMethod.EMAIL,
                            email = decrypted.sharedAccountEmail,
                            displayName = decrypted.sharedAccountDisplayName.ifBlank { "$peerName ile Eşleşti" },
                            pairingCode = formattedCode,
                            signedInAt = now,
                            syncChannelId = decrypted.sharedChannelId,
                            syncSecretKeyBase64 = decrypted.sharedSecretKeyBase64,
                            cloudSyncUrl = decrypted.sharedCloudSyncUrl.ifBlank { account.cloudSyncUrl },
                            lastSyncedAt = now,
                            lastSyncSummary = summary
                        )
                    }
                    sharedKeyBytes != null -> {
                        UserAccount(
                            isSignedIn = true,
                            authMethod = AccountAuthMethod.PAIRING_CODE,
                            displayName = decrypted.sharedAccountDisplayName.ifBlank { "$peerName ile Eşleşti" },
                            pairingCode = formattedCode,
                            signedInAt = now,
                            syncChannelId = decrypted.sharedChannelId,
                            syncSecretKeyBase64 = decrypted.sharedSecretKeyBase64,
                            cloudSyncUrl = decrypted.sharedCloudSyncUrl.ifBlank { account.cloudSyncUrl },
                            lastSyncedAt = now,
                            lastSyncSummary = summary
                        )
                    }
                    else -> {
                        UserAccount(
                            isSignedIn = true,
                            authMethod = AccountAuthMethod.PAIRING_CODE,
                            displayName = "$peerName ile Eşleşti",
                            pairingCode = formattedCode,
                            signedInAt = now,
                            syncChannelId = pairChannel,
                            syncSecretKeyBase64 = SyncCrypto.encodeKeyBase64(pairKey),
                            cloudSyncUrl = decrypted.sharedCloudSyncUrl.ifBlank { account.cloudSyncUrl },
                            lastSyncedAt = now,
                            lastSyncSummary = summary
                        )
                    }
                }
                repository.saveUserAccount(promotedAccount)
                cloudPairingWindowUntilMs = 0L
                refreshRegisteredChannels()

                // Push converged state back to the canonical channel so the peer also receives any local items from this device
                val targetKey = sharedKeyBytes ?: pairKey
                val targetCloud = cloudClient.resolveEffectiveCloudBaseUrl(promotedAccount.cloudSyncUrl)
                if (targetCloud.isNotBlank()) {
                    val pushSnap = repository.exportSyncSnapshot(localDeviceName, localDeviceType)
                    val pushedEnv = encryptSnapshot(pushSnap, promotedAccount.syncChannelId, targetKey)
                    cloudClient.push(targetCloud, promotedAccount.syncChannelId, pushedEnv).onSuccess {
                        lastObservedCloudDigest = envelopeDigest(pushedEnv)
                    }.onFailure {
                        lastObservedCloudDigest = envelopeDigest(remoteEnvelope)
                    }
                } else {
                    lastObservedCloudDigest = envelopeDigest(remoteEnvelope)
                }

                _syncStatus.value = SyncStatusState.Success(
                    summary = summary,
                    syncedAt = now,
                    viaLan = false,
                    viaCloud = true
                )
                withContext(Dispatchers.Main) {
                    onDataMerged()
                }
            }
        }
    }

    private fun upsertPeerInSnapshot(
        snapshot: SyncSnapshot,
        peerId: String,
        peerName: String,
        peerType: String,
        pairingCode: String,
        now: Long,
        retiredIds: Set<String>,
        host: String = "",
        port: Int = 0
    ): SyncSnapshot {
        val localSig = SyncMerger.normalizeDeviceSignature(localDeviceName, localDeviceType)
        val peerSig = SyncMerger.normalizeDeviceSignature(peerName, peerType)
        val isSamePhysicalLocalDevice = peerId == localDeviceId ||
            peerId in retiredIds ||
            (localSig.isNotBlank() && peerSig == localSig)

        val candidates = snapshot.pairedDevices.toMutableList()
        if (peerId.isNotBlank() && !isSamePhysicalLocalDevice) {
            candidates.add(
                PairedDevice(
                    id = peerId,
                    name = peerName,
                    deviceType = peerType,
                    pairingCode = pairingCode,
                    pairedAt = now,
                    isCurrentDevice = false,
                    lastHost = host,
                    lastPort = port,
                    lastSyncedAt = now
                )
            )
        }
        val deduped = SyncMerger.deduplicatePairedDevices(
            devices = candidates,
            localDeviceId = localDeviceId,
            retiredDeviceIds = retiredIds,
            deletedAtById = snapshot.pairedDevicesDeletedAt
        )
        return snapshot.copy(pairedDevices = deduped)
    }

    private fun snapshotHasAdditionalLocalItems(merged: SyncSnapshot, remote: SyncSnapshot): Boolean {
        val appSettingsChanged = merged.appSettings != null &&
            (merged.appSettings.normalized() != remote.appSettings?.normalized() ||
                merged.appSettingsUpdatedAt > remote.appSettingsUpdatedAt)
        val playbackChanged = merged.playbackSettings != null &&
            (merged.playbackSettings.normalized() != remote.playbackSettings?.normalized() ||
                merged.playbackSettingsUpdatedAt > remote.playbackSettingsUpdatedAt)
        val m3uExclusionsChanged = merged.m3uExclusions != remote.m3uExclusions ||
            merged.m3uExclusionsRestoredAt > remote.m3uExclusionsRestoredAt
        val hiddenDefaultChannelsChanged =
            merged.hiddenDefaultLiveChannelKeys != remote.hiddenDefaultLiveChannelKeys ||
                merged.hiddenDefaultLiveChannelDeletedAt != remote.hiddenDefaultLiveChannelDeletedAt ||
                merged.hiddenDefaultLiveChannelRestoredAt > remote.hiddenDefaultLiveChannelRestoredAt
        val liveTvOrderChanged = merged.liveTvChannelOrderMap != remote.liveTvChannelOrderMap ||
            merged.liveTvChannelOrderUpdatedAt > remote.liveTvChannelOrderUpdatedAt ||
            merged.liveTvCategoryOrder != remote.liveTvCategoryOrder ||
            merged.liveTvCategoryOrderUpdatedAt > remote.liveTvCategoryOrderUpdatedAt ||
            merged.liveTvFolderRenameMap != remote.liveTvFolderRenameMap ||
            merged.liveTvFolderRenameUpdatedAt > remote.liveTvFolderRenameUpdatedAt ||
            merged.liveTvFolderOrder != remote.liveTvFolderOrder ||
            merged.liveTvFolderOrderUpdatedAt > remote.liveTvFolderOrderUpdatedAt ||
            merged.hiddenLiveTvFolders != remote.hiddenLiveTvFolders ||
            merged.hiddenLiveTvFoldersUpdatedAt > remote.hiddenLiveTvFoldersUpdatedAt
        val omdbApiKeyChanged = merged.omdbApiKey.orEmpty().trim() != remote.omdbApiKey.orEmpty().trim() ||
            merged.omdbApiKeyUpdatedAt > remote.omdbApiKeyUpdatedAt
        val epgSourcesChanged =
            merged.epgSources.map { Triple(it.url.trim().lowercase(Locale.ROOT), it.name, it.enabled) } !=
                remote.epgSources.map { Triple(it.url.trim().lowercase(Locale.ROOT), it.name, it.enabled) } ||
                merged.epgSourcesDeletedAt != remote.epgSourcesDeletedAt
        val devicesChanged = merged.pairedDevices.size != remote.pairedDevices.size ||
            merged.pairedDevices.map { it.id } != remote.pairedDevices.map { it.id }
        return merged.favorites.size > remote.favorites.size ||
            merged.savedItems.size > remote.savedItems.size ||
            merged.watchProgress.size > remote.watchProgress.size ||
            merged.userM3uPlaylists.size > remote.userM3uPlaylists.size ||
            merged.savedRepositories.size > remote.savedRepositories.size ||
            merged.customSiteProviders.size > remote.customSiteProviders.size ||
            appSettingsChanged ||
            playbackChanged ||
            m3uExclusionsChanged ||
            hiddenDefaultChannelsChanged ||
            liveTvOrderChanged ||
            omdbApiKeyChanged ||
            epgSourcesChanged ||
            devicesChanged
    }

    private fun envelopeDigest(envelope: SyncEncryptedEnvelope): String =
        "${envelope.senderDeviceId}:${envelope.updatedAt}:${envelope.ivBase64}"

    private fun buildSyncStatsLabel(snapshot: SyncSnapshot): String {
        val parts = ArrayList<String>(4)
        val activeM3uCount = snapshot.userM3uPlaylists.count { it.enabled }
        if (activeM3uCount > 0) parts.add("$activeM3uCount M3U")
        parts.add("${snapshot.watchProgress.size} izleme")
        parts.add("${snapshot.favorites.size} favori")
        parts.add("${snapshot.savedItems.size} kayıtlı")
        return parts.joinToString(", ")
    }

    fun refreshRegisteredChannels() {
        activeKeysByChannel.clear()

        // Always listen on this device's pairing code so another device can pair to us immediately
        val code = _localPairingCode.value
        if (AccountHelper.isValidPairingCode(code)) {
            val pairChannel = SyncCrypto.derivePairingCodeChannelId(code)
            val pairKey = SyncCrypto.derivePairingCodeKey(code)
            activeKeysByChannel[pairChannel] = ActiveChannelEntry(
                channelId = pairChannel,
                secretKey = pairKey,
                pairingCode = AccountHelper.formatPairingCode(code),
                isPairingListener = true
            )
        }

        // Also listen on the currently signed-in account channel (Email or Pairing Code)
        val account = repository.getUserAccount()
        if (account.isSignedIn && account.syncChannelId.isNotBlank()) {
            val key = SyncCrypto.decodeKeyBase64(account.syncSecretKeyBase64)
            if (key != null) {
                activeKeysByChannel[account.syncChannelId] = ActiveChannelEntry(
                    channelId = account.syncChannelId,
                    secretKey = key,
                    pairingCode = account.pairingCode,
                    isPairingListener = false
                )
            }
        }
    }

    fun ensureCurrentDeviceEntry() {
        val account = repository.getUserAccount()
        val localIp = LanSyncTransport.getLocalIpv4Address()
        val port = lanTransport.listeningTcpPort
        repository.addOrUpdatePairedDevice(
            PairedDevice(
                id = localDeviceId,
                name = localDeviceName,
                deviceType = localDeviceType,
                pairingCode = account.pairingCode.ifBlank { _localPairingCode.value },
                isCurrentDevice = true,
                lastHost = localIp,
                lastPort = port,
                lastSyncedAt = account.lastSyncedAt
            )
        )
    }

    fun scheduleDebouncedAutoSync(delayMs: Long = 2_000L) {
        debouncedSyncJob?.cancel()
        debouncedSyncJob = scope.launch(Dispatchers.IO) {
            delay(delayMs)
            val account = repository.getUserAccount()
            if (account.isSignedIn && account.syncChannelId.isNotBlank()) {
                syncNow(silent = true)
                publishLocalPairingCodeToCloud()
            } else {
                publishLocalPairingCodeToCloud()
            }
        }
    }

    suspend fun updateCloudSyncUrl(rawUrl: String): Result<UserAccount> {
        val normalized = cloudClient.normalizeCloudBaseUrl(rawUrl)
        val current = repository.getUserAccount()
        val updated = current.copy(cloudSyncUrl = normalized)
        repository.saveUserAccount(updated)
        if (updated.isSignedIn && updated.syncChannelId.isNotBlank()) {
            syncNow(silent = false)
        }
        return Result.success(repository.getUserAccount())
    }

    suspend fun signInAndSyncWithEmail(
        email: String,
        password: String,
        displayName: String = "",
        cloudSyncUrl: String = "",
        manualPeerAddress: String = ""
    ): Result<SyncOutcome> {
        val trimmedEmail = email.trim()
        if (!AccountHelper.isValidEmail(trimmedEmail)) {
            return Result.failure(IllegalArgumentException("Geçerli bir e-posta adresi girin."))
        }
        if (password.trim().length < 4) {
            return Result.failure(IllegalArgumentException("Şifre en az 4 karakter olmalıdır."))
        }

        val resolvedName = displayName.trim().ifBlank {
            AccountHelper.deriveDisplayNameFromEmail(trimmedEmail)
        }
        val channelId = SyncCrypto.deriveEmailChannelId(trimmedEmail, password)
        val keyBytes = SyncCrypto.deriveEmailKey(trimmedEmail, password)
        val keyBase64 = SyncCrypto.encodeKeyBase64(keyBytes)
        val customCloudUrl = cloudClient.normalizeCloudBaseUrl(
            cloudSyncUrl.ifBlank { repository.getUserAccount().cloudSyncUrl }
        )
        val effectiveCloudUrl = cloudClient.resolveEffectiveCloudBaseUrl(customCloudUrl)

        val account = UserAccount(
            isSignedIn = true,
            authMethod = AccountAuthMethod.EMAIL,
            email = trimmedEmail,
            displayName = resolvedName,
            pairingCode = "",
            signedInAt = System.currentTimeMillis(),
            syncChannelId = channelId,
            syncSecretKeyBase64 = keyBase64,
            cloudSyncUrl = customCloudUrl
        )
        repository.saveUserAccount(account)
        ensureCurrentDeviceEntry()
        refreshRegisteredChannels()
        lanTransport.start()
        refreshLocalAddressLabel()
        onDataMerged()

        val result = performSyncInternal(
            channelId = channelId,
            keyBytes = keyBytes,
            cloudUrl = effectiveCloudUrl,
            manualPeerAddress = manualPeerAddress,
            requireAtLeastOneRemote = false,
            silent = false
        )
        publishLocalPairingCodeToCloudAsync()
        return result
    }

    suspend fun pairAndSyncWithCode(
        rawCode: String,
        deviceName: String = "",
        cloudSyncUrl: String = "",
        manualPeerAddress: String = ""
    ): Result<SyncOutcome> {
        if (!AccountHelper.isValidPairingCode(rawCode)) {
            return Result.failure(IllegalArgumentException("6 karakterli geçerli bir eşleştirme kodu girin."))
        }
        val formatted = AccountHelper.formatPairingCode(rawCode)
        val channelId = SyncCrypto.derivePairingCodeChannelId(formatted)
        val keyBytes = SyncCrypto.derivePairingCodeKey(formatted)
        val keyBase64 = SyncCrypto.encodeKeyBase64(keyBytes)
        val customCloudUrl = cloudClient.normalizeCloudBaseUrl(
            cloudSyncUrl.ifBlank { repository.getUserAccount().cloudSyncUrl }
        )
        val effectiveCloudUrl = cloudClient.resolveEffectiveCloudBaseUrl(customCloudUrl)

        lanTransport.start()
        refreshLocalAddressLabel()

        val isOwnCode = AccountHelper.normalizePairingCode(formatted) ==
            AccountHelper.normalizePairingCode(_localPairingCode.value)
        if (isOwnCode && manualPeerAddress.isBlank()) {
            return Result.failure(
                IllegalArgumentException(
                    "Bu kod bu cihaza ait ($formatted). Eşleştirmek için diğer cihazın ekranındaki 6 haneli kodu girin."
                )
            )
        }

        val syncResult = performSyncInternal(
            channelId = channelId,
            keyBytes = keyBytes,
            cloudUrl = effectiveCloudUrl,
            manualPeerAddress = manualPeerAddress,
            requireAtLeastOneRemote = true,
            silent = false
        )

        if (syncResult.isFailure) {
            return syncResult
        }

        val outcome = syncResult.getOrThrow()
        val resolvedName = deviceName.trim().ifBlank {
            outcome.sharedAccountDisplayName.ifBlank {
                outcome.peerNames.firstOrNull()?.let { "$it ile Eşleşti" }
                    ?: "Eşleştirilen Hesap ($formatted)"
            }
        }
        val adoptedChannelId = outcome.sharedChannelId.ifBlank { channelId }
        val adoptedKeyBase64 = if (outcome.sharedChannelId.isNotBlank() &&
            SyncCrypto.decodeKeyBase64(outcome.sharedSecretKeyBase64) != null
        ) {
            outcome.sharedSecretKeyBase64
        } else {
            keyBase64
        }
        val adoptedCloudUrl = cloudClient.normalizeCloudBaseUrl(
            customCloudUrl.ifBlank { outcome.sharedCloudSyncUrl }
        )

        val previous = repository.getUserAccount()
        val hasPreviousValidChannel = previous.isSignedIn &&
            previous.syncChannelId.isNotBlank() &&
            SyncCrypto.decodeKeyBase64(previous.syncSecretKeyBase64) != null
        val updatedAccount = when {
            outcome.sharedAccountEmail.isNotBlank() && adoptedChannelId == outcome.sharedChannelId -> {
                // Host device was signed in with Email — adopt the shared Email channel so future auto-syncs match!
                UserAccount(
                    isSignedIn = true,
                    authMethod = AccountAuthMethod.EMAIL,
                    email = outcome.sharedAccountEmail,
                    displayName = resolvedName,
                    pairingCode = formatted,
                    signedInAt = System.currentTimeMillis(),
                    syncChannelId = adoptedChannelId,
                    syncSecretKeyBase64 = adoptedKeyBase64,
                    cloudSyncUrl = adoptedCloudUrl.ifBlank { previous.cloudSyncUrl },
                    lastSyncedAt = System.currentTimeMillis(),
                    lastSyncSummary = outcome.summaryMessage
                )
            }
            outcome.sharedChannelId.isNotBlank() && adoptedChannelId == outcome.sharedChannelId -> {
                // Host device handed off its active multi-device Pairing Code group channel
                UserAccount(
                    isSignedIn = true,
                    authMethod = AccountAuthMethod.PAIRING_CODE,
                    displayName = resolvedName,
                    pairingCode = formatted,
                    signedInAt = System.currentTimeMillis(),
                    syncChannelId = adoptedChannelId,
                    syncSecretKeyBase64 = adoptedKeyBase64,
                    cloudSyncUrl = adoptedCloudUrl.ifBlank { previous.cloudSyncUrl },
                    lastSyncedAt = System.currentTimeMillis(),
                    lastSyncSummary = outcome.summaryMessage
                )
            }
            hasPreviousValidChannel -> {
                // This device already had an active Email or Pairing Code sync channel (which we just handed off
                // to the newly paired device inside performSyncInternal); stay on our canonical group channel!
                previous.copy(
                    pairingCode = formatted,
                    cloudSyncUrl = adoptedCloudUrl.ifBlank { previous.cloudSyncUrl },
                    lastSyncedAt = System.currentTimeMillis(),
                    lastSyncSummary = outcome.summaryMessage
                )
            }
            else -> {
                UserAccount(
                    isSignedIn = true,
                    authMethod = AccountAuthMethod.PAIRING_CODE,
                    displayName = resolvedName,
                    pairingCode = formatted,
                    signedInAt = System.currentTimeMillis(),
                    syncChannelId = adoptedChannelId,
                    syncSecretKeyBase64 = adoptedKeyBase64,
                    cloudSyncUrl = adoptedCloudUrl,
                    lastSyncedAt = System.currentTimeMillis(),
                    lastSyncSummary = outcome.summaryMessage
                )
            }
        }
        repository.saveUserAccount(updatedAccount)
        ensureCurrentDeviceEntry()
        refreshRegisteredChannels()
        onDataMerged()

        // Merge from and push to the canonical account channel in Cloud so account-scoped settings (e.g. omdbApiKey) sync cleanly
        if (updatedAccount.syncChannelId != channelId) {
            SyncCrypto.decodeKeyBase64(updatedAccount.syncSecretKeyBase64)?.let { canonicalKey ->
                val resolvedCloud = cloudClient.resolveEffectiveCloudBaseUrl(updatedAccount.cloudSyncUrl)
                cloudClient.pull(resolvedCloud, updatedAccount.syncChannelId).getOrNull()?.let { remoteEnv ->
                    decryptEnvelope(remoteEnv, canonicalKey)?.let { remoteCanonicalSnap ->
                        val localBeforeCanonical = repository.exportSyncSnapshot(localDeviceName, localDeviceType)
                        val canonicalMerged = SyncMerger.merge(
                            local = localBeforeCanonical,
                            remote = remoteCanonicalSnap,
                            localDeviceId = repository.getOrCreateLocalDeviceId()
                        )
                        repository.applyMergedSyncSnapshot(canonicalMerged)
                        onDataMerged()
                    }
                }
                val mergedSnap = repository.exportSyncSnapshot(localDeviceName, localDeviceType)
                val pushed = encryptSnapshot(mergedSnap, updatedAccount.syncChannelId, canonicalKey)
                cloudClient.push(resolvedCloud, updatedAccount.syncChannelId, pushed).onSuccess {
                    lastObservedCloudDigest = envelopeDigest(pushed)
                }
            }
        }
        publishLocalPairingCodeToCloudAsync()

        return Result.success(outcome)
    }

    suspend fun syncNow(
        manualPeerAddress: String = "",
        silent: Boolean = false
    ): Result<SyncOutcome> {
        val account = repository.getUserAccount()
        if (!account.isSignedIn || account.syncChannelId.isBlank()) {
            val err = IllegalStateException("Eşitleme için önce e-posta veya kod ile giriş yapın.")
            if (!silent) _syncStatus.value = SyncStatusState.Error(err.message ?: "Hesap bağlı değil.")
            return Result.failure(err)
        }
        val keyBytes = SyncCrypto.decodeKeyBase64(account.syncSecretKeyBase64)
            ?: return Result.failure(IllegalStateException("Hesap anahtarı eksik, lütfen yeniden giriş yapın."))

        val effectiveCloudUrl = cloudClient.resolveEffectiveCloudBaseUrl(account.cloudSyncUrl)
        return performSyncInternal(
            channelId = account.syncChannelId,
            keyBytes = keyBytes,
            cloudUrl = effectiveCloudUrl,
            manualPeerAddress = manualPeerAddress,
            requireAtLeastOneRemote = false,
            silent = silent
        )
    }

    fun onSignOut() {
        debouncedSyncJob?.cancel()
        refreshRegisteredChannels()
        _syncStatus.value = SyncStatusState.Idle
    }

    private suspend fun performSyncInternal(
        channelId: String,
        keyBytes: ByteArray,
        cloudUrl: String,
        manualPeerAddress: String,
        requireAtLeastOneRemote: Boolean,
        silent: Boolean
    ): Result<SyncOutcome> = syncMutex.withLock {
        withContext(Dispatchers.IO) {
            if (!silent) {
                _syncStatus.value = SyncStatusState.Syncing("Aynı Wi-Fi'deki cihazlar ve bulut aranıyor...")
            }

            ensureCurrentDeviceEntry()
            val initiatorAccount = repository.getUserAccount()
            val shouldEmbedInitiatorChannel = initiatorAccount.isSignedIn &&
                initiatorAccount.syncChannelId.isNotBlank() &&
                initiatorAccount.syncChannelId != channelId &&
                SyncCrypto.decodeKeyBase64(initiatorAccount.syncSecretKeyBase64) != null

            fun attachInitiatorHandoffIfNeeded(snap: SyncSnapshot): SyncSnapshot {
                return if (shouldEmbedInitiatorChannel && snap.sharedChannelId.isBlank()) {
                    snap.copy(
                        sharedAccountEmail = initiatorAccount.email,
                        sharedAccountDisplayName = initiatorAccount.displayName,
                        sharedChannelId = initiatorAccount.syncChannelId,
                        sharedSecretKeyBase64 = initiatorAccount.syncSecretKeyBase64,
                        sharedCloudSyncUrl = initiatorAccount.cloudSyncUrl
                    )
                } else {
                    snap
                }
            }

            var localSnapshot = attachInitiatorHandoffIfNeeded(
                repository.exportSyncSnapshot(localDeviceName, localDeviceType)
            )
            var syncedViaCloud = false
            var syncedViaLan = false
            var cloudError: String? = null
            var lanError: String? = null
            val syncedPeerNames = LinkedHashSet<String>()
            var sharedAccountEmail = ""
            var sharedAccountDisplayName = ""
            var sharedChannelId = ""
            var sharedSecretKeyBase64 = ""
            var sharedCloudSyncUrl = ""

            // 1. Pull from Cloud REST URL (built-in Falcon Firebase Realtime DB or custom URL)
            if (cloudUrl.isNotBlank()) {
                val pullRes = cloudClient.pull(cloudUrl, channelId)
                pullRes.onSuccess { rawEnvelope ->
                    if (rawEnvelope != null) {
                        val remoteEnvelope = sanitizeEnvelope(rawEnvelope)
                        val decrypted = decryptEnvelope(remoteEnvelope, keyBytes)
                        if (decrypted != null) {
                            if (decrypted.sharedChannelId.isNotBlank() &&
                                SyncCrypto.decodeKeyBase64(decrypted.sharedSecretKeyBase64) != null
                            ) {
                                sharedAccountEmail = decrypted.sharedAccountEmail
                                sharedAccountDisplayName = decrypted.sharedAccountDisplayName
                                sharedChannelId = decrypted.sharedChannelId
                                sharedSecretKeyBase64 = decrypted.sharedSecretKeyBase64
                            }
                            if (decrypted.sharedCloudSyncUrl.isNotBlank()) {
                                sharedCloudSyncUrl = decrypted.sharedCloudSyncUrl
                            }
                            val retiredIds = repository.getRetiredLocalDeviceIds()
                            localSnapshot = SyncMerger.merge(
                                local = localSnapshot,
                                remote = decrypted,
                                localDeviceId = localDeviceId,
                                retiredLocalDeviceIds = retiredIds
                            )
                            val peerId = remoteEnvelope.senderDeviceId.ifBlank { decrypted.deviceId }
                            val peerName = remoteEnvelope.senderDeviceName.ifBlank { decrypted.deviceName }.ifBlank { "Falcon TV" }
                            val peerType = remoteEnvelope.senderDeviceType.ifBlank { decrypted.deviceType }.ifBlank { "Android" }
                            val nowTs = System.currentTimeMillis()
                            localSnapshot = upsertPeerInSnapshot(
                                snapshot = localSnapshot,
                                peerId = peerId,
                                peerName = peerName,
                                peerType = peerType,
                                pairingCode = repository.getUserAccount().pairingCode,
                                now = nowTs,
                                retiredIds = retiredIds
                            )
                            if (peerId.isNotBlank() && peerId != localDeviceId && peerId !in retiredIds) {
                                syncedPeerNames.add(peerName)
                            }
                            repository.applyMergedSyncSnapshot(localSnapshot)
                            syncedViaCloud = true
                        } else {
                            cloudError = "Bulut verisinin şifresi çözülemedi (şifre veya kod farklı)."
                        }
                    } else if (!requireAtLeastOneRemote) {
                        // Cloud bucket is reachable and empty for a new email account; we will push local state below
                        syncedViaCloud = true
                    }
                }.onFailure { err ->
                    cloudError = err.message
                }
            }

            // 2. Discover & exchange with LAN peers on the same Wi-Fi
            val peerTargets = LinkedHashMap<String, Pair<String, Int>>() // "host:port" -> (host, port)
            val mismatchedDevices = LinkedHashMap<String, DiscoveredLanDevice>()

            // 2a. Optional manual IP:port
            LanSyncTransport.parseManualHostAndPort(manualPeerAddress)?.let { (h, p) ->
                peerTargets["$h:$p"] = h to p
            }

            // 2b. Previously paired devices with known LAN host
            repository.getPairedDevices()
                .filter { !it.isCurrentDevice && it.lastHost.isNotBlank() }
                .forEach { dev ->
                    val port = if (dev.lastPort > 0) dev.lastPort else LanSyncTransport.DEFAULT_TCP_PORT
                    peerTargets["${dev.lastHost}:$port"] = dev.lastHost to port
                }

            // 2c. Live UDP broadcast discovery (fast check on same Wi-Fi)
            val udpTimeoutMs = if (syncedViaCloud) 700L else 1_500L
            val discoveredPeers = withMulticastLock {
                lanTransport.discoverPeers(channelId, timeoutMs = udpTimeoutMs)
            }
            discoveredPeers.forEach { peer ->
                peerTargets["${peer.host}:${peer.port}"] = peer.host to peer.port
            }

            // 2d. Fast parallel TCP /24 subnet scan fallback when Cloud did not sync and UDP found no peers
            if (!syncedViaCloud && discoveredPeers.isEmpty() && manualPeerAddress.isBlank()) {
                if (!silent) {
                    _syncStatus.value = SyncStatusState.Syncing("Wi-Fi ağı taranıyor (TCP tarama)...")
                }
                val scannedDevices = lanTransport.scanSubnetForPeers(channelId)
                for (dev in scannedDevices) {
                    if (dev.matchesChannel) {
                        peerTargets["${dev.host}:${dev.port}"] = dev.host to dev.port
                    } else {
                        mismatchedDevices[dev.deviceId] = dev
                    }
                }
            }

            for ((_, hostPort) in peerTargets) {
                val (host, port) = hostPort
                val outgoing = encryptSnapshot(attachInitiatorHandoffIfNeeded(localSnapshot), channelId, keyBytes)
                val exchangeRes = lanTransport.exchangeWithPeer(host, port, outgoing)
                exchangeRes.onSuccess { rawPeerEnvelope ->
                    val peerEnvelope = sanitizeEnvelope(rawPeerEnvelope)
                    val remoteSnap = decryptEnvelope(peerEnvelope, keyBytes)
                    if (remoteSnap != null) {
                        if (remoteSnap.sharedChannelId.isNotBlank() &&
                            SyncCrypto.decodeKeyBase64(remoteSnap.sharedSecretKeyBase64) != null
                        ) {
                            sharedAccountEmail = remoteSnap.sharedAccountEmail
                            sharedAccountDisplayName = remoteSnap.sharedAccountDisplayName
                            sharedChannelId = remoteSnap.sharedChannelId
                            sharedSecretKeyBase64 = remoteSnap.sharedSecretKeyBase64
                        }
                        if (remoteSnap.sharedCloudSyncUrl.isNotBlank()) {
                            sharedCloudSyncUrl = remoteSnap.sharedCloudSyncUrl
                        }
                        val retiredIds = repository.getRetiredLocalDeviceIds()
                        localSnapshot = SyncMerger.merge(
                            local = localSnapshot,
                            remote = remoteSnap,
                            localDeviceId = localDeviceId,
                            retiredLocalDeviceIds = retiredIds
                        )
                        // Record peer device with its live LAN host/port
                        val peerId = peerEnvelope.senderDeviceId.ifBlank { remoteSnap.deviceId }
                        val peerName = peerEnvelope.senderDeviceName.ifBlank { remoteSnap.deviceName }.ifBlank { "Falcon TV" }
                        val peerType = peerEnvelope.senderDeviceType.ifBlank { remoteSnap.deviceType }.ifBlank { "Android" }
                        val peerPort = peerEnvelope.senderPort.takeIf { it > 0 } ?: port
                        val nowTs = System.currentTimeMillis()
                        localSnapshot = upsertPeerInSnapshot(
                            snapshot = localSnapshot,
                            peerId = peerId,
                            peerName = peerName,
                            peerType = peerType,
                            pairingCode = repository.getUserAccount().pairingCode,
                            now = nowTs,
                            retiredIds = retiredIds,
                            host = host,
                            port = peerPort
                        )
                        if (peerId.isNotBlank() && peerId != localDeviceId && peerId !in retiredIds) {
                            syncedPeerNames.add(peerName)
                        }
                        repository.applyMergedSyncSnapshot(localSnapshot)
                        syncedViaLan = true
                    } else {
                        lanError = "Cihaz şifresi çözülemedi (kod veya şifre uyuşmuyor)."
                    }
                }.onFailure { err ->
                    if (lanError == null) lanError = err.message
                }
            }

            // 3. Push merged state back to Cloud REST URL (skip pushing if pairing code wasn't found anywhere)
            val effectivePushCloudUrl = cloudUrl.ifBlank { sharedCloudSyncUrl }
            val shouldPushToCloud = !requireAtLeastOneRemote || syncedViaCloud || syncedViaLan
            if (shouldPushToCloud && effectivePushCloudUrl.isNotBlank() && cloudError == null) {
                val pushEnvelope = encryptSnapshot(attachInitiatorHandoffIfNeeded(localSnapshot), channelId, keyBytes)
                cloudClient.push(effectivePushCloudUrl, channelId, pushEnvelope)
                    .onSuccess {
                        syncedViaCloud = true
                        lastObservedCloudDigest = envelopeDigest(pushEnvelope)
                    }
                    .onFailure { err -> cloudError = err.message }
            }

            val mismatchedHint = mismatchedDevices.values.firstOrNull()?.let { dev ->
                "Wi-Fi'de '${dev.deviceName}' (${dev.host}) bulundu ancak farklı e-posta/şifre ile bağlı veya henüz oturum açılmamış."
            }

            if (requireAtLeastOneRemote && !syncedViaLan && !syncedViaCloud) {
                val detail = lanError ?: mismatchedHint ?: cloudError ?: (
                    "Aynı Wi-Fi ağında bu koda sahip açık Falcon TV (v4.4+) cihazı bulunamadı. " +
                        "Diğer cihazda güncel Falcon TV'yi açık tutup aynı Wi-Fi'ye bağlayın " +
                        "(veya diğer cihazın IP adresini / Bulut URL'sini girin)."
                    )
                if (!silent) _syncStatus.value = SyncStatusState.Error(detail)
                return@withContext Result.failure(IllegalStateException(detail))
            }

            val finalSnapshot = repository.exportSyncSnapshot(localDeviceName, localDeviceType)
            val now = System.currentTimeMillis()
            val stats = buildSyncStatsLabel(finalSnapshot)

            val summary = when {
                syncedViaLan && syncedViaCloud ->
                    "Wi-Fi (${syncedPeerNames.joinToString(", ").ifBlank { "Cihaz" }}) + Bulut eşitlendi • $stats"
                syncedViaLan ->
                    "Wi-Fi eşitlendi (${syncedPeerNames.joinToString(", ").ifBlank { "Cihaz" }}) • $stats"
                syncedViaCloud ->
                    "Bulut eşitlendi • $stats"
                mismatchedHint != null ->
                    mismatchedHint
                cloudError != null ->
                    "Bulut hatası: $cloudError"
                effectivePushCloudUrl.isBlank() ->
                    "Aynı Wi-Fi'de başka açık Falcon TV bulunamadı ve Bulut URL tanımlı değil. Diğer cihazda da güncel Falcon TV'yi açıp aynı e-posta/şifre ile giriş yapın."
                else ->
                    "Yerel oturum aktif. Diğer cihaz aynı Wi-Fi'de açıldığında otomatik eşitlenecek."
            }

            val currentAccount = repository.getUserAccount()
            if (currentAccount.isSignedIn && currentAccount.syncChannelId == channelId) {
                repository.saveUserAccount(
                    currentAccount.copy(
                        lastSyncedAt = if (syncedViaLan || syncedViaCloud) now else currentAccount.lastSyncedAt,
                        lastSyncSummary = summary
                    )
                )
            }

            withContext(Dispatchers.Main) {
                onDataMerged()
            }

            val outcome = SyncOutcome(
                syncedPeers = syncedPeerNames.size,
                syncedViaCloud = syncedViaCloud,
                syncedViaLan = syncedViaLan,
                favoritesCount = finalSnapshot.favorites.size,
                savedCount = finalSnapshot.savedItems.size,
                watchProgressCount = finalSnapshot.watchProgress.size,
                customSitesCount = finalSnapshot.customSiteProviders.size,
                m3uPlaylistsCount = finalSnapshot.userM3uPlaylists.count { it.enabled },
                repositoriesCount = finalSnapshot.savedRepositories.size,
                peerNames = syncedPeerNames.toList(),
                summaryMessage = summary,
                sharedAccountEmail = sharedAccountEmail,
                sharedAccountDisplayName = sharedAccountDisplayName,
                sharedChannelId = sharedChannelId,
                sharedSecretKeyBase64 = sharedSecretKeyBase64,
                sharedCloudSyncUrl = sharedCloudSyncUrl
            )

            if (!silent || syncedViaLan || syncedViaCloud) {
                _syncStatus.value = when {
                    syncedViaLan || syncedViaCloud -> SyncStatusState.Success(
                        summary = summary,
                        syncedAt = now,
                        viaLan = syncedViaLan,
                        viaCloud = syncedViaCloud
                    )
                    cloudError != null || mismatchedHint != null -> SyncStatusState.Error(summary)
                    else -> SyncStatusState.Info(summary)
                }
            }

            Result.success(outcome)
        }
    }

    /**
     * Handles an incoming encrypted POST /sync request from another Falcon TV device on the Wi-Fi.
     * Merges incoming state with local state, saves immediately, notifies UI, and replies with merged state.
     */
    private fun handleIncomingLanEnvelope(
        rawEnvelope: SyncEncryptedEnvelope,
        remoteHost: String
    ): SyncEncryptedEnvelope? {
        val envelope = sanitizeEnvelope(rawEnvelope)
        if (envelope.senderDeviceId == localDeviceId) return null
        val entry = activeKeysByChannel[envelope.channelId] ?: return null
        val remoteSnapshot = decryptEnvelope(envelope, entry.secretKey) ?: return null

        val (replySnapshot, effectiveAccountAfterLan) = runBlocking {
            syncMutex.withLock {
                val retiredIds = repository.getRetiredLocalDeviceIds()
                val localSnapshot = repository.exportSyncSnapshot(localDeviceName, localDeviceType)
                var merged = SyncMerger.merge(
                    local = localSnapshot,
                    remote = remoteSnapshot,
                    localDeviceId = localDeviceId,
                    retiredLocalDeviceIds = retiredIds
                )

                val peerId = envelope.senderDeviceId.ifBlank { remoteSnapshot.deviceId }
                val peerName = envelope.senderDeviceName.ifBlank { remoteSnapshot.deviceName }.ifBlank { "Falcon TV" }
                val peerType = envelope.senderDeviceType.ifBlank { remoteSnapshot.deviceType }.ifBlank { "Android" }
                val peerPort = envelope.senderPort.takeIf { it > 0 } ?: LanSyncTransport.DEFAULT_TCP_PORT

                merged = upsertPeerInSnapshot(
                    snapshot = merged,
                    peerId = peerId,
                    peerName = peerName,
                    peerType = peerType,
                    pairingCode = entry.pairingCode,
                    now = System.currentTimeMillis(),
                    retiredIds = retiredIds,
                    host = remoteHost,
                    port = peerPort
                )

                repository.applyMergedSyncSnapshot(merged)

                // If this device was hosting its pairing code (or on a code channel) and the incoming peer handed off
                // an Email / canonical group channel, adopt that shared channel so all devices stay on one channel!
                val currentAccount = repository.getUserAccount()
                val now = System.currentTimeMillis()
                val stats = buildSyncStatsLabel(merged)
                val summary = "$peerName ile Wi-Fi eşitlendi • $stats"
                val incomingSharedKey = if (remoteSnapshot.sharedChannelId.isNotBlank()) {
                    SyncCrypto.decodeKeyBase64(remoteSnapshot.sharedSecretKeyBase64)
                } else {
                    null
                }

                val updatedAccount: UserAccount? = when {
                    incomingSharedKey != null && (!currentAccount.isSignedIn || currentAccount.authMethod == AccountAuthMethod.PAIRING_CODE) -> {
                        val adopted = if (remoteSnapshot.sharedAccountEmail.isNotBlank()) {
                            UserAccount(
                                isSignedIn = true,
                                authMethod = AccountAuthMethod.EMAIL,
                                email = remoteSnapshot.sharedAccountEmail,
                                displayName = remoteSnapshot.sharedAccountDisplayName.ifBlank { "$peerName ile Eşleşti" },
                                pairingCode = entry.pairingCode.ifBlank { currentAccount.pairingCode },
                                signedInAt = currentAccount.signedInAt.takeIf { it > 0L } ?: now,
                                syncChannelId = remoteSnapshot.sharedChannelId,
                                syncSecretKeyBase64 = remoteSnapshot.sharedSecretKeyBase64,
                                cloudSyncUrl = remoteSnapshot.sharedCloudSyncUrl.ifBlank { currentAccount.cloudSyncUrl },
                                lastSyncedAt = now,
                                lastSyncSummary = summary
                            )
                        } else {
                            UserAccount(
                                isSignedIn = true,
                                authMethod = AccountAuthMethod.PAIRING_CODE,
                                displayName = remoteSnapshot.sharedAccountDisplayName.ifBlank { "$peerName ile Eşleşti" },
                                pairingCode = entry.pairingCode.ifBlank { currentAccount.pairingCode },
                                signedInAt = currentAccount.signedInAt.takeIf { it > 0L } ?: now,
                                syncChannelId = remoteSnapshot.sharedChannelId,
                                syncSecretKeyBase64 = remoteSnapshot.sharedSecretKeyBase64,
                                cloudSyncUrl = remoteSnapshot.sharedCloudSyncUrl.ifBlank { currentAccount.cloudSyncUrl },
                                lastSyncedAt = now,
                                lastSyncSummary = summary
                            )
                        }
                        repository.saveUserAccount(adopted)
                        refreshRegisteredChannels()
                        adopted
                    }
                    entry.isPairingListener && !currentAccount.isSignedIn -> {
                        val promoted = UserAccount(
                            isSignedIn = true,
                            authMethod = AccountAuthMethod.PAIRING_CODE,
                            displayName = "$peerName ile Eşleşti",
                            pairingCode = entry.pairingCode,
                            signedInAt = now,
                            syncChannelId = entry.channelId,
                            syncSecretKeyBase64 = SyncCrypto.encodeKeyBase64(entry.secretKey),
                            cloudSyncUrl = remoteSnapshot.sharedCloudSyncUrl.ifBlank { currentAccount.cloudSyncUrl },
                            lastSyncedAt = now,
                            lastSyncSummary = summary
                        )
                        repository.saveUserAccount(promoted)
                        refreshRegisteredChannels()
                        promoted
                    }
                    currentAccount.isSignedIn -> {
                        val updated = currentAccount.copy(
                            lastSyncedAt = now,
                            lastSyncSummary = summary
                        )
                        repository.saveUserAccount(updated)
                        updated
                    }
                    else -> null
                }

                _syncStatus.value = SyncStatusState.Success(
                    summary = summary,
                    syncedAt = now,
                    viaLan = true,
                    viaCloud = false
                )

                // If this host device is already signed in with Email or Pairing Code group, hand off the shared channel
                // inside the AES-256-GCM encrypted pairing reply so both devices remain on the exact same channel.
                val activeForHandoff = updatedAccount ?: currentAccount
                val reply = if (entry.isPairingListener && activeForHandoff.isSignedIn && activeForHandoff.syncChannelId.isNotBlank()) {
                    merged.copy(
                        sharedAccountEmail = activeForHandoff.email,
                        sharedAccountDisplayName = activeForHandoff.displayName,
                        sharedChannelId = activeForHandoff.syncChannelId,
                        sharedSecretKeyBase64 = activeForHandoff.syncSecretKeyBase64,
                        sharedCloudSyncUrl = activeForHandoff.cloudSyncUrl
                    )
                } else {
                    merged.copy(sharedCloudSyncUrl = activeForHandoff.cloudSyncUrl)
                }
                reply to updatedAccount
            }
        }

        scope.launch(Dispatchers.Main) {
            onDataMerged()
        }

        // Also mirror the LAN-merged snapshot to Cloud in background so devices sync across networks too
        if (effectiveAccountAfterLan != null && effectiveAccountAfterLan.syncChannelId.isNotBlank()) {
            scope.launch(Dispatchers.IO) {
                val keyForCloud = SyncCrypto.decodeKeyBase64(effectiveAccountAfterLan.syncSecretKeyBase64) ?: return@launch
                val cloudBase = cloudClient.resolveEffectiveCloudBaseUrl(effectiveAccountAfterLan.cloudSyncUrl)
                if (cloudBase.isBlank()) return@launch
                val snap = repository.exportSyncSnapshot(localDeviceName, localDeviceType)
                val env = encryptSnapshot(snap, effectiveAccountAfterLan.syncChannelId, keyForCloud)
                cloudClient.push(cloudBase, effectiveAccountAfterLan.syncChannelId, env).onSuccess {
                    lastObservedCloudDigest = envelopeDigest(env)
                }
            }
        }

        return encryptSnapshot(replySnapshot, entry.channelId, entry.secretKey)
    }

    private fun encryptSnapshot(
        snapshot: SyncSnapshot,
        channelId: String,
        keyBytes: ByteArray
    ): SyncEncryptedEnvelope {
        val plainJson = gson.toJson(snapshot)
        val (ivB64, cipherB64) = SyncCrypto.encrypt(plainJson, keyBytes)
        return SyncEncryptedEnvelope(
            version = 1,
            channelId = channelId,
            senderDeviceId = localDeviceId,
            senderDeviceName = localDeviceName,
            senderDeviceType = localDeviceType,
            senderPort = lanTransport.listeningTcpPort,
            updatedAt = snapshot.updatedAt,
            ivBase64 = ivB64,
            cipherTextBase64 = cipherB64
        )
    }

    private fun decryptEnvelope(
        envelope: SyncEncryptedEnvelope,
        keyBytes: ByteArray
    ): SyncSnapshot? {
        return runCatching {
            val safeEnvelope = sanitizeEnvelope(envelope)
            val json = SyncCrypto.decrypt(safeEnvelope.ivBase64, safeEnvelope.cipherTextBase64, keyBytes)
            val parsed = gson.fromJson(json, SyncSnapshot::class.java) ?: return null
            sanitizeDeserializedSnapshot(parsed)
        }.getOrNull()
    }

    private suspend fun <T> withMulticastLock(block: suspend () -> T): T {
        val lock = runCatching {
            val wifi = appContext.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
            wifi?.createMulticastLock("falcontv_lan_sync")?.apply {
                setReferenceCounted(false)
                acquire()
            }
        }.getOrNull()
        return try {
            block()
        } finally {
            runCatching { if (lock?.isHeld == true) lock.release() }
        }
    }

    private fun handleIncomingVoiceRemoteCommand(
        rawEnvelope: SyncEncryptedEnvelope
    ): LanSyncTransport.RemoteCommandHttpResult {
        if (!isVoiceLanReceiverEnabled()) {
            return LanSyncTransport.RemoteCommandHttpResult(
                httpCode = 403,
                ok = false,
                message = "TV'de LAN TV Köprüsü kapalı. Ayarlar > Sesli Asistan bölümünden açın."
            )
        }
        val envelope = sanitizeEnvelope(rawEnvelope)
        if (envelope.senderDeviceId == localDeviceId) {
            return LanSyncTransport.RemoteCommandHttpResult(400, false, "Kendi komutu yoksayıldı.")
        }
        val entry = activeKeysByChannel[envelope.channelId]
            ?: return LanSyncTransport.RemoteCommandHttpResult(
                httpCode = 401,
                ok = false,
                message = "Eşleştirme/hesap anahtarı doğrulaması başarısız."
            )

        val plainJson = runCatching {
            SyncCrypto.decrypt(envelope.ivBase64, envelope.cipherTextBase64, entry.secretKey)
        }.getOrNull() ?: return LanSyncTransport.RemoteCommandHttpResult(
            httpCode = 401,
            ok = false,
            message = "Komut şifresi çözülemedi."
        )

        val command = runCatching {
            gson.fromJson(plainJson, com.example.falcontv.data.voice.VoiceRemoteCommand::class.java)
        }.getOrNull()
        if (command == null || command.action.isBlank()) {
            return LanSyncTransport.RemoteCommandHttpResult(400, false, "Geçersiz komut paketi.")
        }

        val nowMs = System.currentTimeMillis()
        if (command.timestampMs > 0L && kotlin.math.abs(nowMs - command.timestampMs) > 5 * 60_000L) {
            return LanSyncTransport.RemoteCommandHttpResult(401, false, "Komut zaman damgası geçersiz.")
        }

        val senderName = envelope.senderDeviceName.ifBlank { "Telefon" }
        val ack = onIncomingVoiceRemoteCommand(command, senderName)
        return LanSyncTransport.RemoteCommandHttpResult(
            httpCode = 200,
            ok = true,
            message = ack?.takeIf { it.isNotBlank() } ?: "Komut TV'de yürütülüyor."
        )
    }

    fun getActiveVoiceAuthChannel(): Pair<String, ByteArray>? {
        val account = repository.getUserAccount()
        if (!account.isSignedIn || account.syncChannelId.isBlank()) return null
        val key = SyncCrypto.decodeKeyBase64(account.syncSecretKeyBase64) ?: return null
        return account.syncChannelId to key
    }

    suspend fun discoverVoiceLanPeers(
        allowSubnetScan: Boolean = true
    ): List<LanSyncTransport.VoicePeerHealth> = withContext(Dispatchers.IO) {
        val authChannelId = getActiveVoiceAuthChannel()?.first.orEmpty()
        val candidateHostPorts = LinkedHashMap<String, Pair<String, Int>>()

        // 1. Önceden eşleştirilmiş cihazların bilinen LAN adresleri
        repository.getPairedDevices()
            .filter { !it.isCurrentDevice && it.lastHost.isNotBlank() }
            .forEach { dev ->
                val port = if (dev.lastPort > 0) dev.lastPort else LanSyncTransport.DEFAULT_TCP_PORT
                candidateHostPorts["${dev.lastHost}:$port"] = dev.lastHost to port
            }

        // 2. Canlı UDP broadcast keşfi (yalnızca aktif eşleştirilmiş kanal varsa)
        if (authChannelId.isNotBlank()) {
            val udpPeers = withMulticastLock {
                lanTransport.discoverPeers(authChannelId, timeoutMs = 1_100L)
            }
            udpPeers.forEach { peer ->
                candidateHostPorts["${peer.host}:${peer.port}"] = peer.host to peer.port
            }
        }

        val probed = mutableListOf<LanSyncTransport.VoicePeerHealth>()
        for ((_, hp) in candidateHostPorts) {
            lanTransport.probeVoicePeerHealth(
                host = hp.first,
                port = hp.second,
                channelId = authChannelId,
                connectTimeoutMs = 450
            )?.let { probed.add(it) }
        }

        // 3. UDP/kayıtlı adreslerde eşleşen TV bulunamadıysa hızlı TCP /24 alt ağ taraması
        val hasMatchingTv = probed.any {
            it.matchesChannel &&
                (it.deviceType.contains("TV", ignoreCase = true) || it.deviceType.contains("Fire", ignoreCase = true))
        }
        if (!hasMatchingTv && allowSubnetScan && authChannelId.isNotBlank()) {
            val scanned = lanTransport.scanSubnetForPeers(authChannelId)
            for (dev in scanned) {
                if (probed.none { it.deviceId == dev.deviceId }) {
                    lanTransport.probeVoicePeerHealth(
                        host = dev.host,
                        port = dev.port,
                        channelId = authChannelId,
                        connectTimeoutMs = 450
                    )?.let { probed.add(it) }
                }
            }
        }

        probed.distinctBy { it.deviceId }
    }

    suspend fun sendEncryptedVoiceRemoteCommand(
        host: String,
        port: Int,
        command: com.example.falcontv.data.voice.VoiceRemoteCommand
    ): Result<String> = withContext(Dispatchers.IO) {
        val (channelId, keyBytes) = getActiveVoiceAuthChannel()
            ?: return@withContext Result.failure(
                IllegalStateException(
                    "TV'ye komut göndermek için cihazların Hesap & Senkronizasyon üzerinden eşleştirilmiş olması gerekir."
                )
            )
        val plain = gson.toJson(command)
        val (iv, cipher) = SyncCrypto.encrypt(plain, keyBytes)
        val envelope = SyncEncryptedEnvelope(
            version = 1,
            channelId = channelId,
            senderDeviceId = localDeviceId,
            senderDeviceName = localDeviceName,
            senderDeviceType = localDeviceType,
            senderPort = lanTransport.listeningTcpPort,
            updatedAt = System.currentTimeMillis(),
            ivBase64 = iv,
            cipherTextBase64 = cipher
        )
        lanTransport.sendRemoteCommand(host, port, envelope)
    }

    companion object {
        private const val FOREGROUND_CLOUD_POLL_INTERVAL_MS = 12_000L
        private const val PAIRING_CLOUD_WATCH_WINDOW_MS = 15 * 60_000L

        /**
         * Normalizes any legacy/partial JSON fields left null by Gson deserialization
         * across SyncSnapshot and its nested models (ContentItem, AppSettings/hidden categories,
         * PlaybackSettings/subtitle preferences, M3uPlaylistExclusions, WatchProgress, etc.).
         */
        fun sanitizeDeserializedSnapshot(raw: SyncSnapshot): SyncSnapshot {
            val base = SyncMerger.sanitizeSnapshot(raw)
            return base.copy(
                appSettings = base.appSettings?.normalized(),
                playbackSettings = base.playbackSettings?.normalized(),
                m3uExclusions = SyncMerger.sanitizeM3uExclusionsMap(base.m3uExclusions)
            )
        }

        fun sanitizeEnvelope(envelope: SyncEncryptedEnvelope): SyncEncryptedEnvelope =
            SyncEncryptedEnvelope(
                version = envelope.version,
                channelId = safeString(envelope.channelId),
                senderDeviceId = safeString(envelope.senderDeviceId),
                senderDeviceName = safeString(envelope.senderDeviceName),
                senderDeviceType = safeString(envelope.senderDeviceType),
                senderPort = envelope.senderPort,
                updatedAt = envelope.updatedAt,
                ivBase64 = safeString(envelope.ivBase64),
                cipherTextBase64 = safeString(envelope.cipherTextBase64)
            )

        fun sanitizeUserProfile(profile: UserProfile): UserProfile = profile.normalized()

        fun sanitizeEpgSource(source: EpgSource): EpgSource = source.sanitized()

        private fun safeString(value: String?): String = value.orEmpty()

        fun buildCurrentDeviceName(): String {
            val manufacturer = Build.MANUFACTURER.orEmpty().trim()
            val model = Build.MODEL.orEmpty().trim()
            val combined = when {
                manufacturer.isBlank() && model.isBlank() -> "Falcon Cihazı"
                model.startsWith(manufacturer, ignoreCase = true) -> model
                else -> "$manufacturer $model".trim()
            }
            return combined.replaceFirstChar { it.titlecase(Locale.getDefault()) }
        }

        fun detectDeviceType(context: Context): String {
            val manufacturer = Build.MANUFACTURER.orEmpty()
            val model = Build.MODEL.orEmpty()
            if (manufacturer.equals("Amazon", ignoreCase = true) &&
                model.startsWith("AFT", ignoreCase = true)
            ) {
                return "Fire TV"
            }
            val uiMode = runCatching {
                val manager = context.getSystemService(Context.UI_MODE_SERVICE) as? UiModeManager
                manager?.currentModeType
            }.getOrNull()
            return if (uiMode == Configuration.UI_MODE_TYPE_TELEVISION) {
                "Android TV"
            } else {
                "Android"
            }
        }
    }
}
