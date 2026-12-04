package com.example.grupodorna.ui.treasury

import androidx.compose.runtime.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.grupodorna.core.ui.components.DirectoryStatus
import com.example.grupodorna.domain.model.*

@Composable
internal fun TreasuryForecastRoute(model: TreasuryForecastViewModel, session: SessionState,
    company: CompanySession?, onHome: () -> Unit, onOpenInvoice: (InvoiceType, Long) -> Unit) {
    val state by model.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(session, company) { model.setContext(company, session == SessionState.SIGNED_IN) }
    val current = session == SessionState.SIGNED_IN && company != null && state.context == company
    val screen = if (current) state.screen else TreasuryForecastState(status = DirectoryStatus.DENIED)
    TreasuryForecastScreen(company?.company?.id, company?.company?.name, screen,
        company?.forecastInvoiceTypes().orEmpty().takeIf { current }.orEmpty(), model::type,
        model::from, model::until, model::apply, model::page, model::reload, onHome,
        onOpenInvoice = onOpenInvoice)
}
