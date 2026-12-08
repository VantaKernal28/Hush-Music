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
import com.music.bitchord.data.settings.PlayerSettings
import com.music.bitchord.playback.PlaybackPosition
import com.music.bitchord.ui.theme.rememberArtworkColors
import kotlin.math.cos
import kotlin.math.sin

private const val REPEAT_ONE_MODE = 2

private enum class RetroDeckTab { DECK, LYRICS, QUEUE }

private enum class RetroHardwareDeck(val label: String) {
    TAPE("TAPE"),
    VINYL("VINYL"),
    REEL("REEL"),
}

/**
 * Retro Hardware Now Playing Deck with switchable physical hardware surfaces:
 * - TAPE: Brushed aluminum Walkman cassette deck with recessed tape window & specular glass sheen
 * - VINYL: Direct-drive turntable with concentric micro-grooves, spinning center art & moving tonearm
 * - REEL: Open-reel analog studio faceplate with dual 3-wing NAB hubs and waveform level ticks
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
    val vinylTint = artPalette.colors.firstOrNull()

    var selectedDeck by remember { mutableStateOf(RetroHardwareDeck.TAPE) }
    var activeTab by remember { mutableStateOf(RetroDeckTab.DECK) }

    val chassisTop = when {
        selectedDeck == RetroHardwareDeck.REEL -> if (isDark) Color(0xFF282522) else Color(0xFFE7E1D8)
        selectedDeck == RetroHardwareDeck.VINYL && vinylTint != null ->
            lerp(if (isDark) Color(0xFF222119) else Color(0xFFECE6D8), vinylTint, 0.24f)
        isDark -> Color(0xFF292B30)
        else -> Color(0xFFEAE5DC)
    }
    val chassisBottom = when {
        selectedDeck == RetroHardwareDeck.REEL -> if (isDark) Color(0xFF171513) else Color(0xFFD5CFC7)
        selectedDeck == RetroHardwareDeck.VINYL && vinylTint != null ->
            lerp(if (isDark) Color(0xFF12120E) else Color(0xFFD8D0BE), vinylTint, 0.16f)
        isDark -> Color(0xFF151619)
        else -> Color(0xFFD7CFC2)
    }
    val ink = if (isDark) Color(0xFFF0EBE2) else Color(0xFF1C1E22)
    val subInk = if (isDark) Color(0xFFA9A49A) else Color(0xFF565960)
    val accent = Color(0xFFD95B26)
    val bezel = if (isDark) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.14f)
    val keyBg = if (isDark) Color(0xFF33353C) else Color(0xFFF5F1E8)

    val safeDuration = durationMs.coerceAtLeast(1L)
    val progressFraction = (position.positionMs.toFloat() / safeDuration.toFloat()).coerceIn(0f, 1f)

    // Frame-paced continuous angle so pausing stops spindles cleanly where they sit instead of snapping to 0°
    var reelAngle by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(isPlaying, selectedDeck, reduceAnimation) {
        if (!isPlaying || reduceAnimation) return@LaunchedEffect
        val degPerSec = when (selectedDeck) {
            RetroHardwareDeck.VINYL -> 88f
            RetroHardwareDeck.TAPE -> 72f
            RetroHardwareDeck.REEL -> 64f
        }
        var lastNanos = withFrameNanos { it }
        while (true) {
            val now = withFrameNanos { it }
            val dtSec = ((now - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.1f)
            lastNanos = now
            reelAngle = (reelAngle + dtSec * degPerSec) % 360f
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(chassisTop, chassisBottom))),
    ) {
        // Brushed anodized aluminum vertical hairline striations + subtle chassis grain
        Canvas(modifier = Modifier.fillMaxSize()) {
            val lineCount = 48
            val stepX = size.width / lineCount
            for (i in 0 until lineCount) {
                val x = i * stepX
                drawLine(
                    color = if ((i and 1) == 0) Color.White.copy(alpha = 0.018f) else Color.Black.copy(alpha = 0.025f),
                    start = Offset(x, 0f),
                    end = Offset(x, size.height),
                    strokeWidth = 1.5f,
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
            // Top Chassis Bar with Hardware Deck Switcher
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

                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(keyBg.copy(alpha = 0.72f))
                        .border(1.dp, bezel, RoundedCornerShape(10.dp))
                        .padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    RetroHardwareDeck.entries.forEach { deck ->
                        val selected = deck == selectedDeck
                        Text(
                            text = deck.label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = FontFamily.Monospace,
                                fontSize = 10.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                letterSpacing = 0.8.sp,
                            ),
                            color = if (selected) Color.White else subInk,
                            modifier = Modifier
                                .clip(RoundedCornerShape(7.dp))
                                .background(if (selected) accent else Color.Transparent)
                                .clickable {
                                    selectedDeck = deck
                                    activeTab = RetroDeckTab.DECK
                                }
                                .padding(horizontal = 9.dp, vertical = 4.dp),
                        )
                    }
                }

                IconButton(onClick = onOpenMenu) {
                    Icon(
                        imageVector = Icons.Rounded.MoreHoriz,
                        contentDescription = "More",
                        tint = ink,
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            // Main Deck / Lyrics / Queue Viewport
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                AnimatedContent(
                    targetState = Pair(activeTab, selectedDeck),
                    transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(140)) },
                    label = "retroViewport",
                ) { (tab, deck) ->
                    when (tab) {
                        RetroDeckTab.DECK -> when (deck) {
                            RetroHardwareDeck.TAPE -> RetroCassetteWindow(
                                song = song,
                                reelAngle = reelAngle,
                                accent = accent,
                                bezel = bezel,
                                isDark = isDark,
                                ink = ink,
                            )
                            RetroHardwareDeck.VINYL -> RetroVinylTurntableWindow(
                                song = song,
                                platterAngle = reelAngle,
                                isPlaying = isPlaying,
                                bezel = bezel,
                                ink = ink,
                                reduceAnimation = reduceAnimation,
                            )
                            RetroHardwareDeck.REEL -> RetroReelDeckWindow(
                                song = song,
                                reelAngle = reelAngle,
                                progressFraction = progressFraction,
                                accent = accent,
                                bezel = bezel,
                                isDark = isDark,
                                ink = ink,
                                subInk = subInk,
                            )
                        }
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
private fun RetroCassetteWindow(
    song: Song,
    reelAngle: Float,
    accent: Color,
    bezel: Color,
    isDark: Boolean,
    ink: Color,
) {
    val shellBg = if (isDark) Color(0xFF1A1B1E) else Color(0xFFF3EFE6)
    Box(
        modifier = Modifier
            .fillMaxWidth(0.76f)
            .aspectRatio(0.68f)
            .clip(RoundedCornerShape(18.dp))
            .background(shellBg)
            .border(1.5.dp, bezel, RoundedCornerShape(18.dp)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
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

            // Recessed tape window with album cover + dual spinning hubs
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
                    alpha = 0.52f,
                    modifier = Modifier.fillMaxSize(),
                )
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.SpaceEvenly,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    TapeSpool(angle = reelAngle, radiusFraction = 1f)
                    TapeSpool(angle = reelAngle, radiusFraction = 1f)
                }
            }

            Text(
                text = song.artist.takeIf { it.isNotBlank() } ?: "ANALOG PLAYBACK",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                color = ink.copy(alpha = 0.72f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        // Specular diagonal glass reflection over the Walkman window
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.linearGradient(
                        0.0f to Color.Transparent,
                        0.38f to Color.White.copy(alpha = 0.04f),
                        0.45f to Color.White.copy(alpha = 0.14f),
                        0.52f to Color.White.copy(alpha = 0.03f),
                        1.0f to Color.Transparent,
                    ),
                ),
        )
    }
}

@Composable
private fun RetroVinylTurntableWindow(
    song: Song,
    platterAngle: Float,
    isPlaying: Boolean,
    bezel: Color,
    ink: Color,
    reduceAnimation: Boolean,
) {
    val armAngle by animateFloatAsState(
        targetValue = if (isPlaying) 24f else 4f,
        animationSpec = tween(durationMillis = if (reduceAnimation) 0 else 420),
        label = "tonearmSweep",
    )

    Box(
        modifier = Modifier
            .fillMaxWidth(0.92f)
            .aspectRatio(1f),
        contentAlignment = Alignment.Center,
    ) {
        // Spinning Vinyl Platter + Grooves + Center Artwork Label
        Box(
            modifier = Modifier
                .fillMaxSize(0.92f)
                .graphicsLayer { rotationZ = platterAngle }
                .clip(CircleShape)
                .background(Color(0xFF0A0B0D))
                .border(1.5.dp, Color.White.copy(alpha = 0.12f), CircleShape),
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
                // Brass center spindle dot
                Box(
                    modifier = Modifier
                        .size(14.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF141518))
                        .border(2.dp, Color(0xFFD0C7B5), CircleShape),
                )
            }
        }

        // Animated Metallic S-Arm & Cartridge (pivots from top-right platter base)
        Canvas(modifier = Modifier.fillMaxSize()) {
            val pivot = Offset(size.width * 0.86f, size.height * 0.16f)
            drawCircle(
                color = Color(0xFF1C1D22),
                radius = 22.dp.toPx(),
                center = pivot,
            )
            drawCircle(
                color = bezel,
                radius = 22.dp.toPx(),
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
                    style = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round),
                )
                drawRoundRect(
                    color = Color(0xFF141519),
                    topLeft = Offset(headTip.x - 9.dp.toPx(), headTip.y - 6.dp.toPx()),
                    size = Size(18.dp.toPx(), 24.dp.toPx()),
                    cornerRadius = CornerRadius(4.dp.toPx()),
                )
            }
        }
    }
}

@Composable
private fun RetroReelDeckWindow(
    song: Song,
    reelAngle: Float,
    progressFraction: Float,
    accent: Color,
    bezel: Color,
    isDark: Boolean,
    ink: Color,
    subInk: Color,
) {
    val faceplate = if (isDark) Color(0xFF1E1C1A) else Color(0xFFDFD9D0)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(faceplate)
            .border(1.dp, bezel, RoundedCornerShape(20.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Dual open-reel NAB aluminum tape hubs
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(116.dp)
                    .clip(CircleShape)
                    .background(if (isDark) Color(0xFF2E2B27) else Color(0xFFEBE6DD))
                    .border(1.dp, bezel, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                TapeSpool(angle = reelAngle, radiusFraction = 1.45f)
            }
            Box(
                modifier = Modifier
                    .size(116.dp)
                    .clip(CircleShape)
                    .background(if (isDark) Color(0xFF2E2B27) else Color(0xFFEBE6DD))
                    .border(1.dp, bezel, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                TapeSpool(angle = reelAngle, radiusFraction = 1.45f)
            }
        }

        // Studio VU Waveform Strip + Artwork Badge
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Color.Black.copy(alpha = if (isDark) 0.28f else 0.06f))
                .border(1.dp, bezel, RoundedCornerShape(10.dp))
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            AsyncImage(
                model = song.thumbnailUrl.artworkAt(PLAYER_ART_PX),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(6.dp)),
            )
            Canvas(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
            ) {
                val bars = 36
                val step = size.width / bars
                val midY = size.height / 2f
                val activeCutoff = (progressFraction * bars).toInt()
                for (i in 0 until bars) {
                    val phase = (i * 0.45f) + (reelAngle * 0.03f)
                    val amp = (0.28f + 0.65f * kotlin.math.abs(sin(phase))) * (size.height * 0.44f)
                    val x = i * step + step * 0.35f
                    drawLine(
                        color = if (i <= activeCutoff) accent else subInk.copy(alpha = 0.45f),
                        start = Offset(x, midY - amp),
                        end = Offset(x, midY + amp),
                        strokeWidth = (step * 0.45f).coerceAtLeast(2f),
                        cap = StrokeCap.Round,
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "OPEN-REEL STUDIO",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.9.sp,
                ),
                color = subInk,
            )
            Text(
                text = "ANALOG DIRECT",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                ),
                color = ink.copy(alpha = 0.8f),
            )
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
