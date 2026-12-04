package com.example.grupodorna.ui.reports

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.grupodorna.core.error.NetworkError
import com.example.grupodorna.core.network.ApiResult
import com.example.grupodorna.core.ui.components.DirectoryStatus
import com.example.grupodorna.domain.model.*
import com.example.grupodorna.domain.repository.ReportsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

data class ReportsUiState(val context: CompanySession? = null, val screen: ReportsState = ReportsState(status=DirectoryStatus.DENIED))
@HiltViewModel
class ReportsViewModel @Inject constructor(private val repository: ReportsRepository) : ViewModel() {
    private val state=MutableStateFlow(ReportsUiState())
    val uiState=state.asStateFlow()
    private var version=0L
    private var job: Job?=null
    private var limitedAt: Long?=null
    private var waitNanos=0L
    private fun invalidate() { version++; job?.cancel(); job=null }
    private fun initial(context: CompanySession?)=ReportsState(kind=context?.reportKinds()?.firstOrNull() ?: ReportKind.CLIENT_BILLING,
        status=if(context==null) DirectoryStatus.DENIED else DirectoryStatus.PENDING)
    fun setContext(company: CompanySession?, authenticated: Boolean) {
        val next=company?.takeIf { authenticated && (it.reportKinds().isNotEmpty() || it.reportRelatedSources().isNotEmpty()) }
        if(next==state.value.context) {
            if (next == null && state.value.screen.status != DirectoryStatus.DENIED) {
                invalidate(); state.value=ReportsUiState(null,initial(null))
            }
            return
        }
        invalidate(); state.value=ReportsUiState(next,initial(next))
    }
    fun kind(value: ReportKind) {
        val old=state.value
        if(old.screen.scope!=ReportScope.COMPANY || value==old.screen.kind || value !in (old.context?.reportKinds() ?: emptySet())) return
        invalidate(); state.value=old.copy(screen=old.screen.copy(kind=value,applied=null,result=null,
            dailyStatus=DirectoryStatus.PENDING,dailyCashFlow=null,status=DirectoryStatus.PENDING))
    }
    fun scope(value: ReportScope) {
        val old=state.value; val context=old.context ?: return
        if(value==old.screen.scope || (value==ReportScope.GROUP && !context.canRequestGroupReport())) return
        invalidate(); state.value=old.copy(screen=old.screen.copy(scope=value,applied=null,result=null,
            groupApplied=null,groupResult=null,dailyStatus=DirectoryStatus.PENDING,dailyCashFlow=null,status=DirectoryStatus.PENDING))
    }
    fun from(value: String) { if(state.value.context!=null) state.value=state.value.copy(screen=state.value.screen.copy(from=value)) }
    fun until(value: String) { if(state.value.context!=null) state.value=state.value.copy(screen=state.value.screen.copy(until=value)) }
    fun apply(selection: ReportSelection) {
        val current=state.value; val context=current.context ?: return
        if(current.screen.scope!=ReportScope.COMPANY || selection.companyId!=context.company.id ||
            selection.kind!=current.screen.kind || selection.kind !in context.reportKinds() || !selection.isValid()) return
        if(job?.isActive==true && current.screen.applied==selection) return
        invalidate(); val request=version
        val blocked=limitedAt?.let { System.nanoTime()-it < waitNanos } == true
        val canDaily=context.canRequestGroupReport()
        state.value=current.copy(screen=current.screen.copy(applied=selection,result=null,groupApplied=null,groupResult=null,
            dailyCashFlow=null,dailyStatus=when { blocked -> DirectoryStatus.ERROR; canDaily -> DirectoryStatus.LOADING; else -> DirectoryStatus.DENIED },
            status=if(blocked) DirectoryStatus.ERROR else DirectoryStatus.LOADING))
        if(blocked) return
        job=viewModelScope.launch {
            val (response, dailyResponse) = coroutineScope {
                val mainDeferred = async {
                    try { repository.load(selection) }
                    catch(cancelled: CancellationException) { throw cancelled }
                    catch(_: Exception) { ApiResult.Failure(NetworkError(NetworkError.Kind.UNEXPECTED)) }
                }
                val dailyDeferred = if (canDaily) async {
                    try { repository.loadDailyCashFlow(ReportScope.COMPANY, selection.companyId, selection.from, selection.until) }
                    catch(cancelled: CancellationException) { throw cancelled }
                    catch(_: Exception) { ApiResult.Failure(NetworkError(NetworkError.Kind.UNEXPECTED)) }
                } else null
                mainDeferred.await() to dailyDeferred?.await()
            }
            if(request!=version) return@launch
            when(response) {
                is ApiResult.Success -> {
                    val validMain = response.data.matches(selection)
                    val (resolvedDailyStatus, resolvedDaily) = resolveDailyOutcome(
                        canDaily = canDaily,
                        validMain = validMain,
                        dailyResponse = dailyResponse,
                        scope = ReportScope.COMPANY,
                        companyId = selection.companyId,
                        from = selection.from,
                        until = selection.until
                    )
                    state.value=state.value.copy(screen=state.value.screen.copy(
                        status=if(validMain) DirectoryStatus.DATA else DirectoryStatus.ERROR,
                        result=response.data.takeIf { validMain },
                        dailyStatus=resolvedDailyStatus,
                        dailyCashFlow=resolvedDaily))
                }
                is ApiResult.Failure -> {
                    if(response.error.kind==NetworkError.Kind.RATE_LIMITED) {
                        limitedAt=System.nanoTime(); waitNanos=TimeUnit.SECONDS.toNanos((response.error.retryAfterSeconds ?: 1).coerceAtLeast(1))
                    }
                    if(response.error.kind in setOf(NetworkError.Kind.UNAUTHORIZED,NetworkError.Kind.FORBIDDEN,NetworkError.Kind.NOT_FOUND)) {
                        invalidate(); state.value=state.value.copy(screen=initial(context).copy(kind=state.value.screen.kind,status=DirectoryStatus.DENIED,dailyStatus=DirectoryStatus.DENIED))
                    } else state.value=state.value.copy(screen=state.value.screen.copy(result=null,dailyCashFlow=null,
                        dailyStatus=if(response.error.kind==NetworkError.Kind.NOT_CONFIGURED) DirectoryStatus.PENDING else DirectoryStatus.ERROR,
                        status=if(response.error.kind==NetworkError.Kind.NOT_CONFIGURED) DirectoryStatus.PENDING else DirectoryStatus.ERROR))
                }
                ApiResult.NoContent -> state.value=state.value.copy(screen=state.value.screen.copy(result=null,dailyCashFlow=null,dailyStatus=DirectoryStatus.ERROR,status=DirectoryStatus.ERROR))
            }
        }
    }
    fun applyGroup(selection: GroupReportSelection) {
        val current=state.value; val context=current.context ?: return
        if(current.screen.scope!=ReportScope.GROUP || !context.canRequestGroupReport() ||
            selection.requestCompanyId!=context.company.id || !selection.isValid()) return
        if(job?.isActive==true && current.screen.groupApplied==selection) return
        invalidate(); val request=version
        val blocked=limitedAt?.let { System.nanoTime()-it < waitNanos } == true
        state.value=current.copy(screen=current.screen.copy(applied=null,result=null,groupApplied=selection,groupResult=null,
            dailyCashFlow=null,dailyStatus=if(blocked) DirectoryStatus.ERROR else DirectoryStatus.LOADING,
            status=if(blocked) DirectoryStatus.ERROR else DirectoryStatus.LOADING))
        if(blocked) return
        job=viewModelScope.launch {
            val (response, dailyResponse) = coroutineScope {
                val mainDeferred = async {
                    try { repository.loadGroup(selection) }
                    catch(cancelled: CancellationException) { throw cancelled }
                    catch(_: Exception) { ApiResult.Failure(NetworkError(NetworkError.Kind.UNEXPECTED)) }
                }
                val dailyDeferred = async {
                    try { repository.loadDailyCashFlow(ReportScope.GROUP, selection.requestCompanyId, selection.from, selection.until) }
                    catch(cancelled: CancellationException) { throw cancelled }
                    catch(_: Exception) { ApiResult.Failure(NetworkError(NetworkError.Kind.UNEXPECTED)) }
                }
                mainDeferred.await() to dailyDeferred.await()
            }
            if(request!=version) return@launch
            when(response) {
                is ApiResult.Success -> {
                    val validMain = response.data.matches(selection)
                    val (resolvedDailyStatus, resolvedDaily) = resolveDailyOutcome(
                        canDaily = true,
                        validMain = validMain,
                        dailyResponse = dailyResponse,
                        scope = ReportScope.GROUP,
                        companyId = selection.requestCompanyId,
                        from = selection.from,
                        until = selection.until
                    )
                    state.value=state.value.copy(screen=state.value.screen.copy(
                        status=if(validMain) DirectoryStatus.DATA else DirectoryStatus.ERROR,
                        groupResult=response.data.takeIf { validMain },
                        dailyStatus=resolvedDailyStatus,
                        dailyCashFlow=resolvedDaily))
                }
                is ApiResult.Failure -> {
                    if(response.error.kind==NetworkError.Kind.RATE_LIMITED) {
                        limitedAt=System.nanoTime(); waitNanos=TimeUnit.SECONDS.toNanos((response.error.retryAfterSeconds ?: 1).coerceAtLeast(1))
                    }
                    if(response.error.kind in setOf(NetworkError.Kind.UNAUTHORIZED,NetworkError.Kind.FORBIDDEN,NetworkError.Kind.NOT_FOUND)) {
                        invalidate(); state.value=state.value.copy(screen=initial(context).copy(scope=ReportScope.GROUP,status=DirectoryStatus.DENIED,dailyStatus=DirectoryStatus.DENIED))
                    } else state.value=state.value.copy(screen=state.value.screen.copy(groupResult=null,dailyCashFlow=null,
                        dailyStatus=if(response.error.kind==NetworkError.Kind.NOT_CONFIGURED) DirectoryStatus.PENDING else DirectoryStatus.ERROR,
                        status=if(response.error.kind==NetworkError.Kind.NOT_CONFIGURED) DirectoryStatus.PENDING else DirectoryStatus.ERROR))
                }
                ApiResult.NoContent -> state.value=state.value.copy(screen=state.value.screen.copy(groupResult=null,dailyCashFlow=null,dailyStatus=DirectoryStatus.ERROR,status=DirectoryStatus.ERROR))
            }
        }
    }
    private fun resolveDailyOutcome(
        canDaily: Boolean,
        validMain: Boolean,
        dailyResponse: ApiResult<DailyCashFlowReport>?,
        scope: ReportScope,
        companyId: Long,
        from: String,
        until: String
    ): Pair<DirectoryStatus, DailyCashFlowReport?> {
        if (!canDaily) return DirectoryStatus.DENIED to null
        if (!validMain || dailyResponse == null) return DirectoryStatus.ERROR to null
        return when (dailyResponse) {
            is ApiResult.Success -> {
                val report = dailyResponse.data
                if (report.matches(scope, companyId, from, until)) DirectoryStatus.DATA to report
                else DirectoryStatus.ERROR to null
            }
            is ApiResult.Failure -> {
                if (dailyResponse.error.kind == NetworkError.Kind.RATE_LIMITED) {
                    limitedAt = System.nanoTime()
                    waitNanos = TimeUnit.SECONDS.toNanos((dailyResponse.error.retryAfterSeconds ?: 1).coerceAtLeast(1))
                }
                val denied = dailyResponse.error.kind in setOf(
                    NetworkError.Kind.UNAUTHORIZED,
                    NetworkError.Kind.FORBIDDEN,
                    NetworkError.Kind.NOT_FOUND
                )
                (if (denied) DirectoryStatus.DENIED else DirectoryStatus.ERROR) to null
            }
            ApiResult.NoContent -> DirectoryStatus.ERROR to null
        }
    }
    fun reload() { if(state.value.screen.scope==ReportScope.GROUP) state.value.screen.groupApplied?.let(::applyGroup)
        else state.value.screen.applied?.let(::apply) }
    fun restore(target: ReportDrilldown) {
        val context=state.value.context ?: return
        if(!target.isValid()) return
        if(target.returnScope==ReportScope.GROUP) {
            if(!context.canRequestGroupReport()) return
            val selection=GroupReportSelection(context.company.id,target.from,target.until)
            val current=state.value.screen
            if(current.scope==ReportScope.GROUP && current.groupApplied==selection && current.groupResult?.matches(selection)==true) return
            scope(ReportScope.GROUP); from(target.from); until(target.until); applyGroup(selection)
        } else {
            val kind=target.source.reportKind
            if(kind !in context.reportKinds()) return
            val selection=ReportSelection(context.company.id,kind,target.from,target.until)
            val current=state.value.screen
            if(current.scope==ReportScope.COMPANY && current.applied==selection && current.result?.matches(selection)==true) return
            scope(ReportScope.COMPANY); kind(kind); from(target.from); until(target.until); apply(selection)
        }
    }
    fun leave() { invalidate(); state.value=state.value.copy(screen=state.value.screen.copy(applied=null,result=null,
        groupApplied=null,groupResult=null,dailyCashFlow=null,dailyStatus=DirectoryStatus.PENDING,status=
        if(state.value.context==null) DirectoryStatus.DENIED else DirectoryStatus.PENDING)) }
}
