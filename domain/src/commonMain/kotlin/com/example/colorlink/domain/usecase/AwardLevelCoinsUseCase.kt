package com.example.colorlink.domain.usecase

import com.example.colorlink.domain.model.Economy
import com.example.colorlink.domain.repository.ProgressRepository
import com.example.colorlink.domain.repository.UserStatsRepository

class AwardLevelCoinsUseCase(
    private val userStatsRepository: UserStatsRepository,
    private val progressRepository: ProgressRepository
) {
    suspend operator fun invoke(levelId: String, stars: Int): Int {
        val previous = progressRepository.getLevelProgress(levelId)
        val base = if (previous?.isCompleted == true) 0 else Economy.LEVEL_COMPLETE_COINS
        val starCoins = Economy.COINS_PER_NEW_STAR * maxOf(0, stars - (previous?.stars ?: 0))
        val totalAwarded = base + starCoins
        if (totalAwarded > 0) {
            userStatsRepository.addCoins(totalAwarded)
        }
        return totalAwarded
    }
}
