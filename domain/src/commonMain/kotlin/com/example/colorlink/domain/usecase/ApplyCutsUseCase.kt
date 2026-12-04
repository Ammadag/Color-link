package com.example.colorlink.domain.usecase

import com.example.colorlink.domain.model.ColorPath
import com.example.colorlink.domain.model.DotKind
import com.example.colorlink.domain.model.Level

/**
 * Cuts paths of other colors that intersect with [active] and drops any existing path of [active]'s color
 * so that the board state never contains duplicate paths of the active color.
 * Mixer cells are ignored when cutting so multiple input paths can share the mixer cell.
 */
class ApplyCutsUseCase {
    operator fun invoke(
        level: Level,
        pathsAtStrokeStart: List<ColorPath>,
        active: ColorPath
    ): List<ColorPath> {
        val mixerPositions = level.dots.filter { it.kind == DotKind.Mixer }.map { it.position }.toSet()
        val activeNonMixerCells = active.cells.filterTo(HashSet()) { it !in mixerPositions }

        return pathsAtStrokeStart.mapNotNull { path ->
            if (path.color == active.color) {
                null // Always drop existing paths of the active color
            } else {
                val keptCells = path.cells.takeWhile { it !in activeNonMixerCells }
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
