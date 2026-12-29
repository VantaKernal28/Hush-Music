package com.music.bitchord.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Global dynamic palette seed extracted from the currently playing track's artwork.
 * Drives cross-faded MaterialKolor tonal generation and ambient shader backdrops
 * without breaking multiplatform separation.
 */
data class TrackThemeSeed(
    val artworkUrl: String?,
    val seedColor: Color,
    val accentColor: Color,
    val washColor: Color,
    val edgeColor: Color,
)

object DynamicThemeSeedStore {
    private val _currentSeed = MutableStateFlow<TrackThemeSeed?>(null)
    val currentSeed: StateFlow<TrackThemeSeed?> = _currentSeed.asStateFlow()

    fun updateTrackSeed(artworkUrl: String?, palette: ArtworkPalette) {
        val next = TrackThemeSeed(
            artworkUrl = artworkUrl,
            seedColor = palette.accent,
            accentColor = palette.accent,
            washColor = palette.wash,
            edgeColor = palette.background,
        )
        if (_currentSeed.value != next) {
            _currentSeed.value = next
        }
    }

    fun clear() {
        _currentSeed.value = null
    }
}

@Composable
fun rememberTrackAmbientSeed(): TrackThemeSeed? {
    val seed by DynamicThemeSeedStore.currentSeed.collectAsState()
    return seed
}
