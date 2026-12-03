package com.example.colorlink.feature.home

import com.example.colorlink.core.mvi.StateViewModel
import com.example.colorlink.domain.usecase.ClaimDailyHintUseCase
import com.example.colorlink.domain.usecase.GetContinueLevelUseCase
import com.example.colorlink.domain.usecase.GetDailyPuzzleUseCase
import com.example.colorlink.domain.usecase.GetProgressSummaryUseCase
import com.example.colorlink.domain.usecase.GetUserStatsUseCase
import com.example.colorlink.domain.usecase.UpdateStreakUseCase
import com.example.colorlink.ui.navigation.MainTab
import kotlinx.coroutines.flow.collectLatest
import kotlin.math.roundToInt

class HomeViewModel(
    private val getProgressSummaryUseCase: GetProgressSummaryUseCase,
    private val getUserStatsUseCase: GetUserStatsUseCase,
    private val updateStreakUseCase: UpdateStreakUseCase,
    private val getContinueLevelUseCase: GetContinueLevelUseCase,
    private val claimDailyHintUseCase: ClaimDailyHintUseCase,
    private val getDailyPuzzleUseCase: GetDailyPuzzleUseCase
) : StateViewModel<HomeState, HomeIntent, HomeEvent>(HomeState()) {

    init {
        loadHomeData()
        observeUserStats()
    }

    override fun handleIntent(intent: HomeIntent) {
        when (intent) {
            HomeIntent.PlayClicked -> {
                val continueId = state.value.continueLevelId
                if (continueId != null) {
                    emitEvent(HomeEvent.NavigateToGameplay(continueId))
                } else {
                    emitEvent(HomeEvent.NavigateToLevelSelection)
                }
            }

            HomeIntent.LevelSelectionClicked -> {
                emitEvent(HomeEvent.NavigateToLevelSelection)
            }

            HomeIntent.DailyPuzzleClicked -> {
                val dailyId = state.value.dailyPuzzleLevelId
                if (dailyId != null) {
                    emitEvent(HomeEvent.NavigateToGameplay(dailyId))
                }
            }

            HomeIntent.ClaimDailyHintClicked -> {
                claimDailyHint()
            }

            HomeIntent.SettingsClicked -> {
                emitEvent(HomeEvent.NavigateToSettings)
            }

            is HomeIntent.TabClicked -> {
                when (intent.tab) {
                    MainTab.Home -> Unit
                    MainTab.Levels -> emitEvent(HomeEvent.NavigateToLevelSelection)
                    MainTab.Settings -> emitEvent(HomeEvent.NavigateToSettings)
                }
            }
        }
    }

    private fun loadHomeData() {
        launchSafely {
            val summary = getProgressSummaryUseCase()
            val continueLevel = getContinueLevelUseCase()
            val available = claimDailyHintUseCase.isAvailable()
            val dailyResult = getDailyPuzzleUseCase()

            updateState {
                copy(
                    totalStars = summary.totalStars,
                    continueLevelId = continueLevel?.id,
                    displayLevelNumber = continueLevel?.number ?: 1,
                    canClaimDailyHint = available,
                    dailyPuzzleLevelId = dailyResult.level.id,
                    dailyPuzzleDifficulty = dailyResult.level.difficulty ?: "Daily",
                    isDailyPuzzleSolved = dailyResult.isSolved,
                    unlockedWorldInfo = continueLevel?.let { "Pack: ${it.packId.replaceFirstChar { c -> c.uppercase() }}" } ?: "All levels complete!"
                )
            }
        }
    }

    private fun observeUserStats() {
        launchSafely {
            getUserStatsUseCase().collectLatest { stats ->
                val available = claimDailyHintUseCase.isAvailable()
                updateState {
                    copy(
                        hints = stats.hints,
                        streakDays = stats.streaks,
                        coins = stats.coins,
                        canClaimDailyHint = available,
                        linkIq = stats.linkIq.roundToInt()
                    )
                }
            }
        }
    }

    private fun claimDailyHint() {
        launchSafely {
            val success = claimDailyHintUseCase()
            if (success) {
                updateState { copy(canClaimDailyHint = false) }
            }
        }
    }
}
