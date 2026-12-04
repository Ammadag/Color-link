package com.example.colorlink.domain.logic

import com.example.colorlink.domain.model.*
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class GameplayValidatorTest {

    private val level5x5 = Level(
        id = "test_5x5",
        number = 1,
        rows = 5,
        columns = 5,
        dots = listOf(
            Dot("red_start", DotColor.Red, BoardPosition(0, 0)),
            Dot("red_end", DotColor.Red, BoardPosition(0, 4)),
            Dot("blue_start", DotColor.Blue, BoardPosition(1, 0)),
            Dot("blue_end", DotColor.Blue, BoardPosition(1, 4))
        )
    )

    @Test
    fun validMoveToAdjacentCell() {
        val activePath = ColorPath(DotColor.Red, listOf(BoardPosition(0, 0)))
        val result = GameplayValidator.validateMove(
            level = level5x5,
            existingPaths = emptyList(),
            activePath = activePath,
            targetCell = BoardPosition(0, 1)
        )

        assertTrue(result is MoveResult.Valid)
        val updatedPath = (result as MoveResult.Valid).updatedPath
        assertEquals(2, updatedPath.cells.size)
        assertEquals(BoardPosition(0, 1), updatedPath.cells.last())
    }

    @Test
    fun diagonalMoveIsInvalid() {
        val activePath = ColorPath(DotColor.Red, listOf(BoardPosition(0, 0)))
        val result = GameplayValidator.validateMove(
            level = level5x5,
            existingPaths = emptyList(),
            activePath = activePath,
            targetCell = BoardPosition(1, 1)
        )

        assertTrue(result is MoveResult.Invalid)
        assertEquals(InvalidMoveReason.NotAdjacent, (result as MoveResult.Invalid).reason)
    }

    @Test
    fun moveOutsideBoardIsInvalid() {
        val activePath = ColorPath(DotColor.Red, listOf(BoardPosition(0, 0)))
        val result = GameplayValidator.validateMove(
            level = level5x5,
            existingPaths = emptyList(),
            activePath = activePath,
            targetCell = BoardPosition(-1, 0)
        )

        assertTrue(result is MoveResult.Invalid)
        assertEquals(InvalidMoveReason.OutOfBounds, (result as MoveResult.Invalid).reason)
    }

    @Test
    fun crossingAnotherColorPathIsValid() {
        val otherPath = ColorPath(DotColor.Blue, listOf(BoardPosition(1, 0), BoardPosition(1, 1)))
        val activePath = ColorPath(DotColor.Red, listOf(BoardPosition(0, 1)))

        val result = GameplayValidator.validateMove(
            level = level5x5,
            existingPaths = listOf(otherPath),
            activePath = activePath,
            targetCell = BoardPosition(1, 1)
        )

        assertTrue(result is MoveResult.Valid)
        val updatedPath = (result as MoveResult.Valid).updatedPath
        assertEquals(BoardPosition(1, 1), updatedPath.cells.last())
    }

    @Test
    fun enteringDifferentColorDotIsInvalid() {
        val activePath = ColorPath(DotColor.Red, listOf(BoardPosition(0, 0)))
        val result = GameplayValidator.validateMove(
            level = level5x5,
            existingPaths = emptyList(),
            activePath = activePath,
            targetCell = BoardPosition(1, 0) // Blue dot position
        )

        assertTrue(result is MoveResult.Invalid)
        assertEquals(InvalidMoveReason.OtherColorDot, (result as MoveResult.Invalid).reason)
    }

    @Test
    fun backtrackingWorks() {
        val activePath = ColorPath(DotColor.Red, listOf(BoardPosition(0, 0), BoardPosition(0, 1)))
        val result = GameplayValidator.validateMove(
            level = level5x5,
            existingPaths = emptyList(),
            activePath = activePath,
            targetCell = BoardPosition(0, 0)
        )

        assertTrue(result is MoveResult.Backtracked)
        val updatedPath = (result as MoveResult.Backtracked).updatedPath
        assertEquals(1, updatedPath.cells.size)
        assertEquals(BoardPosition(0, 0), updatedPath.cells.last())
    }

    @Test
    fun pathTrimmingWorks() {
        val activePath = ColorPath(DotColor.Red, listOf(
            BoardPosition(0, 0), 
            BoardPosition(0, 1), 
            BoardPosition(0, 2), 
            BoardPosition(1, 2)
        ))
        val result = GameplayValidator.validateMove(
            level = level5x5,
            existingPaths = emptyList(),
            activePath = activePath,
            targetCell = BoardPosition(0, 1)
        )

        assertTrue(result is MoveResult.Backtracked)
        val updatedPath = (result as MoveResult.Backtracked).updatedPath
        assertEquals(2, updatedPath.cells.size)
        assertEquals(BoardPosition(0, 1), updatedPath.cells.last())
    }

    @Test
    fun completePairDetectionWorks() {
        val activePath = ColorPath(DotColor.Red, listOf(BoardPosition(0, 0), BoardPosition(0, 1), BoardPosition(0, 2), BoardPosition(0, 3)))
        val result = GameplayValidator.validateMove(
            level = level5x5,
            existingPaths = emptyList(),
            activePath = activePath,
            targetCell = BoardPosition(0, 4) // red_end position
        )

        assertTrue(result is MoveResult.Completed)
        val completedPath = (result as MoveResult.Completed).completedPath
        assertTrue(completedPath.isCompleted)
        assertEquals(BoardPosition(0, 4), completedPath.cells.last())
    }

    @Test
    fun winConditionRequiresAllPairsConnected() {
        val level = Level(
            id = "tiny", number = 1, rows = 2, columns = 2,
            dots = listOf(
                Dot("r1", DotColor.Red, BoardPosition(0, 0)),
                Dot("r2", DotColor.Red, BoardPosition(0, 1)),
                Dot("b1", DotColor.Blue, BoardPosition(1, 0)),
                Dot("b2", DotColor.Blue, BoardPosition(1, 1))
            )
        )
        
        val redPath = ColorPath(DotColor.Red, listOf(BoardPosition(0, 0), BoardPosition(0, 1)), isCompleted = true)
        val bluePath = ColorPath(DotColor.Blue, listOf(BoardPosition(1, 0)), isCompleted = false)

        assertFalse(GameplayValidator.checkWinCondition(level, listOf(redPath, bluePath)))
    }

    @Test
    fun checkWinConditionFalseWhenColorHasMultiplePaths() {
        val level = Level(
            id = "tiny", number = 1, rows = 2, columns = 2,
            dots = listOf(
                Dot("r1", DotColor.Red, BoardPosition(0, 0)),
                Dot("r2", DotColor.Red, BoardPosition(0, 1)),
                Dot("b1", DotColor.Blue, BoardPosition(1, 0)),
                Dot("b2", DotColor.Blue, BoardPosition(1, 1))
            )
        )
        val redPath1 = ColorPath(DotColor.Red, listOf(BoardPosition(0, 0), BoardPosition(0, 1)), isCompleted = true)
        val redPath2 = ColorPath(DotColor.Red, listOf(BoardPosition(1, 0), BoardPosition(1, 1)), isCompleted = true)

        assertFalse(GameplayValidator.checkWinCondition(level, listOf(redPath1, redPath2)))
    }

    @Test
    fun winConditionRequiresAllPlayableCellsFilled() {
        val level = Level(
            id = "small", number = 1, rows = 3, columns = 2,
            dots = listOf(
                Dot("r1", DotColor.Red, BoardPosition(0, 0)),
                Dot("r2", DotColor.Red, BoardPosition(2, 0)),
                Dot("b1", DotColor.Blue, BoardPosition(0, 1)),
                Dot("b2", DotColor.Blue, BoardPosition(2, 1))
            )
        )

        val redPath = ColorPath(DotColor.Red, listOf(BoardPosition(0, 0), BoardPosition(2, 0)), isCompleted = true)
        val bluePath = ColorPath(DotColor.Blue, listOf(BoardPosition(0, 1), BoardPosition(2, 1)), isCompleted = true)

        assertFalse(GameplayValidator.checkWinCondition(level, listOf(redPath, bluePath)))

        val fullRedPath = ColorPath(DotColor.Red, listOf(BoardPosition(0, 0), BoardPosition(1, 0), BoardPosition(2, 0)), isCompleted = true)
        val fullBluePath = ColorPath(DotColor.Blue, listOf(BoardPosition(0, 1), BoardPosition(1, 1), BoardPosition(2, 1)), isCompleted = true)

        assertTrue(GameplayValidator.checkWinCondition(level, listOf(fullRedPath, fullBluePath)))
    }

    @Test
    fun emptyCellsReturnsUncoveredCells() {
        val level = Level(
            id = "small", number = 1, rows = 2, columns = 2,
            dots = listOf(
                Dot("r1", DotColor.Red, BoardPosition(0, 0)),
                Dot("r2", DotColor.Red, BoardPosition(0, 1)),
                Dot("b1", DotColor.Blue, BoardPosition(1, 0)),
                Dot("b2", DotColor.Blue, BoardPosition(1, 1))
            )
        )
        val redPath = ColorPath(DotColor.Red, listOf(BoardPosition(0, 0), BoardPosition(0, 1)), isCompleted = true)
        val empty = GameplayValidator.emptyCells(level, listOf(redPath))

        assertEquals(setOf(BoardPosition(1, 0), BoardPosition(1, 1)), empty)
    }

    @Test
    fun allPairsConnectedTrueOnlyWhenEveryColorCompleted() {
        val level = Level(
            id = "small", number = 1, rows = 2, columns = 2,
            dots = listOf(
                Dot("r1", DotColor.Red, BoardPosition(0, 0)),
                Dot("r2", DotColor.Red, BoardPosition(0, 1)),
                Dot("b1", DotColor.Blue, BoardPosition(1, 0)),
                Dot("b2", DotColor.Blue, BoardPosition(1, 1))
            )
        )
        val redPath = ColorPath(DotColor.Red, listOf(BoardPosition(0, 0), BoardPosition(0, 1)), isCompleted = true)
        val blueIncomplete = ColorPath(DotColor.Blue, listOf(BoardPosition(1, 0)), isCompleted = false)

        assertFalse(GameplayValidator.allPairsConnected(level, listOf(redPath, blueIncomplete)))

        val blueComplete = ColorPath(DotColor.Blue, listOf(BoardPosition(1, 0), BoardPosition(1, 1)), isCompleted = true)
        assertTrue(GameplayValidator.allPairsConnected(level, listOf(redPath, blueComplete)))
    }

    @Test
    fun inputColorCompletesIntoMixerAndNonInputIsInvalid() {
        val mixerDot = Dot(
            id = "mixer_1",
            color = DotColor.Purple,
            position = BoardPosition(1, 1),
            kind = DotKind.Mixer,
            inputs = setOf(DotColor.Red, DotColor.Blue)
        )
        val mixerLevel = Level(
            id = "mix_test", number = 1, rows = 3, columns = 3,
            dots = listOf(
                Dot("r1", DotColor.Red, BoardPosition(0, 1)),
                Dot("b1", DotColor.Blue, BoardPosition(1, 0)),
                Dot("g1", DotColor.Green, BoardPosition(2, 1)),
                mixerDot
            )
        )

        // Red enters mixer -> Valid Completed
        val redPath = ColorPath(DotColor.Red, listOf(BoardPosition(0, 1)))
        val redRes = GameplayValidator.validateMove(mixerLevel, emptyList(), redPath, BoardPosition(1, 1))
        assertTrue(redRes is MoveResult.Completed)

        // Green enters mixer -> Invalid OtherColorDot
        val greenPath = ColorPath(DotColor.Green, listOf(BoardPosition(2, 1)))
        val greenRes = GameplayValidator.validateMove(mixerLevel, emptyList(), greenPath, BoardPosition(1, 1))
        assertTrue(greenRes is MoveResult.Invalid)
        assertEquals(InvalidMoveReason.OtherColorDot, (greenRes as MoveResult.Invalid).reason)
    }

    @Test
    fun isMixerFilledTrueOnlyWhenBothInputsConnectedAndEmptiesWhenCut() {
        val mixerDot = Dot(
            id = "mixer_1",
            color = DotColor.Purple,
            position = BoardPosition(1, 1),
            kind = DotKind.Mixer,
            inputs = setOf(DotColor.Red, DotColor.Blue)
        )
        val mixerLevel = Level(
            id = "mix_test", number = 1, rows = 3, columns = 3,
            dots = listOf(
                Dot("r1", DotColor.Red, BoardPosition(0, 1)),
                Dot("b1", DotColor.Blue, BoardPosition(1, 0)),
                Dot("g1", DotColor.Green, BoardPosition(2, 0)),
                Dot("g2", DotColor.Green, BoardPosition(2, 2)),
                mixerDot
            )
        )

        val redPath = ColorPath(DotColor.Red, listOf(BoardPosition(0, 1), BoardPosition(1, 1)), isCompleted = true)
        val bluePath = ColorPath(DotColor.Blue, listOf(BoardPosition(1, 0), BoardPosition(1, 1)), isCompleted = true)

        // Only Red -> false
        assertFalse(GameplayValidator.isMixerFilled(mixerLevel, mixerDot, listOf(redPath)))

        // Both Red and Blue -> true
        assertTrue(GameplayValidator.isMixerFilled(mixerLevel, mixerDot, listOf(redPath, bluePath)))

        // Green cuts Red at (0,1)
        val applyCuts = com.example.colorlink.domain.usecase.ApplyCutsUseCase()
        val greenPath = ColorPath(DotColor.Green, listOf(BoardPosition(2, 0), BoardPosition(1, 0), BoardPosition(0, 1)))
        val cutPaths = applyCuts(mixerLevel, listOf(redPath, bluePath), greenPath)

        // Red is cut -> isMixerFilled becomes false
        assertFalse(GameplayValidator.isMixerFilled(mixerLevel, mixerDot, cutPaths))
    }

    @Test
    fun checkWinConditionFalseWithOnlyOneMixerInputConnected() {
        val mixerDot = Dot(
            id = "mixer_1",
            color = DotColor.Purple,
            position = BoardPosition(1, 1),
            kind = DotKind.Mixer,
            inputs = setOf(DotColor.Red, DotColor.Blue)
        )
        val mixerLevel = Level(
            id = "mix_test", number = 1, rows = 2, columns = 2,
            dots = listOf(
                Dot("r1", DotColor.Red, BoardPosition(0, 0)),
                Dot("b1", DotColor.Blue, BoardPosition(0, 1)),
                mixerDot
            )
        )

        val redPath = ColorPath(DotColor.Red, listOf(BoardPosition(0, 0), BoardPosition(1, 1)), isCompleted = true)
        assertFalse(GameplayValidator.checkWinCondition(mixerLevel, listOf(redPath)))
    }
}
