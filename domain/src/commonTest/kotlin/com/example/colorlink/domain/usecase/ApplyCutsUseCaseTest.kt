package com.example.colorlink.domain.usecase

import com.example.colorlink.domain.model.BoardPosition
import com.example.colorlink.domain.model.ColorPath
import com.example.colorlink.domain.model.DotColor
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

class ApplyCutsUseCaseTest {

    private val useCase = ApplyCutsUseCase()

    @Test
    fun cutPreservesActivePathAndUnrelatedPaths() {
        val active = ColorPath(DotColor.Red, listOf(BoardPosition(0, 0), BoardPosition(0, 1)))
        val other = ColorPath(DotColor.Green, listOf(BoardPosition(2, 0), BoardPosition(2, 1)), isCompleted = true)

        val result = useCase(listOf(active, other), active)

        assertEquals(2, result.size)
        assertEquals(other, result.find { it.color == DotColor.Green })
    }

    @Test
    fun cutsPathAndMarksIncomplete() {
        val active = ColorPath(DotColor.Red, listOf(BoardPosition(0, 0), BoardPosition(0, 1)))
        val other = ColorPath(DotColor.Blue, listOf(BoardPosition(1, 0), BoardPosition(0, 1), BoardPosition(0, 2)), isCompleted = true)

        val result = useCase(listOf(active, other), active)
        val cutBlue = result.find { it.color == DotColor.Blue }

        assertEquals(2, result.size)
        assertEquals(listOf(BoardPosition(1, 0)), cutBlue?.cells)
        assertFalse(cutBlue!!.isCompleted)
    }
}
