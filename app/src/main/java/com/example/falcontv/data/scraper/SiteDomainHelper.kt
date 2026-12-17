package com.example.falcontv.data.scraper

import java.util.Locale
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

/**
 * Normalizes site URLs, applies quick TLD/extension swaps (e.g. ".nl" -> ".ws", ".pw", ".life"),
 * derives clean provider names from user-entered URLs, and validates safe mirror redirects.
 */
object SiteDomainHelper {

    private val TWO_PART_TLDS = setOf(
        "com.tr", "net.tr", "org.tr", "gen.tr", "web.tr", "tv.tr",
        "co.uk", "org.uk", "com.br", "com.au", "co.jp", "com.mx"
    )

    private val TLD_ONLY_REGEX = Regex("""^\.?([a-zA-Z]{2,12}(?:\.[a-zA-Z]{2,6})?)$""")

    fun normalizeSiteUrl(rawInput: String): String? {
        val trimmed = rawInput.trim()
        if (trimmed.isBlank()) return null

        val withScheme = when {
            trimmed.startsWith("http://", ignoreCase = true) ||
                trimmed.startsWith("https://", ignoreCase = true) -> trimmed
            else -> "https://$trimmed"
        }

        val parsed = withScheme.toHttpUrlOrNull() ?: return null
        val host = parsed.host.lowercase(Locale.ROOT)
        if (!host.contains('.') || host.startsWith('.') || host.endsWith('.')) return null

        // Preserve full path & query when user enters a direct M3U / M3U8 / Xtream / JSON playlist URL
        if (isDirectPlaylistUrl(withScheme)) {
            return parsed.toString()
        }

        val portPart = if ((parsed.scheme == "http" && parsed.port == 80) ||
            (parsed.scheme == "https" && parsed.port == 443)
        ) {
            ""
        } else {
            ":${parsed.port}"
        }
        return "${parsed.scheme}://$host$portPart"
    }

    /**
     * Supports BOTH:
     * - Extension-only input: ".ws", "ws", ".pw", ".life", ".com.tr" -> swaps only the TLD of [currentUrl]
     * - Full domain/URL input: "hdfilmcehennemi.ws", "https://www.dizibox.pw/" -> replaces the whole origin
     */
    fun applyDomainOrTldUpdate(currentUrl: String, userInput: String): String? {
        val trimmed = userInput.trim()
        if (trimmed.isBlank()) return null

        val isTldOnly = !trimmed.contains("://") &&
            !trimmed.contains('/') &&
            isExtensionOnlyInput(trimmed)

        if (isTldOnly) {
            val baseParsed = normalizeSiteUrl(currentUrl)?.toHttpUrlOrNull() ?: return null
            val newTld = trimmed.trimStart('.').lowercase(Locale.ROOT)
            val hostWithoutTld = stripTldFromHost(baseParsed.host.lowercase(Locale.ROOT))
                ?: return null
            return "${baseParsed.scheme}://$hostWithoutTld.$newTld"
        }

        return normalizeSiteUrl(trimmed)
    }

    private fun isExtensionOnlyInput(trimmed: String): Boolean {
        if (trimmed.startsWith(".")) {
            val afterDot = trimmed.drop(1)
            return TLD_ONLY_REGEX.matches(afterDot) && afterDot.count { it == '.' } <= 1
        }
        val lower = trimmed.lowercase(Locale.ROOT)
        if (lower in TWO_PART_TLDS) return true
        // Single alphabetic token without any dot (e.g. "ws", "pw", "life", "org", "net", "com")
        return !lower.contains('.') && lower.length in 2..10 && lower.all { it in 'a'..'z' }
    }

    private fun stripTldFromHost(host: String): String? {
        val parts = host.split('.').filter { it.isNotBlank() }
        if (parts.size < 2) return null
        val lastTwo = parts.takeLast(2).joinToString(".")
        return if (parts.size >= 3 && lastTwo in TWO_PART_TLDS) {
            parts.dropLast(2).joinToString(".")
        } else {
            parts.dropLast(1).joinToString(".")
        }
    }

    fun deriveSiteName(siteUrl: String): String {
        val parsed = normalizeSiteUrl(siteUrl)?.toHttpUrlOrNull() ?: return "Özel Site"
        val cleanHost = parsed.host.lowercase(Locale.ROOT)
            .removePrefix("www.")
            .removePrefix("m.")
        val base = stripTldFromHost(cleanHost)?.substringAfterLast('.') ?: cleanHost.substringBefore('.')
        if (base.isBlank()) return "Özel Site"
        return base.replaceFirstChar { ch ->
            if (ch.isLowerCase()) ch.titlecase(Locale.ROOT) else ch.toString()
        }
    }

    fun extractHostDisplay(siteUrl: String): String {
        val parsed = normalizeSiteUrl(siteUrl)?.toHttpUrlOrNull()
        return parsed?.host?.removePrefix("www.") ?: siteUrl.removePrefix("https://").removePrefix("http://").trimEnd('/')
    }

    /**
     * Checks whether an HTTP 301/302 redirect moved a site to a new TLD/mirror for the SAME brand
     * (e.g. hdfilmcehennemi.nl -> hdfilmcehennemi.ws, dizibox.live -> dizibox.pw).
     * Rejects redirects to unrelated domains (CDNs, Cloudflare, ads, login portals).
     */
    fun shouldAutoAdoptRedirect(requestedUrl: String, finalUrl: String): String? {
        val reqParsed = requestedUrl.toHttpUrlOrNull() ?: return null
        val finParsed = finalUrl.toHttpUrlOrNull() ?: return null
        val reqHost = reqParsed.host.lowercase(Locale.ROOT)
        val finHost = finParsed.host.lowercase(Locale.ROOT)
        if (reqHost == finHost) return null

        val reqCore = extractBrandCore(reqHost) ?: return null
        val finCore = extractBrandCore(finHost) ?: return null
        if (reqCore.length < 4 || finCore.length < 4) return null

        // Same brand core (allowing trailing mirror digits like dizipal752 -> dizipal753)
        val reqAlpha = reqCore.filter { it.isLetter() }
        val finAlpha = finCore.filter { it.isLetter() }
        if (reqAlpha.length < 4 || reqAlpha != finAlpha) return null

        return "${finParsed.scheme}://$finHost"
    }

    private fun extractBrandCore(host: String): String? {
        val clean = host.removePrefix("www.").removePrefix("m.")
        val withoutTld = stripTldFromHost(clean) ?: return null
        return withoutTld.substringAfterLast('.').ifBlank { null }
    }

    /**
     * Returns true when [url] points to an M3U / M3U8 / Xtream / JSON playlist file or local file.
     */
    fun isDirectPlaylistUrl(url: String): Boolean {
        val trimmed = url.trim().lowercase(Locale.ROOT)
        return trimmed.startsWith("file://") ||
            trimmed == "local_json" ||
            trimmed.contains(".m3u") ||
            trimmed.contains(".json") ||
            isXtreamM3uUrl(trimmed)
    }

    fun isXtreamM3uUrl(url: String): Boolean {
        val trimmed = url.trim().lowercase(Locale.ROOT)
        return (trimmed.contains("/get.php?") && trimmed.contains("username=")) ||
            trimmed.contains("type=m3u")
    }

    /**
     * Returns true when [url] is an unresolved Cloudstream `.cs3` binary (or GitHub raw link
     * that is NOT a direct M3U/JSON playlist), meaning it cannot be scraped directly as a website.
     */
    fun isUnresolvedPluginBinaryUrl(url: String): Boolean {
        val trimmed = url.trim()
        if (trimmed.isBlank()) return true
        if (trimmed.endsWith(".cs3", ignoreCase = true)) return true
        val host = extractHostDisplay(trimmed).lowercase(Locale.ROOT)
        if (host.contains("githubusercontent.com") || host == "github.com") {
            return !isDirectPlaylistUrl(trimmed)
        }
        return false
    }
}
