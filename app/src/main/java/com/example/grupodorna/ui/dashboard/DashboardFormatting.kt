package com.example.grupodorna.ui.dashboard

import com.example.grupodorna.domain.model.DashboardMoney
import com.example.grupodorna.domain.model.DashboardSnapshot
import java.text.NumberFormat
import java.util.Currency
import java.util.Locale

internal fun formatDashboardMoney(money: DashboardMoney, locale: Locale = Locale.getDefault()): String =
    (if (money.currencyCode == null) NumberFormat.getNumberInstance(locale) else NumberFormat.getCurrencyInstance(locale)).apply {
        money.currencyCode?.let { currency = Currency.getInstance(it) }
        minimumFractionDigits = if (money.currencyCode == null) 2 else currency.defaultFractionDigits.coerceAtLeast(0)
        maximumFractionDigits = maxOf(minimumFractionDigits, money.value.scale().coerceAtLeast(0))
    }.format(money.value)

internal fun DashboardSnapshot.moneyFor(indicator: DashboardIndicator): DashboardMoney? = when (indicator) {
    DashboardIndicator.PERIOD_BILLING -> periodBilling
    DashboardIndicator.RECEIVABLE -> receivable
    DashboardIndicator.PAYABLE -> payable
    else -> null
}

internal fun DashboardSnapshot.displayValue(indicator: DashboardIndicator): String? {
    val count = when (indicator) {
        DashboardIndicator.ACTIVE_WORKS -> activeWorks
        DashboardIndicator.OPEN_QUOTES -> openQuotes
        DashboardIndicator.OVERDUE_INVOICES -> overdueInvoices
        DashboardIndicator.UPCOMING_DUE_DATES -> upcomingDueDates
        else -> null
    }
    if (count != null) return NumberFormat.getIntegerInstance().format(count)
    return when (indicator) {
        DashboardIndicator.PERIOD_BILLING -> periodBilling?.let { formatDashboardMoney(it) }
        DashboardIndicator.RECEIVABLE -> receivable?.let { formatDashboardMoney(it) }
        DashboardIndicator.PAYABLE -> payable?.let { formatDashboardMoney(it) }
        DashboardIndicator.ACTIVITY -> activitySummary
        else -> null
    }
}
