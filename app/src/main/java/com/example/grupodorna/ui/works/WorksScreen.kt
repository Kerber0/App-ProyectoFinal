package com.example.grupodorna.ui.works

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.grupodorna.R
import com.example.grupodorna.core.ui.components.*
import com.example.grupodorna.core.ui.theme.*

typealias WorkListItem = com.example.grupodorna.domain.model.WorkListItem

data class WorksListState(
    val status: DirectoryStatus = DirectoryStatus.PENDING,
    val query: String = "",
    val order: DirectoryOrder = DirectoryOrder.NAME_ASC,
    val rows: List<WorkListItem> = emptyList(),
    val page: Int = 0,
    val hasNext: Boolean = false,
    val stateFilter: String = "",
    val clientFilter: String = "",
    val demonstration: Boolean = false,
    val isSearchPending: Boolean = false,
    val filtersPending: Boolean = false,
    val clientOptions: List<Pair<Long, String>> = emptyList()
)

@Composable
fun WorksScreen(
    companyName: String?,
    state: WorksListState = WorksListState(),
    onQueryChange: (String) -> Unit = {},
    onSearch: () -> Unit = {},
    onOrderChange: (DirectoryOrder) -> Unit = {},
    onPageChange: (Int) -> Unit = {},
    onStateFilterChange: (String) -> Unit = {},
    onClientFilterChange: (String) -> Unit = {},
    onApplyFilters: () -> Unit = {},
    onClearFilters: () -> Unit = {},
    onRetry: (() -> Unit)? = null,
    onHome: () -> Unit = {},
    onOpenWork: ((Long) -> Unit)? = null,
    selectedId: Long? = null
) {
    val clientFilterNum = state.clientFilter.toLongOrNull()
    val clientOk = state.clientFilter.isEmpty() || (clientFilterNum != null && clientFilterNum in 1L..2147483647L && !state.clientFilter.startsWith("-") && state.clientFilter.all { it.isDigit() })
    val isFilterEnabled = state.status != DirectoryStatus.DENIED
    val canApplyWorks = clientOk && isFilterEnabled
    var showFilterCard by rememberSaveable { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val activeFilterCount = (if (state.query.isNotBlank()) 1 else 0) +
        (if (state.order != DirectoryOrder.NAME_ASC) 1 else 0) +
        (if (state.stateFilter.isNotEmpty()) 1 else 0) +
        (if (state.clientFilter.isNotEmpty()) 1 else 0)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(dornaBg())
            .testTag("works_list"),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            DornaSearchTriggerBar(
                expanded = showFilterCard,
                onToggle = { showFilterCard = !showFilterCard },
                query = state.query,
                activeFilterCount = activeFilterCount,
                onClear = {
                    onQueryChange("")
                    onClearFilters()
                },
                toggleTag = "works_search_toggle",
                modifier = Modifier.padding(horizontal = 18.dp)
            )
        }

        // Collapsible Search + Filter Controls Card
        item {
            AnimatedVisibility(
                visible = showFilterCard,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = state.query,
                        onValueChange = onQueryChange,
                        label = {
                            Text(
                                text = stringResource(R.string.works_search),
                                color = dornaTextMuted(),
                                fontSize = 13.sp
                            )
                        },
                        leadingIcon = {
                            Icon(
                                painter = painterResource(R.drawable.ic_search),
                                contentDescription = null,
                                tint = dornaTextMuted(),
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = dornaCardBg(),
                            unfocusedContainerColor = dornaCardBg(),
                            focusedBorderColor = DornaFigmaBlue,
                            unfocusedBorderColor = dornaCardBorder(),
                            focusedTextColor = dornaTextPrimary(),
                            unfocusedTextColor = dornaTextPrimary()
                        ),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = {
                            onSearch()
                            focusManager.clearFocus()
                            keyboard?.hide()
                        })
                    )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(dornaCardBg())
                        .border(1.dp, dornaCardBorder(), RoundedCornerShape(12.dp))
                        .padding(14.dp)
                ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Filtros de obras",
                        color = dornaTextPrimary(),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                    DornaFilterRow {
                        DirectoryOrder.entries.forEach { order ->
                            DornaFilterChip(
                                stringResource(if (order == DirectoryOrder.NAME_ASC) R.string.works_order_title else R.string.clients_order_code),
                                state.order == order,
                                { if (order != state.order) onOrderChange(order) }
                            )
                        }
                    }
                    Text(
                        text = "Estados válidos de obra:",
                        color = dornaTextMuted(),
                        fontSize = 11.sp
                    )
                    DornaFilterRow {
                        listOf("EN_CURSO", "PLANIFICACION", "EN_RIESGO", "FINALIZADA").forEach { status ->
                            val selected = state.stateFilter.equals(status, ignoreCase = true)
                            DornaFilterChip(
                                label = status,
                                selected = selected,
                                onClick = {
                                    if (selected) onStateFilterChange("")
                                    else onStateFilterChange(status)
                                },
                                enabled = isFilterEnabled
                            )
                        }
                    }
                    DornaFieldPair(
                        Modifier.testTag("works_filter_fields"),
                        first = {
                            OutlinedTextField(
                                value = state.stateFilter,
                                onValueChange = onStateFilterChange,
                                label = { Text(stringResource(R.string.works_filter_state)) },
                                modifier = Modifier.fillMaxWidth(),
                                enabled = isFilterEnabled
                            )
                        },
                        second = {
                            OutlinedTextField(
                                value = state.clientFilter,
                                onValueChange = onClientFilterChange,
                                label = { Text(stringResource(R.string.works_filter_client)) },
                                modifier = Modifier.fillMaxWidth(),
                                enabled = isFilterEnabled
                            )
                        }
                    )
                    val matchedCustomer = state.clientOptions.find { it.first.toString() == state.clientFilter }
                    if (matchedCustomer != null) {
                        Text(
                            text = "Cliente seleccionado: ${matchedCustomer.second}",
                            color = dornaAccentBlue(),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    if (state.clientOptions.isNotEmpty()) {
                        Text(
                            text = "Seleccionar cliente autorizado:",
                            color = dornaTextMuted(),
                            fontSize = 11.sp
                        )
                        DornaFilterRow {
                            state.clientOptions.forEach { (cId, cName) ->
                                val selected = state.clientFilter == cId.toString()
                                DornaFilterChip(
                                    label = cName,
                                    selected = selected,
                                    onClick = {
                                        if (selected) onClientFilterChange("")
                                        else onClientFilterChange(cId.toString())
                                    },
                                    enabled = isFilterEnabled
                                )
                            }
                        }
                    }
                    DornaFilterRow {
                        Button(
                            onClick = {
                                onApplyFilters()
                                focusManager.clearFocus()
                                keyboard?.hide()
                            },
                            enabled = canApplyWorks,
                            modifier = Modifier.testTag("works_apply_filters")
                        ) {
                            Text(stringResource(R.string.works_apply))
                        }
                        TextButton(onClick = onClearFilters) {
                            Text("Limpiar filtros")
                        }
                        TextButton(onClick = { showFilterCard = false }) {
                            Text("Cerrar")
                        }
                    }
                }
            }
                }
            }
        }

        // Status-dependent display
        when (state.status) {
            DirectoryStatus.DATA -> {
                if (state.rows.isNotEmpty()) {
                    items(state.rows, key = { it.id }) { row ->
                        WorkCardItem(
                            title = row.title,
                            state = row.state,
                            responsibleName = row.responsibleName,
                            isSelected = if (selectedId != null) selectedId == row.id else null,
                            onClick = onOpenWork?.let { fn -> { fn(row.id) } }
                        )
                    }
                } else {
                    item {
                        DornaEmptyState(
                            title = stringResource(R.string.works_empty),
                            message = stringResource(R.string.clients_empty_message)
                        )
                    }
                }
            }
            DirectoryStatus.PENDING -> {
                item {
                    Box(Modifier.fillMaxWidth().padding(horizontal = 18.dp)) {
                        DornaEmptyState(
                            title = stringResource(R.string.works_pending),
                            message = stringResource(R.string.clients_pending_message)
                        )
                    }
                }
            }
            DirectoryStatus.LOADING -> {
                item { DornaLoadingState() }
            }
            DirectoryStatus.DENIED -> {
                item { DornaAccessState() }
            }
            DirectoryStatus.ERROR -> {
                item { DornaErrorState(stringResource(R.string.clients_error), onRetry = onRetry) }
            }
            DirectoryStatus.EMPTY -> {
                item {
                    DornaEmptyState(
                        title = stringResource(R.string.works_empty),
                        message = stringResource(R.string.clients_empty_message)
                    )
                }
            }
        }

        // Pagination row when data is present
        if (state.status == DirectoryStatus.DATA && (state.page > 0 || state.hasNext)) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = { onPageChange(state.page - 1) }, enabled = state.page > 0) {
                        Text(stringResource(R.string.clients_previous))
                    }
                    Text(
                        text = stringResource(R.string.clients_page, state.page + 1),
                        style = MaterialTheme.typography.bodyMedium,
                        color = dornaTextPrimary()
                    )
                    TextButton(onClick = { onPageChange(state.page + 1) }, enabled = state.hasNext) {
                        Text(stringResource(R.string.clients_next))
                    }
                }
            }
        }

        // Return Home button for navigation and test compatibility
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp),
                contentAlignment = Alignment.Center
            ) {
                TextButton(onClick = onHome) {
                    Text(stringResource(R.string.action_home))
                }
            }
        }
    }
}

@Composable
private fun WorkCardItem(
    title: String,
    state: String,
    responsibleName: String?,
    isSelected: Boolean?,
    onClick: (() -> Unit)?
) {
    val cardModifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 18.dp)
        .clip(RoundedCornerShape(14.dp))
        .background(dornaCardBg())
        .border(1.dp, dornaCardBorder(), RoundedCornerShape(14.dp))
        .semantics { if (isSelected != null) selected = isSelected }
    Box(
        modifier = cardModifier.padding(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(dornaBg())
                    .border(1.dp, dornaCardBorder(), RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_building),
                    contentDescription = null,
                    tint = dornaAccentBlue(),
                    modifier = Modifier.size(22.dp)
                )
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Obra: $title",
                        color = dornaTextPrimary(),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    DornaFigmaStatusBadge(status = state)
                }
                Text(
                    text = "Estado económico: Rentabilidad no disponible",
                    color = dornaTextSecondary(),
                    fontSize = 12.sp
                )
                Text(
                    text = "Responsable: ${responsibleName?.takeIf { it.isNotBlank() } ?: "Sin responsable asignado"}",
                    color = dornaTextSecondary(),
                    fontSize = 12.sp
                )
                if (onClick != null) {
                    val actionLabel = stringResource(R.string.directory_open_description, title)
                    TextButton(
                        onClick = onClick,
                        contentPadding = PaddingValues(horizontal = 0.dp, vertical = 2.dp),
                        modifier = Modifier.semantics { contentDescription = actionLabel }
                    ) {
                        Text(
                            text = "Más detalles",
                            color = dornaAccentBlue(),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            Icon(
                painter = painterResource(R.drawable.ic_chevron_right),
                contentDescription = null,
                tint = dornaTextMuted(),
                modifier = Modifier.size(16.dp)
            )
        }
    }
}
