package com.example.colorlink.feature.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun SettingsRoute(
    onNavigateToHome: () -> Unit,
    onNavigateToLevelSelection: () -> Unit,
    onBack: () -> Unit,
    viewModel: SettingsViewModel = koinViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.handleIntent(SettingsIntent.LoadSettings)
    }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                SettingsEvent.NavigateBack -> onBack()
                SettingsEvent.NavigateToHome -> onNavigateToHome()
                SettingsEvent.NavigateToLevelSelection -> onNavigateToLevelSelection()
            }
        }
    }

    SettingsScreen(
        state = state,
        onIntent = viewModel::handleIntent
    )
}
