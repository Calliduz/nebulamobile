package com.example.nebula_mobile.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.nebula_mobile.data.repository.NebulaMovie
import com.example.nebula_mobile.ui.theme.NebulaCyan

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MovieCard(
    movie: NebulaMovie,
    onMovieClick: (NebulaMovie) -> Unit,
    progress: Float? = null,
    onLongClick: (() -> Unit)? = null
) {
    Column(
        modifier = Modifier
            .width(140.dp)
            .combinedClickable(
                onClick = { onMovieClick(movie) },
                onLongClick = onLongClick
            )
    ) {
        Box(modifier = Modifier.height(210.dp).fillMaxWidth()) {
            AsyncImage(
                model = movie.image,
                contentDescription = null,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(8.dp)),
                contentScale = ContentScale.Crop
            )
            if (progress != null) {
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .align(Alignment.BottomCenter)
                        .clip(RoundedCornerShape(bottomStart = 8.dp, bottomEnd = 8.dp)),
                    color = NebulaCyan,
                    trackColor = Color.Black.copy(alpha = 0.5f)
                )
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        // Fixed height title area prevents row jitter when titles differ in length
        Box(modifier = Modifier.fillMaxWidth().height(52.dp)) {
            Text(
                text = movie.title,
                color = Color.White,
                fontSize = 12.sp,
                maxLines = 3,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                fontWeight = FontWeight.Medium,
                lineHeight = 15.sp
            )
        }
    }
}
