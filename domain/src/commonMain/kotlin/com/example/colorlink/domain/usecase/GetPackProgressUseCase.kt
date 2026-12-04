package com.example.colorlink.domain.usecase

import com.example.colorlink.domain.repository.LevelRepository
import com.example.colorlink.domain.repository.ProgressRepository

data class PackProgress(
    val solved: Int,
    val total: Int,
    val stars: Int,
    val isComplete: Boolean
)

class GetPackProgressUseCase(
    private val levelRepository: LevelRepository,
    private val progressRepository: ProgressRepository
) {
    suspend operator fun invoke(packId: String): PackProgress {
        val levels = levelRepository.getLevelsByPack(packId)
        val allProgress = progressRepository.getAllProgress().associateBy { it.levelId }

        val solved = levels.count { allProgress[it.id]?.isCompleted == true }
        val stars = levels.sumOf { allProgress[it.id]?.stars ?: 0 }
        val total = levels.size
        val isComplete = total > 0 && solved == total

        return PackProgress(solved, total, stars, isComplete)
    }
}
