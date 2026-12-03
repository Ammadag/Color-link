package com.example.colorlink.domain.usecase

import com.example.colorlink.domain.model.Level
import com.example.colorlink.domain.repository.LevelRepository
import com.example.colorlink.domain.repository.ProgressRepository
import kotlinx.datetime.Clock
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

data class DailyPuzzleResult(
    val level: Level,
    val isSolved: Boolean
)

class GetDailyPuzzleUseCase(
    private val levelRepository: LevelRepository,
    private val progressRepository: ProgressRepository,
    private val clock: Clock = Clock.System,
    private val timeZone: TimeZone = TimeZone.currentSystemDefault()
) {
    suspend operator fun invoke(epochDayOverride: Long? = null): DailyPuzzleResult {
        val epochDay = epochDayOverride ?: clock.now().toLocalDateTime(timeZone).date.toEpochDays().toLong()
        val level = levelRepository.getDailyLevel(epochDay)
        val progress = progressRepository.getLevelProgress(level.id)
        val isSolved = progress?.isCompleted == true
        return DailyPuzzleResult(level, isSolved)
    }
}
