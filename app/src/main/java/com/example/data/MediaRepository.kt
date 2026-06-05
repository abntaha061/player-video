package com.example.data

import android.content.Context
import android.provider.MediaStore
import android.util.Log
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers
import java.io.File

class MediaRepository(private val mediaDao: MediaDao) {

    // --- Media Files ---
    val allMediaFiles: Flow<List<MediaFile>> = mediaDao.getAllMediaFiles()
    val favoriteMediaFiles: Flow<List<MediaFile>> = mediaDao.getFavoriteMediaFiles()
    val watchHistory: Flow<List<MediaFile>> = mediaDao.getWatchHistory()
    val allPlaylists: Flow<List<Playlist>> = mediaDao.getAllPlaylists()
    val allNetworkStreams: Flow<List<NetworkStream>> = mediaDao.getAllNetworkStreams()

    suspend fun getMediaFileById(id: Long): MediaFile? = withContext(Dispatchers.IO) {
        mediaDao.getMediaFileById(id)
    }

    suspend fun getMediaFileByPath(path: String): MediaFile? = withContext(Dispatchers.IO) {
        mediaDao.getMediaFileByPath(path)
    }

    suspend fun insertMediaFile(mediaFile: MediaFile): Long = withContext(Dispatchers.IO) {
        mediaDao.insertMediaFile(mediaFile)
    }

    suspend fun updateMediaFile(mediaFile: MediaFile) = withContext(Dispatchers.IO) {
        mediaDao.updateMediaFile(mediaFile)
    }

    suspend fun deleteMediaFile(id: Long) = withContext(Dispatchers.IO) {
        mediaDao.deleteMediaFileById(id)
    }

    suspend fun updateResumePosition(id: Long, pos: Long) = withContext(Dispatchers.IO) {
        mediaDao.updateResumePosition(id, pos, System.currentTimeMillis())
    }

    suspend fun updateFavorite(id: Long, isFav: Boolean) = withContext(Dispatchers.IO) {
        mediaDao.updateFavorite(id, isFav)
    }

    // --- Playlists ---
    suspend fun createPlaylist(name: String): Long = withContext(Dispatchers.IO) {
        mediaDao.insertPlaylist(Playlist(name = name))
    }

    suspend fun deletePlaylist(playlistId: Long) = withContext(Dispatchers.IO) {
        mediaDao.deletePlaylist(playlistId)
    }

    fun getMediaFilesForPlaylist(playlistId: Long): Flow<List<MediaFile>> {
        return mediaDao.getMediaFilesForPlaylist(playlistId)
    }

    suspend fun addMediaToPlaylist(playlistId: Long, mediaId: Long) = withContext(Dispatchers.IO) {
        mediaDao.insertPlaylistItem(PlaylistItem(playlistId = playlistId, mediaId = mediaId))
    }

    suspend fun removeMediaFromPlaylist(playlistId: Long, mediaId: Long) = withContext(Dispatchers.IO) {
        mediaDao.deletePlaylistItem(playlistId, mediaId)
    }

    // --- Watch History ---
    suspend fun addWatchHistory(mediaId: Long, resumePos: Long, completed: Boolean) = withContext(Dispatchers.IO) {
        mediaDao.insertWatchHistory(
            WatchHistory(mediaId = mediaId, resumePosition = resumePos, completed = completed)
        )
    }

    suspend fun clearWatchHistory() = withContext(Dispatchers.IO) {
        mediaDao.clearWatchHistory()
    }

    // --- Network Streams ---
    suspend fun addNetworkStream(title: String, url: String, type: String): Long = withContext(Dispatchers.IO) {
        mediaDao.insertNetworkStream(NetworkStream(title = title, url = url, type = type))
    }

    suspend fun deleteNetworkStream(id: Long) = withContext(Dispatchers.IO) {
        mediaDao.deleteNetworkStream(id)
    }

    // --- MediaScanner Engine ---
    suspend fun scanLocalMedia(context: Context) = withContext(Dispatchers.IO) {
        try {
            val resolver = context.contentResolver
            val videoUri = MediaStore.Video.Media.EXTERNAL_CONTENT_URI
            val projection = arrayOf(
                MediaStore.Video.Media._ID,
                MediaStore.Video.Media.DATA,
                MediaStore.Video.Media.DISPLAY_NAME,
                MediaStore.Video.Media.SIZE,
                MediaStore.Video.Media.DURATION,
                MediaStore.Video.Media.WIDTH,
                MediaStore.Video.Media.HEIGHT
            )

            val cursor = resolver.query(videoUri, projection, null, null, null)
            cursor?.use {
                val dataIndex = it.getColumnIndexOrThrow(MediaStore.Video.Media.DATA)
                val nameIndex = it.getColumnIndexOrThrow(MediaStore.Video.Media.DISPLAY_NAME)
                val sizeIndex = it.getColumnIndexOrThrow(MediaStore.Video.Media.SIZE)
                val durationIndex = it.getColumnIndexOrThrow(MediaStore.Video.Media.DURATION)
                val widthIndex = it.getColumnIndexOrThrow(MediaStore.Video.Media.WIDTH)
                val heightIndex = it.getColumnIndexOrThrow(MediaStore.Video.Media.HEIGHT)

                val scannedList = mutableListOf<MediaFile>()
                while (it.moveToNext()) {
                    val path = it.getString(dataIndex) ?: ""
                    val name = it.getString(nameIndex) ?: "Unknown Video"
                    val size = it.getLong(sizeIndex)
                    val duration = it.getLong(durationIndex)
                    val width = it.getInt(widthIndex)
                    val height = it.getInt(heightIndex)

                    val parentDir = File(path).parentFile?.name ?: "Videos"
                    if (path.isNotEmpty() && size > 0) {
                        scannedList.add(
                            MediaFile(
                                path = path,
                                name = name,
                                folderPath = parentDir,
                                size = size,
                                duration = duration,
                                width = if (width > 0) width else 1920,
                                height = if (height > 0) height else 1080,
                                lastPlayed = 0L,
                                resumePosition = 0L
                            )
                        )
                    }
                }
                if (scannedList.isNotEmpty()) {
                    mediaDao.insertMediaFiles(scannedList)
                    Log.d("MediaRepository", "Successfully scanned & synchronized ${scannedList.size} videos.")
                }
            }
        } catch (e: Exception) {
            Log.e("MediaRepository", "Failed local media scanning", e)
        }
    }
}
