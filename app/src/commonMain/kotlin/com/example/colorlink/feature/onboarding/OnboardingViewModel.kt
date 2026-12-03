package com.example.colorlink.feature.onboarding

import com.example.colorlink.core.mvi.StateViewModel
import com.example.colorlink.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first

class OnboardingViewModel(
    private val settingsRepository: SettingsRepository
) : StateViewModel<OnboardingState, OnboardingIntent, OnboardingEvent>(OnboardingState()) {

    init {
        observeSettings()
    }

    override fun handleIntent(intent: OnboardingIntent) {
        when (intent) {
            is OnboardingIntent.PageChanged -> {
                updateState { copy(currentPage = intent.page) }
            }
            OnboardingIntent.NextClicked -> {
                val nextPage = state.value.currentPage + 1
                if (nextPage < state.value.totalPages) {
                    updateState { copy(currentPage = nextPage) }
                } else {
                    completeOnboarding()
                }
            }
            is OnboardingIntent.ToggleColorBlindMode -> {
                updateState { copy(colorBlindMode = intent.enabled) }
                launchSafely {
                    val settings = settingsRepository.getSettings().first()
                    settingsRepository.updateSettings(settings.copy(colorBlindMode = intent.enabled))
                }
            }
            OnboardingIntent.SkipClicked, OnboardingIntent.StartPlayingClicked -> {
                completeOnboarding()
            }
        }
    }

    private fun observeSettings() {
        launchSafely {
            settingsRepository.getSettings().collectLatest { settings ->
                updateState { copy(colorBlindMode = settings.colorBlindMode) }
            }
        }
    }

    private fun completeOnboarding() {
        launchSafely {
            val settings = settingsRepository.getSettings().first()
            settingsRepository.updateSettings(settings.copy(isOnboardingCompleted = true))
            emitEvent(OnboardingEvent.NavigateToHome)
        }
    }
}
