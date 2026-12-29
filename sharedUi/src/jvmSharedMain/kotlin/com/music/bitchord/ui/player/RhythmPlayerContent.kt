package com.music.bitchord.ui.player

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.foundation.Image
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.platform.LocalHapticFeedback
import com.music.bitchord.ui.components.ArtworkAmbientBackdrop
import com.music.bitchord.ui.components.expressive.expressiveSquish
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.animation.core.Spring
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.material3.Surface
import com.music.bitchord.data.lyrics.LyricsSource
import com.music.bitchord.sharedui.resources.Res
import com.music.bitchord.sharedui.resources.lyrics_loading_lines
import com.music.bitchord.sharedui.resources.lyrics_not_available
import com.music.bitchord.ui.components.expressive.M3EShapes
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringArrayResource
import org.jetbrains.compose.resources.stringResource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Speaker
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.music.bitchord.data.settings.ProgressLineStyle
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.music.bitchord.data.lyrics.LyricLine
import com.music.bitchord.data.model.LikeStatus
import com.music.bitchord.data.model.Song
import com.music.bitchord.playback.PlaybackPosition
import com.music.bitchord.ui.icons.BitChordIcons
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.BluetoothAudio
import androidx.compose.material.icons.rounded.Cast
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Usb
import androidx.compose.material.icons.rounded.VideoSettings
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.runtime.mutableIntStateOf
import com.music.bitchord.playback.EqLayout
import com.music.bitchord.playback.EqualizerPreset
import com.music.bitchord.ui.components.expressive.ExpressiveMotion
import kotlin.math.roundToInt
import com.music.bitchord.ui.haptics.rememberHaptics
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import kotlinx.coroutines.delay

/**
 * Material 3 Expressive Player Content:
 * - Rotating Material 3 Expressive artwork shape (260dp–280dp) with edge-to-edge upright crop
 * - Song poster-derived vibrant accent color for active lyrics & highlights with WCAG contrast
 * - Liquid Glass synced LyricsPanel choreography (spring scroll, blur falloff, word glow)
 * - Straight default seekbar + audio specs badge + equal-height transport controls
 */
@Composable
fun RhythmPlayerContent(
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
    queue: List<Song> = emptyList(),
    queueIndex: Int = 0,
    repeatMode: Int = 0,
    shuffleEnabled: Boolean = false,
    onToggleShuffle: () -> Unit = {},
    onCycleRepeat: () -> Unit = {},
    onJumpTo: (Int) -> Unit = {},
    onRemoveFromQueue: (Int) -> Unit = {},
    onClearQueue: () -> Unit = {},
    onOpenMenu: () -> Unit = {},
    onOpenAlbum: () -> Unit = {},
    onOpenArtist: () -> Unit = {},
    lyrics: List<LyricLine>? = null,
    lyricsSource: LyricsSource? = null,
    lyricsUnavailable: Boolean = false,
    onOpenLyricsProviders: () -> Unit = {},
    onOpenVideoQuality: () -> Unit = {},
    onOpenAudioPipeline: () -> Unit = {},
    onOpenCast: () -> Unit = {},
    onDismiss: () -> Unit = {},
    onOpenMixer: (() -> Unit)? = null,
    onShareLyrics: ((LyricsShareRequest) -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val fallbackAccent = MaterialTheme.colorScheme.primary

    var isScrubbing by remember { mutableStateOf(false) }
    var scrubProgress by remember { mutableFloatStateOf(0f) }

    val currentProgress = if (isScrubbing) {
        scrubProgress
    } else {
        if (durationMs > 0L) (position.positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f
    }

    val progressLineStyle by PlayerSettings.progressLineStyle.collectAsStateWithLifecycle()
    val beatImpulseEnabled by PlayerSettings.beatImpulse.collectAsStateWithLifecycle()
    val liveSongGradientEnabled by PlayerSettings.liveSongColorGradient.collectAsStateWithLifecycle()
    val hideSongStatus by PlayerSettings.hideSongStatus.collectAsStateWithLifecycle()
    val hideVolumeBar by PlayerSettings.hideVolumeBar.collectAsStateWithLifecycle()

    // Palette extraction for rich multi-stop ambient gradient & poster-matched lyric highlight
    val artPalette = rememberArtworkColors(song.thumbnailUrl)
    val paletteDominant = artPalette.colors.getOrNull(0) ?: fallbackAccent
    val paletteVibrant = artPalette.colors.getOrNull(1) ?: paletteDominant
    val paletteAmbient = artPalette.colors.getOrNull(2) ?: paletteDominant

    val posterAccent = remember(paletteVibrant, paletteDominant, fallbackAccent, liveSongGradientEnabled, isDark) {
        val raw = if (liveSongGradientEnabled) {
            if (paletteVibrant.luminance() > 0.12f) paletteVibrant else paletteDominant
        } else {
            fallbackAccent
        }
        val lum = raw.luminance()
        if (isDark) {
            when {
                lum < 0.42f -> lerp(raw, Color.White, ((0.52f - lum) / 0.52f).coerceIn(0.25f, 0.72f))
                else -> raw
            }
        } else {
            when {
                lum > 0.36f -> lerp(raw, Color(0xFF141418), ((lum - 0.25f) / 0.75f).coerceIn(0.30f, 0.70f))
                else -> raw
            }
        }
    }

    val primaryAccent = posterAccent
    val isAccentLight = primaryAccent.luminance() > 0.45f
    val titleColor = if (isDark) Color.White else Color(0xFF121215)
    val textSubColor = if (isDark) Color.White.copy(alpha = 0.72f) else Color(0xFF4C4C56)
    val timeColor = if (isDark) Color.White.copy(alpha = 0.65f) else Color(0xFF6B6B78)
    val iconTint = if (isDark) Color.White else Color(0xFF121215)
    val playBtnContainer = primaryAccent
    val playBtnContent = if (isAccentLight) Color(0xFF092015) else Color.White
    val controlGlass = if (isDark) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.08f)
    val dockGlass = if (isDark) Color.White.copy(alpha = 0.12f) else Color.Black.copy(alpha = 0.06f)
    val activeDockContainer = primaryAccent
    val activeDockContent = playBtnContent
    val isAmoled = isDark && MaterialTheme.colorScheme.background == Color.Black
    val accentBg = primaryAccent
    val accentFg = playBtnContent
    val sheetBg = if (isAmoled) Color.Black else if (isDark) Color(0xFF141418) else Color(0xFFF4F3F7)
    val sheetCardBg = if (isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.05f)
    val sheetPillBg = if (isDark) Color.White.copy(alpha = 0.12f) else Color.Black.copy(alpha = 0.06f)
    val sheetHandle = if (isDark) Color.White.copy(alpha = 0.35f) else Color.Black.copy(alpha = 0.20f)
    val abLoopStartMs by PlayerPlatform.host.abLoopStartMs.collectAsStateWithLifecycle()
    val abLoopEndMs by PlayerPlatform.host.abLoopEndMs.collectAsStateWithLifecycle()
    val abLoopTrackId by PlayerPlatform.host.abLoopTrackId.collectAsStateWithLifecycle()
    val abActiveForTrack = abLoopTrackId == song.videoId && (abLoopStartMs != null || abLoopEndMs != null)

    val playerArtShapeName by PlayerSettings.expressivePlayerArtShape.collectAsStateWithLifecycle()
    val isFullScreenPoster = false
    val albumShape = remember(playerArtShapeName) {
        M3EShapes.fromName(playerArtShapeName)
    }
    val albumRotational = remember(playerArtShapeName) {
        M3EShapes.isRotationalName(playerArtShapeName)
    }
    val reduceAnimation by PlayerSettings.reduceAnimation.collectAsStateWithLifecycle()
    val pauseShrinkScale by animateFloatAsState(
        targetValue = if (isPlaying || reduceAnimation) 1f else 0.94f,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow),
        label = "rhythmPauseShrink",
    )

    // True Beat-Spike Energy Detection: smoother spring curve (1.0f -> 1.045f)
    // and beat-synced outer shape rotation while the artwork inside stays upright at 0°.
    val beatTimestamp by AudioBeatDetector.beatTimestamp.collectAsStateWithLifecycle()
    val beatEnergy by AudioBeatDetector.beatEnergy.collectAsStateWithLifecycle()
    val beatAnim = remember { Animatable(1.0f) }
    val shapeBeatSpin = remember { Animatable(0f) }
    var shapeOrbitalDeg by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(isPlaying, albumRotational, reduceAnimation) {
        if (!isPlaying || !albumRotational || reduceAnimation) return@LaunchedEffect
        while (true) {
            kotlinx.coroutines.delay(16L)
            shapeOrbitalDeg = (shapeOrbitalDeg + 0.14f) % 360f
        }
    }

    LaunchedEffect(beatTimestamp, reduceAnimation) {
        if (reduceAnimation) {
            beatAnim.snapTo(1f)
            return@LaunchedEffect
        }
        if (beatTimestamp > 0L && isPlaying && (beatImpulseEnabled || albumRotational)) {
            // Compensate for ExoPlayer -> AudioTrack hardware buffer latency (~105ms)
            // so the visual pulse & outer shape rotation lock onto the audible kick.
            kotlinx.coroutines.delay(105L)
            val energy = beatEnergy.coerceIn(0.45f, 1.0f)
            if (beatImpulseEnabled) {
                launch {
                    val targetScale = 1.0f + 0.042f * energy
                    beatAnim.animateTo(
                        targetValue = targetScale,
                        animationSpec = spring(
                            dampingRatio = 1.0f,
                            stiffness = 2400f,
                        ),
                    )
                    beatAnim.animateTo(
                        targetValue = 1.0f,
                        animationSpec = spring(
                            dampingRatio = 0.72f,
                            stiffness = 260f,
                        ),
                    )
                }
            }
            if (albumRotational) {
                launch {
                    val kickDeg = 14f + 18f * energy
                    shapeBeatSpin.animateTo(
                        targetValue = shapeBeatSpin.targetValue + kickDeg,
                        animationSpec = spring(
                            dampingRatio = 0.66f,
                            stiffness = 240f,
                        ),
                    )
                }
            }
        }
    }

    val effectiveArtScale = if (isPlaying && beatImpulseEnabled && !reduceAnimation) beatAnim.value else 1.0f
    val shapeRotationDeg = if (albumRotational && !reduceAnimation) {
        (shapeOrbitalDeg + shapeBeatSpin.value) % 360f
    } else {
        0f
    }
    val displayAlbumShape = if (albumRotational && !reduceAnimation) {
        M3EShapes.rotatingFromName(playerArtShapeName, shapeRotationDeg)
    } else {
        albumShape
    }

    // Modal sheet visibility states
    val playerHaze = remember { HazeState() }
    var showInlineLyrics by remember { mutableStateOf(false) }
    var showQueueSheet by remember { mutableStateOf(false) }
    var showAudioSheet by remember { mutableStateOf(false) }
    var showMoreSheet by remember { mutableStateOf(false) }
    var showEditControlsCard by remember { mutableStateOf(false) }
    var showEqualizerCard by remember { mutableStateOf(false) }
    var showSleepTimerCard by remember { mutableStateOf(false) }
    var showSongInfoCard by remember { mutableStateOf(false) }

    val lyricHaptics = rememberHaptics()
    val lyricsLoadingLines = stringArrayResource(Res.array.lyrics_loading_lines)
    val lyricsLoadingText = remember(song.videoId) { lyricsLoadingLines.randomOrNull() ?: "Loading lyrics…" }
    val lyricsTranslation = rememberLyricsTranslation(
        trackId = song.videoId,
        lyrics = lyrics,
        lyricsSource = lyricsSource,
        lyricsUnavailable = lyricsUnavailable,
        loadingText = lyricsLoadingText,
        haptics = lyricHaptics,
    )
    val canShareLyrics = onShareLyrics != null && lyricsShareAvailable && !lyrics.isNullOrEmpty()
    val lyricPicker = rememberLyricsPicker(
        song = song,
        lines = lyrics,
        subLines = lyricsTranslation.subLines,
        artworkUrl = song.thumbnailUrl,
        haptics = lyricHaptics,
        onCard = { req -> onShareLyrics?.invoke(req) },
    )
    val openQuickLyricsShare: () -> Unit = {
        val raw = lyrics.orEmpty()
        val subs = lyricsTranslation.subLines
        if (raw.isNotEmpty() && onShareLyrics != null) {
            val allShareLines = raw.mapIndexed { idx, line ->
                LyricsShareLine(text = line.text, subText = subs?.getOrNull(idx)?.text)
            }
            val posMs = position.positionMs
            val activeIdx = raw.indexOfLast { it.timeMs <= posMs }.coerceAtLeast(0)
            val endIdx = (activeIdx + 3).coerceAtMost(raw.lastIndex)
            val rangeIndices = (activeIdx..endIdx).filter { raw[it].text.isNotBlank() }
            val picked = rangeIndices.map { allShareLines[it] }.ifEmpty {
                allShareLines.filter { it.text.isNotBlank() }.take(4)
            }
            if (picked.isNotEmpty()) {
                onShareLyrics.invoke(
                    LyricsShareRequest(
                        song = song,
                        artworkUrl = song.thumbnailUrl,
                        lines = picked,
                        allLines = allShareLines,
                        selectedIndices = rangeIndices,
                    ),
                )
            }
        }
    }

    val gradientTop = remember(paletteDominant, paletteVibrant, liveSongGradientEnabled, isDark, isAmoled) {
        if (!liveSongGradientEnabled) {
            if (isAmoled) Color.Black else if (isDark) Color(0xFF141418) else Color(0xFFF6F5F9)
        } else if (isDark) {
            lerp(if (isAmoled) Color.Black else Color(0xFF101116), paletteVibrant, if (isAmoled) 0.34f else 0.44f)
        } else {
            lerp(Color(0xFFF7F6FA), paletteVibrant, 0.24f)
        }
    }
    val gradientMid = remember(paletteDominant, paletteAmbient, liveSongGradientEnabled, isDark, isAmoled) {
        if (!liveSongGradientEnabled) {
            if (isAmoled) Color.Black else if (isDark) Color(0xFF0E0E12) else Color(0xFFEEEBF4)
        } else if (isDark) {
            lerp(if (isAmoled) Color.Black else Color(0xFF0C0D11), paletteDominant, if (isAmoled) 0.24f else 0.36f)
        } else {
            lerp(Color(0xFFF1EFF7), paletteDominant, 0.18f)
        }
    }
    val gradientBottom = remember(paletteAmbient, paletteDominant, liveSongGradientEnabled, isDark, isAmoled) {
        if (!liveSongGradientEnabled) {
            if (isAmoled) Color.Black else if (isDark) Color(0xFF0A0A0D) else Color(0xFFE7E4EE)
        } else if (isDark) {
            lerp(if (isAmoled) Color.Black else Color(0xFF08090C), paletteAmbient, if (isAmoled) 0.16f else 0.28f)
        } else {
            lerp(Color(0xFFEBE8F2), paletteAmbient, 0.14f)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(gradientTop, gradientMid, gradientBottom))),
    ) {
        if (isFullScreenPoster && !showInlineLyrics && !song.thumbnailUrl.isNullOrBlank()) {
            // Full-screen edge-to-edge poster canvas fading into controls (like Liquid Glass hero)
            AsyncImage(
                model = song.thumbnailUrl,
                contentDescription = song.title,
                contentScale = ContentScale.Crop,
                alignment = Alignment.TopCenter,
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.70f)
                    .align(Alignment.TopCenter),
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.0f to Color.Black.copy(alpha = 0.24f),
                            0.36f to Color.Transparent,
                            0.56f to gradientMid.copy(alpha = 0.72f),
                            0.74f to gradientBottom.copy(alpha = 0.96f),
                            1.0f to gradientBottom,
                        ),
                    ),
            )
        } else if (liveSongGradientEnabled && !song.thumbnailUrl.isNullOrBlank()) {
            ArtworkAmbientBackdrop(
                primaryColor = paletteVibrant,
                secondaryColor = paletteDominant,
                washColor = gradientBottom,
                isDark = isDark,
                isPlaying = isPlaying && !reduceAnimation,
                modifier = Modifier.fillMaxSize(),
            )
            // Use the 128px CPU-preblurred cached bitmap so frame animations never pay for a live 72dp RenderEffect blur.
            val blurredBg = rememberFullArtworkBlurImage(imageUrl = song.thumbnailUrl)
            if (blurredBg != null) {
                Image(
                    painter = remember(blurredBg) { BitmapPainter(blurredBg) },
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer { alpha = if (isDark) 0.30f else 0.18f },
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                gradientTop.copy(alpha = if (isDark) 0.56f else 0.62f),
                                gradientMid.copy(alpha = if (isDark) 0.68f else 0.72f),
                                gradientBottom.copy(alpha = if (isDark) 0.86f else 0.84f),
                            ),
                        ),
                    ),
            )
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .hazeSource(state = playerHaze),
        ) {
        val pulseAlpha = if (isPlaying && beatImpulseEnabled) ((beatAnim.value - 1.0f) * 2.5f).coerceIn(0f, 1f) else 0f
        val gradientRadius = 900f * effectiveArtScale
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            paletteVibrant.copy(alpha = if (isDark) (0.24f + pulseAlpha * 0.16f) else (0.14f + pulseAlpha * 0.10f)),
                            paletteDominant.copy(alpha = if (isDark) (0.12f + pulseAlpha * 0.10f) else (0.06f + pulseAlpha * 0.06f)),
                            Color.Transparent,
                        ),
                        radius = gradientRadius,
                    )
                ),
        )

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .displayCutoutPadding(),
        ) {
            val availableHeight = maxHeight
            val isLandscape = maxWidth > maxHeight
            val isCompactHeight = availableHeight < 680.dp
            val artSize = (maxWidth * 0.82f).coerceIn(250.dp, if (isCompactHeight) 250.dp else 280.dp)

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = if (isLandscape) 16.dp else 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = if (isLandscape) Arrangement.Top else Arrangement.SpaceBetween,
            ) {
                // Top Header: Rhythm-style Drag Handle & Grouped Action Bar
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    // Rhythm Drag Handle Pill
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp, bottom = 6.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.72f),
                            shape = CircleShape,
                            modifier = Modifier
                                .size(width = 32.dp, height = 4.dp)
                                .clickable(onClick = onDismiss),
                        ) {}
                    }

                    // Rhythm Grouped Top Action Bar (Collapse | Device/Output | Queue | Lyrics | More)
                    val barContainer = MaterialTheme.colorScheme.surfaceContainerHigh
                    val barContent = MaterialTheme.colorScheme.onSurface
                    val activeBarContainer = MaterialTheme.colorScheme.primaryContainer
                    val activeBarContent = MaterialTheme.colorScheme.onPrimaryContainer
                    val queueSummary = if (queue.isNotEmpty()) "${(queueIndex + 1).coerceAtLeast(1)}/${queue.size}" else "Queue"

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        // Left: Collapse Pill
                        Box(
                            modifier = Modifier
                                .size(width = 46.dp, height = 44.dp)
                                .clip(RoundedCornerShape(topStart = 22.dp, bottomStart = 22.dp, topEnd = 8.dp, bottomEnd = 8.dp))
                                .background(barContainer)
                                .clickable(onClick = onDismiss),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.KeyboardArrowDown,
                                contentDescription = "Collapse",
                                tint = barContent,
                                modifier = Modifier.size(24.dp),
                            )
                        }

                        // Output / Device
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (showAudioSheet) activeBarContainer else barContainer)
                                .clickable { showAudioSheet = true }
                                .padding(horizontal = 10.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Speaker,
                                contentDescription = "Output",
                                tint = if (showAudioSheet) activeBarContent else barContent,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Output",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = if (showAudioSheet) activeBarContent else barContent,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

                        // Queue
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (showQueueSheet) activeBarContainer else barContainer)
                                .clickable { showQueueSheet = true }
                                .padding(horizontal = 10.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = BitChordIcons.Queue,
                                contentDescription = "Queue",
                                tint = if (showQueueSheet) activeBarContent else barContent,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = queueSummary,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = if (showQueueSheet) activeBarContent else barContent,
                                maxLines = 1,
                            )
                        }

                        // Lyrics
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (showInlineLyrics) activeBarContainer else barContainer)
                                .clickable { showInlineLyrics = !showInlineLyrics }
                                .padding(horizontal = 10.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = BitChordIcons.LyricsQuote,
                                contentDescription = "Lyrics",
                                tint = if (showInlineLyrics) activeBarContent else barContent,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = "Lyrics",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = if (showInlineLyrics) activeBarContent else barContent,
                                maxLines = 1,
                            )
                        }

                        // More Options Pill
                        Box(
                            modifier = Modifier
                                .size(width = 46.dp, height = 44.dp)
                                .clip(RoundedCornerShape(topStart = 8.dp, bottomStart = 8.dp, topEnd = 22.dp, bottomEnd = 22.dp))
                                .background(if (showMoreSheet) activeBarContainer else barContainer)
                                .clickable { showMoreSheet = true },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MoreVert,
                                contentDescription = "More",
                                tint = if (showMoreSheet) activeBarContent else barContent,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }

                if (isLandscape) {
                    // Landscape 2-Pane Horizontal Split
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .padding(top = 4.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        // Left Pane: 46% Width (Centerpiece Rotating M3E Artwork Shape or Synced Lyrics)
                        Box(
                            modifier = Modifier
                                .weight(0.46f)
                                .fillMaxHeight(),
                            contentAlignment = Alignment.Center,
                        ) {
                            AnimatedContent(
                                targetState = showInlineLyrics,
                                transitionSpec = {
                                    (fadeIn(tween(260)) + scaleIn(initialScale = 0.94f, animationSpec = tween(260))) togetherWith
                                        (fadeOut(tween(180)) + scaleOut(targetScale = 0.94f, animationSpec = tween(180)))
                                },
                                label = "landscapeCoverLyrics",
                            ) { showingLyrics ->
                                if (!showingLyrics) {
                                    val landscapeArtSize = (availableHeight * 0.70f).coerceIn(160.dp, 280.dp)
                                    Box(
                                        modifier = Modifier
                                            .size(landscapeArtSize)
                                            .graphicsLayer {
                                                scaleX = effectiveArtScale
                                                scaleY = effectiveArtScale
                                            }
                                            .clip(displayAlbumShape)
                                            .background(if (isDark) Color(0xFF242428) else Color(0xFFE2E0E6))
                                            .border(1.5.dp, Color.White.copy(alpha = 0.12f), displayAlbumShape)
                                            .clickable { showInlineLyrics = true },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        AsyncImage(
                                            model = song.thumbnailUrl,
                                            contentDescription = song.title,
                                            contentScale = ContentScale.Crop,
                                            alignment = Alignment.Center,
                                            modifier = Modifier.fillMaxSize(),
                                        )
                                    }
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .lyricsPinchToCover(enabled = showInlineLyrics) {
                                                showInlineLyrics = false
                                            },
                                    ) {
                                        LyricsTranslationMotion(
                                            trigger = lyricsTranslation.transition,
                                            reduceMotion = lyricsTranslation.reduceMotion,
                                            modifier = Modifier.fillMaxSize(),
                                        ) { particleProgress ->
                                            LyricsPanel(
                                                lines = lyrics.orEmpty(),
                                                subLines = lyricsTranslation.subLines,
                                                trackKey = song.videoId,
                                                playhead = rememberLyricPlayhead(position),
                                                looking = !lyricsUnavailable && lyrics == null,
                                                isPlaying = isPlaying,
                                                onSeekToLine = { ms ->
                                                    if (durationMs > 0L) {
                                                        onSeekFraction((ms.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f))
                                                    }
                                                },
                                                controlsOpen = true,
                                                onRevealControls = {},
                                                onHideControls = {},
                                                translationProgress = particleProgress,
                                                canPick = canShareLyrics,
                                                picking = lyricPicker.picking,
                                                picked = lyricPicker.picks,
                                                onPickLine = lyricPicker.pick,
                                                onTogglePick = lyricPicker.toggle,
                                                centerFocus = true,
                                                activeColor = primaryAccent,
                                                inactiveColor = if (isDark) Color.White else Color(0xFF1C1C22),
                                                modifier = Modifier.fillMaxSize(),
                                            )
                                        }
                                        Row(
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .padding(4.dp),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            RomanizationToggleButton(
                                                state = lyricsTranslation.romanizationState,
                                                showingRomanization = lyricsTranslation.showingRomanization,
                                                enabled = !lyrics.isNullOrEmpty(),
                                                onClick = lyricsTranslation.toggleRomanization,
                                            )
                                            TranslationToggleButton(
                                                state = lyricsTranslation.translationState,
                                                showingTranslation = lyricsTranslation.showingTranslation,
                                                enabled = !lyrics.isNullOrEmpty(),
                                                onClick = lyricsTranslation.toggleTranslation,
                                            )
                                            if (canShareLyrics && !lyricPicker.picking) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(34.dp)
                                                        .clip(CircleShape)
                                                        .background(controlGlass)
                                                        .clickable { openQuickLyricsShare() },
                                                    contentAlignment = Alignment.Center,
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.IosShare,
                                                        contentDescription = "Share Lyrics Card",
                                                        tint = iconTint,
                                                        modifier = Modifier.size(16.dp),
                                                    )
                                                }
                                            }
                                        }
                                        if (lyricPicker.picking) {
                                            LyricsPickBar(
                                                shareEnabled = lyricPicker.picks.isNotEmpty() && !lyricPicker.overBudget,
                                                onCancel = lyricPicker.cancel,
                                                onShare = lyricPicker.share,
                                                modifier = Modifier.align(Alignment.BottomCenter),
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Right Pane: 54% Width (Title, Clickable Artist, Seekbar, Transport, Dock)
                        Column(
                            modifier = Modifier
                                .weight(0.54f)
                                .fillMaxHeight()
                                .padding(start = 16.dp, end = 4.dp),
                            verticalArrangement = Arrangement.SpaceEvenly,
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            // Title & Clickable Artist
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Text(
                                    text = song.title,
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 20.sp,
                                        letterSpacing = (-0.5).sp,
                                    ),
                                    color = titleColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center,
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = song.artist,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontWeight = FontWeight.Normal,
                                        fontSize = 14.sp,
                                    ),
                                    color = textSubColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { onOpenArtist() }
                                        .padding(horizontal = 12.dp, vertical = 4.dp),
                                )
                            }

                            // Progress Seekbar & Timestamps
                            Column(modifier = Modifier.fillMaxWidth()) {
                                RhythmProgressSeekbar(
                                    progress = currentProgress,
                                    style = progressLineStyle,
                                    isPlaying = isPlaying,
                                    reduceAnimation = reduceAnimation,
                                    onProgressChange = {
                                        isScrubbing = true
                                        scrubProgress = it
                                    },
                                    onProgressChangeFinished = {
                                        onSeekFraction(it)
                                        isScrubbing = false
                                    },
                                    activeColor = if (isDark) Color.White else primaryAccent,
                                    inactiveColor = if (isDark) Color.White.copy(alpha = 0.22f) else Color.Black.copy(alpha = 0.12f),
                                )
                                Spacer(Modifier.height(2.dp))
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 2.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    val currentMs = if (isScrubbing) (scrubProgress * durationMs).toLong() else position.positionMs
                                    Text(
                                        text = formatDuration(currentMs),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Medium,
                                        ),
                                        color = timeColor,
                                    )
                                    Text(
                                        text = formatDuration(durationMs),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Medium,
                                        ),
                                        color = timeColor,
                                    )
                                }
                            }

                            // Transport Controls Row (Previous, Play/Pause Pill, Next)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                val portraitPrevInteraction = remember { MutableInteractionSource() }
                                val portraitPrevPressed by portraitPrevInteraction.collectIsPressedAsState()
                                val portraitPrevScale by animateFloatAsState(
                                    targetValue = if (portraitPrevPressed) 0.90f else 1f,
                                    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
                                    label = "portraitPrevScale",
                                )
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .graphicsLayer {
                                            scaleX = portraitPrevScale
                                            scaleY = portraitPrevScale
                                        }
                                        .clip(CircleShape)
                                        .background(if (isDark) Color(0xFFE8E7EE) else MaterialTheme.colorScheme.surfaceVariant)
                                        .clickable(
                                            interactionSource = portraitPrevInteraction,
                                            indication = null,
                                            onClick = onPrevious,
                                        ),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.SkipPrevious,
                                        contentDescription = "Previous",
                                        tint = if (isDark) Color(0xFF141418) else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(24.dp),
                                    )
                                }

                                val portraitPlayInteraction = remember { MutableInteractionSource() }
                                val portraitPlayPressed by portraitPlayInteraction.collectIsPressedAsState()
                                val portraitPlayScale by animateFloatAsState(
                                    targetValue = if (portraitPlayPressed) 0.94f else 1f,
                                    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
                                    label = "portraitPlayScale",
                                )
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(52.dp)
                                        .graphicsLayer {
                                            scaleX = portraitPlayScale
                                            scaleY = portraitPlayScale
                                        }
                                        .clip(CircleShape)
                                        .background(if (isDark) Color(0xFF28282E) else Color(0xFF1E1E24))
                                        .clickable(
                                            interactionSource = portraitPlayInteraction,
                                            indication = null,
                                            onClick = onPlayPause,
                                        ),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Icon(
                                            imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                            contentDescription = if (isPlaying) "Pause" else "Play",
                                            tint = Color.White,
                                            modifier = Modifier.size(26.dp),
                                        )
                                        Text(
                                            text = if (isPlaying) "Pause" else "Play",
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 16.sp,
                                            ),
                                            color = Color.White,
                                        )
                                    }
                                }

                                val portraitNextInteraction = remember { MutableInteractionSource() }
                                val portraitNextPressed by portraitNextInteraction.collectIsPressedAsState()
                                val portraitNextScale by animateFloatAsState(
                                    targetValue = if (portraitNextPressed) 0.90f else 1f,
                                    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
                                    label = "portraitNextScale",
                                )
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .graphicsLayer {
                                            scaleX = portraitNextScale
                                            scaleY = portraitNextScale
                                        }
                                        .clip(CircleShape)
                                        .background(if (isDark) Color(0xFFE8E7EE) else MaterialTheme.colorScheme.surfaceVariant)
                                        .clickable(
                                            interactionSource = portraitNextInteraction,
                                            indication = null,
                                            onClick = onNext,
                                        ),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.SkipNext,
                                        contentDescription = "Next",
                                        tint = if (isDark) Color(0xFF141418) else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(24.dp),
                                    )
                                }
                            }

                            // Main Bottom Utility Dock (Loop, A-B Loop, Shuffle, Queue, More — no Like button)
                            RhythmMainBottomDock(
                                repeatMode = repeatMode,
                                onCycleRepeat = onCycleRepeat,
                                abActiveForTrack = abActiveForTrack,
                                abHasStart = abLoopStartMs != null,
                                abHasEnd = abLoopEndMs != null,
                                onToggleAbLoop = {
                                    PlayerPlatform.host.toggleAbLoopPoint(song.videoId, position.positionMs, durationMs)
                                },
                                shuffleEnabled = shuffleEnabled,
                                onToggleShuffle = onToggleShuffle,
                                queueActive = showQueueSheet,
                                onOpenQueue = { showQueueSheet = true },
                                moreActive = showMoreSheet,
                                onOpenMore = { showMoreSheet = true },
                                primaryAccent = primaryAccent,
                                activeDockContent = activeDockContent,
                                dockGlass = dockGlass,
                                iconTint = iconTint,
                                compact = true,
                            )
                        }
                    }
                } else {
                AnimatedContent(
                    targetState = showInlineLyrics,
                    transitionSpec = {
                        (fadeIn(ExpressiveMotion.defaultEffects()) +
                            scaleIn(initialScale = 0.94f, animationSpec = ExpressiveMotion.defaultSpatial())) togetherWith
                        (fadeOut(ExpressiveMotion.fastEffects()) +
                            scaleOut(targetScale = 1.03f, animationSpec = ExpressiveMotion.fastSpatial()))
                    },
                    label = "m3e_player_lyrics_morph",
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                ) { lyricsActive ->
                    if (!lyricsActive) {
                    var artDragX by remember(song.videoId) { mutableFloatStateOf(0f) }
                    val animatedArtDragX by animateFloatAsState(
                        targetValue = artDragX.coerceIn(-160f, 160f),
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessLow,
                        ),
                        label = "rhythmArtDragX",
                    )
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = if (isFullScreenPoster) Arrangement.Bottom else Arrangement.Center,
                    ) {
                        if (isFullScreenPoster) {
                            // Full-screen hero stage: swipe backdrop to skip, tap backdrop for lyrics
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
                                    .pointerInput(song.videoId) {
                                        detectHorizontalDragGestures(
                                            onDragEnd = {
                                                when {
                                                    artDragX < -120f -> onNext()
                                                    artDragX > 120f -> onPrevious()
                                                }
                                                artDragX = 0f
                                            },
                                            onDragCancel = { artDragX = 0f },
                                            onHorizontalDrag = { _, delta -> artDragX += delta * 0.65f },
                                        )
                                    }
                                    .clickable { showInlineLyrics = true },
                            )
                        } else {
                            // M3 Expressive Flower / Sculpted poster stage with 3D pointer tilt & shared-element transition
                            val displayArtSize = (this@BoxWithConstraints.maxWidth * 0.84f).coerceIn(248.dp, if (isCompactHeight) 270.dp else 320.dp)
                            var artTiltX by remember { mutableFloatStateOf(0f) }
                            var artTiltY by remember { mutableFloatStateOf(0f) }
                            val animTiltX by animateFloatAsState(
                                targetValue = artTiltX,
                                animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMediumLow),
                                label = "rhythmTiltX",
                            )
                            val animTiltY by animateFloatAsState(
                                targetValue = artTiltY,
                                animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMediumLow),
                                label = "rhythmTiltY",
                            )
                            Box(
                                modifier = Modifier
                                    .size(displayArtSize)
                                    .hushSharedElement(PlayerSharedKeys.ARTWORK)
                                    .pointerInput(song.videoId, reduceAnimation) {
                                        if (reduceAnimation) return@pointerInput
                                        awaitPointerEventScope {
                                            while (true) {
                                                val event = awaitPointerEvent(PointerEventPass.Initial)
                                                val active = event.changes.firstOrNull { it.pressed }
                                                if (active != null && size.width > 0 && size.height > 0) {
                                                    val nx = ((active.position.x / size.width) - 0.5f) * 2f
                                                    val ny = ((active.position.y / size.height) - 0.5f) * 2f
                                                    artTiltY = (nx * 6.5f).coerceIn(-7f, 7f)
                                                    artTiltX = (-ny * 6.5f).coerceIn(-7f, 7f)
                                                } else if (artTiltX != 0f || artTiltY != 0f) {
                                                    artTiltX = 0f
                                                    artTiltY = 0f
                                                }
                                            }
                                        }
                                    }
                                    .graphicsLayer {
                                        val s = effectiveArtScale * pauseShrinkScale
                                        scaleX = s
                                        scaleY = s
                                        translationX = animatedArtDragX
                                        rotationX = animTiltX
                                        rotationY = animTiltY
                                        cameraDistance = 14f * density
                                    }
                                    .drawBehind {
                                        drawCircle(
                                            brush = Brush.radialGradient(
                                                colors = listOf(
                                                    primaryAccent.copy(alpha = if (isDark) 0.28f else 0.18f),
                                                    Color.Transparent,
                                                ),
                                            ),
                                            radius = size.minDimension * 0.62f,
                                        )
                                    }
                                    .clip(displayAlbumShape)
                                    .background(if (isDark) Color(0xFF242428) else Color(0xFFE2E0E6))
                                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f), displayAlbumShape)
                                    .pointerInput(song.videoId) {
                                        detectHorizontalDragGestures(
                                            onDragEnd = {
                                                when {
                                                    artDragX < -120f -> onNext()
                                                    artDragX > 120f -> onPrevious()
                                                }
                                                artDragX = 0f
                                            },
                                            onDragCancel = { artDragX = 0f },
                                            onHorizontalDrag = { _, delta -> artDragX += delta * 0.65f },
                                        )
                                    }
                                    .clickable { showInlineLyrics = true },
                                contentAlignment = Alignment.Center,
                            ) {
                                AnimatedContent(
                                    targetState = song.thumbnailUrl,
                                    transitionSpec = {
                                        if (reduceAnimation) {
                                            fadeIn(tween(150)) togetherWith fadeOut(tween(150))
                                        } else {
                                            (fadeIn(tween(300)) + scaleIn(initialScale = 0.94f, animationSpec = tween(320, easing = FastOutSlowInEasing))) togetherWith
                                                fadeOut(tween(220))
                                        }
                                    },
                                    label = "rhythmArtworkCrossfade",
                                ) { thumbUrl ->
                                    AsyncImage(
                                        model = thumbUrl,
                                        contentDescription = song.title,
                                        contentScale = ContentScale.Crop,
                                        alignment = Alignment.Center,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(if (isCompactHeight) 14.dp else 18.dp))

                        // Rhythm Song Title (scrolling marquee when long) + Clickable Artist + Quality Badge
                        Text(
                            text = song.title,
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = if (isCompactHeight) 21.sp else 23.sp,
                                letterSpacing = (-0.5).sp,
                            ),
                            color = titleColor,
                            maxLines = 1,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .padding(horizontal = 16.dp)
                                .hushSharedElement(PlayerSharedKeys.TITLE)
                                .basicMarquee(iterations = Int.MAX_VALUE),
                        )
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = song.artist,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Normal,
                                fontSize = if (isCompactHeight) 14.sp else 16.sp,
                            ),
                            color = textSubColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onOpenArtist() }
                                .padding(horizontal = 16.dp, vertical = 3.dp),
                        )
                        if (!hideSongStatus) {
                            Spacer(Modifier.height(6.dp))
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.85f))
                                    .border(0.75.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f), CircleShape)
                                    .clickable { onOpenAudioPipeline() }
                                    .padding(horizontal = 12.dp, vertical = 4.dp),
                            ) {
                                PlaybackQualityLabel(
                                    song = song,
                                    isLoading = isLoading,
                                )
                            }
                        }
                    }
                } else {
                    // Full-Stage Synced Lyrics Panel with Live Translation & Romanization
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(top = 4.dp, bottom = 8.dp),
                    ) {
                        // Header Row with Source Status + Romanize + Translate + Share + Close
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f),
                            ) {
                                AsyncImage(
                                    model = song.thumbnailUrl,
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(RoundedCornerShape(10.dp)),
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = song.title,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = titleColor,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    LyricsStatusWithChange(
                                        status = lyricsTranslation.status,
                                        onStatusClick = onOpenLyricsProviders,
                                    )
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                RomanizationToggleButton(
                                    state = lyricsTranslation.romanizationState,
                                    showingRomanization = lyricsTranslation.showingRomanization,
                                    enabled = !lyrics.isNullOrEmpty(),
                                    onClick = lyricsTranslation.toggleRomanization,
                                )
                                TranslationToggleButton(
                                    state = lyricsTranslation.translationState,
                                    showingTranslation = lyricsTranslation.showingTranslation,
                                    enabled = !lyrics.isNullOrEmpty(),
                                    onClick = lyricsTranslation.toggleTranslation,
                                )
                                if (canShareLyrics) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(controlGlass)
                                            .clickable { openQuickLyricsShare() },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.IosShare,
                                            contentDescription = "Share Lyrics Card",
                                            tint = iconTint,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
                                }
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(controlGlass)
                                        .clickable { showInlineLyrics = false },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "Close lyrics",
                                        tint = iconTint,
                                        modifier = Modifier.size(17.dp),
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(4.dp))

                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .lyricsPinchToCover(enabled = showInlineLyrics) {
                                    showInlineLyrics = false
                                },
                        ) {
                            LyricsTranslationMotion(
                                trigger = lyricsTranslation.transition,
                                reduceMotion = lyricsTranslation.reduceMotion,
                                modifier = Modifier.fillMaxSize(),
                            ) { particleProgress ->
                                LyricsPanel(
                                    lines = lyrics.orEmpty(),
                                    subLines = lyricsTranslation.subLines,
                                    trackKey = song.videoId,
                                    playhead = rememberLyricPlayhead(position),
                                    looking = !lyricsUnavailable && lyrics == null,
                                    isPlaying = isPlaying,
                                    onSeekToLine = { ms ->
                                        if (durationMs > 0L) {
                                            onSeekFraction((ms.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f))
                                        }
                                    },
                                    controlsOpen = true,
                                    onRevealControls = {},
                                    onHideControls = {},
                                    translationProgress = particleProgress,
                                    canPick = canShareLyrics,
                                    picking = lyricPicker.picking,
                                    picked = lyricPicker.picks,
                                    onPickLine = lyricPicker.pick,
                                    onTogglePick = lyricPicker.toggle,
                                    centerFocus = true,
                                    activeColor = primaryAccent,
                                    inactiveColor = if (isDark) Color.White else Color(0xFF1C1C22),
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }
                            if (lyricPicker.picking) {
                                LyricsPickBar(
                                    shareEnabled = lyricPicker.picks.isNotEmpty() && !lyricPicker.overBudget,
                                    onCancel = lyricPicker.cancel,
                                    onShare = lyricPicker.share,
                                    modifier = Modifier.align(Alignment.BottomCenter),
                                )
                            }
                        }
                    }
                }
                }

                // Rhythm Seekbar with Rounded Time Pills + ExpressivePlayerControlGroup Transport Row
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(if (isCompactHeight) 10.dp else 14.dp),
                ) {
                    // Row 1: Rhythm flanked duration pills + Wave/Line Seekbar
                    val currentMs = if (isScrubbing) (scrubProgress * durationMs).toLong() else position.positionMs
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isScrubbing) {
                                MaterialTheme.colorScheme.secondary.copy(alpha = 0.85f)
                            } else {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                            },
                        ) {
                            Text(
                                text = formatDuration(currentMs),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = if (isScrubbing) FontWeight.Bold else FontWeight.SemiBold,
                                    fontSize = 11.sp,
                                ),
                                color = if (isScrubbing) {
                                    MaterialTheme.colorScheme.onSecondary
                                } else {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                },
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }

                        Box(modifier = Modifier.weight(1f)) {
                            RhythmProgressSeekbar(
                                progress = currentProgress,
                                style = progressLineStyle,
                                isPlaying = isPlaying,
                                reduceAnimation = reduceAnimation,
                                onProgressChange = {
                                    isScrubbing = true
                                    scrubProgress = it
                                },
                                onProgressChangeFinished = {
                                    onSeekFraction(it)
                                    isScrubbing = false
                                },
                                activeColor = primaryAccent,
                                inactiveColor = if (isDark) Color.White.copy(alpha = 0.22f) else Color.Black.copy(alpha = 0.14f),
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                        ) {
                            Text(
                                text = formatDuration(durationMs),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 11.sp,
                                ),
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                    }

                    // Row 2: Rhythm ExpressivePlayerControlGroup (spring weight morphing Prev / Play-Pause / Next + Shuffle & Repeat)
                    val prevSource = remember { MutableInteractionSource() }
                    val playSource = remember { MutableInteractionSource() }
                    val nextSource = remember { MutableInteractionSource() }
                    val prevPressed by prevSource.collectIsPressedAsState()
                    val playPressed by playSource.collectIsPressedAsState()
                    val nextPressed by nextSource.collectIsPressedAsState()

                    val pressSpring = spring<Float>(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMedium,
                    )
                    val prevWeight by animateFloatAsState(if (prevPressed) 1.45f else 1.0f, pressSpring, label = "prevWeight")
                    val playWeight by animateFloatAsState(if (playPressed) 2.25f else 1.65f, pressSpring, label = "playWeight")
                    val nextWeight by animateFloatAsState(if (nextPressed) 1.45f else 1.0f, pressSpring, label = "nextWeight")

                    val playCorner by animateDpAsState(
                        targetValue = if (isPlaying) 36.dp else 18.dp,
                        animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMediumLow),
                        label = "rhythmPlayCorner",
                    )
                    val transportHeight = if (isCompactHeight) 56.dp else 64.dp
                    val tonalBtnBg = MaterialTheme.colorScheme.surfaceContainerHigh
                    val tonalBtnFg = MaterialTheme.colorScheme.onSurface
                    val rhythmHaptic = LocalHapticFeedback.current

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        // Shuffle Toggle
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .expressiveSquish(remember { MutableInteractionSource() }, pressScale = 0.92f, overshootScale = 1.05f)
                                .clip(CircleShape)
                                .background(if (shuffleEnabled) MaterialTheme.colorScheme.primaryContainer else tonalBtnBg)
                                .clickable {
                                    rhythmHaptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onToggleShuffle()
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Shuffle,
                                contentDescription = "Shuffle",
                                tint = if (shuffleEnabled) MaterialTheme.colorScheme.onPrimaryContainer else tonalBtnFg.copy(alpha = 0.78f),
                                modifier = Modifier.size(19.dp),
                            )
                        }

                        // Skip Previous (Spring Weighted)
                        Box(
                            modifier = Modifier
                                .weight(prevWeight)
                                .height(transportHeight)
                                .expressiveSquish(prevSource, pressScale = 0.92f, overshootScale = 1.05f)
                                .clip(RoundedCornerShape(20.dp))
                                .background(tonalBtnBg)
                                .clickable(interactionSource = prevSource, indication = null) {
                                    rhythmHaptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onPrevious()
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SkipPrevious,
                                contentDescription = "Previous",
                                tint = tonalBtnFg,
                                modifier = Modifier.size(28.dp),
                            )
                        }

                        // Expressive Shape-Morphing Play / Pause (Squircle paused <-> Pill playing)
                        Box(
                            modifier = Modifier
                                .weight(playWeight)
                                .height(transportHeight)
                                .hushSharedElement(PlayerSharedKeys.PLAY_BUTTON)
                                .expressiveSquish(playSource, pressScale = 0.92f, overshootScale = 1.05f)
                                .clip(RoundedCornerShape(playCorner))
                                .background(primaryAccent)
                                .clickable(interactionSource = playSource, indication = null) {
                                    rhythmHaptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onPlayPause()
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (isPlaying) "Pause" else "Play",
                                tint = activeDockContent,
                                modifier = Modifier.size(32.dp),
                            )
                        }

                        // Skip Next (Spring Weighted)
                        Box(
                            modifier = Modifier
                                .weight(nextWeight)
                                .height(transportHeight)
                                .expressiveSquish(nextSource, pressScale = 0.92f, overshootScale = 1.05f)
                                .clip(RoundedCornerShape(20.dp))
                                .background(tonalBtnBg)
                                .clickable(interactionSource = nextSource, indication = null) {
                                    rhythmHaptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onNext()
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SkipNext,
                                contentDescription = "Next",
                                tint = tonalBtnFg,
                                modifier = Modifier.size(28.dp),
                            )
                        }

                        // Repeat Toggle
                        val repeatActive = repeatMode != 0
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(if (repeatActive) MaterialTheme.colorScheme.primaryContainer else tonalBtnBg)
                                .clickable(onClick = onCycleRepeat),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = if (repeatMode == 1) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                                contentDescription = "Repeat",
                                tint = if (repeatActive) MaterialTheme.colorScheme.onPrimaryContainer else tonalBtnFg.copy(alpha = 0.78f),
                                modifier = Modifier.size(19.dp),
                            )
                        }
                    }

                    // Row 3: Exact 5-Button Bottom Utility Dock (Repeat Loop, A-B Loop, Shuffle, Queue, More)
                    RhythmMainBottomDock(
                        repeatMode = repeatMode,
                        onCycleRepeat = onCycleRepeat,
                        abActiveForTrack = abActiveForTrack,
                        abHasStart = abLoopStartMs != null,
                        abHasEnd = abLoopEndMs != null,
                        onToggleAbLoop = {
                            PlayerPlatform.host.toggleAbLoopPoint(song.videoId, position.positionMs, durationMs)
                        },
                        shuffleEnabled = shuffleEnabled,
                        onToggleShuffle = onToggleShuffle,
                        queueActive = showQueueSheet,
                        onOpenQueue = { showQueueSheet = true },
                        moreActive = showMoreSheet,
                        onOpenMore = { showMoreSheet = true },
                        primaryAccent = primaryAccent,
                        activeDockContent = activeDockContent,
                        dockGlass = dockGlass,
                        iconTint = iconTint,
                        compact = false,
                        modifier = Modifier.padding(bottom = 6.dp),
                    )
                }
                }
            }
        }
        }
        // =========================================================================
        // Modal Sheet 1: Queue Sheet (Bottom-Up Frosted Sheet)
        // =========================================================================
        RhythmBottomPopupSheet(
            visible = showQueueSheet,
            onDismiss = { showQueueSheet = false },
            hazeState = playerHaze,
            title = "Queue",
            subtitle = "${queue.size} songs",
            maxWidth = 480.dp,
            maxHeight = 620.dp,
            headerEnd = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(if (shuffleEnabled) accentBg else sheetPillBg)
                            .clickable(onClick = onToggleShuffle),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Shuffle,
                            contentDescription = "Shuffle",
                            tint = if (shuffleEnabled) accentFg else iconTint,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(if (repeatMode != 0) accentBg else sheetPillBg)
                            .clickable(onClick = onCycleRepeat),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Repeat,
                            contentDescription = "Repeat",
                            tint = if (repeatMode != 0) accentFg else iconTint,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFDC2626))
                            .clickable(onClick = onClearQueue),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Delete,
                            contentDescription = "Clear Queue",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            },
        ) {
            // "NOW PLAYING" Card
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(sheetCardBg)
                    .padding(14.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    AsyncImage(
                        model = song.thumbnailUrl,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(10.dp)),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "NOW PLAYING",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.8.sp,
                            ),
                            color = textSubColor,
                        )
                        Text(
                            text = song.title,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                            ),
                            color = titleColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = song.artist,
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                            color = textSubColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Icon(
                        imageVector = Icons.Rounded.MusicNote,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            Spacer(Modifier.height(14.dp))
            Text(
                text = "UP NEXT",
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    letterSpacing = 0.6.sp,
                ),
                color = textSubColor,
            )
            Spacer(Modifier.height(8.dp))

            // Up Next List
            LazyColumn(
                modifier = Modifier.fillMaxWidth().weight(1f, fill = false),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                itemsIndexed(queue) { idx, item ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(sheetCardBg)
                            .clickable { onJumpTo(idx) }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(26.dp)
                                .clip(CircleShape)
                                .background(sheetPillBg),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "${idx + 1}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = titleColor,
                            )
                        }
                        AsyncImage(
                            model = item.thumbnailUrl,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(8.dp)),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = titleColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = item.artist,
                                style = MaterialTheme.typography.bodySmall,
                                color = textSubColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(sheetPillBg)
                                .clickable { onRemoveFromQueue(idx) },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Remove",
                                tint = iconTint,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }
            }
        }

        // =========================================================================
        // Modal Sheet 2: Playback / Audio Settings Sheet (Bottom-Up Frosted Sheet)
        // =========================================================================
        RhythmBottomPopupSheet(
            visible = showAudioSheet,
            onDismiss = { showAudioSheet = false },
            hazeState = playerHaze,
            title = "Audio Settings",
            subtitle = "Output & Live Volume",
            maxWidth = 480.dp,
            maxHeight = 620.dp,
        ) {
            val systemVolume = PlayerPlatform.host.volume
            val systemVolumeLevel by systemVolume.level.collectAsStateWithLifecycle()
            val useSystemVolume by PlayerSettings.useSystemVolume.collectAsStateWithLifecycle()
            val pauseOnZero by PlayerSettings.pauseOnZeroVolume.collectAsStateWithLifecycle()
            val autoResume by PlayerSettings.autoResumeOnVolume.collectAsStateWithLifecycle()
            val appPlayerVolume by PlayerSettings.appPlayerVolume.collectAsStateWithLifecycle()
            val smartFade by PlayerSettings.smartFadeEnabled.collectAsStateWithLifecycle()
            val audioOutputs = rememberAudioOutputs()
            val activeOutput = audioOutputs.firstOrNull { it.isActive } ?: audioOutputs.firstOrNull()
            val activeOutputName = if (activeOutput != null) {
                outputLabel(activeOutput, accountName = null)
            } else {
                "Phone Speaker"
            }
            val activeOutputSub = when (activeOutput?.kind) {
                AudioOutputKind.BLUETOOTH -> "Bluetooth Audio"
                AudioOutputKind.WIRED -> "Wired Headphones"
                AudioOutputKind.USB -> "USB Audio DAC"
                AudioOutputKind.HDMI -> "HDMI Output"
                else -> "Built-in speaker"
            }
            val activeOutputIcon = when (activeOutput?.kind) {
                AudioOutputKind.BLUETOOTH -> Icons.Rounded.BluetoothAudio
                AudioOutputKind.WIRED -> Icons.Rounded.Headphones
                AudioOutputKind.USB -> Icons.Rounded.Usb
                else -> Icons.Rounded.Speaker
            }

            var showDevicePicker by remember { mutableStateOf(false) }
            val openOutputPicker = rememberOutputPicker { showDevicePicker = !showDevicePicker }
            var sliderLevel by remember { mutableFloatStateOf(if (useSystemVolume) systemVolumeLevel else appPlayerVolume) }
            var isDraggingVolume by remember { mutableStateOf(false) }

            LaunchedEffect(systemVolumeLevel, appPlayerVolume, useSystemVolume, showAudioSheet) {
                systemVolume.refresh()
                if (!isDraggingVolume) {
                    sliderLevel = if (useSystemVolume) systemVolumeLevel else appPlayerVolume
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // Top Speaker Output & Live Volume Card
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(if (isDark) Color(0xFF8E8E93).copy(alpha = 0.28f) else Color.Black.copy(alpha = 0.06f))
                        .padding(16.dp),
                ) {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(if (isDark) Color.White else Color(0xFF121215)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = activeOutputIcon,
                                        contentDescription = null,
                                        tint = if (isDark) Color.Black else Color.White,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                                Column {
                                    Text(
                                        text = activeOutputName,
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = titleColor,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = activeOutputSub,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = textSubColor,
                                    )
                                }
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(if (isDark) Color.White else Color(0xFF121215))
                                        .clickable { systemVolume.refresh() },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Refresh,
                                        contentDescription = "Refresh Volume",
                                        tint = if (isDark) Color.Black else Color.White,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(if (isDark) Color.White else Color(0xFF121215))
                                        .clickable { openOutputPicker() },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.SwapHoriz,
                                        contentDescription = "Switch Audio Output",
                                        tint = if (isDark) Color.Black else Color.White,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }

                        if (showDevicePicker && audioOutputs.isNotEmpty()) {
                            Spacer(Modifier.height(12.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                audioOutputs.forEach { device ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(if (device.isActive) primaryAccent.copy(alpha = 0.20f) else sheetCardBg)
                                            .clickable {
                                                PlayerPlatform.host.selectAudioOutput(device.id)
                                                showDevicePicker = false
                                            }
                                            .padding(horizontal = 12.dp, vertical = 9.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Text(
                                            text = outputLabel(device, accountName = null),
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                fontWeight = if (device.isActive) FontWeight.Bold else FontWeight.Medium,
                                            ),
                                            color = titleColor,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f),
                                        )
                                        if (device.isActive) {
                                            Icon(
                                                imageVector = Icons.Rounded.Check,
                                                contentDescription = null,
                                                tint = primaryAccent,
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(14.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = if (useSystemVolume) "System Volume" else "Player Volume",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = titleColor,
                            )
                            Text(
                                text = "${(sliderLevel * 100).toInt()}%",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                color = titleColor,
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                imageVector = if (sliderLevel <= 0.01f) Icons.Rounded.VolumeOff else Icons.Rounded.VolumeUp,
                                contentDescription = null,
                                tint = textSubColor,
                                modifier = Modifier.size(20.dp),
                            )
                            Slider(
                                value = sliderLevel.coerceIn(0f, 1f),
                                onValueChange = { next ->
                                    isDraggingVolume = true
                                    sliderLevel = next
                                    if (useSystemVolume) {
                                        systemVolume.set(next)
                                    } else {
                                        PlayerSettings.setAppPlayerVolume(next)
                                    }
                                },
                                onValueChangeFinished = { isDraggingVolume = false },
                                colors = SliderDefaults.colors(
                                    thumbColor = primaryAccent,
                                    activeTrackColor = primaryAccent,
                                    inactiveTrackColor = if (isDark) Color.White.copy(alpha = 0.25f) else Color.Black.copy(alpha = 0.15f),
                                ),
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }

                Text(
                    text = "PLAYBACK BEHAVIOR",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp),
                    color = textSubColor,
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(sheetCardBg),
                ) {
                    RhythmSettingSwitchRow(
                        icon = Icons.Rounded.VolumeUp,
                        title = "Use System Volume",
                        subtitle = "Control hardware volume instead of in-app gain",
                        checked = useSystemVolume,
                        onCheckedChange = { PlayerSettings.setUseSystemVolume(it) },
                    )
                    RhythmSettingSwitchRow(
                        icon = Icons.Rounded.VolumeOff,
                        title = "Pause on Zero Volume",
                        subtitle = "Automatically pause playback when volume hits 0%",
                        checked = pauseOnZero,
                        onCheckedChange = { PlayerSettings.setPauseOnZeroVolume(it) },
                    )
                    RhythmSettingSwitchRow(
                        icon = Icons.Rounded.Speaker,
                        title = "Auto Resume",
                        subtitle = "Resume playback when volume is turned back up",
                        checked = autoResume,
                        onCheckedChange = { PlayerSettings.setAutoResumeOnVolume(it) },
                    )
                    RhythmSettingSwitchRow(
                        icon = Icons.Rounded.SwapHoriz,
                        title = "Gapless & Smart Fade",
                        subtitle = "Smooth transitions between tracks",
                        checked = smartFade,
                        onCheckedChange = { PlayerSettings.setSmartFadeEnabled(it) },
                    )
                }
            }
        }

        // =========================================================================
        // Modal Sheet 3: Player Controls Card (Centered Frosted Card)
        // =========================================================================
        val eqEnabledState by PlayerSettings.equalizerEnabled.collectAsStateWithLifecycle()
        val sleepActiveMins by PlayerPlatform.host.sleepTimerActiveMinutes.collectAsStateWithLifecycle()
        val sleepAfterTrack by PlayerPlatform.host.sleepTimerAfterTrack.collectAsStateWithLifecycle()

        RhythmBottomPopupSheet(
            visible = showMoreSheet,
            onDismiss = { showMoreSheet = false },
            hazeState = playerHaze,
            title = "Player Controls",
            subtitle = "${song.title} · ${song.artist}",
            maxWidth = 480.dp,
            maxHeight = 640.dp,
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxWidth().weight(1f, fill = false),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                item(key = "more_edit_display") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        RhythmControlCard(
                            icon = Icons.Rounded.Edit,
                            title = "Edit controls",
                            subtitle = "Seekbar & motion",
                            onClick = {
                                showMoreSheet = false
                                showEditControlsCard = true
                            },
                            modifier = Modifier.weight(1f),
                        )
                        RhythmControlCard(
                            icon = androidx.compose.material.icons.Icons.Rounded.Schedule,
                            title = "Display Mode",
                            subtitle = "Full-screen clock",
                            onClick = {
                                showMoreSheet = false
                                PlayerPlatform.host.openDisplayMode()
                            },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                item(key = "more_remix_eq") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        RhythmControlCard(
                            icon = Icons.Rounded.Speed,
                            title = "Remix Studio",
                            subtitle = "DJ vinyl, 2-Song & Save",
                            onClick = {
                                showMoreSheet = false
                                onOpenMixer?.invoke()
                            },
                            modifier = Modifier.weight(1f),
                        )
                        RhythmControlCard(
                            icon = Icons.Rounded.GraphicEq,
                            title = "Equalizer",
                            subtitle = if (eqEnabledState) "Active" else "Off",
                            onClick = {
                                showMoreSheet = false
                                showEqualizerCard = true
                            },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                item(key = "more_playlist_like") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        RhythmControlCard(
                            icon = Icons.Rounded.PlaylistAdd,
                            title = "Add to playlist",
                            subtitle = "Save to library",
                            onClick = {
                                showMoreSheet = false
                                PlayerPlatform.host.openAddToPlaylist(song)
                            },
                            modifier = Modifier.weight(1f),
                        )
                        val isLikedNow = likeStatus == LikeStatus.LIKE
                        RhythmControlCard(
                            icon = if (isLikedNow) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            title = if (isLikedNow) "Liked" else "Like track",
                            subtitle = if (isLikedNow) "Tap to remove" else "Save to Liked",
                            onClick = {
                                onToggleLike()
                            },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                item(key = "more_sleep_lyrics") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        RhythmControlCard(
                            icon = Icons.Rounded.Timer,
                            title = "Sleep Timer",
                            subtitle = when {
                                sleepAfterTrack -> "End of track"
                                sleepActiveMins != null -> "${sleepActiveMins}m set"
                                else -> "Disabled"
                            },
                            onClick = {
                                showMoreSheet = false
                                showSleepTimerCard = true
                            },
                            modifier = Modifier.weight(1f),
                        )
                        RhythmControlCard(
                            icon = BitChordIcons.LyricsQuote,
                            title = if (showInlineLyrics) "Show Artwork" else "Show Lyrics",
                            subtitle = "Top toggle or tap cover",
                            onClick = {
                                showMoreSheet = false
                                showInlineLyrics = !showInlineLyrics
                            },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                item(key = "more_album_artist") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        RhythmControlCard(
                            icon = Icons.Rounded.Album,
                            title = "Go to album",
                            subtitle = song.albumName,
                            onClick = {
                                showMoreSheet = false
                                onOpenAlbum()
                            },
                            modifier = Modifier.weight(1f),
                        )
                        RhythmControlCard(
                            icon = Icons.Rounded.Person,
                            title = "Go to artist",
                            subtitle = song.artist,
                            onClick = {
                                showMoreSheet = false
                                onOpenArtist()
                            },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                item(key = "more_info_save") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        RhythmControlCard(
                            icon = Icons.Rounded.Info,
                            title = "Song info",
                            subtitle = "Details & codecs",
                            onClick = {
                                showMoreSheet = false
                                showSongInfoCard = true
                            },
                            modifier = Modifier.weight(1f),
                        )
                        RhythmControlCard(
                            icon = Icons.Rounded.Download,
                            title = "Save Locally",
                            subtitle = "To Music/Hush",
                            onClick = {
                                showMoreSheet = false
                                PlayerPlatform.host.saveTrackLocally(song)
                            },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                item(key = "more_share_cards") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        if (canShareLyrics) {
                            RhythmControlCard(
                                icon = Icons.Rounded.IosShare,
                                title = "Lyric Card Studio",
                                subtitle = "Custom stickers & text",
                                onClick = {
                                    showMoreSheet = false
                                    openQuickLyricsShare()
                                },
                                modifier = Modifier.weight(1f),
                            )
                        } else {
                            RhythmControlCard(
                                icon = Icons.Rounded.Share,
                                title = "Share Link",
                                subtitle = "Send song URL",
                                onClick = {
                                    showMoreSheet = false
                                    PlayerPlatform.host.shareSong(song)
                                },
                                modifier = Modifier.weight(1f),
                            )
                        }
                        RhythmControlCard(
                            icon = Icons.Rounded.Share,
                            title = if (canShareLyrics) "Share Link" else "Track Menu",
                            subtitle = if (canShareLyrics) "Send song URL" else "Radio & advanced",
                            onClick = {
                                showMoreSheet = false
                                if (canShareLyrics) {
                                    PlayerPlatform.host.shareSong(song)
                                } else {
                                    onOpenMenu()
                                }
                            },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                item(key = "more_pipeline_cast_video") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        RhythmControlCard(
                            icon = Icons.Rounded.HighQuality,
                            title = "Audio Pipeline",
                            subtitle = "Codec, DAC & quality",
                            onClick = {
                                showMoreSheet = false
                                onOpenAudioPipeline()
                            },
                            modifier = Modifier.weight(1f),
                        )
                        RhythmControlCard(
                            icon = Icons.Rounded.Cast,
                            title = "Cast & Connect",
                            subtitle = "Send audio to device",
                            onClick = {
                                showMoreSheet = false
                                onOpenCast()
                            },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                item(key = "more_video_lyrics_source") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        RhythmControlCard(
                            icon = Icons.Rounded.VideoSettings,
                            title = "Video Quality",
                            subtitle = "Resolution & canvas",
                            onClick = {
                                showMoreSheet = false
                                onOpenVideoQuality()
                            },
                            modifier = Modifier.weight(1f),
                        )
                        RhythmControlCard(
                            icon = BitChordIcons.LyricsQuote,
                            title = "Lyrics Provider",
                            subtitle = lyricsTranslation.status.ifBlank { "Auto select" },
                            onClick = {
                                showMoreSheet = false
                                onOpenLyricsProviders()
                            },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                if (canShareLyrics) {
                    item(key = "more_classic_menu") {
                        RhythmControlCard(
                            icon = Icons.Rounded.MoreVert,
                            title = "More Track Options",
                            subtitle = "Radio, Download, Quality & Log",
                            onClick = {
                                showMoreSheet = false
                                onOpenMenu()
                            },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }

        // =========================================================================
        // Centered Sub-Cards: Edit Controls, Equalizer, Sleep Timer, Song Info
        // =========================================================================
        RhythmEditControlsCard(
            visible = showEditControlsCard,
            hazeState = playerHaze,
            onDismiss = { showEditControlsCard = false },
        )
        RhythmEqualizerCard(
            visible = showEqualizerCard,
            hazeState = playerHaze,
            onDismiss = { showEqualizerCard = false },
        )
        RhythmSleepTimerCard(
            visible = showSleepTimerCard,
            hazeState = playerHaze,
            onDismiss = { showSleepTimerCard = false },
        )
        if (showSongInfoCard) {
            PlayerPlatform.host.SongInfoCard(
                song = song,
                onDismiss = { showSongInfoCard = false },
            )
        }
    }
}

@Composable
private fun RhythmDockButton(
    icon: ImageVector,
    contentDescription: String,
    containerColor: Color,
    contentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(containerColor)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = contentColor,
            modifier = Modifier.size(22.dp),
        )
    }
}

@Composable
private fun RhythmActionPill(
    icon: ImageVector,
    label: String,
    containerColor: Color,
    contentColor: Color,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .height(40.dp)
            .clip(RoundedCornerShape(percent = 50))
            .background(containerColor)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = contentColor,
            modifier = Modifier.size(16.dp),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = contentColor,
        )
    }
}

@Composable
private fun RhythmControlCard(
    icon: ImageVector,
    title: String,
    subtitle: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val cardBg = if (isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.05f)
    val cardText = if (isDark) Color.White else Color(0xFF121215)
    val cardSub = if (isDark) Color.White.copy(alpha = 0.55f) else Color(0xFF555562)
    val cardIcon = if (isDark) Color.White else Color(0xFF121215)

    Box(
        modifier = modifier
            .height(82.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(cardBg)
            .clickable(onClick = onClick)
            .padding(14.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = cardIcon,
                modifier = Modifier.size(20.dp),
            )
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = cardText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (subtitle != null) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                        color = cardSub,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun RhythmSettingSwitchRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val rowText = if (isDark) Color.White else Color(0xFF121215)
    val rowSub = if (isDark) Color.White.copy(alpha = 0.60f) else Color(0xFF555562)
    val rowIcon = if (isDark) Color.White else Color(0xFF121215)
    val pillBg = if (isDark) Color.White.copy(alpha = 0.12f) else Color.Black.copy(alpha = 0.06f)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(pillBg),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = rowIcon,
                modifier = Modifier.size(18.dp),
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = rowText,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                color = rowSub,
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = MaterialTheme.colorScheme.primary,
                uncheckedThumbColor = if (isDark) Color.White.copy(alpha = 0.60f) else Color.Black.copy(alpha = 0.40f),
                uncheckedTrackColor = if (isDark) Color.White.copy(alpha = 0.15f) else Color.Black.copy(alpha = 0.12f),
            ),
        )
    }
}

@Composable
private fun RhythmProgressSeekbar(
    progress: Float,
    style: ProgressLineStyle,
    onProgressChange: (Float) -> Unit,
    onProgressChangeFinished: (Float) -> Unit,
    modifier: Modifier = Modifier,
    isPlaying: Boolean = true,
    reduceAnimation: Boolean = false,
    activeColor: Color = MaterialTheme.colorScheme.primary,
    inactiveColor: Color = Color.White.copy(alpha = 0.22f),
) {
    // Only run the infinite wave ticker when WAVY/PULSE style is shown and actively playing.
    // Stored as State<Float>? and read strictly in Canvas draw scope so Compose never recomposes at 120Hz.
    val animateWave = (style == ProgressLineStyle.WAVY || style == ProgressLineStyle.PULSE) &&
        isPlaying && !reduceAnimation
    val wavePhaseState: State<Float>? = if (animateWave) {
        val infiniteTransition = rememberInfiniteTransition(label = "wavyProgressPhase")
        infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = (2 * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(2400, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "wavePhase",
        )
    } else {
        null
    }
    val inactivePath = remember { Path() }
    val activePath = remember { Path() }

    var dragging by remember { mutableStateOf(false) }
    var dragProgress by remember { mutableFloatStateOf(0f) }
    val displayProgress = if (dragging) dragProgress else progress.coerceIn(0f, 1f)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(36.dp)
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragStart = { offset ->
                        dragging = true
                        val newP = (offset.x / size.width).coerceIn(0f, 1f)
                        dragProgress = newP
                        onProgressChange(newP)
                    },
                    onDragEnd = {
                        dragging = false
                        onProgressChangeFinished(dragProgress)
                    },
                    onDragCancel = {
                        dragging = false
                    },
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        val newP = (change.position.x / size.width).coerceIn(0f, 1f)
                        dragProgress = newP
                        onProgressChange(newP)
                    },
                )
            }
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    val newP = (offset.x / size.width).coerceIn(0f, 1f)
                    onProgressChange(newP)
                    onProgressChangeFinished(newP)
                }
            },
        contentAlignment = Alignment.CenterStart,
    ) {
        Canvas(modifier = Modifier.fillMaxWidth().height(28.dp)) {
            val w = size.width
            val h = size.height
            val midY = h / 2f
            val activeW = w * displayProgress

            when (style) {
                ProgressLineStyle.WAVY -> {
                    val strokeW = 4.5.dp.toPx()
                    val radius = strokeW / 2f
                    val waveLength = 48.dp.toPx()
                    val waveAmplitude = 5.dp.toPx()
                    val wavePhase = wavePhaseState?.value ?: 0f

                    inactivePath.reset()
                    inactivePath.moveTo(activeW.coerceAtLeast(radius), midY)
                    inactivePath.lineTo((w - radius).coerceAtLeast(radius), midY)
                    drawPath(
                        path = inactivePath,
                        color = inactiveColor,
                        style = Stroke(width = strokeW, cap = StrokeCap.Round),
                    )

                    activePath.reset()
                    activePath.moveTo(radius, midY)
                    var x = radius
                    val step = 4f
                    while (x <= activeW) {
                        val angle = (x / waveLength) * (2 * PI).toFloat() - wavePhase
                        val y = midY + sin(angle) * waveAmplitude
                        activePath.lineTo(x, y)
                        x += step
                    }
                    drawPath(
                        path = activePath,
                        color = activeColor,
                        style = Stroke(width = strokeW, cap = StrokeCap.Round),
                    )

                    val thumbAngle = (activeW / waveLength) * (2 * PI).toFloat() - wavePhase
                    val thumbY = midY + sin(thumbAngle) * waveAmplitude
                    val thumbX = activeW.coerceIn(radius, (w - radius).coerceAtLeast(radius))
                    drawCircle(
                        color = Color.White.copy(alpha = 0.25f),
                        radius = 10.dp.toPx(),
                        center = Offset(thumbX, thumbY),
                    )
                    drawCircle(
                        color = Color.White,
                        radius = 7.dp.toPx(),
                        center = Offset(thumbX, thumbY),
                    )
                }
                ProgressLineStyle.STRAIGHT -> {
                    val trackHeight = 6.dp.toPx()
                    val radius = trackHeight / 2f
                    drawLine(
                        color = inactiveColor,
                        start = Offset(radius, midY),
                        end = Offset((w - radius).coerceAtLeast(radius), midY),
                        strokeWidth = trackHeight,
                        cap = StrokeCap.Round,
                    )
                    if (activeW > 0f) {
                        val activeEnd = activeW.coerceIn(radius, (w - radius).coerceAtLeast(radius))
                        drawLine(
                            color = activeColor,
                            start = Offset(radius, midY),
                            end = Offset(activeEnd, midY),
                            strokeWidth = trackHeight,
                            cap = StrokeCap.Round,
                        )
                    }
                    val thumbX = activeW.coerceIn(radius, (w - radius).coerceAtLeast(radius))
                    // Sleek circular M3 thumb with soft outer ring
                    drawCircle(
                        color = Color.White.copy(alpha = 0.25f),
                        radius = 10.dp.toPx(),
                        center = Offset(thumbX, midY),
                    )
                    drawCircle(
                        color = Color.White,
                        radius = 7.dp.toPx(),
                        center = Offset(thumbX, midY),
                    )
                }
                ProgressLineStyle.DOTTED -> {
                    val dotCount = 36
                    val gap = w / dotCount
                    for (i in 0 until dotCount) {
                        val dotX = i * gap + gap / 2f
                        val isDotActive = dotX <= activeW
                        drawCircle(
                            color = if (isDotActive) activeColor else inactiveColor,
                            radius = if (isDotActive) 3.5.dp.toPx() else 2.5.dp.toPx(),
                            center = Offset(dotX, midY),
                        )
                    }
                    val thumbX = activeW.coerceIn(0f, w)
                    drawCircle(
                        color = Color.White.copy(alpha = 0.25f),
                        radius = 10.dp.toPx(),
                        center = Offset(thumbX, midY),
                    )
                    drawCircle(
                        color = Color.White,
                        radius = 7.dp.toPx(),
                        center = Offset(thumbX, midY),
                    )
                }
                ProgressLineStyle.PULSE -> {
                    val strokeW = 4.5.dp.toPx()
                    val radius = strokeW / 2f
                    val wavePhase = wavePhaseState?.value ?: 0f
                    inactivePath.reset()
                    inactivePath.moveTo(activeW.coerceAtLeast(radius), midY)
                    inactivePath.lineTo((w - radius).coerceAtLeast(radius), midY)
                    drawPath(
                        path = inactivePath,
                        color = inactiveColor,
                        style = Stroke(width = strokeW, cap = StrokeCap.Round),
                    )

                    activePath.reset()
                    activePath.moveTo(radius, midY)
                    var px = radius
                    val pulseStep = 2.5f
                    val pulsePeriod = 64.dp.toPx()
                    while (px <= activeW) {
                        val phaseOffset = ((px - wavePhase * 18.dp.toPx()) % pulsePeriod + pulsePeriod) % pulsePeriod
                        val norm = phaseOffset / pulsePeriod
                        val spike = when {
                            norm in 0.38f..0.43f -> -3.5.dp.toPx() * sin((norm - 0.38f) / 0.05f * PI.toFloat())
                            norm in 0.47f..0.50f -> 2.5.dp.toPx()
                            norm in 0.50f..0.54f -> -10.dp.toPx() // R-peak (sharp heartbeat spike!)
                            norm in 0.54f..0.58f -> 3.5.dp.toPx()
                            norm in 0.62f..0.70f -> -3.dp.toPx() * sin((norm - 0.62f) / 0.08f * PI.toFloat())
                            else -> 0f
                        }
                        activePath.lineTo(px, midY + spike)
                        px += pulseStep
                    }
                    drawPath(
                        path = activePath,
                        color = activeColor,
                        style = Stroke(width = strokeW, cap = StrokeCap.Round),
                    )
                    val thumbX = activeW.coerceIn(radius, (w - radius).coerceAtLeast(radius))
                    drawCircle(
                        color = Color.White.copy(alpha = 0.25f),
                        radius = 10.dp.toPx(),
                        center = Offset(thumbX, midY),
                    )
                    drawCircle(
                        color = Color.White,
                        radius = 7.dp.toPx(),
                        center = Offset(thumbX, midY),
                    )
                }
            }
        }
    }
}

private fun formatDuration(ms: Long): String {
    if (ms <= 0L) return "0:00"
    val totalSeconds = ms / 1000L
    val minutes = totalSeconds / 60L
    val seconds = totalSeconds % 60L
    return "$minutes:${seconds.toString().padStart(2, '0')}"
}

private fun Modifier.lyricsPinchToCover(
    enabled: Boolean,
    onReturnToCover: () -> Unit,
): Modifier = if (!enabled) {
    this
} else {
    this.pointerInput(Unit) {
        awaitPointerEventScope {
            var zoom = 1f
            while (true) {
                val event = awaitPointerEvent()
                val pressed = event.changes.count { it.pressed }
                if (pressed >= 2) {
                    val stepZoom = event.calculateZoom()
                    if (stepZoom > 0f && stepZoom.isFinite()) {
                        zoom *= stepZoom
                        event.changes.forEach { if (it.pressed) it.consume() }
                        if (zoom < 0.88f) {
                            zoom = 1f
                            onReturnToCover()
                        }
                    }
                } else {
                    zoom = 1f
                }
            }
        }
    }
}

@Composable
private fun RhythmEditControlsCard(
    visible: Boolean,
    hazeState: HazeState,
    onDismiss: () -> Unit,
) {
    val progressStyle by PlayerSettings.progressLineStyle.collectAsStateWithLifecycle()
    val playerArtShapeName by PlayerSettings.expressivePlayerArtShape.collectAsStateWithLifecycle()
    val beatImpulse by PlayerSettings.beatImpulse.collectAsStateWithLifecycle()
    val liveGradient by PlayerSettings.liveSongColorGradient.collectAsStateWithLifecycle()
    val hideVolumeBar by PlayerSettings.hideVolumeBar.collectAsStateWithLifecycle()
    val hideSongStatus by PlayerSettings.hideSongStatus.collectAsStateWithLifecycle()

    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val titleColor = if (isDark) Color.White else Color(0xFF121215)
    val subColor = if (isDark) Color.White.copy(alpha = 0.60f) else Color(0xFF555562)
    val accent = MaterialTheme.colorScheme.primary
    val chipBg = if (isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.05f)

    RhythmBottomPopupSheet(
        visible = visible,
        onDismiss = onDismiss,
        hazeState = hazeState,
        title = "Edit Controls",
        subtitle = "Poster, seekbar & motion",
        maxWidth = 480.dp,
        maxHeight = 620.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                text = "POSTER STYLE",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp),
                color = subColor,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf(
                    "Flower" to "Flower",
                    "8-Leaf Clover" to "Clover",
                    "Squircle" to "Rounded",
                    "Circle" to "Disc",
                ).forEach { (key, label) ->
                    val normalized = if (playerArtShapeName == "Full Screen" || playerArtShapeName == "Rounded") "Squircle" else playerArtShapeName
                    val selected = normalized == key
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (selected) accent else chipBg)
                            .clickable { PlayerSettings.setExpressivePlayerArtShape(key) }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = if (selected) Color.White else titleColor,
                            maxLines = 1,
                        )
                    }
                }
            }

            Text(
                text = "SEEKBAR STYLE",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp),
                color = subColor,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ProgressLineStyle.entries.forEach { style ->
                    val selected = progressStyle == style
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (selected) accent else chipBg)
                            .clickable { PlayerSettings.setProgressLineStyle(style) }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = style.label,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = if (selected) Color.White else titleColor,
                            maxLines = 1,
                        )
                    }
                }
            }

            RhythmSettingSwitchRow(
                icon = Icons.Rounded.GraphicEq,
                title = "Beat Impulse",
                subtitle = "Pulse artwork with live bass & beat peaks",
                checked = beatImpulse,
                onCheckedChange = { PlayerSettings.setBeatImpulse(it) },
            )
            RhythmSettingSwitchRow(
                icon = Icons.Rounded.Tune,
                title = "Live Song Color Gradient",
                subtitle = "Adapt glow & lyric highlight to album art",
                checked = liveGradient,
                onCheckedChange = { PlayerSettings.setLiveSongColorGradient(it) },
            )
            RhythmSettingSwitchRow(
                icon = Icons.Rounded.VolumeUp,
                title = "Show Quick Volume Strip",
                subtitle = "Display inline output & volume indicator",
                checked = !hideVolumeBar,
                onCheckedChange = { PlayerSettings.setHideVolumeBar(!it) },
            )
            RhythmSettingSwitchRow(
                icon = Icons.Rounded.MusicNote,
                title = "Minimal Header Mode",
                subtitle = "Hide quality & playback status badges",
                checked = hideSongStatus,
                onCheckedChange = { PlayerSettings.setHideSongStatus(it) },
            )
        }
    }
}

@Composable
private fun RhythmEqualizerCard(
    visible: Boolean,
    hazeState: HazeState,
    onDismiss: () -> Unit,
) {
    val eqEnabled by PlayerSettings.equalizerEnabled.collectAsStateWithLifecycle()
    val bands by PlayerSettings.equalizerBands.collectAsStateWithLifecycle()
    val presetName by PlayerSettings.equalizerPresetName.collectAsStateWithLifecycle()
    val balance by PlayerSettings.equalizerBalance.collectAsStateWithLifecycle()

    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val titleColor = if (isDark) Color.White else Color(0xFF121215)
    val subColor = if (isDark) Color.White.copy(alpha = 0.60f) else Color(0xFF555562)
    val accent = MaterialTheme.colorScheme.primary
    val chipBg = if (isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.05f)
    val cardBg = if (isDark) Color.White.copy(alpha = 0.07f) else Color.Black.copy(alpha = 0.04f)
    val presets = remember { EqualizerPreset.entries.filter { it != EqualizerPreset.CUSTOM } }
    val bandLabels = remember {
        EqLayout.MANUAL_BANDS_HZ.map { hz ->
            if (hz >= 1000f) {
                val khz = hz / 1000f
                if (khz % 1f == 0f) "${khz.toInt()} kHz" else "$khz kHz"
            } else {
                "${hz.toInt()} Hz"
            }
        }
    }
    val maxRange = EqLayout.MANUAL_RANGE_DB

    RhythmBottomPopupSheet(
        visible = visible,
        onDismiss = onDismiss,
        hazeState = hazeState,
        title = "Equalizer",
        subtitle = if (eqEnabled) {
            presetName.replace('_', ' ').lowercase().replaceFirstChar { it.uppercase() }
        } else {
            "Bypassed · Tap to enable"
        },
        maxWidth = 480.dp,
        maxHeight = 640.dp,
        headerEnd = {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .background(chipBg)
                    .clickable {
                        PlayerSettings.setEqualizerEnabled(true)
                        PlayerSettings.applyEqualizerPreset(EqualizerPreset.FLAT.name)
                    }
                    .padding(horizontal = 10.dp, vertical = 6.dp),
            ) {
                Text(
                    text = "Reset",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = titleColor,
                )
            }
        },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            RhythmSettingSwitchRow(
                icon = Icons.Rounded.GraphicEq,
                title = "Enable Equalizer",
                subtitle = if (eqEnabled) "Active on live PCM pipeline" else "Pass-through studio flat audio",
                checked = eqEnabled,
                onCheckedChange = { PlayerSettings.setEqualizerEnabled(it) },
            )

            Text(
                text = "PRESETS",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp),
                color = subColor,
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                presets.forEach { preset ->
                    val selected = eqEnabled && presetName == preset.name
                    val label = preset.name.replace('_', ' ').lowercase()
                        .split(' ')
                        .joinToString(" ") { w -> w.replaceFirstChar { it.uppercase() } }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (selected) accent else chipBg)
                            .clickable {
                                PlayerSettings.setEqualizerEnabled(true)
                                PlayerSettings.applyEqualizerPreset(preset.name)
                            }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = if (selected) Color.White else titleColor,
                        )
                    }
                }
            }

            Text(
                text = "FREQUENCY BANDS",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp),
                color = subColor,
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(cardBg)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                bandLabels.forEachIndexed { idx, hzLabel ->
                    val currentDb = bands.getOrElse(idx) { 0f }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = hzLabel,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = titleColor,
                            modifier = Modifier.width(52.dp),
                        )
                        Slider(
                            value = currentDb,
                            onValueChange = { nextDb ->
                                val mutable = List(bandLabels.size) { i ->
                                    if (i == idx) nextDb else bands.getOrElse(i) { 0f }
                                }
                                if (!eqEnabled) PlayerSettings.setEqualizerEnabled(true)
                                PlayerSettings.setEqualizerBands(mutable)
                            },
                            valueRange = -maxRange..maxRange,
                            modifier = Modifier.weight(1f),
                            colors = SliderDefaults.colors(
                                thumbColor = accent,
                                activeTrackColor = accent,
                                inactiveTrackColor = if (isDark) Color.White.copy(alpha = 0.16f) else Color.Black.copy(alpha = 0.12f),
                            ),
                        )
                        val rounded = (currentDb * 10).toInt() / 10f
                        Text(
                            text = if (rounded > 0f) "+$rounded" else "$rounded",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                            color = subColor,
                            modifier = Modifier.width(42.dp),
                            textAlign = TextAlign.End,
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(cardBg)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Channel Balance",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = titleColor,
                    )
                    Text(
                        text = when {
                            balance < -0.05f -> "L ${((-balance) * 100).toInt()}%"
                            balance > 0.05f -> "R ${(balance * 100).toInt()}%"
                            else -> "Center"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = subColor,
                    )
                }
                Slider(
                    value = balance,
                    onValueChange = { next ->
                        if (!eqEnabled) PlayerSettings.setEqualizerEnabled(true)
                        PlayerSettings.setEqualizerBalance(if (kotlin.math.abs(next) < 0.04f) 0f else next)
                    },
                    valueRange = -1f..1f,
                    colors = SliderDefaults.colors(
                        thumbColor = accent,
                        activeTrackColor = accent,
                        inactiveTrackColor = if (isDark) Color.White.copy(alpha = 0.16f) else Color.Black.copy(alpha = 0.12f),
                    ),
                )
            }
        }
    }
}

@Composable
private fun RhythmSleepTimerCard(
    visible: Boolean,
    hazeState: HazeState,
    onDismiss: () -> Unit,
) {
    val activeMinutes by PlayerPlatform.host.sleepTimerActiveMinutes.collectAsStateWithLifecycle()
    val afterTrack by PlayerPlatform.host.sleepTimerAfterTrack.collectAsStateWithLifecycle()
    val deadlineMs by PlayerPlatform.host.sleepTimerDeadlineMs.collectAsStateWithLifecycle()
    var remainingMs by remember { mutableStateOf<Long?>(null) }

    LaunchedEffect(visible, deadlineMs, afterTrack, activeMinutes) {
        if (!visible) return@LaunchedEffect
        while (true) {
            remainingMs = PlayerPlatform.host.sleepTimerRemainingMs()
            delay(1000L)
        }
    }

    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val titleColor = if (isDark) Color.White else Color(0xFF121215)
    val subColor = if (isDark) Color.White.copy(alpha = 0.62f) else Color(0xFF555562)
    val accent = MaterialTheme.colorScheme.primary
    val chipBg = if (isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.05f)

    val statusText = when {
        afterTrack -> "Stops at end of current track"
        remainingMs != null && remainingMs!! > 0L -> {
            val totalSec = remainingMs!! / 1000L
            val m = totalSec / 60L
            val s = totalSec % 60L
            "Pauses in $m:${s.toString().padStart(2, '0')}"
        }
        activeMinutes != null -> "${activeMinutes}m active"
        else -> "Timer is off"
    }

    val minuteOptions = remember { listOf(5, 10, 15, 20, 30, 45, 60) }

    RhythmBottomPopupSheet(
        visible = visible,
        onDismiss = onDismiss,
        hazeState = hazeState,
        title = "Sleep Timer",
        subtitle = statusText,
        maxWidth = 460.dp,
        maxHeight = 520.dp,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            minuteOptions.chunked(3).forEach { rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    rowItems.forEach { mins ->
                        val selected = !afterTrack && activeMinutes == mins
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (selected) accent else chipBg)
                                .clickable { PlayerPlatform.host.startSleepTimer(mins) }
                                .padding(vertical = 12.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "$mins min",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = if (selected) Color.White else titleColor,
                            )
                        }
                    }
                    repeat(3 - rowItems.size) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (afterTrack) accent else chipBg)
                    .clickable { PlayerPlatform.host.startSleepTimerAfterTrack() }
                    .padding(horizontal = 16.dp, vertical = 13.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "Stop After Current Track",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = if (afterTrack) Color.White else titleColor,
                )
            }

            if (activeMinutes != null || afterTrack) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFFDC2626).copy(alpha = 0.16f))
                        .clickable { PlayerPlatform.host.cancelSleepTimer() }
                        .padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "Turn Off Timer",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color(0xFFEF4444),
                    )
                }
            }
        }
    }
}

@Composable
private fun RhythmMainBottomDock(
    repeatMode: Int,
    onCycleRepeat: () -> Unit,
    abActiveForTrack: Boolean,
    abHasStart: Boolean,
    abHasEnd: Boolean,
    onToggleAbLoop: () -> Unit,
    shuffleEnabled: Boolean,
    onToggleShuffle: () -> Unit,
    queueActive: Boolean,
    onOpenQueue: () -> Unit,
    moreActive: Boolean,
    onOpenMore: () -> Unit,
    primaryAccent: Color,
    activeDockContent: Color,
    dockGlass: Color,
    iconTint: Color,
    compact: Boolean,
    modifier: Modifier = Modifier,
) {
    val btnHeight = if (compact) 44.dp else 52.dp
    val btnRadius = if (compact) 14.dp else 16.dp
    val iconSize = if (compact) 20.dp else 22.dp
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // 1. Repeat Loop (Off -> All -> One) directly in the main player
        val repeatActive = repeatMode != 0
        Box(
            modifier = Modifier
                .weight(1f)
                .height(btnHeight)
                .clip(RoundedCornerShape(btnRadius))
                .background(if (repeatActive) primaryAccent else dockGlass)
                .clickable(onClick = onCycleRepeat),
            contentAlignment = Alignment.Center,
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = if (repeatMode == 1) {
                        androidx.compose.material.icons.Icons.Rounded.RepeatOne
                    } else {
                        Icons.Rounded.Repeat
                    },
                    contentDescription = when (repeatMode) {
                        1 -> "Repeat One"
                        2 -> "Repeat All"
                        else -> "Repeat Off"
                    },
                    tint = if (repeatActive) activeDockContent else iconTint,
                    modifier = Modifier.size(iconSize),
                )
                if (repeatMode == 2) {
                    Text(
                        text = "ALL",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.ExtraBold),
                        color = activeDockContent,
                    )
                }
            }
        }

        // 2. A-B Section Loop directly in the main player (tap: Set A -> Set B -> Clear)
        Box(
            modifier = Modifier
                .weight(1f)
                .height(btnHeight)
                .clip(RoundedCornerShape(btnRadius))
                .background(
                    when {
                        abActiveForTrack && abHasStart && abHasEnd -> primaryAccent
                        abActiveForTrack && abHasStart -> primaryAccent.copy(alpha = 0.28f)
                        else -> dockGlass
                    },
                )
                .clickable(onClick = onToggleAbLoop),
            contentAlignment = Alignment.Center,
        ) {
            val abLabel = when {
                abActiveForTrack && abHasStart && abHasEnd -> "A-B"
                abActiveForTrack && abHasStart -> "A->"
                else -> "A-B"
            }
            Text(
                text = abLabel,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.4.sp,
                ),
                color = if (abActiveForTrack && abHasStart && abHasEnd) activeDockContent else iconTint,
                maxLines = 1,
            )
        }

        // 3. Shuffle
        Box(
            modifier = Modifier
                .weight(1f)
                .height(btnHeight)
                .clip(RoundedCornerShape(btnRadius))
                .background(if (shuffleEnabled) primaryAccent else dockGlass)
                .clickable(onClick = onToggleShuffle),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.Shuffle,
                contentDescription = "Shuffle",
                tint = if (shuffleEnabled) activeDockContent else iconTint,
                modifier = Modifier.size(iconSize),
            )
        }

        // 4. Queue
        Box(
            modifier = Modifier
                .weight(1f)
                .height(btnHeight)
                .clip(RoundedCornerShape(btnRadius))
                .background(if (queueActive) primaryAccent else dockGlass)
                .clickable(onClick = onOpenQueue),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = BitChordIcons.Queue,
                contentDescription = "Queue",
                tint = if (queueActive) activeDockContent else iconTint,
                modifier = Modifier.size(iconSize),
            )
        }

        // 5. Player Options (More)
        Box(
            modifier = Modifier
                .weight(1f)
                .height(btnHeight)
                .clip(RoundedCornerShape(btnRadius))
                .background(if (moreActive) primaryAccent else dockGlass)
                .clickable(onClick = onOpenMore),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.MoreVert,
                contentDescription = "Player Options",
                tint = if (moreActive) activeDockContent else iconTint,
                modifier = Modifier.size(iconSize),
            )
        }
    }
}

/**
 * Classic Hush bottom-up popup sheet (pops upward from the bottom edge and
 * dismisses downward via drag gesture, scrim tap, or Close button).
 */
@Composable
private fun RhythmBottomPopupSheet(
    visible: Boolean,
    onDismiss: () -> Unit,
    @Suppress("UNUSED_PARAMETER") hazeState: dev.chrisbanes.haze.HazeState,
    title: String,
    subtitle: String? = null,
    maxWidth: androidx.compose.ui.unit.Dp = 480.dp,
    maxHeight: androidx.compose.ui.unit.Dp = 620.dp,
    headerEnd: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val sheetContainer = if (isDark) Color(0xFF17181E) else Color(0xFFF6F5FA)
    val sheetBorder = if (isDark) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.08f)
    val handleColor = if (isDark) Color.White.copy(alpha = 0.34f) else Color.Black.copy(alpha = 0.22f)
    val closeChipBg = if (isDark) Color.White.copy(alpha = 0.10f) else Color.Black.copy(alpha = 0.07f)
    val titleColor = if (isDark) Color.White else Color(0xFF141418)
    val subColor = if (isDark) Color.White.copy(alpha = 0.68f) else Color(0xFF5A5A66)

    var dragOffsetPx by remember(visible) { mutableFloatStateOf(0f) }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(180)) +
            slideInVertically(
                animationSpec = spring(dampingRatio = 0.84f, stiffness = 420f),
                initialOffsetY = { it },
            ),
        exit = fadeOut(tween(150)) +
            slideOutVertically(
                animationSpec = spring(dampingRatio = 0.92f, stiffness = 460f),
                targetOffsetY = { it },
            ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.48f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss,
                ),
            contentAlignment = Alignment.BottomCenter,
        ) {
            val sheetShape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
            Column(
                modifier = Modifier
                    .widthIn(max = maxWidth)
                    .fillMaxWidth()
                    .heightIn(max = maxHeight)
                    .offset { IntOffset(0, dragOffsetPx.roundToInt().coerceAtLeast(0)) }
                    .clip(sheetShape)
                    .background(sheetContainer)
                    .border(1.dp, sheetBorder, sheetShape)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {},
                    )
                    .navigationBarsPadding()
                    .padding(horizontal = 18.dp, vertical = 12.dp),
            ) {
                // Drag Handle + Downward Swipe Dismiss Zone
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .pointerInput(onDismiss) {
                            detectVerticalDragGestures(
                                onDragEnd = {
                                    if (dragOffsetPx > 140f) {
                                        onDismiss()
                                    }
                                    dragOffsetPx = 0f
                                },
                                onDragCancel = { dragOffsetPx = 0f },
                                onVerticalDrag = { _, dragAmount ->
                                    dragOffsetPx = (dragOffsetPx + dragAmount).coerceAtLeast(0f)
                                },
                            )
                        },
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        modifier = Modifier
                            .width(40.dp)
                            .height(4.5.dp)
                            .clip(CircleShape)
                            .background(handleColor),
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = titleColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (!subtitle.isNullOrBlank()) {
                                Text(
                                    text = subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = subColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            headerEnd?.invoke()
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(closeChipBg)
                                    .clickable(onClick = onDismiss),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Close",
                                    tint = titleColor,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                }
                content()
            }
        }
    }
}

