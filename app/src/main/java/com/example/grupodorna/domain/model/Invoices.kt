package com.example.grupodorna.domain.model

import java.math.BigDecimal

enum class InvoiceType { CLIENTE, PROVEEDOR }
data class InvoiceQuery(val companyId: Long, val type: InvoiceType, val page: Int = 0,
    val query: String = "", val sort: String = "id,asc", val state: String = "",
    val thirdId: Long? = null, val workId: Long? = null, val from: String = "", val until: String = "")

fun CompanySession.invoiceTypes(): Set<InvoiceType> = if (!canRead("EMPRESA")) emptySet() else
    InvoiceType.entries.filter { canRead(if (it == InvoiceType.CLIENTE) "FACTURAS_CLIENTE" else "FACTURAS_PROVEEDOR") }.toSet()

fun CompanySession.canReadInvoiceBalance(type: InvoiceType) = type in invoiceTypes() &&
    canRead(if (type == InvoiceType.CLIENTE) "COBROS" else "PAGOS")
data class InvoiceSummary(val id: Long, val type: InvoiceType, val number: String,
    val date: String, val dueDate: String?, val state: String, val thirdParty: DirectoryEntry,
    val workId: Long?, val total: BigDecimal, val companyId: Long = 0)

data class InvoiceDetail(val summary: InvoiceSummary, val subtotal: BigDecimal,
    val discount: BigDecimal, val taxes: BigDecimal)
data class InvoiceLine(val id: Long, val invoiceId: Long, val type: InvoiceType,
    val description: String?, val quantity: BigDecimal?, val price: BigDecimal?,
    val discount: BigDecimal?, val vat: BigDecimal?, val amount: BigDecimal?)
/** Server DEMO arithmetic; never a reconciled accounting balance. */
data class InvoiceBalance(val invoiceId: Long, val type: InvoiceType, val total: BigDecimal,
    val registeredMovements: BigDecimal, val arithmeticBalance: BigDecimal)
