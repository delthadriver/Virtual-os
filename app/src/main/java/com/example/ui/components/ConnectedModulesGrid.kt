package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.model.BackendLinkState
import com.example.ui.model.BankayAppId
import com.example.ui.model.BankayOsUiState
import com.example.ui.theme.BankayTheme

data class ConnectedModuleItem(
    val name: String,
    val statusLabel: String,
    val isOnline: Boolean,
    val targetApp: BankayAppId
)

fun computeConnectedModules(state: BankayOsUiState): List<ConnectedModuleItem> {
    val wpOnline = state.backendLinkState is BackendLinkState.Reachable
    val ecoCoreOnline = state.bridgeHealth != null || state.coreAiStatus?.coreReady == true
    val bankayCoreAiOnline = state.coreAiStatus?.registered == true || state.fusion.ownAiNative?.ready == true
    val jarvis5Online = state.ecosystem.jarvis5HealthPairs.isNotEmpty() || state.fusion.serviceTree != null
    val osRuntimeOnline = state.fusion.osGates.any { it.ready } || wpOnline
    val wooOnline = state.ecosystem.storeConfigPairs.isNotEmpty() || state.ecosystem.storeProducts.isNotEmpty()
    val dokanOnline = state.ecosystem.vendors.isNotEmpty() ||
        state.ecosystem.ownAiTasksMetaPairs.any { it.first == "dokan_active" && it.second.equals("true", true) }
    val proDispatcherOnline = state.ecosystem.unifiedContractPairs.isNotEmpty() ||
        state.ecosystem.adminV2Pairs.isNotEmpty() ||
        state.fusion.roleCapabilities != null

    return listOf(
        ConnectedModuleItem("Wordpress", if (wpOnline) "ONLINE" else "NOT DETECTED", wpOnline, BankayAppId.SETTINGS),
        ConnectedModuleItem("Ecosystem Core", if (ecoCoreOnline) "ONLINE" else "NOT DETECTED", ecoCoreOnline, BankayAppId.CORE),
        ConnectedModuleItem("Bankay Core Ai", if (bankayCoreAiOnline) "ONLINE" else "NOT DETECTED", bankayCoreAiOnline, BankayAppId.OWN_AI_LOADER),
        ConnectedModuleItem("Jarvis5", if (jarvis5Online) "ONLINE" else "NOT DETECTED", jarvis5Online, BankayAppId.COUNCIL_OPS),
        ConnectedModuleItem("Os Runtime", if (osRuntimeOnline) "ONLINE" else "LOCAL", true, BankayAppId.CORE),
        ConnectedModuleItem("Woocommerce", if (wooOnline) "ONLINE" else "NOT DETECTED", wooOnline, BankayAppId.STOREFRONT),
        ConnectedModuleItem("Dokan", if (dokanOnline) "ONLINE" else "NOT DETECTED", dokanOnline, BankayAppId.STOREFRONT),
        ConnectedModuleItem("Pro Dispatcher", if (proDispatcherOnline) "ONLINE" else "NOT DETECTED", proDispatcherOnline, BankayAppId.PRO_COMMAND)
    )
}

/**
 * Réplica nativa del panel:
 * J.A.R.V.I.S. COMMAND CENTER · BANKAY OS PRO · ⌘ CONNECTED MODULES X/8
 */
@Composable
fun ConnectedModulesGridCard(
    state: BankayOsUiState,
    onProbeAll: () -> Unit,
    onOpenApp: (BankayAppId) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = BankayTheme.tokens
    val modules = computeConnectedModules(state)
    val onlineCount = modules.count { it.statusLabel == "ONLINE" }

    HudPanelCard(modifier = modifier, accentBorder = true) {
        HudSectionHeader(
            code = "J.A.R.V.I.S. COMMAND CENTER · BANKAY OS PRO",
            title = "⌘ CONNECTED MODULES $onlineCount/8",
            trailing = {
                HudStatusPill(
                    label = "$onlineCount/8 ONLINE",
                    dotColor = if (onlineCount >= 6) tokens.statusActive else tokens.statusWarning
                )
            }
        )
        modules.chunked(2).forEach { pair ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                pair.forEach { mod ->
                    val isDetectedOnline = mod.statusLabel == "ONLINE"
                    val dotColor = when {
                        isDetectedOnline -> tokens.statusActive
                        mod.statusLabel == "LOCAL" -> tokens.accent
                        else -> tokens.statusOffline
                    }
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onOpenApp(mod.targetApp) }
                            .testTag("connected_mod_${mod.name.lowercase().replace(" ", "_")}"),
                        shape = RoundedCornerShape(10.dp),
                        color = Color(0xFF0A1122),
                        border = BorderStroke(
                            1.dp,
                            if (isDetectedOnline) tokens.statusActive.copy(alpha = 0.35f) else tokens.hairline.copy(alpha = 0.55f)
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = mod.name,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = tokens.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(dotColor)
                                )
                                Text(
                                    text = mod.statusLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = dotColor,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }
        HudActionButton(
            label = "Verificar 8/8 módulos en vivo",
            icon = Icons.Outlined.Refresh,
            enabled = state.settings.backendBaseUrl.isNotBlank(),
            onClick = onProbeAll,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("connected_modules_probe_button")
        )
    }
}
