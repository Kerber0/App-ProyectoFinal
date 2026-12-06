package com.example.grupodorna.ui.clients

import androidx.compose.runtime.Composable
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.res.stringResource
import com.example.grupodorna.domain.model.ClientsOfflineCopy
import java.text.DateFormat
import java.util.Date
import com.example.grupodorna.R
import com.example.grupodorna.core.ui.components.*

// Presentation models only: not DTOs or an alternative source of effective permissions.
typealias ClientsStatus = DirectoryStatus
typealias ClientsOrder = com.example.grupodorna.domain.model.ClientsOrder
typealias ClientListItem = com.example.grupodorna.domain.model.ClientListItem
data class ClientsListState(
    val status: ClientsStatus = ClientsStatus.PENDING,
    val query: String = "",
    val order: ClientsOrder = ClientsOrder.NAME_ASC,
    val rows: List<ClientListItem> = emptyList(),
    val page: Int = 0,
    val hasNext: Boolean = false,
    val demonstration: Boolean = false,
    val isSearchPending: Boolean = false,
    val offline: ClientsOfflineCopy? = null,
    val offlineUnavailable: Boolean = false,
    val refresh: ClientsRefreshState = ClientsRefreshState()
)

/** Controlled list; the owner replaces the whole state on company/account changes. */
@Composable
fun ClientsScreen(
    companyName: String?,
    state: ClientsListState = ClientsListState(),
    onQueryChange: (String) -> Unit = {},
    onSearch: () -> Unit = {},
    onOrderChange: (ClientsOrder) -> Unit = {},
    onPageChange: (Int) -> Unit = {},
    onRetry: (() -> Unit)? = null,
    onHome: () -> Unit = {},
    onOpenClient: ((Long) -> Unit)? = null,
    onCancelRefresh: (() -> Unit)? = null,
    selectedId: Long? = null
) {
    DornaDirectoryList(companyName, DirectoryListState(
        status = state.status, query = state.query,
        order = if (state.order == ClientsOrder.NAME_ASC) DirectoryOrder.NAME_ASC else DirectoryOrder.CODE_ASC,
        rows = state.rows.map { DirectoryRow(it.id, it.name, it.code) }, page = state.page,
        hasNext = state.hasNext, demonstration = state.demonstration, isSearchPending = state.isSearchPending,
        offlineCopy = state.offline != null, refreshing = state.refresh.phase == ClientsRefreshPhase.RUNNING),
        DirectoryLabels(R.string.nav_clientes, R.string.clients_pending,
            if(state.offline!=null) R.string.clients_offline_empty else R.string.clients_empty,
            if(state.offline!=null) R.string.clients_offline_detail else R.string.clients_detail_pending,
            emptyMessage=if(state.offline!=null) R.string.clients_offline_scope else R.string.clients_empty_message),
        "clients_list", onQueryChange, onSearch,
        { onOrderChange(if (it == DirectoryOrder.NAME_ASC) ClientsOrder.NAME_ASC else ClientsOrder.CODE_ASC) },
        onPageChange, if(state.refresh.phase==ClientsRefreshPhase.WAITING) null else onRetry,
        onHome, if(state.offline==null) onOpenClient else null,
        headerContent={
            if(state.offline==null && state.status in setOf(ClientsStatus.DATA,ClientsStatus.EMPTY))
                TextButton(onSearch) { Text(stringResource(R.string.clients_refresh)) }
            if(state.status==ClientsStatus.LOADING) Text(stringResource(R.string.clients_refresh_loading))
            if(state.status==ClientsStatus.LOADING && onCancelRefresh!=null)
                TextButton(onCancelRefresh) { Text(stringResource(R.string.clients_refresh_cancel)) }
            ClientsRefreshNote(state.refresh)
            state.offline?.let { copy ->
                Text(stringResource(R.string.clients_offline_title))
                Text(stringResource(R.string.clients_offline_date,DateFormat.getDateTimeInstance(DateFormat.MEDIUM,DateFormat.SHORT)
                    .format(Date(copy.savedAtUtcMillis))))
                Text(stringResource(R.string.clients_offline_scope))
                TextButton(onSearch) { Text(stringResource(R.string.clients_offline_reload)) }
            }
            if(state.offlineUnavailable) Text(stringResource(R.string.clients_offline_unavailable))
        },controlsEnabled=state.offline==null && state.refresh.phase!=ClientsRefreshPhase.WAITING,
        selectedId=selectedId)
}
