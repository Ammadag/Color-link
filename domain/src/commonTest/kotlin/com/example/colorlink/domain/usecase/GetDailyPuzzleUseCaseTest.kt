package com.example.colorlink.domain.usecase

import com.example.colorlink.domain.fakes.FixedClock
import com.example.colorlink.domain.model.Level
import com.example.colorlink.domain.model.LevelPack
import com.example.colorlink.domain.model.LevelProgress
import com.example.colorlink.domain.repository.LevelRepository
import com.example.colorlink.domain.repository.ProgressRepository
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class FakeDailyLevelRepository(private val dailyLevels: List<Level>) : LevelRepository {
    override suspend fun getLevel(levelId: String): Level = dailyLevels.first { it.id == levelId }
    override suspend fun getLevelsByPack(packId: String): List<Level> = if (packId == "daily") dailyLevels else emptyList()
    override suspend fun getPackIds(): List<String> = listOf("warmup")
    override suspend fun getPacks(): List<LevelPack> = emptyList()
    override suspend fun getDailyLevel(epochDay: Long): Level {
        val startEpochDay = 20819L
        val diff = epochDay - startEpochDay
        val index = (diff.rem(dailyLevels.size) + dailyLevels.size).rem(dailyLevels.size).toInt()
        return dailyLevels[index]
    }
}

class FakeProgressRepoForDaily : ProgressRepository {
    private val map = mutableMapOf<String, LevelProgress>()
    override suspend fun saveLevelProgress(progress: LevelProgress) { map[progress.levelId] = progress }
    override suspend fun getLevelProgress(levelId: String): LevelProgress? = map[levelId]
    override suspend fun getAllProgress(): List<LevelProgress> = map.values.toList()
}

class GetDailyPuzzleUseCaseTest {

    private val level1 = Level(id = "daily_0001", packId = "daily", number = 1, rows = 6, columns = 6, dots = emptyList())
    private val level2 = Level(id = "daily_0002", packId = "daily", number = 2, rows = 6, columns = 6, dots = emptyList())
    private val repo = FakeDailyLevelRepository(listOf(level1, level2))
    private val progressRepo = FakeProgressRepoForDaily()
    private val clock = FixedClock()

    private val useCase = GetDailyPuzzleUseCase(repo, progressRepo, clock)

    @Test
    fun sameDateReturnsSamePuzzle() = runTest {
        val res1 = useCase(epochDayOverride = 20819L)
        val res2 = useCase(epochDayOverride = 20819L)

        assertEquals("daily_0001", res1.level.id)
        assertEquals(res1.level.id, res2.level.id)
    }

    @Test
    fun dayIndexWrapsCorrectly() = runTest {
        // Start date 2027-01-01 = epoch day 20819 (index 0)
        val res0 = useCase(epochDayOverride = 20819L)
        assertEquals("daily_0001", res0.level.id)

        // Day +1 -> index 1
        val res1 = useCase(epochDayOverride = 20820L)
        assertEquals("daily_0002", res1.level.id)

        // Day +2 -> wraps to index 0
        val res2 = useCase(epochDayOverride = 20821L)
        assertEquals("daily_0001", res2.level.id)

        // Day before start date (-1) -> wraps to index 1
        val resPrev = useCase(epochDayOverride = 20818L)
        assertEquals("daily_0002", resPrev.level.id)
    }

    @Test
    fun returnsSolvedStatus() = runTest {
        val resBefore = useCase(epochDayOverride = 20819L)
        assertFalse(resBefore.isSolved)

        progressRepo.saveLevelProgress(LevelProgress("daily_0001", isCompleted = true, bestMoves = 5, stars = 3, completedAtMillis = 1000L))

        val resAfter = useCase(epochDayOverride = 20819L)
        assertTrue(resAfter.isSolved)
    }
}
