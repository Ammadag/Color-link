package com.example.colorlink.domain.usecase

import com.example.colorlink.domain.model.BoardTheme
import com.example.colorlink.domain.repository.UserStatsRepository
import kotlinx.coroutines.flow.first

class BuyBoardThemeUseCase(
    private val userStatsRepository: UserStatsRepository
) {
    suspend operator fun invoke(theme: BoardTheme): Boolean {
        val stats = userStatsRepository.getUserStats().first()
        if (theme.id in stats.unlockedBoardThemes) {
            userStatsRepository.selectBoardTheme(theme.id)
            return true
        }

        val success = userStatsRepository.spendCoins(theme.priceCoins)
        if (success) {
            userStatsRepository.unlockBoardTheme(theme.id)
        }
        return success
    }
}
