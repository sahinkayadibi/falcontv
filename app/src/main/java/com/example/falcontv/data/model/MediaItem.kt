package com.example.falcontv.data.model

import java.util.UUID

/**
 * External subtitle track (WebVTT / SRT) associated with a stream.
 */
data class SubtitleTrack(
    val url: String,
    val label: String,
    val language: String = "tr",
    val mimeType: String? = null
)

/**
 * Alternative video/language source option extracted from the provider page
 * (e.g. Türkçe Dublaj vs Türkçe Altyazılı vs Çift Dil on HDFilmCehennemi).
 */
data class StreamSourceOption(
    val id: String,
    val label: String,
    val languageLabel: String,
    val embedUrl: String,
    val referer: String? = null,
    val providerName: String = "",
    val isEpisodePage: Boolean = false
)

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
    val origin: String? = null,
    val subtitles: List<SubtitleTrack> = emptyList(),
    val sourceOptions: List<StreamSourceOption> = emptyList(),
    val activeSourceId: String? = null,
    val audioTrackHints: List<String> = emptyList(),
    val startPositionMs: Long = 0L,
    val sourcePageUrl: String? = null,
    val isFromCache: Boolean = false
)

/**
 * Represents a collection of media items loaded from a JSON playlist or source.
 */
data class Playlist(
    val title: String = "Falcon TV Playlist",
    val description: String = "",
    val items: List<MediaItem> = emptyList()
)
