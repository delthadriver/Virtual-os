package com.example.ui.modules

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Cancel
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.components.HudActionButton
import com.example.ui.components.HudPanelCard
import com.example.ui.components.HudSectionHeader
import com.example.ui.components.HudStatusPill
import com.example.ui.components.TelemetryMetricTile
import com.example.ui.model.BankayFusionState
import com.example.ui.model.MarketProductDetailSnapshot
import com.example.ui.theme.BankayTheme
import java.util.Locale

@Composable
fun SparklineCanvas(
    points: List<Float>,
    lineColor: Color,
    modifier: Modifier = Modifier
) {
    val tokens = BankayTheme.tokens
    if (points.size < 2) {
        Text(
            text = "Sin puntos históricos suficientes para graficar.",
            style = MaterialTheme.typography.bodySmall,
            color = tokens.textMuted
        )
        return
    }
    Canvas(modifier = modifier.fillMaxWidth().height(92.dp)) {
        val minV = points.minOrNull() ?: 0f
        val maxV = points.maxOrNull() ?: 1f
        val range = (maxV - minV).takeIf { it > 0f } ?: 1f
        val stepX = size.width / (points.size - 1).coerceAtLeast(1)

        // Subtle baseline guides
        drawLine(
            color = tokens.hairline,
            start = Offset(0f, size.height * 0.25f),
            end = Offset(size.width, size.height * 0.25f),
            strokeWidth = 1f
        )
        drawLine(
            color = tokens.hairline,
            start = Offset(0f, size.height * 0.75f),
            end = Offset(size.width, size.height * 0.75f),
            strokeWidth = 1f
        )

        val path = Path()
        points.forEachIndexed { idx, value ->
            val x = idx * stepX
            val normalized = (value - minV) / range
            val y = size.height - (normalized * (size.height - 12f) + 6f)
            if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(
            path = path,
            color = lineColor,
            style = Stroke(width = 3.5f, cap = StrokeCap.Round)
        )
    }
}

@Composable
fun ProductDetailOrderBookCard(
    detail: MarketProductDetailSnapshot,
    onClose: () -> Unit,
    onOpenOrderDialog: (Int, Double) -> Unit
) {
    val tokens = BankayTheme.tokens
    val trendColor = if (detail.deltaPct >= 0.0) tokens.statusActive else tokens.statusOffline

    HudPanelCard(accentBorder = true) {
        HudSectionHeader(
            code = "BOOK #${detail.productId}",
            title = detail.name,
            trailing = {
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.testTag("mi_close_detail_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "Cerrar detalle",
                        tint = tokens.textSecondary
                    )
                }
            }
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TelemetryMetricTile(
                label = "PRECIO",
                value = if (detail.price > 0.0) String.format(Locale.US, "%.2f", detail.price) else "—",
                modifier = Modifier.weight(1f)
            )
            TelemetryMetricTile(
                label = "DELTA",
                value = String.format(Locale.US, "%+.2f%%", detail.deltaPct),
                valueColor = trendColor,
                modifier = Modifier.weight(1f)
            )
            TelemetryMetricTile(
                label = "SEÑAL",
                value = detail.signalLabel.uppercase(Locale.ROOT),
                valueColor = trendColor,
                modifier = Modifier.weight(1f)
            )
        }
        if (detail.sparkline.isNotEmpty()) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Histórico (${detail.sparkline.size} muestras reales)",
                style = MaterialTheme.typography.labelSmall,
                color = tokens.textSecondary
            )
            SparklineCanvas(points = detail.sparkline, lineColor = trendColor)
        }
        HorizontalDivider(thickness = 1.dp, color = tokens.hairline)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("COMPRAS (BIDS)", style = MaterialTheme.typography.labelSmall, color = tokens.statusActive)
                if (detail.bids.isEmpty()) {
                    Text("Sin posturas", style = MaterialTheme.typography.bodySmall, color = tokens.textMuted)
                } else {
                    detail.bids.take(6).forEach { lvl ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(String.format(Locale.US, "%.2f", lvl.price), style = MaterialTheme.typography.bodySmall, color = tokens.statusActive)
                            Text("x${String.format(Locale.US, "%.1f", lvl.quantity)}", style = MaterialTheme.typography.bodySmall, color = tokens.textSecondary)
                        }
                    }
                }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("VENTAS (ASKS)", style = MaterialTheme.typography.labelSmall, color = tokens.statusOffline)
                if (detail.asks.isEmpty()) {
                    Text("Sin posturas", style = MaterialTheme.typography.bodySmall, color = tokens.textMuted)
                } else {
                    detail.asks.take(6).forEach { lvl ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(String.format(Locale.US, "%.2f", lvl.price), style = MaterialTheme.typography.bodySmall, color = tokens.statusOffline)
                            Text("x${String.format(Locale.US, "%.1f", lvl.quantity)}", style = MaterialTheme.typography.bodySmall, color = tokens.textSecondary)
                        }
                    }
                }
            }
        }
        HudActionButton(
            label = "Colocar orden para #${detail.productId}",
            icon = Icons.Outlined.Add,
            onClick = { onOpenOrderDialog(detail.productId, detail.price) },
            modifier = Modifier.fillMaxWidth().testTag("mi_detail_place_order")
        )
    }
}

@Composable
fun ExchangeSubmoduleContent(
    fusion: BankayFusionState,
    hasUrl: Boolean,
    hasCredentials: Boolean,
    onRefreshExchange: (String) -> Unit,
    onInspectProduct: (Int) -> Unit,
    onOpenOrderDialog: (Int, Double) -> Unit,
    onExtendOrder: (Int) -> Unit,
    onCancelOrder: (Int) -> Unit,
    onPrepareQuote: (Int) -> Unit,
    onConfirmTrade: (Int) -> Unit
) {
    val tokens = BankayTheme.tokens
    var signalDir by remember { mutableStateOf("all") }
    var lookupIdText by remember { mutableStateOf("") }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        HudPanelCard {
            HudSectionHeader(
                code = "EXCHANGE",
                title = "Señales, libro y órdenes",
                trailing = {
                    HudStatusPill(
                        label = if (hasCredentials) "SESIÓN OK" else "SOLO LECTURA",
                        dotColor = if (hasCredentials) tokens.statusActive else tokens.statusWarning
                    )
                }
            )
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf("all" to "Todas", "up" to "Al alza", "down" to "A la baja").forEach { (key, label) ->
                    FilterChip(
                        selected = signalDir == key,
                        onClick = {
                            signalDir = key
                            if (hasUrl) onRefreshExchange(key)
                        },
                        label = { Text(label, style = MaterialTheme.typography.labelMedium) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = tokens.accent.copy(alpha = 0.2f),
                            selectedLabelColor = tokens.accentSoft
                        )
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = lookupIdText,
                    onValueChange = { lookupIdText = it.filter(Char::isDigit) },
                    singleLine = true,
                    placeholder = { Text("ID producto", style = MaterialTheme.typography.bodySmall) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f).testTag("exchange_lookup_id_input"),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = tokens.accent,
                        unfocusedBorderColor = tokens.hairline,
                        focusedTextColor = tokens.textPrimary,
                        unfocusedTextColor = tokens.textPrimary
                    )
                )
                HudActionButton(
                    label = "Libro",
                    icon = Icons.Outlined.Search,
                    enabled = hasUrl && lookupIdText.isNotBlank(),
                    onClick = { lookupIdText.toIntOrNull()?.let(onInspectProduct) },
                    modifier = Modifier.testTag("exchange_lookup_book_button")
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                HudActionButton(
                    label = "Sincronizar Exchange",
                    icon = Icons.Outlined.Refresh,
                    enabled = hasUrl && !fusion.isLoadingMarket,
                    onClick = { onRefreshExchange(signalDir) },
                    modifier = Modifier.weight(1f).testTag("exchange_sync_button")
                )
                HudActionButton(
                    label = "Nueva orden",
                    icon = Icons.Outlined.Add,
                    enabled = hasUrl && hasCredentials,
                    onClick = { onOpenOrderDialog(lookupIdText.toIntOrNull() ?: 0, 0.0) },
                    modifier = Modifier.weight(1f).testTag("exchange_new_order_button")
                )
            }
        }

        // Signals
        HudPanelCard {
            HudSectionHeader(code = "SIGNALS", title = "Señales activas (${fusion.marketSignals.size})")
            if (fusion.marketSignals.isEmpty()) {
                Text(
                    text = "Pulsa «Sincronizar Exchange» para leer /wp-json/bankay/v1/market/signals.",
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.textMuted
                )
            } else {
                fusion.marketSignals.take(15).forEach { sig ->
                    val up = sig.direction.equals("up", true) || sig.deltaPct >= 0.0
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = sig.productId > 0) { onInspectProduct(sig.productId) },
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
                                Text(sig.name, style = MaterialTheme.typography.titleSmall, color = tokens.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("ID #${sig.productId} · Score ${sig.score}", style = MaterialTheme.typography.labelSmall, color = tokens.textMuted)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(String.format(Locale.US, "%.2f", sig.price), style = MaterialTheme.typography.bodySmall, color = tokens.textPrimary)
                                Text(
                                    text = "${sig.direction.uppercase(Locale.ROOT)} ${String.format(Locale.US, "%+.1f%%", sig.deltaPct)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (up) tokens.statusActive else tokens.statusOffline
                                )
                            }
                        }
                    }
                }
            }
        }

        // Orders
        HudPanelCard {
            HudSectionHeader(code = "ORDERS", title = "Mis órdenes (${fusion.marketOrders.size})")
            if (!hasCredentials) {
                Text("Inicia sesión en Ajustes para ver, crear, extender o cancelar órdenes.", style = MaterialTheme.typography.bodySmall, color = tokens.statusWarning)
            } else if (fusion.marketOrders.isEmpty()) {
                Text("Sin órdenes abiertas en /wp-json/bankay/v1/market/orders.", style = MaterialTheme.typography.bodySmall, color = tokens.textMuted)
            } else {
                fusion.marketOrders.forEach { order ->
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(
                                text = "#${order.id} · ${order.side.uppercase(Locale.ROOT)} ${order.productName}",
                                style = MaterialTheme.typography.titleSmall,
                                color = if (order.side.equals("buy", true)) tokens.statusActive else tokens.statusOffline,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(order.status.uppercase(Locale.ROOT), style = MaterialTheme.typography.labelSmall, color = tokens.accentSoft)
                        }
                        Text(
                            text = "Precio: ${String.format(Locale.US, "%.2f", order.price)} · Cant: ${String.format(Locale.US, "%.2f", order.quantity)} · Exp: ${order.expiresAt}",
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.textSecondary
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            HudActionButton(
                                label = "Extender",
                                icon = Icons.Outlined.Schedule,
                                onClick = { onExtendOrder(order.id) },
                                modifier = Modifier.weight(1f)
                            )
                            HudActionButton(
                                label = "Cancelar",
                                icon = Icons.Outlined.Cancel,
                                onClick = { onCancelOrder(order.id) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        HorizontalDivider(thickness = 1.dp, color = tokens.hairline)
                    }
                }
            }
        }

        // Quotes
        HudPanelCard {
            HudSectionHeader(code = "QUOTES", title = "Cotizaciones (${fusion.marketQuotes.size})")
            if (!hasCredentials) {
                Text("Requiere sesión autenticada para consultar /wp-json/bankay/v1/market/quotes.", style = MaterialTheme.typography.bodySmall, color = tokens.textMuted)
            } else if (fusion.marketQuotes.isEmpty()) {
                Text("Sin cotizaciones registradas.", style = MaterialTheme.typography.bodySmall, color = tokens.textMuted)
            } else {
                fusion.marketQuotes.forEach { q ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(q.title, style = MaterialTheme.typography.bodyMedium, color = tokens.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("#${q.id} · ${String.format(Locale.US, "%.2f", q.price)} x${q.quantity} · ${q.status}", style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary)
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        HudActionButton(
                            label = "Preparar",
                            icon = Icons.Outlined.CheckCircle,
                            onClick = { onPrepareQuote(q.id) }
                        )
                    }
                }
            }
        }

        // Trades
        HudPanelCard {
            HudSectionHeader(code = "TRADES", title = "Operaciones (${fusion.marketTrades.size})")
            if (fusion.marketTrades.isEmpty()) {
                Text("Sin trades recientes en /wp-json/bankay/v1/market/trades.", style = MaterialTheme.typography.bodySmall, color = tokens.textMuted)
            } else {
                fusion.marketTrades.take(15).forEach { tr ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(tr.productName, style = MaterialTheme.typography.bodyMedium, color = tokens.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("#${tr.id} · ${String.format(Locale.US, "%.2f", tr.price)} x${tr.quantity} · ${tr.status} · ${tr.executedAt}", style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary)
                        }
                        if (hasCredentials && !tr.status.equals("confirmed", true) && !tr.status.equals("completed", true)) {
                            Spacer(modifier = Modifier.width(8.dp))
                            HudActionButton(
                                label = "Confirmar",
                                icon = Icons.Outlined.CheckCircle,
                                onClick = { onConfirmTrade(tr.id) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PlaceOrderDialog(
    initialProductId: Int,
    initialPrice: Double,
    onDismiss: () -> Unit,
    onSubmit: (productId: Int, side: String, price: Double, quantity: Double) -> Unit
) {
    val tokens = BankayTheme.tokens
    var productId by remember { mutableStateOf(if (initialProductId > 0) initialProductId.toString() else "") }
    var side by remember { mutableStateOf("buy") }
    var price by remember { mutableStateOf(if (initialPrice > 0.0) initialPrice.toString() else "") }
    var quantity by remember { mutableStateOf("1") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = tokens.glassPanel,
        title = { Text("Nueva orden Exchange", color = tokens.textPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("POST /wp-json/bankay/v1/market/orders", style = MaterialTheme.typography.labelSmall, color = tokens.accent)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = side == "buy",
                        onClick = { side = "buy" },
                        label = { Text("COMPRA (buy)") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = tokens.statusActive.copy(alpha = 0.25f),
                            selectedLabelColor = tokens.statusActive
                        )
                    )
                    FilterChip(
                        selected = side == "sell",
                        onClick = { side = "sell" },
                        label = { Text("VENTA (sell)") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = tokens.statusOffline.copy(alpha = 0.25f),
                            selectedLabelColor = tokens.statusOffline
                        )
                    )
                }
                OutlinedTextField(
                    value = productId,
                    onValueChange = { productId = it.filter(Char::isDigit) },
                    label = { Text("ID de producto") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = price,
                    onValueChange = { price = it },
                    label = { Text("Precio unitario") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = quantity,
                    onValueChange = { quantity = it },
                    label = { Text("Cantidad") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val pid = productId.toIntOrNull() ?: return@TextButton
                    val p = price.toDoubleOrNull() ?: return@TextButton
                    val q = quantity.toDoubleOrNull() ?: return@TextButton
                    if (pid > 0 && p > 0.0 && q > 0.0) {
                        onSubmit(pid, side, p, q)
                        onDismiss()
                    }
                },
                modifier = Modifier.testTag("order_dialog_submit")
            ) {
                Text("Enviar orden", color = tokens.accent)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar", color = tokens.textSecondary)
            }
        }
    )
}
