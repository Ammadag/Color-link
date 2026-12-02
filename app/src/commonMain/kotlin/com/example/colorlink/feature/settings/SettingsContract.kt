package com.example.colorlink.feature.settings

import androidx.compose.runtime.Immutable
import com.example.colorlink.domain.model.Settings
import com.example.colorlink.ui.navigation.MainTab

@Immutable
data class SettingsState(
    val settings: Settings = Settings(),
    val coins: Int = 0,
    val hints: Int = 0,
    val isLoading: Boolean = false
)

sealed interface SettingsIntent {
    data object LoadSettings : SettingsIntent
    data class ToggleSound(val enabled: Boolean) : SettingsIntent
    data class ToggleMusic(val enabled: Boolean) : SettingsIntent
    data class ToggleHaptics(val enabled: Boolean) : SettingsIntent
    data class ToggleNotifications(val enabled: Boolean) : SettingsIntent
    data class ToggleColorBlindMode(val enabled: Boolean) : SettingsIntent
    data class LanguageSelected(val language: String) : SettingsIntent
    data object BackClicked : SettingsIntent
    data class TabClicked(val tab: MainTab) : SettingsIntent
}

sealed interface SettingsEvent {
    data object NavigateBack : SettingsEvent
    data object NavigateToHome : SettingsEvent
    data object NavigateToLevelSelection : SettingsEvent
}
