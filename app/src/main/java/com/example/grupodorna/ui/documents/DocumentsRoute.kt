package com.example.grupodorna.ui.documents

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.grupodorna.R
import com.example.grupodorna.core.ui.components.*
import com.example.grupodorna.domain.model.*

@Composable
internal fun DocumentsRoute(model: DocumentsViewModel, session: SessionState, company: CompanySession?, onHome: () -> Unit) {
    val state by model.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(session, company) { model.setContext(company, session == SessionState.SIGNED_IN) }
    DisposableEffect(model) { onDispose { model.leave() } }
    val current = session == SessionState.SIGNED_IN && company?.documentSources()?.isNotEmpty() == true && state.session == company
    if (!current) DocumentsScreen(company?.company?.name, onHome = onHome)
    else DocumentsScreen(company.company.name, state.context, state.list, true,
        model::query, model::load, model::order, model::page, model::load, onHome,
        model::download, model::open, model::share, selectionContent = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                DornaFilterRow { company.documentSources().forEach { source ->
                    DornaFilterChip(stringResource(when (source) {
                        DocumentSource.WORK_DOCUMENTS -> R.string.documents_work_records
                        DocumentSource.WORK_FILES -> R.string.documents_work_files
                        DocumentSource.QUOTE_FILES -> R.string.documents_quote_files
                    }), state.source == source, { model.source(source) })
                } }
                OutlinedTextField(state.resource, model::resource, Modifier.fillMaxWidth(), singleLine = true,
                    label = { Text(stringResource(R.string.documents_resource_id)) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                val source = state.source
                val id = state.resource.takeIf { Regex("[0-9]+").matches(it) }?.toLongOrNull()
                val valid = source != null && id != null && DocumentContext(company.company.id, source, id).isValid()
                if (state.context != null && state.resource != state.context!!.resourceId.toString()) Text(stringResource(R.string.work_filters_pending))
                OutlinedButton(model::apply, enabled = valid && state.list.status != DirectoryStatus.LOADING) { Text(stringResource(R.string.documents_consult_resource)) }
                if (state.context == null) Text(stringResource(R.string.documents_select_resource))
                when (state.message) {
                    DocumentOpenResult.NO_COMPATIBLE_APP -> Text(stringResource(R.string.documents_no_app))
                    DocumentOpenResult.UNAVAILABLE -> Text(stringResource(R.string.documents_action_unavailable))
                    else -> Unit
                }
            }
        })
}
