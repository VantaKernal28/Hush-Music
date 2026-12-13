package com.music.bitchord.ui.player

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.rounded.Album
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.music.bitchord.data.lyrics.LyricLine
import com.music.bitchord.data.model.LikeStatus
import com.music.bitchord.data.model.PLAYER_ART_PX
import com.music.bitchord.data.model.Song
import com.music.bitchord.data.model.artworkAt
import com.music.bitchord.playback.PlaybackPosition
import kotlin.math.cos
import kotlin.math.sin

private const val REPEAT_ONE_MODE = 2

private enum class RetroDeckTab { DECK, LYRICS, QUEUE }

/**
 * Retro Hardware Now Playing Deck:
 * A single, unified Vinyl & Open-Reel hardware surface with zero mode switches:
 * - Song-artwork-reactive tonal gradient backdrop
 * - Dual open-reel 3-wing NAB tape hubs at the top
 * - Direct-drive spinning Vinyl turntable with center album label & articulated tonearm
 * - Precision 0..9 analog ruler scrubber & tactile mechanical transport keys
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
    val reduceAnimation by PlayerSettings.reduceAnimation.collectAsStateWithLifecycle()
    val artPalette = rememberArtworkColors(song.thumbnailUrl)
    val artPrimary = artPalette.colors.getOrNull(0)
    val artSecondary = artPalette.colors.getOrNull(1) ?: artPrimary

    var activeTab by remember { mutableStateOf(RetroDeckTab.DECK) }

    val baseTop = if (isDark) Color(0xFF1E1D1B) else Color(0xFFECE6DA)
    val baseBottom = if (isDark) Color(0xFF101012) else Color(0xFFD8D0C0)
    val chassisTop = if (artPrimary != null) {
        lerp(baseTop, artPrimary, if (isDark) 0.42f else 0.24f)
    } else {
        baseTop
    }
    val chassisMid = if (artSecondary != null) {
        lerp(if (isDark) Color(0xFF161514) else Color(0xFFE2DACB), artSecondary, if (isDark) 0.28f else 0.16f)
    } else {
        lerp(baseTop, baseBottom, 0.5f)
    }
    val chassisBottom = if (artPrimary != null) {
        lerp(baseBottom, artPrimary, if (isDark) 0.20f else 0.14f)
    } else {
        baseBottom
    }
    val ink = if (isDark) Color(0xFFF3EFE6) else Color(0xFF1A1B1E)
    val subInk = if (isDark) Color(0xFFB8B2A6) else Color(0xFF53565C)
    val accent = if (artSecondary != null && artSecondary.luminance() > 0.22f) {
        lerp(Color(0xFFD95B26), artSecondary, 0.35f)
    } else {
        Color(0xFFD95B26)
    }
    val bezel = if (isDark) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.14f)
    val keyBg = if (isDark) Color(0xFF2B2C32).copy(alpha = 0.88f) else Color(0xFFF5F1E8).copy(alpha = 0.92f)

    val safeDuration = durationMs.coerceAtLeast(1L)
    val progressFraction = (position.positionMs.toFloat() / safeDuration.toFloat()).coerceIn(0f, 1f)

    // Frame-paced continuous angle so pausing stops turntable & reels cleanly where they sit
    var reelAngle by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(isPlaying, reduceAnimation) {
        if (!isPlaying || reduceAnimation) return@LaunchedEffect
        var lastNanos = withFrameNanos { it }
        while (true) {
            val now = withFrameNanos { it }
            val dtSec = ((now - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.1f)
            lastNanos = now
            reelAngle = (reelAngle + dtSec * 72f) % 360f
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(chassisTop, chassisMid, chassisBottom))),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 22.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Clean Minimal Hardware Header (No mode switcher)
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
                    text = if (isPlaying) "33⅓ RPM · ANALOG" else "STANDBY",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = FontFamily.Monospace,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.2.sp,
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

            Spacer(Modifier.height(6.dp))

            // Main Vinyl & Reel Viewport / Lyrics / Queue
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
                        RetroDeckTab.DECK -> RetroVinylAndReelStage(
                            song = song,
                            reelAngle = reelAngle,
                            isPlaying = isPlaying,
                            bezel = bezel,
                            ink = ink,
                            subInk = subInk,
                            isDark = isDark,
                            reduceAnimation = reduceAnimation,
                        )
                        RetroDeckTab.LYRICS -> RetroLyricsPanel(
                            lyrics = lyrics,
                            lyricsChecked = lyricsChecked,
                            positionMs = position.positionMs,
                            ink = ink,
                            subInk = subInk,
                            accent = accent,
                            bezel = bezel,
                        )
                        RetroDeckTab.QUEUE -> RetroQueuePanel(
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

            Spacer(Modifier.height(14.dp))

            // Tactile Mechanical Transport Keys (|< , Play/Pause , >|)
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
                            .size(width = 60.dp, height = 46.dp)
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
                            .size(width = 80.dp, height = 46.dp)
                            .background(if (isPlaying) accent.copy(alpha = 0.18f) else Color.Transparent)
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
                            .size(width = 60.dp, height = 46.dp)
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
                        imageVector = if (repeatMode == REPEAT_ONE_MODE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                        contentDescription = "Repeat",
                        tint = if (repeatMode != 0) accent else subInk,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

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

            Spacer(Modifier.height(12.dp))

            // Analog Ruler Tick Scrubber (0..9 scale + orange cursor)
            RetroDialScrubber(
                fraction = progressFraction,
                onSeekFraction = onSeekFraction,
                accent = accent,
                tickColor = subInk.copy(alpha = 0.65f),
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

            Spacer(Modifier.height(8.dp))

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
private fun RetroVinylAndReelStage(
    song: Song,
    reelAngle: Float,
    isPlaying: Boolean,
    bezel: Color,
    ink: Color,
    subInk: Color,
    isDark: Boolean,
    reduceAnimation: Boolean,
) {
    val armAngle by animateFloatAsState(
        targetValue = if (isPlaying) 24f else 4f,
        animationSpec = tween(durationMillis = if (reduceAnimation) 0 else 420),
        label = "tonearmSweep",
    )

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceEvenly,
    ) {
        // Dual open-reel NAB hubs (Dieter Rams / Music OS geometric style)
        Row(
            modifier = Modifier
                .fillMaxWidth(0.76f)
                .clip(RoundedCornerShape(14.dp))
                .background(if (isDark) Color.Black.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.35f))
                .border(0.85.dp, bezel, RoundedCornerShape(14.dp))
                .padding(horizontal = 18.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(if (isDark) Color(0xFF232220) else Color(0xFFE5DFD3))
                    .border(1.dp, bezel, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                TapeSpool(angle = reelAngle, radiusFraction = 0.92f)
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "REEL",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = FontFamily.Monospace,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.4.sp,
                    ),
                    color = subInk,
                )
                Spacer(Modifier.height(4.dp))
                Box(
                    modifier = Modifier
                        .width(34.dp)
                        .height(1.5.dp)
                        .background(bezel),
                )
            }
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(if (isDark) Color(0xFF232220) else Color(0xFFE5DFD3))
                    .border(1.dp, bezel, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                TapeSpool(angle = reelAngle, radiusFraction = 0.92f)
            }
        }

        // Hero Vinyl Turntable + Metallic Tonearm
        Box(
            modifier = Modifier
                .weight(1f, fill = false)
                .fillMaxWidth(0.84f)
                .aspectRatio(1f),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize(0.92f)
                    .graphicsLayer { rotationZ = reelAngle }
                    .clip(CircleShape)
                    .background(Color(0xFF0A0B0D))
                    .border(1.5.dp, Color.White.copy(alpha = 0.14f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val maxR = size.minDimension / 2f
                    for (ring in 1..14) {
                        val r = maxR * (0.48f + ring * 0.035f)
                        if (r < maxR * 0.96f) {
                            drawCircle(
                                color = Color.White.copy(alpha = if (ring % 3 == 0) 0.08f else 0.035f),
                                radius = r,
                                style = Stroke(width = 1.2f),
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize(0.45f)
                        .clip(CircleShape)
                        .border(2.dp, Color(0xFF1B1C20), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    AsyncImage(
                        model = song.thumbnailUrl.artworkAt(PLAYER_ART_PX),
                        contentDescription = song.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                    if (song.thumbnailUrl.isNullOrBlank()) {
                        Icon(
                            imageVector = Icons.Rounded.Album,
                            contentDescription = null,
                            tint = ink.copy(alpha = 0.5f),
                            modifier = Modifier.size(48.dp),
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(14.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF141518))
                            .border(2.dp, Color(0xFFD0C7B5), CircleShape),
                    )
                }
            }

            // Articulated Metallic S-Arm & Cartridge
            Canvas(modifier = Modifier.fillMaxSize()) {
                val pivot = Offset(size.width * 0.86f, size.height * 0.16f)
                drawCircle(
                    color = Color(0xFF1C1D22),
                    radius = 20.dp.toPx(),
                    center = pivot,
                )
                drawCircle(
                    color = bezel,
                    radius = 20.dp.toPx(),
                    center = pivot,
                    style = Stroke(width = 1.5.dp.toPx()),
                )
                rotate(degrees = armAngle, pivot = pivot) {
                    val armLen = size.height * 0.52f
                    val headTip = Offset(pivot.x - armLen * 0.28f, pivot.y + armLen)
                    val elbow = Offset(pivot.x - armLen * 0.06f, pivot.y + armLen * 0.62f)
                    val armPath = Path().apply {
                        moveTo(pivot.x, pivot.y)
                        lineTo(elbow.x, elbow.y)
                        lineTo(headTip.x, headTip.y)
                    }
                    drawPath(
                        path = armPath,
                        color = Color(0xFFC8CCD4),
                        style = Stroke(width = 4.5.dp.toPx(), cap = StrokeCap.Round),
                    )
                    drawRoundRect(
                        color = Color(0xFF141519),
                        topLeft = Offset(headTip.x - 8.dp.toPx(), headTip.y - 5.dp.toPx()),
                        size = Size(16.dp.toPx(), 22.dp.toPx()),
                        cornerRadius = CornerRadius(4.dp.toPx()),
                    )
                }
            }
        }
    }
}

@Composable
private fun TapeSpool(
    angle: Float,
    radiusFraction: Float = 1f,
) {
    val sizeDp = (52f * radiusFraction).dp
    Canvas(
        modifier = Modifier
            .size(sizeDp)
            .graphicsLayer { rotationZ = angle },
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
                center.x + (cos(rad) * size.minDimension * 0.24f).toFloat(),
                center.y + (sin(rad) * size.minDimension * 0.24f).toFloat(),
            )
            val end = Offset(
                center.x + (cos(rad) * size.minDimension * 0.44f).toFloat(),
                center.y + (sin(rad) * size.minDimension * 0.44f).toFloat(),
            )
            drawLine(Color.White.copy(alpha = 0.85f), start, end, strokeWidth = 3.2f)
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
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            for (digit in 0..9) {
                Text(
                    text = digit.toString(),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = FontFamily.Monospace,
                        fontSize = 9.sp,
                    ),
                    color = tickColor,
                )
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(24.dp)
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
                val ticks = 45
                val step = size.width / ticks
                for (i in 0..ticks) {
                    val x = i * step
                    val major = i % 5 == 0
                    val h = if (major) size.height * 0.56f else size.height * 0.30f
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
