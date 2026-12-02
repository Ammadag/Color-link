package com.example.colorlink.domain.model

data class UserStats(
    val hints: Int,
    val streaks: Int,
    val coins: Int,
    val linkIq: Double = 100.0,
    val lastDailyHintEpochDay: Long? = null,
    val claimedPackBonuses: Set<String> = emptySet(),
    val lastPlayedDate: Long? = null
)
