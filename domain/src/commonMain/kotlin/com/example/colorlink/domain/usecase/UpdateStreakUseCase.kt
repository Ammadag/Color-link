package com.example.colorlink.domain.usecase

import com.example.colorlink.domain.model.Economy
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
    suspend operator fun invoke(): Int {
        val stats = repository.getUserStats().first()
        val now = clock.now()
        val nowMillis = now.toEpochMilliseconds()
        val lastPlayed = stats.lastPlayedDate

        if (lastPlayed == null || lastPlayed == 0L) {
            repository.updateStreaks(1)
            repository.updateLastPlayedDate(nowMillis)
            return 0
        }

        val today = now.toLocalDateTime(timeZone).date
        val lastDay = Instant.fromEpochMilliseconds(lastPlayed).toLocalDateTime(timeZone).date
        val days = lastDay.daysUntil(today)

        var bonusCoins = 0
        val newStreak = when {
            days <= 0 -> return 0                                   // already played today
            days == 1 -> stats.streaks + 1                         // consecutive calendar day
            else -> 1                                              // streak broken
        }

        repository.updateStreaks(newStreak)
        repository.updateLastPlayedDate(nowMillis)

        if (newStreak > 0 && newStreak % Economy.STREAK_MILESTONE_DAYS == 0) {
            bonusCoins = Economy.STREAK_MILESTONE_COINS
            repository.addCoins(bonusCoins)
        }

        return bonusCoins
    }
}
