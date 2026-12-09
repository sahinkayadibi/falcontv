package com.example.falcontv.providers

data class SearchResponse(
    val title: String,
    val url: String,
    val posterUrl: String? = null
)

data class MovieDetails(
    val title: String,
    val description: String,
    val posterUrl: String? = null,
    val videoLinks: List<VideoLink>
)

data class VideoLink(
    val name: String,
    val url: String,
    val isM3u8: Boolean = true
)
