package com.example.grupodorna.domain.model

import java.math.BigDecimal

data class QuotesQuery(val companyId: Long, val page: Int = 0, val query: String = "",
    val sort: String = "id,asc", val state: String = "", val clientId: Long? = null, val workId: Long? = null)

// Internal read models matching the available read-only detail, separate from future DTOs.
data class QuoteDetail(val summary: WorkQuote, val validUntil: String?, val subtotal: BigDecimal,
    val discount: BigDecimal, val taxes: BigDecimal, val lineFormat: String)

data class QuoteLine(val id: Long, val quoteId: Long, val description: String,
    val quantity: BigDecimal, val price: BigDecimal, val discount: BigDecimal,
    val vat: BigDecimal, val amount: BigDecimal)
