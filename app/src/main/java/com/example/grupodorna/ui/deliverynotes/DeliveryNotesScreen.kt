package com.example.grupodorna.ui.deliverynotes

import androidx.compose.foundation.layout.*

import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.grupodorna.R
import com.example.grupodorna.core.ui.components.*
import com.example.grupodorna.core.ui.formatExactDecimal
import com.example.grupodorna.domain.model.*

enum class DeliveryOrder(val label: Int) {
    ID_ASC(R.string.quotes_id_asc), ID_DESC(R.string.quotes_id_desc),
    NUMBER_ASC(R.string.quotes_number_asc), NUMBER_DESC(R.string.quotes_number_desc),
    DATE_ASC(R.string.quotes_date_asc), DATE_DESC(R.string.quotes_date_desc)
}
data class DeliveryNotesState(val type: DeliveryType = DeliveryType.CLIENTE,
    val status: DirectoryStatus = DirectoryStatus.PENDING, val query: String = "",
    val order: DeliveryOrder = DeliveryOrder.ID_ASC, val rows: List<DeliveryNoteSummary> = emptyList(),
    val page: Int = 0, val hasNext: Boolean = false, val stateFilter: String = "",
    val thirdFilter: String = "", val invoiceFilter: String = "", val from: String = "", val until: String = "",
    val filtersPending: Boolean = false, val demonstration: Boolean = false, val isSearchPending: Boolean = false)

internal fun validDeliveryId(value: String) = com.example.grupodorna.domain.model.validDeliveryId(value)
internal fun validDeliveryDate(value: String) = com.example.grupodorna.domain.model.validDeliveryDate(value)
internal fun validDeliveryRange(from: String, until: String) = com.example.grupodorna.domain.model.validDeliveryRange(from, until)
/** Presentation only. Owner supplies effective types and replaces context and data. */
@Composable
fun DeliveryNotesScreen(companyName: String?, state: DeliveryNotesState = DeliveryNotesState(),
    allowedTypes: Set<DeliveryType> = emptySet(), onType: (DeliveryType) -> Unit = {},
    onQuery: (String) -> Unit = {}, onSearch: () -> Unit = {}, onOrder: (DeliveryOrder) -> Unit = {},
    onPage: (Int) -> Unit = {}, onState: (String) -> Unit = {}, onThird: (String) -> Unit = {},
    onInvoice: (String) -> Unit = {}, onFrom: (String) -> Unit = {}, onUntil: (String) -> Unit = {},
    onApply: () -> Unit = {}, onClear: () -> Unit = {}, onRetry: (() -> Unit)? = null,
    onHome: () -> Unit = {}, onOpen: ((Long) -> Unit)? = null,
    onOpenInvoice: ((InvoiceType, Long) -> Unit)? = null) {
    val permitted = state.type in allowedTypes
    val coherent = state.rows.all { it.type == state.type } && state.rows.map { it.id }.distinct().size == state.rows.size
    val status = if (!permitted) DirectoryStatus.DENIED else if (!coherent && state.status == DirectoryStatus.DATA) DirectoryStatus.ERROR else state.status
    val activeFilterCount = (if (state.order != DeliveryOrder.ID_ASC) 1 else 0) +
        (if (state.stateFilter.isNotEmpty()) 1 else 0) +
        (if (state.thirdFilter.isNotEmpty()) 1 else 0) +
        (if (state.invoiceFilter.isNotEmpty()) 1 else 0) +
        (if (state.from.isNotEmpty() || state.until.isNotEmpty()) 1 else 0)
    val byId = state.rows.associateBy { it.id }
    DornaDirectoryList(companyName, DirectoryListState(status = status, query = if (permitted) state.query else "",
        rows = if (coherent && permitted) state.rows.map { DirectoryRow(it.id, it.number, null) } else emptyList(),
        page = state.page, hasNext = state.hasNext, demonstration = state.demonstration, isSearchPending = state.isSearchPending && permitted),
        DirectoryLabels(R.string.nav_albaranes, R.string.delivery_pending, R.string.delivery_empty,
            R.string.delivery_detail_pending, R.string.delivery_search), "delivery_list",
        onQueryChange = onQuery, onSearch = onSearch, onPageChange = onPage, onRetry = onRetry, onHome = onHome, onOpenRow = onOpen,
        activeFilterCount = activeFilterCount,
        onClearFilters = onClear,
        headerContent = {
            DornaFilterRow { DeliveryType.entries.filter { it in allowedTypes }.forEach { type ->
                DornaFilterChip(stringResource(if (type == DeliveryType.CLIENTE) R.string.delivery_clients else R.string.delivery_suppliers),
                    state.type == type, { if (state.type != type) onType(type) })
            } }
        },
        orderControls = { enabled ->
            DornaFilterRow { DeliveryOrder.entries.forEach { order ->
                DornaFilterChip(stringResource(order.label), state.order == order,
                    { if (state.order != order) onOrder(order) }, enabled = enabled)
            } }
        }, extraFilters = { enabled -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (state.filtersPending) Text(stringResource(R.string.work_filters_pending))
            OutlinedTextField(state.stateFilter, { if (it.length <= 300) onState(it) }, Modifier.fillMaxWidth(),
                enabled = enabled, singleLine = true, label = { Text(stringResource(R.string.works_filter_state)) })
            DeliveryFilter(state.thirdFilter, if (state.type == DeliveryType.CLIENTE) R.string.works_filter_client else R.string.orders_filter_supplier,
                enabled, !validDeliveryId(state.thirdFilter), onThird)
            DeliveryFilter(state.invoiceFilter, R.string.delivery_invoice_filter, enabled, !validDeliveryId(state.invoiceFilter), onInvoice)
            DeliveryFilter(state.from, R.string.delivery_from, enabled, !validDeliveryDate(state.from), onFrom, false)
            DeliveryFilter(state.until, R.string.delivery_until, enabled, !validDeliveryRange(state.from, state.until), onUntil, false)
            Text(stringResource(R.string.delivery_date_help))
            DornaFilterRow {
                OutlinedButton(onApply, enabled = enabled && state.stateFilter.length <= 300 && validDeliveryId(state.thirdFilter) &&
                    validDeliveryId(state.invoiceFilter) && validDeliveryRange(state.from, state.until),
                    modifier = Modifier.testTag("delivery_apply")) { Text(stringResource(R.string.works_apply)) }
                TextButton(onClear, enabled = enabled) { Text(stringResource(R.string.works_clear)) }
            }
        } }, rowInformation = { row -> byId[row.id]?.let {
            Text(stringResource(R.string.orders_date, it.date)); Text(stringResource(R.string.works_state, it.state))
            Text(stringResource(if (it.type == DeliveryType.CLIENTE) R.string.works_client else R.string.orders_supplier_id, it.thirdParty.id))
            it.thirdParty.code?.let { code -> Text(stringResource(R.string.clients_code, code)) }
            Text(it.thirdParty.name ?: stringResource(R.string.delivery_name_missing))
            Text(stringResource(R.string.quotes_total, formatExactDecimal(it.total)))
            Text(it.invoiceId?.let { id -> stringResource(R.string.delivery_invoice_id, id) } ?: stringResource(R.string.delivery_no_invoice))
            val invoiceId = it.invoiceId
            if (invoiceId != null && onOpenInvoice != null) {
                val invoiceType = if (it.type == DeliveryType.CLIENTE) InvoiceType.CLIENTE else InvoiceType.PROVEEDOR
                OutlinedButton({ onOpenInvoice(invoiceType, invoiceId) },
                    modifier = Modifier.testTag("delivery_list_open_invoice_${it.id}")) {
                    Text(stringResource(R.string.invoice_open_action))
                }
            }
        } })
}

@Composable
private fun DeliveryFilter(value: String, label: Int, enabled: Boolean, invalid: Boolean,
    change: (String) -> Unit, numeric: Boolean = true) {
    DornaFilterField(value, change, stringResource(label), enabled, invalid,
        keyboardType = if (numeric) KeyboardType.Number else KeyboardType.Text,
        errorMessage = if (invalid) stringResource(if (numeric) R.string.orders_id_error else R.string.delivery_date_error) else null)
}
