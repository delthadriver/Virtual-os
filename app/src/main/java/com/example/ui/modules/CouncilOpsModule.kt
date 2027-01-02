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
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.Radar
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.Send
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
fun CouncilOpsModule(
    state: BankayOsUiState,
    onFetchJarvis5Ops: () -> Unit,
    onPlanMission: (String) -> Unit,
    onApproveMission: (String) -> Unit,
    onExecuteMission: (String) -> Unit,
    onStopMission: (String) -> Unit,
    onChatJarvis5: (String) -> Unit,
    onFetchReceipt: (String) -> Unit,
    onDiagnoseRepair: () -> Unit,
    onApplyRepair: (String) -> Unit,
    onRollbackRepair: (String) -> Unit,
    onFetchCouncilAgents: () -> Unit,
    onAskCouncil: (String) -> Unit,
    onFetchSiteIntel: (Boolean) -> Unit,
    onFetchChannelParityAndAccess: () -> Unit,
    onCreateChannelLinkCode: (String) -> Unit,
    onFetchSystemDiagnostics: () -> Unit,
    onDispatchUnifiedContract: (String, String) -> Unit,
    onFetchArcadeAndAiContent: () -> Unit,
    onGenerateAiContent: (String) -> Unit,
    onOpenApp: (BankayAppId) -> Unit
) {
    val tokens = BankayTheme.tokens
    val eco = state.ecosystem
    val hasUrl = state.settings.backendBaseUrl.isNotBlank()
    val canSync = hasUrl && state.hasSessionCredentials
    var selectedTab by remember { mutableIntStateOf(0) }
    var missionPrompt by remember { mutableStateOf("") }
    var jarvis5ChatPrompt by remember { mutableStateOf("") }
    var receiptIdInput by remember { mutableStateOf("") }
    var repairKindInput by remember { mutableStateOf("") }
    var rollbackBackupInput by remember { mutableStateOf("") }
    var councilPrompt by remember { mutableStateOf("") }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = tokens.accent,
        unfocusedBorderColor = tokens.hairline,
        focusedTextColor = tokens.textPrimary,
        unfocusedTextColor = tokens.textPrimary
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        HudPanelCard(accentBorder = true) {
            HudSectionHeader(
                code = "OPS-13 · JARVIS5 & COUNCIL",
                title = "Misiones, Consejo IA, Canales, Sistema v1 y Arcade",
                trailing = {
                    HudStatusPill(
                        label = when {
                            eco.isLoadingOps || eco.isLoadingAdminV2 -> "OPERANDO"
                            canSync -> "LISTO"
                            else -> "SIN SESIÓN"
                        },
                        dotColor = if (canSync) tokens.statusActive else tokens.statusWarning
                    )
                }
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                HudActionButton(
                    label = "Sincronizar todo",
                    icon = Icons.Outlined.Refresh,
                    enabled = hasUrl && !eco.isLoadingOps && !eco.isLoadingAdminV2,
                    onClick = {
                        onFetchArcadeAndAiContent()
                        if (canSync) {
                            onFetchJarvis5Ops()
                            onFetchCouncilAgents()
                            onFetchSiteIntel(false)
                            onFetchChannelParityAndAccess()
                            onFetchSystemDiagnostics()
                        }
                    },
                    modifier = Modifier.weight(1f).testTag("ops_sync_all_button")
                )
                HudActionButton(
                    label = "Ajustes",
                    icon = Icons.Outlined.Settings,
                    onClick = { onOpenApp(BankayAppId.SETTINGS) }
                )
            }
            if (eco.isLoadingOps || eco.isLoadingAdminV2) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp,
                    color = tokens.accent
                )
            }
            eco.opsError?.let {
                Text(it, style = MaterialTheme.typography.labelSmall, color = tokens.statusWarning)
            }
            eco.adminV2Error?.let {
                Text(it, style = MaterialTheme.typography.labelSmall, color = tokens.statusWarning)
            }
            eco.opsFeedback?.let {
                Text(it, style = MaterialTheme.typography.labelSmall, color = tokens.accentSoft)
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TelemetryMetricTile(label = "MISIONES", value = eco.jarvis5Missions.size.toString(), modifier = Modifier.weight(1f))
                TelemetryMetricTile(label = "AGENTES", value = eco.councilAgents.size.toString(), modifier = Modifier.weight(1f))
                TelemetryMetricTile(label = "UNIFIED", value = eco.adminV2Plugins.size.toString(), modifier = Modifier.weight(1f))
            }
        }

        // Scrollable tabs
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val tabs = listOf(
                Triple(0, "Misiones", "ops_tab_missions"),
                Triple(1, "Consejo IA", "ops_tab_council"),
                Triple(2, "Site Intel", "ops_tab_site"),
                Triple(3, "Canales", "ops_tab_channels"),
                Triple(4, "Sistema v1", "ops_tab_admin"),
                Triple(5, "Arcade / IA", "ops_tab_arcade")
            )
            tabs.forEach { (idx, label, tag) ->
                FilterChip(
                    selected = selectedTab == idx,
                    onClick = { selectedTab = idx },
                    label = { Text(label, style = MaterialTheme.typography.labelMedium) },
                    modifier = Modifier.testTag(tag),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = tokens.accent.copy(alpha = 0.22f),
                        selectedLabelColor = tokens.accentSoft
                    )
                )
            }
        }

        when (selectedTab) {
            0 -> {
                HudPanelCard {
                    HudSectionHeader(code = "JARVIS5", title = "Planificar misión, chat y auto-reparación")
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        HudActionButton(
                            label = "Actualizar",
                            icon = Icons.Outlined.Refresh,
                            enabled = canSync && !eco.isLoadingOps,
                            onClick = onFetchJarvis5Ops,
                            modifier = Modifier.weight(1f).testTag("ops_missions_refresh")
                        )
                        HudActionButton(
                            label = "Diagnóstico",
                            icon = Icons.Outlined.Build,
                            enabled = canSync && !eco.isLoadingOps,
                            onClick = onDiagnoseRepair,
                            modifier = Modifier.weight(1f).testTag("ops_repair_diagnose")
                        )
                    }
                    OutlinedTextField(
                        value = missionPrompt,
                        onValueChange = { missionPrompt = it },
                        placeholder = { Text("Describe la misión para JARVIS5...") },
                        modifier = Modifier.fillMaxWidth().testTag("ops_mission_input"),
                        colors = fieldColors
                    )
                    HudActionButton(
                        label = "Planificar misión",
                        icon = Icons.Outlined.Send,
                        enabled = canSync && !eco.isLoadingOps && missionPrompt.isNotBlank(),
                        onClick = {
                            onPlanMission(missionPrompt.trim())
                            missionPrompt = ""
                        },
                        modifier = Modifier.fillMaxWidth().testTag("ops_plan_mission_button")
                    )
                    eco.jarvis5RepairSummary?.let { summary ->
                        Text(summary, style = MaterialTheme.typography.bodySmall, color = tokens.accentSoft)
                    }
                }

                HudPanelCard {
                    HudSectionHeader(code = "CHAT & RECIBOS", title = "POST /jarvis5/chat · GET /receipts/{id}")
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = jarvis5ChatPrompt,
                            onValueChange = { jarvis5ChatPrompt = it },
                            placeholder = { Text("Mensaje directo a JARVIS5...") },
                            modifier = Modifier.weight(1f).testTag("ops_j5_chat_input"),
                            colors = fieldColors
                        )
                        HudActionButton(
                            label = "Enviar",
                            icon = Icons.Outlined.Forum,
                            enabled = canSync && !eco.isLoadingOps && jarvis5ChatPrompt.isNotBlank(),
                            onClick = {
                                onChatJarvis5(jarvis5ChatPrompt.trim())
                                jarvis5ChatPrompt = ""
                            },
                            modifier = Modifier.testTag("ops_j5_chat_button")
                        )
                    }
                    eco.jarvis5ChatReply?.let { reply ->
                        Text(reply, style = MaterialTheme.typography.bodySmall, color = tokens.textPrimary)
                    }
                    HorizontalDivider(thickness = 1.dp, color = tokens.hairline)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = receiptIdInput,
                            onValueChange = { receiptIdInput = it },
                            singleLine = true,
                            label = { Text("Receipt ID") },
                            modifier = Modifier.weight(1f).testTag("ops_receipt_input"),
                            colors = fieldColors
                        )
                        HudActionButton(
                            label = "Recibo",
                            icon = Icons.Outlined.ReceiptLong,
                            enabled = canSync && !eco.isLoadingOps && receiptIdInput.isNotBlank(),
                            onClick = { onFetchReceipt(receiptIdInput.trim()) },
                            modifier = Modifier.testTag("ops_receipt_button")
                        )
                    }
                    eco.jarvis5ReceiptPairs.forEach { (k, v) -> OpsKeyValueRow(k, v) }
                }

                HudPanelCard {
                    HudSectionHeader(code = "REPAIR", title = "POST /repair/apply · /repair/rollback")
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = repairKindInput,
                            onValueChange = { repairKindInput = it },
                            singleLine = true,
                            label = { Text("kind") },
                            modifier = Modifier.weight(1f).testTag("ops_repair_kind_input"),
                            colors = fieldColors
                        )
                        HudActionButton(
                            label = "Aplicar",
                            icon = Icons.Outlined.Build,
                            enabled = canSync && !eco.isLoadingOps && repairKindInput.isNotBlank(),
                            onClick = { onApplyRepair(repairKindInput.trim()) },
                            modifier = Modifier.testTag("ops_repair_apply_button")
                        )
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = rollbackBackupInput,
                            onValueChange = { rollbackBackupInput = it },
                            singleLine = true,
                            label = { Text("backup_id") },
                            modifier = Modifier.weight(1f).testTag("ops_repair_backup_input"),
                            colors = fieldColors
                        )
                        HudActionButton(
                            label = "Rollback",
                            icon = Icons.Outlined.Restore,
                            enabled = canSync && !eco.isLoadingOps && rollbackBackupInput.isNotBlank(),
                            onClick = { onRollbackRepair(rollbackBackupInput.trim()) },
                            modifier = Modifier.testTag("ops_repair_rollback_button")
                        )
                    }
                }

                if (eco.jarvis5HealthPairs.isNotEmpty() || eco.jarvis5Capabilities.isNotEmpty()) {
                    HudPanelCard {
                        HudSectionHeader(code = "HEALTH & CAPS", title = "/jarvis5/health · /capabilities")
                        eco.jarvis5HealthPairs.forEach { (k, v) -> OpsKeyValueRow(k, v) }
                        if (eco.jarvis5Capabilities.isNotEmpty()) {
                            HorizontalDivider(thickness = 1.dp, color = tokens.hairline)
                            Text(
                                text = "Capacidades (${eco.jarvis5Capabilities.size}): ${eco.jarvis5Capabilities.take(12).joinToString(", ")}",
                                style = MaterialTheme.typography.labelSmall,
                                color = tokens.textSecondary
                            )
                        }
                    }
                }

                HudPanelCard {
                    HudSectionHeader(code = "MISIONES", title = "GET /bankay/v1/jarvis5/missions")
                    if (eco.jarvis5Missions.isEmpty()) {
                        Text(
                            text = if (canSync) "No hay misiones registradas en el servidor."
                            else "Conecta tu sesión en Ajustes para gestionar misiones JARVIS5.",
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.textMuted
                        )
                    } else {
                        eco.jarvis5Missions.forEach { m ->
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(m.title, style = MaterialTheme.typography.titleSmall, color = tokens.textPrimary)
                                        Text("ID: ${m.id} · Riesgo: ${m.risk}", style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary)
                                    }
                                    HudStatusPill(label = m.status, dotColor = tokens.accent)
                                }
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    HudActionButton(
                                        label = "Aprobar",
                                        icon = Icons.Outlined.CheckCircle,
                                        enabled = canSync && !eco.isLoadingOps,
                                        onClick = { onApproveMission(m.id) },
                                        modifier = Modifier.weight(1f).testTag("ops_approve_${m.id}")
                                    )
                                    HudActionButton(
                                        label = "Ejecutar",
                                        icon = Icons.Outlined.PlayArrow,
                                        enabled = canSync && !eco.isLoadingOps,
                                        onClick = { onExecuteMission(m.id) },
                                        modifier = Modifier.weight(1f).testTag("ops_execute_${m.id}")
                                    )
                                    HudActionButton(
                                        label = "Parar",
                                        icon = Icons.Outlined.Stop,
                                        enabled = canSync && !eco.isLoadingOps,
                                        onClick = { onStopMission(m.id) },
                                        modifier = Modifier.weight(1f).testTag("ops_stop_${m.id}")
                                    )
                                }
                            }
                            HorizontalDivider(thickness = 1.dp, color = tokens.hairline)
                        }
                    }
                }

                if (eco.jarvis5Events.isNotEmpty()) {
                    HudPanelCard {
                        HudSectionHeader(code = "EVENTOS", title = "GET /bankay/v1/jarvis5/events")
                        eco.jarvis5Events.forEach { ev ->
                            Text("• $ev", style = MaterialTheme.typography.bodySmall, color = tokens.textSecondary)
                        }
                    }
                }
            }

            1 -> {
                HudPanelCard {
                    HudSectionHeader(code = "CONSEJO IA", title = "POST /bankay/v1/council/ask")
                    HudActionButton(
                        label = "Cargar agentes y configuración",
                        icon = Icons.Outlined.Psychology,
                        enabled = canSync && !eco.isLoadingOps,
                        onClick = onFetchCouncilAgents,
                        modifier = Modifier.fillMaxWidth().testTag("ops_council_refresh")
                    )
                    OutlinedTextField(
                        value = councilPrompt,
                        onValueChange = { councilPrompt = it },
                        placeholder = { Text("Consulta al Consejo de Agentes...") },
                        modifier = Modifier.fillMaxWidth().testTag("ops_council_input"),
                        colors = fieldColors
                    )
                    HudActionButton(
                        label = "Consultar Consejo",
                        icon = Icons.Outlined.Send,
                        enabled = canSync && !eco.isLoadingOps && councilPrompt.isNotBlank(),
                        onClick = {
                            onAskCouncil(councilPrompt.trim())
                            councilPrompt = ""
                        },
                        modifier = Modifier.fillMaxWidth().testTag("ops_council_ask_button")
                    )
                    eco.councilReply?.let { reply ->
                        HudPanelCard {
                            Text("Respuesta del Consejo:", style = MaterialTheme.typography.labelSmall, color = tokens.accent)
                            Text(reply, style = MaterialTheme.typography.bodySmall, color = tokens.textPrimary)
                        }
                    }
                }

                if (eco.councilConfigPairs.isNotEmpty()) {
                    HudPanelCard {
                        HudSectionHeader(code = "CONFIG & STATUS", title = "/council/config · /council/status")
                        eco.councilConfigPairs.forEach { (k, v) -> OpsKeyValueRow(k, v) }
                    }
                }

                HudPanelCard {
                    HudSectionHeader(code = "AGENTES", title = "GET /bankay/v1/council/agents")
                    if (eco.councilAgents.isEmpty()) {
                        Text(
                            text = if (canSync) "Sin agentes cargados. Pulsa «Cargar agentes y configuración»."
                            else "Requiere sesión activa en Ajustes.",
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.textMuted
                        )
                    } else {
                        eco.councilAgents.forEach { ag ->
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(ag.label, style = MaterialTheme.typography.titleSmall, color = tokens.textPrimary)
                                    Text("${ag.id} · ${ag.domain}", style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary)
                                }
                                HudStatusPill(label = ag.status.ifBlank { "ACTIVO" }, dotColor = tokens.statusActive)
                            }
                            HorizontalDivider(thickness = 1.dp, color = tokens.hairline)
                        }
                    }
                }
            }

            2 -> {
                HudPanelCard {
                    HudSectionHeader(code = "SITE INTEL", title = "Inteligencia y escaneo del sitio")
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        HudActionButton(
                            label = "Leer reporte",
                            icon = Icons.Outlined.Radar,
                            enabled = canSync && !eco.isLoadingOps,
                            onClick = { onFetchSiteIntel(false) },
                            modifier = Modifier.weight(1f).testTag("ops_site_read")
                        )
                        HudActionButton(
                            label = "Escanear",
                            icon = Icons.Outlined.PlayArrow,
                            enabled = canSync && !eco.isLoadingOps,
                            onClick = { onFetchSiteIntel(true) },
                            modifier = Modifier.weight(1f).testTag("ops_site_scan")
                        )
                    }
                    if (eco.siteIntelPairs.isEmpty()) {
                        Text(
                            text = if (canSync) "Sin datos de Site Intelligence cargados todavía."
                            else "Requiere sesión activa en Ajustes.",
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.textMuted
                        )
                    } else {
                        eco.siteIntelPairs.forEach { (k, v) -> OpsKeyValueRow(k, v) }
                    }
                }
            }

            3 -> OpsChannelsTab(
                eco = eco,
                canSync = canSync,
                onRefreshChannels = onFetchChannelParityAndAccess,
                onCreateLinkCode = onCreateChannelLinkCode
            )

            4 -> OpsSystemV1Tab(
                eco = eco,
                canSync = canSync,
                onRefreshSystem = onFetchSystemDiagnostics,
                onDispatchUnified = onDispatchUnifiedContract
            )

            5 -> OpsArcadeAiTab(
                eco = eco,
                hasUrl = hasUrl,
                canSync = canSync,
                onFetchArcadeAndAi = onFetchArcadeAndAiContent,
                onGenerateAiContent = onGenerateAiContent
            )
        }

        Spacer(modifier = Modifier.height(72.dp))
    }
}
