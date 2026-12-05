package com.example.colorlink.feature.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.colorlink.core.ui.components.ColorLinkScaffold
import com.example.colorlink.core.ui.components.CurrencyPill
import com.example.colorlink.core.ui.components.CurrencyPillType
import com.example.colorlink.core.ui.components.GlassSurface
import com.example.colorlink.core.ui.theme.ColorLinkTheme
import com.example.colorlink.core.ui.theme.NeonGlass
import com.example.colorlink.core.ui.theme.mdp
import com.example.colorlink.feature.settings.SettingsState
import com.example.colorlink.ui.components.ColorLinkMainBottomNavBar
import com.example.colorlink.ui.navigation.MainTab

@Composable
fun SettingsScreen(
    state: SettingsState,
    onIntent: (SettingsIntent) -> Unit,
    modifier: Modifier = Modifier
) {
    ColorLinkScaffold(
        modifier = modifier,
        bottomBar = {
            ColorLinkMainBottomNavBar(
                currentTab = MainTab.Settings,
                onTabClick = { tab -> onIntent(SettingsIntent.TabClicked(tab)) }
            )
        }
    ) { _ ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.mdp()),
            verticalArrangement = Arrangement.spacedBy(12.mdp()),
            contentPadding = PaddingValues(top = 16.mdp(), bottom = 104.mdp())
        ) {
            // Header
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.mdp()),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Settings",
                        style = ColorLinkTheme.typography.headlineLg,
                        color = NeonGlass.TextStrong
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.mdp())) {
                        CurrencyPill(type = CurrencyPillType.Coin, value = "${state.coins}")
                        CurrencyPill(type = CurrencyPillType.Hint, value = "${state.hints}")
                    }
                }
            }

            // Subtitle
            item {
                Text(
                    text = "Customize your puzzle experience.",
                    style = ColorLinkTheme.typography.bodyMd,
                    color = NeonGlass.TextMuted
                )
            }

            // FEEDBACK SECTION
            item {
                SettingsSection(title = "FEEDBACK") {
                    SettingsToggleItem(
                        icon = Icons.AutoMirrored.Filled.VolumeUp,
                        label = "Sound Effects",
                        enabled = state.settings.soundEnabled,
                        onToggle = { onIntent(SettingsIntent.ToggleSound(it)) }
                    )
                    HorizontalDivider(color = Color.White.copy(alpha = 0.08f), thickness = 1.mdp())
                    SettingsToggleItem(
                        icon = Icons.Default.MusicNote,
                        label = "Background Music",
                        enabled = state.settings.musicEnabled,
                        onToggle = { onIntent(SettingsIntent.ToggleMusic(it)) }
                    )
                    HorizontalDivider(color = Color.White.copy(alpha = 0.08f), thickness = 1.mdp())
                    SettingsToggleItem(
                        icon = Icons.Default.Vibration,
                        label = "Haptic Feedback",
                        enabled = state.settings.hapticsEnabled,
                        onToggle = { onIntent(SettingsIntent.ToggleHaptics(it)) }
                    )
                }
            }

            // GAMEPLAY SECTION
            item {
                SettingsSection(title = "GAMEPLAY") {
                    SettingsToggleItem(
                        icon = Icons.Default.Visibility,
                        label = "Color-blind mode",
                        enabled = state.settings.colorBlindMode,
                        onToggle = { onIntent(SettingsIntent.ToggleColorBlindMode(it)) }
                    )
                }
            }

            // GENERAL SECTION
            item {
                SettingsSection(title = "GENERAL") {
                    SettingsToggleItem(
                        icon = Icons.Default.NotificationsNone,
                        label = "Notifications",
                        enabled = state.settings.notificationsEnabled,
                        onToggle = { onIntent(SettingsIntent.ToggleNotifications(it)) }
                    )
                    HorizontalDivider(color = Color.White.copy(alpha = 0.08f), thickness = 1.mdp())
                    SettingsClickItem(
                        icon = Icons.Default.Public,
                        label = "Language",
                        value = state.settings.language,
                        onClick = { /* Show language selector */ }
                    )
                }
            }

            // Footer
            item {
                Spacer(modifier = Modifier.height(12.mdp()))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "Privacy Policy",
                        style = ColorLinkTheme.typography.labelSm,
                        color = NeonGlass.TextMuted,
                        modifier = Modifier.clickable { }
                    )
                    Spacer(modifier = Modifier.width(16.mdp()))
                    Text(
                        text = "Terms of Service",
                        style = ColorLinkTheme.typography.labelSm,
                        color = NeonGlass.TextMuted,
                        modifier = Modifier.clickable { }
                    )
                }

                Spacer(modifier = Modifier.height(8.mdp()))

                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "VERSION 1.0.4",
                        style = ColorLinkTheme.typography.labelSm,
                        color = NeonGlass.TextFaint
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsSection(
    title: String,
    content: @Composable ColumnScope.() -> Unit
) {
    Column {
        Text(
            text = title,
            style = ColorLinkTheme.typography.labelSm,
            color = NeonGlass.Lavender,
            modifier = Modifier.padding(start = 12.mdp(), bottom = 8.mdp())
        )
        GlassSurface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.mdp()),
            blur = false
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 16.mdp()),
                content = content
            )
        }
    }
}

@Composable
private fun SettingsToggleItem(
    icon: ImageVector,
    label: String,
    enabled: Boolean,
    onToggle: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(56.mdp()),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = NeonGlass.TextMuted,
                modifier = Modifier.size(20.mdp())
            )
            Spacer(modifier = Modifier.width(14.mdp()))
            Text(
                text = label,
                style = ColorLinkTheme.typography.bodyLg,
                color = NeonGlass.TextStrong
            )
        }
        Switch(
            checked = enabled,
            onCheckedChange = onToggle,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = NeonGlass.AccentBottom,
                uncheckedThumbColor = Color.White.copy(alpha = 0.4f),
                uncheckedTrackColor = Color.White.copy(alpha = 0.1f),
                uncheckedBorderColor = Color.Transparent
            )
        )
    }
}

@Composable
private fun SettingsClickItem(
    icon: ImageVector,
    label: String,
    value: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(56.mdp())
            .clickable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = NeonGlass.TextMuted,
                modifier = Modifier.size(20.mdp())
            )
            Spacer(modifier = Modifier.width(14.mdp()))
            Text(
                text = label,
                style = ColorLinkTheme.typography.bodyLg,
                color = NeonGlass.TextStrong
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = value,
                style = ColorLinkTheme.typography.bodyMd,
                color = NeonGlass.TextMuted
            )
            Spacer(modifier = Modifier.width(6.mdp()))
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = NeonGlass.TextMuted,
                modifier = Modifier.size(18.mdp())
            )
        }
    }
}
