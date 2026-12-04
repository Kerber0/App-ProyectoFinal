package com.example.grupodorna.ui.treasury

import androidx.compose.runtime.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.grupodorna.core.ui.components.DirectoryStatus
import com.example.grupodorna.domain.model.*

@Composable
internal fun TreasuryRoute(model: TreasuryViewModel, section: TreasurySection, session: SessionState,
    company: CompanySession?, onHome: () -> Unit,
    onOpenInvoice: (InvoiceType, Long) -> Unit = { _, _ -> }) {
    val state by model.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(session, company, section) { model.setContext(company, session == SessionState.SIGNED_IN); model.enter(section) }
    val allowed = company?.treasuryKinds().orEmpty().filter { it.belongsTo(section) }.toSet()
        .takeIf { session == SessionState.SIGNED_IN }.orEmpty()
    val current = state.context == company && session == SessionState.SIGNED_IN && state.section == section && state.list.kind in allowed
    if (!current) TreasuryScreen(company?.company?.name, TreasuryState(status = DirectoryStatus.DENIED), onHome = onHome)
    else if (state.selectedMovement != null) TreasuryMovementDetailScreen(company?.company?.name,
        state.movementDetail, { model.back() }, model::reloadMovement, onOpenInvoice)
    else TreasuryScreen(company?.company?.name, state.list, allowed, model::kind, model::order, model::page,
        model::reload, onHome, model::filters, model::applyFilters, model::clearFilters, onOpenInvoice,
        model::openMovement)
}
