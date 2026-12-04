package com.example.colorlink.domain.di

import com.example.colorlink.domain.usecase.*
import kotlinx.datetime.Clock
import org.koin.dsl.module

val domainModule = module {
    single<Clock> { Clock.System }
    factory { ValidateMoveUseCase() }
    factory { CheckWinConditionUseCase() }
    factory { StartPathUseCase() }
    factory { ApplyCutsUseCase() }
    factory { CalculateParTimeUseCase() }
    factory { CalculateStarsUseCase(get()) }
    factory { CalculateLevelScoreUseCase() }
    factory { CalculateLevelDifficultyUseCase() }
    factory { UpdateLinkIqUseCase(get(), get()) }
    factory { AwardLevelCoinsUseCase(get(), get()) }
    factory { AwardPackBonusUseCase(get(), get(), get()) }
    factory { BuyHintUseCase(get()) }
    factory { ClaimDailyHintUseCase(get(), get()) }
    factory { GetDailyPuzzleUseCase(get(), get(), get()) }
    factory { AwardDailyPuzzleUseCase(get(), get(), get()) }
    factory { GetPacksWithUnlockStateUseCase(get(), get()) }
    factory { GetPackProgressUseCase(get(), get()) }
    factory { InterpolateCellsUseCase() }
    factory { GetSettingsUseCase(get()) }
    factory { GetLevelsWithProgressUseCase(get(), get()) }
    factory { GetUserStatsUseCase(get()) }
    factory { GetProgressSummaryUseCase(get()) }
    factory { GetNextLevelUseCase(get()) }
    factory { GetContinueLevelUseCase(get(), get(), get()) }
    factory { UseHintUseCase(get()) }
    factory { UpdateStreakUseCase(get(), get()) }
    factory { GetCurrentStreakUseCase(get(), get()) }
    factory { SaveLevelProgressUseCase(get(), get()) }
    factory { GetHintUseCase() }
}
