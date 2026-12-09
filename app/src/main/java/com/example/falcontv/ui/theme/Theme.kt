package com.example.falcontv.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val ReeltuColorScheme = darkColorScheme(
    primary = ReeltuPrimary,
    onPrimary = Color.White,
    primaryContainer = ReeltuPrimaryContainer,
    onPrimaryContainer = ReeltuOnPrimaryContainer,
    secondary = ReeltuSecondary,
    onSecondary = Color.White,
    secondaryContainer = ReeltuSecondaryContainer,
    tertiary = ReeltuTertiary,
    background = ReeltuBackground,
    onBackground = ReeltuTextPrimary,
    surface = ReeltuSurface,
    onSurface = ReeltuTextPrimary,
    surfaceVariant = ReeltuSurfaceVariant,
    onSurfaceVariant = ReeltuTextSecondary
)

@Composable
fun FalcontvTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = ReeltuColorScheme,
        typography = Typography,
        content = content
    )
}
