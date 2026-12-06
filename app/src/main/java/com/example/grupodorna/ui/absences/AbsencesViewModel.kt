package com.example.grupodorna.ui.absences

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.grupodorna.core.error.NetworkError
import com.example.grupodorna.core.network.ApiResult
import com.example.grupodorna.core.ui.components.DirectoryStatus
import com.example.grupodorna.domain.model.*
import com.example.grupodorna.domain.repository.AbsencesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

data class AbsencesUiState(val context: CompanySession? = null,
    val list: AbsencesState = AbsencesState(status = DirectoryStatus.DENIED),
    val employeeId: Long? = null, val selected: Long? = null,
    val detail: AbsenceDetailState = AbsenceDetailState())

@HiltViewModel
class AbsencesViewModel @Inject constructor(private val repository: AbsencesRepository) : ViewModel() {
    private val state = MutableStateFlow(AbsencesUiState())
    val uiState = state.asStateFlow()
    private var version = 0L
    private var job: Job? = null
    private fun invalidate() { version++; job?.cancel(); job = null }
    fun setContext(company: CompanySession?, authenticated: Boolean) {
        val next = company?.takeIf { authenticated && it.canRequestOwnAbsences() }
        if (state.value.context == next) return
        invalidate()
        state.value = AbsencesUiState(next, AbsencesState(status = if (next == null) DirectoryStatus.DENIED else DirectoryStatus.PENDING))
    }
    fun from(value: String) = edit { it.copy(from = value) }
    fun until(value: String) = edit { it.copy(until = value) }
    private fun edit(transform: (AbsencesState) -> AbsencesState) {
        if (state.value.context == null || state.value.selected != null) return
        state.value = state.value.copy(list = transform(state.value.list))
    }
    fun apply() {
        val list = state.value.list
        if (validEmployeeAssignmentPeriod(list.from, list.until)) load(0, list.from, list.until)
    }
    fun reload() {
        val applied = state.value.list.applied ?: return
        load(state.value.list.page, applied.from, applied.until)
    }
    fun page(value: Int) {
        val list = state.value.list; val applied = list.applied ?: return
        if (list.status !in setOf(DirectoryStatus.DATA, DirectoryStatus.EMPTY) || value == list.page ||
            value !in 0..100000 || value > list.page && !list.hasNext) return
        load(value, applied.from, applied.until)
    }
    private fun load(page: Int, from: String, until: String) {
        val old = state.value; val context = old.context ?: return
        if (!validEmployeeAssignmentPeriod(from, until) || page !in 0..100000) return
        val applied = AbsenceSelection(AbsenceScope.SELF, null, from, until)
        if (job?.isActive == true && old.list.applied == applied && old.list.page == page) return
        invalidate(); val request = version
        state.value = old.copy(employeeId = null, selected = null, detail = AbsenceDetailState(),
            list = old.list.copy(status = DirectoryStatus.LOADING, applied = applied, page = page, rows = emptyList(), hasNext = false))
        job = viewModelScope.launch {
            val result = try { repository.own(OwnAbsenceQuery(context.company.id, from, until, page)) }
                catch (cancelled: CancellationException) { throw cancelled }
                catch (_: Exception) { ApiResult.Failure(NetworkError(NetworkError.Kind.UNEXPECTED)) }
            if (request != version) return@launch
            val list = state.value.list
            when (result) {
                is ApiResult.Success -> {
                    val data = result.data; val records = data.records
                    val coherent = data.employeeId in 1..Int.MAX_VALUE.toLong() && records.page == page &&
                        records.items.all { it.matches(data.employeeId, applied) } &&
                        records.items.map { it.id }.distinct().size == records.items.size
                    state.value = state.value.copy(employeeId = data.employeeId.takeIf { coherent }, list = list.copy(
                        status = if (!coherent) DirectoryStatus.ERROR else if (records.items.isEmpty()) DirectoryStatus.EMPTY else DirectoryStatus.DATA,
                        rows = if (coherent) records.items else emptyList(), hasNext = coherent && records.hasNext && page < 100000))
                }
                is ApiResult.Failure -> if (result.error.kind in setOf(NetworkError.Kind.UNAUTHORIZED, NetworkError.Kind.FORBIDDEN, NetworkError.Kind.NOT_FOUND)) {
                    invalidate(); state.value = AbsencesUiState(context = context)
                } else state.value = state.value.copy(list = list.copy(status = if (result.error.kind == NetworkError.Kind.NOT_CONFIGURED)
                    DirectoryStatus.PENDING else DirectoryStatus.ERROR, rows = emptyList(), hasNext = false))
                ApiResult.NoContent -> state.value = state.value.copy(list = list.copy(status = DirectoryStatus.ERROR))
            }
        }
    }
    fun open(id: Long) {
        val current = state.value; val applied = current.list.applied ?: return
        val employee = current.employeeId ?: return
        if (current.context == null || current.list.status != DirectoryStatus.DATA) return
        val row = current.list.rows.singleOrNull { it.id == id } ?: return
        if (!row.matches(employee, applied)) return
        state.value = current.copy(selected = id, detail = AbsenceDetailState(DirectoryStatus.DATA, AbsenceDetail(row)))
    }
    fun back(): Boolean {
        if (state.value.selected == null) return false
        state.value = state.value.copy(selected = null, detail = AbsenceDetailState()); return true
    }
}
