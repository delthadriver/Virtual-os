package com.example.ui.modules.erp

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.api.BankayErpWorkbenchCatalog
import com.example.ui.components.HudActionButton
import com.example.ui.components.HudPanelCard
import com.example.ui.components.HudSectionHeader
import com.example.ui.components.HudStatusPill
import com.example.ui.model.BankayEcosystemState
import com.example.ui.theme.BankayTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ErpReportsPanel(
    eco: BankayEcosystemState,
    canSync: Boolean,
    onFetchStandardReport: (String) -> Unit,
    onExportCsv: (String) -> Unit,
    onFetchEfePreview: (period: String, modelCodes: List<String>) -> Unit,
    onValidateEfeModel: (period: String, modelCode: String) -> Unit,
    onDownloadEfePdf: (period: String, modelCodes: List<String>) -> Unit,
    onDownloadEfeXml: (period: String, modelCodes: List<String>) -> Unit,
    onEmailEfePdf: (period: String, modelCodes: List<String>) -> Unit
) {
    val tokens = BankayTheme.tokens
    var tab by remember { mutableIntStateOf(0) }
    val defaultPeriod = remember { SimpleDateFormat("yyyy-MM", Locale.US).format(Date()) }
    var period by remember { mutableStateOf(defaultPeriod) }
    val selectedModels = remember {
        mutableStateListOf("5920", "5921", "5924", "5925", "5926", "5927")
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(
                Triple(0, "EFE Cuba (6)", "erp_rep_tab_efe"),
                Triple(1, "Estándar (9)", "erp_rep_tab_std"),
                Triple(2, "Auxiliares Cuba (6)", "erp_rep_tab_aux")
            ).forEach { (idx, label, tag) ->
                FilterChip(
                    selected = tab == idx,
                    onClick = { tab = idx },
                    label = { Text(label, style = MaterialTheme.typography.labelMedium) },
                    modifier = Modifier.testTag(tag),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = tokens.accent.copy(alpha = 0.22f),
                        selectedLabelColor = tokens.accentSoft
                    )
                )
            }
        }

        when (tab) {
            0 -> {
                HudPanelCard(accentBorder = true) {
                    HudSectionHeader(
                        code = "EFE 5920–5927",
                        title = "Estados Financieros Cubanos (SIGELITE)"
                    )
                    OutlinedTextField(
                        value = period,
                        onValueChange = { period = it.take(7) },
                        singleLine = true,
                        label = { Text("Período (AAAA-MM)") },
                        placeholder = { Text("2027-01") },
                        modifier = Modifier.fillMaxWidth().testTag("erp_efe_period_input")
                    )
                    Text("Modelos seleccionados:", style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        BankayErpWorkbenchCatalog.efeModels.forEach { m ->
                            val checked = m.code in selectedModels
                            FilterChip(
                                selected = checked,
                                onClick = {
                                    if (checked && selectedModels.size > 1) selectedModels.remove(m.code)
                                    else if (!checked) selectedModels.add(m.code)
                                },
                                label = { Text(m.code, style = MaterialTheme.typography.labelSmall) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = tokens.accent.copy(alpha = 0.24f),
                                    selectedLabelColor = tokens.accentSoft
                                )
                            )
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        HudActionButton(
                            label = "Vista previa",
                            icon = Icons.Outlined.Assessment,
                            enabled = canSync && !eco.isLoadingErpModule,
                            onClick = { onFetchEfePreview(period, selectedModels.toList()) },
                            modifier = Modifier.weight(1f).testTag("erp_efe_preview_btn")
                        )
                        HudActionButton(
                            label = "Validar ${selectedModels.firstOrNull() ?: "5920"}",
                            icon = Icons.Outlined.CheckCircle,
                            enabled = canSync && !eco.isLoadingErpModule,
                            onClick = { onValidateEfeModel(period, selectedModels.firstOrNull() ?: "5920") },
                            modifier = Modifier.weight(1f).testTag("erp_efe_validate_btn")
                        )
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        HudActionButton(
                            label = "PDF",
                            icon = Icons.Outlined.PictureAsPdf,
                            enabled = canSync && !eco.isLoadingErpModule,
                            onClick = { onDownloadEfePdf(period, selectedModels.toList()) },
                            modifier = Modifier.weight(1f).testTag("erp_efe_pdf_btn")
                        )
                        HudActionButton(
                            label = "XML/ZIP",
                            icon = Icons.Outlined.Code,
                            enabled = canSync && !eco.isLoadingErpModule,
                            onClick = { onDownloadEfeXml(period, selectedModels.toList()) },
                            modifier = Modifier.weight(1f).testTag("erp_efe_xml_btn")
                        )
                        HudActionButton(
                            label = "Email",
                            icon = Icons.Outlined.Email,
                            enabled = canSync && !eco.isLoadingErpModule,
                            onClick = { onEmailEfePdf(period, selectedModels.toList()) },
                            modifier = Modifier.weight(1f).testTag("erp_efe_email_btn")
                        )
                    }
                }

                if (eco.erpEfeValidation.isNotEmpty()) {
                    HudPanelCard {
                        HudSectionHeader(code = "SIGELITE XSD", title = "Resultado de validación XML/XSD")
                        eco.erpEfeValidation.forEach { (k, v) ->
                            Row(modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(k, style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary)
                                Text(v, style = MaterialTheme.typography.bodySmall, color = tokens.textPrimary)
                            }
                        }
                    }
                }

                if (eco.erpEfeModels.isNotEmpty()) {
                    eco.erpEfeModels.forEach { model ->
                        HudPanelCard {
                            HudSectionHeader(
                                code = "EFE ${model.code}",
                                title = model.title,
                                trailing = {
                                    HudStatusPill(
                                        label = if (model.mappingPending > 0) "${model.mappingPending} PEND." else "${model.rowCount} FILAS",
                                        dotColor = if (model.mappingPending > 0) tokens.statusWarning else tokens.statusActive
                                    )
                                }
                            )
                            model.sampleRows.forEach { (lbl, amt) ->
                                Row(modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(lbl, style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary, modifier = Modifier.weight(1f))
                                    Text(amt, style = MaterialTheme.typography.bodySmall, color = tokens.textPrimary)
                                }
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                HudActionButton(
                                    label = "Validar ${model.code}",
                                    icon = Icons.Outlined.CheckCircle,
                                    enabled = canSync && !eco.isLoadingErpModule,
                                    onClick = { onValidateEfeModel(period, model.code) },
                                    modifier = Modifier.weight(1f)
                                )
                                HudActionButton(
                                    label = "XML ${model.code}",
                                    icon = Icons.Outlined.Code,
                                    enabled = canSync && !eco.isLoadingErpModule,
                                    onClick = { onDownloadEfeXml(period, listOf(model.code)) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }

            1, 2 -> {
                val wantAux = tab == 2
                val reports = BankayErpWorkbenchCatalog.standardReports.filter { it.isCubanAux == wantAux }
                HudPanelCard {
                    HudSectionHeader(
                        code = if (wantAux) "AUXILIARES CUBA" else "INFORMES ESTÁNDAR",
                        title = if (wantAux) "5914-05, 5915-05, SC-3-08 y utilidades" else "Balance, Rendimiento, Mayor, Flujo y Aging"
                    )
                    reports.forEach { rep ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(rep.label, style = MaterialTheme.typography.titleSmall, color = tokens.textPrimary)
                                Text(rep.key, style = MaterialTheme.typography.labelSmall, color = tokens.textMuted)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                HudActionButton(
                                    label = "Ver",
                                    icon = Icons.Outlined.Assessment,
                                    enabled = canSync && !eco.isLoadingErpModule,
                                    onClick = { onFetchStandardReport(rep.key) },
                                    modifier = Modifier.testTag("erp_rep_view_${rep.key}")
                                )
                                HudActionButton(
                                    label = "CSV",
                                    icon = Icons.Outlined.Download,
                                    enabled = canSync && !eco.isLoadingErpModule,
                                    onClick = { onExportCsv(rep.key) },
                                    modifier = Modifier.testTag("erp_rep_csv_${rep.key}")
                                )
                            }
                        }
                        HorizontalDivider(thickness = 1.dp, color = tokens.hairline)
                    }
                }

                eco.erpLastReport?.let { rep ->
                    HudPanelCard {
                        HudSectionHeader(
                            code = rep.reportKey.uppercase(),
                            title = "${rep.label} · ${rep.period}",
                            trailing = {
                                HudStatusPill(
                                    label = if (rep.mappingPending > 0) "${rep.mappingPending} PEND." else rep.status,
                                    dotColor = if (rep.mappingPending > 0) tokens.statusWarning else tokens.statusActive
                                )
                            }
                        )
                        rep.summaryPairs.forEach { (k, v) ->
                            Row(modifier = Modifier.fillMaxWidth().padding(vertical = 1.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(k, style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary)
                                Text(v, style = MaterialTheme.typography.bodySmall, color = tokens.textPrimary)
                            }
                        }
                        if (rep.rows.isNotEmpty()) {
                            HorizontalDivider(thickness = 1.dp, color = tokens.hairline)
                            rep.rows.take(15).forEach { row ->
                                Text(
                                    text = row.entries.joinToString(" · ") { "${it.key}: ${it.value}" },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = tokens.textPrimary,
                                    modifier = Modifier.padding(vertical = 3.dp)
                                )
                                HorizontalDivider(thickness = 1.dp, color = tokens.hairline)
                            }
                        }
                    }
                }
            }
        }
    }
}
