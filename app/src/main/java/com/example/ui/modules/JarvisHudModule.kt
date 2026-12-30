package com.example.ui.modules

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.automirrored.outlined.VolumeOff
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Hearing
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.MicOff
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.StopCircle
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material3.AssistChip
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.local.JarvisCorePhase
import com.example.data.local.JarvisVoiceMode
import com.example.ui.components.ArcCoreVisualizer
import com.example.ui.components.HudActionButton
import com.example.ui.components.HudPanelCard
import com.example.ui.components.HudSectionHeader
import com.example.ui.components.HudStatusPill
import com.example.ui.components.TelemetryMetricTile
import com.example.ui.model.BankayAppId
import com.example.ui.model.BankayOsUiState
import com.example.ui.theme.BankayTheme

@Composable
fun JarvisHudModule(
    state: BankayOsUiState,
    onRefreshDiagnostics: () -> Unit,
    onSendChat: (String) -> Unit,
    onSyncHistory: () -> Unit,
    onClearHistory: () -> Unit,
    onStartVoice: () -> Unit,
    onStopVoice: () -> Unit,
    onToggleLiveMode: () -> Unit,
    onToggleFreeHandMode: () -> Unit,
    onSetVoiceTargetAgent: (Boolean) -> Unit,
    onToggleTts: () -> Unit,
    onApproveAgentToken: () -> Unit,
    onRejectAgentToken: () -> Unit,
    onOpenApp: (BankayAppId) -> Unit
) {
    val tokens = BankayTheme.tokens
    val context = LocalContext.current
    var draft by remember { mutableStateOf("") }
    var pendingAudioAction by remember { mutableStateOf<(() -> Unit)?>(null) }
    val enabled = state.canSendJarvisChat
    val voice = state.voiceState
    val pendingChatApproval = state.chatMessages.lastOrNull()?.let { !it.isUser && it.requiresApprovalPrompt } == true
    val pendingAgentToken = state.fusion.pendingApprovalToken

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            pendingAudioAction?.invoke()
        }
        pendingAudioAction = null
    }

    fun runWithMic(action: () -> Unit) {
        val hasPerm = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (hasPerm) {
            action()
        } else {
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
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            HudStatusPill(
                label = "MOTOR: ${state.ownAiState.label}",
                dotColor = if (enabled) tokens.statusActive else tokens.statusOffline
            )
            if (voice.mode != JarvisVoiceMode.IDLE) {
                HudStatusPill(
                    label = voice.mode.label.uppercase(),
                    dotColor = if (voice.isLiveActive) tokens.statusWarning else tokens.statusActive
                )
            }
        }

        ArcCoreVisualizer(
            size = 168.dp,
            coreColor = when (voice.phase) {
                JarvisCorePhase.LISTENING -> tokens.statusActive
                JarvisCorePhase.THINKING -> tokens.accentSoft
                JarvisCorePhase.EXECUTING -> tokens.statusWarning
                JarvisCorePhase.SPEAKING -> tokens.accent
                JarvisCorePhase.STANDBY -> if (voice.isFreeHandActive || enabled) tokens.accent else tokens.statusWarning
            },
            reducedMotion = state.settings.reducedMotion,
            centerLabel = "JARVIS",
            centerSubLabel = voice.phase.label
        )

        // Voice Live & Free Hand Standby Deck (replicates bankay-voz-asistente.js + bankay-os-voice.js)
        HudPanelCard(accentBorder = voice.isContinuousActive) {
            HudSectionHeader(
                code = "AI VOICE · OWN-AI",
                title = "Live & Free Hand (standby)",
                trailing = {
                    HudStatusPill(
                        label = voice.phase.label,
                        dotColor = if (voice.isContinuousActive || voice.isListening) tokens.statusActive else tokens.textMuted
                    )
                }
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                HudActionButton(
                    label = if (voice.isLiveActive) "Salir Live" else "Modo Live",
                    icon = if (voice.isLiveActive) Icons.Outlined.StopCircle else Icons.Outlined.GraphicEq,
                    onClick = {
                        if (voice.isLiveActive) onStopVoice() else runWithMic(onToggleLiveMode)
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("jarvis_live_mode_button")
                )
                HudActionButton(
                    label = if (voice.isFreeHandActive) "Standby ON" else "Free Hand",
                    icon = Icons.Outlined.Hearing,
                    onClick = {
                        if (voice.isFreeHandActive) onStopVoice() else runWithMic(onToggleFreeHandMode)
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("jarvis_freehand_button")
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                HudActionButton(
                    label = if (voice.isListening && !voice.isContinuousActive) "Detener" else "1 turno",
                    icon = if (voice.isListening) Icons.Outlined.MicOff else Icons.Outlined.Mic,
                    enabled = !state.isSendingChat,
                    onClick = {
                        if (voice.isListening || voice.isContinuousActive) onStopVoice()
                        else runWithMic(onStartVoice)
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("jarvis_voice_button")
                )
                HudActionButton(
                    label = if (voice.ttsEnabled) "Voz ON" else "Voz OFF",
                    icon = if (voice.ttsEnabled) Icons.AutoMirrored.Outlined.VolumeUp else Icons.AutoMirrored.Outlined.VolumeOff,
                    onClick = onToggleTts,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("jarvis_tts_toggle")
                )
            }

            // Backend execution route switch: /portada/chat vs direct Autonomous Agent /bankay-aa/v1/goal
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = !state.voiceTargetAgent,
                    onClick = { onSetVoiceTargetAgent(false) },
                    label = { Text("JARVIS /portada/chat", style = MaterialTheme.typography.labelSmall) },
                    modifier = Modifier.testTag("voice_target_portada")
                )
                FilterChip(
                    selected = state.voiceTargetAgent,
                    onClick = { onSetVoiceTargetAgent(true) },
                    label = { Text("Agente AA /goal", style = MaterialTheme.typography.labelSmall) },
                    modifier = Modifier.testTag("voice_target_agent")
                )
            }

            Text(
                text = when (voice.mode) {
                    JarvisVoiceMode.LIVE -> "Conversación continua activa: habla con naturalidad, JARVIS responde y vuelve a escuchar automáticamente."
                    JarvisVoiceMode.FREE_HAND -> "Standby manos libres activo: di «Hey Jarvis…» u «Oye Jarvis…» para activar una orden."
                    else -> "Incluye acciones locales del móvil (abrir apps, llamadas, SMS, alarmas, Wi-Fi, búsqueda web) y envío directo al servidor BANKAY."
                },
                style = MaterialTheme.typography.labelSmall,
                color = tokens.textSecondary
            )

            if (voice.partialTranscript.isNotBlank()) {
                Text(
                    text = "“${voice.partialTranscript}”",
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.accentSoft
                )
            }
            voice.lastDeviceActionNote?.let { note ->
                Text(
                    text = "Acción del móvil: $note",
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.statusActive
                )
            }
            voice.voiceError?.let { err ->
                Text(
                    text = err,
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.statusWarning
                )
            }
        }

        // Autonomous Agent Real Token Approval Card (/bankay-aa/v1/approve | /reject)
        if (!pendingAgentToken.isNullOrBlank()) {
            HudPanelCard(accentBorder = true) {
                HudSectionHeader(code = "APROBACIÓN REQUERIDA", title = "Agente autónomo en espera")
                Text(
                    text = state.fusion.pendingApprovalSummary ?: "El agente solicita confirmación para ejecutar una acción.",
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.textPrimary
                )
                Text(
                    text = "Di «confirmar» o «cancelar», o usa los botones:",
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.statusWarning
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HudActionButton(
                        label = "APROBAR",
                        icon = Icons.Outlined.CheckCircle,
                        onClick = onApproveAgentToken,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("jarvis_aa_approve")
                    )
                    HudActionButton(
                        label = "RECHAZAR",
                        icon = Icons.Outlined.Close,
                        onClick = onRejectAgentToken,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("jarvis_aa_reject")
                    )
                }
            }
        }

        // Real /portada/chat conversation card
        HudPanelCard(accentBorder = enabled) {
            HudSectionHeader(
                code = if (state.voiceTargetAgent) "POST /bankay-aa/v1/goal" else "POST /portada/chat",
                title = "Canal unificado JARVIS5",
                trailing = {
                    Row {
                        IconButton(
                            onClick = onSyncHistory,
                            enabled = enabled,
                            modifier = Modifier.testTag("jarvis_sync_history")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Sync,
                                contentDescription = "Sincronizar historial",
                                tint = if (enabled) tokens.accent else tokens.textMuted,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        IconButton(
                            onClick = onClearHistory,
                            enabled = enabled && state.chatMessages.isNotEmpty(),
                            modifier = Modifier.testTag("jarvis_clear_history")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteOutline,
                                contentDescription = "Borrar historial remoto",
                                tint = if (enabled && state.chatMessages.isNotEmpty()) tokens.statusOffline else tokens.textMuted,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            )

            if (state.chatMessages.isNotEmpty()) {
                state.chatHistorySource?.let { src ->
                    Text(
                        text = "Origen historial: $src",
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.textMuted
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    state.chatMessages.takeLast(12).forEach { msg ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(
                                    if (msg.isUser) tokens.accent.copy(alpha = 0.14f)
                                    else tokens.glassElevated
                                )
                                .border(
                                    1.dp,
                                    if (msg.requiresApprovalPrompt) tokens.statusWarning else tokens.hairline,
                                    RoundedCornerShape(8.dp)
                                )
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = if (msg.isUser) state.settings.operatorAlias else "JARVIS5",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (msg.isUser) tokens.accentSoft else tokens.accent
                                )
                                Text(
                                    text = msg.timestampLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = tokens.textMuted
                                )
                            }
                            Text(
                                text = msg.text,
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.textPrimary
                            )
                        }
                    }
                }
            } else {
                Text(
                    text = "Sin mensajes cargados. Usa «Modo Live», «Free Hand» o escribe una orden.",
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.textMuted
                )
            }

            if (enabled && pendingChatApproval && pendingAgentToken.isNullOrBlank()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HudActionButton(
                        label = "CONFIRMAR",
                        icon = Icons.Outlined.CheckCircle,
                        onClick = { onSendChat("confirmar") },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("jarvis_approve_button")
                    )
                    HudActionButton(
                        label = "CANCELAR",
                        icon = Icons.Outlined.Close,
                        onClick = { onSendChat("cancelar") },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("jarvis_cancel_button")
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("mis matches", "mi portafolio", "mis mensajes").forEach { intent ->
                    AssistChip(
                        onClick = { onSendChat(intent) },
                        enabled = enabled && !state.isSendingChat,
                        label = { Text(intent, style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }

            OutlinedTextField(
                value = draft,
                onValueChange = { draft = it },
                enabled = enabled && !state.isSendingChat,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("jarvis_prompt_input"),
                placeholder = {
                    Text(
                        text = if (enabled) "Escribe orden o consulta..." else "Requiere BANKAY Core + sesión activa",
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.textMuted
                    )
                },
                trailingIcon = {
                    if (state.isSendingChat) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = tokens.accent
                        )
                    } else {
                        IconButton(
                            onClick = {
                                val toSend = draft
                                draft = ""
                                onSendChat(toSend)
                            },
                            enabled = enabled && draft.isNotBlank()
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.Send,
                                contentDescription = "Enviar a JARVIS",
                                tint = if (enabled && draft.isNotBlank()) tokens.accent else tokens.textMuted
                            )
                        }
                    }
                },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = tokens.accent,
                    unfocusedBorderColor = tokens.hairline,
                    disabledBorderColor = tokens.hairline,
                    disabledTextColor = tokens.textMuted
                )
            )

            if (state.chatError != null) {
                Text(
                    text = state.chatError,
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.statusWarning,
                    textAlign = TextAlign.Start
                )
            }
        }

        // Real local device diagnostics
        HudPanelCard(accentBorder = false) {
            HudSectionHeader(
                code = "TELEMETRÍA LOCAL",
                title = "Diagnóstico real del terminal",
                trailing = {
                    IconButton(
                        onClick = onRefreshDiagnostics,
                        modifier = Modifier.testTag("jarvis_refresh_diagnostics")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Refresh,
                            contentDescription = "Actualizar diagnóstico local",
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
                    label = "MODELO",
                    value = state.telemetry.deviceModel,
                    modifier = Modifier.weight(1f)
                )
                TelemetryMetricTile(
                    label = "SISTEMA",
                    value = state.telemetry.androidVersion,
                    modifier = Modifier.weight(1f)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TelemetryMetricTile(
                    label = "MEMORIA APP",
                    value = "${state.telemetry.appMemoryUsedMb}/${state.telemetry.appMemoryMaxMb} MB",
                    modifier = Modifier.weight(1f)
                )
                TelemetryMetricTile(
                    label = "ACTIVO",
                    value = state.telemetry.uptimeLabel,
                    valueColor = tokens.accentSoft,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            HudActionButton(
                label = "Ver OwnAILoader",
                icon = Icons.Outlined.Memory,
                onClick = { onOpenApp(BankayAppId.OWN_AI_LOADER) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("jarvis_open_ownai")
            )
            HudActionButton(
                label = "Configurar enlace",
                icon = Icons.Outlined.Settings,
                onClick = { onOpenApp(BankayAppId.SETTINGS) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("jarvis_open_settings")
            )
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}
