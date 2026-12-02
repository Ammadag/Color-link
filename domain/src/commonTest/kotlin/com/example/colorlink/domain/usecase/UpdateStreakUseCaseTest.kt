package com.example.colorlink.domain.usecase

import com.example.colorlink.domain.fakes.FakeUserStatsRepository
import com.example.colorlink.domain.model.UserStats
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.Clock
import kotlinx.datetime.Instant
import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals

class UpdateStreakUseCaseTest {

    private val fixedClock = object : Clock {
        override fun now(): Instant = Instant.parse("2026-01-02T01:00:00Z")
    }

    @Test
    fun firstPlayStartsStreakAtOne() = runTest {
        val repo = FakeUserStatsRepository()
        val useCase = UpdateStreakUseCase(repo, fixedClock, TimeZone.UTC)

        useCase()

        assertEquals(1, repo.statsFlow.value.streaks)
        assertEquals(fixedClock.now().toEpochMilliseconds(), repo.statsFlow.value.lastPlayedDate)
    }

    @Test
    fun samePlayDayKeepsStreak() = runTest {
        val lastPlayed = Instant.parse("2026-01-02T00:30:00Z").toEpochMilliseconds()
        val repo = FakeUserStatsRepository(UserStats(hints = 3, streaks = 5, coins = 100, lastPlayedDate = lastPlayed))
        val useCase = UpdateStreakUseCase(repo, fixedClock, TimeZone.UTC)

        useCase()

        assertEquals(5, repo.statsFlow.value.streaks)
    }

    @Test
    fun nextCalendarDayIncrementsStreakEvenIfLessThan24Hours() = runTest {
        val lastPlayed = Instant.parse("2026-01-01T23:00:00Z").toEpochMilliseconds()
        val repo = FakeUserStatsRepository(UserStats(hints = 3, streaks = 5, coins = 100, lastPlayedDate = lastPlayed))
        val useCase = UpdateStreakUseCase(repo, fixedClock, TimeZone.UTC)

        useCase()

        assertEquals(6, repo.statsFlow.value.streaks)
    }

    @Test
    fun gapOfTwoDaysResetsStreak() = runTest {
        val lastPlayed = Instant.parse("2025-12-30T10:00:00Z").toEpochMilliseconds()
        val repo = FakeUserStatsRepository(UserStats(hints = 3, streaks = 5, coins = 100, lastPlayedDate = lastPlayed))
        val useCase = UpdateStreakUseCase(repo, fixedClock, TimeZone.UTC)

        useCase()

        assertEquals(1, repo.statsFlow.value.streaks)
    }
}
