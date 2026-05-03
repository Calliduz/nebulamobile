package com.example.nebula_mobile.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.nebula_mobile.data.local.PreferenceManager
import com.example.nebula_mobile.data.repository.MovieRepository
import com.example.nebula_mobile.data.repository.NebulaMovie
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val repository: MovieRepository,
    val preferenceManager: PreferenceManager
) : ViewModel() {

    private val _uiState = MutableStateFlow<HomeUiState>(HomeUiState.Loading)
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    private val _historyState = MutableStateFlow<List<NebulaMovie>>(emptyList())
    val historyState: StateFlow<List<NebulaMovie>> = _historyState.asStateFlow()

    private val _myListState = MutableStateFlow<List<NebulaMovie>>(emptyList())
    val myListState: StateFlow<List<NebulaMovie>> = _myListState.asStateFlow()

    private val _sortBy = MutableStateFlow("Trending")
    val sortBy = _sortBy.asStateFlow()

    val sortOptions = listOf("Trending", "Rating", "Newest", "Release", "Mission Count")

    init {
        // Load initial history and mylist
        _historyState.value = preferenceManager.getHistory()
        _myListState.value = preferenceManager.getMyList()
        fetchHomeData()
    }

    fun setSortBy(sort: String) {
        if (_sortBy.value != sort) {
            _sortBy.value = sort
            fetchHomeData()
        }
    }

    fun randomize() {
        fetchHomeData(isRandom = true)
    }

    fun fetchHomeData(isRandom: Boolean = false) {
        viewModelScope.launch {
            val currentState = _uiState.value
            if (currentState is HomeUiState.Success) {
                _uiState.value = currentState.copy(isRefreshing = true)
            } else {
                _uiState.value = HomeUiState.Loading
            }
            
            try {
                val globalShown = mutableSetOf<String>()
                
                // Deduplication helper
                fun filterUnique(movies: List<NebulaMovie>): List<NebulaMovie> {
                    val filtered = movies.filter { it.id !in globalShown }
                    filtered.forEach { globalShown.add(it.id) }
                    return filtered
                }

                // Fetch multiple pages for better diversity
                val trending = repository.getTrending("all", 1) + repository.getTrending("all", 2)
                val popularMovies = repository.getPopularMovies(1) + repository.getPopularMovies(2)
                val popularTV = repository.getPopularTV(1) + repository.getPopularTV(2)
                
                // Update history and mylist state flows
                val history = preferenceManager.getHistory()
                val myList = preferenceManager.getMyList()
                _historyState.value = history
                _myListState.value = myList

                val allProgress = preferenceManager.getAllProgress()
                
                // --- Construct Rows ---
                val allRows = mutableListOf<MovieRow>()
                
                // 1. Continue Watching
                if (allProgress.isNotEmpty()) {
                    val continueWatchingMovies = mutableListOf<NebulaMovie>()
                    val processedIds = mutableSetOf<String>()
                    
                    for (prog in allProgress) {
                        if (prog.movieId !in processedIds) {
                            val movie = history.find { it.id == prog.movieId } 
                                ?: myList.find { it.id == prog.movieId }
                                ?: repository.getDetails(prog.movieId, prog.type)
                            
                            if (movie != null) {
                                continueWatchingMovies.add(movie)
                                processedIds.add(prog.movieId)
                            }
                        }
                        if (continueWatchingMovies.size >= 15) break
                    }
                    if (continueWatchingMovies.isNotEmpty()) {
                        allRows.add(MovieRow("Continue Watching", continueWatchingMovies))
                    }
                }
                
                // 2. My List Row
                if (myList.isNotEmpty()) {
                    allRows.add(MovieRow("My List", filterUnique(myList.take(20))))
                }
                
                // 3. Trending Now
                allRows.add(MovieRow("Trending Now", filterUnique(trending)))
                
                // Personalized Rows
                if (history.isNotEmpty()) {
                    val lastWatched = history.first()
                    try {
                        val recs = repository.getRecommendations(lastWatched.id, lastWatched.type)
                        if (recs.isNotEmpty()) {
                            allRows.add(MovieRow("Since you watched ${lastWatched.title}", filterUnique(recs.take(20))))
                        }
                    } catch (e: Exception) { }
                    
                    try {
                        val movieWithCast = repository.getDetails(history.first().id, history.first().type)
                        val actor = movieWithCast?.cast?.firstOrNull()
                        if (actor != null) {
                            val actorMovies = repository.discover("movie", 1, withCast = actor.id.toString()) + repository.discover("movie", 2, withCast = actor.id.toString())
                            val filteredActorMovies = filterUnique(actorMovies.take(20))
                            if (filteredActorMovies.size >= 5) {
                                allRows.add(MovieRow("Actor Spotlight: ${actor.name}", filteredActorMovies))
                            }
                        }
                    } catch (e: Exception) { }
                }

                // Global Feed Rows
                // Global Feed Rows - Fetch 2 pages for each to ensure enough content after filtering
                val acclaimed = repository.discover("movie", 1, voteAverageGte = 8.0, voteCountGte = 1000) + repository.discover("movie", 2, voteAverageGte = 8.0, voteCountGte = 1000)
                val sciFi = repository.discover("movie", 1, genres = "878") + repository.discover("movie", 2, genres = "878")
                val animation = repository.discover("movie", 1, genres = "16") + repository.discover("movie", 2, genres = "16")
                val action = repository.discover("movie", 1, genres = "28") + repository.discover("movie", 2, genres = "28")
                val comedy = repository.discover("movie", 1, genres = "35") + repository.discover("movie", 2, genres = "35")
                val horror = repository.discover("movie", 1, genres = "27") + repository.discover("movie", 2, genres = "27")
                val drama = repository.discover("movie", 1, genres = "18") + repository.discover("movie", 2, genres = "18")
                val thriller = repository.discover("movie", 1, genres = "53") + repository.discover("movie", 2, genres = "53")
                val newIntel = repository.discover("movie", 1, releaseYear = 2025) + repository.discover("movie", 2, releaseYear = 2025)
                val awardWinning = repository.discover("movie", 1, voteAverageGte = 7.5, voteCountGte = 200) + repository.discover("movie", 2, voteAverageGte = 7.5, voteCountGte = 200)
                val space = repository.discover("movie", 1, genres = "878", sortBy = "revenue.desc")
                val crime = repository.discover("movie", 1, genres = "80")
                val adventure = repository.discover("movie", 1, genres = "12")
                val southKorea = repository.discover("movie", 1, region = "KR")
                val japan = repository.discover("movie", 1, region = "JP")
                
                // Add rows only if they have enough items (Netflix rows are usually full)
                // Also filter out things that are already fully watched
                fun addPopulatedRow(title: String, movies: List<NebulaMovie>, minSize: Int = 4) {
                    val filtered = filterUnique(movies).filter { movie ->
                        val progress = preferenceManager.getProgress(movie.id, movie.type, null, null)
                        progress == null || (progress.position.toFloat() / progress.duration.toFloat()) < 0.9f
                    }
                    if (filtered.size >= minSize) {
                        allRows.add(MovieRow(title, filtered))
                    }
                }

                addPopulatedRow("Acclaimed Cinema", acclaimed)
                addPopulatedRow("Sci-Fi Universe", sciFi)
                addPopulatedRow("Space Exploration", space)
                addPopulatedRow("Crime & Mystery", crime)
                addPopulatedRow("Animation Station", animation)
                addPopulatedRow("Adventure Awaits", adventure)
                addPopulatedRow("Action Packed", action)
                addPopulatedRow("Comedy Club", comedy)
                addPopulatedRow("Horror Night", horror)
                addPopulatedRow("Drama Collection", drama)
                addPopulatedRow("Psychological Thrillers", thriller)
                addPopulatedRow("New for 2025", newIntel)
                addPopulatedRow("Award Winning", awardWinning)
                addPopulatedRow("South Korean Cinema", southKorea)
                addPopulatedRow("Japanese Masterpieces", japan)

                var finalRows = allRows.filter { it.movies.isNotEmpty() }
                
                // Shuffle if randomized
                if (isRandom) {
                    finalRows = finalRows.shuffled()
                }

                val trendingActors = repository.getTrendingActors()

                _uiState.value = HomeUiState.Success(
                    featured = if (isRandom) trending.shuffled().take(10) else trending.take(10),
                    rows = finalRows,
                    trendingActors = trendingActors,
                    isRefreshing = false
                )

                val allInitialMovies = finalRows.flatMap { it.movies }.distinctBy { it.id }
                enrichWithMetadata(allInitialMovies)
            } catch (e: Exception) {
                _uiState.value = HomeUiState.Error(e.message ?: "Unknown Error")
            }
        }
    }

    private fun enrichWithMetadata(movies: List<NebulaMovie>) {
        viewModelScope.launch {
            try {
                val batchQuery = movies.joinToString(",") { "${it.id}:${it.type}" }
                val metadataResponse = repository.getMetadataBatch(batchQuery)
                
                val currentState = _uiState.value
                if (currentState is HomeUiState.Success) {
                    val enrichedRows = currentState.rows.map { row ->
                        row.copy(movies = row.movies.map { movie ->
                            val meta = metadataResponse.results.find { it.id == movie.id }
                            if (meta != null) {
                                movie.copy(clearLogo = meta.logoUrl, fanartBackground = meta.backgroundUrl)
                            } else movie
                        })
                    }
                    val enrichedFeatured = currentState.featured.map { movie ->
                        val meta = metadataResponse.results.find { it.id == movie.id }
                        if (meta != null) {
                            movie.copy(clearLogo = meta.logoUrl, fanartBackground = meta.backgroundUrl)
                        } else movie
                    }
                    _uiState.value = currentState.copy(featured = enrichedFeatured, rows = enrichedRows)
                }
            } catch (e: Exception) { }
        }
    }

    fun toggleMyList(movie: NebulaMovie) {
        preferenceManager.toggleMyList(movie)
        // Update the mylist state flow
        _myListState.value = preferenceManager.getMyList()
        // trigger recompose if we want, but since they'll likely use remember or launch an effect, we will do what we can
        val current = _uiState.value
        if (current is HomeUiState.Success) {
            _uiState.value = current.copy()
        }
    }

    fun removeFromHistory(movieId: String) {
        preferenceManager.removeFromHistory(movieId)
        _historyState.value = preferenceManager.getHistory()
    }

    fun clearAllHistory() {
        preferenceManager.clearAllHistory()
        _historyState.value = emptyList()
    }

    fun removeFromMyList(movieId: String) {
        preferenceManager.removeFromMyList(movieId)
        _myListState.value = preferenceManager.getMyList()
    }

    fun clearAllMyList() {
        preferenceManager.clearAllMyList()
        _myListState.value = emptyList()
    }
}

sealed class HomeUiState {
    object Loading : HomeUiState()
    data class Success(
        val featured: List<NebulaMovie>,
        val rows: List<MovieRow>,
        val trendingActors: List<com.example.nebula_mobile.data.repository.NebulaCast> = emptyList(),
        val isRefreshing: Boolean = false
    ) : HomeUiState()
    data class Error(val message: String) : HomeUiState()
}

data class MovieRow(val title: String, val movies: List<NebulaMovie>)
