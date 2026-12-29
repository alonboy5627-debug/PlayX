package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.media.MediaMuxer
import android.net.Uri
import android.provider.OpenableColumns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.util.Locale

data class SubtitleCue(
    val startMs: Long,
    val endMs: Long,
    val text: String
)

data class MediaMetadataInfo(
    val title: String,
    val durationMs: Long,
    val sizeBytes: Long,
    val width: Int,
    val height: Int,
    val mimeType: String,
    val artist: String
)

object Formatters {
    fun formatDuration(ms: Long): String {
        if (ms <= 0L) return "00:00"
        val totalSeconds = ms / 1000L
        val hours = totalSeconds / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L
        return if (hours > 0) {
            String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(Locale.US, "%02d:%02d", minutes, seconds)
        }
    }

    fun formatSize(bytes: Long): String {
        if (bytes <= 0L) return "Stream"
        val kb = 1024.0
        val mb = kb * 1024.0
        val gb = mb * 1024.0
        return when {
            bytes >= gb -> String.format(Locale.US, "%.1f GB", bytes / gb)
            bytes >= mb -> String.format(Locale.US, "%.1f MB", bytes / mb)
            bytes >= kb -> String.format(Locale.US, "%.0f KB", bytes / kb)
            else -> "$bytes B"
        }
    }

    fun formatSpeed(speed: Float): String {
        return if (speed % 1f == 0f) "${speed.toInt()}.0x" else "${speed}x"
    }
}

object MediaMetaHelper {

    fun extractMetadata(context: Context, uri: Uri, fallbackName: String? = null): MediaMetadataInfo {
        var displayName = fallbackName.orEmpty()
        var sizeBytes = 0L
        val resolver = context.contentResolver
        val mimeType = runCatching { resolver.getType(uri).orEmpty() }.getOrDefault("")

        runCatching {
            resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                        if (nameIdx >= 0 && displayName.isBlank()) {
                            displayName = cursor.getString(nameIdx).orEmpty()
                        }
                        if (sizeIdx >= 0) {
                            sizeBytes = cursor.getLong(sizeIdx)
                        }
                    }
                }
        }

        if (displayName.isBlank()) {
            displayName = uri.lastPathSegment?.substringAfterLast('/')?.substringBeforeLast('.') ?: "PlayX Media"
        }
        val cleanTitle = displayName.substringBeforeLast('.').ifBlank { displayName }

        var durationMs = 0L
        var width = 0
        var height = 0
        var artist = ""

        val retriever = MediaMetadataRetriever()
        runCatching {
            retriever.setDataSource(context, uri)
            durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
            width = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: 0
            height = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: 0
            artist = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST).orEmpty()
        }.also {
            runCatching { retriever.release() }
        }

        return MediaMetadataInfo(
            title = cleanTitle,
            durationMs = durationMs,
            sizeBytes = sizeBytes,
            width = width,
            height = height,
            mimeType = mimeType,
            artist = artist
        )
    }

    suspend fun getOrCreateThumbnail(context: Context, mediaId: Long, uriString: String): File? =
        withContext(Dispatchers.IO) {
            val cacheDir = File(context.cacheDir, "playxo_thumbs").apply { mkdirs() }
            val thumbFile = File(cacheDir, "thumb_$mediaId.jpg")
            if (thumbFile.exists() && thumbFile.length() > 0L) return@withContext thumbFile

            val uri = Uri.parse(uriString)
            if (uri.scheme == "http" || uri.scheme == "https") return@withContext null

            val retriever = MediaMetadataRetriever()
            try {
                retriever.setDataSource(context, uri)
                val frame = retriever.getFrameAtTime(1_000_000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                    ?: retriever.frameAtTime
                if (frame != null) {
                    val maxWidth = 480
                    val scaled = if (frame.width > maxWidth) {
                        val ratio = maxWidth.toFloat() / frame.width.toFloat()
                        Bitmap.createScaledBitmap(frame, maxWidth, (frame.height * ratio).toInt().coerceAtLeast(1), true)
                    } else frame
                    FileOutputStream(thumbFile).use { out ->
                        scaled.compress(Bitmap.CompressFormat.JPEG, 78, out)
                    }
                    if (scaled !== frame) frame.recycle()
                    scaled.recycle()
                    return@withContext thumbFile
                }
            } catch (_: Exception) {
                return@withContext null
            } finally {
                runCatching { retriever.release() }
            }
            null
        }

    suspend fun getOrCreateAlbumArt(context: Context, mediaId: Long, uriString: String): File? =
        withContext(Dispatchers.IO) {
            val cacheDir = File(context.cacheDir, "playxo_art").apply { mkdirs() }
            val artFile = File(cacheDir, "art_$mediaId.jpg")
            if (artFile.exists() && artFile.length() > 0L) return@withContext artFile
            val missMarker = File(cacheDir, "art_${mediaId}.none")
            if (missMarker.exists()) return@withContext null

            val uri = Uri.parse(uriString)
            if (uri.scheme == "http" || uri.scheme == "https") return@withContext null

            val retriever = MediaMetadataRetriever()
            try {
                retriever.setDataSource(context, uri)
                val bytes = retriever.embeddedPicture
                if (bytes != null && bytes.isNotEmpty()) {
                    val decoded = android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                    if (decoded != null) {
                        val maxSide = 600
                        val scaled = if (decoded.width > maxSide || decoded.height > maxSide) {
                            val ratio = minOf(maxSide.toFloat() / decoded.width, maxSide.toFloat() / decoded.height)
                            Bitmap.createScaledBitmap(
                                decoded,
                                (decoded.width * ratio).toInt().coerceAtLeast(1),
                                (decoded.height * ratio).toInt().coerceAtLeast(1),
                                true
                            )
                        } else decoded
                        FileOutputStream(artFile).use { out ->
                            scaled.compress(Bitmap.CompressFormat.JPEG, 86, out)
                        }
                        if (scaled !== decoded) decoded.recycle()
                        scaled.recycle()
                        return@withContext artFile
                    }
                }
                runCatching { missMarker.createNewFile() }
            } catch (_: Exception) {
                runCatching { missMarker.createNewFile() }
                return@withContext null
            } finally {
                runCatching { retriever.release() }
            }
            null
        }

    fun getThumbnailCacheSizeBytes(context: Context): Long {
        val thumbs = File(context.cacheDir, "playxo_thumbs")
        val art = File(context.cacheDir, "playxo_art")
        val s1 = if (thumbs.exists()) thumbs.walkTopDown().filter { it.isFile }.sumOf { it.length() } else 0L
        val s2 = if (art.exists()) art.walkTopDown().filter { it.isFile }.sumOf { it.length() } else 0L
        return s1 + s2
    }

    fun clearThumbnailCache(context: Context) {
        File(context.cacheDir, "playxo_thumbs").deleteRecursively()
        File(context.cacheDir, "playxo_art").deleteRecursively()
    }
}

object SrtSubtitleParser {
    private val timeRegex = Regex("""(\d{2}):(\d{2}):(\d{2})[,.](\d{3})\s*-->\s*(\d{2}):(\d{2}):(\d{2})[,.](\d{3})""")

    fun parse(content: String): List<SubtitleCue> {
        val cues = mutableListOf<SubtitleCue>()
        val normalized = content.replace("\r\n", "\n").replace("\r", "\n")
        val blocks = normalized.split(Regex("\n\\s*\n"))
        for (block in blocks) {
            val lines = block.trim().lines().filter { it.isNotBlank() }
            if (lines.size < 2) continue
            val timeLineIndex = lines.indexOfFirst { timeRegex.containsMatchIn(it) }
            if (timeLineIndex < 0) continue
            val match = timeRegex.find(lines[timeLineIndex]) ?: continue
            val startMs = toMillis(
                match.groupValues[1], match.groupValues[2], match.groupValues[3], match.groupValues[4]
            )
            val endMs = toMillis(
                match.groupValues[5], match.groupValues[6], match.groupValues[7], match.groupValues[8]
            )
            val textLines = lines.drop(timeLineIndex + 1)
                .joinToString("\n")
                .replace(Regex("<[^>]*>"), "")
                .trim()
            if (textLines.isNotBlank() && endMs > startMs) {
                cues.add(SubtitleCue(startMs, endMs, textLines))
            }
        }
        return cues.sortedBy { it.startMs }
    }

    private fun toMillis(h: String, m: String, s: String, ms: String): Long {
        return h.toLong() * 3_600_000L + m.toLong() * 60_000L + s.toLong() * 1_000L + ms.toLong()
    }
}

object VideoToAudioExtractor {

    /**
     * Losslessly extracts the audio track from a video URI into an M4A container inside app audio storage.
     */
    suspend fun extractAudio(
        context: Context,
        sourceUri: Uri,
        baseTitle: String,
        onProgress: (Float) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        var extractor: MediaExtractor? = null
        var muxer: MediaMuxer? = null
        val safeName = baseTitle.replace(Regex("[^a-zA-Z0-9._-]"), "_").take(40).ifBlank { "audio" }
        val outDir = File(context.filesDir, "converted_audio").apply { mkdirs() }
        val outFile = File(outDir, "${safeName}_${System.currentTimeMillis()}.m4a")

        try {
            extractor = MediaExtractor()
            extractor.setDataSource(context, sourceUri, null)

            var audioTrackIndex = -1
            var audioFormat: MediaFormat? = null
            for (i in 0 until extractor.trackCount) {
                val format = extractor.getTrackFormat(i)
                val mime = format.getString(MediaFormat.KEY_MIME).orEmpty()
                if (mime.startsWith("audio/")) {
                    audioTrackIndex = i
                    audioFormat = format
                    break
                }
            }

            if (audioTrackIndex < 0 || audioFormat == null) {
                return@withContext Result.failure(IllegalStateException("No audio track found in this video."))
            }

            val mime = audioFormat.getString(MediaFormat.KEY_MIME).orEmpty()
            val supportedForMp4 = mime.contains("mp4a") || mime.contains("aac") || mime.contains("ac3") || mime.contains("flac")
            if (!supportedForMp4) {
                return@withContext Result.failure(
                    IllegalStateException("Audio codec ($mime) cannot be remuxed directly into M4A.")
                )
            }

            val durationUs = if (audioFormat.containsKey(MediaFormat.KEY_DURATION)) {
                audioFormat.getLong(MediaFormat.KEY_DURATION).coerceAtLeast(1L)
            } else 1L

            extractor.selectTrack(audioTrackIndex)
            muxer = MediaMuxer(outFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            val muxerTrackIndex = muxer.addTrack(audioFormat)
            muxer.start()

            val bufferSize = if (audioFormat.containsKey(MediaFormat.KEY_MAX_INPUT_SIZE)) {
                audioFormat.getInteger(MediaFormat.KEY_MAX_INPUT_SIZE).coerceAtLeast(256 * 1024)
            } else 256 * 1024
            val buffer = ByteBuffer.allocate(bufferSize)
            val bufferInfo = MediaCodec.BufferInfo()

            var lastReported = 0f
            while (true) {
                buffer.clear()
                val sampleSize = extractor.readSampleData(buffer, 0)
                if (sampleSize < 0) break

                bufferInfo.offset = 0
                bufferInfo.size = sampleSize
                bufferInfo.presentationTimeUs = extractor.sampleTime.coerceAtLeast(0L)
                bufferInfo.flags = extractor.sampleFlags

                muxer.writeSampleData(muxerTrackIndex, buffer, bufferInfo)
                extractor.advance()

                val progress = (bufferInfo.presentationTimeUs.toFloat() / durationUs.toFloat()).coerceIn(0f, 1f)
                if (progress - lastReported >= 0.03f) {
                    lastReported = progress
                    onProgress(progress)
                }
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

object VideoFrameSaver {

    /**
     * Captures a video frame at [positionMs] and saves it into Pictures/PlayXo via MediaStore (API 29+)
     * or app cache directory on older Android versions.
     */
    suspend fun captureFrameToGallery(
        context: Context,
        sourceUri: Uri,
        positionMs: Long,
        baseTitle: String
    ): Result<String> = withContext(Dispatchers.IO) {
        val retriever = MediaMetadataRetriever()
        var bitmap: Bitmap? = null
        try {
            retriever.setDataSource(context, sourceUri)
            val timeUs = (positionMs.coerceAtLeast(0L)) * 1000L
            bitmap = retriever.getFrameAtTime(timeUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                ?: retriever.frameAtTime
                ?: return@withContext Result.failure(IllegalStateException("Unable to capture frame from this video."))

            val safeName = baseTitle.replace(Regex("[^a-zA-Z0-9._-]"), "_").take(28).ifBlank { "PlayX" }
            val fileName = "${safeName}_${System.currentTimeMillis()}.jpg"

            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
                val values = android.content.ContentValues().apply {
                    put(android.provider.MediaStore.Images.Media.DISPLAY_NAME, fileName)
                    put(android.provider.MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                    put(android.provider.MediaStore.Images.Media.RELATIVE_PATH, "Pictures/PlayX")
                    put(android.provider.MediaStore.Images.Media.IS_PENDING, 1)
                }
                val resolver = context.contentResolver
                val outUri = resolver.insert(android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                    ?: return@withContext Result.failure(IllegalStateException("Unable to create image entry."))
                resolver.openOutputStream(outUri)?.use { out ->
                    bitmap.compress(Bitmap.CompressFormat.JPEG, 92, out)
                } ?: return@withContext Result.failure(IllegalStateException("Unable to save screenshot."))
                values.clear()
                values.put(android.provider.MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(outUri, values, null, null)
                Result.success("Pictures/PlayX/$fileName")
            } else {
                val dir = File(context.getExternalFilesDir(android.os.Environment.DIRECTORY_PICTURES), "PlayX").apply { mkdirs() }
                val file = File(dir, fileName)
                FileOutputStream(file).use { out -> bitmap.compress(Bitmap.CompressFormat.JPEG, 92, out) }
                Result.success(file.name)
            }
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            bitmap?.recycle()
            runCatching { retriever.release() }
        }
    }
}

object VideoTrimmer {

    /**
     * Losslessly trims a local video between [startMs] and [endMs] into an MP4 file inside filesDir/trimmed_videos.
     */
    suspend fun trimVideo(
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
        val outDir = File(context.filesDir, "trimmed_videos").apply { mkdirs() }
        val outFile = File(outDir, "${safeName}_trim_${System.currentTimeMillis()}.mp4")

        var extractor: MediaExtractor? = null
        var muxer: MediaMuxer? = null

        try {
            extractor = MediaExtractor()
            extractor.setDataSource(context, sourceUri, null)

            muxer = MediaMuxer(outFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)

            val trackIndexMap = mutableMapOf<Int, Int>()
            var maxBufferSize = 512 * 1024

            for (i in 0 until extractor.trackCount) {
                val format = extractor.getTrackFormat(i)
                val mime = format.getString(MediaFormat.KEY_MIME).orEmpty()
                if (mime.startsWith("video/") || mime.startsWith("audio/")) {
                    val dstIndex = runCatching { muxer.addTrack(format) }.getOrNull() ?: continue
                    trackIndexMap[i] = dstIndex
                    extractor.selectTrack(i)
                    if (format.containsKey(MediaFormat.KEY_MAX_INPUT_SIZE)) {
                        maxBufferSize = maxOf(maxBufferSize, format.getInteger(MediaFormat.KEY_MAX_INPUT_SIZE))
                    }
                }
            }

            if (trackIndexMap.isEmpty()) {
                return@withContext Result.failure(IllegalStateException("Unsupported format for lossless trimming."))
            }

            val startUs = startMs.coerceAtLeast(0L) * 1000L
            val endUs = endMs * 1000L
            val clipDurUs = (endUs - startUs).coerceAtLeast(1L)

            val retriever = MediaMetadataRetriever()
            runCatching {
                retriever.setDataSource(context, sourceUri)
                val rot = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)?.toIntOrNull() ?: 0
                if (rot in listOf(0, 90, 180, 270)) muxer.setOrientationHint(rot)
            }.also { runCatching { retriever.release() } }

            muxer.start()
            extractor.seekTo(startUs, MediaExtractor.SEEK_TO_PREVIOUS_SYNC)

            val buffer = ByteBuffer.allocate(maxBufferSize.coerceAtMost(4 * 1024 * 1024))
            val info = MediaCodec.BufferInfo()
            var lastProgress = 0f

            while (true) {
                buffer.clear()
                val sampleSize = extractor.readSampleData(buffer, 0)
                if (sampleSize < 0) break

                val sampleTimeUs = extractor.sampleTime
                if (sampleTimeUs > endUs) break

                val srcTrack = extractor.sampleTrackIndex
                val dstTrack = trackIndexMap[srcTrack]
                if (dstTrack != null && sampleTimeUs >= startUs) {
                    info.offset = 0
                    info.size = sampleSize
                    info.presentationTimeUs = (sampleTimeUs - startUs).coerceAtLeast(0L)
                    info.flags = extractor.sampleFlags
                    muxer.writeSampleData(dstTrack, buffer, info)

                    val progress = ((sampleTimeUs - startUs).toFloat() / clipDurUs.toFloat()).coerceIn(0f, 1f)
                    if (progress - lastProgress >= 0.04f) {
                        lastProgress = progress
                        onProgress(progress)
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
