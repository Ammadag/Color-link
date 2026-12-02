package com.example.colorlink.domain.usecase

class CalculateLevelScoreUseCase {
    operator fun invoke(wastedMoves: Int, hintsUsed: Int, seconds: Int, parSeconds: Int): Int {
        val safeParSeconds = maxOf(1, parSeconds)
        val overTime = maxOf(0, seconds - safeParSeconds)
        val timePenalty = minOf(MAX_TIME_PENALTY, overTime * 10 / safeParSeconds)

        val score = 100 - WASTED_MOVE_PENALTY * wastedMoves - HINT_PENALTY * hintsUsed - timePenalty
        return score.coerceIn(MIN_SCORE, 100)
    }

    companion object {
        const val WASTED_MOVE_PENALTY = 8
        const val HINT_PENALTY = 15
        const val MAX_TIME_PENALTY = 20
        const val MIN_SCORE = 20
    }
}
