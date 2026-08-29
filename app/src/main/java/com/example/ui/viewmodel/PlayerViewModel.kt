package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.SktFlowApplication
import com.example.data.model.Song
import com.example.player.PlaybackProgress
import com.example.player.PlayerManager
import com.example.player.PlayerState
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class PlayerViewModel(application: Application) : AndroidViewModel(application) {

    private val playerManager = PlayerManager.getInstance(application)
    private val app = application as SktFlowApplication

    val playerState: StateFlow<PlayerState> = playerManager.playerState
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = PlayerState()
        )

    val currentSong: StateFlow<Song?> = playerManager.playerState
        .map { it.currentSong }
        .distinctUntilChanged()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = null
        )

    val playbackProgress: StateFlow<PlaybackProgress> = playerManager.playbackProgress
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = PlaybackProgress()
        )

    fun playSong(song: Song, queue: List<Song> = listOf(song)) {
        playerManager.playSong(song, queue)
        viewModelScope.launch {
            app.repository.insertPlayHistory(song)
            try {
                app.cloudBackupRepository.syncPlayHistory(song)
            } catch (e: Exception) {
                android.util.Log.e("PlayerViewModel", "Play history sync error", e)
            }
        }
    }

    fun playPause() {
        playerManager.playPause()
    }

    fun next() {
        playerManager.next()
    }

    fun previous() {
        playerManager.previous()
    }

    fun seekTo(positionMs: Long) {
        playerManager.seekTo(positionMs)
    }

    fun setShuffleMode(enabled: Boolean) {
        playerManager.setShuffleMode(enabled)
    }

    fun setRepeatMode(mode: Int) {
        playerManager.setRepeatMode(mode)
    }

    fun setPlaybackSpeed(speed: Float) {
        playerManager.setPlaybackSpeed(speed)
    }

    fun dismissDebugErrorBanner() {
        playerManager.dismissDebugErrorBanner()
    }

    fun addSongToQueue(song: Song) {
        playerManager.addSongToQueue(song)
    }
}
