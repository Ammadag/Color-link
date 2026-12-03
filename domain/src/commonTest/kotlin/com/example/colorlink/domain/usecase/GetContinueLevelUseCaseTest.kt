package com.example.colorlink.domain.usecase

import com.example.colorlink.domain.model.Level
import com.example.colorlink.domain.model.LevelProgress
import com.example.colorlink.domain.repository.ProgressRepository
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class FakeProgressRepoForContinue : ProgressRepository {
    private val map = mutableMapOf<String, LevelProgress>()

    fun markCompleted(levelId: String) {
        map[levelId] = LevelProgress(levelId, isCompleted = true, bestMoves = 10, stars = 3, completedAtMillis = 0)
    }

    override suspend fun saveLevelProgress(progress: LevelProgress) {
        map[progress.levelId] = progress
    }

    override suspend fun getLevelProgress(levelId: String): LevelProgress? {
        return map[levelId]
    }

    override suspend fun getAllProgress(): List<LevelProgress> {
        return map.values.toList()
    }
}

class GetContinueLevelUseCaseTest {

    private val c1 = Level(id = "c1", packId = "classic", number = 1, rows = 5, columns = 5, dots = emptyList())
    private val c2 = Level(id = "c2", packId = "classic", number = 2, rows = 5, columns = 5, dots = emptyList())
    private val e1 = Level(id = "e1", packId = "easy", number = 1, rows = 5, columns = 5, dots = emptyList())

    private val levelRepo = FakeLevelRepositoryForNav(
        linkedMapOf(
            "classic" to listOf(c1, c2),
            "easy" to listOf(e1)
        )
    )

    @Test
    fun noProgressReturnsFirstLevelOfFirstPack() = runTest {
        val progressRepo = FakeProgressRepoForContinue()
        val getPacksUseCase = GetPacksWithUnlockStateUseCase(levelRepo, progressRepo)
        val useCase = GetContinueLevelUseCase(levelRepo, getPacksUseCase, progressRepo)

        val result = useCase()
        assertEquals("c1", result?.id)
    }

    @Test
    fun firstLevelDoneReturnsSecondLevel() = runTest {
        val progressRepo = FakeProgressRepoForContinue()
        progressRepo.markCompleted("c1")
        val getPacksUseCase = GetPacksWithUnlockStateUseCase(levelRepo, progressRepo)
        val useCase = GetContinueLevelUseCase(levelRepo, getPacksUseCase, progressRepo)

        val result = useCase()
        assertEquals("c2", result?.id)
    }

    @Test
    fun firstPackFullyDoneReturnsFirstLevelOfSecondPack() = runTest {
        val progressRepo = FakeProgressRepoForContinue()
        progressRepo.markCompleted("c1")
        progressRepo.markCompleted("c2")
        val getPacksUseCase = GetPacksWithUnlockStateUseCase(levelRepo, progressRepo)
        val useCase = GetContinueLevelUseCase(levelRepo, getPacksUseCase, progressRepo)

        val result = useCase()
        assertEquals("e1", result?.id)
    }

    @Test
    fun allDoneReturnsNull() = runTest {
        val progressRepo = FakeProgressRepoForContinue()
        progressRepo.markCompleted("c1")
        progressRepo.markCompleted("c2")
        progressRepo.markCompleted("e1")
        val getPacksUseCase = GetPacksWithUnlockStateUseCase(levelRepo, progressRepo)
        val useCase = GetContinueLevelUseCase(levelRepo, getPacksUseCase, progressRepo)

        val result = useCase()
        assertNull(result)
    }
}
