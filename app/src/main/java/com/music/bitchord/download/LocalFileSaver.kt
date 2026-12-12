package com.music.bitchord.download

import android.content.ContentValues
import android.content.Context
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import com.music.bitchord.data.innertube.StreamResolver
import com.music.bitchord.data.model.Song
import com.music.bitchord.data.settings.AppSettings
import com.music.bitchord.data.sources.SourceRegistry
import com.music.bitchord.data.sources.SourceResolver
import com.music.bitchord.playback.AudioCache
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.InputStream
import java.util.Locale

/**
 * Direct local file export helper for tracks, remixes, and playlists.
 * Writes directly to public `Music/Hush Music` (or subfolder) via MediaStore.
 */
object LocalFileSaver {

    data class TempAudio(
        val file: File,
        val extension: String,
        val mimeType: String,
        val deleteAfterUse: Boolean = true,
    )

    fun mimeForExtension(ext: String): String = when (ext.lowercase(Locale.ROOT).trim('.')) {
        "flac" -> "audio/flac"
        "wav", "wave" -> "audio/wav"
        "mp3" -> "audio/mpeg"
        "ogg", "opus" -> "audio/ogg"
        "webm" -> "audio/webm"
        "aac" -> "audio/aac"
        else -> "audio/mp4"
    }

    fun extensionFromMime(mime: String?): String = when {
        mime == null -> "m4a"
        "flac" in mime -> "flac"
        "wav" in mime -> "wav"
        "mpeg" in mime || "mp3" in mime -> "mp3"
        "ogg" in mime || "opus" in mime -> "opus"
        "aac" in mime -> "aac"
        else -> "m4a"
    }

    suspend fun saveTrackToPublicMusic(
        context: Context,
        song: Song,
        subfolder: String = DownloadStore.FOLDER,
        onProgress: (Float) -> Unit = {},
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val temp = materializeAudioToTempFile(context, song) { written, total ->
                if (total > 0L) onProgress((written.toFloat() / total.toFloat()).coerceIn(0f, 0.9f))
            }
            try {
                val safeExt = if (temp.extension == "webm") "m4a" else temp.extension
                val displayName = DownloadStore.fileNameFor(song, safeExt)
                val finalMime = mimeForExtension(safeExt)
                writeFileToPublicMusic(
                    context = context,
                    sourceFile = temp.file,
                    displayName = displayName,
                    mimeType = finalMime,
                    subfolder = subfolder,
                )
                onProgress(1f)
                displayName
            } finally {
                if (temp.deleteAfterUse) temp.file.delete()
            }
        }
    }

    suspend fun savePlaylistToPublicMusic(
        context: Context,
        playlistTitle: String,
        songs: List<Song>,
        onTrackDone: (done: Int, total: Int) -> Unit = { _, _ -> },
    ): Pair<Int, Int> = withContext(Dispatchers.IO) {
        val cleanFolder = playlistTitle
            .replace(Regex("""[\\/:*?"<>|\x00-\x1F]"""), " ")
            .replace(Regex("""\s+"""), " ")
            .trim()
            .take(60)
            .ifBlank { "Playlist" }
        val targetSubfolder = "${DownloadStore.FOLDER}/$cleanFolder"
        var savedCount = 0
        songs.forEachIndexed { idx, song ->
            val result = saveTrackToPublicMusic(context, song, subfolder = targetSubfolder)
            if (result.isSuccess) savedCount++
            onTrackDone(idx + 1, songs.size)
        }
        savedCount to songs.size
    }

    suspend fun materializeAudioToTempFile(
        context: Context,
        song: Song,
        allowWebm: Boolean = false,
        onProgress: (written: Long, total: Long) -> Unit = { _, _ -> },
    ): TempAudio = withContext(Dispatchers.IO) {
        val tempDir = File(context.cacheDir, "local_export_tmp").apply { mkdirs() }

        // 1. Existing local file or saved internal download
        val existingUri = song.localUri?.takeIf { it.isNotBlank() }?.let(Uri::parse)
            ?: Downloads.savedUri(context, song.videoId)
        if (existingUri != null) {
            copyUriToTemp(context, existingUri, tempDir, song.videoId, allowWebm)?.let { return@withContext it }
        }

        // 2. Complete cached copy in ExoPlayer cache
        val cached = AudioCache.completeCopyOf(song.videoId)
        if (cached != null) {
            val outFile = File(tempDir, "cache_${song.videoId}_${System.nanoTime()}.${cached.extension}")
            try {
                outFile.outputStream().use { out ->
                    AudioCache.copyOut(cached, out, onProgress)
                }
                if (outFile.length() > 0L) {
                    return@withContext TempAudio(outFile, cached.extension, cached.mimeType)
                }
                outFile.delete()
            } catch (_: Throwable) {
                outFile.delete()
            }
        }

        // 3. Addon source track
        val addonKey = SourceRegistry.parseTrackKey(song.videoId)
        if (addonKey != null) {
            val addonUri = Uri.parse(SourceRegistry.trackUri(addonKey.first, addonKey.second))
            val stream = SourceResolver.resolve(addonUri)
            if (stream != null) {
                val ext = extensionFromMime(stream.format.codec)
                val outFile = File(tempDir, "addon_${song.videoId.hashCode()}_${System.nanoTime()}.$ext")
                try {
                    outFile.outputStream().use { out ->
                        Downloader.fetchDirect(stream.url, stream.headers, out, onProgress)
                    }
                    return@withContext TempAudio(outFile, ext, mimeForExtension(ext))
                } catch (e: Throwable) {
                    outFile.delete()
                    throw e
                }
            }
        }

        // 4. YouTube Music download stream: prefer m4a, fall back to Opus/WebM when caller decodes locally (e.g. RemixExporter).
        val quality = AppSettings.downloadQuality.value
        var lastError: Throwable? = null
        val m4aModes = if (allowWebm) listOf(true, false) else listOf(true)
        for (requireM4a in m4aModes) {
            try {
                val stream = StreamResolver.resolveForDownload(song.videoId, quality.maxKbps, requireM4a = requireM4a)
                val outFile = File(tempDir, "yt_${song.videoId}_${System.nanoTime()}.${stream.downloadExtension}")
                try {
                    outFile.outputStream().use { out ->
                        Downloader.fetch(song.videoId, stream, quality.maxKbps, requireM4a = requireM4a, out, onProgress)
                    }
                    if (outFile.length() > 0L) {
                        return@withContext TempAudio(outFile, stream.downloadExtension, stream.downloadMimeType)
                    }
                    outFile.delete()
                } catch (e: CancellationException) {
                    outFile.delete()
                    throw e
                } catch (e: Throwable) {
                    outFile.delete()
                    lastError = e
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                lastError = e
            }
        }
        // 5. Last-resort playback stream fallback for local DSP remix decoding when download ladder is unavailable.
        if (allowWebm) {
            try {
                val playUrl = StreamResolver.resolve(song.videoId)
                val mime = if ("mime=audio%2Fmp4" in playUrl || "mime=audio/mp4" in playUrl) "audio/mp4" else "audio/webm"
                val ext = if (mime == "audio/mp4") "m4a" else "webm"
                val playStream = StreamResolver.Stream(playUrl, quality.maxKbps, mime)
                val outFile = File(tempDir, "play_${song.videoId}_${System.nanoTime()}.$ext")
                try {
                    outFile.outputStream().use { out ->
                        Downloader.fetch(song.videoId, playStream, quality.maxKbps, requireM4a = false, out, onProgress)
                    }
                    if (outFile.length() > 0L) {
                        return@withContext TempAudio(outFile, ext, mime)
                    }
                    outFile.delete()
                } catch (e: CancellationException) {
                    outFile.delete()
                    throw e
                } catch (_: Throwable) {
                    outFile.delete()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                if (lastError == null) lastError = e
            }
        }
        throw lastError ?: IllegalStateException("Could not resolve audio stream for ${song.title}")
    }

    private fun copyUriToTemp(
        context: Context,
        uri: Uri,
        tempDir: File,
        videoId: String,
        allowWebm: Boolean = false,
    ): TempAudio? = runCatching {
        val mime = context.contentResolver.getType(uri)
        val extFromUri = uri.lastPathSegment
            ?.substringAfterLast('.', "")
            ?.takeIf { it.length in 2..5 }
            ?.lowercase(Locale.ROOT)
        val ext = extFromUri ?: extensionFromMime(mime)
        if (ext == "m3u8" || (!allowWebm && ext == "webm")) return null

        val outFile = File(tempDir, "local_${videoId.hashCode()}_${System.nanoTime()}.$ext")
        val input: InputStream = if (uri.scheme == "file") {
            File(requireNotNull(uri.path)).inputStream()
        } else {
            context.contentResolver.openInputStream(uri) ?: return null
        }
        input.use { src ->
            outFile.outputStream().use { dst ->
                src.copyTo(dst)
            }
        }
        if (outFile.length() == 0L) {
            outFile.delete()
            return null
        }
        TempAudio(outFile, ext, mime ?: mimeForExtension(ext))
    }.getOrNull()

    fun writeFileToPublicMusic(
        context: Context,
        sourceFile: File,
        displayName: String,
        mimeType: String,
        subfolder: String = DownloadStore.FOLDER,
    ): Uri {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val resolver = context.contentResolver
            val uniqueName = nextUniquePublicName(displayName)
            val mimeCandidates = if (mimeType == "audio/wav" || mimeType == "audio/x-wav") {
                listOf("audio/wav", "audio/x-wav", "application/octet-stream")
            } else {
                listOf(mimeType)
            }
            // Try Music collection first, then Downloads collection if MediaProvider rejects audio MIME/folder.
            val targets = mimeCandidates.map { candidateMime ->
                Triple(
                    MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                    "${Environment.DIRECTORY_MUSIC}/$subfolder",
                    candidateMime to true,
                )
            } + listOf(
                Triple(
                    MediaStore.Downloads.EXTERNAL_CONTENT_URI,
                    "${Environment.DIRECTORY_DOWNLOADS}/$subfolder",
                    mimeType to false,
                ),
            )
            var lastErr: Throwable? = null
            for ((collection, relPath, mimeAndAudio) in targets) {
                val (candidateMime, isAudio) = mimeAndAudio
                val values = ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME, uniqueName)
                    put(MediaStore.MediaColumns.MIME_TYPE, candidateMime)
                    put(MediaStore.MediaColumns.RELATIVE_PATH, relPath)
                    if (isAudio) put(MediaStore.Audio.Media.IS_MUSIC, 1)
                    put(MediaStore.MediaColumns.IS_PENDING, 1)
                }
                val itemUri = runCatching { resolver.insert(collection, values) }
                    .onFailure { lastErr = it }
                    .getOrNull() ?: continue
                try {
                    resolver.openOutputStream(itemUri)?.use { out ->
                        sourceFile.inputStream().use { src -> src.copyTo(out) }
                    } ?: error("Could not open MediaStore stream for $uniqueName")
                    values.clear()
                    values.put(MediaStore.MediaColumns.IS_PENDING, 0)
                    resolver.update(itemUri, values, null, null)
                    return itemUri
                } catch (e: Throwable) {
                    runCatching { resolver.delete(itemUri, null, null) }
                    lastErr = e
                }
            }
            throw lastErr ?: IllegalStateException("Could not save $displayName to Music or Downloads")
        } else {
            val publicRoot = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MUSIC)
            val publicTarget = runCatching {
                @Suppress("DEPRECATION")
                val dir = File(publicRoot, subfolder).apply { mkdirs() }
                val target = uniqueFileInDir(dir, displayName)
                sourceFile.inputStream().use { src ->
                    target.outputStream().use { out -> src.copyTo(out) }
                }
                MediaScannerConnection.scanFile(context, arrayOf(target.absolutePath), arrayOf(mimeType), null)
                Uri.fromFile(target)
            }
            if (publicTarget.isSuccess) return publicTarget.getOrThrow()

            // Fallback to app external Music dir when legacy runtime storage permission is missing.
            val appDir = File(
                context.getExternalFilesDir(Environment.DIRECTORY_MUSIC) ?: context.filesDir,
                subfolder,
            ).apply { mkdirs() }
            val fallback = uniqueFileInDir(appDir, displayName)
            sourceFile.inputStream().use { src ->
                fallback.outputStream().use { out -> src.copyTo(out) }
            }
            return Uri.fromFile(fallback)
        }
    }

    private fun nextUniquePublicName(displayName: String): String {
        val dot = displayName.lastIndexOf('.')
        val stem = if (dot > 0) displayName.substring(0, dot) else displayName
        val ext = if (dot > 0) displayName.substring(dot) else ""
        val stamp = (System.currentTimeMillis() / 1000L) % 100_000L
        return if (stem.contains("(Hush Remix)")) "${stem}_$stamp$ext" else displayName
    }

    private fun uniqueFileInDir(dir: File, displayName: String): File {
        val initial = File(dir, displayName)
        if (!initial.exists()) return initial
        val dot = displayName.lastIndexOf('.')
        val stem = if (dot > 0) displayName.substring(0, dot) else displayName
        val ext = if (dot > 0) displayName.substring(dot) else ""
        var n = 2
        while (true) {
            val candidate = File(dir, "$stem ($n)$ext")
            if (!candidate.exists()) return candidate
            n++
        }
    }
}
