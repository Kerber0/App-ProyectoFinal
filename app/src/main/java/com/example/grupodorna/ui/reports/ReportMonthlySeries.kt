package com.example.grupodorna.ui.reports

import com.example.grupodorna.domain.model.*

enum class ReportChartMetric { CLIENT_BILLING_TOTAL, SUPPLIER_BILLING_TOTAL, COLLECTION_AMOUNT, PAYMENT_AMOUNT }

/** One received metric, company and applied period. No combination across types or companies. */
data class ReportMonthlySeries(val selection: ReportSelection, val criterion: ReportCriterion,
    val metric: ReportChartMetric, val points: List<ReportBarPoint>)

/** Invalid or unsupported results stay unavailable, rather than becoming an empty or zero chart. */
fun ReportResult.monthlySeries(expected: ReportSelection): ReportMonthlySeries? {
    if (!matches(expected)) return null
    val metric = when (expected.kind) {
        ReportKind.CLIENT_BILLING -> ReportChartMetric.CLIENT_BILLING_TOTAL
        ReportKind.SUPPLIER_BILLING -> ReportChartMetric.SUPPLIER_BILLING_TOTAL
        ReportKind.COLLECTIONS -> ReportChartMetric.COLLECTION_AMOUNT
        ReportKind.PAYMENTS -> ReportChartMetric.PAYMENT_AMOUNT
        ReportKind.CLIENT_BALANCES, ReportKind.SUPPLIER_BALANCES -> return null
    }
    return ReportMonthlySeries(selection, criterion, metric, months.map { month ->
        val amount = when (val values = month.values) {
            is ReportValues.Billing -> values.total
            is ReportValues.Movements -> values.amount
            is ReportValues.Balances -> return null
        }
        ReportBarPoint(month.month, amount)
    })
}
