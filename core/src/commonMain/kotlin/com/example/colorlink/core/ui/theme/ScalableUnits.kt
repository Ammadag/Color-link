package com.example.colorlink.core.ui.theme

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Scale factor = smallest screen side (dp) / 300, matching the former sdp/ssp libraries. */
val LocalUiScale = staticCompositionLocalOf { 1.2f } // 360dp phone default (used by previews)

private const val SDP_BASE_WIDTH_DP = 300f

@Composable
fun ProvideUiScale(content: @Composable () -> Unit) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val smallestSide = minOf(maxWidth.value, maxHeight.value)
        CompositionLocalProvider(LocalUiScale provides smallestSide / SDP_BASE_WIDTH_DP) {
            content()
        }
    }
}

@Composable
@ReadOnlyComposable
fun Int.sdp(): Dp = (this * LocalUiScale.current).dp

@Composable
@ReadOnlyComposable
fun Int.ssp(): TextUnit = (this * LocalUiScale.current).sp

@Composable
@ReadOnlyComposable
fun Int.mdp(): Dp = (this * LocalUiScale.current * 300f / 390f).dp

@Composable
@ReadOnlyComposable
fun Float.mdp(): Dp = (this * LocalUiScale.current * 300f / 390f).dp

@Composable
@ReadOnlyComposable
fun Double.mdp(): Dp = (this.toFloat() * LocalUiScale.current * 300f / 390f).dp

@Composable
@ReadOnlyComposable
fun Int.msp(): TextUnit = (this * LocalUiScale.current * 300f / 390f).sp

@Composable
@ReadOnlyComposable
fun Float.msp(): TextUnit = (this * LocalUiScale.current * 300f / 390f).sp

@Composable
@ReadOnlyComposable
fun Double.msp(): TextUnit = (this.toFloat() * LocalUiScale.current * 300f / 390f).sp
