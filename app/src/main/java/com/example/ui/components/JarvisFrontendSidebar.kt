package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.AccountTree
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.BusinessCenter
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.Radar
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.model.BackendLinkState
import com.example.ui.model.BankayAppId
import com.example.ui.model.BankayOsUiState
import com.example.ui.model.DualChannelMode
import com.example.ui.theme.BankayTheme

private data class SidebarNavItem(
    val id: String,
    val label: String,
    val icon: ImageVector,
    val appId: BankayAppId,
    val badge: String? = null
)

private data class SidebarNavGroup(
    val key: String,
    val title: String,
    val items: List<SidebarNavItem>
)

@Composable
fun JarvisFrontendSidebar(
    state: BankayOsUiState,
    onSelectApp: (BankayAppId) -> Unit,
    onToggleDualMode: () -> Unit,
    onCloseDrawer: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val tokens = BankayTheme.tokens
    val isOps = state.settings.dualChannelMode == DualChannelMode.OPERACIONES
    val expanded = remember {
        mutableStateMapOf(
            "inicio" to true,
            "marketplace" to true,
            "cuenta" to true,
            "servicios" to true,
            "admin" to true
        )
    }

    val ordersBadge = state.ecosystem.storeOrders.size.takeIf { it > 0 }?.toString()
    val groups = remember(isOps, ordersBadge, state.ecosystem.ownAiTasks.size) {
        buildList {
            add(
                SidebarNavGroup(
                    key = "inicio",
                    title = "INICIO",
                    items = listOf(
                        SidebarNavItem("home", "Panel de inicio", Icons.Outlined.Dashboard, BankayAppId.DESKTOP),
                        SidebarNavItem("jarvis_ai", "Asistente AI", Icons.Outlined.Radar, BankayAppId.JARVIS_HUD),
                        SidebarNavItem(
                            "own_ai",
                            "OwnAILoader & Bridge",
                            Icons.Outlined.Memory,
                            BankayAppId.OWN_AI_LOADER,
                            badge = if (state.ecosystem.ownAiTasks.isNotEmpty()) state.ecosystem.ownAiTasks.size.toString() else null
                        )
                    )
                )
            )
            add(
                SidebarNavGroup(
                    key = "marketplace",
                    title = "MARKETPLACE",
                    items = listOf(
                        SidebarNavItem("store", "Tienda y Catálogo", Icons.Outlined.ShoppingBag, BankayAppId.STOREFRONT),
                        SidebarNavItem("mi", "Market Intelligence", Icons.Outlined.Storefront, BankayAppId.MARKETPLACE),
                        SidebarNavItem("delivery", "Delivery Unificado", Icons.Outlined.LocalShipping, BankayAppId.DELIVERY)
                    )
                )
            )
            add(
                SidebarNavGroup(
                    key = "cuenta",
                    title = "MI CUENTA",
                    items = listOf(
                        SidebarNavItem("orders", "Pedidos y Vendedores", Icons.Outlined.AccountCircle, BankayAppId.STOREFRONT, badge = ordersBadge),
                        SidebarNavItem("pair_settings", "Ajustes y Telegram 2FA", Icons.Outlined.Settings, BankayAppId.SETTINGS)
                    )
                )
            )
            add(
                SidebarNavGroup(
                    key = "servicios",
                    title = "SERVICIOS BANKAY",
                    items = listOf(
                        SidebarNavItem("erp", "ERP y Contabilidad", Icons.Outlined.BusinessCenter, BankayAppId.ERP),
                        SidebarNavItem("tree", "Árbol de Servicios", Icons.Outlined.AccountTree, BankayAppId.SERVICE_TREE),
                        SidebarNavItem("missions", "JARVIS5 & Consejo", Icons.Outlined.Psychology, BankayAppId.COUNCIL_OPS)
                    )
                )
            )
            if (isOps) {
                add(
                    SidebarNavGroup(
                        key = "admin",
                        title = "ADMINISTRACIÓN",
                        items = listOf(
                            SidebarNavItem("mark85", "MARK85 Command", Icons.Outlined.Shield, BankayAppId.MARK85),
                            SidebarNavItem("pro", "PRO Command", Icons.Outlined.AdminPanelSettings, BankayAppId.PRO_COMMAND),
                            SidebarNavItem("core", "BANKAY Core", Icons.Outlined.Hub, BankayAppId.CORE)
                        )
                    )
                )
            }
        }
    }

    val activeApp = state.visibleTopWindow?.appId ?: BankayAppId.DESKTOP
    val isOnline = state.backendLinkState is BackendLinkState.Reachable

    Surface(
        modifier = modifier
            .width(268.dp)
            .fillMaxHeight(),
        color = Color(0xFF0A1122),
        border = BorderStroke(1.dp, tokens.accent.copy(alpha = 0.18f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars)
        ) {
            // Brand header matching bk-sidebar .bk-brand
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                Brush.linearGradient(
                                    listOf(tokens.accent, Color(0xFF2F7BFF))
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "B",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = Color(0xFF040914)
                        )
                    }
                    Column {
                        Text(
                            text = "BANKAY",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = tokens.textPrimary
                        )
                        Text(
                            text = "JARVIS Frontend",
                            style = MaterialTheme.typography.labelSmall,
                            color = tokens.accentSoft
                        )
                    }
                }
                if (onCloseDrawer != null) {
                    IconButton(
                        onClick = onCloseDrawer,
                        modifier = Modifier.testTag("jarvis_sidebar_close")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = "Cerrar menú",
                            tint = tokens.textSecondary
                        )
                    }
                }
            }

            HorizontalDivider(thickness = 1.dp, color = tokens.hairline.copy(alpha = 0.55f))

            // Dual mode switcher inside sidebar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF111C33))
                    .border(1.dp, tokens.hairline.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                    .clickable { onToggleDualMode() }
                    .padding(horizontal = 12.dp, vertical = 10.dp)
                    .testTag("jarvis_sidebar_dual_toggle"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "MODO ACTIVO",
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.textMuted
                    )
                    Text(
                        text = state.settings.dualChannelMode.label,
                        style = MaterialTheme.typography.labelLarge,
                        color = tokens.accentSoft
                    )
                }
                HudStatusPill(
                    label = state.settings.dualChannelMode.shortLabel,
                    dotColor = if (isOps) tokens.statusActive else tokens.accent
                )
            }

            // Collapsible nav groups
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                groups.forEach { group ->
                    val isOpen = expanded[group.key] != false
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { expanded[group.key] = !isOpen }
                            .padding(horizontal = 8.dp, vertical = 10.dp)
                            .testTag("sidebar_group_${group.key}"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = group.title,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = tokens.textMuted
                        )
                        Icon(
                            imageVector = if (isOpen) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                            contentDescription = null,
                            tint = tokens.textMuted,
                            modifier = Modifier.size(16.dp)
                        )
                    }

                    AnimatedVisibility(visible = isOpen) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            group.items.forEach { item ->
                                val selected = activeApp == item.appId && (item.id != "orders")
                                val denied = state.isAppPermittedByServer(item.appId) == false
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(
                                            if (selected) tokens.accent.copy(alpha = 0.16f) else Color.Transparent
                                        )
                                        .border(
                                            1.dp,
                                            if (selected) tokens.accent.copy(alpha = 0.35f) else Color.Transparent,
                                            RoundedCornerShape(10.dp)
                                        )
                                        .clickable {
                                            onSelectApp(item.appId)
                                            onCloseDrawer?.invoke()
                                        }
                                        .padding(horizontal = 10.dp, vertical = 12.dp)
                                        .testTag("sidebar_item_${item.id}"),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = item.icon,
                                        contentDescription = item.label,
                                        tint = when {
                                            denied -> tokens.textMuted
                                            selected -> tokens.accent
                                            else -> tokens.textSecondary
                                        },
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        text = item.label,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = when {
                                            denied -> tokens.textMuted
                                            selected -> tokens.textPrimary
                                            else -> tokens.textSecondary
                                        },
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (item.badge != null) {
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(tokens.accent.copy(alpha = 0.2f))
                                                .padding(horizontal = 7.dp, vertical = 2.dp)
                                        ) {
                                            Text(
                                                text = item.badge,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = tokens.accentSoft
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
            }

            HorizontalDivider(thickness = 1.dp, color = tokens.hairline.copy(alpha = 0.55f))

            // Footer live status pill matching bk-sidebar footer
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        onSelectApp(BankayAppId.CORE)
                        onCloseDrawer?.invoke()
                    }
                    .padding(horizontal = 14.dp, vertical = 12.dp)
                    .testTag("jarvis_sidebar_status_footer"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(if (isOnline) tokens.statusActive else tokens.statusWarning)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isOnline) "Sistema en línea" else "Sin enlace activo",
                        style = MaterialTheme.typography.labelLarge,
                        color = tokens.textPrimary
                    )
                    Text(
                        text = if (state.settings.ownAiDualTelegramEnabled) "Motor Dual · OwnAI + TG" else "Motor OwnAILoader local",
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.textMuted
                    )
                }
            }
        }
    }
}
