package com.example.colorlink.core.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.example.colorlink.core.ui.theme.ColorLinkTheme
import com.example.colorlink.core.ui.theme.NeonGlass
import com.example.colorlink.core.ui.theme.mdp
import com.example.colorlink.core.ui.theme.msp

@Composable
fun CoinIcon(modifier: Modifier = Modifier.size(17.mdp())) {
    Canvas(modifier = modifier) {
        val radius = size.minDimension / 2f
        val center = Offset(size.width / 2f, size.height / 2f)
        drawCircle(color = NeonGlass.Gold, radius = radius, center = center)
        drawCircle(color = NeonGlass.Ground, radius = radius * 0.65f, center = center, style = Stroke(width = radius * 0.25f))
    }
}

enum class CurrencyPillType {
    Coin, Hint
}

@Composable
fun CurrencyPill(
    type: CurrencyPillType,
    value: String,
    modifier: Modifier = Modifier
) {
    val description = if (type == CurrencyPillType.Coin) "$value coins" else "$value hints"

    GlassSurface(
        modifier = modifier
            .height(34.mdp())
            .semantics { this.contentDescription = description },
        shape = CircleShape,
        blur = false,
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier.padding(start = 9.mdp(), end = 12.mdp()),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (type == CurrencyPillType.Coin) {
                CoinIcon(modifier = Modifier.size(17.mdp()))
            } else {
                Icon(
                    imageVector = Icons.Default.Lightbulb,
                    contentDescription = null,
                    tint = Color(0xFF50DFFC),
                    modifier = Modifier.size(17.mdp())
                )
            }
            Spacer(modifier = Modifier.width(6.mdp()))
            Text(
                text = value,
                style = ColorLinkTheme.typography.number.copy(fontSize = 14.msp()),
                color = NeonGlass.Text
            )
        }
    }
}

@Composable
fun ColorLinkStatBadge(
    icon: ImageVector,
    value: String,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier
) {
    CurrencyPill(
        type = if (contentColor == NeonGlass.Gold || contentColor == ColorLinkTheme.colors.gameYellow) CurrencyPillType.Coin else CurrencyPillType.Hint,
        value = value,
        modifier = modifier
    )
}
