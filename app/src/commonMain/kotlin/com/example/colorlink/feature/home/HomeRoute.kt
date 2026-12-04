package com.example.colorlink.feature.home

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun HomeRoute(
    onNavigateToGameplay: (String) -> Unit,
    onNavigateToLevelSelection: (String?) -> Unit,
    onNavigateToDailyPuzzle: () -> Unit,
    onNavigateToSettings: () -> Unit,
    viewModel: HomeViewModel = koinViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.handleIntent(HomeIntent.Refresh)
    }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is HomeEvent.NavigateToGameplay -> onNavigateToGameplay(event.levelId)
                is HomeEvent.NavigateToLevelSelection -> onNavigateToLevelSelection(event.packId)
                HomeEvent.NavigateToDailyPuzzle -> onNavigateToDailyPuzzle()
                HomeEvent.NavigateToSettings -> onNavigateToSettings()
            }
        }
    }

    HomeScreen(
        state = state,
        onIntent = viewModel::handleIntent
    )
}
