package com.example.colorlink.domain.usecase

import com.example.colorlink.domain.model.Level
import com.example.colorlink.domain.repository.LevelRepository
import com.example.colorlink.domain.repository.ProgressRepository

class GetContinueLevelUseCase(
    private val levelRepository: LevelRepository,
    private val progressRepository: ProgressRepository
) {
    suspend operator fun invoke(): Level? {
        val packIds = levelRepository.getPackIds()
        for (packId in packIds) {
            val levels = levelRepository.getLevelsByPack(packId).sortedBy { it.number }
            for (level in levels) {
                val progress = progressRepository.getLevelProgress(level.id)
                if (progress?.isCompleted != true) {
                    return level
                }
            }
        }
        return null
    }
}
