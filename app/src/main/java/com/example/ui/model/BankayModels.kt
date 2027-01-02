package com.example.ui.model

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountTree
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.BusinessCenter
import androidx.compose.material.icons.outlined.DesktopWindows
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.Radar
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.data.local.BANKAY_DEFAULT_SERVER_URL
import com.example.data.local.InstalledDeviceApp
import com.example.data.local.JarvisVoiceState

enum class HudAccent(val displayName: String, val code: String) {
    CYAN_ARC("Cian Arc", "ARC-01"),
    REACTOR_BLUE("Azul Reactor", "ARC-02"),
    TACTICAL_AMBER("Ámbar Táctico", "MK-85"),
    CORE_EMERALD("Esmeralda Core", "CORE-04")
}

enum class DesktopDensity(val displayName: String, val compactColumns: Int) {
    COMFORTABLE("Amplia", 3),
    COMPACT("Compacta", 4)
}

enum class DualChannelMode(val label: String, val shortLabel: String) {
    OPERACIONES("Operaciones / Admin", "OPS"),
    CONSUMIDOR("Consumidor", "CONS")
}

enum class BankayAppCategory(val label: String) {
    CORE("Núcleo"),
    COMMAND("Mando"),
    ENTERPRISE("Empresa"),
    SYSTEM("Sistema")
}

enum class BankayAppId(
    val title: String,
    val shortTitle: String,
    val code: String,
    val subtitle: String,
    val category: BankayAppCategory,
    val icon: ImageVector,
    val pinnedToDock: Boolean,
    val requiresBackend: Boolean,
    val requiresOwnAi: Boolean
) {
    DESKTOP(
        title = "BANKAY Desktop",
        shortTitle = "Desktop",
        code = "OS-01",
        subtitle = "Escritorio virtual del ecosistema",
        category = BankayAppCategory.CORE,
        icon = Icons.Outlined.DesktopWindows,
        pinnedToDock = true,
        requiresBackend = false,
        requiresOwnAi = false
    ),
    JARVIS_HUD(
        title = "JARVIS HUD",
        shortTitle = "JARVIS",
        code = "AI-02",
        subtitle = "Canal /bankay/v1/portada/chat",
        category = BankayAppCategory.CORE,
        icon = Icons.Outlined.Radar,
        pinnedToDock = true,
        requiresBackend = true,
        requiresOwnAi = true
    ),
    MARK85(
        title = "MARK85 Command Center",
        shortTitle = "MARK85",
        code = "CMD-03",
        subtitle = "Fase 1–4 + Agente autónomo",
        category = BankayAppCategory.COMMAND,
        icon = Icons.Outlined.Shield,
        pinnedToDock = true,
        requiresBackend = true,
        requiresOwnAi = false
    ),
    PRO_COMMAND(
        title = "PRO Command Center",
        shortTitle = "PRO CMD",
        code = "ADM-04",
        subtitle = "Roles, políticas y auditoría",
        category = BankayAppCategory.COMMAND,
        icon = Icons.Outlined.AdminPanelSettings,
        pinnedToDock = false,
        requiresBackend = true,
        requiresOwnAi = false
    ),
    MARKETPLACE(
        title = "Marketplace Intelligence",
        shortTitle = "Market MI",
        code = "MKT-05",
        subtitle = "Terminal, Exchange, FX, Match Me y Liga",
        category = BankayAppCategory.ENTERPRISE,
        icon = Icons.Outlined.Storefront,
        pinnedToDock = true,
        requiresBackend = true,
        requiresOwnAi = false
    ),
    ERP(
        title = "BANKAY ERP",
        shortTitle = "ERP",
        code = "ERP-06",
        subtitle = "Módulos empresariales y contabilidad",
        category = BankayAppCategory.ENTERPRISE,
        icon = Icons.Outlined.BusinessCenter,
        pinnedToDock = false,
        requiresBackend = true,
        requiresOwnAi = false
    ),
    CORE(
        title = "BANKAY Core",
        shortTitle = "Core",
        code = "KRN-07",
        subtitle = "Estado del núcleo y rutas REST",
        category = BankayAppCategory.CORE,
        icon = Icons.Outlined.Hub,
        pinnedToDock = false,
        requiresBackend = false,
        requiresOwnAi = false
    ),
    OWN_AI_LOADER(
        title = "OwnAILoader",
        shortTitle = "OwnAI",
        code = "ML-08",
        subtitle = "Estado /bankay-ai/v1/status",
        category = BankayAppCategory.CORE,
        icon = Icons.Outlined.Memory,
        pinnedToDock = false,
        requiresBackend = true,
        requiresOwnAi = true
    ),
    SERVICE_TREE(
        title = "Árbol de Servicios",
        shortTitle = "Servicios",
        code = "SVC-09",
        subtitle = "Plugins dinámicos, capacidades y menú TG",
        category = BankayAppCategory.SYSTEM,
        icon = Icons.Outlined.AccountTree,
        pinnedToDock = false,
        requiresBackend = true,
        requiresOwnAi = false
    ),
    STOREFRONT(
        title = "Tienda y Vendedores",
        shortTitle = "Tienda",
        code = "STR-11",
        subtitle = "Productos, pedidos, cuenta y Dokan",
        category = BankayAppCategory.ENTERPRISE,
        icon = Icons.Outlined.ShoppingBag,
        pinnedToDock = false,
        requiresBackend = true,
        requiresOwnAi = false
    ),
    DELIVERY(
        title = "Delivery Unificado",
        shortTitle = "Delivery",
        code = "DLV-12",
        subtitle = "Pedidos, viajes, tarifas y entregas",
        category = BankayAppCategory.ENTERPRISE,
        icon = Icons.Outlined.LocalShipping,
        pinnedToDock = false,
        requiresBackend = true,
        requiresOwnAi = false
    ),
    COUNCIL_OPS(
        title = "JARVIS5 & Consejo",
        shortTitle = "Misiones",
        code = "OPS-13",
        subtitle = "Misiones, Consejo IA, Site Intel y Admin v2",
        category = BankayAppCategory.COMMAND,
        icon = Icons.Outlined.Psychology,
        pinnedToDock = false,
        requiresBackend = true,
        requiresOwnAi = false
    ),
    SETTINGS(
        title = "Configuración",
        shortTitle = "Ajustes",
        code = "CFG-10",
        subtitle = "Identidad, apariencia, seguridad y REST",
        category = BankayAppCategory.SYSTEM,
        icon = Icons.Outlined.Settings,
        pinnedToDock = false,
        requiresBackend = false,
        requiresOwnAi = false
    )
}

@Immutable
data class WindowInstance(
    val appId: BankayAppId,
    val isMinimized: Boolean = false,
    val isMaximized: Boolean = false,
    val zIndex: Int = 0,
    val offsetX: Float = 0f,
    val offsetY: Float = 0f
)

enum class NotificationCategory(val label: String) {
    ALL("Todas"),
    SYSTEM("Sistema"),
    SECURITY("Seguridad"),
    CONNECTION("Conexión"),
    AI("IA")
}

enum class NotificationSeverity(val label: String) {
    INFO("INFO"),
    WARNING("AVISO"),
    OFFLINE("BLOQUEADO")
}

@Immutable
data class OsNotification(
    val id: String,
    val title: String,
    val message: String,
    val timestampLabel: String,
    val category: NotificationCategory,
    val severity: NotificationSeverity,
    val isRead: Boolean = false
)

@Immutable
data class AuditLogEntry(
    val id: String,
    val timestampLabel: String,
    val actor: String,
    val action: String,
    val moduleCode: String
)

@Immutable
data class JarvisChatMessage(
    val id: String,
    val isUser: Boolean,
    val text: String,
    val timestampLabel: String,
    val requiresApprovalPrompt: Boolean = false
)

@Immutable
data class BridgeHealthSnapshot(
    val version: String,
    val architecture: String,
    val telegramConfigured: Boolean,
    val chatgptSyncApi: Boolean,
    val latencyMs: Long
)

@Immutable
data class CoreAiStatusSnapshot(
    val schema: String,
    val version: String,
    val coreVersion: String,
    val coreReady: Boolean,
    val registered: Boolean,
    val integrationAvailable: Boolean,
    val cortexAvailable: Boolean,
    val cortexDiagnostic: String,
    val capabilityCount: Int,
    val functionCount: Int
)

sealed interface BackendLinkState {
    data object Unconfigured : BackendLinkState
    data class Ready(val baseUrl: String) : BackendLinkState
    data class Checking(val baseUrl: String) : BackendLinkState
    data class Reachable(val baseUrl: String, val httpCode: Int, val latencyMs: Long) : BackendLinkState
    data class Unreachable(val baseUrl: String, val reason: String) : BackendLinkState
}

enum class OwnAiState(val label: String, val isOperational: Boolean) {
    UNAVAILABLE("NO DISPONIBLE", false),
    AWAITING_CORE("ESPERANDO BANKAY CORE", false),
    CONNECTED_BRIDGE("ENLAZADO A BANKAY CORE", true)
}

@Immutable
data class OsSettings(
    val operatorAlias: String = "Operador",
    val nodeName: String = "BANKAY-MOBILE-01",
    val hudAccent: HudAccent = HudAccent.CYAN_ARC,
    val gridIntensity: Float = 0.65f,
    val reducedMotion: Boolean = false,
    val desktopDensity: DesktopDensity = DesktopDensity.COMFORTABLE,
    val privacyOverlayEnabled: Boolean = true,
    val requireTlsOnly: Boolean = true,
    val backendBaseUrl: String = BANKAY_DEFAULT_SERVER_URL,
    val jarvisFrontendEnabled: Boolean = true,
    val dualChannelMode: DualChannelMode = DualChannelMode.OPERACIONES,
    val ownAiDualTelegramEnabled: Boolean = true,
    val bootMenuEnabled: Boolean = false,
    val bootMenuTimeoutSeconds: Int = 30,
    val bootMenuDefaultApp: BankayAppId = BankayAppId.DESKTOP
)

@Immutable
data class LocalDeviceTelemetry(
    val deviceModel: String = "",
    val androidVersion: String = "",
    val apiLevel: Int = 0,
    val batteryPercent: Int? = null,
    val isCharging: Boolean = false,
    val networkTransport: String = "Sin red",
    val appMemoryUsedMb: Long = 0L,
    val appMemoryMaxMb: Long = 0L,
    val uptimeLabel: String = "00:00:00"
)

@Immutable
data class BankayOsUiState(
    val settings: OsSettings = OsSettings(),
    val windows: List<WindowInstance> = emptyList(),
    val activeWindowId: BankayAppId? = null,
    val isLauncherOpen: Boolean = false,
    val isBootMenuVisible: Boolean = false,
    val isSessionLocked: Boolean = false,
    val backendLinkState: BackendLinkState = BackendLinkState.Unconfigured,
    val bridgeHealth: BridgeHealthSnapshot? = null,
    val coreAiStatus: CoreAiStatusSnapshot? = null,
    val ownAiState: OwnAiState = OwnAiState.UNAVAILABLE,
    val hasSessionCredentials: Boolean = false,
    val chatMessages: List<JarvisChatMessage> = emptyList(),
    val chatHistorySource: String? = null,
    val isSendingChat: Boolean = false,
    val chatError: String? = null,
    val telemetry: LocalDeviceTelemetry = LocalDeviceTelemetry(),
    val notifications: List<OsNotification> = emptyList(),
    val auditLog: List<AuditLogEntry> = emptyList(),
    val currentTimeLabel: String = "--:--",
    val currentDateLabel: String = "---",
    val settingsFeedback: String? = null,
    val fusion: BankayFusionState = BankayFusionState(),
    val ecosystem: BankayEcosystemState = BankayEcosystemState(),
    val installedApps: List<InstalledDeviceApp> = emptyList(),
    val isDefaultHomeLauncher: Boolean = false,
    val voiceState: JarvisVoiceState = JarvisVoiceState(),
    val voiceTargetAgent: Boolean = false
) {
    val openWindowsCount: Int
        get() = windows.size

    val visibleTopWindow: WindowInstance?
        get() = windows
            .filter { !it.isMinimized }
            .maxByOrNull { it.zIndex }

    val canSendJarvisChat: Boolean
        get() = settings.backendBaseUrl.isNotBlank() &&
            hasSessionCredentials &&
            backendLinkState is BackendLinkState.Reachable

    fun isAppPermittedByServer(appId: BankayAppId): Boolean? {
        val caps = fusion.roleCapabilities?.capabilities?.toMap() ?: return null
        return when (appId) {
            BankayAppId.JARVIS_HUD, BankayAppId.OWN_AI_LOADER -> caps["bankay_jarvis_access"]
            BankayAppId.MARK85 -> caps["bankay_jarvis_execute"] ?: caps["bankay_jarvis_access"]
            BankayAppId.PRO_COMMAND -> caps["bankay_roles_manage"] ?: caps["bankay_audit_view"]
            BankayAppId.MARKETPLACE -> caps["bankay_marketplace_manage"]
            BankayAppId.ERP -> caps["bankay_payroll_view_own"] ?: caps["bankay_modules_manage"]
            else -> true
        }
    }
}
