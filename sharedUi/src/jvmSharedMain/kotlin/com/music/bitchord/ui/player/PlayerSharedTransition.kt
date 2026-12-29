package com.music.bitchord.ui.player

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Rect

@OptIn(ExperimentalSharedTransitionApi::class)
val LocalHushSharedTransitionScope = compositionLocalOf<SharedTransitionScope?> { null }

val LocalHushAnimatedVisibilityScope = compositionLocalOf<AnimatedVisibilityScope?> { null }

object PlayerSharedKeys {
    const val CONTAINER = "hush_player_container"
    const val ARTWORK = "hush_player_artwork"
    const val TITLE = "hush_player_title"
    const val SUBTITLE = "hush_player_subtitle"
    const val PLAY_BUTTON = "hush_player_play"
}

private val PlayerBoundsSpring = spring<Rect>(
    dampingRatio = Spring.DampingRatioLowBouncy,
    stiffness = Spring.StiffnessMediumLow,
)

@OptIn(ExperimentalSharedTransitionApi::class)
fun Modifier.hushSharedBounds(key: Any): Modifier = composed {
    val sharedScope = LocalHushSharedTransitionScope.current
    val visibilityScope = LocalHushAnimatedVisibilityScope.current
    if (sharedScope != null && visibilityScope != null) {
        with(sharedScope) {
            this@hushSharedBounds.sharedBounds(
                sharedContentState = rememberSharedContentState(key = key),
                animatedVisibilityScope = visibilityScope,
                boundsTransform = { _, _ -> PlayerBoundsSpring },
            )
        }
    } else {
        this
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
fun Modifier.hushSharedElement(key: Any): Modifier = composed {
    val sharedScope = LocalHushSharedTransitionScope.current
    val visibilityScope = LocalHushAnimatedVisibilityScope.current
    if (sharedScope != null && visibilityScope != null) {
        with(sharedScope) {
            this@hushSharedElement.sharedElement(
                sharedContentState = rememberSharedContentState(key = key),
                animatedVisibilityScope = visibilityScope,
                boundsTransform = { _, _ -> PlayerBoundsSpring },
            )
        }
    } else {
        this
    }
}
