package com.example.grupodorna.domain.repository

import com.example.grupodorna.core.error.NetworkError
import com.example.grupodorna.core.network.ApiResult
import com.example.grupodorna.domain.model.*

interface ReportsRepository {
    suspend fun load(selection: ReportSelection): ApiResult<ReportResult>
    suspend fun loadGroup(selection: GroupReportSelection): ApiResult<GroupReport>
    suspend fun loadDailyCashFlow(
        scope: ReportScope,
        companyId: Long,
        from: String,
        until: String
    ): ApiResult<DailyCashFlowReport> = ApiResult.Failure(NetworkError(NetworkError.Kind.UNEXPECTED))
}
