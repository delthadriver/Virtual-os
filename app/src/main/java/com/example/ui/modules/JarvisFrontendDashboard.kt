package com.example.ui.modules

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.BusinessCenter
import androidx.compose.material.icons.outlined.Chat
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Hearing
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material.icons.outlined.ShowChart
import androidx.compose.material.icons.outlined.StopCircle
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.ui.components.ArcCoreVisualizer
import com.example.ui.components.HudActionButton
import com.example.ui.components.HudPanelCard
import com.example.ui.components.HudSectionHeader
import com.example.ui.components.HudStatusPill
import com.example.ui.model.BackendLinkState
import com.example.ui.model.BankayAppId
import com.example.ui.model.BankayOsUiState
import com.example.ui.model.DualChannelMode
import com.example.ui.theme.BankayTheme

/**
 * Replica nativa Jetpack Compose de Bankay_Jarvis_Frontend::dashboard()
 * (sin datos simulados: muestra "—" cuando el servidor aún no ha devuelto métricas).
 */
@Composable
fun JarvisFrontendDashboard(
    state: BankayOsUiState,
    isWideScreen: Boolean,
    onOpenApp: (BankayAppId) -> Unit,
    onFocusWindow: (BankayAppId) -> Unit,
    onToggleLiveMode: () -> Unit,
    onToggleFreeHandMode: () -> Unit,
    onStopVoice: () -> Unit,
    onOpenStoreSync: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = BankayTheme.tokens
    val context = LocalContext.current
    val voice = state.voiceState
    val isOps = state.settings.dualChannelMode == DualChannelMode.OPERACIONES
    val isOnline = state.backendLinkState is BackendLinkState.Reachable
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

    // Derived real figures ONLY (never invented!)
    val orders = state.ecosystem.storeOrders
    val products = state.ecosystem.storeProducts
    val pendingOrdersCount = orders.count {
        val s = it.status.lowercase()
        s.contains("pending") || s.contains("processing") || s.contains("on-hold") || s.contains("espera")
    }
    val realOrdersSum = remember(orders) {
        val parsed = orders.mapNotNull { it.total.replace(Regex("[^0-9.,-]"), "").replace(",", ".").toDoubleOrNull() }
        if (parsed.isEmpty()) null else String.format("%.2f", parsed.sum())
    }
    val erpFinancialLabel = state.ecosystem.erpFinancialPairs.firstOrNull()?.second?.takeIf { it.isNotBlank() }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Hero Welcome Banner (bk-hero)
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = Color(0xFF0D1528),
            border = BorderStroke(1.dp, tokens.accent.copy(alpha = 0.28f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                tokens.accent.copy(alpha = 0.14f),
                                Color(0xFF0D1528),
                                Color(0xFF111C33)
                            )
                        )
                    )
                    .padding(16.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = "BIENVENIDO, ${state.settings.operatorAlias.uppercase()}",
                                style = MaterialTheme.typography.labelSmall,
                                color = tokens.accentSoft
                            )
                            Text(
                                text = "Tu ecosistema, todo en un solo lugar",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = tokens.textPrimary
                            )
                            Text(
                                text = "${state.currentDateLabel} · ${state.currentTimeLabel} · Modo ${state.settings.dualChannelMode.label}",
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.textSecondary
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Color(0xFF0A1122),
                            border = BorderStroke(1.dp, tokens.hairline.copy(alpha = 0.65f))
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                horizontalAlignment = Alignment.End,
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                HudStatusPill(
                                    label = if (isOnline) "En línea" else "Sin enlace",
                                    dotColor = if (isOnline) tokens.statusActive else tokens.statusWarning
                                )
                                Text(
                                    text = "Sistema Operativo",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = tokens.textPrimary
                                )
                                Text(
                                    text = "Entorno: Producción",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = tokens.textMuted
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        QuickHeroChip("Marketplace", Icons.Outlined.Storefront) { onOpenApp(BankayAppId.MARKETPLACE) }
                        QuickHeroChip("ERP", Icons.Outlined.BusinessCenter) { onOpenApp(BankayAppId.ERP) }
                        QuickHeroChip("Contabilidad", Icons.Outlined.AccountBalance) { onOpenApp(BankayAppId.ERP) }
                        QuickHeroChip("OwnAI / Bridge", Icons.Outlined.Memory) { onOpenApp(BankayAppId.OWN_AI_LOADER) }
                        QuickHeroChip("Integraciones", Icons.Outlined.Settings) { onOpenApp(BankayAppId.SETTINGS) }
                    }
                }
            }
        }

        // Open windows strip (if any minimized/open)
        if (state.windows.isNotEmpty()) {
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
                            tokens.accent.copy(alpha = 0.2f)
                        } else Color(0xFF111C33),
                        border = BorderStroke(1.dp, if (win.isMinimized) tokens.hairline else tokens.hairlineStrong)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(win.appId.icon, null, tint = tokens.accent, modifier = Modifier.size(16.dp))
                            Text(win.appId.shortTitle, style = MaterialTheme.typography.labelLarge, color = tokens.textPrimary)
                        }
                    }
                }
            }
        }

        // 2. Role-aware 4 KPI Grid (bk-kpis-4)
        val kpis = if (isOps) {
            listOf(
                KpiItem("Ventas Hoy", if (orders.isNotEmpty()) orders.size.toString() else "—", "Pedidos cargados", Icons.Outlined.TrendingUp, tokens.statusActive),
                KpiItem("Ingresos", realOrdersSum ?: "—", if (orders.isNotEmpty()) "Total pedidos" else "Sincroniza tienda", Icons.Outlined.ShowChart, tokens.accent),
                KpiItem("Pedidos pendientes", if (orders.isNotEmpty()) pendingOrdersCount.toString() else "—", "Por procesar", Icons.Outlined.ReceiptLong, tokens.statusWarning),
                KpiItem("Productos", if (products.isNotEmpty()) products.size.toString() else "—", "En catálogo", Icons.Outlined.Inventory2, tokens.accentSoft)
            )
        } else {
            listOf(
                KpiItem("Mis pedidos", if (orders.isNotEmpty()) orders.size.toString() else "—", "Historial cuenta", Icons.Outlined.ReceiptLong, tokens.accent),
                KpiItem("Total comprado", realOrdersSum ?: "—", "Sincronizado", Icons.Outlined.TrendingUp, tokens.statusActive),
                KpiItem("En curso", if (orders.isNotEmpty()) pendingOrdersCount.toString() else "—", "Activos", Icons.Outlined.LocalShipping, tokens.statusWarning),
                KpiItem("Catálogo", if (products.isNotEmpty()) products.size.toString() else "—", "Disponibles", Icons.Outlined.ShoppingBag, tokens.accentSoft)
            )
        }
        if (isWideScreen) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                kpis.forEach { kpi -> KpiCard(kpi, Modifier.weight(1f)) { onOpenApp(BankayAppId.STOREFRONT) } }
            }
        } else {
            kpis.chunked(2).forEach { pair ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    pair.forEach { kpi -> KpiCard(kpi, Modifier.weight(1f)) { onOpenApp(BankayAppId.STOREFRONT) } }
                }
            }
        }

        // Main 2-column layout on wide screens, stacked cleanly on phones
        if (isWideScreen) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1.45f), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    FinancialReportsCard(state, erpFinancialLabel, onOpenApp)
                    QuickOperationsCard(onOpenApp)
                    EcosystemModulesCard(onOpenApp)
                    RecentActivityCard(state, onOpenStoreSync, onOpenApp)
                }
                Column(modifier = Modifier.weight(0.95f), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    AssistantOrbCard(state, voice.isLiveActive, voice.isFreeHandActive, ::runWithMic, onToggleLiveMode, onToggleFreeHandMode, onStopVoice, onOpenApp)
                    SystemStatusCard(state, onOpenApp)
                    MarketIntelShortcutCard(state, onOpenApp)
                }
            }
        } else {
            AssistantOrbCard(state, voice.isLiveActive, voice.isFreeHandActive, ::runWithMic, onToggleLiveMode, onToggleFreeHandMode, onStopVoice, onOpenApp)
            FinancialReportsCard(state, erpFinancialLabel, onOpenApp)
            QuickOperationsCard(onOpenApp)
            EcosystemModulesCard(onOpenApp)
            RecentActivityCard(state, onOpenStoreSync, onOpenApp)
            SystemStatusCard(state, onOpenApp)
            MarketIntelShortcutCard(state, onOpenApp)
        }

        Spacer(modifier = Modifier.height(88.dp))
    }
}

private data class KpiItem(
    val label: String,
    val value: String,
    val hint: String,
    val icon: ImageVector,
    val accent: Color
)

@Composable
private fun QuickHeroChip(label: String, icon: ImageVector, onClick: () -> Unit) {
    val tokens = BankayTheme.tokens
    Surface(
        modifier = Modifier
            .clickable { onClick() }
            .testTag("hero_chip_${label.lowercase().replace(" ", "_").replace("/", "_")}"),
        shape = RoundedCornerShape(10.dp),
        color = Color(0xFF111C33),
        border = BorderStroke(1.dp, tokens.accent.copy(alpha = 0.25f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(icon, null, tint = tokens.accent, modifier = Modifier.size(16.dp))
            Text(label, style = MaterialTheme.typography.labelMedium, color = tokens.textPrimary)
        }
    }
}

@Composable
private fun KpiCard(item: KpiItem, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val tokens = BankayTheme.tokens
    Surface(
        modifier = modifier.clickable { onClick() },
        shape = RoundedCornerShape(12.dp),
        color = Color(0xFF0D1528),
        border = BorderStroke(1.dp, tokens.hairline.copy(alpha = 0.65f))
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(item.label, style = MaterialTheme.typography.labelSmall, color = tokens.textMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Icon(item.icon, null, tint = item.accent, modifier = Modifier.size(16.dp))
            }
            Text(item.value, style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold), color = tokens.textPrimary, maxLines = 1)
            Text(item.hint, style = MaterialTheme.typography.labelSmall, color = item.accent, maxLines = 1)
        }
    }
}

@Composable
private fun FinancialReportsCard(
    state: BankayOsUiState,
    erpSummaryValue: String?,
    onOpenApp: (BankayAppId) -> Unit
) {
    val tokens = BankayTheme.tokens
    val efeCount = state.ecosystem.erpEfeModels.size
    val cards = listOf(
        "Estado de Resultados" to (if (efeCount > 0) "$efeCount modelos" else (erpSummaryValue ?: "—")),
        "Balance General" to (if (state.ecosystem.erpLastReport?.reportKey?.contains("balance", true) == true) state.ecosystem.erpLastReport.status else "—"),
        "Ventas" to (if (state.ecosystem.storeOrders.isNotEmpty()) "${state.ecosystem.storeOrders.size} ped." else "—"),
        "Flujo de Caja" to (if (state.ecosystem.erpEfeModels.any { it.code == "5923" }) "EFE 5923" else "—")
    )
    HudPanelCard {
        HudSectionHeader(code = "ERP · REPORTES", title = "Reportes Financieros (ERP)")
        cards.chunked(2).forEach { pair ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                pair.forEach { (title, valText) ->
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onOpenApp(BankayAppId.ERP) },
                        shape = RoundedCornerShape(10.dp),
                        color = Color(0xFF111C33),
                        border = BorderStroke(1.dp, tokens.hairline.copy(alpha = 0.55f))
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(Icons.Outlined.Assessment, null, tint = tokens.accent, modifier = Modifier.size(16.dp))
                            Text(title, style = MaterialTheme.typography.labelMedium, color = tokens.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(valText, style = MaterialTheme.typography.titleMedium, color = tokens.textPrimary, maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickOperationsCard(onOpenApp: (BankayAppId) -> Unit) {
    val tokens = BankayTheme.tokens
    val ops = listOf(
        Triple("Productos", Icons.Outlined.Inventory2, BankayAppId.STOREFRONT),
        Triple("Pedidos", Icons.Outlined.ReceiptLong, BankayAppId.STOREFRONT),
        Triple("Reportes", Icons.Outlined.Assessment, BankayAppId.ERP),
        Triple("Contabilidad", Icons.Outlined.AccountBalance, BankayAppId.ERP),
        Triple("Configuración", Icons.Outlined.Settings, BankayAppId.SETTINGS)
    )
    HudPanelCard {
        HudSectionHeader(code = "ACCIONES", title = "Operaciones Rápidas")
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ops.forEach { (label, icon, target) ->
                Surface(
                    modifier = Modifier.clickable { onOpenApp(target) },
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xFF111C33),
                    border = BorderStroke(1.dp, tokens.accent.copy(alpha = 0.25f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(icon, null, tint = tokens.accent, modifier = Modifier.size(16.dp))
                        Text(label, style = MaterialTheme.typography.labelMedium, color = tokens.textPrimary)
                    }
                }
            }
        }
    }
}

@Composable
private fun EcosystemModulesCard(onOpenApp: (BankayAppId) -> Unit) {
    val tokens = BankayTheme.tokens
    val mainModules = listOf(
        Triple("MARKETPLACE", "Catálogo, Exchange y FX", BankayAppId.MARKETPLACE),
        Triple("ERP", "Workbench y empresas", BankayAppId.ERP),
        Triple("CONTABILIDAD", "EFE 5920–5927 y reportes", BankayAppId.ERP)
    )
    val extraModules = listOf(
        BankayAppId.DELIVERY,
        BankayAppId.OWN_AI_LOADER,
        BankayAppId.COUNCIL_OPS,
        BankayAppId.SERVICE_TREE,
        BankayAppId.MARK85,
        BankayAppId.PRO_COMMAND
    )
    HudPanelCard {
        HudSectionHeader(code = "ECOSISTEMA", title = "Módulos del Ecosistema")
        mainModules.forEach { (title, sub, appId) ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF111C33))
                    .border(1.dp, tokens.hairline.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
                    .clickable { onOpenApp(appId) }
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(tokens.accent.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(appId.icon, null, tint = tokens.accent, modifier = Modifier.size(20.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = tokens.textPrimary)
                    Text(sub, style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary)
                }
            }
        }
        extraModules.chunked(3).forEach { row ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { app ->
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onOpenApp(app) }
                            .testTag("dashboard_mod_${app.name.lowercase()}"),
                        shape = RoundedCornerShape(10.dp),
                        color = Color(0xFF0A1122),
                        border = BorderStroke(1.dp, tokens.hairline.copy(alpha = 0.5f))
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(app.icon, app.title, tint = tokens.accentSoft, modifier = Modifier.size(18.dp))
                            Text(app.shortTitle, style = MaterialTheme.typography.labelSmall, color = tokens.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RecentActivityCard(
    state: BankayOsUiState,
    onOpenStoreSync: () -> Unit,
    onOpenApp: (BankayAppId) -> Unit
) {
    val tokens = BankayTheme.tokens
    val orders = state.ecosystem.storeOrders
    HudPanelCard {
        HudSectionHeader(
            code = "ACTIVIDAD",
            title = "Actividad Reciente",
            trailing = {
                HudStatusPill(
                    label = if (orders.isEmpty()) "0 PEDIDOS" else "${orders.size} PED.",
                    dotColor = if (orders.isNotEmpty()) tokens.statusActive else tokens.textMuted
                )
            }
        )
        if (orders.isEmpty()) {
            Text(
                text = "Aún no hay pedidos que mostrar.",
                style = MaterialTheme.typography.bodySmall,
                color = tokens.textMuted
            )
            HudActionButton(
                label = "Sincronizar pedidos reales",
                icon = Icons.Outlined.ShoppingBag,
                enabled = state.hasSessionCredentials,
                onClick = onOpenStoreSync,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("dashboard_sync_orders")
            )
        } else {
            orders.take(5).forEachIndexed { idx, ord ->
                if (idx > 0) HorizontalDivider(thickness = 1.dp, color = tokens.hairline.copy(alpha = 0.4f))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenApp(BankayAppId.STOREFRONT) }
                        .padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Pedido #${ord.id}", style = MaterialTheme.typography.titleSmall, color = tokens.textPrimary)
                        Text("${ord.date} · ${ord.status}", style = MaterialTheme.typography.labelSmall, color = tokens.textMuted)
                    }
                    Text(ord.total, style = MaterialTheme.typography.titleSmall, color = tokens.accentSoft)
                }
            }
        }
    }
}

@Composable
private fun AssistantOrbCard(
    state: BankayOsUiState,
    isLiveActive: Boolean,
    isFreeHandActive: Boolean,
    runWithMic: (() -> Unit) -> Unit,
    onToggleLiveMode: () -> Unit,
    onToggleFreeHandMode: () -> Unit,
    onStopVoice: () -> Unit,
    onOpenApp: (BankayAppId) -> Unit
) {
    val tokens = BankayTheme.tokens
    val ready = state.canSendJarvisChat || state.fusion.ownAiNative?.ready == true
    HudPanelCard(accentBorder = true) {
        HudSectionHeader(
            code = "ASISTENTE AI",
            title = "BANKAY · OwnAILoader",
            trailing = {
                HudStatusPill(
                    label = if (ready) "EN LÍNEA" else "ESPERA",
                    dotColor = if (ready) tokens.statusActive else tokens.statusWarning
                )
            }
        )
        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            ArcCoreVisualizer(
                size = 112.dp,
                coreColor = if (ready) tokens.accent else tokens.statusWarning,
                reducedMotion = state.settings.reducedMotion,
                centerLabel = "JARVIS",
                centerSubLabel = if (ready) "ACTIVO" else "LOCAL"
            )
        }
        HudActionButton(
            label = "Abrir chat",
            icon = Icons.Outlined.Chat,
            onClick = { onOpenApp(BankayAppId.JARVIS_HUD) },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("dashboard_open_chat")
        )
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            HudActionButton(
                label = if (isLiveActive) "Salir Live" else "Modo Live",
                icon = if (isLiveActive) Icons.Outlined.StopCircle else Icons.Outlined.GraphicEq,
                onClick = { if (isLiveActive) onStopVoice() else runWithMic(onToggleLiveMode) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("desktop_jarvis_live")
            )
            HudActionButton(
                label = if (isFreeHandActive) "Standby ON" else "Free Hand",
                icon = Icons.Outlined.Hearing,
                onClick = { if (isFreeHandActive) onStopVoice() else runWithMic(onToggleFreeHandMode) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("desktop_jarvis_freehand")
            )
        }
    }
}

@Composable
private fun SystemStatusCard(state: BankayOsUiState, onOpenApp: (BankayAppId) -> Unit) {
    val tokens = BankayTheme.tokens
    val wpOk = state.backendLinkState is BackendLinkState.Reachable
    val coreOk = state.coreAiStatus?.coreReady == true || state.bridgeHealth != null
    val marketOk = state.fusion.marketTerminal != null || state.ecosystem.storeProducts.isNotEmpty()
    val erpOk = state.fusion.erpHealth?.ok == true || state.ecosystem.erpContexts.isNotEmpty()
    val tgOk = state.bridgeHealth?.telegramConfigured == true || state.ecosystem.botNetworkPairs.isNotEmpty()
    val dbOk = wpOk && (state.hasSessionCredentials || state.bridgeHealth != null)

    val rows = listOf(
        "WordPress" to wpOk,
        "Ecosystem Core" to coreOk,
        "Marketplace" to marketOk,
        "ERP" to erpOk,
        "Telegram" to tgOk,
        "Base de Datos" to dbOk
    )

    HudPanelCard {
        HudSectionHeader(code = "TELEMETRÍA", title = "Estado del Sistema")
        rows.forEachIndexed { idx, (label, ok) ->
            if (idx > 0) HorizontalDivider(thickness = 1.dp, color = tokens.hairline.copy(alpha = 0.4f))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenApp(BankayAppId.CORE) }
                    .padding(vertical = 7.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(if (ok) tokens.statusActive else tokens.textMuted)
                    )
                    Text(label, style = MaterialTheme.typography.bodySmall, color = tokens.textPrimary)
                }
                Text(
                    text = if (ok) "Verificado" else "Sin verificar",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (ok) tokens.statusActive else tokens.textMuted
                )
            }
        }
    }
}

@Composable
private fun MarketIntelShortcutCard(state: BankayOsUiState, onOpenApp: (BankayAppId) -> Unit) {
    val tokens = BankayTheme.tokens
    val mt = state.fusion.marketTerminal
    HudPanelCard(accentBorder = mt != null) {
        HudSectionHeader(code = "MARKET MI", title = "Marketplace Intelligence")
        Text(
            text = if (mt != null) {
                "Fase: ${mt.phase} · ↑${mt.breadth.up} ↓${mt.breadth.down} · Total: ${mt.breadth.total}"
            } else {
                "Terminal de mercado, Exchange, FX Divisas y Match Me en tiempo real."
            },
            style = MaterialTheme.typography.bodySmall,
            color = tokens.textSecondary
        )
        HudActionButton(
            label = "Abrir Terminal MI",
            icon = Icons.Outlined.Storefront,
            onClick = { onOpenApp(BankayAppId.MARKETPLACE) },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("dashboard_open_mi")
        )
    }
}
