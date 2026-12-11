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
    val providerName: String = "",
    val year: String = ""
)

data class CastMember(
    val name: String,
    val character: String,
    val imageUrl: String
)

/**
 * Represents detailed information for a movie/series including episode list.
 */
data class ContentDetail(
    val title: String,
    val posterUrl: String = "",
    val backdropUrl: String = "",
    val description: String = "",
    val category: String = "Savaş & Politika • Dram",
    val year: String = "2024",
    val duration: String = "2s 40dk",
    val director: String = "Eyüp Gökhan Özekin",
    val status: String = "Devam Ediyor",
    val country: String = "Türkiye",
    val episodes: List<Episode> = emptyList(),
    val cast: List<CastMember> = emptyList()
)

/**
 * Represents a single episode or movie stream link.
 */
data class Episode(
    val title: String,
    val url: String,
    val episodeCode: String = "S1 B1",
    val duration: String = "2s 42dk",
    val airDate: String = "27 Şubat 2024",
    val thumbnailUrl: String = ""
)
