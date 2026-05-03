package com.example.nebula_mobile.ui.discovery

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

@HiltViewModel
class DiscoveryViewModel @Inject constructor(
    private val repository: MovieRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<DiscoveryUiState>(DiscoveryUiState.Loading)
    val uiState: StateFlow<DiscoveryUiState> = _uiState.asStateFlow()

    private val _selectedRegion = MutableStateFlow("ALL REGIONS")
    val selectedRegion: StateFlow<String> = _selectedRegion.asStateFlow()

    fun fetchCategory(category: String, region: String = "ALL REGIONS") {
        _selectedRegion.value = region
        viewModelScope.launch {
            _uiState.value = DiscoveryUiState.Loading
            try {
                val originCountry = when (region) {
                    "SOUTH KOREA" -> "KR"
                    "CHINA" -> "CN"
                    "JAPAN" -> "JP"
                    else -> null
                }
                
                val results = when (category) {
                    "movie" -> repository.discover("movie", 1, region = originCountry)
                    "tv" -> repository.discover("tv", 1, region = originCountry)
                    "dramas" -> repository.discover("tv", 1, genres = "18,35", region = originCountry)
                    else -> repository.discover("movie", 1, genres = category, region = originCountry)
                }
                _uiState.value = DiscoveryUiState.Success(results)
            } catch (e: Exception) {
                _uiState.value = DiscoveryUiState.Error(e.message ?: "Failed to load missions")
            }
        }
    }
}

sealed class DiscoveryUiState {
    object Loading : DiscoveryUiState()
    data class Success(val movies: List<NebulaMovie>) : DiscoveryUiState()
    data class Error(val message: String) : DiscoveryUiState()
}
