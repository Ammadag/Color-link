package com.example.colorlink.feature.home

import com.example.colorlink.core.mvi.StateViewModel
import com.example.colorlink.domain.repository.LevelRepository
import com.example.colorlink.domain.repository.ProgressRepository
import com.example.colorlink.domain.usecase.ClaimDailyHintUseCase
import com.example.colorlink.domain.usecase.GetContinueLevelUseCase
import com.example.colorlink.domain.usecase.GetCurrentStreakUseCase
import com.example.colorlink.domain.usecase.GetDailyPuzzleUseCase
import com.example.colorlink.domain.usecase.GetPacksWithUnlockStateUseCase
import com.example.colorlink.domain.usecase.GetProgressSummaryUseCase
import com.example.colorlink.domain.usecase.GetSettingsUseCase
import com.example.colorlink.domain.usecase.GetUserStatsUseCase
import com.example.colorlink.ui.navigation.MainTab
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlin.math.roundToInt

class HomeViewModel(
    private val getProgressSummaryUseCase: GetProgressSummaryUseCase,
    private val getUserStatsUseCase: GetUserStatsUseCase,
    private val getContinueLevelUseCase: GetContinueLevelUseCase,
    private val claimDailyHintUseCase: ClaimDailyHintUseCase,
    private val getDailyPuzzleUseCase: GetDailyPuzzleUseCase,
    private val getCurrentStreakUseCase: GetCurrentStreakUseCase,
    private val getPacksWithUnlockStateUseCase: GetPacksWithUnlockStateUseCase,
    private val getSettingsUseCase: GetSettingsUseCase,
    private val levelRepository: LevelRepository,
    private val progressRepository: ProgressRepository
) : StateViewModel<HomeState, HomeIntent, HomeEvent>(HomeState()) {

    init {
        loadHomeData()
        observeUserStats()
    }

    override fun handleIntent(intent: HomeIntent) {
        when (intent) {
            HomeIntent.Refresh -> loadHomeData()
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
                    MainTab.Home -> loadHomeData()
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
            val currentStreak = getCurrentStreakUseCase()
            val packs = getPacksWithUnlockStateUseCase()
            val mixLabPack = packs.find { it.id == "mixlab" }
            val settings = getSettingsUseCase().first()
            val showBadge = mixLabPack?.isUnlocked == true && !settings.mixLabOpened

            var packTitle = "Warm-up"
            var rows = 5
            var cols = 5
            var solved = 0
            var total = 30
            var dots = emptyList<com.example.colorlink.domain.model.Dot>()

            if (continueLevel != null) {
                packTitle = continueLevel.packId.replaceFirstChar { it.uppercase() }
                rows = continueLevel.rows
                cols = continueLevel.columns
                dots = continueLevel.dots
                val packLevels = levelRepository.getLevelsByPack(continueLevel.packId)
                val allProgress = progressRepository.getAllProgress().associateBy { it.levelId }
                solved = packLevels.count { allProgress[it.id]?.isCompleted == true }
                total = packLevels.size
            }

            val weekdayName = dailyResult.level.difficulty?.lowercase()?.replaceFirstChar { it.uppercase() } ?: "Daily"
            val boardDim = "${dailyResult.level.rows}×${dailyResult.level.columns}"
            val diffSubtitle = if (weekdayName == "Saturday") "$weekdayName · $boardDim · Mix" else "$weekdayName · $boardDim"

            updateState {
                copy(
                    totalStars = summary.totalStars,
                    continueLevelId = continueLevel?.id,
                    displayLevelNumber = continueLevel?.number ?: 1,
                    continuePackTitle = packTitle,
                    continueRows = rows,
                    continueCols = cols,
                    continuePackSolved = solved,
                    continuePackTotal = total,
                    continueDots = dots,
                    canClaimDailyHint = available,
                    dailyPuzzleLevelId = dailyResult.level.id,
                    dailyPuzzleDifficulty = diffSubtitle,
                    isDailyPuzzleSolved = dailyResult.isSolved,
                    showMixLabBadge = showBadge,
                    streakDays = currentStreak,
                    unlockedWorldInfo = continueLevel?.let { "Pack: ${it.packId.replaceFirstChar { c -> c.uppercase() }}" } ?: "All levels complete!"
                )
            }
        }
    }

    private fun observeUserStats() {
        launchSafely {
            getUserStatsUseCase().collectLatest { stats ->
                val available = claimDailyHintUseCase.isAvailable()
                val currentStreak = getCurrentStreakUseCase()
                updateState {
                    copy(
                        hints = stats.hints,
                        streakDays = currentStreak,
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
