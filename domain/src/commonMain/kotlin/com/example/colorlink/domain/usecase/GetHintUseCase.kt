package com.example.colorlink.domain.usecase

import com.example.colorlink.domain.model.ColorPath
import com.example.colorlink.domain.model.Level

class GetHintUseCase {
    operator fun invoke(level: Level, currentPaths: List<ColorPath>): ColorPath? {
        val completedColors = currentPaths.filter { it.isCompleted }.map { it.color }.toSet()

        // 1. First color the player has not completed
        val uncompletedSolution = level.solutions.find { it.color !in completedColors }
        if (uncompletedSolution != null) {
            return uncompletedSolution
        }

        // 2. Only if every color is completed (board still not full)
        // return the first solution path whose cells differ from the player's
        return level.solutions.find { solPath ->
            val userPath = currentPaths.find { it.color == solPath.color }
            userPath?.cells != solPath.cells
        }
    }
}
