package com.example.falcontv.ui.player

import android.content.Context
import android.content.pm.ActivityInfo
import android.graphics.Typeface
import android.media.AudioManager
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.net.Uri
import android.os.Build
import android.os.SystemClock
import android.provider.OpenableColumns
import android.provider.Settings
import android.util.Log
import android.view.LayoutInflater
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.automirrored.filled.VolumeDown
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.BrightnessHigh
import androidx.compose.material.icons.filled.BrightnessLow
import androidx.compose.material.icons.filled.BrightnessMedium
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ClosedCaption
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.HighQuality
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.rounded.Cast
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.zIndex
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.C
import androidx.media3.common.Format
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.TrackSelectionParameters
import androidx.media3.common.Tracks
import androidx.media3.common.VideoSize
import androidx.media3.common.text.Cue
import androidx.media3.common.text.CueGroup
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.datasource.HttpDataSource
import androidx.media3.datasource.TransferListener
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.hls.HlsMediaSource
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.source.MediaSource
import androidx.media3.exoplayer.source.MergingMediaSource
import androidx.media3.exoplayer.source.ProgressiveMediaSource
import androidx.media3.exoplayer.trackselection.AdaptiveTrackSelection
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector
import androidx.media3.exoplayer.upstream.DefaultBandwidthMeter
import androidx.media3.exoplayer.upstream.DefaultLoadErrorHandlingPolicy
import androidx.media3.exoplayer.upstream.LoadErrorHandlingPolicy
import androidx.media3.extractor.Extractor
import androidx.media3.extractor.ExtractorsFactory
import androidx.media3.extractor.text.DefaultSubtitleParserFactory
import androidx.media3.extractor.text.SubtitleExtractor
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.CaptionStyleCompat
import androidx.media3.ui.PlayerView
import androidx.media3.ui.SubtitleView
import coil.compose.AsyncImage
import com.example.falcontv.DeviceMemoryProfile
import com.example.falcontv.R
import com.example.falcontv.data.cast.CastPlaybackPayload
import com.example.falcontv.data.cast.SystemCastFallback
import com.example.falcontv.data.download.FalconDownloadManager
import com.example.falcontv.data.model.AppOrientationMode
import com.example.falcontv.data.model.AudioLanguagePreference
import com.example.falcontv.data.model.DiscoveryCatalogs
import com.example.falcontv.data.model.Episode
import com.example.falcontv.data.model.LiveTvChannel
import com.example.falcontv.data.model.MediaItem
import com.example.falcontv.data.parser.ChannelEpgInfo
import com.example.falcontv.data.model.PlaybackSettings
import com.example.falcontv.data.model.SmartSign
import com.example.falcontv.data.model.StreamSourceOption
import com.example.falcontv.data.model.SubtitleBackgroundStyle
import com.example.falcontv.data.model.SubtitleEdgeStyle
import com.example.falcontv.data.model.SubtitleFontFamily
import com.example.falcontv.data.model.SubtitleLanguagePreference
import com.example.falcontv.data.model.SubtitlePosition
import com.example.falcontv.data.model.SubtitleStyleDefaults
import com.example.falcontv.data.model.SubtitleTrack
import com.example.falcontv.data.model.VideoAspectRatio
import com.example.falcontv.data.model.VideoQualityPreference
import com.example.falcontv.data.model.WatchProgressHelper
import com.example.falcontv.data.scraper.ResilientDns
import com.example.falcontv.data.scraper.StreamPlaybackUtils
import com.example.falcontv.data.subtitle.ExternalSubtitleResult
import com.example.falcontv.data.subtitle.SubtitleSearchContext
import com.example.falcontv.data.subtitle.SubtitleSearchLanguage
import com.example.falcontv.ui.screens.SmartSignBadgesRow
import com.example.falcontv.ui.screens.isTelevisionDevice
import com.example.falcontv.ui.screens.safeRequestFocus
import com.example.falcontv.ui.screens.tvDpadTextFieldNavigation
import com.example.falcontv.ui.screens.tvFocusHighlight
import com.example.falcontv.ui.screens.tvSafeOverscanPadding
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import okhttp3.ConnectionPool
import okhttp3.Dispatcher
import okhttp3.OkHttpClient
import java.io.ByteArrayOutputStream
import java.net.URI
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.roundToLong
import kotlin.math.sin
import android.graphics.Color as AndroidColor
import androidx.media3.common.MediaItem as ExoMediaItem

/**
 * Shared OkHttp connection pool for ExoPlayer playback so DNS, TCP, and TLS sessions
 * are reused across streams and subtitle fetches never stall initial playback.
 */
internal object PlayerNetworkPool {
    private val prewarmScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val prewarmedHosts = ConcurrentHashMap<String, Long>()
    private const val PREWARM_HOST_TTL_MS = 60_000L

    val mediaClient: OkHttpClient by lazy {
        val dispatcher = Dispatcher().apply {
            maxRequests = 96
            maxRequestsPerHost = 24
        }
        OkHttpClient.Builder()
            .dns(ResilientDns)
            .dispatcher(dispatcher)
            .connectionPool(ConnectionPool(24, 5, TimeUnit.MINUTES))
            .connectTimeout(20_000, TimeUnit.MILLISECONDS)
            .readTimeout(20_000, TimeUnit.MILLISECONDS)
            .writeTimeout(20_000, TimeUnit.MILLISECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()
    }

    val subtitleClient: OkHttpClient by lazy {
        mediaClient.newBuilder()
            .connectTimeout(10_000, TimeUnit.MILLISECONDS)
            .readTimeout(15_000, TimeUnit.MILLISECONDS)
            .build()
    }

    /**
     * Asynchronously resolves the stream host via ResilientDns so DNS cache is hot
     * before ExoPlayer opens the HTTP socket.
     */
    fun prewarmUrl(url: String?) {
        val trimmed = url?.trim().orEmpty()
        if (!trimmed.startsWith("http://", ignoreCase = true) &&
            !trimmed.startsWith("https://", ignoreCase = true)
        ) {
            return
        }
        val host = runCatching { URI(trimmed).host?.lowercase(Locale.ROOT) }.getOrNull().orEmpty()
        if (host.isBlank()) return
        val now = System.currentTimeMillis()
        val last = prewarmedHosts[host] ?: 0L
        if (now - last < PREWARM_HOST_TTL_MS) return
        prewarmedHosts[host] = now
        prewarmScope.launch {
            runCatching { ResilientDns.lookup(host) }
        }
    }
}

private enum class PlayerSettingsModal {
    NONE, SOURCE, AUDIO_LANGUAGE, SUBTITLE, SUBTITLE_STYLE, SUBTITLE_HEIGHT, EXTERNAL_SUBTITLE, QUALITY, SPEED, MAIN_SETTINGS, ASPECT_RATIO, CAST
}

private enum class PauseAmbientStage { NONE, LOGO, POSTER }

private enum class PlayerGestureType {
    VOLUME, BRIGHTNESS
}

private data class PlayerGestureHud(
    val type: PlayerGestureType,
    val percent: Int
)

/**
 * Resilient retry policy for HLS/progressive CDN hiccups:
 * retries transient I/O drops and HTTP 408/429/5xx responses up to 5 times with fast backoff
 * so brief CDN resets mid-playback recover seamlessly instead of throwing "Source error".
 */
@UnstableApi
private class ResilientLoadErrorHandlingPolicy : DefaultLoadErrorHandlingPolicy(5) {
    override fun getRetryDelayMsFor(loadErrorInfo: LoadErrorHandlingPolicy.LoadErrorInfo): Long {
        val ex = loadErrorInfo.exception
        if (ex is HttpDataSource.InvalidResponseCodeException) {
            val code = ex.responseCode
            val retryable = code == 408 || code == 429 || code in 500..599
            if (!retryable) {
                return C.TIME_UNSET
            }
        }
        return when (loadErrorInfo.errorCount.coerceAtLeast(1)) {
            1 -> 350L
            2 -> 750L
            3 -> 1_400L
            4 -> 2_200L
            else -> 3_000L
        }
    }
}

private fun formatPlaybackErrorMessage(error: PlaybackException): String {
    val httpCause = generateSequence<Throwable>(error) { it.cause }
        .filterIsInstance<HttpDataSource.InvalidResponseCodeException>()
        .firstOrNull()
    if (httpCause != null) {
        return when (httpCause.responseCode) {
            403 -> "Yayın sunucusu erişimi reddetti (HTTP 403)."
            404, 410 -> "Video dosyası bu kaynakta bulunamadı (HTTP ${httpCause.responseCode})."
            in 500..599 -> "Yayın sunucusu geçici olarak yanıt vermiyor (HTTP ${httpCause.responseCode})."
            else -> "Yayın akışı alınamadı (HTTP ${httpCause.responseCode})."
        }
    }
    return when (error.errorCode) {
        PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT ->
            "Yayın sunucusu zaman aşımına uğradı."
        PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED ->
            "Yayın sunucusuna bağlanılamadı."
        PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS ->
            "Yayın sunucusu geçersiz yanıt döndürdü."
        PlaybackException.ERROR_CODE_PARSING_CONTAINER_MALFORMED,
        PlaybackException.ERROR_CODE_PARSING_MANIFEST_MALFORMED,
        PlaybackException.ERROR_CODE_PARSING_CONTAINER_UNSUPPORTED,
        PlaybackException.ERROR_CODE_PARSING_MANIFEST_UNSUPPORTED ->
            "Yayın formatı bu kaynakta çözümlenemedi."
        else -> "Yayın oynatılamadı (${error.errorCodeName.removePrefix("ERROR_CODE_")})."
    }
}

private fun isHardHttpRejection(error: PlaybackException): Boolean {
    val httpCause = generateSequence<Throwable>(error) { it.cause }
        .filterIsInstance<HttpDataSource.InvalidResponseCodeException>()
        .firstOrNull()
    return httpCause != null && httpCause.responseCode in setOf(401, 403, 404, 410)
}

private data class AudioTrackUi(
    val group: Tracks.Group,
    val trackIndex: Int,
    val label: String,
    val isSelected: Boolean
)

private data class SubtitleTrackUi(
    val group: Tracks.Group,
    val trackIndex: Int,
    val label: String,
    val isSelected: Boolean,
    val externalTrackUrl: String? = null
)

private data class VideoQualityUi(
    val group: Tracks.Group,
    val trackIndex: Int,
    val label: String,
    val width: Int,
    val height: Int,
    val effectiveTier: Int,
    val bitrate: Int,
    val isSelected: Boolean
)

private data class ActiveUpgradeRollbackGuard(
    val previousMedia: MediaItem,
    val previousStreamUrl: String,
    val upgrade: PendingQualityUpgrade,
    val fallbackPositionMs: Long,
    val fallbackSpeed: Float,
    val wasPlaying: Boolean,
    val activeSubtitleLabel: String?
)

private fun applyVideoQualityPreference(
    paramsBuilder: TrackSelectionParameters.Builder,
    quality: VideoQualityPreference
) {
    paramsBuilder.clearViewportSizeConstraints()
    when (quality) {
        VideoQualityPreference.HIGHEST -> {
            paramsBuilder
                .clearVideoSizeConstraints()
                .setMaxVideoBitrate(Int.MAX_VALUE)
                .setForceHighestSupportedBitrate(true)
        }
        VideoQualityPreference.LOW -> {
            paramsBuilder
                .setForceHighestSupportedBitrate(false)
                .setMaxVideoSize(854, 480)
                .setMaxVideoBitrate(1_200_000)
        }
        VideoQualityPreference.AUTO -> {
            paramsBuilder
                .clearVideoSizeConstraints()
                .setMaxVideoBitrate(Int.MAX_VALUE)
                .setForceHighestSupportedBitrate(true)
        }
    }
}

/**
 * Primary HTTP DataSource backed by Media3's [DefaultHttpDataSource.Factory] (with cross-protocol
 * redirects, 20s connect/read timeouts, and complete Referer/Origin/User-Agent/Cookie headers),
 * transparently routing ISP/BTK DNS-blocked hosts through [OkHttpDataSource] + [ResilientDns].
 */
@UnstableApi
private class RoutingHttpDataSource(
    private val defaultHttpFactory: DefaultHttpDataSource.Factory,
    private val dohOkHttpFactory: OkHttpDataSource.Factory
) : DataSource {

    private var activeDelegate: DataSource? = null
    private val transferListeners = mutableListOf<TransferListener>()

    override fun addTransferListener(transferListener: TransferListener) {
        transferListeners.add(transferListener)
        activeDelegate?.addTransferListener(transferListener)
    }

    override fun open(dataSpec: DataSpec): Long {
        val host = dataSpec.uri.host.orEmpty()
        val delegate = if (host.isNotBlank() && ResilientDns.requiresDoh(host)) {
            dohOkHttpFactory.createDataSource()
        } else {
            defaultHttpFactory.createDataSource()
        }
        transferListeners.forEach { delegate.addTransferListener(it) }
        activeDelegate = delegate
        return delegate.open(dataSpec)
    }

    override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
        return activeDelegate?.read(buffer, offset, length) ?: C.RESULT_END_OF_INPUT
    }

    override fun getUri(): Uri? = activeDelegate?.uri

    override fun getResponseHeaders(): Map<String, List<String>> =
        activeDelegate?.responseHeaders ?: emptyMap()

    override fun close() {
        try {
            activeDelegate?.close()
        } finally {
            activeDelegate = null
        }
    }
}

sealed interface PlaybackRecoveryResult {
    data class Switched(val newStreamUrl: String) : PlaybackRecoveryResult
    data object Exhausted : PlaybackRecoveryResult
}

/**
 * Wraps an HTTP DataSource to strip fake image headers (PNG/JPEG/GIF polyglot prefixes)
 * prepended to disguised MPEG-TS HLS segments (.png/.jpg/.webp) before the 0x47 sync byte.
 * Regular playlists and unprefixed TS segments pass through unmodified.
 */
@UnstableApi
private class TsSyncStrippingDataSource(
    private val upstream: DataSource
) : DataSource {

    private var leftover: ByteArray? = null
    private var leftoverOffset = 0

    override fun addTransferListener(transferListener: TransferListener) {
        upstream.addTransferListener(transferListener)
    }

    override fun open(dataSpec: DataSpec): Long {
        leftover = null
        leftoverOffset = 0
        val upstreamLength = upstream.open(dataSpec)
        val path = dataSpec.uri.path.orEmpty().lowercase()
        val isDisguisedImageSegment = path.endsWith(".png") ||
            path.endsWith(".jpg") ||
            path.endsWith(".jpeg") ||
            path.endsWith(".jfif") ||
            path.endsWith(".gif") ||
            path.endsWith(".webp") ||
            path.endsWith(".avif") ||
            path.endsWith(".bmp") ||
            path.endsWith(".svg") ||
            path.endsWith(".woff") ||
            path.endsWith(".woff2") ||
            path.endsWith(".ico") ||
            path.endsWith(".css") ||
            path.endsWith(".html")
        if (!isDisguisedImageSegment) {
            return upstreamLength
        }

        val probe = ByteArray(4096)
        var total = 0
        while (total < probe.size) {
            val n = upstream.read(probe, total, probe.size - total)
            if (n == C.RESULT_END_OF_INPUT) break
            total += n
        }
        if (total == 0) {
            return 0L
        }

        val syncIndex = if (probe[0] == 0x47.toByte()) 0 else findTsSyncOffset(probe, total)
        val start = if (syncIndex > 0) syncIndex else 0
        leftover = probe.copyOfRange(start, total)
        leftoverOffset = 0

        return if (start > 0 && upstreamLength != C.LENGTH_UNSET.toLong()) {
            (upstreamLength - start).coerceAtLeast(0L)
        } else {
            upstreamLength
        }
    }

    override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
        val buf = leftover
        if (buf != null) {
            val remaining = buf.size - leftoverOffset
            val toCopy = minOf(remaining, length)
            System.arraycopy(buf, leftoverOffset, buffer, offset, toCopy)
            leftoverOffset += toCopy
            if (leftoverOffset >= buf.size) {
                leftover = null
            }
            return toCopy
        }
        return upstream.read(buffer, offset, length)
    }

    override fun getUri(): Uri? = upstream.uri

    override fun getResponseHeaders(): Map<String, List<String>> = upstream.responseHeaders

    override fun close() {
        leftover = null
        leftoverOffset = 0
        upstream.close()
    }

    private fun findTsSyncOffset(data: ByteArray, length: Int): Int {
        val packetSize = 188
        for (i in 0 until (length - packetSize)) {
            if (data[i] == 0x47.toByte() && data[i + packetSize] == 0x47.toByte()) {
                return i
            }
        }
        return -1
    }
}

/**
 * Wraps an HTTP DataSource for external VTT/SRT subtitle files so a broken/404 subtitle URL
 * never aborts video playback in MergingMediaSource.
 */
@UnstableApi
private class GracefulSubtitleDataSource(
    private val upstream: DataSource
) : DataSource {
    private var fallbackBytes: ByteArray? = null
    private var fallbackOffset = 0
    private var openedUri: Uri? = null
    private var captureBuffer: ByteArrayOutputStream? = null
    private var captureOverflow = false

    override fun addTransferListener(transferListener: TransferListener) {
        upstream.addTransferListener(transferListener)
    }

    override fun open(dataSpec: DataSpec): Long {
        fallbackBytes = null
        fallbackOffset = 0
        openedUri = dataSpec.uri
        captureBuffer = ByteArrayOutputStream(8192)
        captureOverflow = false
        return try {
            upstream.open(dataSpec)
        } catch (e: Exception) {
            Log.w("FalconTV", "External subtitle failed to load, ignoring: ${dataSpec.uri} (${e.message})")
            val emptyPayload = "WEBVTT\n\n".toByteArray(Charsets.UTF_8)
            fallbackBytes = emptyPayload
            captureBuffer = null
            emptyPayload.size.toLong()
        }
    }

    override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
        val fb = fallbackBytes
        if (fb != null) {
            if (fallbackOffset >= fb.size) return C.RESULT_END_OF_INPUT
            val toCopy = minOf(fb.size - fallbackOffset, length)
            System.arraycopy(fb, fallbackOffset, buffer, offset, toCopy)
            fallbackOffset += toCopy
            return toCopy
        }
        return try {
            val bytesRead = upstream.read(buffer, offset, length)
            if (bytesRead > 0 && !captureOverflow) {
                val cap = captureBuffer
                if (cap != null) {
                    if (cap.size() + bytesRead <= SubtitleRawContentCache.MAX_BYTES_PER_ENTRY) {
                        cap.write(buffer, offset, bytesRead)
                    } else {
                        captureOverflow = true
                        captureBuffer = null
                    }
                }
            } else if (bytesRead == C.RESULT_END_OF_INPUT) {
                flushCapturedBytes()
            }
            bytesRead
        } catch (_: Exception) {
            C.RESULT_END_OF_INPUT
        }
    }

    private fun flushCapturedBytes() {
        val uriStr = openedUri?.toString().orEmpty()
        val cap = captureBuffer
        if (uriStr.isNotBlank() && cap != null && cap.size() > 0 && !captureOverflow && fallbackBytes == null) {
            runCatching {
                SubtitleRawContentCache.put(uriStr, cap.toByteArray())
            }
        }
        captureBuffer = null
    }

    override fun getUri(): Uri? = upstream.uri ?: openedUri

    override fun getResponseHeaders(): Map<String, List<String>> = upstream.responseHeaders

    override fun close() {
        flushCapturedBytes()
        fallbackBytes = null
        fallbackOffset = 0
        try {
            upstream.close()
        } catch (_: Exception) {
        }
    }
}

data class PlayerPausedContentInfo(
    val title: String,
    val episodeLabel: String = "",
    val episodeCode: String = "",
    val episodeTitle: String = "",
    val posterUrl: String = "",
    val backdropUrl: String = "",
    val logoUrl: String = "",
    val year: String = "",
    val rating: String = "",
    val duration: String = "",
    val genresLabel: String = "",
    val description: String = "",
    val isSeries: Boolean = false,
    val episodeRating: String = "",
    val smartSigns: List<SmartSign> = emptyList()
)

enum class PlayerLoadingStage {
    IDLE,
    SEARCHING_SOURCE,
    RESOLVING_STREAM,
    BUFFERING,
    READY
}

@androidx.annotation.OptIn(UnstableApi::class)
@Composable
fun VideoPlayerScreen(
    mediaItem: MediaItem,
    resolvedStreamUrl: String,
    isSwitchingSource: Boolean = false,
    loadingStage: PlayerLoadingStage = PlayerLoadingStage.IDLE,
    playbackSettings: PlaybackSettings = PlaybackSettings(),
    onAspectRatioChanged: (VideoAspectRatio) -> Unit = {},
    onSubtitlePositionChanged: (SubtitlePosition) -> Unit = {},
    onDialogueBoostChanged: (Boolean) -> Unit = {},
    onSubtitleStyleChanged: (textSizeScale: Float, textColorHex: Long, backgroundStyle: SubtitleBackgroundStyle) -> Unit = { _, _, _ -> },
    appOrientationMode: AppOrientationMode = AppOrientationMode.AUTO,
    isSeries: Boolean = false,
    hasPreviousEpisode: Boolean = false,
    hasNextEpisode: Boolean = false,
    seriesEpisodes: List<Episode> = emptyList(),
    currentEpisodeUrl: String = "",
    nextEpisode: Episode? = null,
    onSelectEpisode: (Episode) -> Unit = {},
    pausedContentInfo: PlayerPausedContentInfo? = null,
    contentLogoUrl: String? = null,
    isLiveTv: Boolean = false,
    liveTvChannels: List<LiveTvChannel> = emptyList(),
    liveTvEpgMap: Map<String, ChannelEpgInfo> = emptyMap(),
    activeLiveTvChannelId: String? = null,
    liveTvFavoriteKeySet: Set<String> = emptySet(),
    onSelectLiveTvChannel: (LiveTvChannel) -> Unit = {},
    onPlayPreviousLiveChannel: () -> Unit = {},
    onPlayNextLiveChannel: () -> Unit = {},
    pendingQualityUpgrade: PendingQualityUpgrade? = null,
    onPlayPreviousEpisode: () -> Unit = {},
    onPlayNextEpisode: () -> Unit = {},
    onSwitchSource: (StreamSourceOption, Long) -> Unit = { _, _ -> },
    onPlaybackErrorRecovery: suspend (
        failedMedia: MediaItem,
        resumePositionMs: Long,
        httpStatusCode: Int?,
        isTimeout: Boolean,
        onStatusBanner: (String) -> Unit
    ) -> PlaybackRecoveryResult = { _, _, _, _, _ -> PlaybackRecoveryResult.Exhausted },
    onVideoQualityDetected: (width: Int, height: Int, maxAvailableTrackTier: Int, activeAudioLabel: String) -> Unit = { _, _, _, _ -> },
    onPlaybackTelemetry: (positionMs: Long, durationMs: Long, activeAudioLabel: String) -> Unit = { _, _, _ -> },
    onManualQualitySelected: (isManual: Boolean) -> Unit = {},
    onSeamlessQualityUpgradeApplied: (PendingQualityUpgrade) -> Unit = {},
    onSeamlessQualityUpgradeFailed: (PendingQualityUpgrade?) -> Unit = {},
    onQualityUpgradeRollback: (previousMedia: MediaItem, failedUpgrade: PendingQualityUpgrade, resumePositionMs: Long) -> Unit = { _, _, _ -> },
    onQualityUpgradePromptDismissed: () -> Unit = {},
    subtitleSearchContext: SubtitleSearchContext = SubtitleSearchContext(
        query = mediaItem.title.substringBefore(" - ").trim()
    ),
    onSearchExternalSubtitles: suspend (
        query: String,
        language: SubtitleSearchLanguage,
        season: Int?,
        episode: Int?
    ) -> Result<List<ExternalSubtitleResult>> = { _, _, _, _ -> Result.success(emptyList()) },
    onAttachExternalSubtitleResult: suspend (
        result: ExternalSubtitleResult,
        currentPosMs: Long
    ) -> Result<SubtitleTrack> = { _, _ -> Result.failure(UnsupportedOperationException("Harici altyazı desteği aktif değil.")) },
    onAttachExternalSubtitleUrl: suspend (
        url: String,
        language: SubtitleSearchLanguage,
        currentPosMs: Long
    ) -> Result<SubtitleTrack> = { _, _, _ -> Result.failure(UnsupportedOperationException("Harici altyazı desteği aktif değil.")) },
    onAttachExternalSubtitleUri: suspend (
        uri: Uri,
        fileName: String,
        language: SubtitleSearchLanguage,
        currentPosMs: Long
    ) -> Result<SubtitleTrack> = { _, _, _, _ -> Result.failure(UnsupportedOperationException("Harici altyazı desteği aktif değil.")) },
    onProgressUpdate: (positionMs: Long, durationMs: Long) -> Unit = { _, _ -> },
    remoteCastSeekRequest: Pair<Long, Long>? = null,
    onBuildCastPayload: ((activeStreamUrl: String, positionMs: Long, durationMs: Long) -> CastPlaybackPayload?)? = null,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val view = LocalView.current
    val isTv = remember(context) { isTelevisionDevice(context) }
    val isLowRamDevice = remember(context) { DeviceMemoryProfile.isLowMemoryDevice(context) }
    val focusManager = LocalFocusManager.current
    val activity = remember(context) { context.findPlayerActivity() }
    val lifecycleOwner = LocalLifecycleOwner.current
    val latestOnProgressUpdate by rememberUpdatedState(onProgressUpdate)
    val latestOnBuildCastPayload by rememberUpdatedState(onBuildCastPayload)
    val latestOnAspectRatioChanged by rememberUpdatedState(onAspectRatioChanged)
    val latestOnSubtitlePositionChanged by rememberUpdatedState(onSubtitlePositionChanged)
    val latestOnDialogueBoostChanged by rememberUpdatedState(onDialogueBoostChanged)
    val latestOnSubtitleStyleChanged by rememberUpdatedState(onSubtitleStyleChanged)
    val latestOnPlayPreviousEpisode by rememberUpdatedState(onPlayPreviousEpisode)
    val latestOnPlayNextEpisode by rememberUpdatedState(onPlayNextEpisode)
    val latestOnSelectEpisode by rememberUpdatedState(onSelectEpisode)
    val latestOnSelectLiveTvChannel by rememberUpdatedState(onSelectLiveTvChannel)
    val latestOnPlayPreviousLiveChannel by rememberUpdatedState(onPlayPreviousLiveChannel)
    val latestOnPlayNextLiveChannel by rememberUpdatedState(onPlayNextLiveChannel)
    val latestIsLiveTv by rememberUpdatedState(isLiveTv)
    val latestOnVideoQualityDetected by rememberUpdatedState(onVideoQualityDetected)
    val latestOnPlaybackTelemetry by rememberUpdatedState(onPlaybackTelemetry)
    val latestOnManualQualitySelected by rememberUpdatedState(onManualQualitySelected)
    val latestOnSeamlessQualityUpgradeApplied by rememberUpdatedState(onSeamlessQualityUpgradeApplied)
    val latestOnSeamlessQualityUpgradeFailed by rememberUpdatedState(onSeamlessQualityUpgradeFailed)
    val latestOnQualityUpgradeRollback by rememberUpdatedState(onQualityUpgradeRollback)
    val latestOnQualityUpgradePromptDismissed by rememberUpdatedState(onQualityUpgradePromptDismissed)
    val latestPlaybackSettings by rememberUpdatedState(playbackSettings)
    val latestHasNextEpisode by rememberUpdatedState(hasNextEpisode || nextEpisode != null)
    val latestAppOrientationMode by rememberUpdatedState(appOrientationMode)
    val latestMediaItem by rememberUpdatedState(mediaItem)
    val latestOnSwitchSource by rememberUpdatedState(onSwitchSource)
    val latestOnPlaybackErrorRecovery by rememberUpdatedState(onPlaybackErrorRecovery)
    val recoveryScope = rememberCoroutineScope()
    var recoveryJob by remember(mediaItem.id) { mutableStateOf<Job?>(null) }

    var isBuffering by remember { mutableStateOf(true) }
    var isPlaying by remember { mutableStateOf(true) }
    var hasReachedReady by remember { mutableStateOf(false) }
    var hasRenderedFirstFrame by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    // Fallback safety if onRenderedFirstFrame does not fire (e.g., audio-only or reused surface)
    LaunchedEffect(hasReachedReady, isBuffering, isSwitchingSource, resolvedStreamUrl, hasRenderedFirstFrame) {
        if (hasReachedReady && !isBuffering && !isSwitchingSource && resolvedStreamUrl.isNotBlank() && !hasRenderedFirstFrame) {
            delay(250L)
            hasRenderedFirstFrame = true
        }
    }
    var retryTrigger by remember { mutableIntStateOf(0) }
    var autoRetryAttemptedForUrl by remember(mediaItem.id) { mutableStateOf("") }
    var autoFailoverBanner by remember(mediaItem.id) { mutableStateOf<String?>(null) }
    val failedSourceIds = remember(mediaItem.id) { mutableStateListOf<String>() }
    var isLandscape by remember(mediaItem.id) { mutableStateOf(true) }

    DisposableEffect(mediaItem.id) {
        onDispose {
            recoveryJob?.cancel()
            recoveryJob = null
        }
    }

    // Background lifecycle release / restore state (prevents holding decoders & buffers when ON_STOP fires)
    var isStoppedInBackground by remember { mutableStateOf(false) }
    var backgroundRestoreTrigger by remember { mutableIntStateOf(0) }
    var savedBackgroundPositionMs by remember(mediaItem.id) { mutableLongStateOf(mediaItem.startPositionMs) }
    var wasPlayingBeforeBackground by remember { mutableStateOf(true) }

    var isEpisodeDrawerOpen by remember { mutableStateOf(false) }
    var isAutoNextDismissedForEpisode by remember(mediaItem.id, currentEpisodeUrl) { mutableStateOf(false) }
    var autoNextCountdownSeconds by remember(mediaItem.id, currentEpisodeUrl) { mutableIntStateOf(10) }
    var isAutoNextCardFocused by remember { mutableStateOf(false) }
    val autoNextWatchNowFocusRequester = remember { FocusRequester() }

    var isXRayPanelOpen by remember { mutableStateOf(false) }
    var xrayCastList by remember(mediaItem.id) { mutableStateOf<List<com.example.falcontv.data.tmdb.TmdbCastMember>>(emptyList()) }
    var isXrayLoading by remember(mediaItem.id) { mutableStateOf(false) }
    var xrayCastAttemptedKey by remember(mediaItem.id) { mutableStateOf("") }
    var expandedActorId by remember { mutableIntStateOf(-1) }
    var expandedActorDetail by remember { mutableStateOf<com.example.falcontv.data.tmdb.TmdbPersonDetailResponse?>(null) }
    var isActorDetailLoading by remember { mutableStateOf(false) }
    var actorDetailError by remember { mutableStateOf(false) }
    val actorDetailCache = remember(mediaItem.id) {
        mutableMapOf<Int, com.example.falcontv.data.tmdb.TmdbPersonDetailResponse>()
    }
    val actorCardBoundsMap = remember(mediaItem.id) { mutableMapOf<Int, Rect>() }
    var selectedOverlayActor by remember(mediaItem.id) {
        mutableStateOf<com.example.falcontv.data.tmdb.TmdbCastMember?>(null)
    }
    var selectedOverlayActorStartBounds by remember(mediaItem.id) { mutableStateOf<Rect?>(null) }
    var isOverlayActorClosing by remember(mediaItem.id) { mutableStateOf(false) }
    var lastOverlayActorIdForFocusReturn by remember(mediaItem.id) { mutableIntStateOf(-1) }
    var selectedOverlayActorFocusReturnNonce by remember(mediaItem.id) { mutableIntStateOf(0) }
    val actorOverlayAnimatable = remember { Animatable(0f) }
    var actorOverlayAnimJob by remember { mutableStateOf<Job?>(null) }
    var rootContainerSizePx by remember { mutableStateOf(IntSize.Zero) }
    val isActorOverlayOpen = selectedOverlayActor != null

    val mobileCastListState = rememberLazyListState()
    var mobileCastStripBounds by remember { mutableStateOf<Rect?>(null) }

    // Mobile double-tap edge seek visual feedback state (-1 = left, +1 = right, 0 = hidden)
    var doubleTapSeekSide by remember(mediaItem.id) { mutableIntStateOf(0) }
    var doubleTapSeekAccumulatedSec by remember(mediaItem.id) { mutableIntStateOf(0) }
    var doubleTapSeekDisplaySec by remember(mediaItem.id) { mutableIntStateOf(10) }
    var doubleTapSeekNonce by remember(mediaItem.id) { mutableIntStateOf(0) }
    LaunchedEffect(doubleTapSeekNonce) {
        if (doubleTapSeekNonce > 0 && doubleTapSeekSide != 0) {
            delay(700L)
            doubleTapSeekSide = 0
            doubleTapSeekAccumulatedSec = 0
        }
    }

    val playerTmdbClient = remember { com.example.falcontv.data.tmdb.TmdbClient("b449f32abc0c4d9b7178470eb59fd20e") }

    val activeActorDetailId = selectedOverlayActor?.id ?: expandedActorId
    LaunchedEffect(activeActorDetailId) {
        if (activeActorDetailId > 0) {
            actorDetailError = false
            val cached = actorDetailCache[activeActorDetailId]
            if (cached != null) {
                expandedActorDetail = cached
                isActorDetailLoading = false
            } else {
                isActorDetailLoading = true
                val detail = playerTmdbClient.getPersonDetail(activeActorDetailId).getOrNull()
                expandedActorDetail = detail
                if (detail != null) {
                    actorDetailCache[activeActorDetailId] = detail
                } else {
                    actorDetailError = true
                }
                isActorDetailLoading = false
            }
        } else {
            expandedActorDetail = null
            isActorDetailLoading = false
            actorDetailError = false
        }
    }

    // Loading / Switching Source Indicator State
    var suppressLiveLoadingForChannelList by remember(mediaItem.id, resolvedStreamUrl, retryTrigger) {
        mutableStateOf(false)
    }
    val isInitialOrSwitchLoading = errorMessage == null &&
        !(isLiveTv && suppressLiveLoadingForChannelList) && (
        resolvedStreamUrl.isBlank() ||
            isSwitchingSource ||
            !hasRenderedFirstFrame ||
            isBuffering
        )
    val effectiveLoadingStage = when {
        errorMessage != null -> PlayerLoadingStage.IDLE
        !isInitialOrSwitchLoading -> PlayerLoadingStage.READY
        resolvedStreamUrl.isBlank() -> {
            when (loadingStage) {
                PlayerLoadingStage.RESOLVING_STREAM -> PlayerLoadingStage.RESOLVING_STREAM
                else -> PlayerLoadingStage.SEARCHING_SOURCE
            }
        }
        isSwitchingSource -> {
            when (loadingStage) {
                PlayerLoadingStage.SEARCHING_SOURCE -> PlayerLoadingStage.SEARCHING_SOURCE
                PlayerLoadingStage.BUFFERING -> PlayerLoadingStage.BUFFERING
                else -> PlayerLoadingStage.RESOLVING_STREAM
            }
        }
        else -> PlayerLoadingStage.BUFFERING
    }
    var showFillLoadingOverlay by remember { mutableStateOf(isInitialOrSwitchLoading) }
    var fillLoadingSessionId by remember { mutableIntStateOf(0) }
    LaunchedEffect(isInitialOrSwitchLoading, errorMessage) {
        if (errorMessage != null) {
            showFillLoadingOverlay = false
        } else if (isInitialOrSwitchLoading) {
            if (!showFillLoadingOverlay) {
                fillLoadingSessionId++
            }
            showFillLoadingOverlay = true
        } else if (showFillLoadingOverlay) {
            // Keep overlay briefly while progress completes smoothly to 100% before fading out
            delay(180L)
            showFillLoadingOverlay = false
        }
    }
    val isFillLoadingVisible = showFillLoadingOverlay && errorMessage == null && !(isLiveTv && suppressLiveLoadingForChannelList)

    // TV & D-Pad Focus Requesters + auto-hide interaction counter
    val playerRootFocusRequester = remember { FocusRequester() }
    val playPauseFocusRequester = remember { FocusRequester() }
    val settingsIconFocusRequester = remember { FocusRequester() }
     
    val retryButtonFocusRequester = remember { FocusRequester() }
    val nextLiveChannelErrorFocusRequester = remember { FocusRequester() }
    val skipPillFocusRequester = remember { FocusRequester() }
    val upgradePromptFocusRequester = remember { FocusRequester() }
    val activeLiveChannelFocusRequester = remember { FocusRequester() }
    var requestLiveChannelListFocusOnOpen by remember { mutableStateOf(false) }
    val seekBarFocusRequester = remember { FocusRequester() }
    var requestSeekBarFocusOnOpen by remember { mutableStateOf(false) }
    var seekBarFocusRequestedAtMs by remember(mediaItem.id) { mutableLongStateOf(0L) }
    var isSeekBarFocused by remember { mutableStateOf(false) }
    val liveChannelListState = rememberLazyListState()
    var liveChannelDrawerBounds by remember { mutableStateOf<Rect?>(null) }
    val showLiveChannelDrawer = isLiveTv && liveTvChannels.isNotEmpty()
    val hasAdjacentLiveChannels = isLiveTv && liveTvChannels.size > 1
    var isQuickChannelStripVisible by remember { mutableStateOf(false) }
    var quickChannelHighlightIndex by remember { mutableIntStateOf(0) }
    var quickChannelStripNonce by remember { mutableIntStateOf(0) }
    val quickChannelListState = rememberLazyListState()
    var quickChannelStripBounds by remember { mutableStateOf<Rect?>(null) }
    var isSkipPillFocused by remember { mutableStateOf(false) }
    var isUpgradePromptFocused by remember { mutableStateOf(false) }
    var controlsInteractionNonce by remember { mutableIntStateOf(0) }

    // Gesture Volume (right half) & Brightness (left half) state
    val audioManager = remember(context) {
        context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    }
    var gestureHud by remember { mutableStateOf<PlayerGestureHud?>(null) }
    var isGestureDragging by remember { mutableStateOf(false) }
    var gestureHudNonce by remember { mutableIntStateOf(0) }

    LaunchedEffect(gestureHudNonce, isGestureDragging) {
        if (!isGestureDragging && gestureHud != null) {
            delay(850L)
            if (!isGestureDragging) {
                gestureHud = null
            }
        }
    }

    // Giriş/özet veya jenerik atlandığında aynı video içinde ikinci kez tekrar çıkmasını engeller
    var hasSkippedIntro by remember(mediaItem.id) { mutableStateOf(false) }
    var hasSkippedCredits by remember(mediaItem.id) { mutableStateOf(false) }

    var currentPositionMs by remember { mutableLongStateOf(mediaItem.startPositionMs) }
    var totalDurationMs by remember { mutableLongStateOf(0L) }
    var areControlsVisible by remember { mutableStateOf(true) }
    var activeModal by remember { mutableStateOf(PlayerSettingsModal.NONE) }
    var ambientStage by remember { mutableStateOf(PauseAmbientStage.NONE) }
    val isAmbientModeActive = ambientStage != PauseAmbientStage.NONE

    val shouldLoadCast = !isLiveTv && (isXRayPanelOpen || (!isTv && (areControlsVisible || hasRenderedFirstFrame)))
    LaunchedEffect(
        shouldLoadCast,
        mediaItem.id,
        mediaItem.title,
        pausedContentInfo?.title,
        subtitleSearchContext.query,
        isSeries
    ) {
        val lookupKey = "${mediaItem.id}|${mediaItem.title}|${pausedContentInfo?.title.orEmpty()}|${subtitleSearchContext.query}"
        if (shouldLoadCast && xrayCastList.isEmpty() && xrayCastAttemptedKey != lookupKey) {
            xrayCastAttemptedKey = lookupKey
            isXrayLoading = true
            try {
                fun sanitizeCastQuery(raw: String?): String {
                    if (raw.isNullOrBlank()) return ""
                    return raw
                        .substringBefore(" - ")
                        .replace(Regex("(?i)\\bS\\d+\\s*E\\d+.*"), "")
                        .replace(Regex("(?i)\\b\\d+\\.?\\s*Sezon.*"), "")
                        .replace(Regex("\\(\\d{4}\\)"), "")
                        .trim()
                }
                val isSeriesContent = isSeries || pausedContentInfo?.isSeries == true
                val candidateQueries = buildList {
                    if (isSeriesContent) {
                        // Dizi bölümlerinde (ör. "The Mentalist - Pilot") bölüme özel sonuç boşsa ana dizi kadrosuna düş
                        add(sanitizeCastQuery(pausedContentInfo?.title))
                        add(sanitizeCastQuery(mediaItem.title))
                        add(sanitizeCastQuery(subtitleSearchContext.query))
                    } else {
                        add(sanitizeCastQuery(mediaItem.title))
                        add(sanitizeCastQuery(pausedContentInfo?.title))
                        add(sanitizeCastQuery(subtitleSearchContext.query))
                    }
                }.filter { it.isNotBlank() }.distinct()

                var resolvedCast: List<com.example.falcontv.data.tmdb.TmdbCastMember> = emptyList()
                for (query in candidateQueries) {
                    val searchRes = playerTmdbClient.searchMulti(query).getOrNull().orEmpty()
                    val preferredOrder = if (isSeriesContent) {
                        listOfNotNull(
                            searchRes.firstOrNull { it.mediaType == "tv" },
                            searchRes.firstOrNull { it.mediaType == "movie" }
                        )
                    } else {
                        listOfNotNull(
                            searchRes.firstOrNull { it.mediaType == "movie" },
                            searchRes.firstOrNull { it.mediaType == "tv" }
                        )
                    }
                    for (candidate in preferredOrder) {
                        val cast = if (candidate.mediaType == "tv") {
                            playerTmdbClient.getTvDetails(candidate.id).getOrNull()?.credits?.cast
                        } else {
                            playerTmdbClient.getMovieDetails(candidate.id).getOrNull()?.credits?.cast
                        }.orEmpty().filter { it.name.isNotBlank() }.distinctBy { it.id }
                        if (cast.isNotEmpty()) {
                            resolvedCast = cast
                            break
                        }
                    }
                    if (resolvedCast.isNotEmpty()) break
                }
                xrayCastList = resolvedCast
            } finally {
                isXrayLoading = false
            }
        }
    }

    var uiToastMessage by remember { mutableStateOf<String?>(null) }
    var uiToastNonce by remember { mutableIntStateOf(0) }
    LaunchedEffect(uiToastMessage, uiToastNonce) {
        if (uiToastMessage != null) {
            delay(1200L)
            uiToastMessage = null
        }
    }



    val ambientLogoUrl = remember(contentLogoUrl, pausedContentInfo?.logoUrl) {
        contentLogoUrl?.takeIf { it.isNotBlank() }
            ?: pausedContentInfo?.logoUrl?.takeIf { it.isNotBlank() }
    }
    var ambientLogoLoadFailed by remember(ambientLogoUrl) { mutableStateOf(false) }

    var audioTracks by remember { mutableStateOf<List<AudioTrackUi>>(emptyList()) }
    var subtitleTracks by remember { mutableStateOf<List<SubtitleTrackUi>>(emptyList()) }
    var videoQualities by remember { mutableStateOf<List<VideoQualityUi>>(emptyList()) }
    var activeVideoWidth by remember(mediaItem.id) { mutableIntStateOf(0) }
    var activeVideoHeight by remember(mediaItem.id) { mutableIntStateOf(0) }
    var qualityPulseTrigger by remember { mutableIntStateOf(0) }
    var showQualityPulse by remember { mutableStateOf(false) }
    var qualityUpgradedHighlight by remember { mutableStateOf(false) }
    var qualityUpgradeToastText by remember(mediaItem.id) { mutableStateOf<String?>(null) }
    var visibleUpgradePrompt by remember(mediaItem.id) { mutableStateOf<PendingQualityUpgrade?>(null) }
    var activeUpgradeRollbackGuard by remember(mediaItem.id) { mutableStateOf<ActiveUpgradeRollbackGuard?>(null) }
    var rollbackExecutionSignal by remember(mediaItem.id) { mutableIntStateOf(0) }
    
     
    var currentAspectRatio by remember(playbackSettings.aspectRatio) { mutableStateOf(playbackSettings.aspectRatio) }
    var livePlaybackSettings by remember(playbackSettings) {
        mutableStateOf(playbackSettings.normalized())
    }
    var playerViewRef by remember { mutableStateOf<PlayerView?>(null) }

    fun applyAndPersistAspectRatio(nextRatio: VideoAspectRatio) {
        currentAspectRatio = nextRatio
        uiToastMessage = "Görüntü: ${nextRatio.labelTr}"
        uiToastNonce++
        latestOnAspectRatioChanged(nextRatio)
    }

    var subtitleBottomPaddingFraction by remember {
        mutableFloatStateOf(
            SubtitleControlsHelper.loadSubtitleBottomPaddingFraction(
                context = context,
                fallback = playbackSettings.subtitlePosition.paddingFraction
            )
        )
    }

    fun applyAndPersistLiveSubtitleStyle(
        textSizeScale: Float = livePlaybackSettings.subtitleTextSizeScale,
        textColorHex: Long = livePlaybackSettings.subtitleTextColorHex,
        backgroundStyle: SubtitleBackgroundStyle = livePlaybackSettings.subtitleBackgroundStyle
    ) {
        val updated = livePlaybackSettings.copy(
            subtitleTextSizeScale = textSizeScale.coerceIn(
                SubtitleStyleDefaults.MIN_TEXT_SIZE_SCALE,
                SubtitleStyleDefaults.MAX_TEXT_SIZE_SCALE
            ),
            subtitleTextColorHex = textColorHex,
            subtitleBackgroundStyle = backgroundStyle
        ).normalized()
        livePlaybackSettings = updated
        applySubtitleStyleToView(playerViewRef?.subtitleView, updated, subtitleBottomPaddingFraction)
        latestOnSubtitleStyleChanged(
            updated.subtitleTextSizeScale,
            updated.subtitleTextColorHex,
            updated.subtitleBackgroundStyle
        )
    }

    fun applyAndPersistSubtitleBottomPadding(fraction: Float) {
        val clamped = SubtitleControlsHelper.clampBottomPaddingFraction(fraction)
        subtitleBottomPaddingFraction = clamped
        SubtitleControlsHelper.saveSubtitleBottomPaddingFraction(context, clamped)
        val mappedPos = SubtitleControlsHelper.nearestSubtitlePosition(clamped)
        if (livePlaybackSettings.subtitlePosition != mappedPos) {
            livePlaybackSettings = livePlaybackSettings.copy(subtitlePosition = mappedPos)
            latestOnSubtitlePositionChanged(mappedPos)
        }
        applySubtitleStyleToView(playerViewRef?.subtitleView, livePlaybackSettings, clamped)
    }

    // 1. Diyalog Güçlendirme (Dialogue Boost) state & AudioEffect controller
    val dialogueBoostController = remember { DialogueBoostController() }
    var isDialogueBoostEnabled by remember(playbackSettings.dialogueBoostEnabled) {
        mutableStateOf(playbackSettings.dialogueBoostEnabled)
    }
    var activeAudioSessionId by remember { mutableIntStateOf(C.AUDIO_SESSION_ID_UNSET) }

    fun toggleDialogueBoost() {
        val next = !isDialogueBoostEnabled
        isDialogueBoostEnabled = next
        latestOnDialogueBoostChanged(next)
        controlsInteractionNonce++
        uiToastMessage = if (next) "Diyalog Güçlendirme: Açık" else "Diyalog Güçlendirme: Kapalı"
        uiToastNonce++
    }

    DisposableEffect(Unit) {
        onDispose {
            dialogueBoostController.release()
        }
    }

    var isAutoQuality by remember(playbackSettings.videoQuality) {
        mutableStateOf(playbackSettings.videoQuality == VideoQualityPreference.AUTO)
    }
    var hasManualQualityOverride by remember(mediaItem.id) { mutableStateOf(false) }
    val initialSubtitlesAlwaysOn = remember(mediaItem.id, playbackSettings.subtitlesAlwaysOn) {
        SubtitleControlsHelper.isSubtitlesAlwaysOn(context, playbackSettings)
    }
    var hasManualSubtitleSelection by remember(mediaItem.id) { mutableStateOf(false) }
    var areSubtitlesOff by remember(mediaItem.id) { mutableStateOf(!initialSubtitlesAlwaysOn) }
    var pendingAutoSelectSubtitleLabel by remember(mediaItem.id) { mutableStateOf<String?>(null) }
    var subtitleDelayMs by remember(mediaItem.id) { mutableLongStateOf(0L) }
    val embeddedCueDelayBuffer = remember(mediaItem.id) { EmbeddedCueDelayBuffer() }
    var parsedExternalSubtitleCues by remember(mediaItem.id) { mutableStateOf<List<TimedSubtitleCue>>(emptyList()) }
    var activeDelayedTextLines by remember(mediaItem.id) { mutableStateOf<List<String>>(emptyList()) }
    var activeDelayedEmbeddedCues by remember(mediaItem.id) { mutableStateOf<List<Cue>>(emptyList()) }
    val activeExternalSubtitleUrl = remember(subtitleTracks, areSubtitlesOff) {
        if (areSubtitlesOff) null else subtitleTracks.firstOrNull { it.isSelected }?.externalTrackUrl
    }
    val useCustomDelayedSubtitleOverlay = !areSubtitlesOff && subtitleDelayMs != 0L
    // 3. "Ne Dedi?" (Akıllı Geri Sarma) geçici altyazı durumu
    var smartRewindTempSubtitleActive by remember(mediaItem.id) { mutableStateOf(false) }
    var smartRewindResetNonce by remember(mediaItem.id) { mutableIntStateOf(0) }
    var playbackSpeed by remember { mutableFloatStateOf(1.0f) }
    // 4. Basılı tutarak geçici 2x hız durumu (mobil uzun basma & MediaFastForward)
    var isHold2xSpeedActive by remember(mediaItem.id) { mutableStateOf(false) }
    var speedBeforeHold2x by remember(mediaItem.id) { mutableFloatStateOf(1.0f) }
    var hold2xKeyJob by remember(mediaItem.id) { mutableStateOf<Job?>(null) }
    var pendingHold2xKey by remember(mediaItem.id) { mutableStateOf<Key?>(null) }

    // 5. D-Pad Sağ/Sol akıcı sarma & kademeli hızlanan sürekli sarma durumu
    var scrubPositionMs by remember(mediaItem.id) { mutableStateOf<Long?>(null) }
    var isContinuousScrubbing by remember(mediaItem.id) { mutableStateOf(false) }
    var continuousScrubDirection by remember(mediaItem.id) { mutableIntStateOf(0) }
    var continuousScrubSpeedMultiplier by remember(mediaItem.id) { mutableIntStateOf(2) }
    var activeDpadScrubKeyCode by remember(mediaItem.id) { mutableStateOf<Int?>(null) }
    var dpadKeyDownAtMs by remember(mediaItem.id) { mutableLongStateOf(0L) }
    var dpadHoldDetectorJob by remember(mediaItem.id) { mutableStateOf<Job?>(null) }
    var continuousScrubJob by remember(mediaItem.id) { mutableStateOf<Job?>(null) }
    var debouncedSeekJob by remember(mediaItem.id) { mutableStateOf<Job?>(null) }
    var pendingTapDeltaMs by remember(mediaItem.id) { mutableLongStateOf(0L) }
    var didAutoTriggerNext by remember(mediaItem.id) { mutableStateOf(false) }

    // Smart Signs (Akıllı İşaretler) initial overlay state (shown for ~5s on initial play)
    var showSmartSignsOverlay by remember(mediaItem.id) { mutableStateOf(false) }
    var hasShownSmartSignsForMediaKey by remember(mediaItem.id) { mutableStateOf(false) }
    val currentSmartSigns = remember(pausedContentInfo, mediaItem.id) {
        pausedContentInfo?.smartSigns ?: emptyList()
    }

    LaunchedEffect(mediaItem.id, hasReachedReady, isPlaying) {
        if (!hasShownSmartSignsForMediaKey && hasReachedReady && isPlaying && currentSmartSigns.isNotEmpty()) {
            hasShownSmartSignsForMediaKey = true
            showSmartSignsOverlay = true
            delay(7000L)
            showSmartSignsOverlay = false
        }
    }

    // Automatically switch to landscape whenever any video or Live TV channel starts playing
    // (even if the app is set to Portrait), while allowing the user to toggle to Portrait on demand.
    LaunchedEffect(mediaItem.id, resolvedStreamUrl) {
        isLandscape = true
        activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
    }

    DisposableEffect(Unit) {
        activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        onDispose {
            activity?.window?.let { win ->
                win.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                val lp = win.attributes
                if (lp.screenBrightness != WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE) {
                    lp.screenBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
                    win.attributes = lp
                }
            }
            activity?.requestedOrientation = if (isTv) {
                ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            } else {
                when (latestAppOrientationMode) {
                    AppOrientationMode.PORTRAIT -> ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                    AppOrientationMode.LANDSCAPE -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                    AppOrientationMode.AUTO -> ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                }
            }
        }
    }

    // Fullscreen Immersive Mode: Hides top status bar and bottom navigation bar,
    // enables short edges display cutout mode, restores system bars on ON_RESUME / modal dismiss,
    // and reverts system bars on player dispose.
    DisposableEffect(lifecycleOwner, activity, view) {
        val window = activity?.window
        val applyImmersiveMode = {
            if (window != null) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    window.attributes = window.attributes.apply {
                        layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
                    }
                }
                val insetsController = WindowCompat.getInsetsController(window, view)
                insetsController.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                insetsController.hide(WindowInsetsCompat.Type.systemBars())
            }
        }

        applyImmersiveMode()

        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                applyImmersiveMode()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)

        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            window?.let { win ->
                val insetsController = WindowCompat.getInsetsController(win, view)
                insetsController.show(WindowInsetsCompat.Type.systemBars())
            }
        }
    }

    LaunchedEffect(activeModal) {
        if (activeModal == PlayerSettingsModal.NONE && activity?.window != null) {
            val window = activity.window
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                window.attributes = window.attributes.apply {
                    layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
                }
            }
            val insetsController = WindowCompat.getInsetsController(window, view)
            insetsController.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            insetsController.hide(WindowInsetsCompat.Type.systemBars())
        }
    }

    fun attachPlayerListener(player: ExoPlayer, itemForMeta: MediaItem): Player.Listener {
        val activeSourceLang = itemForMeta.sourceOptions
            .firstOrNull { it.id == itemForMeta.activeSourceId }
            ?.languageLabel

        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                if (recoveryJob?.isActive != true) {
                    isBuffering = (playbackState == Player.STATE_BUFFERING)
                }
                if (playbackState == Player.STATE_READY) {
                    hasReachedReady = true
                    errorMessage = null
                    autoFailoverBanner = null
                    autoRetryAttemptedForUrl = ""
                    totalDurationMs = player.duration.coerceAtLeast(0L)
                    val guard = activeUpgradeRollbackGuard
                    if (guard != null && itemForMeta.streamUrl == guard.upgrade.mediaItem.streamUrl) {
                        // Tek-decoder 1080p geçişi başarıyla STATE_READY oldu -> rollback korumasını kapat
                        activeUpgradeRollbackGuard = null
                        qualityUpgradedHighlight = true
                        qualityPulseTrigger++
                        Log.d("FalconTV", "Single-decoder 1080p upgrade verified ready: ${guard.upgrade.providerName}")
                    }
                } else if (playbackState == Player.STATE_ENDED && hasReachedReady) {
                    val dur = player.duration.coerceAtLeast(0L)
                    if (dur > 0L) {
                        latestOnProgressUpdate(dur, dur)
                    }
                    if (!didAutoTriggerNext &&
                        !isAutoNextDismissedForEpisode &&
                        latestPlaybackSettings.autoPlayNextEpisode &&
                        latestHasNextEpisode
                    ) {
                        didAutoTriggerNext = true
                        latestOnPlayNextEpisode()
                    }
                }
            }

            override fun onTracksChanged(tracks: Tracks) {
                val rawAudioEntries = mutableListOf<Triple<Tracks.Group, Int, Format>>()
                val parsedSubs = mutableListOf<SubtitleTrackUi>()
                val parsedVideos = mutableListOf<VideoQualityUi>()

                for (group in tracks.groups) {
                    when (group.type) {
                        C.TRACK_TYPE_AUDIO -> {
                            for (i in 0 until group.length) {
                                val support = group.getTrackSupport(i)
                                val format = group.getTrackFormat(i)
                                Log.d(
                                    "FalconTV",
                                    "Audio candidate: lang=${format.language} label=${format.label} mime=${format.sampleMimeType} ch=${format.channelCount} selected=${group.isTrackSelected(i)} support=$support"
                                )
                                if (!group.isTrackSupported(i, true) && support == C.FORMAT_UNSUPPORTED_TYPE) continue
                                rawAudioEntries.add(Triple(group, i, format))
                            }
                        }
                        C.TRACK_TYPE_TEXT -> {
                            for (i in 0 until group.length) {
                                if (!group.isTrackSupported(i)) continue
                                val format = group.getTrackFormat(i)
                                val extUrl = format.id
                                    ?.takeIf { it.startsWith(SubtitleControlsHelper.EXTERNAL_SUBTITLE_TRACK_ID_PREFIX) }
                                    ?.removePrefix(SubtitleControlsHelper.EXTERNAL_SUBTITLE_TRACK_ID_PREFIX)
                                    ?.toIntOrNull()
                                    ?.let { idx -> itemForMeta.subtitles.getOrNull(idx)?.url }
                                    ?: format.label?.let { fmtLbl ->
                                        itemForMeta.subtitles.firstOrNull {
                                            it.label.equals(fmtLbl, ignoreCase = true)
                                        }?.url
                                    }
                                parsedSubs.add(
                                    SubtitleTrackUi(
                                        group = group,
                                        trackIndex = i,
                                        label = formatSubtitleTrackLabel(format, parsedSubs.size + 1),
                                        isSelected = group.isTrackSelected(i),
                                        externalTrackUrl = extUrl
                                    )
                                )
                            }
                        }
                        C.TRACK_TYPE_VIDEO -> {
                            for (i in 0 until group.length) {
                                val format = group.getTrackFormat(i)
                                val supported = group.isTrackSupported(i)
                                val selected = group.isTrackSelected(i)
                                val tier = PlayerPlaybackHelper.effectiveQualityTier(format.width, format.height)
                                Log.d(
                                    "FalconQuality",
                                    "Video track[$i]: ${format.width}x${format.height} (tier=${tier}p), bitrate=${format.bitrate}, codecs=${format.codecs}, isSupported=$supported, isSelected=$selected"
                                )
                                if (!supported) continue
                                if (format.height > 0 || format.width > 0) {
                                    val qualityLabel = PlayerPlaybackHelper.formatQualityOptionLabel(
                                        width = format.width,
                                        height = format.height,
                                        bitrate = format.bitrate
                                    )
                                    parsedVideos.add(
                                        VideoQualityUi(
                                            group = group,
                                            trackIndex = i,
                                            label = qualityLabel,
                                            width = format.width.coerceAtLeast(0),
                                            height = format.height.coerceAtLeast(0),
                                            effectiveTier = tier,
                                            bitrate = format.bitrate,
                                            isSelected = selected
                                        )
                                    )
                                }
                            }
                        }
                    }
                }

                val rawAudioLabels = rawAudioEntries.mapIndexed { idx, (_, _, format) ->
                    formatAudioTrackLabel(
                        format = format,
                        trackIndex = idx,
                        totalTracks = rawAudioEntries.size,
                        audioTrackHints = itemForMeta.audioTrackHints,
                        activeSourceLang = activeSourceLang
                    )
                }
                val labelTotals = rawAudioLabels.groupingBy { it }.eachCount()
                val labelSeen = HashMap<String, Int>()
                val parsedAudios = rawAudioEntries.mapIndexed { idx, (group, trackIndex, _) ->
                    val baseLabel = rawAudioLabels[idx]
                    val finalLabel = if ((labelTotals[baseLabel] ?: 0) > 1) {
                        val n = (labelSeen[baseLabel] ?: 0) + 1
                        labelSeen[baseLabel] = n
                        "$baseLabel ($n)"
                    } else {
                        baseLabel
                    }
                    AudioTrackUi(
                        group = group,
                        trackIndex = trackIndex,
                        label = finalLabel,
                        isSelected = group.isTrackSelected(trackIndex)
                    )
                }

                audioTracks = parsedAudios
                subtitleTracks = parsedSubs
                val sortedVideos = parsedVideos.sortedWith(
                    compareByDescending<VideoQualityUi> { it.effectiveTier }
                        .thenByDescending { it.width }
                        .thenByDescending { it.height }
                        .thenByDescending { it.bitrate }
                )
                videoQualities = sortedVideos

                val firstSelectedVideo = sortedVideos.firstOrNull { it.isSelected }
                if (firstSelectedVideo != null) {
                    val selFmt = firstSelectedVideo.group.getTrackFormat(firstSelectedVideo.trackIndex)
                    Log.d(
                        "FalconQuality",
                        "Active video track: ${selFmt.width}x${selFmt.height} (${firstSelectedVideo.label}), bitrate=${selFmt.bitrate}, codecs=${selFmt.codecs}, pref=${latestPlaybackSettings.videoQuality}, manual=$hasManualQualityOverride"
                    )
                } else if (sortedVideos.isNotEmpty()) {
                    Log.d(
                        "FalconQuality",
                        "No active video track selected yet among ${sortedVideos.size} supported tracks (pref=${latestPlaybackSettings.videoQuality}, manual=$hasManualQualityOverride)"
                    )
                }

                val targetAutoLabel = pendingAutoSelectSubtitleLabel
                if (!targetAutoLabel.isNullOrBlank()) {
                    val matchedSub = parsedSubs.firstOrNull { sub ->
                        val fmtLabel = sub.group.getTrackFormat(sub.trackIndex).label
                        fmtLabel.equals(targetAutoLabel, ignoreCase = true) ||
                            sub.label.equals(targetAutoLabel, ignoreCase = true)
                    }
                    if (matchedSub != null) {
                        pendingAutoSelectSubtitleLabel = null
                        hasManualSubtitleSelection = true
                        areSubtitlesOff = false
                        player.trackSelectionParameters = player.trackSelectionParameters
                            .buildUpon()
                            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                            .setOverrideForType(
                                TrackSelectionOverride(matchedSub.group.mediaTrackGroup, matchedSub.trackIndex)
                            )
                            .build()
                        Log.d("FalconTV", "Auto-selected newly attached external subtitle: ${matchedSub.label}")
                    } else {
                        areSubtitlesOff = player.trackSelectionParameters.disabledTrackTypes.contains(C.TRACK_TYPE_TEXT) ||
                            parsedSubs.none { it.isSelected }
                    }
                } else {
                    val shouldKeepSubtitlesDisabled =
                        !SubtitleControlsHelper.isSubtitlesAlwaysOn(context, latestPlaybackSettings) &&
                            !hasManualSubtitleSelection &&
                            !smartRewindTempSubtitleActive
                    if (shouldKeepSubtitlesDisabled) {
                        areSubtitlesOff = true
                        if (!player.trackSelectionParameters.disabledTrackTypes.contains(C.TRACK_TYPE_TEXT) ||
                            parsedSubs.any { it.isSelected }
                        ) {
                            player.trackSelectionParameters = player.trackSelectionParameters
                                .buildUpon()
                                .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
                                .clearOverridesOfType(C.TRACK_TYPE_TEXT)
                                .build()
                        }
                    } else {
                        areSubtitlesOff = player.trackSelectionParameters.disabledTrackTypes.contains(C.TRACK_TYPE_TEXT) ||
                            parsedSubs.none { it.isSelected }
                    }
                }

                val maxAvailableTrackTier = sortedVideos.maxOfOrNull { it.effectiveTier } ?: 0
                val selectedAudioLabel = parsedAudios.firstOrNull { it.isSelected }?.label.orEmpty()

                // Fallback resolution report if videoSize hasn't fired yet; always report maxAvailableTrackTier
                // so background 1080p scan is skipped/cancelled immediately when current stream already carries >= 1080p.
                if (activeVideoHeight <= 0) {
                    val selectedVideo = firstSelectedVideo ?: sortedVideos.firstOrNull()
                    if (selectedVideo != null && (selectedVideo.height > 0 || selectedVideo.width > 0)) {
                        activeVideoWidth = selectedVideo.width
                        activeVideoHeight = selectedVideo.height
                    }
                }
                if (activeVideoHeight > 0 || activeVideoWidth > 0 || maxAvailableTrackTier > 0) {
                    latestOnVideoQualityDetected(
                        activeVideoWidth,
                        activeVideoHeight,
                        maxAvailableTrackTier,
                        selectedAudioLabel
                    )
                }

                Log.d(
                    "FalconTV",
                    "Tracks updated: video=${parsedVideos.size} (maxTier=${maxAvailableTrackTier}p) audio=${parsedAudios.size} (${parsedAudios.joinToString { it.label }}) subs=${parsedSubs.size}"
                )
            }

            override fun onVideoSizeChanged(videoSize: VideoSize) {
                Log.d("FalconTV", "Player video size: ${videoSize.width}x${videoSize.height}")
                if (videoSize.height > 0) {
                    activeVideoWidth = videoSize.width
                    activeVideoHeight = videoSize.height
                    val maxTrackTier = videoQualities.maxOfOrNull { it.effectiveTier } ?: 0
                    val selectedAudioLabel = audioTracks.firstOrNull { it.isSelected }?.label.orEmpty()
                    latestOnVideoQualityDetected(
                        videoSize.width,
                        videoSize.height,
                        maxTrackTier,
                        selectedAudioLabel
                    )
                }
            }

            override fun onRenderedFirstFrame() {
                hasRenderedFirstFrame = true
            }

            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }

            override fun onAudioSessionIdChanged(audioSessionId: Int) {
                activeAudioSessionId = audioSessionId
            }

            override fun onCues(cueGroup: CueGroup) {
                if (!areSubtitlesOff) {
                    embeddedCueDelayBuffer.onRawCues(
                        playbackPosMs = player.currentPosition.coerceAtLeast(0L),
                        cues = cueGroup.cues
                    )
                }
            }

            override fun onPositionDiscontinuity(
                oldPosition: Player.PositionInfo,
                newPosition: Player.PositionInfo,
                reason: Int
            ) {
                if (reason == Player.DISCONTINUITY_REASON_SEEK ||
                    reason == Player.DISCONTINUITY_REASON_SEEK_ADJUSTMENT
                ) {
                    embeddedCueDelayBuffer.onSeek()
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                Log.e("FalconTV", "Player error: ${error.errorCodeName}", error)
                val failedUrl = itemForMeta.streamUrl.ifBlank { resolvedStreamUrl }

                // Emniyet Kuralı 1 (Otomatik Rollback):
                // Tek-decoder 1080p geçişi oynatma hatası (403/timeout/decoder) verirse kullanıcıyı hata ekranında
                // bırakma; otomatik olarak önceki çalışan akışa konum, harici altyazı ve oynatma hızıyla geri dön.
                val upgradeGuard = activeUpgradeRollbackGuard
                if (upgradeGuard != null && failedUrl == upgradeGuard.upgrade.mediaItem.streamUrl) {
                    Log.w(
                        "FalconTV",
                        "1080p upgrade failed (${error.errorCodeName}) on ${upgradeGuard.upgrade.providerName}; rolling back seamlessly to previous working stream."
                    )
                    rollbackExecutionSignal++
                    return
                }

                val normalizedMetaHeaders = StreamPlaybackUtils.normalizeHeadersForMediaItem(itemForMeta)
                val httpStatusCode = StreamPlaybackUtils.extractHttpStatusCode(error)
                val isTimeout = StreamPlaybackUtils.isTimeoutFailure(error)
                val hardReject = isHardHttpRejection(error)
                val needsCacheRefresh = itemForMeta.isFromCache &&
                    StreamPlaybackUtils.shouldRefreshCachedStream(httpStatusCode, isTimeout)

                StreamPlaybackUtils.logSourceFailure(
                    stage = "ExoPlayer",
                    sourceLabel = itemForMeta.category.ifBlank { itemForMeta.title },
                    targetUrl = failedUrl,
                    referer = normalizedMetaHeaders.referer,
                    error = error,
                    explicitHttpCode = httpStatusCode,
                    extraDetail = "fromCache=${itemForMeta.isFromCache} | activeSourceId=${itemForMeta.activeSourceId ?: "(none)"}"
                )

                // Canlı TV yayın hatasında sonsuz dolumda kalma; dolumu anında durdur ve
                // Sonraki Kanal / Kanal Listesi / Tekrar Dene seçeneklerini göster.
                if (latestIsLiveTv) {
                    recoveryJob?.cancel()
                    autoFailoverBanner = null
                    isBuffering = false
                    showFillLoadingOverlay = false
                    errorMessage = formatPlaybackErrorMessage(error)
                    return
                }

                // 1) Silent 1-shot auto-recovery at current timestamp for non-timeout transient mid-stream drops
                if (!hardReject && !needsCacheRefresh && !isTimeout &&
                    failedUrl.isNotBlank() && autoRetryAttemptedForUrl != failedUrl
                ) {
                    autoRetryAttemptedForUrl = failedUrl
                    isBuffering = true
                    errorMessage = null
                    Log.w("FalconTV", "Auto-recovering stream after transient ${error.errorCodeName} at ${currentPositionMs}ms")
                    retryTrigger++
                    return
                }

                // 2) Full recovery pipeline: one-shot cache refresh -> other embed servers -> other enabled site providers
                if (recoveryJob?.isActive == true) return
                val curActiveId = latestMediaItem.activeSourceId
                if (!curActiveId.isNullOrBlank() && curActiveId !in failedSourceIds && !needsCacheRefresh) {
                    failedSourceIds.add(curActiveId)
                }
                val resumePos = currentPositionMs.coerceAtLeast(latestMediaItem.startPositionMs)
                isBuffering = true
                errorMessage = null
                recoveryJob = recoveryScope.launch {
                    val recoveryResult = latestOnPlaybackErrorRecovery(
                        latestMediaItem,
                        resumePos,
                        httpStatusCode,
                        isTimeout
                    ) { banner ->
                        autoFailoverBanner = banner
                    }
                    when (recoveryResult) {
                        is PlaybackRecoveryResult.Switched -> {
                            if (recoveryResult.newStreamUrl == failedUrl) {
                                retryTrigger++
                            }
                        }
                        PlaybackRecoveryResult.Exhausted -> {
                            autoFailoverBanner = null
                            errorMessage = formatPlaybackErrorMessage(error)
                            isBuffering = false
                        }
                    }
                }
            }
        }
        player.addListener(listener)
        return listener
    }

    fun buildMediaSourceForStream(
        item: MediaItem,
        streamUrl: String
    ): MediaSource {
        PlayerNetworkPool.prewarmUrl(streamUrl)
        val normalizedHeaders = StreamPlaybackUtils.normalizeHeadersForMediaItem(item)
        val ua = normalizedHeaders.userAgent
        val reqHeaders = normalizedHeaders.requestHeaders

        val defaultHttpDataSourceFactory = DefaultHttpDataSource.Factory()
            .setUserAgent(ua)
            .setDefaultRequestProperties(reqHeaders)
            .setAllowCrossProtocolRedirects(true)
            .setConnectTimeoutMs(20_000)
            .setReadTimeoutMs(20_000)

        val dohOkHttpDataSourceFactory = OkHttpDataSource.Factory(PlayerNetworkPool.mediaClient).apply {
            setUserAgent(ua)
            if (reqHeaders.isNotEmpty()) {
                setDefaultRequestProperties(reqHeaders)
            }
        }

        val subtitleDefaultHttpFactory = DefaultHttpDataSource.Factory()
            .setUserAgent(ua)
            .setDefaultRequestProperties(reqHeaders)
            .setAllowCrossProtocolRedirects(true)
            .setConnectTimeoutMs(15_000)
            .setReadTimeoutMs(15_000)

        val subtitleDohOkHttpFactory = OkHttpDataSource.Factory(PlayerNetworkPool.subtitleClient).apply {
            setUserAgent(ua)
            if (reqHeaders.isNotEmpty()) {
                setDefaultRequestProperties(reqHeaders)
            }
        }

        val subtitleHttpDataSourceFactory = DataSource.Factory {
            RoutingHttpDataSource(subtitleDefaultHttpFactory, subtitleDohOkHttpFactory)
        }

        val baseDataSourceFactory = DataSource.Factory {
            TsSyncStrippingDataSource(
                RoutingHttpDataSource(defaultHttpDataSourceFactory, dohOkHttpDataSourceFactory)
            )
        }

        val dataSourceFactory = androidx.media3.datasource.cache.CacheDataSource.Factory()
            .setCache(FalconDownloadManager.getCache(context))
            .setUpstreamDataSourceFactory(baseDataSourceFactory)
            .setCacheWriteDataSinkFactory(null)
            .setFlags(androidx.media3.datasource.cache.CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR)

        val isHlsStream = streamUrl.contains(".m3u8", ignoreCase = true) ||
            streamUrl.contains("/m3u8", ignoreCase = true) ||
            streamUrl.contains("/m8/", ignoreCase = true) ||
            streamUrl.contains("master.txt", ignoreCase = true) ||
            streamUrl.contains("junior.txt", ignoreCase = true) ||
            streamUrl.contains("/embed/sheila/", ignoreCase = true) ||
            streamUrl.contains("/api/stream.php", ignoreCase = true) ||
            streamUrl.contains("/hls/", ignoreCase = true) ||
            streamUrl.contains("/hls2/", ignoreCase = true) ||
            (streamUrl.contains("vixolity", ignoreCase = true) &&
                streamUrl.contains("/vs/", ignoreCase = true))

        val targetAutoLabel = pendingAutoSelectSubtitleLabel
        val allowAutoSelectSubtitles = !targetAutoLabel.isNullOrBlank() ||
            (SubtitleControlsHelper.isSubtitlesAlwaysOn(context, latestPlaybackSettings) && !areSubtitlesOff)
        val subtitleConfigs = item.subtitles.mapIndexedNotNull { index, sub ->
            try {
                val path = sub.url.lowercase().substringBefore('?').substringBefore('#')
                val mimeType = sub.mimeType ?: when {
                    path.endsWith(".srt") -> MimeTypes.APPLICATION_SUBRIP
                    else -> MimeTypes.TEXT_VTT
                }
                val isPreferredSub = when {
                    !targetAutoLabel.isNullOrBlank() -> sub.label.equals(targetAutoLabel, ignoreCase = true)
                    !allowAutoSelectSubtitles -> false
                    else -> when (latestPlaybackSettings.preferredSubtitleLanguage) {
                        SubtitleLanguagePreference.TURKISH -> sub.language.equals("tr", ignoreCase = true)
                        SubtitleLanguagePreference.ORIGINAL -> sub.language.equals("en", ignoreCase = true) ||
                            !sub.language.equals("tr", ignoreCase = true)
                    }
                }
                ExoMediaItem.SubtitleConfiguration.Builder(Uri.parse(sub.url))
                    .setId("${SubtitleControlsHelper.EXTERNAL_SUBTITLE_TRACK_ID_PREFIX}$index")
                    .setMimeType(mimeType)
                    .setLanguage(sub.language)
                    .setLabel(sub.label)
                    .setSelectionFlags(if (isPreferredSub) C.SELECTION_FLAG_DEFAULT else 0)
                    .build()
            } catch (_: Exception) {
                null
            }
        }

        val loadErrorHandlingPolicy = ResilientLoadErrorHandlingPolicy()

        fun mergeGracefulSubtitles(primarySource: MediaSource): MediaSource {
            if (subtitleConfigs.isEmpty()) return primarySource
            val subtitleParserFactory = DefaultSubtitleParserFactory()
            val subtitleBaseDataSourceFactory = DefaultDataSource.Factory(context, subtitleHttpDataSourceFactory)
            val subtitleDataSourceFactory = DataSource.Factory {
                GracefulSubtitleDataSource(subtitleBaseDataSourceFactory.createDataSource())
            }
            val sources = mutableListOf<MediaSource>(primarySource)
            for (subConfig in subtitleConfigs) {
                val format = Format.Builder()
                    .setSampleMimeType(subConfig.mimeType)
                    .setLanguage(subConfig.language)
                    .setSelectionFlags(subConfig.selectionFlags)
                    .setRoleFlags(subConfig.roleFlags)
                    .setLabel(subConfig.label)
                    .setId(subConfig.id)
                    .build()
                if (subtitleParserFactory.supportsFormat(format)) {
                    val extractorsFactory = ExtractorsFactory {
                        arrayOf<Extractor>(SubtitleExtractor(subtitleParserFactory.create(format), format))
                    }
                    val subSource = ProgressiveMediaSource.Factory(subtitleDataSourceFactory, extractorsFactory)
                        .createMediaSource(ExoMediaItem.fromUri(subConfig.uri))
                    sources.add(subSource)
                }
            }
            return if (sources.size > 1) MergingMediaSource(*sources.toTypedArray()) else primarySource
        }

        return if (isHlsStream) {
            val hlsItemBuilder = ExoMediaItem.Builder()
                .setUri(Uri.parse(streamUrl))
                .setMimeType(MimeTypes.APPLICATION_M3U8)
            if (isLiveTv) {
                hlsItemBuilder.setLiveConfiguration(
                    ExoMediaItem.LiveConfiguration.Builder()
                        .setTargetOffsetMs(2_000L)
                        .setMinOffsetMs(1_000L)
                        .setMaxOffsetMs(6_000L)
                        .build()
                )
            }
            val primaryHlsSource = HlsMediaSource.Factory(dataSourceFactory)
                .setLoadErrorHandlingPolicy(loadErrorHandlingPolicy)
                .setAllowChunklessPreparation(true)
                .createMediaSource(hlsItemBuilder.build())
            mergeGracefulSubtitles(primaryHlsSource)
        } else {
            val exoMediaItem = ExoMediaItem.Builder()
                .setUri(Uri.parse(streamUrl))
                .build()
            val primarySource = DefaultMediaSourceFactory(dataSourceFactory)
                .setLoadErrorHandlingPolicy(loadErrorHandlingPolicy)
                .createMediaSource(exoMediaItem)
            mergeGracefulSubtitles(primarySource)
        }
    }

    fun buildConfiguredExoPlayer(
        item: MediaItem,
        streamUrl: String,
        startPositionMs: Long,
        muted: Boolean = false
    ): ExoPlayer {
        Log.d(
            "FalconTV",
            "VideoPlayer preparing stream: $streamUrl (live=$isLiveTv, muted=$muted, startMs=$startPositionMs, subs=${item.subtitles.size}, sources=${item.sourceOptions.size})"
        )
        val mediaSource = buildMediaSourceForStream(item, streamUrl)

        val initialBitrateEstimate = when (latestPlaybackSettings.videoQuality) {
            VideoQualityPreference.HIGHEST -> 10_000_000L
            VideoQualityPreference.LOW -> 1_200_000L
            VideoQualityPreference.AUTO -> 4_800_000L
        }
        val bandwidthMeter = DefaultBandwidthMeter.Builder(context)
            .setInitialBitrateEstimate(initialBitrateEstimate)
            .build()

        val adaptiveTrackSelectionFactory = AdaptiveTrackSelection.Factory(
            /* minDurationForQualityIncreaseMs = */ 2_500,
            /* maxDurationForQualityDecreaseMs = */ AdaptiveTrackSelection.DEFAULT_MAX_DURATION_FOR_QUALITY_DECREASE_MS,
            /* minDurationToRetainAfterDiscardMs = */ AdaptiveTrackSelection.DEFAULT_MIN_DURATION_TO_RETAIN_AFTER_DISCARD_MS,
            /* bandwidthFraction = */ 0.85f
        )

        val trackSelector = DefaultTrackSelector(context, adaptiveTrackSelectionFactory).apply {
            val paramsBuilder = buildUponParameters()
                .clearViewportSizeConstraints()
                .setExceedAudioConstraintsIfNecessary(true)
                .setExceedRendererCapabilitiesIfNecessary(true)

            when (latestPlaybackSettings.preferredAudioLanguage) {
                AudioLanguagePreference.TURKISH -> paramsBuilder.setPreferredAudioLanguages("tr", "tur", "tr-TR")
                AudioLanguagePreference.ORIGINAL -> paramsBuilder.setPreferredAudioLanguages("en", "eng", "und")
            }

            val subtitlesAlwaysOn = SubtitleControlsHelper.isSubtitlesAlwaysOn(context, latestPlaybackSettings)
            val disableTextOnStart = (!subtitlesAlwaysOn &&
                !hasManualSubtitleSelection &&
                pendingAutoSelectSubtitleLabel.isNullOrBlank()) ||
                (hasManualSubtitleSelection && areSubtitlesOff && pendingAutoSelectSubtitleLabel.isNullOrBlank())

            if (disableTextOnStart) {
                paramsBuilder
                    .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
                    .clearOverridesOfType(C.TRACK_TYPE_TEXT)
            } else {
                paramsBuilder.setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                when (latestPlaybackSettings.preferredSubtitleLanguage) {
                    SubtitleLanguagePreference.TURKISH -> paramsBuilder.setPreferredTextLanguages("tr", "tur", "tr-TR")
                    SubtitleLanguagePreference.ORIGINAL -> paramsBuilder.setPreferredTextLanguages("en", "eng")
                }
            }

            applyVideoQualityPreference(paramsBuilder, latestPlaybackSettings.videoQuality)

            setParameters(paramsBuilder)
        }
        val renderersFactory = DefaultRenderersFactory(context)
            .setEnableDecoderFallback(true)

        // Balanced fast-start LoadControl: fast first frame + smooth 2-3s ABR climb without stressing Fire TV Stick RAM.
        val loadControl = when {
            isLowRamDevice && isLiveTv -> {
                DefaultLoadControl.Builder()
                    .setBufferDurationsMs(
                        /* minBufferMs = */ 6_000,
                        /* maxBufferMs = */ 16_000,
                        /* bufferForPlaybackMs = */ 400,
                        /* bufferForPlaybackAfterRebufferMs = */ 1_200
                    )
                    .setTargetBufferBytes(14 * 1024 * 1024)
                    .setPrioritizeTimeOverSizeThresholds(false)
                    .setBackBuffer(0, false)
                    .build()
            }
            isLowRamDevice -> {
                DefaultLoadControl.Builder()
                    .setBufferDurationsMs(
                        /* minBufferMs = */ 12_000,
                        /* maxBufferMs = */ 24_000,
                        /* bufferForPlaybackMs = */ 1_200,
                        /* bufferForPlaybackAfterRebufferMs = */ 2_500
                    )
                    .setTargetBufferBytes(16 * 1024 * 1024)
                    .setPrioritizeTimeOverSizeThresholds(false)
                    .setBackBuffer(0, false)
                    .build()
            }
            isLiveTv -> {
                DefaultLoadControl.Builder()
                    .setBufferDurationsMs(
                        /* minBufferMs = */ 8_000,
                        /* maxBufferMs = */ 28_000,
                        /* bufferForPlaybackMs = */ 350,
                        /* bufferForPlaybackAfterRebufferMs = */ 1_000
                    )
                    .setTargetBufferBytes(32 * 1024 * 1024)
                    .setPrioritizeTimeOverSizeThresholds(true)
                    .setBackBuffer(0, false)
                    .build()
            }
            else -> {
                DefaultLoadControl.Builder()
                    .setBufferDurationsMs(
                        /* minBufferMs = */ 15_000,
                        /* maxBufferMs = */ 35_000,
                        /* bufferForPlaybackMs = */ 1_200,
                        /* bufferForPlaybackAfterRebufferMs = */ 2_500
                    )
                    .setTargetBufferBytes(32 * 1024 * 1024)
                    .setPrioritizeTimeOverSizeThresholds(true)
                    .build()
            }
        }

        return ExoPlayer.Builder(context, renderersFactory)
            .setTrackSelector(trackSelector)
            .setBandwidthMeter(bandwidthMeter)
            .setLoadControl(loadControl)
            .build().apply {
                if (muted) volume = 0f
                if (startPositionMs > 0L) {
                    setMediaSource(mediaSource, startPositionMs)
                } else {
                    setMediaSource(mediaSource)
                }
                prepare()
                playWhenReady = true
            }
    }

    // Active ExoPlayer state so seamless background quality upgrades can swap instances in 1 frame
    var activeExoPlayer by remember { mutableStateOf<ExoPlayer?>(null) }
    var activeStreamUrl by remember { mutableStateOf("") }
    var lastAppliedRemoteCastSeekNonce by remember { mutableLongStateOf(0L) }
    LaunchedEffect(remoteCastSeekRequest, activeExoPlayer) {
        val req = remoteCastSeekRequest ?: return@LaunchedEffect
        val player = activeExoPlayer ?: return@LaunchedEffect
        if (req.first <= lastAppliedRemoteCastSeekNonce) return@LaunchedEffect
        lastAppliedRemoteCastSeekNonce = req.first
        val targetPos = req.second.coerceAtLeast(0L)
        currentPositionMs = targetPos
        player.seekTo(targetPos)
        player.playWhenReady = true
    }
    var lastAppliedRetry by remember { mutableIntStateOf(-1) }
    var lastAppliedBackgroundRestore by remember { mutableIntStateOf(0) }
    var lastAppliedSubtitles by remember { mutableStateOf<List<SubtitleTrack>>(emptyList()) }
    var lastAppliedHeaders by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    var lastAppliedMediaId by remember { mutableStateOf("") }
    var activeListener by remember { mutableStateOf<Player.Listener?>(null) }

    // Create/replace primary player on initial load, manual source switch, external subtitle attach, explicit retry, or ON_START restore.
    // Reuses the active ExoPlayer + hardware MediaCodec pipeline on fast channel/source switches instead of tearing down & reallocating.
    LaunchedEffect(
        resolvedStreamUrl,
        mediaItem.headers,
        mediaItem.subtitles,
        retryTrigger,
        backgroundRestoreTrigger,
        isStoppedInBackground
    ) {
        if (isStoppedInBackground) {
            return@LaunchedEffect
        }
        if (resolvedStreamUrl.isBlank()) {
            hasReachedReady = false
            hasRenderedFirstFrame = false
            isBuffering = true
            errorMessage = null
            activeExoPlayer?.let { p ->
                activeListener?.let { p.removeListener(it) }
                activeListener = null
                p.stop()
                p.clearMediaItems()
            }
            activeStreamUrl = ""
            return@LaunchedEffect
        }
        val isRestoringFromBackground = activeExoPlayer == null &&
            backgroundRestoreTrigger > lastAppliedBackgroundRestore
        if (activeExoPlayer != null &&
            activeStreamUrl == resolvedStreamUrl &&
            lastAppliedRetry == retryTrigger &&
            lastAppliedSubtitles == mediaItem.subtitles &&
            lastAppliedHeaders == mediaItem.headers &&
            !isRestoringFromBackground
        ) {
            return@LaunchedEffect
        }
        val previousPlayer = activeExoPlayer
        val previousListener = activeListener
        val isSubtitleReload = activeExoPlayer != null &&
            activeStreamUrl == resolvedStreamUrl &&
            lastAppliedSubtitles != mediaItem.subtitles
        val isHeaderRefreshReload = activeExoPlayer != null &&
            activeStreamUrl == resolvedStreamUrl &&
            lastAppliedHeaders != mediaItem.headers
        val isExplicitRetry = retryTrigger != lastAppliedRetry && lastAppliedRetry >= 0

        hasReachedReady = false
        hasRenderedFirstFrame = false
        isBuffering = true
        errorMessage = null
        activeVideoWidth = 0
        activeVideoHeight = 0
        if (activeStreamUrl != resolvedStreamUrl) {
            visibleUpgradePrompt = null
            activeUpgradeRollbackGuard = null
        }

        val resumePosOnRebuild = when {
            isRestoringFromBackground && activeStreamUrl == resolvedStreamUrl -> {
                savedBackgroundPositionMs.coerceAtLeast(latestMediaItem.startPositionMs)
            }
            activeStreamUrl == resolvedStreamUrl && (retryTrigger > 0 || isSubtitleReload || isHeaderRefreshReload) -> {
                (previousPlayer?.currentPosition ?: currentPositionMs).coerceAtLeast(latestMediaItem.startPositionMs)
            }
            else -> latestMediaItem.startPositionMs
        }
        val wasPlayingBeforeRebuild = if (isRestoringFromBackground) {
            wasPlayingBeforeBackground
        } else {
            previousPlayer?.playWhenReady ?: true
        }

        val canReuseExistingPlayer = previousPlayer != null &&
            !isRestoringFromBackground &&
            !isExplicitRetry &&
            !isHeaderRefreshReload &&
            previousPlayer.playerError == null

        if (canReuseExistingPlayer) {
            Log.d("FalconTV", "Fast ExoPlayer reuse for stream switch: $resolvedStreamUrl")
            previousListener?.let { previousPlayer.removeListener(it) }
            val isNewStreamUrl = activeStreamUrl != resolvedStreamUrl
            val isNewMediaItem = lastAppliedMediaId != latestMediaItem.id
            if (isNewStreamUrl || isNewMediaItem) {
                embeddedCueDelayBuffer.resetAll()
            }
            if (isNewMediaItem) {
                subtitleDelayMs = 0L
                val alwaysOn = SubtitleControlsHelper.isSubtitlesAlwaysOn(context, latestPlaybackSettings)
                val disableText = !alwaysOn && !hasManualSubtitleSelection && pendingAutoSelectSubtitleLabel.isNullOrBlank()
                areSubtitlesOff = disableText
                val textParams = previousPlayer.trackSelectionParameters
                    .buildUpon()
                    .clearOverridesOfType(C.TRACK_TYPE_TEXT)
                    .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, disableText)
                if (!disableText) {
                    when (latestPlaybackSettings.preferredSubtitleLanguage) {
                        SubtitleLanguagePreference.TURKISH -> textParams.setPreferredTextLanguages("tr", "tur", "tr-TR")
                        SubtitleLanguagePreference.ORIGINAL -> textParams.setPreferredTextLanguages("en", "eng")
                    }
                }
                previousPlayer.trackSelectionParameters = textParams.build()
            }
            if (isNewStreamUrl) {
                hasManualQualityOverride = false
                isAutoQuality = latestPlaybackSettings.videoQuality == VideoQualityPreference.AUTO
                val resetParams = previousPlayer.trackSelectionParameters
                    .buildUpon()
                    .clearOverridesOfType(C.TRACK_TYPE_VIDEO)
                applyVideoQualityPreference(resetParams, latestPlaybackSettings.videoQuality)
                previousPlayer.trackSelectionParameters = resetParams.build()
            } else if (!hasManualQualityOverride) {
                val refreshedParams = previousPlayer.trackSelectionParameters.buildUpon()
                applyVideoQualityPreference(refreshedParams, latestPlaybackSettings.videoQuality)
                previousPlayer.trackSelectionParameters = refreshedParams.build()
            }
            val nextMediaSource = buildMediaSourceForStream(latestMediaItem, resolvedStreamUrl)
            previousPlayer.stop()
            previousPlayer.clearMediaItems()
            if (resumePosOnRebuild > 0L) {
                previousPlayer.setMediaSource(nextMediaSource, resumePosOnRebuild)
            } else {
                previousPlayer.setMediaSource(nextMediaSource)
            }
            previousPlayer.playbackParameters = PlaybackParameters(playbackSpeed)
            previousPlayer.playWhenReady = wasPlayingBeforeRebuild
            val listener = attachPlayerListener(previousPlayer, latestMediaItem)
            previousPlayer.prepare()

            activeStreamUrl = resolvedStreamUrl
            lastAppliedRetry = retryTrigger
            lastAppliedBackgroundRestore = backgroundRestoreTrigger
            lastAppliedSubtitles = mediaItem.subtitles
            lastAppliedHeaders = mediaItem.headers
            lastAppliedMediaId = latestMediaItem.id
            activeListener = listener
            activeExoPlayer = previousPlayer
        } else {
            if (activeStreamUrl != resolvedStreamUrl) {
                hasManualQualityOverride = false
                isAutoQuality = latestPlaybackSettings.videoQuality == VideoQualityPreference.AUTO
            }
            if (lastAppliedMediaId != latestMediaItem.id) {
                embeddedCueDelayBuffer.resetAll()
                subtitleDelayMs = 0L
            }
            val newPlayer = buildConfiguredExoPlayer(
                item = latestMediaItem,
                streamUrl = resolvedStreamUrl,
                startPositionMs = resumePosOnRebuild
            )
            newPlayer.playbackParameters = PlaybackParameters(playbackSpeed)
            newPlayer.playWhenReady = wasPlayingBeforeRebuild
            val listener = attachPlayerListener(newPlayer, latestMediaItem)

            activeStreamUrl = resolvedStreamUrl
            lastAppliedRetry = retryTrigger
            lastAppliedBackgroundRestore = backgroundRestoreTrigger
            lastAppliedSubtitles = mediaItem.subtitles
            lastAppliedHeaders = mediaItem.headers
            lastAppliedMediaId = latestMediaItem.id
            activeListener = listener
            activeExoPlayer = newPlayer

            if (previousPlayer != null) {
                previousListener?.let { previousPlayer.removeListener(it) }
                previousPlayer.release()
            }
        }
    }

    // Load & parse external SRT/VTT cues whenever an external subtitle track is active so
    // timestamp offset adjustments apply instantaneously without rebuffering or losing position.
    LaunchedEffect(activeExternalSubtitleUrl, mediaItem.headers, mediaItem.userAgent, mediaItem.referer, mediaItem.origin) {
        val url = activeExternalSubtitleUrl
        if (url.isNullOrBlank()) {
            parsedExternalSubtitleCues = emptyList()
            return@LaunchedEffect
        }
        val normalizedHeaders = StreamPlaybackUtils.normalizeHeadersForMediaItem(latestMediaItem)
        val loaded = SubtitleControlsHelper.loadExternalSubtitleCues(
            context = context,
            subtitleUrl = url,
            headers = normalizedHeaders.requestHeaders,
            userAgent = normalizedHeaders.userAgent,
            httpClient = PlayerNetworkPool.subtitleClient
        )
        parsedExternalSubtitleCues = loaded
    }

    // Synchronize delayed/shifted subtitle cues (external SRT/VTT or embedded cue buffer) with playback position.
    LaunchedEffect(
        activeExoPlayer,
        useCustomDelayedSubtitleOverlay,
        subtitleDelayMs,
        parsedExternalSubtitleCues,
        activeExternalSubtitleUrl
    ) {
        if (!useCustomDelayedSubtitleOverlay) {
            activeDelayedTextLines = emptyList()
            activeDelayedEmbeddedCues = emptyList()
            return@LaunchedEffect
        }
        while (isActive) {
            val posMs = (activeExoPlayer?.currentPosition ?: currentPositionMs).coerceAtLeast(0L)
            if (parsedExternalSubtitleCues.isNotEmpty()) {
                val lines = SubtitleControlsHelper.findActiveExternalCues(
                    cues = parsedExternalSubtitleCues,
                    playbackPosMs = posMs,
                    delayMs = subtitleDelayMs
                )
                if (activeDelayedTextLines != lines) {
                    activeDelayedTextLines = lines
                }
                if (activeDelayedEmbeddedCues.isNotEmpty()) {
                    activeDelayedEmbeddedCues = emptyList()
                }
            } else {
                val cues = embeddedCueDelayBuffer.resolveCuesForPosition(
                    playbackPosMs = posMs,
                    delayMs = subtitleDelayMs
                )
                if (activeDelayedTextLines.isNotEmpty()) {
                    activeDelayedTextLines = emptyList()
                }
                if (activeDelayedEmbeddedCues != cues) {
                    activeDelayedEmbeddedCues = cues
                }
            }
            delay(60L)
        }
    }

    // Keep native SubtitleView hidden when custom time-shifted subtitle overlay is active to prevent duplicate rendering.
    LaunchedEffect(playerViewRef, useCustomDelayedSubtitleOverlay, subtitleBottomPaddingFraction, livePlaybackSettings) {
        val subView = playerViewRef?.subtitleView ?: return@LaunchedEffect
        subView.visibility = if (useCustomDelayedSubtitleOverlay) {
            android.view.View.INVISIBLE
        } else {
            android.view.View.VISIBLE
        }
        applySubtitleStyleToView(subView, livePlaybackSettings, subtitleBottomPaddingFraction)
    }

    // Bind Dialogue Boost Equalizer/LoudnessEnhancer to ExoPlayer's audioSessionId
    LaunchedEffect(activeExoPlayer, activeAudioSessionId, isDialogueBoostEnabled) {
        val player = activeExoPlayer
        if (player == null) {
            dialogueBoostController.release()
            return@LaunchedEffect
        }
        val resolvedSessionId = if (activeAudioSessionId != C.AUDIO_SESSION_ID_UNSET) {
            activeAudioSessionId
        } else {
            player.audioSessionId
        }
        if (resolvedSessionId != C.AUDIO_SESSION_ID_UNSET && resolvedSessionId != activeAudioSessionId) {
            activeAudioSessionId = resolvedSessionId
        }
        dialogueBoostController.apply(resolvedSessionId, isDialogueBoostEnabled)
    }

    // "Ne Dedi?" 15 saniye sonra geçici altyazıyı otomatik kapat
    LaunchedEffect(smartRewindTempSubtitleActive, smartRewindResetNonce, mediaItem.id) {
        if (!smartRewindTempSubtitleActive) return@LaunchedEffect
        delay(15_000L)
        if (smartRewindTempSubtitleActive) {
            smartRewindTempSubtitleActive = false
            areSubtitlesOff = true
            activeExoPlayer?.let { p ->
                p.trackSelectionParameters = p.trackSelectionParameters
                    .buildUpon()
                    .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
                    .clearOverridesOfType(C.TRACK_TYPE_TEXT)
                    .build()
            }
        }
    }

    // Apply saved PlaybackSettings.videoQuality live if user hasn't manually locked a track in-player
    LaunchedEffect(playbackSettings.videoQuality, activeExoPlayer) {
        val p = activeExoPlayer ?: return@LaunchedEffect
        if (!hasManualQualityOverride) {
            isAutoQuality = playbackSettings.videoQuality == VideoQualityPreference.AUTO
            val updatedParams = p.trackSelectionParameters
                .buildUpon()
                .clearOverridesOfType(C.TRACK_TYPE_VIDEO)
            applyVideoQualityPreference(updatedParams, playbackSettings.videoQuality)
            p.trackSelectionParameters = updatedParams.build()
        }
    }

    /**
     * Fire TV Stick RAM dostu tek-decoder (`canReuseExistingPlayer`) 1080p kaynak geçişi:
     * Çift MediaCodec açmadan mevcut ExoPlayer örneğini yeniden kullanır; currentPosition,
     * harici altyazılar ve oynatma hızını korur. Geçiş öncesi otomatik Rollback koruması kurar.
     */
    fun executeSingleDecoder1080pSwitch(
        upgrade: PendingQualityUpgrade,
        showAutoToast: Boolean
    ) {
        val player = activeExoPlayer ?: run {
            latestOnSeamlessQualityUpgradeFailed(upgrade)
            return
        }
        val targetUrl = upgrade.mediaItem.streamUrl
        if (targetUrl.isBlank() || targetUrl == activeStreamUrl) {
            latestOnSeamlessQualityUpgradeFailed(upgrade)
            return
        }

        val livePos = player.currentPosition.coerceAtLeast(currentPositionMs).coerceAtLeast(0L)
        val wasPlaying = player.playWhenReady
        val savedSpeed = playbackSpeed
        val selectedSubLabel = subtitleTracks.firstOrNull { it.isSelected }?.label
        val previousMediaSnapshot = latestMediaItem
        val previousUrlSnapshot = activeStreamUrl

        val mergedSubtitles = (previousMediaSnapshot.subtitles + upgrade.mediaItem.subtitles).distinctBy { it.url }
        val mergedSources = (previousMediaSnapshot.sourceOptions + upgrade.mediaItem.sourceOptions).distinctBy { it.id }
        val targetMedia = upgrade.mediaItem.copy(
            id = previousMediaSnapshot.id,
            title = previousMediaSnapshot.title,
            subtitles = mergedSubtitles,
            sourceOptions = mergedSources,
            startPositionMs = livePos
        )

        activeUpgradeRollbackGuard = ActiveUpgradeRollbackGuard(
            previousMedia = previousMediaSnapshot,
            previousStreamUrl = previousUrlSnapshot,
            upgrade = upgrade,
            fallbackPositionMs = livePos,
            fallbackSpeed = savedSpeed,
            wasPlaying = wasPlaying,
            activeSubtitleLabel = selectedSubLabel
        )
        if (!selectedSubLabel.isNullOrBlank()) {
            pendingAutoSelectSubtitleLabel = selectedSubLabel
        }

        try {
            activeListener?.let { player.removeListener(it) }
            val nextMediaSource = buildMediaSourceForStream(targetMedia, targetUrl)
            player.stop()
            player.clearMediaItems()
            if (livePos > 0L) {
                player.setMediaSource(nextMediaSource, livePos)
            } else {
                player.setMediaSource(nextMediaSource)
            }
            player.playbackParameters = PlaybackParameters(savedSpeed)
            player.playWhenReady = wasPlaying
            val newListener = attachPlayerListener(player, targetMedia)
            player.prepare()

            activeStreamUrl = targetUrl
            lastAppliedSubtitles = mergedSubtitles
            lastAppliedHeaders = targetMedia.headers
            activeListener = newListener
            isBuffering = true
            errorMessage = null
            visibleUpgradePrompt = null
            if (showAutoToast) {
                val qualityLabel = when (upgrade.candidateTier) {
                    5 -> "4K"
                    4 -> "1440p"
                    3 -> "1080p"
                    2 -> "720p"
                    1 -> "480p"
                    else -> "Yüksek Kalite"
                }
                qualityUpgradeToastText = "Daha yüksek kaliteye geçildi ($qualityLabel)"
            }
            latestOnSeamlessQualityUpgradeApplied(upgrade.copy(mediaItem = targetMedia))
            Log.d(
                "FalconTV",
                "Single-decoder 1080p switch initiated: ${upgrade.providerName} at ${livePos}ms (speed=$savedSpeed, subs=${mergedSubtitles.size})"
            )
        } catch (e: Exception) {
            Log.w("FalconTV", "Single-decoder 1080p switch init failed: ${e.message}")
            rollbackExecutionSignal++
        }
    }

    fun executeRollbackToPreviousWorkingStream(guard: ActiveUpgradeRollbackGuard) {
        val player = activeExoPlayer ?: return
        activeUpgradeRollbackGuard = null
        qualityUpgradeToastText = null
        visibleUpgradePrompt = null

        val rollbackPos = currentPositionMs.coerceAtLeast(guard.fallbackPositionMs).coerceAtLeast(0L)
        if (!guard.activeSubtitleLabel.isNullOrBlank()) {
            pendingAutoSelectSubtitleLabel = guard.activeSubtitleLabel
        }
        val restoredSubtitles = (latestMediaItem.subtitles + guard.previousMedia.subtitles).distinctBy { it.url }
        val restoredMedia = guard.previousMedia.copy(subtitles = restoredSubtitles)

        try {
            activeListener?.let { player.removeListener(it) }
            val prevMediaSource = buildMediaSourceForStream(restoredMedia, guard.previousStreamUrl)
            player.stop()
            player.clearMediaItems()
            if (rollbackPos > 0L) {
                player.setMediaSource(prevMediaSource, rollbackPos)
            } else {
                player.setMediaSource(prevMediaSource)
            }
            player.playbackParameters = PlaybackParameters(guard.fallbackSpeed)
            player.playWhenReady = guard.wasPlaying
            val restoredListener = attachPlayerListener(player, restoredMedia)
            player.prepare()

            activeStreamUrl = guard.previousStreamUrl
            lastAppliedSubtitles = restoredSubtitles
            lastAppliedHeaders = restoredMedia.headers
            activeListener = restoredListener
            errorMessage = null
            isBuffering = true
            latestOnQualityUpgradeRollback(restoredMedia, guard.upgrade, rollbackPos)
            Log.d(
                "FalconTV",
                "Rolled back to previous working stream at ${rollbackPos}ms after failed 1080p upgrade (${guard.upgrade.providerName})"
            )
        } catch (e: Exception) {
            Log.e("FalconTV", "Rollback restore error: ${e.message}")
            latestOnQualityUpgradeRollback(guard.previousMedia, guard.upgrade, rollbackPos)
        }
    }

    // Emniyet Kuralı 1: Hatalı 1080p geçişi sonrası anında geri dönüş sinyali
    LaunchedEffect(rollbackExecutionSignal) {
        if (rollbackExecutionSignal <= 0) return@LaunchedEffect
        val guard = activeUpgradeRollbackGuard ?: return@LaunchedEffect
        executeRollbackToPreviousWorkingStream(guard)
    }

    // Emniyet Kuralı 1 (Zaman Aşımı Koruyucusu): Yeni 1080p akış 10 sn içinde STATE_READY olmazsa otomatik rollback
    LaunchedEffect(activeUpgradeRollbackGuard) {
        val guard = activeUpgradeRollbackGuard ?: return@LaunchedEffect
        delay(10_000L)
        if (activeUpgradeRollbackGuard === guard) {
            Log.w(
                "FalconTV",
                "1080p upgrade timed out before STATE_READY (${guard.upgrade.providerName}); rolling back to previous stream."
            )
            executeRollbackToPreviousWorkingStream(guard)
        }
    }

    // 3 saniyelik "1080p kaynağa geçildi" bilgi etiketi zamanlayıcısı
    LaunchedEffect(qualityUpgradeToastText) {
        if (qualityUpgradeToastText != null) {
            delay(3_000L)
            qualityUpgradeToastText = null
        }
    }

    // 10 saniye sonra kendiliğinden kapanan köşe onay çubuğu (kapanırken odağı bozmaz)
    LaunchedEffect(visibleUpgradePrompt?.mediaItem?.streamUrl) {
        val prompt = visibleUpgradePrompt ?: return@LaunchedEffect
        delay(10_000L)
        if (visibleUpgradePrompt?.mediaItem?.streamUrl == prompt.mediaItem.streamUrl) {
            val wasFocused = isUpgradePromptFocused
            visibleUpgradePrompt = null
            isUpgradePromptFocused = false
            if (wasFocused) {
                if (areControlsVisible) {
                    playPauseFocusRequester.safeRequestFocus()
                } else {
                    runCatching { playerRootFocusRequester.requestFocus() }
                }
            }
            latestOnQualityUpgradePromptDismissed()
        }
    }

    // Arka plan 1080p adayı geldiğinde Güvenli Geçiş Kuralını uygula:
    // - SILENT_AUTO_SWITCH (ilk 20 sn + dil + süre <= 5 sn doğrulandı): tek-decoder otomatik geç + 3 sn etiket
    // - PROMPT_USER (20 sn sonrası veya süre/dil belirsiz): odak çalmayan 10 sn köşe onay çubuğu
    LaunchedEffect(pendingQualityUpgrade?.mediaItem?.streamUrl, pendingQualityUpgrade?.decision, isStoppedInBackground) {
        val upgrade = pendingQualityUpgrade ?: run {
            visibleUpgradePrompt = null
            return@LaunchedEffect
        }
        if (isStoppedInBackground || !hasReachedReady) return@LaunchedEffect
        if (upgrade.mediaItem.streamUrl.isBlank() || upgrade.mediaItem.streamUrl == activeStreamUrl) {
            latestOnSeamlessQualityUpgradeFailed(upgrade)
            return@LaunchedEffect
        }
        if (hasManualQualityOverride || latestPlaybackSettings.videoQuality == VideoQualityPreference.LOW) {
            latestOnSeamlessQualityUpgradeFailed(upgrade)
            return@LaunchedEffect
        }

        when (upgrade.decision) {
            QualityUpgradeDecision.SILENT_AUTO_SWITCH -> {
                val livePos = activeExoPlayer?.currentPosition?.coerceAtLeast(0L) ?: currentPositionMs
                if (livePos <= PlayerPlaybackHelper.SILENT_UPGRADE_MAX_POSITION_MS) {
                    executeSingleDecoder1080pSwitch(upgrade, showAutoToast = true)
                } else {
                    // O esnada 20 saniye sınırı geçildiyse izlemeyi bölmeden köşe onay çubuğuna düş
                    visibleUpgradePrompt = upgrade.copy(decision = QualityUpgradeDecision.PROMPT_USER)
                }
            }
            QualityUpgradeDecision.PROMPT_USER -> {
                visibleUpgradePrompt = upgrade
            }
            QualityUpgradeDecision.REJECT -> {
                latestOnSeamlessQualityUpgradeFailed(upgrade)
            }
        }
    }

    // Ticker to update progress position, lightweight telemetry & persist watch progress every 5s
    LaunchedEffect(activeExoPlayer) {
        val player = activeExoPlayer ?: return@LaunchedEffect
        var lastSavedAtMs = 0L
        while (true) {
            val pos = player.currentPosition.coerceAtLeast(0L)
            val dur = player.duration.coerceAtLeast(0L)
            currentPositionMs = pos
            totalDurationMs = dur
            latestOnPlaybackTelemetry(
                pos,
                dur,
                audioTracks.firstOrNull { it.isSelected }?.label.orEmpty()
            )
            if (hasReachedReady && dur > 0L && pos >= 5_000L) {
                val now = System.currentTimeMillis()
                if (now - lastSavedAtMs >= 5_000L) {
                    lastSavedAtMs = now
                    latestOnProgressUpdate(pos, dur)
                }
            }
            delay(500)
        }
    }

    // Persist immediately on pause and trigger top-right quality badge visibility on play/pause
    LaunchedEffect(isPlaying, hasReachedReady) {
        if (hasReachedReady) {
            qualityPulseTrigger++
            if (!isPlaying) {
                val player = activeExoPlayer
                val dur = player?.duration?.coerceAtLeast(0L) ?: 0L
                val pos = player?.currentPosition?.coerceAtLeast(0L) ?: 0L
                if (dur > 0L && pos >= 5_000L) {
                    latestOnProgressUpdate(pos, dur)
                }
            }
        }
    }

    // Show top-right quality badge briefly (3.5s) after play press / quality upgrade
    LaunchedEffect(qualityPulseTrigger) {
        if (qualityPulseTrigger > 0) {
            showQualityPulse = true
            delay(3_500L)
            showQualityPulse = false
            qualityUpgradedHighlight = false
        }
    }

    // Keep HUD open while scrolling the Live TV channel list, and reset auto-hide timer when scroll finishes
    val isChannelListScrolling = liveChannelListState.isScrollInProgress
    LaunchedEffect(isChannelListScrolling) {
        if (!isChannelListScrolling && areControlsVisible) {
            controlsInteractionNonce++
        }
    }

    // Keep HUD open while horizontally scrolling the mobile cast strip, and reset auto-hide timer
    val isMobileCastScrolling = !isTv && mobileCastListState.isScrollInProgress
    LaunchedEffect(isMobileCastScrolling) {
        if (areControlsVisible) {
            controlsInteractionNonce++
        }
    }

    // Auto hide controls (longer window when Live TV channel drawer is open; pauses while scrolling channel list, mobile cast strip, scrubbing, or episode drawer open)
    var isScrubbingActive = isContinuousScrubbing || scrubPositionMs != null
    LaunchedEffect(
        areControlsVisible,
        isPlaying,
        activeModal,
        isEpisodeDrawerOpen,
        isXRayPanelOpen,
        isActorOverlayOpen,
        controlsInteractionNonce,
        isChannelListScrolling,
        isMobileCastScrolling,
        showLiveChannelDrawer,
        isScrubbingActive
    ) {
        if (areControlsVisible &&
            isPlaying &&
            activeModal == PlayerSettingsModal.NONE &&
            !isEpisodeDrawerOpen &&
            !isXRayPanelOpen &&
            !isActorOverlayOpen &&
            !isChannelListScrolling &&
            !isMobileCastScrolling &&
            !isScrubbingActive
        ) {
            val hideDelayMs = when {
                showLiveChannelDrawer -> 6_500L
                isTv -> 6_000L
                else -> 4_000L
            }
            delay(hideDelayMs)
            areControlsVisible = false
        }
    }

    // Close Quick EPG / Mini Channel Strip whenever full HUD, modal, or error takes over
    LaunchedEffect(areControlsVisible, activeModal, errorMessage, showLiveChannelDrawer) {
        if (areControlsVisible || activeModal != PlayerSettingsModal.NONE || errorMessage != null || !showLiveChannelDrawer) {
            isQuickChannelStripVisible = false
        }
    }

    // Canlı TV akışı ~9 saniye içinde ilk kareyi başlatamazsa sonsuz logo dolumunu durdurup aksiyon panelini aç
    LaunchedEffect(
        isLiveTv,
        mediaItem.id,
        resolvedStreamUrl,
        retryTrigger,
        hasRenderedFirstFrame,
        errorMessage,
        suppressLiveLoadingForChannelList
    ) {
        if (!isLiveTv || errorMessage != null || hasRenderedFirstFrame || suppressLiveLoadingForChannelList) {
            return@LaunchedEffect
        }
        delay(9_000L)
        if (!hasRenderedFirstFrame && errorMessage == null && !suppressLiveLoadingForChannelList) {
            Log.w("FalconTV", "Live TV startup timed out after 9s: ${mediaItem.title} ($resolvedStreamUrl)")
            runCatching { activeExoPlayer?.stop() }
            autoFailoverBanner = null
            isBuffering = false
            showFillLoadingOverlay = false
            errorMessage = "Yayın 9 saniye içinde başlatılamadı. Sonraki kanala geçebilir, kanal listesini açabilir veya tekrar deneyebilirsiniz."
        }
    }

    // Auto-hide Quick EPG / Mini Channel Strip after inactivity (paused while touch-scrolling)
    val isQuickChannelStripScrolling = quickChannelListState.isScrollInProgress
    LaunchedEffect(isQuickChannelStripScrolling) {
        if (!isQuickChannelStripScrolling && isQuickChannelStripVisible) {
            quickChannelStripNonce++
        }
    }
    LaunchedEffect(isQuickChannelStripVisible, quickChannelStripNonce, isQuickChannelStripScrolling) {
        if (isQuickChannelStripVisible && !isQuickChannelStripScrolling) {
            delay(4_500L)
            isQuickChannelStripVisible = false
        }
    }
    LaunchedEffect(isQuickChannelStripVisible, quickChannelHighlightIndex, liveTvChannels.size) {
        if (isQuickChannelStripVisible && liveTvChannels.isNotEmpty()) {
            val clamped = quickChannelHighlightIndex.coerceIn(0, liveTvChannels.lastIndex)
            if (clamped != quickChannelHighlightIndex) {
                quickChannelHighlightIndex = clamped
            }
            val visibleIndices = quickChannelListState.layoutInfo.visibleItemsInfo.map { it.index }
            if (clamped !in visibleIndices || visibleIndices.size <= 2) {
                runCatching {
                    quickChannelListState.animateScrollToItem((clamped - 2).coerceAtLeast(0))
                }
            }
        }
    }

    // Ambient timer (10s Logo, 60s Poster)
    LaunchedEffect(
        isPlaying,
        isFillLoadingVisible,
        activeModal,
        isEpisodeDrawerOpen,
        isXRayPanelOpen,
        isActorOverlayOpen,
        errorMessage,
        controlsInteractionNonce,
        isScrubbingActive
    ) {
        ambientStage = PauseAmbientStage.NONE
        val canTriggerAmbient = !isPlaying &&
            !isFillLoadingVisible &&
            activeModal == PlayerSettingsModal.NONE &&
            !isEpisodeDrawerOpen &&
            !isXRayPanelOpen &&
            !isActorOverlayOpen &&
            errorMessage == null &&
            !isScrubbingActive

        if (canTriggerAmbient) {
            delay(10_000L)
            areControlsVisible = false
            ambientStage = PauseAmbientStage.LOGO
            
            delay(50_000L)
            ambientStage = PauseAmbientStage.POSTER
        }
    }

    var isScreensaverTimedOut by remember { mutableStateOf(false) }

    // 30-minute inactivity timer while application screensaver is active
    LaunchedEffect(ambientStage, controlsInteractionNonce) {
        if (ambientStage != PauseAmbientStage.NONE) {
            isScreensaverTimedOut = false
            delay(30 * 60 * 1000L) // 30 dakika kesintisiz tuşsuz bekleme
            isScreensaverTimedOut = true
        } else {
            isScreensaverTimedOut = false
        }
    }

    // Keep TV / phone screen awake while actively playing, buffering, switching stream source,
    // or while app's screensaver is active (up to 30 minutes of continuous idle)
    val isScreensaverActive = ambientStage != PauseAmbientStage.NONE
    val shouldKeepScreenOn = !isStoppedInBackground &&
        errorMessage == null &&
        (
            (isPlaying || isBuffering || isSwitchingSource) ||
            (isScreensaverActive && !isScreensaverTimedOut)
        )
    LaunchedEffect(shouldKeepScreenOn, activity) {
        val win = activity?.window ?: return@LaunchedEffect
        if (shouldKeepScreenOn) {
            win.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            win.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    // Automatically recover playback if Wi-Fi / Ethernet reconnects while sitting on an error screen
    DisposableEffect(context) {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                activity?.runOnUiThread {
                    if (!isStoppedInBackground && errorMessage != null && resolvedStreamUrl.isNotBlank()) {
                        Log.i("FalconTV", "Network restored while in player error state; auto-retrying stream")
                        errorMessage = null
                        autoRetryAttemptedForUrl = ""
                        isBuffering = true
                        retryTrigger++
                    }
                }
            }
        }
        val registered = if (cm != null) {
            runCatching {
                val req = NetworkRequest.Builder()
                    .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                    .build()
                cm.registerNetworkCallback(req, callback)
                true
            }.getOrDefault(false)
        } else {
            false
        }
        onDispose {
            if (registered && cm != null) {
                runCatching { cm.unregisterNetworkCallback(callback) }
            }
        }
    }

    // Full lifecycle management: releases ExoPlayer & hardware MediaCodec completely in ON_STOP (background/screen off)
    // and seamlessly restores playback at the saved timestamp on ON_START.
    DisposableEffect(lifecycleOwner) {
        val releaseActivePlayerInstance = {
            val player = activeExoPlayer
            val listener = activeListener
            if (player != null) {
                val pos = player.currentPosition.coerceAtLeast(0L)
                val dur = player.duration.coerceAtLeast(0L)
                if (pos > 0L) {
                    savedBackgroundPositionMs = pos
                    currentPositionMs = pos
                }
                if (hasReachedReady && dur > 0L && pos >= 5_000L) {
                    latestOnProgressUpdate(pos, dur)
                }
                listener?.let { runCatching { player.removeListener(it) } }
                dialogueBoostController.release()
                activeAudioSessionId = C.AUDIO_SESSION_ID_UNSET
                runCatching { player.release() }
            }
            activeListener = null
            activeExoPlayer = null
        }

        val saveSnapshot = {
            val player = activeExoPlayer
            if (player != null && hasReachedReady) {
                val dur = player.duration.coerceAtLeast(0L)
                val pos = player.currentPosition.coerceAtLeast(0L)
                if (pos > 0L) {
                    savedBackgroundPositionMs = pos
                }
                if (dur > 0L && pos >= 5_000L) {
                    latestOnProgressUpdate(pos, dur)
                }
            }
        }

        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> {
                    saveSnapshot()
                    activeExoPlayer?.let { player ->
                        wasPlayingBeforeBackground = player.playWhenReady
                        player.pause()
                    }
                    activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                }
                Lifecycle.Event.ON_STOP -> {
                    isStoppedInBackground = true
                    activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                    releaseActivePlayerInstance()
                }
                Lifecycle.Event.ON_START -> {
                    if (isStoppedInBackground) {
                        isStoppedInBackground = false
                        backgroundRestoreTrigger++
                    }
                }
                Lifecycle.Event.ON_RESUME -> {
                    val player = activeExoPlayer
                    if (player != null && wasPlayingBeforeBackground && !player.isPlaying) {
                        player.play()
                    }
                }
                Lifecycle.Event.ON_DESTROY -> {
                    releaseActivePlayerInstance()
                }
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)

        onDispose {
            activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            lifecycleOwner.lifecycle.removeObserver(observer)
            releaseActivePlayerInstance()
        }
    }

    var consumeNextBackKeyUpForXRay by remember { mutableStateOf(false) }
    var consumeNextBackKeyUpForActorOverlay by remember { mutableStateOf(false) }
    var consumeNextPlayKeyUpForActorOverlay by remember { mutableStateOf(false) }

    fun openActorDetailOverlay(actor: com.example.falcontv.data.tmdb.TmdbCastMember) {
        if (isLiveTv || errorMessage != null) return
        actorOverlayAnimJob?.cancel()
        selectedOverlayActorStartBounds = actorCardBoundsMap[actor.id]
        lastOverlayActorIdForFocusReturn = actor.id
        isOverlayActorClosing = false
        selectedOverlayActor = actor
        ambientStage = PauseAmbientStage.NONE
        controlsInteractionNonce++
        actorOverlayAnimJob = recoveryScope.launch {
            actorOverlayAnimatable.snapTo(0f)
            actorOverlayAnimatable.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = 420,
                    easing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
                )
            )
        }
    }

    fun closeActorDetailOverlay(animate: Boolean = true) {
        val currentActor = selectedOverlayActor ?: return
        actorCardBoundsMap[currentActor.id]?.let { latestBounds ->
            selectedOverlayActorStartBounds = latestBounds
        }
        if (!animate) {
            actorOverlayAnimJob?.cancel()
            actorOverlayAnimJob = recoveryScope.launch { actorOverlayAnimatable.snapTo(0f) }
            selectedOverlayActor = null
            selectedOverlayActorStartBounds = null
            isOverlayActorClosing = false
            controlsInteractionNonce++
            return
        }
        if (isOverlayActorClosing) return
        isOverlayActorClosing = true
        actorOverlayAnimJob?.cancel()
        actorOverlayAnimJob = recoveryScope.launch {
            try {
                actorOverlayAnimatable.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing)
                )
            } finally {
                val closedActorId = currentActor.id
                selectedOverlayActor = null
                selectedOverlayActorStartBounds = null
                isOverlayActorClosing = false
                controlsInteractionNonce++
                if (isTv && closedActorId > 0) {
                    lastOverlayActorIdForFocusReturn = closedActorId
                    selectedOverlayActorFocusReturnNonce++
                }
            }
        }
    }

    fun dismissActorOverlayToCleanPlayback() {
        actorOverlayAnimJob?.cancel()
        actorOverlayAnimJob = recoveryScope.launch { actorOverlayAnimatable.snapTo(0f) }
        selectedOverlayActor = null
        selectedOverlayActorStartBounds = null
        isOverlayActorClosing = false
        if (isXRayPanelOpen) {
            expandedActorId = -1
            isXRayPanelOpen = false
        }
        areControlsVisible = false
        ambientStage = PauseAmbientStage.NONE
        val player = activeExoPlayer
        if (player != null) {
            player.playWhenReady = true
            if (!player.isPlaying) {
                player.play()
            }
        }
        runCatching { playerRootFocusRequester.requestFocus() }
    }

    fun openXRayPanel() {
        if (isLiveTv || errorMessage != null || activeModal != PlayerSettingsModal.NONE || isEpisodeDrawerOpen) return
        ambientStage = PauseAmbientStage.NONE
        expandedActorId = -1
        expandedActorDetail = null
        isXRayPanelOpen = true
        controlsInteractionNonce++
    }

    fun closeXRayPanel() {
        if (selectedOverlayActor != null) {
            closeActorDetailOverlay(animate = false)
        }
        expandedActorId = -1
        expandedActorDetail = null
        isXRayPanelOpen = false
        if (!isTv) {
            areControlsVisible = false
        }
        ambientStage = PauseAmbientStage.NONE
        controlsInteractionNonce++
        if (areControlsVisible && !isFillLoadingVisible && errorMessage == null) {
            playPauseFocusRequester.safeRequestFocus()
        } else {
            runCatching { playerRootFocusRequester.requestFocus() }
        }
    }

    // Layered Back Button flow:
    // 0) Close gliding actor detail overlay ->
    // 1) Close open episode switcher panel -> 2) Close X-Ray / settings modal ->
    // 3) Exit ambient logo overlay -> 4) Exit immediately if still loading initial stream ->
    // 5) Close visible HUD controls -> 6) Exit player
    BackHandler(enabled = true) {
        when {
            selectedOverlayActor != null -> {
                closeActorDetailOverlay(animate = true)
            }
            isEpisodeDrawerOpen -> {
                isEpisodeDrawerOpen = false
                controlsInteractionNonce++
            }
            isXRayPanelOpen -> {
                closeXRayPanel()
            }
            activeModal != PlayerSettingsModal.NONE -> {
                activeModal = PlayerSettingsModal.NONE
            }
            isQuickChannelStripVisible -> {
                isQuickChannelStripVisible = false
            }
            isAmbientModeActive -> {
                ambientStage = PauseAmbientStage.NONE
                areControlsVisible = true
                controlsInteractionNonce++
            }
            isLiveTv && areControlsVisible && errorMessage == null -> {
                areControlsVisible = false
            }
            resolvedStreamUrl.isBlank() || !hasRenderedFirstFrame -> {
                onBack()
            }
            areControlsVisible && errorMessage == null -> {
                areControlsVisible = false
            }
            else -> {
                onBack()
            }
        }
    }

    val activeLiveChannelIndex = remember(liveTvChannels, activeLiveTvChannelId, mediaItem.id, resolvedStreamUrl) {
        if (!showLiveChannelDrawer) {
            -1
        } else {
            val targetId = activeLiveTvChannelId ?: mediaItem.id
            liveTvChannels.indexOfFirst { ch ->
                ch.id == targetId ||
                    (resolvedStreamUrl.isNotBlank() && ch.streamUrl.equals(resolvedStreamUrl, ignoreCase = true))
            }
        }
    }

    var epgNowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(isLiveTv, liveTvEpgMap.isNotEmpty()) {
        if (!isLiveTv || liveTvEpgMap.isEmpty()) return@LaunchedEffect
        while (true) {
            epgNowMs = System.currentTimeMillis()
            delay(30_000L)
        }
    }
    val activeLiveChannelEpg = remember(isLiveTv, liveTvChannels, activeLiveChannelIndex, activeLiveTvChannelId, mediaItem.id, liveTvEpgMap) {
        if (!isLiveTv || liveTvEpgMap.isEmpty()) {
            null
        } else {
            val activeChannel = liveTvChannels.getOrNull(activeLiveChannelIndex)
            val key = activeChannel?.let { DiscoveryCatalogs.liveTvChannelStableKey(it) }
                ?: (activeLiveTvChannelId ?: mediaItem.id).trim().lowercase(Locale.ROOT)
            liveTvEpgMap[key]
        }
    }

    // Önceki / sonraki kanal adları (VM'deki wrap-around mantığıyla aynı)
    val adjacentLiveChannelNames = remember(liveTvChannels, activeLiveChannelIndex, showLiveChannelDrawer) {
        if (!showLiveChannelDrawer || liveTvChannels.size < 2) {
            "" to ""
        } else {
            val size = liveTvChannels.size
            val prevIndex = if (activeLiveChannelIndex < 0) size - 1 else (activeLiveChannelIndex - 1 + size) % size
            val nextIndex = if (activeLiveChannelIndex < 0) 0 else (activeLiveChannelIndex + 1) % size
            liveTvChannels[prevIndex].name to liveTvChannels[nextIndex].name
        }
    }
    val previousLiveChannelName = adjacentLiveChannelNames.first
    val nextLiveChannelName = adjacentLiveChannelNames.second

    // Auto-scroll left Live TV channel list so the currently playing channel is comfortably visible when HUD opens
    LaunchedEffect(areControlsVisible, activeLiveChannelIndex, showLiveChannelDrawer) {
        if (areControlsVisible && showLiveChannelDrawer && activeLiveChannelIndex >= 0) {
            val visibleIndices = liveChannelListState.layoutInfo.visibleItemsInfo.map { it.index }
            if (activeLiveChannelIndex !in visibleIndices) {
                liveChannelListState.scrollToItem((activeLiveChannelIndex - 2).coerceAtLeast(0))
            }
        }
    }

    // Keep D-Pad focus anchored at all times (Error Retry -> Channel List / SeekBar / Play-Pause when HUD opens -> Root player when HUD hides)
    LaunchedEffect(
        areControlsVisible,
        isXRayPanelOpen,
        isActorOverlayOpen,
        isEpisodeDrawerOpen,
        activeModal,
        errorMessage,
        isFillLoadingVisible
    ) {
        if (activeModal != PlayerSettingsModal.NONE || isEpisodeDrawerOpen || isXRayPanelOpen || isActorOverlayOpen) return@LaunchedEffect
        delay(60L)
        when {
            errorMessage != null -> {
                if (isLiveTv && hasAdjacentLiveChannels) {
                    if (!nextLiveChannelErrorFocusRequester.safeRequestFocus()) {
                        retryButtonFocusRequester.safeRequestFocus()
                    }
                } else {
                    retryButtonFocusRequester.safeRequestFocus()
                }
            }
            areControlsVisible && (!isFillLoadingVisible || isLiveTv) -> {
                if (requestLiveChannelListFocusOnOpen && showLiveChannelDrawer) {
                    requestLiveChannelListFocusOnOpen = false
                    activeLiveChannelFocusRequester.safeRequestFocus()
                } else if (requestSeekBarFocusOnOpen) {
                    var focusedSeekBar = totalDurationMs > 0L &&
                        runCatching {
                            seekBarFocusRequester.requestFocus()
                            true
                        }.getOrDefault(false)
                    if ((!focusedSeekBar || !isSeekBarFocused) && totalDurationMs > 0L) {
                        delay(80L)
                        focusedSeekBar = runCatching {
                            seekBarFocusRequester.requestFocus()
                            true
                        }.getOrDefault(false)
                    }
                    requestSeekBarFocusOnOpen = false
                    if (!focusedSeekBar && !isSeekBarFocused) {
                        playPauseFocusRequester.safeRequestFocus()
                    }
                } else {
                    requestLiveChannelListFocusOnOpen = false
                    playPauseFocusRequester.safeRequestFocus()
                }
            }
            !areControlsVisible -> {
                requestLiveChannelListFocusOnOpen = false
                requestSeekBarFocusOnOpen = false
                seekBarFocusRequestedAtMs = 0L
                if (!isAutoNextCardFocused) {
                    runCatching { playerRootFocusRequester.requestFocus() }
                }
            }
            else -> {
                runCatching { playerRootFocusRequester.requestFocus() }
            }
        }
    }

    val activeAudioSummary = remember(audioTracks, mediaItem.sourceOptions, mediaItem.activeSourceId) {
        audioTracks.firstOrNull { it.isSelected }?.label
            ?: mediaItem.sourceOptions.firstOrNull { it.id == mediaItem.activeSourceId }?.languageLabel
            ?: "Ses & Dil"
    }

    val activeSubtitleSummary = remember(subtitleTracks, areSubtitlesOff) {
        if (areSubtitlesOff) "Kapalı"
        else {
            val raw = subtitleTracks.firstOrNull { it.isSelected }?.label ?: return@remember "Kapalı"
            if (raw.length > 18 && raw.contains("(")) raw.substringBefore(" (").trim() else raw
        }
    }

    val topRightQualityBadgeText = remember(activeVideoWidth, activeVideoHeight, videoQualities) {
        PlayerPlaybackHelper.formatQualityBadge(activeVideoWidth, activeVideoHeight)
            ?: videoQualities.firstOrNull { it.isSelected }?.let {
                PlayerPlaybackHelper.formatQualityBadge(it.width, it.height)
            }
            ?: videoQualities.firstOrNull()?.let {
                PlayerPlaybackHelper.formatQualityBadge(it.width, it.height)
            }
    }

    val activeQualitySummary = remember(videoQualities, isAutoQuality, activeVideoWidth, activeVideoHeight) {
        val selectedTrack = videoQualities.firstOrNull { it.isSelected }
        val activeTierLabel = PlayerPlaybackHelper.formatQualityTierLabel(activeVideoWidth, activeVideoHeight)
            ?: selectedTrack?.let { PlayerPlaybackHelper.formatQualityTierLabel(it.width, it.height) }
        if (isAutoQuality) {
            if (activeTierLabel != null) "Oto ($activeTierLabel)" else "Oto"
        } else {
            activeTierLabel ?: "Oto"
        }
    }

    val density = LocalDensity.current
    val edgeGuardTopBottomPx = with(density) { 48.dp.toPx() }
    val edgeGuardSidePx = with(density) { 20.dp.toPx() }

    // Precompute skip intro / credits & series episode switcher / auto-next state
    val isSeriesContent = !isLiveTv && (isSeries || hasPreviousEpisode || hasNextEpisode || seriesEpisodes.size > 1)
    val hasSeriesEpisodeSwitcher = isSeriesContent && seriesEpisodes.isNotEmpty()

    val isAutoNextWindowActive = PlayerPlaybackHelper.shouldShowAutoNextCountdown(
        isSeries = isSeriesContent,
        hasNextEpisode = latestHasNextEpisode,
        hasReachedReady = hasReachedReady,
        isDismissedForEpisode = isAutoNextDismissedForEpisode,
        currentPositionMs = currentPositionMs,
        totalDurationMs = totalDurationMs
    )
    val isAutoNextCardVisible = isAutoNextWindowActive &&
        !didAutoTriggerNext &&
        errorMessage == null &&
        !isSwitchingSource &&
        !isFillLoadingVisible &&
        activeModal == PlayerSettingsModal.NONE &&
        !isEpisodeDrawerOpen &&
        !isXRayPanelOpen

    // Reset 10-second countdown if user seeks back outside the end-of-episode trigger window
    LaunchedEffect(isAutoNextWindowActive, mediaItem.id, currentEpisodeUrl) {
        if (!isAutoNextWindowActive) {
            autoNextCountdownSeconds = 10
            isAutoNextCardFocused = false
        }
    }

    // Countdown tick (10 -> 0) while Auto-Next card is visible and video is playing
    LaunchedEffect(isAutoNextCardVisible, isPlaying, mediaItem.id, currentEpisodeUrl) {
        if (!isAutoNextCardVisible || !isPlaying) return@LaunchedEffect
        while (autoNextCountdownSeconds > 0 && !isAutoNextDismissedForEpisode && !didAutoTriggerNext) {
            delay(1_000L)
            autoNextCountdownSeconds = (autoNextCountdownSeconds - 1).coerceAtLeast(0)
        }
        if (autoNextCountdownSeconds <= 0 && !isAutoNextDismissedForEpisode && !didAutoTriggerNext && latestHasNextEpisode) {
            didAutoTriggerNext = true
            val dur = activeExoPlayer?.duration?.coerceAtLeast(0L) ?: totalDurationMs
            if (dur > 0L) {
                latestOnProgressUpdate(dur, dur)
            }
            latestOnPlayNextEpisode()
        }
    }

    // Default TV focus onto "Hemen İzle" button when Auto-Next card appears
    LaunchedEffect(isAutoNextCardVisible, isTv) {
        if (isAutoNextCardVisible && isTv) {
            delay(80L)
            autoNextWatchNowFocusRequester.safeRequestFocus()
        } else if (!isAutoNextCardVisible && isAutoNextCardFocused) {
            isAutoNextCardFocused = false
            delay(60L)
            if (activeModal == PlayerSettingsModal.NONE && !isEpisodeDrawerOpen && !isXRayPanelOpen && errorMessage == null) {
                if (areControlsVisible) {
                    playPauseFocusRequester.safeRequestFocus()
                } else {
                    runCatching { playerRootFocusRequester.requestFocus() }
                }
            }
        }
    }

    val introSkipSpec = PlayerPlaybackHelper.resolveIntroSkipSpec(
        skipEnabled = playbackSettings.skipIntrosAndCredits,
        hasReachedReady = hasReachedReady,
        hasAlreadySkippedIntro = hasSkippedIntro,
        isSeries = isSeriesContent,
        currentPositionMs = currentPositionMs,
        totalDurationMs = totalDurationMs
    )
    val showSkipCreditsButton = !isAutoNextCardVisible && PlayerPlaybackHelper.shouldShowCreditsSkip(
        skipEnabled = playbackSettings.skipIntrosAndCredits,
        hasReachedReady = hasReachedReady,
        hasAlreadySkippedCredits = hasSkippedCredits,
        hasNextEpisode = latestHasNextEpisode,
        currentPositionMs = currentPositionMs,
        totalDurationMs = totalDurationMs
    )
    val isSkipPillVisible = (introSkipSpec != null || showSkipCreditsButton) &&
        errorMessage == null &&
        !isSwitchingSource &&
        !isEpisodeDrawerOpen &&
        !isXRayPanelOpen

    var wasPlayingBeforeScrub by remember { mutableStateOf(false) }

    LaunchedEffect(isScrubbingActive) {
        if (isScrubbingActive) {
            var lastSeekMs: Long? = null
            while (true) {
                delay(450L)
                val target = scrubPositionMs
                if (target != null && target != lastSeekMs) {
                    lastSeekMs = target
                    activeExoPlayer?.seekTo(target)
                }
            }
        }
    }

    var seekDeltaAccumulator by remember(mediaItem.id) { mutableLongStateOf(0L) }
    LaunchedEffect(seekDeltaAccumulator, isContinuousScrubbing) {
        if (seekDeltaAccumulator != 0L && !isContinuousScrubbing) {
            delay(1200L)
            seekDeltaAccumulator = 0L
        }
    }

    fun resolveScrubDurationMs(): Long {
        return (activeExoPlayer?.duration?.takeIf { it > 0L } ?: totalDurationMs).coerceAtLeast(0L)
    }

    fun clampScrubPosition(rawTargetMs: Long, durationMs: Long = resolveScrubDurationMs()): Long {
        val nonNegative = rawTargetMs.coerceAtLeast(0L)
        return if (durationMs > 0L) nonNegative.coerceAtMost(durationMs) else nonNegative
    }

    fun resolveContinuousScrubMultiplier(holdElapsedMs: Long, durationMs: Long): Int {
        return when {
            holdElapsedMs < 1_500L -> 2
            holdElapsedMs < 3_000L -> 4
            holdElapsedMs < 5_000L -> 8
            holdElapsedMs < 7_500L -> 16
            durationMs >= 45L * 60_000L -> 32
            else -> 16
        }
    }

    fun startTemporary2xSpeed() {
        if (isLiveTv ||
            errorMessage != null ||
            activeModal != PlayerSettingsModal.NONE ||
            isFillLoadingVisible ||
            isEpisodeDrawerOpen ||
            isXRayPanelOpen
        ) {
            return
        }
        val player = activeExoPlayer ?: return
        if (!isHold2xSpeedActive) {
            speedBeforeHold2x = playbackSpeed
            isHold2xSpeedActive = true
            player.playbackParameters = PlaybackParameters(2.0f)
        }
    }

    fun stopTemporary2xSpeed() {
        hold2xKeyJob?.cancel()
        hold2xKeyJob = null
        pendingHold2xKey = null
        if (!isHold2xSpeedActive) return
        isHold2xSpeedActive = false
        val restoreSpeed = speedBeforeHold2x
        playbackSpeed = restoreSpeed
        activeExoPlayer?.playbackParameters = PlaybackParameters(restoreSpeed)
    }

    fun triggerSmartRewindSubtitlesIfNeeded() {
        if (isLiveTv) return
        if (smartRewindTempSubtitleActive) {
            // Geçici altyazı zaten açıksa süreyi 15 sn daha uzat
            smartRewindResetNonce++
            return
        }
        val player = activeExoPlayer ?: return
        val isTextDisabled = player.trackSelectionParameters.disabledTrackTypes.contains(C.TRACK_TYPE_TEXT)
        val hasSelectedSub = subtitleTracks.any { it.isSelected }
        val isCurrentlySubOff = areSubtitlesOff || isTextDisabled || !hasSelectedSub
        if (!isCurrentlySubOff) return

        val targetTrack = selectSmartRewindSubtitleTrack(subtitleTracks) ?: return
        areSubtitlesOff = false
        smartRewindTempSubtitleActive = true
        smartRewindResetNonce++
        player.trackSelectionParameters = player.trackSelectionParameters
            .buildUpon()
            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
            .setOverrideForType(
                TrackSelectionOverride(targetTrack.group.mediaTrackGroup, targetTrack.trackIndex)
            )
            .build()
        uiToastMessage = "Ne Dedi? • Altyazı 15 sn açıldı"
        uiToastNonce++
    }

    fun commitScrubTarget(targetMs: Long, triggerSmartRewind: Boolean = false) {
        val boundedTarget = clampScrubPosition(targetMs)
        debouncedSeekJob?.cancel()
        debouncedSeekJob = null
        pendingTapDeltaMs = 0L
        currentPositionMs = boundedTarget
        activeExoPlayer?.seekTo(boundedTarget)
        scrubPositionMs = null
        if (triggerSmartRewind) {
            triggerSmartRewindSubtitlesIfNeeded()
        }
    }

    fun commitPendingTapScrubImmediately() {
        val pendingTarget = scrubPositionMs
        if (!isContinuousScrubbing && pendingTarget != null && debouncedSeekJob?.isActive == true) {
            val shouldSmartRewind = pendingTapDeltaMs == -10_000L
            commitScrubTarget(pendingTarget, triggerSmartRewind = shouldSmartRewind)
        }
    }

    fun cancelDpadScrubSession(commitPendingTarget: Boolean) {
        dpadHoldDetectorJob?.cancel()
        dpadHoldDetectorJob = null
        continuousScrubJob?.cancel()
        continuousScrubJob = null
        debouncedSeekJob?.cancel()
        debouncedSeekJob = null

        val wasContinuous = isContinuousScrubbing
        val target = scrubPositionMs
        val shouldSmartRewind = !wasContinuous && pendingTapDeltaMs == -10_000L

        isContinuousScrubbing = false
        continuousScrubDirection = 0
        continuousScrubSpeedMultiplier = 2
        activeDpadScrubKeyCode = null
        pendingTapDeltaMs = 0L

        if (commitPendingTarget && target != null) {
            val boundedTarget = clampScrubPosition(target)
            currentPositionMs = boundedTarget
            activeExoPlayer?.seekTo(boundedTarget)
            scrubPositionMs = null
            if (shouldSmartRewind) {
                triggerSmartRewindSubtitlesIfNeeded()
            }
        } else {
            scrubPositionMs = null
        }
    }

    fun enqueueTapScrub(deltaMs: Long) {
        if (isLiveTv || errorMessage != null) return
        val dur = resolveScrubDurationMs()
        val base = scrubPositionMs
            ?: activeExoPlayer?.currentPosition?.coerceAtLeast(0L)
            ?: currentPositionMs.coerceAtLeast(0L)
        val boundedTarget = clampScrubPosition(base + deltaMs, dur)
        scrubPositionMs = boundedTarget

        if (seekDeltaAccumulator * deltaMs < 0L) {
            seekDeltaAccumulator = deltaMs
        } else {
            seekDeltaAccumulator += deltaMs
        }

        if (pendingTapDeltaMs * deltaMs < 0L) {
            pendingTapDeltaMs = deltaMs
        } else {
            pendingTapDeltaMs += deltaMs
        }

        controlsInteractionNonce++
        debouncedSeekJob?.cancel()
        debouncedSeekJob = recoveryScope.launch {
            delay(250L)
            val finalTarget = scrubPositionMs ?: return@launch
            val shouldSmartRewind = pendingTapDeltaMs == -10_000L
            commitScrubTarget(finalTarget, triggerSmartRewind = shouldSmartRewind)
        }
    }

    fun startContinuousScrub(direction: Int) {
        if (isLiveTv || errorMessage != null || isFillLoadingVisible) return
        if (isContinuousScrubbing && continuousScrubDirection == direction) return

        debouncedSeekJob?.cancel()
        debouncedSeekJob = null
        pendingTapDeltaMs = 0L
        continuousScrubJob?.cancel()

        val dur = resolveScrubDurationMs()
        val startPos = clampScrubPosition(
            scrubPositionMs
                ?: activeExoPlayer?.currentPosition?.coerceAtLeast(0L)
                ?: currentPositionMs.coerceAtLeast(0L),
            dur
        )
        scrubPositionMs = startPos
        seekDeltaAccumulator = 0L
        continuousScrubDirection = direction
        continuousScrubSpeedMultiplier = resolveContinuousScrubMultiplier(
            holdElapsedMs = (SystemClock.elapsedRealtime() - dpadKeyDownAtMs).coerceAtLeast(0L),
            durationMs = dur
        )
        isContinuousScrubbing = true

        if (!areControlsVisible) {
            requestSeekBarFocusOnOpen = true
            seekBarFocusRequestedAtMs = SystemClock.elapsedRealtime()
            areControlsVisible = true
        }
        controlsInteractionNonce++

        continuousScrubJob = recoveryScope.launch {
            var lastTickAtMs = SystemClock.elapsedRealtime()
            var accumulatedPosDouble = startPos.toDouble()
            while (isActive && isContinuousScrubbing) {
                delay(50L)
                val nowMs = SystemClock.elapsedRealtime()
                val dtMs = (nowMs - lastTickAtMs).coerceIn(0L, 250L)
                lastTickAtMs = nowMs

                val currentDur = resolveScrubDurationMs()
                val holdElapsedMs = (nowMs - dpadKeyDownAtMs).coerceAtLeast(0L)
                val nextMultiplier = resolveContinuousScrubMultiplier(holdElapsedMs, currentDur)
                if (continuousScrubSpeedMultiplier != nextMultiplier) {
                    continuousScrubSpeedMultiplier = nextMultiplier
                }

                val stepMs = dtMs.toDouble() * nextMultiplier * direction
                accumulatedPosDouble = (accumulatedPosDouble + stepMs).let { raw ->
                    if (currentDur > 0L) raw.coerceIn(0.0, currentDur.toDouble())
                    else raw.coerceAtLeast(0.0)
                }
                scrubPositionMs = accumulatedPosDouble.roundToLong()
            }
        }
    }

    fun finishContinuousScrubAndCommit() {
        dpadHoldDetectorJob?.cancel()
        dpadHoldDetectorJob = null
        continuousScrubJob?.cancel()
        continuousScrubJob = null

        val target = scrubPositionMs
        isContinuousScrubbing = false
        continuousScrubDirection = 0
        continuousScrubSpeedMultiplier = 2
        activeDpadScrubKeyCode = null
        pendingTapDeltaMs = 0L

        if (target != null) {
            commitScrubTarget(target, triggerSmartRewind = false)
        } else {
            scrubPositionMs = null
        }
        controlsInteractionNonce++
    }

    LaunchedEffect(activeModal, errorMessage, isLiveTv, isStoppedInBackground, isEpisodeDrawerOpen, isXRayPanelOpen) {
        if (activeModal != PlayerSettingsModal.NONE ||
            errorMessage != null ||
            isLiveTv ||
            isStoppedInBackground ||
            isEpisodeDrawerOpen ||
            isXRayPanelOpen
        ) {
            stopTemporary2xSpeed()
            val canCommit = errorMessage == null && !isLiveTv && !isStoppedInBackground
            cancelDpadScrubSession(commitPendingTarget = canCommit)
        }
    }

    DisposableEffect(mediaItem.id) {
        onDispose {
            stopTemporary2xSpeed()
            cancelDpadScrubSession(commitPendingTarget = false)
        }
    }

    fun seekByDeltaMs(deltaMs: Long) {
        if (!isLiveTv) {
            enqueueTapScrub(deltaMs)
        } else {
            activeExoPlayer?.let { p ->
                val dur = p.duration.coerceAtLeast(0L)
                val rawTarget = (p.currentPosition + deltaMs).coerceAtLeast(0L)
                val boundedTarget = if (dur > 0L) rawTarget.coerceAtMost(dur) else rawTarget
                currentPositionMs = boundedTarget
                p.seekTo(boundedTarget)
            }
        }
    }

    fun togglePlayPauseFromRemote() {
        commitPendingTapScrubImmediately()
        activeExoPlayer?.let { p ->
            qualityPulseTrigger++
            if (p.isPlaying) {
                p.pause()
            } else {
                p.play()
            }
        }
        controlsInteractionNonce++
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .onSizeChanged { rootContainerSizePx = it }
            .onPreviewKeyEvent { keyEvent ->
                val nativeEvent = keyEvent.nativeKeyEvent
                val nativeKeyCode = nativeEvent.keyCode
                val nativeAction = nativeEvent.action
                val isKeyUp = nativeAction == android.view.KeyEvent.ACTION_UP ||
                    keyEvent.type == KeyEventType.KeyUp
                val isKeyDown = nativeAction == android.view.KeyEvent.ACTION_DOWN ||
                    keyEvent.type == KeyEventType.KeyDown
                val isDpadRight = nativeKeyCode == android.view.KeyEvent.KEYCODE_DPAD_RIGHT ||
                    keyEvent.key == Key.DirectionRight
                val isDpadLeft = nativeKeyCode == android.view.KeyEvent.KEYCODE_DPAD_LEFT ||
                    keyEvent.key == Key.DirectionLeft
                val isDpadUp = nativeKeyCode == android.view.KeyEvent.KEYCODE_DPAD_UP ||
                    keyEvent.key == Key.DirectionUp
                val isDpadDown = nativeKeyCode == android.view.KeyEvent.KEYCODE_DPAD_DOWN ||
                    keyEvent.key == Key.DirectionDown
                val isDpadHorizontal = isDpadRight || isDpadLeft
                val dpadKeyCode = when {
                    isDpadRight -> android.view.KeyEvent.KEYCODE_DPAD_RIGHT
                    isDpadLeft -> android.view.KeyEvent.KEYCODE_DPAD_LEFT
                    else -> 0
                }
                val isBackKey = keyEvent.key == Key.Back ||
                    keyEvent.key == Key.Escape ||
                    nativeKeyCode == android.view.KeyEvent.KEYCODE_BACK ||
                    nativeKeyCode == android.view.KeyEvent.KEYCODE_ESCAPE
                val isPlayOrPlayPauseKey = keyEvent.key == Key.MediaPlay ||
                    keyEvent.key == Key.MediaPlayPause ||
                    nativeKeyCode == android.view.KeyEvent.KEYCODE_MEDIA_PLAY ||
                    nativeKeyCode == android.view.KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE

                // KeyUp handling for actor overlay, X-Ray Back consumption, D-Pad scrubbing, and MediaFastForward
                if (isKeyUp) {
                    if (consumeNextPlayKeyUpForActorOverlay && isPlayOrPlayPauseKey) {
                        consumeNextPlayKeyUpForActorOverlay = false
                        return@onPreviewKeyEvent true
                    }
                    if (consumeNextBackKeyUpForActorOverlay && isBackKey) {
                        consumeNextBackKeyUpForActorOverlay = false
                        return@onPreviewKeyEvent true
                    }
                    if (consumeNextBackKeyUpForXRay && isBackKey) {
                        consumeNextBackKeyUpForXRay = false
                        return@onPreviewKeyEvent true
                    }
                    if (keyEvent.key == Key.MediaFastForward &&
                        (pendingHold2xKey == Key.MediaFastForward || isHold2xSpeedActive)
                    ) {
                        val was2x = isHold2xSpeedActive
                        stopTemporary2xSpeed()
                        if (!was2x && !isEpisodeDrawerOpen && !isXRayPanelOpen && activeModal == PlayerSettingsModal.NONE && errorMessage == null) {
                            seekByDeltaMs(10_000L)
                            areControlsVisible = true
                            controlsInteractionNonce++
                        }
                        return@onPreviewKeyEvent true
                    }
                    if (isDpadHorizontal &&
                        (activeDpadScrubKeyCode != null || isContinuousScrubbing || isScrubbingActive || scrubPositionMs != null)
                    ) {
                        if (activeDpadScrubKeyCode != null && activeDpadScrubKeyCode != dpadKeyCode) {
                            return@onPreviewKeyEvent true
                        }
                        val direction = if (isDpadRight) 1 else -1
                        if (isContinuousScrubbing) {
                            finishContinuousScrubAndCommit()
                        } else if (activeDpadScrubKeyCode == dpadKeyCode) {
                            dpadHoldDetectorJob?.cancel()
                            dpadHoldDetectorJob = null
                            activeDpadScrubKeyCode = null
                            if (!isEpisodeDrawerOpen &&
                                !isXRayPanelOpen &&
                                activeModal == PlayerSettingsModal.NONE &&
                                errorMessage == null &&
                                !isLiveTv
                            ) {
                                enqueueTapScrub(direction * 10_000L)
                            }
                        }
                        return@onPreviewKeyEvent true
                    }
                    return@onPreviewKeyEvent false
                }

                if (!isKeyDown) return@onPreviewKeyEvent false
                if (consumeNextBackKeyUpForActorOverlay && isBackKey && nativeEvent.repeatCount > 0) {
                    return@onPreviewKeyEvent true
                }
                consumeNextBackKeyUpForActorOverlay = false
                if (consumeNextBackKeyUpForXRay && isBackKey && nativeEvent.repeatCount > 0) {
                    return@onPreviewKeyEvent true
                }
                consumeNextBackKeyUpForXRay = false

                if (selectedOverlayActor != null) {
                    if (isPlayOrPlayPauseKey) {
                        consumeNextPlayKeyUpForActorOverlay = true
                        dismissActorOverlayToCleanPlayback()
                        return@onPreviewKeyEvent true
                    }
                    if (isBackKey) {
                        consumeNextBackKeyUpForActorOverlay = true
                        closeActorDetailOverlay(animate = true)
                        return@onPreviewKeyEvent true
                    }
                    // Let focused GlidingActorDetailOverlay handle DPAD_UP/DOWN bio scrolling
                    return@onPreviewKeyEvent false
                }

                if (isEpisodeDrawerOpen || isXRayPanelOpen || activeModal != PlayerSettingsModal.NONE) {
                    if (isXRayPanelOpen && isBackKey) {
                        consumeNextBackKeyUpForXRay = true
                        closeXRayPanel()
                        return@onPreviewKeyEvent true
                    }
                    if (isEpisodeDrawerOpen && isBackKey) {
                        isEpisodeDrawerOpen = false
                        controlsInteractionNonce++
                        return@onPreviewKeyEvent true
                    }
                    return@onPreviewKeyEvent false
                }

                if (keyEvent.type == KeyEventType.KeyUp) {
                    if (isScrubbingActive && (keyEvent.key == Key.DirectionLeft || keyEvent.key == Key.DirectionRight)) {
                        activeExoPlayer?.setSeekParameters(androidx.media3.exoplayer.SeekParameters.DEFAULT)
                        val target = scrubPositionMs
                        if (target != null) {
                            currentPositionMs = target
                            activeExoPlayer?.seekTo(target)
                        }
                        isScrubbingActive = false
                        scrubPositionMs = null
                        if (wasPlayingBeforeScrub) {
                            activeExoPlayer?.play()
                        }
                        return@onPreviewKeyEvent true
                    }
                    return@onPreviewKeyEvent false
                }

                // Reset auto-hide and screensaver idle timer on any user key interaction
                controlsInteractionNonce++

                if (isAmbientModeActive) {
                    ambientStage = PauseAmbientStage.NONE
                    areControlsVisible = true
                    if (keyEvent.key != Key.MediaPlayPause && keyEvent.key != Key.MediaPlay) {
                        return@onPreviewKeyEvent true
                    }
                }

                // Quick EPG / Mini Channel Strip D-Pad navigation (Live TV, controls hidden)
                if (isQuickChannelStripVisible && showLiveChannelDrawer) {
                    return@onPreviewKeyEvent when (keyEvent.key) {
                        Key.DirectionUp -> {
                            if (liveTvChannels.isNotEmpty()) {
                                quickChannelHighlightIndex =
                                    (quickChannelHighlightIndex - 1 + liveTvChannels.size) % liveTvChannels.size
                                quickChannelStripNonce++
                            }
                            true
                        }
                        Key.DirectionDown -> {
                            if (liveTvChannels.isNotEmpty()) {
                                quickChannelHighlightIndex =
                                    (quickChannelHighlightIndex + 1) % liveTvChannels.size
                                quickChannelStripNonce++
                            }
                            true
                        }
                        Key.DirectionCenter, Key.Enter, Key.NumPadEnter -> {
                            val chosen = liveTvChannels.getOrNull(quickChannelHighlightIndex)
                            if (chosen != null && !isSwitchingSource) {
                                latestOnSelectLiveTvChannel(chosen)
                            }
                            isQuickChannelStripVisible = false
                            true
                        }
                        Key.Back, Key.Escape -> {
                            isQuickChannelStripVisible = false
                            true
                        }
                        Key.Menu, Key.Info -> {
                            isQuickChannelStripVisible = false
                            areControlsVisible = true
                            controlsInteractionNonce++
                            true
                        }
                        Key.DirectionLeft, Key.DirectionRight -> {
                            quickChannelStripNonce++
                            true
                        }
                        else -> false
                    }
                }

                if (isDpadHorizontal) {
                    val direction = if (isDpadRight) 1 else -1
                    if (isLiveTv) {
                        return@onPreviewKeyEvent if (!areControlsVisible && errorMessage == null) {
                            if (isAutoNextCardVisible && isAutoNextCardFocused) {
                                false
                            } else if (!isDpadRight && showLiveChannelDrawer) {
                                requestLiveChannelListFocusOnOpen = true
                                areControlsVisible = true
                                controlsInteractionNonce++
                                true
                            } else {
                                areControlsVisible = true
                                controlsInteractionNonce++
                                true
                            }
                        } else {
                            false
                        }
                    } else {
                        val inSeekBarFocusTransition = seekBarFocusRequestedAtMs > 0L &&
                            (SystemClock.elapsedRealtime() - seekBarFocusRequestedAtMs) < 250L
                        val canHandleDpadScrub = errorMessage == null &&
                            !isFillLoadingVisible &&
                            !(isAutoNextCardVisible && isAutoNextCardFocused) &&
                            (
                                !areControlsVisible ||
                                    isSeekBarFocused ||
                                    requestSeekBarFocusOnOpen ||
                                    inSeekBarFocusTransition ||
                                    activeDpadScrubKeyCode != null ||
                                    isScrubbingActive ||
                                    scrubPositionMs != null
                                )

                        if (!canHandleDpadScrub) {
                            return@onPreviewKeyEvent false
                        }

                        if (activeDpadScrubKeyCode != null && activeDpadScrubKeyCode != dpadKeyCode) {
                            return@onPreviewKeyEvent true
                        }
                        val repeatCount = nativeEvent.repeatCount
                        if (repeatCount == 0) {
                            debouncedSeekJob?.cancel()
                            debouncedSeekJob = null
                            dpadHoldDetectorJob?.cancel()
                            activeDpadScrubKeyCode = dpadKeyCode
                            dpadKeyDownAtMs = SystemClock.elapsedRealtime()
                            if (!areControlsVisible) {
                                requestSeekBarFocusOnOpen = true
                                seekBarFocusRequestedAtMs = SystemClock.elapsedRealtime()
                                areControlsVisible = true
                            } else if (!isSeekBarFocused) {
                                seekBarFocusRequestedAtMs = SystemClock.elapsedRealtime()
                                runCatching { seekBarFocusRequester.requestFocus() }
                            }
                            controlsInteractionNonce++
                            dpadHoldDetectorJob = recoveryScope.launch {
                                delay(300L)
                                if (activeDpadScrubKeyCode == dpadKeyCode && !isContinuousScrubbing) {
                                    startContinuousScrub(direction)
                                }
                            }
                        } else {
                            dpadHoldDetectorJob?.cancel()
                            dpadHoldDetectorJob = null
                            if (activeDpadScrubKeyCode == null) {
                                activeDpadScrubKeyCode = dpadKeyCode
                                dpadKeyDownAtMs = SystemClock.elapsedRealtime() - 300L
                            }
                            if (!isContinuousScrubbing) {
                                startContinuousScrub(direction)
                            }
                        }
                        return@onPreviewKeyEvent true
                    }
                }

                if (isDpadUp || isDpadDown) {
                    if (!areControlsVisible && errorMessage == null) {
                        if (showLiveChannelDrawer) {
                            val baseIndex = activeLiveChannelIndex.coerceAtLeast(0)
                            quickChannelHighlightIndex = if (liveTvChannels.size > 1) {
                                if (isDpadUp) {
                                    (baseIndex - 1 + liveTvChannels.size) % liveTvChannels.size
                                } else {
                                    (baseIndex + 1) % liveTvChannels.size
                                }
                            } else {
                                0
                            }
                            isQuickChannelStripVisible = true
                            quickChannelStripNonce++
                        } else if (isAutoNextCardVisible && !isAutoNextCardFocused) {
                            autoNextWatchNowFocusRequester.safeRequestFocus()
                        } else if (isSkipPillVisible && !isSkipPillFocused) {
                            skipPillFocusRequester.safeRequestFocus()
                        } else if (isDpadUp &&
                            visibleUpgradePrompt != null &&
                            !isUpgradePromptFocused
                        ) {
                            // Kullanıcı açıkça D-Pad Yukarı basarsa köşe onay çubuğuna ulaşabilir
                            // (çubuk ekrana çıktığında odağı asla zorla çekmez).
                            upgradePromptFocusRequester.safeRequestFocus()
                        } else if (isDpadUp &&
                            !isLiveTv &&
                            !isXRayPanelOpen &&
                            !isEpisodeDrawerOpen
                        ) {
                            openXRayPanel()
                        } else {
                            areControlsVisible = true
                            controlsInteractionNonce++
                        }
                        return@onPreviewKeyEvent true
                    } else if (areControlsVisible &&
                        isDpadUp &&
                        !isLiveTv &&
                        errorMessage == null &&
                        !isXRayPanelOpen &&
                        !isEpisodeDrawerOpen
                    ) {
                        openXRayPanel()
                        return@onPreviewKeyEvent true
                    } else {
                        return@onPreviewKeyEvent false
                    }
                }

                when (keyEvent.key) {
                    Key.MediaPlayPause, Key.Spacebar -> {
                        togglePlayPauseFromRemote()
                        true
                    }
                    Key.MediaPlay -> {
                        activeExoPlayer?.play()
                        qualityPulseTrigger++
                        controlsInteractionNonce++
                        true
                    }
                    Key.MediaPause, Key.MediaStop -> {
                        activeExoPlayer?.pause()
                        areControlsVisible = true
                        controlsInteractionNonce++
                        true
                    }
                    Key.MediaFastForward -> {
                        if (!isLiveTv && errorMessage == null) {
                            val repeatCount = keyEvent.nativeKeyEvent.repeatCount
                            if (repeatCount == 0) {
                                pendingHold2xKey = Key.MediaFastForward
                                hold2xKeyJob?.cancel()
                                hold2xKeyJob = recoveryScope.launch {
                                    delay(300L)
                                    if (pendingHold2xKey == Key.MediaFastForward) {
                                        startTemporary2xSpeed()
                                    }
                                }
                            } else {
                                hold2xKeyJob?.cancel()
                                if (pendingHold2xKey == Key.MediaFastForward || isHold2xSpeedActive) {
                                    startTemporary2xSpeed()
                                }
                            }
                        } else {
                            seekByDeltaMs(10_000L)
                            areControlsVisible = true
                            controlsInteractionNonce++
                        }
                        true
                    }
                    Key.MediaSkipForward -> {
                        seekByDeltaMs(10_000L)
                        areControlsVisible = true
                        controlsInteractionNonce++
                        true
                    }
                    Key.MediaRewind, Key.MediaSkipBackward -> {
                        seekByDeltaMs(-10_000L)
                        areControlsVisible = true
                        controlsInteractionNonce++
                        true
                    }
                    Key.ChannelUp, Key.PageUp -> {
                        if (hasAdjacentLiveChannels && !isSwitchingSource) {
                            latestOnPlayNextLiveChannel()
                            controlsInteractionNonce++
                            true
                        } else {
                            false
                        }
                    }
                    Key.ChannelDown, Key.PageDown -> {
                        if (hasAdjacentLiveChannels && !isSwitchingSource) {
                            latestOnPlayPreviousLiveChannel()
                            controlsInteractionNonce++
                            true
                        } else {
                            false
                        }
                    }
                    Key.MediaNext -> {
                        when {
                            hasAdjacentLiveChannels && !isSwitchingSource -> {
                                latestOnPlayNextLiveChannel()
                                controlsInteractionNonce++
                                true
                            }
                            hasNextEpisode && !isSwitchingSource -> {
                                latestOnPlayNextEpisode()
                                true
                            }
                            else -> false
                        }
                    }
                    Key.MediaPrevious -> {
                        when {
                            hasAdjacentLiveChannels && !isSwitchingSource -> {
                                latestOnPlayPreviousLiveChannel()
                                controlsInteractionNonce++
                                true
                            }
                            hasPreviousEpisode && !isSwitchingSource -> {
                                latestOnPlayPreviousEpisode()
                                true
                            }
                            else -> false
                        }
                    }
                    Key.Menu, Key.Info -> {
                        areControlsVisible = !areControlsVisible
                        controlsInteractionNonce++
                        true
                    }
                    Key.DirectionCenter, Key.Enter, Key.NumPadEnter -> {
                        if (!areControlsVisible && errorMessage == null) {
                            if ((isAutoNextCardVisible && isAutoNextCardFocused) ||
                                (isSkipPillVisible && isSkipPillFocused) ||
                                (visibleUpgradePrompt != null && isUpgradePromptFocused)
                            ) {
                                false
                            } else {
                                areControlsVisible = true
                                controlsInteractionNonce++
                                true
                            }
                        } else {
                            false
                        }
                    }
                    else -> false
                }
            }
            .focusRequester(playerRootFocusRequester)
            .focusable()
    ) {
        val actorOverlayProgress = if (selectedOverlayActor != null) {
            actorOverlayAnimatable.value.coerceIn(0f, 1f)
        } else {
            0f
        }

        val showMobileCastStrip = !isTv &&
            !isLiveTv &&
            areControlsVisible &&
            !isFillLoadingVisible &&
            !isXRayPanelOpen &&
            !isEpisodeDrawerOpen &&
            activeModal == PlayerSettingsModal.NONE &&
            errorMessage == null &&
            xrayCastList.isNotEmpty()

        // Use hardware overlay SurfaceView on Android TV / Fire TV Stick for zero-copy decoding & lower RAM,
        // while preserving TextureView on mobile devices to avoid Samsung One UI SurfaceView hole-punching issues.
        val playerLayoutRes = if (isTv) R.layout.view_exo_player_tv else R.layout.view_exo_player
        
        val aspectRatioModifier = when (currentAspectRatio) {
            com.example.falcontv.data.model.VideoAspectRatio.AR_16_9 -> Modifier.fillMaxSize().aspectRatio(16f/9f, matchHeightConstraintsFirst = false)
            com.example.falcontv.data.model.VideoAspectRatio.AR_4_3 -> Modifier.fillMaxSize().aspectRatio(4f/3f, matchHeightConstraintsFirst = false)
            com.example.falcontv.data.model.VideoAspectRatio.AR_1_1 -> Modifier.fillMaxSize().aspectRatio(1f/1f, matchHeightConstraintsFirst = false)
            else -> Modifier.fillMaxSize()
        }

        // Video playback surface layer (strictly BELOW all HUD controls, buttons, seekbar, episode drawer, and mobile cast LazyRow):
        // Outer Box handles mobile single-tap / double-tap edge seek via detectTapGestures;
        // Inner Box handles vertical volume/brightness drag + hold-for-2x (consuming events before outer tap detector when active).
        val mobileTapGestureModifier = if (!isTv) {
            Modifier.pointerInput(
                showLiveChannelDrawer,
                isQuickChannelStripVisible,
                isLiveTv,
                isEpisodeDrawerOpen,
                isXRayPanelOpen,
                isActorOverlayOpen,
                showMobileCastStrip
            ) {
                detectTapGestures(
                    onTap = { offset ->
                        if (isEpisodeDrawerOpen || isXRayPanelOpen || isActorOverlayOpen) return@detectTapGestures
                        val quickRect = if (isQuickChannelStripVisible && showLiveChannelDrawer) {
                            quickChannelStripBounds
                        } else {
                            null
                        }
                        if (quickRect != null && quickRect.contains(offset)) {
                            quickChannelStripNonce++
                            return@detectTapGestures
                        }
                        val drawerRect = if (areControlsVisible && showLiveChannelDrawer) {
                            liveChannelDrawerBounds
                        } else {
                            null
                        }
                        if (drawerRect != null && drawerRect.contains(offset)) {
                            controlsInteractionNonce++
                            return@detectTapGestures
                        }
                        val castRect = if (showMobileCastStrip) mobileCastStripBounds else null
                        if (castRect != null && castRect.contains(offset)) {
                            controlsInteractionNonce++
                            return@detectTapGestures
                        }
                        if (isAmbientModeActive) {
                            ambientStage = PauseAmbientStage.NONE
                            areControlsVisible = true
                            controlsInteractionNonce++
                        } else {
                            areControlsVisible = !areControlsVisible
                            if (areControlsVisible) {
                                controlsInteractionNonce++
                            }
                        }
                    },
                    onDoubleTap = { offset ->
                        if (isLiveTv ||
                            activeModal != PlayerSettingsModal.NONE ||
                            errorMessage != null ||
                            isFillLoadingVisible ||
                            isEpisodeDrawerOpen ||
                            isXRayPanelOpen ||
                            isActorOverlayOpen ||
                            isAmbientModeActive
                        ) {
                            return@detectTapGestures
                        }
                        val quickRect = if (isQuickChannelStripVisible && showLiveChannelDrawer) {
                            quickChannelStripBounds
                        } else {
                            null
                        }
                        if (quickRect != null && quickRect.contains(offset)) return@detectTapGestures
                        val drawerRect = if (areControlsVisible && showLiveChannelDrawer) {
                            liveChannelDrawerBounds
                        } else {
                            null
                        }
                        if (drawerRect != null && drawerRect.contains(offset)) return@detectTapGestures
                        val castRect = if (showMobileCastStrip) mobileCastStripBounds else null
                        if (castRect != null && castRect.contains(offset)) return@detectTapGestures

                        val widthPx = size.width.toFloat().coerceAtLeast(1f)
                        val xRatio = offset.x / widthPx
                        when {
                            xRatio <= 0.35f -> {
                                seekByDeltaMs(-10_000L)
                                val nextAcc = if (doubleTapSeekSide == -1) doubleTapSeekAccumulatedSec + 10 else 10
                                doubleTapSeekSide = -1
                                doubleTapSeekAccumulatedSec = nextAcc
                                doubleTapSeekDisplaySec = nextAcc
                                doubleTapSeekNonce++
                            }
                            xRatio >= 0.65f -> {
                                seekByDeltaMs(10_000L)
                                val nextAcc = if (doubleTapSeekSide == 1) doubleTapSeekAccumulatedSec + 10 else 10
                                doubleTapSeekSide = 1
                                doubleTapSeekAccumulatedSec = nextAcc
                                doubleTapSeekDisplaySec = nextAcc
                                doubleTapSeekNonce++
                            }
                            else -> {
                                // Orta alan (0.35f .. 0.65f): çift tık ileri/geri sarmaz
                            }
                        }
                    }
                )
            }
        } else {
            Modifier
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(mobileTapGestureModifier),
            contentAlignment = androidx.compose.ui.Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(
                        showLiveChannelDrawer,
                        isQuickChannelStripVisible,
                        isLiveTv,
                        isTv,
                        isEpisodeDrawerOpen,
                        isXRayPanelOpen,
                        isActorOverlayOpen,
                        showMobileCastStrip
                    ) {
                        val topControlsGuardPx = with(density) { 64.dp.toPx() }
                        val bottomControlsGuardPx = with(density) { 108.dp.toPx() }
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = true)
                            if (isEpisodeDrawerOpen || isXRayPanelOpen || isActorOverlayOpen) {
                                return@awaitEachGesture
                            }
                            val downPos = down.position
                            // Let Quick EPG mini channel strip consume its own taps and scrolling
                            val quickRect = if (isQuickChannelStripVisible && showLiveChannelDrawer) {
                                quickChannelStripBounds
                            } else {
                                null
                            }
                            if (quickRect != null && quickRect.contains(downPos)) {
                                quickChannelStripNonce++
                                return@awaitEachGesture
                            }
                            // Let the left Live TV channel list consume its own taps and vertical scrolling
                            // without triggering screen brightness drag or closing the HUD overlay.
                            val drawerRect = if (areControlsVisible && showLiveChannelDrawer) {
                                liveChannelDrawerBounds
                            } else {
                                null
                            }
                            if (drawerRect != null && drawerRect.contains(downPos)) {
                                controlsInteractionNonce++
                                return@awaitEachGesture
                            }
                            // Let the mobile horizontal cast strip consume its own touch/scroll without drag conflict
                            val castRect = if (showMobileCastStrip) mobileCastStripBounds else null
                            if (castRect != null && castRect.contains(downPos)) {
                                controlsInteractionNonce++
                                return@awaitEachGesture
                            }
                            val boxW = size.width.toFloat().coerceAtLeast(1f)
                            val boxH = size.height.toFloat().coerceAtLeast(1f)
                            val touchSlop = viewConfiguration.touchSlop

                            val inEdgeGuard = downPos.y < edgeGuardTopBottomPx ||
                                downPos.y > (boxH - edgeGuardTopBottomPx) ||
                                downPos.x < edgeGuardSidePx ||
                                downPos.x > (boxW - edgeGuardSidePx)
                            val inControlsBand = areControlsVisible && (
                                downPos.y < topControlsGuardPx || downPos.y > (boxH - bottomControlsGuardPx)
                            )
                            val canHoldFor2x = !isTv &&
                                !isLiveTv &&
                                !inEdgeGuard &&
                                !inControlsBand &&
                                downPos.x >= boxW * 0.25f &&
                                activeModal == PlayerSettingsModal.NONE &&
                                errorMessage == null &&
                                !isFillLoadingVisible &&
                                !isEpisodeDrawerOpen &&
                                !isXRayPanelOpen
                            val hold2xThresholdMs = viewConfiguration.longPressTimeoutMillis.coerceIn(280L, 420L)
                            val pressStartMs = System.currentTimeMillis()
                            var isLongPress2xTriggered = false

                            var totalDx = 0f
                            var totalDy = 0f
                            var activeGesture: PlayerGestureType? = null
                            var canceledByChild = false
                            var currentFraction = 0.5f
                            var maxVolume = 15

                            try {
                                while (true) {
                                    val waitingForHold2x = canHoldFor2x &&
                                        !isLongPress2xTriggered &&
                                        activeGesture == null &&
                                        !canceledByChild &&
                                        abs(totalDx) <= touchSlop &&
                                        abs(totalDy) <= touchSlop
                                    val event = if (waitingForHold2x) {
                                        val remainingMs = (hold2xThresholdMs - (System.currentTimeMillis() - pressStartMs))
                                            .coerceAtLeast(1L)
                                        withTimeoutOrNull(remainingMs) { awaitPointerEvent() }
                                    } else {
                                        awaitPointerEvent()
                                    }

                                    if (event == null) {
                                        // Hold threshold reached without dragging -> activate temporary 2x speed
                                        if (activeModal == PlayerSettingsModal.NONE &&
                                            errorMessage == null &&
                                            !isLiveTv &&
                                            !isFillLoadingVisible &&
                                            !isXRayPanelOpen
                                        ) {
                                            isLongPress2xTriggered = true
                                            startTemporary2xSpeed()
                                        }
                                        continue
                                    }

                                    val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                    if (!change.pressed) {
                                        if (isLongPress2xTriggered || activeGesture != null) {
                                            change.consume()
                                        } else if (isTv && !canceledByChild && !change.isConsumed) {
                                            if (isAmbientModeActive) {
                                                ambientStage = PauseAmbientStage.NONE
                                                areControlsVisible = true
                                                controlsInteractionNonce++
                                            } else {
                                                areControlsVisible = !areControlsVisible
                                            }
                                        }
                                        if (activeGesture != null) {
                                            isGestureDragging = false
                                            gestureHudNonce++
                                        }
                                        break
                                    }

                                    if (isLongPress2xTriggered) {
                                        change.consume()
                                        continue
                                    }

                                    if (change.isConsumed && activeGesture == null) {
                                        break
                                    }

                                    val delta = change.positionChange()
                                    totalDx += delta.x
                                    totalDy += delta.y

                                    if (activeGesture == null &&
                                        !inEdgeGuard &&
                                        activeModal == PlayerSettingsModal.NONE &&
                                        errorMessage == null
                                    ) {
                                        if (abs(totalDy) > touchSlop && abs(totalDy) > abs(totalDx) * 1.25f) {
                                            activeGesture = if (downPos.x >= boxW / 2f) {
                                                PlayerGestureType.VOLUME
                                            } else {
                                                PlayerGestureType.BRIGHTNESS
                                            }
                                            isGestureDragging = true
                                            when (activeGesture) {
                                                PlayerGestureType.VOLUME -> {
                                                    val am = audioManager
                                                    maxVolume = am?.getStreamMaxVolume(AudioManager.STREAM_MUSIC)?.coerceAtLeast(1) ?: 15
                                                    val curVol = am?.getStreamVolume(AudioManager.STREAM_MUSIC) ?: 0
                                                    currentFraction = (curVol.toFloat() / maxVolume.toFloat()).coerceIn(0f, 1f)
                                                    gestureHud = PlayerGestureHud(
                                                        type = PlayerGestureType.VOLUME,
                                                        percent = (currentFraction * 100f).roundToInt().coerceIn(0, 100)
                                                    )
                                                }
                                                PlayerGestureType.BRIGHTNESS -> {
                                                    val winBrightness = activity?.window?.attributes?.screenBrightness ?: -1f
                                                    currentFraction = if (winBrightness in 0.01f..1f) {
                                                        winBrightness
                                                    } else {
                                                        val sysVal = runCatching {
                                                            Settings.System.getInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS, 128)
                                                        }.getOrDefault(128)
                                                        (sysVal / 255f).coerceIn(0.05f, 1f)
                                                    }
                                                    gestureHud = PlayerGestureHud(
                                                        type = PlayerGestureType.BRIGHTNESS,
                                                        percent = (currentFraction * 100f).roundToInt().coerceIn(1, 100)
                                                    )
                                                }
                                            }
                                        } else if (abs(totalDx) > touchSlop * 2f) {
                                            canceledByChild = true
                                        }
                                    }

                                    val gesture = activeGesture
                                    if (gesture != null && delta.y != 0f) {
                                        change.consume()
                                        val deltaFraction = -delta.y / (boxH * 0.65f)
                                        when (gesture) {
                                            PlayerGestureType.VOLUME -> {
                                                currentFraction = (currentFraction + deltaFraction).coerceIn(0f, 1f)
                                                val targetStep = (currentFraction * maxVolume).roundToInt().coerceIn(0, maxVolume)
                                                runCatching {
                                                    audioManager?.setStreamVolume(AudioManager.STREAM_MUSIC, targetStep, 0)
                                                }
                                                gestureHud = PlayerGestureHud(
                                                    type = PlayerGestureType.VOLUME,
                                                    percent = (currentFraction * 100f).roundToInt().coerceIn(0, 100)
                                                )
                                            }
                                            PlayerGestureType.BRIGHTNESS -> {
                                                currentFraction = (currentFraction + deltaFraction).coerceIn(0.01f, 1f)
                                                activity?.window?.let { win ->
                                                    val lp = win.attributes
                                                    lp.screenBrightness = currentFraction
                                                    win.attributes = lp
                                                }
                                                gestureHud = PlayerGestureHud(
                                                    type = PlayerGestureType.BRIGHTNESS,
                                                    percent = (currentFraction * 100f).roundToInt().coerceIn(1, 100)
                                                )
                                            }
                                        }
                                    }
                                }
                            } finally {
                                if (isLongPress2xTriggered) {
                                    stopTemporary2xSpeed()
                                }
                                if (isGestureDragging) {
                                    isGestureDragging = false
                                    gestureHudNonce++
                                }
                            }
                        }
                    },
                contentAlignment = androidx.compose.ui.Alignment.Center
            ) {
                AndroidView(
                    factory = { ctx ->
                        val container = FrameLayout(ctx)
                        (LayoutInflater.from(ctx).inflate(playerLayoutRes, container, false) as PlayerView).apply {
                            useController = false
                            isFocusable = false
                            isFocusableInTouchMode = false
                            descendantFocusability = ViewGroup.FOCUS_BLOCK_DESCENDANTS
                            player = activeExoPlayer
                            keepScreenOn = shouldKeepScreenOn
                            playerViewRef = this
                            subtitleView?.visibility = if (useCustomDelayedSubtitleOverlay) {
                                android.view.View.INVISIBLE
                            } else {
                                android.view.View.VISIBLE
                            }
                            applySubtitleStyleToView(subtitleView, livePlaybackSettings, subtitleBottomPaddingFraction)
                        }
                    },
                    update = { view ->
                        playerViewRef = view
                        if (view.useController) {
                            view.useController = false
                        }
                        if (view.isFocusable) {
                            view.isFocusable = false
                        }
                        if (view.isFocusableInTouchMode) {
                            view.isFocusableInTouchMode = false
                        }
                        if (view.descendantFocusability != ViewGroup.FOCUS_BLOCK_DESCENDANTS) {
                            view.descendantFocusability = ViewGroup.FOCUS_BLOCK_DESCENDANTS
                        }
                        if (view.player !== activeExoPlayer) {
                            view.player = activeExoPlayer
                        }
                        if (view.keepScreenOn != shouldKeepScreenOn) {
                            view.keepScreenOn = shouldKeepScreenOn
                        }
                        view.resizeMode = when (currentAspectRatio) {
                            com.example.falcontv.data.model.VideoAspectRatio.FIT -> AspectRatioFrameLayout.RESIZE_MODE_FIT
                            com.example.falcontv.data.model.VideoAspectRatio.ZOOM -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                            com.example.falcontv.data.model.VideoAspectRatio.FILL -> AspectRatioFrameLayout.RESIZE_MODE_FILL
                            else -> AspectRatioFrameLayout.RESIZE_MODE_FILL // for fixed aspect ratios via Compose Modifier
                        }
                        view.subtitleView?.visibility = if (useCustomDelayedSubtitleOverlay) {
                            android.view.View.INVISIBLE
                        } else {
                            android.view.View.VISIBLE
                        }
                        applySubtitleStyleToView(view.subtitleView, livePlaybackSettings, subtitleBottomPaddingFraction)
                    },
                    onRelease = { view ->
                        if (playerViewRef === view) {
                            playerViewRef = null
                        }
                        view.keepScreenOn = false
                        view.player = null
                    },
                    modifier = aspectRatioModifier
                )

                if (useCustomDelayedSubtitleOverlay) {
                    DelayedSubtitleOverlay(
                        textLines = activeDelayedTextLines,
                        embeddedCues = activeDelayedEmbeddedCues,
                        playbackSettings = livePlaybackSettings,
                        bottomPaddingFraction = subtitleBottomPaddingFraction,
                        modifier = aspectRatioModifier
                    )
                }
            }
        }

        // --- PAUSE FULL-SCREEN DARK SCRIM ---
        val showPauseScrim = !isPlaying && pausedContentInfo != null && !isXRayPanelOpen && areControlsVisible
        val pauseScrimAlpha by animateFloatAsState(
            targetValue = if (showPauseScrim) 1f else 0f,
            animationSpec = tween(durationMillis = 260, easing = LinearEasing),
            label = "PauseScrimAlpha"
        )
        if (pauseScrimAlpha > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = pauseScrimAlpha }
            ) {
                // Background Poster Texture
                val scrimUrl = pausedContentInfo?.posterUrl ?: ""
                if (scrimUrl.isNotBlank()) {
                    coil.compose.AsyncImage(
                        model = scrimUrl,
                        contentDescription = null,
                        contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .alpha(0.12f)
                    )
                }

                // Deep Navy Horizontal Gradient Scrim
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            androidx.compose.ui.graphics.Brush.horizontalGradient(
                                colors = listOf(
                                    Color(0xFF050814).copy(alpha = 0.86f),
                                    Color(0xFF070C1C).copy(alpha = 0.76f),
                                    Color(0xFF0A0F24).copy(alpha = 0.68f)
                                )
                            )
                        )
                )

                // Top / Bottom Vignette for readability
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            androidx.compose.ui.graphics.Brush.verticalGradient(
                                0.0f to Color(0xFF050814).copy(alpha = 0.40f),
                                0.16f to Color.Transparent,
                                0.80f to Color.Transparent,
                                1.0f to Color(0xFF050814).copy(alpha = 0.40f)
                            )
                        )
                )

                // Ambient glow Top-Left
                val ambientAccentPrimary = MaterialTheme.colorScheme.primary
                val ambientAccentSecondary = MaterialTheme.colorScheme.secondary
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            androidx.compose.ui.graphics.Brush.linearGradient(
                                0.0f to ambientAccentPrimary.copy(alpha = 0.10f),
                                0.4f to Color.Transparent
                            )
                        )
                )
                // Ambient glow Bottom-Right
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            androidx.compose.ui.graphics.Brush.linearGradient(
                                0.0f to Color.Transparent,
                                0.6f to Color.Transparent,
                                1.0f to ambientAccentSecondary.copy(alpha = 0.07f)
                            )
                        )
                )
            }
        }

        // Mobile Double-Tap Left/Right Edge Seek Visual Feedback (non-interactive overlay)
        if (!isTv && !isLiveTv) {
            AnimatedVisibility(
                visible = doubleTapSeekSide < 0 &&
                    errorMessage == null &&
                    activeModal == PlayerSettingsModal.NONE &&
                    !isFillLoadingVisible,
                enter = fadeIn(animationSpec = tween(durationMillis = 140)),
                exit = fadeOut(animationSpec = tween(durationMillis = 260)),
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .fillMaxWidth(0.35f)
                    .fillMaxHeight()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(topEndPercent = 50, bottomEndPercent = 50))
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    Color.Black.copy(alpha = 0.44f),
                                    Color.Black.copy(alpha = 0.16f)
                                )
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = Color(0xCC12141C),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Replay10,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "-$doubleTapSeekDisplaySec sn",
                                color = Color.White,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = doubleTapSeekSide > 0 &&
                    errorMessage == null &&
                    activeModal == PlayerSettingsModal.NONE &&
                    !isFillLoadingVisible,
                enter = fadeIn(animationSpec = tween(durationMillis = 140)),
                exit = fadeOut(animationSpec = tween(durationMillis = 260)),
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .fillMaxWidth(0.35f)
                    .fillMaxHeight()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(topStartPercent = 50, bottomStartPercent = 50))
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    Color.Black.copy(alpha = 0.16f),
                                    Color.Black.copy(alpha = 0.44f)
                                )
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = Color(0xCC12141C),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "+$doubleTapSeekDisplaySec sn",
                                color = Color.White,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Icon(
                                imageVector = Icons.Default.Forward10,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }

        // HUD Controls Overlay (Canlı TV'de yükleme overlay'inin üstünde zIndex ile anında erişilebilir)
        AnimatedVisibility(
            visible = areControlsVisible && (!isFillLoadingVisible || isLiveTv) && errorMessage == null && !isXRayPanelOpen,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .fillMaxSize()
                .zIndex(if (isLiveTv) 20f else 1f)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = (1f - actorOverlayProgress * 0.90f).coerceIn(0.10f, 1f) }
                    .background(Color.Black.copy(alpha = 0.45f))
            ) {
                // Top Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .tvSafeOverscanPadding(isTv = isTv, horizontal = 20.dp, vertical = 4.dp)
                        .padding(start = 10.dp, end = 10.dp, top = 2.dp, bottom = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(if (isTv) 44.dp else 40.dp)
                            .tvFocusHighlight(shape = CircleShape, scaleOnFocus = 1.08f)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = onBack
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Geri",
                            tint = Color.White
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = if (isTv) 0.dp else 12.dp)
                    ) {
                        Text(
                            text = mediaItem.title,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Mobile-only compact horizontal cast strip (auto-opens with controls when valid cast exists)
                if (showMobileCastStrip) {
                    DisposableEffect(Unit) {
                        onDispose { mobileCastStripBounds = null }
                    }
                    LazyRow(
                        state = mobileCastListState,
                        contentPadding = PaddingValues(horizontal = 14.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.TopStart)
                            .statusBarsPadding()
                            .padding(top = 48.dp)
                            .onGloballyPositioned { coords ->
                                mobileCastStripBounds = coords.boundsInRoot()
                            }
                    ) {
                        items(
                            items = xrayCastList,
                            key = { actor -> actor.id }
                        ) { actor ->
                            val initials = remember(actor.name) {
                                actor.name
                                    .trim()
                                    .split(Regex("\\s+"))
                                    .filter { it.isNotEmpty() }
                                    .take(2)
                                    .joinToString("") { it.first().uppercaseChar().toString() }
                            }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = Color(0xCC11131D),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                                modifier = Modifier
                                    .onGloballyPositioned { coords ->
                                        actorCardBoundsMap[actor.id] = coords.boundsInRoot()
                                    }
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                        enabled = !isActorOverlayOpen
                                    ) {
                                        controlsInteractionNonce++
                                        openActorDetailOverlay(actor)
                                    }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .widthIn(min = 120.dp, max = 184.dp)
                                        .padding(horizontal = 8.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (actor.fullProfileUrl.isNotBlank()) {
                                        AsyncImage(
                                            model = actor.fullProfileUrl,
                                            contentDescription = actor.name,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .size(34.dp)
                                                .clip(CircleShape)
                                                .background(Color.White.copy(alpha = 0.10f))
                                        )
                                    } else {
                                        Box(
                                            modifier = Modifier
                                                .size(34.dp)
                                                .clip(CircleShape)
                                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.30f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (initials.isNotEmpty()) {
                                                Text(
                                                    text = initials,
                                                    color = Color.White,
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1
                                                )
                                            } else {
                                                Icon(
                                                    imageVector = Icons.Default.Person,
                                                    contentDescription = null,
                                                    tint = Color.White.copy(alpha = 0.78f),
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    }

                                    Column(
                                        verticalArrangement = Arrangement.spacedBy(1.dp)
                                    ) {
                                        Text(
                                            text = actor.name,
                                            color = Color.White,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        val charName = actor.character?.trim()
                                        if (!charName.isNullOrBlank()) {
                                            Text(
                                                text = charName,
                                                color = Color.White.copy(alpha = 0.70f),
                                                fontSize = 10.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Left Semi-Transparent Channel List Overlay (Live TV)
                val liveDrawerWidth = when {
                    isTv -> 252.dp
                    isLandscape -> 224.dp
                    else -> 192.dp
                }
                if (showLiveChannelDrawer) {
                    DisposableEffect(Unit) {
                        onDispose { liveChannelDrawerBounds = null }
                    }
                    LiveTvPlayerChannelDrawer(
                        channels = liveTvChannels,
                        activeChannelIndex = activeLiveChannelIndex,
                        favoriteKeySet = liveTvFavoriteKeySet,
                        epgMap = liveTvEpgMap,
                        epgNowMs = epgNowMs,
                        listState = liveChannelListState,
                        activeChannelFocusRequester = activeLiveChannelFocusRequester,
                        hasAdjacentChannels = hasAdjacentLiveChannels,
                        isSwitching = isSwitchingSource,
                        onSelectChannel = { channel ->
                            controlsInteractionNonce++
                            latestOnSelectLiveTvChannel(channel)
                        },
                        onPreviousChannel = {
                            controlsInteractionNonce++
                            latestOnPlayPreviousLiveChannel()
                        },
                        onNextChannel = {
                            controlsInteractionNonce++
                            latestOnPlayNextLiveChannel()
                        },
                        onMoveFocusToControls = {
                            controlsInteractionNonce++
                            playPauseFocusRequester.safeRequestFocus()
                        },
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .statusBarsPadding()
                            .navigationBarsPadding()
                            .tvSafeOverscanPadding(isTv = isTv, horizontal = 20.dp, vertical = 10.dp)
                            .padding(
                                start = 12.dp,
                                top = if (isTv) 62.dp else 58.dp,
                                bottom = if (isTv) 68.dp else 64.dp
                            )
                            .width(liveDrawerWidth)
                            .fillMaxHeight()
                            .onGloballyPositioned { coords ->
                                liveChannelDrawerBounds = coords.boundsInRoot()
                            }
                    )
                }

                // Center Controls:
                // - Live TV: [Önceki Kanal] — [Oynat/Durdur] — [Sonraki Kanal] (shifted right of channel list in landscape)
                // - Movies/Series: [Prev Episode] — [10s Geri] — [Oynat/Durdur] — [10s İleri] — [Next Episode]
                val centerControlsHorizontalOffset = if (showLiveChannelDrawer && (isLandscape || isTv)) {
                    (liveDrawerWidth / 2) + 8.dp
                } else {
                    0.dp
                }
                if (isLiveTv) {
                    Row(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .offset(x = centerControlsHorizontalOffset),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(18.dp)
                    ) {
                        if (hasAdjacentLiveChannels) {
                            LiveChannelTransportButton(
                                icon = Icons.Default.SkipPrevious,
                                label = "Önceki",
                                channelName = previousLiveChannelName,
                                enabled = !isSwitchingSource,
                                onClick = {
                                    controlsInteractionNonce++
                                    latestOnPlayPreviousLiveChannel()
                                }
                            )
                        }

                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .size(64.dp)
                                .focusRequester(playPauseFocusRequester)
                                .tvFocusHighlight(
                                    shape = CircleShape,
                                    borderWidth = 3.dp,
                                    scaleOnFocus = 1.10f
                                )
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = {
                                        togglePlayPauseFromRemote()
                                    }
                                )
                        ) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = "Oynat/Durdur",
                                tint = Color.White,
                                modifier = Modifier
                                    .padding(14.dp)
                                    .fillMaxSize()
                            )
                        }

                        if (hasAdjacentLiveChannels) {
                            LiveChannelTransportButton(
                                icon = Icons.Default.SkipNext,
                                label = "Sonraki",
                                channelName = nextLiveChannelName,
                                enabled = !isSwitchingSource,
                                onClick = {
                                    controlsInteractionNonce++
                                    latestOnPlayNextLiveChannel()
                                }
                            )
                        }
                    }
                } else {
                    val showPausedSideCard = pausedContentInfo != null &&
                        !isPlaying &&
                        hasReachedReady &&
                        !isBuffering &&
                        !isSwitchingSource &&
                        errorMessage == null &&
                        activeModal == PlayerSettingsModal.NONE &&
                        !isFillLoadingVisible
                    val showEpisodeTransport = isSeries || hasPreviousEpisode || hasNextEpisode
                    Row(
                        modifier = Modifier
                            .align(Alignment.Center),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(
                            if (showEpisodeTransport) {
                                if (isTv) 16.dp else 28.dp
                            } else {
                                24.dp
                            }
                        )
                    ) {
                        if (showEpisodeTransport) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .tvFocusHighlight(
                                        shape = CircleShape,
                                        scaleOnFocus = 1.12f,
                                        focusedBackgroundColor = Color.White.copy(alpha = 0.16f)
                                    )
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                        enabled = hasPreviousEpisode && !isSwitchingSource,
                                        onClick = { latestOnPlayPreviousEpisode() }
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.SkipPrevious,
                                    contentDescription = "Önceki Bölüm",
                                    tint = if (hasPreviousEpisode) Color.White else Color.White.copy(alpha = 0.32f),
                                    modifier = Modifier.size(34.dp)
                                )
                            }
                        }

                        if (isTv) {
                            Box(
                                modifier = Modifier
                                    .size(52.dp)
                                    .tvFocusHighlight(
                                        shape = CircleShape,
                                        scaleOnFocus = 1.12f,
                                        focusedBackgroundColor = Color.White.copy(alpha = 0.16f)
                                    )
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                        onClick = { seekByDeltaMs(-10_000L) }
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Replay10,
                                    contentDescription = "10s Geri",
                                    tint = Color.White,
                                    modifier = Modifier
                                        .padding(4.dp)
                                        .fillMaxSize()
                                )
                            }
                        }

                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .size(66.dp)
                                .focusRequester(playPauseFocusRequester)
                                .tvFocusHighlight(
                                    shape = CircleShape,
                                    borderWidth = 3.dp,
                                    scaleOnFocus = 1.10f
                                )
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = {
                                        togglePlayPauseFromRemote()
                                    }
                                )
                        ) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = "Oynat/Durdur",
                                tint = Color.White,
                                modifier = Modifier
                                    .padding(14.dp)
                                    .fillMaxSize()
                            )
                        }

                        if (isTv) {
                            Box(
                                modifier = Modifier
                                    .size(52.dp)
                                    .tvFocusHighlight(
                                        shape = CircleShape,
                                        scaleOnFocus = 1.12f,
                                        focusedBackgroundColor = Color.White.copy(alpha = 0.16f)
                                    )
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                        onClick = { seekByDeltaMs(10_000L) }
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Forward10,
                                    contentDescription = "10s İleri",
                                    tint = Color.White,
                                    modifier = Modifier
                                        .padding(4.dp)
                                        .fillMaxSize()
                                )
                            }
                        }

                        if (showEpisodeTransport) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .tvFocusHighlight(
                                        shape = CircleShape,
                                        scaleOnFocus = 1.12f,
                                        focusedBackgroundColor = Color.White.copy(alpha = 0.16f)
                                    )
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                        enabled = hasNextEpisode && !isSwitchingSource,
                                        onClick = { latestOnPlayNextEpisode() }
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.SkipNext,
                                    contentDescription = "Sonraki Bölüm",
                                    tint = if (hasNextEpisode) Color.White else Color.White.copy(alpha = 0.32f),
                                    modifier = Modifier.size(34.dp)
                                )
                            }
                        }
                    }
                }

                // Bottom Seekbar + Audio / Subtitle / Quality / Speed Toolbar
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .tvSafeOverscanPadding(isTv = isTv, horizontal = 22.dp, vertical = 12.dp)
                        .padding(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 10.dp)
                ) {
                    val displayedPositionMs = scrubPositionMs ?: currentPositionMs

                    if (!isLiveTv) {
                        // Material Slider keeps a 48.dp touch target around the 4-6.dp track (~21.dp transparent top area).
                        // Nudge timestamps down 14.dp so they sit ~3-4.dp above the visible bar/thumb without shrinking Slider touch area.
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 6.dp)
                                .offset(y = if (totalDurationMs > 0) 14.dp else 0.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = formatTime(displayedPositionMs),
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                val endStr = if (totalDurationMs > 0) {
                                    val remainingMs = (totalDurationMs - displayedPositionMs).coerceAtLeast(0)
                                    val endCal = java.util.Calendar.getInstance().apply { add(java.util.Calendar.MILLISECOND, remainingMs.toInt()) }
                                    val endFormatter = java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault())
                                    "Bitiş ${endFormatter.format(endCal.time)}"
                                } else null
                                
                                if (endStr != null) {
                                    Text(
                                        text = endStr,
                                        color = Color.White.copy(alpha = 0.5f),
                                        fontSize = 10.sp,
                                        modifier = Modifier.padding(end = 6.dp)
                                    )
                                }
                                Text(
                                    text = if (totalDurationMs > 0) formatTime(totalDurationMs) else "CANLI YAYIN",
                                    color = MaterialTheme.colorScheme.primary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        if (totalDurationMs > 0) {
                            DisposableEffect(Unit) {
                                onDispose { isSeekBarFocused = false }
                            }
                            val maxRange = totalDurationMs.toFloat().coerceAtLeast(1f)
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .focusRequester(seekBarFocusRequester)
                                    .onFocusChanged { isSeekBarFocused = it.hasFocus }
                                    .tvFocusHighlight(
                                        shape = RoundedCornerShape(10.dp),
                                        scaleFactor = 1.0f,
                                        focusedBackgroundColor = Color.White.copy(alpha = 0.10f),
                                        includeChildFocus = true
                                    )
                                    .clip(RoundedCornerShape(10.dp))
                                    .onPreviewKeyEvent { keyEvent ->
                                        if (keyEvent.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                                        when (keyEvent.key) {
                                            Key.DirectionUp -> {
                                                commitPendingTapScrubImmediately()
                                                seekBarFocusRequestedAtMs = 0L
                                                focusManager.moveFocus(FocusDirection.Up)
                                                true
                                            }
                                            Key.DirectionDown -> {
                                                commitPendingTapScrubImmediately()
                                                seekBarFocusRequestedAtMs = 0L
                                                focusManager.moveFocus(FocusDirection.Down)
                                                true
                                            }
                                            else -> false
                                        }
                                    }
                                    .padding(horizontal = 4.dp)
                            ) {
                                val interactionSource = remember { MutableInteractionSource() }
                                val isDragged by interactionSource.collectIsDraggedAsState()
                                val isPressed by interactionSource.collectIsPressedAsState()
                                var isSliderFocused by remember { mutableStateOf(false) }
                                val isSliderActive = isSliderFocused || isSeekBarFocused || isDragged || isPressed || (scrubPositionMs != null)
                                val trackHeight by animateDpAsState(
                                    targetValue = if (isSliderActive) 6.dp else 4.dp,
                                    label = "trackHeight"
                                )
                                val thumbDiameter by animateDpAsState(
                                    targetValue = if (isSliderActive) 21.dp else 15.dp,
                                    label = "thumbDiameter"
                                )
                                val thumbGlowSize by animateDpAsState(
                                    targetValue = if (isSliderActive) 32.dp else 22.dp,
                                    label = "thumbGlowSize"
                                )
                                val primaryColor = MaterialTheme.colorScheme.primary
                                val accentPurple = MaterialTheme.colorScheme.primary.copy(alpha = 0.85f)

                                @OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
                                Slider(
                                    value = displayedPositionMs.toFloat().coerceIn(0f, maxRange),
                                    onValueChange = { newValue ->
                                        debouncedSeekJob?.cancel()
                                        debouncedSeekJob = null
                                        pendingTapDeltaMs = 0L
                                        scrubPositionMs = newValue.toLong().coerceIn(0L, totalDurationMs)
                                    },
                                    onValueChangeFinished = {
                                        val target = scrubPositionMs
                                        if (target != null) {
                                            commitScrubTarget(target, triggerSmartRewind = false)
                                            controlsInteractionNonce++
                                        }
                                    },
                                    valueRange = 0f..maxRange,
                                    interactionSource = interactionSource,
                                    modifier = Modifier
                                        .onFocusChanged { isSliderFocused = it.hasFocus }
                                        .padding(horizontal = 4.dp),
                                    thumb = {
                                        Box(
                                            modifier = Modifier.size(32.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            // Floating Bubble
                                            androidx.compose.animation.AnimatedVisibility(
                                                visible = seekDeltaAccumulator != 0L && !isContinuousScrubbing,
                                                enter = fadeIn() + slideInVertically(initialOffsetY = { 20 }),
                                                exit = fadeOut() + slideOutVertically(targetOffsetY = { 20 }),
                                                modifier = Modifier.offset(y = (-40).dp)
                                            ) {
                                                Surface(
                                                    shape = RoundedCornerShape(12.dp),
                                                    color = Color.Black.copy(alpha = 0.7f),
                                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
                                                ) {
                                                    val sign = if (seekDeltaAccumulator > 0) "+" else ""
                                                    val secs = seekDeltaAccumulator / 1000
                                                    Text(
                                                        text = "${formatTime(displayedPositionMs)} • $sign${secs} sn",
                                                        color = Color.White,
                                                        fontSize = 12.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                                    )
                                                }
                                            }

                                            // Subtle radial glow behind the solid thumb dot
                                            Box(
                                                modifier = Modifier
                                                    .size(thumbGlowSize)
                                                    .background(
                                                        brush = Brush.radialGradient(
                                                            colors = listOf(
                                                                accentPurple.copy(alpha = if (isSliderActive) 0.55f else 0.34f),
                                                                Color.Transparent
                                                            )
                                                        ),
                                                        shape = CircleShape
                                                    )
                                            )
                                            // Prominent solid white circle with purple border
                                            Box(
                                                modifier = Modifier
                                                    .size(thumbDiameter)
                                                    .shadow(
                                                        elevation = if (isSliderActive) 8.dp else 4.dp,
                                                        shape = CircleShape,
                                                        ambientColor = accentPurple,
                                                        spotColor = accentPurple
                                                    )
                                                    .background(Color.White, CircleShape)
                                                    .border(
                                                        width = if (isSliderActive) 3.dp else 2.5.dp,
                                                        color = primaryColor,
                                                        shape = CircleShape
                                                    )
                                            )
                                        }
                                    },
                                    track = { sliderState ->
                                        val rangeSpan = (sliderState.valueRange.endInclusive - sliderState.valueRange.start)
                                        val progressFraction = if (rangeSpan > 0f) {
                                            ((sliderState.value - sliderState.valueRange.start) / rangeSpan).coerceIn(0f, 1f)
                                        } else {
                                            0f
                                        }
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(trackHeight)
                                                .clip(CircleShape)
                                                .background(Color.White.copy(alpha = 0.28f))
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth(progressFraction)
                                                    .fillMaxHeight()
                                                    .background(
                                                        brush = Brush.horizontalGradient(
                                                            colors = listOf(primaryColor, accentPurple)
                                                        ),
                                                        shape = CircleShape
                                                    )
                                            )
                                        }
                                    }
                                )
                            }
                        }

                        if (isTv) {
                            Spacer(modifier = Modifier.height(2.dp))
                        }
                    } else {
                        val currentEpg = activeLiveChannelEpg?.activeAt(epgNowMs)
                        val nextEpg = activeLiveChannelEpg?.upcomingAfter(epgNowMs)
                        if (currentEpg != null) {
                            val epgProgress = currentEpg.progressAt(epgNowMs)
                            val themeAccent = MaterialTheme.colorScheme.primary
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = Color(0xAA0B1020),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 8.dp)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(7.dp)
                                                    .clip(CircleShape)
                                                    .background(Color(0xFFEF4444))
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = "Şu an yayında:",
                                                color = Color.White.copy(alpha = 0.72f),
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = currentEpg.title,
                                                color = Color.White,
                                                fontSize = 12.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f, fill = false)
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Text(
                                            text = currentEpg.timeRangeLabel(),
                                            color = themeAccent,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(4.dp)
                                            .clip(CircleShape)
                                            .background(Color.White.copy(alpha = 0.22f))
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(epgProgress)
                                                .fillMaxHeight()
                                                .clip(CircleShape)
                                                .background(themeAccent)
                                        )
                                    }
                                    if (nextEpg != null) {
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = "Sonraki: ${nextEpg.title} • ${nextEpg.timeRangeLabel()}",
                                            color = Color.White.copy(alpha = 0.68f),
                                            fontSize = 10.5.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Minimalist Bottom Bar (left side clean; Live TV channel prev/next when applicable)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Left side: Series "Bölümler" button (only for series) or Live TV prev/next channel buttons
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (hasSeriesEpisodeSwitcher) {
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = if (isEpisodeDrawerOpen) {
                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.85f)
                                    } else {
                                        Color.White.copy(alpha = 0.14f)
                                    },
                                    border = BorderStroke(
                                        width = 1.dp,
                                        color = if (isEpisodeDrawerOpen) {
                                            Color.White.copy(alpha = 0.7f)
                                        } else {
                                            Color.White.copy(alpha = 0.28f)
                                        }
                                    ),
                                    modifier = Modifier
                                        .tvFocusHighlight(shape = RoundedCornerShape(18.dp), scaleFactor = 1.06f)
                                        .clip(RoundedCornerShape(18.dp))
                                        .clickable(
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = null
                                        ) {
                                            controlsInteractionNonce++
                                            isEpisodeDrawerOpen = true
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.List,
                                            contentDescription = "Bölümler",
                                            tint = Color.White,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = "Bölümler",
                                            color = Color.White,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                            if (hasAdjacentLiveChannels) {
                                Box(
                                    modifier = Modifier
                                        .tvFocusHighlight(shape = CircleShape, scaleOnFocus = 1.1f)
                                        .clickable(
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = null
                                        ) {
                                            controlsInteractionNonce++
                                            latestOnPlayPreviousLiveChannel()
                                        }
                                        .padding(8.dp)
                                ) {
                                    Icon(Icons.Default.SkipPrevious, contentDescription = "Önceki Kanal", tint = Color.White)
                                }
                                Box(
                                    modifier = Modifier
                                        .tvFocusHighlight(shape = CircleShape, scaleOnFocus = 1.1f)
                                        .clickable(
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = null
                                        ) {
                                            controlsInteractionNonce++
                                            latestOnPlayNextLiveChannel()
                                        }
                                        .padding(8.dp)
                                ) {
                                    Icon(Icons.Default.SkipNext, contentDescription = "Sonraki Kanal", tint = Color.White)
                                }
                            }
                        }

                        // Right side: Dialogue Boost, CC, Aspect Ratio (direct cycle), Settings
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(
                                        if (isDialogueBoostEnabled) {
                                            MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)
                                        } else {
                                            Color.Transparent
                                        }
                                    )
                                    .then(
                                        if (isDialogueBoostEnabled) {
                                            Modifier.border(
                                                width = 1.dp,
                                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.85f),
                                                shape = CircleShape
                                            )
                                        } else {
                                            Modifier
                                        }
                                    )
                                    .tvFocusHighlight(shape = CircleShape, scaleOnFocus = 1.1f)
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null
                                    ) { toggleDialogueBoost() }
                                    .padding(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.RecordVoiceOver,
                                    contentDescription = "Diyalog Güçlendirme",
                                    tint = if (isDialogueBoostEnabled) MaterialTheme.colorScheme.primary else Color.White
                                )
                            }
                            if (!isLiveTv || subtitleTracks.isNotEmpty()) {
                                Box(
                                    modifier = Modifier
                                        .tvFocusHighlight(shape = CircleShape, scaleOnFocus = 1.1f)
                                        .clickable(
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = null
                                        ) { activeModal = PlayerSettingsModal.SUBTITLE }
                                        .padding(8.dp)
                                ) {
                                    Icon(Icons.Default.ClosedCaption, contentDescription = "Altyazı", tint = Color.White)
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .tvFocusHighlight(shape = CircleShape, scaleOnFocus = 1.1f)
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null
                                    ) {
                                        controlsInteractionNonce++
                                        val allModes = VideoAspectRatio.values()
                                        val nextIndex = (allModes.indexOf(currentAspectRatio) + 1) % allModes.size
                                        applyAndPersistAspectRatio(allModes[nextIndex])
                                    }
                                    .padding(8.dp)
                            ) {
                                Icon(Icons.Default.AspectRatio, contentDescription = "Görüntü Boyutu", tint = Color.White)
                            }
                            Box(
                                modifier = Modifier
                                    .focusRequester(settingsIconFocusRequester)
                                    .tvFocusHighlight(shape = CircleShape, scaleOnFocus = 1.1f)
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null
                                    ) { activeModal = PlayerSettingsModal.MAIN_SETTINGS }
                                    .padding(8.dp)
                            ) {
                                Icon(Icons.Default.Settings, contentDescription = "Ayarlar", tint = Color.White)
                            }
                        }
                    }
                }
            }
        }

        // Auto-Next Episode Countdown Card for Series (last 40s or last 3% of duration)
        AnimatedVisibility(
            visible = isAutoNextCardVisible,
            enter = fadeIn(animationSpec = tween(220)) + slideInHorizontally(
                animationSpec = tween(240),
                initialOffsetX = { it / 2 }
            ),
            exit = fadeOut(animationSpec = tween(180)) + slideOutHorizontally(
                animationSpec = tween(200),
                targetOffsetX = { it / 2 }
            ),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .tvSafeOverscanPadding(isTv = isTv, horizontal = 24.dp, vertical = 12.dp)
                .padding(
                    bottom = if (areControlsVisible) 136.dp else 32.dp,
                    end = 24.dp
                )
        ) {
            AutoNextEpisodeCard(
                nextEpisode = nextEpisode,
                countdownSeconds = autoNextCountdownSeconds,
                watchNowFocusRequester = autoNextWatchNowFocusRequester,
                onFocusStateChanged = { focused -> isAutoNextCardFocused = focused },
                onWatchNow = {
                    if (!didAutoTriggerNext && !isSwitchingSource) {
                        didAutoTriggerNext = true
                        val dur = activeExoPlayer?.duration?.coerceAtLeast(0L) ?: totalDurationMs
                        if (dur > 0L) {
                            latestOnProgressUpdate(dur, dur)
                        }
                        latestOnPlayNextEpisode()
                    }
                },
                onCancel = {
                    isAutoNextDismissedForEpisode = true
                    isAutoNextCardFocused = false
                }
            )
        }

        // Transparent Frosted-Glass Mini Channel Strip (Quick EPG / Zap) on Live TV when controls are hidden
        AnimatedVisibility(
            visible = isQuickChannelStripVisible &&
                showLiveChannelDrawer &&
                !areControlsVisible &&
                activeModal == PlayerSettingsModal.NONE &&
                errorMessage == null &&
                (!isFillLoadingVisible || isLiveTv),
            enter = fadeIn(animationSpec = tween(180)) + slideInHorizontally(
                animationSpec = tween(220),
                initialOffsetX = { -it / 2 }
            ),
            exit = fadeOut(animationSpec = tween(200)) + slideOutHorizontally(
                animationSpec = tween(220),
                targetOffsetX = { -it / 2 }
            ),
            modifier = Modifier
                .align(Alignment.CenterStart)
                .zIndex(if (isLiveTv) 21f else 2f)
                .statusBarsPadding()
                .navigationBarsPadding()
                .tvSafeOverscanPadding(isTv = isTv, horizontal = 20.dp, vertical = 14.dp)
                .padding(start = 14.dp, top = 16.dp, bottom = 16.dp)
                .width(if (isTv) 304.dp else 268.dp)
                .fillMaxHeight(if (isTv) 0.78f else 0.74f)
        ) {
            DisposableEffect(Unit) {
                onDispose { quickChannelStripBounds = null }
            }
            LiveTvQuickChannelStrip(
                channels = liveTvChannels,
                activeChannelIndex = activeLiveChannelIndex,
                highlightedIndex = quickChannelHighlightIndex,
                activeProgramInfo = activeLiveChannelEpg?.activeAt(epgNowMs)?.let {
                    "${it.title} (${it.timeRangeLabel()})"
                } ?: mediaItem.description.trim(),
                epgMap = liveTvEpgMap,
                epgNowMs = epgNowMs,
                listState = quickChannelListState,
                isSwitching = isSwitchingSource,
                onSelectChannel = { channel ->
                    if (!isSwitchingSource) {
                        latestOnSelectLiveTvChannel(channel)
                    }
                    isQuickChannelStripVisible = false
                },
                modifier = Modifier
                    .fillMaxSize()
                    .onGloballyPositioned { coords ->
                        quickChannelStripBounds = coords.boundsInRoot()
                    }
            )
        }

        // Paused Movie/Series Side Content Info Card (shown on the left edge whenever VOD playback is paused)
        val showPausedContentOverlay = !isLiveTv &&
            pausedContentInfo != null &&
            !isPlaying &&
            hasReachedReady &&
            !isBuffering &&
            !isSwitchingSource &&
            errorMessage == null &&
            activeModal == PlayerSettingsModal.NONE &&
            !isFillLoadingVisible &&
            !isAmbientModeActive &&
            !isXRayPanelOpen
        val isWidePausedLayout = isLandscape || isTv
        val screenHeightDp = LocalConfiguration.current.screenHeightDp.dp
        val pausedCardTopClearance = when {
            isTv -> 64.dp
            showMobileCastStrip -> 108.dp
            else -> 64.dp
        }
        val pausedCardBottomClearance = if (isTv) 124.dp else 120.dp
        val pausedCardAvailableHeight = (screenHeightDp - pausedCardTopClearance - pausedCardBottomClearance)
            .coerceAtLeast(if (isTv) 160.dp else 112.dp)
        val pausedCardMaxHeight = when {
            isTv -> (screenHeightDp * 0.56f).coerceIn(320.dp, 440.dp)
            isLandscape -> (screenHeightDp * 0.44f).coerceIn(148.dp, 260.dp)
            else -> (screenHeightDp * 0.38f).coerceIn(200.dp, 320.dp)
        }.coerceAtMost(pausedCardAvailableHeight)

        val screenWidthDp = LocalConfiguration.current.screenWidthDp.dp
        val transportGroupHalfWidth = 140.dp
        val safeCardWidth = (screenWidthDp / 2f) - transportGroupHalfWidth - 14.dp - 16.dp
        val defaultCardWidth = if (isTv) 344.dp else 304.dp
        val finalCardWidth = androidx.compose.ui.unit.min(defaultCardWidth, safeCardWidth).coerceAtLeast(200.dp)

        AnimatedVisibility(
            visible = showPausedContentOverlay,
            enter = fadeIn() + slideInHorizontally(initialOffsetX = { -it / 3 }),
            exit = fadeOut() + slideOutHorizontally(targetOffsetX = { -it / 3 }),
            modifier = if (isWidePausedLayout) {
                Modifier
                    .align(Alignment.BottomStart)
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .tvSafeOverscanPadding(isTv = isTv, horizontal = 20.dp, vertical = 4.dp)
                    .padding(
                        start = 14.dp,
                        top = pausedCardTopClearance,
                        bottom = pausedCardBottomClearance
                    )
                    .width(finalCardWidth)
                    .wrapContentHeight()
            } else {
                Modifier
                    .align(Alignment.BottomStart)
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(
                        start = 12.dp,
                        end = 12.dp,
                        top = pausedCardTopClearance,
                        bottom = pausedCardBottomClearance
                    )
                    .fillMaxWidth()
                    .wrapContentHeight()
            }
        ) {
            if (pausedContentInfo != null) {
                PausedContentSideCard(
                    info = pausedContentInfo,
                    isTv = isTv,
                    isCompactHorizontal = !isWidePausedLayout,
                    modifier = Modifier
                        .wrapContentHeight()
                        .heightIn(max = pausedCardMaxHeight)
                        .graphicsLayer { alpha = (1f - actorOverlayProgress * 0.92f).coerceIn(0.08f, 1f) }
                )
            }
        }

        // Initial Playback Smart Signs Overlay (shown for ~5s on initial video play start)
        AnimatedVisibility(
            visible = showSmartSignsOverlay && currentSmartSigns.isNotEmpty() && !isXRayPanelOpen && !areControlsVisible,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopStart)
                .statusBarsPadding()
                .tvSafeOverscanPadding(isTv = isTv, horizontal = 24.dp, vertical = 16.dp)
                .padding(top = 16.dp, start = 16.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Color.Black.copy(alpha = 0.75f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.15f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "AKILLI İŞARETLER",
                        color = Color.White.copy(alpha = 0.7f),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.5.sp
                    )
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(14.dp)
                            .background(Color.White.copy(alpha = 0.2f))
                    )
                    SmartSignBadgesRow(signs = currentSmartSigns, compact = true)
                }
            }
        }

        // Top-right cluster:
        // Grouping Cast, Quality Badge, and Screen Rotation.
        Row(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .graphicsLayer { alpha = (1f - actorOverlayProgress * 0.90f).coerceIn(0.10f, 1f) }
                .statusBarsPadding()
                .tvSafeOverscanPadding(isTv = isTv, horizontal = 20.dp, vertical = 4.dp)
                .padding(top = 6.dp, end = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (!isTv) {
                AnimatedVisibility(
                    visible = errorMessage == null && !isFillLoadingVisible && areControlsVisible && !isXRayPanelOpen,
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color(0xCC12141C),
                        border = BorderStroke(
                            width = 1.dp,
                            color = Color.White.copy(alpha = 0.30f)
                        ),
                        modifier = Modifier.clickable {
                            controlsInteractionNonce++
                            activeModal = PlayerSettingsModal.CAST
                        }
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Cast,
                                contentDescription = "TV'ye Yayınla",
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = topRightQualityBadgeText != null &&
                    errorMessage == null &&
                    !isFillLoadingVisible &&
                    !isXRayPanelOpen &&
                    (areControlsVisible || showQualityPulse),
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                val badgeText = topRightQualityBadgeText.orEmpty()
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (qualityUpgradedHighlight) {
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.88f)
                    } else {
                        Color(0xCC12141C)
                    },
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (qualityUpgradedHighlight) {
                            Color.White.copy(alpha = 0.85f)
                        } else {
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
                        }
                    ),
                    modifier = Modifier
                        .tvFocusHighlight(shape = RoundedCornerShape(16.dp), scaleFactor = 1.05f)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {
                            activeModal = if (videoQualities.isNotEmpty()) {
                                PlayerSettingsModal.QUALITY
                            } else {
                                PlayerSettingsModal.SOURCE
                            }
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.HighQuality,
                            contentDescription = "Video Kalitesi",
                            tint = if (qualityUpgradedHighlight) Color.White else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (qualityUpgradedHighlight) "? $badgeText" else badgeText,
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }
            }

            if (!isTv) {
                // Ekran Döndürme
                AnimatedVisibility(
                    visible = areControlsVisible && !isXRayPanelOpen,
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    Surface(
                        shape = CircleShape,
                        color = Color(0xCC12141C),
                        border = BorderStroke(
                            width = 1.dp,
                            color = Color.White.copy(alpha = 0.30f)
                        ),
                        modifier = Modifier.clickable {
                            isLandscape = !isLandscape
                            activity?.requestedOrientation = if (isLandscape) {
                                ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                            } else {
                                ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                            }
                        }
                    ) {
                        Box(
                            modifier = Modifier.size(32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.ScreenRotation,
                                contentDescription = if (isLandscape) "Dikey Konuma Geç" else "Yatay Konuma Geç",
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }

        // Skip Intro / Recap / Credits floating pill (Tek seferlik, ölçülü süre atlama)
        if (isSkipPillVisible) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.94f),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .tvSafeOverscanPadding(isTv = isTv, horizontal = 20.dp, vertical = 10.dp)
                    .padding(end = 20.dp, bottom = if (areControlsVisible) 118.dp else 28.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(start = 14.dp, end = 6.dp, top = 4.dp, bottom = 4.dp)
                ) {
                    Text(
                        text = if (showSkipCreditsButton) {
                            "Jeneriği Atla • Sonraki Bölüm"
                        } else {
                            introSkipSpec?.label.orEmpty()
                        },
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .focusRequester(skipPillFocusRequester)
                            .onFocusChanged { isSkipPillFocused = it.isFocused }
                            .tvFocusHighlight(shape = RoundedCornerShape(16.dp), scaleFactor = 1.04f)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) {
                                if (showSkipCreditsButton) {
                                    hasSkippedCredits = true
                                    latestOnPlayNextEpisode()
                                } else if (introSkipSpec != null) {
                                    hasSkippedIntro = true
                                    currentPositionMs = introSkipSpec.targetPositionMs
                                    activeExoPlayer?.seekTo(introSkipSpec.targetPositionMs)
                                }
                            }
                            .padding(horizontal = 6.dp, vertical = 6.dp)
                    )
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .tvFocusHighlight(shape = CircleShape, scaleOnFocus = 1.08f)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = {
                                    if (showSkipCreditsButton) {
                                        hasSkippedCredits = true
                                    } else {
                                        hasSkippedIntro = true
                                    }
                                }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Kapat",
                            tint = Color.White.copy(alpha = 0.85f),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }

        // 3 saniyelik kısa sessiz geçiş bilgi etiketi ("1080p kaynağa geçildi") — odak almaz
        AnimatedVisibility(
            visible = qualityUpgradeToastText != null && activeModal == PlayerSettingsModal.NONE && !isXRayPanelOpen,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .statusBarsPadding()
                .tvSafeOverscanPadding(isTv = isTv, horizontal = 20.dp, vertical = 4.dp)
                .padding(top = 44.dp, end = 16.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = Color(0xD9102A1E),
                border = BorderStroke(1.dp, Color(0xFF34D399).copy(alpha = 0.85f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.HighQuality,
                        contentDescription = null,
                        tint = Color(0xFF34D399),
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = qualityUpgradeToastText.orEmpty(),
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                }
            }
        }

        // Emniyet Kuralı 2: Odak çalmayan, 10 sn sonra kendiliğinden kapanan dokunmatik + D-Pad uyumlu köşe onay çubuğu
        AnimatedVisibility(
            visible = visibleUpgradePrompt != null && activeModal == PlayerSettingsModal.NONE && errorMessage == null && !isXRayPanelOpen,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .statusBarsPadding()
                .tvSafeOverscanPadding(isTv = isTv, horizontal = 20.dp, vertical = 4.dp)
                .padding(top = 46.dp, end = 16.dp)
        ) {
            visibleUpgradePrompt?.let { prompt ->
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = Color(0xEB151822),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.8f)),
                    modifier = Modifier
                        .focusRequester(upgradePromptFocusRequester)
                        .onFocusChanged { isUpgradePromptFocused = it.isFocused }
                        .tvFocusHighlight(shape = RoundedCornerShape(18.dp), scaleFactor = 1.04f)
                        .clip(RoundedCornerShape(18.dp))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {
                            val wasFocused = isUpgradePromptFocused
                            visibleUpgradePrompt = null
                            isUpgradePromptFocused = false
                            if (wasFocused) {
                                if (areControlsVisible) {
                                    playPauseFocusRequester.safeRequestFocus()
                                } else {
                                    runCatching { playerRootFocusRequester.requestFocus() }
                                }
                            }
                            executeSingleDecoder1080pSwitch(prompt, showAutoToast = true)
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.HighQuality,
                            contentDescription = "1080p Kaynak",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "1080p kaynak bulundu — Geç",
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        // Gesture Volume / Brightness HUD Indicator
        AnimatedVisibility(
            visible = gestureHud != null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 64.dp)
        ) {
            gestureHud?.let { hud ->
                val hudIcon = when (hud.type) {
                    PlayerGestureType.VOLUME -> when {
                        hud.percent <= 0 -> Icons.AutoMirrored.Filled.VolumeOff
                        hud.percent <= 50 -> Icons.AutoMirrored.Filled.VolumeDown
                        else -> Icons.AutoMirrored.Filled.VolumeUp
                    }
                    PlayerGestureType.BRIGHTNESS -> when {
                        hud.percent <= 33 -> Icons.Default.BrightnessLow
                        hud.percent <= 66 -> Icons.Default.BrightnessMedium
                        else -> Icons.Default.BrightnessHigh
                    }
                }
                val hudTitle = if (hud.type == PlayerGestureType.VOLUME) "Ses" else "Parlaklık"
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = Color(0xD912141C),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f))
                ) {
                    Column(
                        modifier = Modifier
                            .widthIn(min = 176.dp, max = 220.dp)
                            .padding(horizontal = 16.dp, vertical = 11.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = hudIcon,
                                contentDescription = hudTitle,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "$hudTitle  %${hud.percent}",
                                color = Color.White,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(Color.White.copy(alpha = 0.22f))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .fillMaxWidth((hud.percent / 100f).coerceIn(0f, 1f))
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(MaterialTheme.colorScheme.primary)
                            )
                        }
                    }
                }
            }
        }

        // Ambient Pause UI
    AnimatedVisibility(
        visible = ambientStage != PauseAmbientStage.NONE,
        enter = fadeIn(animationSpec = tween(durationMillis = 800)),
        exit = fadeOut(animationSpec = tween(durationMillis = 400)),
        modifier = Modifier.fillMaxSize()
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Backdrop dim
            Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.65f)))
            
            val screensaverBgUrl = pausedContentInfo?.backdropUrl?.takeIf { it.isNotBlank() }
                ?: pausedContentInfo?.posterUrl?.takeIf { it.isNotBlank() }
                ?: ""
            if (ambientStage == PauseAmbientStage.POSTER && pausedContentInfo != null && screensaverBgUrl.isNotBlank()) {
                val kbTransition = rememberInfiniteTransition(label = "screensaverZoom")
                val kbScale by kbTransition.animateFloat(
                    initialValue = 1.0f,
                    targetValue = 1.08f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(durationMillis = 12000, easing = FastOutSlowInEasing),
                        repeatMode = RepeatMode.Reverse
                    ),
                    label = "screensaverScale"
                )
                AsyncImage(
                    model = screensaverBgUrl,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    alignment = Alignment.TopCenter,
                    modifier = Modifier
                        .fillMaxSize()
                        .scale(kbScale)
                )
                // Vignette & genişletilmiş sol-alt karartma gradyanı (yükseltilmiş logo ve uzun özetin okunaklı kalması için)
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colorStops = arrayOf(
                                    0.0f to Color.Black.copy(alpha = 0.28f),
                                    0.24f to Color.Black.copy(alpha = 0.12f),
                                    0.44f to Color.Black.copy(alpha = 0.56f),
                                    0.70f to Color.Black.copy(alpha = 0.84f),
                                    1.0f to Color.Black.copy(alpha = 0.94f)
                                )
                            )
                        )
                        .background(
                            Brush.horizontalGradient(
                                colorStops = arrayOf(
                                    0.0f to Color.Black.copy(alpha = 0.62f),
                                    0.55f to Color.Black.copy(alpha = 0.28f),
                                    1.0f to Color.Transparent
                                )
                            )
                        )
                )

                val posterLogoUrl = pausedContentInfo.logoUrl.takeIf { it.isNotBlank() }
                    ?: contentLogoUrl?.takeIf { it.isNotBlank() }
                    ?: ""
                val metaLine = listOf(
                    pausedContentInfo.year.trim(),
                    pausedContentInfo.rating.trim(),
                    pausedContentInfo.genresLabel.trim()
                ).filter { it.isNotBlank() }.joinToString(" • ")

                // Information (TV & telefon için ekranın ortasına daha yakın konumlandırılmış logo ve geniş özet bloğu)
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .navigationBarsPadding()
                        .fillMaxWidth(if (isTv) 0.72f else 0.92f)
                        .padding(
                            start = if (isTv) 52.dp else 24.dp,
                            end = if (isTv) 40.dp else 24.dp,
                            bottom = if (isTv) 108.dp else 76.dp
                        )
                ) {
                    if (posterLogoUrl.isNotBlank()) {
                        AsyncImage(
                            model = posterLogoUrl,
                            contentDescription = pausedContentInfo.title,
                            contentScale = ContentScale.Fit,
                            alignment = Alignment.CenterStart,
                            modifier = Modifier
                                .widthIn(max = if (isTv) 320.dp else 240.dp)
                                .heightIn(max = if (isTv) 112.dp else 88.dp)
                        )
                    } else {
                        Text(
                            text = pausedContentInfo.title,
                            color = Color.White,
                            fontSize = if (isTv) 32.sp else 26.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    if (metaLine.isNotBlank()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = metaLine,
                            color = Color.White.copy(alpha = 0.78f),
                            fontSize = if (isTv) 16.sp else 14.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (pausedContentInfo.description.isNotBlank()) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = pausedContentInfo.description,
                            color = Color.White.copy(alpha = 0.88f),
                            fontSize = if (isTv) 15.sp else 14.sp,
                            lineHeight = if (isTv) 22.sp else 20.sp,
                            maxLines = if (isTv) 7 else 6,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            } else if (ambientStage == PauseAmbientStage.LOGO && !ambientLogoUrl.isNullOrBlank() && !ambientLogoLoadFailed) {
                val ambientTransition = rememberInfiniteTransition(label = "ambientLogoBreathing")
                val ambientAlpha by ambientTransition.animateFloat(
                    initialValue = 0.85f,
                    targetValue = 1.0f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(durationMillis = 2600, easing = FastOutSlowInEasing),
                        repeatMode = RepeatMode.Reverse
                    ),
                    label = "ambientAlpha"
                )
                
                val maxLogoWidth = if (isTv) 360.dp else 260.dp
                val maxLogoHeight = if (isTv) 136.dp else 104.dp
                
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    AsyncImage(
                        model = ambientLogoUrl,
                        contentDescription = pausedContentInfo?.title ?: latestMediaItem.title,
                        contentScale = ContentScale.Fit,
                        onError = { ambientLogoLoadFailed = true },
                        modifier = Modifier
                            .widthIn(min = 140.dp, max = maxLogoWidth)
                            .heightIn(min = 56.dp, max = maxLogoHeight)
                            .alpha(ambientAlpha)
                    )
                }
            }
        }
        }

        // Loading / Switching Source Indicator (One-way staged bottom-to-top progressive fill with TMDB logo or title)
        AnimatedVisibility(
            visible = isFillLoadingVisible,
            enter = fadeIn(animationSpec = tween(durationMillis = 150)),
            exit = fadeOut(animationSpec = tween(durationMillis = 240)),
            modifier = Modifier
                .fillMaxSize()
                .zIndex(if (isLiveTv) 5f else 15f)
        ) {
            val effectiveLogoUrl = remember(
                contentLogoUrl,
                pausedContentInfo?.logoUrl,
                isLiveTv,
                liveTvChannels,
                activeLiveChannelIndex
            ) {
                contentLogoUrl?.takeIf { it.isNotBlank() }
                    ?: pausedContentInfo?.logoUrl?.takeIf { it.isNotBlank() }
                    ?: if (isLiveTv && activeLiveChannelIndex in liveTvChannels.indices) {
                        liveTvChannels[activeLiveChannelIndex].logoUrl.takeIf { it.isNotBlank() }
                    } else {
                        null
                    }
            }
            val showOpeningBackdrop = remember(fillLoadingSessionId) {
                resolvedStreamUrl.isBlank() || !hasRenderedFirstFrame || isSwitchingSource
            }
            val loadingBackdropImageUrl = remember(
                isLiveTv,
                showOpeningBackdrop,
                pausedContentInfo?.backdropUrl,
                pausedContentInfo?.posterUrl,
                mediaItem.posterUrl
            ) {
                if (isLiveTv || !showOpeningBackdrop) {
                    null
                } else {
                    pausedContentInfo?.backdropUrl?.takeIf { it.isNotBlank() }
                        ?: pausedContentInfo?.posterUrl?.takeIf { it.isNotBlank() }
                        ?: mediaItem.posterUrl.takeIf { it.isNotBlank() }
                }
            }
            val displayTitle = remember(pausedContentInfo?.title, mediaItem.title) {
                pausedContentInfo?.title?.trim()?.takeIf { it.isNotBlank() }
                    ?: mediaItem.title.substringBefore(" - ").trim().ifBlank { mediaItem.title.trim() }
            }
            val loadingStatusText = autoFailoverBanner ?: when (effectiveLoadingStage) {
                PlayerLoadingStage.SEARCHING_SOURCE -> "Kaynak aranıyor..."
                PlayerLoadingStage.RESOLVING_STREAM -> "Bağlantı doğrulanıyor..."
                PlayerLoadingStage.BUFFERING -> if (isSwitchingSource) "Kaynak yükleniyor..." else null
                else -> null
            }
            PlayerFillLoadingOverlay(
                logoUrl = effectiveLogoUrl,
                backdropImageUrl = loadingBackdropImageUrl,
                title = displayTitle,
                loadingStage = effectiveLoadingStage,
                sessionId = fillLoadingSessionId,
                statusMessage = loadingStatusText,
                isTv = isTv,
                dimBackground = !hasRenderedFirstFrame,
                opaqueBackdrop = resolvedStreamUrl.isBlank() || !hasRenderedFirstFrame,
                onBackClick = if (!isTv && !(isLiveTv && areControlsVisible) && (resolvedStreamUrl.isBlank() || !hasRenderedFirstFrame)) onBack else null,
                allowPassThroughInput = isLiveTv,
                modifier = Modifier.fillMaxSize()
            )
        }

        // Continuous D-Pad Scrubbing Speed Badge (">> 2x", ">> 4x", "<< 8x", ">> 16x", ">> 32x")
        AnimatedVisibility(
            visible = isContinuousScrubbing && activeModal == PlayerSettingsModal.NONE,
            enter = fadeIn() + slideInVertically(initialOffsetY = { -40 }),
            exit = fadeOut() + slideOutVertically(targetOffsetY = { -40 }),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .tvSafeOverscanPadding(isTv = isTv, horizontal = 20.dp, vertical = 10.dp)
                .padding(top = 16.dp)
        ) {
            val directionSymbol = if (continuousScrubDirection < 0) "<<" else ">>"
            Surface(
                color = Color(0xDD0D101B),
                shape = RoundedCornerShape(22.dp),
                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.9f)),
                shadowElevation = 8.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "$directionSymbol ${continuousScrubSpeedMultiplier}x",
                        color = Color.White,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1
                    )
                    scrubPositionMs?.let { posMs ->
                        Text(
                            text = formatTime(posMs),
                            color = MaterialTheme.colorScheme.primary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        // Temporary Hold-for-2x Speed Indicator ("2x >>")
        AnimatedVisibility(
            visible = isHold2xSpeedActive && !isContinuousScrubbing && activeModal == PlayerSettingsModal.NONE,
            enter = fadeIn() + slideInVertically(initialOffsetY = { -40 }),
            exit = fadeOut() + slideOutVertically(targetOffsetY = { -40 }),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .tvSafeOverscanPadding(isTv = isTv, horizontal = 20.dp, vertical = 10.dp)
                .padding(top = 16.dp)
        ) {
            Surface(
                color = Color(0xCC0D101B),
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.85f))
            ) {
                Text(
                    text = "2x >>",
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp)
                )
            }
        }

        // UI Toast Overlay (Top-center for 1.2 seconds)
    AnimatedVisibility(
        visible = uiToastMessage != null && !isHold2xSpeedActive && !isContinuousScrubbing && activeModal == PlayerSettingsModal.NONE,
        enter = fadeIn() + slideInVertically(initialOffsetY = { -50 }),
        exit = fadeOut() + slideOutVertically(targetOffsetY = { -50 }),
        modifier = Modifier
            .align(Alignment.TopCenter)
            .statusBarsPadding()
            .tvSafeOverscanPadding(isTv = isTv, horizontal = 20.dp, vertical = 10.dp)
            .padding(top = 16.dp)
    ) {
        Surface(
            color = Color(0x66000000), // Frosted/dark glass
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f))
        ) {
            Text(
                text = uiToastMessage.orEmpty(),
                color = Color.White,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )
        }
    }

        // Error Banner
        errorMessage?.let { err ->
            Surface(
                modifier = Modifier
                    .align(Alignment.Center)
                    .zIndex(30f)
                    .padding(24.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = err,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    if (isLiveTv) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (hasAdjacentLiveChannels) {
                                Button(
                                    onClick = {
                                        suppressLiveLoadingForChannelList = false
                                        errorMessage = null
                                        autoRetryAttemptedForUrl = ""
                                        latestOnPlayNextLiveChannel()
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                    modifier = Modifier
                                        .focusRequester(nextLiveChannelErrorFocusRequester)
                                        .tvFocusHighlight(shape = RoundedCornerShape(24.dp))
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.SkipNext,
                                        contentDescription = "Sonraki Kanal"
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Sonraki Kanal")
                                }
                            }
                            if (showLiveChannelDrawer) {
                                OutlinedButton(
                                    onClick = {
                                        suppressLiveLoadingForChannelList = true
                                        errorMessage = null
                                        showFillLoadingOverlay = false
                                        isBuffering = false
                                        requestLiveChannelListFocusOnOpen = true
                                        areControlsVisible = true
                                        controlsInteractionNonce++
                                    },
                                    modifier = Modifier.tvFocusHighlight(shape = RoundedCornerShape(24.dp))
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.List,
                                        contentDescription = "Kanal Listesi"
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Kanal Listesi")
                                }
                            }
                            OutlinedButton(
                                onClick = {
                                    suppressLiveLoadingForChannelList = false
                                    errorMessage = null
                                    autoRetryAttemptedForUrl = ""
                                    retryTrigger++
                                },
                                modifier = Modifier
                                    .focusRequester(retryButtonFocusRequester)
                                    .tvFocusHighlight(shape = RoundedCornerShape(24.dp))
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Refresh,
                                    contentDescription = "Tekrar Dene"
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Tekrar Dene")
                            }
                        }
                    } else {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Button(
                                onClick = {
                                    errorMessage = null
                                    autoRetryAttemptedForUrl = ""
                                    retryTrigger++
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                modifier = Modifier
                                    .focusRequester(retryButtonFocusRequester)
                                    .tvFocusHighlight(shape = RoundedCornerShape(24.dp))
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Refresh,
                                    contentDescription = "Yeniden Dene"
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Tekrar Dene")
                            }
                            if (mediaItem.sourceOptions.size > 1) {
                                OutlinedButton(
                                    onClick = {
                                        activeModal = PlayerSettingsModal.SOURCE
                                    },
                                    modifier = Modifier.tvFocusHighlight(shape = RoundedCornerShape(24.dp))
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.SwapHoriz,
                                        contentDescription = "Kaynak Değiştir"
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Kaynak Seç")
                                }
                            }
                        }
                    }
                }
            }
        }

        // --- TRACK & SETTINGS MODALS ---
        when (activeModal) {
            PlayerSettingsModal.SOURCE -> {
                val fallbackProvider = mediaItem.category.substringBefore(" • ").ifBlank { "Kaynaklar" }
                val providerGroups = mediaItem.sourceOptions.groupBy {
                    it.providerName.ifBlank { fallbackProvider }
                }
                PlayerSelectionDialog(
                    title = if (providerGroups.size > 1) "Kaynak Seçimi (${providerGroups.size} Site)" else "Kaynak Seçimi",
                    onDismiss = { activeModal = PlayerSettingsModal.NONE }
                ) {
                    if (mediaItem.sourceOptions.isNotEmpty()) {
                        providerGroups.entries.forEachIndexed { groupIdx, (providerLabel, options) ->
                            if (groupIdx > 0) {
                                Spacer(modifier = Modifier.height(12.dp))
                            }
                            SectionHeader(providerLabel)
                            options.forEach { opt ->
                                val isSelected = opt.id == mediaItem.activeSourceId
                                val displayLabel = if (opt.label.startsWith(providerLabel, ignoreCase = true)) {
                                    opt.label
                                } else {
                                    "$providerLabel • ${opt.label}"
                                }
                                SelectionRow(
                                    label = displayLabel,
                                    selected = isSelected,
                                    onClick = {
                                        activeModal = PlayerSettingsModal.NONE
                                        if (!isSelected) {
                                            onSwitchSource(opt, activeExoPlayer?.currentPosition ?: currentPositionMs)
                                        }
                                    }
                                )
                            }
                        }
                    } else {
                        SelectionRow(
                            label = mediaItem.category.ifBlank { "Varsayılan Kaynak" },
                            selected = true,
                            onClick = { activeModal = PlayerSettingsModal.NONE }
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Bu içerik için şu an başka alternatif kaynak bulunmuyor.",
                            color = Color.White.copy(alpha = 0.65f),
                            fontSize = 12.sp
                        )
                    }
                }
            }

            PlayerSettingsModal.AUDIO_LANGUAGE -> {
                val fallbackProvider = mediaItem.category.substringBefore(" • ").ifBlank { "Kaynak / Oynatıcı" }
                val providerGroups = mediaItem.sourceOptions.groupBy {
                    it.providerName.ifBlank { fallbackProvider }
                }
                PlayerSelectionDialog(
                    title = if (providerGroups.size > 1) "Ses & Kaynak Seçimi" else "Ses & Dil Seçimi",
                    onDismiss = { activeModal = PlayerSettingsModal.NONE }
                ) {
                    if (audioTracks.isNotEmpty()) {
                        SectionHeader("Ses Dili")
                        audioTracks.forEach { track ->
                            SelectionRow(
                                label = track.label,
                                selected = track.isSelected,
                                onClick = {
                                    activeExoPlayer?.let { p ->
                                        p.trackSelectionParameters = p.trackSelectionParameters
                                            .buildUpon()
                                            .setTrackTypeDisabled(C.TRACK_TYPE_AUDIO, false)
                                            .setOverrideForType(
                                                TrackSelectionOverride(track.group.mediaTrackGroup, track.trackIndex)
                                            )
                                            .build()
                                    }
                                    activeModal = PlayerSettingsModal.NONE
                                }
                            )
                        }
                    }

                    val activeSourceOption = mediaItem.sourceOptions.firstOrNull { it.id == mediaItem.activeSourceId }
                    val activeIsDual = activeSourceOption?.let {
                        val l = "${it.label} ${it.languageLabel}".lowercase()
                        l.contains("dual") || l.contains("çift")
                    } == true

                    if (audioTracks.size <= 1 && activeIsDual && mediaItem.sourceOptions.size > 1) {
                        Text(
                            text = "Bu oynatıcı tek ses izi sundu. Türkçe / Orijinal ayrı ses izleri için aşağıdaki diğer oynatıcıyı seçebilirsiniz.",
                            color = Color.White.copy(alpha = 0.65f),
                            fontSize = 12.sp,
                            modifier = Modifier.padding(top = 6.dp, bottom = 2.dp)
                        )
                    }

                    if (mediaItem.sourceOptions.isNotEmpty()) {
                        if (audioTracks.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(12.dp))
                        }
                        if (providerGroups.size > 1) {
                            SectionHeader("Kaynaklar (${providerGroups.size} Site)")
                            providerGroups.entries.forEach { (providerLabel, options) ->
                                options.forEach { opt ->
                                    val isSelected = opt.id == mediaItem.activeSourceId
                                    val displayLabel = if (opt.label.startsWith(providerLabel, ignoreCase = true)) {
                                        opt.label
                                    } else {
                                        "$providerLabel • ${opt.label}"
                                    }
                                    SelectionRow(
                                        label = displayLabel,
                                        selected = isSelected,
                                        onClick = {
                                            activeModal = PlayerSettingsModal.NONE
                                            if (!isSelected) {
                                                onSwitchSource(opt, activeExoPlayer?.currentPosition ?: currentPositionMs)
                                            }
                                        }
                                    )
                                }
                            }
                        } else {
                            val singleProvider = providerGroups.keys.firstOrNull()
                            val headerTitle = if (!singleProvider.isNullOrBlank() && singleProvider != "Kaynak / Oynatıcı") {
                                "Kaynaklar • $singleProvider"
                            } else {
                                "Kaynaklar"
                            }
                            SectionHeader(headerTitle)
                            mediaItem.sourceOptions.forEach { opt ->
                                val isSelected = opt.id == mediaItem.activeSourceId
                                val providerLabel = opt.providerName.ifBlank { singleProvider.orEmpty() }
                                val displayLabel = if (providerLabel.isNotBlank() &&
                                    providerLabel != "Kaynak / Oynatıcı" &&
                                    !opt.label.startsWith(providerLabel, ignoreCase = true)
                                ) {
                                    "$providerLabel • ${opt.label}"
                                } else {
                                    opt.label
                                }
                                SelectionRow(
                                    label = displayLabel,
                                    selected = isSelected,
                                    onClick = {
                                        activeModal = PlayerSettingsModal.NONE
                                        if (!isSelected) {
                                            onSwitchSource(opt, activeExoPlayer?.currentPosition ?: currentPositionMs)
                                        }
                                    }
                                )
                            }
                        }
                    }

                    if (audioTracks.isEmpty() && mediaItem.sourceOptions.isEmpty()) {
                        Text(
                            text = "Bu yayın için tek ses izi mevcut.",
                            color = Color.White.copy(alpha = 0.7f),
                            fontSize = 14.sp,
                            modifier = Modifier.padding(vertical = 8.dp)
                        )
                    }
                }
            }

            PlayerSettingsModal.SUBTITLE -> {
                PlayerSelectionDialog(
                    title = "Altyazı Seçimi",
                    onDismiss = { activeModal = PlayerSettingsModal.NONE }
                ) {
                    SelectionRow(
                        label = "Kapalı",
                        selected = areSubtitlesOff,
                        onClick = {
                            smartRewindTempSubtitleActive = false
                            hasManualSubtitleSelection = true
                            areSubtitlesOff = true
                            embeddedCueDelayBuffer.resetAll()
                            activeExoPlayer?.let { p ->
                                p.trackSelectionParameters = p.trackSelectionParameters
                                    .buildUpon()
                                    .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
                                    .clearOverridesOfType(C.TRACK_TYPE_TEXT)
                                    .build()
                            }
                            activeModal = PlayerSettingsModal.NONE
                        }
                    )

                    if (subtitleTracks.isNotEmpty()) {
                        subtitleTracks.forEach { sub ->
                            SelectionRow(
                                label = sub.label,
                                selected = !areSubtitlesOff && sub.isSelected,
                                onClick = {
                                    smartRewindTempSubtitleActive = false
                                    hasManualSubtitleSelection = true
                                    areSubtitlesOff = false
                                    embeddedCueDelayBuffer.resetAll()
                                    activeExoPlayer?.let { p ->
                                        p.trackSelectionParameters = p.trackSelectionParameters
                                            .buildUpon()
                                            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                                            .setOverrideForType(
                                                TrackSelectionOverride(sub.group.mediaTrackGroup, sub.trackIndex)
                                            )
                                            .build()
                                    }
                                    activeModal = PlayerSettingsModal.NONE
                                }
                            )
                        }
                    } else {
                        Text(
                            text = "Bu videoda gömülü altyazı bulunmuyor. Aşağıdan OpenSubtitles veya harici bağlantı/dosya ile istediğiniz dilde altyazı ekleyebilirsiniz.",
                            color = Color.White.copy(alpha = 0.72f),
                            fontSize = 13.sp,
                            modifier = Modifier.padding(top = 8.dp, bottom = 6.dp)
                        )
                    }

                    HorizontalDivider(
                        color = Color.White.copy(alpha = 0.12f),
                        modifier = Modifier.padding(vertical = 8.dp)
                    )

                    SubtitleSyncAndPositionControls(
                        delayMs = subtitleDelayMs,
                        onDelayChanged = { nextDelayMs ->
                            subtitleDelayMs = SubtitleControlsHelper.clampDelayMs(nextDelayMs)
                        },
                        bottomPaddingFraction = subtitleBottomPaddingFraction,
                        onBottomPaddingFractionChanged = { nextFraction ->
                            applyAndPersistSubtitleBottomPadding(nextFraction)
                        },
                        isExternalSubtitleActive = parsedExternalSubtitleCues.isNotEmpty() ||
                            !activeExternalSubtitleUrl.isNullOrBlank(),
                        areSubtitlesOff = areSubtitlesOff,
                        isTv = isTv
                    )

                    HorizontalDivider(
                        color = Color.White.copy(alpha = 0.12f),
                        modifier = Modifier.padding(vertical = 8.dp)
                    )

                    SettingsMenuCardRow(
                        icon = Icons.Default.TextFields,
                        title = "Altyazı Stili",
                        value = formatLiveSubtitleStyleSummary(livePlaybackSettings),
                        onClick = { activeModal = PlayerSettingsModal.SUBTITLE_STYLE }
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Button(
                        onClick = { activeModal = PlayerSettingsModal.EXTERNAL_SUBTITLE },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Default.CloudDownload,
                            contentDescription = "Harici Altyazı Ekle",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "OpenSubtitles / Harici Altyazı Ekle",
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp
                        )
                    }
                }
            }

            PlayerSettingsModal.SUBTITLE_STYLE -> {
                PlayerSelectionDialog(
                    title = "Altyazı Stili",
                    onDismiss = { activeModal = PlayerSettingsModal.NONE }
                ) {
                    // Canlı stil önizlemesi (arka plandaki video altyazısı da eşzamanlı güncellenir)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFF0A0D16))
                            .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(12.dp))
                            .padding(horizontal = 12.dp, vertical = 14.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        val previewBg = Color(livePlaybackSettings.subtitleBackgroundStyle.argbColor)
                        val previewTextColor = Color(livePlaybackSettings.subtitleTextColorHex)
                        val previewFontSp = (14f * livePlaybackSettings.subtitleTextSizeScale)
                            .coerceIn(11f, 22f)
                            .sp
                        Text(
                            text = "Canlı altyazı önizleme",
                            color = previewTextColor,
                            fontSize = previewFontSp,
                            fontWeight = if (livePlaybackSettings.subtitleBold) FontWeight.Bold else FontWeight.Medium,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(previewBg)
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }

                    SectionHeader("Boyut")
                    val currentScale = livePlaybackSettings.subtitleTextSizeScale
                    SelectionRow(
                        label = "Küçük",
                        selected = currentScale < 1.0f,
                        onClick = { applyAndPersistLiveSubtitleStyle(textSizeScale = 0.85f) }
                    )
                    SelectionRow(
                        label = "Orta",
                        selected = currentScale in 1.0f..1.30f,
                        onClick = { applyAndPersistLiveSubtitleStyle(textSizeScale = 1.15f) }
                    )
                    SelectionRow(
                        label = "Büyük",
                        selected = currentScale > 1.30f,
                        onClick = { applyAndPersistLiveSubtitleStyle(textSizeScale = 1.45f) }
                    )

                    SectionHeader("Yazı Rengi")
                    SelectionRow(
                        label = "Beyaz",
                        selected = livePlaybackSettings.subtitleTextColorHex == 0xFFFFFFFFL,
                        onClick = { applyAndPersistLiveSubtitleStyle(textColorHex = 0xFFFFFFFFL) }
                    )
                    SelectionRow(
                        label = "Sarı",
                        selected = livePlaybackSettings.subtitleTextColorHex == 0xFFFFEB3BL,
                        onClick = { applyAndPersistLiveSubtitleStyle(textColorHex = 0xFFFFEB3BL) }
                    )

                    SectionHeader("Arka Plan")
                    SelectionRow(
                        label = "Şeffaf",
                        selected = livePlaybackSettings.subtitleBackgroundStyle == SubtitleBackgroundStyle.NONE,
                        onClick = { applyAndPersistLiveSubtitleStyle(backgroundStyle = SubtitleBackgroundStyle.NONE) }
                    )
                    SelectionRow(
                        label = "Yarı Saydam Siyah",
                        selected = livePlaybackSettings.subtitleBackgroundStyle == SubtitleBackgroundStyle.SEMI_TRANSPARENT,
                        onClick = { applyAndPersistLiveSubtitleStyle(backgroundStyle = SubtitleBackgroundStyle.SEMI_TRANSPARENT) }
                    )
                    SelectionRow(
                        label = "Siyah Kutu",
                        selected = livePlaybackSettings.subtitleBackgroundStyle == SubtitleBackgroundStyle.SOLID_BLACK,
                        onClick = { applyAndPersistLiveSubtitleStyle(backgroundStyle = SubtitleBackgroundStyle.SOLID_BLACK) }
                    )
                }
            }

            PlayerSettingsModal.SUBTITLE_HEIGHT -> {
                PlayerSelectionDialog(
                    title = "Altyazı Yüksekliği",
                    onDismiss = { activeModal = PlayerSettingsModal.NONE }
                ) {
                    SubtitlePosition.values().forEach { pos ->
                        SelectionRow(
                            label = pos.labelTr,
                            selected = livePlaybackSettings.subtitlePosition == pos,
                            onClick = {
                                applyAndPersistSubtitleBottomPadding(pos.paddingFraction)
                                activeModal = PlayerSettingsModal.NONE
                                uiToastMessage = "Altyazı: ${pos.labelTr}"
                                uiToastNonce++
                            }
                        )
                    }
                }
            }

            PlayerSettingsModal.EXTERNAL_SUBTITLE -> {
                ExternalSubtitlePickerDialog(
                    initialContext = subtitleSearchContext,
                    onSearch = onSearchExternalSubtitles,
                    onSelectResult = { res ->
                        val pos = activeExoPlayer?.currentPosition ?: currentPositionMs
                        onAttachExternalSubtitleResult(res, pos).onSuccess { track ->
                            smartRewindTempSubtitleActive = false
                            hasManualSubtitleSelection = true
                            pendingAutoSelectSubtitleLabel = track.label
                            areSubtitlesOff = false
                            embeddedCueDelayBuffer.resetAll()
                            activeModal = PlayerSettingsModal.NONE
                        }
                    },
                    onSubmitUrl = { url, lang ->
                        val pos = activeExoPlayer?.currentPosition ?: currentPositionMs
                        onAttachExternalSubtitleUrl(url, lang, pos).onSuccess { track ->
                            smartRewindTempSubtitleActive = false
                            hasManualSubtitleSelection = true
                            pendingAutoSelectSubtitleLabel = track.label
                            areSubtitlesOff = false
                            embeddedCueDelayBuffer.resetAll()
                            activeModal = PlayerSettingsModal.NONE
                        }
                    },
                    onPickLocalFile = { uri, fileName, lang ->
                        val pos = activeExoPlayer?.currentPosition ?: currentPositionMs
                        onAttachExternalSubtitleUri(uri, fileName, lang, pos).onSuccess { track ->
                            smartRewindTempSubtitleActive = false
                            hasManualSubtitleSelection = true
                            pendingAutoSelectSubtitleLabel = track.label
                            areSubtitlesOff = false
                            embeddedCueDelayBuffer.resetAll()
                            activeModal = PlayerSettingsModal.NONE
                        }
                    },
                    onDismiss = { activeModal = PlayerSettingsModal.NONE }
                )
            }

            PlayerSettingsModal.QUALITY -> {
                PlayerSelectionDialog(
                    title = "Video Kalitesi",
                    onDismiss = { activeModal = PlayerSettingsModal.NONE }
                ) {
                    SelectionRow(
                        label = "Otomatik (Önerilen)",
                        selected = isAutoQuality && !hasManualQualityOverride,
                        onClick = {
                            hasManualQualityOverride = false
                            isAutoQuality = true
                            latestOnManualQualitySelected(false)
                            activeExoPlayer?.let { p ->
                                val paramsBuilder = p.trackSelectionParameters
                                    .buildUpon()
                                    .clearOverridesOfType(C.TRACK_TYPE_VIDEO)
                                applyVideoQualityPreference(paramsBuilder, VideoQualityPreference.AUTO)
                                p.trackSelectionParameters = paramsBuilder.build()
                            }
                            activeModal = PlayerSettingsModal.NONE
                        }
                    )
                    videoQualities.forEach { quality ->
                        SelectionRow(
                            label = quality.label,
                            selected = (!isAutoQuality || hasManualQualityOverride) && quality.isSelected,
                            onClick = {
                                hasManualQualityOverride = true
                                isAutoQuality = false
                                latestOnManualQualitySelected(true)
                                activeExoPlayer?.let { p ->
                                    p.trackSelectionParameters = p.trackSelectionParameters
                                        .buildUpon()
                                        .clearViewportSizeConstraints()
                                        .clearVideoSizeConstraints()
                                        .setMaxVideoBitrate(Int.MAX_VALUE)
                                        .setForceHighestSupportedBitrate(false)
                                        .setOverrideForType(
                                            TrackSelectionOverride(quality.group.mediaTrackGroup, quality.trackIndex)
                                        )
                                        .build()
                                }
                                activeModal = PlayerSettingsModal.NONE
                            }
                        )
                    }
                }
            }

            PlayerSettingsModal.SPEED -> {
                val speeds = listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 1.75f, 2.0f)
                PlayerSelectionDialog(
                    title = "Oynatma Hızı",
                    onDismiss = { activeModal = PlayerSettingsModal.NONE }
                ) {
                    speeds.forEach { speed ->
                        SelectionRow(
                            label = if (speed == 1.0f) "1.0x (Normal)" else "${formatSpeed(speed)}x",
                            selected = playbackSpeed == speed,
                            onClick = {
                                isHold2xSpeedActive = false
                                speedBeforeHold2x = speed
                                playbackSpeed = speed
                                activeExoPlayer?.playbackParameters = PlaybackParameters(speed)
                                activeModal = PlayerSettingsModal.NONE
                            }
                        )
                    }
                }
            }
            
            PlayerSettingsModal.ASPECT_RATIO -> {
                PlayerSelectionDialog(
                    title = "Görüntü Boyutu",
                    onDismiss = { activeModal = PlayerSettingsModal.NONE }
                ) {
                    VideoAspectRatio.values().forEach { aspect ->
                        SelectionRow(
                            label = aspect.labelTr,
                            selected = currentAspectRatio == aspect,
                            onClick = {
                                applyAndPersistAspectRatio(aspect)
                                activeModal = PlayerSettingsModal.NONE
                            }
                        )
                    }
                }
            }

            PlayerSettingsModal.MAIN_SETTINGS -> {
                val activeSourceLabel = mediaItem.category.ifBlank {
                    mediaItem.sourceOptions.firstOrNull { it.id == mediaItem.activeSourceId }
                        ?.providerName
                        .orEmpty()
                        .ifBlank { "Kaynak" }
                }.replace("`", "").trim()

                PlayerSelectionDialog(
                    title = "Ayarlar",
                    onDismiss = { activeModal = PlayerSettingsModal.NONE }
                ) {
                    SettingsToggleCardRow(
                        icon = Icons.Default.RecordVoiceOver,
                        title = "Diyalog Güçlendirme",
                        checked = isDialogueBoostEnabled,
                        onToggle = { toggleDialogueBoost() }
                    )
                    SettingsMenuCardRow(
                        icon = Icons.Default.Link,
                        title = "Kaynak",
                        value = activeSourceLabel,
                        onClick = { activeModal = PlayerSettingsModal.SOURCE }
                    )
                    SettingsMenuCardRow(
                        icon = Icons.Default.Audiotrack,
                        title = "Dil",
                        value = activeAudioSummary,
                        onClick = { activeModal = PlayerSettingsModal.AUDIO_LANGUAGE }
                    )
                    if (!isLiveTv || subtitleTracks.isNotEmpty()) {
                        SettingsMenuCardRow(
                            icon = Icons.Default.Subtitles,
                            title = "Altyazı",
                            value = activeSubtitleSummary,
                            onClick = { activeModal = PlayerSettingsModal.SUBTITLE }
                        )
                        SettingsMenuCardRow(
                            icon = Icons.Default.TextFields,
                            title = "Altyazı Stili",
                            value = formatLiveSubtitleStyleSummary(livePlaybackSettings),
                            onClick = { activeModal = PlayerSettingsModal.SUBTITLE_STYLE }
                        )
                    }
                    if (videoQualities.isNotEmpty()) {
                        SettingsMenuCardRow(
                            icon = Icons.Default.HighQuality,
                            title = "Kalite",
                            value = activeQualitySummary,
                            onClick = { activeModal = PlayerSettingsModal.QUALITY }
                        )
                    }
                    if (!isLiveTv) {
                        SettingsMenuCardRow(
                            icon = Icons.Default.Speed,
                            title = "Hız",
                            value = "${formatSpeed(playbackSpeed)}x",
                            onClick = { activeModal = PlayerSettingsModal.SPEED }
                        )
                    }
                    SettingsMenuCardRow(
                        icon = Icons.Default.AspectRatio,
                        title = "Görüntü Boyutu",
                        value = currentAspectRatio.labelTr,
                        onClick = { activeModal = PlayerSettingsModal.ASPECT_RATIO }
                    )
                }
            }

            PlayerSettingsModal.CAST -> {
                val livePosMs = activeExoPlayer?.currentPosition?.coerceAtLeast(0L)
                    ?: currentPositionMs.coerceAtLeast(0L)
                val liveDurMs = activeExoPlayer?.duration?.takeIf { it > 0L }
                    ?: totalDurationMs.coerceAtLeast(0L)
                val liveUrl = activeStreamUrl.ifBlank { resolvedStreamUrl }.ifBlank { latestMediaItem.streamUrl }

                FalconCastPickerDialog(
                    contentTitle = pausedContentInfo?.title?.takeIf { it.isNotBlank() } ?: latestMediaItem.title,
                    episodeLabel = pausedContentInfo?.episodeLabel.orEmpty(),
                    positionMs = livePosMs,
                    isLiveTv = isLiveTv,
                    onBuildPayload = {
                        val currentLivePos = activeExoPlayer?.currentPosition?.coerceAtLeast(0L)
                            ?: currentPositionMs.coerceAtLeast(0L)
                        val currentLiveDur = activeExoPlayer?.duration?.takeIf { it > 0L }
                            ?: totalDurationMs.coerceAtLeast(0L)
                        val currentLiveUrl = activeStreamUrl
                            .ifBlank { resolvedStreamUrl }
                            .ifBlank { latestMediaItem.streamUrl }

                        latestOnBuildCastPayload?.invoke(currentLiveUrl, currentLivePos, currentLiveDur)
                            ?: currentLiveUrl.takeIf { it.isNotBlank() }?.let { url ->
                                CastPlaybackPayload(
                                    contentId = latestMediaItem.id,
                                    title = pausedContentInfo?.title?.takeIf { it.isNotBlank() } ?: latestMediaItem.title,
                                    streamUrl = url,
                                    episodeLabel = pausedContentInfo?.episodeLabel.orEmpty(),
                                    posterUrl = pausedContentInfo?.posterUrl?.takeIf { it.isNotBlank() }
                                        ?: latestMediaItem.posterUrl,
                                    category = latestMediaItem.category,
                                    positionMs = if (isLiveTv) 0L else currentLivePos,
                                    durationMs = if (isLiveTv) 0L else currentLiveDur,
                                    isSeries = isSeries,
                                    isLiveTv = isLiveTv,
                                    headers = latestMediaItem.headers,
                                    userAgent = latestMediaItem.userAgent,
                                    referer = latestMediaItem.referer,
                                    origin = latestMediaItem.origin,
                                    subtitles = latestMediaItem.subtitles,
                                    sourcePageUrl = latestMediaItem.sourcePageUrl
                                )
                            }
                    },
                    onCastSuccess = { device ->
                        activeExoPlayer?.pause()
                        isPlaying = false
                        activeModal = PlayerSettingsModal.NONE
                        uiToastMessage = "${device.displayName} cihazında oynatılıyor"
                        uiToastNonce++
                    },
                    onFallbackToSystemCast = { autoFallback ->
                        activeModal = PlayerSettingsModal.NONE
                        val opened = SystemCastFallback.openSystemCastSettings(context)
                        if (autoFallback && opened) {
                            runCatching {
                                Toast.makeText(
                                    context,
                                    "Ağda FALCON TV bulunamadı, ekran paylaşımı açılıyor",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        } else if (!opened) {
                            runCatching {
                                Toast.makeText(
                                    context,
                                    "Ekran paylaşımı ayarları bu cihazda açılamadı",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        }
                    },
                    onDismiss = { activeModal = PlayerSettingsModal.NONE }
                )
            }

            PlayerSettingsModal.NONE -> Unit
        }

        XRayCastPanel(
            isOpen = isXRayPanelOpen,
            isTv = isTv,
            isLandscape = isLandscape,
            onClose = { closeXRayPanel() },
            castList = xrayCastList,
            isLoading = isXrayLoading,
            expandedActorId = expandedActorId,
            onActorClick = { id ->
                expandedActorId = if (expandedActorId == id) -1 else id
            },
            expandedActorDetail = expandedActorDetail,
            isActorDetailLoading = isActorDetailLoading,
            dimProgress = actorOverlayProgress,
            focusReturnActorId = lastOverlayActorIdForFocusReturn,
            focusReturnNonce = selectedOverlayActorFocusReturnNonce,
            onRegisterActorBounds = { actorId, bounds ->
                actorCardBoundsMap[actorId] = bounds
            },
            onActorSelect = { actor ->
                openActorDetailOverlay(actor)
            }
        )

        if (hasSeriesEpisodeSwitcher) {
            SeriesEpisodeSwitcherDrawer(
                isOpen = isEpisodeDrawerOpen,
                episodes = seriesEpisodes,
                currentEpisodeUrl = currentEpisodeUrl,
                seriesTitle = mediaItem.title.substringBefore(" - ").trim(),
                isTv = isTv,
                isLandscape = isLandscape,
                isSwitching = isSwitchingSource,
                onSelectEpisode = { chosenEpisode ->
                    val chosenKey = WatchProgressHelper.normalizeEpisodeKey(chosenEpisode.url)
                    val activeKey = WatchProgressHelper.normalizeEpisodeKey(currentEpisodeUrl)
                    isEpisodeDrawerOpen = false
                    controlsInteractionNonce++
                    if (chosenKey != activeKey) {
                        val player = activeExoPlayer
                        val dur = player?.duration?.coerceAtLeast(0L) ?: totalDurationMs
                        val pos = player?.currentPosition?.coerceAtLeast(0L) ?: currentPositionMs
                        if (hasReachedReady && dur > 0L && pos >= 5_000L) {
                            latestOnProgressUpdate(pos, dur)
                        }
                        latestOnSelectEpisode(chosenEpisode)
                    }
                },
                onClose = {
                    isEpisodeDrawerOpen = false
                    controlsInteractionNonce++
                }
            )
        }

        val activeOverlayActor = selectedOverlayActor
        if (activeOverlayActor != null) {
            GlidingActorDetailOverlay(
                actor = activeOverlayActor,
                actorDetail = expandedActorDetail,
                isLoading = isActorDetailLoading,
                hasError = actorDetailError,
                isTv = isTv,
                isLandscape = isLandscape,
                startBounds = selectedOverlayActorStartBounds,
                rootSizePx = rootContainerSizePx,
                progress = actorOverlayProgress,
                isClosing = isOverlayActorClosing,
                onClose = { closeActorDetailOverlay(animate = true) },
                onPlayKeyDismiss = { dismissActorOverlayToCleanPlayback() }
            )
        }
    }
}

@Composable
private fun PlayerFillLoadingOverlay(
    logoUrl: String?,
    backdropImageUrl: String? = null,
    title: String,
    loadingStage: PlayerLoadingStage,
    sessionId: Int,
    statusMessage: String?,
    isTv: Boolean,
    dimBackground: Boolean,
    opaqueBackdrop: Boolean = false,
    onBackClick: (() -> Unit)? = null,
    allowPassThroughInput: Boolean = false,
    modifier: Modifier = Modifier
) {
    var targetProgress by remember(sessionId) {
        mutableFloatStateOf(
            when (loadingStage) {
                PlayerLoadingStage.SEARCHING_SOURCE -> 0.15f
                PlayerLoadingStage.RESOLVING_STREAM -> 0.45f
                PlayerLoadingStage.BUFFERING -> 0.68f
                PlayerLoadingStage.READY -> 1.0f
                PlayerLoadingStage.IDLE -> 0.15f
            }
        )
    }

    LaunchedEffect(sessionId, loadingStage) {
        when (loadingStage) {
            PlayerLoadingStage.SEARCHING_SOURCE -> {
                targetProgress = maxOf(targetProgress, 0.15f)
                val milestones = listOf(
                    0.22f to 420L,
                    0.30f to 650L,
                    0.37f to 900L,
                    0.42f to 1200L,
                    0.45f to 1500L
                )
                for ((value, waitMs) in milestones) {
                    delay(waitMs)
                    targetProgress = maxOf(targetProgress, value)
                }
            }
            PlayerLoadingStage.RESOLVING_STREAM -> {
                targetProgress = maxOf(targetProgress, 0.52f)
                val milestones = listOf(
                    0.60f to 450L,
                    0.66f to 700L,
                    0.70f to 1000L
                )
                for ((value, waitMs) in milestones) {
                    delay(waitMs)
                    targetProgress = maxOf(targetProgress, value)
                }
            }
            PlayerLoadingStage.BUFFERING -> {
                targetProgress = maxOf(targetProgress, 0.74f)
                val milestones = listOf(
                    0.81f to 420L,
                    0.87f to 680L,
                    0.90f to 950L,
                    0.92f to 1300L
                )
                for ((value, waitMs) in milestones) {
                    delay(waitMs)
                    targetProgress = maxOf(targetProgress, value)
                }
            }
            PlayerLoadingStage.READY -> {
                targetProgress = 1.0f
            }
            PlayerLoadingStage.IDLE -> Unit
        }
    }

    val fillProgress by animateFloatAsState(
        targetValue = targetProgress,
        animationSpec = tween(
            durationMillis = if (loadingStage == PlayerLoadingStage.READY) 260 else 650,
            easing = FastOutSlowInEasing
        ),
        label = "videoProgressiveFill"
    )

    val infiniteTransition = rememberInfiniteTransition(label = "waveTransition")
    val wavePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * Math.PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wavePhase"
    )

    val density = LocalDensity.current
    val amplitudePx = with(density) { 3.5.dp.toPx() }

    var logoLoadFailed by remember(logoUrl) { mutableStateOf(false) }
    var backdropLoadFailed by remember(backdropImageUrl) { mutableStateOf(false) }
    val showLogo = !logoUrl.isNullOrBlank() && !logoLoadFailed
    val showBackdropImage = !backdropImageUrl.isNullOrBlank() && !backdropLoadFailed
    val primaryColor = MaterialTheme.colorScheme.primary
    val primaryContainerText = MaterialTheme.colorScheme.onPrimaryContainer
    val vividBrush = remember(primaryColor, primaryContainerText) {
        Brush.verticalGradient(
            colors = listOf(
                Color.White,
                primaryContainerText,
                primaryColor
            )
        )
    }

    val backdropColor = Color(0xFF0B0B12)
    val backdropScrimBrush = remember {
        Brush.verticalGradient(
            colors = listOf(
                Color(0xFF0B0B12).copy(alpha = 0.78f),
                Color(0xFF0B0B12).copy(alpha = 0.70f),
                Color(0xFF0B0B12).copy(alpha = 0.78f)
            )
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(backdropColor)
            .then(
                if (allowPassThroughInput) {
                    Modifier
                } else {
                    Modifier
                        .pointerInput(Unit) {}
                        .onPreviewKeyEvent { keyEvent ->
                            if (keyEvent.key == Key.Back || keyEvent.key == Key.Escape) {
                                false
                            } else {
                                true
                            }
                        }
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        if (showBackdropImage) {
            AsyncImage(
                model = backdropImageUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                onError = { backdropLoadFailed = true },
                modifier = Modifier
                    .fillMaxSize()
                    .alpha(0.28f)
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(backdropScrimBrush)
            )
        }
        if (onBackClick != null) {
            IconButton(
                onClick = onBackClick,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .statusBarsPadding()
                    .padding(start = 10.dp, top = 4.dp)
                    .size(40.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Geri",
                    tint = Color.White.copy(alpha = 0.85f)
                )
            }
        }
        Column(
            modifier = Modifier.padding(horizontal = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (showLogo) {
                val maxLogoWidth = if (isTv) 360.dp else 260.dp
                val maxLogoHeight = if (isTv) 136.dp else 104.dp
                Box(contentAlignment = Alignment.Center) {
                    // Bottom layer: 25% transparent muted logo
                    AsyncImage(
                        model = logoUrl,
                        contentDescription = title,
                        contentScale = ContentScale.Fit,
                        onError = { logoLoadFailed = true },
                        modifier = Modifier
                            .widthIn(min = 140.dp, max = maxLogoWidth)
                            .heightIn(min = 56.dp, max = maxLogoHeight)
                            .alpha(0.25f)
                    )
                    // Top layer: vivid full-color logo with liquid wave fill effect
                    AsyncImage(
                        model = logoUrl,
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        onError = { logoLoadFailed = true },
                        modifier = Modifier
                            .matchParentSize()
                            .clip(
                                WaveFillShape(
                                    progress = fillProgress,
                                    wavePhase = wavePhase,
                                    amplitudePx = amplitudePx
                                )
                            )
                    )
                }
            } else {
                val displayText = title.ifBlank { "FalconTV" }.uppercase(Locale.forLanguageTag("tr"))
                val titleSize = if (isTv) 38.sp else 30.sp
                val titleLineHeight = if (isTv) 44.sp else 36.sp
                Box(contentAlignment = Alignment.Center) {
                    // Bottom layer: 25% transparent muted bold title
                    Text(
                        text = displayText,
                        color = Color.White.copy(alpha = 0.25f),
                        fontSize = titleSize,
                        lineHeight = titleLineHeight,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 1.6.sp,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    // Top layer: vivid colorful bold title with liquid wave fill effect
                    Text(
                        text = displayText,
                        style = TextStyle(
                            brush = vividBrush,
                            fontSize = titleSize,
                            lineHeight = titleLineHeight,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 1.6.sp,
                            textAlign = TextAlign.Center
                        ),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.clip(
                            WaveFillShape(
                                progress = fillProgress,
                                wavePhase = wavePhase,
                                amplitudePx = amplitudePx
                            )
                        )
                    )
                }
            }
        }
    }
}

private class WaveFillShape(
    private val progress: Float,
    private val wavePhase: Float,
    private val amplitudePx: Float,
    private val waveCount: Float = 1.6f
) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density
    ): Outline {
        val p = progress.coerceIn(0f, 1f)
        if (p <= 0f) {
            return Outline.Generic(Path())
        }
        if (p >= 1f) {
            return Outline.Rectangle(Rect(0f, 0f, size.width, size.height))
        }

        val width = size.width
        val height = size.height
        val baseWaterY = height * (1f - p)

        val path = Path().apply {
            moveTo(0f, height)
            val startY = (baseWaterY + sin(wavePhase) * amplitudePx).coerceIn(0f, height)
            lineTo(0f, startY)

            val steps = 40
            for (i in 1..steps) {
                val x = (width * i) / steps
                val angle = wavePhase + (i.toFloat() / steps) * (2f * Math.PI.toFloat() * waveCount)
                val y = (baseWaterY + sin(angle) * amplitudePx).coerceIn(0f, height)
                lineTo(x, y)
            }

            lineTo(width, height)
            close()
        }

        return Outline.Generic(path)
    }
}

private val LocalSelectionDialogInitialFocus = compositionLocalOf<(() -> FocusRequester?)?> { null }

@Composable
private fun PlayerSelectionDialog(
    title: String,
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    val context = LocalContext.current
    val isTv = remember(context) { isTelevisionDevice(context) }
    val firstRowFocusRequester = remember { FocusRequester() }
    val closeFocusRequester = remember { FocusRequester() }
    var assignedFirstRow = false

    LaunchedEffect(title) {
        delay(80L)
        if (!firstRowFocusRequester.safeRequestFocus()) {
            closeFocusRequester.safeRequestFocus()
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clickable(
                    indication = null,
                    interactionSource = remember { MutableInteractionSource() },
                    onClick = onDismiss
                )
        ) {
            Surface(
                shape = RoundedCornerShape(if (isTv) 20.dp else 16.dp),
                color = Color(0xE610121C),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                tonalElevation = 10.dp,
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(
                        end = if (isTv) 14.dp else 10.dp,
                        top = if (isTv) 8.dp else 4.dp,
                        bottom = if (isTv) 8.dp else 4.dp
                    )
                    .fillMaxHeight(if (isTv) 0.94f else 0.98f)
                    .width(if (isTv) 348.dp else 298.dp)
                    .clickable(
                        indication = null,
                        interactionSource = remember { MutableInteractionSource() },
                        onClick = {}
                    )
            ) {
                Column(
                    modifier = Modifier.padding(
                        horizontal = if (isTv) 16.dp else 13.dp,
                        vertical = if (isTv) 12.dp else 9.dp
                    )
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = title,
                            color = Color.White,
                            fontSize = if (isTv) 18.sp else 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Box(
                            modifier = Modifier
                                .size(if (isTv) 32.dp else 28.dp)
                                .focusRequester(closeFocusRequester)
                            .tvFocusHighlight(shape = CircleShape, scaleFactor = 1.08f)
                            .clip(CircleShape)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = onDismiss
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Kapat",
                                tint = Color.White.copy(alpha = 0.78f),
                                modifier = Modifier.size(if (isTv) 20.dp else 18.dp)
                            )
                        }
                    }
                    HorizontalDivider(
                        color = Color.White.copy(alpha = 0.12f),
                        modifier = Modifier.padding(
                            top = if (isTv) 8.dp else 5.dp,
                            bottom = if (isTv) 8.dp else 6.dp
                        )
                    )
                    CompositionLocalProvider(
                        LocalSelectionDialogInitialFocus provides {
                            if (!assignedFirstRow) {
                                assignedFirstRow = true
                                firstRowFocusRequester
                            } else {
                                null
                            }
                        }
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f, fill = false)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(if (isTv) 7.dp else 5.dp),
                            content = content
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsMenuCardRow(
    icon: ImageVector,
    title: String,
    value: String,
    onClick: () -> Unit
) {
    val context = LocalContext.current
    val isTv = remember(context) { isTelevisionDevice(context) }
    val initialFocusProvider = LocalSelectionDialogInitialFocus.current
    val rowFocusRequester = remember { initialFocusProvider?.invoke() }
    var isFocused by remember { mutableStateOf(false) }

    val cardBg = if (isFocused) {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.24f)
    } else {
        Color.White.copy(alpha = 0.07f)
    }
    val borderColor = if (isFocused) {
        MaterialTheme.colorScheme.primary
    } else {
        Color.White.copy(alpha = 0.14f)
    }
    val rowShape = RoundedCornerShape(if (isTv) 14.dp else 11.dp)

    Surface(
        shape = rowShape,
        color = cardBg,
        border = BorderStroke(width = 1.dp, color = Color.White.copy(alpha = 0.14f)),
        modifier = Modifier
            .fillMaxWidth()
            .then(if (rowFocusRequester != null) Modifier.focusRequester(rowFocusRequester) else Modifier)
            .tvFocusHighlight(
                shape = rowShape,
                strokeWidth = 2.dp,
                scaleFactor = 1.01f,
                focusedBackgroundColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.24f),
                isTv = isTv
            )
            .onFocusChanged { isFocused = it.isFocused }
            .clip(rowShape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = if (isTv) 13.dp else 11.dp,
                    vertical = if (isTv) 10.dp else 8.dp
                ),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = if (isFocused) Color.White else MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(if (isTv) 20.dp else 18.dp)
            )
            Spacer(modifier = Modifier.width(if (isTv) 12.dp else 9.dp))
            Text(
                text = title,
                color = Color.White,
                fontSize = if (isTv) 14.sp else 13.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = value,
                color = if (isFocused) Color.White else Color.White.copy(alpha = 0.72f),
                fontSize = if (isTv) 13.sp else 12.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.widthIn(max = if (isTv) 136.dp else 118.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = null,
                tint = if (isFocused) Color.White else Color.White.copy(alpha = 0.55f),
                modifier = Modifier.size(if (isTv) 18.dp else 16.dp)
            )
        }
    }
}

@Composable
private fun SettingsToggleCardRow(
    icon: ImageVector,
    title: String,
    checked: Boolean,
    onToggle: () -> Unit
) {
    val context = LocalContext.current
    val isTv = remember(context) { isTelevisionDevice(context) }
    val initialFocusProvider = LocalSelectionDialogInitialFocus.current
    val rowFocusRequester = remember { initialFocusProvider?.invoke() }
    var isFocused by remember { mutableStateOf(false) }

    val cardBg = when {
        isFocused -> MaterialTheme.colorScheme.primary.copy(alpha = 0.24f)
        checked -> MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
        else -> Color.White.copy(alpha = 0.07f)
    }
    val borderColor = if (checked) {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
    } else {
        Color.White.copy(alpha = 0.14f)
    }
    val rowShape = RoundedCornerShape(if (isTv) 14.dp else 11.dp)

    Surface(
        shape = rowShape,
        color = cardBg,
        border = BorderStroke(width = 1.dp, color = borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .then(if (rowFocusRequester != null) Modifier.focusRequester(rowFocusRequester) else Modifier)
            .tvFocusHighlight(
                shape = rowShape,
                strokeWidth = 2.dp,
                scaleFactor = 1.01f,
                focusedBackgroundColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.24f),
                isTv = isTv
            )
            .onFocusChanged { isFocused = it.isFocused }
            .clip(rowShape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onToggle
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = if (isTv) 13.dp else 11.dp,
                    vertical = if (isTv) 8.dp else 6.dp
                ),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = if (isFocused || checked) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.85f),
                modifier = Modifier.size(if (isTv) 20.dp else 18.dp)
            )
            Spacer(modifier = Modifier.width(if (isTv) 12.dp else 9.dp))
            Text(
                text = title,
                color = Color.White,
                fontSize = if (isTv) 14.sp else 13.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Switch(
                checked = checked,
                onCheckedChange = null, // Row click handles both Touch and TV D-Pad OK cleanly
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.White,
                    checkedTrackColor = MaterialTheme.colorScheme.primary,
                    uncheckedThumbColor = Color.White.copy(alpha = 0.85f),
                    uncheckedTrackColor = Color.White.copy(alpha = 0.18f),
                    uncheckedBorderColor = Color.White.copy(alpha = 0.30f)
                )
            )
        }
    }
}

private fun formatLiveSubtitleStyleSummary(settings: PlaybackSettings): String {
    val sizeLabel = when {
        settings.subtitleTextSizeScale < 1.0f -> "Küçük"
        settings.subtitleTextSizeScale > 1.30f -> "Büyük"
        else -> "Orta"
    }
    val colorLabel = when (settings.subtitleTextColorHex) {
        0xFFFFEB3BL -> "Sarı"
        0xFFFFFFFFL -> "Beyaz"
        else -> SubtitleStyleDefaults.colorNameTr(settings.subtitleTextColorHex)
    }
    return "$sizeLabel • $colorLabel"
}

private fun selectSmartRewindSubtitleTrack(tracks: List<SubtitleTrackUi>): SubtitleTrackUi? {
    if (tracks.isEmpty()) return null
    val trLocale = Locale("tr", "TR")
    val turkishMatch = tracks.firstOrNull { track ->
        val fmt = track.group.getTrackFormat(track.trackIndex)
        val lang = fmt.language?.trim()?.lowercase(Locale.ROOT).orEmpty()
        val labelLower = track.label.lowercase(trLocale)
        lang == "tr" ||
            lang == "tur" ||
            lang.startsWith("tr-") ||
            lang.startsWith("tr_") ||
            labelLower.contains("türkçe") ||
            labelLower.contains("turkce") ||
            labelLower.contains("turkish")
    }
    return turkishMatch ?: tracks.firstOrNull()
}

@Composable
private fun SectionHeader(title: String) {
    Text(
        text = title,
        color = MaterialTheme.colorScheme.primary,
        fontSize = 12.sp,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(top = 4.dp, bottom = 2.dp)
    )
}

@Composable
private fun SelectionRow(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val initialFocusProvider = LocalSelectionDialogInitialFocus.current
    val rowFocusRequester = remember { initialFocusProvider?.invoke() }
    var isFocused by remember { mutableStateOf(false) }

    val bgColor = when {
        selected -> MaterialTheme.colorScheme.primary.copy(alpha = 0.24f)
        isFocused -> Color.White.copy(alpha = 0.14f)
        else -> Color.White.copy(alpha = 0.06f)
    }
    val borderColor = if (selected) {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
    } else {
        Color.White.copy(alpha = 0.12f)
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = bgColor,
        border = BorderStroke(width = 1.dp, color = borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .then(if (rowFocusRequester != null) Modifier.focusRequester(rowFocusRequester) else Modifier)
            .tvFocusHighlight(
                shape = RoundedCornerShape(12.dp),
                strokeWidth = 2.dp,
                scaleFactor = 1.01f,
                focusedBackgroundColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
            )
            .onFocusChanged { isFocused = it.isFocused }
            .clip(RoundedCornerShape(12.dp))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 13.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                color = if (selected || isFocused) Color.White else Color.White.copy(alpha = 0.88f),
                fontSize = 14.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                modifier = Modifier.weight(1f)
            )
            if (selected) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = "Seçili",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

private fun formatLanguageName(langCode: String?): String? {
    val raw = langCode?.trim()?.lowercase() ?: return null
    if (raw.isBlank() || raw == "und") return null
    if (raw.contains("türkçe") || raw.contains("turkce") || raw.contains("turkish") || raw.contains("dublaj")) {
        return "Türkçe"
    }
    if (raw.contains("ingilizce") || raw.contains("english")) {
        return "Orijinal (İngilizce)"
    }
    if (raw.contains("orijinal") || raw.contains("original") || raw == "org") {
        return "Orijinal"
    }
    val code = raw.substringBefore('-').substringBefore('_').substringBefore(' ')
    return when (code) {
        "tr", "tur" -> "Türkçe"
        "en", "eng" -> "Orijinal (İngilizce)"
        "orig", "org" -> "Orijinal"
        "de", "deu", "ger", "german", "almanca" -> "Almanca"
        "fr", "fra", "fre", "french", "fransızca" -> "Fransızca"
        "es", "spa", "spanish", "ispanyolca" -> "İspanyolca"
        "it", "ita", "italian", "italyanca" -> "İtalyanca"
        "ru", "rus", "russian", "rusça" -> "Rusça"
        "ja", "jpn", "japanese", "japonca" -> "Japonca"
        "ko", "kor", "korean", "korece" -> "Korece"
        "zh", "zho", "chi", "chinese", "çince" -> "Çince"
        "ar", "ara", "arabic", "arapça" -> "Arapça"
        "pt", "por", "portuguese", "portekizce" -> "Portekizce"
        else -> {
            if (code.length in 2..3 && code.all { it in 'a'..'z' }) {
                Locale.forLanguageTag(code)
                    .getDisplayLanguage(Locale.forLanguageTag("tr"))
                    .replaceFirstChar { it.uppercase() }
            } else {
                null
            }
        }
    }
}

private fun formatAudioTrackLabel(
    format: Format,
    trackIndex: Int,
    totalTracks: Int,
    audioTrackHints: List<String>,
    activeSourceLang: String?
): String {
    val rawLabel = format.label?.trim().orEmpty()
    val mappedRawLabel = formatLanguageName(rawLabel)
    val langName = formatLanguageName(format.language)
    val hintLabel = audioTrackHints.getOrNull(trackIndex)?.takeIf { it.isNotBlank() }
    val sourceFallback = if (totalTracks == 1 && !activeSourceLang.isNullOrBlank()) {
        val lower = activeSourceLang.lowercase()
        when {
            lower.contains("dual") || lower.contains("çift") -> null
            lower.contains("türkçe") || lower.contains("dublaj") -> "Türkçe"
            lower.contains("orijinal") || lower.contains("altyaz") -> "Orijinal"
            else -> null
        }
    } else null

    val base = when {
        mappedRawLabel != null -> mappedRawLabel
        langName != null -> langName
        rawLabel.isNotBlank() -> rawLabel
        hintLabel != null -> hintLabel
        sourceFallback != null -> sourceFallback
        else -> "Ses ${trackIndex + 1}"
    }
    return if (format.channelCount >= 6) "$base (5.1)" else base
}

private fun formatSubtitleTrackLabel(format: Format, fallbackIndex: Int): String {
    val rawLabel = format.label?.trim().orEmpty()
    if (rawLabel.contains("(") || rawLabel.contains("•")) {
        return rawLabel
    }
    val mappedRawLabel = formatLanguageName(rawLabel)
    val langName = formatLanguageName(format.language)
    return when {
        mappedRawLabel != null -> mappedRawLabel.removePrefix("Orijinal (").removeSuffix(")")
        rawLabel.isNotBlank() -> rawLabel
        langName != null -> langName.removePrefix("Orijinal (").removeSuffix(")")
        else -> "Altyazı $fallbackIndex"
    }
}

private enum class ExternalSubtitleTab(val label: String) {
    OPENSUBTITLES("OpenSubtitles"),
    DIRECT_URL("URL Bağlantısı"),
    LOCAL_FILE("Dosya Seç")
}

@Composable
private fun ExternalSubtitlePickerDialog(
    initialContext: SubtitleSearchContext,
    onSearch: suspend (
        query: String,
        language: SubtitleSearchLanguage,
        season: Int?,
        episode: Int?
    ) -> Result<List<ExternalSubtitleResult>>,
    onSelectResult: suspend (ExternalSubtitleResult) -> Result<SubtitleTrack>,
    onSubmitUrl: suspend (url: String, language: SubtitleSearchLanguage) -> Result<SubtitleTrack>,
    onPickLocalFile: suspend (uri: Uri, fileName: String, language: SubtitleSearchLanguage) -> Result<SubtitleTrack>,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var selectedTab by remember { mutableStateOf(ExternalSubtitleTab.OPENSUBTITLES) }
    var selectedLanguage by remember { mutableStateOf(SubtitleSearchLanguage.TURKISH) }

    // OpenSubtitles search state
    var searchQuery by remember(initialContext.query) { mutableStateOf(initialContext.query) }
    var seasonText by remember(initialContext.season) {
        mutableStateOf(initialContext.season?.toString().orEmpty())
    }
    var episodeText by remember(initialContext.episode) {
        mutableStateOf(initialContext.episode?.toString().orEmpty())
    }
    var isSearching by remember { mutableStateOf(false) }
    var searchResults by remember { mutableStateOf<List<ExternalSubtitleResult>>(emptyList()) }
    var hasSearchedOnce by remember { mutableStateOf(false) }
    var downloadingId by remember { mutableStateOf<String?>(null) }

    // Direct URL state
    var externalUrl by remember { mutableStateOf("") }
    var isAttachingExternal by remember { mutableStateOf(false) }

    // Shared inline error message
    var errorMessage by remember { mutableStateOf<String?>(null) }

    fun triggerSearch(langOverride: SubtitleSearchLanguage = selectedLanguage) {
        val q = searchQuery.trim()
        if (q.isBlank()) {
            errorMessage = "Arama için film veya dizi adı yazın."
            return
        }
        val sNum = seasonText.trim().toIntOrNull()?.takeIf { it > 0 }
        val eNum = episodeText.trim().toIntOrNull()?.takeIf { it > 0 }
        scope.launch {
            isSearching = true
            errorMessage = null
            val res = onSearch(q, langOverride, sNum, eNum)
            isSearching = false
            hasSearchedOnce = true
            res.onSuccess { list ->
                searchResults = list
            }.onFailure { err ->
                searchResults = emptyList()
                errorMessage = err.localizedMessage ?: "Altyazı araması başarısız oldu."
            }
        }
    }

    // Auto-search OpenSubtitles when dialog opens with a prefilled title
    LaunchedEffect(Unit) {
        if (searchQuery.isNotBlank()) {
            triggerSearch(selectedLanguage)
        }
    }

    val documentPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val fileName = resolveDisplayFileName(context, uri)
        scope.launch {
            isAttachingExternal = true
            errorMessage = null
            val res = onPickLocalFile(uri, fileName, selectedLanguage)
            isAttachingExternal = false
            res.onFailure { err ->
                errorMessage = err.localizedMessage ?: "Altyazı dosyası eklenemedi."
            }
        }
    }

    val inputColors = OutlinedTextFieldDefaults.colors(
        focusedTextColor = Color.White,
        unfocusedTextColor = Color.White,
        cursorColor = MaterialTheme.colorScheme.primary,
        focusedBorderColor = MaterialTheme.colorScheme.primary,
        unfocusedBorderColor = Color.White.copy(alpha = 0.25f),
        focusedLabelColor = MaterialTheme.colorScheme.primary,
        unfocusedLabelColor = Color.White.copy(alpha = 0.6f),
        focusedPlaceholderColor = Color.White.copy(alpha = 0.45f),
        unfocusedPlaceholderColor = Color.White.copy(alpha = 0.45f)
    )

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = Color(0xFF16161E),
            tonalElevation = 10.dp,
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
            modifier = Modifier
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .widthIn(max = 560.dp)
                .fillMaxWidth()
                .heightIn(max = 460.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Subtitles,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Harici Altyazı Ekle",
                            color = Color.White,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .tvFocusHighlight(shape = CircleShape, scaleFactor = 1.08f)
                            .clip(CircleShape)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = onDismiss
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Kapat",
                            tint = Color.White.copy(alpha = 0.7f)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Mode Tabs (OpenSubtitles / URL / Dosya)
                val firstTabFocusRequester = remember { FocusRequester() }
                LaunchedEffect(Unit) {
                    delay(80L)
                    firstTabFocusRequester.safeRequestFocus()
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ExternalSubtitleTab.entries.forEachIndexed { index, tab ->
                        val active = selectedTab == tab
                        val icon = when (tab) {
                            ExternalSubtitleTab.OPENSUBTITLES -> Icons.Default.Search
                            ExternalSubtitleTab.DIRECT_URL -> Icons.Default.Link
                            ExternalSubtitleTab.LOCAL_FILE -> Icons.Default.FolderOpen
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (active) {
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)
                            } else {
                                Color.White.copy(alpha = 0.08f)
                            },
                            border = BorderStroke(
                                1.dp,
                                if (active) MaterialTheme.colorScheme.primary else Color.Transparent
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .then(
                                    if (index == 0) Modifier.focusRequester(firstTabFocusRequester)
                                    else Modifier
                                )
                                .tvFocusHighlight(shape = RoundedCornerShape(10.dp), scaleFactor = 1.04f)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null
                                ) {
                                    selectedTab = tab
                                    errorMessage = null
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = tab.label,
                                    tint = if (active) Color.White else Color.White.copy(alpha = 0.7f),
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = tab.label,
                                    color = if (active) Color.White else Color.White.copy(alpha = 0.75f),
                                    fontSize = 12.sp,
                                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Language Chips Row (Türkçe selected by default)
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(SubtitleSearchLanguage.entries) { lang ->
                        val isSelected = selectedLanguage == lang
                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                if (selectedLanguage != lang) {
                                    selectedLanguage = lang
                                    if (selectedTab == ExternalSubtitleTab.OPENSUBTITLES && searchQuery.isNotBlank()) {
                                        triggerSearch(lang)
                                    }
                                }
                            },
                            label = {
                                Text(
                                    text = lang.displayName,
                                    fontSize = 12.sp,
                                    maxLines = 1
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = Color.White,
                                containerColor = Color.White.copy(alpha = 0.08f),
                                labelColor = Color.White.copy(alpha = 0.8f)
                            ),
                            border = null,
                            modifier = Modifier.tvFocusHighlight(shape = RoundedCornerShape(10.dp), scaleFactor = 1.04f)
                        )
                    }
                }

                if (!errorMessage.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = errorMessage!!,
                        color = Color(0xFFFF8A80),
                        fontSize = 12.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                when (selectedTab) {
                    ExternalSubtitleTab.OPENSUBTITLES -> {
                        val focusManager = LocalFocusManager.current
                        // Search bar + optional Season/Episode fields
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                placeholder = { Text("Film veya dizi adı...", fontSize = 13.sp) },
                                singleLine = true,
                                colors = inputColors,
                                textStyle = LocalTextStyle.current.copy(fontSize = 13.sp),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                keyboardActions = KeyboardActions(onSearch = { triggerSearch() }),
                                modifier = Modifier
                                    .weight(1f)
                                    .tvDpadTextFieldNavigation(focusManager)
                            )
                            if (initialContext.isSeries || seasonText.isNotBlank() || episodeText.isNotBlank()) {
                                OutlinedTextField(
                                    value = seasonText,
                                    onValueChange = { v -> seasonText = v.filter { it.isDigit() }.take(2) },
                                    placeholder = { Text("S", fontSize = 12.sp) },
                                    singleLine = true,
                                    colors = inputColors,
                                    textStyle = LocalTextStyle.current.copy(fontSize = 13.sp),
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier
                                        .width(54.dp)
                                        .tvDpadTextFieldNavigation(focusManager)
                                )
                                OutlinedTextField(
                                    value = episodeText,
                                    onValueChange = { v -> episodeText = v.filter { it.isDigit() }.take(3) },
                                    placeholder = { Text("B", fontSize = 12.sp) },
                                    singleLine = true,
                                    colors = inputColors,
                                    textStyle = LocalTextStyle.current.copy(fontSize = 13.sp),
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier
                                        .width(56.dp)
                                        .tvDpadTextFieldNavigation(focusManager)
                                )
                            }
                            Button(
                                onClick = { triggerSearch() },
                                enabled = !isSearching && downloadingId == null,
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 14.dp),
                                modifier = Modifier.tvFocusHighlight(shape = RoundedCornerShape(10.dp))
                            ) {
                                if (isSearching) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp,
                                        color = Color.White
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Default.Search,
                                        contentDescription = "Ara",
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        // Results list
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                        ) {
                            when {
                                isSearching -> {
                                    Row(
                                        modifier = Modifier.align(Alignment.Center),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(20.dp),
                                            strokeWidth = 2.dp,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = "OpenSubtitles.org aranıyor...",
                                            color = Color.White.copy(alpha = 0.8f),
                                            fontSize = 13.sp
                                        )
                                    }
                                }
                                searchResults.isEmpty() -> {
                                    Text(
                                        text = if (hasSearchedOnce) {
                                            "${selectedLanguage.displayName} dilinde altyazı bulunamadı. Orijinal (İngilizce) adını yazarak tekrar arayabilir veya URL Bağlantısı sekmesini kullanabilirsiniz."
                                        } else {
                                            "OpenSubtitles.org üzerinden aramak için içerik adını yazıp Ara butonuna basın."
                                        },
                                        color = Color.White.copy(alpha = 0.65f),
                                        fontSize = 13.sp,
                                        modifier = Modifier
                                            .align(Alignment.Center)
                                            .padding(horizontal = 12.dp)
                                    )
                                }
                                else -> {
                                    LazyColumn(
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.fillMaxSize()
                                    ) {
                                        items(searchResults, key = { it.id }) { item ->
                                            val isBusy = downloadingId == item.id
                                            Surface(
                                                shape = RoundedCornerShape(10.dp),
                                                color = Color.White.copy(alpha = 0.07f),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .tvFocusHighlight(
                                                        shape = RoundedCornerShape(10.dp),
                                                        scaleFactor = 1.01f,
                                                        focusedBackgroundColor = Color.White.copy(alpha = 0.14f)
                                                    )
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .clickable(
                                                        interactionSource = remember { MutableInteractionSource() },
                                                        indication = null,
                                                        enabled = downloadingId == null
                                                    ) {
                                                        scope.launch {
                                                            downloadingId = item.id
                                                            errorMessage = null
                                                            val res = onSelectResult(item)
                                                            downloadingId = null
                                                            res.onFailure { err ->
                                                                errorMessage = err.localizedMessage
                                                                    ?: "Altyazı indirilemedi."
                                                            }
                                                        }
                                                    }
                                            ) {
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text(
                                                            text = item.fileName,
                                                            color = Color.White,
                                                            fontSize = 13.sp,
                                                            fontWeight = FontWeight.Medium,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                        Spacer(modifier = Modifier.height(2.dp))
                                                        val downloadsStr = formatSubtitleDownloadCount(item.downloadCount)
                                                        val metaText = buildList {
                                                            add(item.languageName)
                                                            add(item.format.uppercase(Locale.ROOT))
                                                            if (downloadsStr.isNotBlank()) add(downloadsStr)
                                                            add(item.source)
                                                        }.joinToString(" • ")
                                                        Text(
                                                            text = metaText,
                                                            color = Color.White.copy(alpha = 0.6f),
                                                            fontSize = 11.sp,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                    Spacer(modifier = Modifier.width(8.dp))
                                                    if (isBusy) {
                                                        CircularProgressIndicator(
                                                            modifier = Modifier.size(18.dp),
                                                            strokeWidth = 2.dp,
                                                            color = MaterialTheme.colorScheme.primary
                                                        )
                                                    } else {
                                                        Icon(
                                                            imageVector = Icons.Default.Add,
                                                            contentDescription = "Ekle",
                                                            tint = MaterialTheme.colorScheme.primary,
                                                            modifier = Modifier.size(20.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    ExternalSubtitleTab.DIRECT_URL -> {
                        val focusManager = LocalFocusManager.current
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "OpenSubtitles.org altyazı sayfası linkini veya doğrudan .srt / .vtt / .gz / .zip bağlantısını yapıştırın:",
                                color = Color.White.copy(alpha = 0.75f),
                                fontSize = 12.sp
                            )
                            OutlinedTextField(
                                value = externalUrl,
                                onValueChange = { externalUrl = it },
                                placeholder = {
                                    Text(
                                        "https://www.opensubtitles.org/tr/subtitles/...",
                                        fontSize = 12.sp
                                    )
                                },
                                singleLine = true,
                                colors = inputColors,
                                textStyle = LocalTextStyle.current.copy(fontSize = 13.sp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .tvDpadTextFieldNavigation(focusManager)
                            )
                            Button(
                                onClick = {
                                    val trimmed = externalUrl.trim()
                                    if (!trimmed.startsWith("http://", ignoreCase = true) &&
                                        !trimmed.startsWith("https://", ignoreCase = true)
                                    ) {
                                        errorMessage = "Geçerli bir http:// veya https:// bağlantısı girin."
                                        return@Button
                                    }
                                    scope.launch {
                                        isAttachingExternal = true
                                        errorMessage = null
                                        val res = onSubmitUrl(trimmed, selectedLanguage)
                                        isAttachingExternal = false
                                        res.onFailure { err ->
                                            errorMessage = err.localizedMessage ?: "Bağlantıdan altyazı yüklenemedi."
                                        }
                                    }
                                },
                                enabled = !isAttachingExternal && externalUrl.isNotBlank(),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .tvFocusHighlight(shape = RoundedCornerShape(10.dp))
                            ) {
                                if (isAttachingExternal) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp,
                                        color = Color.White
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("İndiriliyor ve ekleniyor...")
                                } else {
                                    Icon(
                                        imageVector = Icons.Default.CloudDownload,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Altyazıyı İndir ve Videoya Ekle", fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }

                    ExternalSubtitleTab.LOCAL_FILE -> {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "Cihazınıza indirdiğiniz .srt, .vtt, .gz veya .zip altyazı dosyasını seçin. Türkçe karakter kodlaması (CP1254 / UTF-8) otomatik düzeltilir.",
                                color = Color.White.copy(alpha = 0.75f),
                                fontSize = 13.sp,
                                modifier = Modifier.padding(horizontal = 8.dp)
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Button(
                                onClick = {
                                    runCatching {
                                        documentPickerLauncher.launch(arrayOf("*/*"))
                                    }.onFailure {
                                        errorMessage = "Bu TV cihazında sistem dosya seçicisi bulunamadı. OpenSubtitles araması veya URL Bağlantısı sekmesini kullanabilirsiniz."
                                    }
                                },
                                enabled = !isAttachingExternal,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.tvFocusHighlight(shape = RoundedCornerShape(12.dp))
                            ) {
                                if (isAttachingExternal) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp,
                                        color = Color.White
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Yükleniyor...")
                                } else {
                                    Icon(
                                        imageVector = Icons.Default.FolderOpen,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Cihazdan Altyazı Dosyası Seç", fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun formatSubtitleDownloadCount(count: Int): String {
    if (count <= 0) return ""
    return when {
        count >= 1_000_000 -> String.format(Locale.US, "%.1fM indirme", count / 1_000_000f)
        count >= 1_000 -> String.format(Locale.US, "%.1fB indirme", count / 1_000f)
        else -> "$count indirme"
    }
}

private fun resolveDisplayFileName(context: Context, uri: Uri): String {
    return try {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) cursor.getString(idx) else null
                } else null
            }
            ?: uri.lastPathSegment
            ?: "altyazi.srt"
    } catch (_: Exception) {
        uri.lastPathSegment ?: "altyazi.srt"
    }
}

private fun formatSpeed(speed: Float): String {
    return if (speed == speed.toInt().toFloat()) {
        speed.toInt().toString()
    } else {
        speed.toString()
    }
}

private fun formatTime(millis: Long): String {
    val totalSeconds = millis / 1000
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    val hours = minutes / 60
    return if (hours > 0) {
        String.format(Locale.US, "%d:%02d:%02d", hours, minutes % 60, seconds)
    } else {
        String.format(Locale.US, "%02d:%02d", minutes, seconds)
    }
}

@androidx.annotation.OptIn(UnstableApi::class)
private fun applySubtitleStyleToView(
    subtitleView: SubtitleView?,
    playbackSettings: PlaybackSettings,
    bottomPaddingFraction: Float = playbackSettings.normalized().subtitlePosition.paddingFraction
) {
    val view = subtitleView ?: return
    val normalized = playbackSettings.normalized()
    val baseTypeface = when (normalized.subtitleFontFamily) {
        SubtitleFontFamily.DEFAULT -> Typeface.DEFAULT
        SubtitleFontFamily.SANS_SERIF -> Typeface.SANS_SERIF
        SubtitleFontFamily.SERIF -> Typeface.SERIF
        SubtitleFontFamily.MONOSPACE -> Typeface.MONOSPACE
    }
    val typeface = Typeface.create(
        baseTypeface,
        if (normalized.subtitleBold) Typeface.BOLD else Typeface.NORMAL
    )
    val edgeType = when (normalized.subtitleEdgeStyle) {
        SubtitleEdgeStyle.DROP_SHADOW -> CaptionStyleCompat.EDGE_TYPE_DROP_SHADOW
        SubtitleEdgeStyle.OUTLINE -> CaptionStyleCompat.EDGE_TYPE_OUTLINE
        SubtitleEdgeStyle.RAISED -> CaptionStyleCompat.EDGE_TYPE_RAISED
        SubtitleEdgeStyle.NONE -> CaptionStyleCompat.EDGE_TYPE_NONE
    }
    view.setStyle(
        CaptionStyleCompat(
            normalized.subtitleTextColorHex.toInt(),
            normalized.subtitleBackgroundStyle.argbColor,
            AndroidColor.TRANSPARENT,
            edgeType,
            AndroidColor.BLACK,
            typeface
        )
    )
    view.setFractionalTextSize(SubtitleView.DEFAULT_TEXT_SIZE_FRACTION * normalized.subtitleTextSizeScale)
    view.setBottomPaddingFraction(
        SubtitleControlsHelper.clampBottomPaddingFraction(bottomPaddingFraction)
    )
    view.setApplyEmbeddedStyles(false)
    view.setApplyEmbeddedFontSizes(false)
}

@Composable
private fun LiveChannelTransportButton(
    icon: ImageVector,
    label: String,
    channelName: String,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val isPrevious = label == "Önceki"
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = Color(0xFF0C111E).copy(alpha = 0.62f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
        modifier = Modifier
            .widthIn(max = 168.dp)
            .tvFocusHighlight(
                shape = RoundedCornerShape(22.dp),
                scaleFactor = 1.06f,
                focusedBackgroundColor = Color.White.copy(alpha = 0.20f)
            )
            .clip(RoundedCornerShape(22.dp))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                enabled = enabled,
                onClick = onClick
            )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (isPrevious) {
                Icon(
                    imageVector = icon,
                    contentDescription = "$label Kanal",
                    tint = if (enabled) Color.White else Color.White.copy(alpha = 0.35f),
                    modifier = Modifier.size(22.dp)
                )
            }
            Column(
                modifier = Modifier.weight(1f, fill = false),
                horizontalAlignment = if (isPrevious) Alignment.Start else Alignment.End
            ) {
                Text(
                    text = label,
                    color = if (enabled) Color.White.copy(alpha = 0.72f) else Color.White.copy(alpha = 0.38f),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = channelName.ifBlank { "Kanal" },
                    color = if (enabled) Color.White else Color.White.copy(alpha = 0.38f),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (!isPrevious) {
                Icon(
                    imageVector = icon,
                    contentDescription = "$label Kanal",
                    tint = if (enabled) Color.White else Color.White.copy(alpha = 0.35f),
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

@Composable
private fun LiveTvPlayerChannelDrawer(
    channels: List<LiveTvChannel>,
    activeChannelIndex: Int,
    favoriteKeySet: Set<String>,
    epgMap: Map<String, ChannelEpgInfo> = emptyMap(),
    epgNowMs: Long = System.currentTimeMillis(),
    listState: LazyListState,
    activeChannelFocusRequester: FocusRequester,
    hasAdjacentChannels: Boolean,
    isSwitching: Boolean,
    onSelectChannel: (LiveTvChannel) -> Unit,
    onPreviousChannel: () -> Unit,
    onNextChannel: () -> Unit,
    onMoveFocusToControls: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color(0xFF080C16).copy(alpha = 0.56f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
        modifier = modifier
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Header: "Kanallar" + active index + quick Önceki / Sonraki Kanal buttons
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.Black.copy(alpha = 0.24f))
                    .padding(horizontal = 10.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Kanallar",
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                    val subtitle = if (activeChannelIndex >= 0) {
                        "${activeChannelIndex + 1} / ${channels.size}"
                    } else {
                        "${channels.size} kanal"
                    }
                    Text(
                        text = subtitle,
                        color = Color.White.copy(alpha = 0.68f),
                        fontSize = 10.sp,
                        maxLines = 1
                    )
                }

                if (hasAdjacentChannels) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = Color.White.copy(alpha = 0.12f),
                            modifier = Modifier
                                .size(28.dp)
                                .tvFocusHighlight(shape = CircleShape, scaleFactor = 1.08f)
                                .clip(CircleShape)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    enabled = !isSwitching,
                                    onClick = onPreviousChannel
                                )
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.SkipPrevious,
                                    contentDescription = "Önceki Kanal",
                                    tint = Color.White,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                        }
                        Surface(
                            shape = CircleShape,
                            color = Color.White.copy(alpha = 0.12f),
                            modifier = Modifier
                                .size(28.dp)
                                .tvFocusHighlight(shape = CircleShape, scaleFactor = 1.08f)
                                .clip(CircleShape)
                                .onPreviewKeyEvent { ev ->
                                    if (ev.type == KeyEventType.KeyDown && ev.key == Key.DirectionRight) {
                                        onMoveFocusToControls()
                                        true
                                    } else {
                                        false
                                    }
                                }
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    enabled = !isSwitching,
                                    onClick = onNextChannel
                                )
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.SkipNext,
                                    contentDescription = "Sonraki Kanal",
                                    tint = Color.White,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = Color.White.copy(alpha = 0.10f))

            LazyColumn(
                state = listState,
                contentPadding = PaddingValues(horizontal = 7.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                itemsIndexed(
                    items = channels,
                    key = { idx, ch -> "player_ltv_${idx}_${ch.id}" }
                ) { index, channel ->
                    val isCurrent = index == activeChannelIndex
                    val isFav = DiscoveryCatalogs.liveTvFavoriteKey(channel.streamUrl) in favoriteKeySet
                    val attachActiveRequester = isCurrent || (activeChannelIndex < 0 && index == 0)
                    val channelProgram = epgMap[DiscoveryCatalogs.liveTvChannelStableKey(channel)]?.activeAt(epgNowMs)
                    LiveTvPlayerChannelRow(
                        index = index,
                        channel = channel,
                        currentProgramTitle = channelProgram?.title,
                        isCurrent = isCurrent,
                        isFavorite = isFav,
                        focusRequester = if (attachActiveRequester) activeChannelFocusRequester else null,
                        onClick = { onSelectChannel(channel) },
                        onMoveFocusRight = onMoveFocusToControls
                    )
                }
            }
        }
    }
}

@Composable
private fun LiveTvPlayerChannelRow(
    index: Int,
    channel: LiveTvChannel,
    currentProgramTitle: String? = null,
    isCurrent: Boolean,
    isFavorite: Boolean,
    focusRequester: FocusRequester?,
    onClick: () -> Unit,
    onMoveFocusRight: () -> Unit
) {
    var logoLoaded by remember(channel.logoUrl) { mutableStateOf(false) }
    val accent = Color(channel.accentHex)
    val rowShape = RoundedCornerShape(10.dp)
    val bgColor = when {
        isCurrent -> MaterialTheme.colorScheme.primary.copy(alpha = 0.34f)
        else -> Color.White.copy(alpha = 0.05f)
    }
    val borderColor = when {
        isCurrent -> MaterialTheme.colorScheme.primary.copy(alpha = 0.80f)
        isFavorite -> Color(0xFFEF4444).copy(alpha = 0.30f)
        else -> Color.Transparent
    }

    Surface(
        shape = rowShape,
        color = bgColor,
        border = if (borderColor != Color.Transparent) BorderStroke(1.dp, borderColor) else null,
        modifier = Modifier
            .fillMaxWidth()
            .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier)
            .tvFocusHighlight(
                shape = rowShape,
                scaleFactor = 1.01f,
                focusedBackgroundColor = Color.White.copy(alpha = 0.18f)
            )
            .clip(rowShape)
            .onPreviewKeyEvent { ev ->
                if (ev.type == KeyEventType.KeyDown && ev.key == Key.DirectionRight) {
                    onMoveFocusRight()
                    true
                } else {
                    false
                }
            }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${index + 1}",
                color = if (isCurrent) Color.White else Color.White.copy(alpha = 0.58f),
                fontSize = 11.sp,
                fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                modifier = Modifier.widthIn(min = 18.dp)
            )

            Spacer(modifier = Modifier.width(5.dp))

            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(RoundedCornerShape(7.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(accent.copy(alpha = 0.88f), accent.copy(alpha = 0.55f))
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (!logoLoaded) {
                    Icon(
                        imageVector = Icons.Default.Tv,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.9f),
                        modifier = Modifier.size(14.dp)
                    )
                }
                if (channel.logoUrl.isNotBlank()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(if (logoLoaded) Color.White.copy(alpha = 0.93f) else Color.Transparent),
                        contentAlignment = Alignment.Center
                    ) {
                        AsyncImage(
                            model = channel.logoUrl,
                            contentDescription = channel.name,
                            contentScale = ContentScale.Fit,
                            onSuccess = { logoLoaded = true },
                            onError = { logoLoaded = false },
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(3.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = channel.name,
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val subtitleLine = currentProgramTitle?.takeIf { it.isNotBlank() } ?: channel.category
                if (subtitleLine.isNotBlank()) {
                    Text(
                        text = subtitleLine,
                        color = if (!currentProgramTitle.isNullOrBlank()) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            Color.White.copy(alpha = 0.62f)
                        },
                        fontSize = 10.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (isFavorite) {
                Spacer(modifier = Modifier.width(4.dp))
                Icon(
                    imageVector = Icons.Default.Favorite,
                    contentDescription = "Favori",
                    tint = Color(0xFFEF4444),
                    modifier = Modifier.size(13.dp)
                )
            }

            if (isCurrent) {
                Spacer(modifier = Modifier.width(5.dp))
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFEF4444))
                )
            }
        }
    }
}

/**
 * Canlı TV yayını açıkken ve kontroller kapalıyken DPAD_UP / DPAD_DOWN ile açılan
 * yarı saydam buzlu cam görünümlü şeffaf Mini Kanal Şeridi (Quick EPG / Zap).
 */
@Composable
private fun LiveTvQuickChannelStrip(
    channels: List<LiveTvChannel>,
    activeChannelIndex: Int,
    highlightedIndex: Int,
    activeProgramInfo: String,
    epgMap: Map<String, ChannelEpgInfo> = emptyMap(),
    epgNowMs: Long = System.currentTimeMillis(),
    listState: LazyListState,
    isSwitching: Boolean,
    onSelectChannel: (LiveTvChannel) -> Unit,
    modifier: Modifier = Modifier
) {
    val glassShape = RoundedCornerShape(20.dp)
    val glassGradient = remember {
        Brush.verticalGradient(
            colors = listOf(
                Color(0xCC0D1224),
                Color(0xB811182E),
                Color(0xCC090D1A)
            )
        )
    }
    val liveThemeAccent = MaterialTheme.colorScheme.primary
    val liveThemeSoftText = MaterialTheme.colorScheme.onPrimaryContainer
    val glassBorderBrush = remember(liveThemeAccent) {
        Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.28f),
                liveThemeAccent.copy(alpha = 0.48f),
                Color.White.copy(alpha = 0.12f)
            )
        )
    }

    Box(
        modifier = modifier
            .clip(glassShape)
            .background(glassGradient)
            .border(width = 1.dp, brush = glassBorderBrush, shape = glassShape)
    ) {
        // Hafif üst cam parlama katmanı (frosted glass hissi)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.09f),
                            Color.Transparent
                        )
                    )
                )
        )

        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFEF4444))
                    )
                    Text(
                        text = "Hızlı Kanal",
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }

                Surface(
                    color = Color.White.copy(alpha = 0.10f),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f))
                ) {
                    val safeIdx = highlightedIndex.coerceIn(0, (channels.size - 1).coerceAtLeast(0))
                    Text(
                        text = if (channels.isNotEmpty()) "${safeIdx + 1} / ${channels.size}" else "0",
                        color = liveThemeSoftText,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }
            }

            HorizontalDivider(color = Color.White.copy(alpha = 0.10f))

            LazyColumn(
                state = listState,
                contentPadding = PaddingValues(horizontal = 9.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier.weight(1f)
            ) {
                itemsIndexed(
                    items = channels,
                    key = { idx, ch -> "quick_epg_${idx}_${ch.id}" }
                ) { index, channel ->
                    val isCurrent = index == activeChannelIndex
                    val isHighlighted = index == highlightedIndex
                    var logoLoaded by remember(channel.logoUrl) { mutableStateOf(false) }
                    val accent = Color(channel.accentHex)
                    val rowShape = RoundedCornerShape(12.dp)

                    val channelEpgProgram = epgMap[DiscoveryCatalogs.liveTvChannelStableKey(channel)]?.activeAt(epgNowMs)
                    val programLine = when {
                        channelEpgProgram != null -> "${channelEpgProgram.title} (${channelEpgProgram.timeRangeLabel()})"
                        isCurrent && activeProgramInfo.isNotBlank() -> activeProgramInfo
                        channel.category.isNotBlank() && channel.playlistName.isNotBlank() ->
                            "${channel.category} • ${channel.playlistName}"
                        channel.category.isNotBlank() -> channel.category
                        channel.playlistName.isNotBlank() -> channel.playlistName
                        else -> "Canlı Yayın"
                    }

                    Surface(
                        shape = rowShape,
                        color = when {
                            isHighlighted -> liveThemeAccent.copy(alpha = 0.30f)
                            isCurrent -> Color.White.copy(alpha = 0.11f)
                            else -> Color.White.copy(alpha = 0.04f)
                        },
                        border = when {
                            isHighlighted -> BorderStroke(1.5.dp, liveThemeAccent)
                            isCurrent -> BorderStroke(1.dp, Color.White.copy(alpha = 0.24f))
                            else -> null
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(rowShape)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                enabled = !isSwitching,
                                onClick = { onSelectChannel(channel) }
                            )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 9.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = String.format(Locale.US, "%02d", index + 1),
                                color = if (isHighlighted || isCurrent) liveThemeSoftText else Color.White.copy(alpha = 0.50f),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.widthIn(min = 22.dp)
                            )

                            Spacer(modifier = Modifier.width(6.dp))

                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(
                                        Brush.linearGradient(
                                            colors = listOf(accent.copy(alpha = 0.90f), accent.copy(alpha = 0.55f))
                                        )
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                if (!logoLoaded) {
                                    Icon(
                                        imageVector = Icons.Default.Tv,
                                        contentDescription = null,
                                        tint = Color.White.copy(alpha = 0.92f),
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                if (channel.logoUrl.isNotBlank()) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(if (logoLoaded) Color.White.copy(alpha = 0.94f) else Color.Transparent),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        AsyncImage(
                                            model = channel.logoUrl,
                                            contentDescription = channel.name,
                                            contentScale = ContentScale.Fit,
                                            onSuccess = { logoLoaded = true },
                                            onError = { logoLoaded = false },
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .padding(3.dp)
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.width(10.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = channel.name,
                                    color = Color.White,
                                    fontSize = 13.sp,
                                    fontWeight = if (isHighlighted || isCurrent) FontWeight.Bold else FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(1.dp))
                                Text(
                                    text = if (isCurrent) "● Şu An Yayında • $programLine" else programLine,
                                    color = if (isCurrent) Color(0xFF6EE7B7) else Color.White.copy(alpha = 0.65f),
                                    fontSize = 10.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            if (isHighlighted && !isCurrent) {
                                Spacer(modifier = Modifier.width(6.dp))
                                Surface(
                                    color = liveThemeAccent,
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        text = "OK",
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            } else if (isCurrent) {
                                Spacer(modifier = Modifier.width(6.dp))
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF10B981))
                                )
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
            Text(
                text = "▲▼ Gezin  •  OK Geçiş Yap  •  Geri Kapat",
                color = Color.White.copy(alpha = 0.56f),
                fontSize = 10.sp,
                textAlign = TextAlign.Center,
                maxLines = 1,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 7.dp, horizontal = 10.dp)
            )
        }
    }
}

@Composable
private fun PausedContentSideCard(
    info: PlayerPausedContentInfo,
    isTv: Boolean,
    isCompactHorizontal: Boolean,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = Color(0xFF0B1022).copy(alpha = 0.42f),
        border = BorderStroke(0.85.dp, Color.White.copy(alpha = 0.10f))
    ) {
        Box {
            if (info.posterUrl.isNotBlank()) {
                coil.compose.AsyncImage(
                    model = info.posterUrl,
                    contentDescription = null,
                    contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                    modifier = Modifier
                        .matchParentSize()
                        .alpha(0.12f)
                )
            }
            Column(
                modifier = Modifier.padding(if (isTv) 13.dp else 10.dp),
                verticalArrangement = Arrangement.spacedBy(if (isTv) 6.dp else 4.dp)
            ) {
                // Top row: Poster thumbnail + Type/Genre badges + Title / Episode / Metadata
                Row(
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (info.posterUrl.isNotBlank()) {
                        AsyncImage(
                            model = info.posterUrl,
                            contentDescription = info.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .width(if (isTv) 62.dp else 48.dp)
                                .height(if (isTv) 90.dp else 68.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color.White.copy(alpha = 0.08f))
                        )
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        // 1. Satır: [★ 8.2] + [DİZİ / FİLM] + [Türler]
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            if (info.rating.isNotBlank()) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Star,
                                        contentDescription = null,
                                        tint = Color(0xFFFBBF24),
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Text(
                                        text = info.rating,
                                        color = Color(0xFFFBBF24),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)
                            ) {
                                Text(
                                    text = if (info.isSeries) "DİZİ" else "FİLM",
                                    color = Color.White,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.4.sp,
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }

                            if (info.genresLabel.isNotBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = Color.White.copy(alpha = 0.10f),
                                    border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.16f)),
                                    modifier = Modifier.weight(1f, fill = false)
                                ) {
                                    Text(
                                        text = info.genresLabel,
                                        color = Color.White.copy(alpha = 0.86f),
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }

                        // 2. Satır: Başlık + Yıl (ve filmler için süre)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = info.title,
                                color = Color.White,
                                fontSize = if (isTv) 15.sp else 13.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )

                            val showYear = info.year.isNotBlank() && !info.title.contains(info.year)
                            val rightPart = buildString {
                                if (showYear) append(info.year)
                                if (!info.isSeries && info.duration.isNotBlank()) {
                                    if (isNotEmpty()) append(" • ")
                                    append(info.duration)
                                }
                            }
                            if (rightPart.isNotBlank()) {
                                Text(
                                    text = rightPart,
                                    color = Color.White.copy(alpha = 0.72f),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }

                        // 3. Satır (Diziler): Sx By • bölüm adı • süre • bölüm puanı
                        val resolvedEpCode = info.episodeCode.trim()
                        val resolvedEpTitle = info.episodeTitle.trim().ifBlank {
                            if (resolvedEpCode.isBlank()) info.episodeLabel.trim() else ""
                        }
                        val hasSeriesRowContent = info.isSeries && (
                            resolvedEpCode.isNotBlank() ||
                                resolvedEpTitle.isNotBlank() ||
                                info.duration.isNotBlank() ||
                                info.episodeRating.isNotBlank()
                            )
                        if (hasSeriesRowContent) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                var hasPrecedingToken = false
                                if (resolvedEpCode.isNotBlank()) {
                                    Text(
                                        text = resolvedEpCode,
                                        color = Color(0xFF93C5FD),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                    hasPrecedingToken = true
                                }
                                if (resolvedEpTitle.isNotBlank()) {
                                    if (hasPrecedingToken) {
                                        Text(
                                            text = "•",
                                            color = Color.White.copy(alpha = 0.5f),
                                            fontSize = 11.sp,
                                            softWrap = false
                                        )
                                    }
                                    Text(
                                        text = resolvedEpTitle,
                                        color = Color(0xFF93C5FD),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    hasPrecedingToken = true
                                }
                                if (info.duration.isNotBlank()) {
                                    if (hasPrecedingToken) {
                                        Text(
                                            text = "•",
                                            color = Color.White.copy(alpha = 0.5f),
                                            fontSize = 11.sp,
                                            softWrap = false
                                        )
                                    }
                                    Text(
                                        text = info.duration,
                                        color = Color.White.copy(alpha = 0.72f),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                    hasPrecedingToken = true
                                }
                                if (info.episodeRating.isNotBlank()) {
                                    if (hasPrecedingToken) {
                                        Text(
                                            text = "•",
                                            color = Color.White.copy(alpha = 0.5f),
                                            fontSize = 11.sp,
                                            softWrap = false
                                        )
                                    }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Star,
                                            contentDescription = null,
                                            tint = Color(0xFFFBBF24),
                                            modifier = Modifier.size(11.dp)
                                        )
                                        Text(
                                            text = info.episodeRating,
                                            color = Color(0xFFFBBF24),
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (info.description.isNotBlank()) {
                    Text(
                        text = info.description,
                        color = Color.White.copy(alpha = 0.86f),
                        fontSize = if (isTv) 12.sp else 11.sp,
                        lineHeight = if (isTv) 17.sp else 14.5.sp,
                        maxLines = when {
                            isTv -> 11
                            isCompactHorizontal -> 7
                            else -> 5
                        },
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                }
            }
        }
    }
}

private fun formatBirthdayTr(birthday: String?): String {
    if (birthday.isNullOrBlank()) return ""
    val trimmed = birthday.trim()
    val parts = trimmed.split("-")
    return if (parts.size >= 3 && parts[0].length == 4) {
        "${parts[2].padStart(2, '0')}.${parts[1].padStart(2, '0')}.${parts[0]}"
    } else {
        trimmed
    }
}

private fun calculateAgeFromBirthday(birthday: String?): String {
    if (birthday.isNullOrBlank()) return ""
    return runCatching {
        val parts = birthday.trim().split("-")
        if (parts.size >= 3) {
            val birthYear = parts[0].toInt()
            val birthMonth = parts[1].toInt()
            val birthDay = parts[2].toInt()
            val today = java.util.Calendar.getInstance()
            var age = today.get(java.util.Calendar.YEAR) - birthYear
            val currentMonth = today.get(java.util.Calendar.MONTH) + 1
            val currentDay = today.get(java.util.Calendar.DAY_OF_MONTH)
            if (currentMonth < birthMonth || (currentMonth == birthMonth && currentDay < birthDay)) {
                age--
            }
            if (age in 0..120) "$age yaş" else ""
        } else ""
    }.getOrDefault("")
}

@Composable
private fun XRayCastPanel(
    isOpen: Boolean,
    isTv: Boolean,
    isLandscape: Boolean,
    onClose: () -> Unit,
    castList: List<com.example.falcontv.data.tmdb.TmdbCastMember>,
    isLoading: Boolean,
    expandedActorId: Int,
    onActorClick: (Int) -> Unit,
    expandedActorDetail: com.example.falcontv.data.tmdb.TmdbPersonDetailResponse?,
    isActorDetailLoading: Boolean,
    dimProgress: Float = 0f,
    focusReturnActorId: Int = -1,
    focusReturnNonce: Int = 0,
    onRegisterActorBounds: (Int, Rect) -> Unit = { _, _ -> },
    onActorSelect: ((com.example.falcontv.data.tmdb.TmdbCastMember) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    if (!isOpen) return

    val latestOnClose by rememberUpdatedState(onClose)
    val xrayListState = rememberLazyListState()
    val itemFocusRequesters = remember(castList) {
        castList.associate { it.id to FocusRequester() }
    }
    val closeButtonFocusRequester = remember { FocusRequester() }
    var didRequestInitialFocus by remember(isOpen) { mutableStateOf(false) }

    LaunchedEffect(isOpen, isLoading, castList) {
        if (!isOpen) return@LaunchedEffect
        if (!isLoading && castList.isNotEmpty() && !didRequestInitialFocus) {
            didRequestInitialFocus = true
            delay(80L)
            val targetId = if (expandedActorId > 0) expandedActorId else castList.first().id
            itemFocusRequesters[targetId]?.safeRequestFocus()
        } else if (isLoading || castList.isEmpty()) {
            delay(80L)
            closeButtonFocusRequester.safeRequestFocus()
        }
    }

    LaunchedEffect(focusReturnNonce) {
        if (isTv && isOpen && focusReturnNonce > 0 && focusReturnActorId > 0) {
            val targetIdx = castList.indexOfFirst { it.id == focusReturnActorId }
            if (targetIdx >= 0) {
                delay(50L)
                itemFocusRequesters[focusReturnActorId]?.safeRequestFocus()
            }
        }
    }

    LaunchedEffect(expandedActorId, isActorDetailLoading, expandedActorDetail?.id) {
        if (expandedActorId > 0) {
            val expandedIndex = castList.indexOfFirst { it.id == expandedActorId }
            if (expandedIndex >= 0) {
                xrayListState.animateScrollToItem(index = expandedIndex, scrollOffset = 0)
                itemFocusRequesters[expandedActorId]?.safeRequestFocus()
            }
        }
    }

    val panelWidthModifier = if (isTv || isLandscape) {
        Modifier
            .widthIn(min = 340.dp, max = 420.dp)
            .width(if (isTv) 396.dp else 368.dp)
    } else {
        Modifier
            .fillMaxWidth(0.86f)
            .widthIn(max = 380.dp)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer { alpha = (1f - dimProgress * 0.92f).coerceIn(0.08f, 1f) }
            .background(
                Brush.horizontalGradient(
                    colorStops = arrayOf(
                        0.0f to Color.Black.copy(alpha = 0.88f),
                        0.45f to Color.Black.copy(alpha = 0.72f),
                        0.72f to Color.Black.copy(alpha = 0.30f),
                        1.0f to Color.Transparent
                    )
                )
            )
            .pointerInput(Unit) {
                detectTapGestures(onTap = { latestOnClose() })
            }
    ) {
        Surface(
            modifier = Modifier
                .fillMaxHeight()
                .then(panelWidthModifier)
                .align(Alignment.CenterStart)
                .pointerInput(Unit) {
                    detectTapGestures(onTap = {})
                },
            color = Color.Transparent,
            shape = androidx.compose.ui.graphics.RectangleShape
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .tvSafeOverscanPadding(isTv = isTv, horizontal = 12.dp, vertical = 8.dp)
                    .padding(horizontal = 14.dp, vertical = 12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Person,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "Oyuncular (X-Ray)",
                            color = Color.White,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier
                            .size(34.dp)
                            .focusRequester(closeButtonFocusRequester)
                            .tvFocusHighlight(shape = CircleShape, scaleOnFocus = 1.08f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Kapat",
                            tint = Color.White.copy(alpha = 0.78f)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                if (isLoading) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                } else if (castList.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Oyuncu bilgisi bulunamadı.",
                            color = Color.White.copy(alpha = 0.6f),
                            fontSize = 14.sp
                        )
                    }
                } else {
                    LazyColumn(
                        state = xrayListState,
                        contentPadding = PaddingValues(top = 4.dp, bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        itemsIndexed(
                            items = castList,
                            key = { _, actor -> actor.id }
                        ) { _, actor ->
                            val isExpanded = expandedActorId == actor.id
                            val itemFocusRequester = itemFocusRequesters[actor.id] ?: remember { FocusRequester() }

                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (isExpanded) Color(0xEB1B1829) else Color.White.copy(alpha = 0.10f),
                                border = BorderStroke(
                                    width = if (isExpanded) 1.5.dp else 1.dp,
                                    color = if (isExpanded) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.14f)
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .onGloballyPositioned { coords ->
                                        onRegisterActorBounds(actor.id, coords.boundsInRoot())
                                    }
                                    .focusRequester(itemFocusRequester)
                                    .tvFocusHighlight(
                                        shape = RoundedCornerShape(12.dp),
                                        scaleOnFocus = 1.02f
                                    )
                                    .clickable(enabled = dimProgress <= 0.05f) {
                                        if (onActorSelect != null) {
                                            onActorSelect(actor)
                                        } else {
                                            onActorClick(actor.id)
                                        }
                                    }
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        if (actor.fullProfileUrl.isNotBlank()) {
                                            AsyncImage(
                                                model = actor.fullProfileUrl,
                                                contentDescription = actor.name,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier
                                                    .size(48.dp)
                                                    .clip(CircleShape)
                                            )
                                        } else {
                                            Box(
                                                modifier = Modifier
                                                    .size(48.dp)
                                                    .clip(CircleShape)
                                                    .background(Color.White.copy(alpha = 0.15f)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Person,
                                                    contentDescription = null,
                                                    tint = Color.White.copy(alpha = 0.6f)
                                                )
                                            }
                                        }

                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            Text(
                                                text = actor.name,
                                                color = Color.White,
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            val charName = actor.character?.trim()
                                            Text(
                                                text = if (!charName.isNullOrBlank()) charName else "Oyuncu",
                                                color = Color.White.copy(alpha = 0.72f),
                                                fontSize = 12.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }

                                    if (isExpanded) {
                                        Spacer(modifier = Modifier.height(10.dp))
                                        HorizontalDivider(color = Color.White.copy(alpha = 0.14f))
                                        Spacer(modifier = Modifier.height(10.dp))

                                        if (isActorDetailLoading) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(vertical = 12.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                CircularProgressIndicator(
                                                    color = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(24.dp)
                                                )
                                            }
                                        } else if (expandedActorDetail != null && expandedActorDetail.id == actor.id) {
                                            val birthday = expandedActorDetail.birthday
                                            val formattedBirth = formatBirthdayTr(birthday)
                                            val ageStr = calculateAgeFromBirthday(birthday)
                                            val birthSummary = buildString {
                                                if (formattedBirth.isNotBlank()) {
                                                    append(formattedBirth)
                                                    if (ageStr.isNotBlank()) append(" ($ageStr)")
                                                }
                                            }
                                            val placeOfBirth = expandedActorDetail.placeOfBirth?.trim().orEmpty()

                                            if (birthSummary.isNotBlank() || placeOfBirth.isNotBlank()) {
                                                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                                    if (birthSummary.isNotBlank()) {
                                                        Row(
                                                            modifier = Modifier.fillMaxWidth(),
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                        ) {
                                                            Text(
                                                                text = "Doğum:",
                                                                color = Color.White.copy(alpha = 0.60f),
                                                                fontSize = 11.5.sp,
                                                                fontWeight = FontWeight.SemiBold,
                                                                maxLines = 1
                                                            )
                                                            Text(
                                                                text = birthSummary,
                                                                color = Color.White.copy(alpha = 0.92f),
                                                                fontSize = 11.5.sp,
                                                                fontWeight = FontWeight.Medium,
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis,
                                                                modifier = Modifier.weight(1f)
                                                            )
                                                        }
                                                    }
                                                    if (placeOfBirth.isNotBlank()) {
                                                        Row(
                                                            modifier = Modifier.fillMaxWidth(),
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                        ) {
                                                            Text(
                                                                text = "Yer:",
                                                                color = Color.White.copy(alpha = 0.60f),
                                                                fontSize = 11.5.sp,
                                                                fontWeight = FontWeight.SemiBold,
                                                                maxLines = 1
                                                            )
                                                            Text(
                                                                text = placeOfBirth,
                                                                color = Color.White.copy(alpha = 0.88f),
                                                                fontSize = 11.5.sp,
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis,
                                                                modifier = Modifier.weight(1f)
                                                            )
                                                        }
                                                    }
                                                }
                                                Spacer(modifier = Modifier.height(8.dp))
                                            }

                                            val top3Credits = remember(expandedActorDetail) {
                                                expandedActorDetail.combinedCredits?.cast.orEmpty()
                                                    .filter { !it.displayTitle.isNullOrBlank() }
                                                    .sortedByDescending { it.popularity ?: 0.0 }
                                                    .distinctBy { it.displayTitle }
                                                    .take(3)
                                            }

                                            if (top3Credits.isNotEmpty()) {
                                                Text(
                                                    text = "Diğer Yapımlar:",
                                                    color = MaterialTheme.colorScheme.primary,
                                                    fontSize = 11.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1
                                                )
                                                Spacer(modifier = Modifier.height(3.dp))
                                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                    top3Credits.forEach { credit ->
                                                        val yearStr = credit.releaseYear.ifBlank { "" }
                                                        Text(
                                                            text = "• ${credit.displayTitle}${if (yearStr.isNotBlank()) " ($yearStr)" else ""}",
                                                            color = Color.White.copy(alpha = 0.90f),
                                                            fontSize = 11.5.sp,
                                                            lineHeight = 15.sp,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AutoNextEpisodeCard(
    nextEpisode: Episode?,
    countdownSeconds: Int,
    watchNowFocusRequester: FocusRequester,
    onFocusStateChanged: (Boolean) -> Unit,
    onWatchNow: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    val nextTitle = remember(nextEpisode) {
        PlayerPlaybackHelper.formatNextEpisodeCardTitle(nextEpisode)
    }
    val thumbUrl = nextEpisode?.thumbnailUrl?.trim().orEmpty()
    val safeSeconds = countdownSeconds.coerceIn(0, 10)
    val animatedProgress by animateFloatAsState(
        targetValue = ((10 - safeSeconds) / 10f).coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 450, easing = LinearEasing),
        label = "autoNextCountdownProgress"
    )
    var isWatchFocused by remember { mutableStateOf(false) }
    var isCancelFocused by remember { mutableStateOf(false) }

    LaunchedEffect(isWatchFocused, isCancelFocused) {
        onFocusStateChanged(isWatchFocused || isCancelFocused)
    }

    val primaryColor = MaterialTheme.colorScheme.primary

    Surface(
        color = Color(0xEB0A0D16),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.2.dp, primaryColor.copy(alpha = 0.62f)),
        shadowElevation = 14.dp,
        modifier = modifier.widthIn(min = 286.dp, max = 356.dp)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (thumbUrl.isNotBlank()) {
                    Box(
                        modifier = Modifier
                            .width(84.dp)
                            .height(50.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color.White.copy(alpha = 0.08f))
                    ) {
                        AsyncImage(
                            model = thumbUrl,
                            contentDescription = nextTitle,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black.copy(alpha = 0.25f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.PlayArrow,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = nextTitle,
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Sonraki Bölüm $safeSeconds sn içinde başlıyor",
                        color = Color.White.copy(alpha = 0.78f),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            LinearProgressIndicator(
                progress = { animatedProgress },
                color = primaryColor,
                trackColor = Color.White.copy(alpha = 0.18f),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(CircleShape)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = primaryColor,
                    modifier = Modifier
                        .weight(1f)
                        .focusRequester(watchNowFocusRequester)
                        .onFocusChanged { isWatchFocused = it.isFocused }
                        .tvFocusHighlight(
                            shape = RoundedCornerShape(12.dp),
                            borderWidth = 2.5.dp,
                            scaleOnFocus = 1.04f
                        )
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = onWatchNow
                        )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Hemen İzle",
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color.White.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.24f)),
                    modifier = Modifier
                        .onFocusChanged { isCancelFocused = it.isFocused }
                        .tvFocusHighlight(
                            shape = RoundedCornerShape(12.dp),
                            borderWidth = 2.dp,
                            scaleOnFocus = 1.04f
                        )
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = onCancel
                        )
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "İptal",
                            color = Color.White.copy(alpha = 0.92f),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SeriesEpisodeSwitcherDrawer(
    isOpen: Boolean,
    episodes: List<Episode>,
    currentEpisodeUrl: String,
    seriesTitle: String,
    isTv: Boolean,
    isLandscape: Boolean,
    isSwitching: Boolean,
    onSelectEpisode: (Episode) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val episodesBySeason = remember(episodes) {
        PlayerPlaybackHelper.groupEpisodesBySeason(episodes)
    }
    val seasonNumbers = remember(episodesBySeason) {
        episodesBySeason.keys.toList()
    }
    val activeEpisodeKey = remember(currentEpisodeUrl) {
        WatchProgressHelper.normalizeEpisodeKey(currentEpisodeUrl)
    }
    val activeSeason = remember(episodesBySeason, currentEpisodeUrl) {
        PlayerPlaybackHelper.findSeasonForEpisode(episodesBySeason, currentEpisodeUrl)
    }

    var selectedSeason by remember(episodesBySeason) { mutableIntStateOf(activeSeason) }
    val seasonRowState = rememberLazyListState()
    val episodeListState = rememberLazyListState()
    val initialItemFocusRequester = remember { FocusRequester() }

    val selectedSeasonEpisodes = remember(episodesBySeason, selectedSeason) {
        episodesBySeason[selectedSeason].orEmpty()
    }
    val activeIndexInSelectedSeason = remember(selectedSeasonEpisodes, activeEpisodeKey) {
        if (activeEpisodeKey.isBlank()) {
            -1
        } else {
            selectedSeasonEpisodes.indexOfFirst {
                WatchProgressHelper.normalizeEpisodeKey(it.url) == activeEpisodeKey
            }
        }
    }

    // Sync selected season & scroll to currently playing episode whenever drawer opens
    LaunchedEffect(isOpen, activeSeason) {
        if (isOpen) {
            selectedSeason = activeSeason
            val seasonIdx = seasonNumbers.indexOf(activeSeason)
            if (seasonIdx >= 0) {
                runCatching { seasonRowState.scrollToItem(seasonIdx) }
            }
        }
    }

    LaunchedEffect(isOpen, selectedSeason, activeIndexInSelectedSeason) {
        if (!isOpen) return@LaunchedEffect
        val targetIndex = if (activeIndexInSelectedSeason >= 0) activeIndexInSelectedSeason else 0
        if (selectedSeasonEpisodes.isNotEmpty()) {
            runCatching {
                episodeListState.scrollToItem((targetIndex - 1).coerceAtLeast(0))
            }
        }
        delay(100L)
        initialItemFocusRequester.safeRequestFocus()
    }

    val useRightSideDrawer = isTv || isLandscape
    val primaryColor = MaterialTheme.colorScheme.primary

    AnimatedVisibility(
        visible = isOpen,
        enter = fadeIn(animationSpec = tween(180)),
        exit = fadeOut(animationSpec = tween(180)),
        modifier = modifier.fillMaxSize()
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.36f))
                .onPreviewKeyEvent { keyEvent ->
                    if (keyEvent.type == KeyEventType.KeyDown &&
                        (keyEvent.key == Key.Back || keyEvent.key == Key.Escape)
                    ) {
                        onClose()
                        true
                    } else {
                        false
                    }
                }
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onClose
                )
        ) {
            AnimatedVisibility(
                visible = isOpen,
                enter = if (useRightSideDrawer) {
                    slideInHorizontally(animationSpec = tween(240), initialOffsetX = { it })
                } else {
                    slideInVertically(animationSpec = tween(240), initialOffsetY = { it })
                },
                exit = if (useRightSideDrawer) {
                    slideOutHorizontally(animationSpec = tween(200), targetOffsetX = { it })
                } else {
                    slideOutVertically(animationSpec = tween(200), targetOffsetY = { it })
                },
                modifier = if (useRightSideDrawer) {
                    Modifier
                        .align(Alignment.CenterEnd)
                        .fillMaxHeight()
                        .width(if (isTv) 400.dp else 350.dp)
                } else {
                    Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .fillMaxHeight(0.64f)
                }
            ) {
                val drawerShape = if (useRightSideDrawer) {
                    RoundedCornerShape(topStart = 20.dp, bottomStart = 20.dp)
                } else {
                    RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
                }

                Surface(
                    shape = drawerShape,
                    color = Color(0xE6090C14),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                    modifier = Modifier
                        .fillMaxSize()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {}
                        )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .then(
                                if (useRightSideDrawer) {
                                    Modifier
                                        .statusBarsPadding()
                                        .navigationBarsPadding()
                                        .tvSafeOverscanPadding(isTv = isTv, horizontal = 14.dp, vertical = 10.dp)
                                } else {
                                    Modifier.navigationBarsPadding()
                                }
                            )
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                    ) {
                        // Drawer Header
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.List,
                                    contentDescription = null,
                                    tint = primaryColor,
                                    modifier = Modifier.size(22.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Bölümler",
                                        color = Color.White,
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1
                                    )
                                    if (seriesTitle.isNotBlank()) {
                                        Text(
                                            text = seriesTitle,
                                            color = Color.White.copy(alpha = 0.65f),
                                            fontSize = 12.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .tvFocusHighlight(shape = CircleShape, scaleFactor = 1.08f)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.10f))
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                        onClick = onClose
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Kapat",
                                    tint = Color.White.copy(alpha = 0.85f),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        // Season Selector Row
                        if (seasonNumbers.isNotEmpty()) {
                            LazyRow(
                                state = seasonRowState,
                                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                items(
                                    items = seasonNumbers,
                                    key = { season -> "drawer_season_$season" }
                                ) { season ->
                                    val isSelectedSeason = season == selectedSeason
                                    val seasonCount = episodesBySeason[season]?.size ?: 0
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (isSelectedSeason) {
                                            primaryColor
                                        } else {
                                            Color.White.copy(alpha = 0.10f)
                                        },
                                        border = BorderStroke(
                                            width = 1.dp,
                                            color = if (isSelectedSeason) {
                                                Color.White.copy(alpha = 0.65f)
                                            } else {
                                                Color.White.copy(alpha = 0.16f)
                                            }
                                        ),
                                        modifier = Modifier
                                            .tvFocusHighlight(
                                                shape = RoundedCornerShape(14.dp),
                                                scaleFactor = 1.05f
                                            )
                                            .clip(RoundedCornerShape(14.dp))
                                            .clickable(
                                                interactionSource = remember { MutableInteractionSource() },
                                                indication = null
                                            ) {
                                                selectedSeason = season
                                            }
                                    ) {
                                        Text(
                                            text = if (seasonNumbers.size == 1) {
                                                "$season. Sezon ($seasonCount)"
                                            } else {
                                                "$season. Sezon"
                                            },
                                            color = Color.White,
                                            fontSize = 12.sp,
                                            fontWeight = if (isSelectedSeason) FontWeight.Bold else FontWeight.Medium,
                                            maxLines = 1,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                        }

                        HorizontalDivider(color = Color.White.copy(alpha = 0.12f))
                        Spacer(modifier = Modifier.height(10.dp))

                        // Episode List for Selected Season
                        LazyColumn(
                            state = episodeListState,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 6.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                        ) {
                            itemsIndexed(
                                items = selectedSeasonEpisodes,
                                key = { idx, ep -> "drawer_ep_${selectedSeason}_${idx}_${ep.url}" }
                            ) { index, episode ->
                                val isCurrent = index == activeIndexInSelectedSeason
                                val focusTargetIndex = if (activeIndexInSelectedSeason >= 0) activeIndexInSelectedSeason else 0
                                val isInitialFocusTarget = index == focusTargetIndex
                                val (episodeNumberLabel, episodeDisplayTitle) = remember(episode, index) {
                                    PlayerPlaybackHelper.formatEpisodeDisplayInfo(episode, index)
                                }
                                val epThumb = episode.thumbnailUrl.trim()

                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (isCurrent) {
                                        primaryColor.copy(alpha = 0.22f)
                                    } else {
                                        Color.White.copy(alpha = 0.06f)
                                    },
                                    border = BorderStroke(
                                        width = if (isCurrent) 1.5.dp else 1.dp,
                                        color = if (isCurrent) {
                                            primaryColor.copy(alpha = 0.90f)
                                        } else {
                                            Color.White.copy(alpha = 0.10f)
                                        }
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .then(
                                            if (isInitialFocusTarget) {
                                                Modifier.focusRequester(initialItemFocusRequester)
                                            } else {
                                                Modifier
                                            }
                                        )
                                        .tvFocusHighlight(
                                            shape = RoundedCornerShape(12.dp),
                                            strokeWidth = 2.dp,
                                            scaleFactor = 1.01f,
                                            focusedBackgroundColor = Color.White.copy(alpha = 0.14f)
                                        )
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable(
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = null,
                                            enabled = !isSwitching
                                        ) {
                                            onSelectEpisode(episode)
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        // Thumbnail or stylized episode number box
                                        Box(
                                            modifier = Modifier
                                                .width(if (epThumb.isNotBlank()) 96.dp else 56.dp)
                                                .height(56.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(
                                                    if (isCurrent) {
                                                        primaryColor.copy(alpha = 0.30f)
                                                    } else {
                                                        Color.White.copy(alpha = 0.09f)
                                                    }
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (epThumb.isNotBlank()) {
                                                AsyncImage(
                                                    model = epThumb,
                                                    contentDescription = episodeDisplayTitle,
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier.fillMaxSize()
                                                )
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxSize()
                                                        .background(
                                                            Color.Black.copy(alpha = if (isCurrent) 0.42f else 0.18f)
                                                        ),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    if (isCurrent) {
                                                        Icon(
                                                            imageVector = Icons.Default.PlayArrow,
                                                            contentDescription = "İzleniyor",
                                                            tint = Color.White,
                                                            modifier = Modifier.size(24.dp)
                                                        )
                                                    }
                                                }
                                            } else {
                                                Column(
                                                    horizontalAlignment = Alignment.CenterHorizontally,
                                                    verticalArrangement = Arrangement.Center
                                                ) {
                                                    if (isCurrent) {
                                                        Icon(
                                                            imageVector = Icons.Default.PlayArrow,
                                                            contentDescription = "İzleniyor",
                                                            tint = primaryColor,
                                                            modifier = Modifier.size(20.dp)
                                                        )
                                                    } else {
                                                        Text(
                                                            text = "B${index + 1}",
                                                            color = Color.White.copy(alpha = 0.85f),
                                                            fontSize = 14.sp,
                                                            fontWeight = FontWeight.Bold
                                                        )
                                                    }
                                                }
                                            }
                                        }

                                        // Episode Metadata
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Text(
                                                    text = episodeNumberLabel,
                                                    color = if (isCurrent) primaryColor else Color.White.copy(alpha = 0.72f),
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1
                                                )
                                                if (isCurrent) {
                                                    Surface(
                                                        shape = RoundedCornerShape(6.dp),
                                                        color = primaryColor
                                                    ) {
                                                        Text(
                                                            text = "İzleniyor",
                                                            color = Color.White,
                                                            fontSize = 9.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                        )
                                                    }
                                                }
                                            }

                                            Text(
                                                text = episodeDisplayTitle,
                                                color = Color.White,
                                                fontSize = 13.sp,
                                                fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )

                                            val durationMeta = episode.duration.trim()
                                            if (durationMeta.isNotBlank() && durationMeta != "2s 42dk") {
                                                Text(
                                                    text = durationMeta,
                                                    color = Color.White.copy(alpha = 0.54f),
                                                    fontSize = 11.sp,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}




