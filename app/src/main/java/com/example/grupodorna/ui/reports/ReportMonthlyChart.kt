package com.example.grupodorna.ui.reports

import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.grupodorna.R
import com.example.grupodorna.domain.model.*

/** Prepared presentation; the route must check current permissions before passing a result. */
@Composable
fun ReportMonthlyChart(result: ReportResult, expected: ReportSelection, modifier: Modifier = Modifier) {
    val series = result.monthlySeries(expected)
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (series == null) {
            Text(stringResource(R.string.report_chart_unavailable))
        } else {
            Text(stringResource(R.string.report_chart_company, series.selection.companyId))
            Text(stringResource(R.string.reports_applied_period, series.selection.from, series.selection.until))
            Text(stringResource(if (series.criterion == ReportCriterion.FACTURAS_POR_FECHA_EMISION)
                R.string.reports_billing_criterion else R.string.reports_movement_criterion))
            ReportBarChart(stringResource(when (series.metric) {
                ReportChartMetric.CLIENT_BILLING_TOTAL -> R.string.report_chart_client_billing
                ReportChartMetric.SUPPLIER_BILLING_TOTAL -> R.string.report_chart_supplier_billing
                ReportChartMetric.COLLECTION_AMOUNT -> R.string.report_chart_collections
                ReportChartMetric.PAYMENT_AMOUNT -> R.string.report_chart_payments
            }), stringResource(R.string.reports_no_currency_note), series.points)
        }
    }
}
