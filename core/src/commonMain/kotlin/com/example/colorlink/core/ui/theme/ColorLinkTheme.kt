package com.example.colorlink.core.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import com.example.colorlink.domain.model.ThemeMode

@Composable
fun ColorLinkTheme(
    themeMode: ThemeMode = ThemeMode.Dark,
    content: @Composable () -> Unit
) {
    val colors = DarkColorPalette
    ProvideUiScale {
        val typography = colorLinkTypography()
        val spacing = colorLinkSpacing()
        CompositionLocalProvider(
            LocalColorLinkColors provides colors,
            LocalColorLinkTypography provides typography,
            LocalColorLinkSpacing provides spacing,
            LocalColorLinkShapes provides ColorLinkShapes(),
            content = content
        )
    }
}

object ColorLinkTheme {
    val colors: ColorLinkColors
        @Composable
        @ReadOnlyComposable
        get() = LocalColorLinkColors.current

    val typography: ColorLinkTypography
        @Composable
        get() = LocalColorLinkTypography.current ?: colorLinkTypography()

    val spacing: ColorLinkSpacing
        @Composable
        get() = LocalColorLinkSpacing.current ?: colorLinkSpacing()

    val shapes: ColorLinkShapes
        @Composable
        @ReadOnlyComposable
        get() = LocalColorLinkShapes.current
}
