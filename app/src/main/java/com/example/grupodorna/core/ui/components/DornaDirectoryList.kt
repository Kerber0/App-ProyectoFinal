package com.example.grupodorna.core.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.grupodorna.R
import com.example.grupodorna.core.ui.uiSemantics
import com.example.grupodorna.core.ui.DornaUiStatus
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected

enum class DirectoryStatus { PENDING, LOADING, DATA, EMPTY, ERROR, DENIED }
enum class DirectoryOrder { NAME_ASC, CODE_ASC }
// Read-only presentation values; they do not grant permissions or describe a network contract.
typealias DirectoryRow = com.example.grupodorna.domain.model.DirectoryEntry
data class DirectoryListState(
    val status: DirectoryStatus = DirectoryStatus.PENDING,
    val query: String = "", val order: DirectoryOrder = DirectoryOrder.NAME_ASC,
    val rows: List<DirectoryRow> = emptyList(), val page: Int = 0, val hasNext: Boolean = false,
    val demonstration: Boolean = false, val isSearchPending: Boolean = false,
    val offlineCopy: Boolean = false, val refreshing: Boolean = false
)
data class DirectoryLabels(val title: Int, val pending: Int, val empty: Int, val detailPending: Int,
    val search: Int = R.string.clients_search, val nameOrder: Int = R.string.clients_order_name,
    val emptyMessage: Int = R.string.clients_empty_message)

/** Shared rendering for read-only directories. All state and callbacks belong to the caller. */
@Composable
fun DornaDirectoryList(
    companyName: String?, state: DirectoryListState, labels: DirectoryLabels, listTag: String,
    onQueryChange: (String) -> Unit = {}, onSearch: () -> Unit = {},
    onOrderChange: (DirectoryOrder) -> Unit = {}, onPageChange: (Int) -> Unit = {},
    onRetry: (() -> Unit)? = null, onHome: () -> Unit = {}, onOpenRow: ((Long) -> Unit)? = null,
    extraFilters: @Composable (enabled: Boolean) -> Unit = {},
    rowInformation: @Composable (DirectoryRow) -> Unit = {},
    orderControls: (@Composable (enabled: Boolean) -> Unit)? = null,
    controlsEnabled: Boolean = true,
    selectedId: Long? = null,
    extraFilterItems: (LazyListScope.(enabled: Boolean) -> Unit)? = null,
    activeFilterCount: Int = 0,
    onClearFilters: (() -> Unit)? = null,
    filterToggleTag: String? = "${listTag}_filter_toggle",
    headerContent: (@Composable () -> Unit)? = null
) {
    var showFilters by rememberSaveable { mutableStateOf(false) }
    val semantics = state.status.uiSemantics(offlineCopy = state.offlineCopy, refreshing = state.refreshing)
    val statusDescription = when (semantics.status) {
        DornaUiStatus.OFFLINE -> stringResource(R.string.clients_offline_title)
        DornaUiStatus.REFRESHING -> stringResource(R.string.clients_refresh_loading)
        else -> null
    }
    val available = controlsEnabled && ((state.isSearchPending && state.status == DirectoryStatus.LOADING) ||
        state.status in setOf(DirectoryStatus.DATA, DirectoryStatus.EMPTY, DirectoryStatus.ERROR))
    val searchAvailable = controlsEnabled && state.status in setOf(DirectoryStatus.LOADING,
        DirectoryStatus.DATA, DirectoryStatus.EMPTY, DirectoryStatus.ERROR)
    LazyColumn(Modifier.fillMaxSize().testTag(listTag).semantics {
        if (statusDescription != null) stateDescription = statusDescription
    }, contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)) {
        item { DornaSectionHeader(stringResource(labels.title),
            subtitle = companyName ?: stringResource(R.string.clients_no_company)) }
        if (headerContent != null) item { headerContent() }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                DornaSearchTriggerBar(
                    expanded = showFilters,
                    onToggle = { showFilters = !showFilters },
                    query = state.query,
                    activeFilterCount = activeFilterCount,
                    enabled = searchAvailable,
                    onClear = onClearFilters,
                    toggleTag = "${listTag}_search_toggle"
                )
                AnimatedVisibility(
                    visible = showFilters,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        DornaSearchField(
                            query = state.query,
                            onQueryChange = { if (it.length <= 100) onQueryChange(it) },
                            label = stringResource(labels.search),
                            enabled = searchAvailable,
                            onSearch = onSearch,
                            onToggleFilters = { showFilters = false },
                            filtersExpanded = showFilters,
                            activeFilterCount = activeFilterCount,
                            filterToggleTag = filterToggleTag
                        )
                        if (orderControls != null) orderControls(available) else DornaFilterRow {
                            DirectoryOrder.entries.forEach { order ->
                                DornaFilterChip(stringResource(if (order == DirectoryOrder.NAME_ASC)
                                    labels.nameOrder else R.string.clients_order_code), state.order == order,
                                    { if (order != state.order) onOrderChange(order) }, enabled = available)
                            }
                        }
                        if (extraFilterItems == null) extraFilters(available)
                    }
                }
                if (activeFilterCount > 0 && onClearFilters != null) {
                    DornaFilterRow {
                        Text(
                            text = stringResource(R.string.filters_active_count, activeFilterCount),
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                        TextButton(onClick = onClearFilters, enabled = available) {
                            Text(stringResource(R.string.filters_reset))
                        }
                    }
                }
            }
        }
        if (showFilters) extraFilterItems?.invoke(this, available)
        if (state.demonstration) item {
            Text(stringResource(R.string.clients_demo), color = MaterialTheme.colorScheme.error)
        }
        when (semantics.content) {
            DirectoryStatus.PENDING -> item { DornaEmptyState(stringResource(labels.pending),
                stringResource(R.string.clients_pending_message)) }
            DirectoryStatus.LOADING -> item {
                DornaLoadingState(message = stringResource(R.string.directory_loading_page, state.page + 1))
            }
            DirectoryStatus.DENIED -> item { DornaAccessState() }
            DirectoryStatus.ERROR -> item {
                DornaErrorState(stringResource(R.string.directory_page_error, state.page + 1), onRetry = onRetry)
            }
            DirectoryStatus.EMPTY -> item { DornaEmptyState(stringResource(labels.empty),
                stringResource(labels.emptyMessage)) }
            DirectoryStatus.DATA -> items(state.rows, key = { it.id }) { row ->
                DornaCard(Modifier.semantics { if (selectedId != null) selected = row.id == selectedId }) {
                    Text(row.name ?: stringResource(R.string.client_name_missing), style = MaterialTheme.typography.titleMedium)
                    row.code?.let { Text(stringResource(R.string.clients_code, it)) }
                    if (row.id == selectedId) Text(stringResource(R.string.directory_selected),
                        style = MaterialTheme.typography.labelMedium)
                    rowInformation(row)
                    if (onOpenRow != null) {
                        val actionLabel = stringResource(R.string.directory_open_description,
                            row.name ?: row.code ?: stringResource(R.string.client_name_missing))
                        TextButton({ onOpenRow(row.id) }, modifier = Modifier.semantics { contentDescription = actionLabel }) {
                            Text(stringResource(R.string.client_open))
                        }
                    }
                    else Text(stringResource(labels.detailPending), style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        if (state.status in setOf(DirectoryStatus.DATA, DirectoryStatus.EMPTY)) item {
            DornaFilterRow {
                OutlinedButton({ onPageChange(state.page - 1) }, enabled = controlsEnabled && state.page > 0) {
                    Text(stringResource(R.string.clients_previous))
                }
                Text(stringResource(R.string.clients_page, state.page + 1), Modifier.padding(12.dp))
                OutlinedButton({ onPageChange(state.page + 1) }, enabled = controlsEnabled && state.hasNext) {
                    Text(stringResource(R.string.clients_next))
                }
            }
        }
        item { TextButton(onHome) { Text(stringResource(R.string.action_home)) } }
    }
}
