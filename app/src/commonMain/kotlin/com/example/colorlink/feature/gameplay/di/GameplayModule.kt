package com.example.colorlink.feature.gameplay.di

import com.example.colorlink.feature.gameplay.GameplayViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val gameplayModule = module {
    viewModel {
        GameplayViewModel(
            levelRepository = get(),
            progressRepository = get(),
            startPathUseCase = get(),
            applyCutsUseCase = get(),
            validateMoveUseCase = get(),
            checkWinConditionUseCase = get(),
            calculateStarsUseCase = get(),
            calculateParTimeUseCase = get(),
            calculateLevelScoreUseCase = get(),
            calculateLevelDifficultyUseCase = get(),
            updateLinkIqUseCase = get(),
            awardLevelCoinsUseCase = get(),
            awardPackBonusUseCase = get(),
            awardDailyPuzzleUseCase = get(),
            buyHintUseCase = get(),
            interpolateCellsUseCase = get(),
            useHintUseCase = get(),
            getHintUseCase = get(),
            saveLevelProgressUseCase = get(),
            getNextLevelUseCase = get(),
            getUserStatsUseCase = get(),
            getSettingsUseCase = get(),
            settingsRepository = get()
        )
    }
}
