package com.example.colorlink.domain.usecase

import com.example.colorlink.domain.model.LevelPack
import com.example.colorlink.domain.repository.LevelRepository
import com.example.colorlink.domain.repository.ProgressRepository

class GetPacksWithUnlockStateUseCase(
    private val levelRepository: LevelRepository,
    private val progressRepository: ProgressRepository
) {
    suspend operator fun invoke(): List<LevelPack> {
        val packs = levelRepository.getPacks()
        val allProgress = progressRepository.getAllProgress().associateBy { it.levelId }

        return packs.map { pack ->
            val unlockAfter = pack.unlockAfter
            val isUnlocked = if (unlockAfter == null) {
                true
            } else {
                val prevLevels = levelRepository.getLevelsByPack(unlockAfter)
                val completedCount = prevLevels.count { level ->
                    allProgress[level.id]?.isCompleted == true
                }
                completedCount >= PACK_UNLOCK_THRESHOLD
            }
            pack.copy(isUnlocked = isUnlocked)
        }
    }

    companion object {
        const val PACK_UNLOCK_THRESHOLD = 15
    }
}
