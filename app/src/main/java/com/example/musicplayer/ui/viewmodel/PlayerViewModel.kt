package com.example.musicplayer.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionCommand
import com.example.musicplayer.data.repository.MusicRepository
import com.example.musicplayer.domain.model.Track
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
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
    private val _repeatMode = MutableStateFlow(0) // 0 = off, 1 = one, 2 = all
    private val _queue = MutableStateFlow<List<Track>>(emptyList())
    private val _currentIndex = MutableStateFlow(0)
    private val _isFavorite = MutableStateFlow(false)

    val uiState: StateFlow<PlayerUiState> = combine(
        _currentTrack, _isPlaying, _currentPosition, _duration,
        _shuffleMode, _repeatMode, _queue, _currentIndex, _isFavorite
    ) { track, isPlaying, position, duration, shuffle, repeat, queue, index, favorite ->
        PlayerUiState(track, isPlaying, position, duration, shuffle, repeat, queue, index, favorite)
    }

    init {
        observePlayback()
    }

    private fun observePlayback() {
        viewModelScope.launch {
            mediaController.playbackInfo.collect { info ->
                _isPlaying.value = info.playbackState == Player.STATE_READY && info.playWhenReady
                _currentPosition.value = info.currentPosition
                _duration.value = info.duration
                _repeatMode.value = info.repeatMode
                _shuffleMode.value = info.shuffleModeEnabled
            }
        }

        viewModelScope.launch {
            mediaController.getCurrentMediaItem().collect { mediaItem ->
                mediaItem?.mediaMetadata?.let { metadata ->
                    val track = metadataToTrack(metadata)
                    _currentTrack.value = track
                    checkFavorite(track.id)
                }
            }
        }

        viewModelScope.launch {
            mediaController.getQueue().collect { queue ->
                // Convert MediaItems to Tracks
                val tracks = queue.map { mediaItemToTrack(it) }
                _queue.value = tracks
            }
        }

        viewModelScope.launch {
            mediaController.currentMediaItemIndex.collect { index ->
                _currentIndex.value = index
            }
        }
    }

    private fun metadataToTrack(metadata: MediaMetadata): Track {
        return Track(
            id = metadata.mediaId ?: "",
            title = metadata.title ?: "Unknown",
            artist = metadata.artist ?: "Unknown",
            album = metadata.album,
            duration = metadata.duration ?: 0,
            artworkUrl = metadata.artworkUri?.toString(),
            sourceUrl = metadata.extras?.getString("sourceUrl"),
            localPath = metadata.extras?.getString("localPath"),
            isDownloaded = metadata.extras?.getBoolean("isDownloaded") == true
        )
    }

    private fun mediaItemToTrack(item: MediaItem): Track {
        val metadata = item.mediaMetadata
        return Track(
            id = metadata?.mediaId ?: "",
            title = metadata?.title ?: "Unknown",
            artist = metadata?.artist ?: "Unknown",
            album = metadata?.album,
            duration = metadata?.duration ?: 0,
            artworkUrl = metadata?.artworkUri?.toString(),
            sourceUrl = metadata?.extras?.getString("sourceUrl"),
            localPath = metadata?.extras?.getString("localPath"),
            isDownloaded = metadata?.extras?.getBoolean("isDownloaded") == true
        )
    }

    private fun checkFavorite(trackId: String) {
        viewModelScope.launch {
            repository.isFavorite(trackId).collect { isFav ->
                _isFavorite.value = isFav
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
        if (_isFavorite.value) {
            repository.removeFromFavorites(track.id)
        } else {
            repository.addToFavorites(track.id)
        }
        _isFavorite.value = !_isFavorite.value
    }

    fun playTrack(track: Track) {
        val mediaItem = trackToMediaItem(track)
        mediaController.addMediaItem(mediaItem)
    }

    fun playTracks(tracks: List<Track>, startIndex: Int = 0) {
        val mediaItems = tracks.map { trackToMediaItem(it) }
        mediaController.setMediaItems(mediaItems, startIndex = startIndex)
        mediaController.prepare()
        mediaController.play()
    }

    private fun trackToMediaItem(track: Track): MediaItem {
        val uri = track.localPath?.let { androidx.media3.common.util.Util.toUri(it) }
            ?: track.sourceUrl?.let { androidx.media3.common.util.Util.toUri(it) }
            ?: return MediaItem.fromUri("")

        val metadata = MediaMetadata.Builder()
            .setMediaId(track.id)
            .setTitle(track.title)
            .setArtist(track.artist)
            .setAlbum(track.album)
            .setDuration(track.duration)
            .setArtworkUri(track.artworkUrl?.let { androidx.media3.common.util.Util.toUri(it) })
            .setExtras(android.os.Bundle().apply {
                putString("sourceUrl", track.sourceUrl ?: "")
                putString("localPath", track.localPath ?: "")
                putBoolean("isDownloaded", track.isDownloaded)
            })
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
