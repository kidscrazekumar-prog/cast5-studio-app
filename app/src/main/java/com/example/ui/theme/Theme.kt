package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

private val DarkColorScheme = darkColorScheme(
    primary = StudioCrimsonDark,
    onPrimary = StudioOnCrimsonDark,
    primaryContainer = StudioCrimsonContainerDark,
    onPrimaryContainer = StudioOnCrimsonContainerDark,
    secondary = StudioAmberDark,
    onSecondary = StudioOnAmberDark,
    tertiary = StudioMintDark,
    background = StudioBackgroundDark,
    onBackground = StudioTextPrimaryDark,
    surface = StudioSurfaceDark,
    onSurface = StudioTextPrimaryDark,
    surfaceVariant = StudioSurfaceContainerDark,
    onSurfaceVariant = StudioTextSecondaryDark,
    surfaceContainerLow = StudioSurfaceDark,
    surfaceContainer = StudioSurfaceContainerDark,
    surfaceContainerHigh = StudioSurfaceHighDark,
    outline = StudioOutlineDark
)

private val LightColorScheme = lightColorScheme(
    primary = StudioCrimsonLight,
    onPrimary = StudioOnCrimsonLight,
    primaryContainer = StudioCrimsonContainerLight,
    onPrimaryContainer = StudioOnCrimsonContainerLight,
    secondary = StudioAmberLight,
    onSecondary = StudioOnAmberLight,
    tertiary = StudioMintLight,
    background = StudioBackgroundLight,
    onBackground = StudioTextPrimaryLight,
    surface = StudioSurfaceLight,
    onSurface = StudioTextPrimaryLight,
    surfaceVariant = StudioSurfaceContainerLight,
    onSurfaceVariant = StudioTextSecondaryLight,
    surfaceContainerLow = StudioSurfaceLight,
    surfaceContainer = StudioSurfaceContainerLight,
    surfaceContainerHigh = StudioSurfaceHighLight,
    outline = StudioOutlineLight
)

val StudioShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun Cast5StudioTheme(
    darkTheme: Boolean = true, // Broadcast studio defaults to sleek obsidian dark, or respects toggle
    followSystemTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    val useDark = if (followSystemTheme) isSystemInDarkTheme() else darkTheme
    val colorScheme = if (useDark) DarkColorScheme else LightColorScheme

    val view = LocalView.current
    if (!view.isInEditMode) {
        LaunchedEffect(useDark) {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = !useDark
                    isAppearanceLightNavigationBars = !useDark
                }
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = StudioShapes,
        content = content
    )
}
