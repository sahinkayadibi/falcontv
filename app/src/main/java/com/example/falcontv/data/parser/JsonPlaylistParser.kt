package com.example.falcontv.data.parser

import com.example.falcontv.data.model.MediaItem
import com.example.falcontv.data.model.Playlist
import com.example.falcontv.data.model.SiteProvider
import com.google.gson.JsonArray
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import java.util.regex.Pattern

/**
 * Universal Playlist & Site Provider Parser.
 * Supports Cloudstream Repositories, Domino TV Stream Configs, M3U Playlists, and Custom JSON APIs.
 */
class JsonPlaylistParser {

    /**
     * Parses Cloudstream repositories / plugin lists into a list of [SiteProvider] (Extensions).
     */
    fun parseSiteProviders(content: String): List<SiteProvider> {
        val trimmed = content.trim()
        if (!trimmed.startsWith("{") && !trimmed.startsWith("[")) {
            return emptyList()
        }
        val providers = mutableListOf<SiteProvider>()
        try {
            val element = JsonParser.parseString(trimmed)
            val itemsArray = when {
                element.isJsonArray -> element.asJsonArray
                element.isJsonObject -> {
                    val obj = element.asJsonObject
                    when {
                        obj.has("plugins") && obj.get("plugins").isJsonArray -> obj.getAsJsonArray("plugins")
                        obj.has("items") && obj.get("items").isJsonArray -> obj.getAsJsonArray("items")
                        else -> findBestJsonArray(obj)
                    }
                }
                else -> JsonArray()
            }

            for (elem in itemsArray) {
                if (!elem.isJsonObject) continue
                val obj = elem.asJsonObject

                val name = obj.get("name")?.asString ?: obj.get("title")?.asString ?: continue
                val mainUrl = obj.get("url")?.asString
                    ?: obj.get("mainUrl")?.asString
                    ?: obj.get("link")?.asString
                    ?: ""

                val iconUrl = obj.get("iconUrl")?.asString
                    ?: obj.get("posterUrl")?.asString
                    ?: obj.get("poster")?.asString
                    ?: obj.get("logo")?.asString
                    ?: obj.get("image")?.asString
                    ?: ""

                val description = obj.get("description")?.asString ?: ""
                val version = obj.get("version")?.asString ?: "v1"

                if (mainUrl.isNotBlank()) {
                    providers.add(
                        SiteProvider(
                            name = name,
                            mainUrl = mainUrl,
                            iconUrl = iconUrl,
                            description = description,
                            version = version
                        )
                    )
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return providers
    }

    fun parse(content: String, defaultTitle: String = "Falcon TV Listesi"): Playlist {
        val trimmed = content.trim()
        if (trimmed.startsWith("#EXTM3U") || trimmed.contains("#EXTINF:")) {
            return parseM3u(trimmed, defaultTitle)
        }
        if (!trimmed.startsWith("{") && !trimmed.startsWith("[")) {
            return parseFallbackText(trimmed, defaultTitle)
        }

        try {
            val element = JsonParser.parseString(trimmed)
            return when {
                element.isJsonObject -> parseJsonObject(element.asJsonObject, defaultTitle)
                element.isJsonArray -> {
                    val items = parseItemsArray(element.asJsonArray)
                    Playlist(title = defaultTitle, items = items)
                }
                else -> Playlist(title = defaultTitle)
            }
        } catch (e: Exception) {
            e.printStackTrace()
            return parseFallbackText(trimmed, defaultTitle)
        }
    }

    private fun parseJsonObject(obj: JsonObject, defaultTitle: String): Playlist {
        val title = obj.get("name")?.asString
            ?: obj.get("title")?.asString
            ?: defaultTitle

        val description = obj.get("description")?.asString ?: ""
        val itemsArray = findBestJsonArray(obj)
        val items = parseItemsArray(itemsArray)

        return Playlist(
            title = title,
            description = description,
            items = items
        )
    }

    private fun findBestJsonArray(obj: JsonObject): JsonArray {
        val candidateKeys = listOf(
            "plugins", "items", "channels", "movies", "shows", "streams",
            "sources", "results", "data", "metas", "catalogs", "list"
        )

        for (key in candidateKeys) {
            if (obj.has(key) && obj.get(key).isJsonArray) {
                return obj.getAsJsonArray(key)
            }
        }

        var bestArray = JsonArray()
        for ((_, value) in obj.entrySet()) {
            if (value.isJsonArray && value.asJsonArray.size() > bestArray.size()) {
                bestArray = value.asJsonArray
            } else if (value.isJsonObject) {
                val nestedBest = findBestJsonArray(value.asJsonObject)
                if (nestedBest.size() > bestArray.size()) {
                    bestArray = nestedBest
                }
            }
        }
        return bestArray
    }

    private fun parseItemsArray(array: JsonArray): List<MediaItem> {
        val list = mutableListOf<MediaItem>()

        for (elem in array) {
            if (!elem.isJsonObject) continue
            val obj = elem.asJsonObject

            val title = obj.get("name")?.asString
                ?: obj.get("title")?.asString
                ?: obj.get("label")?.asString
                ?: obj.get("show_title")?.asString
                ?: "Yayın ${list.size + 1}"

            val streamUrl = obj.get("url")?.asString
                ?: obj.get("streamUrl")?.asString
                ?: obj.get("pluginUrl")?.asString
                ?: obj.get("link")?.asString
                ?: obj.get("file")?.asString
                ?: obj.get("src")?.asString
                ?: ""

            if (streamUrl.isBlank()) continue

            val posterUrl = obj.get("posterUrl")?.asString
                ?: obj.get("iconUrl")?.asString
                ?: obj.get("poster")?.asString
                ?: obj.get("logo")?.asString
                ?: obj.get("image")?.asString
                ?: obj.get("icon")?.asString
                ?: ""

            val category = when {
                obj.has("category") -> obj.get("category").asString
                obj.has("group") -> obj.get("group").asString
                obj.has("genre") -> obj.get("genre").asString
                obj.has("type") -> obj.get("type").asString
                obj.has("tvTypes") && obj.get("tvTypes").isJsonArray -> {
                    obj.getAsJsonArray("tvTypes").map { it.asString }.joinToString(", ")
                }
                else -> "Canlı TV"
            }

            val description = obj.get("description")?.asString ?: ""

            // Domino TV / Custom Header extraction
            val userAgent = obj.get("user_agent")?.asString ?: obj.get("userAgent")?.asString
            val referer = obj.get("referer")?.asString ?: obj.get("referrer")?.asString
            val origin = obj.get("origin")?.asString

            val headers = mutableMapOf<String, String>()
            if (obj.has("headers") && obj.get("headers").isJsonObject) {
                val headersObj = obj.getAsJsonObject("headers")
                for ((key, value) in headersObj.entrySet()) {
                    if (value.isJsonPrimitive) {
                        headers[key] = value.asString
                    }
                }
            }

            origin?.let { headers["Origin"] = it }
            referer?.let { headers["Referer"] = it }

            list.add(
                MediaItem(
                    title = title,
                    description = description,
                    posterUrl = posterUrl,
                    streamUrl = streamUrl,
                    category = category.ifBlank { "Canlı TV" },
                    headers = headers,
                    userAgent = userAgent,
                    referer = referer,
                    origin = origin
                )
            )
        }
        return list
    }

    private fun parseM3u(m3uContent: String, defaultTitle: String): Playlist {
        val items = mutableListOf<MediaItem>()
        val lines = m3uContent.lines()

        var currentTitle = ""
        var currentLogo = ""
        var currentGroup = "M3U Listesi"

        val logoPattern = Pattern.compile("""tvg-logo="([^"]+)"""")
        val groupPattern = Pattern.compile("""group-title="([^"]+)"""")

        for (line in lines) {
            val trimmed = line.trim()
            if (trimmed.startsWith("#EXTINF:")) {
                val commaIndex = trimmed.lastIndexOf(',')
                currentTitle = if (commaIndex != -1 && commaIndex < trimmed.length - 1) {
                    trimmed.substring(commaIndex + 1).trim()
                } else {
                    "Yayın"
                }

                val logoMatcher = logoPattern.matcher(trimmed)
                currentLogo = if (logoMatcher.find()) logoMatcher.group(1) ?: "" else ""

                val groupMatcher = groupPattern.matcher(trimmed)
                currentGroup = if (groupMatcher.find()) groupMatcher.group(1) ?: "M3U Listesi" else "M3U Listesi"

            } else if (trimmed.isNotBlank() && !trimmed.startsWith("#")) {
                if (currentTitle.isBlank()) currentTitle = "Yayın ${items.size + 1}"
                items.add(
                    MediaItem(
                        title = currentTitle,
                        streamUrl = trimmed,
                        posterUrl = currentLogo,
                        category = currentGroup
                    )
                )
                currentTitle = ""
                currentLogo = ""
                currentGroup = "M3U Listesi"
            }
        }

        return Playlist(title = defaultTitle, items = items)
    }

    private fun parseFallbackText(text: String, defaultTitle: String): Playlist {
        val items = mutableListOf<MediaItem>()
        val urlPattern = Pattern.compile("""(https?://[^\s"<>]+)""")
        val matcher = urlPattern.matcher(text)

        var count = 1
        while (matcher.find()) {
            val url = matcher.group(1) ?: continue
            items.add(
                MediaItem(
                    title = "Bağlantı #$count",
                    streamUrl = url,
                    category = "Dış Bağlantılar"
                )
            )
            count++
        }
        return Playlist(title = defaultTitle, items = items)
    }
}
