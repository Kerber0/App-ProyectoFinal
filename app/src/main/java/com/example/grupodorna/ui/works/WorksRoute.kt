package com.example.grupodorna.ui.works

import androidx.compose.runtime.*
import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.example.grupodorna.R
import com.example.grupodorna.core.ui.messageRes
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.grupodorna.core.ui.components.DirectoryStatus
import com.example.grupodorna.core.ui.components.DornaListDetail
import com.example.grupodorna.domain.model.CompanySession
import com.example.grupodorna.domain.model.SessionState
import com.example.grupodorna.domain.repository.ConnectivityStatus

@Composable
internal fun WorksRoute(model: WorksViewModel, session: SessionState, company: CompanySession?, onHome: () -> Unit,
    onOpenQuote: (Long, Long) -> Unit = { _, _ -> }, onOpenDocuments: (Long) -> Unit = {},
    connectivityStatus: ConnectivityStatus = ConnectivityStatus.UNKNOWN,
    networkAvailableNow: (Context) -> Boolean = ::hasObservationNetwork) {
    val state by model.uiState.collectAsStateWithLifecycle()
    val appContext = LocalContext.current.applicationContext
    val online = connectivityStatus == ConnectivityStatus.VALIDATED ||
        connectivityStatus == ConnectivityStatus.UNVALIDATED
    LaunchedEffect(session, company) { model.setContext(company, session == SessionState.SIGNED_IN); model.activate() }
    val writeMessage = when (state.writeConfirmation) {
        ObservationFormMode.CREATE -> stringResource(R.string.observation_create_confirmed)
        ObservationFormMode.RESOLVE -> stringResource(R.string.observation_resolution_confirmed)
        null -> state.writeError?.let { stringResource(if (it.httpStatus == 409)
            R.string.observation_form_conflict else it.messageRes()) }
    }
    val current = session == SessionState.SIGNED_IN && company != null && state.context == company &&
        company.canRead("EMPRESA") && company.canRead("OBRAS")
    if (!current) WorksScreen(company?.company?.name, WorksListState(status = DirectoryStatus.DENIED), onHome = onHome)
    else if (state.form != null) ObservationFormScreen(company.company.name, state.selected!!, state.form!!,
        authorized = model.canWriteObservations(), online = online, writeAvailable = model.writesAvailable,
        onTextChange = model::editObservation, onSubmit = {
            // Recheck at the event boundary, before LaunchedEffect propagates any context change.
            model.setContext(company, session == SessionState.SIGNED_IN)
            model.submitObservation(networkAvailableNow(appContext))
        }, onBack = { model.back() }, error = state.writeError, retryAfterSeconds = state.retryAfterSeconds)
    else if (state.contactRelationId != null) WorkContactDetailScreen(company.company.name,
        state.contactDetail, onBack = { model.back() }, onRetry = model::reloadContact)
    else if (state.observationId != null) ObservationDetailScreen(company.company.name, state.selected!!,
        state.observationId!!, if (company.canRead("OBSERVACIONES")) state.observation else ObservationDetailState(DirectoryStatus.DENIED),
        onBack = { model.back() }, onRetry = model::reloadObservation,
        onResolve = if (model.canWriteObservations() && model.writesAvailable) ({ model.openObservationForm(ObservationFormMode.RESOLVE) }) else null,
        writeMessage = writeMessage)
    else key(company) { DornaListDetail(state.selected, list = {
        WorksScreen(company.company.name, state.list, model::query, model::reload, model::order, model::page,
            model::stateFilter, model::clientFilter, model::applyFilters, model::clearFilters, model::reload, onHome,
            model::open, selectedId=state.selected)
    }, detail = { WorkDetailScreen(company.company.name, state.detail,
        onBack = { model.back() }, onRetry = model::reloadDetail, contactsAuthorized = company.canRead("CLIENTES"),
        onRetryContacts = { model.contacts() }, onContactsPage = model::contacts, onOpenContact = model::openContact,
        relationsAccess = WorkRelationsAccess(company.canRead("PRESUPUESTOS"), company.canRead("DOCUMENTOS"), company.canRead("OBSERVACIONES")),
        onRetryRelation = model::retryRelation, onRelationPage = model::relation,
        onOpenQuote = onOpenQuote, onOpenDocuments = onOpenDocuments, onOpenObservation = model::openObservation,
        onCreateObservation = if (model.canWriteObservations() && model.writesAvailable) ({ model.openObservationForm(ObservationFormMode.CREATE) }) else null,
        writeMessage = writeMessage)
    }) }
}

private fun hasObservationNetwork(context: Context): Boolean = try {
    val manager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    manager.getNetworkCapabilities(manager.activeNetwork)?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
} catch (_: SecurityException) { false }
