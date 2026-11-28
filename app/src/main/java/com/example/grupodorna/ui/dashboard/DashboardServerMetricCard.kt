package com.example.grupodorna.ui.dashboard

import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import com.example.grupodorna.R
import com.example.grupodorna.core.ui.components.*
import com.example.grupodorna.domain.model.*
import java.text.NumberFormat

internal enum class ServerDashboardMetric(val titleRes: Int) {
    CUSTOMER_BILLING(R.string.dashboard_period_billing),
    TOTAL_WORKS(R.string.dashboard_total_works), TOTAL_QUOTES(R.string.dashboard_total_quotes),
    SUPPLIER_BILLING(R.string.dashboard_supplier_billing),
    REGISTERED_RECEIPTS(R.string.dashboard_registered_receipts), REGISTERED_PAYMENTS(R.string.dashboard_registered_payments)
}

@Composable
internal fun DashboardAmountText(money: DashboardMoney) {
    Text(formatDashboardMoney(money), style = MaterialTheme.typography.bodyLarge)
    if (money.currencyCode == null) Text(stringResource(R.string.dashboard_currency_unknown),
        style = MaterialTheme.typography.labelSmall)
}

@Composable
internal fun DashboardServerMetricCard(summary: DashboardServerSummary, metric: ServerDashboardMetric,
    onOpen: (() -> Unit)? = null) {
    val title = stringResource(metric.titleRes)
    DornaCard(Modifier.testTag("dashboard_server_${metric.name}")) {
        DornaSectionHeader(title)
        when (metric) {
            ServerDashboardMetric.CUSTOMER_BILLING -> {
                DashboardAmountText(DashboardMoney(summary.customerBilling.total, null))
                Text(stringResource(R.string.dashboard_invoice_count, summary.customerBilling.invoices))
            }
            ServerDashboardMetric.TOTAL_WORKS -> Text(NumberFormat.getIntegerInstance().format(summary.totalWorks))
            ServerDashboardMetric.TOTAL_QUOTES -> Text(NumberFormat.getIntegerInstance().format(summary.totalQuotes))
            ServerDashboardMetric.SUPPLIER_BILLING -> {
                DashboardAmountText(DashboardMoney(summary.supplierBilling.total, null))
                Text(stringResource(R.string.dashboard_invoice_count, summary.supplierBilling.invoices))
            }
            ServerDashboardMetric.REGISTERED_RECEIPTS -> {
                DashboardAmountText(DashboardMoney(summary.receipts.amount, null))
                Text(stringResource(R.string.dashboard_movement_count, summary.receipts.movements))
            }
            ServerDashboardMetric.REGISTERED_PAYMENTS -> {
                DashboardAmountText(DashboardMoney(summary.payments.amount, null))
                Text(stringResource(R.string.dashboard_movement_count, summary.payments.movements))
            }
        }
        if (onOpen != null) TextButton(onOpen,
            modifier = Modifier.testTag("dashboard_open_${metric.name}")) {
            Text("${stringResource(R.string.client_open)}: $title")
        }
    }
}
