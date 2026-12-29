/*
 * The glass rendering itself is Kyant0/backdrop (Apache-2.0), vendored at
 * [com.music.bitchord.ui.components.backdrop] — see that package for the
 * upstream attribution. This file is the integration glue, adapted from
 * EchoMusicApp/Echo-Music's GlassEffectConfig/Modifier.liquidGlass (GPL-3.0).
 */
package com.music.bitchord.ui.components

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.graphics.luminance
import com.music.bitchord.ui.theme.LiquidGlassRimBottomDark
import com.music.bitchord.ui.theme.LiquidGlassRimBottomLight
import com.music.bitchord.ui.theme.LiquidGlassSpecularMidDark
import com.music.bitchord.ui.theme.LiquidGlassSpecularMidLight
import com.music.bitchord.ui.theme.LiquidGlassSpecularTopDark
import com.music.bitchord.ui.theme.LiquidGlassSpecularTopLight
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.music.bitchord.data.settings.AppSettings
import com.music.bitchord.ui.components.backdrop.Backdrop
import com.music.bitchord.ui.components.backdrop.backdrops.LayerBackdrop
import com.music.bitchord.ui.components.backdrop.drawBackdrop
import com.music.bitchord.ui.components.backdrop.effects.blur
import com.music.bitchord.ui.components.backdrop.effects.colorControls
import com.music.bitchord.ui.components.backdrop.effects.lens
import com.music.bitchord.ui.components.backdrop.highlight.Highlight
import com.music.bitchord.ui.components.backdrop.highlight.HighlightElement
import com.music.bitchord.ui.components.backdrop.internal.ShapeProvider
import com.music.bitchord.ui.components.backdrop.shadow.Shadow

/** Whether the liquid glass nav bar is turned on — see [AppSettings.liquidGlass]. */
val LocalLiquidGlassEnabled = staticCompositionLocalOf { false }

/** The backdrop content (app UI) that a liquid glass surface samples from. */
val LocalAppBackdrop = staticCompositionLocalOf<Backdrop> { error("No AppBackdrop provided") }

/**
 * Consolidated snapshot of all Liquid Glass optical settings so every surface reads one
 * [CompositionLocal] instead of registering 12 independent [StateFlow] collectors per modifier.
 */
@Immutable
data class LiquidGlassConfig(
    val reduceDynamicBlur: Boolean = false,
    val progressiveBlur: Boolean = false,
    val frostedGlass: Boolean = false,
    val glassPerformance: Boolean = false,
    val depthEffect: Float = 0.85f,
    val transparency: Float = 0.65f,
    val refraction: Float = 0.75f,
    val blurPercentage: Float = 0.70f,
    val vibrancy: Float = 0.85f,
    val lensRefractionHeight: Float = 0.60f,
    val lensRefractionAmount: Float = 0.75f,
    val chromaticAberration: Boolean = true,
    val highlightOpacity: Float = 0.55f,
    val adaptiveContrast: Boolean = true,
) {
    /** Normalized optical fill alpha: stays genuinely translucent in both light and dark modes. */
    fun surfaceFillAlpha(): Float = (0.10f + 0.54f * transparency).coerceIn(0.10f, 0.72f)

    /** Hardware blur radius in dp scaled from [blurPercentage] and [glassPerformance]. */
    fun blurRadiusDp(): Float = when {
        reduceDynamicBlur -> 0f
        glassPerformance -> (28f * blurPercentage).coerceIn(4f, 28f)
        else -> (30f * blurPercentage).coerceIn(0f, 30f)
    }

    /** Effective lens refraction factor; 0 disables lens distortion cleanly. */
    fun effectiveLensAmountDp(maxDp: Float = LENS_MAX_DP): Float =
        if (glassPerformance || refraction <= 0.02f) {
            0f
        } else {
            (maxDp * lensRefractionAmount * refraction.coerceIn(0f, 1f)).coerceIn(0f, maxDp)
        }

    fun effectiveLensHeightDp(maxDp: Float = LENS_MAX_DP): Float =
        if (glassPerformance || refraction <= 0.02f) {
            0f
        } else {
            (maxDp * lensRefractionHeight).coerceIn(0f, maxDp)
        }
}

val LocalLiquidGlassConfig = staticCompositionLocalOf { LiquidGlassConfig() }

@Composable
fun rememberLiquidGlassConfig(): LiquidGlassConfig {
    val reduceDynamicBlur by AppSettings.reduceDynamicBlur.collectAsStateWithLifecycle()
    val progressiveBlur by AppSettings.progressiveBlur.collectAsStateWithLifecycle()
    val frostedGlass by AppSettings.frostedGlass.collectAsStateWithLifecycle()
    val glassPerformance by AppSettings.glassPerformance.collectAsStateWithLifecycle()
    val depthEffect by AppSettings.glassDepthEffect.collectAsStateWithLifecycle()
    val transparency by AppSettings.glassTransparency.collectAsStateWithLifecycle()
    val refraction by AppSettings.glassRefraction.collectAsStateWithLifecycle()
    val blurPercentage by AppSettings.glassBlurPercentage.collectAsStateWithLifecycle()
    val vibrancy by AppSettings.glassVibrancy.collectAsStateWithLifecycle()
    val lensRefractionHeight by AppSettings.glassLensRefractionHeight.collectAsStateWithLifecycle()
    val lensRefractionAmount by AppSettings.glassLensRefractionAmount.collectAsStateWithLifecycle()
    val chromaticAberration by AppSettings.glassChromaticAberration.collectAsStateWithLifecycle()
    val highlightOpacity by AppSettings.glassHighlightOpacity.collectAsStateWithLifecycle()
    val adaptiveContrast by AppSettings.glassAdaptiveContrast.collectAsStateWithLifecycle()
    return remember(
        reduceDynamicBlur,
        progressiveBlur,
        frostedGlass,
        glassPerformance,
        depthEffect,
        transparency,
        refraction,
        blurPercentage,
        vibrancy,
        lensRefractionHeight,
        lensRefractionAmount,
        chromaticAberration,
        highlightOpacity,
        adaptiveContrast,
    ) {
        LiquidGlassConfig(
            reduceDynamicBlur = reduceDynamicBlur,
            progressiveBlur = progressiveBlur,
            frostedGlass = frostedGlass,
            glassPerformance = glassPerformance,
            depthEffect = depthEffect,
            transparency = transparency,
            refraction = refraction,
            blurPercentage = blurPercentage,
            vibrancy = vibrancy,
            lensRefractionHeight = lensRefractionHeight,
            lensRefractionAmount = lensRefractionAmount,
            chromaticAberration = chromaticAberration,
            highlightOpacity = highlightOpacity,
            adaptiveContrast = adaptiveContrast,
        )
    }
}

/**
 * Where a [liquidGlass] surface composed under it also records the glass it
 * draws — the sampled, blurred and tinted backdrop, without its rim or shadow —
 * so a lens above it can refract that surface rather than the page behind it.
 */
internal val LocalGlassExport = compositionLocalOf<LayerBackdrop?> { null }

/**
 * The backdrop blur pipeline requires [android.graphics.RenderEffect] on a
 * [android.graphics.RenderNode], available from Android 12 (API 31).
 */
fun isGlassSupported(sdkInt: Int = Build.VERSION.SDK_INT): Boolean = sdkInt >= Build.VERSION_CODES.S

private const val LENS_MAX_DP = 44f
private const val GLASS_RESOLUTION_SCALE = 0.33f
private const val FROST_RESOLUTION_SCALE = 0.25f

internal val GLASS_EDGE_WIDTH = 0.5.dp
internal val GLASS_EDGE_COLOR = Color.White.copy(alpha = 0.12f)

/**
 * Icon and label colour for content sitting on a glass surface.
 */
@Composable
fun glassContentColor(): Color =
    if (MaterialTheme.colorScheme.surface.luminance() > 0.5f) Color(0xFF121216) else Color.White

/**
 * Selected-tab indicator colour for a glass surface: bright translucent lens in both themes.
 */
@Composable
fun glassIndicatorColor(): Color =
    if (MaterialTheme.colorScheme.surface.luminance() > 0.5f) {
        Color.White.copy(alpha = 0.58f)
    } else {
        Color.White.copy(alpha = DARK_INDICATOR_OPACITY)
    }

private const val DARK_INDICATOR_OPACITY = 0.15f

/**
 * A lightweight visual match for liquid glass over a stable background without backdrop capture.
 */
@Composable
fun Modifier.lightweightLiquidGlass(
    shape: CornerBasedShape,
    fallbackColor: Color,
): Modifier {
    val dark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val useGlass = LocalLiquidGlassEnabled.current && isGlassSupported()
    if (!useGlass) {
        val edge = if (dark) GLASS_EDGE_COLOR else Color.Black.copy(alpha = 0.08f)
        return clip(shape)
            .background(color = fallbackColor, shape = shape)
            .border(GLASS_EDGE_WIDTH, edge, shape)
    }

    val fill = Brush.verticalGradient(
        colors = if (dark) {
            listOf(Color(0xFF28282C).copy(alpha = 0.42f), Color(0xFF1A1A1E).copy(alpha = 0.52f))
        } else {
            listOf(Color.White.copy(alpha = 0.72f), Color.White.copy(alpha = 0.50f))
        },
    )
    val sheen = Brush.linearGradient(
        0f to Color.White.copy(alpha = if (dark) 0.12f else 0.42f),
        0.45f to Color.Transparent,
        1f to Color.Transparent,
    )
    val rim = Brush.verticalGradient(
        colors = if (dark) {
            listOf(Color.White.copy(alpha = 0.22f), Color.White.copy(alpha = 0.05f))
        } else {
            listOf(Color.White.copy(alpha = 0.85f), Color.Black.copy(alpha = 0.07f))
        },
    )

    return clip(shape)
        .background(fill)
        .background(sheen)
        .border(width = 0.85.dp, brush = rim, shape = shape)
}

/**
 * Just the rim of liquid glass — the directional [Highlight] that catches the
 * light along a glass edge — for a control that keeps its own fill.
 */
@Composable
fun Modifier.liquidGlassRim(shape: CornerBasedShape): Modifier {
    if (!LocalLiquidGlassEnabled.current || !isGlassSupported()) return this
    val shapeProvider = remember(shape) { ShapeProvider { shape } }
    return then(
        HighlightElement(
            shapeProvider = shapeProvider,
            highlight = { Highlight.Default },
        ),
    )
}

/**
 * Multi-layered glass surface for general composables and cards without backdrop capture.
 */
@Composable
fun Modifier.liquidGlassSurface(
    shape: Shape,
    tint: Color = Color.Unspecified,
    base: Color = Color.Unspecified,
): Modifier {
    val dark = MaterialTheme.colorScheme.surface.luminance() < 0.5f

    val fill = Brush.verticalGradient(
        colors = if (dark) {
            listOf(Color(0xFF26262A).copy(alpha = 0.46f), Color(0xFF1B1B1F).copy(alpha = 0.56f))
        } else {
            listOf(Color.White.copy(alpha = 0.76f), Color.White.copy(alpha = 0.54f))
        },
    )

    val sheen = Brush.linearGradient(
        0f to Color.White.copy(alpha = if (dark) 0.14f else 0.50f),
        0.42f to Color.Transparent,
        1f to Color.Transparent,
    )

    val rim = Brush.verticalGradient(
        0f to if (dark) LiquidGlassSpecularTopDark else LiquidGlassSpecularTopLight,
        0.22f to if (dark) LiquidGlassSpecularMidDark else LiquidGlassSpecularMidLight,
        1f to if (dark) LiquidGlassRimBottomDark else LiquidGlassRimBottomLight,
    )

    return this
        .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
        .clip(shape)
        .then(if (base.isSpecified) Modifier.background(base) else Modifier)
        .background(fill)
        .then(
            if (tint.isSpecified) {
                Modifier.background(
                    Brush.verticalGradient(
                        colors = listOf(
                            tint.copy(alpha = if (dark) 0.16f else 0.14f),
                            tint.copy(alpha = 0.03f),
                        ),
                    ),
                )
            } else {
                Modifier
            },
        )
        .background(sheen)
        .border(width = 1.dp, brush = rim, shape = shape)
}

/**
 * Renders this composable as a real refracting liquid glass surface sampling [backdrop].
 * Uses hardware RenderEffect blur + lens refraction on Android 12/13+, a single crisp directional
 * specular highlight (no double-drawn borders), and an authentic fallback when disabled/unsupported.
 */
@Composable
fun Modifier.liquidGlass(
    shape: CornerBasedShape,
    surfaceTint: Color? = null,
    config: LiquidGlassConfig = LocalLiquidGlassConfig.current,
    backdrop: Backdrop = LocalAppBackdrop.current,
): Modifier {
    val dark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val fillAlpha = config.surfaceFillAlpha()
    val fill = remember(dark, fillAlpha) {
        Brush.verticalGradient(
            colors = if (dark) {
                listOf(
                    Color(0xFF28282C).copy(alpha = (fillAlpha * 0.92f).coerceAtLeast(0.08f)),
                    Color(0xFF1A1A1E).copy(alpha = (fillAlpha * 1.06f).coerceAtMost(0.84f)),
                )
            } else {
                listOf(
                    Color.White.copy(alpha = (fillAlpha * 1.04f).coerceAtMost(0.76f)),
                    Color(0xFFF4F5F8).copy(alpha = (fillAlpha * 0.86f).coerceAtLeast(0.10f)),
                )
            },
        )
    }

    val sheenAlpha = if (dark) {
        (0.03f + 0.24f * config.depthEffect).coerceIn(0.02f, 0.30f)
    } else {
        (0.14f + 0.44f * config.depthEffect).coerceIn(0.10f, 0.62f)
    }
    val sheen = remember(sheenAlpha) {
        Brush.linearGradient(
            0f to Color.White.copy(alpha = sheenAlpha),
            0.42f to Color.Transparent,
            1f to Color.Transparent,
        )
    }

    if (!isGlassSupported() || config.reduceDynamicBlur) {
        val rimTopAlpha = (config.highlightOpacity * 0.72f).coerceIn(0f, 0.72f)
        val rimBottomAlpha = (config.highlightOpacity * 0.18f).coerceIn(0f, 0.22f)
        val fallbackRim = remember(dark, rimTopAlpha, rimBottomAlpha) {
            Brush.verticalGradient(
                colors = if (dark) {
                    listOf(Color.White.copy(alpha = rimTopAlpha), Color.White.copy(alpha = rimBottomAlpha))
                } else {
                    listOf(Color.White.copy(alpha = rimTopAlpha), Color.Black.copy(alpha = rimBottomAlpha))
                },
            )
        }
        return this
            .clip(shape)
            .background(fill)
            .then(
                if (config.frostedGlass) {
                    Modifier.background(if (dark) Color.White.copy(alpha = 0.07f) else Color.White.copy(alpha = 0.24f))
                } else if (surfaceTint != null) {
                    Modifier.background(surfaceTint)
                } else {
                    Modifier
                },
            )
            .background(sheen)
            .border(width = 0.85.dp, brush = fallbackRim, shape = shape)
    }

    val exportedBackdrop = LocalGlassExport.current
    val density = LocalDensity.current
    val resolutionScale = if (config.glassPerformance) FROST_RESOLUTION_SCALE else GLASS_RESOLUTION_SCALE
    val blurPx = with(density) { config.blurRadiusDp().dp.toPx() } * resolutionScale
    val lensHeightPx = with(density) { config.effectiveLensHeightDp().dp.toPx() } * resolutionScale
    val lensAmountPx = with(density) { config.effectiveLensAmountDp().dp.toPx() } * resolutionScale
    val saturation = (0.75f + 1.15f * config.vibrancy).coerceIn(0.75f, 1.9f)
    val shouldRefract = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        !config.glassPerformance &&
        config.refraction > 0.02f &&
        (lensHeightPx > 0.5f || lensAmountPx > 0.5f)

    return this.drawBackdrop(
        backdrop = backdrop,
        shape = { shape },
        effects = {
            colorControls(saturation = saturation)
            if (blurPx > 0.25f) blur(blurPx)
            if (shouldRefract) {
                lens(
                    refractionHeight = lensHeightPx,
                    refractionAmount = lensAmountPx,
                    depthEffect = config.depthEffect > 0.05f,
                    chromaticAberration = config.chromaticAberration,
                )
            }
        },
        highlight = { Highlight.Default.copy(alpha = config.highlightOpacity.coerceIn(0f, 1f)) },
        shadow = { Shadow.Default.copy(alpha = (config.depthEffect * 0.9f).coerceIn(0f, 0.9f)) },
        onDrawSurface = {
            drawRect(fill)
            if (config.frostedGlass) {
                drawRect(if (dark) Color.White.copy(alpha = 0.06f) else Color.White.copy(alpha = 0.18f))
            }
            if (surfaceTint != null) {
                drawRect(surfaceTint)
            }
            if (config.adaptiveContrast) {
                drawRect(
                    if (dark) Color.Black.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.12f),
                )
            }
            if (config.vibrancy > 0.05f) {
                val bleedAlpha = ((config.vibrancy - 0.05f) * 0.045f).coerceIn(0f, 0.045f)
                val liftColor = surfaceTint ?: Color.White
                drawRect(liftColor.copy(alpha = bleedAlpha))
            }
            drawRect(sheen)
        },
        exportedBackdrop = exportedBackdrop,
        backdropScale = resolutionScale,
    )
}
