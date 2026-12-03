package com.example.colorlink.domain.usecase

import com.example.colorlink.domain.model.BoardPosition
import com.example.colorlink.domain.model.ColorPath
import com.example.colorlink.domain.model.Level

class GetHintUseCase {
    operator fun invoke(level: Level, currentPaths: List<ColorPath>): ColorPath? {
        val completedUserPaths = currentPaths.filter { it.isCompleted }

        // 1. A completed player path that differs from the solution is definitely wrong -> hint that color first.
        val wrongCompletedSolution = level.solutions.find { solPath ->
            val userPath = completedUserPaths.find { it.color == solPath.color }
            userPath != null && !isPathMatching(userPath.cells, solPath.cells)
        }
        if (wrongCompletedSolution != null) {
            return wrongCompletedSolution
        }

        // 2. Otherwise the first uncompleted color.
        val completedColors = completedUserPaths.map { it.color }.toSet()
        val uncompletedSolution = level.solutions.find { it.color !in completedColors }
        if (uncompletedSolution != null) {
            return uncompletedSolution
        }

        // 3. If all colors are completed but board is still not full, return first differing path
        return level.solutions.find { solPath ->
            val userPath = currentPaths.find { it.color == solPath.color }
            userPath == null || !isPathMatching(userPath.cells, solPath.cells)
        }
    }

    private fun isPathMatching(userCells: List<BoardPosition>, solCells: List<BoardPosition>): Boolean {
        return userCells == solCells || userCells == solCells.reversed()
    }
}
