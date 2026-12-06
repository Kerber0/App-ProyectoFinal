package com.example.grupodorna.domain.repository

import com.example.grupodorna.domain.model.*

interface ClientsRepository {
    fun revokeOffline() {}
    suspend fun authorizeOnlineContext(context: CompanySession?) {}
    suspend fun clearOffline() {}
    fun offlineRemainingMillis(copy: ClientsOfflineCopy): Long = 0
    suspend fun list(query: ClientsQuery): ClientsResult<ClientPage<ClientListItem>>
    suspend fun detail(company: Long, client: Long): ClientsResult<ClientDetail>
    suspend fun contacts(company: Long, client: Long, page: Int): ClientsResult<ClientPage<ClientContact>>
    suspend fun addresses(company: Long, client: Long, page: Int): ClientsResult<ClientPage<ClientAddress>>
}
