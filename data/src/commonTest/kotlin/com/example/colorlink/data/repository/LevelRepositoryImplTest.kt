package com.example.colorlink.data.repository

import com.example.colorlink.data.assets.LevelAssetReader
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

class LevelRepositoryImplTest {

    private val json = Json { ignoreUnknownKeys = true }
    private val sampleJson = """
        {
          "packId": "classic",
          "levels": [
            {
              "id": "c1",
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
        val reader = FakeLevelAssetReader(mapOf("classic" to sampleJson))
        val repo = LevelRepositoryImpl(reader, json)

        val levels = repo.getLevelsByPack("classic")

        assertEquals(1, levels.size)
        assertEquals("c1", levels[0].id)
        assertEquals(1, levels[0].number)
    }

    @Test
    fun getLevelByNumberPrefix() = runTest {
        val reader = FakeLevelAssetReader(mapOf("classic" to sampleJson))
        val repo = LevelRepositoryImpl(reader, json)

        val level = repo.getLevel("level_1")

        assertEquals("c1", level.id)
        assertEquals(1, level.number)
    }

    @Test
    fun unknownPackReturnsEmptyList() = runTest {
        val reader = FakeLevelAssetReader(emptyMap())
        val repo = LevelRepositoryImpl(reader, json)

        val levels = repo.getLevelsByPack("unknown")

        assertEquals(0, levels.size)
    }

    @Test
    fun secondCallUsesCache() = runTest {
        val reader = FakeLevelAssetReader(mapOf("classic" to sampleJson))
        val repo = LevelRepositoryImpl(reader, json)

        repo.getLevelsByPack("classic")
        repo.getLevelsByPack("classic")

        assertEquals(1, reader.readCount)
    }
}
