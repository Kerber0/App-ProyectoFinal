package com.example.grupodorna.data.local

import com.example.grupodorna.core.security.ClientsCacheCipher
import com.example.grupodorna.domain.model.*
import java.util.UUID
import java.util.concurrent.atomic.AtomicLong
import kotlinx.coroutines.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

internal interface ClientsCacheClock {
    fun elapsedMillis(): Long
    fun utcMillis(): Long
}

/** Capture before a GET; a new authorization can never rehabilitate an old request. */
internal data class ClientsCacheTicket(val userId: Long, val companyId: Long, val epoch: String, val generation: Long)
internal data class CachedClientsPage(val page: ClientPage<ClientListItem>, val savedAtUtcMillis: Long,
    val expiresElapsedMillis: Long, val ticket: ClientsCacheTicket)

@Serializable private data class StoredClient(val id: Long, val name: String?, val code: String?)
@Serializable private data class StoredClientsPage(val items: List<StoredClient>, val page: Int, val hasNext: Boolean)

/** All disk/crypto work is serialized on IO. Authorization must be confirmed online by its owner. */
internal class ClientsSnapshotCache(private val store: ClientsSnapshotStore, private val cipher: ClientsCacheCipher,
    private val clock: ClientsCacheClock) {
    private data class Authorization(val ticket: ClientsCacheTicket, val confirmedAt: Long)
    private val mutex=Mutex()
    private val generation=AtomicLong()
    @Volatile private var authorization: Authorization?=null
    @Volatile private var blocked=false
    private var lastElapsed=-1L
    private val json=Json

    @Synchronized private fun elapsedOrNull(): Long? {
        if(blocked) return null
        val now=clock.elapsedMillis()
        if(now<0 || now<lastElapsed) { blocked=true; revoke(); return null }
        lastElapsed=now
        return now
    }

    /** Immediate access revocation; call clear() as well to remove disk content and the key. */
    fun revoke(): Long { val next=generation.incrementAndGet(); authorization=null; return next }

    private fun eligible(query: ClientsQuery) = query.page==0 && query.query.isEmpty() && query.order==ClientsOrder.NAME_ASC
    private fun fresh(now: Long, then: Long) = now>=then && now-then<CLIENTS_CACHE_TTL
    private fun current(ticket: ClientsCacheTicket): Authorization? = authorization?.takeIf {
        !blocked && generation.get()==ticket.generation && it.ticket==ticket &&
            elapsedOrNull()?.let { now -> fresh(now,it.confirmedAt) }==true
    }

    /** Caller must have just confirmed this signed-in context and permissions online. Never call from Room. */
    suspend fun authorizeOnline(context: CompanySession): ClientsCacheTicket? {
        val expected=revoke()
        return try { withContext(Dispatchers.IO) { mutex.withLock {
            if(!purgeLocked() || blocked || generation.get()!=expected) return@withLock null
            if(context.user.id<=0 || context.company.id !in 1..Int.MAX_VALUE.toLong() ||
                !context.canRead("EMPRESA") || !context.canRead("CLIENTES")) return@withLock null
            val now=elapsedOrNull() ?: return@withLock null
            val confirmedAt=context.permissionsConfirmedElapsedMillis ?: return@withLock null
            if(confirmedAt<0 || !fresh(now,confirmedAt)) return@withLock null
            val ticket=ClientsCacheTicket(context.user.id,context.company.id,UUID.randomUUID().toString(),expected)
            authorization=Authorization(ticket,confirmedAt)
            // A concurrent synchronous revoke must remain effective, even during authorization commit.
            if(generation.get()!=expected) { authorization=null; null } else ticket
        } } } catch(cancelled: CancellationException) {
            withContext(NonCancellable+Dispatchers.IO) { mutex.withLock {
                if(generation.get()==expected) { revoke(); purgeLocked() }
            } }
            throw cancelled
        }
    }

    fun capture(query: ClientsQuery): ClientsCacheTicket? = authorization?.ticket?.takeIf {
        eligible(query) && query.companyId==it.companyId && current(it)!=null
    }

    fun remainingMillis(epoch: String, deadline: Long): Long {
        val auth=authorization ?: return 0
        if(auth.ticket.epoch!=epoch || current(auth.ticket)==null) return 0
        val now=elapsedOrNull() ?: return 0
        return (minOf(deadline,auth.confirmedAt+CLIENTS_CACHE_TTL)-now).coerceAtLeast(0)
    }

    suspend fun discardExpired() = withContext(Dispatchers.IO) { mutex.withLock {
        val auth=authorization
        if(blocked || (auth!=null && current(auth.ticket)==null)) {
            if(auth!=null && generation.get()==auth.ticket.generation) revoke()
            purgeLocked()
        }
    } }

    suspend fun clear() {
        val expected=revoke()
        purgeRevoked(expected)
    }

    suspend fun purgeRevoked(expected: Long) {
        withContext(NonCancellable+Dispatchers.IO) { mutex.withLock {
            if(generation.get()==expected) purgeLocked()
        } }
    }

    /** Returns false on unavailable storage; online data must remain usable independently. */
    suspend fun save(ticket: ClientsCacheTicket, query: ClientsQuery, page: ClientPage<ClientListItem>): Boolean =
        withContext(Dispatchers.IO) { mutex.withLock {
            if(!eligible(query) || query.companyId!=ticket.companyId || current(ticket)==null) return@withLock false
            try {
                require(valid(page))
                val payload=StoredClientsPage(page.items.map { StoredClient(it.id,it.name,it.code) },page.page,page.hasNext)
                val bytes=json.encodeToString(payload).toByteArray(Charsets.UTF_8)
                val record=try {
                    val metadata=ClientsCacheRecord(ticket.userId,ticket.companyId,ticket.epoch,CLIENTS_CACHE_RESOURCE,
                        clock.utcMillis(),requireNotNull(elapsedOrNull()),byteArrayOf())
                    metadata.copy(ciphertext=cipher.encrypt(bytes,metadata.authenticatedMetadata()))
                } finally { bytes.fill(0) }
                if(current(ticket)==null) { purgeLocked(); return@withLock false }
                store.replace(record)
                if(current(ticket)==null) { purgeLocked(); false } else true
            } catch(cancelled: CancellationException) {
                discardTicketLocked(ticket); throw cancelled
            } catch(_: Exception) { discardTicketLocked(ticket); false }
        } }

    suspend fun read(ticket: ClientsCacheTicket, query: ClientsQuery): CachedClientsPage? =
        withContext(Dispatchers.IO) { mutex.withLock {
            if(!eligible(query) || query.companyId!=ticket.companyId) return@withLock null
            val auth=current(ticket)
            if(auth==null) {
                if(blocked || authorization?.ticket==ticket) { revoke(); purgeLocked() }
                return@withLock null
            }
            try {
                val record=store.find(ticket.userId,ticket.companyId,ticket.epoch,CLIENTS_CACHE_RESOURCE) ?: return@withLock null
                require(record.userId==ticket.userId && record.companyId==ticket.companyId && record.contextEpoch==ticket.epoch &&
                    record.resourceVersion==CLIENTS_CACHE_RESOURCE &&
                    record.receivedElapsedMillis >= auth.confirmedAt &&
                    elapsedOrNull()?.let { fresh(it,record.receivedElapsedMillis) }==true)
                val bytes=cipher.decrypt(record.ciphertext,record.authenticatedMetadata())
                val payload=try { json.decodeFromString<StoredClientsPage>(bytes.toString(Charsets.UTF_8)) } finally { bytes.fill(0) }
                val page=ClientPage(payload.items.map { ClientListItem(it.id,it.name,it.code) },payload.page,payload.hasNext)
                require(valid(page))
                if(current(ticket)==null) { discardTicketLocked(ticket); return@withLock null }
                CachedClientsPage(page,record.savedAtUtcMillis,
                    minOf(auth.confirmedAt,record.receivedElapsedMillis)+CLIENTS_CACHE_TTL,ticket)
            } catch(cancelled: CancellationException) {
                discardTicketLocked(ticket); throw cancelled
            } catch(_: Exception) { discardTicketLocked(ticket); null }
        } }

    private fun valid(page: ClientPage<ClientListItem>): Boolean = page.page==0 && page.items.size<=20 &&
        page.items.map { it.id }.distinct().size==page.items.size && page.items.all {
            it.id in 1..Int.MAX_VALUE.toLong() && (it.name?.length ?: 0)<=CLIENTS_CACHE_MAX_BYTES &&
                (it.code?.length ?: 0)<=CLIENTS_CACHE_MAX_BYTES
        }

    private suspend fun discardTicketLocked(ticket: ClientsCacheTicket) {
        // A newer authorization may already be queued behind this operation's mutex.
        if(generation.get()==ticket.generation) revoke()
        purgeLocked()
    }

    /** Always try both operations. Any cleanup failure disables cache for this process. */
    private suspend fun purgeLocked(): Boolean = withContext(NonCancellable) {
        var success=true
        try { cipher.clearKey() } catch(_: Exception) { success=false }
        try { store.clear() } catch(_: Exception) { success=false }
        if(!success) { blocked=true; authorization=null }
        success
    }
}
