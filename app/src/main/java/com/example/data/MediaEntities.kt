package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "media_files")
data class MediaFile(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val path: String, // local filesystem path OR network stream url
    val name: String,
    val folderPath: String,
    val size: Long, // bytes
    val duration: Long, // milliseconds
    val width: Int = 1920,
    val height: Int = 1080,
    val lastPlayed: Long = 0L,
    val resumePosition: Long = 0L, // ms
    val isFavorite: Boolean = false,
    val subtitlePath: String? = null
)

@Entity(tableName = "playlists")
data class Playlist(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "playlist_items", primaryKeys = ["playlistId", "mediaId"])
data class PlaylistItem(
    val playlistId: Long,
    val mediaId: Long,
    val orderIndex: Int = 0
)

@Entity(tableName = "watch_history")
data class WatchHistory(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val mediaId: Long,
    val watchedAt: Long = System.currentTimeMillis(),
    val resumePosition: Long = 0L,
    val completed: Boolean = false
)

@Entity(tableName = "network_streams")
data class NetworkStream(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val url: String,
    val type: String = "HTTP", // "HTTP", "HLS", "DASH", "RTSP"
    val lastAccessed: Long = System.currentTimeMillis(),
    val isFavorite: Boolean = false
)
