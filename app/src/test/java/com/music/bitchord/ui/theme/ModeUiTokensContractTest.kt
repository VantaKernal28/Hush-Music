package com.music.bitchord.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import com.music.bitchord.ui.components.expressive.SquircleShape
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ModeUiTokensContractTest {

    private val materialSurfaceDark = Color(0xFF1E1B24)
    private val materialSurfaceLight = Color(0xFFF3EEFA)
    private val outline = Color(0xFF7D7888)

    @Test
    fun `resolveHushModeTokens differentiates card radii strictly across modes`() {
        val glass = resolveHushModeTokens(
            mode = UiStyleMode.LIQUID_GLASS,
            isDark = true,
            surfaceContainerHigh = materialSurfaceDark,
            outlineVariant = outline,
        )
        val m3e = resolveHushModeTokens(
            mode = UiStyleMode.MATERIAL_EXPRESSIVE,
            isDark = true,
            surfaceContainerHigh = materialSurfaceDark,
            outlineVariant = outline,
        )
        val retro = resolveHushModeTokens(
            mode = UiStyleMode.RETRO_HARDWARE,
            isDark = true,
            surfaceContainerHigh = materialSurfaceDark,
            outlineVariant = outline,
        )

        assertEquals(RoundedCornerShape(14.dp), glass.cardOuterShape)
        assertTrue(m3e.cardOuterShape is SquircleShape)
        assertEquals(24.dp, (m3e.cardOuterShape as SquircleShape).cornerRadius)
        assertEquals(RoundedCornerShape(12.dp), retro.cardOuterShape)

        assertEquals(RoundedCornerShape(12.dp), glass.cardInnerShape)
        assertEquals(RoundedCornerShape(18.dp), m3e.cardInnerShape)
        assertEquals(RoundedCornerShape(7.dp), retro.cardInnerShape)

        assertNotEquals(glass.cardOuterShape, m3e.cardOuterShape)
        assertNotEquals(m3e.cardOuterShape, retro.cardOuterShape)
        assertNotEquals(glass.cardOuterShape, retro.cardOuterShape)
    }

    @Test
    fun `retro hardware palette respects dark and light surface contrast`() {
        val darkRetro = resolveHushModeTokens(
            mode = UiStyleMode.RETRO_HARDWARE,
            isDark = true,
            surfaceContainerHigh = materialSurfaceDark,
            outlineVariant = outline,
            surfaceContainer = Color(0xFF141519),
        )
        val lightRetro = resolveHushModeTokens(
            mode = UiStyleMode.RETRO_HARDWARE,
            isDark = false,
            surfaceContainerHigh = materialSurfaceLight,
            outlineVariant = outline,
            surfaceContainer = Color(0xFFECEAE3),
        )

        assertTrue(darkRetro.containerColor.luminance() < 0.1f)
        assertTrue(lightRetro.containerColor.luminance() > 0.6f)
        assertEquals(Color.White, contrastInkFor(darkRetro.containerColor))
        assertEquals(Color(0xFF141418), contrastInkFor(lightRetro.containerColor))
    }

    @Test
    fun `material mode adopts host dynamic surface container color verbatim`() {
        val customContainer = Color(0xFF282038)
        val m3e = resolveHushModeTokens(
            mode = UiStyleMode.MATERIAL_EXPRESSIVE,
            isDark = true,
            surfaceContainerHigh = customContainer,
            outlineVariant = outline,
        )

        assertEquals(customContainer, m3e.containerColor)
        assertEquals(1.dp, m3e.borderWidth)
    }

    @Test
    fun `liquid glass keeps border stroke hairline thin compared to retro bevel`() {
        val glass = resolveHushModeTokens(
            mode = UiStyleMode.LIQUID_GLASS,
            isDark = false,
            surfaceContainerHigh = materialSurfaceLight,
            outlineVariant = outline,
        )
        val retro = resolveHushModeTokens(
            mode = UiStyleMode.RETRO_HARDWARE,
            isDark = false,
            surfaceContainerHigh = materialSurfaceLight,
            outlineVariant = outline,
        )

        assertTrue(glass.borderWidth < retro.borderWidth)
        assertEquals(0.75.dp, glass.borderWidth)
        assertEquals(1.dp, retro.borderWidth)
    }

    @Test
    fun `mode boolean flags remain mutually exclusive across enum values`() {
        UiStyleMode.entries.forEach { mode ->
            val activeCount = listOf(mode.isGlass, mode.isMaterial, mode.isRetro).count { it }
            assertEquals("Expected exactly one flag active for $mode", 1, activeCount)
        }
        assertTrue(UiStyleMode.LIQUID_GLASS.isGlass)
        assertFalse(UiStyleMode.LIQUID_GLASS.isRetro)
        assertTrue(UiStyleMode.RETRO_HARDWARE.isRetro)
        assertFalse(UiStyleMode.RETRO_HARDWARE.isMaterial)
    }
}
