package com.example.grupodorna.domain.model

enum class ReportDocumentSource {
    CLIENT_INVOICES, SUPPLIER_INVOICES, COLLECTIONS, PAYMENTS, CLIENT_BALANCES, SUPPLIER_BALANCES
}
enum class ReportOrigin { REPORTS, DASHBOARD }

data class ReportDrilldown(val companyId: Long, val source: ReportDocumentSource,
    val from: String, val until: String, val returnScope: ReportScope,
    val origin: ReportOrigin = ReportOrigin.REPORTS) {
    fun isValid() = companyId in 1..Int.MAX_VALUE.toLong() && validReportPeriod(from, until)
}

val ReportDocumentSource.reportKind: ReportKind get() = when (this) {
    ReportDocumentSource.CLIENT_INVOICES -> ReportKind.CLIENT_BILLING
    ReportDocumentSource.SUPPLIER_INVOICES -> ReportKind.SUPPLIER_BILLING
    ReportDocumentSource.COLLECTIONS -> ReportKind.COLLECTIONS
    ReportDocumentSource.PAYMENTS -> ReportKind.PAYMENTS
    ReportDocumentSource.CLIENT_BALANCES -> ReportKind.CLIENT_BALANCES
    ReportDocumentSource.SUPPLIER_BALANCES -> ReportKind.SUPPLIER_BALANCES
}

val ReportKind.documentSource: ReportDocumentSource get() = when (this) {
    ReportKind.CLIENT_BILLING -> ReportDocumentSource.CLIENT_INVOICES
    ReportKind.SUPPLIER_BILLING -> ReportDocumentSource.SUPPLIER_INVOICES
    ReportKind.COLLECTIONS -> ReportDocumentSource.COLLECTIONS
    ReportKind.PAYMENTS -> ReportDocumentSource.PAYMENTS
    ReportKind.CLIENT_BALANCES -> ReportDocumentSource.CLIENT_BALANCES
    ReportKind.SUPPLIER_BALANCES -> ReportDocumentSource.SUPPLIER_BALANCES
}

val ReportDocumentSource.exactBreakdown: Boolean get() = this in setOf(
    ReportDocumentSource.CLIENT_INVOICES, ReportDocumentSource.SUPPLIER_INVOICES,
    ReportDocumentSource.COLLECTIONS, ReportDocumentSource.PAYMENTS)
