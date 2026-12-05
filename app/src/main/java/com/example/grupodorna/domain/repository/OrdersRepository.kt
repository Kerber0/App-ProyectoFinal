package com.example.grupodorna.domain.repository

import com.example.grupodorna.core.network.ApiResult
import com.example.grupodorna.domain.model.*

interface OrdersRepository {
    suspend fun list(query: OrdersQuery): ApiResult<DirectoryPage<PurchaseOrderSummary>>
    suspend fun detail(company: Long, id: Long): ApiResult<PurchaseOrderDetail>
    suspend fun lines(company: Long, id: Long, page: Int): ApiResult<DirectoryPage<PurchaseOrderLine>>
}
