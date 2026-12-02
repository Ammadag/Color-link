package com.example.colorlink.ui.navigation

import kotlinx.serialization.Serializable

sealed interface AppDestination {
    @Serializable data object Splash : AppDestination
    @Serializable data object Onboarding : AppDestination
    @Serializable data object Home : AppDestination
    @Serializable data object LevelSelection : AppDestination
    @Serializable data class Gameplay(val levelId: String) : AppDestination
    @Serializable data object Settings : AppDestination
}

/** Bottom-navigation tabs. ViewModels use this instead of route strings. */
enum class MainTab { Home, Levels, Settings }
