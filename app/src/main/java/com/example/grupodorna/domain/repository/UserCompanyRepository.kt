package com.example.grupodorna.domain.repository

import com.example.grupodorna.core.network.ApiResult
import com.example.grupodorna.domain.model.CompanyPermission
import com.example.grupodorna.domain.model.SessionDirectory

interface UserCompanyRepository {
    suspend fun directory(): ApiResult<SessionDirectory>
    suspend fun permissions(companyId: Long): ApiResult<List<CompanyPermission>>
}
