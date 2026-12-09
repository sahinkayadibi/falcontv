package com.example.falcontv.data.model

import java.util.UUID

/**
 * Represents a Site Provider / Extension (e.g. Anizm, AsyaAnimeleri, AsyaDizi).
 */
data class SiteProvider(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val mainUrl: String,
    val iconUrl: String = "",
    val description: String = "",
    val version: String = "v1",
    val language: String = "TR",
    val isEnabled: Boolean = true
)

/**
 * Represents a Movie, Series, or Anime item fetched from a Site Provider's catalog.
 */
data class ContentItem(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val posterUrl: String = "",
    val detailUrl: String,
    val category: String = "Genel",
    val providerName: String = ""
)

/**
 * Represents detailed information for a movie/series including episode list.
 */
data class ContentDetail(
    val title: String,
    val posterUrl: String = "",
    val description: String = "",
    val episodes: List<Episode> = emptyList()
)

/**
 * Represents a single episode or movie stream link.
 */
data class Episode(
    val title: String,
    val url: String
)
