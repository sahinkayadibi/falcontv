package com.example.falcontv.data.scraper

import android.util.Log
import androidx.media3.common.PlaybackException
import androidx.media3.datasource.HttpDataSource
import com.example.falcontv.data.model.MediaItem
import java.io.InterruptedIOException
import java.net.SocketTimeoutException
import java.net.URI
import java.util.Locale
import java.util.concurrent.TimeoutException

data class NormalizedPlaybackHeaders(
    val userAgent: String,
    val referer: String?,
    val origin: String?,
    val cookie: String?,
    val requestHeaders: Map<String, String>
)

object StreamPlaybackUtils {

    const val LOG_TAG = "FalconStream"

    const val DEFAULT_USER_AGENT =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/130.0.0.0 Safari/537.36"

    private val HTTP_CODE_IN_MESSAGE_REGEX = Regex("""\bHTTP\s+(\d{3})\b""", RegexOption.IGNORE_CASE)

    fun extractOrigin(url: String?): String? {
        val trimmed = url?.trim().orEmpty()
        if (trimmed.isBlank()) return null
        return try {
            val uri = URI(trimmed)
            val host = uri.host?.takeIf { it.isNotBlank() } ?: return null
            val scheme = uri.scheme?.takeIf { it.equals("http", true) || it.equals("https", true) } ?: "https"
            val port = if (uri.port > 0 && uri.port != 80 && uri.port != 443) ":${uri.port}" else ""
            "$scheme://$host$port"
        } catch (_: Exception) {
            null
        }
    }

    fun extractHost(url: String?): String {
        val trimmed = url?.trim().orEmpty()
        if (trimmed.isBlank()) return "(none)"
        return try {
            URI(trimmed).host?.lowercase(Locale.ROOT)?.takeIf { it.isNotBlank() }
                ?: trimmed.substringAfter("://", trimmed).substringBefore('/').substringBefore('?').ifBlank { "(none)" }
        } catch (_: Exception) {
            trimmed.substringAfter("://", trimmed).substringBefore('/').substringBefore('?').ifBlank { "(none)" }
        }
    }

    fun normalizeHeaders(
        referer: String? = null,
        origin: String? = null,
        userAgent: String? = null,
        cookie: String? = null,
        extraHeaders: Map<String, String> = emptyMap(),
        fallbackUserAgent: String = DEFAULT_USER_AGENT
    ): NormalizedPlaybackHeaders {
        var headerUa: String? = null
        var headerReferer: String? = null
        var headerOrigin: String? = null
        var headerCookie: String? = null
        val extras = LinkedHashMap<String, String>()

        for ((rawKey, rawVal) in extraHeaders) {
            val key = rawKey.trim()
            val value = rawVal.trim()
            if (key.isBlank() || value.isBlank()) continue
            when (key.lowercase(Locale.ROOT)) {
                "user-agent" -> if (headerUa == null) headerUa = value
                "referer", "referrer" -> if (headerReferer == null) headerReferer = value
                "origin" -> if (headerOrigin == null) headerOrigin = value
                "cookie" -> headerCookie = mergeCookieHeaders(headerCookie, value)
                else -> extras[key] = value
            }
        }

        val effectiveUa = userAgent?.trim()?.takeIf { it.isNotBlank() }
            ?: headerUa
            ?: fallbackUserAgent
        val effectiveReferer = referer?.trim()?.takeIf { it.isNotBlank() }
            ?: headerReferer
        val effectiveOrigin = origin?.trim()?.takeIf { it.isNotBlank() }
            ?: headerOrigin
            ?: extractOrigin(effectiveReferer)
        val effectiveCookie = mergeCookieHeaders(cookie?.trim(), headerCookie)

        val requestHeaders = LinkedHashMap<String, String>()
        requestHeaders["User-Agent"] = effectiveUa
        if (!effectiveReferer.isNullOrBlank()) {
            requestHeaders["Referer"] = effectiveReferer
        }
        if (!effectiveOrigin.isNullOrBlank()) {
            requestHeaders["Origin"] = effectiveOrigin
        }
        if (!effectiveCookie.isNullOrBlank()) {
            requestHeaders["Cookie"] = effectiveCookie
        }
        extras.forEach { (k, v) -> requestHeaders[k] = v }

        return NormalizedPlaybackHeaders(
            userAgent = effectiveUa,
            referer = effectiveReferer,
            origin = effectiveOrigin,
            cookie = effectiveCookie,
            requestHeaders = requestHeaders
        )
    }

    fun normalizeHeadersForMediaItem(
        item: MediaItem,
        fallbackUserAgent: String = DEFAULT_USER_AGENT
    ): NormalizedPlaybackHeaders {
        return normalizeHeaders(
            referer = item.referer,
            origin = item.origin,
            userAgent = item.userAgent,
            cookie = null,
            extraHeaders = item.headers,
            fallbackUserAgent = fallbackUserAgent
        )
    }

    fun mergeCookieHeaders(primary: String?, secondary: String?): String? {
        val parts = LinkedHashMap<String, String>()
        fun ingest(raw: String?) {
            if (raw.isNullOrBlank()) return
            raw.split(';').forEach { segment ->
                val trimmed = segment.trim()
                if (trimmed.isBlank()) return@forEach
                val eq = trimmed.indexOf('=')
                if (eq > 0) {
                    val name = trimmed.substring(0, eq).trim()
                    if (name.isNotBlank()) {
                        parts.putIfAbsent(name, trimmed)
                    }
                } else {
                    parts.putIfAbsent(trimmed, trimmed)
                }
            }
        }
        ingest(primary)
        ingest(secondary)
        return parts.values.joinToString("; ").takeIf { it.isNotBlank() }
    }

    fun extractHttpStatusCode(error: Throwable?): Int? {
        if (error == null) return null
        val invalidCode = generateSequence(error) { it.cause }
            .filterIsInstance<HttpDataSource.InvalidResponseCodeException>()
            .firstOrNull()
        if (invalidCode != null) {
            return invalidCode.responseCode
        }
        val msg = generateSequence(error) { it.cause }
            .mapNotNull { it.message }
            .firstOrNull { HTTP_CODE_IN_MESSAGE_REGEX.containsMatchIn(it) }
        if (msg != null) {
            return HTTP_CODE_IN_MESSAGE_REGEX.find(msg)?.groupValues?.getOrNull(1)?.toIntOrNull()
        }
        return null
    }

    fun isTimeoutFailure(error: Throwable?): Boolean {
        if (error == null) return false
        if (error is PlaybackException &&
            error.errorCode == PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT
        ) {
            return true
        }
        return generateSequence(error) { it.cause }.any { cause ->
            cause is SocketTimeoutException ||
                cause is TimeoutException ||
                (cause is InterruptedIOException &&
                    cause.message?.contains("timeout", ignoreCase = true) == true) ||
                cause.message?.contains("zaman aşımı", ignoreCase = true) == true ||
                cause.message?.contains("timed out", ignoreCase = true) == true ||
                cause.message?.contains("timeout", ignoreCase = true) == true
        }
    }

    fun shouldRefreshCachedStream(httpStatusCode: Int?, isTimeout: Boolean): Boolean {
        return httpStatusCode == 403 || httpStatusCode == 410 || isTimeout
    }

    fun describeFailureReason(error: Throwable?, explicitHttpCode: Int? = null): String {
        val code = explicitHttpCode ?: extractHttpStatusCode(error)
        if (code != null) {
            return "HTTP $code"
        }
        if (error == null) return "UnknownError"

        val chain = generateSequence(error) { it.cause }.toList()
        val socketTimeout = chain.firstOrNull { it is SocketTimeoutException }
        if (socketTimeout != null) {
            return "SocketTimeoutException(${socketTimeout.message.orEmpty().take(80)})"
        }
        val httpEx = chain.firstOrNull { it is HttpDataSource.HttpDataSourceException }
        if (httpEx != null) {
            val root = chain.last()
            val rootName = root.javaClass.simpleName
            return "${httpEx.javaClass.simpleName}[$rootName]"
        }
        if (error is PlaybackException) {
            val root = chain.last()
            val rootLabel = if (root === error) "" else "/${root.javaClass.simpleName}"
            return "PlaybackException(${error.errorCodeName}$rootLabel)"
        }
        val root = chain.last()
        val detail = root.message?.trim()?.take(120).orEmpty()
        return if (detail.isNotBlank()) {
            "${root.javaClass.simpleName}: $detail"
        } else {
            root.javaClass.simpleName
        }
    }

    fun logSourceFailure(
        stage: String,
        sourceLabel: String,
        targetUrl: String?,
        referer: String?,
        error: Throwable?,
        explicitHttpCode: Int? = null,
        extraDetail: String? = null
    ) {
        val reason = describeFailureReason(error, explicitHttpCode)
        val host = extractHost(targetUrl)
        val ref = referer?.trim()?.takeIf { it.isNotBlank() } ?: "(none)"
        val suffix = extraDetail?.takeIf { it.isNotBlank() }?.let { " | $it" }.orEmpty()
        val message = "stage=$stage | source=$sourceLabel | reason=$reason | host=$host | referer=$ref$suffix"
        runCatching { Log.w(LOG_TAG, message) }
    }
}
