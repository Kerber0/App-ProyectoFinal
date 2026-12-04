package com.example.grupodorna.ui.works

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.grupodorna.R
import com.example.grupodorna.core.ui.components.DirectoryStatus
import com.example.grupodorna.core.ui.components.DornaAccessState
import com.example.grupodorna.core.ui.components.DornaContactCard
import com.example.grupodorna.core.ui.components.DornaErrorState
import com.example.grupodorna.core.ui.components.DornaFilterRow
import com.example.grupodorna.core.ui.components.DornaLoadingState
import com.example.grupodorna.core.ui.components.DornaSectionHeader

data class WorkContactDetailState(val status: DirectoryStatus = DirectoryStatus.PENDING,
    val entry: WorkContactEntry? = null)

@Composable
fun WorkContactDetailScreen(companyName: String?, state: WorkContactDetailState,
    onBack: () -> Unit, onRetry: (() -> Unit)? = null,
    onDial: ((String) -> Boolean)? = null, onEmail: ((String) -> Boolean)? = null) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val launcher = remember(context) { ContactActionLauncher(context) }
    var actionUnavailable by remember(state.entry?.id) { mutableStateOf(false) }
    LazyColumn(Modifier.fillMaxSize().testTag("work_contact_detail"),
        contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        item {
            TextButton(onBack) { Text(stringResource(R.string.work_contact_back)) }
            DornaSectionHeader(stringResource(R.string.work_contact_detail_title), subtitle = companyName)
        }
        item {
            when {
                state.status == DirectoryStatus.DATA && state.entry != null -> {
                    val contact = state.entry.contact
                    DornaContactCard(contact, state.entry.role)
                    DornaFilterRow {
                        contact.phone?.trim()?.takeIf(::validContactPhone)?.let { phone ->
                            OutlinedButton({ actionUnavailable = !(onDial ?: launcher::dial)(phone) },
                                modifier = Modifier.testTag("work_contact_dial_phone")) {
                                Text(stringResource(R.string.work_contact_dial_phone))
                            }
                        }
                        contact.mobile?.trim()?.takeIf(::validContactPhone)?.let { mobile ->
                            OutlinedButton({ actionUnavailable = !(onDial ?: launcher::dial)(mobile) },
                                modifier = Modifier.testTag("work_contact_dial_mobile")) {
                                Text(stringResource(R.string.work_contact_dial_mobile))
                            }
                        }
                        contact.email?.trim()?.takeIf(::validContactEmail)?.let { email ->
                            OutlinedButton({ actionUnavailable = !(onEmail ?: launcher::email)(email) },
                                modifier = Modifier.testTag("work_contact_email")) {
                                Text(stringResource(R.string.work_contact_email))
                            }
                        }
                    }
                    if (actionUnavailable) Text(stringResource(R.string.work_contact_action_unavailable))
                }
                state.status == DirectoryStatus.LOADING -> DornaLoadingState()
                state.status == DirectoryStatus.ERROR ->
                    DornaErrorState(stringResource(R.string.work_contact_error), onRetry = onRetry)
                state.status == DirectoryStatus.DENIED -> DornaAccessState()
                state.status == DirectoryStatus.PENDING -> Text(stringResource(R.string.client_section_pending))
                else -> Text(stringResource(R.string.client_section_empty))
            }
        }
    }
}
