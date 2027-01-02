package com.example.ui.modules

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Send
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.ui.components.HudActionButton
import com.example.ui.components.HudPanelCard
import com.example.ui.components.HudSectionHeader
import com.example.ui.components.HudStatusPill
import com.example.ui.model.BankayAppId
import com.example.ui.model.BankayOsUiState
import com.example.ui.model.DualChannelMode
import com.example.ui.theme.BankayTheme

@Composable
internal fun OwnAiConfigAndTestCard(
    state: BankayOsUiState,
    onFetchConfig: () -> Unit,
    onSaveConfig: (Boolean) -> Unit,
    onTestPrompt: (String) -> Unit
) {
    val tokens = BankayTheme.tokens
    val eco = state.ecosystem
    val canCall = state.settings.backendBaseUrl.isNotBlank() && state.hasSessionCredentials
    var testPrompt by remember { mutableStateOf("Estado operativo de BANKAY") }
    val enabledVal = eco.ownAiConfigEnabled ?: true

    HudPanelCard(accentBorder = eco.ownAiConfigEnabled == true) {
        HudSectionHeader(
            code = "CONFIG · NATIVE",
            title = "Configuración y prueba OwnAILoader",
            trailing = {
                if (eco.isLoadingOwnAiConfig) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = tokens.accent)
                } else {
                    HudStatusPill(
                        label = when (eco.ownAiConfigEnabled) {
                            true -> "ACTIVO"
                            false -> "PAUSADO"
                            null -> "SIN LEER"
                        },
                        dotColor = when (eco.ownAiConfigEnabled) {
                            true -> tokens.statusActive
                            false -> tokens.statusWarning
                            null -> tokens.textMuted
                        }
                    )
                }
            }
        )
        Text(
            text = "Opera exclusivamente en proceso (native_in_process). El servidor rechaza claves externas (HTTP 422) en /own-ai/config.",
            style = MaterialTheme.typography.bodySmall,
            color = tokens.textSecondary
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Habilitar motor OwnAILoader",
                style = MaterialTheme.typography.bodyMedium,
                color = tokens.textPrimary
            )
            Switch(
                checked = enabledVal,
                enabled = canCall && !eco.isLoadingOwnAiConfig,
                onCheckedChange = { onSaveConfig(it) },
                modifier = Modifier.testTag("ownai_config_enabled_switch")
            )
        }
        HudActionButton(
            label = "Leer /own-ai/config",
            icon = Icons.Outlined.Tune,
            enabled = canCall && !eco.isLoadingOwnAiConfig,
            onClick = onFetchConfig,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("ownai_fetch_config")
        )
        eco.ownAiConfigPairs.take(8).forEach { (k, v) ->
            KeyValRow(k, v)
        }
        HorizontalDivider(thickness = 1.dp, color = tokens.hairline.copy(alpha = 0.45f))
        OutlinedTextField(
            value = testPrompt,
            onValueChange = { testPrompt = it },
            singleLine = true,
            label = { Text("Prompt de prueba local (/own-ai/test)") },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("ownai_test_prompt_input"),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = tokens.accent,
                unfocusedBorderColor = tokens.hairline
            )
        )
        HudActionButton(
            label = "Probar en vivo",
            icon = Icons.Outlined.PlayArrow,
            enabled = canCall && testPrompt.isNotBlank() && !eco.isLoadingOwnAiConfig,
            onClick = { onTestPrompt(testPrompt) },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("ownai_test_submit")
        )
        eco.ownAiTestReply?.let { reply ->
            Text(reply, style = MaterialTheme.typography.bodySmall, color = tokens.accentSoft)
        }
        eco.ownAiTestResultPairs.take(6).forEach { (k, v) ->
            KeyValRow(k, v)
        }
        eco.ownAiConfigFeedback?.let {
            Text(it, style = MaterialTheme.typography.labelSmall, color = tokens.statusActive)
        }
        eco.ownAiConfigError?.let {
            Text(it, style = MaterialTheme.typography.labelSmall, color = tokens.statusWarning)
        }
    }
}

@Composable
internal fun AiOperatorBridgeCard(
    state: BankayOsUiState,
    bearerTokenRam: String,
    onBearerTokenChange: (String) -> Unit,
    onCallOperator: (route: String, action: String, message: String, bearerTokenRam: String?) -> Unit
) {
    val tokens = BankayTheme.tokens
    val eco = state.ecosystem
    val routes = remember { listOf("consumer", "operations", "event", "plan", "execute") }
    var selectedRoute by remember { mutableStateOf("operations") }
    var actionDraft by remember { mutableStateOf("ping") }
    var messageDraft by remember { mutableStateOf("") }
    val urlReady = state.settings.backendBaseUrl.isNotBlank()

    HudPanelCard(accentBorder = eco.operatorBridgeLastHttpCode == 200) {
        HudSectionHeader(
            code = "OPERATOR BRIDGE",
            title = "BANKAY AI Operator Bridge",
            trailing = {
                if (eco.isLoadingOperatorBridge) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = tokens.accent)
                } else {
                    HudStatusPill(
                        label = eco.operatorBridgeLastHttpCode?.let { "HTTP $it" } ?: "5 RUTAS",
                        dotColor = when (eco.operatorBridgeLastHttpCode) {
                            200 -> tokens.statusActive
                            403, 404, 500 -> tokens.statusOffline
                            null -> tokens.accent
                            else -> tokens.statusWarning
                        }
                    )
                }
            }
        )
        Text(
            text = "Conecta directamente con /wp-json/bankay/v1/ai/operator/{consumer, operations, event, plan, execute}. El token Bearer permanece solo en RAM y nunca se guarda en disco.",
            style = MaterialTheme.typography.bodySmall,
            color = tokens.textSecondary
        )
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
                    modifier = Modifier.testTag("operator_route_$route")
                )
            }
        }
        OutlinedTextField(
            value = bearerTokenRam,
            onValueChange = onBearerTokenChange,
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            label = { Text("Token Bearer opcional (solo RAM)") },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("operator_bearer_input"),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = tokens.accent,
                unfocusedBorderColor = tokens.hairline
            )
        )
        OutlinedTextField(
            value = actionDraft,
            onValueChange = { actionDraft = it },
            singleLine = true,
            label = { Text("Acción (ej. ping, notify_new_order)") },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("operator_action_input"),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = tokens.accent,
                unfocusedBorderColor = tokens.hairline
            )
        )
        OutlinedTextField(
            value = messageDraft,
            onValueChange = { messageDraft = it },
            singleLine = true,
            label = { Text("Mensaje / orden (opcional)") },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("operator_message_input"),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = tokens.accent,
                unfocusedBorderColor = tokens.hairline
            )
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            HudActionButton(
                label = "Ping AI",
                icon = Icons.Outlined.Bolt,
                enabled = urlReady && !eco.isLoadingOperatorBridge,
                onClick = { onCallOperator(selectedRoute, "ping", "ping", bearerTokenRam.ifBlank { null }) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("operator_ping_button")
            )
            HudActionButton(
                label = "Simular pedido",
                icon = Icons.Outlined.Send,
                enabled = urlReady && !eco.isLoadingOperatorBridge,
                onClick = {
                    onCallOperator(
                        "operations",
                        "notify_new_order",
                        "Simulación de evento pedido desde BANKAY OS Android",
                        bearerTokenRam.ifBlank { null }
                    )
                },
                modifier = Modifier
                    .weight(1f)
                    .testTag("operator_simulate_order")
            )
        }
        HudActionButton(
            label = "Enviar a /ai/operator/$selectedRoute",
            icon = Icons.Outlined.PlayArrow,
            enabled = urlReady && !eco.isLoadingOperatorBridge,
            onClick = {
                onCallOperator(selectedRoute, actionDraft, messageDraft, bearerTokenRam.ifBlank { null })
            },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("operator_send_custom")
        )
        eco.operatorBridgeFeedback?.let {
            Text(it, style = MaterialTheme.typography.labelSmall, color = tokens.statusActive)
        }
        eco.operatorBridgeError?.let {
            Text(it, style = MaterialTheme.typography.labelSmall, color = tokens.statusWarning)
        }
        eco.operatorBridgePairs.take(8).forEach { (k, v) ->
            KeyValRow(k, v)
        }
    }
}

@Composable
internal fun DualTelegramAndBridgeCard(
    state: BankayOsUiState,
    onSwitchDualMode: (DualChannelMode) -> Unit,
    onFetchBridgeContext: () -> Unit,
    onLinkTelegram: (String) -> Unit,
    onOpenApp: (BankayAppId) -> Unit
) {
    val tokens = BankayTheme.tokens
    val eco = state.ecosystem
    var linkCodeDraft by remember { mutableStateOf("") }
    val canCall = state.settings.backendBaseUrl.isNotBlank() && state.hasSessionCredentials

    HudPanelCard(accentBorder = state.settings.ownAiDualTelegramEnabled) {
        HudSectionHeader(
            code = "DUAL ENGINE",
            title = "OwnAILoader + Telegram Dual",
            trailing = {
                HudStatusPill(
                    label = if (state.settings.ownAiDualTelegramEnabled) "DUAL" else "LOCAL",
                    dotColor = if (state.settings.ownAiDualTelegramEnabled) tokens.statusActive else tokens.accent
                )
            }
        )
        Text(
            text = "Alterna la vista activa entre canal de Operaciones / Admin (telegram.operations) y Consumidor (telegram.consumer) sincronizado con /ai/bridge/context y /telegram/bot-network.",
            style = MaterialTheme.typography.bodySmall,
            color = tokens.textSecondary
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            DualChannelMode.entries.forEach { mode ->
                FilterChip(
                    selected = state.settings.dualChannelMode == mode,
                    onClick = { onSwitchDualMode(mode) },
                    label = { Text(mode.label, style = MaterialTheme.typography.labelMedium) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = tokens.accent.copy(alpha = 0.22f),
                        selectedLabelColor = tokens.accentSoft
                    ),
                    modifier = Modifier.testTag("ownai_dual_mode_${mode.name.lowercase()}")
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            HudActionButton(
                label = "Leer puente TG",
                icon = Icons.Outlined.Refresh,
                enabled = canCall && !eco.isLoadingOwnAiConfig,
                onClick = onFetchBridgeContext,
                modifier = Modifier
                    .weight(1f)
                    .testTag("ownai_fetch_bridge")
            )
            HudActionButton(
                label = "Canales y Bots",
                icon = Icons.Outlined.Link,
                onClick = { onOpenApp(BankayAppId.COUNCIL_OPS) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("ownai_open_channels")
            )
        }
        eco.aiBridgeContextPairs.take(8).forEach { (k, v) ->
            KeyValRow(k, v)
        }
        if (eco.botNetworkPairs.isNotEmpty()) {
            HorizontalDivider(thickness = 1.dp, color = tokens.hairline.copy(alpha = 0.45f))
            Text("Red de Bots Telegram", style = MaterialTheme.typography.labelMedium, color = tokens.accentSoft)
            eco.botNetworkPairs.take(6).forEach { (k, v) ->
                KeyValRow(k, v)
            }
        }
        HorizontalDivider(thickness = 1.dp, color = tokens.hairline.copy(alpha = 0.45f))
        OutlinedTextField(
            value = linkCodeDraft,
            onValueChange = { linkCodeDraft = it },
            singleLine = true,
            label = { Text("Código Telegram (/ai/link/telegram)") },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("ownai_link_tg_input"),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = tokens.accent,
                unfocusedBorderColor = tokens.hairline
            )
        )
        HudActionButton(
            label = "Vincular Telegram",
            icon = Icons.Outlined.Link,
            enabled = canCall && linkCodeDraft.isNotBlank() && !eco.isLoadingOwnAiConfig,
            onClick = {
                onLinkTelegram(linkCodeDraft)
                linkCodeDraft = ""
            },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("ownai_link_tg_submit")
        )
    }
}

@Composable
internal fun DokanOwnAiTasksCard(
    state: BankayOsUiState,
    onFetchTasks: () -> Unit
) {
    val tokens = BankayTheme.tokens
    val eco = state.ecosystem
    val canCall = state.settings.backendBaseUrl.isNotBlank() && state.hasSessionCredentials

    HudPanelCard {
        HudSectionHeader(
            code = "DOKAN + OWN AI",
            title = "Tablero de tareas (/jarvis-fe/tasks)",
            trailing = {
                HudStatusPill(
                    label = "${eco.ownAiTasks.size} PEND.",
                    dotColor = if (eco.ownAiTasks.isNotEmpty()) tokens.statusWarning else tokens.textMuted
                )
            }
        )
        HudActionButton(
            label = "Sincronizar tareas",
            icon = Icons.Outlined.TaskAlt,
            enabled = canCall && !eco.isLoadingOwnAiConfig,
            onClick = onFetchTasks,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("ownai_fetch_tasks")
        )
        eco.ownAiTasksMetaPairs.take(4).forEach { (k, v) ->
            KeyValRow(k, v)
        }
        if (eco.ownAiTasks.isEmpty() && eco.ownAiTasksCompleted.isEmpty()) {
            Text(
                text = "Sin tareas cargadas. Pulsa «Sincronizar tareas» para consultar Dokan + Own AI.",
                style = MaterialTheme.typography.bodySmall,
                color = tokens.textMuted
            )
        } else {
            eco.ownAiTasks.take(10).forEach { (title, detail) ->
                KeyValRow(title, detail)
            }
            if (eco.ownAiTasksCompleted.isNotEmpty()) {
                HorizontalDivider(thickness = 1.dp, color = tokens.hairline.copy(alpha = 0.45f))
                Text(
                    text = "Completadas (${eco.ownAiTasksCompleted.size})",
                    style = MaterialTheme.typography.labelMedium,
                    color = tokens.statusActive
                )
                eco.ownAiTasksCompleted.take(6).forEach { (title, detail) ->
                    KeyValRow(title, detail)
                }
            }
        }
    }
}

@Composable
private fun KeyValRow(key: String, value: String) {
    val tokens = BankayTheme.tokens
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = key,
            style = MaterialTheme.typography.labelSmall,
            color = tokens.textMuted,
            modifier = Modifier.weight(0.45f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            color = tokens.textPrimary,
            modifier = Modifier.weight(0.55f)
        )
    }
}
