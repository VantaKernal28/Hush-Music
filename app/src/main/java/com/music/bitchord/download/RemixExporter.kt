package com.music.bitchord.download

import android.content.Context
import android.media.AudioFormat
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import com.music.bitchord.data.model.Song
import com.music.bitchord.data.settings.AppSettings
import com.music.bitchord.data.settings.EqualizerMode
import com.music.bitchord.playback.EqualizerProcessor
import com.music.bitchord.playback.RemixStudioController
import com.music.bitchord.playback.TransitionFilterProcessor
import com.music.bitchord.playback.audio.AudioBlock
import com.music.bitchord.playback.manualCurve
import com.music.bitchord.playback.toneCurve
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.coroutines.coroutineContext
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.tanh

/**
 * Memory-bounded streaming offline renderer that bakes Remix Studio settings
 * (speed, pitch, reverse, DJ filter, echo, active EQ, and optional 2-deck Spotify Mix levels)
 * into a 16-bit PCM WAV file saved into public `Music/Hush Remixes`.
 *
 * Uses temp 16-bit stereo 44.1 kHz PCM files instead of full-track in-memory FloatArrays so
 * even long DJ mixes render in under 4 MB peak heap without OutOfMemoryError.
 */
object RemixExporter {

    private const val TARGET_SAMPLE_RATE = 44100
    private const val TARGET_CHANNELS = 2
    private const val BYTES_PER_FRAME = TARGET_CHANNELS * 2
    private const val TIMEOUT_US = 10_000L
    private const val OLA_WIN_FRAMES = 1024
    private const val OLA_HOP_OUT = OLA_WIN_FRAMES / 2

    suspend fun exportRemixToDevice(
        context: Context,
        primarySong: Song,
        secondTrack: Song?,
        speed: Float,
        pitch: Float,
        deckAVolume: Float,
        deckBVolume: Float,
        deckBSpeed: Float,
        deckBPitch: Float,
        reverseDeckA: Boolean = false,
        djFilter: Float = 0f,
        djEchoSend: Float = 0f,
        onProgress: (Float) -> Unit,
    ): Result<String> = withContext(Dispatchers.IO) {
        val workDir = File(context.cacheDir, "remix_work_${System.nanoTime()}").apply { mkdirs() }
        var tempA: LocalFileSaver.TempAudio? = null
        var tempB: LocalFileSaver.TempAudio? = null
        val outWav = File(workDir, "remix_out.wav")
        try {
            onProgress(0.04f)
            tempA = LocalFileSaver.materializeAudioToTempFile(
                context = context,
                song = primarySong,
                allowWebm = true,
            ) { w, t ->
                if (t > 0L) onProgress(0.04f + 0.24f * (w.toFloat() / t.toFloat()).coerceIn(0f, 1f))
            }
            if (secondTrack != null) {
                tempB = LocalFileSaver.materializeAudioToTempFile(
                    context = context,
                    song = secondTrack,
                    allowWebm = true,
                ) { w, t ->
                    if (t > 0L) onProgress(0.28f + 0.16f * (w.toFloat() / t.toFloat()).coerceIn(0f, 1f))
                }
            }

            onProgress(0.46f)
            val deckAPcm = File(workDir, "deck_a.pcm")
            val deckAFrames = decodeAndProcessDeck(
                inputFile = tempA.file,
                workDir = workDir,
                tag = "a",
                outPcmFile = deckAPcm,
                speed = speed.coerceIn(0.5f, 1.5f),
                pitch = pitch.coerceIn(0.5f, 1.5f),
                applyEqualizer = true,
                reverseAudio = reverseDeckA,
                djFilter = djFilter,
                djEchoSend = djEchoSend,
            )
            if (deckAFrames <= 0L) {
                error("Could not decode audio frames for ${primarySong.title}")
            }
            coroutineContext.ensureActive()
            onProgress(0.72f)

            val deckBPcm: File?
            if (tempB != null) {
                val outB = File(workDir, "deck_b.pcm")
                val bFrames = decodeAndProcessDeck(
                    inputFile = tempB.file,
                    workDir = workDir,
                    tag = "b",
                    outPcmFile = outB,
                    speed = deckBSpeed.coerceIn(0.5f, 1.5f),
                    pitch = deckBPitch.coerceIn(0.5f, 1.5f),
                    applyEqualizer = false,
                )
                deckBPcm = if (bFrames > 0L) outB else null
            } else {
                deckBPcm = null
            }
            coroutineContext.ensureActive()
            onProgress(0.84f)

            val gainA = if (secondTrack != null && deckBPcm != null) {
                RemixStudioController.effectiveDeckAGain()
            } else {
                deckAVolume.coerceIn(0f, 1.2f)
            }
            val gainB = if (secondTrack != null && deckBPcm != null) {
                RemixStudioController.effectiveDeckBGain()
            } else {
                deckBVolume.coerceIn(0f, 1.2f)
            }

            mixPcmFilesToWav(
                deckAPcm = deckAPcm,
                deckBPcm = deckBPcm,
                outWav = outWav,
                totalFrames = deckAFrames,
                gainA = gainA,
                gainB = gainB,
            )

            onProgress(0.94f)
            val baseStem = if (secondTrack != null) {
                "${primarySong.title} x ${secondTrack.title} (Hush Remix)"
            } else {
                "${primarySong.title} (Hush Remix)"
            }
            val fakeRemixSong = primarySong.copy(title = baseStem)
            val displayName = DownloadStore.fileNameFor(fakeRemixSong, "wav")
            LocalFileSaver.writeFileToPublicMusic(
                context = context,
                sourceFile = outWav,
                displayName = displayName,
                mimeType = "audio/wav",
                subfolder = "Hush Remixes",
            )
            onProgress(1f)
            Result.success(displayName)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            val detail = e.message?.takeIf { it.isNotBlank() } ?: e.javaClass.simpleName
            Result.failure(IllegalStateException("Remix export failed: $detail", e))
        } finally {
            if (tempA?.deleteAfterUse == true) tempA.file.delete()
            if (tempB?.deleteAfterUse == true) tempB.file.delete()
            workDir.deleteRecursively()
        }
    }

    private suspend fun decodeAndProcessDeck(
        inputFile: File,
        workDir: File,
        tag: String,
        outPcmFile: File,
        speed: Float,
        pitch: Float,
        applyEqualizer: Boolean,
        reverseAudio: Boolean = false,
        djFilter: Float = 0f,
        djEchoSend: Float = 0f,
    ): Long {
        val rawFile = File(workDir, "raw_$tag.pcm")
        var frames = decodeToStereo44kPcm16(inputFile, rawFile)
        if (frames <= 0L) return 0L

        var currentFile = rawFile

        if (reverseAudio) {
            val revFile = File(workDir, "rev_$tag.pcm")
            reversePcm16File(currentFile, revFile, frames)
            if (currentFile != rawFile) currentFile.delete()
            currentFile = revFile
        }

        if (abs(pitch - 1f) >= 0.005f) {
            val pitchFile = File(workDir, "pitch_$tag.pcm")
            frames = resamplePcm16File(currentFile, pitchFile, frames, step = pitch.toDouble())
            if (currentFile != rawFile) currentFile.delete()
            currentFile = pitchFile
        }

        val tempoFactor = (speed / pitch).toDouble()
        if (abs(tempoFactor - 1.0) >= 0.01 && frames > OLA_WIN_FRAMES) {
            val tempoFile = File(workDir, "tempo_$tag.pcm")
            frames = timeStretchHannOlaFile(currentFile, tempoFile, frames, tempoFactor)
            if (currentFile != rawFile) currentFile.delete()
            currentFile = tempoFile
        }

        val needEq = applyEqualizer && AppSettings.equalizerEnabled.value
        val needFilter = djFilter < -0.02f || djFilter > 0.02f || djEchoSend > 0.02f
        if (!needEq && !needFilter) {
            if (currentFile != outPcmFile) {
                if (!currentFile.renameTo(outPcmFile)) {
                    currentFile.copyTo(outPcmFile, overwrite = true)
                    currentFile.delete()
                }
            }
            return frames
        }

        applyEqAndDjFxFile(
            srcFile = currentFile,
            dstFile = outPcmFile,
            needEq = needEq,
            djFilter = djFilter,
            djEchoSend = djEchoSend,
        )
        if (currentFile != rawFile && currentFile != outPcmFile) currentFile.delete()
        rawFile.delete()
        return frames
    }

    private suspend fun decodeToStereo44kPcm16(inputFile: File, outPcmFile: File): Long {
        val extractor = MediaExtractor()
        var codec: MediaCodec? = null
        try {
            extractor.setDataSource(inputFile.absolutePath)
            var audioTrackIndex = -1
            var format: MediaFormat? = null
            for (i in 0 until extractor.trackCount) {
                val f = extractor.getTrackFormat(i)
                val mime = f.getString(MediaFormat.KEY_MIME).orEmpty()
                if (mime.startsWith("audio/")) {
                    audioTrackIndex = i
                    format = f
                    break
                }
            }
            if (audioTrackIndex < 0 || format == null) {
                error("No audio track found in source file")
            }
            extractor.selectTrack(audioTrackIndex)

            val mime = format.getString(MediaFormat.KEY_MIME)
                ?: error("Audio track missing MIME type")
            var srcRate = format.getIntOrDefault(MediaFormat.KEY_SAMPLE_RATE, TARGET_SAMPLE_RATE)
            var srcChannels = format.getIntOrDefault(MediaFormat.KEY_CHANNEL_COUNT, 2).coerceAtLeast(1)
            var pcmEncoding = format.getIntOrDefault(MediaFormat.KEY_PCM_ENCODING, AudioFormat.ENCODING_PCM_16BIT)

            codec = MediaCodec.createDecoderByType(mime)
            codec.configure(format, null, null, 0)
            codec.start()

            val info = MediaCodec.BufferInfo()
            var inputDone = false
            var outputDone = false
            var emptyPolls = 0
            var writtenFrames = 0L

            var resampler = StreamingResampler(srcRate.toDouble() / TARGET_SAMPLE_RATE.toDouble())
            var scratchStereo = FloatArray(0)
            val byteChunk = ByteArray(16384 * BYTES_PER_FRAME)

            BufferedOutputStream(FileOutputStream(outPcmFile), 64 * 1024).use { out ->
                while (!outputDone) {
                    coroutineContext.ensureActive()
                    if (!inputDone) {
                        val inIdx = codec.dequeueInputBuffer(TIMEOUT_US)
                        if (inIdx >= 0) {
                            val buf = codec.getInputBuffer(inIdx)
                            if (buf != null) {
                                val read = extractor.readSampleData(buf, 0)
                                if (read < 0) {
                                    codec.queueInputBuffer(inIdx, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                                    inputDone = true
                                } else {
                                    codec.queueInputBuffer(inIdx, 0, read, extractor.sampleTime, 0)
                                    extractor.advance()
                                }
                            }
                        }
                    }

                    val outIdx = codec.dequeueOutputBuffer(info, TIMEOUT_US)
                    when {
                        outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                            emptyPolls = 0
                            val outFmt = codec.outputFormat
                            val nextRate = outFmt.getIntOrDefault(MediaFormat.KEY_SAMPLE_RATE, srcRate)
                            srcChannels = outFmt.getIntOrDefault(MediaFormat.KEY_CHANNEL_COUNT, srcChannels).coerceAtLeast(1)
                            pcmEncoding = outFmt.getIntOrDefault(MediaFormat.KEY_PCM_ENCODING, pcmEncoding)
                            if (nextRate != srcRate) {
                                srcRate = nextRate
                                resampler = StreamingResampler(srcRate.toDouble() / TARGET_SAMPLE_RATE.toDouble())
                            }
                        }
                        outIdx == MediaCodec.INFO_TRY_AGAIN_LATER -> {
                            emptyPolls++
                            if (inputDone && emptyPolls > 500) {
                                outputDone = true
                            }
                        }
                        outIdx >= 0 -> {
                            emptyPolls = 0
                            val outBuf = codec.getOutputBuffer(outIdx)
                            if (outBuf != null && info.size > 0) {
                                outBuf.position(info.offset)
                                outBuf.limit(info.offset + info.size)
                                val decodedFrames = decodeBufferToStereoFloats(
                                    buf = outBuf,
                                    byteCount = info.size,
                                    channels = srcChannels,
                                    pcmEncoding = pcmEncoding,
                                    scratch = scratchStereo,
                                ) { buf -> scratchStereo = buf }
                                if (decodedFrames > 0) {
                                    writtenFrames += resampler.writeResampled(
                                        srcStereo = scratchStereo,
                                        srcFrames = decodedFrames,
                                        byteChunk = byteChunk,
                                        out = out,
                                    )
                                }
                            }
                            codec.releaseOutputBuffer(outIdx, false)
                            if ((info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                                outputDone = true
                            }
                        }
                    }
                }
            }
            return writtenFrames
        } finally {
            runCatching { codec?.stop() }
            runCatching { codec?.release() }
            runCatching { extractor.release() }
        }
    }

    private fun MediaFormat.getIntOrDefault(key: String, fallback: Int): Int =
        if (containsKey(key)) getInteger(key) else fallback

    private inline fun decodeBufferToStereoFloats(
        buf: ByteBuffer,
        byteCount: Int,
        channels: Int,
        pcmEncoding: Int,
        scratch: FloatArray,
        onGrow: (FloatArray) -> Unit,
    ): Int {
        val ch = channels.coerceAtLeast(1)
        return when (pcmEncoding) {
            AudioFormat.ENCODING_PCM_FLOAT -> {
                val floatCount = byteCount / 4
                val frames = floatCount / ch
                val need = frames * 2
                val dst = if (scratch.size >= need) scratch else FloatArray(need).also(onGrow)
                val fb = buf.order(ByteOrder.LITTLE_ENDIAN).asFloatBuffer()
                for (f in 0 until frames) {
                    var l = 0f
                    var r = 0f
                    for (c in 0 until ch) {
                        val s = fb.get()
                        if (c == 0) l = s
                        if (c == 1) r = s
                    }
                    dst[f * 2] = l
                    dst[f * 2 + 1] = if (ch > 1) r else l
                }
                frames
            }
            AudioFormat.ENCODING_PCM_8BIT -> {
                val frames = byteCount / ch
                val need = frames * 2
                val dst = if (scratch.size >= need) scratch else FloatArray(need).also(onGrow)
                for (f in 0 until frames) {
                    var l = 0f
                    var r = 0f
                    for (c in 0 until ch) {
                        val s = ((buf.get().toInt() and 0xFF) - 128) / 128f
                        if (c == 0) l = s
                        if (c == 1) r = s
                    }
                    dst[f * 2] = l
                    dst[f * 2 + 1] = if (ch > 1) r else l
                }
                frames
            }
            else -> {
                val shortCount = byteCount / 2
                val frames = shortCount / ch
                val need = frames * 2
                val dst = if (scratch.size >= need) scratch else FloatArray(need).also(onGrow)
                val sb = buf.order(ByteOrder.LITTLE_ENDIAN).asShortBuffer()
                for (f in 0 until frames) {
                    var l = 0f
                    var r = 0f
                    for (c in 0 until ch) {
                        val s = sb.get() / 32768f
                        if (c == 0) l = s
                        if (c == 1) r = s
                    }
                    dst[f * 2] = l
                    dst[f * 2 + 1] = if (ch > 1) r else l
                }
                frames
            }
        }
    }

    /** Carries linear interpolation phase seamlessly across MediaCodec buffer boundaries. */
    private class StreamingResampler(private val step: Double) {
        private var pos = 0.0
        private var hasPrev = false
        private var prevL = 0f
        private var prevR = 0f

        fun writeResampled(
            srcStereo: FloatArray,
            srcFrames: Int,
            byteChunk: ByteArray,
            out: BufferedOutputStream,
        ): Long {
            if (srcFrames <= 0) return 0L
            if (abs(step - 1.0) < 1e-6) {
                var bi = 0
                for (f in 0 until srcFrames) {
                    bi = writeStereoShortToChunk(srcStereo[f * 2], srcStereo[f * 2 + 1], byteChunk, bi, out)
                }
                if (bi > 0) out.write(byteChunk, 0, bi)
                return srcFrames.toLong()
            }

            var written = 0L
            var bi = 0
            while (pos < srcFrames - 1) {
                val i0 = floor(pos).toInt()
                val frac = (pos - i0).toFloat()
                val l0: Float
                val r0: Float
                val l1: Float
                val r1: Float
                if (i0 < 0 && hasPrev) {
                    l0 = prevL
                    r0 = prevR
                    l1 = srcStereo[0]
                    r1 = srcStereo[1]
                } else {
                    val safeI0 = i0.coerceIn(0, srcFrames - 1)
                    val safeI1 = (safeI0 + 1).coerceIn(0, srcFrames - 1)
                    l0 = srcStereo[safeI0 * 2]
                    r0 = srcStereo[safeI0 * 2 + 1]
                    l1 = srcStereo[safeI1 * 2]
                    r1 = srcStereo[safeI1 * 2 + 1]
                }
                val ol = l0 + (l1 - l0) * frac
                val or = r0 + (r1 - r0) * frac
                bi = writeStereoShortToChunk(ol, or, byteChunk, bi, out)
                written++
                pos += step
            }
            if (bi > 0) out.write(byteChunk, 0, bi)
            prevL = srcStereo[(srcFrames - 1) * 2]
            prevR = srcStereo[(srcFrames - 1) * 2 + 1]
            hasPrev = true
            pos -= srcFrames
            return written
        }
    }

    private suspend fun reversePcm16File(srcFile: File, dstFile: File, totalFrames: Long) {
        val blockFrames = 16384
        val buf = ByteArray(blockFrames * BYTES_PER_FRAME)
        val rev = ByteArray(blockFrames * BYTES_PER_FRAME)
        RandomAccessFile(srcFile, "r").use { raf ->
            BufferedOutputStream(FileOutputStream(dstFile), 64 * 1024).use { out ->
                var remaining = totalFrames
                while (remaining > 0L) {
                    coroutineContext.ensureActive()
                    val count = min(blockFrames.toLong(), remaining).toInt()
                    val startFrame = remaining - count
                    raf.seek(startFrame * BYTES_PER_FRAME)
                    raf.readFully(buf, 0, count * BYTES_PER_FRAME)
                    for (f in 0 until count) {
                        val srcOff = (count - 1 - f) * BYTES_PER_FRAME
                        val dstOff = f * BYTES_PER_FRAME
                        rev[dstOff] = buf[srcOff]
                        rev[dstOff + 1] = buf[srcOff + 1]
                        rev[dstOff + 2] = buf[srcOff + 2]
                        rev[dstOff + 3] = buf[srcOff + 3]
                    }
                    out.write(rev, 0, count * BYTES_PER_FRAME)
                    remaining = startFrame
                }
            }
        }
    }

    private suspend fun resamplePcm16File(
        srcFile: File,
        dstFile: File,
        totalFrames: Long,
        step: Double,
    ): Long {
        val inChunkFrames = 8192
        val inBytes = ByteArray(inChunkFrames * BYTES_PER_FRAME)
        val inFloats = FloatArray(inChunkFrames * 2)
        val byteChunk = ByteArray(16384 * BYTES_PER_FRAME)
        val resampler = StreamingResampler(step)
        var written = 0L
        BufferedInputStream(FileInputStream(srcFile), 64 * 1024).use { input ->
            BufferedOutputStream(FileOutputStream(dstFile), 64 * 1024).use { out ->
                var left = totalFrames
                while (left > 0L) {
                    coroutineContext.ensureActive()
                    val toReadFrames = min(inChunkFrames.toLong(), left).toInt()
                    val needBytes = toReadFrames * BYTES_PER_FRAME
                    var readSoFar = 0
                    while (readSoFar < needBytes) {
                        val r = input.read(inBytes, readSoFar, needBytes - readSoFar)
                        if (r < 0) break
                        readSoFar += r
                    }
                    val actualFrames = readSoFar / BYTES_PER_FRAME
                    if (actualFrames <= 0) break
                    pcmBytesToStereoFloats(inBytes, actualFrames, inFloats)
                    written += resampler.writeResampled(inFloats, actualFrames, byteChunk, out)
                    left -= actualFrames
                }
            }
        }
        return written
    }

    private suspend fun timeStretchHannOlaFile(
        srcFile: File,
        dstFile: File,
        totalFrames: Long,
        tempoFactor: Double,
    ): Long {
        val hann = FloatArray(OLA_WIN_FRAMES) { i ->
            (0.5 * (1.0 - cos(2.0 * PI * i / OLA_WIN_FRAMES))).toFloat()
        }
        val hopIn = (OLA_HOP_OUT * tempoFactor).coerceAtLeast(64.0)
        val ringCapFrames = 8192
        val ringFloats = FloatArray(ringCapFrames * 2)
        var ringHeadFrame = 0L
        var ringBufferedFrames = 0

        val olaAcc = FloatArray(OLA_WIN_FRAMES * 2)
        val readBytes = ByteArray(4096 * BYTES_PER_FRAME)
        val byteChunk = ByteArray(OLA_HOP_OUT * BYTES_PER_FRAME)

        var inPos = 0.0
        var writtenFrames = 0L
        var eof = false

        BufferedInputStream(FileInputStream(srcFile), 64 * 1024).use { input ->
            BufferedOutputStream(FileOutputStream(dstFile), 64 * 1024).use { out ->
                while (true) {
                    coroutineContext.ensureActive()
                    val needStart = inPos.toLong()
                    val needEnd = needStart + OLA_WIN_FRAMES

                    if (needStart > ringHeadFrame) {
                        val drop = min((needStart - ringHeadFrame).toInt(), ringBufferedFrames)
                        if (drop > 0) {
                            val remain = ringBufferedFrames - drop
                            if (remain > 0) {
                                System.arraycopy(ringFloats, drop * 2, ringFloats, 0, remain * 2)
                            }
                            ringHeadFrame += drop
                            ringBufferedFrames = remain
                        }
                    }

                    while (!eof && ringHeadFrame + ringBufferedFrames < needEnd) {
                        val freeFrames = ringCapFrames - ringBufferedFrames
                        if (freeFrames <= 0) break
                        val toRead = min(4096, freeFrames)
                        val r = input.readNBytesCompat(readBytes, toRead * BYTES_PER_FRAME)
                        val gotFrames = r / BYTES_PER_FRAME
                        if (gotFrames <= 0) {
                            eof = true
                            break
                        }
                        pcmBytesToStereoFloats(readBytes, gotFrames, ringFloats, ringBufferedFrames * 2)
                        ringBufferedFrames += gotFrames
                    }

                    if (needStart < ringHeadFrame || needEnd > ringHeadFrame + ringBufferedFrames) {
                        break
                    }

                    val localOffset = (needStart - ringHeadFrame).toInt()
                    for (i in 0 until OLA_WIN_FRAMES) {
                        val w = hann[i]
                        val sIdx = (localOffset + i) * 2
                        val dIdx = i * 2
                        olaAcc[dIdx] += ringFloats[sIdx] * w
                        olaAcc[dIdx + 1] += ringFloats[sIdx + 1] * w
                    }

                    var bi = 0
                    for (f in 0 until OLA_HOP_OUT) {
                        bi = writeStereoShortPair(olaAcc[f * 2], olaAcc[f * 2 + 1], byteChunk, bi)
                    }
                    out.write(byteChunk, 0, bi)
                    writtenFrames += OLA_HOP_OUT

                    val shiftSamples = OLA_HOP_OUT * 2
                    System.arraycopy(olaAcc, shiftSamples, olaAcc, 0, shiftSamples)
                    olaAcc.fill(0f, shiftSamples, olaAcc.size)
                    inPos += hopIn
                }
            }
        }
        return writtenFrames.coerceAtLeast(min(totalFrames, 1L))
    }

    private suspend fun applyEqAndDjFxFile(
        srcFile: File,
        dstFile: File,
        needEq: Boolean,
        djFilter: Float,
        djEchoSend: Float,
    ) {
        val eq = if (needEq) {
            EqualizerProcessor().apply {
                val curve = when (AppSettings.equalizerMode.value) {
                    EqualizerMode.DYNAMIC -> toneCurve(
                        x = AppSettings.equalizerToneX.value,
                        y = AppSettings.equalizerToneY.value,
                        focused = AppSettings.equalizerFocused.value,
                    )
                    EqualizerMode.MANUAL -> manualCurve(AppSettings.equalizerBands.value)
                }
                configure(TARGET_SAMPLE_RATE, TARGET_CHANNELS)
                setTuning(true, curve, AppSettings.equalizerBalance.value)
            }
        } else null

        val djProc = if (djFilter < -0.02f || djFilter > 0.02f || djEchoSend > 0.02f) {
            TransitionFilterProcessor().apply {
                configure(TARGET_SAMPLE_RATE, TARGET_CHANNELS)
                if (djFilter < -0.02f) {
                    val norm = (1f + djFilter).coerceIn(0f, 1f)
                    val hz = 280f * exp(ln(20_000f / 280f) * norm)
                    setCutoffs(hz, TransitionFilterProcessor.OFF_HZ)
                } else if (djFilter > 0.02f) {
                    val norm = djFilter.coerceIn(0f, 1f)
                    val hz = 30f * exp(ln(2_000f / 30f) * norm)
                    setCutoffs(TransitionFilterProcessor.OPEN_HZ, hz)
                }
                if (djEchoSend > 0.02f) {
                    setEcho(0.32f, djEchoSend * 0.85f, 1f)
                }
            }
        } else null

        val blockFrames = AudioBlock.DEFAULT_CAPACITY_FRAMES
        val block = AudioBlock(channelCount = TARGET_CHANNELS, capacityFrames = blockFrames)
        val ioBytes = ByteArray(blockFrames * BYTES_PER_FRAME)

        BufferedInputStream(FileInputStream(srcFile), 64 * 1024).use { input ->
            BufferedOutputStream(FileOutputStream(dstFile), 64 * 1024).use { out ->
                while (true) {
                    coroutineContext.ensureActive()
                    val r = input.readNBytesCompat(ioBytes, ioBytes.size)
                    val frames = r / BYTES_PER_FRAME
                    if (frames <= 0) break
                    pcmBytesToStereoFloats(ioBytes, frames, block.samples)
                    block.setFrameCount(frames)
                    eq?.process(block)
                    djProc?.process(block)
                    var bi = 0
                    for (f in 0 until frames) {
                        bi = writeStereoShortPair(block.samples[f * 2], block.samples[f * 2 + 1], ioBytes, bi)
                    }
                    out.write(ioBytes, 0, bi)
                }
            }
        }
    }

    private suspend fun mixPcmFilesToWav(
        deckAPcm: File,
        deckBPcm: File?,
        outWav: File,
        totalFrames: Long,
        gainA: Float,
        gainB: Float,
    ) {
        val chunkFrames = 8192
        val bufA = ByteArray(chunkFrames * BYTES_PER_FRAME)
        val bufB = if (deckBPcm != null) ByteArray(chunkFrames * BYTES_PER_FRAME) else null
        val outBuf = ByteArray(chunkFrames * BYTES_PER_FRAME)

        RandomAccessFile(outWav, "rw").use { raf ->
            writeWavHeader(raf, 0L, TARGET_SAMPLE_RATE, TARGET_CHANNELS)
            var totalDataBytes = 0L
            BufferedInputStream(FileInputStream(deckAPcm), 64 * 1024).use { inA ->
                val inB = deckBPcm?.let { BufferedInputStream(FileInputStream(it), 64 * 1024) }
                try {
                    var framesDone = 0L
                    while (framesDone < totalFrames) {
                        coroutineContext.ensureActive()
                        val wantFrames = min(chunkFrames.toLong(), totalFrames - framesDone).toInt()
                        val rA = inA.readNBytesCompat(bufA, wantFrames * BYTES_PER_FRAME)
                        val gotFrames = rA / BYTES_PER_FRAME
                        if (gotFrames <= 0) break
                        val gotBytesB = if (inB != null && bufB != null) {
                            inB.readNBytesCompat(bufB, gotFrames * BYTES_PER_FRAME)
                        } else {
                            0
                        }
                        val bFrames = gotBytesB / BYTES_PER_FRAME
                        for (f in 0 until gotFrames) {
                            for (c in 0 until TARGET_CHANNELS) {
                                val off = f * BYTES_PER_FRAME + c * 2
                                val a = readLittleShort(bufA, off) / 32768f * gainA
                                val mixed = if (bufB != null && f < bFrames) {
                                    val b = readLittleShort(bufB, off) / 32768f * gainB
                                    tanh((a + b).toDouble()).toFloat()
                                } else {
                                    a.coerceIn(-1f, 1f)
                                }
                                val s = (mixed.coerceIn(-1f, 1f) * 32767f).roundToInt().toShort()
                                outBuf[off] = (s.toInt() and 0xFF).toByte()
                                outBuf[off + 1] = ((s.toInt() shr 8) and 0xFF).toByte()
                            }
                        }
                        val bytesNow = gotFrames * BYTES_PER_FRAME
                        raf.write(outBuf, 0, bytesNow)
                        totalDataBytes += bytesNow
                        framesDone += gotFrames
                    }
                } finally {
                    inB?.close()
                }
            }
            raf.seek(0)
            writeWavHeader(raf, totalDataBytes, TARGET_SAMPLE_RATE, TARGET_CHANNELS)
        }
    }

    private fun BufferedInputStream.readNBytesCompat(dst: ByteArray, length: Int): Int {
        var total = 0
        while (total < length) {
            val r = read(dst, total, length - total)
            if (r < 0) break
            total += r
        }
        return total
    }

    private fun readLittleShort(buf: ByteArray, offset: Int): Int {
        val lo = buf[offset].toInt() and 0xFF
        val hi = buf[offset + 1].toInt()
        return (hi shl 8) or lo
    }

    private fun pcmBytesToStereoFloats(
        srcBytes: ByteArray,
        frames: Int,
        dstFloats: FloatArray,
        dstFloatOffset: Int = 0,
    ) {
        for (f in 0 until frames) {
            val bOff = f * BYTES_PER_FRAME
            val dOff = dstFloatOffset + f * 2
            dstFloats[dOff] = readLittleShort(srcBytes, bOff) / 32768f
            dstFloats[dOff + 1] = readLittleShort(srcBytes, bOff + 2) / 32768f
        }
    }

    private fun writeStereoShortToChunk(
        left: Float,
        right: Float,
        byteChunk: ByteArray,
        offset: Int,
        out: BufferedOutputStream,
    ): Int {
        var bi = offset
        if (bi + 4 > byteChunk.size) {
            out.write(byteChunk, 0, bi)
            bi = 0
        }
        return writeStereoShortPair(left, right, byteChunk, bi)
    }

    private fun writeStereoShortPair(left: Float, right: Float, dst: ByteArray, offset: Int): Int {
        val sl = (left.coerceIn(-1f, 1f) * 32767f).roundToInt().toShort()
        val sr = (right.coerceIn(-1f, 1f) * 32767f).roundToInt().toShort()
        dst[offset] = (sl.toInt() and 0xFF).toByte()
        dst[offset + 1] = ((sl.toInt() shr 8) and 0xFF).toByte()
        dst[offset + 2] = (sr.toInt() and 0xFF).toByte()
        dst[offset + 3] = ((sr.toInt() shr 8) and 0xFF).toByte()
        return offset + 4
    }

    private fun writeWavHeader(
        raf: RandomAccessFile,
        dataLength: Long,
        sampleRate: Int,
        channels: Int,
    ) {
        val byteRate = sampleRate * channels * 2
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN)
        header.put("RIFF".toByteArray(Charsets.US_ASCII))
        header.putInt((36L + dataLength).toInt())
        header.put("WAVE".toByteArray(Charsets.US_ASCII))
        header.put("fmt ".toByteArray(Charsets.US_ASCII))
        header.putInt(16)
        header.putShort(1.toShort())
        header.putShort(channels.toShort())
        header.putInt(sampleRate)
        header.putInt(byteRate)
        header.putShort((channels * 2).toShort())
        header.putShort(16.toShort())
        header.put("data".toByteArray(Charsets.US_ASCII))
        header.putInt(dataLength.toInt())
        raf.write(header.array())
    }
}
