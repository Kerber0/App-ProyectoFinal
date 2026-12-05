package com.example.grupodorna.ui.deliverynotes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.grupodorna.core.error.NetworkError
import com.example.grupodorna.core.network.ApiResult
import com.example.grupodorna.core.ui.components.DirectoryStatus
import com.example.grupodorna.domain.model.*
import com.example.grupodorna.domain.repository.DeliveryNotesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

data class DeliveryUiState(val context: CompanySession? = null,
    val list: DeliveryNotesState = DeliveryNotesState(status = DirectoryStatus.DENIED),
    val selected: Long? = null, val detail: DeliveryDetailState = DeliveryDetailState(),
    val appliedState: String = "", val appliedThird: Long? = null, val appliedInvoice: Long? = null, val appliedFrom: String = "", val appliedUntil: String = "")

@HiltViewModel
class DeliveryViewModel @Inject constructor(private val repository: DeliveryNotesRepository) : ViewModel() {
    private val state = MutableStateFlow(DeliveryUiState())
    val uiState = state.asStateFlow()
    private var epoch = 0L
    private var listVersion = 0L
    private var detailVersion = 0L
    private var linesVersion = 0L
    private var listJob: Job? = null
    private var detailJob: Job? = null
    private var linesJob: Job? = null
    private var debounce: Job? = null

    fun setContext(company: CompanySession?, authenticated: Boolean) {
        val next = company?.takeIf { authenticated && it.deliveryTypes().isNotEmpty() }
        val previous = state.value
        if (previous.context == next) return
        invalidate()
        if (next != null && previous.context?.let { it.user == next.user && it.company == next.company } == true &&
            previous.list.type in next.deliveryTypes()) {
            state.value = previous.copy(context = next, detail = previous.detail.copy(lines = DeliveryLinesState()),
                list = if (previous.list.status == DirectoryStatus.LOADING) previous.list.copy(status = DirectoryStatus.PENDING,
                    rows = emptyList(), hasNext = false, isSearchPending = false) else previous.list)
            if (previous.selected != null) {
                if (previous.detail.status == DirectoryStatus.DATA) lines(0) else reloadDetail()
            }
            return
        }
        state.value = DeliveryUiState(context = next, list = DeliveryNotesState(
            type = next?.deliveryTypes()?.firstOrNull() ?: DeliveryType.CLIENTE,
            status = if (next == null) DirectoryStatus.DENIED else DirectoryStatus.PENDING))
    }
    fun type(value: DeliveryType) {
        val context = state.value.context ?: return
        if (value !in context.deliveryTypes() || value == state.value.list.type) return
        invalidate()
        state.value = DeliveryUiState(context = context, list = DeliveryNotesState(type = value))
        activate()
    }
    fun activate() { if (state.value.list.status == DirectoryStatus.PENDING) reload() }
    fun query(value: String) {
        if (state.value.context == null || value.length > 100 || value == state.value.list.query) return
        listVersion++; listJob?.cancel(); debounce?.cancel()
        state.value = state.value.copy(list = state.value.list.copy(query = value, page = 0, rows = emptyList(),
            hasNext = false, status = DirectoryStatus.LOADING, isSearchPending = true))
        debounce = viewModelScope.launch { delay(350); loadList() }
    }
    fun order(value: DeliveryOrder) {
        if (state.value.context == null || value == state.value.list.order) return
        listVersion++; listJob?.cancel()
        state.value = state.value.copy(list = state.value.list.copy(order = value, page = 0)); reload()
    }
    fun stateFilter(value: String) = editFilters { it.copy(stateFilter = value) }
    fun thirdFilter(value: String) = editFilters { it.copy(thirdFilter = value) }
    fun invoiceFilter(value: String) = editFilters { it.copy(invoiceFilter = value) }
    fun from(value: String) = editFilters { it.copy(from = value) }
    fun until(value: String) = editFilters { it.copy(until = value) }
    private fun editFilters(edit: (DeliveryNotesState) -> DeliveryNotesState) {
        if (state.value.context == null) return
        val current = state.value
        val draft = edit(current.list)
        val pending = draft.stateFilter != current.appliedState || !validDeliveryId(draft.thirdFilter) || !validDeliveryId(draft.invoiceFilter) || draft.thirdFilter.toLongOrNull() != current.appliedThird || draft.invoiceFilter.toLongOrNull() != current.appliedInvoice || draft.from != current.appliedFrom || draft.until != current.appliedUntil
        state.value = current.copy(list = draft.copy(filtersPending = pending))
    }
    fun applyFilters() {
        if (state.value.context == null) return
        val list = state.value.list
        if (list.stateFilter.length > 300 || !validDeliveryId(list.thirdFilter) || !validDeliveryId(list.invoiceFilter) || !validDeliveryRange(list.from, list.until)) return
        listVersion++; listJob?.cancel()
        state.value = state.value.copy(appliedState = list.stateFilter, appliedThird = list.thirdFilter.toLongOrNull(),
            appliedInvoice = list.invoiceFilter.toLongOrNull(), appliedFrom = list.from, appliedUntil = list.until,
            list = list.copy(page = 0, filtersPending = false)); reload()
    }
    fun clearFilters() {
        if (state.value.context == null) return
        state.value = state.value.copy(list = state.value.list.copy(stateFilter = "", thirdFilter = "", invoiceFilter = "", from = "", until = "")); applyFilters()
    }
    fun page(value: Int) {
        val list = state.value.list
        if (value !in 0..100000 || value == list.page || list.status !in setOf(DirectoryStatus.DATA, DirectoryStatus.EMPTY) ||
            (value > list.page && !list.hasNext)) return
        state.value = state.value.copy(list = list.copy(page = value)); reload()
    }
    fun reload() { debounce?.cancel(); loadList() }
    private fun loadList() {
        val current = state.value
        val context = current.context ?: return
        if (listJob?.isActive == true && current.list.status == DirectoryStatus.LOADING) return
        listJob?.cancel(); val version = ++listVersion; val generation = epoch
        val query = DeliveryQuery(context.company.id, current.list.type, current.list.page, current.list.query, current.list.order.sortKey,
            current.appliedState, current.appliedThird, current.appliedInvoice, current.appliedFrom, current.appliedUntil)
        state.value = current.copy(list = current.list.copy(status = DirectoryStatus.LOADING, rows = emptyList(),
            hasNext = false, isSearchPending = false))
        listJob = viewModelScope.launch {
            val result = safely { repository.list(query) }
            if (version != listVersion || generation != epoch) return@launch
            // Preserve a filter draft edited while this request was running.
            val list = state.value.list
            when (result) {
                is ApiResult.Success -> state.value = state.value.copy(list = list.copy(
                    status = if (result.data.items.isEmpty()) DirectoryStatus.EMPTY else DirectoryStatus.DATA,
                    rows = result.data.items, page = result.data.page, hasNext = result.data.hasNext))
                is ApiResult.Failure -> if (!restrict(result.error, true)) state.value = state.value.copy(
                    list = list.copy(status = status(result.error), rows = emptyList(), hasNext = false))
                ApiResult.NoContent -> state.value = state.value.copy(list = list.copy(status = DirectoryStatus.ERROR))
            }
        }
    }
    fun open(id: Long) {
        if (state.value.context == null || state.value.list.status != DirectoryStatus.DATA ||
            state.value.list.rows.none { it.id == id } || state.value.selected == id) return
        cancelDetail(); state.value = state.value.copy(selected = id, detail = DeliveryDetailState()); reloadDetail()
    }
    fun back(): Boolean {
        if (state.value.selected == null) return false
        cancelDetail(); state.value = state.value.copy(selected = null, detail = DeliveryDetailState()); activate(); return true
    }
    fun reloadDetail() {
        val context = state.value.context ?: return
        val id = state.value.selected ?: return
        val type = state.value.list.type
        if (detailJob?.isActive == true && state.value.detail.status == DirectoryStatus.LOADING) return
        cancelDetail(); val version = detailVersion; val generation = epoch
        state.value = state.value.copy(detail = DeliveryDetailState(status = DirectoryStatus.LOADING))
        detailJob = viewModelScope.launch {
            val result = safely { repository.detail(context.company.id, type, id) }
            if (generation != epoch || version != detailVersion) return@launch
            when (result) {
                is ApiResult.Success -> {
                    if (result.data.summary.id != id || result.data.summary.type != type) {
                        state.value = state.value.copy(detail = DeliveryDetailState(status = DirectoryStatus.ERROR)); return@launch
                    }
                    state.value = state.value.copy(detail = DeliveryDetailState(DirectoryStatus.DATA, result.data)); lines(0)
                }
                is ApiResult.Failure -> if (!restrict(result.error, false)) state.value = state.value.copy(
                    detail = DeliveryDetailState(status = status(result.error)),
                    list = if (result.error.kind in setOf(NetworkError.Kind.FORBIDDEN, NetworkError.Kind.NOT_FOUND))
                        state.value.list.copy(status = DirectoryStatus.PENDING, rows = emptyList(), hasNext = false) else state.value.list)
                ApiResult.NoContent -> state.value = state.value.copy(detail = DeliveryDetailState(status = DirectoryStatus.ERROR))
            }
        }
    }
    fun lines(page: Int = state.value.detail.lines.page) {
        val current = state.value
        val context = current.context ?: return
        val id = current.selected ?: return
        if (!context.canRead("ARTICULOS")) {
            state.value = current.copy(detail = current.detail.copy(lines = DeliveryLinesState(DirectoryStatus.DENIED))); return
        }
        val old = current.detail.lines
        if (current.detail.status != DirectoryStatus.DATA || page !in 0..100000 || linesJob?.isActive == true ||
            (page > old.page && !old.hasNext)) return
        val generation = epoch; val detailRequest = detailVersion; val version = ++linesVersion
        state.value = current.copy(detail = current.detail.copy(lines = DeliveryLinesState(DirectoryStatus.LOADING, page = page)))
        linesJob = viewModelScope.launch {
            val result = safely { repository.lines(context.company.id, current.list.type, id, page) }
            if (generation != epoch || detailRequest != detailVersion || version != linesVersion) return@launch
            when (result) {
                is ApiResult.Success -> state.value = state.value.copy(detail = state.value.detail.copy(lines = DeliveryLinesState(
                    if (result.data.items.isEmpty()) DirectoryStatus.EMPTY else DirectoryStatus.DATA,
                    result.data.items, result.data.page, result.data.hasNext)))
                is ApiResult.Failure -> if (!restrict(result.error, false)) state.value = state.value.copy(
                    detail = state.value.detail.copy(lines = DeliveryLinesState(status(result.error), page = page)))
                ApiResult.NoContent -> state.value = state.value.copy(detail = state.value.detail.copy(lines = DeliveryLinesState(DirectoryStatus.ERROR, page = page)))
            }
        }
    }
    private fun restrict(error: NetworkError, whole: Boolean): Boolean {
        if (error.kind == NetworkError.Kind.UNAUTHORIZED || (whole && error.kind in setOf(NetworkError.Kind.FORBIDDEN, NetworkError.Kind.NOT_FOUND))) {
            invalidate(); state.value = DeliveryUiState(context = state.value.context); return true
        }
        return false
    }
    private fun cancelDetail() { detailVersion++; linesVersion++; detailJob?.cancel(); linesJob?.cancel(); detailJob = null; linesJob = null }
    private fun invalidate() { epoch++; listVersion++; listJob?.cancel(); debounce?.cancel(); cancelDetail() }
    private fun status(error: NetworkError) = when (error.kind) {
        NetworkError.Kind.UNAUTHORIZED, NetworkError.Kind.FORBIDDEN, NetworkError.Kind.NOT_FOUND -> DirectoryStatus.DENIED
        NetworkError.Kind.NOT_CONFIGURED -> DirectoryStatus.PENDING
        else -> DirectoryStatus.ERROR
    }
    private suspend fun <T> safely(block: suspend () -> ApiResult<T>): ApiResult<T> = try { block() }
        catch (cancelled: CancellationException) { throw cancelled }
        catch (_: Exception) { ApiResult.Failure(NetworkError(NetworkError.Kind.UNEXPECTED)) }
}

internal val DeliveryOrder.sortKey: String get() = when (this) {
    DeliveryOrder.ID_ASC -> "id,asc"; DeliveryOrder.ID_DESC -> "id,desc"
    DeliveryOrder.NUMBER_ASC -> "numero,asc"; DeliveryOrder.NUMBER_DESC -> "numero,desc"
    DeliveryOrder.DATE_ASC -> "fecha,asc"; DeliveryOrder.DATE_DESC -> "fecha,desc"
}
