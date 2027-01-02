package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.BankayOsViewModel
import com.example.ui.components.BankayAppLauncherOverlay
import com.example.ui.components.BankayBottomDock
import com.example.ui.components.BankaySideRail
import com.example.ui.components.BankayTopStatusBar
import com.example.ui.components.HudBackdropGrid
import com.example.ui.components.JarvisBootMenuOverlay
import com.example.ui.components.JarvisFrontendSidebar
import com.example.ui.components.SessionLockOverlay
import com.example.ui.components.VirtualWindowFrame
import com.example.ui.model.BankayAppId
import com.example.ui.model.BankayOsUiState
import com.example.ui.model.DualChannelMode
import kotlinx.coroutines.launch
import com.example.ui.modules.CoreModule
import com.example.ui.modules.CouncilOpsModule
import com.example.ui.modules.DeliveryModule
import com.example.ui.modules.DesktopWorkspace
import com.example.ui.modules.ErpModule
import com.example.ui.modules.JarvisHudModule
import com.example.ui.modules.Mark85CommandModule
import com.example.ui.modules.MarketplaceModule
import com.example.ui.modules.OwnAiLoaderModule
import com.example.ui.modules.ProCommandModule
import com.example.ui.modules.ServiceTreeModule
import com.example.ui.modules.SettingsModule
import com.example.ui.modules.StorefrontModule
import kotlin.math.roundToInt

@Composable
fun BankayOsRoot(
    state: BankayOsUiState,
    viewModel: BankayOsViewModel
) {
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    var wideSidebarExpanded by remember { mutableStateOf(true) }
    val toggleDualMode: () -> Unit = {
        viewModel.updateSettings { s ->
            val next = if (s.dualChannelMode == DualChannelMode.OPERACIONES) {
                DualChannelMode.CONSUMIDOR
            } else {
                DualChannelMode.OPERACIONES
            }
            s.copy(dualChannelMode = next)
        }
    }

    // Handle system Back cleanly for custom virtual windowing, launcher, lock screen, and Home role
    BackHandler(
        enabled = drawerState.isOpen ||
            state.isBootMenuVisible ||
            state.isDefaultHomeLauncher ||
            state.isSessionLocked ||
            state.isLauncherOpen ||
            state.visibleTopWindow != null
    ) {
        when {
            drawerState.isOpen -> scope.launch { drawerState.close() }
            state.isBootMenuVisible -> viewModel.dismissBootMenu(BankayAppId.DESKTOP)
            else -> viewModel.handleSystemBack()
        }
    }

    val wallpaperPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_bankay_wallpaper_1798599460869)
    } else {
        null
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = !state.isSessionLocked,
        drawerContent = {
            JarvisFrontendSidebar(
                state = state,
                onSelectApp = viewModel::openApp,
                onToggleDualMode = toggleDualMode,
                onCloseDrawer = { scope.launch { drawerState.close() } }
            )
        }
    ) {
    Box(modifier = Modifier.fillMaxSize()) {
        // Futuristic OS Wallpaper Layer
        AsyncImage(
            model = R.drawable.img_bankay_wallpaper_1798599460869,
            contentDescription = stringResource(R.string.cd_wallpaper),
            placeholder = wallpaperPainter,
            error = wallpaperPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        // Live adjustable HUD Grid Overlay
        HudBackdropGrid(intensity = state.settings.gridIntensity)

        // Adaptive OS Shell
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val availableWidth = maxWidth
            val availableHeight = maxHeight
            val isWideScreen = availableWidth >= 700.dp

            Column(modifier = Modifier.fillMaxSize()) {
                BankayTopStatusBar(
                    state = state,
                    onToggleSidebar = {
                        if (isWideScreen && state.settings.jarvisFrontendEnabled) {
                            wideSidebarExpanded = !wideSidebarExpanded
                        } else {
                            scope.launch {
                                if (drawerState.isOpen) drawerState.close() else drawerState.open()
                            }
                        }
                    },
                    onOpenSearch = viewModel::toggleLauncher,
                    onToggleDualMode = toggleDualMode,
                    onOpenOrders = { viewModel.openApp(BankayAppId.STOREFRONT) },
                    onOpenServices = { viewModel.openApp(BankayAppId.SERVICE_TREE) },
                    onOpenCore = { viewModel.openApp(BankayAppId.CORE) },
                    onLockSession = { viewModel.setSessionLocked(true) }
                )

                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    if (isWideScreen) {
                        if (state.settings.jarvisFrontendEnabled && wideSidebarExpanded) {
                            JarvisFrontendSidebar(
                                state = state,
                                onSelectApp = viewModel::openApp,
                                onToggleDualMode = toggleDualMode
                            )
                        } else if (!state.settings.jarvisFrontendEnabled) {
                            BankaySideRail(
                                state = state,
                                onOpenApp = viewModel::openApp,
                                onToggleLauncher = viewModel::toggleLauncher
                            )
                        }
                    }

                    Box(modifier = Modifier.weight(1f)) {
                        // Underlying Virtual Desktop / JARVIS Frontend Home Dashboard
                        DesktopWorkspace(
                            state = state,
                            isWideScreen = isWideScreen,
                            onOpenApp = viewModel::openApp,
                            onFocusWindow = viewModel::focusWindow,
                            onToggleLiveMode = viewModel::toggleLiveVoiceMode,
                            onToggleFreeHandMode = viewModel::toggleFreeHandMode,
                            onStopVoice = viewModel::stopVoiceListening,
                            onOpenStoreSync = { viewModel.fetchStoreAccountAndVendors() }
                        )

                        // Active Virtual Windows Layer
                        val visibleWindows = state.windows
                            .filter { !it.isMinimized }
                            .sortedBy { it.zIndex }

                        if (isWideScreen) {
                            // Tablet / Foldable: multi-window draggable floating frames
                            visibleWindows.forEach { win ->
                                val isActive = state.activeWindowId == win.appId
                                val frameModifier = if (win.isMaximized) {
                                    Modifier
                                        .fillMaxSize()
                                        .padding(12.dp)
                                        .navigationBarsPadding()
                                } else {
                                    Modifier
                                        .align(Alignment.Center)
                                        .offset {
                                            IntOffset(
                                                win.offsetX.roundToInt(),
                                                win.offsetY.roundToInt()
                                            )
                                        }
                                        .width((availableWidth - 140.dp).coerceIn(360.dp, 680.dp))
                                        .height((availableHeight - 130.dp).coerceIn(360.dp, 640.dp))
                                }

                                VirtualWindowFrame(
                                    appId = win.appId,
                                    isActive = isActive,
                                    isMaximized = win.isMaximized,
                                    isFloatingMode = true,
                                    zIndex = win.zIndex.toFloat(),
                                    onFocus = { viewModel.focusWindow(win.appId) },
                                    onMinimize = { viewModel.minimizeWindow(win.appId) },
                                    onToggleMaximize = { viewModel.toggleMaximizeWindow(win.appId) },
                                    onClose = { viewModel.closeWindow(win.appId) },
                                    onDrag = { dx, dy -> viewModel.dragWindow(win.appId, dx, dy) },
                                    modifier = frameModifier
                                ) {
                                    ModuleContentRouter(win.appId, state, viewModel)
                                }
                            }
                        } else {
                            // Phone / Compact: clean stacked top virtual OS window above dock
                            val topWindow = visibleWindows.lastOrNull()
                            androidx.compose.animation.AnimatedVisibility(
                                visible = topWindow != null,
                                enter = fadeIn() + scaleIn(initialScale = 0.96f),
                                exit = fadeOut() + scaleOut(targetScale = 0.96f)
                            ) {
                                if (topWindow != null) {
                                    VirtualWindowFrame(
                                        appId = topWindow.appId,
                                        isActive = true,
                                        isMaximized = true,
                                        isFloatingMode = false,
                                        zIndex = topWindow.zIndex.toFloat(),
                                        onFocus = { viewModel.focusWindow(topWindow.appId) },
                                        onMinimize = { viewModel.minimizeWindow(topWindow.appId) },
                                        onToggleMaximize = { viewModel.toggleMaximizeWindow(topWindow.appId) },
                                        onClose = { viewModel.closeWindow(topWindow.appId) },
                                        onDrag = { _, _ -> },
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .navigationBarsPadding()
                                            .padding(start = 8.dp, end = 8.dp, top = 8.dp, bottom = 84.dp)
                                    ) {
                                        ModuleContentRouter(topWindow.appId, state, viewModel)
                                    }
                                }
                            }
                        }

                        // Compact floating bottom OS dock
                        if (!isWideScreen) {
                            BankayBottomDock(
                                state = state,
                                onOpenApp = viewModel::openApp,
                                onToggleLauncher = viewModel::toggleLauncher,
                                modifier = Modifier.align(Alignment.BottomCenter)
                            )
                        }
                    }
                }
            }
        }

        // Full App Launcher Menu Overlay (BANKAY modules + real installed Android apps)
        val deniedIds = BankayAppId.entries
            .filter { state.isAppPermittedByServer(it) == false }
            .toSet()
        BankayAppLauncherOverlay(
            isVisible = state.isLauncherOpen,
            openAppIds = state.windows.map { it.appId }.toSet(),
            deniedAppIds = deniedIds,
            installedApps = state.installedApps,
            onSelectApp = viewModel::openApp,
            onLaunchDeviceApp = viewModel::launchDeviceApp,
            onDismiss = viewModel::closeLauncher
        )

        // Boot Menu Overlay ([bankay_boot_menu] / BANKAY JARVIS OS)
        androidx.compose.animation.AnimatedVisibility(
            visible = state.isBootMenuVisible && !state.isSessionLocked,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            JarvisBootMenuOverlay(
                state = state,
                onSelectEntry = viewModel::dismissBootMenu,
                onProbeAll = viewModel::probeConnectedModules
            )
        }

        // Session Visual Lock Overlay
        androidx.compose.animation.AnimatedVisibility(
            visible = state.isSessionLocked,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            SessionLockOverlay(
                operatorAlias = state.settings.operatorAlias,
                nodeName = state.settings.nodeName,
                currentTimeLabel = state.currentTimeLabel,
                onUnlock = { viewModel.setSessionLocked(false) }
            )
        }
    }
    }
}

@Composable
private fun ModuleContentRouter(
    appId: BankayAppId,
    state: BankayOsUiState,
    viewModel: BankayOsViewModel
) {
    when (appId) {
        BankayAppId.DESKTOP -> Unit
        BankayAppId.JARVIS_HUD -> JarvisHudModule(
            state = state,
            onRefreshDiagnostics = viewModel::refreshLocalDiagnostics,
            onSendChat = viewModel::sendJarvisMessage,
            onSyncHistory = viewModel::syncChatHistory,
            onClearHistory = viewModel::clearRemoteChatHistory,
            onStartVoice = viewModel::startVoiceListening,
            onStopVoice = viewModel::stopVoiceListening,
            onToggleLiveMode = viewModel::toggleLiveVoiceMode,
            onToggleFreeHandMode = viewModel::toggleFreeHandMode,
            onSetVoiceTargetAgent = viewModel::setVoiceTargetAgent,
            onToggleTts = viewModel::toggleVoiceTts,
            onApproveAgentToken = { viewModel.approvePendingAgentAction(speakReply = true) },
            onRejectAgentToken = { viewModel.rejectPendingAgentAction(speakReply = true) },
            onOpenApp = viewModel::openApp
        )
        BankayAppId.MARK85 -> Mark85CommandModule(
            state = state,
            onRefreshMark85 = viewModel::fetchMark85Status,
            onFetchAgentCatalog = viewModel::fetchAgentCatalog,
            onRunAgentSkill = viewModel::runAgentSkill,
            onApproveAgentToken = { viewModel.approvePendingAgentAction(speakReply = true) },
            onRejectAgentToken = { viewModel.rejectPendingAgentAction(speakReply = true) },
            onToggleLiveMode = viewModel::toggleLiveVoiceMode,
            onToggleFreeHandMode = viewModel::toggleFreeHandMode,
            onStopVoice = viewModel::stopVoiceListening,
            onSendGoal = viewModel::sendAutonomousGoal,
            onStopAgent = viewModel::stopAutonomousAgent,
            onOpenApp = viewModel::openApp
        )
        BankayAppId.PRO_COMMAND -> ProCommandModule(
            state = state,
            onSyncRolesAndAudit = viewModel::fetchProRolesAndAudit,
            onOpenApp = viewModel::openApp
        )
        BankayAppId.MARKETPLACE -> MarketplaceModule(
            state = state,
            onFetchMarket = viewModel::fetchMarketOverview,
            onFetchMetrics = viewModel::fetchMarketMetrics,
            onInspectProduct = viewModel::fetchProductDetailAndOrderBook,
            onClearProductDetail = viewModel::clearSelectedProductDetail,
            onFetchFx = viewModel::fetchFxData,
            onFetchExchange = viewModel::fetchExchangeData,
            onPlaceOrder = viewModel::placeMarketOrder,
            onExtendOrder = viewModel::extendMarketOrder,
            onCancelOrder = viewModel::cancelMarketOrder,
            onPrepareQuote = viewModel::prepareMarketQuote,
            onConfirmTrade = viewModel::confirmMarketTrade,
            onFetchMatches = viewModel::fetchMiMatches,
            onAcceptMatch = viewModel::acceptMiMatch,
            onCompleteMatch = viewModel::completeMiMatch,
            onFetchPortfolio = viewModel::fetchMiPortfolio,
            onFetchLiveStatus = viewModel::fetchMarketLiveStatus,
            onFetchServiceTree = viewModel::fetchServiceTree,
            onRunCapability = viewModel::runServiceCapability,
            onOpenApp = viewModel::openApp
        )
        BankayAppId.ERP -> ErpModule(
            state = state,
            onSyncErp = viewModel::fetchErpStatusAndDashboard,
            onFetchContexts = viewModel::fetchErpContexts,
            onSelectContext = viewModel::selectErpContext,
            onRunBootstrap = { viewModel.runErpBootstrap() },
            onRunCompanySetup = { viewModel.runErpCompanySetup() },
            onFetchIntegrity = viewModel::fetchErpIntegrity,
            onFetchModuleDetail = viewModel::fetchErpModuleDetail,
            onRunWorkbenchPayload = viewModel::runErpWorkbenchPayload,
            onFetchStandardReport = viewModel::fetchErpStandardReport,
            onExportCsv = viewModel::exportErpReportCsv,
            onFetchEfePreview = viewModel::fetchEfePreview,
            onValidateEfeModel = viewModel::validateEfeModel,
            onDownloadEfePdf = viewModel::downloadEfePdf,
            onDownloadEfeXml = viewModel::downloadEfeXml,
            onEmailEfePdf = viewModel::emailEfePdf,
            onOpenApp = viewModel::openApp
        )
        BankayAppId.STOREFRONT -> StorefrontModule(
            state = state,
            onFetchConfig = viewModel::fetchStoreConfig,
            onFetchProducts = viewModel::fetchStoreProducts,
            onFetchAccountAndVendors = viewModel::fetchStoreAccountAndVendors,
            onFetchVendorRelations = viewModel::fetchVendorRelations,
            onCreateRelationship = viewModel::createRelationship,
            onDeleteRelationship = viewModel::deleteRelationship,
            onOpenApp = viewModel::openApp
        )
        BankayAppId.DELIVERY -> DeliveryModule(
            state = state,
            onFetchDeliveryData = viewModel::fetchDeliveryData,
            onFetchFeeContext = viewModel::fetchDeliveryFeeContext,
            onSubmitFeeOffer = viewModel::submitDeliveryFeeOffer,
            onDecideFee = viewModel::decideDeliveryFee,
            onReleaseFee = viewModel::releaseDeliveryFee,
            onSetDriverLocation = viewModel::setDriverLocation,
            onSetTrackMeStatus = viewModel::setTrackMeStatus,
            onOpenApp = viewModel::openApp
        )
        BankayAppId.COUNCIL_OPS -> CouncilOpsModule(
            state = state,
            onFetchJarvis5Ops = viewModel::fetchJarvis5Ops,
            onPlanMission = viewModel::planJarvis5Mission,
            onApproveMission = viewModel::approveJarvis5Mission,
            onExecuteMission = viewModel::executeJarvis5Mission,
            onStopMission = viewModel::stopJarvis5Mission,
            onChatJarvis5 = viewModel::chatJarvis5,
            onFetchReceipt = viewModel::fetchJarvis5Receipt,
            onDiagnoseRepair = viewModel::diagnoseJarvis5Repair,
            onApplyRepair = viewModel::applyJarvis5Repair,
            onRollbackRepair = viewModel::rollbackJarvis5Repair,
            onFetchCouncilAgents = viewModel::fetchCouncilAgents,
            onAskCouncil = viewModel::askCouncil,
            onFetchSiteIntel = viewModel::fetchSiteIntelligence,
            onFetchChannelParityAndAccess = viewModel::fetchChannelParityAndAccess,
            onCreateChannelLinkCode = viewModel::createChannelLinkCode,
            onFetchSystemDiagnostics = viewModel::fetchAdminAndSystemDiagnostics,
            onDispatchUnifiedContract = viewModel::dispatchUnifiedContract,
            onFetchArcadeAndAiContent = viewModel::fetchArcadeAndAiContent,
            onGenerateAiContent = viewModel::generateAiContentForDate,
            onOpenApp = viewModel::openApp
        )
        BankayAppId.CORE -> CoreModule(
            state = state,
            onRefreshDiagnostics = viewModel::refreshLocalDiagnostics,
            onFetchOsGates = viewModel::fetchOsGates,
            onProbeConnectedModules = viewModel::probeConnectedModules,
            onOpenBootMenu = viewModel::showBootMenu,
            onOpenApp = viewModel::openApp
        )
        BankayAppId.OWN_AI_LOADER -> OwnAiLoaderModule(
            state = state,
            onFetchCoreAiStatus = viewModel::fetchCoreAiStatus,
            onFetchNativeStatus = viewModel::fetchOwnAiNativeStatus,
            onFetchOwnAiConfig = viewModel::fetchOwnAiConfig,
            onSaveOwnAiConfig = viewModel::saveOwnAiConfig,
            onTestOwnAiPrompt = viewModel::testOwnAiPrompt,
            onFetchJarvisTasks = viewModel::fetchJarvisTasks,
            onFetchAiBridgeContext = viewModel::fetchAiBridgeContext,
            onLinkTelegramViaBridge = viewModel::linkTelegramViaAiBridge,
            onCallAiOperatorBridge = viewModel::callAiOperatorBridge,
            onDispatchUnifiedContract = viewModel::dispatchUnifiedContract,
            onSwitchDualMode = { mode -> viewModel.updateSettings { it.copy(dualChannelMode = mode) } },
            onToggleLiveMode = viewModel::toggleLiveVoiceMode,
            onToggleFreeHandMode = viewModel::toggleFreeHandMode,
            onStopVoice = viewModel::stopVoiceListening,
            onOpenApp = viewModel::openApp
        )
        BankayAppId.SERVICE_TREE -> ServiceTreeModule(
            state = state,
            onFetchTree = viewModel::fetchServiceTree,
            onRunCapability = viewModel::runServiceCapability,
            onClearResult = viewModel::clearServiceRunResult,
            onOpenApp = viewModel::openApp
        )
        BankayAppId.SETTINGS -> SettingsModule(
            state = state,
            onUpdateSettings = viewModel::updateSettings,
            onSaveConnection = viewModel::saveConnectionSettings,
            onClearConnection = viewModel::clearConnectionSettings,
            onCheckBridgeHealth = viewModel::checkBridgeHealth,
            onApplySessionCredentials = viewModel::applySessionCredentials,
            onSignInAppPassword = viewModel::signInWithWordPressAppPassword,
            onCreatePairingLink = viewModel::createPairingLink,
            onStartLogin2Fa = viewModel::startLogin2Fa,
            onCheckLogin2FaStatus = viewModel::checkLogin2FaStatus,
            onOpenHomePicker = viewModel::openDefaultHomePicker,
            onOpenBootMenu = viewModel::showBootMenu,
            onOpenApp = viewModel::openApp,
            onClearFeedback = viewModel::clearSettingsFeedback
        )
    }
}
