package com.aura.ai.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.aura.ai.domain.voice.VoiceState
import com.aura.ai.ui.theme.AuraAccentPrimary
import com.aura.ai.ui.theme.AuraAccentSecondary
import com.aura.ai.ui.theme.AuraError
import com.aura.ai.ui.theme.AuraSurfaceInteractive
import com.aura.ai.ui.theme.AuraTextTertiary

@Composable
fun AuraVisualCenter(
    state: VoiceState,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "VisualCenterTransition")
    
    val breathing by infiniteTransition.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.04f,
        animationSpec = infiniteRepeatable(
            animation = tween(4000, easing = LinearOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "Breathing"
    )

    val listeningWave by infiniteTransition.animateFloat(
        initialValue = 0.8f,
        targetValue = 1.2f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ListeningWave"
    )

    val processingPulse by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 0.6f,
        animationSpec = infiniteRepeatable(
            animation = tween(800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ProcessingPulse"
    )

    val baseColor = when (state) {
        VoiceState.ERROR -> AuraError
        VoiceState.LISTENING -> AuraAccentSecondary
        VoiceState.PROCESSING -> AuraAccentPrimary
        VoiceState.SPEAKING -> AuraAccentPrimary
        else -> AuraTextTertiary
    }

    Box(
        modifier = modifier.size(160.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(120.dp)) {
            val center = this.center
            val maxRadius = size.minDimension / 2
            
            val activeScale = when (state) {
                VoiceState.LISTENING -> listeningWave
                VoiceState.PROCESSING -> processingPulse
                VoiceState.SPEAKING -> listeningWave * 1.1f
                else -> breathing
            }

            // Clean, minimal representation. No heavy glows.
            // 1. Subtle background track
            drawCircle(
                color = AuraSurfaceInteractive,
                radius = maxRadius,
                center = center,
                style = Stroke(width = 1.dp.toPx())
            )
            
            // 2. Active ring
            drawCircle(
                color = baseColor,
                radius = maxRadius * activeScale,
                center = center,
                style = Stroke(width = if (state == VoiceState.IDLE) 2.dp.toPx() else 3.dp.toPx())
            )
            
            // 3. Central dot for states that are active
            if (state != VoiceState.IDLE) {
                drawCircle(
                    color = baseColor,
                    radius = maxRadius * 0.15f * activeScale,
                    center = center
                )
            }
        }
    }
}