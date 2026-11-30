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

    private val _theme = MutableStateFlow(0) // 0 = system, 1 = light, 2 = dark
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
                        icon = R.drawable.ic_music_note,
                        title = stringResourceSync(R.string.settings_theme),
                        subtitle = "Choose app theme",
                        trailing = { ThemeSelector(currentTheme = _theme.value, onThemeChange = { _theme.value = it }) }
                    )
                )
            ),
            SettingsSectionData(
                title = "Playback",
                items = listOf(
                    SettingsItemData(
                        icon = R.drawable.ic_music_note,
                        title = stringResourceSync(R.string.equalizer),
                        subtitle = "Adjust audio frequencies",
                        onClick = { /* navigate to equalizer */ }
                    ),
                    SettingsItemData(
                        icon = R.drawable.ic_music_note,
                        title = stringResourceSync(R.string.sleep_timer),
                        subtitle = "Stop playback after set time",
                        onClick = { /* navigate to sleep timer */ }
                    ),
                    SettingsItemData(
                        icon = R.drawable.ic_music_note,
                        title = stringResourceSync(R.string.lyrics),
                        subtitle = "View synchronized lyrics",
                        onClick = { /* navigate to lyrics */ }
                    )
                )
            ),
            SettingsSectionData(
                title = "Downloads",
                items = listOf(
                    SettingsItemData(
                        icon = R.drawable.ic_music_note,
                        title = stringResourceSync(R.string.settings_downloads),
                        subtitle = "Manage downloaded music",
                        onClick = { /* navigate to downloads */ }
                    )
                )
            ),
            SettingsSectionData(
                title = "About",
                items = listOf(
                    SettingsItemData(
                        icon = R.drawable.ic_music_note,
                        title = stringResourceSync(R.string.settings_about),
                        subtitle = "Version 1.0.0",
                        onClick = { /* show about dialog */ }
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

// Helper function to get string resources from ViewModel
// In a real app, you'd pass Context or use a different approach
fun stringResourceSync(@Suppress("UNUSED_PARAMETER") id: Int): String {
    return when (id) {
        R.string.settings_theme -> "Theme"
        R.string.equalizer -> "Equalizer"
        R.string.sleep_timer -> "Sleep Timer"
        R.string.lyrics -> "Lyrics"
        R.string.settings_downloads -> "Downloads"
        R.string.settings_about -> "About"
        else -> ""
    }
}
