package com.example.grupodorna.ui.documents

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
import com.example.grupodorna.core.ui.components.*
import com.example.grupodorna.domain.model.*

enum class DocumentTransferStatus { DOWNLOADING, READY, ERROR }
data class DocumentsState(val status: DirectoryStatus = DirectoryStatus.PENDING,
    val rows: List<DocumentSummary> = emptyList(), val query: String = "",
    val order: WorkDocumentOrder = WorkDocumentOrder.ID_ASC, val page: Int = 0,
    val hasNext: Boolean = false, val demonstration: Boolean = false,
    val transfers: Map<Long, DocumentTransferStatus> = emptyMap())

/** The future owner supplies an authorized resource context, not a public URL or guessed association. */
@Composable
fun DocumentsScreen(companyName: String?, context: DocumentContext? = null,
    state: DocumentsState = DocumentsState(), authorized: Boolean = false,
    onQuery: (String) -> Unit = {}, onSearch: () -> Unit = {}, onOrder: (WorkDocumentOrder) -> Unit = {},
    onPage: (Int) -> Unit = {}, onRetry: (() -> Unit)? = null, onHome: () -> Unit = {},
    onDownload: ((Long) -> Unit)? = null, onOpen: ((Long) -> Unit)? = null,
    onShare: ((Long) -> Unit)? = null, selectionContent: (@Composable () -> Unit)? = null) {
    val permitted = authorized && context?.isValid() == true
    val legacy = context?.source == DocumentSource.WORK_DOCUMENTS
    val coherent = context != null && state.page in 0..100000 && state.query.length <= 100 &&
        (legacy || state.query.isEmpty()) && state.rows.all { it.matches(context) } &&
        state.rows.map { it.id }.distinct().size == state.rows.size
    val status = if (authorized && context == null) DirectoryStatus.PENDING else if (!permitted) DirectoryStatus.DENIED else if (state.status == DirectoryStatus.DATA)
        if (!coherent) DirectoryStatus.ERROR else if (state.rows.isEmpty()) DirectoryStatus.EMPTY else DirectoryStatus.DATA else state.status
    var showFilters by rememberSaveable { mutableStateOf(true) }
    val activeFilterCount = (if (state.order != WorkDocumentOrder.ID_ASC) 1 else 0) + (if (state.query.isNotEmpty()) 1 else 0)
    LazyColumn(Modifier.fillMaxSize().testTag("documents_list"), contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)) {
        if (selectionContent != null) item { selectionContent() }
        item {
            DornaSectionHeader(stringResource(R.string.nav_documentos), subtitle = companyName ?: stringResource(R.string.clients_no_company))
            if (permitted) {
                Text(stringResource(when (context.source) {
                    DocumentSource.WORK_DOCUMENTS -> R.string.documents_work_records
                    DocumentSource.WORK_FILES -> R.string.documents_work_files
                    DocumentSource.QUOTE_FILES -> R.string.documents_quote_files
                }))
                Text(stringResource(if (context.source == DocumentSource.QUOTE_FILES) R.string.documents_quote_id else R.string.documents_work_id, context.resourceId))
            }
            if (state.demonstration) Text(stringResource(R.string.clients_demo))
        }
        if (permitted && legacy) item {
            val enabled = status != DirectoryStatus.LOADING
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                DornaSearchField(
                    query = state.query,
                    onQueryChange = { if (it.length <= 100) onQuery(it) },
                    label = stringResource(R.string.documents_search),
                    enabled = enabled,
                    onSearch = onSearch,
                    onToggleFilters = { showFilters = !showFilters },
                    filtersExpanded = showFilters,
                    activeFilterCount = activeFilterCount,
                    filterToggleTag = "documents_filter_toggle"
                )
                AnimatedVisibility(
                    visible = showFilters,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    DornaFilterRow {
                        WorkDocumentOrder.entries.forEach { order ->
                            DornaFilterChip(stringResource(when (order) {
                                WorkDocumentOrder.ID_ASC -> R.string.documents_id_asc
                                WorkDocumentOrder.ID_DESC -> R.string.documents_id_desc
                                WorkDocumentOrder.NAME_ASC -> R.string.documents_name_asc
                                WorkDocumentOrder.NAME_DESC -> R.string.documents_name_desc
                                WorkDocumentOrder.DATE_ASC -> R.string.documents_date_asc
                                WorkDocumentOrder.DATE_DESC -> R.string.documents_date_desc
                            }), state.order == order, { if (state.order != order) onOrder(order) }, enabled = enabled)
                        }
                    }
                }
            }
        }
        when (status) {
            DirectoryStatus.PENDING -> item { Text(stringResource(R.string.documents_pending)) }
            DirectoryStatus.LOADING -> item { DornaLoadingState() }
            DirectoryStatus.DENIED -> item { DornaAccessState() }
            DirectoryStatus.ERROR -> item { DornaErrorState(stringResource(R.string.clients_error), onRetry = onRetry) }
            DirectoryStatus.EMPTY -> item { Text(stringResource(R.string.documents_empty)) }
            DirectoryStatus.DATA -> items(state.rows, key = { it.id }) { row -> DornaCard {
                Text(row.name, style = MaterialTheme.typography.titleMedium)
                Text(stringResource(R.string.documents_id, row.id))
                if (legacy) {
                    Text(stringResource(R.string.documents_original_type, row.type ?: stringResource(R.string.documents_type_missing)))
                    Text(stringResource(R.string.work_document_date, row.date))
                } else {
                    Text(stringResource(R.string.documents_mime, row.type.orEmpty()))
                    Text(stringResource(R.string.documents_date, row.date))
                }
                if (onDownload != null) {
                    val transfer = state.transfers[row.id]
                    OutlinedButton({ onDownload(row.id) }, enabled = transfer != DocumentTransferStatus.DOWNLOADING) {
                        Text(stringResource(R.string.documents_download_private))
                    }
                    when (transfer) {
                        DocumentTransferStatus.DOWNLOADING -> Text(stringResource(R.string.documents_downloading))
                        DocumentTransferStatus.ERROR -> Text(stringResource(R.string.documents_download_error))
                        DocumentTransferStatus.READY -> if (legacy) Text(stringResource(R.string.documents_generic_no_open))
                            else {
                                if (onOpen != null) TextButton({ onOpen(row.id) }) { Text(stringResource(R.string.documents_open_private)) }
                                if (onShare != null) TextButton({ onShare(row.id) }) { Text(stringResource(R.string.documents_share_private)) }
                            }
                        null -> Unit
                    }
                }
            } }
        }
        if (permitted && coherent && status in setOf(DirectoryStatus.DATA, DirectoryStatus.EMPTY)) item { DornaFilterRow {
            OutlinedButton({ onPage(state.page - 1) }, enabled = state.page > 0) { Text(stringResource(R.string.clients_previous)) }
            Text(stringResource(R.string.clients_page, state.page + 1))
            OutlinedButton({ onPage(state.page + 1) }, enabled = state.hasNext && state.page < 100000) { Text(stringResource(R.string.clients_next)) }
        } }
        item { TextButton(onHome) { Text(stringResource(R.string.action_home)) } }
    }
}
