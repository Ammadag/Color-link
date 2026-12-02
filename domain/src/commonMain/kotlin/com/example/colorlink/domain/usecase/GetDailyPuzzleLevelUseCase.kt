package com.example.colorlink.domain.usecase

import com.example.colorlink.domain.model.Level
import com.example.colorlink.domain.repository.LevelRepository
import kotlinx.datetime.Clock
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

class GetDailyPuzzleLevelUseCase(
    private val levelRepository: LevelRepository,
    private val clock: Clock,
    private val timeZone: TimeZone = TimeZone.currentSystemDefault()
) {
    suspend operator fun invoke(date: LocalDate? = null): Level {
        val targetDate = date ?: clock.now().toLocalDateTime(timeZone).date
        val dateString = targetDate.toString()
        val dateSeed = targetDate.year * 10000 + targetDate.monthNumber * 100 + targetDate.dayOfMonth

        val packIds = levelRepository.getPackIds()
        val allLevels = mutableListOf<Level>()
        for (packId in packIds) {
            allLevels.addAll(levelRepository.getLevelsByPack(packId))
        }

        if (allLevels.isEmpty()) {
            throw IllegalStateException("No levels available for daily puzzle")
        }

        val selectedIndex = (dateSeed % allLevels.size + allLevels.size) % allLevels.size
        val template = allLevels[selectedIndex]

        return template.copy(
            id = "daily_$dateString",
            number = targetDate.dayOfMonth
        )
    }
}
