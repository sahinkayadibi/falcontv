package com.example.falcontv.ui.theme

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.unit.dp

/**
 * Common Root Background for Deep Navy Glassmorphism.
 * Uses a linear background gradient and two soft radial gradients for ambient lighting
 * without expensive blurs.
 */
@Composable
fun DeepNavyAmbientBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val bgStart = GlassTheme.BackgroundGradientStart
    val bgEnd = GlassTheme.BackgroundGradientEnd
    val ambientPrimary = GlassTheme.AmbientNeonPurple
    val ambientSecondary = GlassTheme.AmbientElectricCyan

    Box(
        modifier = modifier
            .fillMaxSize()
            .drawBehind {
                // Main linear gradient
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(bgStart, bgEnd)
                    )
                )

                // Top left ambient light (Theme primary)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(ambientPrimary, Color.Transparent),
                        center = Offset(size.width * 0.1f, size.height * 0.1f),
                        radius = size.width.coerceAtLeast(size.height) * 0.5f
                    ),
                    center = Offset(size.width * 0.1f, size.height * 0.1f)
                )

                // Bottom right ambient light (Theme secondary)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(ambientSecondary, Color.Transparent),
                        center = Offset(size.width * 0.9f, size.height * 0.9f),
                        radius = size.width.coerceAtLeast(size.height) * 0.5f
                    ),
                    center = Offset(size.width * 0.9f, size.height * 0.9f)
                )
            }
    ) {
        content()
    }
}

/**
 * Optimized frosted glass surface card without blur() to support Fire TV and low-end devices.
 * Uses layered semi-transparent dark surface and a subtle top-down white shine.
 */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    isFocused: Boolean = false,
    content: @Composable BoxScope.() -> Unit
) {
    val borderWidth by animateDpAsState(
        targetValue = if (isFocused) 2.dp else 0.85.dp,
        label = "borderWidth"
    )

    val borderBrush = if (isFocused) {
        Brush.linearGradient(
            colors = listOf(GlassTheme.AccentCyan, GlassTheme.AccentPurple)
        )
    } else {
        SolidColor(GlassTheme.BorderNormal)
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(GlassTheme.GlassSurface)
            .background(
                Brush.verticalGradient(
                    colors = listOf(GlassTheme.GlassShineStart, GlassTheme.GlassShineEnd)
                )
            )
            .border(
                width = borderWidth,
                brush = borderBrush,
                shape = RoundedCornerShape(18.dp)
            )
    ) {
        content()
    }
}

@Composable
fun GlassChip(
    modifier: Modifier = Modifier,
    isActive: Boolean = false,
    content: @Composable BoxScope.() -> Unit
) {
    val bgBrush = if (isActive) {
        Brush.linearGradient(
            colors = listOf(
                GlassTheme.AccentCyan.copy(alpha = 0.2f),
                GlassTheme.AccentPurple.copy(alpha = 0.2f)
            )
        )
    } else {
        SolidColor(GlassTheme.GlassSurface)
    }

    val borderBrush = if (isActive) {
        Brush.linearGradient(
            colors = listOf(GlassTheme.AccentCyan, GlassTheme.AccentPurple)
        )
    } else {
        SolidColor(GlassTheme.BorderNormal)
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(bgBrush)
            .border(
                width = 0.85.dp,
                brush = borderBrush,
                shape = RoundedCornerShape(50)
            )
    ) {
        content()
    }
}

/**
 * Modern rounded toggle button.
 */
@Composable
fun GlassSwitch(
    checked: Boolean,
    modifier: Modifier = Modifier,
    isFocused: Boolean = false
) {
    val thumbAlignment = if (checked) Alignment.CenterEnd else Alignment.CenterStart
    val trackBrush = if (checked) {
        Brush.linearGradient(
            colors = listOf(GlassTheme.AccentCyan, GlassTheme.AccentPurple)
        )
    } else {
        SolidColor(GlassTheme.GlassSurface)
    }
    
    val borderWidth by animateDpAsState(
        targetValue = if (isFocused) 2.dp else 0.85.dp,
        label = "switchBorder"
    )

    val borderBrush = if (isFocused) {
        Brush.linearGradient(colors = listOf(GlassTheme.AccentCyan, GlassTheme.AccentPurple))
    } else if (!checked) {
        SolidColor(GlassTheme.BorderNormal)
    } else {
        SolidColor(Color.Transparent)
    }

    Box(
        modifier = modifier
            .size(width = 44.dp, height = 24.dp)
            .clip(CircleShape)
            .background(trackBrush)
            .border(width = borderWidth, brush = borderBrush, shape = CircleShape)
            .padding(2.dp),
        contentAlignment = thumbAlignment
    ) {
        Box(
            modifier = Modifier
                .size(20.dp)
                .clip(CircleShape)
                .background(Color.White)
        )
    }
}
