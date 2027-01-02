package com.example.ui.modules

import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.example.data.api.ErpModuleDescriptor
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
    onSendJarvisGoal: (String) -> Unit,
    onOpenApp: (BankayAppId) -> Unit
) {
    val tokens = BankayTheme.tokens
    val fusion = state.fusion
    val health = fusion.erpHealth
    val dashboard = fusion.erpDashboard
    val canSync = state.settings.backendBaseUrl.isNotBlank() && state.hasSessionCredentials
    var query by remember { mutableStateOf("") }
    var selectedModule by remember { mutableStateOf<ErpModuleDescriptor?>(null) }
    var operationTitle by remember { mutableStateOf("") }
    var operationAmount by remember { mutableStateOf("0.00") }
    var actionFeedback by remember { mutableStateOf<String?>(null) }

    val filteredModules = remember(query) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) BankayErpRegistry.modules
        else BankayErpRegistry.modules.filter {
            it.label.lowercase().contains(q) || it.key.lowercase().contains(q) || it.code.lowercase().contains(q)
        }
    }

    // Fully Administrative Interactive ERP Dialog
    selectedModule?.let { mod ->
        AlertDialog(
            onDismissRequest = {
                selectedModule = null
                actionFeedback = null
                operationTitle = ""
                operationAmount = "0.00"
            },
            title = {
                Text("${mod.code} · ${mod.label} [Administración]", style = MaterialTheme.typography.titleMedium, color = tokens.textPrimary)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Centro de administración ERP (ModuleRegistry.php). Ejecuta transacciones y asientos conectados a tu backend y Telegram.",
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.textSecondary
                    )
                    Text(
                        text = "Capacidades de acceso:\n• Lectura: ${mod.readCap}\n• Escritura: ${mod.writeCap}",
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.accentSoft
                    )

                    OutlinedTextField(
                        value = operationTitle,
                        onValueChange = { operationTitle = it },
                        singleLine = true,
                        label = { Text("Concepto o Descripción operativa") },
                        placeholder = { Text("Ej. Registro de asiento / transacción N° 101") },
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = tokens.accent,
                            unfocusedBorderColor = tokens.hairline
                        )
                    )

                    OutlinedTextField(
                        value = operationAmount,
                        onValueChange = { operationAmount = it },
                        singleLine = true,
                        label = { Text("Importe / Monto ($)") },
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = tokens.accent,
                            unfocusedBorderColor = tokens.hairline
                        )
                    )

                    actionFeedback?.let {
                        Text(
                            text = it,
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.statusActive
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val concept = operationTitle.ifBlank { "Operación administrativa estándar" }
                        val amount = operationAmount.ifBlank { "0.00" }
                        val goal = "Ejecutar comando administrativo en ERP módulo '${mod.label}' (${mod.key}): concepto='$concept', importe='$amount', permiso_escritura='${mod.writeCap}'"
                        onSendJarvisGoal(goal)
                        actionFeedback = "¡Transacción enviada al backend ERP y sincronizada con Telegram!"
                    }
                ) {
                    Text("Ejecutar Transacción", color = tokens.accent)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        selectedModule = null
                        actionFeedback = null
                        operationTitle = ""
                        operationAmount = "0.00"
                    }
                ) {
                    Text("Cerrar", color = tokens.textMuted)
                }
            }
        )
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
                code = "ERP-06 · 21 MÓDULOS ADMINISTRABLES",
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
                text = "Administración completa en tiempo real de contabilidad, finanzas, inventarios, caja y más. Sincronizado con Telegram y Web.",
                style = MaterialTheme.typography.bodySmall,
                color = tokens.textSecondary
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                HudActionButton(
                    label = if (fusion.isLoadingErp) "Sincronizando..." else "Sincronizar ERP",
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
                Spacer(modifier = Modifier.height(6.dp))
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    strokeWidth = 2.dp,
                    color = tokens.accent
                )
            }
            fusion.erpError?.let { err ->
                Spacer(modifier = Modifier.height(4.dp))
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

        // Searchable 21 real ERP modules (Fully Administrative)
        HudSectionHeader(
            code = "MÓDULOS ADMINISTRABLES",
            title = "Catálogo interactivo (${filteredModules.size}/${BankayErpRegistry.modules.size})"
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
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { selectedModule = mod }
                        .padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${mod.code} · ${mod.label}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = tokens.textPrimary
                        )
                        Text(
                            text = "Toca para administrar · ${mod.writeCap}",
                            style = MaterialTheme.typography.labelSmall,
                            color = tokens.accentSoft
                        )
                    }
                    HudActionButton(
                        label = "Gestionar",
                        icon = Icons.Outlined.PlayArrow,
                        onClick = { selectedModule = mod },
                        modifier = Modifier.testTag("erp_manage_${mod.key}")
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}
