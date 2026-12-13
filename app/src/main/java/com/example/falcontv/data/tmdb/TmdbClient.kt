package com.example.falcontv.data.tmdb

import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

class TmdbClient(private val apiKey: String) {
    private val client = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .writeTimeout(12, TimeUnit.SECONDS)
        .build()
    private val gson = Gson()
    private val baseUrl = "https://api.themoviedb.org/3"
    private val defaultLanguage = "tr-TR"

    private fun encodeQuery(query: String): String =
        URLEncoder.encode(query.trim(), "UTF-8")

    suspend fun getTrendingMovies(): Result<List<TmdbMovie>> = withContext(Dispatchers.IO) {
        fetchData<TmdbResponse<TmdbMovie>>("$baseUrl/trending/movie/week?api_key=$apiKey&language=$defaultLanguage")
            .map { it.results }
    }

    suspend fun getTrendingTvShows(): Result<List<TmdbTvShow>> = withContext(Dispatchers.IO) {
        fetchData<TmdbResponse<TmdbTvShow>>("$baseUrl/trending/tv/week?api_key=$apiKey&language=$defaultLanguage")
            .map { it.results }
    }

    suspend fun getPopularMovies(): Result<List<TmdbMovie>> = withContext(Dispatchers.IO) {
        fetchData<TmdbResponse<TmdbMovie>>("$baseUrl/movie/popular?api_key=$apiKey&language=$defaultLanguage")
            .map { it.results }
    }

    suspend fun searchMovies(query: String): Result<List<TmdbMovie>> = withContext(Dispatchers.IO) {
        val encoded = encodeQuery(query)
        fetchData<TmdbResponse<TmdbMovie>>("$baseUrl/search/movie?api_key=$apiKey&language=$defaultLanguage&query=$encoded")
            .map { it.results }
    }

    suspend fun getMovieDetails(movieId: Int): Result<TmdbMovieDetail> = withContext(Dispatchers.IO) {
        fetchData<TmdbMovieDetail>("$baseUrl/movie/$movieId?api_key=$apiKey&language=$defaultLanguage&append_to_response=credits,videos&include_video_language=en,null")
    }

    suspend fun getTvDetails(tvId: Int): Result<TmdbTvDetail> = withContext(Dispatchers.IO) {
        fetchData<TmdbTvDetail>("$baseUrl/tv/$tvId?api_key=$apiKey&language=$defaultLanguage&append_to_response=credits,videos&include_video_language=en,null")
    }

    suspend fun getTvSeasonDetails(tvId: Int, seasonNumber: Int): Result<TmdbTvSeasonDetail> =
        withContext(Dispatchers.IO) {
            fetchData<TmdbTvSeasonDetail>(
                "$baseUrl/tv/$tvId/season/$seasonNumber?api_key=$apiKey&language=$defaultLanguage"
            )
        }

    suspend fun searchMulti(query: String): Result<List<TmdbSearchResult>> = withContext(Dispatchers.IO) {
        val encoded = encodeQuery(query)
        fetchData<TmdbResponse<TmdbSearchResult>>("$baseUrl/search/multi?api_key=$apiKey&language=$defaultLanguage&query=$encoded")
            .map { it.results }
    }

    suspend fun discoverMovies(
        genreId: Int? = null,
        watchProviderId: Int? = null,
        watchRegion: String = "TR",
        page: Int = 1
    ): Result<List<TmdbMovie>> = withContext(Dispatchers.IO) {
        val url = buildString {
            append("$baseUrl/discover/movie?api_key=$apiKey&language=$defaultLanguage&sort_by=popularity.desc&page=$page")
            if (genreId != null && genreId > 0) append("&with_genres=$genreId")
            if (watchProviderId != null && watchProviderId > 0) {
                append("&with_watch_providers=$watchProviderId&watch_region=$watchRegion")
            }
        }
        fetchData<TmdbResponse<TmdbMovie>>(url).map { it.results }
    }

    suspend fun discoverTvShows(
        genreId: Int? = null,
        watchProviderId: Int? = null,
        networkId: Int? = null,
        watchRegion: String = "TR",
        page: Int = 1
    ): Result<List<TmdbTvShow>> = withContext(Dispatchers.IO) {
        val url = buildString {
            append("$baseUrl/discover/tv?api_key=$apiKey&language=$defaultLanguage&sort_by=popularity.desc&page=$page")
            if (genreId != null && genreId > 0) append("&with_genres=$genreId")
            if (watchProviderId != null && watchProviderId > 0) {
                append("&with_watch_providers=$watchProviderId&watch_region=$watchRegion")
            }
            if (networkId != null && networkId > 0) {
                append("&with_networks=$networkId")
            }
        }
        fetchData<TmdbResponse<TmdbTvShow>>(url).map { it.results }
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
}
