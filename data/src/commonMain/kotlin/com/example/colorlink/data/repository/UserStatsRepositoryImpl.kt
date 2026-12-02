package com.example.colorlink.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import com.example.colorlink.domain.model.Economy
import com.example.colorlink.domain.model.UserStats
import com.example.colorlink.domain.repository.UserStatsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class UserStatsRepositoryImpl(
    private val dataStore: DataStore<Preferences>
) : UserStatsRepository {

    private object Keys {
        val hints = intPreferencesKey("user_hints")
        val streaks = intPreferencesKey("user_streaks")
        val coins = intPreferencesKey("user_coins")
        val linkIq = doublePreferencesKey("user_link_iq")
        val selectedDotSkin = stringPreferencesKey("selected_dot_skin")
        val unlockedDotSkins = stringSetPreferencesKey("unlocked_dot_skins")
        val selectedBoardTheme = stringPreferencesKey("selected_board_theme")
        val unlockedBoardThemes = stringSetPreferencesKey("unlocked_board_themes")
        val lastDailyHintEpochDay = longPreferencesKey("user_last_daily_hint_day")
        val claimedPackBonuses = stringSetPreferencesKey("user_claimed_pack_bonuses")
        val lastPlayedDate = longPreferencesKey("last_played_date")
    }

    override fun getUserStats(): Flow<UserStats> = dataStore.data.map { preferences ->
        UserStats(
            hints = preferences[Keys.hints] ?: Economy.STARTING_HINTS,
            streaks = preferences[Keys.streaks] ?: 0,
            coins = preferences[Keys.coins] ?: 0,
            linkIq = preferences[Keys.linkIq] ?: 100.0,
            selectedDotSkin = preferences[Keys.selectedDotSkin] ?: "classic",
            unlockedDotSkins = preferences[Keys.unlockedDotSkins] ?: setOf("classic"),
            selectedBoardTheme = preferences[Keys.selectedBoardTheme] ?: "classic",
            unlockedBoardThemes = preferences[Keys.unlockedBoardThemes] ?: setOf("classic"),
            lastDailyHintEpochDay = preferences[Keys.lastDailyHintEpochDay],
            claimedPackBonuses = preferences[Keys.claimedPackBonuses] ?: emptySet(),
            lastPlayedDate = preferences[Keys.lastPlayedDate]
        )
    }

    override suspend fun updateHints(hints: Int) {
        dataStore.edit { preferences ->
            preferences[Keys.hints] = hints
        }
    }

    override suspend fun updateStreaks(streaks: Int) {
        dataStore.edit { preferences ->
            preferences[Keys.streaks] = streaks
        }
    }

    override suspend fun updateCoins(coins: Int) {
        dataStore.edit { preferences ->
            preferences[Keys.coins] = coins
        }
    }

    override suspend fun updateLinkIq(value: Double) {
        dataStore.edit { preferences ->
            preferences[Keys.linkIq] = value
        }
    }

    override suspend fun addCoins(delta: Int) {
        dataStore.edit { preferences ->
            val current = preferences[Keys.coins] ?: 0
            preferences[Keys.coins] = maxOf(0, current + delta)
        }
    }

    override suspend fun addHints(delta: Int) {
        dataStore.edit { preferences ->
            val current = preferences[Keys.hints] ?: Economy.STARTING_HINTS
            preferences[Keys.hints] = maxOf(0, current + delta)
        }
    }

    override suspend fun spendCoins(amount: Int): Boolean {
        var success = false
        dataStore.edit { preferences ->
            val current = preferences[Keys.coins] ?: 0
            if (current >= amount) {
                preferences[Keys.coins] = current - amount
                success = true
            }
        }
        return success
    }

    override suspend fun selectDotSkin(id: String) {
        dataStore.edit { preferences ->
            preferences[Keys.selectedDotSkin] = id
        }
    }

    override suspend fun unlockDotSkin(id: String) {
        dataStore.edit { preferences ->
            val current = preferences[Keys.unlockedDotSkins] ?: setOf("classic")
            preferences[Keys.unlockedDotSkins] = current + id
            preferences[Keys.selectedDotSkin] = id
        }
    }

    override suspend fun selectBoardTheme(id: String) {
        dataStore.edit { preferences ->
            preferences[Keys.selectedBoardTheme] = id
        }
    }

    override suspend fun unlockBoardTheme(id: String) {
        dataStore.edit { preferences ->
            val current = preferences[Keys.unlockedBoardThemes] ?: setOf("classic")
            preferences[Keys.unlockedBoardThemes] = current + id
            preferences[Keys.selectedBoardTheme] = id
        }
    }

    override suspend fun updateLastDailyHintEpochDay(epochDay: Long) {
        dataStore.edit { preferences ->
            preferences[Keys.lastDailyHintEpochDay] = epochDay
        }
    }

    override suspend fun addClaimedPackBonus(packId: String) {
        dataStore.edit { preferences ->
            val current = preferences[Keys.claimedPackBonuses] ?: emptySet()
            preferences[Keys.claimedPackBonuses] = current + packId
        }
    }

    override suspend fun updateLastPlayedDate(timestamp: Long) {
        dataStore.edit { preferences ->
            preferences[Keys.lastPlayedDate] = timestamp
        }
    }
}
