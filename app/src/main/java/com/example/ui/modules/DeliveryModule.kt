package com.example.ui.modules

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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Cancel
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.GpsFixed
import androidx.compose.material.icons.outlined.GpsOff
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ui.components.HudActionButton
import com.example.ui.components.HudPanelCard
import com.example.ui.components.HudSectionHeader
import com.example.ui.components.HudStatusPill
import com.example.ui.components.TelemetryMetricTile
import com.example.ui.model.BankayAppId
import com.example.ui.model.BankayOsUiState
import com.example.ui.theme.BankayTheme

/**
 * Módulo nativo Delivery Unified reconstruido 100% sobre endpoints reales verificados:
 *  - GET  /wp-json/bankay/v1/delivery/profile
 *  - GET  /wp-json/bankay-delivery/v1/fee-context?order_id&fee_token
 *  - POST /wp-json/bankay-delivery/v1/fee-offer   { order_id, fee_token, party, amount, cancel }
 *  - POST /wp-json/bankay-delivery/v1/fee-decide  { order_id, fee_token, decision }
 *  - POST /wp-json/bankay-delivery/v1/fee-release { order_id, fee_token }
 *  - POST /wp-json/app-for-delivery-drivers/v1/set_driver_location  { driver_email, latitude, longitude, speed }
 *  - POST /wp-json/app-for-delivery-drivers/v1/set_track_me_status  { driver_email, track_me_status }
 */
@Composable
fun DeliveryModule(
    state: BankayOsUiState,
    onFetchDeliveryData: () -> Unit,
    onFetchFeeContext: (Int, String) -> Unit,
    onSubmitFeeOffer: (Int, String, String, Double?, Boolean) -> Unit,
    onDecideFee: (Int, String, String) -> Unit,
    onReleaseFee: (Int, String) -> Unit,
    onSetDriverLocation: (String, Double, Double, Double) -> Unit,
    onSetTrackMeStatus: (String, Boolean) -> Unit,
    onOpenApp: (BankayAppId) -> Unit
) {
    val tokens = BankayTheme.tokens
    val eco = state.ecosystem
    val canSync = state.settings.backendBaseUrl.isNotBlank() && state.hasSessionCredentials
    var selectedTab by remember { mutableIntStateOf(0) }

    // Fee negotiation state
    var orderIdText by remember { mutableStateOf("") }
    var feeTokenText by remember { mutableStateOf("") }
    var partySelected by remember { mutableStateOf("driver") }
    var feeAmountText by remember { mutableStateOf("") }

    // Driver GPS tracking state
    var driverEmailText by remember { mutableStateOf("") }
    var latText by remember { mutableStateOf("") }
    var lngText by remember { mutableStateOf("") }
    var speedText by remember { mutableStateOf("0") }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = tokens.accent,
        unfocusedBorderColor = tokens.hairline,
        focusedTextColor = tokens.textPrimary,
        unfocusedTextColor = tokens.textPrimary
    )

    val parsedOrderId = orderIdText.toIntOrNull() ?: 0
    val hasFeeKeys = parsedOrderId > 0 && feeTokenText.isNotBlank()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        HudPanelCard(accentBorder = true) {
            HudSectionHeader(
                code = "DLV-12 · DELIVERY UNIFIED",
                title = "Perfil, Negociación de Tarifas y Tracking GPS",
                trailing = {
                    HudStatusPill(
                        label = when {
                            eco.isLoadingDelivery -> "CARGANDO"
                            canSync -> "LISTO"
                            else -> "SIN SESIÓN"
                        },
                        dotColor = if (canSync) tokens.statusActive else tokens.statusWarning
                    )
                }
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                HudActionButton(
                    label = "Cargar perfil",
                    icon = Icons.Outlined.Refresh,
                    enabled = canSync && !eco.isLoadingDelivery,
                    onClick = onFetchDeliveryData,
                    modifier = Modifier.weight(1f).testTag("delivery_sync_button")
                )
                HudActionButton(
                    label = "Ajustes",
                    icon = Icons.Outlined.Settings,
                    onClick = { onOpenApp(BankayAppId.SETTINGS) }
                )
            }
            if (eco.isLoadingDelivery) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp,
                    color = tokens.accent
                )
            }
            eco.deliveryError?.let {
                Text(it, style = MaterialTheme.typography.labelSmall, color = tokens.statusWarning)
            }
            eco.deliveryFeedback?.let {
                Text(it, style = MaterialTheme.typography.labelSmall, color = tokens.accentSoft)
            }
            eco.deliveryTrackingFeedback?.let {
                Text(it, style = MaterialTheme.typography.labelSmall, color = tokens.statusActive)
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TelemetryMetricTile(label = "PERFIL", value = eco.deliveryProfilePairs.size.toString(), modifier = Modifier.weight(1f))
                TelemetryMetricTile(label = "TARIFA CTX", value = eco.deliveryFeeContextPairs.size.toString(), modifier = Modifier.weight(1f))
            }
        }

        // Tabs
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val tabs = listOf(
                Triple(0, "Perfil y roles", "delivery_tab_profile"),
                Triple(1, "Tarifas (Token)", "delivery_tab_fees"),
                Triple(2, "Tracking GPS", "delivery_tab_gps")
            )
            tabs.forEach { (idx, label, tag) ->
                FilterChip(
                    selected = selectedTab == idx,
                    onClick = { selectedTab = idx },
                    label = { Text(label, style = MaterialTheme.typography.labelMedium) },
                    modifier = Modifier.testTag(tag),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = tokens.accent.copy(alpha = 0.22f),
                        selectedLabelColor = tokens.accentSoft
                    )
                )
            }
        }

        when (selectedTab) {
            0 -> {
                HudPanelCard {
                    HudSectionHeader(code = "PERFIL", title = "GET /bankay/v1/delivery/profile")
                    if (eco.deliveryProfilePairs.isEmpty()) {
                        Text(
                            text = if (canSync) "Pulsa «Cargar perfil» para leer tus capacidades de reparto reales."
                            else "Configura la conexión y sesión en Ajustes para operar Delivery.",
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.textMuted
                        )
                    } else {
                        eco.deliveryProfilePairs.forEach { (k, v) ->
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(k, style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary)
                                Text(v, style = MaterialTheme.typography.bodySmall, color = tokens.textPrimary)
                            }
                        }
                    }
                    Text(
                        text = "Nota de arquitectura: el listado y despacho directo de viajes opera vía botones de Telegram (grupo bankay_delivery). Puedes ejecutarlos como agentes internos de OwnAILoader a través del AI Operator Bridge.",
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.textMuted
                    )
                    HudActionButton(
                        label = "Despachar bankay_delivery vía Agente AI",
                        icon = Icons.Outlined.Settings,
                        onClick = { onOpenApp(BankayAppId.OWN_AI_LOADER) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("delivery_open_tg_agent_bridge")
                    )
                }
            }

            1 -> {
                HudPanelCard {
                    HudSectionHeader(code = "CONTEXTO", title = "GET /bankay-delivery/v1/fee-context")
                    OutlinedTextField(
                        value = orderIdText,
                        onValueChange = { orderIdText = it.filter(Char::isDigit) },
                        singleLine = true,
                        label = { Text("order_id") },
                        placeholder = { Text("Ej. 1042") },
                        modifier = Modifier.fillMaxWidth().testTag("delivery_order_id_input"),
                        colors = fieldColors
                    )
                    OutlinedTextField(
                        value = feeTokenText,
                        onValueChange = { feeTokenText = it },
                        singleLine = true,
                        label = { Text("fee_token") },
                        placeholder = { Text("Token de negociación del pedido") },
                        modifier = Modifier.fillMaxWidth().testTag("delivery_fee_token_input"),
                        colors = fieldColors
                    )
                    HudActionButton(
                        label = "Consultar contexto",
                        icon = Icons.Outlined.Search,
                        enabled = canSync && !eco.isLoadingDelivery && hasFeeKeys,
                        onClick = { onFetchFeeContext(parsedOrderId, feeTokenText.trim()) },
                        modifier = Modifier.fillMaxWidth().testTag("delivery_fee_context_button")
                    )
                    if (eco.deliveryFeeContextPairs.isNotEmpty()) {
                        eco.deliveryFeeContextPairs.forEach { (k, v) ->
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(k, style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary)
                                Text(v, style = MaterialTheme.typography.bodySmall, color = tokens.textPrimary)
                            }
                        }
                    }
                }

                HudPanelCard {
                    HudSectionHeader(code = "NEGOCIACIÓN", title = "POST /fee-offer · /fee-decide · /fee-release")
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("driver", "customer", "vendor").forEach { p ->
                            FilterChip(
                                selected = partySelected == p,
                                onClick = { partySelected = p },
                                label = { Text(p.uppercase(), style = MaterialTheme.typography.labelSmall) },
                                modifier = Modifier.testTag("delivery_party_$p")
                            )
                        }
                    }
                    OutlinedTextField(
                        value = feeAmountText,
                        onValueChange = { feeAmountText = it },
                        singleLine = true,
                        label = { Text("amount (CUP/USD)") },
                        placeholder = { Text("Ej. 250.00") },
                        modifier = Modifier.fillMaxWidth().testTag("delivery_fee_amount_input"),
                        colors = fieldColors
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        HudActionButton(
                            label = "Enviar oferta",
                            icon = Icons.Outlined.Payments,
                            enabled = canSync && !eco.isLoadingDelivery && hasFeeKeys && (feeAmountText.toDoubleOrNull() ?: 0.0) > 0.0,
                            onClick = {
                                onSubmitFeeOffer(parsedOrderId, feeTokenText.trim(), partySelected, feeAmountText.toDoubleOrNull(), false)
                            },
                            modifier = Modifier.weight(1f).testTag("delivery_fee_offer_button")
                        )
                        HudActionButton(
                            label = "Cancelar oferta",
                            icon = Icons.Outlined.Cancel,
                            enabled = canSync && !eco.isLoadingDelivery && hasFeeKeys,
                            onClick = {
                                onSubmitFeeOffer(parsedOrderId, feeTokenText.trim(), partySelected, null, true)
                            },
                            modifier = Modifier.weight(1f).testTag("delivery_fee_cancel_button")
                        )
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        HudActionButton(
                            label = "Aceptar",
                            icon = Icons.Outlined.CheckCircle,
                            enabled = canSync && !eco.isLoadingDelivery && hasFeeKeys,
                            onClick = { onDecideFee(parsedOrderId, feeTokenText.trim(), "accept") },
                            modifier = Modifier.weight(1f).testTag("delivery_fee_accept_button")
                        )
                        HudActionButton(
                            label = "Rechazar",
                            icon = Icons.Outlined.Cancel,
                            enabled = canSync && !eco.isLoadingDelivery && hasFeeKeys,
                            onClick = { onDecideFee(parsedOrderId, feeTokenText.trim(), "reject") },
                            modifier = Modifier.weight(1f).testTag("delivery_fee_reject_button")
                        )
                    }
                    HudActionButton(
                        label = "Liberar tarifa (fee-release)",
                        icon = Icons.Outlined.LockOpen,
                        enabled = canSync && !eco.isLoadingDelivery && hasFeeKeys,
                        onClick = { onReleaseFee(parsedOrderId, feeTokenText.trim()) },
                        modifier = Modifier.fillMaxWidth().testTag("delivery_fee_release_button")
                    )
                }
            }

            2 -> {
                HudPanelCard {
                    HudSectionHeader(code = "REPARTIDOR GPS", title = "app-for-delivery-drivers/v1")
                    OutlinedTextField(
                        value = driverEmailText,
                        onValueChange = { driverEmailText = it },
                        singleLine = true,
                        label = { Text("driver_email") },
                        placeholder = { Text("repartidor@dominio.com") },
                        modifier = Modifier.fillMaxWidth().testTag("delivery_driver_email_input"),
                        colors = fieldColors
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = latText,
                            onValueChange = { latText = it },
                            singleLine = true,
                            label = { Text("latitude") },
                            placeholder = { Text("23.1136") },
                            modifier = Modifier.weight(1f).testTag("delivery_lat_input"),
                            colors = fieldColors
                        )
                        OutlinedTextField(
                            value = lngText,
                            onValueChange = { lngText = it },
                            singleLine = true,
                            label = { Text("longitude") },
                            placeholder = { Text("-82.3666") },
                            modifier = Modifier.weight(1f).testTag("delivery_lng_input"),
                            colors = fieldColors
                        )
                    }
                    OutlinedTextField(
                        value = speedText,
                        onValueChange = { speedText = it },
                        singleLine = true,
                        label = { Text("speed (km/h)") },
                        modifier = Modifier.fillMaxWidth().testTag("delivery_speed_input"),
                        colors = fieldColors
                    )
                    HudActionButton(
                        label = "Enviar ubicación (set_driver_location)",
                        icon = Icons.Outlined.MyLocation,
                        enabled = canSync && !eco.isLoadingDelivery &&
                            driverEmailText.isNotBlank() &&
                            latText.toDoubleOrNull() != null &&
                            lngText.toDoubleOrNull() != null,
                        onClick = {
                            onSetDriverLocation(
                                driverEmailText.trim(),
                                latText.toDoubleOrNull() ?: return@HudActionButton,
                                lngText.toDoubleOrNull() ?: return@HudActionButton,
                                speedText.toDoubleOrNull() ?: 0.0
                            )
                        },
                        modifier = Modifier.fillMaxWidth().testTag("delivery_send_location_button")
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        HudActionButton(
                            label = "Activar rastreo",
                            icon = Icons.Outlined.GpsFixed,
                            enabled = canSync && !eco.isLoadingDelivery && driverEmailText.isNotBlank(),
                            onClick = { onSetTrackMeStatus(driverEmailText.trim(), true) },
                            modifier = Modifier.weight(1f).testTag("delivery_track_on_button")
                        )
                        HudActionButton(
                            label = "Pausar rastreo",
                            icon = Icons.Outlined.GpsOff,
                            enabled = canSync && !eco.isLoadingDelivery && driverEmailText.isNotBlank(),
                            onClick = { onSetTrackMeStatus(driverEmailText.trim(), false) },
                            modifier = Modifier.weight(1f).testTag("delivery_track_off_button")
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(72.dp))
    }
}
