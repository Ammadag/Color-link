package com.example.colorlink.core.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.example.colorlink.core.resources.Res
import com.example.colorlink.core.resources.inter_bold
import com.example.colorlink.core.resources.inter_medium
import com.example.colorlink.core.resources.inter_regular
import com.example.colorlink.core.resources.inter_semibold
import com.example.colorlink.core.resources.space_grotesk_bold
import com.example.colorlink.core.resources.space_grotesk_medium
import com.example.colorlink.core.resources.space_grotesk_semibold
import org.jetbrains.compose.resources.Font

@Composable
fun spaceGroteskFontFamily(): FontFamily {
    return FontFamily(
        Font(Res.font.space_grotesk_medium, FontWeight.Medium),
        Font(Res.font.space_grotesk_semibold, FontWeight.SemiBold),
        Font(Res.font.space_grotesk_bold, FontWeight.Bold)
    )
}

@Composable
fun interFontFamily(): FontFamily {
    return FontFamily(
        Font(Res.font.inter_regular, FontWeight.Normal),
        Font(Res.font.inter_medium, FontWeight.Medium),
        Font(Res.font.inter_semibold, FontWeight.SemiBold),
        Font(Res.font.inter_bold, FontWeight.Bold)
    )
}

@Immutable
data class ColorLinkTypography(
    val displayLg: TextStyle,
    val headlineLg: TextStyle,
    val headlineMd: TextStyle,
    val titleMd: TextStyle,
    val bodyLg: TextStyle,
    val bodyMd: TextStyle,
    val labelLg: TextStyle,
    val labelSm: TextStyle,
    val number: TextStyle
)

@Composable
fun colorLinkTypography(): ColorLinkTypography {
    val sgFont = spaceGroteskFontFamily()
    val interFont = interFontFamily()

    return ColorLinkTypography(
        displayLg = TextStyle(
            fontFamily = sgFont,
            fontWeight = FontWeight.Bold,
            fontSize = 36.msp(),
            lineHeight = 40.msp(),
            letterSpacing = (-0.5).msp()
        ),
        headlineLg = TextStyle(
            fontFamily = sgFont,
            fontWeight = FontWeight.Bold,
            fontSize = 26.msp(),
            lineHeight = 30.msp()
        ),
        headlineMd = TextStyle(
            fontFamily = sgFont,
            fontWeight = FontWeight.Bold,
            fontSize = 21.msp(),
            lineHeight = 26.msp()
        ),
        titleMd = TextStyle(
            fontFamily = sgFont,
            fontWeight = FontWeight.Bold,
            fontSize = 17.msp(),
            lineHeight = 22.msp()
        ),
        bodyLg = TextStyle(
            fontFamily = interFont,
            fontWeight = FontWeight.Medium,
            fontSize = 15.msp(),
            lineHeight = 22.msp()
        ),
        bodyMd = TextStyle(
            fontFamily = interFont,
            fontWeight = FontWeight.Normal,
            fontSize = 13.5.msp(),
            lineHeight = 19.msp()
        ),
        labelLg = TextStyle(
            fontFamily = interFont,
            fontWeight = FontWeight.SemiBold,
            fontSize = 13.msp(),
            lineHeight = 17.msp()
        ),
        labelSm = TextStyle(
            fontFamily = interFont,
            fontWeight = FontWeight.SemiBold,
            fontSize = 11.msp(),
            lineHeight = 14.msp(),
            letterSpacing = 1.4.msp()
        ),
        number = TextStyle(
            fontFamily = sgFont,
            fontWeight = FontWeight.Bold,
            fontFeatureSettings = "tnum"
        )
    )
}

val LocalColorLinkTypography = staticCompositionLocalOf<ColorLinkTypography?> { null }
