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

data class TreasuryForecastUiState(val context: CompanySession? = null,
    val screen: TreasuryForecastState = TreasuryForecastState(status = DirectoryStatus.DENIED))

@HiltViewModel
class TreasuryForecastViewModel @Inject constructor(private val repository: TreasuryRepository) : ViewModel() {
    private val state = MutableStateFlow(TreasuryForecastUiState())
    val uiState = state.asStateFlow()
    private var version = 0L
    private var job: Job? = null
    private fun invalidate() { version++; job?.cancel(); job = null }
    private fun initial(context: CompanySession?): TreasuryForecastState {
        val allowed = context?.forecastInvoiceTypes().orEmpty()
        val type = if (InvoiceType.CLIENTE in allowed) ForecastType.CLIENTE else ForecastType.PROVEEDOR
        return TreasuryForecastState(type = type, status = if (allowed.isEmpty()) DirectoryStatus.DENIED else DirectoryStatus.PENDING)
    }
    fun setContext(company: CompanySession?, authenticated: Boolean) {
        val next = company?.takeIf { authenticated && it.forecastInvoiceTypes().isNotEmpty() }
        if (state.value.context == next) return
        invalidate(); state.value = TreasuryForecastUiState(next, initial(next))
    }
    fun type(value: ForecastType) {
        val current = state.value; val allowed = current.context?.forecastInvoiceTypes().orEmpty()
        if (value == current.screen.type || !value.isAllowed(allowed)) return
        invalidate(); state.value = current.copy(screen = current.screen.copy(type = value,
            applied = null, result = null, page = 0, hasNext = false, status = DirectoryStatus.PENDING))
    }
    fun from(value: String) { if (state.value.context != null) state.value = state.value.copy(
        screen = state.value.screen.copy(from = value)) }
    fun until(value: String) { if (state.value.context != null) state.value = state.value.copy(
        screen = state.value.screen.copy(until = value)) }
    fun apply() {
        val screen = state.value.screen
        load(ForecastSelection(screen.from, screen.until, screen.type), 0)
    }
    fun reload() { state.value.screen.applied?.let { load(it, state.value.screen.page) } }
    fun page(value: Int) {
        val screen = state.value.screen
        if (value !in 0..100000 || value == screen.page || screen.status !in setOf(
                DirectoryStatus.DATA, DirectoryStatus.EMPTY) || value > screen.page && !screen.hasNext) return
        screen.applied?.let { load(it, value) }
    }
    private fun load(selection: ForecastSelection, page: Int) {
        val current = state.value; val context = current.context ?: return
        val allowed = context.forecastInvoiceTypes()
        if (!selection.type.isAllowed(allowed) || !validForecastPeriod(selection.from, selection.until) ||
            page !in 0..100000 || job?.isActive == true && current.screen.applied == selection && current.screen.page == page) return
        invalidate(); val request = version
        state.value = current.copy(screen = current.screen.copy(applied = selection, result = null,
            page = page, hasNext = false, status = DirectoryStatus.LOADING))
        job = viewModelScope.launch {
            val result = try { repository.forecast(context.company.id, selection, page) }
                catch (cancelled: CancellationException) { throw cancelled }
                catch (_: Exception) { ApiResult.Failure(NetworkError(NetworkError.Kind.UNEXPECTED)) }
            if (request != version || state.value.context != context) return@launch
            state.value = when (result) {
                is ApiResult.Success -> {
                    val value = result.data
                    val valid = value.companyId == context.company.id && value.selection == selection &&
                        value.page == page && value.rows.all { it.type in allowed &&
                            (selection.type == ForecastType.TODOS || it.type.name == selection.type.name) }
                    state.value.copy(screen = state.value.screen.copy(status = if (!valid) DirectoryStatus.ERROR
                        else DirectoryStatus.DATA,
                        result = value.takeIf { valid }, hasNext = valid && value.hasNext))
                }
                is ApiResult.Failure -> state.value.copy(screen = state.value.screen.copy(result = null,
                    status = if (result.error.kind in setOf(NetworkError.Kind.UNAUTHORIZED,
                            NetworkError.Kind.FORBIDDEN, NetworkError.Kind.NOT_FOUND)) DirectoryStatus.DENIED
                        else if (result.error.kind == NetworkError.Kind.NOT_CONFIGURED) DirectoryStatus.PENDING
                        else DirectoryStatus.ERROR))
                ApiResult.NoContent -> state.value.copy(screen = state.value.screen.copy(result = null,
                    status = DirectoryStatus.ERROR))
            }
        }
    }
}
