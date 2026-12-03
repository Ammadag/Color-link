package com.example.colorlink.data.repository

import com.example.colorlink.data.assets.LevelAssetReader
import com.example.colorlink.domain.model.LevelProgress
import com.example.colorlink.domain.repository.ProgressRepository
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

class FakeLevelAssetReader(
    private val packs: Map<String, String>
) : LevelAssetReader {
    var readCount = 0

    override suspend fun readPack(packId: String): String {
        readCount++
        return packs[packId] ?: "{ \"packId\": \"$packId\", \"levels\": [] }"
    }
}

class FakeProgressRepoForTest : ProgressRepository {
    override suspend fun saveLevelProgress(progress: LevelProgress) {}
    override suspend fun getLevelProgress(levelId: String): LevelProgress? = null
    override suspend fun getAllProgress(): List<LevelProgress> = emptyList()
}

class LevelRepositoryImplTest {

    private val json = Json { ignoreUnknownKeys = true }
    private val progressRepo = FakeProgressRepoForTest()
    private val sampleJson = """
        {
          "packId": "warmup",
          "levels": [
            {
              "id": "w1",
              "number": 1,
              "difficulty": "EASY",
              "gridSize": { "rows": 5, "columns": 5 },
              "pairs": [
                {
                  "id": "p1",
                  "color": "Red",
                  "start": { "row": 0, "col": 0 },
                  "end": { "row": 0, "col": 4 }
                }
              ]
            }
          ]
        }
    """.trimIndent()

    @Test
    fun parsesPackIntoDomainLevels() = runTest {
        val reader = FakeLevelAssetReader(mapOf("warmup" to sampleJson))
        val repo = LevelRepositoryImpl(reader, json, progressRepo)

        val levels = repo.getLevelsByPack("warmup")

        assertEquals(1, levels.size)
        assertEquals("w1", levels[0].id)
        assertEquals(1, levels[0].number)
    }

    @Test
    fun getLevelById() = runTest {
        val reader = FakeLevelAssetReader(mapOf("warmup" to sampleJson))
        val repo = LevelRepositoryImpl(reader, json, progressRepo)

        val level = repo.getLevel("w1")

        assertEquals("w1", level.id)
        assertEquals(1, level.number)
    }

    @Test
    fun unknownPackReturnsEmptyList() = runTest {
        val reader = FakeLevelAssetReader(emptyMap())
        val repo = LevelRepositoryImpl(reader, json, progressRepo)

        val levels = repo.getLevelsByPack("unknown")

        assertEquals(0, levels.size)
    }

    @Test
    fun secondCallUsesCache() = runTest {
        val reader = FakeLevelAssetReader(mapOf("warmup" to sampleJson))
        val repo = LevelRepositoryImpl(reader, json, progressRepo)

        repo.getLevelsByPack("warmup")
        repo.getLevelsByPack("warmup")

        assertEquals(1, reader.readCount)
    }

    @Test
    fun getDailyLevelByDateMatchesRequestedDate() = runTest {
        val sampleDailyJson = """
            {
              "packId": "daily",
              "startDate": "2027-01-01",
              "levels": [
                { "id": "daily_0001", "number": 1, "date": "2027-01-01", "gridSize": { "rows": 6, "columns": 6 }, "pairs": [] },
                { "id": "daily_0002", "number": 2, "date": "2027-01-02", "gridSize": { "rows": 6, "columns": 6 }, "pairs": [] },
                { "id": "daily_0003", "number": 3, "date": "2027-01-03", "gridSize": { "rows": 6, "columns": 6 }, "pairs": [] }
              ]
            }
        """.trimIndent()
        val reader = FakeLevelAssetReader(mapOf("daily" to sampleDailyJson))
        val repo = LevelRepositoryImpl(reader, json, progressRepo)

        // 2027-01-01 epoch day is 20819
        val level1 = repo.getDailyLevel(20819L)
        assertEquals("daily_0001", level1.id)

        val level2 = repo.getDailyLevel(20820L)
        assertEquals("daily_0002", level2.id)

        val level3 = repo.getDailyLevel(20821L)
        assertEquals("daily_0003", level3.id)
    }
}
