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
    val isEnabled: Boolean = true,
    val isCustom: Boolean = false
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
    val year: String = "",
    val rating: String = "",
    val genreIds: List<Int>? = null,
    val platforms: List<String>? = null
)

data class CastMember(
    val name: String,
    val character: String,
    val imageUrl: String,
    val personId: Int = 0
)

/**
 * Represents detailed information for a movie/series including episode list.
 */
data class ContentDetail(
    val title: String,
    val originalTitle: String = "",
    val posterUrl: String = "",
    val backdropUrl: String = "",
    val description: String = "",
    val category: String = "Savaş & Politika • Dram",
    val year: String = "2024",
    val duration: String = "2s 40dk",
    val director: String = "Eyüp Gökhan Özekin",
    val status: String = "Devam Ediyor",
    val country: String = "Türkiye",
    val isSeries: Boolean = false,
    val episodes: List<Episode> = emptyList(),
    val cast: List<CastMember> = emptyList(),
    val imdbRating: String = "8.6",
    val tmdbRating: String = "%89",
    val ageRating: String = "16+",
    val genres: List<String> = listOf("Tarih", "Dram", "Aksiyon", "Savaş"),
    val trailerUrl: String = "",
    val logoUrl: String? = null,
    val similarItems: List<ContentItem> = emptyList()
)

/**
 * Represents a single episode or movie stream link.
 */
data class Episode(
    val title: String,
    val url: String,
    val episodeCode: String = "",
    val duration: String = "2s 42dk",
    val airDate: String = "2024",
    val thumbnailUrl: String = "",
    val voteAverage: Double = 0.0
)
