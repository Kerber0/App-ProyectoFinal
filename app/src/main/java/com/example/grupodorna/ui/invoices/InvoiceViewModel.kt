package com.example.grupodorna.ui.invoices

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.grupodorna.core.error.NetworkError
import com.example.grupodorna.core.network.ApiResult
import com.example.grupodorna.core.ui.components.DirectoryStatus
import com.example.grupodorna.domain.model.*
import com.example.grupodorna.domain.repository.InvoicesRepository
import com.example.grupodorna.domain.repository.WorksRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

data class InvoiceUiState(val context: CompanySession? = null,
    val list: InvoicesState = InvoicesState(status = DirectoryStatus.DENIED),
    val selected: Long? = null, val detail: InvoiceDetailState = InvoiceDetailState(),
    val externalTarget: Boolean = false, val reportTarget: Boolean = false,
    val appliedState: String = "", val appliedThird: Long? = null, val appliedWork: Long? = null, val appliedFrom: String = "", val appliedUntil: String = "")

@HiltViewModel
class InvoiceViewModel constructor(
    private val repository: InvoicesRepository
) : ViewModel() {
    private var worksRepository: WorksRepository? = null

    @Inject
    constructor(
        repository: InvoicesRepository,
        worksRepository: WorksRepository
    ) : this(repository) {
        this.worksRepository = worksRepository
    }

    private var optionsJob: Job? = null
    private val state = MutableStateFlow(InvoiceUiState())
    val uiState = state.asStateFlow()
    private var epoch = 0L
    private var listVersion = 0L
    private var detailVersion = 0L
    private var linesVersion = 0L
    private var listJob: Job? = null
    private var detailJob: Job? = null
    private var linesJob: Job? = null
    private var balanceJob: Job? = null
    private var balanceVersion = 0L
    private var debounce: Job? = null

    fun setContext(company: CompanySession?, authenticated: Boolean) {
        val next = company?.takeIf { authenticated && it.invoiceTypes().isNotEmpty() }
        val previous = state.value
        if (previous.context == next) return
        invalidate()
        state.value = InvoiceUiState(context = next, list = InvoicesState(
            type = next?.invoiceTypes()?.firstOrNull() ?: InvoiceType.CLIENTE,
            status = if (next == null) DirectoryStatus.DENIED else DirectoryStatus.PENDING))
        if (next != null && next.canRead("OBRAS")) loadWorkOptions(next, epoch)
    }
    private fun loadWorkOptions(context: CompanySession, expectedEpoch: Long) {
        val worksRepo = worksRepository ?: return
        optionsJob?.cancel()
        optionsJob = viewModelScope.launch {
            val result = safely { worksRepo.list(WorksQuery(context.company.id, page = 0)) }
            if (expectedEpoch != epoch || state.value.context != context) return@launch
            if (result is ApiResult.Success) {
                val options = result.data.items.map { it.id to it.title }
                state.value = state.value.copy(list = state.value.list.copy(workOptions = options))
            }
        }
    }
    fun type(value: InvoiceType) {
        val context = state.value.context ?: return
        if (value !in context.invoiceTypes() || value == state.value.list.type) return
        invalidate()
        state.value = InvoiceUiState(context = context, list = InvoicesState(type = value))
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
    fun order(value: InvoiceOrder) {
        if (state.value.context == null || value == state.value.list.order) return
        listVersion++; listJob?.cancel()
        state.value = state.value.copy(list = state.value.list.copy(order = value, page = 0)); reload()
    }
    fun stateFilter(value: String) = editFilters { it.copy(stateFilter = value) }
    fun thirdFilter(value: String) = editFilters { it.copy(thirdFilter = value) }
    fun workFilter(value: String) = editFilters { it.copy(workFilter = value) }
    fun from(value: String) = editFilters { it.copy(from = value) }
    fun until(value: String) = editFilters { it.copy(until = value) }
    private fun editFilters(edit: (InvoicesState) -> InvoicesState) {
        if (state.value.context == null) return
        val current = state.value
        val draft = edit(current.list)
        val pending = draft.stateFilter != current.appliedState || !validDocumentId(draft.thirdFilter) || !validDocumentId(draft.workFilter) || draft.thirdFilter.toLongOrNull() != current.appliedThird || draft.workFilter.toLongOrNull() != current.appliedWork || draft.from != current.appliedFrom || draft.until != current.appliedUntil
        state.value = current.copy(list = draft.copy(filtersPending = pending))
    }
    fun applyFilters() {
        if (state.value.context == null) return
        val list = state.value.list
        if (list.stateFilter.length > 300 || !validDocumentId(list.thirdFilter) || !validDocumentId(list.workFilter) || (list.type == InvoiceType.PROVEEDOR && list.workFilter.isNotEmpty()) || !validDocumentRange(list.from, list.until)) return
        listVersion++; listJob?.cancel()
        state.value = state.value.copy(appliedState = list.stateFilter, appliedThird = list.thirdFilter.toLongOrNull(),
            appliedWork = list.workFilter.toLongOrNull(), appliedFrom = list.from, appliedUntil = list.until,
            list = list.copy(page = 0, filtersPending = false)); reload()
    }
    fun clearFilters() {
        if (state.value.context == null) return
        state.value = state.value.copy(list = state.value.list.copy(stateFilter = "", thirdFilter = "", workFilter = "", from = "", until = "")); applyFilters()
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
        val query = InvoiceQuery(context.company.id, current.list.type, current.list.page, current.list.query, current.list.order.sortKey,
            current.appliedState, current.appliedThird, current.appliedWork, current.appliedFrom, current.appliedUntil)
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
        cancelDetail(); state.value = state.value.copy(selected = id, detail = InvoiceDetailState()); reloadDetail()
    }
    fun openExternal(type: InvoiceType, id: Long): Boolean {
        val context = state.value.context ?: return false
        if (id <= 0 || type !in context.invoiceTypes()) return false
        invalidate()
        state.value = InvoiceUiState(context = context,
            list = InvoicesState(type = type, status = DirectoryStatus.PENDING),
            selected = id, detail = InvoiceDetailState(), externalTarget = true)
        reloadDetail()
        return true
    }
    fun openReport(target: ReportDrilldown): Boolean {
        val context = state.value.context ?: return false
        val type = when (target.source) {
            ReportDocumentSource.CLIENT_INVOICES, ReportDocumentSource.CLIENT_BALANCES -> InvoiceType.CLIENTE
            ReportDocumentSource.SUPPLIER_INVOICES, ReportDocumentSource.SUPPLIER_BALANCES -> InvoiceType.PROVEEDOR
            else -> return false
        }
        if (!target.isValid() || target.companyId != context.company.id || type !in context.invoiceTypes()) return false
        invalidate()
        val filters = InvoicesState(type = type, from = target.from, until = target.until,
            status = DirectoryStatus.PENDING)
        state.value = InvoiceUiState(context = context, list = filters, reportTarget = true,
            appliedFrom = target.from, appliedUntil = target.until)
        activate()
        return true
    }
    fun shouldReturnToOrigin() = state.value.externalTarget ||
        (state.value.reportTarget && state.value.selected == null)
    fun back(): Boolean {
        if (state.value.selected == null) {
            if (!state.value.reportTarget) return false
            val context = state.value.context
            invalidate(); state.value = InvoiceUiState(context = context, list = InvoicesState(
                type = context?.invoiceTypes()?.firstOrNull() ?: InvoiceType.CLIENTE,
                status = if (context == null) DirectoryStatus.DENIED else DirectoryStatus.PENDING))
            return true
        }
        cancelDetail(); state.value = state.value.copy(selected = null, detail = InvoiceDetailState(), externalTarget = false)
        activate(); return true
    }
    fun reloadDetail() {
        val context = state.value.context ?: return
        val id = state.value.selected ?: return
        val type = state.value.list.type
        if (detailJob?.isActive == true && state.value.detail.status == DirectoryStatus.LOADING) return
        cancelDetail(); val version = detailVersion; val generation = epoch
        state.value = state.value.copy(detail = InvoiceDetailState(status = DirectoryStatus.LOADING))
        detailJob = viewModelScope.launch {
            val result = safely { repository.detail(context.company.id, type, id) }
            if (generation != epoch || version != detailVersion) return@launch
            when (result) {
                is ApiResult.Success -> {
                    if (result.data.summary.id != id || result.data.summary.type != type ||
                        result.data.summary.companyId != context.company.id) {
                        state.value = state.value.copy(detail = InvoiceDetailState(status = DirectoryStatus.ERROR)); return@launch
                    }
                    state.value = state.value.copy(detail = InvoiceDetailState(DirectoryStatus.DATA, result.data)); lines(0); balance()
                }
                is ApiResult.Failure -> if (!restrict(result.error, false)) state.value = state.value.copy(
                    detail = InvoiceDetailState(status = status(result.error)),
                    list = if (result.error.kind in setOf(NetworkError.Kind.FORBIDDEN, NetworkError.Kind.NOT_FOUND))
                        state.value.list.copy(status = DirectoryStatus.PENDING, rows = emptyList(), hasNext = false) else state.value.list)
                ApiResult.NoContent -> state.value = state.value.copy(detail = InvoiceDetailState(status = DirectoryStatus.ERROR))
            }
        }
    }
    fun lines(page: Int = state.value.detail.lines.page) {
        val current = state.value
        val context = current.context ?: return
        val id = current.selected ?: return
        val old = current.detail.lines
        if (current.detail.status != DirectoryStatus.DATA || page !in 0..100000 || linesJob?.isActive == true ||
            (page > old.page && !old.hasNext)) return
        val generation = epoch; val detailRequest = detailVersion; val version = ++linesVersion
        state.value = current.copy(detail = current.detail.copy(lines = InvoiceLinesState(DirectoryStatus.LOADING, page = page)))
        linesJob = viewModelScope.launch {
            val result = safely { repository.lines(context.company.id, current.list.type, id, page) }
            if (generation != epoch || detailRequest != detailVersion || version != linesVersion) return@launch
            when (result) {
                is ApiResult.Success -> state.value = state.value.copy(detail = state.value.detail.copy(lines = InvoiceLinesState(
                    if (result.data.items.isEmpty()) DirectoryStatus.EMPTY else DirectoryStatus.DATA,
                    result.data.items, result.data.page, result.data.hasNext)))
                is ApiResult.Failure -> if (!restrict(result.error, false)) state.value = state.value.copy(
                    detail = state.value.detail.copy(lines = InvoiceLinesState(status(result.error), page = page)))
                ApiResult.NoContent -> state.value = state.value.copy(detail = state.value.detail.copy(lines = InvoiceLinesState(DirectoryStatus.ERROR, page = page)))
            }
        }
    }
    fun balance() {
        val current = state.value
        val context = current.context ?: return
        val id = current.selected ?: return
        if (current.detail.status != DirectoryStatus.DATA) return
        if (!context.canReadInvoiceBalance(current.list.type)) {
            state.value = current.copy(detail = current.detail.copy(balanceStatus = DirectoryStatus.DENIED, balance = null)); return
        }
        if (balanceJob?.isActive == true) return
        val generation = epoch; val detailRequest = detailVersion; val version = ++balanceVersion
        state.value = current.copy(detail = current.detail.copy(balanceStatus = DirectoryStatus.LOADING, balance = null))
        balanceJob = viewModelScope.launch {
            val result = safely { repository.balance(context.company.id, current.list.type, id) }
            if (generation != epoch || detailRequest != detailVersion || version != balanceVersion) return@launch
            when (result) {
                is ApiResult.Success -> {
                    val coherent = result.data.invoiceId == id && result.data.type == current.list.type
                    state.value = state.value.copy(detail = state.value.detail.copy(
                        balanceStatus = if (coherent) DirectoryStatus.DATA else DirectoryStatus.ERROR,
                        balance = result.data.takeIf { coherent }))
                }
                is ApiResult.Failure -> if (!restrict(result.error, false)) state.value = state.value.copy(
                    detail = state.value.detail.copy(balanceStatus = status(result.error), balance = null))
                ApiResult.NoContent -> state.value = state.value.copy(detail = state.value.detail.copy(balanceStatus = DirectoryStatus.ERROR, balance = null))
            }
        }
    }
    private fun restrict(error: NetworkError, whole: Boolean): Boolean {
        if (error.kind == NetworkError.Kind.UNAUTHORIZED || (whole && error.kind in setOf(NetworkError.Kind.FORBIDDEN, NetworkError.Kind.NOT_FOUND))) {
            invalidate(); state.value = InvoiceUiState(context = state.value.context); return true
        }
        return false
    }
    private fun cancelDetail() { detailVersion++; linesVersion++; balanceVersion++; detailJob?.cancel(); linesJob?.cancel(); balanceJob?.cancel(); detailJob = null; linesJob = null; balanceJob = null }
    private fun invalidate() { epoch++; listVersion++; listJob?.cancel(); debounce?.cancel(); optionsJob?.cancel(); optionsJob = null; cancelDetail() }
    private fun status(error: NetworkError) = when (error.kind) {
        NetworkError.Kind.UNAUTHORIZED, NetworkError.Kind.FORBIDDEN, NetworkError.Kind.NOT_FOUND -> DirectoryStatus.DENIED
        NetworkError.Kind.NOT_CONFIGURED -> DirectoryStatus.PENDING
        else -> DirectoryStatus.ERROR
    }
    private suspend fun <T> safely(block: suspend () -> ApiResult<T>): ApiResult<T> = try { block() }
        catch (cancelled: CancellationException) { throw cancelled }
        catch (_: Exception) { ApiResult.Failure(NetworkError(NetworkError.Kind.UNEXPECTED)) }
}

internal val InvoiceOrder.sortKey: String get() = when (this) {
    InvoiceOrder.ID_ASC -> "id,asc"; InvoiceOrder.ID_DESC -> "id,desc"
    InvoiceOrder.NUMBER_ASC -> "numero,asc"; InvoiceOrder.NUMBER_DESC -> "numero,desc"
    InvoiceOrder.DATE_ASC -> "fecha,asc"; InvoiceOrder.DATE_DESC -> "fecha,desc"
}
