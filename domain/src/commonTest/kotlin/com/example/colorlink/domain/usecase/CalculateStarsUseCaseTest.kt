package com.example.colorlink.domain.usecase

import com.example.colorlink.domain.model.BoardPosition
import com.example.colorlink.domain.model.Dot
import com.example.colorlink.domain.model.DotColor
import com.example.colorlink.domain.model.Level
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class CalculateStarsUseCaseTest {

    private val level = Level(
        id = "test",
        number = 1,
        rows = 5,
        columns = 5,
        dots = listOf(
            Dot("r1", DotColor.Red, BoardPosition(0, 0)),
            Dot("r2", DotColor.Red, BoardPosition(0, 1)),
            Dot("b1", DotColor.Blue, BoardPosition(1, 0)),
            Dot("b2", DotColor.Blue, BoardPosition(1, 1)),
            Dot("g1", DotColor.Green, BoardPosition(2, 0)),
            Dot("g2", DotColor.Green, BoardPosition(2, 1)),
            Dot("y1", DotColor.Yellow, BoardPosition(3, 0)),
            Dot("y2", DotColor.Yellow, BoardPosition(3, 1))
        ),
        parSeconds = 40
    )

    private val useCase = CalculateStarsUseCase()

    @Test
    fun perfectAndFastGivesThreeStars() {
        val result = useCase(level, moves = 4, seconds = 30)

        assertEquals(3, result.stars)
        assertTrue(result.perfect)
        assertTrue(result.fast)
    }

    @Test
    fun perfectOnlyGivesTwoStars() {
        val result = useCase(level, moves = 4, seconds = 50)

        assertEquals(2, result.stars)
        assertTrue(result.perfect)
        assertFalse(result.fast)
    }

    @Test
    fun fastOnlyGivesTwoStars() {
        val result = useCase(level, moves = 6, seconds = 30)

        assertEquals(2, result.stars)
        assertFalse(result.perfect)
        assertTrue(result.fast)
    }

    @Test
    fun solvedOnlyGivesOneStar() {
        val result = useCase(level, moves = 6, seconds = 50)

        assertEquals(1, result.stars)
        assertFalse(result.perfect)
        assertFalse(result.fast)
    }
}
