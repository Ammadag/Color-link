package com.example.colorlink.domain.usecase

import com.example.colorlink.domain.model.DotSkin
import com.example.colorlink.domain.repository.UserStatsRepository
import kotlinx.coroutines.flow.first

class BuySkinUseCase(
    private val userStatsRepository: UserStatsRepository
) {
    suspend operator fun invoke(skin: DotSkin): Boolean {
        val stats = userStatsRepository.getUserStats().first()
        if (skin.id in stats.unlockedDotSkins) {
            userStatsRepository.selectDotSkin(skin.id)
            return true
        }

        val success = userStatsRepository.spendCoins(skin.priceCoins)
        if (success) {
            userStatsRepository.unlockDotSkin(skin.id)
        }
        return success
    }
}
