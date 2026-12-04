package com.example.grupodorna.domain.model

import java.math.BigDecimal

enum class TreasuryKind { COLLECTIONS, PAYMENTS, CUSTOMER_DUES, SUPPLIER_DUES }
enum class TreasuryDateOrder { ASCENDING, DESCENDING }
enum class TreasuryPaymentMethod { EFECTIVO, TRANSFERENCIA, TARJETA, BIZUM, CHEQUE }
enum class TreasurySection { COLLECTIONS, PAYMENTS, DUES }
fun TreasuryKind.belongsTo(section: TreasurySection) = when (section) {
    TreasurySection.COLLECTIONS -> this == TreasuryKind.COLLECTIONS
    TreasurySection.PAYMENTS -> this == TreasuryKind.PAYMENTS
    TreasurySection.DUES -> this in setOf(TreasuryKind.CUSTOMER_DUES, TreasuryKind.SUPPLIER_DUES)
}
fun CompanySession.treasuryKinds(): Set<TreasuryKind> {
    if (!canRead("EMPRESA")) return emptySet()
    return buildSet {
        if (canRead("FACTURAS_CLIENTE") && canRead("COBROS")) addAll(listOf(TreasuryKind.COLLECTIONS, TreasuryKind.CUSTOMER_DUES))
        if (canRead("FACTURAS_PROVEEDOR") && canRead("PAGOS")) addAll(listOf(TreasuryKind.PAYMENTS, TreasuryKind.SUPPLIER_DUES))
    }
}
data class TreasuryQuery(val companyId: Long, val kind: TreasuryKind, val page: Int = 0,
    val order: TreasuryDateOrder = TreasuryDateOrder.ASCENDING, val thirdId: Long? = null,
    val workId: Long? = null, val invoiceId: Long? = null, val from: String = "", val until: String = "")

/** Presentation values, separate from the DTO. */
sealed interface TreasuryRow {
    val id: Long
    val kind: TreasuryKind
    val date: String
}
data class TreasuryMovement(override val id: Long, override val kind: TreasuryKind,
    val invoiceId: Long, override val date: String, val amount: BigDecimal,
    val method: TreasuryPaymentMethod?) : TreasuryRow

/** One dated invoice, including zero/negative balances; never an inferred installment. */
data class TreasuryDue(val invoiceId: Long, val type: InvoiceType, val number: String,
    override val date: String, val total: BigDecimal, val registeredMovements: BigDecimal? = null,
    val arithmeticBalance: BigDecimal? = null) : TreasuryRow {
    override val id: Long get() = invoiceId
    override val kind: TreasuryKind get() = if (type == InvoiceType.CLIENTE)
        TreasuryKind.CUSTOMER_DUES else TreasuryKind.SUPPLIER_DUES
}
