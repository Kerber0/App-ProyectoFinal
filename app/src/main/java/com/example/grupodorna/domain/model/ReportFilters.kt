package com.example.grupodorna.domain.model

enum class ReportKind { CLIENT_BILLING, SUPPLIER_BILLING, COLLECTIONS, PAYMENTS, CLIENT_BALANCES, SUPPLIER_BALANCES }
enum class ReportScope { COMPANY, GROUP }
data class ReportSelection(val companyId: Long, val kind: ReportKind, val from: String, val until: String)
data class GroupReportSelection(val requestCompanyId: Long, val from: String, val until: String)

/** Calendar months inclusive; neither elapsed days nor a rolling two-year duration. */
fun validReportPeriod(from: String, until: String): Boolean {
    if (from.isEmpty() || until.isEmpty() || !validDocumentRange(from, until)) return false
    val startMonth = from.take(4).toInt() * 12 + from.substring(5,7).toInt()
    val endMonth = until.take(4).toInt() * 12 + until.substring(5,7).toInt()
    return endMonth - startMonth + 1 in 1..24
}
fun ReportSelection.isValid() = companyId in 1..Int.MAX_VALUE.toLong() && validReportPeriod(from, until)
fun GroupReportSelection.isValid() = requestCompanyId in 1..Int.MAX_VALUE.toLong() && validReportPeriod(from, until)

/** Read eligibility only. The server remains authoritative for company/resource authorization. */
fun CompanySession.reportKinds(): Set<ReportKind> {
    if (!canRead("EMPRESA") || !canRead("INFORMES")) return emptySet()
    return buildSet {
        if (canRead("FACTURAS_CLIENTE")) {
            add(ReportKind.CLIENT_BILLING)
            if (canRead("COBROS")) { add(ReportKind.COLLECTIONS); add(ReportKind.CLIENT_BALANCES) }
        }
        if (canRead("FACTURAS_PROVEEDOR")) {
            add(ReportKind.SUPPLIER_BILLING)
            if (canRead("PAGOS")) { add(ReportKind.PAYMENTS); add(ReportKind.SUPPLIER_BALANCES) }
        }
    }
}
fun CompanySession.canRequestGroupReport() = ReportKind.entries.all { it in reportKinds() }
