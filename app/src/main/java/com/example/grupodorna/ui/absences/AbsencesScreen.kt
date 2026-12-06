package com.example.grupodorna.ui.absences

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.grupodorna.R
import com.example.grupodorna.core.ui.components.*
import com.example.grupodorna.domain.model.*

data class AbsencesState(val scope: AbsenceScope = AbsenceScope.SELF,
    val status: DirectoryStatus = DirectoryStatus.PENDING, val employee: String = "",
    val from: String = "", val until: String = "", val applied: AbsenceSelection? = null,
    val rows: List<AbsenceSummary> = emptyList(), val page: Int = 0, val hasNext: Boolean = false,
    val demonstration: Boolean = false)

/** Allowed scopes and the own employee binding are supplied by an authoritative owner. */
@Composable
fun AbsencesScreen(companyName: String?, state: AbsencesState = AbsencesState(),
    allowedScopes: Set<AbsenceScope> = emptySet(), boundEmployeeId: Long? = null,
    onScope: (AbsenceScope) -> Unit = {}, onEmployee: (String) -> Unit = {},
    onFrom: (String) -> Unit = {}, onUntil: (String) -> Unit = {}, onApply: () -> Unit = {},
    onPage: (Int) -> Unit = {}, onRetry: (() -> Unit)? = null, onHome: () -> Unit = {},
    onOpen: ((Long) -> Unit)? = null) {
    val permitted = state.scope in allowedScopes
    val applied = state.applied
    val employee = if (state.scope == AbsenceScope.SELF) boundEmployeeId else applied?.employeeId
    val coherent = applied != null && applied.scope == state.scope && employee != null && employee in 1..Int.MAX_VALUE.toLong() &&
        state.rows.all { it.matches(employee, applied) } && state.rows.map { it.id }.distinct().size == state.rows.size &&
        validAbsenceSelection(applied)
    val status = if (!permitted) DirectoryStatus.DENIED else if (state.status == DirectoryStatus.DATA && !coherent) DirectoryStatus.ERROR else state.status
    val enabled = permitted && status != DirectoryStatus.LOADING
    val draft = AbsenceSelection(state.scope, if (state.scope == AbsenceScope.SELF) null else state.employee.toLongOrNull(), state.from, state.until)
    val validDraft = validAbsenceSelection(draft) && if (state.scope == AbsenceScope.SELF) state.employee.isEmpty()
        else state.employee.isNotEmpty() && validDocumentId(state.employee)
    LazyColumn(Modifier.fillMaxSize().testTag("absences_list"), contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)) {
        item {
            DornaSectionHeader(stringResource(R.string.nav_ausencias), subtitle = companyName ?: stringResource(R.string.clients_no_company))
            DornaFilterRow { AbsenceScope.entries.filter { it in allowedScopes }.forEach { scope ->
                DornaFilterChip(stringResource(if (scope == AbsenceScope.SELF) R.string.absences_self else R.string.absences_employee),
                    state.scope == scope, { if (state.scope != scope) onScope(scope) })
            } }
            if (state.demonstration) Text(stringResource(R.string.clients_demo))
        }
        if (permitted) item { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (applied != null && (draft != applied || !validDraft)) Text(stringResource(R.string.work_filters_pending))
            if (state.scope == AbsenceScope.EMPLOYEE) OutlinedTextField(state.employee, onEmployee, Modifier.fillMaxWidth(),
                enabled = enabled, singleLine = true, label = { Text(stringResource(R.string.absences_employee_id)) },
                isError = state.employee.isEmpty() || !validDocumentId(state.employee), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
            OutlinedTextField(state.from, onFrom, Modifier.fillMaxWidth(), enabled = enabled, singleLine = true,
                label = { Text(stringResource(R.string.delivery_from)) }, isError = !validEmployeeDate(state.from))
            OutlinedTextField(state.until, onUntil, Modifier.fillMaxWidth(), enabled = enabled, singleLine = true,
                label = { Text(stringResource(R.string.delivery_until)) }, isError = !validEmployeeAssignmentPeriod(state.from, state.until))
            Text(stringResource(R.string.employee_assignment_period))
            Text(stringResource(R.string.absences_list_note))
            OutlinedButton(onApply, enabled = enabled && validDraft, modifier = Modifier.testTag("absences_apply")) { Text(stringResource(R.string.works_apply)) }
        } }
        when (status) {
            DirectoryStatus.PENDING -> item { Text(stringResource(R.string.absences_pending)) }
            DirectoryStatus.LOADING -> item { DornaLoadingState() }
            DirectoryStatus.DENIED -> item { DornaAccessState() }
            DirectoryStatus.EMPTY -> item { Text(stringResource(R.string.absences_empty)) }
            DirectoryStatus.ERROR -> item { DornaErrorState(stringResource(R.string.clients_error), onRetry = onRetry) }
            DirectoryStatus.DATA -> items(state.rows, key = { it.id }) { row -> DornaCard {
                Text(stringResource(R.string.absences_id, row.id))
                if (state.scope == AbsenceScope.EMPLOYEE) Text(stringResource(R.string.absences_employee_value, row.employeeId))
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
                if (onOpen != null) TextButton({ onOpen(row.id) }) { Text(stringResource(R.string.absence_open)) }
            } }
        }
        if (permitted && coherent && status in setOf(DirectoryStatus.DATA, DirectoryStatus.EMPTY)) item { DornaFilterRow {
            OutlinedButton({ onPage(state.page - 1) }, enabled = state.page > 0) { Text(stringResource(R.string.clients_previous)) }
            Text(stringResource(R.string.clients_page, state.page + 1))
            OutlinedButton({ onPage(state.page + 1) }, enabled = state.hasNext) { Text(stringResource(R.string.clients_next)) }
        } }
        item { TextButton(onHome) { Text(stringResource(R.string.action_home)) } }
    }
}
