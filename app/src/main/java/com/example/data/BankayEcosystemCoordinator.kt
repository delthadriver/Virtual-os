package com.example.data

import com.example.data.api.ApiCallResult
import com.example.data.api.BankayEcosystemRepository
import com.example.data.api.BankayErpWorkbenchCatalog
import com.example.ui.model.BankayEcosystemState
import com.example.ui.model.BankayOsUiState
import com.example.ui.model.CouncilAgentSnapshot
import com.example.ui.model.ErpContextOption
import com.example.ui.model.ErpEfeModelSnapshot
import com.example.ui.model.ErpModuleDetailSnapshot
import com.example.ui.model.ErpReportSnapshot
import com.example.ui.model.Jarvis5MissionSnapshot
import com.example.ui.model.StoreOrderSnapshot
import com.example.ui.model.StoreProductSnapshot
import com.example.ui.model.VendorSnapshot
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

class BankayEcosystemCoordinator(
    private val scope: CoroutineScope,
    private val uiState: MutableStateFlow<BankayOsUiState>,
    private val repository: BankayEcosystemRepository,
    private val nonceProvider: () -> String?,
    private val authProvider: () -> String?,
    private val onAudit: (actor: String, action: String, moduleCode: String) -> Unit,
    private val exportDirProvider: () -> File? = { null }
) {

    private fun updateEco(transform: (BankayEcosystemState) -> BankayEcosystemState) {
        uiState.update { it.copy(ecosystem = transform(it.ecosystem)) }
    }

    private fun baseUrlAndTls(): Pair<String, Boolean>? {
        val s = uiState.value.settings
        val url = s.backendBaseUrl.trim()
        return if (url.isEmpty()) null else url to s.requireTlsOnly
    }

    private fun activeCompanyId(): Int? = uiState.value.ecosystem.erpActiveContext?.companyId?.takeIf { it > 0 }
    private fun activeUnitId(): Int? = uiState.value.ecosystem.erpActiveContext?.unitId

    // --- ERP Command Center: Context, Setup, Bootstrap & Integrity ---
    fun fetchErpContexts() {
        val (url, tls) = baseUrlAndTls() ?: return
        if (!uiState.value.hasSessionCredentials) {
            updateEco { it.copy(erpError = "Inicia sesión para consultar contextos del ERP.") }
            return
        }
        updateEco { it.copy(isLoadingErpModule = true, erpError = null) }
        scope.launch {
            when (val res = repository.fetchErpContext(url, tls, nonceProvider(), authProvider())) {
                is ApiCallResult.Success -> {
                    val obj = res.data
                    val arr = obj.optJSONArray("contexts") ?: JSONArray()
                    val list = buildList {
                        for (i in 0 until arr.length()) {
                            val c = arr.optJSONObject(i) ?: continue
                            val cid = c.optInt("company_id", 0)
                            if (cid <= 0) continue
                            add(
                                ErpContextOption(
                                    companyId = cid,
                                    unitId = c.optInt("unit_id", 0),
                                    companyName = c.optString("company_name")
                                        .ifBlank { c.optString("name") }
                                        .ifBlank { "Empresa #$cid" },
                                    unitName = c.optString("unit_name")
                                        .ifBlank { c.optString("store_name") }
                                        .ifBlank { "Principal" }
                                )
                            )
                        }
                    }
                    val activeObj = obj.optJSONObject("active_context")
                    val active = activeObj?.let { ao ->
                        val cid = ao.optInt("company_id", 0)
                        if (cid > 0) {
                            ErpContextOption(
                                companyId = cid,
                                unitId = ao.optInt("unit_id", 0),
                                companyName = ao.optString("company_name")
                                    .ifBlank { list.find { it.companyId == cid }?.companyName ?: "Empresa #$cid" },
                                unitName = ao.optString("unit_name")
                                    .ifBlank { list.find { it.companyId == cid && it.unitId == ao.optInt("unit_id", 0) }?.unitName ?: "Principal" }
                            )
                        } else null
                    } ?: list.firstOrNull()
                    val setupPairs = buildList {
                        obj.optJSONObject("setup")?.let { addAll(flattenPairs(it, 10)) }
                        obj.optString("message").takeIf { it.isNotBlank() }?.let { add("estado" to it) }
                    }
                    updateEco {
                        it.copy(
                            erpContexts = list,
                            erpActiveContext = active,
                            erpSetupPairs = setupPairs,
                            isLoadingErpModule = false,
                            erpActionFeedback = obj.optString("message").ifBlank { "${list.size} contextos cargados." }
                        )
                    }
                    onAudit(uiState.value.settings.operatorAlias, "GET /bankay-erp/v1/context OK (${list.size})", "ERP-06")
                }
                is ApiCallResult.Failure -> updateEco { it.copy(isLoadingErpModule = false, erpError = res.message) }
            }
        }
    }

    fun selectErpContext(companyId: Int, unitId: Int) {
        val (url, tls) = baseUrlAndTls() ?: return
        if (!uiState.value.hasSessionCredentials) return
        updateEco { it.copy(isLoadingErpModule = true, erpError = null, erpActionFeedback = null) }
        scope.launch {
            when (val res = repository.setErpActiveContext(url, tls, nonceProvider(), authProvider(), companyId, unitId)) {
                is ApiCallResult.Success -> {
                    val chosen = uiState.value.ecosystem.erpContexts.find { it.companyId == companyId && it.unitId == unitId }
                        ?: ErpContextOption(companyId, unitId, "Empresa #$companyId", "Unidad #$unitId")
                    updateEco {
                        it.copy(
                            erpActiveContext = chosen,
                            isLoadingErpModule = false,
                            erpActionFeedback = res.data.optString("message").ifBlank { "Contexto activo guardado para Web y Telegram." }
                        )
                    }
                    onAudit(uiState.value.settings.operatorAlias, "POST /bankay-erp/v1/context/active ($companyId/$unitId)", "ERP-06")
                }
                is ApiCallResult.Failure -> updateEco { it.copy(isLoadingErpModule = false, erpError = res.message) }
            }
        }
    }

    fun runErpBootstrap(limit: Int = 80, siteCompany: Boolean = true) {
        val (url, tls) = baseUrlAndTls() ?: return
        if (!uiState.value.hasSessionCredentials) return
        updateEco { it.copy(isLoadingErpModule = true, erpError = null, erpActionFeedback = null) }
        scope.launch {
            when (val res = repository.bootstrapErp(url, tls, nonceProvider(), authProvider(), limit, activeCompanyId() ?: 0, activeUnitId() ?: 0, siteCompany)) {
                is ApiCallResult.Success -> {
                    val msg = res.data.optString("message").ifBlank { "Discovery / bootstrap completado." }
                    updateEco { it.copy(isLoadingErpModule = false, erpActionFeedback = msg, erpSetupPairs = flattenPairs(res.data, 12)) }
                    onAudit(uiState.value.settings.operatorAlias, "POST /bankay-erp/v1/bootstrap OK", "ERP-06")
                    fetchErpContexts()
                }
                is ApiCallResult.Failure -> updateEco { it.copy(isLoadingErpModule = false, erpError = res.message) }
            }
        }
    }

    fun runErpCompanySetup(currency: String = "CUP", year: Int? = null, month: Int? = null) {
        val (url, tls) = baseUrlAndTls() ?: return
        if (!uiState.value.hasSessionCredentials) return
        updateEco { it.copy(isLoadingErpModule = true, erpError = null, erpActionFeedback = null) }
        scope.launch {
            val payload = JSONObject()
                .put("site_company", true)
                .put("currency", currency.ifBlank { "CUP" })
            activeCompanyId()?.let { payload.put("company_id", it) }
            activeUnitId()?.let { payload.put("unit_id", it) }
            year?.let { payload.put("year", it) }
            month?.let { payload.put("month", it) }
            when (val res = repository.setupErpCompany(url, tls, nonceProvider(), authProvider(), payload)) {
                is ApiCallResult.Success -> {
                    val msg = res.data.optString("message").ifBlank { "Empresa configurada en el ERP." }
                    updateEco { it.copy(isLoadingErpModule = false, erpActionFeedback = msg, erpSetupPairs = flattenPairs(res.data, 12)) }
                    onAudit(uiState.value.settings.operatorAlias, "POST /bankay-erp/v1/setup/company OK", "ERP-06")
                    fetchErpContexts()
                }
                is ApiCallResult.Failure -> updateEco { it.copy(isLoadingErpModule = false, erpError = res.message) }
            }
        }
    }

    fun fetchErpIntegrity() {
        val (url, tls) = baseUrlAndTls() ?: return
        if (!uiState.value.hasSessionCredentials) return
        updateEco { it.copy(isLoadingErpModule = true, erpError = null) }
        scope.launch {
            when (val res = repository.fetchErpIntegrity(url, tls, nonceProvider(), authProvider())) {
                is ApiCallResult.Success -> {
                    val target = res.data.optJSONObject("integrity") ?: res.data
                    updateEco { it.copy(erpIntegrityPairs = flattenPairs(target, 16), isLoadingErpModule = false) }
                }
                is ApiCallResult.Failure -> updateEco { it.copy(isLoadingErpModule = false, erpError = res.message) }
            }
        }
    }

    // --- ERP Workbench module read & rich JSON action ---
    fun fetchErpModuleDetail(moduleKey: String) {
        val (url, tls) = baseUrlAndTls() ?: return
        if (!uiState.value.hasSessionCredentials) {
            updateEco { it.copy(erpActionFeedback = "Requiere sesión iniciada para leer /bankay-erp/v1/workbench/module/$moduleKey.") }
            return
        }
        if (moduleKey == "discovery") {
            runErpBootstrap()
            return
        }
        if (moduleKey == "diagnostics") {
            fetchErpIntegrity()
            return
        }
        updateEco { it.copy(isLoadingErpModule = true, erpError = null, erpActionFeedback = null) }
        scope.launch {
            val cid = activeCompanyId()
            val uid = activeUnitId()
            when (val res = repository.fetchErpModule(url, tls, nonceProvider(), authProvider(), moduleKey, cid, uid)) {
                is ApiCallResult.Success -> {
                    val obj = res.data
                    val dataObj = obj.optJSONObject("data") ?: obj
                    val metrics = buildList {
                        addAll(flattenPairs(dataObj.optJSONObject("kpis") ?: dataObj.optJSONObject("summary") ?: dataObj, 14))
                    }
                    val rows = parseRowsArray(
                        dataObj.optJSONArray("rows")
                            ?: dataObj.optJSONArray("items")
                            ?: dataObj.optJSONArray("entries")
                            ?: dataObj.optJSONArray("orders")
                            ?: dataObj.optJSONArray("accounts")
                            ?: dataObj.optJSONArray("shipments")
                            ?: dataObj.optJSONArray("runs")
                            ?: dataObj.optJSONArray("shifts")
                            ?: dataObj.optJSONArray("assets")
                            ?: dataObj.optJSONArray("suppliers")
                            ?: dataObj.optJSONArray("events")
                            ?: JSONArray()
                    )
                    val sections = mutableMapOf<String, List<Map<String, String>>>()
                    val dataKeys = dataObj.keys()
                    while (dataKeys.hasNext()) {
                        val k = dataKeys.next()
                        val arr = dataObj.optJSONArray(k)
                        if (arr != null && arr.length() > 0 && arr.optJSONObject(0) != null) {
                            sections[k] = parseRowsArray(arr)
                        }
                    }
                    val actionsArr = obj.optJSONObject("definition")?.optJSONArray("actions")
                        ?: obj.optJSONArray("actions")
                        ?: JSONArray()
                    val actions = buildList {
                        for (i in 0 until actionsArr.length()) {
                            val item = actionsArr.opt(i)
                            when (item) {
                                is JSONObject -> {
                                    val k = item.optString("action").ifBlank { item.optString("key") }.ifBlank { item.optString("id") }
                                    if (k.isNotBlank()) add(k)
                                }
                                is String -> if (item.isNotBlank()) add(item)
                            }
                        }
                    }
                    val detail = ErpModuleDetailSnapshot(
                        moduleKey = moduleKey,
                        summary = dataObj.optString("message")
                            .ifBlank { obj.optString("message") }
                            .ifBlank { dataObj.optString("status") }
                            .ifBlank { "Módulo $moduleKey sincronizado (${rows.size} filas)." },
                        metrics = metrics,
                        availableActions = actions,
                        rows = rows,
                        sections = sections
                    )
                    updateEco { it.copy(erpModuleDetail = detail, isLoadingErpModule = false) }
                    onAudit(uiState.value.settings.operatorAlias, "GET /bankay-erp/v1/workbench/module/$moduleKey OK (${rows.size} filas)", "ERP-06")
                }
                is ApiCallResult.Failure -> updateEco { it.copy(isLoadingErpModule = false, erpError = res.message) }
            }
        }
    }

    fun runErpWorkbenchPayload(moduleKey: String, actionKey: String, fields: Map<String, Any?>) {
        val (url, tls) = baseUrlAndTls() ?: return
        if (!uiState.value.hasSessionCredentials) {
            updateEco { it.copy(erpError = "Requiere sesión iniciada para ejecutar $moduleKey/$actionKey.") }
            return
        }
        updateEco { it.copy(isLoadingErpModule = true, erpError = null, erpActionFeedback = null) }
        scope.launch {
            val payload = JSONObject()
                .put("module", moduleKey)
                .put("action", actionKey)
            activeCompanyId()?.let { payload.put("company_id", it) }
            activeUnitId()?.let { payload.put("unit_id", it) }
            fields.forEach { (k, v) ->
                if (v != null && v != "") {
                    when (v) {
                        is JSONArray -> payload.put(k, v)
                        is JSONObject -> payload.put(k, v)
                        is Number -> payload.put(k, v)
                        is Boolean -> payload.put(k, v)
                        else -> payload.put(k, v.toString())
                    }
                }
            }
            when (val res = repository.runErpActionJson(url, tls, nonceProvider(), authProvider(), payload)) {
                is ApiCallResult.Success -> {
                    val resultObj = res.data.optJSONObject("result") ?: res.data
                    val msg = resultObj.optString("message")
                        .ifBlank { res.data.optString("message") }
                        .ifBlank { "Acción '$actionKey' ejecutada en $moduleKey." }
                    val extraPairs = flattenPairs(resultObj, 12)
                    updateEco {
                        it.copy(
                            isLoadingErpModule = false,
                            erpActionFeedback = msg,
                            erpFinancialPairs = if (extraPairs.isNotEmpty()) extraPairs else it.erpFinancialPairs
                        )
                    }
                    onAudit(uiState.value.settings.operatorAlias, "POST /bankay-erp/v1/workbench/action ($moduleKey/$actionKey)", "ERP-06")
                    fetchErpModuleDetail(moduleKey)
                }
                is ApiCallResult.Failure -> updateEco { it.copy(isLoadingErpModule = false, erpError = res.message) }
            }
        }
    }

    // --- 15 Standard & Cuban Auxiliary Reports ---
    fun fetchErpStandardReport(reportKey: String) {
        val (url, tls) = baseUrlAndTls() ?: return
        if (!uiState.value.hasSessionCredentials) return
        updateEco { it.copy(isLoadingErpModule = true, erpError = null) }
        scope.launch {
            when (val res = repository.fetchErpModuleRaw(url, tls, nonceProvider(), authProvider(), "reports", activeCompanyId(), activeUnitId(), 100)) {
                is ApiCallResult.Success -> {
                    val root = res.data
                    val repObj = root.optJSONObject(reportKey)
                        ?: root.optJSONObject("reports")?.optJSONObject(reportKey)
                        ?: root.optJSONObject("data")?.optJSONObject(reportKey)
                    val label = BankayErpWorkbenchCatalog.standardReports.find { it.key == reportKey }?.label ?: reportKey
                    if (repObj == null) {
                        updateEco {
                            it.copy(
                                isLoadingErpModule = false,
                                erpActionFeedback = "El informe '$label' no vino incluido en la respuesta del ERP.",
                                erpFinancialPairs = flattenPairs(root, 14)
                            )
                        }
                        return@launch
                    }
                    val period = listOf(repObj.optString("date_from"), repObj.optString("date_to"))
                        .filter { it.isNotBlank() }
                        .joinToString(" a ")
                        .ifBlank { "Período actual" }
                    val snap = ErpReportSnapshot(
                        reportKey = reportKey,
                        label = label,
                        period = period,
                        status = repObj.optString("status").ifBlank { "OK" },
                        mappingPending = repObj.optInt("mapping_pending", 0),
                        rows = parseRowsArray(repObj.optJSONArray("rows") ?: JSONArray()),
                        summaryPairs = flattenPairs(repObj, 12)
                    )
                    updateEco { it.copy(erpLastReport = snap, isLoadingErpModule = false, erpActionFeedback = "Informe '$label' cargado (${snap.rows.size} filas).") }
                    onAudit(uiState.value.settings.operatorAlias, "ERP report $reportKey OK (${snap.rows.size} filas)", "ERP-06")
                }
                is ApiCallResult.Failure -> updateEco { it.copy(isLoadingErpModule = false, erpError = res.message) }
            }
        }
    }

    fun exportErpReportCsv(reportKey: String) {
        val (url, tls) = baseUrlAndTls() ?: return
        if (!uiState.value.hasSessionCredentials) return
        updateEco { it.copy(isLoadingErpModule = true, erpError = null, erpActionFeedback = null) }
        scope.launch {
            when (val res = repository.exportErpReportCsv(url, tls, nonceProvider(), authProvider(), reportKey, activeCompanyId(), activeUnitId())) {
                is ApiCallResult.Success -> {
                    val savedPath = saveExportFile("bankay-erp-$reportKey.csv", res.data.first)
                    updateEco {
                        it.copy(
                            isLoadingErpModule = false,
                            lastExportedFilePath = savedPath,
                            erpActionFeedback = "CSV '$reportKey' descargado (${res.data.first.size} bytes)." + (savedPath?.let { p -> "\nGuardado en: $p" } ?: "")
                        )
                    }
                    onAudit(uiState.value.settings.operatorAlias, "GET /bankay-erp/v1/export ($reportKey)", "ERP-06")
                }
                is ApiCallResult.Failure -> updateEco { it.copy(isLoadingErpModule = false, erpError = res.message) }
            }
        }
    }

    // --- Cuban Financial Statements EFE 5920–5927 ---
    fun fetchEfePreview(period: String, modelCodes: List<String>) {
        val (url, tls) = baseUrlAndTls() ?: return
        if (!uiState.value.hasSessionCredentials) return
        val csv = modelCodes.ifEmpty { BankayErpWorkbenchCatalog.efeModels.map { it.code } }.joinToString(",")
        updateEco { it.copy(isLoadingErpModule = true, erpError = null, erpActionFeedback = null) }
        scope.launch {
            when (val res = repository.fetchFinancialPreview(url, tls, nonceProvider(), authProvider(), period, csv, activeCompanyId(), activeUnitId())) {
                is ApiCallResult.Success -> {
                    val report = res.data.optJSONObject("report") ?: res.data
                    val modelsObj = report.optJSONObject("models") ?: JSONObject()
                    val parsedModels = buildList {
                        val keys = modelsObj.keys()
                        while (keys.hasNext()) {
                            val code = keys.next()
                            val mo = modelsObj.optJSONObject(code) ?: continue
                            val rowsArr = mo.optJSONArray("rows") ?: JSONArray()
                            val sample = buildList {
                                for (i in 0 until minOf(rowsArr.length(), 12)) {
                                    val r = rowsArr.optJSONObject(i) ?: continue
                                    val lbl = r.optString("label").ifBlank { r.optString("concept") }.ifBlank { r.optString("row_code") }.ifBlank { "Fila $i" }
                                    val valStr = r.optString("amount").ifBlank { r.optString("current") }.ifBlank { r.optString("value") }.ifBlank { "0" }
                                    add(lbl to valStr)
                                }
                            }
                            add(
                                ErpEfeModelSnapshot(
                                    code = code,
                                    title = mo.optString("title").ifBlank { "Modelo EFE $code" },
                                    mappingPending = mo.optInt("mapping_pending", 0),
                                    rowCount = rowsArr.length(),
                                    sampleRows = sample
                                )
                            )
                        }
                    }
                    val metaPairs = flattenPairs(report.optJSONObject("metadata") ?: report, 12)
                    updateEco {
                        it.copy(
                            erpEfeModels = parsedModels,
                            erpFinancialPairs = metaPairs,
                            isLoadingErpModule = false,
                            erpActionFeedback = "EFE $period cargado (${parsedModels.size} modelos)."
                        )
                    }
                    onAudit(uiState.value.settings.operatorAlias, "GET /financial-statements/preview ($period, $csv)", "ERP-06")
                }
                is ApiCallResult.Failure -> updateEco { it.copy(isLoadingErpModule = false, erpError = res.message) }
            }
        }
    }

    fun validateEfeModel(period: String, modelCode: String) {
        val (url, tls) = baseUrlAndTls() ?: return
        if (!uiState.value.hasSessionCredentials) return
        updateEco { it.copy(isLoadingErpModule = true, erpError = null, erpActionFeedback = null) }
        scope.launch {
            val payload = JSONObject()
                .put("period", period)
                .put("model", modelCode)
                .put("models", modelCode)
            activeCompanyId()?.let { payload.put("company_id", it) }
            activeUnitId()?.let { payload.put("unit_id", it) }
            when (val res = repository.validateFinancials(url, tls, nonceProvider(), authProvider(), payload)) {
                is ApiCallResult.Success -> {
                    val vObj = res.data.optJSONObject("validation") ?: res.data
                    val pairs = flattenPairs(vObj, 14)
                    updateEco {
                        it.copy(
                            erpEfeValidation = pairs,
                            isLoadingErpModule = false,
                            erpActionFeedback = vObj.optString("message").ifBlank { "Validación XML/XSD Sigelite ($modelCode) completada." }
                        )
                    }
                    onAudit(uiState.value.settings.operatorAlias, "POST /financial-statements/validate ($modelCode)", "ERP-06")
                }
                is ApiCallResult.Failure -> updateEco { it.copy(isLoadingErpModule = false, erpError = res.message) }
            }
        }
    }

    fun downloadEfePdf(period: String, modelCodes: List<String>) {
        val (url, tls) = baseUrlAndTls() ?: return
        if (!uiState.value.hasSessionCredentials) return
        val csv = modelCodes.ifEmpty { BankayErpWorkbenchCatalog.efeModels.map { it.code } }.joinToString(",")
        updateEco { it.copy(isLoadingErpModule = true, erpError = null, erpActionFeedback = null) }
        scope.launch {
            when (val res = repository.downloadFinancialPdf(url, tls, nonceProvider(), authProvider(), period, csv, activeCompanyId(), activeUnitId())) {
                is ApiCallResult.Success -> {
                    val savedPath = saveExportFile("BANKAY-EFE-$period.pdf", res.data.first)
                    updateEco {
                        it.copy(
                            isLoadingErpModule = false,
                            lastExportedFilePath = savedPath,
                            erpActionFeedback = "PDF EFE generado (${res.data.first.size} bytes)." + (savedPath?.let { p -> "\nGuardado en: $p" } ?: "")
                        )
                    }
                    onAudit(uiState.value.settings.operatorAlias, "GET /financial-statements/pdf ($period)", "ERP-06")
                }
                is ApiCallResult.Failure -> updateEco { it.copy(isLoadingErpModule = false, erpError = res.message) }
            }
        }
    }

    fun downloadEfeXml(period: String, modelCodes: List<String>) {
        val (url, tls) = baseUrlAndTls() ?: return
        if (!uiState.value.hasSessionCredentials) return
        val csv = modelCodes.ifEmpty { BankayErpWorkbenchCatalog.efeModels.map { it.code } }.joinToString(",")
        val ext = if (modelCodes.size == 1) "xml" else "zip"
        updateEco { it.copy(isLoadingErpModule = true, erpError = null, erpActionFeedback = null) }
        scope.launch {
            when (val res = repository.downloadFinancialXml(url, tls, nonceProvider(), authProvider(), period, csv, activeCompanyId(), activeUnitId())) {
                is ApiCallResult.Success -> {
                    val savedPath = saveExportFile("BANKAY-EFE-XML-$period.$ext", res.data.first)
                    updateEco {
                        it.copy(
                            isLoadingErpModule = false,
                            lastExportedFilePath = savedPath,
                            erpActionFeedback = "XML/ZIP EFE generado (${res.data.first.size} bytes)." + (savedPath?.let { p -> "\nGuardado en: $p" } ?: "")
                        )
                    }
                    onAudit(uiState.value.settings.operatorAlias, "GET /financial-statements/xml ($period)", "ERP-06")
                }
                is ApiCallResult.Failure -> updateEco { it.copy(isLoadingErpModule = false, erpError = res.message) }
            }
        }
    }

    fun emailEfePdf(period: String, modelCodes: List<String>) {
        val (url, tls) = baseUrlAndTls() ?: return
        if (!uiState.value.hasSessionCredentials) return
        val csv = modelCodes.ifEmpty { BankayErpWorkbenchCatalog.efeModels.map { it.code } }.joinToString(",")
        updateEco { it.copy(isLoadingErpModule = true, erpError = null, erpActionFeedback = null) }
        scope.launch {
            val payload = JSONObject()
                .put("period", period)
                .put("models", csv)
            activeCompanyId()?.let { payload.put("company_id", it) }
            activeUnitId()?.let { payload.put("unit_id", it) }
            when (val res = repository.emailFinancialPdf(url, tls, nonceProvider(), authProvider(), payload)) {
                is ApiCallResult.Success -> {
                    updateEco {
                        it.copy(
                            isLoadingErpModule = false,
                            erpActionFeedback = res.data.optString("message").ifBlank { "PDF EFE enviado por correo." }
                        )
                    }
                    onAudit(uiState.value.settings.operatorAlias, "POST /financial-statements/email ($period)", "ERP-06")
                }
                is ApiCallResult.Failure -> updateEco { it.copy(isLoadingErpModule = false, erpError = res.message) }
            }
        }
    }

    private fun saveExportFile(filename: String, bytes: ByteArray): String? {
        val dir = exportDirProvider() ?: return null
        return runCatching {
            if (!dir.exists()) dir.mkdirs()
            val f = File(dir, filename.replace(Regex("[^A-Za-z0-9._-]"), "-"))
            f.writeBytes(bytes)
            f.absolutePath
        }.getOrNull()
    }

    private fun parseRowsArray(arr: JSONArray): List<Map<String, String>> = buildList {
        for (i in 0 until minOf(arr.length(), 40)) {
            val o = arr.optJSONObject(i) ?: continue
            val map = linkedMapOf<String, String>()
            val keys = o.keys()
            while (keys.hasNext() && map.size < 10) {
                val k = keys.next()
                val v = o.opt(k)
                if (v is JSONObject || v is JSONArray) continue
                val s = v?.toString().orEmpty()
                if (s.isNotBlank() && s != "null") map[k] = s.take(64)
            }
            if (map.isNotEmpty()) add(map)
        }
    }

    // --- Storefront MiniApp, Vendors & Relationships ---
    fun fetchStoreConfig() {
        val (url, tls) = baseUrlAndTls() ?: return
        updateEco { it.copy(isLoadingStore = true, storeError = null) }
        scope.launch {
            when (val res = repository.fetchMiniAppConfig(url, tls)) {
                is ApiCallResult.Success -> {
                    updateEco { it.copy(storeConfigPairs = flattenPairs(res.data, 16), isLoadingStore = false) }
                    onAudit(uiState.value.settings.operatorAlias, "GET /bankay/v1/miniapp/config OK", "STR-11")
                }
                is ApiCallResult.Failure -> updateEco { it.copy(isLoadingStore = false, storeError = res.message) }
            }
        }
    }

    fun fetchStoreProducts(search: String? = null) {
        val (url, tls) = baseUrlAndTls() ?: return
        updateEco { it.copy(isLoadingStore = true, storeError = null) }
        scope.launch {
            when (val res = repository.fetchStoreProducts(url, tls, search)) {
                is ApiCallResult.Success -> {
                    val arr = res.data.optJSONArray("products") ?: res.data.optJSONArray("items") ?: res.data.optJSONArray("rows") ?: JSONArray()
                    val list = buildList {
                        for (i in 0 until arr.length()) {
                            val o = arr.optJSONObject(i) ?: continue
                            add(
                                StoreProductSnapshot(
                                    id = o.optString("id").ifBlank { "$i" },
                                    name = o.optString("name").ifBlank { o.optString("title") }.ifBlank { "Producto" },
                                    price = o.optString("price").ifBlank { o.optString("regular_price") }.ifBlank { "—" },
                                    stockStatus = o.optString("stock_status").ifBlank { "disponible" },
                                    category = o.optString("category").ifBlank { "Tienda" }
                                )
                            )
                        }
                    }
                    updateEco { it.copy(storeProducts = list, isLoadingStore = false) }
                    onAudit(uiState.value.settings.operatorAlias, "GET /miniapp/products OK (${list.size})", "STR-11")
                }
                is ApiCallResult.Failure -> updateEco { it.copy(isLoadingStore = false, storeError = res.message) }
            }
        }
    }

    fun fetchStoreAccountAndVendors() {
        val (url, tls) = baseUrlAndTls() ?: return
        if (!uiState.value.hasSessionCredentials) {
            updateEco { it.copy(storeError = "Inicia sesión para consultar pedidos, cuenta y vendedores.") }
            return
        }
        updateEco { it.copy(isLoadingStore = true, storeError = null) }
        scope.launch {
            var err: String? = null
            when (val cfg = repository.fetchMiniAppConfig(url, tls)) {
                is ApiCallResult.Success -> updateEco { it.copy(storeConfigPairs = flattenPairs(cfg.data, 16)) }
                is ApiCallResult.Failure -> Unit
            }
            when (val me = repository.fetchStoreMe(url, tls, nonceProvider(), authProvider())) {
                is ApiCallResult.Success -> updateEco { it.copy(storeProfilePairs = flattenPairs(me.data, 14)) }
                is ApiCallResult.Failure -> err = me.message
            }
            when (val unified = repository.fetchUnifiedMe(url, tls, nonceProvider(), authProvider())) {
                is ApiCallResult.Success -> {
                    val merged = (uiState.value.ecosystem.storeProfilePairs + flattenPairs(unified.data, 10))
                        .distinctBy { it.first }
                    updateEco { it.copy(storeProfilePairs = merged) }
                }
                is ApiCallResult.Failure -> Unit
            }
            when (val ord = repository.fetchStoreOrders(url, tls, nonceProvider(), authProvider())) {
                is ApiCallResult.Success -> {
                    val arr = ord.data.optJSONArray("orders") ?: ord.data.optJSONArray("items") ?: ord.data.optJSONArray("rows") ?: JSONArray()
                    val parsed = buildList {
                        for (i in 0 until arr.length()) {
                            val o = arr.optJSONObject(i) ?: continue
                            add(
                                StoreOrderSnapshot(
                                    id = o.optString("id").ifBlank { "$i" },
                                    status = o.optString("status").ifBlank { "—" },
                                    total = o.optString("total").ifBlank { "—" },
                                    date = o.optString("date").ifBlank { o.optString("created_at") }.ifBlank { "—" }
                                )
                            )
                        }
                    }
                    updateEco { it.copy(storeOrders = parsed) }
                }
                is ApiCallResult.Failure -> if (err == null) err = ord.message
            }
            when (val vn = repository.fetchVendors(url, tls, nonceProvider(), authProvider())) {
                is ApiCallResult.Success -> {
                    val arr = vn.data.optJSONArray("vendors") ?: vn.data.optJSONArray("items") ?: vn.data.optJSONArray("rows") ?: JSONArray()
                    val parsed = buildList {
                        for (i in 0 until arr.length()) {
                            val o = arr.optJSONObject(i) ?: continue
                            add(
                                VendorSnapshot(
                                    id = o.optString("id").ifBlank { "$i" },
                                    name = o.optString("store_name").ifBlank { o.optString("name") }.ifBlank { o.optString("display_name") }.ifBlank { "Vendedor #$i" },
                                    status = o.optString("status").ifBlank { "activo" },
                                    roleLabel = o.optString("role").ifBlank { "vendor" }
                                )
                            )
                        }
                    }
                    updateEco { it.copy(vendors = parsed) }
                }
                is ApiCallResult.Failure -> if (err == null) err = vn.message
            }
            updateEco { it.copy(isLoadingStore = false, storeError = err) }
        }
    }

    fun fetchVendorRelations(vendorId: Int) {
        val (url, tls) = baseUrlAndTls() ?: return
        if (!uiState.value.hasSessionCredentials || vendorId <= 0) return
        updateEco { it.copy(isLoadingStore = true, storeError = null, storeFeedback = null) }
        scope.launch {
            when (val res = repository.fetchVendorRelations(url, tls, nonceProvider(), authProvider(), vendorId)) {
                is ApiCallResult.Success -> {
                    val arr = res.data.optJSONArray("relations") ?: res.data.optJSONArray("items") ?: res.data.optJSONArray("rows")
                    val pairs = if (arr != null && arr.length() > 0) {
                        buildList {
                            for (i in 0 until minOf(arr.length(), 25)) {
                                val o = arr.optJSONObject(i) ?: continue
                                val id = o.optString("id").ifBlank { "$i" }
                                val label = "${o.optString("relation_type").ifBlank { o.optString("type") }} · owner=${o.optString("owner_user_id")} → rel=${o.optString("related_user_id")}"
                                add("#$id" to label)
                            }
                        }
                    } else flattenPairs(res.data, 16)
                    updateEco {
                        it.copy(
                            vendorRelations = pairs,
                            isLoadingStore = false,
                            storeFeedback = "Relaciones de vendedor #$vendorId cargadas (${pairs.size})."
                        )
                    }
                    onAudit(uiState.value.settings.operatorAlias, "GET /bankay/v1/vendors/$vendorId/relations OK", "STR-11")
                }
                is ApiCallResult.Failure -> updateEco { it.copy(isLoadingStore = false, storeError = res.message) }
            }
        }
    }

    fun createRelationship(relationType: String, ownerUserId: Int, relatedUserId: Int) {
        val (url, tls) = baseUrlAndTls() ?: return
        if (!uiState.value.hasSessionCredentials) return
        updateEco { it.copy(isLoadingStore = true, storeError = null, storeFeedback = null) }
        scope.launch {
            when (val res = repository.createRelationship(url, tls, nonceProvider(), authProvider(), relationType, ownerUserId, relatedUserId)) {
                is ApiCallResult.Success -> {
                    val msg = res.data.optString("message").ifBlank { "Relación '$relationType' creada ($ownerUserId → $relatedUserId)." }
                    updateEco { it.copy(isLoadingStore = false, storeFeedback = msg) }
                    onAudit(uiState.value.settings.operatorAlias, "POST /bankay/v1/relationships ($relationType)", "STR-11")
                    fetchVendorRelations(ownerUserId)
                }
                is ApiCallResult.Failure -> updateEco { it.copy(isLoadingStore = false, storeError = res.message) }
            }
        }
    }

    fun deleteRelationship(relationshipId: Int, refreshVendorId: Int? = null) {
        val (url, tls) = baseUrlAndTls() ?: return
        if (!uiState.value.hasSessionCredentials || relationshipId <= 0) return
        updateEco { it.copy(isLoadingStore = true, storeError = null, storeFeedback = null) }
        scope.launch {
            when (val res = repository.deleteRelationship(url, tls, nonceProvider(), authProvider(), relationshipId)) {
                is ApiCallResult.Success -> {
                    val msg = res.data.optString("message").ifBlank { "Relación #$relationshipId eliminada." }
                    updateEco { it.copy(isLoadingStore = false, storeFeedback = msg) }
                    onAudit(uiState.value.settings.operatorAlias, "DELETE /bankay/v1/relationships/$relationshipId", "STR-11")
                    if (refreshVendorId != null && refreshVendorId > 0) fetchVendorRelations(refreshVendorId)
                }
                is ApiCallResult.Failure -> updateEco { it.copy(isLoadingStore = false, storeError = res.message) }
            }
        }
    }

    // --- Delivery Unified, Commercial Fee Negotiation & Driver Tracking (VERIFIED) ---
    fun fetchDeliveryData() {
        val (url, tls) = baseUrlAndTls() ?: return
        if (!uiState.value.hasSessionCredentials) {
            updateEco { it.copy(deliveryError = "Inicia sesión para consultar tu perfil de Delivery Unified.") }
            return
        }
        updateEco { it.copy(isLoadingDelivery = true, deliveryError = null) }
        scope.launch {
            when (val prof = repository.fetchDeliveryProfile(url, tls, nonceProvider(), authProvider())) {
                is ApiCallResult.Success -> {
                    updateEco {
                        it.copy(
                            deliveryProfilePairs = flattenPairs(prof.data, 18),
                            isLoadingDelivery = false,
                            deliveryFeedback = "Perfil de reparto actualizado."
                        )
                    }
                    onAudit(uiState.value.settings.operatorAlias, "GET /bankay/v1/delivery/profile OK", "DLV-12")
                }
                is ApiCallResult.Failure -> updateEco { it.copy(isLoadingDelivery = false, deliveryError = prof.message) }
            }
        }
    }

    fun fetchDeliveryFeeContext(orderId: Int, feeToken: String) {
        val (url, tls) = baseUrlAndTls() ?: return
        if (!uiState.value.hasSessionCredentials || orderId <= 0 || feeToken.isBlank()) return
        updateEco { it.copy(isLoadingDelivery = true, deliveryError = null, deliveryFeedback = null) }
        scope.launch {
            when (val res = repository.fetchDeliveryFeeContext(url, tls, nonceProvider(), authProvider(), orderId, feeToken)) {
                is ApiCallResult.Success -> {
                    updateEco {
                        it.copy(
                            deliveryFeeContextPairs = flattenPairs(res.data, 18),
                            isLoadingDelivery = false,
                            deliveryFeedback = "Contexto de tarifa cargado para pedido #$orderId."
                        )
                    }
                    onAudit(uiState.value.settings.operatorAlias, "GET /bankay-delivery/v1/fee-context ($orderId)", "DLV-12")
                }
                is ApiCallResult.Failure -> updateEco { it.copy(isLoadingDelivery = false, deliveryError = res.message) }
            }
        }
    }

    fun submitDeliveryFeeOffer(orderId: Int, feeToken: String, party: String, amount: Double?, cancel: Boolean = false) {
        val (url, tls) = baseUrlAndTls() ?: return
        if (!uiState.value.hasSessionCredentials || orderId <= 0 || feeToken.isBlank()) return
        updateEco { it.copy(isLoadingDelivery = true, deliveryFeedback = null, deliveryError = null) }
        scope.launch {
            when (val res = repository.submitDeliveryFeeOffer(url, tls, nonceProvider(), authProvider(), orderId, feeToken, party, amount, cancel)) {
                is ApiCallResult.Success -> {
                    val msg = res.data.optString("message").ifBlank {
                        if (cancel) "Oferta de tarifa cancelada para #$orderId." else "Oferta ($party) enviada para #$orderId."
                    }
                    updateEco {
                        it.copy(
                            isLoadingDelivery = false,
                            deliveryFeedback = msg,
                            deliveryFeeContextPairs = flattenPairs(res.data, 18).ifEmpty { it.deliveryFeeContextPairs }
                        )
                    }
                    onAudit(uiState.value.settings.operatorAlias, "POST /bankay-delivery/v1/fee-offer ($orderId/$party)", "DLV-12")
                }
                is ApiCallResult.Failure -> updateEco { it.copy(isLoadingDelivery = false, deliveryError = res.message) }
            }
        }
    }

    fun decideDeliveryFee(orderId: Int, feeToken: String, decision: String) {
        val (url, tls) = baseUrlAndTls() ?: return
        if (!uiState.value.hasSessionCredentials || orderId <= 0 || feeToken.isBlank()) return
        updateEco { it.copy(isLoadingDelivery = true, deliveryFeedback = null, deliveryError = null) }
        scope.launch {
            when (val res = repository.decideDeliveryFee(url, tls, nonceProvider(), authProvider(), orderId, feeToken, decision)) {
                is ApiCallResult.Success -> {
                    val msg = res.data.optString("message").ifBlank { "Decisión '$decision' aplicada en #$orderId." }
                    updateEco { it.copy(isLoadingDelivery = false, deliveryFeedback = msg) }
                    onAudit(uiState.value.settings.operatorAlias, "POST /bankay-delivery/v1/fee-decide ($orderId/$decision)", "DLV-12")
                }
                is ApiCallResult.Failure -> updateEco { it.copy(isLoadingDelivery = false, deliveryError = res.message) }
            }
        }
    }

    fun releaseDeliveryFee(orderId: Int, feeToken: String) {
        val (url, tls) = baseUrlAndTls() ?: return
        if (!uiState.value.hasSessionCredentials || orderId <= 0 || feeToken.isBlank()) return
        updateEco { it.copy(isLoadingDelivery = true, deliveryFeedback = null, deliveryError = null) }
        scope.launch {
            when (val res = repository.releaseDeliveryFee(url, tls, nonceProvider(), authProvider(), orderId, feeToken)) {
                is ApiCallResult.Success -> {
                    val msg = res.data.optString("message").ifBlank { "Tarifa liberada para #$orderId." }
                    updateEco { it.copy(isLoadingDelivery = false, deliveryFeedback = msg) }
                    onAudit(uiState.value.settings.operatorAlias, "POST /bankay-delivery/v1/fee-release ($orderId)", "DLV-12")
                }
                is ApiCallResult.Failure -> updateEco { it.copy(isLoadingDelivery = false, deliveryError = res.message) }
            }
        }
    }

    fun setDriverLocation(driverEmail: String, latitude: Double, longitude: Double, speed: Double) {
        val (url, tls) = baseUrlAndTls() ?: return
        if (!uiState.value.hasSessionCredentials || driverEmail.isBlank()) return
        updateEco { it.copy(isLoadingDelivery = true, deliveryError = null, deliveryTrackingFeedback = null) }
        scope.launch {
            when (val res = repository.setDriverLocation(url, tls, nonceProvider(), authProvider(), driverEmail, latitude, longitude, speed)) {
                is ApiCallResult.Success -> {
                    val msg = res.data.optString("message").ifBlank { "Ubicación GPS enviada ($latitude, $longitude · $speed km/h)." }
                    updateEco { it.copy(isLoadingDelivery = false, deliveryTrackingFeedback = msg) }
                    onAudit(uiState.value.settings.operatorAlias, "POST /set_driver_location OK", "DLV-12")
                }
                is ApiCallResult.Failure -> updateEco { it.copy(isLoadingDelivery = false, deliveryError = res.message) }
            }
        }
    }

    fun setTrackMeStatus(driverEmail: String, trackMeStatus: Boolean) {
        val (url, tls) = baseUrlAndTls() ?: return
        if (!uiState.value.hasSessionCredentials || driverEmail.isBlank()) return
        updateEco { it.copy(isLoadingDelivery = true, deliveryError = null, deliveryTrackingFeedback = null) }
        scope.launch {
            when (val res = repository.setTrackMeStatus(url, tls, nonceProvider(), authProvider(), driverEmail, trackMeStatus)) {
                is ApiCallResult.Success -> {
                    val msg = res.data.optString("message").ifBlank {
                        "Rastreo GPS ${if (trackMeStatus) "ACTIVADO" else "PAUSADO"} para $driverEmail."
                    }
                    updateEco { it.copy(isLoadingDelivery = false, deliveryTrackingFeedback = msg) }
                    onAudit(uiState.value.settings.operatorAlias, "POST /set_track_me_status ($trackMeStatus)", "DLV-12")
                }
                is ApiCallResult.Failure -> updateEco { it.copy(isLoadingDelivery = false, deliveryError = res.message) }
            }
        }
    }

    // --- JARVIS5 Missions, Capabilities, Chat, Receipts & Self-Repair ---
    fun fetchJarvis5Ops() {
        val (url, tls) = baseUrlAndTls() ?: return
        if (!uiState.value.hasSessionCredentials) {
            updateEco { it.copy(opsError = "Inicia sesión para consultar JARVIS5, Consejo y Site Intelligence.") }
            return
        }
        updateEco { it.copy(isLoadingOps = true, opsError = null) }
        scope.launch {
            var err: String? = null
            when (val h = repository.fetchJarvis5Health(url, tls, nonceProvider(), authProvider())) {
                is ApiCallResult.Success -> updateEco { it.copy(jarvis5HealthPairs = flattenPairs(h.data, 12)) }
                is ApiCallResult.Failure -> err = h.message
            }
            when (val cap = repository.fetchJarvis5Capabilities(url, tls, nonceProvider(), authProvider())) {
                is ApiCallResult.Success -> {
                    val arr = cap.data.optJSONArray("capabilities") ?: cap.data.optJSONArray("items") ?: JSONArray()
                    val caps = buildList<String> {
                        for (i in 0 until minOf(arr.length(), 40)) {
                            val item = arr.opt(i)
                            when (item) {
                                is JSONObject -> {
                                    val k = item.optString("id").ifBlank { item.optString("capability") }.ifBlank { item.optString("name") }
                                    if (k.isNotBlank()) add(k)
                                }
                                is String -> if (item.isNotBlank()) add(item)
                            }
                        }
                    }
                    updateEco { it.copy(jarvis5Capabilities = caps) }
                }
                is ApiCallResult.Failure -> Unit
            }
            when (val m = repository.fetchJarvis5Missions(url, tls, nonceProvider(), authProvider())) {
                is ApiCallResult.Success -> {
                    val arr = m.data.optJSONArray("missions") ?: m.data.optJSONArray("items") ?: m.data.optJSONArray("rows") ?: JSONArray()
                    val list = buildList {
                        for (i in 0 until arr.length()) {
                            val o = arr.optJSONObject(i) ?: continue
                            add(
                                Jarvis5MissionSnapshot(
                                    id = o.optString("id").ifBlank { o.optString("mission_id") },
                                    title = o.optString("title").ifBlank { o.optString("goal") }.ifBlank { o.optString("message") }.ifBlank { "Misión #$i" },
                                    status = o.optString("status").ifBlank { "planned" },
                                    risk = o.optString("risk").ifBlank { "low" }
                                )
                            )
                        }
                    }
                    updateEco { it.copy(jarvis5Missions = list) }
                }
                is ApiCallResult.Failure -> if (err == null) err = m.message
            }
            when (val ev = repository.fetchJarvis5Events(url, tls, nonceProvider(), authProvider())) {
                is ApiCallResult.Success -> {
                    val arr = ev.data.optJSONArray("events") ?: ev.data.optJSONArray("items") ?: JSONArray()
                    val lines = buildList<String> {
                        for (i in 0 until minOf(arr.length(), 15)) {
                            val o = arr.optJSONObject(i)
                            add(o?.optString("message")?.ifBlank { o.optString("event") } ?: arr.optString(i))
                        }
                    }
                    updateEco { it.copy(jarvis5Events = lines) }
                }
                is ApiCallResult.Failure -> Unit
            }
            updateEco { it.copy(isLoadingOps = false, opsError = err) }
        }
    }

    fun planJarvis5Mission(message: String) {
        val (url, tls) = baseUrlAndTls() ?: return
        if (!uiState.value.hasSessionCredentials || message.isBlank()) return
        updateEco { it.copy(isLoadingOps = true, opsFeedback = null, opsError = null) }
        scope.launch {
            when (val res = repository.planJarvis5Mission(url, tls, nonceProvider(), authProvider(), message)) {
                is ApiCallResult.Success -> {
                    val mid = res.data.optString("mission_id").ifBlank { res.data.optString("id") }
                    updateEco { it.copy(isLoadingOps = false, opsFeedback = "Misión planificada: ${mid.ifBlank { "OK" }}") }
                    onAudit(uiState.value.settings.operatorAlias, "POST /jarvis5/missions/plan OK", "OPS-13")
                    fetchJarvis5Ops()
                }
                is ApiCallResult.Failure -> updateEco { it.copy(isLoadingOps = false, opsError = res.message) }
            }
        }
    }

    fun approveJarvis5Mission(missionId: String) {
        val (url, tls) = baseUrlAndTls() ?: return
        if (!uiState.value.hasSessionCredentials) return
        updateEco { it.copy(isLoadingOps = true, opsFeedback = null, opsError = null) }
        scope.launch {
            when (val res = repository.approveJarvis5Mission(url, tls, nonceProvider(), authProvider(), missionId)) {
                is ApiCallResult.Success -> {
                    updateEco { it.copy(isLoadingOps = false, opsFeedback = "Misión $missionId aprobada.") }
                    fetchJarvis5Ops()
                }
                is ApiCallResult.Failure -> updateEco { it.copy(isLoadingOps = false, opsError = res.message) }
            }
        }
    }

    fun executeJarvis5Mission(missionId: String) {
        val (url, tls) = baseUrlAndTls() ?: return
        if (!uiState.value.hasSessionCredentials) return
        updateEco { it.copy(isLoadingOps = true, opsFeedback = null, opsError = null) }
        scope.launch {
            when (val res = repository.executeJarvis5Mission(url, tls, nonceProvider(), authProvider(), missionId)) {
                is ApiCallResult.Success -> {
                    updateEco { it.copy(isLoadingOps = false, opsFeedback = res.data.optString("message").ifBlank { "Misión $missionId ejecutada." }) }
                    fetchJarvis5Ops()
                }
                is ApiCallResult.Failure -> updateEco { it.copy(isLoadingOps = false, opsError = res.message) }
            }
        }
    }

    fun stopJarvis5Mission(missionId: String) {
        val (url, tls) = baseUrlAndTls() ?: return
        if (!uiState.value.hasSessionCredentials) return
        updateEco { it.copy(isLoadingOps = true, opsFeedback = null, opsError = null) }
        scope.launch {
            when (val res = repository.stopJarvis5Mission(url, tls, nonceProvider(), authProvider(), missionId)) {
                is ApiCallResult.Success -> {
                    updateEco { it.copy(isLoadingOps = false, opsFeedback = res.data.optString("message").ifBlank { "Misión $missionId detenida." }) }
                    onAudit(uiState.value.settings.operatorAlias, "POST /jarvis5/missions/$missionId/stop", "OPS-13")
                    fetchJarvis5Ops()
                }
                is ApiCallResult.Failure -> updateEco { it.copy(isLoadingOps = false, opsError = res.message) }
            }
        }
    }

    fun chatJarvis5(message: String) {
        val (url, tls) = baseUrlAndTls() ?: return
        if (!uiState.value.hasSessionCredentials || message.isBlank()) return
        updateEco { it.copy(isLoadingOps = true, jarvis5ChatReply = null, opsError = null) }
        scope.launch {
            when (val res = repository.chatJarvis5(url, tls, nonceProvider(), authProvider(), message)) {
                is ApiCallResult.Success -> {
                    val reply = res.data.optString("reply").ifBlank { res.data.optString("answer") }.ifBlank { res.data.optString("message") }.ifBlank { res.data.toString().take(420) }
                    updateEco { it.copy(isLoadingOps = false, jarvis5ChatReply = reply) }
                    onAudit(uiState.value.settings.operatorAlias, "POST /jarvis5/chat OK", "OPS-13")
                }
                is ApiCallResult.Failure -> updateEco { it.copy(isLoadingOps = false, opsError = res.message) }
            }
        }
    }

    fun fetchJarvis5Receipt(receiptId: String) {
        val (url, tls) = baseUrlAndTls() ?: return
        if (!uiState.value.hasSessionCredentials || receiptId.isBlank()) return
        updateEco { it.copy(isLoadingOps = true, opsError = null) }
        scope.launch {
            when (val res = repository.fetchJarvis5Receipt(url, tls, nonceProvider(), authProvider(), receiptId)) {
                is ApiCallResult.Success -> {
                    updateEco { it.copy(isLoadingOps = false, jarvis5ReceiptPairs = flattenPairs(res.data, 16), opsFeedback = "Recibo $receiptId cargado.") }
                }
                is ApiCallResult.Failure -> updateEco { it.copy(isLoadingOps = false, opsError = res.message) }
            }
        }
    }

    fun diagnoseJarvis5Repair() {
        val (url, tls) = baseUrlAndTls() ?: return
        if (!uiState.value.hasSessionCredentials) return
        updateEco { it.copy(isLoadingOps = true, opsError = null) }
        scope.launch {
            when (val res = repository.diagnoseJarvis5Repair(url, tls, nonceProvider(), authProvider())) {
                is ApiCallResult.Success -> {
                    updateEco { it.copy(isLoadingOps = false, jarvis5RepairSummary = res.data.optString("summary").ifBlank { res.data.toString().take(420) }) }
                }
                is ApiCallResult.Failure -> updateEco { it.copy(isLoadingOps = false, opsError = res.message) }
            }
        }
    }

    fun applyJarvis5Repair(kind: String) {
        val (url, tls) = baseUrlAndTls() ?: return
        if (!uiState.value.hasSessionCredentials || kind.isBlank()) return
        updateEco { it.copy(isLoadingOps = true, opsError = null, opsFeedback = null) }
        scope.launch {
            when (val res = repository.applyJarvis5Repair(url, tls, nonceProvider(), authProvider(), kind)) {
                is ApiCallResult.Success -> {
                    updateEco { it.copy(isLoadingOps = false, opsFeedback = res.data.optString("message").ifBlank { "Reparación '$kind' aplicada." }) }
                    onAudit(uiState.value.settings.operatorAlias, "POST /jarvis5/repair/apply ($kind)", "OPS-13")
                }
                is ApiCallResult.Failure -> updateEco { it.copy(isLoadingOps = false, opsError = res.message) }
            }
        }
    }

    fun rollbackJarvis5Repair(backupId: String) {
        val (url, tls) = baseUrlAndTls() ?: return
        if (!uiState.value.hasSessionCredentials || backupId.isBlank()) return
        updateEco { it.copy(isLoadingOps = true, opsError = null, opsFeedback = null) }
        scope.launch {
            when (val res = repository.rollbackJarvis5Repair(url, tls, nonceProvider(), authProvider(), backupId)) {
                is ApiCallResult.Success -> {
                    updateEco { it.copy(isLoadingOps = false, opsFeedback = res.data.optString("message").ifBlank { "Rollback '$backupId' completado." }) }
                    onAudit(uiState.value.settings.operatorAlias, "POST /jarvis5/repair/rollback ($backupId)", "OPS-13")
                }
                is ApiCallResult.Failure -> updateEco { it.copy(isLoadingOps = false, opsError = res.message) }
            }
        }
    }

    // --- Agent Council ---
    fun fetchCouncilAgents() {
        val (url, tls) = baseUrlAndTls() ?: return
        if (!uiState.value.hasSessionCredentials) return
        updateEco { it.copy(isLoadingOps = true, opsError = null) }
        scope.launch {
            var err: String? = null
            when (val res = repository.fetchCouncilAgents(url, tls, nonceProvider(), authProvider())) {
                is ApiCallResult.Success -> {
                    val arr = res.data.optJSONArray("agents") ?: res.data.optJSONArray("items") ?: JSONArray()
                    val agents = buildList {
                        for (i in 0 until arr.length()) {
                            val o = arr.optJSONObject(i) ?: continue
                            add(
                                CouncilAgentSnapshot(
                                    id = o.optString("id").ifBlank { "agent-$i" },
                                    label = o.optString("label").ifBlank { o.optString("name") }.ifBlank { o.optString("id") },
                                    domain = o.optString("domain").ifBlank { "general" },
                                    status = o.optString("status").ifBlank { "active" }
                                )
                            )
                        }
                    }
                    updateEco { it.copy(councilAgents = agents) }
                }
                is ApiCallResult.Failure -> err = res.message
            }
            when (val cfg = repository.fetchCouncilConfig(url, tls, nonceProvider(), authProvider())) {
                is ApiCallResult.Success -> updateEco { it.copy(councilConfigPairs = flattenPairs(cfg.data, 12)) }
                is ApiCallResult.Failure -> Unit
            }
            when (val st = repository.fetchCouncilStatus(url, tls, nonceProvider(), authProvider())) {
                is ApiCallResult.Success -> {
                    val merged = (uiState.value.ecosystem.councilConfigPairs + flattenPairs(st.data, 10)).distinctBy { it.first }
                    updateEco { it.copy(councilConfigPairs = merged) }
                }
                is ApiCallResult.Failure -> Unit
            }
            updateEco { it.copy(isLoadingOps = false, opsError = err) }
        }
    }

    fun askCouncil(text: String) {
        val (url, tls) = baseUrlAndTls() ?: return
        if (!uiState.value.hasSessionCredentials || text.isBlank()) return
        updateEco { it.copy(isLoadingOps = true, councilReply = null, opsError = null) }
        scope.launch {
            when (val res = repository.askCouncil(url, tls, nonceProvider(), authProvider(), text)) {
                is ApiCallResult.Success -> {
                    val msg = res.data.optString("reply").ifBlank { res.data.optString("answer") }.ifBlank { res.data.toString().take(480) }
                    updateEco { it.copy(isLoadingOps = false, councilReply = msg) }
                }
                is ApiCallResult.Failure -> updateEco { it.copy(isLoadingOps = false, opsError = res.message) }
            }
        }
    }

    // --- Site Intelligence ---
    fun fetchSiteIntelligence(scan: Boolean = false) {
        val (url, tls) = baseUrlAndTls() ?: return
        if (!uiState.value.hasSessionCredentials) return
        updateEco { it.copy(isLoadingOps = true, opsError = null) }
        scope.launch {
            val res = if (scan) repository.scanSiteIntelligence(url, tls, nonceProvider(), authProvider())
            else repository.fetchSiteIntelligence(url, tls, nonceProvider(), authProvider())
            when (res) {
                is ApiCallResult.Success -> updateEco { it.copy(siteIntelPairs = flattenPairs(res.data, 14), isLoadingOps = false) }
                is ApiCallResult.Failure -> updateEco { it.copy(isLoadingOps = false, opsError = res.message) }
            }
        }
    }

    // --- Channels, Access Area, Link Code & Telegram Bot Network ---
    fun fetchChannelParityAndAccess() {
        val (url, tls) = baseUrlAndTls() ?: return
        if (!uiState.value.hasSessionCredentials) return
        updateEco { it.copy(isLoadingOps = true, opsError = null) }
        scope.launch {
            when (val cp = repository.fetchChannelParity(url, tls, nonceProvider(), authProvider())) {
                is ApiCallResult.Success -> updateEco { it.copy(channelParityPairs = flattenPairs(cp.data, 14)) }
                is ApiCallResult.Failure -> Unit
            }
            when (val aa = repository.fetchAccessAreaPanels(url, tls, nonceProvider(), authProvider())) {
                is ApiCallResult.Success -> updateEco { it.copy(accessPanels = flattenPairs(aa.data, 14)) }
                is ApiCallResult.Failure -> Unit
            }
            when (val bn = repository.fetchTelegramBotNetwork(url, tls, nonceProvider(), authProvider())) {
                is ApiCallResult.Success -> updateEco { it.copy(botNetworkPairs = flattenPairs(bn.data, 14)) }
                is ApiCallResult.Failure -> Unit
            }
            updateEco { it.copy(isLoadingOps = false) }
        }
    }

    fun createChannelLinkCode(channel: String = "telegram") {
        val (url, tls) = baseUrlAndTls() ?: return
        if (!uiState.value.hasSessionCredentials) return
        updateEco { it.copy(isLoadingOps = true, opsError = null, channelLinkCode = null) }
        scope.launch {
            when (val res = repository.createChannelLinkCode(url, tls, nonceProvider(), authProvider(), channel)) {
                is ApiCallResult.Success -> {
                    val code = res.data.optString("code")
                        .ifBlank { res.data.optString("link_code") }
                        .ifBlank { res.data.toString().take(120) }
                    updateEco { it.copy(isLoadingOps = false, channelLinkCode = code, opsFeedback = "Código generado para $channel.") }
                    onAudit(uiState.value.settings.operatorAlias, "POST /bankay/v1/channel/link-code ($channel)", "OPS-13")
                }
                is ApiCallResult.Failure -> updateEco { it.copy(isLoadingOps = false, opsError = res.message) }
            }
        }
    }

    // --- Admin Backend Bridge v1, System Contract, Auto-Wire & Unified Contract (VERIFIED) ---
    fun fetchAdminAndSystemDiagnostics() {
        val (url, tls) = baseUrlAndTls() ?: return
        if (!uiState.value.hasSessionCredentials) return
        updateEco { it.copy(isLoadingAdminV2 = true, adminV2Error = null) }
        scope.launch {
            var pairs = listOf<Pair<String, String>>()
            var autoPairs = listOf<Pair<String, String>>()
            var unifiedPairs = listOf<Pair<String, String>>()
            var catalogPairs = listOf<Pair<String, String>>()
            var err: String? = null

            when (val h = repository.fetchAdminBackendHealth(url, tls, nonceProvider(), authProvider())) {
                is ApiCallResult.Success -> pairs = pairs + flattenPairs(h.data, 10)
                is ApiCallResult.Failure -> err = h.message
            }
            when (val pr = repository.fetchAdminBackendProfile(url, tls, nonceProvider(), authProvider())) {
                is ApiCallResult.Success -> pairs = pairs + flattenPairs(pr.data, 10)
                is ApiCallResult.Failure -> Unit
            }
            when (val sc = repository.fetchSystemContract(url, tls, nonceProvider(), authProvider())) {
                is ApiCallResult.Success -> pairs = pairs + flattenPairs(sc.data, 10)
                is ApiCallResult.Failure -> Unit
            }
            when (val sd = repository.fetchSystemDiagnostics(url, tls, nonceProvider(), authProvider())) {
                is ApiCallResult.Success -> pairs = pairs + flattenPairs(sd.data, 10)
                is ApiCallResult.Failure -> Unit
            }
            when (val aw = repository.fetchAutoWireStatus(url, tls, nonceProvider(), authProvider())) {
                is ApiCallResult.Success -> autoPairs = autoPairs + flattenPairs(aw.data, 12)
                is ApiCallResult.Failure -> Unit
            }
            when (val awa = repository.fetchAutoWireAbilities(url, tls, nonceProvider(), authProvider())) {
                is ApiCallResult.Success -> {
                    val arr = awa.data.optJSONArray("abilities") ?: awa.data.optJSONArray("items")
                    if (arr != null && arr.length() > 0) {
                        autoPairs = autoPairs + ("abilities_count" to arr.length().toString())
                    } else autoPairs = autoPairs + flattenPairs(awa.data, 8)
                }
                is ApiCallResult.Failure -> Unit
            }
            when (val ucs = repository.fetchUnifiedContractStatus(url, tls, nonceProvider(), authProvider())) {
                is ApiCallResult.Success -> unifiedPairs = unifiedPairs + flattenPairs(ucs.data, 12)
                is ApiCallResult.Failure -> Unit
            }
            when (val ucc = repository.fetchUnifiedContractCatalog(url, tls, nonceProvider(), authProvider())) {
                is ApiCallResult.Success -> {
                    val arr = ucc.data.optJSONArray("capabilities") ?: ucc.data.optJSONArray("items") ?: JSONArray()
                    catalogPairs = buildList {
                        for (i in 0 until minOf(arr.length(), 40)) {
                            val o = arr.optJSONObject(i)
                            if (o != null) {
                                val name = o.optString("capability").ifBlank { o.optString("id") }.ifBlank { o.optString("name") }
                                val desc = o.optString("area").ifBlank { o.optString("scope") }.ifBlank { o.optString("status").ifBlank { "activo" } }
                                if (name.isNotBlank()) add(name to desc)
                            } else {
                                val s = arr.optString(i)
                                if (s.isNotBlank()) add(s to "disponible")
                            }
                        }
                    }
                    if (catalogPairs.isEmpty()) unifiedPairs = unifiedPairs + flattenPairs(ucc.data, 10)
                }
                is ApiCallResult.Failure -> Unit
            }
            updateEco {
                it.copy(
                    adminV2Pairs = pairs.distinctBy { p -> p.first },
                    adminV2Plugins = catalogPairs,
                    autoWirePairs = autoPairs.distinctBy { p -> p.first },
                    unifiedContractPairs = unifiedPairs.distinctBy { p -> p.first },
                    adminV2Error = err,
                    isLoadingAdminV2 = false
                )
            }
            onAudit(uiState.value.settings.operatorAlias, "Admin v1 + System + Auto-Wire + Unified Contract OK", "OPS-13")
        }
    }

    fun dispatchUnifiedContract(capability: String, rawInputJson: String = "{}") {
        val (url, tls) = baseUrlAndTls() ?: return
        if (!uiState.value.hasSessionCredentials || capability.isBlank()) return
        updateEco { it.copy(isLoadingAdminV2 = true, adminV2Error = null, opsFeedback = null) }
        scope.launch {
            val inputObj = runCatching {
                val trimmed = rawInputJson.trim()
                if (trimmed.startsWith("{")) JSONObject(trimmed) else JSONObject()
            }.getOrDefault(JSONObject())
            when (val res = repository.dispatchUnifiedContract(url, tls, nonceProvider(), authProvider(), capability, inputObj)) {
                is ApiCallResult.Success -> {
                    val msg = res.data.optString("message").ifBlank { res.data.toString().take(320) }
                    updateEco {
                        it.copy(
                            isLoadingAdminV2 = false,
                            opsFeedback = "Dispatch '$capability': $msg",
                            unifiedContractPairs = flattenPairs(res.data, 12).ifEmpty { it.unifiedContractPairs }
                        )
                    }
                    onAudit(uiState.value.settings.operatorAlias, "POST /unified-contract/dispatch ($capability)", "OPS-13")
                }
                is ApiCallResult.Failure -> updateEco { it.copy(isLoadingAdminV2 = false, adminV2Error = res.message) }
            }
        }
    }

    // --- Arcade & AI Content Orchestrator ---
    fun fetchArcadeAndAiContent() {
        val (url, tls) = baseUrlAndTls() ?: return
        updateEco { it.copy(isLoadingOps = true, opsError = null) }
        scope.launch {
            when (val ag = repository.fetchArcadeGames(url, tls)) {
                is ApiCallResult.Success -> {
                    val arr = ag.data.optJSONArray("games") ?: ag.data.optJSONArray("items") ?: JSONArray()
                    val games = buildList {
                        for (i in 0 until minOf(arr.length(), 30)) {
                            val o = arr.optJSONObject(i) ?: continue
                            val name = o.optString("title").ifBlank { o.optString("name") }.ifBlank { o.optString("id") }
                            val info = o.optString("category").ifBlank { o.optString("status") }.ifBlank { "disponible" }
                            if (name.isNotBlank()) add(name to info)
                        }
                    }
                    updateEco { it.copy(arcadeGames = if (games.isNotEmpty()) games else flattenPairs(ag.data, 12)) }
                }
                is ApiCallResult.Failure -> Unit
            }
            if (uiState.value.hasSessionCredentials) {
                when (val ai = repository.fetchAiContentStatus(url, tls, nonceProvider(), authProvider())) {
                    is ApiCallResult.Success -> updateEco { it.copy(aiContentPairs = flattenPairs(ai.data, 14)) }
                    is ApiCallResult.Failure -> Unit
                }
            }
            updateEco { it.copy(isLoadingOps = false) }
        }
    }

    fun generateAiContentForDate(date: String) {
        val (url, tls) = baseUrlAndTls() ?: return
        if (!uiState.value.hasSessionCredentials || date.isBlank()) return
        updateEco { it.copy(isLoadingOps = true, opsError = null, opsFeedback = null) }
        scope.launch {
            when (val res = repository.generateAiContent(url, tls, nonceProvider(), authProvider(), date)) {
                is ApiCallResult.Success -> {
                    val msg = res.data.optString("message").ifBlank { "Contenido IA generado para $date." }
                    updateEco {
                        it.copy(
                            isLoadingOps = false,
                            opsFeedback = msg,
                            aiContentPairs = flattenPairs(res.data, 14).ifEmpty { it.aiContentPairs }
                        )
                    }
                    onAudit(uiState.value.settings.operatorAlias, "POST /bankay/v1/ai-content/generate/$date", "OPS-13")
                }
                is ApiCallResult.Failure -> updateEco { it.copy(isLoadingOps = false, opsError = res.message) }
            }
        }
    }

    // --- OwnAILoader Config/Test, Dokan+OwnAI Task Board & AI↔Telegram Bridge ---
    fun fetchOwnAiConfig() {
        val (url, tls) = baseUrlAndTls() ?: return
        if (!uiState.value.hasSessionCredentials) {
            updateEco { it.copy(ownAiConfigError = "Inicia sesión en Ajustes para leer /own-ai/config.") }
            return
        }
        updateEco { it.copy(isLoadingOwnAiConfig = true, ownAiConfigError = null) }
        scope.launch {
            when (val res = repository.fetchOwnAiConfig(url, tls, nonceProvider(), authProvider())) {
                is ApiCallResult.Success -> {
                    val enabled = if (res.data.has("enabled")) res.data.optBoolean("enabled") else null
                    updateEco {
                        it.copy(
                            ownAiConfigPairs = flattenPairs(res.data, 16),
                            ownAiConfigEnabled = enabled,
                            isLoadingOwnAiConfig = false,
                            ownAiConfigFeedback = "Configuración nativa OwnAILoader cargada."
                        )
                    }
                    onAudit(uiState.value.settings.operatorAlias, "GET /bankay/v1/own-ai/config OK", "ML-08")
                }
                is ApiCallResult.Failure -> updateEco { it.copy(isLoadingOwnAiConfig = false, ownAiConfigError = res.message) }
            }
        }
    }

    fun saveOwnAiConfig(enabled: Boolean) {
        val (url, tls) = baseUrlAndTls() ?: return
        if (!uiState.value.hasSessionCredentials) {
            updateEco { it.copy(ownAiConfigError = "Inicia sesión en Ajustes para guardar /own-ai/config.") }
            return
        }
        updateEco { it.copy(isLoadingOwnAiConfig = true, ownAiConfigError = null, ownAiConfigFeedback = null) }
        scope.launch {
            when (val res = repository.saveOwnAiConfig(url, tls, nonceProvider(), authProvider(), enabled)) {
                is ApiCallResult.Success -> {
                    val savedEnabled = if (res.data.has("enabled")) res.data.optBoolean("enabled") else enabled
                    updateEco {
                        it.copy(
                            ownAiConfigPairs = flattenPairs(res.data, 16),
                            ownAiConfigEnabled = savedEnabled,
                            isLoadingOwnAiConfig = false,
                            ownAiConfigFeedback = "OwnAILoader ${if (savedEnabled) "activado" else "pausado"} (solo native_in_process, sin claves externas)."
                        )
                    }
                    onAudit(uiState.value.settings.operatorAlias, "POST /bankay/v1/own-ai/config (enabled=$savedEnabled)", "ML-08")
                }
                is ApiCallResult.Failure -> updateEco { it.copy(isLoadingOwnAiConfig = false, ownAiConfigError = res.message) }
            }
        }
    }

    fun testOwnAiPrompt(prompt: String) {
        val (url, tls) = baseUrlAndTls() ?: return
        if (!uiState.value.hasSessionCredentials || prompt.isBlank()) return
        updateEco { it.copy(isLoadingOwnAiConfig = true, ownAiConfigError = null, ownAiTestReply = null) }
        scope.launch {
            when (val res = repository.testOwnAi(url, tls, nonceProvider(), authProvider(), prompt)) {
                is ApiCallResult.Success -> {
                    val reply = res.data.optString("answer")
                        .ifBlank { res.data.optString("reply") }
                        .ifBlank { res.data.optString("message") }
                        .ifBlank { "Ruta=${res.data.optString("route")} · Dominio=${res.data.optString("domain")}" }
                    updateEco {
                        it.copy(
                            ownAiTestResultPairs = flattenPairs(res.data, 14),
                            ownAiTestReply = reply,
                            isLoadingOwnAiConfig = false,
                            ownAiConfigFeedback = "Prueba local completada (external_attempted=${res.data.optBoolean("external_attempted", false)})."
                        )
                    }
                    onAudit(uiState.value.settings.operatorAlias, "POST /bankay/v1/own-ai/test OK", "ML-08")
                }
                is ApiCallResult.Failure -> updateEco { it.copy(isLoadingOwnAiConfig = false, ownAiConfigError = res.message) }
            }
        }
    }

    fun fetchJarvisTasks() {
        val (url, tls) = baseUrlAndTls() ?: return
        if (!uiState.value.hasSessionCredentials) {
            updateEco { it.copy(ownAiConfigError = "Inicia sesión para consultar /jarvis-fe/tasks.") }
            return
        }
        updateEco { it.copy(isLoadingOwnAiConfig = true, ownAiConfigError = null) }
        scope.launch {
            when (val res = repository.fetchJarvisFeTasks(url, tls, nonceProvider(), authProvider())) {
                is ApiCallResult.Success -> {
                    val pendingArr = res.data.optJSONArray("tasks") ?: JSONArray()
                    val doneArr = res.data.optJSONArray("tasks_completed") ?: JSONArray()
                    val pending = parseTaskPairs(pendingArr)
                    val done = parseTaskPairs(doneArr)
                    val meta = flattenPairs(res.data, 10)
                    updateEco {
                        it.copy(
                            ownAiTasks = pending,
                            ownAiTasksCompleted = done,
                            ownAiTasksMetaPairs = meta,
                            isLoadingOwnAiConfig = false,
                            ownAiConfigFeedback = "Tablero Dokan + Own AI actualizado (${pending.size} pendientes / ${done.size} completadas)."
                        )
                    }
                    onAudit(uiState.value.settings.operatorAlias, "GET /bankay/v1/jarvis-fe/tasks OK", "ML-08")
                }
                is ApiCallResult.Failure -> updateEco { it.copy(isLoadingOwnAiConfig = false, ownAiConfigError = res.message) }
            }
        }
    }

    fun fetchAiBridgeContext() {
        val (url, tls) = baseUrlAndTls() ?: return
        if (!uiState.value.hasSessionCredentials) {
            updateEco { it.copy(ownAiConfigError = "Inicia sesión para leer /ai/bridge/context.") }
            return
        }
        updateEco { it.copy(isLoadingOwnAiConfig = true, ownAiConfigError = null) }
        scope.launch {
            when (val res = repository.fetchAiBridgeContext(url, tls, nonceProvider(), authProvider())) {
                is ApiCallResult.Success -> {
                    updateEco {
                        it.copy(
                            aiBridgeContextPairs = flattenPairs(res.data, 16),
                            isLoadingOwnAiConfig = false,
                            ownAiConfigFeedback = "Contexto AI ↔ Telegram cargado."
                        )
                    }
                    onAudit(uiState.value.settings.operatorAlias, "GET /bankay/v1/ai/bridge/context OK", "ML-08")
                }
                is ApiCallResult.Failure -> updateEco { it.copy(isLoadingOwnAiConfig = false, ownAiConfigError = res.message) }
            }
            when (val bn = repository.fetchTelegramBotNetwork(url, tls, nonceProvider(), authProvider())) {
                is ApiCallResult.Success -> updateEco { it.copy(botNetworkPairs = flattenPairs(bn.data, 14)) }
                is ApiCallResult.Failure -> Unit
            }
        }
    }

    fun linkTelegramViaAiBridge(code: String) {
        val (url, tls) = baseUrlAndTls() ?: return
        if (!uiState.value.hasSessionCredentials || code.isBlank()) return
        updateEco { it.copy(isLoadingOwnAiConfig = true, ownAiConfigError = null, ownAiConfigFeedback = null) }
        scope.launch {
            when (val res = repository.linkTelegramViaAiBridge(url, tls, nonceProvider(), authProvider(), code)) {
                is ApiCallResult.Success -> {
                    updateEco {
                        it.copy(
                            isLoadingOwnAiConfig = false,
                            ownAiConfigFeedback = res.data.optString("message").ifBlank { "Telegram vinculado al puente AI." }
                        )
                    }
                    onAudit(uiState.value.settings.operatorAlias, "POST /bankay/v1/ai/link/telegram OK", "ML-08")
                    fetchAiBridgeContext()
                }
                is ApiCallResult.Failure -> updateEco { it.copy(isLoadingOwnAiConfig = false, ownAiConfigError = res.message) }
            }
        }
    }

    // --- BANKAY AI Operator Bridge (Consumer / Operations / Event / Plan / Execute) ---
    fun callAiOperatorBridge(
        route: String,
        action: String,
        message: String,
        bearerTokenRam: String? = null,
        callbackData: String? = null
    ) {
        val (url, tls) = baseUrlAndTls() ?: return
        val effectiveAuth = bearerTokenRam?.trim()?.takeIf { it.isNotEmpty() }?.let {
            if (it.startsWith("Bearer ", ignoreCase = true) || it.startsWith("Basic ", ignoreCase = true)) it
            else "Bearer $it"
        } ?: authProvider()
        updateEco {
            it.copy(
                isLoadingOperatorBridge = true,
                operatorBridgeError = null,
                operatorBridgeFeedback = null
            )
        }
        scope.launch {
            val cbClean = callbackData?.trim()?.takeIf { it.isNotEmpty() }
            val payload = JSONObject()
                .put("channel", if (route == "consumer") "consumer" else "operations")
                .put("action", action.ifBlank { if (cbClean != null) "callback" else "ping" })
                .put("message", message.trim())
                .put("source", "bankay_os_android")
            if (cbClean != null) {
                payload.put("callback_data", cbClean)
            }
            when (val res = repository.callAiOperatorRoute(url, tls, nonceProvider(), effectiveAuth, route, payload)) {
                is ApiCallResult.Success -> {
                    val pairs = flattenPairs(res.data, 16)
                    val okFlag = if (res.data.has("ok")) res.data.optBoolean("ok") else true
                    val targetLabel = cbClean ?: action
                    updateEco {
                        it.copy(
                            isLoadingOperatorBridge = false,
                            operatorBridgeLastHttpCode = 200,
                            operatorBridgePairs = pairs,
                            operatorBridgeLastRaw = res.data.toString().take(800),
                            operatorBridgeFeedback = if (okFlag) "OK en /ai/operator/$route ($targetLabel)." else "Respuesta con ok=false en /ai/operator/$route ($targetLabel)."
                        )
                    }
                    onAudit(uiState.value.settings.operatorAlias, "POST /ai/operator/$route ($targetLabel)", "ML-08")
                }
                is ApiCallResult.Failure -> {
                    val code = res.code
                    val extraHint = if (code == 403 && res.message.contains("openresty", true)) {
                        " (Hosting bloquea la llamada 403 openresty)"
                    } else ""
                    updateEco {
                        it.copy(
                            isLoadingOperatorBridge = false,
                            operatorBridgeLastHttpCode = code,
                            operatorBridgeError = res.message + extraHint,
                            operatorBridgeLastRaw = res.message
                        )
                    }
                }
            }
        }
    }

    private fun parseTaskPairs(arr: JSONArray): List<Pair<String, String>> = buildList {
        for (i in 0 until minOf(arr.length(), 30)) {
            val item = arr.opt(i)
            when (item) {
                is JSONObject -> {
                    val title = item.optString("title")
                        .ifBlank { item.optString("label") }
                        .ifBlank { item.optString("name") }
                        .ifBlank { "Tarea ${i + 1}" }
                    val detail = listOf(
                        item.optString("status"),
                        item.optString("priority"),
                        item.optString("vendor"),
                        item.optString("detail")
                    ).filter { it.isNotBlank() }.joinToString(" · ").ifBlank { item.optString("id", "—") }
                    add(title to detail)
                }
                is String -> if (item.isNotBlank()) add("Tarea ${i + 1}" to item)
            }
        }
    }

    private fun flattenPairs(obj: JSONObject, limit: Int): List<Pair<String, String>> {
        val list = mutableListOf<Pair<String, String>>()
        val keys = obj.keys()
        while (keys.hasNext() && list.size < limit) {
            val k = keys.next()
            val v = obj.opt(k)
            if (v is JSONObject || v is JSONArray) continue
            val s = v?.toString().orEmpty()
            if (s.isNotBlank() && s != "null") list.add(k to s.take(64))
        }
        return list
    }
}
