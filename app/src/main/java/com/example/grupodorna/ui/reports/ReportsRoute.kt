package com.example.grupodorna.ui.reports

import androidx.compose.runtime.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.grupodorna.domain.model.*

@Composable
internal fun ReportsRoute(model: ReportsViewModel, session: SessionState, company: CompanySession?,
    onHome: ()->Unit, onRelated: (ReportRelatedSource)->Unit,
    onDrilldown: (ReportDrilldown)->Unit = {}) {
    DisposableEffect(model) {
        onDispose { model.leave() }
    }
    val state by model.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(session,company) { model.setContext(company,session==SessionState.SIGNED_IN) }
    val current=session==SessionState.SIGNED_IN && company!=null && state.context==company &&
        (company.reportKinds().isNotEmpty() || company.reportRelatedSources().isNotEmpty())
    if(!current) ReportsScreen(company=company?.company,onHome=onHome)
    else ReportsScreen(company=company.company,state=state.screen,allowedKinds=company.reportKinds(),
        onKind=model::kind,groupAllowed=company.canRequestGroupReport(),onScope=model::scope,
        onFrom=model::from,onUntil=model::until,onApply=model::apply,onApplyGroup=model::applyGroup,onRetry=model::reload,onHome=onHome,
        onDrilldown={ target -> if(target.isValid()) onDrilldown(target) },
        relatedSources=company.reportRelatedSources(),onRelated={ source ->
            if(model.uiState.value.context==company && source in company.reportRelatedSources()) onRelated(source)
        })
}
