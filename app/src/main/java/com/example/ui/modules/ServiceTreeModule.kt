package com.example.ui.modules

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.components.HudActionButton
import com.example.ui.components.HudPanelCard
import com.example.ui.components.HudSectionHeader
import com.example.ui.components.HudStatusPill
import com.example.ui.components.TelemetryMetricTile
import com.example.ui.model.BankayAppId
import com.example.ui.model.BankayEcosystemCatalogRef
import com.example.ui.model.BankayOsUiState
import com.example.ui.model.ServiceCapabilitySnapshot
import com.example.ui.theme.BankayTheme
import java.util.Locale

private enum class ServiceTreeTab(val label: String) {
    CAPABILITIES("Capacidades"),
    PLUGINS("Plugins"),
    CATALOG("Mapa TG (456)")
}

@Composable
fun ServiceTreeModule(
    state: BankayOsUiState,
    onFetchTree: () -> Unit,
    onRunCapability: (String, Map<String, String>, Boolean) -> Unit,
    onClearResult: () -> Unit,
    onOpenApp: (BankayAppId) -> Unit
) {
    val tokens = BankayTheme.tokens
    val fusion = state.fusion
    val hasUrl = state.settings.backendBaseUrl.isNotBlank()
    val hasCreds = state.hasSessionCredentials
    val tree = fusion.serviceTree

    var tab by remember { mutableStateOf(ServiceTreeTab.CAPABILITIES) }
    var searchQuery by remember { mutableStateOf("") }
    var statusFilter by remember { mutableStateOf("all") }
    var pendingConfirm by remember { mutableStateOf<ServiceCapabilitySnapshot?>(null) }
    var jsonArgKey by remember { mutableStateOf("") }
    var jsonArgVal by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        HudPanelCard(accentBorder = true) {
            HudSectionHeader(
                code = "SVC-09 · DINÁMICO",
                title = "Árbol de Servicios",
                trailing = {
                    HudStatusPill(
                        label = when {
                            tree == null -> "SIN CARGAR"
                            tree.safeMode -> "SAFE MODE"
                            tree.executionEnabled -> "EXEC ON"
                            else -> "SOLO LECTURA"
                        },
                        dotColor = when {
                            tree == null -> tokens.statusWarning
                            tree.executionEnabled && !tree.safeMode -> tokens.statusActive
                            else -> tokens.statusWarning
                        }
                    )
                }
            )
            Text(
                text = "Descubre plugins instalados y capacidades ejecutables en tiempo real desde /wp-json/bankay/v1/jarvis-fe/tree.",
                style = MaterialTheme.typography.bodySmall,
                color = tokens.textSecondary
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                HudActionButton(
                    label = "Descubrir servicios",
                    icon = Icons.Outlined.Sync,
                    enabled = hasUrl && hasCreds && !fusion.isLoadingServiceTree,
                    onClick = onFetchTree,
                    modifier = Modifier.weight(1f).testTag("service_tree_load_button")
                )
                if (!hasCreds) {
                    HudActionButton(
                        label = "Iniciar sesión",
                        icon = Icons.Outlined.Settings,
                        onClick = { onOpenApp(BankayAppId.SETTINGS) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            if (tree != null) {
                Spacer(modifier = Modifier.height(6.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TelemetryMetricTile(label = "PLUGINS", value = tree.plugins.size.toString(), modifier = Modifier.weight(1f))
                    TelemetryMetricTile(label = "CAPACIDADES", value = tree.capabilities.size.toString(), modifier = Modifier.weight(1f))
                    TelemetryMetricTile(
                        label = "LISTAS",
                        value = tree.capabilities.count { it.executable && it.authorized }.toString(),
                        valueColor = tokens.statusActive,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            if (fusion.isLoadingServiceTree || fusion.isRunningCapability) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = tokens.accent)
                    Text("Consultando Control Plane...", style = MaterialTheme.typography.labelSmall, color = tokens.accentSoft)
                }
            }
            fusion.serviceTreeError?.let { err ->
                Text(err, style = MaterialTheme.typography.labelSmall, color = tokens.statusWarning)
            }
            fusion.serviceRunResult?.let { res ->
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = tokens.statusActive.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, tokens.statusActive.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("RESULTADO DE EJECUCIÓN", style = MaterialTheme.typography.labelSmall, color = tokens.statusActive)
                            TextButton(onClick = onClearResult) {
                                Text("Limpiar", style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary)
                            }
                        }
                        Text(res, style = MaterialTheme.typography.bodySmall, color = tokens.textPrimary)
                    }
                }
            }
        }

        // Tabs
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            ServiceTreeTab.entries.forEach { t ->
                FilterChip(
                    selected = tab == t,
                    onClick = { tab = t },
                    label = { Text(t.label, style = MaterialTheme.typography.labelMedium) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = tokens.accent.copy(alpha = 0.22f),
                        selectedLabelColor = tokens.accentSoft
                    ),
                    modifier = Modifier.testTag("service_tree_tab_${t.name.lowercase()}")
                )
            }
        }

        when (tab) {
            ServiceTreeTab.CAPABILITIES -> {
                if (!hasCreds) {
                    HudPanelCard {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.CloudOff, contentDescription = null, tint = tokens.statusWarning)
                            Text(
                                "Inicia sesión en Ajustes para descubrir y ejecutar las capacidades del servidor WordPress.",
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.textSecondary
                            )
                        }
                    }
                } else {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        singleLine = true,
                        placeholder = { Text("Buscar dominio, servicio o capacidad...") },
                        leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null, tint = tokens.accent) },
                        modifier = Modifier.fillMaxWidth().testTag("service_tree_search"),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = tokens.accent,
                            unfocusedBorderColor = tokens.hairline,
                            focusedTextColor = tokens.textPrimary,
                            unfocusedTextColor = tokens.textPrimary
                        )
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("all" to "Todas", "ready" to "Ready", "declared" to "Declaradas", "missing" to "Ausentes").forEach { (k, lbl) ->
                            FilterChip(
                                selected = statusFilter == k,
                                onClick = { statusFilter = k },
                                label = { Text(lbl, style = MaterialTheme.typography.labelSmall) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = tokens.accent.copy(alpha = 0.2f),
                                    selectedLabelColor = tokens.accentSoft
                                )
                            )
                        }
                    }
                    val filtered = remember(tree, searchQuery, statusFilter) {
                        val q = searchQuery.trim().lowercase(Locale.ROOT)
                        tree?.capabilities.orEmpty().filter { c ->
                            (statusFilter == "all" || c.status.equals(statusFilter, true)) &&
                                (q.isEmpty() || c.id.lowercase(Locale.ROOT).contains(q) ||
                                    c.label.lowercase(Locale.ROOT).contains(q) ||
                                    c.domain.lowercase(Locale.ROOT).contains(q) ||
                                    c.service.lowercase(Locale.ROOT).contains(q))
                        }
                    }
                    HudPanelCard {
                        HudSectionHeader(code = "CAPS", title = "Capacidades (${filtered.size})")
                        if (filtered.isEmpty()) {
                            Text(
                                text = if (tree == null) "Pulsa «Descubrir servicios» para consultar el servidor." else "Ninguna capacidad coincide con el filtro.",
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.textMuted
                            )
                        } else {
                            filtered.take(80).forEach { cap ->
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(cap.label, style = MaterialTheme.typography.bodyMedium, color = tokens.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(
                                            text = "${cap.domain} › ${cap.service} · ${cap.status.uppercase(Locale.ROOT)} · riesgo=${cap.risk}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (cap.executable && cap.authorized) tokens.statusActive else tokens.textMuted
                                        )
                                        Text(cap.id, style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                    if (cap.executable && cap.authorized) {
                                        HudActionButton(
                                            label = "Ejecutar",
                                            icon = Icons.Outlined.PlayArrow,
                                            enabled = !fusion.isRunningCapability,
                                            onClick = {
                                                jsonArgKey = ""
                                                jsonArgVal = ""
                                                pendingConfirm = cap
                                            },
                                            modifier = Modifier.testTag("cap_run_${cap.id.take(24)}")
                                        )
                                    }
                                }
                                HorizontalDivider(thickness = 1.dp, color = tokens.hairline)
                            }
                        }
                    }
                }
            }

            ServiceTreeTab.PLUGINS -> {
                HudPanelCard {
                    HudSectionHeader(code = "PLUGINS", title = "Plugins detectados (${tree?.plugins?.size ?: 0})")
                    val plugins = tree?.plugins.orEmpty()
                    if (plugins.isEmpty()) {
                        Text(
                            "Al instalar o eliminar plugins en WordPress, pulsa «Descubrir servicios» para actualizar esta lista en vivo.",
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.textMuted
                        )
                    } else {
                        plugins.forEach { p ->
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Outlined.Extension, contentDescription = null, tint = tokens.accent, modifier = Modifier.size(18.dp))
                                    Column {
                                        Text(p.name, style = MaterialTheme.typography.bodyMedium, color = tokens.textPrimary)
                                        Text("${p.id} · v${p.version}", style = MaterialTheme.typography.labelSmall, color = tokens.textMuted)
                                    }
                                }
                                HudStatusPill(
                                    label = p.status.uppercase(Locale.ROOT),
                                    dotColor = if (p.status.equals("ready", true) || p.status.equals("active", true)) tokens.statusActive else tokens.statusWarning
                                )
                            }
                            HorizontalDivider(thickness = 1.dp, color = tokens.hairline)
                        }
                    }
                }
            }

            ServiceTreeTab.CATALOG -> {
                HudPanelCard {
                    HudSectionHeader(code = "CATÁLOGO", title = "23 grupos / 456 rutas Telegram (referencia)")
                    Text(
                        "Mapa estático extraído de telegram-callback-catalog.json en el código fuente. Para ejecución en vivo usa la pestaña «Capacidades».",
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.textSecondary
                    )
                    BankayEcosystemCatalogRef.groups.forEach { g ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(g.label, style = MaterialTheme.typography.bodyMedium, color = tokens.textPrimary)
                                Text(g.prefix, style = MaterialTheme.typography.labelSmall, color = tokens.textMuted)
                            }
                            HudStatusPill(label = "${g.callbackCount} rutas", dotColor = tokens.accent)
                        }
                        HorizontalDivider(thickness = 1.dp, color = tokens.hairline)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(72.dp))
    }

    pendingConfirm?.let { cap ->
        AlertDialog(
            onDismissRequest = { pendingConfirm = null },
            containerColor = tokens.glassPanel,
            title = { Text("Ejecutar capacidad", color = tokens.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(cap.id, style = MaterialTheme.typography.labelMedium, color = tokens.accent)
                    Text(
                        "Riesgo: ${cap.risk} · Se enviará a POST /wp-json/bankay/v1/jarvis-fe/run con confirmed=true.",
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.textSecondary
                    )
                    OutlinedTextField(
                        value = jsonArgKey,
                        onValueChange = { jsonArgKey = it },
                        label = { Text("Parámetro opcional (clave)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = jsonArgVal,
                        onValueChange = { jsonArgVal = it },
                        label = { Text("Valor opcional") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val map = if (jsonArgKey.isNotBlank()) mapOf(jsonArgKey.trim() to jsonArgVal.trim()) else emptyMap()
                        onRunCapability(cap.id, map, true)
                        pendingConfirm = null
                    },
                    modifier = Modifier.testTag("cap_confirm_run_button")
                ) {
                    Text("Confirmar y ejecutar", color = tokens.accent)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingConfirm = null }) {
                    Text("Cancelar", color = tokens.textSecondary)
                }
            }
        )
    }
}
