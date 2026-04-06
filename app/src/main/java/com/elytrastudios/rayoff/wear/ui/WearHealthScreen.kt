package com.elytrastudios.rayoff.wear.ui

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.wear.compose.material.Button
import androidx.wear.compose.material.ButtonDefaults
import androidx.wear.compose.material.Text
import kotlinx.coroutines.flow.StateFlow

@Composable
fun WearHealthScreen(
    heartRateFlow: StateFlow<Int>,
    isMonitoringFlow: StateFlow<Boolean>,
    hasCapability: Boolean,
    onStartStop: () -> Unit
) {
    val heartRate by heartRateFlow.collectAsState()
    val isMonitoring by isMonitoringFlow.collectAsState()

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (!hasCapability) {
            Text(
                text = "No HR sensor",
                color = Color.Red,
                fontSize = 16.sp,
                textAlign = TextAlign.Center
            )
            return@Column
        }

        // Pulsing heart icon
        if (isMonitoring && heartRate > 0) {
            PulsingHeart()
        } else {
            Text(
                text = "\u2764",
                fontSize = 28.sp,
                color = Color(0xFFE91E63)
            )
        }

        Spacer(modifier = Modifier.height(4.dp))

        // Heart rate display
        Row(
            verticalAlignment = Alignment.Bottom
        ) {
            Text(
                text = if (heartRate > 0) "$heartRate" else "--",
                fontSize = 48.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = "BPM",
                fontSize = 14.sp,
                color = Color.Gray
            )
        }

        Spacer(modifier = Modifier.height(4.dp))

        // Status text
        Text(
            text = when {
                isMonitoring && heartRate > 0 -> "Monitoring"
                isMonitoring -> "Starting..."
                else -> "Stopped"
            },
            fontSize = 12.sp,
            color = when {
                isMonitoring -> Color(0xFF4CAF50)
                else -> Color.Gray
            }
        )

        Spacer(modifier = Modifier.height(8.dp))

        // Start/Stop button
        Button(
            onClick = onStartStop,
            colors = ButtonDefaults.buttonColors(
                backgroundColor = if (isMonitoring) Color(0xFFE53935) else Color(0xFF4CAF50)
            ),
            modifier = Modifier.size(width = 80.dp, height = 36.dp)
        ) {
            Text(
                text = if (isMonitoring) "Stop" else "Start",
                fontSize = 14.sp
            )
        }
    }
}

@Composable
private fun PulsingHeart() {
    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val scale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.3f,
        animationSpec = infiniteRepeatable(
            animation = tween(600),
            repeatMode = RepeatMode.Reverse
        ),
        label = "heartScale"
    )

    Text(
        text = "\u2764",
        fontSize = 28.sp,
        color = Color(0xFFE91E63),
        modifier = Modifier.scale(scale)
    )
}
