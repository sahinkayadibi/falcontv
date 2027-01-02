package com.example.falcontv.data.voice

import com.example.falcontv.data.sync.AccountSyncManager
import com.example.falcontv.data.sync.LanSyncTransport
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Katman 3: Opsiyonel LAN "TV'de Aç" Köprüsü.
 *
 * Mevcut `AccountSyncManager` + `LanSyncTransport` keşif ve AES-256-GCM kanal yetkilendirmesini
 * yeniden kullanır. Yetkisiz açık uç nokta açmaz; eşleştirilmiş TV peer'ı `/remote-command`
 * uç noktasına şifreli `VoiceRemoteCommand` iletir.
 */
class VoiceLanBridge(
    private val syncManager: AccountSyncManager
) {
    @Volatile
    private var cachedTvPeer: LanSyncTransport.VoicePeerHealth? = null

    @Volatile
    private var cachedAtMs: Long = 0L

    fun getCachedPeer(): LanSyncTransport.VoicePeerHealth? {
        val peer = cachedTvPeer ?: return null
        if (System.currentTimeMillis() - cachedAtMs > PEER_CACHE_TTL_MS) return null
        return peer
    }

    fun isPairedForLanBridge(): Boolean = syncManager.getActiveVoiceAuthChannel() != null

    /**
     * Aynı Wi-Fi ağındaki ulaşılabilir FalconTV TV eşini keşfeder.
     */
    suspend fun discoverReachableTvPeer(
        forceRefresh: Boolean = false,
        allowSubnetScan: Boolean = true
    ): LanSyncTransport.VoicePeerHealth? = withContext(Dispatchers.IO) {
        if (!forceRefresh) {
            getCachedPeer()?.let { return@withContext it }
        }
        val peers = syncManager.discoverVoiceLanPeers(allowSubnetScan = allowSubnetScan)
        val best = selectBestTvPeer(peers)
        if (best != null) {
            cachedTvPeer = best
            cachedAtMs = System.currentTimeMillis()
        }
        best
    }

    /**
     * Şifreli `VoiceRemoteCommand` paketini aynı ağdaki FalconTV TV cihazına gönderir.
     */
    suspend fun sendCommandToTv(
        command: VoiceRemoteCommand,
        preferredPeer: LanSyncTransport.VoicePeerHealth? = null
    ): Result<Pair<String, LanSyncTransport.VoicePeerHealth>> = withContext(Dispatchers.IO) {
        if (!isPairedForLanBridge()) {
            return@withContext Result.failure(
                IllegalStateException(
                    "TV'ye komut göndermek için önce Ayarlar > Hesap & Senkronizasyon üzerinden TV ile eşleştirin."
                )
            )
        }

        val targetPeer = preferredPeer
            ?: discoverReachableTvPeer(forceRefresh = false, allowSubnetScan = true)
            ?: discoverReachableTvPeer(forceRefresh = true, allowSubnetScan = true)
            ?: return@withContext Result.failure(IllegalStateException(TV_UNREACHABLE_MESSAGE))

        if (!targetPeer.matchesChannel) {
            return@withContext Result.failure(
                IllegalStateException(
                    "Ağda '${targetPeer.deviceName}' bulundu ancak farklı hesap/eşleştirme kanalıyla bağlı."
                )
            )
        }

        if (!targetPeer.voiceRemoteEnabled) {
            return@withContext Result.failure(
                IllegalStateException(
                    "'${targetPeer.deviceName}' üzerinde LAN TV Köprüsü kapalı. TV > Ayarlar > Sesli Asistan üzerinden açın."
                )
            )
        }

        val sendResult = syncManager.sendEncryptedVoiceRemoteCommand(
            host = targetPeer.host,
            port = targetPeer.port,
            command = command
        )

        if (sendResult.isSuccess) {
            cachedTvPeer = targetPeer
            cachedAtMs = System.currentTimeMillis()
            Result.success((sendResult.getOrNull().orEmpty().ifBlank { "Komut ${targetPeer.deviceName} cihazına gönderildi." }) to targetPeer)
        } else {
            // İlk gönderimde önbellekteki IP değişmiş olabilir -> bir kez taze keşif dene
            val freshPeer = discoverReachableTvPeer(forceRefresh = true, allowSubnetScan = true)
            if (freshPeer != null && (freshPeer.host != targetPeer.host || freshPeer.port != targetPeer.port)) {
                val retry = syncManager.sendEncryptedVoiceRemoteCommand(
                    host = freshPeer.host,
                    port = freshPeer.port,
                    command = command
                )
                if (retry.isSuccess) {
                    return@withContext Result.success(
                        (retry.getOrNull().orEmpty().ifBlank { "Komut ${freshPeer.deviceName} cihazına gönderildi." }) to freshPeer
                    )
                }
            }
            val rawErr = sendResult.exceptionOrNull()?.message.orEmpty()
            val finalMsg = if (rawErr.contains("LAN TV Köprüsü kapalı", ignoreCase = true) ||
                rawErr.contains("eşleştirme", ignoreCase = true)
            ) {
                rawErr
            } else {
                TV_UNREACHABLE_MESSAGE
            }
            Result.failure(IllegalStateException(finalMsg))
        }
    }

    private fun selectBestTvPeer(
        peers: List<LanSyncTransport.VoicePeerHealth>
    ): LanSyncTransport.VoicePeerHealth? {
        if (peers.isEmpty()) return null
        return peers.sortedWith(
            compareByDescending<LanSyncTransport.VoicePeerHealth> { it.matchesChannel }
                .thenByDescending { isTvDeviceType(it.deviceType) }
                .thenByDescending { it.voiceRemoteEnabled }
        ).firstOrNull { isTvDeviceType(it.deviceType) } ?: peers.firstOrNull { it.matchesChannel && it.voiceRemoteEnabled }
    }

    companion object {
        const val TV_UNREACHABLE_MESSAGE =
            "TV'ye ulaşılamadı: aynı Wi-Fi ağında ve FalconTV TV açık olduğundan emin olun."

        private const val PEER_CACHE_TTL_MS = 30_000L

        fun isTvDeviceType(deviceType: String): Boolean {
            val lower = deviceType.lowercase()
            return lower.contains("tv") || lower.contains("fire")
        }

        fun toRemoteCommand(
            result: VoiceCommandResult,
            transcript: String
        ): VoiceRemoteCommand? {
            val now = System.currentTimeMillis()
            return when (result) {
                is VoiceCommandResult.OpenChannel -> VoiceRemoteCommand(
                    action = VoiceRemoteCommand.ACTION_OPEN_CHANNEL,
                    channelId = result.channel.id,
                    channelName = result.channel.name,
                    transcript = transcript,
                    timestampMs = now
                )
                is VoiceCommandResult.OpenVod -> VoiceRemoteCommand(
                    action = VoiceRemoteCommand.ACTION_OPEN_VOD,
                    query = result.directItem?.title ?: result.query,
                    transcript = transcript,
                    timestampMs = now
                )
                is VoiceCommandResult.OpenFolder -> VoiceRemoteCommand(
                    action = VoiceRemoteCommand.ACTION_OPEN_FOLDER,
                    folder = result.rawFolderName,
                    transcript = transcript,
                    timestampMs = now
                )
                is VoiceCommandResult.NavigateTab -> VoiceRemoteCommand(
                    action = VoiceRemoteCommand.ACTION_NAVIGATE_TAB,
                    tab = result.tab.name,
                    myListSection = result.myListSection?.name.orEmpty(),
                    transcript = transcript,
                    timestampMs = now
                )
                is VoiceCommandResult.PlayerAction -> VoiceRemoteCommand(
                    action = VoiceRemoteCommand.ACTION_PLAYER_ACTION,
                    playerAction = result.action.name,
                    transcript = transcript,
                    timestampMs = now
                )
                else -> null
            }
        }
    }
}
