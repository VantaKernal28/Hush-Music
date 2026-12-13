package com.music.bitchord.ui.theme

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HushDesignPrimitivesTest {

    private val primary = Color(0xFF7B61FF)
    private val darkSurface = Color(0xFF1D1F24)
    private val lightSurface = Color(0xFFF2F1F6)
    private val outline = Color(0xFF6B7080)

    @Test
    fun `liquid glass uses circular pills and translucent glass fill`() {
        val darkGlass = resolveHushModeChrome(
            mode = UiStyleMode.LIQUID_GLASS,
            isDark = true,
            primary = primary,
            surfaceContainerHigh = darkSurface,
            outlineVariant = outline,
        )
        val lightGlass = resolveHushModeChrome(
            mode = UiStyleMode.LIQUID_GLASS,
            isDark = false,
            primary = primary,
            surfaceContainerHigh = lightSurface,
            outlineVariant = outline,
        )

        assertEquals(CircleShape, darkGlass.chipShape)
        assertEquals(CircleShape, darkGlass.buttonShape)
        assertEquals(0.75.dp, darkGlass.rimWidth)
        assertEquals(primary, darkGlass.accentColor)
        assertTrue(darkGlass.panelFill.alpha < 0.25f)
        assertTrue(lightGlass.panelFill.alpha > darkGlass.panelFill.alpha)
    }

    @Test
    fun `material expressive uses rounded panels with primary accent and no retro monospace`() {
        val m3e = resolveHushModeChrome(
            mode = UiStyleMode.MATERIAL_EXPRESSIVE,
            isDark = true,
            primary = primary,
            surfaceContainerHigh = darkSurface,
            outlineVariant = outline,
        )

        assertEquals(RoundedCornerShape(24.dp), m3e.panelShape)
        assertEquals(RoundedCornerShape(18.dp), m3e.buttonShape)
        assertEquals(CircleShape, m3e.chipShape)
        assertEquals(darkSurface, m3e.panelFill)
        assertEquals(primary, m3e.accentColor)
        assertEquals(FontFamily.SansSerif, m3e.labelFontFamily)
    }

    @Test
    fun `retro hardware enforces chamfered panels monospace tags and live orange accent`() {
        val darkRetro = resolveHushModeChrome(
            mode = UiStyleMode.RETRO_HARDWARE,
            isDark = true,
            primary = primary,
            surfaceContainerHigh = darkSurface,
            outlineVariant = outline,
        )
        val lightRetro = resolveHushModeChrome(
            mode = UiStyleMode.RETRO_HARDWARE,
            isDark = false,
            primary = primary,
            surfaceContainerHigh = lightSurface,
            outlineVariant = outline,
        )

        assertEquals(RoundedCornerShape(12.dp), darkRetro.panelShape)
        assertEquals(RoundedCornerShape(6.dp), darkRetro.chipShape)
        assertEquals(RoundedCornerShape(8.dp), darkRetro.buttonShape)
        assertEquals(RetroLiveOrange, darkRetro.accentColor)
        assertEquals(FontFamily.Monospace, darkRetro.labelFontFamily)
        assertEquals(RetroChassisDark, darkRetro.panelFill)
        assertEquals(RetroChassisLight, lightRetro.panelFill)
    }

    @Test
    fun `every ui mode produces distinct surface and corner geometry`() {
        val glass = resolveHushModeChrome(UiStyleMode.LIQUID_GLASS, true, primary, darkSurface, outline)
        val m3e = resolveHushModeChrome(UiStyleMode.MATERIAL_EXPRESSIVE, true, primary, darkSurface, outline)
        val retro = resolveHushModeChrome(UiStyleMode.RETRO_HARDWARE, true, primary, darkSurface, outline)

        assertNotEquals(glass.panelShape, m3e.panelShape)
        assertNotEquals(m3e.panelShape, retro.panelShape)
        assertNotEquals(glass.panelFill, retro.panelFill)
        assertNotEquals(UiStyleMode.LIQUID_GLASS.artworkCornerDp(), UiStyleMode.MATERIAL_EXPRESSIVE.artworkCornerDp())
        assertNotEquals(UiStyleMode.MATERIAL_EXPRESSIVE.artworkCornerDp(), UiStyleMode.RETRO_HARDWARE.artworkCornerDp())
        assertNotEquals(UiStyleMode.LIQUID_GLASS.featureCardCornerDp(), UiStyleMode.RETRO_HARDWARE.featureCardCornerDp())
        assertFalse(UiStyleMode.LIQUID_GLASS.usesMachinedHardwareCorners())
        assertFalse(UiStyleMode.MATERIAL_EXPRESSIVE.usesMachinedHardwareCorners())
        assertTrue(UiStyleMode.RETRO_HARDWARE.usesMachinedHardwareCorners())
    }

    @Test
    fun `song artwork gradient preserves song hue and deepens vertically`() {
        val warmSongGradient = buildSongArtworkGradientColors(
            vibrant = Color(0xFFE0522D),
            dominant = Color(0xFF9E2A1C),
            ambient = Color(0xFF5A1612),
            isDarkBackdrop = true,
        )
        val coolSongGradient = buildSongArtworkGradientColors(
            vibrant = Color(0xFF28A4E0),
            dominant = Color(0xFF195E8E),
            ambient = Color(0xFF103454),
            isDarkBackdrop = true,
        )

        assertEquals(3, warmSongGradient.size)
        assertTrue(warmSongGradient[0].red > warmSongGradient[0].blue)
        assertTrue(coolSongGradient[0].blue > coolSongGradient[0].red)
        assertTrue(warmSongGradient[0].luminance() >= warmSongGradient[2].luminance())
        assertNotEquals(warmSongGradient, coolSongGradient)
    }

    @Test
    fun `contrast ink selects dark ink on bright surfaces and white on dark surfaces`() {
        assertEquals(Color(0xFF141418), contrastInkFor(Color(0xFFE5DEFF)))
        assertEquals(Color.White, contrastInkFor(Color(0xFF1A1B22)))
        assertEquals(Color.White, contrastInkFor(RetroLiveOrange))
    }
}
