package com.example.musicplayer.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.musicplayer.data.repository.MusicRepository
import com.example.musicplayer.domain.model.Playlist
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.launch
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
class PlaylistsViewModel @Inject constructor(
    private val repository: MusicRepository
) : ViewModel() {

    private val _playlists = MutableStateFlow<List<Playlist>>(emptyList())
    private val _isLoading = MutableStateFlow(false)
    private val _error = MutableStateFlow<String?>(null)

    val uiState: StateFlow<PlaylistsUiState> = combine(_playlists, _isLoading, _error) { playlists, isLoading, error ->
        PlaylistsUiState(playlists, isLoading, error)
    }.stateIn(viewModelScope, SharingStarted.Lazily, PlaylistsUiState())

    init {
        loadPlaylists()
    }

    private fun loadPlaylists() {
        viewModelScope.launch {
            _isLoading.value = true
            repository.getAllPlaylists().collect { playlists ->
                _playlists.value = playlists
                _isLoading.value = false
            }
        }
    }

    fun createPlaylist(name: String, description: String? = null) {
        viewModelScope.launch {
            val playlist = Playlist(
                id = java.util.UUID.randomUUID().toString(),
                name = name,
                description = description,
                artworkUrl = null,
                trackIds = emptyList(),
                isSmart = false,
                smartCriteria = null
            )
            repository.insertPlaylist(playlist)
            loadPlaylists()
        }
    }

    fun refresh() {
        loadPlaylists()
    }

    data class PlaylistsUiState(
        val playlists: List<Playlist> = emptyList(),
        val isLoading: Boolean = false,
        val error: String? = null
    )
}
