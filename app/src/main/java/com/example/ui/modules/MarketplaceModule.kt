package com.example.ui.modules

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.outlined.AccountTree
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.CurrencyExchange
import androidx.compose.material.icons.outlined.Handshake
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.ShowChart
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.components.HudActionButton
import com.example.ui.components.HudPanelCard
import com.example.ui.components.HudSectionHeader
import com.example.ui.components.HudStatusPill
import com.example.ui.components.TelemetryMetricTile
import com.example.ui.model.BankayAppId
import com.example.ui.model.BankayOsUiState
import com.example.ui.model.ServiceCapabilitySnapshot
import com.example.ui.theme.BankayTheme
import java.util.Locale

private enum class MiTab(val label: String) {
    LIVE("En vivo"),
    METRICS("Métricas"),
    FX("FX"),
    EXCHANGE("Exchange"),
    MATCH_ME("Match Me"),
    LIGA("Live/Liga"),
    ABILITIES("Habilidades")
}

@Composable
fun MarketplaceModule(
    state: BankayOsUiState,
    onFetchMarket: (Boolean) -> Unit,
    onFetchMetrics: () -> Unit,
    onInspectProduct: (Int) -> Unit,
    onClearProductDetail: () -> Unit,
    onFetchFx: (String) -> Unit,
    onFetchExchange: (String) -> Unit,
    onPlaceOrder: (Int, String, Double, Double) -> Unit,
    onExtendOrder: (Int) -> Unit,
    onCancelOrder: (Int) -> Unit,
    onPrepareQuote: (Int) -> Unit,
    onConfirmTrade: (Int) -> Unit,
    onFetchMatches: () -> Unit,
    onAcceptMatch: (Int) -> Unit,
    onCompleteMatch: (Int) -> Unit,
    onFetchPortfolio: (Int) -> Unit,
    onFetchLiveStatus: () -> Unit,
    onFetchServiceTree: () -> Unit,
    onRunCapability: (String, Map<String, String>, Boolean) -> Unit,
    onOpenApp: (BankayAppId) -> Unit
) {
    val tokens = BankayTheme.tokens
    val fusion = state.fusion
    val hasUrl = state.settings.backendBaseUrl.isNotBlank()
    val hasCreds = state.hasSessionCredentials
    val terminal = fusion.marketTerminal
    val countdown = fusion.marketCountdown

    var activeTab by remember { mutableStateOf(MiTab.LIVE) }
    var orderDialogTarget by remember { mutableStateOf<Pair<Int, Double>?>(null) }
    var pendingCapConfirm by remember { mutableStateOf<ServiceCapabilitySnapshot?>(null) }
    var fxCurrency by remember { mutableStateOf("USD") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header Card
        HudPanelCard(accentBorder = true) {
            HudSectionHeader(
                code = "MKT-05 · MI",
                title = "Marketplace Intelligence",
                trailing = {
                    HudStatusPill(
                        label = when {
                            terminal != null -> terminal.phase.uppercase(Locale.ROOT)
                            hasUrl -> "LISTO"
                            else -> "SIN URL"
                        },
                        dotColor = if (terminal != null) tokens.statusActive else tokens.statusWarning
                    )
                }
            )
            // Unified Submodule Tabs (matching Bankay_Web_MI_Twin & Telegram bankay_mi)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                MiTab.entries.forEach { tab ->
                    FilterChip(
                        selected = activeTab == tab,
                        onClick = {
                            activeTab = tab
                            if (hasUrl) {
                                when (tab) {
                                    MiTab.LIVE -> if (terminal == null) onFetchMarket(false)
                                    MiTab.METRICS -> if (fusion.marketMetricsProducts.isEmpty()) onFetchMetrics()
                                    MiTab.FX -> if (fusion.fxRates.isEmpty()) onFetchFx(fxCurrency)
                                    MiTab.EXCHANGE -> if (fusion.marketSignals.isEmpty()) onFetchExchange("all")
                                    MiTab.MATCH_ME -> if (!fusion.marketMatchesLoaded && hasCreds) onFetchMatches()
                                    MiTab.LIGA -> if (fusion.marketLiveStatus == null) onFetchLiveStatus()
                                    MiTab.ABILITIES -> if (fusion.serviceTree == null && hasCreds) onFetchServiceTree()
                                }
                            }
                        },
                        label = { Text(tab.label, style = MaterialTheme.typography.labelMedium) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = tokens.accent.copy(alpha = 0.22f),
                            selectedLabelColor = tokens.accentSoft
                        ),
                        modifier = Modifier.testTag("mi_tab_${tab.name.lowercase()}")
                    )
                }
            }

            if (fusion.isLoadingMarket || fusion.isRunningCapability) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = tokens.accent)
                    Text("Sincronizando con servidor BANKAY...", style = MaterialTheme.typography.labelSmall, color = tokens.accentSoft)
                }
            }
            fusion.marketFeedback?.let { msg ->
                Text(msg, style = MaterialTheme.typography.labelSmall, color = tokens.statusActive)
            }
            fusion.marketError?.let { err ->
                Text(err, style = MaterialTheme.typography.labelSmall, color = tokens.statusWarning)
            }
        }

        if (!hasUrl) {
            HudPanelCard {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Outlined.CloudOff, contentDescription = null, tint = tokens.statusWarning, modifier = Modifier.size(30.dp))
                    Text(
                        text = "Configura la URL de tu servidor WordPress BANKAY en Ajustes para consultar datos reales de Marketplace Intelligence.",
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.textSecondary,
                        textAlign = TextAlign.Center
                    )
                    HudActionButton(label = "Ir a Ajustes", icon = Icons.Outlined.Settings, onClick = { onOpenApp(BankayAppId.SETTINGS) })
                }
            }
        }

        // Inline Product Detail + Sparkline + Orderbook whenever a product is selected
        fusion.selectedProductDetail?.let { detail ->
            ProductDetailOrderBookCard(
                detail = detail,
                onClose = onClearProductDetail,
                onOpenOrderDialog = { pid, price -> orderDialogTarget = pid to price }
            )
        }

        when (activeTab) {
            MiTab.LIVE -> {
                HudPanelCard {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        HudActionButton(
                            label = "Cargar En vivo",
                            icon = Icons.Outlined.Sync,
                            enabled = hasUrl && !fusion.isLoadingMarket,
                            onClick = { onFetchMarket(false) },
                            modifier = Modifier.weight(1f).testTag("market_load_button")
                        )
                        HudActionButton(
                            label = "Refrescar FX",
                            icon = Icons.Outlined.Refresh,
                            enabled = hasUrl && !fusion.isLoadingMarket,
                            onClick = { onFetchMarket(true) },
                            modifier = Modifier.weight(1f).testTag("market_refresh_button")
                        )
                    }
                    if (terminal != null) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TelemetryMetricTile(label = "ALZA", value = terminal.breadth.up.toString(), valueColor = tokens.statusActive, modifier = Modifier.weight(1f))
                            TelemetryMetricTile(label = "BAJA", value = terminal.breadth.down.toString(), valueColor = tokens.statusOffline, modifier = Modifier.weight(1f))
                            TelemetryMetricTile(label = "TOTAL", value = terminal.breadth.total.toString(), modifier = Modifier.weight(1f))
                        }
                    }
                    if (countdown != null) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TelemetryMetricTile(label = "ÓRDENES ABIERTAS", value = countdown.openOrders.toString(), modifier = Modifier.weight(1f))
                            TelemetryMetricTile(label = "EN ESPERA", value = countdown.waitingOrders.toString(), modifier = Modifier.weight(1f))
                            TelemetryMetricTile(label = "VENTANAS", value = countdown.activeWindows.toString(), modifier = Modifier.weight(1f))
                        }
                    }
                }

                // Sectors
                if (terminal != null && terminal.sectors.isNotEmpty()) {
                    HudPanelCard {
                        HudSectionHeader(code = "SECTORES", title = "Sectores (${terminal.sectors.size})")
                        terminal.sectors.forEach { s ->
                            Row(modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(s.category.ifBlank { "General" }, style = MaterialTheme.typography.bodySmall, color = tokens.textPrimary, modifier = Modifier.weight(1f))
                                Text("▲${s.up} ▼${s.down} · n=${s.count}", style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary)
                            }
                        }
                    }
                }

                // Movers (tap any mover to load Sparkline + Orderbook!)
                HudPanelCard {
                    HudSectionHeader(code = "MOVERS", title = "Movimientos (toca para gráfico/libro)")
                    val movers = terminal?.movers.orEmpty()
                    if (movers.isEmpty()) {
                        Text("Sin movers cargados. Pulsa «Cargar En vivo».", style = MaterialTheme.typography.bodySmall, color = tokens.textMuted)
                    } else {
                        movers.forEach { m ->
                            val up = m.deltaPct >= 0.0
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { if (m.id > 0) onInspectProduct(m.id.toInt()) }
                                    .testTag("market_mover_${m.id}"),
                                shape = RoundedCornerShape(8.dp),
                                color = tokens.glassElevated.copy(alpha = 0.5f),
                                border = BorderStroke(1.dp, tokens.hairline)
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp).fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(m.name, style = MaterialTheme.typography.titleSmall, color = tokens.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text("#${m.id} · ${m.category.ifBlank { "—" }}", style = MaterialTheme.typography.labelSmall, color = tokens.textMuted)
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(String.format(Locale.US, "%.2f", m.price), style = MaterialTheme.typography.bodySmall, color = tokens.textPrimary)
                                        Text(String.format(Locale.US, "%+.2f%%", m.deltaPct), style = MaterialTheme.typography.labelSmall, color = if (up) tokens.statusActive else tokens.statusOffline)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            MiTab.METRICS -> {
                HudPanelCard {
                    HudSectionHeader(code = "METRICS", title = "Métricas por producto (/market/terminal/metrics)")
                    HudActionButton(
                        label = "Actualizar métricas",
                        icon = Icons.Outlined.ShowChart,
                        enabled = hasUrl && !fusion.isLoadingMarket,
                        onClick = onFetchMetrics,
                        modifier = Modifier.fillMaxWidth().testTag("mi_metrics_refresh")
                    )
                    if (fusion.marketMetricsProducts.isEmpty()) {
                        Text("Pulsa «Actualizar métricas» para listar los activos del mercado.", style = MaterialTheme.typography.bodySmall, color = tokens.textMuted)
                    } else {
                        fusion.marketMetricsProducts.take(40).forEach { prod ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { if (prod.id > 0) onInspectProduct(prod.id.toInt()) }
                                    .padding(vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(prod.name, style = MaterialTheme.typography.bodyMedium, color = tokens.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("#${prod.id} · ${prod.category}", style = MaterialTheme.typography.labelSmall, color = tokens.textMuted)
                                }
                                Text(
                                    text = "${String.format(Locale.US, "%.2f", prod.price)} (${String.format(Locale.US, "%+.1f%%", prod.deltaPct)})",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (prod.deltaPct >= 0.0) tokens.statusActive else tokens.statusOffline
                                )
                            }
                            HorizontalDivider(thickness = 1.dp, color = tokens.hairline)
                        }
                    }
                }
            }

            MiTab.FX -> {
                HudPanelCard {
                    HudSectionHeader(code = "FX-MI", title = "FX Market Intelligence & Valuación")
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("USD", "EUR", "MLC", "CUP").forEach { cur ->
                            FilterChip(
                                selected = fxCurrency == cur,
                                onClick = {
                                    fxCurrency = cur
                                    if (hasUrl) onFetchFx(cur)
                                },
                                label = { Text(cur, style = MaterialTheme.typography.labelMedium) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = tokens.accent.copy(alpha = 0.22f),
                                    selectedLabelColor = tokens.accentSoft
                                )
                            )
                        }
                    }
                    HudActionButton(
                        label = "Consultar FX e histórico ($fxCurrency)",
                        icon = Icons.Outlined.CurrencyExchange,
                        enabled = hasUrl && !fusion.isLoadingMarket,
                        onClick = { onFetchFx(fxCurrency) },
                        modifier = Modifier.fillMaxWidth().testTag("mi_fx_refresh")
                    )
                    if (fusion.fxHistoryPoints.size >= 2) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text("Histórico $fxCurrency (${fusion.fxHistoryPoints.size} puntos)", style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary)
                        SparklineCanvas(points = fusion.fxHistoryPoints.map { it.second }, lineColor = tokens.accent)
                    }
                    if (fusion.fxRates.isEmpty()) {
                        Text("Sin tasas cargadas aún de /wp-json/bankay/v1/fx/market.", style = MaterialTheme.typography.bodySmall, color = tokens.textMuted)
                    } else {
                        fusion.fxRates.forEach { r ->
                            Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${r.currency} · ${r.label}", style = MaterialTheme.typography.bodyMedium, color = tokens.textPrimary)
                                    Text("${r.source} · ${r.updatedAt}", style = MaterialTheme.typography.labelSmall, color = tokens.textMuted)
                                }
                                Text(r.rate, style = MaterialTheme.typography.titleSmall, color = tokens.accentSoft)
                            }
                            HorizontalDivider(thickness = 1.dp, color = tokens.hairline)
                        }
                    }
                }
                if (fusion.fxValuationPairs.isNotEmpty()) {
                    HudPanelCard {
                        HudSectionHeader(code = "VALUACIÓN", title = "Valuación FX (/fx/valuation)")
                        fusion.fxValuationPairs.forEach { (k, v) ->
                            Row(modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(k, style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary)
                                Text(v, style = MaterialTheme.typography.bodySmall, color = tokens.textPrimary)
                            }
                        }
                    }
                }
            }

            MiTab.EXCHANGE -> {
                ExchangeSubmoduleContent(
                    fusion = fusion,
                    hasUrl = hasUrl,
                    hasCredentials = hasCreds,
                    onRefreshExchange = onFetchExchange,
                    onInspectProduct = onInspectProduct,
                    onOpenOrderDialog = { pid, price -> orderDialogTarget = pid to price },
                    onExtendOrder = onExtendOrder,
                    onCancelOrder = onCancelOrder,
                    onPrepareQuote = onPrepareQuote,
                    onConfirmTrade = onConfirmTrade
                )
            }

            MiTab.MATCH_ME -> {
                HudPanelCard {
                    HudSectionHeader(code = "MATCH-ME", title = "Matches y Business Portfolio")
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        HudActionButton(
                            label = "Cargar Matches",
                            icon = Icons.Outlined.Handshake,
                            enabled = hasUrl && hasCreds && !fusion.isLoadingMarket,
                            onClick = onFetchMatches,
                            modifier = Modifier.weight(1f).testTag("mi_matches_load")
                        )
                        val uid = fusion.roleCapabilities?.userId ?: 0
                        HudActionButton(
                            label = "Portafolio",
                            icon = Icons.Outlined.Sync,
                            enabled = hasUrl && hasCreds && uid > 0,
                            onClick = { onFetchPortfolio(uid) },
                            modifier = Modifier.weight(1f).testTag("mi_portfolio_load")
                        )
                    }
                    if (!hasCreds) {
                        Text("Inicia sesión en Ajustes para consultar /mi/matches y /mi/portfolio.", style = MaterialTheme.typography.bodySmall, color = tokens.statusWarning)
                    } else if (fusion.miMatches.isEmpty()) {
                        Text("Sin matches devueltos por /wp-json/bankay/v1/mi/matches.", style = MaterialTheme.typography.bodySmall, color = tokens.textMuted)
                    } else {
                        fusion.miMatches.forEach { match ->
                            val mid = match.id.toIntOrNull() ?: 0
                            Column(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(match.title, style = MaterialTheme.typography.titleSmall, color = tokens.textPrimary, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("Score ${match.score}", style = MaterialTheme.typography.labelSmall, color = tokens.accentSoft)
                                }
                                Text("ID #${match.id} · Estado: ${match.status}", style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary)
                                if (mid > 0 && !match.status.equals("completed", true)) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        HudActionButton(label = "Aceptar", icon = Icons.Outlined.CheckCircle, onClick = { onAcceptMatch(mid) }, modifier = Modifier.weight(1f))
                                        HudActionButton(label = "Completar", icon = Icons.Outlined.CheckCircle, onClick = { onCompleteMatch(mid) }, modifier = Modifier.weight(1f))
                                    }
                                }
                                HorizontalDivider(thickness = 1.dp, color = tokens.hairline)
                            }
                        }
                    }
                }
                if (fusion.miPortfolioPairs.isNotEmpty()) {
                    HudPanelCard {
                        HudSectionHeader(code = "PORTFOLIO", title = "Business Portfolio")
                        fusion.miPortfolioPairs.forEach { (k, v) ->
                            Row(modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(k, style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary)
                                Text(v, style = MaterialTheme.typography.bodySmall, color = tokens.textPrimary)
                            }
                        }
                    }
                }
            }

            MiTab.LIGA -> {
                HudPanelCard {
                    HudSectionHeader(code = "LIVE / LIGA", title = "Estado unificado y feed en vivo")
                    HudActionButton(
                        label = "Consultar /market/unified-status y /live",
                        icon = Icons.Outlined.Sync,
                        enabled = hasUrl && !fusion.isLoadingMarket,
                        onClick = onFetchLiveStatus,
                        modifier = Modifier.fillMaxWidth().testTag("mi_live_status_button")
                    )
                    val ls = fusion.marketLiveStatus
                    if (ls == null) {
                        Text("Pulsa el botón para leer el estado real de competencias y mercado en vivo.", style = MaterialTheme.typography.bodySmall, color = tokens.textMuted)
                    } else {
                        HudStatusPill(label = ls.statusLabel.uppercase(Locale.ROOT), dotColor = tokens.statusActive)
                        ls.details.forEach { (k, v) ->
                            Row(modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(k, style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary)
                                Text(v, style = MaterialTheme.typography.bodySmall, color = tokens.textPrimary)
                            }
                        }
                    }
                }
            }

            MiTab.ABILITIES -> {
                val miCaps = remember(fusion.serviceTree) {
                    fusion.serviceTree?.capabilities.orEmpty().filter {
                        it.id.startsWith("market-intelligence", true) || it.domain.contains("market", true)
                    }
                }
                HudPanelCard {
                    HudSectionHeader(code = "MI-CAPS", title = "Capacidades ejecutables MI (${miCaps.size})")
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        HudActionButton(
                            label = "Cargar árbol",
                            icon = Icons.Outlined.Sync,
                            enabled = hasUrl && hasCreds && !fusion.isLoadingServiceTree,
                            onClick = onFetchServiceTree,
                            modifier = Modifier.weight(1f)
                        )
                        HudActionButton(
                            label = "Ver todo",
                            icon = Icons.Outlined.AccountTree,
                            onClick = { onOpenApp(BankayAppId.SERVICE_TREE) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    fusion.serviceRunResult?.let { res ->
                        Text(res, style = MaterialTheme.typography.bodySmall, color = tokens.statusActive)
                    }
                    if (!hasCreds) {
                        Text("Requiere sesión autenticada para ejecutar capacidades market-intelligence.* vía /jarvis-fe/run.", style = MaterialTheme.typography.bodySmall, color = tokens.statusWarning)
                    } else if (miCaps.isEmpty()) {
                        Text("Carga el árbol de servicios para descubrir las capacidades MI activas en tu servidor.", style = MaterialTheme.typography.bodySmall, color = tokens.textMuted)
                    } else {
                        miCaps.forEach { cap ->
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(cap.label, style = MaterialTheme.typography.bodyMedium, color = tokens.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("${cap.id} · ${cap.status} · riesgo=${cap.risk}", style = MaterialTheme.typography.labelSmall, color = tokens.textMuted)
                                }
                                if (cap.executable && cap.authorized) {
                                    HudActionButton(
                                        label = "Ejecutar",
                                        icon = Icons.Outlined.PlayArrow,
                                        onClick = {
                                            if (cap.risk.equals("low", true) || cap.risk.equals("read", true)) {
                                                onRunCapability(cap.id, emptyMap(), true)
                                            } else {
                                                pendingCapConfirm = cap
                                            }
                                        }
                                    )
                                }
                            }
                            HorizontalDivider(thickness = 1.dp, color = tokens.hairline)
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(72.dp))
    }

    orderDialogTarget?.let { (pid, price) ->
        PlaceOrderDialog(
            initialProductId = pid,
            initialPrice = price,
            onDismiss = { orderDialogTarget = null },
            onSubmit = onPlaceOrder
        )
    }

    pendingCapConfirm?.let { cap ->
        AlertDialog(
            onDismissRequest = { pendingCapConfirm = null },
            containerColor = tokens.glassPanel,
            title = { Text("Confirmar ejecución", color = tokens.textPrimary) },
            text = {
                Text(
                    "Capacidad: ${cap.id}\nRiesgo declarado: ${cap.risk}\nSe ejecutará gobernada por JARVIS5 (/jarvis-fe/run).",
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.textSecondary
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onRunCapability(cap.id, emptyMap(), true)
                    pendingCapConfirm = null
                }) {
                    Text("Ejecutar", color = tokens.accent)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingCapConfirm = null }) {
                    Text("Cancelar", color = tokens.textSecondary)
                }
            }
        )
    }
}
