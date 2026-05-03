package com.example.nebula_mobile.data.repository

import com.example.nebula_mobile.data.remote.MetadataResponse
import com.example.nebula_mobile.data.remote.TmdbMovieDto
import com.example.nebula_mobile.data.remote.TvDetailsResponse

interface MovieRepository {
    suspend fun getTrending(type: String, page: Int): List<NebulaMovie>
    suspend fun getPopularMovies(page: Int): List<NebulaMovie>
    suspend fun getPopularTV(page: Int): List<NebulaMovie>
    suspend fun search(query: String): List<NebulaMovie>
    suspend fun getDetails(id: String, type: String): NebulaMovie?
    suspend fun getMetadataBatch(batch: String): MetadataResponse
    suspend fun getTvDetails(id: String): TvDetailsResponse?
    suspend fun discover(
        type: String,
        page: Int,
        genres: String? = null,
        sortBy: String? = "popularity.desc",
        voteAverageGte: Double? = null,
        voteCountGte: Int? = null,
        releaseYear: Int? = null,
        withCast: String? = null,
        region: String? = null
    ): List<NebulaMovie>

    suspend fun getRecommendations(id: String, type: String): List<NebulaMovie>
    suspend fun getStream(id: String, type: String, season: Int? = null, episode: Int? = null): com.example.nebula_mobile.data.remote.StreamResponse
    suspend fun getSeasonDetails(id: String, season: Int): com.example.nebula_mobile.data.remote.SeasonDetailsResponse?
    suspend fun getTrendingActors(): List<NebulaCast>
}

data class NebulaMovie(
    val id: String,
    val title: String,
    val description: String,
    val image: String,
    val backdrop: String,
    val genre: String,
    val year: Int,
    val releaseDate: String?,
    val voteCount: Int?,
    val imdb: Double?,
    val type: String,
    var clearLogo: String? = null,
    var fanartBackground: String? = null,
    val duration: String? = null,
    val cast: List<NebulaCast> = emptyList(),
    val similar: List<NebulaMovie> = emptyList()
)

data class NebulaCast(
    val id: Int,
    val name: String,
    val role: String,
    val avatar: String
)
