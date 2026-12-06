package com.example.grupodorna.ui.absences

import androidx.compose.runtime.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.grupodorna.core.ui.components.DirectoryStatus
import com.example.grupodorna.domain.model.*

@Composable
internal fun AbsencesRoute(model: AbsencesViewModel, session: SessionState, company: CompanySession?, onHome: () -> Unit) {
    val state by model.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(session, company) { model.setContext(company, session == SessionState.SIGNED_IN) }
    val current = session == SessionState.SIGNED_IN && company?.canRequestOwnAbsences() == true && state.context == company
    if (!current) AbsencesScreen(company?.company?.name, AbsencesState(status = DirectoryStatus.DENIED), onHome = onHome)
    else if (state.selected != null) AbsenceDetailScreen(company.company.name, state.selected!!, state.employeeId,
        state.list.applied, state.detail, setOf(AbsenceScope.SELF), { model.back() })
    else AbsencesScreen(company.company.name, state.list, setOf(AbsenceScope.SELF), state.employeeId,
        onFrom = model::from, onUntil = model::until, onApply = model::apply, onPage = model::page,
        onRetry = model::reload, onHome = onHome, onOpen = model::open)
}
