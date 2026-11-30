package com.example.musicplayer.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.musicplayer.data.repository.MusicRepository
import com.example.musicplayer.domain.model.Track
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
class LyricsViewModel @Inject constructor(
    private val repository: MusicRepository
) : ViewModel() {

    private val _lyrics = MutableStateFlow<LyricsData?>(null)
    private val _currentLineIndex = MutableStateFlow(-1)
    private val _isLoading = MutableStateFlow(false)
    private val _error = MutableStateFlow<String?>(null)

    val uiState: StateFlow<LyricsUiState> = combine(
        _lyrics, _currentLineIndex, _isLoading, _error
    ) { lyrics, currentIndex, loading, error ->
        LyricsUiState(lyrics, currentIndex, loading, error)
    }

    fun loadLyrics(track: Track) {
        viewModelScope.launch {
            _isLoading.value = true
            _error.value = null
            
            // First check if lyrics are stored in track
            if (track.lyrics != null && track.lyrics!!.isNotBlank()) {
                _lyrics.value = LyricsParser.parse(track.lyrics!!)
            } else {
                // TODO: Fetch from online source (Genius, Musixmatch, etc.)
                _lyrics.value = null
                _error.value = "No lyrics available for this track"
            }
            _isLoading.value = false
        }
    }

    fun updateCurrentPosition(positionMs: Long) {
        val lyrics = _lyrics.value ?: return
        val newIndex = lyrics.lines.indexOfLast { it.timestampMs <= positionMs }
        if (newIndex != _currentLineIndex.value && newIndex >= 0) {
            _currentLineIndex.value = newIndex
        }
    }

    fun clear() {
        _lyrics.value = null
        _currentLineIndex.value = -1
    }

    data class LyricsLine(
        val timestampMs: Long,
        val text: String
    )

    data class LyricsData(
        val lines: List<LyricsLine>,
        val hasTimestamps: Boolean
    )

    object LyricsParser {
        fun parse(lrcContent: String): LyricsData {
            val lines = mutableListOf<LyricsLine>()
            var hasTimestamps = false
            
            lrcContent.lines().forEach { line ->
                // Parse [mm:ss.xx] or [mm:ss] format
                val timestampRegex = "\\[(\\d{1,2}):(\\d{2})[.:](\\d{1,3})?\\]".toRegex()
                val matches = timestampRegex.findAll(line)
                
                var text = line
                var earliestTime = Long.MAX_VALUE
                
                for (match in matches) {
                    hasTimestamps = true
                    val minutes = match.groupValues[1].toLong()
                    val seconds = match.groupValues[2].toLong()
                    val millis = match.groupValues[3]?.let { 
                        if (it.length == 2) it.toLong() * 10 
                        else if (it.length == 3) it.toLong()
                        else 0L
                    } ?: 0L
                    
                    val timestampMs = (minutes * 60 + seconds) * 1000 + millis
                    earliestTime = min(earliestTime, timestampMs)
                    
                    // Remove this timestamp from text
                    text = text.replaceFirst(match.value, "")
                }
                
                if (earliestTime != Long.MAX_VALUE && text.trim().isNotEmpty()) {
                    lines.add(LyricsLine(earliestTime, text.trim()))
                } else if (!hasTimestamps && text.trim().isNotEmpty()) {
                    // Plain text lyrics without timestamps
                    lines.add(LyricsLine(0, text.trim()))
                }
            }
            
            lines.sortBy { it.timestampMs }
            return LyricsData(lines, hasTimestamps)
        }
    }

    data class LyricsUiState(
        val lyrics: LyricsData? = null,
        val currentLineIndex: Int = -1,
        val isLoading: Boolean = false,
        val error: String? = null
    )
}
