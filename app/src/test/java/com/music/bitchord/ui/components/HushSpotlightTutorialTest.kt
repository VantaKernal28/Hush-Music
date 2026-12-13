package com.music.bitchord.ui.components

import androidx.compose.ui.geometry.Rect
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class HushSpotlightTutorialTest {
    @Test
    fun updateIgnoresZeroOrEmptyBounds() {
        val registry = SpotlightAnchorRegistry()
        registry.update(SpotlightAnchorIds.PLAYLIST_MAKER, Rect(0f, 0f, 0f, 40f))
        registry.update(SpotlightAnchorIds.TOP_ACCOUNT, Rect(10f, 10f, 10f, 10f))

        assertNull(registry.resolve(listOf(SpotlightAnchorIds.PLAYLIST_MAKER)))
        assertNull(registry.resolve(listOf(SpotlightAnchorIds.TOP_ACCOUNT)))
    }

    @Test
    fun resolveUsesPriorityFallbackOrder() {
        val registry = SpotlightAnchorRegistry()
        val bottomRect = Rect(0f, 800f, 400f, 900f)
        val miniRect = Rect(16f, 720f, 384f, 780f)

        registry.update(SpotlightAnchorIds.BOTTOM_BAR, bottomRect)
        assertEquals(
            bottomRect,
            registry.resolve(listOf(SpotlightAnchorIds.MINI_PLAYER, SpotlightAnchorIds.BOTTOM_BAR)),
        )

        registry.update(SpotlightAnchorIds.MINI_PLAYER, miniRect)
        assertEquals(
            miniRect,
            registry.resolve(listOf(SpotlightAnchorIds.MINI_PLAYER, SpotlightAnchorIds.BOTTOM_BAR)),
        )
    }
}
