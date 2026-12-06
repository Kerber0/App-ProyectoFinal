package com.example.grupodorna.ui.suppliers

import androidx.compose.runtime.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.grupodorna.domain.model.CompanySession
import com.example.grupodorna.domain.model.SessionState

@Composable
internal fun SuppliersRoute(model: SuppliersViewModel, session: SessionState, company: CompanySession?, onHome: () -> Unit) {
    val state by model.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(session, company) {
        model.setContext(company, session == SessionState.SIGNED_IN); model.activate()
    }
    val current = session == SessionState.SIGNED_IN && company != null && state.context == company &&
        company.canRead("EMPRESA") && company.canRead("PROVEEDORES")
    if (!current) SuppliersScreen(company?.company?.name, SuppliersListState(status = SuppliersStatus.DENIED), onHome = onHome)
    else if (state.selected != null) SupplierDetailScreen(company.company.name, state.detail,
        onBack = { model.back() }, onRetry = model::reloadDetail)
    else SuppliersScreen(company.company.name, state.list, model::query, model::reload,
        model::order, model::page, model::reload, onHome, model::open)
}
