package com.example.falcontv.data.cast

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.BufferedInputStream
import java.io.ByteArrayOutputStream
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.Socket
import java.nio.charset.StandardCharsets
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Lightweight local TCP HTTP server hosted on TV devices to receive cast commands
 * from Phone/Tablet FALCON TV apps on the same local network.
 *
 * Endpoints:
 * - GET  /cast/ping -> 200 OK health/identity check
 * - POST /cast/play -> 200 OK receives [CastPlaybackPayload] and triggers playback
 */
class FalconCastServer(
    private val deviceNameProvider: () -> String,
    private val onCastPlaybackReceived: (CastPlaybackPayload) -> Unit,
    private val preferredPort: Int = FalconCastProtocol.DEFAULT_PORT
) {
    private val running = AtomicBoolean(false)
    private var serverSocket: ServerSocket? = null
    private var acceptThread: Thread? = null

    @Volatile
    var listeningPort: Int = 0
        private set

    val isRunning: Boolean
        get() = running.get() && listeningPort > 0 && serverSocket?.isClosed == false

    @Synchronized
    fun start(): Int {
        if (isRunning) return listeningPort
        stop()

        val bound = bindSocket(preferredPort) ?: return 0
        serverSocket = bound
        listeningPort = bound.localPort
        running.set(true)

        acceptThread = Thread({
            while (running.get() && !bound.isClosed) {
                val client = try {
                    bound.accept()
                } catch (_: Exception) {
                    break
                }
                Thread({
                    handleClient(client)
                }, "FalconCast-Conn").apply {
                    isDaemon = true
                    start()
                }
            }
        }, "FalconCast-Accept").apply {
            isDaemon = true
            start()
        }

        return listeningPort
    }

    @Synchronized
    fun stop() {
        running.set(false)
        runCatching { serverSocket?.close() }
        serverSocket = null
        acceptThread = null
        listeningPort = 0
    }

    private fun bindSocket(port: Int): ServerSocket? {
        if (port > 0) {
            val preferred = runCatching {
                ServerSocket().apply {
                    reuseAddress = true
                    bind(InetSocketAddress(port))
                }
            }.getOrNull()
            if (preferred != null) return preferred
        }
        return runCatching {
            ServerSocket().apply {
                reuseAddress = true
                bind(InetSocketAddress(0))
            }
        }.getOrNull()
    }

    private fun handleClient(socket: Socket) {
        socket.use { conn ->
            try {
                conn.soTimeout = SOCKET_TIMEOUT_MS
                val input = BufferedInputStream(conn.getInputStream())
                val headerBytes = ByteArrayOutputStream()
                var matched = 0
                var totalHeader = 0

                while (totalHeader < MAX_HEADER_BYTES) {
                    val b = input.read()
                    if (b == -1) break
                    headerBytes.write(b)
                    totalHeader++
                    matched = when {
                        matched == 0 && b == '\r'.code -> 1
                        matched == 1 && b == '\n'.code -> 2
                        matched == 2 && b == '\r'.code -> 3
                        matched == 3 && b == '\n'.code -> 4
                        b == '\r'.code -> 1
                        else -> 0
                    }
                    if (matched == 4) break
                }

                if (matched != 4) {
                    writeJsonResponse(
                        conn,
                        400,
                        "Bad Request",
                        CastCommandResponse(status = "error", message = "Geçersiz HTTP isteği")
                    )
                    return
                }

                val headerText = headerBytes.toString(StandardCharsets.UTF_8.name())
                val lines = headerText.split("\r\n")
                val requestLine = lines.firstOrNull().orEmpty()
                val parts = requestLine.split(" ")
                val method = parts.getOrNull(0).orEmpty().uppercase()
                val path = parts.getOrNull(1).orEmpty().substringBefore('?')

                if (method == "GET" && path == FalconCastProtocol.PATH_PING) {
                    writeJsonResponse(
                        conn,
                        200,
                        "OK",
                        CastCommandResponse(
                            status = "ok",
                            message = "ready",
                            deviceName = deviceNameProvider(),
                            port = listeningPort
                        )
                    )
                    return
                }

                if (method != "POST" || path != FalconCastProtocol.PATH_PLAY) {
                    writeJsonResponse(
                        conn,
                        404,
                        "Not Found",
                        CastCommandResponse(status = "error", message = "Endpoint bulunamadı")
                    )
                    return
                }

                var contentLength = -1
                for (i in 1 until lines.size) {
                    val line = lines[i]
                    val colon = line.indexOf(':')
                    if (colon > 0) {
                        val key = line.substring(0, colon).trim()
                        if (key.equals("Content-Length", ignoreCase = true)) {
                            contentLength = line.substring(colon + 1).trim().toIntOrNull() ?: -1
                            break
                        }
                    }
                }

                if (contentLength <= 0 || contentLength > MAX_BODY_BYTES) {
                    writeJsonResponse(
                        conn,
                        400,
                        "Bad Request",
                        CastCommandResponse(status = "error", message = "Geçersiz içerik boyutu")
                    )
                    return
                }

                val bodyBuffer = ByteArray(contentLength)
                var readTotal = 0
                while (readTotal < contentLength) {
                    val read = input.read(bodyBuffer, readTotal, contentLength - readTotal)
                    if (read == -1) break
                    readTotal += read
                }

                if (readTotal < contentLength) {
                    writeJsonResponse(
                        conn,
                        400,
                        "Bad Request",
                        CastCommandResponse(status = "error", message = "Eksik istek gövdesi")
                    )
                    return
                }

                val bodyJson = String(bodyBuffer, StandardCharsets.UTF_8)
                val payload = FalconCastProtocol.parsePayload(bodyJson)
                if (payload == null) {
                    writeJsonResponse(
                        conn,
                        400,
                        "Bad Request",
                        CastCommandResponse(status = "error", message = "Geçersiz yayın verisi")
                    )
                    return
                }

                onCastPlaybackReceived(payload)
                writeJsonResponse(
                    conn,
                    200,
                    "OK",
                    CastCommandResponse(
                        status = "ok",
                        message = "Oynatma başlatıldı",
                        deviceName = deviceNameProvider(),
                        port = listeningPort
                    )
                )
            } catch (_: Exception) {
                runCatching {
                    writeJsonResponse(
                        conn,
                        500,
                        "Internal Server Error",
                        CastCommandResponse(status = "error", message = "Sunucu hatası")
                    )
                }
            }
        }
    }

    private fun writeJsonResponse(
        socket: Socket,
        statusCode: Int,
        statusText: String,
        body: CastCommandResponse
    ) {
        val bodyBytes = FalconCastProtocol.toResponseJson(body).toByteArray(StandardCharsets.UTF_8)
        val headers = buildString {
            append("HTTP/1.1 ").append(statusCode).append(' ').append(statusText).append("\r\n")
            append("Content-Type: application/json; charset=utf-8\r\n")
            append("Content-Length: ").append(bodyBytes.size).append("\r\n")
            append("Connection: close\r\n")
            append("\r\n")
        }.toByteArray(StandardCharsets.UTF_8)

        val out = socket.getOutputStream()
        out.write(headers)
        out.write(bodyBytes)
        out.flush()
    }

    companion object {
        private const val SOCKET_TIMEOUT_MS = 6_000
        private const val MAX_HEADER_BYTES = 16 * 1024
        private const val MAX_BODY_BYTES = 256 * 1024
    }
}

/**
 * Lightweight OkHttp client used by Phone/Tablet to send a playback payload
 * directly to a discovered FALCON TV device over the local network.
 */
object FalconCastClient {
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(4, TimeUnit.SECONDS)
            .readTimeout(6, TimeUnit.SECONDS)
            .writeTimeout(6, TimeUnit.SECONDS)
            .build()
    }

    suspend fun sendPlayback(
        device: CastDeviceInfo,
        payload: CastPlaybackPayload
    ): Result<CastCommandResponse> = withContext(Dispatchers.IO) {
        sendPlaybackToHost(
            host = device.host,
            port = device.port,
            payload = payload
        )
    }

    fun sendPlaybackToHost(
        host: String,
        port: Int,
        payload: CastPlaybackPayload
    ): Result<CastCommandResponse> {
        val formattedHost = if (host.contains(':') && !host.startsWith("[")) "[$host]" else host
        val url = "http://$formattedHost:$port${FalconCastProtocol.PATH_PLAY}"
        val requestBody = FalconCastProtocol.toJson(payload).toRequestBody(jsonMediaType)
        val request = Request.Builder()
            .url(url)
            .post(requestBody)
            .build()

        return runCatching {
            httpClient.newCall(request).execute().use { response ->
                val rawBody = response.body?.string().orEmpty()
                val parsed = FalconCastProtocol.parseResponse(rawBody)
                if (response.isSuccessful && (parsed == null || parsed.isOk)) {
                    parsed ?: CastCommandResponse(status = "ok", message = "Oynatma başlatıldı")
                } else {
                    val reason = parsed?.message?.takeIf { it.isNotBlank() }
                        ?: "HTTP ${response.code}"
                    throw IllegalStateException(reason)
                }
            }
        }
    }

    fun pingHost(host: String, port: Int): Result<CastCommandResponse> {
        val formattedHost = if (host.contains(':') && !host.startsWith("[")) "[$host]" else host
        val url = "http://$formattedHost:$port${FalconCastProtocol.PATH_PING}"
        val request = Request.Builder()
            .url(url)
            .get()
            .build()

        return runCatching {
            httpClient.newCall(request).execute().use { response ->
                val rawBody = response.body?.string().orEmpty()
                val parsed = FalconCastProtocol.parseResponse(rawBody)
                if (response.isSuccessful && parsed != null && parsed.isOk) {
                    parsed
                } else {
                    throw IllegalStateException("HTTP ${response.code}")
                }
            }
        }
    }
}
