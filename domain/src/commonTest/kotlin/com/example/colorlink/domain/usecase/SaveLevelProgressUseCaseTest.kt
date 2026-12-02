package com.example.colorlink.domain.usecase

import com.example.colorlink.domain.model.LevelProgress
import com.example.colorlink.domain.repository.ProgressRepository
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.Clock
import kotlinx.datetime.Instant
import kotlin.test.Test
import kotlin.test.assertEquals

class FakeProgressRepository : ProgressRepository {
    private val map = mutableMapOf<String, LevelProgress>()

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

class SaveLevelProgressUseCaseTest {

    private val fixedClock = object : Clock {
        override fun now(): Instant = Instant.parse("2026-01-02T01:00:00Z")
    }

    @Test
    fun firstCompletionSavesMovesAndStars() = runTest {
        val repo = FakeProgressRepository()
        val useCase = SaveLevelProgressUseCase(repo, fixedClock)

        val resultMoves = useCase(levelId = "level_1", moves = 10, stars = 3)

        assertEquals(10, resultMoves)
        val saved = repo.getLevelProgress("level_1")
        assertEquals(10, saved?.bestMoves)
        assertEquals(3, saved?.stars)
    }

    @Test
    fun worseReplayKeepsBestStarsAndMoves() = runTest {
        val repo = FakeProgressRepository()
        val useCase = SaveLevelProgressUseCase(repo, fixedClock)

        useCase(levelId = "level_1", moves = 10, stars = 3)
        val resultMoves = useCase(levelId = "level_1", moves = 15, stars = 1)

        assertEquals(10, resultMoves)
        val saved = repo.getLevelProgress("level_1")
        assertEquals(10, saved?.bestMoves)
        assertEquals(3, saved?.stars)
    }

    @Test
    fun betterReplayUpdatesBestMoves() = runTest {
        val repo = FakeProgressRepository()
        val useCase = SaveLevelProgressUseCase(repo, fixedClock)

        useCase(levelId = "level_1", moves = 15, stars = 2)
        val resultMoves = useCase(levelId = "level_1", moves = 8, stars = 3)

        assertEquals(8, resultMoves)
        val saved = repo.getLevelProgress("level_1")
        assertEquals(8, saved?.bestMoves)
        assertEquals(3, saved?.stars)
    }
}
