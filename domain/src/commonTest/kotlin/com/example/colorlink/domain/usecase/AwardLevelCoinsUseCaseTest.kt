package com.example.colorlink.domain.usecase

import com.example.colorlink.domain.fakes.FakeUserStatsRepository
import com.example.colorlink.domain.model.UserStats
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class AwardLevelCoinsUseCaseTest {

    @Test
    fun firstCompletionAwardsBasePlusStarCoins() = runTest {
        val userStatsRepo = FakeUserStatsRepository(UserStats(hints = 3, streaks = 0, coins = 0))
        val progressRepo = FakeProgressRepository()

        val useCase = AwardLevelCoinsUseCase(userStatsRepo, progressRepo)
        val coins = useCase("l1", stars = 3)

        assertEquals(25, coins)
        assertEquals(25, userStatsRepo.statsFlow.value.coins)
    }

    @Test
    fun replayOnlyAwardsNewStarCoins() = runTest {
        val userStatsRepo = FakeUserStatsRepository(UserStats(hints = 3, streaks = 0, coins = 25))
        val progressRepo = FakeProgressRepository()
        progressRepo.saveLevelProgress(com.example.colorlink.domain.model.LevelProgress("l1", isCompleted = true, bestMoves = 10, stars = 1, completedAtMillis = 0))

        val useCase = AwardLevelCoinsUseCase(userStatsRepo, progressRepo)
        val coins = useCase("l1", stars = 3)

        assertEquals(10, coins)
        assertEquals(35, userStatsRepo.statsFlow.value.coins)
    }
}
