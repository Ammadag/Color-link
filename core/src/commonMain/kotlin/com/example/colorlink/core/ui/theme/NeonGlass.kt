package com.example.colorlink.core.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

object NeonGlass {
    val Ground = Color(0xFF060A18)
    val TextStrong = Color(0xFFFFFFFF)
    val Text = Color(0xFFE8ECFA)
    val TextMuted = Color(0xFFA3ACC9)
    val TextFaint = Color(0xFF8E97B5)

    val AccentTop = Color(0xFF8FB2FF)
    val AccentBottom = Color(0xFF4D7CFF)
    val AccentGradient = Brush.verticalGradient(listOf(AccentTop, AccentBottom))
    val OnAccentText = Color(0xFF061033)
    val AccentGlow = Color(0xFF4D7CFF).copy(alpha = 0.45f)

    val Lavender = Color(0xFFCDB8FF)
    val Positive = Color(0xFF8FEA9A)
    val Gold = Color(0xFFFEDC34)

    val HintInner = Color(0xFFB9F4FF)
    val HintMid = Color(0xFF50DFFC)
    val HintOuter = Color(0xFF1593B5)
    val HintIcon = Color(0xFF052B36)

    val WellColor = Color(0xFF030614).copy(alpha = 0.55f)
}
