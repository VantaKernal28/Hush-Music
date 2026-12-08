package com.music.bitchord.ui.player

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.music.bitchord.data.lyrics.LyricLine
import com.music.bitchord.data.model.LikeStatus
import com.music.bitchord.data.model.PLAYER_ART_PX
import com.music.bitchord.data.model.Song
import com.music.bitchord.data.model.artworkAt
import com.music.bitchord.playback.PlaybackPosition
import com.music.bitchord.playback.REPEAT_ONE

private enum class RetroDeckTab { DECK, LYRICS, QUEUE }

/**
 * Retro Hardware Now Playing Deck inspired by analog cassette players & studio turntables:
 * - Brushed metallic / warm charcoal or bone chassis with procedural grain
 * - Vertical cassette tape window framing the album artwork and dual spinning spools
 * - Tactile physical transport keys (Prev, Play/Pause, Next)
 * - Analog tick-mark dial scrubber with burnt-orange playhead needle
 */
@Composable
fun RetroPlayerContent(
    song: Song,
    isPlaying: Boolean,
    isLoading: Boolean,
    position: PlaybackPosition,
    durationMs: Long,
    likeStatus: LikeStatus,
    onToggleLike: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onSeekFraction: (Float) -> Unit,
    queue: List<Song>,
    queueIndex: Int,
    repeatMode: Int,
    shuffleEnabled: Boolean,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onJumpTo: (Int) -> Unit,
    onOpenMenu: () -> Unit,
    onOpenArtist: () -> Unit,
    onDismiss: () -> Unit,
    lyrics: List<LyricLine>?,
    lyricsChecked: Boolean,
    modifier: Modifier = Modifier,
) {
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val chassisTop = if (isDark) Color(0xFF232428) else Color(0xFFEBE6DB)
    val chassisBottom = if (isDark) Color(0xFF141518) else Color(0xFFDAD3C5)
    val ink = if (isDark) Color(0xFFEDE8DF) else Color(0xFF1E2024)
    val subInk = if (isDark) Color(0xFFA7A298) else Color(0xFF565960)
    val accent = Color(0xFFD95B26)
    val bezel = if (isDark) Color.White.copy(alpha = 0.12f) else Color.Black.copy(alpha = 0.12f)
    val keyBg = if (isDark) Color(0xFF2C2D32) else Color(0xFFF3EFE6)

    var activeTab by remember { mutableStateOf(RetroDeckTab.DECK) }
    val safeDuration = durationMs.coerceAtLeast(1L)
    val progressFraction = (position.positionMs.toFloat() / safeDuration.toFloat()).coerceIn(0f, 1f)

    val reelTransition = rememberInfiniteTransition(label = "retroReels")
    val reelAngle by reelTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "reelSpin",
    )
    val effectiveReelAngle = if (isPlaying) reelAngle else 0f

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(chassisTop, chassisBottom))),
    ) {
        // Subtle anodized hardware grain
        Canvas(modifier = Modifier.fillMaxSize()) {
            var seed = 0x517cc1b7L
            for (i in 0 until 1600) {
                seed = seed * 6364136223846793005L + 1442695040888963407L
                val nx = ((seed ushr 16) and 0xFFFFL).toFloat() / 65535f
                val ny = ((seed ushr 32) and 0xFFFFL).toFloat() / 65535f
                drawRect(
                    color = if ((i and 1) == 0) Color.White.copy(alpha = 0.025f) else Color.Black.copy(alpha = 0.04f),
                    topLeft = Offset(nx * size.width, ny * size.height),
                    size = Size(2f, 2f),
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 22.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Top Chassis Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = "Minimize",
                        tint = ink,
                    )
                }
                Text(
                    text = "HUSH · ANALOG DECK",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.6.sp,
                    ),
                    color = subInk,
                )
                IconButton(onClick = onOpenMenu) {
                    Icon(
                        imageVector = Icons.Rounded.MoreHoriz,
                        contentDescription = "More",
                        tint = ink,
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            // Main Deck / Lyrics / Queue Viewport
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                AnimatedContent(
                    targetState = activeTab,
                    transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(140)) },
                    label = "retroViewport",
                ) { tab ->
                    when (tab) {
                        RetroDeckTab.DECK -> {
                            RetroCassetteWindow(
                                song = song,
                                reelAngle = effectiveReelAngle,
                                accent = accent,
                                bezel = bezel,
                                isDark = isDark,
                                ink = ink,
                            )
                        }
                        RetroDeckTab.LYRICS -> {
                            RetroLyricsPanel(
                                lyrics = lyrics,
                                lyricsChecked = lyricsChecked,
                                positionMs = position.positionMs,
                                ink = ink,
                                subInk = subInk,
                                accent = accent,
                                bezel = bezel,
                            )
                        }
                        RetroDeckTab.QUEUE -> {
                            RetroQueuePanel(
                                queue = queue,
                                queueIndex = queueIndex,
                                onJumpTo = onJumpTo,
                                ink = ink,
                                subInk = subInk,
                                accent = accent,
                                bezel = bezel,
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            // Tactile Physical Transport Keys (Prev / Play-Pause / Next)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onToggleShuffle) {
                    Icon(
                        imageVector = Icons.Rounded.Shuffle,
                        contentDescription = "Shuffle",
                        tint = if (shuffleEnabled) accent else subInk,
                        modifier = Modifier.size(20.dp),
                    )
                }
                Spacer(Modifier.width(10.dp))
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(keyBg)
                        .border(1.dp, bezel, RoundedCornerShape(10.dp)),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(width = 58.dp, height = 46.dp)
                            .clickable(onClick = onPrevious),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SkipPrevious,
                            contentDescription = "Previous",
                            tint = ink,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(28.dp)
                            .background(bezel),
                    )
                    Box(
                        modifier = Modifier
                            .size(width = 76.dp, height = 46.dp)
                            .background(if (isPlaying) accent.copy(alpha = 0.16f) else Color.Transparent)
                            .clickable(onClick = onPlayPause),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                strokeWidth = 2.dp,
                                color = accent,
                                modifier = Modifier.size(20.dp),
                            )
                        } else {
                            Icon(
                                imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (isPlaying) "Pause" else "Play",
                                tint = if (isPlaying) accent else ink,
                                modifier = Modifier.size(26.dp),
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(28.dp)
                            .background(bezel),
                    )
                    Box(
                        modifier = Modifier
                            .size(width = 58.dp, height = 46.dp)
                            .clickable(onClick = onNext),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SkipNext,
                            contentDescription = "Next",
                            tint = ink,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
                Spacer(Modifier.width(10.dp))
                IconButton(onClick = onCycleRepeat) {
                    Icon(
                        imageVector = if (repeatMode == REPEAT_ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                        contentDescription = "Repeat",
                        tint = if (repeatMode != 0) accent else subInk,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            // Track Title & Artist
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = song.title,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = song.artist,
                    style = MaterialTheme.typography.bodyMedium,
                    color = subInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.clickable(onClick = onOpenArtist),
                )
            }

            Spacer(Modifier.height(14.dp))

            // Analog Tick-Mark Scrubber
            RetroDialScrubber(
                fraction = progressFraction,
                onSeekFraction = onSeekFraction,
                accent = accent,
                tickColor = subInk.copy(alpha = 0.55f),
            )
            Spacer(Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = formatRetroTime(position.positionMs),
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                    color = subInk,
                )
                Text(
                    text = formatRetroTime(durationMs),
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                    color = subInk,
                )
            }

            Spacer(Modifier.height(10.dp))

            // Bottom Hardware Utility Row (Like / Lyrics / Queue)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onToggleLike) {
                    Icon(
                        imageVector = if (likeStatus == LikeStatus.LIKE) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = "Like",
                        tint = if (likeStatus == LikeStatus.LIKE) accent else subInk,
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    RetroTabChip(
                        label = "LYRICS",
                        icon = Icons.Rounded.Lyrics,
                        selected = activeTab == RetroDeckTab.LYRICS,
                        accent = accent,
                        ink = ink,
                        bezel = bezel,
                        onClick = {
                            activeTab = if (activeTab == RetroDeckTab.LYRICS) RetroDeckTab.DECK else RetroDeckTab.LYRICS
                        },
                    )
                    RetroTabChip(
                        label = "QUEUE",
                        icon = Icons.AutoMirrored.Rounded.QueueMusic,
                        selected = activeTab == RetroDeckTab.QUEUE,
                        accent = accent,
                        ink = ink,
                        bezel = bezel,
                        onClick = {
                            activeTab = if (activeTab == RetroDeckTab.QUEUE) RetroDeckTab.DECK else RetroDeckTab.QUEUE
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun RetroCassetteWindow(
    song: Song,
    reelAngle: Float,
    accent: Color,
    bezel: Color,
    isDark: Boolean,
    ink: Color,
) {
    val shellBg = if (isDark) Color(0xFF1A1B1E) else Color(0xFFF3EFE6)
    Column(
        modifier = Modifier
            .fillMaxWidth(0.84f)
            .aspectRatio(0.72f)
            .clip(RoundedCornerShape(18.dp))
            .background(shellBg)
            .border(1.5.dp, bezel, RoundedCornerShape(18.dp))
            .padding(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        // Burnt-orange cassette label header bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(6.dp))
                .background(accent)
                .padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "SIDE A · C-60",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                ),
                color = Color.White,
            )
            Text(
                text = "HUSH",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Black,
                ),
                color = Color.White,
            )
        }

        // Recessed tape window with album cover + dual spinning spools
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(vertical = 12.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0xFF0E0F11))
                .border(1.dp, bezel, RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center,
        ) {
            AsyncImage(
                model = song.thumbnailUrl.artworkAt(PLAYER_ART_PX),
                contentDescription = song.title,
                contentScale = ContentScale.Crop,
                alpha = 0.45f,
                modifier = Modifier.fillMaxSize(),
            )
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.SpaceEvenly,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                CassetteSpool(angle = reelAngle)
                CassetteSpool(angle = reelAngle)
            }
        }

        // Bottom label strip
        Text(
            text = song.album?.takeIf { it.isNotBlank() } ?: "ANALOG PLAYBACK",
            style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
            color = ink.copy(alpha = 0.7f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun CassetteSpool(angle: Float) {
    Canvas(
        modifier = Modifier
            .size(54.dp)
            .rotate(angle),
    ) {
        drawCircle(
            color = Color(0xFF1E1F22),
            radius = size.minDimension / 2f,
        )
        drawCircle(
            color = Color.White.copy(alpha = 0.8f),
            radius = size.minDimension / 2f,
            style = Stroke(width = 2.5f),
        )
        drawCircle(
            color = Color(0xFF0C0D0F),
            radius = size.minDimension * 0.22f,
        )
        for (i in 0 until 3) {
            val rad = Math.toRadians((i * 120).toDouble())
            val start = Offset(
                center.x + (kotlin.math.cos(rad) * size.minDimension * 0.24f).toFloat(),
                center.y + (kotlin.math.sin(rad) * size.minDimension * 0.24f).toFloat(),
            )
            val end = Offset(
                center.x + (kotlin.math.cos(rad) * size.minDimension * 0.44f).toFloat(),
                center.y + (kotlin.math.sin(rad) * size.minDimension * 0.44f).toFloat(),
            )
            drawLine(Color.White.copy(alpha = 0.85f), start, end, strokeWidth = 3f)
        }
    }
}

@Composable
private fun RetroDialScrubber(
    fraction: Float,
    onSeekFraction: (Float) -> Unit,
    accent: Color,
    tickColor: Color,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(28.dp)
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    if (size.width > 0) {
                        onSeekFraction((offset.x / size.width.toFloat()).coerceIn(0f, 1f))
                    }
                }
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures { change, _ ->
                    change.consume()
                    if (size.width > 0) {
                        onSeekFraction((change.position.x / size.width.toFloat()).coerceIn(0f, 1f))
                    }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val ticks = 40
            val step = size.width / ticks
            for (i in 0..ticks) {
                val x = i * step
                val major = i % 5 == 0
                val h = if (major) size.height * 0.55f else size.height * 0.30f
                val top = (size.height - h) / 2f
                drawLine(
                    color = tickColor,
                    start = Offset(x, top),
                    end = Offset(x, top + h),
                    strokeWidth = if (major) 2f else 1.2f,
                )
            }
            val needleX = (fraction * size.width).coerceIn(0f, size.width)
            drawRoundRect(
                color = accent,
                topLeft = Offset((needleX - 3f).coerceIn(0f, size.width - 6f), 2f),
                size = Size(6f, size.height - 4f),
                cornerRadius = CornerRadius(3f, 3f),
            )
        }
    }
}

@Composable
private fun RetroTabChip(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    accent: Color,
    ink: Color,
    bezel: Color,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (selected) accent.copy(alpha = 0.18f) else Color.Transparent)
            .border(1.dp, if (selected) accent else bezel, RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (selected) accent else ink.copy(alpha = 0.75f),
            modifier = Modifier.size(15.dp),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
            ),
            color = if (selected) accent else ink.copy(alpha = 0.8f),
        )
    }
}

@Composable
private fun RetroLyricsPanel(
    lyrics: List<LyricLine>?,
    lyricsChecked: Boolean,
    positionMs: Long,
    ink: Color,
    subInk: Color,
    accent: Color,
    bezel: Color,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(16.dp))
            .background(Color.Black.copy(alpha = 0.22f))
            .border(1.dp, bezel, RoundedCornerShape(16.dp))
            .padding(16.dp),
        contentAlignment = Alignment.Center,
    ) {
        if (lyrics.isNullOrEmpty()) {
            Text(
                text = if (lyricsChecked) "No lyrics available for this tape." else "Loading lyrics...",
                style = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
                color = subInk,
            )
        } else {
            val activeIndex = lyrics.indexOfLast { it.timeMs <= positionMs }
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                itemsIndexed(lyrics) { idx, line ->
                    val isCurrent = idx == activeIndex
                    Text(
                        text = line.text,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
                        ),
                        color = if (isCurrent) accent else ink.copy(alpha = 0.65f),
                    )
                }
            }
        }
    }
}

@Composable
private fun RetroQueuePanel(
    queue: List<Song>,
    queueIndex: Int,
    onJumpTo: (Int) -> Unit,
    ink: Color,
    subInk: Color,
    accent: Color,
    bezel: Color,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(16.dp))
            .background(Color.Black.copy(alpha = 0.22f))
            .border(1.dp, bezel, RoundedCornerShape(16.dp))
            .padding(12.dp),
    ) {
        LazyColumn(modifier = Modifier.fillMaxSize()) {
            itemsIndexed(queue) { idx, track ->
                val isCurrent = idx == queueIndex
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onJumpTo(idx) }
                        .padding(vertical = 8.dp, horizontal = 6.dp),
                ) {
                    Text(
                        text = track.title,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                        ),
                        color = if (isCurrent) accent else ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = track.artist,
                        style = MaterialTheme.typography.bodySmall,
                        color = subInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (idx < queue.lastIndex) {
                    HorizontalDivider(color = bezel, thickness = 0.6.dp)
                }
            }
        }
    }
}

private fun formatRetroTime(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val min = totalSec / 60L
    val sec = totalSec % 60L
    return "$min:${sec.toString().padStart(2, '0')}"
}
