package com.example.colorlink.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import com.example.colorlink.feature.gameplay.GameplayRoute
import com.example.colorlink.feature.home.HomeRoute
import com.example.colorlink.feature.levelselection.LevelSelectionRoute
import com.example.colorlink.feature.onboarding.OnboardingRoute
import com.example.colorlink.feature.settings.SettingsRoute
import com.example.colorlink.feature.splash.SplashRoute

@Composable
fun AppNavHost(
    navController: NavHostController,
    modifier: Modifier = Modifier
) {
    NavHost(
        navController = navController,
        startDestination = AppDestination.Splash,
        modifier = modifier
    ) {
        composable<AppDestination.Splash> {
            SplashRoute(
                onNavigateToOnboarding = {
                    navController.navigate(AppDestination.Onboarding) {
                        popUpTo<AppDestination.Splash> { inclusive = true }
                    }
                },
                onNavigateToHome = {
                    navController.navigate(AppDestination.Home) {
                        popUpTo<AppDestination.Splash> { inclusive = true }
                    }
                }
            )
        }

        composable<AppDestination.Onboarding> {
            OnboardingRoute(
                onNavigateToHome = {
                    navController.navigate(AppDestination.Home) {
                        popUpTo<AppDestination.Onboarding> { inclusive = true }
                    }
                }
            )
        }

        composable<AppDestination.Home> {
            HomeRoute(
                onNavigateToGameplay = { levelId ->
                    navController.navigate(AppDestination.Gameplay(levelId))
                },
                onNavigateToLevelSelection = { packId ->
                    navController.navigate(AppDestination.LevelSelection) {
                        launchSingleTop = true
                    }
                },
                onNavigateToDailyPuzzle = {
                    // Navigate to Daily Puzzle when implemented
                },
                onNavigateToSettings = {
                    navController.navigate(AppDestination.Settings) {
                        launchSingleTop = true
                    }
                }
            )
        }

        composable<AppDestination.LevelSelection> {
            LevelSelectionRoute(
                onNavigateToGameplay = { levelId ->
                    navController.navigate(AppDestination.Gameplay(levelId))
                },
                onNavigateToHome = {
                    navController.navigate(AppDestination.Home) {
                        popUpTo<AppDestination.Home> { inclusive = true }
                        launchSingleTop = true
                    }
                },
                onNavigateToSettings = {
                    navController.navigate(AppDestination.Settings) {
                        launchSingleTop = true
                    }
                },
                onBack = {
                    navController.popBackStack()
                }
            )
        }

        composable<AppDestination.Gameplay> { backStackEntry ->
            val destination = backStackEntry.toRoute<AppDestination.Gameplay>()
            GameplayRoute(
                levelId = destination.levelId,
                onBack = {
                    navController.popBackStack()
                },
                onNavigateToLevelSelection = {
                    navController.navigate(AppDestination.LevelSelection) {
                        popUpTo<AppDestination.Gameplay> { inclusive = true }
                    }
                },
                onNavigateToGameplay = { nextLevelId ->
                    navController.navigate(AppDestination.Gameplay(nextLevelId)) {
                        popUpTo<AppDestination.Gameplay> { inclusive = true }
                    }
                }
            )
        }

        composable<AppDestination.Settings> {
            SettingsRoute(
                onNavigateToHome = {
                    navController.navigate(AppDestination.Home) {
                        popUpTo<AppDestination.Home> { inclusive = true }
                        launchSingleTop = true
                    }
                },
                onNavigateToLevelSelection = {
                    navController.navigate(AppDestination.LevelSelection) {
                        launchSingleTop = true
                    }
                },
                onBack = {
                    navController.popBackStack()
                }
            )
        }
    }
}
