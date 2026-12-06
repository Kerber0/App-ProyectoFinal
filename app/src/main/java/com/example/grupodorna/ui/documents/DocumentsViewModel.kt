package com.example.grupodorna.ui.documents

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.grupodorna.core.error.NetworkError
import com.example.grupodorna.core.network.ApiResult
import com.example.grupodorna.core.ui.components.DirectoryStatus
import com.example.grupodorna.domain.model.*
import com.example.grupodorna.domain.repository.*
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

data class DocumentsUiState(val session: CompanySession? = null, val source: DocumentSource? = null,
    val resource: String = "", val context: DocumentContext? = null, val list: DocumentsState = DocumentsState(),
    val message: DocumentOpenResult? = null, val externalWork: Boolean = false)

@HiltViewModel
class DocumentsViewModel @Inject constructor(private val repository: DocumentsRepository, private val files: DocumentFiles) : ViewModel() {
    private val state = MutableStateFlow(DocumentsUiState())
    val uiState = state.asStateFlow()
    @Volatile private var version = 0L
    private var listJob: Job? = null; private var transferJob: Job? = null; private var debounce: Job? = null
    private val downloads = mutableMapOf<Long, CachedDocument>()
    private var retryAt = 0L
    private var activeQuery: DocumentQuery? = null
    private fun invalidate() {
        version++; listJob?.cancel(); transferJob?.cancel(); debounce?.cancel()
        listJob = null; transferJob = null; debounce = null; activeQuery = null; downloads.clear(); files.clear()
    }
    fun setContext(company: CompanySession?, authenticated: Boolean) {
        val next = company?.takeIf { authenticated && it.documentSources().isNotEmpty() }
        if (next == state.value.session) return
        invalidate()
        state.value = DocumentsUiState(next, next?.documentSources()?.firstOrNull())
    }
    fun source(value: DocumentSource) {
        if (value !in (state.value.session?.documentSources() ?: emptySet()) || value == state.value.source) return
        invalidate(); state.value = state.value.copy(source = value, resource = "", context = null, list = DocumentsState(), message = null)
    }
    fun resource(value: String) { if (state.value.session != null && value.length <= 19) state.value = state.value.copy(resource = value) }
    fun apply() {
        val current = state.value; val session = current.session ?: return; val source = current.source ?: return
        if (!Regex("[0-9]+").matches(current.resource)) return
        val id = current.resource.toLongOrNull() ?: return
        val context = DocumentContext(session.company.id, source, id)
        if (!context.isValid()) return
        if (context == current.context && listJob?.isActive == true) return
        invalidate()
        state.value = current.copy(context = context, list = DocumentsState())
        load()
    }
    fun openWork(company: CompanySession?, authenticated: Boolean, workId: Long): Boolean {
        val session = company?.takeIf { authenticated && DocumentSource.WORK_DOCUMENTS in it.documentSources() }
            ?: return false
        val context = DocumentContext(session.company.id, DocumentSource.WORK_DOCUMENTS, workId)
        if (!context.isValid()) return false
        if (state.value.session != session) setContext(session, true)
        invalidate()
        state.value = DocumentsUiState(session, DocumentSource.WORK_DOCUMENTS, workId.toString(), context,
            DocumentsState(), externalWork = true)
        load()
        return true
    }
    fun isExternalWork() = state.value.externalWork
    fun back(): Boolean {
        if (!state.value.externalWork) return false
        leave(); return true
    }
    fun query(value: String) {
        val current = state.value
        if (current.context?.source != DocumentSource.WORK_DOCUMENTS || value.length > 100 || value == current.list.query) return
        invalidate(); state.value = current.copy(list = current.list.copy(query = value, rows = emptyList(), page = 0, hasNext = false,
            transfers = emptyMap(), status = DirectoryStatus.LOADING), message = null)
        debounce = viewModelScope.launch { delay(350); load() }
    }
    fun order(value: WorkDocumentOrder) {
        if (state.value.context?.source != DocumentSource.WORK_DOCUMENTS || value == state.value.list.order) return
        state.value = state.value.copy(list = state.value.list.copy(order = value, page = 0)); load()
    }
    fun page(value: Int) {
        val list = state.value.list
        if (value !in 0..100000 || value == list.page || list.status !in setOf(DirectoryStatus.DATA, DirectoryStatus.EMPTY) || value > list.page && !list.hasNext) return
        state.value = state.value.copy(list = list.copy(page = value)); load()
    }
    private fun canRetry() = nowMillis() >= retryAt
    private fun nowMillis() = System.nanoTime() / 1_000_000L
    private fun rate(error: NetworkError) {
        if (error.kind == NetworkError.Kind.RATE_LIMITED) {
            val now = nowMillis()
            val wait = (error.retryAfterSeconds ?: 1).coerceIn(1, (Long.MAX_VALUE - now) / 1000) * 1000
            retryAt = maxOf(retryAt, now + wait)
        }
    }
    fun load() {
        val current = state.value; val context = current.context ?: return
        if (current.session?.documentSources()?.contains(context.source) != true) return
        val query = DocumentQuery(context, current.list.page, current.list.query, current.list.order)
        if (listJob?.isActive == true && activeQuery == query) return
        if (!canRetry()) {
            invalidate(); state.value = current.copy(list = current.list.copy(status = DirectoryStatus.ERROR, rows = emptyList(), transfers = emptyMap(), hasNext = false),
                message = DocumentOpenResult.UNAVAILABLE); return
        }
        invalidate(); val request = version
        activeQuery = query
        state.value = current.copy(message = null, list = current.list.copy(status = DirectoryStatus.LOADING, rows = emptyList(), hasNext = false, transfers = emptyMap()))
        listJob = viewModelScope.launch {
            val result = safely { repository.list(query) }
            if (request != version) return@launch
            when (result) {
                is ApiResult.Success -> {
                    val page = result.data
                    val valid = page.page == current.list.page && page.items.all { it.matches(context) } && page.items.map { it.id }.distinct().size == page.items.size
                    state.value = state.value.copy(list = state.value.list.copy(status = if (!valid) DirectoryStatus.ERROR else if (page.items.isEmpty()) DirectoryStatus.EMPTY else DirectoryStatus.DATA,
                        rows = if (valid) page.items else emptyList(), hasNext = valid && page.hasNext && page.page < 100000))
                }
                is ApiResult.Failure -> failure(result.error)
                ApiResult.NoContent -> state.value = state.value.copy(list = state.value.list.copy(status = DirectoryStatus.ERROR))
            }
        }
    }
    private fun failure(error: NetworkError) {
        rate(error)
        if (error.kind in setOf(NetworkError.Kind.UNAUTHORIZED, NetworkError.Kind.FORBIDDEN, NetworkError.Kind.NOT_FOUND)) {
            invalidate(); state.value = state.value.copy(list = DocumentsState(status = DirectoryStatus.DENIED), message = null)
        } else state.value = state.value.copy(list = state.value.list.copy(status = if (error.kind == NetworkError.Kind.NOT_CONFIGURED)
            DirectoryStatus.PENDING else DirectoryStatus.ERROR, rows = emptyList(), transfers = emptyMap(), hasNext = false))
    }
    fun download(id: Long) = transfer(id, null)
    fun open(id: Long) = transfer(id, false)
    fun share(id: Long) = transfer(id, true)
    private fun transfer(id: Long, share: Boolean?) {
        val current = state.value; val session = current.session ?: return; val context = current.context ?: return
        val row = current.list.rows.singleOrNull { it.id == id } ?: return
        if (current.list.status != DirectoryStatus.DATA || context.source !in session.documentSources() || transferJob?.isActive == true || !canRetry()) return
        val access = DocumentAccess(session.user.id, context, id)
        val cached = downloads[id]
        if (share != null && (cached == null || cached.mime !in openableDocumentMimes)) return
        // Keep one private artifact at a time, avoiding orphaned grants on repeated downloads.
        if (share == null) { files.clear(); downloads.clear() }
        val request = version
        state.value = current.copy(message = null, list = current.list.copy(transfers =
            (if (share == null) emptyMap() else current.list.transfers) + (id to DocumentTransferStatus.DOWNLOADING)))
        transferJob = viewModelScope.launch {
            if (share == null) {
                val result = safely { repository.download(access, row) { version == request } }
                if (request != version) return@launch
                when (result) {
                    is ApiResult.Success -> if (result.data.access == access) {
                        downloads[id] = result.data; ready(id)
                    } else { files.clear(); transferError(id) }
                    is ApiResult.Failure -> transferFailure(id, result.error)
                    ApiResult.NoContent -> transferError(id)
                }
            } else {
                val result = safely { repository.metadata(access, row) }
                if (request != version) return@launch
                when (result) {
                    is ApiResult.Success -> if (cached != null && result.data.access == access && result.data.mime == cached.mime &&
                        result.data.sha256 == cached.sha256 && result.data.size == cached.size) {
                        ready(id)
                        state.value = state.value.copy(message = if (share) files.share(cached, access, true) else files.open(cached, access, true))
                    } else { files.clear(); downloads.clear(); transferError(id) }
                    is ApiResult.Failure -> transferFailure(id, result.error)
                    ApiResult.NoContent -> transferError(id)
                }
            }
        }
    }
    private fun ready(id: Long) { state.value = state.value.copy(list = state.value.list.copy(transfers = state.value.list.transfers + (id to DocumentTransferStatus.READY))) }
    private fun transferError(id: Long) { state.value = state.value.copy(list = state.value.list.copy(transfers = state.value.list.transfers + (id to DocumentTransferStatus.ERROR))) }
    private fun transferFailure(id: Long, error: NetworkError) {
        rate(error)
        if (error.kind in setOf(NetworkError.Kind.UNAUTHORIZED, NetworkError.Kind.FORBIDDEN, NetworkError.Kind.NOT_FOUND)) failure(error)
        else { files.clear(); downloads.clear(); transferError(id) }
    }
    fun leave() {
        invalidate(); state.value = state.value.copy(resource = "", context = null, list = DocumentsState(),
            message = null, externalWork = false)
    }
    override fun onCleared() { invalidate() }
    private suspend fun <T> safely(block: suspend () -> ApiResult<T>): ApiResult<T> = try { block() }
        catch (cancelled: CancellationException) { throw cancelled }
        catch (_: Exception) { ApiResult.Failure(NetworkError(NetworkError.Kind.UNEXPECTED)) }
}
