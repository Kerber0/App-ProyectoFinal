package com.example.grupodorna.ui.orders

import androidx.compose.foundation.layout.*

import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.grupodorna.R
import com.example.grupodorna.core.ui.components.*
import com.example.grupodorna.core.ui.theme.GrupoDornaTheme

// Read-only purchase order presentation; no API DTO or inferred workflow status.
typealias OrderListItem = com.example.grupodorna.domain.model.PurchaseOrderSummary
enum class OrdersOrder(val label: Int) {
    ID_ASC(R.string.orders_id_asc), ID_DESC(R.string.orders_id_desc),
    NUMBER_ASC(R.string.orders_number_asc), NUMBER_DESC(R.string.orders_number_desc),
    DATE_ASC(R.string.orders_date_asc), DATE_DESC(R.string.orders_date_desc)
}
data class OrdersListState(
    val status: DirectoryStatus = DirectoryStatus.PENDING, val query: String = "",
    val order: OrdersOrder = OrdersOrder.ID_ASC, val rows: List<OrderListItem> = emptyList(),
    val page: Int = 0, val hasNext: Boolean = false, val stateFilter: String = "",
    val supplierFilter: String = "", val filtersPending: Boolean = false,
    val demonstration: Boolean = false, val isSearchPending: Boolean = false
)

internal fun validOrderFilterId(value: String): Boolean = value.isEmpty() ||
    (value.all { it in '0'..'9' } && value.toLongOrNull()?.let { it in 1..Int.MAX_VALUE.toLong() } == true)

/** Controlled presentation. Owner must replace state on user/company/permission changes. */
@Composable
fun OrdersScreen(companyName: String?, state: OrdersListState = OrdersListState(),
    onQueryChange: (String) -> Unit = {}, onSearch: () -> Unit = {},
    onOrderChange: (OrdersOrder) -> Unit = {}, onPageChange: (Int) -> Unit = {},
    onStateFilterChange: (String) -> Unit = {}, onSupplierFilterChange: (String) -> Unit = {},
    onApplyFilters: () -> Unit = {},
    onClearFilters: () -> Unit = {}, onRetry: (() -> Unit)? = null, onHome: () -> Unit = {},
    onOpenOrder: ((Long) -> Unit)? = null) {
    val activeFilterCount = (if (state.order != OrdersOrder.ID_ASC) 1 else 0) +
        (if (state.stateFilter.isNotEmpty()) 1 else 0) +
        (if (state.supplierFilter.isNotEmpty()) 1 else 0)
    val byId = state.rows.associateBy { it.id }
    DornaDirectoryList(companyName, DirectoryListState(status = state.status, query = state.query,
        rows = state.rows.map { DirectoryRow(it.id, it.number, null) }, page = state.page,
        hasNext = state.hasNext, demonstration = state.demonstration, isSearchPending = state.isSearchPending),
        DirectoryLabels(R.string.nav_pedidos, R.string.orders_pending, R.string.orders_empty,
            R.string.orders_detail_pending, R.string.orders_search), "orders_list",
        onQueryChange = onQueryChange, onSearch = onSearch, onPageChange = onPageChange,
        onRetry = onRetry, onHome = onHome, onOpenRow = onOpenOrder,
        activeFilterCount = activeFilterCount,
        onClearFilters = onClearFilters,
        orderControls = { enabled -> DornaFilterRow {
            OrdersOrder.entries.forEach { order ->
                DornaFilterChip(stringResource(order.label), state.order == order,
                    { if (state.order != order) onOrderChange(order) }, enabled = enabled)
            }
        } },
        extraFilters = { enabled -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (state.filtersPending) Text(stringResource(R.string.work_filters_pending))
            OutlinedTextField(state.stateFilter, { if (it.length <= 300) onStateFilterChange(it) },
                Modifier.fillMaxWidth(), enabled = enabled, singleLine = true,
                label = { Text(stringResource(R.string.works_filter_state)) },
                supportingText = { Text(stringResource(R.string.orders_state_help)) })
            OrderIdFilter(state.supplierFilter, R.string.orders_filter_supplier, enabled, onSupplierFilterChange)
            Text(stringResource(R.string.orders_dates_pending))
            DornaFilterRow {
                OutlinedButton(onApplyFilters, enabled = enabled && state.stateFilter.length <= 300 &&
                    validOrderFilterId(state.supplierFilter),
                    modifier = Modifier.testTag("orders_apply_filters")) { Text(stringResource(R.string.works_apply)) }
                TextButton(onClearFilters, enabled = enabled) { Text(stringResource(R.string.works_clear)) }
            }
        } }, rowInformation = { row -> byId[row.id]?.let {
            Text(stringResource(R.string.works_state, it.state))
            Text(stringResource(R.string.orders_date, it.date))
            Text(stringResource(R.string.orders_supplier_id, it.supplier.id))
            Text(stringResource(R.string.orders_supplier_code, it.supplier.code ?: ""))
            Text(it.supplier.name ?: stringResource(R.string.orders_supplier_unnamed))
            Text(stringResource(R.string.orders_total, it.total.toPlainString()))
        } })
}

@Composable
private fun OrderIdFilter(value: String, label: Int, enabled: Boolean, onChange: (String) -> Unit) {
    val invalid = !validOrderFilterId(value)
    DornaFilterField(value, onChange, stringResource(label), enabled, invalid,
        keyboardType = KeyboardType.Number,
        errorMessage = if (invalid) stringResource(R.string.orders_id_error) else null)
}

@Preview(showBackground = true)
@Composable
private fun OrdersPreview() { GrupoDornaTheme { OrdersScreen("Vista previa") } }
