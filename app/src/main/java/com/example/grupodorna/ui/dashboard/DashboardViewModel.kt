package com.example.grupodorna.ui.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.grupodorna.core.error.NetworkError
import com.example.grupodorna.core.network.ApiResult
import com.example.grupodorna.core.ui.components.DirectoryStatus
import com.example.grupodorna.domain.model.*
import com.example.grupodorna.domain.repository.DashboardRepository
import com.example.grupodorna.domain.repository.ReportsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class DashboardUiState(
    val context: CompanySession? = null,
    val period: DashboardPeriod = DashboardPeriod.CURRENT_MONTH,
    val status: DashboardDisplayState = DashboardDisplayState.NO_PERMISSION,
    val snapshot: DashboardSnapshot? = null,
    val error: NetworkError? = null,
    val dailyCashFlowStatus: DirectoryStatus = DirectoryStatus.PENDING,
    val dailyCashFlow: DailyCashFlowReport? = null
)

@HiltViewModel
class DashboardViewModel @Inject constructor(
    private val repository: DashboardRepository,
    private val reportsRepository: ReportsRepository?
) : ViewModel() {
    constructor(repository: DashboardRepository) : this(repository, null)
    private val state = MutableStateFlow(DashboardUiState())
    val uiState = state.asStateFlow()
    private var request: Job? = null
    private var generation = 0L
    private var loadingQuery: DashboardQuery? = null

    // Uses the existing authenticated company state; EMPRESA does not authorize financial indicators.
    fun setContext(session: CompanySession?, authenticated: Boolean) {
        val next = session?.takeIf { authenticated && it.canRead("EMPRESA") }
        val previous = state.value
        if (previous.context == next) return
        invalidate()
        val sameAccountCompany = next != null && previous.context?.let {
            it.user.id == next.user.id && it.company.id == next.company.id
        } == true
        state.value = DashboardUiState(context = next,
            period = if (sameAccountCompany) previous.period else DashboardPeriod.CURRENT_MONTH)
        if (next?.canReadDashboard() == true) reload()
    }

    fun selectPeriod(period: DashboardPeriod) {
        if (state.value.context == null || state.value.period == period) return
        state.value = state.value.copy(period = period, snapshot = null, error = null)
        reload()
    }

    fun reload() {
        val context = state.value.context ?: return
        if (!context.canReadDashboard()) return
        val period = state.value.period
        val query = DashboardQuery(context.user.id, context.company.id, period)
        if (request?.isActive == true && loadingQuery == query) return
        invalidate()
        val expected = generation
        loadingQuery = query
        state.value = DashboardUiState(context, period, DashboardDisplayState.LOADING)
        request = viewModelScope.launch {
            val result = try { repository.load(query) }
            catch (exception: CancellationException) { throw exception }
            catch (_: Exception) { DashboardResult.Failure(NetworkError(NetworkError.Kind.UNEXPECTED)) }
            if (expected != generation || state.value.context != context) return@launch
            loadingQuery = null
            val base = DashboardUiState(context, period)
            state.value = when (result) {
                DashboardResult.IntegrationPending -> base.copy(status = DashboardDisplayState.INTEGRATION_PENDING)
                DashboardResult.Empty -> base.copy(status = DashboardDisplayState.EMPTY)
                DashboardResult.Denied -> base
                is DashboardResult.Failure -> base.copy(status = if (result.error.kind in setOf(
                    NetworkError.Kind.UNAUTHORIZED, NetworkError.Kind.FORBIDDEN)) DashboardDisplayState.NO_PERMISSION
                    else DashboardDisplayState.ERROR, error = result.error)
                is DashboardResult.Data -> when {
                    result.snapshot.query != query -> base.copy(status = DashboardDisplayState.ERROR,
                        error = NetworkError(NetworkError.Kind.INVALID_RESPONSE))
                    !result.snapshot.hasData -> base.copy(status = DashboardDisplayState.EMPTY)
                    else -> {
                        val summary = result.snapshot.serverSummary
                        val canLoadDaily = reportsRepository != null && summary != null && context.canReadDashboard()
                        val initialDailyStatus = when {
                            summary == null -> DirectoryStatus.PENDING
                            !context.canReadDashboard() -> DirectoryStatus.DENIED
                            reportsRepository == null -> DirectoryStatus.PENDING
                            else -> DirectoryStatus.LOADING
                        }
                        val nextState = base.copy(
                            status = DashboardDisplayState.DATA,
                            snapshot = result.snapshot,
                            dailyCashFlowStatus = initialDailyStatus
                        )
                        if (canLoadDaily && summary != null) {
                            launchDailyCashFlow(expected, context, summary.dates.from, summary.dates.to)
                        }
                        nextState
                    }
                }
            }
        }
    }

    private fun launchDailyCashFlow(expected: Long, context: CompanySession, from: String, until: String) {
        val repo = reportsRepository ?: return
        viewModelScope.launch {
            val dailyResult = try {
                repo.loadDailyCashFlow(ReportScope.COMPANY, context.company.id, from, until)
            } catch (exception: CancellationException) {
                throw exception
            } catch (_: Exception) {
                ApiResult.Failure(NetworkError(NetworkError.Kind.UNEXPECTED))
            }
            if (expected != generation || state.value.context != context) return@launch
            state.value = when (dailyResult) {
                is ApiResult.Success -> {
                    val report = dailyResult.data
                    if (report.matches(ReportScope.COMPANY, context.company.id, from, until)) {
                        state.value.copy(dailyCashFlowStatus = DirectoryStatus.DATA, dailyCashFlow = report)
                    } else {
                        state.value.copy(dailyCashFlowStatus = DirectoryStatus.ERROR, dailyCashFlow = null)
                    }
                }
                is ApiResult.NoContent -> state.value.copy(dailyCashFlowStatus = DirectoryStatus.EMPTY, dailyCashFlow = null)
                is ApiResult.Failure -> {
                    val failedStatus = when (dailyResult.error.kind) {
                        NetworkError.Kind.UNAUTHORIZED, NetworkError.Kind.FORBIDDEN -> DirectoryStatus.DENIED
                        else -> DirectoryStatus.ERROR
                    }
                    state.value.copy(dailyCashFlowStatus = failedStatus, dailyCashFlow = null)
                }
            }
        }
    }

    private fun invalidate() { generation++; request?.cancel(); request = null; loadingQuery = null }
}
