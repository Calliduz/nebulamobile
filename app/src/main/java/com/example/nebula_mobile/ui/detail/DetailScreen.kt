package com.example.nebula_mobile.ui.detail

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.*
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.nebula_mobile.data.repository.NebulaMovie
import com.example.nebula_mobile.ui.components.MovieCard
import com.example.nebula_mobile.ui.theme.NebulaCyan
import com.example.nebula_mobile.ui.theme.Obsidian

@Composable
fun DetailScreen(
    id: String,
    type: String,
    viewModel: DetailViewModel,
    onBack: () -> Unit,
    onPlay: (com.example.nebula_mobile.data.repository.NebulaMovie, Int?, Int?) -> Unit,
    onMovieClick: (com.example.nebula_mobile.data.repository.NebulaMovie) -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    var activeTab by remember { mutableStateOf(if (type == "tv") "EPISODES" else "OVERVIEW") }
    var selectedSeason by remember { mutableStateOf(1) }

    LaunchedEffect(id) {
        viewModel.fetchDetails(id, type)
    }

    Box(modifier = Modifier.fillMaxSize().background(Obsidian)) {
        when (val state = uiState) {
            is DetailUiState.Loading -> {
                DetailSkeleton()
            }
            is DetailUiState.Success -> {
                DetailContent(
                    movie = state.movie,
                    tvDetails = state.tvDetails,
                    activeTab = activeTab,
                    selectedSeason = selectedSeason,
                    viewModel = viewModel,
                    uiState = state, // Pass state down
                    onSeasonChange = { selectedSeason = it },
                    onTabChange = { activeTab = it },
                    onBack = onBack,
                    onPlay = onPlay,
                    onMovieClick = onMovieClick
                )
            }
            is DetailUiState.Error -> {
                Text(text = state.message, color = Color.Red, modifier = Modifier.align(Alignment.Center))
            }
        }
    }
}

@Composable
fun DetailContent(
    movie: NebulaMovie,
    tvDetails: com.example.nebula_mobile.data.remote.TvDetailsResponse?,
    activeTab: String,
    selectedSeason: Int,
    viewModel: DetailViewModel,
    uiState: DetailUiState, // Pass uiState down
    onSeasonChange: (Int) -> Unit,
    onTabChange: (String) -> Unit,
    onBack: () -> Unit,
    onPlay: (NebulaMovie, Int?, Int?) -> Unit,
    onMovieClick: (NebulaMovie) -> Unit
) {
    Box(modifier = Modifier.fillMaxSize()) {
        // Netflix-style Blurred Background
        AsyncImage(
            model = movie.backdrop.ifEmpty { movie.image },
            contentDescription = null,
            modifier = Modifier
                .fillMaxSize()
                .blur(40.dp)
                .alpha(0.3f),
            contentScale = ContentScale.Crop
        )

        LazyColumn(modifier = Modifier.fillMaxSize()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 60.dp, bottom = 40.dp),
                    contentAlignment = Alignment.Center
                ) {
                    // Portrait Poster Card
                    AsyncImage(
                        model = movie.image,
                        contentDescription = movie.title,
                        modifier = Modifier
                            .width(200.dp)
                            .height(300.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.White.copy(alpha = 0.05f)),
                        contentScale = ContentScale.Crop
                    )
                }
            }

            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (!movie.clearLogo.isNullOrEmpty()) {
                        AsyncImage(
                            model = movie.clearLogo,
                            contentDescription = movie.title,
                            modifier = Modifier
                                .height(80.dp)
                                .fillMaxWidth(0.8f),
                            contentScale = ContentScale.Fit
                        )
                    } else {
                        Text(
                            text = movie.title.uppercase(),
                            color = Color.White,
                            fontSize = 32.sp,
                            fontWeight = FontWeight.Black,
                            textAlign = TextAlign.Center,
                            lineHeight = 36.sp
                        )
                    }
                    
                    Spacer(modifier = Modifier.height(16.dp))
                    
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(text = "★ ${movie.imdb ?: 8.4}", color = NebulaCyan, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.width(16.dp))
                        Text(text = "${movie.year}", color = Color.White.copy(alpha = 0.6f))
                        Spacer(modifier = Modifier.width(16.dp))
                        Text(text = movie.duration ?: "124m", color = Color.White.copy(alpha = 0.6f))
                    }
                    
                    Spacer(modifier = Modifier.height(24.dp))
                    
                    val hasProgress = remember(movie.id, uiState) {
                        viewModel.preferenceManager.getProgress(movie.id, movie.type, if (movie.type == "tv") selectedSeason else null, if (movie.type == "tv") 1 else null) != null
                    }

                    Button(
                        onClick = { 
                            viewModel.addToHistory(movie)
                            if (movie.type == "tv") {
                                onPlay(movie, selectedSeason, 1)
                            } else {
                                onPlay(movie, null, null)
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color.White),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null, tint = Obsidian)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(if (hasProgress) "RESUME WATCHING" else "WATCH NOW", color = Obsidian, fontWeight = FontWeight.Black, letterSpacing = 1.sp)
                    }
                    
                    Spacer(modifier = Modifier.height(12.dp))
                    
                    val myList by viewModel.myListState.collectAsState()
                    val isInList = myList.any { it.id == movie.id }
                    Button(
                        onClick = { viewModel.toggleMyList(movie) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isInList) NebulaCyan.copy(alpha = 0.2f) else Color.White.copy(alpha = 0.1f)
                        ),
                        shape = RoundedCornerShape(8.dp),
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp, 
                            if (isInList) NebulaCyan else Color.White.copy(alpha = 0.2f)
                        )
                    ) {
                        Icon(
                            if (isInList) Icons.Default.Check else Icons.Default.Add, 
                            contentDescription = null, 
                            tint = if (isInList) NebulaCyan else Color.White
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            if (isInList) "IN LIST" else "MY LIST", 
                            color = if (isInList) NebulaCyan else Color.White, 
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Spacer(modifier = Modifier.height(32.dp))
                }
            }

            item {
                val tabs = if (movie.type == "tv") listOf("EPISODES", "OVERVIEW", "RELATED") else listOf("OVERVIEW", "RELATED")
                ScrollableTabRow(
                    selectedTabIndex = tabs.indexOf(activeTab),
                    containerColor = Color.Transparent,
                    contentColor = NebulaCyan,
                    edgePadding = 24.dp,
                    divider = {},
                    indicator = { tabPositions ->
                        TabRowDefaults.Indicator(
                            modifier = Modifier.tabIndicatorOffset(tabPositions[tabs.indexOf(activeTab)]),
                            color = NebulaCyan
                        )
                    }
                ) {
                    tabs.forEach { tab ->
                        Tab(
                            selected = activeTab == tab,
                            onClick = { onTabChange(tab) },
                            text = {
                                Text(
                                    text = tab,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 2.sp
                                )
                            }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(24.dp))
            }

            when (activeTab) {
                "EPISODES" -> {
                    if (tvDetails != null) {
                        item {
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 24.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.padding(bottom = 16.dp)
                            ) {
                                items(tvDetails.seasons) { season ->
                                    val isSelected = season.season_number == selectedSeason
                                    Surface(
                                        onClick = {
                                            onSeasonChange(season.season_number)
                                            viewModel.fetchSeasonDetails(movie.id, season.season_number)
                                        },
                                        color = if (isSelected) Color.White else Color.White.copy(alpha = 0.05f),
                                        shape = RoundedCornerShape(20.dp),
                                        border = if (isSelected) null else androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.1f)),
                                        modifier = Modifier.height(34.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 16.dp)) {
                                            Text(
                                                text = (season.name ?: "Season ${season.season_number}").uppercase(),
                                                color = if (isSelected) Obsidian else Color.White,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Black,
                                                letterSpacing = 1.sp
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        
                        val currentSeason = tvDetails.seasons.find { it.season_number == selectedSeason }
                        if (currentSeason != null) {
                            items(currentSeason.episode_count) { index ->
                                val defaultEpisode = index + 1
                                // Map real details if available
                                val epDetail = (uiState as? DetailUiState.Success)?.seasonDetails?.episodes?.find { it.episode_number == defaultEpisode }

                                EpisodeItem(
                                    number = defaultEpisode,
                                    title = epDetail?.name,
                                    synopsis = epDetail?.overview,
                                    stillPath = epDetail?.still_path,
                                    onPlay = {
                                        viewModel.addToHistory(movie)
                                        onPlay(movie, selectedSeason, defaultEpisode)
                                    }
                                )
                            }
                        }
                    }
                }
                "OVERVIEW" -> {
                    item {
                        Text(
                            text = movie.description,
                            color = Color.White.copy(alpha = 0.7f),
                            fontSize = 15.sp,
                            lineHeight = 24.sp,
                            modifier = Modifier.padding(horizontal = 24.dp)
                        )
                    }
                    if (movie.cast.isNotEmpty()) {
                        item {
                            Text(
                                text = "TOP BILLED CAST",
                                color = Color.White.copy(alpha = 0.4f),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(start = 24.dp, top = 40.dp, bottom = 16.dp),
                                letterSpacing = 2.sp
                            )
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 24.dp),
                                horizontalArrangement = Arrangement.spacedBy(20.dp)
                            ) {
                                items(movie.cast) { member ->
                                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(80.dp)) {
                                        AsyncImage(
                                            model = member.avatar,
                                            contentDescription = null,
                                            modifier = Modifier
                                                .size(70.dp)
                                                .clip(CircleShape)
                                                .background(Color.White.copy(alpha = 0.05f)),
                                            contentScale = ContentScale.Crop
                                        )
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Text(
                                            text = member.name,
                                            color = Color.White,
                                            fontSize = 11.sp,
                                            maxLines = 1,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                "RELATED" -> {
                    if (movie.similar.isNotEmpty()) {
                        item {
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 24.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(movie.similar) { similarMovie ->
                                    MovieCard(similarMovie, onMovieClick)
                                }
                            }
                        }
                    } else {
                        item {
                            Text(
                                "No related mission vectors identified.",
                                color = Color.White.copy(alpha = 0.4f),
                                modifier = Modifier.padding(24.dp)
                            )
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(100.dp)) }
        }

        // Back Button
        IconButton(
            onClick = onBack,
            modifier = Modifier
                .padding(top = 16.dp, start = 8.dp)
                .align(Alignment.TopStart)
                .background(Color.Black.copy(alpha = 0.3f), CircleShape)
        ) {
            Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = Color.White)
        }
    }
}

@Composable
fun EpisodeItem(
    number: Int, 
    title: String? = null, 
    synopsis: String? = null,
    stillPath: String? = null, 
    onPlay: (Int) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onPlay(number) }
            .padding(horizontal = 24.dp, vertical = 16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(width = 160.dp, height = 90.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color.White.copy(alpha = 0.05f)),
                contentAlignment = Alignment.Center
            ) {
                if (!stillPath.isNullOrEmpty()) {
                    AsyncImage(
                        model = "https://image.tmdb.org/t/p/w500$stillPath",
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                    Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.3f)))
                } else {
                    Box(modifier = Modifier.fillMaxSize().background(Color.White.copy(alpha = 0.05f)))
                    Text("NO PREVIEW", color = Color.White.copy(alpha = 0.2f), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
                Icon(
                    Icons.Default.PlayArrow, 
                    contentDescription = null, 
                    tint = Color.White,
                    modifier = Modifier.size(32.dp)
                )
                
                // Rank Badge overlapping thumbnail
                Surface(
                    modifier = Modifier.align(Alignment.TopStart).padding(8.dp),
                    color = Color.Black.copy(alpha = 0.6f),
                    shape = RoundedCornerShape(4.dp)
                ) {
                    Text(
                        text = "E$number",
                        color = NebulaCyan,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Black,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
            
            Spacer(modifier = Modifier.width(16.dp))
            
            Column {
                Text(
                    text = title ?: "Episode $number",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    maxLines = 2
                )
            }
        }
        
        if (!synopsis.isNullOrEmpty()) {
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = synopsis,
                color = Color.White.copy(alpha = 0.5f),
                fontSize = 13.sp,
                lineHeight = 18.sp,
                maxLines = 3
            )
        }
    }
}
@Composable
fun DetailSkeleton() {
    Column(modifier = Modifier.fillMaxSize()) {
        Box(modifier = Modifier.fillMaxWidth().height(300.dp).background(Color.Gray.copy(alpha = 0.1f)))
        Spacer(modifier = Modifier.height(24.dp))
        Column(modifier = Modifier.padding(horizontal = 24.dp)) {
            Box(modifier = Modifier.width(200.dp).height(32.dp).background(Color.Gray.copy(alpha = 0.1f)))
            Spacer(modifier = Modifier.height(16.dp))
            Box(modifier = Modifier.width(150.dp).height(20.dp).background(Color.Gray.copy(alpha = 0.1f)))
            Spacer(modifier = Modifier.height(32.dp))
            Box(modifier = Modifier.fillMaxWidth().height(54.dp).background(Color.Gray.copy(alpha = 0.1f)))
            Spacer(modifier = Modifier.height(12.dp))
            Box(modifier = Modifier.fillMaxWidth().height(54.dp).background(Color.Gray.copy(alpha = 0.1f)))
        }
    }
}
