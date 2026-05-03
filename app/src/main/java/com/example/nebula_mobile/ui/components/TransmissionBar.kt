package com.example.nebula_mobile.ui.components

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.nebula_mobile.ui.theme.NebulaCyan
import com.example.nebula_mobile.ui.theme.Obsidian
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.alpha
import androidx.compose.animation.core.*
import kotlinx.coroutines.delay

@Composable
fun TransmissionBar() {
    val messages = listOf(
        "ENCRYPTED NEBULA TRANSMISSION ACTIVE",
        "UPLINK STABLE • MIRROR SYNCED",
        "DECRYPTION DELAY: 0.04ms",
        "SECURE STREAMING PROTOCOL v4.2"
    )
    var currentMessageIndex by remember { mutableStateOf(0) }

    LaunchedEffect(Unit) {
        while (true) {
            delay(5000)
            currentMessageIndex = (currentMessageIndex + 1) % messages.size
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "glitch")
    val glitchAlpha by infiniteTransition.animateFloat(
        initialValue = 0.8f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(150, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glitchAlpha"
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(24.dp)
            .background(NebulaCyan),
        contentAlignment = Alignment.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .alpha(glitchAlpha)
                    .background(Obsidian, CircleShape)
            )
            Spacer(modifier = Modifier.width(8.dp))
            AnimatedContent(
                targetState = messages[currentMessageIndex],
                transitionSpec = {
                    (slideInVertically { it } + fadeIn()).togetherWith(slideOutVertically { -it } + fadeOut())
                },
                label = "TransmissionUpdate"
            ) { text ->
                Text(
                    text = text,
                    color = Obsidian,
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.sp,
                    modifier = Modifier.alpha(glitchAlpha)
                )
            }
        }
    }
}
