package com.example.ui.modules

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Business
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import com.example.data.api.BankayErpWorkbenchCatalog
import com.example.data.api.ErpActionDef
import com.example.data.api.ErpAreaDef
import com.example.data.api.ErpModuleDef
import com.example.ui.components.HudActionButton
import com.example.ui.components.HudPanelCard
import com.example.ui.components.HudSectionHeader
import com.example.ui.components.HudStatusPill
import com.example.ui.components.TelemetryMetricTile
import com.example.ui.model.BankayAppId
import com.example.ui.model.BankayOsUiState
import com.example.ui.modules.erp.ErpActionFormDialog
import com.example.ui.modules.erp.ErpReportsPanel
import com.example.ui.theme.BankayTheme

@Composable
fun ErpModule(
    state: BankayOsUiState,
    onSyncErp: () -> Unit,
    onFetchContexts: () -> Unit,
    onSelectContext: (companyId: Int, unitId: Int) -> Unit,
    onRunBootstrap: () -> Unit,
    onRunCompanySetup: () -> Unit,
    onFetchIntegrity: () -> Unit,
    onFetchModuleDetail: (String) -> Unit,
    onRunWorkbenchPayload: (moduleKey: String, actionKey: String, payload: Map<String, Any?>) -> Unit,
    onFetchStandardReport: (String) -> Unit,
    onExportCsv: (String) -> Unit,
    onFetchEfePreview: (period: String, modelCodes: List<String>) -> Unit,
    onValidateEfeModel: (period: String, modelCode: String) -> Unit,
    onDownloadEfePdf: (period: String, modelCodes: List<String>) -> Unit,
    onDownloadEfeXml: (period: String, modelCodes: List<String>) -> Unit,
    onEmailEfePdf: (period: String, modelCodes: List<String>) -> Unit,
    onOpenApp: (BankayAppId) -> Unit
) {
    val tokens = BankayTheme.tokens
    val fusion = state.fusion
    val eco = state.ecosystem
    val health = fusion.erpHealth
    val dashboard = fusion.erpDashboard
    val canSync = state.settings.backendBaseUrl.isNotBlank() && state.hasSessionCredentials

    var selectedAreaKey by remember { mutableStateOf<String?>(null) }
    var selectedModuleKey by remember { mutableStateOf<String?>(null) }
    var activeModuleTab by remember { mutableIntStateOf(0) }
    var activeActionForm by remember { mutableStateOf<Pair<String, ErpActionDef>?>(null) }

    val selectedArea: ErpAreaDef? = selectedAreaKey?.let { key -> BankayErpWorkbenchCatalog.areas.find { it.key == key } }
    val selectedModule: ErpModuleDef? = selectedModuleKey?.let { BankayErpWorkbenchCatalog.moduleByKey(it) }

    BackHandler(enabled = selectedModuleKey != null || selectedAreaKey != null) {
        if (selectedModuleKey != null) {
            selectedModuleKey = null
            activeModuleTab = 0
        } else {
            selectedAreaKey = null
        }
    }

    activeActionForm?.let { (modKey, actDef) ->
        ErpActionFormDialog(
            moduleKey = modKey,
            action = actDef,
            isBusy = eco.isLoadingErpModule,
            onDismiss = { activeActionForm = null },
            onExecute = { targetModule, actionKey, payload ->
                onRunWorkbenchPayload(targetModule, actionKey, payload)
                activeActionForm = null
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // --- Header & Active Context (shared between Web & Telegram) ---
        HudPanelCard(accentBorder = true) {
            HudSectionHeader(
                code = "ERP-06 · VERSAT / BANKAY",
                title = when {
                    selectedModule != null -> selectedModule.label
                    selectedArea != null -> selectedArea.label
                    else -> "BANKAY ERP Command Center"
                },
                trailing = {
                    HudStatusPill(
                        label = when {
                            health?.ok == true -> "OPERATIVO"
                            eco.erpActiveContext != null -> "CTX #${eco.erpActiveContext.companyId}"
                            canSync -> "LISTO"
                            else -> "SIN SESIÓN"
                        },
                        dotColor = if (health?.ok == true || eco.erpActiveContext != null) tokens.statusActive else tokens.statusWarning
                    )
                }
            )

            // Back breadcrumb
            if (selectedModule != null || selectedArea != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            if (selectedModule != null) {
                                selectedModuleKey = null
                                activeModuleTab = 0
                            } else {
                                selectedAreaKey = null
                            }
                        }
                        .padding(vertical = 4.dp)
                        .testTag("erp_back_btn"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                        contentDescription = "Volver",
                        modifier = Modifier.size(18.dp),
                        tint = tokens.accent
                    )
                    Text(
                        text = if (selectedModule != null) "Volver a ${selectedArea?.label ?: "Áreas ERP"}" else "Volver a las 6 áreas ERP",
                        style = MaterialTheme.typography.labelMedium,
                        color = tokens.accent
                    )
                }
            }

            // Active Company / Store selector (GET /context & POST /context/active)
            if (eco.erpContexts.isNotEmpty()) {
                Text(
                    text = "Empresa / tienda activa (sincronizada Web ↔ Telegram):",
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.textSecondary
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    eco.erpContexts.forEach { ctx ->
                        val isCurrent = eco.erpActiveContext?.companyId == ctx.companyId &&
                            eco.erpActiveContext?.unitId == ctx.unitId
                        FilterChip(
                            selected = isCurrent,
                            onClick = { onSelectContext(ctx.companyId, ctx.unitId) },
                            label = {
                                Text(
                                    text = "${ctx.companyName} · ${ctx.unitName}",
                                    style = MaterialTheme.typography.labelSmall
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = tokens.accent.copy(alpha = 0.24f),
                                selectedLabelColor = tokens.accentSoft
                            )
                        )
                    }
                }
            }

            // Primary toolbar
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                HudActionButton(
                    label = "Sincronizar",
                    icon = Icons.Outlined.Refresh,
                    enabled = canSync && !fusion.isLoadingErp && !eco.isLoadingErpModule,
                    onClick = {
                        onSyncErp()
                        onFetchContexts()
                    },
                    modifier = Modifier.weight(1f).testTag("erp_sync_button")
                )
                HudActionButton(
                    label = "Ajustes",
                    icon = Icons.Outlined.Settings,
                    onClick = { onOpenApp(BankayAppId.SETTINGS) }
                )
            }

            if (fusion.isLoadingErp || eco.isLoadingErpModule) {
                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = tokens.accent)
            }
            (eco.erpError ?: fusion.erpError)?.let {
                Text(it, style = MaterialTheme.typography.labelSmall, color = tokens.statusWarning)
            }
            eco.erpActionFeedback?.let {
                Text(it, style = MaterialTheme.typography.labelSmall, color = tokens.accentSoft)
            }
        }

        // === LEVEL 3: MODULE WORKBENCH ===
        if (selectedModule != null) {
            when (selectedModule.key) {
                "reports" -> {
                    ErpReportsPanel(
                        eco = eco,
                        canSync = canSync,
                        onFetchStandardReport = onFetchStandardReport,
                        onExportCsv = onExportCsv,
                        onFetchEfePreview = onFetchEfePreview,
                        onValidateEfeModel = onValidateEfeModel,
                        onDownloadEfePdf = onDownloadEfePdf,
                        onDownloadEfeXml = onDownloadEfeXml,
                        onEmailEfePdf = onEmailEfePdf
                    )
                }

                "discovery" -> {
                    HudPanelCard {
                        HudSectionHeader(code = "DISCOVERY", title = "Bootstrap y configuración de empresa")
                        Text(selectedModule.description, style = MaterialTheme.typography.bodySmall, color = tokens.textSecondary)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            HudActionButton(
                                label = "Descubrir / Sync",
                                icon = Icons.Outlined.Sync,
                                enabled = canSync && !eco.isLoadingErpModule,
                                onClick = onRunBootstrap,
                                modifier = Modifier.weight(1f).testTag("erp_bootstrap_btn")
                            )
                            HudActionButton(
                                label = "Setup empresa",
                                icon = Icons.Outlined.Business,
                                enabled = canSync && !eco.isLoadingErpModule,
                                onClick = onRunCompanySetup,
                                modifier = Modifier.weight(1f).testTag("erp_setup_company_btn")
                            )
                        }
                        eco.erpSetupPairs.forEach { (k, v) ->
                            ErpKvRow(k, v)
                        }
                    }
                }

                "diagnostics" -> {
                    HudPanelCard {
                        HudSectionHeader(code = "DIAGNÓSTICO", title = "Salud e integridad ERP / Dokan")
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            HudActionButton(
                                label = "Verificar integridad",
                                icon = Icons.Outlined.Shield,
                                enabled = canSync && !eco.isLoadingErpModule,
                                onClick = onFetchIntegrity,
                                modifier = Modifier.weight(1f).testTag("erp_integrity_btn")
                            )
                            HudActionButton(
                                label = "Contextos",
                                icon = Icons.Outlined.Refresh,
                                enabled = canSync && !eco.isLoadingErpModule,
                                onClick = onFetchContexts,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        eco.erpIntegrityPairs.forEach { (k, v) -> ErpKvRow(k, v) }
                        eco.erpSetupPairs.forEach { (k, v) -> ErpKvRow(k, v) }
                    }
                }

                else -> {
                    // Exact module tabs from ErpWorkbench.php
                    val tabs = selectedModule.tabs
                    if (tabs.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            tabs.forEachIndexed { idx, tabTitle ->
                                FilterChip(
                                    selected = activeModuleTab == idx,
                                    onClick = { activeModuleTab = idx },
                                    label = { Text(tabTitle, style = MaterialTheme.typography.labelSmall) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = tokens.accent.copy(alpha = 0.24f),
                                        selectedLabelColor = tokens.accentSoft
                                    )
                                )
                            }
                        }
                    }

                    HudPanelCard {
                        HudSectionHeader(
                            code = selectedModule.readCap.uppercase(),
                            title = selectedModule.description
                        )
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            HudActionButton(
                                label = "Cargar datos",
                                icon = Icons.Outlined.Refresh,
                                enabled = canSync && !eco.isLoadingErpModule,
                                onClick = { onFetchModuleDetail(selectedModule.key) },
                                modifier = Modifier.weight(1f).testTag("erp_mod_refresh_${selectedModule.key}")
                            )
                        }
                        if (selectedModule.statuses.isNotEmpty()) {
                            Text(
                                text = "Estados: ${selectedModule.statuses.joinToString(" · ")}",
                                style = MaterialTheme.typography.labelSmall,
                                color = tokens.textMuted
                            )
                        }
                    }

                    // Exact guided Versat-style actions from ErpWorkbench.php
                    if (selectedModule.actions.isNotEmpty()) {
                        HudPanelCard {
                            HudSectionHeader(
                                code = "OPERACIONES GUIADAS",
                                title = "Acciones reales de ${selectedModule.shortTitle}"
                            )
                            selectedModule.actions.forEach { act ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { activeActionForm = selectedModule.key to act }
                                        .padding(vertical = 8.dp)
                                        .testTag("erp_act_${selectedModule.key}_${act.action}"),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(act.label, style = MaterialTheme.typography.titleSmall, color = tokens.textPrimary)
                                        Text(
                                            text = "${act.action} · ${act.fields.size} campos" + if (act.isReadOnly) " (lectura)" else "",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = tokens.textMuted
                                        )
                                    }
                                    HudActionButton(
                                        label = "Abrir",
                                        icon = Icons.Outlined.PlayArrow,
                                        onClick = { activeActionForm = selectedModule.key to act }
                                    )
                                }
                                HorizontalDivider(thickness = 1.dp, color = tokens.hairline)
                            }
                        }
                    }

                    // Real backend response for this module (KPIs, rows & sections)
                    val detail = eco.erpModuleDetail?.takeIf { it.moduleKey == selectedModule.key }
                    if (detail != null) {
                        HudPanelCard {
                            HudSectionHeader(code = "DATOS DEL SERVIDOR", title = detail.summary)
                            if (detail.metrics.isNotEmpty()) {
                                detail.metrics.forEach { (k, v) -> ErpKvRow(k, v) }
                            }
                            if (detail.rows.isNotEmpty()) {
                                HorizontalDivider(thickness = 1.dp, color = tokens.hairline)
                                Text(
                                    text = "Registros (${detail.rows.size})",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = tokens.accent
                                )
                                detail.rows.take(20).forEach { row ->
                                    Text(
                                        text = row.entries.joinToString(" · ") { "${it.key}: ${it.value}" },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = tokens.textPrimary,
                                        modifier = Modifier.padding(vertical = 4.dp)
                                    )
                                    HorizontalDivider(thickness = 1.dp, color = tokens.hairline)
                                }
                            }
                            detail.sections.forEach { (secName, secRows) ->
                                if (secRows.isNotEmpty()) {
                                    Text(
                                        text = "Sección: $secName (${secRows.size})",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = tokens.accentSoft
                                    )
                                    secRows.take(10).forEach { row ->
                                        Text(
                                            text = row.entries.joinToString(" · ") { "${it.key}: ${it.value}" },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = tokens.textSecondary,
                                            modifier = Modifier.padding(vertical = 2.dp)
                                        )
                                    }
                                    HorizontalDivider(thickness = 1.dp, color = tokens.hairline)
                                }
                            }
                        }
                    }
                }
            }
        }
        // === LEVEL 2: AREA SUBSYSTEMS ===
        else if (selectedArea != null) {
            HudPanelCard {
                HudSectionHeader(code = "SUBSISTEMAS · ${selectedArea.key.uppercase()}", title = selectedArea.description)
                selectedArea.moduleKeys.forEach { modKey ->
                    val mod = BankayErpWorkbenchCatalog.moduleByKey(modKey) ?: return@forEach
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                selectedModuleKey = mod.key
                                activeModuleTab = 0
                                if (canSync && mod.key != "reports") onFetchModuleDetail(mod.key)
                            }
                            .padding(vertical = 10.dp)
                            .testTag("erp_mod_${mod.key}"),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(mod.label, style = MaterialTheme.typography.titleSmall, color = tokens.textPrimary)
                            Text(mod.description, style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary)
                            Text(
                                text = "${mod.tabs.size} pestañas · ${mod.actions.size} acciones guiadas · ${mod.readCap}",
                                style = MaterialTheme.typography.labelSmall,
                                color = tokens.accentSoft
                            )
                        }
                        HudActionButton(
                            label = "Abrir",
                            icon = Icons.Outlined.PlayArrow,
                            onClick = {
                                selectedModuleKey = mod.key
                                activeModuleTab = 0
                                if (canSync && mod.key != "reports") onFetchModuleDetail(mod.key)
                            }
                        )
                    }
                    HorizontalDivider(thickness = 1.dp, color = tokens.hairline)
                }
            }
        }
        // === LEVEL 1: 6 REAL ERP AREAS + QUICK RECEIPTS + DASHBOARD ===
        else {
            if (dashboard != null) {
                HudPanelCard {
                    HudSectionHeader(code = "RESUMEN", title = dashboard.message)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        dashboard.metrics.take(3).forEach { (k, v) ->
                            TelemetryMetricTile(label = k.uppercase(), value = v, modifier = Modifier.weight(1f))
                        }
                    }
                }
            }

            // 3 Quick Primary Documents from Bankay_Telegram_ERP_Bridge::quick_operation_schema
            HudPanelCard {
                HudSectionHeader(code = "DOCUMENTOS RÁPIDOS", title = "Captura primaria directa (Versat)")
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BankayErpWorkbenchCatalog.quickOperations.forEach { quickAct ->
                        HudActionButton(
                            label = quickAct.label,
                            icon = Icons.Outlined.ReceiptLong,
                            enabled = canSync,
                            onClick = { activeActionForm = (quickAct.targetModule ?: "finance") to quickAct },
                            modifier = Modifier.testTag("erp_quick_${quickAct.action}")
                        )
                    }
                }
            }

            // Exact 6 Areas from Bankay_Telegram_ERP_Bridge::$areas
            HudPanelCard {
                HudSectionHeader(code = "ÁREAS CONTABLES (6)", title = "Misma estructura que Web y Telegram")
                BankayErpWorkbenchCatalog.areas.forEach { area ->
                    val areaIcon = when (area.key) {
                        "treasury" -> Icons.Outlined.AccountBalance
                        "commerce" -> Icons.Outlined.ReceiptLong
                        "supply" -> Icons.Outlined.Inventory2
                        "accounting" -> Icons.Outlined.Build
                        "receivables" -> Icons.Outlined.Groups
                        else -> Icons.Outlined.Assessment
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selectedAreaKey = area.key }
                            .padding(vertical = 10.dp)
                            .testTag("erp_area_${area.key}"),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(areaIcon, contentDescription = null, modifier = Modifier.size(22.dp), tint = tokens.accent)
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(area.label, style = MaterialTheme.typography.titleSmall, color = tokens.textPrimary)
                            Text(area.description, style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary)
                            Text(
                                text = "${area.moduleKeys.size} subsistemas: ${area.moduleKeys.joinToString(", ")}",
                                style = MaterialTheme.typography.labelSmall,
                                color = tokens.textMuted
                            )
                        }
                        HudActionButton(
                            label = "Entrar",
                            icon = Icons.Outlined.PlayArrow,
                            onClick = { selectedAreaKey = area.key }
                        )
                    }
                    HorizontalDivider(thickness = 1.dp, color = tokens.hairline)
                }
            }

            // Direct shortcuts to EFE Cuba & Discovery
            HudPanelCard {
                HudSectionHeader(code = "ACCESOS DIRECTOS", title = "EFE Cuba, Discovery y Diagnóstico")
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    HudActionButton(
                        label = "EFE 5920–5927",
                        icon = Icons.Outlined.Assessment,
                        onClick = {
                            selectedAreaKey = "control"
                            selectedModuleKey = "reports"
                        },
                        modifier = Modifier.weight(1f).testTag("erp_shortcut_efe")
                    )
                    HudActionButton(
                        label = "Discovery",
                        icon = Icons.Outlined.ShoppingCart,
                        enabled = canSync && !eco.isLoadingErpModule,
                        onClick = {
                            selectedAreaKey = "control"
                            selectedModuleKey = "discovery"
                        },
                        modifier = Modifier.weight(1f).testTag("erp_shortcut_discovery")
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(72.dp))
    }
}

@Composable
private fun ErpKvRow(key: String, value: String) {
    val tokens = BankayTheme.tokens
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(key, style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary, modifier = Modifier.weight(0.45f))
        Text(value, style = MaterialTheme.typography.bodySmall, color = tokens.textPrimary, modifier = Modifier.weight(0.55f))
    }
}
