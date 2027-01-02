package com.example.data.api

/**
 * Catálogo EXACTO extraído de:
 *  - src/Enterprise/Ui/ErpWorkbench.php
 *  - includes/class-bankay-telegram-erp-bridge.php ($areas, $modules, quick_operation_schema)
 *  - src/Integration/TelegramOperator.php (module_keyboard, render_standard_report)
 *  - src/Http/CubanFinancialStatementsController.php (EFE 5920–5927)
 */

enum class ErpFieldType { TEXT, NUMBER, DECIMAL, DATE, EMAIL, TEXTAREA, SELECT, JOURNAL_LINES }

data class ErpFieldDef(
    val label: String,
    val name: String,
    val type: ErpFieldType = ErpFieldType.TEXT,
    val options: List<String> = emptyList(),
    val hint: String = "",
    val defaultValue: String = ""
)

data class ErpActionDef(
    val label: String,
    val action: String,
    val targetModule: String? = null,
    val fields: List<ErpFieldDef> = emptyList(),
    val fixedParams: Map<String, Any> = emptyMap(),
    val isReadOnly: Boolean = false
)

data class ErpModuleDef(
    val key: String,
    val label: String,
    val shortTitle: String,
    val description: String,
    val tabs: List<String>,
    val columns: List<String>,
    val statuses: List<String>,
    val readCap: String,
    val writeCap: String,
    val actions: List<ErpActionDef>
)

data class ErpAreaDef(
    val key: String,
    val label: String,
    val description: String,
    val moduleKeys: List<String>
)

data class ErpReportDef(
    val key: String,
    val label: String,
    val isCubanAux: Boolean = false
)

data class ErpEfeModelDef(
    val code: String,
    val title: String,
    val subtitle: String
)

object BankayErpWorkbenchCatalog {

    private fun f(
        label: String,
        name: String,
        type: ErpFieldType = ErpFieldType.TEXT,
        options: List<String> = emptyList(),
        hint: String = "",
        defaultValue: String = ""
    ) = ErpFieldDef(label, name, type, options, hint, defaultValue)

    /** 6 áreas contables exactas de Bankay_Telegram_ERP_Bridge::$areas */
    val areas: List<ErpAreaDef> = listOf(
        ErpAreaDef(
            key = "treasury",
            label = "Tesorería y caja",
            description = "Saldos, caja, bancos y movimientos de tesorería.",
            moduleKeys = listOf("cash", "banks", "finance")
        ),
        ErpAreaDef(
            key = "commerce",
            label = "Ventas y facturación",
            description = "Ciclo comercial, ventas, facturación y punto de venta.",
            moduleKeys = listOf("sales", "billing", "pos")
        ),
        ErpAreaDef(
            key = "supply",
            label = "Compras y almacén",
            description = "Abastecimiento, inventario y logística.",
            moduleKeys = listOf("purchases", "inventory", "logistics")
        ),
        ErpAreaDef(
            key = "accounting",
            label = "Contabilidad y control",
            description = "Contabilidad general, costos, presupuesto y activos.",
            moduleKeys = listOf("accounting", "costs", "budgets", "assets")
        ),
        ErpAreaDef(
            key = "receivables",
            label = "Cobros, pagos y nómina",
            description = "Cuentas por cobrar, cuentas por pagar y salarios.",
            moduleKeys = listOf("ar", "ap", "payroll")
        ),
        ErpAreaDef(
            key = "control",
            label = "Reportes y administración",
            description = "Informes, auditoría, sincronización e integraciones.",
            moduleKeys = listOf("reports", "audit", "integrations", "ai", "discovery", "diagnostics")
        )
    )

    /** 3 documentos primarios rápidos de Bankay_Telegram_ERP_Bridge::quick_operation_schema */
    val quickOperations: List<ErpActionDef> = listOf(
        ErpActionDef(
            label = "Recibo de ingreso",
            action = "income",
            targetModule = "finance",
            fields = listOf(
                f("Tipo cuenta", "account_type", ErpFieldType.SELECT, listOf("cash", "bank"), defaultValue = "cash"),
                f("ID cuenta operativa (0 = predeterminada)", "account_id", ErpFieldType.NUMBER, defaultValue = "0"),
                f("Importe", "amount", ErpFieldType.DECIMAL, hint = "1500.50"),
                f("Moneda", "currency_code", ErpFieldType.TEXT, hint = "CUP", defaultValue = "CUP"),
                f("Concepto contable", "description", ErpFieldType.TEXT, hint = "Venta mostrador")
            )
        ),
        ErpActionDef(
            label = "Comprobante de gasto",
            action = "expense",
            targetModule = "finance",
            fields = listOf(
                f("Tipo cuenta", "account_type", ErpFieldType.SELECT, listOf("cash", "bank"), defaultValue = "cash"),
                f("ID cuenta operativa (0 = predeterminada)", "account_id", ErpFieldType.NUMBER, defaultValue = "0"),
                f("Importe", "amount", ErpFieldType.DECIMAL, hint = "450.00"),
                f("Moneda", "currency_code", ErpFieldType.TEXT, hint = "CUP", defaultValue = "CUP"),
                f("Concepto", "description", ErpFieldType.TEXT, hint = "Compra de insumos")
            )
        ),
        ErpActionDef(
            label = "Movimiento caja/banco",
            action = "transfer",
            targetModule = "finance",
            fields = listOf(
                f("Desde", "from_type", ErpFieldType.SELECT, listOf("cash", "bank"), defaultValue = "cash"),
                f("ID origen", "from_id", ErpFieldType.NUMBER, defaultValue = "0"),
                f("Hacia", "to_type", ErpFieldType.SELECT, listOf("cash", "bank"), defaultValue = "bank"),
                f("ID destino", "to_id", ErpFieldType.NUMBER, defaultValue = "0"),
                f("Importe", "amount", ErpFieldType.DECIMAL),
                f("Moneda", "currency_code", ErpFieldType.TEXT, defaultValue = "CUP")
            )
        )
    )

    /** 15 informes estándar y auxiliares cubanos de TelegramOperator::render_standard_report */
    val standardReports: List<ErpReportDef> = listOf(
        ErpReportDef("trial_balance", "Balance de comprobación"),
        ErpReportDef("income_statement", "Estado de rendimiento financiero"),
        ErpReportDef("balance_sheet", "Estado de situación (Balance General)"),
        ErpReportDef("ledger", "Mayor contable (Ledger)"),
        ErpReportDef("cash_flow", "Flujo de caja y banco"),
        ErpReportDef("receivables", "Cuentas por cobrar (CxC)"),
        ErpReportDef("payables", "Cuentas por pagar (CxP)"),
        ErpReportDef("inventory", "Existencias de almacén"),
        ErpReportDef("sales", "Ventas del período"),
        ErpReportDef("balance_comprobacion_periodo", "Balance de comprobación por período", isCubanAux = true),
        ErpReportDef("expenses_5914", "Gastos por partidas 5914-05 (analítico)", isCubanAux = true),
        ErpReportDef("expenses_5915", "Gastos por partidas 5915-05 (analítico)", isCubanAux = true),
        ErpReportDef("expenses_subelements", "Gastos por subelementos (mapeo)", isCubanAux = true),
        ErpReportDef("bank_reconciliation_sc308", "Conciliación bancaria SC-3-08", isCubanAux = true),
        ErpReportDef("accumulated_profits", "Movimiento de utilidades acumuladas", isCubanAux = true)
    )

    /** 6 modelos oficiales EFE cubanos de Bankay_Telegram_ERP_Bridge & CubanFinancialStatementsController */
    val efeModels: List<ErpEfeModelDef> = listOf(
        ErpEfeModelDef("5920", "EFE 5920 · Situación", "Estado de Situación (Balance)"),
        ErpEfeModelDef("5921", "EFE 5921 · Rendimiento", "Estado de Rendimiento Financiero"),
        ErpEfeModelDef("5924", "EFE 5924 · Gastos", "Gastos por Elementos"),
        ErpEfeModelDef("5925", "EFE 5925 · Inversiones", "Estado de Inversiones"),
        ErpEfeModelDef("5926", "EFE 5926 · Valor agregado", "Valor Agregado Bruto"),
        ErpEfeModelDef("5927", "EFE 5927 · Pagos", "Desglose de Pagos")
    )

    /** Definición completa exacta de módulos y acciones guiadas de ErpWorkbench.php */
    val modules: List<ErpModuleDef> = listOf(
        ErpModuleDef(
            key = "accounting",
            label = "Contabilidad General",
            shortTitle = "Contabilidad",
            description = "Diario, mayor, períodos y asientos (modelo Versat / EFE).",
            tabs = listOf("Resumen", "Plan de cuentas", "Diario", "Mayor", "Períodos", "EFE"),
            columns = listOf("id", "entry_number", "entry_date", "status", "source_module"),
            statuses = listOf("Borrador", "Aprobado", "Aplicado", "Rechazado"),
            readCap = "erp.accounting.read",
            writeCap = "erp.accounting.write",
            actions = listOf(
                ErpActionDef(
                    label = "Abrir período contable",
                    action = "open_period",
                    fields = listOf(
                        f("Año", "year", ErpFieldType.NUMBER, hint = "2027"),
                        f("Mes (1-12)", "month", ErpFieldType.NUMBER, hint = "1")
                    )
                ),
                ErpActionDef(
                    label = "Cerrar período contable",
                    action = "close_period",
                    fields = listOf(
                        f("Año", "year", ErpFieldType.NUMBER, hint = "2027"),
                        f("Mes (1-12)", "month", ErpFieldType.NUMBER, hint = "1")
                    )
                ),
                ErpActionDef(
                    label = "Inicializar plan de cuentas (Cuba/Versat)",
                    action = "ensure_accounts",
                    fields = emptyList()
                ),
                ErpActionDef(
                    label = "Crear borrador de asiento",
                    action = "create_draft",
                    fields = listOf(
                        f("Fecha contable", "entry_date", ErpFieldType.DATE, hint = "AAAA-MM-DD"),
                        f("Moneda", "currency_code", ErpFieldType.TEXT, hint = "CUP", defaultValue = "CUP"),
                        f(
                            "Módulo origen", "source_module", ErpFieldType.SELECT,
                            options = listOf("manual", "sales", "purchase", "payroll", "pos", "finance", "inventory"),
                            defaultValue = "manual"
                        ),
                        f(
                            "Líneas del asiento", "lines", ErpFieldType.JOURNAL_LINES,
                            hint = "Código de cuenta nomenclador (101, 110, 900, 822…) + débito o crédito"
                        )
                    )
                ),
                ErpActionDef(
                    label = "Aprobar borrador (otro usuario)",
                    action = "approve_draft",
                    fields = listOf(f("ID de asiento", "entry_id", ErpFieldType.NUMBER))
                ),
                ErpActionDef(
                    label = "Contabilizar asiento aprobado",
                    action = "post_approved",
                    fields = listOf(f("ID de asiento", "entry_id", ErpFieldType.NUMBER))
                ),
                ErpActionDef(
                    label = "Rechazar borrador",
                    action = "reject_draft",
                    fields = listOf(
                        f("ID de asiento", "entry_id", ErpFieldType.NUMBER),
                        f("Motivo", "reason", ErpFieldType.TEXT)
                    )
                ),
                ErpActionDef(
                    label = "Consultar asiento por ID",
                    action = "entry",
                    fields = listOf(f("ID de asiento", "entry_id", ErpFieldType.NUMBER)),
                    isReadOnly = true
                )
            )
        ),
        ErpModuleDef(
            key = "finance",
            label = "Finanzas / Tesorería",
            shortTitle = "Finanzas",
            description = "Caja, banco, cobros, pagos y transferencias.",
            tabs = listOf("Resumen", "Movimientos", "Transferencias"),
            columns = listOf("id", "direction", "amount", "account_type", "created_at"),
            statuses = emptyList(),
            readCap = "erp.finance.read",
            writeCap = "erp.finance.write",
            actions = listOf(
                ErpActionDef(
                    label = "Ingreso de caja/banco",
                    action = "income",
                    fields = listOf(
                        f("Tipo cuenta", "account_type", ErpFieldType.SELECT, listOf("cash", "bank"), defaultValue = "cash"),
                        f("ID cuenta operativa", "account_id", ErpFieldType.NUMBER, defaultValue = "0"),
                        f("Importe", "amount", ErpFieldType.DECIMAL),
                        f("Moneda", "currency_code", ErpFieldType.TEXT, defaultValue = "CUP"),
                        f("Descripción", "description", ErpFieldType.TEXT)
                    )
                ),
                ErpActionDef(
                    label = "Egreso de caja/banco",
                    action = "expense",
                    fields = listOf(
                        f("Tipo cuenta", "account_type", ErpFieldType.SELECT, listOf("cash", "bank"), defaultValue = "cash"),
                        f("ID cuenta operativa", "account_id", ErpFieldType.NUMBER, defaultValue = "0"),
                        f("Importe", "amount", ErpFieldType.DECIMAL),
                        f("Moneda", "currency_code", ErpFieldType.TEXT, defaultValue = "CUP"),
                        f("Descripción", "description", ErpFieldType.TEXT)
                    )
                ),
                ErpActionDef(
                    label = "Transferencia caja ↔ banco",
                    action = "transfer",
                    fields = listOf(
                        f("Desde (cash/bank)", "from_type", ErpFieldType.SELECT, listOf("cash", "bank"), defaultValue = "cash"),
                        f("ID origen", "from_id", ErpFieldType.NUMBER, defaultValue = "0"),
                        f("Hacia (cash/bank)", "to_type", ErpFieldType.SELECT, listOf("cash", "bank"), defaultValue = "bank"),
                        f("ID destino", "to_id", ErpFieldType.NUMBER, defaultValue = "0"),
                        f("Importe", "amount", ErpFieldType.DECIMAL),
                        f("Moneda", "currency_code", ErpFieldType.TEXT, defaultValue = "CUP")
                    )
                )
            )
        ),
        ErpModuleDef(
            key = "cash",
            label = "Caja",
            shortTitle = "Caja",
            description = "Efectivo en caja (cuenta 101 Versat).",
            tabs = listOf("Cajas", "Movimientos"),
            columns = listOf("id", "code", "name", "balance", "status"),
            statuses = listOf("active", "closed"),
            readCap = "erp.cash.read",
            writeCap = "erp.cash.write",
            actions = listOf(
                ErpActionDef(
                    label = "Crear caja",
                    action = "create_cash",
                    fields = listOf(
                        f("Código (ej. 101)", "code", ErpFieldType.TEXT, hint = "101"),
                        f("Nombre", "name", ErpFieldType.TEXT),
                        f("Moneda", "currency_code", ErpFieldType.TEXT, defaultValue = "CUP")
                    )
                )
            )
        ),
        ErpModuleDef(
            key = "banks",
            label = "Bancos",
            shortTitle = "Bancos",
            description = "Cuentas bancarias y conciliación (SC-3-08).",
            tabs = listOf("Cuentas", "Conciliación", "Movimientos"),
            columns = listOf("id", "code", "name", "bank_name", "balance"),
            statuses = emptyList(),
            readCap = "erp.banks.read",
            writeCap = "erp.banks.write",
            actions = listOf(
                ErpActionDef(
                    label = "Crear cuenta bancaria",
                    action = "create_bank",
                    fields = listOf(
                        f("Código (ej. 110)", "code", ErpFieldType.TEXT, hint = "110"),
                        f("Nombre", "name", ErpFieldType.TEXT),
                        f("Banco", "bank_name", ErpFieldType.TEXT),
                        f("Número de cuenta", "account_number", ErpFieldType.TEXT),
                        f("Moneda", "currency_code", ErpFieldType.TEXT, defaultValue = "CUP")
                    )
                ),
                ErpActionDef(
                    label = "Iniciar conciliación",
                    action = "start_reconciliation",
                    fields = listOf(
                        f("ID cuenta bancaria", "bank_account_id", ErpFieldType.NUMBER),
                        f("Saldo según banco", "statement_balance", ErpFieldType.DECIMAL),
                        f("Fecha extracto", "statement_date", ErpFieldType.DATE, hint = "AAAA-MM-DD")
                    )
                )
            )
        ),
        ErpModuleDef(
            key = "ar",
            label = "Cuentas por Cobrar",
            shortTitle = "CxC (135)",
            description = "Cuentas por cobrar (135) y cobros.",
            tabs = listOf("Resumen", "Pendientes", "Cobros", "Edades"),
            columns = listOf("id", "document_id", "original_amount", "paid_amount", "due_date", "status"),
            statuses = listOf("open", "partial", "paid"),
            readCap = "erp.ar.read",
            writeCap = "erp.ar.write",
            actions = listOf(
                ErpActionDef(
                    label = "Registrar cobro",
                    action = "collect",
                    fields = listOf(
                        f("ID obligación CxC", "id", ErpFieldType.NUMBER),
                        f("Importe cobrado", "amount", ErpFieldType.DECIMAL),
                        f("Tipo cuenta", "account_type", ErpFieldType.SELECT, listOf("cash", "bank"), defaultValue = "cash"),
                        f("ID caja o banco", "account_id", ErpFieldType.NUMBER, defaultValue = "0"),
                        f("Moneda", "currency_code", ErpFieldType.TEXT, defaultValue = "CUP")
                    )
                )
            )
        ),
        ErpModuleDef(
            key = "ap",
            label = "Cuentas por Pagar",
            shortTitle = "CxP (411)",
            description = "Cuentas por pagar (411) y pagos a proveedores.",
            tabs = listOf("Resumen", "Pendientes", "Pagos", "Edades"),
            columns = listOf("id", "document_id", "original_amount", "paid_amount", "due_date", "status"),
            statuses = listOf("open", "partial", "paid"),
            readCap = "erp.ap.read",
            writeCap = "erp.ap.write",
            actions = listOf(
                ErpActionDef(
                    label = "Registrar pago",
                    action = "pay",
                    fields = listOf(
                        f("ID obligación CxP", "id", ErpFieldType.NUMBER),
                        f("Importe pagado", "amount", ErpFieldType.DECIMAL),
                        f("Tipo cuenta", "account_type", ErpFieldType.SELECT, listOf("cash", "bank"), defaultValue = "cash"),
                        f("ID caja o banco", "account_id", ErpFieldType.NUMBER, defaultValue = "0"),
                        f("Moneda", "currency_code", ErpFieldType.TEXT, defaultValue = "CUP")
                    )
                )
            )
        ),
        ErpModuleDef(
            key = "inventory",
            label = "Inventario de Almacén",
            shortTitle = "Inventario",
            description = "Existencias y movimientos (207 / almacén).",
            tabs = listOf("Existencias", "Movimientos", "Almacenes"),
            columns = listOf("id", "sku", "quantity", "value"),
            statuses = emptyList(),
            readCap = "erp.inventory.read",
            writeCap = "erp.inventory.write",
            actions = listOf(
                ErpActionDef(
                    label = "Entrada de inventario",
                    action = "stock_in",
                    fields = listOf(
                        f("ID producto ERP", "product_link_id", ErpFieldType.NUMBER),
                        f("ID almacén", "warehouse_id", ErpFieldType.NUMBER),
                        f("Cantidad", "quantity", ErpFieldType.DECIMAL),
                        f("Costo unitario", "unit_cost", ErpFieldType.DECIMAL)
                    )
                ),
                ErpActionDef(
                    label = "Salida de inventario",
                    action = "stock_out",
                    fields = listOf(
                        f("ID producto ERP", "product_link_id", ErpFieldType.NUMBER),
                        f("ID almacén", "warehouse_id", ErpFieldType.NUMBER),
                        f("Cantidad", "quantity", ErpFieldType.DECIMAL)
                    )
                )
            )
        ),
        ErpModuleDef(
            key = "purchases",
            label = "Compras",
            shortTitle = "Compras",
            description = "Compras a proveedores y aplicación contable.",
            tabs = listOf("Resumen", "Documentos", "Proveedores"),
            columns = listOf("id", "document_number", "document_date", "supplier_id", "total", "status"),
            statuses = listOf("draft", "applied", "cancelled"),
            readCap = "erp.purchases.read",
            writeCap = "erp.purchases.write",
            actions = listOf(
                ErpActionDef(
                    label = "Registrar proveedor",
                    action = "create_supplier",
                    fields = listOf(
                        f("Código", "code", ErpFieldType.TEXT),
                        f("Nombre", "name", ErpFieldType.TEXT),
                        f("NIT / fiscal", "tax_id", ErpFieldType.TEXT),
                        f("Correo", "email", ErpFieldType.EMAIL),
                        f("Teléfono", "phone", ErpFieldType.TEXT),
                        f("Dirección", "address", ErpFieldType.TEXTAREA)
                    )
                ),
                ErpActionDef(
                    label = "Aplicar compra",
                    action = "apply",
                    fields = listOf(f("ID compra", "purchase_id", ErpFieldType.NUMBER))
                )
            )
        ),
        ErpModuleDef(
            key = "sales",
            label = "Ventas",
            shortTitle = "Ventas",
            description = "Pedidos Woo/Dokan → documento de venta (900).",
            tabs = listOf("Resumen", "Pedidos", "Cobros"),
            columns = listOf("order_id", "source_status", "total", "last_synced_at"),
            statuses = emptyList(),
            readCap = "erp.sales.read",
            writeCap = "erp.sales.write",
            actions = listOf(
                ErpActionDef(
                    label = "Sincronizar pedido WooCommerce",
                    action = "sync_order",
                    fields = listOf(f("ID pedido Woo", "order_id", ErpFieldType.NUMBER))
                ),
                ErpActionDef(
                    label = "Registrar devolución",
                    action = "refund",
                    fields = listOf(
                        f("ID pedido", "order_id", ErpFieldType.NUMBER),
                        f("Importe", "amount", ErpFieldType.DECIMAL),
                        f("ID refund Woo", "refund_id", ErpFieldType.NUMBER)
                    )
                )
            )
        ),
        ErpModuleDef(
            key = "billing",
            label = "Facturación",
            shortTitle = "Facturación",
            description = "Comprobantes y series fiscales.",
            tabs = listOf("Series", "Facturas"),
            columns = listOf("id", "document_number", "document_date", "total", "status"),
            statuses = listOf("draft", "issued"),
            readCap = "erp.billing.read",
            writeCap = "erp.billing.write",
            actions = emptyList()
        ),
        ErpModuleDef(
            key = "payroll",
            label = "Nómina de Salarios",
            shortTitle = "Nómina",
            description = "Corridas de nómina enlazadas a PayRoll BANKAY.",
            tabs = listOf("Empleados", "Corridas"),
            columns = listOf("id", "period", "status", "total"),
            statuses = emptyList(),
            readCap = "erp.payroll.read",
            writeCap = "erp.payroll.write",
            actions = listOf(
                ErpActionDef(
                    label = "Sincronizar nómina",
                    action = "sync_payroll",
                    fields = listOf(f("Límite registros", "limit", ErpFieldType.NUMBER, defaultValue = "50"))
                )
            )
        ),
        ErpModuleDef(
            key = "assets",
            label = "Activos Fijos",
            shortTitle = "Activos (240)",
            description = "Activos tangibles (240) y depreciación (375).",
            tabs = listOf("Activos", "Depreciación"),
            columns = listOf("id", "code", "name", "acquisition_value", "status"),
            statuses = listOf("active", "disposed"),
            readCap = "erp.assets.read",
            writeCap = "erp.assets.write",
            actions = listOf(
                ErpActionDef(
                    label = "Registrar activo",
                    action = "create",
                    fields = listOf(
                        f("Código", "code", ErpFieldType.TEXT),
                        f("Nombre", "name", ErpFieldType.TEXT),
                        f("Valor adquisición", "acquisition_value", ErpFieldType.DECIMAL),
                        f("Fecha alta", "acquisition_date", ErpFieldType.DATE, hint = "AAAA-MM-DD")
                    )
                )
            )
        ),
        ErpModuleDef(
            key = "costs",
            label = "Costos",
            shortTitle = "Costos",
            description = "Centros y elementos de costo.",
            tabs = listOf("Resumen"),
            columns = emptyList(),
            statuses = emptyList(),
            readCap = "erp.costs.read",
            writeCap = "erp.costs.write",
            actions = emptyList()
        ),
        ErpModuleDef(
            key = "budgets",
            label = "Presupuesto",
            shortTitle = "Presupuesto",
            description = "Plan anual vs real (columnas EFE).",
            tabs = listOf("Resumen"),
            columns = emptyList(),
            statuses = emptyList(),
            readCap = "erp.budgets.read",
            writeCap = "erp.budgets.write",
            actions = emptyList()
        ),
        ErpModuleDef(
            key = "pos",
            label = "Punto de Venta",
            shortTitle = "POS / WCPOS",
            description = "Turnos y cobros POS / WCPOS.",
            tabs = listOf("Turnos", "Cobros"),
            columns = listOf("id", "opened_at", "status", "opening_amount"),
            statuses = listOf("open", "closed"),
            readCap = "erp.pos.read",
            writeCap = "erp.pos.write",
            actions = listOf(
                ErpActionDef(
                    label = "Abrir turno",
                    action = "open_shift",
                    fields = listOf(
                        f("Importe apertura", "opening_amount", ErpFieldType.DECIMAL),
                        f("ID usuario cajero", "user_id", ErpFieldType.NUMBER)
                    )
                ),
                ErpActionDef(
                    label = "Cerrar turno",
                    action = "close_shift",
                    fields = listOf(
                        f("ID turno", "shift_id", ErpFieldType.NUMBER),
                        f("Saldo de cierre", "closing_amount", ErpFieldType.DECIMAL)
                    )
                ),
                ErpActionDef(
                    label = "Registrar cobro POS",
                    action = "tender",
                    fields = listOf(
                        f("ID turno", "shift_id", ErpFieldType.NUMBER),
                        f("ID pedido", "order_id", ErpFieldType.NUMBER),
                        f("Método", "method", ErpFieldType.SELECT, listOf("cash", "card", "transfer", "other"), defaultValue = "cash"),
                        f("Importe", "amount", ErpFieldType.DECIMAL)
                    )
                )
            )
        ),
        ErpModuleDef(
            key = "logistics",
            label = "Logística",
            shortTitle = "Logística",
            description = "Envíos y entregas.",
            tabs = listOf("Envíos"),
            columns = listOf("id", "order_id", "status"),
            statuses = emptyList(),
            readCap = "erp.logistics.read",
            writeCap = "erp.logistics.write",
            actions = listOf(
                ErpActionDef(
                    label = "Crear envío",
                    action = "shipment_create",
                    fields = listOf(
                        f("ID pedido", "order_id", ErpFieldType.NUMBER),
                        f("Transportista", "carrier", ErpFieldType.TEXT)
                    )
                )
            )
        ),
        ErpModuleDef(
            key = "reports",
            label = "Reportes y Estados",
            shortTitle = "Reportes / EFE",
            description = "EFE 5920–5927, mayor, aging, conciliación SC-3-08 y PDF/XML Sigelite.",
            tabs = listOf("EFE Cuba", "Informes estándar", "Auxiliares Cuba"),
            columns = emptyList(),
            statuses = emptyList(),
            readCap = "erp.reports.read",
            writeCap = "erp.reports.write",
            actions = emptyList()
        ),
        ErpModuleDef(
            key = "audit",
            label = "Auditoría",
            shortTitle = "Auditoría",
            description = "Trazabilidad de operaciones.",
            tabs = listOf("Eventos"),
            columns = listOf("id", "module", "action", "created_at"),
            statuses = emptyList(),
            readCap = "erp.audit.read",
            writeCap = "erp.audit.write",
            actions = emptyList()
        ),
        ErpModuleDef(
            key = "integrations",
            label = "Integraciones",
            shortTitle = "Integraciones",
            description = "Woo, Dokan, WCPOS, PayRoll, VERSAT y discovery.",
            tabs = listOf("Estado", "Discovery"),
            columns = emptyList(),
            statuses = emptyList(),
            readCap = "erp.integrations.read",
            writeCap = "erp.integrations.write",
            actions = listOf(
                ErpActionDef(
                    label = "Descubrir / sincronizar",
                    action = "discover",
                    fields = listOf(f("Límite", "limit", ErpFieldType.NUMBER, defaultValue = "80"))
                ),
                ErpActionDef(
                    label = "Configurar empresa completa",
                    action = "company_setup",
                    fields = emptyList()
                ),
                ErpActionDef(
                    label = "Diagnosticar conexión VERSAT",
                    action = "versat_diagnostics",
                    fields = emptyList()
                )
            )
        ),
        ErpModuleDef(
            key = "ai",
            label = "Inteligencia / AI",
            shortTitle = "AI Contable",
            description = "Asistente contable con aprobación humana.",
            tabs = listOf("Asistente"),
            columns = emptyList(),
            statuses = emptyList(),
            readCap = "erp.ai.read",
            writeCap = "erp.ai.write",
            actions = listOf(
                ErpActionDef("Ver configuración del proveedor IA", "ai_provider_status", isReadOnly = true),
                ErpActionDef("Probar conexión IA", "test_ai_connection"),
                ErpActionDef("Estado contable", "accounting_status", isReadOnly = true),
                ErpActionDef(
                    label = "Interpretar consulta",
                    action = "interpret",
                    fields = listOf(f("Consulta", "text", ErpFieldType.TEXTAREA)),
                    isReadOnly = true
                )
            )
        ),
        ErpModuleDef(
            key = "discovery",
            label = "Actualizar datos (Discovery)",
            shortTitle = "Discovery",
            description = "Escaneo profundo WooCommerce, Dokan, WCPOS y PayRoll hacia el ERP.",
            tabs = listOf("Sincronización"),
            columns = emptyList(),
            statuses = emptyList(),
            readCap = "erp.bootstrap",
            writeCap = "erp.bootstrap",
            actions = emptyList()
        ),
        ErpModuleDef(
            key = "diagnostics",
            label = "Diagnóstico ERP",
            shortTitle = "Diagnóstico",
            description = "Salud del motor contable, integridad Dokan y estado de instalación.",
            tabs = listOf("Salud", "Integridad"),
            columns = emptyList(),
            statuses = emptyList(),
            readCap = "erp.diagnostics",
            writeCap = "erp.diagnostics",
            actions = emptyList()
        )
    )

    fun moduleByKey(key: String): ErpModuleDef? = modules.find { it.key == key }
    fun areaForModule(key: String): ErpAreaDef? = areas.find { key in it.moduleKeys }
}
