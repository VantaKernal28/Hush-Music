package com.music.bitchord.ui.components.expressive

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.tan

/**
 * Scalloped / Multi-Lobe Flower Shape for Material 3 Expressive.
 *
 * Mathematically defines an N-lobed floral contour with smooth cubic Bezier
 * tangents between inner and outer radii.
 */
class ScallopedFlowerShape(
    val lobes: Int = 12,
    val innerRadiusRatio: Float = 0.84f,
    val rotationDegrees: Float = 0f,
) : Shape {

    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density,
    ): Outline {
        val centerX = size.width / 2f
        val centerY = size.height / 2f
        val outerRadius = minOf(centerX, centerY)
        val innerRadius = outerRadius * innerRadiusRatio.coerceIn(0.45f, 0.96f)

        if (size.width <= 0f || size.height <= 0f || outerRadius < 1f || lobes < 3) {
            return Outline.Rectangle(
                Rect(0f, 0f, size.width.coerceAtLeast(0f), size.height.coerceAtLeast(0f)),
            )
        }

        // Exact C1-continuous radial cubic Beziers: every peak and valley has a purely
        // circumferential tangent proportional to the half-lobe arc handle so 4..16 lobes
        // form plush, symmetrical Material 3 Expressive petals without sharp cusps.
        val path = Path()
        val halfStep = (PI / lobes).toFloat()
        val rotRad = (rotationDegrees * (PI / 180.0)).toFloat()
        val baseKappa = (4f / 3f) * tan(halfStep / 2f)
        val peakHandle = outerRadius * baseKappa * 1.18f
        val valleyHandle = innerRadius * baseKappa * 0.82f

        for (k in 0 until lobes) {
            val peakAngle = (2 * k) * halfStep - (PI / 2.0).toFloat() + rotRad
            val valleyAngle = (2 * k + 1) * halfStep - (PI / 2.0).toFloat() + rotRad
            val nextPeakAngle = (2 * k + 2) * halfStep - (PI / 2.0).toFloat() + rotRad

            val pCos = cos(peakAngle)
            val pSin = sin(peakAngle)
            val vCos = cos(valleyAngle)
            val vSin = sin(valleyAngle)
            val nCos = cos(nextPeakAngle)
            val nSin = sin(nextPeakAngle)

            val px = centerX + outerRadius * pCos
            val py = centerY + outerRadius * pSin
            val vx = centerX + innerRadius * vCos
            val vy = centerY + innerRadius * vSin
            val nx = centerX + outerRadius * nCos
            val ny = centerY + outerRadius * nSin

            if (k == 0) path.moveTo(px, py)

            // Peak -> Valley (clockwise tangent = (-sin, cos))
            path.cubicTo(
                px - pSin * peakHandle,
                py + pCos * peakHandle,
                vx + vSin * valleyHandle,
                vy - vCos * valleyHandle,
                vx,
                vy,
            )
            // Valley -> Next Peak
            path.cubicTo(
                vx - vSin * valleyHandle,
                vy + vCos * valleyHandle,
                nx + nSin * peakHandle,
                ny - nCos * peakHandle,
                nx,
                ny,
            )
        }

        path.close()
        return Outline.Generic(path)
    }
}

/**
 * Material 3 Expressive Squircle shape with continuous Lamé superellipse corners.
 */
class SquircleShape(val cornerRadius: Dp = 26.dp) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density,
    ): Outline {
        val w = size.width
        val h = size.height
        if (w < 2f || h < 2f) {
            return Outline.Rectangle(Rect(0f, 0f, w.coerceAtLeast(0f), h.coerceAtLeast(0f)))
        }

        val maxRadius = (minOf(w, h) / 2f).coerceAtLeast(1f)
        val r = with(density) { cornerRadius.toPx() }.coerceIn(1f, maxRadius)
        // Superellipse exponent n = 4.4 yields continuous optical curvature (no flat-to-arc seam).
        val exp = 2.0 / 4.4
        val stepsPerCorner = 8
        val path = Path()

        fun cornerPoint(cx: Float, cy: Float, angleRad: Double): Offset {
            val ca = cos(angleRad)
            val sa = sin(angleRad)
            val sx = if (ca >= 0) 1.0 else -1.0
            val sy = if (sa >= 0) 1.0 else -1.0
            return Offset(
                x = cx + (r * sx * kotlin.math.abs(ca).pow(exp)).toFloat(),
                y = cy + (r * sy * kotlin.math.abs(sa).pow(exp)).toFloat(),
            )
        }

        // Top-left (-PI .. -PI/2), Top-right (-PI/2 .. 0), Bottom-right (0 .. PI/2), Bottom-left (PI/2 .. PI)
        val corners = listOf(
            Triple(r, r, -PI to -PI / 2.0),
            Triple(w - r, r, -PI / 2.0 to 0.0),
            Triple(w - r, h - r, 0.0 to PI / 2.0),
            Triple(r, h - r, PI / 2.0 to PI),
        )
        var started = false
        for ((cx, cy, range) in corners) {
            for (i in 0..stepsPerCorner) {
                val t = i.toDouble() / stepsPerCorner
                val pt = cornerPoint(cx, cy, range.first + (range.second - range.first) * t)
                if (!started) {
                    path.moveTo(pt.x, pt.y)
                    started = true
                } else {
                    path.lineTo(pt.x, pt.y)
                }
            }
        }
        path.close()
        return Outline.Generic(path)
    }
}

/**
 * Flagship Material 3 Expressive Scalloped Floating Action Button.
 *
 * Uses the scalloped floral shape with a warm dynamic tonal gradient, subtle
 * rotating ambient glow, and tactile squish physics.
 */
@Composable
fun ScallopedFab(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector = Icons.Rounded.PlayArrow,
    contentDescription: String? = null,
    size: Dp = 68.dp,
    iconSize: Dp? = null,
    containerColor: Color = Color(0xFFFA586A),
    contentColor: Color = Color.White,
    ambientRotation: Boolean = true,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val shape = remember { ScallopedFlowerShape(lobes = 12, innerRadiusRatio = 0.85f) }

    val rotation = if (ambientRotation) {
        val infiniteTransition = rememberInfiniteTransition(label = "scallopedRotation")
        val animatedRotation by infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 24000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "fabSpin",
        )
        animatedRotation
    } else {
        0f
    }

    Box(
        modifier = modifier
            .size(size)
            .expressiveSquish(interactionSource, pressScale = 0.90f)
            .expressiveClickable(interactionSource = interactionSource, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        // Scalloped multi-lobe background with rotating gradient
        Box(
            modifier = Modifier
                .matchParentSize()
                .graphicsLayer { rotationZ = rotation }
                .clip(shape)
                .background(
                    Brush.radialGradient(
                        listOf(
                            containerColor,
                            containerColor.copy(alpha = 0.88f),
                            containerColor.copy(alpha = 0.75f),
                        ),
                    ),
                )
                .border(1.5.dp, Color.White.copy(alpha = 0.25f), shape),
        )

        // Center Icon
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = contentColor,
            modifier = Modifier.size(iconSize ?: (size * 0.44f)),
        )
    }
}
