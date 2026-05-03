package com.example.nebula_mobile.data.repository

import com.example.nebula_mobile.BuildConfig
import com.example.nebula_mobile.data.remote.TvDetailsResponse
import com.example.nebula_mobile.data.remote.MetadataResponse
import com.example.nebula_mobile.data.remote.NebulaApiService
import com.example.nebula_mobile.data.remote.TmdbApiService
import com.example.nebula_mobile.data.remote.TmdbMovieDto
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class MovieRepositoryImpl @Inject constructor(
    private val tmdbApi: TmdbApiService,
    private val nebulaApi: NebulaApiService
) : MovieRepository {

    private val apiKey = BuildConfig.TMDB_API_KEY
    private val imageBaseUrl = "https://image.tmdb.org/t/p/w500"
    private val backdropBaseUrl = "https://image.tmdb.org/t/p/original"

    override suspend fun getMetadataBatch(batch: String): MetadataResponse {
        return nebulaApi.getMetadataBatch(batch)
    }

    private fun proxyImage(url: String?): String {
        if (url == null) return ""
        val baseUrl = BuildConfig.API_BASE_URL.removeSuffix("/")
        return "$baseUrl/image?url=${java.net.URLEncoder.encode(url, "UTF-8")}"
    }

    override suspend fun getTrending(type: String, page: Int): List<NebulaMovie> {
        return try {
            val response = tmdbApi.getTrending(type, page)
            response.results.map { normalizeMovie(it, it.mediaType ?: (if (type == "all") "movie" else type)) }
        } catch (e: Exception) {
            emptyList()
        }
    }

    override suspend fun getPopularMovies(page: Int): List<NebulaMovie> {
        return try {
            val response = tmdbApi.getPopularMovies(page)
            response.results.map { normalizeMovie(it, "movie") }
        } catch (e: Exception) {
            emptyList()
        }
    }

    override suspend fun getPopularTV(page: Int): List<NebulaMovie> {
        return try {
            val response = tmdbApi.getPopularTV(page)
            response.results.map { normalizeMovie(it, "tv") }
        } catch (e: Exception) {
            emptyList()
        }
    }

    override suspend fun search(query: String): List<NebulaMovie> {
        return try {
            val response = tmdbApi.searchMulti(query)
            response.results
                .filter { it.mediaType == "movie" || it.mediaType == "tv" }
                .map { normalizeMovie(it, it.mediaType!!) }
        } catch (e: Exception) {
            emptyList()
        }
    }

    override suspend fun getDetails(id: String, type: String): NebulaMovie? {
        return try {
            val dto = tmdbApi.getDetails(type, id)
            normalizeMovie(dto, type).copy(
                cast = dto.credits?.cast?.take(12)?.map { castDto ->
                    NebulaCast(
                        id = castDto.id,
                        name = castDto.name,
                        role = castDto.character ?: "Unknown",
                        avatar = if (castDto.profilePath != null) "$imageBaseUrl${castDto.profilePath}" else "https://i.pravatar.cc/150?u=${castDto.name}"
                    )
                } ?: emptyList(),
                similar = dto.recommendations?.results?.map { normalizeMovie(it, type) } ?: emptyList()
            )
        } catch (e: Exception) {
            null
        }
    }

    override suspend fun getTvDetails(id: String): TvDetailsResponse? {
        return try {
            android.util.Log.d("MovieRepository", "Fetching TV details for: $id")
            val response = nebulaApi.getTvDetails(id)
            android.util.Log.d("MovieRepository", "TV details success: ${response.seasons.size} seasons")
            response
        } catch (e: Exception) {
            android.util.Log.e("MovieRepository", "TV details error for $id: ${e.message}", e)
            null
        }
    }

    override suspend fun getSeasonDetails(id: String, season: Int): com.example.nebula_mobile.data.remote.SeasonDetailsResponse? {
        return try {
            nebulaApi.getSeasonDetails(id, season)
        } catch (e: Exception) {
            null
        }
    }

    override suspend fun getStream(id: String, type: String, season: Int?, episode: Int?): com.example.nebula_mobile.data.remote.StreamResponse {
        return nebulaApi.getStream(id, type, season, episode)
    }

    override suspend fun discover(
        type: String,
        page: Int,
        genres: String?,
        sortBy: String?,
        voteAverageGte: Double?,
        voteCountGte: Int?,
        releaseYear: Int?,
        withCast: String?,
        region: String?
    ): List<NebulaMovie> {
        return try {
            val response = tmdbApi.discover(
                type = type,
                page = page,
                withGenres = genres,
                sortBy = sortBy,
                voteAverageGte = voteAverageGte,
                voteCountGte = voteCountGte,
                releaseYear = releaseYear,
                withCast = withCast,
                withOriginCountry = region
            )
            response.results.map { normalizeMovie(it, type) }
        } catch (e: Exception) {
            emptyList()
        }
    }

    override suspend fun getRecommendations(id: String, type: String): List<NebulaMovie> {
        return try {
            val response = tmdbApi.getRecommendations(type, id)
            response.results.map { normalizeMovie(it, type) }
        } catch (e: Exception) {
            emptyList()
        }
    }

    override suspend fun getTrendingActors(): List<NebulaCast> {
        return try {
            val response = tmdbApi.getTrendingPeople(1)
            response.results.take(15).map { person ->
                NebulaCast(
                    id = person.id,
                    name = person.name,
                    role = person.department ?: "Actor",
                    avatar = if (person.profilePath != null) "$imageBaseUrl${person.profilePath}" else "https://i.pravatar.cc/150?u=${person.name}"
                )
            }
        } catch (e: Exception) {
            emptyList()
        }
    }

    private fun normalizeMovie(item: TmdbMovieDto, type: String): NebulaMovie {
        val dateStr = item.releaseDate ?: item.firstAirDate ?: "2024"
        val year = try { dateStr.substring(0, 4).toInt() } catch (e: Exception) { 2024 }
        
        return NebulaMovie(
            id = item.id.toString(),
            title = item.title ?: item.name ?: "Unknown Title",
            description = item.overview ?: "No overview available.",
            image = proxyImage(if (item.posterPath != null) "$imageBaseUrl${item.posterPath}" else null),
            backdrop = proxyImage(if (item.backdropPath != null) "$backdropBaseUrl${item.backdropPath}" else null),
            genre = item.genres?.joinToString(", ") { it.name } 
                ?: item.genreIds?.joinToString(", ") { GENRE_MAP[it] ?: "Unknown" }
                ?: "Unknown Genre",
            year = year,
            releaseDate = item.releaseDate ?: item.firstAirDate,
            voteCount = item.voteCount,
            imdb = item.voteAverage?.let { Math.round(it * 10.0) / 10.0 },
            type = type,
            duration = item.runtime?.let { "${it}m" }
        )
    }

    companion object {
        val GENRE_MAP = mapOf(
            28 to "Action", 12 to "Adventure", 16 to "Animation", 35 to "Comedy", 80 to "Crime",
            99 to "Documentary", 18 to "Drama", 10751 to "Family", 14 to "Fantasy", 36 to "History",
            27 to "Horror", 10402 to "Music", 9648 to "Mystery", 10749 to "Romance", 878 to "Sci-Fi",
            10770 to "TV Movie", 53 to "Thriller", 10752 to "War", 37 to "Western"
        )
    }
}
