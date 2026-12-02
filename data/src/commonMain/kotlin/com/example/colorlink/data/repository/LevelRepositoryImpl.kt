package com.example.colorlink.data.repository

import com.example.colorlink.data.assets.LevelAssetReader
import com.example.colorlink.data.mapper.toDomain
import com.example.colorlink.data.model.LevelPackDto
import com.example.colorlink.domain.model.Level
import com.example.colorlink.domain.repository.LevelRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json

class LevelRepositoryImpl(
    private val assetReader: LevelAssetReader,
    private val json: Json
) : LevelRepository {

    private val cache = mutableMapOf<String, List<Level>>()
    private val mutex = Mutex()

    override suspend fun getLevel(levelId: String): Level {
        val levels = PACK_IDS.flatMap { getLevelsByPack(it) }

        val level = if (levelId.startsWith("level_")) {
            val number = levelId.removePrefix("level_").toIntOrNull()
            levels.find { it.number == number }
        } else {
            levels.find { it.id == levelId }
        }

        return level ?: throw NoSuchElementException("Level $levelId not found")
    }

    override suspend fun getLevelsByPack(packId: String): List<Level> = mutex.withLock {
        cache[packId]?.let { return@withLock it }
        val loaded = loadPack(packId)
        if (loaded.isNotEmpty()) cache[packId] = loaded // never cache failures
        loaded
    }

    private suspend fun loadPack(packId: String): List<Level> = withContext(Dispatchers.IO) {
        try {
            json.decodeFromString<LevelPackDto>(assetReader.readPack(packId)).levels.map { it.toDomain() }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            emptyList()
        }
    }

    private companion object {
        val PACK_IDS = listOf("classic", "easy", "medium", "hard")
    }
}
