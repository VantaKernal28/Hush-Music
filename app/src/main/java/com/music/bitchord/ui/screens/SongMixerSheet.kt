package com.music.bitchord.ui.screens

import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.music.bitchord.data.YtMusicRepository
import com.music.bitchord.data.model.SearchFilter
import com.music.bitchord.data.model.SearchResult
import com.music.bitchord.data.model.Song
import com.music.bitchord.data.settings.AppSettings
import com.music.bitchord.download.RemixExporter
import com.music.bitchord.playback.EqualizerPreset
import com.music.bitchord.playback.RemixStudioController
import dev.chrisbanes.haze.HazeState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

data class RemixPreset(
    val id: String,
    val name: String,
    val speed: Float,
    val pitch: Float,
    val crossfadeSeconds: Int,
    val djFilter: Float = 0f,
    val djEcho: Float = 0f,
    val description: String,
)

/**
 * Interactive Spotify Automix & Pro DJ Vinyl Remix Studio:
 * - Animated Remixer Mode boot/calibration loading sequence on entry
 * - Dual rotating vinyl turntables with live touch scratch/spin & true live Reverse audio mode
 * - Real-time LPF/HPF filter sweep, tape echo send, hot cues, beat loops, Key Lock
 * - Equal-power 2-Song Spotify Automix crossfader + automated blend & local WAV export
 */
@Composable
fun SongMixerSheet(
    song: Song?,
    candidateSongs: List<Song> = emptyList(),
    @Suppress("UNUSED_PARAMETER") hazeState: HazeState? = null,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    DisposableEffect(Unit) {
        RemixStudioController.setStudioOpen(true)
        onDispose {
            RemixStudioController.setStudioOpen(false)
            RemixStudioController.setScratchMultiplier(1.0f)
        }
    }

    var initializingDeck by remember { mutableStateOf(true) }
    LaunchedEffect(Unit) {
        delay(1350L)
        initializingDeck = false
    }

    val currentSpeed by AppSettings.playbackSpeed.collectAsStateWithLifecycle()
    val currentPitch by AppSettings.playbackPitch.collectAsStateWithLifecycle()
    val activePresetId by RemixStudioController.activePresetId.collectAsStateWithLifecycle()
    val primaryPlaying by RemixStudioController.primaryIsPlaying.collectAsStateWithLifecycle()
    val primaryPosMs by RemixStudioController.primaryPositionMs.collectAsStateWithLifecycle()
    val primaryDurMs by RemixStudioController.primaryDurationMs.collectAsStateWithLifecycle()

    val deckAReverse by RemixStudioController.deckAReverse.collectAsStateWithLifecycle()
    val djFilter by RemixStudioController.djFilter.collectAsStateWithLifecycle()
    val djEchoSend by RemixStudioController.djEchoSend.collectAsStateWithLifecycle()
    val crossfader by RemixStudioController.crossfader.collectAsStateWithLifecycle()
    val scratchMultiplier by RemixStudioController.scratchMultiplier.collectAsStateWithLifecycle()
    val pitchLock by RemixStudioController.pitchLock.collectAsStateWithLifecycle()
    val hotCues by RemixStudioController.hotCuesMs.collectAsStateWithLifecycle()
    val abLoopStartMs by RemixStudioController.abLoopStartMs.collectAsStateWithLifecycle()
    val abLoopEndMs by RemixStudioController.abLoopEndMs.collectAsStateWithLifecycle()

    val secondTrack by RemixStudioController.secondTrack.collectAsStateWithLifecycle()
    val secondPlaying by RemixStudioController.secondTrackPlaying.collectAsStateWithLifecycle()
    val secondLoading by RemixStudioController.secondTrackLoading.collectAsStateWithLifecycle()
    val secondPositionMs by RemixStudioController.secondTrackPositionMs.collectAsStateWithLifecycle()
    val secondDurationMs by RemixStudioController.secondTrackDurationMs.collectAsStateWithLifecycle()
    val deckAVolume by RemixStudioController.deckAVolume.collectAsStateWithLifecycle()
    val deckBVolume by RemixStudioController.deckBVolume.collectAsStateWithLifecycle()
    val deckBSpeed by RemixStudioController.deckBSpeed.collectAsStateWithLifecycle()
    val deckBPitch by RemixStudioController.deckBPitch.collectAsStateWithLifecycle()

    var studioTab by remember { mutableIntStateOf(if (secondTrack != null) 1 else 0) }
    var exporting by remember { mutableStateOf(false) }
    var exportProgress by remember { mutableFloatStateOf(0f) }
    var exportStatusMessage by remember { mutableStateOf<String?>(null) }

    var searchQuery by remember { mutableStateOf("") }
    var searchResults by remember { mutableStateOf<List<Song>>(emptyList()) }
    var searching by remember { mutableStateOf(false) }

    LaunchedEffect(searchQuery) {
        val q = searchQuery.trim()
        if (q.length < 2) {
            searchResults = emptyList()
            searching = false
            return@LaunchedEffect
        }
        searching = true
        delay(300L)
        searchResults = YtMusicRepository.search(q, SearchFilter.SONGS)
            .getOrDefault(emptyList())
            .filterIsInstance<SearchResult.Track>()
            .map { it.song }
            .filter { it.videoId != song?.videoId }
            .take(12)
        searching = false
    }

    val presets = remember {
        listOf(
            RemixPreset("orig", "Original", 1.0f, 1.0f, 0, 0f, 0f, "Studio flat"),
            RemixPreset("automix_club", "Automix Club", 1.06f, 1.0f, 6, 0f, 0.12f, "Spotify club groove"),
            RemixPreset("slow_rev", "Slowed + Reverb", 0.85f, 0.88f, 4, -0.18f, 0.45f, "Deep mellow haze"),
            RemixPreset("nightcore", "Nightcore", 1.25f, 1.25f, 0, 0.12f, 0f, "High-energy lift"),
            RemixPreset("bass_boost", "Bass Drop", 1.0f, 1.0f, 0, -0.35f, 0.15f, "Punchy low-end warmth"),
            RemixPreset("vaporwave", "Vaporwave", 0.80f, 0.78f, 5, -0.25f, 0.55f, "Dreamy VHS echo"),
        )
    }

    fun applyPreset(preset: RemixPreset) {
        AppSettings.setPlaybackSpeed(preset.speed)
        AppSettings.setPlaybackPitch(if (pitchLock) 1.0f else preset.pitch)
        AppSettings.setCrossfadeSeconds(preset.crossfadeSeconds)
        RemixStudioController.setDjFilter(preset.djFilter)
        RemixStudioController.setDjEchoSend(preset.djEcho)
        when (preset.id) {
            "bass_boost", "slow_rev" -> {
                RemixStudioController.setActivePreset(preset.id, appliedEqByPreset = true)
                RemixStudioController.applyEqPresetFromRemix(EqualizerPreset.BASS_BOOST)
            }
            "orig" -> {
                if (RemixStudioController.presetAppliedEq) {
                    AppSettings.setEqualizerEnabled(false)
                    AppSettings.setEqualizerPreset(EqualizerPreset.FLAT)
                }
                RemixStudioController.setActivePreset("orig", appliedEqByPreset = false)
            }
            else -> {
                if (RemixStudioController.presetAppliedEq) {
                    AppSettings.setEqualizerEnabled(false)
                    AppSettings.setEqualizerPreset(EqualizerPreset.FLAT)
                }
                RemixStudioController.setActivePreset(preset.id, appliedEqByPreset = false)
            }
        }
    }

    val primary = MaterialTheme.colorScheme.primary
    val surfaceBox = Color.White.copy(alpha = 0.06f)
    val borderColor = Color.White.copy(alpha = 0.12f)
    val sheetEnterFrac = remember { Animatable(1f) }
    LaunchedEffect(Unit) {
        sheetEnterFrac.animateTo(0f, tween(320, easing = FastOutSlowInEasing))
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.58f * (1f - sheetEnterFrac.value)))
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
                .widthIn(max = 560.dp)
                .fillMaxWidth()
                .heightIn(max = 780.dp)
                .graphicsLayer { translationY = sheetEnterFrac.value * size.height.coerceAtLeast(360f) }
                .clip(sheetShape)
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFF15161F), Color(0xFF0D0E14)),
                    ),
                )
                .border(1.dp, borderColor, sheetShape)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {},
                )
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 14.dp),
        ) {
            // Handle & DJ Header
            Box(
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .width(42.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.30f)),
            )
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "DJ Automix Console",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = Color.White,
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(primary.copy(alpha = 0.25f))
                                .padding(horizontal = 6.dp, vertical = 2.dp),
                        ) {
                            Text(
                                text = if (deckAReverse) "REV ON" else if (secondTrack != null) "2-DECK" else "LIVE DSP",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                                color = if (deckAReverse) Color(0xFFF43F5E) else primary,
                            )
                        }
                    }
                    Text(
                        text = song?.title ?: "Select a track",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.62f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.White.copy(alpha = 0.10f))
                            .clickable {
                                AppSettings.setCrossfadeSeconds(0)
                                RemixStudioController.resetForNewTrack()
                                exportStatusMessage = null
                            }
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                            Text("Reset", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = Color.White)
                        }
                    }
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.12f))
                            .clickable(onClick = onDismiss),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close", tint = Color.White, modifier = Modifier.size(18.dp))
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            AnimatedContent(
                targetState = initializingDeck,
                transitionSpec = {
                    (fadeIn(tween(340)) + scaleIn(initialScale = 0.94f, animationSpec = tween(340))) togetherWith
                        fadeOut(tween(240))
                },
                label = "remixBootSequence",
                modifier = Modifier.fillMaxWidth().weight(1f, fill = false),
            ) { isBooting ->
                if (isBooting) {
                    RemixerLoadingAnimation(song = song, accent = primary)
                } else {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        // Mode Tabs: Single Deck FX vs 2-Deck Automix
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color.White.copy(alpha = 0.08f))
                                .padding(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            listOf("Vinyl Deck & FX" to 0, "Spotify 2-Deck Mix" to 1).forEach { (label, idx) ->
                                val selected = studioTab == idx
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (selected) primary else Color.Transparent)
                                        .clickable { studioTab = idx }
                                        .padding(vertical = 8.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        ),
                                        color = if (selected) MaterialTheme.colorScheme.onPrimary else Color.White.copy(alpha = 0.72f),
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(12.dp))

                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f, fill = false),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            // Interactive Spinning Vinyl Deck(s)
                            item(key = "vinyl_turntables") {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    DjVinylDeckCard(
                                        title = "DECK A",
                                        song = song,
                                        isPlaying = primaryPlaying,
                                        speed = currentSpeed * scratchMultiplier,
                                        isReverse = deckAReverse,
                                        accent = primary,
                                        surfaceBox = surfaceBox,
                                        borderColor = borderColor,
                                        modifier = Modifier.weight(1f),
                                        onScratchDelta = { deltaX ->
                                            if (deltaX < -2.5f) {
                                                RemixStudioController.setDeckAReverse(true, 1.45f)
                                            } else if (deltaX > 2.5f) {
                                                RemixStudioController.setDeckAReverse(false)
                                                RemixStudioController.setScratchMultiplier(1.38f)
                                            }
                                        },
                                        onScratchEnd = { wasDraggedBackward ->
                                            RemixStudioController.setScratchMultiplier(1.0f)
                                            if (wasDraggedBackward && !deckAReverse) {
                                                RemixStudioController.setDeckAReverse(false)
                                            }
                                        },
                                    )
                                    if (studioTab == 1) {
                                        DjVinylDeckCard(
                                            title = "DECK B",
                                            song = secondTrack,
                                            isPlaying = secondPlaying,
                                            speed = deckBSpeed,
                                            isReverse = false,
                                            accent = MaterialTheme.colorScheme.secondary,
                                            surfaceBox = surfaceBox,
                                            borderColor = borderColor,
                                            modifier = Modifier.weight(1f),
                                            onTapPlatter = {
                                                if (secondTrack != null) RemixStudioController.toggleSecondTrackPlayPause()
                                            },
                                        )
                                    }
                                }
                            }

                            // Turntable Transport Strip: Reverse, Backspin, Brake, Key Lock
                            item(key = "dj_actions") {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    DjActionChip(
                                        label = if (deckAReverse) "REV ON" else "REVERSE",
                                        icon = Icons.Rounded.FastRewind,
                                        active = deckAReverse,
                                        activeColor = Color(0xFFF43F5E),
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        RemixStudioController.setDeckAReverse(!deckAReverse, 1.0f)
                                    }
                                    DjActionChip(
                                        label = "BACKSPIN",
                                        active = false,
                                        activeColor = primary,
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        scope.launch {
                                            val prevRev = deckAReverse
                                            RemixStudioController.setDeckAReverse(true, 2.2f)
                                            delay(750L)
                                            RemixStudioController.setDeckAReverse(prevRev, 1.0f)
                                        }
                                    }
                                    DjActionChip(
                                        label = "BRAKE",
                                        active = scratchMultiplier < 0.8f,
                                        activeColor = Color(0xFFF59E0B),
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        scope.launch {
                                            RemixStudioController.setScratchMultiplier(0.35f)
                                            delay(650L)
                                            RemixStudioController.setScratchMultiplier(1.0f)
                                        }
                                    }
                                    DjActionChip(
                                        label = "KEY LOCK",
                                        icon = Icons.Rounded.Lock,
                                        active = pitchLock,
                                        activeColor = primary,
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        val next = !pitchLock
                                        RemixStudioController.setPitchLock(next)
                                        if (next) AppSettings.setPlaybackPitch(1.0f)
                                    }
                                }
                            }

                            // Spotify-style Presets Strip
                            item(key = "spotify_presets") {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    presets.forEach { preset ->
                                        val active = activePresetId == preset.id
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(14.dp))
                                                .background(if (active) primary else Color.White.copy(alpha = 0.08f))
                                                .border(1.dp, if (active) primary else borderColor, RoundedCornerShape(14.dp))
                                                .clickable { applyPreset(preset) }
                                                .padding(horizontal = 12.dp, vertical = 8.dp),
                                        ) {
                                            Text(
                                                text = preset.name,
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                color = if (active) MaterialTheme.colorScheme.onPrimary else Color.White,
                                            )
                                        }
                                    }
                                }
                            }

                            // 2-Deck Crossfader & Live Auto-Blend when Deck B tab / loaded
                            if (studioTab == 1) {
                                item(key = "crossfader_deck_b") {
                                    DjCrossfaderPanel(
                                        crossfader = crossfader,
                                        deckAVolume = deckAVolume,
                                        deckBVolume = deckBVolume,
                                        secondTrack = secondTrack,
                                        secondPlaying = secondPlaying,
                                        secondLoading = secondLoading,
                                        secondPositionMs = secondPositionMs,
                                        secondDurationMs = secondDurationMs,
                                        deckBSpeed = deckBSpeed,
                                        deckBPitch = deckBPitch,
                                        primary = primary,
                                        surfaceBox = surfaceBox,
                                        borderColor = borderColor,
                                        searchQuery = searchQuery,
                                        onSearchQueryChange = { searchQuery = it },
                                        searching = searching,
                                        searchResults = searchResults,
                                        candidateSongs = candidateSongs,
                                        onAutoCrossfade = {
                                            scope.launch {
                                                val target = if (crossfader < 0.5f) 1f else 0f
                                                val anim = Animatable(crossfader)
                                                anim.animateTo(target, tween(4500, easing = FastOutSlowInEasing)) {
                                                    RemixStudioController.setCrossfader(value)
                                                }
                                            }
                                        },
                                    )
                                }
                            }

                            // Filter Sweep + Tape Echo + Tempo/Pitch Console
                            item(key = "dsp_knobs") {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(18.dp))
                                        .background(surfaceBox)
                                        .border(1.dp, borderColor, RoundedCornerShape(18.dp))
                                        .padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    DjSliderRow(
                                        label = "DJ Filter (LPF <-> HPF)",
                                        valueLabel = when {
                                            djFilter < -0.05f -> "LPF ${(-djFilter * 100).roundToInt()}%"
                                            djFilter > 0.05f -> "HPF ${(djFilter * 100).roundToInt()}%"
                                            else -> "Flat"
                                        },
                                        value = djFilter,
                                        range = -1f..1f,
                                        accent = Color(0xFF38BDF8),
                                    ) { RemixStudioController.setDjFilter(it) }

                                    DjSliderRow(
                                        label = "Echo / Dub Space",
                                        valueLabel = "${(djEchoSend * 100).roundToInt()}%",
                                        value = djEchoSend,
                                        range = 0f..1f,
                                        accent = Color(0xFFA855F7),
                                    ) { RemixStudioController.setDjEchoSend(it) }

                                    DjSliderRow(
                                        label = "Deck A Tempo / Speed",
                                        valueLabel = "${(currentSpeed * 100).roundToInt()}%",
                                        value = currentSpeed,
                                        range = 0.5f..1.5f,
                                        accent = primary,
                                    ) {
                                        AppSettings.setPlaybackSpeed(it)
                                        if (pitchLock) AppSettings.setPlaybackPitch(1.0f)
                                    }

                                    DjSliderRow(
                                        label = "Deck A Pitch Shift",
                                        valueLabel = "${(currentPitch * 100).roundToInt()}%",
                                        value = currentPitch,
                                        range = 0.5f..1.5f,
                                        accent = Color(0xFF34D399),
                                    ) {
                                        if (pitchLock) RemixStudioController.setPitchLock(false)
                                        AppSettings.setPlaybackPitch(it)
                                    }
                                }
                            }

                            // Performance Hot Cues & Instant Beat Loop Pads
                            if (song != null) {
                                item(key = "dj_pads") {
                                    DjPerformancePads(
                                        songId = song.videoId,
                                        positionMs = primaryPosMs,
                                        durationMs = primaryDurMs,
                                        hotCues = hotCues,
                                        abLoopStartMs = abLoopStartMs,
                                        abLoopEndMs = abLoopEndMs,
                                        accent = primary,
                                        surfaceBox = surfaceBox,
                                        borderColor = borderColor,
                                    )
                                }
                            }

                            // Export / Save Remix WAV Card
                            if (song != null) {
                                item(key = "export_wav") {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(18.dp))
                                            .background(surfaceBox)
                                            .border(1.dp, borderColor, RoundedCornerShape(18.dp))
                                            .padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        if (exporting) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                            ) {
                                                Text("Mastering DJ Remix WAV...", color = Color.White, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                                                Text("${(exportProgress * 100).roundToInt()}%", color = primary, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                                            }
                                            LinearProgressIndicator(
                                                progress = { exportProgress.coerceIn(0f, 1f) },
                                                modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
                                            )
                                        } else {
                                            exportStatusMessage?.let { msg ->
                                                Text(msg, color = primary, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium))
                                            }
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(14.dp))
                                                    .background(primary)
                                                    .clickable {
                                                        exporting = true
                                                        exportProgress = 0.02f
                                                        exportStatusMessage = null
                                                        scope.launch {
                                                            val result = RemixExporter.exportRemixToDevice(
                                                                context = context,
                                                                primarySong = song,
                                                                secondTrack = secondTrack,
                                                                speed = currentSpeed,
                                                                pitch = currentPitch,
                                                                deckAVolume = deckAVolume,
                                                                deckBVolume = deckBVolume,
                                                                deckBSpeed = deckBSpeed,
                                                                deckBPitch = deckBPitch,
                                                                reverseDeckA = deckAReverse,
                                                                djFilter = djFilter,
                                                                djEchoSend = djEchoSend,
                                                                onProgress = { exportProgress = it },
                                                            )
                                                            exporting = false
                                                            result.onSuccess { savedLabel ->
                                                                exportStatusMessage = "Saved to $savedLabel"
                                                                Toast.makeText(context, "Remix saved to $savedLabel", Toast.LENGTH_LONG).show()
                                                            }.onFailure { err ->
                                                                exportStatusMessage = err.message ?: "Export failed"
                                                                Toast.makeText(context, exportStatusMessage, Toast.LENGTH_SHORT).show()
                                                            }
                                                        }
                                                    }
                                                    .padding(vertical = 13.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.Center,
                                            ) {
                                                Icon(Icons.Rounded.Download, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(18.dp))
                                                Spacer(Modifier.width(8.dp))
                                                Text(
                                                    text = if (secondTrack != null) "Render & Save 2-Deck Remix" else "Render & Save DJ Remix",
                                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                                    color = MaterialTheme.colorScheme.onPrimary,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Animated Vinyl Spin-Up & Deck Calibration Loading Animation on opening Remix Mode. */
@Composable
private fun RemixerLoadingAnimation(song: Song?, accent: Color) {
    val inf = rememberInfiniteTransition(label = "remixLoading")
    val spinDeg by inf.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(900, easing = LinearEasing), RepeatMode.Restart),
        label = "spin",
    )
    val eqPulse by inf.animateFloat(
        initialValue = 0.25f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(380, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "eqPulse",
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(320.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(136.dp)) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val r = size.minDimension / 2f
                drawCircle(color = Color(0xFF1E202C), radius = r)
                drawCircle(color = Color.White.copy(alpha = 0.08f), radius = r * 0.78f, style = Stroke(2f))
                drawCircle(color = Color.White.copy(alpha = 0.06f), radius = r * 0.62f, style = Stroke(2f))
                drawArc(
                    color = accent,
                    startAngle = spinDeg,
                    sweepAngle = 110f,
                    useCenter = false,
                    style = Stroke(width = 6f, cap = StrokeCap.Round),
                )
            }
            AsyncImage(
                model = song?.thumbnailUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(56.dp)
                    .graphicsLayer { rotationZ = spinDeg }
                    .clip(CircleShape),
            )
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(Color.White),
            )
        }
        Spacer(Modifier.height(18.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.Bottom,
            modifier = Modifier.height(26.dp),
        ) {
            listOf(0.55f, 1.0f, 0.72f, 0.92f, 0.60f, 0.85f).forEachIndexed { idx, base ->
                val frac = (base * (0.4f + 0.6f * if (idx % 2 == 0) eqPulse else (1.25f - eqPulse))).coerceIn(0.2f, 1f)
                Box(
                    modifier = Modifier
                        .width(5.dp)
                        .height((24f * frac).dp)
                        .clip(CircleShape)
                        .background(accent),
                )
            }
        }
        Spacer(Modifier.height(14.dp))
        Text(
            text = "SPINNING UP REMIX DECKS",
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold, letterSpacing = 1.6.sp),
            color = Color.White,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = "Calibrating Vinyl Platter · Reverse Buffer · Automix DSP",
            style = MaterialTheme.typography.bodySmall,
            color = Color.White.copy(alpha = 0.60f),
        )
    }
}

/** Interactive rotating DJ Vinyl Turntable with groove rendering + scratch drag gesture. */
@Composable
private fun DjVinylDeckCard(
    title: String,
    song: Song?,
    isPlaying: Boolean,
    speed: Float,
    isReverse: Boolean,
    accent: Color,
    surfaceBox: Color,
    borderColor: Color,
    modifier: Modifier = Modifier,
    onTapPlatter: (() -> Unit)? = null,
    onScratchDelta: ((Float) -> Unit)? = null,
    onScratchEnd: ((Boolean) -> Unit)? = null,
) {
    var angleDeg by remember(song?.videoId) { mutableFloatStateOf(0f) }
    var scratchDragDir by remember { mutableIntStateOf(0) }

    LaunchedEffect(isPlaying, speed, isReverse) {
        if (!isPlaying && scratchDragDir == 0) return@LaunchedEffect
        var lastNanos = withFrameNanos { it }
        while (true) {
            val now = withFrameNanos { it }
            val dt = ((now - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.1f)
            lastNanos = now
            val dir = if (isReverse) -1f else 1f
            angleDeg = (angleDeg + dt * 110f * speed.coerceIn(0.25f, 2.5f) * dir + 360f) % 360f
        }
    }

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(surfaceBox)
            .border(1.dp, borderColor, RoundedCornerShape(18.dp))
            .padding(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(title, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold), color = accent)
            Text(
                text = if (isReverse) "REV" else "${"%.2f".format(speed)}x",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = if (isReverse) Color(0xFFF43F5E) else Color.White.copy(alpha = 0.72f),
            )
        }

        Box(
            modifier = Modifier
                .size(116.dp)
                .clip(CircleShape)
                .then(
                    if (onScratchDelta != null) {
                        Modifier.pointerInput(Unit) {
                            detectDragGestures(
                                onDragEnd = {
                                    onScratchEnd?.invoke(scratchDragDir < 0)
                                    scratchDragDir = 0
                                },
                                onDragCancel = {
                                    onScratchEnd?.invoke(false)
                                    scratchDragDir = 0
                                },
                            ) { change, drag ->
                                change.consume()
                                val delta = drag.x - drag.y * 0.4f
                                scratchDragDir = if (delta < -1f) -1 else if (delta > 1f) 1 else scratchDragDir
                                angleDeg = (angleDeg + delta * 1.4f + 360f) % 360f
                                onScratchDelta(delta)
                            }
                        }
                    } else if (onTapPlatter != null) {
                        Modifier.clickable(onClick = onTapPlatter)
                    } else Modifier,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { rotationZ = angleDeg },
            ) {
                val r = size.minDimension / 2f
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(Color(0xFF272936), Color(0xFF0E0F15)),
                    ),
                    radius = r,
                )
                for (i in 1..4) {
                    drawCircle(
                        color = Color.White.copy(alpha = if (i % 2 == 0) 0.10f else 0.05f),
                        radius = r * (0.48f + i * 0.11f),
                        style = Stroke(1.5f),
                    )
                }
                val rad = Math.toRadians(35.0)
                val sx = center.x + (r * 0.85f * cos(rad)).toFloat()
                val sy = center.y + (r * 0.85f * sin(rad)).toFloat()
                drawLine(accent.copy(alpha = 0.75f), center, Offset(sx, sy), strokeWidth = 3f)
            }
            if (song?.thumbnailUrl != null) {
                AsyncImage(
                    model = song.thumbnailUrl,
                    contentDescription = song.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(48.dp)
                        .graphicsLayer { rotationZ = angleDeg }
                        .clip(CircleShape)
                        .border(2.dp, accent, CircleShape),
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.08f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = Color.White.copy(alpha = 0.5f))
                }
            }
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF0F1016))
                    .border(1.5.dp, Color.White.copy(alpha = 0.8f), CircleShape),
            )
        }

        Text(
            text = song?.title ?: "Load Track",
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun DjActionChip(
    label: String,
    active: Boolean,
    activeColor: Color,
    modifier: Modifier = Modifier,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    onClick: () -> Unit,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (active) activeColor else Color.White.copy(alpha = 0.10f))
            .clickable(onClick = onClick)
            .padding(vertical = 9.dp, horizontal = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.ExtraBold),
                color = Color.White,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun DjSliderRow(
    label: String,
    valueLabel: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    accent: Color,
    onValueChange: (Float) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold), color = Color.White)
            Text(valueLabel, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = accent)
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = accent,
                activeTrackColor = accent,
                inactiveTrackColor = Color.White.copy(alpha = 0.15f),
            ),
        )
    }
}

@Composable
private fun DjPerformancePads(
    songId: String,
    positionMs: Long,
    durationMs: Long,
    hotCues: List<Long?>,
    abLoopStartMs: Long?,
    abLoopEndMs: Long?,
    accent: Color,
    surfaceBox: Color,
    borderColor: Color,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(surfaceBox)
            .border(1.dp, borderColor, RoundedCornerShape(18.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = "HOT CUES & BEAT LOOPS",
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp),
            color = Color.White.copy(alpha = 0.65f),
        )
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            hotCues.forEachIndexed { idx, cueMs ->
                val set = cueMs != null
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (set) accent.copy(alpha = 0.28f) else Color.White.copy(alpha = 0.08f))
                        .border(1.dp, if (set) accent else Color.Transparent, RoundedCornerShape(10.dp))
                        .clickable { RemixStudioController.setOrJumpHotCue(idx, positionMs) }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = if (cueMs != null) formatMixerMs(cueMs) else "CUE ${idx + 1}",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                        color = Color.White,
                    )
                }
            }
        }
        val activeLen = if (abLoopStartMs != null && abLoopEndMs != null) abLoopEndMs - abLoopStartMs else null
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("1/2 BEAT" to 1000L, "1 BAR" to 2000L, "2 BARS" to 4000L, "4 BARS" to 8000L).forEach { (label, lenMs) ->
                val active = activeLen != null && abs(activeLen - lenMs) < 150L
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (active) Color(0xFF10B981) else Color.White.copy(alpha = 0.08f))
                        .clickable { RemixStudioController.setBeatLoop(songId, positionMs, durationMs, lenMs) }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                        color = Color.White,
                    )
                }
            }
        }
    }
}

@Composable
private fun DjCrossfaderPanel(
    crossfader: Float,
    deckAVolume: Float,
    deckBVolume: Float,
    secondTrack: Song?,
    secondPlaying: Boolean,
    secondLoading: Boolean,
    secondPositionMs: Long,
    secondDurationMs: Long,
    deckBSpeed: Float,
    deckBPitch: Float,
    primary: Color,
    surfaceBox: Color,
    borderColor: Color,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    searching: Boolean,
    searchResults: List<Song>,
    candidateSongs: List<Song>,
    onAutoCrossfade: () -> Unit,
) {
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
            Text(
                text = "DJ CROSSFADER (A <-> B)",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp),
                color = Color.White.copy(alpha = 0.72f),
            )
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(primary.copy(alpha = 0.24f))
                    .clickable(onClick = onAutoCrossfade)
                    .padding(horizontal = 10.dp, vertical = 5.dp),
            ) {
                Text("Auto-Mix Fade", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = primary)
            }
        }
        Slider(
            value = crossfader,
            onValueChange = { RemixStudioController.setCrossfader(it) },
            valueRange = 0f..1f,
            colors = SliderDefaults.colors(
                thumbColor = Color.White,
                activeTrackColor = primary,
                inactiveTrackColor = Color.White.copy(alpha = 0.20f),
            ),
        )

        if (secondTrack == null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.White.copy(alpha = 0.08f))
                    .padding(horizontal = 12.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(Icons.Rounded.Search, contentDescription = null, tint = Color.White.copy(alpha = 0.6f), modifier = Modifier.size(16.dp))
                Box(modifier = Modifier.weight(1f)) {
                    if (searchQuery.isEmpty()) {
                        Text("Search Deck B track...", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.45f))
                    }
                    BasicTextField(
                        value = searchQuery,
                        onValueChange = onSearchQueryChange,
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodySmall.copy(color = Color.White),
                        cursorBrush = SolidColor(primary),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
            val list = if (searchQuery.trim().length >= 2) searchResults else candidateSongs.take(6)
            if (searching) {
                CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
            } else {
                list.take(5).forEach { pick ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color.White.copy(alpha = 0.05f))
                            .clickable { RemixStudioController.selectSecondTrack(pick) }
                            .padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        AsyncImage(
                            model = pick.thumbnailUrl,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.size(34.dp).clip(RoundedCornerShape(8.dp)),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(pick.title, color = Color.White, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(pick.artist, color = Color.White.copy(alpha = 0.6f), style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Text("+ Deck B", color = primary, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                    }
                }
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(secondTrack.title, color = Color.White, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("${formatMixerMs(secondPositionMs)} / ${formatMixerMs(secondDurationMs)}", color = Color.White.copy(alpha = 0.6f), style = MaterialTheme.typography.labelSmall)
                }
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(primary)
                        .clickable { RemixStudioController.toggleSecondTrackPlayPause() },
                    contentAlignment = Alignment.Center,
                ) {
                    if (secondLoading) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                    } else {
                        Icon(if (secondPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(20.dp))
                    }
                }
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.12f))
                        .clickable { RemixStudioController.selectSecondTrack(null) },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Unload", tint = Color.White, modifier = Modifier.size(16.dp))
                }
            }
            if (secondDurationMs > 0L) {
                val frac = (secondPositionMs.toFloat() / secondDurationMs.toFloat()).coerceIn(0f, 1f)
                Slider(value = frac, onValueChange = { RemixStudioController.seekSecondTrackToFraction(it) })
            }
            DjSliderRow("Deck A Fader", "${(deckAVolume * 100).roundToInt()}%", deckAVolume, 0f..1f, primary) {
                RemixStudioController.setDeckAVolume(it)
            }
            DjSliderRow("Deck B Fader", "${(deckBVolume * 100).roundToInt()}%", deckBVolume, 0f..1f, MaterialTheme.colorScheme.secondary) {
                RemixStudioController.setDeckBVolume(it)
            }
            DjSliderRow("Deck B Speed", "${"%.2f".format(deckBSpeed)}x", deckBSpeed, 0.5f..1.5f, MaterialTheme.colorScheme.secondary) {
                RemixStudioController.setDeckBSpeed(it)
            }
            DjSliderRow("Deck B Pitch", "${"%.2f".format(deckBPitch)}x", deckBPitch, 0.5f..1.5f, MaterialTheme.colorScheme.tertiary) {
                RemixStudioController.setDeckBPitch(it)
            }
        }
    }
}

private fun formatMixerMs(ms: Long): String {
    if (ms <= 0L) return "0:00"
    val totalSec = ms / 1000L
    return "${totalSec / 60L}:${(totalSec % 60L).toString().padStart(2, '0')}"
}
