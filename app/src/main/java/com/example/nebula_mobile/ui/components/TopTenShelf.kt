package com.example.nebula_mobile.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.example.nebula_mobile.data.repository.NebulaMovie
import com.example.nebula_mobile.ui.theme.NebulaCyan
import com.example.nebula_mobile.ui.theme.Obsidian

@Composable
fun TopTenShelf(
    movies: List<NebulaMovie>,
    onMovieClick: (NebulaMovie) -> Unit
) {
    if (movies.isEmpty()) return

    Column(modifier = Modifier.padding(vertical = 16.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "TOP TEN OPERATIONS",
                color = Color.White,
                fontSize = 18.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = (-0.5).sp
            )
            Spacer(modifier = Modifier.width(16.dp))
            Box(
                modifier = Modifier
                    .height(1.dp)
                    .weight(1f)
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(Color.White.copy(alpha = 0.1f), Color.Transparent)
                        )
                    )
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            itemsIndexed(movies.take(10)) { index, movie ->
                TopTenCard(index + 1, movie, onMovieClick)
            }
        }
    }
}

@Composable
fun TopTenCard(
    rank: Int,
    movie: NebulaMovie,
    onMovieClick: (NebulaMovie) -> Unit
) {
    Box(
        modifier = Modifier
            .width(180.dp)
            .height(220.dp)
            .clickable { onMovieClick(movie) }
    ) {
        // Large Rank Number (Bottom Layer)
        Text(
            text = rank.toString(),
            color = Color.Transparent,
            fontSize = 180.sp,
            fontWeight = FontWeight.Black,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .offset(x = (-10).dp, y = 30.dp),
            style = androidx.compose.ui.text.TextStyle(
                drawStyle = androidx.compose.ui.graphics.drawscope.Stroke(
                    width = 2f,
                    join = androidx.compose.ui.graphics.StrokeJoin.Round
                ),
                brush = Brush.verticalGradient(
                    listOf(Color.White.copy(alpha = 0.5f), Color.Transparent)
                )
            )
        )

        // Movie Poster (Top Layer)
        AsyncImage(
            model = movie.image,
            contentDescription = null,
            modifier = Modifier
                .width(130.dp)
                .height(190.dp)
                .align(Alignment.BottomEnd)
                .clip(RoundedCornerShape(8.dp))
                .background(Color.White.copy(alpha = 0.05f)),
            contentScale = ContentScale.Crop
        )
    }
}
