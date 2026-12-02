package com.example.colorlink.domain.usecase

import com.example.colorlink.domain.model.Economy
import com.example.colorlink.domain.repository.UserStatsRepository
import kotlinx.coroutines.flow.first
import kotlinx.datetime.Clock
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

class ClaimDailyHintUseCase(
    private val userStatsRepository: UserStatsRepository,
    private val clock: Clock,
    private val timeZone: TimeZone = TimeZone.currentSystemDefault()
) {
    suspend fun isAvailable(): Boolean {
        val stats = userStatsRepository.getUserStats().first()
        val todayEpochDay = clock.now().toLocalDateTime(timeZone).date.toEpochDays().toLong()
        return stats.lastDailyHintEpochDay != todayEpochDay
    }

    suspend operator fun invoke(): Boolean {
        if (!isAvailable()) return false
        val todayEpochDay = clock.now().toLocalDateTime(timeZone).date.toEpochDays().toLong()
        userStatsRepository.addHints(Economy.DAILY_FREE_HINTS)
        userStatsRepository.updateLastDailyHintEpochDay(todayEpochDay)
        return true
    }
}
