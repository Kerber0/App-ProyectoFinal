package com.example.grupodorna.domain.model

import java.math.BigDecimal

enum class ForecastType { CLIENTE, PROVEEDOR, TODOS }
enum class ForecastTemporalState { PENDIENTE, VENCIDO, AJUSTE }
data class ForecastSelection(val from: String, val until: String, val type: ForecastType)
data class ForecastItem(val id: Long, val type: InvoiceType, val documentId: Long?, val invoiceId: Long?,
    val thirdId: Long?, val position: Int?, val date: String?, val amount: BigDecimal?,
    val applied: BigDecimal?, val signedBalance: BigDecimal?, val temporalState: ForecastTemporalState?)
data class TreasuryForecast(val companyId: Long, val selection: ForecastSelection,
    val totalRecords: Long?, val signedTotal: BigDecimal?, val signedReceivable: BigDecimal?,
    val signedPayable: BigDecimal?, val rows: List<ForecastItem>, val page: Int = 0,
    val size: Int = 25, val hasNext: Boolean = false)

fun CompanySession.forecastInvoiceTypes(): Set<InvoiceType> = buildSet {
    val kinds = treasuryKinds()
    if (TreasuryKind.COLLECTIONS in kinds) add(InvoiceType.CLIENTE)
    if (TreasuryKind.PAYMENTS in kinds) add(InvoiceType.PROVEEDOR)
}

fun ForecastType.isAllowed(types: Set<InvoiceType>) = when (this) {
    ForecastType.CLIENTE -> InvoiceType.CLIENTE in types
    ForecastType.PROVEEDOR -> InvoiceType.PROVEEDOR in types
    ForecastType.TODOS -> InvoiceType.entries.all { it in types }
}

/** Required dates, inclusive period spanning at most 24 calendar months. */
fun validForecastPeriod(from: String, until: String): Boolean {
    if (from.isEmpty() || until.isEmpty() || !validDocumentRange(from, until)) return false
    val firstMonth = from.take(4).toInt() * 12 + from.substring(5, 7).toInt()
    val lastMonth = until.take(4).toInt() * 12 + until.substring(5, 7).toInt()
    return lastMonth - firstMonth < 24
}
