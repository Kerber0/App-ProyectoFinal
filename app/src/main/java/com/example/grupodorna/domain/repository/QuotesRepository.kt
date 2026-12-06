package com.example.grupodorna.domain.repository

import com.example.grupodorna.core.network.ApiResult
import com.example.grupodorna.domain.model.*

interface QuotesRepository {
    suspend fun list(query: QuotesQuery): ApiResult<DirectoryPage<WorkQuote>>
    suspend fun detail(company: Long, id: Long): ApiResult<QuoteDetail>
    suspend fun lines(company: Long, id: Long, page: Int): ApiResult<DirectoryPage<QuoteLine>>
}
