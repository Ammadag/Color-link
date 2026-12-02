package com.example.colorlink

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.rememberNavController
import com.example.colorlink.core.ui.theme.ColorLinkTheme
import com.example.colorlink.domain.model.Settings
import com.example.colorlink.domain.usecase.GetSettingsUseCase
import com.example.colorlink.ui.navigation.AppNavHost
import org.koin.compose.koinInject

@Composable
fun App(
    getSettingsUseCase: GetSettingsUseCase = koinInject()
) {
    val settings by getSettingsUseCase().collectAsStateWithLifecycle(initialValue = Settings())

    ColorLinkTheme(themeMode = settings.themeMode) {
        val navController = rememberNavController()
        AppNavHost(navController = navController)
    }
}
