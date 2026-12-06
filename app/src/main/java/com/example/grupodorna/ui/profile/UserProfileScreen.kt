package com.example.grupodorna.ui.profile

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import com.example.grupodorna.R
import com.example.grupodorna.core.ui.components.*
import com.example.grupodorna.core.ui.messageRes
import com.example.grupodorna.core.ui.theme.DornaDimensions
import com.example.grupodorna.ui.session.CompanySessionUiState

@Composable
internal fun UserProfileScreen(
    state: CompanySessionUiState,
    onSettings: () -> Unit,
    onRetry: () -> Unit,
    onLogout: () -> Unit
) {
    val directory = state.directory
    LazyColumn(Modifier.fillMaxSize().testTag("profile_screen"),
        contentPadding = PaddingValues(DornaDimensions.spacingMedium),
        verticalArrangement = Arrangement.spacedBy(DornaDimensions.spacingMedium)) {
        item {
            DornaCard {
                DornaSectionHeader(stringResource(R.string.profile_user))
                Text(directory?.user?.username ?: stringResource(R.string.profile_unavailable))
                Text(stringResource(R.string.profile_session_active))
                if (state.isLoading) Text(stringResource(R.string.state_loading))
                state.error?.let { Text(stringResource(it.messageRes()), color = MaterialTheme.colorScheme.error) }
                if (directory == null || state.error != null) {
                    TextButton(onClick = onRetry) { Text(stringResource(R.string.action_retry)) }
                }
            }
        }
        item {
            DornaCard {
                DornaSectionHeader(stringResource(R.string.profile_selected_company))
                Text(state.session?.company?.name ?: stringResource(R.string.company_not_selected),
                    modifier = Modifier.testTag("profile_selected_company"))
                DornaSectionHeader(stringResource(R.string.profile_companies))
                when {
                    directory == null -> Text(stringResource(R.string.profile_unavailable))
                    directory.companies.isEmpty() -> Text(stringResource(R.string.company_empty_title))
                    else -> directory.companies.forEach { Text(it.name) }
                }
            }
        }
        item { DornaSectionHeader(stringResource(R.string.own_roles_title),
            subtitle = stringResource(R.string.profile_roles_notice)) }
        when {
            directory == null -> item { Text(stringResource(R.string.profile_unavailable)) }
            directory.roles.isEmpty() -> item { Text(stringResource(R.string.own_roles_empty)) }
            else -> {
                val global = directory.roles.filter { it.company == null }
                val companyRoles = directory.roles.filter { it.company != null }
                if (global.isNotEmpty()) {
                    item { DornaSectionHeader(stringResource(R.string.profile_global_roles)) }
                    items(global, key = { "role_${it.id}_global" }) { OwnRoleText(it) }
                }
                if (companyRoles.isNotEmpty()) {
                    item { DornaSectionHeader(stringResource(R.string.profile_company_roles)) }
                    items(companyRoles, key = { "role_${it.id}_${it.company!!.id}" }) { OwnRoleText(it) }
                }
            }
        }
        item {
            Column {
                OutlinedButton(onClick = onSettings, modifier = Modifier.testTag("profile_settings")) {
                    Text(stringResource(R.string.nav_settings))
                }
                TextButton(onClick = onLogout, modifier = Modifier.testTag("profile_logout")) {
                    Text(stringResource(R.string.action_logout))
                }
            }
        }
    }
}
