package com.example.colorlink.domain.usecase

import com.example.colorlink.domain.model.Economy
import com.example.colorlink.domain.repository.UserStatsRepository

class BuyHintUseCase(
    private val userStatsRepository: UserStatsRepository
) {
    suspend operator fun invoke(): Boolean {
        val success = userStatsRepository.spendCoins(Economy.HINT_PRICE_COINS)
        if (success) {
            userStatsRepository.addHints(1)
        }
        return success
    }
}
