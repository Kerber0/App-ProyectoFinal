package com.example.grupodorna.ui.works

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.grupodorna.R
import com.example.grupodorna.core.ui.components.*

// Internal read-only presentation. No invented DTOs, employee assignments or observation text.
typealias WorkRelation = com.example.grupodorna.domain.model.WorkRelation
typealias WorkRelatedItem = com.example.grupodorna.domain.model.WorkRelatedItem
typealias WorkQuote = com.example.grupodorna.domain.model.WorkQuote
typealias WorkDocument = com.example.grupodorna.domain.model.WorkDocument
typealias WorkObservation = com.example.grupodorna.domain.model.WorkObservation
data class WorkRelatedPage<T>(val status: DirectoryStatus = DirectoryStatus.PENDING,
    val rows: List<T> = emptyList(), val page: Int = 0, val hasNext: Boolean = false)
data class WorkRelationsState(val quotes: WorkRelatedPage<WorkQuote> = WorkRelatedPage(),
    val documents: WorkRelatedPage<WorkDocument> = WorkRelatedPage(),
    val observations: WorkRelatedPage<WorkObservation> = WorkRelatedPage())
data class WorkRelationsAccess(val quotes: Boolean = false, val documents: Boolean = false, val observations: Boolean = false)

internal fun LazyListScope.workRelationsSections(workId: Long, state: WorkRelationsState, access: WorkRelationsAccess,
    onRetry: ((WorkRelation) -> Unit)?, onPage: ((WorkRelation, Int) -> Unit)?,
    onOpenQuote: ((Long, Long) -> Unit)? = null, onOpenDocuments: ((Long) -> Unit)? = null,
    onOpenObservation: ((Long) -> Unit)? = null
) {
    item(key = "work_personnel_pending") {
        DornaSectionHeader(stringResource(R.string.work_personnel))
        Text(stringResource(R.string.work_personnel_pending))
    }
    relatedSection(WorkRelation.QUOTES, R.string.work_quotes, workId, state.quotes, access.quotes, onRetry, onPage) { quote ->
        DornaCard {
            DornaSectionHeader(quote.number)
            Text(stringResource(R.string.works_state, quote.state))
            Text(stringResource(R.string.work_relation_date, quote.date))
            Text(stringResource(R.string.works_client, quote.customerId))
            Text(stringResource(R.string.work_quote_total, quote.total.toPlainString()))
            if (onOpenQuote != null) OutlinedButton({ onOpenQuote(workId, quote.id) }) {
                Text(stringResource(R.string.client_open))
            }
        }
    }
    relatedSection(WorkRelation.DOCUMENTS, R.string.work_documents, workId, state.documents, access.documents, onRetry, onPage) { document ->
        DornaCard {
            DornaSectionHeader(document.name)
            document.type?.takeIf(String::isNotBlank)?.let { Text(stringResource(R.string.supplier_type, it)) }
            Text(stringResource(R.string.work_document_date, document.uploadedAt))
            if (onOpenDocuments != null) OutlinedButton({ onOpenDocuments(workId) }) {
                Text(stringResource(R.string.documents_consult_resource))
            }
        }
    }
    relatedSection(WorkRelation.OBSERVATIONS, R.string.work_observations, workId, state.observations, access.observations, onRetry, onPage) { observation ->
        DornaCard {
            DornaSectionHeader(stringResource(R.string.work_observation_id, observation.id))
            Text(stringResource(R.string.works_state, observation.state))
            Text(stringResource(R.string.work_observation_author, observation.authorId))
            Text(stringResource(R.string.work_observation_date, observation.createdAt))
            observation.resolvedBy?.let { Text(stringResource(R.string.work_observation_resolved_by, it)) }
            observation.resolvedAt?.let { Text(stringResource(R.string.work_observation_resolved_at, it)) }
            if (onOpenObservation != null) OutlinedButton({ onOpenObservation(observation.id) }) {
                Text(stringResource(R.string.client_open))
            } else Text(stringResource(R.string.work_observation_detail_pending))
        }
    }
}

private fun <T : WorkRelatedItem> LazyListScope.relatedSection(kind: WorkRelation, title: Int, workId: Long,
    state: WorkRelatedPage<T>, authorized: Boolean, onRetry: ((WorkRelation) -> Unit)?,
    onPage: ((WorkRelation, Int) -> Unit)?, row: @Composable (T) -> Unit
) {
    item(key = "${kind}_header") { DornaSectionHeader(stringResource(title)) }
    val status = when {
        !authorized -> DirectoryStatus.DENIED
        state.status == DirectoryStatus.DATA && state.rows.any { it.workId != workId } -> DirectoryStatus.ERROR
        else -> state.status
    }
    if (status == DirectoryStatus.DATA && state.rows.isNotEmpty()) {
        state.rows.forEach { value -> item(key = "${kind}_${value.id}") { row(value) } }
    } else item(key = "${kind}_state") {
        when (status) {
            DirectoryStatus.LOADING -> DornaLoadingState()
            DirectoryStatus.ERROR -> DornaErrorState(stringResource(R.string.clients_error),
                onRetry = onRetry?.let { retry -> { retry(kind) } })
            DirectoryStatus.DENIED -> DornaAccessState(message = stringResource(R.string.work_relation_denied))
            DirectoryStatus.PENDING -> Text(stringResource(R.string.client_section_pending))
            else -> Text(stringResource(R.string.work_relation_empty))
        }
    }
    if (status in setOf(DirectoryStatus.DATA, DirectoryStatus.EMPTY) && onPage != null) item(key = "${kind}_pages") {
        DornaFilterRow(Modifier.testTag("work_${kind.name.lowercase()}_pages")) {
            OutlinedButton({ onPage(kind, state.page - 1) }, enabled = state.page > 0) { Text(stringResource(R.string.clients_previous)) }
            Text(stringResource(R.string.clients_page, state.page + 1), Modifier.padding(12.dp))
            OutlinedButton({ onPage(kind, state.page + 1) }, enabled = state.hasNext) { Text(stringResource(R.string.clients_next)) }
        }
    }
}
