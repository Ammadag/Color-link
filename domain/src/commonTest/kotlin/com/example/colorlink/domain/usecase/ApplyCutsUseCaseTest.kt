package com.example.colorlink.domain.usecase

import com.example.colorlink.domain.model.BoardPosition
import com.example.colorlink.domain.model.ColorPath
import com.example.colorlink.domain.model.Dot
import com.example.colorlink.domain.model.DotColor
import com.example.colorlink.domain.model.DotKind
import com.example.colorlink.domain.model.Level
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

class ApplyCutsUseCaseTest {

    private val level = Level(
        id = "test", number = 1, rows = 5, columns = 5,
        dots = listOf(Dot("r1", DotColor.Red, BoardPosition(0, 0)), Dot("r2", DotColor.Red, BoardPosition(0, 1)))
    )
    private val useCase = ApplyCutsUseCase()

    @Test
    fun cutPreservesActivePathAndUnrelatedPaths() {
        val active = ColorPath(DotColor.Red, listOf(BoardPosition(0, 0), BoardPosition(0, 1)))
        val other = ColorPath(DotColor.Green, listOf(BoardPosition(2, 0), BoardPosition(2, 1)), isCompleted = true)

        val result = useCase(level, listOf(other), active)

        assertEquals(1, result.size)
        assertEquals(other, result.find { it.color == DotColor.Green })
    }

    @Test
    fun cutsPathAndMarksIncomplete() {
        val active = ColorPath(DotColor.Red, listOf(BoardPosition(0, 0), BoardPosition(0, 1)))
        val other = ColorPath(DotColor.Blue, listOf(BoardPosition(1, 0), BoardPosition(0, 1), BoardPosition(0, 2)), isCompleted = true)

        val result = useCase(level, listOf(other), active)
        val cutBlue = result.find { it.color == DotColor.Blue }

        assertEquals(1, result.size)
        assertEquals(listOf(BoardPosition(1, 0)), cutBlue?.cells)
        assertFalse(cutBlue!!.isCompleted)
    }

    @Test
    fun neverReturnsActiveColor() {
        val oldActive = ColorPath(DotColor.Red, listOf(BoardPosition(0, 0), BoardPosition(0, 1)), isCompleted = true)
        val newActive = ColorPath(DotColor.Red, listOf(BoardPosition(0, 0)))

        val result = useCase(level, listOf(oldActive), newActive)

        assertEquals(0, result.size)
    }

    @Test
    fun secondInputEnteringMixerKeepsFirstInputCompleted() {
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
                mixerDot
            )
        )

        val completedRed = ColorPath(DotColor.Red, listOf(BoardPosition(0, 1), BoardPosition(1, 1)), isCompleted = true)
        val activeBlue = ColorPath(DotColor.Blue, listOf(BoardPosition(1, 0), BoardPosition(1, 1)), isCompleted = true)

        val result = useCase(mixerLevel, listOf(completedRed), activeBlue)

        assertEquals(1, result.size)
        assertEquals(completedRed, result[0])
    }
}
