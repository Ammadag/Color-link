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

class FakeLevelRepositoryForPacks(
    private val packs: List<LevelPack>,
    private val packLevels: Map<String, List<Level>>
) : LevelRepository {
    override suspend fun getLevel(levelId: String): Level = packLevels.values.flatten().first { it.id == levelId }
    override suspend fun getLevelsByPack(packId: String): List<Level> = packLevels[packId] ?: emptyList()
    override suspend fun getPackIds(): List<String> = packs.map { it.id }
    override suspend fun getPacks(): List<LevelPack> = packs
    override suspend fun getDailyLevel(epochDay: Long): Level = packLevels.values.flatten().first()
}

class FakeProgressRepoForPacks : ProgressRepository {
    private val map = mutableMapOf<String, LevelProgress>()
    override suspend fun saveLevelProgress(progress: LevelProgress) { map[progress.levelId] = progress }
    override suspend fun getLevelProgress(levelId: String): LevelProgress? = map[levelId]
    override suspend fun getAllProgress(): List<LevelProgress> = map.values.toList()
}

class GetPacksWithUnlockStateUseCaseTest {

    private val warmupPack = LevelPack("warmup", "Warm-up", unlockAfter = null)
    private val easyPack = LevelPack("easy", "Easy", unlockAfter = "warmup")

    private val warmupLevels = (1..20).map { Level(id = "w_$it", packId = "warmup", number = it, rows = 5, columns = 5, dots = emptyList()) }
    private val easyLevels = (1..10).map { Level(id = "e_$it", packId = "easy", number = it, rows = 6, columns = 6, dots = emptyList()) }

    private val repo = FakeLevelRepositoryForPacks(
        packs = listOf(warmupPack, easyPack),
        packLevels = mapOf("warmup" to warmupLevels, "easy" to easyLevels)
    )
    private val progressRepo = FakeProgressRepoForPacks()
    private val useCase = GetPacksWithUnlockStateUseCase(repo, progressRepo)

    @Test
    fun firstPackIsAlwaysUnlocked() = runTest {
        val packs = useCase()
        assertTrue(packs.first { it.id == "warmup" }.isUnlocked)
    }

    @Test
    fun secondPackLockedWhenUnder15Completed() = runTest {
        // Complete 14 levels of warmup
        for (i in 1..14) {
            progressRepo.saveLevelProgress(LevelProgress("w_$i", isCompleted = true, bestMoves = 5, stars = 3, completedAtMillis = 1000L))
        }

        val packs = useCase()
        assertFalse(packs.first { it.id == "easy" }.isUnlocked)
    }

    @Test
    fun secondPackUnlockedWhen15Completed() = runTest {
        // Complete 15 levels of warmup
        for (i in 1..15) {
            progressRepo.saveLevelProgress(LevelProgress("w_$i", isCompleted = true, bestMoves = 5, stars = 3, completedAtMillis = 1000L))
        }

        val packs = useCase()
        assertTrue(packs.first { it.id == "easy" }.isUnlocked)
    }
}
