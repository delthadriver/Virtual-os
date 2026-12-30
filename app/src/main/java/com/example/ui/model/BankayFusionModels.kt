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

@Immutable
data class BankayFusionState(
    // OwnAILoader native status
    val ownAiNative: OwnAiNativeSnapshot? = null,
    val ownAiNativeError: String? = null,
    val isLoadingOwnAiNative: Boolean = false,
    // Market Terminal + Countdown + MatchMe
    val marketTerminal: MarketTerminalSnapshot? = null,
    val marketCountdown: MarketCountdownSnapshot? = null,
    val miMatches: List<MiMatchSnapshot> = emptyList(),
    val marketMatchesLoaded: Boolean = false,
    val isLoadingMarket: Boolean = false,
    val marketError: String? = null,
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
