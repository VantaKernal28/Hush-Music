package com.music.bitchord.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color

/**
 * Multi-platform ambient silk mesh backdrop seeded by active track artwork colors.
 * On Android 13+, executes an AGSL RuntimeShader; falls back smoothly to multi-stop
 * radial color washes on older APIs and JVM desktop.
 */
@Composable
expect fun ArtworkAmbientBackdrop(
    primaryColor: Color,
    secondaryColor: Color,
    washColor: Color,
    isDark: Boolean,
    isPlaying: Boolean,
    modifier: Modifier = Modifier,
)
