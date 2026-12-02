package com.example.colorlink.domain.usecase

import com.example.colorlink.domain.repository.ProgressRepository
import com.example.colorlink.domain.repository.UserStatsRepository
import kotlinx.coroutines.flow.first

class UpdateLinkIqUseCase(
    private val userStatsRepository: UserStatsRepository,
    private val progressRepository: ProgressRepository
) {
    suspend operator fun invoke(levelId: String, score: Int, difficulty: Int): Double {
        val previousProgress = progressRepository.getLevelProgress(levelId)
        if (previousProgress?.isCompleted == true) {
            return 0.0 // Replay, no change
        }

        val stats = userStatsRepository.getUserStats().first()
        val currentIq = stats.linkIq

        val performance = difficulty + (score - 70) * 0.5
        val delta = (0.15 * (performance - currentIq)).coerceIn(-3.0, 8.0)
        val newIq = (currentIq + delta).coerceIn(70.0, 160.0)

        userStatsRepository.updateLinkIq(newIq)
        return newIq - currentIq
    }
}
