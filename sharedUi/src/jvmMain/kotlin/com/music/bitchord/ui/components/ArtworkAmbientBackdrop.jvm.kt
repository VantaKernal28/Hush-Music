package com.music.bitchord.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

private val DesktopAmbientSpring = spring<Color>(
    dampingRatio = Spring.DampingRatioNoBouncy,
    stiffness = Spring.StiffnessLow,
)

@Composable
actual fun ArtworkAmbientBackdrop(
    primaryColor: Color,
    secondaryColor: Color,
    washColor: Color,
    isDark: Boolean,
    isPlaying: Boolean,
    modifier: Modifier,
) {
    val smoothPrimary by animateColorAsState(primaryColor, DesktopAmbientSpring, label = "jvmAmbientPrimary")
    val smoothSecondary by animateColorAsState(secondaryColor, DesktopAmbientSpring, label = "jvmAmbientSecondary")
    val smoothWash by animateColorAsState(washColor, DesktopAmbientSpring, label = "jvmAmbientWash")

    Canvas(modifier = modifier.background(smoothWash)) {
        val w = size.width
        val h = size.height
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(smoothPrimary.copy(alpha = if (isDark) 0.42f else 0.24f), Color.Transparent),
                center = Offset(w * 0.3f, h * 0.28f),
                radius = maxOf(w, h) * 0.75f,
            ),
        )
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(smoothSecondary.copy(alpha = if (isDark) 0.32f else 0.20f), Color.Transparent),
                center = Offset(w * 0.75f, h * 0.74f),
                radius = maxOf(w, h) * 0.75f,
            ),
        )
    }
}
