package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface PlayXoDao {
    @Query("SELECT * FROM media_items WHERE isPrivate = 0 AND mediaType IN ('VIDEO', 'STREAM') ORDER BY dateAdded DESC")
    fun observePublicVideos(): Flow<List<MediaItemEntity>>

    @Query("SELECT * FROM media_items WHERE isPrivate = 0 AND mediaType = 'AUDIO' ORDER BY dateAdded DESC")
    fun observeAudioTracks(): Flow<List<MediaItemEntity>>

    @Query("SELECT * FROM media_items WHERE isPrivate = 1 ORDER BY dateAdded DESC")
    fun observePrivateItems(): Flow<List<MediaItemEntity>>

    @Query("SELECT * FROM media_items WHERE isPrivate = 0 AND mediaType = 'STREAM' ORDER BY lastPlayedAt DESC, dateAdded DESC")
    fun observeStreams(): Flow<List<MediaItemEntity>>

    @Query("SELECT * FROM media_items WHERE isPrivate = 0 AND lastPlayedAt > 0 ORDER BY lastPlayedAt DESC LIMIT 20")
    fun observeRecentlyPlayed(): Flow<List<MediaItemEntity>>

    @Query("SELECT * FROM media_items WHERE isPrivate = 0 ORDER BY dateAdded DESC")
    fun observeAllPublicMedia(): Flow<List<MediaItemEntity>>

    @Query("SELECT * FROM media_items WHERE id = :id LIMIT 1")
    suspend fun getMediaById(id: Long): MediaItemEntity?

    @Query("SELECT * FROM media_items WHERE uriString = :uriString LIMIT 1")
    suspend fun getMediaByUri(uriString: String): MediaItemEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertMedia(item: MediaItemEntity): Long

    @Update
    suspend fun updateMedia(item: MediaItemEntity)

    @Query("DELETE FROM media_items WHERE id = :id")
    suspend fun deleteMediaById(id: Long)

    @Query("UPDATE media_items SET isFavorite = :isFavorite WHERE id = :id")
    suspend fun setFavorite(id: Long, isFavorite: Boolean)

    @Query("UPDATE media_items SET lastPositionMs = :positionMs, lastPlayedAt = :playedAt WHERE id = :id")
    suspend fun updatePlaybackProgress(id: Long, positionMs: Long, playedAt: Long)

    @Query("UPDATE media_items SET playCount = playCount + 1, lastPlayedAt = :playedAt WHERE id = :id")
    suspend fun incrementPlayCount(id: Long, playedAt: Long)

    @Query("DELETE FROM media_items WHERE id IN (:ids)")
    suspend fun deleteMediaByIds(ids: List<Long>)

    @Query("SELECT * FROM media_items")
    suspend fun getAllMediaSnapshot(): List<MediaItemEntity>

    @Query("UPDATE media_items SET lastPositionMs = 0, lastPlayedAt = 0")
    suspend fun clearAllHistory()

    // Playlists
    @Query("SELECT * FROM playlists ORDER BY createdAt DESC")
    fun observePlaylists(): Flow<List<PlaylistEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlaylist(playlist: PlaylistEntity): Long

    @Query("DELETE FROM playlists WHERE id = :playlistId")
    suspend fun deletePlaylist(playlistId: Long)

    @Query("DELETE FROM playlist_items WHERE playlistId = :playlistId")
    suspend fun clearPlaylistItems(playlistId: Long)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun addItemToPlaylist(crossRef: PlaylistItemCrossRef)

    @Query("DELETE FROM playlist_items WHERE playlistId = :playlistId AND mediaId = :mediaId")
    suspend fun removeItemFromPlaylist(playlistId: Long, mediaId: Long)

    @Query("SELECT * FROM playlist_items ORDER BY addedAt DESC")
    fun observeAllPlaylistRefs(): Flow<List<PlaylistItemCrossRef>>

    @Query(
        """
        SELECT m.* FROM media_items m
        INNER JOIN playlist_items pi ON m.id = pi.mediaId
        WHERE pi.playlistId = :playlistId AND m.isPrivate = 0
        ORDER BY pi.addedAt DESC
        """
    )
    fun observeItemsInPlaylist(playlistId: Long): Flow<List<MediaItemEntity>>
}
