package com.music.bitchord.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LiquidGlassConfigTest {
    @Test
    fun surfaceFillAlphaStaysTranslucentEvenAtMaxTransparencySetting() {
        val minOpacity = LiquidGlassConfig(transparency = 0f).surfaceFillAlpha()
        val maxOpacity = LiquidGlassConfig(transparency = 1f).surfaceFillAlpha()
        assertEquals(0.10f, minOpacity, 0.001f)
        assertEquals(0.64f, maxOpacity, 0.001f)
        assertTrue(maxOpacity < 0.75f)
    }

    @Test
    fun blurRadiusHonorsReduceDynamicBlurAndPerformanceMode() {
        val disabled = LiquidGlassConfig(reduceDynamicBlur = true, blurPercentage = 1f)
        val perf = LiquidGlassConfig(glassPerformance = true, blurPercentage = 0.05f)
        val full = LiquidGlassConfig(blurPercentage = 1f)

        assertEquals(0f, disabled.blurRadiusDp(), 0.001f)
        assertEquals(4f, perf.blurRadiusDp(), 0.001f)
        assertEquals(30f, full.blurRadiusDp(), 0.001f)
    }

    @Test
    fun lensRefractionCollapsesCleanlyWhenRefractionZeroOrPerformanceEnabled() {
        val zeroRefraction = LiquidGlassConfig(refraction = 0.01f, lensRefractionAmount = 1f, lensRefractionHeight = 1f)
        val perfMode = LiquidGlassConfig(glassPerformance = true, refraction = 1f, lensRefractionAmount = 1f, lensRefractionHeight = 1f)
        val active = LiquidGlassConfig(refraction = 0.5f, lensRefractionAmount = 0.8f, lensRefractionHeight = 0.6f)

        assertEquals(0f, zeroRefraction.effectiveLensAmountDp(), 0.001f)
        assertEquals(0f, zeroRefraction.effectiveLensHeightDp(), 0.001f)
        assertEquals(0f, perfMode.effectiveLensAmountDp(), 0.001f)
        assertEquals(0f, perfMode.effectiveLensHeightDp(), 0.001f)
        assertTrue(active.effectiveLensAmountDp() > 0f)
        assertTrue(active.effectiveLensHeightDp() > 0f)
    }
}
