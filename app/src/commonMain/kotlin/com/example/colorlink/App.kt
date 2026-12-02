package com.example.colorlink

import androidx.compose.runtime.Composable
import androidx.navigation.compose.rememberNavController
import com.example.colorlink.core.ui.theme.ColorLinkTheme
import com.example.colorlink.ui.navigation.AppNavHost

@Composable
fun App() {
    ColorLinkTheme {
        val navController = rememberNavController()
        AppNavHost(navController = navController)
    }
}
