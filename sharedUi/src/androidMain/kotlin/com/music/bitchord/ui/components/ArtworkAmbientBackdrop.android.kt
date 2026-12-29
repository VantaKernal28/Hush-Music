package com.music.bitchord.ui.components

import android.graphics.RuntimeShader
import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import kotlin.math.cos
import kotlin.math.sin

private val AmbientColorSpring = spring<Color>(
    dampingRatio = Spring.DampingRatioNoBouncy,
    stiffness = Spring.StiffnessLow,
)

private const val AMBIENT_SILK_AGSL = """
uniform float2 resolution;
uniform float time;
layout(color) uniform half4 colorPrimary;
layout(color) uniform half4 colorSecondary;
layout(color) uniform half4 colorWash;
uniform float isDark;

float hash21(float2 p) {
    p = fract(p * float2(123.34, 456.21));
    p += dot(p, p + 45.32);
    return fract(p.x * p.y);
}

half4 main(float2 fragCoord) {
    float2 uv = fragCoord / max(resolution, float2(1.0));
    float2 centered = uv - 0.5;
    float drift = time * 0.22;

    float2 focalA = float2(0.28 + 0.16 * sin(drift * 1.1), 0.26 + 0.14 * cos(drift * 0.8));
    float2 focalB = float2(0.74 + 0.15 * cos(drift * 0.9), 0.72 + 0.16 * sin(drift * 1.2));
    float2 focalC = float2(0.52 + 0.22 * sin(drift * 0.6 + 1.4), 0.48 + 0.18 * cos(drift * 0.7));

    float wA = exp(-dot(uv - focalA, uv - focalA) * 3.1);
    float wB = exp(-dot(uv - focalB, uv - focalB) * 2.6);
    float wC = exp(-dot(uv - focalC, uv - focalC) * 1.9);

    half4 mixA = mix(colorWash, colorPrimary, clamp(half(wA * 0.72 + wC * 0.25), 0.0h, 0.88h));
    half4 blended = mix(mixA, colorSecondary, clamp(half(wB * 0.58), 0.0h, 0.68h));

    // Gentle edge vignette preserves typography legibility at screen edges
    float edgeVignette = smoothstep(0.95, 0.18, length(centered));
    half darkFactor = half(mix(0.86, 1.04, edgeVignette));
    half3 col = mix(colorWash.rgb, blended.rgb * darkFactor, half(isDark > 0.5 ? 0.88 : 0.72));

    // Subtle dithering prevents gradient banding in low-key OLED dark surfaces
    float grain = (hash21(fragCoord + time) - 0.5) * 0.016;
    return half4(clamp(col + half(grain), 0.0h, 1.0h), 1.0h);
}
"""

@Composable
actual fun ArtworkAmbientBackdrop(
    primaryColor: Color,
    secondaryColor: Color,
    washColor: Color,
    isDark: Boolean,
    isPlaying: Boolean,
    modifier: Modifier,
) {
    val smoothPrimary by animateColorAsState(primaryColor, AmbientColorSpring, label = "ambientPrimary")
    val smoothSecondary by animateColorAsState(secondaryColor, AmbientColorSpring, label = "ambientSecondary")
    val smoothWash by animateColorAsState(washColor, AmbientColorSpring, label = "ambientWash")

    var phase by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(isPlaying) {
        if (!isPlaying) return@LaunchedEffect
        var lastNanos = 0L
        while (true) {
            withFrameNanos { frameNanos ->
                if (lastNanos != 0L) {
                    val dt = (frameNanos - lastNanos) / 1_000_000_000f
                    phase = (phase + dt.coerceIn(0f, 0.05f)) % 628.318f
                }
                lastNanos = frameNanos
            }
        }
    }

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        val shader = remember { RuntimeShader(AMBIENT_SILK_AGSL) }
        val brush = remember(shader) { ShaderBrush(shader) }
        Box(
            modifier = modifier
                .background(smoothWash)
                .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen },
        ) {
            Canvas(modifier = Modifier.matchParentSize()) {
                shader.setFloatUniform("resolution", size.width, size.height)
                shader.setFloatUniform("time", phase)
                shader.setColorUniform("colorPrimary", smoothPrimary.toArgb())
                shader.setColorUniform("colorSecondary", smoothSecondary.toArgb())
                shader.setColorUniform("colorWash", smoothWash.toArgb())
                shader.setFloatUniform("isDark", if (isDark) 1f else 0f)
                drawRect(brush = brush)
            }
        }
    } else {
        Canvas(modifier = modifier.background(smoothWash)) {
            val w = size.width
            val h = size.height
            val focalA = Offset(
                w * (0.28f + 0.14f * sin(phase * 0.25f)),
                h * (0.26f + 0.12f * cos(phase * 0.2f)),
            )
            val focalB = Offset(
                w * (0.76f + 0.14f * cos(phase * 0.22f)),
                h * (0.72f + 0.14f * sin(phase * 0.28f)),
            )
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(smoothPrimary.copy(alpha = if (isDark) 0.42f else 0.26f), Color.Transparent),
                    center = focalA,
                    radius = maxOf(w, h) * 0.72f,
                ),
            )
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(smoothSecondary.copy(alpha = if (isDark) 0.34f else 0.22f), Color.Transparent),
                    center = focalB,
                    radius = maxOf(w, h) * 0.76f,
                ),
            )
        }
    }
}
