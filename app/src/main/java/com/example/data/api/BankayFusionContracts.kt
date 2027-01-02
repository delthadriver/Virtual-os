package com.example.data.api

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * Contratos REST adicionales verificados directamente en el paquete
 * BANKAY-JARVIS-OS-LINUX-FUSION-MGC-1.5.2:
 *  - OwnAILoader.php
 *  - class-bankay-market-terminal.php
 *  - class-bankay-market-exchange.php
 *  - class-bankay-market-countdown.php
 *  - class-bankay-market-intelligence-matchme.php
 *  - class-bankay-fx-market-intelligence.php
 *  - class-bankay-currency-fx-valuation.php
 *  - market-competition/class-bankay-mce-rest.php
 *  - class-bankay-jarvis-service-tree.php
 *  - erp-command-center/src/Http/RestController.php & WorkbenchController.php
 *  - class-bankay-role-integration.php
 *  - class-bankay-boot.php
 *  - class-bankay-master-control.php
 *  - class-autonomous-agent.php
 */
interface BankayFusionGateway {

    // --- JARVIS5 Dynamic Service Tree (plugins & capabilities discovery + execution) ---
    @GET("wp-json/bankay/v1/jarvis-fe/tree")
    suspend fun getServiceTree(
        @Header("X-WP-Nonce") wpNonce: String? = null,
        @Header("Authorization") authorization: String? = null
    ): Response<ResponseBody>

    @POST("wp-json/bankay/v1/jarvis-fe/run")
    suspend fun runServiceCapability(
        @Header("X-WP-Nonce") wpNonce: String? = null,
        @Header("Authorization") authorization: String? = null,
        @Body body: ServiceTreeRunRequest
    ): Response<ResponseBody>

    // --- OwnAILoader ---
    @GET("wp-json/bankay/v1/own-ai/status")
    suspend fun getOwnAiStatus(
        @Header("X-WP-Nonce") wpNonce: String? = null,
        @Header("Authorization") authorization: String? = null
    ): Response<OwnAiStatusDto>

    @GET("wp-json/bankay/v1/jarvis-fe/own-ai")
    suspend fun getOwnAiDescriptor(): Response<OwnAiDescriptorDto>

    // --- Market Terminal & Metrics & Product Detail & Countdown & Orderbook (públicas) ---
    @GET("wp-json/bankay/v1/market/terminal")
    suspend fun getMarketTerminal(): Response<MarketTerminalDto>

    @GET("wp-json/bankay/v1/market/terminal/metrics")
    suspend fun getMarketMetrics(): Response<ResponseBody>

    @GET("wp-json/bankay/v1/market/terminal/product/{id}")
    suspend fun getMarketProductDetail(@Path("id") productId: Int): Response<ResponseBody>

    @POST("wp-json/bankay/v1/market/terminal/refresh")
    suspend fun refreshMarketTerminal(): Response<ResponseBody>

    @GET("wp-json/bankay/v1/market/countdown/summary")
    suspend fun getMarketCountdownSummary(): Response<MarketCountdownResponse>

    @GET("wp-json/bankay/v1/market/orderbook/{id}")
    suspend fun getOrderBook(@Path("id") productId: Int): Response<ResponseBody>

    // --- FX Market Intelligence & Valuation ---
    @GET("wp-json/bankay/v1/fx/market")
    suspend fun getFxMarket(@Query("currency") currency: String? = null): Response<ResponseBody>

    @GET("wp-json/bankay/v1/fx/market/history")
    suspend fun getFxHistory(@Query("currency") currency: String = "USD"): Response<ResponseBody>

    @GET("wp-json/bankay/v1/fx/valuation")
    suspend fun getFxValuation(
        @Header("X-WP-Nonce") wpNonce: String? = null,
        @Header("Authorization") authorization: String? = null
    ): Response<ResponseBody>

    // --- Market Exchange (Signals, Orders, Quotes, Trades) ---
    @GET("wp-json/bankay/v1/market/signals")
    suspend fun getMarketSignals(
        @Query("direction") direction: String = "all",
        @Query("limit") limit: Int = 20
    ): Response<ResponseBody>

    @GET("wp-json/bankay/v1/market/trades")
    suspend fun getMarketTrades(
        @Query("product_id") productId: Int = 0
    ): Response<ResponseBody>

    @GET("wp-json/bankay/v1/market/orders")
    suspend fun getMarketOrders(
        @Header("X-WP-Nonce") wpNonce: String? = null,
        @Header("Authorization") authorization: String? = null
    ): Response<ResponseBody>

    @POST("wp-json/bankay/v1/market/orders")
    suspend fun placeMarketOrder(
        @Header("X-WP-Nonce") wpNonce: String? = null,
        @Header("Authorization") authorization: String? = null,
        @Body body: PlaceMarketOrderRequest
    ): Response<ResponseBody>

    @POST("wp-json/bankay/v1/market/orders/{id}/cancel")
    suspend fun cancelMarketOrder(
        @Header("X-WP-Nonce") wpNonce: String? = null,
        @Header("Authorization") authorization: String? = null,
        @Path("id") orderId: Int
    ): Response<ResponseBody>

    @POST("wp-json/bankay/v1/market/orders/{id}/extend")
    suspend fun extendMarketOrder(
        @Header("X-WP-Nonce") wpNonce: String? = null,
        @Header("Authorization") authorization: String? = null,
        @Path("id") orderId: Int
    ): Response<ResponseBody>

    @GET("wp-json/bankay/v1/market/quotes")
    suspend fun getMarketQuotes(
        @Header("X-WP-Nonce") wpNonce: String? = null,
        @Header("Authorization") authorization: String? = null
    ): Response<ResponseBody>

    @POST("wp-json/bankay/v1/market/quotes/{id}/prepare")
    suspend fun prepareMarketQuote(
        @Header("X-WP-Nonce") wpNonce: String? = null,
        @Header("Authorization") authorization: String? = null,
        @Path("id") quoteId: Int
    ): Response<ResponseBody>

    @POST("wp-json/bankay/v1/market/trades/{id}/confirm")
    suspend fun confirmMarketTrade(
        @Header("X-WP-Nonce") wpNonce: String? = null,
        @Header("Authorization") authorization: String? = null,
        @Path("id") tradeId: Int
    ): Response<ResponseBody>

    // --- Market Intelligence MatchMe & Portfolio (requiere sesión) ---
    @GET("wp-json/bankay/v1/mi/matches")
    suspend fun getMiMatches(
        @Header("X-WP-Nonce") wpNonce: String? = null,
        @Header("Authorization") authorization: String? = null
    ): Response<ResponseBody>

    @POST("wp-json/bankay/v1/mi/matches/{id}/accept")
    suspend fun acceptMiMatch(
        @Header("X-WP-Nonce") wpNonce: String? = null,
        @Header("Authorization") authorization: String? = null,
        @Path("id") matchId: Int
    ): Response<ResponseBody>

    @POST("wp-json/bankay/v1/mi/matches/{id}/complete")
    suspend fun completeMiMatch(
        @Header("X-WP-Nonce") wpNonce: String? = null,
        @Header("Authorization") authorization: String? = null,
        @Path("id") matchId: Int
    ): Response<ResponseBody>

    @GET("wp-json/bankay/v1/mi/portfolio/{user_id}")
    suspend fun getMiPortfolio(
        @Header("X-WP-Nonce") wpNonce: String? = null,
        @Header("Authorization") authorization: String? = null,
        @Path("user_id") userId: Int
    ): Response<ResponseBody>

    // --- Market Competition / Unified Live Status ---
    @GET("wp-json/bankay/v1/market/unified-status")
    suspend fun getMarketUnifiedStatus(): Response<ResponseBody>

    @GET("wp-json/bankay/v1/market/live")
    suspend fun getMarketLiveFeed(): Response<ResponseBody>

    // --- ERP Command Center (requiere sesión) ---
    @GET("wp-json/bankay-erp/v1/health")
    suspend fun getErpHealth(
        @Header("X-WP-Nonce") wpNonce: String? = null,
        @Header("Authorization") authorization: String? = null
    ): Response<ResponseBody>

    @GET("wp-json/bankay-erp/v1/workbench/dashboard")
    suspend fun getErpDashboard(
        @Header("X-WP-Nonce") wpNonce: String? = null,
        @Header("Authorization") authorization: String? = null
    ): Response<ResponseBody>

    // --- PRO Command / Roles / Multiboot Gates ---
    @GET("wp-json/bankay/v1/roles/capabilities")
    suspend fun getRoleCapabilities(
        @Header("X-WP-Nonce") wpNonce: String? = null,
        @Header("Authorization") authorization: String? = null
    ): Response<RoleCapabilitiesDto>

    @GET("wp-json/bankay/v1/roles/audit")
    suspend fun getRoleAudit(
        @Header("X-WP-Nonce") wpNonce: String? = null,
        @Header("Authorization") authorization: String? = null
    ): Response<ResponseBody>

    @GET("wp-json/bankay-os/v1/gates")
    suspend fun getOsGates(
        @Header("X-WP-Nonce") wpNonce: String? = null,
        @Header("Authorization") authorization: String? = null
    ): Response<ResponseBody>

    // --- MARK85 / Master Control / Autonomous Agent ---
    @GET("wp-json/bankay-master/v1/status")
    suspend fun getMasterControlStatus(
        @Header("X-WP-Nonce") wpNonce: String? = null,
        @Header("Authorization") authorization: String? = null
    ): Response<MasterControlStatusDto>

    @GET("wp-json/bankay-aa/v1/session")
    suspend fun getAutonomousSession(
        @Header("X-WP-Nonce") wpNonce: String? = null,
        @Header("Authorization") authorization: String? = null
    ): Response<ResponseBody>

    @POST("wp-json/bankay-aa/v1/goal")
    suspend fun sendAutonomousGoal(
        @Header("X-WP-Nonce") wpNonce: String? = null,
        @Header("Authorization") authorization: String? = null,
        @Body body: AutonomousGoalRequest
    ): Response<ResponseBody>

    @POST("wp-json/bankay-aa/v1/stop")
    suspend fun stopAutonomousAgent(
        @Header("X-WP-Nonce") wpNonce: String? = null,
        @Header("Authorization") authorization: String? = null
    ): Response<ResponseBody>

    @GET("wp-json/bankay-aa/v1/skills")
    suspend fun getAutonomousSkills(
        @Header("X-WP-Nonce") wpNonce: String? = null,
        @Header("Authorization") authorization: String? = null
    ): Response<ResponseBody>

    @POST("wp-json/bankay-aa/v1/skills/run")
    suspend fun runAutonomousSkill(
        @Header("X-WP-Nonce") wpNonce: String? = null,
        @Header("Authorization") authorization: String? = null,
        @Body body: AutonomousSkillRunRequest
    ): Response<ResponseBody>

    @GET("wp-json/bankay-aa/v1/tools")
    suspend fun getAutonomousTools(
        @Header("X-WP-Nonce") wpNonce: String? = null,
        @Header("Authorization") authorization: String? = null
    ): Response<ResponseBody>

    @POST("wp-json/bankay-aa/v1/approve")
    suspend fun approveAutonomousToken(
        @Header("X-WP-Nonce") wpNonce: String? = null,
        @Header("Authorization") authorization: String? = null,
        @Body body: AutonomousTokenRequest
    ): Response<ResponseBody>

    @POST("wp-json/bankay-aa/v1/reject")
    suspend fun rejectAutonomousToken(
        @Header("X-WP-Nonce") wpNonce: String? = null,
        @Header("Authorization") authorization: String? = null,
        @Body body: AutonomousTokenRequest
    ): Response<ResponseBody>
}

@JsonClass(generateAdapter = true)
data class OwnAiStatusDto(
    @Json(name = "registered") val registered: Boolean = false,
    @Json(name = "loaded") val loaded: Boolean = false,
    @Json(name = "available") val available: Boolean = false,
    @Json(name = "ready") val ready: Boolean = false,
    @Json(name = "provider") val provider: String = "",
    @Json(name = "provider_label") val providerLabel: String = "",
    @Json(name = "model") val model: String = "",
    @Json(name = "transport") val transport: String = "",
    @Json(name = "authority") val authority: String = "",
    @Json(name = "native_ready") val nativeReady: Boolean = false,
    @Json(name = "external_ready") val externalReady: Boolean = false,
    @Json(name = "reason") val reason: String = ""
)

@JsonClass(generateAdapter = true)
data class OwnAiDescriptorDto(
    @Json(name = "provider") val provider: String = "",
    @Json(name = "provider_detected") val providerDetected: String = "",
    @Json(name = "model") val model: String = ""
)

@JsonClass(generateAdapter = true)
data class MarketBreadthDto(
    @Json(name = "up") val up: Int = 0,
    @Json(name = "down") val down: Int = 0,
    @Json(name = "flat") val flat: Int = 0,
    @Json(name = "total") val total: Int = 0
)

@JsonClass(generateAdapter = true)
data class MarketSectorDto(
    @Json(name = "category") val category: String = "",
    @Json(name = "count") val count: Int = 0,
    @Json(name = "up") val up: Int = 0,
    @Json(name = "down") val down: Int = 0,
    @Json(name = "volume") val volume: Double = 0.0
)

@JsonClass(generateAdapter = true)
data class MarketMoverDto(
    @Json(name = "id") val id: Long = 0L,
    @Json(name = "name") val name: String = "",
    @Json(name = "title") val title: String = "",
    @Json(name = "category") val category: String = "",
    @Json(name = "price") val price: Double = 0.0,
    @Json(name = "delta_pct") val deltaPct: Double = 0.0
)

@JsonClass(generateAdapter = true)
data class MarketTerminalDto(
    @Json(name = "ok") val ok: Boolean = false,
    @Json(name = "date") val date: String = "",
    @Json(name = "phase") val phase: String = "",
    @Json(name = "breadth") val breadth: MarketBreadthDto? = null,
    @Json(name = "sectors") val sectors: List<MarketSectorDto> = emptyList(),
    @Json(name = "movers") val movers: List<MarketMoverDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class MarketCountdownSummaryDto(
    @Json(name = "waiting_orders") val waitingOrders: Int = 0,
    @Json(name = "open_orders") val openOrders: Int = 0,
    @Json(name = "active_windows") val activeWindows: Int = 0,
    @Json(name = "earliest_expires_at") val earliestExpiresAt: String? = null
)

@JsonClass(generateAdapter = true)
data class MarketCountdownResponse(
    @Json(name = "ok") val ok: Boolean = false,
    @Json(name = "summary") val summary: MarketCountdownSummaryDto? = null
)

@JsonClass(generateAdapter = true)
data class RoleCapabilitiesDto(
    @Json(name = "user_id") val userId: Int = 0,
    @Json(name = "capabilities") val capabilities: Map<String, Boolean> = emptyMap()
)

@JsonClass(generateAdapter = true)
data class MasterControlStatusDto(
    @Json(name = "master_control") val masterControl: String = "",
    @Json(name = "connector_configured") val connectorConfigured: Boolean = false,
    @Json(name = "active_related_plugins") val activeRelatedPlugins: List<String> = emptyList(),
    @Json(name = "business_logic_authority") val businessLogicAuthority: String = ""
)

@JsonClass(generateAdapter = true)
data class AutonomousGoalRequest(
    @Json(name = "goal") val goal: String
)

@JsonClass(generateAdapter = true)
data class AutonomousSkillRunRequest(
    @Json(name = "skill") val skill: String
)

@JsonClass(generateAdapter = true)
data class AutonomousTokenRequest(
    @Json(name = "token") val token: String
)

@JsonClass(generateAdapter = true)
data class ServiceTreeRunRequest(
    @Json(name = "capability") val capability: String,
    @Json(name = "input") val input: Map<String, String> = emptyMap(),
    @Json(name = "confirmed") val confirmed: Boolean = false
)

@JsonClass(generateAdapter = true)
data class PlaceMarketOrderRequest(
    @Json(name = "product_id") val productId: Int,
    @Json(name = "side") val side: String,
    @Json(name = "price") val price: Double,
    @Json(name = "quantity") val quantity: Double,
    @Json(name = "variation_id") val variationId: Int = 0
)

/**
 * Registro canónico de los 21 módulos reales de ERP Command Center
 * extraídos de erp-command-center/src/Registry/ModuleRegistry.php.
 */
data class ErpModuleDescriptor(
    val key: String,
    val code: String,
    val label: String,
    val readCap: String,
    val writeCap: String
)

object BankayErpRegistry {
    val modules: List<ErpModuleDescriptor> = listOf(
        ErpModuleDescriptor("dashboard", "DSH", "Dashboard", "erp.dashboard.read", "erp.dashboard.write"),
        ErpModuleDescriptor("accounting", "CNT", "Contabilidad", "erp.accounting.read", "erp.accounting.write"),
        ErpModuleDescriptor("finance", "FIN", "Finanzas", "erp.finance.read", "erp.finance.write"),
        ErpModuleDescriptor("cash", "CAJ", "Caja", "erp.cash.read", "erp.cash.write"),
        ErpModuleDescriptor("banks", "BNK", "Bancos", "erp.banks.read", "erp.banks.write"),
        ErpModuleDescriptor("ar", "CXC", "CxC", "erp.ar.read", "erp.ar.write"),
        ErpModuleDescriptor("ap", "CXP", "CxP", "erp.ap.read", "erp.ap.write"),
        ErpModuleDescriptor("inventory", "INV", "Inventario", "erp.inventory.read", "erp.inventory.write"),
        ErpModuleDescriptor("purchases", "CMP", "Compras", "erp.purchases.read", "erp.purchases.write"),
        ErpModuleDescriptor("sales", "VNT", "Ventas", "erp.sales.read", "erp.sales.write"),
        ErpModuleDescriptor("billing", "FAC", "Facturación", "erp.billing.read", "erp.billing.write"),
        ErpModuleDescriptor("payroll", "NOM", "Nómina / PayRoll", "erp.payroll.read", "erp.payroll.write"),
        ErpModuleDescriptor("assets", "ACT", "Activos Fijos", "erp.assets.read", "erp.assets.write"),
        ErpModuleDescriptor("costs", "CST", "Costos", "erp.costs.read", "erp.costs.write"),
        ErpModuleDescriptor("budgets", "PRS", "Presupuesto", "erp.budgets.read", "erp.budgets.write"),
        ErpModuleDescriptor("pos", "POS", "POS", "erp.pos.read", "erp.pos.write"),
        ErpModuleDescriptor("logistics", "LOG", "Logística", "erp.logistics.read", "erp.logistics.write"),
        ErpModuleDescriptor("reports", "RPT", "Reportes", "erp.reports.read", "erp.reports.write"),
        ErpModuleDescriptor("audit", "AUD", "Auditoría", "erp.audit.read", "erp.audit.write"),
        ErpModuleDescriptor("integrations", "INT", "Integraciones", "erp.integrations.read", "erp.integrations.write"),
        ErpModuleDescriptor("ai", "IA", "AI / Market Intelligence", "erp.ai.read", "erp.ai.write")
    )
}
