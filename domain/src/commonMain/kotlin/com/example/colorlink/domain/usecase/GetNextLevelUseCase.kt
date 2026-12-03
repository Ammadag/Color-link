package com.example.colorlink.domain.usecase

import com.example.colorlink.domain.model.Level
import com.example.colorlink.domain.repository.LevelRepository

class GetNextLevelUseCase(
    private val levelRepository: LevelRepository
) {
    suspend operator fun invoke(current: Level): String? {
        if (current.packId == "daily") return null
        val packLevels = levelRepository.getLevelsByPack(current.packId)
        val nextLevel = packLevels.find { it.number == current.number + 1 }
        return nextLevel?.id
    }
}
