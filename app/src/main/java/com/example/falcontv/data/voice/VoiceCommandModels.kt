package com.example.falcontv.data.voice

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.speech.RecognizerIntent
import com.example.falcontv.data.model.BottomNavTab
import com.example.falcontv.data.model.ContentItem
import com.example.falcontv.data.model.LiveTvChannel
import com.example.falcontv.data.model.MyListSection

enum class VoiceTarget {
    LOCAL,
    LAN_TV
}

enum class VoicePlayerAction {
    NEXT_CHANNEL,
    PREVIOUS_CHANNEL,
    MUTE,
    UNMUTE,
    PAUSE,
    RESUME,
    CONTINUE_WATCHING
}

data class VoiceRecommendationCard(
    val id: String,
    val title: String,
    val subtitle: String = "",
    val badge: String = "",
    val channel: LiveTvChannel? = null,
    val contentItem: ContentItem? = null,
    val searchQuery: String? = null,
    val folderRawName: String? = null
)

sealed class VoiceCommandResult {
    data class OpenChannel(
        val channel: LiveTvChannel,
        val displayMessage: String = "${channel.name} açılıyor..."
    ) : VoiceCommandResult()

    data class OpenVod(
        val query: String,
        val directItem: ContentItem? = null,
        val results: List<ContentItem> = emptyList(),
        val displayMessage: String = if (directItem != null) {
            "${directItem.title} açılıyor..."
        } else {
            "\"$query\" aranıyor..."
        }
    ) : VoiceCommandResult()

    data class OpenFolder(
        val rawFolderName: String,
        val displayName: String,
        val displayMessage: String = "$displayName klasörü açılıyor..."
    ) : VoiceCommandResult()

    data class NavigateTab(
        val tab: BottomNavTab,
        val myListSection: MyListSection? = null,
        val displayMessage: String
    ) : VoiceCommandResult()

    data class PlayerAction(
        val action: VoicePlayerAction,
        val displayMessage: String
    ) : VoiceCommandResult()

    data class Recommendations(
        val title: String,
        val reply: String,
        val cards: List<VoiceRecommendationCard>
    ) : VoiceCommandResult()

    data class NoMatch(
        val transcript: String,
        val reason: String = "Komut anlaşılamadı."
    ) : VoiceCommandResult()

    data class Error(
        val message: String
    ) : VoiceCommandResult()
}

enum class VoiceUiStatus {
    IDLE,
    LISTENING,
    LOCAL_MATCH,
    GEMINI_ANALYZING,
    LAN_SENDING,
    SUCCESS,
    NO_MATCH,
    ERROR
}

data class VoiceUiState(
    val isVisible: Boolean = false,
    val status: VoiceUiStatus = VoiceUiStatus.IDLE,
    val statusLabel: String = "",
    val transcript: String = "",
    val selectedTarget: VoiceTarget = VoiceTarget.LOCAL,
    val discoveredTvName: String = "",
    val discoveredTvHost: String = "",
    val replyTitle: String = "",
    val replyMessage: String = "",
    val cards: List<VoiceRecommendationCard> = emptyList(),
    val errorMessage: String? = null
) {
    val isBusy: Boolean
        get() = status == VoiceUiStatus.LISTENING ||
            status == VoiceUiStatus.LOCAL_MATCH ||
            status == VoiceUiStatus.GEMINI_ANALYZING ||
            status == VoiceUiStatus.LAN_SENDING
}

/**
 * Authenticated LAN remote command payload sent over LanSyncTransport (`/remote-command`)
 * inside a `SyncEncryptedEnvelope` (AES-256-GCM).
 */
data class VoiceRemoteCommand(
    val action: String = "",
    val channelId: String = "",
    val channelName: String = "",
    val query: String = "",
    val folder: String = "",
    val tab: String = "",
    val myListSection: String = "",
    val playerAction: String = "",
    val transcript: String = "",
    val timestampMs: Long = System.currentTimeMillis()
) {
    companion object {
        const val ACTION_OPEN_CHANNEL = "OPEN_CHANNEL"
        const val ACTION_OPEN_VOD = "OPEN_VOD"
        const val ACTION_OPEN_FOLDER = "OPEN_FOLDER"
        const val ACTION_NAVIGATE_TAB = "NAVIGATE_TAB"
        const val ACTION_PLAYER_ACTION = "PLAYER_ACTION"
        const val ACTION_TRANSCRIPT = "TRANSCRIPT"
    }
}

data class VoicePlayerControlEvent(
    val nonce: Long,
    val action: VoicePlayerAction
)

/**
 * Safe check for Android system Speech Recognizer availability (`ACTION_RECOGNIZE_SPEECH`).
 * Returns false gracefully on devices without speech recognition services (e.g., stock Fire OS)
 * without throwing exceptions or requesting `RECORD_AUDIO`.
 */
fun isSpeechRecognizerAvailable(context: Context): Boolean {
    return runCatching {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
        val pm = context.packageManager ?: return@runCatching false
        val activities = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0L))
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(intent, 0)
        }
        activities.isNotEmpty()
    }.getOrDefault(false)
}
