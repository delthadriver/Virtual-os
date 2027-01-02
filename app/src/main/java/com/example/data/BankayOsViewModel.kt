package com.example.data

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.api.ApiCallResult
import com.example.data.api.BankayDataRepository
import com.example.data.api.BankayEcosystemRepository
import com.example.data.api.BankayFusionRepository
import com.example.data.api.BankayRepository
import com.example.data.api.BankayRestClientFactory
import com.example.data.api.BankaySessionCookieJar
import com.example.data.api.HealthCheckResult
import com.example.data.api.UrlValidationResult
import com.example.data.local.BankayPreferencesRepository
import com.example.data.local.DeviceAppsRepository
import com.example.data.local.DeviceCommandResult
import com.example.data.local.DeviceCommandRouter
import com.example.data.local.DeviceTelemetryProvider
import com.example.data.local.InstalledDeviceApp
import com.example.data.local.JarvisCorePhase
import com.example.data.local.JarvisVoiceController
import com.example.ui.model.AuditLogEntry
import com.example.ui.model.BackendLinkState
import com.example.ui.model.BankayAppId
import com.example.ui.model.BankayOsUiState
import com.example.ui.model.BridgeHealthSnapshot
import com.example.ui.model.CoreAiStatusSnapshot
import com.example.ui.model.JarvisChatMessage
import com.example.ui.model.NotificationCategory
import com.example.ui.model.NotificationSeverity
import com.example.ui.model.OsNotification
import com.example.ui.model.OsSettings
import com.example.ui.model.OwnAiState
import com.example.ui.model.WindowInstance
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

class BankayOsViewModel(
    application: Application
) : AndroidViewModel(application) {

    private val preferencesRepository = BankayPreferencesRepository(application.applicationContext)
    private val telemetryProvider = DeviceTelemetryProvider(application.applicationContext)
    private val deviceAppsRepository = DeviceAppsRepository(application.applicationContext)
    private val deviceCommandRouter = DeviceCommandRouter(application.applicationContext)
    private val bankayRepository: BankayRepository = BankayDataRepository()
    private val fusionRepository = BankayFusionRepository()
    private val ecosystemRepository = BankayEcosystemRepository()

    private val voiceController = JarvisVoiceController(application.applicationContext) { transcript ->
        handleIncomingVoiceUtterance(transcript)
    }

    // Session credentials held strictly in memory (never persisted in plaintext on disk)
    private var sessionWpNonce: String? = null
    private var sessionAuthorization: String? = null

    private var nextZIndex = 1
    private val timeFormat = SimpleDateFormat("HH:mm", Locale.getDefault())
    private val dateFormat = SimpleDateFormat("EEE d MMM", Locale("es", "ES"))
    private val logTimeFormat = SimpleDateFormat("HH:mm:ss", Locale.getDefault())

    private val _uiState = MutableStateFlow(
        BankayOsUiState(
            telemetry = telemetryProvider.snapshot(),
            currentTimeLabel = timeFormat.format(Date()),
            currentDateLabel = dateFormat.format(Date()).uppercase(Locale.getDefault()),
            notifications = buildInitialNotifications(),
            auditLog = listOf(
                AuditLogEntry(
                    id = newId(),
                    timestampLabel = logTimeFormat.format(Date()),
                    actor = "KERNEL",
                    action = "Sesión BANKAY OS Virtual iniciada con contratos modal-asistente 6.0.1.",
                    moduleCode = "KRN-07"
                ),
                AuditLogEntry(
                    id = newId(),
                    timestampLabel = logTimeFormat.format(Date()),
                    actor = "OWN-AI",
                    action = "OwnAILoader desactivado hasta enlazar /wp-json/bankay/v1/ai/health y sesión.",
                    moduleCode = "ML-08"
                )
            )
        )
    )
    val uiState: StateFlow<BankayOsUiState> = _uiState.asStateFlow()

    private var autoHealthChecked = false
    private var bootMenuCheckedOnStart = false

    private val fusionCoordinator = BankayFusionCoordinator(
        scope = viewModelScope,
        uiState = _uiState,
        repository = fusionRepository,
        nonceProvider = { sessionWpNonce },
        authProvider = { sessionAuthorization },
        onAudit = ::appendAuditLog,
        onNotify = ::pushNotification,
        onSessionEstablished = { nonce, auth ->
            if (nonce != null) sessionWpNonce = nonce
            if (auth != null) sessionAuthorization = auth
            _uiState.update { s ->
                val hasSession = sessionWpNonce != null || sessionAuthorization != null ||
                    BankaySessionCookieJar.hasCookiesFor(s.settings.backendBaseUrl)
                s.copy(
                    hasSessionCredentials = hasSession,
                    ownAiState = computeOwnAiState(s.settings.backendBaseUrl, s.backendLinkState, hasSession),
                    settingsFeedback = "Sesión establecida en RAM. Permisos sincronizados."
                )
            }
        }
    )

    private val ecosystemCoordinator = BankayEcosystemCoordinator(
        scope = viewModelScope,
        uiState = _uiState,
        repository = ecosystemRepository,
        nonceProvider = { sessionWpNonce },
        authProvider = { sessionAuthorization },
        onAudit = ::appendAuditLog,
        exportDirProvider = { java.io.File(getApplication<Application>().cacheDir, "bankay_exports") }
    )

    init {
        observePreferences()
        observeVoiceState()
        refreshInstalledApps()
        refreshHomeLauncherStatus()
        startClockAndTelemetryLoop()
    }

    private fun observeVoiceState() {
        viewModelScope.launch {
            voiceController.state.collect { vs ->
                _uiState.update { it.copy(voiceState = vs) }
            }
        }
    }

    private fun observePreferences() {
        viewModelScope.launch {
            preferencesRepository.settingsFlow.collect { loaded ->
                _uiState.update { state ->
                    val linkState = when {
                        loaded.backendBaseUrl.isBlank() -> BackendLinkState.Unconfigured
                        state.backendLinkState is BackendLinkState.Checking -> state.backendLinkState
                        state.backendLinkState is BackendLinkState.Reachable &&
                            state.backendLinkState.baseUrl == loaded.backendBaseUrl -> state.backendLinkState
                        state.backendLinkState is BackendLinkState.Unreachable &&
                            state.backendLinkState.baseUrl == loaded.backendBaseUrl -> state.backendLinkState
                        else -> BackendLinkState.Ready(loaded.backendBaseUrl)
                    }
                    val aiState = computeOwnAiState(
                        baseUrl = loaded.backendBaseUrl,
                        linkState = linkState,
                        hasCreds = state.hasSessionCredentials
                    )
                    state.copy(
                        settings = loaded,
                        backendLinkState = linkState,
                        ownAiState = aiState
                    )
                }
                if (!bootMenuCheckedOnStart) {
                    bootMenuCheckedOnStart = true
                    if (loaded.bootMenuEnabled) {
                        _uiState.update { it.copy(isBootMenuVisible = true) }
                    }
                }
                if (!autoHealthChecked && loaded.backendBaseUrl.isNotBlank()) {
                    autoHealthChecked = true
                    checkBridgeHealth()
                }
            }
        }
    }

    private fun computeOwnAiState(
        baseUrl: String,
        linkState: BackendLinkState,
        hasCreds: Boolean
    ): OwnAiState = when {
        baseUrl.isBlank() -> OwnAiState.UNAVAILABLE
        linkState is BackendLinkState.Reachable && hasCreds -> OwnAiState.CONNECTED_BRIDGE
        else -> OwnAiState.AWAITING_CORE
    }

    private fun startClockAndTelemetryLoop() {
        viewModelScope.launch {
            while (isActive) {
                val now = Date()
                val snap = telemetryProvider.snapshot()
                _uiState.update {
                    it.copy(
                        telemetry = snap,
                        currentTimeLabel = timeFormat.format(now),
                        currentDateLabel = dateFormat.format(now).uppercase(Locale.getDefault())
                    )
                }
                delay(2_000L)
            }
        }
    }

    fun openApp(appId: BankayAppId) {
        if (appId == BankayAppId.DESKTOP) {
            minimizeAllWindows()
            _uiState.update { it.copy(isLauncherOpen = false) }
            return
        }

        val current = _uiState.value
        val existing = current.windows.find { it.appId == appId }
        val z = ++nextZIndex

        val updatedWindows = if (existing != null) {
            current.windows.map { win ->
                if (win.appId == appId) win.copy(isMinimized = false, zIndex = z) else win
            }
        } else {
            val cascadeIndex = current.windows.size % 5
            current.windows + WindowInstance(
                appId = appId,
                isMinimized = false,
                isMaximized = false,
                zIndex = z,
                offsetX = (cascadeIndex * 26f) - 20f,
                offsetY = (cascadeIndex * 24f) - 10f
            )
        }

        _uiState.update {
            it.copy(
                windows = updatedWindows,
                activeWindowId = appId,
                isLauncherOpen = false
            )
        }
        appendAuditLog(
            actor = current.settings.operatorAlias,
            action = if (existing != null) "Ventana enfocada: ${appId.title}" else "Módulo abierto: ${appId.title}",
            moduleCode = appId.code
        )
    }

    fun focusWindow(appId: BankayAppId) {
        val z = ++nextZIndex
        _uiState.update { state ->
            val updated = state.windows.map { win ->
                if (win.appId == appId) win.copy(isMinimized = false, zIndex = z) else win
            }
            state.copy(windows = updated, activeWindowId = appId)
        }
    }

    fun minimizeWindow(appId: BankayAppId) {
        _uiState.update { state ->
            val updated = state.windows.map { win ->
                if (win.appId == appId) win.copy(isMinimized = true) else win
            }
            val nextTop = updated.filter { !it.isMinimized }.maxByOrNull { it.zIndex }?.appId
            state.copy(windows = updated, activeWindowId = nextTop)
        }
    }

    fun toggleMaximizeWindow(appId: BankayAppId) {
        val z = ++nextZIndex
        _uiState.update { state ->
            val updated = state.windows.map { win ->
                if (win.appId == appId) {
                    win.copy(isMaximized = !win.isMaximized, isMinimized = false, zIndex = z)
                } else {
                    win
                }
            }
            state.copy(windows = updated, activeWindowId = appId)
        }
    }

    fun closeWindow(appId: BankayAppId) {
        _uiState.update { state ->
            val updated = state.windows.filterNot { it.appId == appId }
            val nextTop = updated.filter { !it.isMinimized }.maxByOrNull { it.zIndex }?.appId
            state.copy(windows = updated, activeWindowId = nextTop)
        }
        appendAuditLog(
            actor = _uiState.value.settings.operatorAlias,
            action = "Ventana cerrada: ${appId.title}",
            moduleCode = appId.code
        )
    }

    fun minimizeAllWindows() {
        _uiState.update { state ->
            state.copy(
                windows = state.windows.map { it.copy(isMinimized = true) },
                activeWindowId = null
            )
        }
    }

    fun dragWindow(appId: BankayAppId, deltaX: Float, deltaY: Float) {
        _uiState.update { state ->
            state.copy(
                windows = state.windows.map { win ->
                    if (win.appId == appId && !win.isMaximized) {
                        win.copy(
                            offsetX = (win.offsetX + deltaX).coerceIn(-420f, 420f),
                            offsetY = (win.offsetY + deltaY).coerceIn(-260f, 360f)
                        )
                    } else {
                        win
                    }
                }
            )
        }
    }

    fun toggleLauncher() {
        _uiState.update { it.copy(isLauncherOpen = !it.isLauncherOpen) }
    }

    fun closeLauncher() {
        _uiState.update { it.copy(isLauncherOpen = false) }
    }

    fun showBootMenu() {
        _uiState.update { it.copy(isBootMenuVisible = true, isLauncherOpen = false) }
    }

    fun dismissBootMenu(targetApp: BankayAppId? = null) {
        _uiState.update { it.copy(isBootMenuVisible = false) }
        if (targetApp != null && targetApp != BankayAppId.DESKTOP) {
            openApp(targetApp)
        } else if (targetApp == BankayAppId.DESKTOP) {
            minimizeAllWindows()
        }
    }

    fun probeConnectedModules() {
        checkBridgeHealth()
        fetchStoreConfig()
        fetchOwnAiNativeStatus()
        if (_uiState.value.hasSessionCredentials) {
            fetchCoreAiStatus()
            fetchOsGates()
            fetchJarvis5Ops()
            fetchStoreAccountAndVendors()
            fetchAdminAndSystemDiagnostics()
            fetchProRolesAndAudit()
        }
    }

    fun setSessionLocked(locked: Boolean) {
        _uiState.update { it.copy(isSessionLocked = locked, isLauncherOpen = false) }
        appendAuditLog(
            actor = _uiState.value.settings.operatorAlias,
            action = if (locked) "Bloqueo visual de sesión activado." else "Sesión visual desbloqueada.",
            moduleCode = "CFG-10"
        )
    }

    fun refreshLocalDiagnostics() {
        val snap = telemetryProvider.snapshot()
        _uiState.update { it.copy(telemetry = snap) }
        pushNotification(
            title = "Diagnóstico local actualizado",
            message = "Memoria de app: ${snap.appMemoryUsedMb} MB / ${snap.appMemoryMaxMb} MB · Red: ${snap.networkTransport}.",
            category = NotificationCategory.SYSTEM,
            severity = NotificationSeverity.INFO
        )
        appendAuditLog(
            actor = _uiState.value.settings.operatorAlias,
            action = "Diagnóstico local ejecutado.",
            moduleCode = "KRN-07"
        )
    }

    fun updateSettings(transform: (OsSettings) -> OsSettings) {
        val updated = transform(_uiState.value.settings)
        viewModelScope.launch {
            preferencesRepository.saveSettings(updated)
        }
        _uiState.update { it.copy(settings = updated) }
    }

    fun applySessionCredentials(wpNonce: String, authorizationHeader: String) {
        sessionWpNonce = wpNonce.trim().takeIf { it.isNotEmpty() }
        sessionAuthorization = authorizationHeader.trim().takeIf { it.isNotEmpty() }
        val hasCreds = sessionWpNonce != null || sessionAuthorization != null

        _uiState.update { state ->
            state.copy(
                hasSessionCredentials = hasCreds,
                ownAiState = computeOwnAiState(state.settings.backendBaseUrl, state.backendLinkState, hasCreds),
                settingsFeedback = if (hasCreds) {
                    "Credenciales cargadas solo en memoria de sesión (no se guardan en disco)."
                } else {
                    "Credenciales de sesión borradas."
                }
            )
        }
        appendAuditLog(
            actor = _uiState.value.settings.operatorAlias,
            action = if (hasCreds) "Credenciales de sesión REST cargadas en RAM." else "Credenciales de sesión limpiadas.",
            moduleCode = "CFG-10"
        )
        if (hasCreds) {
            fusionCoordinator.fetchProRolesAndAudit()
        }
    }

    fun signInWithWordPressAppPassword(username: String, appPassword: String) {
        val user = username.trim()
        val pass = appPassword.trim()
        if (user.isEmpty() || pass.isEmpty()) {
            _uiState.update { it.copy(settingsFeedback = "Ingresa usuario y contraseña de aplicación.") }
            return
        }
        val raw = "$user:$pass".toByteArray(Charsets.UTF_8)
        val encoded = android.util.Base64.encodeToString(raw, android.util.Base64.NO_WRAP)
        applySessionCredentials(wpNonce = "", authorizationHeader = "Basic $encoded")
        updateSettings { it.copy(operatorAlias = user) }
        appendAuditLog(
            actor = user,
            action = "Inicio de sesión con Application Password en RAM; consultando capacidades.",
            moduleCode = "CFG-10"
        )
    }

    fun saveConnectionSettings(rawUrl: String, requireTlsOnly: Boolean) {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty()) {
            clearConnectionSettings()
            return
        }
        when (val validation = BankayRestClientFactory.validateBaseUrl(trimmed, requireTlsOnly)) {
            is UrlValidationResult.Invalid -> {
                _uiState.update { it.copy(settingsFeedback = validation.message) }
                pushNotification(
                    title = "URL no válida",
                    message = validation.message,
                    category = NotificationCategory.SECURITY,
                    severity = NotificationSeverity.WARNING
                )
            }

            is UrlValidationResult.Valid -> {
                val updated = _uiState.value.settings.copy(
                    backendBaseUrl = validation.normalizedUrl,
                    requireTlsOnly = requireTlsOnly
                )
                viewModelScope.launch {
                    preferencesRepository.saveSettings(updated)
                }
                _uiState.update {
                    it.copy(
                        settings = updated,
                        backendLinkState = BackendLinkState.Ready(validation.normalizedUrl),
                        bridgeHealth = null,
                        coreAiStatus = null,
                        ownAiState = OwnAiState.AWAITING_CORE,
                        settingsFeedback = "URL guardada. Pulsa «Verificar /ai/health» para comprobar el puente BANKAY."
                    )
                }
                appendAuditLog(
                    actor = updated.operatorAlias,
                    action = "URL base BANKAY guardada: ${validation.normalizedUrl}",
                    moduleCode = "CFG-10"
                )
            }
        }
    }

    fun clearConnectionSettings() {
        sessionWpNonce = null
        sessionAuthorization = null
        BankaySessionCookieJar.clear()
        viewModelScope.launch {
            preferencesRepository.clearConnectionUrl()
        }
        val defaultUrl = com.example.data.local.BANKAY_DEFAULT_SERVER_URL
        _uiState.update {
            it.copy(
                settings = it.settings.copy(backendBaseUrl = defaultUrl),
                backendLinkState = BackendLinkState.Ready(defaultUrl),
                bridgeHealth = null,
                coreAiStatus = null,
                hasSessionCredentials = false,
                chatMessages = emptyList(),
                chatHistorySource = null,
                chatError = null,
                ownAiState = OwnAiState.AWAITING_CORE,
                settingsFeedback = "Sesión eliminada y servidor restablecido a $defaultUrl"
            )
        }
        fusionCoordinator.clearFusionState()
        appendAuditLog(
            actor = _uiState.value.settings.operatorAlias,
            action = "Enlace BANKAY y sesión limpiados.",
            moduleCode = "CFG-10"
        )
    }

    fun checkBridgeHealth() {
        val settings = _uiState.value.settings
        val baseUrl = settings.backendBaseUrl.trim()
        if (baseUrl.isEmpty()) {
            _uiState.update {
                it.copy(settingsFeedback = "Configura la URL base real de tu sitio BANKAY primero.")
            }
            return
        }

        _uiState.update {
            it.copy(
                backendLinkState = BackendLinkState.Checking(baseUrl),
                settingsFeedback = "Consultando GET /wp-json/bankay/v1/ai/health..."
            )
        }

        viewModelScope.launch {
            when (val result = bankayRepository.checkBridgeHealth(baseUrl, settings.requireTlsOnly)) {
                is HealthCheckResult.Healthy -> {
                    val link = BackendLinkState.Reachable(baseUrl, result.httpCode, result.latencyMs)
                    val snap = BridgeHealthSnapshot(
                        version = result.dto.version.ifBlank { "—" },
                        architecture = result.dto.architecture.ifBlank { "—" },
                        telegramConfigured = result.dto.telegramConfigured,
                        chatgptSyncApi = result.dto.chatgptSyncApi,
                        latencyMs = result.latencyMs
                    )
                    _uiState.update { state ->
                        state.copy(
                            backendLinkState = link,
                            bridgeHealth = snap,
                            ownAiState = computeOwnAiState(baseUrl, link, state.hasSessionCredentials),
                            settingsFeedback = "Puente BANKAY activo (v${snap.version}, ${result.latencyMs} ms)."
                        )
                    }
                    pushNotification(
                        title = "Puente BANKAY en línea",
                        message = "v${snap.version} · Telegram: ${if (snap.telegramConfigured) "OK" else "No"} · ${result.latencyMs} ms.",
                        category = NotificationCategory.CONNECTION,
                        severity = NotificationSeverity.INFO
                    )
                    appendAuditLog(
                        actor = settings.operatorAlias,
                        action = "GET /bankay/v1/ai/health OK (${result.latencyMs} ms, v${snap.version})",
                        moduleCode = "KRN-07"
                    )
                }

                is HealthCheckResult.FallbackHttp -> {
                    _uiState.update {
                        it.copy(
                            backendLinkState = BackendLinkState.Unreachable(baseUrl, result.detail),
                            bridgeHealth = null,
                            ownAiState = OwnAiState.AWAITING_CORE,
                            settingsFeedback = result.detail
                        )
                    }
                    pushNotification(
                        title = "Respuesta inesperada en /ai/health",
                        message = result.detail,
                        category = NotificationCategory.CONNECTION,
                        severity = NotificationSeverity.WARNING
                    )
                }

                is HealthCheckResult.Unreachable -> {
                    _uiState.update {
                        it.copy(
                            backendLinkState = BackendLinkState.Unreachable(baseUrl, result.reason),
                            bridgeHealth = null,
                            ownAiState = OwnAiState.AWAITING_CORE,
                            settingsFeedback = "Sin conexión: ${result.reason}"
                        )
                    }
                    pushNotification(
                        title = "Fallo al contactar /ai/health",
                        message = result.reason,
                        category = NotificationCategory.CONNECTION,
                        severity = NotificationSeverity.WARNING
                    )
                }
            }
        }
    }

    fun fetchCoreAiStatus() {
        val state = _uiState.value
        val baseUrl = state.settings.backendBaseUrl.trim()
        if (baseUrl.isEmpty() || !state.hasSessionCredentials) {
            _uiState.update {
                it.copy(settingsFeedback = "Necesitas URL base y credenciales de sesión (manage_options) para leer /bankay-ai/v1/status.")
            }
            return
        }
        viewModelScope.launch {
            when (
                val res = bankayRepository.fetchCoreAiStatus(
                    baseUrl = baseUrl,
                    requireTls = state.settings.requireTlsOnly,
                    wpNonce = sessionWpNonce,
                    authorization = sessionAuthorization
                )
            ) {
                is ApiCallResult.Success -> {
                    val d = res.data
                    val snap = CoreAiStatusSnapshot(
                        schema = d.schema.ifBlank { "—" },
                        version = d.version.ifBlank { "—" },
                        coreVersion = d.coreVersion.ifBlank { "—" },
                        coreReady = d.coreReady,
                        registered = d.registered,
                        integrationAvailable = d.integrationAvailable,
                        cortexAvailable = d.cortex?.available ?: false,
                        cortexDiagnostic = d.cortex?.diagnostic ?: d.cortex?.reason ?: "sin dato",
                        capabilityCount = d.capabilityCount,
                        functionCount = d.functionCount
                    )
                    _uiState.update {
                        it.copy(
                            coreAiStatus = snap,
                            settingsFeedback = "Estado BANKAY AI recibido (${snap.schema}, core v${snap.coreVersion})."
                        )
                    }
                    appendAuditLog(
                        actor = state.settings.operatorAlias,
                        action = "GET /bankay-ai/v1/status OK (core_ready=${snap.coreReady})",
                        moduleCode = "ML-08"
                    )
                }

                is ApiCallResult.Failure -> {
                    _uiState.update { it.copy(settingsFeedback = res.message) }
                    pushNotification(
                        title = "No se pudo leer /bankay-ai/v1/status",
                        message = res.message,
                        category = NotificationCategory.AI,
                        severity = NotificationSeverity.WARNING
                    )
                }
            }
        }
    }

    fun syncChatHistory() {
        val state = _uiState.value
        if (!state.canSendJarvisChat) {
            _uiState.update {
                it.copy(chatError = "Conecta el puente (/ai/health) y carga credenciales de sesión para sincronizar el historial.")
            }
            return
        }
        viewModelScope.launch {
            when (
                val res = bankayRepository.fetchChatHistory(
                    baseUrl = state.settings.backendBaseUrl,
                    requireTls = state.settings.requireTlsOnly,
                    wpNonce = sessionWpNonce,
                    authorization = sessionAuthorization
                )
            ) {
                is ApiCallResult.Success -> {
                    val mapped = res.data.items.map { item ->
                        val isUser = item.role.equals("user", ignoreCase = true)
                        JarvisChatMessage(
                            id = newId(),
                            isUser = isUser,
                            text = item.body,
                            timestampLabel = item.at?.takeLast(8) ?: logTimeFormat.format(Date()),
                            requiresApprovalPrompt = !isUser && looksLikeApprovalPrompt(item.body)
                        )
                    }
                    _uiState.update {
                        it.copy(
                            chatMessages = mapped,
                            chatHistorySource = res.data.source ?: "local",
                            chatError = null
                        )
                    }
                }

                is ApiCallResult.Failure -> {
                    _uiState.update { it.copy(chatError = res.message) }
                }
            }
        }
    }

    fun sendJarvisMessage(rawText: String) {
        val text = rawText.trim()
        if (text.isEmpty()) return
        val state = _uiState.value
        if (!state.canSendJarvisChat) {
            _uiState.update {
                it.copy(chatError = "Canal bloqueado: requiere /ai/health activo y credenciales de sesión.")
            }
            return
        }

        val userMsg = JarvisChatMessage(
            id = newId(),
            isUser = true,
            text = text,
            timestampLabel = logTimeFormat.format(Date())
        )
        _uiState.update {
            it.copy(
                chatMessages = it.chatMessages + userMsg,
                isSendingChat = true,
                chatError = null
            )
        }
        voiceController.setPhase(JarvisCorePhase.THINKING)

        viewModelScope.launch {
            when (
                val res = bankayRepository.sendPortadaChat(
                    baseUrl = state.settings.backendBaseUrl,
                    requireTls = state.settings.requireTlsOnly,
                    wpNonce = sessionWpNonce,
                    authorization = sessionAuthorization,
                    text = text
                )
            ) {
                is ApiCallResult.Success -> {
                    val replyText = res.data.reply.ifBlank { "Sin respuesta del servidor." }
                    val botMsg = JarvisChatMessage(
                        id = newId(),
                        isUser = false,
                        text = replyText,
                        timestampLabel = logTimeFormat.format(Date()),
                        requiresApprovalPrompt = looksLikeApprovalPrompt(replyText)
                    )
                    _uiState.update {
                        it.copy(
                            chatMessages = it.chatMessages + botMsg,
                            isSendingChat = false
                        )
                    }
                    voiceController.speak(replyText)
                    appendAuditLog(
                        actor = state.settings.operatorAlias,
                        action = "POST /bankay/v1/portada/chat enviado.",
                        moduleCode = "AI-02"
                    )
                }

                is ApiCallResult.Failure -> {
                    _uiState.update {
                        it.copy(
                            isSendingChat = false,
                            chatError = res.message
                        )
                    }
                    voiceController.notifyBackendFinished()
                }
            }
        }
    }

    fun clearRemoteChatHistory() {
        val state = _uiState.value
        if (!state.canSendJarvisChat) return
        viewModelScope.launch {
            when (
                val res = bankayRepository.clearModalHistory(
                    baseUrl = state.settings.backendBaseUrl,
                    requireTls = state.settings.requireTlsOnly,
                    wpNonce = sessionWpNonce,
                    authorization = sessionAuthorization
                )
            ) {
                is ApiCallResult.Success -> {
                    _uiState.update { it.copy(chatMessages = emptyList(), chatError = null) }
                    appendAuditLog(
                        actor = state.settings.operatorAlias,
                        action = "DELETE /bankay/v1/modal/historial completado.",
                        moduleCode = "AI-02"
                    )
                }

                is ApiCallResult.Failure -> {
                    _uiState.update { it.copy(chatError = res.message) }
                }
            }
        }
    }

    private fun looksLikeApprovalPrompt(text: String): Boolean {
        val low = text.lowercase(Locale.getDefault())
        return low.contains("confirmar") && (low.contains("cancelar") || low.contains("huella"))
    }

    fun clearSettingsFeedback() {
        _uiState.update { it.copy(settingsFeedback = null) }
    }

    // --- Home Launcher & Installed Device Apps ---
    fun refreshInstalledApps() {
        viewModelScope.launch {
            val apps = deviceAppsRepository.loadLaunchableApps()
            _uiState.update { it.copy(installedApps = apps) }
        }
    }

    fun refreshHomeLauncherStatus() {
        val isHome = deviceAppsRepository.isDefaultHomeLauncher()
        _uiState.update { it.copy(isDefaultHomeLauncher = isHome) }
    }

    fun launchDeviceApp(app: InstalledDeviceApp) {
        val launched = deviceAppsRepository.launchApp(app.packageName, app.activityName)
        if (launched) {
            closeLauncher()
            appendAuditLog(
                actor = _uiState.value.settings.operatorAlias,
                action = "App del sistema abierta: ${app.label}",
                moduleCode = "OS-01"
            )
        } else {
            pushNotification(
                title = "No se pudo abrir ${app.label}",
                message = "Verifica si la aplicación sigue instalada.",
                category = NotificationCategory.SYSTEM,
                severity = NotificationSeverity.WARNING
            )
        }
    }

    fun openDefaultHomePicker() {
        deviceAppsRepository.openDefaultHomePicker()
    }

    // --- JARVIS Voice Mode (Manual + Modo Live + Free Hand standby + Device Command Router) ---
    private fun handleIncomingVoiceUtterance(rawText: String) {
        val state = _uiState.value
        val hasPendingToken = !state.fusion.pendingApprovalToken.isNullOrBlank()
        when (
            val route = deviceCommandRouter.route(
                rawCommand = rawText,
                installedApps = state.installedApps,
                hasPendingApprovalToken = hasPendingToken,
                onLaunchDeviceApp = ::launchDeviceApp
            )
        ) {
            is DeviceCommandResult.Handled -> {
                voiceController.setPhase(JarvisCorePhase.EXECUTING)
                voiceController.setDeviceActionNote(route.spokenReply)
                route.moduleToOpen?.let { openApp(it) }
                appendChatBubble(isUser = true, text = rawText)
                appendChatBubble(isUser = false, text = "[Acción local] ${route.spokenReply}")
                voiceController.speak(route.spokenReply)
                appendAuditLog(
                    actor = "JARVIS-VOICE",
                    action = route.spokenReply,
                    moduleCode = "AI-02"
                )
            }
            DeviceCommandResult.ApprovePendingToken -> {
                voiceController.setPhase(JarvisCorePhase.EXECUTING)
                appendChatBubble(isUser = true, text = rawText)
                approvePendingAgentAction(speakReply = true)
            }
            DeviceCommandResult.RejectPendingToken -> {
                voiceController.setPhase(JarvisCorePhase.EXECUTING)
                appendChatBubble(isUser = true, text = rawText)
                rejectPendingAgentAction(speakReply = true)
            }
            DeviceCommandResult.ForwardToBackend -> {
                voiceController.setDeviceActionNote(null)
                if (state.voiceTargetAgent) {
                    if (!state.hasSessionCredentials) {
                        val msg = "Conecta tu sesión en Ajustes para enviar órdenes al agente autónomo."
                        voiceController.speak(msg)
                        _uiState.update { it.copy(chatError = msg) }
                        return
                    }
                    voiceController.setPhase(JarvisCorePhase.EXECUTING)
                    appendChatBubble(isUser = true, text = rawText)
                    fusionCoordinator.sendAutonomousGoal(rawText) { reply ->
                        appendChatBubble(isUser = false, text = "[Agente AA] $reply")
                        voiceController.speak(reply)
                    }
                } else {
                    if (!state.canSendJarvisChat) {
                        val msg = "Canal BANKAY Core aún no está listo. Verifica la conexión y tu sesión."
                        _uiState.update { it.copy(chatError = msg) }
                        voiceController.speak(msg)
                        return
                    }
                    sendJarvisMessage(rawText)
                }
            }
        }
    }

    private fun appendChatBubble(isUser: Boolean, text: String) {
        val msg = JarvisChatMessage(
            id = newId(),
            isUser = isUser,
            text = text,
            timestampLabel = logTimeFormat.format(Date()),
            requiresApprovalPrompt = !isUser && looksLikeApprovalPrompt(text)
        )
        _uiState.update { it.copy(chatMessages = it.chatMessages + msg) }
    }

    fun startVoiceListening() = voiceController.startListening()
    fun stopVoiceListening() = voiceController.stopAll()
    fun toggleLiveVoiceMode() {
        if (_uiState.value.voiceState.isLiveActive) voiceController.stopAll()
        else voiceController.startLiveMode()
    }
    fun startLiveVoiceIfIdle() {
        if (!_uiState.value.voiceState.isLiveActive) voiceController.startLiveMode()
    }
    fun toggleFreeHandMode() {
        if (_uiState.value.voiceState.isFreeHandActive) voiceController.stopAll()
        else voiceController.startFreeHandMode()
    }
    fun setVoiceTargetAgent(useAgentDirect: Boolean) {
        _uiState.update { it.copy(voiceTargetAgent = useAgentDirect) }
    }
    fun toggleVoiceTts() = voiceController.toggleTts()
    fun clearVoiceError() = voiceController.clearError()
    fun pauseVoiceForBackground() = voiceController.pauseForBackground()

    override fun onCleared() {
        voiceController.release()
        super.onCleared()
    }

    // --- Delegated BANKAY-JARVIS-OS 1.5.2 Native Fusion actions ---
    fun fetchOwnAiNativeStatus() = fusionCoordinator.fetchOwnAiNativeStatus()
    fun fetchMarketOverview(forceRefresh: Boolean = false) = fusionCoordinator.fetchMarketOverview(forceRefresh)
    fun fetchMarketMetrics() = fusionCoordinator.fetchMarketMetrics()
    fun fetchProductDetailAndOrderBook(productId: Int) = fusionCoordinator.fetchProductDetailAndOrderBook(productId)
    fun clearSelectedProductDetail() = fusionCoordinator.clearSelectedProductDetail()
    fun fetchFxData(currency: String = "USD") = fusionCoordinator.fetchFxData(currency)
    fun fetchExchangeData(direction: String = "all") = fusionCoordinator.fetchExchangeData(direction)
    fun placeMarketOrder(productId: Int, side: String, price: Double, quantity: Double) =
        fusionCoordinator.placeMarketOrder(productId, side, price, quantity)
    fun cancelMarketOrder(orderId: Int) = fusionCoordinator.cancelMarketOrder(orderId)
    fun extendMarketOrder(orderId: Int) = fusionCoordinator.extendMarketOrder(orderId)
    fun prepareMarketQuote(quoteId: Int) = fusionCoordinator.prepareMarketQuote(quoteId)
    fun confirmMarketTrade(tradeId: Int) = fusionCoordinator.confirmMarketTrade(tradeId)
    fun fetchMiMatches() = fusionCoordinator.fetchMiMatches()
    fun acceptMiMatch(matchId: Int) = fusionCoordinator.acceptMiMatch(matchId)
    fun completeMiMatch(matchId: Int) = fusionCoordinator.completeMiMatch(matchId)
    fun fetchMiPortfolio(userId: Int) = fusionCoordinator.fetchMiPortfolio(userId)
    fun fetchMarketLiveStatus() = fusionCoordinator.fetchMarketLiveStatus()
    fun clearMarketFeedback() = fusionCoordinator.clearMarketFeedback()
    fun fetchServiceTree() = fusionCoordinator.fetchServiceTree()
    fun runServiceCapability(capability: String, input: Map<String, String> = emptyMap(), confirmed: Boolean = true) =
        fusionCoordinator.runServiceCapability(capability, input, confirmed)
    fun clearServiceRunResult() = fusionCoordinator.clearServiceRunResult()
    fun fetchErpStatusAndDashboard() = fusionCoordinator.fetchErpStatusAndDashboard()
    fun fetchErpContexts() = ecosystemCoordinator.fetchErpContexts()
    fun selectErpContext(companyId: Int, unitId: Int) = ecosystemCoordinator.selectErpContext(companyId, unitId)
    fun runErpBootstrap(limit: Int = 80, siteCompany: Boolean = true) = ecosystemCoordinator.runErpBootstrap(limit, siteCompany)
    fun runErpCompanySetup(currency: String = "CUP", year: Int? = null, month: Int? = null) =
        ecosystemCoordinator.runErpCompanySetup(currency, year, month)
    fun fetchErpIntegrity() = ecosystemCoordinator.fetchErpIntegrity()
    fun fetchErpModuleDetail(moduleKey: String) = ecosystemCoordinator.fetchErpModuleDetail(moduleKey)
    fun runErpWorkbenchPayload(moduleKey: String, actionKey: String, fields: Map<String, Any?>) =
        ecosystemCoordinator.runErpWorkbenchPayload(moduleKey, actionKey, fields)
    fun fetchErpStandardReport(reportKey: String) = ecosystemCoordinator.fetchErpStandardReport(reportKey)
    fun exportErpReportCsv(reportKey: String) = ecosystemCoordinator.exportErpReportCsv(reportKey)
    fun fetchEfePreview(period: String, modelCodes: List<String>) = ecosystemCoordinator.fetchEfePreview(period, modelCodes)
    fun validateEfeModel(period: String, modelCode: String) = ecosystemCoordinator.validateEfeModel(period, modelCode)
    fun downloadEfePdf(period: String, modelCodes: List<String>) = ecosystemCoordinator.downloadEfePdf(period, modelCodes)
    fun downloadEfeXml(period: String, modelCodes: List<String>) = ecosystemCoordinator.downloadEfeXml(period, modelCodes)
    fun emailEfePdf(period: String, modelCodes: List<String>) = ecosystemCoordinator.emailEfePdf(period, modelCodes)
    fun fetchStoreConfig() = ecosystemCoordinator.fetchStoreConfig()
    fun fetchStoreProducts(search: String? = null) = ecosystemCoordinator.fetchStoreProducts(search)
    fun fetchStoreAccountAndVendors() = ecosystemCoordinator.fetchStoreAccountAndVendors()
    fun fetchVendorRelations(vendorId: Int) = ecosystemCoordinator.fetchVendorRelations(vendorId)
    fun createRelationship(relationType: String, ownerUserId: Int, relatedUserId: Int) =
        ecosystemCoordinator.createRelationship(relationType, ownerUserId, relatedUserId)
    fun deleteRelationship(relationshipId: Int, refreshVendorId: Int? = null) =
        ecosystemCoordinator.deleteRelationship(relationshipId, refreshVendorId)
    fun fetchDeliveryData() = ecosystemCoordinator.fetchDeliveryData()
    fun fetchDeliveryFeeContext(orderId: Int, feeToken: String) = ecosystemCoordinator.fetchDeliveryFeeContext(orderId, feeToken)
    fun submitDeliveryFeeOffer(orderId: Int, feeToken: String, party: String, amount: Double?, cancel: Boolean = false) =
        ecosystemCoordinator.submitDeliveryFeeOffer(orderId, feeToken, party, amount, cancel)
    fun decideDeliveryFee(orderId: Int, feeToken: String, decision: String) =
        ecosystemCoordinator.decideDeliveryFee(orderId, feeToken, decision)
    fun releaseDeliveryFee(orderId: Int, feeToken: String) =
        ecosystemCoordinator.releaseDeliveryFee(orderId, feeToken)
    fun setDriverLocation(driverEmail: String, latitude: Double, longitude: Double, speed: Double) =
        ecosystemCoordinator.setDriverLocation(driverEmail, latitude, longitude, speed)
    fun setTrackMeStatus(driverEmail: String, trackMeStatus: Boolean) =
        ecosystemCoordinator.setTrackMeStatus(driverEmail, trackMeStatus)
    fun fetchJarvis5Ops() = ecosystemCoordinator.fetchJarvis5Ops()
    fun planJarvis5Mission(message: String) = ecosystemCoordinator.planJarvis5Mission(message)
    fun approveJarvis5Mission(missionId: String) = ecosystemCoordinator.approveJarvis5Mission(missionId)
    fun executeJarvis5Mission(missionId: String) = ecosystemCoordinator.executeJarvis5Mission(missionId)
    fun stopJarvis5Mission(missionId: String) = ecosystemCoordinator.stopJarvis5Mission(missionId)
    fun chatJarvis5(message: String) = ecosystemCoordinator.chatJarvis5(message)
    fun fetchJarvis5Receipt(receiptId: String) = ecosystemCoordinator.fetchJarvis5Receipt(receiptId)
    fun diagnoseJarvis5Repair() = ecosystemCoordinator.diagnoseJarvis5Repair()
    fun applyJarvis5Repair(kind: String) = ecosystemCoordinator.applyJarvis5Repair(kind)
    fun rollbackJarvis5Repair(backupId: String) = ecosystemCoordinator.rollbackJarvis5Repair(backupId)
    fun fetchCouncilAgents() = ecosystemCoordinator.fetchCouncilAgents()
    fun askCouncil(text: String) = ecosystemCoordinator.askCouncil(text)
    fun fetchSiteIntelligence(scan: Boolean = false) = ecosystemCoordinator.fetchSiteIntelligence(scan)
    fun fetchChannelParityAndAccess() = ecosystemCoordinator.fetchChannelParityAndAccess()
    fun createChannelLinkCode(channel: String = "telegram") = ecosystemCoordinator.createChannelLinkCode(channel)
    fun fetchAdminAndSystemDiagnostics() = ecosystemCoordinator.fetchAdminAndSystemDiagnostics()
    fun dispatchUnifiedContract(capability: String, rawInputJson: String = "{}") =
        ecosystemCoordinator.dispatchUnifiedContract(capability, rawInputJson)
    fun fetchArcadeAndAiContent() = ecosystemCoordinator.fetchArcadeAndAiContent()
    fun generateAiContentForDate(date: String) = ecosystemCoordinator.generateAiContentForDate(date)
    fun fetchProRolesAndAudit() = fusionCoordinator.fetchProRolesAndAudit()
    fun fetchOsGates() = fusionCoordinator.fetchOsGates()
    fun fetchMark85Status() = fusionCoordinator.fetchMark85Status()
    fun fetchAgentCatalog() = fusionCoordinator.fetchAgentCatalog()
    fun runAgentSkill(skillId: String) = fusionCoordinator.runAgentSkill(skillId) { reply ->
        voiceController.speak(reply)
    }
    fun approvePendingAgentAction(speakReply: Boolean = false) = fusionCoordinator.approvePendingToken { reply ->
        appendChatBubble(isUser = false, text = "[Aprobado] $reply")
        if (speakReply) voiceController.speak(reply)
    }
    fun rejectPendingAgentAction(speakReply: Boolean = false) = fusionCoordinator.rejectPendingToken { reply ->
        appendChatBubble(isUser = false, text = "[Cancelado] $reply")
        if (speakReply) voiceController.speak(reply)
    }
    fun sendAutonomousGoal(goalText: String) = fusionCoordinator.sendAutonomousGoal(goalText)
    fun stopAutonomousAgent() = fusionCoordinator.stopAutonomousAgent()
    fun createPairingLink() = fusionCoordinator.createPairingLink()
    fun startLogin2Fa(login: String, password: String) = fusionCoordinator.startLogin2Fa(login, password)
    fun checkLogin2FaStatus() = fusionCoordinator.checkLogin2FaStatus()
    fun fetchOwnAiConfig() = ecosystemCoordinator.fetchOwnAiConfig()
    fun saveOwnAiConfig(enabled: Boolean) = ecosystemCoordinator.saveOwnAiConfig(enabled)
    fun testOwnAiPrompt(prompt: String) = ecosystemCoordinator.testOwnAiPrompt(prompt)
    fun fetchJarvisTasks() = ecosystemCoordinator.fetchJarvisTasks()
    fun fetchAiBridgeContext() = ecosystemCoordinator.fetchAiBridgeContext()
    fun linkTelegramViaAiBridge(code: String) = ecosystemCoordinator.linkTelegramViaAiBridge(code)
    fun callAiOperatorBridge(
        route: String,
        action: String,
        message: String,
        bearerTokenRam: String? = null,
        callbackData: String? = null
    ) = ecosystemCoordinator.callAiOperatorBridge(route, action, message, bearerTokenRam, callbackData)

    fun handleSystemBack(): Boolean {
        val state = _uiState.value
        return when {
            state.isSessionLocked -> true
            state.isLauncherOpen -> {
                closeLauncher()
                true
            }
            state.visibleTopWindow != null -> {
                minimizeWindow(state.visibleTopWindow!!.appId)
                true
            }
            else -> false
        }
    }

    private fun pushNotification(
        title: String,
        message: String,
        category: NotificationCategory,
        severity: NotificationSeverity
    ) {
        val entry = OsNotification(
            id = newId(),
            title = title,
            message = message,
            timestampLabel = logTimeFormat.format(Date()),
            category = category,
            severity = severity,
            isRead = false
        )
        _uiState.update { state ->
            state.copy(notifications = (listOf(entry) + state.notifications).take(50))
        }
    }

    private fun appendAuditLog(actor: String, action: String, moduleCode: String) {
        val entry = AuditLogEntry(
            id = newId(),
            timestampLabel = logTimeFormat.format(Date()),
            actor = actor,
            action = action,
            moduleCode = moduleCode
        )
        _uiState.update { state ->
            state.copy(auditLog = (listOf(entry) + state.auditLog).take(80))
        }
    }

    private fun buildInitialNotifications(): List<OsNotification> {
        val now = logTimeFormat.format(Date())
        return listOf(
            OsNotification(
                id = newId(),
                title = "Contratos modal-asistente 6.0.1 integrados",
                message = "Rutas reales registradas: /bankay/v1/ai/health, /portada/chat, /portada/history, /modal/historial y /bankay-ai/v1/status.",
                timestampLabel = now,
                category = NotificationCategory.SYSTEM,
                severity = NotificationSeverity.INFO,
                isRead = false
            ),
            OsNotification(
                id = newId(),
                title = "OwnAILoader esperando conexión",
                message = "Sin servidor configurado ni credenciales de sesión en RAM, el canal de comandos permanece bloqueado.",
                timestampLabel = now,
                category = NotificationCategory.AI,
                severity = NotificationSeverity.OFFLINE,
                isRead = false
            ),
            OsNotification(
                id = newId(),
                title = "Configuración pendiente",
                message = "Ingresa la URL base de tu WordPress BANKAY en Configuración → Conexiones para probar /ai/health.",
                timestampLabel = now,
                category = NotificationCategory.CONNECTION,
                severity = NotificationSeverity.WARNING,
                isRead = false
            )
        )
    }

    private fun newId(): String = UUID.randomUUID().toString()
}
