package com.example.grupodorna.domain.repository

import com.example.grupodorna.core.network.ApiResult
import com.example.grupodorna.domain.model.*

interface DeliveryNotesRepository {
    suspend fun list(query: DeliveryQuery): ApiResult<DirectoryPage<DeliveryNoteSummary>>
    suspend fun detail(company: Long, type: DeliveryType, id: Long): ApiResult<DeliveryNoteDetail>
    suspend fun lines(company: Long, type: DeliveryType, id: Long, page: Int): ApiResult<DirectoryPage<DeliveryNoteLine>>
}
