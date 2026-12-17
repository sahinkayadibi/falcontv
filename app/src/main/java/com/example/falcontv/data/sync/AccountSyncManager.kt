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
        gson = gson
    )

    fun start() {
        refreshRegisteredChannels()
        acquireListenerMulticastLock()
        lanTransport.start()
        refreshLocalAddressLabel()
        ensureCurrentDeviceEntry()
        startForegroundCloudWatcher()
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
            cloudPairingWindowUntilMs = System.currentTimeMillis() + PAIRING_CLOUD_WATCH_WINDOW_MS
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
            val remoteEnvelope = cloudClient.pull(cloudUrl, account.syncChannelId).getOrNull() ?: return
            val digest = envelopeDigest(remoteEnvelope)
            if (digest == lastObservedCloudDigest) return
            if (remoteEnvelope.senderDeviceId == localDeviceId) {
                lastObservedCloudDigest = digest
                return
            }
            syncMutex.withLock {
                val decrypted = decryptEnvelope(remoteEnvelope, keyBytes) ?: return
                var merged = SyncMerger.merge(
                    local = repository.exportSyncSnapshot(localDeviceName, localDeviceType),
                    remote = decrypted,
                    localDeviceId = localDeviceId
                )
                val peerId = remoteEnvelope.senderDeviceId.ifBlank { decrypted.deviceId }
                val peerName = remoteEnvelope.senderDeviceName.ifBlank { decrypted.deviceName }.ifBlank { "Falcon TV" }
                val peerType = remoteEnvelope.senderDeviceType.ifBlank { decrypted.deviceType }.ifBlank { "Android" }
                if (peerId.isNotBlank() && peerId != localDeviceId) {
                    val devices = merged.pairedDevices.toMutableList()
                    devices.removeAll { it.id == peerId }
                    devices.add(
                        PairedDevice(
                            id = peerId,
                            name = peerName,
                            deviceType = peerType,
                            pairingCode = account.pairingCode,
                            pairedAt = System.currentTimeMillis(),
                            isCurrentDevice = false,
                            lastSyncedAt = System.currentTimeMillis()
                        )
                    )
                    merged = merged.copy(pairedDevices = devices)
                }
                repository.applyMergedSyncSnapshot(merged)
                lastObservedCloudDigest = digest
                val now = System.currentTimeMillis()
                val summary = "Bulut eşitlendi ($peerName) • ${buildSyncStatsLabel(merged)}"
                repository.saveUserAccount(
                    account.copy(
                        lastSyncedAt = now,
                        lastSyncSummary = summary
                    )
                )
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

        // Host device waiting on pairing screen: detect if another device paired with our 6-digit code over Cloud
        if (!account.isSignedIn && System.currentTimeMillis() <= cloudPairingWindowUntilMs) {
            val code = _localPairingCode.value
            if (!AccountHelper.isValidPairingCode(code)) return
            val formattedCode = AccountHelper.formatPairingCode(code)
            val pairChannel = SyncCrypto.derivePairingCodeChannelId(formattedCode)
            val pairKey = SyncCrypto.derivePairingCodeKey(formattedCode)
            val remoteEnvelope = cloudClient.pull(cloudUrl, pairChannel).getOrNull() ?: return
            if (remoteEnvelope.senderDeviceId.isBlank() || remoteEnvelope.senderDeviceId == localDeviceId) return

            syncMutex.withLock {
                val decrypted = decryptEnvelope(remoteEnvelope, pairKey) ?: return
                var merged = SyncMerger.merge(
                    local = repository.exportSyncSnapshot(localDeviceName, localDeviceType),
                    remote = decrypted,
                    localDeviceId = localDeviceId
                )
                val peerId = remoteEnvelope.senderDeviceId.ifBlank { decrypted.deviceId }
                val peerName = remoteEnvelope.senderDeviceName.ifBlank { decrypted.deviceName }.ifBlank { "Falcon TV" }
                val peerType = remoteEnvelope.senderDeviceType.ifBlank { decrypted.deviceType }.ifBlank { "Android" }
                val now = System.currentTimeMillis()
                if (peerId.isNotBlank() && peerId != localDeviceId) {
                    val devices = merged.pairedDevices.toMutableList()
                    devices.removeAll { it.id == peerId }
                    devices.add(
                        PairedDevice(
                            id = peerId,
                            name = peerName,
                            deviceType = peerType,
                            pairingCode = formattedCode,
                            pairedAt = now,
                            isCurrentDevice = false,
                            lastSyncedAt = now
                        )
                    )
                    merged = merged.copy(pairedDevices = devices)
                }
                repository.applyMergedSyncSnapshot(merged)

                val hasSharedEmailChannel = decrypted.sharedChannelId.isNotBlank() &&
                    SyncCrypto.decodeKeyBase64(decrypted.sharedSecretKeyBase64) != null
                val summary = "$peerName ile Bulut eşitlendi • ${buildSyncStatsLabel(merged)}"
                val promotedAccount = if (hasSharedEmailChannel && decrypted.sharedAccountEmail.isNotBlank()) {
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
                } else {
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
                repository.saveUserAccount(promotedAccount)
                cloudPairingWindowUntilMs = 0L
                lastObservedCloudDigest = envelopeDigest(remoteEnvelope)
                refreshRegisteredChannels()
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
        val account = repository.getUserAccount()
        if (!account.isSignedIn || account.syncChannelId.isBlank()) return
        debouncedSyncJob?.cancel()
        debouncedSyncJob = scope.launch(Dispatchers.IO) {
            delay(delayMs)
            syncNow(silent = true)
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
            previous.isSignedIn && previous.authMethod == AccountAuthMethod.EMAIL -> {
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

        // If we adopted a shared Email channel from the pairing reply, push merged state to that cloud channel too
        if (adoptedChannelId != channelId) {
            SyncCrypto.decodeKeyBase64(adoptedKeyBase64)?.let { adoptedKey ->
                val resolvedCloud = cloudClient.resolveEffectiveCloudBaseUrl(updatedAccount.cloudSyncUrl)
                val mergedSnap = repository.exportSyncSnapshot(localDeviceName, localDeviceType)
                cloudClient.push(resolvedCloud, adoptedChannelId, encryptSnapshot(mergedSnap, adoptedChannelId, adoptedKey))
            }
        }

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
            var localSnapshot = repository.exportSyncSnapshot(localDeviceName, localDeviceType)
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
                pullRes.onSuccess { remoteEnvelope ->
                    if (remoteEnvelope != null) {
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
                            localSnapshot = SyncMerger.merge(localSnapshot, decrypted, localDeviceId)
                            val peerId = remoteEnvelope.senderDeviceId.ifBlank { decrypted.deviceId }
                            val peerName = remoteEnvelope.senderDeviceName.ifBlank { decrypted.deviceName }.ifBlank { "Falcon TV" }
                            val peerType = remoteEnvelope.senderDeviceType.ifBlank { decrypted.deviceType }.ifBlank { "Android" }
                            if (peerId.isNotBlank() && peerId != localDeviceId) {
                                val updatedDevices = localSnapshot.pairedDevices.toMutableList()
                                updatedDevices.removeAll { it.id == peerId }
                                updatedDevices.add(
                                    PairedDevice(
                                        id = peerId,
                                        name = peerName,
                                        deviceType = peerType,
                                        pairingCode = repository.getUserAccount().pairingCode,
                                        pairedAt = System.currentTimeMillis(),
                                        isCurrentDevice = false,
                                        lastSyncedAt = System.currentTimeMillis()
                                    )
                                )
                                localSnapshot = localSnapshot.copy(pairedDevices = updatedDevices)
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
                val outgoing = encryptSnapshot(localSnapshot, channelId, keyBytes)
                val exchangeRes = lanTransport.exchangeWithPeer(host, port, outgoing)
                exchangeRes.onSuccess { peerEnvelope ->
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
                        localSnapshot = SyncMerger.merge(localSnapshot, remoteSnap, localDeviceId)
                        // Record peer device with its live LAN host/port
                        val peerId = peerEnvelope.senderDeviceId.ifBlank { remoteSnap.deviceId }
                        val peerName = peerEnvelope.senderDeviceName.ifBlank { remoteSnap.deviceName }.ifBlank { "Falcon TV" }
                        val peerType = peerEnvelope.senderDeviceType.ifBlank { remoteSnap.deviceType }.ifBlank { "Android" }
                        val peerPort = peerEnvelope.senderPort.takeIf { it > 0 } ?: port
                        if (peerId.isNotBlank() && peerId != localDeviceId) {
                            val updatedDevices = localSnapshot.pairedDevices.toMutableList()
                            updatedDevices.removeAll { it.id == peerId }
                            updatedDevices.add(
                                PairedDevice(
                                    id = peerId,
                                    name = peerName,
                                    deviceType = peerType,
                                    pairingCode = repository.getUserAccount().pairingCode,
                                    pairedAt = System.currentTimeMillis(),
                                    isCurrentDevice = false,
                                    lastHost = host,
                                    lastPort = peerPort,
                                    lastSyncedAt = System.currentTimeMillis()
                                )
                            )
                            localSnapshot = localSnapshot.copy(pairedDevices = updatedDevices)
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
                val pushEnvelope = encryptSnapshot(localSnapshot, channelId, keyBytes)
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
        envelope: SyncEncryptedEnvelope,
        remoteHost: String
    ): SyncEncryptedEnvelope? {
        val entry = activeKeysByChannel[envelope.channelId] ?: return null
        val remoteSnapshot = decryptEnvelope(envelope, entry.secretKey) ?: return null

        val localSnapshot = repository.exportSyncSnapshot(localDeviceName, localDeviceType)
        var merged = SyncMerger.merge(localSnapshot, remoteSnapshot, localDeviceId)

        val peerId = envelope.senderDeviceId.ifBlank { remoteSnapshot.deviceId }
        val peerName = envelope.senderDeviceName.ifBlank { remoteSnapshot.deviceName }.ifBlank { "Falcon TV" }
        val peerType = envelope.senderDeviceType.ifBlank { remoteSnapshot.deviceType }.ifBlank { "Android" }
        val peerPort = envelope.senderPort.takeIf { it > 0 } ?: LanSyncTransport.DEFAULT_TCP_PORT

        if (peerId.isNotBlank() && peerId != localDeviceId) {
            val devices = merged.pairedDevices.toMutableList()
            devices.removeAll { it.id == peerId }
            devices.add(
                PairedDevice(
                    id = peerId,
                    name = peerName,
                    deviceType = peerType,
                    pairingCode = entry.pairingCode,
                    pairedAt = System.currentTimeMillis(),
                    isCurrentDevice = false,
                    lastHost = remoteHost,
                    lastPort = peerPort,
                    lastSyncedAt = System.currentTimeMillis()
                )
            )
            merged = merged.copy(pairedDevices = devices)
        }

        repository.applyMergedSyncSnapshot(merged)

        // If this device was hosting its pairing code and wasn't signed in yet, promote to signed-in paired state
        val currentAccount = repository.getUserAccount()
        val now = System.currentTimeMillis()
        val stats = buildSyncStatsLabel(merged)
        val summary = "$peerName ile Wi-Fi eşitlendi • $stats"

        if (entry.isPairingListener && !currentAccount.isSignedIn) {
            repository.saveUserAccount(
                UserAccount(
                    isSignedIn = true,
                    authMethod = AccountAuthMethod.PAIRING_CODE,
                    displayName = "$peerName ile Eşleşti",
                    pairingCode = entry.pairingCode,
                    signedInAt = now,
                    syncChannelId = entry.channelId,
                    syncSecretKeyBase64 = SyncCrypto.encodeKeyBase64(entry.secretKey),
                    cloudSyncUrl = currentAccount.cloudSyncUrl,
                    lastSyncedAt = now,
                    lastSyncSummary = summary
                )
            )
            refreshRegisteredChannels()
        } else if (currentAccount.isSignedIn) {
            repository.saveUserAccount(
                currentAccount.copy(
                    lastSyncedAt = now,
                    lastSyncSummary = summary
                )
            )
        }

        _syncStatus.value = SyncStatusState.Success(
            summary = summary,
            syncedAt = now,
            viaLan = true,
            viaCloud = false
        )

        scope.launch(Dispatchers.Main) {
            onDataMerged()
        }

        // If this host device is already signed in with Email or Cloud Sync, hand off the shared channel
        // inside the AES-256-GCM encrypted pairing reply so both devices remain on the exact same channel.
        val replySnapshot = if (entry.isPairingListener && currentAccount.isSignedIn && currentAccount.syncChannelId.isNotBlank()) {
            merged.copy(
                sharedAccountEmail = currentAccount.email,
                sharedAccountDisplayName = currentAccount.displayName,
                sharedChannelId = currentAccount.syncChannelId,
                sharedSecretKeyBase64 = currentAccount.syncSecretKeyBase64,
                sharedCloudSyncUrl = currentAccount.cloudSyncUrl
            )
        } else {
            merged.copy(sharedCloudSyncUrl = currentAccount.cloudSyncUrl)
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
            val json = SyncCrypto.decrypt(envelope.ivBase64, envelope.cipherTextBase64, keyBytes)
            gson.fromJson(json, SyncSnapshot::class.java)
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

    companion object {
        private const val FOREGROUND_CLOUD_POLL_INTERVAL_MS = 20_000L
        private const val PAIRING_CLOUD_WATCH_WINDOW_MS = 15 * 60_000L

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
