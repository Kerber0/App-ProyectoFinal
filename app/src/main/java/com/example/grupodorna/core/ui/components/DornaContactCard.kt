package com.example.grupodorna.core.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.example.grupodorna.R
import com.example.grupodorna.domain.model.ClientContact

/** Read-only fields from the documented Contacto shape, shared by clients and works. */
@Composable
fun DornaContactCard(contact: ClientContact, relationRole: String? = null,
    modifier: Modifier = Modifier, onClick: (() -> Unit)? = null) {
    DornaCard(if (onClick == null) modifier else modifier.clickable(onClick = onClick)) {
        DornaSectionHeader(listOfNotNull(contact.name, contact.surname).filter(String::isNotBlank).joinToString(" "))
        ContactField(R.string.work_contact_role, relationRole)
        ContactField(R.string.client_position, contact.position)
        ContactField(R.string.client_department, contact.department)
        ContactField(R.string.client_phone, contact.phone)
        ContactField(R.string.client_mobile, contact.mobile)
        ContactField(R.string.client_email, contact.email)
        ContactField(R.string.client_notes, contact.notes)
        if (contact.primary) Text(stringResource(R.string.client_primary))
    }
}

@Composable private fun ContactField(label: Int, value: String?) {
    if (!value.isNullOrBlank()) Text(stringResource(label, value))
}
