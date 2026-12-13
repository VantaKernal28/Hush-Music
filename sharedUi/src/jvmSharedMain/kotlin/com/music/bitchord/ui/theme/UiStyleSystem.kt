package com.music.bitchord.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.music.bitchord.ui.LocalMaterialUiMode
import com.music.bitchord.ui.LocalRetroMode
import com.music.bitchord.ui.components.expressive.SquircleShape

/**
 * The three mutually exclusive visual modes across Hush Music.
 * Resolving from a single precedence rule prevents conflicting boolean combinations
 * from leaking across screens.
 */
enum class UiStyleMode {
    LIQUID_GLASS,
    MATERIAL_EXPRESSIVE,
    RETRO_HARDWARE,
    ;

    val isGlass: Boolean get() = this == LIQUID_GLASS
    val isMaterial: Boolean get() = this == MATERIAL_EXPRESSIVE
    val isRetro: Boolean get() = this == RETRO_HARDWARE

    companion object {
        fun resolve(materialUiMode: Boolean, retroMode: Boolean): UiStyleMode = when {
            retroMode -> RETRO_HARDWARE
            materialUiMode -> MATERIAL_EXPRESSIVE
            else -> LIQUID_GLASS
        }
    }
}

@Composable
@ReadOnlyComposable
fun currentUiStyleMode(): UiStyleMode =
    UiStyleMode.resolve(
        materialUiMode = LocalMaterialUiMode.current,
        retroMode = LocalRetroMode.current,
    )

/** Mode-specific geometry and surface tokens behind one small interface. */
@Immutable
data class HushModeTokens(
    val mode: UiStyleMode,
    val isDark: Boolean,
    val cardOuterShape: Shape,
    val cardInnerShape: Shape,
    val quickTileShape: Shape,
    val rowShape: Shape,
    val videoShape: Shape,
    val containerColor: Color,
    val borderBrush: Brush,
    val borderWidth: Dp,
)

/** Pure factory resolving [HushModeTokens] for any mode and surface scheme. */
fun resolveHushModeTokens(
    mode: UiStyleMode,
    isDark: Boolean,
    surfaceContainerHigh: Color,
    outlineVariant: Color,
    surfaceContainer: Color = surfaceContainerHigh,
): HushModeTokens = when (mode) {
    UiStyleMode.RETRO_HARDWARE -> HushModeTokens(
        mode = mode,
        isDark = isDark,
        cardOuterShape = RoundedCornerShape(12.dp),
        cardInnerShape = RoundedCornerShape(7.dp),
        quickTileShape = RoundedCornerShape(9.dp),
        rowShape = RoundedCornerShape(10.dp),
        videoShape = RoundedCornerShape(10.dp),
        containerColor = surfaceContainer,
        borderBrush = Brush.verticalGradient(
            listOf(
                if (isDark) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.14f),
                if (isDark) Color.Black.copy(alpha = 0.35f) else Color.Black.copy(alpha = 0.08f),
            ),
        ),
        borderWidth = 1.dp,
    )
    UiStyleMode.MATERIAL_EXPRESSIVE -> HushModeTokens(
        mode = mode,
        isDark = isDark,
        cardOuterShape = SquircleShape(24.dp),
        cardInnerShape = RoundedCornerShape(18.dp),
        quickTileShape = RoundedCornerShape(18.dp),
        rowShape = RoundedCornerShape(18.dp),
        videoShape = RoundedCornerShape(22.dp),
        containerColor = surfaceContainerHigh,
        borderBrush = Brush.verticalGradient(
            listOf(
                outlineVariant.copy(alpha = if (isDark) 0.32f else 0.45f),
                outlineVariant.copy(alpha = if (isDark) 0.18f else 0.25f),
            ),
        ),
        borderWidth = 1.dp,
    )
    UiStyleMode.LIQUID_GLASS -> HushModeTokens(
        mode = mode,
        isDark = isDark,
        cardOuterShape = RoundedCornerShape(14.dp),
        cardInnerShape = RoundedCornerShape(12.dp),
        quickTileShape = RoundedCornerShape(12.dp),
        rowShape = RoundedCornerShape(14.dp),
        videoShape = RoundedCornerShape(12.dp),
        containerColor = if (isDark) {
            Color.White.copy(alpha = 0.06f)
        } else {
            Color.Black.copy(alpha = 0.04f)
        },
        borderBrush = Brush.verticalGradient(
            listOf(
                if (isDark) Color.White.copy(alpha = 0.22f) else Color.Black.copy(alpha = 0.10f),
                if (isDark) Color.White.copy(alpha = 0.05f) else Color.Black.copy(alpha = 0.04f),
            ),
        ),
        borderWidth = 0.75.dp,
    )
}

@Composable
fun rememberHushModeTokens(mode: UiStyleMode = currentUiStyleMode()): HushModeTokens {
    val scheme = MaterialTheme.colorScheme
    val isDark = scheme.surface.luminance() < 0.5f
    return resolveHushModeTokens(
        mode = mode,
        isDark = isDark,
        surfaceContainerHigh = scheme.surfaceContainerHigh,
        outlineVariant = scheme.outlineVariant,
        surfaceContainer = scheme.surfaceContainer,
    )
}

/**
 * Applies mode-appropriate surface framing to tiles and banners without repeating
 * three-way theme branching at every caller.
 */
fun Modifier.hushSurfaceCard(
    tokens: HushModeTokens,
    shape: Shape = tokens.cardOuterShape,
    fillColor: Color = tokens.containerColor,
): Modifier = this
    .clip(shape)
    .background(fillColor, shape)
    .border(tokens.borderWidth, tokens.borderBrush, shape)

/** Contrast-safe foreground color against any [container] color. */
fun contrastInkFor(container: Color): Color =
    if (container.luminance() > 0.48f) Color(0xFF141418) else Color.White

/** Returns true when a surface shape uses hard hardware chamfers rather than soft organic curves. */
fun UiStyleMode.usesMachinedHardwareCorners(): Boolean = isRetro

/** Preferred corner radius in dp for standard album/track sleeves in [this] UI mode. */
fun UiStyleMode.artworkCornerDp(): Dp = when (this) {
    UiStyleMode.LIQUID_GLASS -> 14.dp
    UiStyleMode.MATERIAL_EXPRESSIVE -> 18.dp
    UiStyleMode.RETRO_HARDWARE -> 8.dp
}

/** Preferred corner radius in dp for primary feature cards in [this] UI mode. */
fun UiStyleMode.featureCardCornerDp(): Dp = when (this) {
    UiStyleMode.LIQUID_GLASS -> 22.dp
    UiStyleMode.MATERIAL_EXPRESSIVE -> 26.dp
    UiStyleMode.RETRO_HARDWARE -> 12.dp
}
