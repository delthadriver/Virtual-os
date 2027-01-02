package com.example.ui.modules

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.Send
import androidx.compose.material.icons.outlined.SmartToy
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ui.components.HudActionButton
import com.example.ui.components.HudPanelCard
import com.example.ui.components.HudSectionHeader
import com.example.ui.components.HudStatusPill
import com.example.ui.model.BankayEcosystemCatalogRef
import com.example.ui.model.BankayOsUiState
import com.example.ui.theme.BankayTheme

/**
 * Despachador real de los 456 callbacks de Telegram (23 grupos del catálogo)
 * operando como agentes internos de OwnAILoader a través de BANKAY AI Operator Bridge
 * (POST /wp-json/bankay/v1/ai/operator/{operations|consumer|plan|execute})
 * y/o el contrato unificado (/wp-json/bankay/v1/unified-contract/dispatch).
 */
@Composable
internal fun TelegramCallbackAgentsCard(
    state: BankayOsUiState,
    bearerTokenRam: String,
    onCallOperatorCallback: (route: String, callbackData: String, message: String, bearerTokenRam: String?) -> Unit,
    onDispatchUnified: (capability: String, rawInputJson: String) -> Unit
) {
    val tokens = BankayTheme.tokens
    val eco = state.ecosystem
    val urlReady = state.settings.backendBaseUrl.isNotBlank()
    val routes = remember { listOf("operations", "consumer", "plan", "execute") }
    var selectedRoute by remember { mutableStateOf("operations") }
    var callbackDraft by remember { mutableStateOf("bankay_cashpos") }
    var messageDraft by remember { mutableStateOf("") }
    var groupFilter by remember { mutableStateOf("") }
    var showAllGroups by remember { mutableStateOf(false) }

    val priorityAgents = remember {
        listOf(
            "POS / Cash" to "bankay_cashpos",
            "CRM Contactos" to "bankay_op_crm_contacts",
            "CRM Tareas" to "bankay_op_crm_tasks",
            "CRM Actividad" to "bankay_op_crm_activity",
            "Delivery" to "bankay_delivery",
            "Market MI" to "bankay_mi",
            "ERP" to "bankay_erp",
            "Vendedores" to "bankay_vendor"
        )
    }

    val filteredGroups = remember(groupFilter) {
        val q = groupFilter.trim().lowercase()
        if (q.isEmpty()) BankayEcosystemCatalogRef.groups
        else BankayEcosystemCatalogRef.groups.filter {
            it.prefix.lowercase().contains(q) || it.label.lowercase().contains(q)
        }
    }

    HudPanelCard(accentBorder = true) {
        HudSectionHeader(
            code = "AGENTES TG · 456",
            title = "Botones Telegram → Agentes OwnAILoader",
            trailing = {
                if (eco.isLoadingOperatorBridge) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = tokens.accent)
                } else {
                    HudStatusPill(label = "${BankayEcosystemCatalogRef.groups.size} GRUPOS", dotColor = tokens.statusActive)
                }
            }
        )
        Text(
            text = "Los módulos que en tu PHP operan por botones Telegram (Cash & POS, CRM operativo, despacho Delivery, etc.) se envían como callback_data al agente interno vía /ai/operator/$selectedRoute.",
            style = MaterialTheme.typography.bodySmall,
            color = tokens.textSecondary
        )

        // Route selector for AI Operator Bridge agent lane
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            routes.forEach { route ->
                FilterChip(
                    selected = selectedRoute == route,
                    onClick = { selectedRoute = route },
                    label = { Text(route, style = MaterialTheme.typography.labelSmall) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = tokens.accent.copy(alpha = 0.22f),
                        selectedLabelColor = tokens.accentSoft
                    ),
                    modifier = Modifier.testTag("tg_agent_route_$route")
                )
            }
        }

        // Priority Telegram-only domain shortcuts
        Text("Accesos directos de agentes", style = MaterialTheme.typography.labelSmall, color = tokens.textMuted)
        priorityAgents.chunked(2).forEach { pair ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                pair.forEach { (label, prefix) ->
                    val isSelected = callbackDraft == prefix
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { callbackDraft = prefix }
                            .testTag("tg_agent_preset_$prefix"),
                        shape = RoundedCornerShape(10.dp),
                        color = if (isSelected) tokens.accent.copy(alpha = 0.18f) else Color(0xFF111C33),
                        border = BorderStroke(1.dp, if (isSelected) tokens.accent else tokens.hairline.copy(alpha = 0.6f))
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(label, style = MaterialTheme.typography.labelLarge, color = tokens.textPrimary, maxLines = 1)
                            Text(prefix, style = MaterialTheme.typography.labelSmall, color = tokens.accentSoft, maxLines = 1)
                        }
                    }
                }
            }
        }

        OutlinedTextField(
            value = callbackDraft,
            onValueChange = { callbackDraft = it },
            singleLine = true,
            label = { Text("callback_data del botón Telegram") },
            placeholder = { Text("Ej. bankay_cashpos, bankay_op_crm_tasks, bankay_delivery") },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("tg_agent_callback_input"),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = tokens.accent,
                unfocusedBorderColor = tokens.hairline
            )
        )
        OutlinedTextField(
            value = messageDraft,
            onValueChange = { messageDraft = it },
            singleLine = true,
            label = { Text("Parámetro / instrucción para el agente (opcional)") },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("tg_agent_message_input"),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = tokens.accent,
                unfocusedBorderColor = tokens.hairline
            )
        )

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            HudActionButton(
                label = "Ejecutar vía Bridge",
                icon = Icons.Outlined.SmartToy,
                enabled = urlReady && callbackDraft.isNotBlank() && !eco.isLoadingOperatorBridge,
                onClick = {
                    onCallOperatorCallback(
                        selectedRoute,
                        callbackDraft.trim(),
                        messageDraft.trim().ifBlank { "Ejecutar botón Telegram ${callbackDraft.trim()}" },
                        bearerTokenRam.ifBlank { null }
                    )
                },
                modifier = Modifier
                    .weight(1f)
                    .testTag("tg_agent_execute_bridge")
            )
            HudActionButton(
                label = "Unified Dispatch",
                icon = Icons.Outlined.Hub,
                enabled = urlReady && state.hasSessionCredentials && callbackDraft.isNotBlank() && !eco.isLoadingAdminV2,
                onClick = {
                    val safeMsg = messageDraft.trim().replace("\"", "\\\"")
                    val json = """{"callback_data":"${callbackDraft.trim()}","message":"$safeMsg"}"""
                    onDispatchUnified(callbackDraft.trim(), json)
                },
                modifier = Modifier
                    .weight(1f)
                    .testTag("tg_agent_execute_unified")
            )
        }

        HorizontalDivider(thickness = 1.dp, color = tokens.hairline.copy(alpha = 0.45f))

        // Full 23-group catalog explorer (456 real callbacks from archive)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { showAllGroups = !showAllGroups }
                .padding(vertical = 8.dp)
                .testTag("tg_agent_toggle_catalog"),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (showAllGroups) "Ocultar catálogo completo (23 grupos / 456)" else "Explorar catálogo completo (23 grupos / 456 botones)",
                style = MaterialTheme.typography.labelLarge,
                color = tokens.accentSoft
            )
            HudStatusPill(label = if (showAllGroups) "VER −" else "VER +", dotColor = tokens.accent)
        }

        if (showAllGroups) {
            OutlinedTextField(
                value = groupFilter,
                onValueChange = { groupFilter = it },
                singleLine = true,
                label = { Text("Filtrar grupo o prefijo...") },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("tg_agent_filter_input"),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = tokens.accent,
                    unfocusedBorderColor = tokens.hairline
                )
            )
            filteredGroups.forEach { group ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { callbackDraft = group.prefix }
                        .padding(vertical = 8.dp)
                        .testTag("tg_catalog_group_${group.prefix}"),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(group.label, style = MaterialTheme.typography.bodySmall, color = tokens.textPrimary)
                        Text(group.prefix, style = MaterialTheme.typography.labelSmall, color = tokens.textMuted)
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text("${group.callbackCount} cb", style = MaterialTheme.typography.labelSmall, color = tokens.accentSoft)
                        Icons.Outlined.Send.let {
                            androidx.compose.material3.Icon(it, "Seleccionar ${group.label}", tint = tokens.accent, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }
    }
}
