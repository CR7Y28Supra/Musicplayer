package com.example.musicplayer.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.musicplayer.data.repository.MusicRepository
import com.example.musicplayer.domain.model.SleepTimer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
class SleepTimerViewModel @Inject constructor(
    application: Application,
    private val repository: MusicRepository
) : AndroidViewModel(application) {

    private val _timer = MutableStateFlow<SleepTimer?>(null)
    private val _remainingMs = MutableStateFlow(0L)
    private val _isRunning = MutableStateFlow(false)
    private var countdownJob: Job? = null
    private val presetDurations = listOf(15, 30, 45, 60, 90, 120) // minutes

    val uiState: StateFlow<SleepTimerUiState> = combine(_timer, _remainingMs, _isRunning) { timer, remaining, running ->
        SleepTimerUiState(timer, remaining, running, presetDurations)
    }

    init {
        loadActiveTimer()
    }

    private fun loadActiveTimer() {
        viewModelScope.launch {
            repository.getActiveSleepTimer().collect { timer ->
                timer?.let {
                    _timer.value = it
                    val remaining = it.endTimeMs - System.currentTimeMillis()
                    if (remaining > 0) {
                        _remainingMs.value = remaining
                        _isRunning.value = true
                        startCountdown(remaining)
                    } else {
                        cancelTimer()
                    }
                }
            }
        }
    }

    fun startTimer(minutes: Int) {
        cancelCountdown()
        val durationMs = minutes * 60 * 1000L
        val endTimeMs = System.currentTimeMillis() + durationMs
        val timer = SleepTimer("default", durationMs, endTimeMs, true)
        
        _timer.value = timer
        _remainingMs.value = durationMs
        _isRunning.value = true
        
        viewModelScope.launch {
            repository.setSleepTimer(timer)
            startCountdown(durationMs)
        }
    }

    fun cancelTimer() {
        cancelCountdown()
        _timer.value = null
        _remainingMs.value = 0
        _isRunning.value = false
        viewModelScope.launch {
            repository.cancelSleepTimer()
        }
    }

    private fun startCountdown(remainingMs: Long) {
        cancelCountdown()
        countdownJob = viewModelScope.launch(Dispatchers.IO) {
            var remaining = remainingMs
            while (remaining > 0 && !Thread.currentThread().isInterrupted) {
                val nextTick = min(1000, remaining)
                delay(nextTick)
                remaining -= nextTick
                _remainingMs.value = remaining
            }
            if (remaining <= 0) {
                onTimerComplete()
            }
        }
    }

    private fun cancelCountdown() {
        countdownJob?.cancel()
        countdownJob = null
    }

    private fun onTimerComplete() {
        _isRunning.value = false
        _remainingMs.value = 0
        _timer.value = null
        viewModelScope.launch {
            repository.cancelSleepTimer()
            // TODO: Send command to MediaController to stop playback
        }
    }

    fun formatRemaining(): String {
        val ms = _remainingMs.value
        val minutes = ms / 60000
        val seconds = (ms % 60000) / 1000
        return String.format("%02d:%02d", minutes, seconds)
    }

    override fun onCleared() {
        cancelCountdown()
        super.onCleared()
    }

    data class SleepTimerUiState(
        val timer: SleepTimer? = null,
        val remainingMs: Long = 0,
        val isRunning: Boolean = false,
        val presetDurations: List<Int> = emptyList()
    )
}
