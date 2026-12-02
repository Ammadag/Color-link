package com.example.colorlink.domain.usecase

import com.example.colorlink.domain.model.ColorPath

class ApplyCutsUseCase {
    operator fun invoke(pathsAtStrokeStart: List<ColorPath>, active: ColorPath): List<ColorPath> {
        val activeCells = active.cells.toSet()
        return pathsAtStrokeStart.map { path ->
            if (path.color == active.color) {
                path
            } else {
                val keptCells = path.cells.takeWhile { it !in activeCells }
                if (keptCells.size < path.cells.size) {
                    path.copy(cells = keptCells, isCompleted = false)
                } else {
                    path
                }
            }
        }.filter { it.cells.isNotEmpty() }
    }
}
