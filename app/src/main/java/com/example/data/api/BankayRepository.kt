package com.example.data.api

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException

sealed interface HealthCheckResult {
    data class Healthy(val dto: BankayHealthDto, val httpCode: Int, val latencyMs: Long) : HealthCheckResult
    data class FallbackHttp(val httpCode: Int, val latencyMs: Long, val detail: String) : HealthCheckResult
    data class Unreachable(val reason: String) : HealthCheckResult
}

sealed interface ApiCallResult<out T> {
    data class Success<T>(val data: T) : ApiCallResult<T>
    data class Failure(val code: Int?, val message: String) : ApiCallResult<Nothing>
}

interface BankayRepository {
    suspend fun checkBridgeHealth(baseUrl: String, requireTls: Boolean): HealthCheckResult

    suspend fun fetchCoreAiStatus(
        baseUrl: String,
        requireTls: Boolean,
        wpNonce: String?,
        authorization: String?
    ): ApiCallResult<BankayAiStatusDto>

    suspend fun sendPortadaChat(
        baseUrl: String,
        requireTls: Boolean,
        wpNonce: String?,
        authorization: String?,
        text: String
    ): ApiCallResult<PortadaChatResponse>

    suspend fun fetchChatHistory(
        baseUrl: String,
        requireTls: Boolean,
        wpNonce: String?,
        authorization: String?
    ): ApiCallResult<HistoryResponse>

    suspend fun clearModalHistory(
        baseUrl: String,
        requireTls: Boolean,
        wpNonce: String?,
        authorization: String?
    ): ApiCallResult<Boolean>
}

class BankayDataRepository : BankayRepository {

    private val okHttpClient by lazy { BankayRestClientFactory.buildOkHttpClient() }

    private fun resolveGateway(baseUrl: String, requireTls: Boolean): Result<BankayGenericGateway> {
        return when (val v = BankayRestClientFactory.validateBaseUrl(baseUrl, requireTls)) {
            is UrlValidationResult.Valid -> Result.success(
                BankayRestClientFactory.createGateway(v.normalizedUrl, okHttpClient)
            )
            is UrlValidationResult.Invalid -> Result.failure(IllegalArgumentException(v.message))
        }
    }

    override suspend fun checkBridgeHealth(
        baseUrl: String,
        requireTls: Boolean
    ): HealthCheckResult = withContext(Dispatchers.IO) {
        val gateway = resolveGateway(baseUrl, requireTls).getOrElse {
            return@withContext HealthCheckResult.Unreachable(it.message ?: "URL no válida")
        }
        val startNanos = System.nanoTime()
        try {
            val response = gateway.getBridgeHealth()
            val latencyMs = ((System.nanoTime() - startNanos) / 1_000_000L).coerceAtLeast(1L)
            val contentType = response.headers()["Content-Type"].orEmpty()
            val body = response.body()
            if (response.isSuccessful && body != null) {
                HealthCheckResult.Healthy(dto = body, httpCode = response.code(), latencyMs = latencyMs)
            } else if (contentType.contains("text/html", ignoreCase = true)) {
                HealthCheckResult.FallbackHttp(
                    httpCode = response.code(),
                    latencyMs = latencyMs,
                    detail = "El hosting devolvió HTML (posible reto anti-bot del proveedor) en vez de JSON en /ai/health."
                )
            } else {
                HealthCheckResult.FallbackHttp(
                    httpCode = response.code(),
                    latencyMs = latencyMs,
                    detail = "El host respondió HTTP ${response.code()} en /wp-json/bankay/v1/ai/health."
                )
            }
        } catch (e: IOException) {
            HealthCheckResult.Unreachable(e.localizedMessage ?: "No se pudo conectar al servidor BANKAY.")
        } catch (e: com.squareup.moshi.JsonDataException) {
            HealthCheckResult.Unreachable("Respuesta no JSON recibida del servidor (posible bloqueo anti-bot de InfinityFree).")
        } catch (e: Exception) {
            HealthCheckResult.Unreachable(e.localizedMessage ?: "Error al consultar /ai/health.")
        }
    }

    override suspend fun fetchCoreAiStatus(
        baseUrl: String,
        requireTls: Boolean,
        wpNonce: String?,
        authorization: String?
    ): ApiCallResult<BankayAiStatusDto> = withContext(Dispatchers.IO) {
        val gateway = resolveGateway(baseUrl, requireTls).getOrElse {
            return@withContext ApiCallResult.Failure(null, it.message ?: "URL no válida")
        }
        try {
            val response = gateway.getBankayAiStatus(
                wpNonce = wpNonce?.takeIf { it.isNotBlank() },
                authorization = authorization?.takeIf { it.isNotBlank() }
            )
            val body = response.body()
            if (response.isSuccessful && body != null) {
                ApiCallResult.Success(body)
            } else {
                ApiCallResult.Failure(
                    code = response.code(),
                    message = "HTTP ${response.code()} en /bankay-ai/v1/status (requiere permisos manage_options)."
                )
            }
        } catch (e: Exception) {
            ApiCallResult.Failure(null, e.localizedMessage ?: "Error al leer estado de BANKAY Core.")
        }
    }

    override suspend fun sendPortadaChat(
        baseUrl: String,
        requireTls: Boolean,
        wpNonce: String?,
        authorization: String?,
        text: String
    ): ApiCallResult<PortadaChatResponse> = withContext(Dispatchers.IO) {
        val gateway = resolveGateway(baseUrl, requireTls).getOrElse {
            return@withContext ApiCallResult.Failure(null, it.message ?: "URL no válida")
        }
        try {
            val response = gateway.sendPortadaChat(
                wpNonce = wpNonce?.takeIf { it.isNotBlank() },
                authorization = authorization?.takeIf { it.isNotBlank() },
                body = PortadaChatRequest(text = text)
            )
            val body = response.body()
            if (response.isSuccessful && body != null) {
                ApiCallResult.Success(body)
            } else {
                val hint = if (response.code() == 401 || response.code() == 403) {
                    "Sesión no autorizada (HTTP ${response.code()}). Verifica Authorization o X-WP-Nonce."
                } else {
                    "HTTP ${response.code()} al contactar /bankay/v1/portada/chat."
                }
                ApiCallResult.Failure(code = response.code(), message = hint)
            }
        } catch (e: Exception) {
            ApiCallResult.Failure(null, e.localizedMessage ?: "Error de red enviando consulta a JARVIS.")
        }
    }

    override suspend fun fetchChatHistory(
        baseUrl: String,
        requireTls: Boolean,
        wpNonce: String?,
        authorization: String?
    ): ApiCallResult<HistoryResponse> = withContext(Dispatchers.IO) {
        val gateway = resolveGateway(baseUrl, requireTls).getOrElse {
            return@withContext ApiCallResult.Failure(null, it.message ?: "URL no válida")
        }
        val nonce = wpNonce?.takeIf { it.isNotBlank() }
        val auth = authorization?.takeIf { it.isNotBlank() }
        try {
            val primary = gateway.getPortadaHistory(wpNonce = nonce, authorization = auth)
            val primaryBody = primary.body()
            if (primary.isSuccessful && primaryBody != null) {
                return@withContext ApiCallResult.Success(primaryBody)
            }
            val fallback = gateway.getModalHistorial(wpNonce = nonce, authorization = auth)
            val fallbackBody = fallback.body()
            if (fallback.isSuccessful && fallbackBody != null) {
                ApiCallResult.Success(fallbackBody.copy(source = fallbackBody.source ?: "local"))
            } else {
                ApiCallResult.Failure(
                    code = primary.code(),
                    message = "No autorizado o historial no disponible (HTTP ${primary.code()})."
                )
            }
        } catch (e: Exception) {
            ApiCallResult.Failure(null, e.localizedMessage ?: "Error al sincronizar historial.")
        }
    }

    override suspend fun clearModalHistory(
        baseUrl: String,
        requireTls: Boolean,
        wpNonce: String?,
        authorization: String?
    ): ApiCallResult<Boolean> = withContext(Dispatchers.IO) {
        val gateway = resolveGateway(baseUrl, requireTls).getOrElse {
            return@withContext ApiCallResult.Failure(null, it.message ?: "URL no válida")
        }
        try {
            val response = gateway.clearModalHistorial(
                wpNonce = wpNonce?.takeIf { it.isNotBlank() },
                authorization = authorization?.takeIf { it.isNotBlank() }
            )
            if (response.isSuccessful) {
                ApiCallResult.Success(true)
            } else {
                ApiCallResult.Failure(response.code(), "HTTP ${response.code()} al borrar historial.")
            }
        } catch (e: Exception) {
            ApiCallResult.Failure(null, e.localizedMessage ?: "Error al limpiar historial remoto.")
        }
    }
}
