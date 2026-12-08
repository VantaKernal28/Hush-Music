package com.music.bitchord.ui.components.retro

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.music.bitchord.R
import com.music.bitchord.data.model.ROW_ART_PX
import com.music.bitchord.data.model.Song
import com.music.bitchord.data.model.artworkAt
import com.music.bitchord.ui.components.BAR_GUTTER
import com.music.bitchord.ui.components.BottomTab
import com.music.bitchord.ui.components.ExplicitSongTitle
import com.music.bitchord.ui.components.MiniPlayerNextGlyph
import com.music.bitchord.ui.components.MiniPlayerPull
import com.music.bitchord.ui.components.NAV_BAR_GUTTER
import com.music.bitchord.ui.components.NAV_BAR_LIFT
import com.music.bitchord.ui.components.floatingBarInsets
import com.music.bitchord.ui.components.miniPlayerGestures
import com.music.bitchord.ui.components.playerDockArt
import com.music.bitchord.ui.components.rememberRemoteArtworkUrl
import com.music.bitchord.ui.haptics.Haptic
import com.music.bitchord.ui.haptics.rememberHaptics
import com.music.bitchord.ui.player.PlayerDock

private val RetroAccent = Color(0xFFD95B26)

/**
 * Tactile brushed-aluminum hardware mini player bar matching the Retro Deck aesthetic.
 */
@Composable
fun RetroMiniPlayer(
    song: Song,
    isPlaying: Boolean,
    isLoading: Boolean,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onExpand: () -> Unit,
    controlsLocked: Boolean = false,
    onBlockedControl: () -> Unit = {},
    dock: PlayerDock? = null,
    pull: MiniPlayerPull? = null,
    progressProvider: (() -> Float)? = null,
    modifier: Modifier = Modifier,
) {
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val chassisTop = if (isDark) Color(0xFF28292E) else Color(0xFFEBE5DA)
    val chassisBottom = if (isDark) Color(0xFF1A1B1F) else Color(0xFFDBD3C5)
    val borderColor = if (isDark) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.14f)
    val ink = if (isDark) Color(0xFFF0ECE4) else Color(0xFF1C1E22)
    val subInk = if (isDark) Color(0xFFABA69C) else Color(0xFF565960)
    val keyBg = if (isDark) Color(0xFF32343A) else Color(0xFFF6F2EA)
    val haptics = rememberHaptics()
    val shape = RoundedCornerShape(14.dp)

    Box(
        modifier = modifier
            .padding(horizontal = BAR_GUTTER)
            .miniPlayerGestures(
                pull = pull,
                onNext = {
                    haptics.play(Haptic.SkipNext)
                    onNext()
                },
                onPrevious = {
                    haptics.play(Haptic.SkipPrevious)
                    onPrevious()
                },
                locked = controlsLocked,
                onBlocked = onBlockedControl,
            )
            .clip(shape)
            .background(Brush.verticalGradient(listOf(chassisTop, chassisBottom)))
            .border(1.dp, borderColor, shape)
            .clickable(onClick = onExpand),
    ) {
        // Analog top ruler progress strip drawn in draw phase (zero tick recomposition)
        val trackBg = ink.copy(alpha = 0.12f)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(2.dp)
                .align(Alignment.TopCenter)
                .drawBehind {
                    drawRect(trackBg)
                    val p = progressProvider?.invoke()?.coerceIn(0f, 1f) ?: 0f
                    if (p > 0f) {
                        drawRect(RetroAccent, size = Size(size.width * p, size.height))
                    }
                },
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .playerDockArt(dock, 10.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(if (isDark) Color(0xFF101114) else Color(0xFFD0C9BC))
                    .border(1.dp, borderColor, RoundedCornerShape(9.dp)),
                contentAlignment = Alignment.Center,
            ) {
                AsyncImage(
                    model = rememberRemoteArtworkUrl(song)?.artworkAt(ROW_ART_PX),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }

            Spacer(Modifier.width(10.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(if (isPlaying) RetroAccent else subInk.copy(alpha = 0.5f)),
                    )
                    Text(
                        text = if (isPlaying) "PLAYING" else "STANDBY",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = FontFamily.Monospace,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp,
                        ),
                        color = if (isPlaying) RetroAccent else subInk,
                    )
                }
                ExplicitSongTitle(
                    song = song,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = ink,
                    badgeColor = subInk,
                    fadeOverflow = true,
                )
                Text(
                    text = song.artist,
                    style = MaterialTheme.typography.bodySmall,
                    color = subInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Spacer(Modifier.width(8.dp))

            // Mechanical Play/Pause & Skip strip
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(9.dp))
                    .background(keyBg)
                    .border(1.dp, borderColor, RoundedCornerShape(9.dp)),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 40.dp, height = 38.dp)
                        .clickable(onClick = onPlayPause),
                    contentAlignment = Alignment.Center,
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            color = RetroAccent,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp),
                        )
                    } else {
                        Icon(
                            imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = stringResource(if (isPlaying) R.string.pause else R.string.play),
                            tint = if (isPlaying) RetroAccent else ink,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(22.dp)
                        .background(borderColor),
                )
                Box(
                    modifier = Modifier
                        .size(width = 38.dp, height = 38.dp)
                        .clickable(enabled = !controlsLocked, onClick = onNext),
                    contentAlignment = Alignment.Center,
                ) {
                    MiniPlayerNextGlyph(
                        tint = ink.copy(alpha = if (controlsLocked) 0.35f else 0.9f),
                    )
                }
            }
        }
    }
}

/**
 * Brushed metal / matte slate hardware navigation deck for Retro Mode.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun RetroNavBar(
    tabs: List<BottomTab>,
    selectedIndex: Int,
    onTabSelected: (Int) -> Unit,
    modifier: Modifier = Modifier,
    onTabLongClick: ((Int) -> Unit)? = null,
) {
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val deckTop = if (isDark) Color(0xFF25262B) else Color(0xFFEAE4D8)
    val deckBottom = if (isDark) Color(0xFF17181B) else Color(0xFFD8D0C2)
    val borderColor = if (isDark) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.14f)
    val ink = if (isDark) Color(0xFFF0ECE4) else Color(0xFF1E2024)
    val subInk = if (isDark) Color(0xFF9C988E) else Color(0xFF5D6068)
    val haptics = rememberHaptics()
    val deckShape = RoundedCornerShape(16.dp)

    Box(
        modifier = modifier
            .windowInsetsPadding(floatingBarInsets)
            .padding(horizontal = NAV_BAR_GUTTER)
            .padding(bottom = NAV_BAR_LIFT)
            .fillMaxWidth()
            .clip(deckShape)
            .background(Brush.verticalGradient(listOf(deckTop, deckBottom)))
            .border(1.dp, borderColor, deckShape)
            .padding(horizontal = 6.dp, vertical = 6.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            tabs.forEachIndexed { index, tab ->
                val tabIdx = tab.resolvedIndex(index)
                val selected = tabIdx == selectedIndex
                val cellBg by animateColorAsState(
                    targetValue = if (selected) {
                        if (isDark) Color(0xFF34363D) else Color(0xFFF6F2EA)
                    } else {
                        Color.Transparent
                    },
                    animationSpec = tween(160),
                    label = "retroTabBg_$tabIdx",
                )
                val itemTint = if (selected) ink else subInk

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(11.dp))
                        .background(cellBg)
                        .then(
                            if (selected) Modifier.border(1.dp, borderColor, RoundedCornerShape(11.dp))
                            else Modifier,
                        )
                        .combinedClickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {
                                if (!selected) haptics.play(Haptic.Select)
                                onTabSelected(tabIdx)
                            },
                            onLongClick = {
                                haptics.play(Haptic.Expand)
                                onTabLongClick?.invoke(tabIdx)
                            },
                        )
                        .padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .width(18.dp)
                            .height(2.5.dp)
                            .clip(CircleShape)
                            .background(if (selected) RetroAccent else Color.Transparent),
                    )
                    Icon(
                        imageVector = tab.icon,
                        contentDescription = tab.label,
                        tint = itemTint,
                        modifier = Modifier.size(21.dp),
                    )
                    Text(
                        text = tab.label.uppercase(),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = FontFamily.Monospace,
                            fontSize = 9.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            letterSpacing = 0.6.sp,
                        ),
                        color = if (selected) RetroAccent else itemTint,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
