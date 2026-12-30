package com.example.ui.modules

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
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ui.components.HudActionButton
import com.example.ui.components.HudPanelCard
import com.example.ui.components.HudSectionHeader
import com.example.ui.components.HudStatusPill
import com.example.ui.components.TelemetryMetricTile
import com.example.ui.model.BankayAppId
import com.example.ui.model.BankayOsUiState
import com.example.ui.theme.BankayTheme

@Composable
fun ProCommandModule(
    state: BankayOsUiState,
    onSyncRolesAndAudit: () -> Unit,
    onOpenApp: (BankayAppId) -> Unit
) {
    val tokens = BankayTheme.tokens
    val fusion = state.fusion
    val canQuery = state.settings.backendBaseUrl.isNotBlank() && state.hasSessionCredentials

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        HudPanelCard(accentBorder = true) {
            HudSectionHeader(
                code = "ADM-04",
                title = "Gobierno multi-rol y auditoría",
                trailing = {
                    HudStatusPill(
                        label = if (fusion.roleCapabilities != null) "SINCRONIZADO" else "MODO LOCAL",
                        dotColor = if (fusion.roleCapabilities != null) tokens.statusActive else tokens.accent
                    )
                }
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TelemetryMetricTile(
                    label = "OPERADOR",
                    value = state.settings.operatorAlias,
                    modifier = Modifier.weight(1f)
                )
                TelemetryMetricTile(
                    label = "EVENTOS SESIÓN",
                    value = state.auditLog.size.toString(),
                    valueColor = tokens.accentSoft,
                    modifier = Modifier.weight(1f)
                )
                TelemetryMetricTile(
                    label = "TLS LOCAL",
                    value = if (state.settings.requireTlsOnly) "ON" else "OFF",
                    valueColor = if (state.settings.requireTlsOnly) tokens.statusActive else tokens.statusWarning,
                    modifier = Modifier.weight(1f)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                HudActionButton(
                    label = if (fusion.isLoadingPro) "Cargando..." else "Sincronizar roles",
                    icon = Icons.Outlined.Refresh,
                    enabled = canQuery && !fusion.isLoadingPro,
                    onClick = onSyncRolesAndAudit,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("pro_sync_roles")
                )
                HudActionButton(
                    label = "Ajustes",
                    icon = Icons.Outlined.Settings,
                    onClick = { onOpenApp(BankayAppId.SETTINGS) },
                    modifier = Modifier.testTag("pro_cmd_open_settings")
                )
            }
            if (fusion.isLoadingPro) {
                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = tokens.accent)
            }
            fusion.proError?.let { err ->
                Text(err, style = MaterialTheme.typography.labelSmall, color = tokens.statusWarning)
            }
        }

        // Real /bankay/v1/roles/capabilities matrix
        fusion.roleCapabilities?.let { caps ->
            HudPanelCard(accentBorder = true) {
                HudSectionHeader(
                    code = "GET /roles/capabilities",
                    title = "Capacidades WP (UID ${caps.userId})"
                )
                caps.capabilities.forEachIndexed { idx, (name, allowed) ->
                    if (idx > 0) HorizontalDivider(thickness = 1.dp, color = tokens.hairline.copy(alpha = 0.4f))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = name,
                            style = MaterialTheme.typography.labelSmall,
                            color = tokens.textPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        HudStatusPill(
                            label = if (allowed) "PERMITIDO" else "DENEGADO",
                            dotColor = if (allowed) tokens.statusActive else tokens.statusIdle
                        )
                    }
                }
            }
        }

        // Real /bankay/v1/roles/audit remote events
        if (fusion.remoteAudit.isNotEmpty()) {
            HudPanelCard {
                HudSectionHeader(
                    code = "GET /roles/audit",
                    title = "Auditoría remota (${fusion.remoteAudit.size})"
                )
                fusion.remoteAudit.take(15).forEachIndexed { idx, item ->
                    if (idx > 0) HorizontalDivider(thickness = 1.dp, color = tokens.hairline.copy(alpha = 0.4f))
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(item.event, style = MaterialTheme.typography.labelSmall, color = tokens.accent)
                            Text(item.timestamp, style = MaterialTheme.typography.labelSmall, color = tokens.textMuted)
                        }
                        if (item.detail.isNotBlank()) {
                            Text(item.detail, style = MaterialTheme.typography.bodySmall, color = tokens.textSecondary)
                        }
                    }
                }
            }
        }

        // Real local session audit log
        HudPanelCard {
            HudSectionHeader(
                code = "AUDITORÍA LOCAL",
                title = "Registro real de esta sesión"
            )
            state.auditLog.take(12).forEachIndexed { index, entry ->
                if (index > 0) {
                    HorizontalDivider(thickness = 1.dp, color = tokens.hairline.copy(alpha = 0.5f))
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "${entry.timestampLabel} · ${entry.moduleCode}",
                            style = MaterialTheme.typography.labelSmall,
                            color = tokens.accent
                        )
                        Text(
                            text = entry.actor,
                            style = MaterialTheme.typography.labelSmall,
                            color = tokens.textMuted
                        )
                    }
                    Text(
                        text = entry.action,
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.textPrimary
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}
