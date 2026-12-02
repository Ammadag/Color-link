package com.example.colorlink.domain.repository

import com.example.colorlink.domain.model.UserStats
import kotlinx.coroutines.flow.Flow

interface UserStatsRepository {
    fun getUserStats(): Flow<UserStats>
    suspend fun updateHints(hints: Int)
    suspend fun updateStreaks(streaks: Int)
    suspend fun updateCoins(coins: Int)
    suspend fun updateLinkIq(value: Double)
    suspend fun addCoins(delta: Int)
    suspend fun addHints(delta: Int)
    suspend fun spendCoins(amount: Int): Boolean
    suspend fun selectDotSkin(id: String)
    suspend fun unlockDotSkin(id: String)
    suspend fun selectBoardTheme(id: String)
    suspend fun unlockBoardTheme(id: String)
    suspend fun updateLastDailyHintEpochDay(epochDay: Long)
    suspend fun addClaimedPackBonus(packId: String)
    suspend fun updateLastPlayedDate(timestamp: Long)
}
