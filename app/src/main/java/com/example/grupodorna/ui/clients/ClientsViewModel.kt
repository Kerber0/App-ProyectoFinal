package com.example.grupodorna.ui.clients

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.grupodorna.core.error.NetworkError
import com.example.grupodorna.domain.model.ClientsQuery
import com.example.grupodorna.domain.model.ClientsResult
import com.example.grupodorna.domain.model.CompanySession
import com.example.grupodorna.domain.repository.ClientsRepository
import com.example.grupodorna.domain.repository.SessionAuthorizationClock
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

data class ClientsUiState(val context: CompanySession? = null,
    val list: ClientsListState = ClientsListState(status = ClientsStatus.DENIED),
    val selected: Long? = null, val detail: ClientDetailState = ClientDetailState())

@HiltViewModel
class ClientsViewModel @Inject constructor(private val repository: ClientsRepository,
    private val refreshClock: SessionAuthorizationClock = SessionAuthorizationClock { System.nanoTime()/1_000_000 }) : ViewModel() {
    private val state = MutableStateFlow(ClientsUiState())
    val uiState = state.asStateFlow()
    private var generation = 0L
    private var listJob: Job? = null
    private var detailJob: Job? = null
    private var contactsJob: Job? = null
    private var addressesJob: Job? = null
    private var searchJob: Job? = null
    private var listVersion = 0L
    private var detailVersion = 0L
    private var contextJob: Job? = null
    private var expiryJob: Job? = null
    private var limitedAtMillis: Long? = null
    private var retryWaitMillis = 0L
    private var ageJob: Job? = null
    private var retryJob: Job? = null
    private var completedElapsedMillis: Long? = null
    private var activeQuery: ClientsQuery? = null
    private var activeGeneration = -1L
    private var activeListVersion = -1L
    private fun retryRemaining()=limitedAtMillis?.let { (retryWaitMillis-(refreshClock.elapsedMillis()-it).coerceAtLeast(0)).coerceAtLeast(0) } ?: 0
    private fun throttled()=retryRemaining()>0

    fun setContext(company: CompanySession?, authenticated: Boolean) {
        val next = company?.takeIf { authenticated && it.canRead("EMPRESA") && it.canRead("CLIENTES") }
        if (state.value.context == next) return
        repository.revokeOffline()
        contextJob?.cancel(); expiryJob?.cancel()
        ageJob?.cancel(); retryJob?.cancel(); completedElapsedMillis=null; activeQuery=null
        generation++; listVersion++; detailVersion++
        listJob?.cancel(); detailJob?.cancel(); contactsJob?.cancel(); addressesJob?.cancel(); searchJob?.cancel()
        state.value = ClientsUiState(context = next,
            list = ClientsListState(status = if (next == null) ClientsStatus.DENIED else ClientsStatus.PENDING))
        contextJob=viewModelScope.launch { repository.authorizeOnlineContext(next) }
    }

    fun activate() { if (state.value.list.status == ClientsStatus.PENDING) reload() }
    fun query(value: String) {
        if(state.value.list.offline!=null || throttled()) return
        if (state.value.context == null || value.length > 100 || value == state.value.list.query) return
        listVersion++; listJob?.cancel(); searchJob?.cancel()
        state.value = state.value.copy(list = state.value.list.copy(query = value, page = 0,
            rows = emptyList(), hasNext = false, status = ClientsStatus.LOADING, isSearchPending = true,
            refresh=ClientsRefreshState(ClientsRefreshPhase.RUNNING)))
        ageJob?.cancel(); completedElapsedMillis=null
        searchJob = viewModelScope.launch { delay(350); loadList() }
    }
    fun order(value: ClientsOrder) {
        if(state.value.list.offline!=null || throttled()) return
        if (state.value.context == null || value == state.value.list.order) return
        listVersion++; listJob?.cancel()
        state.value = state.value.copy(list = state.value.list.copy(order = value, page = 0))
        reload()
    }
    fun page(value: Int) {
        if(state.value.list.offline!=null) return
        val current = state.value.list
        if (current.status !in setOf(ClientsStatus.DATA, ClientsStatus.EMPTY) || value !in 0..100000 ||
            value == current.page || (value > current.page && !current.hasNext)) return
        state.value = state.value.copy(list = current.copy(page = value)); reload()
    }
    fun reload() { searchJob?.cancel(); loadList() }
    private fun loadList() {
        val company = state.value.context ?: return
        if(throttled()) { showRetryWait(); return }
        val requested=ClientsQuery(company.company.id,state.value.list.page,state.value.list.query,state.value.list.order)
        if (listJob?.isActive == true && activeQuery==requested && activeGeneration==generation && activeListVersion==listVersion) return
        listJob?.cancel()
        activeQuery=requested; activeGeneration=generation
        val version = ++listVersion
        activeListVersion=version
        val contextVersion = generation
        val list = state.value.list.copy(isSearchPending = false)
        expiryJob?.cancel()
        ageJob?.cancel(); retryJob?.cancel(); completedElapsedMillis=null
        state.value = state.value.copy(list = list.copy(status = ClientsStatus.LOADING, rows = emptyList(), hasNext = false,
            offline=null,offlineUnavailable=false,refresh=ClientsRefreshState(ClientsRefreshPhase.RUNNING)))
        listJob = viewModelScope.launch {
            contextJob?.join()
            if(generation!=contextVersion || listVersion!=version) return@launch
            val result = safely { repository.list(requested) }
            if (generation != contextVersion || listVersion != version) return@launch
            when (result) {
                is ClientsResult.Data -> {
                    if(result.offline!=null && repository.offlineRemainingMillis(result.offline)<=0) {
                        repository.revokeOffline()
                        viewModelScope.launch { repository.clearOffline() }
                        state.value=state.value.copy(list=list.copy(status=ClientsStatus.ERROR,rows=emptyList(),hasNext=false,
                            offline=null,offlineUnavailable=true,refresh=ClientsRefreshState(ClientsRefreshPhase.EXPIRED))); return@launch
                    }
                    state.value = state.value.copy(list = list.copy(
                        status = if (result.value.items.isEmpty()) ClientsStatus.EMPTY else ClientsStatus.DATA,
                        rows = result.value.items, page = result.value.page, hasNext = result.value.hasNext,
                        offline=result.offline,offlineUnavailable=false,
                        refresh=if(result.offline!=null) ClientsRefreshState(ClientsRefreshPhase.COPY,result.offline.savedAtUtcMillis)
                            else ClientsRefreshState(ClientsRefreshPhase.ONLINE,System.currentTimeMillis())))
                    if(result.offline==null) {
                        completedElapsedMillis=refreshClock.elapsedMillis()
                        ageJob=viewModelScope.launch {
                            delay(CLIENTS_QUERY_AGE_MILLIS)
                            if(generation==contextVersion && listVersion==version) recheckRefresh()
                        }
                    }
                    if(result.offline!=null) expiryJob=viewModelScope.launch {
                        while(state.value.list.offline==result.offline) {
                            val remaining=repository.offlineRemainingMillis(result.offline)
                            if(remaining<=0) { recheckOffline(); break }
                            delay(remaining)
                        }
                    }
                }
                is ClientsResult.Failure -> {
                    if(result.error.kind==NetworkError.Kind.RATE_LIMITED) {
                        limitedAtMillis=refreshClock.elapsedMillis()
                        retryWaitMillis=TimeUnit.SECONDS.toMillis((result.error.retryAfterSeconds ?: 1).coerceAtLeast(1))
                    }
                    if (restrict(result.error, wholeModule = true)) {
                        state.value=state.value.copy(list=state.value.list.copy(refresh=ClientsRefreshState(ClientsRefreshPhase.FAILED,error=result.error.kind)))
                        return@launch
                    }
                    state.value = state.value.copy(list = list.copy(status = status(result.error), rows = emptyList(), hasNext = false,
                        offline=null,offlineUnavailable=result.error.httpStatus==null && result.error.kind in
                            setOf(NetworkError.Kind.CONNECTION,NetworkError.Kind.TIMEOUT),
                        refresh=ClientsRefreshState(ClientsRefreshPhase.FAILED,error=result.error.kind)))
                    if(result.error.kind==NetworkError.Kind.RATE_LIMITED) showRetryWait()
                }
            }
        }
    }
    fun cancelRefresh() {
        if(state.value.list.status!=ClientsStatus.LOADING) return
        listVersion++; listJob?.cancel(); searchJob?.cancel(); ageJob?.cancel(); expiryJob?.cancel()
        activeQuery=null; completedElapsedMillis=null
        state.value=state.value.copy(list=state.value.list.copy(status=ClientsStatus.ERROR,rows=emptyList(),hasNext=false,
            isSearchPending=false,offline=null,offlineUnavailable=false,refresh=ClientsRefreshState(ClientsRefreshPhase.CANCELLED)))
    }
    private fun showRetryWait() {
        retryJob?.cancel()
        val expected=generation
        state.value=state.value.copy(list=state.value.list.copy(status=ClientsStatus.ERROR,rows=emptyList(),hasNext=false,
            offline=null,refresh=ClientsRefreshState(ClientsRefreshPhase.WAITING,error=NetworkError.Kind.RATE_LIMITED,
                retryAfterSeconds=(retryRemaining()/1000)+(if(retryRemaining()%1000>0) 1 else 0))))
        retryJob=viewModelScope.launch {
            while(generation==expected && state.value.list.refresh.phase==ClientsRefreshPhase.WAITING) {
                val remaining=retryRemaining()
                if(remaining<=0) {
                    state.value=state.value.copy(list=state.value.list.copy(refresh=ClientsRefreshState(ClientsRefreshPhase.FAILED,
                        error=NetworkError.Kind.RATE_LIMITED)))
                    break
                }
                state.value=state.value.copy(list=state.value.list.copy(refresh=state.value.list.refresh.copy(
                    retryAfterSeconds=remaining/1000+(if(remaining%1000>0) 1 else 0))))
                delay(minOf(remaining,1000))
            }
        }
    }
    fun open(client: Long) {
        if(state.value.list.offline!=null) return
        if (state.value.context == null || state.value.list.status != ClientsStatus.DATA ||
            state.value.list.rows.none { it.id == client }) return
        if (state.value.selected == client) return
        detailVersion++; detailJob?.cancel(); contactsJob?.cancel(); addressesJob?.cancel()
        state.value = state.value.copy(selected = client, detail = ClientDetailState()); reloadDetail()
    }
    fun back(): Boolean {
        if (state.value.selected == null) return false
        detailVersion++; detailJob?.cancel(); contactsJob?.cancel(); addressesJob?.cancel()
        state.value = state.value.copy(selected = null, detail = ClientDetailState())
        return true
    }
    fun reloadDetail() {
        val company = state.value.context ?: return
        val client = state.value.selected ?: return
        if (detailJob?.isActive == true && state.value.detail.status == ClientsStatus.LOADING) return
        detailVersion++; val version = detailVersion; val contextVersion = generation
        detailJob?.cancel(); contactsJob?.cancel(); addressesJob?.cancel()
        state.value = state.value.copy(detail = ClientDetailState(status = ClientsStatus.LOADING))
        detailJob = viewModelScope.launch {
            val result = safely { repository.detail(company.company.id, client) }
            if (contextVersion != generation || version != detailVersion) return@launch
            when (result) {
                is ClientsResult.Data -> {
                    if (result.value.id != client) {
                        state.value = state.value.copy(detail = ClientDetailState(status = ClientsStatus.ERROR)); return@launch
                    }
                    state.value = state.value.copy(detail = ClientDetailState(status = ClientsStatus.DATA, detail = result.value))
                    contacts(0); addresses(0)
                }
                is ClientsResult.Failure -> {
                    if (restrict(result.error, wholeModule = false)) return@launch
                    state.value = state.value.copy(detail = ClientDetailState(status = status(result.error)))
                }
            }
        }
    }
    fun contacts(page: Int = state.value.detail.contactsPage) = related(page, true)
    fun addresses(page: Int = state.value.detail.addressesPage) = related(page, false)
    private fun related(page: Int, contacts: Boolean) {
        val company = state.value.context ?: return
        val client = state.value.selected ?: return
        val detail = state.value.detail
        if (detail.status != ClientsStatus.DATA || page !in 0..100000) return
        val oldJob = if (contacts) contactsJob else addressesJob
        if (oldJob?.isActive == true) return
        val previousPage = if (contacts) detail.contactsPage else detail.addressesPage
        val hasNext = if (contacts) detail.contactsHasNext else detail.addressesHasNext
        if (page > previousPage && !hasNext) return
        val contextVersion = generation; val version = detailVersion
        state.value = state.value.copy(detail = if (contacts) detail.copy(contactsStatus = ClientsStatus.LOADING,
            contacts = emptyList(), contactsPage = page, contactsHasNext = false)
            else detail.copy(addressesStatus = ClientsStatus.LOADING, addresses = emptyList(), addressesPage = page, addressesHasNext = false))
        val job = viewModelScope.launch {
            if (contacts) {
                val result = safely { repository.contacts(company.company.id, client, page) }
                if (contextVersion != generation || version != detailVersion) return@launch
                val current = state.value.detail
                when (result) {
                    is ClientsResult.Data -> state.value = state.value.copy(detail = current.copy(
                        contactsStatus = if (result.value.items.isEmpty()) ClientsStatus.EMPTY else ClientsStatus.DATA,
                        contacts = result.value.items, contactsPage = result.value.page, contactsHasNext = result.value.hasNext))
                    is ClientsResult.Failure -> if (!restrict(result.error, false))
                        state.value = state.value.copy(detail = current.copy(contactsStatus = status(result.error)))
                }
            } else {
                val result = safely { repository.addresses(company.company.id, client, page) }
                if (contextVersion != generation || version != detailVersion) return@launch
                val current = state.value.detail
                when (result) {
                    is ClientsResult.Data -> state.value = state.value.copy(detail = current.copy(
                        addressesStatus = if (result.value.items.isEmpty()) ClientsStatus.EMPTY else ClientsStatus.DATA,
                        addresses = result.value.items, addressesPage = result.value.page, addressesHasNext = result.value.hasNext))
                    is ClientsResult.Failure -> if (!restrict(result.error, false))
                        state.value = state.value.copy(detail = current.copy(addressesStatus = status(result.error)))
                }
            }
        }
        if (contacts) contactsJob = job else addressesJob = job
    }
    private fun restrict(error: NetworkError, wholeModule: Boolean): Boolean {
        if(error.kind in setOf(NetworkError.Kind.UNAUTHORIZED,NetworkError.Kind.FORBIDDEN,NetworkError.Kind.NOT_FOUND)) {
            repository.revokeOffline()
            viewModelScope.launch { repository.clearOffline() }
            expiryJob?.cancel()
        }
        if (error.kind == NetworkError.Kind.UNAUTHORIZED ||
            (wholeModule && error.kind in setOf(NetworkError.Kind.FORBIDDEN, NetworkError.Kind.NOT_FOUND))) {
            generation++; detailVersion++; listVersion++
            contactsJob?.cancel(); addressesJob?.cancel(); detailJob?.cancel(); searchJob?.cancel()
            state.value = ClientsUiState(context = state.value.context)
            return true
        }
        return false
    }
    private fun status(error: NetworkError) = when (error.kind) {
        NetworkError.Kind.FORBIDDEN, NetworkError.Kind.NOT_FOUND, NetworkError.Kind.UNAUTHORIZED -> ClientsStatus.DENIED
        NetworkError.Kind.NOT_CONFIGURED -> ClientsStatus.PENDING
        else -> ClientsStatus.ERROR
    }
    fun recheckOffline() {
        val copy=state.value.list.offline ?: return
        if(repository.offlineRemainingMillis(copy)>0) return
        state.value=state.value.copy(selected=null,detail=ClientDetailState(),list=state.value.list.copy(
            status=ClientsStatus.ERROR,rows=emptyList(),hasNext=false,offline=null,offlineUnavailable=true,
            refresh=ClientsRefreshState(ClientsRefreshPhase.EXPIRED)))
        repository.revokeOffline()
        viewModelScope.launch { repository.clearOffline() }
    }
    fun recheckRefresh() {
        recheckOffline()
        val completed=completedElapsedMillis ?: return
        if(state.value.list.refresh.phase==ClientsRefreshPhase.ONLINE &&
            refreshClock.elapsedMillis()-completed>=CLIENTS_QUERY_AGE_MILLIS)
            state.value=state.value.copy(list=state.value.list.copy(refresh=state.value.list.refresh.copy(phase=ClientsRefreshPhase.STALE)))
    }
    private suspend fun <T> safely(block: suspend () -> ClientsResult<T>): ClientsResult<T> = try { block() }
        catch (cancelled: CancellationException) { throw cancelled }
        catch (_: Exception) { ClientsResult.Failure(NetworkError(NetworkError.Kind.UNEXPECTED)) }
}
