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

enum class MusicSortOption(val id: String) {
    RECENT("recent"),
    MOST_PLAYED("most_played"),
    NAME("name"),
    DURATION("duration"),
    SIZE("size")
}

enum class RepeatModeOption(val id: String) {
    OFF("off"),
    ALL("all"),
    ONE("one")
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

/**
 * PlayX Signature Music Vibe Modes powered by real PlaybackParameters (speed/pitch),
 * PresetReverb, and Virtualizer audio effects.
 */
enum class MusicVibe(
    val id: String,
    val labelEn: String,
    val labelBn: String,
    val speed: Float,
    val pitch: Float,
    val reverbPreset: Short,
    val virtualizerStrength: Short
) {
    STUDIO("studio", "Studio", "স্টুডিও", 1.0f, 1.0f, 0, 0),
    SLOWED_REVERB("slowed_reverb", "Slowed+Reverb", "স্লোড+রিভার্ব", 0.86f, 0.90f, 5, 450),
    NIGHTCORE("nightcore", "Nightcore", "নাইটকোর", 1.22f, 1.18f, 1, 200),
    SURROUND_3D("surround_3d", "3D Hall", "৩ডি হল", 1.0f, 1.0f, 6, 950),
    LOFI_CHILL("lofi_chill", "Lo-Fi Chill", "লো-ফাই চিল", 0.94f, 0.96f, 2, 300),
    CLEAR_VOICE("clear_voice", "Clear Voice", "ক্লিয়ার ভয়েস", 1.15f, 1.0f, 0, 0);

    fun label(isBn: Boolean): String = if (isBn) labelBn else labelEn

    companion object {
        fun fromId(id: String): MusicVibe = entries.firstOrNull { it.id == id } ?: STUDIO
    }
}

data class LrcLine(
    val timeMs: Long,
    val text: String
)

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
    val album: String = "",
    val playCount: Int = 0,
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
