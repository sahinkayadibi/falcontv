package com.example.falcontv.ui.player

import android.util.Log
import com.example.falcontv.ui.screens.extractYouTubeId
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.OkHttpClient
import okhttp3.RequestBody.Companion.toRequestBody
import org.schabi.newpipe.extractor.MediaFormat
import org.schabi.newpipe.extractor.NewPipe
import org.schabi.newpipe.extractor.ServiceList
import org.schabi.newpipe.extractor.downloader.Downloader
import org.schabi.newpipe.extractor.downloader.Request
import org.schabi.newpipe.extractor.downloader.Response
import org.schabi.newpipe.extractor.exceptions.ReCaptchaException
import org.schabi.newpipe.extractor.localization.Localization
import org.schabi.newpipe.extractor.stream.AudioStream
import org.schabi.newpipe.extractor.stream.StreamInfo
import org.schabi.newpipe.extractor.stream.VideoStream
import java.io.IOException
import java.util.concurrent.TimeUnit

sealed class TrailerStreamResult {
    data class SingleStream(
        val url: String,
        val isHls: Boolean,
        val resolution: String? = null
    ) : TrailerStreamResult()

    data class MergedStream(
        val videoUrl: String,
        val audioUrl: String,
        val resolution: String? = null
    ) : TrailerStreamResult()
}

object YouTubeTrailerExtractor {
    private const val TAG = "YouTubeTrailerExtractor"
    private const val DEFAULT_USER_AGENT =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"

    @Volatile
    private var isInitialized = false

    private val okHttpClient: OkHttpClient by lazy {
        PlayerNetworkPool.mediaClient.newBuilder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .writeTimeout(15, TimeUnit.SECONDS)
            .build()
    }

    private val downloader: Downloader by lazy {
        OkHttpNewPipeDownloader(okHttpClient)
    }

    private fun ensureInitialized() {
        if (isInitialized) return
        synchronized(this) {
            if (!isInitialized) {
                NewPipe.init(downloader, Localization.DEFAULT)
                isInitialized = true
            }
        }
    }

    suspend fun extractTrailerStream(youtubeId: String): TrailerStreamResult? =
        withContext(Dispatchers.IO) {
            val cleanId = extractYouTubeId(youtubeId) ?: youtubeId.trim()
            if (cleanId.isBlank()) return@withContext null

            try {
                ensureInitialized()
                val watchUrl = "https://www.youtube.com/watch?v=$cleanId"
                val streamInfo = StreamInfo.getInfo(ServiceList.YouTube, watchUrl)

                // Öncelik 1: HLS manifesti (tek URL, ses + görüntü dahil)
                val hlsUrl = streamInfo.hlsUrl?.trim().orEmpty()
                if (hlsUrl.startsWith("http://", ignoreCase = true) ||
                    hlsUrl.startsWith("https://", ignoreCase = true)
                ) {
                    return@withContext TrailerStreamResult.SingleStream(
                        url = hlsUrl,
                        isHls = true,
                        resolution = "HLS"
                    )
                }

                // Öncelik 2: Ses + görüntü birleşik (muxed) en yüksek çözünürlüklü MP4 akışı
                val bestMuxedMp4 = selectBestMuxedMp4(streamInfo.videoStreams.orEmpty())
                if (bestMuxedMp4 != null) {
                    return@withContext TrailerStreamResult.SingleStream(
                        url = bestMuxedMp4.content,
                        isHls = false,
                        resolution = bestMuxedMp4.getResolution().takeIf { it.isNotBlank() }
                    )
                }

                // Öncelik 3: Ayrı video (en iyi 1080p/720p) + ses (en iyi M4A/MP4) ikilisi
                val bestVideoOnly = selectBestVideoOnly(streamInfo.videoOnlyStreams.orEmpty())
                val bestAudio = selectBestAudio(streamInfo.audioStreams.orEmpty())
                if (bestVideoOnly != null && bestAudio != null) {
                    return@withContext TrailerStreamResult.MergedStream(
                        videoUrl = bestVideoOnly.content,
                        audioUrl = bestAudio.content,
                        resolution = bestVideoOnly.getResolution().takeIf { it.isNotBlank() }
                    )
                }

                // Son çare: MP4 olmayan herhangi bir birleşik video akışı varsa
                val fallbackMuxed = streamInfo.videoStreams.orEmpty()
                    .asSequence()
                    .filter { it.isUrl && it.content.isNotBlank() }
                    .maxByOrNull { resolveStreamHeight(it) * 1000 + it.fps }
                if (fallbackMuxed != null) {
                    return@withContext TrailerStreamResult.SingleStream(
                        url = fallbackMuxed.content,
                        isHls = false,
                        resolution = fallbackMuxed.getResolution().takeIf { it.isNotBlank() }
                    )
                }

                null
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Fragman akışı çekilemedi (id=$cleanId): ${e.message}", e)
                null
            }
        }

    private fun selectBestMuxedMp4(streams: List<VideoStream>): VideoStream? {
        return streams
            .asSequence()
            .filter { it.isUrl && it.content.isNotBlank() }
            .filter { isMp4Format(it.format) }
            .maxWithOrNull(
                compareBy<VideoStream> { resolveStreamHeight(it) }
                    .thenBy { it.fps }
                    .thenBy { it.bitrate }
            )
    }

    private fun selectBestVideoOnly(streams: List<VideoStream>): VideoStream? {
        val playable = streams.filter { it.isUrl && it.content.isNotBlank() }
        if (playable.isEmpty()) return null

        // Fire TV / telefon donanım uyumluluğu için 1080p ve altı (özellikle H.264/MP4) öncelikli
        val within1080p = playable.filter {
            val h = resolveStreamHeight(it)
            h in 1..1080
        }.ifEmpty { playable }

        val mp4Candidates = within1080p.filter { isMp4Format(it.format) }.ifEmpty { within1080p }

        // AV1 donanım dekoderi olmayan cihazlarda siyah ekran riskini önlemek için AVC/H.264 tercih et
        val hwFriendly = mp4Candidates.filter { stream ->
            val codec = stream.codec.orEmpty().lowercase()
            codec.isBlank() || codec.startsWith("avc") || codec.startsWith("h264") || codec.startsWith("mp4v")
        }.ifEmpty { mp4Candidates }

        return hwFriendly.maxWithOrNull(
            compareBy<VideoStream> { resolveStreamHeight(it) }
                .thenBy { it.fps }
                .thenBy { it.bitrate }
        )
    }

    private fun selectBestAudio(streams: List<AudioStream>): AudioStream? {
        val playable = streams.filter { it.isUrl && it.content.isNotBlank() }
        if (playable.isEmpty()) return null

        val m4aOrMp4 = playable.filter {
            val format = it.format
            format == MediaFormat.M4A || format == MediaFormat.MPEG_4 ||
                format?.suffix.equals("m4a", ignoreCase = true) ||
                format?.suffix.equals("mp4", ignoreCase = true)
        }.ifEmpty { playable }

        return m4aOrMp4.maxWithOrNull(
            compareBy<AudioStream> { it.averageBitrate }
                .thenBy { it.bitrate }
        )
    }

    private fun isMp4Format(format: MediaFormat?): Boolean =
        format != null && (format == MediaFormat.MPEG_4 || format.suffix.equals("mp4", ignoreCase = true))

    private fun resolveStreamHeight(stream: VideoStream): Int {
        if (stream.height > 0) return stream.height
        val resDigits = Regex("""(\d{3,4})p""", RegexOption.IGNORE_CASE)
            .find(stream.getResolution())
            ?.groupValues
            ?.getOrNull(1)
            ?.toIntOrNull()
        return resDigits ?: 0
    }

    private class OkHttpNewPipeDownloader(
        private val client: OkHttpClient
    ) : Downloader() {

        @Throws(IOException::class, ReCaptchaException::class)
        override fun execute(request: Request): Response {
            val httpMethod = request.httpMethod()
            val url = request.url()
            val headers = request.headers()
            val dataToSend = request.dataToSend()

            val contentTypeHeader = headers.entries
                .firstOrNull { it.key.equals("Content-Type", ignoreCase = true) }
                ?.value
                ?.firstOrNull()

            val requestBody = when {
                dataToSend != null -> dataToSend.toRequestBody(contentTypeHeader?.toMediaTypeOrNull())
                httpMethod.equals("POST", ignoreCase = true) ||
                    httpMethod.equals("PUT", ignoreCase = true) ||
                    httpMethod.equals("PATCH", ignoreCase = true) -> {
                    ByteArray(0).toRequestBody(contentTypeHeader?.toMediaTypeOrNull())
                }
                else -> null
            }

            val builder = okhttp3.Request.Builder()
                .method(httpMethod, requestBody)
                .url(url)
                .header("User-Agent", DEFAULT_USER_AGENT)

            for ((headerName, headerValues) in headers) {
                if (headerName.isBlank()) continue
                if (headerValues.size > 1) {
                    builder.removeHeader(headerName)
                    for (value in headerValues) {
                        builder.addHeader(headerName, value)
                    }
                } else if (headerValues.size == 1) {
                    builder.header(headerName, headerValues[0])
                }
            }

            client.newCall(builder.build()).execute().use { okResponse ->
                if (okResponse.code == 429) {
                    throw ReCaptchaException("reCaptcha Challenge requested", url)
                }
                val bodyString = okResponse.body?.string().orEmpty()
                val latestUrl = okResponse.request.url.toString()
                return Response(
                    okResponse.code,
                    okResponse.message,
                    okResponse.headers.toMultimap(),
                    bodyString,
                    latestUrl
                )
            }
        }
    }
}
