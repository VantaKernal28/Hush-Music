package com.music.bitchord.ui.player

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.sqrt

/**
 * Real-time audio beat-spike energy tracker driven by [DspChain] PCM analysis.
 *
 * Computes root-mean-square (RMS) audio energy on the playback audio thread,
 * tracks a dynamic exponential moving average baseline, and fires an impulse
 * when a genuine transient energy spike occurs with a minimum refractory period (>= 220ms).
 */
object AudioBeatDetector {
    private val _beatTimestamp = MutableStateFlow(0L)
    val beatTimestamp: StateFlow<Long> = _beatTimestamp.asStateFlow()

    private val _beatEnergy = MutableStateFlow(0f)
    val beatEnergy: StateFlow<Float> = _beatEnergy.asStateFlow()

    @Volatile
    private var rollingBaseline = 0.035f

    @Volatile
    private var lpState = 0f

    @Volatile
    private var prevBassRms = 0f

    @Volatile
    private var lastBeatNs = 0L

    /**
     * Called from the audio processing thread with valid interleaved Float32 PCM samples.
     * Zero-allocation and lock-free for smooth 120Hz audio pipeline execution.
     *
     * Uses a 1-pole low-pass filter to emphasize kick/bass energy alongside full-band RMS
     * and positive energy flux, avoiding false triggers on vocal/hi-hat transients.
     */
    fun processSamples(samples: FloatArray, count: Int) {
        if (count <= 0) return

        var sumSq = 0.0
        var bassSumSq = 0.0
        var lp = lpState
        val step = if (count > 512) count / 256 else 1
        var evaluated = 0
        var i = 0
        while (i < count) {
            val s = samples[i]
            lp += 0.16f * (s - lp)
            sumSq += (s * s)
            bassSumSq += (lp * lp)
            evaluated++
            i += step
        }
        lpState = lp
        if (evaluated == 0) return

        val fullRms = sqrt(sumSq / evaluated).toFloat()
        val bassRms = sqrt(bassSumSq / evaluated).toFloat()
        val weightedRms = bassRms * 0.72f + fullRms * 0.28f
        val flux = (bassRms - prevBassRms).coerceAtLeast(0f)
        prevBassRms = bassRms

        val currentBaseline = rollingBaseline
        val newBaseline = currentBaseline * 0.92f + weightedRms * 0.08f
        rollingBaseline = newBaseline

        val nowNs = System.nanoTime()
        val elapsedMs = (nowNs - lastBeatNs) / 1_000_000L
        // Trigger on strong bass-weighted onset with >= 210ms refractory period
        if (weightedRms > 0.04f &&
            (weightedRms > currentBaseline * 1.28f || flux > currentBaseline * 0.42f) &&
            elapsedMs >= 210L
        ) {
            lastBeatNs = nowNs
            val energy = (((weightedRms - currentBaseline) + flux * 0.6f) /
                currentBaseline.coerceAtLeast(0.01f)).coerceIn(0.45f, 1.0f)
            _beatEnergy.value = energy
            _beatTimestamp.value = nowNs
        }
    }

    fun reset() {
        rollingBaseline = 0.035f
        lpState = 0f
        prevBassRms = 0f
        lastBeatNs = 0L
        _beatEnergy.value = 0f
        _beatTimestamp.value = 0L
    }
}
