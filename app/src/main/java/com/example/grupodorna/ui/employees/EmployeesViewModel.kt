package com.example.grupodorna.ui.employees

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.grupodorna.core.error.NetworkError
import com.example.grupodorna.core.network.ApiResult
import com.example.grupodorna.core.ui.components.DirectoryStatus
import com.example.grupodorna.domain.model.*
import com.example.grupodorna.domain.repository.EmployeesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

data class EmployeesUiState(val context: CompanySession? = null,
    val list: EmployeesState = EmployeesState(status = DirectoryStatus.DENIED),
    val selected: Long? = null, val detail: EmployeeDetailState = EmployeeDetailState())

@HiltViewModel
class EmployeesViewModel @Inject constructor(private val repository: EmployeesRepository) : ViewModel() {
    private val state = MutableStateFlow(EmployeesUiState())
    val uiState = state.asStateFlow()
    private var listVersion = 0L; private var detailVersion = 0L; private var assignmentVersion = 0L
    private var listJob: Job? = null; private var detailJob: Job? = null; private var assignmentJob: Job? = null; private var debounce: Job? = null
    private fun cancelDetail() { detailVersion++; assignmentVersion++; detailJob?.cancel(); assignmentJob?.cancel(); detailJob = null; assignmentJob = null }
    private fun invalidate() { listVersion++; listJob?.cancel(); debounce?.cancel(); cancelDetail() }
    private fun initialAssignments(company: CompanySession) = EmployeeAssignmentsState(
        status = if (company.canReadEmployeeAssignments()) DirectoryStatus.PENDING else DirectoryStatus.DENIED)
    fun setContext(company: CompanySession?, authenticated: Boolean) {
        val next = company?.takeIf { authenticated && it.canReadEmployees() }
        val old = state.value
        if (old.context == next) return
        invalidate()
        if (next != null && old.context?.let { it.user == next.user && it.company == next.company } == true &&
            old.selected != null && old.detail.status == DirectoryStatus.DATA) {
            state.value = old.copy(context = next, detail = old.detail.copy(assignments = initialAssignments(next)),
                list = if (old.list.status == DirectoryStatus.LOADING) old.list.copy(status = DirectoryStatus.PENDING,
                    rows = emptyList(), hasNext = false, isSearchPending = false) else old.list)
        } else state.value = EmployeesUiState(context = next, list = EmployeesState(status =
            if (next == null) DirectoryStatus.DENIED else DirectoryStatus.PENDING))
    }
    fun activate() { if (state.value.list.status == DirectoryStatus.PENDING) reload() }
    fun query(value: String) {
        if (state.value.context == null || value.length > 100 || value == state.value.list.query) return
        listVersion++; listJob?.cancel(); debounce?.cancel()
        state.value = state.value.copy(list = state.value.list.copy(query = value, page = 0, rows = emptyList(),
            hasNext = false, status = DirectoryStatus.LOADING, isSearchPending = true))
        debounce = viewModelScope.launch { delay(350); loadList() }
    }
    fun order(value: EmployeeOrder) {
        if (state.value.context == null || value == state.value.list.order) return
        listVersion++; listJob?.cancel(); state.value = state.value.copy(list = state.value.list.copy(order = value, page = 0)); reload()
    }
    fun page(value: Int) {
        val list = state.value.list
        if (value !in 0..100000 || value == list.page || list.status !in setOf(DirectoryStatus.DATA, DirectoryStatus.EMPTY) ||
            value > list.page && !list.hasNext) return
        state.value = state.value.copy(list = list.copy(page = value)); reload()
    }
    fun reload() { debounce?.cancel(); loadList() }
    private fun loadList() {
        val current = state.value; val context = current.context ?: return
        if (listJob?.isActive == true) return
        val version = ++listVersion
        val query = EmployeeQuery(context.company.id, current.list.page, current.list.query, current.list.order.sortKey)
        state.value = current.copy(list = current.list.copy(status = DirectoryStatus.LOADING, rows = emptyList(), hasNext = false, isSearchPending = false))
        listJob = viewModelScope.launch {
            when (val result = safely { repository.list(query) }) {
                is ApiResult.Success -> if (version == listVersion) state.value = state.value.copy(list = state.value.list.copy(
                    status = if(result.data.items.isEmpty()) DirectoryStatus.EMPTY else DirectoryStatus.DATA,
                    rows = result.data.items, page = result.data.page, hasNext = result.data.hasNext))
                is ApiResult.Failure -> if (version == listVersion && !restrict(result.error, true)) state.value = state.value.copy(
                    list = state.value.list.copy(status = status(result.error), rows = emptyList(), hasNext = false))
                ApiResult.NoContent -> if (version == listVersion) state.value = state.value.copy(list = state.value.list.copy(status = DirectoryStatus.ERROR))
            }
        }
    }
    fun open(id: Long) {
        if (state.value.context == null || state.value.list.status != DirectoryStatus.DATA ||
            state.value.list.rows.none { it.id == id } || state.value.selected == id) return
        cancelDetail(); state.value = state.value.copy(selected = id, detail = EmployeeDetailState()); reloadDetail()
    }
    fun back(): Boolean {
        if (state.value.selected == null) return false
        cancelDetail(); state.value = state.value.copy(selected = null, detail = EmployeeDetailState())
        activate(); return true
    }
    fun reloadDetail() {
        val context = state.value.context ?: return; val id = state.value.selected ?: return
        if (detailJob?.isActive == true) return
        cancelDetail(); val version = detailVersion
        state.value = state.value.copy(detail = EmployeeDetailState(status = DirectoryStatus.LOADING))
        detailJob = viewModelScope.launch {
            val result = safely { repository.detail(context.company.id, id) }
            if (version != detailVersion) return@launch
            when (result) {
                is ApiResult.Success -> state.value = state.value.copy(detail = if (result.data.summary.id == id)
                    EmployeeDetailState(DirectoryStatus.DATA, result.data, initialAssignments(context)) else EmployeeDetailState(status = DirectoryStatus.ERROR))
                is ApiResult.Failure -> if (!restrict(result.error, false)) state.value = state.value.copy(detail = EmployeeDetailState(status = status(result.error)),
                    list = if (result.error.kind in setOf(NetworkError.Kind.FORBIDDEN, NetworkError.Kind.NOT_FOUND)) state.value.list.copy(
                        status = DirectoryStatus.PENDING, rows = emptyList(), hasNext = false) else state.value.list)
                ApiResult.NoContent -> state.value = state.value.copy(detail = EmployeeDetailState(status = DirectoryStatus.ERROR))
            }
        }
    }
    fun from(value: String) = editPeriod { it.copy(from = value) }
    fun until(value: String) = editPeriod { it.copy(until = value) }
    private fun editPeriod(edit: (EmployeeAssignmentsState) -> EmployeeAssignmentsState) {
        if (state.value.context?.canReadEmployeeAssignments() != true || state.value.detail.status != DirectoryStatus.DATA) return
        state.value = state.value.copy(detail = state.value.detail.copy(assignments = edit(state.value.detail.assignments)))
    }
    fun applyAssignments() {
        val current = state.value.detail.assignments
        if (!validEmployeeAssignmentPeriod(current.from, current.until)) return
        loadAssignments(0, current.from, current.until)
    }
    fun assignments(page: Int = state.value.detail.assignments.page) {
        val current = state.value.detail.assignments
        val from = current.appliedFrom ?: return; val until = current.appliedUntil ?: return
        if (page !in 0..100000 || page > current.page && !current.hasNext) return
        loadAssignments(page, from, until)
    }
    private fun loadAssignments(page: Int, from: String, until: String) {
        val current = state.value; val context = current.context ?: return; val id = current.selected ?: return
        if (!context.canReadEmployeeAssignments() || current.detail.status != DirectoryStatus.DATA || !validEmployeeAssignmentPeriod(from, until)) return
        val old = current.detail.assignments
        if (assignmentJob?.isActive == true && old.appliedFrom == from && old.appliedUntil == until && old.page == page) return
        assignmentJob?.cancel(); val version = ++assignmentVersion; val parent = detailVersion
        state.value = current.copy(detail = current.detail.copy(assignments = old.copy(status = DirectoryStatus.LOADING,
            appliedFrom = from, appliedUntil = until, rows = emptyList(), page = page, hasNext = false)))
        assignmentJob = viewModelScope.launch {
            val result = safely { repository.assignments(context.company.id, id, from, until, page) }
            if (version != assignmentVersion || parent != detailVersion) return@launch
            val detail = state.value.detail; val child = detail.assignments
            when (result) {
                is ApiResult.Success -> state.value = state.value.copy(detail = detail.copy(assignments = child.copy(
                    status = if(result.data.items.isEmpty()) DirectoryStatus.EMPTY else DirectoryStatus.DATA,
                    rows = result.data.items, page = result.data.page, hasNext = result.data.hasNext)))
                is ApiResult.Failure -> if (!restrict(result.error, false)) state.value = state.value.copy(detail = detail.copy(
                    assignments = child.copy(status = status(result.error), rows = emptyList(), hasNext = false)))
                ApiResult.NoContent -> state.value = state.value.copy(detail = detail.copy(assignments = child.copy(status = DirectoryStatus.ERROR)))
            }
        }
    }
    private fun restrict(error: NetworkError, whole: Boolean): Boolean {
        if (error.kind == NetworkError.Kind.UNAUTHORIZED || whole && error.kind in setOf(NetworkError.Kind.FORBIDDEN, NetworkError.Kind.NOT_FOUND)) {
            invalidate(); state.value = EmployeesUiState(context = state.value.context); return true
        }
        return false
    }
    private fun status(error: NetworkError) = when(error.kind) {
        NetworkError.Kind.UNAUTHORIZED, NetworkError.Kind.FORBIDDEN, NetworkError.Kind.NOT_FOUND -> DirectoryStatus.DENIED
        NetworkError.Kind.NOT_CONFIGURED -> DirectoryStatus.PENDING
        else -> DirectoryStatus.ERROR
    }
    private suspend fun <T> safely(block: suspend () -> ApiResult<T>): ApiResult<T> = try { block() }
        catch (cancelled: CancellationException) { throw cancelled }
        catch (_: Exception) { ApiResult.Failure(NetworkError(NetworkError.Kind.UNEXPECTED)) }
}
internal val EmployeeOrder.sortKey: String get() = when(this) {
    EmployeeOrder.ID_ASC -> "id,asc"; EmployeeOrder.ID_DESC -> "id,desc"
    EmployeeOrder.CODE_ASC -> "codigo,asc"; EmployeeOrder.CODE_DESC -> "codigo,desc"
    EmployeeOrder.NAME_ASC -> "nombre,asc"; EmployeeOrder.NAME_DESC -> "nombre,desc"
}
