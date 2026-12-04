package com.example.colorlink.feature.home

import androidx.compose.runtime.Immutable
import com.example.colorlink.domain.model.Dot
import com.example.colorlink.ui.navigation.MainTab

@Immutable
data class HomeState(
    val continueLevelId: String? = null,
    val displayLevelNumber: Int = 1,
    val continuePackTitle: String = "Warm-up",
    val continueRows: Int = 5,
    val continueCols: Int = 5,
    val continuePackSolved: Int = 0,
    val continuePackTotal: Int = 30,
    val continueDots: List<Dot> = emptyList(),
    val totalStars: Int = 0,
    val coins: Int = 0,
    val hints: Int = 0,
    val streakDays: Int = 0,
    val linkIq: Int = 100,
    val canClaimDailyHint: Boolean = false,
    val dailyPuzzleLevelId: String? = null,
    val dailyPuzzleDifficulty: String = "Daily",
    val isDailyPuzzleSolved: Boolean = false,
    val showMixLabBadge: Boolean = false,
    val selectedTab: Int = 0
)

sealed interface HomeIntent {
    data object Refresh : HomeIntent
    data object PlayClicked : HomeIntent
    data object LevelSelectionClicked : HomeIntent
    data object MixLabClicked : HomeIntent
    data object DailyPuzzleClicked : HomeIntent
    data object ClaimDailyHintClicked : HomeIntent
    data object SettingsClicked : HomeIntent
    data class TabClicked(val tab: MainTab) : HomeIntent
}

sealed interface HomeEvent {
    data class NavigateToGameplay(val levelId: String) : HomeEvent
    data class NavigateToLevelSelection(val packId: String? = null) : HomeEvent
    data object NavigateToDailyPuzzle : HomeEvent
    data object NavigateToSettings : HomeEvent
}
