package com.example.grupodorna.ui.suppliers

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
import com.example.grupodorna.R
import com.example.grupodorna.core.ui.components.*

typealias SupplierDetail = com.example.grupodorna.domain.model.SupplierDetail
data class SupplierDetailState(val status: SuppliersStatus = SuppliersStatus.PENDING,
    val detail: SupplierDetail? = null, val demonstration: Boolean = false,
    val contactsStatus: SuppliersStatus = SuppliersStatus.PENDING,
    val contacts: List<com.example.grupodorna.domain.model.SupplierContact> = emptyList(),
    val addressesStatus: SuppliersStatus = SuppliersStatus.PENDING,
    val addresses: List<com.example.grupodorna.domain.model.SupplierAddress> = emptyList())

@Composable
fun SupplierDetailScreen(
    companyName: String?, state: SupplierDetailState = SupplierDetailState(),
    onBack: () -> Unit, onRetry: (() -> Unit)? = null
) {
    BackHandler(onBack = onBack)
    LazyColumn(Modifier.fillMaxSize().testTag("supplier_detail"),
        contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        item {
            TextButton(onBack) { Text(stringResource(R.string.client_back)) }
            DornaSectionHeader(stringResource(R.string.supplier_detail_title),
                subtitle = companyName ?: stringResource(R.string.clients_no_company))
            if (state.demonstration) Text(stringResource(R.string.clients_demo))
        }
        val supplier = state.detail
        if (state.status == SuppliersStatus.DATA && supplier != null) {
            item {
                DornaCard {
                    DornaSectionHeader(supplier.name?.takeIf(String::isNotBlank)
                        ?: stringResource(R.string.client_name_missing))
                    Text(stringResource(R.string.clients_code, supplier.code))
                    Text(stringResource(R.string.supplier_type, supplier.type))
                }
            }
            supplierItem(R.string.client_tax_id,supplier.taxId)
            supplierItem(R.string.client_phone,supplier.phone)
            supplierItem(R.string.client_mobile,supplier.mobile)
            supplierItem(R.string.client_email,supplier.email)
            supplierItem(R.string.client_notes,supplier.notes)
            supplierItem(R.string.client_masked_iban,supplier.maskedIban)
            item { Text(stringResource(if (supplier.active) R.string.supplier_active else R.string.supplier_inactive)) }
            item {
                DornaSectionHeader(stringResource(R.string.client_contacts))
            }
            if (state.contactsStatus == SuppliersStatus.DATA) state.contacts.forEach { contact -> item { DornaContactCard(contact) } }
            else item { SupplierRelatedStatus(state.contactsStatus) }
            item {
                DornaSectionHeader(stringResource(R.string.client_addresses))
            }
            if (state.addressesStatus == SuppliersStatus.DATA) state.addresses.forEach { address -> item {
                DornaCard {
                    address.type?.takeIf(String::isNotBlank)?.let { Text(it) }
                    Text(address.street)
                    listOfNotNull(address.postalCode,address.town,address.province,address.country,address.phone,address.notes)
                        .filter(String::isNotBlank).forEach { Text(it) }
                }
            } } else item { SupplierRelatedStatus(state.addressesStatus) }
        } else item {
            when (state.status) {
                SuppliersStatus.LOADING -> DornaLoadingState()
                SuppliersStatus.ERROR -> DornaErrorState(stringResource(R.string.clients_error), onRetry = onRetry)
                SuppliersStatus.DENIED -> DornaAccessState()
                SuppliersStatus.PENDING -> Text(stringResource(R.string.client_section_pending))
                else -> Text(stringResource(R.string.client_section_empty))
            }
        }
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.supplierItem(label:Int,value:String?) {
    if(!value.isNullOrBlank()) item { SupplierField(label,value) }
}

@Composable private fun SupplierField(label: Int, value: String?) { if (!value.isNullOrBlank()) Text(stringResource(label,value)) }
@Composable private fun SupplierRelatedStatus(status: SuppliersStatus) { when(status) {
    SuppliersStatus.LOADING -> DornaLoadingState()
    SuppliersStatus.DENIED -> DornaAccessState()
    SuppliersStatus.ERROR -> DornaErrorState(stringResource(R.string.clients_error))
    else -> Text(stringResource(R.string.client_section_empty))
} }
