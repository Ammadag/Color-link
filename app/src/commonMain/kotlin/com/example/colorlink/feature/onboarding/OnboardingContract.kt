package com.example.colorlink.feature.onboarding

import androidx.compose.runtime.Immutable

@Immutable
data class OnboardingState(
    val currentPage: Int = 0,
    val totalPages: Int = 4,
    val colorBlindMode: Boolean = false
)

sealed interface OnboardingIntent {
    data object SkipClicked : OnboardingIntent
    data object NextClicked : OnboardingIntent
    data object StartPlayingClicked : OnboardingIntent
    data class PageChanged(val page: Int) : OnboardingIntent
    data class ToggleColorBlindMode(val enabled: Boolean) : OnboardingIntent
}

sealed interface OnboardingEvent {
    data object NavigateToHome : OnboardingEvent
}
