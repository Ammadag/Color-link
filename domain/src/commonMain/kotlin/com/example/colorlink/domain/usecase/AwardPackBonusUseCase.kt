package com.example.colorlink.domain.usecase

import com.example.colorlink.domain.model.Economy
import com.example.colorlink.domain.repository.LevelRepository
import com.example.colorlink.domain.repository.ProgressRepository
import com.example.colorlink.domain.repository.UserStatsRepository
import kotlinx.coroutines.flow.first

class AwardPackBonusUseCase(
    private val levelRepository: LevelRepository,
    private val progressRepository: ProgressRepository,
    private val userStatsRepository: UserStatsRepository
) {
    suspend operator fun invoke(packId: String): Int {
        val stats = userStatsRepository.getUserStats().first()
        if (packId in stats.claimedPackBonuses) {
            return 0
        }

        val packLevels = levelRepository.getLevelsByPack(packId)
        if (packLevels.isEmpty()) return 0

        val allCompleted = packLevels.all { level ->
            progressRepository.getLevelProgress(level.id)?.isCompleted == true
        }

        if (allCompleted) {
            userStatsRepository.addCoins(Economy.PACK_BONUS_COINS)
            userStatsRepository.addClaimedPackBonus(packId)
            return Economy.PACK_BONUS_COINS
        }

        return 0
    }
}
