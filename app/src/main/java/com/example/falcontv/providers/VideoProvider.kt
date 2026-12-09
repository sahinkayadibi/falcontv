package com.example.falcontv.providers

interface VideoProvider {
    val name: String
    val baseUrl: String

    suspend fun search(query: String): List<SearchResponse>

    suspend fun getDetails(url: String): MovieDetails
}
