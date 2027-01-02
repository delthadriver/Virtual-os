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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.NetworkCheck
import androidx.compose.material.icons.outlined.PowerSettingsNew
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.ui.components.HudActionButton
import com.example.ui.components.HudPanelCard
import com.example.ui.components.HudSectionHeader
import com.example.ui.components.HudStatusPill
import com.example.ui.model.BackendLinkState
import com.example.ui.model.BankayAppId
import com.example.ui.model.BankayOsUiState
import com.example.ui.model.DesktopDensity
import com.example.ui.model.DualChannelMode
import com.example.ui.model.HudAccent
import com.example.ui.model.OsSettings
import com.example.ui.theme.ArcCyanPrimary
import com.example.ui.theme.BankayTheme
import com.example.ui.theme.CoreEmeraldPrimary
import com.example.ui.theme.ReactorBluePrimary
import com.example.ui.theme.TacticalAmberPrimary

private enum class SettingsTab(val label: String) {
    IDENTITY("Identidad"),
    APPEARANCE("Apariencia"),
    SECURITY("Seguridad"),
    CONNECTIONS("Conexiones")
}

@Composable
fun SettingsModule(
    state: BankayOsUiState,
    onUpdateSettings: ((OsSettings) -> OsSettings) -> Unit,
    onSaveConnection: (String, Boolean) -> Unit,
    onClearConnection: () -> Unit,
    onCheckBridgeHealth: () -> Unit,
    onApplySessionCredentials: (String, String) -> Unit,
    onSignInAppPassword: (String, String) -> Unit,
    onCreatePairingLink: () -> Unit,
    onStartLogin2Fa: (String, String) -> Unit,
    onCheckLogin2FaStatus: () -> Unit,
    onOpenHomePicker: () -> Unit,
    onOpenBootMenu: () -> Unit,
    onOpenApp: (BankayAppId) -> Unit,
    onClearFeedback: () -> Unit
) {
    val tokens = BankayTheme.tokens
    var activeTab by remember { mutableStateOf(SettingsTab.CONNECTIONS) }
    var aliasDraft by remember(state.settings.operatorAlias) { mutableStateOf(state.settings.operatorAlias) }
    var nodeDraft by remember(state.settings.nodeName) { mutableStateOf(state.settings.nodeName) }
    var urlDraft by remember(state.settings.backendBaseUrl) { mutableStateOf(state.settings.backendBaseUrl) }
    var tlsDraft by remember(state.settings.requireTlsOnly) { mutableStateOf(state.settings.requireTlsOnly) }
    var nonceDraft by remember { mutableStateOf("") }
    var authDraft by remember { mutableStateOf("") }
    var loginUserDraft by remember { mutableStateOf("") }
    var loginPassDraft by remember { mutableStateOf("") }
    var twoFaUserDraft by remember { mutableStateOf("") }
    var twoFaPassDraft by remember { mutableStateOf("") }

    LaunchedEffect(activeTab) {
        onClearFeedback()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        HudSectionHeader(
            code = "CFG-10 · SISTEMA",
            title = "Configuración del nodo virtual"
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SettingsTab.entries.forEach { tab ->
                FilterChip(
                    selected = activeTab == tab,
                    onClick = { activeTab = tab },
                    label = { Text(tab.label, style = MaterialTheme.typography.labelMedium) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = tokens.accent.copy(alpha = 0.22f),
                        selectedLabelColor = tokens.accentSoft
                    ),
                    modifier = Modifier.testTag("settings_tab_${tab.name.lowercase()}")
                )
            }
        }

        when (activeTab) {
            SettingsTab.IDENTITY -> {
                HudPanelCard(accentBorder = true) {
                    HudSectionHeader(code = "ID-01", title = "Identidad local")
                    OutlinedTextField(
                        value = aliasDraft,
                        onValueChange = { aliasDraft = it },
                        singleLine = true,
                        label = { Text("Alias del operador") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_alias_input"),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = tokens.accent,
                            unfocusedBorderColor = tokens.hairline
                        )
                    )
                    OutlinedTextField(
                        value = nodeDraft,
                        onValueChange = { nodeDraft = it },
                        singleLine = true,
                        label = { Text("Nombre del nodo móvil") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_node_input"),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = tokens.accent,
                            unfocusedBorderColor = tokens.hairline
                        )
                    )
                    HudActionButton(
                        label = "Guardar identidad",
                        icon = Icons.Outlined.Save,
                        onClick = {
                            onUpdateSettings {
                                it.copy(
                                    operatorAlias = aliasDraft.trim().ifEmpty { "Operador" },
                                    nodeName = nodeDraft.trim().ifEmpty { "BANKAY-MOBILE-01" }
                                )
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_save_identity")
                    )
                }
            }

            SettingsTab.APPEARANCE -> {
                HudPanelCard(accentBorder = true) {
                    HudSectionHeader(code = "UI-02", title = "Acento visual HUD")
                    HudAccent.entries.forEach { accent ->
                        val previewColor = when (accent) {
                            HudAccent.CYAN_ARC -> ArcCyanPrimary
                            HudAccent.REACTOR_BLUE -> ReactorBluePrimary
                            HudAccent.TACTICAL_AMBER -> TacticalAmberPrimary
                            HudAccent.CORE_EMERALD -> CoreEmeraldPrimary
                        }
                        val selected = state.settings.hudAccent == accent
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onUpdateSettings { it.copy(hudAccent = accent) }
                                }
                                .testTag("settings_accent_${accent.name.lowercase()}"),
                            shape = RoundedCornerShape(8.dp),
                            color = if (selected) previewColor.copy(alpha = 0.14f) else tokens.glassElevated.copy(alpha = 0.55f),
                            border = BorderStroke(1.dp, if (selected) previewColor else tokens.hairline)
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(18.dp)
                                            .clip(CircleShape)
                                            .background(previewColor)
                                            .border(1.dp, tokens.textPrimary.copy(alpha = 0.4f), CircleShape)
                                    )
                                    Text(
                                        text = accent.displayName,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = tokens.textPrimary
                                    )
                                }
                                Text(
                                    text = accent.code,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) previewColor else tokens.textMuted
                                )
                            }
                        }
                    }
                }

                HudPanelCard {
                    HudSectionHeader(code = "UI-03", title = "BANKAY JARVIS Frontend y escritorio")
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "BANKAY JARVIS en el frontend",
                                style = MaterialTheme.typography.bodyMedium,
                                color = tokens.textPrimary
                            )
                            Text(
                                text = "Reemplaza el escritorio clásico por la interfaz JARVIS (sidebar, topbar y panel de inicio).",
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.textSecondary
                            )
                        }
                        Switch(
                            checked = state.settings.jarvisFrontendEnabled,
                            onCheckedChange = { checked ->
                                onUpdateSettings { it.copy(jarvisFrontendEnabled = checked) }
                            },
                            modifier = Modifier.testTag("settings_jarvis_fe_switch")
                        )
                    }
                    Text(
                        text = "Intensidad de rejilla HUD: ${(state.settings.gridIntensity * 100).toInt()}%",
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.textSecondary
                    )
                    Slider(
                        value = state.settings.gridIntensity,
                        onValueChange = { value ->
                            onUpdateSettings { it.copy(gridIntensity = value) }
                        },
                        colors = SliderDefaults.colors(
                            thumbColor = tokens.accent,
                            activeTrackColor = tokens.accent
                        )
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Reducir animaciones del núcleo",
                            style = MaterialTheme.typography.bodyMedium,
                            color = tokens.textPrimary
                        )
                        Switch(
                            checked = state.settings.reducedMotion,
                            onCheckedChange = { checked ->
                                onUpdateSettings { it.copy(reducedMotion = checked) }
                            }
                        )
                    }
                    Text(
                        text = "Densidad de iconos (teléfono)",
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.textSecondary
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        DesktopDensity.entries.forEach { density ->
                            FilterChip(
                                selected = state.settings.desktopDensity == density,
                                onClick = {
                                    onUpdateSettings { it.copy(desktopDensity = density) }
                                },
                                label = {
                                    Text(
                                        "${density.displayName} (${density.compactColumns} col.)",
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                }
                            )
                        }
                    }
                }

                // Native [bankay_boot_menu] / BANKAY JARVIS OS Boot Menu configuration
                HudPanelCard(accentBorder = state.settings.bootMenuEnabled) {
                    HudSectionHeader(
                        code = "BOOT-03B",
                        title = "Menú de arranque [bankay_boot_menu]",
                        trailing = {
                            HudStatusPill(
                                label = if (state.settings.bootMenuEnabled) "ACTIVO" else "MANUAL",
                                dotColor = if (state.settings.bootMenuEnabled) tokens.statusActive else tokens.statusIdle
                            )
                        }
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Mostrar menú de arranque al iniciar",
                                style = MaterialTheme.typography.bodyMedium,
                                color = tokens.textPrimary
                            )
                            Text(
                                text = "Réplica nativa de BANKAY JARVIS OS (/bankay-os/) con cuenta regresiva y estado 8/8.",
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.textSecondary
                            )
                        }
                        Switch(
                            checked = state.settings.bootMenuEnabled,
                            onCheckedChange = { checked ->
                                onUpdateSettings { it.copy(bootMenuEnabled = checked) }
                            },
                            modifier = Modifier.testTag("settings_boot_menu_switch")
                        )
                    }
                    Text(
                        text = "Tiempo de selección (segundos): ${state.settings.bootMenuTimeoutSeconds}s",
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.textSecondary
                    )
                    Slider(
                        value = state.settings.bootMenuTimeoutSeconds.toFloat().coerceIn(5f, 120f),
                        onValueChange = { value ->
                            onUpdateSettings { it.copy(bootMenuTimeoutSeconds = value.toInt().coerceIn(5, 120)) }
                        },
                        valueRange = 5f..120f,
                        colors = SliderDefaults.colors(
                            thumbColor = tokens.accent,
                            activeTrackColor = tokens.accent
                        ),
                        modifier = Modifier.testTag("settings_boot_timeout_slider")
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(10, 15, 30, 60).forEach { seconds ->
                            FilterChip(
                                selected = state.settings.bootMenuTimeoutSeconds == seconds,
                                onClick = {
                                    onUpdateSettings { it.copy(bootMenuTimeoutSeconds = seconds) }
                                },
                                label = { Text("${seconds}s", style = MaterialTheme.typography.labelMedium) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = tokens.accent.copy(alpha = 0.22f),
                                    selectedLabelColor = tokens.accentSoft
                                ),
                                modifier = Modifier.testTag("settings_boot_timeout_${seconds}")
                            )
                        }
                    }
                    Text(
                        text = "Entrada predeterminada",
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.textSecondary
                    )
                    val bootEntries = remember {
                        listOf(
                            BankayAppId.DESKTOP to "Escritorio BANKAY",
                            BankayAppId.JARVIS_HUD to "JARVIS HUD",
                            BankayAppId.OWN_AI_LOADER to "OwnAILoader",
                            BankayAppId.MARKETPLACE to "Marketplace",
                            BankayAppId.ERP to "ERP",
                            BankayAppId.MARK85 to "MARK85"
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        bootEntries.forEach { (app, label) ->
                            FilterChip(
                                selected = state.settings.bootMenuDefaultApp == app,
                                onClick = {
                                    onUpdateSettings { it.copy(bootMenuDefaultApp = app) }
                                },
                                label = { Text(label, style = MaterialTheme.typography.labelMedium) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = tokens.accent.copy(alpha = 0.22f),
                                    selectedLabelColor = tokens.accentSoft
                                ),
                                modifier = Modifier.testTag("settings_boot_default_${app.name.lowercase()}")
                            )
                        }
                    }
                    HudActionButton(
                        label = "Probar menú de arranque ahora",
                        icon = Icons.Outlined.PowerSettingsNew,
                        onClick = onOpenBootMenu,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_open_boot_menu")
                    )
                }

                // Real Android Home Launcher configuration card
                HudPanelCard(accentBorder = state.isDefaultHomeLauncher) {
                    HudSectionHeader(
                        code = "HOME-04",
                        title = "Launcher Home de Android",
                        trailing = {
                            HudStatusPill(
                                label = if (state.isDefaultHomeLauncher) "ACTIVO" else "NO PRED.",
                                dotColor = if (state.isDefaultHomeLauncher) tokens.statusActive else tokens.statusWarning
                            )
                        }
                    )
                    Text(
                        text = "Establece BANKAY OS como tu pantalla de inicio predeterminada para ver tus módulos y las apps del teléfono al pulsar Inicio. Para abrir JARVIS desde cualquier otra app, añade el mosaico «JARVIS OS» en los Ajustes Rápidos de Android.",
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.textSecondary
                    )
                    HudActionButton(
                        label = "Elegir App de inicio",
                        icon = Icons.Outlined.Home,
                        onClick = onOpenHomePicker,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_open_home_picker")
                    )
                }
            }

            SettingsTab.SECURITY -> {
                HudPanelCard(accentBorder = true) {
                    HudSectionHeader(code = "SEC-04", title = "Postura de seguridad local")
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Bloqueo visual de sesión",
                                style = MaterialTheme.typography.bodyMedium,
                                color = tokens.textPrimary
                            )
                            Text(
                                text = "Muestra el acceso de bloqueo en la barra superior.",
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.textSecondary
                            )
                        }
                        Switch(
                            checked = state.settings.privacyOverlayEnabled,
                            onCheckedChange = { checked ->
                                onUpdateSettings { it.copy(privacyOverlayEnabled = checked) }
                            }
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Exigir HTTPS (TLS)",
                                style = MaterialTheme.typography.bodyMedium,
                                color = tokens.textPrimary
                            )
                            Text(
                                text = "Rechaza URLs sin cifrado al configurar el enlace.",
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.textSecondary
                            )
                        }
                        Switch(
                            checked = tlsDraft,
                            onCheckedChange = { checked ->
                                tlsDraft = checked
                                onUpdateSettings { it.copy(requireTlsOnly = checked) }
                            }
                        )
                    }
                    HudStatusPill(
                        label = "CREDENCIALES SOLO EN RAM · SIN SDKs DE IA EN APK",
                        dotColor = tokens.statusActive
                    )
                }

                // Real Consumer Pairing Link (/bankay/v1/ai/link/create)
                HudPanelCard {
                    HudSectionHeader(code = "PAIR-05", title = "Vinculación Telegram Consumer")
                    Text(
                        text = "Genera un código temporal vía POST /wp-json/bankay/v1/ai/link/create (requiere sesión en RAM).",
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.textSecondary
                    )
                    HudActionButton(
                        label = "Generar código de vinculación",
                        icon = Icons.Outlined.Link,
                        enabled = state.settings.backendBaseUrl.isNotBlank() &&
                            state.hasSessionCredentials &&
                            !state.fusion.isLoadingSecurity,
                        onClick = onCreatePairingLink,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_create_pairing_link")
                    )
                    state.fusion.pairingLink?.let { link ->
                        Text(
                            text = "Código: ${link.code} (${link.deliveryChannel})",
                            style = MaterialTheme.typography.titleMedium,
                            color = tokens.accent
                        )
                        if (link.instructions.isNotBlank()) {
                            Text(
                                text = link.instructions,
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.textSecondary
                            )
                        }
                    }
                }

                // Real 2FA Challenge Flow (/bankay/v1/ai/login-2fa/start & /status)
                HudPanelCard {
                    HudSectionHeader(code = "2FA-06", title = "Reto de acceso 2FA (solo RAM)")
                    Text(
                        text = "Inicia un reto 2FA entregado por bot Consumer. La contraseña no se almacena en el dispositivo.",
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.textSecondary
                    )
                    OutlinedTextField(
                        value = twoFaUserDraft,
                        onValueChange = { twoFaUserDraft = it },
                        singleLine = true,
                        label = { Text("Usuario o correo WP") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_2fa_user"),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = tokens.accent,
                            unfocusedBorderColor = tokens.hairline
                        )
                    )
                    OutlinedTextField(
                        value = twoFaPassDraft,
                        onValueChange = { twoFaPassDraft = it },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        label = { Text("Contraseña (no persistente)") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_2fa_pass"),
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
                            label = "Iniciar reto",
                            icon = Icons.Outlined.VerifiedUser,
                            enabled = state.settings.backendBaseUrl.isNotBlank() &&
                                twoFaUserDraft.isNotBlank() &&
                                twoFaPassDraft.isNotBlank() &&
                                !state.fusion.isLoadingSecurity,
                            onClick = {
                                val u = twoFaUserDraft
                                val p = twoFaPassDraft
                                twoFaPassDraft = ""
                                onStartLogin2Fa(u, p)
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("settings_2fa_start")
                        )
                        HudActionButton(
                            label = "Estado 2FA",
                            icon = Icons.Outlined.NetworkCheck,
                            enabled = state.fusion.login2FaChallenge != null && !state.fusion.isLoadingSecurity,
                            onClick = onCheckLogin2FaStatus,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("settings_2fa_check")
                        )
                    }
                    state.fusion.login2FaChallenge?.let { ch ->
                        HudStatusPill(
                            label = "RETO: ${ch.status.uppercase()}",
                            dotColor = if (ch.status.equals("approved", true)) tokens.statusActive else tokens.statusWarning
                        )
                        Text(ch.message, style = MaterialTheme.typography.bodySmall, color = tokens.textSecondary)
                    }
                    state.fusion.securityError?.let { err ->
                        Text(err, style = MaterialTheme.typography.labelSmall, color = tokens.statusWarning)
                    }
                }
            }

            SettingsTab.CONNECTIONS -> {
                val (statusLabel, statusColor) = when (val s = state.backendLinkState) {
                    BackendLinkState.Unconfigured -> "NO CONFIGURADO" to tokens.statusWarning
                    is BackendLinkState.Ready -> "GUARDADO · SIN VERIFICAR" to tokens.accent
                    is BackendLinkState.Checking -> "VERIFICANDO..." to tokens.statusWarning
                    is BackendLinkState.Reachable -> "HTTP ${s.httpCode} (${s.latencyMs} ms)" to tokens.statusActive
                    is BackendLinkState.Unreachable -> "SIN RESPUESTA" to tokens.statusOffline
                }

                HudPanelCard(accentBorder = true) {
                    HudSectionHeader(
                        code = "REST-05",
                        title = "Servidor WordPress BANKAY",
                        trailing = {
                            HudStatusPill(label = statusLabel, dotColor = statusColor)
                        }
                    )
                    Text(
                        text = "URL base real de tu sitio BANKAY (sin /wp-json). La verificación consulta GET /wp-json/bankay/v1/ai/health.",
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.textSecondary
                    )
                    OutlinedTextField(
                        value = urlDraft,
                        onValueChange = { urlDraft = it },
                        singleLine = true,
                        label = { Text("URL base BANKAY") },
                        placeholder = { Text("https://bankay.infinityfreeapp.com/") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_url_input"),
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
                            label = "Guardar",
                            icon = Icons.Outlined.Save,
                            onClick = { onSaveConnection(urlDraft, tlsDraft) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("settings_save_url")
                        )
                        HudActionButton(
                            label = "Limpiar",
                            icon = Icons.Outlined.DeleteOutline,
                            onClick = {
                                urlDraft = ""
                                nonceDraft = ""
                                authDraft = ""
                                onClearConnection()
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("settings_clear_url")
                        )
                    }
                    HudActionButton(
                        label = "Verificar /bankay/v1/ai/health",
                        icon = if (state.settings.backendBaseUrl.isBlank()) Icons.Outlined.CloudOff else Icons.Outlined.NetworkCheck,
                        enabled = state.settings.backendBaseUrl.isNotBlank() &&
                            state.backendLinkState !is BackendLinkState.Checking,
                        onClick = onCheckBridgeHealth,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_probe_url")
                    )
                }

                // Dual Engine Card (OwnAILoader + Telegram Operations / Consumer)
                HudPanelCard(accentBorder = state.settings.ownAiDualTelegramEnabled) {
                    HudSectionHeader(
                        code = "DUAL-06",
                        title = "Motor Dual: OwnAILoader + Telegram",
                        trailing = {
                            HudStatusPill(
                                label = if (state.settings.ownAiDualTelegramEnabled) "DUAL" else "LOCAL",
                                dotColor = if (state.settings.ownAiDualTelegramEnabled) tokens.statusActive else tokens.accent
                            )
                        }
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Modo dual (Operaciones + Consumidor)",
                                style = MaterialTheme.typography.bodyMedium,
                                color = tokens.textPrimary
                            )
                            Text(
                                text = "Combina OwnAILoader / AI Operator Bridge con los bots de Telegram de operaciones y consumidor.",
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.textSecondary
                            )
                        }
                        Switch(
                            checked = state.settings.ownAiDualTelegramEnabled,
                            onCheckedChange = { checked ->
                                onUpdateSettings { it.copy(ownAiDualTelegramEnabled = checked) }
                            },
                            modifier = Modifier.testTag("settings_dual_mode_switch")
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        DualChannelMode.entries.forEach { mode ->
                            FilterChip(
                                selected = state.settings.dualChannelMode == mode,
                                onClick = { onUpdateSettings { it.copy(dualChannelMode = mode) } },
                                label = { Text(mode.label, style = MaterialTheme.typography.labelMedium) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = tokens.accent.copy(alpha = 0.22f),
                                    selectedLabelColor = tokens.accentSoft
                                ),
                                modifier = Modifier.testTag("settings_channel_mode_${mode.name.lowercase()}")
                            )
                        }
                    }
                    HudActionButton(
                        label = "Abrir OwnAILoader y Operator Bridge",
                        icon = Icons.Outlined.Link,
                        onClick = { onOpenApp(BankayAppId.OWN_AI_LOADER) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_open_ownai_bridge")
                    )
                }

                // Direct client login via WordPress Application Password (RAM only)
                HudPanelCard(accentBorder = true) {
                    HudSectionHeader(
                        code = "LOGIN CLIENTE",
                        title = "Acceso con usuario y contraseña",
                        trailing = {
                            HudStatusPill(
                                label = if (state.hasSessionCredentials) "CONECTADO" else "SIN SESIÓN",
                                dotColor = if (state.hasSessionCredentials) tokens.statusActive else tokens.statusIdle
                            )
                        }
                    )
                    Text(
                        text = "Usa tu usuario de WordPress y una Contraseña de Aplicación (solo RAM). Al entrar, la app consulta automáticamente tus permisos en /roles/capabilities.",
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.textSecondary
                    )
                    OutlinedTextField(
                        value = loginUserDraft,
                        onValueChange = { loginUserDraft = it },
                        singleLine = true,
                        label = { Text("Usuario BANKAY / WordPress") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_login_user"),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = tokens.accent,
                            unfocusedBorderColor = tokens.hairline
                        )
                    )
                    OutlinedTextField(
                        value = loginPassDraft,
                        onValueChange = { loginPassDraft = it },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        label = { Text("Contraseña de aplicación WP") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_login_pass"),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = tokens.accent,
                            unfocusedBorderColor = tokens.hairline
                        )
                    )
                    HudActionButton(
                        label = "Entrar y cargar permisos",
                        icon = Icons.Outlined.VerifiedUser,
                        enabled = state.settings.backendBaseUrl.isNotBlank() &&
                            loginUserDraft.isNotBlank() &&
                            loginPassDraft.isNotBlank(),
                        onClick = {
                            val u = loginUserDraft
                            val p = loginPassDraft
                            loginPassDraft = ""
                            onSignInAppPassword(u, p)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_login_submit")
                    )
                }

                // In-memory session credentials card (advanced)
                HudPanelCard {
                    HudSectionHeader(
                        code = "AUTH-RAM",
                        title = "Sesión avanzada (Nonce / Header)",
                        trailing = {
                            HudStatusPill(
                                label = if (state.hasSessionCredentials) "CARGADA" else "AUSENTE",
                                dotColor = if (state.hasSessionCredentials) tokens.statusActive else tokens.statusIdle
                            )
                        }
                    )
                    Text(
                        text = "Requerida por /portada/chat, /portada/history, /modal/historial y /bankay-ai/v1/status. Nunca se guarda en disco.",
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.textSecondary
                    )
                    OutlinedTextField(
                        value = nonceDraft,
                        onValueChange = { nonceDraft = it },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        label = { Text("X-WP-Nonce (opcional)") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_nonce_input"),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = tokens.accent,
                            unfocusedBorderColor = tokens.hairline
                        )
                    )
                    OutlinedTextField(
                        value = authDraft,
                        onValueChange = { authDraft = it },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        label = { Text("Header Authorization (opcional)") },
                        placeholder = { Text("Basic ... o Bearer ...") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_auth_input"),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = tokens.accent,
                            unfocusedBorderColor = tokens.hairline
                        )
                    )
                    HudActionButton(
                        label = "Aplicar en sesión",
                        icon = Icons.Outlined.Key,
                        onClick = { onApplySessionCredentials(nonceDraft, authDraft) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_apply_creds")
                    )

                    if (state.settingsFeedback != null) {
                        Text(
                            text = state.settingsFeedback,
                            style = MaterialTheme.typography.labelSmall,
                            color = tokens.accentSoft
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}
