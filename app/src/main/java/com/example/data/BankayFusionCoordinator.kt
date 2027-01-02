package com.example.data

import com.example.data.api.ApiCallResult
import com.example.data.api.BankayFusionRepository
import com.example.ui.model.AgentSkillSnapshot
import com.example.ui.model.AgentToolSnapshot
import com.example.ui.model.AutonomousSessionSnapshot
import com.example.ui.model.BankayFusionState
import com.example.ui.model.BankayOsUiState
import com.example.ui.model.ErpDashboardSnapshot
import com.example.ui.model.ErpHealthSnapshot
import com.example.ui.model.FxRateSnapshot
import com.example.ui.model.Login2FaChallengeSnapshot
import com.example.ui.model.MarketBreadthSnapshot
import com.example.ui.model.MarketCountdownSnapshot
import com.example.ui.model.MarketLiveStatusSnapshot
import com.example.ui.model.MarketMoverSnapshot
import com.example.ui.model.MarketOrderSnapshot
import com.example.ui.model.MarketProductDetailSnapshot
import com.example.ui.model.MarketQuoteSnapshot
import com.example.ui.model.MarketSectorSnapshot
import com.example.ui.model.MarketSignalSnapshot
import com.example.ui.model.MarketTerminalSnapshot
import com.example.ui.model.MarketTradeSnapshot
import com.example.ui.model.MasterControlSnapshot
import com.example.ui.model.MiMatchSnapshot
import com.example.ui.model.NotificationCategory
import com.example.ui.model.NotificationSeverity
import com.example.ui.model.OrderBookLevelSnapshot
import com.example.ui.model.OsGateSnapshot
import com.example.ui.model.OwnAiNativeSnapshot
import com.example.ui.model.PairingLinkSnapshot
import com.example.ui.model.RemoteAuditItem
import com.example.ui.model.RoleCapabilitiesSnapshot
import com.example.ui.model.ServiceCapabilitySnapshot
import com.example.ui.model.ServicePluginSnapshot
import com.example.ui.model.ServiceTreeSnapshot
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import android.util.Base64
import java.security.SecureRandom

class BankayFusionCoordinator(
    private val scope: CoroutineScope,
    private val uiState: MutableStateFlow<BankayOsUiState>,
    private val repository: BankayFusionRepository,
    private val nonceProvider: () -> String?,
    private val authProvider: () -> String?,
    private val onAudit: (actor: String, action: String, moduleCode: String) -> Unit,
    private val onNotify: (title: String, message: String, category: NotificationCategory, severity: NotificationSeverity) -> Unit,
    private val onSessionEstablished: (wpNonce: String?, authorization: String?) -> Unit
) {

    private fun updateFusion(transform: (BankayFusionState) -> BankayFusionState) {
        uiState.update { it.copy(fusion = transform(it.fusion)) }
    }

    private fun baseUrlAndTls(): Pair<String, Boolean>? {
        val s = uiState.value.settings
        val url = s.backendBaseUrl.trim()
        return if (url.isEmpty()) null else url to s.requireTlsOnly
    }

    // --- OwnAILoader ---
    fun fetchOwnAiNativeStatus() {
        val (baseUrl, tls) = baseUrlAndTls() ?: run {
            updateFusion { it.copy(ownAiNativeError = "Configura la URL base de BANKAY en Ajustes.") }
            return
        }
        val hasCreds = uiState.value.hasSessionCredentials
        updateFusion { it.copy(isLoadingOwnAiNative = true, ownAiNativeError = null) }

        scope.launch {
            if (hasCreds) {
                when (val res = repository.fetchOwnAiStatus(baseUrl, tls, nonceProvider(), authProvider())) {
                    is ApiCallResult.Success -> {
                        val d = res.data
                        val snap = OwnAiNativeSnapshot(
                            registered = d.registered,
                            loaded = d.loaded,
                            available = d.available,
                            ready = d.ready,
                            provider = d.provider,
                            providerLabel = d.providerLabel,
                            model = d.model,
                            transport = d.transport,
                            nativeReady = d.nativeReady,
                            externalReady = d.externalReady,
                            reason = d.reason
                        )
                        updateFusion { it.copy(ownAiNative = snap, isLoadingOwnAiNative = false, ownAiNativeError = null) }
                        onAudit(uiState.value.settings.operatorAlias, "GET /bankay/v1/own-ai/status OK (ready=${d.ready})", "ML-08")
                    }
                    is ApiCallResult.Failure -> {
                        updateFusion { it.copy(isLoadingOwnAiNative = false, ownAiNativeError = res.message) }
                    }
                }
            } else {
                when (val res = repository.fetchOwnAiDescriptor(baseUrl, tls)) {
                    is ApiCallResult.Success -> {
                        val d = res.data
                        val snap = OwnAiNativeSnapshot(
                            registered = d.provider.isNotBlank(),
                            loaded = true,
                            available = false,
                            ready = false,
                            provider = d.provider.ifBlank { d.providerDetected },
                            providerLabel = "BANKAY Own AI (descriptor público)",
                            model = d.model,
                            transport = "native_in_process",
                            nativeReady = false,
                            externalReady = false,
                            reason = "Inicia sesión en RAM para consultar /own-ai/status completo."
                        )
                        updateFusion { it.copy(ownAiNative = snap, isLoadingOwnAiNative = false, ownAiNativeError = null) }
                        onAudit(uiState.value.settings.operatorAlias, "GET /bankay/v1/jarvis-fe/own-ai OK", "ML-08")
                    }
                    is ApiCallResult.Failure -> {
                        updateFusion { it.copy(isLoadingOwnAiNative = false, ownAiNativeError = res.message) }
                    }
                }
            }
        }
    }

    // --- Market Terminal + Countdown + MatchMe ---
    fun fetchMarketOverview(forceRefresh: Boolean = false) {
        val (baseUrl, tls) = baseUrlAndTls() ?: run {
            updateFusion { it.copy(marketError = "Configura la URL base de BANKAY para consultar el terminal.") }
            return
        }
        updateFusion { it.copy(isLoadingMarket = true, marketError = null) }

        scope.launch {
            if (forceRefresh) {
                repository.refreshMarketTerminal(baseUrl, tls)
            }
            var firstError: String? = null

            when (val res = repository.fetchMarketTerminal(baseUrl, tls)) {
                is ApiCallResult.Success -> {
                    val d = res.data
                    val snap = MarketTerminalSnapshot(
                        date = d.date.ifBlank { "—" },
                        phase = d.phase.ifBlank { "—" },
                        breadth = MarketBreadthSnapshot(
                            up = d.breadth?.up ?: 0,
                            down = d.breadth?.down ?: 0,
                            flat = d.breadth?.flat ?: 0,
                            total = d.breadth?.total ?: 0
                        ),
                        sectors = d.sectors.map {
                            MarketSectorSnapshot(it.category, it.count, it.up, it.down, it.volume)
                        },
                        movers = d.movers.map {
                            MarketMoverSnapshot(
                                id = it.id,
                                name = it.name.ifBlank { it.title }.ifBlank { "Item #${it.id}" },
                                category = it.category,
                                price = it.price,
                                deltaPct = it.deltaPct
                            )
                        }
                    )
                    updateFusion { it.copy(marketTerminal = snap) }
                    onAudit(uiState.value.settings.operatorAlias, "GET /bankay/v1/market/terminal OK (${d.movers.size} movers)", "MKT-05")
                }
                is ApiCallResult.Failure -> {
                    firstError = res.message
                }
            }

            when (val cd = repository.fetchMarketCountdown(baseUrl, tls)) {
                is ApiCallResult.Success -> {
                    val s = cd.data
                    updateFusion {
                        it.copy(
                            marketCountdown = MarketCountdownSnapshot(
                                waitingOrders = s.waitingOrders,
                                openOrders = s.openOrders,
                                activeWindows = s.activeWindows,
                                earliestExpiresAt = s.earliestExpiresAt
                            )
                        )
                    }
                }
                is ApiCallResult.Failure -> {
                    if (firstError == null) firstError = cd.message
                }
            }

            updateFusion { it.copy(isLoadingMarket = false, marketError = firstError) }
        }
    }

    fun fetchMiMatches() {
        val (baseUrl, tls) = baseUrlAndTls() ?: run {
            updateFusion { it.copy(marketError = "Configura la URL base primero.") }
            return
        }
        if (!uiState.value.hasSessionCredentials) {
            updateFusion { it.copy(marketError = "Carga credenciales de sesión en RAM para consultar /mi/matches.") }
            return
        }
        updateFusion { it.copy(isLoadingMarket = true, marketError = null) }
        scope.launch {
            when (val res = repository.fetchMiMatchesRaw(baseUrl, tls, nonceProvider(), authProvider())) {
                is ApiCallResult.Success -> {
                    val rows = res.data.optJSONArray("rows") ?: JSONArray()
                    val parsed = buildList {
                        for (i in 0 until rows.length()) {
                            val obj = rows.optJSONObject(i) ?: continue
                            add(
                                MiMatchSnapshot(
                                    id = obj.optString("id").ifBlank { (i + 1).toString() },
                                    title = obj.optString("product_name")
                                        .ifBlank { obj.optString("title") }
                                        .ifBlank { "Match #${obj.optString("id")}" },
                                    status = obj.optString("status").ifBlank { "activo" },
                                    score = obj.optString("overall_score").ifBlank { "—" }
                                )
                            )
                        }
                    }
                    updateFusion {
                        it.copy(
                            miMatches = parsed,
                            marketMatchesLoaded = true,
                            isLoadingMarket = false,
                            marketError = null
                        )
                    }
                    onAudit(uiState.value.settings.operatorAlias, "GET /bankay/v1/mi/matches OK (${parsed.size})", "MKT-05")
                }
                is ApiCallResult.Failure -> {
                    updateFusion { it.copy(isLoadingMarket = false, marketError = res.message) }
                }
            }
        }
    }

    fun fetchMarketMetrics() {
        val (baseUrl, tls) = baseUrlAndTls() ?: run {
            updateFusion { it.copy(marketError = "Configura la URL base primero.") }
            return
        }
        updateFusion { it.copy(isLoadingMarket = true, marketError = null) }
        scope.launch {
            when (val res = repository.fetchMarketMetricsRaw(baseUrl, tls)) {
                is ApiCallResult.Success -> {
                    val arr = res.data.optJSONArray("metrics") ?: res.data.optJSONArray("rows") ?: JSONArray()
                    val products = buildList {
                        for (i in 0 until arr.length()) {
                            val obj = arr.optJSONObject(i) ?: continue
                            add(
                                MarketMoverSnapshot(
                                    id = obj.optLong("product_id", obj.optLong("id", (i + 1).toLong())),
                                    name = obj.optString("name").ifBlank { obj.optString("title") }.ifBlank { "Producto #${obj.optLong("id")}" },
                                    category = obj.optString("category").ifBlank { obj.optString("sector") }.ifBlank { "General" },
                                    price = obj.optDouble("price", obj.optDouble("last_price", 0.0)),
                                    deltaPct = obj.optDouble("delta_pct", obj.optDouble("change_pct", 0.0))
                                )
                            )
                        }
                    }
                    updateFusion { it.copy(marketMetricsProducts = products, isLoadingMarket = false, marketError = null) }
                    onAudit(uiState.value.settings.operatorAlias, "GET /market/terminal/metrics OK (${products.size})", "MKT-05")
                }
                is ApiCallResult.Failure -> updateFusion { it.copy(isLoadingMarket = false, marketError = res.message) }
            }
        }
    }

    fun fetchProductDetailAndOrderBook(productId: Int) {
        val (baseUrl, tls) = baseUrlAndTls() ?: return
        updateFusion { it.copy(isLoadingMarket = true, marketError = null) }
        scope.launch {
            when (val res = repository.fetchMarketProductDetailRaw(baseUrl, tls, productId)) {
                is ApiCallResult.Success -> {
                    val obj = res.data
                    val p = obj.optJSONObject("product") ?: JSONObject()
                    val sig = obj.optJSONObject("signal") ?: JSONObject()
                    val book = obj.optJSONObject("book") ?: JSONObject()
                    val bids = parseBookLevels(book.optJSONArray("bids") ?: book.optJSONArray("buys"))
                    val asks = parseBookLevels(book.optJSONArray("asks") ?: book.optJSONArray("sells"))
                    val spark = buildList {
                        val sp = obj.opt("sparkline")
                        when (sp) {
                            is JSONArray -> {
                                for (i in 0 until sp.length()) {
                                    val v = sp.optDouble(i, Double.NaN)
                                    if (!v.isNaN()) add(v.toFloat())
                                }
                            }
                            is JSONObject -> {
                                val pts = sp.optJSONArray("points") ?: sp.optJSONArray("values") ?: JSONArray()
                                for (i in 0 until pts.length()) {
                                    val v = pts.optDouble(i, Double.NaN)
                                    if (!v.isNaN()) add(v.toFloat())
                                }
                            }
                        }
                    }
                    val detail = MarketProductDetailSnapshot(
                        productId = productId,
                        name = p.optString("name").ifBlank { p.optString("title") }.ifBlank { "Producto #$productId" },
                        price = p.optDouble("price", p.optDouble("last_price", 0.0)),
                        category = p.optString("category").ifBlank { "—" },
                        signalLabel = sig.optString("direction").ifBlank { sig.optString("label") }.ifBlank { "neutral" },
                        deltaPct = p.optDouble("delta_pct", sig.optDouble("delta_pct", 0.0)),
                        sparkline = spark,
                        bids = bids,
                        asks = asks,
                        rawSummary = sig.optString("summary").ifBlank { p.optString("status") }
                    )
                    updateFusion { it.copy(selectedProductDetail = detail, isLoadingMarket = false) }
                    onAudit(uiState.value.settings.operatorAlias, "GET /market/terminal/product/$productId OK", "MKT-05")
                }
                is ApiCallResult.Failure -> {
                    // Fallback to direct orderbook endpoint if detail route fails
                    when (val ob = repository.fetchOrderBookRaw(baseUrl, tls, productId)) {
                        is ApiCallResult.Success -> {
                            val book = ob.data.optJSONObject("book") ?: ob.data
                            val detail = MarketProductDetailSnapshot(
                                productId = productId,
                                name = "Producto #$productId",
                                price = 0.0,
                                category = "Orderbook",
                                signalLabel = "—",
                                deltaPct = 0.0,
                                sparkline = emptyList(),
                                bids = parseBookLevels(book.optJSONArray("bids") ?: book.optJSONArray("buys")),
                                asks = parseBookLevels(book.optJSONArray("asks") ?: book.optJSONArray("sells")),
                                rawSummary = "Libro cargado desde /market/orderbook/$productId"
                            )
                            updateFusion { it.copy(selectedProductDetail = detail, isLoadingMarket = false, marketError = null) }
                        }
                        is ApiCallResult.Failure -> updateFusion { it.copy(isLoadingMarket = false, marketError = res.message) }
                    }
                }
            }
        }
    }

    fun clearSelectedProductDetail() {
        updateFusion { it.copy(selectedProductDetail = null) }
    }

    fun fetchFxData(currency: String = "USD") {
        val (baseUrl, tls) = baseUrlAndTls() ?: run {
            updateFusion { it.copy(marketError = "Configura la URL base primero.") }
            return
        }
        updateFusion { it.copy(isLoadingMarket = true, marketError = null) }
        scope.launch {
            var err: String? = null
            when (val res = repository.fetchFxMarketRaw(baseUrl, tls, null)) {
                is ApiCallResult.Success -> {
                    val rows = res.data.optJSONArray("rates")
                        ?: res.data.optJSONArray("rows")
                        ?: res.data.optJSONArray("currencies")
                    val parsed = mutableListOf<FxRateSnapshot>()
                    if (rows != null) {
                        for (i in 0 until rows.length()) {
                            val o = rows.optJSONObject(i) ?: continue
                            val cur = o.optString("currency").ifBlank { o.optString("code") }.ifBlank { "—" }
                            parsed.add(
                                FxRateSnapshot(
                                    currency = cur,
                                    label = o.optString("label").ifBlank { o.optString("name") }.ifBlank { cur },
                                    rate = o.optString("rate").ifBlank { o.optString("value") }.ifBlank { "—" },
                                    source = o.optString("source").ifBlank { "FX" },
                                    updatedAt = o.optString("updated_at").ifBlank { o.optString("date") }.ifBlank { "—" }
                                )
                            )
                        }
                    } else {
                        val ratesObj = res.data.optJSONObject("rates") ?: res.data.optJSONObject("data") ?: res.data
                        val keys = ratesObj.keys()
                        while (keys.hasNext()) {
                            val k = keys.next()
                            val v = ratesObj.opt(k)
                            if (v is JSONObject) {
                                parsed.add(
                                    FxRateSnapshot(
                                        currency = k,
                                        label = v.optString("label").ifBlank { k },
                                        rate = v.optString("rate").ifBlank { v.optString("value") }.ifBlank { "—" },
                                        source = v.optString("source").ifBlank { "FX" },
                                        updatedAt = v.optString("updated_at").ifBlank { "—" }
                                    )
                                )
                            } else if (v is Number || v is String) {
                                if (k !in setOf("ok", "message", "status", "source")) {
                                    parsed.add(FxRateSnapshot(k, k, v.toString(), "FX", "—"))
                                }
                            }
                        }
                    }
                    updateFusion { it.copy(fxRates = parsed) }
                    onAudit(uiState.value.settings.operatorAlias, "GET /bankay/v1/fx/market OK (${parsed.size})", "MKT-05")
                }
                is ApiCallResult.Failure -> err = res.message
            }

            when (val hist = repository.fetchFxHistoryRaw(baseUrl, tls, currency)) {
                is ApiCallResult.Success -> {
                    val arr = hist.data.optJSONArray("history") ?: hist.data.optJSONArray("rows") ?: JSONArray()
                    val pts = buildList {
                        for (i in 0 until arr.length()) {
                            val o = arr.optJSONObject(i) ?: continue
                            val v = o.optDouble("rate", o.optDouble("value", Double.NaN))
                            if (!v.isNaN()) {
                                add(o.optString("date").ifBlank { o.optString("at") }.ifBlank { "#$i" } to v.toFloat())
                            }
                        }
                    }
                    updateFusion { it.copy(fxHistoryPoints = pts) }
                }
                is ApiCallResult.Failure -> if (err == null) err = hist.message
            }

            if (uiState.value.hasSessionCredentials) {
                when (val valRes = repository.fetchFxValuationRaw(baseUrl, tls, nonceProvider(), authProvider())) {
                    is ApiCallResult.Success -> {
                        val pairs = flattenTopLevelPairs(valRes.data.optJSONObject("valuation") ?: valRes.data, 12)
                        updateFusion { it.copy(fxValuationPairs = pairs) }
                    }
                    is ApiCallResult.Failure -> {
                        // Optional auth-gated enrichment
                    }
                }
            }

            updateFusion { it.copy(isLoadingMarket = false, marketError = err) }
        }
    }

    fun fetchExchangeData(direction: String = "all") {
        val (baseUrl, tls) = baseUrlAndTls() ?: run {
            updateFusion { it.copy(marketError = "Configura la URL base primero.") }
            return
        }
        updateFusion { it.copy(isLoadingMarket = true, marketError = null) }
        scope.launch {
            var err: String? = null
            when (val sig = repository.fetchMarketSignalsRaw(baseUrl, tls, direction, 20)) {
                is ApiCallResult.Success -> {
                    val rows = sig.data.optJSONArray("rows") ?: JSONArray()
                    val parsed = buildList {
                        for (i in 0 until rows.length()) {
                            val o = rows.optJSONObject(i) ?: continue
                            add(
                                MarketSignalSnapshot(
                                    productId = o.optInt("product_id", o.optInt("id", 0)),
                                    name = o.optString("name").ifBlank { o.optString("product_name") }.ifBlank { "Item #${o.optInt("product_id")}" },
                                    direction = o.optString("direction").ifBlank { o.optString("signal") }.ifBlank { direction },
                                    score = o.optString("score").ifBlank { o.optString("strength") }.ifBlank { "—" },
                                    price = o.optDouble("price", o.optDouble("last_price", 0.0)),
                                    deltaPct = o.optDouble("delta_pct", 0.0)
                                )
                            )
                        }
                    }
                    updateFusion { it.copy(marketSignals = parsed) }
                }
                is ApiCallResult.Failure -> err = sig.message
            }

            when (val tr = repository.fetchMarketTradesRaw(baseUrl, tls, 0)) {
                is ApiCallResult.Success -> {
                    val rows = tr.data.optJSONArray("rows") ?: tr.data.optJSONArray("trades") ?: JSONArray()
                    val parsed = buildList {
                        for (i in 0 until rows.length()) {
                            val o = rows.optJSONObject(i) ?: continue
                            add(
                                MarketTradeSnapshot(
                                    id = o.optInt("id", i + 1),
                                    productId = o.optInt("product_id", 0),
                                    productName = o.optString("product_name").ifBlank { o.optString("name") }.ifBlank { "Producto #${o.optInt("product_id")}" },
                                    price = o.optDouble("price", o.optDouble("unit_price", 0.0)),
                                    quantity = o.optDouble("quantity", 0.0),
                                    status = o.optString("status").ifBlank { "—"},
                                    executedAt = o.optString("created_at").ifBlank { o.optString("executed_at") }.ifBlank { "—" }
                                )
                            )
                        }
                    }
                    updateFusion { it.copy(marketTrades = parsed) }
                }
                is ApiCallResult.Failure -> if (err == null) err = tr.message
            }

            if (uiState.value.hasSessionCredentials) {
                when (val ord = repository.fetchMarketOrdersRaw(baseUrl, tls, nonceProvider(), authProvider())) {
                    is ApiCallResult.Success -> {
                        val rows = ord.data.optJSONArray("rows") ?: ord.data.optJSONArray("orders") ?: JSONArray()
                        val parsed = buildList {
                            for (i in 0 until rows.length()) {
                                val o = rows.optJSONObject(i) ?: continue
                                add(
                                    MarketOrderSnapshot(
                                        id = o.optInt("id", 0),
                                        productId = o.optInt("product_id", 0),
                                        productName = o.optString("product_name").ifBlank { o.optString("name") }.ifBlank { "Producto #${o.optInt("product_id")}" },
                                        side = o.optString("side").ifBlank { "buy" },
                                        price = o.optDouble("price", 0.0),
                                        quantity = o.optDouble("quantity", 0.0),
                                        status = o.optString("status").ifBlank { "open" },
                                        expiresAt = o.optString("expires_at").ifBlank { "—" }
                                    )
                                )
                            }
                        }
                        updateFusion { it.copy(marketOrders = parsed) }
                    }
                    is ApiCallResult.Failure -> if (err == null) err = ord.message
                }

                when (val qt = repository.fetchMarketQuotesRaw(baseUrl, tls, nonceProvider(), authProvider())) {
                    is ApiCallResult.Success -> {
                        val rows = qt.data.optJSONArray("rows") ?: qt.data.optJSONArray("quotes") ?: JSONArray()
                        val parsed = buildList {
                            for (i in 0 until rows.length()) {
                                val o = rows.optJSONObject(i) ?: continue
                                add(
                                    MarketQuoteSnapshot(
                                        id = o.optInt("id", 0),
                                        title = o.optString("product_name").ifBlank { o.optString("title") }.ifBlank { "Cotización #${o.optInt("id")}" },
                                        price = o.optDouble("price", o.optDouble("target_price", 0.0)),
                                        status = o.optString("status").ifBlank { "pending" },
                                        quantity = o.optDouble("quantity", 0.0)
                                    )
                                )
                            }
                        }
                        updateFusion { it.copy(marketQuotes = parsed) }
                    }
                    is ApiCallResult.Failure -> if (err == null) err = qt.message
                }
            }

            updateFusion { it.copy(isLoadingMarket = false, marketError = err) }
            onAudit(uiState.value.settings.operatorAlias, "Exchange sincronizado (dir=$direction)", "MKT-05")
        }
    }

    fun placeMarketOrder(productId: Int, side: String, price: Double, quantity: Double) {
        val (baseUrl, tls) = baseUrlAndTls() ?: return
        if (!uiState.value.hasSessionCredentials) {
            updateFusion { it.copy(marketError = "Inicia sesión para colocar órdenes en el Exchange.") }
            return
        }
        updateFusion { it.copy(isLoadingMarket = true, marketError = null, marketFeedback = null) }
        scope.launch {
            when (val res = repository.placeMarketOrderRaw(baseUrl, tls, nonceProvider(), authProvider(), productId, side, price, quantity)) {
                is ApiCallResult.Success -> {
                    val msg = res.data.optString("message").ifBlank { "Orden $side enviada (#${res.data.optString("order_id", "ok")})." }
                    updateFusion { it.copy(isLoadingMarket = false, marketFeedback = msg) }
                    onAudit(uiState.value.settings.operatorAlias, "POST /market/orders ($side prod=$productId)", "MKT-05")
                    fetchExchangeData()
                }
                is ApiCallResult.Failure -> updateFusion { it.copy(isLoadingMarket = false, marketError = res.message) }
            }
        }
    }

    fun cancelMarketOrder(orderId: Int) {
        val (baseUrl, tls) = baseUrlAndTls() ?: return
        if (!uiState.value.hasSessionCredentials) return
        updateFusion { it.copy(isLoadingMarket = true, marketError = null, marketFeedback = null) }
        scope.launch {
            when (val res = repository.cancelMarketOrderRaw(baseUrl, tls, nonceProvider(), authProvider(), orderId)) {
                is ApiCallResult.Success -> {
                    updateFusion { it.copy(isLoadingMarket = false, marketFeedback = "Orden #$orderId cancelada.") }
                    onAudit(uiState.value.settings.operatorAlias, "POST /market/orders/$orderId/cancel OK", "MKT-05")
                    fetchExchangeData()
                }
                is ApiCallResult.Failure -> updateFusion { it.copy(isLoadingMarket = false, marketError = res.message) }
            }
        }
    }

    fun extendMarketOrder(orderId: Int) {
        val (baseUrl, tls) = baseUrlAndTls() ?: return
        if (!uiState.value.hasSessionCredentials) return
        updateFusion { it.copy(isLoadingMarket = true, marketError = null, marketFeedback = null) }
        scope.launch {
            when (val res = repository.extendMarketOrderRaw(baseUrl, tls, nonceProvider(), authProvider(), orderId)) {
                is ApiCallResult.Success -> {
                    updateFusion { it.copy(isLoadingMarket = false, marketFeedback = "Ventana extendida para orden #$orderId.") }
                    onAudit(uiState.value.settings.operatorAlias, "POST /market/orders/$orderId/extend OK", "MKT-05")
                    fetchExchangeData()
                }
                is ApiCallResult.Failure -> updateFusion { it.copy(isLoadingMarket = false, marketError = res.message) }
            }
        }
    }

    fun prepareMarketQuote(quoteId: Int) {
        val (baseUrl, tls) = baseUrlAndTls() ?: return
        if (!uiState.value.hasSessionCredentials) return
        updateFusion { it.copy(isLoadingMarket = true, marketError = null, marketFeedback = null) }
        scope.launch {
            when (val res = repository.prepareMarketQuoteRaw(baseUrl, tls, nonceProvider(), authProvider(), quoteId)) {
                is ApiCallResult.Success -> {
                    val msg = res.data.optString("message").ifBlank { "Cotización #$quoteId preparada." }
                    updateFusion { it.copy(isLoadingMarket = false, marketFeedback = msg) }
                    onAudit(uiState.value.settings.operatorAlias, "POST /market/quotes/$quoteId/prepare OK", "MKT-05")
                    fetchExchangeData()
                }
                is ApiCallResult.Failure -> updateFusion { it.copy(isLoadingMarket = false, marketError = res.message) }
            }
        }
    }

    fun confirmMarketTrade(tradeId: Int) {
        val (baseUrl, tls) = baseUrlAndTls() ?: return
        if (!uiState.value.hasSessionCredentials) return
        updateFusion { it.copy(isLoadingMarket = true, marketError = null, marketFeedback = null) }
        scope.launch {
            when (val res = repository.confirmMarketTradeRaw(baseUrl, tls, nonceProvider(), authProvider(), tradeId)) {
                is ApiCallResult.Success -> {
                    updateFusion { it.copy(isLoadingMarket = false, marketFeedback = "Trade #$tradeId confirmado.") }
                    onAudit(uiState.value.settings.operatorAlias, "POST /market/trades/$tradeId/confirm OK", "MKT-05")
                    fetchExchangeData()
                }
                is ApiCallResult.Failure -> updateFusion { it.copy(isLoadingMarket = false, marketError = res.message) }
            }
        }
    }

    fun acceptMiMatch(matchId: Int) {
        val (baseUrl, tls) = baseUrlAndTls() ?: return
        if (!uiState.value.hasSessionCredentials) return
        updateFusion { it.copy(isLoadingMarket = true, marketError = null, marketFeedback = null) }
        scope.launch {
            when (val res = repository.acceptMiMatchRaw(baseUrl, tls, nonceProvider(), authProvider(), matchId)) {
                is ApiCallResult.Success -> {
                    updateFusion { it.copy(isLoadingMarket = false, marketFeedback = "Match #$matchId aceptado.") }
                    onAudit(uiState.value.settings.operatorAlias, "POST /mi/matches/$matchId/accept OK", "MKT-05")
                    fetchMiMatches()
                }
                is ApiCallResult.Failure -> updateFusion { it.copy(isLoadingMarket = false, marketError = res.message) }
            }
        }
    }

    fun completeMiMatch(matchId: Int) {
        val (baseUrl, tls) = baseUrlAndTls() ?: return
        if (!uiState.value.hasSessionCredentials) return
        updateFusion { it.copy(isLoadingMarket = true, marketError = null, marketFeedback = null) }
        scope.launch {
            when (val res = repository.completeMiMatchRaw(baseUrl, tls, nonceProvider(), authProvider(), matchId)) {
                is ApiCallResult.Success -> {
                    updateFusion { it.copy(isLoadingMarket = false, marketFeedback = "Match #$matchId completado.") }
                    onAudit(uiState.value.settings.operatorAlias, "POST /mi/matches/$matchId/complete OK", "MKT-05")
                    fetchMiMatches()
                }
                is ApiCallResult.Failure -> updateFusion { it.copy(isLoadingMarket = false, marketError = res.message) }
            }
        }
    }

    fun fetchMiPortfolio(userId: Int) {
        val (baseUrl, tls) = baseUrlAndTls() ?: return
        if (!uiState.value.hasSessionCredentials) {
            updateFusion { it.copy(marketError = "Inicia sesión para ver tu Business Portfolio.") }
            return
        }
        updateFusion { it.copy(isLoadingMarket = true, marketError = null) }
        scope.launch {
            when (val res = repository.fetchMiPortfolioRaw(baseUrl, tls, nonceProvider(), authProvider(), userId)) {
                is ApiCallResult.Success -> {
                    val obj = res.data.optJSONObject("portfolio") ?: res.data
                    val pairs = flattenTopLevelPairs(obj, 16)
                    updateFusion { it.copy(miPortfolioPairs = pairs, isLoadingMarket = false) }
                    onAudit(uiState.value.settings.operatorAlias, "GET /mi/portfolio/$userId OK", "MKT-05")
                }
                is ApiCallResult.Failure -> updateFusion { it.copy(isLoadingMarket = false, marketError = res.message) }
            }
        }
    }

    fun fetchMarketLiveStatus() {
        val (baseUrl, tls) = baseUrlAndTls() ?: return
        updateFusion { it.copy(isLoadingMarket = true, marketError = null) }
        scope.launch {
            var details = listOf<Pair<String, String>>()
            var label = "—"
            var err: String? = null
            when (val us = repository.fetchMarketUnifiedStatusRaw(baseUrl, tls)) {
                is ApiCallResult.Success -> {
                    label = us.data.optString("status").ifBlank { if (us.data.optBoolean("ok", true)) "online" else "revisar" }
                    details = flattenTopLevelPairs(us.data, 12)
                }
                is ApiCallResult.Failure -> err = us.message
            }
            when (val lf = repository.fetchMarketLiveFeedRaw(baseUrl, tls)) {
                is ApiCallResult.Success -> {
                    details = (details + flattenTopLevelPairs(lf.data, 8)).distinctBy { it.first }
                }
                is ApiCallResult.Failure -> if (err == null) err = lf.message
            }
            updateFusion {
                it.copy(
                    marketLiveStatus = MarketLiveStatusSnapshot(label, details),
                    isLoadingMarket = false,
                    marketError = if (details.isEmpty()) err else null
                )
            }
        }
    }

    fun clearMarketFeedback() {
        updateFusion { it.copy(marketFeedback = null, marketError = null) }
    }

    // --- Dynamic JARVIS5 Service Tree ---
    fun fetchServiceTree() {
        val (baseUrl, tls) = baseUrlAndTls() ?: run {
            updateFusion { it.copy(serviceTreeError = "Configura la URL base de BANKAY primero.") }
            return
        }
        if (!uiState.value.hasSessionCredentials) {
            updateFusion { it.copy(serviceTreeError = "Inicia sesión en RAM para consultar /bankay/v1/jarvis-fe/tree.") }
            return
        }
        updateFusion { it.copy(isLoadingServiceTree = true, serviceTreeError = null) }
        scope.launch {
            when (val res = repository.fetchServiceTreeRaw(baseUrl, tls, nonceProvider(), authProvider())) {
                is ApiCallResult.Success -> {
                    val obj = res.data
                    val gov = obj.optJSONObject("governor") ?: obj.optJSONObject("settings") ?: JSONObject()
                    val safeMode = gov.optBoolean("safe_mode", true)
                    val execEnabled = gov.optBoolean("execution_enabled", false)
                    val pluginsArr = obj.optJSONArray("plugins") ?: JSONArray()
                    val plugins = buildList {
                        for (i in 0 until pluginsArr.length()) {
                            val p = pluginsArr.optJSONObject(i) ?: continue
                            add(
                                ServicePluginSnapshot(
                                    id = p.optString("id").ifBlank { p.optString("slug") }.ifBlank { "plugin-$i" },
                                    name = p.optString("name").ifBlank { p.optString("title") }.ifBlank { p.optString("id") },
                                    status = p.optString("status").ifBlank { if (p.optBoolean("active", false)) "ready" else "missing" },
                                    version = p.optString("version").ifBlank { "—" }
                                )
                            )
                        }
                    }
                    val caps = mutableListOf<ServiceCapabilitySnapshot>()
                    val capArr = obj.optJSONArray("capabilities")
                    if (capArr != null) {
                        for (i in 0 until capArr.length()) {
                            val c = capArr.optJSONObject(i) ?: continue
                            caps.add(parseServiceCapability(c))
                        }
                    }
                    // Also handle nested domains -> services -> capabilities schema
                    val domainsArr = obj.optJSONArray("domains")
                    if (domainsArr != null) {
                        for (i in 0 until domainsArr.length()) {
                            val d = domainsArr.optJSONObject(i) ?: continue
                            val dName = d.optString("label").ifBlank { d.optString("id") }.ifBlank { "general" }
                            val svcs = d.optJSONArray("services") ?: JSONArray()
                            for (j in 0 until svcs.length()) {
                                val s = svcs.optJSONObject(j) ?: continue
                                val sName = s.optString("label").ifBlank { s.optString("id") }.ifBlank { dName }
                                val sc = s.optJSONArray("capabilities") ?: JSONArray()
                                for (k in 0 until sc.length()) {
                                    val c = sc.optJSONObject(k) ?: continue
                                    caps.add(parseServiceCapability(c, defaultDomain = dName, defaultService = sName))
                                }
                            }
                        }
                    }
                    val snapshot = ServiceTreeSnapshot(
                        source = obj.optString("source").ifBlank { "jarvis5" },
                        safeMode = safeMode,
                        executionEnabled = execEnabled,
                        plugins = plugins,
                        capabilities = caps.distinctBy { it.id },
                        asOf = obj.optString("generated_at").ifBlank { obj.optString("as_of") }.ifBlank { "—" }
                    )
                    updateFusion {
                        it.copy(
                            serviceTree = snapshot,
                            isLoadingServiceTree = false,
                            serviceTreeError = null
                        )
                    }
                    onAudit(
                        uiState.value.settings.operatorAlias,
                        "GET /jarvis-fe/tree OK (${plugins.size} plugins, ${snapshot.capabilities.size} caps)",
                        "SVC-09"
                    )
                }
                is ApiCallResult.Failure -> {
                    updateFusion { it.copy(isLoadingServiceTree = false, serviceTreeError = res.message) }
                }
            }
        }
    }

    fun runServiceCapability(capability: String, input: Map<String, String> = emptyMap(), confirmed: Boolean = true) {
        val (baseUrl, tls) = baseUrlAndTls() ?: return
        if (!uiState.value.hasSessionCredentials) {
            updateFusion { it.copy(serviceTreeError = "Inicia sesión para ejecutar capacidades.") }
            return
        }
        updateFusion { it.copy(isRunningCapability = true, serviceTreeError = null, serviceRunResult = null) }
        scope.launch {
            when (val res = repository.runServiceCapabilityRaw(baseUrl, tls, nonceProvider(), authProvider(), capability, input, confirmed)) {
                is ApiCallResult.Success -> {
                    val obj = res.data
                    val msg = obj.optString("message")
                        .ifBlank { obj.optString("summary") }
                        .ifBlank { obj.optString("reply") }
                        .ifBlank { obj.toString().take(480) }
                    updateFusion { it.copy(isRunningCapability = false, serviceRunResult = msg) }
                    onAudit(uiState.value.settings.operatorAlias, "POST /jarvis-fe/run ($capability)", "SVC-09")
                }
                is ApiCallResult.Failure -> {
                    updateFusion { it.copy(isRunningCapability = false, serviceTreeError = res.message) }
                }
            }
        }
    }

    fun clearServiceRunResult() {
        updateFusion { it.copy(serviceRunResult = null, serviceTreeError = null) }
    }

    private fun parseServiceCapability(
        c: JSONObject,
        defaultDomain: String = "general",
        defaultService: String = "general"
    ): ServiceCapabilitySnapshot {
        val id = c.optString("id").ifBlank { c.optString("capability") }
        val status = c.optString("status").ifBlank { "declared" }
        return ServiceCapabilitySnapshot(
            id = id,
            domain = c.optString("domain").ifBlank { defaultDomain },
            service = c.optString("service").ifBlank { defaultService },
            label = c.optString("label").ifBlank { c.optString("title") }.ifBlank { id },
            status = status,
            risk = c.optString("risk").ifBlank { "read" },
            authorized = c.optBoolean("authorized", true),
            executable = c.optBoolean("executable", status == "ready")
        )
    }

    private fun parseBookLevels(arr: JSONArray?): List<OrderBookLevelSnapshot> {
        if (arr == null) return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                add(
                    OrderBookLevelSnapshot(
                        price = o.optDouble("price", o.optDouble("unit_price", 0.0)),
                        quantity = o.optDouble("quantity", o.optDouble("qty", 0.0)),
                        ordersCount = o.optInt("orders", o.optInt("count", 1))
                    )
                )
            }
        }
    }

    // --- ERP Command Center ---
    fun fetchErpStatusAndDashboard() {
        val (baseUrl, tls) = baseUrlAndTls() ?: run {
            updateFusion { it.copy(erpError = "Configura la URL base de BANKAY primero.") }
            return
        }
        if (!uiState.value.hasSessionCredentials) {
            updateFusion { it.copy(erpError = "Requiere credenciales de sesión con capacidades ERP.") }
            return
        }
        updateFusion { it.copy(isLoadingErp = true, erpError = null) }
        scope.launch {
            var err: String? = null
            when (val h = repository.fetchErpHealthRaw(baseUrl, tls, nonceProvider(), authProvider())) {
                is ApiCallResult.Success -> {
                    val obj = h.data
                    val ok = obj.optBoolean("ok", true) && !obj.has("error")
                    val details = flattenTopLevelPairs(obj, limit = 8)
                    val summary = obj.optString("status")
                        .ifBlank { obj.optString("message") }
                        .ifBlank { if (ok) "Gateway ERP operativo" else "Revisar diagnóstico ERP" }
                    updateFusion { it.copy(erpHealth = ErpHealthSnapshot(ok, summary, details)) }
                    onAudit(uiState.value.settings.operatorAlias, "GET /bankay-erp/v1/health OK", "ERP-06")
                }
                is ApiCallResult.Failure -> err = h.message
            }

            when (val d = repository.fetchErpDashboardRaw(baseUrl, tls, nonceProvider(), authProvider())) {
                is ApiCallResult.Success -> {
                    val obj = d.data
                    val stateLabel = obj.optString("state").ifBlank { "ready" }
                    val message = obj.optString("message").ifBlank { "Indicadores cargados desde backend." }
                    val asOf = obj.optString("as_of").ifBlank { "—" }
                    val metrics = flattenNumericOrText(obj.optJSONObject("kpis") ?: obj.optJSONObject("metrics") ?: obj, limit = 8)
                    updateFusion {
                        it.copy(erpDashboard = ErpDashboardSnapshot(stateLabel, message, asOf, metrics))
                    }
                    onAudit(uiState.value.settings.operatorAlias, "GET /bankay-erp/v1/workbench/dashboard OK", "ERP-06")
                }
                is ApiCallResult.Failure -> if (err == null) err = d.message
            }

            updateFusion { it.copy(isLoadingErp = false, erpError = err) }
        }
    }

    // --- PRO Command / Roles / Audit ---
    fun fetchProRolesAndAudit() {
        val (baseUrl, tls) = baseUrlAndTls() ?: run {
            updateFusion { it.copy(proError = "Configura la URL base primero.") }
            return
        }
        if (!uiState.value.hasSessionCredentials) {
            updateFusion { it.copy(proError = "Carga credenciales de sesión en RAM para consultar roles y auditoría.") }
            return
        }
        updateFusion { it.copy(isLoadingPro = true, proError = null) }
        scope.launch {
            var err: String? = null
            when (val caps = repository.fetchRoleCapabilities(baseUrl, tls, nonceProvider(), authProvider())) {
                is ApiCallResult.Success -> {
                    val d = caps.data
                    val sorted = d.capabilities.entries.sortedBy { it.key }.map { it.key to it.value }
                    updateFusion { it.copy(roleCapabilities = RoleCapabilitiesSnapshot(d.userId, sorted)) }
                    onAudit(uiState.value.settings.operatorAlias, "GET /bankay/v1/roles/capabilities OK (${sorted.size} caps)", "ADM-04")
                }
                is ApiCallResult.Failure -> err = caps.message
            }

            when (val aud = repository.fetchRoleAuditArray(baseUrl, tls, nonceProvider(), authProvider())) {
                is ApiCallResult.Success -> {
                    val arr = aud.data
                    val items = buildList {
                        for (i in arr.length() - 1 downTo 0) {
                            if (size >= 25) break
                            val obj = arr.optJSONObject(i)
                            if (obj != null) {
                                add(
                                    RemoteAuditItem(
                                        timestamp = obj.optString("at").ifBlank { obj.optString("timestamp") }.ifBlank { "—" },
                                        event = obj.optString("event").ifBlank { obj.optString("action") }.ifBlank { "evento" },
                                        detail = obj.optString("capability")
                                            .ifBlank { obj.optString("detail") }
                                            .ifBlank { obj.optString("user_id") }
                                    )
                                )
                            } else {
                                add(RemoteAuditItem("—", "registro", arr.optString(i)))
                            }
                        }
                    }
                    updateFusion { it.copy(remoteAudit = items) }
                }
                is ApiCallResult.Failure -> if (err == null) err = aud.message
            }

            updateFusion { it.copy(isLoadingPro = false, proError = err) }
        }
    }

    // --- Core OS Multiboot Gates ---
    fun fetchOsGates() {
        val (baseUrl, tls) = baseUrlAndTls() ?: run {
            updateFusion { it.copy(gatesError = "Configura la URL base primero.") }
            return
        }
        if (!uiState.value.hasSessionCredentials) {
            updateFusion { it.copy(gatesError = "Requiere sesión autenticada (read) para /bankay-os/v1/gates.") }
            return
        }
        updateFusion { it.copy(isLoadingGates = true, gatesError = null) }
        scope.launch {
            when (val res = repository.fetchOsGatesRaw(baseUrl, tls, nonceProvider(), authProvider())) {
                is ApiCallResult.Success -> {
                    val gatesArr = res.data.optJSONArray("gates") ?: JSONArray()
                    val parsed = buildList {
                        for (i in 0 until gatesArr.length()) {
                            val obj = gatesArr.optJSONObject(i) ?: continue
                            add(
                                OsGateSnapshot(
                                    id = obj.optString("id").ifBlank { "gate-$i" },
                                    title = obj.optString("title").ifBlank { obj.optString("name") }.ifBlank { obj.optString("id") },
                                    version = obj.optString("version").ifBlank { "—" },
                                    ready = obj.optBoolean("ready", obj.optBoolean("available", true))
                                )
                            )
                        }
                    }
                    updateFusion {
                        it.copy(osGates = parsed, osGatesLoaded = true, isLoadingGates = false, gatesError = null)
                    }
                    onAudit(uiState.value.settings.operatorAlias, "GET /bankay-os/v1/gates OK (${parsed.size})", "KRN-07")
                }
                is ApiCallResult.Failure -> {
                    updateFusion { it.copy(isLoadingGates = false, gatesError = res.message) }
                }
            }
        }
    }

    // --- MARK85: Master Control + Autonomous Agent ---
    fun fetchMark85Status() {
        val (baseUrl, tls) = baseUrlAndTls() ?: run {
            updateFusion { it.copy(mark85Error = "Configura la URL base de BANKAY primero.") }
            return
        }
        if (!uiState.value.hasSessionCredentials) {
            updateFusion { it.copy(mark85Error = "Requiere credenciales de sesión en RAM.") }
            return
        }
        updateFusion { it.copy(isLoadingMark85 = true, mark85Error = null) }
        scope.launch {
            var err: String? = null
            when (val mc = repository.fetchMasterControlStatus(baseUrl, tls, nonceProvider(), authProvider())) {
                is ApiCallResult.Success -> {
                    val d = mc.data
                    updateFusion {
                        it.copy(
                            masterControl = MasterControlSnapshot(
                                version = d.masterControl.ifBlank { "—" },
                                connectorConfigured = d.connectorConfigured,
                                activePlugins = d.activeRelatedPlugins,
                                authority = d.businessLogicAuthority
                            )
                        )
                    }
                    onAudit(uiState.value.settings.operatorAlias, "GET /bankay-master/v1/status OK", "CMD-03")
                }
                is ApiCallResult.Failure -> err = mc.message
            }

            when (val aa = repository.fetchAutonomousSessionRaw(baseUrl, tls, nonceProvider(), authProvider())) {
                is ApiCallResult.Success -> {
                    val obj = aa.data
                    val activityArr = obj.optJSONArray("activity") ?: JSONArray()
                    val activity = buildList {
                        for (i in 0 until minOf(activityArr.length(), 10)) {
                            val item = activityArr.optJSONObject(i)
                            if (item != null) {
                                add(
                                    item.optString("message")
                                        .ifBlank { item.optString("text") }
                                        .ifBlank { item.optString("event") }
                                        .ifBlank { item.toString().take(90) }
                                )
                            } else {
                                add(activityArr.optString(i))
                            }
                        }
                    }
                    updateFusion {
                        it.copy(
                            autonomousSession = AutonomousSessionSnapshot(
                                sessionId = obj.optString("session_id").ifBlank { "—" },
                                name = obj.optString("name").ifBlank { "main" },
                                status = obj.optString("status").ifBlank { "standby" },
                                turns = obj.optInt("turns", 0),
                                lastRunId = obj.optString("last_run_id").ifBlank { "—" },
                                memoryScope = obj.optString("memory_scope").ifBlank { "—" },
                                recentActivity = activity
                            )
                        )
                    }
                    onAudit(uiState.value.settings.operatorAlias, "GET /bankay-aa/v1/session OK", "CMD-03")
                }
                is ApiCallResult.Failure -> if (err == null) err = aa.message
            }

            updateFusion { it.copy(isLoadingMark85 = false, mark85Error = err) }
        }
    }

    fun sendAutonomousGoal(goalText: String, onCompleted: ((String) -> Unit)? = null) {
        val goal = goalText.trim()
        if (goal.isEmpty()) return
        val (baseUrl, tls) = baseUrlAndTls() ?: run {
            onCompleted?.invoke("Configura la URL base de BANKAY en Ajustes.")
            return
        }
        if (!uiState.value.hasSessionCredentials) {
            val msg = "Requiere sesión autenticada en RAM."
            updateFusion { it.copy(mark85Error = msg) }
            onCompleted?.invoke(msg)
            return
        }
        updateFusion { it.copy(isLoadingMark85 = true, mark85Error = null, autonomousResponseNote = null) }
        scope.launch {
            when (val res = repository.sendAutonomousGoal(baseUrl, tls, nonceProvider(), authProvider(), goal)) {
                is ApiCallResult.Success -> {
                    val outcome = res.data
                    updateFusion {
                        it.copy(
                            isLoadingMark85 = false,
                            autonomousResponseNote = outcome.message,
                            pendingApprovalToken = outcome.approvalToken ?: it.pendingApprovalToken,
                            pendingApprovalSummary = if (outcome.approvalToken != null) outcome.message else it.pendingApprovalSummary
                        )
                    }
                    onAudit(uiState.value.settings.operatorAlias, "POST /bankay-aa/v1/goal enviado (${outcome.status})", "CMD-03")
                    onCompleted?.invoke(outcome.message)
                    fetchMark85Status()
                }
                is ApiCallResult.Failure -> {
                    updateFusion { it.copy(isLoadingMark85 = false, mark85Error = res.message) }
                    onCompleted?.invoke(res.message)
                }
            }
        }
    }

    fun fetchAgentCatalog() {
        val (baseUrl, tls) = baseUrlAndTls() ?: return
        if (!uiState.value.hasSessionCredentials) {
            updateFusion { it.copy(mark85Error = "Inicia sesión para consultar habilidades y herramientas del agente.") }
            return
        }
        updateFusion { it.copy(isLoadingAgentCatalog = true, mark85Error = null) }
        scope.launch {
            var err: String? = null
            when (val sk = repository.fetchAutonomousSkillsRaw(baseUrl, tls, nonceProvider(), authProvider())) {
                is ApiCallResult.Success -> {
                    val skillsNode = sk.data.opt("skills")
                    val parsed = mutableListOf<AgentSkillSnapshot>()
                    when (skillsNode) {
                        is JSONArray -> {
                            for (i in 0 until skillsNode.length()) {
                                val obj = skillsNode.optJSONObject(i) ?: continue
                                parsed.add(
                                    AgentSkillSnapshot(
                                        id = obj.optString("id").ifBlank { obj.optString("skill") },
                                        label = obj.optString("label").ifBlank { obj.optString("title") }.ifBlank { obj.optString("id") },
                                        description = obj.optString("description").ifBlank { obj.optString("summary") },
                                        risk = obj.optString("risk").ifBlank { "read" }
                                    )
                                )
                            }
                        }
                        is JSONObject -> {
                            val keys = skillsNode.keys()
                            while (keys.hasNext()) {
                                val k = keys.next()
                                val obj = skillsNode.optJSONObject(k)
                                parsed.add(
                                    AgentSkillSnapshot(
                                        id = k,
                                        label = obj?.optString("label")?.ifBlank { k } ?: k,
                                        description = obj?.optString("description").orEmpty(),
                                        risk = obj?.optString("risk")?.ifBlank { "read" } ?: "read"
                                    )
                                )
                            }
                        }
                    }
                    updateFusion { it.copy(agentSkills = parsed) }
                    onAudit(uiState.value.settings.operatorAlias, "GET /bankay-aa/v1/skills OK (${parsed.size})", "CMD-03")
                }
                is ApiCallResult.Failure -> err = sk.message
            }

            when (val tl = repository.fetchAutonomousToolsArray(baseUrl, tls, nonceProvider(), authProvider())) {
                is ApiCallResult.Success -> {
                    val arr = tl.data
                    val tools = buildList {
                        for (i in 0 until arr.length()) {
                            val obj = arr.optJSONObject(i) ?: continue
                            add(
                                AgentToolSnapshot(
                                    id = obj.optString("id"),
                                    label = obj.optString("label").ifBlank { obj.optString("id") },
                                    domain = obj.optString("domain").ifBlank { "general" },
                                    risk = obj.optString("risk").ifBlank { "read" }
                                )
                            )
                        }
                    }
                    updateFusion { it.copy(agentTools = tools) }
                    onAudit(uiState.value.settings.operatorAlias, "GET /bankay-aa/v1/tools OK (${tools.size})", "CMD-03")
                }
                is ApiCallResult.Failure -> if (err == null) err = tl.message
            }

            updateFusion { it.copy(isLoadingAgentCatalog = false, mark85Error = err) }
        }
    }

    fun runAgentSkill(skillId: String, onCompleted: ((String) -> Unit)? = null) {
        val (baseUrl, tls) = baseUrlAndTls() ?: return
        if (!uiState.value.hasSessionCredentials) return
        updateFusion { it.copy(isLoadingMark85 = true, mark85Error = null) }
        scope.launch {
            when (val res = repository.runAutonomousSkill(baseUrl, tls, nonceProvider(), authProvider(), skillId)) {
                is ApiCallResult.Success -> {
                    val outcome = res.data
                    updateFusion {
                        it.copy(
                            isLoadingMark85 = false,
                            autonomousResponseNote = outcome.message,
                            pendingApprovalToken = outcome.approvalToken ?: it.pendingApprovalToken,
                            pendingApprovalSummary = if (outcome.approvalToken != null) outcome.message else it.pendingApprovalSummary
                        )
                    }
                    onAudit(uiState.value.settings.operatorAlias, "POST /bankay-aa/v1/skills/run ($skillId)", "CMD-03")
                    onCompleted?.invoke(outcome.message)
                }
                is ApiCallResult.Failure -> {
                    updateFusion { it.copy(isLoadingMark85 = false, mark85Error = res.message) }
                    onCompleted?.invoke(res.message)
                }
            }
        }
    }

    fun approvePendingToken(onCompleted: ((String) -> Unit)? = null) {
        val token = uiState.value.fusion.pendingApprovalToken ?: return
        val (baseUrl, tls) = baseUrlAndTls() ?: return
        if (!uiState.value.hasSessionCredentials) return
        updateFusion { it.copy(isLoadingMark85 = true, mark85Error = null) }
        scope.launch {
            when (val res = repository.approveAutonomousToken(baseUrl, tls, nonceProvider(), authProvider(), token)) {
                is ApiCallResult.Success -> {
                    updateFusion {
                        it.copy(
                            isLoadingMark85 = false,
                            pendingApprovalToken = null,
                            pendingApprovalSummary = null,
                            autonomousResponseNote = res.data
                        )
                    }
                    onAudit(uiState.value.settings.operatorAlias, "POST /bankay-aa/v1/approve ejecutado", "CMD-03")
                    onCompleted?.invoke(res.data)
                    fetchMark85Status()
                }
                is ApiCallResult.Failure -> {
                    updateFusion { it.copy(isLoadingMark85 = false, mark85Error = res.message) }
                    onCompleted?.invoke(res.message)
                }
            }
        }
    }

    fun rejectPendingToken(onCompleted: ((String) -> Unit)? = null) {
        val token = uiState.value.fusion.pendingApprovalToken ?: return
        val (baseUrl, tls) = baseUrlAndTls() ?: return
        if (!uiState.value.hasSessionCredentials) return
        updateFusion { it.copy(isLoadingMark85 = true, mark85Error = null) }
        scope.launch {
            when (val res = repository.rejectAutonomousToken(baseUrl, tls, nonceProvider(), authProvider(), token)) {
                is ApiCallResult.Success -> {
                    updateFusion {
                        it.copy(
                            isLoadingMark85 = false,
                            pendingApprovalToken = null,
                            pendingApprovalSummary = null,
                            autonomousResponseNote = res.data
                        )
                    }
                    onAudit(uiState.value.settings.operatorAlias, "POST /bankay-aa/v1/reject ejecutado", "CMD-03")
                    onCompleted?.invoke(res.data)
                }
                is ApiCallResult.Failure -> {
                    updateFusion { it.copy(isLoadingMark85 = false, mark85Error = res.message) }
                    onCompleted?.invoke(res.message)
                }
            }
        }
    }

    fun stopAutonomousAgent() {
        val (baseUrl, tls) = baseUrlAndTls() ?: return
        if (!uiState.value.hasSessionCredentials) return
        updateFusion { it.copy(isLoadingMark85 = true, mark85Error = null) }
        scope.launch {
            when (val res = repository.stopAutonomousAgent(baseUrl, tls, nonceProvider(), authProvider())) {
                is ApiCallResult.Success -> {
                    updateFusion { it.copy(isLoadingMark85 = false, autonomousResponseNote = "Señal STOP enviada al agente autónomo.") }
                    onAudit(uiState.value.settings.operatorAlias, "POST /bankay-aa/v1/stop ejecutado", "CMD-03")
                    onNotify("STOP enviado", "Se solicitó detener la ejecución del agente autónomo.", NotificationCategory.SECURITY, NotificationSeverity.WARNING)
                    fetchMark85Status()
                }
                is ApiCallResult.Failure -> {
                    updateFusion { it.copy(isLoadingMark85 = false, mark85Error = res.message) }
                }
            }
        }
    }

    // --- Seguridad: 2FA Login & Consumer Pairing Link ---
    fun createPairingLink() {
        val (baseUrl, tls) = baseUrlAndTls() ?: run {
            updateFusion { it.copy(securityError = "Configura la URL base primero.") }
            return
        }
        if (!uiState.value.hasSessionCredentials) {
            updateFusion { it.copy(securityError = "Requiere sesión WP autenticada en RAM para /ai/link/create.") }
            return
        }
        updateFusion { it.copy(isLoadingSecurity = true, securityError = null) }
        scope.launch {
            when (val res = repository.createPairingLink(baseUrl, tls, nonceProvider(), authProvider())) {
                is ApiCallResult.Success -> {
                    val link = res.data.link
                    if (link != null && link.code.isNotBlank()) {
                        updateFusion {
                            it.copy(
                                pairingLink = PairingLinkSnapshot(
                                    code = link.code,
                                    challengeId = link.challengeId,
                                    deliveryChannel = link.deliveryChannel.ifBlank { "Telegram Consumer" },
                                    expiresAt = link.expiresAt,
                                    instructions = res.data.instructions
                                ),
                                isLoadingSecurity = false,
                                securityError = null
                            )
                        }
                        onAudit(uiState.value.settings.operatorAlias, "POST /bankay/v1/ai/link/create OK", "CFG-10")
                    } else {
                        updateFusion { it.copy(isLoadingSecurity = false, securityError = "El servidor no devolvió un código válido.") }
                    }
                }
                is ApiCallResult.Failure -> {
                    updateFusion { it.copy(isLoadingSecurity = false, securityError = res.message) }
                }
            }
        }
    }

    fun startLogin2Fa(login: String, password: String) {
        val (baseUrl, tls) = baseUrlAndTls() ?: run {
            updateFusion { it.copy(securityError = "Configura la URL base primero.") }
            return
        }
        if (login.isBlank() || password.isBlank()) {
            updateFusion { it.copy(securityError = "Ingresa usuario y contraseña para iniciar reto 2FA.") }
            return
        }
        val browserNonce = generateBrowserNonce()
        updateFusion { it.copy(isLoadingSecurity = true, securityError = null) }
        scope.launch {
            when (val res = repository.startLogin2Fa(baseUrl, tls, login.trim(), password, browserNonce)) {
                is ApiCallResult.Success -> {
                    val d = res.data
                    updateFusion {
                        it.copy(
                            login2FaChallenge = Login2FaChallengeSnapshot(
                                status = d.status.ifBlank { if (d.ok) "pending" else "error" },
                                challengeId = d.challengeId,
                                browserNonce = browserNonce,
                                expiresAt = d.expiresAt,
                                message = d.message.ifBlank { "Reto 2FA creado." }
                            ),
                            isLoadingSecurity = false,
                            securityError = null
                        )
                    }
                    onAudit(uiState.value.settings.operatorAlias, "POST /bankay/v1/ai/login-2fa/start (${d.status})", "CFG-10")
                }
                is ApiCallResult.Failure -> {
                    updateFusion { it.copy(isLoadingSecurity = false, securityError = res.message) }
                }
            }
        }
    }

    fun checkLogin2FaStatus() {
        val (baseUrl, tls) = baseUrlAndTls() ?: return
        val challenge = uiState.value.fusion.login2FaChallenge ?: return
        if (challenge.challengeId.isBlank()) return
        updateFusion { it.copy(isLoadingSecurity = true, securityError = null) }
        scope.launch {
            when (val res = repository.checkLogin2FaStatus(baseUrl, tls, challenge.challengeId, challenge.browserNonce)) {
                is ApiCallResult.Success -> {
                    val obj = res.data
                    val status = obj.optString("status").ifBlank { challenge.status }
                    val message = obj.optString("message").ifBlank { "Estado actualizado: $status" }
                    val nonce = obj.optString("wp_rest_nonce")
                        .ifBlank { obj.optString("rest_nonce") }
                        .ifBlank { obj.optString("nonce") }
                        .takeIf { it.isNotBlank() }
                    val token = obj.optString("token")
                        .takeIf { it.isNotBlank() }
                        ?.let { if (it.startsWith("Bearer ", true)) it else "Bearer $it" }
                    val hasCookies = com.example.data.api.BankaySessionCookieJar.hasCookiesFor(baseUrl)
                    val approved = status.equals("approved", true) ||
                        status.equals("authenticated", true) ||
                        status.equals("completed", true) ||
                        (obj.optBoolean("ok", false) && (nonce != null || token != null || hasCookies))

                    updateFusion {
                        it.copy(
                            login2FaChallenge = challenge.copy(status = status, message = message),
                            isLoadingSecurity = false
                        )
                    }
                    onAudit(uiState.value.settings.operatorAlias, "POST /ai/login-2fa/status -> $status", "CFG-10")
                    if (approved) {
                        onSessionEstablished(nonce, token)
                        onNotify("Sesión iniciada", "Permisos sincronizados desde BANKAY WordPress.", NotificationCategory.SECURITY, NotificationSeverity.INFO)
                        fetchProRolesAndAudit()
                    }
                }
                is ApiCallResult.Failure -> {
                    updateFusion { it.copy(isLoadingSecurity = false, securityError = res.message) }
                }
            }
        }
    }

    fun clearFusionState() {
        updateFusion { BankayFusionState() }
    }

    private fun generateBrowserNonce(): String {
        val bytes = ByteArray(28)
        SecureRandom().nextBytes(bytes)
        return Base64.encodeToString(bytes, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
    }

    private fun flattenTopLevelPairs(obj: JSONObject, limit: Int): List<Pair<String, String>> {
        val keys = obj.keys()
        val list = mutableListOf<Pair<String, String>>()
        while (keys.hasNext() && list.size < limit) {
            val k = keys.next()
            val v = obj.opt(k)
            if (v is JSONObject || v is JSONArray) continue
            val text = v?.toString().orEmpty()
            if (text.isNotBlank() && text != "null") {
                list.add(k to text.take(48))
            }
        }
        return list
    }

    private fun flattenNumericOrText(obj: JSONObject, limit: Int): List<Pair<String, String>> =
        flattenTopLevelPairs(obj, limit)
}
