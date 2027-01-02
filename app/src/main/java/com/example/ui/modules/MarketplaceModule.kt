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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.Handshake
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.ui.components.HudActionButton
import com.example.ui.components.HudPanelCard
import com.example.ui.components.HudSectionHeader
import com.example.ui.components.HudStatusPill
import com.example.ui.components.TelemetryMetricTile
import com.example.ui.model.BankayAppId
import com.example.ui.model.BankayOsUiState
import com.example.ui.theme.BankayTheme
import java.util.Locale

@Composable
fun MarketplaceModule(
    state: BankayOsUiState,
    onFetchMarket: (Boolean) -> Unit,
    onFetchMatches: () -> Unit,
    onOpenApp: (BankayAppId) -> Unit
) {
    val tokens = BankayTheme.tokens
    val fusion = state.fusion
    val hasUrl = state.settings.backendBaseUrl.isNotBlank()
    val terminal = fusion.marketTerminal
    val countdown = fusion.marketCountdown

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        HudPanelCard(accentBorder = true) {
            HudSectionHeader(
                code = "MKT-05 · TERMINAL",
                title = "BANKAY Market Terminal",
                trailing = {
                    HudStatusPill(
                        label = when {
                            terminal != null -> terminal.phase.uppercase()
                            hasUrl -> "SIN CARGAR"
                            else -> "SIN URL"
                        },
                        dotColor = if (terminal != null) tokens.statusActive else tokens.statusWarning
                    )
                }
            )
            Text(
                text = "Endpoints oficiales del código fuente: /wp-json/bankay/v1/market/terminal, /market/countdown/summary y /mi/matches.",
                style = MaterialTheme.typography.bodySmall,
                color = tokens.textSecondary
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                HudActionButton(
                    label = "Cargar mercado",
                    icon = Icons.Outlined.Sync,
                    enabled = hasUrl && !fusion.isLoadingMarket,
                    onClick = { onFetchMarket(false) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("market_load_button")
                )
                HudActionButton(
                    label = "Refrescar FX",
                    icon = Icons.Outlined.Refresh,
                    enabled = hasUrl && !fusion.isLoadingMarket,
                    onClick = { onFetchMarket(true) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("market_refresh_button")
                )
            }
            if (fusion.isLoadingMarket) {
                Spacer(modifier = Modifier.height(6.dp))
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    strokeWidth = 2.dp,
                    color = tokens.accent
                )
            }
            fusion.marketError?.let { err ->
                Spacer(modifier = Modifier.height(4.dp))
                Text(text = err, style = MaterialTheme.typography.labelSmall, color = tokens.statusWarning)
            }
        }

        if (!hasUrl && terminal == null) {
            HudPanelCard {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CloudOff,
                        contentDescription = null,
                        tint = tokens.statusWarning,
                        modifier = Modifier.size(32.dp)
                    )
                    Text(
                        text = "Sin servidor configurado",
                        style = MaterialTheme.typography.titleMedium,
                        color = tokens.textPrimary
                    )
                    Text(
                        text = "Configura la URL base de tu sitio BANKAY para leer datos reales del mercado.",
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.textSecondary,
                        textAlign = TextAlign.Center
                    )
                    HudActionButton(
                        label = "Configurar conexión",
                        icon = Icons.Outlined.Settings,
                        onClick = { onOpenApp(BankayAppId.SETTINGS) },
                        modifier = Modifier.testTag("marketplace_open_settings")
                    )
                }
            }
        }

        // Countdown summary
        countdown?.let { cd ->
            HudPanelCard {
                HudSectionHeader(code = "COUNTDOWN", title = "Resumen de órdenes y ventanas")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TelemetryMetricTile("EN ESPERA", cd.waitingOrders.toString(), Modifier.weight(1f))
                    TelemetryMetricTile("ABIERTAS", cd.openOrders.toString(), Modifier.weight(1f), tokens.accentSoft)
                    TelemetryMetricTile("VENTANAS", cd.activeWindows.toString(), Modifier.weight(1f))
                }
                cd.earliestExpiresAt?.let { exp ->
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Próximo vencimiento: $exp",
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.textMuted
                    )
                }
            }
        }

        // Terminal Breadth + Sectors + Movers
        terminal?.let { t ->
            HudPanelCard(accentBorder = true) {
                HudSectionHeader(code = "BREADTH · ${t.date}", title = "Amplitud de mercado (${t.breadth.total})")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TelemetryMetricTile("ALZA", t.breadth.up.toString(), Modifier.weight(1f), tokens.statusActive)
                    TelemetryMetricTile("BAJA", t.breadth.down.toString(), Modifier.weight(1f), tokens.statusOffline)
                    TelemetryMetricTile("FLAT", t.breadth.flat.toString(), Modifier.weight(1f))
                }
            }

            if (t.sectors.isNotEmpty()) {
                HudPanelCard {
                    HudSectionHeader(code = "SECTORES", title = "Actividad por categoría (${t.sectors.size})")
                    t.sectors.take(8).forEachIndexed { idx, s ->
                        if (idx > 0) HorizontalDivider(thickness = 1.dp, color = tokens.hairline.copy(alpha = 0.45f))
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(s.category, style = MaterialTheme.typography.bodyMedium, color = tokens.textPrimary)
                                Text(
                                    "Items: ${s.count} · ↑${s.up} ↓${s.down}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = tokens.textMuted
                                )
                            }
                            Text(
                                String.format(Locale.US, "Vol %.0f", s.volume),
                                style = MaterialTheme.typography.labelSmall,
                                color = tokens.accentSoft
                            )
                        }
                    }
                }
            }

            if (t.movers.isNotEmpty()) {
                HudPanelCard {
                    HudSectionHeader(code = "MOVERS", title = "Mayores variaciones (${t.movers.size})")
                    t.movers.take(10).forEachIndexed { idx, m ->
                        if (idx > 0) HorizontalDivider(thickness = 1.dp, color = tokens.hairline.copy(alpha = 0.45f))
                        val deltaColor = when {
                            m.deltaPct > 0.009 -> tokens.statusActive
                            m.deltaPct < -0.009 -> tokens.statusOffline
                            else -> tokens.textMuted
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(m.name, style = MaterialTheme.typography.bodyMedium, color = tokens.textPrimary)
                                Text(m.category.ifBlank { "—" }, style = MaterialTheme.typography.labelSmall, color = tokens.textMuted)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    String.format(Locale.US, "%.2f", m.price),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = tokens.textPrimary
                                )
                                Text(
                                    String.format(Locale.US, "%+.2f%%", m.deltaPct),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = deltaColor
                                )
                            }
                        }
                    }
                }
            }
        }

        // MatchMe Authenticated Panel
        HudPanelCard {
            HudSectionHeader(
                code = "GET /mi/matches",
                title = "Mis matches de mercado",
                trailing = {
                    HudStatusPill(
                        label = if (state.hasSessionCredentials) "SESIÓN OK" else "BLOQUEADO",
                        dotColor = if (state.hasSessionCredentials) tokens.statusActive else tokens.statusOffline
                    )
                }
            )
            Spacer(modifier = Modifier.height(8.dp))
            HudActionButton(
                label = "Consultar mis matches",
                icon = Icons.Outlined.Handshake,
                enabled = hasUrl && state.hasSessionCredentials && !fusion.isLoadingMarket,
                onClick = onFetchMatches,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("market_fetch_matches")
            )
            if (fusion.marketMatchesLoaded && fusion.miMatches.isEmpty()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "No tienes matches activos en este momento.",
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.textMuted
                )
            } else {
                fusion.miMatches.forEachIndexed { idx, match ->
                    if (idx > 0) HorizontalDivider(thickness = 1.dp, color = tokens.hairline.copy(alpha = 0.45f))
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(match.title, style = MaterialTheme.typography.bodyMedium, color = tokens.textPrimary)
                            Text("Estado: ${match.status}", style = MaterialTheme.typography.labelSmall, color = tokens.textMuted)
                        }
                        HudStatusPill(label = "Score ${match.score}", dotColor = tokens.accent)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}
