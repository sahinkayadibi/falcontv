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
        lanTransport.start()
        refreshLocalAddressLabel()
        ensureCurrentDeviceEntry()
    }

    fun stop() {
        debouncedSyncJob?.cancel()
        lanTransport.stop()
    }

    fun refreshLocalAddressLabel() {
        val ip = LanSyncTransport.getLocalIpv4Address()
        val port = lanTransport.listeningTcpPort.takeIf { it > 0 } ?: LanSyncTransport.DEFAULT_TCP_PORT
        _localAddressLabel.value = if (ip.isNotBlank()) "$ip:$port" else ""
    }

    fun regenerateLocalPairingCode(): String {
        val fresh = repository.regenerateLocalPairingCode()
        _localPairingCode.value = fresh
        refreshRegisteredChannels()
        return fresh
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
        if (updated.isSignedIn && updated.syncChannelId.isNotBlank() && normalized.isNotBlank()) {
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
        val effectiveCloudUrl = cloudClient.normalizeCloudBaseUrl(
            cloudSyncUrl.ifBlank { repository.getUserAccount().cloudSyncUrl }
        )

        val account = UserAccount(
            isSignedIn = true,
            authMethod = AccountAuthMethod.EMAIL,
            email = trimmedEmail,
            displayName = resolvedName,
            pairingCode = "",
            signedInAt = System.currentTimeMillis(),
            syncChannelId = channelId,
            syncSecretKeyBase64 = keyBase64,
            cloudSyncUrl = effectiveCloudUrl
        )
        repository.saveUserAccount(account)
        ensureCurrentDeviceEntry()
        refreshRegisteredChannels()
        lanTransport.start()
        refreshLocalAddressLabel()
        onDataMerged()

        return performSyncInternal(
            channelId = channelId,
            keyBytes = keyBytes,
            cloudUrl = effectiveCloudUrl,
            manualPeerAddress = manualPeerAddress,
            requireAtLeastOneRemote = false,
            silent = false
        )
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
        val effectiveCloudUrl = cloudClient.normalizeCloudBaseUrl(
            cloudSyncUrl.ifBlank { repository.getUserAccount().cloudSyncUrl }
        )

        lanTransport.start()
        refreshLocalAddressLabel()

        // If the user explicitly entered their own pairing code with no cloud URL, inform them
        val isOwnCode = AccountHelper.normalizePairingCode(formatted) ==
            AccountHelper.normalizePairingCode(_localPairingCode.value)
        if (isOwnCode && effectiveCloudUrl.isBlank() && manualPeerAddress.isBlank()) {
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
            outcome.peerNames.firstOrNull()?.let { "$it ile Eşleşti" }
                ?: "Eşleştirilen Hesap ($formatted)"
        }
        val previous = repository.getUserAccount()
        val updatedAccount = if (previous.isSignedIn && previous.authMethod == AccountAuthMethod.EMAIL) {
            previous.copy(
                pairingCode = formatted,
                cloudSyncUrl = effectiveCloudUrl.ifBlank { previous.cloudSyncUrl },
                lastSyncedAt = System.currentTimeMillis(),
                lastSyncSummary = outcome.summaryMessage
            )
        } else {
            UserAccount(
                isSignedIn = true,
                authMethod = AccountAuthMethod.PAIRING_CODE,
                displayName = resolvedName,
                pairingCode = formatted,
                signedInAt = System.currentTimeMillis(),
                syncChannelId = channelId,
                syncSecretKeyBase64 = keyBase64,
                cloudSyncUrl = effectiveCloudUrl,
                lastSyncedAt = System.currentTimeMillis(),
                lastSyncSummary = outcome.summaryMessage
            )
        }
        repository.saveUserAccount(updatedAccount)
        ensureCurrentDeviceEntry()
        refreshRegisteredChannels()
        onDataMerged()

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

        return performSyncInternal(
            channelId = account.syncChannelId,
            keyBytes = keyBytes,
            cloudUrl = account.cloudSyncUrl,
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

            // 1. Pull from optional Cloud REST URL (Firebase Realtime DB) if configured
            if (cloudUrl.isNotBlank()) {
                val pullRes = cloudClient.pull(cloudUrl, channelId)
                pullRes.onSuccess { remoteEnvelope ->
                    if (remoteEnvelope != null) {
                        val decrypted = decryptEnvelope(remoteEnvelope, keyBytes)
                        if (decrypted != null) {
                            localSnapshot = SyncMerger.merge(localSnapshot, decrypted, localDeviceId)
                            repository.applyMergedSyncSnapshot(localSnapshot)
                            syncedViaCloud = true
                        } else {
                            cloudError = "Bulut verisinin şifresi çözülemedi (şifre veya kod farklı)."
                        }
                    } else {
                        // Cloud bucket is reachable and empty; we will push local state below
                        syncedViaCloud = true
                    }
                }.onFailure { err ->
                    cloudError = err.message
                }
            }

            // 2. Discover & exchange with LAN peers on the same Wi-Fi
            val peerTargets = LinkedHashMap<String, Pair<String, Int>>() // "host:port" -> (host, port)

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

            // 2c. Live UDP broadcast discovery (acquires temporary Wifi MulticastLock if permitted)
            val discoveredPeers = withMulticastLock {
                lanTransport.discoverPeers(channelId, timeoutMs = 1_900L)
            }
            discoveredPeers.forEach { peer ->
                peerTargets["${peer.host}:${peer.port}"] = peer.host to peer.port
            }

            for ((_, hostPort) in peerTargets) {
                val (host, port) = hostPort
                val outgoing = encryptSnapshot(localSnapshot, channelId, keyBytes)
                val exchangeRes = lanTransport.exchangeWithPeer(host, port, outgoing)
                exchangeRes.onSuccess { peerEnvelope ->
                    val remoteSnap = decryptEnvelope(peerEnvelope, keyBytes)
                    if (remoteSnap != null) {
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

            // 3. Push merged state back to optional Cloud REST URL
            if (cloudUrl.isNotBlank() && cloudError == null) {
                val pushEnvelope = encryptSnapshot(localSnapshot, channelId, keyBytes)
                cloudClient.push(cloudUrl, channelId, pushEnvelope)
                    .onSuccess { syncedViaCloud = true }
                    .onFailure { err -> cloudError = err.message }
            }

            if (requireAtLeastOneRemote && !syncedViaLan && !syncedViaCloud) {
                val detail = lanError ?: cloudError ?: (
                    "Aynı Wi-Fi ağında bu koda sahip açık Falcon TV cihazı bulunamadı. " +
                        "Diğer cihazda Falcon TV'yi açık tutup aynı Wi-Fi'ye bağlayın " +
                        "(veya diğer cihazın IP adresini / Bulut URL'sini girin)."
                    )
                if (!silent) _syncStatus.value = SyncStatusState.Error(detail)
                return@withContext Result.failure(IllegalStateException(detail))
            }

            val finalSnapshot = repository.exportSyncSnapshot(localDeviceName, localDeviceType)
            val now = System.currentTimeMillis()
            val stats = "${finalSnapshot.watchProgress.size} izleme, " +
                "${finalSnapshot.favorites.size} favori, " +
                "${finalSnapshot.savedItems.size} kayıtlı"

            val summary = when {
                syncedViaLan && syncedViaCloud ->
                    "Wi-Fi (${syncedPeerNames.joinToString(", ").ifBlank { "Cihaz" }}) + Bulut eşitlendi • $stats"
                syncedViaLan ->
                    "Wi-Fi eşitlendi (${syncedPeerNames.joinToString(", ").ifBlank { "Cihaz" }}) • $stats"
                syncedViaCloud ->
                    "Bulut eşitlendi • $stats"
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

            onDataMerged()

            val outcome = SyncOutcome(
                syncedPeers = syncedPeerNames.size,
                syncedViaCloud = syncedViaCloud,
                syncedViaLan = syncedViaLan,
                favoritesCount = finalSnapshot.favorites.size,
                savedCount = finalSnapshot.savedItems.size,
                watchProgressCount = finalSnapshot.watchProgress.size,
                customSitesCount = finalSnapshot.customSiteProviders.size,
                peerNames = syncedPeerNames.toList(),
                summaryMessage = summary
            )

            if (!silent || syncedViaLan || syncedViaCloud) {
                _syncStatus.value = if (syncedViaLan || syncedViaCloud) {
                    SyncStatusState.Success(
                        summary = summary,
                        syncedAt = now,
                        viaLan = syncedViaLan,
                        viaCloud = syncedViaCloud
                    )
                } else {
                    SyncStatusState.Info(summary)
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
        val stats = "${merged.watchProgress.size} izleme, ${merged.favorites.size} favori, ${merged.savedItems.size} kayıtlı"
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

        return encryptSnapshot(merged, entry.channelId, entry.secretKey)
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
