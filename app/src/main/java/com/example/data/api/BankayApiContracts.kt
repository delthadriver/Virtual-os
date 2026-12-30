package com.example.data.api

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.HEAD
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Url

/**
 * Contratos REST reales extraídos del paquete modal-asistente-6.0.1-corregido.
 * Rutas verificadas directamente en:
 *  - bankay-modal-asistente.php
 *  - includes/class-bankay-ai-bridge.php
 *  - includes/class-bankay-ai.php
 *  - includes/class-modal-historial.php
 */
interface BankayGenericGateway {
    @HEAD
    suspend fun probeHead(@Url targetUrl: String): Response<Void>

    @GET
    suspend fun probeGet(@Url targetUrl: String): Response<ResponseBody>

    // --- Rutas públicas (sin autenticación) ---
    @GET("wp-json/bankay/v1/ai/health")
    suspend fun getBridgeHealth(): Response<BankayHealthDto>

    @GET("wp-json/bankay/v1/ai/openapi.json")
    suspend fun getOpenApiSpec(): Response<ResponseBody>

    @POST("wp-json/bankay/v1/ai/login-2fa/start")
    suspend fun startLogin2Fa(@Body body: Login2FaStartRequest): Response<Login2FaStartResponse>

    @POST("wp-json/bankay/v1/ai/login-2fa/status")
    suspend fun checkLogin2FaStatus(@Body body: Login2FaStatusRequest): Response<ResponseBody>

    // --- Rutas autenticadas del modal / JARVIS5 (requieren sesión WP + nonce o Authorization) ---
    @POST("wp-json/bankay/v1/portada/chat")
    suspend fun sendPortadaChat(
        @Header("X-WP-Nonce") wpNonce: String? = null,
        @Header("Authorization") authorization: String? = null,
        @Body body: PortadaChatRequest
    ): Response<PortadaChatResponse>

    @GET("wp-json/bankay/v1/portada/history")
    suspend fun getPortadaHistory(
        @Header("X-WP-Nonce") wpNonce: String? = null,
        @Header("Authorization") authorization: String? = null
    ): Response<HistoryResponse>

    @GET("wp-json/bankay/v1/modal/historial")
    suspend fun getModalHistorial(
        @Header("X-WP-Nonce") wpNonce: String? = null,
        @Header("Authorization") authorization: String? = null
    ): Response<HistoryResponse>

    @DELETE("wp-json/bankay/v1/modal/historial")
    suspend fun clearModalHistorial(
        @Header("X-WP-Nonce") wpNonce: String? = null,
        @Header("Authorization") authorization: String? = null
    ): Response<BasicOkResponse>

    @GET("wp-json/bankay/v1/ai/bridge/context")
    suspend fun getBridgeContext(
        @Header("X-WP-Nonce") wpNonce: String? = null,
        @Header("Authorization") authorization: String? = null
    ): Response<ResponseBody>

    @POST("wp-json/bankay/v1/ai/link/create")
    suspend fun createPairingLink(
        @Header("X-WP-Nonce") wpNonce: String? = null,
        @Header("Authorization") authorization: String? = null
    ): Response<LinkCreateResponse>

    // --- Rutas bankay-ai/v1 (requieren manage_options / read) ---
    @GET("wp-json/bankay-ai/v1/status")
    suspend fun getBankayAiStatus(
        @Header("X-WP-Nonce") wpNonce: String? = null,
        @Header("Authorization") authorization: String? = null
    ): Response<BankayAiStatusDto>

    @GET("wp-json/bankay-ai/v1/diagnostics")
    suspend fun getBankayAiDiagnostics(
        @Header("X-WP-Nonce") wpNonce: String? = null,
        @Header("Authorization") authorization: String? = null
    ): Response<BankayAiStatusDto>
}

@JsonClass(generateAdapter = true)
data class BankayHealthDto(
    @Json(name = "ok") val ok: Boolean = false,
    @Json(name = "version") val version: String = "",
    @Json(name = "architecture") val architecture: String = "",
    @Json(name = "telegram_configured") val telegramConfigured: Boolean = false,
    @Json(name = "chatgpt_sync_api") val chatgptSyncApi: Boolean = false,
    @Json(name = "webhook_url") val webhookUrl: String? = null
)

@JsonClass(generateAdapter = true)
data class BankayAiCortexDto(
    @Json(name = "available") val available: Boolean = false,
    @Json(name = "diagnostic") val diagnostic: String? = null,
    @Json(name = "reason") val reason: String? = null
)

@JsonClass(generateAdapter = true)
data class BankayAiStatusDto(
    @Json(name = "schema") val schema: String = "",
    @Json(name = "version") val version: String = "",
    @Json(name = "build") val build: String = "",
    @Json(name = "core_version") val coreVersion: String = "",
    @Json(name = "core_ready") val coreReady: Boolean = false,
    @Json(name = "registered") val registered: Boolean = false,
    @Json(name = "integration_available") val integrationAvailable: Boolean = false,
    @Json(name = "memory") val memory: String? = null,
    @Json(name = "capability_count") val capabilityCount: Int = 0,
    @Json(name = "function_count") val functionCount: Int = 0,
    @Json(name = "cortex") val cortex: BankayAiCortexDto? = null
)

@JsonClass(generateAdapter = true)
data class PortadaChatRequest(
    @Json(name = "text") val text: String
)

@JsonClass(generateAdapter = true)
data class PortadaChatResponse(
    @Json(name = "reply") val reply: String = "",
    @Json(name = "source") val source: String? = null,
    @Json(name = "version") val version: String? = null,
    @Json(name = "code") val code: String? = null
)

@JsonClass(generateAdapter = true)
data class HistoryItemDto(
    @Json(name = "role") val role: String = "bot",
    @Json(name = "body") val body: String = "",
    @Json(name = "at") val at: String? = null
)

@JsonClass(generateAdapter = true)
data class HistoryResponse(
    @Json(name = "items") val items: List<HistoryItemDto> = emptyList(),
    @Json(name = "source") val source: String? = null
)

@JsonClass(generateAdapter = true)
data class BasicOkResponse(
    @Json(name = "ok") val ok: Boolean = false
)

@JsonClass(generateAdapter = true)
data class Login2FaStartRequest(
    @Json(name = "login") val login: String,
    @Json(name = "password") val password: String,
    @Json(name = "remember") val remember: Boolean = true,
    @Json(name = "browser_nonce") val browserNonce: String
)

@JsonClass(generateAdapter = true)
data class Login2FaStartResponse(
    @Json(name = "ok") val ok: Boolean = false,
    @Json(name = "status") val status: String = "",
    @Json(name = "challenge_id") val challengeId: String = "",
    @Json(name = "expires_at") val expiresAt: Long = 0L,
    @Json(name = "message") val message: String = ""
)

@JsonClass(generateAdapter = true)
data class Login2FaStatusRequest(
    @Json(name = "challenge_id") val challengeId: String,
    @Json(name = "browser_nonce") val browserNonce: String
)

@JsonClass(generateAdapter = true)
data class LinkDetailDto(
    @Json(name = "code") val code: String = "",
    @Json(name = "challenge_id") val challengeId: String = "",
    @Json(name = "expires_at") val expiresAt: Long = 0L,
    @Json(name = "delivery_channel") val deliveryChannel: String = "",
    @Json(name = "pairing_url") val pairingUrl: String = ""
)

@JsonClass(generateAdapter = true)
data class LinkCreateResponse(
    @Json(name = "ok") val ok: Boolean = false,
    @Json(name = "link") val link: LinkDetailDto? = null,
    @Json(name = "instructions") val instructions: String = ""
)

data class BankayIntegrationContract(
    val method: String,
    val path: String,
    val authRequirement: String,
    val owningModule: String,
    val purpose: String
)

object BankayArchitectureContracts {
    val realEndpoints: List<BankayIntegrationContract> = listOf(
        BankayIntegrationContract(
            method = "GET",
            path = "/wp-json/bankay/v1/ai/health",
            authRequirement = "Pública",
            owningModule = "BANKAY Core (KRN-07)",
            purpose = "Estado de salud del puente, versión y arquitectura activa."
        ),
        BankayIntegrationContract(
            method = "GET",
            path = "/wp-json/bankay/v1/ai/openapi.json",
            authRequirement = "Pública",
            owningModule = "BANKAY Core (KRN-07)",
            purpose = "Esquema OpenAPI expuesto por BANKAY AI Bridge."
        ),
        BankayIntegrationContract(
            method = "POST",
            path = "/wp-json/bankay/v1/portada/chat",
            authRequirement = "Sesión WP + Nonce / Auth",
            owningModule = "JARVIS HUD (AI-02)",
            purpose = "Chat en vivo: Fase 2-4 → Fase 1 → Agente autónomo con confirmación por huella."
        ),
        BankayIntegrationContract(
            method = "GET",
            path = "/wp-json/bankay/v1/portada/history",
            authRequirement = "Sesión WP + Nonce / Auth",
            owningModule = "JARVIS HUD (AI-02)",
            purpose = "Historial sincronizado (Better Messages o tabla local)."
        ),
        BankayIntegrationContract(
            method = "GET / DEL",
            path = "/wp-json/bankay/v1/modal/historial",
            authRequirement = "Sesión WP + Nonce / Auth",
            owningModule = "JARVIS HUD (AI-02)",
            purpose = "Lectura o limpieza del historial persistente del modal."
        ),
        BankayIntegrationContract(
            method = "GET",
            path = "/wp-json/bankay-ai/v1/status",
            authRequirement = "manage_options",
            owningModule = "OwnAILoader (ML-08)",
            purpose = "Esquema bankay.ai.status.v3, core_ready, cortex, capacidades y funciones."
        ),
        BankayIntegrationContract(
            method = "POST",
            path = "/wp-json/bankay/v1/ai/login-2fa/start",
            authRequirement = "Pública (browser_nonce ≥32)",
            owningModule = "Seguridad (CFG-10)",
            purpose = "Inicio de sesión con reto 2FA entregado por bot Consumer."
        ),
        BankayIntegrationContract(
            method = "POST",
            path = "/wp-json/bankay/v1/ai/link/create",
            authRequirement = "Sesión WP (read)",
            owningModule = "Seguridad (CFG-10)",
            purpose = "Genera código de vinculación seguro con canal Consumer."
        ),
        BankayIntegrationContract(
            method = "GET",
            path = "/wp-json/bankay/v1/own-ai/status",
            authRequirement = "Sesión WP (read)",
            owningModule = "OwnAILoader (ML-08)",
            purpose = "Estado nativo in-process de OwnAILoader (provider, native_ready, reason)."
        ),
        BankayIntegrationContract(
            method = "GET",
            path = "/wp-json/bankay/v1/jarvis-fe/own-ai",
            authRequirement = "Pública",
            owningModule = "OwnAILoader (ML-08)",
            purpose = "Descriptor público del motor nativo bankay_core_native."
        ),
        BankayIntegrationContract(
            method = "GET",
            path = "/wp-json/bankay/v1/market/terminal",
            authRequirement = "Pública",
            owningModule = "Marketplace (MKT-05)",
            purpose = "Fase actual, breadth (alza/baja/flat), sectores y movers del mercado."
        ),
        BankayIntegrationContract(
            method = "POST",
            path = "/wp-json/bankay/v1/market/terminal/refresh",
            authRequirement = "Pública",
            owningModule = "Marketplace (MKT-05)",
            purpose = "Refresca la caché del terminal de mercado y tasas FX."
        ),
        BankayIntegrationContract(
            method = "GET",
            path = "/wp-json/bankay/v1/market/countdown/summary",
            authRequirement = "Pública",
            owningModule = "Marketplace (MKT-05)",
            purpose = "Resumen de órdenes en espera, abiertas y ventanas activas."
        ),
        BankayIntegrationContract(
            method = "GET",
            path = "/wp-json/bankay/v1/mi/matches",
            authRequirement = "Sesión WP",
            owningModule = "Marketplace (MKT-05)",
            purpose = "Matches de inteligencia de mercado del usuario autenticado."
        ),
        BankayIntegrationContract(
            method = "GET",
            path = "/wp-json/bankay-erp/v1/health",
            authRequirement = "Sesión ERP",
            owningModule = "BANKAY ERP (ERP-06)",
            purpose = "Diagnóstico del gateway ERP Command Center (21 módulos)."
        ),
        BankayIntegrationContract(
            method = "GET",
            path = "/wp-json/bankay-erp/v1/workbench/dashboard",
            authRequirement = "Sesión ERP",
            owningModule = "BANKAY ERP (ERP-06)",
            purpose = "Indicadores del tablero operativo ERP según empresa/unidad activa."
        ),
        BankayIntegrationContract(
            method = "GET",
            path = "/wp-json/bankay/v1/roles/capabilities",
            authRequirement = "Sesión WP",
            owningModule = "PRO Command (ADM-04)",
            purpose = "Matriz de las 10 capacidades canónicas multi-rol BANKAY."
        ),
        BankayIntegrationContract(
            method = "GET",
            path = "/wp-json/bankay/v1/roles/audit",
            authRequirement = "bankay_audit_view / admin",
            owningModule = "PRO Command (ADM-04)",
            purpose = "Últimos 100 eventos de auditoría de roles en el servidor."
        ),
        BankayIntegrationContract(
            method = "GET",
            path = "/wp-json/bankay-os/v1/gates",
            authRequirement = "Sesión WP (read)",
            owningModule = "BANKAY Core (KRN-07)",
            purpose = "Lista de imágenes multiboot y salas OS disponibles."
        ),
        BankayIntegrationContract(
            method = "GET",
            path = "/wp-json/bankay-master/v1/status",
            authRequirement = "Permisos admin",
            owningModule = "MARK85 (CMD-03)",
            purpose = "Estado de Master Control, conector y plugins BANKAY activos."
        ),
        BankayIntegrationContract(
            method = "GET",
            path = "/wp-json/bankay-aa/v1/session",
            authRequirement = "Sesión AA",
            owningModule = "MARK85 (CMD-03)",
            purpose = "Snapshot de sesión, estado, turnos y actividad del agente autónomo."
        ),
        BankayIntegrationContract(
            method = "POST",
            path = "/wp-json/bankay-aa/v1/goal",
            authRequirement = "Sesión AA",
            owningModule = "MARK85 (CMD-03)",
            purpose = "Envía un objetivo operativo al agente autónomo."
        ),
        BankayIntegrationContract(
            method = "POST",
            path = "/wp-json/bankay-aa/v1/stop",
            authRequirement = "Sesión AA",
            owningModule = "MARK85 (CMD-03)",
            purpose = "Detención inmediata (STOP) del agente autónomo."
        )
    )
}
