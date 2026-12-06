package com.example.grupodorna.ui.employees

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.example.grupodorna.R
import com.example.grupodorna.core.ui.components.*
import com.example.grupodorna.domain.model.EmployeeSummary

enum class EmployeeOrder(val label: Int) {
    ID_ASC(R.string.quotes_id_asc), ID_DESC(R.string.quotes_id_desc),
    CODE_ASC(R.string.employees_code_asc), CODE_DESC(R.string.employees_code_desc),
    NAME_ASC(R.string.employees_name_asc), NAME_DESC(R.string.employees_name_desc)
}
data class EmployeesState(val status: DirectoryStatus = DirectoryStatus.PENDING,
    val query: String = "", val order: EmployeeOrder = EmployeeOrder.NAME_ASC,
    val rows: List<EmployeeSummary> = emptyList(), val page: Int = 0, val hasNext: Boolean = false,
    val demonstration: Boolean = false, val isSearchPending: Boolean = false)

/** Controlled presentation only. The owner supplies company and session authorization. */
@Composable
fun EmployeesScreen(companyName: String?, state: EmployeesState = EmployeesState(), authorized: Boolean = false,
    onQuery: (String) -> Unit = {}, onSearch: () -> Unit = {}, onOrder: (EmployeeOrder) -> Unit = {},
    onPage: (Int) -> Unit = {}, onRetry: (() -> Unit)? = null, onHome: () -> Unit = {},
    onOpen: ((Long) -> Unit)? = null) {
    val coherent = state.rows.all { it.id in 1..Int.MAX_VALUE.toLong() } && state.rows.map { it.id }.distinct().size == state.rows.size
    val status = if (!authorized) DirectoryStatus.DENIED else if (!coherent && state.status == DirectoryStatus.DATA)
        DirectoryStatus.ERROR else state.status
    DornaDirectoryList(companyName, DirectoryListState(status = status, query = if (authorized) state.query else "",
        rows = if (authorized && coherent) state.rows.map { DirectoryRow(it.id, it.name, it.code) } else emptyList(),
        page = state.page, hasNext = state.hasNext, demonstration = state.demonstration,
        isSearchPending = authorized && state.isSearchPending),
        DirectoryLabels(R.string.nav_empleados, R.string.employees_pending, R.string.employees_empty,
            R.string.employees_detail_pending, R.string.employees_search), "employees_list",
        onQueryChange = onQuery, onSearch = onSearch, onPageChange = onPage, onRetry = onRetry,
        onHome = onHome, onOpenRow = onOpen,
        orderControls = { enabled ->
            val visibleOrders = listOf(EmployeeOrder.NAME_ASC, EmployeeOrder.NAME_DESC, EmployeeOrder.CODE_ASC, EmployeeOrder.CODE_DESC)
            DornaFilterRow { visibleOrders.forEach { order ->
                DornaFilterChip(stringResource(order.label), state.order == order,
                    { if (state.order != order) onOrder(order) }, enabled = enabled)
            } }
        })
}
