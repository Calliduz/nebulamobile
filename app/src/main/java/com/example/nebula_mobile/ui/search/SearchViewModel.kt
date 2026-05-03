package com.example.nebula_mobile.ui.search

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
class SearchViewModel @Inject constructor(
    private val repository: MovieRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<SearchUiState>(SearchUiState.Loading)
    val uiState: StateFlow<SearchUiState> = _uiState.asStateFlow()

    init {
        fetchTopMissions()
    }

    private fun fetchTopMissions() {
        viewModelScope.launch {
            try {
                val trending = repository.getTrending("all", 1)
                _uiState.value = SearchUiState.Idle(trending.take(20))
            } catch (e: Exception) {
                _uiState.value = SearchUiState.Idle(emptyList())
            }
        }
    }

    fun onSearch(query: String) {
        if (query.isBlank()) {
            fetchTopMissions()
            return
        }

        viewModelScope.launch {
            _uiState.value = SearchUiState.Loading
            try {
                val results = repository.search(query)
                _uiState.value = SearchUiState.Success(results)
            } catch (e: Exception) {
                _uiState.value = SearchUiState.Error(e.message ?: "Search failed")
            }
        }
    }
}

sealed class SearchUiState {
    data class Idle(val topMissions: List<NebulaMovie>) : SearchUiState()
    object Loading : SearchUiState()
    data class Success(val results: List<NebulaMovie>) : SearchUiState()
    data class Error(val message: String) : SearchUiState()
}
