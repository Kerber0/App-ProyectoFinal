package com.example.grupodorna.domain.repository

import com.example.grupodorna.core.network.ApiResult
import com.example.grupodorna.domain.model.*

interface TreasuryRepository {
    suspend fun list(query: TreasuryQuery): ApiResult<DirectoryPage<TreasuryRow>>
    suspend fun detail(company: Long, kind: TreasuryKind, id: Long): ApiResult<TreasuryMovement>
    suspend fun forecast(company: Long, selection: ForecastSelection, page: Int): ApiResult<TreasuryForecast>
}
