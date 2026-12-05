package com.example.colorlink.domain.logic

import com.example.colorlink.domain.model.*
import kotlin.math.abs

object GameplayValidator {

    fun validateMove(
        level: Level,
        existingPaths: List<ColorPath>,
        activePath: ColorPath,
        targetCell: BoardPosition
    ): MoveResult {
        // 1. Out of bounds
        if (targetCell.row !in 0 until level.rows || targetCell.column !in 0 until level.columns) {
            return MoveResult.Invalid(InvalidMoveReason.OutOfBounds)
        }

        // 2. Blocked cell
        if (level.blockedCells.contains(targetCell)) {
            return MoveResult.Invalid(InvalidMoveReason.BlockedCell)
        }

        val lastCell = activePath.cells.lastOrNull() ?: return MoveResult.Invalid(InvalidMoveReason.NoActivePath)

        // Already completed path check
        if (activePath.isCompleted) {
            return MoveResult.Invalid(InvalidMoveReason.AlreadyCompleted)
        }

        // Rule: If targetCell is the same as the current tip, ignore it
        if (lastCell == targetCell) {
            return MoveResult.Invalid(InvalidMoveReason.NotAdjacent)
        }

        // Rule: Backtrack or Trim
        if (activePath.cells.contains(targetCell)) {
            val index = activePath.cells.indexOf(targetCell)
            return MoveResult.Backtracked(activePath.copy(cells = activePath.cells.take(index + 1)))
        }

        // 3. Not adjacent (for new segments)
        if (!isAdjacent(lastCell, targetCell)) {
            return MoveResult.Invalid(InvalidMoveReason.NotAdjacent)
        }

        // Check if targetCell is a dot or mixer
        val dotAtTarget = level.dots.find { it.position == targetCell }
        if (dotAtTarget != null) {
            if (dotAtTarget.kind == DotKind.Endpoint) {
                if (dotAtTarget.color == activePath.color) {
                    // Same color dot - Complete Path
                    if (targetCell != activePath.cells.first()) {
                        return MoveResult.Completed(activePath.copy(cells = activePath.cells + targetCell, isCompleted = true))
                    } else {
                        return MoveResult.Invalid(InvalidMoveReason.NotAdjacent)
                    }
                } else {
                    // Other color dot
                    return MoveResult.Invalid(InvalidMoveReason.OtherColorDot)
                }
            } else if (dotAtTarget.kind == DotKind.Mixer) {
                if (activePath.color in dotAtTarget.inputs) {
                    // Valid mixer input - Complete Path into mixer
                    return MoveResult.Completed(activePath.copy(cells = activePath.cells + targetCell, isCompleted = true))
                } else {
                    return MoveResult.Invalid(InvalidMoveReason.OtherColorDot)
                }
            }
        }

        // Valid Append
        return MoveResult.Valid(activePath.copy(cells = activePath.cells + targetCell))
    }

    fun isMixerFilled(level: Level, mixerDot: Dot, paths: List<ColorPath>): Boolean {
        if (mixerDot.kind != DotKind.Mixer) return false
        return mixerDot.inputs.all { inputColor ->
            paths.any { it.color == inputColor && it.isCompleted && it.cells.lastOrNull() == mixerDot.position }
        }
    }

    fun filledMixerCount(level: Level, paths: List<ColorPath>): Int {
        val mixers = level.dots.filter { it.kind == DotKind.Mixer }
        return mixers.count { isMixerFilled(level, it, paths) }
    }

    fun allPairsConnected(level: Level, paths: List<ColorPath>): Boolean {
        val endpointColors = level.dots.filter { it.kind == DotKind.Endpoint }.map { it.color }.distinct()
        return endpointColors.all { color ->
            paths.any { it.color == color && it.isCompleted }
        }
    }

    fun emptyCells(level: Level, paths: List<ColorPath>): Set<BoardPosition> {
        val occupiedCells = paths.flatMap { it.cells }.toSet()
        val mixerPositions = level.dots.filter { it.kind == DotKind.Mixer }.map { it.position }.toSet()
        val result = mutableSetOf<BoardPosition>()
        for (r in 0 until level.rows) {
            for (c in 0 until level.columns) {
                val pos = BoardPosition(r, c)
                if (pos !in level.blockedCells && pos !in occupiedCells && pos !in mixerPositions) {
                    result.add(pos)
                }
            }
        }
        return result
    }

    fun checkWinCondition(
        level: Level,
        paths: List<ColorPath>
    ): Boolean {
        // Enforce exactly one path per color
        val groupedPaths = paths.groupBy { it.color }
        if (!groupedPaths.all { it.value.size == 1 }) return false

        if (!allPairsConnected(level, paths)) return false

        val totalCells = level.rows * level.columns
        val blockedCount = level.blockedCells.size
        val playableCellsCount = totalCells - blockedCount

        val occupiedCells = paths.flatMap { it.cells }.toSet()

        return occupiedCells.size == playableCellsCount
    }

    private fun isAdjacent(p1: BoardPosition, p2: BoardPosition): Boolean {
        return (abs(p1.row - p2.row) == 1 && p1.column == p2.column) ||
                (abs(p1.column - p2.column) == 1 && p1.row == p2.row)
    }
}
