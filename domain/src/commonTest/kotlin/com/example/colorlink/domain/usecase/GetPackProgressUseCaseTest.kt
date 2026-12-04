package com.example.colorlink.domain.usecase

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

class FakeLevelRepoForPackProgress(private val levels: List<Level>) : LevelRepository {
    override suspend fun getLevel(levelId: String): Level = levels.first { it.id == levelId }
    override suspend fun getLevelsByPack(packId: String): List<Level> = levels.filter { it.packId == packId }
    override suspend fun getPackIds(): List<String> = listOf("warmup")
    override suspend fun getPacks(): List<LevelPack> = listOf(LevelPack("warmup", "Warm-up"))
    override suspend fun getDailyLevel(epochDay: Long): Level = levels.first()
}

class FakeProgressRepoForPackProgress : ProgressRepository {
    private val map = mutableMapOf<String, LevelProgress>()
    override suspend fun saveLevelProgress(progress: LevelProgress) { map[progress.levelId] = progress }
    override suspend fun getLevelProgress(levelId: String): LevelProgress? = map[levelId]
    override suspend fun getAllProgress(): List<LevelProgress> = map.values.toList()
}

class GetPackProgressUseCaseTest {

    private val level1 = Level("w1", "warmup", 1, 5, 5, emptyList())
    private val level2 = Level("w2", "warmup", 2, 5, 5, emptyList())
    private val levelRepo = FakeLevelRepoForPackProgress(listOf(level1, level2))
    private val progressRepo = FakeProgressRepoForPackProgress()
    private val useCase = GetPackProgressUseCase(levelRepo, progressRepo)

    @Test
    fun calculatesSolvedTotalStarsAndCompletionCorrectly() = runTest {
        var progress = useCase("warmup")
        assertEquals(0, progress.solved)
        assertEquals(2, progress.total)
        assertEquals(0, progress.stars)
        assertFalse(progress.isComplete)

        progressRepo.saveLevelProgress(LevelProgress("w1", isCompleted = true, bestMoves = 5, stars = 3, completedAtMillis = 1000L))

        progress = useCase("warmup")
        assertEquals(1, progress.solved)
        assertEquals(2, progress.total)
        assertEquals(3, progress.stars)
        assertFalse(progress.isComplete)

        progressRepo.saveLevelProgress(LevelProgress("w2", isCompleted = true, bestMoves = 5, stars = 2, completedAtMillis = 1000L))

        progress = useCase("warmup")
        assertEquals(2, progress.solved)
        assertEquals(2, progress.total)
        assertEquals(5, progress.stars)
        assertTrue(progress.isComplete)
    }
}
