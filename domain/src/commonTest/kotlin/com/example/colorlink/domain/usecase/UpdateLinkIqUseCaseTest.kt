package com.example.colorlink.domain.usecase

import com.example.colorlink.domain.fakes.FakeUserStatsRepository
import com.example.colorlink.domain.model.UserStats
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class UpdateLinkIqUseCaseTest {

    @Test
    fun replayDoesNotChangeIq() = runTest {
        val userStatsRepo = FakeUserStatsRepository(UserStats(hints = 3, streaks = 0, coins = 0, linkIq = 100.0))
        val progressRepo = FakeProgressRepository()
        progressRepo.saveLevelProgress(com.example.colorlink.domain.model.LevelProgress("l1", isCompleted = true, bestMoves = 5, stars = 3, completedAtMillis = 0))

        val useCase = UpdateLinkIqUseCase(userStatsRepo, progressRepo)
        val delta = useCase("l1", score = 100, difficulty = 85)

        assertEquals(0.0, delta)
        assertEquals(100.0, userStatsRepo.statsFlow.value.linkIq)
    }

    @Test
    fun newCompletionUpdatesIqWithinLimits() = runTest {
        val userStatsRepo = FakeUserStatsRepository(UserStats(hints = 3, streaks = 0, coins = 0, linkIq = 100.0))
        val progressRepo = FakeProgressRepository()

        val useCase = UpdateLinkIqUseCase(userStatsRepo, progressRepo)
        val delta = useCase("l1", score = 100, difficulty = 100)

        assertEquals(2.25, delta, 0.01)
        assertEquals(102.25, userStatsRepo.statsFlow.value.linkIq, 0.01)
    }
}
