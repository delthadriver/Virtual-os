package com.example.ui.modules

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ui.components.HudActionButton
import com.example.ui.components.HudPanelCard
import com.example.ui.components.HudSectionHeader
import com.example.ui.model.BankayEcosystemState
import com.example.ui.theme.BankayTheme

@Composable
internal fun OpsKeyValueRow(key: String, value: String) {
    val tokens = BankayTheme.tokens
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(key, style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary)
        Text(value, style = MaterialTheme.typography.bodySmall, color = tokens.textPrimary)
    }
}

@Composable
internal fun OpsChannelsTab(
    eco: BankayEcosystemState,
    canSync: Boolean,
    onRefreshChannels: () -> Unit,
    onCreateLinkCode: (String) -> Unit
) {
    val tokens = BankayTheme.tokens
    var channelName by remember { mutableStateOf("telegram") }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = tokens.accent,
        unfocusedBorderColor = tokens.hairline,
        focusedTextColor = tokens.textPrimary,
        unfocusedTextColor = tokens.textPrimary
    )

    HudPanelCard {
        HudSectionHeader(code = "PARIDAD Y BOTS", title = "channels · access-area · bot-network")
        HudActionButton(
            label = "Sincronizar canales, acceso y bots",
            icon = Icons.Outlined.Hub,
            enabled = canSync && !eco.isLoadingOps,
            onClick = onRefreshChannels,
            modifier = Modifier.fillMaxWidth().testTag("ops_channels_refresh")
        )
        if (eco.channelParityPairs.isNotEmpty()) {
            Text("Canales activos:", style = MaterialTheme.typography.labelSmall, color = tokens.accent)
            eco.channelParityPairs.forEach { (k, v) -> OpsKeyValueRow(k, v) }
        }
        if (eco.accessPanels.isNotEmpty()) {
            HorizontalDivider(thickness = 1.dp, color = tokens.hairline)
            Text("Paneles de acceso:", style = MaterialTheme.typography.labelSmall, color = tokens.accent)
            eco.accessPanels.forEach { (k, v) -> OpsKeyValueRow(k, v) }
        }
        if (eco.botNetworkPairs.isNotEmpty()) {
            HorizontalDivider(thickness = 1.dp, color = tokens.hairline)
            Text("Red de bots Telegram:", style = MaterialTheme.typography.labelSmall, color = tokens.accent)
            eco.botNetworkPairs.forEach { (k, v) -> OpsKeyValueRow(k, v) }
        }
    }

    HudPanelCard {
        HudSectionHeader(code = "LINK CODE", title = "POST /bankay/v1/channel/link-code")
        OutlinedTextField(
            value = channelName,
            onValueChange = { channelName = it },
            singleLine = true,
            label = { Text("Canal (telegram / whatsapp / web)") },
            modifier = Modifier.fillMaxWidth().testTag("ops_link_channel_input"),
            colors = fieldColors
        )
        HudActionButton(
            label = "Generar código de vinculación",
            icon = Icons.Outlined.Link,
            enabled = canSync && !eco.isLoadingOps && channelName.isNotBlank(),
            onClick = { onCreateLinkCode(channelName.trim()) },
            modifier = Modifier.fillMaxWidth().testTag("ops_link_code_button")
        )
        eco.channelLinkCode?.let { code ->
            Text("Código: $code", style = MaterialTheme.typography.titleSmall, color = tokens.accentSoft)
        }
    }
}

@Composable
internal fun OpsSystemV1Tab(
    eco: BankayEcosystemState,
    canSync: Boolean,
    onRefreshSystem: () -> Unit,
    onDispatchUnified: (String, String) -> Unit
) {
    val tokens = BankayTheme.tokens
    var capabilityInput by remember { mutableStateOf("") }
    var rawJsonInput by remember { mutableStateOf("{}") }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = tokens.accent,
        unfocusedBorderColor = tokens.hairline,
        focusedTextColor = tokens.textPrimary,
        unfocusedTextColor = tokens.textPrimary
    )

    HudPanelCard {
        HudSectionHeader(code = "SISTEMA V1", title = "admin-backend · system · auto-wire · unified-contract")
        HudActionButton(
            label = "Sincronizar diagnóstico real v1",
            icon = Icons.Outlined.AdminPanelSettings,
            enabled = canSync && !eco.isLoadingAdminV2,
            onClick = onRefreshSystem,
            modifier = Modifier.fillMaxWidth().testTag("ops_admin_v1_refresh")
        )
        if (eco.adminV2Pairs.isEmpty() && eco.autoWirePairs.isEmpty() && eco.unifiedContractPairs.isEmpty()) {
            Text(
                text = if (canSync) "Sin diagnósticos cargados todavía."
                else "Requiere sesión activa de administrador en Ajustes.",
                style = MaterialTheme.typography.bodySmall,
                color = tokens.textMuted
            )
        }
        eco.adminV2Pairs.forEach { (k, v) -> OpsKeyValueRow(k, v) }
        if (eco.autoWirePairs.isNotEmpty()) {
            HorizontalDivider(thickness = 1.dp, color = tokens.hairline)
            Text("Auto-Wire:", style = MaterialTheme.typography.labelSmall, color = tokens.accent)
            eco.autoWirePairs.forEach { (k, v) -> OpsKeyValueRow(k, v) }
        }
        if (eco.unifiedContractPairs.isNotEmpty()) {
            HorizontalDivider(thickness = 1.dp, color = tokens.hairline)
            Text("Unified Contract:", style = MaterialTheme.typography.labelSmall, color = tokens.accent)
            eco.unifiedContractPairs.forEach { (k, v) -> OpsKeyValueRow(k, v) }
        }
        if (eco.adminV2Plugins.isNotEmpty()) {
            HorizontalDivider(thickness = 1.dp, color = tokens.hairline)
            Text("Capacidades del catálogo unificado:", style = MaterialTheme.typography.labelSmall, color = tokens.accent)
            eco.adminV2Plugins.forEach { (k, v) -> OpsKeyValueRow(k, v) }
        }
    }

    HudPanelCard {
        HudSectionHeader(code = "DISPATCH", title = "POST /bankay/v1/unified-contract/dispatch")
        OutlinedTextField(
            value = capabilityInput,
            onValueChange = { capabilityInput = it },
            singleLine = true,
            label = { Text("capability") },
            placeholder = { Text("Ej. core.health") },
            modifier = Modifier.fillMaxWidth().testTag("ops_dispatch_cap_input"),
            colors = fieldColors
        )
        OutlinedTextField(
            value = rawJsonInput,
            onValueChange = { rawJsonInput = it },
            label = { Text("input JSON") },
            modifier = Modifier.fillMaxWidth().testTag("ops_dispatch_json_input"),
            colors = fieldColors
        )
        HudActionButton(
            label = "Despachar capacidad",
            icon = Icons.Outlined.PlayArrow,
            enabled = canSync && !eco.isLoadingAdminV2 && capabilityInput.isNotBlank(),
            onClick = { onDispatchUnified(capabilityInput.trim(), rawJsonInput.trim()) },
            modifier = Modifier.fillMaxWidth().testTag("ops_dispatch_button")
        )
    }
}

@Composable
internal fun OpsArcadeAiTab(
    eco: BankayEcosystemState,
    hasUrl: Boolean,
    canSync: Boolean,
    onFetchArcadeAndAi: () -> Unit,
    onGenerateAiContent: (String) -> Unit
) {
    val tokens = BankayTheme.tokens
    var targetDate by remember { mutableStateOf("2027-01-01") }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = tokens.accent,
        unfocusedBorderColor = tokens.hairline,
        focusedTextColor = tokens.textPrimary,
        unfocusedTextColor = tokens.textPrimary
    )

    HudPanelCard {
        HudSectionHeader(code = "ARCADE", title = "GET /bankay/v1/arcade/games")
        HudActionButton(
            label = "Cargar juegos y estado IA",
            icon = Icons.Outlined.Refresh,
            enabled = hasUrl && !eco.isLoadingOps,
            onClick = onFetchArcadeAndAi,
            modifier = Modifier.fillMaxWidth().testTag("ops_arcade_refresh")
        )
        if (eco.arcadeGames.isEmpty()) {
            Text(
                text = if (hasUrl) "Pulsa «Cargar juegos y estado IA» para consultar el catálogo público."
                else "Configura la URL del servidor en Ajustes.",
                style = MaterialTheme.typography.bodySmall,
                color = tokens.textMuted
            )
        } else {
            eco.arcadeGames.forEach { (name, info) ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Column(modifier = Modifier.weight(1f)) {
                        OpsKeyValueRow(name, info)
                    }
                }
            }
        }
    }

    HudPanelCard {
        HudSectionHeader(code = "CONTENIDO IA", title = "ai-content/status · generate/{date}")
        eco.aiContentPairs.forEach { (k, v) -> OpsKeyValueRow(k, v) }
        OutlinedTextField(
            value = targetDate,
            onValueChange = { targetDate = it },
            singleLine = true,
            label = { Text("Fecha (YYYY-MM-DD)") },
            modifier = Modifier.fillMaxWidth().testTag("ops_ai_content_date"),
            colors = fieldColors
        )
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            HudActionButton(
                label = "Generar contenido IA",
                icon = Icons.Outlined.AutoAwesome,
                enabled = canSync && !eco.isLoadingOps && targetDate.isNotBlank(),
                onClick = { onGenerateAiContent(targetDate.trim()) },
                modifier = Modifier.weight(1f).testTag("ops_ai_content_generate")
            )
        }
    }
}
