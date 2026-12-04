package com.example.grupodorna.ui.treasury

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.grupodorna.R
import com.example.grupodorna.core.ui.components.*
import com.example.grupodorna.core.ui.formatExactDecimal
import com.example.grupodorna.domain.model.*
import java.math.BigDecimal

data class TreasuryForecastState(val status: DirectoryStatus = DirectoryStatus.PENDING,
    val from: String = "", val until: String = "", val type: ForecastType = ForecastType.CLIENTE,
    val applied: ForecastSelection? = null, val result: TreasuryForecast? = null,
    val page: Int = 0, val hasNext: Boolean = false, val demonstration: Boolean = false)

/** Forecast contract only: managed document IDs never stand in for economic invoice IDs. */
@Composable
fun TreasuryForecastScreen(companyId: Long?, companyName: String?, state: TreasuryForecastState = TreasuryForecastState(),
    allowedTypes: Set<InvoiceType> = emptySet(), onType: (ForecastType) -> Unit = {},
    onFrom: (String) -> Unit = {}, onUntil: (String) -> Unit = {}, onApply: () -> Unit = {},
    onPage: (Int) -> Unit = {}, onRetry: (() -> Unit)? = null, onHome: () -> Unit = {},
    onOpenInvoice: ((InvoiceType, Long) -> Unit)? = null) {
    val permitted = companyId != null && state.type.isAllowed(allowedTypes)
    val result = state.result
    val coherent = result != null && result.companyId == companyId && result.selection == state.applied &&
        result.selection.type == state.type && validForecastPeriod(result.selection.from, result.selection.until) &&
        result.rows.map { it.type to it.id }.distinct().size == result.rows.size && result.rows.all {
            it.type in allowedTypes && (state.type == ForecastType.TODOS || it.type.name == state.type.name)
        }
    val status = if (!permitted) DirectoryStatus.DENIED else if (state.status == DirectoryStatus.DATA && !coherent) DirectoryStatus.ERROR else state.status
    LazyColumn(Modifier.fillMaxSize().testTag("treasury_forecast"), contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)) {
        item {
            DornaSectionHeader(stringResource(R.string.treasury_forecast_title), subtitle = companyName ?: stringResource(R.string.clients_no_company))
            DornaFilterRow { ForecastType.entries.filter { it.isAllowed(allowedTypes) }.forEach { type ->
                DornaFilterChip(stringResource(when (type) {
                    ForecastType.CLIENTE -> R.string.invoice_clients
                    ForecastType.PROVEEDOR -> R.string.invoice_suppliers
                    ForecastType.TODOS -> R.string.treasury_all_types
                }), type == state.type, { if (type != state.type) onType(type) })
            } }
            if (permitted) {
                TreasuryFilterField(state.from, R.string.delivery_from, true, state.from.isEmpty() || !validDocumentDate(state.from), false, onFrom)
                TreasuryFilterField(state.until, R.string.delivery_until, true, !validForecastPeriod(state.from, state.until), false, onUntil)
                Text(stringResource(R.string.treasury_forecast_period))
                OutlinedButton(onApply, enabled = validForecastPeriod(state.from, state.until) && status != DirectoryStatus.LOADING,
                    modifier = Modifier.testTag("forecast_apply")) { Text(stringResource(R.string.works_apply)) }
                Text(stringResource(R.string.treasury_forecast_note))
                Text(stringResource(R.string.quote_currency_missing))
            }
            if (state.demonstration) Text(stringResource(R.string.clients_demo))
        }
        when (status) {
            DirectoryStatus.PENDING -> item { Text(stringResource(R.string.treasury_pending)) }
            DirectoryStatus.LOADING -> item { DornaLoadingState() }
            DirectoryStatus.DENIED -> item { DornaAccessState() }
            DirectoryStatus.ERROR -> item { DornaErrorState(stringResource(R.string.clients_error), onRetry = onRetry) }
            DirectoryStatus.EMPTY -> item { Text(stringResource(R.string.treasury_empty)) }
            DirectoryStatus.DATA -> {
                item { DornaCard {
                    Text(stringResource(R.string.treasury_period_totals, result!!.selection.from, result.selection.until))
                    Text(stringResource(R.string.treasury_total_records,
                        result.totalRecords?.toString() ?: stringResource(R.string.invoice_value_missing)))
                    ForecastAmount(R.string.treasury_signed_total, result.signedTotal)
                    ForecastAmount(R.string.treasury_signed_receivable, result.signedReceivable)
                    ForecastAmount(R.string.treasury_signed_payable, result.signedPayable)
                } }
                if (result!!.rows.isEmpty()) item { Text(stringResource(R.string.treasury_empty)) }
                items(result!!.rows, key = { "${it.type}_${it.id}" }) { row -> DornaCard {
                    Text(stringResource(R.string.treasury_due_id, row.id))
                    Text(stringResource(if (row.type == InvoiceType.CLIENTE) R.string.invoice_clients else R.string.invoice_suppliers))
                    row.documentId?.let { Text(stringResource(R.string.treasury_document_id, it)) }
                    row.invoiceId?.let { Text(stringResource(R.string.delivery_invoice_id, it)) }
                    row.thirdId?.let { Text(stringResource(R.string.treasury_third_id, it)) }
                    Text(row.date?.let { stringResource(R.string.invoice_due, it) } ?: stringResource(R.string.invoice_due_missing))
                    Text(stringResource(R.string.works_state, row.temporalState?.let { stringResource(when (it) {
                        ForecastTemporalState.PENDIENTE -> R.string.treasury_state_pending
                        ForecastTemporalState.VENCIDO -> R.string.treasury_state_overdue
                        ForecastTemporalState.AJUSTE -> R.string.treasury_state_adjustment
                    }) } ?: stringResource(R.string.invoice_value_missing)))
                    ForecastAmount(R.string.treasury_amount, row.amount)
                    ForecastAmount(R.string.treasury_applied, row.applied)
                    ForecastAmount(R.string.treasury_signed_balance, row.signedBalance)
                    if (row.invoiceId != null && onOpenInvoice != null) OutlinedButton({
                        onOpenInvoice(row.type, row.invoiceId)
                    }) { Text(stringResource(R.string.client_open)) }
                } }
            }
        }
        if (permitted && coherent && status == DirectoryStatus.DATA) item { DornaFilterRow {
            OutlinedButton({ onPage(state.page - 1) }, enabled = state.page > 0) { Text(stringResource(R.string.clients_previous)) }
            Text(stringResource(R.string.clients_page, state.page + 1))
            OutlinedButton({ onPage(state.page + 1) }, enabled = state.hasNext) { Text(stringResource(R.string.clients_next)) }
        } }
        item { TextButton(onHome) { Text(stringResource(R.string.action_home)) } }
    }
}
@Composable private fun ForecastAmount(label: Int, value: BigDecimal?) {
    Text(stringResource(label, value?.let { formatExactDecimal(it) } ?: stringResource(R.string.invoice_value_missing)))
}
