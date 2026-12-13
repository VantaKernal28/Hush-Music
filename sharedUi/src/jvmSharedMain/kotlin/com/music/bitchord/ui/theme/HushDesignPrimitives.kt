package com.music.bitchord.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Terracotta-orange live tally and hardware accent used across Retro decks. */
val RetroLiveOrange = Color(0xFFD95B26)

/** Matte dark hardware chassis base used for Retro hardware framing. */
val RetroChassisDark = Color(0xFF17181C)

/** Warm linen hardware chassis used for Retro light mode. */
val RetroChassisLight = Color(0xFFECEAE3)

/** Tactile machined keycap fill for dark Retro controls. */
val RetroKeyDark = Color(0xFF23262D)

/** Tactile keycap fill for light Retro controls. */
val RetroKeyLight = Color(0xFFE0DDD4)

/**
 * Pure mode-derived typography, border, and surface specification so every screen
 * speaks a distinct visual dialect (Liquid Glass, Material 3 Expressive, or
 * Retro Vinyl & Reel Hardware) without scattered if-chains.
 */
@Immutable
data class HushModeChrome(
    val mode: UiStyleMode,
    val isDark: Boolean,
    val panelShape: Shape,
    val chipShape: Shape,
    val buttonShape: Shape,
    val panelFill: Color,
    val elevatedFill: Color,
    val rimBrush: Brush,
    val rimWidth: Dp,
    val accentColor: Color,
    val onAccentColor: Color,
    val titleFontFamily: FontFamily,
    val labelFontFamily: FontFamily,
    val dividerColor: Color,
    val sectionTopSpacing: Dp,
)

/**
 * Pure factory computing deterministic [HushModeChrome] values from [mode],
 * [isDark], and the active [primary] / [surfaceContainerHigh] palette anchors.
 * Kept pure so unit tests can assert mode differentiation without a UI tree.
 */
fun resolveHushModeChrome(
    mode: UiStyleMode,
    isDark: Boolean,
    primary: Color,
    surfaceContainerHigh: Color,
    outlineVariant: Color,
): HushModeChrome {
    val tokens = resolveHushModeTokens(
        mode = mode,
        isDark = isDark,
        surfaceContainerHigh = surfaceContainerHigh,
        outlineVariant = outlineVariant,
    )
    return when (mode) {
        UiStyleMode.LIQUID_GLASS -> {
            val topRim = if (isDark) Color.White.copy(alpha = 0.28f) else Color.White.copy(alpha = 0.86f)
            val bottomRim = if (isDark) Color.White.copy(alpha = 0.05f) else Color.Black.copy(alpha = 0.08f)
            val fill = if (isDark) Color.White.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.66f)
            val elevated = if (isDark) Color.White.copy(alpha = 0.13f) else Color.White.copy(alpha = 0.80f)
            HushModeChrome(
                mode = mode,
                isDark = isDark,
                panelShape = tokens.cardOuterShape,
                chipShape = CircleShape,
                buttonShape = CircleShape,
                panelFill = fill,
                elevatedFill = elevated,
                rimBrush = Brush.verticalGradient(listOf(topRim, bottomRim)),
                rimWidth = 0.75.dp,
                accentColor = primary,
                onAccentColor = contrastInkFor(primary),
                titleFontFamily = FontFamily.SansSerif,
                labelFontFamily = FontFamily.SansSerif,
                dividerColor = if (isDark) Color.White.copy(alpha = 0.10f) else Color.Black.copy(alpha = 0.08f),
                sectionTopSpacing = 22.dp,
            )
        }

        UiStyleMode.MATERIAL_EXPRESSIVE -> {
            val fill = surfaceContainerHigh
            val elevated = if (isDark) {
                surfaceContainerHigh.copy(alpha = 0.96f)
            } else {
                Color.White.copy(alpha = 0.92f)
            }
            HushModeChrome(
                mode = mode,
                isDark = isDark,
                panelShape = RoundedCornerShape(24.dp),
                chipShape = CircleShape,
                buttonShape = RoundedCornerShape(18.dp),
                panelFill = fill,
                elevatedFill = elevated,
                rimBrush = Brush.verticalGradient(
                    listOf(
                        outlineVariant.copy(alpha = 0.42f),
                        outlineVariant.copy(alpha = 0.18f),
                    ),
                ),
                rimWidth = 0.6.dp,
                accentColor = primary,
                onAccentColor = contrastInkFor(primary),
                titleFontFamily = FontFamily.SansSerif,
                labelFontFamily = FontFamily.SansSerif,
                dividerColor = outlineVariant.copy(alpha = 0.35f),
                sectionTopSpacing = 24.dp,
            )
        }

        UiStyleMode.RETRO_HARDWARE -> {
            val fill = if (isDark) RetroChassisDark else RetroChassisLight
            val elevated = if (isDark) RetroKeyDark else RetroKeyLight
            val topBevel = if (isDark) Color.White.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.72f)
            val bottomBevel = if (isDark) Color.Black.copy(alpha = 0.45f) else Color.Black.copy(alpha = 0.16f)
            HushModeChrome(
                mode = mode,
                isDark = isDark,
                panelShape = RoundedCornerShape(12.dp),
                chipShape = RoundedCornerShape(6.dp),
                buttonShape = RoundedCornerShape(8.dp),
                panelFill = fill,
                elevatedFill = elevated,
                rimBrush = Brush.verticalGradient(listOf(topBevel, bottomBevel)),
                rimWidth = 1.dp,
                accentColor = RetroLiveOrange,
                onAccentColor = Color.White,
                titleFontFamily = FontFamily.SansSerif,
                labelFontFamily = FontFamily.Monospace,
                dividerColor = if (isDark) Color.White.copy(alpha = 0.09f) else Color.Black.copy(alpha = 0.12f),
                sectionTopSpacing = 20.dp,
            )
        }
    }
}

/** Remembered [HushModeChrome] wired into active theme palette and brightness. */
@Composable
fun rememberHushModeChrome(uiMode: UiStyleMode = currentUiStyleMode()): HushModeChrome {
    val scheme = MaterialTheme.colorScheme
    val isDark = scheme.background.luminance() < 0.5f
    return remember(
        uiMode,
        isDark,
        scheme.primary,
        scheme.surfaceContainerHigh,
        scheme.outlineVariant,
    ) {
        resolveHushModeChrome(
            mode = uiMode,
            isDark = isDark,
            primary = scheme.primary,
            surfaceContainerHigh = scheme.surfaceContainerHigh,
            outlineVariant = scheme.outlineVariant,
        )
    }
}

/** Applies top-lit translucent glass surface treatment from the 21st.dev reference aesthetic. */
fun Modifier.hushGlassSurface(
    shape: Shape,
    isDark: Boolean,
    tint: Color? = null,
    borderAlpha: Float = if (isDark) 0.24f else 0.76f,
): Modifier {
    val fill = tint ?: if (isDark) Color.White.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.68f)
    val rim = Brush.verticalGradient(
        listOf(
            Color.White.copy(alpha = borderAlpha),
            Color.White.copy(alpha = borderAlpha * 0.22f),
        ),
    )
    return this
        .clip(shape)
        .background(fill, shape)
        .border(0.75.dp, rim, shape)
}

/** Applies clean Material 3 Expressive tonal container elevation without decorative shapes. */
fun Modifier.hushTonalSurface(
    shape: Shape,
    fillColor: Color,
    outlineColor: Color,
): Modifier = this
    .clip(shape)
    .background(fillColor, shape)
    .border(0.6.dp, outlineColor.copy(alpha = 0.30f), shape)

/** Applies matte chamfered Retro hardware casing with subtle top specular lip and bottom shadow. */
fun Modifier.hushHardwareSurface(
    shape: Shape = RoundedCornerShape(12.dp),
    isDark: Boolean,
    fillColor: Color? = null,
): Modifier {
    val fill = fillColor ?: if (isDark) RetroChassisDark else RetroChassisLight
    val rim = Brush.verticalGradient(
        if (isDark) {
            listOf(Color.White.copy(alpha = 0.14f), Color.Black.copy(alpha = 0.45f))
        } else {
            listOf(Color.White.copy(alpha = 0.72f), Color.Black.copy(alpha = 0.16f))
        },
    )
    return this
        .clip(shape)
        .background(fill, shape)
        .border(1.dp, rim, shape)
}

/** Applies the exact panel chrome matching [chrome] (glass, tonal, or hardware). */
fun Modifier.hushAdaptivePanel(
    chrome: HushModeChrome,
    shape: Shape = chrome.panelShape,
    elevated: Boolean = false,
): Modifier {
    val fill = if (elevated) chrome.elevatedFill else chrome.panelFill
    return this
        .clip(shape)
        .background(fill, shape)
        .border(chrome.rimWidth, chrome.rimBrush, shape)
}

/** Computes a balanced 3-stop gradient derived from song artwork palette inputs. */
fun buildSongArtworkGradientColors(
    vibrant: Color,
    dominant: Color,
    ambient: Color,
    isDarkBackdrop: Boolean = true,
): List<Color> {
    val anchorDark = if (isDarkBackdrop) Color(0xFF0B0C10) else Color(0xFF1A1B20)
    val top = lerpColor(dominant, vibrant, 0.34f).let { lerpColor(it, anchorDark, 0.24f) }
    val mid = lerpColor(dominant, ambient, 0.45f).let { lerpColor(it, anchorDark, 0.42f) }
    val bottom = lerpColor(ambient, anchorDark, 0.62f)
    return listOf(top, mid, bottom)
}

private fun lerpColor(start: Color, stop: Color, fraction: Float): Color {
    val t = fraction.coerceIn(0f, 1f)
    return Color(
        red = start.red + (stop.red - start.red) * t,
        green = start.green + (stop.green - start.green) * t,
        blue = start.blue + (stop.blue - start.blue) * t,
        alpha = start.alpha + (stop.alpha - start.alpha) * t,
    )
}

/** Compact mode badge / catalog pill with zero verbose copy. */
@Composable
fun HushModeTag(
    label: String,
    modifier: Modifier = Modifier,
    accent: Boolean = false,
) {
    val uiMode = currentUiStyleMode()
    val chrome = rememberHushModeChrome(uiMode)
    val scheme = MaterialTheme.colorScheme
    val container = when {
        accent && uiMode.isRetro -> RetroLiveOrange.copy(alpha = 0.16f)
        accent && uiMode.isMaterial -> scheme.primaryContainer
        accent -> chrome.accentColor.copy(alpha = 0.18f)
        else -> chrome.elevatedFill
    }
    val content = when {
        accent && uiMode.isRetro -> RetroLiveOrange
        accent && uiMode.isMaterial -> scheme.onPrimaryContainer
        accent -> chrome.accentColor
        else -> scheme.onSurfaceVariant
    }
    val borderColor = when {
        accent && uiMode.isRetro -> RetroLiveOrange.copy(alpha = 0.48f)
        uiMode.isGlass -> Color.White.copy(alpha = if (chrome.isDark) 0.18f else 0.55f)
        else -> scheme.outlineVariant.copy(alpha = 0.35f)
    }

    Box(
        modifier = modifier
            .clip(chrome.chipShape)
            .background(container, chrome.chipShape)
            .border(0.75.dp, borderColor, chrome.chipShape)
            .padding(horizontal = 10.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = if (uiMode.isRetro) label.uppercase() else label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = chrome.labelFontFamily,
                fontWeight = if (uiMode.isRetro) FontWeight.Bold else FontWeight.SemiBold,
                letterSpacing = if (uiMode.isRetro) 1.0.sp else 0.15.sp,
            ),
            color = content,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** Mode-styled compact action pill button used across Artist, Search, and Library headers. */
@Composable
fun HushModeActionPill(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    primary: Boolean = false,
    enabled: Boolean = true,
) {
    val uiMode = currentUiStyleMode()
    val chrome = rememberHushModeChrome(uiMode)
    val scheme = MaterialTheme.colorScheme
    val container = when {
        primary && uiMode.isRetro -> RetroLiveOrange
        primary && uiMode.isMaterial -> scheme.primary
        primary -> chrome.accentColor
        else -> chrome.elevatedFill
    }
    val ink = if (primary) contrastInkFor(container) else scheme.onSurface
    val border = if (primary) {
        Color.White.copy(alpha = 0.22f)
    } else if (uiMode.isGlass) {
        Color.White.copy(alpha = if (chrome.isDark) 0.20f else 0.64f)
    } else {
        scheme.outlineVariant.copy(alpha = 0.42f)
    }

    Row(
        modifier = modifier
            .clip(chrome.buttonShape)
            .background(container.copy(alpha = if (enabled) container.alpha else 0.45f), chrome.buttonShape)
            .border(0.75.dp, border, chrome.buttonShape)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = ink.copy(alpha = if (enabled) 1f else 0.5f),
            modifier = Modifier.size(17.dp),
        )
        Spacer(Modifier.width(7.dp))
        Text(
            text = if (uiMode.isRetro) label.uppercase() else label,
            style = MaterialTheme.typography.labelLarge.copy(
                fontFamily = if (uiMode.isRetro) FontFamily.Monospace else chrome.titleFontFamily,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = if (uiMode.isRetro) 0.9.sp else 0.sp,
            ),
            color = ink.copy(alpha = if (enabled) 1f else 0.5f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** Compact screen title header differentiating Liquid Glass, M3E, and Retro Vinyl & Reel dials. */
@Composable
fun HushCompactHeaderRow(
    title: String,
    retroTag: String,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null,
) {
    val uiMode = currentUiStyleMode()
    val chrome = rememberHushModeChrome(uiMode)
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            if (uiMode.isRetro) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(RetroLiveOrange),
                    )
                    Text(
                        text = retroTag.uppercase(),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.4.sp,
                        ),
                        color = RetroLiveOrange,
                        maxLines = 1,
                    )
                }
                Spacer(Modifier.height(2.dp))
            }
            Text(
                text = title,
                style = MaterialTheme.typography.displayLarge.copy(
                    fontWeight = when (uiMode) {
                        UiStyleMode.LIQUID_GLASS -> FontWeight.Bold
                        UiStyleMode.MATERIAL_EXPRESSIVE -> FontWeight.ExtraBold
                        UiStyleMode.RETRO_HARDWARE -> FontWeight.Bold
                    },
                    letterSpacing = when (uiMode) {
                        UiStyleMode.LIQUID_GLASS -> (-0.6).sp
                        UiStyleMode.MATERIAL_EXPRESSIVE -> (-0.8).sp
                        UiStyleMode.RETRO_HARDWARE -> (-0.3).sp
                    },
                ),
                color = scheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (trailing != null) {
            Spacer(Modifier.width(12.dp))
            trailing()
        }
    }
}

/** Subtle mode-calibrated horizontal hairline divider. */
@Composable
fun HushModeDivider(
    modifier: Modifier = Modifier,
) {
    val chrome = rememberHushModeChrome()
    HorizontalDivider(
        modifier = modifier,
        thickness = if (chrome.mode.isRetro) 0.75.dp else 0.5.dp,
        color = chrome.dividerColor,
    )
}
