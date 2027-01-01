package com.example.ui.modules

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Hearing
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.StopCircle
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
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
fun DesktopWorkspace(
    state: BankayOsUiState,
    isWideScreen: Boolean,
    onOpenApp: (BankayAppId) -> Unit,
    onFocusWindow: (BankayAppId) -> Unit,
    onToggleLiveMode: () -> Unit,
    onToggleFreeHandMode: () -> Unit,
    onStopVoice: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = BankayTheme.tokens
    val context = LocalContext.current
    val voice = state.voiceState
    val scrollState = rememberScrollState()
    val desktopApps = BankayAppId.entries.filter { it != BankayAppId.DESKTOP }
    val columns = if (isWideScreen) 5 else state.settings.desktopDensity.compactColumns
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

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Desktop Hero Identity & Live Clock Card
        HudPanelCard(accentBorder = true, padding = 16.dp) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = state.settings.nodeName,
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.accent
                    )
                    Text(
                        text = state.currentTimeLabel,
                        style = MaterialTheme.typography.displayLarge,
                        color = tokens.textPrimary
                    )
                    Text(
                        text = "${state.currentDateLabel} · ${state.settings.operatorAlias}",
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.textSecondary
                    )
                }
                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val ownAiReady = state.canSendJarvisChat || state.fusion.ownAiNative?.ready == true
                    HudStatusPill(
                        label = when {
                            ownAiReady -> "OwnAI: ON"
                            state.ownAiState.name == "AWAITING_CORE" -> "OwnAI: ESPERA"
                            else -> "OwnAI: OFF"
                        },
                        dotColor = when {
                            ownAiReady -> tokens.statusActive
                            state.ownAiState.name == "AWAITING_CORE" -> tokens.statusWarning
                            else -> tokens.statusOffline
                        }
                    )
                    HudStatusPill(
                        label = when (state.backendLinkState) {
                            is BackendLinkState.Reachable -> "HTTP ${state.backendLinkState.httpCode}"
                            is BackendLinkState.Ready -> "URL LISTA"
                            is BackendLinkState.Checking -> "SONDEANDO"
                            is BackendLinkState.Unreachable -> "SIN RESPUESTA"
                            BackendLinkState.Unconfigured -> "SIN ENLACE"
                        },
                        dotColor = when (state.backendLinkState) {
                            is BackendLinkState.Reachable -> tokens.statusActive
                            is BackendLinkState.Ready -> tokens.accent
                            is BackendLinkState.Checking -> tokens.statusWarning
                            is BackendLinkState.Unreachable -> tokens.statusOffline
                            BackendLinkState.Unconfigured -> tokens.statusWarning
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Real local telemetry strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TelemetryMetricTile(
                    label = "BATERÍA",
                    value = state.telemetry.batteryPercent?.let {
                        if (state.telemetry.isCharging) "$it% ⚡" else "$it%"
                    } ?: "N/D",
                    modifier = Modifier.weight(1f)
                )
                TelemetryMetricTile(
                    label = "RED LOCAL",
                    value = state.telemetry.networkTransport,
                    modifier = Modifier.weight(1f)
                )
                TelemetryMetricTile(
                    label = "VENTANAS",
                    value = state.openWindowsCount.toString(),
                    valueColor = tokens.accentSoft,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                HudActionButton(
                    label = if (voice.isLiveActive) "Salir Live" else "JARVIS Live",
                    icon = if (voice.isLiveActive) Icons.Outlined.StopCircle else Icons.Outlined.GraphicEq,
                    onClick = { if (voice.isLiveActive) onStopVoice() else runWithMic(onToggleLiveMode) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("desktop_jarvis_live")
                )
                HudActionButton(
                    label = if (voice.isFreeHandActive) "Standby ON" else "Free Hand",
                    icon = Icons.Outlined.Hearing,
                    onClick = { if (voice.isFreeHandActive) onStopVoice() else runWithMic(onToggleFreeHandMode) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("desktop_jarvis_freehand")
                )
            }
            if (voice.isContinuousActive || voice.partialTranscript.isNotBlank() || voice.lastDeviceActionNote != null) {
                Text(
                    text = when {
                        voice.partialTranscript.isNotBlank() -> "“${voice.partialTranscript}”"
                        voice.lastDeviceActionNote != null -> "Acción: ${voice.lastDeviceActionNote}"
                        voice.isFreeHandActive -> "Free Hand en espera: di «Hey Jarvis…»"
                        else -> "Modo Live activo (${voice.phase.label})"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.accentSoft
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                HudActionButton(
                    label = "OwnAILoader",
                    icon = Icons.Outlined.Memory,
                    onClick = { onOpenApp(BankayAppId.OWN_AI_LOADER) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("desktop_quick_ownai")
                )
                HudActionButton(
                    label = "Conexiones",
                    icon = Icons.Outlined.Settings,
                    onClick = { onOpenApp(BankayAppId.SETTINGS) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("desktop_quick_settings")
                )
            }
        }

        HudPanelCard(accentBorder = true, padding = 14.dp) {
            HudSectionHeader(
                code = "EJECUCIÓN PRIMARIA",
                title = "Plan único offline-first"
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = tokens.statusActive.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, tokens.statusActive)
                ) {
                    Text(
                        text = "ACTIVO",
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.statusActive
                    )
                }
                Text(
                    text = "Portando módulos a superficies NERV nativas",
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.bodyMedium,
                    color = tokens.textPrimary
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Sin delegación · una sola cadena de trabajo · instalación verificada al cerrar cada bloque",
                style = MaterialTheme.typography.labelSmall,
                color = tokens.textSecondary
            )
        }

        // Open / Minimized Windows Task Strip (if any)
        if (state.windows.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                HudSectionHeader(
                    code = "TASK-BAR",
                    title = "Ventanas activas (${state.windows.size})"
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    state.windows.forEach { win ->
                        Surface(
                            modifier = Modifier
                                .clickable { onFocusWindow(win.appId) }
                                .testTag("task_chip_${win.appId.name.lowercase()}"),
                            shape = RoundedCornerShape(8.dp),
                            color = if (!win.isMinimized && state.activeWindowId == win.appId) {
                                tokens.accent.copy(alpha = 0.18f)
                            } else {
                                tokens.glassPanel
                            },
                            border = BorderStroke(
                                1.dp,
                                if (win.isMinimized) tokens.hairline else tokens.hairlineStrong
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = win.appId.icon,
                                    contentDescription = null,
                                    tint = if (win.isMinimized) tokens.textMuted else tokens.accent,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = win.appId.shortTitle,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (win.isMinimized) tokens.textSecondary else tokens.textPrimary
                                )
                            }
                        }
                    }
                }
            }
        }

        // Desktop App Grid
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            HudSectionHeader(
                code = "BANKAY DESKTOP",
                title = "Módulos del ecosistema"
            )
            desktopApps.chunked(columns).forEach { rowApps ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    rowApps.forEach { app ->
                        DesktopModuleIcon(
                            app = app,
                            isOpen = state.windows.any { it.appId == app },
                            isServerDenied = state.isAppPermittedByServer(app) == false,
                            badgeCount = if (app == BankayAppId.NOTIFICATIONS) {
                                state.unreadNotificationsCount
                            } else {
                                0
                            },
                            onClick = { onOpenApp(app) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    repeat(columns - rowApps.size) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }

        // Bottom safe padding above floating dock
        Spacer(modifier = Modifier.height(88.dp))
    }
}

@Composable
private fun DesktopModuleIcon(
    app: BankayAppId,
    isOpen: Boolean,
    isServerDenied: Boolean,
    badgeCount: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = BankayTheme.tokens
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(
                if (isOpen) tokens.accent.copy(alpha = 0.12f) else tokens.glassPanel.copy(alpha = 0.72f)
            )
            .border(
                1.dp,
                when {
                    isServerDenied -> tokens.statusOffline.copy(alpha = 0.45f)
                    isOpen -> tokens.hairlineStrong
                    else -> tokens.hairline
                },
                RoundedCornerShape(10.dp)
            )
            .clickable { onClick() }
            .padding(vertical = 12.dp, horizontal = 6.dp)
            .testTag("desktop_icon_${app.name.lowercase()}"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        BadgedBox(
            badge = {
                if (isServerDenied) {
                    Badge(
                        containerColor = tokens.statusOffline,
                        contentColor = Color.White
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Lock,
                            contentDescription = "Sin permiso del servidor",
                            modifier = Modifier.size(10.dp)
                        )
                    }
                } else if (badgeCount > 0) {
                    Badge(
                        containerColor = tokens.statusWarning,
                        contentColor = Color.Black
                    ) {
                        Text(
                            text = badgeCount.coerceAtMost(9).toString(),
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }
            }
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(tokens.glassElevated)
                    .border(
                        1.dp,
                        when {
                            isServerDenied -> tokens.statusOffline.copy(alpha = 0.45f)
                            app.requiresOwnAi -> tokens.statusWarning.copy(alpha = 0.45f)
                            else -> tokens.accent.copy(alpha = 0.42f)
                        },
                        RoundedCornerShape(10.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = app.icon,
                    contentDescription = app.title,
                    tint = when {
                        isServerDenied -> tokens.textMuted
                        app.requiresOwnAi -> tokens.statusWarning
                        else -> tokens.accent
                    },
                    modifier = Modifier.size(24.dp)
                )
            }
        }
        Text(
            text = app.shortTitle,
            style = MaterialTheme.typography.bodySmall,
            color = tokens.textPrimary,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = app.code,
            style = MaterialTheme.typography.labelSmall,
            color = tokens.textMuted,
            maxLines = 1
        )
    }
}
