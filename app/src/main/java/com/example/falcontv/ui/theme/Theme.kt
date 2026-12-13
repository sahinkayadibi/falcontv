package com.example.falcontv.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.example.falcontv.data.model.AppThemeMode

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

private val AmoledColorScheme = darkColorScheme(
    primary = ReeltuPrimary,
    onPrimary = Color.White,
    primaryContainer = ReeltuPrimaryContainer,
    onPrimaryContainer = ReeltuOnPrimaryContainer,
    secondary = ReeltuSecondary,
    onSecondary = Color.White,
    secondaryContainer = ReeltuSecondaryContainer,
    tertiary = ReeltuTertiary,
    background = Color(0xFF000000),
    onBackground = Color(0xFFF9FAFB),
    surface = Color(0xFF09090D),
    onSurface = Color(0xFFF9FAFB),
    surfaceVariant = Color(0xFF14141D),
    onSurfaceVariant = Color(0xFF9CA3AF)
)

private val LightFalconColorScheme = lightColorScheme(
    primary = Color(0xFF7C3AED),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFEDE9FE),
    onPrimaryContainer = Color(0xFF3B0764),
    secondary = Color(0xFFE11D48),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFFE4E6),
    tertiary = Color(0xFF059669),
    background = Color(0xFFF6F6FA),
    onBackground = Color(0xFF111827),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF111827),
    surfaceVariant = Color(0xFFE9E9F2),
    onSurfaceVariant = Color(0xFF4B5563)
)

@Composable
fun FalcontvTheme(
    themeMode: AppThemeMode = AppThemeMode.DARK,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val colorScheme = when (themeMode) {
        AppThemeMode.DARK -> ReeltuColorScheme
        AppThemeMode.AMOLED -> AmoledColorScheme
        AppThemeMode.LIGHT -> LightFalconColorScheme
        AppThemeMode.SYSTEM -> if (systemDark) ReeltuColorScheme else LightFalconColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
