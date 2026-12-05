package com.example.grupodorna.ui.deliverynotes

import androidx.compose.runtime.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.grupodorna.core.ui.components.DirectoryStatus
import com.example.grupodorna.domain.model.*

@Composable
internal fun DeliveryRoute(model: DeliveryViewModel, session: SessionState, company: CompanySession?, onHome: () -> Unit,
    onOpenInvoice: (InvoiceType, Long) -> Unit = { _, _ -> }) {
    val state by model.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(session, company) { model.setContext(company, session == SessionState.SIGNED_IN); model.activate() }
    val types = company?.deliveryTypes().orEmpty().takeIf { session == SessionState.SIGNED_IN }.orEmpty()
    val current = session == SessionState.SIGNED_IN && company != null && state.context == company && state.list.type in types
    if (!current) DeliveryNotesScreen(company?.company?.name, DeliveryNotesState(status = DirectoryStatus.DENIED), onHome = onHome)
    else if (state.selected != null) DeliveryDetailScreen(company.company.name, state.selected!!, state.list.type, state.detail,
        onBack = { model.back() }, allowedTypes = types, onRetry = model::reloadDetail, linesAuthorized = company.canRead("ARTICULOS"),
        onRetryLines = { model.lines() }, onLinesPage = model::lines,
        onOpenInvoice = { id -> onOpenInvoice(if (state.list.type == DeliveryType.CLIENTE) InvoiceType.CLIENTE else InvoiceType.PROVEEDOR, id) })
    else DeliveryNotesScreen(company.company.name, state.list, types, model::type, model::query, model::reload,
        model::order, model::page, model::stateFilter, model::thirdFilter, model::invoiceFilter, model::from, model::until,
        model::applyFilters, model::clearFilters, model::reload, onHome, model::open,
        onOpenInvoice = onOpenInvoice)
}
