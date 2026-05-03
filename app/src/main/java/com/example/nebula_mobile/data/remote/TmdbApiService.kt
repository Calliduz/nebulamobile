package com.example.nebula_mobile.data.remote

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

interface TmdbApiService {
    @GET("trending/{type}/day")
    suspend fun getTrending(
        @Path("type") type: String,
        @Query("page") page: Int
    ): TmdbResponse

    @GET("movie/popular")
    suspend fun getPopularMovies(
        @Query("page") page: Int
    ): TmdbResponse

    @GET("tv/popular")
    suspend fun getPopularTV(
        @Query("page") page: Int
    ): TmdbResponse

    @GET("search/multi")
    suspend fun searchMulti(
        @Query("query") query: String
    ): TmdbResponse

    @GET("{type}/{id}")
    suspend fun getDetails(
        @Path("type") type: String,
        @Path("id") id: String,
        @Query("append_to_response") append: String = "videos,recommendations,credits"
    ): TmdbMovieDto

    @GET("discover/{type}")
    suspend fun discover(
        @Path("type") type: String,
        @Query("page") page: Int,
        @Query("with_genres") withGenres: String? = null,
        @Query("sort_by") sortBy: String? = "popularity.desc",
        @Query("vote_average.gte") voteAverageGte: Double? = null,
        @Query("vote_count.gte") voteCountGte: Int? = null,
        @Query("primary_release_year") releaseYear: Int? = null,
        @Query("with_cast") withCast: String? = null,
        @Query("with_origin_country") withOriginCountry: String? = null
    ): TmdbResponse

    @GET("{type}/{id}/recommendations")
    suspend fun getRecommendations(
        @Path("type") type: String,
        @Path("id") id: String,
        @Query("page") page: Int = 1
    ): TmdbResponse

    @GET("trending/person/day")
    suspend fun getTrendingPeople(
        @Query("page") page: Int = 1
    ): TmdbPersonResponse
}

@JsonClass(generateAdapter = true)
data class TmdbResponse(
    val results: List<TmdbMovieDto>
)

@JsonClass(generateAdapter = true)
data class TmdbMovieDto(
    val id: Int,
    val title: String?,
    val name: String?,
    val overview: String?,
    @Json(name = "poster_path") val posterPath: String?,
    @Json(name = "backdrop_path") val backdropPath: String?,
    @Json(name = "genre_ids") val genreIds: List<Int>?,
    val genres: List<TmdbGenreDto>?,
    @Json(name = "release_date") val releaseDate: String?,
    @Json(name = "first_air_date") val firstAirDate: String?,
    @Json(name = "vote_average") val voteAverage: Double?,
    @Json(name = "vote_count") val voteCount: Int?,
    @Json(name = "media_type") val mediaType: String?,
    val runtime: Int?,
    val credits: TmdbCreditsDto?,
    val recommendations: TmdbResponse?,
    val videos: TmdbVideosDto?
)

@JsonClass(generateAdapter = true)
data class TmdbGenreDto(val name: String)

@JsonClass(generateAdapter = true)
data class TmdbCreditsDto(val cast: List<TmdbCastDto>)

@JsonClass(generateAdapter = true)
data class TmdbCastDto(
    val id: Int,
    val name: String,
    val character: String?,
    @Json(name = "profile_path") val profilePath: String?
)

@JsonClass(generateAdapter = true)
data class TmdbVideosDto(val results: List<TmdbVideoDto>)

@JsonClass(generateAdapter = true)
data class TmdbVideoDto(
    val key: String,
    val type: String
)

@JsonClass(generateAdapter = true)
data class TmdbPersonResponse(
    val results: List<TmdbPersonDto>
)

@JsonClass(generateAdapter = true)
data class TmdbPersonDto(
    val id: Int,
    val name: String,
    @Json(name = "profile_path") val profilePath: String?,
    @Json(name = "known_for_department") val department: String?
)
