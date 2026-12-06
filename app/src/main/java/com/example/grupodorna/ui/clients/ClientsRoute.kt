package com.example.grupodorna.ui.clients

import androidx.compose.runtime.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.example.grupodorna.domain.model.CompanySession
import com.example.grupodorna.domain.model.SessionState
import com.example.grupodorna.core.ui.components.DornaListDetail

@Composable
internal fun ClientsRoute(model: ClientsViewModel, session: SessionState, company: CompanySession?, onHome: () -> Unit) {
    val state by model.uiState.collectAsStateWithLifecycle()
    val lifecycle=LocalLifecycleOwner.current.lifecycle
    DisposableEffect(model,lifecycle) {
        val observer=LifecycleEventObserver { _,event -> if(event==Lifecycle.Event.ON_RESUME) model.recheckRefresh() }
        lifecycle.addObserver(observer)
        model.recheckRefresh()
        onDispose { lifecycle.removeObserver(observer) }
    }
    LaunchedEffect(session, company) {
        model.setContext(company, session == SessionState.SIGNED_IN)
        model.recheckRefresh()
        model.activate()
    }
    LaunchedEffect(state.list.offline) {
        if (state.list.offline != null) model.back()
    }
    val current = session == SessionState.SIGNED_IN && company != null && state.context == company &&
        company.canRead("EMPRESA") && company.canRead("CLIENTES")
    if (!current) ClientsScreen(company?.company?.name,
        ClientsListState(status = ClientsStatus.DENIED), onHome = onHome)
    else key(company) { DornaListDetail(state.selected.takeIf { state.list.offline == null }, list = {
        ClientsScreen(company.company.name, state.list, model::query, model::reload,
            model::order, model::page, model::reload, onHome, model::open,
            onCancelRefresh=model::cancelRefresh, selectedId=state.selected)
    }, detail = { ClientDetailScreen(company.company.name, state.detail,
        onBack = { model.back() }, onRetry = model::reloadDetail,
        onRetryContacts = { model.contacts() }, onRetryAddresses = { model.addresses() },
        onContactsPage = model::contacts, onAddressesPage = model::addresses)
    }) }
}
