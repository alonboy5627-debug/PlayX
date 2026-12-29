package com.example.data

import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.util.Log
import androidx.documentfile.provider.DocumentFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

class PlayXoRepository(
    private val context: Context,
    private val dao: PlayXoDao
) {
    private val tag = "PlayXoRepository"

    val publicVideos: Flow<List<MediaItemEntity>> = dao.observePublicVideos()
    val audioTracks: Flow<List<MediaItemEntity>> = dao.observeAudioTracks()
    val privateItems: Flow<List<MediaItemEntity>> = dao.observePrivateItems()
    val streams: Flow<List<MediaItemEntity>> = dao.observeStreams()
    val recentlyPlayed: Flow<List<MediaItemEntity>> = dao.observeRecentlyPlayed()
    val allPublicMedia: Flow<List<MediaItemEntity>> = dao.observeAllPublicMedia()
    val playlists: Flow<List<PlaylistEntity>> = dao.observePlaylists()
    val playlistRefs: Flow<List<PlaylistItemCrossRef>> = dao.observeAllPlaylistRefs()

    private val videoExtensions = setOf(
        "mp4", "mkv", "webm", "avi", "mov", "3gp", "3g2", "ts", "mts", "m2ts",
        "flv", "f4v", "m4v", "mpg", "mpeg", "wmv", "asf", "vob", "rmvb", "divx", "ogv"
    )
    private val audioExtensions = setOf(
        "mp3", "m4a", "m4b", "m4r", "wav", "flac", "ogg", "oga", "aac", "opus",
        "wma", "amr", "mid", "midi", "aiff", "ape", "alac", "mp2"
    )

    data class MediaScanResult(
        val addedVideos: Int,
        val addedAudio: Int,
        val totalVideosFound: Int,
        val totalAudioFound: Int,
        val errorNote: String? = null
    )

    private fun inferIsVideo(mime: String, nameOrPath: String): Boolean {
        val m = mime.lowercase()
        val ext = nameOrPath.substringBefore('?').substringAfterLast('.', "").lowercase()
        return m.startsWith("video/") || ext in videoExtensions
    }

    private fun inferIsAudio(mime: String, nameOrPath: String): Boolean {
        val m = mime.lowercase()
        val ext = nameOrPath.substringBefore('?').substringAfterLast('.', "").lowercase()
        return m.startsWith("audio/") || ext in audioExtensions || m == "application/ogg" || m == "application/x-flac"
    }

    /**
     * Thorough multi-source device scanner:
     * 1) All MediaStore external volumes (primary + SD cards) for Video & Audio
     * 2) MediaStore.Downloads on API 29+ (catches downloaded videos/audio with generic MIME)
     * 3) MediaStore.Files catch-all without strict MEDIA_TYPE filter (catches MKV/FLV/TS/OPUS)
     * 4) Safe direct folder walk for standard public media dirs (DCIM, Movies, Download, Music, etc.)
     */
    suspend fun scanDeviceMediaStore(): MediaScanResult = withContext(Dispatchers.IO) {
        var addedVideos = 0
        var addedAudio = 0
        var seenVideos = 0
        var seenAudio = 0
        var firstError: String? = null

        val volumes = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            runCatching { MediaStore.getExternalVolumeNames(context) }
                .getOrDefault(emptySet())
                .plus(MediaStore.VOLUME_EXTERNAL)
                .toList()
        } else {
            listOf("external")
        }

        // Pass 1: Video collections across every volume
        for (vol in volumes) {
            val videoUri = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                runCatching { MediaStore.Video.Media.getContentUri(vol) }
                    .getOrDefault(MediaStore.Video.Media.EXTERNAL_CONTENT_URI)
            } else {
                MediaStore.Video.Media.EXTERNAL_CONTENT_URI
            }
            val (added, seen, err) = scanVideoCollection(videoUri)
            addedVideos += added
            seenVideos += seen
            if (firstError == null && err != null) firstError = err
        }
        // Always double-check primary EXTERNAL_CONTENT_URI
        val (extVAdded, extVSeen, extVErr) = scanVideoCollection(MediaStore.Video.Media.EXTERNAL_CONTENT_URI)
        addedVideos += extVAdded
        seenVideos = maxOf(seenVideos, extVSeen)
        if (firstError == null && extVErr != null) firstError = extVErr

        // Pass 2: Audio collections across every volume (NO IS_MUSIC filter!)
        for (vol in volumes) {
            val audioUri = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                runCatching { MediaStore.Audio.Media.getContentUri(vol) }
                    .getOrDefault(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI)
            } else {
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
            }
            val (added, seen, err) = scanAudioCollection(audioUri)
            addedAudio += added
            seenAudio += seen
            if (firstError == null && err != null) firstError = err
        }
        val (extAAdded, extASeen, extAErr) = scanAudioCollection(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI)
        addedAudio += extAAdded
        seenAudio = maxOf(seenAudio, extASeen)
        if (firstError == null && extAErr != null) firstError = extAErr

        // Pass 3: MediaStore.Downloads (API 29+)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val (dlV, dlA) = scanDownloadsCollection()
            addedVideos += dlV
            addedAudio += dlA
            seenVideos += dlV
            seenAudio += dlA
        }

        // Pass 4: MediaStore.Files catch-all (checks MIME + file extension, not only MEDIA_TYPE)
        val (extraV, extraA, fSeenV, fSeenA) = scanFilesFallback()
        addedVideos += extraV
        addedAudio += extraA
        seenVideos = maxOf(seenVideos, fSeenV)
        seenAudio = maxOf(seenAudio, fSeenA)

        // Pass 5: Direct standard folders fallback (triggers MediaScanner + adds directly readable files)
        val (dirV, dirA) = scanStandardDirectoriesFallback()
        addedVideos += dirV
        addedAudio += dirA
        seenVideos += dirV
        seenAudio += dirA

        // Clean up deleted local file:// entries and deduplicate any overlapping MediaStore/file:// rows
        cleanupMissingAndDuplicates()

        MediaScanResult(
            addedVideos = addedVideos,
            addedAudio = addedAudio,
            totalVideosFound = seenVideos,
            totalAudioFound = seenAudio,
            errorNote = if (addedVideos == 0 && addedAudio == 0 && seenVideos == 0 && seenAudio == 0) firstError else null
        )
    }

    suspend fun cleanupMissingAndDuplicates(): Int = withContext(Dispatchers.IO) {
        val all = dao.getAllMediaSnapshot()
        val toDelete = mutableListOf<Long>()

        // 1. Remove dead file:// entries (never delete private vault or streams)
        val alive = mutableListOf<MediaItemEntity>()
        for (item in all) {
            if (!item.isPrivate && item.uriString.startsWith("file://")) {
                val path = Uri.parse(item.uriString).path.orEmpty()
                if (path.isNotBlank() && !File(path).exists()) {
                    toDelete.add(item.id)
                    continue
                }
            }
            alive.add(item)
        }

        // 2. Deduplicate public non-stream entries sharing exact (mediaType, lowerTitle, sizeBytes > 0)
        val groups = alive
            .filter { !it.isPrivate && it.mediaType != MediaType.STREAM && it.sizeBytes > 0L }
            .groupBy { Triple(it.mediaType, it.title.trim().lowercase(), it.sizeBytes) }

        for ((_, items) in groups) {
            if (items.size <= 1) continue
            // Keep the best row: favor content:// URI, favorite status, highest playCount, and newest progress
            val sorted = items.sortedWith(
                compareByDescending<MediaItemEntity> { it.isFavorite }
                    .thenByDescending { it.playCount }
                    .thenByDescending { it.lastPlayedAt }
                    .thenByDescending { it.uriString.startsWith("content://") }
                    .thenByDescending { it.durationMs }
            )
            sorted.drop(1).forEach { toDelete.add(it.id) }
        }

        if (toDelete.isNotEmpty()) {
            dao.deleteMediaByIds(toDelete.distinct())
        }
        toDelete.distinct().size
    }

    private suspend fun scanVideoCollection(collection: Uri): Triple<Int, Int, String?> {
        var added = 0
        var seen = 0
        val fullProjection = arrayOf(
            MediaStore.Video.Media._ID,
            MediaStore.Video.Media.TITLE,
            MediaStore.Video.Media.DISPLAY_NAME,
            MediaStore.Video.Media.DURATION,
            MediaStore.Video.Media.SIZE,
            MediaStore.Video.Media.WIDTH,
            MediaStore.Video.Media.HEIGHT,
            MediaStore.Video.Media.MIME_TYPE,
            MediaStore.Video.Media.BUCKET_DISPLAY_NAME,
            MediaStore.Video.Media.DATE_ADDED
        )
        val minimalProjection = arrayOf(
            MediaStore.Video.Media._ID,
            MediaStore.Video.Media.DISPLAY_NAME,
            MediaStore.Video.Media.MIME_TYPE,
            MediaStore.Video.Media.SIZE
        )

        val cursor = try {
            context.contentResolver.query(collection, fullProjection, null, null, "${MediaStore.Video.Media.DATE_ADDED} DESC")
        } catch (e: Exception) {
            Log.w(tag, "Video full projection failed for $collection: ${e.message}, retrying minimal")
            try {
                context.contentResolver.query(collection, minimalProjection, null, null, null)
            } catch (e2: Exception) {
                Log.w(tag, "Video minimal projection failed for $collection: ${e2.message}")
                return Triple(0, 0, e2.localizedMessage ?: e.localizedMessage)
            }
        }

        cursor?.use { c ->
            val idCol = c.getColumnIndex(MediaStore.Video.Media._ID)
            val titleCol = c.getColumnIndex(MediaStore.Video.Media.TITLE)
            val nameCol = c.getColumnIndex(MediaStore.Video.Media.DISPLAY_NAME)
            val durCol = c.getColumnIndex(MediaStore.Video.Media.DURATION)
            val sizeCol = c.getColumnIndex(MediaStore.Video.Media.SIZE)
            val widthCol = c.getColumnIndex(MediaStore.Video.Media.WIDTH)
            val heightCol = c.getColumnIndex(MediaStore.Video.Media.HEIGHT)
            val mimeCol = c.getColumnIndex(MediaStore.Video.Media.MIME_TYPE)
            val bucketCol = c.getColumnIndex(MediaStore.Video.Media.BUCKET_DISPLAY_NAME)
            val dateCol = c.getColumnIndex(MediaStore.Video.Media.DATE_ADDED)

            var count = 0
            while (c.moveToNext() && count < 600 && idCol >= 0) {
                count++
                seen++
                val id = c.getLong(idCol)
                val contentUri = ContentUris.withAppendedId(collection, id)
                val uriStr = contentUri.toString()
                if (dao.getMediaByUri(uriStr) != null) continue

                val rawTitle = if (titleCol >= 0) c.getString(titleCol).orEmpty() else ""
                val rawName = if (nameCol >= 0) c.getString(nameCol).orEmpty() else ""
                val title = rawTitle.ifBlank { rawName.substringBeforeLast('.') }.ifBlank { "Video $id" }
                val dur = if (durCol >= 0) c.getLong(durCol) else 0L
                val size = if (sizeCol >= 0) c.getLong(sizeCol) else 0L
                val w = if (widthCol >= 0) c.getInt(widthCol) else 0
                val h = if (heightCol >= 0) c.getInt(heightCol) else 0
                val mime = if (mimeCol >= 0) c.getString(mimeCol).orEmpty().ifBlank { "video/mp4" } else "video/mp4"
                val bucket = if (bucketCol >= 0) c.getString(bucketCol).orEmpty().ifBlank { "Phone Videos" } else "Phone Videos"
                val dateAdded = if (dateCol >= 0) c.getLong(dateCol) * 1000L else System.currentTimeMillis()

                val entity = MediaItemEntity(
                    title = title,
                    uriString = uriStr,
                    mediaType = MediaType.VIDEO,
                    folderName = bucket,
                    durationMs = dur,
                    sizeBytes = size,
                    width = w,
                    height = h,
                    mimeType = mime,
                    dateAdded = if (dateAdded > 0L) dateAdded else System.currentTimeMillis()
                )
                if (dao.insertMedia(entity) > 0L) added++
            }
        }
        return Triple(added, seen, null)
    }

    private suspend fun scanAudioCollection(collection: Uri): Triple<Int, Int, String?> {
        var added = 0
        var seen = 0
        val bucketColName = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Audio.Media.BUCKET_DISPLAY_NAME
        } else {
            @Suppress("DEPRECATION")
            MediaStore.Audio.Media.DATA
        }
        val fullProjection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.DISPLAY_NAME,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.SIZE,
            MediaStore.Audio.Media.MIME_TYPE,
            MediaStore.Audio.Media.ALBUM,
            bucketColName,
            MediaStore.Audio.Media.DATE_ADDED
        )
        val minimalProjection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.DISPLAY_NAME,
            MediaStore.Audio.Media.MIME_TYPE,
            MediaStore.Audio.Media.SIZE
        )

        val cursor = try {
            context.contentResolver.query(collection, fullProjection, null, null, "${MediaStore.Audio.Media.DATE_ADDED} DESC")
        } catch (e: Exception) {
            Log.w(tag, "Audio full projection failed for $collection: ${e.message}, retrying minimal")
            try {
                context.contentResolver.query(collection, minimalProjection, null, null, null)
            } catch (e2: Exception) {
                Log.w(tag, "Audio minimal projection failed for $collection: ${e2.message}")
                return Triple(0, 0, e2.localizedMessage ?: e.localizedMessage)
            }
        }

        cursor?.use { c ->
            val idCol = c.getColumnIndex(MediaStore.Audio.Media._ID)
            val titleCol = c.getColumnIndex(MediaStore.Audio.Media.TITLE)
            val nameCol = c.getColumnIndex(MediaStore.Audio.Media.DISPLAY_NAME)
            val artistCol = c.getColumnIndex(MediaStore.Audio.Media.ARTIST)
            val durCol = c.getColumnIndex(MediaStore.Audio.Media.DURATION)
            val sizeCol = c.getColumnIndex(MediaStore.Audio.Media.SIZE)
            val mimeCol = c.getColumnIndex(MediaStore.Audio.Media.MIME_TYPE)
            val albumCol = c.getColumnIndex(MediaStore.Audio.Media.ALBUM)
            val bucketCol = c.getColumnIndex(bucketColName)
            val dateCol = c.getColumnIndex(MediaStore.Audio.Media.DATE_ADDED)

            var count = 0
            while (c.moveToNext() && count < 800 && idCol >= 0) {
                count++
                val dur = if (durCol >= 0) c.getLong(durCol) else 0L
                if (dur in 1L..999L) continue // skip tiny <1s system clicks only
                seen++

                val id = c.getLong(idCol)
                val contentUri = ContentUris.withAppendedId(collection, id)
                val uriStr = contentUri.toString()
                if (dao.getMediaByUri(uriStr) != null) continue

                val rawTitle = if (titleCol >= 0) c.getString(titleCol).orEmpty() else ""
                val rawName = if (nameCol >= 0) c.getString(nameCol).orEmpty() else ""
                val title = rawTitle.ifBlank { rawName.substringBeforeLast('.') }.ifBlank { "Track $id" }
                val artist = if (artistCol >= 0) c.getString(artistCol).orEmpty().takeUnless { it == "<unknown>" }.orEmpty() else ""
                val size = if (sizeCol >= 0) c.getLong(sizeCol) else 0L
                val mime = if (mimeCol >= 0) c.getString(mimeCol).orEmpty().ifBlank { "audio/mpeg" } else "audio/mpeg"
                val album = if (albumCol >= 0) c.getString(albumCol).orEmpty().takeUnless { it == "<unknown>" }.orEmpty() else ""
                val rawBucket = if (bucketCol >= 0) c.getString(bucketCol).orEmpty() else ""
                val folder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    rawBucket.ifBlank { album.ifBlank { "Music" } }
                } else {
                    File(rawBucket).parentFile?.name?.ifBlank { "Music" } ?: album.ifBlank { "Music" }
                }
                val dateAdded = if (dateCol >= 0) c.getLong(dateCol) * 1000L else System.currentTimeMillis()

                val entity = MediaItemEntity(
                    title = title,
                    uriString = uriStr,
                    mediaType = MediaType.AUDIO,
                    folderName = folder,
                    durationMs = dur,
                    sizeBytes = size,
                    mimeType = mime,
                    artist = artist.ifBlank { "Local Audio" },
                    album = album.ifBlank { "Singles" },
                    dateAdded = if (dateAdded > 0L) dateAdded else System.currentTimeMillis()
                )
                if (dao.insertMedia(entity) > 0L) added++
            }
        }
        return Triple(added, seen, null)
    }

    private suspend fun scanDownloadsCollection(): Pair<Int, Int> {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return Pair(0, 0)
        var addedV = 0
        var addedA = 0
        val dlUri = MediaStore.Downloads.EXTERNAL_CONTENT_URI
        val projection = arrayOf(
            MediaStore.Downloads._ID,
            MediaStore.Downloads.DISPLAY_NAME,
            MediaStore.Downloads.MIME_TYPE,
            MediaStore.Downloads.SIZE,
            MediaStore.Downloads.DATE_ADDED
        )
        runCatching {
            context.contentResolver.query(dlUri, projection, null, null, "${MediaStore.Downloads.DATE_ADDED} DESC")
                ?.use { c ->
                    val idCol = c.getColumnIndex(MediaStore.Downloads._ID)
                    val nameCol = c.getColumnIndex(MediaStore.Downloads.DISPLAY_NAME)
                    val mimeCol = c.getColumnIndex(MediaStore.Downloads.MIME_TYPE)
                    val sizeCol = c.getColumnIndex(MediaStore.Downloads.SIZE)
                    val dateCol = c.getColumnIndex(MediaStore.Downloads.DATE_ADDED)
                    var count = 0
                    while (c.moveToNext() && count < 300 && idCol >= 0) {
                        count++
                        val rawName = if (nameCol >= 0) c.getString(nameCol).orEmpty() else ""
                        val mime = if (mimeCol >= 0) c.getString(mimeCol).orEmpty() else ""
                        val isVideo = inferIsVideo(mime, rawName)
                        val isAudio = inferIsAudio(mime, rawName)
                        if (!isVideo && !isAudio) continue

                        val id = c.getLong(idCol)
                        val contentUri = ContentUris.withAppendedId(dlUri, id)
                        val uriStr = contentUri.toString()
                        if (dao.getMediaByUri(uriStr) != null) continue

                        val size = if (sizeCol >= 0) c.getLong(sizeCol) else 0L
                        val dateAdded = if (dateCol >= 0) c.getLong(dateCol) * 1000L else System.currentTimeMillis()
                        val title = rawName.substringBeforeLast('.').ifBlank { if (isVideo) "Download Video" else "Download Audio" }
                        val entity = MediaItemEntity(
                            title = title,
                            uriString = uriStr,
                            mediaType = if (isVideo) MediaType.VIDEO else MediaType.AUDIO,
                            folderName = "Downloads",
                            sizeBytes = size,
                            mimeType = mime.ifBlank { if (isVideo) "video/*" else "audio/*" },
                            artist = if (isVideo) "" else "Downloads",
                            dateAdded = if (dateAdded > 0L) dateAdded else System.currentTimeMillis()
                        )
                        if (dao.insertMedia(entity) > 0L) {
                            if (isVideo) addedV++ else addedA++
                        }
                    }
                }
        }.onFailure {
            Log.w(tag, "Downloads scan error: ${it.message}")
        }
        return Pair(addedV, addedA)
    }

    private data class FilesScanTuple(val addedV: Int, val addedA: Int, val seenV: Int, val seenA: Int)

    private suspend fun scanFilesFallback(): FilesScanTuple {
        var addedV = 0
        var addedA = 0
        var seenV = 0
        var seenA = 0
        val filesUri = MediaStore.Files.getContentUri("external")
        val projection = arrayOf(
            MediaStore.Files.FileColumns._ID,
            MediaStore.Files.FileColumns.DISPLAY_NAME,
            MediaStore.Files.FileColumns.MIME_TYPE,
            MediaStore.Files.FileColumns.SIZE,
            MediaStore.Files.FileColumns.DATE_ADDED,
            MediaStore.Files.FileColumns.MEDIA_TYPE
        )
        runCatching {
            context.contentResolver.query(filesUri, projection, null, null, "${MediaStore.Files.FileColumns.DATE_ADDED} DESC")
                ?.use { cursor ->
                    val idCol = cursor.getColumnIndex(MediaStore.Files.FileColumns._ID)
                    val nameCol = cursor.getColumnIndex(MediaStore.Files.FileColumns.DISPLAY_NAME)
                    val mimeCol = cursor.getColumnIndex(MediaStore.Files.FileColumns.MIME_TYPE)
                    val sizeCol = cursor.getColumnIndex(MediaStore.Files.FileColumns.SIZE)
                    val dateCol = cursor.getColumnIndex(MediaStore.Files.FileColumns.DATE_ADDED)
                    val typeCol = cursor.getColumnIndex(MediaStore.Files.FileColumns.MEDIA_TYPE)

                    var count = 0
                    while (cursor.moveToNext() && count < 1000 && idCol >= 0) {
                        count++
                        val rawName = if (nameCol >= 0) cursor.getString(nameCol).orEmpty() else ""
                        val mime = if (mimeCol >= 0) cursor.getString(mimeCol).orEmpty() else ""
                        val mType = if (typeCol >= 0) cursor.getInt(typeCol) else 0

                        val isVideo = mType == MediaStore.Files.FileColumns.MEDIA_TYPE_VIDEO || inferIsVideo(mime, rawName)
                        val isAudio = !isVideo && (mType == MediaStore.Files.FileColumns.MEDIA_TYPE_AUDIO || inferIsAudio(mime, rawName))
                        if (!isVideo && !isAudio) continue

                        if (isVideo) seenV++ else seenA++

                        val id = cursor.getLong(idCol)
                        val targetCollection = if (isVideo && mType == MediaStore.Files.FileColumns.MEDIA_TYPE_VIDEO) {
                            MediaStore.Video.Media.EXTERNAL_CONTENT_URI
                        } else if (isAudio && mType == MediaStore.Files.FileColumns.MEDIA_TYPE_AUDIO) {
                            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
                        } else {
                            filesUri
                        }
                        val contentUri = ContentUris.withAppendedId(targetCollection, id)
                        val uriStr = contentUri.toString()
                        if (dao.getMediaByUri(uriStr) != null) continue

                        val size = if (sizeCol >= 0) cursor.getLong(sizeCol) else 0L
                        val dateAdded = if (dateCol >= 0) cursor.getLong(dateCol) * 1000L else System.currentTimeMillis()
                        val title = rawName.substringBeforeLast('.').ifBlank { if (isVideo) "Video $id" else "Audio $id" }

                        val entity = MediaItemEntity(
                            title = title,
                            uriString = uriStr,
                            mediaType = if (isVideo) MediaType.VIDEO else MediaType.AUDIO,
                            folderName = if (isVideo) "Device Storage" else "Music",
                            sizeBytes = size,
                            mimeType = mime.ifBlank { if (isVideo) "video/*" else "audio/*" },
                            artist = if (isVideo) "" else "Local Audio",
                            dateAdded = if (dateAdded > 0L) dateAdded else System.currentTimeMillis()
                        )
                        if (dao.insertMedia(entity) > 0L) {
                            if (isVideo) addedV++ else addedA++
                        }
                    }
                }
        }.onFailure { e ->
            Log.w(tag, "Files fallback scan error: ${e.message}")
        }
        return FilesScanTuple(addedV, addedA, seenV, seenA)
    }

    private suspend fun scanStandardDirectoriesFallback(): Pair<Int, Int> {
        var addedV = 0
        var addedA = 0
        val dirs = listOfNotNull(
            runCatching { android.os.Environment.getExternalStoragePublicDirectory(android.os.Environment.DIRECTORY_MOVIES) }.getOrNull(),
            runCatching { android.os.Environment.getExternalStoragePublicDirectory(android.os.Environment.DIRECTORY_DCIM) }.getOrNull(),
            runCatching { android.os.Environment.getExternalStoragePublicDirectory(android.os.Environment.DIRECTORY_DOWNLOADS) }.getOrNull(),
            runCatching { android.os.Environment.getExternalStoragePublicDirectory(android.os.Environment.DIRECTORY_MUSIC) }.getOrNull(),
            runCatching { android.os.Environment.getExternalStoragePublicDirectory(android.os.Environment.DIRECTORY_PODCASTS) }.getOrNull(),
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                runCatching { android.os.Environment.getExternalStoragePublicDirectory(android.os.Environment.DIRECTORY_RECORDINGS) }.getOrNull()
            } else null
        )

        val toScanWithMediaScanner = mutableListOf<String>()

        for (root in dirs) {
            if (!root.exists() || !root.canRead()) continue
            val children = runCatching {
                root.walkTopDown().maxDepth(3).filter { it.isFile }.take(150).toList()
            }.getOrDefault(emptyList())

            for (file in children) {
                val isVideo = inferIsVideo("", file.name)
                val isAudio = !isVideo && inferIsAudio("", file.name)
                if (!isVideo && !isAudio) continue
                toScanWithMediaScanner.add(file.absolutePath)

                val uriStr = Uri.fromFile(file).toString()
                if (dao.getMediaByUri(uriStr) != null) continue
                val entity = MediaItemEntity(
                    title = file.nameWithoutExtension.ifBlank { file.name },
                    uriString = uriStr,
                    mediaType = if (isVideo) MediaType.VIDEO else MediaType.AUDIO,
                    folderName = file.parentFile?.name ?: root.name,
                    sizeBytes = file.length(),
                    mimeType = if (isVideo) "video/*" else "audio/*",
                    artist = if (isVideo) "" else "Local Audio",
                    dateAdded = file.lastModified().takeIf { it > 0L } ?: System.currentTimeMillis()
                )
                if (dao.insertMedia(entity) > 0L) {
                    if (isVideo) addedV++ else addedA++
                }
            }
        }

        if (toScanWithMediaScanner.isNotEmpty()) {
            runCatching {
                android.media.MediaScannerConnection.scanFile(
                    context,
                    toScanWithMediaScanner.take(80).toTypedArray(),
                    null,
                    null
                )
            }
        }
        return Pair(addedV, addedA)
    }

    suspend fun importMediaUris(
        uris: List<Uri>,
        isAudioDefault: Boolean = false,
        filterByMediaExt: Boolean = false,
        folderOverride: String? = null
    ): Pair<Int, Int> = withContext(Dispatchers.IO) {
        var addedV = 0
        var addedA = 0
        for (uri in uris) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            val uriStr = uri.toString()
            if (dao.getMediaByUri(uriStr) != null) continue

            val meta = MediaMetaHelper.extractMetadata(context, uri)
            val nameHint = meta.title.ifBlank { uri.lastPathSegment.orEmpty() }
            val mimeGuess = meta.mimeType
            val looksVideo = inferIsVideo(mimeGuess, uriStr) || inferIsVideo(mimeGuess, nameHint)
            val looksAudio = inferIsAudio(mimeGuess, uriStr) || inferIsAudio(mimeGuess, nameHint)

            if (filterByMediaExt && !looksVideo && !looksAudio) {
                val genericPlayable = mimeGuess.contains("video", true) ||
                    mimeGuess.contains("audio", true) ||
                    meta.durationMs > 0L
                if (!genericPlayable) continue
            }

            val isAudio = when {
                looksAudio && !looksVideo -> true
                looksVideo -> false
                else -> isAudioDefault
            }

            val entity = MediaItemEntity(
                title = meta.title,
                uriString = uriStr,
                mediaType = if (isAudio) MediaType.AUDIO else MediaType.VIDEO,
                folderName = folderOverride ?: if (isAudio) "Music Library" else "Imported Videos",
                durationMs = meta.durationMs,
                sizeBytes = meta.sizeBytes,
                width = meta.width,
                height = meta.height,
                mimeType = meta.mimeType.ifBlank { if (isAudio) "audio/*" else "video/*" },
                artist = meta.artist.ifBlank { if (isAudio) "Local Audio" else "" }
            )
            if (dao.insertMedia(entity) > 0L) {
                if (isAudio) addedA++ else addedV++
            }
        }
        Pair(addedV, addedA)
    }

    suspend fun importFolderTree(treeUri: Uri): Int = withContext(Dispatchers.IO) {
        runCatching {
            context.contentResolver.takePersistableUriPermission(
                treeUri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        }
        val root = DocumentFile.fromTreeUri(context, treeUri) ?: return@withContext 0
        val rootFolderName = root.name ?: "Device Folder"
        val collected = mutableListOf<Triple<Uri, String, String>>() // uri, folder, mime
        scanDocumentTree(root, rootFolderName, collected, maxDepth = 4, currentDepth = 0)

        var added = 0
        for ((uri, folderName, mime) in collected) {
            val uriStr = uri.toString()
            if (dao.getMediaByUri(uriStr) != null) continue
            val meta = MediaMetaHelper.extractMetadata(context, uri)
            val isAudio = inferIsAudio(mime, uri.toString()) && !inferIsVideo(mime, uri.toString())
            val entity = MediaItemEntity(
                title = meta.title,
                uriString = uriStr,
                mediaType = if (isAudio) MediaType.AUDIO else MediaType.VIDEO,
                folderName = folderName,
                durationMs = meta.durationMs,
                sizeBytes = meta.sizeBytes,
                width = meta.width,
                height = meta.height,
                mimeType = meta.mimeType.ifBlank { mime },
                artist = meta.artist.ifBlank { if (isAudio) folderName else "" }
            )
            if (dao.insertMedia(entity) > 0L) added++
        }
        added
    }

    private fun scanDocumentTree(
        dir: DocumentFile,
        folderName: String,
        out: MutableList<Triple<Uri, String, String>>,
        maxDepth: Int,
        currentDepth: Int
    ) {
        if (currentDepth > maxDepth || out.size >= 250) return
        val children = runCatching { dir.listFiles() }.getOrDefault(emptyArray())
        for (doc in children) {
            if (doc.isDirectory) {
                scanDocumentTree(doc, doc.name ?: folderName, out, maxDepth, currentDepth + 1)
            } else {
                val mime = doc.type.orEmpty().lowercase()
                val name = doc.name.orEmpty().lowercase()
                val isVideo = inferIsVideo(mime, name)
                val isAudio = inferIsAudio(mime, name)
                if (isVideo || isAudio) {
                    val inferredMime = if (mime.isNotBlank()) mime else if (isAudio) "audio/*" else "video/*"
                    out.add(Triple(doc.uri, folderName, inferredMime))
                }
            }
        }
    }

    suspend fun addOrGetStream(url: String, customTitle: String): MediaItemEntity = withContext(Dispatchers.IO) {
        val cleanUrl = url.trim()
        val existing = dao.getMediaByUri(cleanUrl)
        if (existing != null) return@withContext existing
        val fallbackTitle = cleanUrl.substringAfterLast('/').substringBefore('?').ifBlank { "Live Stream" }
        val entity = MediaItemEntity(
            title = customTitle.trim().ifBlank { fallbackTitle },
            uriString = cleanUrl,
            mediaType = MediaType.STREAM,
            folderName = "Network Streams",
            mimeType = when {
                cleanUrl.contains(".m3u8", true) -> "application/x-mpegURL"
                cleanUrl.contains(".mpd", true) -> "application/dash+xml"
                else -> "video/mp4"
            }
        )
        val id = dao.insertMedia(entity)
        dao.getMediaById(id) ?: entity.copy(id = id)
    }

    suspend fun moveToPrivateVault(item: MediaItemEntity): Result<MediaItemEntity> = withContext(Dispatchers.IO) {
        runCatching {
            val vaultDir = File(context.filesDir, "vault").apply { mkdirs() }
            val safeName = item.title.replace(Regex("[^a-zA-Z0-9._-]"), "_").take(36).ifBlank { "private_media" }
            val ext = if (item.isAudioLike) "m4a" else "mp4"
            val destFile = File(vaultDir, "${safeName}_${System.currentTimeMillis()}.$ext")
            val sourceUri = Uri.parse(item.uriString)
            context.contentResolver.openInputStream(sourceUri)?.use { input ->
                FileOutputStream(destFile).use { output ->
                    input.copyTo(output)
                }
            } ?: throw IllegalStateException("Cannot open source media file.")

            val updated = item.copy(
                uriString = Uri.fromFile(destFile).toString(),
                folderName = "Private Vault",
                isPrivate = true,
                sizeBytes = destFile.length()
            )
            dao.updateMedia(updated)
            updated
        }
    }

    suspend fun importUriDirectlyToVault(uri: Uri): Result<MediaItemEntity> = withContext(Dispatchers.IO) {
        runCatching {
            val meta = MediaMetaHelper.extractMetadata(context, uri)
            val vaultDir = File(context.filesDir, "vault").apply { mkdirs() }
            val safeName = meta.title.replace(Regex("[^a-zA-Z0-9._-]"), "_").take(36).ifBlank { "vault_video" }
            val destFile = File(vaultDir, "${safeName}_${System.currentTimeMillis()}.mp4")
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(destFile).use { output ->
                    input.copyTo(output)
                }
            } ?: throw IllegalStateException("Unable to read selected video.")

            val entity = MediaItemEntity(
                title = meta.title,
                uriString = Uri.fromFile(destFile).toString(),
                mediaType = if (meta.mimeType.startsWith("audio/")) MediaType.AUDIO else MediaType.VIDEO,
                folderName = "Private Vault",
                durationMs = meta.durationMs,
                sizeBytes = destFile.length(),
                width = meta.width,
                height = meta.height,
                mimeType = meta.mimeType,
                isPrivate = true
            )
            val id = dao.insertMedia(entity)
            entity.copy(id = id)
        }
    }

    suspend fun restoreFromVault(item: MediaItemEntity) = withContext(Dispatchers.IO) {
        dao.updateMedia(item.copy(isPrivate = false, folderName = "Restored"))
    }

    suspend fun convertVideoToAudio(
        item: MediaItemEntity,
        onProgress: (Float) -> Unit
    ): Result<MediaItemEntity> = withContext(Dispatchers.IO) {
        val result = VideoToAudioExtractor.extractAudio(
            context = context,
            sourceUri = Uri.parse(item.uriString),
            baseTitle = item.title,
            onProgress = onProgress
        )
        result.mapCatching { outFile ->
            val outUri = Uri.fromFile(outFile)
            val meta = MediaMetaHelper.extractMetadata(context, outUri, "${item.title}.m4a")
            val entity = MediaItemEntity(
                title = item.title,
                uriString = outUri.toString(),
                mediaType = MediaType.AUDIO,
                folderName = "Converted Audio",
                durationMs = if (meta.durationMs > 0L) meta.durationMs else item.durationMs,
                sizeBytes = outFile.length(),
                mimeType = "audio/mp4",
                artist = "PlayX Converter",
                isConverted = true
            )
            val id = dao.insertMedia(entity)
            entity.copy(id = id)
        }
    }

    suspend fun deleteMedia(item: MediaItemEntity) = withContext(Dispatchers.IO) {
        if (item.uriString.startsWith("file://")) {
            runCatching { File(Uri.parse(item.uriString).path.orEmpty()).delete() }
        }
        dao.deleteMediaById(item.id)
    }

    suspend fun toggleFavorite(item: MediaItemEntity) {
        dao.setFavorite(item.id, !item.isFavorite)
    }

    suspend fun updateProgress(id: Long, positionMs: Long) {
        dao.updatePlaybackProgress(id, positionMs.coerceAtLeast(0L), System.currentTimeMillis())
    }

    suspend fun clearHistory() {
        dao.clearAllHistory()
    }

    suspend fun createPlaylist(name: String, isVideo: Boolean): Long {
        return dao.insertPlaylist(PlaylistEntity(name = name.trim(), isVideo = isVideo))
    }

    suspend fun deletePlaylist(playlistId: Long) {
        dao.clearPlaylistItems(playlistId)
        dao.deletePlaylist(playlistId)
    }

    suspend fun addToPlaylist(playlistId: Long, mediaId: Long) {
        dao.addItemToPlaylist(PlaylistItemCrossRef(playlistId = playlistId, mediaId = mediaId))
    }

    suspend fun removeFromPlaylist(playlistId: Long, mediaId: Long) {
        dao.removeItemFromPlaylist(playlistId, mediaId)
    }

    suspend fun renameMedia(item: MediaItemEntity, newTitle: String): MediaItemEntity = withContext(Dispatchers.IO) {
        val clean = newTitle.trim().ifBlank { item.title }
        val updated = item.copy(title = clean)
        dao.updateMedia(updated)
        updated
    }

    suspend fun trimVideo(
        item: MediaItemEntity,
        startMs: Long,
        endMs: Long,
        onProgress: (Float) -> Unit
    ): Result<MediaItemEntity> = withContext(Dispatchers.IO) {
        val result = VideoTrimmer.trimVideo(
            context = context,
            sourceUri = Uri.parse(item.uriString),
            baseTitle = item.title,
            startMs = startMs,
            endMs = endMs,
            onProgress = onProgress
        )
        result.mapCatching { outFile ->
            val outUri = Uri.fromFile(outFile)
            val meta = MediaMetaHelper.extractMetadata(context, outUri, "${item.title}_clip.mp4")
            val entity = MediaItemEntity(
                title = "${item.title} (Trimmed)",
                uriString = outUri.toString(),
                mediaType = MediaType.VIDEO,
                folderName = "Trimmed Clips",
                durationMs = if (meta.durationMs > 0L) meta.durationMs else (endMs - startMs),
                sizeBytes = outFile.length(),
                width = if (meta.width > 0) meta.width else item.width,
                height = if (meta.height > 0) meta.height else item.height,
                mimeType = "video/mp4"
            )
            val id = dao.insertMedia(entity)
            entity.copy(id = id)
        }
    }

    suspend fun captureScreenshot(item: MediaItemEntity, positionMs: Long): Result<String> {
        return VideoFrameSaver.captureFrameToGallery(
            context = context,
            sourceUri = Uri.parse(item.uriString),
            positionMs = positionMs,
            baseTitle = item.title
        )
    }

    suspend fun readSubtitleText(uri: Uri): List<SubtitleCue> = withContext(Dispatchers.IO) {
        val text = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }.orEmpty()
        SrtSubtitleParser.parse(text)
    }

    suspend fun incrementPlayCount(id: Long) {
        dao.incrementPlayCount(id, System.currentTimeMillis())
    }

    suspend fun loadLyricsForItem(item: MediaItemEntity): String {
        return LyricsStorage.load(context, item.id, item.uriString)
    }

    suspend fun saveLyricsForItem(mediaId: Long, rawText: String) {
        LyricsStorage.save(context, mediaId, rawText)
    }

    suspend fun readLyricsFile(uri: Uri): String = withContext(Dispatchers.IO) {
        context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }.orEmpty()
    }

    suspend fun trimAudioTrack(
        item: MediaItemEntity,
        startMs: Long,
        endMs: Long,
        onProgress: (Float) -> Unit
    ): Result<MediaItemEntity> = withContext(Dispatchers.IO) {
        val result = AudioTrimmer.trimAudio(
            context = context,
            sourceUri = Uri.parse(item.uriString),
            baseTitle = item.title,
            startMs = startMs,
            endMs = endMs,
            onProgress = onProgress
        )
        result.mapCatching { outFile ->
            val outUri = Uri.fromFile(outFile)
            val meta = MediaMetaHelper.extractMetadata(context, outUri, "${item.title}_clip.m4a")
            val entity = MediaItemEntity(
                title = "${item.title} (Clip)",
                uriString = outUri.toString(),
                mediaType = MediaType.AUDIO,
                folderName = "Music Clips",
                durationMs = if (meta.durationMs > 0L) meta.durationMs else (endMs - startMs),
                sizeBytes = outFile.length(),
                mimeType = "audio/mp4",
                artist = item.artist.ifBlank { "PlayX Cutter" },
                album = item.album.ifBlank { "Ringtones & Clips" },
                isConverted = true
            )
            val id = dao.insertMedia(entity)
            entity.copy(id = id)
        }
    }
}
