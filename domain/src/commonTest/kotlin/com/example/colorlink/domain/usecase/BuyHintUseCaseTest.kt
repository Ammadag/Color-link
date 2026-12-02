package com.example.colorlink.domain.usecase

import com.example.colorlink.domain.fakes.FakeUserStatsRepository
import com.example.colorlink.domain.model.UserStats
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class BuyHintUseCaseTest {

    @Test
    fun buysHintWhenSufficientCoins() = runTest {
        val userStatsRepo = FakeUserStatsRepository(UserStats(hints = 0, streaks = 0, coins = 100))
        val useCase = BuyHintUseCase(userStatsRepo)

        val result = useCase()

        assertTrue(result)
        assertEquals(1, userStatsRepo.statsFlow.value.hints)
        assertEquals(50, userStatsRepo.statsFlow.value.coins)
    }

    @Test
    fun failsWhenInsufficientCoins() = runTest {
        val userStatsRepo = FakeUserStatsRepository(UserStats(hints = 0, streaks = 0, coins = 30))
        val useCase = BuyHintUseCase(userStatsRepo)

        val result = useCase()

        assertFalse(result)
        assertEquals(0, userStatsRepo.statsFlow.value.hints)
        assertEquals(30, userStatsRepo.statsFlow.value.coins)
    }
}
