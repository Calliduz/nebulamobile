package com.example.nebula_mobile.data.remote

import com.squareup.moshi.JsonClass
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

interface NebulaApiService {
    @GET("metadata")
    suspend fun getMetadataBatch(@Query("batch") batch: String): MetadataResponse

    @GET("tv-details/{tmdbId}")
    suspend fun getTvDetails(@Path("tmdbId") tmdbId: String): TvDetailsResponse

    @GET("tv-details/{tmdbId}/season/{seasonNum}")
    suspend fun getSeasonDetails(
        @Path("tmdbId") tmdbId: String,
        @Path("seasonNum") seasonNum: Int
    ): SeasonDetailsResponse

    @GET("stream")
    suspend fun getStream(
        @Query("tmdbId") tmdbId: String,
        @Query("type") type: String,
        @Query("season") season: Int?,
        @Query("episode") episode: Int?
    ): StreamResponse
}

@JsonClass(generateAdapter = true)
data class MetadataResponse(val results: List<MetadataDto>)

@JsonClass(generateAdapter = true)
data class MetadataDto(val id: String, val logoUrl: String?, val backgroundUrl: String?)

@JsonClass(generateAdapter = true)
data class TvDetailsResponse(val number_of_seasons: Int, val seasons: List<SeasonDto>)

@JsonClass(generateAdapter = true)
data class SeasonDto(val season_number: Int, val episode_count: Int, val name: String?)

@JsonClass(generateAdapter = true)
data class SeasonDetailsResponse(val episodes: List<EpisodeDetailsDto>?)

@JsonClass(generateAdapter = true)
data class EpisodeDetailsDto(
    val episode_number: Int,
    val name: String?,
    val overview: String?,
    val still_path: String?
)
