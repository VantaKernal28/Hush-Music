package com.music.bitchord.playback

import com.music.bitchord.data.model.Song
import com.music.bitchord.data.model.durationMillis
import com.music.bitchord.data.settings.AppSettings
import com.music.bitchord.data.settings.EqualizerMode
import com.music.bitchord.playback.smart.AutoMixPlan
import com.music.bitchord.playback.smart.HushMusicIntelligence
import com.music.bitchord.playback.smart.SimilarityMatch
import com.music.bitchord.playback.smart.TrackProfile
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

enum class SpotifyMixStyle(val id: String, val label: String, val tagline: String) {
    FADE("fade", "Fade", "Smooth equal-power crossfade"),
    RISE("rise", "Rise", "High-pass lift into incoming drop"),
    BLEND("blend", "Blend", "Beat-matched harmonic S-curve"),
    BASS_SWAP("bass_swap", "Bass Swap", "Low-end crossover swap mid-bar"),
    FILTER_SWEEP("filter_sweep", "Filter Sweep", "Resonant LPF/HPF club handoff"),
}

enum class MixCurveMode(val label: String) {
    VOLUME("Volume"),
    EQ("EQ"),
    FILTER("Filter"),
}

data class DeckHarmonicMeta(
    val bpm: Int,
    val camelot: String,
    val energy: Float,
    val mood: String = "Warm Groove",
    val sourceLabel: String = "MERT Prior",
    val beatConfidence: Float = 0.5f,
)

/**
 * Shared coordinator for Remix Studio (single-track DJ FX + 2-song Automix live blend + A-B loop)
 * observed by [PlaybackService], player controls, and [com.music.bitchord.ui.screens.SongMixerSheet].
 */
object RemixStudioController {

    private val _activePresetId = MutableStateFlow("orig")
    val activePresetId: StateFlow<String> = _activePresetId.asStateFlow()

    /** True only when a Remix Studio preset automatically switched the Equalizer on. */
    @Volatile
    var presetAppliedEq: Boolean = false
        private set

    private val _studioOpen = MutableStateFlow(false)
    val studioOpen: StateFlow<Boolean> = _studioOpen.asStateFlow()

    private val _primaryPositionMs = MutableStateFlow(0L)
    val primaryPositionMs: StateFlow<Long> = _primaryPositionMs.asStateFlow()

    private val _primaryDurationMs = MutableStateFlow(0L)
    val primaryDurationMs: StateFlow<Long> = _primaryDurationMs.asStateFlow()

    private val _primaryIsPlaying = MutableStateFlow(true)
    val primaryIsPlaying: StateFlow<Boolean> = _primaryIsPlaying.asStateFlow()

    private val _deckAReverse = MutableStateFlow(false)
    val deckAReverse: StateFlow<Boolean> = _deckAReverse.asStateFlow()

    private val _djReverseSpeed = MutableStateFlow(1.0f)
    val djReverseSpeed: StateFlow<Float> = _djReverseSpeed.asStateFlow()

    /** -1f = LPF (warm muffled) ... 0f = open bypass ... +1f = HPF (thin club sweep). */
    private val _djFilter = MutableStateFlow(0f)
    val djFilter: StateFlow<Float> = _djFilter.asStateFlow()

    /** 0f = dry ... 1f = heavy dub/tape echo send. */
    private val _djEchoSend = MutableStateFlow(0f)
    val djEchoSend: StateFlow<Float> = _djEchoSend.asStateFlow()

    /** Equal-power crossfader when 2-Song Mix is active: 0f = full Deck A, 0.5f = center, 1f = full Deck B. */
    private val _crossfader = MutableStateFlow(0.5f)
    val crossfader: StateFlow<Float> = _crossfader.asStateFlow()

    /** Temporary vinyl platter scratch / brake rate multiplier (1.0f = normal). */
    private val _scratchMultiplier = MutableStateFlow(1.0f)
    val scratchMultiplier: StateFlow<Float> = _scratchMultiplier.asStateFlow()

    private val _pitchLock = MutableStateFlow(false)
    val pitchLock: StateFlow<Boolean> = _pitchLock.asStateFlow()

    private val _hotCuesMs = MutableStateFlow<List<Long?>>(listOf(null, null, null, null))
    val hotCuesMs: StateFlow<List<Long?>> = _hotCuesMs.asStateFlow()

    // ---- A-B Section Loop (main player & DJ beat loop pads) ----
    private val _abLoopTrackId = MutableStateFlow<String?>(null)
    val abLoopTrackId: StateFlow<String?> = _abLoopTrackId.asStateFlow()

    private val _abLoopStartMs = MutableStateFlow<Long?>(null)
    val abLoopStartMs: StateFlow<Long?> = _abLoopStartMs.asStateFlow()

    private val _abLoopEndMs = MutableStateFlow<Long?>(null)
    val abLoopEndMs: StateFlow<Long?> = _abLoopEndMs.asStateFlow()

    private val _secondTrack = MutableStateFlow<Song?>(null)
    val secondTrack: StateFlow<Song?> = _secondTrack.asStateFlow()

    private val _secondTrackPlaying = MutableStateFlow(false)
    val secondTrackPlaying: StateFlow<Boolean> = _secondTrackPlaying.asStateFlow()

    private val _secondTrackLoading = MutableStateFlow(false)
    val secondTrackLoading: StateFlow<Boolean> = _secondTrackLoading.asStateFlow()

    private val _secondTrackPositionMs = MutableStateFlow(0L)
    val secondTrackPositionMs: StateFlow<Long> = _secondTrackPositionMs.asStateFlow()

    private val _secondTrackDurationMs = MutableStateFlow(0L)
    val secondTrackDurationMs: StateFlow<Long> = _secondTrackDurationMs.asStateFlow()

    private val _deckAVolume = MutableStateFlow(1.0f)
    val deckAVolume: StateFlow<Float> = _deckAVolume.asStateFlow()

    private val _deckBVolume = MutableStateFlow(0.65f)
    val deckBVolume: StateFlow<Float> = _deckBVolume.asStateFlow()

    private val _deckBSpeed = MutableStateFlow(1.0f)
    val deckBSpeed: StateFlow<Float> = _deckBSpeed.asStateFlow()

    private val _deckBPitch = MutableStateFlow(1.0f)
    val deckBPitch: StateFlow<Float> = _deckBPitch.asStateFlow()

    // ---- Spotify Mix & AI DJ state ----
    private val _mixCustomMode = MutableStateFlow(false)
    val mixCustomMode: StateFlow<Boolean> = _mixCustomMode.asStateFlow()

    private val _mixStyle = MutableStateFlow(SpotifyMixStyle.BLEND)
    val mixStyle: StateFlow<SpotifyMixStyle> = _mixStyle.asStateFlow()

    private val _mixCurveMode = MutableStateFlow(MixCurveMode.VOLUME)
    val mixCurveMode: StateFlow<MixCurveMode> = _mixCurveMode.asStateFlow()

    private val _mixOverlapSeconds = MutableStateFlow(8f)
    val mixOverlapSeconds: StateFlow<Float> = _mixOverlapSeconds.asStateFlow()

    private val _autoBeatmatch = MutableStateFlow(true)
    val autoBeatmatch: StateFlow<Boolean> = _autoBeatmatch.asStateFlow()

    private val _aiDjVibe = MutableStateFlow("Auto Flow")
    val aiDjVibe: StateFlow<String> = _aiDjVibe.asStateFlow()

    private val _aiDjCueText = MutableStateFlow("Tap to match mood & cue mix")
    val aiDjCueText: StateFlow<String> = _aiDjCueText.asStateFlow()

    interface ServiceDelegate {
        fun loadSecondTrack(song: Song?)
        fun setSecondTrackPlaying(playing: Boolean)
        fun seekSecondTrackToFraction(fraction: Float)
        fun syncSecondTrackParams()
        fun syncDjDsp() {}
        fun seekPrimaryToMs(positionMs: Long) {}
    }

    @Volatile
    private var delegate: ServiceDelegate? = null

    fun attachDelegate(serviceDelegate: ServiceDelegate?) {
        delegate = serviceDelegate
        serviceDelegate?.syncDjDsp()
    }

    fun setStudioOpen(open: Boolean) {
        _studioOpen.value = open
        delegate?.syncDjDsp()
    }

    fun setDeckAReverse(enabled: Boolean, reverseRate: Float = 1.0f) {
        _deckAReverse.value = enabled
        _djReverseSpeed.value = reverseRate.coerceIn(0.25f, 3.0f)
        delegate?.syncDjDsp()
    }

    fun setDjFilter(value: Float) {
        _djFilter.value = value.coerceIn(-1f, 1f)
        delegate?.syncDjDsp()
    }

    fun setDjEchoSend(send: Float) {
        _djEchoSend.value = send.coerceIn(0f, 1f)
        delegate?.syncDjDsp()
    }

    fun setCrossfader(value: Float) {
        _crossfader.value = value.coerceIn(0f, 1f)
        delegate?.syncSecondTrackParams()
    }

    fun setScratchMultiplier(multiplier: Float) {
        _scratchMultiplier.value = multiplier.coerceIn(0.25f, 2.5f)
        delegate?.syncDjDsp()
    }

    fun setPitchLock(locked: Boolean) {
        _pitchLock.value = locked
    }

    fun setOrJumpHotCue(index: Int, currentPositionMs: Long) {
        if (index !in 0..3) return
        val list = _hotCuesMs.value.toMutableList()
        val existing = list[index]
        if (existing == null) {
            list[index] = currentPositionMs.coerceAtLeast(0L)
            _hotCuesMs.value = list
        } else {
            delegate?.seekPrimaryToMs(existing)
        }
    }

    fun clearHotCue(index: Int) {
        if (index !in 0..3) return
        val list = _hotCuesMs.value.toMutableList()
        list[index] = null
        _hotCuesMs.value = list
    }

    fun toggleAbLoopPoint(trackId: String?, positionMs: Long, durationMs: Long) {
        if (trackId.isNullOrBlank()) return
        if (_abLoopTrackId.value != trackId) {
            _abLoopTrackId.value = trackId
            _abLoopStartMs.value = positionMs.coerceAtLeast(0L)
            _abLoopEndMs.value = null
            return
        }
        val start = _abLoopStartMs.value
        val end = _abLoopEndMs.value
        when {
            start == null -> {
                _abLoopStartMs.value = positionMs.coerceAtLeast(0L)
                _abLoopEndMs.value = null
            }
            end == null -> {
                val minEnd = (start + 800L).coerceAtMost(durationMs.takeIf { it > 0L } ?: Long.MAX_VALUE)
                if (positionMs >= minEnd) {
                    _abLoopEndMs.value = positionMs
                    delegate?.seekPrimaryToMs(start)
                } else {
                    _abLoopStartMs.value = positionMs.coerceAtLeast(0L)
                }
            }
            else -> clearAbLoop()
        }
    }

    fun setBeatLoop(trackId: String?, startMs: Long, durationMs: Long, loopLengthMs: Long) {
        if (trackId.isNullOrBlank() || durationMs <= 0L) return
        val clampedStart = startMs.coerceIn(0L, (durationMs - 500L).coerceAtLeast(0L))
        val clampedEnd = (clampedStart + loopLengthMs).coerceAtMost(durationMs)
        if (_abLoopTrackId.value == trackId &&
            _abLoopStartMs.value != null &&
            _abLoopEndMs.value != null &&
            kotlin.math.abs((_abLoopEndMs.value!! - _abLoopStartMs.value!!) - loopLengthMs) < 120L
        ) {
            clearAbLoop()
            return
        }
        _abLoopTrackId.value = trackId
        _abLoopStartMs.value = clampedStart
        _abLoopEndMs.value = clampedEnd
    }

    fun clearAbLoop() {
        _abLoopTrackId.value = null
        _abLoopStartMs.value = null
        _abLoopEndMs.value = null
    }

    /** Equal-power curve multiplier for Deck A and Deck B when 2-Song Mix is active. */
    fun effectiveDeckAGain(): Float {
        val base = _deckAVolume.value.coerceIn(0f, 1f)
        if (_secondTrack.value == null) return base
        val x = _crossfader.value.coerceIn(0f, 1f)
        val crossGain = if (x <= 0.5f) 1f else cos(((x - 0.5f) * PI).toFloat()).coerceIn(0f, 1f)
        return base * crossGain
    }

    fun effectiveDeckBGain(): Float {
        val base = _deckBVolume.value.coerceIn(0f, 1f)
        if (_secondTrack.value == null) return base
        val x = _crossfader.value.coerceIn(0f, 1f)
        val crossGain = if (x >= 0.5f) 1f else sin((x * PI).toFloat()).coerceIn(0f, 1f)
        return base * crossGain
    }

    fun setActivePreset(presetId: String, appliedEqByPreset: Boolean = false) {
        _activePresetId.value = presetId
        presetAppliedEq = appliedEqByPreset
    }

    fun applyEqPresetFromRemix(preset: EqualizerPreset) {
        presetAppliedEq = true
        AppSettings.setEqualizerMode(EqualizerMode.MANUAL)
        AppSettings.setEqualizerPreset(preset)
        AppSettings.setEqualizerEnabled(true)
    }

    fun selectSecondTrack(song: Song?) {
        _secondTrack.value = song
        _secondTrackPositionMs.value = 0L
        _secondTrackDurationMs.value = song?.durationMillis()?.takeIf { it > 0L } ?: 0L
        if (song == null) {
            _secondTrackPlaying.value = false
            _secondTrackLoading.value = false
        } else {
            _secondTrackLoading.value = true
        }
        delegate?.loadSecondTrack(song)
    }

    fun toggleSecondTrackPlayPause() {
        val next = !_secondTrackPlaying.value
        _secondTrackPlaying.value = next
        delegate?.setSecondTrackPlaying(next)
    }

    fun setSecondTrackPlaying(playing: Boolean) {
        _secondTrackPlaying.value = playing
        delegate?.setSecondTrackPlaying(playing)
    }

    fun seekSecondTrackToFraction(fraction: Float) {
        delegate?.seekSecondTrackToFraction(fraction.coerceIn(0f, 1f))
    }

    fun setDeckAVolume(volume: Float) {
        _deckAVolume.value = volume.coerceIn(0f, 1f)
        delegate?.syncSecondTrackParams()
    }

    fun setDeckBVolume(volume: Float) {
        _deckBVolume.value = volume.coerceIn(0f, 1f)
        delegate?.syncSecondTrackParams()
    }

    fun setDeckBSpeed(speed: Float) {
        _deckBSpeed.value = speed.coerceIn(0.5f, 1.5f)
        delegate?.syncSecondTrackParams()
    }

    fun setDeckBPitch(pitch: Float) {
        _deckBPitch.value = pitch.coerceIn(0.5f, 1.5f)
        delegate?.syncSecondTrackParams()
    }

    fun setMixCustomMode(custom: Boolean) {
        _mixCustomMode.value = custom
        AppSettings.setSmartFadeEnabled(!custom)
    }

    fun setMixStyle(style: SpotifyMixStyle) {
        _mixStyle.value = style
    }

    fun setMixCurveMode(mode: MixCurveMode) {
        _mixCurveMode.value = mode
    }

    fun setMixOverlapSeconds(seconds: Float) {
        _mixOverlapSeconds.value = seconds.coerceIn(4f, 16f)
    }

    fun setAutoBeatmatch(enabled: Boolean) {
        _autoBeatmatch.value = enabled
    }

    fun updateAiDjBanner(vibe: String, cueText: String) {
        _aiDjVibe.value = vibe
        _aiDjCueText.value = cueText
    }

    /** Offline Essentia DSP + ONNX Beat/Vocal + MERT-style acoustic fingerprint for Deck telemetry. */
    fun harmonicMetaFor(song: Song?): DeckHarmonicMeta {
        val profile: TrackProfile = HushMusicIntelligence.profileFor(song)
        return DeckHarmonicMeta(
            bpm = profile.bpm,
            camelot = profile.camelot,
            energy = profile.energy,
            mood = profile.mood.label,
            sourceLabel = profile.sourceLabel,
            beatConfidence = profile.beatConfidence,
        )
    }

    /** Offline MERT-embedding + Camelot harmonic similarity ranker for Deck B / Smart Next. */
    fun bestMatchForDeckA(deckASong: Song?, pool: List<Song>, vibeHint: String? = null): SimilarityMatch? {
        val seed = deckASong ?: return null
        return HushMusicIntelligence.rankCompatibleTracks(seed, pool, vibeHint = vibeHint, limit = 1).firstOrNull()
    }

    /** Phrase-locked offline AutoMix plan driving native Signalsmith Stretch, Biquad EQ & Oboe engine. */
    fun planSmartAutoMix(deckASong: Song, deckBSong: Song): AutoMixPlan =
        HushMusicIntelligence.planAutoMix(deckASong, deckBSong)

    fun syncDeckBToDeckABpm(deckASong: Song?, deckBSong: Song?, deckASpeed: Float) {
        val profileA = HushMusicIntelligence.profileFor(deckASong)
        val profileB = HushMusicIntelligence.profileFor(deckBSong)
        val effectiveBpmA = profileA.exactBpm * deckASpeed.coerceIn(0.5f, 1.5f)
        val raw = effectiveBpmA / profileB.exactBpm.coerceAtLeast(1.0)
        // Prefer octave/half-time lock if natural stretch exceeds +/- 22%.
        val aligned = listOf(raw, raw * 2.0, raw * 0.5).minByOrNull { abs(it - 1.0) } ?: raw
        setDeckBSpeed(aligned.toFloat().coerceIn(0.72f, 1.38f))
    }

    internal fun updatePrimaryProgress(playing: Boolean, positionMs: Long, durationMs: Long) {
        _primaryIsPlaying.value = playing
        _primaryPositionMs.value = positionMs.coerceAtLeast(0L)
        if (durationMs > 0L) _primaryDurationMs.value = durationMs
    }

    internal fun updateSecondTrackProgress(
        playing: Boolean,
        loading: Boolean,
        positionMs: Long,
        durationMs: Long,
    ) {
        _secondTrackPlaying.value = playing
        _secondTrackLoading.value = loading
        _secondTrackPositionMs.value = positionMs.coerceAtLeast(0L)
        if (durationMs > 0L) _secondTrackDurationMs.value = durationMs
    }

    /**
     * Resets single-track and 2-song remix modifiers back to clean defaults
     * whenever a new main song starts.
     */
    fun resetForNewTrack() {
        if (AppSettings.playbackSpeed.value != 1.0f) {
            AppSettings.setPlaybackSpeed(1.0f)
        }
        if (AppSettings.playbackPitch.value != 1.0f) {
            AppSettings.setPlaybackPitch(1.0f)
        }
        if (presetAppliedEq) {
            presetAppliedEq = false
            AppSettings.setEqualizerEnabled(false)
            AppSettings.setEqualizerPreset(EqualizerPreset.FLAT)
        }
        _activePresetId.value = "orig"
        _deckAVolume.value = 1.0f
        _crossfader.value = 0.5f
        _deckAReverse.value = false
        _djReverseSpeed.value = 1.0f
        _djFilter.value = 0f
        _djEchoSend.value = 0f
        _scratchMultiplier.value = 1.0f
        _hotCuesMs.value = listOf(null, null, null, null)
        _mixCustomMode.value = false
        _mixStyle.value = SpotifyMixStyle.BLEND
        _mixOverlapSeconds.value = 8f
        _aiDjVibe.value = "Auto Flow"
        _aiDjCueText.value = "Tap the DJ ring to switch vibes or cue a seamless mix"
        clearAbLoop()
        if (_secondTrack.value != null) {
            selectSecondTrack(null)
        }
        delegate?.syncDjDsp()
    }
}
