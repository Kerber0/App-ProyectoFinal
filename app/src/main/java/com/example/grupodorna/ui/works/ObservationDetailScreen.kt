package com.example.grupodorna.ui.works

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import com.example.grupodorna.R
import com.example.grupodorna.core.ui.components.*
import com.example.grupodorna.domain.model.WorkObservationDetail

data class ObservationDetailState(val status: DirectoryStatus = DirectoryStatus.PENDING,
    val detail: WorkObservationDetail? = null)

@Composable
fun ObservationDetailScreen(companyName: String?, workId: Long, observationId: Long,
    state: ObservationDetailState, onBack: () -> Unit, onRetry: (() -> Unit)? = null,
    onResolve: (() -> Unit)? = null, writeMessage: String? = null) {
    BackHandler(onBack = onBack)
    LazyColumn(Modifier.fillMaxSize().testTag("observation_detail"), contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)) {
        item {
            TextButton(onBack) { Text(stringResource(R.string.observation_back)) }
            DornaSectionHeader(stringResource(R.string.work_observation_id, observationId),
                subtitle = companyName ?: stringResource(R.string.clients_no_company))
            Text(stringResource(R.string.observation_work, workId))
            writeMessage?.let { Text(it, Modifier.semantics { liveRegion = LiveRegionMode.Polite }) }
        }
        val value = state.detail
        if (state.status == DirectoryStatus.DATA && value != null && value.summary.id == observationId && value.summary.workId == workId) {
            item { DornaCard {
                if (value.summary.state == "ABIERTA") onResolve?.let {
                    TextButton(onClick = it) { Text(stringResource(R.string.observation_form_resolve)) }
                }
                Text(stringResource(R.string.works_state, value.summary.state))
                Text(stringResource(R.string.work_observation_author, value.summary.authorId))
                Text(stringResource(R.string.work_observation_date, value.summary.createdAt))
                DornaSectionHeader(stringResource(R.string.observation_text))
                Text(value.text)
                value.summary.resolvedBy?.let { Text(stringResource(R.string.work_observation_resolved_by, it)) }
                value.summary.resolvedAt?.let { Text(stringResource(R.string.work_observation_resolved_at, it)) }
                value.resolution?.let {
                    DornaSectionHeader(stringResource(R.string.observation_resolution)); Text(it)
                }
            } }
        } else item {
            when (state.status) {
                DirectoryStatus.LOADING -> DornaLoadingState()
                DirectoryStatus.DENIED -> DornaAccessState(message = stringResource(R.string.observation_denied))
                DirectoryStatus.PENDING -> Text(stringResource(R.string.client_section_pending))
                else -> DornaErrorState(stringResource(R.string.observation_error), onRetry = onRetry)
            }
        }
    }
}
