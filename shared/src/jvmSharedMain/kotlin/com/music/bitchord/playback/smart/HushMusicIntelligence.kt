package com.music.bitchord.playback.smart

import com.music.bitchord.data.model.Song
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/** Musical mood taxonomy derived from offline Essentia spectral + ONNX rhythmic features. */
enum class HushMood(val label: String) {
    EUPHORIC("Euphoric Peak"),
    DRIVING("Driving Club"),
    WARM_GROOVE("Warm Groove"),
    CHILL_AMBIENT("Chill Drift"),
    DARK_CLUB("Dark Bass"),
    MELANCHOLIC("Late Night"),
}

/**
 * Compact acoustic descriptor + 24-D L2-normalized MERT-style embedding for
 * offline similarity search and harmonic DJ AutoMix decisions.
 */
data class TrackProfile(
    val trackId: String,
    val bpm: Int,
    val exactBpm: Double,
    val beatIntervalSec: Double,
    val beatConfidence: Float,
    val key: String,
    val camelot: String,
    val energy: Float,
    val danceability: Float,
    val warmth: Float,
    val brightness: Float,
    val vocalPresence: Float,
    val loudnessLufs: Double,
    val dynamicRangeDb: Double,
    val mood: HushMood,
    val isDspVerified: Boolean,
    val sourceLabel: String,
    val mertEmbedding: FloatArray,
)

data class SimilarityMatch(
    val song: Song,
    val profile: TrackProfile,
    val compatibility: Int,
    val embeddingSimilarity: Float,
    val tempoRatio: Float,
    val harmonicRelation: String,
    val recommendedStyleId: String,
)

data class AutoMixPlan(
    val fromProfile: TrackProfile,
    val toProfile: TrackProfile,
    val tempoRatio: Float,
    val overlapSeconds: Float,
    val mixOutTimeSec: Double,
    val mixInTimeSec: Double,
    val recommendedStyleId: String,
    val recommendedCurveName: String,
    val compatibility: Int,
    val rationale: String,
)

/**
 * Hush AI — 100% offline, battery-conscious Music Intelligence & DJ AutoMix engine.
 *
 * Bridges:
 * 1. Native C++ Essentia-style DSP analysis ([TrackFeatures], chroma, LUFS, 3-band energy curves)
 * 2. Bundled ONNX Runtime neural models ([BeatTracker] & [VocalTracker])
 * 3. Compact 24-D MERT-style acoustic embeddings + Camelot harmonic similarity ranking
 * 4. C++ Signalsmith Stretch / Biquad EQ / Google Oboe real-time AutoMix transition parameters
 */
object HushMusicIntelligence {

    private const val EMBEDDING_DIM = 24
    private const val MAX_CACHE_ENTRIES = 512

    private val analyses = ConcurrentHashMap<String, TrackAnalysis>()
    private val profiles = ConcurrentHashMap<String, TrackProfile>()

    /** Publishes a fresh [TrackAnalysis] produced by C++ DSP + ONNX inference and updates the profile cache. */
    fun publish(analysis: TrackAnalysis) {
        val key = analysis.trackId.trim()
        if (key.isEmpty()) return
        if (analyses.size >= MAX_CACHE_ENTRIES) {
            analyses.keys.take(64).forEach { analyses.remove(it) }
        }
        analyses[key] = analysis
        profiles.remove(key)
    }

    /** Optionally runs a fast synchronous Essentia native analysis directly from 11.025 kHz mono PCM. */
    fun analyzeQuickPcm(trackId: String, monoSamples11025: FloatArray, durationSec: Double): TrackProfile? {
        val features = TrackFeatures.analyze(monoSamples11025, durationSec) ?: return null
        val midRatio = meanRatio(features.midEnergyCurve, features.energyCurve, 0.34)
        val highRatio = meanRatio(features.highEnergyCurve, features.energyCurve, 0.28)
        val analysis = TrackAnalysis(
            status = TrackAnalysis.STATUS_READY,
            trackId = trackId,
            duration = features.duration,
            bpm = features.bpm,
            beatInterval = features.beatInterval,
            beatConfidence = features.beatConfidence,
            downbeats = features.downbeats,
            phraseBoundaries = features.phraseBoundaries,
            firstBeat = features.firstBeat,
            key = features.key,
            keyConfidence = features.keyConfidence,
            audibleStartTime = features.audibleStartTime,
            pickupTime = features.pickupTime,
            introEndTime = features.introEndTime,
            contentEndTime = features.contentEndTime,
            outroStartTime = features.outroStartTime,
            mixInTime = features.mixInTime,
            mixOutTime = features.mixOutTime,
            mixInCandidates = features.mixInCandidates,
            mixOutCandidates = features.mixOutCandidates,
            energyCurve = features.energyCurve,
            lowEnergyCurve = features.lowEnergyCurve,
            vocalActivityMask = features.vocalActivityMask,
            vocalProbability = features.vocalProbability,
            chroma = features.chroma,
            loudnessLufs = features.loudnessLufs,
            dynamicRangeDb = features.dynamicRangeDb,
            midEnergyRatio = midRatio,
            highEnergyRatio = highRatio,
        )
        publish(analysis)
        return profileForId(trackId)
    }

    fun analysisFor(trackId: String?): TrackAnalysis? =
        trackId?.trim()?.takeIf { it.isNotEmpty() }?.let { analyses[it] }

    /** Computes or retrieves the full [TrackProfile] + 24-D MERT-style embedding for [song]. */
    fun profileFor(song: Song?): TrackProfile {
        if (song == null) return defaultProfile()
        val id = song.videoId.trim().ifEmpty { "${song.title}|${song.artist}" }
        val analysis = analyses[id]
        val cached = profiles[id]
        if (cached != null && (cached.isDspVerified || analysis == null || !analysis.isUsable)) {
            return cached
        }
        val built = buildProfile(id, song, analysis)
        if (profiles.size >= MAX_CACHE_ENTRIES) {
            profiles.keys.take(64).forEach { profiles.remove(it) }
        }
        profiles[id] = built
        return built
    }

    fun profileForId(trackId: String): TrackProfile? = profiles[trackId] ?: analyses[trackId]?.let {
        buildProfile(trackId, Song(trackId, trackId, "", null), it).also { built -> profiles[trackId] = built }
    }

    /** Computes harmonic + acoustic similarity between two songs using their 24-D MERT-style embeddings. */
    fun similarity(fromSong: Song, toSong: Song): SimilarityMatch {
        val fromProfile = profileFor(fromSong)
        val toProfile = profileFor(toSong)
        val cosine = cosineSimilarity(fromProfile.mertEmbedding, toProfile.mertEmbedding)
        val camelotFit = camelotCompatibility(fromProfile.camelot, toProfile.camelot)
        val (bestRatio, tempoFit) = bestBeatmatchTempo(fromProfile.exactBpm, toProfile.exactBpm)
        val energyDelta = abs(fromProfile.energy - toProfile.energy)
        val energyFit = (1f - energyDelta).coerceIn(0f, 1f)

        val weighted = (0.42f * cosine + 0.30f * camelotFit + 0.18f * tempoFit + 0.10f * energyFit)
        val pct = (weighted * 100f).roundToInt().coerceIn(18, 99)

        val relation = when {
            camelotFit >= 0.98f -> "Harmonic Lock"
            camelotFit >= 0.90f -> "Relative Key"
            camelotFit >= 0.82f -> "Energy Boost"
            tempoFit >= 0.88f -> "Beat Sync"
            else -> "Texture Blend"
        }
        val styleId = recommendTransitionStyle(fromProfile, toProfile, tempoFit, cosine)

        return SimilarityMatch(
            song = toSong,
            profile = toProfile,
            compatibility = pct,
            embeddingSimilarity = cosine,
            tempoRatio = bestRatio,
            harmonicRelation = relation,
            recommendedStyleId = styleId,
        )
    }

    /** Ranks candidate tracks offline by MERT-style acoustic similarity, Camelot fit, and optional vibe hint. */
    fun rankCompatibleTracks(
        seed: Song,
        pool: List<Song>,
        vibeHint: String? = null,
        limit: Int = 12,
    ): List<SimilarityMatch> {
        val hint = vibeHint?.trim()?.lowercase(Locale.ROOT).orEmpty()
        return pool.asSequence()
            .filter { it.videoId != seed.videoId }
            .distinctBy { it.videoId }
            .map { candidate ->
                val base = similarity(seed, candidate)
                val bonus = if (hint.isEmpty()) 0f else vibeMatchBonus(hint, candidate, base.profile)
                val finalScore = (base.compatibility + (bonus * 16f).roundToInt()).coerceIn(18, 99)
                base.copy(compatibility = finalScore)
            }
            .sortedByDescending { it.compatibility }
            .take(limit)
            .toList()
    }

    /** Produces a complete phrase-aligned AutoMix transition plan for [CrossfadeController] / [RemixStudioController]. */
    fun planAutoMix(fromSong: Song, toSong: Song): AutoMixPlan {
        val match = similarity(fromSong, toSong)
        val fromP = match.profile.let { profileFor(fromSong) }
        val toP = match.profile
        val fromAnalysis = analysisFor(fromSong.videoId)
        val toAnalysis = analysisFor(toSong.videoId)

        val beatSec = if (fromP.beatIntervalSec > 0.25) fromP.beatIntervalSec else 60.0 / fromP.exactBpm.coerceIn(55.0, 190.0)
        // Lock overlap to 16 or 32 beats in the 4s..16s window for phrase-accurate DJ transitions.
        val desiredBars = if (fromP.energy >= 0.68f && toP.energy >= 0.65f) 32.0 else 16.0
        val overlap = (beatSec * desiredBars).toFloat().coerceIn(4f, 16f)

        val mixOut = fromAnalysis?.mixOutTime?.takeIf { it > 10.0 }
            ?: (fromAnalysis?.duration?.takeIf { it > overlap + 4.0 }?.let { it - overlap } ?: 0.0)
        val mixIn = toAnalysis?.mixInTime?.takeIf { it >= 0.5 } ?: 0.0

        val curveName = when (match.recommendedStyleId) {
            "bass_swap" -> "EQ"
            "filter_sweep", "rise" -> "FILTER"
            else -> "VOLUME"
        }
        val rationale = "${match.harmonicRelation} · ${fromP.bpm}→${toP.bpm} BPM · MERT ${(match.embeddingSimilarity * 100).roundToInt()}%"

        return AutoMixPlan(
            fromProfile = fromP,
            toProfile = toP,
            tempoRatio = match.tempoRatio,
            overlapSeconds = overlap,
            mixOutTimeSec = mixOut,
            mixInTimeSec = mixIn,
            recommendedStyleId = match.recommendedStyleId,
            recommendedCurveName = curveName,
            compatibility = match.compatibility,
            rationale = rationale,
        )
    }

    fun camelotForKey(rawKey: String): String {
        val clean = rawKey.trim().lowercase(Locale.ROOT)
        if (clean.isEmpty()) return "8A"
        KEY_TO_CAMELOT[clean]?.let { return it }
        val normalized = clean
            .replace("major", "maj")
            .replace("minor", "min")
            .replace(" ", "")
        KEY_TO_CAMELOT[normalized]?.let { return it }
        return if (clean.contains("min") || normalized.endsWith("m")) "8A" else "8B"
    }

    fun camelotCompatibility(c1: String, c2: String): Float {
        if (c1 == c2) return 1.0f
        val n1 = c1.dropLast(1).toIntOrNull() ?: return 0.5f
        val n2 = c2.dropLast(1).toIntOrNull() ?: return 0.5f
        val m1 = c1.lastOrNull() ?: 'A'
        val m2 = c2.lastOrNull() ?: 'A'
        val ringDist = min((n1 - n2 + 12) % 12, (n2 - n1 + 12) % 12)
        return when {
            ringDist == 0 && m1 != m2 -> 0.92f // relative major/minor
            ringDist == 1 && m1 == m2 -> 0.88f // classic Camelot +/-1 energy shift
            ringDist == 2 && m1 == m2 -> 0.68f
            ringDist == 1 && m1 != m2 -> 0.62f
            else -> (1f - ringDist * 0.13f).coerceIn(0.24f, 0.72f)
        }
    }

    internal fun meanRatio(
        band: List<EnergySample>,
        total: List<EnergySample>,
        fallback: Double,
    ): Double {
        if (band.isEmpty() || total.isEmpty()) return fallback
        val bandAvg = band.sumOf { it.energy } / band.size
        val totalAvg = (total.sumOf { it.energy } / total.size).coerceAtLeast(1e-4)
        return (bandAvg / totalAvg).coerceIn(0.05, 0.95)
    }

    private fun buildProfile(id: String, song: Song, analysis: TrackAnalysis?): TrackProfile {
        val hasDsp = analysis != null && analysis.isUsable
        val seed = abs((id + "|" + song.title + "|" + song.artist).hashCode().let { if (it == Int.MIN_VALUE) 0 else it })

        val exactBpm = if (hasDsp && analysis!!.bpm in 45.0..215.0) {
            analysis.bpm
        } else {
            deriveBpmPrior(song, seed)
        }
        val beatInterval = if (hasDsp && analysis!!.beatInterval > 0.2) analysis.beatInterval else 60.0 / exactBpm
        val beatConf = if (hasDsp) {
            val onnxBoost = if (analysis!!.headBeats != null || analysis.tailBeats != null) 0.14f else 0f
            (analysis.beatConfidence.toFloat() + onnxBoost).coerceIn(0.2f, 1f)
        } else {
            0.35f
        }

        val keyLabel = if (hasDsp && analysis!!.key.isNotBlank()) analysis.key else DEFAULT_KEYS[seed % DEFAULT_KEYS.size]
        val camelot = camelotForKey(keyLabel)

        val lufs = if (hasDsp) analysis!!.loudnessLufs else (-13.5 + ((seed % 7) - 3) * 0.8)
        val dr = if (hasDsp) analysis!!.dynamicRangeDb else (5.5 + (seed % 5) * 0.7)
        val curveEnergy = if (hasDsp && analysis!!.energyCurve.isNotEmpty()) {
            (analysis.energyCurve.sumOf { it.energy } / analysis.energyCurve.size).toFloat().coerceIn(0f, 1f)
        } else {
            null
        }
        val lowRatio = if (hasDsp && analysis!!.lowEnergyCurve.isNotEmpty() && analysis.energyCurve.isNotEmpty()) {
            meanRatio(analysis.lowEnergyCurve, analysis.energyCurve, 0.36).toFloat()
        } else {
            0.30f + ((seed % 20) / 100f)
        }
        val midRatio = if (hasDsp) analysis!!.midEnergyRatio.toFloat() else 0.34f
        val highRatio = if (hasDsp) analysis!!.highEnergyRatio.toFloat() else (0.24f + (((seed / 5) % 18) / 100f))

        val lufsNorm = ((lufs + 24.0) / 18.0).toFloat().coerceIn(0.15f, 1.0f)
        val energy = (curveEnergy ?: (0.48f * lufsNorm + 0.32f * ((exactBpm.toFloat() - 70f) / 80f).coerceIn(0f, 1f) + 0.20f * lowRatio))
            .coerceIn(0.18f, 0.98f)
        val tempoPocket = exp(-(((exactBpm - 118.0) / 28.0) * ((exactBpm - 118.0) / 28.0))).toFloat()
        val danceability = (0.45f * tempoPocket + 0.35f * lowRatio + 0.20f * beatConf).coerceIn(0.2f, 0.98f)
        val warmth = (lowRatio * 1.15f + (1f - highRatio) * 0.35f).coerceIn(0.15f, 0.98f)
        val brightness = (highRatio * 1.35f).coerceIn(0.12f, 0.96f)
        val vocalPresence = if (hasDsp) analysis!!.vocalProbability.toFloat().coerceIn(0f, 1f) else (0.38f + ((seed / 11) % 45) / 100f)

        val mood = classifyMood(exactBpm, energy, brightness, warmth, camelot)
        val chroma = if (hasDsp && analysis!!.chroma.size == 12) {
            analysis.chroma.map { it.toFloat() }.toFloatArray()
        } else {
            synthesiseChromaFromCamelot(camelot)
        }
        val embedding = buildMertEmbedding(
            chroma = chroma,
            exactBpm = exactBpm,
            beatConf = beatConf,
            energy = energy,
            danceability = danceability,
            lowRatio = lowRatio,
            midRatio = midRatio,
            highRatio = highRatio,
            dynamicRange = (dr / 14.0).toFloat().coerceIn(0.1f, 1f),
            lufsNorm = lufsNorm,
            vocalPresence = vocalPresence,
            warmth = warmth,
            brightness = brightness,
        )

        val label = when {
            hasDsp && (analysis!!.headBeats != null || analysis.tailBeats != null || analysis.vocalWindows.isNotEmpty()) ->
                "Essentia + ONNX"
            hasDsp -> "Essentia DSP"
            else -> "MERT Prior"
        }

        return TrackProfile(
            trackId = id,
            bpm = exactBpm.roundToInt().coerceIn(55, 200),
            exactBpm = exactBpm,
            beatIntervalSec = beatInterval,
            beatConfidence = beatConf,
            key = keyLabel,
            camelot = camelot,
            energy = energy,
            danceability = danceability,
            warmth = warmth,
            brightness = brightness,
            vocalPresence = vocalPresence,
            loudnessLufs = lufs,
            dynamicRangeDb = dr,
            mood = mood,
            isDspVerified = hasDsp,
            sourceLabel = label,
            mertEmbedding = embedding,
        )
    }

    private fun buildMertEmbedding(
        chroma: FloatArray,
        exactBpm: Double,
        beatConf: Float,
        energy: Float,
        danceability: Float,
        lowRatio: Float,
        midRatio: Float,
        highRatio: Float,
        dynamicRange: Float,
        lufsNorm: Float,
        vocalPresence: Float,
        warmth: Float,
        brightness: Float,
    ): FloatArray {
        val vec = FloatArray(EMBEDDING_DIM)
        for (i in 0 until 12) {
            vec[i] = chroma.getOrElse(i) { 0f } * 1.15f
        }
        val bpmAngle = ((exactBpm - 60.0) / 140.0 * PI).toFloat()
        vec[12] = cos(bpmAngle) * 0.7f
        vec[13] = sin(bpmAngle) * 0.7f
        vec[14] = beatConf * 0.75f
        vec[15] = danceability * 0.85f
        vec[16] = lowRatio
        vec[17] = midRatio
        vec[18] = highRatio
        vec[19] = dynamicRange * 0.7f
        vec[20] = energy
        vec[21] = lufsNorm * 0.75f
        vec[22] = vocalPresence * 0.65f
        vec[23] = (warmth - brightness) * 0.6f + 0.5f

        var norm = 0f
        for (v in vec) norm += v * v
        val inv = if (norm > 1e-6f) 1f / sqrt(norm) else 1f
        for (i in vec.indices) vec[i] *= inv
        return vec
    }

    private fun cosineSimilarity(a: FloatArray, b: FloatArray): Float {
        if (a.size != b.size || a.isEmpty()) return 0.5f
        var dot = 0f
        for (i in a.indices) dot += a[i] * b[i]
        return ((dot + 1f) * 0.5f).coerceIn(0f, 1f)
    }

    private fun bestBeatmatchTempo(fromBpm: Double, toBpm: Double): Pair<Float, Float> {
        if (toBpm <= 1.0) return 1.0f to 0.5f
        val candidates = listOf(fromBpm / toBpm, (fromBpm * 2.0) / toBpm, (fromBpm * 0.5) / toBpm)
        val bestRatio = candidates.minByOrNull { abs(it - 1.0) } ?: 1.0
        val clamped = bestRatio.toFloat().coerceIn(0.72f, 1.38f)
        val stretchPenalty = abs(clamped - 1f)
        val fit = (1f - stretchPenalty * 2.4f).coerceIn(0.15f, 1.0f)
        return clamped to fit
    }

    private fun recommendTransitionStyle(
        fromP: TrackProfile,
        toP: TrackProfile,
        tempoFit: Float,
        cosine: Float,
    ): String = when {
        tempoFit >= 0.85f && (fromP.energy >= 0.68f || toP.energy >= 0.68f) -> "bass_swap"
        fromP.energy < toP.energy - 0.18f -> "rise"
        cosine < 0.65f || abs(fromP.brightness - toP.brightness) > 0.25f -> "filter_sweep"
        tempoFit >= 0.75f -> "blend"
        else -> "fade"
    }

    private fun classifyMood(
        bpm: Double,
        energy: Float,
        brightness: Float,
        warmth: Float,
        camelot: String,
    ): HushMood {
        val isMajor = camelot.endsWith("B")
        return when {
            energy >= 0.74f && isMajor -> HushMood.EUPHORIC
            energy >= 0.70f && bpm >= 116.0 -> HushMood.DRIVING
            energy >= 0.58f && warmth >= brightness -> HushMood.DARK_CLUB
            bpm <= 96.0 && energy < 0.52f && !isMajor -> HushMood.MELANCHOLIC
            energy < 0.52f -> HushMood.CHILL_AMBIENT
            else -> HushMood.WARM_GROOVE
        }
    }

    private fun vibeMatchBonus(hint: String, candidate: Song, p: TrackProfile): Float {
        var score = 0f
        val text = "${candidate.title} ${candidate.artist}".lowercase(Locale.ROOT)
        if (hint.split(' ').any { it.length >= 3 && text.contains(it) }) score += 0.35f
        if (hint.contains("club") || hint.contains("workout") || hint.contains("hype") || hint.contains("party")) {
            if (p.energy >= 0.65f) score += 0.45f
        }
        if (hint.contains("chill") || hint.contains("ambient") || hint.contains("sleep") || hint.contains("late")) {
            if (p.energy <= 0.58f) score += 0.45f
        }
        if (hint.contains("slow") || hint.contains("dream")) {
            if (p.bpm <= 106) score += 0.4f
        }
        return score
    }

    private fun deriveBpmPrior(song: Song, seed: Int): Double {
        val title = song.title.lowercase(Locale.ROOT)
        return when {
            title.contains("slowed") || title.contains("reverb") -> 76.0 + (seed % 18)
            title.contains("remix") || title.contains("club") || title.contains("phonk") -> 122.0 + (seed % 16)
            title.contains("lofi") || title.contains("acoustic") -> 84.0 + (seed % 18)
            else -> 94.0 + (seed % 38)
        }
    }

    private fun synthesiseChromaFromCamelot(camelot: String): FloatArray {
        val idx = ((camelot.dropLast(1).toIntOrNull() ?: 8) * 7) % 12
        val major = camelot.endsWith("B")
        val vec = FloatArray(12) { 0.05f }
        vec[idx] = 0.44f
        vec[(idx + if (major) 4 else 3) % 12] = 0.25f
        vec[(idx + 7) % 12] = 0.31f
        return vec
    }

    private fun defaultProfile(): TrackProfile = TrackProfile(
        trackId = "",
        bpm = 120,
        exactBpm = 120.0,
        beatIntervalSec = 0.5,
        beatConfidence = 0.5f,
        key = "A minor",
        camelot = "8A",
        energy = 0.6f,
        danceability = 0.65f,
        warmth = 0.5f,
        brightness = 0.5f,
        vocalPresence = 0.5f,
        loudnessLufs = -14.0,
        dynamicRangeDb = 6.0,
        mood = HushMood.WARM_GROOVE,
        isDspVerified = false,
        sourceLabel = "MERT Prior",
        mertEmbedding = synthesiseChromaFromCamelot("8A") + FloatArray(12) { 0.25f },
    )

    private val DEFAULT_KEYS = listOf(
        "A minor", "C major", "D minor", "F major", "E minor", "G major",
        "F# minor", "A major", "C minor", "Eb major", "G minor", "Bb major",
    )

    private val KEY_TO_CAMELOT = mapOf(
        "c major" to "8B", "cmaj" to "8B", "c" to "8B",
        "a minor" to "8A", "amin" to "8A", "am" to "8A",
        "g major" to "9B", "gmaj" to "9B", "g" to "9B",
        "e minor" to "9A", "emin" to "9A", "em" to "9A",
        "d major" to "10B", "dmaj" to "10B", "d" to "10B",
        "b minor" to "10A", "bmin" to "10A", "bm" to "10A",
        "a major" to "11B", "amaj" to "11B", "a" to "11B",
        "f# minor" to "11A", "f#min" to "11A", "f#m" to "11A", "gbmin" to "11A",
        "e major" to "12B", "emaj" to "12B", "e" to "12B",
        "c# minor" to "12A", "c#min" to "12A", "c#m" to "12A", "dbmin" to "12A",
        "b major" to "1B", "bmaj" to "1B", "b" to "1B",
        "g# minor" to "1A", "g#min" to "1A", "ab minor" to "1A", "abmin" to "1A", "g#m" to "1A",
        "f# major" to "2B", "f#maj" to "2B", "gb major" to "2B", "gbmaj" to "2B",
        "d# minor" to "2A", "d#min" to "2A", "eb minor" to "2A", "ebmin" to "2A", "ebm" to "2A",
        "c# major" to "3B", "c#maj" to "3B", "db major" to "3B", "dbmaj" to "3B",
        "bb minor" to "3A", "bbmin" to "3A", "a# minor" to "3A", "a#min" to "3A", "bbm" to "3A",
        "ab major" to "4B", "abmaj" to "4B", "g# major" to "4B", "g#maj" to "4B",
        "f minor" to "4A", "fmin" to "4A", "fm" to "4A",
        "eb major" to "5B", "ebmaj" to "5B", "d# major" to "5B",
        "c minor" to "5A", "cmin" to "5A", "cm" to "5A",
        "bb major" to "6B", "bbmaj" to "6B", "a# major" to "6B",
        "g minor" to "6A", "gmin" to "6A", "gm" to "6A",
        "f major" to "7B", "fmaj" to "7B", "f" to "7B",
        "d minor" to "7A", "dmin" to "7A", "dm" to "7A",
    )
}
