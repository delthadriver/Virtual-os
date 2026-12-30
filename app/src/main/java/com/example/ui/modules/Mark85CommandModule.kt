package com.example.ui.modules

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Hearing
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.StopCircle
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.ui.components.HudActionButton
import com.example.ui.components.HudPanelCard
import com.example.ui.components.HudSectionHeader
import com.example.ui.components.HudStatusPill
import com.example.ui.components.TelemetryMetricTile
import com.example.ui.model.BackendLinkState
import com.example.ui.model.BankayAppId
import com.example.ui.model.BankayOsUiState
import com.example.ui.theme.BankayTheme

@Composable
fun Mark85CommandModule(
    state: BankayOsUiState,
    onRefreshMark85: () -> Unit,
    onFetchAgentCatalog: () -> Unit,
    onRunAgentSkill: (String) -> Unit,
    onApproveAgentToken: () -> Unit,
    onRejectAgentToken: () -> Unit,
    onToggleLiveMode: () -> Unit,
    onToggleFreeHandMode: () -> Unit,
    onStopVoice: () -> Unit,
    onSendGoal: (String) -> Unit,
    onStopAgent: () -> Unit,
    onOpenApp: (BankayAppId) -> Unit
) {
    val tokens = BankayTheme.tokens
    val context = LocalContext.current
    val fusion = state.fusion
    val voice = state.voiceState
    val canQuery = state.settings.backendBaseUrl.isNotBlank() && state.hasSessionCredentials
    var goalDraft by remember { mutableStateOf("") }
    var pendingAudioAction by remember { mutableStateOf<(() -> Unit)?>(null) }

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

    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_command_banner_1798599459552)
    } else {
        null
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Holographic Banner Header
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 8.5f)
                .clip(RoundedCornerShape(10.dp))
        ) {
            AsyncImage(
                model = R.drawable.img_command_banner_1798599459552,
                contentDescription = stringResource(R.string.cd_command_banner),
                placeholder = previewPainter,
                error = previewPainter,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(Color.Black.copy(alpha = 0.85f), Color.Black.copy(alpha = 0.25f))
                        )
                    )
                    .padding(16.dp)
            ) {
                Column(
                    modifier = Modifier.align(Alignment.CenterStart),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "DIVISIÓN TÁCTICA · CMD-03",
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.accent
                    )
                    Text(
                        text = "MARK85 Command",
                        style = MaterialTheme.typography.displayMedium,
                        color = tokens.textPrimary
                    )
                    HudStatusPill(
                        label = when (state.backendLinkState) {
                            is BackendLinkState.Reachable -> "HOST HTTP ${state.backendLinkState.httpCode}"
                            is BackendLinkState.Ready -> "ENDPOINT PENDIENTE"
                            is BackendLinkState.Checking -> "VERIFICANDO..."
                            is BackendLinkState.Unreachable -> "DESCONECTADO"
                            BackendLinkState.Unconfigured -> "SIN ENLACE ACTIVO"
                        },
                        dotColor = if (state.backendLinkState is BackendLinkState.Reachable) tokens.statusActive else tokens.statusWarning
                    )
                }
            }
        }

        // Controls
        HudPanelCard(accentBorder = true) {
            HudSectionHeader(
                code = "AA + MASTER CONTROL",
                title = "Telemetría operativa en vivo",
                trailing = {
                    if (fusion.isLoadingMark85) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = tokens.accent)
                    }
                }
            )
            Text(
                text = "Consulta GET /bankay-master/v1/status y /bankay-aa/v1/session del servidor real.",
                style = MaterialTheme.typography.bodySmall,
                color = tokens.textSecondary
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                HudActionButton(
                    label = "Consultar estado",
                    icon = Icons.Outlined.Refresh,
                    enabled = canQuery && !fusion.isLoadingMark85,
                    onClick = onRefreshMark85,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("mark85_refresh_status")
                )
                HudActionButton(
                    label = "STOP",
                    icon = Icons.Outlined.StopCircle,
                    enabled = canQuery && !fusion.isLoadingMark85,
                    onClick = onStopAgent,
                    modifier = Modifier.testTag("mark85_stop_agent")
                )
            }
            fusion.mark85Error?.let { err ->
                Text(err, style = MaterialTheme.typography.labelSmall, color = tokens.statusWarning)
            }
            fusion.autonomousResponseNote?.let { note ->
                Text(note, style = MaterialTheme.typography.labelSmall, color = tokens.accentSoft)
            }
        }

        // Autonomous Agent session snapshot
        fusion.autonomousSession?.let { aa ->
            HudPanelCard(accentBorder = true) {
                HudSectionHeader(
                    code = "GET /bankay-aa/v1/session",
                    title = "Agente autónomo (${aa.name})",
                    trailing = {
                        HudStatusPill(
                            label = aa.status.uppercase(),
                            dotColor = if (aa.status.equals("running", true)) tokens.statusActive else tokens.accent
                        )
                    }
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TelemetryMetricTile("TURNOS", aa.turns.toString(), Modifier.weight(1f))
                    TelemetryMetricTile("RUN ID", aa.lastRunId, Modifier.weight(1f))
                }
                Text(
                    text = "Memoria: ${aa.memoryScope}",
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.textMuted
                )
                if (aa.recentActivity.isNotEmpty()) {
                    HorizontalDivider(thickness = 1.dp, color = tokens.hairline.copy(alpha = 0.45f))
                    aa.recentActivity.take(6).forEach { act ->
                        Text("• $act", style = MaterialTheme.typography.bodySmall, color = tokens.textPrimary)
                    }
                }
            }
        }

        // Pending one-time approval token from Autonomous Agent
        if (!fusion.pendingApprovalToken.isNullOrBlank()) {
            HudPanelCard(accentBorder = true) {
                HudSectionHeader(code = "APROBACIÓN 900s", title = "Autorización pendiente del agente")
                Text(
                    text = fusion.pendingApprovalSummary ?: "El agente autónomo solicita confirmación explícita.",
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.textPrimary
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
                            .testTag("mark85_approve_token")
                    )
                    HudActionButton(
                        label = "RECHAZAR",
                        icon = Icons.Outlined.Close,
                        onClick = onRejectAgentToken,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("mark85_reject_token")
                    )
                }
            }
        }

        // Goal submission + Voice Live/Free Hand standby
        HudPanelCard {
            HudSectionHeader(
                code = "POST /bankay-aa/v1/goal",
                title = "Enviar objetivo operativo",
                trailing = {
                    HudStatusPill(
                        label = voice.phase.label,
                        dotColor = if (voice.isContinuousActive) tokens.statusActive else tokens.textMuted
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
                    onClick = { if (voice.isLiveActive) onStopVoice() else runWithMic(onToggleLiveMode) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("mark85_live_voice")
                )
                HudActionButton(
                    label = if (voice.isFreeHandActive) "Standby ON" else "Free Hand",
                    icon = Icons.Outlined.Hearing,
                    onClick = { if (voice.isFreeHandActive) onStopVoice() else runWithMic(onToggleFreeHandMode) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("mark85_freehand_voice")
                )
            }
            OutlinedTextField(
                value = goalDraft,
                onValueChange = { goalDraft = it },
                enabled = canQuery && !fusion.isLoadingMark85,
                label = { Text("Objetivo para el agente autónomo") },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("mark85_goal_input"),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = tokens.accent,
                    unfocusedBorderColor = tokens.hairline
                )
            )
            HudActionButton(
                label = "Despachar objetivo",
                icon = Icons.AutoMirrored.Outlined.Send,
                enabled = canQuery && goalDraft.isNotBlank() && !fusion.isLoadingMark85,
                onClick = {
                    val g = goalDraft
                    goalDraft = ""
                    onSendGoal(g)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("mark85_send_goal")
            )
        }

        // Autonomous Agent Skills & Tools catalog (/bankay-aa/v1/skills & /tools)
        HudPanelCard {
            HudSectionHeader(
                code = "SKILLS & TOOLS",
                title = "Habilidades disponibles de JARVIS",
                trailing = {
                    if (fusion.isLoadingAgentCatalog) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = tokens.accent)
                    }
                }
            )
            HudActionButton(
                label = "Cargar catálogo /skills y /tools",
                icon = Icons.Outlined.Build,
                enabled = canQuery && !fusion.isLoadingAgentCatalog,
                onClick = onFetchAgentCatalog,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("mark85_fetch_catalog")
            )
            if (fusion.agentSkills.isNotEmpty()) {
                Text(
                    text = "Habilidades (${fusion.agentSkills.size}):",
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.accent
                )
                fusion.agentSkills.take(12).forEach { sk ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(sk.label, style = MaterialTheme.typography.bodySmall, color = tokens.textPrimary)
                            if (sk.description.isNotBlank()) {
                                Text(sk.description, style = MaterialTheme.typography.labelSmall, color = tokens.textMuted)
                            }
                        }
                        HudActionButton(
                            label = "Ejecutar",
                            icon = Icons.Outlined.PlayArrow,
                            enabled = canQuery && !fusion.isLoadingMark85,
                            onClick = { onRunAgentSkill(sk.id) },
                            modifier = Modifier.testTag("mark85_run_skill_${sk.id}")
                        )
                    }
                    HorizontalDivider(thickness = 1.dp, color = tokens.hairline.copy(alpha = 0.35f))
                }
            }
            if (fusion.agentTools.isNotEmpty()) {
                Text(
                    text = "Herramientas registradas (${fusion.agentTools.size}):",
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.accentSoft
                )
                fusion.agentTools.take(16).forEach { t ->
                    Text(
                        text = "• ${t.label} [${t.domain} · ${t.risk}]",
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.textSecondary
                    )
                }
            }
        }

        // Master Control snapshot
        fusion.masterControl?.let { mc ->
            HudPanelCard {
                HudSectionHeader(code = "MASTER CONTROL", title = mc.version)
                HudStatusPill(
                    label = if (mc.connectorConfigured) "CONECTOR CONFIGURADO" else "CONECTOR SIN CONFIGURAR",
                    dotColor = if (mc.connectorConfigured) tokens.statusActive else tokens.statusWarning
                )
                if (mc.authority.isNotBlank()) {
                    Text(mc.authority, style = MaterialTheme.typography.bodySmall, color = tokens.textSecondary)
                }
                if (mc.activePlugins.isNotEmpty()) {
                    Text(
                        text = "Plugins activos (${mc.activePlugins.size}):",
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.accent
                    )
                    mc.activePlugins.take(10).forEach { p ->
                        Text("• $p", style = MaterialTheme.typography.labelSmall, color = tokens.textMuted)
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            HudActionButton(
                label = "Configurar REST",
                icon = Icons.Outlined.Settings,
                onClick = { onOpenApp(BankayAppId.SETTINGS) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("mark85_open_settings")
            )
            HudActionButton(
                label = "BANKAY Core",
                icon = Icons.Outlined.Hub,
                onClick = { onOpenApp(BankayAppId.CORE) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("mark85_open_core")
            )
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}
