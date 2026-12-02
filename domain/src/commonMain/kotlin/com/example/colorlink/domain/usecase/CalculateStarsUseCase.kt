package com.example.colorlink.domain.usecase

import com.example.colorlink.domain.model.Level

data class StarResult(
    val stars: Int,
    val perfect: Boolean,
    val fast: Boolean
)

class CalculateStarsUseCase(
    private val calculateParTimeUseCase: CalculateParTimeUseCase = CalculateParTimeUseCase()
) {
    operator fun invoke(level: Level, moves: Int, seconds: Int): StarResult {
        val pairs = level.dots.map { it.color }.distinct().size
        val parSeconds = calculateParTimeUseCase(level)

        val perfect = moves <= pairs
        val fast = seconds <= parSeconds

        val stars = 1 + (if (perfect) 1 else 0) + (if (fast) 1 else 0)
        return StarResult(
            stars = stars,
            perfect = perfect,
            fast = fast
        )
    }
}
