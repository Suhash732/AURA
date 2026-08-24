package com.aura.ai.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val DarkColorScheme = darkColorScheme(
    primary = AuraAccentPrimary,
    secondary = AuraAccentSecondary,
    background = AuraBackgroundPrimary,
    surface = AuraSurfacePrimary,
    surfaceVariant = AuraSurfaceElevated,
    onPrimary = AuraTextPrimary,
    onSecondary = AuraTextPrimary,
    onBackground = AuraTextPrimary,
    onSurface = AuraTextPrimary,
    onSurfaceVariant = AuraTextSecondary,
    error = AuraError,
    outline = AuraDivider
)

private val LightColorScheme = lightColorScheme(
    // Stub for light theme (to be implemented later)
    primary = AuraAccentPrimary,
    secondary = AuraAccentSecondary,
    background = AuraBackgroundPrimary,
    surface = AuraSurfacePrimary,
    surfaceVariant = AuraSurfaceElevated,
    onPrimary = AuraTextPrimary,
    onSecondary = AuraTextPrimary,
    onBackground = AuraTextPrimary,
    onSurface = AuraTextPrimary,
    onSurfaceVariant = AuraTextSecondary,
    error = AuraError,
    outline = AuraDivider
)

@Composable
fun AuraTheme(
    darkTheme: Boolean = true, // Force dark theme for now
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            window.statusBarColor = android.graphics.Color.TRANSPARENT
            window.navigationBarColor = android.graphics.Color.TRANSPARENT
            WindowCompat.setDecorFitsSystemWindows(window, false)
            val insetsController = WindowCompat.getInsetsController(window, view)
            insetsController.isAppearanceLightStatusBars = !darkTheme
            insetsController.isAppearanceLightNavigationBars = !darkTheme
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AuraTypography,
        shapes = AuraShapes,
        content = content
    )
}
