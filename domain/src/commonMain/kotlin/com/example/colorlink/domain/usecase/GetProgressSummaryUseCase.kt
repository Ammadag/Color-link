package com.example.colorlink.domain.usecase

import com.example.colorlink.domain.repository.ProgressRepository

data class ProgressSummary(
    val totalStars: Int
)

class GetProgressSummaryUseCase(
    private val progressRepository: ProgressRepository
) {
    suspend operator fun invoke(): ProgressSummary {
        val allProgress = progressRepository.getAllProgress()
        val totalStars = allProgress.filter { it.isCompleted }.sumOf { it.stars }

        return ProgressSummary(
            totalStars = totalStars
        )
    }
}
