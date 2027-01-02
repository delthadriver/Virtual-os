package com.example.data.api

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import okhttp3.RequestBody
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * Contratos REST completos verificados en todo el código fuente
 * BANKAY-JARVIS-OS-LINUX-FUSION-MGC-1.5.2:
 *  - ERP Command Center (RestController, WorkbenchController & CubanFinancialStatementsController)
 *  - BANKAY-Delivery-Unified (mini-app & commercial)
 *  - MiniApp Storefront Sync & Unified Suite Vendors/Relations
 *  - JARVIS5 Missions, Events & Self-Repair
 *  - AgentCouncil & SiteDiscovery (Site Intelligence)
 *  - Channel Parity, Access Area, Link Code & Telegram Bot Network
 *  - Admin Backend Bridge v1, System Contract, Auto-Wire & Unified Contract
 *  - Arcade Games & AI Content Orchestrator
 */
interface BankayEcosystemGateway {

    // --- ERP Command Center: Context, Bootstrap, Setup, Integrity, Workbench & Reports ---
    @GET("wp-json/bankay-erp/v1/context")
    suspend fun getErpContext(
        @Header("X-WP-Nonce") wpNonce: String? = null,
        @Header("Authorization") authorization: String? = null
    ): Response<ResponseBody>

    @POST("wp-json/bankay-erp/v1/context/active")
    suspend fun setErpActiveContext(
        @Header("X-WP-Nonce") wpNonce: String? = null,
        @Header("Authorization") authorization: String? = null,
        @Body body: RequestBody
    ): Response<ResponseBody>

    @GET("wp-json/bankay-erp/v1/integrity")
    suspend fun getErpIntegrity(
        @Header("X-WP-Nonce") wpNonce: String? = null,
        @Header("Authorization") authorization: String? = null
    ): Response<ResponseBody>

    @GET("wp-json/bankay-erp/v1/setup/status")
    suspend fun getErpSetupStatus(
        @Header("X-WP-Nonce") wpNonce: String? = null,
        @Header("Authorization") authorization: String? = null,
        @Query("company_id") companyId: Int? = null,
        @Query("unit_id") unitId: Int? = null
    ): Response<ResponseBody>

    @POST("wp-json/bankay-erp/v1/setup/company")
    suspend fun setupErpCompany(
        @Header("X-WP-Nonce") wpNonce: String? = null,
        @Header("Authorization") authorization: String? = null,
        @Body body: RequestBody
    ): Response<ResponseBody>

    @POST("wp-json/bankay-erp/v1/bootstrap")
    suspend fun bootstrapErp(
        @Header("X-WP-Nonce") wpNonce: String? = null,
        @Header("Authorization") authorization: String? = null,
        @Body body: RequestBody
    ): Response<ResponseBody>

    @GET("wp-json/bankay-erp/v1/workbench/metadata")
    suspend fun getErpWorkbenchMetadata(
        @Header("X-WP-Nonce") wpNonce: String? = null,
        @Header("Authorization") authorization: String? = null,
        @Query("company_id") companyId: Int? = null,
        @Query("unit_id") unitId: Int? = null
    ): Response<ResponseBody>

    @GET("wp-json/bankay-erp/v1/workbench/module/{module}")
    suspend fun getErpModule(
        @Header("X-WP-Nonce") wpNonce: String? = null,
        @Header("Authorization") authorization: String? = null,
        @Path("module") module: String,
        @Query("company_id") companyId: Int? = null,
        @Query("unit_id") unitId: Int? = null
    ): Response<ResponseBody>

    @GET("wp-json/bankay-erp/v1/module/{module}")
    suspend fun getErpModuleRaw(
        @Header("X-WP-Nonce") wpNonce: String? = null,
        @Header("Authorization") authorization: String? = null,
        @Path("module") module: String,
        @Query("company_id") companyId: Int? = null,
        @Query("unit_id") unitId: Int? = null,
        @Query("limit") limit: Int = 50
    ): Response<ResponseBody>

    @POST("wp-json/bankay-erp/v1/workbench/action")
    suspend fun runErpWorkbenchAction(
        @Header("X-WP-Nonce") wpNonce: String? = null,
        @Header("Authorization") authorization: String? = null,
        @Body body: RequestBody
    ): Response<ResponseBody>

    @GET("wp-json/bankay-erp/v1/export")
    suspend fun exportErpReportCsv(
        @Header("X-WP-Nonce") wpNonce: String? = null,
        @Header("Authorization") authorization: String? = null,
        @Query("report") report: String,
        @Query("company_id") companyId: Int? = null,
        @Query("unit_id") unitId: Int? = null
    ): Response<ResponseBody>

    @GET("wp-json/bankay-erp/v1/financial-statements/preview")
    suspend fun getFinancialStatementsPreview(
        @Header("X-WP-Nonce") wpNonce: String? = null,
        @Header("Authorization") authorization: String? = null,
        @Query("period") period: String,
        @Query("models") models: String,
        @Query("company_id") companyId: Int? = null,
        @Query("unit_id") unitId: Int? = null
    ): Response<ResponseBody>

    @POST("wp-json/bankay-erp/v1/financial-statements/validate")
    suspend fun validateFinancialStatements(
        @Header("X-WP-Nonce") wpNonce: String? = null,
        @Header("Authorization") authorization: String? = null,
        @Body body: RequestBody
    ): Response<ResponseBody>

    @GET("wp-json/bankay-erp/v1/financial-statements/pdf")
    suspend fun downloadFinancialStatementsPdf(
        @Header("X-WP-Nonce") wpNonce: String? = null,
        @Header("Authorization") authorization: String? = null,
        @Query("period") period: String,
        @Query("models") models: String,
        @Query("company_id") companyId: Int? = null,
        @Query("unit_id") unitId: Int? = null
    ): Response<ResponseBody>

    @GET("wp-json/bankay-erp/v1/financial-statements/xml")
    suspend fun downloadFinancialStatementsXml(
        @Header("X-WP-Nonce") wpNonce: String? = null,
        @Header("Authorization") authorization: String? = null,
        @Query("period") period: String,
        @Query("models") models: String,
        @Query("company_id") companyId: Int? = null,
        @Query("unit_id") unitId: Int? = null
    ): Response<ResponseBody>

    @POST("wp-json/bankay-erp/v1/financial-statements/email")
    suspend fun emailFinancialStatementsPdf(
        @Header("X-WP-Nonce") wpNonce: String? = null,
        @Header("Authorization") authorization: String? = null,
        @Body body: RequestBody
    ): Response<ResponseBody>

    // --- Delivery Unified, Commercial Fee Negotiation & Driver Tracking (VERIFIED) ---
    @GET("wp-json/bankay/v1/delivery/profile")
    suspend fun getDeliveryProfile(
        @Header("X-WP-Nonce") wpNonce: String? = null,
        @Header("Authorization") authorization: String? = null
    ): Response<ResponseBody>

    @GET("wp-json/bankay-delivery/v1/fee-context")
    suspend fun getDeliveryFeeContext(
        @Header("X-WP-Nonce") wpNonce: String? = null,
        @Header("Authorization") authorization: String? = null,
        @Query("order_id") orderId: Int,
        @Query("fee_token") feeToken: String
    ): Response<ResponseBody>

    @POST("wp-json/bankay-delivery/v1/fee-offer")
    suspend fun submitDeliveryFeeOffer(
        @Header("X-WP-Nonce") wpNonce: String? = null,
        @Header("Authorization") authorization: String? = null,
        @Body body: RequestBody
    ): Response<ResponseBody>

    @POST("wp-json/bankay-delivery/v1/fee-decide")
    suspend fun decideDeliveryFee(
        @Header("X-WP-Nonce") wpNonce: String? = null,
        @Header("Authorization") authorization: String? = null,
        @Body body: RequestBody
    ): Response<ResponseBody>

    @POST("wp-json/bankay-delivery/v1/fee-release")
    suspend fun releaseDeliveryFee(
        @Header("X-WP-Nonce") wpNonce: String? = null,
        @Header("Authorization") authorization: String? = null,
        @Body body: RequestBody
    ): Response<ResponseBody>

    @POST("wp-json/app-for-delivery-drivers/v1/set_driver_location")
    suspend fun setDriverLocation(
        @Header("X-WP-Nonce") wpNonce: String? = null,
        @Header("Authorization") authorization: String? = null,
        @Body body: RequestBody
    ): Response<ResponseBody>

    @POST("wp-json/app-for-delivery-drivers/v1/set_track_me_status")
    suspend fun setTrackMeStatus(
        @Header("X-WP-Nonce") wpNonce: String? = null,
        @Header("Authorization") authorization: String? = null,
        @Body body: RequestBody
    ): Response<ResponseBody>

    // --- Storefront MiniApp, Vendors & Unified Suite Relationships (VERIFIED) ---
    @GET("wp-json/bankay/v1/miniapp/config")
    suspend fun getMiniAppConfig(): Response<ResponseBody>

    @GET("wp-json/bankay/v1/miniapp/products")
    suspend fun getMiniAppProducts(
        @Query("search") search: String? = null
    ): Response<ResponseBody>

    @GET("wp-json/bankay/v1/miniapp/me")
    suspend fun getMiniAppMe(
        @Header("X-WP-Nonce") wpNonce: String? = null,
        @Header("Authorization") authorization: String? = null
    ): Response<ResponseBody>

    @GET("wp-json/bankay/v1/miniapp/orders")
    suspend fun getMiniAppOrders(
        @Header("X-WP-Nonce") wpNonce: String? = null,
        @Header("Authorization") authorization: String? = null
    ): Response<ResponseBody>

    @GET("wp-json/bankay/v1/vendors")
    suspend fun getVendors(
        @Header("X-WP-Nonce") wpNonce: String? = null,
        @Header("Authorization") authorization: String? = null
    ): Response<ResponseBody>

    @GET("wp-json/bankay/v1/vendors/{id}/relations")
    suspend fun getVendorRelations(
        @Header("X-WP-Nonce") wpNonce: String? = null,
        @Header("Authorization") authorization: String? = null,
        @Path("id") vendorId: Int
    ): Response<ResponseBody>

    @POST("wp-json/bankay/v1/relationships")
    suspend fun createRelationship(
        @Header("X-WP-Nonce") wpNonce: String? = null,
        @Header("Authorization") authorization: String? = null,
        @Body body: RequestBody
    ): Response<ResponseBody>

    @retrofit2.http.DELETE("wp-json/bankay/v1/relationships/{id}")
    suspend fun deleteRelationship(
        @Header("X-WP-Nonce") wpNonce: String? = null,
        @Header("Authorization") authorization: String? = null,
        @Path("id") relationshipId: Int
    ): Response<ResponseBody>

    @GET("wp-json/bankay/v1/me")
    suspend fun getUnifiedMe(
        @Header("X-WP-Nonce") wpNonce: String? = null,
        @Header("Authorization") authorization: String? = null
    ): Response<ResponseBody>

    // --- JARVIS5 Missions, Capabilities, Receipts, Chat, Web Missions & Self-Repair (VERIFIED) ---
    @GET("wp-json/bankay/v1/jarvis5/health")
    suspend fun getJarvis5Health(
        @Header("X-WP-Nonce") wpNonce: String? = null,
        @Header("Authorization") authorization: String? = null
    ): Response<ResponseBody>

    @GET("wp-json/bankay/v1/jarvis5/capabilities")
    suspend fun getJarvis5Capabilities(
        @Header("X-WP-Nonce") wpNonce: String? = null,
        @Header("Authorization") authorization: String? = null
    ): Response<ResponseBody>

    @GET("wp-json/bankay/v1/jarvis5/missions")
    suspend fun getJarvis5Missions(
        @Header("X-WP-Nonce") wpNonce: String? = null,
        @Header("Authorization") authorization: String? = null
    ): Response<ResponseBody>

    @GET("wp-json/bankay/v1/jarvis5/missions/{id}")
    suspend fun getJarvis5MissionDetail(
        @Header("X-WP-Nonce") wpNonce: String? = null,
        @Header("Authorization") authorization: String? = null,
        @Path("id") missionId: String
    ): Response<ResponseBody>

    @POST("wp-json/bankay/v1/jarvis5/missions/plan")
    suspend fun planJarvis5Mission(
        @Header("X-WP-Nonce") wpNonce: String? = null,
        @Header("Authorization") authorization: String? = null,
        @Body body: Jarvis5PlanRequest
    ): Response<ResponseBody>

    @POST("wp-json/bankay/v1/jarvis5/missions/approve")
    suspend fun approveJarvis5Mission(
        @Header("X-WP-Nonce") wpNonce: String? = null,
        @Header("Authorization") authorization: String? = null,
        @Body body: Jarvis5MissionIdRequest
    ): Response<ResponseBody>

    @POST("wp-json/bankay/v1/jarvis5/missions/execute")
    suspend fun executeJarvis5Mission(
        @Header("X-WP-Nonce") wpNonce: String? = null,
        @Header("Authorization") authorization: String? = null,
        @Body body: Jarvis5MissionIdRequest
    ): Response<ResponseBody>

    @POST("wp-json/bankay/v1/jarvis5/missions/{id}/stop")
    suspend fun stopJarvis5Mission(
        @Header("X-WP-Nonce") wpNonce: String? = null,
        @Header("Authorization") authorization: String? = null,
        @Path("id") missionId: String
    ): Response<ResponseBody>

    @POST("wp-json/bankay/v1/jarvis5/chat")
    suspend fun chatJarvis5(
        @Header("X-WP-Nonce") wpNonce: String? = null,
        @Header("Authorization") authorization: String? = null,
        @Body body: RequestBody
    ): Response<ResponseBody>

    @GET("wp-json/bankay/v1/jarvis5/events")
    suspend fun getJarvis5Events(
        @Header("X-WP-Nonce") wpNonce: String? = null,
        @Header("Authorization") authorization: String? = null
    ): Response<ResponseBody>

    @GET("wp-json/bankay/v1/jarvis5/receipts/{id}")
    suspend fun getJarvis5Receipt(
        @Header("X-WP-Nonce") wpNonce: String? = null,
        @Header("Authorization") authorization: String? = null,
        @Path("id") receiptId: String
    ): Response<ResponseBody>

    @GET("wp-json/bankay/v1/jarvis5/repair/diagnose")
    suspend fun diagnoseJarvis5Repair(
        @Header("X-WP-Nonce") wpNonce: String? = null,
        @Header("Authorization") authorization: String? = null
    ): Response<ResponseBody>

    @POST("wp-json/bankay/v1/jarvis5/repair/apply")
    suspend fun applyJarvis5Repair(
        @Header("X-WP-Nonce") wpNonce: String? = null,
        @Header("Authorization") authorization: String? = null,
        @Body body: RequestBody
    ): Response<ResponseBody>

    @POST("wp-json/bankay/v1/jarvis5/repair/rollback")
    suspend fun rollbackJarvis5Repair(
        @Header("X-WP-Nonce") wpNonce: String? = null,
        @Header("Authorization") authorization: String? = null,
        @Body body: RequestBody
    ): Response<ResponseBody>

    // --- Agent Council (VERIFIED) ---
    @GET("wp-json/bankay/v1/council/status")
    suspend fun getCouncilStatus(
        @Header("X-WP-Nonce") wpNonce: String? = null,
        @Header("Authorization") authorization: String? = null
    ): Response<ResponseBody>

    @GET("wp-json/bankay/v1/council/agents")
    suspend fun getCouncilAgents(
        @Header("X-WP-Nonce") wpNonce: String? = null,
        @Header("Authorization") authorization: String? = null
    ): Response<ResponseBody>

    @GET("wp-json/bankay/v1/council/config")
    suspend fun getCouncilConfig(
        @Header("X-WP-Nonce") wpNonce: String? = null,
        @Header("Authorization") authorization: String? = null
    ): Response<ResponseBody>

    @POST("wp-json/bankay/v1/council/ask")
    suspend fun askCouncil(
        @Header("X-WP-Nonce") wpNonce: String? = null,
        @Header("Authorization") authorization: String? = null,
        @Body body: CouncilAskRequest
    ): Response<ResponseBody>

    // --- Site Intelligence (VERIFIED) ---
    @GET("wp-json/bankay/v1/site-intelligence")
    suspend fun getSiteIntelligence(
        @Header("X-WP-Nonce") wpNonce: String? = null,
        @Header("Authorization") authorization: String? = null
    ): Response<ResponseBody>

    @POST("wp-json/bankay/v1/site-intelligence/scan")
    suspend fun scanSiteIntelligence(
        @Header("X-WP-Nonce") wpNonce: String? = null,
        @Header("Authorization") authorization: String? = null
    ): Response<ResponseBody>

    // --- Channel Parity, Access Area, Link Code & Telegram Bot Network (VERIFIED) ---
    @GET("wp-json/bankay/v1/jarvis-fe/channels")
    suspend fun getChannelParity(
        @Header("X-WP-Nonce") wpNonce: String? = null,
        @Header("Authorization") authorization: String? = null
    ): Response<ResponseBody>

    @GET("wp-json/bankay/v1/access-area/panels")
    suspend fun getAccessAreaPanels(
        @Header("X-WP-Nonce") wpNonce: String? = null,
        @Header("Authorization") authorization: String? = null
    ): Response<ResponseBody>

    @POST("wp-json/bankay/v1/channel/link-code")
    suspend fun createChannelLinkCode(
        @Header("X-WP-Nonce") wpNonce: String? = null,
        @Header("Authorization") authorization: String? = null,
        @Body body: RequestBody
    ): Response<ResponseBody>

    @GET("wp-json/bankay/v1/telegram/bot-network")
    suspend fun getTelegramBotNetwork(
        @Header("X-WP-Nonce") wpNonce: String? = null,
        @Header("Authorization") authorization: String? = null
    ): Response<ResponseBody>

    // --- Admin Backend Bridge, System Contract, Auto-Wire & Unified Contract (VERIFIED REAL v1 ROUTES) ---
    @GET("wp-json/bankay/v1/admin-backend/health")
    suspend fun getAdminBackendHealth(
        @Header("X-WP-Nonce") wpNonce: String? = null,
        @Header("Authorization") authorization: String? = null
    ): Response<ResponseBody>

    @GET("wp-json/bankay/v1/admin-backend/profile")
    suspend fun getAdminBackendProfile(
        @Header("X-WP-Nonce") wpNonce: String? = null,
        @Header("Authorization") authorization: String? = null
    ): Response<ResponseBody>

    @GET("wp-json/bankay/v1/system/contract")
    suspend fun getSystemContract(
        @Header("X-WP-Nonce") wpNonce: String? = null,
        @Header("Authorization") authorization: String? = null
    ): Response<ResponseBody>

    @GET("wp-json/bankay/v1/system/diagnostics")
    suspend fun getSystemDiagnostics(
        @Header("X-WP-Nonce") wpNonce: String? = null,
        @Header("Authorization") authorization: String? = null
    ): Response<ResponseBody>

    @GET("wp-json/bankay/v1/system/auto-wire/status")
    suspend fun getAutoWireStatus(
        @Header("X-WP-Nonce") wpNonce: String? = null,
        @Header("Authorization") authorization: String? = null
    ): Response<ResponseBody>

    @GET("wp-json/bankay/v1/system/auto-wire/abilities")
    suspend fun getAutoWireAbilities(
        @Header("X-WP-Nonce") wpNonce: String? = null,
        @Header("Authorization") authorization: String? = null
    ): Response<ResponseBody>

    @GET("wp-json/bankay/v1/unified-contract/status")
    suspend fun getUnifiedContractStatus(
        @Header("X-WP-Nonce") wpNonce: String? = null,
        @Header("Authorization") authorization: String? = null
    ): Response<ResponseBody>

    @GET("wp-json/bankay/v1/unified-contract/catalog")
    suspend fun getUnifiedContractCatalog(
        @Header("X-WP-Nonce") wpNonce: String? = null,
        @Header("Authorization") authorization: String? = null
    ): Response<ResponseBody>

    @POST("wp-json/bankay/v1/unified-contract/dispatch")
    suspend fun dispatchUnifiedContract(
        @Header("X-WP-Nonce") wpNonce: String? = null,
        @Header("Authorization") authorization: String? = null,
        @Body body: RequestBody
    ): Response<ResponseBody>

    // --- Arcade & AI Content Orchestrator (VERIFIED) ---
    @GET("wp-json/bankay/v1/arcade/games")
    suspend fun getArcadeGames(): Response<ResponseBody>

    @GET("wp-json/bankay/v1/ai-content/status")
    suspend fun getAiContentStatus(
        @Header("X-WP-Nonce") wpNonce: String? = null,
        @Header("Authorization") authorization: String? = null
    ): Response<ResponseBody>

    @POST("wp-json/bankay/v1/ai-content/generate/{date}")
    suspend fun generateAiContent(
        @Header("X-WP-Nonce") wpNonce: String? = null,
        @Header("Authorization") authorization: String? = null,
        @Path("date") date: String
    ): Response<ResponseBody>

    // --- OwnAILoader Config/Test, Dokan+OwnAI Task Board & AI↔Telegram Bridge (VERIFIED) ---
    @GET("wp-json/bankay/v1/own-ai/config")
    suspend fun getOwnAiConfig(
        @Header("X-WP-Nonce") wpNonce: String? = null,
        @Header("Authorization") authorization: String? = null
    ): Response<ResponseBody>

    @POST("wp-json/bankay/v1/own-ai/config")
    suspend fun saveOwnAiConfig(
        @Header("X-WP-Nonce") wpNonce: String? = null,
        @Header("Authorization") authorization: String? = null,
        @Body body: RequestBody
    ): Response<ResponseBody>

    @POST("wp-json/bankay/v1/own-ai/test")
    suspend fun testOwnAi(
        @Header("X-WP-Nonce") wpNonce: String? = null,
        @Header("Authorization") authorization: String? = null,
        @Body body: RequestBody
    ): Response<ResponseBody>

    @GET("wp-json/bankay/v1/jarvis-fe/tasks")
    suspend fun getJarvisFeTasks(
        @Header("X-WP-Nonce") wpNonce: String? = null,
        @Header("Authorization") authorization: String? = null
    ): Response<ResponseBody>

    @GET("wp-json/bankay/v1/ai/bridge/context")
    suspend fun getAiBridgeContext(
        @Header("X-WP-Nonce") wpNonce: String? = null,
        @Header("Authorization") authorization: String? = null
    ): Response<ResponseBody>

    @POST("wp-json/bankay/v1/ai/link/telegram")
    suspend fun linkTelegramViaAiBridge(
        @Header("X-WP-Nonce") wpNonce: String? = null,
        @Header("Authorization") authorization: String? = null,
        @Body body: RequestBody
    ): Response<ResponseBody>

    // --- BANKAY AI Operator Bridge (Consumer / Operations / Event / Plan / Execute) ---
    @POST("wp-json/bankay/v1/ai/operator/consumer")
    suspend fun callAiOperatorConsumer(
        @Header("X-WP-Nonce") wpNonce: String? = null,
        @Header("Authorization") authorization: String? = null,
        @Body body: RequestBody
    ): Response<ResponseBody>

    @POST("wp-json/bankay/v1/ai/operator/operations")
    suspend fun callAiOperatorOperations(
        @Header("X-WP-Nonce") wpNonce: String? = null,
        @Header("Authorization") authorization: String? = null,
        @Body body: RequestBody
    ): Response<ResponseBody>

    @POST("wp-json/bankay/v1/ai/operator/event")
    suspend fun callAiOperatorEvent(
        @Header("X-WP-Nonce") wpNonce: String? = null,
        @Header("Authorization") authorization: String? = null,
        @Body body: RequestBody
    ): Response<ResponseBody>

    @POST("wp-json/bankay/v1/ai/operator/plan")
    suspend fun callAiOperatorPlan(
        @Header("X-WP-Nonce") wpNonce: String? = null,
        @Header("Authorization") authorization: String? = null,
        @Body body: RequestBody
    ): Response<ResponseBody>

    @POST("wp-json/bankay/v1/ai/operator/execute")
    suspend fun callAiOperatorExecute(
        @Header("X-WP-Nonce") wpNonce: String? = null,
        @Header("Authorization") authorization: String? = null,
        @Body body: RequestBody
    ): Response<ResponseBody>
}

@JsonClass(generateAdapter = true)
data class Jarvis5PlanRequest(
    @Json(name = "message") val message: String
)

@JsonClass(generateAdapter = true)
data class Jarvis5MissionIdRequest(
    @Json(name = "mission_id") val missionId: String
)

@JsonClass(generateAdapter = true)
data class CouncilAskRequest(
    @Json(name = "text") val text: String
)
