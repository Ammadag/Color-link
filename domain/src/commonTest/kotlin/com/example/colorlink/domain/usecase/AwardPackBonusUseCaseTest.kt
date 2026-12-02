package com.example.colorlink.domain.usecase

import com.example.colorlink.domain.fakes.FakeUserStatsRepository
import com.example.colorlink.domain.model.Level
import com.example.colorlink.domain.model.UserStats
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class AwardPackBonusUseCaseTest {

    @Test
    fun fullyCompletedPackAwardsFiftyCoinsOnce() = runTest {
        val l1 = Level("l1", packId = "pack1", number = 1, rows = 2, columns = 2, dots = emptyList())
        val levelRepo = FakeLevelRepositoryForNav(mapOf("pack1" to listOf(l1)))
        val progressRepo = FakeProgressRepository()
        progressRepo.saveLevelProgress(com.example.colorlink.domain.model.LevelProgress("l1", isCompleted = true, bestMoves = 5, stars = 3, completedAtMillis = 0))
        val userStatsRepo = FakeUserStatsRepository(UserStats(hints = 3, streaks = 0, coins = 0))

        val useCase = AwardPackBonusUseCase(levelRepo, progressRepo, userStatsRepo)

        val firstCall = useCase("pack1")
        assertEquals(50, firstCall)
        assertEquals(50, userStatsRepo.statsFlow.value.coins)

        val secondCall = useCase("pack1")
        assertEquals(0, secondCall)
    }
}
