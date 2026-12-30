package com.example.ui.modules

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DoneAll
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.ui.components.HudActionButton
import com.example.ui.components.HudPanelCard
import com.example.ui.components.HudSectionHeader
import com.example.ui.components.HudStatusPill
import com.example.ui.model.BankayOsUiState
import com.example.ui.model.NotificationCategory
import com.example.ui.model.NotificationSeverity
import com.example.ui.theme.BankayTheme

@Composable
fun NotificationsModule(
    state: BankayOsUiState,
    onFilterChange: (NotificationCategory) -> Unit,
    onMarkRead: (String) -> Unit,
    onMarkAllRead: () -> Unit,
    onClearAll: () -> Unit
) {
    val tokens = BankayTheme.tokens
    val filtered = if (state.notificationFilter == NotificationCategory.ALL) {
        state.notifications
    } else {
        state.notifications.filter { it.category == state.notificationFilter }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        HudSectionHeader(
            code = "EVT-09 · EVENTOS",
            title = "Centro de alertas (${state.unreadNotificationsCount} sin leer)"
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            NotificationCategory.entries.forEach { cat ->
                FilterChip(
                    selected = state.notificationFilter == cat,
                    onClick = { onFilterChange(cat) },
                    label = { Text(cat.label, style = MaterialTheme.typography.labelMedium) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = tokens.accent.copy(alpha = 0.20f),
                        selectedLabelColor = tokens.accentSoft
                    ),
                    modifier = Modifier.testTag("notif_filter_${cat.name.lowercase()}")
                )
            }
        }

        if (state.notifications.isNotEmpty()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                HudActionButton(
                    label = "Marcar leídas",
                    icon = Icons.Outlined.DoneAll,
                    onClick = onMarkAllRead,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("notif_mark_all_read")
                )
                HudActionButton(
                    label = "Limpiar",
                    icon = Icons.Outlined.DeleteOutline,
                    onClick = onClearAll,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("notif_clear_all")
                )
            }
        }

        if (filtered.isEmpty()) {
            HudPanelCard(padding = 24.dp) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.NotificationsNone,
                        contentDescription = null,
                        tint = tokens.textMuted,
                        modifier = Modifier.size(34.dp)
                    )
                    Text(
                        text = "Sin alertas en esta categoría",
                        style = MaterialTheme.typography.titleMedium,
                        color = tokens.textPrimary
                    )
                    Text(
                        text = "Los eventos reales del sistema aparecerán aquí automáticamente.",
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.textSecondary,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            filtered.forEach { entry ->
                val severityColor = when (entry.severity) {
                    NotificationSeverity.INFO -> tokens.accent
                    NotificationSeverity.WARNING -> tokens.statusWarning
                    NotificationSeverity.OFFLINE -> tokens.statusOffline
                }
                HudPanelCard(
                    accentBorder = !entry.isRead,
                    padding = 12.dp,
                    modifier = Modifier
                        .clickable { onMarkRead(entry.id) }
                        .testTag("notif_item_${entry.id}")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        HudStatusPill(
                            label = "${entry.category.label.uppercase()} · ${entry.severity.label}",
                            dotColor = severityColor
                        )
                        Text(
                            text = entry.timestampLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = tokens.textMuted
                        )
                    }
                    Text(
                        text = entry.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = if (entry.isRead) tokens.textSecondary else tokens.textPrimary
                    )
                    Text(
                        text = entry.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.textSecondary
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}
