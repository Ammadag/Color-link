package com.example.colorlink.domain.usecase

import com.example.colorlink.domain.model.Level
import com.example.colorlink.domain.model.LevelPack
import com.example.colorlink.domain.repository.LevelRepository
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class FakeLevelRepositoryForNav(
    private val packs: Map<String, List<Level>>
) : LevelRepository {
    override suspend fun getLevel(levelId: String): Level {
        return packs.values.flatten().find { it.id == levelId }
            ?: throw NoSuchElementException("Level $levelId not found")
    }

    override suspend fun getLevelsByPack(packId: String): List<Level> {
        return packs[packId] ?: emptyList()
    }

    override suspend fun getPackIds(): List<String> = packs.keys.toList()

    override suspend fun getPacks(): List<LevelPack> {
        return getPackIds().map { LevelPack(it, it) }
    }

    override suspend fun getDailyLevel(epochDay: Long): Level {
        return packs.values.flatten().firstOrNull { it.packId == "daily" } ?: packs.values.flatten().first()
    }
}

class GetNextLevelUseCaseTest {

    private val level1 = Level(id = "c1", packId = "classic", number = 1, rows = 5, columns = 5, dots = emptyList())
    private val level2 = Level(id = "c2", packId = "classic", number = 2, rows = 5, columns = 5, dots = emptyList())
    private val easy1 = Level(id = "e1", packId = "easy", number = 1, rows = 5, columns = 5, dots = emptyList())

    private val repo = FakeLevelRepositoryForNav(
        mapOf(
            "classic" to listOf(level1, level2),
            "easy" to listOf(easy1)
        )
    )
    private val useCase = GetNextLevelUseCase(repo)

    @Test
    fun middleLevelReturnsNextInSamePack() = runTest {
        val nextId = useCase(level1)
        assertEquals("c2", nextId)
    }

    @Test
    fun lastLevelInPackReturnsNull() = runTest {
        val nextId = useCase(level2)
        assertNull(nextId)
    }

    @Test
    fun neverCrossesPacks() = runTest {
        val nextId = useCase(level2)
        assertNull(nextId)
    }
}
