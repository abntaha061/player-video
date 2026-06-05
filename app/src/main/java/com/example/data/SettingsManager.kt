package com.example.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

class SettingsManager(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("puer_player_settings", Context.MODE_PRIVATE)

    // Flow emitters to notify UI in real-time
    private val _theme = MutableStateFlow(prefs.getString("theme", "AMOLED") ?: "AMOLED")
    val theme: StateFlow<String> = _theme

    private val _playbackSpeed = MutableStateFlow(prefs.getFloat("playback_speed", 1.0f))
    val playbackSpeed: StateFlow<Float> = _playbackSpeed

    private val _seekInterval = MutableStateFlow(prefs.getInt("seek_interval", 10))
    val seekInterval: StateFlow<Int> = _seekInterval

    private val _subtitleSize = MutableStateFlow(prefs.getFloat("subtitle_size", 20f))
    val subtitleSize: StateFlow<Float> = _subtitleSize

    private val _subtitleColor = MutableStateFlow(prefs.getString("subtitle_color", "#FFFFFF") ?: "#FFFFFF")
    val subtitleColor: StateFlow<String> = _subtitleColor

    private val _subtitleBgColor = MutableStateFlow(prefs.getString("subtitle_bg_color", "#80000000") ?: "#80000000")
    val subtitleBgColor: StateFlow<String> = _subtitleBgColor

    private val _autoPlayNext = MutableStateFlow(prefs.getBoolean("auto_play_next", true))
    val autoPlayNext: StateFlow<Boolean> = _autoPlayNext

    private val _resumePlayback = MutableStateFlow(prefs.getBoolean("resume_playback", true))
    val resumePlayback: StateFlow<Boolean> = _resumePlayback

    private val _videoScaleMode = MutableStateFlow(prefs.getString("video_scale_mode", "FIT") ?: "FIT")
    val videoScaleMode: StateFlow<String> = _videoScaleMode

    fun saveTheme(theme: String) {
        prefs.edit().putString("theme", theme).apply()
        _theme.value = theme
    }

    fun savePlaybackSpeed(speed: Float) {
        prefs.edit().putFloat("playback_speed", speed).apply()
        _playbackSpeed.value = speed
    }

    fun saveSeekInterval(seconds: Int) {
        prefs.edit().putInt("seek_interval", seconds).apply()
        _seekInterval.value = seconds
    }

    fun saveSubtitleSize(size: Float) {
        prefs.edit().putFloat("subtitle_size", size).apply()
        _subtitleSize.value = size
    }

    fun saveSubtitleColor(color: String) {
        prefs.edit().putString("subtitle_color", color).apply()
        _subtitleColor.value = color
    }

    fun saveSubtitleBgColor(color: String) {
        prefs.edit().putString("subtitle_bg_color", color).apply()
        _subtitleBgColor.value = color
    }

    fun saveAutoPlayNext(enabled: Boolean) {
        prefs.edit().putBoolean("auto_play_next", enabled).apply()
        _autoPlayNext.value = enabled
    }

    fun saveResumePlayback(enabled: Boolean) {
        prefs.edit().putBoolean("resume_playback", enabled).apply()
        _resumePlayback.value = enabled
    }

    fun saveVideoScaleMode(mode: String) {
        prefs.edit().putString("video_scale_mode", mode).apply()
        _videoScaleMode.value = mode
    }
}
