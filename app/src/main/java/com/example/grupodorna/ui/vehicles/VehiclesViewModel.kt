package com.example.grupodorna.ui.vehicles

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.grupodorna.core.error.NetworkError
import com.example.grupodorna.core.network.ApiResult
import com.example.grupodorna.core.ui.components.DirectoryStatus
import com.example.grupodorna.domain.model.CompanySession
import com.example.grupodorna.domain.model.FleetCoverage
import com.example.grupodorna.domain.model.VehicleSort
import com.example.grupodorna.domain.model.VehicleSummary
import com.example.grupodorna.domain.model.VehiclesQuery
import com.example.grupodorna.domain.model.VehiclesScope
import com.example.grupodorna.domain.model.canReadVehicles
import com.example.grupodorna.domain.repository.VehiclesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class VehiclesUiState(
    val context: CompanySession? = null,
    val scope: VehiclesScope = VehiclesScope.COMPANY,
    val status: DirectoryStatus = DirectoryStatus.DENIED,
    val query: String = "",
    val sort: VehicleSort = VehicleSort.MATRICULA_ASC,
    val filterCompanyId: Long? = null,
    val rows: List<VehicleSummary> = emptyList(),
    val page: Int = 0,
    val totalElements: Long = 0L,
    val totalPages: Long = 0L,
    val hasNext: Boolean = false,
    val coverage: FleetCoverage? = null,
    val isSearchPending: Boolean = false
)

@HiltViewModel
class VehiclesViewModel @Inject constructor(
    private val repository: VehiclesRepository
) : ViewModel() {
    private val state = MutableStateFlow(VehiclesUiState())
    val uiState = state.asStateFlow()

    private var version = 0L
    private var job: Job? = null
    private var debounce: Job? = null

    private fun invalidate() {
        version++
        job?.cancel()
        debounce?.cancel()
        job = null
        debounce = null
    }

    fun setContext(company: CompanySession?, authenticated: Boolean) {
        val next = company?.takeIf { authenticated && it.canReadVehicles() }
        val old = state.value
        if (old.context == next) {
            if (next == null && old.status != DirectoryStatus.DENIED) {
                invalidate()
                state.value = VehiclesUiState(context = null, status = DirectoryStatus.DENIED)
            }
            return
        }
        invalidate()
        state.value = VehiclesUiState(
            context = next,
            scope = VehiclesScope.COMPANY,
            status = if (next == null) DirectoryStatus.DENIED else DirectoryStatus.PENDING
        )
    }

    fun activate() {
        val current = state.value
        if (current.context != null && current.status == DirectoryStatus.PENDING) {
            load()
        }
    }

    fun setScope(nextScope: VehiclesScope) {
        val current = state.value
        if (current.context == null || nextScope == current.scope) return
        invalidate()
        val adjustedSort = if (nextScope == VehiclesScope.COMPANY && current.sort.groupOnly) {
            VehicleSort.MATRICULA_ASC
        } else {
            current.sort
        }
        state.value = current.copy(
            scope = nextScope,
            sort = adjustedSort,
            filterCompanyId = null,
            page = 0,
            rows = emptyList(),
            totalElements = 0L,
            totalPages = 0L,
            hasNext = false,
            coverage = null,
            status = DirectoryStatus.LOADING,
            isSearchPending = false
        )
        load()
    }

    fun setCompanyFilter(companyId: Long?) {
        val current = state.value
        if (current.context == null || current.scope != VehiclesScope.GROUP || companyId == current.filterCompanyId) {
            return
        }
        invalidate()
        state.value = current.copy(
            filterCompanyId = companyId,
            page = 0,
            rows = emptyList(),
            totalElements = 0L,
            totalPages = 0L,
            hasNext = false,
            status = DirectoryStatus.LOADING,
            isSearchPending = false
        )
        load()
    }

    fun setQuery(value: String) {
        val current = state.value
        if (current.context == null || value.length > 100 || value == current.query) return
        invalidate()
        state.value = current.copy(
            query = value,
            page = 0,
            rows = emptyList(),
            totalElements = 0L,
            totalPages = 0L,
            hasNext = false,
            status = DirectoryStatus.LOADING,
            isSearchPending = true
        )
        debounce = viewModelScope.launch {
            delay(350)
            load()
        }
    }

    fun search() {
        if (state.value.context == null) return
        invalidate()
        load()
    }

    fun setSort(nextSort: VehicleSort) {
        val current = state.value
        if (current.context == null || (nextSort.groupOnly && current.scope != VehiclesScope.GROUP) || nextSort == current.sort) {
            return
        }
        invalidate()
        state.value = current.copy(
            sort = nextSort,
            page = 0,
            rows = emptyList(),
            totalElements = 0L,
            totalPages = 0L,
            hasNext = false,
            status = DirectoryStatus.LOADING,
            isSearchPending = false
        )
        load()
    }

    fun setPage(nextPage: Int) {
        val current = state.value
        if (current.context == null || nextPage !in 0..100000 || nextPage == current.page ||
            current.status !in setOf(DirectoryStatus.DATA, DirectoryStatus.EMPTY) ||
            (nextPage > current.page && !current.hasNext)
        ) {
            return
        }
        invalidate()
        state.value = current.copy(
            page = nextPage,
            rows = emptyList(),
            hasNext = false,
            status = DirectoryStatus.LOADING,
            isSearchPending = false
        )
        load()
    }

    fun clearFilters() {
        val current = state.value
        if (current.context == null) return
        if (current.query.isEmpty() && current.filterCompanyId == null && current.sort == VehicleSort.MATRICULA_ASC) {
            return
        }
        invalidate()
        state.value = current.copy(
            query = "",
            filterCompanyId = null,
            sort = VehicleSort.MATRICULA_ASC,
            page = 0,
            rows = emptyList(),
            totalElements = 0L,
            totalPages = 0L,
            hasNext = false,
            status = DirectoryStatus.LOADING,
            isSearchPending = false
        )
        load()
    }

    fun reload() {
        if (state.value.context == null) return
        invalidate()
        load()
    }

    private fun load() {
        val current = state.value
        val context = current.context ?: return
        val expectedScope = current.scope
        val expectedFilter = current.filterCompanyId
        val requestVersion = ++version
        val requestQuery = VehiclesQuery(
            scope = expectedScope,
            companyId = context.company.id,
            page = current.page,
            sort = current.sort.sortKey,
            query = current.query,
            filterCompanyId = expectedFilter
        )
        state.value = current.copy(
            status = DirectoryStatus.LOADING,
            rows = emptyList(),
            hasNext = false,
            isSearchPending = false
        )
        job = viewModelScope.launch {
            val result = safely { repository.load(requestQuery) }
            val latest = state.value
            if (requestVersion != version ||
                latest.context != context ||
                latest.scope != expectedScope ||
                latest.filterCompanyId != expectedFilter
            ) {
                return@launch
            }
            when (result) {
                is ApiResult.Success -> {
                    val data = result.data
                    state.value = latest.copy(
                        status = if (data.items.isEmpty()) DirectoryStatus.EMPTY else DirectoryStatus.DATA,
                        rows = data.items,
                        page = data.page,
                        totalElements = data.totalElements,
                        totalPages = data.totalPages,
                        hasNext = data.hasNext,
                        coverage = data.coverage
                    )
                }
                is ApiResult.Failure -> {
                    val denied = result.error.kind in setOf(
                        NetworkError.Kind.UNAUTHORIZED,
                        NetworkError.Kind.FORBIDDEN,
                        NetworkError.Kind.NOT_FOUND
                    )
                    state.value = latest.copy(
                        status = when {
                            denied -> DirectoryStatus.DENIED
                            result.error.kind == NetworkError.Kind.NOT_CONFIGURED -> DirectoryStatus.PENDING
                            else -> DirectoryStatus.ERROR
                        },
                        rows = emptyList(),
                        totalElements = 0L,
                        totalPages = 0L,
                        hasNext = false,
                        coverage = if (denied) null else latest.coverage
                    )
                }
                ApiResult.NoContent -> {
                    state.value = latest.copy(
                        status = DirectoryStatus.ERROR,
                        rows = emptyList(),
                        totalElements = 0L,
                        totalPages = 0L,
                        hasNext = false
                    )
                }
            }
        }
    }

    private suspend fun <T> safely(block: suspend () -> ApiResult<T>): ApiResult<T> = try {
        block()
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (_: Exception) {
        ApiResult.Failure(NetworkError(NetworkError.Kind.UNEXPECTED))
    }
}
