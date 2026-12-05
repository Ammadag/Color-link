package com.example.colorlink.core.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.colorlink.core.ui.theme.ColorLinkTheme
import com.example.colorlink.core.ui.theme.NeonGlass
import com.example.colorlink.core.ui.theme.mdp
import com.example.colorlink.core.ui.theme.msp

@Composable
fun GlassButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    iconTint: Color = NeonGlass.Text,
    textColor: Color = NeonGlass.Text
) {
    GlassSurface(
        modifier = modifier.height(50.mdp()),
        shape = RoundedCornerShape(18.mdp()),
        contentAlignment = Alignment.Center,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.mdp()),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(18.mdp())
                )
                Spacer(modifier = Modifier.width(8.mdp()))
            }
            Text(
                text = text,
                style = ColorLinkTheme.typography.bodyLg.copy(fontSize = 15.msp()),
                color = textColor
            )
        }
    }
}

@Composable
fun GlassIconButton(
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
    iconTint: Color = NeonGlass.Text
) {
    GlassSurface(
        modifier = modifier.size(44.mdp()),
        shape = RoundedCornerShape(15.mdp()),
        blur = false,
        contentAlignment = Alignment.Center,
        onClick = onClick
    ) {
        Box(
            modifier = Modifier.size(44.mdp()),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = iconTint,
                modifier = Modifier.size(20.mdp())
            )
        }
    }
}
