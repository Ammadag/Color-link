package com.example.colorlink.domain.usecase

import com.example.colorlink.domain.fakes.FakeUserStatsRepository
import com.example.colorlink.domain.fakes.FixedClock
import com.example.colorlink.domain.model.UserStats
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ClaimDailyHintUseCaseTest {

    @Test
    fun claimsDailyHintOncePerDay() = runTest {
        val userStatsRepo = FakeUserStatsRepository(UserStats(hints = 2, streaks = 0, coins = 0))
        val clock = FixedClock()
        val useCase = ClaimDailyHintUseCase(userStatsRepo, clock)

        assertTrue(useCase.isAvailable())

        val result = useCase()
        assertTrue(result)
        assertEquals(3, userStatsRepo.statsFlow.value.hints)
        assertFalse(useCase.isAvailable())

        val secondClaim = useCase()
        assertFalse(secondClaim)
        assertEquals(3, userStatsRepo.statsFlow.value.hints)
    }
}
