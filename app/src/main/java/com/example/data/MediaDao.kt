package com.example.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface MediaDao {

    // --- Media Files ---
    @Query("SELECT * FROM media_files ORDER BY name ASC")
    fun getAllMediaFiles(): Flow<List<MediaFile>>

    @Query("SELECT * FROM media_files WHERE id = :id")
    suspend fun getMediaFileById(id: Long): MediaFile?

    @Query("SELECT * FROM media_files WHERE path = :path")
    suspend fun getMediaFileByPath(path: String): MediaFile?

    @Query("SELECT * FROM media_files WHERE isFavorite = 1")
    fun getFavoriteMediaFiles(): Flow<List<MediaFile>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMediaFile(mediaFile: MediaFile): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertMediaFiles(mediaFiles: List<MediaFile>)

    @Update
    suspend fun updateMediaFile(mediaFile: MediaFile)

    @Query("DELETE FROM media_files WHERE id = :id")
    suspend fun deleteMediaFileById(id: Long)

    @Query("UPDATE media_files SET resumePosition = :pos, lastPlayed = :timestamp WHERE id = :id")
    suspend fun updateResumePosition(id: Long, pos: Long, timestamp: Long)

    @Query("UPDATE media_files SET isFavorite = :fav WHERE id = :id")
    suspend fun updateFavorite(id: Long, fav: Boolean)

    // --- Playlists ---
    @Query("SELECT * FROM playlists ORDER BY name ASC")
    fun getAllPlaylists(): Flow<List<Playlist>>

    @Query("SELECT * FROM playlists WHERE id = :id")
    suspend fun getPlaylistById(id: Long): Playlist?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlaylist(playlist: Playlist): Long

    @Query("DELETE FROM playlists WHERE id = :playlistId")
    suspend fun deletePlaylist(playlistId: Long)

    // --- Playlist Items ---
    @Query("""
        SELECT mf.* FROM media_files mf 
        INNER JOIN playlist_items pi ON mf.id = pi.mediaId 
        WHERE pi.playlistId = :playlistId 
        ORDER BY pi.orderIndex ASC
    """)
    fun getMediaFilesForPlaylist(playlistId: Long): Flow<List<MediaFile>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlaylistItem(item: PlaylistItem)

    @Query("DELETE FROM playlist_items WHERE playlistId = :playlistId AND mediaId = :mediaId")
    suspend fun deletePlaylistItem(playlistId: Long, mediaId: Long)

    // --- Watch History ---
    @Query("""
        SELECT mf.* FROM media_files mf
        INNER JOIN watch_history wh ON mf.id = wh.mediaId
        ORDER BY wh.watchedAt DESC LIMIT 50
    """)
    fun getWatchHistory(): Flow<List<MediaFile>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWatchHistory(history: WatchHistory)

    @Query("DELETE FROM watch_history")
    suspend fun clearWatchHistory()

    // --- Network Streams ---
    @Query("SELECT * FROM network_streams ORDER BY lastAccessed DESC")
    fun getAllNetworkStreams(): Flow<List<NetworkStream>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNetworkStream(stream: NetworkStream): Long

    @Query("DELETE FROM network_streams WHERE id = :id")
    suspend fun deleteNetworkStream(id: Long)
}
