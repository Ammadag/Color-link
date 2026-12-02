package com.example.colorlink.domain.usecase

import com.example.colorlink.domain.model.Level

class CalculateLevelDifficultyUseCase {
    operator fun invoke(level: Level): Int {
        val pairs = level.dots.map { it.color }.distinct().size
        return 70 + 3 * pairs + (level.rows * level.columns) / 5
    }
}
