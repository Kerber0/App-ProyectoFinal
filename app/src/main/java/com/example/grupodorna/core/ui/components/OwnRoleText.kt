package com.example.grupodorna.core.ui.components

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.example.grupodorna.R
import com.example.grupodorna.domain.model.OwnRole

@Composable
fun OwnRoleText(role: OwnRole, modifier: Modifier = Modifier) {
    Text(stringResource(R.string.own_role_scope, role.name,
        role.company?.name ?: stringResource(R.string.own_role_global)), modifier)
}
