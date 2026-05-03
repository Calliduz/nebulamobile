package com.example.nebula_mobile.ui.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.nebula_mobile.data.repository.MovieRepository
import com.example.nebula_mobile.data.repository.NebulaMovie
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

import com.example.nebula_mobile.data.remote.TvDetailsResponse

import com.example.nebula_mobile.data.local.PreferenceManager
import com.example.nebula_mobile.data.remote.SeasonDetailsResponse

@HiltViewModel
class DetailViewModel @Inject constructor(
    private val repository: MovieRepository,
    val preferenceManager: PreferenceManager
) : ViewModel() {

    private val _uiState = MutableStateFlow<DetailUiState>(DetailUiState.Loading)
    val uiState: StateFlow<DetailUiState> = _uiState.asStateFlow()

    private val _myListState = MutableStateFlow<List<NebulaMovie>>(preferenceManager.getMyList())
    val myListState: StateFlow<List<NebulaMovie>> = _myListState.asStateFlow()

    fun addToHistory(movie: NebulaMovie) {
        preferenceManager.addToHistory(movie)
    }

    fun toggleMyList(movie: NebulaMovie) {
        preferenceManager.toggleMyList(movie)
        // Emit fresh list so collectors immediately recompose
        _myListState.value = preferenceManager.getMyList()
    }

    fun fetchDetails(id: String, type: String) {
        viewModelScope.launch {
            _uiState.value = DetailUiState.Loading
            val movie = repository.getDetails(id, type)
            if (movie != null) {
                // Fetch fanart logo again just in case
                try {
                    val meta = repository.getMetadataBatch("$id:$type")
                    val logic = meta.results.find { it.id == id }
                    if (logic != null && logic.logoUrl != null) {
                        movie.clearLogo = logic.logoUrl
                    }
                } catch (e: Exception) {}

                var tvDetails: TvDetailsResponse? = null
                var seasonDetails: SeasonDetailsResponse? = null
                if (type == "tv") {
                    tvDetails = repository.getTvDetails(id)
                    // Fetch details for season 1 by default
                    if (tvDetails != null && tvDetails.seasons.isNotEmpty()) {
                        val firstSeason = tvDetails.seasons.firstOrNull { it.season_number > 0 } ?: tvDetails.seasons.first()
                        seasonDetails = repository.getSeasonDetails(id, firstSeason.season_number)
                    }
                }
                _uiState.value = DetailUiState.Success(movie, tvDetails, seasonDetails)
            } else {
                _uiState.value = DetailUiState.Error("Failed to load details")
            }
        }
    }

    fun fetchSeasonDetails(id: String, seasonNumber: Int) {
        viewModelScope.launch {
            val currentState = _uiState.value
            if (currentState is DetailUiState.Success) {
                val details = repository.getSeasonDetails(id, seasonNumber)
                _uiState.value = currentState.copy(seasonDetails = details)
            }
        }
    }
}

sealed class DetailUiState {
    object Loading : DetailUiState()
    data class Success(val movie: NebulaMovie, val tvDetails: TvDetailsResponse? = null, val seasonDetails: SeasonDetailsResponse? = null) : DetailUiState()
    data class Error(val message: String) : DetailUiState()
}
