package com.example.grupodorna.ui.suppliers

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.grupodorna.core.error.NetworkError
import com.example.grupodorna.core.network.ApiResult
import com.example.grupodorna.domain.model.CompanySession
import com.example.grupodorna.domain.model.SuppliersQuery
import com.example.grupodorna.domain.repository.SuppliersRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

data class SuppliersUiState(val context: CompanySession? = null,
    val list: SuppliersListState = SuppliersListState(status = SuppliersStatus.DENIED),
    val selected: Long? = null, val detail: SupplierDetailState = SupplierDetailState())

@HiltViewModel
class SuppliersViewModel @Inject constructor(private val repository: SuppliersRepository) : ViewModel() {
    private val state = MutableStateFlow(SuppliersUiState())
    val uiState = state.asStateFlow()
    private var listJob: Job? = null
    private var detailJob: Job? = null
    private var contactsJob: Job? = null
    private var addressesJob: Job? = null
    private var debounce: Job? = null
    private var listVersion = 0L
    private var detailVersion = 0L

    fun setContext(company: CompanySession?, authenticated: Boolean) {
        val next = company?.takeIf { authenticated && it.canRead("EMPRESA") && it.canRead("PROVEEDORES") }
        if (state.value.context == next) return
        invalidate()
        state.value = SuppliersUiState(next, SuppliersListState(status =
            if (next == null) SuppliersStatus.DENIED else SuppliersStatus.PENDING))
    }
    fun activate() { if (state.value.list.status == SuppliersStatus.PENDING) reload() }
    fun query(value: String) {
        if (state.value.context == null || value.length > 100 || value == state.value.list.query) return
        listVersion++; listJob?.cancel(); debounce?.cancel()
        state.value = state.value.copy(list = state.value.list.copy(query = value, page = 0, rows = emptyList(),
            hasNext = false, status = SuppliersStatus.LOADING, isSearchPending = true))
        debounce = viewModelScope.launch { delay(350); loadList() }
    }
    fun order(value: SuppliersOrder) {
        if (state.value.context == null || value == state.value.list.order) return
        listVersion++; listJob?.cancel()
        state.value = state.value.copy(list = state.value.list.copy(order = value, page = 0)); reload()
    }
    fun page(value: Int) {
        val list = state.value.list
        if (value !in 0..100000 || value == list.page ||
            list.status !in setOf(SuppliersStatus.DATA, SuppliersStatus.EMPTY) || (value > list.page && !list.hasNext)) return
        state.value = state.value.copy(list = list.copy(page = value)); reload()
    }
    fun reload() { debounce?.cancel(); loadList() }
    private fun loadList() {
        val context = state.value.context ?: return
        if (listJob?.isActive == true && state.value.list.status == SuppliersStatus.LOADING) return
        listJob?.cancel(); val version = ++listVersion
        val list = state.value.list.copy(isSearchPending = false)
        state.value = state.value.copy(list = list.copy(status = SuppliersStatus.LOADING, rows = emptyList(), hasNext = false))
        listJob = viewModelScope.launch {
            val result = safely { repository.list(SuppliersQuery(context.company.id, list.page, list.query,
                list.order == SuppliersOrder.CODE_ASC)) }
            if (version != listVersion || state.value.context != context) return@launch
            when (result) {
                is ApiResult.Success -> state.value = state.value.copy(list = list.copy(
                    status = if (result.data.items.isEmpty()) SuppliersStatus.EMPTY else SuppliersStatus.DATA,
                    rows = result.data.items.map { SupplierListItem(it.id, it.name, it.code) },
                    page = result.data.page, hasNext = result.data.hasNext))
                is ApiResult.Failure -> if (!restrict(result.error, true)) state.value = state.value.copy(
                    list = list.copy(status = status(result.error), rows = emptyList(), hasNext = false))
                ApiResult.NoContent -> state.value = state.value.copy(list = list.copy(status = SuppliersStatus.ERROR,
                    rows = emptyList(), hasNext = false))
            }
        }
    }
    fun open(supplier: Long) {
        if (state.value.context == null || state.value.list.status != SuppliersStatus.DATA ||
            state.value.list.rows.none { it.id == supplier } || state.value.selected == supplier) return
        detailVersion++; detailJob?.cancel()
        state.value = state.value.copy(selected = supplier, detail = SupplierDetailState()); reloadDetail()
    }
    fun back(): Boolean {
        if (state.value.selected == null) return false
        detailVersion++; detailJob?.cancel()
        state.value = state.value.copy(selected = null, detail = SupplierDetailState()); return true
    }
    fun reloadDetail() {
        val context = state.value.context ?: return
        val supplier = state.value.selected ?: return
        if (detailJob?.isActive == true && state.value.detail.status == SuppliersStatus.LOADING) return
        detailJob?.cancel(); val version = ++detailVersion
        state.value = state.value.copy(detail = SupplierDetailState(status = SuppliersStatus.LOADING))
        detailJob = viewModelScope.launch {
            val result = safely { repository.detail(context.company.id, supplier) }
            if (version != detailVersion || state.value.context != context) return@launch
            when (result) {
                is ApiResult.Success -> state.value = state.value.copy(detail =
                    if (result.data.id == supplier) SupplierDetailState(SuppliersStatus.DATA, result.data)
                    else SupplierDetailState(status = SuppliersStatus.ERROR))
                is ApiResult.Failure -> if (!restrict(result.error, false)) state.value = state.value.copy(
                    detail = SupplierDetailState(status = status(result.error)))
                ApiResult.NoContent -> state.value = state.value.copy(detail = SupplierDetailState(status = SuppliersStatus.ERROR))
            }
            if (state.value.detail.status == SuppliersStatus.DATA) loadRelated(context.company.id, supplier, true)
            if (state.value.detail.status == SuppliersStatus.DATA) loadRelated(context.company.id, supplier, false)
        }
    }
    private fun loadRelated(company: Long, supplier: Long, contacts: Boolean) {
        val version=detailVersion
        val current=state.value.detail
        state.value=state.value.copy(detail=if(contacts) current.copy(contactsStatus=SuppliersStatus.LOADING)
            else current.copy(addressesStatus=SuppliersStatus.LOADING))
        val job=viewModelScope.launch {
            if(version!=detailVersion || state.value.selected!=supplier) return@launch
            if(contacts) when(val result=safely { repository.contacts(company,supplier,0) }) {
                is ApiResult.Success -> state.value=state.value.copy(detail=state.value.detail.copy(contactsStatus=if(result.data.items.isEmpty()) SuppliersStatus.EMPTY else SuppliersStatus.DATA,contacts=result.data.items))
                is ApiResult.Failure -> state.value=state.value.copy(detail=state.value.detail.copy(contactsStatus=status(result.error)))
                ApiResult.NoContent -> state.value=state.value.copy(detail=state.value.detail.copy(contactsStatus=SuppliersStatus.ERROR))
            } else when(val result=safely { repository.addresses(company,supplier,0) }) {
                is ApiResult.Success -> state.value=state.value.copy(detail=state.value.detail.copy(addressesStatus=if(result.data.items.isEmpty()) SuppliersStatus.EMPTY else SuppliersStatus.DATA,addresses=result.data.items))
                is ApiResult.Failure -> state.value=state.value.copy(detail=state.value.detail.copy(addressesStatus=status(result.error)))
                ApiResult.NoContent -> state.value=state.value.copy(detail=state.value.detail.copy(addressesStatus=SuppliersStatus.ERROR))
            }
        }
        if(contacts) contactsJob=job else addressesJob=job
    }
    private fun restrict(error: NetworkError, entireModule: Boolean): Boolean {
        if (error.kind == NetworkError.Kind.UNAUTHORIZED || (entireModule && error.kind in
                setOf(NetworkError.Kind.FORBIDDEN, NetworkError.Kind.NOT_FOUND))) {
            invalidate(); state.value = SuppliersUiState(context = state.value.context); return true
        }
        return false
    }
    private fun invalidate() {
        listVersion++; detailVersion++; listJob?.cancel(); detailJob?.cancel(); contactsJob?.cancel(); addressesJob?.cancel(); debounce?.cancel()
    }
    private fun status(error: NetworkError) = when (error.kind) {
        NetworkError.Kind.UNAUTHORIZED, NetworkError.Kind.FORBIDDEN, NetworkError.Kind.NOT_FOUND -> SuppliersStatus.DENIED
        NetworkError.Kind.NOT_CONFIGURED -> SuppliersStatus.PENDING
        else -> SuppliersStatus.ERROR
    }
    private suspend fun <T> safely(block: suspend () -> ApiResult<T>): ApiResult<T> = try { block() }
        catch (cancelled: CancellationException) { throw cancelled }
        catch (_: Exception) { ApiResult.Failure(NetworkError(NetworkError.Kind.UNEXPECTED)) }
}
