package com.example.grupodorna.ui.treasury

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.grupodorna.core.error.NetworkError
import com.example.grupodorna.core.network.ApiResult
import com.example.grupodorna.core.ui.components.DirectoryStatus
import com.example.grupodorna.domain.model.*
import com.example.grupodorna.domain.repository.TreasuryRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

data class TreasuryUiState(val context: CompanySession? = null, val section: TreasurySection = TreasurySection.COLLECTIONS,
    val list: TreasuryState = TreasuryState(status = DirectoryStatus.DENIED), val applied: TreasuryFilters = TreasuryFilters(),
    val reportTarget: Boolean = false, val selectedMovement: Long? = null,
    val movementDetail: TreasuryMovementDetailState = TreasuryMovementDetailState())

@HiltViewModel
class TreasuryViewModel @Inject constructor(private val repository: TreasuryRepository) : ViewModel() {
    private val state = MutableStateFlow(TreasuryUiState())
    val uiState = state.asStateFlow()
    private var version = 0L
    private var job: Job? = null
    private var detailVersion = 0L
    private var detailJob: Job? = null
    private fun invalidateDetail() { detailVersion++; detailJob?.cancel(); detailJob = null }
    private fun invalidate() { version++; job?.cancel(); job = null; invalidateDetail() }
    private fun reset(company: CompanySession?, section: TreasurySection) {
        invalidate()
        val first = company?.treasuryKinds()?.firstOrNull { it.belongsTo(section) }
        state.value = TreasuryUiState(company, section, TreasuryState(kind = first ?: TreasuryKind.COLLECTIONS,
            status = if (first == null) DirectoryStatus.DENIED else DirectoryStatus.PENDING))
    }
    fun setContext(company: CompanySession?, authenticated: Boolean) {
        val next = company?.takeIf { authenticated && it.treasuryKinds().isNotEmpty() }
        if (state.value.context == next) return
        reset(next, state.value.section)
    }
    fun enter(section: TreasurySection) {
        if (section != state.value.section) reset(state.value.context, section)
        activate()
    }
    fun activate() { if (state.value.list.status == DirectoryStatus.PENDING) reload() }
    fun openReport(target: ReportDrilldown): Boolean {
        val context=state.value.context ?: return false
        val kind=when(target.source) {
            ReportDocumentSource.COLLECTIONS -> TreasuryKind.COLLECTIONS
            ReportDocumentSource.PAYMENTS -> TreasuryKind.PAYMENTS
            else -> return false
        }
        val section=if(kind==TreasuryKind.COLLECTIONS) TreasurySection.COLLECTIONS else TreasurySection.PAYMENTS
        if(!target.isValid() || target.companyId!=context.company.id || kind !in context.treasuryKinds()) return false
        invalidate(); val filters=TreasuryFilters(from=target.from,until=target.until)
        state.value=TreasuryUiState(context,section,TreasuryState(kind=kind,status=DirectoryStatus.PENDING,
            filters=filters),filters,reportTarget=true)
        activate(); return true
    }
    fun back(): Boolean {
        if (state.value.selectedMovement != null) {
            invalidateDetail(); state.value = state.value.copy(selectedMovement = null,
                movementDetail = TreasuryMovementDetailState()); return true
        }
        if(!state.value.reportTarget) return false
        reset(state.value.context,state.value.section); return true
    }
    fun openMovement(id: Long) {
        val current = state.value
        if (current.list.status != DirectoryStatus.DATA || current.list.kind !in setOf(
                TreasuryKind.COLLECTIONS, TreasuryKind.PAYMENTS) ||
            current.list.rows.none { it is TreasuryMovement && it.id == id } || current.selectedMovement == id) return
        invalidateDetail(); state.value = current.copy(selectedMovement = id,
            movementDetail = TreasuryMovementDetailState()); reloadMovement()
    }
    fun reloadMovement() {
        val current = state.value; val context = current.context ?: return
        val id = current.selectedMovement ?: return
        if (current.list.kind !in context.treasuryKinds() || detailJob?.isActive == true) return
        val request = ++detailVersion; val generation = version
        state.value = current.copy(movementDetail = TreasuryMovementDetailState(DirectoryStatus.LOADING))
        detailJob = viewModelScope.launch {
            val result = try { repository.detail(context.company.id, current.list.kind, id) }
                catch (cancelled: CancellationException) { throw cancelled }
                catch (_: Exception) { ApiResult.Failure(NetworkError(NetworkError.Kind.UNEXPECTED)) }
            if (request != detailVersion || generation != version || state.value.selectedMovement != id) return@launch
            state.value = when (result) {
                is ApiResult.Success -> state.value.copy(movementDetail = if (result.data.id == id &&
                    result.data.kind == current.list.kind) TreasuryMovementDetailState(DirectoryStatus.DATA, result.data)
                    else TreasuryMovementDetailState(DirectoryStatus.ERROR))
                is ApiResult.Failure -> state.value.copy(movementDetail = TreasuryMovementDetailState(
                    if (result.error.kind in setOf(NetworkError.Kind.UNAUTHORIZED, NetworkError.Kind.FORBIDDEN,
                            NetworkError.Kind.NOT_FOUND)) DirectoryStatus.DENIED else DirectoryStatus.ERROR))
                ApiResult.NoContent -> state.value.copy(movementDetail = TreasuryMovementDetailState(DirectoryStatus.ERROR))
            }
        }
    }
    fun kind(value: TreasuryKind) {
        val current = state.value
        if (value == current.list.kind || value !in current.context?.treasuryKinds().orEmpty() || !value.belongsTo(current.section)) return
        invalidate(); state.value = TreasuryUiState(current.context, current.section, TreasuryState(kind = value)); activate()
    }
    fun order(value: TreasuryDateOrder) {
        if (state.value.context == null || value == state.value.list.order) return
        invalidate(); state.value = state.value.copy(list = state.value.list.copy(order = value, page = 0)); reload()
    }
    fun filters(value: TreasuryFilters) {
        if (state.value.context == null) return
        state.value = state.value.copy(list = state.value.list.copy(filters = value, filtersPending = value != state.value.applied))
    }
    fun applyFilters() {
        val current = state.value
        if (current.context == null || !current.list.filters.valid(current.list.kind)) return
        invalidate(); state.value = current.copy(applied = current.list.filters,
            list = current.list.copy(page = 0, filtersPending = false)); reload()
    }
    fun clearFilters() { filters(TreasuryFilters()); applyFilters() }
    fun page(value: Int) {
        val list = state.value.list
        if (value !in 0..100000 || value == list.page || list.status !in setOf(DirectoryStatus.DATA, DirectoryStatus.EMPTY) ||
            (value > list.page && !list.hasNext)) return
        state.value = state.value.copy(list = list.copy(page = value)); reload()
    }
    fun reload() {
        val current = state.value
        val context = current.context ?: return
        if (current.list.kind !in context.treasuryKinds() || !current.list.kind.belongsTo(current.section) || job?.isActive == true) return
        val request = ++version
        val filters = current.applied
        val query = TreasuryQuery(context.company.id, current.list.kind, current.list.page, current.list.order,
            filters.third.toLongOrNull(), filters.work.toLongOrNull(), filters.invoice.toLongOrNull(), filters.from, filters.until)
        state.value = current.copy(list = current.list.copy(status = DirectoryStatus.LOADING, rows = emptyList(), hasNext = false))
        job = viewModelScope.launch {
            val result = try { repository.list(query) }
                catch (cancelled: CancellationException) { throw cancelled }
                catch (_: Exception) { ApiResult.Failure(NetworkError(NetworkError.Kind.UNEXPECTED)) }
            if (request != version) return@launch
            val list = state.value.list
            when (result) {
                is ApiResult.Success -> state.value = state.value.copy(list = list.copy(
                    status = if (result.data.items.isEmpty()) DirectoryStatus.EMPTY else DirectoryStatus.DATA,
                    rows = result.data.items, page = result.data.page, hasNext = result.data.hasNext))
                is ApiResult.Failure -> {
                    val denied = result.error.kind in setOf(NetworkError.Kind.UNAUTHORIZED, NetworkError.Kind.FORBIDDEN, NetworkError.Kind.NOT_FOUND)
                    if (denied) { reset(context, current.section); state.value = state.value.copy(list = TreasuryState(kind = list.kind, status = DirectoryStatus.DENIED)) }
                    else state.value = state.value.copy(list = list.copy(status = if (result.error.kind == NetworkError.Kind.NOT_CONFIGURED)
                        DirectoryStatus.PENDING else DirectoryStatus.ERROR, rows = emptyList(), hasNext = false))
                }
                ApiResult.NoContent -> state.value = state.value.copy(list = list.copy(status = DirectoryStatus.ERROR))
            }
        }
    }
}
