package com.example.falcontv.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.example.falcontv.data.model.AppThemeMode

private val FalconColorScheme = darkColorScheme(
    primary = FalconPrimary,
    onPrimary = Color.White,
    primaryContainer = FalconPrimaryContainer,
    onPrimaryContainer = FalconOnPrimaryContainer,
    secondary = FalconSecondary,
    onSecondary = Color.White,
    secondaryContainer = FalconSecondaryContainer,
    tertiary = FalconTertiary,
    background = FalconBackground,
    onBackground = FalconTextPrimary,
    surface = FalconSurface,
    onSurface = FalconTextPrimary,
    surfaceVariant = FalconSurfaceVariant,
    onSurfaceVariant = FalconTextSecondary
)

private val AmoledColorScheme = darkColorScheme(
    primary = FalconPrimary,
    onPrimary = Color.White,
    primaryContainer = FalconPrimaryContainer,
    onPrimaryContainer = FalconOnPrimaryContainer,
    secondary = FalconSecondary,
    onSecondary = Color.White,
    secondaryContainer = FalconSecondaryContainer,
    tertiary = FalconTertiary,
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

private val OceanColorScheme = darkColorScheme(
    primary = Color(0xFF0EA5E9),
    onPrimary = Color.White,
    primaryContainer = Color(0xFF0369A1),
    onPrimaryContainer = Color(0xFFF0F9FF),
    secondary = Color(0xFF38BDF8),
    onSecondary = Color(0xFF0C4A6E),
    secondaryContainer = Color(0xFF0284C7),
    background = Color(0xFF080F1E),
    onBackground = Color(0xFFF8FAFC),
    surface = Color(0xFF111A2C),
    onSurface = Color(0xFFF8FAFC),
    surfaceVariant = Color(0xFF1E293B),
    onSurfaceVariant = Color(0xFF94A3B8)
)

private val CinemaColorScheme = darkColorScheme(
    primary = Color(0xFFE50914),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFB81D24),
    onPrimaryContainer = Color(0xFFFFEBEB),
    secondary = Color(0xFFF5F5F1),
    onSecondary = Color(0xFF141414),
    secondaryContainer = Color(0xFF222222),
    background = Color(0xFF0D0D0D),
    onBackground = Color(0xFFE5E5E5),
    surface = Color(0xFF1A1A1A),
    onSurface = Color(0xFFE5E5E5),
    surfaceVariant = Color(0xFF2B2B2B),
    onSurfaceVariant = Color(0xFFAAAAAA)
)

private val AuroraColorScheme = darkColorScheme(
    primary = Color(0xFFA855F7),
    onPrimary = Color.White,
    primaryContainer = Color(0xFF7E22CE),
    onPrimaryContainer = Color(0xFFFAF5FF),
    secondary = Color(0xFF22D3EE),
    onSecondary = Color(0xFF083344),
    secondaryContainer = Color(0xFF164E63),
    background = Color(0xFF050814),
    onBackground = Color(0xFFF8FAFC),
    surface = Color(0xFF0F1629),
    onSurface = Color(0xFFF8FAFC),
    surfaceVariant = Color(0xFF1E293B),
    onSurfaceVariant = Color(0xFF94A3B8)
)

@Composable
fun FalcontvTheme(
    themeMode: AppThemeMode = AppThemeMode.DARK,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val colorScheme = when (themeMode) {
        AppThemeMode.DARK -> FalconColorScheme
        AppThemeMode.AMOLED -> AmoledColorScheme
        AppThemeMode.LIGHT -> LightFalconColorScheme
        AppThemeMode.OCEAN -> OceanColorScheme
        AppThemeMode.CINEMA -> CinemaColorScheme
        AppThemeMode.AURORA -> AuroraColorScheme
        AppThemeMode.SYSTEM -> if (systemDark) FalconColorScheme else LightFalconColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
