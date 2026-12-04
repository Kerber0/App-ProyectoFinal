package com.example.grupodorna.ui.invoices

import androidx.compose.runtime.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.grupodorna.core.ui.components.DirectoryStatus
import com.example.grupodorna.core.ui.components.DornaListDetail
import com.example.grupodorna.domain.model.*

@Composable
internal fun InvoiceRoute(model: InvoiceViewModel, session: SessionState, company: CompanySession?, onHome: () -> Unit,
    onExternalBack: () -> Unit = {}) {
    val state by model.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(session, company) { model.setContext(company, session == SessionState.SIGNED_IN); model.activate() }
    val types = company?.invoiceTypes().orEmpty().takeIf { session == SessionState.SIGNED_IN }.orEmpty()
    val current = session == SessionState.SIGNED_IN && company != null && state.context == company && state.list.type in types
    if (!current) InvoicesScreen(company?.company?.name, InvoicesState(status = DirectoryStatus.DENIED), onHome = onHome)
    else key(company, state.list.type) { DornaListDetail(state.selected, list = {
        InvoicesScreen(company.company.name, state.list, types, model::type, model::query, model::reload,
            model::order, model::page, model::stateFilter, model::thirdFilter, model::workFilter, model::from, model::until,
            model::applyFilters, model::clearFilters, model::reload, onHome, model::open, selectedId=state.selected)
    }, detail = { InvoiceDetailScreen(company.company.name, state.selected!!, state.list.type, state.detail,
        onBack = {
            val external = state.externalTarget
            if (model.back() && external) onExternalBack()
        }, allowedTypes = types, onRetry = model::reloadDetail, balanceAuthorized = company.canReadInvoiceBalance(state.list.type), onRetryBalance = model::balance,
        onRetryLines = { model.lines() }, onLinesPage = model::lines, ownerCompanyId = company.company.id)
    }) }
}
