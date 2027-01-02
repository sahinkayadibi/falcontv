package com.example.falcontv.data.tmdb

import com.example.falcontv.data.model.ContentItem
import com.example.falcontv.data.model.DiscoveryCatalogs
import com.example.falcontv.data.model.PlatformLogoInfo
import com.example.falcontv.data.model.buildPlatformLogoInfo
import com.example.falcontv.data.model.getPlatformTransparentLogoRes
import com.google.gson.annotations.SerializedName


fun extractYoutubeVideoId(keyOrUrl: String?): String? {
    if (keyOrUrl.isNullOrBlank()) return null
    val k = keyOrUrl.trim()
    if (k.length == 11 && k.matches(Regex("^[a-zA-Z0-9_-]{11}$"))) {
        return k
    }
    val regex = Regex("(?:youtube\\.com\\/(?:[^/]+\\/.+\\/|(?:v|e(?:mbed)?)\\/|.*[?&]v=)|youtu\\.be\\/|youtube\\.com\\/shorts\\/)([^\"&?/\\s]{11})")
    val match = regex.find(k)
    return match?.groupValues?.get(1) ?: if (k.matches(Regex("^[a-zA-Z0-9_-]+$"))) k else null
}

fun findBestYoutubeTrailerKey(videos: TmdbVideos?): String? {
    val ytVideos = videos?.results?.filter { it.site.equals("YouTube", ignoreCase = true) && !it.key.isNullOrBlank() } ?: return null
    
    fun findForType(type: String): String? {
        val typeVideos = ytVideos.filter { it.type.equals(type, ignoreCase = true) }
        val trVideo = typeVideos.firstOrNull { it.iso6391.equals("tr", ignoreCase = true) }
        if (trVideo != null) return extractYoutubeVideoId(trVideo.key)
        val enVideo = typeVideos.firstOrNull { it.iso6391.equals("en", ignoreCase = true) }
        if (enVideo != null) return extractYoutubeVideoId(enVideo.key)
        return extractYoutubeVideoId(typeVideos.firstOrNull()?.key)
    }

    findForType("Trailer")?.let { return it }
    findForType("Teaser")?.let { return it }
    
    val anyTr = ytVideos.firstOrNull { it.iso6391.equals("tr", ignoreCase = true) }
    if (anyTr != null) return extractYoutubeVideoId(anyTr.key)
    
    return extractYoutubeVideoId(ytVideos.firstOrNull()?.key)
}

data class TmdbResponse<T>(
    @SerializedName("page") val page: Int,
    @SerializedName("results") val results: List<T>,
    @SerializedName("total_pages") val totalPages: Int,
    @SerializedName("total_results") val totalResults: Int
)

data class TmdbGenre(
    @SerializedName("id") val id: Int,
    @SerializedName("name") val name: String
)

data class TmdbCastMember(
    @SerializedName("id") val id: Int = 0,
    @SerializedName("name") val name: String,
    @SerializedName("character") val character: String?,
    @SerializedName("profile_path") val profilePath: String?
) {
    val fullProfileUrl: String
        get() = if (profilePath != null) "https://image.tmdb.org/t/p/w185$profilePath" else ""
}

data class TmdbCredits(
    @SerializedName("cast") val cast: List<TmdbCastMember>?
)

data class TmdbMovie(
    @SerializedName("id") val id: Int,
    @SerializedName("title") val title: String,
    @SerializedName("original_title") val originalTitle: String? = null,
    @SerializedName("overview") val overview: String?,
    @SerializedName("poster_path") val posterPath: String?,
    @SerializedName("backdrop_path") val backdropPath: String?,
    @SerializedName("release_date") val releaseDate: String?,
    @SerializedName("vote_average") val voteAverage: Double,
    @SerializedName("vote_count") val voteCount: Int = 0,
    @SerializedName("popularity") val popularity: Double = 0.0,
    @SerializedName("original_language") val originalLanguage: String? = null,
    @SerializedName("origin_country") val originCountry: List<String>? = null,
    @SerializedName("genre_ids") val genreIds: List<Int>? = null,
    @SerializedName("adult") val adult: Boolean = false
) {
    val fullPosterUrl: String
        get() = if (posterPath != null) "https://image.tmdb.org/t/p/w500$posterPath" else ""

    val fullBackdropUrl: String
        get() = if (backdropPath != null) "https://image.tmdb.org/t/p/w1280$backdropPath" else ""

    val releaseYear: String
        get() = releaseDate?.take(4) ?: ""
}

data class TmdbTvShow(
    @SerializedName("id") val id: Int,
    @SerializedName("name") val name: String,
    @SerializedName("original_name") val originalName: String? = null,
    @SerializedName("overview") val overview: String?,
    @SerializedName("poster_path") val posterPath: String?,
    @SerializedName("backdrop_path") val backdropPath: String?,
    @SerializedName("first_air_date") val firstAirDate: String?,
    @SerializedName("vote_average") val voteAverage: Double,
    @SerializedName("vote_count") val voteCount: Int = 0,
    @SerializedName("popularity") val popularity: Double = 0.0,
    @SerializedName("original_language") val originalLanguage: String? = null,
    @SerializedName("origin_country") val originCountry: List<String>? = null,
    @SerializedName("genre_ids") val genreIds: List<Int>? = null,
    @SerializedName("adult") val adult: Boolean = false
) {
    val fullPosterUrl: String
        get() = if (posterPath != null) "https://image.tmdb.org/t/p/w500$posterPath" else ""

    val fullBackdropUrl: String
        get() = if (backdropPath != null) "https://image.tmdb.org/t/p/w1280$backdropPath" else ""

    val releaseYear: String
        get() = firstAirDate?.take(4) ?: ""
}

data class TmdbVideo(
    @SerializedName("id") val id: String?,
    @SerializedName("key") val key: String?,
    @SerializedName("name") val name: String?,
    @SerializedName("site") val site: String?,
    @SerializedName("type") val type: String?,
    @SerializedName("iso_639_1") val iso6391: String? = null
)

data class TmdbVideos(
    @SerializedName("results") val results: List<TmdbVideo>?
)

data class TmdbImageItem(
    @SerializedName("file_path") val filePath: String?,
    @SerializedName("iso_639_1") val iso6391: String?,
    @SerializedName("aspect_ratio") val aspectRatio: Double? = null,
    @SerializedName("height") val height: Int? = null,
    @SerializedName("width") val width: Int? = null
) {
    val fullLogoUrl: String
        get() = if (!filePath.isNullOrBlank()) "https://image.tmdb.org/t/p/w500$filePath" else ""
}

data class TmdbImages(
    @SerializedName("logos") val logos: List<TmdbImageItem>? = null
) {
    val bestLogoUrl: String?
        get() {
            val validLogos = logos.orEmpty().filter { logo ->
                val path = logo.filePath.orEmpty()
                path.isNotBlank() && !path.endsWith(".svg", ignoreCase = true)
            }
            if (validLogos.isEmpty()) return null

            val trLogo = validLogos.firstOrNull { it.iso6391.equals("tr", ignoreCase = true) }
            if (trLogo != null) return trLogo.fullLogoUrl

            val enLogo = validLogos.firstOrNull { it.iso6391.equals("en", ignoreCase = true) }
            if (enLogo != null) return enLogo.fullLogoUrl

            val nullLogo = validLogos.firstOrNull { it.iso6391.isNullOrBlank() }
            if (nullLogo != null) return nullLogo.fullLogoUrl

            return validLogos.firstOrNull()?.fullLogoUrl
        }
}

data class TmdbNetwork(
    @SerializedName("id") val id: Int = 0,
    @SerializedName("name") val name: String? = null,
    @SerializedName("logo_path") val logoPath: String? = null,
    @SerializedName("origin_country") val originCountry: String? = null
) {
    val logoUrlW185: String
        get() = if (!logoPath.isNullOrBlank()) "https://image.tmdb.org/t/p/w185$logoPath" else ""
}

data class TmdbWatchProviderRegion(
    @SerializedName("link") val link: String? = null,
    @SerializedName("flatrate") val flatrate: List<TmdbWatchProvider>? = null,
    @SerializedName("rent") val rent: List<TmdbWatchProvider>? = null,
    @SerializedName("buy") val buy: List<TmdbWatchProvider>? = null
)

data class TmdbItemWatchProvidersResponse(
    @SerializedName("results") val results: Map<String, TmdbWatchProviderRegion>? = null
)

data class TmdbTvPlatformSummary(
    @SerializedName("id") val id: Int = 0,
    @SerializedName("networks") val networks: List<TmdbNetwork>? = null,
    @SerializedName("watch/providers") val watchProviders: TmdbItemWatchProvidersResponse? = null
) {
    val resolvedPlatformLogo: PlatformLogoInfo?
        get() = resolveTvPlatformLogo(networks, watchProviders)
}

private fun findLocalPlatformLogo(names: Sequence<String?>): PlatformLogoInfo? {
    for (rawName in names) {
        val cleanName = rawName?.trim().orEmpty()
        if (cleanName.isBlank()) continue
        val localRes = getPlatformTransparentLogoRes(cleanName)
        if (localRes != null) {
            return PlatformLogoInfo(
                name = cleanName,
                logoUrl = null,
                localLogoRes = localRes,
                isSquareIcon = false
            )
        }
    }
    return null
}

private fun resolveFlatrateWatchProviderLogo(
    watchProviders: TmdbItemWatchProvidersResponse?
): PlatformLogoInfo? {
    val results = watchProviders?.results ?: return null
    val providerGroups = listOf(
        results["TR"]?.flatrate,
        results["US"]?.flatrate
    )
    for (group in providerGroups) {
        group.orEmpty().forEach { provider ->
            val name = provider.providerName?.trim().orEmpty()
            if (name.isNotBlank()) {
                buildPlatformLogoInfo(
                    rawName = name,
                    tmdbLogoPathOrUrl = provider.logoPath,
                    isSquareIcon = true
                )?.let { return it }
            }
        }
    }
    return null
}

fun resolveTvPlatformLogo(
    networks: List<TmdbNetwork>?,
    watchProviders: TmdbItemWatchProvidersResponse?
): PlatformLogoInfo? {
    val results = watchProviders?.results
    val trFlatrate = results?.get("TR")?.flatrate.orEmpty()
    val usFlatrate = results?.get("US")?.flatrate.orEmpty()
    val networkList = networks.orEmpty()

    // 1) Local transparent drawable matches (tabii, blutv [only BluTV, excl. global Max/HBO], gain, tod)
    findLocalPlatformLogo(
        sequence {
            trFlatrate.forEach { yield(it.providerName) }
            usFlatrate.forEach { yield(it.providerName) }
            networkList.forEach { yield(it.name) }
        }
    )?.let { return it }

    // 2) TMDB watch/providers (TR.flatrate, fallback US.flatrate) square icons
    resolveFlatrateWatchProviderLogo(watchProviders)?.let { return it }

    // 3) Fallback to networks (Show TV, Kanal D, Star TV, TRT 1, NOW, etc.)
    networkList.forEach { net ->
        val name = net.name?.trim().orEmpty()
        if (name.isNotBlank()) {
            buildPlatformLogoInfo(
                rawName = name,
                tmdbLogoPathOrUrl = net.logoPath,
                isSquareIcon = false
            )?.let { return it }
        }
    }
    return null
}

fun resolveMoviePlatformLogo(
    watchProviders: TmdbItemWatchProvidersResponse?
): PlatformLogoInfo? {
    val results = watchProviders?.results ?: return null
    val trFlatrate = results["TR"]?.flatrate.orEmpty()
    val usFlatrate = results["US"]?.flatrate.orEmpty()

    // 1) Local transparent drawable matches (tabii, blutv [only BluTV, excl. global Max/HBO], gain, tod)
    findLocalPlatformLogo(
        sequence {
            trFlatrate.forEach { yield(it.providerName) }
            usFlatrate.forEach { yield(it.providerName) }
        }
    )?.let { return it }

    // 2) TMDB watch/providers (TR.flatrate, fallback US.flatrate) square icons
    return resolveFlatrateWatchProviderLogo(watchProviders)
}

data class TmdbBelongsToCollection(
    @SerializedName("id") val id: Int,
    @SerializedName("name") val name: String? = null,
    @SerializedName("poster_path") val posterPath: String? = null,
    @SerializedName("backdrop_path") val backdropPath: String? = null
) {
    val fullPosterUrl: String
        get() = if (!posterPath.isNullOrBlank()) "https://image.tmdb.org/t/p/w500$posterPath" else ""

    val fullBackdropUrl: String
        get() = if (!backdropPath.isNullOrBlank()) "https://image.tmdb.org/t/p/w1280$backdropPath" else ""
}

data class TmdbCollectionPart(
    @SerializedName("id") val id: Int,
    @SerializedName("title") val title: String? = null,
    @SerializedName("original_title") val originalTitle: String? = null,
    @SerializedName("overview") val overview: String? = null,
    @SerializedName("poster_path") val posterPath: String? = null,
    @SerializedName("backdrop_path") val backdropPath: String? = null,
    @SerializedName("release_date") val releaseDate: String? = null,
    @SerializedName("vote_average") val voteAverage: Double? = null,
    @SerializedName("vote_count") val voteCount: Int? = null,
    @SerializedName("popularity") val popularity: Double? = null,
    @SerializedName("genre_ids") val genreIds: List<Int>? = null
) {
    val displayTitle: String
        get() = (title?.takeIf { it.isNotBlank() } ?: originalTitle.orEmpty()).trim()

    val fullPosterUrl: String
        get() = if (!posterPath.isNullOrBlank()) "https://image.tmdb.org/t/p/w500$posterPath" else ""

    val fullBackdropUrl: String
        get() = if (!backdropPath.isNullOrBlank()) "https://image.tmdb.org/t/p/w1280$backdropPath" else ""

    val releaseYear: String
        get() = releaseDate?.trim()?.take(4).orEmpty()

    fun toContentItem(): ContentItem = ContentItem(
        id = "tmdb_movie_$id",
        title = displayTitle,
        posterUrl = fullPosterUrl,
        backdropUrl = fullBackdropUrl.takeIf { it.isNotBlank() },
        detailUrl = "tmdb://movie/$id",
        category = "Film",
        providerName = "TMDb",
        year = releaseYear,
        rating = DiscoveryCatalogs.formatImdbScore(voteAverage),
        genreIds = genreIds,
        overview = overview?.trim()?.takeIf { it.isNotBlank() }
    )
}

data class TmdbCollectionDetail(
    @SerializedName("id") val id: Int,
    @SerializedName("name") val name: String? = null,
    @SerializedName("overview") val overview: String? = null,
    @SerializedName("poster_path") val posterPath: String? = null,
    @SerializedName("backdrop_path") val backdropPath: String? = null,
    @SerializedName("parts") val parts: List<TmdbCollectionPart>? = null
) {
    val fullPosterUrl: String
        get() = if (!posterPath.isNullOrBlank()) "https://image.tmdb.org/t/p/w500$posterPath" else ""

    val fullBackdropUrl: String
        get() = if (!backdropPath.isNullOrBlank()) "https://image.tmdb.org/t/p/w1280$backdropPath" else ""
}

data class TmdbMovieDetail(
    @SerializedName("id") val id: Int,
    @SerializedName("title") val title: String,
    @SerializedName("original_title") val originalTitle: String? = null,
    @SerializedName("overview") val overview: String?,
    @SerializedName("poster_path") val posterPath: String?,
    @SerializedName("backdrop_path") val backdropPath: String?,
    @SerializedName("release_date") val releaseDate: String?,
    @SerializedName("vote_average") val voteAverage: Double,
    @SerializedName("vote_count") val voteCount: Int? = 0,
    @SerializedName("runtime") val runtime: Int?,
    @SerializedName("genres") val genres: List<TmdbGenre>?,
    @SerializedName("credits") val credits: TmdbCredits?,
    @SerializedName("videos") val videos: TmdbVideos? = null,
    @SerializedName("images") val images: TmdbImages? = null,
    @SerializedName("original_language") val originalLanguage: String? = null,
    @SerializedName("external_ids") val externalIds: TmdbExternalIdsResponse? = null,
    @SerializedName("watch/providers") val watchProviders: TmdbItemWatchProvidersResponse? = null,
    @SerializedName("release_dates") val releaseDates: TmdbReleaseDatesResponse? = null,
    @SerializedName("belongs_to_collection") val belongsToCollection: TmdbBelongsToCollection? = null,
    @SerializedName("adult") val adult: Boolean? = false
) {
    val fullPosterUrl: String
        get() = if (posterPath != null) "https://image.tmdb.org/t/p/w500$posterPath" else ""

    val fullBackdropUrl: String
        get() = if (backdropPath != null) "https://image.tmdb.org/t/p/w1280$backdropPath" else ""

    val formattedDuration: String
        get() = if (runtime != null && runtime > 0) "${runtime / 60}s ${runtime % 60}dk" else ""

    val releaseYear: String
        get() = releaseDate?.take(4) ?: ""

    val youtubeTrailerKey: String?
        get() = findBestYoutubeTrailerKey(videos)

    val bestLogoUrl: String?
        get() = images?.bestLogoUrl

    val resolvedPlatformLogo: PlatformLogoInfo?
        get() = resolveMoviePlatformLogo(watchProviders)

    val computedAgeRating: String
        get() = extractAgeRatingFromMovie(releaseDates)

    fun getComputedSmartSigns(): List<com.example.falcontv.data.model.SmartSign> =
        generateContentAdvisories(computedAgeRating, genres?.map { it.name }, adult)
}

data class TmdbTvDetail(
    @SerializedName("id") val id: Int,
    @SerializedName("name") val name: String,
    @SerializedName("original_name") val originalName: String? = null,
    @SerializedName("overview") val overview: String?,
    @SerializedName("poster_path") val posterPath: String?,
    @SerializedName("backdrop_path") val backdropPath: String?,
    @SerializedName("first_air_date") val firstAirDate: String?,
    @SerializedName("vote_average") val voteAverage: Double,
    @SerializedName("vote_count") val voteCount: Int? = 0,
    @SerializedName("number_of_seasons") val numberOfSeasons: Int?,
    @SerializedName("number_of_episodes") val numberOfEpisodes: Int?,
    @SerializedName("genres") val genres: List<TmdbGenre>?,
    @SerializedName("credits") val credits: TmdbCredits?,
    @SerializedName("videos") val videos: TmdbVideos? = null,
    @SerializedName("images") val images: TmdbImages? = null,
    @SerializedName("seasons") val seasons: List<TmdbTvSeasonSummary>? = null,
    @SerializedName("original_language") val originalLanguage: String? = null,
    @SerializedName("external_ids") val externalIds: TmdbExternalIdsResponse? = null,
    @SerializedName("last_episode_to_air") val lastEpisodeToAir: TmdbLastEpisodeToAir? = null,
    @SerializedName("episode_run_time") val episodeRunTime: List<Int>? = null,
    @SerializedName("networks") val networks: List<TmdbNetwork>? = null,
    @SerializedName("watch/providers") val watchProviders: TmdbItemWatchProvidersResponse? = null,
    @SerializedName("content_ratings") val contentRatings: TmdbContentRatingsResponse? = null,
    @SerializedName("adult") val adult: Boolean? = false
) {
    val fullPosterUrl: String
        get() = if (posterPath != null) "https://image.tmdb.org/t/p/w500$posterPath" else ""

    val fullBackdropUrl: String
        get() = if (backdropPath != null) "https://image.tmdb.org/t/p/w1280$backdropPath" else ""

    val releaseYear: String
        get() = firstAirDate?.take(4) ?: ""

    val youtubeTrailerKey: String?
        get() = findBestYoutubeTrailerKey(videos)

    val bestLogoUrl: String?
        get() = images?.bestLogoUrl

    val resolvedPlatformLogo: PlatformLogoInfo?
        get() = resolveTvPlatformLogo(networks, watchProviders)

    val computedAgeRating: String
        get() = extractAgeRatingFromTv(contentRatings)

    fun getComputedSmartSigns(): List<com.example.falcontv.data.model.SmartSign> =
        generateContentAdvisories(computedAgeRating, genres?.map { it.name }, adult)
}

data class TmdbLastEpisodeToAir(
    @SerializedName("id") val id: Int = 0,
    @SerializedName("name") val name: String? = null,
    @SerializedName("episode_number") val episodeNumber: Int = 0,
    @SerializedName("season_number") val seasonNumber: Int = 0,
    @SerializedName("air_date") val airDate: String? = null,
    @SerializedName("runtime") val runtime: Int? = null
)

data class TmdbTvSeasonSummary(
    @SerializedName("season_number") val seasonNumber: Int,
    @SerializedName("name") val name: String,
    @SerializedName("episode_count") val episodeCount: Int
)

data class TmdbTvSeasonDetail(
    @SerializedName("episodes") val episodes: List<TmdbTvEpisode>?
)

data class TmdbTvEpisode(
    @SerializedName("name") val name: String?,
    @SerializedName("overview") val overview: String?,
    @SerializedName("still_path") val stillPath: String?,
    @SerializedName("air_date") val airDate: String?,
    @SerializedName("episode_number") val episodeNumber: Int,
    @SerializedName("runtime") val runtime: Int?,
    @SerializedName("vote_average") val voteAverage: Double?
) {
    val fullStillUrl: String
        get() = stillPath?.let { "https://image.tmdb.org/t/p/w500$it" }.orEmpty()
}

data class TmdbSearchResult(
    @SerializedName("id") val id: Int,
    @SerializedName("media_type") val mediaType: String?,
    @SerializedName("title") val title: String?,
    @SerializedName("name") val name: String?,
    @SerializedName("original_title") val originalTitle: String? = null,
    @SerializedName("original_name") val originalName: String? = null,
    @SerializedName("overview") val overview: String?,
    @SerializedName("poster_path") val posterPath: String?,
    @SerializedName("backdrop_path") val backdropPath: String?,
    @SerializedName("vote_average") val voteAverage: Double?,
    @SerializedName("release_date") val releaseDate: String?,
    @SerializedName("first_air_date") val firstAirDate: String?,
    @SerializedName("adult") val adult: Boolean = false,
    @SerializedName("genre_ids") val genreIds: List<Int>? = null
)

data class TmdbWatchProvider(
    @SerializedName("provider_id") val providerId: Int,
    @SerializedName("provider_name") val providerName: String?,
    @SerializedName("logo_path") val logoPath: String?
) {
    val fullLogoUrl: String
        get() = if (!logoPath.isNullOrBlank()) "https://image.tmdb.org/t/p/original$logoPath" else ""
}

data class TmdbWatchProvidersResponse(
    @SerializedName("results") val results: List<TmdbWatchProvider>?
)

data class TmdbPersonSearchResult(
    @SerializedName("id") val id: Int,
    @SerializedName("name") val name: String?,
    @SerializedName("profile_path") val profilePath: String?,
    @SerializedName("popularity") val popularity: Double? = null
)

data class TmdbPersonCreditItem(
    @SerializedName("id") val id: Int,
    @SerializedName("media_type") val mediaType: String?,
    @SerializedName("title") val title: String?,
    @SerializedName("name") val name: String?,
    @SerializedName("character") val character: String? = null,
    @SerializedName("poster_path") val posterPath: String?,
    @SerializedName("release_date") val releaseDate: String? = null,
    @SerializedName("first_air_date") val firstAirDate: String? = null,
    @SerializedName("vote_average") val voteAverage: Double? = null,
    @SerializedName("vote_count") val voteCount: Int? = null,
    @SerializedName("popularity") val popularity: Double? = null
) {
    val displayTitle: String
        get() = (if (mediaType == "tv") name ?: title else title ?: name).orEmpty().trim()

    val fullPosterUrl: String
        get() = if (!posterPath.isNullOrBlank()) "https://image.tmdb.org/t/p/w500$posterPath" else ""

    val releaseYear: String
        get() = (if (mediaType == "tv") firstAirDate ?: releaseDate else releaseDate ?: firstAirDate)
            .orEmpty()
            .take(4)
}

data class TmdbPersonCombinedCreditsResponse(
    @SerializedName("cast") val cast: List<TmdbPersonCreditItem>?
)

fun TmdbMovie.toContentItem(): ContentItem = ContentItem(
    id = "tmdb_movie_$id",
    title = title,
    posterUrl = fullPosterUrl,
    backdropUrl = fullBackdropUrl,
    detailUrl = "tmdb://movie/$id",
    category = "Film",
    providerName = "TMDb",
    year = releaseYear,
    rating = DiscoveryCatalogs.formatImdbScore(voteAverage),
    genreIds = genreIds,
    overview = overview?.trim()?.takeIf { it.isNotBlank() },
    isAdult = adult
)

fun TmdbTvShow.toContentItem(): ContentItem = ContentItem(
    id = "tmdb_tv_$id",
    title = name,
    posterUrl = fullPosterUrl,
    backdropUrl = fullBackdropUrl,
    detailUrl = "tmdb://tv/$id",
    category = "Dizi",
    providerName = "TMDb",
    year = releaseYear,
    rating = DiscoveryCatalogs.formatImdbScore(voteAverage),
    genreIds = genreIds,
    overview = overview?.trim()?.takeIf { it.isNotBlank() },
    isAdult = adult
)

data class TmdbReleaseDatesResponse(
    @SerializedName("results") val results: List<TmdbReleaseDateResult>
)

data class TmdbReleaseDateResult(
    @SerializedName("iso_3166_1") val countryCode: String,
    @SerializedName("release_dates") val releaseDates: List<TmdbReleaseDateInfo>
)

data class TmdbReleaseDateInfo(
    @SerializedName("certification") val certification: String
)

data class TmdbContentRatingsResponse(
    @SerializedName("results") val results: List<TmdbContentRatingResult>
)

data class TmdbContentRatingResult(
    @SerializedName("iso_3166_1") val countryCode: String,
    @SerializedName("rating") val rating: String
)

fun mapToTurkishAgeRating(certification: String): String {
    val clean = certification.trim().uppercase()
    return when {
        clean in listOf("GENEL", "G", "TV-G", "TV-Y", "U", "0") -> "Genel"
        clean in listOf("7+", "PG", "TV-PG", "TV-Y7", "6") -> "7+"
        clean in listOf("13+", "PG-13", "TV-14", "12", "12A") -> "13+"
        clean in listOf("16+", "15", "16") -> "16+"
        clean in listOf("18+", "R", "NC-17", "TV-MA", "18") -> "18+"
        else -> ""
    }
}

fun generateContentAdvisories(ageRatingStr: String, genres: List<String>?, adult: Boolean?): List<com.example.falcontv.data.model.SmartSign> {
    val advisories = mutableListOf<com.example.falcontv.data.model.SmartSign>()
    val hasAdultFlag = adult == true || ageRatingStr == "18+"
    val isViolenceGenre = genres?.any { it.equals("Korku", true) || it.equals("Savaş", true) || it.equals("Aksiyon", true) || it.equals("Horror", true) || it.equals("War", true) || it.equals("Action", true) } == true
    val isNegativeGenre = genres?.any { it.equals("Suç", true) || it.equals("Gerilim", true) || it.equals("Dram", true) || it.equals("Crime", true) || it.equals("Thriller", true) || it.equals("Drama", true) } == true
    val isRomanceDrama = genres?.any { it.equals("Romantik", true) || it.equals("Romance", true) || it.equals("Dram", true) || it.equals("Drama", true) } == true

    if (isViolenceGenre && (ageRatingStr == "13+" || ageRatingStr == "16+" || ageRatingStr == "18+")) {
        advisories.add(com.example.falcontv.data.model.SmartSign.VIOLENCE_FEAR)
    }
    if (isNegativeGenre && (ageRatingStr == "16+" || ageRatingStr == "18+")) {
        advisories.add(com.example.falcontv.data.model.SmartSign.NEGATIVE_EXAMPLE)
    }
    if (hasAdultFlag && isRomanceDrama) {
        advisories.add(com.example.falcontv.data.model.SmartSign.SEXUAL_CONTENT)
    }
    return advisories.distinct()
}

fun extractAgeRatingFromMovie(releaseDates: TmdbReleaseDatesResponse?): String {
    val results = releaseDates?.results ?: return ""
    val targetCountries = listOf("TR", "US", "GB", "DE")
    for (country in targetCountries) {
        val certs = results.firstOrNull { it.countryCode.equals(country, true) }?.releaseDates
        val cert = certs?.firstOrNull { it.certification.isNotBlank() }?.certification
        if (!cert.isNullOrBlank()) {
            return mapToTurkishAgeRating(cert)
        }
    }
    return ""
}

fun extractAgeRatingFromTv(contentRatings: TmdbContentRatingsResponse?): String {
    val results = contentRatings?.results ?: return ""
    val targetCountries = listOf("TR", "US", "GB", "DE")
    for (country in targetCountries) {
        val cert = results.firstOrNull { it.countryCode.equals(country, true) }?.rating
        if (!cert.isNullOrBlank()) {
            return mapToTurkishAgeRating(cert)
        }
    }
    return ""
}

data class TmdbPersonDetailResponse(
    @SerializedName("id") val id: Int,
    @SerializedName("name") val name: String,
    @SerializedName("birthday") val birthday: String?,
    @SerializedName("place_of_birth") val placeOfBirth: String?,
    @SerializedName("profile_path") val profilePath: String?,
    @SerializedName("biography") val biography: String? = null,
    @SerializedName("known_for_department") val knownForDepartment: String? = null,
    @SerializedName("combined_credits") val combinedCredits: TmdbPersonCombinedCreditsResponse?
) {
    val fullProfileUrl: String
        get() = if (profilePath.isNullOrBlank()) "" else "https://image.tmdb.org/t/p/w500$profilePath"
}

data class TmdbExternalIdsResponse(
    @SerializedName("imdb_id") val imdbId: String? = null
)
