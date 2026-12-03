package com.example.colorlink.domain.usecase

import com.example.colorlink.domain.model.Economy
import com.example.colorlink.domain.repository.UserStatsRepository

class AwardDailyPuzzleUseCase(
    private val getDailyPuzzleUseCase: GetDailyPuzzleUseCase,
    private val userStatsRepository: UserStatsRepository,
    private val updateStreakUseCase: UpdateStreakUseCase
) {
    suspend operator fun invoke(levelId: String): Int {
        val dailyResult = getDailyPuzzleUseCase()
        if (levelId == dailyResult.level.id && !dailyResult.isSolved) {
            userStatsRepository.addCoins(Economy.DAILY_PUZZLE_COINS)
            updateStreakUseCase()
            return Economy.DAILY_PUZZLE_COINS
        }
        return 0
    }
}
