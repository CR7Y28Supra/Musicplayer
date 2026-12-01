package com.example.musicplayer.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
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
    private val repository: MusicRepository,
    private val mediaController: MediaController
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
                _isPlaying.value = mediaController.isPlaying
                _currentPosition.value = mediaController.currentPosition
                _duration.value = mediaController.duration
                _shuffleMode.value = mediaController.shuffleModeEnabled
                _repeatMode.value = mediaController.repeatMode
                delay(500)
            }
        }
    }

    fun playPause() {
        if (_isPlaying.value) {
            mediaController.pause()
        } else {
            mediaController.play()
        }
    }

    fun next() {
        mediaController.seekToNext()
    }

    fun previous() {
        mediaController.seekToPrevious()
    }

    fun seekTo(position: Long) {
        mediaController.seekTo(position)
    }

    fun setShuffle(enabled: Boolean) {
        mediaController.setShuffleModeEnabled(enabled)
    }

    fun cycleRepeatMode() {
        val newMode = when (_repeatMode.value) {
            0 -> Player.REPEAT_MODE_ALL
            1 -> Player.REPEAT_MODE_OFF
            else -> Player.REPEAT_MODE_ONE
        }
        mediaController.setRepeatMode(newMode)
    }

    fun playAtIndex(index: Int) {
        mediaController.seekTo(index, 0)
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
        val mediaItem = trackToMediaItem(track)
        mediaController.addMediaItem(mediaItem)
    }

    fun playTracks(tracks: List<Track>, startIndex: Int = 0) {
        val mediaItems = tracks.map { trackToMediaItem(it) }
        mediaController.setMediaItems(mediaItems, startIndex, 0)
        mediaController.prepare()
        mediaController.play()
    }

    private fun trackToMediaItem(track: Track): MediaItem {
        val uri = track.localPath?.let { android.net.Uri.parse(it) }
            ?: track.sourceUrl?.let { android.net.Uri.parse(it) }
            ?: return MediaItem.fromUri("")

        val metadata = MediaMetadata.Builder()
            .setTitle(track.title)
            .setArtist(track.artist)
            .setAlbumTitle(track.album)
            .setArtworkUri(track.artworkUrl?.let { android.net.Uri.parse(it) })
            .build()

        return MediaItem.Builder()
            .setUri(uri)
            .setMediaMetadata(metadata)
            .build()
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
