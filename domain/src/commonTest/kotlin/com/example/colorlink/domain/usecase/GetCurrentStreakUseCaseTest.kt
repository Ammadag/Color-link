package com.example.colorlink.domain.usecase

import com.example.colorlink.domain.fakes.FakeUserStatsRepository
import com.example.colorlink.domain.model.UserStats
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.Clock
import kotlinx.datetime.Instant
import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals

class GetCurrentStreakUseCaseTest {

    private val fixedClock = object : Clock {
        override fun now(): Instant = Instant.parse("2027-01-05T01:00:00Z") // epoch day 20823
    }
    private val timeZone = TimeZone.UTC

    @Test
    fun solveYesterdayReturnsStoredStreak() = runTest {
        // Solved on 2027-01-04 (epoch day 20822) -> yesterday (20822 * 86400000 ms)
        val stats = UserStats(hints = 3, streaks = 5, coins = 100, lastPlayedDate = 20822L * 86400000L)
        val repo = FakeUserStatsRepository(stats)
        val useCase = GetCurrentStreakUseCase(repo, fixedClock, timeZone)

        assertEquals(5, useCase())
    }

    @Test
    fun solveTodayReturnsStoredStreak() = runTest {
        // Solved on 2027-01-05 (epoch day 20823) -> today (20823 * 86400000 ms)
        val stats = UserStats(hints = 3, streaks = 6, coins = 100, lastPlayedDate = 20823L * 86400000L)
        val repo = FakeUserStatsRepository(stats)
        val useCase = GetCurrentStreakUseCase(repo, fixedClock, timeZone)

        assertEquals(6, useCase())
    }

    @Test
    fun solveTwoDaysAgoReturnsZeroStreak() = runTest {
        // Solved on 2027-01-03 (epoch day 20821) -> 2 days ago (20821 * 86400000 ms)
        val stats = UserStats(hints = 3, streaks = 5, coins = 100, lastPlayedDate = 20821L * 86400000L)
        val repo = FakeUserStatsRepository(stats)
        val useCase = GetCurrentStreakUseCase(repo, fixedClock, timeZone)

        assertEquals(0, useCase())
    }
}
