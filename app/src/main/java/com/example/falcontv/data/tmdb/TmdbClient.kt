package com.example.falcontv.data.tmdb

import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request

class TmdbClient(private val apiKey: String) {
    private val client = OkHttpClient()
    private val gson = Gson()
    private val baseUrl = "https://api.themoviedb.org/3"
    private val defaultLanguage = "tr-TR"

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
        fetchData<TmdbResponse<TmdbMovie>>("$baseUrl/search/movie?api_key=$apiKey&language=$defaultLanguage&query=$query")
            .map { it.results }
    }

    private inline fun <reified T> fetchData(url: String): Result<T> {
        return try {
            val request = Request.Builder().url(url).build()
            val response = client.newCall(request).execute()
            if (!response.isSuccessful) throw Exception("HTTP ${response.code}")

            val body = response.body?.string() ?: throw Exception("Empty body")
            val data = gson.fromJson<T>(body, object : TypeToken<T>() {}.type)
            Result.success(data)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
