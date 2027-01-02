package com.example.ui.model

import androidx.compose.runtime.Immutable

@Immutable
data class OwnAiNativeSnapshot(
    val registered: Boolean = false,
    val loaded: Boolean = false,
    val available: Boolean = false,
    val ready: Boolean = false,
    val provider: String = "",
    val providerLabel: String = "",
    val model: String = "",
    val transport: String = "",
    val nativeReady: Boolean = false,
    val externalReady: Boolean = false,
    val reason: String = ""
)

@Immutable
data class MarketBreadthSnapshot(
    val up: Int = 0,
    val down: Int = 0,
    val flat: Int = 0,
    val total: Int = 0
)

@Immutable
data class MarketSectorSnapshot(
    val category: String,
    val count: Int,
    val up: Int,
    val down: Int,
    val volume: Double
)

@Immutable
data class MarketMoverSnapshot(
    val id: Long,
    val name: String,
    val category: String,
    val price: Double,
    val deltaPct: Double
)

@Immutable
data class MarketTerminalSnapshot(
    val date: String,
    val phase: String,
    val breadth: MarketBreadthSnapshot,
    val sectors: List<MarketSectorSnapshot>,
    val movers: List<MarketMoverSnapshot>
)

@Immutable
data class MarketCountdownSnapshot(
    val waitingOrders: Int,
    val openOrders: Int,
    val activeWindows: Int,
    val earliestExpiresAt: String?
)

@Immutable
data class MiMatchSnapshot(
    val id: String,
    val title: String,
    val status: String,
    val score: String
)

@Immutable
data class ErpHealthSnapshot(
    val ok: Boolean,
    val summary: String,
    val rawDetails: List<Pair<String, String>>
)

@Immutable
data class ErpDashboardSnapshot(
    val stateLabel: String,
    val message: String,
    val asOf: String,
    val metrics: List<Pair<String, String>>
)

@Immutable
data class RoleCapabilitiesSnapshot(
    val userId: Int,
    val capabilities: List<Pair<String, Boolean>>
)

@Immutable
data class RemoteAuditItem(
    val timestamp: String,
    val event: String,
    val detail: String
)

@Immutable
data class OsGateSnapshot(
    val id: String,
    val title: String,
    val version: String,
    val ready: Boolean
)

@Immutable
data class MasterControlSnapshot(
    val version: String,
    val connectorConfigured: Boolean,
    val activePlugins: List<String>,
    val authority: String
)

@Immutable
data class AutonomousSessionSnapshot(
    val sessionId: String,
    val name: String,
    val status: String,
    val turns: Int,
    val lastRunId: String,
    val memoryScope: String,
    val recentActivity: List<String>
)

@Immutable
data class AgentSkillSnapshot(
    val id: String,
    val label: String,
    val description: String,
    val risk: String
)

@Immutable
data class AgentToolSnapshot(
    val id: String,
    val label: String,
    val domain: String,
    val risk: String
)

@Immutable
data class PairingLinkSnapshot(
    val code: String,
    val challengeId: String,
    val deliveryChannel: String,
    val expiresAt: Long,
    val instructions: String
)

@Immutable
data class Login2FaChallengeSnapshot(
    val status: String,
    val challengeId: String,
    val browserNonce: String,
    val expiresAt: Long,
    val message: String
)

// --- Expanded Marketplace Intelligence Models ---
@Immutable
data class OrderBookLevelSnapshot(
    val price: Double,
    val quantity: Double,
    val ordersCount: Int
)

@Immutable
data class MarketProductDetailSnapshot(
    val productId: Int,
    val name: String,
    val price: Double,
    val category: String,
    val signalLabel: String,
    val deltaPct: Double,
    val sparkline: List<Float>,
    val bids: List<OrderBookLevelSnapshot>,
    val asks: List<OrderBookLevelSnapshot>,
    val rawSummary: String
)

@Immutable
data class MarketSignalSnapshot(
    val productId: Int,
    val name: String,
    val direction: String,
    val score: String,
    val price: Double,
    val deltaPct: Double
)

@Immutable
data class MarketOrderSnapshot(
    val id: Int,
    val productId: Int,
    val productName: String,
    val side: String,
    val price: Double,
    val quantity: Double,
    val status: String,
    val expiresAt: String
)

@Immutable
data class MarketQuoteSnapshot(
    val id: Int,
    val title: String,
    val price: Double,
    val status: String,
    val quantity: Double
)

@Immutable
data class MarketTradeSnapshot(
    val id: Int,
    val productId: Int,
    val productName: String,
    val price: Double,
    val quantity: Double,
    val status: String,
    val executedAt: String
)

@Immutable
data class FxRateSnapshot(
    val currency: String,
    val label: String,
    val rate: String,
    val source: String,
    val updatedAt: String
)

@Immutable
data class MarketLiveStatusSnapshot(
    val statusLabel: String,
    val details: List<Pair<String, String>>
)

// --- Dynamic JARVIS5 Service Tree Models ---
@Immutable
data class ServicePluginSnapshot(
    val id: String,
    val name: String,
    val status: String,
    val version: String
)

@Immutable
data class ServiceCapabilitySnapshot(
    val id: String,
    val domain: String,
    val service: String,
    val label: String,
    val status: String,
    val risk: String,
    val authorized: Boolean,
    val executable: Boolean
)

@Immutable
data class ServiceTreeSnapshot(
    val source: String,
    val safeMode: Boolean,
    val executionEnabled: Boolean,
    val plugins: List<ServicePluginSnapshot>,
    val capabilities: List<ServiceCapabilitySnapshot>,
    val asOf: String
)

@Immutable
data class BankayCatalogGroupRef(
    val prefix: String,
    val label: String,
    val callbackCount: Int
)

object BankayEcosystemCatalogRef {
    // Conteo exacto extraído de assets/data/telegram-callback-catalog.json (456 callbacks, 23 grupos)
    val groups: List<BankayCatalogGroupRef> = listOf(
        BankayCatalogGroupRef("bankay_mi", "Marketplace Intelligence", 63),
        BankayCatalogGroupRef("bankay_erp", "ERP Command Center", 59),
        BankayCatalogGroupRef("bankay_cashpos", "Cash & POS", 42),
        BankayCatalogGroupRef("bankay_delivery", "Delivery Unificado", 42),
        BankayCatalogGroupRef("bankay_core", "Ecosystem Core", 24),
        BankayCatalogGroupRef("bankay_vendor", "Vendedores / Dokan", 24),
        BankayCatalogGroupRef("bankay_supervisor", "Supervisión", 11),
        BankayCatalogGroupRef("bankay_customer", "Clientes", 6),
        BankayCatalogGroupRef("bankay_jarvis", "JARVIS OS", 6),
        BankayCatalogGroupRef("bankay_profile", "Perfiles y Acceso", 6),
        BankayCatalogGroupRef("bankay_store_commerce", "Comercio Tienda", 4),
        BankayCatalogGroupRef("bankay_store", "Tienda TG", 4),
        BankayCatalogGroupRef("bankay_ai_acct", "Contabilidad IA", 3),
        BankayCatalogGroupRef("bankay_ai_companion", "AI Companion", 3),
        BankayCatalogGroupRef("bankay_cart", "Carrito", 3),
        BankayCatalogGroupRef("bankay_fx", "FX Divisas", 3),
        BankayCatalogGroupRef("bankay_op_crm_activity", "CRM Actividad", 3),
        BankayCatalogGroupRef("bankay_op_crm_contacts", "CRM Contactos", 3),
        BankayCatalogGroupRef("bankay_op_crm_tasks", "CRM Tareas", 3),
        BankayCatalogGroupRef("bankay_qr_open", "QR Open", 3),
        BankayCatalogGroupRef("bankay_shopping_trend", "Tendencias Compra", 3),
        BankayCatalogGroupRef("bankay_subscriber", "Suscriptores", 3),
        BankayCatalogGroupRef("otros", "Operaciones y CRM extendido", 135)
    )
}

@Immutable
data class BankayFusionState(
    // OwnAILoader native status
    val ownAiNative: OwnAiNativeSnapshot? = null,
    val ownAiNativeError: String? = null,
    val isLoadingOwnAiNative: Boolean = false,
    // Market Terminal + Countdown + MatchMe + Exchange + FX + Competition
    val marketTerminal: MarketTerminalSnapshot? = null,
    val marketCountdown: MarketCountdownSnapshot? = null,
    val marketMetricsProducts: List<MarketMoverSnapshot> = emptyList(),
    val selectedProductDetail: MarketProductDetailSnapshot? = null,
    val marketSignals: List<MarketSignalSnapshot> = emptyList(),
    val marketOrders: List<MarketOrderSnapshot> = emptyList(),
    val marketQuotes: List<MarketQuoteSnapshot> = emptyList(),
    val marketTrades: List<MarketTradeSnapshot> = emptyList(),
    val fxRates: List<FxRateSnapshot> = emptyList(),
    val fxHistoryPoints: List<Pair<String, Float>> = emptyList(),
    val fxValuationPairs: List<Pair<String, String>> = emptyList(),
    val marketLiveStatus: MarketLiveStatusSnapshot? = null,
    val miMatches: List<MiMatchSnapshot> = emptyList(),
    val miPortfolioPairs: List<Pair<String, String>> = emptyList(),
    val marketMatchesLoaded: Boolean = false,
    val isLoadingMarket: Boolean = false,
    val marketError: String? = null,
    val marketFeedback: String? = null,
    // Dynamic Service Tree (plugins & executable capabilities)
    val serviceTree: ServiceTreeSnapshot? = null,
    val isLoadingServiceTree: Boolean = false,
    val isRunningCapability: Boolean = false,
    val serviceTreeError: String? = null,
    val serviceRunResult: String? = null,
    // ERP Command Center
    val erpHealth: ErpHealthSnapshot? = null,
    val erpDashboard: ErpDashboardSnapshot? = null,
    val isLoadingErp: Boolean = false,
    val erpError: String? = null,
    // PRO Command / Roles / Audit
    val roleCapabilities: RoleCapabilitiesSnapshot? = null,
    val remoteAudit: List<RemoteAuditItem> = emptyList(),
    val isLoadingPro: Boolean = false,
    val proError: String? = null,
    // Core OS Gates
    val osGates: List<OsGateSnapshot> = emptyList(),
    val osGatesLoaded: Boolean = false,
    val isLoadingGates: Boolean = false,
    val gatesError: String? = null,
    // MARK85 / Master Control / Autonomous Agent
    val masterControl: MasterControlSnapshot? = null,
    val autonomousSession: AutonomousSessionSnapshot? = null,
    val autonomousResponseNote: String? = null,
    val agentSkills: List<AgentSkillSnapshot> = emptyList(),
    val agentTools: List<AgentToolSnapshot> = emptyList(),
    val isLoadingAgentCatalog: Boolean = false,
    val pendingApprovalToken: String? = null,
    val pendingApprovalSummary: String? = null,
    val isLoadingMark85: Boolean = false,
    val mark85Error: String? = null,
    // Security: 2FA & Consumer Pairing
    val pairingLink: PairingLinkSnapshot? = null,
    val login2FaChallenge: Login2FaChallengeSnapshot? = null,
    val isLoadingSecurity: Boolean = false,
    val securityError: String? = null
)
