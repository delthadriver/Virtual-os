package com.example.data.local

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.BatteryManager
import android.os.Build
import android.os.SystemClock
import com.example.ui.model.LocalDeviceTelemetry
import java.util.Locale

class DeviceTelemetryProvider(private val context: Context) {

    private val sessionStartMs = SystemClock.elapsedRealtime()

    fun snapshot(): LocalDeviceTelemetry {
        val batteryIntent = runCatching {
            context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        }.getOrNull()

        val level = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
        val batteryPercent = if (level >= 0 && scale > 0) (level * 100) / scale else null
        val status = batteryIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL

        val runtime = Runtime.getRuntime()
        val usedBytes = runtime.totalMemory() - runtime.freeMemory()
        val usedMb = (usedBytes / (1024L * 1024L)).coerceAtLeast(1L)
        val maxMb = (runtime.maxMemory() / (1024L * 1024L)).coerceAtLeast(1L)

        val elapsedSec = ((SystemClock.elapsedRealtime() - sessionStartMs) / 1000L).coerceAtLeast(0L)
        val hours = elapsedSec / 3600L
        val minutes = (elapsedSec % 3600L) / 60L
        val seconds = elapsedSec % 60L
        val uptimeLabel = String.format(Locale.US, "%02d:%02d:%02d", hours, minutes, seconds)

        val manufacturer = Build.MANUFACTURER.orEmpty().replaceFirstChar { it.uppercase() }
        val model = Build.MODEL.orEmpty()
        val deviceLabel = "$manufacturer $model".trim().ifEmpty { "Dispositivo Android" }

        return LocalDeviceTelemetry(
            deviceModel = deviceLabel,
            androidVersion = "Android ${Build.VERSION.RELEASE ?: Build.VERSION.SDK_INT}",
            apiLevel = Build.VERSION.SDK_INT,
            batteryPercent = batteryPercent,
            isCharging = isCharging,
            networkTransport = resolveNetworkTransport(),
            appMemoryUsedMb = usedMb,
            appMemoryMaxMb = maxMb,
            uptimeLabel = uptimeLabel
        )
    }

    private fun resolveNetworkTransport(): String {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return "Desconocida"
        val network = cm.activeNetwork ?: return "Sin red"
        val caps = cm.getNetworkCapabilities(network) ?: return "Sin red"
        return when {
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "Ethernet"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "Celular"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN) -> "VPN"
            else -> "Conectada"
        }
    }
}
