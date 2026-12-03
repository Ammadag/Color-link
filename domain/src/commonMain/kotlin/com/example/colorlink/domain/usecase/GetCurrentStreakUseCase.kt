package com.example.colorlink.domain.usecase

import com.example.colorlink.domain.repository.UserStatsRepository
import kotlinx.coroutines.flow.first
import kotlinx.datetime.Clock
import kotlinx.datetime.Instant
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

class GetCurrentStreakUseCase(
    private val userStatsRepository: UserStatsRepository,
    private val clock: Clock = Clock.System,
    private val timeZone: TimeZone = TimeZone.currentSystemDefault()
) {
    suspend operator fun invoke(): Int {
        val stats = userStatsRepository.getUserStats().first()
        val lastPlayedMs = stats.lastPlayedDate ?: return 0
        val lastSolveDay = Instant.fromEpochMilliseconds(lastPlayedMs).toLocalDateTime(timeZone).date.toEpochDays().toLong()
        val todayEpochDay = clock.now().toLocalDateTime(timeZone).date.toEpochDays().toLong()

        return if (todayEpochDay - lastSolveDay > 1L) {
            0
        } else {
            stats.streaks
        }
    }
}
