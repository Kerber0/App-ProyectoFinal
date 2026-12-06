package com.example.grupodorna.data.repository

import com.example.grupodorna.core.error.NetworkError
import com.example.grupodorna.data.local.ClientsSnapshotCache
import com.example.grupodorna.domain.model.*
import com.example.grupodorna.domain.repository.ClientsRepository
import javax.inject.Inject
import kotlinx.coroutines.*

internal class CachedClientsRepository(private val remote: ClientsRepository,
    private val cache: ClientsSnapshotCache) : ClientsRepository {
    @Inject constructor(remote: RemoteClientsRepository,cache: ClientsSnapshotCache) : this(remote as ClientsRepository,cache)
    // Singleton lifetime: cleanup must survive cancellation of a screen/ViewModel scope.
    private val cleanupScope=CoroutineScope(SupervisorJob()+Dispatchers.IO)
    override fun revokeOffline() {
        val revision=cache.revoke()
        cleanupScope.launch { cache.purgeRevoked(revision) }
    }
    override suspend fun authorizeOnlineContext(context: CompanySession?) {
        if(context==null) cache.clear() else cache.authorizeOnline(context)
    }
    override suspend fun clearOffline() = cache.clear()
    override fun offlineRemainingMillis(copy: ClientsOfflineCopy)=cache.remainingMillis(copy.epoch,copy.expiresElapsedMillis)

    override suspend fun list(query: ClientsQuery): ClientsResult<ClientPage<ClientListItem>> {
        cache.discardExpired()
        val ticket=cache.capture(query)
        val result=remote.list(query)
        when(result) {
            is ClientsResult.Data -> if(ticket!=null) cache.save(ticket,query,result.value)
            is ClientsResult.Failure -> {
                val error=result.error
                if(error.kind in setOf(NetworkError.Kind.UNAUTHORIZED,NetworkError.Kind.FORBIDDEN,
                        NetworkError.Kind.NOT_FOUND,NetworkError.Kind.INVALID_RESPONSE)) {
                    // A late response must not clear a newer context's copy.
                    if(ticket!=null && cache.capture(query)==ticket) cache.clear()
                } else if(ticket!=null && error.httpStatus==null &&
                    error.kind in setOf(NetworkError.Kind.CONNECTION,NetworkError.Kind.TIMEOUT)) {
                    val saved=cache.read(ticket,query)
                    if(saved!=null) return ClientsResult.Data(saved.page,
                        ClientsOfflineCopy(saved.savedAtUtcMillis,saved.expiresElapsedMillis,saved.ticket.epoch))
                }
            }
        }
        return result
    }
    override suspend fun detail(company: Long,client: Long)=remote.detail(company,client)
    override suspend fun contacts(company: Long,client: Long,page: Int)=remote.contacts(company,client,page)
    override suspend fun addresses(company: Long,client: Long,page: Int)=remote.addresses(company,client,page)
}
