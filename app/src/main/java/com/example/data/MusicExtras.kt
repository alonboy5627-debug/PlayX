package com.example.data

import android.content.Context
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMuxer
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.nio.ByteBuffer

object LrcLyricsParser {
    private val tagRegex = Regex("""\[(\d{1,3}):(\d{2})(?:[.:](\d{1,3}))?]""")
    private val offsetRegex = Regex("""\[offset:\s*([+-]?\d+)\s*]""", RegexOption.IGNORE_CASE)

    /**
     * Parses synced `.lrc` lyrics (supporting multi-timestamp lines and `[offset:ms]`).
     * Falls back cleanly to plain unsynced lines (with timeMs = -1L) if no timestamps are found.
     */
    fun parse(raw: String): List<LrcLine> {
        if (raw.isBlank()) return emptyList()
        val normalized = raw.replace("\r\n", "\n").replace("\r", "\n")
        val globalOffsetMs = offsetRegex.find(normalized)?.groupValues?.getOrNull(1)?.toLongOrNull() ?: 0L

        val synced = mutableListOf<LrcLine>()
        val plain = mutableListOf<LrcLine>()

        for (rawLine in normalized.lineSequence()) {
            val line = rawLine.trim()
            if (line.isBlank()) continue
            val matches = tagRegex.findAll(line).toList()
            if (matches.isNotEmpty()) {
                val lyricText = line.replace(tagRegex, "").trim()
                if (lyricText.isBlank()) continue
                for (m in matches) {
                    val min = m.groupValues[1].toLongOrNull() ?: 0L
                    val sec = m.groupValues[2].toLongOrNull() ?: 0L
                    val fracStr = m.groupValues.getOrNull(3).orEmpty()
                    val fracMs = when (fracStr.length) {
                        0 -> 0L
                        1 -> fracStr.toLong() * 100L
                        2 -> fracStr.toLong() * 10L
                        else -> fracStr.take(3).toLong()
                    }
                    val ts = (min * 60_000L + sec * 1_000L + fracMs + globalOffsetMs).coerceAtLeast(0L)
                    synced.add(LrcLine(timeMs = ts, text = lyricText))
                }
            } else if (!line.startsWith("[")) {
                plain.add(LrcLine(timeMs = -1L, text = line))
            }
        }

        return if (synced.isNotEmpty()) synced.sortedBy { it.timeMs } else plain
    }

    fun isSynced(lines: List<LrcLine>): Boolean = lines.any { it.timeMs >= 0L }

    fun activeLineIndex(lines: List<LrcLine>, positionMs: Long, offsetMs: Long): Int {
        if (!isSynced(lines)) return -1
        val adjusted = (positionMs - offsetMs).coerceAtLeast(0L)
        var best = -1
        for (i in lines.indices) {
            val t = lines[i].timeMs
            if (t >= 0L && t <= adjusted) best = i else if (t > adjusted) break
        }
        return best
    }
}

object LyricsStorage {
    private fun lyricsFile(context: Context, mediaId: Long): File {
        val dir = File(context.filesDir, "lyrics").apply { mkdirs() }
        return File(dir, "track_$mediaId.lrc")
    }

    suspend fun save(context: Context, mediaId: Long, rawText: String) = withContext(Dispatchers.IO) {
        val f = lyricsFile(context, mediaId)
        if (rawText.isBlank()) {
            if (f.exists()) f.delete()
        } else {
            f.writeText(rawText.trim(), Charsets.UTF_8)
        }
    }

    suspend fun load(context: Context, mediaId: Long, uriString: String): String = withContext(Dispatchers.IO) {
        val saved = lyricsFile(context, mediaId)
        if (saved.exists()) return@withContext runCatching { saved.readText(Charsets.UTF_8) }.getOrDefault("")

        // Auto-detect sidecar .lrc next to local file:// audio tracks
        if (uriString.startsWith("file://")) {
            val path = Uri.parse(uriString).path.orEmpty()
            if (path.isNotBlank()) {
                val sidecar = File(path.substringBeforeLast('.') + ".lrc")
                if (sidecar.exists() && sidecar.canRead()) {
                    return@withContext runCatching { sidecar.readText(Charsets.UTF_8) }.getOrDefault("")
                }
            }
        }
        ""
    }
}

object AudioTrimmer {
    /**
     * Losslessly trims an audio track (AAC/M4A/FLAC/etc.) between [startMs] and [endMs]
     * into a ready-to-play ringtone/clip file inside filesDir/music_clips.
     */
    suspend fun trimAudio(
        context: Context,
        sourceUri: Uri,
        baseTitle: String,
        startMs: Long,
        endMs: Long,
        onProgress: (Float) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        if (endMs <= startMs + 1000L) {
            return@withContext Result.failure(IllegalArgumentException("Select a clip at least 1 second long."))
        }

        val safeName = baseTitle.replace(Regex("[^a-zA-Z0-9._-]"), "_").take(32).ifBlank { "clip" }
        val outDir = File(context.filesDir, "music_clips").apply { mkdirs() }
        val outFile = File(outDir, "${safeName}_cut_${System.currentTimeMillis()}.m4a")

        var extractor: MediaExtractor? = null
        var muxer: MediaMuxer? = null

        try {
            extractor = MediaExtractor()
            extractor.setDataSource(context, sourceUri, null)

            var audioIdx = -1
            var audioFormat: MediaFormat? = null
            for (i in 0 until extractor.trackCount) {
                val fmt = extractor.getTrackFormat(i)
                val mime = fmt.getString(MediaFormat.KEY_MIME).orEmpty()
                if (mime.startsWith("audio/")) {
                    audioIdx = i
                    audioFormat = fmt
                    break
                }
            }
            if (audioIdx < 0 || audioFormat == null) {
                return@withContext Result.failure(IllegalStateException("No audio stream found in this file."))
            }

            val mime = audioFormat.getString(MediaFormat.KEY_MIME).orEmpty()
            val supportedForMp4 = mime.contains("mp4a") || mime.contains("aac") || mime.contains("flac") || mime.contains("alac")
            if (!supportedForMp4) {
                return@withContext Result.failure(
                    IllegalStateException("MP3/OGG direct trim isn't supported by Android MediaMuxer. Works best with M4A/AAC/FLAC.")
                )
            }

            extractor.selectTrack(audioIdx)
            muxer = MediaMuxer(outFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            val dstTrack = muxer.addTrack(audioFormat)
            muxer.start()

            val startUs = startMs.coerceAtLeast(0L) * 1000L
            val endUs = endMs * 1000L
            val clipDurUs = (endUs - startUs).coerceAtLeast(1L)

            val bufSize = if (audioFormat.containsKey(MediaFormat.KEY_MAX_INPUT_SIZE)) {
                audioFormat.getInteger(MediaFormat.KEY_MAX_INPUT_SIZE).coerceAtLeast(256 * 1024)
            } else 256 * 1024
            val buffer = ByteBuffer.allocate(bufSize.coerceAtMost(2 * 1024 * 1024))
            val info = MediaCodec.BufferInfo()

            extractor.seekTo(startUs, MediaExtractor.SEEK_TO_PREVIOUS_SYNC)
            var lastP = 0f

            while (true) {
                buffer.clear()
                val sampleSize = extractor.readSampleData(buffer, 0)
                if (sampleSize < 0) break
                val timeUs = extractor.sampleTime
                if (timeUs > endUs) break
                if (timeUs >= startUs) {
                    info.offset = 0
                    info.size = sampleSize
                    info.presentationTimeUs = (timeUs - startUs).coerceAtLeast(0L)
                    info.flags = extractor.sampleFlags
                    muxer.writeSampleData(dstTrack, buffer, info)

                    val p = ((timeUs - startUs).toFloat() / clipDurUs.toFloat()).coerceIn(0f, 1f)
                    if (p - lastP >= 0.04f) {
                        lastP = p
                        onProgress(p)
                    }
                }
                extractor.advance()
            }
            onProgress(1f)
            Result.success(outFile)
        } catch (e: Exception) {
            if (outFile.exists()) outFile.delete()
            Result.failure(e)
        } finally {
            runCatching { muxer?.stop() }
            runCatching { muxer?.release() }
            runCatching { extractor?.release() }
        }
    }
}
