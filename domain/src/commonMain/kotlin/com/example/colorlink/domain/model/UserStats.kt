package com.example.colorlink.domain.model

data class UserStats(
    val hints: Int,
    val streaks: Int,
    val coins: Int,
    val linkIq: Double = 100.0,
    val selectedDotSkin: String = "classic",
    val unlockedDotSkins: Set<String> = setOf("classic"),
    val selectedBoardTheme: String = "classic",
    val unlockedBoardThemes: Set<String> = setOf("classic"),
    val lastDailyHintEpochDay: Long? = null,
    val claimedPackBonuses: Set<String> = emptySet(),
    val lastPlayedDate: Long? = null
)
