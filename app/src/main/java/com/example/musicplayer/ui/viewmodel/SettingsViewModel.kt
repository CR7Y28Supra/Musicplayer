package com.example.musicplayer.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.musicplayer.data.repository.MusicRepository
import com.example.musicplayer.ui.settings.SettingsItemData
import com.example.musicplayer.ui.settings.SettingsSectionData
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val repository: MusicRepository
) : ViewModel() {

    private val _theme = MutableStateFlow(0)
    private val _sections = MutableStateFlow<List<SettingsSectionData>>(buildSections())

    val uiState: StateFlow<SettingsUiState> = combine(_theme, _sections) { theme, sections ->
        SettingsUiState(theme, sections)
    }

    private fun buildSections(): List<SettingsSectionData> {
        return listOf(
            SettingsSectionData(
                title = "Appearance",
                items = listOf(
                    SettingsItemData(
                        icon = 0,
                        title = "Theme",
                        subtitle = "Choose app theme",
                        trailing = { ThemeSelector(currentTheme = _theme.value, onThemeChange = { _theme.value = it }) }
                    )
                )
            ),
            SettingsSectionData(
                title = "Playback",
                items = listOf(
                    SettingsItemData(
                        icon = 0,
                        title = "Equalizer",
                        subtitle = "Adjust audio frequencies",
                        onClick = { }
                    ),
                    SettingsItemData(
                        icon = 0,
                        title = "Sleep Timer",
                        subtitle = "Stop playback after set time",
                        onClick = { }
                    ),
                    SettingsItemData(
                        icon = 0,
                        title = "Lyrics",
                        subtitle = "View synchronized lyrics",
                        onClick = { }
                    )
                )
            ),
            SettingsSectionData(
                title = "Downloads",
                items = listOf(
                    SettingsItemData(
                        icon = 0,
                        title = "Downloads",
                        subtitle = "Manage downloaded music",
                        onClick = { }
                    )
                )
            ),
            SettingsSectionData(
                title = "About",
                items = listOf(
                    SettingsItemData(
                        icon = 0,
                        title = "About",
                        subtitle = "Version 1.0.0",
                        onClick = { }
                    )
                )
            )
        )
    }

    fun updateTheme(theme: Int) {
        _theme.value = theme
    }

    data class SettingsUiState(
        val theme: Int = 0,
        val sections: List<SettingsSectionData> = emptyList()
    )
}
