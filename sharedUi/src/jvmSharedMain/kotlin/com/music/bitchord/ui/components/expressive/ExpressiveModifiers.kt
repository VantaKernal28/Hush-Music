package com.music.bitchord.ui.components.expressive

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.music.bitchord.ui.player.PlayerSettings

/**
 * Reusable Material 3 Expressive tactile click modifier.
 *
 * Tracks press states to:
 * 1. Scale down interactive elements on press (`0.93f`) with snappy spring damping.
 * 2. Recoil with a bouncy overshoot (`1.03f -> 1.0f`) on release.
 * 3. Dynamically morph corner radius on press (e.g., `26.dp -> 14.dp`).
 * 4. Trigger subtle tactile haptic feedback.
 * 5. Support optional [onLongClick] so cards never drop context menus.
 * 6. Honor [PlayerSettings.reduceAnimation].
 */
@OptIn(ExperimentalFoundationApi::class)
fun Modifier.expressiveClickable(
    enabled: Boolean = true,
    pressScale: Float = 0.92f,
    overshootScale: Float = 1.05f,
    unpressedCorner: Dp? = null,
    pressedCorner: Dp? = null,
    interactionSource: MutableInteractionSource? = null,
    onLongClick: (() -> Unit)? = null,
    onClick: () -> Unit,
): Modifier = composed {
    val haptic = LocalHapticFeedback.current
    val reduceAnimation by PlayerSettings.reduceAnimation.collectAsStateWithLifecycle()
    val actualInteraction = interactionSource ?: remember { MutableInteractionSource() }
    val isPressed by actualInteraction.collectIsPressedAsState()

    val scaleAnim = remember { Animatable(1f) }

    LaunchedEffect(isPressed, reduceAnimation) {
        if (reduceAnimation) {
            scaleAnim.snapTo(1f)
            return@LaunchedEffect
        }
        if (isPressed) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            scaleAnim.animateTo(
                targetValue = pressScale,
                animationSpec = ExpressiveMotion.TactilePressSpring,
            )
        } else if (scaleAnim.value < 0.99f) {
            scaleAnim.animateTo(
                targetValue = overshootScale,
                animationSpec = ExpressiveMotion.BouncyOvershootSpring,
            )
            scaleAnim.animateTo(
                targetValue = 1f,
                animationSpec = ExpressiveMotion.SpatialSpring,
            )
        } else {
            scaleAnim.snapTo(1f)
        }
    }

    var modifier = this.graphicsLayer {
        scaleX = scaleAnim.value
        scaleY = scaleAnim.value
    }

    if (unpressedCorner != null && pressedCorner != null) {
        val cornerRadius by animateDpAsState(
            targetValue = if (isPressed && !reduceAnimation) pressedCorner else unpressedCorner,
            animationSpec = ExpressiveMotion.CornerMorphSpring,
            label = "expressiveCornerMorph",
        )
        modifier = modifier.clip(RoundedCornerShape(cornerRadius))
    }

    modifier.combinedClickable(
        interactionSource = actualInteraction,
        indication = null,
        enabled = enabled,
        onLongClick = onLongClick?.let { longPress ->
            {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                longPress()
            }
        },
        onClick = onClick,
    )
}

/**
 * Lightweight tactile squish + 1.05x spring overshoot + haptic feedback for playback buttons,
 * source switcher pills, and nav tabs.
 */
fun Modifier.expressiveSquish(
    isPressed: Boolean,
    pressScale: Float = 0.92f,
    overshootScale: Float = 1.05f,
): Modifier = composed {
    val haptic = LocalHapticFeedback.current
    val reduceAnimation by PlayerSettings.reduceAnimation.collectAsStateWithLifecycle()
    val scaleAnim = remember { Animatable(1f) }
    LaunchedEffect(isPressed, reduceAnimation) {
        if (reduceAnimation) {
            scaleAnim.snapTo(1f)
            return@LaunchedEffect
        }
        if (isPressed) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            scaleAnim.animateTo(
                targetValue = pressScale,
                animationSpec = ExpressiveMotion.TactilePressSpring,
            )
        } else if (scaleAnim.value < 0.99f) {
            scaleAnim.animateTo(
                targetValue = overshootScale,
                animationSpec = ExpressiveMotion.BouncyOvershootSpring,
            )
            scaleAnim.animateTo(
                targetValue = 1f,
                animationSpec = ExpressiveMotion.SpatialSpring,
            )
        } else {
            scaleAnim.snapTo(1f)
        }
    }
    this.graphicsLayer {
        scaleX = scaleAnim.value
        scaleY = scaleAnim.value
    }
}

fun Modifier.expressiveSquish(
    interactionSource: MutableInteractionSource,
    pressScale: Float = 0.92f,
    overshootScale: Float = 1.05f,
): Modifier = composed {
    val isPressed by interactionSource.collectIsPressedAsState()
    expressiveSquish(isPressed = isPressed, pressScale = pressScale, overshootScale = overshootScale)
}

/**
 * Legacy helper kept source-compatible; pass a shared [interactionSource] or prefer [expressiveClickable]
 * so the press state is observed by the clickable target.
 */
fun Modifier.m3eSquish(
    pressScale: Float = 0.92f,
    interactionSource: MutableInteractionSource? = null,
): Modifier = composed {
    val actualInteraction = interactionSource ?: remember { MutableInteractionSource() }
    val isPressed by actualInteraction.collectIsPressedAsState()
    expressiveSquish(isPressed = isPressed, pressScale = pressScale)
}

/**
 * Material 3 Expressive generous container modifier with bold tactile corners and subtle elevation tint.
 */
fun Modifier.expressiveTonalCard(
    cornerRadius: Dp = 24.dp,
    containerColor: Color = Color.White.copy(alpha = 0.07f),
    borderColor: Color = Color.White.copy(alpha = 0.12f),
): Modifier = this
    .clip(RoundedCornerShape(cornerRadius))
    .background(containerColor)
    .border(1.dp, borderColor, RoundedCornerShape(cornerRadius))

/**
 * Staggered spring list-item entrance animation for Library rows, shelves, and search hits.
 */
fun Modifier.staggeredEntrance(index: Int): Modifier = composed {
    val reduceAnimation by PlayerSettings.reduceAnimation.collectAsStateWithLifecycle()
    val alphaAnim = remember { Animatable(if (reduceAnimation) 1f else 0f) }
    val slideAnim = remember { Animatable(if (reduceAnimation) 0f else 20f) }

    LaunchedEffect(index, reduceAnimation) {
        if (reduceAnimation) {
            alphaAnim.snapTo(1f)
            slideAnim.snapTo(0f)
            return@LaunchedEffect
        }
        if (alphaAnim.value >= 0.99f) return@LaunchedEffect
        kotlinx.coroutines.delay((index.coerceIn(0, 8) * 22).toLong())
        alphaAnim.animateTo(1f, ExpressiveMotion.DefaultEffectsFloat)
    }
    LaunchedEffect(index, reduceAnimation) {
        if (reduceAnimation || slideAnim.value <= 0.5f) return@LaunchedEffect
        kotlinx.coroutines.delay((index.coerceIn(0, 8) * 22).toLong())
        slideAnim.animateTo(
            0f,
            spring(
                dampingRatio = Spring.DampingRatioLowBouncy,
                stiffness = Spring.StiffnessMediumLow,
            ),
        )
    }

    this.graphicsLayer {
        alpha = alphaAnim.value
        translationY = slideAnim.value
    }
}
