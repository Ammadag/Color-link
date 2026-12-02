package com.example.colorlink.domain.usecase

import com.example.colorlink.domain.repository.UserStatsRepository
import kotlinx.coroutines.flow.first
import kotlinx.datetime.Clock
import kotlinx.datetime.Instant
import kotlinx.datetime.TimeZone
import kotlinx.datetime.daysUntil
import kotlinx.datetime.toLocalDateTime

class UpdateStreakUseCase(
    private val repository: UserStatsRepository,
    private val clock: Clock,
    private val timeZone: TimeZone = TimeZone.currentSystemDefault()
) {
    suspend operator fun invoke() {
        val stats = repository.getUserStats().first()
        val now = clock.now()
        val nowMillis = now.toEpochMilliseconds()
        val lastPlayed = stats.lastPlayedDate

        if (lastPlayed == null || lastPlayed == 0L) {
            repository.updateStreaks(1)
            repository.updateLastPlayedDate(nowMillis)
            return
        }

        val today = now.toLocalDateTime(timeZone).date
        val lastDay = Instant.fromEpochMilliseconds(lastPlayed).toLocalDateTime(timeZone).date
        val days = lastDay.daysUntil(today)

        when {
            days <= 0 -> return                                   // already played today
            days == 1 -> repository.updateStreaks(stats.streaks + 1) // consecutive calendar day
            else -> repository.updateStreaks(1)                  // streak broken
        }
        repository.updateLastPlayedDate(nowMillis)
    }
}
