package com.example.data.local

import android.app.SearchManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.AlarmClock
import android.provider.Settings
import com.example.ui.model.BankayAppId
import java.text.Normalizer
import java.util.Locale

sealed interface DeviceCommandResult {
    data class Handled(val spokenReply: String, val moduleToOpen: BankayAppId? = null) : DeviceCommandResult
    data object ForwardToBackend : DeviceCommandResult
    data object ApprovePendingToken : DeviceCommandResult
    data object RejectPendingToken : DeviceCommandResult
}

/**
 * Zero-permission local Android action router for JARVIS Voice & Text commands.
 * Never uses AccessibilityService, READ_SMS/SEND_SMS, READ_CALL_LOG, or NotificationListener.
 * Actions outside this device scope are forwarded straight to the real BANKAY Core backend.
 */
class DeviceCommandRouter(private val context: Context) {

    fun route(
        rawCommand: String,
        installedApps: List<InstalledDeviceApp>,
        hasPendingApprovalToken: Boolean,
        onLaunchDeviceApp: (InstalledDeviceApp) -> Unit
    ): DeviceCommandResult {
        val text = rawCommand.trim()
        val norm = normalize(text)

        if (norm.isBlank()) return DeviceCommandResult.ForwardToBackend

        // 1. Voice confirmation parity when Autonomous Agent returned awaiting_approval token
        if (hasPendingApprovalToken) {
            if (norm in setOf("confirmar", "aprobar", "si confirmar", "si aprobar", "dale", "ejecutar", "autorizar")) {
                return DeviceCommandResult.ApprovePendingToken
            }
            if (norm in setOf("cancelar", "rechazar", "no cancelar", "abortar", "detener")) {
                return DeviceCommandResult.RejectPendingToken
            }
        }

        // 2. Open BANKAY OS internal modules
        val openPrefix = Regex("^(?:abre|abrir|inicia|iniciar|muestra|mostrar|ve a|ir a)\\s+(?:el |la |los |las )?(.+)$")
        val openTarget = openPrefix.find(norm)?.groupValues?.getOrNull(1)?.trim()

        if (openTarget != null) {
            when {
                openTarget.contains("escritorio") || openTarget.contains("desktop") || openTarget.contains("inicio") ->
                    return DeviceCommandResult.Handled("Volviendo al escritorio de BANKAY.", BankayAppId.DESKTOP)
                openTarget.contains("mark85") || openTarget.contains("mark 85") || openTarget.contains("agente") ->
                    return DeviceCommandResult.Handled("Abriendo MARK85 y el agente autónomo.", BankayAppId.MARK85)
                openTarget.contains("erp") || openTarget.contains("contabilidad") || openTarget.contains("nomina") ->
                    return DeviceCommandResult.Handled("Abriendo BANKAY ERP.", BankayAppId.ERP)
                openTarget.contains("mercado") || openTarget.contains("market") ->
                    return DeviceCommandResult.Handled("Abriendo BANKAY Marketplace.", BankayAppId.MARKETPLACE)
                openTarget.contains("ownai") || openTarget.contains("own ai") || openTarget.contains("cargador ia") ->
                    return DeviceCommandResult.Handled("Abriendo OwnAILoader.", BankayAppId.OWN_AI_LOADER)
                openTarget.contains("pro command") || openTarget.contains("roles") ->
                    return DeviceCommandResult.Handled("Abriendo PRO Command Center.", BankayAppId.PRO_COMMAND)
                openTarget.contains("core") || openTarget.contains("nucleo") ->
                    return DeviceCommandResult.Handled("Abriendo BANKAY Core.", BankayAppId.CORE)
                openTarget.contains("servicio") || openTarget.contains("plugin") || openTarget.contains("capacidad") || openTarget.contains("arbol") ->
                    return DeviceCommandResult.Handled("Abriendo el Árbol de Servicios.", BankayAppId.SERVICE_TREE)
                openTarget.contains("tienda") || openTarget.contains("vendedor") || openTarget.contains("dokan") ->
                    return DeviceCommandResult.Handled("Abriendo Tienda y Vendedores.", BankayAppId.STOREFRONT)
                openTarget.contains("delivery") || openTarget.contains("reparto") || openTarget.contains("envio") ->
                    return DeviceCommandResult.Handled("Abriendo Delivery Unificado.", BankayAppId.DELIVERY)
                openTarget.contains("mision") || openTarget.contains("consejo") || openTarget.contains("site") || openTarget.contains("diagnostico") ->
                    return DeviceCommandResult.Handled("Abriendo JARVIS5 y Consejo IA.", BankayAppId.COUNCIL_OPS)
                openTarget.contains("ajustes del telefono") || openTarget.contains("configuracion del telefono") -> {
                    launchIntent(Intent(Settings.ACTION_SETTINGS))
                    return DeviceCommandResult.Handled("Abriendo ajustes del teléfono.")
                }
                openTarget.contains("wifi") || openTarget.contains("wi fi") -> {
                    launchIntent(Intent(Settings.ACTION_WIFI_SETTINGS))
                    return DeviceCommandResult.Handled("Abriendo ajustes de Wi-Fi.")
                }
                openTarget.contains("bluetooth") -> {
                    launchIntent(Intent(Settings.ACTION_BLUETOOTH_SETTINGS))
                    return DeviceCommandResult.Handled("Abriendo ajustes de Bluetooth.")
                }
                openTarget.contains("pantalla") || openTarget.contains("brillo") -> {
                    launchIntent(Intent(Settings.ACTION_DISPLAY_SETTINGS))
                    return DeviceCommandResult.Handled("Abriendo ajustes de pantalla.")
                }
                openTarget.contains("ajustes") || openTarget.contains("configuracion") ->
                    return DeviceCommandResult.Handled("Abriendo Configuración de BANKAY.", BankayAppId.SETTINGS)
            }

            // 3. Open any installed Android app matching the spoken label
            val matchedApp = installedApps.firstOrNull { app ->
                val appNorm = normalize(app.label)
                appNorm == openTarget || appNorm.contains(openTarget) || openTarget.contains(appNorm)
            }
            if (matchedApp != null) {
                onLaunchDeviceApp(matchedApp)
                return DeviceCommandResult.Handled("Abriendo ${matchedApp.label}.")
            }
        }

        // 4. Phone dialer (ACTION_DIAL only — user confirms call, zero sensitive permissions)
        val callRegex = Regex("^(?:llama|llamar|marca|marcar)(?:\\s+a|\\s+al)?\\s*([0-9+\\-\\s]{3,})$")
        val phoneNumber = callRegex.find(norm)?.groupValues?.getOrNull(1)?.replace("\\s+".toRegex(), "")
        if (phoneNumber != null) {
            val ok = launchIntent(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phoneNumber")))
            return if (ok) {
                DeviceCommandResult.Handled("Preparando llamada al $phoneNumber en el marcador.")
            } else {
                DeviceCommandResult.Handled("No hay marcador telefónico disponible en este dispositivo.")
            }
        }
        if (norm.startsWith("llama ") || norm.startsWith("llamar ") || norm == "abrir telefono") {
            launchIntent(Intent(Intent.ACTION_DIAL))
            return DeviceCommandResult.Handled("Abriendo el marcador telefónico.")
        }

        // 5. SMS composer (ACTION_SENDTO only — zero SMS permissions)
        if (norm.contains("enviar sms") || norm.contains("envia sms") || norm.contains("enviar un mensaje") || norm.contains("escribe un mensaje")) {
            launchIntent(Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:")))
            return DeviceCommandResult.Handled("Abriendo la aplicación de mensajes.")
        }

        // 6. Alarm (zero-permission system intent)
        val alarmRegex = Regex("alarma.*?(\\d{1,2})(?::(\\d{2}))?")
        val alarmMatch = alarmRegex.find(norm)
        if (alarmMatch != null && (norm.contains("pon") || norm.contains("crear") || norm.contains("fija") || norm.contains("programa"))) {
            val hour = alarmMatch.groupValues[1].toIntOrNull()?.coerceIn(0, 23) ?: 7
            val minute = alarmMatch.groupValues.getOrNull(2)?.toIntOrNull()?.coerceIn(0, 59) ?: 0
            val intent = Intent(AlarmClock.ACTION_SET_ALARM).apply {
                putExtra(AlarmClock.EXTRA_HOUR, hour)
                putExtra(AlarmClock.EXTRA_MINUTES, minute)
                putExtra(AlarmClock.EXTRA_MESSAGE, "BANKAY OS")
            }
            if (launchIntent(intent)) {
                return DeviceCommandResult.Handled("Configurando alarma a las %02d:%02d.".format(hour, minute))
            }
        }

        // 7. Timer
        val timerRegex = Regex("temporizador.*?(\\d{1,3})\\s*(segundo|segundos|minuto|minutos|hora|horas)")
        val timerMatch = timerRegex.find(norm)
        if (timerMatch != null) {
            val qty = timerMatch.groupValues[1].toIntOrNull() ?: 1
            val unit = timerMatch.groupValues[2]
            val seconds = when {
                unit.startsWith("hora") -> qty * 3600
                unit.startsWith("min") -> qty * 60
                else -> qty
            }
            val intent = Intent(AlarmClock.ACTION_SET_TIMER).apply {
                putExtra(AlarmClock.EXTRA_LENGTH, seconds)
                putExtra(AlarmClock.EXTRA_MESSAGE, "BANKAY OS")
            }
            if (launchIntent(intent)) {
                return DeviceCommandResult.Handled("Temporizador de $qty $unit preparado.")
            }
        }

        // 8. Web search
        val searchRegex = Regex("^(?:busca en internet|busca en google|googlea|buscar en web)\\s+(.+)$")
        val query = searchRegex.find(norm)?.groupValues?.getOrNull(1)?.trim()
        if (!query.isNullOrBlank()) {
            val intent = Intent(Intent.ACTION_WEB_SEARCH).apply {
                putExtra(SearchManager.QUERY, query)
            }
            val launched = launchIntent(intent) || launchIntent(
                Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/search?q=${Uri.encode(query)}"))
            )
            if (launched) {
                return DeviceCommandResult.Handled("Buscando \"$query\" en la web.")
            }
        }

        return DeviceCommandResult.ForwardToBackend
    }

    private fun launchIntent(intent: Intent): Boolean = runCatching {
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
        true
    }.getOrDefault(false)

    private fun normalize(input: String): String {
        val decomposed = Normalizer.normalize(input.lowercase(Locale.ROOT), Normalizer.Form.NFD)
        return decomposed.replace("\\p{InCombiningDiacriticalMarks}+".toRegex(), "").trim()
    }
}
