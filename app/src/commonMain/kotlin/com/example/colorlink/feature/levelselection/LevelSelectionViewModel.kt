package com.example.colorlink.feature.levelselection

import com.example.colorlink.core.mvi.StateViewModel
import com.example.colorlink.domain.repository.LevelRepository
import com.example.colorlink.domain.repository.ProgressRepository
import com.example.colorlink.domain.repository.SettingsRepository
import com.example.colorlink.domain.usecase.GetLevelsWithProgressUseCase
import com.example.colorlink.domain.usecase.GetPacksWithUnlockStateUseCase
import com.example.colorlink.domain.usecase.GetUserStatsUseCase
import com.example.colorlink.ui.navigation.MainTab
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first

class LevelSelectionViewModel(
    private val getLevelsWithProgressUseCase: GetLevelsWithProgressUseCase,
    private val getUserStatsUseCase: GetUserStatsUseCase,
    private val getPacksWithUnlockStateUseCase: GetPacksWithUnlockStateUseCase,
    private val settingsRepository: SettingsRepository,
    private val levelRepository: LevelRepository,
    private val progressRepository: ProgressRepository
) : StateViewModel<LevelSelectionState, LevelSelectionIntent, LevelSelectionEvent>(
    LevelSelectionState()
) {

    init {
        observeUserStats()
    }

    override fun handleIntent(intent: LevelSelectionIntent) {
        when (intent) {
            LevelSelectionIntent.LoadLevels -> loadLevels(state.value.selectedPackId)
            is LevelSelectionIntent.PackSelected -> {
                updateState { copy(selectedPackId = intent.packId) }
                loadLevels(intent.packId)
            }
            is LevelSelectionIntent.LevelClicked -> emitEvent(
                LevelSelectionEvent.NavigateToGameplay(
                    intent.levelId
                )
            )

            LevelSelectionIntent.BackClicked -> emitEvent(LevelSelectionEvent.NavigateBack)
            is LevelSelectionIntent.TabClicked -> {
                when (intent.tab) {
                    MainTab.Home -> emitEvent(LevelSelectionEvent.NavigateToHome)
                    MainTab.Levels -> Unit
                    MainTab.Settings -> emitEvent(LevelSelectionEvent.NavigateToSettings)
                }
            }
        }
    }

    private fun loadLevels(packId: String) {
        launchSafely {
            updateState { copy(isLoading = true) }
            if (packId == "mixlab") {
                val settings = settingsRepository.getSettings().first()
                if (!settings.mixLabOpened) {
                    settingsRepository.updateSettings(settings.copy(mixLabOpened = true))
                }
            }
            val packs = getPacksWithUnlockStateUseCase()
            val allProgress = progressRepository.getAllProgress().associateBy { it.levelId }

            val completedPacks = mutableSetOf<String>()
            for (p in packs) {
                val pLevels = levelRepository.getLevelsByPack(p.id)
                if (pLevels.isNotEmpty() && pLevels.all { allProgress[it.id]?.isCompleted == true }) {
                    completedPacks.add(p.id)
                }
            }

            getLevelsWithProgressUseCase(packId).collectLatest { levels ->
                val completed = levels.count { it.progress?.isCompleted == true }
                val stars = levels.sumOf { it.progress?.stars ?: 0 }
                updateState {
                    copy(
                        isLoading = false,
                        packs = packs,
                        levels = levels,
                        completedCount = completed,
                        totalCount = levels.size,
                        starsEarned = stars,
                        completedPackIds = completedPacks
                    )
                }
            }
        }
    }

    private fun observeUserStats() {
        launchSafely {
            getUserStatsUseCase().collectLatest { stats ->
                updateState {
                    copy(
                        hints = stats.hints,
                        coins = stats.coins
                    )
                }
            }
        }
    }
}
