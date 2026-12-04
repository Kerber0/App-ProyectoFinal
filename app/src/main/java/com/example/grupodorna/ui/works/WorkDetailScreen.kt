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

// Internal presentation, not DTOs. Address matches the existing documented Direccion shape.
typealias WorkAddress = com.example.grupodorna.domain.model.ClientAddress
typealias WorkDetail = com.example.grupodorna.domain.model.WorkDetail
data class WorkDetailState(val status: DirectoryStatus = DirectoryStatus.PENDING,
    val detail: WorkDetail? = null, val demonstration: Boolean = false,
    val contacts: WorkContactsState = WorkContactsState(), val relations: WorkRelationsState = WorkRelationsState())

@Composable
fun WorkDetailScreen(companyName: String?, state: WorkDetailState = WorkDetailState(),
    onBack: () -> Unit, onRetry: (() -> Unit)? = null,
    contactsAuthorized: Boolean = false, onRetryContacts: (() -> Unit)? = null,
    onContactsPage: ((Int) -> Unit)? = null, onOpenContact: ((Long) -> Unit)? = null,
    relationsAccess: WorkRelationsAccess = WorkRelationsAccess(),
    onRetryRelation: ((WorkRelation) -> Unit)? = null, onRelationPage: ((WorkRelation, Int) -> Unit)? = null,
    onOpenQuote: ((Long, Long) -> Unit)? = null, onOpenDocuments: ((Long) -> Unit)? = null,
    onOpenObservation: ((Long) -> Unit)? = null,
    onCreateObservation: (() -> Unit)? = null, writeMessage: String? = null,
    onOpenResponsible: ((Long) -> Unit)? = null
) {
    BackHandler(onBack = onBack)
    LazyColumn(Modifier.fillMaxSize().testTag("work_detail"), contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)) {
        item {
            TextButton(onBack) { Text(stringResource(R.string.client_back)) }
            DornaSectionHeader(stringResource(R.string.work_detail_title),
                subtitle = companyName ?: stringResource(R.string.clients_no_company))
            if (state.demonstration) Text(stringResource(R.string.clients_demo))
        }
        val work = state.detail
        if (state.status == DirectoryStatus.DATA && work != null) {
            item {
                writeMessage?.let { Text(it, Modifier.semantics { liveRegion = LiveRegionMode.Polite }) }
                onCreateObservation?.let { TextButton(onClick = it) { Text(stringResource(R.string.observation_form_create)) } }
            }
            item {
                DornaCard {
                    DornaSectionHeader(work.title)
                    Text(stringResource(R.string.clients_code, work.code))
                    Text(stringResource(R.string.works_state, work.state))
                    work.description?.takeIf(String::isNotBlank)?.let { Text(it) }
                    work.originalBudget?.let { Text(stringResource(R.string.work_budget, it.toPlainString())) }
                    DetailDate(R.string.work_start_date, work.startDate)
                    DetailDate(R.string.work_planned_end, work.plannedEndDate)
                    DetailDate(R.string.work_actual_end, work.actualEndDate)
                }
            }
            item {
                DornaCard {
                    DornaSectionHeader(stringResource(R.string.work_customer))
                    Text(work.customer.name?.takeIf(String::isNotBlank) ?: stringResource(R.string.client_name_missing))
                    work.customer.code?.let { Text(stringResource(R.string.clients_code, it)) }
                    Text(stringResource(R.string.works_client, work.customer.id))
                }
            }
            item { DornaSectionHeader(stringResource(R.string.work_address)) }
            val address = work.address
            if (address == null) item { Text(stringResource(R.string.work_address_missing)) }
            else {
                item { Text(address.street) }
                listOfNotNull(address.postalCode, address.town, address.province, address.country)
                    .filter(String::isNotBlank).forEachIndexed { index, value ->
                        item(key = "work_address_$index") { Text(value) }
                    }
                if (address.primary) item { Text(stringResource(R.string.client_primary)) }
            }
            workContactsSection(state.contacts, contactsAuthorized, onRetryContacts, onContactsPage, onOpenContact)
            item {
                DornaSectionHeader(stringResource(R.string.work_responsible))
                val respRelacionId = work.responsableContactoRelacionId
                if (respRelacionId != null) {
                    val respNombre = work.responsableNombre?.takeIf(String::isNotBlank)
                        ?: stringResource(R.string.work_responsible)
                    val respRol = work.responsableRol?.takeIf(String::isNotBlank)
                    DornaCard {
                        Text(respNombre)
                        if (respRol != null) Text(respRol)
                        val respEntry = state.contacts.entries.find { it.id == respRelacionId }
                        val phone = respEntry?.contact?.phone?.takeIf(String::isNotBlank)
                            ?: respEntry?.contact?.mobile?.takeIf(String::isNotBlank)
                        if (phone != null) {
                            Text("Teléfono: $phone")
                        }
                        val onOpen = onOpenResponsible ?: if (contactsAuthorized) onOpenContact else null
                        if (onOpen != null) {
                            TextButton(
                                onClick = { onOpen(respRelacionId) },
                                modifier = Modifier.testTag("work_open_responsible")
                            ) {
                                Text(stringResource(R.string.work_open_responsible))
                            }
                        }
                    }
                } else {
                    Text(stringResource(R.string.work_responsible_pending))
                }
            }
            workRelationsSections(work.id, state.relations, relationsAccess, onRetryRelation, onRelationPage,
                onOpenQuote, onOpenDocuments, onOpenObservation)
        } else item {
            when (state.status) {
                DirectoryStatus.LOADING -> DornaLoadingState()
                DirectoryStatus.ERROR -> DornaErrorState(stringResource(R.string.clients_error), onRetry = onRetry)
                DirectoryStatus.DENIED -> DornaAccessState()
                DirectoryStatus.PENDING -> Text(stringResource(R.string.client_section_pending))
                else -> Text(stringResource(R.string.client_section_empty))
            }
        }
    }
}

@Composable private fun DetailDate(label: Int, value: String?) {
    if (!value.isNullOrBlank()) Text(stringResource(label, value))
}
