package com.example.ui.modules

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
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
import com.example.data.api.BankayErpRegistry
import com.example.ui.components.HudActionButton
import com.example.ui.components.HudPanelCard
import com.example.ui.components.HudSectionHeader
import com.example.ui.components.HudStatusPill
import com.example.ui.components.TelemetryMetricTile
import com.example.ui.model.BankayAppId
import com.example.ui.model.BankayOsUiState
import com.example.ui.theme.BankayTheme

@Composable
fun ErpModule(
    state: BankayOsUiState,
    onSyncErp: () -> Unit,
    onOpenApp: (BankayAppId) -> Unit
) {
    val tokens = BankayTheme.tokens
    val fusion = state.fusion
    val health = fusion.erpHealth
    val dashboard = fusion.erpDashboard
    val canSync = state.settings.backendBaseUrl.isNotBlank() && state.hasSessionCredentials
    var query by remember { mutableStateOf("") }
    var selectedModuleKey by remember { mutableStateOf("dashboard") }

    val filteredModules = remember(query) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) BankayErpRegistry.modules
        else BankayErpRegistry.modules.filter {
            it.label.lowercase().contains(q) || it.key.lowercase().contains(q) || it.code.lowercase().contains(q)
        }
    }
    val selectedModule = remember(selectedModuleKey) {
        BankayErpRegistry.modules.firstOrNull { it.key == selectedModuleKey }
            ?: BankayErpRegistry.modules.first()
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
                code = "ERP-06 · 21 MÓDULOS",
                title = "ERP Command Center",
                trailing = {
                    HudStatusPill(
                        label = when {
                            health?.ok == true -> "EN LÍNEA"
                            canSync -> "LISTO SYNC"
                            else -> "SIN SYNC"
                        },
                        dotColor = when {
                            health?.ok == true -> tokens.statusActive
                            canSync -> tokens.accent
                            else -> tokens.statusWarning
                        }
                    )
                }
            )
            Text(
                text = "Conectado a GET /bankay-erp/v1/health y /workbench/dashboard. Los 21 módulos abajo provienen de ModuleRegistry.php del servidor.",
                style = MaterialTheme.typography.bodySmall,
                color = tokens.textSecondary
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                HudActionButton(
                    label = if (fusion.isLoadingErp) "Consultando..." else "Sincronizar ERP",
                    icon = Icons.Outlined.Refresh,
                    enabled = canSync && !fusion.isLoadingErp,
                    onClick = onSyncErp,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("erp_sync_button")
                )
                HudActionButton(
                    label = "Ajustes",
                    icon = Icons.Outlined.Settings,
                    onClick = { onOpenApp(BankayAppId.SETTINGS) },
                    modifier = Modifier.testTag("erp_open_settings")
                )
            }
            if (fusion.isLoadingErp) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    strokeWidth = 2.dp,
                    color = tokens.accent
                )
            }
            fusion.erpError?.let { err ->
                Text(text = err, style = MaterialTheme.typography.labelSmall, color = tokens.statusWarning)
            }
        }

        // Live ERP Health snapshot
        health?.let { h ->
            HudPanelCard(accentBorder = h.ok) {
                HudSectionHeader(code = "GET /bankay-erp/v1/health", title = h.summary)
                h.rawDetails.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        pair.forEach { (k, v) ->
                            TelemetryMetricTile(
                                label = k.uppercase(),
                                value = v,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }

        // Live ERP Workbench Dashboard snapshot
        dashboard?.let { d ->
            HudPanelCard {
                HudSectionHeader(
                    code = "WORKBENCH · ${d.stateLabel.uppercase()}",
                    title = "Tablero operativo"
                )
                Text(text = d.message, style = MaterialTheme.typography.bodySmall, color = tokens.textSecondary)
                Text(text = "Corte: ${d.asOf}", style = MaterialTheme.typography.labelSmall, color = tokens.textMuted)
                d.metrics.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        pair.forEach { (k, v) ->
                            TelemetryMetricTile(
                                label = k.uppercase(),
                                value = v,
                                valueColor = tokens.accentSoft,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }

        // Searchable 21 real ERP modules from ModuleRegistry.php
        HudSectionHeader(
            code = "MODULE REGISTRY",
            title = "Catálogo real (${filteredModules.size}/${BankayErpRegistry.modules.size})"
        )

        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            singleLine = true,
            label = { Text("Filtrar módulo ERP...") },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("erp_module_filter"),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = tokens.accent,
                unfocusedBorderColor = tokens.hairline
            )
        )

        HudPanelCard {
            filteredModules.forEachIndexed { idx, mod ->
                if (idx > 0) {
                    HorizontalDivider(thickness = 1.dp, color = tokens.hairline.copy(alpha = 0.45f))
                }
                val selected = mod.key == selectedModule.key
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { selectedModuleKey = mod.key }
                        .padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${mod.code} · ${mod.label}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (selected) tokens.accentSoft else tokens.textPrimary
                        )
                        Text(
                            text = "${mod.readCap} / ${mod.writeCap}",
                            style = MaterialTheme.typography.labelSmall,
                            color = tokens.textMuted
                        )
                    }
                    HudStatusPill(
                        label = if (health?.ok == true) "ENLAZADO" else "LISTO",
                        dotColor = if (health?.ok == true) tokens.statusActive else tokens.statusIdle
                    )
                }
            }
        }

        HudPanelCard(accentBorder = true) {
            HudSectionHeader(
                code = "MÓDULO SELECCIONADO",
                title = "${selectedModule.code} · ${selectedModule.label}"
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TelemetryMetricTile(
                    label = "LECTURA",
                    value = selectedModule.readCap,
                    valueColor = tokens.statusActive,
                    modifier = Modifier.weight(1f)
                )
                TelemetryMetricTile(
                    label = "ESCRITURA",
                    value = selectedModule.writeCap,
                    valueColor = tokens.statusWarning,
                    modifier = Modifier.weight(1f)
                )
            }
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(8.dp),
                color = tokens.glassPanel,
                border = BorderStroke(1.dp, tokens.hairline)
            ) {
                Text(
                    text = "Las operaciones de escritura no se habilitan hasta verificar el endpoint, los permisos de sesión y una confirmación explícita del operador.",
                    modifier = Modifier.padding(12.dp),
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.textSecondary
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}
