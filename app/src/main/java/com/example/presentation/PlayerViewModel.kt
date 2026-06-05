package com.example.presentation

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.MediaFile
import com.example.data.MediaRepository
import com.example.data.NetworkStream
import com.example.data.Playlist
import com.example.data.SettingsManager
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class PlayerViewModel(
    private val repository: MediaRepository,
    val settingsManager: SettingsManager
) : ViewModel() {

    // --- Media Lists ---
    val mediaFiles: StateFlow<List<MediaFile>> = repository.allMediaFiles
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val favoriteFiles: StateFlow<List<MediaFile>> = repository.favoriteMediaFiles
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val watchHistory: StateFlow<List<MediaFile>> = repository.watchHistory
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val playlists: StateFlow<List<Playlist>> = repository.allPlaylists
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val networkStreams: StateFlow<List<NetworkStream>> = repository.allNetworkStreams
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // --- Active Playback Queue States ---
    private val _activeMedia = MutableStateFlow<MediaFile?>(null)
    val activeMedia: StateFlow<MediaFile?> = _activeMedia.asStateFlow()

    private val _playbackQueue = MutableStateFlow<List<MediaFile>>(emptyList())
    val playbackQueue: StateFlow<List<MediaFile>> = _playbackQueue.asStateFlow()

    // --- System states ---
    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    // Sleep Timer (Minutes)
    private val _sleepTimeRemaining = MutableStateFlow(0) // seconds remaining
    val sleepTimeRemaining: StateFlow<Int> = _sleepTimeRemaining.asStateFlow()

    private var sleepTimerJob: Job? = null

    fun selectMediaForPlayback(media: MediaFile, queue: List<MediaFile> = emptyList()) {
        _activeMedia.value = media
        _playbackQueue.value = queue.ifEmpty { listOf(media) }
        
        // Log watch history
        viewModelScope.launch {
            repository.addWatchHistory(media.id, media.resumePosition, false)
        }
    }

    fun clearActiveMedia() {
        _activeMedia.value = null
    }

    fun playNext() {
        val current = _activeMedia.value ?: return
        val queue = _playbackQueue.value
        val index = queue.indexOfFirst { it.id == current.id }
        if (index != -1 && index < queue.size - 1) {
            selectMediaForPlayback(queue[index + 1], queue)
        } else if (settingsManager.autoPlayNext.value && queue.isNotEmpty()) {
            // Loop back to index 0 or stop
            selectMediaForPlayback(queue[0], queue)
        } else {
            clearActiveMedia()
        }
    }

    fun playPrevious() {
        val current = _activeMedia.value ?: return
        val queue = _playbackQueue.value
        val index = queue.indexOfFirst { it.id == current.id }
        if (index > 0) {
            selectMediaForPlayback(queue[index - 1], queue)
        }
    }

    fun scanLocalMedia(context: Context) {
        if (_isScanning.value) return
        viewModelScope.launch {
            _isScanning.value = true
            repository.scanLocalMedia(context)
            delay(1000) // Aesthetic delay for the scanner
            _isScanning.value = false
        }
    }

    fun toggleFavorite(mediaId: Long, isFav: Boolean) {
        viewModelScope.launch {
            repository.updateFavorite(mediaId, isFav)
            // also update active file if currently playing
            _activeMedia.value?.let {
                if (it.id == mediaId) {
                    _activeMedia.value = it.copy(isFavorite = isFav)
                }
            }
        }
    }

    fun saveResumePosition(mediaId: Long, position: Long) {
        viewModelScope.launch {
            repository.updateResumePosition(mediaId, position)
            _activeMedia.value?.let {
                if (it.id == mediaId) {
                    _activeMedia.value = it.copy(resumePosition = position)
                }
            }
        }
    }

    fun createPlaylist(name: String) {
        viewModelScope.launch {
            repository.createPlaylist(name)
        }
    }

    fun deletePlaylist(playlistId: Long) {
        viewModelScope.launch {
            repository.deletePlaylist(playlistId)
        }
    }

    fun addMediaToPlaylist(playlistId: Long, mediaId: Long) {
        viewModelScope.launch {
            repository.addMediaToPlaylist(playlistId, mediaId)
        }
    }

    fun removeMediaFromPlaylist(playlistId: Long, mediaId: Long) {
        viewModelScope.launch {
            repository.removeMediaFromPlaylist(playlistId, mediaId)
        }
    }

    fun clearHistory() {
        viewModelScope.launch {
            repository.clearWatchHistory()
        }
    }

    fun addNetworkStream(title: String, url: String, type: String) {
        viewModelScope.launch {
            repository.addNetworkStream(title, url, type)
        }
    }

    fun deleteNetworkStream(id: Long) {
        viewModelScope.launch {
            repository.deleteNetworkStream(id)
        }
    }

    // --- Sleep Timer Logic ---
    fun setSleepTimer(minutes: Int) {
        sleepTimerJob?.cancel()
        if (minutes <= 0) {
            _sleepTimeRemaining.value = 0
            return
        }

        _sleepTimeRemaining.value = minutes * 60
        sleepTimerJob = viewModelScope.launch {
            while (_sleepTimeRemaining.value > 0) {
                delay(1000)
                _sleepTimeRemaining.value -= 1
            }
            // Once timer clicks down, shut off playback
            clearActiveMedia()
        }
    }

    fun stopTimer() {
        sleepTimerJob?.cancel()
        _sleepTimeRemaining.value = 0
    }
}
