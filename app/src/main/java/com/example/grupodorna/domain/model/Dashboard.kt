package com.example.grupodorna.domain.model

import com.example.grupodorna.core.error.NetworkError
import java.math.BigDecimal
import java.util.Currency

// Internal concepts only. Server date boundaries and DTOs must be verified.
enum class DashboardPeriod { CURRENT_MONTH, PREVIOUS_MONTH, CURRENT_YEAR }

// GET /empresas/{empresa}/dashboard returns one aggregate, not independently authorized cards.
fun CompanySession.canReadDashboard() = listOf("EMPRESA", "INFORMES", "FACTURAS_CLIENTE",
    "FACTURAS_PROVEEDOR", "COBROS", "PAGOS", "OBRAS", "PRESUPUESTOS").all(::canRead)
data class DashboardQuery(val userId: Long, val companyId: Long, val period: DashboardPeriod) {
    init { require(userId > 0 && companyId > 0) }
}
data class DashboardMoney(val value: BigDecimal, val currencyCode: String?) {
    init { currencyCode?.let { Currency.getInstance(it) } }
}
data class DashboardDateRange(val from: String, val to: String)
enum class DashboardResource { CLIENT_INVOICES, SUPPLIER_INVOICES, COLLECTIONS, PAYMENTS, WORKS, QUOTES }
data class DashboardDrilldown(val companyId: Long, val resource: DashboardResource,
    val from: String, val until: String) {
    fun isValid() = companyId in 1..Int.MAX_VALUE.toLong() && validReportPeriod(from, until)
}
data class DashboardBillingTotals(val invoices: Long, val subtotal: BigDecimal, val discount: BigDecimal,
    val taxes: BigDecimal, val total: BigDecimal)
data class DashboardMovementTotals(val movements: Long, val amount: BigDecimal)
data class DashboardServerSummary(val dates: DashboardDateRange,
    val customerBilling: DashboardBillingTotals, val supplierBilling: DashboardBillingTotals,
    val receipts: DashboardMovementTotals, val payments: DashboardMovementTotals,
    val totalWorks: Long, val totalQuotes: Long)
enum class DashboardSource { SERVER, DEMONSTRATION }
data class DashboardSnapshot(
    val query: DashboardQuery,
    val source: DashboardSource,
    val activeWorks: Long? = null,
    val openQuotes: Long? = null,
    val periodBilling: DashboardMoney? = null,
    val receivable: DashboardMoney? = null,
    val payable: DashboardMoney? = null,
    val overdueInvoices: Long? = null,
    val upcomingDueDates: Long? = null,
    val activitySummary: String? = null,
    val serverSummary: DashboardServerSummary? = null
) {
    init {
        require(listOfNotNull(activeWorks, openQuotes, overdueInvoices, upcomingDueDates).all { it >= 0 })
        require(activitySummary == null || activitySummary.isNotBlank())
    }
    val hasData get() = listOf(activeWorks, openQuotes, periodBilling, receivable, payable,
        overdueInvoices, upcomingDueDates, activitySummary, serverSummary).any { it != null }
}

sealed interface DashboardResult {
    data object IntegrationPending : DashboardResult
    data object Empty : DashboardResult
    data object Denied : DashboardResult
    data class Data(val snapshot: DashboardSnapshot) : DashboardResult
    data class Failure(val error: NetworkError) : DashboardResult
}
