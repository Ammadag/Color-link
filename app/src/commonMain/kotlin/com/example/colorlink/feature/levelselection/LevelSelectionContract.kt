package com.example.colorlink.feature.levelselection

import androidx.compose.runtime.Immutable
import com.example.colorlink.domain.model.LevelPack
import com.example.colorlink.domain.model.LevelWithProgress
import com.example.colorlink.ui.navigation.MainTab

@Immutable
data class LevelSelectionState(
    val isLoading: Boolean = false,
    val packs: List<LevelPack> = emptyList(),
    val levels: List<LevelWithProgress> = emptyList(),
    val coins: Int = 0,
    val hints: Int = 0,
    val selectedPackId: String = "warmup",
    val completedCount: Int = 0,
    val totalCount: Int = 0,
    val starsEarned: Int = 0,
    val completedPackIds: Set<String> = emptySet(),
    val errorMessage: String? = null
)

sealed interface LevelSelectionIntent {
    data object LoadLevels : LevelSelectionIntent
    data class PackSelected(val packId: String) : LevelSelectionIntent
    data class LevelClicked(val levelId: String) : LevelSelectionIntent
    data object BackClicked : LevelSelectionIntent
    data class TabClicked(val tab: MainTab) : LevelSelectionIntent
}

sealed interface LevelSelectionEvent {
    data class NavigateToGameplay(val levelId: String) : LevelSelectionEvent
    data object NavigateBack : LevelSelectionEvent
    data object NavigateToHome : LevelSelectionEvent
    data object NavigateToSettings : LevelSelectionEvent
}
