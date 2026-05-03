package com.example.nebula_mobile.ui.search

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.nebula_mobile.ui.components.MovieCard
import com.example.nebula_mobile.ui.theme.NebulaCyan
import com.example.nebula_mobile.ui.theme.Obsidian
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.filled.ArrowForwardIos
import androidx.compose.ui.text.font.FontStyle
import com.example.nebula_mobile.data.repository.NebulaMovie

@Composable
fun SearchScreen(
    viewModel: SearchViewModel,
    onMovieClick: (NebulaMovie) -> Unit
) {
    var query by remember { mutableStateOf("") }
    val uiState by viewModel.uiState.collectAsState()

    Column(modifier = Modifier.fillMaxSize().background(Obsidian)) {
        TextField(
            value = query,
            onValueChange = {
                query = it
                viewModel.onSearch(it)
            },
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            placeholder = { Text("Search movies, TV shows...", color = Color.White.copy(alpha = 0.5f)) },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = NebulaCyan) },
            colors = TextFieldDefaults.colors(
                focusedContainerColor = Color.White.copy(alpha = 0.05f),
                unfocusedContainerColor = Color.White.copy(alpha = 0.05f),
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White,
                cursorColor = NebulaCyan,
                focusedIndicatorColor = NebulaCyan
            ),
            shape = RoundedCornerShape(12.dp)
        )

        Box(modifier = Modifier.fillMaxSize()) {
            when (val state = uiState) {
                is SearchUiState.Idle -> {
                    Column(modifier = Modifier.fillMaxSize()) {
                        Text(
                            "TOP MISSIONS",
                            color = NebulaCyan,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 2.sp,
                            modifier = Modifier.padding(start = 16.dp, top = 8.dp, bottom = 16.dp)
                        )
                        
                        LazyColumn(
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            itemsIndexed(state.topMissions) { index, movie ->
                                MissionItem(index + 1, movie) { onMovieClick(movie) }
                            }
                        }
                    }
                }
                is SearchUiState.Loading -> {
                    CircularProgressIndicator(modifier = Modifier.align(Alignment.Center), color = NebulaCyan)
                }
                is SearchUiState.Success -> {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(3),
                        contentPadding = PaddingValues(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        items(state.results) { movie ->
                            MovieCard(movie, onMovieClick)
                        }
                    }
                }
                is SearchUiState.Error -> {
                    Text(text = state.message, color = Color.Red, modifier = Modifier.align(Alignment.Center))
                }
            }
        }
    }
}

@Composable
fun MissionItem(rank: Int, movie: NebulaMovie, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        color = Color.White.copy(alpha = 0.05f),
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier.fillMaxWidth(),
        border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.05f))
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = rank.toString().padStart(2, '0'),
                color = NebulaCyan,
                fontSize = 18.sp,
                fontWeight = FontWeight.Black,
                modifier = Modifier.width(44.dp)
            )
            
            Text(
                text = movie.title.uppercase(),
                color = Color.White,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                fontStyle = FontStyle.Italic,
                modifier = Modifier.weight(1f)
            )
            
            Icon(
                Icons.Default.ArrowForwardIos,
                contentDescription = null,
                tint = NebulaCyan.copy(alpha = 0.5f),
                modifier = Modifier.size(12.dp)
            )
        }
    }
}
