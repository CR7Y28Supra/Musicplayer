package com.example.musicplayer.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.musicplayer.data.repository.MusicRepository
import com.example.musicplayer.domain.model.EqualizerPreset
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.launch
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
class EqualizerViewModel @Inject constructor(
    private val repository: MusicRepository
) : ViewModel() {

    private val _enabled = MutableStateFlow(false)
    private val _gains = MutableStateFlow(FloatArray(10) { 0f })
    private val _selectedPresetId = MutableStateFlow<String?>(null)
    private val _presets = MutableStateFlow<List<EqualizerPreset>>(emptyList())

    val uiState: StateFlow<EqualizerUiState> = combine(
        _enabled, _gains, _selectedPresetId, _presets
    ) { enabled, gains, presetId, presets ->
        EqualizerUiState(enabled, gains, presetId, presets)
    }.stateIn(viewModelScope, SharingStarted.Lazily, EqualizerUiState())

    init {
        loadPresets()
        loadSavedState()
    }

    private fun loadPresets() {
        viewModelScope.launch {
            repository.getEqualizerPresets().collect { presets ->
                _presets.value = presets
                if (presets.none { it.id == "flat" }) {
                    _presets.value = listOf(
                        EqualizerPreset("flat", "Flat", FloatArray(10) { 0f }, true)
                    ) + presets
                }
            }
        }
    }

    private fun loadSavedState() {
        viewModelScope.launch {
            repository.getSetting("eq_enabled").collect { it?.let { _enabled.value = it.toBoolean() } }
            repository.getSetting("eq_gains").collect { it?.let { parseGains(it) } }
            repository.getSetting("eq_preset").collect { it?.let { _selectedPresetId.value = it } }
        }
    }

    private fun parseGains(json: String) {
        try {
            val list = kotlinx.serialization.json.Json.decodeFromString<List<Float>>(json)
            if (list.size == 10) {
                _gains.value = list.toFloatArray()
            }
        } catch (e: Exception) {
        }
    }

    fun setEnabled(enabled: Boolean) {
        _enabled.value = enabled
        viewModelScope.launch {
            repository.setSetting("eq_enabled", enabled.toString())
        }
    }

    fun setBandGain(index: Int, gain: Float) {
        val newGains = _gains.value.copyOf()
        newGains[index] = gain.coerceIn(-15f, 15f)
        _gains.value = newGains
        _selectedPresetId.value = null
        viewModelScope.launch {
            val list = newGains.toList()
            repository.setSetting("eq_gains", kotlinx.serialization.json.Json.encodeToString(kotlinx.serialization.builtins.serializer<List<Float>>(), list))
        }
    }

    fun selectPreset(presetId: String) {
        _selectedPresetId.value = presetId
        val preset = _presets.value.find { it.id == presetId }
        preset?.let {
            _gains.value = it.bands.copyOf()
            viewModelScope.launch {
                repository.setSetting("eq_preset", presetId)
                val list = it.bands.toList()
                repository.setSetting("eq_gains", kotlinx.serialization.json.Json.encodeToString(kotlinx.serialization.builtins.serializer<List<Float>>(), list))
            }
        }
    }

    fun resetToFlat() {
        _gains.value = FloatArray(10) { 0f }
        _selectedPresetId.value = "flat"
        viewModelScope.launch {
            repository.setSetting("eq_preset", "flat")
            val list = List(10) { 0f }
            repository.setSetting("eq_gains", kotlinx.serialization.json.Json.encodeToString(kotlinx.serialization.builtins.serializer<List<Float>>(), list))
        }
    }

    fun saveCustomPreset(name: String) {
        if (name.isBlank()) return
        viewModelScope.launch {
            val preset = EqualizerPreset(
                id = "custom_${System.currentTimeMillis()}",
                name = name,
                bands = _gains.value.copyOf(),
                isSystem = false
            )
            repository.insertEqualizerPreset(preset)
            _selectedPresetId.value = preset.id
            repository.setSetting("eq_preset", preset.id)
        }
    }

    val bands = listOf(
        Band("32 Hz", "32", 0),
        Band("64 Hz", "64", 1),
        Band("125 Hz", "125", 2),
        Band("250 Hz", "250", 3),
        Band("500 Hz", "500", 4),
        Band("1 kHz", "1K", 5),
        Band("2 kHz", "2K", 6),
        Band("4 kHz", "4K", 7),
        Band("8 kHz", "8K", 8),
        Band("16 kHz", "16K", 9)
    )

    data class Band(val label: String, val frequency: String, val index: Int)

    data class EqualizerUiState(
        val enabled: Boolean = false,
        val gains: FloatArray = FloatArray(10) { 0f },
        val selectedPresetId: String? = null,
        val presets: List<EqualizerPreset> = emptyList()
    )
}
