package com.example.falcontv.data.scraper

import com.google.gson.JsonParser
import kotlinx.coroutines.suspendCancellableCoroutine
import okhttp3.Call
import okhttp3.Callback
import okhttp3.Dns
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import java.io.IOException
import java.net.Inet4Address
import java.net.InetAddress
import java.net.URLEncoder
import java.net.UnknownHostException
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * OkHttp [Dns] implementation that uses system DNS first, then transparently falls back to
 * DNS-over-HTTPS (Google DoH / Cloudflare DoH via hardcoded bootstrap IPs) whenever:
 *  - System DNS fails ([UnknownHostException]), OR
 *  - System DNS returns a known Turkish ISP / BTK sinkhole block IP (e.g. `195.175.254.2` or `2a01:358:4014:a00::3`).
 *
 * Also orders IPv4 addresses ahead of IPv6 to prevent IPv6 sinkhole stalls on mobile networks.
 */
object ResilientDns : Dns {

    private const val CACHE_TTL_MS = 10L * 60L * 1000L

    private val cache = ConcurrentHashMap<String, Pair<Long, List<InetAddress>>>()

    private val bootstrapClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(4, TimeUnit.SECONDS)
            .readTimeout(4, TimeUnit.SECONDS)
            .dns(object : Dns {
                override fun lookup(hostname: String): List<InetAddress> = when (hostname.lowercase()) {
                    "dns.google" -> listOf(
                        InetAddress.getByName("8.8.8.8"),
                        InetAddress.getByName("8.8.4.4")
                    )
                    "cloudflare-dns.com" -> listOf(
                        InetAddress.getByName("1.1.1.1"),
                        InetAddress.getByName("1.0.0.1")
                    )
                    else -> Dns.SYSTEM.lookup(hostname)
                }
            })
            .build()
    }

    override fun lookup(hostname: String): List<InetAddress> {
        val normalized = hostname.trim().lowercase()
        if (normalized.isBlank()) throw UnknownHostException("Empty hostname")

        // Never override DoH resolver hosts or raw IP literals
        if (normalized == "dns.google" ||
            normalized == "cloudflare-dns.com" ||
            normalized == "localhost" ||
            isIpLiteral(normalized)
        ) {
            return Dns.SYSTEM.lookup(hostname)
        }

        val now = System.currentTimeMillis()
        cache[normalized]?.let { (ts, cachedAddrs) ->
            if (now - ts < CACHE_TTL_MS && cachedAddrs.isNotEmpty()) {
                return cachedAddrs
            }
        }

        val systemAddresses = try {
            Dns.SYSTEM.lookup(hostname)
        } catch (_: UnknownHostException) {
            emptyList()
        }

        val looksBlocked = systemAddresses.isEmpty() || systemAddresses.any { isKnownSinkholeIp(it.hostAddress.orEmpty()) }
        if (!looksBlocked) {
            return preferIpv4(systemAddresses)
        }

        val dohAddresses = queryDoH(normalized)
        if (dohAddresses.isNotEmpty()) {
            val ordered = preferIpv4(dohAddresses)
            cache[normalized] = now to ordered
            return ordered
        }

        val nonSinkholeSystem = systemAddresses.filterNot { isKnownSinkholeIp(it.hostAddress.orEmpty()) }
        if (nonSinkholeSystem.isNotEmpty()) {
            return preferIpv4(nonSinkholeSystem)
        }
        throw UnknownHostException("Unable to resolve host \"$hostname\"")
    }

    /**
     * Checks whether [hostname] needs DNS-over-HTTPS resolution (cached DoH hit,
     * system DNS failure, or known ISP/BTK sinkhole IP).
     */
    fun requiresDoh(hostname: String): Boolean {
        val normalized = hostname.trim().lowercase()
        if (normalized.isBlank() ||
            normalized == "dns.google" ||
            normalized == "cloudflare-dns.com" ||
            normalized == "localhost" ||
            isIpLiteral(normalized)
        ) {
            return false
        }
        val now = System.currentTimeMillis()
        cache[normalized]?.let { (ts, cachedAddrs) ->
            if (now - ts < CACHE_TTL_MS && cachedAddrs.isNotEmpty()) {
                return true
            }
        }
        val systemAddresses = try {
            Dns.SYSTEM.lookup(hostname)
        } catch (_: UnknownHostException) {
            return true
        } catch (_: Exception) {
            return true
        }
        return systemAddresses.isEmpty() || systemAddresses.any { isKnownSinkholeIp(it.hostAddress.orEmpty()) }
    }

    internal fun isKnownSinkholeIp(ip: String): Boolean {
        val clean = ip.trim().lowercase()
        if (clean.isBlank()) return true
        return clean == "0.0.0.0" ||
            clean == "127.0.0.1" ||
            clean == "::" ||
            clean == "::1" ||
            clean.startsWith("195.175.254.") ||
            clean.startsWith("2a01:358:4014:a00:")
    }

    private fun isIpLiteral(host: String): Boolean {
        if (host.contains(':')) return true
        return host.all { it.isDigit() || it == '.' }
    }

    private fun preferIpv4(addresses: List<InetAddress>): List<InetAddress> {
        return addresses.sortedBy { if (it is Inet4Address) 0 else 1 }
    }

    private fun queryDoH(hostname: String): List<InetAddress> {
        val encoded = URLEncoder.encode(hostname, "UTF-8")
        val endpoints = listOf(
            "https://dns.google/resolve?name=$encoded&type=A",
            "https://cloudflare-dns.com/dns-query?name=$encoded&type=A"
        )
        for (url in endpoints) {
            try {
                val req = Request.Builder()
                    .url(url)
                    .header("Accept", "application/dns-json")
                    .build()
                val body = bootstrapClient.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) return@use ""
                    resp.body?.string().orEmpty()
                }
                if (body.isBlank()) continue
                val parsed = parseDohJsonAddresses(body)
                if (parsed.isNotEmpty()) return parsed
            } catch (_: Exception) {
                // Try next DoH endpoint
            }
        }
        return emptyList()
    }

    internal fun parseDohJsonAddresses(json: String): List<InetAddress> {
        return try {
            val root = JsonParser.parseString(json).asJsonObject
            if (root.get("Status")?.asInt != 0) return emptyList()
            val answers = root.getAsJsonArray("Answer") ?: return emptyList()
            val out = mutableListOf<InetAddress>()
            for (elem in answers) {
                if (!elem.isJsonObject) continue
                val obj = elem.asJsonObject
                val type = obj.get("type")?.asInt ?: continue
                if (type != 1 && type != 28) continue // A or AAAA
                val data = obj.get("data")?.asString?.trim().orEmpty()
                if (data.isBlank() || isKnownSinkholeIp(data)) continue
                try {
                    out.add(InetAddress.getByName(data))
                } catch (_: Exception) {
                }
            }
            out
        } catch (_: Exception) {
            emptyList()
        }
    }
}

/**
 * Coroutine-cancellable OkHttp execution helper. Unlike blocking `call.execute()`,
 * cancelling the coroutine (e.g. via `withTimeoutOrNull`) immediately calls `call.cancel()`
 * so dead/slow hosts never block `awaitAll()` past their timeout.
 */
internal suspend fun OkHttpClient.executeCancellable(request: Request): Response =
    suspendCancellableCoroutine { cont ->
        val call = newCall(request)
        cont.invokeOnCancellation {
            runCatching { call.cancel() }
        }
        call.enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                if (cont.isActive) cont.resumeWithException(e)
            }

            override fun onResponse(call: Call, response: Response) {
                if (cont.isActive) {
                    cont.resume(response)
                } else {
                    response.close()
                }
            }
        })
    }
