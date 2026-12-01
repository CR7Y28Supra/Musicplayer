package com.example.musicplayer.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.musicplayer.data.repository.MusicRepository
import com.example.musicplayer.domain.model.Track
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.launch
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
class LibraryViewModel @Inject constructor(
    private val repository: MusicRepository
) : ViewModel() {

    private val _tracks = MutableStateFlow<List<Track>>(emptyList())
    private val _isLoading = MutableStateFlow(false)
    private val _error = MutableStateFlow<String?>(null)

    val uiState: StateFlow<LibraryUiState> = combine(_tracks, _isLoading, _error) { tracks, isLoading, error ->
        LibraryUiState(tracks, isLoading, error)
    }.stateIn(viewModelScope, SharingStarted.Lazily, LibraryUiState())

    init {
        loadTracks()
    }

    private fun loadTracks() {
        viewModelScope.launch {
            _isLoading.value = true
            repository.getAllTracks().collect { tracks ->
                _tracks.value = tracks
                _isLoading.value = false
            }
        }
    }

    fun onPlayTrack(track: Track) {
    }

    fun refresh() {
        loadTracks()
    }

    data class LibraryUiState(
        val tracks: List<Track> = emptyList(),
        val isLoading: Boolean = false,
        val error: String? = null
    )
}
