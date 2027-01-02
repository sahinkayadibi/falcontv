package com.example.falcontv.data.model

import java.util.UUID

/**
 * Represents Smart Signs (Akıllı İşaretler: Yaş Sınırları ve İçerik Uyarıları)
 */
enum class SmartSign(
    val code: String,
    val label: String,
    val isAge: Boolean
) {
    GENERAL("G", "Genel İzleyici", true),
    AGE_6("6+", "6+", true),
    AGE_7("7+", "7+", true),
    AGE_10("10+", "10+", true),
    AGE_13("13+", "13+", true),
    AGE_16("16+", "16+", true),
    AGE_18("18+", "18+", true),

    VIOLENCE_FEAR("VF", "Şiddet / Korku", false),
    NEGATIVE_EXAMPLE("NE", "Olumsuz Örnek", false),
    SEXUAL_CONTENT("SC", "Cinsellik", false);

    companion object {
        fun parseAgeRating(raw: String?): SmartSign? {
            if (raw.isNullOrBlank()) return null
            val clean = raw.trim().uppercase()
            return when {
                clean == "GENEL" || clean == "G" || clean == "0+" || clean == "ALL" || clean == "APPROVED" || clean == "GENEL İZLEYİCİ" -> GENERAL
                clean.startsWith("6") -> AGE_6
                clean.startsWith("7") || clean == "PG" -> AGE_7
                clean.startsWith("10") -> AGE_10
                clean.startsWith("13") || clean == "PG-13" || clean == "TV-14" -> AGE_13
                clean.startsWith("16") -> AGE_16
                clean.startsWith("18") || clean == "R" || clean == "NC-17" || clean == "TV-MA" -> AGE_18
                else -> null
            }
        }

        fun parseContentWarning(raw: String?): SmartSign? {
            if (raw.isNullOrBlank()) return null
            val clean = raw.trim().lowercase()
            return when {
                clean.contains("şiddet") || clean.contains("siddet") || clean.contains("korku") || clean.contains("violence") || clean.contains("horror") -> VIOLENCE_FEAR
                clean.contains("olumsuz") || clean.contains("negative") || clean.contains("örnek") -> NEGATIVE_EXAMPLE
                clean.contains("cinsellik") || clean.contains("cinsel") || clean.contains("sex") || clean.contains("nudity") -> SEXUAL_CONTENT
                else -> null
            }
        }
    }
}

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
    val isCustom: Boolean = false,
    val isRemoteDefault: Boolean = false
) {
    fun sanitized(): SiteProvider = SiteProvider(
        id = safeString(id).ifBlank { UUID.randomUUID().toString() },
        name = safeString(name),
        mainUrl = safeString(mainUrl),
        iconUrl = safeString(iconUrl),
        description = safeString(description),
        version = safeString(version).ifBlank { "v1" },
        language = safeString(language).ifBlank { "TR" },
        isEnabled = isEnabled,
        isCustom = isCustom,
        isRemoteDefault = isRemoteDefault
    )
}

/**
 * Represents a Movie, Series, or Anime item fetched from a Site Provider's catalog.
 */
data class ContentItem(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val posterUrl: String = "",
    val backdropUrl: String? = null,
    val logoUrl: String? = null,
    val detailUrl: String,
    val category: String = "Genel",
    val providerName: String = "",
    val year: String = "",
    val rating: String = "",
    val genreIds: List<Int>? = null,
    val platforms: List<String>? = null,
    val platformLogoUrl: String? = null,
    val isPlatformLogoSquare: Boolean = false,
    val overview: String? = null,
    val isAdult: Boolean = false,
    val ageRating: String? = null,
    val originalTitle: String? = null
) {
    val safeAgeRating: String
        get() = ageRating.orEmpty()

    fun sanitized(): ContentItem = ContentItem(
        id = safeString(id).ifBlank { UUID.randomUUID().toString() },
        title = safeString(title),
        posterUrl = safeString(posterUrl),
        backdropUrl = backdropUrl,
        logoUrl = logoUrl,
        detailUrl = safeString(detailUrl),
        category = safeString(category).ifBlank { "Genel" },
        providerName = safeString(providerName),
        year = safeString(year),
        rating = safeString(rating),
        genreIds = safeNullableList(genreIds),
        platforms = safeNullableList(platforms),
        platformLogoUrl = platformLogoUrl,
        isPlatformLogoSquare = isPlatformLogoSquare,
        overview = overview,
        isAdult = isAdult,
        ageRating = ageRating?.trim()?.takeIf { it.isNotBlank() },
        originalTitle = originalTitle?.trim()?.takeIf { it.isNotBlank() }
    )
}

data class CastMember(
    val name: String,
    val character: String,
    val imageUrl: String,
    val personId: Int = 0
)

data class ContentCollection(
    val id: Int,
    val name: String,
    val posterUrl: String = "",
    val backdropUrl: String = "",
    val currentMovieTmdbId: Int = 0,
    val items: List<ContentItem> = emptyList()
)

/**
 * Represents detailed information for a movie/series including episode list.
 */
data class ContentDetail(
    val title: String,
    val originalTitle: String = "",
    val posterUrl: String = "",
    val backdropUrl: String? = null,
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
    val imdbId: String? = null,
    val tmdbId: Int? = null,
    val imdbRating: String? = null,
    val tmdbVoteAverage: Double? = null,
    val tmdbVoteCount: Int? = null,
    val tmdbRating: String = "%89",
    val ageRating: String? = null,
    val providerName: String = "",
    val contentWarnings: List<SmartSign> = emptyList(),
    val genres: List<String> = listOf("Tarih", "Dram", "Aksiyon", "Savaş"),
    val trailerUrl: String = "",
    val logoUrl: String? = null,
    val platformLogoUrl: String? = null,
    val isPlatformLogoSquare: Boolean = false,
    val similarItems: List<ContentItem> = emptyList(),
    val collection: ContentCollection? = null
) {
    val safeAgeRating: String
        get() = ageRating.orEmpty()

    fun getSmartSigns(): List<SmartSign> {
        val result = mutableListOf<SmartSign>()
        SmartSign.parseAgeRating(safeAgeRating)?.let { result.add(it) }
        safeList(contentWarnings).forEach { warning ->
            if (warning !in result) {
                result.add(warning)
            }
        }
        return result
    }
}

private fun safeString(value: String?): String = value.orEmpty()

private fun <T> safeList(value: List<T?>?): List<T> = value?.filterNotNull().orEmpty()

private fun <T> safeNullableList(value: List<T?>?): List<T>? = value?.filterNotNull()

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
