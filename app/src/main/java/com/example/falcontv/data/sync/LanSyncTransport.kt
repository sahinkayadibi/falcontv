package com.example.falcontv.data.sync

import com.google.gson.Gson
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.BufferedInputStream
import java.io.ByteArrayOutputStream
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.Inet4Address
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.net.SocketTimeoutException
import java.nio.charset.StandardCharsets
import java.util.Locale
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Zero-configuration same-Wi-Fi / LAN sync transport:
 * - Embedded lightweight TCP HTTP server (`/sync`, `/health`)
 * - UDP broadcast discovery responder & prober (port 45871)
 * - Direct HTTP exchange via OkHttp (works on Phones, Android TV, and Amazon Firestick)
 */
class LanSyncTransport(
    private val localDeviceId: String,
    private val localDeviceName: String,
    private val localDeviceType: String,
    private val activeChannelIdsProvider: () -> Set<String>,
    private val onIncomingEnvelope: (envelope: SyncEncryptedEnvelope, remoteHost: String) -> SyncEncryptedEnvelope?,
    private val voiceRemoteEnabledProvider: () -> Boolean = { false },
    private val onIncomingRemoteCommand: ((envelope: SyncEncryptedEnvelope, remoteHost: String) -> RemoteCommandHttpResult)? = null,
    private val gson: Gson = Gson(),
    private val preferredTcpPort: Int = DEFAULT_TCP_PORT,
    private val discoveryUdpPort: Int = DEFAULT_UDP_PORT
) {
    data class RemoteCommandHttpResult(
        val httpCode: Int,
        val ok: Boolean,
        val message: String
    )

    data class VoicePeerHealth(
        val deviceId: String,
        val deviceName: String,
        val deviceType: String,
        val host: String,
        val port: Int,
        val matchesChannel: Boolean,
        val voiceRemoteEnabled: Boolean
    )
    private val isRunning = AtomicBoolean(false)
    private var serverSocket: ServerSocket? = null
    private var udpSocket: DatagramSocket? = null
    private var tcpThread: Thread? = null
    private var udpThread: Thread? = null

    @Volatile
    var listeningTcpPort: Int = 0
        private set

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(4, TimeUnit.SECONDS)
        .readTimeout(8, TimeUnit.SECONDS)
        .writeTimeout(8, TimeUnit.SECONDS)
        .build()

    @Synchronized
    fun start() {
        isRunning.set(true)
        if (serverSocket == null || serverSocket?.isClosed == true || listeningTcpPort <= 0) {
            runCatching { serverSocket?.close() }
            serverSocket = null
            startTcpServer()
        }
        if (udpSocket == null || udpSocket?.isClosed == true) {
            runCatching { udpSocket?.close() }
            udpSocket = null
            startUdpResponder()
        }
    }

    @Synchronized
    fun stop() {
        if (!isRunning.getAndSet(false)) return
        runCatching { serverSocket?.close() }
        runCatching { udpSocket?.close() }
        serverSocket = null
        udpSocket = null
        listeningTcpPort = 0
    }

    private fun startTcpServer() {
        val bound = runCatching {
            ServerSocket().apply {
                reuseAddress = true
                bind(InetSocketAddress(preferredTcpPort))
            }
        }.getOrElse {
            runCatching {
                ServerSocket().apply {
                    reuseAddress = true
                    bind(InetSocketAddress(0))
                }
            }.getOrNull()
        } ?: return

        serverSocket = bound
        listeningTcpPort = bound.localPort

        tcpThread = Thread({
            while (isRunning.get() && !bound.isClosed) {
                val client = try {
                    bound.accept()
                } catch (_: Exception) {
                    break
                }
                Thread({
                    handleTcpClient(client)
                }, "FalconLanSync-Conn").apply { isDaemon = true }.start()
            }
        }, "FalconLanSync-TCP").apply { isDaemon = true; start() }
    }

    private fun handleTcpClient(socket: Socket) {
        socket.use { conn ->
            try {
                conn.soTimeout = 6_000
                val remoteHost = conn.inetAddress?.hostAddress.orEmpty()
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

                val headerText = headerBytes.toString(StandardCharsets.UTF_8.name())
                val lines = headerText.split("\r\n")
                val requestLine = lines.firstOrNull().orEmpty()
                val parts = requestLine.split(" ")
                val method = parts.getOrNull(0).orEmpty().uppercase()
                val rawTarget = parts.getOrNull(1).orEmpty()
                val path = rawTarget.substringBefore('?')
                val query = rawTarget.substringAfter('?', "")

                if (method == "GET" && path == "/health") {
                    val queriedChannel = extractQueryParam(query, "channel")
                    val hasChannel = queriedChannel.isNotBlank() && queriedChannel in activeChannelIdsProvider()
                    val voiceEnabled = voiceRemoteEnabledProvider()
                    val info = """{"status":"ok","deviceId":"${escapeJson(localDeviceId)}","deviceName":"${escapeJson(localDeviceName)}","deviceType":"${escapeJson(localDeviceType)}","port":$listeningTcpPort,"hasChannel":$hasChannel,"voiceRemoteEnabled":$voiceEnabled}"""
                    writeHttpResponse(conn, 200, "OK", info)
                    return
                }

                val isSyncEndpoint = method == "POST" && path == "/sync"
                val isRemoteCommandEndpoint = method == "POST" && path == "/remote-command"
                if (!isSyncEndpoint && !isRemoteCommandEndpoint) {
                    writeHttpResponse(conn, 404, "Not Found", """{"error":"not_found"}""")
                    return
                }

                var contentLength = 0
                for (i in 1 until lines.size) {
                    val line = lines[i]
                    val colon = line.indexOf(':')
                    if (colon > 0) {
                        val key = line.substring(0, colon).trim()
                        if (key.equals("Content-Length", ignoreCase = true)) {
                            contentLength = line.substring(colon + 1).trim().toIntOrNull() ?: 0
                            break
                        }
                    }
                }

                val maxAllowedBytes = if (isRemoteCommandEndpoint) MAX_REMOTE_COMMAND_BYTES else MAX_BODY_BYTES
                if (contentLength <= 0 || contentLength > maxAllowedBytes) {
                    writeHttpResponse(conn, 400, "Bad Request", """{"error":"invalid_length"}""")
                    return
                }

                val bodyBuffer = ByteArray(contentLength)
                var readTotal = 0
                while (readTotal < contentLength) {
                    val n = input.read(bodyBuffer, readTotal, contentLength - readTotal)
                    if (n == -1) break
                    readTotal += n
                }
                if (readTotal < contentLength) {
                    writeHttpResponse(conn, 400, "Bad Request", """{"error":"incomplete_body"}""")
                    return
                }

                val bodyJson = String(bodyBuffer, StandardCharsets.UTF_8)
                val incoming = runCatching {
                    gson.fromJson(bodyJson, SyncEncryptedEnvelope::class.java)
                }.getOrNull()

                if (incoming == null || incoming.channelId.isBlank()) {
                    writeHttpResponse(conn, 400, "Bad Request", """{"error":"invalid_envelope"}""")
                    return
                }

                if (isRemoteCommandEndpoint) {
                    val handler = onIncomingRemoteCommand
                    if (handler == null) {
                        writeHttpResponse(conn, 403, "Forbidden", """{"ok":false,"message":"Uzak sesli komut alıcısı desteklenmiyor."}""")
                        return
                    }
                    val result = handler(incoming, remoteHost)
                    val reason = when (result.httpCode) {
                        200 -> "OK"
                        400 -> "Bad Request"
                        401 -> "Unauthorized"
                        403 -> "Forbidden"
                        else -> "Error"
                    }
                    writeHttpResponse(
                        conn,
                        result.httpCode,
                        reason,
                        """{"ok":${result.ok},"message":"${escapeJson(result.message)}"}"""
                    )
                    return
                }

                val reply = onIncomingEnvelope(incoming, remoteHost)
                if (reply == null) {
                    writeHttpResponse(conn, 401, "Unauthorized", """{"error":"channel_or_key_mismatch"}""")
                } else {
                    writeHttpResponse(conn, 200, "OK", gson.toJson(reply))
                }
            } catch (_: Exception) {
                runCatching {
                    writeHttpResponse(conn, 500, "Internal Server Error", """{"error":"sync_failed"}""")
                }
            }
        }
    }

    private fun writeHttpResponse(socket: Socket, code: Int, reason: String, jsonBody: String) {
        val bodyBytes = jsonBody.toByteArray(StandardCharsets.UTF_8)
        val headers = buildString {
            append("HTTP/1.1 ").append(code).append(' ').append(reason).append("\r\n")
            append("Content-Type: application/json; charset=utf-8\r\n")
            append("Content-Length: ").append(bodyBytes.size).append("\r\n")
            append("Connection: close\r\n\r\n")
        }.toByteArray(StandardCharsets.UTF_8)

        val out = socket.getOutputStream()
        out.write(headers)
        out.write(bodyBytes)
        out.flush()
    }

    private fun startUdpResponder() {
        val socket = runCatching {
            DatagramSocket(null).apply {
                reuseAddress = true
                broadcast = true
                bind(InetSocketAddress(discoveryUdpPort))
                soTimeout = 1_500
            }
        }.getOrNull() ?: return

        udpSocket = socket
        udpThread = Thread({
            val buf = ByteArray(1024)
            while (isRunning.get() && !socket.isClosed) {
                try {
                    val packet = DatagramPacket(buf, buf.size)
                    socket.receive(packet)
                    val msg = String(packet.data, 0, packet.length, StandardCharsets.UTF_8).trim()
                    if (!msg.startsWith(DISCOVER_PREFIX)) continue
                    val parts = msg.split('|')
                    val requestedChannel = parts.getOrNull(1).orEmpty().trim()
                    val requesterId = parts.getOrNull(2).orEmpty().trim()
                    if (requestedChannel.isBlank() || requesterId == localDeviceId) continue

                    val activeChannels = activeChannelIdsProvider()
                    if (requestedChannel in activeChannels && listeningTcpPort > 0) {
                        val safeName = localDeviceName.replace("|", " ").trim().ifBlank { "Falcon TV" }
                        val safeType = localDeviceType.replace("|", " ").trim().ifBlank { "Android" }
                        val responsePayload = "$PEER_PREFIX|$requestedChannel|$localDeviceId|$safeName|$safeType|$listeningTcpPort"
                        val respBytes = responsePayload.toByteArray(StandardCharsets.UTF_8)
                        val respPacket = DatagramPacket(
                            respBytes,
                            respBytes.size,
                            packet.address,
                            packet.port
                        )
                        socket.send(respPacket)
                    }
                } catch (_: SocketTimeoutException) {
                    // loop and check isRunning
                } catch (_: Exception) {
                    if (!isRunning.get()) break
                }
            }
        }, "FalconLanSync-UDP").apply { isDaemon = true; start() }
    }

    /**
     * Discovers all Falcon TV peers on the same Wi-Fi/LAN that are hosting [channelId].
     */
    suspend fun discoverPeers(
        channelId: String,
        timeoutMs: Long = 1_800L
    ): List<LanPeerEndpoint> = withContext(Dispatchers.IO) {
        if (channelId.isBlank()) return@withContext emptyList()
        val found = LinkedHashMap<String, LanPeerEndpoint>()
        val probeBytes = "$DISCOVER_PREFIX|$channelId|$localDeviceId".toByteArray(StandardCharsets.UTF_8)
        val targets = collectBroadcastTargets()

        var socket: DatagramSocket? = null
        try {
            socket = DatagramSocket().apply {
                broadcast = true
                soTimeout = 350
            }

            fun sendBurst() {
                for (addr in targets) {
                    runCatching {
                        val packet = DatagramPacket(probeBytes, probeBytes.size, addr, discoveryUdpPort)
                        socket.send(packet)
                    }
                }
            }

            sendBurst()
            val deadline = System.currentTimeMillis() + timeoutMs
            var sentSecondBurst = false
            val recvBuf = ByteArray(1024)

            while (System.currentTimeMillis() < deadline) {
                val now = System.currentTimeMillis()
                if (!sentSecondBurst && deadline - now <= timeoutMs / 2) {
                    sentSecondBurst = true
                    sendBurst()
                }
                try {
                    val packet = DatagramPacket(recvBuf, recvBuf.size)
                    socket.receive(packet)
                    val msg = String(packet.data, 0, packet.length, StandardCharsets.UTF_8).trim()
                    if (!msg.startsWith(PEER_PREFIX)) continue
                    val parts = msg.split('|')
                    val peerChannel = parts.getOrNull(1).orEmpty()
                    val peerId = parts.getOrNull(2).orEmpty()
                    val peerName = parts.getOrNull(3).orEmpty().ifBlank { "Falcon TV" }
                    val peerType = parts.getOrNull(4).orEmpty().ifBlank { "Android" }
                    val peerPort = parts.getOrNull(5)?.toIntOrNull() ?: 0
                    val peerHost = packet.address?.hostAddress.orEmpty()

                    if (peerChannel == channelId &&
                        peerId.isNotBlank() &&
                        peerId != localDeviceId &&
                        peerHost.isNotBlank() &&
                        peerPort in 1..65535
                    ) {
                        found[peerId] = LanPeerEndpoint(
                            deviceId = peerId,
                            deviceName = peerName,
                            deviceType = peerType,
                            host = peerHost,
                            port = peerPort,
                            channelId = peerChannel
                        )
                    }
                } catch (_: SocketTimeoutException) {
                    // keep waiting until deadline
                } catch (_: Exception) {
                    break
                }
            }
        } catch (_: Exception) {
            // Return whatever was discovered
        } finally {
            runCatching { socket?.close() }
        }

        found.values.toList()
    }

    /**
     * Queries a specific Falcon TV LAN peer's `/health` endpoint over direct TCP unicast.
     * Useful both for subnet scanning (when routers block UDP broadcast) and diagnostics.
     */
    suspend fun probePeerHealth(
        host: String,
        port: Int = preferredTcpPort,
        channelId: String = "",
        connectTimeoutMs: Int = 320
    ): DiscoveredLanDevice? = withContext(Dispatchers.IO) {
        val cleanHost = host.trim()
        val effectivePort = if (port in 1..65535) port else DEFAULT_TCP_PORT
        if (cleanHost.isBlank()) return@withContext null

        // Fast TCP pre-check avoids OkHttp overhead on closed IPs during subnet scans
        val reachable = runCatching {
            Socket().use { s ->
                s.connect(InetSocketAddress(cleanHost, effectivePort), connectTimeoutMs)
            }
            true
        }.getOrDefault(false)
        if (!reachable) return@withContext null

        val queryPart = if (channelId.isNotBlank()) "?channel=$channelId" else ""
        val req = Request.Builder()
            .url("http://$cleanHost:$effectivePort/health$queryPart")
            .get()
            .build()

        runCatching {
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use null
                val body = resp.body?.string().orEmpty()
                val parsed = gson.fromJson(body, HealthResponse::class.java) ?: return@use null
                if (parsed.status != "ok" || parsed.deviceId.isBlank() || parsed.deviceId == localDeviceId) {
                    return@use null
                }
                DiscoveredLanDevice(
                    deviceId = parsed.deviceId,
                    deviceName = parsed.deviceName.ifBlank { "Falcon TV" },
                    deviceType = parsed.deviceType.ifBlank { "Android" },
                    host = cleanHost,
                    port = if (parsed.port in 1..65535) parsed.port else effectivePort,
                    matchesChannel = parsed.hasChannel
                )
            }
        }.getOrNull()
    }

    /**
     * Fast parallel TCP /24 local Wi-Fi subnet fallback scanner on port [preferredTcpPort].
     * Discovers Falcon TV peers even on home routers that block UDP broadcast between 2.4GHz and 5GHz.
     */
    suspend fun scanSubnetForPeers(
        channelId: String,
        port: Int = DEFAULT_TCP_PORT,
        maxConcurrency: Int = 48
    ): List<DiscoveredLanDevice> = withContext(Dispatchers.IO) {
        val localIp = getLocalIpv4Address()
        val octets = localIp.split('.')
        if (octets.size != 4) return@withContext emptyList()
        val prefix = "${octets[0]}.${octets[1]}.${octets[2]}"
        val selfLastOctet = octets[3].toIntOrNull() ?: -1

        val semaphore = Semaphore(maxConcurrency.coerceIn(8, 64))
        coroutineScope {
            (1..254)
                .filter { it != selfLastOctet }
                .map { hostOctet ->
                    async(Dispatchers.IO) {
                        semaphore.withPermit {
                            probePeerHealth(
                                host = "$prefix.$hostOctet",
                                port = port,
                                channelId = channelId,
                                connectTimeoutMs = 550
                            )
                        }
                    }
                }
                .awaitAll()
                .filterNotNull()
                .distinctBy { it.deviceId }
        }
    }

    /**
     * Performs an encrypted two-way HTTP snapshot exchange with a discovered or manual LAN peer.
     */
    suspend fun exchangeWithPeer(
        host: String,
        port: Int,
        outgoingEnvelope: SyncEncryptedEnvelope
    ): Result<SyncEncryptedEnvelope> = withContext(Dispatchers.IO) {
        val cleanHost = host.trim()
        val effectivePort = if (port in 1..65535) port else DEFAULT_TCP_PORT
        if (cleanHost.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("Geçersiz cihaz adresi."))
        }
        val url = "http://$cleanHost:$effectivePort/sync"
        val body = gson.toJson(outgoingEnvelope).toRequestBody(JSON_MEDIA_TYPE)
        val req = Request.Builder()
            .url(url)
            .post(body)
            .build()

        runCatching {
            httpClient.newCall(req).execute().use { resp ->
                val respBody = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    val hint = if (resp.code == 401) {
                        "Eşleştirme kodu veya şifre eşleşmedi."
                    } else {
                        "Cihaz yanıt vermedi (HTTP ${resp.code})."
                    }
                    throw IllegalStateException(hint)
                }
                val parsed = gson.fromJson(respBody, SyncEncryptedEnvelope::class.java)
                    ?: throw IllegalStateException("Geçersiz eşitleme yanıtı.")
                if (parsed.cipherTextBase64.isBlank() || parsed.ivBase64.isBlank()) {
                    throw IllegalStateException("Eksik eşitleme paketi.")
                }
                parsed
            }
        }
    }

    /**
     * Queries a LAN peer's `/health` endpoint and includes `voiceRemoteEnabled` status.
     */
    suspend fun probeVoicePeerHealth(
        host: String,
        port: Int = preferredTcpPort,
        channelId: String = "",
        connectTimeoutMs: Int = 380
    ): VoicePeerHealth? = withContext(Dispatchers.IO) {
        val cleanHost = host.trim()
        val effectivePort = if (port in 1..65535) port else DEFAULT_TCP_PORT
        if (cleanHost.isBlank()) return@withContext null

        val reachable = runCatching {
            Socket().use { s ->
                s.connect(InetSocketAddress(cleanHost, effectivePort), connectTimeoutMs)
            }
            true
        }.getOrDefault(false)
        if (!reachable) return@withContext null

        val queryPart = if (channelId.isNotBlank()) "?channel=$channelId" else ""
        val req = Request.Builder()
            .url("http://$cleanHost:$effectivePort/health$queryPart")
            .get()
            .build()

        runCatching {
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use null
                val body = resp.body?.string().orEmpty()
                val parsed = gson.fromJson(body, HealthResponse::class.java) ?: return@use null
                if (parsed.status != "ok" || parsed.deviceId.isBlank() || parsed.deviceId == localDeviceId) {
                    return@use null
                }
                VoicePeerHealth(
                    deviceId = parsed.deviceId,
                    deviceName = parsed.deviceName.ifBlank { "Falcon TV" },
                    deviceType = parsed.deviceType.ifBlank { "Android" },
                    host = cleanHost,
                    port = if (parsed.port in 1..65535) parsed.port else effectivePort,
                    matchesChannel = parsed.hasChannel,
                    voiceRemoteEnabled = parsed.voiceRemoteEnabled
                )
            }
        }.getOrNull()
    }

    /**
     * Sends an AES-256-GCM encrypted `VoiceRemoteCommand` envelope to a paired peer's `/remote-command` endpoint.
     */
    suspend fun sendRemoteCommand(
        host: String,
        port: Int,
        outgoingEnvelope: SyncEncryptedEnvelope
    ): Result<String> = withContext(Dispatchers.IO) {
        val cleanHost = host.trim()
        val effectivePort = if (port in 1..65535) port else DEFAULT_TCP_PORT
        if (cleanHost.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("Geçersiz TV adresi."))
        }
        val url = "http://$cleanHost:$effectivePort/remote-command"
        val body = gson.toJson(outgoingEnvelope).toRequestBody(JSON_MEDIA_TYPE)
        val req = Request.Builder()
            .url(url)
            .post(body)
            .build()

        runCatching {
            httpClient.newCall(req).execute().use { resp ->
                val respBody = resp.body?.string().orEmpty()
                val parsed = runCatching {
                    gson.fromJson(respBody, RemoteCommandResponse::class.java)
                }.getOrNull()
                if (!resp.isSuccessful || parsed?.ok == false) {
                    val msg = parsed?.message?.takeIf { it.isNotBlank() } ?: when (resp.code) {
                        401 -> "TV ile eşleştirme/hesap anahtarı uyuşmuyor."
                        403 -> "TV'de LAN TV Köprüsü kapalı. FalconTV TV Ayarlar > Sesli Asistan bölümünden açın."
                        else -> "TV yanıt vermedi (HTTP ${resp.code})."
                    }
                    throw IllegalStateException(msg)
                }
                parsed?.message?.takeIf { it.isNotBlank() } ?: "Komut TV'ye gönderildi."
            }
        }
    }

    private data class RemoteCommandResponse(
        val ok: Boolean = false,
        val message: String = ""
    )

    private data class HealthResponse(
        val status: String = "",
        val deviceId: String = "",
        val deviceName: String = "",
        val deviceType: String = "",
        val port: Int = 0,
        val hasChannel: Boolean = false,
        val voiceRemoteEnabled: Boolean = false
    )

    private fun extractQueryParam(query: String, key: String): String {
        if (query.isBlank()) return ""
        return query.split('&')
            .firstOrNull { it.startsWith("$key=") }
            ?.substringAfter('=')
            ?.trim()
            .orEmpty()
    }

    private fun collectBroadcastTargets(): List<InetAddress> {
        val result = LinkedHashSet<InetAddress>()
        runCatching { result.add(InetAddress.getByName("255.255.255.255")) }
        runCatching {
            val interfaces = NetworkInterface.getNetworkInterfaces() ?: return@runCatching
            while (interfaces.hasMoreElements()) {
                val nif = interfaces.nextElement()
                if (!nif.isUp || nif.isLoopback) continue
                for (ifAddr in nif.interfaceAddresses) {
                    val bcast = ifAddr.broadcast
                    if (bcast is Inet4Address) {
                        result.add(bcast)
                    }
                }
            }
        }
        return result.toList()
    }

    private fun escapeJson(value: String): String {
        return value.replace("\\", "\\\\").replace("\"", "\\\"")
    }

    companion object {
        const val DEFAULT_UDP_PORT = 45871
        const val DEFAULT_TCP_PORT = 45872
        private const val DISCOVER_PREFIX = "FALCON_DISCOVER_V1"
        private const val PEER_PREFIX = "FALCON_PEER_V1"
        private const val MAX_HEADER_BYTES = 16 * 1024
        private const val MAX_BODY_BYTES = 4 * 1024 * 1024
        private const val MAX_REMOTE_COMMAND_BYTES = 64 * 1024
        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()

        fun getLocalIpv4Address(): String {
            return runCatching {
                val interfaces = NetworkInterface.getNetworkInterfaces() ?: return@runCatching ""
                var preferredWifiOrEth = ""
                var privateFallback = ""
                var anyFallback = ""
                while (interfaces.hasMoreElements()) {
                    val nif = interfaces.nextElement()
                    if (!nif.isUp || nif.isLoopback) continue
                    val name = nif.name.orEmpty().lowercase(Locale.ROOT)
                    val isCellularOrTunnel = name.startsWith("rmnet") ||
                        name.startsWith("ccmni") ||
                        name.startsWith("pdp") ||
                        name.startsWith("tun") ||
                        name.startsWith("ppp")
                    val isWifiOrLan = name.startsWith("wlan") ||
                        name.startsWith("eth") ||
                        name.startsWith("en") ||
                        name.startsWith("ap") ||
                        name.startsWith("swlan")

                    val addresses = nif.inetAddresses
                    while (addresses.hasMoreElements()) {
                        val addr = addresses.nextElement()
                        if (addr is Inet4Address && !addr.isLoopbackAddress) {
                            val ip = addr.hostAddress.orEmpty()
                            val isPrivateLan = ip.startsWith("192.168.") || ip.startsWith("10.") || ip.startsWith("172.")
                            if (isWifiOrLan && isPrivateLan && preferredWifiOrEth.isBlank()) {
                                preferredWifiOrEth = ip
                            } else if (!isCellularOrTunnel && isPrivateLan && privateFallback.isBlank()) {
                                privateFallback = ip
                            } else if (!isCellularOrTunnel && anyFallback.isBlank()) {
                                anyFallback = ip
                            }
                        }
                    }
                }
                preferredWifiOrEth.ifBlank { privateFallback.ifBlank { anyFallback } }
            }.getOrDefault("")
        }

        fun parseManualHostAndPort(rawInput: String): Pair<String, Int>? {
            val cleaned = rawInput.trim()
                .removePrefix("http://")
                .removePrefix("https://")
                .substringBefore('/')
                .trim()
            if (cleaned.isBlank()) return null
            val colonIdx = cleaned.lastIndexOf(':')
            return if (colonIdx > 0 && cleaned.indexOf(':') == colonIdx) {
                val host = cleaned.substring(0, colonIdx).trim()
                val port = cleaned.substring(colonIdx + 1).trim().toIntOrNull() ?: DEFAULT_TCP_PORT
                if (host.isBlank()) null else host to port
            } else {
                cleaned to DEFAULT_TCP_PORT
            }
        }
    }
}
