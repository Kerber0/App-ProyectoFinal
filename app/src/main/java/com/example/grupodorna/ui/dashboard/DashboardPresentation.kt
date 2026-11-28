package com.example.grupodorna.ui.dashboard

import androidx.annotation.StringRes
import com.example.grupodorna.R
import com.example.grupodorna.core.ui.components.DirectoryStatus

typealias DashboardPeriod = com.example.grupodorna.domain.model.DashboardPeriod

@get:StringRes
val DashboardPeriod.titleRes: Int get() = when (this) {
    DashboardPeriod.CURRENT_MONTH -> R.string.dashboard_current_month
    DashboardPeriod.PREVIOUS_MONTH -> R.string.dashboard_previous_month
    DashboardPeriod.CURRENT_YEAR -> R.string.dashboard_current_year
}

enum class DashboardDisplayState { INTEGRATION_PENDING, LOADING, ERROR, EMPTY, NO_PERMISSION, DATA }

internal fun DashboardDisplayState.contentStatus(): DirectoryStatus = when (this) {
    DashboardDisplayState.INTEGRATION_PENDING -> DirectoryStatus.PENDING
    DashboardDisplayState.LOADING -> DirectoryStatus.LOADING
    DashboardDisplayState.ERROR -> DirectoryStatus.ERROR
    DashboardDisplayState.EMPTY -> DirectoryStatus.EMPTY
    DashboardDisplayState.NO_PERMISSION -> DirectoryStatus.DENIED
    DashboardDisplayState.DATA -> DirectoryStatus.DATA
}

internal enum class DashboardIndicator(@param:StringRes val titleRes: Int) {
    ACTIVE_WORKS(R.string.dashboard_active_works),
    OPEN_QUOTES(R.string.dashboard_open_quotes),
    PERIOD_BILLING(R.string.dashboard_period_billing),
    RECEIVABLE(R.string.dashboard_receivable),
    PAYABLE(R.string.dashboard_payable),
    OVERDUE_INVOICES(R.string.dashboard_overdue_invoices),
    UPCOMING_DUE_DATES(R.string.dashboard_upcoming_due_dates),
    ACTIVITY(R.string.dashboard_activity)
}
