package com.example.grupodorna.domain.repository

import com.example.grupodorna.core.network.ApiResult
import com.example.grupodorna.domain.model.*

interface SuppliersRepository {
    suspend fun list(query: SuppliersQuery): ApiResult<DirectoryPage<Supplier>>
    suspend fun detail(company: Long, supplier: Long): ApiResult<SupplierDetail>
    suspend fun contacts(company: Long, supplier: Long, page: Int): ApiResult<DirectoryPage<SupplierContact>> =
        ApiResult.Success(DirectoryPage(emptyList(), page, false))
    suspend fun addresses(company: Long, supplier: Long, page: Int): ApiResult<DirectoryPage<SupplierAddress>> =
        ApiResult.Success(DirectoryPage(emptyList(), page, false))
}
