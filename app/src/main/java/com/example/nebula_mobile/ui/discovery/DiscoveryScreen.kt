package com.example.nebula_mobile.ui.discovery

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.nebula_mobile.data.repository.NebulaMovie
import com.example.nebula_mobile.ui.components.MovieCard
import com.example.nebula_mobile.ui.theme.NebulaCyan
import com.example.nebula_mobile.ui.theme.Obsidian

@Composable
fun DiscoveryScreen(
    category: String, // "movie", "tv", or genres
    onMovieClick: (NebulaMovie) -> Unit
) {
    val viewModel: DiscoveryViewModel = hiltViewModel()
    val uiState by viewModel.uiState.collectAsState()
    val selectedRegion by viewModel.selectedRegion.collectAsState()

    val regions = listOf("ALL REGIONS", "SOUTH KOREA", "CHINA", "JAPAN")

    LaunchedEffect(category) {
        viewModel.fetchCategory(category)
    }

    Column(modifier = Modifier.fillMaxSize().background(Obsidian)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = when(category) {
                    "movie" -> "MOVIE OPERATIONS"
                    "tv" -> "TV TRANSMISSIONS"
                    "dramas" -> "DRAMA DOSSIERS"
                    else -> category.uppercase()
                },
                color = Color.White,
                fontSize = 22.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = (-0.5).sp
            )
            
            Surface(
                onClick = { /* TODO: Randomize logic */ },
                shape = RoundedCornerShape(8.dp),
                color = Color.Transparent,
                border = androidx.compose.foundation.BorderStroke(1.dp, NebulaCyan.copy(alpha = 0.5f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Shuffle, contentDescription = null, tint = NebulaCyan, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("RANDOMIZE", color = NebulaCyan, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                }
            }
        }

        LazyRow(
            modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(regions) { region ->
                val isSelected = region == selectedRegion
                Surface(
                    onClick = { viewModel.fetchCategory(category, region) },
                    shape = RoundedCornerShape(20.dp),
                    color = if (isSelected) NebulaCyan else Color.White.copy(alpha = 0.05f),
                    border = androidx.compose.foundation.BorderStroke(
                        1.dp, 
                        if (isSelected) NebulaCyan else Color.White.copy(alpha = 0.1f)
                    )
                ) {
                    Text(
                        text = region,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        color = if (isSelected) Obsidian else Color.White,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                }
            }
        }

        Box(modifier = Modifier.fillMaxSize()) {
            when (val state = uiState) {
                is DiscoveryUiState.Loading -> {
                    CircularProgressIndicator(modifier = Modifier.align(Alignment.Center), color = NebulaCyan)
                }
                is DiscoveryUiState.Success -> {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(3),
                        contentPadding = PaddingValues(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        items(state.movies) { movie ->
                            MovieCard(movie, onMovieClick)
                        }
                    }
                }
                is DiscoveryUiState.Error -> {
                    Text(text = state.message, color = Color.Red, modifier = Modifier.align(Alignment.Center))
                }
            }
        }
    }
}
