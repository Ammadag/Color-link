package com.example.colorlink.domain.usecase

import com.example.colorlink.domain.fakes.FakeUserStatsRepository
import com.example.colorlink.domain.fakes.FixedClock
import com.example.colorlink.domain.model.Level
import com.example.colorlink.domain.model.LevelProgress
import com.example.colorlink.domain.repository.LevelRepository
import com.example.colorlink.domain.repository.ProgressRepository
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals

class FakeProgressRepoForAward : ProgressRepository {
    private val map = mutableMapOf<String, LevelProgress>()
    override suspend fun saveLevelProgress(progress: LevelProgress) { map[progress.levelId] = progress }
    override suspend fun getLevelProgress(levelId: String): LevelProgress? = map[levelId]
    override suspend fun getAllProgress(): List<LevelProgress> = map.values.toList()
}

class AwardDailyPuzzleUseCaseTest {

    private val dailyLevel = Level(id = "daily_0001", packId = "daily", number = 1, rows = 6, columns = 6, dots = emptyList())
    private val otherDailyLevel = Level(id = "daily_0002", packId = "daily", number = 2, rows = 6, columns = 6, dots = emptyList())

    private val levelRepo = object : LevelRepository {
        override suspend fun getLevel(levelId: String): Level = dailyLevel
        override suspend fun getLevelsByPack(packId: String): List<Level> = listOf(dailyLevel, otherDailyLevel)
        override suspend fun getPackIds(): List<String> = emptyList()
        override suspend fun getPacks(): List<com.example.colorlink.domain.model.LevelPack> = emptyList()
        override suspend fun getDailyLevel(epochDay: Long): Level = dailyLevel
    }

    private val progressRepo = FakeProgressRepoForAward()
    private val userStatsRepo = FakeUserStatsRepository()
    private val clock = FixedClock()
    private val timeZone = TimeZone.UTC

    private val getDailyPuzzleUseCase = GetDailyPuzzleUseCase(levelRepo, progressRepo, clock, timeZone)
    private val updateStreakUseCase = UpdateStreakUseCase(userStatsRepo, clock, timeZone)
    private val useCase = AwardDailyPuzzleUseCase(getDailyPuzzleUseCase, userStatsRepo, updateStreakUseCase)

    @Test
    fun todaysDailyFirstSolveAwardsCoinsAndUpdatesStreak() = runTest {
        val initialCoins = userStatsRepo.statsFlow.value.coins

        val awarded = useCase("daily_0001")

        assertEquals(30, awarded)
        assertEquals(initialCoins + 30, userStatsRepo.statsFlow.value.coins)
        assertEquals(1, userStatsRepo.statsFlow.value.streaks)
    }

    @Test
    fun secondSolveSameDayAwardsZero() = runTest {
        useCase("daily_0001")
        progressRepo.saveLevelProgress(LevelProgress("daily_0001", isCompleted = true, bestMoves = 5, stars = 3, completedAtMillis = 1000L))

        val coinsBefore = userStatsRepo.statsFlow.value.coins
        val streakBefore = userStatsRepo.statsFlow.value.streaks

        val awarded = useCase("daily_0001")

        assertEquals(0, awarded)
        assertEquals(coinsBefore, userStatsRepo.statsFlow.value.coins)
        assertEquals(streakBefore, userStatsRepo.statsFlow.value.streaks)
    }

    @Test
    fun anotherDailyIdAwardsZeroAndStreakUnchanged() = runTest {
        val coinsBefore = userStatsRepo.statsFlow.value.coins
        val streakBefore = userStatsRepo.statsFlow.value.streaks

        val awarded = useCase("daily_0002")

        assertEquals(0, awarded)
        assertEquals(coinsBefore, userStatsRepo.statsFlow.value.coins)
        assertEquals(streakBefore, userStatsRepo.statsFlow.value.streaks)
    }
}
