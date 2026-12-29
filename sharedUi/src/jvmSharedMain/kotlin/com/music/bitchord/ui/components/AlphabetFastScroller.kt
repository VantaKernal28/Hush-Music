package com.music.bitchord.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch

/**
 * Fast-scroll alphabetical A–Z scrubber rail with a floating glassmorphic letter bubble
 * and tactile haptic ticks for long playlists, albums, and library track lists.
 */
@Composable
fun AlphabetFastScroller(
    titles: List<String>,
    listState: LazyListState,
    indexOffset: Int = 0,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    modifier: Modifier = Modifier,
) {
    if (titles.size < 16) return

    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val dark = MaterialTheme.colorScheme.surface.luminance() < 0.5f

    val sectionIndex = remember(titles) {
        val map = LinkedHashMap<Char, Int>()
        titles.forEachIndexed { idx, raw ->
            val first = raw.trimStart().firstOrNull()?.uppercaseChar() ?: '#'
            val key = if (first in 'A'..'Z') first else '#'
            if (!map.containsKey(key)) map[key] = idx
        }
        map
    }
    val letters = remember(sectionIndex) {
        if (sectionIndex.size < 4) emptyList() else sectionIndex.keys.toList()
    }
    if (letters.isEmpty()) return

    var railHeightPx by remember { mutableIntStateOf(1) }
    var activeLetter by remember { mutableStateOf<Char?>(null) }

    fun jumpToY(y: Float) {
        if (railHeightPx <= 0) return
        val idx = ((y / railHeightPx.toFloat()) * letters.size)
            .toInt()
            .coerceIn(0, letters.lastIndex)
        val letter = letters[idx]
        if (letter != activeLetter) {
            activeLetter = letter
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            val targetItem = (sectionIndex[letter] ?: 0) + indexOffset
            scope.launch {
                listState.scrollToItem(targetItem.coerceAtLeast(0))
            }
        }
    }

    Row(
        modifier = modifier.padding(end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        AnimatedVisibility(
            visible = activeLetter != null,
            enter = fadeIn(spring(stiffness = Spring.StiffnessMedium)) +
                scaleIn(initialScale = 0.72f, animationSpec = spring(Spring.DampingRatioLowBouncy, Spring.StiffnessMediumLow)),
            exit = fadeOut(spring(stiffness = Spring.StiffnessMedium)) + scaleOut(targetScale = 0.72f),
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(
                        if (dark) Color(0xCC1E1F25) else Color(0xE6FFFFFF),
                    )
                    .border(
                        1.dp,
                        accentColor.copy(alpha = 0.45f),
                        RoundedCornerShape(18.dp),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = activeLetter?.toString().orEmpty(),
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = accentColor,
                )
            }
        }

        Column(
            modifier = Modifier
                .width(22.dp)
                .fillMaxHeight()
                .clip(CircleShape)
                .background(
                    if (activeLetter != null) {
                        (if (dark) Color.White else Color.Black).copy(alpha = 0.10f)
                    } else {
                        Color.Transparent
                    },
                )
                .onSizeChanged { railHeightPx = it.height.coerceAtLeast(1) }
                .pointerInput(letters) {
                    detectVerticalDragGestures(
                        onDragStart = { offset -> jumpToY(offset.y) },
                        onVerticalDrag = { change, _ ->
                            change.consume()
                            jumpToY(change.position.y)
                        },
                        onDragEnd = { activeLetter = null },
                        onDragCancel = { activeLetter = null },
                    )
                }
                .padding(vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceEvenly,
        ) {
            letters.forEach { letter ->
                val isSelected = letter == activeLetter
                Text(
                    text = letter.toString(),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = if (isSelected) 11.sp else 9.5.sp,
                        fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
                    ),
                    color = if (isSelected) accentColor else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                )
            }
        }
    }
}
