package com.music.bitchord.ui.components

import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import com.music.bitchord.ui.components.expressive.expressiveSquish
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.music.bitchord.ui.graphics.fadingEdges
import com.music.bitchord.ui.player.PlayerSettings
import kotlinx.coroutines.flow.first
import kotlin.math.roundToInt

/**
 * Apple's segmented control: a squircle track in the tertiary fill, and the
 * selected segment a squircle pill that slides between the others.
 *
 * The proportions are the Liquid Glass mode picker's, but both shapes are flat
 * fills — no backdrop is sampled — so it looks and costs the same whether
 * Liquid Glass is on or off.
 *
 * Every "pick one of these" in the app — Settings' choices, a folder's
 * Songs / Albums / Artists tabs, Search's sources and its YouTube filters.
 *
 * Segments share the track evenly while every label fits its share, take what
 * their labels need and split what is left while the labels fit together, and
 * past that keep their own widths and scroll, faded out at whichever edge has
 * more beyond it. The selection is kept in view.
 */
@Composable
fun PillSegmentedControl(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    if (options.isEmpty()) return
    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current
    val style = MaterialTheme.typography.labelMedium
    val measurer = rememberTextMeasurer()
    val light = MaterialTheme.colorScheme.surface.luminance() > 0.5f
    val trackColor = TRACK_FILL.copy(alpha = if (light) LIGHT_TRACK_ALPHA else DARK_TRACK_ALPHA)
    val pillColor = if (light) Color.White else DARK_PILL
    val labelColor = if (light) Color.Black else Color.White
    val reduceAnimation by PlayerSettings.reduceAnimation.collectAsStateWithLifecycle()
    val selected = selectedIndex.takeIf { it in options.indices }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .clip(TrackShape)
            .background(trackColor),
    ) {
        val inset = with(density) { TRACK_PADDING.toPx() }
        val labelPadding = with(density) { LABEL_PADDING.toPx() }
        val viewport = constraints.maxWidth.toFloat()
        val room = (viewport - inset * 2f).coerceAtLeast(1f)
        val natural = remember(options, style, measurer, density) {
            options.map { label ->
                measurer.measure(label, style, maxLines = 1, softWrap = false).size.width + labelPadding * 2f
            }
        }
        val equalFit = natural.max() * options.size <= room
        val needed = natural.sum()
        val scrolls = needed > room && !equalFit

        val measuredBounds = remember(options) { mutableStateMapOf<Int, Pair<Float, Float>>() }
        val fallbackWidth = (room / options.size.coerceAtLeast(1))
        val targetStart = selected?.let { idx ->
            measuredBounds[idx]?.first ?: (inset + fallbackWidth * idx)
        } ?: 0f
        val targetWidth = selected?.let { idx ->
            measuredBounds[idx]?.second ?: fallbackWidth
        } ?: 0f

        val motion: AnimationSpec<Float> = if (reduceAnimation) snap() else spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessMediumLow,
        )
        val pillStart by animateFloatAsState(targetStart, motion, label = "segmentStart")
        val pillWidth by animateFloatAsState(targetWidth, motion, label = "segmentWidth")

        val scroll = rememberScrollState()
        val placed = remember { booleanArrayOf(false) }
        LaunchedEffect(selected, natural, viewport) {
            if (!scrolls || selected == null) return@LaunchedEffect
            val max = snapshotFlow { scroll.maxValue }.first { it > 0 }
            val bounds = measuredBounds[selected]
            val segStart = bounds?.first ?: 0f
            val segW = bounds?.second ?: natural[selected]
            val centred = (segStart + segW / 2f - viewport / 2f).roundToInt().coerceIn(0, max)
            if (placed[0] && !reduceAnimation) scroll.animateScrollTo(centred) else scroll.scrollTo(centred)
            placed[0] = true
        }

        Box(
            Modifier
                .fillMaxWidth()
                .then(
                    if (scrolls) {
                        val fadePx = with(density) { EDGE_FADE.toPx() }
                        Modifier
                            .fadingEdges(
                                EDGE_FADE,
                                start = { scroll.value / fadePx },
                                end = { (scroll.maxValue - scroll.value) / fadePx },
                            )
                            .horizontalScroll(scroll)
                    } else {
                        Modifier
                    },
                ),
        ) {
            Box(
                Modifier
                    .then(if (scrolls) Modifier else Modifier.fillMaxWidth())
                    .padding(TRACK_PADDING),
            ) {
                if (selected != null && pillWidth > 0f) {
                    Box(
                        Modifier
                            .matchParentSize()
                            .layout { measurable, layerConstraints ->
                                val width = pillWidth.roundToInt().coerceAtLeast(0)
                                val placeable = measurable.measure(Constraints.fixed(width, layerConstraints.maxHeight))
                                layout(layerConstraints.maxWidth, layerConstraints.maxHeight) {
                                    placeable.place((pillStart - inset).roundToInt().coerceAtLeast(0), 0)
                                }
                            }
                            .clip(PillShape)
                            .background(pillColor),
                    )
                }
                Row(
                    modifier = if (scrolls) Modifier else Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    options.forEachIndexed { index, label ->
                        val chipSource = remember { MutableInteractionSource() }
                        Box(
                            modifier = Modifier
                                .then(if (scrolls) Modifier else Modifier.weight(1f))
                                .expressiveSquish(chipSource, pressScale = 0.92f, overshootScale = 1.05f)
                                .onGloballyPositioned { coords ->
                                    measuredBounds[index] = coords.positionInParent().x + inset to coords.size.width.toFloat()
                                }
                                .clickable(enabled = enabled, interactionSource = chipSource, indication = null) {
                                    if (index != selected) {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onSelect(index)
                                    }
                                }
                                .padding(horizontal = if (scrolls) LABEL_PADDING else 8.dp, vertical = LABEL_VERTICAL_PADDING),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = label,
                                style = style,
                                color = labelColor,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}

private val TrackShape = SquirclePillShape()
private val PillShape = SquirclePillShape()

/** Apple's tertiary fill: a grey at a quarter on dark and an eighth on light. */
private val TRACK_FILL = Color(0xFF767680)
private const val DARK_TRACK_ALPHA = 0.24f
private const val LIGHT_TRACK_ALPHA = 0.12f

/** The selected segment on dark, Apple's lifted grey; on light it is white. */
private val DARK_PILL = Color(0xFF636366)

private val TRACK_PADDING = 4.dp
/** Air either side of a label: past this a segment reads as a word, not a cramped tab. */
private val LABEL_PADDING = 18.dp
private val LABEL_VERTICAL_PADDING = 9.dp
private val EDGE_FADE = 28.dp
private const val PILL_DAMPING = 0.8f
