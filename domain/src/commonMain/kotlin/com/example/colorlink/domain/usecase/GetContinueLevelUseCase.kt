package com.example.colorlink.domain.usecase

import com.example.colorlink.domain.model.Level
import com.example.colorlink.domain.repository.LevelRepository
import com.example.colorlink.domain.repository.ProgressRepository

class GetContinueLevelUseCase(
    private val levelRepository: LevelRepository,
    private val getPacksWithUnlockStateUseCase: GetPacksWithUnlockStateUseCase,
    private val progressRepository: ProgressRepository
) {
    suspend operator fun invoke(): Level? {
        val packs = getPacksWithUnlockStateUseCase().filter { it.isUnlocked }
        for (pack in packs) {
            val levels = levelRepository.getLevelsByPack(pack.id).sortedBy { it.number }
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
