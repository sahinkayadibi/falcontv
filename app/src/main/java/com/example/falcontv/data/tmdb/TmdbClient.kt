package com.example.falcontv.data.tmdb

import com.example.falcontv.data.model.ContentItem
import com.example.falcontv.data.model.DiscoveryCatalogs
import com.example.falcontv.data.model.KidsContentFilter
import com.example.falcontv.data.scraper.ResilientDns
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.URLEncoder
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

class TmdbClient(private val apiKey: String) {
    @Volatile
    var isKidsMode: Boolean = false

    private val client = OkHttpClient.Builder()
        .dns(ResilientDns)
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(14, TimeUnit.SECONDS)
        .writeTimeout(10, TimeUnit.SECONDS)
        .build()
    private val actorCreditsCache = ConcurrentHashMap<String, List<ContentItem>>()
    private val collectionCache = ConcurrentHashMap<Int, TmdbCollectionDetail>()
    private val gson = Gson()
    private val baseUrl = "https://api.themoviedb.org/3"
    private val defaultLanguage = "tr-TR"

    private fun encodeQuery(query: String): String =
        URLEncoder.encode(query.trim(), "UTF-8")

    suspend fun getTrendingMovies(): Result<List<TmdbMovie>> = withContext(Dispatchers.IO) {
        if (isKidsMode) {
            return@withContext discoverMovies(
                genreIds = KidsContentFilter.PREFERRED_MOVIE_GENRE_IDS,
                withoutGenres = KidsContentFilter.BLOCKED_MOVIE_GENRE_IDS,
                certificationCountry = KidsContentFilter.TMDB_KIDS_CERTIFICATION_COUNTRY,
                certificationLte = KidsContentFilter.TMDB_KIDS_MAX_CERTIFICATION,
                page = 1
            )
        }
        fetchData<TmdbResponse<TmdbMovie>>("$baseUrl/trending/movie/week?api_key=$apiKey&language=$defaultLanguage&include_adult=false")
            .map { it.results }
    }

    suspend fun getTrendingTvShows(): Result<List<TmdbTvShow>> = withContext(Dispatchers.IO) {
        if (isKidsMode) {
            return@withContext discoverTvShows(
                genreIds = KidsContentFilter.PREFERRED_TV_GENRE_IDS,
                withoutGenres = KidsContentFilter.BLOCKED_TV_GENRE_IDS,
                page = 1
            )
        }
        fetchData<TmdbResponse<TmdbTvShow>>("$baseUrl/trending/tv/week?api_key=$apiKey&language=$defaultLanguage&include_adult=false")
            .map { it.results }
    }

    suspend fun getPopularMovies(): Result<List<TmdbMovie>> = withContext(Dispatchers.IO) {
        if (isKidsMode) {
            return@withContext discoverMovies(
                genreIds = KidsContentFilter.PREFERRED_MOVIE_GENRE_IDS,
                withoutGenres = KidsContentFilter.BLOCKED_MOVIE_GENRE_IDS,
                certificationCountry = KidsContentFilter.TMDB_KIDS_CERTIFICATION_COUNTRY,
                certificationLte = KidsContentFilter.TMDB_KIDS_MAX_CERTIFICATION,
                page = 1
            )
        }
        fetchData<TmdbResponse<TmdbMovie>>("$baseUrl/movie/popular?api_key=$apiKey&language=$defaultLanguage&include_adult=false")
            .map { it.results }
    }

    suspend fun searchMovies(query: String): Result<List<TmdbMovie>> = withContext(Dispatchers.IO) {
        val encoded = encodeQuery(query)
        fetchData<TmdbResponse<TmdbMovie>>("$baseUrl/search/movie?api_key=$apiKey&language=$defaultLanguage&include_adult=false&query=$encoded")
            .map { resp ->
                if (isKidsMode) resp.results.filter { KidsContentFilter.isAllowedTmdbMovie(it) }
                else resp.results
            }
    }

    suspend fun getMovieDetails(movieId: Int): Result<TmdbMovieDetail> = withContext(Dispatchers.IO) {
        fetchData<TmdbMovieDetail>("$baseUrl/movie/$movieId?api_key=$apiKey&language=$defaultLanguage&append_to_response=credits,videos,images,watch/providers,release_dates,external_ids&include_video_language=tr,en,null&include_image_language=tr,en,null")
    }

    suspend fun getCollectionDetails(collectionId: Int): Result<TmdbCollectionDetail> = withContext(Dispatchers.IO) {
        if (collectionId <= 0) return@withContext Result.failure(Exception("Geçersiz koleksiyon ID"))
        collectionCache[collectionId]?.let { cached ->
            return@withContext Result.success(cached)
        }
        fetchData<TmdbCollectionDetail>(
            "$baseUrl/collection/$collectionId?api_key=$apiKey&language=$defaultLanguage"
        ).map { detail ->
            val sortedParts = detail.parts.orEmpty()
                .filter { it.displayTitle.isNotBlank() }
                .distinctBy { it.id }
                .sortedWith(
                    compareBy<TmdbCollectionPart> { it.releaseDate.isNullOrBlank() }
                        .thenBy { it.releaseDate?.trim().orEmpty() }
                        .thenBy { it.id }
                )
            val normalized = detail.copy(parts = sortedParts)
            if (sortedParts.isNotEmpty()) {
                collectionCache[collectionId] = normalized
            }
            normalized
        }
    }

    suspend fun getTvDetails(tvId: Int): Result<TmdbTvDetail> = withContext(Dispatchers.IO) {
        fetchData<TmdbTvDetail>("$baseUrl/tv/$tvId?api_key=$apiKey&language=$defaultLanguage&append_to_response=credits,videos,images,watch/providers,content_ratings,external_ids&include_video_language=tr,en,null&include_image_language=tr,en,null")
    }

    suspend fun getMovieVideos(movieId: Int): Result<TmdbVideos> = withContext(Dispatchers.IO) {
        fetchData<TmdbVideos>("$baseUrl/movie/$movieId/videos?api_key=$apiKey")
    }

    suspend fun getTvVideos(tvId: Int): Result<TmdbVideos> = withContext(Dispatchers.IO) {
        fetchData<TmdbVideos>("$baseUrl/tv/$tvId/videos?api_key=$apiKey")
    }

    suspend fun getMovieWatchProviders(movieId: Int): Result<TmdbItemWatchProvidersResponse> = withContext(Dispatchers.IO) {
        fetchData<TmdbItemWatchProvidersResponse>("$baseUrl/movie/$movieId/watch/providers?api_key=$apiKey")
    }

    suspend fun getTvPlatformSummary(tvId: Int): Result<TmdbTvPlatformSummary> = withContext(Dispatchers.IO) {
        fetchData<TmdbTvPlatformSummary>("$baseUrl/tv/$tvId?api_key=$apiKey&language=$defaultLanguage&append_to_response=watch/providers")
    }

    suspend fun getTvSeasonDetails(tvId: Int, seasonNumber: Int): Result<TmdbTvSeasonDetail> =
        withContext(Dispatchers.IO) {
            fetchData<TmdbTvSeasonDetail>(
                "$baseUrl/tv/$tvId/season/$seasonNumber?api_key=$apiKey&language=$defaultLanguage"
            )
        }

    suspend fun searchMulti(query: String): Result<List<TmdbSearchResult>> = withContext(Dispatchers.IO) {
        val encoded = encodeQuery(query)
        fetchData<TmdbResponse<TmdbSearchResult>>("$baseUrl/search/multi?api_key=$apiKey&language=$defaultLanguage&include_adult=false&query=$encoded")
            .map { resp ->
                if (isKidsMode) resp.results.filter { KidsContentFilter.isAllowedTmdbSearchResult(it) }
                else resp.results
            }
    }

    suspend fun discoverMoviesPage(
        genreId: Int? = null,
        genreIds: List<Int> = emptyList(),
        requireAllGenres: Boolean = false,
        withoutGenres: List<Int> = emptyList(),
        watchProviderId: Int? = null,
        watchProviderIds: List<Int> = emptyList(),
        companyIds: List<Int> = emptyList(),
        watchRegion: String? = null,
        withWatchMonetizationTypes: String? = null,
        withOriginalLanguage: String? = null,
        withoutOriginalLanguage: String? = null,
        withOriginCountry: String? = null,
        primaryReleaseDateGte: String? = null,
        primaryReleaseDateLte: String? = null,
        withCast: List<Int> = emptyList(),
        voteCountGte: Int? = null,
        voteAverageGte: Double? = null,
        certificationCountry: String? = null,
        certificationLte: String? = null,
        page: Int = 1,
        sortBy: String = "popularity.desc"
    ): Result<TmdbResponse<TmdbMovie>> = withContext(Dispatchers.IO) {
        val kidsActive = isKidsMode
        val requestedGenres = buildList {
            if (genreId != null && genreId > 0) add(genreId)
            genreIds.filter { it > 0 }.forEach { add(it) }
        }.distinct()
        val validGenres = if (kidsActive) {
            val safeRequested = requestedGenres.filterNot { KidsContentFilter.isBlockedGenreId(it) }
            if (safeRequested.isNotEmpty()) safeRequested else KidsContentFilter.PREFERRED_MOVIE_GENRE_IDS
        } else {
            requestedGenres
        }
        val effectiveRequireAll = if (kidsActive && requestedGenres.isEmpty()) false else requireAllGenres
        val validWithoutGenres = buildList {
            withoutGenres.filter { it > 0 }.forEach { add(it) }
            if (kidsActive) addAll(KidsContentFilter.BLOCKED_MOVIE_GENRE_IDS)
        }.distinct()
        val validProviders = buildList {
            if (watchProviderId != null && watchProviderId > 0) add(watchProviderId)
            watchProviderIds.filter { it > 0 }.forEach { add(it) }
        }.distinct()
        val validCompanies = companyIds.filter { it > 0 }.distinct()
        val validCast = withCast.filter { it > 0 }.distinct()
        val effectiveCertCountry = certificationCountry?.takeIf { it.isNotBlank() }
            ?: if (kidsActive) KidsContentFilter.TMDB_KIDS_CERTIFICATION_COUNTRY else null
        val effectiveCertLte = certificationLte?.takeIf { it.isNotBlank() }
            ?: if (kidsActive) KidsContentFilter.TMDB_KIDS_MAX_CERTIFICATION else null

        fun buildDiscoverMovieUrl(includeCert: Boolean): String = buildDiscoverMovieQueryUrl(
            baseUrl = baseUrl,
            apiKey = apiKey,
            language = defaultLanguage,
            sortBy = sortBy,
            page = page,
            validGenres = validGenres,
            requireAllGenres = effectiveRequireAll,
            validWithoutGenres = validWithoutGenres,
            certificationCountry = if (includeCert) effectiveCertCountry else null,
            certificationLte = if (includeCert) effectiveCertLte else null,
            validProviders = validProviders,
            validCompanies = validCompanies,
            watchRegion = watchRegion,
            withWatchMonetizationTypes = withWatchMonetizationTypes,
            withOriginCountry = withOriginCountry,
            withOriginalLanguage = withOriginalLanguage,
            withoutOriginalLanguage = withoutOriginalLanguage,
            primaryReleaseDateGte = primaryReleaseDateGte,
            primaryReleaseDateLte = primaryReleaseDateLte,
            validCast = validCast,
            voteCountGte = voteCountGte,
            voteAverageGte = voteAverageGte
        )

        val primaryRes = fetchData<TmdbResponse<TmdbMovie>>(buildDiscoverMovieUrl(includeCert = true))
        val effectiveRes = if (kidsActive && primaryRes.getOrNull()?.results.isNullOrEmpty() && !effectiveCertLte.isNullOrBlank()) {
            // Yerli/bölgesel içeriklerde US sertifikası boş olabileceğinden Aile/Animasyon + engelli tür dışlamasıyla yeniden dene
            fetchData<TmdbResponse<TmdbMovie>>(buildDiscoverMovieUrl(includeCert = false))
        } else {
            primaryRes
        }
        effectiveRes.map { resp ->
            if (!kidsActive) resp
            else {
                val filtered = resp.results.filter { KidsContentFilter.isAllowedTmdbMovie(it) }
                val (preferred, rest) = filtered.partition { m ->
                    m.genreIds.orEmpty().any { it in KidsContentFilter.PREFERRED_GENRE_ID_SET }
                }
                resp.copy(results = preferred + rest)
            }
        }
    }

    suspend fun discoverTvShowsPage(
        genreId: Int? = null,
        genreIds: List<Int> = emptyList(),
        requireAllGenres: Boolean = false,
        withoutGenres: List<Int> = emptyList(),
        watchProviderId: Int? = null,
        watchProviderIds: List<Int> = emptyList(),
        networkId: Int? = null,
        networkIds: List<Int> = emptyList(),
        companyIds: List<Int> = emptyList(),
        watchRegion: String? = null,
        withWatchMonetizationTypes: String? = null,
        withOriginCountry: String? = null,
        withOriginalLanguage: String? = null,
        withoutOriginalLanguage: String? = null,
        firstAirDateGte: String? = null,
        firstAirDateLte: String? = null,
        voteCountGte: Int? = null,
        voteAverageGte: Double? = null,
        page: Int = 1,
        sortBy: String = "popularity.desc"
    ): Result<TmdbResponse<TmdbTvShow>> = withContext(Dispatchers.IO) {
        val kidsActive = isKidsMode
        val requestedGenres = buildList {
            if (genreId != null && genreId > 0) add(genreId)
            genreIds.filter { it > 0 }.forEach { add(it) }
        }.distinct()
        val validGenres = if (kidsActive) {
            val safeRequested = requestedGenres.filterNot { KidsContentFilter.isBlockedGenreId(it) }
            if (safeRequested.isNotEmpty()) safeRequested else KidsContentFilter.PREFERRED_TV_GENRE_IDS
        } else {
            requestedGenres
        }
        val effectiveRequireAll = if (kidsActive && requestedGenres.isEmpty()) false else requireAllGenres
        val validWithoutGenres = buildList {
            withoutGenres.filter { it > 0 }.forEach { add(it) }
            if (kidsActive) addAll(KidsContentFilter.BLOCKED_TV_GENRE_IDS)
        }.distinct()
        val validProviders = buildList {
            if (watchProviderId != null && watchProviderId > 0) add(watchProviderId)
            watchProviderIds.filter { it > 0 }.forEach { add(it) }
        }.distinct()
        val validNetworks = buildList {
            if (networkId != null && networkId > 0) add(networkId)
            networkIds.filter { it > 0 }.forEach { add(it) }
        }.distinct()
        val validCompanies = companyIds.filter { it > 0 }.distinct()
        val url = buildDiscoverTvQueryUrl(
            baseUrl = baseUrl,
            apiKey = apiKey,
            language = defaultLanguage,
            sortBy = sortBy,
            page = page,
            validGenres = validGenres,
            requireAllGenres = effectiveRequireAll,
            validWithoutGenres = validWithoutGenres,
            validProviders = validProviders,
            validCompanies = validCompanies,
            watchRegion = watchRegion,
            withWatchMonetizationTypes = withWatchMonetizationTypes,
            withOriginCountry = withOriginCountry,
            validNetworks = validNetworks,
            withOriginalLanguage = withOriginalLanguage,
            withoutOriginalLanguage = withoutOriginalLanguage,
            firstAirDateGte = firstAirDateGte,
            firstAirDateLte = firstAirDateLte,
            voteCountGte = voteCountGte,
            voteAverageGte = voteAverageGte
        )
        fetchData<TmdbResponse<TmdbTvShow>>(url).map { resp ->
            if (!kidsActive) resp
            else {
                val filtered = resp.results.filter { KidsContentFilter.isAllowedTmdbTv(it) }
                val (preferred, rest) = filtered.partition { tv ->
                    tv.genreIds.orEmpty().any { it in KidsContentFilter.PREFERRED_GENRE_ID_SET }
                }
                resp.copy(results = preferred + rest)
            }
        }
    }

    suspend fun discoverMovies(
        genreId: Int? = null,
        genreIds: List<Int> = emptyList(),
        requireAllGenres: Boolean = false,
        withoutGenres: List<Int> = emptyList(),
        watchProviderId: Int? = null,
        companyIds: List<Int> = emptyList(),
        watchRegion: String = "TR",
        withOriginCountry: String? = null,
        certificationCountry: String? = null,
        certificationLte: String? = null,
        page: Int = 1,
        sortBy: String = "popularity.desc"
    ): Result<List<TmdbMovie>> = discoverMoviesPage(
        genreId = genreId,
        genreIds = genreIds,
        requireAllGenres = requireAllGenres,
        withoutGenres = withoutGenres,
        watchProviderId = watchProviderId,
        companyIds = companyIds,
        watchRegion = if (watchProviderId != null && watchProviderId > 0) watchRegion else null,
        withOriginCountry = withOriginCountry,
        certificationCountry = certificationCountry,
        certificationLte = certificationLte,
        page = page,
        sortBy = sortBy
    ).map { it.results }

    suspend fun discoverTvShows(
        genreId: Int? = null,
        genreIds: List<Int> = emptyList(),
        requireAllGenres: Boolean = false,
        withoutGenres: List<Int> = emptyList(),
        watchProviderId: Int? = null,
        networkId: Int? = null,
        networkIds: List<Int> = emptyList(),
        companyIds: List<Int> = emptyList(),
        watchRegion: String = "TR",
        forceWatchRegion: Boolean = false,
        withWatchMonetizationTypes: String? = null,
        withOriginCountry: String? = null,
        voteCountGte: Int? = null,
        page: Int = 1,
        sortBy: String = "popularity.desc"
    ): Result<List<TmdbTvShow>> = discoverTvShowsPage(
        genreId = genreId,
        genreIds = genreIds,
        requireAllGenres = requireAllGenres,
        withoutGenres = withoutGenres,
        watchProviderId = watchProviderId,
        networkId = networkId,
        networkIds = networkIds,
        companyIds = companyIds,
        watchRegion = if (forceWatchRegion || (watchProviderId != null && watchProviderId > 0)) watchRegion else null,
        withWatchMonetizationTypes = withWatchMonetizationTypes,
        withOriginCountry = withOriginCountry,
        voteCountGte = voteCountGte,
        page = page,
        sortBy = sortBy
    ).map { it.results }

    suspend fun getMovieRecommendations(movieId: Int, page: Int = 1): Result<List<TmdbMovie>> =
        withContext(Dispatchers.IO) {
            if (movieId <= 0) return@withContext Result.success(emptyList())
            fetchData<TmdbResponse<TmdbMovie>>(
                "$baseUrl/movie/$movieId/recommendations?api_key=$apiKey&language=$defaultLanguage&page=$page"
            ).map { resp ->
                if (isKidsMode) resp.results.filter { KidsContentFilter.isAllowedTmdbMovie(it) }
                else resp.results
            }
        }

    suspend fun getTvRecommendations(tvId: Int, page: Int = 1): Result<List<TmdbTvShow>> =
        withContext(Dispatchers.IO) {
            if (tvId <= 0) return@withContext Result.success(emptyList())
            fetchData<TmdbResponse<TmdbTvShow>>(
                "$baseUrl/tv/$tvId/recommendations?api_key=$apiKey&language=$defaultLanguage&page=$page"
            ).map { resp ->
                if (isKidsMode) resp.results.filter { KidsContentFilter.isAllowedTmdbTv(it) }
                else resp.results
            }
        }

    suspend fun getMovieSimilar(movieId: Int, page: Int = 1): Result<List<TmdbMovie>> =
        withContext(Dispatchers.IO) {
            if (movieId <= 0) return@withContext Result.success(emptyList())
            fetchData<TmdbResponse<TmdbMovie>>(
                "$baseUrl/movie/$movieId/similar?api_key=$apiKey&language=$defaultLanguage&page=$page"
            ).map { resp ->
                if (isKidsMode) resp.results.filter { KidsContentFilter.isAllowedTmdbMovie(it) }
                else resp.results
            }
        }

    suspend fun getTvSimilar(tvId: Int, page: Int = 1): Result<List<TmdbTvShow>> =
        withContext(Dispatchers.IO) {
            if (tvId <= 0) return@withContext Result.success(emptyList())
            fetchData<TmdbResponse<TmdbTvShow>>(
                "$baseUrl/tv/$tvId/similar?api_key=$apiKey&language=$defaultLanguage&page=$page"
            ).map { resp ->
                if (isKidsMode) resp.results.filter { KidsContentFilter.isAllowedTmdbTv(it) }
                else resp.results
            }
        }

    suspend fun getWatchProviderLogos(region: String = "TR"): Result<Map<Int, String>> = withContext(Dispatchers.IO) {
        val tvRes = fetchData<TmdbWatchProvidersResponse>(
            "$baseUrl/watch/providers/tv?api_key=$apiKey&language=$defaultLanguage&watch_region=$region"
        )
        val movieRes = fetchData<TmdbWatchProvidersResponse>(
            "$baseUrl/watch/providers/movie?api_key=$apiKey&language=$defaultLanguage&watch_region=$region"
        )
        val merged = mutableMapOf<Int, String>()
        movieRes.getOrNull()?.results.orEmpty().forEach { p ->
            if (p.fullLogoUrl.isNotBlank()) merged[p.providerId] = p.fullLogoUrl
        }
        tvRes.getOrNull()?.results.orEmpty().forEach { p ->
            if (p.fullLogoUrl.isNotBlank()) merged[p.providerId] = p.fullLogoUrl
        }
        if (merged.isNotEmpty()) Result.success(merged)
        else Result.failure(tvRes.exceptionOrNull() ?: movieRes.exceptionOrNull() ?: Exception("Provider logos unavailable"))
    }

    suspend fun getExternalImdbId(tmdbId: Int, isTv: Boolean): String? = withContext(Dispatchers.IO) {
        if (tmdbId <= 0) return@withContext null
        val type = if (isTv) "tv" else "movie"
        val res = fetchData<TmdbExternalIdsResponse>("$baseUrl/$type/$tmdbId/external_ids?api_key=$apiKey")
        res.getOrNull()?.imdbId?.trim()?.takeIf { it.startsWith("tt", ignoreCase = true) }
    }

    suspend fun resolveImdbIdByTitle(
        query: String,
        isSeries: Boolean,
        year: String = ""
    ): String? = withContext(Dispatchers.IO) {
        val cleaned = query.trim()
        if (cleaned.isBlank()) return@withContext null
        val results = searchMulti(cleaned).getOrNull().orEmpty()
        val expectedType = if (isSeries) "tv" else "movie"
        val yearDigits = Regex("""(19|20)\d{2}""").find(year)?.value
        val candidates = results.filter { it.mediaType == expectedType }.ifEmpty {
            results.filter { it.mediaType == "movie" || it.mediaType == "tv" }
        }
        val best = candidates.firstOrNull { c ->
            val candYear = c.releaseDate?.take(4) ?: c.firstAirDate?.take(4)
            yearDigits != null && candYear == yearDigits
        } ?: candidates.firstOrNull() ?: return@withContext null
        getExternalImdbId(best.id, isTv = best.mediaType == "tv")
    }

    suspend fun getActorFilmography(
        personId: Int,
        actorName: String
    ): Result<List<ContentItem>> = withContext(Dispatchers.IO) {
        val cleanName = actorName.trim()
        val cacheKey = if (personId > 0) "id:$personId" else "name:${cleanName.lowercase()}"
        actorCreditsCache[cacheKey]?.let { cached ->
            if (cached.isNotEmpty()) return@withContext Result.success(cached)
        }

        val resolvedId = if (personId > 0) {
            personId
        } else if (cleanName.isNotBlank()) {
            val encoded = encodeQuery(cleanName)
            val searchRes = fetchData<TmdbResponse<TmdbPersonSearchResult>>(
                "$baseUrl/search/person?api_key=$apiKey&language=$defaultLanguage&query=$encoded"
            )
            val people = searchRes.getOrNull()?.results.orEmpty()
            (people.firstOrNull { it.name.equals(cleanName, ignoreCase = true) } ?: people.firstOrNull())?.id ?: 0
        } else {
            0
        }

        if (resolvedId <= 0) {
            return@withContext Result.failure(Exception("Oyuncu kaydı bulunamadı."))
        }

        fetchData<TmdbPersonCombinedCreditsResponse>(
            "$baseUrl/person/$resolvedId/combined_credits?api_key=$apiKey&language=$defaultLanguage"
        ).map { response ->
            val items = response.cast.orEmpty()
                .filter { credit ->
                    (credit.mediaType == "movie" || credit.mediaType == "tv") &&
                        credit.displayTitle.isNotBlank() &&
                        credit.fullPosterUrl.isNotBlank()
                }
                .sortedWith(
                    compareByDescending<TmdbPersonCreditItem> { (it.voteCount ?: 0) >= 25 }
                        .thenByDescending { it.popularity ?: 0.0 }
                        .thenByDescending { it.voteAverage ?: 0.0 }
                )
                .distinctBy { "${it.mediaType}:${it.id}" }
                .take(60)
                .map { credit ->
                    val isTv = credit.mediaType == "tv"
                    val title = credit.displayTitle
                    val detailPath = if (isTv) "tv" else "movie"
                    ContentItem(
                        id = "actor_${resolvedId}_${detailPath}_${credit.id}",
                        title = title,
                        posterUrl = credit.fullPosterUrl,
                        detailUrl = "tmdb://$detailPath/${credit.id}?title=${URLEncoder.encode(title, "UTF-8")}",
                        category = if (isTv) "Dizi" else "Film",
                        providerName = credit.character?.trim()?.takeIf { it.isNotBlank() }.orEmpty(),
                        year = credit.releaseYear,
                        rating = DiscoveryCatalogs.formatImdbScore(credit.voteAverage)
                    )
                }
            if (items.isNotEmpty()) {
                actorCreditsCache[cacheKey] = items
            }
            items
        }
    }

    suspend fun getPersonDetail(personId: Int): Result<TmdbPersonDetailResponse> = withContext(Dispatchers.IO) {
        if (personId <= 0) return@withContext Result.failure(Exception("Geçersiz oyuncu ID"))
        val primaryResult = fetchData<TmdbPersonDetailResponse>(
            "$baseUrl/person/$personId?api_key=$apiKey&language=$defaultLanguage&append_to_response=combined_credits"
        )
        val primary = primaryResult.getOrNull() ?: return@withContext primaryResult
        if (!primary.biography.isNullOrBlank()) {
            return@withContext primaryResult
        }
        val englishFallback = fetchData<TmdbPersonDetailResponse>(
            "$baseUrl/person/$personId?api_key=$apiKey&language=en-US"
        ).getOrNull()
        if (englishFallback != null && !englishFallback.biography.isNullOrBlank()) {
            Result.success(
                primary.copy(
                    biography = englishFallback.biography,
                    birthday = primary.birthday?.takeIf { it.isNotBlank() } ?: englishFallback.birthday,
                    placeOfBirth = primary.placeOfBirth?.takeIf { it.isNotBlank() } ?: englishFallback.placeOfBirth,
                    knownForDepartment = primary.knownForDepartment?.takeIf { it.isNotBlank() } ?: englishFallback.knownForDepartment
                )
            )
        } else {
            primaryResult
        }
    }

    private inline fun <reified T> fetchData(url: String): Result<T> {
        return try {
            val request = Request.Builder().url(url).build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) throw Exception("HTTP ${response.code}")

                val body = response.body?.string() ?: throw Exception("Empty body")
                val data = gson.fromJson<T>(body, object : TypeToken<T>() {}.type)
                Result.success(data)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    internal companion object {
        private fun encodeQueryParam(value: String): String =
            URLEncoder.encode(value.trim(), "UTF-8")

        fun buildDiscoverMovieQueryUrl(
            baseUrl: String = "https://api.themoviedb.org/3",
            apiKey: String = "test",
            language: String = "tr-TR",
            sortBy: String = "popularity.desc",
            page: Int = 1,
            validGenres: List<Int> = emptyList(),
            requireAllGenres: Boolean = false,
            validWithoutGenres: List<Int> = emptyList(),
            certificationCountry: String? = null,
            certificationLte: String? = null,
            validProviders: List<Int> = emptyList(),
            validCompanies: List<Int> = emptyList(),
            watchRegion: String? = null,
            withWatchMonetizationTypes: String? = null,
            withOriginCountry: String? = null,
            withOriginalLanguage: String? = null,
            withoutOriginalLanguage: String? = null,
            primaryReleaseDateGte: String? = null,
            primaryReleaseDateLte: String? = null,
            validCast: List<Int> = emptyList(),
            voteCountGte: Int? = null,
            voteAverageGte: Double? = null
        ): String = buildString {
            append("$baseUrl/discover/movie?api_key=$apiKey&language=$language&sort_by=$sortBy&page=$page&include_adult=false")
            if (validGenres.isNotEmpty()) {
                val sep = if (requireAllGenres) "," else "|"
                append("&with_genres=${validGenres.joinToString(sep)}")
            }
            if (validWithoutGenres.isNotEmpty()) {
                append("&without_genres=${validWithoutGenres.joinToString(",")}")
            }
            if (!certificationCountry.isNullOrBlank() && !certificationLte.isNullOrBlank()) {
                append("&certification_country=${encodeQueryParam(certificationCountry)}")
                append("&certification.lte=${encodeQueryParam(certificationLte)}")
            }
            if (validProviders.isNotEmpty()) {
                append("&with_watch_providers=${validProviders.joinToString("|")}")
            }
            if (validCompanies.isNotEmpty()) {
                append("&with_companies=${validCompanies.joinToString("|")}")
            }
            if (!watchRegion.isNullOrBlank()) {
                append("&watch_region=${encodeQueryParam(watchRegion)}")
            }
            if (!withWatchMonetizationTypes.isNullOrBlank()) {
                append("&with_watch_monetization_types=${encodeQueryParam(withWatchMonetizationTypes)}")
            }
            if (!withOriginCountry.isNullOrBlank()) {
                append("&with_origin_country=${encodeQueryParam(withOriginCountry)}")
            }
            if (!withOriginalLanguage.isNullOrBlank()) {
                append("&with_original_language=${encodeQueryParam(withOriginalLanguage)}")
            }
            if (!withoutOriginalLanguage.isNullOrBlank()) {
                append("&without_original_language=${encodeQueryParam(withoutOriginalLanguage)}")
            }
            if (!primaryReleaseDateGte.isNullOrBlank()) {
                append("&primary_release_date.gte=${encodeQueryParam(primaryReleaseDateGte)}")
            }
            if (!primaryReleaseDateLte.isNullOrBlank()) {
                append("&primary_release_date.lte=${encodeQueryParam(primaryReleaseDateLte)}")
            }
            if (validCast.isNotEmpty()) {
                append("&with_cast=${validCast.joinToString("|")}")
            }
            if (voteCountGte != null && voteCountGte > 0) {
                append("&vote_count.gte=$voteCountGte")
            }
            if (voteAverageGte != null && voteAverageGte > 0.0) {
                append("&vote_average.gte=$voteAverageGte")
            }
        }

        fun buildDiscoverTvQueryUrl(
            baseUrl: String = "https://api.themoviedb.org/3",
            apiKey: String = "test",
            language: String = "tr-TR",
            sortBy: String = "popularity.desc",
            page: Int = 1,
            validGenres: List<Int> = emptyList(),
            requireAllGenres: Boolean = false,
            validWithoutGenres: List<Int> = emptyList(),
            validProviders: List<Int> = emptyList(),
            validCompanies: List<Int> = emptyList(),
            watchRegion: String? = null,
            withWatchMonetizationTypes: String? = null,
            withOriginCountry: String? = null,
            validNetworks: List<Int> = emptyList(),
            withOriginalLanguage: String? = null,
            withoutOriginalLanguage: String? = null,
            firstAirDateGte: String? = null,
            firstAirDateLte: String? = null,
            voteCountGte: Int? = null,
            voteAverageGte: Double? = null
        ): String = buildString {
            append("$baseUrl/discover/tv?api_key=$apiKey&language=$language&sort_by=$sortBy&page=$page&include_adult=false")
            if (validGenres.isNotEmpty()) {
                val sep = if (requireAllGenres) "," else "|"
                append("&with_genres=${validGenres.joinToString(sep)}")
            }
            if (validWithoutGenres.isNotEmpty()) {
                append("&without_genres=${validWithoutGenres.joinToString(",")}")
            }
            if (validProviders.isNotEmpty()) {
                append("&with_watch_providers=${validProviders.joinToString("|")}")
            }
            if (validCompanies.isNotEmpty()) {
                append("&with_companies=${validCompanies.joinToString("|")}")
            }
            if (!watchRegion.isNullOrBlank()) {
                append("&watch_region=${encodeQueryParam(watchRegion)}")
            }
            if (!withWatchMonetizationTypes.isNullOrBlank()) {
                append("&with_watch_monetization_types=${encodeQueryParam(withWatchMonetizationTypes)}")
            }
            if (!withOriginCountry.isNullOrBlank()) {
                append("&with_origin_country=${encodeQueryParam(withOriginCountry)}")
            }
            if (validNetworks.isNotEmpty()) {
                append("&with_networks=${validNetworks.joinToString("|")}")
            }
            if (!withOriginalLanguage.isNullOrBlank()) {
                append("&with_original_language=${encodeQueryParam(withOriginalLanguage)}")
            }
            if (!withoutOriginalLanguage.isNullOrBlank()) {
                append("&without_original_language=${encodeQueryParam(withoutOriginalLanguage)}")
            }
            if (!firstAirDateGte.isNullOrBlank()) {
                append("&first_air_date.gte=${encodeQueryParam(firstAirDateGte)}")
            }
            if (!firstAirDateLte.isNullOrBlank()) {
                append("&first_air_date.lte=${encodeQueryParam(firstAirDateLte)}")
            }
            if (voteCountGte != null && voteCountGte > 0) {
                append("&vote_count.gte=$voteCountGte")
            }
            if (voteAverageGte != null && voteAverageGte > 0.0) {
                append("&vote_average.gte=$voteAverageGte")
            }
        }
    }
}
