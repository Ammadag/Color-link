package com.example.colorlink.core.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import com.example.colorlink.core.ui.theme.ColorLinkTheme
import com.example.colorlink.core.ui.theme.mdp
import com.example.colorlink.core.ui.theme.msp

data class BottomNavItem(
    val label: String,
    val icon: ImageVector,
    val route: String
)

@Composable
fun ColorLinkBottomNavBar(
    items: List<BottomNavItem>,
    currentRoute: String?,
    onItemClick: (BottomNavItem) -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val insetPx = with(density) { 18.mdp().toPx() }
    Box(
        modifier = modifier
            .navigationBarsPadding()
            .fillMaxWidth()
            .padding(horizontal = 20.mdp(), vertical = 20.mdp()),
        contentAlignment = Alignment.Center
    ) {
        GlassSurface(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.mdp()),
            shape = RoundedCornerShape(24.mdp()),
            strong = true
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(4.mdp()),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                items.forEach { item ->
                    val isSelected = currentRoute == item.route

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(50.mdp())
                            .semantics {
                                this.role = Role.Tab
                                this.selected = isSelected
                            }
                            .then(
                                if (isSelected) {
                                    Modifier
                                        .shadow(
                                            elevation = 8.mdp(),
                                            shape = RoundedCornerShape(18.mdp()),
                                            spotColor = Color(0xFF6E8CFF).copy(alpha = 0.25f),
                                            ambientColor = Color(0xFF6E8CFF).copy(alpha = 0.25f)
                                        )
                                        .clip(RoundedCornerShape(18.mdp()))
                                        .background(Color(0xFF8CA5FF).copy(alpha = 0.16f))
                                } else Modifier
                            )
                            .clickable { onItemClick(item) },
                        contentAlignment = Alignment.Center
                    ) {
                        if (isSelected) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                drawLine(
                                    color = Color.White.copy(alpha = 0.18f),
                                    start = Offset(insetPx, 0.5f),
                                    end = Offset(size.width - insetPx, 0.5f),
                                    strokeWidth = 1f
                                )
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = item.icon,
                                contentDescription = item.label,
                                tint = if (isSelected) Color(0xFFDCE5FF) else Color(0xFF98A1BF),
                                modifier = Modifier.size(21.mdp())
                            )
                            Spacer(modifier = Modifier.size(3.mdp()))
                            Text(
                                text = item.label,
                                style = ColorLinkTheme.typography.labelLg.copy(fontSize = 11.5.msp()),
                                color = if (isSelected) Color(0xFFDCE5FF) else Color(0xFF98A1BF)
                            )
                        }
                    }
                }
            }
        }
    }
}
