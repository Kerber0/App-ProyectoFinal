package com.example.grupodorna.ui.dashboard

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.grupodorna.core.ui.components.DirectoryStatus
import com.example.grupodorna.domain.model.*
import com.example.grupodorna.navigation.AppDestination

@Composable
internal fun DashboardRoute(
    viewModel: DashboardViewModel,
    sessionState: SessionState,
    company: CompanySession?,
    onOpenModule: (AppDestination) -> Unit,
    destinations: List<AppDestination>,
    onOpenMetric: (DashboardDrilldown) -> Unit = {}
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    // Hide stale data during the frame before the context-binding effect runs.
    val current = sessionState == SessionState.SIGNED_IN && company != null && state.context == company
    DashboardScreen(onOpenModule, destinations = destinations, companyName = company?.company?.name,
        displayState = if (current) state.status else DashboardDisplayState.LOADING,
        period = if (current) state.period else DashboardPeriod.CURRENT_MONTH,
        snapshot = state.snapshot.takeIf { current }, error = state.error.takeIf { current },
        dailyCashFlowStatus = if (current) state.dailyCashFlowStatus else DirectoryStatus.PENDING,
        dailyCashFlow = state.dailyCashFlow.takeIf { current },
        onPeriodChange = viewModel::selectPeriod,
        onRetry = viewModel::reload, onOpenServerMetric = if (!current || state.snapshot?.source != DashboardSource.SERVER)
            null else { metric, dates ->
                val resource = when (metric) {
                    ServerDashboardMetric.CUSTOMER_BILLING -> DashboardResource.CLIENT_INVOICES
                    ServerDashboardMetric.SUPPLIER_BILLING -> DashboardResource.SUPPLIER_INVOICES
                    ServerDashboardMetric.REGISTERED_RECEIPTS -> DashboardResource.COLLECTIONS
                    ServerDashboardMetric.REGISTERED_PAYMENTS -> DashboardResource.PAYMENTS
                    ServerDashboardMetric.TOTAL_WORKS -> DashboardResource.WORKS
                    ServerDashboardMetric.TOTAL_QUOTES -> DashboardResource.QUOTES
                }
                onOpenMetric(DashboardDrilldown(company.company.id, resource, dates.from, dates.to))
            })
}
