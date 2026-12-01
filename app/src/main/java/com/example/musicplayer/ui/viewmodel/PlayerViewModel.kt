package com.example.musicplayer.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import com.example.musicplayer.data.repository.MusicRepository
import com.example.musicplayer.domain.model.Track
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.launch
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
class PlayerViewModel @Inject constructor(
    application: Application,
    private val repository: MusicRepository
) : AndroidViewModel(application) {

    private val _currentTrack = MutableStateFlow<Track?>(null)
    private val _isPlaying = MutableStateFlow(false)
    private val _currentPosition = MutableStateFlow(0L)
    private val _duration = MutableStateFlow(0L)
    private val _shuffleMode = MutableStateFlow(false)
    private val _repeatMode = MutableStateFlow(0)
    private val _queue = MutableStateFlow<List<Track>>(emptyList())
    private val _currentIndex = MutableStateFlow(0)
    private val _isFavorite = MutableStateFlow(false)

    val uiState: StateFlow<PlayerUiState> = combine(
        _currentTrack,
        _isPlaying,
        _currentPosition,
        _duration,
        _shuffleMode,
        _repeatMode,
        _queue,
        _currentIndex,
        _isFavorite
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        PlayerUiState(
            currentTrack = values[0] as Track?,
            isPlaying = values[1] as Boolean,
            currentPosition = values[2] as Long,
            duration = values[3] as Long,
            shuffleMode = values[4] as Boolean,
            repeatMode = values[5] as Int,
            queue = values[6] as List<Track>,
            currentIndex = values[7] as Int,
            isFavorite = values[8] as Boolean
        )
    }.stateIn(viewModelScope, SharingStarted.Lazily, PlayerUiState())

    init {
        observePlayback()
    }

    private fun observePlayback() {
        viewModelScope.launch {
            while (true) {
                _currentTrack.value = repository.getAllTracks().let { flow ->
                    flow.collect { tracks ->
                        if (_currentTrack.value == null && tracks.isNotEmpty()) {
                            _currentTrack.value = tracks.first()
                        }
                    }
                }
            }
        }
    }

    fun playPause() {
        _isPlaying.value = !_isPlaying.value
    }

    fun next() {
        val queue = _queue.value
        if (queue.isNotEmpty()) {
            _currentIndex.value = (_currentIndex.value + 1) % queue.size
            _currentTrack.value = queue[_currentIndex.value]
        }
    }

    fun previous() {
        val queue = _queue.value
        if (queue.isNotEmpty()) {
            _currentIndex.value = if (_currentIndex.value > 0) _currentIndex.value - 1 else queue.size - 1
            _currentTrack.value = queue[_currentIndex.value]
        }
    }

    fun seekTo(position: Long) {
        _currentPosition.value = position
    }

    fun setShuffle(enabled: Boolean) {
        _shuffleMode.value = enabled
    }

    fun cycleRepeatMode() {
        _repeatMode.value = (_repeatMode.value + 1) % 3
    }

    fun playAtIndex(index: Int) {
        val queue = _queue.value
        if (index in queue.indices) {
            _currentIndex.value = index
            _currentTrack.value = queue[index]
        }
    }

    fun toggleFavorite() {
        val track = _currentTrack.value ?: return
        viewModelScope.launch {
            if (_isFavorite.value) {
                repository.removeFromFavorites(track.id)
            } else {
                repository.addToFavorites(track.id)
            }
            _isFavorite.value = !_isFavorite.value
        }
    }

    fun playTrack(track: Track) {
        _currentTrack.value = track
        _isPlaying.value = true
    }

    fun playTracks(tracks: List<Track>, startIndex: Int = 0) {
        _queue.value = tracks
        if (tracks.isNotEmpty() && startIndex in tracks.indices) {
            _currentIndex.value = startIndex
            _currentTrack.value = tracks[startIndex]
            _isPlaying.value = true
        }
    }

    data class PlayerUiState(
        val currentTrack: Track? = null,
        val isPlaying: Boolean = false,
        val currentPosition: Long = 0,
        val duration: Long = 0,
        val shuffleMode: Boolean = false,
        val repeatMode: Int = 0,
        val queue: List<Track> = emptyList(),
        val currentIndex: Int = 0,
        val isFavorite: Boolean = false
    )
}
