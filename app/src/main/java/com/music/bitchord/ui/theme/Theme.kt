package com.music.bitchord.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.materialkolor.PaletteStyle
import com.materialkolor.rememberDynamicColorScheme
import com.music.bitchord.data.settings.AppFont
import com.music.bitchord.data.settings.AppSettings

/** Continuous iOS 26 Liquid Glass squircle corner geometry. */
fun HushSquircleShape(radius: Dp): RoundedCornerShape =
    RoundedCornerShape(CornerSize(radius))

/** Standard Liquid Glass corner radii with optical squircle cadence */
val StandardShapes = Shapes(
    extraSmall = HushSquircleShape(6.dp),
    small = HushSquircleShape(10.dp),
    medium = HushSquircleShape(14.dp),
    large = HushSquircleShape(18.dp),
    extraLarge = HushSquircleShape(24.dp),
)

/** Material 3 Expressive corner radii: expanded organic containers (24-28dp) */
val ExpressiveShapes = Shapes(
    extraSmall = HushSquircleShape(8.dp),
    small = HushSquircleShape(14.dp),
    medium = HushSquircleShape(20.dp),
    large = HushSquircleShape(24.dp),
    extraLarge = HushSquircleShape(28.dp),
)

val LocalExpressiveMode = compositionLocalOf { false }
val LocalHushAccent = compositionLocalOf { HushSunsetOrange }
val LocalDynamicSeedColor = compositionLocalOf { HushSunsetOrange }

private val ThemeColorSpring = spring<Color>(
    dampingRatio = Spring.DampingRatioNoBouncy,
    stiffness = Spring.StiffnessLow,
)

@Composable
fun BitChordTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    font: AppFont = AppFont.DEFAULT,
    content: @Composable () -> Unit,
) {
    val currentAccentId by AppSettings.themeAccent.collectAsStateWithLifecycle()
    val materialUiMode by AppSettings.materialUiMode.collectAsStateWithLifecycle()
    val amoledBlack by AppSettings.amoledBlack.collectAsStateWithLifecycle()
    val trackSeed by DynamicThemeSeedStore.currentSeed.collectAsState()

    val baseResolvedAccent = resolveAccentColor(currentAccentId, darkTheme)
    val paletteSeed = when {
        currentAccentId == "dynamic" && trackSeed != null -> trackSeed!!.seedColor
        else -> baseResolvedAccent
    }
    val animatedSeedColor by animateColorAsState(
        targetValue = paletteSeed,
        animationSpec = ThemeColorSpring,
        label = "hush_theme_seed",
    )
    val animatedAccentColor by animateColorAsState(
        targetValue = baseResolvedAccent,
        animationSpec = ThemeColorSpring,
        label = "hush_accent_color",
    )

    val dynamicScheme = rememberDynamicColorScheme(
        seedColor = animatedSeedColor,
        isDark = darkTheme,
        isAmoled = darkTheme && amoledBlack,
        style = if (materialUiMode) PaletteStyle.Expressive else PaletteStyle.TonalSpot,
    )

    val smoothedPrimary by animateColorAsState(
        targetValue = animatedAccentColor,
        animationSpec = ThemeColorSpring,
        label = "hush_scheme_primary",
    )
    val smoothedBackground by animateColorAsState(
        targetValue = if (darkTheme && amoledBlack) Color.Black else dynamicScheme.background,
        animationSpec = ThemeColorSpring,
        label = "hush_scheme_bg",
    )
    val smoothedSurface by animateColorAsState(
        targetValue = if (darkTheme && amoledBlack) Color.Black else dynamicScheme.surface,
        animationSpec = ThemeColorSpring,
        label = "hush_scheme_surface",
    )
    val smoothedContainer by animateColorAsState(
        targetValue = if (darkTheme && amoledBlack) Color(0xFF0A0A0D) else dynamicScheme.surfaceContainer,
        animationSpec = ThemeColorSpring,
        label = "hush_scheme_container",
    )

    val colorScheme = dynamicScheme.copy(
        primary = smoothedPrimary,
        primaryContainer = smoothedPrimary.copy(alpha = if (darkTheme) 0.28f else 0.20f),
        onPrimaryContainer = if (darkTheme) Color.White else Color(0xFF121216),
        background = smoothedBackground,
        surface = smoothedSurface,
        surfaceContainer = smoothedContainer,
        surfaceDim = if (darkTheme && amoledBlack) Color.Black else dynamicScheme.surfaceDim,
        surfaceContainerLowest = if (darkTheme && amoledBlack) Color.Black else dynamicScheme.surfaceContainerLowest,
        surfaceContainerLow = if (darkTheme && amoledBlack) Color(0xFF060608) else dynamicScheme.surfaceContainerLow,
        surfaceContainerHigh = if (darkTheme && amoledBlack) Color(0xFF121216) else dynamicScheme.surfaceContainerHigh,
        surfaceContainerHighest = if (darkTheme && amoledBlack) Color(0xFF1A1A1E) else dynamicScheme.surfaceContainerHighest,
        onBackground = if (darkTheme) Color.White else dynamicScheme.onBackground,
        onSurface = if (darkTheme) Color(0xFFF4F4F6) else dynamicScheme.onSurface,
    )

    val customFontPath by AppSettings.customFontPath.collectAsStateWithLifecycle()
    val customTypography = remember(customFontPath) {
        if (!customFontPath.isNullOrBlank()) {
            val file = java.io.File(customFontPath!!)
            if (file.exists() && file.canRead()) {
                try {
                    val customFamily = FontFamily(Font(file))
                    BitChordTypography.withFamily(customFamily)
                } catch (_: Throwable) {
                    null
                }
            } else null
        } else null
    }

    val resolvedTypography = when {
        materialUiMode || font == AppFont.PIXEL_ROUND -> PixelRoundTypography
        font == AppFont.DEFAULT -> BitChordTypography
        font == AppFont.LEGACY -> LegacyTypography
        font == AppFont.CUSTOM -> customTypography ?: BitChordTypography
        else -> BitChordTypography
    }

    val shapes = if (materialUiMode) ExpressiveShapes else StandardShapes

    CompositionLocalProvider(
        LocalExpressiveMode provides materialUiMode,
        LocalHushAccent provides smoothedPrimary,
        LocalDynamicSeedColor provides animatedSeedColor,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = resolvedTypography,
            shapes = shapes,
            content = content,
        )
    }
}

/** Hush Music's primary theme entrypoint. */
@Composable
fun HushMusicTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    font: AppFont = AppFont.DEFAULT,
    content: @Composable () -> Unit,
) = BitChordTheme(darkTheme, font, content)

@Composable
fun SystemBarIcons(dark: Boolean) {
    val view = LocalView.current
    if (view.isInEditMode) return
    val window = findWindow(view) ?: return
    SideEffect {
        WindowCompat.getInsetsController(window, view).apply {
            isAppearanceLightStatusBars = dark
            isAppearanceLightNavigationBars = dark
        }
    }
}
