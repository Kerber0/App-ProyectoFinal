package com.example.grupodorna.ui.clients

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.grupodorna.R
import com.example.grupodorna.core.ui.components.*

// Internal presentation data, not network DTOs. No production fixtures or inferred relationships.
typealias ClientDetail = com.example.grupodorna.domain.model.ClientDetail
typealias ClientContact = com.example.grupodorna.domain.model.ClientContact
typealias ClientAddress = com.example.grupodorna.domain.model.ClientAddress
data class ClientDetailState(
    val status: ClientsStatus = ClientsStatus.PENDING,
    val detail: ClientDetail? = null,
    val contactsStatus: ClientsStatus = ClientsStatus.PENDING,
    val contacts: List<ClientContact> = emptyList(),
    val addressesStatus: ClientsStatus = ClientsStatus.PENDING,
    val addresses: List<ClientAddress> = emptyList(),
    val demonstration: Boolean = false,
    val contactsPage: Int = 0, val contactsHasNext: Boolean = false,
    val addressesPage: Int = 0, val addressesHasNext: Boolean = false
)

@Composable
fun ClientDetailScreen(
    companyName: String?,
    state: ClientDetailState = ClientDetailState(),
    onBack: () -> Unit,
    onRetry: (() -> Unit)? = null,
    onRetryContacts: (() -> Unit)? = null,
    onRetryAddresses: (() -> Unit)? = null,
    onContactsPage: ((Int) -> Unit)? = null,
    onAddressesPage: ((Int) -> Unit)? = null
) {
    BackHandler(onBack = onBack)
    LazyColumn(Modifier.fillMaxSize().testTag("client_detail"), contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)) {
        item {
            TextButton(onBack) { Text(stringResource(R.string.client_back)) }
            DornaSectionHeader(stringResource(R.string.client_detail_title),
                subtitle = companyName ?: stringResource(R.string.clients_no_company))
            if (state.demonstration) Text(stringResource(R.string.clients_demo))
        }
        if (state.status == ClientsStatus.DATA && state.detail != null) {
            val client = state.detail
            item {
                DornaCard {
                    DornaSectionHeader(client.name?.takeIf(String::isNotBlank)
                        ?: stringResource(R.string.client_name_missing))
                    DetailField(R.string.clients_code, client.code)
                }
            }
            detailItem(R.string.client_entity_type, client.entityType)
            detailItem(R.string.client_tax_id, client.taxId)
            detailItem(R.string.client_phone, client.phone)
            detailItem(R.string.client_mobile, client.mobile)
            detailItem(R.string.client_email, client.email)
            detailItem(R.string.client_notes, client.notes)
            detailItem(R.string.client_masked_iban, client.maskedIban)
            item { Text(stringResource(if (client.active) R.string.client_active else R.string.client_inactive)) }
            detailSection("contacts", R.string.client_contacts, state.contactsStatus,
                state.contacts.isEmpty(), onRetryContacts) {
                state.contacts.forEach { contact ->
                    item(key = "contact_${contact.id}") {
                        DornaContactCard(contact)
                    }
                }
            }
            if (onContactsPage != null) item {
                RelatedPages(state.contactsStatus, state.contactsPage, state.contactsHasNext, "client_contacts_pages", onContactsPage)
            }
            detailSection("addresses", R.string.client_addresses, state.addressesStatus,
                state.addresses.isEmpty(), onRetryAddresses) {
                state.addresses.forEach { address ->
                    item(key = "address_${address.id}") {
                        DornaCard {
                            address.type?.takeIf(String::isNotBlank)?.let { Text(it) }
                            Text(address.street)
                            listOfNotNull(address.postalCode, address.town, address.province, address.country,
                                address.phone, address.notes)
                                .filter(String::isNotBlank).forEach { Text(it) }
                            if (address.primary) Text(stringResource(R.string.client_primary))
                        }
                    }
                }
            }
            if (onAddressesPage != null) item {
                RelatedPages(state.addressesStatus, state.addressesPage, state.addressesHasNext, "client_addresses_pages", onAddressesPage)
            }
            item {
                DornaSectionHeader(stringResource(R.string.client_relations))
                Text(stringResource(R.string.client_relations_pending))
            }
        } else item { DetailStatus(if (state.status == ClientsStatus.DATA) ClientsStatus.EMPTY else state.status, onRetry) }
    }
}

private fun LazyListScope.detailItem(label: Int, value: String?) {
    if (!value.isNullOrBlank()) item { DetailField(label,value) }
}

@Composable private fun RelatedPages(status: ClientsStatus, page: Int, hasNext: Boolean, tag: String, onPage: (Int) -> Unit) {
    if (status !in setOf(ClientsStatus.DATA, ClientsStatus.EMPTY)) return
    DornaFilterRow(Modifier.testTag(tag)) {
        OutlinedButton({ onPage(page - 1) }, enabled = page > 0) { Text(stringResource(R.string.clients_previous)) }
        Text(stringResource(R.string.clients_page, page + 1), Modifier.padding(12.dp))
        OutlinedButton({ onPage(page + 1) }, enabled = hasNext) { Text(stringResource(R.string.clients_next)) }
    }
}

private fun LazyListScope.detailSection(
    key: String, title: Int, status: ClientsStatus, empty: Boolean, retry: (() -> Unit)?,
    rows: LazyListScope.() -> Unit
) {
    item(key = key) { DornaSectionHeader(stringResource(title)) }
    if (status == ClientsStatus.DATA && !empty) rows()
    else item(key = "${key}_state") { DetailStatus(if (status == ClientsStatus.DATA) ClientsStatus.EMPTY else status, retry) }
}

@Composable private fun DetailField(label: Int, value: String?) {
    if (!value.isNullOrBlank()) Text(stringResource(label, value))
}

@Composable private fun DetailStatus(status: ClientsStatus, retry: (() -> Unit)?) {
    when (status) {
        ClientsStatus.LOADING -> DornaLoadingState()
        ClientsStatus.ERROR -> DornaErrorState(stringResource(R.string.clients_error), onRetry = retry)
        ClientsStatus.DENIED -> DornaAccessState()
        ClientsStatus.PENDING -> Text(stringResource(R.string.client_section_pending))
        else -> Text(stringResource(R.string.client_section_empty))
    }
}
