package com.music.bitchord.ui.screens

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.music.bitchord.data.model.HomeShelf
import com.music.bitchord.data.model.ShelfItem
import com.music.bitchord.ui.theme.ArtworkPalette
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ArtistDetailSectionTest {
    private fun item(title: String, subtitle: String, browseId: String?) = ShelfItem(
        title = title,
        subtitle = subtitle,
        browseId = browseId,
        videoId = null,
        thumbnailUrl = null,
    )

    @Test
    fun topReleaseRecognizesMpreAndOlakAndPicksLatestYear() {
        val older = item("Old Album", "Album • 2021", "MPREb_old")
        val newer = item("Latest Single", "Single • 2025", "MPREb_new")
        val olakOnly = item("Fallback LP", "Album • 2024", "OLAK5uy_fallback")
        val playlist = item("This Is Artist", "Playlist", "VLPL_123")

        val resolved = listOf(
            HomeShelf(title = "Albums", items = listOf(older, newer)),
            HomeShelf(title = "Featured", items = listOf(playlist)),
        ).topRelease()
        assertEquals(newer, resolved)

        val resolvedOlak = listOf(
            HomeShelf(title = "Releases", items = listOf(olakOnly)),
        ).topRelease()
        assertEquals(olakOnly, resolvedOlak)

        val noRelease = listOf(
            HomeShelf(title = "Playlists", items = listOf(playlist)),
        ).topRelease()
        assertNull(noRelease)
    }

    @Test
    fun topReleasePreservesEarlierShelfOrderOnYearTie() {
        val firstAlbum = item("First 2024", "Album • 2024", "MPREb_first")
        val secondAlbum = item("Second 2024", "Album • 2024", "MPREb_second")
        val shelves = listOf(HomeShelf(title = "Albums", items = listOf(firstAlbum, secondAlbum)))
        assertEquals(firstAlbum, shelves.topRelease())
    }

    @Test
    fun filterByQueryFiltersShelvesCaseInsensitivelyAndDropsEmptyShelves() {
        val albums = HomeShelf(
            title = "Albums",
            items = listOf(
                item("After Hours", "Album • 2020", "MPRE_1"),
                item("Starboy", "Album • 2016", "MPRE_2"),
            ),
        )
        val videos = HomeShelf(
            title = "Videos",
            items = listOf(
                item("Blinding Lights", "Video", "VL_1"),
            ),
        )
        val filtered = listOf(albums, videos).filterByQuery("after")
        assertEquals(1, filtered.size)
        assertEquals("Albums", filtered.first().title)
        assertEquals(listOf("After Hours"), filtered.first().items.map { it.title })
    }

    @Test
    fun artistVeilColorsAdaptToDarkVsLightWashes() {
        val darkWashPalette = ArtworkPalette(
            background = Color(0xFF101218),
            wash = Color(0xFF141820),
            elevated = Color(0xFF1F2430),
            accent = Color(0xFF7FA8FF),
            onBackground = Color.White,
            onBackgroundVariant = Color.White.copy(alpha = 0.72f),
            divider = Color.White.copy(alpha = 0.14f),
        )
        val lightWashPalette = ArtworkPalette(
            background = Color(0xFFF6F2EC),
            wash = Color(0xFFEDE6DA),
            elevated = Color(0xFFE0D7C8),
            accent = Color(0xFF3355AA),
            onBackground = Color(0xFF141418),
            onBackgroundVariant = Color(0xFF44444C),
            divider = Color.Black.copy(alpha = 0.12f),
        )

        val darkVeil = artistVeilColors(darkWashPalette)
        val lightVeil = artistVeilColors(lightWashPalette)

        assertTrue(darkVeil.ink.luminance() > 0.5f)
        assertTrue(lightVeil.ink.luminance() < 0.2f)
        assertTrue(darkVeil.fill.luminance() > 0.5f)
        assertTrue(lightVeil.fill.luminance() < 0.2f)
    }

    @Test
    fun safeLogoAspectHandlesNanZeroInfiniteAndClampsRange() {
        assertEquals(1f, safeLogoAspect(null), 0.001f)
        assertEquals(1f, safeLogoAspect(Float.NaN), 0.001f)
        assertEquals(1f, safeLogoAspect(Float.POSITIVE_INFINITY), 0.001f)
        assertEquals(1f, safeLogoAspect(0f), 0.001f)
        assertEquals(1f, safeLogoAspect(-2.5f), 0.001f)
        assertEquals(0.4f, safeLogoAspect(0.1f), 0.001f)
        assertEquals(6f, safeLogoAspect(12f), 0.001f)
        assertEquals(2.4f, safeLogoAspect(2.4f), 0.001f)
    }
}
