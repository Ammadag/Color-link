package com.example.colorlink.feature.levelselection

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun LevelSelectionRoute(
    initialPackId: String? = null,
    onNavigateToGameplay: (String) -> Unit,
    onNavigateToHome: () -> Unit,
    onNavigateToSettings: () -> Unit,
    onBack: () -> Unit,
    viewModel: LevelSelectionViewModel = koinViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(initialPackId) {
        if (initialPackId != null) {
            viewModel.handleIntent(LevelSelectionIntent.PackSelected(initialPackId))
        } else {
            viewModel.handleIntent(LevelSelectionIntent.LoadLevels)
        }
    }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is LevelSelectionEvent.NavigateToGameplay -> onNavigateToGameplay(event.levelId)
                LevelSelectionEvent.NavigateBack -> onBack()
                LevelSelectionEvent.NavigateToHome -> onNavigateToHome()
                LevelSelectionEvent.NavigateToSettings -> onNavigateToSettings()
            }
        }
    }

    LevelSelectionScreen(
        state = state,
        onIntent = viewModel::handleIntent
    )
}
