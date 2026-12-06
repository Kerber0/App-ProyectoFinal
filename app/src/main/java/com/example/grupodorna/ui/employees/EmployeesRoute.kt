package com.example.grupodorna.ui.employees

import androidx.compose.runtime.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.grupodorna.core.ui.components.DirectoryStatus
import com.example.grupodorna.domain.model.*

@Composable
internal fun EmployeesRoute(model: EmployeesViewModel, session: SessionState, company: CompanySession?, onHome: () -> Unit) {
    val state by model.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(session, company) { model.setContext(company, session == SessionState.SIGNED_IN); model.activate() }
    val current = session == SessionState.SIGNED_IN && company?.canReadEmployees() == true && state.context == company
    if (!current) EmployeesScreen(company?.company?.name, EmployeesState(status = DirectoryStatus.DENIED), onHome = onHome)
    else if (state.selected != null) EmployeeDetailScreen(company.company.name, state.selected!!, state.detail,
        { model.back() }, true, model::reloadDetail, company.canReadEmployeeAssignments(), model::from, model::until,
        model::applyAssignments, { model.assignments() }, model::assignments)
    else EmployeesScreen(company.company.name, state.list, true, model::query, model::reload, model::order, model::page,
        model::reload, onHome, model::open)
}
