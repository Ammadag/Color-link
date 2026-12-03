package com.example.colorlink.domain.usecase

import com.example.colorlink.domain.model.BoardPosition
import com.example.colorlink.domain.model.ColorPath
import com.example.colorlink.domain.model.Dot
import com.example.colorlink.domain.model.DotColor
import com.example.colorlink.domain.model.Level
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class GetHintUseCaseTest {

    private val redSolution = ColorPath(
        color = DotColor.Red,
        cells = listOf(BoardPosition(0, 0), BoardPosition(0, 1)),
        isCompleted = true
    )
    private val blueSolution = ColorPath(
        color = DotColor.Blue,
        cells = listOf(BoardPosition(1, 0), BoardPosition(1, 1)),
        isCompleted = true
    )

    private val level = Level(
        id = "test_level",
        number = 1,
        rows = 2,
        columns = 2,
        dots = listOf(
            Dot("r1", DotColor.Red, BoardPosition(0, 0)),
            Dot("r2", DotColor.Red, BoardPosition(0, 1)),
            Dot("b1", DotColor.Blue, BoardPosition(1, 0)),
            Dot("b2", DotColor.Blue, BoardPosition(1, 1))
        ),
        solutions = listOf(redSolution, blueSolution)
    )

    private val useCase = GetHintUseCase()

    @Test
    fun prefersUncompletedColorWhenNoWrongCompletedPaths() {
        val userRedPath = ColorPath(DotColor.Red, listOf(BoardPosition(0, 0), BoardPosition(0, 1)), isCompleted = true)
        val currentPaths = listOf(userRedPath)

        val hint = useCase(level, currentPaths)

        assertEquals(DotColor.Blue, hint?.color)
        assertEquals(blueSolution, hint)
    }

    @Test
    fun hintsWrongCompletedPathFirst() {
        // Red is completed differently from unique solution -> wrong
        val altRedPath = ColorPath(DotColor.Red, listOf(BoardPosition(0, 0), BoardPosition(1, 0), BoardPosition(0, 1)), isCompleted = true)
        val currentPaths = listOf(altRedPath)

        val hint = useCase(level, currentPaths)

        // Should hint Red first because it's wrong
        assertEquals(DotColor.Red, hint?.color)
        assertEquals(redSolution, hint)
    }

    @Test
    fun correctPathDrawnInReverseIsNotWrong() {
        val reversedRed = ColorPath(
            color = DotColor.Red,
            cells = listOf(BoardPosition(0, 1), BoardPosition(0, 0)),
            isCompleted = true
        )
        val currentPaths = listOf(reversedRed)

        val hint = useCase(level, currentPaths)

        // Blue is uncompleted, so hint should be Blue, NOT Red (since Red is correct in reverse)
        assertEquals(DotColor.Blue, hint?.color)
    }

    @Test
    fun reversedCorrectPathsOnFullBoardGiveNoHint() {
        val reversedRed = ColorPath(
            color = DotColor.Red,
            cells = listOf(BoardPosition(0, 1), BoardPosition(0, 0)),
            isCompleted = true
        )
        val reversedBlue = ColorPath(
            color = DotColor.Blue,
            cells = listOf(BoardPosition(1, 1), BoardPosition(1, 0)),
            isCompleted = true
        )

        val hint = useCase(level, listOf(reversedRed, reversedBlue))

        assertNull(hint)
    }

    @Test
    fun returnsNullWhenAllCompletedMatchingSolutions() {
        val currentPaths = listOf(redSolution, blueSolution)

        val hint = useCase(level, currentPaths)

        assertNull(hint)
    }
}
