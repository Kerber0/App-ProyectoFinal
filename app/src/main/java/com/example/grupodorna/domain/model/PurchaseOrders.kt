package com.example.grupodorna.domain.model

import java.math.BigDecimal

data class OrdersQuery(val companyId: Long, val page: Int = 0, val query: String = "",
    val sort: String = "id,asc", val state: String = "", val supplierId: Long? = null)

data class PurchaseOrderSummary(val id: Long, val number: String, val date: String,
    val state: String, val supplier: DirectoryEntry, val total: BigDecimal)

data class PurchaseOrderDetail(val summary: PurchaseOrderSummary, val subtotal: BigDecimal,
    val discount: BigDecimal, val taxes: BigDecimal)

data class PurchaseOrderLine(val id: Long, val orderId: Long, val articleReference: String,
    val description: String?, val quantity: BigDecimal, val costPrice: BigDecimal,
    val discount: BigDecimal, val vat: BigDecimal, val amount: BigDecimal)
