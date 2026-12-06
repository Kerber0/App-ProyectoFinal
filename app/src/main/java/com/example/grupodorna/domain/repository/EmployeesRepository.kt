package com.example.grupodorna.domain.repository

import com.example.grupodorna.core.network.ApiResult
import com.example.grupodorna.domain.model.*

interface EmployeesRepository {
    suspend fun list(query: EmployeeQuery): ApiResult<DirectoryPage<EmployeeSummary>>
    suspend fun detail(company: Long, id: Long): ApiResult<EmployeeDetail>
    suspend fun assignments(company: Long, id: Long, from: String, until: String, page: Int): ApiResult<DirectoryPage<EmployeeAssignment>>
}
