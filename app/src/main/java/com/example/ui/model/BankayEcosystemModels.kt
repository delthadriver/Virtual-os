package com.example.ui.model

import androidx.compose.runtime.Immutable

// --- Storefront MiniApp & Vendors / Unified Suite ---
@Immutable
data class StoreProductSnapshot(
    val id: String,
    val name: String,
    val price: String,
    val stockStatus: String,
    val category: String
)

@Immutable
data class StoreOrderSnapshot(
    val id: String,
    val status: String,
    val total: String,
    val date: String
)

@Immutable
data class VendorSnapshot(
    val id: String,
    val name: String,
    val status: String,
    val roleLabel: String
)

// --- JARVIS5 Missions, Council, Site Intelligence, Channels & Access ---
@Immutable
data class Jarvis5MissionSnapshot(
    val id: String,
    val title: String,
    val status: String,
    val risk: String
)

@Immutable
data class CouncilAgentSnapshot(
    val id: String,
    val label: String,
    val domain: String,
    val status: String
)

@Immutable
data class ErpContextOption(
    val companyId: Int,
    val unitId: Int,
    val companyName: String,
    val unitName: String
)

@Immutable
data class ErpModuleDetailSnapshot(
    val moduleKey: String,
    val summary: String,
    val metrics: List<Pair<String, String>>,
    val availableActions: List<String>,
    val rows: List<Map<String, String>> = emptyList(),
    val sections: Map<String, List<Map<String, String>>> = emptyMap()
)

@Immutable
data class ErpEfeModelSnapshot(
    val code: String,
    val title: String,
    val mappingPending: Int,
    val rowCount: Int,
    val sampleRows: List<Pair<String, String>>
)

@Immutable
data class ErpReportSnapshot(
    val reportKey: String,
    val label: String,
    val period: String,
    val status: String,
    val mappingPending: Int,
    val rows: List<Map<String, String>>,
    val summaryPairs: List<Pair<String, String>>
)

@Immutable
data class BankayEcosystemState(
    // Storefront / Customers / Vendors
    val storeConfigPairs: List<Pair<String, String>> = emptyList(),
    val storeProducts: List<StoreProductSnapshot> = emptyList(),
    val storeOrders: List<StoreOrderSnapshot> = emptyList(),
    val vendors: List<VendorSnapshot> = emptyList(),
    val vendorRelations: List<Pair<String, String>> = emptyList(),
    val storeProfilePairs: List<Pair<String, String>> = emptyList(),
    val isLoadingStore: Boolean = false,
    val storeError: String? = null,
    val storeFeedback: String? = null,
    // Delivery Unified + Commercial Fee Negotiation + Driver Tracking (verified real endpoints)
    val deliveryProfilePairs: List<Pair<String, String>> = emptyList(),
    val deliveryFeeContextPairs: List<Pair<String, String>> = emptyList(),
    val deliveryTrackingFeedback: String? = null,
    val deliveryFeedback: String? = null,
    val isLoadingDelivery: Boolean = false,
    val deliveryError: String? = null,
    // JARVIS5 Missions + Capabilities + Receipts + Chat + Council + Site Intelligence + Channels + Access Area
    val jarvis5HealthPairs: List<Pair<String, String>> = emptyList(),
    val jarvis5Capabilities: List<String> = emptyList(),
    val jarvis5Missions: List<Jarvis5MissionSnapshot> = emptyList(),
    val jarvis5Events: List<String> = emptyList(),
    val jarvis5ReceiptPairs: List<Pair<String, String>> = emptyList(),
    val jarvis5ChatReply: String? = null,
    val jarvis5RepairSummary: String? = null,
    val councilAgents: List<CouncilAgentSnapshot> = emptyList(),
    val councilConfigPairs: List<Pair<String, String>> = emptyList(),
    val councilReply: String? = null,
    val siteIntelPairs: List<Pair<String, String>> = emptyList(),
    val channelParityPairs: List<Pair<String, String>> = emptyList(),
    val accessPanels: List<Pair<String, String>> = emptyList(),
    val channelLinkCode: String? = null,
    val botNetworkPairs: List<Pair<String, String>> = emptyList(),
    val arcadeGames: List<Pair<String, String>> = emptyList(),
    val aiContentPairs: List<Pair<String, String>> = emptyList(),
    val isLoadingOps: Boolean = false,
    val opsError: String? = null,
    val opsFeedback: String? = null,
    // ERP Command Center real Workbench, Multi-Company Context, Reports & Cuban EFE
    val erpContexts: List<ErpContextOption> = emptyList(),
    val erpActiveContext: ErpContextOption? = null,
    val erpSetupPairs: List<Pair<String, String>> = emptyList(),
    val erpIntegrityPairs: List<Pair<String, String>> = emptyList(),
    val erpModuleDetail: ErpModuleDetailSnapshot? = null,
    val erpLastReport: ErpReportSnapshot? = null,
    val erpEfeModels: List<ErpEfeModelSnapshot> = emptyList(),
    val erpEfeValidation: List<Pair<String, String>> = emptyList(),
    val erpFinancialPairs: List<Pair<String, String>> = emptyList(),
    val erpActionFeedback: String? = null,
    val erpError: String? = null,
    val isLoadingErpModule: Boolean = false,
    val lastExportedFilePath: String? = null,
    // Admin Backend Bridge v1, System Contract, Auto-Wire & Unified Contract (verified real endpoints)
    val adminV2Pairs: List<Pair<String, String>> = emptyList(),
    val adminV2Plugins: List<Pair<String, String>> = emptyList(),
    val unifiedContractPairs: List<Pair<String, String>> = emptyList(),
    val autoWirePairs: List<Pair<String, String>> = emptyList(),
    val isLoadingAdminV2: Boolean = false,
    val adminV2Error: String? = null,
    // OwnAILoader config/test, Dokan + Own AI task board & AI↔Telegram bridge (verified endpoints)
    val ownAiConfigPairs: List<Pair<String, String>> = emptyList(),
    val ownAiConfigEnabled: Boolean? = null,
    val ownAiTestResultPairs: List<Pair<String, String>> = emptyList(),
    val ownAiTestReply: String? = null,
    val ownAiTasks: List<Pair<String, String>> = emptyList(),
    val ownAiTasksCompleted: List<Pair<String, String>> = emptyList(),
    val ownAiTasksMetaPairs: List<Pair<String, String>> = emptyList(),
    val aiBridgeContextPairs: List<Pair<String, String>> = emptyList(),
    val isLoadingOwnAiConfig: Boolean = false,
    val ownAiConfigError: String? = null,
    val ownAiConfigFeedback: String? = null,
    // BANKAY AI Operator Bridge (Consumer / Operations / Event / Plan / Execute)
    val operatorBridgePairs: List<Pair<String, String>> = emptyList(),
    val operatorBridgeLastRaw: String? = null,
    val operatorBridgeLastHttpCode: Int? = null,
    val isLoadingOperatorBridge: Boolean = false,
    val operatorBridgeError: String? = null,
    val operatorBridgeFeedback: String? = null
)
