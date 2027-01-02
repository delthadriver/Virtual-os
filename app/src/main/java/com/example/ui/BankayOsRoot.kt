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
import androidx.compose.runtime.Composable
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
import com.example.ui.components.SessionLockOverlay
import com.example.ui.components.VirtualWindowFrame
import com.example.ui.model.BankayAppId
import com.example.ui.model.BankayOsUiState
import com.example.ui.modules.CoreModule
import com.example.ui.modules.DesktopWorkspace
import com.example.ui.modules.ErpModule
import com.example.ui.modules.JarvisHudModule
import com.example.ui.modules.Mark85CommandModule
import com.example.ui.modules.MarketplaceModule
import com.example.ui.modules.NotificationsModule
import com.example.ui.modules.OwnAiLoaderModule
import com.example.ui.modules.ProCommandModule
import com.example.ui.modules.SettingsModule
import kotlin.math.roundToInt

@Composable
fun BankayOsRoot(
    state: BankayOsUiState,
    viewModel: BankayOsViewModel
) {
    // Handle system Back cleanly for custom virtual windowing, launcher, lock screen, and Home role
    BackHandler(
        enabled = state.isDefaultHomeLauncher ||
            state.isSessionLocked ||
            state.isLauncherOpen ||
            state.visibleTopWindow != null
    ) {
        viewModel.handleSystemBack()
    }

    val wallpaperPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_bankay_wallpaper_1798599460869)
    } else {
        null
    }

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
                    onOpenNotifications = { viewModel.openApp(BankayAppId.NOTIFICATIONS) },
                    onOpenCore = { viewModel.openApp(BankayAppId.CORE) },
                    onLockSession = { viewModel.setSessionLocked(true) }
                )

                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    if (isWideScreen) {
                        BankaySideRail(
                            state = state,
                            onOpenApp = viewModel::openApp,
                            onToggleLauncher = viewModel::toggleLauncher
                        )
                    }

                    Box(modifier = Modifier.weight(1f)) {
                        // Underlying Virtual Desktop
                        DesktopWorkspace(
                            state = state,
                            isWideScreen = isWideScreen,
                            onOpenApp = viewModel::openApp,
                            onFocusWindow = viewModel::focusWindow,
                            onToggleLiveMode = viewModel::toggleLiveVoiceMode,
                            onToggleFreeHandMode = viewModel::toggleFreeHandMode,
                            onStopVoice = viewModel::stopVoiceListening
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
            onFetchMatches = viewModel::fetchMiMatches,
            onOpenApp = viewModel::openApp
        )
        BankayAppId.ERP -> ErpModule(
            state = state,
            onSyncErp = viewModel::fetchErpStatusAndDashboard,
            onSendJarvisGoal = viewModel::sendAutonomousGoal,
            onOpenApp = viewModel::openApp
        )
        BankayAppId.CORE -> CoreModule(
            state = state,
            onRefreshDiagnostics = viewModel::refreshLocalDiagnostics,
            onFetchOsGates = viewModel::fetchOsGates,
            onOpenApp = viewModel::openApp
        )
        BankayAppId.OWN_AI_LOADER -> OwnAiLoaderModule(
            state = state,
            onFetchCoreAiStatus = viewModel::fetchCoreAiStatus,
            onFetchNativeStatus = viewModel::fetchOwnAiNativeStatus,
            onToggleLiveMode = viewModel::toggleLiveVoiceMode,
            onToggleFreeHandMode = viewModel::toggleFreeHandMode,
            onStopVoice = viewModel::stopVoiceListening,
            onOpenApp = viewModel::openApp
        )
        BankayAppId.NOTIFICATIONS -> NotificationsModule(
            state = state,
            onFilterChange = viewModel::setNotificationFilter,
            onMarkRead = viewModel::markNotificationRead,
            onMarkAllRead = viewModel::markAllNotificationsRead,
            onClearAll = viewModel::clearNotifications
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
            onClearFeedback = viewModel::clearSettingsFeedback
        )
    }
}
