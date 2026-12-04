package com.example.grupodorna.domain.model

import java.math.BigDecimal
import java.time.LocalDate

enum class ReportCriterion { FACTURAS_POR_FECHA_EMISION, MOVIMIENTOS_POR_FECHA_EFECTIVA, DEMO_FACTURAS_EMITIDAS_MENOS_MOVIMIENTOS_COMPLETOS }
sealed interface ReportValues {
    data class Billing(val invoices: Long, val subtotal: BigDecimal, val discount: BigDecimal,
        val taxes: BigDecimal, val total: BigDecimal) : ReportValues
    data class Movements(val movements: Long, val amount: BigDecimal) : ReportValues
    data class Balances(val invoices: Long, val invoiced: BigDecimal, val registered: BigDecimal,
        val arithmetic: BigDecimal) : ReportValues
}
data class ReportMonth(val month: String, val values: ReportValues)
/** Server totals and monthly values are independent received fields, never recomputed in Android. */
data class ReportResult(val selection: ReportSelection, val criterion: ReportCriterion,
    val months: List<ReportMonth>, val totals: ReportValues)

data class GroupEconomicTotals(val clientBilling: ReportValues.Billing,
    val supplierBilling: ReportValues.Billing, val collections: ReportValues.Movements,
    val payments: ReportValues.Movements, val clientBalance: ReportValues.Balances,
    val supplierBalance: ReportValues.Balances, val forecastEntries: BigDecimal,
    val forecastExits: BigDecimal, val registeredCashFlow: BigDecimal, val forecastCashFlow: BigDecimal)
data class GroupCompanyReport(val companyId: Long, val companyName: String, val values: GroupEconomicTotals)
data class GroupReport(val selection: GroupReportSelection, val criterion: String,
    val companies: List<GroupCompanyReport>, val totals: GroupEconomicTotals)

fun GroupReport.matches(expected: GroupReportSelection): Boolean = selection == expected && expected.isValid() &&
    criterion == "AGREGADO_SIN_ELIMINACIONES_INTEREMPRESA" && companies.size == 4 &&
    companies.map { it.companyId }.distinct().size == 4 && companies.all {
        it.companyId in 1..Int.MAX_VALUE.toLong() && it.companyName.isNotBlank()
    }

val ReportKind.criterion: ReportCriterion get() = when(this) {
    ReportKind.CLIENT_BILLING, ReportKind.SUPPLIER_BILLING -> ReportCriterion.FACTURAS_POR_FECHA_EMISION
    ReportKind.COLLECTIONS, ReportKind.PAYMENTS -> ReportCriterion.MOVIMIENTOS_POR_FECHA_EFECTIVA
    ReportKind.CLIENT_BALANCES, ReportKind.SUPPLIER_BALANCES -> ReportCriterion.DEMO_FACTURAS_EMITIDAS_MENOS_MOVIMIENTOS_COMPLETOS
}
private fun ReportValues.matches(kind: ReportKind): Boolean {
    fun exact(vararg values: BigDecimal) = values.all { it.scale() == 2 }
    return when(this) {
        is ReportValues.Billing -> kind in setOf(ReportKind.CLIENT_BILLING,ReportKind.SUPPLIER_BILLING) && invoices >= 0 && exact(subtotal,discount,taxes,total)
        is ReportValues.Movements -> kind in setOf(ReportKind.COLLECTIONS,ReportKind.PAYMENTS) && movements >= 0 && exact(amount)
        is ReportValues.Balances -> kind in setOf(ReportKind.CLIENT_BALANCES,ReportKind.SUPPLIER_BALANCES) && invoices >= 0 && exact(invoiced,registered,arithmetic)
    }
}
fun ReportResult.matches(expected: ReportSelection): Boolean {
    if (selection != expected || !expected.isValid() || criterion != expected.kind.criterion || !totals.matches(expected.kind)) return false
    val start = expected.from.take(4).toInt()*12 + expected.from.substring(5,7).toInt()-1
    val end = expected.until.take(4).toInt()*12 + expected.until.substring(5,7).toInt()-1
    if (months.size != end-start+1) return false
    return months.withIndex().all { (index, row) ->
        val number=start+index
        val month="${number/12}-${(number%12+1).toString().padStart(2,'0')}"
        row.month == month && row.values.matches(expected.kind)
    }
}

enum class ReportRelatedSource { DUES, WORKS, QUOTES }
fun CompanySession.reportRelatedSources(): Set<ReportRelatedSource> {
    if (!canRead("EMPRESA") || !canRead("INFORMES")) return emptySet()
    return buildSet {
        if (treasuryKinds().any { it == TreasuryKind.CUSTOMER_DUES || it == TreasuryKind.SUPPLIER_DUES }) add(ReportRelatedSource.DUES)
        if (canRead("OBRAS")) add(ReportRelatedSource.WORKS)
        if (canRead("PRESUPUESTOS")) add(ReportRelatedSource.QUOTES)
    }
}

data class DailyCashFlowDay(
    val date: String,
    val collectionMovements: Long,
    val collections: BigDecimal,
    val paymentMovements: Long,
    val payments: BigDecimal,
    val netFlow: BigDecimal
)

data class DailyCashFlowTotals(
    val collectionMovements: Long,
    val collections: BigDecimal,
    val paymentMovements: Long,
    val payments: BigDecimal,
    val netFlow: BigDecimal
)

data class DailyCashFlowReport(
    val companyId: Long,
    val scope: ReportScope,
    val from: String,
    val until: String,
    val criterion: String,
    val days: List<DailyCashFlowDay>,
    val totals: DailyCashFlowTotals
) {
    fun matches(expectedScope: ReportScope, expectedCompanyId: Long, expectedFrom: String, expectedUntil: String): Boolean {
        if (companyId != expectedCompanyId || scope != expectedScope || from != expectedFrom || until != expectedUntil ||
            !validReportPeriod(from, until) || criterion != "COBROS_MENOS_PAGOS_POR_FECHA_EFECTIVA"
        ) {
            return false
        }
        val startDate = runCatching { LocalDate.parse(from) }.getOrNull() ?: return false
        val endDate = runCatching { LocalDate.parse(until) }.getOrNull() ?: return false
        val expectedDays = java.time.temporal.ChronoUnit.DAYS.between(startDate, endDate).toInt() + 1
        if (days.size != expectedDays) return false
        fun exact(vararg values: BigDecimal) = values.all { it.scale() == 2 }
        if (totals.collectionMovements < 0 || totals.paymentMovements < 0 ||
            !exact(totals.collections, totals.payments, totals.netFlow)
        ) {
            return false
        }
        return days.withIndex().all { (index, day) ->
            val expectedDate = startDate.plusDays(index.toLong()).toString()
            day.date == expectedDate &&
                day.collectionMovements >= 0 &&
                day.paymentMovements >= 0 &&
                exact(day.collections, day.payments, day.netFlow)
        }
    }
}
