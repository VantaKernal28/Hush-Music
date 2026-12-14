package com.music.bitchord.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.music.bitchord.data.model.Song
import com.music.bitchord.playback.MixCurveMode
import com.music.bitchord.playback.RemixStudioController
import com.music.bitchord.playback.SpotifyMixStyle
import com.music.bitchord.playback.smart.EnergySample
import com.music.bitchord.playback.smart.HushMusicIntelligence
import com.music.bitchord.ui.theme.PixelRoundFontFamily
import com.music.bitchord.ui.theme.contrastInkFor
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin

private val AI_DJ_VIBES = listOf(
    "Club Energy",
    "Late Night R&B",
    "Chill Flow",
    "Workout Hype",
    "Slowed Dream",
)

@Composable
internal fun SpotifyAiDjCard(
    vibe: String,
    cueText: String,
    autoBeatmatch: Boolean,
    promptText: String,
    onPromptChange: (String) -> Unit,
    loadingVibe: Boolean,
    onTriggerAiDj: (String) -> Unit,
    onToggleBeatmatch: () -> Unit,
    surfaceBox: Color,
    borderColor: Color,
) {
    val accentPrimary = MaterialTheme.colorScheme.primary
    val accentSecondary = MaterialTheme.colorScheme.secondary
    val accentTertiary = MaterialTheme.colorScheme.tertiary
    val onAccentPrimary = contrastInkFor(accentPrimary)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(surfaceBox)
            .border(1.dp, accentPrimary.copy(alpha = 0.24f), RoundedCornerShape(20.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            AiDjOrbButton(
                busy = loadingVibe,
                accentPrimary = accentPrimary,
                accentSecondary = accentSecondary,
                accentTertiary = accentTertiary,
                onClick = { onTriggerAiDj("Surprise Mix") },
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = "AutoMix",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = Color.White,
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(accentPrimary.copy(alpha = 0.18f))
                            .padding(horizontal = 7.dp, vertical = 2.dp),
                    ) {
                        Text(
                            text = vibe.uppercase(),
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.ExtraBold),
                            color = accentPrimary,
                            maxLines = 1,
                        )
                    }
                }
                Text(
                    text = cueText,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.72f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (autoBeatmatch) accentPrimary.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.08f))
                    .border(
                        width = 1.dp,
                        color = if (autoBeatmatch) accentPrimary else borderColor,
                        shape = RoundedCornerShape(12.dp),
                    )
                    .clickable(onClick = onToggleBeatmatch)
                    .padding(horizontal = 9.dp, vertical = 7.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.Sync,
                        contentDescription = null,
                        tint = if (autoBeatmatch) accentPrimary else Color.White.copy(alpha = 0.65f),
                        modifier = Modifier.size(13.dp),
                    )
                    Text(
                        text = if (autoBeatmatch) "SYNC" else "FREE",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                        color = if (autoBeatmatch) accentPrimary else Color.White.copy(alpha = 0.7f),
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            AI_DJ_VIBES.forEach { presetVibe ->
                val active = vibe.equals(presetVibe, ignoreCase = true)
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (active) accentPrimary else Color.White.copy(alpha = 0.09f))
                        .clickable { onTriggerAiDj(presetVibe) }
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                ) {
                    Text(
                        text = presetVibe,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (active) onAccentPrimary else Color.White.copy(alpha = 0.88f),
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(Color.White.copy(alpha = 0.08f))
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = accentSecondary, modifier = Modifier.size(16.dp))
            Box(modifier = Modifier.weight(1f)) {
                if (promptText.isEmpty()) {
                    Text(
                        text = "Mix vibe or mood...",
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = PixelRoundFontFamily,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = Color.White.copy(alpha = 0.48f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                BasicTextField(
                    value = promptText,
                    onValueChange = onPromptChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodySmall.copy(
                        fontFamily = PixelRoundFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                    ),
                    cursorBrush = SolidColor(accentPrimary),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                    keyboardActions = KeyboardActions(onGo = {
                        val trimmed = promptText.trim()
                        if (trimmed.isNotEmpty()) onTriggerAiDj(trimmed)
                    }),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(accentPrimary)
                    .clickable {
                        val trimmed = promptText.trim().ifEmpty { "Surprise Mix" }
                        onTriggerAiDj(trimmed)
                    }
                    .padding(horizontal = 10.dp, vertical = 5.dp),
            ) {
                Text("Cue", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold), color = onAccentPrimary)
            }
        }
    }
}

@Composable
private fun AiDjOrbButton(
    busy: Boolean,
    accentPrimary: Color,
    accentSecondary: Color,
    accentTertiary: Color,
    onClick: () -> Unit,
) {
    val inf = rememberInfiniteTransition(label = "aiDjOrb")
    val spinDeg = inf.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(4200, easing = LinearEasing), RepeatMode.Restart),
        label = "orbSpin",
    ).value
    val pulse = inf.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(tween(1100), RepeatMode.Reverse),
        label = "orbPulse",
    ).value

    Box(
        modifier = Modifier
            .size(58.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val r = size.minDimension / 2f
            drawCircle(color = Color(0xFF0E1014), radius = r)
            drawCircle(
                color = accentPrimary.copy(alpha = 0.45f * pulse),
                radius = r - 3f,
                style = Stroke(width = 5f, cap = StrokeCap.Round),
            )
            drawArc(
                color = accentPrimary,
                startAngle = spinDeg,
                sweepAngle = 96f,
                useCenter = false,
                style = Stroke(width = 5f, cap = StrokeCap.Round),
            )
        }
        if (busy) {
            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = accentSecondary)
        } else {
            Icon(Icons.Rounded.GraphicEq, contentDescription = "Switch DJ Vibe", tint = Color.White, modifier = Modifier.size(22.dp))
        }
    }
}

@Composable
internal fun SpotifyMixTimelinePanel(
    deckASong: Song?,
    deckBSong: Song?,
    deckASpeed: Float,
    deckBSpeed: Float,
    crossfader: Float,
    mixCustomMode: Boolean,
    mixStyle: SpotifyMixStyle,
    mixCurveMode: MixCurveMode,
    mixOverlapSeconds: Float,
    primaryPosMs: Long,
    primaryDurMs: Long,
    onCrossfaderDrag: (Float) -> Unit,
    onTriggerTransition: () -> Unit,
    primary: Color,
    surfaceBox: Color,
    borderColor: Color,
) {
    val metaA = remember(deckASong?.videoId, deckASong?.title) { RemixStudioController.harmonicMetaFor(deckASong) }
    val metaB = remember(deckBSong?.videoId, deckBSong?.title) { RemixStudioController.harmonicMetaFor(deckBSong) }
    val effBpmA = (metaA.bpm * deckASpeed).toInt()
    val effBpmB = (metaB.bpm * deckBSpeed).toInt()
    val harmonicClose = abs(effBpmA - effBpmB) <= 4 || metaA.camelot == metaB.camelot

    LaunchedEffect(deckASong?.videoId, deckBSong?.videoId, mixCustomMode) {
        if (!mixCustomMode && deckASong != null && deckBSong != null) {
            val plan = RemixStudioController.planSmartAutoMix(deckASong, deckBSong)
            SpotifyMixStyle.entries.firstOrNull { it.id == plan.recommendedStyleId }
                ?.let { RemixStudioController.setMixStyle(it) }
            MixCurveMode.entries.firstOrNull { it.name == plan.recommendedCurveName }
                ?.let { RemixStudioController.setMixCurveMode(it) }
            RemixStudioController.setMixOverlapSeconds(plan.overlapSeconds)
            if (RemixStudioController.autoBeatmatch.value) {
                RemixStudioController.setDeckBSpeed((plan.tempoRatio * deckASpeed).coerceIn(0.72f, 1.38f))
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(surfaceBox)
            .border(1.dp, borderColor, RoundedCornerShape(18.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = "MIX CURVE",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold, letterSpacing = 0.8.sp),
                    color = Color.White,
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color.White.copy(alpha = 0.10f))
                        .clickable {
                            RemixStudioController.setMixCustomMode(true)
                            val next = when {
                                mixOverlapSeconds < 6f -> 8f
                                mixOverlapSeconds < 10f -> 12f
                                mixOverlapSeconds < 14f -> 16f
                                else -> 4f
                            }
                            RemixStudioController.setMixOverlapSeconds(next)
                        }
                        .padding(horizontal = 7.dp, vertical = 3.dp),
                ) {
                    val secondaryAccent = MaterialTheme.colorScheme.secondary
                    Text(
                        text = "${mixOverlapSeconds.toInt()}s",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                        color = secondaryAccent,
                    )
                }
            }

            val onPrimaryAccent = contrastInkFor(primary)
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color.White.copy(alpha = 0.08f))
                    .padding(2.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                listOf("Auto" to false, "Manual" to true).forEach { (label, custom) ->
                    val selected = mixCustomMode == custom
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (selected) primary else Color.Transparent)
                            .clickable { RemixStudioController.setMixCustomMode(custom) }
                            .padding(horizontal = 9.dp, vertical = 4.dp),
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (selected) onPrimaryAccent else Color.White.copy(alpha = 0.72f),
                        )
                    }
                }
            }
        }

        // Harmonic BPM & Camelot match bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "A: $effBpmA BPM · ${metaA.camelot}",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = primary,
            )
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(
                        if (harmonicClose) primary.copy(alpha = 0.18f) else Color.White.copy(alpha = 0.10f),
                    )
                    .clickable(enabled = deckBSong != null) {
                        RemixStudioController.syncDeckBToDeckABpm(deckASong, deckBSong, deckASpeed)
                    }
                    .padding(horizontal = 8.dp, vertical = 3.dp),
            ) {
                val secondaryAccent = MaterialTheme.colorScheme.secondary
                val tertiaryAccent = MaterialTheme.colorScheme.tertiary
                val onPrimaryAccent = contrastInkFor(primary)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(
                        imageVector = if (harmonicClose) Icons.Rounded.Check else Icons.Rounded.Sync,
                        contentDescription = null,
                        tint = if (harmonicClose) primary else secondaryAccent,
                        modifier = Modifier.size(12.dp),
                    )
                    Text(
                        text = if (deckBSong == null) "Select Deck B" else if (harmonicClose) "Harmonic Sync" else "Sync BPM",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                        color = if (harmonicClose) primary else secondaryAccent,
                    )
                }
            }
            val secondaryAccent = MaterialTheme.colorScheme.secondary
            val tertiaryAccent = MaterialTheme.colorScheme.tertiary
            val onPrimaryAccent = contrastInkFor(primary)
            Text(
                text = if (deckBSong != null) "B: $effBpmB BPM · ${metaB.camelot}" else "B: -- BPM",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = secondaryAccent,
            )
        }

        val secondaryAccent = MaterialTheme.colorScheme.secondary
        val tertiaryAccent = MaterialTheme.colorScheme.tertiary
        val onPrimaryAccent = contrastInkFor(primary)
        // Transition Style Pills
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            SpotifyMixStyle.entries.forEach { style ->
                val selected = mixStyle == style
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (selected) primary else Color.White.copy(alpha = 0.08f))
                        .clickable {
                            RemixStudioController.setMixCustomMode(true)
                            RemixStudioController.setMixStyle(style)
                        }
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                ) {
                    Text(
                        text = style.label,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (selected) onPrimaryAccent else Color.White.copy(alpha = 0.85f),
                    )
                }
            }
        }

        SpotifyMixWaveformCanvas(
            seedA = deckASong?.videoId ?: "deckA",
            seedB = deckBSong?.videoId,
            crossfader = crossfader,
            mixStyle = mixStyle,
            curveMode = mixCurveMode,
            overlapSeconds = mixOverlapSeconds,
            playFrac = if (primaryDurMs > 0L) (primaryPosMs.toFloat() / primaryDurMs.toFloat()).coerceIn(0f, 1f) else 0.35f,
            primary = primary,
            secondary = secondaryAccent,
            tertiary = tertiaryAccent,
            onCrossfaderDrag = onCrossfaderDrag,
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                MixCurveMode.entries.forEach { mode ->
                    val selected = mixCurveMode == mode
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (selected) secondaryAccent.copy(alpha = 0.25f) else Color.White.copy(alpha = 0.07f))
                            .clickable {
                                RemixStudioController.setMixCustomMode(true)
                                RemixStudioController.setMixCurveMode(mode)
                            }
                            .padding(horizontal = 9.dp, vertical = 5.dp),
                    ) {
                        Text(
                            text = mode.label,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (selected) secondaryAccent else Color.White.copy(alpha = 0.70f),
                        )
                    }
                }
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(primary)
                    .clickable(onClick = onTriggerTransition)
                    .padding(horizontal = 11.dp, vertical = 6.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = onPrimaryAccent, modifier = Modifier.size(14.dp))
                    Text(
                        text = if (mixCustomMode) "Manual Mix" else "AutoMix",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = onPrimaryAccent,
                    )
                }
            }
        }
    }
}

@Composable
private fun SpotifyMixWaveformCanvas(
    seedA: String,
    seedB: String?,
    crossfader: Float,
    mixStyle: SpotifyMixStyle,
    curveMode: MixCurveMode,
    overlapSeconds: Float,
    playFrac: Float,
    primary: Color,
    secondary: Color,
    tertiary: Color,
    onCrossfaderDrag: (Float) -> Unit,
) {
    val analysisA = remember(seedA) { HushMusicIntelligence.analysisFor(seedA) }
    val analysisB = remember(seedB) { HushMusicIntelligence.analysisFor(seedB) }
    val barsA = remember(seedA, analysisA) {
        energyCurveBars(analysisA?.energyCurve) ?: waveformBars(seedA, 48)
    }
    val barsB = remember(seedB, analysisB) {
        energyCurveBars(analysisB?.energyCurve) ?: waveformBars(seedB ?: "emptyB", 48)
    }
    val lowBarsA = remember(seedA, analysisA) { energyCurveBars(analysisA?.lowEnergyCurve) }
    val overlapFrac = (overlapSeconds / 24f).coerceIn(0.24f, 0.72f)
    val zoneWidthFrac = overlapFrac
    val zoneLeftFrac = if (analysisA != null && analysisA.duration > 0.0 && analysisA.mixOutTime > 0.0) {
        ((analysisA.mixOutTime / analysisA.duration).toFloat() - zoneWidthFrac * 0.45f).coerceIn(0.14f, 1f - zoneWidthFrac - 0.06f)
    } else {
        (0.5f - zoneWidthFrac * 0.5f).coerceIn(0.14f, 0.42f)
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(92.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xFF0A0C12))
            .border(1.dp, Color.White.copy(alpha = 0.09f), RoundedCornerShape(14.dp))
            .pointerInput(Unit) {
                detectHorizontalDragGestures { change, _ ->
                    change.consume()
                    val xFrac = (change.position.x / size.width.toFloat().coerceAtLeast(1f)).coerceIn(0f, 1f)
                    onCrossfaderDrag(xFrac)
                }
            },
    ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp, vertical = 6.dp)) {
            val w = size.width
            val h = size.height
            val halfH = h * 0.46f
            val count = barsA.size
            val slot = w / count
            val barW = (slot * 0.56f).coerceAtLeast(2f)

            // Beat grid ticks
            for (b in 1..7) {
                val gx = w * (b / 8f)
                drawLine(Color.White.copy(alpha = 0.08f), Offset(gx, 0f), Offset(gx, h), strokeWidth = 1f)
            }

            // Transition overlap zone aligned with real track analysis mix-out window
            val zoneLeft = w * zoneLeftFrac
            val zoneWidth = w * zoneWidthFrac
            drawRoundRect(
                color = primary.copy(alpha = 0.10f),
                topLeft = Offset(zoneLeft, 0f),
                size = Size(zoneWidth, h),
                cornerRadius = CornerRadius(10f, 10f),
            )

            // Deck A waveform bars (top half) + low-band energy core when analyzed
            for (i in 0 until count) {
                val amp = barsA[i] * halfH * 0.9f
                val x = i * slot
                val passed = i.toFloat() / count <= playFrac
                drawRoundRect(
                    color = primary.copy(alpha = if (passed) 0.90f else 0.42f),
                    topLeft = Offset(x, halfH - amp),
                    size = Size(barW, amp),
                    cornerRadius = CornerRadius(3f, 3f),
                )
                val lowAmp = lowBarsA?.getOrNull(i)?.times(halfH * 0.52f)
                if (lowAmp != null && lowAmp > 1f) {
                    drawRoundRect(
                        color = tertiary.copy(alpha = 0.48f),
                        topLeft = Offset(x, halfH - lowAmp),
                        size = Size(barW, lowAmp),
                        cornerRadius = CornerRadius(2f, 2f),
                    )
                }
            }

            // Deck B waveform bars (bottom half)
            val bAlphaBase = if (seedB != null) 0.85f else 0.22f
            for (i in 0 until count) {
                val amp = barsB[i] * halfH * 0.9f
                val x = i * slot
                drawRoundRect(
                    color = secondary.copy(alpha = bAlphaBase),
                    topLeft = Offset(x, h - halfH),
                    size = Size(barW, amp),
                    cornerRadius = CornerRadius(3f, 3f),
                )
            }

            // Automation Curve overlay inside transition zone
            val curveOut = Path()
            val curveIn = Path()
            val steps = 28
            for (s in 0..steps) {
                val t = s / steps.toFloat()
                val cx = zoneLeft + zoneWidth * t
                val (yOutFrac, yInFrac) = spotifyCurveSample(t, mixStyle, curveMode)
                val pyOut = h * (0.85f - 0.70f * yOutFrac)
                val pyIn = h * (0.85f - 0.70f * yInFrac)
                if (s == 0) {
                    curveOut.moveTo(cx, pyOut)
                    curveIn.moveTo(cx, pyIn)
                } else {
                    curveOut.lineTo(cx, pyOut)
                    curveIn.lineTo(cx, pyIn)
                }
            }
            val lineColorA = when (curveMode) {
                MixCurveMode.VOLUME -> primary
                MixCurveMode.EQ -> secondary
                MixCurveMode.FILTER -> tertiary
            }
            drawPath(curveOut, color = lineColorA, style = Stroke(width = 3.2f, cap = StrokeCap.Round))
            drawPath(curveIn, color = secondary, style = Stroke(width = 3.2f, cap = StrokeCap.Round))

            // Draggable Crossfader Handle marker
            val handleX = (crossfader.coerceIn(0f, 1f)) * w
            drawLine(Color.White.copy(alpha = 0.9f), Offset(handleX, 0f), Offset(handleX, h), strokeWidth = 2.5f)
            drawCircle(primary, radius = 6f, center = Offset(handleX, h * 0.5f))
        }
    }
}

private fun spotifyCurveSample(t: Float, style: SpotifyMixStyle, mode: MixCurveMode): Pair<Float, Float> {
    val smooth = t * t * (3f - 2f * t)
    return when (mode) {
        MixCurveMode.VOLUME -> when (style) {
            SpotifyMixStyle.FADE -> (1f - t) to t
            SpotifyMixStyle.RISE -> (1f - t.pow(1.6f)) to t.pow(0.75f)
            SpotifyMixStyle.BLEND -> cos(smooth * (PI / 2)).toFloat() to sin(smooth * (PI / 2)).toFloat()
            SpotifyMixStyle.BASS_SWAP -> (if (t < 0.5f) 1f else 1f - (t - 0.5f) * 2f) to (if (t < 0.45f) t * 1.4f else 1f)
            SpotifyMixStyle.FILTER_SWEEP -> (1f - smooth * 0.9f) to (0.1f + smooth * 0.9f)
        }
        MixCurveMode.EQ -> when (style) {
            SpotifyMixStyle.BASS_SWAP -> (if (t < 0.48f) 0.92f else 0.12f) to (if (t < 0.52f) 0.14f else 0.94f)
            SpotifyMixStyle.RISE -> (1f - smooth * 0.85f) to smooth
            else -> (1f - smooth * 0.7f) to smooth
        }
        MixCurveMode.FILTER -> when (style) {
            SpotifyMixStyle.FILTER_SWEEP -> (0.5f - 0.45f * sin(t * PI).toFloat()) to (0.5f + 0.45f * sin(t * PI).toFloat())
            SpotifyMixStyle.RISE -> (0.5f + 0.4f * t) to (0.25f + 0.65f * t)
            else -> (0.6f - 0.35f * t) to (0.3f + 0.5f * t)
        }
    }
}

private fun energyCurveBars(samples: List<EnergySample>?, count: Int = 48): FloatArray? {
    if (samples == null || samples.size < 4) return null
    val maxE = samples.maxOfOrNull { it.energy }?.coerceAtLeast(0.05) ?: 1.0
    return FloatArray(count) { i ->
        val srcIdx = ((i.toFloat() / (count - 1).coerceAtLeast(1)) * (samples.size - 1))
            .toInt()
            .coerceIn(0, samples.lastIndex)
        (samples[srcIdx].energy / maxE).toFloat().coerceIn(0.18f, 1.0f)
    }
}

private fun waveformBars(seed: String, count: Int): FloatArray {
    var h = seed.hashCode().toLong() and 0xFFFFFFFFL
    return FloatArray(count) { i ->
        h = (h * 1664525L + 1013904223L) and 0xFFFFFFFFL
        val rnd = (h % 1000L) / 1000f
        val groove = 0.55f + 0.35f * abs(sin(i * 0.38f))
        (0.22f + rnd * 0.55f * groove).coerceIn(0.18f, 1.0f)
    }
}
