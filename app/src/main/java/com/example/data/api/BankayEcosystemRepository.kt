package com.example.data.api

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.ResponseBody
import org.json.JSONArray
import org.json.JSONObject
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory

/**
 * Repositorio para todos los subsistemas reales restantes de
 * BANKAY-JARVIS-OS-LINUX-FUSION-MGC-1.5.2.
 */
class BankayEcosystemRepository {

    private val okHttpClient by lazy { BankayRestClientFactory.buildOkHttpClient() }
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()
    private val moshi by lazy {
        Moshi.Builder()
            .addLast(KotlinJsonAdapterFactory())
            .build()
    }

    private fun resolveGateway(baseUrl: String, requireTls: Boolean): Result<BankayEcosystemGateway> =
        when (val v = BankayRestClientFactory.validateBaseUrl(baseUrl, requireTls)) {
            is UrlValidationResult.Valid -> Result.success(
                Retrofit.Builder()
                    .baseUrl(v.normalizedUrl)
                    .client(okHttpClient)
                    .addConverterFactory(MoshiConverterFactory.create(moshi))
                    .build()
                    .create(BankayEcosystemGateway::class.java)
            )
            is UrlValidationResult.Invalid -> Result.failure(IllegalArgumentException(v.message))
        }

    private fun clean(v: String?): String? = v?.trim()?.takeIf { it.isNotEmpty() }

    private fun jsonBody(json: JSONObject): RequestBody =
        json.toString().toRequestBody(jsonMediaType)

    suspend fun callObject(
        baseUrl: String,
        requireTls: Boolean,
        pathLabel: String,
        call: suspend (BankayEcosystemGateway) -> Response<ResponseBody>
    ): ApiCallResult<JSONObject> = withContext(Dispatchers.IO) {
        val api = resolveGateway(baseUrl, requireTls).getOrElse {
            return@withContext ApiCallResult.Failure(null, it.message ?: "URL no válida")
        }
        try {
            val res = call(api)
            if (!res.isSuccessful) {
                val errBody = res.errorBody()?.string().orEmpty()
                val msg = runCatching {
                    val j = JSONObject(errBody)
                    j.optString("message").ifBlank { null }
                }.getOrNull()
                return@withContext ApiCallResult.Failure(
                    res.code(),
                    msg ?: "HTTP ${res.code()} en $pathLabel."
                )
            }
            val raw = res.body()?.string().orEmpty().trim()
            if (raw.startsWith("<")) {
                return@withContext ApiCallResult.Failure(res.code(), "El servidor devolvió HTML en $pathLabel.")
            }
            val obj = when {
                raw.startsWith("{") -> JSONObject(raw)
                raw.startsWith("[") -> JSONObject().put("items", JSONArray(raw))
                else -> JSONObject()
            }
            ApiCallResult.Success(obj)
        } catch (e: Exception) {
            ApiCallResult.Failure(null, e.localizedMessage ?: "Error en $pathLabel.")
        }
    }

    suspend fun callBytes(
        baseUrl: String,
        requireTls: Boolean,
        pathLabel: String,
        call: suspend (BankayEcosystemGateway) -> Response<ResponseBody>
    ): ApiCallResult<Pair<ByteArray, String>> = withContext(Dispatchers.IO) {
        val api = resolveGateway(baseUrl, requireTls).getOrElse {
            return@withContext ApiCallResult.Failure(null, it.message ?: "URL no válida")
        }
        try {
            val res = call(api)
            if (!res.isSuccessful) {
                val errBody = res.errorBody()?.string().orEmpty()
                val msg = runCatching { JSONObject(errBody).optString("message").ifBlank { null } }.getOrNull()
                return@withContext ApiCallResult.Failure(res.code(), msg ?: "HTTP ${res.code()} en $pathLabel.")
            }
            val bytes = res.body()?.bytes() ?: ByteArray(0)
            val ct = res.headers()["Content-Type"].orEmpty()
            ApiCallResult.Success(bytes to ct)
        } catch (e: Exception) {
            ApiCallResult.Failure(null, e.localizedMessage ?: "Error en $pathLabel.")
        }
    }

    // --- ERP Command Center: Context, Setup, Bootstrap, Integrity, Workbench & EFE ---
    suspend fun fetchErpContext(baseUrl: String, tls: Boolean, nonce: String?, auth: String?) =
        callObject(baseUrl, tls, "/bankay-erp/v1/context") { it.getErpContext(clean(nonce), clean(auth)) }

    suspend fun setErpActiveContext(baseUrl: String, tls: Boolean, nonce: String?, auth: String?, companyId: Int, unitId: Int) =
        callObject(baseUrl, tls, "POST /bankay-erp/v1/context/active") {
            it.setErpActiveContext(clean(nonce), clean(auth), jsonBody(JSONObject().put("company_id", companyId).put("unit_id", unitId)))
        }

    suspend fun fetchErpIntegrity(baseUrl: String, tls: Boolean, nonce: String?, auth: String?) =
        callObject(baseUrl, tls, "/bankay-erp/v1/integrity") { it.getErpIntegrity(clean(nonce), clean(auth)) }

    suspend fun fetchErpSetupStatus(baseUrl: String, tls: Boolean, nonce: String?, auth: String?, companyId: Int?, unitId: Int?) =
        callObject(baseUrl, tls, "/bankay-erp/v1/setup/status") { it.getErpSetupStatus(clean(nonce), clean(auth), companyId, unitId) }

    suspend fun setupErpCompany(baseUrl: String, tls: Boolean, nonce: String?, auth: String?, payload: JSONObject) =
        callObject(baseUrl, tls, "POST /bankay-erp/v1/setup/company") { it.setupErpCompany(clean(nonce), clean(auth), jsonBody(payload)) }

    suspend fun bootstrapErp(baseUrl: String, tls: Boolean, nonce: String?, auth: String?, limit: Int = 80, companyId: Int = 0, unitId: Int = 0, siteCompany: Boolean = true) =
        callObject(baseUrl, tls, "POST /bankay-erp/v1/bootstrap") {
            it.bootstrapErp(
                clean(nonce),
                clean(auth),
                jsonBody(
                    JSONObject()
                        .put("limit", limit)
                        .put("company_id", companyId)
                        .put("unit_id", unitId)
                        .put("site_company", siteCompany)
                )
            )
        }

    suspend fun fetchErpModule(baseUrl: String, tls: Boolean, nonce: String?, auth: String?, module: String, companyId: Int?, unitId: Int?) =
        callObject(baseUrl, tls, "/bankay-erp/v1/workbench/module/$module") {
            it.getErpModule(clean(nonce), clean(auth), module, companyId, unitId)
        }

    suspend fun fetchErpModuleRaw(baseUrl: String, tls: Boolean, nonce: String?, auth: String?, module: String, companyId: Int?, unitId: Int?, limit: Int = 50) =
        callObject(baseUrl, tls, "/bankay-erp/v1/module/$module") {
            it.getErpModuleRaw(clean(nonce), clean(auth), module, companyId, unitId, limit)
        }

    suspend fun runErpActionJson(baseUrl: String, tls: Boolean, nonce: String?, auth: String?, payload: JSONObject) =
        callObject(baseUrl, tls, "POST /bankay-erp/v1/workbench/action") {
            it.runErpWorkbenchAction(clean(nonce), clean(auth), jsonBody(payload))
        }

    suspend fun exportErpReportCsv(baseUrl: String, tls: Boolean, nonce: String?, auth: String?, reportKey: String, companyId: Int?, unitId: Int?) =
        callBytes(baseUrl, tls, "/bankay-erp/v1/export?report=$reportKey") {
            it.exportErpReportCsv(clean(nonce), clean(auth), reportKey, companyId, unitId)
        }

    suspend fun fetchFinancialPreview(
        baseUrl: String,
        tls: Boolean,
        nonce: String?,
        auth: String?,
        period: String,
        modelsCsv: String,
        companyId: Int?,
        unitId: Int?
    ) = callObject(baseUrl, tls, "/bankay-erp/v1/financial-statements/preview") {
        it.getFinancialStatementsPreview(clean(nonce), clean(auth), period, modelsCsv, companyId, unitId)
    }

    suspend fun validateFinancials(baseUrl: String, tls: Boolean, nonce: String?, auth: String?, payload: JSONObject) =
        callObject(baseUrl, tls, "POST /bankay-erp/v1/financial-statements/validate") {
            it.validateFinancialStatements(clean(nonce), clean(auth), jsonBody(payload))
        }

    suspend fun downloadFinancialPdf(
        baseUrl: String,
        tls: Boolean,
        nonce: String?,
        auth: String?,
        period: String,
        modelsCsv: String,
        companyId: Int?,
        unitId: Int?
    ) = callBytes(baseUrl, tls, "/bankay-erp/v1/financial-statements/pdf") {
        it.downloadFinancialStatementsPdf(clean(nonce), clean(auth), period, modelsCsv, companyId, unitId)
    }

    suspend fun downloadFinancialXml(
        baseUrl: String,
        tls: Boolean,
        nonce: String?,
        auth: String?,
        period: String,
        modelsCsv: String,
        companyId: Int?,
        unitId: Int?
    ) = callBytes(baseUrl, tls, "/bankay-erp/v1/financial-statements/xml") {
        it.downloadFinancialStatementsXml(clean(nonce), clean(auth), period, modelsCsv, companyId, unitId)
    }

    suspend fun emailFinancialPdf(baseUrl: String, tls: Boolean, nonce: String?, auth: String?, payload: JSONObject) =
        callObject(baseUrl, tls, "POST /bankay-erp/v1/financial-statements/email") {
            it.emailFinancialStatementsPdf(clean(nonce), clean(auth), jsonBody(payload))
        }

    suspend fun fetchDeliveryProfile(baseUrl: String, tls: Boolean, nonce: String?, auth: String?) =
        callObject(baseUrl, tls, "/bankay/v1/delivery/profile") { it.getDeliveryProfile(clean(nonce), clean(auth)) }

    suspend fun fetchDeliveryFeeContext(baseUrl: String, tls: Boolean, nonce: String?, auth: String?, orderId: Int, feeToken: String) =
        callObject(baseUrl, tls, "/bankay-delivery/v1/fee-context") {
            it.getDeliveryFeeContext(clean(nonce), clean(auth), orderId, feeToken.trim())
        }

    suspend fun submitDeliveryFeeOffer(
        baseUrl: String,
        tls: Boolean,
        nonce: String?,
        auth: String?,
        orderId: Int,
        feeToken: String,
        party: String,
        amount: Double?,
        cancel: Boolean = false
    ) = callObject(baseUrl, tls, "POST /bankay-delivery/v1/fee-offer") {
        val body = JSONObject()
            .put("order_id", orderId)
            .put("fee_token", feeToken.trim())
            .put("party", party.trim())
            .put("cancel", cancel)
        if (!cancel && amount != null) body.put("amount", amount)
        it.submitDeliveryFeeOffer(clean(nonce), clean(auth), jsonBody(body))
    }

    suspend fun decideDeliveryFee(
        baseUrl: String,
        tls: Boolean,
        nonce: String?,
        auth: String?,
        orderId: Int,
        feeToken: String,
        decision: String
    ) = callObject(baseUrl, tls, "POST /bankay-delivery/v1/fee-decide") {
        val body = JSONObject()
            .put("order_id", orderId)
            .put("fee_token", feeToken.trim())
            .put("decision", decision.trim())
        it.decideDeliveryFee(clean(nonce), clean(auth), jsonBody(body))
    }

    suspend fun releaseDeliveryFee(
        baseUrl: String,
        tls: Boolean,
        nonce: String?,
        auth: String?,
        orderId: Int,
        feeToken: String
    ) = callObject(baseUrl, tls, "POST /bankay-delivery/v1/fee-release") {
        val body = JSONObject()
            .put("order_id", orderId)
            .put("fee_token", feeToken.trim())
        it.releaseDeliveryFee(clean(nonce), clean(auth), jsonBody(body))
    }

    suspend fun setDriverLocation(
        baseUrl: String,
        tls: Boolean,
        nonce: String?,
        auth: String?,
        driverEmail: String,
        latitude: Double,
        longitude: Double,
        speed: Double
    ) = callObject(baseUrl, tls, "POST /app-for-delivery-drivers/v1/set_driver_location") {
        val body = JSONObject()
            .put("driver_email", driverEmail.trim())
            .put("latitude", latitude)
            .put("longitude", longitude)
            .put("speed", speed)
        it.setDriverLocation(clean(nonce), clean(auth), jsonBody(body))
    }

    suspend fun setTrackMeStatus(
        baseUrl: String,
        tls: Boolean,
        nonce: String?,
        auth: String?,
        driverEmail: String,
        trackMeStatus: Boolean
    ) = callObject(baseUrl, tls, "POST /app-for-delivery-drivers/v1/set_track_me_status") {
        val body = JSONObject()
            .put("driver_email", driverEmail.trim())
            .put("track_me_status", trackMeStatus)
        it.setTrackMeStatus(clean(nonce), clean(auth), jsonBody(body))
    }

    // --- Storefront MiniApp, Vendors & Unified Suite Relationships ---
    suspend fun fetchMiniAppConfig(baseUrl: String, tls: Boolean) =
        callObject(baseUrl, tls, "/bankay/v1/miniapp/config") { it.getMiniAppConfig() }

    suspend fun fetchStoreProducts(baseUrl: String, tls: Boolean, search: String?) =
        callObject(baseUrl, tls, "/bankay/v1/miniapp/products") { it.getMiniAppProducts(clean(search)) }

    suspend fun fetchStoreOrders(baseUrl: String, tls: Boolean, nonce: String?, auth: String?) =
        callObject(baseUrl, tls, "/bankay/v1/miniapp/orders") { it.getMiniAppOrders(clean(nonce), clean(auth)) }

    suspend fun fetchStoreMe(baseUrl: String, tls: Boolean, nonce: String?, auth: String?) =
        callObject(baseUrl, tls, "/bankay/v1/miniapp/me") { it.getMiniAppMe(clean(nonce), clean(auth)) }

    suspend fun fetchUnifiedMe(baseUrl: String, tls: Boolean, nonce: String?, auth: String?) =
        callObject(baseUrl, tls, "/bankay/v1/me") { it.getUnifiedMe(clean(nonce), clean(auth)) }

    suspend fun fetchVendors(baseUrl: String, tls: Boolean, nonce: String?, auth: String?) =
        callObject(baseUrl, tls, "/bankay/v1/vendors") { it.getVendors(clean(nonce), clean(auth)) }

    suspend fun fetchVendorRelations(baseUrl: String, tls: Boolean, nonce: String?, auth: String?, vendorId: Int) =
        callObject(baseUrl, tls, "/bankay/v1/vendors/$vendorId/relations") {
            it.getVendorRelations(clean(nonce), clean(auth), vendorId)
        }

    suspend fun createRelationship(
        baseUrl: String,
        tls: Boolean,
        nonce: String?,
        auth: String?,
        relationType: String,
        ownerUserId: Int,
        relatedUserId: Int
    ) = callObject(baseUrl, tls, "POST /bankay/v1/relationships") {
        val body = JSONObject()
            .put("relation_type", relationType.trim())
            .put("owner_user_id", ownerUserId)
            .put("related_user_id", relatedUserId)
        it.createRelationship(clean(nonce), clean(auth), jsonBody(body))
    }

    suspend fun deleteRelationship(baseUrl: String, tls: Boolean, nonce: String?, auth: String?, relationshipId: Int) =
        callObject(baseUrl, tls, "DELETE /bankay/v1/relationships/$relationshipId") {
            it.deleteRelationship(clean(nonce), clean(auth), relationshipId)
        }

    // --- JARVIS5 Missions, Capabilities, Receipts, Chat & Self-Repair ---
    suspend fun fetchJarvis5Health(baseUrl: String, tls: Boolean, nonce: String?, auth: String?) =
        callObject(baseUrl, tls, "/bankay/v1/jarvis5/health") { it.getJarvis5Health(clean(nonce), clean(auth)) }

    suspend fun fetchJarvis5Capabilities(baseUrl: String, tls: Boolean, nonce: String?, auth: String?) =
        callObject(baseUrl, tls, "/bankay/v1/jarvis5/capabilities") { it.getJarvis5Capabilities(clean(nonce), clean(auth)) }

    suspend fun fetchJarvis5Missions(baseUrl: String, tls: Boolean, nonce: String?, auth: String?) =
        callObject(baseUrl, tls, "/bankay/v1/jarvis5/missions") { it.getJarvis5Missions(clean(nonce), clean(auth)) }

    suspend fun planJarvis5Mission(baseUrl: String, tls: Boolean, nonce: String?, auth: String?, message: String) =
        callObject(baseUrl, tls, "POST /jarvis5/missions/plan") { it.planJarvis5Mission(clean(nonce), clean(auth), Jarvis5PlanRequest(message)) }

    suspend fun approveJarvis5Mission(baseUrl: String, tls: Boolean, nonce: String?, auth: String?, missionId: String) =
        callObject(baseUrl, tls, "POST /jarvis5/missions/approve") { it.approveJarvis5Mission(clean(nonce), clean(auth), Jarvis5MissionIdRequest(missionId)) }

    suspend fun executeJarvis5Mission(baseUrl: String, tls: Boolean, nonce: String?, auth: String?, missionId: String) =
        callObject(baseUrl, tls, "POST /jarvis5/missions/execute") { it.executeJarvis5Mission(clean(nonce), clean(auth), Jarvis5MissionIdRequest(missionId)) }

    suspend fun stopJarvis5Mission(baseUrl: String, tls: Boolean, nonce: String?, auth: String?, missionId: String) =
        callObject(baseUrl, tls, "POST /jarvis5/missions/$missionId/stop") { it.stopJarvis5Mission(clean(nonce), clean(auth), missionId) }

    suspend fun chatJarvis5(baseUrl: String, tls: Boolean, nonce: String?, auth: String?, message: String) =
        callObject(baseUrl, tls, "POST /bankay/v1/jarvis5/chat") {
            it.chatJarvis5(clean(nonce), clean(auth), jsonBody(JSONObject().put("message", message.trim())))
        }

    suspend fun fetchJarvis5Events(baseUrl: String, tls: Boolean, nonce: String?, auth: String?) =
        callObject(baseUrl, tls, "/bankay/v1/jarvis5/events") { it.getJarvis5Events(clean(nonce), clean(auth)) }

    suspend fun fetchJarvis5Receipt(baseUrl: String, tls: Boolean, nonce: String?, auth: String?, receiptId: String) =
        callObject(baseUrl, tls, "/bankay/v1/jarvis5/receipts/$receiptId") {
            it.getJarvis5Receipt(clean(nonce), clean(auth), receiptId.trim())
        }

    suspend fun diagnoseJarvis5Repair(baseUrl: String, tls: Boolean, nonce: String?, auth: String?) =
        callObject(baseUrl, tls, "/bankay/v1/jarvis5/repair/diagnose") { it.diagnoseJarvis5Repair(clean(nonce), clean(auth)) }

    suspend fun applyJarvis5Repair(baseUrl: String, tls: Boolean, nonce: String?, auth: String?, kind: String) =
        callObject(baseUrl, tls, "POST /bankay/v1/jarvis5/repair/apply") {
            it.applyJarvis5Repair(clean(nonce), clean(auth), jsonBody(JSONObject().put("kind", kind.trim())))
        }

    suspend fun rollbackJarvis5Repair(baseUrl: String, tls: Boolean, nonce: String?, auth: String?, backupId: String) =
        callObject(baseUrl, tls, "POST /bankay/v1/jarvis5/repair/rollback") {
            it.rollbackJarvis5Repair(clean(nonce), clean(auth), jsonBody(JSONObject().put("backup_id", backupId.trim())))
        }

    // --- Agent Council ---
    suspend fun fetchCouncilStatus(baseUrl: String, tls: Boolean, nonce: String?, auth: String?) =
        callObject(baseUrl, tls, "/bankay/v1/council/status") { it.getCouncilStatus(clean(nonce), clean(auth)) }

    suspend fun fetchCouncilAgents(baseUrl: String, tls: Boolean, nonce: String?, auth: String?) =
        callObject(baseUrl, tls, "/bankay/v1/council/agents") { it.getCouncilAgents(clean(nonce), clean(auth)) }

    suspend fun fetchCouncilConfig(baseUrl: String, tls: Boolean, nonce: String?, auth: String?) =
        callObject(baseUrl, tls, "/bankay/v1/council/config") { it.getCouncilConfig(clean(nonce), clean(auth)) }

    suspend fun askCouncil(baseUrl: String, tls: Boolean, nonce: String?, auth: String?, text: String) =
        callObject(baseUrl, tls, "POST /bankay/v1/council/ask") { it.askCouncil(clean(nonce), clean(auth), CouncilAskRequest(text)) }

    // --- Site Intelligence ---
    suspend fun fetchSiteIntelligence(baseUrl: String, tls: Boolean, nonce: String?, auth: String?) =
        callObject(baseUrl, tls, "/bankay/v1/site-intelligence") { it.getSiteIntelligence(clean(nonce), clean(auth)) }

    suspend fun scanSiteIntelligence(baseUrl: String, tls: Boolean, nonce: String?, auth: String?) =
        callObject(baseUrl, tls, "POST /bankay/v1/site-intelligence/scan") { it.scanSiteIntelligence(clean(nonce), clean(auth)) }

    // --- Channels, Access Area, Link Code & Telegram Bot Network ---
    suspend fun fetchChannelParity(baseUrl: String, tls: Boolean, nonce: String?, auth: String?) =
        callObject(baseUrl, tls, "/bankay/v1/jarvis-fe/channels") { it.getChannelParity(clean(nonce), clean(auth)) }

    suspend fun fetchAccessAreaPanels(baseUrl: String, tls: Boolean, nonce: String?, auth: String?) =
        callObject(baseUrl, tls, "/bankay/v1/access-area/panels") { it.getAccessAreaPanels(clean(nonce), clean(auth)) }

    suspend fun createChannelLinkCode(baseUrl: String, tls: Boolean, nonce: String?, auth: String?, channel: String) =
        callObject(baseUrl, tls, "POST /bankay/v1/channel/link-code") {
            it.createChannelLinkCode(clean(nonce), clean(auth), jsonBody(JSONObject().put("channel", channel.trim())))
        }

    suspend fun fetchTelegramBotNetwork(baseUrl: String, tls: Boolean, nonce: String?, auth: String?) =
        callObject(baseUrl, tls, "/bankay/v1/telegram/bot-network") { it.getTelegramBotNetwork(clean(nonce), clean(auth)) }

    // --- Admin Backend Bridge v1, System Contract, Auto-Wire & Unified Contract ---
    suspend fun fetchAdminBackendHealth(baseUrl: String, tls: Boolean, nonce: String?, auth: String?) =
        callObject(baseUrl, tls, "/bankay/v1/admin-backend/health") { it.getAdminBackendHealth(clean(nonce), clean(auth)) }

    suspend fun fetchAdminBackendProfile(baseUrl: String, tls: Boolean, nonce: String?, auth: String?) =
        callObject(baseUrl, tls, "/bankay/v1/admin-backend/profile") { it.getAdminBackendProfile(clean(nonce), clean(auth)) }

    suspend fun fetchSystemContract(baseUrl: String, tls: Boolean, nonce: String?, auth: String?) =
        callObject(baseUrl, tls, "/bankay/v1/system/contract") { it.getSystemContract(clean(nonce), clean(auth)) }

    suspend fun fetchSystemDiagnostics(baseUrl: String, tls: Boolean, nonce: String?, auth: String?) =
        callObject(baseUrl, tls, "/bankay/v1/system/diagnostics") { it.getSystemDiagnostics(clean(nonce), clean(auth)) }

    suspend fun fetchAutoWireStatus(baseUrl: String, tls: Boolean, nonce: String?, auth: String?) =
        callObject(baseUrl, tls, "/bankay/v1/system/auto-wire/status") { it.getAutoWireStatus(clean(nonce), clean(auth)) }

    suspend fun fetchAutoWireAbilities(baseUrl: String, tls: Boolean, nonce: String?, auth: String?) =
        callObject(baseUrl, tls, "/bankay/v1/system/auto-wire/abilities") { it.getAutoWireAbilities(clean(nonce), clean(auth)) }

    suspend fun fetchUnifiedContractStatus(baseUrl: String, tls: Boolean, nonce: String?, auth: String?) =
        callObject(baseUrl, tls, "/bankay/v1/unified-contract/status") { it.getUnifiedContractStatus(clean(nonce), clean(auth)) }

    suspend fun fetchUnifiedContractCatalog(baseUrl: String, tls: Boolean, nonce: String?, auth: String?) =
        callObject(baseUrl, tls, "/bankay/v1/unified-contract/catalog") { it.getUnifiedContractCatalog(clean(nonce), clean(auth)) }

    suspend fun dispatchUnifiedContract(
        baseUrl: String,
        tls: Boolean,
        nonce: String?,
        auth: String?,
        capability: String,
        inputJson: JSONObject = JSONObject()
    ) = callObject(baseUrl, tls, "POST /bankay/v1/unified-contract/dispatch") {
        val body = JSONObject()
            .put("capability", capability.trim())
            .put("input", inputJson)
        it.dispatchUnifiedContract(clean(nonce), clean(auth), jsonBody(body))
    }

    // --- Arcade & AI Content Orchestrator ---
    suspend fun fetchArcadeGames(baseUrl: String, tls: Boolean) =
        callObject(baseUrl, tls, "/bankay/v1/arcade/games") { it.getArcadeGames() }

    suspend fun fetchAiContentStatus(baseUrl: String, tls: Boolean, nonce: String?, auth: String?) =
        callObject(baseUrl, tls, "/bankay/v1/ai-content/status") { it.getAiContentStatus(clean(nonce), clean(auth)) }

    suspend fun generateAiContent(baseUrl: String, tls: Boolean, nonce: String?, auth: String?, date: String) =
        callObject(baseUrl, tls, "POST /bankay/v1/ai-content/generate/$date") {
            it.generateAiContent(clean(nonce), clean(auth), date.trim())
        }

    // --- OwnAILoader Config/Test, Dokan+OwnAI Task Board & AI↔Telegram Bridge ---
    suspend fun fetchOwnAiConfig(baseUrl: String, tls: Boolean, nonce: String?, auth: String?) =
        callObject(baseUrl, tls, "/bankay/v1/own-ai/config") {
            it.getOwnAiConfig(clean(nonce), clean(auth))
        }

    suspend fun saveOwnAiConfig(baseUrl: String, tls: Boolean, nonce: String?, auth: String?, enabled: Boolean) =
        callObject(baseUrl, tls, "POST /bankay/v1/own-ai/config") {
            it.saveOwnAiConfig(
                clean(nonce),
                clean(auth),
                jsonBody(JSONObject().put("enabled", enabled))
            )
        }

    suspend fun testOwnAi(baseUrl: String, tls: Boolean, nonce: String?, auth: String?, prompt: String) =
        callObject(baseUrl, tls, "POST /bankay/v1/own-ai/test") {
            it.testOwnAi(
                clean(nonce),
                clean(auth),
                jsonBody(JSONObject().put("prompt", prompt.trim()))
            )
        }

    suspend fun fetchJarvisFeTasks(baseUrl: String, tls: Boolean, nonce: String?, auth: String?) =
        callObject(baseUrl, tls, "/bankay/v1/jarvis-fe/tasks") {
            it.getJarvisFeTasks(clean(nonce), clean(auth))
        }

    suspend fun fetchAiBridgeContext(baseUrl: String, tls: Boolean, nonce: String?, auth: String?) =
        callObject(baseUrl, tls, "/bankay/v1/ai/bridge/context") {
            it.getAiBridgeContext(clean(nonce), clean(auth))
        }

    suspend fun linkTelegramViaAiBridge(baseUrl: String, tls: Boolean, nonce: String?, auth: String?, code: String) =
        callObject(baseUrl, tls, "POST /bankay/v1/ai/link/telegram") {
            it.linkTelegramViaAiBridge(
                clean(nonce),
                clean(auth),
                jsonBody(JSONObject().put("code", code.trim()))
            )
        }

    // --- BANKAY AI Operator Bridge (Consumer / Operations / Event / Plan / Execute) ---
    suspend fun callAiOperatorRoute(
        baseUrl: String,
        tls: Boolean,
        nonce: String?,
        authHeader: String?,
        route: String,
        payload: JSONObject
    ): ApiCallResult<JSONObject> {
        val label = "POST /bankay/v1/ai/operator/$route"
        return callObject(baseUrl, tls, label) { api ->
            val body = jsonBody(payload)
            val cleanNonce = clean(nonce)
            val cleanAuth = clean(authHeader)
            when (route) {
                "consumer" -> api.callAiOperatorConsumer(cleanNonce, cleanAuth, body)
                "operations" -> api.callAiOperatorOperations(cleanNonce, cleanAuth, body)
                "event" -> api.callAiOperatorEvent(cleanNonce, cleanAuth, body)
                "plan" -> api.callAiOperatorPlan(cleanNonce, cleanAuth, body)
                else -> api.callAiOperatorExecute(cleanNonce, cleanAuth, body)
            }
        }
    }
}
