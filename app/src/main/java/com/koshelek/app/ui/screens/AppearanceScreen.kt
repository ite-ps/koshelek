package com.koshelek.app.ui.screens

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.koshelek.app.data.AppTheme
import com.koshelek.app.ui.components.BackTopBar
import com.koshelek.app.ui.components.FieldLabel

@Composable
fun AppearanceScreen(
    theme: AppTheme,
    dynamicColor: Boolean,
    onSetTheme: (AppTheme) -> Unit,
    onSetDynamic: (Boolean) -> Unit,
    onBack: () -> Unit,
) {
    val dynamicSupported = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    Scaffold(
        topBar = { BackTopBar("Оформление", onBack) },
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
        ) {
            Spacer(Modifier.height(8.dp))
            FieldLabel("Тема")
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                ),
            ) {
                Column(Modifier.padding(vertical = 6.dp)) {
                    ThemeOption(
                        title = "Системная",
                        subtitle = "Как в настройках Android",
                        icon = Icons.Rounded.BrightnessAuto,
                        selected = theme == AppTheme.SYSTEM,
                        onClick = { onSetTheme(AppTheme.SYSTEM) },
                    )
                    ThemeOption(
                        title = "Светлая",
                        subtitle = "Всегда светлое оформление",
                        icon = Icons.Rounded.LightMode,
                        selected = theme == AppTheme.LIGHT,
                        onClick = { onSetTheme(AppTheme.LIGHT) },
                    )
                    ThemeOption(
                        title = "Тёмная",
                        subtitle = "Всегда тёмное оформление",
                        icon = Icons.Rounded.DarkMode,
                        selected = theme == AppTheme.DARK,
                        onClick = { onSetTheme(AppTheme.DARK) },
                    )
                }
            }

            Spacer(Modifier.height(20.dp))
            FieldLabel("Цвета")
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                ),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(enabled = dynamicSupported) {
                            onSetDynamic(!dynamicColor)
                        }
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        Icons.Rounded.Palette,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Цвета обоев", style = MaterialTheme.typography.bodyLarge)
                        Text(
                            if (dynamicSupported) {
                                "Динамическая палитра Material You (Android 12+)"
                            } else {
                                "Недоступно на этой версии Android — используется фирменная палитра"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Switch(
                        checked = dynamicColor && dynamicSupported,
                        onCheckedChange = { onSetDynamic(it) },
                        enabled = dynamicSupported,
                    )
                }
            }

            Spacer(Modifier.height(20.dp))
            FieldLabel("Палитра")
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                ),
            ) {
                Column(Modifier.padding(18.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        PaletteDot(MaterialTheme.colorScheme.primary)
                        PaletteDot(MaterialTheme.colorScheme.secondary)
                        PaletteDot(MaterialTheme.colorScheme.tertiary)
                        PaletteDot(MaterialTheme.colorScheme.primaryContainer)
                        PaletteDot(MaterialTheme.colorScheme.tertiaryContainer)
                        PaletteDot(MaterialTheme.colorScheme.errorContainer)
                    }
                    Spacer(Modifier.height(12.dp))
                    Text(
                        if (dynamicSupported && dynamicColor) {
                            "Цвета подобраны из обоев. Палитра меняется вместе с ними."
                        } else {
                            "Фирменная зелёная палитра приложения в стиле Material You."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun ThemeOption(
    title: String,
    subtitle: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = if (selected) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        RadioButton(selected = selected, onClick = null)
    }
}

@Composable
private fun PaletteDot(color: Color) {
    androidx.compose.foundation.layout.Box(
        Modifier
            .size(38.dp)
            .clip(CircleShape)
            .background(color)
    )
}
