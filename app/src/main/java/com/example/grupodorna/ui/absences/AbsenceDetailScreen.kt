package com.example.grupodorna.ui.absences

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.grupodorna.R
import com.example.grupodorna.core.ui.components.*
import com.example.grupodorna.domain.model.*

data class AbsenceDetailState(val status: DirectoryStatus = DirectoryStatus.PENDING,
    val detail: AbsenceDetail? = null, val demonstration: Boolean = false)

/** The future owner must clear this snapshot on scope, company, identity or permission changes. */
@Composable
fun AbsenceDetailScreen(companyName: String?, absenceId: Long, employeeId: Long?,
    selection: AbsenceSelection?, state: AbsenceDetailState = AbsenceDetailState(),
    allowedScopes: Set<AbsenceScope> = emptySet(), onBack: () -> Unit,
    onRetry: (() -> Unit)? = null) {
    BackHandler(onBack = onBack)
    val permitted = selection != null && selection.scope in allowedScopes
    val detail = state.detail
    val coherent = selection != null && employeeId != null && detail != null &&
        detail.matches(absenceId, employeeId, selection)
    val status = if (!permitted) DirectoryStatus.DENIED else if (state.status == DirectoryStatus.DATA && !coherent)
        DirectoryStatus.ERROR else state.status
    LazyColumn(Modifier.fillMaxSize().testTag("absence_detail"), contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)) {
        item {
            TextButton(onBack) { Text(stringResource(R.string.client_back)) }
            DornaSectionHeader(stringResource(R.string.absence_detail_title),
                subtitle = companyName ?: stringResource(R.string.clients_no_company))
            if (state.demonstration) Text(stringResource(R.string.clients_demo))
        }
        when (status) {
            DirectoryStatus.DATA -> if (detail != null && selection != null) item { DornaCard {
                val row = detail.summary
                Text(stringResource(R.string.absences_id, row.id))
                if (selection.scope == AbsenceScope.EMPLOYEE) Text(stringResource(R.string.absences_employee_value, row.employeeId))
                Text(stringResource(R.string.employee_assignment_from, row.from))
                Text(stringResource(R.string.employee_assignment_until, row.until))
                Text(stringResource(R.string.absences_type, stringResource(when (row.type) {
                    AbsenceType.VACACIONES -> R.string.absences_holiday
                    AbsenceType.PERMISO -> R.string.absences_permission
                    AbsenceType.BAJA -> R.string.absences_leave
                    AbsenceType.FALTA -> R.string.absences_missing
                    AbsenceType.OTRA -> R.string.absences_other
                })))
                Text(stringResource(if (row.cancelled) R.string.employee_assignment_cancelled else R.string.employee_assignment_not_cancelled))
                if (selection.scope == AbsenceScope.EMPLOYEE) Text(stringResource(when (detail.justified) {
                    true -> R.string.absence_justified
                    false -> R.string.absence_not_justified
                    null -> R.string.absence_justification_missing
                }))
                Text(stringResource(R.string.absence_detail_note))
            } }
            DirectoryStatus.LOADING -> item { DornaLoadingState() }
            DirectoryStatus.DENIED -> item { DornaAccessState() }
            DirectoryStatus.PENDING -> item { Text(stringResource(R.string.absence_detail_pending)) }
            DirectoryStatus.EMPTY -> item { Text(stringResource(R.string.absence_detail_empty)) }
            DirectoryStatus.ERROR -> item { DornaErrorState(stringResource(R.string.clients_error), onRetry = onRetry) }
        }
    }
}
