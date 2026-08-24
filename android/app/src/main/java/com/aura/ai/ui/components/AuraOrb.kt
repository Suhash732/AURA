package com.aura.ai.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.dp
import com.aura.ai.domain.voice.VoiceState
import com.aura.ai.ui.theme.AuraAccentPrimary
import com.aura.ai.ui.theme.AuraAccentSecondary
import com.aura.ai.ui.theme.AuraAccentPrimary
import com.aura.ai.ui.theme.AuraError
import com.aura.ai.ui.theme.AuraSuccess

@Composable
fun AuraOrb(
    state: VoiceState,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "OrbTransition")

    // Breathing scale for idle/listening
    val scale by infiniteTransition.animateFloat(
        initialValue = 0.95f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = if (state == VoiceState.LISTENING) 800 else 3000,
                easing = FastOutSlowInEasing
            ),
            repeatMode = RepeatMode.Reverse
        ),
        label = "OrbScale"
    )

    val rotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = if (state == VoiceState.PROCESSING) 2000 else 10000,
                easing = LinearEasing
            ),
            repeatMode = RepeatMode.Restart
        ),
        label = "OrbRotation"
    )

    val primaryColor = when (state) {
        VoiceState.ERROR -> AuraError
        VoiceState.LISTENING -> AuraAccentPrimary
        VoiceState.PROCESSING -> AuraAccentSecondary
        else -> AuraAccentPrimary
    }

    val secondaryColor = when (state) {
        VoiceState.ERROR -> AuraError.copy(alpha = 0.5f)
        else -> AuraAccentSecondary
    }

    Box(
        modifier = modifier.size(240.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2, size.height / 2)
            val radius = (size.minDimension / 2) * scale

            // Ambient outer glow
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        primaryColor.copy(alpha = if (state == VoiceState.LISTENING) 0.4f else 0.15f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = radius * 1.5f
                ),
                radius = radius * 1.5f,
                center = center
            )

            // Inner core
            drawCircle(
                brush = Brush.sweepGradient(
                    colors = listOf(primaryColor, secondaryColor, primaryColor),
                    center = center
                ),
                radius = radius * 0.8f,
                center = center
            )
            
            // Sub-core glow
            drawCircle(
                color = Color.White.copy(alpha = 0.2f),
                radius = radius * 0.6f,
                center = center
            )

            // If processing, draw a rotating ring
            if (state == VoiceState.PROCESSING || state == VoiceState.LISTENING) {
                drawCircle(
                    color = primaryColor.copy(alpha = 0.5f),
                    radius = radius * 0.95f,
                    center = center,
                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = 4.dp.toPx())
                )
            }
        }
    }
}


