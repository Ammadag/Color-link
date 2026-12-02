package com.example.colorlink.domain.usecase

import com.example.colorlink.domain.fakes.FakeUserStatsRepository
import com.example.colorlink.domain.model.DotSkin
import com.example.colorlink.domain.model.UserStats
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class BuySkinUseCaseTest {

    @Test
    fun unlocksAndSelectsSkinWhenSufficientCoins() = runTest {
        val userStatsRepo = FakeUserStatsRepository(UserStats(hints = 3, streaks = 0, coins = 200))
        val useCase = BuySkinUseCase(userStatsRepo)

        val result = useCase(DotSkin.NEON_GLOW)

        assertTrue(result)
        assertEquals("neon_glow", userStatsRepo.statsFlow.value.selectedDotSkin)
        assertTrue("neon_glow" in userStatsRepo.statsFlow.value.unlockedDotSkins)
        assertEquals(100, userStatsRepo.statsFlow.value.coins)
    }

    @Test
    fun failsWhenInsufficientCoins() = runTest {
        val userStatsRepo = FakeUserStatsRepository(UserStats(hints = 3, streaks = 0, coins = 50))
        val useCase = BuySkinUseCase(userStatsRepo)

        val result = useCase(DotSkin.NEON_GLOW)

        assertFalse(result)
        assertEquals("classic", userStatsRepo.statsFlow.value.selectedDotSkin)
        assertFalse("neon_glow" in userStatsRepo.statsFlow.value.unlockedDotSkins)
        assertEquals(50, userStatsRepo.statsFlow.value.coins)
    }
}
