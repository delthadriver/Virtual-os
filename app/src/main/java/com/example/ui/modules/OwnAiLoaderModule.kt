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
import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Hearing
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.NetworkCheck
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.StopCircle
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.ui.components.ArcCoreVisualizer
import com.example.ui.components.HudActionButton
import com.example.ui.components.HudPanelCard
import com.example.ui.components.HudSectionHeader
import com.example.ui.components.HudStatusPill
import com.example.ui.components.TelemetryMetricTile
import com.example.ui.model.BackendLinkState
import com.example.ui.model.BankayAppId
import com.example.ui.model.BankayOsUiState
import com.example.ui.model.DualChannelMode
import com.example.ui.theme.BankayTheme

@Composable
fun OwnAiLoaderModule(
    state: BankayOsUiState,
    onFetchCoreAiStatus: () -> Unit,
    onFetchNativeStatus: () -> Unit,
    onFetchOwnAiConfig: () -> Unit,
    onSaveOwnAiConfig: (Boolean) -> Unit,
    onTestOwnAiPrompt: (String) -> Unit,
    onFetchJarvisTasks: () -> Unit,
    onFetchAiBridgeContext: () -> Unit,
    onLinkTelegramViaBridge: (String) -> Unit,
    onCallAiOperatorBridge: (route: String, action: String, message: String, bearerTokenRam: String?, callbackData: String?) -> Unit,
    onDispatchUnifiedContract: (capability: String, rawInputJson: String) -> Unit,
    onSwitchDualMode: (DualChannelMode) -> Unit,
    onToggleLiveMode: () -> Unit,
    onToggleFreeHandMode: () -> Unit,
    onStopVoice: () -> Unit,
    onOpenApp: (BankayAppId) -> Unit
) {
    val tokens = BankayTheme.tokens
    val context = LocalContext.current
    val fusion = state.fusion
    val voice = state.voiceState
    val coreConfigured = state.backendLinkState !is BackendLinkState.Unconfigured
    val healthOk = state.backendLinkState is BackendLinkState.Reachable
    val isReady = state.canSendJarvisChat || fusion.ownAiNative?.ready == true
    var pendingAudioAction by remember { mutableStateOf<(() -> Unit)?>(null) }
    var bearerTokenRam by remember { mutableStateOf("") }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) pendingAudioAction?.invoke()
        pendingAudioAction = null
    }

    fun runWithMic(action: () -> Unit) {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) action() else {
            pendingAudioAction = action
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        HudStatusPill(
            label = "OWN AI LOADER: ${state.ownAiState.label}",
            dotColor = if (isReady) tokens.statusActive else tokens.statusOffline
        )

        ArcCoreVisualizer(
            size = 180.dp,
            coreColor = if (isReady) tokens.accent else tokens.statusOffline,
            reducedMotion = state.settings.reducedMotion,
            centerLabel = "OwnAI",
            centerSubLabel = if (isReady) "ENLAZADO" else "INACTIVO"
        )

        Text(
            text = "Esta app Android no integra SDKs de IA externos.\nToda consulta depende exclusivamente de BANKAY Core (/own-ai/status y /bankay-ai/v1/status).",
            style = MaterialTheme.typography.bodySmall,
            color = tokens.textSecondary,
            textAlign = TextAlign.Center
        )

        // Anchored AI Voice & Free Hand deck for OwnAILoader (replicates bankay-os-voice.js)
        HudPanelCard(accentBorder = voice.isContinuousActive) {
            HudSectionHeader(
                code = "AI VOICE ANCLADA",
                title = "Hablar con OwnAILoader / JARVIS",
                trailing = {
                    HudStatusPill(
                        label = voice.phase.label,
                        dotColor = if (voice.isContinuousActive) tokens.statusActive else tokens.textMuted
                    )
                }
            )
            Text(
                text = "Usa el micrófono en modo continuo (Live) o en espera con «Hey Jarvis…» (Free Hand). Se ejecuta sobre tu backend BANKAY Core y las acciones locales del móvil.",
                style = MaterialTheme.typography.bodySmall,
                color = tokens.textSecondary
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                HudActionButton(
                    label = if (voice.isLiveActive) "Salir Live" else "Modo Live",
                    icon = if (voice.isLiveActive) Icons.Outlined.StopCircle else Icons.Outlined.GraphicEq,
                    onClick = { if (voice.isLiveActive) onStopVoice() else runWithMic(onToggleLiveMode) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("ownai_live_voice")
                )
                HudActionButton(
                    label = if (voice.isFreeHandActive) "Standby ON" else "Free Hand",
                    icon = Icons.Outlined.Hearing,
                    onClick = { if (voice.isFreeHandActive) onStopVoice() else runWithMic(onToggleFreeHandMode) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("ownai_freehand_voice")
                )
            }
            if (voice.partialTranscript.isNotBlank()) {
                Text(
                    text = "“${voice.partialTranscript}”",
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.accentSoft
                )
            }
            voice.lastDeviceActionNote?.let {
                Text(
                    text = "Acción local: $it",
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.statusActive
                )
            }
        }

        // Native OwnAILoader snapshot (OwnAILoader.php)
        fusion.ownAiNative?.let { native ->
            HudPanelCard(accentBorder = native.ready) {
                HudSectionHeader(
                    code = "OWN-AI NATIVO",
                    title = native.providerLabel.ifBlank { native.provider.ifBlank { "OwnAILoader" } },
                    trailing = {
                        HudStatusPill(
                            label = if (native.ready) "READY" else "ESPERA",
                            dotColor = if (native.ready) tokens.statusActive else tokens.statusWarning
                        )
                    }
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TelemetryMetricTile("MODELO", native.model.ifBlank { "—" }, Modifier.weight(1f))
                    TelemetryMetricTile("TRANSPORTE", native.transport.ifBlank { "—" }, Modifier.weight(1f))
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TelemetryMetricTile(
                        "NATIVE READY",
                        if (native.nativeReady) "SÍ" else "NO",
                        Modifier.weight(1f),
                        if (native.nativeReady) tokens.statusActive else tokens.statusWarning
                    )
                    TelemetryMetricTile(
                        "EXTERNAL",
                        if (native.externalReady) "SÍ" else "NO",
                        Modifier.weight(1f),
                        if (!native.externalReady) tokens.statusActive else tokens.statusWarning
                    )
                }
                if (native.reason.isNotBlank()) {
                    Text(
                        text = "Detalle: ${native.reason}",
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.textMuted
                    )
                }
            }
        }

        if (fusion.isLoadingOwnAiNative) {
            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = tokens.accent)
        }
        fusion.ownAiNativeError?.let { err ->
            Text(err, style = MaterialTheme.typography.labelSmall, color = tokens.statusWarning)
        }

        // Live bankay-ai/v1/status snapshot if queried
        state.coreAiStatus?.let { status ->
            HudPanelCard(accentBorder = true) {
                HudSectionHeader(code = status.schema, title = "Diagnóstico remoto de BANKAY AI")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TelemetryMetricTile(
                        label = "CORE",
                        value = status.coreVersion,
                        valueColor = if (status.coreReady) tokens.statusActive else tokens.statusWarning,
                        modifier = Modifier.weight(1f)
                    )
                    TelemetryMetricTile(
                        label = "CORTEX",
                        value = if (status.cortexAvailable) "ACTIVO" else "NO DISP.",
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TelemetryMetricTile("CAPACIDADES", status.capabilityCount.toString(), Modifier.weight(1f))
                    TelemetryMetricTile("FUNCIONES", status.functionCount.toString(), Modifier.weight(1f))
                }
                Text(
                    text = "Integración registrada: ${if (status.registered) "Sí" else "No"} · Disponible: ${if (status.integrationAvailable) "Sí" else "No"}",
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.textSecondary
                )
            }
        }

        // Strict Client-Side Policy Card
        HudPanelCard(accentBorder = true) {
            HudSectionHeader(code = "POLÍTICA CLIENTE", title = "Sin proveedores IA en el APK")
            listOf(
                "OpenAI SDK en Android" to "BLOQUEADO",
                "Gemini / Firebase AI en Android" to "BLOQUEADO",
                "Puente BANKAY Core / OwnAILoader" to "EXCLUSIVO"
            ).forEachIndexed { idx, (label, badge) ->
                if (idx > 0) HorizontalDivider(thickness = 1.dp, color = tokens.hairline.copy(alpha = 0.45f))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Block,
                            contentDescription = null,
                            tint = if (badge == "EXCLUSIVO") tokens.statusActive else tokens.statusOffline,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(text = label, style = MaterialTheme.typography.bodyMedium, color = tokens.textPrimary)
                    }
                    Text(
                        text = badge,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (badge == "EXCLUSIVO") tokens.statusActive else tokens.statusOffline
                    )
                }
            }
        }

        // Activation Dependency Checklist
        HudPanelCard {
            HudSectionHeader(code = "DEPENDENCIAS", title = "Verificación de enlace")
            AiDepRow("1. URL base WordPress BANKAY", if (coreConfigured) "LISTA" else "PENDIENTE", coreConfigured)
            HorizontalDivider(thickness = 1.dp, color = tokens.hairline.copy(alpha = 0.45f))
            AiDepRow("2. GET /bankay/v1/ai/health", if (healthOk) "HTTP OK" else "SIN VERIFICAR", healthOk)
            HorizontalDivider(thickness = 1.dp, color = tokens.hairline.copy(alpha = 0.45f))
            AiDepRow("3. Credenciales de sesión en RAM", if (state.hasSessionCredentials) "CARGADAS" else "AUSENTES", state.hasSessionCredentials)
            HorizontalDivider(thickness = 1.dp, color = tokens.hairline.copy(alpha = 0.45f))
            AiDepRow("4. /bankay/v1/own-ai/status", if (fusion.ownAiNative != null) "LEÍDO" else "PENDIENTE", fusion.ownAiNative != null)
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            HudActionButton(
                label = "OwnAI nativo",
                icon = Icons.Outlined.Memory,
                enabled = coreConfigured && !fusion.isLoadingOwnAiNative,
                onClick = onFetchNativeStatus,
                modifier = Modifier
                    .weight(1f)
                    .testTag("ownai_fetch_native")
            )
            HudActionButton(
                label = "Core /status",
                icon = Icons.Outlined.NetworkCheck,
                enabled = coreConfigured && state.hasSessionCredentials,
                onClick = onFetchCoreAiStatus,
                modifier = Modifier
                    .weight(1f)
                    .testTag("ownai_fetch_status")
            )
        }
        HudActionButton(
            label = "Abrir Conexiones",
            icon = Icons.Outlined.Settings,
            onClick = { onOpenApp(BankayAppId.SETTINGS) },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("ownai_open_settings")
        )

        OwnAiConfigAndTestCard(
            state = state,
            onFetchConfig = onFetchOwnAiConfig,
            onSaveConfig = onSaveOwnAiConfig,
            onTestPrompt = onTestOwnAiPrompt
        )

        AiOperatorBridgeCard(
            state = state,
            bearerTokenRam = bearerTokenRam,
            onBearerTokenChange = { bearerTokenRam = it },
            onCallOperator = { route, action, message, token ->
                onCallAiOperatorBridge(route, action, message, token, null)
            }
        )

        TelegramCallbackAgentsCard(
            state = state,
            bearerTokenRam = bearerTokenRam,
            onCallOperatorCallback = { route, callbackData, message, token ->
                onCallAiOperatorBridge(route, "callback", message, token, callbackData)
            },
            onDispatchUnified = onDispatchUnifiedContract
        )

        DualTelegramAndBridgeCard(
            state = state,
            onSwitchDualMode = onSwitchDualMode,
            onFetchBridgeContext = onFetchAiBridgeContext,
            onLinkTelegram = onLinkTelegramViaBridge,
            onOpenApp = onOpenApp
        )

        DokanOwnAiTasksCard(
            state = state,
            onFetchTasks = onFetchJarvisTasks
        )

        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
private fun AiDepRow(
    title: String,
    statusLabel: String,
    isMet: Boolean
) {
    val tokens = BankayTheme.tokens
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodySmall,
            color = tokens.textPrimary,
            modifier = Modifier.weight(1f)
        )
        HudStatusPill(
            label = statusLabel,
            dotColor = if (isMet) tokens.statusActive else tokens.statusOffline
        )
    }
}
