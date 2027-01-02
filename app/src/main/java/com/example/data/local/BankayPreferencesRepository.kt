package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ui.model.DesktopDensity
import com.example.ui.model.HudAccent
import com.example.ui.model.OsSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.bankayDataStore by preferencesDataStore(name = "bankay_os_preferences")

const val BANKAY_DEFAULT_SERVER_URL = "https://bankay.infinityfreeapp.com/bankay-os/"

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
    }

    val settingsFlow: Flow<OsSettings> = context.bankayDataStore.data.map { prefs ->
        val accent = runCatching {
            HudAccent.valueOf(prefs[Keys.HUD_ACCENT] ?: HudAccent.CYAN_ARC.name)
        }.getOrDefault(HudAccent.CYAN_ARC)

        val density = runCatching {
            DesktopDensity.valueOf(prefs[Keys.DESKTOP_DENSITY] ?: DesktopDensity.COMFORTABLE.name)
        }.getOrDefault(DesktopDensity.COMFORTABLE)

        OsSettings(
            operatorAlias = prefs[Keys.OPERATOR_ALIAS] ?: "Operador",
            nodeName = prefs[Keys.NODE_NAME] ?: "BANKAY-MOBILE-01",
            hudAccent = accent,
            gridIntensity = (prefs[Keys.GRID_INTENSITY] ?: 0.65f).coerceIn(0f, 1f),
            reducedMotion = prefs[Keys.REDUCED_MOTION] ?: false,
            desktopDensity = density,
            privacyOverlayEnabled = prefs[Keys.PRIVACY_OVERLAY] ?: true,
            requireTlsOnly = prefs[Keys.REQUIRE_TLS_ONLY] ?: true,
            backendBaseUrl = prefs[Keys.BACKEND_BASE_URL]?.takeIf { it.isNotBlank() } ?: BANKAY_DEFAULT_SERVER_URL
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
        }
    }

    suspend fun clearConnectionUrl() {
        context.bankayDataStore.edit { prefs ->
            prefs[Keys.BACKEND_BASE_URL] = ""
        }
    }
}
