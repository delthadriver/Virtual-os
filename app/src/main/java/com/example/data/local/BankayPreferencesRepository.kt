package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ui.model.BankayAppId
import com.example.ui.model.DesktopDensity
import com.example.ui.model.DualChannelMode
import com.example.ui.model.HudAccent
import com.example.ui.model.OsSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.bankayDataStore by preferencesDataStore(name = "bankay_os_preferences")

const val BANKAY_DEFAULT_SERVER_URL = "https://bankay.infinityfreeapp.com/"

class BankayPreferencesRepository(private val context: Context) {

    private object Keys {
        val OPERATOR_ALIAS = stringPreferencesKey("operator_alias")
        val NODE_NAME = stringPreferencesKey("node_name")
        val HUD_ACCENT = stringPreferencesKey("hud_accent")
        val GRID_INTENSITY = floatPreferencesKey("grid_intensity")
        val REDUCED_MOTION = booleanPreferencesKey("reduced_motion")
        val DESKTOP_DENSITY = stringPreferencesKey("desktop_density")
        val PRIVACY_OVERLAY = booleanPreferencesKey("privacy_overlay")
        val REQUIRE_TLS_ONLY = booleanPreferencesKey("require_tls_only")
        val BACKEND_BASE_URL = stringPreferencesKey("backend_base_url")
        val JARVIS_FRONTEND_ENABLED = booleanPreferencesKey("jarvis_frontend_enabled")
        val DUAL_CHANNEL_MODE = stringPreferencesKey("dual_channel_mode")
        val OWN_AI_DUAL_TELEGRAM = booleanPreferencesKey("own_ai_dual_telegram")
        val BOOT_MENU_ENABLED = booleanPreferencesKey("boot_menu_enabled")
        val BOOT_MENU_TIMEOUT = intPreferencesKey("boot_menu_timeout_seconds")
        val BOOT_MENU_DEFAULT_APP = stringPreferencesKey("boot_menu_default_app")
    }

    val settingsFlow: Flow<OsSettings> = context.bankayDataStore.data.map { prefs ->
        val accent = runCatching {
            HudAccent.valueOf(prefs[Keys.HUD_ACCENT] ?: HudAccent.CYAN_ARC.name)
        }.getOrDefault(HudAccent.CYAN_ARC)

        val density = runCatching {
            DesktopDensity.valueOf(prefs[Keys.DESKTOP_DENSITY] ?: DesktopDensity.COMFORTABLE.name)
        }.getOrDefault(DesktopDensity.COMFORTABLE)

        val dualMode = runCatching {
            DualChannelMode.valueOf(prefs[Keys.DUAL_CHANNEL_MODE] ?: DualChannelMode.OPERACIONES.name)
        }.getOrDefault(DualChannelMode.OPERACIONES)

        val bootDefault = runCatching {
            BankayAppId.valueOf(prefs[Keys.BOOT_MENU_DEFAULT_APP] ?: BankayAppId.DESKTOP.name)
        }.getOrDefault(BankayAppId.DESKTOP)

        OsSettings(
            operatorAlias = prefs[Keys.OPERATOR_ALIAS] ?: "Operador",
            nodeName = prefs[Keys.NODE_NAME] ?: "BANKAY-MOBILE-01",
            hudAccent = accent,
            gridIntensity = (prefs[Keys.GRID_INTENSITY] ?: 0.65f).coerceIn(0f, 1f),
            reducedMotion = prefs[Keys.REDUCED_MOTION] ?: false,
            desktopDensity = density,
            privacyOverlayEnabled = prefs[Keys.PRIVACY_OVERLAY] ?: true,
            requireTlsOnly = prefs[Keys.REQUIRE_TLS_ONLY] ?: true,
            backendBaseUrl = prefs[Keys.BACKEND_BASE_URL]?.takeIf { it.isNotBlank() } ?: BANKAY_DEFAULT_SERVER_URL,
            jarvisFrontendEnabled = prefs[Keys.JARVIS_FRONTEND_ENABLED] ?: true,
            dualChannelMode = dualMode,
            ownAiDualTelegramEnabled = prefs[Keys.OWN_AI_DUAL_TELEGRAM] ?: true,
            bootMenuEnabled = prefs[Keys.BOOT_MENU_ENABLED] ?: false,
            bootMenuTimeoutSeconds = (prefs[Keys.BOOT_MENU_TIMEOUT] ?: 30).coerceIn(5, 120),
            bootMenuDefaultApp = bootDefault
        )
    }

    suspend fun saveSettings(settings: OsSettings) {
        context.bankayDataStore.edit { prefs ->
            prefs[Keys.OPERATOR_ALIAS] = settings.operatorAlias.trim().ifEmpty { "Operador" }
            prefs[Keys.NODE_NAME] = settings.nodeName.trim().ifEmpty { "BANKAY-MOBILE-01" }
            prefs[Keys.HUD_ACCENT] = settings.hudAccent.name
            prefs[Keys.GRID_INTENSITY] = settings.gridIntensity.coerceIn(0f, 1f)
            prefs[Keys.REDUCED_MOTION] = settings.reducedMotion
            prefs[Keys.DESKTOP_DENSITY] = settings.desktopDensity.name
            prefs[Keys.PRIVACY_OVERLAY] = settings.privacyOverlayEnabled
            prefs[Keys.REQUIRE_TLS_ONLY] = settings.requireTlsOnly
            prefs[Keys.BACKEND_BASE_URL] = settings.backendBaseUrl.trim()
            prefs[Keys.JARVIS_FRONTEND_ENABLED] = settings.jarvisFrontendEnabled
            prefs[Keys.DUAL_CHANNEL_MODE] = settings.dualChannelMode.name
            prefs[Keys.OWN_AI_DUAL_TELEGRAM] = settings.ownAiDualTelegramEnabled
            prefs[Keys.BOOT_MENU_ENABLED] = settings.bootMenuEnabled
            prefs[Keys.BOOT_MENU_TIMEOUT] = settings.bootMenuTimeoutSeconds.coerceIn(5, 120)
            prefs[Keys.BOOT_MENU_DEFAULT_APP] = settings.bootMenuDefaultApp.name
        }
    }

    suspend fun clearConnectionUrl() {
        context.bankayDataStore.edit { prefs ->
            prefs[Keys.BACKEND_BASE_URL] = ""
        }
    }
}
