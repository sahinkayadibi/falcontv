package com.example.falcontv.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class FalconGlassPalette(
    val backgroundGradientStart: Color = Color(0xFF050814),
    val backgroundGradientEnd: Color = Color(0xFF0A0F24),
    val ambientPrimary: Color = Color(0xFF8B5CF6).copy(alpha = 0.14f),
    val ambientSecondary: Color = Color(0xFFA78BFA).copy(alpha = 0.09f),
    val glassSurface: Color = Color(0xFF0F1629).copy(alpha = 0.72f),
    val glassShineStart: Color = Color.White.copy(alpha = 0.08f),
    val glassShineEnd: Color = Color.White.copy(alpha = 0.02f),
    val borderNormal: Color = Color.White.copy(alpha = 0.14f),
    val accentPrimary: Color = Color(0xFF8B5CF6),
    val accentSecondary: Color = Color(0xFFA855F7),
    val textPrimary: Color = Color(0xFFF8FAFC),
    val textSecondary: Color = Color(0xFF94A3B8),
    val textMuted: Color = Color(0xFF64748B)
)

val LocalFalconGlassPalette = staticCompositionLocalOf { FalconGlassPalette() }

object GlassTheme {
    val BackgroundGradientStart: Color
        @Composable @ReadOnlyComposable get() = LocalFalconGlassPalette.current.backgroundGradientStart

    val BackgroundGradientEnd: Color
        @Composable @ReadOnlyComposable get() = LocalFalconGlassPalette.current.backgroundGradientEnd

    val AmbientNeonPurple: Color
        @Composable @ReadOnlyComposable get() = LocalFalconGlassPalette.current.ambientPrimary

    val AmbientElectricCyan: Color
        @Composable @ReadOnlyComposable get() = LocalFalconGlassPalette.current.ambientSecondary

    val GlassSurface: Color
        @Composable @ReadOnlyComposable get() = LocalFalconGlassPalette.current.glassSurface

    val GlassShineStart: Color
        @Composable @ReadOnlyComposable get() = LocalFalconGlassPalette.current.glassShineStart

    val GlassShineEnd: Color
        @Composable @ReadOnlyComposable get() = LocalFalconGlassPalette.current.glassShineEnd

    val BorderNormal: Color
        @Composable @ReadOnlyComposable get() = LocalFalconGlassPalette.current.borderNormal

    // Active/Focused Gradient — dynamically tracks active theme accent
    val AccentCyan: Color
        @Composable @ReadOnlyComposable get() = LocalFalconGlassPalette.current.accentPrimary

    val AccentPurple: Color
        @Composable @ReadOnlyComposable get() = LocalFalconGlassPalette.current.accentSecondary

    // Text Colors
    val TextPrimary: Color
        @Composable @ReadOnlyComposable get() = LocalFalconGlassPalette.current.textPrimary

    val TextSecondary: Color
        @Composable @ReadOnlyComposable get() = LocalFalconGlassPalette.current.textSecondary

    val TextMuted: Color
        @Composable @ReadOnlyComposable get() = LocalFalconGlassPalette.current.textMuted
}

object GlassSpacing {
    val SectionSpacing = 24.dp
    val InnerCardPadding = 16.dp
    val ItemSpacing = 12.dp
}
