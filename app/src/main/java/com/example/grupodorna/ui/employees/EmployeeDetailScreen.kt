package com.example.grupodorna.ui.employees

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.grupodorna.R
import com.example.grupodorna.core.ui.components.*
import com.example.grupodorna.domain.model.*

data class EmployeeAssignmentsState(val status: DirectoryStatus = DirectoryStatus.PENDING,
    val from: String = "", val until: String = "", val appliedFrom: String? = null, val appliedUntil: String? = null,
    val rows: List<EmployeeAssignment> = emptyList(), val page: Int = 0, val hasNext: Boolean = false)
data class EmployeeDetailState(val status: DirectoryStatus = DirectoryStatus.PENDING,
    val detail: EmployeeDetail? = null, val assignments: EmployeeAssignmentsState = EmployeeAssignmentsState(),
    val demonstration: Boolean = false)

/** Controlled presentation: company/session ownership and network integration belong to the owner. */
@Composable
fun EmployeeDetailScreen(companyName: String?, employeeId: Long, state: EmployeeDetailState = EmployeeDetailState(),
    onBack: () -> Unit, authorized: Boolean = false, onRetry: (() -> Unit)? = null,
    assignmentsAuthorized: Boolean = false, onFrom: (String) -> Unit = {}, onUntil: (String) -> Unit = {},
    onApply: () -> Unit = {}, onRetryAssignments: (() -> Unit)? = null, onPage: ((Int) -> Unit)? = null) {
    BackHandler(onBack = onBack)
    LazyColumn(Modifier.fillMaxSize().testTag("employee_detail"), contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)) {
        item {
            TextButton(onBack) { Text(stringResource(R.string.client_back)) }
            DornaSectionHeader(stringResource(R.string.employee_detail_title), subtitle = companyName ?: stringResource(R.string.clients_no_company))
            if (state.demonstration) Text(stringResource(R.string.clients_demo))
        }
        val detail = state.detail
        if (authorized && employeeId in 1..Int.MAX_VALUE.toLong() && state.status == DirectoryStatus.DATA && detail != null && detail.summary.id == employeeId) {
            item { DornaCard {
                DornaSectionHeader(detail.summary.name ?: stringResource(R.string.client_name_missing))
                Text(stringResource(R.string.clients_code, detail.summary.code))
                Text(stringResource(R.string.employee_category, detail.category ?: stringResource(R.string.employee_not_indicated)))
                Text(stringResource(R.string.employee_start, detail.startDate))
                Text(detail.endDate?.let { stringResource(R.string.employee_end, it) } ?: stringResource(R.string.employee_end_missing))
                Text(stringResource(R.string.employee_state_note))
                Text(stringResource(R.string.employee_contact_missing))
            } }
            item { DornaSectionHeader(stringResource(R.string.employee_assignments)) }
            val assignments = state.assignments
            if (!assignmentsAuthorized) item { EmployeeStatus(DirectoryStatus.DENIED, null, true) }
            else {
                item { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    val enabled = assignments.status != DirectoryStatus.LOADING
                    if (assignments.appliedFrom != null && (assignments.from != assignments.appliedFrom || assignments.until != assignments.appliedUntil))
                        Text(stringResource(R.string.work_filters_pending))
                    OutlinedTextField(assignments.from, onFrom, Modifier.fillMaxWidth(), enabled = enabled, singleLine = true,
                        label = { Text(stringResource(R.string.delivery_from)) }, isError = !validEmployeeDate(assignments.from))
                    OutlinedTextField(assignments.until, onUntil, Modifier.fillMaxWidth(), enabled = enabled, singleLine = true,
                        label = { Text(stringResource(R.string.delivery_until)) }, isError = !validEmployeeAssignmentPeriod(assignments.from, assignments.until))
                    Text(stringResource(R.string.employee_assignment_period))
                    OutlinedButton(onApply, enabled = enabled && validEmployeeAssignmentPeriod(assignments.from, assignments.until),
                        modifier = Modifier.testTag("employee_assignments_apply")) { Text(stringResource(R.string.works_apply)) }
                    Text(stringResource(R.string.employee_assignment_note))
                } }
                val appliedFrom = assignments.appliedFrom
                val appliedUntil = assignments.appliedUntil
                val coherent = appliedFrom != null && appliedUntil != null && validEmployeeAssignmentPeriod(appliedFrom, appliedUntil) &&
                    assignments.rows.all { it.matches(employeeId, appliedFrom, appliedUntil) } && assignments.rows.map { it.id }.distinct().size == assignments.rows.size
                if (assignments.status == DirectoryStatus.DATA && coherent && assignments.rows.isNotEmpty()) {
                    items(assignments.rows, key = { it.id }) { row -> DornaCard {
                        Text(stringResource(R.string.employee_assignment_id, row.id))
                        Text(stringResource(R.string.observation_work, row.workId))
                        Text(stringResource(R.string.employee_assignment_from, row.from))
                        Text(row.until?.let { stringResource(R.string.employee_assignment_until, it) } ?: stringResource(R.string.employee_assignment_open))
                        Text(stringResource(if (row.cancelled) R.string.employee_assignment_cancelled else R.string.employee_assignment_not_cancelled))
                    } }
                } else item { EmployeeStatus(if (assignments.status == DirectoryStatus.DATA)
                    if (coherent) DirectoryStatus.EMPTY else DirectoryStatus.ERROR else assignments.status, onRetryAssignments, true) }
                if (coherent && assignments.status in setOf(DirectoryStatus.DATA, DirectoryStatus.EMPTY) && onPage != null) item { DornaFilterRow {
                    OutlinedButton({ onPage(assignments.page - 1) }, enabled = assignments.page > 0) { Text(stringResource(R.string.clients_previous)) }
                    Text(stringResource(R.string.clients_page, assignments.page + 1))
                    OutlinedButton({ onPage(assignments.page + 1) }, enabled = assignments.hasNext) { Text(stringResource(R.string.clients_next)) }
                } }
            }
        } else item { EmployeeStatus(if (!authorized) DirectoryStatus.DENIED else if (state.status == DirectoryStatus.DATA) DirectoryStatus.ERROR else state.status, onRetry) }
    }
}
@Composable private fun EmployeeStatus(status: DirectoryStatus, retry: (() -> Unit)?, assignments: Boolean = false) {
    when (status) {
        DirectoryStatus.LOADING -> DornaLoadingState()
        DirectoryStatus.DENIED -> DornaAccessState()
        DirectoryStatus.PENDING -> Text(stringResource(if (assignments) R.string.employee_assignments_pending else R.string.employees_detail_pending))
        DirectoryStatus.EMPTY -> Text(stringResource(if (assignments) R.string.employee_assignments_empty else R.string.employee_detail_empty))
        else -> DornaErrorState(stringResource(R.string.clients_error), onRetry = retry)
    }
}
