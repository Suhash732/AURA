package com.aura.ai.ui.theme

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween

object AuraMotion {
    // Standard durations
    const val durationMicro = 150
    const val durationContent = 250
    const val durationTransition = 350
    
    // Spring specs for physical interactions
    fun <T> springInteraction() = spring<T>(
        dampingRatio = Spring.DampingRatioMediumBouncy,
        stiffness = Spring.StiffnessMedium
    )
    
    // Tween specs for fades / slides
    fun <T> tweenMicro() = tween<T>(durationMillis = durationMicro, easing = LinearOutSlowInEasing)
    fun <T> tweenContent() = tween<T>(durationMillis = durationContent, easing = FastOutSlowInEasing)
    fun <T> tweenTransition() = tween<T>(durationMillis = durationTransition, easing = FastOutSlowInEasing)
}
