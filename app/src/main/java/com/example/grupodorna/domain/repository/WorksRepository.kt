package com.example.grupodorna.domain.repository

import com.example.grupodorna.core.network.ApiResult
import com.example.grupodorna.domain.model.*

interface WorksRepository {
    val writesAvailable: Boolean
    suspend fun createObservation(company: Long, work: Long, text: String): ApiResult<WorkObservationDetail>
    suspend fun resolveObservation(company: Long, work: Long, id: Long, text: String): ApiResult<WorkObservationDetail>
    suspend fun observation(company: Long, work: Long, id: Long): ApiResult<WorkObservationDetail>
    suspend fun list(query: WorksQuery): ApiResult<DirectoryPage<WorkListItem>>
    suspend fun detail(company: Long, work: Long): ApiResult<WorkDetail>
    suspend fun contacts(company: Long, work: Long, page: Int): ApiResult<DirectoryPage<WorkContactEntry>>
    suspend fun contact(company: Long, work: Long, relation: Long): ApiResult<WorkContactEntry>
    suspend fun quotes(company: Long, work: Long, page: Int): ApiResult<DirectoryPage<WorkQuote>>
    suspend fun documents(company: Long, work: Long, page: Int): ApiResult<DirectoryPage<WorkDocument>>
    suspend fun observations(company: Long, work: Long, page: Int): ApiResult<DirectoryPage<WorkObservation>>
}
