package com.example.colorlink.domain.usecase

import kotlin.test.Test
import kotlin.test.assertEquals

class CalculateLevelScoreUseCaseTest {

    private val useCase = CalculateLevelScoreUseCase()

    @Test
    fun perfectScoreAtParIsOneHundred() {
        val score = useCase(wastedMoves = 0, hintsUsed = 0, seconds = 40, parSeconds = 40)
        assertEquals(100, score)
    }

    @Test
    fun wastedMovesAndHintsReduceScore() {
        val score = useCase(wastedMoves = 2, hintsUsed = 1, seconds = 40, parSeconds = 40)
        assertEquals(69, score)
    }

    @Test
    fun timeOverParDeductsTimePenaltyCappedAt20() {
        val score = useCase(wastedMoves = 0, hintsUsed = 0, seconds = 60, parSeconds = 40)
        assertEquals(95, score)
    }

    @Test
    fun minimumScoreIsTwenty() {
        val score = useCase(wastedMoves = 20, hintsUsed = 5, seconds = 200, parSeconds = 40)
        assertEquals(20, score)
    }
}
