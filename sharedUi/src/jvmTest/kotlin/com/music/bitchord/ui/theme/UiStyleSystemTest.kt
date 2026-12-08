package com.music.bitchord.ui.theme

import androidx.compose.ui.graphics.Color
import com.music.bitchord.data.model.HomeShelf
import com.music.bitchord.data.model.ShelfItem
import com.music.bitchord.data.model.ShelfLayout
import com.music.bitchord.ui.screens.HomeFeedCategory
import com.music.bitchord.ui.screens.availableCategories
import com.music.bitchord.ui.screens.filterByCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UiStyleSystemTest {
    @Test
    fun resolvePrecedenceSeparatesAllThreeModes() {
        assertEquals(UiStyleMode.LIQUID_GLASS, UiStyleMode.resolve(materialUiMode = false, retroMode = false))
        assertEquals(UiStyleMode.MATERIAL_EXPRESSIVE, UiStyleMode.resolve(materialUiMode = true, retroMode = false))
        assertEquals(UiStyleMode.RETRO_HARDWARE, UiStyleMode.resolve(materialUiMode = false, retroMode = true))
        assertEquals(UiStyleMode.RETRO_HARDWARE, UiStyleMode.resolve(materialUiMode = true, retroMode = true))
    }

    @Test
    fun modeFlagsAreMutuallyExclusive() {
        for (mode in UiStyleMode.entries) {
            val activeCount = listOf(mode.isGlass, mode.isMaterial, mode.isRetro).count { it }
            assertEquals("Expected exactly one active flag for $mode", 1, activeCount)
        }
    }

    @Test
    fun contrastInkFlipsOnLightVsDarkContainers() {
        assertEquals(Color(0xFF141418), contrastInkFor(Color(0xFFD8FF7A)))
        assertEquals(Color.White, contrastInkFor(Color(0xFF181A24)))
    }

    @Test
    fun homeFeedCategoriesOnlyIncludePresentContentAndFilterShelves() {
        val songItem = ShelfItem(title = "Track", subtitle = "Artist", browseId = null, videoId = "vid1", thumbnailUrl = null)
        val mixItem = ShelfItem(title = "Mix", subtitle = "Playlist", browseId = "VL123", videoId = null, thumbnailUrl = null)
        val songsShelf = HomeShelf(title = "Quick picks", items = listOf(songItem), layout = ShelfLayout.LIST)
        val mixesShelf = HomeShelf(title = "Mixed for you", items = listOf(mixItem), layout = ShelfLayout.CAROUSEL)

        val feed = listOf(songsShelf, mixesShelf)
        val categories = feed.availableCategories()

        assertTrue(HomeFeedCategory.ALL in categories)
        assertTrue(HomeFeedCategory.SONGS in categories)
        assertTrue(HomeFeedCategory.MIXES in categories)
        assertFalse(HomeFeedCategory.VIDEOS in categories)

        assertEquals(2, feed.filterByCategory(HomeFeedCategory.ALL).size)
        assertEquals(listOf(songsShelf), feed.filterByCategory(HomeFeedCategory.SONGS))
        assertEquals(listOf(mixesShelf), feed.filterByCategory(HomeFeedCategory.MIXES))
    }
}
