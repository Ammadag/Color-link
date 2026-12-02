package com.example.colorlink.feature.settings

import com.example.colorlink.core.mvi.StateViewModel
import com.example.colorlink.domain.repository.SettingsRepository
import com.example.colorlink.domain.usecase.BuyBoardThemeUseCase
import com.example.colorlink.domain.usecase.BuySkinUseCase
import com.example.colorlink.domain.usecase.GetSettingsUseCase
import com.example.colorlink.domain.usecase.GetUserStatsUseCase
import com.example.colorlink.domain.usecase.ScheduleNotificationsUseCase
import com.example.colorlink.ui.navigation.MainTab
import kotlinx.coroutines.flow.collectLatest

class SettingsViewModel(
    private val getSettingsUseCase: GetSettingsUseCase,
    private val settingsRepository: SettingsRepository,
    private val scheduleNotificationsUseCase: ScheduleNotificationsUseCase,
    private val getUserStatsUseCase: GetUserStatsUseCase,
    private val buySkinUseCase: BuySkinUseCase,
    private val buyBoardThemeUseCase: BuyBoardThemeUseCase
) : StateViewModel<SettingsState, SettingsIntent, SettingsEvent>(SettingsState()) {

    init {
        observeUserStats()
    }

    override fun handleIntent(intent: SettingsIntent) {
        when (intent) {
            SettingsIntent.LoadSettings -> loadSettings()
            is SettingsIntent.ToggleHaptics -> updateSettings { copy(hapticsEnabled = intent.enabled) }
            is SettingsIntent.ToggleMusic -> updateSettings { copy(musicEnabled = intent.enabled) }
            is SettingsIntent.ToggleSound -> updateSettings { copy(soundEnabled = intent.enabled) }
            is SettingsIntent.ToggleNotifications -> {
                updateSettings { copy(notificationsEnabled = intent.enabled) }
                scheduleNotificationsUseCase(intent.enabled)
            }
            is SettingsIntent.ThemeModeSelected -> updateSettings { copy(themeMode = intent.mode) }
            is SettingsIntent.SelectDotSkin -> buySkin(intent.skin)
            is SettingsIntent.SelectBoardTheme -> buyBoardTheme(intent.theme)
            is SettingsIntent.LanguageSelected -> updateSettings { copy(language = intent.language) }
            SettingsIntent.BackClicked -> emitEvent(SettingsEvent.NavigateBack)
            is SettingsIntent.TabClicked -> {
                when (intent.tab) {
                    MainTab.Home -> emitEvent(SettingsEvent.NavigateToHome)
                    MainTab.Levels -> emitEvent(SettingsEvent.NavigateToLevelSelection)
                    MainTab.Settings -> Unit
                }
            }
        }
    }

    private fun loadSettings() {
        launchSafely {
            updateState { copy(isLoading = true) }
            getSettingsUseCase().collectLatest { settings ->
                updateState { copy(isLoading = false, settings = settings) }
            }
        }
    }

    private fun observeUserStats() {
        launchSafely {
            getUserStatsUseCase().collectLatest { stats ->
                updateState {
                    copy(
                        coins = stats.coins,
                        hints = stats.hints,
                        selectedDotSkin = stats.selectedDotSkin,
                        unlockedDotSkins = stats.unlockedDotSkins,
                        selectedBoardTheme = stats.selectedBoardTheme,
                        unlockedBoardThemes = stats.unlockedBoardThemes
                    )
                }
            }
        }
    }

    private fun buySkin(skin: com.example.colorlink.domain.model.DotSkin) {
        launchSafely {
            buySkinUseCase(skin)
        }
    }

    private fun buyBoardTheme(theme: com.example.colorlink.domain.model.BoardTheme) {
        launchSafely {
            buyBoardThemeUseCase(theme)
        }
    }

    private fun updateSettings(reducer: com.example.colorlink.domain.model.Settings.() -> com.example.colorlink.domain.model.Settings) {
        launchSafely {
            val newSettings = state.value.settings.reducer()
            settingsRepository.updateSettings(newSettings)
        }
    }
}
