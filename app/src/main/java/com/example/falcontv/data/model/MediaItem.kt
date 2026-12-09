package com.example.falcontv.data.model

import java.util.UUID

/**
 * Represents a playable media item (Movie, Live TV Channel, Episode, etc.)
 */
data class MediaItem(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val description: String = "",
    val posterUrl: String = "",
    val streamUrl: String,
    val category: String = "Genel",
    val headers: Map<String, String> = emptyMap(),
    val userAgent: String? = null,
    val referer: String? = null,
    val origin: String? = null
)

/**
 * Represents a collection of media items loaded from a JSON playlist or source.
 */
data class Playlist(
    val title: String = "Falcon TV Playlist",
    val description: String = "",
    val items: List<MediaItem> = emptyList()
)
