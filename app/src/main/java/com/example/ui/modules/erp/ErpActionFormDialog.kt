package com.example.ui.modules.erp

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.api.ErpActionDef
import com.example.data.api.ErpFieldType
import com.example.ui.components.HudStatusPill
import com.example.ui.theme.BankayTheme
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.abs

private class JournalLineDraft(
    var accountCode: String = "",
    var debit: String = "",
    var credit: String = "",
    var description: String = ""
)

@Composable
fun ErpActionFormDialog(
    moduleKey: String,
    action: ErpActionDef,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onExecute: (targetModule: String, actionKey: String, payload: Map<String, Any?>) -> Unit
) {
    val tokens = BankayTheme.tokens
    val effectiveModule = action.targetModule ?: moduleKey
    val values = remember(effectiveModule, action.action) {
        mutableStateMapOf<String, String>().apply {
            action.fields.forEach { f ->
                put(f.name, f.defaultValue.ifBlank { f.options.firstOrNull().orEmpty() })
            }
        }
    }
    val journalLines = remember(effectiveModule, action.action) {
        mutableStateListOf(
            mutableStateMapOf("account_code" to "101", "debit" to "", "credit" to "", "description" to ""),
            mutableStateMapOf("account_code" to "900", "debit" to "", "credit" to "", "description" to "")
        )
    }

    val totalDebit = journalLines.sumOf { it["debit"]?.toDoubleOrNull() ?: 0.0 }
    val totalCredit = journalLines.sumOf { it["credit"]?.toDoubleOrNull() ?: 0.0 }
    val isJournalAction = action.fields.any { it.type == ErpFieldType.JOURNAL_LINES }
    val isBalanced = abs(totalDebit - totalCredit) < 0.005 && (totalDebit > 0.0 || totalCredit > 0.0)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = tokens.glassPanel,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(action.label, style = MaterialTheme.typography.titleMedium, color = tokens.textPrimary)
                Text(
                    text = "POST /workbench/action · $effectiveModule.${action.action}",
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.accent
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (action.fields.isEmpty()) {
                    Text(
                        text = "Esta operación no requiere campos adicionales. Confirma para ejecutarla directamente en el servidor ERP.",
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.textSecondary
                    )
                }

                action.fields.forEach { field ->
                    when (field.type) {
                        ErpFieldType.SELECT -> {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(field.label, style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    field.options.forEach { opt ->
                                        FilterChip(
                                            selected = values[field.name] == opt,
                                            onClick = { values[field.name] = opt },
                                            label = { Text(opt, style = MaterialTheme.typography.labelSmall) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = tokens.accent.copy(alpha = 0.24f),
                                                selectedLabelColor = tokens.accentSoft
                                            )
                                        )
                                    }
                                }
                            }
                        }

                        ErpFieldType.JOURNAL_LINES -> {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(field.label, style = MaterialTheme.typography.labelSmall, color = tokens.accentSoft)
                                    HudStatusPill(
                                        label = if (isBalanced) "CUADRADO" else "D ${"%.2f".format(totalDebit)} / C ${"%.2f".format(totalCredit)}",
                                        dotColor = if (isBalanced) tokens.statusActive else tokens.statusWarning
                                    )
                                }
                                if (field.hint.isNotBlank()) {
                                    Text(field.hint, style = MaterialTheme.typography.labelSmall, color = tokens.textMuted)
                                }
                                journalLines.forEachIndexed { idx, row ->
                                    Column(
                                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            OutlinedTextField(
                                                value = row["account_code"].orEmpty(),
                                                onValueChange = { row["account_code"] = it },
                                                singleLine = true,
                                                label = { Text("Cuenta") },
                                                placeholder = { Text("101") },
                                                modifier = Modifier.weight(1f)
                                            )
                                            OutlinedTextField(
                                                value = row["debit"].orEmpty(),
                                                onValueChange = { row["debit"] = it },
                                                singleLine = true,
                                                label = { Text("Débito") },
                                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                                modifier = Modifier.weight(1f)
                                            )
                                            OutlinedTextField(
                                                value = row["credit"].orEmpty(),
                                                onValueChange = { row["credit"] = it },
                                                singleLine = true,
                                                label = { Text("Crédito") },
                                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                                modifier = Modifier.weight(1f)
                                            )
                                            IconButton(
                                                enabled = journalLines.size > 2,
                                                onClick = { journalLines.removeAt(idx) }
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Outlined.DeleteOutline,
                                                    contentDescription = "Quitar línea",
                                                    modifier = Modifier.size(18.dp),
                                                    tint = if (journalLines.size > 2) tokens.statusWarning else tokens.textMuted
                                                )
                                            }
                                        }
                                        OutlinedTextField(
                                            value = row["description"].orEmpty(),
                                            onValueChange = { row["description"] = it },
                                            singleLine = true,
                                            label = { Text("Detalle línea #${idx + 1}") },
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                    HorizontalDivider(thickness = 1.dp, color = tokens.hairline)
                                }
                                TextButton(
                                    onClick = {
                                        journalLines.add(
                                            mutableStateMapOf(
                                                "account_code" to "",
                                                "debit" to "",
                                                "credit" to "",
                                                "description" to ""
                                            )
                                        )
                                    }
                                ) {
                                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp), tint = tokens.accent)
                                    Text(" Agregar línea contable", color = tokens.accent)
                                }
                            }
                        }

                        else -> {
                            val kb = when (field.type) {
                                ErpFieldType.NUMBER -> KeyboardType.Number
                                ErpFieldType.DECIMAL -> KeyboardType.Decimal
                                ErpFieldType.EMAIL -> KeyboardType.Email
                                else -> KeyboardType.Text
                            }
                            OutlinedTextField(
                                value = values[field.name].orEmpty(),
                                onValueChange = { values[field.name] = it },
                                singleLine = field.type != ErpFieldType.TEXTAREA,
                                minLines = if (field.type == ErpFieldType.TEXTAREA) 2 else 1,
                                label = { Text(field.label) },
                                placeholder = if (field.hint.isNotBlank()) ({ Text(field.hint) }) else null,
                                keyboardOptions = KeyboardOptions(keyboardType = kb),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("erp_field_${field.name}")
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = !isBusy && (!isJournalAction || isBalanced),
                onClick = {
                    val payload = linkedMapOf<String, Any?>()
                    payload.putAll(action.fixedParams)
                    action.fields.forEach { f ->
                        when (f.type) {
                            ErpFieldType.NUMBER -> values[f.name]?.trim()?.toIntOrNull()?.let { payload[f.name] = it }
                            ErpFieldType.DECIMAL -> values[f.name]?.trim()?.replace(',', '.')?.toDoubleOrNull()?.let { payload[f.name] = it }
                            ErpFieldType.JOURNAL_LINES -> {
                                val arr = JSONArray()
                                journalLines.forEach { row ->
                                    val code = row["account_code"].orEmpty().trim()
                                    val d = row["debit"].orEmpty().replace(',', '.').toDoubleOrNull() ?: 0.0
                                    val c = row["credit"].orEmpty().replace(',', '.').toDoubleOrNull() ?: 0.0
                                    if (code.isNotBlank() && (d > 0.0 || c > 0.0)) {
                                        arr.put(
                                            JSONObject()
                                                .put("account_code", code)
                                                .put("debit", d)
                                                .put("credit", c)
                                                .put("description", row["description"].orEmpty().trim())
                                        )
                                    }
                                }
                                payload[f.name] = arr
                            }
                            else -> values[f.name]?.trim()?.takeIf { it.isNotEmpty() }?.let { payload[f.name] = it }
                        }
                    }
                    onExecute(effectiveModule, action.action, payload)
                },
                modifier = Modifier.testTag("erp_action_execute_btn")
            ) {
                Text(if (isBusy) "Ejecutando..." else "Ejecutar", color = tokens.accent)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar", color = tokens.textSecondary)
            }
        }
    )
}
