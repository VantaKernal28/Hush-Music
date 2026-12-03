package com.music.bitchord.ui.components.expressive

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset

/**
 * Material 3 Expressive (M3E) Motion and Physics System.
 *
 * Implements Google's official Material 3 Expressive `MotionScheme.expressive()` specs:
 * - Spatial springs (`fast`, `default`, `slow`): interruptible springs with controlled overshoot
 *   for position, size, bounds, and shape morphing.
 * - Effects springs (`fast`, `default`, `slow`): critically-damped (`dampingRatio = 1.0f`, zero overshoot)
 *   for color, opacity, and elevation transitions.
 */
object ExpressiveMotion {

    /** M3E standard expressive easing curves */
    val EmphasizedEasing = CubicBezierEasing(0.2f, 0.0f, 0.0f, 1.0f)
    val EmphasizedDecelerateEasing = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1.0f)
    val EmphasizedAccelerateEasing = CubicBezierEasing(0.3f, 0.0f, 0.8f, 0.15f)

    // ---- Official M3 Expressive Spatial Springs (position, size, shape morphing) ----
    fun <T> fastSpatial(): FiniteAnimationSpec<T> = spring(dampingRatio = 0.6f, stiffness = 800f)
    fun <T> defaultSpatial(): FiniteAnimationSpec<T> = spring(dampingRatio = 0.8f, stiffness = 380f)
    fun <T> slowSpatial(): FiniteAnimationSpec<T> = spring(dampingRatio = 0.8f, stiffness = 200f)

    // ---- Official M3 Expressive Effects Springs (zero overshoot: color, alpha, elevation) ----
    fun <T> fastEffects(): FiniteAnimationSpec<T> = spring(dampingRatio = 1.0f, stiffness = 3800f)
    fun <T> defaultEffects(): FiniteAnimationSpec<T> = spring(dampingRatio = 1.0f, stiffness = 1600f)
    fun <T> slowEffects(): FiniteAnimationSpec<T> = spring(dampingRatio = 1.0f, stiffness = 800f)

    // Pre-allocated specs to avoid per-recomposition SpringSpec allocations
    val FastSpatialFloat: SpringSpec<Float> = spring(dampingRatio = 0.6f, stiffness = 800f)
    val DefaultSpatialFloat: SpringSpec<Float> = spring(dampingRatio = 0.8f, stiffness = 380f)
    val SlowSpatialFloat: SpringSpec<Float> = spring(dampingRatio = 0.8f, stiffness = 200f)

    val FastSpatialDp: SpringSpec<Dp> = spring(dampingRatio = 0.6f, stiffness = 800f)
    val DefaultSpatialDp: SpringSpec<Dp> = spring(dampingRatio = 0.8f, stiffness = 380f)
    val SlowSpatialDp: SpringSpec<Dp> = spring(dampingRatio = 0.8f, stiffness = 200f)

    val FastEffectsFloat: SpringSpec<Float> = spring(dampingRatio = 1.0f, stiffness = 3800f)
    val DefaultEffectsFloat: SpringSpec<Float> = spring(dampingRatio = 1.0f, stiffness = 1600f)
    val SlowEffectsFloat: SpringSpec<Float> = spring(dampingRatio = 1.0f, stiffness = 800f)

    val FastEffectsColor: SpringSpec<Color> = spring(dampingRatio = 1.0f, stiffness = 3800f)
    val DefaultEffectsColor: SpringSpec<Color> = spring(dampingRatio = 1.0f, stiffness = 1600f)

    /** Spatial & Shape Transitions: bouncy spring for layout morphing and expanded dialogs */
    val SpatialSpring: SpringSpec<Float> = spring(
        dampingRatio = 0.6f,
        stiffness = 800f,
    )

    val SpatialDpSpring: SpringSpec<Dp> = spring(
        dampingRatio = 0.8f,
        stiffness = 380f,
    )

    val SpatialOffsetSpring: SpringSpec<IntOffset> = spring(
        dampingRatio = 0.8f,
        stiffness = 380f,
    )

    /** Tactile Press & Micro-Bounces: snappy tactile spring for button down states */
    val TactilePressSpring: SpringSpec<Float> = spring(
        dampingRatio = Spring.DampingRatioLowBouncy,
        stiffness = Spring.StiffnessMedium,
    )

    val TactilePressDpSpring: SpringSpec<Dp> = spring(
        dampingRatio = Spring.DampingRatioLowBouncy,
        stiffness = Spring.StiffnessMedium,
    )

    /** Overshoot Spring: used on click release for tactile overshoot bounce (1.03 -> 1.0) */
    val BouncyOvershootSpring: SpringSpec<Float> = spring(
        dampingRatio = 0.55f,
        stiffness = 650f,
    )

    /** Corner Morphing Spring: smooth bouncy transition for corner radius changes */
    val CornerMorphSpring: SpringSpec<Dp> = spring(
        dampingRatio = Spring.DampingRatioMediumBouncy,
        stiffness = 500f,
    )

    /** Seekbar Wave flattening and expanding spring */
    val WavyAmplitudeSpring: SpringSpec<Float> = spring(
        dampingRatio = 0.78f,
        stiffness = 380f,
    )

    val WavyAmplitudeDpSpring: SpringSpec<Dp> = spring(
        dampingRatio = 0.78f,
        stiffness = 380f,
    )

    /** Fast spring for color transitions */
    val FastTween = tween<Float>(durationMillis = 240, easing = EmphasizedDecelerateEasing)
}
