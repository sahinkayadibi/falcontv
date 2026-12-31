package com.example.falcontv.ui.player

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.util.Log
import android.view.KeyEvent as AndroidKeyEvent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.text.Cue
import com.example.falcontv.data.model.PlaybackSettings
import com.example.falcontv.data.model.SubtitleEdgeStyle
import com.example.falcontv.data.model.SubtitleFontFamily
import com.example.falcontv.data.model.SubtitlePosition
import com.example.falcontv.ui.screens.tvFocusHighlight
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.nio.ByteBuffer
import java.nio.charset.Charset
import java.nio.charset.CodingErrorAction
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.roundToLong

data class TimedSubtitleCue(
    val startMs: Long,
    val endMs: Long,
    val text: String
)

data class SubtitleVerticalPreset(
    val labelTr: String,
    val fraction: Float,
    val mappedPosition: SubtitlePosition
)

/**
 * Thread-safe in-memory LRU cache for recently downloaded external SRT/VTT subtitle bytes
 * so instant delay adjustments never re-download the file or stall playback.
 */
object SubtitleRawContentCache {
    const val MAX_BYTES_PER_ENTRY = 2 * 1024 * 1024
    private const val MAX_ENTRIES = 8

    private val cache = object : LinkedHashMap<String, ByteArray>(MAX_ENTRIES + 1, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, ByteArray>?): Boolean {
            return size > MAX_ENTRIES
        }
    }

    fun put(uriKey: String, bytes: ByteArray) {
        if (uriKey.isBlank() || bytes.isEmpty() || bytes.size > MAX_BYTES_PER_ENTRY) return
        synchronized(cache) {
            cache[uriKey] = bytes
        }
    }

    fun get(uriKey: String): ByteArray? {
        if (uriKey.isBlank()) return null
        synchronized(cache) {
            return cache[uriKey]
        }
    }
}

/**
 * Helper for subtitle always-on preference resolution, SRT/VTT parsing & timestamp shifting,
 * vertical padding persistence, and formatting.
 */
object SubtitleControlsHelper {
    const val PREFS_NAME = "falcontv_prefs"
    const val KEY_SUBTITLE_BOTTOM_PADDING_FRACTION = "subtitle_bottom_padding_fraction"
    const val KEY_SUBTITLES_ALWAYS_ON_FALLBACK = "subtitles_always_on"
    const val EXTERNAL_SUBTITLE_TRACK_ID_PREFIX = "falcon_ext_sub_"

    const val MIN_DELAY_MS = -10_000L
    const val MAX_DELAY_MS = 10_000L
    const val DELAY_STEP_MS = 250L

    const val MIN_BOTTOM_PADDING_FRACTION = 0.00f
    const val MAX_BOTTOM_PADDING_FRACTION = 0.35f
    const val BOTTOM_PADDING_STEP = 0.02f

    val VERTICAL_PRESETS: List<SubtitleVerticalPreset> = listOf(
        SubtitleVerticalPreset("Alt", 0.05f, SubtitlePosition.BOTTOM),
        SubtitleVerticalPreset("Orta-Alt", 0.14f, SubtitlePosition.MIDDLE_BOTTOM),
        SubtitleVerticalPreset("Yukarı", 0.26f, SubtitlePosition.HIGH)
    )

    private val TIMING_LINE_REGEX = Regex(
        """^\s*((?:\d{1,2}:)?\d{2}:\d{2}[.,]\d{1,3})\s*-->\s*((?:\d{1,2}:)?\d{2}:\d{2}[.,]\d{1,3})(.*)$"""
    )
    private val HTML_OR_VTT_TAG_REGEX = Regex("""<[^>]+>""")
    private val ASS_OVERRIDE_TAG_REGEX = Regex("""\{\\[^}]*\}""")

    fun clampDelayMs(delayMs: Long): Long {
        val snapped = (delayMs.toDouble() / DELAY_STEP_MS).roundToLong() * DELAY_STEP_MS
        return snapped.coerceIn(MIN_DELAY_MS, MAX_DELAY_MS)
    }

    fun clampBottomPaddingFraction(fraction: Float): Float {
        if (fraction.isNaN() || fraction.isInfinite()) return SubtitlePosition.MIDDLE_BOTTOM.paddingFraction
        val roundedPercent = (fraction * 100f).roundToInt().coerceIn(0, 35)
        return (roundedPercent / 100f).coerceIn(MIN_BOTTOM_PADDING_FRACTION, MAX_BOTTOM_PADDING_FRACTION)
    }

    fun loadSubtitleBottomPaddingFraction(context: Context, fallback: Float): Float {
        return runCatching {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            if (prefs.contains(KEY_SUBTITLE_BOTTOM_PADDING_FRACTION)) {
                clampBottomPaddingFraction(prefs.getFloat(KEY_SUBTITLE_BOTTOM_PADDING_FRACTION, fallback))
            } else {
                clampBottomPaddingFraction(fallback)
            }
        }.getOrElse { clampBottomPaddingFraction(fallback) }
    }

    fun saveSubtitleBottomPaddingFraction(context: Context, fraction: Float) {
        val clamped = clampBottomPaddingFraction(fraction)
        runCatching {
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putFloat(KEY_SUBTITLE_BOTTOM_PADDING_FRACTION, clamped)
                .apply()
        }
    }

    fun nearestSubtitlePosition(fraction: Float): SubtitlePosition {
        val clamped = clampBottomPaddingFraction(fraction)
        return SubtitlePosition.entries.minByOrNull { abs(it.paddingFraction - clamped) }
            ?: SubtitlePosition.MIDDLE_BOTTOM
    }

    fun isSubtitlesAlwaysOn(context: Context, playbackSettings: PlaybackSettings): Boolean {
        if (playbackSettings.subtitlesAlwaysOn) return true
        return runCatching {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            if (prefs.contains(KEY_SUBTITLES_ALWAYS_ON_FALLBACK)) {
                prefs.getBoolean(KEY_SUBTITLES_ALWAYS_ON_FALLBACK, false)
            } else {
                false
            }
        }.getOrDefault(false)
    }

    fun formatDelaySeconds(delayMs: Long): String {
        val clamped = clampDelayMs(delayMs)
        val seconds = clamped / 1000.0
        return when {
            clamped > 0L -> String.format(Locale.US, "+%.2f sn", seconds)
            clamped < 0L -> String.format(Locale.US, "%.2f sn", seconds)
            else -> "0.00 sn"
        }
    }

    fun formatPositionPercent(fraction: Float): String {
        val pct = (clampBottomPaddingFraction(fraction) * 100f).roundToInt()
        return "%$pct"
    }

    fun formatPositionSummary(fraction: Float): String {
        val clamped = clampBottomPaddingFraction(fraction)
        val pct = (clamped * 100f).roundToInt()
        val label = when {
            pct <= 9 -> "Alt"
            pct <= 19 -> "Orta-Alt"
            else -> "Yukarı"
        }
        return "%$pct • $label"
    }

    fun decodeSubtitleBytes(bytes: ByteArray): String {
        if (bytes.isEmpty()) return ""
        val hasUtf8Bom = bytes.size >= 3 &&
            bytes[0] == 0xEF.toByte() &&
            bytes[1] == 0xBB.toByte() &&
            bytes[2] == 0xBF.toByte()
        val payload = if (hasUtf8Bom) bytes.copyOfRange(3, bytes.size) else bytes
        return try {
            val decoder = Charsets.UTF_8.newDecoder()
                .onMalformedInput(CodingErrorAction.REPORT)
                .onUnmappableCharacter(CodingErrorAction.REPORT)
            decoder.decode(ByteBuffer.wrap(payload)).toString()
        } catch (_: Exception) {
            try {
                String(payload, Charset.forName("windows-1254"))
            } catch (_: Exception) {
                String(payload, Charsets.ISO_8859_1)
            }
        }
    }

    fun parseTimestampToMs(raw: String): Long? {
        val cleaned = raw.trim().replace(',', '.')
        val parts = cleaned.split(':')
        if (parts.size !in 2..3) return null
        return try {
            val hours: Long
            val minutes: Long
            val secPart: String
            if (parts.size == 3) {
                hours = parts[0].toLong()
                minutes = parts[1].toLong()
                secPart = parts[2]
            } else {
                hours = 0L
                minutes = parts[0].toLong()
                secPart = parts[1]
            }
            val secDot = secPart.split('.')
            val seconds = secDot[0].toLong()
            val millisRaw = secDot.getOrNull(1).orEmpty().take(3).padEnd(3, '0')
            val millis = if (millisRaw.isBlank()) 0L else millisRaw.toLong()
            ((hours * 3600L) + (minutes * 60L) + seconds) * 1000L + millis
        } catch (_: Exception) {
            null
        }
    }

    fun formatMsToTimestamp(ms: Long, useComma: Boolean): String {
        val safe = ms.coerceAtLeast(0L)
        val hours = safe / 3_600_000L
        val minutes = (safe % 3_600_000L) / 60_000L
        val seconds = (safe % 60_000L) / 1_000L
        val millis = safe % 1_000L
        val sep = if (useComma) ',' else '.'
        return String.format(Locale.US, "%02d:%02d:%02d%c%03d", hours, minutes, seconds, sep, millis)
    }

    /**
     * Parses SRT or WebVTT text into sorted [TimedSubtitleCue] items.
     */
    fun parseSrtOrVttCues(rawText: String): List<TimedSubtitleCue> {
        if (rawText.isBlank()) return emptyList()
        val normalized = rawText
            .removePrefix("\uFEFF")
            .replace("\r\n", "\n")
            .replace('\r', '\n')
        val lines = normalized.split('\n')
        val cues = ArrayList<TimedSubtitleCue>(128)

        var idx = 0
        while (idx < lines.size) {
            val line = lines[idx].trim()
            if (line.isEmpty() ||
                line.startsWith("WEBVTT", ignoreCase = true) ||
                line.startsWith("NOTE", ignoreCase = true) ||
                line.startsWith("STYLE", ignoreCase = true) ||
                line.startsWith("REGION", ignoreCase = true)
            ) {
                if (line.startsWith("NOTE", ignoreCase = true) ||
                    line.startsWith("STYLE", ignoreCase = true) ||
                    line.startsWith("REGION", ignoreCase = true)
                ) {
                    idx++
                    while (idx < lines.size && lines[idx].isNotBlank()) idx++
                }
                idx++
                continue
            }

            val timingMatch = TIMING_LINE_REGEX.matchEntire(line)
            if (timingMatch == null) {
                idx++
                continue
            }

            val startMs = parseTimestampToMs(timingMatch.groupValues[1])
            val endMs = parseTimestampToMs(timingMatch.groupValues[2])
            idx++
            val textLines = mutableListOf<String>()
            while (idx < lines.size && lines[idx].isNotBlank()) {
                val cleanedLine = cleanCueText(lines[idx])
                if (cleanedLine.isNotEmpty()) {
                    textLines.add(cleanedLine)
                }
                idx++
            }
            if (startMs != null && endMs != null && endMs > startMs && textLines.isNotEmpty()) {
                cues.add(
                    TimedSubtitleCue(
                        startMs = startMs,
                        endMs = endMs,
                        text = textLines.joinToString("\n")
                    )
                )
            }
        }
        cues.sortBy { it.startMs }
        return cues
    }

    /**
     * Produces a shifted SRT/VTT payload with all cue timestamps shifted by [offsetMs].
     */
    fun shiftSrtOrVttContent(rawText: String, offsetMs: Long): String {
        if (rawText.isBlank() || offsetMs == 0L) return rawText
        val normalized = rawText
            .removePrefix("\uFEFF")
            .replace("\r\n", "\n")
            .replace('\r', '\n')
        val isVtt = normalized.trimStart().startsWith("WEBVTT", ignoreCase = true)
        val lines = normalized.split('\n')
        val out = StringBuilder(normalized.length + 64)
        var i = 0
        while (i < lines.size) {
            val line = lines[i]
            val match = TIMING_LINE_REGEX.matchEntire(line)
            if (match != null) {
                val startMs = parseTimestampToMs(match.groupValues[1])
                val endMs = parseTimestampToMs(match.groupValues[2])
                val trailing = match.groupValues[3]
                if (startMs != null && endMs != null) {
                    val newEnd = endMs + offsetMs
                    val newStart = (startMs + offsetMs).coerceAtLeast(0L)
                    if (newEnd <= newStart) {
                        // Skip cue shifted entirely before t=0
                        i++
                        while (i < lines.size && lines[i].isNotBlank()) i++
                        i++
                        continue
                    }
                    val useComma = !isVtt && match.groupValues[1].contains(',')
                    out.append(formatMsToTimestamp(newStart, useComma))
                        .append(" --> ")
                        .append(formatMsToTimestamp(newEnd, useComma))
                        .append(trailing)
                        .append('\n')
                    i++
                    continue
                }
            }
            out.append(line).append('\n')
            i++
        }
        return out.toString()
    }

    private fun cleanCueText(rawLine: String): String {
        return rawLine
            .replace(ASS_OVERRIDE_TAG_REGEX, "")
            .replace(HTML_OR_VTT_TAG_REGEX, "")
            .replace("&nbsp;", " ")
            .replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&apos;", "'")
            .trim()
    }

    /**
     * Finds active external cue texts for [playbackPosMs] with [delayMs] applied.
     * Positive delay shows cues later (lookup earlier in original timeline);
     * negative delay shows cues earlier (lookup later in original timeline).
     */
    fun findActiveExternalCues(
        cues: List<TimedSubtitleCue>,
        playbackPosMs: Long,
        delayMs: Long
    ): List<String> {
        if (cues.isEmpty()) return emptyList()
        val lookupMs = playbackPosMs - delayMs
        if (lookupMs < 0L) return emptyList()

        // Binary search to locate the first cue whose startMs > lookupMs, then scan nearby window.
        var low = 0
        var high = cues.size - 1
        var firstAfter = cues.size
        while (low <= high) {
            val mid = (low + high) ushr 1
            if (cues[mid].startMs > lookupMs) {
                firstAfter = mid
                high = mid - 1
            } else {
                low = mid + 1
            }
        }
        if (firstAfter == 0) return emptyList()

        val active = ArrayList<String>(2)
        val scanStart = (firstAfter - 12).coerceAtLeast(0)
        for (i in scanStart until firstAfter) {
            val cue = cues[i]
            if (lookupMs >= cue.startMs && lookupMs < cue.endMs) {
                active.add(cue.text)
            }
        }
        return active
    }

    suspend fun loadExternalSubtitleCues(
        context: Context,
        subtitleUrl: String,
        headers: Map<String, String>,
        userAgent: String,
        httpClient: OkHttpClient
    ): List<TimedSubtitleCue> = withContext(Dispatchers.IO) {
        if (subtitleUrl.isBlank()) return@withContext emptyList()
        try {
            val cachedBytes = SubtitleRawContentCache.get(subtitleUrl)
            val bytes = cachedBytes ?: fetchSubtitleBytes(
                context = context,
                subtitleUrl = subtitleUrl,
                headers = headers,
                userAgent = userAgent,
                httpClient = httpClient
            )?.also { fetched ->
                SubtitleRawContentCache.put(subtitleUrl, fetched)
            } ?: return@withContext emptyList()

            val decoded = decodeSubtitleBytes(bytes)
            parseSrtOrVttCues(decoded)
        } catch (e: Exception) {
            Log.w("FalconTV", "Failed to load external subtitle cues for sync ($subtitleUrl): ${e.message}")
            emptyList()
        }
    }

    private fun fetchSubtitleBytes(
        context: Context,
        subtitleUrl: String,
        headers: Map<String, String>,
        userAgent: String,
        httpClient: OkHttpClient
    ): ByteArray? {
        val trimmed = subtitleUrl.trim()
        return when {
            trimmed.startsWith("file://", ignoreCase = true) -> {
                val path = Uri.parse(trimmed).path ?: return null
                val file = File(path)
                if (file.isFile && file.length() in 1L..SubtitleRawContentCache.MAX_BYTES_PER_ENTRY) {
                    file.readBytes()
                } else {
                    null
                }
            }
            trimmed.startsWith("/") -> {
                val file = File(trimmed)
                if (file.isFile && file.length() in 1L..SubtitleRawContentCache.MAX_BYTES_PER_ENTRY) {
                    file.readBytes()
                } else {
                    null
                }
            }
            trimmed.startsWith("content://", ignoreCase = true) -> {
                context.contentResolver.openInputStream(Uri.parse(trimmed))?.use { input ->
                    input.readBytes().takeIf { it.size <= SubtitleRawContentCache.MAX_BYTES_PER_ENTRY }
                }
            }
            trimmed.startsWith("http://", ignoreCase = true) ||
                trimmed.startsWith("https://", ignoreCase = true) -> {
                val reqBuilder = Request.Builder()
                    .url(trimmed)
                    .header("User-Agent", userAgent)
                headers.forEach { (k, v) ->
                    if (!k.equals("User-Agent", ignoreCase = true) && v.isNotBlank()) {
                        reqBuilder.header(k, v)
                    }
                }
                httpClient.newCall(reqBuilder.build()).execute().use { resp ->
                    if (!resp.isSuccessful) return null
                    val bodyBytes = resp.body?.bytes() ?: return null
                    bodyBytes.takeIf { it.size <= SubtitleRawContentCache.MAX_BYTES_PER_ENTRY }
                }
            }
            else -> null
        }
    }
}

/**
 * Playback-position synchronized cue delay buffer for embedded/stream ExoPlayer subtitles.
 * - Positive delay (> 0 ms): delays emitted cues until `playbackPosMs >= emittedAtPosMs + delayMs`,
 *   naturally pausing with playback and scaling with playback speed.
 * - Negative delay (< 0 ms): serves previously observed cues from a rolling cue history buffer
 *   when replaying/seeking back over scenes, and safely falls back to live cues for unseen future timestamps.
 */
class EmbeddedCueDelayBuffer {
    private data class QueuedCueEvent(
        val emittedAtPosMs: Long,
        val cues: List<Cue>
    )

    private data class HistoryCueEntry(
        val startPosMs: Long,
        var endPosMs: Long,
        val cues: List<Cue>
    )

    private val pendingQueue = ArrayDeque<QueuedCueEvent>()
    private val historyBuffer = ArrayDeque<HistoryCueEntry>()
    private var liveCues: List<Cue> = emptyList()
    private var displayedPositiveCues: List<Cue> = emptyList()
    private var lastObservedResolvePosMs: Long = -1L

    fun onRawCues(playbackPosMs: Long, cues: List<Cue>) {
        val safePos = playbackPosMs.coerceAtLeast(0L)
        liveCues = cues

        // Close previous open history entry if needed
        val lastHistory = historyBuffer.lastOrNull()
        if (lastHistory != null && lastHistory.endPosMs == Long.MAX_VALUE && safePos >= lastHistory.startPosMs) {
            lastHistory.endPosMs = safePos
        }

        if (cues.isNotEmpty()) {
            historyBuffer.addLast(
                HistoryCueEntry(
                    startPosMs = safePos,
                    endPosMs = Long.MAX_VALUE,
                    cues = cues
                )
            )
            while (historyBuffer.size > MAX_HISTORY_ENTRIES) {
                historyBuffer.removeFirst()
            }
        }

        pendingQueue.addLast(QueuedCueEvent(emittedAtPosMs = safePos, cues = cues))
        while (pendingQueue.size > MAX_PENDING_ENTRIES) {
            pendingQueue.removeFirst()
        }
    }

    fun onSeek() {
        pendingQueue.clear()
        displayedPositiveCues = emptyList()
        liveCues = emptyList()
        lastObservedResolvePosMs = -1L
    }

    fun resetAll() {
        pendingQueue.clear()
        historyBuffer.clear()
        displayedPositiveCues = emptyList()
        liveCues = emptyList()
        lastObservedResolvePosMs = -1L
    }

    fun resolveCuesForPosition(playbackPosMs: Long, delayMs: Long): List<Cue> {
        val safePos = playbackPosMs.coerceAtLeast(0L)
        if (lastObservedResolvePosMs >= 0L && abs(safePos - lastObservedResolvePosMs) > SEEK_JUMP_THRESHOLD_MS) {
            pendingQueue.clear()
            displayedPositiveCues = emptyList()
        }
        lastObservedResolvePosMs = safePos

        return when {
            delayMs == 0L -> liveCues
            delayMs > 0L -> {
                while (pendingQueue.isNotEmpty()) {
                    val head = pendingQueue.first()
                    if (head.emittedAtPosMs + delayMs <= safePos) {
                        pendingQueue.removeFirst()
                        displayedPositiveCues = head.cues
                    } else {
                        break
                    }
                }
                displayedPositiveCues
            }
            else -> {
                val lookupPosMs = safePos - delayMs // delayMs < 0 => lookup ahead in history
                val matched = historyBuffer.lastOrNull { entry ->
                    val effectiveEnd = if (entry.endPosMs == Long.MAX_VALUE) {
                        entry.startPosMs + DEFAULT_HISTORY_CUE_DURATION_MS
                    } else {
                        entry.endPosMs
                    }
                    lookupPosMs >= entry.startPosMs && lookupPosMs < effectiveEnd
                }
                matched?.cues ?: liveCues
            }
        }
    }

    companion object {
        private const val MAX_HISTORY_ENTRIES = 400
        private const val MAX_PENDING_ENTRIES = 160
        private const val SEEK_JUMP_THRESHOLD_MS = 2_000L
        private const val DEFAULT_HISTORY_CUE_DURATION_MS = 5_000L
    }
}

/**
 * Custom Compose subtitle overlay rendered when time-shifted subtitles (external SRT/VTT or
 * embedded delayed cue stream) are active. Mirrors [PlaybackSettings] styling and vertical position.
 */
@Composable
fun DelayedSubtitleOverlay(
    textLines: List<String>,
    embeddedCues: List<Cue>,
    playbackSettings: PlaybackSettings,
    bottomPaddingFraction: Float,
    modifier: Modifier = Modifier
) {
    val normalized = remember(playbackSettings) { playbackSettings.normalized() }
    val safePaddingFraction = SubtitleControlsHelper.clampBottomPaddingFraction(bottomPaddingFraction)

    val combinedText = remember(textLines, embeddedCues) {
        if (textLines.isNotEmpty()) {
            textLines.joinToString("\n")
        } else {
            embeddedCues
                .mapNotNull { it.text?.toString()?.trim()?.takeIf(String::isNotEmpty) }
                .joinToString("\n")
        }
    }
    val bitmapCue: Bitmap? = remember(textLines, embeddedCues) {
        if (textLines.isNotEmpty()) null else embeddedCues.firstOrNull { it.bitmap != null }?.bitmap
    }

    if (combinedText.isBlank() && bitmapCue == null) return

    val fontFamily = when (normalized.subtitleFontFamily) {
        SubtitleFontFamily.DEFAULT -> FontFamily.Default
        SubtitleFontFamily.SANS_SERIF -> FontFamily.SansSerif
        SubtitleFontFamily.SERIF -> FontFamily.Serif
        SubtitleFontFamily.MONOSPACE -> FontFamily.Monospace
    }
    val fontWeight = if (normalized.subtitleBold) FontWeight.Bold else FontWeight.Medium
    val textColor = Color(normalized.subtitleTextColorHex)
    val bgColor = Color(normalized.subtitleBackgroundStyle.argbColor)
    val textShadow = when (normalized.subtitleEdgeStyle) {
        SubtitleEdgeStyle.DROP_SHADOW -> Shadow(
            color = Color.Black.copy(alpha = 0.92f),
            offset = Offset(2f, 2f),
            blurRadius = 4f
        )
        SubtitleEdgeStyle.OUTLINE -> Shadow(
            color = Color.Black,
            offset = Offset(0f, 0f),
            blurRadius = 6f
        )
        SubtitleEdgeStyle.RAISED -> Shadow(
            color = Color.Black.copy(alpha = 0.85f),
            offset = Offset(1.5f, 2.5f),
            blurRadius = 2f
        )
        SubtitleEdgeStyle.NONE -> null
    }

    BoxWithConstraints(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.BottomCenter
    ) {
        val density = LocalDensity.current
        val bottomPadDp = maxHeight * safePaddingFraction
        val computedFontSp = with(density) {
            (maxHeight.toPx() * 0.0533f * normalized.subtitleTextSizeScale)
                .toSp()
                .value
                .coerceIn(13f, 44f)
                .sp
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    start = 28.dp,
                    end = 28.dp,
                    bottom = bottomPadDp.coerceAtLeast(4.dp)
                ),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (bitmapCue != null) {
                Image(
                    bitmap = bitmapCue.asImageBitmap(),
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxWidth(0.82f)
                )
            }
            if (combinedText.isNotBlank()) {
                Text(
                    text = combinedText,
                    style = TextStyle(
                        color = textColor,
                        fontSize = computedFontSp,
                        lineHeight = computedFontSp * 1.25f,
                        fontFamily = fontFamily,
                        fontWeight = fontWeight,
                        textAlign = TextAlign.Center,
                        shadow = textShadow
                    ),
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(bgColor)
                        .padding(horizontal = 12.dp, vertical = 5.dp)
                )
            }
        }
    }
}

/**
 * D-Pad & Touch friendly subtitle synchronization (delay) and vertical position control cards
 * rendered inside the VideoPlayer CC modal.
 */
@Composable
fun SubtitleSyncAndPositionControls(
    delayMs: Long,
    onDelayChanged: (Long) -> Unit,
    bottomPaddingFraction: Float,
    onBottomPaddingFractionChanged: (Float) -> Unit,
    isExternalSubtitleActive: Boolean,
    areSubtitlesOff: Boolean,
    isTv: Boolean
) {
    val clampedDelayMs = SubtitleControlsHelper.clampDelayMs(delayMs)
    val clampedPadding = SubtitleControlsHelper.clampBottomPaddingFraction(bottomPaddingFraction)
    val cardShape = RoundedCornerShape(if (isTv) 14.dp else 11.dp)

    // --- 1) Altyazı Zaman Gecikmesi ---
    Surface(
        shape = cardShape,
        color = Color.White.copy(alpha = 0.06f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = if (isTv) 12.dp else 10.dp, vertical = if (isTv) 10.dp else 8.dp),
            verticalArrangement = Arrangement.spacedBy(if (isTv) 8.dp else 6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Schedule,
                    contentDescription = "Altyazı Zaman Gecikmesi",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(if (isTv) 19.dp else 17.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Altyazı Zaman Gecikmesi",
                    color = Color.White,
                    fontSize = if (isTv) 13.5.sp else 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (clampedDelayMs != 0L) {
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)
                    } else {
                        Color.White.copy(alpha = 0.10f)
                    }
                ) {
                    Text(
                        text = SubtitleControlsHelper.formatDelaySeconds(clampedDelayMs),
                        color = if (clampedDelayMs != 0L) Color.White else Color.White.copy(alpha = 0.82f),
                        fontSize = if (isTv) 12.5.sp else 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SubtitleActionPillButton(
                    label = "-0.25 sn",
                    icon = Icons.Default.Remove,
                    enabled = clampedDelayMs > SubtitleControlsHelper.MIN_DELAY_MS,
                    highlighted = false,
                    isTv = isTv,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        onDelayChanged(
                            SubtitleControlsHelper.clampDelayMs(clampedDelayMs - SubtitleControlsHelper.DELAY_STEP_MS)
                        )
                    }
                )
                SubtitleActionPillButton(
                    label = "Sıfırla",
                    icon = Icons.Default.Refresh,
                    enabled = clampedDelayMs != 0L,
                    highlighted = clampedDelayMs != 0L,
                    isTv = isTv,
                    modifier = Modifier.weight(0.95f),
                    onClick = { onDelayChanged(0L) }
                )
                SubtitleActionPillButton(
                    label = "+0.25 sn",
                    icon = Icons.Default.Add,
                    enabled = clampedDelayMs < SubtitleControlsHelper.MAX_DELAY_MS,
                    highlighted = false,
                    isTv = isTv,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        onDelayChanged(
                            SubtitleControlsHelper.clampDelayMs(clampedDelayMs + SubtitleControlsHelper.DELAY_STEP_MS)
                        )
                    }
                )
            }

            DpadFocusableStepSlider(
                value = clampedDelayMs / 1000f,
                valueRange = (SubtitleControlsHelper.MIN_DELAY_MS / 1000f)..(SubtitleControlsHelper.MAX_DELAY_MS / 1000f),
                onStepLeft = {
                    onDelayChanged(
                        SubtitleControlsHelper.clampDelayMs(clampedDelayMs - SubtitleControlsHelper.DELAY_STEP_MS)
                    )
                },
                onStepRight = {
                    onDelayChanged(
                        SubtitleControlsHelper.clampDelayMs(clampedDelayMs + SubtitleControlsHelper.DELAY_STEP_MS)
                    )
                },
                onValueChange = { rawSec ->
                    val snappedMs = SubtitleControlsHelper.clampDelayMs((rawSec * 1000f).roundToLong())
                    if (snappedMs != clampedDelayMs) {
                        onDelayChanged(snappedMs)
                    }
                },
                minLabel = "-10 sn",
                maxLabel = "+10 sn",
                isTv = isTv
            )

            if (clampedDelayMs != 0L) {
                val hintText = when {
                    areSubtitlesOff -> "Gecikme, altyazı açıldığında uygulanır."
                    isExternalSubtitleActive -> "Harici SRT/VTT zaman damgaları anlık kaydırılıyor."
                    clampedDelayMs > 0L -> "Gömülü altyazı zamanlayıcı tamponu ile geciktiriliyor."
                    else -> "Gömülü altyazıda erken gösterim önbellekteki sahnelerde uygulanır."
                }
                Text(
                    text = hintText,
                    color = Color.White.copy(alpha = 0.66f),
                    fontSize = 11.sp,
                    lineHeight = 14.sp
                )
            }
        }
    }

    // --- 2) Altyazı Konumu (Dikey Yükseklik) ---
    Surface(
        shape = cardShape,
        color = Color.White.copy(alpha = 0.06f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = if (isTv) 12.dp else 10.dp, vertical = if (isTv) 10.dp else 8.dp),
            verticalArrangement = Arrangement.spacedBy(if (isTv) 8.dp else 6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.SwapVert,
                    contentDescription = "Altyazı Konumu",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(if (isTv) 19.dp else 17.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Altyazı Konumu",
                    color = Color.White,
                    fontSize = if (isTv) 13.5.sp else 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.24f)
                ) {
                    Text(
                        text = SubtitleControlsHelper.formatPositionSummary(clampedPadding),
                        color = Color.White,
                        fontSize = if (isTv) 12.sp else 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            // Preset chips: Alt / Orta-Alt / Yukarı
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                SubtitleControlsHelper.VERTICAL_PRESETS.forEach { preset ->
                    val isSelected = abs(clampedPadding - preset.fraction) <= 0.025f
                    SubtitlePresetChip(
                        label = preset.labelTr,
                        selected = isSelected,
                        isTv = isTv,
                        modifier = Modifier.weight(1f),
                        onClick = { onBottomPaddingFractionChanged(preset.fraction) }
                    )
                }
            }

            // Fine step buttons: Aşağı / %XX / Yukarı
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SubtitleActionPillButton(
                    label = "Aşağı",
                    icon = Icons.Default.ArrowDownward,
                    enabled = clampedPadding > SubtitleControlsHelper.MIN_BOTTOM_PADDING_FRACTION + 0.001f,
                    highlighted = false,
                    isTv = isTv,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        onBottomPaddingFractionChanged(
                            SubtitleControlsHelper.clampBottomPaddingFraction(
                                clampedPadding - SubtitleControlsHelper.BOTTOM_PADDING_STEP
                            )
                        )
                    }
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color.White.copy(alpha = 0.08f))
                        .padding(horizontal = 10.dp, vertical = if (isTv) 8.dp else 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = SubtitleControlsHelper.formatPositionPercent(clampedPadding),
                        color = Color.White,
                        fontSize = if (isTv) 13.sp else 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                SubtitleActionPillButton(
                    label = "Yukarı",
                    icon = Icons.Default.ArrowUpward,
                    enabled = clampedPadding < SubtitleControlsHelper.MAX_BOTTOM_PADDING_FRACTION - 0.001f,
                    highlighted = false,
                    isTv = isTv,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        onBottomPaddingFractionChanged(
                            SubtitleControlsHelper.clampBottomPaddingFraction(
                                clampedPadding + SubtitleControlsHelper.BOTTOM_PADDING_STEP
                            )
                        )
                    }
                )
            }

            DpadFocusableStepSlider(
                value = clampedPadding,
                valueRange = SubtitleControlsHelper.MIN_BOTTOM_PADDING_FRACTION..SubtitleControlsHelper.MAX_BOTTOM_PADDING_FRACTION,
                onStepLeft = {
                    onBottomPaddingFractionChanged(
                        SubtitleControlsHelper.clampBottomPaddingFraction(
                            clampedPadding - SubtitleControlsHelper.BOTTOM_PADDING_STEP
                        )
                    )
                },
                onStepRight = {
                    onBottomPaddingFractionChanged(
                        SubtitleControlsHelper.clampBottomPaddingFraction(
                            clampedPadding + SubtitleControlsHelper.BOTTOM_PADDING_STEP
                        )
                    )
                },
                onValueChange = { rawFrac ->
                    val next = SubtitleControlsHelper.clampBottomPaddingFraction(rawFrac)
                    if (abs(next - clampedPadding) >= 0.009f) {
                        onBottomPaddingFractionChanged(next)
                    }
                },
                minLabel = "%0",
                maxLabel = "%35",
                isTv = isTv
            )
        }
    }
}

@Composable
private fun SubtitleActionPillButton(
    label: String,
    icon: ImageVector,
    enabled: Boolean,
    highlighted: Boolean,
    isTv: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    var isFocused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(10.dp)
    val bgColor = when {
        isFocused -> MaterialTheme.colorScheme.primary.copy(alpha = 0.34f)
        highlighted -> MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
        else -> Color.White.copy(alpha = 0.09f)
    }
    val borderColor = when {
        isFocused -> MaterialTheme.colorScheme.primary
        highlighted -> MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
        else -> Color.White.copy(alpha = 0.16f)
    }
    val contentAlpha = if (enabled) 1f else 0.38f

    Surface(
        shape = shape,
        color = bgColor,
        border = BorderStroke(if (isFocused) 2.dp else 1.dp, borderColor),
        modifier = modifier
            .onFocusChanged { isFocused = it.isFocused }
            .clip(shape)
            .tvFocusHighlight(
                shape = shape,
                borderWidth = 2.dp,
                scaleOnFocus = 1.04f,
                focusedBackgroundColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.32f)
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                enabled = enabled,
                onClick = onClick
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = if (isTv) 8.dp else 6.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = Color.White.copy(alpha = contentAlpha),
                modifier = Modifier.size(if (isTv) 15.dp else 14.dp)
            )
            Spacer(modifier = Modifier.width(3.dp))
            Text(
                text = label,
                color = Color.White.copy(alpha = contentAlpha),
                fontSize = if (isTv) 11.5.sp else 11.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SubtitlePresetChip(
    label: String,
    selected: Boolean,
    isTv: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    var isFocused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(10.dp)
    val bgColor = when {
        isFocused -> MaterialTheme.colorScheme.primary.copy(alpha = 0.36f)
        selected -> MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
        else -> Color.White.copy(alpha = 0.08f)
    }
    val borderColor = when {
        isFocused -> Color.White
        selected -> MaterialTheme.colorScheme.primary
        else -> Color.White.copy(alpha = 0.16f)
    }

    Surface(
        shape = shape,
        color = bgColor,
        border = BorderStroke(if (isFocused || selected) 1.5.dp else 1.dp, borderColor),
        modifier = modifier
            .onFocusChanged { isFocused = it.isFocused }
            .clip(shape)
            .tvFocusHighlight(
                shape = shape,
                borderWidth = 2.dp,
                scaleOnFocus = 1.04f,
                focusedBackgroundColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.34f)
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = if (isTv) 7.dp else 6.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                color = if (selected || isFocused) Color.White else Color.White.copy(alpha = 0.80f),
                fontSize = if (isTv) 12.sp else 11.5.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun DpadFocusableStepSlider(
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onStepLeft: () -> Unit,
    onStepRight: () -> Unit,
    onValueChange: (Float) -> Unit,
    minLabel: String,
    maxLabel: String,
    isTv: Boolean
) {
    var isFocused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(10.dp)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .onFocusChanged { isFocused = it.hasFocus }
            .onPreviewKeyEvent { keyEvent ->
                if (keyEvent.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                val nativeCode = keyEvent.nativeKeyEvent.keyCode
                when {
                    keyEvent.key == Key.DirectionLeft || nativeCode == AndroidKeyEvent.KEYCODE_DPAD_LEFT -> {
                        onStepLeft()
                        true
                    }
                    keyEvent.key == Key.DirectionRight || nativeCode == AndroidKeyEvent.KEYCODE_DPAD_RIGHT -> {
                        onStepRight()
                        true
                    }
                    else -> false
                }
            }
            .then(
                if (isFocused) {
                    Modifier
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.18f), shape)
                        .border(1.5.dp, MaterialTheme.colorScheme.primary, shape)
                } else {
                    Modifier
                }
            )
            .focusable()
            .padding(horizontal = 6.dp, vertical = 2.dp)
    ) {
        Slider(
            value = value.coerceIn(valueRange.start, valueRange.endInclusive),
            onValueChange = onValueChange,
            valueRange = valueRange,
            modifier = Modifier
                .fillMaxWidth()
                .height(if (isTv) 30.dp else 28.dp)
                .focusProperties { canFocus = false },
            colors = SliderDefaults.colors(
                thumbColor = if (isFocused) Color.White else MaterialTheme.colorScheme.primary,
                activeTrackColor = MaterialTheme.colorScheme.primary,
                inactiveTrackColor = Color.White.copy(alpha = 0.22f)
            )
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = minLabel,
                color = Color.White.copy(alpha = 0.56f),
                fontSize = 10.sp
            )
            if (isTv && isFocused) {
                Text(
                    text = "◄ ► ile ayarla",
                    color = MaterialTheme.colorScheme.primary,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Text(
                text = maxLabel,
                color = Color.White.copy(alpha = 0.56f),
                fontSize = 10.sp
            )
        }
    }
}
