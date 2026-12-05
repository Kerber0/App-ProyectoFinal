package com.example.grupodorna.ui.orders

import androidx.compose.runtime.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.grupodorna.core.ui.components.DirectoryStatus
import com.example.grupodorna.domain.model.CompanySession
import com.example.grupodorna.domain.model.SessionState

@Composable
internal fun OrdersRoute(model: OrdersViewModel, session: SessionState, company: CompanySession?, onHome: () -> Unit) {
    val state by model.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(session, company) { model.setContext(company, session == SessionState.SIGNED_IN); model.activate() }
    val current = session == SessionState.SIGNED_IN && company != null && state.context == company &&
        company.canRead("EMPRESA") && company.canRead("PEDIDOS") && company.canRead("PROVEEDORES")
    if (!current) OrdersScreen(company?.company?.name, OrdersListState(status = DirectoryStatus.DENIED), onHome = onHome)
    else if (state.selected != null) OrderDetailScreen(company.company.name, state.selected!!, state.detail,
        onBack = { model.back() }, onRetry = model::reloadDetail, linesAuthorized = company.canRead("ARTICULOS"), onRetryLines = { model.lines() }, onLinesPage = model::lines)
    else OrdersScreen(company.company.name, state.list, model::query, model::reload, model::order, model::page,
        model::stateFilter, model::supplierFilter, model::applyFilters, model::clearFilters,
        model::reload, onHome, model::open)
}
