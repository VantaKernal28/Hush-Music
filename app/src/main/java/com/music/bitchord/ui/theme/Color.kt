package com.music.bitchord.ui.theme

import android.os.Build
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

// Warm editorial coral, peach, and obsidian surface hierarchy (zero generic purple-blue AI defaults)
val HushSunsetOrange = Color(0xFFFF6E40)
val HushPeach = Color(0xFFFFAB91)
val HushDeepLavender = Color(0xFFB388FF)
val HushViolet = Color(0xFF7E57C2)

// Elevated obsidian surfaces preserving contrast over glass layers
val HushAmoledDark = Color(0xFF0A0A0D)
val HushCharcoalSurface = Color(0xFF141418)
val HushSurfaceVariant = Color(0xFF1E1F25)
val HushCardSurface = Color(0xFF262730)
val HushOutline = Color(0xFF343540)

// Liquid Glass specular & rim reflection stops
val LiquidGlassSpecularTopDark = Color(0x52FFFFFF)
val LiquidGlassSpecularMidDark = Color(0x16FFFFFF)
val LiquidGlassRimBottomDark = Color(0x0BFFFFFF)
val LiquidGlassSpecularTopLight = Color(0xCCFFFFFF)
val LiquidGlassSpecularMidLight = Color(0x55FFFFFF)
val LiquidGlassRimBottomLight = Color(0x1F000000)

// Warm editorial multi-stop gradient for hero highlights and badges
val HushSunsetGradient = listOf(
    Color(0xFFFF5722),
    Color(0xFFFF7A45),
    Color(0xFFFFAB91),
    Color(0xFFFFC8A2),
    Color(0xFFE53935),
)

val AccentRed = HushSunsetOrange

/** Accent Color Swatch definition for app-wide dynamic theme customization */
data class HushAccentSwatch(
    val id: String,
    val name: String,
    val primary: Color,
    val secondary: Color,
    val isDynamic: Boolean = false,
)

/**
 * 23-Color Circular Accent Swatch Palette covering every color spectrum
 * plus dynamic track/wallpaper Monet.
 */
val HushAccents = listOf(
    HushAccentSwatch("sunset", "Coral Sunset", Color(0xFFFF6E40), Color(0xFFFFAB91)),
    HushAccentSwatch("crimson", "Crimson", Color(0xFFE53935), Color(0xFFEF9A9A)),
    HushAccentSwatch("ruby", "Ruby", Color(0xFFD81B60), Color(0xFFF48FB1)),
    HushAccentSwatch("rose", "Rose Pink", Color(0xFFEC407A), Color(0xFFF8BBD0)),
    HushAccentSwatch("sakura", "Sakura", Color(0xFFF06292), Color(0xFFFCE4EC)),
    HushAccentSwatch("magenta", "Magenta", Color(0xFFE040FB), Color(0xFFEA80FC)),
    HushAccentSwatch("violet", "Electric Violet", Color(0xFF7C4DFF), Color(0xFFB388FF)),
    HushAccentSwatch("purple", "Royal Purple", Color(0xFF9C27B0), Color(0xFFCE93D8)),
    HushAccentSwatch("indigo", "Deep Indigo", Color(0xFF3F51B5), Color(0xFF9FA8DA)),
    HushAccentSwatch("cobalt", "Cobalt Blue", Color(0xFF1E88E5), Color(0xFF90CAF9)),
    HushAccentSwatch("sky", "Sky Blue", Color(0xFF03A9F4), Color(0xFF81D4FA)),
    HushAccentSwatch("cyan", "Cyan", Color(0xFF00BCD4), Color(0xFF80DEEA)),
    HushAccentSwatch("mint", "Aqua Mint", Color(0xFF26A69A), Color(0xFF80CBC4)),
    HushAccentSwatch("emerald", "Emerald", Color(0xFF43A047), Color(0xFFA5D6A7)),
    HushAccentSwatch("forest", "Forest Green", Color(0xFF2E7D32), Color(0xFF81C784)),
    HushAccentSwatch("lime", "Lime", Color(0xFF7CB342), Color(0xFFC5E1A5)),
    HushAccentSwatch("amber", "Solar Amber", Color(0xFFFFB300), Color(0xFFFFE082)),
    HushAccentSwatch("tangerine", "Tangerine", Color(0xFFFF9800), Color(0xFFFFCC80)),
    HushAccentSwatch("terracotta", "Warm Terracotta", Color(0xFFD84315), Color(0xFFFFAB91)),
    HushAccentSwatch("espresso", "Espresso", Color(0xFF6D4C41), Color(0xFFBCAAA4)),
    HushAccentSwatch("slate", "Slate Gray", Color(0xFF607D8B), Color(0xFFB0BEC5)),
    HushAccentSwatch("monochrome", "Pure Monochrome", Color(0xFF9E9E9E), Color(0xFFE0E0E0)),
    HushAccentSwatch("dynamic", "Dynamic Monet", Color(0xFFFF6E40), Color(0xFFFFAB91), isDynamic = true),
)

@Composable
fun resolveAccentColor(accentId: String, dark: Boolean): Color {
    val context = LocalContext.current
    val trackSeed by DynamicThemeSeedStore.currentSeed.collectAsState()
    if (accentId == "dynamic") {
        trackSeed?.accentColor?.let { return it }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val scheme = if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            return scheme.primary
        }
    }
    return HushAccents.find { it.id == accentId }?.primary ?: HushSunsetOrange
}

internal val FallbackDarkColors = darkColorScheme(
    primary = HushSunsetOrange,
    onPrimary = Color.Black,
    secondary = HushPeach,
    onSecondary = Color.Black,
    tertiary = HushSunsetGradient[2],
    onTertiary = Color.Black,
    background = HushAmoledDark,
    onBackground = Color.White,
    surface = HushCharcoalSurface,
    onSurface = Color.White,
    surfaceVariant = HushSurfaceVariant,
    onSurfaceVariant = Color(0xFFB4B6C2),
    outline = HushOutline,
)

internal val FallbackLightColors = lightColorScheme(
    primary = HushSunsetOrange,
    onPrimary = Color.White,
    secondary = Color(0xFFE64A19),
    onSecondary = Color.White,
    tertiary = Color(0xFF8C5A3C),
    onTertiary = Color.White,
    background = Color(0xFFFBFBFD),
    onBackground = Color(0xFF121216),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF121216),
    surfaceVariant = Color(0xFFF1F0F4),
    onSurfaceVariant = Color(0xFF5A5B66),
    surfaceContainer = Color(0xFFF3F2F6),
    surfaceContainerHigh = Color(0xFFEBEAEF),
    outline = Color(0xFFDFDDE6),
)
