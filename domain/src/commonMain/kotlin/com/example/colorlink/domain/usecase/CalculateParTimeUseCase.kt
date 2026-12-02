package com.example.colorlink.domain.usecase

import com.example.colorlink.domain.model.Level

class CalculateParTimeUseCase {
    operator fun invoke(level: Level): Int {
        if (level.parSeconds != null) return level.parSeconds
        val pairs = level.dots.map { it.color }.distinct().size
        return level.rows * level.columns * SECONDS_PER_CELL + pairs * SECONDS_PER_PAIR
    }

    companion object {
        const val SECONDS_PER_CELL = 1
        const val SECONDS_PER_PAIR = 3
    }
}
