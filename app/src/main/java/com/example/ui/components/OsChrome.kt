package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountTree
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.ShoppingBag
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.InstalledDeviceApp
import com.example.ui.model.BackendLinkState
import com.example.ui.model.BankayAppId
import com.example.ui.model.BankayOsUiState
import com.example.ui.theme.BankayTheme

@Composable
fun BankayTopStatusBar(
    state: BankayOsUiState,
    onToggleSidebar: () -> Unit,
    onOpenSearch: () -> Unit,
    onToggleDualMode: () -> Unit,
    onOpenOrders: () -> Unit,
    onOpenServices: () -> Unit,
    onOpenCore: () -> Unit,
    onLockSession: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = BankayTheme.tokens
    val linkColor = when (state.backendLinkState) {
        is BackendLinkState.Reachable -> tokens.statusActive
        is BackendLinkState.Checking -> tokens.statusWarning
        is BackendLinkState.Ready -> tokens.accent
        is BackendLinkState.Unreachable -> tokens.statusOffline
        BackendLinkState.Unconfigured -> tokens.statusWarning
    }
    val linkShort = when (state.backendLinkState) {
        is BackendLinkState.Reachable -> "ONLINE"
        is BackendLinkState.Checking -> "SYNC..."
        is BackendLinkState.Ready -> "LISTO"
        is BackendLinkState.Unreachable -> "OFFLINE"
        BackendLinkState.Unconfigured -> "NO LINK"
    }
    val ordersCount = state.ecosystem.storeOrders.size

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = if (state.settings.jarvisFrontendEnabled) Color(0xFF0A1122) else tokens.chromeBar,
        tonalElevation = 0.dp
    ) {
        Column(modifier = Modifier.windowInsetsPadding(WindowInsets.statusBars)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                IconButton(
                    onClick = onToggleSidebar,
                    modifier = Modifier.testTag("topbar_sidebar_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Menu,
                        contentDescription = "Abrir menú lateral JARVIS",
                        tint = tokens.textPrimary,
                        modifier = Modifier.size(22.dp)
                    )
                }

                if (state.settings.jarvisFrontendEnabled) {
                    // Compact bk-search pill
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFF111C33))
                            .border(1.dp, tokens.hairline.copy(alpha = 0.65f), RoundedCornerShape(10.dp))
                            .clickable { onOpenSearch() }
                            .padding(horizontal = 10.dp, vertical = 10.dp)
                            .testTag("topbar_search_button"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Search,
                            contentDescription = "Buscar módulos",
                            tint = tokens.textMuted,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Buscar...",
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.textMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        HudStatusPill(label = linkShort, dotColor = linkColor)
                    }
                } else {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(6.dp))
                            .clickable { onOpenCore() }
                            .padding(horizontal = 8.dp, vertical = 8.dp)
                            .testTag("statusbar_core_button"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(tokens.accent)
                        )
                        Text(
                            text = "BANKAY OS",
                            style = MaterialTheme.typography.titleSmall,
                            color = tokens.textPrimary
                        )
                        HudStatusPill(label = linkShort, dotColor = linkColor)
                    }
                }

                // Dual channel mode pill (OPS / CONS)
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(tokens.accent.copy(alpha = 0.14f))
                        .border(1.dp, tokens.accent.copy(alpha = 0.35f), RoundedCornerShape(8.dp))
                        .clickable { onToggleDualMode() }
                        .padding(horizontal = 8.dp, vertical = 10.dp)
                        .testTag("topbar_dual_mode_chip"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = state.settings.dualChannelMode.shortLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.accentSoft
                    )
                }

                if (state.settings.jarvisFrontendEnabled && ordersCount > 0) {
                    IconButton(
                        onClick = onOpenOrders,
                        modifier = Modifier.testTag("topbar_orders_button")
                    ) {
                        Box(contentAlignment = Alignment.TopEnd) {
                            Icon(
                                imageVector = Icons.Outlined.ShoppingBag,
                                contentDescription = "Pedidos",
                                tint = tokens.textPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(tokens.statusActive)
                            )
                        }
                    }
                } else {
                    IconButton(
                        onClick = onOpenServices,
                        modifier = Modifier.testTag("statusbar_services_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AccountTree,
                            contentDescription = stringResource(R.string.cd_services_tree),
                            tint = tokens.textPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                if (state.settings.privacyOverlayEnabled) {
                    IconButton(
                        onClick = onLockSession,
                        modifier = Modifier.testTag("statusbar_lock_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Lock,
                            contentDescription = stringResource(R.string.cd_lock_screen),
                            tint = tokens.textSecondary,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }
            HorizontalDivider(thickness = 1.dp, color = tokens.hairline)
        }
    }
}

@Composable
fun BankayBottomDock(
    state: BankayOsUiState,
    onOpenApp: (BankayAppId) -> Unit,
    onToggleLauncher: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = BankayTheme.tokens
    val pinnedApps = remember {
        listOf(
            BankayAppId.DESKTOP,
            BankayAppId.JARVIS_HUD,
            BankayAppId.MARKETPLACE,
            BankayAppId.MARK85
        )
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = tokens.chromeBar,
            border = BorderStroke(1.dp, tokens.hairlineStrong.copy(alpha = 0.65f)),
            shadowElevation = 12.dp,
            tonalElevation = 0.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                pinnedApps.forEach { app ->
                    val isOpen = state.windows.any { it.appId == app }
                    val isActive = state.visibleTopWindow?.appId == app ||
                        (app == BankayAppId.DESKTOP && state.visibleTopWindow == null && !state.isLauncherOpen)
                    DockItemButton(
                        app = app,
                        isActive = isActive,
                        isOpen = isOpen,
                        onClick = { onOpenApp(app) },
                        modifier = Modifier.weight(1f)
                    )
                }

                // App Launcher button
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            if (state.isLauncherOpen) tokens.accent.copy(alpha = 0.22f)
                            else Color.Transparent
                        )
                        .clickable { onToggleLauncher() }
                        .padding(vertical = 8.dp)
                        .testTag("dock_launcher_button"),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Icon(
                        imageVector = if (state.isLauncherOpen) Icons.Outlined.Close else Icons.Outlined.Apps,
                        contentDescription = stringResource(R.string.cd_app_launcher),
                        tint = if (state.isLauncherOpen) tokens.accent else tokens.textPrimary,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = "Menú",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (state.isLauncherOpen) tokens.accentSoft else tokens.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun DockItemButton(
    app: BankayAppId,
    isActive: Boolean,
    isOpen: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = BankayTheme.tokens
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (isActive) tokens.accent.copy(alpha = 0.16f) else Color.Transparent)
            .clickable { onClick() }
            .padding(vertical = 6.dp)
            .testTag("dock_app_${app.name.lowercase()}"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Icon(
            imageVector = app.icon,
            contentDescription = app.title,
            tint = if (isActive) tokens.accent else tokens.textPrimary,
            modifier = Modifier.size(22.dp)
        )
        Text(
            text = app.shortTitle,
            style = MaterialTheme.typography.labelSmall,
            color = if (isActive) tokens.accentSoft else tokens.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Box(
            modifier = Modifier
                .width(14.dp)
                .height(2.dp)
                .clip(RoundedCornerShape(1.dp))
                .background(
                    when {
                        isActive -> tokens.accent
                        isOpen -> tokens.accent.copy(alpha = 0.45f)
                        else -> Color.Transparent
                    }
                )
        )
    }
}

@Composable
fun BankaySideRail(
    state: BankayOsUiState,
    onOpenApp: (BankayAppId) -> Unit,
    onToggleLauncher: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = BankayTheme.tokens
    val railApps = remember {
        listOf(
            BankayAppId.DESKTOP,
            BankayAppId.JARVIS_HUD,
            BankayAppId.MARK85,
            BankayAppId.PRO_COMMAND,
            BankayAppId.CORE,
            BankayAppId.OWN_AI_LOADER,
            BankayAppId.SETTINGS
        )
    }

    Surface(
        modifier = modifier
            .width(78.dp)
            .fillMaxHeight(),
        color = tokens.chromeBar,
        border = BorderStroke(1.dp, tokens.hairline)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(vertical = 10.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            railApps.forEach { app ->
                val isOpen = state.windows.any { it.appId == app }
                val isActive = state.visibleTopWindow?.appId == app ||
                    (app == BankayAppId.DESKTOP && state.visibleTopWindow == null && !state.isLauncherOpen)
                DockItemButton(
                    app = app,
                    isActive = isActive,
                    isOpen = isOpen,
                    onClick = { onOpenApp(app) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
            Spacer(modifier = Modifier.weight(1f))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (state.isLauncherOpen) tokens.accent.copy(alpha = 0.22f) else Color.Transparent)
                    .clickable { onToggleLauncher() }
                    .padding(vertical = 10.dp)
                    .testTag("rail_launcher_button"),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = if (state.isLauncherOpen) Icons.Outlined.Close else Icons.Outlined.Apps,
                    contentDescription = stringResource(R.string.cd_app_launcher),
                    tint = if (state.isLauncherOpen) tokens.accent else tokens.textPrimary,
                    modifier = Modifier.size(22.dp)
                )
                Text(
                    text = "Apps",
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.textSecondary
                )
            }
        }
    }
}

@Composable
fun BankayAppLauncherOverlay(
    isVisible: Boolean,
    openAppIds: Set<BankayAppId>,
    deniedAppIds: Set<BankayAppId>,
    installedApps: List<InstalledDeviceApp>,
    onSelectApp: (BankayAppId) -> Unit,
    onLaunchDeviceApp: (InstalledDeviceApp) -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = BankayTheme.tokens
    var query by remember { mutableStateOf("") }
    var showDeviceApps by remember { mutableStateOf(false) }

    AnimatedVisibility(
        visible = isVisible,
        enter = fadeIn() + slideInVertically { it / 5 },
        exit = fadeOut() + slideOutVertically { it / 5 }
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.72f))
                .clickable { onDismiss() }
                .padding(16.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                modifier = Modifier
                    .widthIn(max = 680.dp)
                    .fillMaxWidth()
                    .clickable(enabled = false) { },
                shape = RoundedCornerShape(14.dp),
                color = tokens.glassPanel.copy(alpha = 0.97f),
                border = BorderStroke(1.dp, tokens.hairlineStrong),
                shadowElevation = 24.dp
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = "LANZADOR DE MÓDULOS",
                                style = MaterialTheme.typography.labelSmall,
                                color = tokens.accent
                            )
                            Text(
                                text = "BANKAY OS Virtual",
                                style = MaterialTheme.typography.headlineMedium,
                                color = tokens.textPrimary
                            )
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.testTag("launcher_close_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = stringResource(R.string.action_close),
                                tint = tokens.textSecondary
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = !showDeviceApps,
                            onClick = { showDeviceApps = false },
                            label = { Text("BANKAY OS (${BankayAppId.entries.size})", style = MaterialTheme.typography.labelMedium) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = tokens.accent.copy(alpha = 0.22f),
                                selectedLabelColor = tokens.accentSoft
                            ),
                            modifier = Modifier.testTag("launcher_tab_bankay")
                        )
                        FilterChip(
                            selected = showDeviceApps,
                            onClick = { showDeviceApps = true },
                            label = { Text("Apps del móvil (${installedApps.size})", style = MaterialTheme.typography.labelMedium) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = tokens.accent.copy(alpha = 0.22f),
                                selectedLabelColor = tokens.accentSoft
                            ),
                            modifier = Modifier.testTag("launcher_tab_device")
                        )
                    }

                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("launcher_search_input"),
                        placeholder = {
                            Text(
                                text = if (showDeviceApps) "Buscar app instalada..." else "Buscar módulo (ej. JARVIS, ERP, Core)...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = tokens.textMuted
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.Search,
                                contentDescription = null,
                                tint = tokens.accent
                            )
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = tokens.accent,
                            unfocusedBorderColor = tokens.hairline,
                            focusedTextColor = tokens.textPrimary,
                            unfocusedTextColor = tokens.textPrimary
                        )
                    )

                    if (!showDeviceApps) {
                        val filtered = remember(query) {
                            val q = query.trim().lowercase()
                            if (q.isEmpty()) BankayAppId.entries
                            else BankayAppId.entries.filter {
                                it.title.lowercase().contains(q) ||
                                    it.code.lowercase().contains(q) ||
                                    it.subtitle.lowercase().contains(q)
                            }
                        }

                        LazyVerticalGrid(
                            columns = GridCells.Adaptive(minSize = 112.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(320.dp),
                            contentPadding = PaddingValues(vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(filtered, key = { it.name }) { app ->
                                val isOpen = openAppIds.contains(app)
                                val isDenied = deniedAppIds.contains(app)
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            query = ""
                                            onSelectApp(app)
                                        }
                                        .testTag("launcher_item_${app.name.lowercase()}"),
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (isOpen) tokens.accent.copy(alpha = 0.14f) else tokens.glassElevated.copy(alpha = 0.65f),
                                    border = BorderStroke(
                                        1.dp,
                                        when {
                                            isDenied -> tokens.statusOffline.copy(alpha = 0.5f)
                                            isOpen -> tokens.hairlineStrong
                                            else -> tokens.hairline
                                        }
                                    )
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(44.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(tokens.accent.copy(alpha = 0.12f))
                                                .border(1.dp, tokens.accent.copy(alpha = 0.4f), RoundedCornerShape(10.dp)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = if (isDenied) Icons.Outlined.Lock else app.icon,
                                                contentDescription = app.title,
                                                tint = if (isDenied) tokens.textMuted else tokens.accent,
                                                modifier = Modifier.size(22.dp)
                                            )
                                        }
                                        Text(
                                            text = app.shortTitle,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = tokens.textPrimary,
                                            textAlign = TextAlign.Center,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = if (isDenied) "SIN PERMISO" else app.code,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = when {
                                                isDenied -> tokens.statusOffline
                                                app.requiresOwnAi -> tokens.statusWarning
                                                else -> tokens.textMuted
                                            },
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        val filteredDevice = remember(query, installedApps) {
                            val q = query.trim().lowercase()
                            if (q.isEmpty()) installedApps
                            else installedApps.filter {
                                it.label.lowercase().contains(q) || it.packageName.lowercase().contains(q)
                            }
                        }

                        if (filteredDevice.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(320.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "No se encontraron apps instaladas.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = tokens.textMuted
                                )
                            }
                        } else {
                            LazyVerticalGrid(
                                columns = GridCells.Adaptive(minSize = 96.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(320.dp),
                                contentPadding = PaddingValues(vertical = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(filteredDevice, key = { "${it.packageName}/${it.activityName}" }) { deviceApp ->
                                    Surface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                query = ""
                                                onLaunchDeviceApp(deviceApp)
                                            },
                                        shape = RoundedCornerShape(10.dp),
                                        color = tokens.glassElevated.copy(alpha = 0.65f),
                                        border = BorderStroke(1.dp, tokens.hairline)
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(10.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            if (deviceApp.icon != null) {
                                                Image(
                                                    bitmap = deviceApp.icon,
                                                    contentDescription = deviceApp.label,
                                                    modifier = Modifier
                                                        .size(42.dp)
                                                        .clip(RoundedCornerShape(10.dp))
                                                )
                                            } else {
                                                Box(
                                                    modifier = Modifier
                                                        .size(42.dp)
                                                        .clip(RoundedCornerShape(10.dp))
                                                        .background(tokens.accent.copy(alpha = 0.14f)),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Outlined.Apps,
                                                        contentDescription = deviceApp.label,
                                                        tint = tokens.accent
                                                    )
                                                }
                                            }
                                            Text(
                                                text = deviceApp.label,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = tokens.textPrimary,
                                                textAlign = TextAlign.Center,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SessionLockOverlay(
    operatorAlias: String,
    nodeName: String,
    currentTimeLabel: String,
    onUnlock: () -> Unit
) {
    val tokens = BankayTheme.tokens
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.90f))
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        HudPanelCard(
            modifier = Modifier.widthIn(max = 380.dp),
            accentBorder = true,
            padding = 24.dp
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Shield,
                    contentDescription = null,
                    tint = tokens.accent,
                    modifier = Modifier.size(40.dp)
                )
                Text(
                    text = currentTimeLabel,
                    style = MaterialTheme.typography.displayLarge,
                    color = tokens.textPrimary
                )
                Text(
                    text = "SESIÓN BLOQUEADA",
                    style = MaterialTheme.typography.labelLarge,
                    color = tokens.accent
                )
                Text(
                    text = "$operatorAlias · $nodeName",
                    style = MaterialTheme.typography.bodyMedium,
                    color = tokens.textSecondary
                )
                Spacer(modifier = Modifier.height(6.dp))
                HudActionButton(
                    label = "DESBLOQUEAR TERMINAL",
                    icon = Icons.Outlined.LockOpen,
                    onClick = onUnlock,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("lock_screen_unlock_button")
                )
            }
        }
    }
}
