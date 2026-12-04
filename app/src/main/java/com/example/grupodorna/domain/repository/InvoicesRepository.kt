package com.example.grupodorna.domain.repository

import com.example.grupodorna.core.network.ApiResult
import com.example.grupodorna.domain.model.*

interface InvoicesRepository {
    suspend fun list(query: InvoiceQuery): ApiResult<DirectoryPage<InvoiceSummary>>
    suspend fun detail(company: Long, type: InvoiceType, id: Long): ApiResult<InvoiceDetail>
    suspend fun lines(company: Long, type: InvoiceType, id: Long, page: Int): ApiResult<DirectoryPage<InvoiceLine>>
    suspend fun balance(company: Long, type: InvoiceType, id: Long): ApiResult<InvoiceBalance>
}
