package com.example.colorlink.domain.usecase

import com.example.colorlink.domain.model.LevelProgress
import com.example.colorlink.domain.repository.ProgressRepository
import kotlinx.datetime.Clock

/**
 * Saves a completed level. Never lowers previously earned stars or best moves.
 * @return the best move count after saving.
 */
class SaveLevelProgressUseCase(
    private val progressRepository: ProgressRepository,
    private val clock: Clock
) {
    suspend operator fun invoke(levelId: String, moves: Int, stars: Int): Int {
        val previous = progressRepository.getLevelProgress(levelId)
        val bestMoves = previous?.bestMoves?.let { minOf(it, moves) } ?: moves
        val bestStars = maxOf(previous?.stars ?: 0, stars)
        progressRepository.saveLevelProgress(
            LevelProgress(
                levelId = levelId,
                isCompleted = true,
                bestMoves = bestMoves,
                stars = bestStars,
                completedAtMillis = clock.now().toEpochMilliseconds()
            )
        )
        return bestMoves
    }
}
