package com.example.falcontv.ui.player

import android.app.Activity
import android.content.pm.ActivityInfo
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.util.Log
import android.view.LayoutInflater
import android.widget.FrameLayout
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.HighQuality
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.C
import androidx.media3.common.Format
import androidx.media3.common.MediaItem as ExoMediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.common.VideoSize
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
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
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector
import androidx.media3.extractor.Extractor
import androidx.media3.extractor.ExtractorsFactory
import androidx.media3.extractor.text.DefaultSubtitleParserFactory
import androidx.media3.extractor.text.SubtitleExtractor
import androidx.media3.ui.CaptionStyleCompat
import androidx.media3.ui.PlayerView
import androidx.media3.ui.SubtitleView
import com.example.falcontv.R
import com.example.falcontv.data.model.MediaItem
import com.example.falcontv.data.model.StreamSourceOption
import kotlinx.coroutines.delay
import okhttp3.OkHttpClient
import java.util.Locale
import java.util.concurrent.TimeUnit

/**
 * Shared OkHttp connection pool for ExoPlayer playback so DNS, TCP, and TLS sessions
 * are reused across streams and subtitle fetches never stall initial playback.
 */
private object PlayerNetworkPool {
    val mediaClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()
    }

    val subtitleClient: OkHttpClient by lazy {
        mediaClient.newBuilder()
            .connectTimeout(3, TimeUnit.SECONDS)
            .readTimeout(4, TimeUnit.SECONDS)
            .build()
    }
}

private enum class PlayerSettingsModal {
    NONE, SOURCE, AUDIO_LANGUAGE, SUBTITLE, QUALITY, SPEED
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
    val isSelected: Boolean
)

private data class VideoQualityUi(
    val group: Tracks.Group,
    val trackIndex: Int,
    val label: String,
    val height: Int,
    val bitrate: Int,
    val isSelected: Boolean
)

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
            path.endsWith(".gif") ||
            path.endsWith(".webp") ||
            path.endsWith(".bmp") ||
            path.endsWith(".woff") ||
            path.endsWith(".woff2") ||
            path.endsWith(".ico")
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

    override fun addTransferListener(transferListener: TransferListener) {
        upstream.addTransferListener(transferListener)
    }

    override fun open(dataSpec: DataSpec): Long {
        fallbackBytes = null
        fallbackOffset = 0
        openedUri = dataSpec.uri
        return try {
            upstream.open(dataSpec)
        } catch (e: Exception) {
            Log.w("FalconTV", "External subtitle failed to load, ignoring: ${dataSpec.uri} (${e.message})")
            val emptyPayload = "WEBVTT\n\n".toByteArray(Charsets.UTF_8)
            fallbackBytes = emptyPayload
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
            upstream.read(buffer, offset, length)
        } catch (_: Exception) {
            C.RESULT_END_OF_INPUT
        }
    }

    override fun getUri(): Uri? = upstream.uri ?: openedUri

    override fun getResponseHeaders(): Map<String, List<String>> = upstream.responseHeaders

    override fun close() {
        fallbackBytes = null
        fallbackOffset = 0
        try {
            upstream.close()
        } catch (_: Exception) {
        }
    }
}

@androidx.annotation.OptIn(UnstableApi::class)
@Composable
fun VideoPlayerScreen(
    mediaItem: MediaItem,
    resolvedStreamUrl: String,
    isSwitchingSource: Boolean = false,
    onSwitchSource: (StreamSourceOption, Long) -> Unit = { _, _ -> },
    onProgressUpdate: (positionMs: Long, durationMs: Long) -> Unit = { _, _ -> },
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val lifecycleOwner = LocalLifecycleOwner.current
    val latestOnProgressUpdate by rememberUpdatedState(onProgressUpdate)

    var isBuffering by remember { mutableStateOf(true) }
    var isPlaying by remember { mutableStateOf(true) }
    var hasReachedReady by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var retryTrigger by remember { mutableIntStateOf(0) }
    var isLandscape by remember { mutableStateOf(false) }

    var currentPositionMs by remember { mutableLongStateOf(mediaItem.startPositionMs) }
    var totalDurationMs by remember { mutableLongStateOf(0L) }
    var areControlsVisible by remember { mutableStateOf(true) }
    var activeModal by remember { mutableStateOf(PlayerSettingsModal.NONE) }

    var audioTracks by remember { mutableStateOf<List<AudioTrackUi>>(emptyList()) }
    var subtitleTracks by remember { mutableStateOf<List<SubtitleTrackUi>>(emptyList()) }
    var videoQualities by remember { mutableStateOf<List<VideoQualityUi>>(emptyList()) }
    var isAutoQuality by remember { mutableStateOf(true) }
    var areSubtitlesOff by remember { mutableStateOf(false) }
    var playbackSpeed by remember { mutableFloatStateOf(1.0f) }

    // Restore default orientation when leaving the player
    DisposableEffect(Unit) {
        onDispose {
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }

    val exoPlayer = remember(resolvedStreamUrl, mediaItem.subtitles, mediaItem.audioTrackHints, retryTrigger) {
        Log.d(
            "FalconTV",
            "VideoPlayer starting stream: $resolvedStreamUrl (subs=${mediaItem.subtitles.size}, sources=${mediaItem.sourceOptions.size}, audioHints=${mediaItem.audioTrackHints})"
        )
        val ua = mediaItem.userAgent
            ?: mediaItem.headers["User-Agent"]
            ?: "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/130.0.0.0 Safari/537.36"

        val reqHeaders = mutableMapOf<String, String>()
        mediaItem.referer?.let { reqHeaders["Referer"] = it }
        mediaItem.origin?.let { reqHeaders["Origin"] = it }
        mediaItem.headers.forEach { (k, v) ->
            if (k.lowercase() != "user-agent") {
                reqHeaders[k] = v
            }
        }

        val httpDataSourceFactory = OkHttpDataSource.Factory(PlayerNetworkPool.mediaClient).apply {
            setUserAgent(ua)
            if (reqHeaders.isNotEmpty()) {
                setDefaultRequestProperties(reqHeaders)
            }
        }

        val subtitleHttpDataSourceFactory = OkHttpDataSource.Factory(PlayerNetworkPool.subtitleClient).apply {
            setUserAgent(ua)
            if (reqHeaders.isNotEmpty()) {
                setDefaultRequestProperties(reqHeaders)
            }
        }

        val dataSourceFactory = DataSource.Factory {
            TsSyncStrippingDataSource(httpDataSourceFactory.createDataSource())
        }

        val isHlsStream = resolvedStreamUrl.contains(".m3u8", ignoreCase = true) ||
            resolvedStreamUrl.contains("master.txt", ignoreCase = true) ||
            resolvedStreamUrl.contains("junior.txt", ignoreCase = true) ||
            resolvedStreamUrl.contains("/embed/sheila/", ignoreCase = true) ||
            resolvedStreamUrl.contains("/hls/", ignoreCase = true) ||
            resolvedStreamUrl.contains("/hls2/", ignoreCase = true) ||
            (resolvedStreamUrl.contains("vixolity", ignoreCase = true) &&
                resolvedStreamUrl.contains("/vs/", ignoreCase = true))

        val subtitleConfigs = mediaItem.subtitles.mapNotNull { sub ->
            try {
                val path = sub.url.lowercase().substringBefore('?').substringBefore('#')
                val mimeType = sub.mimeType ?: when {
                    path.endsWith(".srt") -> MimeTypes.APPLICATION_SUBRIP
                    else -> MimeTypes.TEXT_VTT
                }
                ExoMediaItem.SubtitleConfiguration.Builder(Uri.parse(sub.url))
                    .setMimeType(mimeType)
                    .setLanguage(sub.language)
                    .setLabel(sub.label)
                    .setSelectionFlags(if (sub.language.equals("tr", ignoreCase = true)) C.SELECTION_FLAG_DEFAULT else 0)
                    .build()
            } catch (_: Exception) {
                null
            }
        }

        val activeSourceLang = mediaItem.sourceOptions
            .firstOrNull { it.id == mediaItem.activeSourceId }
            ?.languageLabel

        // Build MediaSource:
        // - For HLS, use chunkless preparation so #EXT-X-MEDIA:TYPE=AUDIO renditions (Türkçe / Orijinal)
        //   prepare immediately from the master playlist without downloading a full video TS chunk first.
        // - Merge external VTT/SRT subtitles via Media3 1.5's SubtitleExtractor + GracefulSubtitleDataSource
        //   with tight 3s/4s timeouts so slow subtitle hosts never stall video startup.
        val mediaSource: MediaSource = if (isHlsStream) {
            val hlsItem = ExoMediaItem.Builder()
                .setUri(Uri.parse(resolvedStreamUrl))
                .setMimeType(MimeTypes.APPLICATION_M3U8)
                .build()
            val primaryHlsSource = HlsMediaSource.Factory(dataSourceFactory)
                .setAllowChunklessPreparation(true)
                .createMediaSource(hlsItem)

            if (subtitleConfigs.isEmpty()) {
                primaryHlsSource
            } else {
                val subtitleParserFactory = DefaultSubtitleParserFactory()
                val subtitleDataSourceFactory = DataSource.Factory {
                    GracefulSubtitleDataSource(subtitleHttpDataSourceFactory.createDataSource())
                }
                val sources = mutableListOf<MediaSource>(primaryHlsSource)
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
                if (sources.size > 1) MergingMediaSource(*sources.toTypedArray()) else primaryHlsSource
            }
        } else {
            val exoMediaItem = ExoMediaItem.Builder()
                .setUri(Uri.parse(resolvedStreamUrl))
                .apply {
                    if (subtitleConfigs.isNotEmpty()) setSubtitleConfigurations(subtitleConfigs)
                }
                .build()
            DefaultMediaSourceFactory(dataSourceFactory).createMediaSource(exoMediaItem)
        }

        val trackSelector = DefaultTrackSelector(context).apply {
            setParameters(
                buildUponParameters()
                    .setExceedAudioConstraintsIfNecessary(true)
                    .setExceedRendererCapabilitiesIfNecessary(true)
            )
        }
        val renderersFactory = DefaultRenderersFactory(context)
            .setEnableDecoderFallback(true)
        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(
                /* minBufferMs = */ 15_000,
                /* maxBufferMs = */ 50_000,
                /* bufferForPlaybackMs = */ 1_000,
                /* bufferForPlaybackAfterRebufferMs = */ 2_000
            )
            .build()

        ExoPlayer.Builder(context, renderersFactory)
            .setTrackSelector(trackSelector)
            .setLoadControl(loadControl)
            .build().apply {
            hasReachedReady = false
            if (mediaItem.startPositionMs > 0L) {
                setMediaSource(mediaSource, mediaItem.startPositionMs)
            } else {
                setMediaSource(mediaSource)
            }
            prepare()
            playWhenReady = true
            addListener(object : Player.Listener {
                override fun onPlaybackStateChanged(playbackState: Int) {
                    isBuffering = (playbackState == Player.STATE_BUFFERING)
                    if (playbackState == Player.STATE_READY) {
                        hasReachedReady = true
                        errorMessage = null
                        totalDurationMs = duration.coerceAtLeast(0L)
                    } else if (playbackState == Player.STATE_ENDED && hasReachedReady) {
                        val dur = duration.coerceAtLeast(0L)
                        if (dur > 0L) {
                            latestOnProgressUpdate(dur, dur)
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
                                    parsedSubs.add(
                                        SubtitleTrackUi(
                                            group = group,
                                            trackIndex = i,
                                            label = formatSubtitleTrackLabel(format, parsedSubs.size + 1),
                                            isSelected = group.isTrackSelected(i)
                                        )
                                    )
                                }
                            }
                            C.TRACK_TYPE_VIDEO -> {
                                for (i in 0 until group.length) {
                                    if (!group.isTrackSupported(i)) continue
                                    val format = group.getTrackFormat(i)
                                    if (format.height > 0) {
                                        val qualityLabel = if (format.bitrate > 0) {
                                            "${format.height}p (${String.format(Locale.US, "%.1f", format.bitrate / 1_000_000f)} Mbps)"
                                        } else {
                                            "${format.height}p"
                                        }
                                        parsedVideos.add(
                                            VideoQualityUi(
                                                group = group,
                                                trackIndex = i,
                                                label = qualityLabel,
                                                height = format.height,
                                                bitrate = format.bitrate,
                                                isSelected = group.isTrackSelected(i)
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    }

                    val parsedAudios = rawAudioEntries.mapIndexed { idx, (group, trackIndex, format) ->
                        AudioTrackUi(
                            group = group,
                            trackIndex = trackIndex,
                            label = formatAudioTrackLabel(
                                format = format,
                                trackIndex = idx,
                                totalTracks = rawAudioEntries.size,
                                audioTrackHints = mediaItem.audioTrackHints,
                                activeSourceLang = activeSourceLang
                            ),
                            isSelected = group.isTrackSelected(trackIndex)
                        )
                    }

                    audioTracks = parsedAudios
                    subtitleTracks = parsedSubs
                    videoQualities = parsedVideos.sortedWith(
                        compareByDescending<VideoQualityUi> { it.height }.thenByDescending { it.bitrate }
                    )
                    areSubtitlesOff = trackSelectionParameters.disabledTrackTypes.contains(C.TRACK_TYPE_TEXT) ||
                        parsedSubs.none { it.isSelected }

                    Log.d(
                        "FalconTV",
                        "Tracks updated: video=${parsedVideos.size} audio=${parsedAudios.size} (${parsedAudios.joinToString { it.label }}) subs=${parsedSubs.size}"
                    )
                }

                override fun onVideoSizeChanged(videoSize: VideoSize) {
                    Log.d("FalconTV", "Player video size: ${videoSize.width}x${videoSize.height}")
                }

                override fun onIsPlayingChanged(playing: Boolean) {
                    isPlaying = playing
                }

                override fun onPlayerError(error: PlaybackException) {
                    Log.e("FalconTV", "Player error: ${error.errorCodeName}", error)
                    errorMessage = "Oynatıcı Hatası: ${error.localizedMessage ?: "Yayın Oynatılamadı"}"
                    isBuffering = false
                }
            })
        }
    }

    // Ticker to update progress position & persist watch progress every 5s
    LaunchedEffect(exoPlayer) {
        var lastSavedAtMs = 0L
        while (true) {
            val pos = exoPlayer.currentPosition.coerceAtLeast(0L)
            val dur = exoPlayer.duration.coerceAtLeast(0L)
            currentPositionMs = pos
            totalDurationMs = dur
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

    // Also persist immediately whenever playback pauses
    LaunchedEffect(isPlaying) {
        if (!isPlaying && hasReachedReady) {
            val dur = exoPlayer.duration.coerceAtLeast(0L)
            val pos = exoPlayer.currentPosition.coerceAtLeast(0L)
            if (dur > 0L && pos >= 5_000L) {
                latestOnProgressUpdate(pos, dur)
            }
        }
    }

    // Auto hide controls after 4 seconds (paused while a settings modal is open)
    LaunchedEffect(areControlsVisible, isPlaying, activeModal) {
        if (areControlsVisible && isPlaying && activeModal == PlayerSettingsModal.NONE) {
            delay(4000)
            areControlsVisible = false
        }
    }

    DisposableEffect(exoPlayer) {
        val saveSnapshot = {
            if (hasReachedReady) {
                val dur = exoPlayer.duration.coerceAtLeast(0L)
                val pos = exoPlayer.currentPosition.coerceAtLeast(0L)
                if (dur > 0L && pos >= 5_000L) {
                    latestOnProgressUpdate(pos, dur)
                }
            }
        }
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> {
                    saveSnapshot()
                    exoPlayer.pause()
                }
                Lifecycle.Event.ON_RESUME -> exoPlayer.play()
                Lifecycle.Event.ON_DESTROY -> {
                    saveSnapshot()
                    exoPlayer.release()
                }
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)

        onDispose {
            saveSnapshot()
            lifecycleOwner.lifecycle.removeObserver(observer)
            exoPlayer.release()
        }
    }

    val activeAudioSummary = remember(audioTracks, mediaItem.sourceOptions, mediaItem.activeSourceId) {
        audioTracks.firstOrNull { it.isSelected }?.label
            ?: mediaItem.sourceOptions.firstOrNull { it.id == mediaItem.activeSourceId }?.languageLabel
            ?: "Ses & Dil"
    }

    val activeSubtitleSummary = remember(subtitleTracks, areSubtitlesOff) {
        if (areSubtitlesOff) "Kapalı"
        else subtitleTracks.firstOrNull { it.isSelected }?.label ?: "Kapalı"
    }

    val activeQualitySummary = remember(videoQualities, isAutoQuality) {
        if (isAutoQuality) "Oto"
        else videoQualities.firstOrNull { it.isSelected }?.let { "${it.height}p" } ?: "Oto"
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                areControlsVisible = !areControlsVisible
            }
    ) {
        // Inflate TextureView-backed PlayerView so video renders directly inside Compose's draw hierarchy
        // without SurfaceView hole-punching black-screen issues on Samsung One UI / Android 14+.
        AndroidView(
            factory = { ctx ->
                val container = FrameLayout(ctx)
                (LayoutInflater.from(ctx).inflate(R.layout.view_exo_player, container, false) as PlayerView).apply {
                    player = exoPlayer
                    keepScreenOn = true
                    subtitleView?.apply {
                        setStyle(
                            CaptionStyleCompat(
                                AndroidColor.WHITE,
                                0x99000000.toInt(),
                                AndroidColor.TRANSPARENT,
                                CaptionStyleCompat.EDGE_TYPE_DROP_SHADOW,
                                AndroidColor.BLACK,
                                null
                            )
                        )
                        setFractionalTextSize(SubtitleView.DEFAULT_TEXT_SIZE_FRACTION * 1.15f)
                        setApplyEmbeddedStyles(false)
                    }
                }
            },
            update = { view ->
                if (view.player !== exoPlayer) {
                    view.player = exoPlayer
                }
            },
            onRelease = { view ->
                view.player = null
            },
            modifier = Modifier.fillMaxSize()
        )

        // HUD Controls Overlay
        AnimatedVisibility(
            visible = areControlsVisible,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.45f))
            ) {
                // Top Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Geri",
                            tint = Color.White
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = mediaItem.title,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val activeSourceLabel = mediaItem.category.ifBlank {
                            mediaItem.sourceOptions.firstOrNull { it.id == mediaItem.activeSourceId }
                                ?.providerName
                                .orEmpty()
                                .ifBlank { "Kaynak Seç" }
                        }
                        val sourceCount = mediaItem.sourceOptions.size
                        val providerCount = mediaItem.sourceOptions
                            .map { it.providerName }
                            .filter { it.isNotBlank() }
                            .distinct()
                            .size
                        val countBadge = when {
                            providerCount > 1 -> " • $providerCount site"
                            sourceCount > 1 -> " • $sourceCount kaynak"
                            else -> ""
                        }
                        Spacer(modifier = Modifier.height(3.dp))
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.primary.copy(
                                alpha = if (sourceCount > 1) 0.26f else 0.16f
                            ),
                            modifier = Modifier.clickable {
                                activeModal = PlayerSettingsModal.SOURCE
                            }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "$activeSourceLabel$countBadge",
                                    color = Color.White,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                Spacer(modifier = Modifier.width(2.dp))
                                Icon(
                                    imageVector = Icons.Default.KeyboardArrowDown,
                                    contentDescription = "Kaynak Seç",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                    IconButton(
                        onClick = {
                            isLandscape = !isLandscape
                            activity?.requestedOrientation = if (isLandscape) {
                                ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                            } else {
                                ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                            }
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Default.ScreenRotation,
                            contentDescription = "Ekranı Döndür",
                            tint = Color.White
                        )
                    }
                }

                // Center Controls (Rewind, Play/Pause, Forward)
                Row(
                    modifier = Modifier.align(Alignment.Center),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(24.dp)
                ) {
                    IconButton(
                        onClick = {
                            exoPlayer.seekTo((exoPlayer.currentPosition - 10000).coerceAtLeast(0L))
                        },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Replay10,
                            contentDescription = "10s Geri",
                            tint = Color.White,
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .size(64.dp)
                            .clickable {
                                if (exoPlayer.isPlaying) {
                                    exoPlayer.pause()
                                } else {
                                    exoPlayer.play()
                                }
                            }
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

                    IconButton(
                        onClick = {
                            exoPlayer.seekTo((exoPlayer.currentPosition + 10000).coerceAtMost(exoPlayer.duration.coerceAtLeast(0L)))
                        },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Forward10,
                            contentDescription = "10s İleri",
                            tint = Color.White,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }

                // Bottom Seekbar + Audio / Subtitle / Quality / Speed Toolbar
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = formatTime(currentPositionMs),
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = if (totalDurationMs > 0) formatTime(totalDurationMs) else "CANLI YAYIN",
                            color = MaterialTheme.colorScheme.primary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    if (totalDurationMs > 0) {
                        Slider(
                            value = currentPositionMs.toFloat(),
                            onValueChange = { newValue ->
                                exoPlayer.seekTo(newValue.toLong())
                            },
                            valueRange = 0f..totalDurationMs.toFloat().coerceAtLeast(1f),
                            colors = SliderDefaults.colors(
                                thumbColor = MaterialTheme.colorScheme.primary,
                                activeTrackColor = MaterialTheme.colorScheme.primary,
                                inactiveTrackColor = Color.White.copy(alpha = 0.3f)
                            )
                        )
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    // Feature Action Chips: Audio/Language, Subtitles, Quality, Speed
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        PlayerActionPill(
                            icon = Icons.Default.Audiotrack,
                            label = "Dil: $activeAudioSummary",
                            highlighted = audioTracks.size > 1,
                            onClick = { activeModal = PlayerSettingsModal.AUDIO_LANGUAGE }
                        )
                        PlayerActionPill(
                            icon = Icons.Default.Subtitles,
                            label = "Altyazı: $activeSubtitleSummary",
                            highlighted = !areSubtitlesOff && subtitleTracks.isNotEmpty(),
                            onClick = { activeModal = PlayerSettingsModal.SUBTITLE }
                        )
                        if (videoQualities.isNotEmpty()) {
                            PlayerActionPill(
                                icon = Icons.Default.HighQuality,
                                label = "Kalite: $activeQualitySummary",
                                highlighted = !isAutoQuality,
                                onClick = { activeModal = PlayerSettingsModal.QUALITY }
                            )
                        }
                        PlayerActionPill(
                            icon = Icons.Default.Speed,
                            label = "${formatSpeed(playbackSpeed)}x",
                            highlighted = playbackSpeed != 1.0f,
                            onClick = { activeModal = PlayerSettingsModal.SPEED }
                        )
                    }
                }
            }
        }

        // Loading / Switching Source Indicator
        if ((isBuffering || isSwitchingSource) && errorMessage == null) {
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.Black.copy(alpha = 0.7f))
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                CircularProgressIndicator(
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(36.dp)
                )
                if (isSwitchingSource) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Kaynak yükleniyor...",
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }

        // Error Banner
        errorMessage?.let { err ->
            Surface(
                modifier = Modifier
                    .align(Alignment.Center)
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
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = {
                            errorMessage = null
                            retryTrigger++
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Yeniden Dene"
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Tekrar Dene")
                    }
                }
            }
        }

        // --- TRACK & SETTINGS MODALS ---
        when (activeModal) {
            PlayerSettingsModal.SOURCE -> {
                val providerGroups = mediaItem.sourceOptions.groupBy {
                    it.providerName.ifBlank { mediaItem.category.substringBefore(" • ").ifBlank { "Kaynaklar" } }
                }
                PlayerSelectionDialog(
                    title = "Kaynak Seçimi",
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
                                SelectionRow(
                                    label = opt.label,
                                    selected = isSelected,
                                    onClick = {
                                        activeModal = PlayerSettingsModal.NONE
                                        if (!isSelected) {
                                            onSwitchSource(opt, exoPlayer.currentPosition)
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
                val providerGroups = mediaItem.sourceOptions.groupBy {
                    it.providerName.ifBlank { "Kaynak / Oynatıcı" }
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
                                    exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
                                        .buildUpon()
                                        .setTrackTypeDisabled(C.TRACK_TYPE_AUDIO, false)
                                        .setOverrideForType(
                                            TrackSelectionOverride(track.group.mediaTrackGroup, track.trackIndex)
                                        )
                                        .build()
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

                    if (mediaItem.sourceOptions.size > 1 || (audioTracks.isEmpty() && mediaItem.sourceOptions.isNotEmpty())) {
                        if (providerGroups.size > 1) {
                            providerGroups.entries.forEachIndexed { groupIdx, (providerLabel, options) ->
                                if (audioTracks.isNotEmpty() || groupIdx > 0) {
                                    Spacer(modifier = Modifier.height(12.dp))
                                }
                                SectionHeader(providerLabel)
                                options.forEach { opt ->
                                    val isSelected = opt.id == mediaItem.activeSourceId
                                    SelectionRow(
                                        label = opt.label,
                                        selected = isSelected,
                                        onClick = {
                                            activeModal = PlayerSettingsModal.NONE
                                            if (!isSelected) {
                                                onSwitchSource(opt, exoPlayer.currentPosition)
                                            }
                                        }
                                    )
                                }
                            }
                        } else {
                            if (audioTracks.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(12.dp))
                            }
                            val singleProvider = providerGroups.keys.firstOrNull()
                            val headerTitle = if (!singleProvider.isNullOrBlank() && singleProvider != "Kaynak / Oynatıcı") {
                                "Kaynaklar • $singleProvider"
                            } else {
                                "Kaynak / Oynatıcı Alternatifleri"
                            }
                            SectionHeader(headerTitle)
                            mediaItem.sourceOptions.forEach { opt ->
                                val isSelected = opt.id == mediaItem.activeSourceId
                                SelectionRow(
                                    label = opt.label,
                                    selected = isSelected,
                                    onClick = {
                                        activeModal = PlayerSettingsModal.NONE
                                        if (!isSelected) {
                                            onSwitchSource(opt, exoPlayer.currentPosition)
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
                            areSubtitlesOff = true
                            exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
                                .buildUpon()
                                .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
                                .clearOverridesOfType(C.TRACK_TYPE_TEXT)
                                .build()
                            activeModal = PlayerSettingsModal.NONE
                        }
                    )

                    if (subtitleTracks.isNotEmpty()) {
                        subtitleTracks.forEach { sub ->
                            SelectionRow(
                                label = sub.label,
                                selected = !areSubtitlesOff && sub.isSelected,
                                onClick = {
                                    areSubtitlesOff = false
                                    exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
                                        .buildUpon()
                                        .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                                        .setOverrideForType(
                                            TrackSelectionOverride(sub.group.mediaTrackGroup, sub.trackIndex)
                                        )
                                        .build()
                                    activeModal = PlayerSettingsModal.NONE
                                }
                            )
                        }
                    } else {
                        Text(
                            text = "Bu kaynakta harici altyazı izi bulunmadı. Altyazılı sürüm için Dil menüsünden \"Türkçe Altyazılı\" seçeneğini seçebilirsiniz.",
                            color = Color.White.copy(alpha = 0.7f),
                            fontSize = 13.sp,
                            modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)
                        )
                    }
                }
            }

            PlayerSettingsModal.QUALITY -> {
                PlayerSelectionDialog(
                    title = "Video Kalitesi",
                    onDismiss = { activeModal = PlayerSettingsModal.NONE }
                ) {
                    SelectionRow(
                        label = "Otomatik (Önerilen)",
                        selected = isAutoQuality,
                        onClick = {
                            isAutoQuality = true
                            exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
                                .buildUpon()
                                .clearOverridesOfType(C.TRACK_TYPE_VIDEO)
                                .build()
                            activeModal = PlayerSettingsModal.NONE
                        }
                    )
                    videoQualities.forEach { quality ->
                        SelectionRow(
                            label = quality.label,
                            selected = !isAutoQuality && quality.isSelected,
                            onClick = {
                                isAutoQuality = false
                                exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
                                    .buildUpon()
                                    .setOverrideForType(
                                        TrackSelectionOverride(quality.group.mediaTrackGroup, quality.trackIndex)
                                    )
                                    .build()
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
                                playbackSpeed = speed
                                exoPlayer.playbackParameters = PlaybackParameters(speed)
                                activeModal = PlayerSettingsModal.NONE
                            }
                        )
                    }
                }
            }

            PlayerSettingsModal.NONE -> Unit
        }
    }
}

@Composable
private fun PlayerActionPill(
    icon: ImageVector,
    label: String,
    highlighted: Boolean,
    onClick: () -> Unit
) {
    val bgColor = if (highlighted) {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
    } else {
        Color.White.copy(alpha = 0.14f)
    }
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = bgColor,
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = Color.White,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                color = Color.White,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun PlayerSelectionDialog(
    title: String,
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = Color(0xFF181820),
            tonalElevation = 8.dp,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 420.dp)
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = title,
                        color = Color.White,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Kapat",
                            tint = Color.White.copy(alpha = 0.7f)
                        )
                    }
                }
                HorizontalDivider(
                    color = Color.White.copy(alpha = 0.12f),
                    modifier = Modifier.padding(vertical = 8.dp)
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    content = content
                )
            }
        }
    }
}

@Composable
private fun SectionHeader(title: String) {
    Text(
        text = title,
        color = MaterialTheme.colorScheme.primary,
        fontSize = 12.sp,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(top = 4.dp, bottom = 6.dp)
    )
}

@Composable
private fun SelectionRow(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val bgColor = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.22f) else Color.Transparent
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(bgColor)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            color = if (selected) Color.White else Color.White.copy(alpha = 0.85f),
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
    val mappedRawLabel = formatLanguageName(rawLabel)
    val langName = formatLanguageName(format.language)
    return when {
        mappedRawLabel != null -> mappedRawLabel.removePrefix("Orijinal (").removeSuffix(")")
        rawLabel.isNotBlank() -> rawLabel
        langName != null -> langName.removePrefix("Orijinal (").removeSuffix(")")
        else -> "Altyazı $fallbackIndex"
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
