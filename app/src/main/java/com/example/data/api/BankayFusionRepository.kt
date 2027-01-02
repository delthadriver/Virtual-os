package com.example.data.api

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/**
 * Repositorio para los contratos de BANKAY-JARVIS-OS-LINUX-FUSION-MGC-1.5.2
 * y los flujos de seguridad 2FA / vinculación Consumer de modal-asistente-6.0.1.
 */
class BankayFusionRepository {

    private val okHttpClient by lazy { BankayRestClientFactory.buildOkHttpClient() }

    private fun resolveGeneric(baseUrl: String, requireTls: Boolean): Result<BankayGenericGateway> =
        when (val v = BankayRestClientFactory.validateBaseUrl(baseUrl, requireTls)) {
            is UrlValidationResult.Valid -> Result.success(
                BankayRestClientFactory.createGateway(v.normalizedUrl, okHttpClient)
            )
            is UrlValidationResult.Invalid -> Result.failure(IllegalArgumentException(v.message))
        }

    private fun resolveFusion(baseUrl: String, requireTls: Boolean): Result<BankayFusionGateway> =
        when (val v = BankayRestClientFactory.validateBaseUrl(baseUrl, requireTls)) {
            is UrlValidationResult.Valid -> Result.success(
                BankayRestClientFactory.createFusionGateway(v.normalizedUrl, okHttpClient)
            )
            is UrlValidationResult.Invalid -> Result.failure(IllegalArgumentException(v.message))
        }

    private fun clean(value: String?): String? = value?.trim()?.takeIf { it.isNotEmpty() }

    // --- OwnAILoader ---
    suspend fun fetchOwnAiStatus(
        baseUrl: String,
        requireTls: Boolean,
        wpNonce: String?,
        authorization: String?
    ): ApiCallResult<OwnAiStatusDto> = withContext(Dispatchers.IO) {
        val api = resolveFusion(baseUrl, requireTls).getOrElse {
            return@withContext ApiCallResult.Failure(null, it.message ?: "URL no válida")
        }
        try {
            val res = api.getOwnAiStatus(clean(wpNonce), clean(authorization))
            val body = res.body()
            if (res.isSuccessful && body != null) {
                ApiCallResult.Success(body)
            } else {
                ApiCallResult.Failure(
                    res.code(),
                    "HTTP ${res.code()} en /bankay/v1/own-ai/status (requiere sesión)."
                )
            }
        } catch (e: Exception) {
            ApiCallResult.Failure(null, e.localizedMessage ?: "Error al consultar OwnAILoader.")
        }
    }

    suspend fun fetchOwnAiDescriptor(
        baseUrl: String,
        requireTls: Boolean
    ): ApiCallResult<OwnAiDescriptorDto> = withContext(Dispatchers.IO) {
        val api = resolveFusion(baseUrl, requireTls).getOrElse {
            return@withContext ApiCallResult.Failure(null, it.message ?: "URL no válida")
        }
        try {
            val res = api.getOwnAiDescriptor()
            val body = res.body()
            if (res.isSuccessful && body != null) {
                ApiCallResult.Success(body)
            } else {
                ApiCallResult.Failure(res.code(), "HTTP ${res.code()} en /jarvis-fe/own-ai.")
            }
        } catch (e: Exception) {
            ApiCallResult.Failure(null, e.localizedMessage ?: "Error consultando descriptor OwnAI.")
        }
    }

    // --- Market Terminal / Countdown / MatchMe ---
    suspend fun fetchMarketTerminal(
        baseUrl: String,
        requireTls: Boolean
    ): ApiCallResult<MarketTerminalDto> = withContext(Dispatchers.IO) {
        val api = resolveFusion(baseUrl, requireTls).getOrElse {
            return@withContext ApiCallResult.Failure(null, it.message ?: "URL no válida")
        }
        try {
            val res = api.getMarketTerminal()
            val body = res.body()
            if (res.isSuccessful && body != null) {
                ApiCallResult.Success(body)
            } else {
                ApiCallResult.Failure(res.code(), "HTTP ${res.code()} en /bankay/v1/market/terminal.")
            }
        } catch (e: Exception) {
            ApiCallResult.Failure(null, e.localizedMessage ?: "Error consultando terminal de mercado.")
        }
    }

    suspend fun fetchOrderBookRaw(
        baseUrl: String,
        requireTls: Boolean,
        productId: Int
    ): ApiCallResult<JSONObject> = fetchRawObject(
        baseUrl = baseUrl,
        requireTls = requireTls,
        pathLabel = "/bankay/v1/market/orderbook/$productId"
    ) { it.getOrderBook(productId) }

    suspend fun refreshMarketTerminal(
        baseUrl: String,
        requireTls: Boolean
    ): ApiCallResult<Boolean> = withContext(Dispatchers.IO) {
        val api = resolveFusion(baseUrl, requireTls).getOrElse {
            return@withContext ApiCallResult.Failure(null, it.message ?: "URL no válida")
        }
        try {
            val res = api.refreshMarketTerminal()
            if (res.isSuccessful) ApiCallResult.Success(true)
            else ApiCallResult.Failure(res.code(), "HTTP ${res.code()} al refrescar caché FX/mercado.")
        } catch (e: Exception) {
            ApiCallResult.Failure(null, e.localizedMessage ?: "Error refrescando terminal.")
        }
    }

    suspend fun fetchMarketCountdown(
        baseUrl: String,
        requireTls: Boolean
    ): ApiCallResult<MarketCountdownSummaryDto> = withContext(Dispatchers.IO) {
        val api = resolveFusion(baseUrl, requireTls).getOrElse {
            return@withContext ApiCallResult.Failure(null, it.message ?: "URL no válida")
        }
        try {
            val res = api.getMarketCountdownSummary()
            val summary = res.body()?.summary
            if (res.isSuccessful && summary != null) {
                ApiCallResult.Success(summary)
            } else {
                ApiCallResult.Failure(res.code(), "HTTP ${res.code()} en /market/countdown/summary.")
            }
        } catch (e: Exception) {
            ApiCallResult.Failure(null, e.localizedMessage ?: "Error consultando ventanas de mercado.")
        }
    }

    suspend fun fetchMiMatchesRaw(
        baseUrl: String,
        requireTls: Boolean,
        wpNonce: String?,
        authorization: String?
    ): ApiCallResult<JSONObject> = fetchRawObject(
        baseUrl = baseUrl,
        requireTls = requireTls,
        pathLabel = "/bankay/v1/mi/matches"
    ) { it.getMiMatches(clean(wpNonce), clean(authorization)) }

    // --- ERP Command Center ---
    suspend fun fetchErpHealthRaw(
        baseUrl: String,
        requireTls: Boolean,
        wpNonce: String?,
        authorization: String?
    ): ApiCallResult<JSONObject> = fetchRawObject(
        baseUrl = baseUrl,
        requireTls = requireTls,
        pathLabel = "/bankay-erp/v1/health"
    ) { it.getErpHealth(clean(wpNonce), clean(authorization)) }

    suspend fun fetchErpDashboardRaw(
        baseUrl: String,
        requireTls: Boolean,
        wpNonce: String?,
        authorization: String?
    ): ApiCallResult<JSONObject> = fetchRawObject(
        baseUrl = baseUrl,
        requireTls = requireTls,
        pathLabel = "/bankay-erp/v1/workbench/dashboard"
    ) { it.getErpDashboard(clean(wpNonce), clean(authorization)) }

    // --- PRO Command / Roles / Gates ---
    suspend fun fetchRoleCapabilities(
        baseUrl: String,
        requireTls: Boolean,
        wpNonce: String?,
        authorization: String?
    ): ApiCallResult<RoleCapabilitiesDto> = withContext(Dispatchers.IO) {
        val api = resolveFusion(baseUrl, requireTls).getOrElse {
            return@withContext ApiCallResult.Failure(null, it.message ?: "URL no válida")
        }
        try {
            val res = api.getRoleCapabilities(clean(wpNonce), clean(authorization))
            val body = res.body()
            if (res.isSuccessful && body != null) {
                ApiCallResult.Success(body)
            } else {
                ApiCallResult.Failure(res.code(), "HTTP ${res.code()} en /roles/capabilities.")
            }
        } catch (e: Exception) {
            ApiCallResult.Failure(null, e.localizedMessage ?: "Error leyendo capacidades de rol.")
        }
    }

    suspend fun fetchRoleAuditArray(
        baseUrl: String,
        requireTls: Boolean,
        wpNonce: String?,
        authorization: String?
    ): ApiCallResult<JSONArray> = withContext(Dispatchers.IO) {
        val api = resolveFusion(baseUrl, requireTls).getOrElse {
            return@withContext ApiCallResult.Failure(null, it.message ?: "URL no válida")
        }
        try {
            val res = api.getRoleAudit(clean(wpNonce), clean(authorization))
            if (!res.isSuccessful) {
                return@withContext ApiCallResult.Failure(
                    res.code(),
                    "HTTP ${res.code()} en /roles/audit (requiere bankay_audit_view o admin)."
                )
            }
            val raw = res.body()?.string().orEmpty().trim()
            val arr = if (raw.startsWith("[")) JSONArray(raw) else JSONArray()
            ApiCallResult.Success(arr)
        } catch (e: Exception) {
            ApiCallResult.Failure(null, e.localizedMessage ?: "Error leyendo auditoría remota.")
        }
    }

    suspend fun fetchOsGatesRaw(
        baseUrl: String,
        requireTls: Boolean,
        wpNonce: String?,
        authorization: String?
    ): ApiCallResult<JSONObject> = fetchRawObject(
        baseUrl = baseUrl,
        requireTls = requireTls,
        pathLabel = "/bankay-os/v1/gates"
    ) { it.getOsGates(clean(wpNonce), clean(authorization)) }

    // --- MARK85 / Master Control / Autonomous Agent ---
    suspend fun fetchMasterControlStatus(
        baseUrl: String,
        requireTls: Boolean,
        wpNonce: String?,
        authorization: String?
    ): ApiCallResult<MasterControlStatusDto> = withContext(Dispatchers.IO) {
        val api = resolveFusion(baseUrl, requireTls).getOrElse {
            return@withContext ApiCallResult.Failure(null, it.message ?: "URL no válida")
        }
        try {
            val res = api.getMasterControlStatus(clean(wpNonce), clean(authorization))
            val body = res.body()
            if (res.isSuccessful && body != null) {
                ApiCallResult.Success(body)
            } else {
                ApiCallResult.Failure(res.code(), "HTTP ${res.code()} en /bankay-master/v1/status.")
            }
        } catch (e: Exception) {
            ApiCallResult.Failure(null, e.localizedMessage ?: "Error leyendo Master Control.")
        }
    }

    suspend fun fetchAutonomousSessionRaw(
        baseUrl: String,
        requireTls: Boolean,
        wpNonce: String?,
        authorization: String?
    ): ApiCallResult<JSONObject> = fetchRawObject(
        baseUrl = baseUrl,
        requireTls = requireTls,
        pathLabel = "/bankay-aa/v1/session"
    ) { it.getAutonomousSession(clean(wpNonce), clean(authorization)) }

    data class AutonomousGoalOutcome(
        val message: String,
        val status: String,
        val approvalToken: String? = null
    )

    suspend fun sendAutonomousGoal(
        baseUrl: String,
        requireTls: Boolean,
        wpNonce: String?,
        authorization: String?,
        goal: String
    ): ApiCallResult<AutonomousGoalOutcome> = withContext(Dispatchers.IO) {
        val api = resolveFusion(baseUrl, requireTls).getOrElse {
            return@withContext ApiCallResult.Failure(null, it.message ?: "URL no válida")
        }
        try {
            val res = api.sendAutonomousGoal(
                clean(wpNonce),
                clean(authorization),
                AutonomousGoalRequest(goal = goal)
            )
            if (!res.isSuccessful) {
                return@withContext ApiCallResult.Failure(res.code(), "HTTP ${res.code()} al enviar objetivo a /bankay-aa/v1/goal.")
            }
            val raw = res.body()?.string().orEmpty()
            val obj = runCatching { JSONObject(raw) }.getOrNull()
            val status = obj?.optString("status").orEmpty()
            val token = obj?.optString("token")?.takeIf { it.isNotBlank() }
                ?: obj?.optJSONObject("pending")?.optString("token")?.takeIf { it.isNotBlank() }
            val msg = obj?.optString("reply").orEmpty()
                .ifBlank { obj?.optString("message").orEmpty() }
                .ifBlank { obj?.optString("summary").orEmpty() }
                .ifBlank { status }
                .ifBlank { "Objetivo enviado al agente autónomo." }
            ApiCallResult.Success(AutonomousGoalOutcome(message = msg, status = status, approvalToken = token))
        } catch (e: Exception) {
            ApiCallResult.Failure(null, e.localizedMessage ?: "Error enviando objetivo autónomo.")
        }
    }

    suspend fun stopAutonomousAgent(
        baseUrl: String,
        requireTls: Boolean,
        wpNonce: String?,
        authorization: String?
    ): ApiCallResult<Boolean> = withContext(Dispatchers.IO) {
        val api = resolveFusion(baseUrl, requireTls).getOrElse {
            return@withContext ApiCallResult.Failure(null, it.message ?: "URL no válida")
        }
        try {
            val res = api.stopAutonomousAgent(clean(wpNonce), clean(authorization))
            if (res.isSuccessful) ApiCallResult.Success(true)
            else ApiCallResult.Failure(res.code(), "HTTP ${res.code()} al detener agente autónomo.")
        } catch (e: Exception) {
            ApiCallResult.Failure(null, e.localizedMessage ?: "Error deteniendo agente autónomo.")
        }
    }

    suspend fun fetchAutonomousSkillsRaw(
        baseUrl: String,
        requireTls: Boolean,
        wpNonce: String?,
        authorization: String?
    ): ApiCallResult<JSONObject> = fetchRawObject(
        baseUrl = baseUrl,
        requireTls = requireTls,
        pathLabel = "/bankay-aa/v1/skills"
    ) { it.getAutonomousSkills(clean(wpNonce), clean(authorization)) }

    suspend fun fetchAutonomousToolsArray(
        baseUrl: String,
        requireTls: Boolean,
        wpNonce: String?,
        authorization: String?
    ): ApiCallResult<JSONArray> = withContext(Dispatchers.IO) {
        val api = resolveFusion(baseUrl, requireTls).getOrElse {
            return@withContext ApiCallResult.Failure(null, it.message ?: "URL no válida")
        }
        try {
            val res = api.getAutonomousTools(clean(wpNonce), clean(authorization))
            if (!res.isSuccessful) {
                return@withContext ApiCallResult.Failure(res.code(), "HTTP ${res.code()} en /bankay-aa/v1/tools.")
            }
            val raw = res.body()?.string().orEmpty().trim()
            val arr = when {
                raw.startsWith("[") -> JSONArray(raw)
                raw.startsWith("{") -> JSONObject(raw).optJSONArray("tools") ?: JSONArray()
                else -> JSONArray()
            }
            ApiCallResult.Success(arr)
        } catch (e: Exception) {
            ApiCallResult.Failure(null, e.localizedMessage ?: "Error leyendo herramientas del agente.")
        }
    }

    suspend fun runAutonomousSkill(
        baseUrl: String,
        requireTls: Boolean,
        wpNonce: String?,
        authorization: String?,
        skillId: String
    ): ApiCallResult<AutonomousGoalOutcome> = withContext(Dispatchers.IO) {
        val api = resolveFusion(baseUrl, requireTls).getOrElse {
            return@withContext ApiCallResult.Failure(null, it.message ?: "URL no válida")
        }
        try {
            val res = api.runAutonomousSkill(
                clean(wpNonce),
                clean(authorization),
                AutonomousSkillRunRequest(skill = skillId)
            )
            if (!res.isSuccessful) {
                return@withContext ApiCallResult.Failure(res.code(), "HTTP ${res.code()} al ejecutar habilidad $skillId.")
            }
            val raw = res.body()?.string().orEmpty()
            val obj = runCatching { JSONObject(raw) }.getOrNull()
            val status = obj?.optString("status").orEmpty()
            val token = obj?.optString("token")?.takeIf { it.isNotBlank() }
            val msg = obj?.optString("message").orEmpty()
                .ifBlank { obj?.optString("summary").orEmpty() }
                .ifBlank { obj?.optString("reply").orEmpty() }
                .ifBlank { "Habilidad '$skillId' ejecutada." }
            ApiCallResult.Success(AutonomousGoalOutcome(message = msg, status = status, approvalToken = token))
        } catch (e: Exception) {
            ApiCallResult.Failure(null, e.localizedMessage ?: "Error ejecutando habilidad.")
        }
    }

    suspend fun approveAutonomousToken(
        baseUrl: String,
        requireTls: Boolean,
        wpNonce: String?,
        authorization: String?,
        token: String
    ): ApiCallResult<String> = decideAutonomousToken(
        baseUrl = baseUrl,
        requireTls = requireTls,
        pathLabel = "/bankay-aa/v1/approve"
    ) { it.approveAutonomousToken(clean(wpNonce), clean(authorization), AutonomousTokenRequest(token)) }

    suspend fun rejectAutonomousToken(
        baseUrl: String,
        requireTls: Boolean,
        wpNonce: String?,
        authorization: String?,
        token: String
    ): ApiCallResult<String> = decideAutonomousToken(
        baseUrl = baseUrl,
        requireTls = requireTls,
        pathLabel = "/bankay-aa/v1/reject"
    ) { it.rejectAutonomousToken(clean(wpNonce), clean(authorization), AutonomousTokenRequest(token)) }

    private suspend fun decideAutonomousToken(
        baseUrl: String,
        requireTls: Boolean,
        pathLabel: String,
        call: suspend (BankayFusionGateway) -> retrofit2.Response<okhttp3.ResponseBody>
    ): ApiCallResult<String> = withContext(Dispatchers.IO) {
        val api = resolveFusion(baseUrl, requireTls).getOrElse {
            return@withContext ApiCallResult.Failure(null, it.message ?: "URL no válida")
        }
        try {
            val res = call(api)
            if (!res.isSuccessful) {
                return@withContext ApiCallResult.Failure(res.code(), "HTTP ${res.code()} en $pathLabel.")
            }
            val raw = res.body()?.string().orEmpty()
            val obj = runCatching { JSONObject(raw) }.getOrNull()
            val msg = obj?.optString("message").orEmpty()
                .ifBlank { obj?.optString("reply").orEmpty() }
                .ifBlank { obj?.optString("summary").orEmpty() }
                .ifBlank { if (pathLabel.endsWith("approve")) "Acción aprobada y ejecutada." else "Acción rechazada." }
            ApiCallResult.Success(msg)
        } catch (e: Exception) {
            ApiCallResult.Failure(null, e.localizedMessage ?: "Error en $pathLabel.")
        }
    }

    // --- Seguridad: 2FA Login & Consumer Pairing Link ---
    suspend fun createPairingLink(
        baseUrl: String,
        requireTls: Boolean,
        wpNonce: String?,
        authorization: String?
    ): ApiCallResult<LinkCreateResponse> = withContext(Dispatchers.IO) {
        val api = resolveGeneric(baseUrl, requireTls).getOrElse {
            return@withContext ApiCallResult.Failure(null, it.message ?: "URL no válida")
        }
        try {
            val res = api.createPairingLink(clean(wpNonce), clean(authorization))
            val body = res.body()
            if (res.isSuccessful && body != null) {
                ApiCallResult.Success(body)
            } else {
                ApiCallResult.Failure(res.code(), "HTTP ${res.code()} al crear enlace en /ai/link/create.")
            }
        } catch (e: Exception) {
            ApiCallResult.Failure(null, e.localizedMessage ?: "Error generando código de vinculación.")
        }
    }

    suspend fun startLogin2Fa(
        baseUrl: String,
        requireTls: Boolean,
        login: String,
        password: String,
        browserNonce: String
    ): ApiCallResult<Login2FaStartResponse> = withContext(Dispatchers.IO) {
        val api = resolveGeneric(baseUrl, requireTls).getOrElse {
            return@withContext ApiCallResult.Failure(null, it.message ?: "URL no válida")
        }
        try {
            val res = api.startLogin2Fa(
                Login2FaStartRequest(
                    login = login,
                    password = password,
                    remember = true,
                    browserNonce = browserNonce
                )
            )
            val body = res.body()
            if (res.isSuccessful && body != null) {
                ApiCallResult.Success(body)
            } else {
                ApiCallResult.Failure(res.code(), "HTTP ${res.code()} en /ai/login-2fa/start.")
            }
        } catch (e: Exception) {
            ApiCallResult.Failure(null, e.localizedMessage ?: "Error iniciando reto 2FA.")
        }
    }

    suspend fun checkLogin2FaStatus(
        baseUrl: String,
        requireTls: Boolean,
        challengeId: String,
        browserNonce: String
    ): ApiCallResult<JSONObject> = withContext(Dispatchers.IO) {
        val api = resolveGeneric(baseUrl, requireTls).getOrElse {
            return@withContext ApiCallResult.Failure(null, it.message ?: "URL no válida")
        }
        try {
            val res = api.checkLogin2FaStatus(
                Login2FaStatusRequest(
                    challengeId = challengeId,
                    browserNonce = browserNonce
                )
            )
            if (!res.isSuccessful) {
                return@withContext ApiCallResult.Failure(res.code(), "HTTP ${res.code()} en /ai/login-2fa/status.")
            }
            val raw = res.body()?.string().orEmpty()
            ApiCallResult.Success(runCatching { JSONObject(raw) }.getOrDefault(JSONObject()))
        } catch (e: Exception) {
            ApiCallResult.Failure(null, e.localizedMessage ?: "Error consultando estado 2FA.")
        }
    }

    private suspend fun fetchRawObject(
        baseUrl: String,
        requireTls: Boolean,
        pathLabel: String,
        call: suspend (BankayFusionGateway) -> retrofit2.Response<okhttp3.ResponseBody>
    ): ApiCallResult<JSONObject> = withContext(Dispatchers.IO) {
        val api = resolveFusion(baseUrl, requireTls).getOrElse {
            return@withContext ApiCallResult.Failure(null, it.message ?: "URL no válida")
        }
        try {
            val res = call(api)
            if (!res.isSuccessful) {
                return@withContext ApiCallResult.Failure(res.code(), "HTTP ${res.code()} en $pathLabel.")
            }
            val raw = res.body()?.string().orEmpty().trim()
            if (raw.startsWith("<")) {
                return@withContext ApiCallResult.Failure(res.code(), "El servidor devolvió HTML en $pathLabel (verifica la URL base o credenciales).")
            }
            val obj = if (raw.startsWith("{")) JSONObject(raw) else JSONObject()
            ApiCallResult.Success(obj)
        } catch (e: Exception) {
            ApiCallResult.Failure(null, e.localizedMessage ?: "Error consultando $pathLabel.")
        }
    }
}
