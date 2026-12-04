package com.example.grupodorna.ui.works

import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.grupodorna.R
import com.example.grupodorna.core.ui.components.*

// The relation ID and the nested contact ID are distinct, and neither implies privileges.
typealias WorkContactEntry = com.example.grupodorna.domain.model.WorkContactEntry
data class WorkContactsState(val status: DirectoryStatus = DirectoryStatus.PENDING,
    val entries: List<WorkContactEntry> = emptyList(), val page: Int = 0, val hasNext: Boolean = false)

internal fun LazyListScope.workContactsSection(state: WorkContactsState, authorized: Boolean,
    onRetry: (() -> Unit)?, onPage: ((Int) -> Unit)?, onOpen: ((Long) -> Unit)?
) {
    item(key = "work_contacts_header") { DornaSectionHeader(stringResource(R.string.work_contacts_title)) }
    val status = if (authorized) state.status else DirectoryStatus.DENIED
    if (status == DirectoryStatus.DATA && state.entries.isNotEmpty()) {
        state.entries.forEach { entry ->
            item(key = "work_contact_${entry.id}") {
                DornaContactCard(entry.contact, entry.role,
                    Modifier.testTag("work_contact_${entry.id}"), onOpen?.let { open -> { open(entry.id) } })
            }
        }
    } else item(key = "work_contacts_state") {
        when (status) {
            DirectoryStatus.LOADING -> DornaLoadingState()
            DirectoryStatus.ERROR -> DornaErrorState(stringResource(R.string.clients_error), onRetry = onRetry)
            DirectoryStatus.DENIED -> DornaAccessState(message = stringResource(R.string.work_contacts_denied))
            DirectoryStatus.PENDING -> Text(stringResource(R.string.client_section_pending))
            else -> Text(stringResource(R.string.work_contacts_empty))
        }
    }
    if (status in setOf(DirectoryStatus.DATA, DirectoryStatus.EMPTY) && onPage != null) item(key = "work_contacts_pages") {
        DornaFilterRow(Modifier.testTag("work_contacts_pages")) {
            OutlinedButton({ onPage(state.page - 1) }, enabled = state.page > 0) { Text(stringResource(R.string.clients_previous)) }
            Text(stringResource(R.string.clients_page, state.page + 1), Modifier.padding(12.dp))
            OutlinedButton({ onPage(state.page + 1) }, enabled = state.hasNext) { Text(stringResource(R.string.clients_next)) }
        }
    }
}
