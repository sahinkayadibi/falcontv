package com.example.falcontv.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

object GlassTheme {
    val BackgroundGradientStart = Color(0xFF050814)
    val BackgroundGradientEnd = Color(0xFF0A0F24)

    val AmbientNeonPurple = Color(0xFF8B5CF6).copy(alpha = 0.12f)
    val AmbientElectricCyan = Color(0xFF06B6D4).copy(alpha = 0.10f)

    val GlassSurface = Color(0xFF0F1629).copy(alpha = 0.72f)
    val GlassShineStart = Color.White.copy(alpha = 0.08f)
    val GlassShineEnd = Color.White.copy(alpha = 0.02f)

    val BorderNormal = Color.White.copy(alpha = 0.14f)

    // Active/Focused Gradient
    val AccentCyan = Color(0xFF22D3EE)
    val AccentPurple = Color(0xFFA855F7)

    // Text Colors
    val TextPrimary = Color(0xFFF8FAFC)
    val TextSecondary = Color(0xFF94A3B8)
    val TextMuted = Color(0xFF64748B)
}

object GlassSpacing {
    val SectionSpacing = 24.dp
    val InnerCardPadding = 16.dp
    val ItemSpacing = 12.dp
}
