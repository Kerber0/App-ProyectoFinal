package com.example.grupodorna.ui.treasury

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.clickable
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items

import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.semantics.Role
import com.example.grupodorna.R
import com.example.grupodorna.core.ui.components.*
import com.example.grupodorna.core.ui.formatExactDecimal
import com.example.grupodorna.domain.model.*

data class TreasuryFilters(val third: String = "", val work: String = "", val invoice: String = "",
    val from: String = "", val until: String = "")
data class TreasuryState(val kind: TreasuryKind = TreasuryKind.COLLECTIONS,
    val status: DirectoryStatus = DirectoryStatus.PENDING,
    val order: TreasuryDateOrder = TreasuryDateOrder.ASCENDING, val rows: List<TreasuryRow> = emptyList(),
    val page: Int = 0, val hasNext: Boolean = false, val demonstration: Boolean = false,
    val filters: TreasuryFilters = TreasuryFilters(), val filtersPending: Boolean = false)

internal fun TreasuryFilters.valid(kind: TreasuryKind): Boolean =
    validDocumentId(third) && validDocumentId(work) && validDocumentId(invoice) && validDocumentRange(from, until) &&
        (kind in setOf(TreasuryKind.COLLECTIONS, TreasuryKind.CUSTOMER_DUES) || work.isEmpty()) &&
        (kind in setOf(TreasuryKind.COLLECTIONS, TreasuryKind.PAYMENTS) || invoice.isEmpty())

/** Controlled read-only presentation. The owner supplies permitted sections and server ordering. */
@Composable
fun TreasuryScreen(companyName: String?, state: TreasuryState = TreasuryState(),
    allowedKinds: Set<TreasuryKind> = emptySet(), onKind: (TreasuryKind) -> Unit = {},
    onOrder: (TreasuryDateOrder) -> Unit = {}, onPage: (Int) -> Unit = {},
    onRetry: (() -> Unit)? = null, onHome: () -> Unit = {},
    onFilters: (TreasuryFilters) -> Unit = {}, onApply: () -> Unit = {}, onClear: () -> Unit = {},
    onOpenInvoice: ((InvoiceType, Long) -> Unit)? = null,
    onOpenMovement: ((Long) -> Unit)? = null) {
    val coherent = state.rows.map { it.id }.distinct().size == state.rows.size && state.rows.all {
        it.kind == state.kind && (it !is TreasuryMovement || it.kind in setOf(TreasuryKind.COLLECTIONS, TreasuryKind.PAYMENTS))
    }
    val permitted = state.kind in allowedKinds
    val status = if (!permitted) DirectoryStatus.DENIED else if (!coherent && state.status == DirectoryStatus.DATA)
        DirectoryStatus.ERROR else state.status
    val enabled = permitted && status in setOf(DirectoryStatus.DATA, DirectoryStatus.EMPTY, DirectoryStatus.ERROR)
    LazyColumn(Modifier.fillMaxSize().testTag("treasury_list"), contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)) {
        item {
            DornaSectionHeader(stringResource(R.string.treasury_title), subtitle = companyName ?: stringResource(R.string.clients_no_company))
            DornaFilterRow { TreasuryKind.entries.filter { it in allowedKinds }.forEach { kind ->
                DornaFilterChip(stringResource(kind.label), state.kind == kind, { if (state.kind != kind) onKind(kind) })
            } }
            DornaFilterRow { TreasuryDateOrder.entries.forEach { order ->
                DornaFilterChip(stringResource(if (order == TreasuryDateOrder.ASCENDING) R.string.quotes_date_asc else R.string.quotes_date_desc),
                    state.order == order, { if (state.order != order) onOrder(order) }, enabled = enabled)
            } }
            if (permitted) {
                Text(stringResource(if (state.kind in setOf(TreasuryKind.COLLECTIONS, TreasuryKind.PAYMENTS))
                    R.string.treasury_movement_note else R.string.treasury_due_note))
                Text(stringResource(R.string.quote_currency_missing))
                if (state.kind in setOf(TreasuryKind.CUSTOMER_DUES, TreasuryKind.SUPPLIER_DUES))
                    Text(stringResource(R.string.treasury_forecast_unavailable))
            }
            if (state.demonstration) Text(stringResource(R.string.clients_demo))
        }
        if (permitted) item { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            val filters = state.filters
            val customer = state.kind in setOf(TreasuryKind.COLLECTIONS, TreasuryKind.CUSTOMER_DUES)
            val movement = state.kind in setOf(TreasuryKind.COLLECTIONS, TreasuryKind.PAYMENTS)
            if (state.filtersPending) Text(stringResource(R.string.work_filters_pending))
            TreasuryFilterField(filters.third, if (customer) R.string.works_filter_client else R.string.orders_filter_supplier,
                enabled, !validDocumentId(filters.third)) { onFilters(filters.copy(third = it)) }
            if (customer) TreasuryFilterField(filters.work, R.string.quotes_filter_work, enabled, !validDocumentId(filters.work)) { onFilters(filters.copy(work = it)) }
            if (movement) TreasuryFilterField(filters.invoice, R.string.treasury_filter_invoice, enabled, !validDocumentId(filters.invoice)) { onFilters(filters.copy(invoice = it)) }
            TreasuryFilterField(filters.from, R.string.delivery_from, enabled, !validDocumentDate(filters.from), false) { onFilters(filters.copy(from = it)) }
            TreasuryFilterField(filters.until, R.string.delivery_until, enabled, !validDocumentRange(filters.from, filters.until), false) { onFilters(filters.copy(until = it)) }
            Text(stringResource(if (movement) R.string.treasury_movement_dates else R.string.treasury_due_dates))
            DornaFilterRow {
                OutlinedButton(onApply, enabled = enabled && filters.valid(state.kind), modifier = Modifier.testTag("treasury_apply")) { Text(stringResource(R.string.works_apply)) }
                TextButton(onClear, enabled = enabled) { Text(stringResource(R.string.works_clear)) }
            }
        } }
        when (status) {
            DirectoryStatus.LOADING -> item { DornaLoadingState() }
            DirectoryStatus.DENIED -> item { DornaAccessState() }
            DirectoryStatus.PENDING -> item { Text(stringResource(R.string.treasury_pending)) }
            DirectoryStatus.EMPTY -> item { Text(stringResource(R.string.treasury_empty)) }
            DirectoryStatus.ERROR -> item { DornaErrorState(stringResource(R.string.clients_error), onRetry = onRetry) }
            DirectoryStatus.DATA -> items(state.rows, key = { it.id }) { row ->
                val invoiceType = when (row) {
                    is TreasuryMovement -> if (row.kind == TreasuryKind.COLLECTIONS) InvoiceType.CLIENTE else InvoiceType.PROVEEDOR
                    is TreasuryDue -> row.type
                }
                val invoiceId = when (row) {
                    is TreasuryMovement -> row.invoiceId
                    is TreasuryDue -> row.invoiceId
                }
                val rowAction: (() -> Unit)? = if (row is TreasuryMovement && onOpenMovement != null)
                    ({ onOpenMovement(row.id) }) else onOpenInvoice?.let { open -> ({ open(invoiceType, invoiceId) }) }
                val invoiceModifier = if (rowAction != null) {
                    Modifier.testTag("treasury_open_invoice_${invoiceType.name}_${row.id}")
                        .clickable(role = Role.Button, onClick = rowAction)
                } else Modifier
                DornaCard(invoiceModifier) {
                when (row) {
                    is TreasuryMovement -> {
                        Text(stringResource(R.string.treasury_movement_id, row.id))
                        Text(stringResource(R.string.delivery_invoice_id, row.invoiceId))
                        Text(stringResource(R.string.orders_date, row.date))
                        Text(stringResource(R.string.treasury_amount, formatExactDecimal(row.amount)))
                        Text(stringResource(R.string.treasury_method, row.method?.let { stringResource(it.label) }
                            ?: stringResource(R.string.treasury_method_missing)))
                    }
                    is TreasuryDue -> {
                        DornaSectionHeader(row.number)
                        Text(stringResource(R.string.delivery_invoice_id, row.invoiceId))
                        Text(stringResource(R.string.invoice_due, row.date))
                        Text(stringResource(R.string.quote_total, formatExactDecimal(row.total)))
                        Text(stringResource(R.string.invoice_movements, row.registeredMovements?.let { formatExactDecimal(it) } ?: stringResource(R.string.invoice_value_missing)))
                        Text(stringResource(R.string.invoice_balance, row.arithmeticBalance?.let { formatExactDecimal(it) } ?: stringResource(R.string.invoice_value_missing)))
                        Text(stringResource(R.string.invoice_balance_note))
                    }
                }
            } }
        }
        if (permitted && coherent && status in setOf(DirectoryStatus.DATA, DirectoryStatus.EMPTY)) item { DornaFilterRow {
            OutlinedButton({ onPage(state.page - 1) }, enabled = state.page > 0) { Text(stringResource(R.string.clients_previous)) }
            Text(stringResource(R.string.clients_page, state.page + 1))
            OutlinedButton({ onPage(state.page + 1) }, enabled = state.hasNext) { Text(stringResource(R.string.clients_next)) }
        } }
        item { TextButton(onHome) { Text(stringResource(R.string.action_home)) } }
    }
}
@Composable
internal fun TreasuryFilterField(value: String, label: Int, enabled: Boolean, invalid: Boolean,
    numeric: Boolean = true, change: (String) -> Unit) {
    DornaFilterField(value, change, stringResource(label), enabled, invalid,
        keyboardType = if (numeric) KeyboardType.Number else KeyboardType.Text)
}
private val TreasuryKind.label: Int get() = when (this) {
    TreasuryKind.COLLECTIONS -> R.string.nav_cobros
    TreasuryKind.PAYMENTS -> R.string.nav_pagos
    TreasuryKind.CUSTOMER_DUES -> R.string.treasury_customer_dues
    TreasuryKind.SUPPLIER_DUES -> R.string.treasury_supplier_dues
}
private val TreasuryPaymentMethod.label: Int get() = when (this) {
    TreasuryPaymentMethod.EFECTIVO -> R.string.treasury_cash
    TreasuryPaymentMethod.TRANSFERENCIA -> R.string.treasury_transfer
    TreasuryPaymentMethod.TARJETA -> R.string.treasury_card
    TreasuryPaymentMethod.BIZUM -> R.string.treasury_bizum
    TreasuryPaymentMethod.CHEQUE -> R.string.treasury_cheque
}
