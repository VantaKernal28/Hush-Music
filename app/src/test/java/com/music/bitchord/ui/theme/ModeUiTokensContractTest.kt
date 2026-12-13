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

        assertEquals(RoundedCornerShape(14.dp), glass.cardOuterShape)
        assertTrue(m3e.cardOuterShape is SquircleShape)
        assertEquals(24.dp, (m3e.cardOuterShape as SquircleShape).cornerRadius)

        assertEquals(RoundedCornerShape(12.dp), glass.cardInnerShape)
        assertEquals(RoundedCornerShape(18.dp), m3e.cardInnerShape)

        assertNotEquals(glass.cardOuterShape, m3e.cardOuterShape)
    }

    @Test
    fun `liquid glass adapts cleanly to dark and light surface modes`() {
        val darkGlass = resolveHushModeTokens(
            mode = UiStyleMode.LIQUID_GLASS,
            isDark = true,
            surfaceContainerHigh = materialSurfaceDark,
            outlineVariant = outline,
        )
        val lightGlass = resolveHushModeTokens(
            mode = UiStyleMode.LIQUID_GLASS,
            isDark = false,
            surfaceContainerHigh = materialSurfaceLight,
            outlineVariant = outline,
        )

        assertEquals(Color.White, darkGlass.containerColor.copy(alpha = 1f))
        assertEquals(Color.Black, lightGlass.containerColor.copy(alpha = 1f))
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
    fun `liquid glass keeps border stroke hairline thin compared to material card`() {
        val glass = resolveHushModeTokens(
            mode = UiStyleMode.LIQUID_GLASS,
            isDark = false,
            surfaceContainerHigh = materialSurfaceLight,
            outlineVariant = outline,
        )
        val m3e = resolveHushModeTokens(
            mode = UiStyleMode.MATERIAL_EXPRESSIVE,
            isDark = false,
            surfaceContainerHigh = materialSurfaceLight,
            outlineVariant = outline,
        )

        assertTrue(glass.borderWidth < m3e.borderWidth)
        assertEquals(0.75.dp, glass.borderWidth)
        assertEquals(1.dp, m3e.borderWidth)
    }

    @Test
    fun `mode boolean flags remain mutually exclusive across enum values`() {
        UiStyleMode.entries.forEach { mode ->
            val activeCount = listOf(mode.isGlass, mode.isMaterial).count { it }
            assertEquals("Expected exactly one flag active for $mode", 1, activeCount)
        }
        assertTrue(UiStyleMode.LIQUID_GLASS.isGlass)
        assertFalse(UiStyleMode.LIQUID_GLASS.isMaterial)
        assertTrue(UiStyleMode.MATERIAL_EXPRESSIVE.isMaterial)
        assertFalse(UiStyleMode.MATERIAL_EXPRESSIVE.isGlass)
    }
}
