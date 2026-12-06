package com.example.grupodorna.ui.quotes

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

// Reuse the existing read-only quote summary; no API DTO or inferred status catalogue.
typealias QuoteListItem = com.example.grupodorna.domain.model.WorkQuote
enum class QuotesOrder(val label: Int) {
    ID_ASC(R.string.quotes_id_asc), ID_DESC(R.string.quotes_id_desc),
    NUMBER_ASC(R.string.quotes_number_asc), NUMBER_DESC(R.string.quotes_number_desc),
    DATE_ASC(R.string.quotes_date_asc), DATE_DESC(R.string.quotes_date_desc)
}
data class QuotesListState(
    val status: DirectoryStatus = DirectoryStatus.PENDING, val query: String = "",
    val order: QuotesOrder = QuotesOrder.ID_ASC, val rows: List<QuoteListItem> = emptyList(),
    val page: Int = 0, val hasNext: Boolean = false, val stateFilter: String = "",
    val clientFilter: String = "", val workFilter: String = "", val filtersPending: Boolean = false,
    val demonstration: Boolean = false, val isSearchPending: Boolean = false
)

internal fun validQuoteFilterId(value: String): Boolean = value.isEmpty() ||
    (value.all { it in '0'..'9' } && value.toLongOrNull()?.let { it in 1..Int.MAX_VALUE.toLong() } == true)

/** Controlled presentation. Owner must replace state on user/company/permission changes. */
@Composable
fun QuotesScreen(companyName: String?, state: QuotesListState = QuotesListState(),
    onQueryChange: (String) -> Unit = {}, onSearch: () -> Unit = {},
    onOrderChange: (QuotesOrder) -> Unit = {}, onPageChange: (Int) -> Unit = {},
    onStateFilterChange: (String) -> Unit = {}, onClientFilterChange: (String) -> Unit = {},
    onWorkFilterChange: (String) -> Unit = {}, onApplyFilters: () -> Unit = {},
    onClearFilters: () -> Unit = {}, onRetry: (() -> Unit)? = null, onHome: () -> Unit = {},
    onOpenQuote: ((Long) -> Unit)? = null) {
    val activeFilterCount = (if (state.order != QuotesOrder.ID_ASC) 1 else 0) +
        (if (state.stateFilter.isNotEmpty()) 1 else 0) +
        (if (state.clientFilter.isNotEmpty()) 1 else 0) +
        (if (state.workFilter.isNotEmpty()) 1 else 0)
    val byId = state.rows.associateBy { it.id }
    DornaDirectoryList(companyName, DirectoryListState(status = state.status, query = state.query,
        rows = state.rows.map { DirectoryRow(it.id, it.number, null) }, page = state.page,
        hasNext = state.hasNext, demonstration = state.demonstration, isSearchPending = state.isSearchPending),
        DirectoryLabels(R.string.nav_presupuestos, R.string.quotes_pending, R.string.quotes_empty,
            R.string.quotes_detail_pending, R.string.quotes_search), "quotes_list",
        onQueryChange = onQueryChange, onSearch = onSearch, onPageChange = onPageChange,
        onRetry = onRetry, onHome = onHome, onOpenRow = onOpenQuote,
        activeFilterCount = activeFilterCount,
        onClearFilters = onClearFilters,
        orderControls = { enabled -> DornaFilterRow {
            QuotesOrder.entries.forEach { order ->
                DornaFilterChip(stringResource(order.label), state.order == order,
                    { if (state.order != order) onOrderChange(order) }, enabled = enabled)
            }
        } },
        extraFilterItems = { enabled ->
            item { if (state.filtersPending) Text(stringResource(R.string.work_filters_pending)) }
            item {
                OutlinedTextField(state.stateFilter, { if (it.length <= 300) onStateFilterChange(it) },
                    Modifier.fillMaxWidth(), enabled = enabled, singleLine = true,
                    label = { Text(stringResource(R.string.works_filter_state)) },
                    supportingText = { Text(stringResource(R.string.quotes_state_help)) })
            }
            item { QuoteIdFilter(state.clientFilter, R.string.works_filter_client, enabled, onClientFilterChange) }
            item { QuoteIdFilter(state.workFilter, R.string.quotes_filter_work, enabled, onWorkFilterChange) }
            item { Text(stringResource(R.string.quotes_dates_pending)) }
            item { DornaFilterRow {
                OutlinedButton(onApplyFilters, enabled = enabled && state.stateFilter.length <= 300 &&
                    validQuoteFilterId(state.clientFilter) && validQuoteFilterId(state.workFilter),
                    modifier = Modifier.testTag("quotes_apply_filters")) { Text(stringResource(R.string.works_apply)) }
                TextButton(onClearFilters, enabled = enabled) { Text(stringResource(R.string.works_clear)) }
            } }
        }, rowInformation = { row -> byId[row.id]?.let {
            Text(stringResource(R.string.works_state, it.state))
            Text(stringResource(R.string.quotes_date, it.date))
            Text(stringResource(R.string.works_client, it.customerId))
            it.workId?.let { work -> Text(stringResource(R.string.observation_work, work)) }
                ?: Text(stringResource(R.string.quotes_no_work))
            Text(stringResource(R.string.quotes_total, formatQuoteDecimal(it.total)))
        } })
}

@Composable
private fun QuoteIdFilter(value: String, label: Int, enabled: Boolean, onChange: (String) -> Unit) {
    val invalid = !validQuoteFilterId(value)
    DornaFilterField(value, onChange, stringResource(label), enabled, invalid,
        keyboardType = KeyboardType.Number,
        errorMessage = if (invalid) stringResource(R.string.quotes_id_error) else null)
}

@Preview(showBackground = true)
@Composable
private fun QuotesPreview() { GrupoDornaTheme { QuotesScreen("Vista previa") } }
