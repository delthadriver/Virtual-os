package com.example.data.api

import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

sealed interface UrlValidationResult {
    data class Valid(val normalizedUrl: String) : UrlValidationResult
    data class Invalid(val message: String) : UrlValidationResult
}

/**
 * CookieJar estrictamente en memoria (RAM) compartido entre gateways REST
 * para soportar cookies de sesión WordPress tras aprobar el reto 2FA.
 */
object BankaySessionCookieJar : CookieJar {
    private val store = ConcurrentHashMap<String, MutableList<Cookie>>()

    override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) {
        if (cookies.isEmpty()) return
        val key = url.host
        val current = store.getOrPut(key) { mutableListOf() }
        synchronized(current) {
            cookies.forEach { incoming ->
                current.removeAll { it.name == incoming.name && it.path == incoming.path }
                if (incoming.expiresAt > System.currentTimeMillis()) {
                    current.add(incoming)
                }
            }
        }
    }

    override fun loadForRequest(url: HttpUrl): List<Cookie> {
        val current = store[url.host] ?: return emptyList()
        val now = System.currentTimeMillis()
        synchronized(current) {
            current.removeAll { it.expiresAt <= now }
            return current.filter { it.matches(url) }
        }
    }

    fun hasCookiesFor(baseUrl: String): Boolean {
        val host = baseUrl.toHttpUrlOrNull()?.host ?: return false
        val list = store[host] ?: return false
        synchronized(list) {
            return list.any { it.expiresAt > System.currentTimeMillis() }
        }
    }

    fun clear() {
        store.clear()
    }
}

object BankayRestClientFactory {

    private val sharedOkHttpClient: OkHttpClient by lazy {
        val logging = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BASIC
        }
        OkHttpClient.Builder()
            .cookieJar(BankaySessionCookieJar)
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS)
            .writeTimeout(10, TimeUnit.SECONDS)
            .followRedirects(false)
            .addInterceptor { chain ->
                val req = chain.request().newBuilder()
                    .header("Accept", "application/json")
                    .header("User-Agent", "BANKAY-OS-Android/1.5.2")
                    .build()
                chain.proceed(req)
            }
            .addInterceptor(logging)
            .build()
    }

    fun validateBaseUrl(rawUrl: String, requireTls: Boolean): UrlValidationResult {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty()) {
            return UrlValidationResult.Invalid("No se ingresó una URL base.")
        }
        val parsed = trimmed.toHttpUrlOrNull()
            ?: return UrlValidationResult.Invalid("Formato de URL no válido. Usa por ejemplo https://bankay.infinityfreeapp.com/bankay-os/")
        if (requireTls && !parsed.isHttps) {
            return UrlValidationResult.Invalid("La política de seguridad exige HTTPS.")
        }
        if (parsed.scheme != "https" && parsed.scheme != "http") {
            return UrlValidationResult.Invalid("Solo se admiten esquemas HTTPS/HTTP.")
        }
        val normalized = trimmed.trimEnd('/') + "/"
        return UrlValidationResult.Valid(normalized)
    }

    fun buildOkHttpClient(): OkHttpClient = sharedOkHttpClient

    fun buildMoshi(): Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    fun createGateway(baseUrl: String, client: OkHttpClient = sharedOkHttpClient): BankayGenericGateway {
        val retrofit = Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(client)
            .addConverterFactory(MoshiConverterFactory.create(buildMoshi()))
            .build()
        return retrofit.create(BankayGenericGateway::class.java)
    }

    fun createFusionGateway(baseUrl: String, client: OkHttpClient = sharedOkHttpClient): BankayFusionGateway {
        val retrofit = Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(client)
            .addConverterFactory(MoshiConverterFactory.create(buildMoshi()))
            .build()
        return retrofit.create(BankayFusionGateway::class.java)
    }
}
