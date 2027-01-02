package com.example.ui.modules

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
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.PowerSettingsNew
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.api.BankayArchitectureContracts
import com.example.ui.components.ConnectedModulesGridCard
import com.example.ui.components.HudActionButton
import com.example.ui.components.HudPanelCard
import com.example.ui.components.HudSectionHeader
import com.example.ui.components.HudStatusPill
import com.example.ui.components.TelemetryMetricTile
import com.example.ui.model.BankayAppId
import com.example.ui.model.BankayOsUiState
import com.example.ui.theme.BankayTheme

@Composable
fun CoreModule(
    state: BankayOsUiState,
    onRefreshDiagnostics: () -> Unit,
    onFetchOsGates: () -> Unit,
    onProbeConnectedModules: () -> Unit,
    onOpenBootMenu: () -> Unit,
    onOpenApp: (BankayAppId) -> Unit
) {
    val tokens = BankayTheme.tokens
    val fusion = state.fusion
    val canQueryGates = state.settings.backendBaseUrl.isNotBlank() && state.hasSessionCredentials
    var selectedNs by remember { mutableStateOf("Todos") }
    val namespaces = remember { listOf("Todos", "bankay/v1", "bankay-ai/v1", "bankay-erp/v1", "bankay-aa/v1", "bankay-os/v1", "bankay-master/v1") }
    val filteredEndpoints = remember(selectedNs) {
        if (selectedNs == "Todos") BankayArchitectureContracts.realEndpoints
        else BankayArchitectureContracts.realEndpoints.filter { it.path.contains("/$selectedNs/") }
    }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        HudPanelCard(accentBorder = true) {
            HudSectionHeader(
                code = "KRN-07 · LOCAL",
                title = "Estado del núcleo BANKAY OS",
                trailing = {
                    IconButton(
                        onClick = onRefreshDiagnostics,
                        modifier = Modifier.testTag("core_refresh_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Refresh,
                            contentDescription = "Refrescar estado local",
                            tint = tokens.accent
                        )
                    }
                }
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TelemetryMetricTile(
                    label = "UPTIME SESIÓN",
                    value = state.telemetry.uptimeLabel,
                    valueColor = tokens.accentSoft,
                    modifier = Modifier.weight(1f)
                )
                TelemetryMetricTile(
                    label = "MÓDULOS",
                    value = "${BankayAppId.entries.size} activos",
                    modifier = Modifier.weight(1f)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TelemetryMetricTile(
                    label = "HEAP APP",
                    value = "${state.telemetry.appMemoryUsedMb}/${state.telemetry.appMemoryMaxMb} MB",
                    modifier = Modifier.weight(1f)
                )
                TelemetryMetricTile(
                    label = "API ANDROID",
                    value = "SDK ${state.telemetry.apiLevel}",
                    modifier = Modifier.weight(1f)
                )
            }
            HudActionButton(
                label = "Abrir menú de arranque [bankay_boot_menu]",
                icon = Icons.Outlined.PowerSettingsNew,
                onClick = onOpenBootMenu,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("core_open_boot_menu")
            )
        }

        // J.A.R.V.I.S. COMMAND CENTER · CONNECTED MODULES 8/8
        ConnectedModulesGridCard(
            state = state,
            onProbeAll = onProbeConnectedModules,
            onOpenApp = onOpenApp
        )

        // Live Bridge Health snapshot (when checked)
        state.bridgeHealth?.let { health ->
            HudPanelCard(accentBorder = true) {
                HudSectionHeader(
                    code = "BRIDGE LIVE",
                    title = "Respuesta /wp-json/bankay/v1/ai/health"
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TelemetryMetricTile(
                        label = "VERSIÓN",
                        value = health.version,
                        valueColor = tokens.statusActive,
                        modifier = Modifier.weight(1f)
                    )
                    TelemetryMetricTile(
                        label = "LATENCIA",
                        value = "${health.latencyMs} ms",
                        modifier = Modifier.weight(1f)
                    )
                }
                Text(
                    text = "Arquitectura: ${health.architecture}",
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.textSecondary
                )
                Text(
                    text = "Telegram configurado: ${if (health.telegramConfigured) "Sí" else "No"}",
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.textMuted
                )
            }
        }

        // Multiboot OS Gates panel (/bankay-os/v1/gates)
        HudPanelCard {
            HudSectionHeader(
                code = "OS GATES",
                title = "Imágenes multiboot (/bankay-os/v1/gates)",
                trailing = {
                    if (fusion.isLoadingGates) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = tokens.accent)
                    }
                }
            )
            HudActionButton(
                label = "Consultar OS Gates",
                icon = Icons.Outlined.Layers,
                enabled = canQueryGates && !fusion.isLoadingGates,
                onClick = onFetchOsGates,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("core_fetch_gates")
            )
            fusion.gatesError?.let { err ->
                Text(err, style = MaterialTheme.typography.labelSmall, color = tokens.statusWarning)
            }
            if (fusion.osGatesLoaded && fusion.osGates.isEmpty()) {
                Text("No hay salas multiboot registradas en el servidor.", style = MaterialTheme.typography.bodySmall, color = tokens.textMuted)
            } else {
                fusion.osGates.forEachIndexed { idx, gate ->
                    if (idx > 0) HorizontalDivider(thickness = 1.dp, color = tokens.hairline.copy(alpha = 0.45f))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(gate.title, style = MaterialTheme.typography.bodyMedium, color = tokens.textPrimary)
                            Text("ID: ${gate.id} · v${gate.version}", style = MaterialTheme.typography.labelSmall, color = tokens.textMuted)
                        }
                        HudStatusPill(
                            label = if (gate.ready) "LISTO" else "NO DISP.",
                            dotColor = if (gate.ready) tokens.statusActive else tokens.statusIdle
                        )
                    }
                }
            }
        }

        // Verified Real REST Endpoints from modal-asistente-6.0.1 + BANKAY-JARVIS-OS 1.5.2
        HudPanelCard {
            HudSectionHeader(
                code = "API REAL (${filteredEndpoints.size}/${BankayArchitectureContracts.realEndpoints.size})",
                title = "Rutas verificadas (6.0.1 + Fusion 1.5.2)"
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                namespaces.forEach { ns ->
                    FilterChip(
                        selected = selectedNs == ns,
                        onClick = { selectedNs = ns },
                        label = { Text(ns, style = MaterialTheme.typography.labelSmall) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = tokens.accent.copy(alpha = 0.22f),
                            selectedLabelColor = tokens.accentSoft
                        )
                    )
                }
            }
            filteredEndpoints.forEachIndexed { idx, ep ->
                if (idx > 0) {
                    HorizontalDivider(thickness = 1.dp, color = tokens.hairline.copy(alpha = 0.45f))
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "${ep.method} ${ep.path}",
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.accent
                    )
                    Text(
                        text = ep.purpose,
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.textSecondary
                    )
                    Text(
                        text = "${ep.owningModule} · Auth: ${ep.authRequirement}",
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.textMuted
                    )
                }
            }
        }

        // Registered Ecosystem Modules
        HudPanelCard {
            HudSectionHeader(
                code = "REGISTRO",
                title = "Módulos del ecosistema"
            )
            BankayAppId.entries.forEachIndexed { idx, app ->
                if (idx > 0) {
                    HorizontalDivider(thickness = 1.dp, color = tokens.hairline.copy(alpha = 0.45f))
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${app.code} · ${app.title}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = tokens.textPrimary
                        )
                        Text(
                            text = app.subtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = tokens.textMuted
                        )
                    }
                    HudStatusPill(
                        label = when {
                            app.requiresOwnAi && state.canSendJarvisChat -> "ACTIVO"
                            app.requiresOwnAi -> "IA OFF"
                            app.requiresBackend -> "ESPERA"
                            else -> "LOCAL"
                        },
                        dotColor = when {
                            app.requiresOwnAi && state.canSendJarvisChat -> tokens.statusActive
                            app.requiresOwnAi -> tokens.statusOffline
                            app.requiresBackend -> tokens.statusWarning
                            else -> tokens.statusActive
                        }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}
