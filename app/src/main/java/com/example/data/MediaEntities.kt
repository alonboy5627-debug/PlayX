package com.example.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

object MediaType {
    const val VIDEO = "VIDEO"
    const val AUDIO = "AUDIO"
    const val STREAM = "STREAM"
}

enum class SortOption(val id: String) {
    RECENT("recent"),
    NAME("name"),
    DURATION("duration"),
    SIZE("size")
}

enum class RepeatModeOption {
    OFF,
    ALL,
    ONE
}

enum class AspectMode(val label: String) {
    FIT("Fit"),
    FILL("Fill"),
    ZOOM("Zoom"),
    RATIO_16_9("16:9")
}

enum class EqPreset(val id: String, val label: String, val levels: List<Float>, val bassBoost: Float) {
    FLAT("flat", "Flat", listOf(0f, 0f, 0f, 0f, 0f), 0f),
    CINEMA("cinema", "Cinema", listOf(0.45f, 0.15f, -0.1f, 0.25f, 0.5f), 0.55f),
    BASS("bass", "Bass+", listOf(0.85f, 0.55f, 0f, -0.1f, 0.15f), 0.85f),
    VOCAL("vocal", "Vocal", listOf(-0.25f, 0f, 0.65f, 0.5f, 0.15f), 0.15f),
    ROCK("rock", "Rock", listOf(0.55f, 0.25f, -0.2f, 0.35f, 0.6f), 0.45f),
    ELECTRONIC("electronic", "EDM", listOf(0.7f, 0.35f, -0.15f, 0.45f, 0.65f), 0.7f)
}

@Entity(
    tableName = "media_items",
    indices = [Index(value = ["uriString"], unique = true)]
)
data class MediaItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val uriString: String,
    val mediaType: String = MediaType.VIDEO,
    val folderName: String = "Imported",
    val durationMs: Long = 0L,
    val sizeBytes: Long = 0L,
    val width: Int = 0,
    val height: Int = 0,
    val mimeType: String = "",
    val artist: String = "",
    val isFavorite: Boolean = false,
    val isPrivate: Boolean = false,
    val isConverted: Boolean = false,
    val lastPositionMs: Long = 0L,
    val lastPlayedAt: Long = 0L,
    val dateAdded: Long = System.currentTimeMillis()
) {
    val isVideoLike: Boolean get() = mediaType == MediaType.VIDEO || mediaType == MediaType.STREAM
    val isAudioLike: Boolean get() = mediaType == MediaType.AUDIO

    val resolutionTag: String
        get() = when {
            mediaType == MediaType.STREAM -> "STREAM"
            height >= 2100 || width >= 3800 -> "4K"
            height >= 1000 || width >= 1900 -> "FHD"
            height >= 700 || width >= 1200 -> "HD"
            mimeType.contains("mkv", ignoreCase = true) -> "MKV"
            mimeType.contains("webm", ignoreCase = true) -> "WEBM"
            isAudioLike -> if (isConverted) "M4A" else mimeType.substringAfter("/", "AUDIO").uppercase().take(4)
            else -> mimeType.substringAfter("/", "MP4").uppercase().take(4)
        }

    val progressFraction: Float
        get() = if (durationMs > 0 && lastPositionMs > 0) {
            (lastPositionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
        } else 0f
}

@Entity(tableName = "playlists")
data class PlaylistEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val isVideo: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "playlist_items",
    primaryKeys = ["playlistId", "mediaId"]
)
data class PlaylistItemCrossRef(
    val playlistId: Long,
    val mediaId: Long,
    val addedAt: Long = System.currentTimeMillis()
)
