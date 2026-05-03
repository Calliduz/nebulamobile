package com.example.nebula_mobile.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.nebula_mobile.data.local.PreferenceManager
import com.example.nebula_mobile.data.repository.NebulaMovie
import com.example.nebula_mobile.ui.components.HomeSkeleton
import com.example.nebula_mobile.ui.components.DiscoveryBar
import com.example.nebula_mobile.ui.components.MovieCard
import com.example.nebula_mobile.ui.components.TopTenShelf
import com.example.nebula_mobile.ui.theme.NebulaCyan
import com.example.nebula_mobile.ui.theme.Obsidian

@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    onMovieClick: (NebulaMovie) -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val onMyListClick = { movie: NebulaMovie -> viewModel.toggleMyList(movie) }

    Box(modifier = Modifier.fillMaxSize().background(Obsidian)) {
        when (val state = uiState) {
            is HomeUiState.Loading -> {
                HomeSkeleton()
            }
            is HomeUiState.Success -> {
                HomeContent(state, onMovieClick, onMyListClick, viewModel)
                
                if (state.isRefreshing) {
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth().height(2.dp).align(Alignment.TopCenter),
                        color = NebulaCyan,
                        trackColor = Color.Transparent
                    )
                }
            }
            is HomeUiState.Error -> {
                Text(
                    text = state.message,
                    color = Color.Red,
                    modifier = Modifier.align(Alignment.Center)
                )
            }
        }
    }
}

@Composable
fun HomeContent(
    state: HomeUiState.Success,
    onMovieClick: (NebulaMovie) -> Unit,
    onMyListClick: (NebulaMovie) -> Unit,
    viewModel: HomeViewModel // Added to access list and progress
) {
    val pagerState = rememberPagerState(pageCount = { state.featured.size })
    
    // Auto-swipe logic
    androidx.compose.runtime.LaunchedEffect(Unit) {
        while (true) {
            kotlinx.coroutines.delay(5000)
            if (pagerState.pageCount > 0) {
                val nextPage = (pagerState.currentPage + 1) % pagerState.pageCount
                pagerState.animateScrollToPage(nextPage)
            }
        }
    }

    LazyColumn(modifier = Modifier.fillMaxSize()) {
        item {
            Box(modifier = Modifier.fillMaxWidth()) {
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.fillMaxWidth()
                ) { page ->
                    val myList by viewModel.myListState.collectAsState()
                    val movie = state.featured[page]
                    val isInList = myList.any { it.id == movie.id }
                    HeroBanner(movie, onMovieClick, onMyListClick, isInList)
                }
                
                // Page Indicator Dots - positioned BELOW the buttons, clean and minimal
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 12.dp),
                    horizontalArrangement = Arrangement.Center
                ) {
                    repeat(state.featured.size) { iteration ->
                        val color = if (pagerState.currentPage == iteration) NebulaCyan else Color.White.copy(alpha = 0.3f)
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 4.dp)
                                .clip(CircleShape)
                                .background(color)
                                .size(6.dp)
                        )
                    }
                }
            }
        }
        
        item {
            val sortBy by viewModel.sortBy.collectAsState()
            DiscoveryBar(
                sortBy = sortBy,
                sortOptions = viewModel.sortOptions,
                onSortSelected = { viewModel.setSortBy(it) },
                onRandomize = { viewModel.randomize() }
            )
        }

        item {
            TopTenShelf(
                movies = state.featured,
                onMovieClick = onMovieClick
            )
        }

        items(state.rows) { row ->
            MovieRowSection(row, onMovieClick, viewModel.preferenceManager)
        }

        if (state.trendingActors.isNotEmpty()) {
        }
    }
}

@Composable
fun HeroBanner(
    movie: NebulaMovie, 
    onMovieClick: (NebulaMovie) -> Unit,
    onMyListClick: (NebulaMovie) -> Unit,
    isInList: Boolean
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(550.dp) // Increased height to give artwork and title breathing room
            .clickable { onMovieClick(movie) }
    ) {
        AsyncImage(
            model = movie.image,
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color.Transparent, Obsidian.copy(alpha = 0.2f), Obsidian.copy(alpha = 0.8f), Obsidian),
                        startY = 200f
                    )
                )
        )
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 24.dp)
                .padding(bottom = 32.dp) // Above the dots
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = { onMovieClick(movie) },
                    modifier = Modifier.height(40.dp).weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = Color.White),
                    shape = RoundedCornerShape(4.dp)
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null, tint = Obsidian, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("PLAY", color = Obsidian, fontWeight = FontWeight.Black, fontSize = 11.sp, letterSpacing = 1.sp)
                }
                
                Spacer(modifier = Modifier.width(12.dp))
                
                Button(
                    onClick = { onMyListClick(movie) },
                    modifier = Modifier.height(40.dp).weight(1f),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isInList) NebulaCyan.copy(alpha = 0.2f) else Color.White.copy(alpha = 0.1f)
                    ),
                    shape = RoundedCornerShape(4.dp),
                    border = androidx.compose.foundation.BorderStroke(
                        1.dp, 
                        if (isInList) NebulaCyan else Color.White.copy(alpha = 0.2f)
                    )
                ) {
                    Icon(
                        if (isInList) Icons.Default.Check else Icons.Default.Add, 
                        contentDescription = null, 
                        tint = if (isInList) NebulaCyan else Color.White, 
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        if (isInList) "IN LIST" else "MY LIST", 
                        color = if (isInList) NebulaCyan else Color.White, 
                        fontWeight = FontWeight.Bold, 
                        fontSize = 11.sp
                    )
                }
            }
        }
    }
}

@Composable
fun MovieRowSection(
    row: MovieRow,
    onMovieClick: (NebulaMovie) -> Unit,
    preferenceManager: PreferenceManager? = null
) {
    Column(modifier = Modifier.padding(vertical = 16.dp)) {
        Text(
            text = row.title,
            color = Color.White,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 16.dp)
        )
        Spacer(modifier = Modifier.height(12.dp))
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            items(row.movies) { movie ->
                val progressVal = preferenceManager?.getProgress(movie.id, movie.type, null, null)
                    ?.let { it.position.toFloat() / it.duration.toFloat() } ?: 0f
                
                MovieCard(
                    movie = movie, 
                    onMovieClick = onMovieClick,
                    progress = if (progressVal > 0) progressVal else null
                )
            }
        }
    }
}

@Composable
fun ActorSpotlightSection(actors: List<com.example.nebula_mobile.data.repository.NebulaCast>) {
    Column(modifier = Modifier.padding(vertical = 16.dp)) {
        Text(
            text = "ACTOR SPOTLIGHT",
            color = Color.White,
            fontSize = 12.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = 1.sp,
            modifier = Modifier.padding(horizontal = 16.dp)
        )
        Spacer(modifier = Modifier.height(16.dp))
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            items(actors) { actor ->
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.width(80.dp)
                ) {
                    AsyncImage(
                        model = actor.avatar,
                        contentDescription = actor.name,
                        modifier = Modifier
                            .size(70.dp)
                            .clip(CircleShape),
                        contentScale = ContentScale.Crop
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = actor.name,
                        color = Color.White,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        maxLines = 1,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                    )
                    Text(
                        text = actor.role,
                        color = NebulaCyan,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Medium,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        maxLines = 1,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

