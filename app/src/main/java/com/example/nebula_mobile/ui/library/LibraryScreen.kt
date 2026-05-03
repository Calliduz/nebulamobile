package com.example.nebula_mobile.ui.library

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.nebula_mobile.data.repository.NebulaMovie
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.nebula_mobile.ui.home.HomeViewModel
import com.example.nebula_mobile.ui.home.MovieRow
import com.example.nebula_mobile.ui.components.MovieCard
import com.example.nebula_mobile.ui.theme.NebulaCyan
import com.example.nebula_mobile.ui.theme.Obsidian
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape

@Composable
fun LibraryScreen(
    onMovieClick: (NebulaMovie) -> Unit
) {
    val viewModel: HomeViewModel = hiltViewModel()
    val history by viewModel.historyState.collectAsState()
    val myList by viewModel.myListState.collectAsState()

    Column(modifier = Modifier.fillMaxSize().background(Obsidian)) {
        Text(
            text = "MISSION LIBRARY",
            color = Color.White,
            fontSize = 24.sp,
            fontWeight = FontWeight.Black,
            modifier = Modifier.padding(16.dp),
            letterSpacing = (-0.5).sp
        )

        LazyColumn(modifier = Modifier.fillMaxSize()) {
            // 1. CONTINUE WATCHING (In Progress)
            val inProgress = history.filter { movie ->
                val progress = viewModel.preferenceManager.getProgress(movie.id, movie.type, null, null)
                progress != null && (progress.position.toFloat() / progress.duration.toFloat()) < 0.9f
            }
            
            if (inProgress.isNotEmpty()) {
                item {
                    Text(
                        "CONTINUE WATCHING", 
                        color = Color.White, 
                        fontSize = 12.sp, 
                        fontWeight = FontWeight.Black, 
                        letterSpacing = 1.sp,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(inProgress) { movie ->
                            val progress = viewModel.preferenceManager.getProgress(movie.id, movie.type, null, null)
                            val progressVal = progress?.let { it.position.toFloat() / it.duration.toFloat() } ?: 0f
                            
                            MovieCard(
                                movie = movie,
                                onMovieClick = onMovieClick,
                                progress = progressVal
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(32.dp))
                }
            }

            if (myList.isNotEmpty()) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("MY SECURE RECORDS", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Black, letterSpacing = 1.sp)
                        Surface(
                            onClick = { viewModel.clearAllMyList() },
                            color = NebulaCyan.copy(alpha = 0.1f),
                            shape = RoundedCornerShape(20.dp),
                            border = androidx.compose.foundation.BorderStroke(1.dp, NebulaCyan.copy(alpha = 0.3f))
                        ) {
                            Text("CLEAR ALL", color = NebulaCyan, fontSize = 9.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp))
                        }
                    }
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(myList) { movie ->
                            var showDeleteDialog by remember { mutableStateOf(false) }
                            
                            if (showDeleteDialog) {
                                AlertDialog(
                                    onDismissRequest = { showDeleteDialog = false },
                                    containerColor = Obsidian,
                                    title = { Text("REMOVE RECORD?", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Black) },
                                    text = { Text("Are you sure you want to remove ${movie.title} from your secure records?", color = Color.White.copy(alpha = 0.7f)) },
                                    confirmButton = {
                                        TextButton(onClick = { 
                                            viewModel.removeFromMyList(movie.id)
                                            showDeleteDialog = false 
                                        }) {
                                            Text("REMOVE", color = Color.Red, fontWeight = FontWeight.Bold)
                                        }
                                    },
                                    dismissButton = {
                                        TextButton(onClick = { showDeleteDialog = false }) {
                                            Text("CANCEL", color = Color.White)
                                        }
                                    }
                                )
                            }

                            val progress = viewModel.preferenceManager.getProgress(movie.id, movie.type, null, null)
                            val progressVal = progress?.let { it.position.toFloat() / it.duration.toFloat() } ?: 0f

                            MovieCard(
                                movie = movie,
                                onMovieClick = onMovieClick,
                                progress = if (progressVal > 0) progressVal else null,
                                onLongClick = { showDeleteDialog = true }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(32.dp))
                }
            }

            // 3. WATCHED (Completed)
            val watched = history.filter { movie ->
                val progress = viewModel.preferenceManager.getProgress(movie.id, movie.type, null, null)
                progress != null && (progress.position.toFloat() / progress.duration.toFloat()) >= 0.9f
            }

            if (watched.isNotEmpty()) {
                item {
                    Text(
                        "ARCHIVED RECORDS (WATCHED)", 
                        color = Color.White.copy(alpha = 0.4f), 
                        fontSize = 12.sp, 
                        fontWeight = FontWeight.Black, 
                        letterSpacing = 1.sp,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(watched) { movie ->
                            MovieCard(
                                movie = movie,
                                onMovieClick = onMovieClick,
                                progress = 1f
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(32.dp))
                }
            }

            if (history.isNotEmpty()) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("OPERATIONAL HISTORY", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Black, letterSpacing = 1.sp)
                        Surface(
                            onClick = { viewModel.clearAllHistory() },
                            color = NebulaCyan.copy(alpha = 0.1f),
                            shape = RoundedCornerShape(20.dp),
                            border = androidx.compose.foundation.BorderStroke(1.dp, NebulaCyan.copy(alpha = 0.3f))
                        ) {
                            Text("CLEAR ALL", color = NebulaCyan, fontSize = 9.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp))
                        }
                    }
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(history) { movie ->
                            var showDeleteDialog by remember { mutableStateOf(false) }
                            
                            if (showDeleteDialog) {
                                AlertDialog(
                                    onDismissRequest = { showDeleteDialog = false },
                                    containerColor = Obsidian,
                                    title = { Text("PURGE HISTORY?", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Black) },
                                    text = { Text("Are you sure you want to purge ${movie.title} from your operational history?", color = Color.White.copy(alpha = 0.7f)) },
                                    confirmButton = {
                                        TextButton(onClick = { 
                                            viewModel.removeFromHistory(movie.id)
                                            showDeleteDialog = false 
                                        }) {
                                            Text("PURGE", color = Color.Red, fontWeight = FontWeight.Bold)
                                        }
                                    },
                                    dismissButton = {
                                        TextButton(onClick = { showDeleteDialog = false }) {
                                            Text("CANCEL", color = Color.White)
                                        }
                                    }
                                )
                            }

                            val progress = viewModel.preferenceManager.getAllProgress().find { it.movieId == movie.id }
                            val progressFloat = progress?.let { it.position.toFloat() / it.duration.toFloat() }

                            MovieCard(
                                movie = movie,
                                onMovieClick = onMovieClick,
                                progress = progressFloat,
                                onLongClick = { showDeleteDialog = true }
                            )
                        }
                    }
                }
            }

            if (history.isEmpty() && myList.isEmpty()) {
                item {
                    Box(modifier = Modifier.fillParentMaxSize(), contentAlignment = androidx.compose.ui.Alignment.Center) {
                        Text("No records found in library.", color = Color.White.copy(alpha = 0.5f))
                    }
                }
            }
        }
    }
}
