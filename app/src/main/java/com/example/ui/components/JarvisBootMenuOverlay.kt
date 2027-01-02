package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.model.BankayAppId
import com.example.ui.model.BankayOsUiState
import com.example.ui.theme.BankayTheme
import kotlinx.coroutines.delay

/**
 * Réplica nativa de [bankay_boot_menu] / BANKAY JARVIS OS:
 * - Tiempo de selección configurable (por defecto 30 s)
 * - Entrada predeterminada (por defecto Escritorio BANKAY)
 * - Indicador compacto de los 8 módulos conectados reales
 */
@Composable
fun JarvisBootMenuOverlay(
    state: BankayOsUiState,
    onSelectEntry: (BankayAppId) -> Unit,
    onProbeAll: () -> Unit
) {
    val tokens = BankayTheme.tokens
    val totalSeconds = state.settings.bootMenuTimeoutSeconds.coerceIn(5, 120)
    var remainingSeconds by remember(totalSeconds) { mutableIntStateOf(totalSeconds) }
    var timerPaused by remember { mutableStateOf(false) }
    var selectedEntry by remember(state.settings.bootMenuDefaultApp) {
        mutableStateOf(state.settings.bootMenuDefaultApp)
    }

    val bootEntries = remember {
        listOf(
            BankayAppId.DESKTOP to "Escritorio BANKAY (/bankay-os/)",
            BankayAppId.JARVIS_HUD to "Asistente JARVIS HUD",
            BankayAppId.OWN_AI_LOADER to "OwnAILoader & Operator Bridge",
            BankayAppId.MARKETPLACE to "Marketplace Intelligence",
            BankayAppId.ERP to "BANKAY ERP Command Center",
            BankayAppId.MARK85 to "MARK85 Command Center"
        )
    }

    LaunchedEffect(timerPaused, totalSeconds) {
        if (timerPaused) return@LaunchedEffect
        while (remainingSeconds > 0) {
            delay(1_000L)
            remainingSeconds -= 1
        }
        onSelectEntry(selectedEntry)
    }

    val connected = computeConnectedModules(state)
    val onlineCount = connected.count { it.statusLabel == "ONLINE" }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xF0050914))
            .padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = Color(0xFF0D1528),
            border = BorderStroke(1.dp, tokens.accent.copy(alpha = 0.4f)),
            shadowElevation = 24.dp
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "BANKAY JARVIS OS · BOOT MENU",
                            style = MaterialTheme.typography.labelSmall,
                            color = tokens.accentSoft
                        )
                        Text(
                            text = "Selector de arranque",
                            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                            color = tokens.textPrimary
                        )
                    }
                    HudStatusPill(
                        label = if (timerPaused) "PAUSA" else "${remainingSeconds}s",
                        dotColor = if (timerPaused) tokens.statusWarning else tokens.accent
                    )
                }

                LinearProgressIndicator(
                    progress = { (remainingSeconds.toFloat() / totalSeconds.toFloat()).coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth(),
                    color = tokens.accent,
                    trackColor = Color(0xFF1A2540)
                )

                Text(
                    text = "⌘ CONNECTED MODULES $onlineCount/8 · Entrada predeterminada: ${state.settings.bootMenuDefaultApp.shortTitle}",
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.textSecondary
                )

                // Compact 8-module pills
                connected.chunked(2).forEach { pair ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        pair.forEach { mod ->
                            val isOn = mod.statusLabel == "ONLINE"
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color(0xFF0A1122))
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(if (isOn) tokens.statusActive else tokens.statusOffline)
                                )
                                Text(
                                    text = mod.name,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isOn) tokens.textPrimary else tokens.textMuted,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                // Selectable boot entries
                bootEntries.forEach { (app, label) ->
                    val isSelected = selectedEntry == app
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                timerPaused = true
                                selectedEntry = app
                            }
                            .testTag("boot_entry_${app.name.lowercase()}"),
                        shape = RoundedCornerShape(10.dp),
                        color = if (isSelected) tokens.accent.copy(alpha = 0.18f) else Color(0xFF111C33),
                        border = BorderStroke(1.dp, if (isSelected) tokens.accent else tokens.hairline.copy(alpha = 0.55f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(app.icon, null, tint = if (isSelected) tokens.accent else tokens.textSecondary, modifier = Modifier.size(20.dp))
                            Text(label, style = MaterialTheme.typography.bodyMedium, color = tokens.textPrimary, modifier = Modifier.weight(1f))
                            if (app == state.settings.bootMenuDefaultApp) {
                                Text("DEFAULT", style = MaterialTheme.typography.labelSmall, color = tokens.accentSoft)
                            }
                        }
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    HudActionButton(
                        label = if (timerPaused) "Reanudar" else "Pausar",
                        icon = if (timerPaused) Icons.Outlined.PlayArrow else Icons.Outlined.Pause,
                        onClick = { timerPaused = !timerPaused },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("boot_menu_pause_button")
                    )
                    HudActionButton(
                        label = "Entrar ahora",
                        icon = Icons.Outlined.PlayArrow,
                        onClick = { onSelectEntry(selectedEntry) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("boot_menu_enter_button")
                    )
                }
                if (onlineCount < 8 && state.settings.backendBaseUrl.isNotBlank()) {
                    HudActionButton(
                        label = "Re-sondear módulos 8/8",
                        icon = Icons.Outlined.Refresh,
                        onClick = onProbeAll,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("boot_menu_probe_button")
                    )
                }
            }
        }
    }
}
