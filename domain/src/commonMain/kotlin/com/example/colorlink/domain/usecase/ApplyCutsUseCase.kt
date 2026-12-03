package com.example.colorlink.domain.usecase

import com.example.colorlink.domain.model.ColorPath

/**
 * Cuts paths of other colors that intersect with [active] and drops any existing path of [active]'s color
 * so that the board state never contains duplicate paths of the active color.
 */
class ApplyCutsUseCase {
    operator fun invoke(pathsAtStrokeStart: List<ColorPath>, active: ColorPath): List<ColorPath> {
        val activeCells = active.cells.toSet()
        return pathsAtStrokeStart.mapNotNull { path ->
            if (path.color == active.color) {
                null // Always drop existing paths of the active color
            } else {
                val keptCells = path.cells.takeWhile { it !in activeCells }
                if (keptCells.isEmpty()) {
                    null
                } else if (keptCells.size < path.cells.size) {
                    path.copy(cells = keptCells, isCompleted = false)
                } else {
                    path
                }
            }
        }
    }
}
