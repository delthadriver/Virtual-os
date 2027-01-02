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
import androidx.compose.material.icons.outlined.AddLink
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.Alignment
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

@Composable
fun StorefrontModule(
    state: BankayOsUiState,
    onFetchConfig: () -> Unit,
    onFetchProducts: (String?) -> Unit,
    onFetchAccountAndVendors: () -> Unit,
    onFetchVendorRelations: (Int) -> Unit,
    onCreateRelationship: (String, Int, Int) -> Unit,
    onDeleteRelationship: (Int, Int?) -> Unit,
    onOpenApp: (BankayAppId) -> Unit
) {
    val tokens = BankayTheme.tokens
    val eco = state.ecosystem
    val hasUrl = state.settings.backendBaseUrl.isNotBlank()
    val canSync = hasUrl && state.hasSessionCredentials
    var selectedTab by remember { mutableIntStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }
    var vendorIdInput by remember { mutableStateOf("") }
    var relTypeInput by remember { mutableStateOf("driver") }
    var relatedUserInput by remember { mutableStateOf("") }
    var deleteRelIdInput by remember { mutableStateOf("") }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = tokens.accent,
        unfocusedBorderColor = tokens.hairline,
        focusedTextColor = tokens.textPrimary,
        unfocusedTextColor = tokens.textPrimary
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        HudPanelCard(accentBorder = true) {
            HudSectionHeader(
                code = "STR-11 · MINIAPP & DOKAN",
                title = "Tienda, Pedidos, Vendedores y Relaciones",
                trailing = {
                    HudStatusPill(
                        label = when {
                            eco.isLoadingStore -> "CARGANDO"
                            canSync -> "LISTO"
                            hasUrl -> "PÚBLICO"
                            else -> "SIN URL"
                        },
                        dotColor = if (canSync) tokens.statusActive else tokens.statusWarning
                    )
                }
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                HudActionButton(
                    label = "Sincronizar",
                    icon = Icons.Outlined.Refresh,
                    enabled = hasUrl && !eco.isLoadingStore,
                    onClick = {
                        onFetchConfig()
                        onFetchProducts(searchQuery.trim().takeIf { it.isNotEmpty() })
                        if (canSync) onFetchAccountAndVendors()
                    },
                    modifier = Modifier.weight(1f).testTag("store_sync_button")
                )
                HudActionButton(
                    label = "Config",
                    icon = Icons.Outlined.Tune,
                    enabled = hasUrl && !eco.isLoadingStore,
                    onClick = onFetchConfig,
                    modifier = Modifier.testTag("store_config_button")
                )
                HudActionButton(
                    label = "Ajustes",
                    icon = Icons.Outlined.Settings,
                    onClick = { onOpenApp(BankayAppId.SETTINGS) }
                )
            }
            if (eco.isLoadingStore) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp,
                    color = tokens.accent
                )
            }
            eco.storeError?.let {
                Text(it, style = MaterialTheme.typography.labelSmall, color = tokens.statusWarning)
            }
            eco.storeFeedback?.let {
                Text(it, style = MaterialTheme.typography.labelSmall, color = tokens.accentSoft)
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TelemetryMetricTile(label = "PRODUCTOS", value = eco.storeProducts.size.toString(), modifier = Modifier.weight(1f))
                TelemetryMetricTile(label = "PEDIDOS", value = eco.storeOrders.size.toString(), modifier = Modifier.weight(1f))
                TelemetryMetricTile(label = "VENDEDORES", value = eco.vendors.size.toString(), modifier = Modifier.weight(1f))
                TelemetryMetricTile(label = "RELAC.", value = eco.vendorRelations.size.toString(), modifier = Modifier.weight(1f))
            }
        }

        // Sub-navigation tabs
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val tabs = listOf(
                Triple(0, "Productos", "store_tab_products"),
                Triple(1, "Pedidos y Perfil", "store_tab_orders"),
                Triple(2, "Vendedores", "store_tab_vendors"),
                Triple(3, "Relaciones", "store_tab_relations")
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
                if (eco.storeConfigPairs.isNotEmpty()) {
                    HudPanelCard {
                        HudSectionHeader(code = "MINIAPP CONFIG", title = "GET /bankay/v1/miniapp/config")
                        eco.storeConfigPairs.forEach { (k, v) ->
                            StoreKeyValueRow(k, v)
                        }
                    }
                }
                HudPanelCard {
                    HudSectionHeader(code = "CATÁLOGO", title = "GET /bankay/v1/miniapp/products")
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            singleLine = true,
                            placeholder = { Text("Buscar producto...") },
                            modifier = Modifier.weight(1f).testTag("store_search_input"),
                            colors = fieldColors
                        )
                        HudActionButton(
                            label = "Buscar",
                            icon = Icons.Outlined.Search,
                            enabled = hasUrl && !eco.isLoadingStore,
                            onClick = { onFetchProducts(searchQuery.trim().takeIf { it.isNotEmpty() }) },
                            modifier = Modifier.testTag("store_search_button")
                        )
                    }
                    if (eco.storeProducts.isEmpty()) {
                        Text(
                            text = if (hasUrl) "Sin productos cargados aún. Pulsa «Sincronizar» o «Buscar»."
                            else "Configura la URL del servidor en Ajustes para consultar el catálogo real.",
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.textMuted
                        )
                    } else {
                        eco.storeProducts.forEach { prod ->
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(prod.name, style = MaterialTheme.typography.titleSmall, color = tokens.textPrimary)
                                    Text(
                                        text = "#${prod.id} · ${prod.category.ifBlank { "General" }} · ${prod.stockStatus}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = tokens.textSecondary
                                    )
                                }
                                HudStatusPill(
                                    label = prod.price.ifBlank { "—" },
                                    dotColor = tokens.accent
                                )
                            }
                            HorizontalDivider(thickness = 1.dp, color = tokens.hairline)
                        }
                    }
                }
            }

            1 -> {
                HudPanelCard {
                    HudSectionHeader(code = "PERFIL", title = "GET /miniapp/me · /bankay/v1/me")
                    HudActionButton(
                        label = "Cargar cuenta y pedidos",
                        icon = Icons.Outlined.ReceiptLong,
                        enabled = canSync && !eco.isLoadingStore,
                        onClick = onFetchAccountAndVendors,
                        modifier = Modifier.fillMaxWidth().testTag("store_load_orders_button")
                    )
                    eco.storeProfilePairs.forEach { (k, v) -> StoreKeyValueRow(k, v) }
                }

                HudPanelCard {
                    HudSectionHeader(code = "PEDIDOS", title = "GET /bankay/v1/miniapp/orders")
                    if (eco.storeOrders.isEmpty()) {
                        Text(
                            text = if (canSync) "No hay pedidos devueltos por el servidor."
                            else "Requiere sesión activa en Ajustes.",
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.textMuted
                        )
                    } else {
                        eco.storeOrders.forEach { ord ->
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Pedido #${ord.id}", style = MaterialTheme.typography.titleSmall, color = tokens.textPrimary)
                                    Text("${ord.date} · ${ord.status}", style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary)
                                }
                                Text(ord.total, style = MaterialTheme.typography.titleSmall, color = tokens.accentSoft)
                            }
                            HorizontalDivider(thickness = 1.dp, color = tokens.hairline)
                        }
                    }
                }
            }

            2 -> {
                HudPanelCard {
                    HudSectionHeader(code = "RED COMERCIAL", title = "GET /bankay/v1/vendors")
                    HudActionButton(
                        label = "Actualizar vendedores",
                        icon = Icons.Outlined.Groups,
                        enabled = canSync && !eco.isLoadingStore,
                        onClick = onFetchAccountAndVendors,
                        modifier = Modifier.fillMaxWidth().testTag("store_load_vendors_button")
                    )
                    if (eco.vendors.isEmpty()) {
                        Text(
                            text = if (canSync) "Sin vendedores registrados en la respuesta actual."
                            else "Requiere sesión activa en Ajustes.",
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.textMuted
                        )
                    } else {
                        eco.vendors.forEach { v ->
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(v.name, style = MaterialTheme.typography.titleSmall, color = tokens.textPrimary)
                                        Text("#${v.id} · ${v.roleLabel}", style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary)
                                    }
                                    HudStatusPill(
                                        label = v.status.ifBlank { "ACTIVO" },
                                        dotColor = tokens.statusActive
                                    )
                                }
                                v.id.toIntOrNull()?.takeIf { it > 0 }?.let { vid ->
                                    HudActionButton(
                                        label = "Ver relaciones de #$vid",
                                        icon = Icons.Outlined.Link,
                                        enabled = canSync && !eco.isLoadingStore,
                                        onClick = {
                                            vendorIdInput = vid.toString()
                                            selectedTab = 3
                                            onFetchVendorRelations(vid)
                                        },
                                        modifier = Modifier.testTag("store_vendor_relations_$vid")
                                    )
                                }
                            }
                            HorizontalDivider(thickness = 1.dp, color = tokens.hairline)
                        }
                    }
                }
            }

            3 -> {
                HudPanelCard {
                    HudSectionHeader(code = "RELACIONES", title = "GET /vendors/{id}/relations")
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = vendorIdInput,
                            onValueChange = { vendorIdInput = it.filter(Char::isDigit) },
                            singleLine = true,
                            label = { Text("Vendor ID") },
                            placeholder = { Text("Ej. 12") },
                            modifier = Modifier.weight(1f).testTag("store_rel_vendor_input"),
                            colors = fieldColors
                        )
                        HudActionButton(
                            label = "Consultar",
                            icon = Icons.Outlined.Search,
                            enabled = canSync && !eco.isLoadingStore && (vendorIdInput.toIntOrNull() ?: 0) > 0,
                            onClick = { vendorIdInput.toIntOrNull()?.let(onFetchVendorRelations) },
                            modifier = Modifier.testTag("store_rel_load_button")
                        )
                    }
                    if (eco.vendorRelations.isEmpty()) {
                        Text(
                            text = "Introduce un Vendor ID y pulsa «Consultar» para ver sus relaciones reales.",
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.textMuted
                        )
                    } else {
                        eco.vendorRelations.forEach { (k, v) -> StoreKeyValueRow(k, v) }
                    }
                }

                HudPanelCard {
                    HudSectionHeader(code = "CREAR RELACIÓN", title = "POST /bankay/v1/relationships")
                    OutlinedTextField(
                        value = relTypeInput,
                        onValueChange = { relTypeInput = it },
                        singleLine = true,
                        label = { Text("relation_type") },
                        placeholder = { Text("driver / manager / supplier / staff") },
                        modifier = Modifier.fillMaxWidth().testTag("store_rel_type_input"),
                        colors = fieldColors
                    )
                    OutlinedTextField(
                        value = relatedUserInput,
                        onValueChange = { relatedUserInput = it.filter(Char::isDigit) },
                        singleLine = true,
                        label = { Text("related_user_id") },
                        placeholder = { Text("ID de usuario relacionado") },
                        modifier = Modifier.fillMaxWidth().testTag("store_rel_user_input"),
                        colors = fieldColors
                    )
                    HudActionButton(
                        label = "Crear relación",
                        icon = Icons.Outlined.AddLink,
                        enabled = canSync && !eco.isLoadingStore &&
                            relTypeInput.isNotBlank() &&
                            (vendorIdInput.toIntOrNull() ?: 0) > 0 &&
                            (relatedUserInput.toIntOrNull() ?: 0) > 0,
                        onClick = {
                            val owner = vendorIdInput.toIntOrNull() ?: return@HudActionButton
                            val related = relatedUserInput.toIntOrNull() ?: return@HudActionButton
                            onCreateRelationship(relTypeInput.trim(), owner, related)
                            relatedUserInput = ""
                        },
                        modifier = Modifier.fillMaxWidth().testTag("store_rel_create_button")
                    )
                }

                HudPanelCard {
                    HudSectionHeader(code = "ELIMINAR RELACIÓN", title = "DELETE /bankay/v1/relationships/{id}")
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = deleteRelIdInput,
                            onValueChange = { deleteRelIdInput = it.filter(Char::isDigit) },
                            singleLine = true,
                            label = { Text("Relación ID") },
                            modifier = Modifier.weight(1f).testTag("store_rel_delete_input"),
                            colors = fieldColors
                        )
                        HudActionButton(
                            label = "Eliminar",
                            icon = Icons.Outlined.DeleteOutline,
                            enabled = canSync && !eco.isLoadingStore && (deleteRelIdInput.toIntOrNull() ?: 0) > 0,
                            onClick = {
                                val rid = deleteRelIdInput.toIntOrNull() ?: return@HudActionButton
                                onDeleteRelationship(rid, vendorIdInput.toIntOrNull())
                                deleteRelIdInput = ""
                            },
                            modifier = Modifier.testTag("store_rel_delete_button")
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(72.dp))
    }
}

@Composable
private fun StoreKeyValueRow(key: String, value: String) {
    val tokens = BankayTheme.tokens
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(key, style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary)
        Text(value, style = MaterialTheme.typography.bodySmall, color = tokens.textPrimary)
    }
}
