package com.example.colorlink.data.repository

import com.example.colorlink.data.assets.LevelAssetReader
import com.example.colorlink.data.mapper.toDomain
import com.example.colorlink.data.model.LevelPackDto
import com.example.colorlink.domain.model.Level
import com.example.colorlink.domain.model.LevelPack
import com.example.colorlink.domain.repository.LevelRepository
import com.example.colorlink.domain.repository.ProgressRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json

class LevelRepositoryImpl(
    private val assetReader: LevelAssetReader,
    private val json: Json,
    private val progressRepository: ProgressRepository
) : LevelRepository {

    private val cache = mutableMapOf<String, List<Level>>()
    private val dtoListCache = mutableMapOf<String, LevelPackDto>()
    private val mutex = Mutex()

    override suspend fun getPackIds(): List<String> = PACK_IDS

    override suspend fun getPacks(): List<LevelPack> {
        val allProgress = progressRepository.getAllProgress().associateBy { it.levelId }
        val packs = mutableListOf<LevelPack>()
        for (packId in PACK_IDS) {
            val dto = loadPackDto(packId) ?: continue
            val unlockAfter = dto.unlockAfter
            val isUnlocked = if (unlockAfter == null) {
                true
            } else {
                val prevLevels = getLevelsByPack(unlockAfter)
                val completedCount = prevLevels.count { level ->
                    allProgress[level.id]?.isCompleted == true
                }
                completedCount >= PACK_UNLOCK_THRESHOLD
            }
            packs.add(
                LevelPack(
                    id = dto.packId,
                    title = dto.title ?: dto.packId.replaceFirstChar { it.uppercase() },
                    unlockAfter = unlockAfter,
                    isUnlocked = isUnlocked
                )
            )
        }
        return packs
    }

    override suspend fun getLevel(levelId: String): Level {
        val levels = PACK_IDS.flatMap { getLevelsByPack(it) }
        val level = levels.find { it.id == levelId }
        if (level != null) return level

        if (levelId.startsWith("daily_")) {
            val dateStr = levelId.removePrefix("daily_")
            val parts = dateStr.split("-")
            if (parts.size == 3 && levels.isNotEmpty()) {
                val year = parts[0].toIntOrNull() ?: 2026
                val month = parts[1].toIntOrNull() ?: 1
                val day = parts[2].toIntOrNull() ?: 1
                val seed = year * 10000 + month * 100 + day
                val index = (seed % levels.size + levels.size) % levels.size
                return levels[index].copy(id = levelId, number = day)
            }
        }

        throw NoSuchElementException("Level $levelId not found")
    }

    override suspend fun getLevelsByPack(packId: String): List<Level> = mutex.withLock {
        cache[packId]?.let { return@withLock it }
        val loaded = loadPack(packId)
        if (loaded.isNotEmpty()) cache[packId] = loaded // never cache failures
        loaded
    }

    private suspend fun loadPackDto(packId: String): LevelPackDto? = withContext(Dispatchers.IO) {
        dtoListCache[packId]?.let { return@withContext it }
        try {
            val dto = json.decodeFromString<LevelPackDto>(assetReader.readPack(packId))
            dtoListCache[packId] = dto
            dto
        } catch (e: Exception) {
            null
        }
    }

    private suspend fun loadPack(packId: String): List<Level> = withContext(Dispatchers.IO) {
        try {
            val dto = loadPackDto(packId)
            dto?.levels?.map { it.toDomain(packId) } ?: emptyList()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            emptyList()
        }
    }

    private companion object {
        val PACK_IDS = listOf("warmup", "easy", "medium", "hard", "expert", "master")
        const val PACK_UNLOCK_THRESHOLD = 15
    }
}
